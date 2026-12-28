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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.OutputStream
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.conflate
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

private val Paper = Color(0xFFFBF8F1)
private val Ink = Color(0xFF2B241C)
private val Brass = Color(0xFFC9A362)
private val Gap = Color(0xFF141414)
private val Panel = Color(0xFF3A3530)

/** A line made with one tool; points are fractions of the page, [width] of the page width. */
private data class Mark(val page: Int, val kind: Tool, val points: List<Offset>, val color: Color, val width: Float, val id: Long = System.nanoTime()) {
    val marker get() = kind == Tool.MARKER
    /** The smallest rectangle around the points, as page fractions. */
    fun bounds() = android.graphics.RectF(
        points.minOf { it.x }, points.minOf { it.y }, points.maxOf { it.x }, points.maxOf { it.y },
    )
}
private enum class Tool(val label: String, val color: Color, val width: Float) {
    PEN("Pena", Color(0xFF1F5FD0), 0.004f),
    MARKER("Stabilo", Color(0xFFFFD400), 0.025f),
    BOX("Kotak", Color(0xFFE53935), 0.004f),
    CHECK("Centang", Color(0xFF2E9E44), 0.006f),
    ERASER("Penghapus", Color.White, 0f),
}

private val Palette = listOf(
    Color(0xFF111111), Color(0xFF1F5FD0), Color(0xFFE53935), Color(0xFF2E9E44),
    Color(0xFFFFD400), Color(0xFFFF7A00), Color(0xFF8E44AD),
)

private fun DrawScope.drawMark(mark: Mark) {
    if (mark.points.isEmpty()) return
    val path = Path()
    path.moveTo(mark.points[0].x * size.width, mark.points[0].y * size.height)
    mark.points.forEach { path.lineTo(it.x * size.width, it.y * size.height) }
    drawPath(
        path, if (mark.marker) mark.color.copy(alpha = 0.4f) else mark.color,
        style = Stroke(mark.width * size.width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/** Dashed frame with a resize handle around the chosen mark. */
private fun DrawScope.drawSelection(mark: Mark) {
    val box = mark.bounds()
    val pad = 8.dp.toPx()
    val topLeft = Offset(box.left * size.width - pad, box.top * size.height - pad)
    val area = androidx.compose.ui.geometry.Size(box.width() * size.width + pad * 2, box.height() * size.height + pad * 2)
    drawRect(
        Color(0xFF1E88E5), topLeft, area,
        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
    )
    val corner = topLeft + Offset(area.width, area.height)
    drawCircle(Color.White, 9.dp.toPx(), corner)
    drawCircle(Color(0xFF1E88E5), 7.dp.toPx(), corner)
}

/** Distance from [p] to the line from [a] to [b], so long box edges can be erased too. */
private fun distance(p: Offset, a: Offset, b: Offset): Float {
    val ab = b - a
    val length = ab.x * ab.x + ab.y * ab.y
    val t = if (length == 0f) 0f else (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / length).coerceIn(0f, 1f)
    return (p - Offset(a.x + ab.x * t, a.y + ab.y * t)).getDistance()
}

/** A high resolution render; [area] is in pixels of a page that is [width] wide. */
private class Sharp(val width: Int, val area: android.graphics.Rect, val bitmap: Bitmap) {
    fun covers(wanted: Int, seen: android.graphics.Rect): Boolean {
        if (width < wanted * 0.95f) return false
        val k = width / wanted.toFloat()
        return seen.left * k >= area.left - 2 && seen.top * k >= area.top - 2 &&
            seen.right * k <= area.right + 2 && seen.bottom * k <= area.bottom + 2
    }
}

/** Largest zoom render (about 28 MB). */
private const val SHARP_PIXELS = 7_000_000L


/**
 * Every page is rendered once before the document is shown: a screen-width JPEG on disk
 * plus a small preview kept in memory, so scrolling never meets an empty page.
 */
private class Pages(private val context: Context, private val file: File, private val screen: Int, key: String) {
    private val renderer = PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
    @Volatile private var closed = false
    /** Zooming has its own renderer, so it never queues behind page preparation. */
    private val zoomRenderer = PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
    private val zoomLock = Any()
    private val zoomed = object : LruCache<Int, Sharp>((Runtime.getRuntime().maxMemory() / 5).toInt()) {
        override fun sizeOf(key: Int, value: Sharp) = value.bitmap.byteCount
    }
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

    fun sharpOf(index: Int): Sharp? = zoomed.get(index)

    /**
     * Renders at exactly the zoomed size. The whole page when it fits in memory, otherwise the
     * visible part with a margin. Results are kept, so going back to a page is instantly sharp.
     */
    fun sharpen(index: Int, width: Int, seen: android.graphics.Rect): Sharp? {
      synchronized(zoomLock) {
        if (closed) return null
        zoomed.get(index)?.takeIf { it.covers(width, seen) }?.let { return it }
        return runCatching {
            zoomRenderer.openPage(index).use { page ->
                val scale = width.toFloat() / page.width
                val whole = android.graphics.Rect(0, 0, width, (page.height * scale).toInt())
                val area = if (width.toLong() * whole.height() <= SHARP_PIXELS) whole else {
                    val wide = android.graphics.Rect(seen).apply {
                        inset(-(seen.width() * 0.3f).toInt(), -(seen.height() * 0.3f).toInt())
                        intersect(whole)
                    }
                    if (wide.width().toLong() * wide.height() <= SHARP_PIXELS) wide else seen
                }
                val matrix = android.graphics.Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(-area.left.toFloat(), -area.top.toFloat())
                }
                val bitmap = Bitmap.createBitmap(area.width(), area.height(), Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                Sharp(width, area, bitmap)
            }
        }.onFailure { zoomed.evictAll() }.getOrNull()?.also { zoomed.put(index, it) }
      }
    }

    fun close() {
        synchronized(this) {
            if (closed) return
            closed = true
            renderer.close()
        }
        synchronized(zoomLock) {
            zoomed.evictAll()
            zoomRenderer.close()
        }
    }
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
    var sharp by remember(doc, index) { mutableStateOf(doc.sharpOf(index)) }
    val screen = LocalContext.current.resources.displayMetrics.widthPixels
    LaunchedEffect(doc, index, attempt) {
        val next = withContext(Dispatchers.IO) { doc.load(index) }
        if (next != null) base = next
        broken = base == null
    }
    LaunchedEffect(doc, index) {
        // conflate: keeps rendering the newest position while moving, instead of waiting for a full stop.
        snapshotFlow { view }.conflate().collect {
            delay(30)
            val (width, area) = view ?: return@collect
            if (width <= screen * 1.2f || sharp?.covers(width, area) == true) return@collect
            withContext(Dispatchers.IO) { doc.sharpen(index, width, area) }?.let { sharp = it }
        }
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
            val shown = sharp ?: return@Canvas
            if ((view?.first ?: 0) <= screen * 1.2f) return@Canvas
            val k = size.width / shown.width
            drawImage(
                shown.bitmap.asImageBitmap(),
                dstOffset = IntOffset((shown.area.left * k).roundToInt(), (shown.area.top * k).roundToInt()),
                dstSize = IntSize((shown.area.width() * k).roundToInt(), (shown.area.height() * k).roundToInt()),
            )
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
                        marks.filter { it.page == index }.forEach { drawMark(it) }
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
private fun export(context: Context, source: File, marks: List<Mark>, out: OutputStream, only: Int? = null) {
    if (marks.isEmpty() && only == null) { source.inputStream().use { it.copyTo(out) }; return }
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
                    mark.color.toArgb().let { c -> stream.setStrokingColor((c shr 16) and 255, (c shr 8) and 255, c and 255) }
                    stream.setLineWidth(mark.width * shown)
                    map(mark.points.first()).let { stream.moveTo(it.first, it.second) }
                    mark.points.forEach { p -> map(p).let { stream.lineTo(it.first, it.second) } }
                    stream.stroke()
                    stream.restoreGraphicsState()
                }
            }
        }
        if (only == null) doc.save(out) else PDDocument().use { single ->
            val original = doc.getPage(only)
            // Links point at other pages and would drag them into the new file.
            original.annotations = original.annotations.filterNot { it is PDAnnotationLink }
            single.importPage(original).resources = original.resources
            single.save(out)
        }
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
fun PdfViewerDialog(uri: Uri, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // One working copy per viewer: a file opened from outside must not overwrite one open in the app.
    val source = remember(uri) { File.createTempFile("viewer", ".pdf", context.cacheDir) }
    DisposableEffect(source) { onDispose { source.delete() } }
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
                context.contentResolver.openInputStream(uri)!!.use { i -> source.outputStream().use { i.copyTo(it) } }
                val doc = Pages(context, source, (screenWidth * 3 / 2).coerceAtMost(2000), "hd_${name.hashCode()}_${source.length()}").also { opened = it }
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
    var colors by remember { mutableStateOf(Tool.values().associateWith { it.color }) }
    var sizes by remember { mutableStateOf(Tool.values().associateWith { 1f }) }
    var selected by remember(uri) { mutableStateOf<Long?>(null) }
    var beforeSlide by remember(uri) { mutableStateOf<List<Mark>?>(null) }
    LaunchedEffect(editing, tool) { if (!editing || tool == Tool.ERASER) selected = null }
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
    fun withCopy(only: Int? = null, action: (File) -> Unit) = scope.launch {
        withContext(Dispatchers.IO) {
            runCatching {
                val suffix = if (only == null) "" else "_hal-${only + 1}"
                val file = File(context.cacheDir, "shared_pdf/${name.replace('/', '_')}$suffix.pdf")
                file.parentFile?.mkdirs()
                file.outputStream().use { export(context, source, marks, it, only) }
                file
            }
        }.onSuccess(action).onFailure { toast("Gagal menyiapkan file") }
    }
    fun share(only: Int? = null) = withCopy(only) {
        val link = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
        val send = Intent(Intent.ACTION_SEND).setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, link).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri("", link)
        context.startActivity(Intent.createChooser(send, "Bagikan PDF"))
    }
    var savingPage by remember(uri) { mutableIntStateOf(0) }
    val pageSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { target ->
        if (target != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(target, "wt")!!.use { export(context, source, marks, it, savingPage) }
                }
            }
            toast(if (result.isSuccess) "Halaman tersimpan" else "Gagal menyimpan")
        }
    }

    suspend fun allText(): List<PageText>? = texts
        ?: withContext(Dispatchers.IO) { runCatching { readText(context, source) }.getOrNull() }.also { texts = it }
    fun go(number: Int) {
        hit = number
        val target = hits[number]
        scope.launch {
            val info = list.layoutInfo
            val width = context.resources.displayMetrics.widthPixels * zoom
            val box = target.boxes.firstOrNull()
            if (horizontal || box == null) list.scrollToItem(target.page) else {
                val height = width / (pages?.ratios?.get(target.page) ?: 0.707f)
                list.scrollToItem(target.page, (box.centerY() * height - info.viewportSize.height / 2).toInt().coerceAtLeast(0))
                pan.scrollTo((box.centerX() * width - info.viewportSize.width / (2 * zoom)).toInt().coerceAtLeast(0))
            }
        }
    }

    // Search inside the page sorter.
    var sorterQuery by remember(uri) { mutableStateOf<String?>(null) }
    var sorterHits by remember(uri) { mutableStateOf(listOf<Hit>()) }
    var sorterFound by remember(uri) { mutableStateOf<String?>(null) }
    LaunchedEffect(sorterQuery) {
        val wanted = sorterQuery?.trim().orEmpty()
        sorterFound = null
        if (wanted.isEmpty()) return@LaunchedEffect
        delay(300)
        val all = allText()
        sorterHits = if (all == null) emptyList() else withContext(Dispatchers.Default) { findHits(all, wanted) }
        sorterFound = wanted
    }

    // Scroll buttons: visible while scrolling or touching, hidden after a short rest.
    var touches by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var scrollTools by remember { mutableStateOf(true) }
    var tapOnlyReveals by remember { mutableStateOf(false) }
    val moving = list.isScrollInProgress || pan.isScrollInProgress
    LaunchedEffect(touches, moving, dragging) {
        scrollTools = true
        if (!moving && !dragging) { delay(2500); scrollTools = false }
    }
    fun close() {
        when {
            solo != null -> solo = null
            sorter && sorterQuery != null -> sorterQuery = null
            sorter -> sorter = false
            query != null -> { query = null; hits = emptyList(); searched = "" }
            selected != null -> selected = null
            editing -> editing = false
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
                    fun search() {
                        if (q.isBlank() || searching) return
                        if (q == searched && hits.isNotEmpty()) { go((hit + 1) % hits.size); return }
                        searching = true
                        scope.launch {
                            val all = allText()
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
                    Text(name, Modifier.weight(1f).basicMarquee(iterations = Int.MAX_VALUE), color = Ink, fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold, maxLines = 1, style = MaterialTheme.typography.titleLarge)
                    if (editing || marks != saved) TextButton(onClick = { saver.launch("$name.pdf") }) { Text("Simpan", color = Ink) }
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
                        HorizontalDivider(color = Color.Gray)
                        item("Bagikan") { share() }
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
                        tapOnlyReveals = !scrollTools
                        touches++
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
                            Modifier.fillMaxSize().pointerInput(editing, tool, index, colors, sizes) {
                                val kind = tool
                                val color = colors.getValue(kind)
                                val factor = sizes.getValue(kind)
                                val stroke = kind.width * factor
                                if (!editing) detectTapGestures(onTap = { if (!tapOnlyReveals) solo = index }) else awaitEachGesture {
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    fun norm(p: Offset) = Offset(p.x / w, p.y / h)
                                    fun px(p: Offset) = Offset(p.x * w, p.y * h)
                                    fun near(m: Mark, p: Offset, reach: Float) = m.points.indices.any { i ->
                                        distance(p, px(m.points[i]), px(m.points[(i + 1).coerceAtMost(m.points.lastIndex)])) < reach
                                    }
                                    fun inside(m: Mark, p: Offset, pad: Float) = m.bounds().let {
                                        p.x >= it.left * w - pad && p.x <= it.right * w + pad &&
                                            p.y >= it.top * h - pad && p.y <= it.bottom * h + pad
                                    }
                                    /** The points of the shape being made, from where the finger started and is now. */
                                    fun shape(line: List<Offset>, start: Offset, now: Offset): List<Offset> = when (kind) {
                                        Tool.BOX -> listOf(start, Offset(now.x, start.y), now, Offset(start.x, now.y), start)
                                        Tool.CHECK -> {
                                            val r = 0.022f * factor
                                            listOf(
                                                Offset(now.x - r, now.y),
                                                Offset(now.x - r * 0.3f, now.y + r * 0.7f * w / h),
                                                Offset(now.x + r, now.y - r * 0.8f * w / h),
                                            )
                                        }
                                        else -> line
                                    }
                                    val down = awaitFirstDown()
                                    down.consume()
                                    val start = norm(down.position)
                                    var line = listOf(start)
                                    var now = down.position
                                    var pinched = false
                                    var moved = false
                                    val before = marks
                                    var erased = before

                                    val chosen = before.firstOrNull { it.id == selected && it.page == index }
                                    val resizing = chosen != null && chosen.bounds().let {
                                        (down.position - Offset(it.right * w + 8.dp.toPx(), it.bottom * h + 8.dp.toPx())).getDistance() < 24.dp.toPx()
                                    }
                                    val touched = if (kind == Tool.ERASER) null
                                    else if (chosen != null && (resizing || inside(chosen, down.position, 12.dp.toPx()))) chosen
                                    else before.lastOrNull {
                                        it.page == index && (near(it, down.position, 16.dp.toPx()) || (it.kind == Tool.CHECK && inside(it, down.position, 8.dp.toPx())))
                                    }
                                    // Pen and stabilo still draw across other marks; only the chosen one is dragged.
                                    val dragged = touched?.takeIf { it === chosen || kind == Tool.BOX || kind == Tool.CHECK }

                                    do {
                                        val event = awaitPointerEvent()
                                        if (event.changes.count { it.pressed } > 1) pinched = true
                                        val finger = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!pinched) {
                                            now = finger.position
                                            line = line + norm(now)
                                            if ((now - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                                            if (kind == Tool.ERASER) {
                                                val reach = 18.dp.toPx() * factor
                                                erased = erased.filterNot { it.page == index && near(it, now, reach) }
                                                marks = erased
                                            } else if (dragged != null) {
                                                if (moved) {
                                                    selected = dragged.id
                                                    val by = norm(now) - start
                                                    val box = dragged.bounds()
                                                    val next = if (resizing) {
                                                        val sx = ((box.width() + by.x) / box.width().coerceAtLeast(0.001f)).coerceIn(0.2f, 8f)
                                                        val sy = ((box.height() + by.y) / box.height().coerceAtLeast(0.001f)).coerceIn(0.2f, 8f)
                                                        dragged.points.map { Offset(box.left + (it.x - box.left) * sx, box.top + (it.y - box.top) * sy) }
                                                    } else dragged.points.map { it + by }
                                                    marks = before.map { if (it.id == dragged.id) it.copy(points = next) else it }
                                                }
                                            } else live = shape(line, start, norm(now))
                                            finger.consume()
                                        }
                                    } while (event.changes.any { it.pressed })
                                    live = emptyList()

                                    val result = marks
                                    if (kind == Tool.ERASER) { marks = before; change(erased) }
                                    else if (pinched) marks = before
                                    else if (dragged != null && moved) { marks = before; change(result) }
                                    else if (!moved && touched != null) selected = touched.id
                                    else if (!moved && selected != null) selected = null
                                    else if (kind != Tool.BOX || moved) {
                                        selected = null
                                        change(before + Mark(index, kind, shape(line, start, norm(now)), color, stroke))
                                    }
                                }
                            },
                        ) {
                            marks.filter { it.page == index }.forEach { drawMark(it) }
                            drawMark(Mark(index, tool, live, colors.getValue(tool), tool.width * sizes.getValue(tool)))
                            marks.firstOrNull { it.id == selected && it.page == index }?.let { drawSelection(it) }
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

                val visible = scrollTools && doc.count > 1 && !editing
                // Round button: rolls back to the first page by itself.
                androidx.compose.animation.AnimatedVisibility(
                    visible && (current > 0 || list.firstVisibleItemScrollOffset > 0),
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp), fadeIn(), fadeOut(),
                ) {
                    Box(
                        Modifier.size(52.dp).shadow(6.dp, RoundedCornerShape(50))
                            .background(Panel, RoundedCornerShape(50))
                            .clickable { touches++; scope.launch { list.animateScrollToItem(0) } },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Default.VerticalAlignTop, "Ke atas", tint = Color.White) }
                }
                // Side handle: drag to scroll quickly, tap an arrow for one page.
                if (!horizontal) {
                    val density = LocalDensity.current
                    val widthPx = with(density) { pageWidth.toPx() }
                    val viewPx = with(density) { maxHeight.toPx() }
                    val gapPx = with(density) { 10.dp.toPx() }
                    fun heightOf(i: Int) = widthPx / (doc.ratios[i] ?: 0.707f) + gapPx
                    val here = current.coerceIn(0, doc.count - 1)
                    val position = here + list.firstVisibleItemScrollOffset / heightOf(here)
                    val last = (doc.count - viewPx / heightOf(here)).coerceAtLeast(0.01f)
                    val handle = 76.dp
                    val track = (maxHeight - handle - 16.dp).coerceAtLeast(1.dp)
                    val trackPx = with(density) { track.toPx() }
                    val fraction = if (!list.canScrollForward) 1f else (position / last).coerceIn(0f, 1f)
                    var drag by remember { mutableFloatStateOf(0f) }
                    val latest by rememberUpdatedState(fraction)
                    val step by rememberUpdatedState<(Float) -> Unit> { delta ->
                        drag = (drag + delta / trackPx).coerceIn(0f, 1f)
                        val at = drag * last
                        val index = at.toInt().coerceIn(0, doc.count - 1)
                        scope.launch { list.scrollToItem(index, ((at - index) * heightOf(index)).toInt()) }
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible,
                        Modifier.align(Alignment.TopEnd).offset {
                            IntOffset(0, (8.dp.toPx() + fraction * trackPx).roundToInt())
                        }.padding(end = 6.dp),
                        fadeIn(), fadeOut(),
                    ) {
                        Column(
                            Modifier.size(36.dp, handle).shadow(6.dp, RoundedCornerShape(50))
                                .background(Panel, RoundedCornerShape(50))
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { dragging = true; drag = latest },
                                        onDragEnd = { dragging = false },
                                        onDragCancel = { dragging = false },
                                    ) { change, amount -> change.consume(); step(amount) }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            listOf(-1 to Icons.Default.KeyboardArrowUp, 1 to Icons.Default.KeyboardArrowDown).forEach { (way, icon) ->
                                Box(
                                    Modifier.weight(1f).fillMaxWidth().clickable {
                                        touches++
                                        val target = (list.firstVisibleItemIndex + way).coerceIn(0, doc.count - 1)
                                        scope.launch { list.animateScrollToItem(target) }
                                    },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(icon, if (way < 0) "Halaman sebelumnya" else "Halaman berikutnya", tint = Color.White) }
                            }
                        }
                    }
                }
            }

            if (editing) Column(Modifier.fillMaxWidth().background(Gap)) {
                val picked = marks.firstOrNull { it.id == selected }
                fun update(next: (Mark) -> Mark) = marks.map { if (it.id == selected) next(it) else it }
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (picked != null) "${picked.kind.label} terpilih" else tool.label,
                        Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold,
                    )
                    if (picked != null) TextButton(onClick = { change(marks.filterNot { it.id == picked.id }); selected = null }) {
                        Text("Hapus", color = Color(0xFFFF7A5C))
                    }
                    TextButton(onClick = { if (picked != null) selected = null else editing = false }) {
                        Icon(Icons.Default.Check, null, Modifier.size(18.dp), tint = Brass)
                        Text(" Selesai", color = Brass)
                    }
                }
                if (tool != Tool.ERASER) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Palette.forEach { color ->
                            val active = (picked?.color ?: colors.getValue(tool)) == color
                            Box(
                                Modifier.size(30.dp).background(color, RoundedCornerShape(50))
                                    .border(if (active) 3.dp else 1.dp, if (active) Color.White else Color.Gray, RoundedCornerShape(50))
                                    .clickable {
                                        if (picked != null) change(update { it.copy(color = color) })
                                        else colors = colors + (tool to color)
                                    },
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (picked == null && tool == Tool.CHECK) "Ukuran" else "Tebal", color = Color.White)
                    Slider(
                        value = if (picked != null) (picked.width / picked.kind.width).coerceIn(0.5f, 3f) else sizes.getValue(tool),
                        onValueChange = { value ->
                            if (picked != null) {
                                if (beforeSlide == null) beforeSlide = marks
                                marks = update { it.copy(width = it.kind.width * value) }
                            } else sizes = sizes + (tool to value)
                        },
                        onValueChangeFinished = {
                            beforeSlide?.let { old -> val result = marks; marks = old; change(result) }
                            beforeSlide = null
                        },
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                        valueRange = 0.5f..3f,
                        colors = SliderDefaults.colors(thumbColor = Brass, activeTrackColor = Brass),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(
                        Tool.PEN to Icons.Default.Brush, Tool.MARKER to Icons.Default.BorderColor,
                        Tool.BOX to Icons.Default.CropSquare, Tool.CHECK to Icons.Default.Check,
                        Tool.ERASER to Icons.Default.AutoFixOff,
                    ).forEach { (kind, icon) ->
                        IconAction(icon, kind.label, if (tool == kind) Brass else Color.White) { tool = kind }
                    }
                    IconAction(Icons.Default.Undo, "Urungkan", if (undo.isEmpty()) Color.Gray else Color.White) {
                        undo.lastOrNull()?.let { redo = redo + listOf(marks); marks = it; undo = undo.dropLast(1) }
                    }
                    IconAction(Icons.Default.Redo, "Ulangi", if (redo.isEmpty()) Color.Gray else Color.White) {
                        redo.lastOrNull()?.let { undo = undo + listOf(marks); marks = it; redo = redo.dropLast(1) }
                    }
                }
            }
        }

        if (sorter && doc != null) Column(
            Modifier.fillMaxSize().background(Color(0xFF181818))
                .pointerInput(Unit) { detectTapGestures { } } // nothing reaches the pages underneath
                .systemBarsPadding(),
        ) {
            val typed = sorterQuery
            val found = typed != null && typed.isNotBlank() && sorterFound == typed.trim()
            val shown = if (found) sorterHits.map { it.page }.distinct() else (0 until doc.count).toList()
            fun leave() { sorter = false; sorterQuery = null }
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (typed == null) {
                    Text("${current + 1}", Modifier.padding(start = 16.dp), color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Text("/${doc.count}", Modifier.weight(1f), color = Color.Gray, style = MaterialTheme.typography.titleLarge)
                    IconAction(Icons.Default.Search, "Cari halaman", Color.White) { sorterQuery = "" }
                } else {
                    val focus = remember { FocusRequester() }
                    val keyboard = LocalSoftwareKeyboardController.current
                    LaunchedEffect(Unit) { focus.requestFocus() }
                    IconAction(Icons.Default.ArrowBack, "Kembali", Color.White) { sorterQuery = null }
                    BasicTextField(
                        typed, { sorterQuery = it }, Modifier.weight(1f).focusRequester(focus), singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge.copy(color = Color.White),
                        cursorBrush = SolidColor(Brass),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        decorationBox = { field ->
                            Box {
                                if (typed.isEmpty()) Text("Cari kata atau nama", color = Color.Gray, style = MaterialTheme.typography.titleLarge)
                                field()
                            }
                        },
                    )
                }
                IconAction(Icons.Default.Close, "Tutup", Color.White) { leave() }
            }
            if (typed != null && typed.isNotBlank() && !found) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = Brass)
            if (found && shown.isEmpty()) Text(
                if (texts?.all { it.text.isBlank() } != false) "PDF ini tidak punya teks yang bisa dicari (hasil scan/gambar)."
                else "Tidak ditemukan",
                Modifier.fillMaxWidth().padding(32.dp), color = Color.Gray,
            )
            val grid = rememberLazyGridState((current - 3).coerceAtLeast(0))
            LaunchedEffect(sorterFound) { if (sorterFound != null) grid.scrollToItem(0) }
            LazyVerticalGrid(
                GridCells.Fixed(if (found) 2 else 3), Modifier.weight(1f), state = grid,
                contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                items(shown, key = { it }) { index ->
                    val thumb by produceState(doc.previews[index], doc, index) {
                        if (value == null) value = withContext(Dispatchers.IO) { doc.load(index); doc.previews[index] }
                    }
                    var more by remember { mutableStateOf(false) }
                    fun openPage() {
                        val wanted = sorterFound
                        flash = index
                        if (found && wanted != null) {
                            // Carry the search into the document, so the word is highlighted there.
                            query = wanted; searched = wanted; hits = sorterHits
                            go(sorterHits.indexOfFirst { it.page == index }.coerceAtLeast(0))
                        } else scope.launch { list.scrollToItem(index) }
                        leave()
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(doc.ratios[index] ?: 0.707f).background(Color.White)
                                .border(if (index == current) 3.dp else 0.dp, if (index == current) Color(0xFFFF7A5C) else Color.Transparent)
                                .clickable { openPage() },
                        ) {
                            thumb?.let { Image(it.asImageBitmap(), "Halaman ${index + 1}", Modifier.fillMaxSize()) }
                            if (found) Canvas(Modifier.fillMaxSize()) {
                                sorterHits.filter { it.page == index }.flatMap { it.boxes }.forEach {
                                    drawRect(
                                        Color(0x99FF9800),
                                        Offset(it.left * size.width, it.top * size.height),
                                        androidx.compose.ui.geometry.Size(
                                            (it.width() * size.width).coerceAtLeast(6f), (it.height() * size.height).coerceAtLeast(4f),
                                        ),
                                    )
                                }
                            }
                            Box(Modifier.align(Alignment.BottomEnd)) {
                                Box(
                                    Modifier.padding(4.dp).size(32.dp).background(Color(0xAA555555), RoundedCornerShape(50))
                                        .clickable { more = true },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Default.MoreVert, "Opsi halaman ${index + 1}", Modifier.size(20.dp), tint = Color.White) }
                                DropdownMenu(more, { more = false }, Modifier.background(Panel)) {
                                    DropdownMenuItem(
                                        text = { Text("Bagikan", color = Color.White) },
                                        onClick = { more = false; share(index) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Simpan sebagai file", color = Color.White) },
                                        onClick = { more = false; savingPage = index; pageSaver.launch("${name}_hal-${index + 1}.pdf") },
                                    )
                                }
                            }
                        }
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
