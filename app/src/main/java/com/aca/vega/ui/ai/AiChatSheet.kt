package com.aca.vega.ui.ai
import kotlinx.coroutines.delay
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Check

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aca.vega.data.ai.ByokAiClient
import com.aca.vega.data.local.AiChatMessageEntity
import com.aca.vega.data.local.FolderEntity
import com.aca.vega.data.local.NoteEntity
import com.aca.vega.domain.markdown.MarkdownHelper
import com.aca.vega.domain.model.AiChatRoomType
import com.aca.vega.domain.model.AiProvider
import com.aca.vega.domain.model.DiffLine
import com.aca.vega.domain.model.DiffLineType
import com.aca.vega.domain.model.PendingAiProposal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatSheet(
    activeRoom: AiChatRoomType,
    onSelectRoom: (AiChatRoomType) -> Unit,
    messages: List<AiChatMessageEntity>,
    isSending: Boolean,
    hasValidApiKey: Boolean,
    aiProvider: AiProvider,
    aiModelName: String,
    activeEditorNote: NoteEntity?,
    allFolders: List<FolderEntity>,
    allActiveNotes: List<NoteEntity>,
    selectedGeneralFolderId: Long?,
    onSelectGeneralFolder: (Long?) -> Unit,
    selectedGeneralNoteIds: Set<Long>,
    onToggleGeneralNoteSelection: (Long) -> Unit,
    onClearGeneralNoteSelection: () -> Unit,
    pendingProposal: PendingAiProposal?,
    onSendMessage: (String) -> Unit,
    onClearRoomHistory: (AiChatRoomType) -> Unit,
    onOpenProposalPreview: (PendingAiProposal) -> Unit,
    onNavigateToSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputText by rememberSaveable(activeRoom) { mutableStateOf("") }
    var showContextPicker by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val aiClient = remember { ByokAiClient() }

    LaunchedEffect(messages.size, activeRoom) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Üst Başlık ve Sağlayıcı Bilgisi
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Vega BYOK Asistanı",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (hasValidApiKey) {
                                        "${aiProvider.displayName} • $aiModelName"
                                    } else {
                                        "Çevrimdışı • API anahtarı girilmedi (0 ağ isteği)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (messages.isNotEmpty()) {
                                IconButton(
                                    onClick = { onClearRoomHistory(activeRoom) },
                                    enabled = !isSending
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteSweep,
                                        contentDescription = "Bu Odanın Geçmişini Temizle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = onNavigateToSettings) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "AI Ayarları",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Kapat"
                                )
                            }
                        }
                    }

                    // 3 Ayrı Sohbet Odası Sekmeleri
                    val rooms = AiChatRoomType.entries
                    TabRow(
                        selectedTabIndex = rooms.indexOf(activeRoom).coerceAtLeast(0),
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        rooms.forEach { room ->
                            val selected = room == activeRoom
                            Tab(
                                selected = selected,
                                onClick = { onSelectRoom(room) },
                                text = {
                                    Text(
                                        text = when (room) {
                                            AiChatRoomType.EDITOR -> "Editör Odası"
                                            AiChatRoomType.SPACE_3D -> "3D Uzay Odası"
                                            AiChatRoomType.GENERAL_FOLDER -> "Klasör / Gezegen"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                icon = {
                                    Icon(
                                        imageVector = when (room) {
                                            AiChatRoomType.EDITOR -> Icons.Default.EditNote
                                            AiChatRoomType.SPACE_3D -> Icons.Default.Public
                                            AiChatRoomType.GENERAL_FOLDER -> Icons.Default.FolderOpen
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Oda Bağlam Şeridi (Aktif Not / 3D Uzay Özeti / Seçili Klasör veya 3-4 Gezegen)
            RoomContextBanner(
                activeRoom = activeRoom,
                activeEditorNote = activeEditorNote,
                allFolders = allFolders,
                allActiveNotes = allActiveNotes,
                selectedGeneralFolderId = selectedGeneralFolderId,
                onSelectGeneralFolder = onSelectGeneralFolder,
                selectedGeneralNoteIds = selectedGeneralNoteIds,
                onToggleGeneralNoteSelection = onToggleGeneralNoteSelection,
                onClearGeneralNoteSelection = onClearGeneralNoteSelection,
                showContextPicker = showContextPicker,
                onToggleContextPicker = { showContextPicker = !showContextPicker }
            )

            // Bekleyen Zorunlu Önizleme Bildirim Bandı
            if (pendingProposal != null) {
                PendingProposalBanner(
                    proposal = pendingProposal,
                    onOpenPreview = { onOpenProposalPreview(pendingProposal) }
                )
            }

            // API Anahtarı Yoksa Sıfır İstek Garantili Nazik Yönlendirme Kartı
            if (!hasValidApiKey) {
                NoApiKeyNoticeCard(
                    onNavigateToSettings = onNavigateToSettings,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            // Mesaj Listesi ve Hızlı İstem (Prompt) Önerileri
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty()) {
                    EmptyRoomGuide(
                        activeRoom = activeRoom,
                        hasActiveNote = activeEditorNote != null,
                        onQuickPromptSelected = { prompt ->
                            inputText = prompt
                        }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            ChatMessageBubble(
                                message = msg,
                                aiClient = aiClient,
                                activeEditorNote = activeEditorNote,
                                allActiveNotes = allActiveNotes,
                                allFolders = allFolders,
                                onOpenProposal = { proposal ->
                                    onOpenProposalPreview(proposal)
                                }
                            )
                        }
                        if (isSending) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "${aiProvider.displayName} yanıt ve önizleme hazırlıyor...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontStyle = FontStyle.Italic
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hızlı İstem Çipleri (Mesaj varken de kolay erişim)
            QuickPromptRow(
                activeRoom = activeRoom,
                onSelectPrompt = { prompt -> inputText = prompt }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Alt Mesaj Gönderme Çubuğu
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                text = when {
                                    !hasValidApiKey -> "Önce Ayarlar'dan API anahtarı ekleyin..."
                                    activeRoom == AiChatRoomType.EDITOR -> "Notu özetle, yeniden yaz, yapılandır..."
                                    activeRoom == AiChatRoomType.SPACE_3D -> "3D yerleşim ve yörünge önerisi iste..."
                                    else -> "Seçili klasör veya gezegenleri analiz et..."
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        maxLines = 4,
                        enabled = !isSending,
                        shape = RoundedCornerShape(14.dp)
                    )

                    val canSend = inputText.isNotBlank() && !isSending && hasValidApiKey
                    IconButton(
                        onClick = {
                            val trimmed = inputText.trim()
                            if (trimmed.isNotEmpty()) {
                                onSendMessage(trimmed)
                                inputText = ""
                            }
                        },
                        enabled = canSend,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Gönder",
                            tint = if (canSend) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomContextBanner(
    activeRoom: AiChatRoomType,
    activeEditorNote: NoteEntity?,
    allFolders: List<FolderEntity>,
    allActiveNotes: List<NoteEntity>,
    selectedGeneralFolderId: Long?,
    onSelectGeneralFolder: (Long?) -> Unit,
    selectedGeneralNoteIds: Set<Long>,
    onToggleGeneralNoteSelection: (Long) -> Unit,
    onClearGeneralNoteSelection: () -> Unit,
    showContextPicker: Boolean,
    onToggleContextPicker: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            when (activeRoom) {
                AiChatRoomType.EDITOR -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Aktif Bağlam: Not Editörü",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (activeEditorNote != null) {
                                    "“${activeEditorNote.title.ifBlank { "Başlıksız Not" }}” (${activeEditorNote.content.length} karakter) • Değişiklikler Diff onayından geçer"
                                } else {
                                    "Şu an açık bir not yok. Bir not açtığınızda içeriği bağlam olarak kullanılır."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                AiChatRoomType.SPACE_3D -> {
                    Column {
                        Text(
                            text = "Aktif Bağlam: 3D Not Uzayı (${allActiveNotes.size} yıldız/gezegen, ${allFolders.size} sektör)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "AI 3D yerleşim önerileri doğrudan uygulanmaz; önce uzayda Hayalet Önizleme (Ghost Preview) katmanı olarak gösterilir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                AiChatRoomType.GENERAL_FOLDER -> {
                    val selectedFolderName = allFolders.firstOrNull { it.id == selectedGeneralFolderId }?.name
                    val selectedNotes = allActiveNotes.filter { it.id in selectedGeneralNoteIds }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Aktif Bağlam: Klasör veya Çoklu Gezegen (3-4 Not) Seçimi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            val summary = buildString {
                                if (selectedFolderName != null) {
                                    append("Klasör: $selectedFolderName")
                                }
                                if (selectedNotes.isNotEmpty()) {
                                    if (isNotEmpty()) append(" • ")
                                    append("Seçili Gezegen/Not (${selectedNotes.size}/4): ")
                                    append(selectedNotes.joinToString(", ") { it.title.ifBlank { "Başlıksız" } })
                                }
                                if (isEmpty()) {
                                    append("Tüm klasörler ve genel uzay özeti (Özel klasör/gezegen seçebilirsiniz)")
                                }
                            }
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        TextButton(onClick = onToggleContextPicker) {
                            Text(
                                text = if (showContextPicker) "Gizle" else "Bağlam Seç",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    AnimatedVisibility(visible = showContextPicker) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            Text(
                                text = "1. Bir Klasör Seçin (veya Tümü):",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedGeneralFolderId == null,
                                    onClick = { onSelectGeneralFolder(null) },
                                    label = { Text("Tüm Klasörler", style = MaterialTheme.typography.labelSmall) }
                                )
                                allFolders.forEach { folder ->
                                    FilterChip(
                                        selected = selectedGeneralFolderId == folder.id,
                                        onClick = {
                                            onSelectGeneralFolder(
                                                if (selectedGeneralFolderId == folder.id) null else folder.id
                                            )
                                        },
                                        label = { Text(folder.name, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "2. Veya 3-4 Gezegen / Not Seçin (${selectedGeneralNoteIds.size}/4):",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (selectedGeneralNoteIds.isNotEmpty()) {
                                    Text(
                                        text = "Seçimi Temizle",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable { onClearGeneralNoteSelection() }
                                    )
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                allActiveNotes.take(18).forEach { note ->
                                    val isSelected = note.id in selectedGeneralNoteIds
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onToggleGeneralNoteSelection(note.id) },
                                        label = {
                                            Text(
                                                text = note.title.ifBlank { "Başlıksız #${note.id}" },
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                        )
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

@Composable
private fun PendingProposalBanner(
    proposal: PendingAiProposal,
    onOpenPreview: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp)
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
                    text = when (proposal) {
                        is PendingAiProposal.TextDiffProposal -> "Bekleyen Metin Diff Önizlemesi"
                        is PendingAiProposal.FolderRestructureProposal -> "Bekleyen Klasör (Eski -> Yeni) Önizlemesi"
                        is PendingAiProposal.Space3DLayoutProposal -> "Bekleyen 3D Hayalet Önizleme (Ghost Preview)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = proposal.summaryReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onOpenPreview,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Önizle & Onayla", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun NoApiKeyNoticeCard(
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "%100 Yerel-Öncelikli Gizlilik Kilidi Aktif",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Vega şu an hiçbir sunucuya bağlanmaz. İsteğe bağlı BYOK AI (Gemini, OpenAI veya Anthropic) kullanmak için kendi anahtarınızı girebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onNavigateToSettings,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Ayarlar", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun EmptyRoomGuide(
    activeRoom: AiChatRoomType,
    hasActiveNote: Boolean,
    onQuickPromptSelected: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = when (activeRoom) {
                AiChatRoomType.EDITOR -> "Not Editörü Sohbet Odası"
                AiChatRoomType.SPACE_3D -> "3D Not Uzayı Sohbet Odası"
                AiChatRoomType.GENERAL_FOLDER -> "Genel / Klasör & Gezegen Odası"
            },
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = when (activeRoom) {
                AiChatRoomType.EDITOR -> if (hasActiveNote) {
                    "Açık olan notunuzu özetleyebilir, editoryal bir dille yeniden yazdırabilir veya kontrol listesine dönüştürebilirsiniz. Hiçbir değişiklik siz Diff ekranında onaylamadan uygulanmaz."
                } else {
                    "Bir not açtığınızda o notun içeriği üzerinde yeniden yazma, özetleme ve Diff önizlemeli düzenleme yapabilirsiniz."
                }
                AiChatRoomType.SPACE_3D -> "3D uzaydaki yıldız ve gezegenlerin konumlarını, kümelenmelerini veya uydu yörüngelerini analiz ettirebilirsiniz. AI yerleşim önerileri uzayda Hayalet Önizleme (Ghost Preview) olarak belirir."
                AiChatRoomType.GENERAL_FOLDER -> "Yukarıdan bir klasör veya 3-4 gezegen/not seçip aralarındaki bağlantıları sentezleyebilir ya da Eski Yapı -> Yeni Yapı önizlemeli klasör düzenleme önerisi isteyebilirsiniz."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        val examples = when (activeRoom) {
            AiChatRoomType.EDITOR -> listOf(
                "Bu notu sakin ve editoryal bir dille yeniden düzenle ve Diff önerisi sun.",
                "Notun sonuna aksiyon adımlarından oluşan bir - [ ] kontrol listesi ekle.",
                "Bu notu 3 maddelik özete indirge ve [[WikiLink]] olabilecek kavramları işaretle."
            )
            AiChatRoomType.SPACE_3D -> listOf(
                "Birbiriyle ilişkili notları yakınlaştıracak 3D koordinat (Ghost Preview) önerisi hazırla.",
                "Uzaydaki gezegen ve yıldız dağılımını inceleyip hangi notların bağlanması gerektiğini söyle.",
                "Klasörsüz notları konularına göre mevcut sektör kümelerine yaklaştır."
            )
            AiChatRoomType.GENERAL_FOLDER -> listOf(
                "Seçili notları incele ve ortak temalarını sentezleyen bir analiz çıkar.",
                "Notlarım için daha düzenli bir klasör/sektör yapısı (Eski -> Yeni önizlemeli) öner.",
                "Seçili gezegenler arasında hangi yeni bağlantılar veya alt notlar kurulmalı?"
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            examples.forEach { prompt ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onQuickPromptSelected(prompt) }
                ) {
                    Text(
                        text = "“$prompt”",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickPromptRow(
    activeRoom: AiChatRoomType,
    onSelectPrompt: (String) -> Unit
) {
    val chips = when (activeRoom) {
        AiChatRoomType.EDITOR -> listOf(
            "Editoryal Yeniden Yaz (Diff)" to "Bu notu akıcı, sakin ve editoryal bir dille yeniden yazıp Diff önizlemesi oluştur.",
            "Özet & Kontrol Listesi" to "Notun ana fikirlerini özetle ve uygulanabilir - [ ] kontrol listesi maddeleri ekle.",
            "[[Bağlantı]] Öner" to "Bu notun içinde [[Not Adı]] şeklinde bağlanabilecek anahtar kavramları işaretle."
        )
        AiChatRoomType.SPACE_3D -> listOf(
            "3D Yerleşim Öner (Ghost Preview)" to "Notların içerik yakınlığına göre 3D uzayda yeni koordinat önerisi (Ghost Preview) oluştur.",
            "Yörünge Analizi" to "Hangi notlar merkez gezegen, hangileri uydu yörüngesinde olmalı analiz et."
        )
        AiChatRoomType.GENERAL_FOLDER -> listOf(
            "Klasör Yapısı Öner (Eski->Yeni)" to "Notlarımı daha anlamlı klasörlere ayırmak için Eski Yapı -> Yeni Yapı klasör önerisi oluştur.",
            "Seçili Gezegenleri Sentezle" to "Seçtiğim notlar arasındaki ortak örüntüleri ve birleştirilebilecek noktaları analiz et."
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        chips.forEach { (label, fullPrompt) ->
            AssistChip(
                onClick = { onSelectPrompt(fullPrompt) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: AiChatMessageEntity,
    aiClient: ByokAiClient,
    activeEditorNote: NoteEntity?,
    allActiveNotes: List<NoteEntity>,
    allFolders: List<FolderEntity>,
    onOpenProposal: (PendingAiProposal) -> Unit
) {
    val isUser = message.role.equals("user", ignoreCase = true)
    val parsedProposal: PendingAiProposal? = remember(
        message.proposalJson,
        activeEditorNote,
        allActiveNotes,
        allFolders
    ) {
        val rawJson = message.proposalJson?.trim().orEmpty()
        if (rawJson.isEmpty()) {
            null
        } else {
            aiClient.parseProposalFromJson(
                jsonString = rawJson,
                activeNote = activeEditorNote,
                contextNotes = allActiveNotes,
                allFolders = allFolders
            ) ?: PendingAiProposal.fromJsonString(rawJson) { oldText, newText ->
                MarkdownHelper.computeLineDiff(oldText, newText).map { line ->
                    DiffLine(
                        type = when (line.type) {
                            MarkdownHelper.DiffLineType.UNCHANGED -> DiffLineType.UNCHANGED
                            MarkdownHelper.DiffLineType.ADDED -> DiffLineType.ADDED
                            MarkdownHelper.DiffLineType.REMOVED -> DiffLineType.REMOVED
                        },
                        text = line.text
                    )
                }
            }
        }
    }
    val timeText = remember(message.createdAt) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.createdAt))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isUser) 14.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 14.dp
            ),
            color = if (isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = if (isUser) null else BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isUser) "Siz" else "Vega Asistanı",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isUser) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (isUser) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (isUser) AnnotatedString(message.content) else formatSimpleMarkdown(message.content),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                if (!isUser) {
                    val clipboard = LocalClipboardManager.current
                    var copied by remember(message.id) { mutableStateOf(false) }
                    LaunchedEffect(copied) {
                        if (copied) {
                            delay(1800)
                            copied = false
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(message.content))
                                copied = true
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (copied) "Kopyalandı" else "Kopyala", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Mesajın içinde yapılandırılmış bir AI önerisi varsa Zorunlu Önizleme Kartını göster
                if (parsedProposal != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ProposalActionCard(
                        proposal = parsedProposal,
                        onOpenProposal = { onOpenProposal(parsedProposal) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProposalActionCard(
    proposal: PendingAiProposal,
    onOpenProposal: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = when (proposal) {
                        is PendingAiProposal.TextDiffProposal -> Icons.Default.CompareArrows
                        is PendingAiProposal.FolderRestructureProposal -> Icons.Default.FolderOpen
                        is PendingAiProposal.Space3DLayoutProposal -> Icons.Default.Public
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = when (proposal) {
                        is PendingAiProposal.TextDiffProposal -> "Metin Değişikliği Önerisi (Diff)"
                        is PendingAiProposal.FolderRestructureProposal -> "Klasör Yapılandırma Önerisi (Eski -> Yeni)"
                        is PendingAiProposal.Space3DLayoutProposal -> "3D Uzay Yerleşim Önerisi (${proposal.ghostNodes.size} Konum)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = proposal.summaryReason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onOpenProposal,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (proposal) {
                        is PendingAiProposal.TextDiffProposal -> "Diff Önizlemesini Aç & Onayla"
                        is PendingAiProposal.FolderRestructureProposal -> "Eski -> Yeni Yapıyı Karşılaştır"
                        is PendingAiProposal.Space3DLayoutProposal -> "3D Hayalet Önizlemeyi (Ghost Preview) Aç"
                    },
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

private fun formatSimpleMarkdown(raw: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    val n = raw.length
    val star = 42.toChar()
    val tick = 96.toChar()
    val nl = 10.toChar()
    while (i < n) {
        if (i + 1 < n && raw[i] == star && raw[i + 1] == star) {
            val end = raw.indexOf("**", i + 2)
            if (end != -1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(raw.substring(i + 2, end)) }
                i = end + 2
                continue
            }
        }
        if (raw[i] == star) {
            val end = raw.indexOf(star, i + 1)
            if (end != -1 && end > i + 1 && !raw.substring(i + 1, end).contains(nl)) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(raw.substring(i + 1, end)) }
                i = end + 1
                continue
            }
        }
        if (raw[i] == tick) {
            val end = raw.indexOf(tick, i + 1)
            if (end != -1 && end > i + 1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append(raw.substring(i + 1, end)) }
                i = end + 1
                continue
            }
        }
        append(raw[i])
        i++
    }
}
