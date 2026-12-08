package com.aca.vega.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aca.vega.data.local.FolderEntity
import com.aca.vega.data.local.TemplateEntity
import com.aca.vega.domain.markdown.MarkdownHelper
import com.aca.vega.domain.model.MergeNotesPreview
import com.aca.vega.domain.model.PendingAiProposal

/**
 * 1) 3 Saniyede Hızlı Not Düşme Penceresi (Quick Capture Bottom Sheet)
 * Başlık, içerik, klasör, etiket ve ücretsiz SpeechRecognizer sesli dikte ile anında kaydeder.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickCaptureSheet(
    folders: List<FolderEntity>,
    initialFolderId: Long? = null,
    isListeningVoice: Boolean,
    partialVoiceText: String,
    voiceError: String?,
    onToggleVoiceDictation: ((String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSaveQuickNote: (title: String, content: String, folderId: Long?, tagsCsv: String, openInEditor: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var selectedFolderId by rememberSaveable { mutableStateOf(initialFolderId) }
    var tagsInput by rememberSaveable { mutableStateOf("") }
    var showTagField by rememberSaveable { mutableStateOf(false) }

    val contentFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            contentFocusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Hızlı Not Düş",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "3 saniyede yakala, sektörüne veya Gelen Kutusu'na yerleşsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isListeningVoice) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isListeningVoice) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                ) {
                    IconButton(
                        onClick = {
                            onToggleVoiceDictation { recognizedText ->
                                if (recognizedText.isNotBlank()) {
                                    content = if (content.isBlank()) {
                                        recognizedText.trim()
                                    } else {
                                        "${content.trimEnd()} ${recognizedText.trim()}"
                                    }
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isListeningVoice) Icons.Default.Mic else Icons.Default.MicOff,
                            contentDescription = "Sesli Dikte",
                            tint = if (isListeningVoice) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isListeningVoice || !partialVoiceText.isBlank() || voiceError != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = when {
                                voiceError != null -> voiceError
                                partialVoiceText.isNotBlank() -> "Dinleniyor: \"$partialVoiceText\""
                                else -> "Dinleniyor... Konuşmaya başlayabilirsiniz."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (voiceError != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Başlık (boş bırakılırsa ilk satırdan üretilir)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 110.dp, max = 220.dp)
                    .focusRequester(contentFocusRequester),
                placeholder = {
                    Text("Düşünceni, [[Bağlantılı Not]] referansını veya - [ ] yapılacak maddesini yaz...")
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                ),
                shape = RoundedCornerShape(12.dp)
            )

            // Klasör / Sektör Seçici Şeridi
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Klasör / 3D Sektör",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { showTagField = !showTagField }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tag,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showTagField) "Etiketi Gizle" else "Etiket Ekle",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFolderId == null,
                        onClick = { selectedFolderId = null },
                        label = { Text("Gelen Kutusu (Merkez)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    folders.forEach { folder ->
                        FilterChip(
                            selected = selectedFolderId == folder.id,
                            onClick = { selectedFolderId = folder.id },
                            label = { Text(folder.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showTagField || tagsInput.isNotBlank()) {
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Etiketler (virgülle ayırın: fikir, araştırma, özet)") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Tag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val finalTitle = resolveQuickTitle(title, content)
                        onSaveQuickNote(finalTitle, content.trim(), selectedFolderId, tagsInput.trim(), true)
                    },
                    enabled = title.isNotBlank() || content.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Kaydet & Editörde Aç")
                }

                Button(
                    onClick = {
                        val finalTitle = resolveQuickTitle(title, content)
                        onSaveQuickNote(finalTitle, content.trim(), selectedFolderId, tagsInput.trim(), false)
                    },
                    enabled = title.isNotBlank() || content.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Anında Kaydet")
                }
            }
        }
    }
}

private fun resolveQuickTitle(rawTitle: String, rawContent: String): String {
    val cleanTitle = rawTitle.trim()
    if (cleanTitle.isNotEmpty()) return cleanTitle
    val firstLine = rawContent.lineSequence()
        .map { it.trim().removePrefix("#").trim() }
        .firstOrNull { it.isNotEmpty() }
        ?: "Hızlı Not"
    return if (firstLine.length > 48) firstLine.take(48) + "…" else firstLine
}

/**
 * 2) Şablon Seçim ve Özelleştirme Diyaloğu
 * Proje Planı, Ders/Çalışma Notu, Yapılacaklar + kullanıcı şablonları oluşturma/düzenleme/silme.
 */
@Composable
fun TemplatePickerAndManagerDialog(
    templates: List<TemplateEntity>,
    folders: List<FolderEntity>,
    initialFolderId: Long? = null,
    onDismiss: () -> Unit,
    onCreateNoteFromTemplate: (template: TemplateEntity, customTitle: String?, folderId: Long?) -> Unit,
    onSaveTemplate: (id: Long?, name: String, titlePattern: String, contentMarkdown: String) -> Unit,
    onDeleteTemplate: (TemplateEntity) -> Unit
) {
    var selectedTemplate by remember(templates) {
        mutableStateOf(templates.firstOrNull())
    }
    var customTitle by rememberSaveable { mutableStateOf("") }
    var selectedFolderId by rememberSaveable { mutableStateOf(initialFolderId) }

    var isEditingTemplate by rememberSaveable { mutableStateOf(false) }
    var editingTemplateId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editName by rememberSaveable { mutableStateOf("") }
    var editTitlePattern by rememberSaveable { mutableStateOf("") }
    var editContentMarkdown by rememberSaveable { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isEditingTemplate) {
                                if (editingTemplateId == null) "Yeni Şablon Oluştur" else "Şablonu Düzenle"
                            } else {
                                "Şablondan Not Oluştur"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = if (isEditingTemplate) {
                                "{{date}} etiketi bugünün tarihiyle otomatik değiştirilir."
                            } else {
                                "Hazır veya özelleştirilmiş editoryal şablonlar"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Kapat")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                if (isEditingTemplate) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Şablon Adı (ör. Haftalık Değerlendirme)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = editTitlePattern,
                            onValueChange = { editTitlePattern = it },
                            label = { Text("Varsayılan Başlık Kalıbı (ör. Proje Planı - {{date}})") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = editContentMarkdown,
                            onValueChange = { editContentMarkdown = it },
                            label = { Text("Markdown Şablon İçeriği") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 300.dp),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { isEditingTemplate = false }
                        ) {
                            Text("Geri Dön")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (editName.isNotBlank() && editContentMarkdown.isNotBlank()) {
                                    onSaveTemplate(
                                        editingTemplateId,
                                        editName.trim(),
                                        editTitlePattern.trim().ifEmpty { "${editName.trim()} - {{date}}" },
                                        editContentMarkdown
                                    )
                                    isEditingTemplate = false
                                }
                            },
                            enabled = editName.isNotBlank() && editContentMarkdown.isNotBlank(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Şablonu Kaydet")
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Şablon Seçin",
                                style = MaterialTheme.typography.labelLarge
                            )
                            TextButton(
                                onClick = {
                                    editingTemplateId = null
                                    editName = ""
                                    editTitlePattern = "Yeni Not - {{date}}"
                                    editContentMarkdown = "# Başlık\n\n## Notlar\n- \n\n## Aksiyonlar\n- [ ] "
                                    isEditingTemplate = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Yeni Şablon")
                            }
                        }

                        templates.forEach { template ->
                            val isSelected = selectedTemplate?.id == template.id
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedTemplate = template },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    }
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 0.5.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Description,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = template.name,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(
                                                onClick = {
                                                    editingTemplateId = template.id
                                                    editName = template.name
                                                    editTitlePattern = template.defaultTitlePattern
                                                    editContentMarkdown = template.contentMarkdown
                                                    isEditingTemplate = true
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Şablonu Düzenle",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            if (!template.isBuiltIn) {
                                                IconButton(
                                                    onClick = {
                                                        onDeleteTemplate(template)
                                                        if (selectedTemplate?.id == template.id) {
                                                            selectedTemplate = templates.firstOrNull { it.id != template.id }
                                                        }
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.DeleteOutline,
                                                        contentDescription = "Şablonu Sil",
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = template.contentMarkdown.lineSequence().take(3).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = { customTitle = it },
                            label = {
                                Text(
                                    "Özel Başlık (boşsa: ${selectedTemplate?.defaultTitlePattern ?: "Şablon Başlığı"})"
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedFolderId == null,
                                onClick = { selectedFolderId = null },
                                label = { Text("Gelen Kutusu") }
                            )
                            folders.forEach { folder ->
                                FilterChip(
                                    selected = selectedFolderId == folder.id,
                                    onClick = { selectedFolderId = folder.id },
                                    label = { Text(folder.name) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("İptal")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                selectedTemplate?.let { tmpl ->
                                    onCreateNoteFromTemplate(
                                        tmpl,
                                        customTitle.trim().takeIf { it.isNotEmpty() },
                                        selectedFolderId
                                    )
                                }
                            },
                            enabled = selectedTemplate != null,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Notu Oluştur")
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3) ZORUNLU ÖNİZLEME VE ONAY EKRANI - A:
 * AI Metin Yeniden Yazma / Özetleme Satır Bazlı Diff & Preview Onay Diyaloğu.
 * Kullanıcı onaylamadan ve eski sürüm NoteVersionEntity'ye kaydedilmeden değişiklik uygulanmaz.
 */
@Composable
fun AiTextDiffApprovalDialog(
    proposal: PendingAiProposal.TextDiffProposal,
    onApproveAndApply: (PendingAiProposal.TextDiffProposal) -> Unit,
    onReject: () -> Unit
) {
    val diffLines = remember(proposal.originalContent, proposal.proposedContent) {
        MarkdownHelper.computeLineDiff(proposal.originalContent, proposal.proposedContent)
    }
    var viewTab by rememberSaveable { mutableStateOf(0) } // 0: Satır Bazlı Diff, 1: Yeni Metin Önizleme

    Dialog(
        onDismissRequest = onReject,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 700.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Metin Düzenleme Önizlemesi (Onay Gerekli)",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = proposal.summaryReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Güvenlik & Sürüm Geçmişi Garantisi Rozeti
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Onayladığınızda mevcut notunuz otomatik olarak Sürüm Geçmişi'ne yedeklenir; istediğiniz an tek dokunuşla geri alabilirsiniz.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Başlık değişimi varsa göster
                if (proposal.originalTitle != proposal.proposedTitle) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Başlık Değişikliği:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "- ${proposal.originalTitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB33A3A)
                            )
                            Text(
                                text = "+ ${proposal.proposedTitle}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF2E6F40)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = viewTab == 0,
                        onClick = { viewTab = 0 },
                        label = { Text("Satır Bazlı Farklar (Diff)") }
                    )
                    FilterChip(
                        selected = viewTab == 1,
                        onClick = { viewTab = 1 },
                        label = { Text("Yeni Metin (Tam Önizleme)") }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 220.dp, max = 380.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    if (viewTab == 0) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            items(diffLines) { line ->
                                val bgColor = when (line.type) {
                                    MarkdownHelper.DiffLineType.ADDED -> Color(0xFF2E6F40).copy(alpha = 0.16f)
                                    MarkdownHelper.DiffLineType.REMOVED -> Color(0xFFB33A3A).copy(alpha = 0.16f)
                                    MarkdownHelper.DiffLineType.UNCHANGED -> Color.Transparent
                                }
                                val textColor = when (line.type) {
                                    MarkdownHelper.DiffLineType.ADDED -> Color(0xFF2E6F40)
                                    MarkdownHelper.DiffLineType.REMOVED -> Color(0xFFB33A3A)
                                    MarkdownHelper.DiffLineType.UNCHANGED -> MaterialTheme.colorScheme.onSurface
                                }
                                val prefix = when (line.type) {
                                    MarkdownHelper.DiffLineType.ADDED -> "+ "
                                    MarkdownHelper.DiffLineType.REMOVED -> "- "
                                    MarkdownHelper.DiffLineType.UNCHANGED -> "  "
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(bgColor)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = prefix + line.text,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 18.sp
                                        ),
                                        color = textColor
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp)
                        ) {
                            Text(
                                text = proposal.proposedTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = proposal.proposedContent,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reddet / İptal")
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { onApproveAndApply(proposal) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Yedekle ve Uygula")
                    }
                }
            }
        }
    }
}

/**
 * 4) ZORUNLU ÖNİZLEME VE ONAY EKRANI - B:
 * İki Notu Birleştirme (Merge Notes) Diff & Preview Onay Diyaloğu.
 * Birleştirme öncesi her iki notun da sürüm geçmişi (NoteVersionEntity) kaydedilir.
 */
@Composable
fun MergeNotesPreviewDialog(
    preview: MergeNotesPreview,
    onConfirmMerge: (mergedTitle: String, mergedContent: String, archiveSecondaryNote: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var mergedTitle by rememberSaveable(preview.primaryNoteId, preview.secondaryNoteId) {
        mutableStateOf(preview.mergedTitle)
    }
    var mergedContent by rememberSaveable(preview.primaryNoteId, preview.secondaryNoteId) {
        mutableStateOf(preview.mergedContent)
    }
    var archiveSecondary by rememberSaveable { mutableStateOf(true) }

    val diffLines = remember(preview.originalPrimaryContent, mergedContent) {
        MarkdownHelper.computeLineDiff(preview.originalPrimaryContent, mergedContent)
    }
    var showEditablePreview by rememberSaveable { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 710.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MergeType,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "İki Notu Birleştir (Önizleme ve Onay)",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "\"${preview.primaryTitle}\" + \"${preview.secondaryTitle}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Birleştirme öncesi her iki notun mevcut hali Sürüm Geçmişi'ne kaydedilir ve tüm bağlantılar/ekler ana nota aktarılır.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = mergedTitle,
                    onValueChange = { mergedTitle = it },
                    label = { Text("Birleştirilmiş Not Başlığı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !showEditablePreview,
                        onClick = { showEditablePreview = false },
                        label = { Text("Fark Görünümü (Diff)") }
                    )
                    FilterChip(
                        selected = showEditablePreview,
                        onClick = { showEditablePreview = true },
                        label = { Text("Birleşik Metni Düzenle") }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (!showEditablePreview) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 190.dp, max = 310.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            items(diffLines) { line ->
                                val bgColor = when (line.type) {
                                    MarkdownHelper.DiffLineType.ADDED -> Color(0xFF2E6F40).copy(alpha = 0.16f)
                                    MarkdownHelper.DiffLineType.REMOVED -> Color(0xFFB33A3A).copy(alpha = 0.16f)
                                    MarkdownHelper.DiffLineType.UNCHANGED -> Color.Transparent
                                }
                                val textColor = when (line.type) {
                                    MarkdownHelper.DiffLineType.ADDED -> Color(0xFF2E6F40)
                                    MarkdownHelper.DiffLineType.REMOVED -> Color(0xFFB33A3A)
                                    MarkdownHelper.DiffLineType.UNCHANGED -> MaterialTheme.colorScheme.onSurface
                                }
                                val prefix = when (line.type) {
                                    MarkdownHelper.DiffLineType.ADDED -> "+ "
                                    MarkdownHelper.DiffLineType.REMOVED -> "- "
                                    MarkdownHelper.DiffLineType.UNCHANGED -> "  "
                                }
                                Text(
                                    text = prefix + line.text,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(bgColor)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = textColor
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = mergedContent,
                        onValueChange = { mergedContent = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 190.dp, max = 310.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "İkinci notu Arşiv'e kaldır",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = "Kapatılırsa ikinci not Çöp Kutusu'na taşınır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = archiveSecondary,
                        onCheckedChange = { archiveSecondary = it }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("İptal")
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            onConfirmMerge(
                                mergedTitle.trim().ifEmpty { preview.mergedTitle },
                                mergedContent,
                                archiveSecondary
                            )
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MergeType,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Onayla ve Birleştir")
                    }
                }
            }
        }
    }
}

/**
 * 5) ZORUNLU ÖNİZLEME VE ONAY EKRANI - C:
 * AI Klasör ve Sektör Yeniden Yapılandırma için "Eski Yapı -> Yeni Yapı" Karşılaştırma Onay Diyaloğu.
 * Normal moddaki klasörler ile 3D uzaydaki sektörler birebir senkronize güncellenir.
 */
@Composable
fun AiFolderRestructureApprovalDialog(
    proposal: PendingAiProposal.FolderRestructureProposal,
    onApproveAndApply: (PendingAiProposal.FolderRestructureProposal) -> Unit,
    onReject: () -> Unit
) {
    Dialog(
        onDismissRequest = onReject,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Klasör & 3D Sektör Yapılandırma Önizlemesi",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = proposal.summaryReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "Eski Yapı -> Yeni Yapı karşılaştırması aşağıdadır. Onayladığınızda yeni klasörler oluşturulur ve notlar ilgili 3D sektörlerine Altın Spiral düzeniyle taşınır.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 200.dp, max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(proposal.moves, key = { it.noteId }) { move ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = move.noteTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Text(
                                            text = move.oldFolderName.ifBlank { "Gelen Kutusu" },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Yeni Klasör",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = move.newFolderName.ifBlank { "Gelen Kutusu" },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reddet")
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { onApproveAndApply(proposal) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Yeni Yapıyı Uygula (${proposal.moves.size} Not)")
                    }
                }
            }
        }
    }
}
