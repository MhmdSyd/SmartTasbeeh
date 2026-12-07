package com.smarttasbeeh.core

import java.io.File

/** أداة سطح مكتب: تشغّل محرك العدّ نفسه على ملفات WAV (16kHz أحادي 16-بت) وتطبع الأحداث CSV.
 *  الاستخدام: EvalCli <مجلد العينات: id_1.wav ...> <تسجيل.wav> [العتبة] */
object Wav {
    fun readFiltered(f: File): FloatArray {
        val x = read(f)
        return AudioProcessor().process(ShortArray(x.size) { (x[it] * 32768f).toInt().coerceIn(-32768, 32767).toShort() }, x.size)
    }

    fun read(f: File): FloatArray {
        val b = java.nio.ByteBuffer.wrap(f.readBytes()).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        require(b.getInt(0) == 0x46464952) { "ليس ملف WAV: ${f.name}" }
        var p = 12
        var formatOk = false
        while (p + 8 <= b.limit()) {
            val id = b.getInt(p)
            val size = b.getInt(p + 4)
            if (id == 0x20746d66) formatOk = b.getShort(p + 8).toInt() == 1 && b.getShort(p + 10).toInt() == 1 &&
                b.getInt(p + 12) == 16000 && b.getShort(p + 22).toInt() == 16
            if (id == 0x61746164) {
                require(formatOk) { "المطلوب PCM 16kHz أحادي 16-بت: ${f.name}" }
                return FloatArray(minOf(size, b.limit() - p - 8) / 2) { b.getShort(p + 8 + it * 2) / 32768f }
            }
            p += 8 + size + (size and 1)
        }
        error("لا توجد بيانات صوت: ${f.name}")
    }
}

fun main(args: Array<String>) {
    require(args.size >= 2) { "usage: EvalCli <templatesDir> <recording.wav> [threshold]" }
    val templates = File(args[0]).listFiles { f -> f.extension == "wav" }.orEmpty().sorted().mapNotNull {
        VoiceTemplate.fromAudio(it.nameWithoutExtension.substringBeforeLast('_'), Wav.readFiltered(it))
            .also { t -> if (t == null) System.err.println("عينة مرفوضة: ${it.name}") }
    }
    require(templates.isNotEmpty()) { "لا توجد عينات" }
    val detector = TemplateRepetitionDetector(
        templates, args.getOrNull(2)?.toFloat() ?: TemplateRepetitionDetector.DEFAULT_THRESHOLD)
    val counter = DhikrCounterEngine()
    val events = mutableListOf<DhikrEvent>()
    FeatureExtractor().accept(Wav.readFiltered(File(args[1]))) { events += detector.accept(it) }
    events += detector.flush()
    println("dhikr_id,start_ms,end_ms,confidence")
    events.forEach { if (counter.submit(it) is CountResult.Counted)
        println("${it.dhikrId},${it.startMs},${it.endMs},${"%.3f".format(java.util.Locale.US, it.confidence)}") }
}
