package com.example.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.R
import java.io.File

/**
 * Shared vector renderer for LNtyping Share Studio frame themes, atmospheric background themes,
 * and embedded local image attachments so live previews and 4K exports match identically.
 */
object ShareFrameAndBackdropDrawer {

    fun drawBackgroundTheme(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        theme: ShareBackgroundTheme,
        fallbackColor: Int,
    ) {
        if (theme == ShareBackgroundTheme.DEFAULT) {
            canvas.drawColor(fallbackColor)
            return
        }

        val grad = LinearGradient(
            0f,
            0f,
            width * 0.85f,
            height.toFloat(),
            theme.topHex.toInt(),
            theme.bottomHex.toInt(),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { shader = grad })

        if (theme.hasSpotlight) {
            val glow = RadialGradient(
                width * 0.5f,
                height * 0.34f,
                maxOf(width, height) * 0.72f,
                intArrayOf(
                    Color.argb(66, 245, 208, 138),
                    Color.argb(18, 220, 175, 100),
                    Color.argb(105, 0, 0, 0),
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { shader = glow })
        }

        if (theme.hasGrain) {
            val grain = runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeResource(context.resources, R.drawable.img_paper_grain, opts)
            }.getOrNull()
            if (grain != null) {
                val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 115 }
                canvas.drawBitmap(grain, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), p)
                grain.recycle()
            }
        }
    }

    fun drawFrameTheme(
        canvas: Canvas,
        rect: RectF,
        frameTheme: ShareFrameTheme,
        accentColor: Int,
        inkColor: Int,
        scale: Float,
    ) {
        if (frameTheme == ShareFrameTheme.NONE) return
        val s = scale.coerceAtLeast(0.4f)
        val inset = 28f * s

        when (frameTheme) {
            ShareFrameTheme.NONE -> Unit

            ShareFrameTheme.CLASSIC_DOUBLE -> {
                val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = accentColor
                    alpha = 185
                    strokeWidth = 2.6f * s
                }
                val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = accentColor
                    alpha = 115
                    strokeWidth = 1.2f * s
                }
                canvas.drawRect(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset, outer)
                val in2 = inset + 10f * s
                canvas.drawRect(rect.left + in2, rect.top + in2, rect.right - in2, rect.bottom - in2, inner)
            }

            ShareFrameTheme.VINTAGE_CORNERS -> {
                val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = accentColor
                    alpha = 205
                    strokeWidth = 2.8f * s
                    strokeCap = Paint.Cap.SQUARE
                }
                val l = rect.left + inset
                val t = rect.top + inset
                val r = rect.right - inset
                val b = rect.bottom - inset
                val arm = 48f * s

                // Outer faint hairline box
                canvas.drawRect(
                    l + 6f * s,
                    t + 6f * s,
                    r - 6f * s,
                    b - 6f * s,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        color = accentColor
                        alpha = 65
                        strokeWidth = 1.2f * s
                    },
                )
                // Four corner L brackets
                canvas.drawLine(l, t, l + arm, t, lineP)
                canvas.drawLine(l, t, l, t + arm, lineP)
                canvas.drawLine(r - arm, t, r, t, lineP)
                canvas.drawLine(r, t, r, t + arm, lineP)
                canvas.drawLine(l, b - arm, l, b, lineP)
                canvas.drawLine(l, b, l + arm, b, lineP)
                canvas.drawLine(r - arm, b, r, b, lineP)
                canvas.drawLine(r, b - arm, r, b, lineP)
            }

            ShareFrameTheme.GALLERY_MAT -> {
                val matPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = Color.argb(46, Color.red(inkColor), Color.green(inkColor), Color.blue(inkColor))
                    strokeWidth = 26f * s
                }
                val half = 13f * s
                canvas.drawRect(rect.left + half, rect.top + half, rect.right - half, rect.bottom - half, matPaint)
                val bevel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = accentColor
                    alpha = 135
                    strokeWidth = 1.6f * s
                }
                val bi = 28f * s
                canvas.drawRect(rect.left + bi, rect.top + bi, rect.right - bi, rect.bottom - bi, bevel)
            }

            ShareFrameTheme.GILDED_FOIL -> {
                val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = accentColor
                    alpha = 215
                    strokeWidth = 2.0f * s
                }
                val l = rect.left + inset
                val t = rect.top + inset
                val r = rect.right - inset
                val b = rect.bottom - inset
                canvas.drawRoundRect(RectF(l, t, r, b), 18f * s, 18f * s, gold)

                val fillGold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor; alpha = 225 }
                drawDiamond(canvas, rect.centerX(), t, 7f * s, fillGold)
                drawDiamond(canvas, rect.centerX(), b, 7f * s, fillGold)
                drawDiamond(canvas, l, rect.centerY(), 6f * s, fillGold)
                drawDiamond(canvas, r, rect.centerY(), 6f * s, fillGold)
            }

            ShareFrameTheme.MANUSCRIPT_RULE -> {
                val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(120, 186, 88, 72)
                    strokeWidth = 2.2f * s
                }
                val x = rect.left + 74f * s
                canvas.drawLine(x, rect.top + 18f * s, x, rect.bottom - 18f * s, marginPaint)
                val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    alpha = 115
                    strokeWidth = 1.4f * s
                }
                canvas.drawLine(rect.left + 20f * s, rect.top + 28f * s, rect.right - 20f * s, rect.top + 28f * s, rulePaint)
                canvas.drawLine(rect.left + 20f * s, rect.bottom - 28f * s, rect.right - 20f * s, rect.bottom - 28f * s, rulePaint)
            }

            ShareFrameTheme.STUDIO_FILM -> {
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = inkColor
                    alpha = 200
                    strokeWidth = 14f * s
                }
                canvas.drawRect(rect.left + 7f * s, rect.top + 7f * s, rect.right - 7f * s, rect.bottom - 7f * s, border)
                val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    alpha = 190
                }
                var ny = rect.top + 46f * s
                while (ny < rect.bottom - 46f * s) {
                    canvas.drawRoundRect(
                        RectF(rect.left + 3f * s, ny, rect.left + 11f * s, ny + 18f * s),
                        2f * s,
                        2f * s,
                        notchPaint,
                    )
                    canvas.drawRoundRect(
                        RectF(rect.right - 11f * s, ny, rect.right - 3f * s, ny + 18f * s),
                        2f * s,
                        2f * s,
                        notchPaint,
                    )
                    ny += 56f * s
                }
            }

            ShareFrameTheme.POSTCARD_AIRMAIL -> {
                val dashed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = accentColor
                    alpha = 190
                    strokeWidth = 2.6f * s
                    pathEffect = DashPathEffect(floatArrayOf(18f * s, 12f * s), 0f)
                }
                canvas.drawRoundRect(
                    RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset),
                    10f * s,
                    10f * s,
                    dashed,
                )
                val stamp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = Color.argb(150, 178, 86, 70)
                    strokeWidth = 1.8f * s
                }
                val sSize = 54f * s
                canvas.drawRect(
                    rect.right - inset - sSize - 16f * s,
                    rect.top + inset + 16f * s,
                    rect.right - inset - 16f * s,
                    rect.top + inset + 16f * s + sSize * 1.15f,
                    stamp,
                )
            }
        }
    }

    private fun drawDiamond(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        canvas.drawPath(path, paint)
    }

    /** Safely decodes a local app-private image attachment scaled down for page rendering. */
    fun decodeAttachmentThumbnail(path: String, maxWidthPx: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxWidthPx) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }
}
