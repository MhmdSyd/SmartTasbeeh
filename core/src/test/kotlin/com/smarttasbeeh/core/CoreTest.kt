package com.smarttasbeeh.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.*
import kotlin.random.Random

/** صوت اصطناعي (مقاطع ذات رنين مختلف). يختبر آلية العدّ فقط، وليس دقة الكلام العربي الحقيقي. */
object Synth {
    private val vowels = arrayOf(
        floatArrayOf(730f, 1090f), floatArrayOf(270f, 2290f), floatArrayOf(300f, 870f),
        floatArrayOf(530f, 1840f), floatArrayOf(570f, 840f), floatArrayOf(440f, 1020f),
        floatArrayOf(1500f, 3500f), floatArrayOf(2500f, 5000f))
    val phrases = mapOf("a" to intArrayOf(6, 0, 2, 3), "b" to intArrayOf(1, 4, 7, 5), "c" to intArrayOf(0, 3, 4, 1, 6),
        "unknown" to intArrayOf(5, 7, 1, 0),
        "a_long" to intArrayOf(6, 0, 2, 3, 4, 7, 1))

    fun say(id: String, speed: Float = 1f, pitch: Float = 130f): FloatArray {
        val seq = phrases.getValue(id)
        val len = (2400 / speed).toInt()  // 150ms للمقطع
        val out = FloatArray(len * seq.size)
        var phase = 0.0
        for (s in seq.indices) for (i in 0 until len) {
            val x = i.toFloat() / len
            val next = vowels[seq[min(s + 1, seq.size - 1)]]
            val mix = max(0f, (x - 0.7f) / 0.3f)
            val f1 = vowels[seq[s]][0] * (1 - mix) + next[0] * mix
            val f2 = vowels[seq[s]][1] * (1 - mix) + next[1] * mix
            phase += 2 * PI * pitch / 16000
            var v = 0.0
            for (h in 1..45) {
                val f = h * pitch
                val g = exp(-((f - f1) / 120.0).pow(2)) + 0.7 * exp(-((f - f2) / 180.0).pow(2)) + 0.01
                v += g * sin(h * phase)
            }
            out[s * len + i] = (v * 0.12).toFloat()
        }
        return out
    }
    fun silence(ms: Int) = FloatArray(ms * 16)
    fun join(parts: List<FloatArray>): FloatArray {
        val out = FloatArray(parts.sumOf { it.size }); var p = 0
        for (a in parts) { a.copyInto(out, p); p += a.size }
        return out
    }
    fun noise(a: FloatArray, amp: Float, seed: Int = 1): FloatArray {
        val r = Random(seed); return FloatArray(a.size) { a[it] + (r.nextFloat() - 0.5f) * 2 * amp }
    }
}

class CoreTest {
    private fun templates(vararg ids: String) = ids.map {
        VoiceTemplate.fromAudio(it, Synth.join(listOf(Synth.silence(200), Synth.say(it), Synth.silence(200))))!!
    }

    private fun run(audio: FloatArray, vararg ids: String, chunk: Int = 1600): Map<String, Int> {
        val det = TemplateRepetitionDetector(templates(*ids))
        val counter = DhikrCounterEngine()
        val ex = FeatureExtractor()
        var i = 0
        while (i < audio.size) {
            val part = audio.copyOfRange(i, min(i + chunk, audio.size))
            ex.accept(part) { f -> det.accept(f).forEach { counter.submit(it) } }
            i += chunk
        }
        det.flush().forEach { counter.submit(it) }
        return counter.snapshot
    }
    private fun reps(id: String, n: Int, speed: Float = 1f, pitch: Float = 130f) = List(n) { Synth.say(id, speed, pitch) }
    private fun audio(parts: List<FloatArray>) = Synth.join(listOf(Synth.silence(300)) + parts + Synth.silence(600))

    @Test fun tenContinuous() = assertEquals(mapOf("a" to 10), run(audio(reps("a", 10)), "a", "b", "c"))
    @Test fun thirtyContinuous() = assertEquals(mapOf("a" to 30), run(audio(reps("a", 30)), "a", "b", "c"))
    @Test fun fiftyFast() = assertEquals(mapOf("a" to 50), run(audio(reps("a", 50, 1.5f)), "a", "b", "c"))
    @Test fun slow() = assertEquals(mapOf("b" to 10), run(audio(reps("b", 10, 0.7f)), "a", "b", "c"))
    @Test fun alternating() = assertEquals(mapOf("a" to 8, "b" to 8),
        run(audio(List(8) { listOf(Synth.say("a"), Synth.say("b")) }.flatten()), "a", "b", "c"))
    @Test fun mixedExample() = assertEquals(mapOf("a" to 3, "b" to 2, "c" to 4),
        run(audio(reps("a", 3) + reps("b", 2) + reps("c", 4)), "a", "b", "c"))
    @Test fun noiseAndPitch() = assertEquals(mapOf("a" to 10),
        run(Synth.noise(audio(reps("a", 10, 1.2f, 145f)), 0.004f), "a", "b", "c"))
    @Test fun longPhraseNotCountedAsShort() = assertEquals(mapOf("a_long" to 6),
        run(audio(reps("a_long", 6)), "a", "a_long", "b"))
    @Test fun shortStillCountedWhenLongEnabled() = assertEquals(mapOf("a" to 6),
        run(audio(reps("a", 6)), "a", "a_long", "b"))
    @Test fun unknownPhraseIgnored() = assertEquals(emptyMap<String, Int>(), run(audio(reps("unknown", 5)), "a", "b", "c"))
    @Test fun silenceAndNoiseIgnored() = assertEquals(emptyMap<String, Int>(),
        run(Synth.noise(Synth.silence(5000), 0.05f), "a", "b", "c"))
    @Test fun halfPhraseNotCounted() = assertEquals(emptyMap<String, Int>(),
        run(audio(listOf(Synth.say("a").copyOfRange(0, 4800))), "a", "b"))
    @Test fun chunkSizeDoesNotMatter() {
        val x = audio(reps("a", 7))
        assertEquals(run(x, "a", "b", chunk = 137), run(x, "a", "b", chunk = 16000))
    }

    @Test fun overlappingEventIsDuplicateButBackToBackIsNot() {
        val c = DhikrCounterEngine()
        assertTrue(c.submit(DhikrEvent("a", 0, 600, 0.9f)) is CountResult.Counted)
        assertEquals(CountResult.Ignored, c.submit(DhikrEvent("a", 100, 650, 0.9f)))
        assertTrue(c.submit(DhikrEvent("a", 600, 1100, 0.9f)) is CountResult.Counted)
        assertTrue(c.submit(DhikrEvent("a", 1100, 1600, 0.45f)) is CountResult.NeedsReview)
        assertEquals(CountResult.Ignored, c.submit(DhikrEvent("a", 1600, 2100, 0.1f)))
        assertEquals(2, c.total)
    }
    @Test fun calibrationStaysInBounds() {
        val one = templates("a")
        assertEquals(TemplateRepetitionDetector.DEFAULT_THRESHOLD, ThresholdCalibrator.calibrate(one), 1e-6f)
        val two = one + VoiceTemplate.fromAudio("a", Synth.say("a", 1.2f, 150f))!!
        assertTrue(ThresholdCalibrator.calibrate(two) in ThresholdCalibrator.MIN..ThresholdCalibrator.MAX)
    }
    @Test fun fullPipelineFromPcm() {
        val x = audio(reps("a", 12))
        val pcm = ShortArray(x.size) { (x[it] * 32767).toInt().coerceIn(-32768, 32767).toShort() }
        val t = listOf("a", "b").map { id ->
            val raw = Synth.join(listOf(Synth.silence(200), Synth.say(id), Synth.silence(200)))
            // العينات تمر بنفس المرشح المستخدم أثناء الاستماع
            val s = ShortArray(raw.size) { (raw[it] * 32767).toInt().coerceIn(-32768, 32767).toShort() }
            VoiceTemplate.fromAudio(id, AudioProcessor().process(s, s.size))!!
        }
        var counted = 0
        var segments = 0
        val p = RecognitionPipeline(TemplateRepetitionDetector(t), onResult = { if (it is CountResult.Counted) counted++ },
            onSegment = { segments++ })
        var i = 0
        while (i < pcm.size) {
            val n = min(1600, pcm.size - i)
            p.accept(pcm.copyOfRange(i, i + n), n); i += n
        }
        p.finish()
        assertEquals(12, counted)
        assertTrue(segments >= 1)
    }
    @Test fun templateRoundTrip() {
        val t = templates("a")[0]
        val back = TemplateCodec.decode("a", TemplateCodec.encode(t))
        assertEquals(t.frames.size, back.frames.size)
        assertEquals(0f, ThresholdCalibrator.distance(t, back), 1e-4f)
    }
    @Test fun normalization() {
        assertEquals("استغفر الله", ArabicTextNormalizer.normalize("أَسْتَغْفِرُ اللهَ،"))
        assertEquals(10, DefaultDhikr.list.map { ArabicTextNormalizer.normalize(it.phrase) }.toSet().size)
    }
    @Test fun textMatcherExample() {
        val ids = DhikrTextMatcher(DefaultDhikr.list).match(
            "سبحان الله، سبحان الله، سبحان الله، الحمد لله، الحمد لله، الله أكبر، الله أكبر، الله أكبر، أستغفر الله")
        assertEquals(mapOf("subhan_allah" to 3, "alhamdulillah" to 2, "allahu_akbar" to 3, "astaghfirullah" to 1),
            ids.groupingBy { it }.eachCount())
    }
    @Test fun textMatcherLongestFirst() = assertEquals(listOf("subhan_allah_alazim", "astaghfirullah_alazim"),
        DhikrTextMatcher(DefaultDhikr.list).match("سبحان الله العظيم أستغفر الله العظيم"))
}
