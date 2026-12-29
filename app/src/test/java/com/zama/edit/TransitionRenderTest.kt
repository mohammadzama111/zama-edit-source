package com.zama.edit

import android.graphics.Bitmap
import android.graphics.Canvas
import com.zama.edit.export.TransitionBurner
import com.zama.edit.model.Clip
import com.zama.edit.model.Project
import com.zama.edit.model.Transitions
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders what the exporter draws, using the same code the exporter runs:
 * [Transitions.alphaAt] for the alpha and [TransitionBurner.overlayBitmap] for the pixels.
 * The only thing added here is the compositing step Media3's OverlayEffect does (overlay drawn
 * over the clip frame), because there is no GPU and no device on the build box.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class TransitionRenderTest {

    @Test
    fun dipToBlackFrames() {
        val w = 360
        val h = 640
        val project = Project(
            clips = listOf(
                Clip(uri = "clip-a.mp4", sourceDurationMs = 1000L),
                Clip(uri = "clip-b.mp4", sourceDurationMs = 1000L)
            ),
            transition = Transitions.BLACK,
            transitionMs = 500L
        )
        val color = Transitions.colorArgb(project)
        val outDir = File("build/reports/transition-frames").apply { mkdirs() }

        // clip A is drawn red and clip B blue, so the wash is obvious in the PNGs
        fun frame(timeMs: Long, clipColor: Int, name: String): File {
            val frame = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            Canvas(frame).drawColor(clipColor)
            val alpha = Transitions.alphaAt(project, timeMs)
            val overlay = TransitionBurner.overlayBitmap(color, w, h, alpha)
            Canvas(frame).drawBitmap(overlay, 0f, 0f, null)
            val file = File(outDir, name)
            FileOutputStream(file).use { frame.compress(Bitmap.CompressFormat.PNG, 100, it) }
            println("frame $name t=${timeMs}ms alpha=$alpha -> ${file.absolutePath}")
            return file
        }

        val before = frame(200L, 0xFFFF3B30.toInt(), "1-before-clipA.png")
        val outMid = frame(750L, 0xFFFF3B30.toInt(), "2-clipA-fading-out.png")
        val inMid = frame(1250L, 0xFF0A84FF.toInt(), "3-clipB-fading-in.png")
        val after = frame(1800L, 0xFF0A84FF.toInt(), "4-after-clipB.png")

        assertTrue(before.length() > 0 && outMid.length() > 0 && inMid.length() > 0 && after.length() > 0)
        // the maths, checked as numbers too: clear before, covered at the cut, clear after
        assertTrue(Transitions.alphaAt(project, 200L) == 0f)
        assertTrue(Transitions.alphaAt(project, 750L) > 0.4f)
        assertTrue(Transitions.alphaAt(project, 1250L) > 0.4f)
        assertTrue(Transitions.alphaAt(project, 1800L) == 0f)
    }
}
