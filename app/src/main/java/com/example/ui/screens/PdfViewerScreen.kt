package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Desk = Color(0xFF2B241C)
private val Brass = Color(0xFFC9A362)

/** Real page rendering of a PDF, framed in the LNtyping desk style. */
@Composable
fun PdfViewerDialog(uri: Uri, onEditText: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val renderer = remember(uri) {
        runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.let { PdfRenderer(it) }
        }.getOrNull()
    }
    val lock = remember(uri) { Any() }
    var closed by remember(uri) { mutableStateOf(false) }
    DisposableEffect(renderer) {
        onDispose { synchronized(lock) { closed = true; renderer?.close() } }
    }
    var zoom by remember { mutableFloatStateOf(1f) }
    val list = rememberLazyListState()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Desk).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Tutup", color = Brass, fontFamily = FontFamily.Serif) }
                Text(
                    if (renderer == null) "" else "Hal. ${list.firstVisibleItemIndex + 1} / ${renderer.pageCount}",
                    color = Color(0xFFF1E6CC), fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f) }) { Text("−", color = Brass) }
                TextButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(3f) }) { Text("+", color = Brass) }
                TextButton(onClick = onEditText) { Text("Edit teks", color = Brass) }
            }
            if (renderer == null) {
                Text("PDF tidak bisa dibuka (mungkin terkunci).", color = Color.White, modifier = Modifier.padding(24.dp))
                return@Column
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val pageWidth = maxWidth * zoom
                LazyColumn(
                    state = list,
                    modifier = Modifier.horizontalScroll(rememberScrollState()).width(pageWidth).fillMaxHeight(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(renderer.pageCount) { index ->
                        val bitmap by produceState<Bitmap?>(null, uri, index) {
                            value = withContext(Dispatchers.IO) {
                                synchronized(lock) {
                                    if (closed) null else runCatching {
                                        renderer.openPage(index).use { page ->
                                            val w = 1600
                                            val h = w * page.height / page.width
                                            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                                                it.eraseColor(android.graphics.Color.WHITE)
                                                page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                            }
                                        }
                                    }.getOrNull()
                                }
                            }
                        }
                        val image = bitmap
                        if (image == null) {
                            Box(Modifier.fillMaxWidth().aspectRatio(0.707f).background(Color(0xFFF4ECDA)))
                        } else {
                            Image(image.asImageBitmap(), "Halaman ${index + 1}", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                        }
                    }
                }
            }
        }
    }
}
