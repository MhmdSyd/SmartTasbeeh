package com.smarttasbeeh.core

/** يرفض الحدث المتداخل زمنياً مع حدث سابق. لا توجد مهلة ثابتة، فالتكرار السريع يُحسب. */
class DuplicateEventFilter(private val maxOverlap: Float = 0.35f) {
    private val recent = ArrayDeque<DhikrEvent>()

    fun isDuplicate(e: DhikrEvent): Boolean {
        val dup = recent.any {
            val inter = minOf(it.endMs, e.endMs) - maxOf(it.startMs, e.startMs)
            val shorter = minOf(it.endMs - it.startMs, e.endMs - e.startMs)
            it.eventId == e.eventId || inter > maxOverlap * shorter
        }
        if (!dup) { recent.addLast(e); if (recent.size > 16) recent.removeFirst() }
        return dup
    }

    fun reset() = recent.clear()
}
