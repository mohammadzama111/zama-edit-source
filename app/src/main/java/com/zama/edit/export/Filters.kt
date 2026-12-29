package com.zama.edit.export

import androidx.media3.common.Effect
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbAdjustment

/**
 * Colour presets. The same list feeds the preview (ExoPlayer.setVideoEffects) and the export
 * (Transformer effects), so the exported file looks like what he saw while editing.
 */
object Filters {

    const val NONE = "none"

    val OPTIONS: List<Pair<String, String>> = listOf(
        NONE to "None",
        "warm" to "Warm",
        "cool" to "Cool",
        "vivid" to "Vivid",
        "mono" to "Mono",
        "bright" to "Bright",
        "soft" to "Soft"
    )

    fun effects(name: String): List<Effect> = when (name) {
        "warm" -> listOf(RgbAdjustment.Builder().setRedScale(1.15f).setBlueScale(0.85f).build())
        "cool" -> listOf(RgbAdjustment.Builder().setRedScale(0.88f).setBlueScale(1.18f).build())
        "vivid" -> listOf(Contrast(1.25f), HslAdjustment.Builder().adjustSaturation(15f).build())
        "mono" -> listOf(HslAdjustment.Builder().adjustSaturation(-100f).build())
        "bright" -> listOf(Brightness(0.12f))
        "soft" -> listOf(Contrast(0.85f), Brightness(0.05f))
        else -> emptyList()
    }
}
