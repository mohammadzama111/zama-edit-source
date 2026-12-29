package com.zama.edit

import com.zama.edit.export.VoiceCleanCore
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Measures what Voice clean does to a signal that behaves like a noisy voice recording:
 * harmonic bursts (speech) with 0.8 s gaps, steady hiss, and 50 Hz rumble.
 * Also writes before/after WAVs so the change can be heard, not just measured.
 */
class VoiceCleanTest {

    private val rate = 44100
    private val seconds = 6.0

    private fun buildNoisyVoice(): ShortArray {
        val n = (rate * seconds).toInt()
        val out = ShortArray(n)
        var seed = 12345L
        for (i in 0 until n) {
            val t = i.toDouble() / rate
            val cycle = t % 1.5
            val speaking = cycle < 0.7
            val speech = if (speaking) {
                val am = sin(2 * PI * 3.0 * t)
                0.45 * (0.55 * sin(2 * PI * 180.0 * t) + 0.30 * sin(2 * PI * 360.0 * t) + 0.15 * sin(2 * PI * 720.0 * t)) * am
            } else 0.0
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val hiss = ((seed ushr 33) / 2147483648.0 - 0.5) * 0.04
            val rumble = 0.15 * sin(2 * PI * 50.0 * t)
            out[i] = ((speech + hiss + rumble) * 32767.0).coerceIn(-32768.0, 32767.0).toInt().toShort()
        }
        return out
    }

    private fun rms(samples: ShortArray, from: Int, to: Int): Double {
        var sum = 0.0
        for (i in from until to) sum += samples[i].toDouble() * samples[i]
        return kotlin.math.sqrt(sum / (to - from).coerceAtLeast(1))
    }

    private fun writeWav(file: File, samples: ShortArray) {
        file.parentFile?.mkdirs()
        val dataLen = samples.size * 2
        val header = ByteArray(44)
        fun putAscii(offset: Int, s: String) = s.forEachIndexed { i, ch -> header[offset + i] = ch.code.toByte() }
        fun putInt(offset: Int, v: Int) {
            header[offset] = (v and 0xFF).toByte()
            header[offset + 1] = ((v shr 8) and 0xFF).toByte()
            header[offset + 2] = ((v shr 16) and 0xFF).toByte()
            header[offset + 3] = ((v shr 24) and 0xFF).toByte()
        }
        fun putShort(offset: Int, v: Int) {
            header[offset] = (v and 0xFF).toByte()
            header[offset + 1] = ((v shr 8) and 0xFF).toByte()
        }
        putAscii(0, "RIFF"); putInt(4, 36 + dataLen); putAscii(8, "WAVE")
        putAscii(12, "fmt "); putInt(16, 16); putShort(20, 1); putShort(22, 1)
        putInt(24, rate); putInt(28, rate * 2); putShort(32, 2); putShort(34, 16)
        putAscii(36, "data"); putInt(40, dataLen)
        FileOutputStream(file).use { fos ->
            fos.write(header)
            val body = ByteArray(dataLen)
            for (i in samples.indices) {
                body[i * 2] = (samples[i].toInt() and 0xFF).toByte()
                body[i * 2 + 1] = ((samples[i].toInt() shr 8) and 0xFF).toByte()
            }
            fos.write(body)
        }
    }

    @Test
    fun hissDropsInGapsAndSpeechSurvives() {
        val before = buildNoisyVoice()
        val after = before.copyOf()
        VoiceCleanCore(rate, 1).process(after, after.size)

        val gapStart = (rate * 1.0).toInt()
        val gapEnd = (rate * 1.45).toInt()
        val speechStart = (rate * 1.6).toInt()
        val speechEnd = (rate * 2.1).toInt()

        val gapBefore = rms(before, gapStart, gapEnd)
        val gapAfter = rms(after, gapStart, gapEnd)
        val speechBefore = rms(before, speechStart, speechEnd)
        val speechAfter = rms(after, speechStart, speechEnd)

        println("gap RMS  before=" + gapBefore.toInt() + " after=" + gapAfter.toInt())
        println("speech RMS before=" + speechBefore.toInt() + " after=" + speechAfter.toInt())

        assertTrue("hiss in the gap must drop clearly (was " + gapBefore + ", now " + gapAfter + ")",
            gapAfter < gapBefore * 0.5)
        assertTrue("speech must stay audible (was " + speechBefore + ", now " + speechAfter + ")",
            speechAfter > speechBefore * 0.6)
        assertTrue("output must not clip", after.all { abs(it.toInt()) < 32767 })

        val outDir = File("build/reports/voice-clean")
        writeWav(File(outDir, "1-noisy-before.wav"), before)
        writeWav(File(outDir, "2-voice-clean-after.wav"), after)
    }
}
