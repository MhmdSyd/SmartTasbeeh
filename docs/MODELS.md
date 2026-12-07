# النماذج

| العنصر | الإصدار | الملفات | الحجم |
|---|---|---|---|
| sherpa-onnx AAR | 2.0.3 | `app/libs/sherpa-onnx.aar` | |
| Moonshine Base Arabic (quantized) | 2026-02-27 | encoder_model.ort / decoder_model_merged.ort / tokens.txt | 30M / 105M / 537K |

الجلب: `bash scripts/fetch_models.sh` (يحتاج إنترنت مرة واحدة على جهاز البناء).

## ما لم يتم التحقق منه
- لم تُنزَّل الملفات أثناء التطوير، ولم يُشغَّل النموذج، ولم تُختبر دقته.
- توقيع واجهة Kotlin روجع على فرع master، لا على الوسم v2.0.3 تحديداً.

## الترخيص
Moonshine تصنّف نموذج Base العربي كـ deprecated، وبترخيص Community (مجاني لمن دخله أقل من مليون دولار سنوياً).
اقرأ النص الكامل: https://moonshine.ai/license
البديل الموصى به منهم (Tiny Streaming، رخصة MIT، خطأ كلمات أعلى 15.5% مقابل 5.63%) لم أتحقق من توفره في sherpa-onnx.

## لماذا لا يعدّ النموذج
يعمل على مقاطع مكتملة ولا يعطي حدوداً موثوقة لكل تكرار، لذلك العدّ من `TemplateRepetitionDetector`.

## كاشف التكرار المدرب (CNN/CRNN)
**لا يوجد نموذج مدرب.** انظر `training/`.
