package com.smarttasbeeh.core

/** واجهة قابلة للاستبدال: يمكن لاحقاً وضع نموذج CNN/CRNN مدرب بدلاً من مطابقة القوالب. */
interface RepetitionDetector {
    fun accept(frame: Frame): List<DhikrEvent>
    /** يُستدعى عند إيقاف الاستماع لإخراج ما تبقى. */
    fun flush(): List<DhikrEvent>
    fun reset()
}
