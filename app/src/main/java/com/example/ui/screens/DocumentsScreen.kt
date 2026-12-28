package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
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
    BackHandler(onBack = onBack)
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Favorites, 2=Recent
    var pendingDeleteDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var pendingRenameDoc by remember { mutableStateOf<DocumentEntity?>(null) }

    val filteredDocs = remember(documents, filterTab) {
        when (filterTab) {
            1 -> documents.filter { it.isFavorite }
            2 -> documents.take(6)
            else -> documents
        }
    }

    val deskColor = settings.backgroundColor
    val surfaceColor = if (settings.isDarkAppearance) Color(0xFF1C1A17) else Color(0xFFF6F2EA)
    val onDesk = if (settings.isDarkAppearance) Color(0xFFF1EBDD) else Color(0xFF231F1A)
    val onDeskMuted = onDesk.copy(alpha = 0.60f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deskColor)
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("documents_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to editor", tint = onDesk)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.documents),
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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenWidgets, modifier = Modifier.testTag("documents_widgets_button")) {
                        Icon(Icons.Default.Widgets, "Android Widgets", tint = onDeskMuted)
                    }
                    TextButton(onClick = onImportTxt, modifier = Modifier.testTag("documents_import_button")) {
                        Icon(Icons.Default.FileUpload, null, tint = settings.accentColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import", style = MaterialTheme.typography.labelLarge, color = settings.accentColor)
                    }
                }
            }

            // Search bar
            OutlinedTextField(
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
            }

            if (filteredDocs.isEmpty()) {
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
                    val columns = if (maxWidth >= 680.dp) 2 else 1
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(filteredDocs, key = { it.id }) { doc ->
                            DocumentCard(
                                document = doc,
                                isActive = doc.id == activeDocumentId,
                                surfaceColor = surfaceColor,
                                onDesk = onDesk,
                                onDeskMuted = onDeskMuted,
                                accentColor = settings.accentColor,
                                onClick = { onOpenDocument(doc) },
                                onToggleFavorite = { onToggleFavorite(doc) },
                                onShare = { onShareDocument(doc) },
                                onRename = { pendingRenameDoc = doc },
                                onDelete = { pendingDeleteDoc = doc },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateNew,
            containerColor = settings.accentColor,
            contentColor = Color(0xFF19150F),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("fab_new_document"),
        ) {
            Icon(Icons.Default.Add, stringResource(R.string.create_new_document))
        }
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
                    onClick = { pendingDeleteDoc = null; onDeleteDocument(doc.id) },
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
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("document_card_${document.id}"),
        shape = RoundedCornerShape(14.dp),
        color = surfaceColor,
        tonalElevation = if (isActive) 4.dp else 1.dp,
        border = BorderStroke(
            width = if (isActive) 1.3.dp else 0.7.dp,
            color = if (isActive) accentColor else onDesk.copy(alpha = 0.12f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isActive) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(accentColor))
                        }
                        Text(
                            text = document.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = onDesk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = DateFormatter.formatModified(document.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = onDeskMuted,
                    )
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (document.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (document.isFavorite) "Remove favorite" else "Favorite",
                        tint = if (document.isFavorite) accentColor else onDeskMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            val snippet = com.example.util.RichTextHelper.toPlain(document.content).trim().ifEmpty { "Blank sheet — tap to begin typing." }
            Text(
                text = snippet,
                fontFamily = CourierPrimeFontFamily,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = if (document.content.isBlank()) onDeskMuted.copy(alpha = 0.6f) else onDesk.copy(alpha = 0.78f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${document.wordCount} words", style = MaterialTheme.typography.labelSmall, color = accentColor.copy(alpha = 0.9f))
                    Text("${document.charCount} chars", style = MaterialTheme.typography.labelSmall, color = onDeskMuted)
                }
                // Date the document was made.
                Text(
                    remember(document.createdAt) {
                        java.text.SimpleDateFormat("dd/MM/yy", java.util.Locale.getDefault()).format(java.util.Date(document.createdAt))
                    },
                    Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = onDeskMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1, softWrap = false,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onShare, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Share, "Share ${document.title}", tint = accentColor, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onRename, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.DriveFileRenameOutline, "Rename ${document.title}", tint = onDeskMuted, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.DeleteOutline, "Delete ${document.title}", tint = onDeskMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
