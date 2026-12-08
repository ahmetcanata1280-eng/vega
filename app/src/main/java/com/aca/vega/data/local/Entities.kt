package com.aca.vega.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aca.vega.domain.model.NoteAttachment
import com.aca.vega.domain.model.Vec3

@Entity(
    tableName = "folders",
    indices = [
        Index(value = ["sectorIndex"]),
        Index(value = ["name"])
    ]
)
data class FolderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val colorHex: String = "#5A6B5C",
    val sectorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["isTrashed", "isArchived", "isPinned"]),
        Index(value = ["updatedAt"]),
        Index(value = ["title"])
    ]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val content: String,
    val folderId: Long? = null,
    val tagsCsv: String = "",
    val posX: Float = 0f,
    val posY: Float = 0f,
    val posZ: Float = 0f,
    val isPositionLocked: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val attachmentsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun positionVec3(): Vec3 = Vec3(posX, posY, posZ)

    fun tagList(): List<String> = tagsCsv
        .split(",")
        .map { it.trim().removePrefix("#").trim() }
        .filter { it.isNotEmpty() }
        .distinct()

    fun attachments(): List<NoteAttachment> = NoteAttachment.parseList(attachmentsJson)

    companion object {
        fun normalizeTagsCsv(rawTags: String): String = rawTags
            .split(",", ";")
            .map { it.trim().removePrefix("#").trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",")

        fun normalizeTagsList(tags: List<String>): String = tags
            .map { it.trim().removePrefix("#").trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",")
    }
}

@Entity(
    tableName = "note_links",
    primaryKeys = ["sourceNoteId", "targetNoteId"],
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceNoteId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetNoteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sourceNoteId"]),
        Index(value = ["targetNoteId"])
    ]
)
data class NoteLinkEntity(
    val sourceNoteId: Long,
    val targetNoteId: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "note_versions",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["noteId"]),
        Index(value = ["createdAt"])
    ]
)
data class NoteVersionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val noteId: Long,
    val titleSnapshot: String,
    val contentSnapshot: String,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "templates",
    indices = [
        Index(value = ["name"])
    ]
)
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val defaultTitlePattern: String,
    val contentMarkdown: String,
    val isBuiltIn: Boolean = false
)

@Entity(
    tableName = "ai_chat_messages",
    indices = [
        Index(value = ["roomType", "contextKey", "createdAt"])
    ]
)
data class AiChatMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val roomType: String,
    val contextKey: String,
    val role: String,
    val content: String,
    val proposalJson: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
