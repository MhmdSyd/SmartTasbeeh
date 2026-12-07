package com.smarttasbeeh.recognition

import android.content.res.AssetManager
import android.util.Log
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.FeatureConfig

/** Moonshine العربي عبر sherpa-onnx، محلياً بالكامل. للتحقق وعرض النص فقط: لا يزيد أي عدّاد. */
class ArabicAsrEngine private constructor(private val recognizer: OfflineRecognizer) {
    fun transcribe(samples: FloatArray): String {
        val stream = recognizer.createStream()
        return try {
            stream.acceptWaveform(samples, 16000)
            recognizer.decode(stream)
            recognizer.getResult(stream).text
        } finally {
            stream.release()
        }
    }

    fun release() = recognizer.release()

    companion object {
        private const val DIR = "models/asr"
        private val FILES = listOf("encoder_model.ort", "decoder_model_merged.ort", "tokens.txt")

        fun available(assets: AssetManager) = assets.list(DIR).orEmpty().toList().containsAll(FILES)

        /** يعيد null إذا لم تُضمَّن ملفات النموذج في التطبيق أو تعذر تحميلها. */
        fun createOrNull(assets: AssetManager): ArabicAsrEngine? {
            if (!available(assets)) return null
            return try {
                val config = OfflineRecognizerConfig(
                    featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                    modelConfig = OfflineModelConfig(
                        moonshine = OfflineMoonshineModelConfig(
                            encoder = "$DIR/encoder_model.ort",
                            mergedDecoder = "$DIR/decoder_model_merged.ort"
                        ),
                        tokens = "$DIR/tokens.txt",
                        numThreads = 2
                    )
                )
                ArabicAsrEngine(OfflineRecognizer(assetManager = assets, config = config))
            } catch (e: Exception) {
                Log.w("ArabicAsrEngine", "تعذر تحميل النموذج", e)
                null
            }
        }
    }
}
