package com.smarttasbeeh.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.smarttasbeeh.MainActivity
import com.smarttasbeeh.R
import com.smarttasbeeh.TasbeehApp
import com.smarttasbeeh.audio.AudioRecorder
import com.smarttasbeeh.core.*
import com.smarttasbeeh.recognition.ArabicAsrEngine
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel

class AudioRecognitionService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            job?.cancel()
            if (job == null) stopSelf()
            return START_NOT_STICKY
        }
        if (job?.isActive == true) return START_NOT_STICKY
        // لا نبدأ بدون إذن صريح، ولا نعيد التشغيل تلقائياً
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            ServiceCompat.startForeground(
                this, 1, notification(),
                if (Build.VERSION.SDK_INT >= 30) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
            )
        } catch (e: Exception) {
            ListeningBus.state.value = ListeningState(message = "تعذر بدء الاستماع")
            stopSelf()
            return START_NOT_STICKY
        }
        job = scope.launch { listen() }
        return START_NOT_STICKY
    }

    private suspend fun listen() = coroutineScope {
        val repo = (application as TasbeehApp).repository
        val templates = repo.enabledTemplates()
        if (templates.isEmpty()) {
            finish("سجّل عينة صوتية لذكر واحد على الأقل من شاشة الأذكار")
            return@coroutineScope
        }
        val settings = repo.settings()
        val threshold = ThresholdCalibrator.calibrate(templates) * settings.sensitivity
        val sessionId = repo.startSession()
        val started = System.currentTimeMillis()
        // كل الكتابة في قاعدة البيانات بالترتيب من قناة واحدة
        val results = Channel<CountResult>(Channel.UNLIMITED)
        val writer = launch(Dispatchers.IO + NonCancellable) {
            for (r in results) repo.record(sessionId, r)
        }
        val segments = Channel<FloatArray>(1, kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST)
        val asr = if (settings.asrCheck) ArabicAsrEngine.createOrNull(assets) else null
        val asrJob = asr?.let { engine ->
            launch { for (s in segments) repo.heardText(engine.transcribe(s)) }
        }
        val vibrator = getSystemService(Vibrator::class.java)
        val pipeline = RecognitionPipeline(
            detector = TemplateRepetitionDetector(templates, threshold),
            onResult = { r ->
                results.trySend(r)
                if (r is CountResult.Counted && settings.vibrate) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            },
            onSpeech = { ListeningBus.state.value = ListeningState(listening = true, speaking = it) },
            onSegment = asr?.let { { s: FloatArray -> segments.trySend(s); Unit } }
        )
        ListeningBus.state.value = ListeningState(listening = true)
        var error: String? = null
        try {
            AudioRecorder().record(onError = { error = it }) { buf, n -> pipeline.accept(buf, n); true }
        } finally {
            withContext(NonCancellable) {
                pipeline.finish()
                results.close()
                writer.join()
                segments.close()
                asrJob?.cancelAndJoin()
                asr?.release()
                repo.endSession(sessionId, System.currentTimeMillis() - started)
                finish(error)
            }
        }
    }

    private fun finish(message: String?) {
        ListeningBus.state.value = ListeningState(message = message)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun notification(): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "الاستماع", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(
            this, 1, Intent(this, javaClass).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentTitle("التسبيح الذكي يستمع")
            .setContentText("الميكروفون يعمل. لا يتم حفظ الصوت.")
            .setContentIntent(open)
            .addAction(0, "إيقاف", stop)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL = "listening"
        private const val ACTION_STOP = "stop"
        fun start(c: Context) = ContextCompat.startForegroundService(c, Intent(c, AudioRecognitionService::class.java))
        fun stop(c: Context) {
            c.startService(Intent(c, AudioRecognitionService::class.java).setAction(ACTION_STOP))
        }
    }
}
