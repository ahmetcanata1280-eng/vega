package com.aca.vega.ui
import com.aca.vega.ui.security.PinLockScreen
import com.aca.vega.ui.security.AppLockManager
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.outlined.MoreVert

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aca.vega.data.storage.AttachmentAndBackupManager
import com.aca.vega.domain.model.AiChatRoomType
import com.aca.vega.domain.model.AppMode
import com.aca.vega.domain.model.Camera3DState
import com.aca.vega.domain.model.PendingAiProposal
import com.aca.vega.domain.model.SpaceSectorLabelModel
import com.aca.vega.domain.model.Vec3
import com.aca.vega.ui.ai.AiChatSheet
import com.aca.vega.ui.components.AiFolderRestructureApprovalDialog
import com.aca.vega.ui.components.AiTextDiffApprovalDialog
import com.aca.vega.ui.components.MergeNotesPreviewDialog
import com.aca.vega.ui.components.QuickCaptureSheet
import com.aca.vega.ui.components.TemplatePickerAndManagerDialog
import com.aca.vega.ui.editor.NoteEditorScreen
import com.aca.vega.ui.normal.NormalModeScreen
import com.aca.vega.ui.settings.SettingsScreen
import com.aca.vega.ui.space3d.Space3DScreen

@Composable
fun VegaApp(
    viewModel: VegaViewModel,
    isSpeechListening: Boolean,
    speechPartialText: String,
    onStartSpeechDictation: ((String) -> Unit) -> Unit,
    onStopSpeechDictation: () -> Unit,
    onRequestPickImage: ((Uri) -> Unit) -> Unit,
    onRequestPickDocument: ((Uri) -> Unit) -> Unit,
    onOpenAttachment: (String, String) -> Unit,
    onRequestExportBackup: () -> Unit,
    onRequestImportBackup: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val attachmentManager = remember(context) { AttachmentAndBackupManager(context.applicationContext) }

    val appMode by viewModel.appMode.collectAsState()
    val normalViewType by viewModel.normalViewType.collectAsState()
    val filterScope by viewModel.filterScope.collectAsState()
    val selectedFolderFilterId by viewModel.selectedFolderFilterId.collectAsState()
    val selectedTagFilter by viewModel.selectedTagFilter.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSearchBarVisible by viewModel.isSearchBarVisible.collectAsState()

    val activeEditorNoteId by viewModel.activeEditorNoteId.collectAsState()
    val activeEditorNote by viewModel.activeEditorNote.collectAsState()
    val activeNoteBacklinks by viewModel.activeEditorBacklinks.collectAsState()
    val activeNoteVersions by viewModel.activeEditorVersions.collectAsState()

    val allNotes by viewModel.spaceVisibleNotes.collectAsState()
    val activeNotes by viewModel.activeNotes.collectAsState()
    val filteredNormalNotes by viewModel.filteredNormalNotes.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val allLinks by viewModel.allLinks.collectAsState()
    val templates by viewModel.templates.collectAsState()
    val allAvailableTags by viewModel.allTags.collectAsState()

    val selected3DNoteId by viewModel.selected3DNoteId.collectAsState()
    val selected3DNoteLinkedIds by viewModel.selected3DNoteLinkedIds.collectAsState()
    val spaceInteractionMode by viewModel.spaceInteractionMode.collectAsState()
    val cameraFocusTarget by viewModel.cameraFocusTarget.collectAsState()
    val cameraFocusTriggerId by viewModel.cameraFocusTriggerId.collectAsState()
    val spaceRenderData by viewModel.spaceRenderData.collectAsState()
    val spaceSearchMatches by viewModel.spaceSearchMatches.collectAsState()
    val spaceSearchMatchCursor by viewModel.searchMatchIndex.collectAsState()

    val isAiChatSheetOpen by viewModel.isAiChatSheetOpen.collectAsState()
    val activeAiRoom by viewModel.activeAiRoom.collectAsState()
    val selectedAiContextFolderId by viewModel.aiSelectedFolderId.collectAsState()
    val selectedAiContextPlanetIds by viewModel.aiSelectedPlanetNoteIds.collectAsState()
    val isAiRequestLoading by viewModel.isAiLoading.collectAsState()
    val aiChatMessages by viewModel.aiChatMessages.collectAsState()
    val pendingAiProposal by viewModel.pendingAiProposal.collectAsState()
    val ghostSpaceLayoutProposal by viewModel.ghostSpaceLayoutProposal.collectAsState()
    val pendingMergePreview by viewModel.mergePreview.collectAsState()

    val settingsState by viewModel.settingsState.collectAsState()
    val aiProvider = settingsState.aiProvider
    val modelName = settingsState.modelName
    val showSpaceLabels = settingsState.showSpaceLabels
    val showSpaceSectorGuides = settingsState.showSpaceSectorGuides

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showQuickCapture by rememberSaveable { mutableStateOf(false) }
    var showTemplateDialog by rememberSaveable { mutableStateOf(false) }
    val appLockCtx = LocalContext.current
    var isAppLocked by rememberSaveable { mutableStateOf(AppLockManager.isPinEnabled(appLockCtx)) }
    if (isAppLocked) {
        PinLockScreen(onUnlocked = { isAppLocked = false })
        return
    }

    var cameraState by remember { mutableStateOf(Camera3DState()) }

    LaunchedEffect(cameraFocusTriggerId, cameraFocusTarget) {
        val target = cameraFocusTarget
        if (target != null) {
            cameraState = cameraState.copy(
                target = target,
                panOffsetX = 0f,
                panOffsetY = 0f
            )
        }
    }

    val linkCountsByNoteId = remember(allLinks) {
        val map = mutableMapOf<Long, Int>()
        for (link in allLinks) {
            map[link.sourceNoteId] = (map[link.sourceNoteId] ?: 0) + 1
            map[link.targetNoteId] = (map[link.targetNoteId] ?: 0) + 1
        }
        map
    }

    val connectedNotesForSelected3D = remember(selected3DNoteLinkedIds, activeNotes) {
        activeNotes.filter { it.id in selected3DNoteLinkedIds }
    }

    val searchMatchingIds = remember(spaceSearchMatches, searchQuery) {
        if (searchQuery.isBlank()) emptySet() else spaceSearchMatches.map { it.id }.toSet()
    }

    val sectorLabels = remember(spaceRenderData.first, folders) {
        val nodes = spaceRenderData.first
        if (nodes.isEmpty()) {
            emptyList()
        } else {
            val grouped = nodes.groupBy { it.folderId }
            grouped.map { (fId, groupNodes) ->
                val folder = folders.firstOrNull { it.id == fId }
                val avgX = groupNodes.map { it.position.x }.average().toFloat()
                val avgY = groupNodes.map { it.position.y }.average().toFloat()
                val avgZ = groupNodes.map { it.position.z }.average().toFloat()
                SpaceSectorLabelModel(
                    folderId = fId,
                    name = folder?.name ?: "Gelen Kutusu",
                    colorHex = folder?.colorHex ?: "#5A6B5C",
                    centerPos = Vec3(avgX, avgY, avgZ),
                    noteCount = groupNodes.size
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            if (msg.isNotBlank()) {
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank() && !isSearchBarVisible) {
            viewModel.setSearchBarVisible(true)
        }
    }

    BackHandler(
        enabled = showSettings ||
            isAiChatSheetOpen ||
            showQuickCapture ||
            showTemplateDialog ||
            activeEditorNoteId != null ||
            isSearchBarVisible ||
            selected3DNoteId != null
    ) {
        when {
            isAiChatSheetOpen -> viewModel.closeAiChatSheet()
            showQuickCapture -> showQuickCapture = false
            showTemplateDialog -> showTemplateDialog = false
            showSettings -> showSettings = false
            activeEditorNoteId != null -> viewModel.closeNoteEditor()
            isSearchBarVisible -> {
                viewModel.updateSearchQuery("")
                viewModel.setSearchBarVisible(false)
            }
            selected3DNoteId != null -> viewModel.select3DNote(null)
        }
    }

    val isFullScreenOverlay = activeEditorNote != null || showSettings

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        topBar = {
            if (!isFullScreenOverlay) {
                VegaTopHeaderBar(
                    appMode = appMode,
                    searchQuery = searchQuery,
                    isSearchExpanded = isSearchBarVisible,
                    searchMatchCount = if (appMode == AppMode.SPACE_3D) {
                        spaceSearchMatches.size
                    } else {
                        filteredNormalNotes.size
                    },
                    searchMatchIndex = spaceSearchMatchCursor,
                    hasPendingProposal = pendingAiProposal != null || ghostSpaceLayoutProposal != null,
                    onToggleMode = { viewModel.toggleAppMode() },
                    onToggleSearch = {
                        if (isSearchBarVisible) {
                            viewModel.updateSearchQuery("")
                            viewModel.setSearchBarVisible(false)
                        } else {
                            viewModel.setSearchBarVisible(true)
                        }
                    },
                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                    onNextSearchMatch = { viewModel.focusNextSpaceSearchMatch() },
                    onOpenDailyNote = { viewModel.openOrCreateDailyNote() },
                    onOpenTemplates = { showTemplateDialog = true },
                    onOpenAiChat = {
                        val defaultRoom = if (appMode == AppMode.SPACE_3D) {
                            AiChatRoomType.SPACE_3D
                        } else {
                            AiChatRoomType.GENERAL_FOLDER
                        }
                        viewModel.openAiChatSheet(defaultRoom)
                    },
                    onOpenSettings = { showSettings = true }
                )
            }
        },
        floatingActionButton = {
            if (!isFullScreenOverlay) {
                VegaFloatingActionButtons(
                    appMode = appMode,
                    hasSpaceSelection = selected3DNoteId != null,
                    onQuickCapture = { showQuickCapture = true },
                    onNewNote = {
                        viewModel.createNewBlankNote(
                            folderId = selectedFolderFilterId
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val currentEditorNote = activeEditorNote
            when {
                showSettings -> {
                    SettingsScreen(
                        settings = settingsState,
                        templates = templates,
                        onBack = { showSettings = false },
                        onUpdateTheme = { viewModel.updateThemePreference(it) },
                        onUpdateAiConfig = { provider, key, model ->
                            viewModel.saveAiConfiguration(provider, key, model)
                        },
                        onClearApiKey = { viewModel.clearApiKey() },
                        onRelayoutSpaceToStandard = { viewModel.reorganizeSpaceToStandard() },
                        onSaveTemplate = { id, name, titlePattern, contentMarkdown, _ ->
                            viewModel.saveTemplate(
                                templateId = id.takeIf { it > 0L },
                                name = name,
                                defaultTitlePattern = titlePattern,
                                contentMarkdown = contentMarkdown
                            )
                        },
                        onDeleteTemplate = { templateId ->
                            viewModel.deleteTemplate(templateId)
                        },
                        onExportLocalBackup = {
                            onRequestExportBackup()
                        },
                        onRequestExportToFile = {
                            onRequestExportBackup()
                        },
                        onRequestImportFromFile = {
                            onRequestImportBackup()
                        }
                    )
                }

                currentEditorNote != null -> {
                    NoteEditorScreen(
                        note = currentEditorNote,
                        allNotes = allNotes,
                        folders = folders,
                        backlinks = activeNoteBacklinks,
                        versions = activeNoteVersions,
                        isDictating = isSpeechListening,
                        dictationPartialText = speechPartialText,
                        onSaveNote = { title, content, folderId, tagsCsv, attachmentsJson ->
                            val parsedTags = tagsCsv
                                .split(",")
                                .map { it.trim().removePrefix("#") }
                                .filter { it.isNotEmpty() }
                            viewModel.saveNoteContent(
                                noteId = currentEditorNote.id,
                                title = title,
                                content = content,
                                folderId = folderId,
                                tags = parsedTags,
                                attachmentsJson = attachmentsJson
                            )
                        },
                        onTogglePin = {
                            viewModel.togglePinNote(currentEditorNote.id)
                        },
                        onBack = {
                            viewModel.closeNoteEditor()
                        },
                        onNavigateToNoteById = { targetId ->
                            viewModel.openNoteInEditor(targetId)
                        },
                        onNavigateToNoteByTitle = { targetTitle ->
                            viewModel.openOrCreateWikiLink(currentEditorNote.id, targetTitle)
                        },
                        onCreateLinkedNote = { satelliteTitle ->
                            viewModel.createConnectedSatelliteNote(
                                parentNoteId = currentEditorNote.id,
                                title = satelliteTitle,
                                openImmediately = true
                            )
                        },
                        onStartDictation = {
                            onStartSpeechDictation { finalText ->
                                val appended = if (currentEditorNote.content.isBlank()) {
                                    finalText
                                } else {
                                    "${currentEditorNote.content.trimEnd()} $finalText"
                                }
                                viewModel.saveNoteContent(
                                    noteId = currentEditorNote.id,
                                    title = currentEditorNote.title,
                                    content = appended,
                                    folderId = currentEditorNote.folderId,
                                    tags = currentEditorNote.tagList(),
                                    attachmentsJson = currentEditorNote.attachmentsJson
                                )
                            }
                        },
                        onStopDictation = {
                            onStopSpeechDictation()
                        },
                        onAttachUri = { uri ->
                            viewModel.attachFileToNote(currentEditorNote.id, uri)
                        },
                        onRemoveAttachment = { attachmentId ->
                            viewModel.removeAttachmentFromNote(currentEditorNote.id, attachmentId)
                        },
                        onLoadAttachmentThumbnail = { relativePath ->
                            runCatching { viewModel.getAttachmentShareUri(relativePath)?.let { u -> context.contentResolver.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it) } } }.getOrNull()
                        },
                        onResolveAttachmentShareUri = { relativePath ->
                            viewModel.getAttachmentShareUri(relativePath)
                        },
                        onRestoreVersion = { version ->
                            viewModel.restoreNoteVersion(version)
                        },
                        onOpenEditorAiChat = {
                            viewModel.openAiChatSheet(AiChatRoomType.EDITOR)
                        }
                    )
                }

                else -> {
                    Crossfade(
                        targetState = appMode,
                        label = "VegaMainModeCrossfade"
                    ) { mode ->
                        when (mode) {
                            AppMode.NORMAL -> {
                                NormalModeScreen(
                                    notes = filteredNormalNotes,
                                    allFolders = folders,
                                    templates = templates,
                                    availableTags = allAvailableTags,
                                    linkCountsByNoteId = linkCountsByNoteId,
                                    viewType = normalViewType,
                                    filterScope = filterScope,
                                    selectedFolderId = selectedFolderFilterId,
                                    selectedTag = selectedTagFilter,
                                    searchQuery = searchQuery,
                                    onViewTypeChange = { viewModel.setNormalViewType(it) },
                                    onFilterScopeChange = { viewModel.setFilterScope(it) },
                                    onSelectFolderFilter = { folderId ->
                                        viewModel.selectFolderFilter(folderId, unfiledOnly = false)
                                    },
                                    onSelectTagFilter = { tag ->
                                        viewModel.selectTagFilter(tag)
                                    },
                                    onOpenNote = { noteId ->
                                        viewModel.openNoteInEditor(noteId)
                                    },
                                    onCreateBlankNote = { folderId ->
                                        viewModel.createNewBlankNote(folderId)
                                    },
                                    onCreateNoteFromTemplate = { template, folderId ->
                                        viewModel.createNoteFromTemplate(template, folderId)
                                    },
                                    onCreateFolder = { name, colorHex ->
                                        viewModel.createFolder(name, colorHex)
                                    },
                                    onRenameFolder = { folder, newName ->
                                        viewModel.renameFolder(folder.id, newName)
                                    },
                                    onDeleteFolder = { folder ->
                                        viewModel.deleteFolder(folder.id)
                                    },
                                    onTogglePin = { note ->
                                        viewModel.togglePinNote(note.id)
                                    },
                                    onToggleArchive = { note ->
                                        viewModel.toggleArchiveNote(note.id)
                                    },
                                    onMoveToFolder = { note, folderId ->
                                        viewModel.moveNoteToFolder(note.id, folderId)
                                    },
                                    onMoveToTrash = { note ->
                                        viewModel.moveNoteToTrash(note.id)
                                    },
                                    onRestoreFromTrash = { note ->
                                        viewModel.restoreNoteFromTrash(note.id)
                                    },
                                    onDeletePermanently = { note ->
                                        viewModel.deleteNotePermanently(note.id)
                                    },
                                    onEmptyTrash = {
                                        viewModel.emptyTrash()
                                    }
                                )
                            }

                            AppMode.SPACE_3D -> {
                                val (nodes, edges) = spaceRenderData
                                Space3DScreen(
                                    nodes = nodes,
                                    edges = edges,
                                    sectorLabels = sectorLabels,
                                    allActiveNotes = activeNotes,
                                    folders = folders,
                                    availableTags = allAvailableTags,
                                    selectedFolderId = selectedFolderFilterId,
                                    selectedTag = selectedTagFilter,
                                    selectedNoteId = selected3DNoteId,
                                    connectedNotesForSelected = connectedNotesForSelected3D,
                                    cameraState = cameraState,
                                    interactionMode = spaceInteractionMode,
                                    searchQuery = searchQuery,
                                    searchMatchingIds = searchMatchingIds,
                                    showSpaceLabels = showSpaceLabels,
                                    showSectorGuides = showSpaceSectorGuides,
                                    activeGhostProposal = ghostSpaceLayoutProposal,
                                    aiContextPlanetIds = selectedAiContextPlanetIds,
                                    onCameraChanged = { newCam ->
                                        cameraState = newCam
                                    },
                                    onResetCamera = {
                                        cameraState = Camera3DState()
                                        viewModel.resetCameraToOrigin()
                                    },
                                    onFocusPosition = { targetPos ->
                                        cameraState = cameraState.copy(
                                            target = targetPos,
                                            panOffsetX = 0f,
                                            panOffsetY = 0f
                                        )
                                        viewModel.focusCameraOnPosition(targetPos)
                                    },
                                    onSelectFolderFilter = { folderId ->
                                        viewModel.selectFolderFilter(folderId, unfiledOnly = false)
                                    },
                                    onSelectTagFilter = { tag ->
                                        viewModel.selectTagFilter(tag)
                                    },
                                    onSelectNote = { noteId ->
                                        viewModel.select3DNote(noteId, focusCamera = false)
                                    },
                                    onOpenNoteInEditor = { noteId ->
                                        viewModel.openNoteInEditor(noteId)
                                    },
                                    onSetInteractionMode = { mode ->
                                        viewModel.setSpaceInteractionMode(mode)
                                    },
                                    onCommitNodePosition = { noteId, newPos ->
                                        viewModel.lockNotePositionIn3DSpace(noteId, newPos)
                                    },
                                    onCreateConnectedSatellite = { parentNoteId, satelliteTitle ->
                                        viewModel.createConnectedSatelliteNote(
                                            parentNoteId = parentNoteId,
                                            title = satelliteTitle,
                                            openImmediately = false
                                        )
                                    },
                                    onToggleLinkBetweenNotes = { firstId, secondId ->
                                        viewModel.toggleLinkBetweenNotes(firstId, secondId)
                                    },
                                    onRequestMergeNotes = { primaryId, secondaryId ->
                                        viewModel.prepareMergeNotesPreview(primaryId, secondaryId)
                                    },
                                    onReorganizeStandardLayout = {
                                        viewModel.reorganizeSpaceToStandard()
                                    },
                                    onOpenSpaceAiChat = {
                                        viewModel.openAiChatSheet(AiChatRoomType.SPACE_3D)
                                    },
                                    onApproveGhostProposal = { proposal ->
                                        viewModel.confirmAndApplyAiProposal(proposal)
                                    },
                                    onDismissGhostProposal = {
                                        viewModel.dismissGhostSpaceLayoutProposal()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickCapture) {
        QuickCaptureSheet(
            folders = folders,
            initialFolderId = selectedFolderFilterId,
            isListeningVoice = isSpeechListening,
            partialVoiceText = speechPartialText,
            voiceError = null,
            onToggleVoiceDictation = { onFinalText ->
                if (isSpeechListening) {
                    onStopSpeechDictation()
                } else {
                    onStartSpeechDictation(onFinalText)
                }
            },
            onDismiss = { showQuickCapture = false },
            onSaveQuickNote = { title, content, folderId, tagsCsv, openInEditor ->
                viewModel.quickCaptureNote(
                    title = title,
                    content = content,
                    folderId = folderId,
                    tagsCsv = tagsCsv,
                    openInEditor = openInEditor
                )
                showQuickCapture = false
            }
        )
    }

    if (showTemplateDialog) {
        TemplatePickerAndManagerDialog(
            templates = templates,
            folders = folders,
            initialFolderId = selectedFolderFilterId,
            onDismiss = { showTemplateDialog = false },
            onCreateNoteFromTemplate = { template, customTitle, folderId ->
                viewModel.createNoteFromTemplate(
                    template = template,
                    folderId = folderId,
                    customTitle = customTitle
                )
                showTemplateDialog = false
            },
            onSaveTemplate = { id, name, defaultTitlePattern, contentMarkdown ->
                viewModel.saveTemplate(
                    templateId = id?.takeIf { it > 0L },
                    name = name,
                    defaultTitlePattern = defaultTitlePattern,
                    contentMarkdown = contentMarkdown
                )
            },
            onDeleteTemplate = { template ->
                viewModel.deleteTemplate(template.id)
            }
        )
    }

    if (isAiChatSheetOpen) {
        AiChatSheet(
            activeRoom = activeAiRoom,
            onSelectRoom = { viewModel.setActiveAiRoom(it) },
            messages = aiChatMessages,
            isSending = isAiRequestLoading,
            hasValidApiKey = settingsState.hasValidApiKey,
            aiProvider = aiProvider,
            aiModelName = modelName,
            activeEditorNote = activeEditorNote,
            allFolders = folders,
            allActiveNotes = activeNotes,
            selectedGeneralFolderId = selectedAiContextFolderId,
            onSelectGeneralFolder = { viewModel.selectAiContextFolder(it) },
            selectedGeneralNoteIds = selectedAiContextPlanetIds,
            onToggleGeneralNoteSelection = { viewModel.toggleAiContextPlanetNote(it) },
            onClearGeneralNoteSelection = {
                selectedAiContextPlanetIds.toList().forEach { id ->
                    viewModel.toggleAiContextPlanetNote(id)
                }
            },
            pendingProposal = pendingAiProposal ?: ghostSpaceLayoutProposal,
            onSendMessage = { viewModel.sendAiMessage(it) },
            onClearRoomHistory = { viewModel.clearCurrentAiChatHistory() },
            onOpenProposalPreview = { proposal ->
                viewModel.triggerAiProposalPreview(proposal)
            },
            onNavigateToSettings = {
                viewModel.closeAiChatSheet()
                showSettings = true
            },
            onDismiss = { viewModel.closeAiChatSheet() }
        )
    }

    pendingMergePreview?.let { mergePreview ->
        MergeNotesPreviewDialog(
            preview = mergePreview,
            onConfirmMerge = { mergedTitle, mergedContent, archiveSecondary ->
                viewModel.confirmMergeNotes(mergedTitle, mergedContent, archiveSecondary)
            },
            onDismiss = {
                viewModel.dismissMergePreview()
            }
        )
    }

    when (val proposal = pendingAiProposal) {
        is PendingAiProposal.TextDiffProposal -> {
            AiTextDiffApprovalDialog(
                proposal = proposal,
                onApproveAndApply = { approvedProposal ->
                    viewModel.confirmAndApplyAiProposal(approvedProposal)
                },
                onReject = {
                    viewModel.dismissPendingAiProposal()
                }
            )
        }

        is PendingAiProposal.FolderRestructureProposal -> {
            AiFolderRestructureApprovalDialog(
                proposal = proposal,
                onApproveAndApply = { approvedProposal ->
                    viewModel.confirmAndApplyAiProposal(approvedProposal)
                },
                onReject = {
                    viewModel.dismissPendingAiProposal()
                }
            )
        }

        is PendingAiProposal.Space3DLayoutProposal -> {
            if (appMode != AppMode.SPACE_3D) {
                LaunchedEffect(proposal) {
                    viewModel.setAppMode(AppMode.SPACE_3D)
                }
            }
        }

        null -> Unit
    }
}

@Composable
private fun VegaTopHeaderBar(
    appMode: AppMode,
    searchQuery: String,
    isSearchExpanded: Boolean,
    searchMatchCount: Int,
    searchMatchIndex: Int,
    hasPendingProposal: Boolean,
    onToggleMode: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onNextSearchMatch: () -> Unit,
    onOpenDailyNote: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenAiChat: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Vega",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.4.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    ModeTogglePill(
                        appMode = appMode,
                        onToggleMode = onToggleMode
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onToggleSearch,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = if (isSearchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                            contentDescription = "Global Arama",
                            tint = if (isSearchExpanded || searchQuery.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    var topMenuExpanded by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { topMenuExpanded = true }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Menü", tint = if (hasPendingProposal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(21.dp))
                        }
                        if (hasPendingProposal) {
                            Box(modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp).size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                        }
                        DropdownMenu(expanded = topMenuExpanded, onDismissRequest = { topMenuExpanded = false }) {
                            DropdownMenuItem(text = { Text("Günlük Not") }, leadingIcon = { Icon(Icons.Outlined.CalendarToday, null, Modifier.size(18.dp)) }, onClick = { topMenuExpanded = false; onOpenDailyNote() })
                            DropdownMenuItem(text = { Text("Şablonlar") }, leadingIcon = { Icon(Icons.Outlined.SaveAlt, null, Modifier.size(18.dp)) }, onClick = { topMenuExpanded = false; onOpenTemplates() })
                            DropdownMenuItem(text = { Text("AI Asistan") }, leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(18.dp)) }, onClick = { topMenuExpanded = false; onOpenAiChat() })
                            DropdownMenuItem(text = { Text("Ayarlar & PIN Kilidi") }, leadingIcon = { Icon(Icons.Outlined.Settings, null, Modifier.size(18.dp)) }, onClick = { topMenuExpanded = false; onOpenSettings() })
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isSearchExpanded || searchQuery.isNotBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                GlobalSearchBarRow(
                    query = searchQuery,
                    appMode = appMode,
                    matchCount = searchMatchCount,
                    matchIndex = searchMatchIndex,
                    onQueryChange = onSearchQueryChange,
                    onNextMatch = onNextSearchMatch,
                    onCloseSearch = onToggleSearch
                )
            }

            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun ModeTogglePill(
    appMode: AppMode,
    onToggleMode: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.clickable(onClick = onToggleMode)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val isNormal = appMode == AppMode.NORMAL
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isNormal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = if (isNormal) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Notlar",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isNormal) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val isSpace = appMode == AppMode.SPACE_3D
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSpace) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Public,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = if (isSpace) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "3D Uzay",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSpace) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GlobalSearchBarRow(
    query: String,
    appMode: AppMode,
    matchCount: Int,
    matchIndex: Int,
    onQueryChange: (String) -> Unit,
    onNextMatch: () -> Unit,
    onCloseSearch: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))

                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = if (appMode == AppMode.SPACE_3D) {
                                "3D uzayda başlık, içerik veya #etiket ara (kamerayı odaklar)..."
                            } else {
                                "Başlık, içerik veya #etiket içinde anlık ara..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (appMode == AppMode.SPACE_3D && matchCount > 0) {
                                    onNextMatch()
                                }
                                focusManager.clearFocus()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }

                if (query.isNotBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (matchCount > 0) {
                            if (appMode == AppMode.SPACE_3D) {
                                "${(matchIndex + 1).coerceAtMost(matchCount)}/$matchCount"
                            } else {
                                "$matchCount sonuç"
                            }
                        } else {
                            "0 sonuç"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (matchCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }
        }

        if (appMode == AppMode.SPACE_3D && query.isNotBlank() && matchCount > 1) {
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onNextMatch,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Sonraki Eşleşmeye Odakla",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (query.isNotBlank()) {
            IconButton(
                onClick = {
                    onQueryChange("")
                    onCloseSearch()
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Aramayı Temizle",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun VegaFloatingActionButtons(
    appMode: AppMode,
    hasSpaceSelection: Boolean,
    onQuickCapture: () -> Unit,
    onNewNote: () -> Unit
) {
    if (appMode == AppMode.SPACE_3D && hasSpaceSelection) {
        return
    }

    Column(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(end = 4.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FloatingActionButton(
            onClick = onQuickCapture,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 2.dp,
                pressedElevation = 4.dp
            ),
            modifier = Modifier.size(46.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Bolt,
                contentDescription = "3 Saniyede Hızlı Not (Quick Capture)",
                modifier = Modifier.size(20.dp)
            )
        }

        ExtendedFloatingActionButton(
            onClick = onNewNote,
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 2.dp,
                pressedElevation = 5.dp
            ),
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            },
            text = {
                Text(
                    text = "Yeni Not",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        )
    }
}
