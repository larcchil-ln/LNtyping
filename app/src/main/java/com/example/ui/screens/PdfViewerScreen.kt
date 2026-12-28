package com.example.ui.screens

import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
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
            // A local copy is always seekable, which PdfRenderer requires.
            val file = java.io.File(context.cacheDir, "viewer.pdf")
            file.delete()
            context.contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
        }.getOrNull()
    }
    val lock = remember(uri) { Any() }
    var closed by remember(uri) { mutableStateOf(false) }
    DisposableEffect(renderer) {
        onDispose { synchronized(lock) { closed = true; renderer?.close() } }
    }
    // Rendered pages are kept, so scrolling back does not flash blank.
    val cache = remember(uri) {
        object : LruCache<Int, Bitmap>((Runtime.getRuntime().maxMemory() / 4).toInt()) {
            override fun sizeOf(key: Int, value: Bitmap) = value.byteCount
        }
    }
    val renderWidth = (context.resources.displayMetrics.widthPixels * 3 / 2).coerceAtMost(1800)
    fun render(index: Int): Bitmap? = synchronized(lock) {
        cache.get(index) ?: if (closed || renderer == null) null else runCatching {
            renderer.openPage(index).use { page ->
                val height = (renderWidth.toLong() * page.height / page.width).toInt()
                Bitmap.createBitmap(renderWidth, height, Bitmap.Config.ARGB_8888).also {
                    it.eraseColor(android.graphics.Color.WHITE)
                    page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    cache.put(index, it)
                }
            }
        }.getOrNull()
    }
    var zoom by remember { mutableFloatStateOf(1f) }
    val list = rememberLazyListState()
    val sideways = rememberScrollState()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Desk).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Tutup", color = Brass, fontFamily = FontFamily.Serif) }
                Text(
                    if (renderer == null) "" else "Hal. ${list.firstVisibleItemIndex + 1} / ${renderer.pageCount}",
                    color = Color(0xFFF1E6CC), fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f) }) { Text("−", color = Brass) }
                TextButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(4f) }) { Text("+", color = Brass) }
                TextButton(onClick = onEditText) { Text("Edit teks", color = Brass) }
            }
            if (renderer == null) {
                Text("PDF tidak bisa dibuka (mungkin terkunci).", color = Color.White, modifier = Modifier.padding(24.dp))
                return@Column
            }
            BoxWithConstraints(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.count { it.pressed } >= 2) {
                                val old = zoom
                                zoom = (old * event.calculateZoom()).coerceIn(1f, 4f)
                                val factor = zoom / old
                                val focus = event.calculateCentroid()
                                val pan = event.calculatePan()
                                if (focus != Offset.Unspecified) {
                                    sideways.dispatchRawDelta((sideways.value + focus.x) * (factor - 1) - pan.x)
                                    list.dispatchRawDelta((list.firstVisibleItemScrollOffset + focus.y) * (factor - 1) - pan.y)
                                }
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
            ) {
                val pageWidth = maxWidth * zoom
                LazyColumn(
                    state = list,
                    modifier = Modifier.horizontalScroll(sideways).width(pageWidth).fillMaxHeight(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(renderer.pageCount) { index ->
                        val bitmap by produceState<Bitmap?>(cache.get(index), uri, index) {
                            if (value == null) value = withContext(Dispatchers.IO) { render(index) }
                        }
                        val image = bitmap
                        if (image == null) {
                            Box(Modifier.fillMaxWidth().aspectRatio(0.707f).background(Color(0xFFF4ECDA)), contentAlignment = Alignment.Center) {
                                Text("Memuat halaman ${index + 1}…", color = Desk, fontFamily = FontFamily.Serif)
                            }
                        } else {
                            Image(image.asImageBitmap(), "Halaman ${index + 1}", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                        }
                    }
                }
            }
        }
    }
}
