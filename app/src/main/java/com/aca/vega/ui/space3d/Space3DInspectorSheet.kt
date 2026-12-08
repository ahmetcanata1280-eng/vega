package com.aca.vega.ui.space3d

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aca.vega.data.local.NoteEntity
import com.aca.vega.domain.model.CelestialBodyType
import com.aca.vega.domain.model.PendingAiProposal
import com.aca.vega.domain.model.SpaceNodeRenderModel
import java.util.Locale

enum class Space3DInteractionMode {
    NONE,
    LINK_SELECT,
    MERGE_SELECT
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Space3DInspectorSheet(
    selectedNode: SpaceNodeRenderModel?,
    allActiveNotes: List<NoteEntity>,
    connectedNotes: List<NoteEntity>,
    isDragModeActive: Boolean,
    interactionMode: Space3DInteractionMode,
    activeGhostProposal: PendingAiProposal.Space3DLayoutProposal?,
    onToggleDragMode: (Boolean) -> Unit,
    onChangeInteractionMode: (Space3DInteractionMode) -> Unit,
    onOpenNote: (Long) -> Unit,
    onFocusCameraOnNode: (Long) -> Unit,
    onCreateSatelliteNote: (parentNoteId: Long, title: String) -> Unit,
    onToggleLinkWithNote: (sourceNoteId: Long, targetNoteId: Long, currentlyLinked: Boolean) -> Unit,
    onRequestMergeNotes: (primaryNoteId: Long, secondaryNoteId: Long) -> Unit,
    onTogglePinNote: (Long) -> Unit,
    onApproveGhostLayout: (PendingAiProposal.Space3DLayoutProposal) -> Unit,
    onCancelGhostLayout: () -> Unit,
    onOpenSpaceAiChat: () -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateSatelliteDialog by rememberSaveable { mutableStateOf(false) }
    var showNotePickerModal by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = activeGhostProposal != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            activeGhostProposal?.let { proposal ->
                GhostPreviewApprovalBanner(
                    proposal = proposal,
                    onApprove = { onApproveGhostLayout(proposal) },
                    onCancel = onCancelGhostLayout
                )
            }
        }

        AnimatedVisibility(
            visible = interactionMode != Space3DInteractionMode.NONE && selectedNode != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            if (selectedNode != null) {
                InteractionModeBanner(
                    sourceTitle = selectedNode.title,
                    mode = interactionMode,
                    onOpenListPicker = { showNotePickerModal = true },
                    onCancelMode = { onChangeInteractionMode(Space3DInteractionMode.NONE) }
                )
            }
        }

        AnimatedVisibility(
            visible = selectedNode != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            selectedNode?.let { node ->
                SelectedNodeInspectorCard(
                    node = node,
                    connectedNotes = connectedNotes,
                    isDragModeActive = isDragModeActive,
                    interactionMode = interactionMode,
                    onToggleDragMode = onToggleDragMode,
                    onOpenNote = { onOpenNote(node.noteId) },
                    onFocusCamera = { onFocusCameraOnNode(node.noteId) },
                    onTogglePin = { onTogglePinNote(node.noteId) },
                    onOpenSatelliteDialog = { showCreateSatelliteDialog = true },
                    onStartLinkMode = {
                        onChangeInteractionMode(Space3DInteractionMode.LINK_SELECT)
                        showNotePickerModal = true
                    },
                    onStartMergeMode = {
                        onChangeInteractionMode(Space3DInteractionMode.MERGE_SELECT)
                        showNotePickerModal = true
                    },
                    onUnlinkNote = { targetId ->
                        onToggleLinkWithNote(node.noteId, targetId, true)
                    },
                    onSelectConnectedNote = { targetId ->
                        onFocusCameraOnNode(targetId)
                    },
                    onOpenSpaceAiChat = onOpenSpaceAiChat,
                    onClose = {
                        onToggleDragMode(false)
                        onChangeInteractionMode(Space3DInteractionMode.NONE)
                        onClearSelection()
                    }
                )
            }
        }
    }

    if (showCreateSatelliteDialog && selectedNode != null) {
        CreateSatelliteNoteDialog(
            parentTitle = selectedNode.title,
            onDismiss = { showCreateSatelliteDialog = false },
            onConfirm = { newTitle ->
                showCreateSatelliteDialog = false
                onCreateSatelliteNote(selectedNode.noteId, newTitle)
            }
        )
    }

    if (showNotePickerModal && selectedNode != null && interactionMode != Space3DInteractionMode.NONE) {
        val connectedIds = remember(connectedNotes) { connectedNotes.map { it.id }.toSet() }
        TargetNotePickerDialog(
            sourceNode = selectedNode,
            mode = interactionMode,
            candidateNotes = allActiveNotes.filter { it.id != selectedNode.noteId && !it.isTrashed && !it.isArchived },
            connectedNoteIds = connectedIds,
            onDismiss = {
                showNotePickerModal = false
            },
            onSelectTarget = { targetNote ->
                when (interactionMode) {
                    Space3DInteractionMode.LINK_SELECT -> {
                        val isLinked = connectedIds.contains(targetNote.id)
                        onToggleLinkWithNote(selectedNode.noteId, targetNote.id, isLinked)
                    }
                    Space3DInteractionMode.MERGE_SELECT -> {
                        showNotePickerModal = false
                        onChangeInteractionMode(Space3DInteractionMode.NONE)
                        onRequestMergeNotes(selectedNode.noteId, targetNote.id)
                    }
                    Space3DInteractionMode.NONE -> Unit
                }
            }
        )
    }
}

@Composable
private fun GhostPreviewApprovalBanner(
    proposal: PendingAiProposal.Space3DLayoutProposal,
    onApprove: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "AI 3D Yerleşim Hayalet Önizlemesi (${proposal.ghostNodes.size} Not)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            if (proposal.summaryReason.isNotBlank()) {
                Text(
                    text = proposal.summaryReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "Kesikli halkalar önerilen yeni koordinatları gösterir. Onaylandığında mevcut durum sürüm geçmişine yedeklenir ve koordinatlar kilitlenir.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("İptal Et")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Onayla ve Uygula")
                }
            }
        }
    }
}

@Composable
private fun InteractionModeBanner(
    sourceTitle: String,
    mode: Space3DInteractionMode,
    onOpenListPicker: () -> Unit,
    onCancelMode: () -> Unit
) {
    val titleText = when (mode) {
        Space3DInteractionMode.LINK_SELECT -> "Bağlantı Modu Aktif: \"$sourceTitle\""
        Space3DInteractionMode.MERGE_SELECT -> "Birleştirme (Merge) Modu: \"$sourceTitle\""
        Space3DInteractionMode.NONE -> ""
    }
    val subtitleText = when (mode) {
        Space3DInteractionMode.LINK_SELECT ->
            "Uzayda başka bir yıldıza/gezegene dokunarak ışık köprüsü kurun veya listeden seçin."
        Space3DInteractionMode.MERGE_SELECT ->
            "Uzayda birleştirilecek ikinci notu seçin. Uygulamadan önce Diff önizlemesi ve sürüm yedeği alınır."
        Space3DInteractionMode.NONE -> ""
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                )
            }
            OutlinedButton(onClick = onOpenListPicker) {
                Text("Listeden Seç")
            }
            IconButton(onClick = onCancelMode) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Modu Kapat",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedNodeInspectorCard(
    node: SpaceNodeRenderModel,
    connectedNotes: List<NoteEntity>,
    isDragModeActive: Boolean,
    interactionMode: Space3DInteractionMode,
    onToggleDragMode: (Boolean) -> Unit,
    onOpenNote: () -> Unit,
    onFocusCamera: () -> Unit,
    onTogglePin: () -> Unit,
    onOpenSatelliteDialog: () -> Unit,
    onStartLinkMode: () -> Unit,
    onStartMergeMode: () -> Unit,
    onUnlinkNote: (Long) -> Unit,
    onSelectConnectedNote: (Long) -> Unit,
    onOpenSpaceAiChat: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    CelestialBadge(bodyType = node.bodyType)
                    FolderSectorBadge(folderName = node.folderName)
                    CoordinateLockBadge(isLocked = node.isPositionLocked)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Sabitle",
                            tint = if (node.isPinned) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onFocusCamera,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "Kamerayı Odakla",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Paneli Kapat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = node.title.ifBlank { "Adsız Not" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (node.snippet.isNotBlank()) {
                    Text(
                        text = node.snippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val coordText = String.format(
                    Locale.US,
                    "XYZ: (%.0f, %.0f, %.0f)",
                    node.position.x,
                    node.position.y,
                    node.position.z
                )
                Text(
                    text = coordText,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "${node.totalLinkCount} ışık köprüsü",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (node.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    node.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onOpenNote,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Notu Aç", style = MaterialTheme.typography.labelMedium)
                }

                AssistChip(
                    onClick = onOpenSatelliteDialog,
                    label = { Text("Bağlı Not Ekle (Uydu)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )

                FilterChip(
                    selected = isDragModeActive,
                    onClick = { onToggleDragMode(!isDragModeActive) },
                    label = {
                        Text(if (isDragModeActive) "Taşıma Aktif (Sürükle)" else "Taşı (Sürükle)")
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.OpenWith,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )

                FilterChip(
                    selected = interactionMode == Space3DInteractionMode.LINK_SELECT,
                    onClick = {
                        if (interactionMode == Space3DInteractionMode.LINK_SELECT) {
                            onStartLinkMode()
                        } else {
                            onStartLinkMode()
                        }
                    },
                    label = { Text("Bağla / Kopar") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )

                FilterChip(
                    selected = interactionMode == Space3DInteractionMode.MERGE_SELECT,
                    onClick = onStartMergeMode,
                    label = { Text("İki Notu Birleştir") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CallMerge,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )

                AssistChip(
                    onClick = onOpenSpaceAiChat,
                    label = { Text("3D AI Sohbet") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            if (connectedNotes.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Bağlı Notlar (Işık Köprüleri)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        connectedNotes.forEach { linkedNote ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clickable { onSelectConnectedNote(linkedNote.id) }
                                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = linkedNote.title.ifBlank { "Adsız Not" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { onUnlinkNote(linkedNote.id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LinkOff,
                                            contentDescription = "Bağlantıyı Kopar",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CelestialBadge(bodyType: CelestialBodyType) {
    val (label, containerColor, contentColor) = when (bodyType) {
        CelestialBodyType.PLANET -> Triple(
            "Gezegen (Halkalı)",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        CelestialBodyType.STAR -> Triple(
            "Yıldız",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        CelestialBodyType.SATELLITE -> Triple(
            "Uydu",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(contentColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

@Composable
private fun FolderSectorBadge(folderName: String?) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Folder,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = folderName ?: "Gelen Kutusu (Merkez)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CoordinateLockBadge(isLocked: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isLocked) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = null,
                modifier = Modifier.size(11.dp),
                tint = if (isLocked) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = if (isLocked) "Konum Kilitli" else "Spiral",
                style = MaterialTheme.typography.labelSmall,
                color = if (isLocked) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun CreateSatelliteNoteDialog(
    parentTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Uydu Yörüngesinde Bağlı Not",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "\"$parentTitle\" notuna [[WikiLink]] köprüsüyle bağlı ve doğrudan onun 3D uydu yörüngesinde doğacak yeni notun başlığını girin:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Yeni Uydu Not Başlığı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    if (clean.isNotEmpty()) {
                        onConfirm(clean)
                    }
                },
                enabled = title.isNotBlank()
            ) {
                Text("Yörüngede Oluştur")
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
private fun TargetNotePickerDialog(
    sourceNode: SpaceNodeRenderModel,
    mode: Space3DInteractionMode,
    candidateNotes: List<NoteEntity>,
    connectedNoteIds: Set<Long>,
    onDismiss: () -> Unit,
    onSelectTarget: (NoteEntity) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredCandidates = remember(candidateNotes, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) {
            candidateNotes
        } else {
            candidateNotes.filter {
                it.title.lowercase(Locale.getDefault()).contains(q) ||
                    it.content.lowercase(Locale.getDefault()).contains(q) ||
                    it.tagsCsv.lowercase(Locale.getDefault()).contains(q)
            }
        }
    }

    val dialogTitle = when (mode) {
        Space3DInteractionMode.LINK_SELECT -> "Işık Köprüsü Bağla / Kopar"
        Space3DInteractionMode.MERGE_SELECT -> "Birleştirilecek İkinci Notu Seç"
        Space3DInteractionMode.NONE -> ""
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = dialogTitle,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Kaynak: ${sourceNode.title}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Not başlığı veya etiket ara...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (filteredCandidates.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Eşleşen başka aktif not bulunamadı.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredCandidates, key = { it.id }) { target ->
                            val isAlreadyLinked = connectedNoteIds.contains(target.id)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isAlreadyLinked && mode == Space3DInteractionMode.LINK_SELECT) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectTarget(target) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = target.title.ifBlank { "Adsız Not" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (target.content.isNotBlank()) {
                                            Text(
                                                text = target.content.replace("\n", " ").take(80),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    if (mode == Space3DInteractionMode.LINK_SELECT) {
                                        AssistChip(
                                            onClick = { onSelectTarget(target) },
                                            label = {
                                                Text(if (isAlreadyLinked) "Kopar" else "Bağla")
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (isAlreadyLinked) {
                                                        Icons.Default.LinkOff
                                                    } else {
                                                        Icons.Default.Link
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            },
                                            colors = AssistChipDefaults.assistChipColors(
                                                labelColor = if (isAlreadyLinked) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                }
                                            )
                                        )
                                    } else {
                                        AssistChip(
                                            onClick = { onSelectTarget(target) },
                                            label = { Text("Önizle & Birleştir") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.CallMerge,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        )
                                    }
                                }
                            }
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
