@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import androidx.compose.foundation.pager.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.tom_roush.pdfbox.text.TextPosition
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import kotlin.concurrent.thread
import android.content.*
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.*
import android.print.*
import android.provider.OpenableColumns
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import androidx.core.content.FileProvider
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.OutputStream
import kotlinx.coroutines.*

private val Paper = Color(0xFFFBF8F1)
private val Ink = Color(0xFF2B241C)
private val Brass = Color(0xFFC9A362)
private val Gap = Color(0xFF141414)
private val Panel = Color(0xFF3A3530)

/** A pen or highlighter line; points are fractions of the page. */
private data class Mark(val page: Int, val marker: Boolean, val points: List<Offset>)
private enum class Tool { PEN, MARKER, ERASER }

private fun markColor(marker: Boolean) = if (marker) Color(0x66FFD400) else Color(0xFF1F5FD0)
private fun markWidth(marker: Boolean) = if (marker) 0.025f else 0.004f

/**
 * Every page is rendered once before the document is shown: a screen-width JPEG on disk
 * plus a small preview kept in memory, so scrolling never meets an empty page.
 */
private class Pages(private val context: Context, private val file: File, private val screen: Int, key: String) {
    private val renderer = PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
    private var closed = false
    val count = renderer.pageCount
    val ratios = mutableStateMapOf<Int, Float>()
    val previews = arrayOfNulls<Bitmap>(count)
    private val folder = File(context.cacheDir, "pdf_pages/$key").apply {
        parentFile?.listFiles()?.filter { it.name != key }?.forEach { it.deleteRecursively() }
        mkdirs()
    }
    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 6).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    private fun system(index: Int, wanted: Int): Bitmap = renderer.openPage(index).use { page ->
        val ratio = page.width.toFloat() / page.height
        val width = wanted.coerceAtMost(kotlin.math.sqrt(10_000_000f * ratio).toInt())
        Bitmap.createBitmap(width, (width / ratio).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888).also {
            it.eraseColor(android.graphics.Color.WHITE)
            page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        }
    }

    /** Second engine for pages the system renderer cannot draw. */
    private fun fallback(index: Int, wanted: Int): Bitmap {
        PDFBoxResourceLoader.init(context.applicationContext)
        return PDDocument.load(file).use { doc ->
            val page = doc.getPage(index)
            val width = if (page.rotation % 180 == 0) page.cropBox.width else page.cropBox.height
            com.tom_roush.pdfbox.rendering.PDFRenderer(doc).renderImage(index, wanted.coerceAtMost(1600) / width)
        }
    }

    /** Tries full size, then half size, then the second engine. */
    private fun draw(index: Int, wanted: Int): Bitmap? =
        runCatching { system(index, wanted) }
            .recoverCatching { cache.evictAll(); system(index, wanted / 2) }
            .recoverCatching { fallback(index, wanted / 2) }
            .getOrNull()

    /** Page shapes are cheap to read, so the document can be shown right away. */
    @Synchronized
    fun measure() {
        for (i in 0 until count) if (!closed) runCatching {
            renderer.openPage(i).use { ratios[i] = it.width.toFloat() / it.height }
        }
    }

    private fun keep(index: Int, full: Bitmap) {
        val small = if (count > 250) 160 else 280
        previews[index] = Bitmap.createScaledBitmap(full, small, (small * full.height / full.width).coerceAtLeast(1), true)
            .copy(Bitmap.Config.RGB_565, false)
    }

    @Synchronized
    fun load(index: Int): Bitmap? {
        if (closed) return null
        cache.get("$index")?.let { return it }
        val jpg = File(folder, "$index.jpg")
        val bitmap = BitmapFactory.decodeFile(jpg.path) ?: draw(index, screen)?.also { full ->
            runCatching { jpg.outputStream().use { full.compress(Bitmap.CompressFormat.JPEG, 95, it) } }
        } ?: return null
        cache.put("$index", bitmap)
        if (previews[index] == null) keep(index, bitmap)
        return bitmap
    }

    fun cached(index: Int): Bitmap? = cache.get("$index") ?: previews[index]

    /** Draws only the part on screen, at exactly screen pixels, so any zoom stays sharp. */
    @Synchronized
    fun patch(index: Int, pageWidth: Int, area: android.graphics.Rect): Bitmap? = if (closed) null else runCatching {
        renderer.openPage(index).use { page ->
            val scale = pageWidth.toFloat() / page.width
            val matrix = android.graphics.Matrix().apply {
                setScale(scale, scale)
                postTranslate(-area.left.toFloat(), -area.top.toFloat())
            }
            Bitmap.createBitmap(area.width(), area.height(), Bitmap.Config.ARGB_8888).also {
                it.eraseColor(android.graphics.Color.WHITE)
                page.render(it, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        }
    }.getOrNull()

    @Synchronized
    fun close() { if (!closed) { closed = true; renderer.close() } }
}

private data class Hit(val page: Int, val boxes: List<android.graphics.RectF>)
private class PageText(val text: String, val spots: List<android.graphics.RectF?>)

/** Text of every page with the place of each character, as fractions of the page. */
private fun readText(context: Context, file: File): List<PageText> {
    PDFBoxResourceLoader.init(context.applicationContext)
    return PDDocument.load(file).use { doc ->
        val text = StringBuilder()
        val spots = mutableListOf<android.graphics.RectF?>()
        var width = 1f
        var height = 1f
        fun gap() { text.append(' '); spots.add(null) }
        val stripper = object : PDFTextStripper() {
            override fun writeString(string: String, positions: MutableList<TextPosition>) {
                positions.forEach { p ->
                    val box = android.graphics.RectF(
                        p.xDirAdj / width, (p.yDirAdj - p.heightDir * 1.3f) / height,
                        (p.xDirAdj + p.widthDirAdj) / width, (p.yDirAdj + p.heightDir * 0.4f) / height,
                    )
                    p.unicode.forEach { text.append(it); spots.add(box) }
                }
            }
            override fun writeWordSeparator() = gap()
            override fun writeLineSeparator() = gap()
        }
        stripper.sortByPosition = true
        (0 until doc.numberOfPages).map { i ->
            val page = doc.getPage(i)
            val turned = page.rotation % 180 != 0
            width = if (turned) page.cropBox.height else page.cropBox.width
            height = if (turned) page.cropBox.width else page.cropBox.height
            text.clear(); spots.clear()
            stripper.startPage = i + 1; stripper.endPage = i + 1
            stripper.getText(doc)
            PageText(text.toString(), spots.toList())
        }
    }
}

private fun findHits(pages: List<PageText>, query: String): List<Hit> = pages.flatMapIndexed { index, page ->
    generateSequence(page.text.indexOf(query, 0, true).takeIf { it >= 0 }) { from ->
        page.text.indexOf(query, from + query.length, true).takeIf { it >= 0 }
    }.map { from ->
        // One box per printed line of the match.
        val lines = page.spots.subList(from, (from + query.length).coerceAtMost(page.spots.size))
            .filterNotNull().groupBy { (it.bottom * 200).toInt() }.values
        Hit(index, lines.map { line -> android.graphics.RectF(line.first()).apply { line.forEach { union(it) } } })
    }.toList()
}

/** Whole page underneath, with a pixel-exact patch of the visible part on top when zoomed. */
@Composable
private fun PageImage(doc: Pages, index: Int) {
    var base by remember(doc, index) { mutableStateOf(doc.cached(index)) }
    var broken by remember(doc, index) { mutableStateOf(false) }
    var attempt by remember(doc, index) { mutableIntStateOf(0) }
    var view by remember { mutableStateOf<Pair<Int, android.graphics.Rect>?>(null) }
    var sharp by remember(doc, index) { mutableStateOf<Pair<android.graphics.RectF, Bitmap>?>(null) }
    val screen = LocalContext.current.resources.displayMetrics.widthPixels
    LaunchedEffect(doc, index, attempt) {
        val next = withContext(Dispatchers.IO) { doc.load(index) }
        if (next != null) base = next
        broken = base == null
    }
    LaunchedEffect(view) {
        val (width, area) = view ?: return@LaunchedEffect
        if (width <= screen * 1.02f) { sharp = null; return@LaunchedEffect }
        delay(120) // wait until the fingers settle
        val bitmap = withContext(Dispatchers.IO) { doc.patch(index, width, area) } ?: return@LaunchedEffect
        val height = width / (doc.ratios[index] ?: 0.707f)
        sharp = android.graphics.RectF(area.left / width.toFloat(), area.top / height, area.right / width.toFloat(), area.bottom / height) to bitmap
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned {
        val origin = it.positionInWindow()
        val seen = it.boundsInWindow()
        val area = android.graphics.Rect(
            (seen.left - origin.x).toInt(), (seen.top - origin.y).toInt(),
            (seen.right - origin.x).toInt(), (seen.bottom - origin.y).toInt(),
        )
        view = if (area.width() > 0 && area.height() > 0) it.size.width to area else null
    }) {
        base?.let { Image(it.asImageBitmap(), "Halaman ${index + 1}", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
        Canvas(Modifier.fillMaxSize()) {
            sharp?.let { (r, bitmap) ->
                drawImage(
                    bitmap.asImageBitmap(),
                    dstOffset = IntOffset((r.left * size.width).roundToInt(), (r.top * size.height).roundToInt()),
                    dstSize = IntSize((r.width() * size.width).roundToInt(), (r.height() * size.height).roundToInt()),
                )
            }
        }
        if (broken) TextButton(onClick = { broken = false; attempt++ }, modifier = Modifier.align(Alignment.Center)) {
            Text("Halaman ${index + 1} gagal dimuat. Ketuk untuk coba lagi.", color = Ink)
        }
    }
}

/** One page at a time: swipe to the next, pinch or double tap to zoom. */
@Composable
private fun SoloPages(doc: Pages, start: Int, marks: List<Mark>, onClose: (Int) -> Unit) {
    val pager = rememberPagerState(start) { doc.count }
    var zoom by remember { mutableFloatStateOf(1f) }
    var shift by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(pager.currentPage) { zoom = 1f; shift = Offset.Zero }
    var controls by remember { mutableStateOf(true) }
    LaunchedEffect(controls, pager.currentPage) { if (controls) { delay(2500); controls = false } }
    var host = LocalContext.current
    while (host is ContextWrapper && host !is android.app.Activity) host = host.baseContext
    val activity = host as? android.app.Activity
    DisposableEffect(Unit) { onDispose { activity?.requestedOrientation = -1 } }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, userScrollEnabled = zoom <= 1.01f, pageSpacing = 16.dp) { index ->
            BoxWithConstraints(
                Modifier.fillMaxSize().clipToBounds()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { controls = !controls }, onDoubleTap = { zoom = if (zoom > 1.01f) 1f else 2.5f; shift = Offset.Zero })
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } >= 2 || zoom > 1.01f) {
                                    val old = zoom
                                    zoom = (old * event.calculateZoom()).coerceIn(1f, 5f)
                                    val centre = event.calculateCentroid()
                                    if (centre != Offset.Unspecified) {
                                        val focus = centre - Offset(size.width / 2f, size.height / 2f)
                                        val next = focus - (focus - shift) * (zoom / old) + event.calculatePan()
                                        val x = size.width * (zoom - 1) / 2
                                        val y = size.height * (zoom - 1) / 2
                                        shift = Offset(next.x.coerceIn(-x, x), next.y.coerceIn(-y, y))
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                val ratio = doc.ratios[index] ?: 0.707f
                val fit = minOf(maxWidth, maxHeight * ratio)
                val on = index == pager.currentPage
                val z = if (on) zoom else 1f
                Box(Modifier.offset { if (on) IntOffset(shift.x.roundToInt(), shift.y.roundToInt()) else IntOffset.Zero }
                    .requiredSize(fit * z, fit * z / ratio).background(Color.White)) {
                    PageImage(doc, index)
                    Canvas(Modifier.fillMaxSize()) {
                        marks.filter { it.page == index }.forEach { mark ->
                            val path = Path()
                            path.moveTo(mark.points[0].x * size.width, mark.points[0].y * size.height)
                            mark.points.forEach { path.lineTo(it.x * size.width, it.y * size.height) }
                            drawPath(path, markColor(mark.marker), style = Stroke(markWidth(mark.marker) * size.width, cap = StrokeCap.Round))
                        }
                    }
                }
            }
        }
        if (controls) Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp)
                .background(Color(0xCC2B241C), RoundedCornerShape(50)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.Default.Close, "Keluar", Color.White) { onClose(pager.currentPage) }
            Text("${pager.currentPage + 1} / ${doc.count}", color = Color.White, modifier = Modifier.padding(horizontal = 12.dp))
            IconAction(Icons.Default.ScreenRotation, "Putar layar", Color.White) {
                // 6 = sensor landscape, 7 = sensor portrait
                val wide = activity?.resources?.configuration?.orientation == 2
                activity?.requestedOrientation = if (wide) 7 else 6
            }
        }
    }
}

/** Writes the marks on top of the original pages, so text stays vector sharp. */
private fun export(context: Context, source: File, marks: List<Mark>, out: OutputStream) {
    if (marks.isEmpty()) { source.inputStream().use { it.copyTo(out) }; return }
    PDFBoxResourceLoader.init(context.applicationContext)
    PDDocument.load(source).use { doc ->
        marks.groupBy { it.page }.forEach { (index, list) ->
            val page = doc.getPage(index)
            val box = page.cropBox
            val turn = ((page.rotation % 360) + 360) % 360
            val shown = if (turn % 180 == 0) box.width else box.height
            fun map(p: Offset): Pair<Float, Float> {
                val (u, v) = when (turn) {
                    90 -> p.y to p.x
                    180 -> (1 - p.x) to p.y
                    270 -> (1 - p.y) to (1 - p.x)
                    else -> p.x to (1 - p.y)
                }
                return (box.lowerLeftX + u * box.width) to (box.lowerLeftY + v * box.height)
            }
            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { stream ->
                stream.setLineCapStyle(1)
                stream.setLineJoinStyle(1)
                list.forEach { mark ->
                    stream.saveGraphicsState()
                    stream.setGraphicsStateParameters(PDExtendedGraphicsState().apply {
                        strokingAlphaConstant = if (mark.marker) 0.4f else 1f
                    })
                    if (mark.marker) stream.setStrokingColor(255, 212, 0) else stream.setStrokingColor(31, 95, 208)
                    stream.setLineWidth(markWidth(mark.marker) * shown)
                    map(mark.points.first()).let { stream.moveTo(it.first, it.second) }
                    mark.points.forEach { p -> map(p).let { stream.lineTo(it.first, it.second) } }
                    stream.stroke()
                    stream.restoreGraphicsState()
                }
            }
        }
        doc.save(out)
    }
}

private fun printFile(context: Context, file: File, name: String) {
    var host = context
    while (host is ContextWrapper && host !is android.app.Activity) host = host.baseContext
    val manager = host.getSystemService(Context.PRINT_SERVICE) as PrintManager
    manager.print(name, object : PrintDocumentAdapter() {
        override fun onLayout(old: PrintAttributes?, new: PrintAttributes, cancel: CancellationSignal?, callback: LayoutResultCallback, extras: Bundle?) {
            callback.onLayoutFinished(PrintDocumentInfo.Builder(name).build(), true)
        }
        override fun onWrite(ranges: Array<out PageRange>, target: ParcelFileDescriptor, cancel: CancellationSignal?, callback: WriteResultCallback) {
            runCatching {
                ParcelFileDescriptor.AutoCloseOutputStream(target).use { out -> file.inputStream().use { it.copyTo(out) } }
            }.onSuccess { callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES)) }
                .onFailure { callback.onWriteFailed(it.message) }
        }
    }, null)
}

@Composable
private fun IconAction(icon: ImageVector, label: String, tint: Color = Ink, onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(icon, label, tint = tint) }
}

@Composable
fun PdfViewerDialog(uri: Uri, onEditText: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val source = remember(uri) { File(context.cacheDir, "viewer.pdf") }
    val name = remember(uri) {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull()?.removeSuffix(".pdf") ?: "Dokumen PDF"
    }
    var pages by remember(uri) { mutableStateOf<Pages?>(null) }
    var failed by remember(uri) { mutableStateOf(false) }
    var prepared by remember(uri) { mutableIntStateOf(0) }
    var total by remember(uri) { mutableIntStateOf(0) }
    val screenWidth = context.resources.displayMetrics.widthPixels
    LaunchedEffect(uri) {
        var opened: Pages? = null
        var handedOver = false
        try {
            withContext(Dispatchers.IO) {
                source.delete()
                context.contentResolver.openInputStream(uri)!!.use { i -> source.outputStream().use { i.copyTo(it) } }
                val doc = Pages(context, source, screenWidth, "${name.hashCode()}_${source.length()}").also { opened = it }
                doc.measure()
                doc.load(0)
            }
            pages = opened
            handedOver = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        } finally {
            if (!handedOver) opened?.let { thread { it.close() } }
        }
    }
    DisposableEffect(pages) { val open = pages; onDispose { if (open != null) thread { open.close() } } }

    var zoom by remember { mutableFloatStateOf(1f) }
    var solo by remember { mutableStateOf<Int?>(null) }
    var flash by remember { mutableStateOf<Int?>(null) }
    var blink by remember { mutableStateOf(false) }
    LaunchedEffect(flash) {
        if (flash != null) { repeat(7) { blink = it % 2 == 0; delay(280) }; flash = null; blink = false }
    }
    var hits by remember(uri) { mutableStateOf(listOf<Hit>()) }
    var hit by remember(uri) { mutableIntStateOf(0) }
    var texts by remember(uri) { mutableStateOf<List<PageText>?>(null) }
    var searched by remember(uri) { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val pan = rememberScrollState()
    var horizontal by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var viewMenu by remember { mutableStateOf(false) }
    var sorter by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    var tool by remember { mutableStateOf(Tool.PEN) }
    var marks by remember(uri) { mutableStateOf(listOf<Mark>()) }
    var undo by remember(uri) { mutableStateOf(listOf<List<Mark>>()) }
    var redo by remember(uri) { mutableStateOf(listOf<List<Mark>>()) }
    var saved by remember(uri) { mutableStateOf(listOf<Mark>()) }
    var confirmClose by remember { mutableStateOf(false) }
    LaunchedEffect(pages) {
        val doc = pages ?: return@LaunchedEffect
        total = doc.count
        val left = (0 until doc.count).toMutableSet()
        while (left.isNotEmpty()) {
            // Nearest to what is being read comes first.
            val here = list.firstVisibleItemIndex
            val next = left.minByOrNull { kotlin.math.abs(it - here) }!!
            withContext(Dispatchers.IO) { doc.load(next) }
            left.remove(next)
            prepared = doc.count - left.size
            delay(40)
        }
    }
    fun change(next: List<Mark>) { if (next != marks) { undo = undo + listOf(marks); redo = emptyList(); marks = next } }
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { target ->
        if (target != null) scope.launch {
            val snapshot = marks
            val result = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(target, "wt")!!.use { export(context, source, snapshot, it) } }
            }
            if (result.isSuccess) saved = snapshot
            toast(if (result.isSuccess) "Tersimpan" else "Gagal menyimpan")
        }
    }
    fun withCopy(action: (File) -> Unit) = scope.launch {
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(context.cacheDir, "shared_pdf/${name.replace('/', '_')}.pdf")
                file.parentFile?.mkdirs()
                file.outputStream().use { export(context, source, marks, it) }
                file
            }
        }.onSuccess(action).onFailure { toast("Gagal menyiapkan file") }
    }
    fun close() {
        when {
            solo != null -> solo = null
            sorter -> sorter = false
            query != null -> { query = null; hits = emptyList(); searched = "" }
            marks != saved -> confirmClose = true
            else -> onDismiss()
        }
    }

    Dialog(onDismissRequest = { close() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        LaunchedEffect(solo != null) {
            (view.parent as? DialogWindowProvider)?.window?.let {
                it.setLayout(-1, -1)
                if (Build.VERSION.SDK_INT >= 28) it.attributes = it.attributes.apply { layoutInDisplayCutoutMode = 1 }
                val bars = WindowInsetsControllerCompat(it, view)
                bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (solo != null) bars.hide(WindowInsetsCompat.Type.systemBars()) else bars.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        val doc = pages
        val current by remember { derivedStateOf { list.firstVisibleItemIndex } }
        LaunchedEffect(doc, current) {
            if (doc != null) withContext(Dispatchers.IO) {
                listOf(current + 1, current + 2, current - 1, current + 3).filter { it in 0 until doc.count }
                    .forEach { ensureActive(); doc.load(it) }
            }
        }
        Column(Modifier.fillMaxSize().background(Paper).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                IconAction(Icons.Default.ArrowBack, "Kembali") { close() }
                val q = query
                if (q != null) {
                    fun go(number: Int) {
                        hit = number
                        val target = hits[number]
                        scope.launch {
                            val info = list.layoutInfo
                            val width = context.resources.displayMetrics.widthPixels * zoom
                            val box = target.boxes.firstOrNull()
                            if (horizontal || box == null) list.scrollToItem(target.page) else {
                                val height = width / (doc?.ratios?.get(target.page) ?: 0.707f)
                                list.scrollToItem(target.page, (box.centerY() * height - info.viewportSize.height / 2).toInt().coerceAtLeast(0))
                                pan.scrollTo((box.centerX() * width - info.viewportSize.width / (2 * zoom)).toInt().coerceAtLeast(0))
                            }
                        }
                    }
                    fun search() {
                        if (q.isBlank() || searching) return
                        if (q == searched && hits.isNotEmpty()) { go((hit + 1) % hits.size); return }
                        searching = true
                        scope.launch {
                            val all = texts ?: withContext(Dispatchers.IO) { runCatching { readText(context, source) }.getOrNull() }
                                .also { texts = it }
                            hits = if (all == null) emptyList() else findHits(all, q.trim())
                            searched = q
                            searching = false
                            if (hits.isEmpty()) toast("Tidak ditemukan") else go(hits.indexOfFirst { it.page >= current }.coerceAtLeast(0))
                        }
                    }
                    BasicTextField(
                        q, { query = it }, Modifier.weight(1f), singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ink),
                        cursorBrush = SolidColor(Brass),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { search() }),
                        decorationBox = { field ->
                            Row(
                                Modifier.height(44.dp).background(Color(0xFFEFE8D8), RoundedCornerShape(50)).padding(start = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (searching) CircularProgressIndicator(Modifier.size(18.dp), color = Brass, strokeWidth = 2.dp)
                                else Icon(Icons.Default.Search, null, Modifier.size(20.dp), tint = Color.Gray)
                                Box(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                    if (q.isEmpty()) Text("Cari di dokumen", color = Color.Gray)
                                    field()
                                }
                                if (q.isNotEmpty()) IconAction(Icons.Default.Close, "Hapus", Color.Gray) {
                                    query = ""; hits = emptyList(); searched = ""
                                }
                            }
                        },
                    )
                    if (hits.isNotEmpty() && q == searched) {
                        Text("${hit + 1}/${hits.size}", color = Ink)
                        IconAction(Icons.Default.KeyboardArrowUp, "Sebelumnya") { go((hit - 1 + hits.size) % hits.size) }
                    }
                    IconAction(Icons.Default.KeyboardArrowDown, "Cari berikutnya") { search() }
                } else {
                    Text(name, Modifier.weight(1f), color = Ink, fontFamily = FontFamily.Serif, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge)
                    if (editing) TextButton(onClick = { saver.launch("$name.pdf") }) { Text("Simpan", color = Ink) }
                    IconAction(Icons.Default.Edit, "Edit", if (editing) Brass else Ink) { editing = !editing }
                    if (!editing) IconAction(Icons.Default.Search, "Cari") { query = "" }
                }
                Box {
                    IconAction(Icons.Default.MoreVert, "Menu") { menu = true }
                    DropdownMenu(menu, { menu = false }, Modifier.background(Panel).width(240.dp)) {
                        @Composable
                        fun item(label: String, action: () -> Unit) = DropdownMenuItem(
                            text = { Text(label, color = Color.White) }, onClick = { menu = false; action() },
                        )
                        item("▤  Penyortir halaman") { sorter = true }
                        item("⚙  Tampilan halaman") { viewMenu = true }
                        HorizontalDivider(color = Color.Gray)
                        item("Layar penuh") { solo = current }
                        item("Simpan sebagai file") { saver.launch("$name.pdf") }
                        item("Cetak") { withCopy { printFile(context, it, name) } }
                        item("Edit teks") { onEditText() }
                        HorizontalDivider(color = Color.Gray)
                        item("Bagikan") {
                            withCopy {
                                val link = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
                                val send = Intent(Intent.ACTION_SEND).setType("application/pdf")
                                    .putExtra(Intent.EXTRA_STREAM, link).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                send.clipData = ClipData.newRawUri("", link)
                                context.startActivity(Intent.createChooser(send, "Bagikan PDF"))
                            }
                        }
                    }
                    DropdownMenu(viewMenu, { viewMenu = false }, Modifier.background(Panel)) {
                        Text("Arah gulir", Modifier.padding(horizontal = 16.dp), color = Color.White)
                        listOf(false to "↕  Vertikal", true to "↔  Horizontal").forEach { (value, label) ->
                            DropdownMenuItem(
                                text = { Text(label, color = if (horizontal == value) Color(0xFFFF7A5C) else Color.White) },
                                onClick = { horizontal = value; viewMenu = false },
                            )
                        }
                    }
                }
            }

            if (doc != null && prepared < total) LinearProgressIndicator(
                progress = { prepared.toFloat() / total }, modifier = Modifier.fillMaxWidth().height(2.dp), color = Brass,
            )
            if (doc == null) {
                Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (failed) "PDF tidak bisa dibuka (mungkin terkunci)."
                        else if (total == 0) "Membuka PDF…" else "Menyiapkan halaman $prepared dari $total",
                        color = Ink, fontFamily = FontFamily.Serif,
                    )
                    if (!failed && total > 0) LinearProgressIndicator(
                        progress = { prepared.toFloat() / total },
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp), color = Brass,
                    )
                }
                return@Column
            }

            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().background(Gap).pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.count { it.pressed } >= 2) {
                                val old = zoom
                                zoom = (old * event.calculateZoom()).coerceIn(1f, 4f)
                                val factor = zoom / old
                                val focus = event.calculateCentroid()
                                val move = event.calculatePan()
                                if (focus != Offset.Unspecified) {
                                    val x = if (horizontal) list.firstVisibleItemScrollOffset else pan.value
                                    val y = if (horizontal) pan.value else list.firstVisibleItemScrollOffset
                                    val dx = (x + focus.x) * (factor - 1) - move.x
                                    val dy = (y + focus.y) * (factor - 1) - move.y
                                    pan.dispatchRawDelta(if (horizontal) dy else dx)
                                    list.dispatchRawDelta(if (horizontal) dx else dy)
                                }
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
            ) {
                val pageWidth = maxWidth * zoom
                val page: @Composable (Int) -> Unit = { index ->
                    Box(Modifier.width(pageWidth).aspectRatio(doc.ratios[index] ?: 0.707f).background(Color.White)) {
                        PageImage(doc, index)
                        Canvas(Modifier.fillMaxSize()) {
                            hits.forEachIndexed { number, found ->
                                if (found.page == index) found.boxes.forEach {
                                    drawRect(
                                        if (number == hit) Color(0x88FF7A00) else Color(0x55FFE000),
                                        Offset(it.left * size.width, it.top * size.height),
                                        androidx.compose.ui.geometry.Size(it.width() * size.width, it.height() * size.height),
                                    )
                                }
                            }
                            if (flash == index && blink) {
                                drawRect(Color(0x33FF7A5C))
                                drawRect(Color(0xFFFF7A5C), style = Stroke(6.dp.toPx()))
                            }
                        }
                        var live by remember { mutableStateOf(listOf<Offset>()) }
                        Canvas(
                            Modifier.fillMaxSize().pointerInput(editing, tool, index) {
                                if (!editing) detectTapGestures(onTap = { solo = index }) else awaitEachGesture {
                                    fun norm(p: Offset) = Offset(p.x / size.width, p.y / size.height)
                                    val down = awaitFirstDown()
                                    down.consume()
                                    var line = listOf(norm(down.position))
                                    var pinched = false
                                    val before = marks
                                    var erased = before
                                    do {
                                        val event = awaitPointerEvent()
                                        if (event.changes.count { it.pressed } > 1) pinched = true
                                        val finger = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!pinched) {
                                            line = line + norm(finger.position)
                                            if (tool == Tool.ERASER) {
                                                erased = erased.filterNot { m ->
                                                    m.page == index && m.points.any {
                                                        Offset(it.x * size.width - finger.position.x, it.y * size.height - finger.position.y)
                                                            .getDistance() < 18.dp.toPx()
                                                    }
                                                }
                                                marks = erased
                                            } else live = line
                                            finger.consume()
                                        }
                                    } while (event.changes.any { it.pressed })
                                    live = emptyList()
                                    if (tool == Tool.ERASER) { marks = before; change(erased) }
                                    else if (!pinched) change(before + Mark(index, tool == Tool.MARKER, line))
                                }
                            },
                        ) {
                            fun draw(points: List<Offset>, marker: Boolean) {
                                if (points.isEmpty()) return
                                val path = Path()
                                path.moveTo(points[0].x * size.width, points[0].y * size.height)
                                points.forEach { path.lineTo(it.x * size.width, it.y * size.height) }
                                drawPath(path, markColor(marker), style = Stroke(markWidth(marker) * size.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            marks.filter { it.page == index }.forEach { draw(it.points, it.marker) }
                            draw(live, tool == Tool.MARKER)
                        }
                        Text("${index + 1}/${doc.count}", Modifier.align(Alignment.BottomEnd).padding(12.dp), color = Color.Gray)
                    }
                }
                val snap = rememberSnapFlingBehavior(remember(list) {
                    val base = SnapLayoutInfoProvider(list)
                    object : SnapLayoutInfoProvider by base {
                        // No momentum: a flick stops at the neighbouring page.
                        override fun calculateApproachOffset(velocity: Float, decayOffset: Float) = 0f
                    }
                })
                val free = ScrollableDefaults.flingBehavior()
                if (horizontal) {
                    LazyRow(Modifier.fillMaxSize().verticalScroll(pan), list, flingBehavior = if (zoom <= 1.01f) snap else free,
                        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        items(doc.count) { page(it) }
                    }
                } else {
                    LazyColumn(Modifier.horizontalScroll(pan).width(pageWidth).fillMaxHeight(), list,
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(doc.count) { page(it) }
                    }
                }

            }

            if (editing) Row(Modifier.fillMaxWidth().background(Gap), horizontalArrangement = Arrangement.SpaceEvenly) {
                fun tint(t: Tool) = if (tool == t) Brass else Color.White
                IconAction(Icons.Default.Brush, "Pena", tint(Tool.PEN)) { tool = Tool.PEN }
                IconAction(Icons.Default.BorderColor, "Stabilo", tint(Tool.MARKER)) { tool = Tool.MARKER }
                IconAction(Icons.Default.AutoFixOff, "Penghapus", tint(Tool.ERASER)) { tool = Tool.ERASER }
                IconAction(Icons.Default.Undo, "Urungkan", if (undo.isEmpty()) Color.Gray else Color.White) {
                    undo.lastOrNull()?.let { redo = redo + listOf(marks); marks = it; undo = undo.dropLast(1) }
                }
                IconAction(Icons.Default.Redo, "Ulangi", if (redo.isEmpty()) Color.Gray else Color.White) {
                    redo.lastOrNull()?.let { undo = undo + listOf(marks); marks = it; redo = redo.dropLast(1) }
                }
            }
        }

        if (sorter && doc != null) Column(Modifier.fillMaxSize().background(Color(0xFF181818)).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${current + 1}/${doc.count}", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleLarge)
                IconAction(Icons.Default.Close, "Tutup", Color.White) { sorter = false }
            }
            LazyVerticalGrid(GridCells.Fixed(3), state = rememberLazyGridState((current - 3).coerceAtLeast(0)),
                contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)) {
                items(doc.count) { index ->
                    val thumb by produceState(doc.previews[index], doc, index) {
                        if (value == null) value = withContext(Dispatchers.IO) { doc.load(index); doc.previews[index] }
                    }
                    Column(Modifier.clickable { sorter = false; flash = index; scope.launch { list.scrollToItem(index) } },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(doc.ratios[index] ?: 0.707f).background(Color.White)
                                .border(if (index == current) 3.dp else 0.dp, if (index == current) Color(0xFFFF7A5C) else Color.Transparent),
                        ) { thumb?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize()) } }
                        Text("${index + 1}", color = Color.Gray)
                    }
                }
            }
        }

        val open = solo
        if (open != null && doc != null) SoloPages(doc, open, marks) { last ->
            solo = null
            scope.launch { list.scrollToItem(last) }
        }

        if (confirmClose) AlertDialog(
            onDismissRequest = { confirmClose = false },
            title = { Text("Coretan belum disimpan") },
            confirmButton = { TextButton(onClick = { confirmClose = false; saver.launch("$name.pdf") }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Buang") } },
        )
    }
}
