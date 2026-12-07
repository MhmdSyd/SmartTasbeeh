#!/usr/bin/env bash
# يُشغَّل مرة واحدة على جهاز المطوّر قبل البناء. التطبيق نفسه لا ينزّل أي شيء.
set -euo pipefail
cd "$(dirname "$0")/.."
SHERPA=2.0.3
MODEL=sherpa-onnx-moonshine-base-ar-quantized-2026-02-27
BASE=https://github.com/k2-fsa/sherpa-onnx/releases/download
mkdir -p app/libs app/src/main/assets/models/asr
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
curl -fL -o app/libs/sherpa-onnx.aar "$BASE/v$SHERPA/sherpa-onnx-$SHERPA.aar"
curl -fL -o "$TMP/model.tar.bz2" "$BASE/asr-models/$MODEL.tar.bz2"
tar -xjf "$TMP/model.tar.bz2" -C "$TMP"
for f in encoder_model.ort decoder_model_merged.ort tokens.txt LICENSE; do
  cp "$TMP/$MODEL/$f" app/src/main/assets/models/asr/
done
echo "تم. راجع ترخيص النموذج: app/src/main/assets/models/asr/LICENSE"
sha256sum app/libs/sherpa-onnx.aar app/src/main/assets/models/asr/*.ort
