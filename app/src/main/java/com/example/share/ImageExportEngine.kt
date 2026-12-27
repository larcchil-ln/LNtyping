package com.example.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.export.DocumentExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ImageExportEngine {

    private fun getSharedCacheDir(context: Context): File {
        val dir = File(context.cacheDir, "shared_images")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /** Writes a single bitmap to a SAF Uri in PNG or JPG format. */
    suspend fun saveBitmapToUri(
        context: Context,
        uri: Uri,
        bitmap: Bitmap,
        format: ExportFormat,
        jpgQuality: Int = 92,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val compressFormat = when (format) {
                ExportFormat.PNG -> Bitmap.CompressFormat.PNG
                ExportFormat.JPG -> Bitmap.CompressFormat.JPEG
            }
            val quality = if (format == ExportFormat.PNG) 100 else jpgQuality.coerceIn(50, 100)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                check(bitmap.compress(compressFormat, quality, out)) {
                    "Image encoder failed to compress output."
                }
            } ?: error("Unable to open destination file.")
        }
    }

    /** Exports selected editorial pages as a single compressed ZIP archive containing PNG/JPG images. */
    suspend fun exportPagesAsZip(
        context: Context,
        uri: Uri,
        config: PageDesignConfig,
        selectedPageIndices: List<Int>,
        format: ExportFormat,
        resolution: ExportResolution,
        jpgQuality: Int = 92,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> },
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val paginated = EditorialPageRenderer.paginate(context, config)
            val baseMax = maxOf(paginated.pageWidth, paginated.pageHeight).toFloat()
            val scaleFactor = (resolution.maxDim / baseMax).coerceIn(0.6f, 2.5f)
            val compressFormat = when (format) {
                ExportFormat.PNG -> Bitmap.CompressFormat.PNG
                ExportFormat.JPG -> Bitmap.CompressFormat.JPEG
            }
            val quality = if (format == ExportFormat.PNG) 100 else jpgQuality.coerceIn(50, 100)
            val safeBase = DocumentExporter.sanitizeFilename(config.title, "").trimEnd('.')

            val indices = selectedPageIndices.filter { it in paginated.pages.indices }.sorted()
            require(indices.isNotEmpty()) { "No pages selected for export." }

            context.contentResolver.openOutputStream(uri)?.use { rawOut ->
                ZipOutputStream(rawOut).use { zip ->
                    indices.forEachIndexed { i, pageIdx ->
                        onProgress(i + 1, indices.size)
                        val bitmap = EditorialPageRenderer.renderPage(
                            context = context,
                            config = config,
                            paginated = paginated,
                            pageIndex = pageIdx,
                            scaleFactor = scaleFactor,
                        )
                        try {
                            val entryName = "${safeBase}_page_${String.format("%02d", pageIdx + 1)}.${format.extension}"
                            zip.putNextEntry(ZipEntry(entryName))
                            check(bitmap.compress(compressFormat, quality, zip)) {
                                "Failed encoding page ${pageIdx + 1}"
                            }
                            zip.closeEntry()
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
            } ?: error("Unable to open ZIP destination stream.")
            indices.size
        }
    }

    /** Generates a shareable FileProvider Uri for a single bitmap and launches Android's native Share Sheet. */
    suspend fun shareSingleBitmap(
        context: Context,
        bitmap: Bitmap,
        filenameBase: String,
        format: ExportFormat,
        jpgQuality: Int = 92,
        chooserTitle: String = "Share via LNtyping",
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cacheDir = getSharedCacheDir(context)
            // Keep cache tidy
            cacheDir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 3_600_000L }?.forEach { it.delete() }

            val file = File(cacheDir, DocumentExporter.sanitizeFilename(filenameBase, format.extension))
            val compressFormat = when (format) {
                ExportFormat.PNG -> Bitmap.CompressFormat.PNG
                ExportFormat.JPG -> Bitmap.CompressFormat.JPEG
            }
            val quality = if (format == ExportFormat.PNG) 100 else jpgQuality.coerceIn(50, 100)
            FileOutputStream(file).use { out ->
                check(bitmap.compress(compressFormat, quality, out)) { "Failed encoding image for sharing." }
            }
            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, file)

            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = format.mimeType
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    clipData = ClipData.newRawUri(file.name, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
            }
        }
    }

    /** Renders multiple pages and shares them together via Android's native ACTION_SEND_MULTIPLE Share Sheet. */
    suspend fun shareMultiplePages(
        context: Context,
        config: PageDesignConfig,
        selectedPageIndices: List<Int>,
        format: ExportFormat,
        resolution: ExportResolution,
        jpgQuality: Int = 92,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> },
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val paginated = EditorialPageRenderer.paginate(context, config)
            val baseMax = maxOf(paginated.pageWidth, paginated.pageHeight).toFloat()
            val scaleFactor = (resolution.maxDim / baseMax).coerceIn(0.6f, 2.0f)
            val indices = selectedPageIndices.filter { it in paginated.pages.indices }.sorted()
            require(indices.isNotEmpty()) { "No pages selected to share." }

            val cacheDir = getSharedCacheDir(context)
            val authority = "${context.packageName}.fileprovider"
            val uris = ArrayList<Uri>()
            val compressFormat = when (format) {
                ExportFormat.PNG -> Bitmap.CompressFormat.PNG
                ExportFormat.JPG -> Bitmap.CompressFormat.JPEG
            }
            val quality = if (format == ExportFormat.PNG) 100 else jpgQuality.coerceIn(50, 100)
            val safeBase = DocumentExporter.sanitizeFilename(config.title, "").trimEnd('.')

            indices.forEachIndexed { i, pageIdx ->
                onProgress(i + 1, indices.size)
                val bmp = EditorialPageRenderer.renderPage(context, config, paginated, pageIdx, scaleFactor)
                try {
                    val file = File(cacheDir, "${safeBase}_p${String.format("%02d", pageIdx + 1)}.${format.extension}")
                    FileOutputStream(file).use { out ->
                        check(bmp.compress(compressFormat, quality, out)) { "Failed encoding page ${pageIdx + 1}" }
                    }
                    uris.add(FileProvider.getUriForFile(context, authority, file))
                } finally {
                    bmp.recycle()
                }
            }

            withContext(Dispatchers.Main) {
                val intent = if (uris.size == 1) {
                    Intent(Intent.ACTION_SEND).apply {
                        type = format.mimeType
                        putExtra(Intent.EXTRA_STREAM, uris.first())
                        clipData = ClipData.newRawUri("LNtyping page", uris.first())
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                } else {
                    Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                        type = format.mimeType
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
                context.startActivity(Intent.createChooser(intent, "Share ${uris.size} Pages via LNtyping"))
            }
            uris.size
        }
    }
}
