package com.example

import androidx.compose.runtime.setValue
import com.example.util.DocumentImporter
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.rememberCoroutineScope
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.export.DocumentExporter
import com.example.ui.AppScreen
import com.example.ui.TypewriterViewModel
import com.example.ui.components.SettingsSheet
import com.example.ui.screens.DocumentsScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.ShareStudioScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.screens.WidgetStudioScreen
import com.example.ui.theme.DeskCharcoal
import com.example.ui.theme.LNtypingTheme
import com.example.widget.LNtypingWidgetActions

class MainActivity : ComponentActivity() {
    private val pendingWidgetIntent = mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.hasExtra(LNtypingWidgetActions.EXTRA_ACTION_TYPE) == true) {
            pendingWidgetIntent.value = intent
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val viewModel: TypewriterViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val documents by viewModel.documents.collectAsStateWithLifecycle()
            val quotes by viewModel.quotes.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val clipboardManager = LocalClipboardManager.current
            val snackbarHostState = remember { SnackbarHostState() }

            // Handle widget deep link launches cleanly once app state is ready
            val incomingIntent by pendingWidgetIntent
            LaunchedEffect(uiState.isReady, incomingIntent) {
                val target = incomingIntent ?: return@LaunchedEffect
                if (!uiState.isReady) return@LaunchedEffect
                val action = target.getStringExtra(LNtypingWidgetActions.EXTRA_ACTION_TYPE)
                val docId = target.getLongExtra(LNtypingWidgetActions.EXTRA_DOCUMENT_ID, -1L)
                pendingWidgetIntent.value = null
                viewModel.handleWidgetDeepLink(action, docId)
            }

            // Sync edge-to-edge system bar icon colors dynamically with user theme
            val darkBars = if (uiState.screen == AppScreen.EDITOR) settings.isPaperDark else settings.isDarkAppearance
            LaunchedEffect(darkBars) {
                if (darkBars) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        ),
                    )
                }
            }

            LaunchedEffect(Unit) {
                viewModel.snackbarEvents.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            // SAF Export / Import launchers (zero storage permissions!)
            val exportTxtLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("text/plain"),
            ) { uri ->
                if (uri != null) {
                    val result = DocumentExporter.writeTxt(context, uri, uiState.textFieldValue.text)
                    viewModel.notifyMessage(
                        if (result.isSuccess) "Exported TXT" else "Export failed: ${result.exceptionOrNull()?.message}",
                    )
                }
            }

            val exportMdLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("text/markdown"),
            ) { uri ->
                if (uri != null) {
                    val title = uiState.activeDocument?.title ?: "Untitled Draft"
                    val result = DocumentExporter.writeMarkdown(context, uri, title, uiState.textFieldValue.text)
                    viewModel.notifyMessage(
                        if (result.isSuccess) "Exported Markdown" else "Export failed: ${result.exceptionOrNull()?.message}",
                    )
                }
            }

            val exportPdfLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/pdf"),
            ) { uri ->
                if (uri != null) {
                    val title = uiState.activeDocument?.title ?: "Untitled Draft"
                    val result = DocumentExporter.writePdf(context, uri, title, com.example.util.RichTextHelper.toPlain(uiState.textFieldValue.text), settings)
                    viewModel.notifyMessage(
                        if (result.isSuccess) "Exported PDF" else "PDF export failed: ${result.exceptionOrNull()?.message}",
                    )
                }
            }

            val importScope = rememberCoroutineScope()
            var pdfUri by remember { mutableStateOf<android.net.Uri?>(null) }
            fun importAsText(uri: android.net.Uri) {
                viewModel.notifyMessage("Mengimpor file…")
                importScope.launch {
                    withContext(Dispatchers.IO) { DocumentImporter.read(context, uri) }
                        .onSuccess { (title, content) -> viewModel.importDocument(title, content) }
                        .onFailure { err -> viewModel.notifyMessage("Import gagal: ${err.message}") }
                }
            }
            pdfUri?.let { uri ->
                com.example.ui.screens.PdfViewerDialog(
                    uri = uri,
                    onDismiss = { pdfUri = null },
                )
            }
            val importTxtLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) {
                    com.example.data.RecentFiles.add(context, uri)
                    if (context.contentResolver.getType(uri) == "application/pdf") pdfUri = uri else importAsText(uri)
                }
            }

            val currentDocTitle = uiState.activeDocument?.title ?: "LNtyping_Draft"

            fun copyFullDocument() {
                val content = uiState.textFieldValue.text
                if (content.isEmpty()) viewModel.notifyMessage("Document is empty")
                else {
                    clipboardManager.setText(AnnotatedString(content))
                    viewModel.notifyMessage("Copied entire document")
                }
            }

            fun triggerPrint() {
                DocumentExporter.printDocument(context, currentDocTitle, com.example.util.RichTextHelper.toPlain(uiState.textFieldValue.text), settings)
            }

            LaunchedEffect(uiState.screen) {
                if (uiState.screen == AppScreen.DOCUMENTS) com.example.data.NoteLock.relockAll()
            }
            fun ifOpen(action: () -> Unit) {
                val id = uiState.activeDocument?.id
                if (id != null && com.example.data.NoteLock.needsUnlock(context, id)) viewModel.notifyMessage("Buka kunci catatan dulu")
                else action()
            }

            LNtypingTheme(
                darkTheme = settings.isDarkAppearance,
                accentColor = settings.accentColor,
                backgroundColor = settings.backgroundColor,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (!uiState.isReady) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(DeskCharcoal),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = settings.accentColor)
                        }
                    } else {
                        AnimatedContent(
                            targetState = uiState.screen,
                            transitionSpec = {
                                (fadeIn(tween(220)) + androidx.compose.animation.scaleIn(tween(220), initialScale = 0.97f)) togetherWith
                                    fadeOut(tween(120))
                            },
                            label = "screen_transition",
                        ) { screen ->
                            // One gate for every way into a note: list, widget, back navigation, share.
                            val gated = when (screen) {
                                AppScreen.EDITOR -> uiState.activeDocument
                                AppScreen.SHARE_STUDIO -> uiState.shareTargetDocument ?: uiState.activeDocument
                                else -> null
                            }
                            if (gated != null && com.example.data.NoteLock.needsUnlock(context, gated.id)) {
                                com.example.ui.components.LockGate(gated.id, gated.title) { viewModel.navigateTo(AppScreen.DOCUMENTS) }
                            } else when (screen) {
                                AppScreen.WELCOME -> {
                                    WelcomeScreen(
                                        settings = settings,
                                        hasExistingDocuments = uiState.hasExistingDocuments,
                                        lastDocumentTitle = uiState.activeDocument?.title,
                                        onCreateNew = { viewModel.startNewDocument() },
                                        onContinueWriting = { viewModel.continueWriting() },
                                        onSelectPreset = { viewModel.applyPreset(it) },
                                    )
                                }
                                AppScreen.EDITOR -> {
                                    EditorScreen(
                                        uiState = uiState,
                                        settings = settings,
                                        onTextChanged = { viewModel.onTextChanged(it) },
                                        onInsertText = { text, back -> viewModel.insertText(text, back) },
                                        onBackspace = { viewModel.deleteBackward() },
                                        onUndo = { viewModel.undo() },
                                        onRedo = { viewModel.redo() },
                                        onSelectAll = { viewModel.selectAll() },
                                        onSaveNow = { viewModel.saveNow() },
                                        onRenameDocument = { newTitle ->
                                            uiState.activeDocument?.let { viewModel.renameDocument(it.id, newTitle) }
                                        },
                                        onInlineTitleChange = { newTitle ->
                                            uiState.activeDocument?.let { viewModel.updateInlineTitle(it.id, newTitle) }
                                        },
                                        onToggleFavorite = {
                                            uiState.activeDocument?.let { viewModel.toggleFavorite(it.id, it.isFavorite) }
                                        },
                                        onSaveSelectedQuote = { snippet ->
                                            viewModel.saveFavoriteQuote(snippet)
                                        },
                                        onOpenDocuments = { viewModel.navigateTo(AppScreen.DOCUMENTS) },
                                        onOpenShareStudio = { selectedText ->
                                            viewModel.openShareStudio(selectedText = selectedText)
                                        },
                                        onOpenWidgetStudio = { viewModel.navigateTo(AppScreen.WIDGET_STUDIO) },
                                        onCreateNewDocument = { viewModel.startNewDocument() },
                                        onOpenSettings = { viewModel.setSettingsSheetVisible(true) },
                                        onToggleTheme = { viewModel.toggleDarkLightAppearance() },
                                        onToggleSpotlight = {
                                            viewModel.updateSettings { it.copy(spotlightEnabled = !it.spotlightEnabled) }
                                        },
                                        onToggleCarriage = {
                                            viewModel.updateSettings { it.copy(carriageEnabled = !it.carriageEnabled) }
                                        },
                                        onToggleVirtualKeyboard = {
                                            viewModel.updateSettings { it.copy(showVirtualKeyboard = !it.showVirtualKeyboard) }
                                        },
                                        onAdjustFontSize = { delta ->
                                            viewModel.updateSettings {
                                                it.copy(fontSizeSp = (it.fontSizeSp + delta).coerceIn(13f, 26f))
                                            }
                                        },
                                        onTextAlignmentChange = { align ->
                                            viewModel.updateSettings { it.copy(textAlignment = align) }
                                        },
                                        onTitleStyleChange = { style ->
                                            uiState.activeDocument?.let { viewModel.updateTitleStyle(it.id, style) }
                                        },
                                        onTitleAlignmentChange = { align ->
                                            viewModel.updateSettings { it.copy(titleAlignment = align) }
                                        },
                                        onExportTxt = { exportTxtLauncher.launch(DocumentExporter.sanitizeFilename(currentDocTitle, "txt")) },
                                        onExportMarkdown = { exportMdLauncher.launch(DocumentExporter.sanitizeFilename(currentDocTitle, "md")) },
                                        onExportPdf = { exportPdfLauncher.launch(DocumentExporter.sanitizeFilename(currentDocTitle, "pdf")) },
                                        onImportTxt = { importTxtLauncher.launch(arrayOf("*/*")) },
                                        onCopyEntireDocument = { copyFullDocument() },
                                        onPrintDocument = { triggerPrint() },
                                        onNotify = { viewModel.notifyMessage(it) },
                                    )
                                }
                                AppScreen.DOCUMENTS -> {
                                    DocumentsScreen(
                                        documents = documents,
                                        activeDocumentId = uiState.activeDocument?.id,
                                        searchQuery = uiState.searchQuery,
                                        settings = settings,
                                        onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                        onBack = { viewModel.navigateTo(AppScreen.EDITOR) },
                                        onCreateNew = { viewModel.startNewDocument() },
                                        onImportTxt = { importTxtLauncher.launch(arrayOf("*/*")) },
                                        onOpenWidgets = { viewModel.navigateTo(AppScreen.WIDGET_STUDIO) },
                                        onOpenDocument = { viewModel.openDocument(it) },
                                        onShareDocument = { doc -> viewModel.openShareStudio(targetDoc = doc) },
                                        onToggleFavorite = { doc -> viewModel.toggleFavorite(doc.id, doc.isFavorite) },
                                        onRenameDocument = { id, title -> viewModel.renameDocument(id, title) },
                                        onDeleteDocument = { id -> viewModel.deleteDocument(id) },
                                    )
                                }
                                AppScreen.SHARE_STUDIO -> {
                                    ShareStudioScreen(
                                        document = uiState.shareTargetDocument ?: uiState.activeDocument,
                                        initialSelectedText = uiState.shareSelectedText,
                                        settings = settings,
                                        onBack = { viewModel.navigateTo(AppScreen.EDITOR) },
                                        onSaveQuote = { text, author, srcId, srcTitle ->
                                            viewModel.saveFavoriteQuote(text, author, srcId, srcTitle)
                                        },
                                        onNotify = { viewModel.notifyMessage(it) },
                                    )
                                }
                                AppScreen.WIDGET_STUDIO -> {
                                    WidgetStudioScreen(
                                        settings = settings,
                                        onBack = { viewModel.navigateTo(AppScreen.EDITOR) },
                                        onNotify = { viewModel.notifyMessage(it) },
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.showSettingsSheet) {
                        SettingsSheet(
                            settings = settings,
                            onDismiss = { viewModel.setSettingsSheetVisible(false) },
                            onApplyPreset = { viewModel.applyPreset(it) },
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onTestSound = { viewModel.soundEngine.playReturnBell() },
                            onOpenShareStudio = { viewModel.openShareStudio() },
                            onOpenWidgetStudio = { viewModel.navigateTo(AppScreen.WIDGET_STUDIO) },
                            onExportTxt = { ifOpen { exportTxtLauncher.launch(DocumentExporter.sanitizeFilename(currentDocTitle, "txt")) } },
                            onExportMarkdown = { ifOpen { exportMdLauncher.launch(DocumentExporter.sanitizeFilename(currentDocTitle, "md")) } },
                            onExportPdf = { ifOpen { exportPdfLauncher.launch(DocumentExporter.sanitizeFilename(currentDocTitle, "pdf")) } },
                            onImportTxt = { importTxtLauncher.launch(arrayOf("*/*")) },
                            onCopyDocument = { ifOpen { copyFullDocument() } },
                            onPrintDocument = { ifOpen { triggerPrint() } },
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 86.dp),
                    )
                }
            }
        }
    }

    private var leftAt = 0L

    override fun onStop() {
        super.onStop()
        leftAt = android.os.SystemClock.elapsedRealtime()
    }

    // Locked notes close again after a minute away; short trips to a file picker do not count.
    override fun onStart() {
        super.onStart()
        if (leftAt > 0 && android.os.SystemClock.elapsedRealtime() - leftAt > 60_000) com.example.data.NoteLock.relockAll()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra(LNtypingWidgetActions.EXTRA_ACTION_TYPE)) {
            pendingWidgetIntent.value = intent
        }
    }
}
