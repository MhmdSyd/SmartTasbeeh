package com.smarttasbeeh.core

/** VAD طاقة متكيف. يُستخدم للمؤشر ولتقطيع مقاطع التعرف على الكلام فقط، لا لفصل التكرارات. */
class VoiceActivityDetector {
    private var floor = 0.004f
    private var hang = 0
    var speaking = false
        private set

    fun accept(rms: Float): Boolean {
        floor = if (rms < floor) 0.9f * floor + 0.1f * rms else minOf(0.05f, floor * 1.001f)
        if (rms > maxOf(0.01f, floor * 3f)) hang = 40 else if (hang > 0) hang--
        speaking = hang > 0
        return speaking
    }
    fun reset() { floor = 0.004f; hang = 0; speaking = false }
}
