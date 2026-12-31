package com.zama.edit.export

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The DSP half of DeepFilterNet2: STFT/ISTFT at 48 kHz and the ERB band layout.
 *
 * Everything here is a faithful port of libDF (the official Rust implementation) so the Kotlin
 * side produces the same numbers as the reference binary:
 *  - fft 960, hop 480 (10 ms), periodic sqrt-Hann window `sin(0.5*pi*(i+0.5)/(fft/2))`,
 *    synthesis weight `1 / (window^2 / (2*hop))`,
 *  - ERB band sizes from the same erb2freq/freq2erb mapping, with `min_nb_erb_freqs = 2`.
 *
 * 960 is not a power of two, so the FFT is Bluestein's algorithm (works for any length).
 */
class Dfn2Dsp(
    val sampleRate: Int = 48000,
    val fftSize: Int = 960,
    val hopSize: Int = 480,
    val nbErb: Int = 32,
    val minNbErbFreqs: Int = 2
) {
    val freqSize = fftSize / 2 + 1
    val window = FloatArray(fftSize) { i ->
        sin(0.5 * PI * (i + 0.5) / (fftSize / 2)).toFloat()
    }
    // our IFFT already divides by fftSize, so no extra wnorm (libDF uses an unnormalised one)
    private val wnorm = 1.0
    private val erbSizes: IntArray = erbFb(sampleRate, fftSize, nbErb, minNbErbFreqs)
    private val fft = BluesteinFft(fftSize)

    private val analysisMem = FloatArray(fftSize - hopSize)
    private val synthesisMem = FloatArray(fftSize - hopSize)

    fun erbBandSizes(): IntArray = erbSizes.copyOf()

    /** One frame of [hopSize] samples in, one complex spectrum out (interleaved re/im). */
    fun analysis(frame: FloatArray, spec: FloatArray) {
        val buf = FloatArray(fftSize)
        System.arraycopy(analysisMem, 0, buf, 0, analysisMem.size)
        System.arraycopy(frame, 0, buf, analysisMem.size, hopSize)
        System.arraycopy(buf, hopSize, analysisMem, 0, analysisMem.size)
        val re = DoubleArray(fftSize)
        val im = DoubleArray(fftSize)
        for (i in 0 until fftSize) re[i] = (buf[i] * window[i]).toDouble()
        fft.transform(re, im, false)
        for (k in 0 until freqSize) {
            spec[2 * k] = re[k].toFloat()
            spec[2 * k + 1] = im[k].toFloat()
        }
    }

    /**
     * One complex spectrum in, one frame of [hopSize] samples out.
     *
     * The returned frame is one hop behind the spectrum that was just passed in: it is the
     * previous frame's second half plus this frame's first half, which is how the 50 % overlap
     * adds up to a flat reconstruction.
     */
    fun synthesis(spec: FloatArray, out: FloatArray) {
        val re = DoubleArray(fftSize)
        val im = DoubleArray(fftSize)
        for (k in 0 until freqSize) {
            re[k] = spec[2 * k].toDouble()
            im[k] = spec[2 * k + 1].toDouble()
        }
        for (k in freqSize until fftSize) {
            re[k] = re[fftSize - k]
            im[k] = -im[fftSize - k]
        }
        fft.transform(re, im, true)
        val buf = FloatArray(fftSize)
        for (i in 0 until fftSize) buf[i] = (re[i] * window[i] * wnorm).toFloat()
        for (i in 0 until hopSize) {
            out[i] = buf[i] + synthesisMem[i]
        }
        System.arraycopy(buf, hopSize, synthesisMem, 0, synthesisMem.size)
    }

    fun reset() {
        java.util.Arrays.fill(analysisMem, 0f)
        java.util.Arrays.fill(synthesisMem, 0f)
    }

    companion object {
        fun freq2erb(f: Double): Double = 21.4 * Math.log10(1.0 + f / 229.0)
        fun erb2freq(e: Double): Double = (Math.pow(10.0, e / 21.4) - 1.0) * 229.0

        /** libDF's erb_fb: how many FFT bins each ERB band holds. Sums to fft/2+1. */
        fun erbFb(sr: Int, fftSize: Int, nbBands: Int, minNbFreqs: Int): IntArray {
            val nyq = sr / 2
            val freqWidth = sr.toDouble() / fftSize
            val erbLow = freq2erb(0.0)
            val erbHigh = freq2erb(nyq.toDouble())
            val step = (erbHigh - erbLow) / nbBands
            val erb = IntArray(nbBands)
            var prevFreq = 0
            var freqOver = 0
            for (i in 1..nbBands) {
                val f = erb2freq(erbLow + i * step)
                val fb = (f / freqWidth).roundToInt()
                var nb = fb - prevFreq - freqOver
                if (nb < minNbFreqs) {
                    freqOver = minNbFreqs - nb
                    nb = minNbFreqs
                } else {
                    freqOver = 0
                }
                erb[i - 1] = nb
                prevFreq = fb
            }
            erb[nbBands - 1] += 1
            val tooLarge = erb.sum() - (fftSize / 2 + 1)
            if (tooLarge > 0) erb[nbBands - 1] -= tooLarge
            return erb
        }
    }
}

/** Bluestein's chirp-z FFT: exact DFT for any length (960 = 2^6 * 3 * 5 here). */
class BluesteinFft(private val n: Int) {
    private val m: Int
    private val chirpRe: DoubleArray
    private val chirpIm: DoubleArray
    private val kernelRe: DoubleArray
    private val kernelIm: DoubleArray
    private val radix: Radix2

    init {
        var size = 1
        while (size < 2 * n - 1) size = size shl 1
        m = size
        radix = Radix2(m)
        chirpRe = DoubleArray(n)
        chirpIm = DoubleArray(n)
        for (k in 0 until n) {
            val angle = PI * ((k.toLong() * k) % (2L * n)) / n
            chirpRe[k] = cos(angle)
            chirpIm[k] = -sin(angle)
        }
        kernelRe = DoubleArray(m)
        kernelIm = DoubleArray(m)
        for (k in 0 until n) {
            kernelRe[k] = chirpRe[k]
            kernelIm[k] = -chirpIm[k]
            if (k > 0) {
                kernelRe[m - k] = chirpRe[k]
                kernelIm[m - k] = -chirpIm[k]
            }
        }
        radix.transform(kernelRe, kernelIm, false)
    }

    fun transform(re: DoubleArray, im: DoubleArray, inverse: Boolean) {
        require(re.size == n)
        if (inverse) for (k in 0 until n) im[k] = -im[k]     // IDFT(x) = conj(DFT(conj(x)))/n
        forward(re, im)
        if (inverse) {
            for (k in 0 until n) {
                im[k] = -im[k]
                re[k] /= n
                im[k] /= n
            }
        }
    }

    private fun forward(re: DoubleArray, im: DoubleArray) {
        val ar = DoubleArray(m)
        val ai = DoubleArray(m)
        for (k in 0 until n) {
            val cr = chirpRe[k]
            val ci = chirpIm[k]
            val xr = re[k]
            val xi = im[k]
            ar[k] = xr * cr - xi * ci
            ai[k] = xr * ci + xi * cr
        }
        radix.transform(ar, ai, false)
        for (k in 0 until m) {
            val kr = kernelRe[k]
            val ki = kernelIm[k]
            val r = ar[k] * kr - ai[k] * ki
            val i = ar[k] * ki + ai[k] * kr
            ar[k] = r
            ai[k] = i
        }
        radix.transform(ar, ai, true)
        for (k in 0 until n) {
            val cr = chirpRe[k]
            val ci = chirpIm[k]
            val yr = ar[k]        // the radix-2 inverse already normalises by m
            val yi = ai[k]
            re[k] = yr * cr - yi * ci
            im[k] = yr * ci + yi * cr
        }
    }

    /** Plain radix-2 FFT used internally by Bluestein. */
    class Radix2(private val n: Int) {
        private val cosTable = DoubleArray(n / 2) { cos(2.0 * PI * it / n) }
        private val sinTable = DoubleArray(n / 2) { sin(2.0 * PI * it / n) }

        fun transform(re: DoubleArray, im: DoubleArray, inverse: Boolean) {
            var j = 0
            for (i in 1 until n) {
                var bit = n shr 1
                while (j and bit != 0) {
                    j = j xor bit
                    bit = bit shr 1
                }
                j = j or bit
                if (i < j) {
                    var t = re[i]; re[i] = re[j]; re[j] = t
                    t = im[i]; im[i] = im[j]; im[j] = t
                }
            }
            var len = 2
            while (len <= n) {
                val half = len / 2
                val stepIdx = n / len
                var i = 0
                while (i < n) {
                    for (k in 0 until half) {
                        val wr = cosTable[k * stepIdx]
                        val wi = if (inverse) sinTable[k * stepIdx] else -sinTable[k * stepIdx]
                        val a = i + k
                        val b = a + half
                        val tr = re[b] * wr - im[b] * wi
                        val ti = re[b] * wi + im[b] * wr
                        re[b] = re[a] - tr
                        im[b] = im[a] - ti
                        re[a] += tr
                        im[a] += ti
                    }
                    i += len
                }
                len = len shl 1
            }
            if (inverse) {
                for (i in 0 until n) {
                    re[i] /= n
                    im[i] /= n
                }
            }
        }
    }
}
