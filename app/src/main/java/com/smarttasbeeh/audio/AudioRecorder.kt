package com.smarttasbeeh.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.smarttasbeeh.core.FeatureExtractor
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** يلتقط PCM أحادي 16kHz. لا يحفظ الصوت على القرص إطلاقاً. الإذن يُتحقق منه قبل الاستدعاء. */
class AudioRecorder {
    /** يعمل حتى إلغاء الـ coroutine أو حتى يعيد onAudio القيمة false. */
    @SuppressLint("MissingPermission")
    suspend fun record(onError: (String) -> Unit = {}, onAudio: (ShortArray, Int) -> Boolean) {
        val rate = FeatureExtractor.SAMPLE_RATE
        var failures = 0
        while (currentCoroutineContext().isActive && failures < 5) {
            val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (min <= 0) break
            val record = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION, rate,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, rate * 2)
            )
            try {
                if (record.state == AudioRecord.STATE_INITIALIZED) {
                    record.startRecording()
                    val buffer = ShortArray(rate / 10)
                    while (currentCoroutineContext().isActive) {
                        val n = record.read(buffer, 0, buffer.size)
                        if (n <= 0) break
                        failures = 0
                        if (!onAudio(buffer, n)) return
                    }
                }
            } catch (e: IllegalStateException) {
                // الميكروفون مشغول: نعيد المحاولة
            } finally {
                record.release()
            }
            if (currentCoroutineContext().isActive) {
                failures++
                delay(500L * failures)
            }
        }
        if (currentCoroutineContext().isActive) onError("تعذر الوصول إلى الميكروفون")
    }
}
