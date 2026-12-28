package com.zama.edit

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.zama.edit.model.Clip
import com.zama.edit.model.Project
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import com.zama.edit.ui.EditorLayout
import com.zama.edit.ui.HomeScreen
import com.zama.edit.ui.SettingsScreen
import com.zama.edit.ui.theme.ZamaTheme
import com.android.resources.Density
import org.junit.Rule
import org.junit.Test

class ScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 2400,
            xdpi = 420,
            ydpi = 420,
            density = Density.XHIGH,
            softButtons = false
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
        showSystemUi = false
    )

    @Test
    fun home_beginner() {
        paparazzi.snapshot(name = "1_home_beginner") {
            ZamaTheme { HomeScreen(beginner = true, onToggleMode = {}, onNewProject = {}, onOpenProject = {}, onSettings = {}) }
        }
    }

    @Test
    fun home_advanced() {
        paparazzi.snapshot(name = "2_home_advanced") {
            ZamaTheme { HomeScreen(beginner = false, onToggleMode = {}, onNewProject = {}, onOpenProject = {}, onSettings = {}) }
        }
    }

    @Test
    fun settings() {
        paparazzi.snapshot(name = "3_settings") {
            ZamaTheme { SettingsScreen(beginner = true, onToggleMode = {}, autosave = true, onToggleAutosave = {}, voiceEnhance = true, onToggleVoiceEnhance = {}, onBack = {}) }
        }
    }

    @Test
    fun dumpFrames() {
        val dir = java.io.File("/tmp/frames")
        dir.mkdirs()
        val layers = listOf(
            com.zama.edit.model.TextLayer(text = "Zama Edit", startMs = 0, endMs = 3000, sizeSp = 44f, x = 0.5f, y = 0.3f, colorArgb = 0xFFFFFFFF.toInt(), font = "sans-serif-medium", animation = "pop"),
            com.zama.edit.model.TextLayer(text = "burned in", startMs = 0, endMs = 3000, sizeSp = 30f, x = 0.5f, y = 0.5f, colorArgb = 0xFFF5A300.toInt(), font = "serif", rotation = -10f, animation = "fade")
        )
        listOf(0L, 100_000L, 200_000L, 400_000L, 1_000_000L, 2_500_000L).forEach { us ->
            val bmp = com.zama.edit.export.TextBurner.overlayBitmap(layers, 720, 1280, us, 0L)
            val f = java.io.File(dir, "f_" + (us / 1000L) + ".png")
            java.io.FileOutputStream(f).use { out -> bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out) }
        }
        println("FRAMES written to " + dir.absolutePath)
    }

    @Test
    fun editor_text_panel() {
        val project = Project(
            name = "Meri video",
            clips = listOf(
                Clip(uri = "file:///a.mp4", sourceDurationMs = 6000, startMs = 0, endMs = 6000),
                Clip(uri = "file:///b.mp4", sourceDurationMs = 4000, startMs = 0, endMs = 4000)
            ),
            texts = listOf(
                com.zama.edit.model.TextLayer(
                    id = "t1",
                    text = "Zama Edit",
                    startMs = 0,
                    endMs = 6000,
                    sizeSp = 44f,
                    x = 0.5f,
                    y = 0.4f,
                    colorArgb = 0xFFFFFFFF.toInt(),
                    font = "serif",
                    rotation = -14f,
                    animation = "pop"
                )
            )
        )
        paparazzi.snapshot(name = "6_editor_text_panel") {
            ZamaTheme {
                EditorLayout(
                    project = project,
                    onChange = {},
                    onBack = {},
                    initialTextPanelOpen = true,
                    initialTextId = "t1",
                    preview = { modifier -> Box(modifier = modifier.background(Color(0xFF1A1A1A))) }
                )
            }
        }
    }

    @Test
    fun text_burnin() {
        // Renders what the exporter actually draws into the video frame, using the same code.
        val layers = listOf(
            com.zama.edit.model.TextLayer(text = "Zama Edit", startMs = 0, endMs = 5000, sizeSp = 44f, x = 0.5f, y = 0.25f, colorArgb = 0xFFFFFFFF.toInt(), font = "sans-serif-medium"),
            com.zama.edit.model.TextLayer(text = "Serif line", startMs = 0, endMs = 5000, sizeSp = 30f, x = 0.5f, y = 0.45f, colorArgb = 0xFFF5A300.toInt(), font = "serif", rotation = -12f),
            com.zama.edit.model.TextLayer(text = "POP", startMs = 0, endMs = 5000, sizeSp = 40f, x = 0.3f, y = 0.7f, colorArgb = 0xFF35D0BA.toInt(), font = "monospace", animation = "pop"),
            com.zama.edit.model.TextLayer(text = "fade", startMs = 0, endMs = 5000, sizeSp = 34f, x = 0.7f, y = 0.85f, colorArgb = 0xFF4C8DFF.toInt(), font = "cursive", animation = "fade")
        )
        val bitmap = com.zama.edit.export.TextBurner.overlayBitmap(layers, 720, 1280, 200_000L, 0L)
        paparazzi.snapshot(name = "5_text_burnin") {
            androidx.compose.foundation.Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.background(Color(0xFF101010))
            )
        }
    }

    @Test
    fun editor() {
        val project = Project(
            name = "Meri video",
            clips = listOf(
                Clip(uri = "file:///a.mp4", sourceDurationMs = 6000, startMs = 0, endMs = 6000),
                Clip(uri = "file:///b.mp4", sourceDurationMs = 4000, startMs = 0, endMs = 4000),
                Clip(uri = "file:///c.mp4", sourceDurationMs = 3000, startMs = 0, endMs = 3000)
            ),
            texts = listOf(
                com.zama.edit.model.TextLayer(text = "Zama Edit", startMs = 500, endMs = 6000, sizeSp = 40f, x = 0.5f, y = 0.25f),
                com.zama.edit.model.TextLayer(text = "Sample text", startMs = 7000, endMs = 11000, sizeSp = 28f, x = 0.5f, y = 0.8f, colorArgb = 0xFFF5A300.toInt(), font = "serif")
            )
        )
        paparazzi.snapshot(name = "4_editor") {
            ZamaTheme {
                EditorLayout(project = project, onChange = {}, onBack = {}, preview = { modifier ->
                    Box(modifier = modifier.background(Color(0xFF0A0A0A)))
                })
            }
        }
    }
}
