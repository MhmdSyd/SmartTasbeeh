package com.smarttasbeeh.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "dhikr")
data class DhikrEntity(@PrimaryKey val id: String, val phrase: String, val enabled: Boolean, val target: Int?, val position: Int)

@Entity(tableName = "counter")
data class DhikrCounterEntity(@PrimaryKey val dhikrId: String, val count: Int)

@Entity(tableName = "session")
data class SessionEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val startedAt: Long, val durationMs: Long = 0, val total: Int = 0)

@Entity(tableName = "session_dhikr", primaryKeys = ["sessionId", "dhikrId"])
data class SessionDhikrEntity(val sessionId: Long, val dhikrId: String, val phrase: String, val count: Int)

@Entity(tableName = "event")
data class RecognitionEventEntity(
    @PrimaryKey val eventId: String, val sessionId: Long, val dhikrId: String,
    val startMs: Long, val endMs: Long, val confidence: Float, val status: String, val createdAt: Long
)

@Entity(tableName = "settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    /** مضاعف العتبة: أكبر = يعدّ أكثر (وأخطاء أكثر). */
    val sensitivity: Float = 1f,
    val vibrate: Boolean = true,
    val asrCheck: Boolean = false
)

/** خصائص العينة الصوتية (وليس الصوت نفسه). */
@Entity(tableName = "template")
class TemplateEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val dhikrId: String, val data: ByteArray)

data class DhikrRow(val id: String, val phrase: String, val enabled: Boolean, val target: Int?, val count: Int, val samples: Int)

@Dao
interface TasbeehDao {
    @Query("""SELECT d.id, d.phrase, d.enabled, d.target, COALESCE(c.count, 0) AS count,
        (SELECT COUNT(*) FROM template t WHERE t.dhikrId = d.id) AS samples
        FROM dhikr d LEFT JOIN counter c ON c.dhikrId = d.id ORDER BY d.position""")
    fun rows(): Flow<List<DhikrRow>>

    @Query("SELECT COUNT(*) FROM dhikr") suspend fun dhikrCount(): Int
    @Query("SELECT COALESCE(MAX(position), 0) FROM dhikr") suspend fun lastPosition(): Int
    @Query("SELECT * FROM dhikr WHERE id = :id") suspend fun dhikr(id: String): DhikrEntity?
    @Upsert suspend fun save(d: DhikrEntity)
    @Query("DELETE FROM dhikr WHERE id = :id") suspend fun deleteDhikr(id: String)

    @Query("INSERT OR IGNORE INTO counter(dhikrId, count) VALUES(:id, 0)") suspend fun ensureCounter(id: String)
    @Query("UPDATE counter SET count = MAX(0, count + :delta) WHERE dhikrId = :id") suspend fun bump(id: String, delta: Int)
    @Query("DELETE FROM counter WHERE dhikrId = :id") suspend fun reset(id: String)
    @Query("DELETE FROM counter") suspend fun resetAll()

    @Query("SELECT t.* FROM template t JOIN dhikr d ON d.id = t.dhikrId WHERE d.enabled = 1") suspend fun enabledTemplates(): List<TemplateEntity>
    @Insert suspend fun addTemplate(t: TemplateEntity)
    @Query("DELETE FROM template WHERE dhikrId = :id") suspend fun deleteTemplates(id: String)

    @Insert suspend fun insertSession(s: SessionEntity): Long
    @Query("UPDATE session SET durationMs = :duration WHERE id = :id") suspend fun setDuration(id: Long, duration: Long)
    @Query("UPDATE session SET total = total + 1 WHERE id = :id") suspend fun bumpSession(id: Long)
    @Query("DELETE FROM session WHERE id = :id AND total = 0 AND NOT EXISTS (SELECT 1 FROM event WHERE sessionId = :id)")
    suspend fun deleteIfEmpty(id: Long)
    @Query("SELECT * FROM session ORDER BY startedAt DESC LIMIT 200") fun sessions(): Flow<List<SessionEntity>>
    @Query("SELECT * FROM session_dhikr") fun sessionDhikr(): Flow<List<SessionDhikrEntity>>
    @Query("INSERT OR IGNORE INTO session_dhikr(sessionId, dhikrId, phrase, count) VALUES(:s, :d, :phrase, 0)")
    suspend fun ensureSessionDhikr(s: Long, d: String, phrase: String)
    @Query("UPDATE session_dhikr SET count = count + 1 WHERE sessionId = :s AND dhikrId = :d") suspend fun bumpSessionDhikr(s: Long, d: String)

    @Upsert suspend fun save(e: RecognitionEventEntity)
    @Query("SELECT * FROM event WHERE status = :status ORDER BY createdAt DESC, endMs DESC LIMIT 20")
    fun events(status: String): Flow<List<RecognitionEventEntity>>

    @Query("SELECT * FROM settings WHERE id = 1") fun settingsFlow(): Flow<UserSettingsEntity?>
    @Query("SELECT * FROM settings WHERE id = 1") suspend fun settings(): UserSettingsEntity?
    @Upsert suspend fun save(s: UserSettingsEntity)
}

@Database(
    entities = [DhikrEntity::class, DhikrCounterEntity::class, SessionEntity::class, SessionDhikrEntity::class,
        RecognitionEventEntity::class, UserSettingsEntity::class, TemplateEntity::class],
    version = 1, exportSchema = false
)
abstract class TasbeehDatabase : RoomDatabase() {
    abstract fun dao(): TasbeehDao
}
