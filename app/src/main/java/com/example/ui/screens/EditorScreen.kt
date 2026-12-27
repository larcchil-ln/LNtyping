package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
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
import com.example.ui.components.MediaAttachmentsStrip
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
    onToggleFavorite: () -> Unit,
    onSaveSelectedQuote: (String) -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenShareStudio: (String) -> Unit,
    onOpenWidgetStudio: () -> Unit,
    onCreateNewDocument: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSpotlight: () -> Unit,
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
    val titleFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    var menuExpanded by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showInsertLinkDialog by remember { mutableStateOf(false) }
    var showIconPickerSheet by remember { mutableStateOf(false) }
    var isTitleFocused by remember { mutableStateOf(false) }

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
    var inlineTitleValue by remember(activeDocId) {
        mutableStateOf(
            TextFieldValue(
                text = activeDocTitle,
                selection = TextRange(activeDocTitle.length),
            ),
        )
    }
    LaunchedEffect(activeDocId, activeDocTitle, isTitleFocused) {
        if (!isTitleFocused && inlineTitleValue.text != activeDocTitle) {
            inlineTitleValue = TextFieldValue(
                text = activeDocTitle,
                selection = TextRange(activeDocTitle.length),
            )
        }
    }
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
        val caretOffset = uiState.textFieldValue.selection.end.coerceIn(0, maxOffset)
        val cursorRect = runCatching { layout.getCursorRect(caretOffset) }.getOrNull()
        if (cursorRect == null) {
            targetCursorX = alignedFallbackX
            return@LaunchedEffect
        }
        targetCursorX = if (uiState.textFieldValue.text.isEmpty()) alignedFallbackX else cursorRect.center.x
        targetCursorY = cursorRect.center.y

        if (settings.autoCenterLineEnabled && viewportHeightPx > 100f) {
            val paperTopPaddingPx = with(density) { 42.dp.toPx() }
            val desiredLinePos = viewportHeightPx * 0.42f
            val targetScroll = (paperTopPaddingPx + cursorRect.center.y - desiredLinePos)
                .toInt()
                .coerceIn(0, scrollState.maxValue)
            if (kotlin.math.abs(scrollState.value - targetScroll) > 14) {
                scrollState.animateScrollTo(targetScroll, tween(210))
            }
        }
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
    val onDeskColor = if (settings.isDarkAppearance) Color(0xFFEDE6D6) else Color(0xFF231F1A)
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
            .background(deskBg)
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
        Row(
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
                    Surface(
                        shape = CircleShape,
                        color = onDeskColor.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, settings.accentColor.copy(alpha = 0.78f)),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "LN",
                                fontFamily = PlayfairDisplayFontFamily,
                                color = settings.accentColor,
                                fontSize = 13.sp,
                            )
                        }
                    }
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
                        overflow = TextOverflow.Ellipsis,
                    )
                    SaveStatusIndicator(status = uiState.saveStatus, mutedColor = onDeskMuted)
                }
            }

            // Primary entry actions: Share Studio, Spotlight, Settings, Overflow
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Core V3.1 Entry Point: Share Studio
                Surface(
                    onClick = { onOpenShareStudio(selectedSnippet) },
                    shape = RoundedCornerShape(12.dp),
                    color = settings.accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, settings.accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .padding(end = 2.dp)
                        .testTag("open_share_studio_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Open Share Studio",
                            tint = settings.accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Share",
                            style = MaterialTheme.typography.labelMedium,
                            color = settings.accentColor,
                            fontWeight = FontWeight.SemiBold,
                        )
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
                            text = { Text(if (settings.isDarkAppearance) "Light Appearance" else "Dark Appearance") },
                            leadingIcon = {
                                Icon(
                                    if (settings.isDarkAppearance) Icons.Default.LightMode else Icons.Default.DarkMode,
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
                .onSizeChanged { viewportHeightPx = it.height.toFloat() },
            contentAlignment = Alignment.TopCenter,
        ) {
            val isWide = maxWidth >= 700.dp
            val horizontalDeskPadding = if (isWide) 32.dp else 12.dp
            val paperInnerHorizontalPadding = if (isWide) 52.dp else 24.dp
            val topSheetPadding = if (isWide) 10.dp else 4.dp
            val paperMinHeight = (maxHeight - 48.dp).coerceAtLeast(360.dp)

            // Ambient golden studio desk glow behind floating paper
            if (settings.isDarkAppearance && settings.spotlightEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    spotlightTint.copy(alpha = 0.08f * settings.spotlightIntensity),
                                    Color.Transparent,
                                ),
                                center = Offset(x = constraints.maxWidth / 2f, y = constraints.maxHeight * 0.28f),
                                radius = (constraints.maxWidth * 0.78f).coerceAtLeast(320f),
                            ),
                        ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = horizontalDeskPadding, vertical = topSheetPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Physical Horizontal Mechanical Typewriter Carriage Rail
                AnimatedVisibility(
                    visible = settings.carriageEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    MechanicalCarriageRail(
                        caretProgressX = carriageProgressX,
                        keystrokePulse = uiState.keystrokePulse,
                        isReturnPulse = uiState.lastKeyWasReturn,
                        isSaving = uiState.saveStatus == SaveStatus.SAVING,
                        isDarkDesk = settings.isDarkAppearance,
                        accentColor = settings.accentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = (settings.paperWidthDp + 24f).dp)
                            .padding(bottom = 2.dp),
                    )
                }

                // Organic Floating Paper Sheet (rounded upper corners, archival grain, warm shadows)
                val paperShape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = 6.dp,
                    bottomEnd = 6.dp,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = settings.paperWidthDp.dp)
                        .heightIn(min = paperMinHeight)
                        .graphicsLayer {
                            translationY = impactOffsetY.value
                        }
                        .shadow(
                            elevation = if (settings.isDarkAppearance) 26.dp else 12.dp,
                            shape = paperShape,
                            ambientColor = Color.Black.copy(alpha = 0.72f),
                            spotColor = Color.Black.copy(alpha = 0.80f),
                        )
                        .clip(paperShape)
                        .background(paperBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            focusRequester.requestFocus()
                            if (!settings.showVirtualKeyboard) {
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

                    // Organic top rim highlight mimicking thick rag paper edge catching studio lamp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (settings.isPaperDark) 0.08f else 0.55f),
                                        Color.Transparent,
                                    ),
                                ),
                            )
                            .align(Alignment.TopCenter),
                    )

                    // Editor content + dynamic golden cursor-tracking spotlight
                    val spotlightRadiusPx = with(density) { settings.spotlightSizeDp.dp.toPx() }
                    val padH = with(density) { paperInnerHorizontalPadding.toPx() }
                    val padTop = with(density) { 42.dp.toPx() }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawWithContent {
                                drawContent()
                                if (settings.spotlightEnabled && settings.spotlightIntensity > 0.01f) {
                                    val center = Offset(
                                        x = (padH + animatedCursorX).coerceIn(size.width * 0.16f, size.width * 0.84f),
                                        y = padTop + animatedCursorY,
                                    )
                                    val dimAlpha = (settings.spotlightIntensity * 0.58f).coerceIn(0f, 0.48f)
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color.Transparent,
                                                0.40f to Color.Transparent,
                                                0.82f to Color.Black.copy(alpha = dimAlpha * 0.55f),
                                                1.0f to Color.Black.copy(alpha = dimAlpha),
                                            ),
                                            center = center,
                                            radius = spotlightRadiusPx * 1.48f,
                                        ),
                                    )
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                spotlightTint.copy(
                                                    alpha = settings.spotlightIntensity *
                                                        if (settings.isPaperDark) 0.16f else 0.24f,
                                                ),
                                                Color.Transparent,
                                            ),
                                            center = center,
                                            radius = spotlightRadiusPx,
                                        ),
                                        center = center,
                                        radius = spotlightRadiusPx,
                                        blendMode = BlendMode.Screen,
                                    )
                                }
                            }
                            .padding(
                                start = paperInnerHorizontalPadding,
                                end = paperInnerHorizontalPadding,
                                top = 42.dp,
                                bottom = if (settings.autoCenterLineEnabled) 280.dp else 96.dp,
                            ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { writingAreaWidthPx = it.width.toFloat().coerceAtLeast(100f) },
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
                            val titleTextStyle = TextStyle(
                                fontFamily = fontFamily,
                                fontSize = (settings.fontSizeSp * 1.18f).coerceIn(17f, 30f).sp,
                                lineHeight = (settings.fontSizeSp * 1.45f).coerceIn(22f, 38f).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkColor.copy(alpha = 0.88f),
                                letterSpacing = 0.8.sp,
                                textAlign = settings.titleAlignment.toComposeTextAlign(),
                                textDirection = TextDirection.Ltr,
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = wordCountAlignment,
                                ) {
                                    Text(
                                        text = "${uiState.stats.words} W",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = inkColor.copy(alpha = 0.30f),
                                        letterSpacing = 1.2.sp,
                                    )
                                }

                                BasicTextField(
                                    value = inlineTitleValue,
                                    onValueChange = { next ->
                                        val cleaned = next.text.replace("\n", " ").replace("\r", "")
                                        val clamped = next.copy(
                                            text = cleaned,
                                            selection = TextRange(
                                                next.selection.start.coerceIn(0, cleaned.length),
                                                next.selection.end.coerceIn(0, cleaned.length),
                                            ),
                                        )
                                        inlineTitleValue = clamped
                                        onInlineTitleChange(cleaned)
                                    },
                                    readOnly = settings.showVirtualKeyboard,
                                    textStyle = titleTextStyle,
                                    cursorBrush = SolidColor(settings.accentColor),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusRequester.requestFocus() },
                                        onDone = { focusRequester.requestFocus() },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(titleFocusRequester)
                                        .onFocusChanged { state -> isTitleFocused = state.isFocused }
                                        .testTag("inline_title_input"),
                                    decorationBox = { innerTitleField ->
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = titleBoxAlignment,
                                            propagateMinConstraints = true,
                                        ) {
                                            if (inlineTitleValue.text.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.untitled_document),
                                                    style = titleTextStyle.copy(color = inkColor.copy(alpha = 0.30f)),
                                                    textAlign = settings.titleAlignment.toComposeTextAlign(),
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                            innerTitleField()
                                        }
                                    },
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
                            }

                            val bodyBoxAlignment = when (settings.textAlignment) {
                                EditorTextAlignment.LEFT -> Alignment.TopStart
                                EditorTextAlignment.CENTER -> Alignment.TopCenter
                                EditorTextAlignment.RIGHT -> Alignment.TopEnd
                            }
                            val textStyle = TextStyle(
                                fontFamily = fontFamily,
                                fontSize = settings.fontSizeSp.sp,
                                lineHeight = (settings.fontSizeSp * settings.lineSpacingMultiplier).sp,
                                color = inkColor,
                                letterSpacing = 0.2.sp,
                                textAlign = settings.textAlignment.toComposeTextAlign(),
                                textDirection = TextDirection.Ltr,
                            )

                            val richVisualTransformation = remember(settings.accentColor, inkColor) {
                                RichTextHelper.visualTransformation(settings.accentColor, inkColor)
                            }
                            val attachments = remember(uiState.textFieldValue.text) {
                                RichTextHelper.extractAttachments(uiState.textFieldValue.text)
                            }
                            val embeddedLinks = remember(uiState.textFieldValue.text) {
                                RichTextHelper.extractLinks(uiState.textFieldValue.text)
                            }

                            BasicTextField(
                                value = uiState.textFieldValue,
                                onValueChange = onTextChanged,
                                readOnly = settings.showVirtualKeyboard,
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
                                    .onFocusChanged { state ->
                                        if (state.isFocused) isTitleFocused = false
                                    }
                                    .testTag("typewriter_editor_input"),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = if (attachments.isEmpty() && embeddedLinks.isEmpty()) 120.dp else 18.dp),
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
                                        innerTextField()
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

                            if (attachments.isNotEmpty()) {
                                MediaAttachmentsStrip(
                                    attachments = attachments,
                                    accentColor = settings.accentColor,
                                    inkColor = inkColor,
                                    onRemove = { item ->
                                        val cleaned = RichTextHelper.removeToken(uiState.textFieldValue.text, item.rawToken)
                                        val newSel = uiState.textFieldValue.selection.end.coerceIn(0, cleaned.length)
                                        onTextChanged(TextFieldValue(cleaned, TextRange(newSel)))
                                        onNotify("Attachment removed")
                                    },
                                )
                                Spacer(modifier = Modifier.height(64.dp))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // Compact Floating Writing Toolbar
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
            onToggleNativeKeyboard = {
                if (settings.showVirtualKeyboard) onToggleVirtualKeyboard()
                focusRequester.requestFocus()
                keyboardController?.show()
            },
            onHideNativeKeyboard = { keyboardController?.hide() },
            onToggleVirtualKeyboard = onToggleVirtualKeyboard,
        )

        // Optional tactile virtual mechanical keyboard
        AnimatedVisibility(
            visible = settings.showVirtualKeyboard,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            VirtualTypewriterKeyboard(
                settings = settings,
                onInsertText = { ch ->
                    if (isTitleFocused) {
                        if (ch.contains('\n') || ch.contains('\r')) {
                            isTitleFocused = false
                            focusRequester.requestFocus()
                        } else {
                            val sel = inlineTitleValue.selection
                            val current = inlineTitleValue.text
                            val start = sel.min.coerceIn(0, current.length)
                            val end = sel.max.coerceIn(0, current.length)
                            val nextText = current.substring(0, start) + ch + current.substring(end)
                            val nextCursor = start + ch.length
                            inlineTitleValue = TextFieldValue(nextText, TextRange(nextCursor))
                            onInlineTitleChange(nextText)
                        }
                    } else {
                        onInsertText(ch, 0)
                    }
                },
                onBackspace = {
                    if (isTitleFocused) {
                        val sel = inlineTitleValue.selection
                        val current = inlineTitleValue.text
                        if (!sel.collapsed) {
                            val start = sel.min.coerceIn(0, current.length)
                            val end = sel.max.coerceIn(0, current.length)
                            val nextText = current.removeRange(start, end)
                            inlineTitleValue = TextFieldValue(nextText, TextRange(start))
                            onInlineTitleChange(nextText)
                        } else if (sel.start > 0) {
                            val start = (sel.start - 1).coerceIn(0, current.length)
                            val end = sel.start.coerceIn(0, current.length)
                            val nextText = current.removeRange(start, end)
                            inlineTitleValue = TextFieldValue(nextText, TextRange(start))
                            onInlineTitleChange(nextText)
                        }
                    } else {
                        onBackspace()
                    }
                },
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
    onToggleNativeKeyboard: () -> Unit,
    onHideNativeKeyboard: () -> Unit,
    onToggleVirtualKeyboard: () -> Unit,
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
            shadowElevation = 6.dp,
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
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    IconButton(onClick = onUndo, enabled = uiState.canUndo, modifier = Modifier.testTag("undo_button")) {
                        Icon(Icons.AutoMirrored.Filled.Undo, "Undo", tint = if (uiState.canUndo) iconColor else mutedIcon, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onRedo, enabled = uiState.canRedo, modifier = Modifier.testTag("redo_button")) {
                        Icon(Icons.AutoMirrored.Filled.Redo, "Redo", tint = if (uiState.canRedo) iconColor else mutedIcon, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onSelectAll, modifier = Modifier.testTag("select_all_button")) {
                        Icon(Icons.Default.SelectAll, "Select all", tint = iconColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.testTag("copy_button")) {
                        Icon(Icons.Default.ContentCopy, "Copy", tint = iconColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onPaste, modifier = Modifier.testTag("paste_button")) {
                        Icon(Icons.Default.ContentPaste, "Paste", tint = iconColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .width(1.dp)
                            .height(18.dp)
                            .background(iconColor.copy(alpha = 0.16f)),
                    )

                    IconButton(onClick = onDecreaseFont) {
                        Icon(Icons.Default.TextDecrease, "Decrease font size", tint = iconColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onIncreaseFont) {
                        Icon(Icons.Default.TextIncrease, "Increase font size", tint = iconColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .width(1.dp)
                            .height(18.dp)
                            .background(iconColor.copy(alpha = 0.16f)),
                    )

                    listOf(
                        Triple(Icons.Default.FormatBold, isBoldActive, "Bold" to onToggleBold),
                        Triple(Icons.Default.FormatItalic, isItalicActive, "Italic" to onToggleItalic),
                        Triple(Icons.Default.FormatUnderlined, isUnderlineActive, "Underline" to onToggleUnderline),
                    ).forEach { (icon, active, descAndAction) ->
                        val (desc, action) = descAndAction
                        IconButton(
                            onClick = action,
                            modifier = Modifier.testTag("format_${desc.lowercase()}_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) settings.accentColor.copy(alpha = 0.24f) else Color.Transparent)
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = desc,
                                    tint = if (active) settings.accentColor else iconColor.copy(alpha = 0.82f),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .width(1.dp)
                            .height(18.dp)
                            .background(iconColor.copy(alpha = 0.16f)),
                    )

                    IconButton(
                        onClick = onInsertImage,
                        modifier = Modifier.testTag("insert_image_gif_button"),
                    ) {
                        Icon(Icons.Default.Image, "Insert image or GIF", tint = iconColor.copy(alpha = 0.84f), modifier = Modifier.size(19.dp))
                    }
                    IconButton(
                        onClick = onInsertLink,
                        modifier = Modifier.testTag("insert_link_button"),
                    ) {
                        Icon(Icons.Default.Link, "Insert link", tint = iconColor.copy(alpha = 0.84f), modifier = Modifier.size(19.dp))
                    }
                    IconButton(
                        onClick = onInsertIcon,
                        modifier = Modifier.testTag("insert_icon_button"),
                    ) {
                        Icon(Icons.Default.Mood, "Insert icon or ornament", tint = iconColor.copy(alpha = 0.84f), modifier = Modifier.size(19.dp))
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .width(1.dp)
                            .height(18.dp)
                            .background(iconColor.copy(alpha = 0.16f)),
                    )

                    listOf(
                        EditorTextAlignment.LEFT to Icons.Default.FormatAlignLeft,
                        EditorTextAlignment.CENTER to Icons.Default.FormatAlignCenter,
                        EditorTextAlignment.RIGHT to Icons.Default.FormatAlignRight,
                    ).forEach { (align, icon) ->
                        val selected = settings.textAlignment == align
                        IconButton(
                            onClick = { onTextAlignmentChange(align) },
                            modifier = Modifier.testTag("body_align_${align.id}_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) settings.accentColor.copy(alpha = 0.22f) else Color.Transparent)
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = "Text align ${align.label}",
                                    tint = if (selected) settings.accentColor else iconColor.copy(alpha = 0.72f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    val titleAlignIcon = when (settings.titleAlignment) {
                        EditorTextAlignment.LEFT -> Icons.Default.FormatAlignLeft
                        EditorTextAlignment.CENTER -> Icons.Default.FormatAlignCenter
                        EditorTextAlignment.RIGHT -> Icons.Default.FormatAlignRight
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(settings.accentColor.copy(alpha = 0.14f))
                            .clickable { onTitleAlignmentChange(settings.titleAlignment.next()) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("title_align_cycle_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Title",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = settings.accentColor,
                            )
                            Icon(
                                imageVector = titleAlignIcon,
                                contentDescription = "Title align ${settings.titleAlignment.label}. Tap to cycle",
                                tint = settings.accentColor,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .width(1.dp)
                            .height(18.dp)
                            .background(iconColor.copy(alpha = 0.16f)),
                    )

                    QuickFormatChip("—", iconColor) { onInsertQuick("—", 0) }
                    QuickFormatChip("“”", iconColor) { onInsertQuick("“”", 1) }
                    QuickFormatChip("Tab", iconColor) { onInsertQuick("    ", 0) }
                    QuickFormatChip("# ", iconColor) { onInsertQuick("# ", 0) }
                    QuickFormatChip("> ", iconColor) { onInsertQuick("> ", 0) }
                    QuickFormatChip("• ", iconColor) { onInsertQuick("• ", 0) }
                    QuickFormatChip("* *", iconColor) { onInsertQuick("**", 1) }
                }
            }
        }
    }
}

@Composable
private fun QuickFormatChip(label: String, textColor: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = textColor.copy(alpha = 0.88f),
        )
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
