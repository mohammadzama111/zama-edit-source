package com.zama.edit

import com.zama.edit.export.Dfn2Dsp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

/** Port checks for the DeepFilterNet2 DSP: band layout, FFT exactness, STFT/ISTFT round-trip. */
class Dfn2DspTest {

    @Test
    fun erbBandsMatchTheReferenceLayout() {
        val dsp = Dfn2Dsp()
        val bands = dsp.erbBandSizes()
        assertEquals("32 ERB bands", 32, bands.size)
        assertEquals("bands must cover every FFT bin", dsp.freqSize, bands.sum())
        assertTrue("every band has at least 2 bins", bands.all { it >= 2 })
    }

    @Test
    fun fftIsExactFor960Points() {
        val n = 960
        val rnd = Random(3)
        val re = DoubleArray(n) { rnd.nextDouble() - 0.5 }
        val im = DoubleArray(n)
        val orig = re.copyOf()
        val fft = com.zama.edit.export.BluesteinFft(n)
        fft.transform(re, im, false)
        fft.transform(re, im, true)
        var maxErr = 0.0
        for (i in 0 until n) maxErr = maxOf(maxErr, abs(re[i] - orig[i]))
        println("Dfn2DspTest: bluestein round-trip max error %.2e".format(maxErr))
        assertTrue("Bluestein FFT must invert exactly, error %.2e".format(maxErr), maxErr < 1e-9)
    }

    @Test
    fun stftIstftRebuildsTheSignal() {
        val dsp = Dfn2Dsp()
        val n = 48000
        val rnd = Random(7)
        val x = FloatArray(n) { (rnd.nextDouble() * 2 - 1).toFloat() * 0.3f }
        val out = FloatArray(n)
        val spec = FloatArray(2 * dsp.freqSize)
        val frame = FloatArray(dsp.hopSize)
        var pos = 0
        var hopIndex = 0
        while (pos + dsp.hopSize <= n) {
            System.arraycopy(x, pos, frame, 0, dsp.hopSize)
            dsp.analysis(frame, spec)
            dsp.synthesis(spec, frame)          // this frame belongs one hop back
            if (hopIndex > 0) {
                System.arraycopy(frame, 0, out, pos - dsp.hopSize, dsp.hopSize)
            }
            hopIndex++
            pos += dsp.hopSize
        }
        // compare away from the very start (state warm-up) and the end
        var num = 0.0; var da = 0.0; var db = 0.0
        for (i in dsp.fftSize until n - dsp.fftSize) {
            num += x[i] * out[i]; da += x[i].toDouble() * x[i]; db += out[i].toDouble() * out[i]
        }
        val corr = num / kotlin.math.sqrt(da * db)
        println("Dfn2DspTest: stft/istft correlation %.5f".format(corr))
        assertTrue("STFT/ISTFT must rebuild the signal, got %.5f".format(corr), corr > 0.999)
    }
}
