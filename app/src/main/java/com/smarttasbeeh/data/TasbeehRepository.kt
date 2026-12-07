package com.smarttasbeeh.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import com.smarttasbeeh.core.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class TasbeehRepository(context: Context) {
    private val db = Room.databaseBuilder(context, TasbeehDatabase::class.java, "tasbeeh.db").build()
    private val dao = db.dao()

    val rows = dao.rows()
    val sessions = dao.sessions()
    val sessionDhikr = dao.sessionDhikr()
    val recent = dao.events(COUNTED)
    val review = dao.events(REVIEW)
    val settingsFlow = dao.settingsFlow().map { it ?: UserSettingsEntity() }
    /** آخر نص سمعه مدقق التعرف على الكلام (في الذاكرة فقط). */
    val heard = MutableStateFlow("")
    fun heardText(text: String) { heard.value = text }

    suspend fun seed() = db.withTransaction {
        if (dao.dhikrCount() == 0) DefaultDhikr.list.forEachIndexed { i, d ->
            dao.save(DhikrEntity(d.id, d.phrase, true, null, i))
        }
    }

    suspend fun settings() = dao.settings() ?: UserSettingsEntity()
    suspend fun save(s: UserSettingsEntity) = dao.save(s)

    suspend fun enabledTemplates() = dao.enabledTemplates().map { TemplateCodec.decode(it.dhikrId, it.data) }
    suspend fun addTemplate(t: VoiceTemplate) = dao.addTemplate(TemplateEntity(dhikrId = t.dhikrId, data = TemplateCodec.encode(t)))
    suspend fun deleteTemplates(id: String) = dao.deleteTemplates(id)

    suspend fun saveDhikr(id: String?, phrase: String, target: Int?, enabled: Boolean) = db.withTransaction {
        val old = id?.let { dao.dhikr(it) }
        val newId = old?.id ?: java.util.UUID.randomUUID().toString()
        // تغيير نص الذكر يبطل عيناته الصوتية
        if (old != null && ArabicTextNormalizer.normalize(old.phrase) != ArabicTextNormalizer.normalize(phrase)) {
            dao.deleteTemplates(newId)
        }
        dao.save(DhikrEntity(newId, phrase, enabled, target, old?.position ?: dao.lastPosition() + 1))
    }

    suspend fun delete(id: String) = db.withTransaction {
        dao.deleteTemplates(id); dao.reset(id); dao.deleteDhikr(id)
    }

    suspend fun adjust(id: String, delta: Int) = db.withTransaction { dao.ensureCounter(id); dao.bump(id, delta) }
    suspend fun reset(id: String) = dao.reset(id)
    suspend fun resetAll() = dao.resetAll()

    suspend fun startSession() = dao.insertSession(SessionEntity(startedAt = System.currentTimeMillis()))
    suspend fun endSession(id: Long, duration: Long) = db.withTransaction {
        dao.setDuration(id, duration); dao.deleteIfEmpty(id)
    }

    suspend fun record(sessionId: Long, result: CountResult) = db.withTransaction {
        when (result) {
            is CountResult.Counted -> { dao.save(entity(sessionId, result.event, COUNTED)); count(sessionId, result.event.dhikrId) }
            is CountResult.NeedsReview -> dao.save(entity(sessionId, result.event, REVIEW))
            CountResult.Ignored -> Unit
        }
    }

    suspend fun resolveReview(e: RecognitionEventEntity, accept: Boolean) = db.withTransaction {
        dao.save(e.copy(status = if (accept) COUNTED else REJECTED))
        if (accept) count(e.sessionId, e.dhikrId)
    }

    private suspend fun count(sessionId: Long, dhikrId: String) {
        val d = dao.dhikr(dhikrId) ?: return
        dao.ensureCounter(dhikrId)
        dao.bump(dhikrId, 1)
        dao.ensureSessionDhikr(sessionId, dhikrId, d.phrase)
        dao.bumpSessionDhikr(sessionId, dhikrId)
        dao.bumpSession(sessionId)
    }

    private fun entity(s: Long, e: DhikrEvent, status: String) = RecognitionEventEntity(
        e.eventId, s, e.dhikrId, e.startMs, e.endMs, e.confidence, status, System.currentTimeMillis()
    )

    private companion object {
        const val COUNTED = "counted"
        const val REVIEW = "review"
        const val REJECTED = "rejected"
    }
}
