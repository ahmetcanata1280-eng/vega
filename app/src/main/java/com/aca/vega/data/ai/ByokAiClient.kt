package com.aca.vega.data.ai

import com.aca.vega.data.local.AiChatMessageEntity
import com.aca.vega.data.local.FolderEntity
import com.aca.vega.data.local.NoteEntity
import com.aca.vega.domain.markdown.MarkdownHelper
import com.aca.vega.domain.model.AiChatRoomType
import com.aca.vega.domain.model.AiProvider
import com.aca.vega.domain.model.CelestialBodyType
import com.aca.vega.domain.model.DiffLine
import com.aca.vega.domain.model.DiffLineType
import com.aca.vega.domain.model.GhostNodePreview
import com.aca.vega.domain.model.PendingAiProposal
import com.aca.vega.domain.model.Vec3
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AiReplyResult(
    val replyText: String,
    val proposal: PendingAiProposal? = null,
    val rawProposalJson: String? = null
)

class ByokAiClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    suspend fun sendChatRequest(
        provider: AiProvider,
        apiKey: String,
        modelName: String,
        roomType: AiChatRoomType,
        userPrompt: String,
        chatHistory: List<AiChatMessageEntity>,
        activeNote: NoteEntity? = null,
        contextNotes: List<NoteEntity> = emptyList(),
        allFolders: List<FolderEntity> = emptyList()
    ): Result<AiReplyResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "API anahtarı girilmemiş. Vega %100 çevrimdışı modda çalışıyor ve hiçbir internet isteği göndermiyor. AI asistanını kullanmak için Ayarlar ekranından kendi API anahtarınızı (BYOK) girebilirsiniz."
                )
            )
        }

        val cleanModel = modelName.trim().ifEmpty { provider.defaultModel }
        val systemInstruction = buildSystemPrompt(
            roomType = roomType,
            activeNote = activeNote,
            contextNotes = contextNotes,
            allFolders = allFolders
        )

        val recentHistory = chatHistory.takeLast(8)

        try {
            val rawResponseText = when (provider) {
                AiProvider.GEMINI -> executeGeminiCall(
                    apiKey = cleanKey,
                    model = cleanModel,
                    systemPrompt = systemInstruction,
                    history = recentHistory,
                    userMessage = userPrompt
                )
                AiProvider.OPENAI -> executeOpenAiCall(
                    apiKey = cleanKey,
                    model = cleanModel,
                    systemPrompt = systemInstruction,
                    history = recentHistory,
                    userMessage = userPrompt
                )
                AiProvider.ANTHROPIC -> executeAnthropicCall(
                    apiKey = cleanKey,
                    model = cleanModel,
                    systemPrompt = systemInstruction,
                    history = recentHistory,
                    userMessage = userPrompt
                )
            }

            val parsed = parseAiResponseAndProposal(
                rawText = rawResponseText,
                activeNote = activeNote,
                contextNotes = contextNotes,
                allFolders = allFolders
            )
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(
                IOException(
                    "AI isteği tamamlanamadı (${provider.displayName}): ${e.localizedMessage ?: "Bilinmeyen ağ veya protokol hatası"}",
                    e
                )
            )
        }
    }

    private fun executeGeminiCall(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<AiChatMessageEntity>,
        userMessage: String
    ): String {
        val cleanKey = apiKey.filter { !it.isWhitespace() }
        if (cleanKey.isEmpty()) throw IOException("API anahtarı boş. Ayarlardan geçerli bir Gemini anahtarı girin.")
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"

        val mergedTurns = mutableListOf<Pair<String, StringBuilder>>()
        for (msg in history) {
            if (msg.role == "assistant" && msg.content.startsWith("Hata:")) continue
            val role = if (msg.role == "assistant") "model" else "user"
            if (mergedTurns.isNotEmpty() && mergedTurns.last().first == role) {
                mergedTurns.last().second.appendLine().append(msg.content)
            } else {
                mergedTurns.add(role to StringBuilder(msg.content))
            }
        }
        if (mergedTurns.isNotEmpty() && mergedTurns.last().first == "user") {
            mergedTurns.last().second.appendLine().append(userMessage)
        } else {
            mergedTurns.add("user" to StringBuilder(userMessage))
        }
        while (mergedTurns.isNotEmpty() && mergedTurns.first().first != "user") {
            mergedTurns.removeAt(0)
        }

        val contentsArray = JSONArray()
        for ((role, textSb) in mergedTurns) {
            val parts = JSONArray().put(JSONObject().put("text", textSb.toString()))
            contentsArray.put(JSONObject().put("role", role).put("parts", parts))
        }

        val systemInstructionObj = JSONObject().put(
            "parts",
            JSONArray().put(JSONObject().put("text", systemPrompt))
        )

        val generationConfig = JSONObject()
            .put("temperature", 0.35)
            .put("maxOutputTokens", 4096)

        val payload = JSONObject()
            .put("systemInstruction", systemInstructionObj)
            .put("contents", contentsArray)
            .put("generationConfig", generationConfig)

        val request = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .header("x-goog-api-key", cleanKey)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: ${extractErrorMessage(bodyStr)}")
            }
            val json = JSONObject(bodyStr)
            val candidates = json.optJSONArray("candidates")
                ?: throw IOException("Gemini yanıtında 'candidates' bulunamadı.")
            if (candidates.length() == 0) {
                throw IOException("Gemini boş aday yanıtı döndürdü.")
            }
            val firstCandidate = candidates.getJSONObject(0)
            val contentObj = firstCandidate.optJSONObject("content")
                ?: throw IOException("Gemini yanıtında 'content' alanı yok.")
            val parts = contentObj.optJSONArray("parts")
                ?: throw IOException("Gemini yanıtında 'parts' alanı yok.")
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i)
                if (part != null && part.has("text")) {
                    sb.append(part.getString("text"))
                }
            }
            return sb.toString().trim()
        }
    }

    private fun executeOpenAiCall(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<AiChatMessageEntity>,
        userMessage: String
    ): String {
        val url = "https://api.openai.com/v1/chat/completions"

        val messagesArray = JSONArray()
        messagesArray.put(
            JSONObject()
                .put("role", "system")
                .put("content", systemPrompt)
        )
        for (msg in history) {
            val role = if (msg.role == "assistant") "assistant" else "user"
            messagesArray.put(
                JSONObject()
                    .put("role", role)
                    .put("content", msg.content)
            )
        }
        messagesArray.put(
            JSONObject()
                .put("role", "user")
                .put("content", userMessage)
        )

        val payload = JSONObject()
            .put("model", model)
            .put("messages", messagesArray)
            .put("temperature", 0.35)

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: ${extractErrorMessage(bodyStr)}")
            }
            val json = JSONObject(bodyStr)
            val choices = json.optJSONArray("choices")
                ?: throw IOException("OpenAI yanıtında 'choices' bulunamadı.")
            if (choices.length() == 0) {
                throw IOException("OpenAI boş yanıt döndürdü.")
            }
            val messageObj = choices.getJSONObject(0).optJSONObject("message")
                ?: throw IOException("OpenAI yanıtında 'message' bulunamadı.")
            return messageObj.optString("content", "").trim()
        }
    }

    private fun executeAnthropicCall(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<AiChatMessageEntity>,
        userMessage: String
    ): String {
        val url = "https://api.anthropic.com/v1/messages"

        val messagesArray = JSONArray()
        for (msg in history) {
            val role = if (msg.role == "assistant") "assistant" else "user"
            if (msg.content.isNotBlank()) {
                messagesArray.put(
                    JSONObject()
                        .put("role", role)
                        .put("content", msg.content)
                )
            }
        }
        messagesArray.put(
            JSONObject()
                .put("role", "user")
                .put("content", userMessage)
        )

        val payload = JSONObject()
            .put("model", model)
            .put("max_tokens", 4096)
            .put("system", systemPrompt)
            .put("messages", messagesArray)
            .put("temperature", 0.35)

        val request = Request.Builder()
            .url(url)
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: ${extractErrorMessage(bodyStr)}")
            }
            val json = JSONObject(bodyStr)
            val contentArr = json.optJSONArray("content")
                ?: throw IOException("Anthropic yanıtında 'content' dizisi bulunamadı.")
            val sb = StringBuilder()
            for (i in 0 until contentArr.length()) {
                val item = contentArr.optJSONObject(i)
                if (item != null && item.optString("type") == "text") {
                    sb.append(item.optString("text", ""))
                }
            }
            return sb.toString().trim()
        }
    }

    private fun buildSystemPrompt(
        roomType: AiChatRoomType,
        activeNote: NoteEntity?,
        contextNotes: List<NoteEntity>,
        allFolders: List<FolderEntity>
    ): String {
        val folderSummary = if (allFolders.isEmpty()) {
            "Klasör yok (Tüm notlar Gelen Kutusu'nda)."
        } else {
            allFolders.joinToString(", ") { "[ID:${it.id}] ${it.name} (Sektör:${it.sectorIndex})" }
        }

        return when (roomType) {
            AiChatRoomType.EDITOR -> {
                val noteContext = if (activeNote != null) {
                    """
                    AKTİF NOT BİLGİSİ:
                    - Not ID: ${activeNote.id}
                    - Başlık: ${activeNote.title}
                    - Etiketler: ${activeNote.tagsCsv}
                    - Mevcut İçerik (Markdown):
                    ---
                    ${activeNote.content}
                    ---
                    """.trimIndent()
                } else {
                    "Şu anda seçili bir aktif not bulunmuyor."
                }

                """
                Sen Vega (vega-not) bilgi yönetim uygulamasının editoryal, sakin ve özenli "Not Editörü Asistanı"sın.
                Yanıtlarını her zaman Türkçe, net ve editoryal bir üslupla ver.
                
                $noteContext
                
                ÖNEMLİ KURAL (ZORUNLU ÖNİZLEME VE DIFF ONAYI):
                Eğer kullanıcı senden aktif notu yeniden yazmanı, düzenlemeni, özetleyip nota eklemeni, biçimlendirmeni veya metinde değişiklik yapmanı isterse:
                1. Önce kullanıcıya yaptığın düzenlemeyi kısaca açıkla.
                2. Ardından yanıtının EN SONUNA aşağıdaki ```vega_proposal ... ``` kod bloğunu KESİNLİKLE ekle (kullanıcı bu blok sayesinde Diff/Önizleme ekranında onay verecek):
                
                ```vega_proposal
                {
                  "type": "TEXT_DIFF",
                  "noteId": ${activeNote?.id ?: 0},
                  "proposedTitle": "Önerilen Başlık",
                  "proposedContent": "Önerilen tam Markdown içeriği (satır sonları \\n ile)",
                  "summary": "Yapılan düzenlemenin tek cümlelik özeti"
                }
                ```
                Sadece sohbet sorusu sorulduysa ve notun değiştirilmesi istenmediyse `vega_proposal` bloğu ekleme.
                """.trimIndent()
            }

            AiChatRoomType.SPACE_3D -> {
                val notesSnapshot = contextNotes.take(25).joinToString("\n") { n ->
                    "- ID:${n.id} | Başlık: \"${n.title}\" | KlasörID:${n.folderId ?: "Yok"} | Konum:(x=${n.posX.toInt()}, y=${n.posY.toInt()}, z=${n.posZ.toInt()}) | Kilitli:${n.isPositionLocked}"
                }

                """
                Sen Vega uygulamasının "3D Not Uzayı Mimarı" asistanısın.
                Vega'da notlar 3D uzayda klasör sektörlerine ve Altın Spiral yörüngelerine göre Gezegen, Yıldız ve Uydu olarak dizilir (koordinat aralığı X, Y: -450 ile +450, Z: -180 ile +180 arasıdır).
                
                MEVCUT KLASÖRLER:
                $folderSummary
                
                3D UZAYDAKİ NOTLAR (Örneklem):
                $notesSnapshot
                
                ÖNEMLİ KURAL (HAYALET ÖNİZLEME / GHOST PREVIEW):
                Eğer kullanıcı senden notların 3D uzaydaki yerleşimini yeniden düzenlemeni, belirli notları birbirine yaklaştırmanı, kümelemeni veya 3D konum önerisi yapmanı isterse:
                1. Önce mantığını Türkçe olarak açıkla.
                2. Yanıtının EN SONUNA aşağıdaki ```vega_proposal ... ``` JSON bloğunu ekle (bu blok 3D uzayda Hayalet Önizleme / Ghost Preview katmanı oluşturur):
                
                ```vega_proposal
                {
                  "type": "SPACE_3D_LAYOUT",
                  "summary": "3D yerleşim önerisinin kısa açıklaması",
                  "nodes": [
                    {
                      "noteId": 1,
                      "proposedX": 120.0,
                      "proposedY": -85.0,
                      "proposedZ": 25.0,
                      "reason": "İlgili küme merkezi"
                    }
                  ]
                }
                ```
                Sadece bilgi veya analiz sorulduysa `vega_proposal` bloğu üretme.
                """.trimIndent()
            }

            AiChatRoomType.GENERAL_FOLDER -> {
                val selectedNotesText = if (contextNotes.isEmpty()) {
                    "Seçili bağlam notu yok."
                } else {
                    contextNotes.take(20).joinToString("\n") { n ->
                        val folderName = allFolders.find { it.id == n.folderId }?.name ?: "Gelen Kutusu"
                        val snippet = n.content.replace("\n", " ").take(140)
                        "- ID:${n.id} | Başlık: \"${n.title}\" | Mevcut Klasör: \"$folderName\" | Etiketler: [${n.tagsCsv}] | Özet: $snippet"
                    }
                }

                """
                Sen Vega uygulamasının "Genel Bilgi ve Klasör/Gezegen Organizasyon Asistanı"sın.
                Kullanıcı sana seçtiği bir klasörü veya 3-4 gezegen/yıldız notu bağlam olarak gönderdi.
                
                MEVCUT KLASÖRLER:
                $folderSummary
                
                SEÇİLİ BAĞLAM NOTLARI:
                $selectedNotesText
                
                ÖNEMLİ KURAL (ESKİ YAPI -> YENİ YAPI KLASÖR ÖNİZLEMESİ):
                Eğer kullanıcı senden notları sınıflandırmanı, yeni veya mevcut klasörlere taşımanı ya da klasör yapısını yeniden düzenlemeni isterse:
                1. Önerini ve gerekçeni Türkçe açıkla.
                2. Yanıtının EN SONUNA aşağıdaki ```vega_proposal ... ``` JSON bloğunu ekle (kullanıcı Eski Yapı -> Yeni Yapı karşılaştırma ekranında onaylayacaktır):
                
                ```vega_proposal
                {
                  "type": "FOLDER_RESTRUCTURE",
                  "summary": "Klasör yeniden yapılandırma özeti",
                  "moves": [
                    {
                      "noteId": 1,
                      "targetFolderName": "Önerilen Klasör Adı",
                      "createNewFolder": true
                    }
                  ]
                }
                ```
                Sadece notların içeriği hakkında soru sorulduysa veya sentez istendiyse `vega_proposal` bloğu ekleme.
                """.trimIndent()
            }
        }
    }

    fun parseAiResponseAndProposal(
        rawText: String,
        activeNote: NoteEntity?,
        contextNotes: List<NoteEntity>,
        allFolders: List<FolderEntity>
    ): AiReplyResult {
        val blockRegex = Regex("```vega_proposal\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
        val match = blockRegex.find(rawText)

        if (match == null) {
            return AiReplyResult(replyText = rawText.trim(), proposal = null, rawProposalJson = null)
        }

        val jsonPart = match.groupValues[1].trim()
        val cleanReply = rawText.removeRange(match.range).trim()
            .ifEmpty { "Öneriniz hazırlandı. Lütfen önizleme ekranından kontrol edip onaylayın." }

        val proposal = parseProposalFromJson(
            jsonString = jsonPart,
            activeNote = activeNote,
            contextNotes = contextNotes,
            allFolders = allFolders
        )

        return AiReplyResult(
            replyText = cleanReply,
            proposal = proposal,
            rawProposalJson = proposal?.toJsonString()
        )
    }

    fun parseProposalFromJson(
        jsonString: String,
        activeNote: NoteEntity?,
        contextNotes: List<NoteEntity>,
        allFolders: List<FolderEntity>
    ): PendingAiProposal? {
        PendingAiProposal.fromJsonString(jsonString, ::computeModelDiffLines)?.let { return it }

        return try {
            val obj = JSONObject(jsonString)
            val type = obj.optString("type", "").uppercase()
            val summary = obj.optString("summary", obj.optString("summaryReason", "AI Değişiklik Önerisi"))

            val allKnownNotes = buildMap {
                contextNotes.forEach { put(it.id, it) }
                if (activeNote != null) put(activeNote.id, activeNote)
            }
            val folderMapById = allFolders.associateBy { it.id }

            when (type) {
                "TEXT_DIFF" -> {
                    val requestedId = obj.optLong("noteId", activeNote?.id ?: 0L)
                    val targetNote = allKnownNotes[requestedId] ?: activeNote
                    val noteId = targetNote?.id ?: requestedId
                    val originalTitle = targetNote?.title ?: obj.optString("originalTitle", "")
                    val originalContent = targetNote?.content ?: obj.optString("originalContent", "")
                    val proposedTitle = obj.optString("proposedTitle", originalTitle).ifBlank { originalTitle }
                    val proposedContent = obj.optString("proposedContent", "").ifBlank { return null }

                    PendingAiProposal.TextDiffProposal(
                        noteId = noteId,
                        originalTitle = originalTitle,
                        proposedTitle = proposedTitle,
                        originalContent = originalContent,
                        proposedContent = proposedContent,
                        summaryReason = summary,
                        diffLines = computeModelDiffLines(originalContent, proposedContent)
                    )
                }

                "FOLDER_RESTRUCTURE" -> {
                    val movesArr = obj.optJSONArray("moves") ?: return null
                    val moveItems = mutableListOf<PendingAiProposal.FolderAssignmentMove>()

                    for (i in 0 until movesArr.length()) {
                        val m = movesArr.optJSONObject(i) ?: continue
                        val noteId = m.optLong("noteId", -1L)
                        val note = allKnownNotes[noteId]
                        val targetFolder = m.optString(
                            "targetFolderName",
                            m.optString("newFolderName", "")
                        ).trim()
                        if (targetFolder.isEmpty()) continue

                        val noteTitle = note?.title ?: m.optString("noteTitle", "Not #$noteId")
                        val oldFolderName = note?.folderId?.let { folderMapById[it]?.name }
                            ?: m.optString("oldFolderName", "Gelen Kutusu")

                        moveItems.add(
                            PendingAiProposal.FolderAssignmentMove(
                                noteId = note?.id ?: noteId,
                                noteTitle = noteTitle,
                                oldFolderName = oldFolderName,
                                newFolderName = targetFolder
                            )
                        )
                    }

                    if (moveItems.isEmpty()) null else PendingAiProposal.FolderRestructureProposal(
                        moves = moveItems,
                        summaryReason = summary
                    )
                }

                "SPACE_3D_LAYOUT" -> {
                    val nodesArr = obj.optJSONArray("nodes") ?: obj.optJSONArray("ghostNodes") ?: return null
                    val ghostNodes = mutableListOf<GhostNodePreview>()

                    for (i in 0 until nodesArr.length()) {
                        val n = nodesArr.optJSONObject(i) ?: continue
                        val noteId = n.optLong("noteId", -1L)
                        val note = allKnownNotes[noteId] ?: continue

                        val px = n.optDouble("proposedX", n.optDouble("propX", note.posX.toDouble()))
                            .toFloat().coerceIn(-650f, 650f)
                        val py = n.optDouble("proposedY", n.optDouble("propY", note.posY.toDouble()))
                            .toFloat().coerceIn(-650f, 650f)
                        val pz = n.optDouble("proposedZ", n.optDouble("propZ", note.posZ.toDouble()))
                            .toFloat().coerceIn(-350f, 350f)

                        val bodyType = when {
                            note.isPinned || note.content.length >= 600 -> CelestialBodyType.PLANET
                            note.content.length >= 160 -> CelestialBodyType.STAR
                            else -> CelestialBodyType.SATELLITE
                        }

                        ghostNodes.add(
                            GhostNodePreview(
                                noteId = note.id,
                                title = note.title,
                                currentPos = Vec3(note.posX, note.posY, note.posZ),
                                proposedPos = Vec3(px, py, pz),
                                bodyType = bodyType
                            )
                        )
                    }

                    if (ghostNodes.isEmpty()) null else PendingAiProposal.Space3DLayoutProposal(
                        ghostNodes = ghostNodes,
                        summaryReason = summary
                    )
                }

                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun computeModelDiffLines(oldText: String, newText: String): List<DiffLine> {
        return MarkdownHelper.computeLineDiff(oldText, newText).map { line ->
            val mappedType = when (line.type) {
                MarkdownHelper.DiffLineType.ADDED -> DiffLineType.ADDED
                MarkdownHelper.DiffLineType.REMOVED -> DiffLineType.REMOVED
                MarkdownHelper.DiffLineType.UNCHANGED -> DiffLineType.UNCHANGED
            }
            DiffLine(type = mappedType, text = line.text)
        }
    }

    private fun extractErrorMessage(bodyStr: String): String {
        if (bodyStr.isBlank()) return "Sunucudan boş hata yanıtı döndü."
        return try {
            val json = JSONObject(bodyStr)
            val errObj = json.optJSONObject("error")
            if (errObj != null) {
                errObj.optString("message", bodyStr.take(240))
            } else {
                json.optString("message", bodyStr.take(240))
            }
        } catch (_: Exception) {
            bodyStr.take(240)
        }
    }
}
