package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Lock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.grid.GridItemSpan
import com.example.data.RecentFile
import com.example.data.RecentFiles
import com.example.ui.components.pressScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DocumentEntity
import com.example.model.TypewriterSettings
import com.example.ui.theme.CourierPrimeFontFamily
import com.example.ui.theme.DestructiveRed
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.util.DateFormatter

@Composable
fun DocumentsScreen(
    documents: List<DocumentEntity>,
    activeDocumentId: Long?,
    searchQuery: String,
    settings: TypewriterSettings,
    onSearchQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onCreateNew: () -> Unit,
    onImportTxt: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit,
    onShareDocument: (DocumentEntity) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onRenameDocument: (Long, String) -> Unit,
    onDeleteDocument: (Long) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selected by remember { mutableStateOf<DocumentEntity?>(null) }
    var searching by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var gear by remember { mutableStateOf(false) }
    var themes by remember { mutableStateOf(false) }
    var about by remember { mutableStateOf(false) }
    var backup by remember { mutableStateOf(false) }
    // The note waiting for its PIN, whether we are creating one, and what to do afterwards.
    var lockAsk by remember { mutableStateOf<Triple<DocumentEntity, Boolean, () -> Unit>?>(null) }
    fun guard(doc: DocumentEntity, action: () -> Unit) {
        if (com.example.data.NoteLock.isLocked(context, doc.id)) lockAsk = Triple(doc, false, action) else action()
    }
    fun toggleLock(doc: DocumentEntity) {
        lockAsk = if (com.example.data.NoteLock.isLocked(context, doc.id))
            Triple(doc, false, { com.example.data.NoteLock.remove(context, doc.id) })
        else Triple(doc, true, {})
    }
    var reminding by remember { mutableStateOf<Pair<Long?, String>?>(null) }
    val homePrefs = remember { context.getSharedPreferences("home", android.content.Context.MODE_PRIVATE) }
    var themeIndex by remember { mutableIntStateOf(homePrefs.getInt("theme", 0)) }
    // The library is the last stop: back leaves the app (after clearing a search first).
    BackHandler {
        if (selected != null) selected = null
        else if (searching) { searching = false; onSearchQueryChange("") }
        else (context as? android.app.Activity)?.moveTaskToBack(true)
    }
    var styles by remember { mutableStateOf(CardStyles.load(context)) }
    var styling by remember { mutableStateOf<DocumentEntity?>(null) }
    var sort by remember { mutableIntStateOf(homePrefs.getInt("sort", 0)) }
    var view by remember { mutableIntStateOf(homePrefs.getInt("view", 1)) }
    var glass by remember { mutableStateOf(homePrefs.getBoolean("glass", false)) }
    fun changeGlass(on: Boolean) { glass = on; homePrefs.edit().putBoolean("glass", on).apply() }
    var options by remember { mutableStateOf(false) }
    var colorFilter by remember { mutableStateOf<Int?>(null) }
    var stripes by remember { mutableStateOf(Stripes.load(context)) }
    var striping by remember { mutableStateOf<DocumentEntity?>(null) }
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Favorites, 2=Recent
    var pendingDeleteDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var pendingRenameDoc by remember { mutableStateOf<DocumentEntity?>(null) }

    // Read again on return, so a file imported a moment ago shows up.
    var recentFiles by remember { mutableStateOf(RecentFiles.load(context)) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) recentFiles = RecentFiles.load(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val shownFiles = if (filterTab == 2) recentFiles.filter { it.name.contains(searchQuery, ignoreCase = true) } else emptyList()

    // Search must not reveal what is inside a locked note, so match those by title only.
    val visible = documents.filter { !com.example.data.NoteLock.isLocked(context, it.id) || it.title.contains(searchQuery.trim(), ignoreCase = true) }
    val filteredDocs = visible.let { documents ->
        when (filterTab) {
            1 -> documents.filter { it.isFavorite }
            2 -> documents.take(6)
            else -> documents
        }
    }.filter { colorFilter == null || stripes[it.id] == colorFilter }.let { list ->
        when (sort) {
            1 -> list.sortedByDescending { it.createdAt }
            2 -> list.sortedBy { it.title.lowercase() }
            3 -> list.sortedBy { doc -> stripes[doc.id]?.let { Stripes.presets.indexOf(it).takeIf { i -> i >= 0 } ?: 98 } ?: 99 }
            4 -> {
                val times = com.example.data.Reminders.all(context).associate { it.id to it.at }
                list.sortedBy { times[it.id] ?: Long.MAX_VALUE }
            }
            else -> list.sortedByDescending { it.updatedAt }
        }
    }

    val theme = HOME_THEMES[themeIndex.coerceIn(HOME_THEMES.indices)]
    val deskColor = if (themeIndex > 0) theme.desk else settings.backgroundColor
    val surfaceColor = if (themeIndex > 0) theme.card else if (settings.isDarkAppearance) Color(0xFF1C1A17) else Color(0xFFF6F2EA)
    val onDesk = if (themeIndex > 0) theme.ink else if (settings.isDarkAppearance) Color(0xFFF1EBDD) else Color(0xFF231F1A)
    val onDeskMuted = onDesk.copy(alpha = 0.60f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deskColor)
            .then(if (glass) Modifier.glassBackdrop(settings.accentColor) else Modifier)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.TopCenter),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val logo = remember { context.packageManager.getApplicationIcon(context.packageName) }
                    coil.compose.AsyncImage(
                        model = logo,
                        contentDescription = "LNTyping, kembali ke editor",
                        modifier = Modifier.padding(start = 8.dp).pressScale().size(44.dp)
                            .clip(RoundedCornerShape(12.dp)).clickable(onClick = onBack)
                            .testTag("documents_back_button"),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "LNTyping",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontSize = 26.sp,
                            color = onDesk,
                        )
                        Text(
                            text = "${documents.size} ${if (documents.size == 1) "draft" else "drafts"} · offline library",
                            style = MaterialTheme.typography.labelSmall,
                            color = onDeskMuted,
                        )
                    }
                }

                Box {
                    androidx.compose.material3.FilledTonalIconButton(
                        onClick = { gear = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = settings.accentColor.copy(alpha = 0.18f), contentColor = settings.accentColor,
                        ),
                        modifier = Modifier.padding(end = 8.dp).pressScale().size(44.dp),
                    ) { Icon(Icons.Default.Settings, "Pengaturan") }
                    androidx.compose.material3.DropdownMenu(gear, { gear = false }) {
                        listOf(
                            Triple("Import", Icons.Default.FileUpload, onImportTxt),
                            Triple("Widget", Icons.Default.Widgets, onOpenWidgets),
                            Triple("Tema beranda", Icons.Default.Palette, { themes = true }),
                            Triple("Pengingat", Icons.Default.Notifications, { reminding = null to "" }),
                            Triple("Backup & restore", Icons.Default.Save, { backup = true }),
                            Triple("Info aplikasi", Icons.Default.Info, { about = true }),
                        ).forEach { (label, icon, action) ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(label) }, leadingIcon = { Icon(icon, null) },
                                onClick = { gear = false; action() },
                            )
                        }
                    }
                }
            }

            // Search bar
            if (searching) OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.search_documents), color = onDeskMuted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = onDeskMuted) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Close, "Clear search", tint = onDeskMuted)
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = surfaceColor,
                    unfocusedContainerColor = surfaceColor,
                    focusedBorderColor = settings.accentColor,
                    unfocusedBorderColor = onDesk.copy(alpha = 0.14f),
                    focusedTextColor = onDesk,
                    unfocusedTextColor = onDesk,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("search_documents_input"),
            )

            // Filter chips: All / Favorites / Recent
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("All", "Favorites", "Recent").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = filterTab == idx,
                        onClick = { filterTab = idx },
                        modifier = Modifier.pressScale(),
                        label = { Text(label) },
                        leadingIcon = if (idx == 1) {
                            { Icon(Icons.Default.Star, null, modifier = Modifier.size(15.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = settings.accentColor.copy(alpha = 0.22f),
                            selectedLabelColor = settings.accentColor,
                            selectedLeadingIconColor = settings.accentColor,
                        ),
                    )
                }
                androidx.compose.material3.FilledTonalIconButton(
                    onClick = { searching = !searching; if (!searching) onSearchQueryChange("") },
                    modifier = Modifier.pressScale().size(44.dp),
                ) {
                    Icon(if (searching) Icons.Default.Close else Icons.Default.Search, "Cari dokumen", Modifier.size(26.dp))
                }
            }

            TextButton(onClick = { options = true }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Urutkan berdasarkan ${SORT_NAMES[sort]}" + (if (colorFilter != null) " · filter warna" else "") + " ▼",
                    color = onDesk, fontWeight = FontWeight.Bold,
                )
            }

            if (filteredDocs.isEmpty() && shownFiles.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = surfaceColor,
                            border = BorderStroke(1.dp, onDesk.copy(alpha = 0.12f)),
                            modifier = Modifier.size(68.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (filterTab == 1) Icons.Default.StarBorder else Icons.Default.HistoryEdu,
                                    contentDescription = null,
                                    tint = settings.accentColor,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                        Text(
                            text = when {
                                filterTab == 1 -> "No favorite drafts yet"
                                searchQuery.isNotBlank() -> "No matching drafts"
                                else -> stringResource(R.string.empty_documents_title)
                            },
                            fontFamily = PlayfairDisplayFontFamily,
                            fontSize = 22.sp,
                            color = onDesk,
                        )
                        Text(
                            text = when {
                                filterTab == 1 -> "Tap the star on any draft to pin it here."
                                searchQuery.isNotBlank() -> "Try a different keyword or clear your search."
                                else -> stringResource(R.string.empty_documents_subtitle)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = onDeskMuted,
                        )
                        if (filterTab == 0 && searchQuery.isBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onCreateNew,
                                colors = ButtonDefaults.buttonColors(containerColor = settings.accentColor, contentColor = Color(0xFF1A1610)),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.create_new_document))
                            }
                        }
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val columns = when (view) { 2 -> 3; 3 -> 2; else -> 1 }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        items(shownFiles, key = { it.uri }, span = { GridItemSpan(maxLineSpan) }) { file ->
                            Box(Modifier.animateItem()) {
                                RecentFileRow(
                                    file, surfaceColor, onDesk, onDeskMuted, settings.accentColor,
                                    onOpen = {
                                        context.startActivity(
                                            android.content.Intent(context, com.example.ViewerActivity::class.java)
                                                .setAction(android.content.Intent.ACTION_VIEW)
                                                .setDataAndType(android.net.Uri.parse(file.uri), file.mime)
                                                .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION),
                                        )
                                    },
                                    onRemove = {
                                        RecentFiles.remove(context, file.uri)
                                        recentFiles = RecentFiles.load(context)
                                    },
                                )
                            }
                        }
                        items(filteredDocs, key = { it.id }) { doc ->
                            Box(Modifier.animateItem().then(if (glass) Modifier.padding(horizontal = 8.dp, vertical = 4.dp) else Modifier)) { DocumentCard(
                                document = doc,
                                view = view,
                                glass = glass,
                                stripe = stripes[doc.id]?.let { Color(it) } ?: settings.accentColor,
                                onStripe = { striping = doc },
                                isActive = doc.id == activeDocumentId,
                                surfaceColor = surfaceColor,
                                onDesk = onDesk,
                                onDeskMuted = onDeskMuted,
                                accentColor = settings.accentColor,
                                onClick = { guard(doc) { com.example.data.NoteLock.unlock(doc.id); onOpenDocument(doc) } },
                                onToggleFavorite = { onToggleFavorite(doc) },
                                onShare = { guard(doc) { com.example.data.NoteLock.unlock(doc.id); onShareDocument(doc) } },
                                onRename = { pendingRenameDoc = doc },
                                onDelete = { guard(doc) { pendingDeleteDoc = doc } },
                                onLock = { toggleLock(doc) },
                                style = CardStyles.of(styles, doc.id),
                                onStyle = { styling = doc },
                                onSelect = { selected = doc },
                                onRemind = { reminding = doc.id to doc.title },
                            ) }
                        }
                    }
                }
            }
        }

        if (options) ListOptionsSheet(
            sort, view, colorFilter, stripes.values,
            onSort = { sort = it; homePrefs.edit().putInt("sort", it).apply() },
            onView = { view = it; homePrefs.edit().putInt("view", it).apply() },
            onFilter = { colorFilter = it },
            onDismiss = { options = false },
        )
        striping?.let { doc ->
            StripeDialog(stripes[doc.id], { stripes = Stripes.save(context, doc.id, it); striping = null }, { striping = null })
        }

        if (selected == null) FloatingActionButton(
            onClick = onCreateNew,
            containerColor = settings.accentColor,
            contentColor = Color(0xFF19150F),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .pressScale()
                .testTag("fab_new_document"),
        ) {
            Icon(Icons.Default.Add, stringResource(R.string.create_new_document))
        }
        selected?.let { doc ->
            fun act(action: () -> Unit): () -> Unit = { selected = null; action() }
            SelectionBar(
                Modifier.align(Alignment.BottomCenter),
                listOf(
                    Triple("Kartu", Icons.Default.Palette, act { styling = doc }),
                    Triple("Bagikan", Icons.Default.Share, act { guard(doc) { com.example.data.NoteLock.unlock(doc.id); onShareDocument(doc) } }),
                    Triple("Nama", Icons.Default.DriveFileRenameOutline, act { pendingRenameDoc = doc }),
                    Triple("Hapus", Icons.Default.DeleteOutline, act { guard(doc) { pendingDeleteDoc = doc } }),
                    Triple(if (com.example.data.NoteLock.isLocked(context, doc.id)) "Lepas" else "Kunci", Icons.Default.Lock, act { toggleLock(doc) }),
                    Triple("Pengingat", Icons.Default.Notifications, act { reminding = doc.id to doc.title }),
                    Triple("Batal", Icons.Default.Close, act {}),
                ),
            )
        }
    }

    reminding?.let { (id, title) -> ReminderScreen(id, title) { reminding = null } }
    if (about) InfoDialog { about = false }
    if (backup) AlertDialog(
        onDismissRequest = { backup = false },
        title = { Text("Backup & restore") },
        text = { com.example.ui.components.BackupSection() },
        confirmButton = { TextButton({ backup = false }) { Text("Tutup") } },
    )
    lockAsk?.let { (doc, create, then) ->
        com.example.ui.components.LockDialog(doc.id, doc.title, create, { lockAsk = null }) { lockAsk = null; then() }
    }
    if (themes) AlertDialog(
        onDismissRequest = { themes = false },
        title = { Text("Tema beranda") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Efek kaca (glass blur)", Modifier.weight(1f))
                    androidx.compose.material3.Switch(glass, { changeGlass(it) })
                }
                HOME_THEMES.forEachIndexed { i, t ->
                    TextButton(
                        onClick = { themeIndex = i; homePrefs.edit().putInt("theme", i).apply(); themes = false },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text((if (i == themeIndex) "✓ " else "") + t.name) }
                }
            }
        },
        confirmButton = {},
    )

    styling?.let { doc ->
        CardStyleSheet(
            current = CardStyles.of(styles, doc.id),
            accent = settings.accentColor,
            glass = glass,
            onGlass = { changeGlass(it) },
            onDismiss = { styling = null },
            onPick = { style, everyCard ->
                styles = CardStyles.save(context, doc.id, style, everyCard)
                styling = null
            },
        )
    }

    pendingRenameDoc?.let { doc ->
        RenameDocumentDialog(
            initialTitle = doc.title,
            onDismiss = { pendingRenameDoc = null },
            onConfirm = { newTitle ->
                pendingRenameDoc = null
                onRenameDocument(doc.id, newTitle)
            },
        )
    }

    pendingDeleteDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDoc = null },
            title = { Text(stringResource(R.string.delete_document_title), style = MaterialTheme.typography.headlineMedium) },
            text = { Text("Delete \"${doc.title}\"? ${stringResource(R.string.delete_document_message)}", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = { pendingDeleteDoc = null; com.example.data.NoteLock.remove(context, doc.id); onDeleteDocument(doc.id) },
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text(stringResource(R.string.delete), color = DestructiveRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDoc = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun DocumentCard(
    document: DocumentEntity,
    isActive: Boolean,
    surfaceColor: Color,
    onDesk: Color,
    onDeskMuted: Color,
    accentColor: Color,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    style: String,
    onStyle: () -> Unit,
    onSelect: () -> Unit,
    onRemind: () -> Unit,
    onLock: () -> Unit,
    view: Int,
    glass: Boolean,
    stripe: Color,
    onStripe: () -> Unit,
) {
    val custom = CardStyles.textColor(style)
    val ink = custom ?: onDesk
    val muted = custom?.copy(alpha = 0.78f) ?: onDeskMuted
    val mark = custom ?: accentColor
    val brush = CardStyles.brush(style)
    var menu by remember { mutableStateOf(false) }
    val locked = com.example.data.NoteLock.isLocked(androidx.compose.ui.platform.LocalContext.current, document.id)
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    onSelect()
                },
            )
            .testTag("document_card_${document.id}"),
        shape = if (glass) RoundedCornerShape(18.dp) else androidx.compose.ui.graphics.RectangleShape,
        color = if (glass) surfaceColor.copy(alpha = 0.38f) else surfaceColor,
        border = if (glass) BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)) else null,
    ) {
        val line = onDesk.copy(alpha = 0.16f)
        Box(
            (if (brush != null) Modifier.background(brush, alpha = if (glass) 0.55f else 1f) else Modifier)
                .then(if (glass) Modifier.background(androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f)))) else Modifier)
                .drawWithContent {
                drawContent()
                drawRect(stripe, size = androidx.compose.ui.geometry.Size(7.dp.toPx(), size.height))
                drawLine(line, Offset(0f, size.height), Offset(size.width, size.height), 2.dp.toPx())
            },
        ) {
            if (style.startsWith("i:")) {
                coil.compose.AsyncImage(
                    model = java.io.File(style.drop(2)),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.matchParentSize().then(if (glass) Modifier.blur(12.dp) else Modifier),
                )
                // Shade so the text stays readable on any picture, darkest where the text is.
                Box(
                    Modifier.matchParentSize().background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.40f)),
                        ),
                    ),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = if (view >= 2) 6.dp else 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isActive) Box(Modifier.size(7.dp).clip(CircleShape).background(mark))
                        Text(
                            document.title, style = MaterialTheme.typography.titleMedium, color = ink,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val made = remember(document.createdAt) {
                        java.text.SimpleDateFormat("dd/MM/yy", java.util.Locale.getDefault()).format(java.util.Date(document.createdAt))
                    }
                    if (view == 1) Text(
                        "$made · ${DateFormatter.formatModified(document.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall, color = muted,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    val stats = remember(document.content) { com.example.util.TextStats.compute(document.content) }
                    if (!locked && view == 1) Text(
                        "${stats.words} words · ${stats.characters} chars",
                        style = MaterialTheme.typography.labelSmall, color = muted, maxLines = 1,
                    )
                    val snippet = if (locked) "🔒 Catatan terkunci" else com.example.util.RichTextHelper.toPlain(document.content).trim()
                        .replace(Regex("\\s+"), " ").ifEmpty { "Blank sheet — tap to begin typing." }
                    if (view != 0) Text(
                        snippet, fontFamily = CourierPrimeFontFamily, fontSize = 13.sp, color = ink.copy(alpha = 0.85f),
                        minLines = if (view >= 2) 4 else 1,
                        maxLines = if (view >= 2) 4 else 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (view < 2) IconButton(onClick = onToggleFavorite, modifier = Modifier.pressScale().size(40.dp)) {
                    Icon(
                        imageVector = if (document.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (document.isFavorite) "Remove favorite" else "Favorite",
                        tint = if (document.isFavorite) mark else muted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (view < 2) Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.pressScale().size(40.dp)) {
                        Icon(Icons.Default.MoreVert, "Opsi ${document.title}", tint = muted, modifier = Modifier.size(20.dp))
                    }
                    androidx.compose.material3.DropdownMenu(menu, { menu = false }) {
                        @Composable
                        fun item(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) =
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(label) },
                                leadingIcon = { Icon(icon, null) },
                                onClick = { menu = false; action() },
                            )
                        item("Tampilan kartu", Icons.Default.Palette, onStyle)
                        item("Warna garis", Icons.Default.Palette, onStripe)
                        item("Bagikan", Icons.Default.Share, onShare)
                        item("Ganti nama", Icons.Default.DriveFileRenameOutline, onRename)
                        item("Hapus", Icons.Default.DeleteOutline, onDelete)
                        item("Pengingat", Icons.Default.Notifications, onRemind)
                        item(if (locked) "Hapus kunci" else "Kunci catatan", Icons.Default.Lock, onLock)
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun RecentFileRow(
    file: RecentFile,
    surfaceColor: Color,
    onDesk: Color,
    onDeskMuted: Color,
    accentColor: Color,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .background(surfaceColor)
                .combinedClickable(onClick = onOpen, onLongClick = { menu = true })
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                file.name.substringAfterLast('.', "file").uppercase().take(4),
                style = MaterialTheme.typography.labelLarge, color = accentColor,
                modifier = Modifier.width(48.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(file.name, style = MaterialTheme.typography.titleMedium, color = onDesk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(DateFormatter.formatModified(file.openedAt), style = MaterialTheme.typography.labelSmall, color = onDeskMuted)
            }
        }
        androidx.compose.material3.DropdownMenu(menu, { menu = false }) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text("Hapus dari Recent") },
                onClick = { menu = false; onRemove() },
            )
        }
    }
}
