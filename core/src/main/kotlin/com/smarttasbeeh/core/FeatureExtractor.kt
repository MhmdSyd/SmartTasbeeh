package com.smarttasbeeh.core

import kotlin.math.*

/** إطار صوتي: MFCC (c1..c12) بطول وحدة، أو صامت. */
class Frame(val values: FloatArray, val silent: Boolean, val rms: Float)

/** MFCC متدفق: 16kHz، نافذة 25ms، خطوة 10ms. */
class FeatureExtractor(private val silenceRms: Float = 0.008f) {
    companion object {
        const val SAMPLE_RATE = 16000
        const val WINDOW = 400
        const val HOP = 160
        const val HOP_MS = 10L
        private const val FFT = 512
        private const val MELS = 26
        private const val COEFFS = 12
    }

    private val hann = FloatArray(WINDOW) { (0.5 - 0.5 * cos(2 * PI * it / (WINDOW - 1))).toFloat() }
    private val filters: Array<FloatArray> = melFilters()
    private val dct = Array(COEFFS) { k -> FloatArray(MELS) { m -> cos(PI * (k + 1) * (m + 0.5) / MELS).toFloat() } }
    private val buffer = FloatArray(WINDOW)
    private var filled = 0

    fun reset() { filled = 0 }

    fun accept(samples: FloatArray, count: Int = samples.size, onFrame: (Frame) -> Unit) {
        var i = 0
        while (i < count) {
            val n = min(WINDOW - filled, count - i)
            System.arraycopy(samples, i, buffer, filled, n)
            filled += n
            i += n
            if (filled == WINDOW) {
                onFrame(compute())
                System.arraycopy(buffer, HOP, buffer, 0, WINDOW - HOP)
                filled = WINDOW - HOP
            }
        }
    }

    private fun compute(): Frame {
        var mean = 0f
        for (v in buffer) mean += v
        mean /= WINDOW
        var energy = 0f
        for (v in buffer) energy += (v - mean) * (v - mean)
        val rms = sqrt(energy / WINDOW)

        val re = FloatArray(FFT)
        val im = FloatArray(FFT)
        var prev = buffer[0] - mean
        for (i in 0 until WINDOW) {
            val x = buffer[i] - mean
            re[i] = (x - 0.97f * prev) * hann[i] // pre-emphasis
            prev = x
        }
        fft(re, im)
        val logMel = FloatArray(MELS) { m ->
            var s = 0f
            val f = filters[m]
            for (k in f.indices) if (f[k] != 0f) s += f[k] * (re[k] * re[k] + im[k] * im[k])
            ln(s + 1e-6f)
        }
        // أرضية نسبية: النطاقات الأضعف بكثير من الذروة لا تحمل معلومة وتتأثر بالضجيج
        val floor = logMel.maxOf { it } - 6f
        for (m in logMel.indices) if (logMel[m] < floor) logMel[m] = floor
        val c = FloatArray(COEFFS) { k -> var s = 0f; for (m in 0 until MELS) s += dct[k][m] * logMel[m]; s }
        var norm = 0f
        for (v in c) norm += v * v
        norm = sqrt(norm) + 1e-9f
        for (k in c.indices) c[k] /= norm
        return Frame(c, rms < silenceRms, rms)
    }

    private fun melFilters(): Array<FloatArray> {
        fun mel(f: Double) = 2595 * log10(1 + f / 700)
        fun hz(m: Double) = 700 * (10.0.pow(m / 2595) - 1)
        val lo = mel(80.0)
        val hi = mel(7600.0)
        val pts = DoubleArray(MELS + 2) { hz(lo + (hi - lo) * it / (MELS + 1)) * FFT / SAMPLE_RATE }
        return Array(MELS) { m ->
            FloatArray(FFT / 2 + 1) { k ->
                val up = (k - pts[m]) / (pts[m + 1] - pts[m])
                val down = (pts[m + 2] - k) / (pts[m + 2] - pts[m + 1])
                max(0.0, min(up, down)).toFloat()
            }
        }
    }

    private fun fft(re: FloatArray, im: FloatArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j or bit
            if (i < j) { re[i] = re[j].also { re[j] = re[i] }; im[i] = im[j].also { im[j] = im[i] } }
        }
        var len = 2
        while (len <= n) {
            val ang = -2 * PI / len
            val wr = cos(ang).toFloat()
            val wi = sin(ang).toFloat()
            for (i in 0 until n step len) {
                var cr = 1f
                var ci = 0f
                for (k in 0 until len / 2) {
                    val a = i + k
                    val b = a + len / 2
                    val tr = re[b] * cr - im[b] * ci
                    val ti = re[b] * ci + im[b] * cr
                    re[b] = re[a] - tr; im[b] = im[a] - ti
                    re[a] += tr; im[a] += ti
                    val next = cr * wr - ci * wi
                    ci = cr * wi + ci * wr
                    cr = next
                }
            }
            len = len shl 1
        }
    }
}
