package com.smarttasbeeh.core

/** تطبيع محافظ: يزيل التشكيل ويوحّد الألف دون دمج عبارات مختلفة. */
object ArabicTextNormalizer {
    private val diacritics = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val nonArabic = Regex("[^\\u0621-\\u064A ]")
    private val spaces = Regex("\\s+")

    fun normalize(text: String): String = text
        .replace(diacritics, "")
        .replace(Regex("[أإآٱ]"), "ا")
        .replace('ى', 'ي')
        .replace('ة', 'ه')
        .replace(nonArabic, " ")
        .replace(spaces, " ")
        .trim()
}
