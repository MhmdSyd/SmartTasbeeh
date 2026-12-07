package com.smarttasbeeh.core

/**
 * مطابقة متدفقة بـ Subsequence DTW. كل تكرار يبدأ مساراً جديداً، لذلك لا يحتاج إلى صمت
 * بين التكرارات ولا إلى مهلة انتظار ثابتة. السرعة المسموحة من نصف إلى ضعف سرعة العينة.
 */
class TemplateRepetitionDetector(
    templates: List<VoiceTemplate>,
    private val threshold: Float = DEFAULT_THRESHOLD
) : RepetitionDetector {

    companion object {
        const val DEFAULT_THRESHOLD = 0.15f
        /** المرشحون حتى هذا المضاعف من العتبة يظهرون للمراجعة. */
        const val REVIEW_FACTOR = 1.25f
        private const val SETTLE = 8          // أطر للتأكد من أن النهاية هي الأفضل
        private const val MAX_WAIT = 150      // أقصى انتظار لعبارة أطول (1.5 ثانية)
    }

    private class Candidate(val id: String, val start: Int, val end: Int, val score: Float) {
        val length get() = end - start + 1
    }

    private class Column(n: Int) {
        val cost = FloatArray(n) { Float.POSITIVE_INFINITY }
        val len = IntArray(n)
        val start = IntArray(n)
        fun avg(i: Int) = if (len[i] == 0) Float.POSITIVE_INFINITY else cost[i] / len[i]
    }

    private inner class Track(val t: VoiceTemplate) {
        private val n = t.frames.size
        var cur = Column(n)
        private var p1 = Column(n)
        private var p2 = Column(n)
        private var best: Candidate? = null

        fun step(f: Frame, time: Int): Candidate? {
            val next = p2
            p2 = p1
            p1 = cur
            cur = next
            for (i in 0 until n) {
                val d = dist(f, i)
                if (i == 0) {
                    cur.cost[0] = d; cur.len[0] = 1; cur.start[0] = time
                    continue
                }
                // خطوات مقيدة الميل: (1,1) و (قالب 1, زمن 2) و (قالب 2, زمن 1)
                var bc = p1.cost[i - 1] + d
                var bl = p1.len[i - 1] + 1
                var bs = p1.start[i - 1]
                var ba = if (p1.len[i - 1] == 0) Float.POSITIVE_INFINITY else bc / bl
                val c2 = p2.cost[i - 1] + d
                val l2 = p2.len[i - 1] + 1
                if (p2.len[i - 1] != 0 && c2 / l2 < ba) { bc = c2; bl = l2; bs = p2.start[i - 1]; ba = c2 / l2 }
                if (i >= 2 && p1.len[i - 2] != 0) {
                    val c3 = p1.cost[i - 2] + d + dist(f, i - 1)
                    val l3 = p1.len[i - 2] + 2
                    if (c3 / l3 < ba) { bc = c3; bl = l3; bs = p1.start[i - 2]; ba = c3 / l3 }
                }
                if (ba.isInfinite()) { cur.cost[i] = Float.POSITIVE_INFINITY; cur.len[i] = 0 }
                else { cur.cost[i] = bc; cur.len[i] = bl; cur.start[i] = bs }
            }

            var out: Candidate? = null
            val score = cur.avg(n - 1)
            val b = best
            if (score <= threshold * REVIEW_FACTOR) {
                val c = Candidate(t.dhikrId, cur.start[n - 1], time, score)
                if (b == null) best = c
                else if (c.start > b.start + (b.end - b.start) / 2) { out = b; best = c } // تكرار جديد
                else if (c.score < b.score) best = c
            }
            val held = best
            if (held != null && time - held.end >= SETTLE) { out = out ?: held; if (out === held) best = null }
            return out
        }

        fun drain(): Candidate? = best.also { best = null }

        private fun dist(f: Frame, i: Int): Float {
            if (f.silent) return 1f
            var dot = 0f
            val a = t.frames[i]
            for (k in a.indices) dot += a[k] * f.values[k]
            return 1f - dot
        }

        /** هل توجد مطابقة جزئية جيدة لعبارة أطول بدأت مع هذا المرشح؟ */
        fun growing(start: Int, length: Int): Boolean {
            if (n <= length * 5 / 4) return false
            for (i in length * 3 / 4 until n - 1) {
                if (cur.avg(i) <= threshold && kotlin.math.abs(cur.start[i] - start) <= length / 4) return true
            }
            return false
        }
    }

    private val tracks = templates.map { Track(it) }
    private val longest = minOf(MAX_WAIT, templates.maxOfOrNull { it.frames.size } ?: 0)
    private val pending = mutableListOf<Candidate>()
    private val emitted = ArrayDeque<Candidate>()
    private var time = 0

    override fun accept(frame: Frame): List<DhikrEvent> {
        for (tr in tracks) tr.step(frame, time)?.let { pending += it }
        val out = resolve(false)
        time++
        return out
    }

    override fun flush(): List<DhikrEvent> {
        for (tr in tracks) tr.drain()?.let { pending += it }
        return resolve(true)
    }

    override fun reset() {
        tracks.forEach { it.drain(); it.cur.len.fill(0); it.cur.cost.fill(Float.POSITIVE_INFINITY) }
        pending.clear(); emitted.clear(); time = 0
    }

    private fun overlaps(a: Candidate, b: Candidate): Boolean {
        val inter = minOf(a.end, b.end) - maxOf(a.start, b.start) + 1
        return inter > 0.35f * minOf(a.length, b.length)
    }

    /** يختار من المرشحين المتداخلين واحداً فقط (الأفضل، مع تفضيل العبارة الأطول المتقاربة). */
    private fun resolve(force: Boolean): List<DhikrEvent> {
        val out = mutableListOf<DhikrEvent>()
        while (pending.isNotEmpty()) {
            val first = pending.minByOrNull { it.end }!!
            if (!force) {
                if (time - first.end < SETTLE) break
                // المطابقة الضعيفة تنتظر حتى تكتمل أي مطابقة أقوى متداخلة معها
                if (first.score > threshold * 0.5f && time - first.end < longest) break
                if (time - first.end < MAX_WAIT && tracks.any { it.growing(first.start, first.length) }) break
            }
            var best = first
            while (true) {
                best = pending.filter { overlaps(it, best) && it.score < best.score }.minByOrNull { it.score } ?: break
            }
            val group = pending.filter { overlaps(it, best) }
            val winner = group.filter {
                it.length > best.length * 5 / 4 && it.score <= threshold && it.score <= best.score + 0.06f
            }.maxByOrNull { it.length } ?: best
            pending.removeAll { it === winner || overlaps(it, winner) }
            if (emitted.none { overlaps(it, winner) }) {
                emitted.addLast(winner)
                if (emitted.size > 8) emitted.removeFirst()
                out += DhikrEvent(
                    winner.id,
                    winner.start * FeatureExtractor.HOP_MS,
                    (winner.end + 1) * FeatureExtractor.HOP_MS,
                    (1f - 0.5f * winner.score / threshold).coerceIn(0f, 1f)
                )
            }
        }
        return out
    }
}
