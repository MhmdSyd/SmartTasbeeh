# التدريب والتقييم

**الحالة: لا توجد بيانات ولا نموذج مدرب، ولم تُشغَّل سكربتات التدريب أو التصدير.**

## البيانات
WAV أحادي 16kHz 16-بت + ملف تعليم مثل `dataset/annotations.example.csv` (سطر لكل تكرار مع وقته).
المطلوب: متحدثون مصريون وفصحى، رجال ونساء، بطيء/عادي/سريع، متصل بلا توقف، ضجيج، هواتف مختلفة.

## تقييم محرك العدّ الحالي (على الحاسوب)
1. ضع العينات في مجلد: `subhan_allah_1.wav`, `subhan_allah_2.wav`, `alhamdulillah_1.wav` …
2. ابنِ المحرك: `scripts/test_core.sh`
3. `scripts/evaluate_recording.sh العينات/ تسجيل.wav الحقيقة.csv`

## تدريب CRNN
```
pip install -r requirements.txt
python scripts/split_speakers.py annotations.csv splits/   # لا يتكرر متحدث بين المجموعات
python scripts/train.py --data splits --audio wavs
python scripts/export_onnx.py
```
البنية: log-Mel (40) ← طبقتا Conv1d ← GRU أحادي الاتجاه ← صنف لكل إطار + احتمال بداية تكرار.
المقاييس: ما يطبعه `evaluation/evaluate.py` على متحدثي مجموعة الاختبار.

## دمجه في Android (غير منفذ)
أضف ONNX Runtime Mobile، واكتب صنفاً ينفذ `RepetitionDetector` (نفس log-Mel بالضبط)، ثم استبدله في `AudioRecognitionService`.
