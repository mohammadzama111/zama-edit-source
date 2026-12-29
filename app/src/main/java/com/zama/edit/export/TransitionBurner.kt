package com.zama.edit.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.OverlaySettings

/**
 * Draws the transition colour over a frame with a per-frame alpha, so the dip-to-black/white
 * ends up inside the exported file. One bitmap and one Paint are reused for the whole export.
 */
object TransitionBurner {

    private var surface: Bitmap? = null
    private var canvas: Canvas? = null
    private val paint = Paint()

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

    /**
     * The one place the transition colour is painted. The exporter calls it through [effect];
     * the render test calls it directly, so both draw the same pixels.
     */
    fun overlayBitmap(colorArgb: Int, width: Int, height: Int, alpha: Float): Bitmap {
        val bmp = surfaceFor(width, height)
        val c = canvas ?: Canvas(bmp).also { canvas = it }
        c.drawColor(0, PorterDuff.Mode.CLEAR)
        val clamped = alpha.coerceIn(0f, 1f)
        if (clamped > 0f) {
            paint.reset()
            paint.isAntiAlias = false
            paint.color = colorArgb
            paint.alpha = (clamped * 255f).toInt().coerceIn(0, 255)
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        }
        return bmp
    }

    fun effect(colorArgb: Int, width: Int, height: Int, segmentStartMs: Long, alphaAt: (Long) -> Float): OverlayEffect {
        val settings = OverlaySettings.Builder().build()
        val overlay = object : BitmapOverlay() {
            override fun getBitmap(presentationTimeUs: Long): Bitmap =
                overlayBitmap(colorArgb, width, height, alphaAt(segmentStartMs + presentationTimeUs / 1000L))
        }
        return OverlayEffect(listOf(overlay))
    }
}
