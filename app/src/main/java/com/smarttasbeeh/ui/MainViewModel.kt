package com.smarttasbeeh.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smarttasbeeh.TasbeehApp
import com.smarttasbeeh.audio.AudioRecorder
import com.smarttasbeeh.core.AudioProcessor
import com.smarttasbeeh.core.VoiceTemplate
import com.smarttasbeeh.data.RecognitionEventEntity
import com.smarttasbeeh.data.TasbeehRepository
import com.smarttasbeeh.data.UserSettingsEntity
import com.smarttasbeeh.service.ListeningBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class Enrollment(val dhikrId: String? = null, val message: String = "")

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo: TasbeehRepository = (app as TasbeehApp).repository
    private fun <T> Flow<T>.state(initial: T) = stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)

    val rows = repo.rows.state(emptyList())
    val sessions = repo.sessions.state(emptyList())
    val sessionDhikr = repo.sessionDhikr.state(emptyList())
    val recent = repo.recent.state(emptyList())
    val review = repo.review.state(emptyList())
    val settings = repo.settingsFlow.state(UserSettingsEntity())
    val heard = repo.heard.asStateFlow()
    val listening = ListeningBus.state.asStateFlow()
    val enrollment = MutableStateFlow(Enrollment())

    fun adjust(id: String, delta: Int) { viewModelScope.launch { repo.adjust(id, delta) } }
    fun reset(id: String) { viewModelScope.launch { repo.reset(id) } }
    fun resetAll() { viewModelScope.launch { repo.resetAll() } }
    fun save(s: UserSettingsEntity) { viewModelScope.launch { repo.save(s) } }
    fun saveDhikr(id: String?, phrase: String, target: Int?, enabled: Boolean) {
        viewModelScope.launch { repo.saveDhikr(id, phrase, target, enabled) }
    }
    fun delete(id: String) { viewModelScope.launch { repo.delete(id) } }
    fun clearSamples(id: String) { viewModelScope.launch { repo.deleteTemplates(id) } }
    fun resolve(e: RecognitionEventEntity, accept: Boolean) { viewModelScope.launch { repo.resolveReview(e, accept) } }

    /** يسجل 4 ثوان كعينة. لا يحفظ إلا الخصائص المستخرجة. */
    fun enroll(dhikrId: String) {
        if (enrollment.value.dhikrId != null || listening.value.listening) return
        enrollment.value = Enrollment(dhikrId, "قل الذكر مرة واحدة الآن…")
        viewModelScope.launch(Dispatchers.Default) {
            val audio = FloatArray(4 * 16000)
            var size = 0
            var error: String? = null
            val processor = AudioProcessor()
            AudioRecorder().record(onError = { error = it }) { pcm, n ->
                val x = processor.process(pcm, n)
                val take = minOf(x.size, audio.size - size)
                x.copyInto(audio, size, 0, take)
                size += take
                size < audio.size
            }
            val template = if (error == null) VoiceTemplate.fromAudio(dhikrId, audio) else null
            if (template != null) repo.addTemplate(template)
            enrollment.value = Enrollment(
                message = error ?: if (template != null) "تم حفظ العينة" else "لم أسمع الذكر بوضوح، حاول مرة أخرى"
            )
        }
    }
}
