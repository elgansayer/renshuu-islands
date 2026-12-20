package com.elgansayer.renshuuislands.ui

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.PathParser
import java.io.ByteArrayOutputStream

/**
 * The web reference island illustration (art.js `island(color, variant)`, viewBox 320x208),
 * reproduced element by element. `C` stands for the island colour. Variant 2 swaps the cottage
 * for a snow-capped mountain. Drawn by Compose ([IslandArtwork]) and as lock-screen artwork.
 */
object IslandArt {
    const val W = 320f
    const val H = 208f
    private const val C = 0

    sealed interface Shape { val color: Long; val alpha: Float }
    data class Fill(val d: String, override val color: Long, override val alpha: Float = 1f) : Shape
    data class Stroke(val d: String, override val color: Long, override val alpha: Float = 1f, val width: Float = 1f, val round: Boolean = true) : Shape
    data class Ellipse(val cx: Float, val cy: Float, val rx: Float, val ry: Float, override val color: Long, override val alpha: Float, val stroke: Boolean) : Shape

    private fun shapes(variant: Int): List<Shape> = buildList {
        add(Ellipse(160f, 156f, 137f, 32f, C.toLong(), .11f, true))
        add(Ellipse(160f, 156f, 116f, 24f, C.toLong(), .14f, true))
        add(Stroke("M24 124h20m223 13h22M62 182h31m117 0h32", C.toLong(), .2f))
        add(Ellipse(239f, 42f, 18f, 18f, 0xFFE2C28F, .85f, false))
        add(Ellipse(239f, 42f, 27f, 27f, 0xFFE2C28F, .09f, true))
        add(Fill("m64 45 2-5 2 5 5 2-5 2-2 5-2-5-5-2ZM269 89l1-3 1 3 3 1-3 1-1 3-1-3-3-1Z", C.toLong(), .7f))
        add(Ellipse(92f, 28f, 1.3f, 1.3f, C.toLong(), .4f, false))
        add(Ellipse(213f, 23f, 1.3f, 1.3f, C.toLong(), .4f, false))
        add(Fill("M66 136c4 25 40 42 94 42s92-18 94-42l-94-40-94 40Z", 0xFF243C3A))
        add(Fill("M70 139c9 16 44 30 90 30 47 0 79-12 90-30-24-10-58-18-90-18s-67 7-90 18Z", 0xFF38564B))
        add(Ellipse(160f, 134f, 95f, 33f, C.toLong(), .75f, false))
        add(Fill("M71 132c20-6 33-22 52-28 24-9 43-12 62-5 21 8 26 22 63 32-26 14-58 24-90 23-39-1-66-8-87-22Z", C.toLong()))
        add(Fill("M98 125c14-6 24-33 44-37 19-4 29 11 38 26-21-7-44 0-54 8-12 10-21 11-28 3Z", 0xFF6B946C))
        add(Fill("M155 108c13-15 20-25 31-20 8 4 17 21 27 30-14 3-34 0-58-10Z", 0xFF83A979))
        add(Stroke("M158 109c-16 15 30 17 22 28-5 6-25 8-22 18", 0xFFE3DBB2, 1f, 6f))
        if (variant == 2) {
            add(Fill("m151 99 20-45 23 45Z", 0xFF608170))
            add(Fill("m165 68 6-14 7 14-7-3Z", 0xFFD8E1CD))
        } else {
            add(Fill("M140 100V78h28v22Z", 0xFFE5D7B6))
            add(Fill("m134 79 20-17 21 17Z", 0xFFAC765D))
            add(Fill("M151 88h7v12", 0xFF45615B))
            add(Fill("M161 69v-9h5v13", 0xFF7C6658))
        }
        add(Stroke("M104 126V89m0 17-9-7m9 0 8-9M215 134v-35m0 15-8-7", 0xFF486344, 1f, 3f))
        add(Fill("m104 67-16 30h10l-14 17h40l-14-17h10Z", 0xFF4F7554))
        add(Fill("m215 79-13 25h7l-12 16h36l-13-16h8Z", 0xFF567B53))
        add(Stroke("M88 136h6m30 8h5m91-4h5", 0xFF64845B, 1f, 2f))
        add(Stroke("M244 159h13m-190 2h14m71 28h24", C.toLong(), .3f))
        add(Stroke("M77 68c4-4 7-4 11 0m0 0c4-4 7-4 11 0", C.toLong(), .4f))
    }

    private val cache = HashMap<Int, List<Shape>>()
    fun of(variant: Int): List<Shape> {
        val v = if (variant == 2) 2 else 0
        return synchronized(cache) { cache.getOrPut(v) { shapes(v) } }
    }

    fun parseColor(hex: String?, fallback: Long = 0xFFA5CDA0): Long {
        val h = hex?.removePrefix("#") ?: return fallback
        return when (h.length) {
            6 -> 0xFF000000 or h.toLong(16)
            else -> fallback
        }
    }

    /** Variant per level as on the journey map: N3 shows the mountain. */
    fun variantFor(level: String): Int = when (level) { "N5" -> 0; "N4" -> 1; "N3" -> 2; "N2" -> 3; else -> 0 }

    private val pngCache = object : LinkedHashMap<String, ByteArray>(16, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?) = size > 12
    }

    /** PNG artwork for the media session (lock screen, notification, Bluetooth displays). */
    fun png(colorHex: String?, variant: Int, background: Long = 0xFF10191E, size: Int = 384): ByteArray = synchronized(pngCache) {
        pngCache.getOrPut("$colorHex/$variant/$background/$size") {
            val bmp = createBitmap(size, size)
            val canvas = Canvas(bmp)
            canvas.drawColor(background.toInt())
            val scale = size / W
            canvas.translate(0f, (size - H * scale) / 2f)
            canvas.scale(scale, scale)
            draw(canvas, parseColor(colorHex), variant)
            ByteArrayOutputStream().use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out); bmp.recycle(); out.toByteArray() }
        }
    }

    fun draw(canvas: Canvas, color: Long, variant: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (s in of(variant)) {
            val argb = if (s.color == C.toLong()) color else s.color
            paint.color = argb.toInt()
            paint.alpha = (s.alpha * 255).toInt()
            when (s) {
                is Fill -> { paint.style = Paint.Style.FILL; canvas.drawPath(PathParser.createPathFromPathData(s.d), paint) }
                is Stroke -> {
                    paint.style = Paint.Style.STROKE; paint.strokeWidth = s.width
                    paint.strokeCap = if (s.round) Paint.Cap.ROUND else Paint.Cap.BUTT
                    canvas.drawPath(PathParser.createPathFromPathData(s.d), paint)
                }
                is Ellipse -> {
                    paint.style = if (s.stroke) Paint.Style.STROKE else Paint.Style.FILL; paint.strokeWidth = 1f
                    canvas.drawOval(s.cx - s.rx, s.cy - s.ry, s.cx + s.rx, s.cy + s.ry, paint)
                }
            }
        }
    }
}
