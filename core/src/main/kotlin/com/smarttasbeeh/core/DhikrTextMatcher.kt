package com.smarttasbeeh.core

/** يستخرج الأذكار من نص التعرف على الكلام (الأطول أولاً). يُستخدم للتحقق فقط وليس للعدّ. */
class DhikrTextMatcher(dhikr: List<Dhikr>) {
    private val variants = mapOf(
        "استغفر الله" to listOf("استغفرالله"),
        "الله اكبر" to listOf("اللهو اكبر"),
        "اللهم صل وسلم علي نبينا محمد" to listOf("اللهم صلي وسلم علي نبينا محمد")
    )
    private val phrases: List<Pair<List<String>, String>> = dhikr.filter { it.enabled }.flatMap { d ->
        val n = ArabicTextNormalizer.normalize(d.phrase)
        (listOf(n) + variants[n].orEmpty()).map { it.split(" ") to d.id }
    }.filter { it.first.first().isNotEmpty() }.sortedByDescending { it.first.size }

    fun match(transcript: String): List<String> {
        val words = ArabicTextNormalizer.normalize(transcript).split(" ")
        val out = mutableListOf<String>()
        var i = 0
        while (i < words.size) {
            val hit = phrases.firstOrNull { (p, _) -> i + p.size <= words.size && words.subList(i, i + p.size) == p }
            if (hit == null) i++ else { out += hit.second; i += hit.first.size }
        }
        return out
    }
}
