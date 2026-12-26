package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.util.LruCache
import com.example.model.ColorMatchMode
import com.example.model.IconGridSize
import com.example.model.RetroPalette
import com.example.model.RetroPalettes
import com.example.model.RetroThemeId
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Real-time app icon converter that transforms Android Drawable icons into crisp 8-bit
 * pixel art logos matching the active palette using Bayer 4x4 ordered dithering.
 */
class PixelIconEngine {

    private val bayer4x4 = arrayOf(
        intArrayOf(0, 8, 2, 10),
        intArrayOf(12, 4, 14, 6),
        intArrayOf(3, 11, 1, 9),
        intArrayOf(15, 7, 13, 5),
    )

    // Cache stores converted small pixel Bitmaps (12x12..24x24), tiny memory footprint.
    private val cache = object : LruCache<String, Bitmap>(400) {}

    fun buildCacheKey(
        packageName: String,
        themeId: RetroThemeId,
        batterySaver: Boolean,
        gridSize: IconGridSize,
        useBayerDither: Boolean,
        showOutline: Boolean,
        matchMode: ColorMatchMode,
    ): String = "$packageName|${themeId.id}|$batterySaver|${gridSize.pixels}|$useBayerDither|$showOutline|${matchMode.id}"

    fun getCachedOrConvert(
        packageName: String,
        drawable: Drawable,
        themeId: RetroThemeId,
        batterySaver: Boolean,
        gridSize: IconGridSize,
        useBayerDither: Boolean,
        showOutline: Boolean,
        matchMode: ColorMatchMode,
    ): Bitmap {
        val key = buildCacheKey(packageName, themeId, batterySaver, gridSize, useBayerDither, showOutline, matchMode)
        cache.get(key)?.let { if (!it.isRecycled) return it }

        val source = drawableToBitmap(drawable, gridSize.pixels)
        val palette = RetroPalettes.get(themeId, batterySaver)
        val effectiveLuminance = when (matchMode) {
            ColorMatchMode.AUTO -> themeId.isMonochromeLadder
            ColorMatchMode.LUMINANCE -> true
            ColorMatchMode.PERCEPTUAL_RGB -> false
        }
        val converted = convertBitmap(
            source = source,
            palette = palette,
            useBayerDither = useBayerDither,
            useLuminance = effectiveLuminance,
            showOutline = showOutline,
        )
        source.recycle()
        cache.put(key, converted)
        return converted
    }

    fun invalidatePackage(packageName: String) {
        val snapshot = cache.snapshot()
        for (key in snapshot.keys) {
            if (key.startsWith("$packageName|")) {
                cache.remove(key)
            }
        }
    }

    fun clearCache() {
        cache.evictAll()
    }

    fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bmp
    }

    /**
     * Pure bitmap conversion algorithm suitable for both live app icons and Settings preview.
     */
    fun convertBitmap(
        source: Bitmap,
        palette: RetroPalette,
        useBayerDither: Boolean,
        useLuminance: Boolean,
        showOutline: Boolean,
    ): Bitmap {
        val width = source.width
        val height = source.height
        val srcPixels = IntArray(width * height)
        source.getPixels(srcPixels, 0, width, 0, 0, width, height)

        val outPixels = IntArray(width * height)
        val paletteColors = palette.iconPaletteArgb
        val spread = if (useLuminance) 42f else 36f

        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val px = srcPixels[idx]
                val alpha = Color.alpha(px)
                if (alpha < 88) {
                    outPixels[idx] = Color.TRANSPARENT
                    continue
                }

                // Slight contrast boost so flattened app icons read cleanly at 16x16.
                val ditherShift = if (useBayerDither) {
                    ((bayer4x4[y and 3][x and 3] / 16f) - 0.46875f) * spread
                } else {
                    0f
                }

                val r = clampChannel(enhanceContrast(Color.red(px)) + ditherShift)
                val g = clampChannel(enhanceContrast(Color.green(px)) + ditherShift)
                val b = clampChannel(enhanceContrast(Color.blue(px)) + ditherShift)

                outPixels[idx] = if (useLuminance) {
                    val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                    val pIndex = (luma * (paletteColors.size - 1))
                        .roundToInt()
                        .coerceIn(0, paletteColors.lastIndex)
                    paletteColors[pIndex]
                } else {
                    findClosestPerceptualColor(r, g, b, paletteColors)
                }
            }
        }

        if (showOutline) {
            val outlined = outPixels.copyOf()
            val outlineColor = palette.outlineColorArgb
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val idx = y * width + x
                    if (outPixels[idx] != Color.TRANSPARENT) continue
                    val touchesOpaque =
                        (x > 0 && outPixels[idx - 1] != Color.TRANSPARENT) ||
                            (x < width - 1 && outPixels[idx + 1] != Color.TRANSPARENT) ||
                            (y > 0 && outPixels[idx - width] != Color.TRANSPARENT) ||
                            (y < height - 1 && outPixels[idx + width] != Color.TRANSPARENT)
                    if (touchesOpaque) {
                        outlined[idx] = outlineColor
                    }
                }
            }
            return Bitmap.createBitmap(outlined, width, height, Bitmap.Config.ARGB_8888)
        }

        return Bitmap.createBitmap(outPixels, width, height, Bitmap.Config.ARGB_8888)
    }

    /** Generates a vibrant sample icon bitmap so Settings can demonstrate live quantization. */
    fun createPreviewSampleIcon(sizePx: Int = 64): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = android.graphics.Paint().apply { isAntiAlias = true }

        // Rounded outer badge
        paint.color = Color.rgb(32, 130, 235)
        canvas.drawRoundRect(
            sizePx * 0.08f,
            sizePx * 0.08f,
            sizePx * 0.92f,
            sizePx * 0.92f,
            sizePx * 0.22f,
            sizePx * 0.22f,
            paint,
        )
        // Diagonal sun accent
        paint.color = Color.rgb(255, 200, 50)
        canvas.drawCircle(sizePx * 0.64f, sizePx * 0.34f, sizePx * 0.16f, paint)
        // Stylized rocket/controller chevron
        paint.color = Color.rgb(245, 250, 255)
        val path = android.graphics.Path().apply {
            moveTo(sizePx * 0.24f, sizePx * 0.72f)
            lineTo(sizePx * 0.45f, sizePx * 0.36f)
            lineTo(sizePx * 0.64f, sizePx * 0.62f)
            lineTo(sizePx * 0.78f, sizePx * 0.50f)
            lineTo(sizePx * 0.80f, sizePx * 0.76f)
            lineTo(sizePx * 0.24f, sizePx * 0.76f)
            close()
        }
        canvas.drawPath(path, paint)
        // Small warm stripe
        paint.color = Color.rgb(240, 75, 110)
        canvas.drawRect(sizePx * 0.24f, sizePx * 0.70f, sizePx * 0.78f, sizePx * 0.78f, paint)
        return bmp
    }

    private fun enhanceContrast(channel: Int): Float {
        val centered = (channel - 128f) * 1.18f + 128f
        return centered
    }

    private fun clampChannel(value: Float): Int = value.roundToInt().coerceIn(0, 255)

    private fun findClosestPerceptualColor(r: Int, g: Int, b: Int, palette: IntArray): Int {
        var bestColor = palette[0]
        var bestDist = Int.MAX_VALUE
        for (candidate in palette) {
            val cr = Color.red(candidate)
            val cg = Color.green(candidate)
            val cb = Color.blue(candidate)
            val dr = r - cr
            val dg = g - cg
            val db = b - cb
            // Weighted perceptual distance (redmean-inspired lightweight approximation)
            val rMean = (r + cr) / 2
            val dist = (((512 + rMean) * dr * dr) shr 8) + (4 * dg * dg) + (((767 - rMean) * db * db) shr 8)
            if (dist < bestDist) {
                bestDist = dist
                bestColor = candidate
            }
        }
        return bestColor
    }

    companion object {
        fun calculateContrastDelta(a: Int, b: Int): Int {
            return abs(Color.red(a) - Color.red(b)) +
                abs(Color.green(a) - Color.green(b)) +
                abs(Color.blue(a) - Color.blue(b))
        }
    }
}
