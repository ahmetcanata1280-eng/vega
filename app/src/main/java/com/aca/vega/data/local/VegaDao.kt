package com.aca.vega.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VegaDao {

    // -------------------------------------------------------------------------
    // NOTES - REACTIVE FLOWS & QUERIES
    // -------------------------------------------------------------------------

    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun observeActiveNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND isArchived = 0 AND isPinned = 1 ORDER BY updatedAt DESC")
    fun observePinnedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND isArchived = 1 ORDER BY updatedAt DESC")
    fun observeArchivedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE isTrashed = 1 ORDER BY updatedAt DESC")
    fun observeTrashedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    fun observeNoteById(noteId: Long): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getNoteById(noteId: Long): NoteEntity?

    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun getAllNotesSnapshot(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun getActiveNotesSnapshot(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND LOWER(TRIM(title)) = LOWER(TRIM(:title)) LIMIT 1")
    suspend fun getNoteByExactTitle(title: String): NoteEntity?

    @Query(
        """
        SELECT * FROM notes
        WHERE isTrashed = 0 AND isArchived = 0
          AND (
              title LIKE '%' || :query || '%' COLLATE NOCASE
              OR content LIKE '%' || :query || '%' COLLATE NOCASE
              OR tagsCsv LIKE '%' || :query || '%' COLLATE NOCASE
          )
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observeSearchNotes(query: String): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE isTrashed = 0 AND isArchived = 0
          AND (
              title LIKE '%' || :query || '%' COLLATE NOCASE
              OR content LIKE '%' || :query || '%' COLLATE NOCASE
              OR tagsCsv LIKE '%' || :query || '%' COLLATE NOCASE
          )
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    suspend fun searchNotesSnapshot(query: String): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<NoteEntity>): List<Long>

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Update
    suspend fun updateNotes(notes: List<NoteEntity>)

    @Query(
        """
        UPDATE notes
        SET posX = :x,
            posY = :y,
            posZ = :z,
            isPositionLocked = :isLocked,
            updatedAt = :updatedAt
        WHERE id = :noteId
        """
    )
    suspend fun updateNotePosition(
        noteId: Long,
        x: Float,
        y: Float,
        z: Float,
        isLocked: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE notes SET isPositionLocked = 0")
    suspend fun unlockAllNotePositions()

    @Query("UPDATE notes SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setNotePinned(
        noteId: Long,
        isPinned: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE notes SET isArchived = :isArchived, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setNoteArchived(
        noteId: Long,
        isArchived: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE notes SET isTrashed = :isTrashed, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setNoteTrashed(
        noteId: Long,
        isTrashed: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE notes SET folderId = :folderId, isPositionLocked = 0, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun moveNoteToFolder(
        noteId: Long,
        folderId: Long?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNotePermanently(noteId: Long)

    @Query("DELETE FROM notes WHERE isTrashed = 1")
    suspend fun emptyTrash()

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()

    // -------------------------------------------------------------------------
    // FOLDERS
    // -------------------------------------------------------------------------

    @Query("SELECT * FROM folders ORDER BY sectorIndex ASC, id ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY sectorIndex ASC, id ASC")
    suspend fun getAllFoldersSnapshot(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :folderId LIMIT 1")
    suspend fun getFolderById(folderId: Long): FolderEntity?

    @Query("SELECT * FROM folders WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun getFolderByName(name: String): FolderEntity?

    @Query("SELECT COALESCE(MAX(sectorIndex), -1) + 1 FROM folders")
    suspend fun getNextFolderSectorIndex(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolders(folders: List<FolderEntity>): List<Long>

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: Long)

    @Query("DELETE FROM folders")
    suspend fun deleteAllFolders()

    // -------------------------------------------------------------------------
    // BIDIRECTIONAL NOTE LINKS & BACKLINKS
    // -------------------------------------------------------------------------

    @Query("SELECT * FROM note_links ORDER BY createdAt ASC")
    fun observeAllNoteLinks(): Flow<List<NoteLinkEntity>>

    @Query("SELECT * FROM note_links ORDER BY createdAt ASC")
    suspend fun getAllNoteLinksSnapshot(): List<NoteLinkEntity>

    @Query(
        """
        SELECT n.* FROM notes n
        INNER JOIN note_links l ON n.id = l.targetNoteId
        WHERE l.sourceNoteId = :noteId AND n.isTrashed = 0
        ORDER BY n.updatedAt DESC
        """
    )
    fun observeOutgoingLinkedNotes(noteId: Long): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT n.* FROM notes n
        INNER JOIN note_links l ON n.id = l.sourceNoteId
        WHERE l.targetNoteId = :noteId AND n.isTrashed = 0
        ORDER BY n.updatedAt DESC
        """
    )
    fun observeBacklinkNotes(noteId: Long): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT n.* FROM notes n
        INNER JOIN note_links l ON n.id = l.targetNoteId
        WHERE l.sourceNoteId = :noteId AND n.isTrashed = 0
        ORDER BY n.updatedAt DESC
        """
    )
    suspend fun getOutgoingLinkedNotesSnapshot(noteId: Long): List<NoteEntity>

    @Query(
        """
        SELECT n.* FROM notes n
        INNER JOIN note_links l ON n.id = l.sourceNoteId
        WHERE l.targetNoteId = :noteId AND n.isTrashed = 0
        ORDER BY n.updatedAt DESC
        """
    )
    suspend fun getBacklinkNotesSnapshot(noteId: Long): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteLink(link: NoteLinkEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteLinks(links: List<NoteLinkEntity>)

    @Query(
        """
        DELETE FROM note_links
        WHERE (sourceNoteId = :noteA AND targetNoteId = :noteB)
           OR (sourceNoteId = :noteB AND targetNoteId = :noteA)
        """
    )
    suspend fun deleteLinkBetween(noteA: Long, noteB: Long)

    @Query("DELETE FROM note_links WHERE sourceNoteId = :sourceNoteId")
    suspend fun deleteOutgoingLinksForNote(sourceNoteId: Long)

    @Query("DELETE FROM note_links WHERE sourceNoteId = :noteId OR targetNoteId = :noteId")
    suspend fun deleteAllLinksForNote(noteId: Long)

    @Query("DELETE FROM note_links")
    suspend fun deleteAllNoteLinks()

    // -------------------------------------------------------------------------
    // NOTE VERSIONS (AUTOMATIC VERSION HISTORY & ROLLBACK)
    // -------------------------------------------------------------------------

    @Query("SELECT * FROM note_versions WHERE noteId = :noteId ORDER BY createdAt DESC")
    fun observeVersionsForNote(noteId: Long): Flow<List<NoteVersionEntity>>

    @Query("SELECT * FROM note_versions WHERE noteId = :noteId ORDER BY createdAt DESC")
    suspend fun getVersionsForNoteSnapshot(noteId: Long): List<NoteVersionEntity>

    @Query("SELECT * FROM note_versions ORDER BY createdAt DESC")
    suspend fun getAllVersionsSnapshot(): List<NoteVersionEntity>

    @Query("SELECT * FROM note_versions WHERE id = :versionId LIMIT 1")
    suspend fun getVersionById(versionId: Long): NoteVersionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoteVersion(version: NoteVersionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoteVersions(versions: List<NoteVersionEntity>)

    @Query("DELETE FROM note_versions WHERE id = :versionId")
    suspend fun deleteVersionById(versionId: Long)

    @Query("DELETE FROM note_versions")
    suspend fun deleteAllNoteVersions()

    // -------------------------------------------------------------------------
    // TEMPLATES
    // -------------------------------------------------------------------------

    @Query("SELECT * FROM templates ORDER BY isBuiltIn DESC, name ASC")
    fun observeAllTemplates(): Flow<List<TemplateEntity>>

    @Query("SELECT * FROM templates ORDER BY isBuiltIn DESC, name ASC")
    suspend fun getAllTemplatesSnapshot(): List<TemplateEntity>

    @Query("SELECT COUNT(*) FROM templates")
    suspend fun getTemplateCount(): Int

    @Query("SELECT * FROM templates WHERE id = :templateId LIMIT 1")
    suspend fun getTemplateById(templateId: Long): TemplateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: TemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplates(templates: List<TemplateEntity>)

    @Update
    suspend fun updateTemplate(template: TemplateEntity)

    @Query("DELETE FROM templates WHERE id = :templateId")
    suspend fun deleteTemplateById(templateId: Long)

    @Query("DELETE FROM templates")
    suspend fun deleteAllTemplates()

    // -------------------------------------------------------------------------
    // AI CHAT ROOMS (EDITOR, SPACE_3D, GENERAL_FOLDER)
    // -------------------------------------------------------------------------

    @Query(
        """
        SELECT * FROM ai_chat_messages
        WHERE roomType = :roomType
        ORDER BY createdAt ASC, id ASC
        """
    )
    fun observeChatMessagesByRoom(roomType: String): Flow<List<AiChatMessageEntity>>

    @Query(
        """
        SELECT * FROM ai_chat_messages
        WHERE roomType = :roomType AND contextKey = :contextKey
        ORDER BY createdAt ASC, id ASC
        """
    )
    fun observeChatMessagesByRoomAndContext(
        roomType: String,
        contextKey: String
    ): Flow<List<AiChatMessageEntity>>

    @Query(
        """
        SELECT * FROM ai_chat_messages
        WHERE roomType = :roomType
        ORDER BY createdAt ASC, id ASC
        """
    )
    suspend fun getChatMessagesByRoomSnapshot(roomType: String): List<AiChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: AiChatMessageEntity): Long

    @Query("DELETE FROM ai_chat_messages WHERE roomType = :roomType")
    suspend fun clearChatRoom(roomType: String)

    @Query("DELETE FROM ai_chat_messages WHERE roomType = :roomType AND contextKey = :contextKey")
    suspend fun clearChatRoomContext(roomType: String, contextKey: String)

    @Query("DELETE FROM ai_chat_messages")
    suspend fun clearAllChatMessages()

    // -------------------------------------------------------------------------
    // ATOMIC TRANSACTIONS (RESTORE BACKUP)
    // -------------------------------------------------------------------------

    @Transaction
    suspend fun replaceEntireDatabase(
        folders: List<FolderEntity>,
        notes: List<NoteEntity>,
        links: List<NoteLinkEntity>,
        versions: List<NoteVersionEntity>,
        templates: List<TemplateEntity>
    ) {
        deleteAllNoteLinks()
        deleteAllNoteVersions()
        deleteAllNotes()
        deleteAllFolders()
        if (templates.isNotEmpty()) {
            deleteAllTemplates()
        }

        if (folders.isNotEmpty()) insertFolders(folders)
        if (notes.isNotEmpty()) insertNotes(notes)
        if (links.isNotEmpty()) insertNoteLinks(links)
        if (versions.isNotEmpty()) insertNoteVersions(versions)
        if (templates.isNotEmpty()) insertTemplates(templates)
    }
}