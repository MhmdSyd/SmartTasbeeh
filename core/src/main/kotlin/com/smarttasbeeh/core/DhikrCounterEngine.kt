package com.smarttasbeeh.core

sealed interface CountResult {
    data class Counted(val event: DhikrEvent) : CountResult
    data class NeedsReview(val event: DhikrEvent) : CountResult
    object Ignored : CountResult
}

/** يقرر: عدّ، أو مراجعة، أو تجاهل. */
class DhikrCounterEngine(
    var acceptConfidence: Float = 0.50f,
    var reviewConfidence: Float = 0.38f,
    private val filter: DuplicateEventFilter = DuplicateEventFilter()
) {
    private val counts = mutableMapOf<String, Int>()
    val snapshot: Map<String, Int> get() = counts.toMap()
    val total: Int get() = counts.values.sum()

    fun submit(e: DhikrEvent): CountResult {
        if (e.confidence < reviewConfidence || filter.isDuplicate(e)) return CountResult.Ignored
        if (e.confidence < acceptConfidence) return CountResult.NeedsReview(e)
        counts.merge(e.dhikrId, 1, Int::plus)
        return CountResult.Counted(e)
    }

    fun reset() { counts.clear(); filter.reset() }
}
