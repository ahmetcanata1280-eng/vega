package com.aca.vega.ui.settings
import com.aca.vega.ui.security.AppPinSettingsCard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aca.vega.data.local.TemplateEntity
import com.aca.vega.data.preferences.VegaSettingsSnapshot
import com.aca.vega.domain.model.AiProvider
import com.aca.vega.domain.model.ThemePreference

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: VegaSettingsSnapshot,
    templates: List<TemplateEntity>,
    onBack: () -> Unit,
    onUpdateTheme: (ThemePreference) -> Unit,
    onUpdateAiConfig: (AiProvider, String, String) -> Unit,
    onClearApiKey: () -> Unit,
    onRelayoutSpaceToStandard: () -> Unit,
    onSaveTemplate: (id: Long, name: String, defaultTitlePattern: String, contentMarkdown: String, isBuiltIn: Boolean) -> Unit,
    onDeleteTemplate: (Long) -> Unit,
    onExportLocalBackup: () -> Unit,
    onRequestExportToFile: () -> Unit,
    onRequestImportFromFile: () -> Unit
) {
    var selectedProvider by remember(settings.aiProvider) { mutableStateOf(settings.aiProvider) }
    var apiKeyInput by remember(settings.apiKey, settings.aiProvider) { mutableStateOf(settings.apiKey) }
    var modelInput by remember(settings.modelName, settings.aiProvider) { mutableStateOf(settings.modelName) }
    var showApiKeyPlain by rememberSaveable { mutableStateOf(false) }

    var showRelayoutConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var showClearKeyConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<TemplateEntity?>(null) }
    var isCreatingNewTemplate by rememberSaveable { mutableStateOf(false) }
    var templatePendingDeletion by remember { mutableStateOf<TemplateEntity?>(null) }

    LaunchedEffect(settings.aiProvider, settings.apiKey, settings.modelName) {
        selectedProvider = settings.aiProvider
        apiKeyInput = settings.apiKey
        modelInput = settings.modelName
    }

    val suggestedModels = remember(selectedProvider) {
        selectedProvider.suggestedModels
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Ayarlar & Sistem",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Vega Yerel Bilgi ve 3D Not Uzayı",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                OfflineFirstPrivacyBanner(hasValidKey = settings.hasValidApiKey)
            }

            item { AppPinSettingsCard() }

            item {
                SettingsSectionCard(
                    icon = Icons.Default.Palette,
                    title = "Görünüm & Editoryal Tema",
                    subtitle = "Sakin kağıt ve mürekkep tonlarıyla göz yormayan okuma/yazma atmosferi."
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemePreference.entries.forEach { pref ->
                            val label = when (pref) {
                                ThemePreference.SYSTEM -> "Sistem Varsayılanı"
                                ThemePreference.LIGHT -> "Sıcak Kağıt (Açık)"
                                ThemePreference.DARK -> "Yumuşak Kömür (Koyu)"
                            }
                            FilterChip(
                                selected = settings.themePreference == pref,
                                onClick = { onUpdateTheme(pref) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            item {
                SettingsSectionCard(
                    icon = Icons.Default.AutoAwesome,
                    title = "İsteğe Bağlı BYOK Yapay Zeka (AI)",
                    subtitle = "Kendi API anahtarınızı kullanın. Anahtar girilmezse uygulama hiçbir sunucuya bağlanmaz."
                ) {
                    Text(
                        text = "AI Sağlayıcısı",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiProvider.entries.forEach { provider ->
                            FilterChip(
                                selected = selectedProvider == provider,
                                onClick = {
                                    selectedProvider = provider
                                    val defaultForProvider = provider.defaultModel
                                    modelInput = defaultForProvider
                                    onUpdateAiConfig(provider, apiKeyInput.trim(), defaultForProvider)
                                },
                                label = { Text(provider.displayName) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("API Anahtarı (İsteğe Bağlı)") },
                        placeholder = { Text("Anahtar boş bırakılırsa %100 çevrimdışı çalışır") },
                        singleLine = true,
                        visualTransformation = if (showApiKeyPlain) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Key, contentDescription = null)
                        },
                        trailingIcon = {
                            IconButton(onClick = { showApiKeyPlain = !showApiKeyPlain }) {
                                Icon(
                                    imageVector = if (showApiKeyPlain) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },
                                    contentDescription = if (showApiKeyPlain) "Gizle" else "Göster"
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = modelInput,
                        onValueChange = { modelInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Model Adı") },
                        placeholder = { Text("Örn: gemini-3.5-flash") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Hızlı Model Seçimi:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestedModels.forEach { preset ->
                            AssistChip(
                                onClick = {
                                    modelInput = preset
                                    onUpdateAiConfig(selectedProvider, apiKeyInput.trim(), preset)
                                },
                                label = {
                                    Text(
                                        text = preset,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace
                                        )
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                onUpdateAiConfig(
                                    selectedProvider,
                                    apiKeyInput.trim(),
                                    modelInput.trim()
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Ayarlarını Kaydet")
                        }

                        if (settings.hasValidApiKey || apiKeyInput.isNotBlank()) {
                            OutlinedButton(
                                onClick = { showClearKeyConfirmDialog = true }
                            ) {
                                Text("Anahtarı Sil")
                            }
                        }
                    }
                }
            }

            item {
                SettingsSectionCard(
                    icon = Icons.Default.Hub,
                    title = "3D Not Uzayı & Koordinat Motoru",
                    subtitle = "Klasör sektörleri, Altın Spiral (Fibonacci) dizilimi ve elle kilitlenmiş (x,y,z) koordinatları."
                ) {
                    Text(
                        text = "3D uzayda parmağınızla sürüklediğiniz notların (x, y, z) koordinatları kilitlenir ve yeni not eklendiğinde yerleri bozulmaz. Tüm kilitleri kaldırıp bütün notları klasör sektörlerine, Altın Spiral'e ve uydu yörüngelerine göre baştan hizalamak için aşağıdaki işlemi kullanabilirsiniz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showRelayoutConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Uzayı Standarda Göre Yeniden Diz")
                    }
                }
            }

            item {
                SettingsSectionCard(
                    icon = Icons.Default.Description,
                    title = "Özelleştirilebilir Not Şablonları",
                    subtitle = "Proje Planı, Ders/Çalışma Notu, Yapılacaklar veya kendi özel Markdown şablonlarınız."
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Kayıtlı Şablonlar (${templates.size})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        TextButton(
                            onClick = {
                                editingTemplate = null
                                isCreatingNewTemplate = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Yeni Şablon")
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        templates.forEach { template ->
                            TemplateSettingItemCard(
                                template = template,
                                onEdit = {
                                    isCreatingNewTemplate = false
                                    editingTemplate = template
                                },
                                onDelete = {
                                    templatePendingDeletion = template
                                }
                            )
                        }
                    }
                }
            }

            item {
                SettingsSectionCard(
                    icon = Icons.Default.Backup,
                    title = "Yerel Yedekleme & Veri Taşınabilirliği",
                    subtitle = "Tüm notlar, klasörler, 3D koordinatlar, bağlantılar, şablonlar ve sürüm geçmişini tek bir JSON dosyası olarak saklayın."
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRequestExportToFile,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Yedeği Dosya Olarak Dışa Aktar (.json)")
                        }

                        OutlinedButton(
                            onClick = onExportLocalBackup,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Uygulama İçi Hızlı Yedek Al (files/backups)")
                        }

                        OutlinedButton(
                            onClick = onRequestImportFromFile,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("JSON Yedek Dosyasından Geri Yükle")
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showRelayoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRelayoutConfirmDialog = false },
            title = { Text("Uzayı Standarda Göre Yeniden Diz") },
            text = {
                Text(
                    "Elle sürükleyerek kilitlediğiniz tüm 3D (x, y, z) not konumları sıfırlanacak; tüm notlar klasör sektörlerine, Altın Spiral (Fibonacci) formülüne ve uydu yörüngelerine göre deterministik olarak yeniden dizilecektir. Not içerikleriniz veya bağlantılarınız silinmez. Onaylıyor musunuz?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRelayoutConfirmDialog = false
                        onRelayoutSpaceToStandard()
                    }
                ) {
                    Text("Evet, Yeniden Diz")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRelayoutConfirmDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showClearKeyConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearKeyConfirmDialog = false },
            title = { Text("API Anahtarını Kaldır") },
            text = {
                Text(
                    "Kayıtlı API anahtarı cihazdan silinecek ve Vega %100 çevrimdışı (sıfır ağ isteği) moduna dönecektir. Devam edilsin mi?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearKeyConfirmDialog = false
                        apiKeyInput = ""
                        onClearApiKey()
                    }
                ) {
                    Text("Anahtarı Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearKeyConfirmDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    if (isCreatingNewTemplate || editingTemplate != null) {
        TemplateEditorDialog(
            initialTemplate = editingTemplate,
            onDismiss = {
                isCreatingNewTemplate = false
                editingTemplate = null
            },
            onConfirm = { id, name, titlePattern, contentMarkdown, isBuiltIn ->
                onSaveTemplate(id, name, titlePattern, contentMarkdown, isBuiltIn)
                isCreatingNewTemplate = false
                editingTemplate = null
            }
        )
    }

    templatePendingDeletion?.let { target ->
        AlertDialog(
            onDismissRequest = { templatePendingDeletion = null },
            title = { Text("Şablonu Sil") },
            text = {
                Text("\"${target.name}\" şablonunu silmek istediğinize emin misiniz?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTemplate(target.id)
                        templatePendingDeletion = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { templatePendingDeletion = null }) {
                    Text("İptal")
                }
            }
        )
    }
}

@Composable
private fun OfflineFirstPrivacyBanner(hasValidKey: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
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
                imageVector = if (hasValidKey) Icons.Default.Security else Icons.Default.WifiOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasValidKey) {
                        "Yerel-Öncelikli + BYOK AI Aktif"
                    } else {
                        "%100 Çevrimdışı Mod (Sıfır İnternet İsteği)"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (hasValidKey) {
                        "Tüm verileriniz cihazda Room veritabanında tutulur. Yalnızca siz AI sohbet penceresinde mesaj gönderdiğinizde seçtiğiniz sağlayıcıya doğrudan HTTPS isteği atılır."
                    } else {
                        "API anahtarı girilmediği için Vega hiçbir ağ soketi açmaz. Notlarınız, sesli dikteniz, ekleriniz ve 3D uzayınız tamamen cihaz içinde çalışır."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun TemplateSettingItemCard(
    template: TemplateEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = template.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (template.isBuiltIn) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Varsayılan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Başlık kalıbı: ${template.defaultTitlePattern}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Şablonu Düzenle",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Şablonu Sil",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun TemplateEditorDialog(
    initialTemplate: TemplateEntity?,
    onDismiss: () -> Unit,
    onConfirm: (id: Long, name: String, titlePattern: String, contentMarkdown: String, isBuiltIn: Boolean) -> Unit
) {
    var name by rememberSaveable(initialTemplate?.id) {
        mutableStateOf(initialTemplate?.name ?: "")
    }
    var titlePattern by rememberSaveable(initialTemplate?.id) {
        mutableStateOf(initialTemplate?.defaultTitlePattern ?: "Yeni Not - {{tarih}}")
    }
    var contentMarkdown by rememberSaveable(initialTemplate?.id) {
        mutableStateOf(
            initialTemplate?.contentMarkdown
                ?: "# {{baslik}}\n\n## Notlar\n- \n\n## Yapılacaklar\n- [ ] "
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialTemplate == null) "Yeni Şablon Oluştur" else "Şablonu Düzenle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Şablon Adı") },
                    placeholder = { Text("Örn: Proje Planı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = titlePattern,
                    onValueChange = { titlePattern = it },
                    label = { Text("Varsayılan Başlık Kalıbı ({{tarih}} destekli)") },
                    placeholder = { Text("Örn: Proje: {{tarih}}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = contentMarkdown,
                    onValueChange = { contentMarkdown = it },
                    label = { Text("Markdown İçeriği") },
                    minLines = 6,
                    maxLines = 12,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim().ifEmpty { "Özel Şablon" }
                    val cleanPattern = titlePattern.trim().ifEmpty { "$cleanName - {{tarih}}" }
                    onConfirm(
                        initialTemplate?.id ?: 0L,
                        cleanName,
                        cleanPattern,
                        contentMarkdown,
                        initialTemplate?.isBuiltIn ?: false
                    )
                },
                enabled = name.isNotBlank() && contentMarkdown.isNotBlank()
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}
