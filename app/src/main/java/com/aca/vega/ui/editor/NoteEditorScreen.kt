package com.aca.vega.ui.editor

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aca.vega.data.local.FolderEntity
import com.aca.vega.data.local.NoteEntity
import com.aca.vega.data.local.NoteVersionEntity
import com.aca.vega.domain.markdown.MarkdownHelper
import com.aca.vega.domain.model.NoteAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class EditorDisplayMode {
    STANDARD,
    FOCUS,
    READING
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    note: NoteEntity,
    allNotes: List<NoteEntity>,
    folders: List<FolderEntity>,
    backlinks: List<NoteEntity>,
    versions: List<NoteVersionEntity>,
    isDictating: Boolean,
    dictationPartialText: String,
    onSaveNote: (title: String, content: String, folderId: Long?, tagsCsv: String, attachmentsJson: String) -> Unit,
    onTogglePin: () -> Unit,
    onBack: () -> Unit,
    onNavigateToNoteById: (Long) -> Unit,
    onNavigateToNoteByTitle: (String) -> Unit,
    onCreateLinkedNote: (childTitle: String) -> Unit,
    onStartDictation: () -> Unit,
    onStopDictation: () -> Unit,
    onAttachUri: (Uri) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onLoadAttachmentThumbnail: suspend (String) -> Bitmap?,
    onResolveAttachmentShareUri: (String) -> Uri?,
    onRestoreVersion: (NoteVersionEntity) -> Unit,
    onOpenEditorAiChat: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var displayMode by remember { mutableStateOf(EditorDisplayMode.STANDARD) }
    var titleText by remember(note.id) { mutableStateOf(note.title) }
    var contentValue by remember(note.id) {
        mutableStateOf(TextFieldValue(text = note.content, selection = TextRange(note.content.length)))
    }
    var selectedFolderId by remember(note.id) { mutableStateOf(note.folderId) }
    var tagsCsv by remember(note.id) { mutableStateOf(note.tagsCsv) }
    var attachmentsJson by remember(note.id) { mutableStateOf(note.attachmentsJson) }

    // Disaridan gelen surum geri yukleme, AI Diff onaylama veya ek guncellemelerini senkronize et
    LaunchedEffect(note.updatedAt, note.attachmentsJson, note.content, note.title, note.folderId, note.tagsCsv) {
        if (note.attachmentsJson != attachmentsJson) {
            attachmentsJson = note.attachmentsJson
        }
        // Eger surum gecmisi veya AI uzerinden buyuk bir degisiklik geldiyse editoru guncelle
        if (note.content != contentValue.text && kotlin.math.abs(note.content.length - contentValue.text.length) > 0) {
            val currentTrim = contentValue.text.trim()
            val incomingTrim = note.content.trim()
            if (currentTrim != incomingTrim && note.updatedAt > System.currentTimeMillis() - 1800L) {
                titleText = note.title
                contentValue = TextFieldValue(note.content, TextRange(note.content.length))
                selectedFolderId = note.folderId
                tagsCsv = note.tagsCsv
            }
        }
    }

    // Sesli dikte bitisinde veya nihai metin geldiginde imlec konumuna ekleme icin son durumu izle
    var previousDictationState by remember { mutableStateOf(false) }
    var cachedPartialForCommit by remember { mutableStateOf("") }
    LaunchedEffect(isDictating, dictationPartialText) {
        if (isDictating && dictationPartialText.isNotBlank()) {
            cachedPartialForCommit = dictationPartialText
        }
        if (previousDictationState && !isDictating && cachedPartialForCommit.isNotBlank()) {
            val spoken = cachedPartialForCommit.trim()
            cachedPartialForCommit = ""
            contentValue = insertTextAtCursor(contentValue, if (contentValue.text.endsWith(" ") || contentValue.text.isEmpty()) spoken else " $spoken")
        }
        previousDictationState = isDictating
    }

    // Otomatik kaydetme (Debounce)
    LaunchedEffect(titleText, contentValue.text, selectedFolderId, tagsCsv, attachmentsJson) {
        delay(550L)
        if (
            titleText != note.title ||
            contentValue.text != note.content ||
            selectedFolderId != note.folderId ||
            tagsCsv != note.tagsCsv ||
            attachmentsJson != note.attachmentsJson
        ) {
            onSaveNote(
                titleText.ifBlank { "Başlıksız Not" },
                contentValue.text,
                selectedFolderId,
                tagsCsv,
                attachmentsJson
            )
        }
    }

    // Ekrandan cikarken bekleyen degisiklik varsa aninda kaydet ve dikteyi durdur
    val flushAndExit = {
        if (isDictating) onStopDictation()
        if (
            titleText != note.title ||
            contentValue.text != note.content ||
            selectedFolderId != note.folderId ||
            tagsCsv != note.tagsCsv ||
            attachmentsJson != note.attachmentsJson
        ) {
            onSaveNote(
                titleText.ifBlank { "Başlıksız Not" },
                contentValue.text,
                selectedFolderId,
                tagsCsv,
                attachmentsJson
            )
        }
        onBack()
    }

    BackHandler {
        when (displayMode) {
            EditorDisplayMode.READING, EditorDisplayMode.FOCUS -> {
                displayMode = EditorDisplayMode.STANDARD
            }
            EditorDisplayMode.STANDARD -> flushAndExit()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isDictating) onStopDictation()
        }
    }

    // Dosya / Fotograf secici
    val attachmentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onAttachUri(uri)
        }
    }

    var showFolderMenu by remember { mutableStateOf(false) }
    var showAddTagDialog by remember { mutableStateOf(false) }
    var showLinkedNoteDialog by remember { mutableStateOf(false) }
    var showVersionHistorySheet by remember { mutableStateOf(false) }

    // [[Not Adi]] canli otomatik tamamlama tespiti
    val activeWikiQuery = remember(contentValue.text, contentValue.selection) {
        detectActiveWikiLinkQuery(contentValue.text, contentValue.selection.start)
    }

    val wikiSuggestions = remember(activeWikiQuery, allNotes, note.id) {
        if (activeWikiQuery == null) {
            emptyList()
        } else {
            val q = activeWikiQuery.trim()
            allNotes
                .asSequence()
                .filter { it.id != note.id && !it.isTrashed }
                .filter { q.isEmpty() || it.title.contains(q, ignoreCase = true) }
                .sortedByDescending { it.isPinned }
                .take(6)
                .toList()
        }
    }

    val parsedAttachments = remember(attachmentsJson) {
        parseAttachmentsFromJson(attachmentsJson)
    }

    val parsedTags = remember(tagsCsv) {
        tagsCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    val checklistItems = remember(contentValue.text) {
        extractChecklistLines(contentValue.text)
    }

    val activeFolderName = remember(selectedFolderId, folders) {
        folders.firstOrNull { it.id == selectedFolderId }?.name ?: "Gelen Kutusu"
    }

    // Okuma moduna gecildiginde klavyeyi ve odagi gizle
    LaunchedEffect(displayMode) {
        if (displayMode == EditorDisplayMode.READING) {
            focusManager.clearFocus()
            keyboardController?.hide()
            if (isDictating) onStopDictation()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (displayMode != EditorDisplayMode.READING) {
                EditorTopBar(
                    displayMode = displayMode,
                    isPinned = note.isPinned,
                    versionCount = versions.size,
                    onBack = flushAndExit,
                    onChangeMode = { mode -> displayMode = mode },
                    onTogglePin = onTogglePin,
                    onOpenVersions = { showVersionHistorySheet = true },
                    onOpenAiChat = {
                        onSaveNote(
                            titleText.ifBlank { "Başlıksız Not" },
                            contentValue.text,
                            selectedFolderId,
                            tagsCsv,
                            attachmentsJson
                        )
                        onOpenEditorAiChat()
                    }
                )
            }
        },
        bottomBar = {
            if (displayMode == EditorDisplayMode.STANDARD || displayMode == EditorDisplayMode.FOCUS) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Canli Sesli Dikte Bandi
                    AnimatedVisibility(
                        visible = isDictating,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        DictationLiveBanner(
                            partialText = dictationPartialText,
                            onStop = onStopDictation
                        )
                    }

                    // [[WikiLink]] Otomatik Tamamlama Menusu
                    AnimatedVisibility(
                        visible = activeWikiQuery != null && (wikiSuggestions.isNotEmpty() || !activeWikiQuery.isNullOrBlank())
                    ) {
                        WikiAutocompleteStrip(
                            query = activeWikiQuery.orEmpty(),
                            suggestions = wikiSuggestions,
                            onSelectNote = { targetTitle ->
                                contentValue = completeWikiLinkAtCursor(contentValue, targetTitle)
                            },
                            onCreateAndInsert = { newTitle ->
                                contentValue = completeWikiLinkAtCursor(contentValue, newTitle)
                                onSaveNote(
                                    titleText.ifBlank { "Başlıksız Not" },
                                    contentValue.text,
                                    selectedFolderId,
                                    tagsCsv,
                                    attachmentsJson
                                )
                                onCreateLinkedNote(newTitle)
                            }
                        )
                    }

                    // Markdown ve Eylem Kisayol Cubugu
                    MarkdownShortcutToolbar(
                        isFocusMode = displayMode == EditorDisplayMode.FOCUS,
                        isDictating = isDictating,
                        onInsertHeading = {
                            contentValue = insertLinePrefixAtCursor(contentValue, "## ")
                        },
                        onInsertChecklist = {
                            contentValue = insertLinePrefixAtCursor(contentValue, "- [ ] ")
                        },
                        onInsertQuote = {
                            contentValue = insertLinePrefixAtCursor(contentValue, "> ")
                        },
                        onInsertCodeBlock = {
                            contentValue = insertWrappedBlockAtCursor(contentValue, "```\n", "\n```")
                        },
                        onInsertWikiLink = {
                            contentValue = insertTextAtCursor(contentValue, "[[")
                        },
                        onToggleDictation = {
                            if (isDictating) onStopDictation() else onStartDictation()
                        },
                        onPickAttachment = {
                            attachmentLauncher.launch(arrayOf("image/*", "application/pdf", "text/*"))
                        },
                        onAddLinkedNote = {
                            showLinkedNoteDialog = true
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        if (displayMode == EditorDisplayMode.READING) {
            BookReadingView(
                title = titleText.ifBlank { "Başlıksız Not" },
                content = contentValue.text,
                folderName = activeFolderName,
                tags = parsedTags,
                updatedAt = note.updatedAt,
                attachments = parsedAttachments,
                backlinks = backlinks,
                onToggleChecklistAtLine = { lineIndex ->
                    val updated = MarkdownHelper.toggleCheckboxAtLine(contentValue.text, lineIndex)
                    contentValue = contentValue.copy(text = updated)
                },
                onClickWikiLink = { targetTitle ->
                    onNavigateToNoteByTitle(targetTitle)
                },
                onClickBacklink = { targetId ->
                    onNavigateToNoteById(targetId)
                },
                onLoadThumbnail = onLoadAttachmentThumbnail,
                onOpenAttachment = { localPath, mimeType ->
                    openAttachmentExternally(context, onResolveAttachmentShareUri(localPath), mimeType)
                },
                onExitReadingMode = { displayMode = EditorDisplayMode.STANDARD },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(scrollState)
                    .padding(
                        horizontal = if (displayMode == EditorDisplayMode.FOCUS) 24.dp else 18.dp,
                        vertical = 12.dp
                    )
            ) {
                // Klasor & Etiket Satiri (Odak Modunda gizlenir)
                AnimatedVisibility(visible = displayMode == EditorDisplayMode.STANDARD) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box {
                                AssistChip(
                                    onClick = { showFolderMenu = true },
                                    label = {
                                        Text(
                                            text = activeFolderName,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = "Klasör Seç",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    )
                                )
                                DropdownMenu(
                                    expanded = showFolderMenu,
                                    onDismissRequest = { showFolderMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Gelen Kutusu (Merkez)") },
                                        onClick = {
                                            selectedFolderId = null
                                            showFolderMenu = false
                                        },
                                        trailingIcon = {
                                            if (selectedFolderId == null) {
                                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    )
                                    folders.forEach { folder ->
                                        DropdownMenuItem(
                                            text = { Text(folder.name) },
                                            onClick = {
                                                selectedFolderId = folder.id
                                                showFolderMenu = false
                                            },
                                            trailingIcon = {
                                                if (selectedFolderId == folder.id) {
                                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            AssistChip(
                                onClick = { showLinkedNoteDialog = true },
                                label = {
                                    Text(
                                        text = "Bağlı Not Ekle",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Link,
                                        contentDescription = "Bağlı Not Ekle",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Etiket Chipleri
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            parsedTags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#$tag",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Etiketi Kaldır",
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clickable {
                                                    val next = parsedTags.filterNot { it.equals(tag, ignoreCase = true) }
                                                    tagsCsv = next.joinToString(",")
                                                },
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Transparent,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                modifier = Modifier.clickable { showAddTagDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Etiket Ekle",
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Etiket",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                // Editoryal Baslik Alani (Serif)
                BasicTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 25.sp,
                        lineHeight = 32.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { innerTextField ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (titleText.isEmpty()) {
                                Text(
                                    text = "Not Başlığı...",
                                    style = TextStyle(
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 25.sp,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)
                                    )
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.height(14.dp))

                // Ana Markdown Yazim Alani
                BasicTextField(
                    value = contentValue,
                    onValueChange = { contentValue = it },
                    textStyle = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 16.sp,
                        lineHeight = 26.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp),
                    decorationBox = { innerTextField ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (contentValue.text.isEmpty()) {
                                Text(
                                    text = "Düşüncelerinizi buraya yazın... Bağlantı kurmak için [[Not Adı]], görev için - [ ] kullanabilirsiniz.",
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontSize = 16.sp,
                                        lineHeight = 25.sp,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f)
                                    )
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                // Etkilesimli Kontrol Listesi Karti (Not icinde - [ ] veya - [x] varsa tek dokunusla isaretleme)
                if (checklistItems.isNotEmpty() && displayMode == EditorDisplayMode.STANDARD) {
                    Spacer(modifier = Modifier.height(18.dp))
                    InteractiveChecklistCard(
                        items = checklistItems,
                        onToggleLine = { lineIndex ->
                            val toggled = MarkdownHelper.toggleCheckboxAtLine(contentValue.text, lineIndex)
                            val safeCursor = contentValue.selection.start.coerceAtMost(toggled.length)
                            contentValue = TextFieldValue(
                                text = toggled,
                                selection = TextRange(safeCursor)
                            )
                        }
                    )
                }

                // Yerel Ekler (Fotograf / Belge Onizleme ve Acma)
                if (parsedAttachments.isNotEmpty() && displayMode == EditorDisplayMode.STANDARD) {
                    Spacer(modifier = Modifier.height(20.dp))
                    AttachmentsSection(
                        attachments = parsedAttachments,
                        allowDelete = true,
                        onLoadThumbnail = onLoadAttachmentThumbnail,
                        onOpenAttachment = { localPath, mimeType ->
                            openAttachmentExternally(context, onResolveAttachmentShareUri(localPath), mimeType)
                        },
                        onRemoveAttachment = { attId ->
                            onRemoveAttachment(attId)
                        }
                    )
                }

                // Geri Baglantilar (Backlinks) Bolumu
                if (displayMode == EditorDisplayMode.STANDARD) {
                    Spacer(modifier = Modifier.height(24.dp))
                    BacklinksSection(
                        backlinks = backlinks,
                        onClickBacklink = { sourceId ->
                            flushSaveBeforeJump(
                                titleText, contentValue.text, selectedFolderId, tagsCsv, attachmentsJson, onSaveNote
                            )
                            onNavigateToNoteById(sourceId)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    // Etiket Ekleme Diyalogu
    if (showAddTagDialog) {
        var newTagInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddTagDialog = false },
            title = { Text("Etiket Ekle", fontFamily = FontFamily.Serif) },
            text = {
                OutlinedTextField(
                    value = newTagInput,
                    onValueChange = { newTagInput = it.replace(",", "").replace("#", "") },
                    label = { Text("Etiket adı (örn: araştırma)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = newTagInput.trim()
                        if (cleaned.isNotEmpty() && parsedTags.none { it.equals(cleaned, ignoreCase = true) }) {
                            val updated = (parsedTags + cleaned).joinToString(",")
                            tagsCsv = updated
                        }
                        showAddTagDialog = false
                    }
                ) {
                    Text("Ekle")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTagDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    // Bagli Not Ekle (Uydu Yorungesinde Dogum + [[Not Adi]] Baglantisi) Diyalogu
    if (showLinkedNoteDialog) {
        var linkedTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLinkedNoteDialog = false },
            title = { Text("Bağlı Not Oluştur", fontFamily = FontFamily.Serif) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Yeni not bu notun 3D uydu yörüngesinde doğacak ve metne [[Not Adı]] bağlantısı eklenecektir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = linkedTitle,
                        onValueChange = { linkedTitle = it },
                        label = { Text("Bağlı Not Başlığı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = linkedTitle.trim().isNotEmpty(),
                    onClick = {
                        val cleanTitle = linkedTitle.trim()
                        val wikiToken = if (contentValue.text.isEmpty() || contentValue.text.endsWith("\n") || contentValue.text.endsWith(" ")) {
                            "[[$cleanTitle]]"
                        } else {
                            " [[$cleanTitle]]"
                        }
                        val updatedField = insertTextAtCursor(contentValue, wikiToken)
                        contentValue = updatedField
                        onSaveNote(
                            titleText.ifBlank { "Başlıksız Not" },
                            updatedField.text,
                            selectedFolderId,
                            tagsCsv,
                            attachmentsJson
                        )
                        showLinkedNoteDialog = false
                        onCreateLinkedNote(cleanTitle)
                    }
                ) {
                    Text("Oluştur ve Bağla")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLinkedNoteDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    // Surum Gecmisi & Geri Alma Alt Sayfasi
    if (showVersionHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showVersionHistorySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            VersionHistorySheetContent(
                versions = versions,
                onRestore = { version ->
                    onRestoreVersion(version)
                    titleText = version.titleSnapshot
                    contentValue = TextFieldValue(
                        text = version.contentSnapshot,
                        selection = TextRange(version.contentSnapshot.length)
                    )
                    showVersionHistorySheet = false
                },
                onClose = { showVersionHistorySheet = false }
            )
        }
    }
}

@Composable
private fun EditorTopBar(
    displayMode: EditorDisplayMode,
    isPinned: Boolean,
    versionCount: Int,
    onBack: () -> Unit,
    onChangeMode: (EditorDisplayMode) -> Unit,
    onTogglePin: () -> Unit,
    onOpenVersions: () -> Unit,
    onOpenAiChat: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Geri"
                    )
                }

                // Mod gecis chipleri: Standart / Odak / Okuma
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = displayMode == EditorDisplayMode.FOCUS,
                        onClick = {
                            onChangeMode(
                                if (displayMode == EditorDisplayMode.FOCUS) EditorDisplayMode.STANDARD
                                else EditorDisplayMode.FOCUS
                            )
                        },
                        label = { Text("Odak", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CenterFocusStrong,
                                contentDescription = "Odak Yazma Modu",
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )

                    FilterChip(
                        selected = false,
                        onClick = { onChangeMode(EditorDisplayMode.READING) },
                        label = { Text("Okuma", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = "Kitap Okuma Modu",
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )
                }

                if (displayMode == EditorDisplayMode.STANDARD) {
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Sabitle (Gezegen Yap)",
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = onOpenVersions) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Sürüm Geçmişi"
                            )
                            if (versionCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }

                IconButton(onClick = onOpenAiChat) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Not Editörü AI Sohbeti",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        }
    }
}

@Composable
private fun MarkdownShortcutToolbar(
    isFocusMode: Boolean,
    isDictating: Boolean,
    onInsertHeading: () -> Unit,
    onInsertChecklist: () -> Unit,
    onInsertQuote: () -> Unit,
    onInsertCodeBlock: () -> Unit,
    onInsertWikiLink: () -> Unit,
    onToggleDictation: () -> Unit,
    onPickAttachment: () -> Unit,
    onAddLinkedNote: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ShortcutPill(text = "# Başlık", onClick = onInsertHeading)
            ShortcutIconPill(
                icon = Icons.Default.CheckBoxOutlineBlank,
                label = "Görev",
                onClick = onInsertChecklist
            )
            ShortcutIconPill(
                icon = Icons.Default.FormatQuote,
                label = "Alıntı",
                onClick = onInsertQuote
            )
            ShortcutIconPill(
                icon = Icons.Default.Code,
                label = "Kod",
                onClick = onInsertCodeBlock
            )
            ShortcutPill(text = "[[Bağla]]", onClick = onInsertWikiLink)

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isDictating) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.clickable { onToggleDictation() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isDictating) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Sesli Dikte",
                        modifier = Modifier.size(16.dp),
                        tint = if (isDictating) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isDictating) "Durdur" else "Dikte",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isDictating) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (!isFocusMode) {
                ShortcutIconPill(
                    icon = Icons.Default.AttachFile,
                    label = "Ek",
                    onClick = onPickAttachment
                )
                ShortcutIconPill(
                    icon = Icons.Default.Link,
                    label = "Uydu Not",
                    onClick = onAddLinkedNote
                )
            }
        }
    }
}

@Composable
private fun ShortcutPill(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ShortcutIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DictationLiveBanner(
    partialText: String,
    onStop: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sesli Dikte Dinleniyor...",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                if (partialText.isNotBlank()) {
                    Text(
                        text = partialText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(onClick = onStop) {
                Text("Bitti")
            }
        }
    }
}

@Composable
private fun WikiAutocompleteStrip(
    query: String,
    suggestions: List<NoteEntity>,
    onSelectNote: (String) -> Unit,
    onCreateAndInsert: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = "Not Bağlantısı Tamamla [[${query}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(suggestions, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.clickable { onSelectNote(item.title) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }

                val cleanQuery = query.trim()
                if (cleanQuery.isNotEmpty() && suggestions.none { it.title.equals(cleanQuery, ignoreCase = true) }) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.clickable { onCreateAndInsert(cleanQuery) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "\"$cleanQuery\" Uydu Not Oluştur",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ChecklistLineItem(
    val lineIndex: Int,
    val isChecked: Boolean,
    val text: String
)

@Composable
private fun InteractiveChecklistCard(
    items: List<ChecklistLineItem>,
    onToggleLine: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            val doneCount = items.count { it.isChecked }
            Text(
                text = "Kontrol Listesi ($doneCount/${items.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onToggleLine(item.lineIndex) }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (item.isChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = if (item.isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.text.ifBlank { "(Boş görev)" },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (item.isChecked) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachmentsSection(
    attachments: List<NoteAttachment>,
    allowDelete: Boolean,
    onLoadThumbnail: suspend (String) -> Bitmap?,
    onOpenAttachment: (localPath: String, mimeType: String) -> Unit,
    onRemoveAttachment: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Yerel Ekler (${attachments.size})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(attachments, key = { it.id }) { attachment ->
                val isImage = attachment.mimeType.startsWith("image/")
                val bitmap by produceState<Bitmap?>(initialValue = null, attachment.localRelativePath) {
                    if (isImage) {
                        value = withContext(Dispatchers.IO) {
                            onLoadThumbnail(attachment.localRelativePath)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .width(156.dp)
                        .clickable { onOpenAttachment(attachment.localRelativePath, attachment.mimeType) }
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap!!.asImageBitmap(),
                                    contentDescription = attachment.fileName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.InsertDriveFile,
                                    contentDescription = attachment.fileName,
                                    modifier = Modifier.size(32.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (allowDelete) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(24.dp)
                                        .clickable { onRemoveAttachment(attachment.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Eki Sil",
                                        modifier = Modifier.padding(4.dp),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = attachment.fileName,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatFileSize(attachment.sizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BacklinksSection(
    backlinks: List<NoteEntity>,
    onClickBacklink: (Long) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Geri Bağlantılar (${backlinks.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (backlinks.isEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Henüz bu nota [[Başlık]] ile bağlanan başka bir not yok.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                backlinks.forEach { sourceNote ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onClickBacklink(sourceNote.id) }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = sourceNote.title.ifBlank { "Başlıksız Not" },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (sourceNote.content.isNotBlank()) {
                                Text(
                                    text = sourceNote.content.replace("\n", " ").take(90),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookReadingView(
    title: String,
    content: String,
    folderName: String,
    tags: List<String>,
    updatedAt: Long,
    attachments: List<NoteAttachment>,
    backlinks: List<NoteEntity>,
    onToggleChecklistAtLine: (Int) -> Unit,
    onClickWikiLink: (String) -> Unit,
    onClickBacklink: (Long) -> Unit,
    onLoadThumbnail: suspend (String) -> Bitmap?,
    onOpenAttachment: (String, String) -> Unit,
    onExitReadingMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateText = remember(updatedAt) {
        SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("tr", "TR")).format(Date(updatedAt))
    }

    Box(modifier = modifier.background(MaterialTheme.colorScheme.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 26.dp, vertical = 28.dp)
        ) {
            // Sakin ust meta basligi
            Text(
                text = "$folderName  •  $dateText",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                letterSpacing = 0.6.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    lineHeight = 36.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )

            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tags.forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(20.dp))

            // Kitap Tipografili Zengin Markdown Bloklari
            EditorialMarkdownRenderer(
                markdown = content,
                onToggleChecklistAtLine = onToggleChecklistAtLine,
                onClickWikiLink = onClickWikiLink
            )

            if (attachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(28.dp))
                AttachmentsSection(
                    attachments = attachments,
                    allowDelete = false,
                    onLoadThumbnail = onLoadThumbnail,
                    onOpenAttachment = onOpenAttachment,
                    onRemoveAttachment = {}
                )
            }

            if (backlinks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(28.dp))
                BacklinksSection(
                    backlinks = backlinks,
                    onClickBacklink = onClickBacklink
                )
            }

            Spacer(modifier = Modifier.height(84.dp))
        }

        // Tum arac cubuklarini gizleyen Okuma Modundan cikis icin sag altta zarif editoryal hap buton
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 2.dp,
            border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .clickable { onExitReadingMode() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Düzenlemeye Dön",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Yazmaya Dön",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun EditorialMarkdownRenderer(
    markdown: String,
    onToggleChecklistAtLine: (Int) -> Unit,
    onClickWikiLink: (String) -> Unit
) {
    val lines = remember(markdown) { markdown.lines() }
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    val onBgColor = MaterialTheme.colorScheme.onBackground

    var i = 0
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trimStart()

            // Kod blogu ```
            if (trimmed.startsWith("```")) {
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trimStart().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = codeBgColor,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = codeLines.joinToString("\n"),
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = onBgColor
                        ),
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
                i++
                continue
            }

            // Basliklar
            when {
                trimmed.startsWith("### ") -> {
                    Text(
                        text = trimmed.removePrefix("### "),
                        style = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 19.sp,
                            lineHeight = 26.sp,
                            color = onBgColor
                        ),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = trimmed.removePrefix("## "),
                        style = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 22.sp,
                            lineHeight = 30.sp,
                            color = onBgColor
                        ),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                trimmed.startsWith("# ") -> {
                    Text(
                        text = trimmed.removePrefix("# "),
                        style = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 25.sp,
                            lineHeight = 33.sp,
                            color = onBgColor
                        ),
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
                // Kontrol Listesi - [ ] / - [x]
                trimmed.startsWith("- [ ] ") || trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ") -> {
                    val checked = trimmed.startsWith("- [x] ", ignoreCase = true)
                    val itemText = trimmed.substring(6)
                    val capturedIndex = i
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onToggleChecklistAtLine(capturedIndex) }
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleChecklistAtLine(capturedIndex) },
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        RichLineText(
                            rawText = itemText,
                            baseStyle = TextStyle(
                                fontFamily = FontFamily.Serif,
                                fontSize = 17.sp,
                                lineHeight = 27.sp,
                                color = if (checked) onBgColor.copy(alpha = 0.5f) else onBgColor,
                                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            linkColor = primaryColor,
                            inlineCodeBg = codeBgColor,
                            onClickWikiLink = onClickWikiLink
                        )
                    }
                }
                // Alinti >
                trimmed.startsWith("> ") || trimmed == ">" -> {
                    val quoteBody = trimmed.removePrefix(">").trimStart()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .heightIn(min = 24.dp)
                                .background(primaryColor.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        RichLineText(
                            rawText = quoteBody,
                            baseStyle = TextStyle(
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                fontSize = 16.5.sp,
                                lineHeight = 26.sp,
                                color = onBgColor.copy(alpha = 0.82f)
                            ),
                            linkColor = primaryColor,
                            inlineCodeBg = codeBgColor,
                            onClickWikiLink = onClickWikiLink
                        )
                    }
                }
                // Madde imi
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    val bulletBody = trimmed.substring(2)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "•  ",
                            style = TextStyle(
                                fontFamily = FontFamily.Serif,
                                fontSize = 17.sp,
                                lineHeight = 28.sp,
                                color = primaryColor
                            )
                        )
                        RichLineText(
                            rawText = bulletBody,
                            baseStyle = TextStyle(
                                fontFamily = FontFamily.Serif,
                                fontSize = 17.sp,
                                lineHeight = 28.sp,
                                color = onBgColor
                            ),
                            linkColor = primaryColor,
                            inlineCodeBg = codeBgColor,
                            onClickWikiLink = onClickWikiLink
                        )
                    }
                }
                trimmed.isEmpty() -> {
                    Spacer(modifier = Modifier.height(4.dp))
                }
                else -> {
                    RichLineText(
                        rawText = line,
                        baseStyle = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontSize = 17.5.sp,
                            lineHeight = 29.sp,
                            color = onBgColor
                        ),
                        linkColor = primaryColor,
                        inlineCodeBg = codeBgColor,
                        onClickWikiLink = onClickWikiLink
                    )
                }
            }
            i++
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun RichLineText(
    rawText: String,
    baseStyle: TextStyle,
    linkColor: Color,
    inlineCodeBg: Color,
    onClickWikiLink: (String) -> Unit
) {
    val annotated = remember(rawText, linkColor, inlineCodeBg) {
        buildInlineMarkdownAnnotatedString(rawText, linkColor, inlineCodeBg)
    }

    ClickableText(
        text = annotated,
        style = baseStyle,
        onClick = { offset ->
            annotated.getStringAnnotations(tag = "WIKILINK", start = offset, end = offset)
                .firstOrNull()
                ?.let { annotation ->
                    onClickWikiLink(annotation.item)
                }
        }
    )
}

@Composable
private fun VersionHistorySheetContent(
    versions: List<NoteVersionEntity>,
    onRestore: (NoteVersionEntity) -> Unit,
    onClose: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale("tr", "TR")) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Sürüm Geçmişi ve Geri Alma",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Birleştirme ve AI düzenlemeleri öncesinde otomatik kaydedilir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Kapat")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (versions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Bu not için henüz kaydedilmiş önceki bir sürüm bulunmuyor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(versions, key = { it.id }) { ver ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ver.reason,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = formatter.format(Date(ver.createdAt)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onRestore(ver) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Geri Yükle", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = ver.titleSnapshot,
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = FontFamily.Serif
                            )
                            if (ver.contentSnapshot.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = ver.contentSnapshot.take(180),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun flushSaveBeforeJump(
    title: String,
    content: String,
    folderId: Long?,
    tagsCsv: String,
    attachmentsJson: String,
    onSaveNote: (String, String, Long?, String, String) -> Unit
) {
    onSaveNote(
        title.ifBlank { "Başlıksız Not" },
        content,
        folderId,
        tagsCsv,
        attachmentsJson
    )
}

private fun insertTextAtCursor(field: TextFieldValue, insertion: String): TextFieldValue {
    val start = field.selection.min.coerceIn(0, field.text.length)
    val end = field.selection.max.coerceIn(0, field.text.length)
    val newText = field.text.substring(0, start) + insertion + field.text.substring(end)
    val newCursor = start + insertion.length
    return TextFieldValue(text = newText, selection = TextRange(newCursor))
}

private fun insertLinePrefixAtCursor(field: TextFieldValue, prefix: String): TextFieldValue {
    val cursor = field.selection.min.coerceIn(0, field.text.length)
    val lineStart = field.text.lastIndexOf('\n', startIndex = (cursor - 1).coerceAtLeast(0))
        .let { if (it == -1) 0 else it + 1 }
    val newText = field.text.substring(0, lineStart) + prefix + field.text.substring(lineStart)
    val newCursor = (cursor + prefix.length).coerceAtMost(newText.length)
    return TextFieldValue(text = newText, selection = TextRange(newCursor))
}

private fun insertWrappedBlockAtCursor(field: TextFieldValue, openTag: String, closeTag: String): TextFieldValue {
    val start = field.selection.min.coerceIn(0, field.text.length)
    val end = field.selection.max.coerceIn(0, field.text.length)
    val selectedText = field.text.substring(start, end)
    val replacement = "$openTag$selectedText$closeTag"
    val newText = field.text.substring(0, start) + replacement + field.text.substring(end)
    val cursorInside = start + openTag.length + selectedText.length
    return TextFieldValue(text = newText, selection = TextRange(cursorInside))
}

private fun detectActiveWikiLinkQuery(text: String, cursorPosition: Int): String? {
    if (cursorPosition < 2 || cursorPosition > text.length) return null
    val beforeCursor = text.substring(0, cursorPosition)
    val lastOpen = beforeCursor.lastIndexOf("[[")
    if (lastOpen == -1) return null
    val segment = beforeCursor.substring(lastOpen + 2)
    if (segment.contains("]]") || segment.contains("\n")) return null
    return segment
}

private fun completeWikiLinkAtCursor(field: TextFieldValue, targetTitle: String): TextFieldValue {
    val cursor = field.selection.min.coerceIn(0, field.text.length)
    val before = field.text.substring(0, cursor)
    val lastOpen = before.lastIndexOf("[[")
    if (lastOpen == -1) {
        return insertTextAtCursor(field, "[[$targetTitle]]")
    }
    val after = field.text.substring(cursor)
    val hasClosing = after.startsWith("]]")
    val completed = buildString {
        append(field.text.substring(0, lastOpen))
        append("[[")
        append(targetTitle)
        append("]]")
        if (hasClosing) {
            append(after.substring(2))
        } else {
            append(after)
        }
    }
    val nextCursor = (lastOpen + 2 + targetTitle.length + 2).coerceAtMost(completed.length)
    return TextFieldValue(text = completed, selection = TextRange(nextCursor))
}

private fun extractChecklistLines(markdown: String): List<ChecklistLineItem> {
    if (markdown.isBlank()) return emptyList()
    val result = mutableListOf<ChecklistLineItem>()
    markdown.lines().forEachIndexed { idx, raw ->
        val trimmed = raw.trimStart()
        when {
            trimmed.startsWith("- [ ] ") || trimmed == "- [ ]" -> {
                result.add(ChecklistLineItem(idx, false, trimmed.removePrefix("- [ ]").trim()))
            }
            trimmed.startsWith("- [x] ", ignoreCase = true) || trimmed.equals("- [x]", ignoreCase = true) -> {
                result.add(ChecklistLineItem(idx, true, trimmed.substring(5).trim()))
            }
        }
    }
    return result
}

private fun parseAttachmentsFromJson(json: String): List<NoteAttachment> {
    return NoteAttachment.parseList(json)
}

private fun buildInlineMarkdownAnnotatedString(
    text: String,
    linkColor: Color,
    inlineCodeBg: Color
): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < text.length) {
            // [[WikiLink]]
            if (text.startsWith("[[", idx)) {
                val close = text.indexOf("]]", idx + 2)
                if (close != -1) {
                    val target = text.substring(idx + 2, close).trim()
                    if (target.isNotEmpty()) {
                        val start = length
                        append(target)
                        val end = length
                        addStyle(
                            SpanStyle(
                                color = linkColor,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline
                            ),
                            start,
                            end
                        )
                        addStringAnnotation("WIKILINK", target, start, end)
                        idx = close + 2
                        continue
                    }
                }
            }

            // `inline code`
            if (text[idx] == '`') {
                val close = text.indexOf('`', idx + 1)
                if (close != -1) {
                    val codeSegment = text.substring(idx + 1, close)
                    val start = length
                    append(codeSegment)
                    addStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = inlineCodeBg,
                            fontSize = 14.5.sp
                        ),
                        start,
                        length
                    )
                    idx = close + 1
                    continue
                }
            }

            // **bold**
            if (text.startsWith("**", idx)) {
                val close = text.indexOf("**", idx + 2)
                if (close != -1) {
                    val boldText = text.substring(idx + 2, close)
                    val start = length
                    append(boldText)
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
                    idx = close + 2
                    continue
                }
            }

            // *italic*
            if (text[idx] == '*' && !text.startsWith("**", idx)) {
                val close = text.indexOf('*', idx + 1)
                if (close != -1) {
                    val italicText = text.substring(idx + 1, close)
                    val start = length
                    append(italicText)
                    addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
                    idx = close + 1
                    continue
                }
            }

            append(text[idx])
            idx++
        }
    }
}

private fun openAttachmentExternally(
    context: android.content.Context,
    shareUri: Uri?,
    mimeType: String
) {
    if (shareUri == null) return
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(shareUri, mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Eki Aç"))
    } catch (_: Exception) {
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb < 1024.0) {
        String.format(Locale.US, "%.1f KB", kb)
    } else {
        String.format(Locale.US, "%.1f MB", kb / 1024.0)
    }
}
