package com.smarttasbeeh.core

/** مرشح إزالة الانحياز والترددات المنخفضة. لا يوجد خفض ضجيج عنيف لأنه يشوه الخصائص،
 *  والخصائص نفسها لا تتأثر بمستوى الصوت (تطبيع ضمني). */
class AudioProcessor {
    private var lastIn = 0f
    private var lastOut = 0f
    fun process(pcm: ShortArray, count: Int): FloatArray = FloatArray(count) {
        val x = pcm[it] / 32768f
        lastOut = x - lastIn + 0.98f * lastOut
        lastIn = x
        lastOut.coerceIn(-1f, 1f)
    }
    fun reset() { lastIn = 0f; lastOut = 0f }
}
