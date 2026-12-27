package com.example.ui

import android.app.Application
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.TypewriterSoundEngine
import com.example.data.AppDatabase
import com.example.data.DocumentEntity
import com.example.data.DocumentRepository
import com.example.data.QuoteEntity
import com.example.data.SettingsRepository
import com.example.data.WidgetPreferences
import com.example.data.WidgetPreferencesRepository
import com.example.model.TypewriterPreset
import com.example.model.TypewriterSettings
import com.example.util.NetworkStatusMonitor
import com.example.util.RichTextHelper
import com.example.util.TextStats
import com.example.util.UndoRedoHistory
import com.example.widget.WidgetSyncHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    WELCOME,
    EDITOR,
    DOCUMENTS,
    SHARE_STUDIO,
    WIDGET_STUDIO,
}

enum class SaveStatus {
    SAVED,
    SAVING,
    OFFLINE,
}

data class EditorUiState(
    val isReady: Boolean = false,
    val screen: AppScreen = AppScreen.WELCOME,
    val activeDocument: DocumentEntity? = null,
    val shareTargetDocument: DocumentEntity? = null,
    val shareSelectedText: String = "",
    val textFieldValue: TextFieldValue = TextFieldValue(""),
    val saveStatus: SaveStatus = SaveStatus.SAVED,
    val isOnline: Boolean = true,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val stats: TextStats = TextStats.compute(""),
    val keystrokePulse: Long = 0L,
    val lastKeyWasReturn: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val searchQuery: String = "",
    val hasExistingDocuments: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TypewriterViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val documentRepository = DocumentRepository(database.documentDao(), database.quoteDao())
    private val settingsRepository = SettingsRepository(application)
    private val widgetPrefsRepository = WidgetPreferencesRepository(application)
    private val networkMonitor = NetworkStatusMonitor(application)
    val soundEngine = TypewriterSoundEngine()

    private val undoHistory = UndoRedoHistory()
    private var autosaveJob: Job? = null
    private var titleAutosaveJob: Job? = null
    private var pendingTitleToSave: Pair<Long, String>? = null

    private val _settings = MutableStateFlow(TypewriterSettings())
    val settings: StateFlow<TypewriterSettings> = _settings.asStateFlow()

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")

    val documents: StateFlow<List<DocumentEntity>> = _searchQuery
        .flatMapLatest { q -> documentRepository.searchDocuments(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quotes: StateFlow<List<QuoteEntity>> = documentRepository.allQuotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val widgetPreferences: StateFlow<WidgetPreferences> = widgetPrefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WidgetPreferences())

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            val loadedSettings = settingsRepository.settingsFlow.first()
            _settings.value = loadedSettings

            val docCount = documentRepository.count()
            val lastDoc = if (loadedSettings.lastDocumentId > 0L) {
                documentRepository.getById(loadedSettings.lastDocumentId)
            } else null
            val resolvedDoc = lastDoc ?: documentRepository.getMostRecent()

            if (loadedSettings.hasCompletedWelcome) {
                val active = resolvedDoc ?: documentRepository.createDocument("Untitled Draft", "")
                if (active.id != loadedSettings.lastDocumentId) {
                    updateSettings { it.copy(lastDocumentId = active.id) }
                }
                setActiveDocument(active, navigateToEditor = false)
                _uiState.value = _uiState.value.copy(screen = AppScreen.DOCUMENTS)
            } else {
                _uiState.value = _uiState.value.copy(
                    isReady = true,
                    screen = AppScreen.WELCOME,
                    activeDocument = resolvedDoc,
                    hasExistingDocuments = docCount > 0,
                )
            }
        }

        // Observe connectivity for accurate Offline badge
        viewModelScope.launch {
            combine(networkMonitor.isOnline, _uiState) { online, state ->
                online to state.saveStatus
            }.collect { (online, status) ->
                val newStatus = if (!online && status != SaveStatus.SAVING) {
                    SaveStatus.OFFLINE
                } else if (online && status == SaveStatus.OFFLINE) {
                    SaveStatus.SAVED
                } else {
                    status
                }
                if (_uiState.value.isOnline != online || _uiState.value.saveStatus != newStatus) {
                    _uiState.value = _uiState.value.copy(
                        isOnline = online,
                        saveStatus = newStatus,
                    )
                }
            }
        }

        // Keep hasExistingDocuments live
        viewModelScope.launch {
            documentRepository.allDocuments.collect { docs ->
                _uiState.value = _uiState.value.copy(hasExistingDocuments = docs.isNotEmpty())
            }
        }
    }

    private fun setActiveDocument(doc: DocumentEntity, navigateToEditor: Boolean = true) {
        val textValue = TextFieldValue(
            text = doc.content,
            selection = TextRange(doc.content.length),
        )
        undoHistory.reset(doc.content, doc.content.length)
        _uiState.value = _uiState.value.copy(
            isReady = true,
            screen = if (navigateToEditor) AppScreen.EDITOR else _uiState.value.screen,
            activeDocument = doc,
            textFieldValue = textValue,
            stats = TextStats.compute(doc.content),
            canUndo = false,
            canRedo = false,
            saveStatus = if (_uiState.value.isOnline) SaveStatus.SAVED else SaveStatus.OFFLINE,
        )
    }

    /** Handles deep link launches from native Android Home Screen Widgets. */
    fun handleWidgetDeepLink(actionType: String?, documentId: Long) {
        when (actionType) {
            com.example.widget.LNtypingWidgetActions.ACTION_QUICK_WRITE -> startNewDocument()
            com.example.widget.LNtypingWidgetActions.ACTION_OPEN_DOCUMENT -> {
                if (documentId > 0L) {
                    viewModelScope.launch {
                        val doc = documentRepository.getById(documentId)
                        if (doc != null) {
                            updateSettings { it.copy(hasCompletedWelcome = true, lastDocumentId = doc.id) }
                            setActiveDocument(doc, navigateToEditor = true)
                        } else {
                            continueWriting()
                        }
                    }
                } else {
                    continueWriting()
                }
            }
        }
    }

    fun startNewDocument(initialTitle: String = "Untitled Draft", initialContent: String = "") {
        viewModelScope.launch {
            flushPendingSave()
            val newDoc = documentRepository.createDocument(initialTitle, initialContent)
            updateSettings { it.copy(hasCompletedWelcome = true, lastDocumentId = newDoc.id) }
            setActiveDocument(newDoc, navigateToEditor = true)
            refreshWidgets()
            _snackbarEvents.tryEmit("New draft ready")
        }
    }

    fun continueWriting() {
        viewModelScope.launch {
            val current = _uiState.value.activeDocument ?: documentRepository.getMostRecent()
                ?: documentRepository.createDocument("Untitled Draft", "")
            updateSettings { it.copy(hasCompletedWelcome = true, lastDocumentId = current.id) }
            setActiveDocument(current, navigateToEditor = true)
        }
    }

    fun openDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            flushPendingSave()
            val latest = documentRepository.getById(doc.id) ?: doc
            updateSettings { it.copy(hasCompletedWelcome = true, lastDocumentId = latest.id) }
            setActiveDocument(latest, navigateToEditor = true)
        }
    }

    fun openShareStudio(selectedText: String = "", targetDoc: DocumentEntity? = null) {
        viewModelScope.launch {
            flushPendingSave()
            val active = targetDoc ?: _uiState.value.activeDocument
            val docWithLatestText = if (targetDoc == null && active != null) {
                active.copy(content = _uiState.value.textFieldValue.text)
            } else active
            _uiState.value = _uiState.value.copy(
                shareTargetDocument = docWithLatestText,
                shareSelectedText = selectedText,
                screen = AppScreen.SHARE_STUDIO,
            )
        }
    }

    fun navigateTo(screen: AppScreen) {
        if (screen != AppScreen.EDITOR) {
            viewModelScope.launch { flushPendingSave() }
        }
        _uiState.value = _uiState.value.copy(screen = screen)
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _uiState.value = _uiState.value.copy(showSettingsSheet = visible)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun onTextChanged(incoming: TextFieldValue, playSound: Boolean = true) {
        val oldValue = _uiState.value.textFieldValue
        val newValue = RichTextHelper.adjustEdit(oldValue, incoming)
        val textChanged = oldValue.text != newValue.text
        var wasReturn = false

        if (textChanged && playSound && _settings.value.typingSoundEnabled) {
            val delta = newValue.text.length - oldValue.text.length
            when {
                delta < 0 -> soundEngine.playBackspace()
                delta == 1 -> {
                    val insertedIdx = (newValue.selection.start - 1).coerceIn(0, newValue.text.lastIndex)
                    when (newValue.text.getOrNull(insertedIdx)) {
                        '\n' -> {
                            wasReturn = true
                            soundEngine.playReturnBell()
                        }
                        ' ' -> soundEngine.playSpace()
                        else -> soundEngine.playKey()
                    }
                }
                else -> soundEngine.playKey()
            }
        }

        if (textChanged) {
            undoHistory.record(newValue.text, newValue.selection.start)
        }

        val nextPulse = if (textChanged) _uiState.value.keystrokePulse + 1 else _uiState.value.keystrokePulse
        _uiState.value = _uiState.value.copy(
            textFieldValue = newValue,
            stats = if (textChanged) TextStats.compute(newValue.text) else _uiState.value.stats,
            canUndo = undoHistory.canUndo,
            canRedo = undoHistory.canRedo,
            keystrokePulse = nextPulse,
            lastKeyWasReturn = wasReturn,
            saveStatus = if (textChanged) SaveStatus.SAVING else _uiState.value.saveStatus,
        )

        if (textChanged) {
            scheduleAutosave(newValue.text)
        }
    }

    fun insertText(insertion: String, moveCursorBack: Int = 0) {
        val current = _uiState.value.textFieldValue
        val start = current.selection.min.coerceIn(0, current.text.length)
        val end = current.selection.max.coerceIn(0, current.text.length)
        val newText = current.text.replaceRange(start, end, insertion)
        val newCursor = (start + insertion.length - moveCursorBack).coerceIn(0, newText.length)
        onTextChanged(TextFieldValue(newText, TextRange(newCursor)), playSound = true)
    }

    fun deleteBackward() {
        val current = _uiState.value.textFieldValue
        val start = current.selection.min.coerceIn(0, current.text.length)
        val end = current.selection.max.coerceIn(0, current.text.length)
        if (start != end) {
            val newText = current.text.removeRange(start, end)
            onTextChanged(TextFieldValue(newText, TextRange(start)), playSound = true)
        } else if (start > 0) {
            val newText = current.text.removeRange(start - 1, start)
            onTextChanged(TextFieldValue(newText, TextRange(start - 1)), playSound = true)
        }
    }

    fun selectAll() {
        val text = _uiState.value.textFieldValue.text
        _uiState.value = _uiState.value.copy(
            textFieldValue = TextFieldValue(text, TextRange(0, text.length)),
        )
    }

    fun undo() {
        val snapshot = undoHistory.undo() ?: return
        val newValue = TextFieldValue(
            text = snapshot.first,
            selection = TextRange(snapshot.second.coerceIn(0, snapshot.first.length)),
        )
        _uiState.value = _uiState.value.copy(
            textFieldValue = newValue,
            stats = TextStats.compute(snapshot.first),
            canUndo = undoHistory.canUndo,
            canRedo = undoHistory.canRedo,
            saveStatus = SaveStatus.SAVING,
        )
        scheduleAutosave(snapshot.first)
    }

    fun redo() {
        val snapshot = undoHistory.redo() ?: return
        val newValue = TextFieldValue(
            text = snapshot.first,
            selection = TextRange(snapshot.second.coerceIn(0, snapshot.first.length)),
        )
        _uiState.value = _uiState.value.copy(
            textFieldValue = newValue,
            stats = TextStats.compute(snapshot.first),
            canUndo = undoHistory.canUndo,
            canRedo = undoHistory.canRedo,
            saveStatus = SaveStatus.SAVING,
        )
        scheduleAutosave(snapshot.first)
    }

    private fun scheduleAutosave(latestContent: String) {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(500L)
            persistContent(latestContent)
        }
    }

    suspend fun flushPendingSave() {
        autosaveJob?.cancel()
        autosaveJob = null
        titleAutosaveJob?.cancel()
        titleAutosaveJob = null
        pendingTitleToSave?.let { (docId, rawTitle) ->
            pendingTitleToSave = null
            persistTitle(docId, rawTitle)
        }
        persistContent(_uiState.value.textFieldValue.text)
    }

    private suspend fun persistTitle(documentId: Long, rawTitle: String) {
        val cleanTitle = rawTitle.trim().ifBlank { "Untitled Draft" }
        documentRepository.renameDocument(documentId, cleanTitle)
        refreshWidgets()
    }

    private suspend fun persistContent(content: String) {
        val currentDoc = _uiState.value.activeDocument ?: return
        if (currentDoc.content == content) {
            _uiState.value = _uiState.value.copy(
                saveStatus = if (_uiState.value.isOnline) SaveStatus.SAVED else SaveStatus.OFFLINE,
            )
            return
        }
        val stats = TextStats.compute(content)
        val updated = currentDoc.copy(
            content = content,
            updatedAt = System.currentTimeMillis(),
            wordCount = stats.words,
            charCount = stats.characters,
        )
        documentRepository.saveDocument(updated)
        _uiState.value = _uiState.value.copy(
            activeDocument = updated,
            saveStatus = if (_uiState.value.isOnline) SaveStatus.SAVED else SaveStatus.OFFLINE,
        )
        refreshWidgets()
    }

    fun saveNow() {
        viewModelScope.launch {
            flushPendingSave()
            _snackbarEvents.tryEmit("Saved locally")
        }
    }

    fun renameDocument(documentId: Long, newTitle: String) {
        val trimmed = newTitle.trim().ifBlank { "Untitled Draft" }
        titleAutosaveJob?.cancel()
        pendingTitleToSave = null
        viewModelScope.launch {
            documentRepository.renameDocument(documentId, trimmed)
            val active = _uiState.value.activeDocument
            if (active != null && active.id == documentId) {
                _uiState.value = _uiState.value.copy(
                    activeDocument = active.copy(title = trimmed, updatedAt = System.currentTimeMillis()),
                )
            }
            refreshWidgets()
            _snackbarEvents.tryEmit("Renamed to \"$trimmed\"")
        }
    }

    /** Updates active document title live as the user edits it inline on the writing paper. */
    fun updateInlineTitle(documentId: Long, newTitle: String) {
        val sanitized = newTitle.replace("\n", " ").replace("\r", "")
        val active = _uiState.value.activeDocument
        if (active != null && active.id == documentId) {
            _uiState.value = _uiState.value.copy(
                activeDocument = active.copy(title = sanitized, updatedAt = System.currentTimeMillis()),
                saveStatus = SaveStatus.SAVING,
            )
        }
        pendingTitleToSave = documentId to sanitized
        titleAutosaveJob?.cancel()
        titleAutosaveJob = viewModelScope.launch {
            delay(450L)
            val target = pendingTitleToSave ?: return@launch
            pendingTitleToSave = null
            persistTitle(target.first, target.second)
            _uiState.value = _uiState.value.copy(
                saveStatus = if (_uiState.value.isOnline) SaveStatus.SAVED else SaveStatus.OFFLINE,
            )
        }
    }

    fun toggleFavorite(documentId: Long, currentlyFavorite: Boolean) {
        val next = !currentlyFavorite
        viewModelScope.launch {
            documentRepository.setFavorite(documentId, next)
            val active = _uiState.value.activeDocument
            if (active != null && active.id == documentId) {
                _uiState.value = _uiState.value.copy(activeDocument = active.copy(isFavorite = next))
            }
            _snackbarEvents.tryEmit(if (next) "Added to favorites" else "Removed from favorites")
        }
    }

    fun saveFavoriteQuote(text: String, author: String = "", sourceDocId: Long? = null, sourceTitle: String = "") {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            documentRepository.saveQuote(
                text = clean,
                author = author.ifBlank { _settings.value.defaultAuthorName },
                sourceDocumentId = sourceDocId ?: _uiState.value.activeDocument?.id,
                sourceTitle = sourceTitle.ifBlank { _uiState.value.activeDocument?.title ?: "" },
                isFavorite = true,
            )
            refreshWidgets()
            _snackbarEvents.tryEmit("Saved to favorite quotes & synced widgets")
        }
    }

    fun deleteDocument(documentId: Long) {
        viewModelScope.launch {
            val wasActive = _uiState.value.activeDocument?.id == documentId
            documentRepository.deleteDocument(documentId)
            if (wasActive) {
                val next = documentRepository.getMostRecent()
                    ?: documentRepository.createDocument("Untitled Draft", "")
                updateSettings { it.copy(lastDocumentId = next.id) }
                setActiveDocument(next, navigateToEditor = false)
            }
            refreshWidgets()
            _snackbarEvents.tryEmit("Document deleted")
        }
    }

    fun importDocument(title: String, content: String) {
        viewModelScope.launch {
            flushPendingSave()
            val imported = documentRepository.createDocument(title, content)
            updateSettings { it.copy(hasCompletedWelcome = true, lastDocumentId = imported.id) }
            setActiveDocument(imported, navigateToEditor = true)
            refreshWidgets()
            _snackbarEvents.tryEmit("Imported \"$title\"")
        }
    }

    fun saveWidgetPreferences(prefs: WidgetPreferences) {
        viewModelScope.launch {
            widgetPrefsRepository.save(prefs)
            refreshWidgets()
        }
    }

    fun refreshWidgets() {
        WidgetSyncHelper.refreshAll(getApplication())
    }

    fun notifyMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun applyPreset(preset: TypewriterPreset) {
        updateSettings { it.withPreset(preset) }
    }

    fun toggleDarkLightAppearance() {
        val current = _settings.value
        val targetPreset = if (current.isPaperDark) {
            TypewriterPreset.SOFT_CREAM
        } else {
            TypewriterPreset.MIDNIGHT_TYPEWRITER
        }
        applyPreset(targetPreset)
    }

    fun updateSettings(transform: (TypewriterSettings) -> TypewriterSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        viewModelScope.launch {
            settingsRepository.saveSettings(updated)
        }
    }
}
