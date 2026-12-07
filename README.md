# التسبيح الذكي (Smart Tasbeeh)

Offline Arabic dhikr counter for Android 9+. Arabic-only, right-to-left interface.

## Status — read this first
- **No APK has been built yet.** The development environment had no Android SDK and no package downloads.
  Android code (UI, database, service, ASR) has never been compiled; expect to fix some errors on first build.
- The core counting engine compiles and passes its tests, **on synthetic tones only**.
  Accuracy on real Arabic speech is unmeasured. The 98% / 95% targets are **not** demonstrated.
- No trained CNN/CRNN model exists.

## Build the APK
**GitHub (no Android Studio):** unzip, push the folder's contents (including `.github`) to a new repository,
open *Actions → Build APK*, then download the `SmartTasbeeh-debug-apk` artifact.

**Android Studio:** run `bash scripts/fetch_models.sh` (internet needed once; Git Bash on Windows),
open the folder, then *Build → Build APK*, or `./gradlew :app:assembleDebug`.
Output: `app/build/outputs/apk/debug/app-debug.apk`.

**Release:** create a key with `keytool -genkeypair -v -keystore release.jks -alias tasbeeh -keyalg RSA -keysize 4096 -validity 10000`,
then *Build → Generate Signed App Bundle / APK*. Never commit the key.

## First use
1. الأذكار: record 3 samples for each phrase you want counted (slow, normal, fast). Say it once per sample.
2. الرئيسية: press بدء الاستماع and recite.
3. Missed counts → raise الحساسية; false counts → lower it.

## How counting works
Microphone → high-pass filter → MFCC frames → subsequence DTW against your samples → overlap resolution
→ duplicate filter → count / review / ignore → Room database.

This differs from the original plan (ASR-based counting): the ASR model transcribes finished clips and is not
a reliable repetition counter. Consequences: voice setup is required, it is tuned to your voice, and phrases
that sound very alike (سبحان الله / سبحان الله العظيم) need real testing. The ASR only displays what it heard.

Limits: speech from half to about double the speed of a sample is matchable; other people's voices may need their own samples.

## Not done
Instrumented/integration tests on Android, RAM / battery / latency / thermal measurements, ARM32 testing,
APK size check (the ASR model alone is about 135 MB), trained detector, real-speaker dataset.

## Test
`scripts/test_core.sh` (needs a JDK and a Gradle install; set `GRADLE_LIB`), or `./gradlew :core:test`.
Evaluation and training: `training/README.md`. Models and licences: `docs/MODELS.md`.

## Layout
`core/` engine (pure Kotlin) · `app/` Android · `training/` · `scripts/` · `docs/`
