package com.smarttasbeeh.core

data class Dhikr(val id: String, val phrase: String, val enabled: Boolean = true, val target: Int? = null)

/** حدث عدّ واحد = تكرار واحد. */
data class DhikrEvent(
    val dhikrId: String,
    val startMs: Long,
    val endMs: Long,
    val confidence: Float,
    val eventId: String = java.util.UUID.randomUUID().toString()
)

object DefaultDhikr {
    val list = listOf(
        Dhikr("subhan_allah", "سبحان الله"),
        Dhikr("alhamdulillah", "الحمد لله"),
        Dhikr("allahu_akbar", "الله أكبر"),
        Dhikr("astaghfirullah", "أستغفر الله"),
        Dhikr("la_ilaha_illa_allah", "لا إله إلا الله"),
        Dhikr("subhan_allah_wabihamdih", "سبحان الله وبحمده"),
        Dhikr("subhan_allah_alazim", "سبحان الله العظيم"),
        Dhikr("la_hawla", "لا حول ولا قوة إلا بالله"),
        Dhikr("salat_nabi", "اللهم صل وسلم على نبينا محمد"),
        Dhikr("astaghfirullah_alazim", "أستغفر الله العظيم")
    )
}
