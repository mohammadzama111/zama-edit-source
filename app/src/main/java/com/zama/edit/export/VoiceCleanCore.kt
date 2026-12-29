package com.zama.edit.export

/**
 * Voice clean: rumble filter, adaptive noise gate, leveler - on 16-bit PCM.
 *
 * Plain DSP, not an AI model:
 *  - two cascaded high-pass stages at ~120 Hz take out handling rumble and mains hum,
 *  - the gate learns the background noise floor of the recording and pulls everything near that
 *    floor down (so hiss between words drops), while speech sits well above it and passes,
 *  - a slow leveler lifts quiet speech and pulls back loud parts.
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

    private var envelope = 0f
    private var noiseFloor = 0f
    private var gate = 1f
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
        envelope = 0f
        noiseFloor = 0f
        gate = 1f
        level = 1f
    }

    fun process(samples: ShortArray, length: Int = samples.size) {
        val frame = FloatArray(channels)
        var i = 0
        while (i < length) {
            var peak = 0f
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
                val a = if (y2 < 0f) -y2 else y2
                if (a > peak) peak = a
                c++
            }

            envelope = if (peak > envelope) {
                envelope + (peak - envelope) * ATTACK
            } else {
                envelope + (peak - envelope) * RELEASE
            }

            // the floor follows the quiet parts quickly and the loud parts very slowly
            noiseFloor = if (envelope < noiseFloor) {
                envelope
            } else {
                noiseFloor + (envelope - noiseFloor) * FLOOR_RISE
            }

            val openAt = (noiseFloor * 2.5f).coerceAtLeast(0.003f)
            val gateTarget = if (envelope >= openAt) 1f else GATE_CLOSED
            gate += (gateTarget - gate) * GATE_SMOOTH

            val wanted = if (envelope > 0.0005f) (TARGET / envelope).coerceIn(0.7f, 2.0f) else level
            level += (wanted - level) * LEVEL_SMOOTH

            val gain = gate * level
            c = 0
            while (c < channels && i + c < length) {
                samples[i + c] = (frame[c] * gain * 32768f).coerceIn(-32768f, 32767f).toInt().toShort()
                c++
            }
            i += channels
        }
    }

    private companion object {
        const val ATTACK = 0.35f
        const val RELEASE = 0.02f
        const val FLOOR_RISE = 0.00001f
        const val GATE_CLOSED = 0.15f
        const val GATE_SMOOTH = 0.06f
        const val TARGET = 0.18f
        const val LEVEL_SMOOTH = 0.03f
    }
}
