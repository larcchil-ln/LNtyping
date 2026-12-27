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
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.util.RichTextHelper

object QuoteCardRenderer {

    fun render(
        context: Context,
        config: QuoteDesignConfig,
        outputMaxDimension: Int = 1080,
    ): Bitmap {
        val ratio = config.effectiveAspectRatio
        val width: Int
        val height: Int
        if (ratio >= 1f) {
            width = outputMaxDimension
            height = (outputMaxDimension / ratio).toInt().coerceAtLeast(360)
        } else {
            height = outputMaxDimension
            width = (outputMaxDimension * ratio).toInt().coerceAtLeast(360)
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = minOf(width, height) / 1080f

        val bgColor = config.bgColorHex.toInt()
        val textColor = config.textColorHex.toInt()
        val accentColor = config.accentColorHex.toInt()
        val mutedTextColor = Color.argb(175, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
        val subtleLineColor = Color.argb(95, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))

        // Backdrop fill (supports curated gradient/spotlight/grain background themes)
        val hasBackdropTheme = config.backgroundTheme != ShareBackgroundTheme.DEFAULT
        if (hasBackdropTheme) {
            ShareFrameAndBackdropDrawer.drawBackgroundTheme(
                context = context,
                canvas = canvas,
                width = width,
                height = height,
                theme = config.backgroundTheme,
                fallbackColor = bgColor,
            )
            val pad = minOf(width, height) * 0.055f
            val cardRect = RectF(pad, pad, width - pad, height - pad)
            val shadowP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 0, 0, 0) }
            canvas.drawRoundRect(
                RectF(cardRect.left + 8f * scale, cardRect.top + 12f * scale, cardRect.right + 8f * scale, cardRect.bottom + 12f * scale),
                20f * scale,
                20f * scale,
                shadowP,
            )
            canvas.drawRoundRect(cardRect, 20f * scale, 20f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
        } else {
            canvas.drawColor(bgColor)
        }

        // Optional subtle paper grain texture
        if (config.showPaperTexture) {
            drawPaperGrain(context, canvas, width, height, isDark(bgColor))
        }

        // Template-specific atmospheric & layout chrome
        val margin = (minOf(width, height) * config.marginPercent).coerceAtLeast(42f * scale)
        val contentLeft = margin
        val contentRight = width - margin
        val contentWidth = (contentRight - contentLeft).toInt().coerceAtLeast(200)

        val baseTypeface = ResourcesCompat.getFont(context, config.font.fontRes) ?: Typeface.MONOSPACE
        val bodyTypeface = if (config.boldWeight) {
            Typeface.create(baseTypeface, Typeface.BOLD)
        } else baseTypeface
        val displayTypeface = ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF

        when (config.template) {
            QuoteTemplate.MIDNIGHT -> {
                // Fine brass double frame
                val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = accentColor
                    alpha = 130
                    strokeWidth = 2.2f * scale
                }
                canvas.drawRect(margin * 0.52f, margin * 0.52f, width - margin * 0.52f, height - margin * 0.52f, framePaint)
                framePaint.strokeWidth = 1f * scale
                framePaint.alpha = 80
                canvas.drawRect(margin * 0.64f, margin * 0.64f, width - margin * 0.64f, height - margin * 0.64f, framePaint)
            }
            QuoteTemplate.SOFT_JOURNAL -> {
                // Delicate horizontal ruled journal lines
                val rulePaint = Paint().apply {
                    color = subtleLineColor
                    alpha = 52
                    strokeWidth = 1.4f * scale
                }
                val step = 54f * scale
                var y = margin * 1.4f
                while (y < height - margin * 1.2f) {
                    canvas.drawLine(margin * 0.7f, y, width - margin * 0.7f, y, rulePaint)
                    y += step
                }
                // Left notebook margin rule
                val marginRule = Paint().apply {
                    color = Color.argb(90, 185, 110, 92)
                    strokeWidth = 1.8f * scale
                }
                canvas.drawLine(margin * 0.85f, 0f, margin * 0.85f, height.toFloat(), marginRule)
            }
            QuoteTemplate.EDITORIAL -> {
                // Strong editorial masthead bar
                val barPaint = Paint().apply { color = accentColor }
                canvas.drawRect(0f, 0f, width.toFloat(), 14f * scale, barPaint)
                val thickLine = Paint().apply {
                    color = textColor
                    strokeWidth = 2.8f * scale
                }
                canvas.drawLine(contentLeft, margin * 0.75f, contentRight, margin * 0.75f, thickLine)
                val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = baseTypeface
                    textSize = 18f * scale
                    color = accentColor
                    letterSpacing = 0.24f
                }
                canvas.drawText("EXCERPT", contentLeft, margin * 0.64f, labelPaint)
            }
            QuoteTemplate.VINTAGE_LETTER -> {
                // Postage stamp corner box + aged frame
                val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = accentColor
                    alpha = 140
                    strokeWidth = 2.5f * scale
                }
                val inset = margin * 0.50f
                canvas.drawRoundRect(
                    RectF(inset, inset, width - inset, height - inset),
                    12f * scale,
                    12f * scale,
                    frame,
                )
                val stampSize = 68f * scale
                val stampRect = RectF(width - inset - stampSize - 22f * scale, inset + 22f * scale, width - inset - 22f * scale, inset + 22f * scale + stampSize * 1.15f)
                frame.strokeWidth = 1.6f * scale
                canvas.drawRect(stampRect, frame)
                val stampText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = baseTypeface
                    textSize = 18f * scale
                    color = accentColor
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("LN", stampRect.centerX(), stampRect.centerY() + 6f * scale, stampText)
            }
            QuoteTemplate.DARK_POETRY -> {
                // Vertical glowing accent rule on left
                val vRule = Paint().apply {
                    color = accentColor
                    strokeWidth = 3.5f * scale
                }
                canvas.drawLine(contentLeft - 24f * scale, height * 0.22f, contentLeft - 24f * scale, height * 0.78f, vRule)
            }
            QuoteTemplate.WARM_EVENING, QuoteTemplate.CINEMATIC_SPOTLIGHT -> {
                // Dramatic warm radial golden spotlight cone
                val cx = width * 0.5f
                val cy = height * if (config.template == QuoteTemplate.CINEMATIC_SPOTLIGHT) 0.44f else 0.48f
                val rad = maxOf(width, height) * 0.65f
                val glow = RadialGradient(
                    cx,
                    cy,
                    rad,
                    intArrayOf(
                        Color.argb(if (config.template == QuoteTemplate.CINEMATIC_SPOTLIGHT) 72 else 60, 255, 220, 152),
                        Color.argb(24, 210, 165, 95),
                        Color.argb(120, 0, 0, 0),
                    ),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP,
                )
                val p = Paint().apply { shader = glow }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), p)
            }
            QuoteTemplate.CLEAN_WHITE -> {
                // Museum gallery mat border
                val mat = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = Color.argb(42, 0, 0, 0)
                    strokeWidth = 2f * scale
                }
                canvas.drawRect(margin * 0.55f, margin * 0.55f, width - margin * 0.55f, height - margin * 0.55f, mat)
            }
            QuoteTemplate.CLASSIC_TYPEWRITER -> {
                // Classic left typewriter ribbon rule
                val rule = Paint().apply {
                    color = accentColor
                    alpha = 180
                    strokeWidth = 4f * scale
                }
                canvas.drawLine(contentLeft, margin * 0.72f, contentLeft + 68f * scale, margin * 0.72f, rule)
            }
            QuoteTemplate.MINIMAL_QUOTE -> Unit
        }

        // Optional cool & professional overlay frame theme
        if (config.frameTheme != ShareFrameTheme.NONE) {
            val fPad = if (hasBackdropTheme) minOf(width, height) * 0.055f else 0f
            ShareFrameAndBackdropDrawer.drawFrameTheme(
                canvas = canvas,
                rect = RectF(fPad, fPad, width - fPad, height - fPad),
                frameTheme = config.frameTheme,
                accentColor = accentColor,
                inkColor = textColor,
                scale = scale,
            )
        }

        // Date at top if enabled
        if (config.showDate && config.dateText.isNotBlank()) {
            val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = baseTypeface
                textSize = 20f * scale
                color = mutedTextColor
                letterSpacing = 0.14f
                textAlign = when (config.alignment) {
                    QuoteAlignment.LEFT -> Paint.Align.LEFT
                    QuoteAlignment.CENTER -> Paint.Align.CENTER
                    QuoteAlignment.RIGHT -> Paint.Align.RIGHT
                }
            }
            val dx = when (config.alignment) {
                QuoteAlignment.LEFT -> contentLeft
                QuoteAlignment.CENTER -> width / 2f
                QuoteAlignment.RIGHT -> contentRight
            }
            val topY = if (config.template == QuoteTemplate.EDITORIAL) margin * 1.15f else margin * 0.96f
            canvas.drawText(config.dateText.uppercase(), dx, topY, datePaint)
        }

        // Oversized decorative opening quotation mark for Editorial / Classic / Clean White
        if (config.template in setOf(QuoteTemplate.EDITORIAL, QuoteTemplate.CLASSIC_TYPEWRITER, QuoteTemplate.CLEAN_WHITE)) {
            val qMark = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayTypeface
                textSize = 112f * scale
                color = accentColor
                alpha = 95
            }
            val qx = if (config.alignment == QuoteAlignment.CENTER) width / 2f - 28f * scale else contentLeft
            canvas.drawText("“", qx, height * 0.27f, qMark)
        }

        // Main quote body — supports inline B/I/U & auto-shrinks font cleanly so nothing clips
        val quoteBodyRaw = config.quoteText.trim().ifEmpty { "Your words belong in the light." }
        val quoteBody = RichTextHelper.toSpannable(quoteBodyRaw, baseTypeface, accentColor)
        if (quoteBody.isEmpty()) quoteBody.append("Your words belong in the light.")
        val maxBodyHeight = height * 0.56f
        var fontSizePx = config.fontSizeSp * scale * 1.15f
        val minFontSizePx = 16f * scale

        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyTypeface
            color = textColor
            textSize = fontSizePx
        }

        var quoteLayout: StaticLayout
        while (true) {
            quotePaint.textSize = fontSizePx
            quoteLayout = StaticLayout.Builder.obtain(
                quoteBody,
                0,
                quoteBody.length,
                quotePaint,
                contentWidth,
            )
                .setAlignment(config.alignment.toLayoutAlignment())
                .setLineSpacing(0f, config.lineSpacingMultiplier.coerceIn(1.1f, 2.2f))
                .setIncludePad(false)
                .build()
            if (quoteLayout.height <= maxBodyHeight || fontSizePx <= minFontSizePx) break
            fontSizePx -= 2f * scale
        }

        val bodyStartY = ((height - quoteLayout.height) / 2f) - 12f * scale
        canvas.save()
        canvas.translate(contentLeft, bodyStartY.coerceAtLeast(margin * 1.35f))
        quoteLayout.draw(canvas)
        canvas.restore()

        // Minimal divider & Author signature below quote
        val authorBlockY = (bodyStartY + quoteLayout.height + 42f * scale)
            .coerceAtMost(height - margin * 1.1f)
        val authorX = when (config.alignment) {
            QuoteAlignment.LEFT -> contentLeft
            QuoteAlignment.CENTER -> width / 2f
            QuoteAlignment.RIGHT -> contentRight
        }
        val dashPaint = Paint().apply {
            color = accentColor
            strokeWidth = 2.2f * scale
        }
        when (config.alignment) {
            QuoteAlignment.LEFT -> canvas.drawLine(contentLeft, authorBlockY - 22f * scale, contentLeft + 46f * scale, authorBlockY - 22f * scale, dashPaint)
            QuoteAlignment.CENTER -> canvas.drawLine(width / 2f - 24f * scale, authorBlockY - 22f * scale, width / 2f + 24f * scale, authorBlockY - 22f * scale, dashPaint)
            QuoteAlignment.RIGHT -> canvas.drawLine(contentRight - 46f * scale, authorBlockY - 22f * scale, contentRight, authorBlockY - 22f * scale, dashPaint)
        }

        if (config.authorName.isNotBlank()) {
            val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = baseTypeface
                textSize = 24f * scale
                color = mutedTextColor
                letterSpacing = 0.08f
                textAlign = when (config.alignment) {
                    QuoteAlignment.LEFT -> Paint.Align.LEFT
                    QuoteAlignment.CENTER -> Paint.Align.CENTER
                    QuoteAlignment.RIGHT -> Paint.Align.RIGHT
                }
            }
            canvas.drawText(config.authorName.trim(), authorX, authorBlockY + 12f * scale, authorPaint)
        }

        // Bottom subtle LNtyping branding
        if (config.showBranding) {
            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayTypeface
                textSize = 22f * scale
                color = accentColor
                alpha = 205
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("LNtyping", width / 2f, height - margin * 0.56f, brandPaint)
        }

        return bitmap
    }

    private fun drawPaperGrain(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        isDarkBg: Boolean,
    ) {
        val grain = runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeResource(context.resources, R.drawable.img_paper_grain, opts)
        }.getOrNull() ?: return
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            alpha = if (isDarkBg) 12 else 58
        }
        canvas.drawBitmap(grain, null, Rect(0, 0, width, height), paint)
        grain.recycle()
    }

    private fun isDark(color: Int): Boolean {
        val lum = 0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)
        return lum < 115
    }
}
