package com.smarttasbeeh.core

/** يضبط العتبة من تفاوت عينات المستخدم لنفس الذكر. القيم مبدئية وتحتاج معايرة بتسجيلات حقيقية. */
object ThresholdCalibrator {
    const val MIN = 0.12f
    const val MAX = 0.35f

    fun calibrate(templates: List<VoiceTemplate>): Float {
        val spreads = templates.groupBy { it.dhikrId }.values.flatMap { g ->
            g.indices.flatMap { i -> (i + 1 until g.size).map { j -> distance(g[i], g[j]) } }
        }.sorted()
        if (spreads.isEmpty()) return TemplateRepetitionDetector.DEFAULT_THRESHOLD
        return (spreads[spreads.size * 3 / 4] * 1.35f).coerceIn(MIN, MAX)
    }

    /** DTW كامل بين عينتين، متوسط المسافة على طول المسار. */
    fun distance(a: VoiceTemplate, b: VoiceTemplate): Float {
        val n = a.frames.size
        val m = b.frames.size
        val cost = Array(n + 1) { FloatArray(m + 1) { Float.POSITIVE_INFINITY } }
        val len = Array(n + 1) { IntArray(m + 1) }
        cost[0][0] = 0f
        for (i in 1..n) for (j in 1..m) {
            var dot = 0f
            for (k in a.frames[i - 1].indices) dot += a.frames[i - 1][k] * b.frames[j - 1][k]
            var pi = i - 1
            var pj = j - 1
            if (cost[i - 1][j] < cost[pi][pj]) { pi = i - 1; pj = j }
            if (cost[i][j - 1] < cost[pi][pj]) { pi = i; pj = j - 1 }
            cost[i][j] = cost[pi][pj] + (1f - dot)
            len[i][j] = len[pi][pj] + 1
        }
        return cost[n][m] / len[n][m]
    }
}
