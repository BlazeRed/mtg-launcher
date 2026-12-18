#!/usr/bin/env bash
# Build a signed debug APK without Gradle: aapt2 -> kotlinc -> javac -> R8 -> zipalign -> apksigner.
# Usage: ./build.sh            build build/mtg-launcher-<versionName>.apk
#        ./build.sh install    build and install on the connected device (adb)
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BT="$SDK/build-tools/36.1.0"
JAR="$SDK/platforms/android-36/android.jar"   # compile-only; code must stick to API <= 23
# Kotlin compiler, installed outside the repo. Version fixed: change it here on purpose only.
KOTLIN_VERSION=2.5.0
KOTLIN_HOME="${KOTLIN_HOME:-$HOME/.local/kotlinc}"
STDLIB="$KOTLIN_HOME/lib/kotlin-stdlib.jar"
grep -qE "^$KOTLIN_VERSION(-|\$)" "$KOTLIN_HOME/build.txt" 2>/dev/null \
    || { echo "need kotlinc $KOTLIN_VERSION in $KOTLIN_HOME (set KOTLIN_HOME)"; exit 1; }
OUT=build
VERSION=$(sed -n 's/.*versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml)
APK="$OUT/mtg-launcher-$VERSION.apk"

rm -rf "$OUT" && mkdir -p "$OUT/classes" "$OUT/test"

# Target 34: installable on Android 15+ (needs >= 24). Not 35/36: they force edge-to-edge and
# predictive Back (onBackPressed no longer called on 16), which would break the kiosk.
# Only resource: the launcher icon (res/mipmap-*, rendered from docs/mascot.svg).
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/unsigned.apk" -I "$JAR" --manifest AndroidManifest.xml \
    --min-sdk-version 23 --target-sdk-version 34 --proguard "$OUT/aapt.pro" "$OUT/res.zip"

# kotlinc first (reads the .java files too, to resolve them), then javac with the Kotlin classes.
"$KOTLIN_HOME/bin/kotlinc" -no-jdk -jvm-target 1.8 -classpath "$JAR" -d "$OUT/classes" \
    $(find src -name '*.kt' -o -name '*.java')

# javac may write some classes even when it fails: its exit status decides, not the output folder.
javac_ok=0
javac -nowarn -source 8 -target 8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" \
    -classpath "$OUT/classes:$STDLIB" -d "$OUT/classes" $(find src -name '*.java') > "$OUT/javac.log" 2>&1 || javac_ok=$?
grep -v 'bootstrap classpath' "$OUT/javac.log" || true
[ "$javac_ok" -eq 0 ] || { echo "javac failed"; exit 1; }

# Rules self-check on the plain JVM: stops the build if a game rule breaks.
javac -nowarn -source 8 -target 8 -cp "$OUT/classes:$STDLIB" -d "$OUT/test" test/GameStateCheck.java 2>&1 \
    | grep -v 'bootstrap classpath' || true
java -cp "$OUT/test:$OUT/classes:$STDLIB" GameStateCheck

# R8 shrinks, no obfuscation (readable stack traces). Keep rules for manifest classes: aapt2.
echo '-dontobfuscate' > "$OUT/r8.pro"
java -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --min-api 23 --lib "$JAR" \
    --pg-conf "$OUT/aapt.pro" --pg-conf "$OUT/r8.pro" --output "$OUT" \
    --classpath "$KOTLIN_HOME/lib/annotations-13.0.jar" "$STDLIB" $(find "$OUT/classes" -name '*.class')
(cd "$OUT" && zip -q unsigned.apk classes.dex)

"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android \
    -keypass android -alias debug -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=MTG Launcher Debug" >/dev/null 2>&1
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android \
    --out "$APK" "$OUT/aligned.apk"

echo "OK: $APK"
[ "${1:-}" = install ] && adb install -r "$APK"
exit 0
