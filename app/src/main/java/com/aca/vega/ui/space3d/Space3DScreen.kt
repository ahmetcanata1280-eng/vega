package com.aca.vega.ui.space3d

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONObject

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aca.vega.data.local.FolderEntity
import com.aca.vega.data.local.NoteEntity
import com.aca.vega.domain.model.Camera3DState
import com.aca.vega.domain.model.CelestialBodyType
import com.aca.vega.domain.model.GhostNodePreview
import com.aca.vega.domain.model.PendingAiProposal
import com.aca.vega.domain.model.ProjectedPoint2D
import com.aca.vega.domain.model.SpaceEdgeRenderModel
import com.aca.vega.domain.model.SpaceInteractionMode
import com.aca.vega.domain.model.SpaceNodeRenderModel
import com.aca.vega.domain.model.SpaceSectorLabelModel
import com.aca.vega.domain.model.Vec3
import com.aca.vega.domain.space3d.Projection3DEngine
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun Space3DScreen(
    nodes: List<SpaceNodeRenderModel>,
    edges: List<SpaceEdgeRenderModel>,
    sectorLabels: List<SpaceSectorLabelModel>,
    allActiveNotes: List<NoteEntity>,
    folders: List<FolderEntity>,
    availableTags: List<String>,
    selectedFolderId: Long?,
    selectedTag: String?,
    selectedNoteId: Long?,
    connectedNotesForSelected: List<NoteEntity>,
    cameraState: Camera3DState,
    interactionMode: SpaceInteractionMode,
    searchQuery: String,
    searchMatchingIds: Set<Long>,
    showSpaceLabels: Boolean,
    showSectorGuides: Boolean,
    activeGhostProposal: PendingAiProposal.Space3DLayoutProposal?,
    aiContextPlanetIds: Set<Long>,
    onCameraChanged: (Camera3DState) -> Unit,
    onResetCamera: () -> Unit,
    onFocusPosition: (Vec3) -> Unit,
    onSelectNote: (Long?) -> Unit,
    onOpenNoteInEditor: (Long) -> Unit,
    onSetInteractionMode: (SpaceInteractionMode) -> Unit,
    onCommitNodePosition: (Long, Vec3) -> Unit,
    onCreateConnectedSatellite: (Long, String) -> Unit,
    onToggleLinkBetweenNotes: (Long, Long) -> Unit,
    onRequestMergeNotes: (Long, Long) -> Unit,
    onSelectFolderFilter: (Long?) -> Unit,
    onSelectTagFilter: (String?) -> Unit,
    onReorganizeStandardLayout: () -> Unit,
    onOpenSpaceAiChat: () -> Unit,
    onApproveGhostProposal: (PendingAiProposal.Space3DLayoutProposal) -> Unit,
    onDismissGhostProposal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val liveDragPositions = remember { mutableStateMapOf<Long, Vec3>() }

    LaunchedEffect(nodes) {
        val currentIds = nodes.map { it.noteId }.toSet()
        liveDragPositions.keys.retainAll(currentIds)
    }

    val effectiveNodes = remember(nodes, liveDragPositions.toMap()) {
        nodes.map { node ->
            val overridePos = liveDragPositions[node.noteId]
            if (overridePos != null) {
                node.copy(position = overridePos, isPositionLocked = true)
            } else {
                node
            }
        }
    }

    val nodeById = remember(effectiveNodes) {
        effectiveNodes.associateBy { it.noteId }
    }

    val effectiveEdges = remember(edges, nodeById) {
        edges.map { edge ->
            val src = nodeById[edge.sourceNoteId]?.position ?: edge.sourcePos
            val dst = nodeById[edge.targetNoteId]?.position ?: edge.targetPos
            edge.copy(sourcePos = src, targetPos = dst)
        }
    }

    val ghostPreviews: List<GhostNodePreview> = remember(activeGhostProposal) {
        activeGhostProposal?.ghostNodes ?: emptyList()
    }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var activeDraggingNoteId by remember { mutableLongStateOf(-1L) }

    val projectedNodes = remember(effectiveNodes, cameraState, canvasSize) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) {
            emptyList()
        } else {
            Projection3DEngine.projectAndSortNodes(
                nodes = effectiveNodes,
                camera = cameraState,
                viewportWidth = canvasSize.width.toFloat(),
                viewportHeight = canvasSize.height.toFloat()
            )
        }
    }

    val projectedNodeMap = remember(projectedNodes) {
        projectedNodes.associateBy { it.noteId }
    }

    val density = LocalDensity.current
    val densityScale = density.density
    val touchSlopPx = remember(density) { with(density) { 10.dp.toPx() } }
    val hitRadiusBonusPx = remember(density) { with(density) { 18.dp.toPx() } }
    val textMeasurer = rememberTextMeasurer()

    val currentProjectedNodes by rememberUpdatedState(projectedNodes)
    val currentCameraState by rememberUpdatedState(cameraState)
    val currentSelectedNoteId by rememberUpdatedState(selectedNoteId)
    val currentInteractionMode by rememberUpdatedState(interactionMode)
    val currentNodeById by rememberUpdatedState(nodeById)
    val currentOnCameraChanged by rememberUpdatedState(onCameraChanged)

    val colorScheme = MaterialTheme.colorScheme
    val isDark = remember(colorScheme.background) {
        (colorScheme.background.red * 0.299f +
            colorScheme.background.green * 0.587f +
            colorScheme.background.blue * 0.114f) < 0.5f
    }

    val spaceBgColor = if (isDark) Color(0xFF141618) else Color(0xFFF4F0E8)
    val gridRingColor = if (isDark) Color(0xFF282C30) else Color(0xFFE0D9CC)
    val bridgeLineColor = if (isDark) Color(0xFF6F8579) else Color(0xFF7B8E82)
    val bridgeActiveColor = if (isDark) Color(0xFFB5C9BD) else Color(0xFF3E5648)
    val labelTextColor = if (isDark) Color(0xFFE6E1D8) else Color(0xFF24211D)
    val subtleTextColor = if (isDark) Color(0xFF9A958C) else Color(0xFF6E685F)
    val ghostAccentColor = if (isDark) Color(0xFFD4A359) else Color(0xFFA66E24)

    val selectedNodeModel = remember(selectedNoteId, projectedNodeMap, nodeById) {
        selectedNoteId?.let { projectedNodeMap[it] ?: nodeById[it] }
    }

    val connectedNoteIdsForSelected = remember(connectedNotesForSelected) {
        connectedNotesForSelected.map { it.id }.toSet()
    }

    val inspectorInteractionMode = remember(interactionMode) {
        when (interactionMode) {
            SpaceInteractionMode.LINK_WITH_TARGET -> Space3DInteractionMode.LINK_SELECT
            SpaceInteractionMode.MERGE_WITH_TARGET -> Space3DInteractionMode.MERGE_SELECT
            else -> Space3DInteractionMode.NONE
        }
    }

    val isDragModeActive = interactionMode == SpaceInteractionMode.DRAG_NODE

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(spaceBgColor)
    ) {
        ThreeJsSpaceView(
            nodes = effectiveNodes,
            edges = edges,
            sectorLabels = sectorLabels,
            selectedNoteId = selectedNoteId,
            searchMatchingIds = searchMatchingIds,
            aiContextPlanetIds = aiContextPlanetIds,
            showSpaceLabels = showSpaceLabels,
            showSectorGuides = showSectorGuides,
            onSelectNote = onSelectNote,
            isDragModeActive = isDragModeActive,
            onCommitNodePosition = onCommitNodePosition,
            onOpenNoteInEditor = onOpenNoteInEditor,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SpaceFilterStrip(
                folders = folders,
                selectedFolderId = selectedFolderId,
                allTags = availableTags,
                selectedTag = selectedTag,
                onSelectFolder = onSelectFolderFilter,
                onSelectTag = onSelectTagFilter,
                onResetCamera = onResetCamera
            )

            if ((interactionMode == SpaceInteractionMode.LINK_WITH_TARGET ||
                    interactionMode == SpaceInteractionMode.MERGE_WITH_TARGET) &&
                selectedNodeModel != null
            ) {
                SubModeBanner(
                    mode = interactionMode,
                    sourceTitle = selectedNodeModel.title,
                    onCancel = { onSetInteractionMode(SpaceInteractionMode.EXPLORE) }
                )
            }

            if (aiContextPlanetIds.isNotEmpty()) {
                ContextPlanetSelectionBanner(
                    selectedCount = aiContextPlanetIds.size
                )
            }

            if (isDragModeActive && selectedNodeModel != null) {
                DragModeActiveBanner(
                    noteTitle = selectedNodeModel.title,
                    onDisableDrag = { onSetInteractionMode(SpaceInteractionMode.EXPLORE) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Space3DInspectorSheet(
                selectedNode = selectedNodeModel,
                allActiveNotes = allActiveNotes,
                connectedNotes = connectedNotesForSelected,
                isDragModeActive = isDragModeActive,
                interactionMode = inspectorInteractionMode,
                activeGhostProposal = activeGhostProposal,
                onOpenNote = object : () -> Unit, (Long) -> Unit {
                    override fun invoke() {
                        selectedNoteId?.let(onOpenNoteInEditor)
                    }
                    override fun invoke(noteId: Long) {
                        onOpenNoteInEditor(noteId)
                    }
                },
                onFocusCameraOnNode = object : () -> Unit, (Long) -> Unit {
                    override fun invoke() {
                        selectedNodeModel?.position?.let(onFocusPosition)
                    }
                    override fun invoke(noteId: Long) {
                        onSelectNote(noteId)
                        nodeById[noteId]?.position?.let(onFocusPosition)
                    }
                },
                onCreateSatelliteNote = onCreateConnectedSatellite,
                onToggleDragMode = { enabled ->
                    onSetInteractionMode(
                        if (enabled) SpaceInteractionMode.DRAG_NODE else SpaceInteractionMode.EXPLORE
                    )
                },
                onChangeInteractionMode = { subMode: Space3DInteractionMode ->
                    val targetMode = when (subMode) {
                        Space3DInteractionMode.LINK_SELECT -> SpaceInteractionMode.LINK_WITH_TARGET
                        Space3DInteractionMode.MERGE_SELECT -> SpaceInteractionMode.MERGE_WITH_TARGET
                        Space3DInteractionMode.NONE -> SpaceInteractionMode.EXPLORE
                        else -> SpaceInteractionMode.EXPLORE
                    }
                    onSetInteractionMode(targetMode)
                },
                onToggleLinkWithNote = { srcId, targetId, _ ->
                    onToggleLinkBetweenNotes(srcId, targetId)
                },
                onRequestMergeNotes = object : (Long) -> Unit, (Long, Long) -> Unit {
                    override fun invoke(targetId: Long) {
                        selectedNoteId?.let { srcId ->
                            onRequestMergeNotes(srcId, targetId)
                        }
                    }
                    override fun invoke(srcId: Long, targetId: Long) {
                        onRequestMergeNotes(srcId, targetId)
                    }
                },
                onTogglePinNote = object : () -> Unit, (Long) -> Unit {
                    override fun invoke() = Unit
                    override fun invoke(noteId: Long) = Unit
                },
                onOpenSpaceAiChat = onOpenSpaceAiChat,
                onApproveGhostLayout = object : () -> Unit, (com.aca.vega.domain.model.PendingAiProposal.Space3DLayoutProposal) -> Unit {
                    override fun invoke() {
                        activeGhostProposal?.let(onApproveGhostProposal)
                    }
                    override fun invoke(proposal: com.aca.vega.domain.model.PendingAiProposal.Space3DLayoutProposal) {
                        onApproveGhostProposal(proposal)
                    }
                },
                onCancelGhostLayout = onDismissGhostProposal,
                onClearSelection = { onSelectNote(null) }
            )
        }
    }
}

@Composable
private fun SpaceFilterStrip(
    folders: List<FolderEntity>,
    selectedFolderId: Long?,
    allTags: List<String>,
    selectedTag: String?,
    onSelectFolder: (Long?) -> Unit,
    onSelectTag: (String?) -> Unit,
    onResetCamera: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedFolderId == null && selectedTag == null,
                    onClick = {
                        onSelectFolder(null)
                        onSelectTag(null)
                    },
                    label = { Text("Tüm Uzay", fontSize = 12.sp) }
                )

                FilterChip(
                    selected = selectedFolderId == -1L,
                    onClick = {
                        onSelectFolder(if (selectedFolderId == -1L) null else -1L)
                    },
                    label = { Text("Gelen Kutusu", fontSize = 12.sp) }
                )

                folders.forEach { folder ->
                    val isSelected = selectedFolderId == folder.id
                    val dotColor = parseCalmColorHex(folder.colorHex)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onSelectFolder(if (isSelected) null else folder.id)
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        },
                        label = {
                            Text(
                                text = folder.name,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                allTags.forEach { tag ->
                    val isTagSelected = selectedTag.equals(tag, ignoreCase = true)
                    FilterChip(
                        selected = isTagSelected,
                        onClick = {
                            onSelectTag(if (isTagSelected) null else tag)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Tag,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                        },
                        label = {
                            Text(text = tag, fontSize = 12.sp)
                        },
                        colors = FilterChipDefaults.filterChipColors()
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = onResetCamera,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CenterFocusStrong,
                    contentDescription = "Kamerayı Merkeze Odakla",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun SubModeBanner(
    mode: SpaceInteractionMode,
    sourceTitle: String,
    onCancel: () -> Unit
) {
    val message = when (mode) {
        SpaceInteractionMode.LINK_WITH_TARGET ->
            "\"$sourceTitle\" ile bağlamak veya bağlantıyı koparmak için uzayda hedef nota dokunun."
        SpaceInteractionMode.MERGE_WITH_TARGET ->
            "\"$sourceTitle\" notunu birleştirmek (Merge) için hedef nota dokunun (Önizleme açılır)."
        else -> ""
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.95f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "İptal",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ContextPlanetSelectionBanner(selectedCount: Int) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.94f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "AI Bağlam Seçimi: $selectedCount gezegen/not AI bağlamına dahil edildi",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

@Composable
private fun DragModeActiveBanner(
    noteTitle: String,
    onDisableDrag: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.OpenWith,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Taşıma Modu: \"$noteTitle\" notunu parmağınızla sürükleyin (konum kilitlenir).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Kapat",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onDisableDrag)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

private fun DrawScope.drawSectorRingsAndLabels(
    sectorLabels: List<SpaceSectorLabelModel>,
    camera: Camera3DState,
    viewportWidth: Float,
    viewportHeight: Float,
    ringColor: Color,
    labelColor: Color,
    textMeasurer: TextMeasurer
) {
    val ringRadii = floatArrayOf(180f, 380f, 600f)
    val segments = 48
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)

    for (radius in ringRadii) {
        var prevPoint: Offset? = null
        var prevVisible = false
        for (i in 0..segments) {
            val angle = (i.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
            val worldPt = Vec3(
                x = cos(angle) * radius,
                y = 0f,
                z = sin(angle) * radius
            )
            val proj = Projection3DEngine.project3DTo2D(
                point = worldPt,
                camera = camera,
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight
            )
            if (proj.isVisible && prevVisible && prevPoint != null) {
                drawLine(
                    color = ringColor.copy(alpha = 0.55f),
                    start = prevPoint,
                    end = Offset(proj.screenX, proj.screenY),
                    strokeWidth = 1.1f,
                    pathEffect = dashEffect
                )
            }
            prevPoint = Offset(proj.screenX, proj.screenY)
            prevVisible = proj.isVisible
        }
    }

    if (sectorLabels.isEmpty()) {
        val centerProj = Projection3DEngine.project3DTo2D(
            point = Vec3(0f, -24f, 0f),
            camera = camera,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight
        )
        if (centerProj.isVisible) {
            val inboxLabel = "MERKEZ • GELEN KUTUSU"
            val style = TextStyle(
                color = labelColor.copy(alpha = 0.72f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.SansSerif
            )
            val layout = textMeasurer.measure(inboxLabel, style)
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    x = centerProj.screenX - layout.size.width * 0.5f,
                    y = centerProj.screenY - layout.size.height * 0.5f
                )
            )
        }
    } else {
        sectorLabels.forEachIndexed { idx, sector ->
            val labelAnchor = Vec3(
                x = sector.centerPos.x,
                y = sector.centerPos.y - 34f,
                z = sector.centerPos.z
            )
            val proj = Projection3DEngine.project3DTo2D(
                point = labelAnchor,
                camera = camera,
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight
            )
            if (proj.isVisible) {
                val sectorColor = if (sector.folderId == null) {
                    labelColor
                } else {
                    parseCalmColorHex(sector.colorHex)
                }
                val style = TextStyle(
                    color = sectorColor.copy(alpha = 0.85f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = if (sector.folderId == null) FontFamily.SansSerif else FontFamily.Serif
                )
                val prefix = if (sector.folderId == null) "MERKEZ" else "SEKTÖR $idx"
                val text = "$prefix • ${sector.name.uppercase()} (${sector.noteCount})"
                val layout = textMeasurer.measure(text, style)
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        x = proj.screenX - layout.size.width * 0.5f,
                        y = proj.screenY - layout.size.height * 0.5f
                    )
                )
            }
        }
    }
}

private fun DrawScope.drawLightBridges(
    edges: List<SpaceEdgeRenderModel>,
    projectedMap: Map<Long, SpaceNodeRenderModel>,
    camera: Camera3DState,
    viewportWidth: Float,
    viewportHeight: Float,
    selectedNoteId: Long?,
    baseLineColor: Color,
    highlightedLineColor: Color
) {
    for (edge in edges) {
        val srcNode = projectedMap[edge.sourceNoteId] ?: continue
        val dstNode = projectedMap[edge.targetNoteId] ?: continue
        val srcProj = Projection3DEngine.project3DTo2D(srcNode.position, camera, viewportWidth, viewportHeight)
        val dstProj = Projection3DEngine.project3DTo2D(dstNode.position, camera, viewportWidth, viewportHeight)
        if (!srcProj.isVisible || !dstProj.isVisible) continue

        val isConnectedToSelected = selectedNoteId != null &&
            (edge.sourceNoteId == selectedNoteId || edge.targetNoteId == selectedNoteId)

        val alpha = if (isConnectedToSelected) 0.85f else 0.34f
        val stroke = if (isConnectedToSelected) 2.3f else 1.2f
        val color = if (isConnectedToSelected) {
            highlightedLineColor.copy(alpha = alpha)
        } else {
            baseLineColor.copy(alpha = alpha)
        }

        val start = Offset(srcProj.screenX, srcProj.screenY)
        val end = Offset(dstProj.screenX, dstProj.screenY)

        drawLine(
            color = color,
            start = start,
            end = end,
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        if (isConnectedToSelected) {
            val mid = Offset((start.x + end.x) * 0.5f, (start.y + end.y) * 0.5f)
            drawCircle(
                color = highlightedLineColor.copy(alpha = 0.9f),
                radius = 3.2f,
                center = mid
            )
        }
    }
}

private fun DrawScope.drawGhostPreviewLayer(
    ghostPreviews: List<GhostNodePreview>,
    camera: Camera3DState,
    viewportWidth: Float,
    viewportHeight: Float,
    ghostColor: Color,
    textMeasurer: TextMeasurer
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
    val projectedGhosts = Projection3DEngine.projectGhostPreviews(
        ghosts = ghostPreviews,
        camera = camera,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight
    )

    for ((ghost, pair) in projectedGhosts) {
        val (currentProj, proposedProj) = pair

        if (currentProj.isVisible && proposedProj.isVisible) {
            val start = Offset(currentProj.screenX, currentProj.screenY)
            val end = Offset(proposedProj.screenX, proposedProj.screenY)

            drawLine(
                color = ghostColor.copy(alpha = 0.78f),
                start = start,
                end = end,
                strokeWidth = 2.0f,
                pathEffect = dash,
                cap = StrokeCap.Round
            )

            val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble()).toFloat()
            val arrowLen = 10f
            val a1 = angle + 2.65f
            val a2 = angle - 2.65f
            drawLine(
                color = ghostColor.copy(alpha = 0.85f),
                start = end,
                end = Offset(end.x + cos(a1) * arrowLen, end.y + sin(a1) * arrowLen),
                strokeWidth = 2.0f
            )
            drawLine(
                color = ghostColor.copy(alpha = 0.85f),
                start = end,
                end = Offset(end.x + cos(a2) * arrowLen, end.y + sin(a2) * arrowLen),
                strokeWidth = 2.0f
            )
        }

        if (proposedProj.isVisible) {
            val center = Offset(proposedProj.screenX, proposedProj.screenY)
            val baseRadius = when (ghost.bodyType) {
                CelestialBodyType.PLANET -> 20f
                CelestialBodyType.STAR -> 13f
                CelestialBodyType.SATELLITE -> 8.5f
            } * proposedProj.scale.coerceIn(0.55f, 1.75f)

            drawCircle(
                color = ghostColor.copy(alpha = 0.22f),
                radius = baseRadius,
                center = center
            )
            drawCircle(
                color = ghostColor.copy(alpha = 0.88f),
                radius = baseRadius,
                center = center,
                style = Stroke(width = 2.0f, pathEffect = dash)
            )

            val labelStyle = TextStyle(
                color = ghostColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.SansSerif
            )
            val textLayout = textMeasurer.measure("Öneri: ${ghost.title}", labelStyle)
            drawText(
                textLayoutResult = textLayout,
                topLeft = Offset(
                    x = center.x - textLayout.size.width * 0.5f,
                    y = center.y + baseRadius + 4f
                )
            )
        }
    }
}

private fun DrawScope.drawCelestialNode(
    node: SpaceNodeRenderModel,
    proj: ProjectedPoint2D,
    densityScale: Float,
    showLabels: Boolean,
    isSelected: Boolean,
    isConnectedToSelected: Boolean,
    isSearchMatch: Boolean,
    isDimmed: Boolean,
    isContextSelected: Boolean,
    isBeingDragged: Boolean,
    labelColor: Color,
    subtleColor: Color,
    surfaceBgColor: Color,
    textMeasurer: TextMeasurer
) {
    val center = Offset(proj.screenX, proj.screenY)
    val radius = Projection3DEngine.computeScreenRadiusPx(
        node = node,
        densityScale = densityScale,
        screenScale = proj.scale
    )
    val baseColor = parseCalmColorHex(node.folderColorHex)
    val alphaFactor = if (isDimmed) 0.25f else 1f

    if (isSelected || isSearchMatch || isContextSelected || isBeingDragged) {
        val haloRadius = radius + if (isSelected || isBeingDragged) 9f else 6f
        val haloColor = when {
            isBeingDragged -> Color(0xFF9C7A44)
            isSearchMatch -> Color(0xFFB07D3A)
            isContextSelected -> Color(0xFF56776C)
            else -> baseColor
        }
        drawCircle(
            color = haloColor.copy(alpha = 0.22f * alphaFactor),
            radius = haloRadius,
            center = center
        )
        drawCircle(
            color = haloColor.copy(alpha = 0.85f * alphaFactor),
            radius = haloRadius,
            center = center,
            style = Stroke(width = if (isSelected) 2.0f else 1.4f)
        )
    }

    when (node.bodyType) {
        CelestialBodyType.PLANET -> {
            val ringRx = radius * 1.85f
            val ringRy = radius * 0.62f

            withTransform({
                rotate(degrees = -18f, pivot = center)
            }) {
                drawOval(
                    color = baseColor.copy(alpha = 0.55f * alphaFactor),
                    topLeft = Offset(center.x - ringRx, center.y - ringRy),
                    size = Size(ringRx * 2f, ringRy * 2f),
                    style = Stroke(width = 1.6f)
                )
            }

            drawCircle(
                color = baseColor.copy(alpha = 0.92f * alphaFactor),
                radius = radius,
                center = center
            )

            drawCircle(
                color = surfaceBgColor.copy(alpha = 0.22f * alphaFactor),
                radius = radius * 0.68f,
                center = Offset(center.x - radius * 0.16f, center.y - radius * 0.16f)
            )

            drawCircle(
                color = labelColor.copy(alpha = 0.45f * alphaFactor),
                radius = radius,
                center = center,
                style = Stroke(width = 1.3f)
            )
        }

        CelestialBodyType.STAR -> {
            drawCircle(
                color = baseColor.copy(alpha = 0.24f * alphaFactor),
                radius = radius * 1.28f,
                center = center
            )
            drawCircle(
                color = baseColor.copy(alpha = 0.90f * alphaFactor),
                radius = radius,
                center = center
            )
            drawCircle(
                color = labelColor.copy(alpha = 0.35f * alphaFactor),
                radius = radius,
                center = center,
                style = Stroke(width = 1.1f)
            )
        }

        CelestialBodyType.SATELLITE -> {
            drawCircle(
                color = baseColor.copy(alpha = 0.82f * alphaFactor),
                radius = radius,
                center = center
            )
            drawCircle(
                color = subtleColor.copy(alpha = 0.45f * alphaFactor),
                radius = radius + 2.2f,
                center = center,
                style = Stroke(width = 0.9f)
            )
        }
    }

    if (node.isPositionLocked) {
        val lockDotCenter = Offset(center.x + radius * 0.72f, center.y - radius * 0.72f)
        drawCircle(
            color = surfaceBgColor,
            radius = 4.2f,
            center = lockDotCenter
        )
        drawCircle(
            color = labelColor.copy(alpha = 0.80f * alphaFactor),
            radius = 2.7f,
            center = lockDotCenter
        )
    }

    val shouldDrawTitle = isSelected ||
        isConnectedToSelected ||
        isSearchMatch ||
        (showLabels && (node.bodyType == CelestialBodyType.PLANET || proj.scale >= 0.78f))

    if (shouldDrawTitle) {
        val maxChars = if (isSelected) 34 else 22
        val cleanTitle = if (node.title.length > maxChars) {
            node.title.take(maxChars - 1) + "…"
        } else {
            node.title
        }

        val fontSize = when {
            isSelected -> 12.sp
            node.bodyType == CelestialBodyType.PLANET -> 11.5.sp
            node.bodyType == CelestialBodyType.STAR -> 10.5.sp
            else -> 9.5.sp
        }

        val textStyle = TextStyle(
            color = labelColor.copy(alpha = (if (isSelected) 1f else 0.86f) * alphaFactor),
            fontSize = fontSize,
            fontWeight = if (isSelected || node.bodyType == CelestialBodyType.PLANET) {
                FontWeight.SemiBold
            } else {
                FontWeight.Normal
            },
            fontFamily = if (node.bodyType == CelestialBodyType.PLANET) {
                FontFamily.Serif
            } else {
                FontFamily.SansSerif
            }
        )

        val measured = textMeasurer.measure(cleanTitle, textStyle)
        val labelTopLeft = Offset(
            x = center.x - measured.size.width * 0.5f,
            y = center.y + radius + 5f
        )

        drawText(
            textLayoutResult = measured,
            topLeft = labelTopLeft
        )
    }
}

private fun parseCalmColorHex(colorHex: String): Color {
    val clean = colorHex.trim().removePrefix("#")
    return try {
        when (clean.length) {
            6 -> {
                val rgb = clean.toLong(16)
                Color(
                    red = ((rgb shr 16) and 0xFF) / 255f,
                    green = ((rgb shr 8) and 0xFF) / 255f,
                    blue = (rgb and 0xFF) / 255f,
                    alpha = 1f
                )
            }
            8 -> {
                val argb = clean.toLong(16)
                Color(
                    alpha = ((argb shr 24) and 0xFF) / 255f,
                    red = ((argb shr 16) and 0xFF) / 255f,
                    green = ((argb shr 8) and 0xFF) / 255f,
                    blue = (argb and 0xFF) / 255f
                )
            }
            else -> Color(0xFF6B7F73)
        }
    } catch (_: Exception) {
        Color(0xFF6B7F73)
    }
}


@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ThreeJsSpaceView(
    nodes: List<SpaceNodeRenderModel>,
    edges: List<SpaceEdgeRenderModel>,
    sectorLabels: List<SpaceSectorLabelModel>,
    selectedNoteId: Long?,
    searchMatchingIds: Set<Long>,
    aiContextPlanetIds: Set<Long>,
    showSpaceLabels: Boolean,
    showSectorGuides: Boolean,
    onSelectNote: (Long?) -> Unit,
    isDragModeActive: Boolean,
    onCommitNodePosition: (Long, Vec3) -> Unit,
    onOpenNoteInEditor: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnSelect by rememberUpdatedState(onSelectNote)
    val currentOnOpen by rememberUpdatedState(onOpenNoteInEditor)
    val currentOnCommit by rememberUpdatedState(onCommitNodePosition)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPageLoaded by remember { mutableStateOf(false) }

    val payloadJson = remember(
        nodes, edges, sectorLabels, selectedNoteId,
        searchMatchingIds, aiContextPlanetIds, showSpaceLabels, showSectorGuides, isDragModeActive
    ) {
        val root = JSONObject()
        val nodesArr = JSONArray()
        nodes.forEach { n ->
            nodesArr.put(JSONObject().apply {
                put("id", n.noteId)
                put("title", n.title)
                put("x", n.position.x.toDouble())
                put("y", n.position.y.toDouble())
                put("z", n.position.z.toDouble())
                put("color", n.folderColorHex)
                put("type", n.bodyType.name)
                put("isMatch", searchMatchingIds.contains(n.noteId))
                put("isAi", aiContextPlanetIds.contains(n.noteId))
                put("isLocked", n.isPositionLocked)
            })
        }
        val edgesArr = JSONArray()
        edges.forEach { e ->
            edgesArr.put(JSONObject().apply {
                put("from", e.sourceNoteId)
                put("to", e.targetNoteId)
            })
        }
        val sectorsArr = JSONArray()
        sectorLabels.forEach { s ->
            sectorsArr.put(JSONObject().apply {
                put("label", "${s.name} (${s.noteCount})")
                put("x", s.centerPos.x.toDouble())
                put("y", s.centerPos.y.toDouble())
                put("z", s.centerPos.z.toDouble())
            })
        }
        root.put("nodes", nodesArr)
        root.put("edges", edgesArr)
        root.put("sectors", sectorsArr)
        if (selectedNoteId != null) root.put("selectedId", selectedNoteId) else root.put("selectedId", JSONObject.NULL)
        root.put("showLabels", showSpaceLabels)
        root.put("showSectors", showSectorGuides)
        root.put("dragMode", isDragModeActive)
        root.toString()
    }

    LaunchedEffect(isPageLoaded, payloadJson) {
        if (isPageLoaded) {
            val quoted = JSONObject.quote(payloadJson)
            webViewRef?.evaluateJavascript(
                "window.VegaSpace && window.VegaSpace.updateData($quoted);",
                null
            )
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.parseColor("#04060C"))
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                @Suppress("DEPRECATION")
                settings.allowFileAccessFromFileURLs = true
                @Suppress("DEPRECATION")
                settings.allowUniversalAccessFromFileURLs = true
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        isPageLoaded = true
                    }
                }
                addJavascriptInterface(object {
                    @JavascriptInterface
                    fun onNodeTap(idStr: String) {
                        idStr.toLongOrNull()?.let { id ->
                            mainHandler.post { currentOnSelect(id) }
                        }
                    }
                    @JavascriptInterface
                    fun onNodeDoubleTap(idStr: String) {
                        idStr.toLongOrNull()?.let { id ->
                            mainHandler.post { currentOnOpen(id) }
                        }
                    }
                    @JavascriptInterface
                    fun onNodeMoved(idStr: String, x: Double, y: Double, z: Double) {
                        idStr.toLongOrNull()?.let { id ->
                            mainHandler.post { currentOnCommit(id, Vec3(x.toFloat(), y.toFloat(), z.toFloat())) }
                        }
                    }
                    @JavascriptInterface
                    fun onEmptyTap() {
                        mainHandler.post { currentOnSelect(null) }
                    }
                }, "VegaBridge")
                loadUrl("file:///android_asset/space3d/vega_space.html")
                webViewRef = this
            }
        }
    )
}
