package com.aca.vega.data.storage

import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.aca.vega.data.local.FolderEntity
import com.aca.vega.data.local.NoteEntity
import com.aca.vega.data.local.NoteLinkEntity
import com.aca.vega.data.local.NoteVersionEntity
import com.aca.vega.data.local.TemplateEntity
import com.aca.vega.data.local.VegaDao
import com.aca.vega.domain.model.NoteAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class BackupSummary(
    val noteCount: Int,
    val folderCount: Int,
    val linkCount: Int,
    val templateCount: Int,
    val versionCount: Int,
    val exportedAt: Long
)

class AttachmentAndBackupManager(private val context: Context) {

    private val attachmentsDir: File by lazy {
        File(context.filesDir, "attachments").apply {
            if (!exists()) mkdirs()
        }
    }

    private val backupsDir: File by lazy {
        File(context.filesDir, "backups").apply {
            if (!exists()) mkdirs()
        }
    }

    private val bitmapCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    val fileProviderAuthority: String
        get() = "${context.packageName}.fileprovider"

    suspend fun copyUriToLocalAttachments(sourceUri: Uri): Result<NoteAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val originalName = queryDisplayName(sourceUri) ?: "ek_${System.currentTimeMillis()}"
            val detectedMime = resolver.getType(sourceUri)
                ?: guessMimeTypeFromName(originalName)
                ?: "application/octet-stream"

            val extension = extractExtension(originalName, detectedMime)
            val safeBaseName = sanitizeFileName(originalName.substringBeforeLast('.', originalName))
            val attachmentId = UUID.randomUUID().toString()
            val storedFileName = if (extension.isNotBlank()) {
                "${safeBaseName}_${attachmentId.take(8)}.$extension"
            } else {
                "${safeBaseName}_${attachmentId.take(8)}"
            }

            val destinationFile = File(attachmentsDir, storedFileName)
            resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destinationFile).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            } ?: throw IllegalStateException("Seçilen dosya akışı açılamadı.")

            val isImageFile = detectedMime.startsWith("image/", ignoreCase = true) ||
                extension in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")

            NoteAttachment(
                id = attachmentId,
                fileName = originalName,
                localRelativePath = "attachments/$storedFileName",
                mimeType = detectedMime,
                isImage = isImageFile,
                sizeBytes = destinationFile.length(),
                addedAt = System.currentTimeMillis()
            )
        }
    }

    fun resolveAttachmentFile(attachment: NoteAttachment): File {
        val relative = attachment.localRelativePath.trimStart('/')
        return if (relative.startsWith("attachments/")) {
            File(context.filesDir, relative)
        } else {
            File(attachmentsDir, relative)
        }
    }

    fun getFileProviderUri(file: File): Uri {
        return FileProvider.getUriForFile(context, fileProviderAuthority, file)
    }

    fun getAttachmentContentUri(attachment: NoteAttachment): Uri? {
        val file = resolveAttachmentFile(attachment)
        if (!file.exists()) return null
        return getFileProviderUri(file)
    }

    fun buildOpenAttachmentIntent(attachment: NoteAttachment): Intent? {
        val uri = getAttachmentContentUri(attachment) ?: return null
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, attachment.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    suspend fun deleteLocalAttachmentFile(attachment: NoteAttachment): Boolean = withContext(Dispatchers.IO) {
        val file = resolveAttachmentFile(attachment)
        bitmapCache.remove(file.absolutePath)
        if (file.exists()) file.delete() else false
    }

    suspend fun loadPreviewBitmap(
        attachment: NoteAttachment,
        maxDimensionPx: Int = 720
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (!attachment.isImage) return@withContext null
        val file = resolveAttachmentFile(attachment)
        if (!file.exists() || !file.canRead()) return@withContext null

        val cacheKey = "${file.absolutePath}_${maxDimensionPx}"
        bitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return@withContext cached
        }

        runCatching {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(file.absolutePath, boundsOptions)

            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return@runCatching null
            }

            val sampleSize = calculateInSampleSize(
                width = boundsOptions.outWidth,
                height = boundsOptions.outHeight,
                reqWidth = maxDimensionPx,
                reqHeight = maxDimensionPx
            )

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            BitmapFactory.decodeFile(file.absolutePath, decodeOptions)?.also { decoded ->
                bitmapCache.put(cacheKey, decoded)
            }
        }.getOrNull()
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun parseAttachmentsJson(jsonString: String?): List<NoteAttachment> {
        if (jsonString.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(jsonString)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val fileName = obj.optString("fileName").ifBlank {
                        obj.optString("displayName", "Dosya")
                    }
                    val localRelativePath = obj.optString("localRelativePath")
                    if (localRelativePath.isBlank()) continue
                    val mimeType = obj.optString("mimeType", "application/octet-stream")
                    val isImage = if (obj.has("isImage")) {
                        obj.optBoolean("isImage", false)
                    } else {
                        mimeType.startsWith("image/", ignoreCase = true)
                    }
                    val sizeBytes = obj.optLong("sizeBytes", 0L)
                    val addedAt = obj.optLong("addedAt", System.currentTimeMillis())
                    add(
                        NoteAttachment(
                            id = id,
                            fileName = fileName,
                            localRelativePath = localRelativePath,
                            mimeType = mimeType,
                            isImage = isImage,
                            sizeBytes = sizeBytes,
                            addedAt = addedAt
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeAttachmentsJson(attachments: List<NoteAttachment>): String {
        val array = JSONArray()
        attachments.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("fileName", item.fileName)
                put("displayName", item.fileName)
                put("localRelativePath", item.localRelativePath)
                put("mimeType", item.mimeType)
                put("isImage", item.isImage)
                put("sizeBytes", item.sizeBytes)
                put("addedAt", item.addedAt)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun suggestedBackupFileName(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US)
        return "vega_yedek_${formatter.format(Date())}.json"
    }

    suspend fun exportDatabaseToJsonString(dao: VegaDao): Pair<String, BackupSummary> = withContext(Dispatchers.IO) {
        val folders = dao.getAllFoldersSnapshot()
        val notes = dao.getAllNotesSnapshot()
        val links = dao.getAllNoteLinksSnapshot()
        val templates = dao.getAllTemplatesSnapshot()
        val versions = dao.getAllVersionsSnapshot()
        val now = System.currentTimeMillis()

        val root = JSONObject().apply {
            put("app", "Vega")
            put("package", "com.aca.vega")
            put("schemaVersion", 1)
            put("exportedAt", now)

            val foldersArray = JSONArray()
            folders.forEach { folder ->
                foldersArray.put(
                    JSONObject().apply {
                        put("id", folder.id)
                        put("name", folder.name)
                        put("colorHex", folder.colorHex)
                        put("sectorIndex", folder.sectorIndex)
                        put("createdAt", folder.createdAt)
                    }
                )
            }
            put("folders", foldersArray)

            val notesArray = JSONArray()
            notes.forEach { note ->
                notesArray.put(
                    JSONObject().apply {
                        put("id", note.id)
                        put("title", note.title)
                        put("content", note.content)
                        if (note.folderId != null) put("folderId", note.folderId) else put("folderId", JSONObject.NULL)
                        put("tagsCsv", note.tagsCsv)
                        put("posX", note.posX.toDouble())
                        put("posY", note.posY.toDouble())
                        put("posZ", note.posZ.toDouble())
                        put("isPositionLocked", note.isPositionLocked)
                        put("isPinned", note.isPinned)
                        put("isArchived", note.isArchived)
                        put("isTrashed", note.isTrashed)
                        put("attachmentsJson", note.attachmentsJson)
                        put("createdAt", note.createdAt)
                        put("updatedAt", note.updatedAt)
                    }
                )
            }
            put("notes", notesArray)

            val linksArray = JSONArray()
            links.forEach { link ->
                linksArray.put(
                    JSONObject().apply {
                        put("sourceNoteId", link.sourceNoteId)
                        put("targetNoteId", link.targetNoteId)
                        put("createdAt", link.createdAt)
                    }
                )
            }
            put("links", linksArray)

            val templatesArray = JSONArray()
            templates.forEach { template ->
                templatesArray.put(
                    JSONObject().apply {
                        put("id", template.id)
                        put("name", template.name)
                        put("defaultTitlePattern", template.defaultTitlePattern)
                        put("contentMarkdown", template.contentMarkdown)
                        put("isBuiltIn", template.isBuiltIn)
                    }
                )
            }
            put("templates", templatesArray)

            val versionsArray = JSONArray()
            versions.forEach { version ->
                versionsArray.put(
                    JSONObject().apply {
                        put("id", version.id)
                        put("noteId", version.noteId)
                        put("titleSnapshot", version.titleSnapshot)
                        put("contentSnapshot", version.contentSnapshot)
                        put("reason", version.reason)
                        put("createdAt", version.createdAt)
                    }
                )
            }
            put("versions", versionsArray)
        }

        val summary = BackupSummary(
            noteCount = notes.size,
            folderCount = folders.size,
            linkCount = links.size,
            templateCount = templates.size,
            versionCount = versions.size,
            exportedAt = now
        )

        root.toString(2) to summary
    }

    suspend fun exportBackupToUri(dao: VegaDao, targetUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val (jsonText, summary) = exportDatabaseToJsonString(dao)
            context.contentResolver.openOutputStream(targetUri, "wt")?.use { outputStream ->
                outputStream.write(jsonText.toByteArray(Charsets.UTF_8))
                outputStream.flush()
            } ?: throw IllegalStateException("Yedek dosyası hedef konuma yazılamadı.")
            summary
        }
    }

    suspend fun exportBackupToLocalFile(dao: VegaDao): Result<Pair<File, BackupSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val (jsonText, summary) = exportDatabaseToJsonString(dao)
            val backupFile = File(backupsDir, suggestedBackupFileName())
            backupFile.writeText(jsonText, Charsets.UTF_8)
            backupFile to summary
        }
    }

    suspend fun importBackupFromUri(
        dao: VegaDao,
        sourceUri: Uri,
        replaceExisting: Boolean = false
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonText = context.contentResolver.openInputStream(sourceUri)?.use { inputStream ->
                inputStream.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IllegalStateException("Yedek dosyası okunamadı.")

            importDatabaseFromJsonString(dao, jsonText, replaceExisting)
        }
    }

    suspend fun importDatabaseFromJsonString(
        dao: VegaDao,
        jsonText: String,
        replaceExisting: Boolean = false
    ): BackupSummary = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonText)

        val foldersArray = root.optJSONArray("folders") ?: JSONArray()
        val notesArray = root.optJSONArray("notes") ?: JSONArray()
        val linksArray = root.optJSONArray("links") ?: JSONArray()
        val templatesArray = root.optJSONArray("templates") ?: JSONArray()
        val versionsArray = root.optJSONArray("versions") ?: JSONArray()

        if (notesArray.length() == 0 && foldersArray.length() == 0 && templatesArray.length() == 0) {
            throw IllegalArgumentException("Geçerli bir Vega yedek içeriği bulunamadı.")
        }

        val folders = buildList {
            for (i in 0 until foldersArray.length()) {
                val obj = foldersArray.optJSONObject(i) ?: continue
                val id = obj.optLong("id", 0L)
                val name = obj.optString("name").trim()
                if (name.isBlank()) continue
                add(
                    FolderEntity(
                        id = id,
                        name = name,
                        colorHex = obj.optString("colorHex", "#5A6B5C"),
                        sectorIndex = obj.optInt("sectorIndex", i),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val validFolderIds = folders.map { it.id }.toSet()

        val notes = buildList {
            for (i in 0 until notesArray.length()) {
                val obj = notesArray.optJSONObject(i) ?: continue
                val id = obj.optLong("id", 0L)
                val rawFolderId = if (obj.isNull("folderId")) null else obj.optLong("folderId", -1L).takeIf { it > 0L }
                val safeFolderId = if (rawFolderId != null && (validFolderIds.contains(rawFolderId) || !replaceExisting)) {
                    rawFolderId
                } else {
                    null
                }
                add(
                    NoteEntity(
                        id = id,
                        title = obj.optString("title", "Adsız Not"),
                        content = obj.optString("content", ""),
                        folderId = safeFolderId,
                        tagsCsv = obj.optString("tagsCsv", ""),
                        posX = obj.optDouble("posX", 0.0).toFloat(),
                        posY = obj.optDouble("posY", 0.0).toFloat(),
                        posZ = obj.optDouble("posZ", 0.0).toFloat(),
                        isPositionLocked = obj.optBoolean("isPositionLocked", false),
                        isPinned = obj.optBoolean("isPinned", false),
                        isArchived = obj.optBoolean("isArchived", false),
                        isTrashed = obj.optBoolean("isTrashed", false),
                        attachmentsJson = obj.optString("attachmentsJson", "[]"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val validNoteIds = notes.map { it.id }.toSet()

        val links = buildList {
            for (i in 0 until linksArray.length()) {
                val obj = linksArray.optJSONObject(i) ?: continue
                val sourceId = obj.optLong("sourceNoteId", 0L)
                val targetId = obj.optLong("targetNoteId", 0L)
                if (sourceId <= 0L || targetId <= 0L || sourceId == targetId) continue
                if (replaceExisting && (!validNoteIds.contains(sourceId) || !validNoteIds.contains(targetId))) continue
                add(
                    NoteLinkEntity(
                        sourceNoteId = sourceId,
                        targetNoteId = targetId,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val templates = buildList {
            for (i in 0 until templatesArray.length()) {
                val obj = templatesArray.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isBlank()) continue
                add(
                    TemplateEntity(
                        id = obj.optLong("id", 0L),
                        name = name,
                        defaultTitlePattern = obj.optString("defaultTitlePattern", name),
                        contentMarkdown = obj.optString("contentMarkdown", ""),
                        isBuiltIn = obj.optBoolean("isBuiltIn", false)
                    )
                )
            }
        }

        val versions = buildList {
            for (i in 0 until versionsArray.length()) {
                val obj = versionsArray.optJSONObject(i) ?: continue
                val noteId = obj.optLong("noteId", 0L)
                if (noteId <= 0L) continue
                if (replaceExisting && !validNoteIds.contains(noteId)) continue
                add(
                    NoteVersionEntity(
                        id = obj.optLong("id", 0L),
                        noteId = noteId,
                        titleSnapshot = obj.optString("titleSnapshot", ""),
                        contentSnapshot = obj.optString("contentSnapshot", ""),
                        reason = obj.optString("reason", "Yedekten Geri Yüklendi"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        if (replaceExisting) {
            dao.replaceEntireDatabase(
                folders = folders,
                notes = notes,
                links = links,
                versions = versions,
                templates = templates
            )
        } else {
            if (folders.isNotEmpty()) dao.insertFolders(folders)
            if (notes.isNotEmpty()) dao.insertNotes(notes)
            if (links.isNotEmpty()) dao.insertNoteLinks(links)
            if (versions.isNotEmpty()) dao.insertNoteVersions(versions)
            if (templates.isNotEmpty()) dao.insertTemplates(templates)
        }

        BackupSummary(
            noteCount = notes.size,
            folderCount = folders.size,
            linkCount = links.size,
            templateCount = templates.size,
            versionCount = versions.size,
            exportedAt = root.optLong("exportedAt", System.currentTimeMillis())
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        var cursor: Cursor? = null
        return try {
            cursor = context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )
            if (cursor != null && cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                uri.lastPathSegment?.substringAfterLast('/')
            }
        } catch (_: Exception) {
            uri.lastPathSegment?.substringAfterLast('/')
        } finally {
            cursor?.close()
        }
    }

    private fun guessMimeTypeFromName(fileName: String): String? {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext.isBlank()) return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
    }

    private fun extractExtension(originalName: String, mimeType: String): String {
        val fromName = originalName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (fromName.isNotBlank() && fromName.length <= 6) {
            return fromName
        }
        return MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType).orEmpty()
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
            .take(40)
        return cleaned.ifBlank { "dosya" }
    }
}
