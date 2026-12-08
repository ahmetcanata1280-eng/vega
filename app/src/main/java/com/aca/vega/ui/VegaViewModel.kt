package com.aca.vega.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aca.vega.data.local.AiChatMessageEntity
import com.aca.vega.data.local.FolderEntity
import com.aca.vega.data.local.NoteEntity
import com.aca.vega.data.local.NoteLinkEntity
import com.aca.vega.data.local.NoteVersionEntity
import com.aca.vega.data.local.TemplateEntity
import com.aca.vega.data.preferences.SettingsStore
import com.aca.vega.data.preferences.VegaSettingsSnapshot
import com.aca.vega.data.repository.VegaRepository
import com.aca.vega.domain.markdown.MarkdownHelper
import com.aca.vega.domain.model.AiChatRoomType
import com.aca.vega.domain.model.AiProvider
import com.aca.vega.domain.model.AppMode
import com.aca.vega.domain.model.EditorViewMode
import com.aca.vega.domain.model.GhostNodePreview
import com.aca.vega.domain.model.MergeNotesPreview
import com.aca.vega.domain.model.NormalViewType
import com.aca.vega.domain.model.NoteAttachment
import com.aca.vega.domain.model.NoteFilterScope
import com.aca.vega.domain.model.PendingAiProposal
import com.aca.vega.domain.model.SpaceEdgeRenderModel
import com.aca.vega.domain.model.SpaceInteractionMode
import com.aca.vega.domain.model.SpaceNodeRenderModel
import com.aca.vega.domain.model.ThemePreference
import com.aca.vega.domain.model.Vec3
import com.aca.vega.domain.space3d.SpaceLayoutEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VegaViewModel(
    private val repository: VegaRepository,
    private val settingsStore: SettingsStore
) : ViewModel() {

    private val spaceLayoutEngine = SpaceLayoutEngine()

    val settingsState: StateFlow<VegaSettingsSnapshot> = settingsStore.settingsSnapshot

    private val _appMode = MutableStateFlow(settingsStore.settingsSnapshot.value.lastAppMode)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    private val _normalViewType = MutableStateFlow(settingsStore.settingsSnapshot.value.lastNormalViewType)
    val normalViewType: StateFlow<NormalViewType> = _normalViewType.asStateFlow()

    private val _filterScope = MutableStateFlow(NoteFilterScope.ACTIVE)
    val filterScope: StateFlow<NoteFilterScope> = _filterScope.asStateFlow()

    private val _selectedFolderFilterId = MutableStateFlow<Long?>(null)
    val selectedFolderFilterId: StateFlow<Long?> = _selectedFolderFilterId.asStateFlow()

    private val _filterUnfiledOnly = MutableStateFlow(false)
    val filterUnfiledOnly: StateFlow<Boolean> = _filterUnfiledOnly.asStateFlow()

    private val _selectedTagFilter = MutableStateFlow<String?>(null)
    val selectedTagFilter: StateFlow<String?> = _selectedTagFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchBarVisible = MutableStateFlow(false)
    val isSearchBarVisible: StateFlow<Boolean> = _isSearchBarVisible.asStateFlow()

    private val _searchMatchIndex = MutableStateFlow(0)
    val searchMatchIndex: StateFlow<Int> = _searchMatchIndex.asStateFlow()

    private val _activeEditorNoteId = MutableStateFlow<Long?>(null)
    val activeEditorNoteId: StateFlow<Long?> = _activeEditorNoteId.asStateFlow()

    private val _editorViewMode = MutableStateFlow(EditorViewMode.WRITE)
    val editorViewMode: StateFlow<EditorViewMode> = _editorViewMode.asStateFlow()

    private val _selected3DNoteId = MutableStateFlow<Long?>(null)
    val selected3DNoteId: StateFlow<Long?> = _selected3DNoteId.asStateFlow()

    private val _spaceInteractionMode = MutableStateFlow(SpaceInteractionMode.EXPLORE)
    val spaceInteractionMode: StateFlow<SpaceInteractionMode> = _spaceInteractionMode.asStateFlow()

    private val _cameraFocusTarget = MutableStateFlow<Vec3?>(null)
    val cameraFocusTarget: StateFlow<Vec3?> = _cameraFocusTarget.asStateFlow()

    private val _cameraFocusTriggerId = MutableStateFlow(0L)
    val cameraFocusTriggerId: StateFlow<Long> = _cameraFocusTriggerId.asStateFlow()

    private val _isQuickCaptureOpen = MutableStateFlow(false)
    val isQuickCaptureOpen: StateFlow<Boolean> = _isQuickCaptureOpen.asStateFlow()

    private val _isTemplatePickerOpen = MutableStateFlow(false)
    val isTemplatePickerOpen: StateFlow<Boolean> = _isTemplatePickerOpen.asStateFlow()

    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen: StateFlow<Boolean> = _isSettingsOpen.asStateFlow()

    private val _isAiChatSheetOpen = MutableStateFlow(false)
    val isAiChatSheetOpen: StateFlow<Boolean> = _isAiChatSheetOpen.asStateFlow()

    private val _activeAiRoom = MutableStateFlow(AiChatRoomType.EDITOR)
    val activeAiRoom: StateFlow<AiChatRoomType> = _activeAiRoom.asStateFlow()

    private val _aiSelectedFolderId = MutableStateFlow<Long?>(null)
    val aiSelectedFolderId: StateFlow<Long?> = _aiSelectedFolderId.asStateFlow()

    private val _aiSelectedPlanetNoteIds = MutableStateFlow<Set<Long>>(emptySet())
    val aiSelectedPlanetNoteIds: StateFlow<Set<Long>> = _aiSelectedPlanetNoteIds.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    private val _pendingAiProposal = MutableStateFlow<PendingAiProposal?>(null)
    val pendingAiProposal: StateFlow<PendingAiProposal?> = _pendingAiProposal.asStateFlow()

    private val _ghostSpaceLayoutProposal = MutableStateFlow<PendingAiProposal.Space3DLayoutProposal?>(null)
    val ghostSpaceLayoutProposal: StateFlow<PendingAiProposal.Space3DLayoutProposal?> = _ghostSpaceLayoutProposal.asStateFlow()

    private val _mergePreview = MutableStateFlow<MergeNotesPreview?>(null)
    val mergePreview: StateFlow<MergeNotesPreview?> = _mergePreview.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val folders: StateFlow<List<FolderEntity>> = repository.observeAllFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<TemplateEntity>> = repository.observeAllTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeNotes: StateFlow<List<NoteEntity>> = repository.observeActiveNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedNotes: StateFlow<List<NoteEntity>> = repository.observePinnedNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedNotes: StateFlow<List<NoteEntity>> = repository.observeArchivedNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedNotes: StateFlow<List<NoteEntity>> = repository.observeTrashedNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val spaceVisibleNotes: StateFlow<List<NoteEntity>> = repository.observeActiveNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLinks: StateFlow<List<NoteLinkEntity>> = repository.observeAllLinks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTags: StateFlow<List<String>> = activeNotes.map { notes ->
        notes.asSequence()
            .flatMap { it.tagList().asSequence() }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
            .toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredNormalNotes: StateFlow<List<NoteEntity>> = combine(
        combine(activeNotes, pinnedNotes, archivedNotes, trashedNotes) { active, pinned, archived, trashed ->
            mapOf(
                NoteFilterScope.ACTIVE to active,
                NoteFilterScope.PINNED to pinned,
                NoteFilterScope.ARCHIVED to archived,
                NoteFilterScope.TRASH to trashed
            )
        },
        _filterScope,
        _selectedFolderFilterId,
        _filterUnfiledOnly,
        combine(_selectedTagFilter, _searchQuery) { tag, query -> tag to query }
    ) { scopedMap, scope, folderId, unfiledOnly, (tagFilter, query) ->
        val baseList = scopedMap[scope].orEmpty()
        val trimmedQuery = query.trim().lowercase()
        baseList.filter { note ->
            val matchesFolder = when {
                unfiledOnly -> note.folderId == null
                folderId != null -> note.folderId == folderId
                else -> true
            }
            val matchesTag = if (tagFilter.isNullOrBlank()) {
                true
            } else {
                note.tagList().any { it.equals(tagFilter, ignoreCase = true) }
            }
            val matchesSearch = if (trimmedQuery.isEmpty()) {
                true
            } else {
                note.title.lowercase().contains(trimmedQuery) ||
                    note.content.lowercase().contains(trimmedQuery) ||
                    note.tagsCsv.lowercase().contains(trimmedQuery)
            }
            matchesFolder && matchesTag && matchesSearch
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val spaceSearchMatches: StateFlow<List<NoteEntity>> = combine(
        spaceVisibleNotes,
        _searchQuery,
        _selectedFolderFilterId,
        _filterUnfiledOnly,
        _selectedTagFilter
    ) { notes, query, folderId, unfiledOnly, tagFilter ->
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) {
            emptyList()
        } else {
            notes.filter { note ->
                val matchesFolder = when {
                    unfiledOnly -> note.folderId == null
                    folderId != null -> note.folderId == folderId
                    else -> true
                }
                val matchesTag = if (tagFilter.isNullOrBlank()) {
                    true
                } else {
                    note.tagList().any { it.equals(tagFilter, ignoreCase = true) }
                }
                val matchesQuery = note.title.lowercase().contains(trimmed) ||
                    note.content.lowercase().contains(trimmed) ||
                    note.tagsCsv.lowercase().contains(trimmed)
                matchesFolder && matchesTag && matchesQuery
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val spaceFilterParamsFlow: StateFlow<SpaceFilterParams> = combine(
        _selected3DNoteId,
        _searchQuery,
        _selectedFolderFilterId,
        _filterUnfiledOnly,
        _selectedTagFilter
    ) { selId, query, folderId, unfiledOnly, tagFilter ->
        SpaceFilterParams(selId, query, folderId, unfiledOnly, tagFilter)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SpaceFilterParams(null, "", null, false, null)
    )

    val spaceRenderData: StateFlow<Pair<List<SpaceNodeRenderModel>, List<SpaceEdgeRenderModel>>> = combine(
        spaceVisibleNotes,
        folders,
        allLinks,
        spaceFilterParamsFlow
    ) { notes, folderList, links, params ->
        val filteredNotes = notes.filter { note ->
            val matchesFolder = when {
                params.unfiledOnly -> note.folderId == null
                params.folderId != null -> note.folderId == params.folderId
                else -> true
            }
            val matchesTag = if (params.tagFilter.isNullOrBlank()) {
                true
            } else {
                note.tagList().any { it.equals(params.tagFilter, ignoreCase = true) }
            }
            matchesFolder && matchesTag
        }

        val (nodesModel, edgesModel, _) = spaceLayoutEngine.buildSpaceSceneModels(
            notes = filteredNotes,
            folders = folderList,
            links = links,
            selectedFolderIdFilter = null,
            selectedTagFilter = null
        )

        val selectedId = params.selectedNoteId
        val highlightedEdges = if (selectedId == null) {
            edgesModel
        } else {
            edgesModel.map { edge ->
                edge.copy(
                    isHighlighted = edge.sourceNoteId == selectedId || edge.targetNoteId == selectedId
                )
            }
        }

        nodesModel to highlightedEdges
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList<SpaceNodeRenderModel>() to emptyList()
    )

    val ghostPreviewNodes: StateFlow<List<GhostNodePreview>> = combine(
        _ghostSpaceLayoutProposal,
        spaceVisibleNotes
    ) { proposal, notes ->
        if (proposal == null) {
            emptyList()
        } else {
            val noteMap = notes.associateBy { it.id }
            proposal.ghostNodes.map { ghost ->
                val current = noteMap[ghost.noteId]
                val titleStr = ghost.title.ifBlank { current?.title ?: "" }
                ghost.copy(
                    title = titleStr,
                    currentPos = current?.positionVec3() ?: ghost.currentPos
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeEditorNote: StateFlow<NoteEntity?> = _activeEditorNoteId
        .flatMapLatest { noteId: Long? ->
            if (noteId == null) flowOf(null) else repository.observeNoteById(noteId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeEditorOutgoingLinks: StateFlow<List<NoteEntity>> = _activeEditorNoteId
        .flatMapLatest { noteId: Long? ->
            if (noteId == null) flowOf(emptyList()) else repository.observeOutgoingLinkedNotes(noteId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeEditorBacklinks: StateFlow<List<NoteEntity>> = _activeEditorNoteId
        .flatMapLatest { noteId: Long? ->
            if (noteId == null) flowOf(emptyList()) else repository.observeBacklinkNotes(noteId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeEditorVersions: StateFlow<List<NoteVersionEntity>> = _activeEditorNoteId
        .flatMapLatest { noteId: Long? ->
            if (noteId == null) flowOf(emptyList()) else repository.observeVersionsForNote(noteId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selected3DNote: StateFlow<NoteEntity?> = combine(
        _selected3DNoteId,
        spaceVisibleNotes
    ) { selectedId, notes ->
        if (selectedId == null) null else notes.firstOrNull { it.id == selectedId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selected3DNoteLinkedIds: StateFlow<Set<Long>> = combine(
        _selected3DNoteId,
        allLinks
    ) { selectedId, links ->
        if (selectedId == null) {
            emptySet()
        } else {
            val ids = mutableSetOf<Long>()
            links.forEach { link ->
                if (link.sourceNoteId == selectedId) ids.add(link.targetNoteId)
                if (link.targetNoteId == selectedId) ids.add(link.sourceNoteId)
            }
            ids
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val currentAiContextKey: StateFlow<String> = combine(
        _activeAiRoom,
        _activeEditorNoteId,
        _aiSelectedFolderId,
        _aiSelectedPlanetNoteIds
    ) { room, editorNoteId, folderId, planetIds ->
        when (room) {
            AiChatRoomType.EDITOR -> "note_${editorNoteId ?: 0L}"
            AiChatRoomType.SPACE_3D -> "space_global"
            AiChatRoomType.GENERAL_FOLDER -> {
                when {
                    folderId != null -> "folder_$folderId"
                    planetIds.isNotEmpty() -> "planets_" + planetIds.sorted().joinToString("_")
                    else -> "general_all"
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "space_global")

    val aiChatMessages: StateFlow<List<AiChatMessageEntity>> = combine(
        _activeAiRoom,
        currentAiContextKey
    ) { room, contextKey ->
        room to contextKey
    }.flatMapLatest { (room, contextKey) ->
        repository.observeChatMessages(room, contextKey)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun showMessage(message: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(message)
        }
    }

    fun setAppMode(mode: AppMode) {
        _appMode.value = mode
        settingsStore.setLastAppMode(mode)
        if (mode == AppMode.SPACE_3D && _activeEditorNoteId.value != null) {
            val currentNoteId = _activeEditorNoteId.value
            _activeEditorNoteId.value = null
            if (currentNoteId != null) {
                select3DNote(currentNoteId, focusCamera = true)
            }
        }
    }

    fun toggleAppMode() {
        val next = if (_appMode.value == AppMode.NORMAL) AppMode.SPACE_3D else AppMode.NORMAL
        setAppMode(next)
    }

    fun setNormalViewType(viewType: NormalViewType) {
        _normalViewType.value = viewType
        settingsStore.setLastNormalViewType(viewType)
    }

    fun setFilterScope(scope: NoteFilterScope) {
        _filterScope.value = scope
    }

    fun selectFolderFilter(folderId: Long?, unfiledOnly: Boolean = false) {
        _selectedFolderFilterId.value = folderId
        _filterUnfiledOnly.value = unfiledOnly
    }

    fun selectTagFilter(tag: String?) {
        _selectedTagFilter.value = if (_selectedTagFilter.value == tag) null else tag
    }

    fun clearAllFilters() {
        _selectedFolderFilterId.value = null
        _filterUnfiledOnly.value = false
        _selectedTagFilter.value = null
        _filterScope.value = NoteFilterScope.ACTIVE
    }

    fun setSearchBarVisible(visible: Boolean) {
        _isSearchBarVisible.value = visible
        if (!visible) {
            _searchQuery.value = ""
            _searchMatchIndex.value = 0
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        _searchMatchIndex.value = 0
        if (_appMode.value == AppMode.SPACE_3D && query.isNotBlank()) {
            val trimmed = query.trim().lowercase()
            val firstMatch = spaceVisibleNotes.value.firstOrNull { note ->
                note.title.lowercase().contains(trimmed) ||
                    note.content.lowercase().contains(trimmed) ||
                    note.tagsCsv.lowercase().contains(trimmed)
            }
            if (firstMatch != null) {
                select3DNote(firstMatch.id, focusCamera = true)
            }
        }
    }

    fun focusNextSpaceSearchMatch() {
        val matches = spaceSearchMatches.value
        if (matches.isEmpty()) return
        val nextIndex = (_searchMatchIndex.value + 1) % matches.size
        _searchMatchIndex.value = nextIndex
        val target = matches[nextIndex]
        select3DNote(target.id, focusCamera = true)
    }

    fun openNoteInEditor(noteId: Long, viewMode: EditorViewMode = EditorViewMode.WRITE) {
        _activeEditorNoteId.value = noteId
        _editorViewMode.value = viewMode
    }

    fun closeNoteEditor() {
        _activeEditorNoteId.value = null
        _editorViewMode.value = EditorViewMode.WRITE
    }

    fun setEditorViewMode(mode: EditorViewMode) {
        _editorViewMode.value = mode
    }

    fun createNewBlankNote(folderId: Long? = _selectedFolderFilterId.value) {
        viewModelScope.launch {
            val created = repository.createNote(
                title = "Yeni Not",
                content = "",
                folderId = folderId,
                tagsCsv = NoteEntity.normalizeTagsList(listOfNotNull(_selectedTagFilter.value))
            )
            _activeEditorNoteId.value = created.id
            _editorViewMode.value = EditorViewMode.WRITE
            _selected3DNoteId.value = created.id
        }
    }

    fun openOrCreateDailyNote() {
        viewModelScope.launch {
            val daily = repository.openOrCreateDailyNote()
            _activeEditorNoteId.value = daily.id
            _editorViewMode.value = EditorViewMode.WRITE
            _selected3DNoteId.value = daily.id
            showMessage("Günlük not açıldı: ${daily.title}")
        }
    }

    fun createNoteFromTemplate(
        template: TemplateEntity,
        folderId: Long? = _selectedFolderFilterId.value,
        customTitle: String? = null
    ) {
        viewModelScope.launch {
            val created = repository.createNoteFromTemplate(
                template = template,
                folderId = folderId,
                customTitle = customTitle
            )
            _isTemplatePickerOpen.value = false
            _activeEditorNoteId.value = created.id
            _editorViewMode.value = EditorViewMode.WRITE
            _selected3DNoteId.value = created.id
            showMessage("'${template.name}' şablonundan not oluşturuldu.")
        }
    }

    fun quickCaptureNote(
        title: String,
        content: String,
        folderId: Long?,
        tagsCsv: String,
        openInEditor: Boolean = false
    ) {
        viewModelScope.launch {
            val finalTitle = title.trim().ifEmpty {
                content.lineSequence().firstOrNull { it.isNotBlank() }?.take(42)?.trim()
                    ?: "Hızlı Not"
            }
            val created = repository.createNote(
                title = finalTitle,
                content = content.trim(),
                folderId = folderId,
                tagsCsv = NoteEntity.normalizeTagsCsv(tagsCsv)
            )
            _isQuickCaptureOpen.value = false
            _selected3DNoteId.value = created.id
            if (openInEditor) {
                _activeEditorNoteId.value = created.id
                _editorViewMode.value = EditorViewMode.WRITE
            } else if (_appMode.value == AppMode.SPACE_3D) {
                focusCameraOnPosition(Vec3(created.posX, created.posY, created.posZ))
            }
            showMessage("Not kaydedildi: ${created.title}")
        }
    }

    fun saveNoteContent(
        noteId: Long,
        title: String,
        content: String,
        folderId: Long?,
        tags: List<String>,
        attachmentsJson: String? = null,
        saveVersionReason: String? = null
    ) {
        viewModelScope.launch {
            repository.updateNote(
                noteId = noteId,
                title = title,
                content = content,
                folderId = folderId,
                tagsCsv = NoteEntity.normalizeTagsList(tags),
                attachmentsJson = attachmentsJson,
                saveVersionReason = saveVersionReason
            )
        }
    }

    fun toggleNoteChecklistAtLine(noteId: Long, lineIndex: Int) {
        viewModelScope.launch {
            val existing = repository.getNoteById(noteId) ?: return@launch
            val updatedContent = MarkdownHelper.toggleCheckboxAtLine(existing.content, lineIndex)
            if (updatedContent != existing.content) {
                repository.updateNote(
                    noteId = existing.id,
                    title = existing.title,
                    content = updatedContent,
                    folderId = existing.folderId,
                    tagsCsv = existing.tagsCsv,
                    isPinned = existing.isPinned,
                    attachmentsJson = existing.attachmentsJson
                )
            }
        }
    }

    fun openOrCreateWikiLink(sourceNoteId: Long, targetTitle: String) {
        viewModelScope.launch {
            val target = repository.openOrCreateWikiLink(sourceNoteId, targetTitle)
            if (target != null) {
                _activeEditorNoteId.value = target.id
                _selected3DNoteId.value = target.id
            }
        }
    }

    fun createConnectedSatelliteNote(parentNoteId: Long, title: String, openImmediately: Boolean = true) {
        viewModelScope.launch {
            val satellite = repository.createConnectedSatelliteNote(
                parentNoteId = parentNoteId,
                title = title.ifBlank { "Bağlı Not" },
                initialContent = ""
            )
            if (satellite != null) {
                _selected3DNoteId.value = satellite.id
                focusCameraOnPosition(Vec3(satellite.posX, satellite.posY, satellite.posZ))
                if (openImmediately) {
                    _activeEditorNoteId.value = satellite.id
                    _editorViewMode.value = EditorViewMode.WRITE
                } else {
                    showMessage("Uydu yörüngesinde bağlı not oluşturuldu: ${satellite.title}")
                }
            }
        }
    }

    fun attachFileToNote(noteId: Long, sourceUri: Uri, onComplete: ((NoteAttachment?) -> Unit)? = null) {
        viewModelScope.launch {
            val attachment = repository.addAttachmentToNote(noteId, sourceUri)
            if (attachment != null) {
                showMessage("Ek yerel depolamaya kopyalandı: ${attachment.fileName}")
            } else {
                showMessage("Dosya eklenemedi.")
            }
            onComplete?.invoke(attachment)
        }
    }

    fun removeAttachmentFromNote(noteId: Long, attachmentId: String) {
        viewModelScope.launch {
            repository.removeAttachmentFromNote(noteId, attachmentId)
            showMessage("Ek kaldırıldı.")
        }
    }

    fun getAttachmentShareUri(relativePath: String): Uri? {
        return repository.getShareableAttachmentUri(relativePath)
    }

    fun togglePinNote(noteId: Long) {
        viewModelScope.launch {
            val existing = repository.getNoteById(noteId) ?: return@launch
            repository.setNotePinned(noteId, !existing.isPinned)
        }
    }

    fun toggleArchiveNote(noteId: Long) {
        viewModelScope.launch {
            val existing = repository.getNoteById(noteId) ?: return@launch
            repository.setNoteArchived(noteId, !existing.isArchived)
            showMessage("Arşiv durumu güncellendi.")
        }
    }

    fun moveNoteToFolder(noteId: Long, targetFolderId: Long?) {
        viewModelScope.launch {
            val existing = repository.getNoteById(noteId) ?: return@launch
            if (existing.folderId == targetFolderId) return@launch
            repository.updateNote(
                noteId = existing.id,
                title = existing.title,
                content = existing.content,
                folderId = targetFolderId,
                tagsCsv = existing.tagsCsv,
                isPinned = existing.isPinned,
                attachmentsJson = existing.attachmentsJson
            )
            showMessage(if (targetFolderId == null) "Not Gelen Kutusu'na taşındı." else "Not klasöre taşındı.")
        }
    }
    fun moveNoteToTrash(noteId: Long) {
        viewModelScope.launch {
            repository.moveNoteToTrash(noteId)
            if (_activeEditorNoteId.value == noteId) {
                _activeEditorNoteId.value = null
            }
            if (_selected3DNoteId.value == noteId) {
                _selected3DNoteId.value = null
            }
            showMessage("Not çöp kutusuna taşındı.")
        }
    }

    fun restoreNoteFromTrash(noteId: Long) {
        viewModelScope.launch {
            repository.restoreNoteFromTrash(noteId)
            showMessage("Not geri yüklendi.")
        }
    }

    fun deleteNotePermanently(noteId: Long) {
        viewModelScope.launch {
            repository.deleteNotePermanently(noteId)
            if (_activeEditorNoteId.value == noteId) {
                _activeEditorNoteId.value = null
            }
            if (_selected3DNoteId.value == noteId) {
                _selected3DNoteId.value = null
            }
            showMessage("Not kalıcı olarak silindi.")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            showMessage("Çöp kutusu boşaltıldı.")
        }
    }

    fun restoreNoteVersion(version: NoteVersionEntity) {
        viewModelScope.launch {
            val restored = repository.restoreNoteVersion(version)
            if (restored != null) {
                showMessage("Eski sürüm geri yüklendi (mevcut durum yedeklendi).")
            }
        }
    }

    fun createFolder(name: String, colorHex: String = "#5A6B5C") {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val folder = repository.createFolder(cleanName, colorHex)
            showMessage("Klasör ve 3D sektörü oluşturuldu: ${folder.name}")
        }
    }

    fun renameFolder(folderId: Long, newName: String, colorHex: String? = null) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            repository.renameFolder(folderId, cleanName, colorHex)
            showMessage("Klasör güncellendi.")
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
            if (_selectedFolderFilterId.value == folderId) {
                _selectedFolderFilterId.value = null
            }
            if (_aiSelectedFolderId.value == folderId) {
                _aiSelectedFolderId.value = null
            }
            showMessage("Klasör silindi; içindeki notlar Gelen Kutusu sektörüne taşındı.")
        }
    }

    fun saveTemplate(
        templateId: Long? = null,
        name: String,
        defaultTitlePattern: String,
        contentMarkdown: String
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveTemplate(
                id = templateId ?: 0L,
                name = name.trim(),
                defaultTitlePattern = defaultTitlePattern.trim().ifEmpty { "{{date}} - ${name.trim()}" },
                contentMarkdown = contentMarkdown
            )
            showMessage("Şablon kaydedildi: ${name.trim()}")
        }
    }

    fun deleteTemplate(templateId: Long) {
        viewModelScope.launch {
            repository.deleteTemplateById(templateId)
            showMessage("Şablon silindi.")
        }
    }

    fun select3DNote(noteId: Long?, focusCamera: Boolean = false) {
        val currentMode = _spaceInteractionMode.value
        val previousSelectedId = _selected3DNoteId.value

        if (noteId != null && previousSelectedId != null && previousSelectedId != noteId) {
            when (currentMode) {
                SpaceInteractionMode.LINK_WITH_TARGET -> {
                    toggleLinkBetweenNotes(previousSelectedId, noteId)
                    _spaceInteractionMode.value = SpaceInteractionMode.EXPLORE
                    return
                }
                SpaceInteractionMode.MERGE_WITH_TARGET -> {
                    prepareMergeNotesPreview(primaryNoteId = previousSelectedId, secondaryNoteId = noteId)
                    _spaceInteractionMode.value = SpaceInteractionMode.EXPLORE
                    return
                }
                else -> Unit
            }
        }

        _selected3DNoteId.value = noteId
        if (noteId == null && currentMode != SpaceInteractionMode.EXPLORE) {
            _spaceInteractionMode.value = SpaceInteractionMode.EXPLORE
        }

        if (focusCamera && noteId != null) {
            val targetNote = spaceVisibleNotes.value.firstOrNull { it.id == noteId }
            if (targetNote != null) {
                focusCameraOnPosition(Vec3(targetNote.posX, targetNote.posY, targetNote.posZ))
            }
        }
    }

    fun setSpaceInteractionMode(mode: SpaceInteractionMode) {
        _spaceInteractionMode.value = mode
        when (mode) {
            SpaceInteractionMode.LINK_WITH_TARGET ->
                showMessage("Bağlamak veya bağlantıyı koparmak istediğiniz ikinci yıldız/gezegene dokunun.")
            SpaceInteractionMode.MERGE_WITH_TARGET ->
                showMessage("Birleştirmek (Merge) istediğiniz ikinci yıldız/gezegene dokunun.")
            SpaceInteractionMode.DRAG_NODE ->
                showMessage("Seçili notu uzayda sürükleyerek yeni konumuna sabitleyin.")
            SpaceInteractionMode.EXPLORE -> Unit
        }
    }

    fun focusCameraOnPosition(target: Vec3) {
        _cameraFocusTarget.value = target
        _cameraFocusTriggerId.update { it + 1L }
    }

    fun resetCameraToOrigin() {
        focusCameraOnPosition(Vec3.ZERO)
    }

    fun lockNotePositionIn3DSpace(noteId: Long, newPosition: Vec3) {
        viewModelScope.launch {
            repository.lockNotePositionInSpace(
                noteId = noteId,
                newPosition = newPosition
            )
            showMessage("Notun 3D koordinatı kilitlendi.")
        }
    }

    fun toggleLinkBetweenNotes(firstNoteId: Long, secondNoteId: Long) {
        if (firstNoteId == secondNoteId) return
        viewModelScope.launch {
            val added = repository.toggleNoteLink(firstNoteId, secondNoteId)
            if (added) {
                showMessage("İki not arasında ışık köprüsü kuruldu.")
            } else {
                showMessage("İki not arasındaki ışık köprüsü koparıldı.")
            }
        }
    }

    fun prepareMergeNotesPreview(primaryNoteId: Long, secondaryNoteId: Long) {
        if (primaryNoteId == secondaryNoteId) return
        viewModelScope.launch {
            val preview = repository.buildMergePreview(primaryNoteId, secondaryNoteId)
            if (preview != null) {
                _mergePreview.value = preview
            } else {
                showMessage("Birleştirme önizlemesi hazırlanamadı.")
            }
        }
    }

    fun dismissMergePreview() {
        _mergePreview.value = null
    }

    fun confirmMergeNotes(
        customMergedTitle: String,
        customMergedContent: String,
        archiveSecondaryNote: Boolean = true
    ) {
        val preview = _mergePreview.value ?: return
        viewModelScope.launch {
            val updated = preview.copy(
                mergedTitle = customMergedTitle.trim().ifEmpty { preview.mergedTitle },
                mergedContent = customMergedContent
            )
            val result = repository.confirmAndApplyMerge(updated, archiveSecondaryNote)
            _mergePreview.value = null
            if (result != null) {
                _selected3DNoteId.value = result.id
                showMessage("Notlar sürüm yedeği alınarak birleştirildi: ${result.title}")
            }
        }
    }

    fun reorganizeSpaceToStandard() {
        viewModelScope.launch {
            repository.reorganizeSpaceToStandard()
            _ghostSpaceLayoutProposal.value = null
            resetCameraToOrigin()
            showMessage("Tüm notlar Altın Spiral ve sektör standardına göre yeniden dizildi.")
        }
    }

    fun openAiChatSheet(preferredRoom: AiChatRoomType? = null) {
        if (preferredRoom != null) {
            _activeAiRoom.value = preferredRoom
        } else {
            _activeAiRoom.value = when {
                _activeEditorNoteId.value != null -> AiChatRoomType.EDITOR
                _appMode.value == AppMode.SPACE_3D -> AiChatRoomType.SPACE_3D
                else -> AiChatRoomType.GENERAL_FOLDER
            }
        }
        if (_activeAiRoom.value == AiChatRoomType.GENERAL_FOLDER &&
            _aiSelectedFolderId.value == null &&
            _aiSelectedPlanetNoteIds.value.isEmpty()
        ) {
            _aiSelectedFolderId.value = _selectedFolderFilterId.value
            if (_selected3DNoteId.value != null) {
                _aiSelectedPlanetNoteIds.value = setOf(_selected3DNoteId.value!!)
            }
        }
        _isAiChatSheetOpen.value = true
    }

    fun closeAiChatSheet() {
        _isAiChatSheetOpen.value = false
    }

    fun setActiveAiRoom(room: AiChatRoomType) {
        _activeAiRoom.value = room
    }

    fun selectAiContextFolder(folderId: Long?) {
        _aiSelectedFolderId.value = folderId
        if (folderId != null) {
            _aiSelectedPlanetNoteIds.value = emptySet()
        }
    }

    fun toggleAiContextPlanetNote(noteId: Long) {
        _aiSelectedFolderId.value = null
        _aiSelectedPlanetNoteIds.update { current ->
            if (current.contains(noteId)) {
                current - noteId
            } else if (current.size >= 4) {
                showMessage("Genel/Klasör sohbeti için en fazla 4 gezegen/not seçebilirsiniz.")
                current
            } else {
                current + noteId
            }
        }
    }

    fun sendAiMessage(userPrompt: String) {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isEmpty() || _isAiLoading.value) return

        val room = _activeAiRoom.value
        val contextKey = currentAiContextKey.value
        val provider = settingsStore.getCurrentProvider()
        val apiKey = settingsStore.getCurrentApiKey()
        val modelName = settingsStore.getCurrentModelName()

        viewModelScope.launch {
            _isAiLoading.value = true
            try {
                val activeNoteId = _activeEditorNoteId.value ?: _selected3DNoteId.value
                val activeNote = activeNoteId?.let { id ->
                    activeNotes.value.firstOrNull { it.id == id } ?: repository.getNoteById(id)
                }

                val contextNotes: List<NoteEntity> = when (room) {
                    AiChatRoomType.EDITOR -> listOfNotNull(activeNote)
                    AiChatRoomType.SPACE_3D -> {
                        val folderFilter = _selectedFolderFilterId.value
                        if (folderFilter != null) {
                            spaceVisibleNotes.value.filter { it.folderId == folderFilter }
                        } else {
                            spaceVisibleNotes.value
                        }
                    }
                    AiChatRoomType.GENERAL_FOLDER -> {
                        val folderId = _aiSelectedFolderId.value
                        val planetIds = _aiSelectedPlanetNoteIds.value
                        when {
                            folderId != null -> activeNotes.value.filter { it.folderId == folderId }
                            planetIds.isNotEmpty() -> activeNotes.value.filter { it.id in planetIds }
                            else -> activeNotes.value.take(15)
                        }
                    }
                }

                val result = repository.sendAiChatMessage(
                    provider = provider,
                    apiKey = apiKey,
                    modelName = modelName,
                    roomType = room,
                    contextKey = contextKey,
                    userPrompt = cleanPrompt,
                    activeNote = activeNote,
                    contextNotes = contextNotes
                )

                result.onSuccess { messageEntity ->
                    val proposal = repository.parseStoredAiProposal(messageEntity.proposalJson)
                    if (proposal != null) {
                        presentAiProposalPreview(proposal)
                    }
                }.onFailure { err ->
                    showMessage(err.message ?: "AI yanıtı alınamadı.")
                }
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    fun presentAiProposalFromMessage(message: AiChatMessageEntity) {
        val json = message.proposalJson ?: return
        val proposal = repository.parseStoredAiProposal(json)
        if (proposal != null) {
            presentAiProposalPreview(proposal)
        } else {
            showMessage("Öneri önizlemesi ayrıştırılamadı.")
        }
    }

    fun triggerAiProposalPreview(proposal: PendingAiProposal) {
        presentAiProposalPreview(proposal)
    }

    private fun presentAiProposalPreview(proposal: PendingAiProposal) {
        when (proposal) {
            is PendingAiProposal.Space3DLayoutProposal -> {
                _ghostSpaceLayoutProposal.value = proposal
                _isAiChatSheetOpen.value = false
                if (_appMode.value != AppMode.SPACE_3D) {
                    setAppMode(AppMode.SPACE_3D)
                }
                showMessage("3D Hayalet Önizleme (Ghost Preview) aktif. Uzayda inceleyip onaylayabilirsiniz.")
            }
            is PendingAiProposal.TextDiffProposal,
            is PendingAiProposal.FolderRestructureProposal -> {
                _pendingAiProposal.value = proposal
            }
        }
    }

    fun dismissPendingAiProposal() {
        _pendingAiProposal.value = null
    }

    fun dismissGhostSpaceLayoutProposal() {
        _ghostSpaceLayoutProposal.value = null
        showMessage("3D yerleşim önizlemesi iptal edildi.")
    }

    fun confirmAndApplyAiProposal(proposal: PendingAiProposal) {
        viewModelScope.launch {
            val applied = repository.applyApprovedAiProposal(proposal)
            if (applied) {
                when (proposal) {
                    is PendingAiProposal.TextDiffProposal -> {
                        _pendingAiProposal.value = null
                        showMessage("AI metin düzenlemesi sürüm yedeği alınarak uygulandı.")
                    }
                    is PendingAiProposal.FolderRestructureProposal -> {
                        _pendingAiProposal.value = null
                        showMessage("Yeni klasör ve sektör yapısı onaylanarak uygulandı.")
                    }
                    is PendingAiProposal.Space3DLayoutProposal -> {
                        _ghostSpaceLayoutProposal.value = null
                        _pendingAiProposal.value = null
                        showMessage("3D yerleşim önerisi sürüm yedeği alınarak uzaya uygulandı.")
                    }
                }
            } else {
                showMessage("AI önerisi uygulanırken bir sorun oluştu.")
            }
        }
    }

    fun clearCurrentAiChatHistory() {
        val room = _activeAiRoom.value
        val contextKey = currentAiContextKey.value
        viewModelScope.launch {
            repository.clearAiChatHistory(room, contextKey)
            showMessage("Sohbet geçmişi temizlendi.")
        }
    }

    fun setQuickCaptureOpen(open: Boolean) {
        _isQuickCaptureOpen.value = open
    }

    fun setTemplatePickerOpen(open: Boolean) {
        _isTemplatePickerOpen.value = open
    }

    fun setSettingsOpen(open: Boolean) {
        _isSettingsOpen.value = open
    }

    fun updateAiProvider(provider: AiProvider) {
        settingsStore.setAiProvider(provider)
    }

    fun updateApiKey(apiKey: String) {
        settingsStore.setApiKey(apiKey)
    }

    fun updateModelName(modelName: String) {
        settingsStore.setModelName(modelName)
    }

    fun saveAiConfiguration(provider: AiProvider, apiKey: String, modelName: String) {
        settingsStore.saveAiConfiguration(provider, apiKey, modelName)
        showMessage("AI yapılandırması kaydedildi (${provider.displayName}).")
    }

    fun clearApiKey() {
        settingsStore.clearApiKey()
        showMessage("API anahtarı cihazdan silindi.")
    }

    fun updateThemePreference(themePreference: ThemePreference) {
        settingsStore.setThemePreference(themePreference)
    }

    fun updateShowSpaceLabels(show: Boolean) {
        settingsStore.setShowSpaceLabels(show)
    }

    fun updateShowSpaceSectorGuides(show: Boolean) {
        settingsStore.setShowSpaceSectorGuides(show)
    }

    fun exportBackupToUri(destinationUri: Uri) {
        viewModelScope.launch {
            val result = repository.exportBackupToUri(destinationUri)
            result.onSuccess { summary ->
                showMessage("Yedekleme tamamlandı (${summary.noteCount} not dışa aktarıldı).")
            }.onFailure { e ->
                showMessage("Yedekleme hatası: ${e.message}")
            }
        }
    }

    fun importBackupFromUri(sourceUri: Uri, clearExisting: Boolean = false) {
        viewModelScope.launch {
            val result = repository.importBackupFromUri(sourceUri, clearExisting)
            result.onSuccess { summary ->
                showMessage("Yedek geri yüklendi (${summary.noteCount} not içe aktarıldı).")
            }.onFailure { e ->
                showMessage("Geri yükleme hatası: ${e.message}")
            }
        }
    }

    private data class SpaceFilterParams(
        val selectedNoteId: Long?,
        val query: String,
        val folderId: Long?,
        val unfiledOnly: Boolean,
        val tagFilter: String?
    )
}

class VegaViewModelFactory(
    private val repository: VegaRepository,
    private val settingsStore: SettingsStore
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VegaViewModel::class.java)) {
            return VegaViewModel(repository, settingsStore) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
