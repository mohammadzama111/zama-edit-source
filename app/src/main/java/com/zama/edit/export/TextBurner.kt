package com.zama.edit.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Typeface
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.OverlaySettings
import com.zama.edit.model.TextLayer

/**
 * Burns text layers into the exported video.
 *
 * One bitmap and one Paint are reused for every frame. A fresh 1080x1920 ARGB bitmap per frame
 * is ~8 MB of garbage at 30 fps, which stalls or crashes a 2-3 GB phone mid-export.
 * Only the export thread calls getBitmap, so the shared objects are never touched concurrently.
 */
object TextBurner {

    private const val ANIM_MS = 400L

    private var surface: Bitmap? = null
    private var canvas: Canvas? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun surfaceFor(width: Int, height: Int): Bitmap {
        val current = surface
        if (current != null && !current.isRecycled && current.width == width && current.height == height) {
            return current
        }
        current?.recycle()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        surface = bmp
        canvas = Canvas(bmp)
        return bmp
    }

    fun overlayBitmap(layers: List<TextLayer>, width: Int, height: Int, frameUs: Long, segmentStartMs: Long): Bitmap {
        val bmp = surfaceFor(width, height)
        val c = canvas ?: Canvas(bmp).also { canvas = it }
        c.drawColor(0, PorterDuff.Mode.CLEAR)
        layers.forEach { layer ->
            if (layer.text.isBlank()) return@forEach
            val layerStartUs = (layer.startMs - segmentStartMs) * 1000L
            val elapsedUs = frameUs - layerStartUs
            val progress = when (layer.animation) {
                "none" -> 1f
                else -> (elapsedUs.toFloat() / (ANIM_MS * 1000f)).coerceIn(0f, 1f)
            }
            if (progress <= 0f) return@forEach
            val basePx = layer.sizeSp * height / 400f
            val px = if (layer.animation == "pop") basePx * (0.6f + 0.4f * progress) else basePx
            val dyEnter = if (layer.animation == "slide") (1f - progress) * height * 0.08f else 0f
            val exitProgress = when (layer.exitAnimation) {
                "none" -> 1f
                else -> (((layer.endMs - segmentStartMs) * 1000L - frameUs).toFloat() / (ANIM_MS * 1000f)).coerceIn(0f, 1f)
            }
            if (exitProgress <= 0f) return@forEach
            val alpha = if (layer.animation == "none" && layer.exitAnimation == "none") 255
            else (255 * progress * exitProgress).toInt().coerceIn(0, 255)
            paint.reset()
            paint.isAntiAlias = true
            paint.color = layer.colorArgb
            paint.textSize = px
            paint.typeface = Typeface.create(layer.font, Typeface.BOLD)
            paint.textAlign = Paint.Align.CENTER
            paint.alpha = alpha
            if (layer.shadow) paint.setShadowLayer(px * 0.08f, 0f, px * 0.04f, 0xAA000000.toInt())
            val dyExit = if (layer.exitAnimation == "slide") (1f - exitProgress) * height * 0.08f else 0f
            val cx = layer.x * width
            val cy = layer.y * height + dyEnter + dyExit
            if (layer.rotation != 0f) {
                c.save()
                c.rotate(layer.rotation, cx, cy)
                c.drawText(layer.text, cx, cy, paint)
                c.restore()
            } else {
                c.drawText(layer.text, cx, cy, paint)
            }
        }
        return bmp
    }

    fun effect(layers: List<TextLayer>, width: Int, height: Int, segmentStartMs: Long): OverlayEffect {
        val settings = OverlaySettings.Builder().build()
        val overlay = object : BitmapOverlay() {
            override fun getBitmap(presentationTimeUs: Long): Bitmap =
                overlayBitmap(layers, width, height, presentationTimeUs, segmentStartMs)
        }
        return OverlayEffect(listOf(overlay))
    }
}
