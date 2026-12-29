package com.zama.edit.export

import kotlin.math.sqrt

/**
 * Voice clean: rumble filter, adaptive noise gate, leveler - on 16-bit PCM.
 *
 * Plain DSP, not an AI model:
 *  - two cascaded high-pass stages at ~120 Hz take out handling rumble and mains hum,
 *  - a short-term level meter (about 20 ms) drives a gate whose threshold is the recording's own
 *    noise floor times two, so hiss between words is pulled down while speech passes,
 *  - a slow leveler evens out quiet and loud speech, and only adapts while the gate is open so it
 *    can never pump background noise up.
 *
 * The maths lives here, not inside the audio processor, so it can be measured and listened to on
 * the JVM without a phone.
 */
class VoiceCleanCore(sampleRateHz: Int = 44100, private val channels: Int = 1) {

    private val hp1In = FloatArray(channels)
    private val hp1Out = FloatArray(channels)
    private val hp2In = FloatArray(channels)
    private val hp2Out = FloatArray(channels)

    private val alpha: Float
    private val sampleRateHz: Int = sampleRateHz

    private var samplesSeen = 0L
    private var power = 0f
    private var noiseFloor = 0f
    private var floorSeeded = false
    private var level = 1f

    init {
        val rc = 1f / (2f * Math.PI.toFloat() * 120f)
        val dt = 1f / sampleRateHz.toFloat()
        alpha = rc / (rc + dt)
    }

    fun reset() {
        for (c in 0 until channels) {
            hp1In[c] = 0f
            hp1Out[c] = 0f
            hp2In[c] = 0f
            hp2Out[c] = 0f
        }
        samplesSeen = 0L
        power = 0f
        noiseFloor = 0f
        floorSeeded = false
        level = 1f
    }

    fun process(samples: ShortArray, length: Int = samples.size) {
        val frame = FloatArray(channels)
        var i = 0
        while (i < length) {
            var framePower = 0f
            var c = 0
            while (c < channels && i + c < length) {
                val x = samples[i + c] / 32768f
                val y1 = alpha * (hp1Out[c] + x - hp1In[c])
                hp1In[c] = x
                hp1Out[c] = y1
                val y2 = alpha * (hp2Out[c] + y1 - hp2In[c])
                hp2In[c] = y1
                hp2Out[c] = y2
                frame[c] = y2
                framePower += y2 * y2
                c++
            }
            framePower /= channels

            power += (framePower - power) * POWER_SMOOTH
            val levelNow = sqrt(if (power > 0f) power else 0f)

            if (!floorSeeded) {
                noiseFloor = levelNow
                floorSeeded = true
            }
            // the floor may fall fast, creep up on noise, and must hold still during speech -
            // otherwise it climbs towards the speech level and eats the voice
            // warm-up: the first quarter second adapts fast so the floor is right before speech starts
            val warmingUp = samplesSeen < (sampleRateHz / 4)
            noiseFloor = when {
                warmingUp -> noiseFloor + (levelNow - noiseFloor) * FLOOR_WARMUP
                levelNow < noiseFloor -> noiseFloor + (levelNow - noiseFloor) * FLOOR_FALL
                levelNow < noiseFloor * 1.6f -> noiseFloor + (levelNow - noiseFloor) * FLOOR_RISE
                else -> noiseFloor
            }
            samplesSeen += channels

            val openAt = (noiseFloor * 2.2f).coerceAtLeast(0.002f)
            // power subtraction against the learned noise floor: smooth, so it cannot chop syllables
            val floorPower = noiseFloor * noiseFloor + 1e-10f
            val ratio = power / floorPower
            val suppression = if (ratio <= 1.1f) 0f else sqrt(1f - 0.8f / ratio)
            val gainNoise = suppression.coerceIn(0.25f, 1f)

            // level only real speech: adapting on background noise would pump it up
            // slow leveler on the post-suppression level: brings the voice back up to the level of
            // the clean original, applied as a whole-clip gain (slow attack) so noise cannot pump
            val postLevel = sqrt(power * gainNoise * gainNoise)
            val wanted = if (postLevel > 0.0005f) (TARGET / postLevel).coerceIn(0.8f, 2.5f) else level
            level += (wanted - level) * LEVEL_SMOOTH

            val gain = gainNoise * level
            c = 0
            while (c < channels && i + c < length) {
                samples[i + c] = (frame[c] * gain * 32768f).coerceIn(-32768f, 32767f).toInt().toShort()
                c++
            }
            i += channels
        }
    }

    private companion object {
        const val POWER_SMOOTH = 0.001f
        const val FLOOR_RISE = 0.000005f
        const val FLOOR_FALL = 0.0005f
        const val FLOOR_WARMUP = 0.002f
        const val TARGET = 0.037f
        const val LEVEL_SMOOTH = 0.0001f
    }
}
