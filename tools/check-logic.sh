#!/bin/bash
# Use the Kotlin compiler already installed by the offline Android build.
set -eo pipefail
cd "$(dirname "$0")/.."
C=app/src/main/java/com/ikuka/tide/content
D="${TMPDIR:-/tmp}"
base="$GRADLE_USER_HOME/caches/modules-2/files-2.1"
cpj=$(find "$base/org.jetbrains.kotlin" "$base/org.jetbrains.intellij.deps" "$base/org.jetbrains.kotlinx/kotlinx-coroutines-core-jvm" "$base/org.jetbrains/annotations" -name '*.jar'|grep -E '(kotlin-(compiler-embeddable|stdlib|script-runtime|daemon-embeddable)/2.1.20/|kotlin-reflect/|trove4j|coroutines-core-jvm|annotations/)'|paste -sd: -)
java -cp "$cpj" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -cp "$cpj" "$C/Gestures.kt" "$C/Rhythm.kt" "$C/Swim.kt" "$C/Boundaries.kt" "$C/Skin.kt" "$C/Expression.kt" "$C/Visits.kt" "$C/Life.kt" "$C/Growth.kt" "$C/Pet.kt" tools/SwimTest.kt tools/verify/*.kt -d "$D/anythingpets-verify.jar"
for check in ProgressKt SwimTestKt WalkKt CommandsKt CustomKt OrdersKt InitiativeKt ReturnKt HeightKt CollisionKt; do
  java -cp "$D/anythingpets-verify.jar:$cpj" com.ikuka.tide.content.$check
done
