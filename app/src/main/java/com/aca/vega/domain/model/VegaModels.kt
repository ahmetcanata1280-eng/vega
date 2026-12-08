package com.aca.vega.domain.model

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.sqrt

enum class AppMode {
    NORMAL,
    SPACE_3D
}

enum class NormalViewType {
    LIST,
    GRID,
    FOLDER_TREE
}

enum class NoteFilterScope {
    ACTIVE,
    PINNED,
    ARCHIVED,
    TRASH
}

enum class EditorViewMode {
    WRITE,
    FOCUS,
    READ
}

enum class CelestialBodyType {
    PLANET,
    STAR,
    SATELLITE
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AiProvider(val displayName: String, val defaultModel: String, val suggestedModels: List<String>) {
    GEMINI(
        displayName = "Google Gemini",
        defaultModel = "gemini-3.5-flash",
        suggestedModels = listOf("gemini-3.5-flash", "gemini-3.5-flash-lite", "gemini-2.5-pro")
    ),
    OPENAI(
        displayName = "OpenAI",
        defaultModel = "gpt-4o-mini",
        suggestedModels = listOf("gpt-4o-mini", "gpt-4o", "o3-mini")
    ),
    ANTHROPIC(
        displayName = "Anthropic Claude",
        defaultModel = "claude-3-5-haiku-latest",
        suggestedModels = listOf("claude-3-5-haiku-latest", "claude-3-7-sonnet-latest", "claude-3-5-sonnet-latest")
    )
}

enum class AiChatRoomType(val title: String, val subtitle: String) {
    EDITOR("Not Editörü Sohbeti", "Aktif notu düzenle, özetle veya yeniden yaz"),
    SPACE_3D("3D Uzay Sohbeti", "Takımyıldızlarını ve 3D yerleşimi analiz et"),
    GENERAL_FOLDER("Genel / Klasör Sohbeti", "Seçili klasör veya 3-4 gezegen üzerinden sentez yap")
}

enum class SpaceInteractionMode {
    EXPLORE,
    DRAG_NODE,
    LINK_WITH_TARGET,
    MERGE_WITH_TARGET
}

data class Vec3(
    val x: Float,
    val y: Float,
    val z: Float
) {
    operator fun plus(other: Vec3): Vec3 = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3): Vec3 = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float): Vec3 = Vec3(x * scalar, y * scalar, z * scalar)

    fun distanceTo(other: Vec3): Float {
        val dx = x - other.x
        val dy = y - other.y
        val dz = z - other.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    fun lerp(target: Vec3, fraction: Float): Vec3 {
        val t = fraction.coerceIn(0f, 1f)
        return Vec3(
            x = x + (target.x - x) * t,
            y = y + (target.y - y) * t,
            z = z + (target.z - z) * t
        )
    }

    companion object {
        val ZERO = Vec3(0f, 0f, 0f)
    }
}

data class Camera3DState(
    val yawRadians: Float = 0.48f,
    val pitchRadians: Float = 0.36f,
    val zoom: Float = 1.0f,
    val target: Vec3 = Vec3.ZERO,
    val panOffsetX: Float = 0f,
    val panOffsetY: Float = 0f
)

data class ProjectedPoint2D(
    val screenX: Float,
    val screenY: Float,
    val depthZ: Float,
    val scale: Float,
    val isVisible: Boolean
)

data class SpaceNodeRenderModel(
    val noteId: Long,
    val title: String,
    val snippet: String,
    val folderId: Long?,
    val folderName: String,
    val folderColorHex: String,
    val tags: List<String>,
    val position: Vec3,
    val bodyType: CelestialBodyType,
    val totalLinkCount: Int,
    val isPinned: Boolean,
    val isPositionLocked: Boolean,
    val baseRadiusDp: Float
)

data class SpaceEdgeRenderModel(
    val sourceNoteId: Long,
    val targetNoteId: Long,
    val sourcePos: Vec3,
    val targetPos: Vec3,
    val isHighlighted: Boolean = false
)

data class SpaceSectorLabelModel(
    val folderId: Long?,
    val name: String,
    val colorHex: String,
    val centerPos: Vec3,
    val noteCount: Int
)

data class GhostNodePreview(
    val noteId: Long,
    val title: String,
    val currentPos: Vec3,
    val proposedPos: Vec3,
    val bodyType: CelestialBodyType
)

data class NoteAttachment(
    val id: String,
    val fileName: String,
    val localRelativePath: String,
    val mimeType: String,
    val isImage: Boolean,
    val sizeBytes: Long,
    val addedAt: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("fileName", fileName)
        put("localRelativePath", localRelativePath)
        put("mimeType", mimeType)
        put("isImage", isImage)
        put("sizeBytes", sizeBytes)
        put("addedAt", addedAt)
    }

    companion object {
        fun fromJson(obj: JSONObject): NoteAttachment = NoteAttachment(
            id = obj.optString("id"),
            fileName = obj.optString("fileName"),
            localRelativePath = obj.optString("localRelativePath"),
            mimeType = obj.optString("mimeType", "application/octet-stream"),
            isImage = obj.optBoolean("isImage", false),
            sizeBytes = obj.optLong("sizeBytes", 0L),
            addedAt = obj.optLong("addedAt", System.currentTimeMillis())
        )

        fun parseList(jsonStr: String): List<NoteAttachment> {
            if (jsonStr.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(jsonStr)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i)
                        if (obj != null) add(fromJson(obj))
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun serializeList(list: List<NoteAttachment>): String {
            if (list.isEmpty()) return "[]"
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }
    }
}

data class DiffLine(
    val type: DiffLineType,
    val text: String
)

enum class DiffLineType {
    UNCHANGED,
    ADDED,
    REMOVED
}

data class MergeNotesPreview(
    val primaryNoteId: Long,
    val secondaryNoteId: Long,
    val primaryTitle: String,
    val secondaryTitle: String,
    val mergedTitle: String,
    val originalPrimaryContent: String,
    val mergedContent: String,
    val mergedTagsCsv: String,
    val diffLines: List<DiffLine>
)

sealed interface PendingAiProposal {
    val summaryReason: String

    data class TextDiffProposal(
        val noteId: Long,
        val originalTitle: String,
        val proposedTitle: String,
        val originalContent: String,
        val proposedContent: String,
        override val summaryReason: String,
        val diffLines: List<DiffLine>
    ) : PendingAiProposal

    data class FolderAssignmentMove(
        val noteId: Long,
        val noteTitle: String,
        val oldFolderName: String,
        val newFolderName: String
    )

    data class FolderRestructureProposal(
        val moves: List<FolderAssignmentMove>,
        override val summaryReason: String
    ) : PendingAiProposal

    data class Space3DLayoutProposal(
        val ghostNodes: List<GhostNodePreview>,
        override val summaryReason: String
    ) : PendingAiProposal

    fun toJsonString(): String {
        val root = JSONObject()
        root.put("summaryReason", summaryReason)
        when (this) {
            is TextDiffProposal -> {
                root.put("type", "TEXT_DIFF")
                root.put("noteId", noteId)
                root.put("originalTitle", originalTitle)
                root.put("proposedTitle", proposedTitle)
                root.put("originalContent", originalContent)
                root.put("proposedContent", proposedContent)
            }
            is FolderRestructureProposal -> {
                root.put("type", "FOLDER_RESTRUCTURE")
                val arr = JSONArray()
                moves.forEach { move ->
                    arr.put(JSONObject().apply {
                        put("noteId", move.noteId)
                        put("noteTitle", move.noteTitle)
                        put("oldFolderName", move.oldFolderName)
                        put("newFolderName", move.newFolderName)
                    })
                }
                root.put("moves", arr)
            }
            is Space3DLayoutProposal -> {
                root.put("type", "SPACE_3D_LAYOUT")
                val arr = JSONArray()
                ghostNodes.forEach { g ->
                    arr.put(JSONObject().apply {
                        put("noteId", g.noteId)
                        put("title", g.title)
                        put("curX", g.currentPos.x.toDouble())
                        put("curY", g.currentPos.y.toDouble())
                        put("curZ", g.currentPos.z.toDouble())
                        put("propX", g.proposedPos.x.toDouble())
                        put("propY", g.proposedPos.y.toDouble())
                        put("propZ", g.proposedPos.z.toDouble())
                        put("bodyType", g.bodyType.name)
                    })
                }
                root.put("ghostNodes", arr)
            }
        }
        return root.toString()
    }

    companion object {
        fun fromJsonString(
            jsonStr: String?,
            diffComputer: (String, String) -> List<DiffLine>
        ): PendingAiProposal? {
            if (jsonStr.isNullOrBlank()) return null
            return try {
                val root = JSONObject(jsonStr)
                val type = root.optString("type")
                val reason = root.optString("summaryReason", "AI Önerisi")
                when (type) {
                    "TEXT_DIFF" -> {
                        val origContent = root.optString("originalContent")
                        val propContent = root.optString("proposedContent")
                        TextDiffProposal(
                            noteId = root.optLong("noteId"),
                            originalTitle = root.optString("originalTitle"),
                            proposedTitle = root.optString("proposedTitle"),
                            originalContent = origContent,
                            proposedContent = propContent,
                            summaryReason = reason,
                            diffLines = diffComputer(origContent, propContent)
                        )
                    }
                    "FOLDER_RESTRUCTURE" -> {
                        val arr = root.optJSONArray("moves") ?: JSONArray()
                        val moves = buildList {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                add(
                                    FolderAssignmentMove(
                                        noteId = obj.optLong("noteId"),
                                        noteTitle = obj.optString("noteTitle"),
                                        oldFolderName = obj.optString("oldFolderName", "Gelen Kutusu"),
                                        newFolderName = obj.optString("newFolderName", "Gelen Kutusu")
                                    )
                                )
                            }
                        }
                        if (moves.isEmpty()) null else FolderRestructureProposal(moves, reason)
                    }
                    "SPACE_3D_LAYOUT" -> {
                        val arr = root.optJSONArray("ghostNodes") ?: JSONArray()
                        val nodes = buildList {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                val bt = runCatching {
                                    CelestialBodyType.valueOf(obj.optString("bodyType", "STAR"))
                                }.getOrDefault(CelestialBodyType.STAR)
                                add(
                                    GhostNodePreview(
                                        noteId = obj.optLong("noteId"),
                                        title = obj.optString("title"),
                                        currentPos = Vec3(
                                            obj.optDouble("curX", 0.0).toFloat(),
                                            obj.optDouble("curY", 0.0).toFloat(),
                                            obj.optDouble("curZ", 0.0).toFloat()
                                        ),
                                        proposedPos = Vec3(
                                            obj.optDouble("propX", 0.0).toFloat(),
                                            obj.optDouble("propY", 0.0).toFloat(),
                                            obj.optDouble("propZ", 0.0).toFloat()
                                        ),
                                        bodyType = bt
                                    )
                                )
                            }
                        }
                        if (nodes.isEmpty()) null else Space3DLayoutProposal(nodes, reason)
                    }
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}