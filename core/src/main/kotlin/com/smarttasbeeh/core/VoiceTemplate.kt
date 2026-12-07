package com.smarttasbeeh.core

/** عينة صوتية مسجلة من المستخدم لذكر معين (خصائص فقط، لا صوت خام). */
class VoiceTemplate(val dhikrId: String, val frames: Array<FloatArray>) {
    companion object {
        const val MIN_FRAMES = 25   // 0.25 ثانية
        const val MAX_FRAMES = 600  // 6 ثوان

        /** يقص الصمت من الطرفين. يعيد null إذا كانت العينة قصيرة أو طويلة جداً. */
        fun fromAudio(dhikrId: String, samples: FloatArray): VoiceTemplate? {
            val frames = mutableListOf<Frame>()
            FeatureExtractor().accept(samples) { frames += it }
            val peak = frames.maxOfOrNull { it.rms } ?: return null
            val gate = maxOf(0.008f, peak * 0.06f)
            val first = frames.indexOfFirst { it.rms >= gate }
            val last = frames.indexOfLast { it.rms >= gate }
            if (first < 0 || last - first + 1 !in MIN_FRAMES..MAX_FRAMES) return null
            return VoiceTemplate(dhikrId, Array(last - first + 1) { frames[first + it].values })
        }
    }
}
