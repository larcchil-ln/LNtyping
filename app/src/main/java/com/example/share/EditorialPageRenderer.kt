package com.example.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.util.RichTextHelper

data class PageSlice(
    val pageNumber: Int,
    val startLine: Int,
    val endLine: Int,
    val topPx: Int,
    val bottomPx: Int,
)

data class PaginatedEditorialDoc(
    val pages: List<PageSlice>,
    val bodyLayout: StaticLayout,
    val totalPages: Int,
    val pageWidth: Int,
    val pageHeight: Int,
    val paperRect: RectF,
    val marginX: Float,
    val marginTop: Float,
    val marginBottom: Float,
    val firstPageHeaderHeight: Float,
    val otherPageHeaderHeight: Float,
    val footerReserveHeight: Float,
)

/**
 * Dedicated multi-page editorial layout & rendering engine for "Share as a Page".
 * Computes real StaticLayout pagination across arbitrarily long documents with zero word splitting or text loss.
 */
object EditorialPageRenderer {

    fun paginate(
        context: Context,
        config: PageDesignConfig,
    ): PaginatedEditorialDoc {
        val pageWidth = config.resolvedWidth
        val pageHeight = config.resolvedHeight

        // Float a physical sheet inside outer studio margin for cinematic templates or active backdrop themes
        val shouldFloatSheet = config.template.isCinematicSurround || config.backgroundTheme.floatsSheet
        val surroundPad = if (shouldFloatSheet) {
            minOf(pageWidth, pageHeight) * 0.058f
        } else 0f
        val paperRect = RectF(surroundPad, surroundPad, pageWidth - surroundPad, pageHeight - surroundPad)

        val marginX = paperRect.width() * config.marginFraction.coerceIn(0.06f, 0.18f)
        val marginTop = paperRect.height() * config.marginFraction.coerceIn(0.06f, 0.16f)
        val marginBottom = paperRect.height() * config.marginFraction.coerceIn(0.06f, 0.15f)
        val usableWidth = (paperRect.width() - marginX * 2f).toInt().coerceAtLeast(200)

        val baseTypeface = ResourcesCompat.getFont(context, config.font.fontRes) ?: Typeface.MONOSPACE
        val bodyTypeface = if (config.boldWeight) {
            Typeface.create(baseTypeface, Typeface.BOLD)
        } else baseTypeface

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyTypeface
            textSize = config.fontSizePx
            color = config.inkColorHex.toInt()
            letterSpacing = config.letterSpacingEm
        }

        // Parse inline Bold / Italic / Underline / Link markup into real Android spans
        val formattedSpannable = RichTextHelper.toSpannable(
            raw = formatParagraphs(config.content.ifBlank { " " }, config.paragraphSpacingPx),
            baseTypeface = baseTypeface,
            accentColor = config.accentColorHex.toInt(),
            stripAttachmentTokens = true,
        )
        if (formattedSpannable.isEmpty()) formattedSpannable.append(" ")
        val bodyLayout = StaticLayout.Builder.obtain(
            formattedSpannable,
            0,
            formattedSpannable.length,
            bodyPaint,
            usableWidth,
        )
            .setAlignment(config.alignment.toLayoutAlignment())
            .setLineSpacing(0f, config.lineHeightMultiplier.coerceIn(1.15f, 2.2f))
            .setIncludePad(false)
            .build()

        val firstHeaderReserve = computeFirstPageHeaderHeight(config)
        val otherHeaderReserve = if (config.showTitle || config.showHeaderLine) {
            config.headerSpacingPx + 26f
        } else 0f
        val footerReserve = if (config.showPageNumber || config.showBranding || config.showFooterLine) {
            config.footerSpacingPx + 34f
        } else 16f

        val baseUsableHeight = paperRect.height() - marginTop - marginBottom - footerReserve
        val firstUsable = (baseUsableHeight - firstHeaderReserve).coerceAtLeast(160f)
        val otherUsable = (baseUsableHeight - otherHeaderReserve).coerceAtLeast(160f)

        val slices = mutableListOf<PageSlice>()
        val totalLines = bodyLayout.lineCount
        var currentLine = 0
        var pageNum = 1

        while (currentLine < totalLines || pageNum == 1) {
            val available = if (pageNum == 1) firstUsable else otherUsable
            val pageTopPx = if (currentLine < totalLines) bodyLayout.getLineTop(currentLine) else 0
            var endLine = currentLine
            while (endLine < totalLines && (bodyLayout.getLineBottom(endLine) - pageTopPx) <= available) {
                endLine++
            }
            if (currentLine < totalLines && endLine == currentLine) endLine++ // Always advance >= 1 line

            val pageBottomPx = if (endLine > currentLine) {
                bodyLayout.getLineBottom(endLine - 1)
            } else 0

            slices.add(
                PageSlice(
                    pageNumber = pageNum,
                    startLine = currentLine,
                    endLine = endLine,
                    topPx = pageTopPx,
                    bottomPx = pageBottomPx,
                ),
            )
            currentLine = endLine
            pageNum++
            if (currentLine >= totalLines) break
        }

        return PaginatedEditorialDoc(
            pages = slices,
            bodyLayout = bodyLayout,
            totalPages = slices.size,
            pageWidth = pageWidth,
            pageHeight = pageHeight,
            paperRect = paperRect,
            marginX = marginX,
            marginTop = marginTop,
            marginBottom = marginBottom,
            firstPageHeaderHeight = firstHeaderReserve,
            otherPageHeaderHeight = otherHeaderReserve,
            footerReserveHeight = footerReserve,
        )
    }

    fun renderPage(
        context: Context,
        config: PageDesignConfig,
        paginated: PaginatedEditorialDoc,
        pageIndex: Int,
        scaleFactor: Float = 1.0f,
    ): Bitmap {
        val safeIndex = pageIndex.coerceIn(0, (paginated.pages.size - 1).coerceAtLeast(0))
        val slice = paginated.pages[safeIndex]

        val outW = (paginated.pageWidth * scaleFactor).toInt().coerceAtLeast(320)
        val outH = (paginated.pageHeight * scaleFactor).toInt().coerceAtLeast(320)
        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scaleFactor, scaleFactor)

        val outerBg = config.outerBgHex.toInt()
        val paperBg = adjustBrightness(config.paperColorHex.toInt(), config.paperBrightness)
        val inkColor = config.inkColorHex.toInt()
        val accentColor = config.accentColorHex.toInt()
        val mutedInk = Color.argb(150, Color.red(inkColor), Color.green(inkColor), Color.blue(inkColor))
        val faintLine = Color.argb(75, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))

        // Outer studio canvas (supports curated gradient/spotlight/grain background themes)
        ShareFrameAndBackdropDrawer.drawBackgroundTheme(
            context = context,
            canvas = canvas,
            width = paginated.pageWidth,
            height = paginated.pageHeight,
            theme = config.backgroundTheme,
            fallbackColor = outerBg,
        )

        val shouldFloat = config.template.isCinematicSurround || config.backgroundTheme.floatsSheet
        val pRect = paginated.paperRect
        if (shouldFloat) {
            // Soft floating paper drop shadow
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(if (config.backgroundTheme != ShareBackgroundTheme.DEFAULT || isDark(outerBg)) 135 else 48, 0, 0, 0)
            }
            val sRect = RectF(pRect.left + 8f, pRect.top + 14f, pRect.right + 8f, pRect.bottom + 14f)
            canvas.drawRoundRect(sRect, 14f, 14f, shadowPaint)
        }

        // Paper sheet surface
        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paperBg }
        val cornerRadius = if (shouldFloat) 14f else 0f
        canvas.drawRoundRect(pRect, cornerRadius, cornerRadius, paperPaint)

        // Optional archival paper grain texture overlay
        if (config.showTexture && config.grainIntensity > 0.01f) {
            val grain = runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeResource(context.resources, R.drawable.img_paper_grain, opts)
            }.getOrNull()
            if (grain != null) {
                val alphaVal = (config.grainIntensity * if (isDark(paperBg)) 32 else 180).toInt().coerceIn(0, 220)
                val gPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = alphaVal }
                canvas.save()
                val clipPath = android.graphics.Path().apply {
                    addRoundRect(pRect, cornerRadius, cornerRadius, android.graphics.Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                canvas.drawBitmap(grain, null, pRect, gPaint)
                canvas.restore()
                grain.recycle()
            }
        }

        // Cinematic spotlight cone illuminating the page center
        if (config.template == EditorialPageTemplate.CINEMATIC_PAPER) {
            val spot = RadialGradient(
                pRect.centerX(),
                pRect.top + pRect.height() * 0.36f,
                pRect.width() * 0.78f,
                intArrayOf(
                    Color.argb(46, 255, 224, 155),
                    Color.argb(0, 255, 224, 155),
                    Color.argb(60, 0, 0, 0),
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(pRect, cornerRadius, cornerRadius, Paint().apply { shader = spot })
        }

        // Frame theme OR minimal template border
        if (config.frameTheme != ShareFrameTheme.NONE) {
            ShareFrameAndBackdropDrawer.drawFrameTheme(
                canvas = canvas,
                rect = pRect,
                frameTheme = config.frameTheme,
                accentColor = accentColor,
                inkColor = inkColor,
                scale = minOf(pRect.width(), pRect.height()) / 1080f,
            )
        } else if (config.showBorder) {
            val bInset = 32f
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = accentColor
                alpha = 115
                strokeWidth = 2f
            }
            canvas.drawRect(
                pRect.left + bInset,
                pRect.top + bInset,
                pRect.right - bInset,
                pRect.bottom - bInset,
                borderPaint,
            )
        }

        val left = pRect.left + paginated.marginX
        val right = pRect.right - paginated.marginX
        val top = pRect.top + paginated.marginTop
        val contentWidth = right - left

        val baseTypeface = ResourcesCompat.getFont(context, config.font.fontRes) ?: Typeface.MONOSPACE
        val titleTypeface = ResourcesCompat.getFont(context, config.titleFont.fontRes) ?: baseTypeface

        // Draw Header Block
        val bodyStartY: Float
        val defaultTemplateTitleAlign = if (config.template in setOf(
                EditorialPageTemplate.ACADEMIC_PAPER,
                EditorialPageTemplate.VINTAGE_LETTER,
                EditorialPageTemplate.SOFT_AESTHETIC,
                EditorialPageTemplate.MIDNIGHT_MANUSCRIPT,
            )
        ) QuoteAlignment.CENTER else QuoteAlignment.LEFT
        val resolvedTitleAlign = config.titleAlignment ?: defaultTemplateTitleAlign
        val headerPaintAlign = when (resolvedTitleAlign) {
            QuoteAlignment.LEFT -> Paint.Align.LEFT
            QuoteAlignment.CENTER -> Paint.Align.CENTER
            QuoteAlignment.RIGHT -> Paint.Align.RIGHT
        }
        val headerAnchorX = when (resolvedTitleAlign) {
            QuoteAlignment.LEFT -> left
            QuoteAlignment.CENTER -> pRect.centerX()
            QuoteAlignment.RIGHT -> right
        }

        if (slice.pageNumber == 1) {
            var cursorY = top

            // Modern Literary top brass block accent aligned with title
            if (config.template == EditorialPageTemplate.MODERN_LITERARY) {
                val barLeft = when (resolvedTitleAlign) {
                    QuoteAlignment.LEFT -> left
                    QuoteAlignment.CENTER -> pRect.centerX() - 23f
                    QuoteAlignment.RIGHT -> right - 46f
                }
                canvas.drawRect(barLeft, cursorY, barLeft + 46f, cursorY + 7f, Paint().apply { color = accentColor })
                cursorY += 22f
            }

            if (config.showDate && config.dateText.isNotBlank()) {
                val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = baseTypeface
                    textSize = 18f
                    color = mutedInk
                    letterSpacing = 0.14f
                    textAlign = headerPaintAlign
                }
                canvas.drawText(config.dateText.uppercase(), headerAnchorX, cursorY + 18f, datePaint)
                cursorY += 34f
            }

            if (config.showTitle && config.title.isNotBlank()) {
                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(titleTypeface, Typeface.BOLD)
                    textSize = when (config.template) {
                        EditorialPageTemplate.EDITORIAL_MAGAZINE -> 52f
                        EditorialPageTemplate.ACADEMIC_PAPER -> 38f
                        else -> 42f
                    }
                    color = inkColor
                }
                val titleLayout = StaticLayout.Builder.obtain(
                    config.title,
                    0,
                    config.title.length,
                    titlePaint,
                    contentWidth.toInt(),
                )
                    .setAlignment(resolvedTitleAlign.toLayoutAlignment())
                    .setLineSpacing(0f, 1.15f)
                    .setIncludePad(false)
                    .build()
                canvas.save()
                canvas.translate(left, cursorY)
                titleLayout.draw(canvas)
                canvas.restore()
                cursorY += titleLayout.height + 16f
            }

            if (config.showAuthor && config.author.isNotBlank()) {
                val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = baseTypeface
                    textSize = 20f
                    color = accentColor
                    letterSpacing = 0.08f
                    textAlign = headerPaintAlign
                }
                canvas.drawText("by ${config.author}", headerAnchorX, cursorY + 14f, authorPaint)
                cursorY += 32f
            }

            if (config.showHeaderLine) {
                val hPaint = Paint().apply {
                    color = faintLine
                    strokeWidth = if (config.template == EditorialPageTemplate.EDITORIAL_MAGAZINE) 2.5f else 1.5f
                }
                canvas.drawLine(left, cursorY + 6f, right, cursorY + 6f, hPaint)
                cursorY += 18f
            } else if (config.showSeparator) {
                val sepPaint = Paint().apply {
                    color = accentColor
                    alpha = 175
                    strokeWidth = 2.2f
                }
                val sepStart = when (resolvedTitleAlign) {
                    QuoteAlignment.LEFT -> left
                    QuoteAlignment.CENTER -> pRect.centerX() - 28f
                    QuoteAlignment.RIGHT -> right - 56f
                }
                canvas.drawLine(sepStart, cursorY + 6f, sepStart + 56f, cursorY + 6f, sepPaint)
                cursorY += 18f
            }

            bodyStartY = top + paginated.firstPageHeaderHeight
        } else {
            // Running header on subsequent pages
            if (config.showTitle && config.title.isNotBlank()) {
                val runPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = baseTypeface
                    textSize = 16f
                    color = mutedInk
                    letterSpacing = 0.14f
                    textAlign = headerPaintAlign
                }
                canvas.drawText(config.title.uppercase(), headerAnchorX, top + 16f, runPaint)
            }
            if (config.showHeaderLine) {
                canvas.drawLine(left, top + 28f, right, top + 28f, Paint().apply { color = faintLine; strokeWidth = 1.2f })
            }
            bodyStartY = top + paginated.otherPageHeaderHeight
        }

        // Draw Body Text Slice (with vertical position alignment support)
        val sliceHeight = (slice.bottomPx - slice.topPx).toFloat()
        val availableBodyHeight = (pRect.bottom - paginated.marginBottom - paginated.footerReserveHeight) - bodyStartY
        val adjustedBodyY = when (config.verticalPosition) {
            VerticalPosition.TOP -> bodyStartY
            VerticalPosition.CENTER -> bodyStartY + ((availableBodyHeight - sliceHeight).coerceAtLeast(0f) / 2f)
            VerticalPosition.BOTTOM -> bodyStartY + (availableBodyHeight - sliceHeight).coerceAtLeast(0f)
        }

        if (slice.endLine > slice.startLine) {
            canvas.save()
            canvas.translate(left, adjustedBodyY - slice.topPx)
            canvas.clipRect(0f, slice.topPx.toFloat(), contentWidth, slice.bottomPx.toFloat())
            paginated.bodyLayout.draw(canvas)
            canvas.restore()
        }

        // Render first embedded local attachment neatly on the final page below text if space permits
        if (slice.pageNumber == paginated.totalPages) {
            val firstAttachment = RichTextHelper.extractAttachments(config.content).firstOrNull()
            if (firstAttachment != null) {
                val thumbTop = adjustedBodyY + sliceHeight + 28f
                val maxThumbBottom = pRect.bottom - paginated.marginBottom - paginated.footerReserveHeight - 12f
                val availH = maxThumbBottom - thumbTop
                if (availH > 120f) {
                    val bmpAttach = ShareFrameAndBackdropDrawer.decodeAttachmentThumbnail(
                        firstAttachment.path,
                        contentWidth.toInt().coerceAtLeast(320),
                    )
                    if (bmpAttach != null) {
                        val imgRatio = bmpAttach.width.toFloat() / bmpAttach.height.coerceAtLeast(1)
                        var drawW = contentWidth * 0.72f
                        var drawH = drawW / imgRatio
                        if (drawH > availH) {
                            drawH = availH
                            drawW = drawH * imgRatio
                        }
                        val dx = pRect.centerX() - drawW / 2f
                        val dstRect = RectF(dx, thumbTop, dx + drawW, thumbTop + drawH)
                        val clipPath = android.graphics.Path().apply {
                            addRoundRect(dstRect, 14f, 14f, android.graphics.Path.Direction.CW)
                        }
                        canvas.save()
                        canvas.clipPath(clipPath)
                        canvas.drawBitmap(bmpAttach, null, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
                        canvas.restore()
                        bmpAttach.recycle()
                    }
                }
            }
        }

        // Draw Footer (line, page numbering, optional LNtyping mark)
        val footerY = pRect.bottom - paginated.marginBottom * 0.52f
        if (config.showFooterLine) {
            canvas.drawLine(
                left,
                footerY - 32f,
                right,
                footerY - 32f,
                Paint().apply { color = faintLine; strokeWidth = 1.2f },
            )
        }

        if (config.showPageNumber) {
            val pagePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = baseTypeface
                textSize = 18f
                color = mutedInk
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.08f
            }
            val label = if (paginated.totalPages > 1) {
                "— ${slice.pageNumber} / ${paginated.totalPages} —"
            } else {
                "— ${slice.pageNumber} —"
            }
            canvas.drawText(label, pRect.centerX(), footerY, pagePaint)
        }

        if (config.showBranding) {
            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
                textSize = 18f
                color = accentColor
                alpha = 180
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("LNtyping", right, footerY, brandPaint)
        }

        return bitmap
    }

    private fun formatParagraphs(raw: String, paragraphSpacingPx: Float): String {
        if (paragraphSpacingPx < 10f) return raw
        // Normalize Windows line endings and preserve explicit paragraph breaks cleanly
        return raw.replace("\r\n", "\n")
    }

    private fun computeFirstPageHeaderHeight(config: PageDesignConfig): Float {
        var h = 12f
        if (config.template == EditorialPageTemplate.MODERN_LITERARY) h += 24f
        if (config.showDate && config.dateText.isNotBlank()) h += 38f
        if (config.showTitle && config.title.isNotBlank()) {
            val approxLines = ((config.title.length / 26) + 1).coerceIn(1, 3)
            h += approxLines * 50f + 22f
        }
        if (config.showAuthor && config.author.isNotBlank()) h += 36f
        if (config.showHeaderLine || config.showSeparator) h += 24f
        return h + config.headerSpacingPx * 0.55f
    }

    private fun adjustBrightness(color: Int, factor: Float): Int {
        val f = factor.coerceIn(0.6f, 1.2f)
        val r = (Color.red(color) * f).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * f).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * f).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(color), r, g, b)
    }

    private fun isDark(color: Int): Boolean {
        val lum = 0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)
        return lum < 115
    }
}
