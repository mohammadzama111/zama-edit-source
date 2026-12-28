package com.zama.edit.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.OverlaySettings
import com.zama.edit.model.TextLayer

/**
 * Burns text layers into the exported video. Each frame is drawn from scratch, so the
 * animation presets (fade, slide, pop) are computed per frame and end up in the file itself.
 */
object TextBurner {

    private const val ANIM_MS = 400L

    fun overlayBitmap(layers: List<TextLayer>, width: Int, height: Int, frameUs: Long, segmentStartMs: Long): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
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
            val dy = if (layer.animation == "slide") (1f - progress) * height * 0.08f else 0f
            val exitProgress = when (layer.exitAnimation) {
                "none" -> 1f
                else -> (((layer.endMs - segmentStartMs) * 1000L - frameUs).toFloat() / (ANIM_MS * 1000f)).coerceIn(0f, 1f)
            }
            if (exitProgress <= 0f) return@forEach
            val alpha = if (layer.animation == "none" && layer.exitAnimation == "none") 255
            else (255 * progress * exitProgress).toInt().coerceIn(0, 255)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = layer.colorArgb
                textSize = px
                typeface = Typeface.create(layer.font, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                this.alpha = alpha
                if (layer.shadow) setShadowLayer(px * 0.08f, 0f, px * 0.04f, 0xAA000000.toInt())
            }
            val cx = layer.x * width
            val cy = layer.y * height + dy
            if (layer.rotation != 0f) {
                canvas.save()
                canvas.rotate(layer.rotation, cx, cy)
                canvas.drawText(layer.text, cx, cy, paint)
                canvas.restore()
            } else {
                canvas.drawText(layer.text, cx, cy, paint)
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
