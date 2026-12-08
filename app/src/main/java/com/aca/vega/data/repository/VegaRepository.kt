package com.aca.vega.data.repository

import android.net.Uri
import com.aca.vega.data.ai.ByokAiClient
import com.aca.vega.data.local.AiChatMessageEntity
import com.aca.vega.data.local.FolderEntity
import com.aca.vega.data.local.NoteEntity
import com.aca.vega.data.local.NoteLinkEntity
import com.aca.vega.data.local.NoteVersionEntity
import com.aca.vega.data.local.TemplateEntity
import com.aca.vega.data.local.VegaDao
import com.aca.vega.data.local.VegaDatabase
import com.aca.vega.data.preferences.SettingsStore
import com.aca.vega.data.storage.AttachmentAndBackupManager
import com.aca.vega.data.storage.BackupSummary
import com.aca.vega.domain.markdown.MarkdownHelper
import com.aca.vega.domain.model.AiChatRoomType
import com.aca.vega.domain.model.AiProvider
import com.aca.vega.domain.model.DiffLine
import com.aca.vega.domain.model.DiffLineType
import com.aca.vega.domain.model.MergeNotesPreview
import com.aca.vega.domain.model.NoteAttachment
import com.aca.vega.domain.model.PendingAiProposal
import com.aca.vega.domain.model.Vec3
import com.aca.vega.domain.space3d.SpaceLayoutEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class VegaRepository(
    private val database: VegaDatabase,
    private val dao: VegaDao,
    private val spaceLayoutEngine: SpaceLayoutEngine,
    private val attachmentAndBackupManager: AttachmentAndBackupManager,
    private val aiClient: ByokAiClient,
    private val settingsStore: SettingsStore? = null
) {
    constructor(
        dao: VegaDao,
        spaceLayoutEngine: SpaceLayoutEngine,
        attachmentAndBackupManager: AttachmentAndBackupManager,
        aiClient: ByokAiClient
    ) : this(
        database = throw IllegalStateException("Use full constructor with VegaDatabase"),
        dao = dao,
        spaceLayoutEngine = spaceLayoutEngine,
        attachmentAndBackupManager = attachmentAndBackupManager,
        aiClient = aiClient,
        settingsStore = null
    )

    // -------------------------------------------------------------------------
    // Reactive Flows
    // -------------------------------------------------------------------------

    fun observeAllNotes(): Flow<List<NoteEntity>> = dao.observeAllNotes()
    fun observeActiveNotes(): Flow<List<NoteEntity>> = dao.observeActiveNotes()
    fun observeAllNonTrashedNotes(): Flow<List<NoteEntity>> =
        dao.observeAllNotes().map { list -> list.filter { !it.isTrashed } }
    fun observeArchivedNotes(): Flow<List<NoteEntity>> = dao.observeArchivedNotes()
    fun observeTrashedNotes(): Flow<List<NoteEntity>> = dao.observeTrashedNotes()
    fun observePinnedNotes(): Flow<List<NoteEntity>> = dao.observePinnedNotes()
    fun observeNoteById(id: Long): Flow<NoteEntity?> = dao.observeNoteById(id)
    fun observeAllFolders(): Flow<List<FolderEntity>> = dao.observeAllFolders()
    fun observeAllLinks(): Flow<List<NoteLinkEntity>> = dao.observeAllNoteLinks()
    fun observeAllNoteLinks(): Flow<List<NoteLinkEntity>> = dao.observeAllNoteLinks()
    fun observeBacklinks(noteId: Long): Flow<List<NoteEntity>> = dao.observeBacklinkNotes(noteId)
    fun observeBacklinkNotes(noteId: Long): Flow<List<NoteEntity>> = dao.observeBacklinkNotes(noteId)
    fun observeOutgoingLinks(noteId: Long): Flow<List<NoteEntity>> = dao.observeOutgoingLinkedNotes(noteId)
    fun observeOutgoingLinkedNotes(noteId: Long): Flow<List<NoteEntity>> = dao.observeOutgoingLinkedNotes(noteId)
    fun observeVersionsForNote(noteId: Long): Flow<List<NoteVersionEntity>> = dao.observeVersionsForNote(noteId)
    fun observeAllTemplates(): Flow<List<TemplateEntity>> = dao.observeAllTemplates()

    fun observeChatMessages(roomType: AiChatRoomType, contextKey: String): Flow<List<AiChatMessageEntity>> =
        dao.observeChatMessagesByRoomAndContext(roomType.name, contextKey)

    fun observeAiChatMessages(roomType: String, contextKey: String): Flow<List<AiChatMessageEntity>> =
        dao.observeChatMessagesByRoomAndContext(roomType, contextKey)
    suspend fun getNoteById(id: Long): NoteEntity? = withContext(Dispatchers.IO) {
        dao.getNoteById(id)
    }

    suspend fun getAllNotesSnapshot(): List<NoteEntity> = withContext(Dispatchers.IO) {
        dao.getAllNotesSnapshot()
    }

    suspend fun getActiveNotesSnapshot(): List<NoteEntity> = withContext(Dispatchers.IO) {
        dao.getActiveNotesSnapshot()
    }

    suspend fun getAllFoldersSnapshot(): List<FolderEntity> = withContext(Dispatchers.IO) {
        dao.getAllFoldersSnapshot()
    }

    suspend fun getAllLinksSnapshot(): List<NoteLinkEntity> = withContext(Dispatchers.IO) {
        dao.getAllNoteLinksSnapshot()
    }

    suspend fun searchNotes(query: String, includeArchived: Boolean = false): List<NoteEntity> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                emptyList()
            } else {
                val results = dao.searchNotesSnapshot(trimmed)
                if (includeArchived) results else results.filter { !it.isArchived }
            }
        }

    // -------------------------------------------------------------------------
    // Note CRUD & Deterministic 3D Placement + WikiLink Sync
    // -------------------------------------------------------------------------

    suspend fun createNote(
        title: String,
        content: String,
        folderId: Long? = null,
        tagsCsv: String = "",
        isPinned: Boolean = false,
        attachmentsJson: String = "[]"
    ): NoteEntity = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().ifEmpty { "Başlıksız Not" }
        val folders = dao.getAllFoldersSnapshot()
        val activeNotes = dao.getActiveNotesSnapshot()
        val folder = folders.find { it.id == folderId }
        val existingNotesInSameSector = activeNotes.filter { it.folderId == folderId }

        val pos = spaceLayoutEngine.computeInitialPositionForNewNote(
            folder = folder,
            allFolders = folders,
            existingNotesInSameSector = existingNotesInSameSector,
            allActiveNotes = activeNotes,
            parentNote = null,
            existingSatelliteCountOfParent = 0
        )

        val now = System.currentTimeMillis()
        val entity = NoteEntity(
            title = cleanTitle,
            content = content,
            folderId = folderId,
            tagsCsv = normalizeTagsCsv(tagsCsv),
            posX = pos.x,
            posY = pos.y,
            posZ = pos.z,
            isPositionLocked = false,
            isPinned = isPinned,
            isArchived = false,
            isTrashed = false,
            attachmentsJson = attachmentsJson,
            createdAt = now,
            updatedAt = now
        )
        val newId = dao.insertNote(entity)
        val saved = entity.copy(id = newId)
        syncWikiLinksForNote(saved, createMissingNotesInOrbit = false)
        saved
    }

    suspend fun createLinkedSatelliteNote(
        parentNoteId: Long,
        newTitle: String,
        initialContent: String = "",
        appendWikiLinkToParent: Boolean = true
    ): NoteEntity? = withContext(Dispatchers.IO) {
        val parent = dao.getNoteById(parentNoteId) ?: return@withContext null
        val cleanTitle = newTitle.trim().ifEmpty { "${parent.title} — Bağlı Not" }

        val existingNote = dao.getNoteByExactTitle(cleanTitle)
        if (existingNote != null && existingNote.id != parent.id) {
            addManualLink(parent.id, existingNote.id)
            if (appendWikiLinkToParent && !parent.content.contains("[[${existingNote.title}]]", ignoreCase = true)) {
                val updatedParent = parent.copy(
                    content = parent.content.trimEnd() + "\n\nBağlantı: [[${existingNote.title}]]",
                    updatedAt = System.currentTimeMillis()
                )
                dao.updateNote(updatedParent)
            }
            return@withContext existingNote
        }

        val allLinks = dao.getAllNoteLinksSnapshot()
        val allNotes = dao.getActiveNotesSnapshot()
        val currentSatellites = allLinks.count {
            it.sourceNoteId == parent.id || it.targetNoteId == parent.id
        }

        val orbitPos = spaceLayoutEngine.computeSatelliteOrbitPosition(
            parentPosition = Vec3(parent.posX, parent.posY, parent.posZ),
            satelliteOrdinal = currentSatellites,
            totalSatellitesOfParent = (currentSatellites + 1).coerceAtLeast(1),
            existingPositions = allNotes.map { Vec3(it.posX, it.posY, it.posZ) }
        )

        val now = System.currentTimeMillis()
        val defaultBody = initialContent.ifBlank {
            "# $cleanTitle\n\nKaynak: [[${parent.title}]]\n\n"
        }
        val childEntity = NoteEntity(
            title = cleanTitle,
            content = defaultBody,
            folderId = parent.folderId,
            tagsCsv = parent.tagsCsv,
            posX = orbitPos.x,
            posY = orbitPos.y,
            posZ = orbitPos.z,
            isPositionLocked = false,
            isPinned = false,
            isArchived = false,
            isTrashed = false,
            attachmentsJson = "[]",
            createdAt = now,
            updatedAt = now
        )
        val childId = dao.insertNote(childEntity)
        val savedChild = childEntity.copy(id = childId)

        dao.insertNoteLink(
            NoteLinkEntity(
                sourceNoteId = parent.id,
                targetNoteId = childId,
                createdAt = now
            )
        )

        if (appendWikiLinkToParent && !parent.content.contains("[[$cleanTitle]]", ignoreCase = true)) {
            val appendedContent = if (parent.content.isBlank()) {
                "[[$cleanTitle]]"
            } else {
                parent.content.trimEnd() + "\n- [[$cleanTitle]]"
            }
            dao.updateNote(
                parent.copy(
                    content = appendedContent,
                    updatedAt = now
                )
            )
        }

        syncWikiLinksForNote(savedChild, createMissingNotesInOrbit = false)
        savedChild
    }

    suspend fun createConnectedSatelliteNote(
        parentNoteId: Long,
        title: String,
        initialContent: String = ""
    ): NoteEntity? = createLinkedSatelliteNote(
        parentNoteId = parentNoteId,
        newTitle = title,
        initialContent = initialContent,
        appendWikiLinkToParent = true
    )

    suspend fun updateNote(
        noteId: Long,
        title: String,
        content: String,
        folderId: Long?,
        tagsCsv: String,
        isPinned: Boolean = false,
        attachmentsJson: String? = null,
        saveVersionReason: String? = null,
        createMissingWikiNotes: Boolean = false
    ): NoteEntity? = withContext(Dispatchers.IO) {
        val current = dao.getNoteById(noteId) ?: return@withContext null
        if (saveVersionReason != null && (current.title != title || current.content != content)) {
            recordVersionSnapshot(current, saveVersionReason)
        }

        val cleanTitle = title.trim().ifEmpty { "Başlıksız Not" }
        val folderChanged = current.folderId != folderId

        var newPos = Vec3(current.posX, current.posY, current.posZ)
        if (folderChanged && !current.isPositionLocked) {
            val folders = dao.getAllFoldersSnapshot()
            val activeNotes = dao.getActiveNotesSnapshot().filter { it.id != current.id }
            val targetFolder = folders.find { it.id == folderId }
            val existingNotesInSameSector = activeNotes.filter { it.folderId == folderId }
            newPos = spaceLayoutEngine.computeInitialPositionForNewNote(
                folder = targetFolder,
                allFolders = folders,
                existingNotesInSameSector = existingNotesInSameSector,
                allActiveNotes = activeNotes,
                parentNote = null,
                existingSatelliteCountOfParent = 0
            )
        }

        val updated = current.copy(
            title = cleanTitle,
            content = content,
            folderId = folderId,
            tagsCsv = normalizeTagsCsv(tagsCsv),
            isPinned = isPinned,
            posX = newPos.x,
            posY = newPos.y,
            posZ = newPos.z,
            attachmentsJson = attachmentsJson ?: current.attachmentsJson,
            updatedAt = System.currentTimeMillis()
        )
        dao.updateNote(updated)
        syncWikiLinksForNote(updated, createMissingNotesInOrbit = createMissingWikiNotes)
        updated
    }

    suspend fun saveNoteContent(
        noteId: Long,
        title: String,
        content: String,
        folderId: Long?,
        tags: List<String>,
        saveVersionReason: String? = null
    ): NoteEntity? = withContext(Dispatchers.IO) {
        val current = dao.getNoteById(noteId) ?: return@withContext null
        updateNote(
            noteId = noteId,
            title = title,
            content = content,
            folderId = folderId,
            tagsCsv = tags.joinToString(","),
            isPinned = current.isPinned,
            attachmentsJson = current.attachmentsJson,
            saveVersionReason = saveVersionReason,
            createMissingWikiNotes = false
        )
    }

    suspend fun openOrCreateWikiLink(
        sourceNoteId: Long,
        targetTitle: String
    ): NoteEntity? = withContext(Dispatchers.IO) {
        val cleanTarget = targetTitle.trim()
        if (cleanTarget.isEmpty()) return@withContext null

        val existing = dao.getNoteByExactTitle(cleanTarget)
        if (existing != null) {
            if (existing.id != sourceNoteId) {
                addManualLink(sourceNoteId, existing.id)
            }
            if (existing.isTrashed || existing.isArchived) {
                val restored = existing.copy(
                    isTrashed = false,
                    isArchived = false,
                    updatedAt = System.currentTimeMillis()
                )
                dao.updateNote(restored)
                return@withContext restored
            }
            return@withContext existing
        }

        createLinkedSatelliteNote(
            parentNoteId = sourceNoteId,
            newTitle = cleanTarget,
            appendWikiLinkToParent = false
        ) ?: createNote(title = cleanTarget, content = "# $cleanTarget\n\n")
    }

    suspend fun syncWikiLinksForNote(
        sourceNote: NoteEntity,
        createMissingNotesInOrbit: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val extractedTitles = MarkdownHelper.extractWikiLinks(sourceNote.content)
        if (extractedTitles.isEmpty()) return@withContext

        val now = System.currentTimeMillis()
        val allLinks = dao.getAllNoteLinksSnapshot()
        var currentOrbitIndex = allLinks.count {
            it.sourceNoteId == sourceNote.id || it.targetNoteId == sourceNote.id
        }

        for (targetTitle in extractedTitles) {
            if (targetTitle.equals(sourceNote.title, ignoreCase = true)) continue
            var targetNote = dao.getNoteByExactTitle(targetTitle)

            if (targetNote == null && createMissingNotesInOrbit) {
                val activeNotes = dao.getActiveNotesSnapshot()
                val orbitPos = spaceLayoutEngine.computeSatelliteOrbitPosition(
                    parentPosition = Vec3(sourceNote.posX, sourceNote.posY, sourceNote.posZ),
                    satelliteOrdinal = currentOrbitIndex++,
                    totalSatellitesOfParent = currentOrbitIndex.coerceAtLeast(1),
                    existingPositions = activeNotes.map { Vec3(it.posX, it.posY, it.posZ) }
                )
                val created = NoteEntity(
                    title = targetTitle.trim(),
                    content = "# ${targetTitle.trim()}\n\nKaynak: [[${sourceNote.title}]]\n\n",
                    folderId = sourceNote.folderId,
                    tagsCsv = sourceNote.tagsCsv,
                    posX = orbitPos.x,
                    posY = orbitPos.y,
                    posZ = orbitPos.z,
                    isPositionLocked = false,
                    isPinned = false,
                    isArchived = false,
                    isTrashed = false,
                    attachmentsJson = "[]",
                    createdAt = now,
                    updatedAt = now
                )
                val newId = dao.insertNote(created)
                targetNote = created.copy(id = newId)
            }

            if (targetNote != null && targetNote.id != sourceNote.id) {
                dao.insertNoteLink(
                    NoteLinkEntity(
                        sourceNoteId = sourceNote.id,
                        targetNoteId = targetNote.id,
                        createdAt = now
                    )
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Daily Note & Templates
    // -------------------------------------------------------------------------

    suspend fun openOrCreateDailyNote(): NoteEntity = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        val dateIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val dailyTitle = "Günlük Not — $dateIso"

        val existing = dao.getNoteByExactTitle(dailyTitle) ?: dao.getNoteByExactTitle(dateIso)
        if (existing != null) {
            if (existing.isTrashed || existing.isArchived) {
                val restored = existing.copy(
                    isTrashed = false,
                    isArchived = false,
                    updatedAt = System.currentTimeMillis()
                )
                dao.updateNote(restored)
                return@withContext restored
            }
            return@withContext existing
        }

        val initialMarkdown = buildString {
            appendLine("# $dailyTitle")
            appendLine()
            appendLine("## Odak & Öncelikler")
            appendLine("- [ ] Günün en önemli hedefini tamamla")
            appendLine("- [ ] Kısa notları gözden geçir")
            appendLine()
            appendLine("## Notlar & Düşünceler")
            appendLine("> Bugün aklında kalan fikirleri ve bağlantıları buraya yaz...")
            appendLine()
        }

        createNote(
            title = dailyTitle,
            content = initialMarkdown,
            folderId = null,
            tagsCsv = "günlük,$dateIso",
            isPinned = false
        )
    }

    suspend fun createNoteFromTemplate(
        template: TemplateEntity,
        folderId: Long? = null,
        customTitle: String? = null
    ): NoteEntity = withContext(Dispatchers.IO) {
        val todayStr = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val resolvedTitle = (customTitle?.trim()?.takeIf { it.isNotEmpty() }
            ?: template.defaultTitlePattern)
            .replace("{{TARIH}}", todayStr)
            .replace("{{DATE}}", todayStr)
            .trim()
            .ifEmpty { template.name }

        val resolvedContent = template.contentMarkdown
            .replace("{{TARIH}}", todayStr)
            .replace("{{DATE}}", todayStr)

        createNote(
            title = resolvedTitle,
            content = resolvedContent,
            folderId = folderId,
            tagsCsv = template.name.lowercase().replace(" ", "-")
        )
    }

    suspend fun saveTemplate(
        id: Long = 0L,
        name: String,
        defaultTitlePattern: String,
        contentMarkdown: String,
        isBuiltIn: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        val cleanName = name.trim().ifEmpty { "Yeni Şablon" }
        val cleanPattern = defaultTitlePattern.trim().ifEmpty { "$cleanName — {{TARIH}}" }
        val entity = TemplateEntity(
            id = id,
            name = cleanName,
            defaultTitlePattern = cleanPattern,
            contentMarkdown = contentMarkdown,
            isBuiltIn = isBuiltIn
        )
        if (id == 0L) {
            dao.insertTemplate(entity)
        } else {
            dao.updateTemplate(entity)
            id
        }
    }

    suspend fun deleteTemplate(template: TemplateEntity) = withContext(Dispatchers.IO) {
        dao.deleteTemplateById(template.id)
    }

    suspend fun deleteTemplateById(templateId: Long) = withContext(Dispatchers.IO) {
        dao.deleteTemplateById(templateId)
    }

    // -------------------------------------------------------------------------
    // Folders (1:1 synced with 3D Sectors)
    // -------------------------------------------------------------------------

    suspend fun createFolder(name: String, colorHex: String = "#5A6B5C"): FolderEntity =
        withContext(Dispatchers.IO) {
            val cleanName = name.trim().ifEmpty { "Yeni Klasör" }
            val existing = dao.getFolderByName(cleanName)
            if (existing != null) return@withContext existing

            val nextSector = dao.getNextFolderSectorIndex()
            val entity = FolderEntity(
                name = cleanName,
                colorHex = colorHex,
                sectorIndex = nextSector,
                createdAt = System.currentTimeMillis()
            )
            val id = dao.insertFolder(entity)
            val created = entity.copy(id = id)
            recalculateUnlockedPositions()
            created
        }

    suspend fun renameFolder(folderId: Long, newName: String, colorHex: String? = null) =
        withContext(Dispatchers.IO) {
            val folder = dao.getFolderById(folderId) ?: return@withContext
            val cleanName = newName.trim().ifEmpty { folder.name }
            dao.updateFolder(
                folder.copy(
                    name = cleanName,
                    colorHex = colorHex ?: folder.colorHex
                )
            )
        }

    suspend fun deleteFolder(folderId: Long) = withContext(Dispatchers.IO) {
        val folder = dao.getFolderById(folderId) ?: return@withContext
        val notesInFolder = dao.getAllNotesSnapshot().filter { it.folderId == folder.id }
        val now = System.currentTimeMillis()
        notesInFolder.forEach { note ->
            dao.moveNoteToFolder(note.id, null, now)
        }
        dao.deleteFolderById(folder.id)
        recalculateUnlockedPositions()
    }

    // -------------------------------------------------------------------------
    // 3D Space Interactions: Drag & Lock, Link/Unlink, Standard Re-layout
    // -------------------------------------------------------------------------

    suspend fun lockNotePositionInSpace(noteId: Long, newPosition: Vec3) =
        withContext(Dispatchers.IO) {
            dao.updateNotePosition(
                noteId = noteId,
                x = newPosition.x,
                y = newPosition.y,
                z = newPosition.z,
                isLocked = true,
                updatedAt = System.currentTimeMillis()
            )
        }

    suspend fun toggleNoteLink(firstNoteId: Long, secondNoteId: Long): Boolean =
        withContext(Dispatchers.IO) {
            if (firstNoteId == secondNoteId) return@withContext false
            val allLinks = dao.getAllNoteLinksSnapshot()
            val exists = allLinks.any {
                (it.sourceNoteId == firstNoteId && it.targetNoteId == secondNoteId) ||
                    (it.sourceNoteId == secondNoteId && it.targetNoteId == firstNoteId)
            }
            if (exists) {
                dao.deleteLinkBetween(firstNoteId, secondNoteId)
                false
            } else {
                dao.insertNoteLink(
                    NoteLinkEntity(
                        sourceNoteId = firstNoteId,
                        targetNoteId = secondNoteId,
                        createdAt = System.currentTimeMillis()
                    )
                )
                true
            }
        }

    suspend fun addManualLink(sourceNoteId: Long, targetNoteId: Long) =
        withContext(Dispatchers.IO) {
            if (sourceNoteId == targetNoteId) return@withContext
            val allLinks = dao.getAllNoteLinksSnapshot()
            val exists = allLinks.any {
                (it.sourceNoteId == sourceNoteId && it.targetNoteId == targetNoteId) ||
                    (it.sourceNoteId == targetNoteId && it.targetNoteId == sourceNoteId)
            }
            if (!exists) {
                dao.insertNoteLink(
                    NoteLinkEntity(
                        sourceNoteId = sourceNoteId,
                        targetNoteId = targetNoteId,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
        }

    suspend fun removeLinkBetween(firstNoteId: Long, secondNoteId: Long) =
        withContext(Dispatchers.IO) {
            dao.deleteLinkBetween(firstNoteId, secondNoteId)
        }

    suspend fun resetSpaceToStandardLayout() = withContext(Dispatchers.IO) {
        val folders = dao.getAllFoldersSnapshot()
        val allNotes = dao.getAllNotesSnapshot().filter { !it.isTrashed && !it.isArchived }
        val allLinks = dao.getAllNoteLinksSnapshot()

        val recalculated = spaceLayoutEngine.recalculateStandardLayout(
            notes = allNotes,
            folders = folders,
            links = allLinks,
            forceResetAll = true
        )

        val now = System.currentTimeMillis()
        dao.unlockAllNotePositions()
        val updatedEntities = recalculated.map { it.copy(isPositionLocked = false, updatedAt = now) }
        dao.updateNotes(updatedEntities)
    }

    suspend fun reorganizeSpaceToStandard() = resetSpaceToStandardLayout()

    private suspend fun recalculateUnlockedPositions() = withContext(Dispatchers.IO) {
        val folders = dao.getAllFoldersSnapshot()
        val activeNotes = dao.getActiveNotesSnapshot()
        val allLinks = dao.getAllNoteLinksSnapshot()

        val recalculated = spaceLayoutEngine.recalculateStandardLayout(
            notes = activeNotes,
            folders = folders,
            links = allLinks,
            forceResetAll = false
        )
        dao.updateNotes(recalculated)
    }

    // -------------------------------------------------------------------------
    // Note Flags: Pin, Archive, Trash, Restore, Hard Delete
    // -------------------------------------------------------------------------

    suspend fun setNotePinned(noteId: Long, pinned: Boolean) = withContext(Dispatchers.IO) {
        dao.setNotePinned(noteId, pinned, System.currentTimeMillis())
    }

    suspend fun setNoteArchived(noteId: Long, archived: Boolean) = withContext(Dispatchers.IO) {
        dao.setNoteArchived(noteId, archived, System.currentTimeMillis())
    }

    suspend fun moveNoteToTrash(noteId: Long) = withContext(Dispatchers.IO) {
        dao.setNoteTrashed(noteId, true, System.currentTimeMillis())
    }

    suspend fun restoreNoteFromTrash(noteId: Long) = withContext(Dispatchers.IO) {
        dao.setNoteTrashed(noteId, false, System.currentTimeMillis())
    }

    suspend fun permanentlyDeleteNote(noteId: Long) = withContext(Dispatchers.IO) {
        val note = dao.getNoteById(noteId)
        if (note != null) {
            val attachments = NoteAttachment.parseList(note.attachmentsJson)
            attachments.forEach { attachmentAndBackupManager.deleteLocalAttachmentFile(it) }
        }
        dao.deleteNotePermanently(noteId)
    }

    suspend fun deleteNotePermanently(noteId: Long) = permanentlyDeleteNote(noteId)

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        val allNotes = dao.getAllNotesSnapshot().filter { it.isTrashed }
        allNotes.forEach { note ->
            val attachments = NoteAttachment.parseList(note.attachmentsJson)
            attachments.forEach { attachmentAndBackupManager.deleteLocalAttachmentFile(it) }
        }
        dao.emptyTrash()
    }

    // -------------------------------------------------------------------------
    // Version History & Rollback
    // -------------------------------------------------------------------------

    suspend fun recordVersionSnapshot(note: NoteEntity, reason: String): Long =
        withContext(Dispatchers.IO) {
            val version = NoteVersionEntity(
                noteId = note.id,
                titleSnapshot = note.title,
                contentSnapshot = note.content,
                reason = reason,
                createdAt = System.currentTimeMillis()
            )
            val id = dao.insertNoteVersion(version)
            val existingVersions = dao.getVersionsForNoteSnapshot(note.id)
                .sortedByDescending { it.createdAt }
            if (existingVersions.size > 30) {
                existingVersions.drop(30).forEach { oldVersion ->
                    dao.deleteVersionById(oldVersion.id)
                }
            }
            id
        }

    suspend fun restoreNoteVersion(version: NoteVersionEntity): NoteEntity? =
        withContext(Dispatchers.IO) {
            val current = dao.getNoteById(version.noteId) ?: return@withContext null
            recordVersionSnapshot(current, "Geri alma öncesi otomatik yedek")

            val restored = current.copy(
                title = version.titleSnapshot,
                content = version.contentSnapshot,
                isTrashed = false,
                updatedAt = System.currentTimeMillis()
            )
            dao.updateNote(restored)
            syncWikiLinksForNote(restored, createMissingNotesInOrbit = false)
            restored
        }

    // -------------------------------------------------------------------------
    // Mandatory Preview & Confirmation: Merge Two Notes
    // -------------------------------------------------------------------------

    suspend fun buildMergePreview(
        primaryNoteId: Long,
        secondaryNoteId: Long
    ): MergeNotesPreview? = withContext(Dispatchers.IO) {
        if (primaryNoteId == secondaryNoteId) return@withContext null
        val primary = dao.getNoteById(primaryNoteId) ?: return@withContext null
        val secondary = dao.getNoteById(secondaryNoteId) ?: return@withContext null

        val mergedTitle = primary.title
        val mergedContent = buildString {
            append(primary.content.trimEnd())
            append("\n\n---\n\n")
            append("## Birleştirilen Not: ${secondary.title}\n\n")
            append(secondary.content.trim())
        }

        val combinedTags = (primary.tagsCsv.split(",") + secondary.tagsCsv.split(","))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .joinToString(",")

        val markdownDiffLines = MarkdownHelper.computeLineDiff(
            oldText = primary.content,
            newText = mergedContent
        )
        val modelDiffLines = markdownDiffLines.map { line ->
            val mappedType = when (line.type) {
                MarkdownHelper.DiffLineType.UNCHANGED -> DiffLineType.UNCHANGED
                MarkdownHelper.DiffLineType.ADDED -> DiffLineType.ADDED
                MarkdownHelper.DiffLineType.REMOVED -> DiffLineType.REMOVED
            }
            DiffLine(type = mappedType, text = line.text)
        }

        MergeNotesPreview(
            primaryNoteId = primary.id,
            secondaryNoteId = secondary.id,
            primaryTitle = primary.title,
            secondaryTitle = secondary.title,
            mergedTitle = mergedTitle,
            originalPrimaryContent = primary.content,
            mergedContent = mergedContent,
            mergedTagsCsv = combinedTags,
            diffLines = modelDiffLines
        )
    }

    suspend fun confirmAndApplyMerge(
        preview: MergeNotesPreview,
        archiveSecondaryNote: Boolean = false
    ): NoteEntity? = withContext(Dispatchers.IO) {
        val primary = dao.getNoteById(preview.primaryNoteId) ?: return@withContext null
        val secondary = dao.getNoteById(preview.secondaryNoteId) ?: return@withContext null

        // Mandatory rule: Save NoteVersionEntity for both notes BEFORE applying merge
        recordVersionSnapshot(primary, "Birleştirme öncesi (${secondary.title} ile)")
        recordVersionSnapshot(secondary, "Birleştirme öncesi (${primary.title} içine aktarıldı)")

        // Merge attachments without duplicates
        val primaryAttachments = NoteAttachment.parseList(primary.attachmentsJson)
        val secondaryAttachments = NoteAttachment.parseList(secondary.attachmentsJson)
        val mergedAttachments = (primaryAttachments + secondaryAttachments)
            .distinctBy { it.localRelativePath }
        val mergedAttachmentsJson = NoteAttachment.serializeList(mergedAttachments)

        // Transfer links from secondary note to primary note
        val allLinks = dao.getAllNoteLinksSnapshot()
        val secondaryLinks = allLinks.filter {
            it.sourceNoteId == secondary.id || it.targetNoteId == secondary.id
        }
        val now = System.currentTimeMillis()
        for (link in secondaryLinks) {
            val otherId = if (link.sourceNoteId == secondary.id) link.targetNoteId else link.sourceNoteId
            val alreadyLinked = allLinks.any {
                (it.sourceNoteId == primary.id && it.targetNoteId == otherId) ||
                    (it.sourceNoteId == otherId && it.targetNoteId == primary.id)
            }
            if (otherId != primary.id && !alreadyLinked) {
                val newSource = if (link.sourceNoteId == secondary.id) primary.id else link.sourceNoteId
                val newTarget = if (link.targetNoteId == secondary.id) primary.id else link.targetNoteId
                dao.insertNoteLink(
                    NoteLinkEntity(
                        sourceNoteId = newSource,
                        targetNoteId = newTarget,
                        createdAt = now
                    )
                )
            }
        }
        dao.deleteAllLinksForNote(secondary.id)

        // Move secondary note to archive or trash (preserving its version history for full safety)
        dao.updateNote(
            secondary.copy(
                isArchived = if (archiveSecondaryNote) true else secondary.isArchived,
                isTrashed = !archiveSecondaryNote,
                updatedAt = now
            )
        )

        // Update primary note
        val updatedPrimary = primary.copy(
            title = preview.mergedTitle.trim().ifEmpty { primary.title },
            content = preview.mergedContent,
            tagsCsv = normalizeTagsCsv(preview.mergedTagsCsv),
            attachmentsJson = mergedAttachmentsJson,
            isPinned = primary.isPinned || secondary.isPinned,
            updatedAt = now
        )
        dao.updateNote(updatedPrimary)
        syncWikiLinksForNote(updatedPrimary, createMissingNotesInOrbit = false)
        updatedPrimary
    }

    // -------------------------------------------------------------------------
    // Mandatory Preview & Confirmation: Applying Approved AI Proposals
    // -------------------------------------------------------------------------

    suspend fun applyApprovedAiProposal(proposal: PendingAiProposal): Boolean =
        withContext(Dispatchers.IO) {
            when (proposal) {
                is PendingAiProposal.TextDiffProposal -> applyTextDiffProposal(proposal)
                is PendingAiProposal.FolderRestructureProposal -> applyFolderRestructureProposal(proposal)
                is PendingAiProposal.Space3DLayoutProposal -> applySpace3DLayoutProposal(proposal)
            }
        }

    private suspend fun applyTextDiffProposal(proposal: PendingAiProposal.TextDiffProposal): Boolean {
        val current = dao.getNoteById(proposal.noteId) ?: return false
        // Mandatory rule: Save NoteVersionEntity BEFORE applying AI edit
        recordVersionSnapshot(current, "AI düzenlemesi öncesi (${proposal.summaryReason.take(40)})")

        val updated = current.copy(
            title = proposal.proposedTitle.trim().ifEmpty { current.title },
            content = proposal.proposedContent,
            updatedAt = System.currentTimeMillis()
        )
        dao.updateNote(updated)
        syncWikiLinksForNote(updated, createMissingNotesInOrbit = false)
        return true
    }

    private suspend fun applyFolderRestructureProposal(
        proposal: PendingAiProposal.FolderRestructureProposal
    ): Boolean {
        if (proposal.moves.isEmpty()) return false
        val now = System.currentTimeMillis()

        for (move in proposal.moves) {
            val note = dao.getNoteById(move.noteId) ?: continue
            // Mandatory rule: Save version snapshot before modifying note organization
            recordVersionSnapshot(
                note,
                "AI klasör düzenlemesi öncesi (${move.oldFolderName} -> ${move.newFolderName})"
            )

            val targetFolderId: Long? = if (
                move.newFolderName.isBlank() ||
                move.newFolderName.equals("Gelen Kutusu", ignoreCase = true) ||
                move.newFolderName.equals("Klasörsüz", ignoreCase = true)
            ) {
                null
            } else {
                val existingFolder = dao.getFolderByName(move.newFolderName.trim())
                if (existingFolder != null) {
                    existingFolder.id
                } else {
                    val nextSector = dao.getNextFolderSectorIndex()
                    val newFolder = FolderEntity(
                        name = move.newFolderName.trim(),
                        colorHex = pickEditorialColorForSector(nextSector),
                        sectorIndex = nextSector,
                        createdAt = now
                    )
                    dao.insertFolder(newFolder)
                }
            }

            dao.updateNote(
                note.copy(
                    folderId = targetFolderId,
                    isPositionLocked = false,
                    updatedAt = now
                )
            )
        }

        recalculateUnlockedPositions()
        return true
    }

    private suspend fun applySpace3DLayoutProposal(
        proposal: PendingAiProposal.Space3DLayoutProposal
    ): Boolean {
        if (proposal.ghostNodes.isEmpty()) return false
        val now = System.currentTimeMillis()

        for (ghost in proposal.ghostNodes) {
            val note = dao.getNoteById(ghost.noteId) ?: continue
            // Mandatory rule: Save version snapshot before applying AI 3D layout
            recordVersionSnapshot(
                note,
                "AI 3D yerleşim öncesi (${ghost.proposedPos.x.toInt()}, ${ghost.proposedPos.y.toInt()}, ${ghost.proposedPos.z.toInt()})"
            )
            dao.updateNotePosition(
                noteId = note.id,
                x = ghost.proposedPos.x,
                y = ghost.proposedPos.y,
                z = ghost.proposedPos.z,
                isLocked = true,
                updatedAt = now
            )
        }

        return true
    }

    // -------------------------------------------------------------------------
    // BYOK AI Chat Rooms (3 Separate Rooms in Room DB)
    // -------------------------------------------------------------------------

    fun hasValidAiApiKey(): Boolean = settingsStore?.hasValidApiKey() ?: false

    suspend fun sendAiChatMessage(
        provider: AiProvider,
        apiKey: String,
        modelName: String,
        roomType: AiChatRoomType,
        contextKey: String,
        userPrompt: String,
        activeNote: NoteEntity? = null,
        contextNotes: List<NoteEntity> = emptyList()
    ): Result<AiChatMessageEntity> = withContext(Dispatchers.IO) {
        val trimmedPrompt = userPrompt.trim()
        if (trimmedPrompt.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Boş mesaj gönderilemez."))
        }

        val history = dao.getChatMessagesByRoomSnapshot(roomType.name).filter { it.contextKey == contextKey }
        val allFolders = dao.getAllFoldersSnapshot()

        val userMsg = AiChatMessageEntity(
            roomType = roomType.name,
            contextKey = contextKey,
            role = "user",
            content = trimmedPrompt,
            proposalJson = null,
            createdAt = System.currentTimeMillis()
        )
        dao.insertChatMessage(userMsg)

        val aiResponse = aiClient.sendChatRequest(
            provider = provider,
            apiKey = apiKey,
            modelName = modelName,
            roomType = roomType,
            userPrompt = trimmedPrompt,
            chatHistory = history,
            activeNote = activeNote,
            contextNotes = contextNotes,
            allFolders = allFolders
        )

        aiResponse.fold(
            onSuccess = { replyResult ->
                val serializedProposal = replyResult.proposal?.toJsonString() ?: replyResult.rawProposalJson
                val assistantEntity = AiChatMessageEntity(
                    roomType = roomType.name,
                    contextKey = contextKey,
                    role = "assistant",
                    content = replyResult.replyText,
                    proposalJson = serializedProposal,
                    createdAt = System.currentTimeMillis()
                )
                val insertedId = dao.insertChatMessage(assistantEntity)
                Result.success(assistantEntity.copy(id = insertedId))
            },
            onFailure = { error ->
                dao.insertChatMessage(
                    AiChatMessageEntity(
                        roomType = roomType.name,
                        contextKey = contextKey,
                        role = "assistant",
                        content = "Hata: ${error.message ?: "API yanıtı alınamadı."}",
                        proposalJson = null,
                        createdAt = System.currentTimeMillis()
                    )
                )
                Result.failure(error)
            }
        )
    }

    suspend fun sendAiMessageInEditorRoom(
        noteId: Long,
        userPrompt: String,
        provider: AiProvider = settingsStore?.getCurrentProvider() ?: AiProvider.GEMINI,
        apiKey: String = settingsStore?.getCurrentApiKey() ?: "",
        modelName: String = settingsStore?.getCurrentModelName() ?: AiProvider.GEMINI.defaultModel
    ): Result<AiChatMessageEntity> = withContext(Dispatchers.IO) {
        val contextKey = "note_$noteId"
        val note = dao.getNoteById(noteId)
            ?: return@withContext Result.failure(IllegalStateException("Aktif not bulunamadı."))

        sendAiChatMessage(
            provider = provider,
            apiKey = apiKey,
            modelName = modelName,
            roomType = AiChatRoomType.EDITOR,
            contextKey = contextKey,
            userPrompt = userPrompt,
            activeNote = note,
            contextNotes = listOf(note)
        )
    }

    suspend fun sendAiMessageInSpace3DRoom(
        userPrompt: String,
        focusedNoteIds: List<Long> = emptyList(),
        provider: AiProvider = settingsStore?.getCurrentProvider() ?: AiProvider.GEMINI,
        apiKey: String = settingsStore?.getCurrentApiKey() ?: "",
        modelName: String = settingsStore?.getCurrentModelName() ?: AiProvider.GEMINI.defaultModel
    ): Result<AiChatMessageEntity> = withContext(Dispatchers.IO) {
        val contextKey = "space_global"
        val allActiveNotes = dao.getActiveNotesSnapshot()
        val contextNotes = if (focusedNoteIds.isNotEmpty()) {
            val focused = allActiveNotes.filter { it.id in focusedNoteIds }
            val others = allActiveNotes.filter { it.id !in focusedNoteIds }.take(20)
            focused + others
        } else {
            allActiveNotes.take(30)
        }

        sendAiChatMessage(
            provider = provider,
            apiKey = apiKey,
            modelName = modelName,
            roomType = AiChatRoomType.SPACE_3D,
            contextKey = contextKey,
            userPrompt = userPrompt,
            activeNote = contextNotes.firstOrNull(),
            contextNotes = contextNotes
        )
    }

    suspend fun sendAiMessageInGeneralFolderRoom(
        userPrompt: String,
        selectedFolderId: Long?,
        selectedPlanetNoteIds: List<Long>,
        provider: AiProvider = settingsStore?.getCurrentProvider() ?: AiProvider.GEMINI,
        apiKey: String = settingsStore?.getCurrentApiKey() ?: "",
        modelName: String = settingsStore?.getCurrentModelName() ?: AiProvider.GEMINI.defaultModel
    ): Result<AiChatMessageEntity> = withContext(Dispatchers.IO) {
        val contextKey = when {
            selectedPlanetNoteIds.isNotEmpty() -> "planets_${selectedPlanetNoteIds.sorted().joinToString("_")}"
            selectedFolderId != null -> "folder_$selectedFolderId"
            else -> "general_all"
        }

        val allActiveNotes = dao.getActiveNotesSnapshot()
        val contextNotes = when {
            selectedPlanetNoteIds.isNotEmpty() -> allActiveNotes.filter { it.id in selectedPlanetNoteIds }
            selectedFolderId != null -> allActiveNotes.filter { it.folderId == selectedFolderId }
            else -> allActiveNotes.take(25)
        }

        sendAiChatMessage(
            provider = provider,
            apiKey = apiKey,
            modelName = modelName,
            roomType = AiChatRoomType.GENERAL_FOLDER,
            contextKey = contextKey,
            userPrompt = userPrompt,
            activeNote = null,
            contextNotes = contextNotes
        )
    }

    fun parseStoredAiProposal(proposalJson: String?): PendingAiProposal? {
        if (proposalJson.isNullOrBlank()) return null
        return PendingAiProposal.fromJsonString(proposalJson) { oldText, newText ->
            MarkdownHelper.computeLineDiff(oldText, newText).map { line ->
                val mappedType = when (line.type) {
                    MarkdownHelper.DiffLineType.UNCHANGED -> DiffLineType.UNCHANGED
                    MarkdownHelper.DiffLineType.ADDED -> DiffLineType.ADDED
                    MarkdownHelper.DiffLineType.REMOVED -> DiffLineType.REMOVED
                }
                DiffLine(type = mappedType, text = line.text)
            }
        }
    }

    suspend fun clearAiChatHistory(roomType: AiChatRoomType, contextKey: String? = null): Unit =
        withContext(Dispatchers.IO) {
            if (contextKey != null) {
                dao.clearChatRoomContext(roomType.name, contextKey)
            } else {
                dao.clearChatRoom(roomType.name)
            }
        }

    // -------------------------------------------------------------------------
    // Local Attachments & JSON Database Backup / Restore
    // -------------------------------------------------------------------------

    suspend fun addAttachmentToNote(noteId: Long, sourceUri: Uri): NoteAttachment? =
        withContext(Dispatchers.IO) {
            val note = dao.getNoteById(noteId) ?: return@withContext null
            val copied = attachmentAndBackupManager.copyUriToLocalAttachments(sourceUri).getOrNull()
                ?: return@withContext null

            val existing = NoteAttachment.parseList(note.attachmentsJson).toMutableList()
            existing.add(copied)
            val updatedJson = NoteAttachment.serializeList(existing)

            dao.updateNote(
                note.copy(
                    attachmentsJson = updatedJson,
                    updatedAt = System.currentTimeMillis()
                )
            )
            copied
        }

    suspend fun removeAttachmentFromNote(noteId: Long, attachmentId: String): Boolean =
        withContext(Dispatchers.IO) {
            val note = dao.getNoteById(noteId) ?: return@withContext false
            val existing = NoteAttachment.parseList(note.attachmentsJson)
            val target = existing.find { it.id == attachmentId } ?: return@withContext false

            attachmentAndBackupManager.deleteLocalAttachmentFile(target)
            val remaining = existing.filterNot { it.id == attachmentId }
            dao.updateNote(
                note.copy(
                    attachmentsJson = NoteAttachment.serializeList(remaining),
                    updatedAt = System.currentTimeMillis()
                )
            )
            true
        }

    fun getShareableAttachmentUri(attachment: NoteAttachment): Uri? =
        attachmentAndBackupManager.getAttachmentContentUri(attachment)

    fun getShareableAttachmentUri(relativePath: String): Uri? {
        val file = File(relativePath)
        val dummy = NoteAttachment(
            id = relativePath,
            fileName = file.name,
            localRelativePath = relativePath,
            mimeType = "application/octet-stream",
            isImage = false,
            sizeBytes = 0L,
            addedAt = 0L
        )
        return attachmentAndBackupManager.getAttachmentContentUri(dummy)
    }

    fun resolveAttachmentFile(attachment: NoteAttachment): File =
        attachmentAndBackupManager.resolveAttachmentFile(attachment)

    suspend fun createInternalBackupFile(): Result<Pair<File, BackupSummary>> =
        attachmentAndBackupManager.exportBackupToLocalFile(dao)

    suspend fun exportBackupToUri(destinationUri: Uri): Result<BackupSummary> =
        attachmentAndBackupManager.exportBackupToUri(dao, destinationUri)

    suspend fun importBackupFromUri(
        sourceUri: Uri,
        clearExisting: Boolean = false
    ): Result<BackupSummary> =
        attachmentAndBackupManager.importBackupFromUri(dao, sourceUri, clearExisting)

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun normalizeTagsCsv(raw: String): String {
        return raw.split(",")
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .joinToString(",")
    }

    private fun pickEditorialColorForSector(sectorIndex: Int): String {
        val calmPalette = listOf(
            "#5A6B5C", // Adaçayı yeşili
            "#7A6855", // Sıcak toprak
            "#5B6E7A", // Arduvaz mavisi
            "#8C6D62", // Kiremit kil
            "#6B6575", // Soluk mürdüm
            "#6D7861"  // Zeytin yaprağı
        )
        return calmPalette[sectorIndex.coerceAtLeast(0) % calmPalette.size]
    }
}
