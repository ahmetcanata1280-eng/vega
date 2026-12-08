package com.aca.vega.ui.normal
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.ArrowDropDown

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aca.vega.data.local.FolderEntity
import com.aca.vega.data.local.NoteEntity
import com.aca.vega.data.local.TemplateEntity
import com.aca.vega.domain.markdown.MarkdownHelper
import com.aca.vega.domain.model.NormalViewType
import com.aca.vega.domain.model.NoteFilterScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val EditorialFolderPalette = listOf(
    "#5A6B5C",
    "#7A6A53",
    "#5E6B7A",
    "#8A6B5D",
    "#6B687A",
    "#737A5E"
)

@Composable
fun NormalModeScreen(
    notes: List<NoteEntity>,
    allFolders: List<FolderEntity>,
    templates: List<TemplateEntity>,
    availableTags: List<String>,
    linkCountsByNoteId: Map<Long, Int>,
    viewType: NormalViewType,
    filterScope: NoteFilterScope,
    selectedFolderId: Long?,
    selectedTag: String?,
    searchQuery: String,
    onViewTypeChange: (NormalViewType) -> Unit,
    onFilterScopeChange: (NoteFilterScope) -> Unit,
    onSelectFolderFilter: (Long?) -> Unit,
    onSelectTagFilter: (String?) -> Unit,
    onOpenNote: (Long) -> Unit,
    onCreateBlankNote: (Long?) -> Unit,
    onCreateNoteFromTemplate: (TemplateEntity, Long?) -> Unit,
    onCreateFolder: (name: String, colorHex: String) -> Unit,
    onRenameFolder: (FolderEntity, String) -> Unit,
    onDeleteFolder: (FolderEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onToggleArchive: (NoteEntity) -> Unit,
    onMoveToFolder: (NoteEntity, Long?) -> Unit,
    onMoveToTrash: (NoteEntity) -> Unit,
    onRestoreFromTrash: (NoteEntity) -> Unit,
    onDeletePermanently: (NoteEntity) -> Unit,
    onEmptyTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var folderToEdit by remember { mutableStateOf<FolderEntity?>(null) }
    var folderToDelete by remember { mutableStateOf<FolderEntity?>(null) }
    var notePendingMoveFolder by remember { mutableStateOf<NoteEntity?>(null) }
    notePendingMoveFolder?.let { targetNote ->
        AlertDialog(
            onDismissRequest = { notePendingMoveFolder = null },
            title = { Text("Klasöre Taşı") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onMoveToFolder(targetNote, null)
                            notePendingMoveFolder = null
                        }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = targetNote.folderId == null, onClick = {
                            onMoveToFolder(targetNote, null)
                            notePendingMoveFolder = null
                        })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gelen Kutusu", style = MaterialTheme.typography.bodyMedium)
                    }
                    allFolders.forEach { folder ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onMoveToFolder(targetNote, folder.id)
                                notePendingMoveFolder = null
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = targetNote.folderId == folder.id, onClick = {
                                onMoveToFolder(targetNote, folder.id)
                                notePendingMoveFolder = null
                            })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(folder.name, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { notePendingMoveFolder = null }) { Text("İptal") }
            }
        )
    }
    var showTemplatePickerForFolder by remember { mutableStateOf<Pair<Boolean, Long?>>(false to null) }
    var notePendingPermanentDelete by remember { mutableStateOf<NoteEntity?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }

    val folderMap = remember(allFolders) { allFolders.associateBy { it.id } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NormalControlsHeader(
            viewType = viewType,
            filterScope = filterScope,
            allFolders = allFolders,
            availableTags = availableTags,
            selectedFolderId = selectedFolderId,
            selectedTag = selectedTag,
            isTrashNonEmpty = filterScope == NoteFilterScope.TRASH && notes.isNotEmpty(),
            onViewTypeChange = onViewTypeChange,
            onFilterScopeChange = onFilterScopeChange,
            onSelectFolderFilter = onSelectFolderFilter,
            onSelectTagFilter = onSelectTagFilter,
            onOpenNewFolderDialog = { showCreateFolderDialog = true },
            onOpenTemplateSheet = { showTemplatePickerForFolder = true to selectedFolderId },
            onRequestEmptyTrash = { showEmptyTrashConfirm = true }
        )

        HorizontalDivider(
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )

        if (notes.isEmpty() && viewType != NormalViewType.FOLDER_TREE) {
            EmptyNotesState(
                filterScope = filterScope,
                searchQuery = searchQuery,
                selectedFolderName = selectedFolderId?.let { id ->
                    if (id == -1L) "Gelen Kutusu" else folderMap[id]?.name
                },
                selectedTag = selectedTag,
                onCreateBlankNote = {
                    val targetFolder = selectedFolderId?.takeIf { it > 0L }
                    onCreateBlankNote(targetFolder)
                },
                onOpenTemplates = {
                    val targetFolder = selectedFolderId?.takeIf { it > 0L }
                    showTemplatePickerForFolder = true to targetFolder
                }
            )
        } else {
            when (viewType) {
                NormalViewType.LIST -> {
                    NoteListContent(
                        notes = notes,
                        folderMap = folderMap,
                        linkCountsByNoteId = linkCountsByNoteId,
                        onOpenNote = onOpenNote,
                        onSelectTagFilter = onSelectTagFilter,
                        onTogglePin = onTogglePin,
                        onToggleArchive = onToggleArchive,
                        onRequestMoveFolder = { notePendingMoveFolder = it },
                        onMoveToTrash = onMoveToTrash,
                        onRestoreFromTrash = onRestoreFromTrash,
                        onRequestPermanentDelete = { notePendingPermanentDelete = it }
                    )
                }

                NormalViewType.GRID -> {
                    NoteGridContent(
                        notes = notes,
                        folderMap = folderMap,
                        linkCountsByNoteId = linkCountsByNoteId,
                        onOpenNote = onOpenNote,
                        onSelectTagFilter = onSelectTagFilter,
                        onTogglePin = onTogglePin,
                        onToggleArchive = onToggleArchive,
                        onRequestMoveFolder = { notePendingMoveFolder = it },
                        onMoveToTrash = onMoveToTrash,
                        onRestoreFromTrash = onRestoreFromTrash,
                        onRequestPermanentDelete = { notePendingPermanentDelete = it }
                    )
                }

                NormalViewType.FOLDER_TREE -> {
                    FolderTreeContent(
                        notes = notes,
                        allFolders = allFolders,
                        linkCountsByNoteId = linkCountsByNoteId,
                        filterScope = filterScope,
                        onOpenNote = onOpenNote,
                        onCreateNoteInFolder = onCreateBlankNote,
                        onCreateTemplateNoteInFolder = { folderId ->
                            showTemplatePickerForFolder = true to folderId
                        },
                        onOpenNewFolderDialog = { showCreateFolderDialog = true },
                        onEditFolder = { folderToEdit = it },
                        onRequestDeleteFolder = { folderToDelete = it },
                        onTogglePin = onTogglePin,
                        onToggleArchive = onToggleArchive,
                        onRequestMoveFolder = { notePendingMoveFolder = it },
                        onMoveToTrash = onMoveToTrash,
                        onRestoreFromTrash = onRestoreFromTrash,
                        onRequestPermanentDelete = { notePendingPermanentDelete = it }
                    )
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        FolderEditorDialog(
            initialName = "",
            initialColorHex = EditorialFolderPalette[allFolders.size % EditorialFolderPalette.size],
            title = "Yeni Klasör (3D Sektörü)",
            confirmLabel = "Oluştur",
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { name, colorHex ->
                onCreateFolder(name, colorHex)
                showCreateFolderDialog = false
            }
        )
    }

    folderToEdit?.let { editing ->
        FolderEditorDialog(
            initialName = editing.name,
            initialColorHex = editing.colorHex,
            title = "Klasörü Düzenle",
            confirmLabel = "Kaydet",
            onDismiss = { folderToEdit = null },
            onConfirm = { newName, _ ->
                onRenameFolder(editing, newName)
                folderToEdit = null
            }
        )
    }

    folderToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            title = {
                Text(
                    text = "Klasörü Kaldır",
                    fontFamily = FontFamily.Serif
                )
            },
            text = {
                Text(
                    text = "\"${target.name}\" klasörü silinecek. İçindeki notlar silinmez; merkezdeki Gelen Kutusu sektörüne aktarılır."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFolder(target)
                        folderToDelete = null
                    }
                ) {
                    Text("Klasörü Kaldır", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { folderToDelete = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showTemplatePickerForFolder.first) {
        val targetFolderId = showTemplatePickerForFolder.second?.takeIf { it > 0L }
        TemplateQuickLaunchDialog(
            templates = templates,
            targetFolderName = targetFolderId?.let { folderMap[it]?.name },
            onDismiss = { showTemplatePickerForFolder = false to null },
            onSelectBlank = {
                showTemplatePickerForFolder = false to null
                onCreateBlankNote(targetFolderId)
            },
            onSelectTemplate = { template ->
                showTemplatePickerForFolder = false to null
                onCreateNoteFromTemplate(template, targetFolderId)
            }
        )
    }

    notePendingPermanentDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { notePendingPermanentDelete = null },
            title = {
                Text(
                    text = "Kalıcı Olarak Sil",
                    fontFamily = FontFamily.Serif
                )
            },
            text = {
                Text(
                    text = "\"${note.title.ifBlank { "Adsız Not" }}\" ve sürüm geçmişi kalıcı olarak silinecek. Bu işlem geri alınamaz."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePermanently(note)
                        notePendingPermanentDelete = null
                    }
                ) {
                    Text("Kalıcı Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { notePendingPermanentDelete = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showEmptyTrashConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            title = {
                Text(
                    text = "Çöp Kutusunu Boşalt",
                    fontFamily = FontFamily.Serif
                )
            },
            text = {
                Text("Çöp kutusundaki tüm notlar kalıcı olarak silinecek. Devam edilsin mi?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEmptyTrash()
                        showEmptyTrashConfirm = false
                    }
                ) {
                    Text("Tümünü Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) {
                    Text("İptal")
                }
            }
        )
    }
}

@Composable
private fun NormalControlsHeader(
    viewType: NormalViewType,
    filterScope: NoteFilterScope,
    allFolders: List<FolderEntity>,
    availableTags: List<String>,
    selectedFolderId: Long?,
    selectedTag: String?,
    isTrashNonEmpty: Boolean,
    onViewTypeChange: (NormalViewType) -> Unit,
    onFilterScopeChange: (NoteFilterScope) -> Unit,
    onSelectFolderFilter: (Long?) -> Unit,
    onSelectTagFilter: (String?) -> Unit,
    onOpenNewFolderDialog: () -> Unit,
    onOpenTemplateSheet: () -> Unit,
    onRequestEmptyTrash: () -> Unit
) {
    var scopeMenuOpen by remember { mutableStateOf(false) }
    var showTagBar by remember { mutableStateOf(false) }

    fun scopeTitle(s: NoteFilterScope): String = when {
        s.name.contains("PIN", true) -> "Sabitlenenler"
        s.name.contains("ARCH", true) -> "Arşiv"
        s.name.contains("TRASH", true) -> "Çöp Kutusu"
        else -> "Notlar"
    }

    val activeFolderName = allFolders.firstOrNull { it.id == selectedFolderId }?.name
    val viewLabel = when {
        viewType.name.contains("LIST", true) -> "Liste"
        viewType.name.contains("GRID", true) || viewType.name.contains("CARD", true) -> "Kart"
        else -> "Ağaç"
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clickable { scopeMenuOpen = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (activeFolderName != null) "${scopeTitle(filterScope)} · $activeFolderName" else scopeTitle(filterScope),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
                DropdownMenu(expanded = scopeMenuOpen, onDismissRequest = { scopeMenuOpen = false }) {
                    NoteFilterScope.entries.forEach { sc ->
                        DropdownMenuItem(
                            text = { Text(scopeTitle(sc)) },
                            onClick = { scopeMenuOpen = false; onFilterScopeChange(sc); onSelectFolderFilter(null) }
                        )
                    }
                    if (allFolders.isNotEmpty()) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Tüm Klasörler") },
                            onClick = { scopeMenuOpen = false; onSelectFolderFilter(null) }
                        )
                        allFolders.forEach { fl ->
                            DropdownMenuItem(
                                text = { Text("📁 " + fl.name) },
                                onClick = { scopeMenuOpen = false; onSelectFolderFilter(fl.id) }
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (filterScope.name.contains("TRASH", true) && isTrashNonEmpty) {
                    TextButton(onClick = onRequestEmptyTrash, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                        Text("Boşalt", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clickable {
                        val all = NormalViewType.entries
                        onViewTypeChange(all[(viewType.ordinal + 1) % all.size])
                    }
                ) {
                    Text(viewLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
                if (availableTags.isNotEmpty() || selectedTag != null) {
                    IconButton(onClick = { showTagBar = !showTagBar }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Outlined.Tag,
                            contentDescription = "Etiketler",
                            tint = if (showTagBar || selectedTag != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onOpenNewFolderDialog, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.CreateNewFolder, contentDescription = "Yeni Klasör", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }

        AnimatedVisibility(visible = (showTagBar || selectedTag != null) && availableTags.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selectedTag != null) {
                    FilterChip(selected = true, onClick = { onSelectTagFilter(null) }, label = { Text("#$selectedTag ×") })
                }
                availableTags.filter { it != selectedTag }.forEach { tag ->
                    FilterChip(selected = false, onClick = { onSelectTagFilter(tag) }, label = { Text("#$tag") })
                }
            }
        }
    }
}

@Composable
private fun ViewModeSegmentButton(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.surface
    } else {
        Color.Transparent
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = contentColor
        )
    }
}

@Composable
private fun ScopeFilterChip(
    selected: Boolean,
    label: String,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        leadingIcon = leadingIcon,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            selectedLabelColor = MaterialTheme.colorScheme.primary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun NoteListContent(
    notes: List<NoteEntity>,
    folderMap: Map<Long, FolderEntity>,
    linkCountsByNoteId: Map<Long, Int>,
    onOpenNote: (Long) -> Unit,
    onSelectTagFilter: (String?) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onToggleArchive: (NoteEntity) -> Unit,
    onRequestMoveFolder: (NoteEntity) -> Unit,
    onMoveToTrash: (NoteEntity) -> Unit,
    onRestoreFromTrash: (NoteEntity) -> Unit,
    onRequestPermanentDelete: (NoteEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(notes, key = { it.id }) { note ->
            EditorialNoteCard(
                note = note,
                folder = note.folderId?.let { folderMap[it] },
                linkCount = linkCountsByNoteId[note.id] ?: 0,
                compactGridMode = false,
                onOpenNote = { onOpenNote(note.id) },
                onTagClick = { tag -> onSelectTagFilter(tag) },
                onTogglePin = { onTogglePin(note) },
                onToggleArchive = { onToggleArchive(note) },
                onRequestMoveFolder = { onRequestMoveFolder(note) },
                onMoveToTrash = { onMoveToTrash(note) },
                onRestoreFromTrash = { onRestoreFromTrash(note) },
                onRequestPermanentDelete = { onRequestPermanentDelete(note) }
            )
        }
    }
}

@Composable
private fun NoteGridContent(
    notes: List<NoteEntity>,
    folderMap: Map<Long, FolderEntity>,
    linkCountsByNoteId: Map<Long, Int>,
    onOpenNote: (Long) -> Unit,
    onSelectTagFilter: (String?) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onToggleArchive: (NoteEntity) -> Unit,
    onRequestMoveFolder: (NoteEntity) -> Unit,
    onMoveToTrash: (NoteEntity) -> Unit,
    onRestoreFromTrash: (NoteEntity) -> Unit,
    onRequestPermanentDelete: (NoteEntity) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 92.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(notes, key = { it.id }) { note ->
            EditorialNoteCard(
                note = note,
                folder = note.folderId?.let { folderMap[it] },
                linkCount = linkCountsByNoteId[note.id] ?: 0,
                compactGridMode = true,
                onOpenNote = { onOpenNote(note.id) },
                onTagClick = { tag -> onSelectTagFilter(tag) },
                onTogglePin = { onTogglePin(note) },
                onToggleArchive = { onToggleArchive(note) },
                onRequestMoveFolder = { onRequestMoveFolder(note) },
                onMoveToTrash = { onMoveToTrash(note) },
                onRestoreFromTrash = { onRestoreFromTrash(note) },
                onRequestPermanentDelete = { onRequestPermanentDelete(note) }
            )
        }
    }
}

@Composable
private fun FolderTreeContent(
    notes: List<NoteEntity>,
    allFolders: List<FolderEntity>,
    linkCountsByNoteId: Map<Long, Int>,
    filterScope: NoteFilterScope,
    onOpenNote: (Long) -> Unit,
    onCreateNoteInFolder: (Long?) -> Unit,
    onCreateTemplateNoteInFolder: (Long?) -> Unit,
    onOpenNewFolderDialog: () -> Unit,
    onEditFolder: (FolderEntity) -> Unit,
    onRequestDeleteFolder: (FolderEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onToggleArchive: (NoteEntity) -> Unit,
    onRequestMoveFolder: (NoteEntity) -> Unit,
    onMoveToTrash: (NoteEntity) -> Unit,
    onRestoreFromTrash: (NoteEntity) -> Unit,
    onRequestPermanentDelete: (NoteEntity) -> Unit
) {
    val expandedState = remember { mutableStateMapOf<Long, Boolean>() }
    val inboxNotes = remember(notes) { notes.filter { it.folderId == null } }
    val notesByFolder = remember(notes) { notes.filter { it.folderId != null }.groupBy { it.folderId!! } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Merkez Gelen Kutusu Sektörü (Klasörsüz Notlar)
        item(key = "inbox_sector") {
            val isInboxExpanded = expandedState[-1L] ?: true
            FolderTreeSectionCard(
                title = "Gelen Kutusu",
                subtitle = "Merkez Küme (Klasörsüz)",
                accentColor = MaterialTheme.colorScheme.primary,
                noteCount = inboxNotes.size,
                isInbox = true,
                isExpanded = isInboxExpanded,
                canCreateInside = filterScope == NoteFilterScope.ACTIVE || filterScope == NoteFilterScope.PINNED,
                onToggleExpand = { expandedState[-1L] = !isInboxExpanded },
                onAddNote = { onCreateNoteInFolder(null) },
                onAddFromTemplate = { onCreateTemplateNoteInFolder(null) },
                onRenameFolder = null,
                onDeleteFolder = null
            ) {
                if (inboxNotes.isEmpty()) {
                    Text(
                        text = "Merkez kümede bu filtreye uygun not yok.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                } else {
                    inboxNotes.forEachIndexed { idx, note ->
                        if (idx > 0) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                        TreeNoteRowItem(
                            note = note,
                            linkCount = linkCountsByNoteId[note.id] ?: 0,
                            onOpenNote = { onOpenNote(note.id) },
                            onTogglePin = { onTogglePin(note) },
                            onToggleArchive = { onToggleArchive(note) },
                            onRequestMoveFolder = { onRequestMoveFolder(note) },
                            onMoveToTrash = { onMoveToTrash(note) },
                            onRestoreFromTrash = { onRestoreFromTrash(note) },
                            onRequestPermanentDelete = { onRequestPermanentDelete(note) }
                        )
                    }
                }
            }
        }

        // 3D Takımyıldız / Sektör Klasörleri
        items(allFolders, key = { "folder_${it.id}" }) { folder ->
            val sectorNotes = notesByFolder[folder.id].orEmpty()
            val isExpanded = expandedState[folder.id] ?: true
            FolderTreeSectionCard(
                title = folder.name,
                subtitle = "Sektör #${folder.sectorIndex + 1} • Altın Spiral",
                accentColor = parseEditorialColor(folder.colorHex),
                noteCount = sectorNotes.size,
                isInbox = false,
                isExpanded = isExpanded,
                canCreateInside = filterScope == NoteFilterScope.ACTIVE || filterScope == NoteFilterScope.PINNED,
                onToggleExpand = { expandedState[folder.id] = !isExpanded },
                onAddNote = { onCreateNoteInFolder(folder.id) },
                onAddFromTemplate = { onCreateTemplateNoteInFolder(folder.id) },
                onRenameFolder = { onEditFolder(folder) },
                onDeleteFolder = { onRequestDeleteFolder(folder) }
            ) {
                if (sectorNotes.isEmpty()) {
                    Text(
                        text = "Bu klasör sektöründe henüz not bulunmuyor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                } else {
                    sectorNotes.forEachIndexed { idx, note ->
                        if (idx > 0) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                        TreeNoteRowItem(
                            note = note,
                            linkCount = linkCountsByNoteId[note.id] ?: 0,
                            onOpenNote = { onOpenNote(note.id) },
                            onTogglePin = { onTogglePin(note) },
                            onToggleArchive = { onToggleArchive(note) },
                            onRequestMoveFolder = { onRequestMoveFolder(note) },
                            onMoveToTrash = { onMoveToTrash(note) },
                            onRestoreFromTrash = { onRestoreFromTrash(note) },
                            onRequestPermanentDelete = { onRequestPermanentDelete(note) }
                        )
                    }
                }
            }
        }

        item(key = "add_folder_footer") {
            OutlinedButton(
                onClick = onOpenNewFolderDialog,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CreateNewFolder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Yeni Klasör / 3D Sektörü Ekle")
            }
        }
    }
}

@Composable
private fun FolderTreeSectionCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    noteCount: Int,
    isInbox: Boolean,
    isExpanded: Boolean,
    canCreateInside: Boolean,
    onToggleExpand: () -> Unit,
    onAddNote: () -> Unit,
    onAddFromTemplate: () -> Unit,
    onRenameFolder: (() -> Unit)?,
    onDeleteFolder: (() -> Unit)?,
    content: @Composable () -> Unit
) {
    var folderMenuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when {
                        isInbox -> Icons.Outlined.Inbox
                        isExpanded -> Icons.Outlined.FolderOpen
                        else -> Icons.Outlined.Folder
                    },
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = noteCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (canCreateInside) {
                    IconButton(
                        onClick = onAddNote,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Bu Klasöre Not Ekle",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { folderMenuExpanded = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Klasör Seçenekleri",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = folderMenuExpanded,
                        onDismissRequest = { folderMenuExpanded = false }
                    ) {
                        if (canCreateInside) {
                            DropdownMenuItem(
                                text = { Text("Yeni Boş Not") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Description, contentDescription = null)
                                },
                                onClick = {
                                    folderMenuExpanded = false
                                    onAddNote()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Şablondan Yeni Not") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.AutoAwesomeMosaic, contentDescription = null)
                                },
                                onClick = {
                                    folderMenuExpanded = false
                                    onAddFromTemplate()
                                }
                            )
                        }
                        if (onRenameFolder != null) {
                            DropdownMenuItem(
                                text = { Text("Klasör Adını Değiştir") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Folder, contentDescription = null)
                                },
                                onClick = {
                                    folderMenuExpanded = false
                                    onRenameFolder()
                                }
                            )
                        }
                        if (onDeleteFolder != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Klasörü Kaldır",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    folderMenuExpanded = false
                                    onDeleteFolder()
                                }
                            )
                        }
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (isExpanded) "Daralt" else "Genişlet",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    content()
                }
            }
        }
    }
}

@Composable
private fun TreeNoteRowItem(
    note: NoteEntity,
    linkCount: Int,
    onOpenNote: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onRequestMoveFolder: () -> Unit,
    onMoveToTrash: () -> Unit,
    onRestoreFromTrash: () -> Unit,
    onRequestPermanentDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val celestialBadge = classifyCelestialLabel(note = note, linkCount = linkCount)
    val preview = remember(note.content) { buildCleanExcerpt(note.content, 90) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenNote)
            .padding(start = 16.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (note.isPinned) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "Sabitli",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = note.title.ifBlank { "Adsız Not" },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "• $celestialBadge",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (preview.isNotBlank()) {
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = "Not İşlemleri",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            NoteQuickActionsMenu(
                expanded = menuExpanded,
                note = note,
                onDismiss = { menuExpanded = false },
                onTogglePin = onTogglePin,
                onToggleArchive = onToggleArchive,
                onRequestMoveFolder = onRequestMoveFolder,
                onMoveToTrash = onMoveToTrash,
                onRestoreFromTrash = onRestoreFromTrash,
                onRequestPermanentDelete = onRequestPermanentDelete
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun EditorialNoteCard(
    note: NoteEntity,
    folder: FolderEntity?,
    linkCount: Int,
    compactGridMode: Boolean,
    onOpenNote: () -> Unit,
    onTagClick: (String) -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onRequestMoveFolder: () -> Unit,
    onMoveToTrash: () -> Unit,
    onRestoreFromTrash: () -> Unit,
    onRequestPermanentDelete: () -> Unit
) {
    var actionsExpanded by remember { mutableStateOf(false) }

    val tags = remember(note.tagsCsv) {
        note.tagsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
    val excerpt = remember(note.content, compactGridMode) {
        buildCleanExcerpt(note.content, if (compactGridMode) 115 else 185)
    }
    val hasAttachments = remember(note.attachmentsJson) {
        note.attachmentsJson.isNotBlank() && note.attachmentsJson != "[]"
    }
    val celestialBadge = remember(note.isPinned, note.content.length, linkCount) {
        classifyCelestialLabel(note = note, linkCount = linkCount)
    }
    val checklistSummary: Pair<Int, Int>? = remember(note.content) {
        var total = 0
        var checked = 0
        note.content.lineSequence().forEach { line ->
            val trimmed = line.trimStart()
            when {
                trimmed.startsWith("- [x]", ignoreCase = true) || trimmed.startsWith("* [x]", ignoreCase = true) -> {
                    total++
                    checked++
                }
                trimmed.startsWith("- [ ]") || trimmed.startsWith("* [ ]") -> {
                    total++
                }
            }
        }
        if (total > 0) checked to total else null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onOpenNote,
                onLongClick = { actionsExpanded = true }
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (note.isPinned) 1.1.dp else 0.75.dp,
            color = if (note.isPinned) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Üst Satır: Başlık + Sabit İkonu + Hızlı Eylem Menüsü
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (note.isPinned) {
                            Icon(
                                imageVector = Icons.Outlined.PushPin,
                                contentDescription = "Sabitlenmiş Not",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = note.title.ifBlank { "Adsız Not" },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (compactGridMode) 15.sp else 17.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (compactGridMode) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { actionsExpanded = true },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Hızlı Eylemler",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    NoteQuickActionsMenu(
                        expanded = actionsExpanded,
                        note = note,
                        onDismiss = { actionsExpanded = false },
                        onTogglePin = onTogglePin,
                        onToggleArchive = onToggleArchive,
                        onRequestMoveFolder = onRequestMoveFolder,
                        onMoveToTrash = onMoveToTrash,
                        onRestoreFromTrash = onRestoreFromTrash,
                        onRequestPermanentDelete = onRequestPermanentDelete
                    )
                }
            }

            // Gövde Özeti
            if (excerpt.isNotBlank()) {
                Text(
                    text = excerpt,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 19.sp,
                        fontSize = if (compactGridMode) 13.sp else 14.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (compactGridMode) 4 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Etiketler
            if (tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val displayTags = if (compactGridMode) tags.take(2) else tags.take(4)
                    displayTags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.clickable { onTagClick(tag) }
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (tags.size > displayTags.size) {
                        Text(
                            text = "+${tags.size - displayTags.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            // Alt Meta Satırı: Klasör, Gezegen/Yıldız/Uydu sınıfı, Bağlantı sayısı, Kontrol listesi, Tarih
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    val folderColor = folder?.let { parseEditorialColor(it.colorHex) }
                        ?: MaterialTheme.colorScheme.outline
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(folderColor)
                    )
                    Text(
                        text = folder?.name ?: "Gelen Kutusu",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!compactGridMode) {
                        Text(
                            text = "• $celestialBadge",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                        )
                    }

                    if (linkCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = "Bağlantı Sayısı",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = linkCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (checklistSummary != null) {
                        Text(
                            text = "✓${checklistSummary.first}/${checklistSummary.second}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (hasAttachments) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = "Ek Dosya",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                Text(
                    text = formatEditorialDate(note.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun NoteQuickActionsMenu(
    expanded: Boolean,
    note: NoteEntity,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onRequestMoveFolder: () -> Unit,
    onMoveToTrash: () -> Unit,
    onRestoreFromTrash: () -> Unit,
    onRequestPermanentDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        if (!note.isTrashed) {
            DropdownMenuItem(
                text = { Text(if (note.isPinned) "Sabitlemeyi Kaldır" else "Sabitle (Gezegen Yap)") },
                leadingIcon = {
                    Icon(Icons.Outlined.PushPin, contentDescription = null)
                },
                onClick = {
                    onDismiss()
                    onTogglePin()
                }
            )
            DropdownMenuItem(
                text = { Text(if (note.isArchived) "Arşivden Çıkar" else "Arşivle (Uzaydan Gizle)") },
                leadingIcon = {
                    Icon(
                        imageVector = if (note.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                        contentDescription = null
                    )
                },
                onClick = {
                    onDismiss()
                    onToggleArchive()
                }
            )
            DropdownMenuItem(
                text = { Text("Klasöre Taşı") },
                leadingIcon = {
                    Icon(Icons.Outlined.Folder, contentDescription = null)
                },
                onClick = {
                    onDismiss()
                    onRequestMoveFolder()
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Çöp Kutusuna Taşı",
                        color = MaterialTheme.colorScheme.error
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                onClick = {
                    onDismiss()
                    onMoveToTrash()
                }
            )
        } else {
            DropdownMenuItem(
                text = { Text("Çöpten Geri Yükle") },
                leadingIcon = {
                    Icon(Icons.Outlined.RestoreFromTrash, contentDescription = null)
                },
                onClick = {
                    onDismiss()
                    onRestoreFromTrash()
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Kalıcı Olarak Sil",
                        color = MaterialTheme.colorScheme.error
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.DeleteForever,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                onClick = {
                    onDismiss()
                    onRequestPermanentDelete()
                }
            )
        }
    }
}

@Composable
private fun EmptyNotesState(
    filterScope: NoteFilterScope,
    searchQuery: String,
    selectedFolderName: String?,
    selectedTag: String?,
    onCreateBlankNote: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    val titleText = when {
        searchQuery.isNotBlank() -> "\"$searchQuery\" için eşleşen not bulunamadı"
        filterScope == NoteFilterScope.PINNED -> "Sabitlenmiş not bulunmuyor"
        filterScope == NoteFilterScope.ARCHIVED -> "Arşiv sakin ve boş"
        filterScope == NoteFilterScope.TRASH -> "Çöp kutusu boş"
        selectedTag != null -> "#$selectedTag etiketinde not yok"
        selectedFolderName != null -> "$selectedFolderName klasöründe henüz not yok"
        else -> "İlk düşüncenizi kağıda dökün"
    }

    val subtitleText = when (filterScope) {
        NoteFilterScope.ACTIVE -> "Yeni bir not oluşturduğunuzda seçili klasör sektöründe Altın Spiral düzeniyle 3D uzayda da yerini alır."
        NoteFilterScope.PINNED -> "Sabitlediğiniz veya 4+ bağlantıya ulaşan notlar 3D uzayda ince halkalı Gezegen olarak çizilir."
        NoteFilterScope.ARCHIVED -> "Arşivlenen notlar yerel veritabanında korunur ancak 3D Not Uzayı'ndan gizlenir."
        NoteFilterScope.TRASH -> "Silinen notları buradan geri yükleyebilir veya kalıcı olarak kaldırabilirsiniz."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (filterScope == NoteFilterScope.ACTIVE && searchQuery.isBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onCreateBlankNote,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Boş Not")
                    }
                    OutlinedButton(
                        onClick = onOpenTemplates,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesomeMosaic,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Şablondan Aç")
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderEditorDialog(
    initialName: String,
    initialColorHex: String,
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedHex by remember { mutableStateOf(initialColorHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontFamily = FontFamily.Serif
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Her klasör 3D Not Uzayı'nda kendine ait sabit bir takımyıldız sektörüne senkronize edilir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Klasör Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialFolderPalette.forEach { hex ->
                        val isChosen = selectedHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(if (isChosen) 30.dp else 24.dp)
                                .clip(CircleShape)
                                .background(parseEditorialColor(hex))
                                .clickable { selectedHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChosen) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.trim().isNotEmpty(),
                onClick = { onConfirm(name.trim(), selectedHex) }
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
private fun TemplateQuickLaunchDialog(
    templates: List<TemplateEntity>,
    targetFolderName: String?,
    onDismiss: () -> Unit,
    onSelectBlank: () -> Unit,
    onSelectTemplate: (TemplateEntity) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Şablondan Yeni Not",
                    fontFamily = FontFamily.Serif
                )
                if (targetFolderName != null) {
                    Text(
                        text = "Hedef Klasör: $targetFolderName",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onSelectBlank)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Boş Editoryal Sayfa",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Sıfırdan serbest Markdown notu",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                templates.forEach { template ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTemplate(template) }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = template.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = buildCleanExcerpt(template.contentMarkdown, 80),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    )
}

private fun classifyCelestialLabel(note: NoteEntity, linkCount: Int): String {
    return when {
        note.isPinned || linkCount >= 4 -> "Gezegen"
        note.content.length < 120 && linkCount <= 1 -> "Uydu"
        else -> "Yıldız"
    }
}

private fun buildCleanExcerpt(markdown: String, maxChars: Int): String {
    if (markdown.isBlank()) return ""
    val cleaned = markdown
        .lineSequence()
        .map { line ->
            line.trim()
                .removePrefix("### ")
                .removePrefix("## ")
                .removePrefix("# ")
                .removePrefix("> ")
                .replace(Regex("^- \\[[ xX]]\\s*"), "☐ ")
                .replace(Regex("\\[\\[([^\\]]+)]]"), "$1")
                .replace("```", "")
                .replace("**", "")
                .replace("__", "")
        }
        .filter { it.isNotBlank() }
        .joinToString(" ")
    return if (cleaned.length <= maxChars) cleaned else cleaned.take(maxChars).trimEnd() + "…"
}

private fun formatEditorialDate(epochMillis: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - epochMillis
    val oneDay = 24L * 60L * 60L * 1000L
    val locale = Locale("tr", "TR")
    return when {
        diff < oneDay -> SimpleDateFormat("HH:mm", locale).format(Date(epochMillis))
        diff < 365L * oneDay -> SimpleDateFormat("d MMM", locale).format(Date(epochMillis))
        else -> SimpleDateFormat("d MMM yyyy", locale).format(Date(epochMillis))
    }
}

private fun parseEditorialColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        Color(0xFF5A6B5C)
    }
}
