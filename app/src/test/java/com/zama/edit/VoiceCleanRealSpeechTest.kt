package com.zama.edit

import com.zama.edit.export.VoiceCleanCore
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Runs Voice clean on a real recording (public-domain LibriVox speech), not a synthetic tone:
 * /tmp/voice-real/dirty.wav = speech + hiss + 50 Hz hum + room echo, with 0.8 s of noise before it.
 * Writes /tmp/voice-real/processed.wav so the result can be listened to.
 */
class VoiceCleanRealSpeechTest {

    private val dir = File("/tmp/voice-real")

    private fun readWav(file: File): Pair<Int, ShortArray> {
        val bytes = file.readBytes()
        require(bytes.size > 44)
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val rate = bb.getInt(24)
        var pos = 12
        var dataStart = -1
        var dataLen = 0
        while (pos + 8 <= bytes.size) {
            val id = String(bytes, pos, 4, Charsets.US_ASCII)
            val size = bb.getInt(pos + 4)
            if (id == "data") {
                dataStart = pos + 8
                dataLen = minOf(size, bytes.size - dataStart)
                break
            }
            pos += 8 + size + (size % 2)
        }
        require(dataStart > 0) { "no data chunk" }
        val shorts = ShortArray(dataLen / 2)
        ByteBuffer.wrap(bytes, dataStart, dataLen).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
        return rate to shorts
    }

    private fun writeWav(file: File, rate: Int, samples: ShortArray) {
        val dataLen = samples.size * 2
        val header = ByteArray(44)
        fun ascii(off: Int, s: String) = s.forEachIndexed { i, c -> header[off + i] = c.code.toByte() }
        fun i32(off: Int, v: Int) {
            header[off] = (v and 0xFF).toByte(); header[off + 1] = ((v shr 8) and 0xFF).toByte()
            header[off + 2] = ((v shr 16) and 0xFF).toByte(); header[off + 3] = ((v shr 24) and 0xFF).toByte()
        }
        fun i16(off: Int, v: Int) {
            header[off] = (v and 0xFF).toByte(); header[off + 1] = ((v shr 8) and 0xFF).toByte()
        }
        ascii(0, "RIFF"); i32(4, 36 + dataLen); ascii(8, "WAVE"); ascii(12, "fmt ")
        i32(16, 16); i16(20, 1); i16(22, 1); i32(24, rate); i32(28, rate * 2); i16(32, 2); i16(34, 16)
        ascii(36, "data"); i32(40, dataLen)
        FileOutputStream(file).use { out ->
            out.write(header)
            val body = ByteArray(dataLen)
            for (i in samples.indices) {
                body[i * 2] = (samples[i].toInt() and 0xFF).toByte()
                body[i * 2 + 1] = ((samples[i].toInt() shr 8) and 0xFF).toByte()
            }
            out.write(body)
        }
    }

    private fun rms(s: ShortArray, from: Int, to: Int): Double {
        var sum = 0.0
        for (i in from until minOf(to, s.size)) sum += s[i].toDouble() * s[i]
        return sqrt(sum / (to - from).coerceAtLeast(1))
    }

    @Test
    fun realSpeechNoiseDropsAndWordsSurvive() {
        val dirtyFile = File(dir, "dirty.wav")
        assumeTrue("no real-speech fixture at " + dirtyFile, dirtyFile.exists())

        val (rate, dirty) = readWav(dirtyFile)
        val processed = dirty.copyOf()
        VoiceCleanCore(rate, 1).process(processed, processed.size)
        writeWav(File(dir, "processed.wav"), rate, processed)

        val leadFrom = (rate * 0.05).toInt()
        val leadTo = (rate * 0.6).toInt()
        val speechFrom = (rate * 1.0).toInt()
        val speechTo = minOf(processed.size, (rate * 12.0).toInt())

        val leadBefore = rms(dirty, leadFrom, leadTo)
        val leadAfter = rms(processed, leadFrom, leadTo)
        val speechBefore = rms(dirty, speechFrom, speechTo)
        val speechAfter = rms(processed, speechFrom, speechTo)
        println("real speech: lead-in RMS " + leadBefore.toInt() + " -> " + leadAfter.toInt())
        println("real speech: speech RMS " + speechBefore.toInt() + " -> " + speechAfter.toInt())

        assertTrue("background noise in the lead-in must at least halve (was $leadBefore, now $leadAfter)",
            leadAfter < leadBefore * 0.5)
        assertTrue("the voice must come back up to its original level (was $speechBefore, now $speechAfter)",
            speechAfter > speechBefore * 0.9)
        val snrBefore = speechBefore / leadBefore
        val snrAfter = speechAfter / leadAfter
        println("real speech: SNR " + snrBefore + " -> " + snrAfter)
        assertTrue("signal-to-noise must improve by at least 2x (was $snrBefore, now $snrAfter)",
            snrAfter > snrBefore * 2)
        assertTrue("no clipping", processed.all { abs(it.toInt()) < 32767 })

        // "words not cut": look at the loud windows (clear speech, not pauses between words)
        val win = (rate * 0.1).toInt()
        var loudWindows = 0
        var loudCollapsed = 0
        var allWindows = 0
        var allCollapsed = 0
        var i = speechFrom
        while (i + win < speechTo) {
            val b = rms(dirty, i, i + win)
            val a = rms(processed, i, i + win)
            if (b > 400.0) {
                allWindows++
                if (a < b * 0.25) allCollapsed++
            }
            if (b > 1500.0) {
                loudWindows++
                if (a < b * 0.35) loudCollapsed++
            }
            i += win
        }
        println("real speech: loud windows kept " + (loudWindows - loudCollapsed) + "/" + loudWindows +
            ", all speech windows kept " + (allWindows - allCollapsed) + "/" + allWindows)
        assertTrue("clear speech must not be cut away ($loudCollapsed/$loudWindows loud windows collapsed)",
            loudCollapsed <= loudWindows / 20)
    }
}
