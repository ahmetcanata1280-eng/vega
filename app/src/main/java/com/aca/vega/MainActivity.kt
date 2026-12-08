package com.aca.vega

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aca.vega.ui.VegaApp
import com.aca.vega.ui.VegaViewModel
import com.aca.vega.ui.theme.VegaTheme
import com.aca.vega.util.SpeechDictationManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var speechDictationManager: SpeechDictationManager

    private var pendingImageCallback: ((Uri) -> Unit)? = null
    private var pendingDocumentCallback: ((Uri) -> Unit)? = null
    private var pendingBackupExportCallback: ((Uri) -> Unit)? = null
    private var pendingBackupImportCallback: ((Uri) -> Unit)? = null
    private var pendingSpeechCallback: ((String) -> Unit)? = null

    private lateinit var pickImageLauncher: ActivityResultLauncher<String>
    private lateinit var pickDocumentLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var exportBackupLauncher: ActivityResultLauncher<String>
    private lateinit var importBackupLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var recordAudioPermissionLauncher: ActivityResultLauncher<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        speechDictationManager = SpeechDictationManager(this)
        val app = application as VegaApplication

        pickImageLauncher = registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->
            val callback = pendingImageCallback
            pendingImageCallback = null
            if (uri != null) {
                callback?.invoke(uri)
            }
        }

        pickDocumentLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            val callback = pendingDocumentCallback
            pendingDocumentCallback = null
            if (uri != null) {
                runCatching {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                callback?.invoke(uri)
            }
        }

        exportBackupLauncher = registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            val callback = pendingBackupExportCallback
            pendingBackupExportCallback = null
            if (uri != null) {
                callback?.invoke(uri)
            }
        }

        importBackupLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            val callback = pendingBackupImportCallback
            pendingBackupImportCallback = null
            if (uri != null) {
                callback?.invoke(uri)
            }
        }

        recordAudioPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            val callback = pendingSpeechCallback
            pendingSpeechCallback = null
            if (granted && callback != null) {
                startDictationInternal(callback)
            }
        }

        val viewModelFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return VegaViewModel(
                    repository = app.repository,
                    settingsStore = app.settingsStore
                ) as T
            }
        }

        setContent {
            val viewModel: VegaViewModel = viewModel(factory = viewModelFactory)
            val settings by app.settingsStore.settingsSnapshot.collectAsState()
            val speechState by speechDictationManager.state.collectAsState()

            VegaTheme(themePreference = settings.themePreference) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    VegaApp(
                        viewModel = viewModel,
                        isSpeechListening = speechState.isListening,
                        speechPartialText = speechState.partialText,
                        onStartSpeechDictation = { onFinalText ->
                            requestOrStartSpeechDictation(onFinalText, viewModel)
                        },
                        onStopSpeechDictation = {
                            speechDictationManager.stopListening()
                        },
                        onRequestPickImage = { callback ->
                            pendingImageCallback = callback
                            pickImageLauncher.launch("image/*")
                        },
                        onRequestPickDocument = { callback ->
                            pendingDocumentCallback = callback
                            pickDocumentLauncher.launch(arrayOf("*/*"))
                        },
                        onOpenAttachment = { relativePath, mimeType ->
                            val shareUri = viewModel.getAttachmentShareUri(relativePath)
                            if (shareUri != null) {
                                runCatching {
                                    val i = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                        setDataAndType(shareUri, mimeType.ifBlank { "*/*" })
                                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    startActivity(i)
                                }.onFailure { viewModel.showMessage("Ek acilamadi.") }
                            }
                        },
                        onRequestExportBackup = {
                            pendingBackupExportCallback = { targetUri ->
                                lifecycleScope.launch {
                                    app.attachmentAndBackupManager
                                        .exportBackupToUri(app.database.vegaDao(), targetUri)
                                        .onSuccess { summary ->
                                            viewModel.showMessage(
                                                "Yedek dışa aktarıldı (${summary.noteCount} not, ${summary.folderCount} klasör)."
                                            )
                                        }
                                        .onFailure { err ->
                                            viewModel.showMessage(
                                                "Yedekleme hatası: ${err.localizedMessage ?: "Bilinmeyen hata"}"
                                            )
                                        }
                                }
                            }
                            exportBackupLauncher.launch(
                                app.attachmentAndBackupManager.suggestedBackupFileName()
                            )
                        },
                        onRequestImportBackup = {
                            pendingBackupImportCallback = { sourceUri ->
                                lifecycleScope.launch {
                                    app.attachmentAndBackupManager
                                        .importBackupFromUri(
                                            dao = app.database.vegaDao(),
                                            sourceUri = sourceUri,
                                            replaceExisting = false
                                        )
                                        .onSuccess { summary ->
                                            viewModel.showMessage(
                                                "Yedek içe aktarıldı (${summary.noteCount} not, ${summary.folderCount} klasör)."
                                            )
                                        }
                                        .onFailure { err ->
                                            viewModel.showMessage(
                                                "İçe aktarma hatası: ${err.localizedMessage ?: "Bilinmeyen hata"}"
                                            )
                                        }
                                }
                            }
                            importBackupLauncher.launch(
                                arrayOf("application/json", "text/plain", "*/*")
                            )
                        }
                    )
                }
            }
        }
    }

    private fun requestOrStartSpeechDictation(
        onFinalResult: (String) -> Unit,
        viewModel: VegaViewModel
    ) {
        val hasAudioPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasAudioPermission) {
            startDictationInternal(onFinalResult)
        } else {
            pendingSpeechCallback = onFinalResult
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            viewModel.showMessage("Sesle yazma için mikrofon izni gerekiyor.")
        }
    }

    private fun startDictationInternal(onFinalResult: (String) -> Unit) {
        speechDictationManager.startListening(
            onFinalResult = onFinalResult
        )
    }

    override fun onStop() {
        super.onStop()
        if (::speechDictationManager.isInitialized) {
            speechDictationManager.stopListening()
        }
    }

    override fun onDestroy() {
        if (::speechDictationManager.isInitialized) {
            speechDictationManager.release()
        }
        super.onDestroy()
    }
}
