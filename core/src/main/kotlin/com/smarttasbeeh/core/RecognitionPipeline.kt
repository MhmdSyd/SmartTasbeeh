package com.smarttasbeeh.core

/** صوت خام ← معالجة ← خصائص ← كشف التكرار ← منع التكرار المزدوج ← عدّ.
 *  يمرر أيضاً مقاطع الكلام (حتى 8 ثوان) لمدقق التعرف على الكلام إن وجد. ليس آمناً بين الخيوط. */
class RecognitionPipeline(
    private val detector: RepetitionDetector,
    val counter: DhikrCounterEngine = DhikrCounterEngine(),
    private val onResult: (CountResult) -> Unit,
    private val onSpeech: (Boolean) -> Unit = {},
    private val onSegment: ((FloatArray) -> Unit)? = null
) {
    private val processor = AudioProcessor()
    private val features = FeatureExtractor()
    private val vad = VoiceActivityDetector()
    private val segment = FloatArray(8 * FeatureExtractor.SAMPLE_RATE)
    private var segmentSize = 0
    private var wasSpeaking = false

    fun accept(pcm: ShortArray, count: Int) {
        val audio = processor.process(pcm, count)
        features.accept(audio) { frame ->
            vad.accept(frame.rms)
            detector.accept(frame).forEach(::submit)
        }
        if (vad.speaking != wasSpeaking) onSpeech(vad.speaking)
        if (onSegment != null) {
            if (vad.speaking) {
                val n = minOf(audio.size, segment.size - segmentSize)
                audio.copyInto(segment, segmentSize, 0, n)
                segmentSize += n
            }
            if ((!vad.speaking && wasSpeaking) || segmentSize == segment.size) emitSegment()
        }
        wasSpeaking = vad.speaking
    }

    fun finish() {
        detector.flush().forEach(::submit)
        emitSegment()
    }

    private fun emitSegment() {
        if (segmentSize > FeatureExtractor.SAMPLE_RATE / 2) onSegment?.invoke(segment.copyOf(segmentSize))
        segmentSize = 0
    }

    private fun submit(e: DhikrEvent) {
        val r = counter.submit(e)
        if (r != CountResult.Ignored) onResult(r)
    }
}
