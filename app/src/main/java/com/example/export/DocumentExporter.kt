package com.example.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.model.TypewriterSettings
import java.io.FileOutputStream

object DocumentExporter {

    fun sanitizeFilename(title: String, extension: String): String {
        val cleaned = title.trim()
            .replace(Regex("[^a-zA-Z0-9._\\- ]"), "")
            .replace(Regex("\\s+"), "_")
            .ifBlank { "LNtyping_Document" }
        return "$cleaned.$extension"
    }

    fun writeTxt(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open output stream")
    }

    fun writeMarkdown(context: Context, uri: Uri, title: String, content: String): Result<Unit> =
        runCatching {
            val md = buildString {
                append("# ")
                append(title.ifBlank { "Untitled Draft" })
                append("\n\n")
                append(content)
            }
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(md.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open output stream")
        }

    fun readTextFile(context: Context, uri: Uri): Result<Pair<String, String>> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() } ?: error("Unable to read file")
        val rawName = queryDisplayName(context, uri)
            ?.substringBeforeLast('.')
            ?.ifBlank { "Imported Draft" }
            ?: "Imported Draft"
        rawName to text
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
            }
        }.getOrNull()
    }

    fun writePdf(
        context: Context,
        uri: Uri,
        title: String,
        content: String,
        settings: TypewriterSettings,
    ): Result<Unit> = runCatching {
        val pdf = createPdfDocument(context, title, content, settings, forPrint = false)
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                pdf.writeTo(out)
            } ?: error("Unable to open PDF output stream")
        } finally {
            pdf.close()
        }
    }

    fun printDocument(
        context: Context,
        title: String,
        content: String,
        settings: TypewriterSettings,
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = title.ifBlank { "LNtyping Document" }
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(sanitizeFilename(jobName, "pdf"))
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                val pdf = createPdfDocument(context, title, content, settings, forPrint = true)
                try {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        return
                    }
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    pdf.close()
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    private fun createPdfDocument(
        context: Context,
        title: String,
        content: String,
        settings: TypewriterSettings,
        forPrint: Boolean,
    ): PdfDocument {
        val pdf = PdfDocument()
        // US Letter at 72 DPI (612 x 792 pt)
        val pageWidth = 612
        val pageHeight = 792
        val marginX = 64
        val marginTop = 68
        val marginBottom = 64
        val usableWidth = pageWidth - marginX * 2
        val usableHeight = pageHeight - marginTop - marginBottom

        val typeface: Typeface = runCatching {
            ResourcesCompat.getFont(context, settings.fontFamily.fontRes)
        }.getOrNull() ?: Typeface.MONOSPACE

        val bgColor = if (forPrint) Color.WHITE else settings.paperColorHex.toInt()
        val inkColor = if (forPrint) Color.parseColor("#1E1D1B") else settings.inkColorHex.toInt()
        val mutedColor = if (forPrint) Color.parseColor("#757067") else {
            Color.argb(145, Color.red(inkColor), Color.green(inkColor), Color.blue(inkColor))
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            textSize = 15f
            color = inkColor
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = (settings.fontSizeSp * 0.65f).coerceIn(9.5f, 14f)
            color = inkColor
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 9f
            color = mutedColor
            textAlign = Paint.Align.CENTER
        }

        val lineMultiplier = settings.lineSpacingMultiplier.coerceIn(1.2f, 2.2f)
        val fullText = if (content.isEmpty()) " " else content
        val layout = StaticLayout.Builder.obtain(
            fullText,
            0,
            fullText.length,
            bodyPaint,
            usableWidth,
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, lineMultiplier)
            .setIncludePad(false)
            .build()

        val totalLines = layout.lineCount
        var currentLine = 0
        var pageNumber = 1
        val titleBlockHeight = 42

        while (currentLine < totalLines || pageNumber == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawColor(bgColor)

            var startY = marginTop.toFloat()
            val availableHeight = if (pageNumber == 1) {
                canvas.drawText(title.ifBlank { "Untitled Draft" }, marginX.toFloat(), startY + 14f, titlePaint)
                val rulePaint = Paint().apply {
                    color = mutedColor
                    strokeWidth = 0.6f
                }
                canvas.drawLine(
                    marginX.toFloat(),
                    startY + 24f,
                    (pageWidth - marginX).toFloat(),
                    startY + 24f,
                    rulePaint,
                )
                startY += titleBlockHeight
                usableHeight - titleBlockHeight
            } else {
                usableHeight
            }

            if (currentLine < totalLines) {
                val pageTopPx = layout.getLineTop(currentLine)
                var endLine = currentLine
                while (endLine < totalLines && (layout.getLineBottom(endLine) - pageTopPx) <= availableHeight) {
                    endLine++
                }
                if (endLine == currentLine) endLine++ // Always make progress

                canvas.save()
                canvas.translate(marginX.toFloat(), startY - pageTopPx)
                val clipBottom = pageTopPx + (layout.getLineBottom(endLine - 1) - pageTopPx)
                canvas.clipRect(0, pageTopPx, usableWidth, clipBottom)
                layout.draw(canvas)
                canvas.restore()

                currentLine = endLine
            }

            canvas.drawText(
                "— $pageNumber —",
                pageWidth / 2f,
                (pageHeight - 30).toFloat(),
                footerPaint,
            )

            pdf.finishPage(page)
            pageNumber++
            if (currentLine >= totalLines) break
        }
        return pdf
    }
}
