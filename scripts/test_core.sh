#!/usr/bin/env bash
# يترجم ويختبر محرك العدّ بدون Android SDK. يحتاج JDK وتوزيعة Gradle (GRADLE_LIB).
set -euo pipefail
cd "$(dirname "$0")/.."
L="${GRADLE_LIB:-/opt/gradle/lib}"
J() { ls "$L"/$1-[0-9]*.jar | head -1; }
CP="$(J kotlin-compiler-embeddable):$(J kotlin-stdlib):$(J kotlin-script-runtime):$(J kotlin-reflect):$(J kotlin-daemon-embeddable):$(J trove4j):$(J annotations):$(J kotlinx-coroutines-core-jvm)"
RT="$(J kotlin-stdlib):$(J junit):$(J hamcrest-core)"
OUT=build/core-test; rm -rf "$OUT"; mkdir -p "$OUT"
java -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -cp "$RT" -d "$OUT" core/src
java -cp "$OUT:$RT" org.junit.runner.JUnitCore com.smarttasbeeh.core.CoreTest
