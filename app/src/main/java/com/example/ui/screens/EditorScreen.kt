@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.unit.TextUnit
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.Image
import com.example.ui.components.TitleStyleSheet
import com.example.model.TypewriterFont
import com.example.model.TitleStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.material.icons.filled.FormatClear
import androidx.compose.material.icons.filled.Close
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.Density
import com.example.ui.components.AttachmentVisual
import com.example.ui.components.ContextBar
import com.example.ui.components.EditorTool
import com.example.ui.components.FloatingImages
import com.example.ui.components.ToolGroups
import com.example.ui.components.ToolButton
import androidx.compose.animation.animateContentSize
import com.example.ui.components.imageSlots
import com.example.ui.components.rememberImageRatios
import com.example.util.RichAttachment
import kotlinx.coroutines.delay
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbIncandescent
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.WbIncandescent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.EditorTextAlignment
import com.example.model.TypewriterSettings
import com.example.ui.EditorUiState
import com.example.ui.SaveStatus
import com.example.ui.components.EmbeddedLinksRow
import com.example.ui.components.IconSymbolPickerSheet
import com.example.ui.components.InsertLinkDialog
import com.example.ui.components.MechanicalCarriageRail
import com.example.ui.components.VirtualTypewriterKeyboard
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SaveGreen
import com.example.ui.theme.WarningAmber
import com.example.util.MediaStorageHelper
import com.example.util.RichTextHelper
import kotlinx.coroutines.launch

@Composable
fun EditorScreen(
    uiState: EditorUiState,
    settings: TypewriterSettings,
    onTextChanged: (TextFieldValue) -> Unit,
    onInsertText: (String, Int) -> Unit,
    onBackspace: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSelectAll: () -> Unit,
    onSaveNow: () -> Unit,
    onRenameDocument: (String) -> Unit,
    onInlineTitleChange: (String) -> Unit,
    onTitleStyleChange: (TitleStyle) -> Unit,
    onToggleFavorite: () -> Unit,
    onSaveSelectedQuote: (String) -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenShareStudio: (String) -> Unit,
    onOpenWidgetStudio: () -> Unit,
    onCreateNewDocument: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSpotlight: () -> Unit,
    onToggleCarriage: () -> Unit,
    onToggleVirtualKeyboard: () -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onTextAlignmentChange: (EditorTextAlignment) -> Unit,
    onTitleAlignmentChange: (EditorTextAlignment) -> Unit,
    onExportTxt: () -> Unit,
    onExportMarkdown: () -> Unit,
    onExportPdf: () -> Unit,
    onImportTxt: () -> Unit,
    onCopyEntireDocument: () -> Unit,
    onPrintDocument: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val focusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    // A document with text opens for reading; a double tap starts editing.
    var editing by remember(uiState.activeDocument?.id) { mutableStateOf(uiState.textFieldValue.text.isEmpty()) }
    LaunchedEffect(uiState.activeDocument?.id) { scrollState.scrollTo(0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showInsertLinkDialog by remember { mutableStateOf(false) }
    var showIconPickerSheet by remember { mutableStateOf(false) }
    var showTitleSheet by remember(uiState.activeDocument?.id) { mutableStateOf(false) }

    var selectedImage by remember(uiState.activeDocument?.id) { mutableStateOf(-1) }
    var viewingImage by remember { mutableStateOf<RichAttachment?>(null) }
    var textHeightPx by remember { mutableFloatStateOf(0f) }
    var caretVisible by remember { mutableStateOf(true) }

    // Screen positions used to keep the carriage under the text.
    var viewportTopPx by remember { mutableFloatStateOf(0f) }
    var bodyTopPx by remember { mutableFloatStateOf(0f) }
    var bodyLeftPx by remember { mutableFloatStateOf(0f) }
    var quickBarOpen by remember { mutableStateOf(true) }
    var formatBarOpen by remember { mutableStateOf(false) }
    // The quick bar folds away once typing starts.
    LaunchedEffect(uiState.keystrokePulse) {
        if (uiState.keystrokePulse > 0L) quickBarOpen = false
    }
    // Lamp flare on every keystroke.
    val lampPulse = remember { Animatable(0f) }
    LaunchedEffect(uiState.keystrokePulse) {
        if (uiState.keystrokePulse > 0L && settings.typewriterAnimationEnabled) {
            lampPulse.snapTo(1f)
            lampPulse.animateTo(0f, tween(420))
        }
    }

    // Search inside the open document; matches blink yellow for two seconds.
    var searchText by remember(uiState.activeDocument?.id) { mutableStateOf<String?>(null) }
    var matches by remember(uiState.activeDocument?.id) { mutableStateOf(listOf<Int>()) }
    var matchAt by remember { mutableIntStateOf(0) }
    var matchLength by remember { mutableIntStateOf(0) }
    var blinkRun by remember { mutableIntStateOf(0) }
    var blinkOn by remember { mutableStateOf(false) }
    var titleMatch by remember { mutableStateOf(false) }
    LaunchedEffect(blinkRun) {
        if (blinkRun > 0) repeat(8) { blinkOn = it % 2 == 0; delay(250) }
        blinkOn = false
    }

    // Back returns to the document library instead of leaving the app.
    BackHandler {
        when {
            searchText != null -> { searchText = null; blinkOn = false }
            selectedImage >= 0 -> selectedImage = -1
            formatBarOpen -> formatBarOpen = false
            else -> onOpenDocuments()
        }
    }
    // Focus the page on open so the blinking cursor is visible right away.
    LaunchedEffect(uiState.activeDocument?.id) {
        delay(300)
        if (editing) runCatching { focusRequester.requestFocus() }
    }
    LaunchedEffect(settings.showVirtualKeyboard, uiState.textFieldValue.selection) {
        caretVisible = true
        while (settings.showVirtualKeyboard) {
            delay(530)
            caretVisible = !caretVisible
        }
    }

    var wasReading by remember(uiState.activeDocument?.id) { mutableStateOf(!editing) }
    LaunchedEffect(editing) {
        if (editing && wasReading) {
            wasReading = false
            focusRequester.requestFocus()
            if (!settings.showVirtualKeyboard) keyboardController?.show()
        }
    }

    // Zero-permission Photo Picker for images and animated GIFs
    val pickMediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = MediaStorageHelper.copyPickedMediaToInternalStorage(context, uri)
                res.fold(
                    onSuccess = { (label, savedPath) ->
                        val next = RichTextHelper.insertAttachmentToken(uiState.textFieldValue, label, savedPath)
                        onTextChanged(next)
                        onNotify(if (label == "GIF") "GIF inserted" else "Image inserted")
                    },
                    onFailure = { onNotify("Could not attach media: ${it.message}") },
                )
            }
        }
    }
    val activeDocId = uiState.activeDocument?.id
    val activeDocTitle = uiState.activeDocument?.title ?: ""
    val titleStyle = TitleStyle.decode(uiState.activeDocument?.titleStyle.orEmpty())

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var viewportHeightPx by remember { mutableFloatStateOf(600f) }
    var writingAreaWidthPx by remember { mutableFloatStateOf(600f) }

    // Real cursor coordinates feeding both the golden spotlight AND mechanical carriage
    var targetCursorX by remember { mutableFloatStateOf(40f) }
    var targetCursorY by remember { mutableFloatStateOf(100f) }
    val animatedCursorX by animateFloatAsState(
        targetValue = targetCursorX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.86f),
        label = "spotlight_x",
    )
    val animatedCursorY by animateFloatAsState(
        targetValue = targetCursorY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.86f),
        label = "spotlight_y",
    )

    // Subtle carriage keystroke micro-animation
    val impactOffsetY = remember { Animatable(0f) }
    LaunchedEffect(uiState.keystrokePulse) {
        if (uiState.keystrokePulse > 0L && settings.typewriterAnimationEnabled) {
            val impulse = if (uiState.lastKeyWasReturn) 4.2f else 1.2f
            impactOffsetY.snapTo(impulse)
            impactOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    stiffness = if (uiState.lastKeyWasReturn) Spring.StiffnessMediumLow else Spring.StiffnessHigh,
                    dampingRatio = 0.68f,
                ),
            )
        }
    }

    // Track real caret offset from TextLayoutResult and center active line smoothly
    LaunchedEffect(
        uiState.textFieldValue.selection,
        uiState.textFieldValue.text,
        textLayoutResult,
        settings.autoCenterLineEnabled,
        settings.textAlignment,
        writingAreaWidthPx,
    ) {
        val alignedFallbackX = when (settings.textAlignment) {
            EditorTextAlignment.LEFT -> 0f
            EditorTextAlignment.CENTER -> writingAreaWidthPx * 0.5f
            EditorTextAlignment.RIGHT -> writingAreaWidthPx
        }
        val layout = textLayoutResult
        if (layout == null) {
            targetCursorX = alignedFallbackX
            return@LaunchedEffect
        }
        val maxOffset = layout.layoutInput.text.length
        val caretOffset = RichTextHelper.visibleOffset(
            uiState.textFieldValue.text,
            uiState.textFieldValue.selection.end,
        ).coerceIn(0, maxOffset)
        val cursorRect = runCatching { layout.getCursorRect(caretOffset) }.getOrNull()
        if (cursorRect == null) {
            targetCursorX = alignedFallbackX
            return@LaunchedEffect
        }
        targetCursorX = if (uiState.textFieldValue.text.isEmpty()) alignedFallbackX else cursorRect.center.x
        targetCursorY = cursorRect.center.y

        if (editing && settings.autoCenterLineEnabled && viewportHeightPx > 100f) {
            val lineY = bodyTopPx - viewportTopPx + cursorRect.center.y
            val desiredLinePos = viewportHeightPx * 0.42f
            val targetScroll = (scrollState.value + lineY - desiredLinePos)
                .toInt()
                .coerceIn(0, scrollState.maxValue)
            if (kotlin.math.abs(scrollState.value - targetScroll) > 14) {
                scrollState.animateScrollTo(targetScroll, tween(210))
            }
        }
    }

    suspend fun showMatch(number: Int) {
        val layout = textLayoutResult ?: return
        val from = matches.getOrNull(number) ?: return
        matchAt = number
        blinkRun++
        val line = layout.getBoundingBox(from.coerceAtMost(layout.layoutInput.text.length - 1)).top
        val target = scrollState.value + bodyTopPx - viewportTopPx + line - viewportHeightPx * 0.3f
        scrollState.animateScrollTo(target.toInt().coerceIn(0, scrollState.maxValue))
    }
    LaunchedEffect(searchText) {
        val wanted = searchText?.trim().orEmpty()
        matches = emptyList()
        titleMatch = false
        if (wanted.isEmpty()) return@LaunchedEffect
        delay(350)
        // Searches the text as shown, without the formatting tokens.
        val shown = textLayoutResult?.layoutInput?.text?.text.orEmpty()
        matches = generateSequence(shown.indexOf(wanted, 0, true).takeIf { it >= 0 }) { from ->
            shown.indexOf(wanted, from + wanted.length, true).takeIf { it >= 0 }
        }.toList()
        matchLength = wanted.length
        titleMatch = activeDocTitle.contains(wanted, true)
        if (titleMatch) { matchAt = 0; blinkRun++; scrollState.animateScrollTo(0) }
        else showMatch(0)
    }

    // Hide soft IME automatically when custom virtual typewriter keyboard is active
    LaunchedEffect(settings.showVirtualKeyboard) {
        if (settings.showVirtualKeyboard) {
            keyboardController?.hide()
        }
    }

    val paperBg by animateColorAsState(settings.paperColor, tween(320), label = "paper_bg")
    val deskBg by animateColorAsState(settings.backgroundColor, tween(320), label = "desk_bg")
    val inkColor by animateColorAsState(settings.inkColor, tween(320), label = "ink_color")
    val spotlightTint by animateColorAsState(settings.spotlightTintColor, tween(260), label = "spotlight_tint")
    val onDeskColor = if (settings.isPaperDark) Color(0xFFEDE6D6) else Color(0xFF231F1A)
    val onDeskMuted = onDeskColor.copy(alpha = 0.62f)
    val fontFamily = remember(settings.fontFamily) { settings.fontFamily.toFontFamily() }

    val paperGrainPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_paper_grain)
    } else null

    val docTitle = uiState.activeDocument?.title ?: stringResource(R.string.untitled_document)
    val isFavorite = uiState.activeDocument?.isFavorite == true
    val selectedSnippet = remember(uiState.textFieldValue) {
        val sel = uiState.textFieldValue.selection
        if (!sel.collapsed && sel.min < sel.max && sel.max <= uiState.textFieldValue.text.length) {
            uiState.textFieldValue.text.substring(sel.min, sel.max).trim()
        } else ""
    }

    val carriageProgressX = if (writingAreaWidthPx > 40f) {
        (targetCursorX / writingAreaWidthPx).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(paperBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
            .navigationBarsPadding()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown && keyEvent.isCtrlPressed) {
                    when {
                        keyEvent.key == Key.S -> { onSaveNow(); true }
                        keyEvent.key == Key.Z && keyEvent.isShiftPressed -> { onRedo(); true }
                        keyEvent.key == Key.Z -> { onUndo(); true }
                        keyEvent.key == Key.Y -> { onRedo(); true }
                        keyEvent.key == Key.A -> { onSelectAll(); true }
                        keyEvent.key == Key.C && uiState.textFieldValue.selection.collapsed -> {
                            onCopyEntireDocument(); true
                        }
                        keyEvent.key == Key.N -> { onCreateNewDocument(); true }
                        keyEvent.key == Key.O -> { onOpenDocuments(); true }
                        keyEvent.key == Key.E -> { onOpenShareStudio(selectedSnippet); true }
                        else -> false
                    }
                } else {
                    false
                }
            },
    ) {
        // Minimalist Floating Top Navigation Bar
        val typed = searchText
        if (typed != null) {
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            fun go(step: Int) {
                if (matches.isNotEmpty()) scope.launch { showMatch((matchAt + step + matches.size) % matches.size) }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).height(48.dp)
                    .clip(CircleShape).background(onDeskColor.copy(alpha = 0.09f))
                    .padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { searchText = null; blinkOn = false }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.ArrowBack, "Tutup pencarian", tint = onDeskColor)
                }
                BasicTextField(
                    value = typed,
                    onValueChange = { searchText = it },
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp).focusRequester(focus),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = onDeskColor),
                    cursorBrush = SolidColor(settings.accentColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide(); go(0) }),
                    decorationBox = { field ->
                        Box {
                            if (typed.isEmpty()) Text("Cari di tulisan", color = onDeskMuted)
                            field()
                        }
                    },
                )
                if (typed.isNotBlank()) Text(
                    if (matches.isNotEmpty()) "${matchAt + 1}/${matches.size}" else if (titleMatch) "judul" else "0",
                    style = MaterialTheme.typography.labelMedium, color = onDeskMuted,
                )
                IconButton(onClick = { go(-1) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.KeyboardArrowUp, "Sebelumnya", tint = onDeskColor)
                }
                IconButton(onClick = { go(1) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.KeyboardArrowDown, "Berikutnya", tint = onDeskColor)
                }
            }
        } else Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onOpenDocuments() }
                        .testTag("nav_documents_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.lntyping_icon),
                        contentDescription = "LNtyping",
                        modifier = Modifier.size(34.dp).clip(CircleShape),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showRenameDialog = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("doc_title_button"),
                ) {
                    Text(
                        text = docTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = onDeskColor,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    SaveStatusIndicator(status = uiState.saveStatus, mutedColor = onDeskMuted)
                }
            }

            // Primary entry actions: Share Studio, Spotlight, Settings, Overflow
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = { searchText = "" },
                    shape = CircleShape,
                    color = settings.accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, settings.accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .padding(end = 2.dp)
                        .testTag("open_search_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Default.Search, "Cari", tint = settings.accentColor, modifier = Modifier.size(16.dp))
                        Text("Cari", style = MaterialTheme.typography.labelMedium, color = settings.accentColor, fontWeight = FontWeight.SemiBold)
                    }
                }

                IconButton(
                    onClick = onToggleSpotlight,
                    modifier = Modifier.testTag("toggle_spotlight_button"),
                ) {
                    Icon(
                        imageVector = if (settings.spotlightEnabled) Icons.Filled.WbIncandescent else Icons.Outlined.WbIncandescent,
                        contentDescription = if (settings.spotlightEnabled) "Disable spotlight" else "Enable spotlight",
                        tint = if (settings.spotlightEnabled) settings.accentColor else onDeskMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = stringResource(R.string.settings),
                        tint = onDeskColor,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("overflow_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More actions",
                            tint = onDeskMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Share Studio") },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = { menuExpanded = false; onOpenShareStudio(selectedSnippet) },
                        )
                        DropdownMenuItem(
                            text = { Text(if (isFavorite) "Remove Favorite" else "Favorite Draft") },
                            leadingIcon = {
                                Icon(
                                    if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = null,
                                )
                            },
                            onClick = { menuExpanded = false; onToggleFavorite() },
                        )
                        if (selectedSnippet.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Save Selection as Quote") },
                                leadingIcon = { Icon(Icons.Default.BookmarkAdd, contentDescription = null) },
                                onClick = { menuExpanded = false; onSaveSelectedQuote(selectedSnippet) },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Android Widgets") },
                            leadingIcon = { Icon(Icons.Default.Widgets, contentDescription = null) },
                            onClick = { menuExpanded = false; onOpenWidgetStudio() },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("New Document") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                            onClick = { menuExpanded = false; onCreateNewDocument() },
                        )
                        DropdownMenuItem(
                            text = { Text("Documents Library") },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                            onClick = { menuExpanded = false; onOpenDocuments() },
                        )
                        DropdownMenuItem(
                            text = { Text(if (settings.isPaperDark) "Light Appearance" else "Dark Appearance") },
                            leadingIcon = {
                                Icon(
                                    if (settings.isPaperDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = null,
                                )
                            },
                            onClick = { menuExpanded = false; onToggleTheme() },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.import_txt)) },
                            leadingIcon = { Icon(Icons.Default.FileUpload, contentDescription = null) },
                            onClick = { menuExpanded = false; onImportTxt() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_txt)) },
                            leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                            onClick = { menuExpanded = false; onExportTxt() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_md)) },
                            leadingIcon = { Icon(Icons.Default.FileDownload, contentDescription = null) },
                            onClick = { menuExpanded = false; onExportMarkdown() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_pdf)) },
                            leadingIcon = { Icon(Icons.Default.FileDownload, contentDescription = null) },
                            onClick = { menuExpanded = false; onExportPdf() },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.copy_document)) },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = { menuExpanded = false; onCopyEntireDocument() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.print_document)) },
                            leadingIcon = { Icon(Icons.Default.Print, contentDescription = null) },
                            onClick = { menuExpanded = false; onPrintDocument() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.settings)) },
                            leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                            onClick = { menuExpanded = false; onOpenSettings() },
                        )
                    }
                }
            }
        }

        // Studio Writing Area (Floating Paper + Mechanical Carriage + Golden Spotlight)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { viewportHeightPx = it.height.toFloat() }
                .onGloballyPositioned { viewportTopPx = it.positionInRoot().y },
            contentAlignment = Alignment.TopCenter,
        ) {
            val isWide = maxWidth >= 700.dp
            val horizontalDeskPadding = 0.dp
            val paperInnerHorizontalPadding = if (isWide) 52.dp else 24.dp
            val topSheetPadding = 0.dp
            val topSpace = 12.dp
            val paperMinHeight = maxHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = horizontalDeskPadding, vertical = topSheetPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Organic Floating Paper Sheet (rounded upper corners, archival grain, warm shadows)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = settings.paperWidthDp.dp)
                        .heightIn(min = paperMinHeight)
                        .graphicsLayer {
                            translationY = impactOffsetY.value
                        }
                        .background(paperBg)
                        .pointerInput(editing) {
                            if (editing) return@pointerInput
                            var lastUp = 0L
                            var lastAt = Offset.Zero
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val second = down.uptimeMillis - lastUp < 300 &&
                                    (down.position - lastAt).getDistance() < 48.dp.toPx()
                                // Swallow the second tap so it does not select a word that typing would replace.
                                if (second) down.consume()
                                val up = waitForUpOrCancellation(PointerEventPass.Initial)
                                if (up != null && up.uptimeMillis - down.uptimeMillis < 250) {
                                    if (second) { up.consume(); editing = true }
                                    lastUp = up.uptimeMillis
                                    lastAt = up.position
                                } else lastUp = 0L
                            }
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (editing) focusRequester.requestFocus()
                            if (editing && !settings.showVirtualKeyboard) {
                                keyboardController?.show()
                            }
                        },
                ) {
                    // Subtle archival cotton paper grain overlay
                    AsyncImage(
                        model = R.drawable.img_paper_grain,
                        contentDescription = null,
                        placeholder = paperGrainPainter,
                        error = paperGrainPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(if (settings.isPaperDark) 0.045f else 0.25f),
                    )

                    // Editor content + dynamic golden cursor-tracking spotlight
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = paperInnerHorizontalPadding,
                                end = paperInnerHorizontalPadding,
                                top = topSpace,
                                bottom = if (settings.autoCenterLineEnabled) 280.dp else 96.dp,
                            ),
                    ) {
                        val images = remember(uiState.textFieldValue.text) {
                            RichTextHelper.extractAttachments(uiState.textFieldValue.text)
                        }
                        val ratios = rememberImageRatios(images)
                        val pageWidthDp = writingAreaWidthPx / density.density
                        val textHeightDp = textHeightPx / density.density
                        val slots = imageSlots(images, ratios, pageWidthDp, textHeightDp)
                        val imagesBottom = slots.maxOfOrNull { it.first + it.second } ?: 0f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { writingAreaWidthPx = it.width.toFloat().coerceAtLeast(100f) },
                        ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { textHeightPx = it.height.toFloat() },
                        ) {
                            // Subtle editorial manuscript header with inline editable title (Left / Center / Right)
                            val titleBoxAlignment = when (settings.titleAlignment) {
                                EditorTextAlignment.LEFT -> Alignment.CenterStart
                                EditorTextAlignment.CENTER -> Alignment.Center
                                EditorTextAlignment.RIGHT -> Alignment.CenterEnd
                            }
                            val wordCountAlignment = when (settings.titleAlignment) {
                                EditorTextAlignment.RIGHT -> Alignment.CenterStart
                                else -> Alignment.CenterEnd
                            }
                            val titleFont = TypewriterFont.entries.firstOrNull { it.id == titleStyle.fontId }
                            val titleFamily = remember(titleFont, fontFamily) {
                                titleFont?.toFontFamily() ?: fontFamily
                            }
                            val titleSize = settings.fontSizeSp * titleStyle.sizePercent / 100f
                            val titleTextStyle = TextStyle(
                                fontFamily = titleFamily,
                                fontSize = titleSize.sp,
                                lineHeight = (titleSize * 1.25f).sp,
                                fontWeight = if (titleStyle.bold) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (titleStyle.italic) FontStyle.Italic else FontStyle.Normal,
                                textDecoration = if (titleStyle.underline) TextDecoration.Underline else TextDecoration.None,
                                color = if (titleStyle.colorHex == 0L) {
                                    inkColor.copy(alpha = 0.88f)
                                } else {
                                    Color(titleStyle.colorHex)
                                },
                                letterSpacing = (titleStyle.spacingPercent / 100f).em,
                                textAlign = settings.titleAlignment.toComposeTextAlign(),
                                textDirection = TextDirection.Ltr,
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = activeDocTitle.ifBlank { stringResource(R.string.untitled_document) },
                                    style = titleTextStyle.copy(
                                        color = if (activeDocTitle.isBlank() || activeDocTitle == "Untitled Draft") {
                                            titleTextStyle.color.copy(alpha = 0.30f)
                                        } else {
                                            titleTextStyle.color
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClickLabel = "Edit judul") {
                                            keyboardController?.hide()
                                            showTitleSheet = true
                                        }
                                        .background(if (titleMatch && blinkOn) Color(0x99FFD600) else Color.Transparent)
                                        .testTag("inline_title_input"),
                                )

                                // Delicate divider under title honoring alignment
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    contentAlignment = titleBoxAlignment,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(42.dp)
                                            .height(1.dp)
                                            .background(settings.accentColor.copy(alpha = 0.42f)),
                                    )
                                }
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = wordCountAlignment,
                                ) {
                                    Text(
                                        text = "${uiState.stats.words} W  ·  ${uiState.stats.characters} C",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = inkColor.copy(alpha = 0.30f),
                                        letterSpacing = 1.2.sp,
                                    )
                                }

                            }

                            val bodyBoxAlignment = when (settings.textAlignment) {
                                EditorTextAlignment.LEFT -> Alignment.TopStart
                                EditorTextAlignment.CENTER -> Alignment.TopCenter
                                EditorTextAlignment.RIGHT -> Alignment.TopEnd
                            }
                            val textStyle = TextStyle(
                                fontFamily = fontFamily,
                                fontSize = settings.fontSizeSp.sp,
                                lineHeight = if (RichTextHelper.maxFontSize(uiState.textFieldValue.text) > settings.fontSizeSp) {
                                    TextUnit.Unspecified
                                } else {
                                    (settings.fontSizeSp * settings.lineSpacingMultiplier).sp
                                },
                                color = inkColor,
                                letterSpacing = 0.2.sp,
                                textAlign = settings.textAlignment.toComposeTextAlign(),
                                textDirection = TextDirection.Ltr,
                            )

                            val selection = uiState.textFieldValue.selection
                            val cursor = if (selection.collapsed) selection.start else -1
                            val richVisualTransformation = remember(settings.accentColor, cursor) {
                                RichTextHelper.visualTransformation(settings.accentColor, cursor)
                            }
                            val embeddedLinks = remember(uiState.textFieldValue.text) {
                                RichTextHelper.extractLinks(uiState.textFieldValue.text)
                            }

                            BasicTextField(
                                value = uiState.textFieldValue,
                                onValueChange = onTextChanged,
                                readOnly = !editing || settings.showVirtualKeyboard,
                                textStyle = textStyle,
                                cursorBrush = SolidColor(settings.accentColor),
                                visualTransformation = richVisualTransformation,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    autoCorrectEnabled = true,
                                ),
                                onTextLayout = { textLayoutResult = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .onGloballyPositioned {
                                        bodyTopPx = it.positionInRoot().y
                                        bodyLeftPx = it.positionInRoot().x
                                    }
                                    .testTag("typewriter_editor_input"),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = if (images.isEmpty() && embeddedLinks.isEmpty()) 120.dp else 18.dp),
                                        contentAlignment = bodyBoxAlignment,
                                        propagateMinConstraints = true,
                                    ) {
                                        if (uiState.textFieldValue.text.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.typing_placeholder),
                                                style = textStyle.copy(color = inkColor.copy(alpha = 0.32f)),
                                                textAlign = settings.textAlignment.toComposeTextAlign(),
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier.drawWithContent {
                                                val page = textLayoutResult
                                                if (settings.bookLinesEnabled && page != null) {
                                                    // Rules follow each laid-out line, so enlarged text stays on its own rule.
                                                    val rule = inkColor.copy(alpha = 0.16f)
                                                    var y = 0f
                                                    for (i in 0 until page.lineCount) {
                                                        y = page.getLineBottom(i)
                                                        drawLine(rule, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                                                    }
                                                    val step = (settings.fontSizeSp * settings.lineSpacingMultiplier).sp.toPx()
                                                    repeat(14) {
                                                        y += step
                                                        drawLine(rule, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                                                    }
                                                    val margin = -8.dp.toPx()
                                                    drawLine(Color(0x80B03A2E), Offset(margin, 0f), Offset(margin, y), 1.dp.toPx())
                                                }
                                                if (blinkOn && page != null) matches.forEach { from ->
                                                    val end = from + matchLength
                                                    if (end <= page.layoutInput.text.length) {
                                                        drawPath(page.getPathForRange(from, end), Color(0x99FFD600))
                                                    }
                                                }
                                                drawContent()
                                                // readOnly hides the system cursor, so draw one for the typewriter keyboard.
                                                val layout = textLayoutResult
                                                if (editing && settings.showVirtualKeyboard && caretVisible && layout != null) {
                                                    val offset = RichTextHelper.visibleOffset(
                                                        uiState.textFieldValue.text,
                                                        uiState.textFieldValue.selection.end,
                                                    ).coerceIn(0, layout.layoutInput.text.length)
                                                    val rect = layout.getCursorRect(offset)
                                                    drawLine(
                                                        settings.accentColor,
                                                        Offset(rect.left, rect.top),
                                                        Offset(rect.left, rect.bottom),
                                                        strokeWidth = 2.dp.toPx(),
                                                    )
                                                }
                                            },
                                            propagateMinConstraints = true,
                                        ) {
                                            innerTextField()
                                        }
                                    }
                                },
                            )

                            if (embeddedLinks.isNotEmpty()) {
                                EmbeddedLinksRow(
                                    links = embeddedLinks,
                                    accentColor = settings.accentColor,
                                    inkColor = inkColor,
                                )
                            }

                        }
                            // Grow the paper so images dragged below the text stay on it.
                            Spacer(modifier = Modifier.height((imagesBottom - textHeightDp + 16f).coerceAtLeast(0f).dp))
                        }
                        FloatingImages(
                            items = images,
                            slots = slots,
                            pageWidthDp = pageWidthDp,
                            selected = selectedImage,
                            accent = settings.accentColor,
                            onSelect = { selectedImage = it },
                            onMove = { item, layout ->
                                val next = RichTextHelper.updateAttachment(uiState.textFieldValue.text, item, layout)
                                val at = uiState.textFieldValue.selection.end.coerceIn(0, next.length)
                                onTextChanged(TextFieldValue(next, TextRange(at)))
                            },
                        )
                        }
                    }
                }
            }

            // Lamp light and carriage, riding just below the last line
            val textHeight = textLayoutResult?.size?.height?.toFloat() ?: 0f
            val railSpace = with(density) { 56.dp.toPx() }
            val railY = (bodyTopPx - viewportTopPx + textHeight + with(density) { 8.dp.toPx() })
                .coerceIn(0f, (viewportHeightPx - railSpace).coerceAtLeast(0f))
            if (settings.spotlightEnabled) {
                val radius = with(density) { settings.spotlightSizeDp.dp.toPx() }
                Canvas(modifier = Modifier.matchParentSize()) {
                    val x = (bodyLeftPx + animatedCursorX).coerceIn(0f, size.width)
                    val source = Offset(x, railY)
                    val strength = settings.spotlightIntensity * (1f + 0.35f * lampPulse.value)
                    val alpha = (strength * if (settings.isPaperDark) 0.55f else 0.22f).coerceIn(0f, 0.6f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to spotlightTint.copy(alpha = alpha),
                                0.45f to spotlightTint.copy(alpha = alpha * 0.4f),
                                1f to Color.Transparent,
                            ),
                            center = source,
                            radius = radius * 1.4f,
                        ),
                        // Light only falls upward, from the carriage onto the words.
                        size = size.copy(height = railY.coerceAtLeast(1f)),
                        blendMode = BlendMode.Screen,
                    )
                }
            }
            if (settings.carriageEnabled) {
                MechanicalCarriageRail(
                    caretProgressX = carriageProgressX,
                    keystrokePulse = uiState.keystrokePulse,
                    isReturnPulse = uiState.lastKeyWasReturn,
                    isSaving = uiState.saveStatus == SaveStatus.SAVING,
                    isDarkDesk = settings.isPaperDark,
                    accentColor = settings.accentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, railY.toInt()) },
                )
            }
            // Small button to hide the carriage and bring it back.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, railY.toInt() + 36.dp.roundToPx()) }
                    .padding(end = 10.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(onDeskColor.copy(alpha = 0.10f))
                    .clickable { onToggleCarriage() }
                    .testTag("toggle_carriage_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (settings.carriageEnabled) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (settings.carriageEnabled) "Sembunyikan garis ketik" else "Tampilkan garis ketik",
                    tint = settings.accentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Contextual actions for the selected image or text
        val barBackground = if (settings.isDarkAppearance) Color(0xFF221F1B) else Color(0xFFF6F1E7)
        val barColor = if (settings.isDarkAppearance) Color(0xFFEBE4D4) else Color(0xFF231F1A)
        val currentImages = RichTextHelper.extractAttachments(uiState.textFieldValue.text)
        val image = currentImages.getOrNull(selectedImage)
        fun replaceText(next: String) {
            onTextChanged(TextFieldValue(next, TextRange(uiState.textFieldValue.selection.end.coerceIn(0, next.length))))
        }
        if (image != null) {
            fun resize(step: Float) {
                val width = (image.layout.width + step).coerceIn(0.25f, 1f)
                val layout = image.layout.copy(width = width, x = image.layout.x.coerceAtMost(1f - width))
                replaceText(RichTextHelper.updateAttachment(uiState.textFieldValue.text, image, layout))
            }
            val cropNames = listOf("Asli", "1:1", "4:3", "16:9")
            ContextBar(
                tools = listOf(
                    EditorTool("Smaller", label = "−") { resize(-0.1f) },
                    EditorTool("Bigger", label = "+") { resize(0.1f) },
                    EditorTool("Crop", label = cropNames[image.layout.crop]) {
                        val layout = image.layout.copy(crop = (image.layout.crop + 1) % 4)
                        replaceText(RichTextHelper.updateAttachment(uiState.textFieldValue.text, image, layout))
                    },
                    EditorTool("View image", label = "Lihat") { viewingImage = image },
                    EditorTool("Remove image", label = "Hapus") {
                        selectedImage = -1
                        replaceText(RichTextHelper.removeToken(uiState.textFieldValue.text, image.rawToken))
                        onNotify("Attachment removed")
                    },
                    EditorTool("Done", label = "OK") { selectedImage = -1 },
                ),
                background = barBackground,
                color = barColor,
                accent = settings.accentColor,
            )
        } else if (selectedSnippet.isNotEmpty()) {
            fun format(marker: String) = onTextChanged(RichTextHelper.toggleInlineWrap(uiState.textFieldValue, marker))
            var showSizes by remember { mutableStateOf(false) }
            if (showSizes) {
                FontSizePicker(
                    current = RichTextHelper.fontSizeAt(uiState.textFieldValue) ?: settings.fontSizeSp.toInt(),
                    color = barColor,
                    background = barBackground,
                ) { onTextChanged(RichTextHelper.setFontSize(uiState.textFieldValue, it)) }
            }
            ContextBar(
                tools = listOf(
                    EditorTool("Bold selection", Icons.Default.FormatBold, active = RichTextHelper.isFormatActive(uiState.textFieldValue, "**")) { format("**") },
                    EditorTool("Italic selection", Icons.Default.FormatItalic, active = RichTextHelper.isFormatActive(uiState.textFieldValue, "*")) { format("*") },
                    EditorTool("Underline selection", Icons.Default.FormatUnderlined, active = RichTextHelper.isFormatActive(uiState.textFieldValue, "__")) { format("__") },
                    EditorTool("Ukuran teks", label = "A", active = showSizes) { showSizes = !showSizes },
                    EditorTool("Coret", label = "S̶", active = RichTextHelper.isFormatActive(uiState.textFieldValue, "~~")) { format("~~") },
                    EditorTool("Stabilo", label = "🖍", active = RichTextHelper.isFormatActive(uiState.textFieldValue, "==")) { format("==") },
                    EditorTool("Normal (hapus format)", Icons.Default.FormatClear) { onTextChanged(RichTextHelper.clearFormatting(uiState.textFieldValue)) },
                    EditorTool("Bulleted selection", label = "•") { onTextChanged(RichTextHelper.toggleLinePrefix(uiState.textFieldValue, "• ")) },
                    EditorTool("Numbered selection", label = "1.") { onTextChanged(RichTextHelper.toggleLinePrefix(uiState.textFieldValue, "1. ")) },
                    EditorTool("Copy selection", Icons.Default.ContentCopy) {
                        clipboardManager.setText(AnnotatedString(selectedSnippet))
                        onNotify("Selection copied")
                    },
                ),
                background = barBackground,
                color = barColor,
                accent = settings.accentColor,
            )
        }

        val range = uiState.textFieldValue.selection
        if (!range.collapsed && range.max <= uiState.textFieldValue.text.length) {
            val picked = uiState.textFieldValue.text.substring(range.min, range.max)
            fun copy() = clipboardManager.setText(AnnotatedString(RichTextHelper.toPlain(picked)))
            Row(Modifier.fillMaxWidth().background(paperBg), horizontalArrangement = Arrangement.SpaceEvenly) {
                androidx.compose.material3.TextButton({ copy(); onNotify("Teks disalin") }) { Text("Salin", color = settings.accentColor) }
                androidx.compose.material3.TextButton({
                    copy()
                    onTextChanged(TextFieldValue(uiState.textFieldValue.text.removeRange(range.min, range.max), TextRange(range.min)))
                    onNotify("Teks dipotong")
                }) { Text("Potong", color = settings.accentColor) }
                androidx.compose.material3.TextButton(onSelectAll) { Text("Pilih semua", color = settings.accentColor) }
            }
        }

        // Full writing toolbar, opened from the quick bar
        AnimatedVisibility(
            visible = formatBarOpen,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
        FloatingWritingToolbar(
            uiState = uiState,
            settings = settings,
            hasSelection = selectedSnippet.isNotEmpty(),
            onUndo = onUndo,
            onRedo = onRedo,
            onSelectAll = onSelectAll,
            onCopy = {
                val content = if (selectedSnippet.isNotEmpty()) selectedSnippet else uiState.textFieldValue.text
                if (content.isNotEmpty()) {
                    clipboardManager.setText(AnnotatedString(content))
                    onNotify(if (selectedSnippet.isNotEmpty()) "Selection copied" else "Document copied")
                }
            },
            onPaste = {
                val clip = clipboardManager.getText()?.text
                if (!clip.isNullOrEmpty()) onInsertText(clip, 0) else onNotify("Clipboard is empty")
            },
            onSaveQuote = {
                if (selectedSnippet.isNotEmpty()) onSaveSelectedQuote(selectedSnippet)
            },
            onDecreaseFont = { onAdjustFontSize(-1f) },
            onIncreaseFont = { onAdjustFontSize(1f) },
            onTextAlignmentChange = onTextAlignmentChange,
            onTitleAlignmentChange = onTitleAlignmentChange,
            isBoldActive = RichTextHelper.isFormatActive(uiState.textFieldValue, "**"),
            isItalicActive = RichTextHelper.isFormatActive(uiState.textFieldValue, "*"),
            isUnderlineActive = RichTextHelper.isFormatActive(uiState.textFieldValue, "__"),
            onToggleBold = {
                onTextChanged(RichTextHelper.toggleInlineWrap(uiState.textFieldValue, "**"))
            },
            onToggleItalic = {
                onTextChanged(RichTextHelper.toggleInlineWrap(uiState.textFieldValue, "*"))
            },
            onToggleUnderline = {
                onTextChanged(RichTextHelper.toggleInlineWrap(uiState.textFieldValue, "__"))
            },
            onInsertImage = {
                pickMediaLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onInsertLink = { showInsertLinkDialog = true },
            onInsertIcon = { showIconPickerSheet = true },
            estimatedPages = RichTextHelper.estimatePageCount(uiState.textFieldValue.text, settings.fontSizeSp),
            onOpenMultiPagePreview = { onOpenShareStudio("") },
            onInsertQuick = onInsertText,
            onToggleList = { onTextChanged(RichTextHelper.toggleLinePrefix(uiState.textFieldValue, it)) },
            onToggleNativeKeyboard = {
                if (settings.showVirtualKeyboard) onToggleVirtualKeyboard()
                focusRequester.requestFocus()
                keyboardController?.show()
            },
            onHideNativeKeyboard = { keyboardController?.hide() },
            onToggleVirtualKeyboard = onToggleVirtualKeyboard,
            onClearFormat = { onTextChanged(RichTextHelper.clearFormatting(uiState.textFieldValue)) },
            onClose = { formatBarOpen = false },
        )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = barBackground,
                shadowElevation = 0.dp,
                border = BorderStroke(0.6.dp, settings.accentColor.copy(alpha = 0.45f)),
                modifier = Modifier.animateContentSize(),
            ) {
                Row(
                    modifier = Modifier.padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    @Composable
                    fun quick(tool: EditorTool) = Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (tool.active) settings.accentColor else barColor.copy(alpha = 0.07f))
                            .clickable(onClickLabel = tool.description, onClick = tool.onClick)
                            .testTag(tool.tag),
                        contentAlignment = Alignment.Center,
                    ) {
                        // A filled circle marks what is switched on.
                        val tint = if (tool.active) Color(0xFF1A1610) else barColor
                        val icon = tool.icon
                        if (icon != null) Icon(icon, tool.description, tint = tint, modifier = Modifier.size(19.dp))
                        else Text(tool.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = tint)
                    }
                    if (quickBarOpen) {
                        listOf(
                            EditorTool("Writing tools", label = "Aa", active = formatBarOpen) { formatBarOpen = !formatBarOpen },
                            EditorTool("Insert image or GIF", Icons.Default.Image) {
                                pickMediaLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            EditorTool("Documents library", Icons.Default.FolderOpen) { onOpenDocuments() },
                            EditorTool("Settings", Icons.Default.Tune) { onOpenSettings() },
                            EditorTool(
                                "Light or dark",
                                if (settings.isPaperDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            ) { onToggleTheme() },
                            EditorTool("Lamp", Icons.Filled.WbIncandescent, active = settings.spotlightEnabled) { onToggleSpotlight() },
                            EditorTool("Typewriter keyboard", Icons.Default.Keyboard, active = settings.showVirtualKeyboard) {
                                onToggleVirtualKeyboard()
                            },
                        ).forEach { quick(it) }
                    }
                    quick(
                        EditorTool("Show or hide quick bar", label = if (quickBarOpen) "›" else "•••") {
                            quickBarOpen = !quickBarOpen
                        },
                    )
                }
            }
        }

        // Optional tactile virtual mechanical keyboard
        AnimatedVisibility(
            visible = editing && settings.showVirtualKeyboard,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            VirtualTypewriterKeyboard(
                settings = settings,
                onInsertText = { ch -> onInsertText(ch, 0) },
                onBackspace = onBackspace,
            )
        }
    }

    viewingImage?.let { item ->
        Dialog(onDismissRequest = { viewingImage = null }) {
            AttachmentVisual(
                attachment = item,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp, max = 460.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { viewingImage = null },
            )
        }
    }

    if (showRenameDialog) {
        RenameDocumentDialog(
            initialTitle = docTitle,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newTitle ->
                showRenameDialog = false
                onRenameDocument(newTitle)
            },
        )
    }

    if (showTitleSheet) {
        TitleStyleSheet(
            title = activeDocTitle,
            style = titleStyle,
            alignment = settings.titleAlignment,
            accentColor = settings.accentColor,
            onTitleChange = onInlineTitleChange,
            onStyleChange = onTitleStyleChange,
            onAlignmentChange = onTitleAlignmentChange,
            onDelete = {
                onInlineTitleChange("")
                onTitleStyleChange(TitleStyle())
                showTitleSheet = false
            },
            onDismiss = { showTitleSheet = false },
        )
    }

    if (showInsertLinkDialog) {
        InsertLinkDialog(
            accentColor = settings.accentColor,
            onDismiss = { showInsertLinkDialog = false },
            onInsert = { label, safeUrl ->
                showInsertLinkDialog = false
                onTextChanged(RichTextHelper.insertLinkToken(uiState.textFieldValue, label, safeUrl))
                onNotify("Link inserted")
            },
        )
    }

    if (showIconPickerSheet) {
        IconSymbolPickerSheet(
            accentColor = settings.accentColor,
            onDismiss = { showIconPickerSheet = false },
            onSelect = { sym ->
                onTextChanged(RichTextHelper.insertAtSelection(uiState.textFieldValue, sym))
            },
        )
    }
}

@Composable
private fun SaveStatusIndicator(
    status: SaveStatus,
    mutedColor: Color,
) {
    val (label, dotColor) = when (status) {
        SaveStatus.SAVING -> stringResource(R.string.status_saving) to WarningAmber
        SaveStatus.SAVED -> stringResource(R.string.status_saved) to SaveGreen
        SaveStatus.OFFLINE -> stringResource(R.string.status_offline) to WarningAmber
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = mutedColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun FloatingWritingToolbar(
    uiState: EditorUiState,
    settings: TypewriterSettings,
    hasSelection: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSelectAll: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onSaveQuote: () -> Unit,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onTextAlignmentChange: (EditorTextAlignment) -> Unit,
    onTitleAlignmentChange: (EditorTextAlignment) -> Unit,
    isBoldActive: Boolean,
    isItalicActive: Boolean,
    isUnderlineActive: Boolean,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onInsertImage: () -> Unit,
    onInsertLink: () -> Unit,
    onInsertIcon: () -> Unit,
    estimatedPages: Int,
    onOpenMultiPagePreview: () -> Unit,
    onInsertQuick: (String, Int) -> Unit,
    onToggleList: (String) -> Unit,
    onToggleNativeKeyboard: () -> Unit,
    onHideNativeKeyboard: () -> Unit,
    onToggleVirtualKeyboard: () -> Unit,
    onClearFormat: () -> Unit,
    onClose: () -> Unit,
) {
    val barBg = if (settings.isDarkAppearance) Color(0xFF181613) else Color(0xFFECE6DA)
    val iconColor = if (settings.isDarkAppearance) Color(0xFFEBE4D4) else Color(0xFF231F1A)
    val mutedIcon = iconColor.copy(alpha = 0.36f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp),
            shape = RoundedCornerShape(16.dp),
            color = barBg,
            tonalElevation = 4.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${uiState.stats.words} words  ·  ${uiState.stats.characters} chars  ·  ${uiState.stats.readingTimeLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = iconColor.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (estimatedPages > 1) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = settings.accentColor.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenMultiPagePreview)
                                    .testTag("toolbar_page_count_badge"),
                            ) {
                                Text(
                                    text = "$estimatedPages pgs",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = settings.accentColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hasSelection) {
                            IconButton(
                                onClick = onSaveQuote,
                                modifier = Modifier.testTag("save_quote_toolbar_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkAdd,
                                    contentDescription = "Save selection as favorite quote",
                                    tint = settings.accentColor,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleVirtualKeyboard,
                            modifier = Modifier.testTag("toggle_virtual_kb_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = if (settings.showVirtualKeyboard) "Hide typewriter keyboard" else "Show typewriter keyboard",
                                tint = if (settings.showVirtualKeyboard) settings.accentColor else iconColor.copy(alpha = 0.72f),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                if (settings.showVirtualKeyboard) onToggleNativeKeyboard()
                                else onHideNativeKeyboard()
                            },
                            modifier = Modifier.testTag("native_kb_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardHide,
                                contentDescription = "Toggle keyboard",
                                tint = iconColor.copy(alpha = 0.68f),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("close_writing_tools_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup alat tulis",
                                tint = settings.accentColor,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }

                val aligns = listOf(
                    EditorTextAlignment.LEFT to Icons.Default.FormatAlignLeft,
                    EditorTextAlignment.CENTER to Icons.Default.FormatAlignCenter,
                    EditorTextAlignment.RIGHT to Icons.Default.FormatAlignRight,
                )
                ToolGroups(
                    fixed = listOf(
                        EditorTool("Undo", Icons.AutoMirrored.Filled.Undo, enabled = uiState.canUndo, tag = "undo_button", onClick = onUndo),
                        EditorTool("Redo", Icons.AutoMirrored.Filled.Redo, enabled = uiState.canRedo, tag = "redo_button", onClick = onRedo),
                    ),
                    groups = listOf(
                        "Aa" to listOf(
                            EditorTool("Bold", Icons.Default.FormatBold, active = isBoldActive, tag = "format_bold_button", onClick = onToggleBold),
                            EditorTool("Italic", Icons.Default.FormatItalic, active = isItalicActive, tag = "format_italic_button", onClick = onToggleItalic),
                            EditorTool("Underline", Icons.Default.FormatUnderlined, active = isUnderlineActive, tag = "format_underline_button", onClick = onToggleUnderline),
                            EditorTool("Normal (hapus format)", Icons.Default.FormatClear, tag = "format_clear_button", onClick = onClearFormat),
                            EditorTool("Decrease font size", Icons.Default.TextDecrease, onClick = onDecreaseFont),
                            EditorTool("Increase font size", Icons.Default.TextIncrease, onClick = onIncreaseFont),
                        ),
                        "List" to listOf(
                            EditorTool("Bulleted list", label = "• —") { onToggleList("• ") },
                            EditorTool("Numbered list", label = "1. —") { onToggleList("1. ") },
                            EditorTool("Checklist", label = "☐ ☑") { onToggleList("☐ ") },
                            EditorTool("Quote", label = "> —") { onToggleList("> ") },
                            EditorTool("Heading", label = "#") { onToggleList("# ") },
                        ),
                        "Sisip" to listOf(
                            EditorTool("Insert image or GIF", Icons.Default.Image, tag = "insert_image_gif_button", onClick = onInsertImage),
                            EditorTool("Insert link", Icons.Default.Link, tag = "insert_link_button", onClick = onInsertLink),
                            EditorTool("Insert icon or ornament", Icons.Default.Mood, tag = "insert_icon_button", onClick = onInsertIcon),
                            EditorTool("Dash", label = "—") { onInsertQuick("—", 0) },
                            EditorTool("Quotation marks", label = "“”") { onInsertQuick("“”", 1) },
                            EditorTool("Tab", label = "Tab") { onInsertQuick("    ", 0) },
                        ),
                        "Rata" to aligns.map { (align, icon) ->
                            EditorTool(
                                "Text align ${align.label}",
                                icon,
                                active = settings.textAlignment == align,
                                tag = "body_align_${align.id}_button",
                            ) { onTextAlignmentChange(align) }
                        } + EditorTool("Title alignment", label = "Judul ↔", tag = "title_align_cycle_button") {
                            onTitleAlignmentChange(settings.titleAlignment.next())
                        },
                        "Edit" to listOf(
                            EditorTool("Select all", Icons.Default.SelectAll, tag = "select_all_button", onClick = onSelectAll),
                            EditorTool("Copy", Icons.Default.ContentCopy, tag = "copy_button", onClick = onCopy),
                            EditorTool("Paste", Icons.Default.ContentPaste, tag = "paste_button", onClick = onPaste),
                        ),
                    ),
                    color = iconColor,
                    accent = settings.accentColor,
                )
            }
        }
    }
}

@Composable
fun RenameDocumentDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Document", style = MaterialTheme.typography.headlineMedium) },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("Document title") },
                modifier = Modifier.fillMaxWidth().testTag("rename_document_input"),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title) }, modifier = Modifier.testTag("confirm_rename_button")) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Word-style point sizes: quick picks plus one-step buttons for anything from 3 to 72. */
@Composable
private fun FontSizePicker(current: Int, color: Color, background: Color, onPick: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp).background(background, RoundedCornerShape(14.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = { onPick((current - 1).coerceAtLeast(3)) }) { Text("−", color = color) }
        Text("$current pt", color = color)
        TextButton(onClick = { onPick((current + 1).coerceAtMost(72)) }) { Text("+", color = color) }
        androidx.compose.foundation.lazy.LazyRow(modifier = Modifier.weight(1f)) {
            val sizes = listOf(3, 6, 8, 9, 10, 11, 12, 14, 16, 18, 20, 22, 24, 26, 28, 36, 48, 72)
            items(sizes.size) { i ->
                TextButton(onClick = { onPick(sizes[i]) }) { Text("${sizes[i]}", color = color) }
            }
        }
    }
}
