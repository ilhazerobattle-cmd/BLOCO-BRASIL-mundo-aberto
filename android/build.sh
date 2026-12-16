#!/bin/bash
# Compila o BLOCO BRASIL sem Gradle: aapt2 + javac + d8 + zipalign + apksigner
# Local: usa ~/workspace/.android-toolchain. No GitHub Actions: usa ANDROID_HOME/JAVA_HOME.
set -e
cd "$(dirname "$0")"

TOOLCHAIN="$HOME/workspace/.android-toolchain"
if [ -d "$TOOLCHAIN/sdk" ]; then
  export JAVA_HOME="${JAVA_HOME:-$TOOLCHAIN/jdk}"
  SDK="$TOOLCHAIN/sdk"
else
  SDK="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
fi
export PATH="${JAVA_HOME:+$JAVA_HOME/bin:}$PATH"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
OUT_DIR="${OUT_DIR:-../../files}"
KS_FILE="${KS_FILE:-blocobrasil.keystore}"
if [ -f .ks-pass ]; then
  KS_PASS="$(cat .ks-pass)"
else
  KS_PASS="${KS_PASS:-blocobrasil-debug}"
fi
mkdir -p build/gen build/classes build/dex "$OUT_DIR"

echo "== recursos + assets (jogo) =="
"$BT/aapt2" compile --dir res -o build/compiled.zip
"$BT/aapt2" link -o build/unsigned.apk \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  -A assets \
  --java build/gen \
  build/compiled.zip

echo "== java =="
find src build/gen -name "*.java" > build/sources.txt
# -classpath (nao -bootclasspath) para o javac aceitar lambdas; o d8 converte pro Android
javac -classpath "$ANDROID_JAR" \
  -source 8 -target 8 -encoding UTF-8 \
  -d build/classes @build/sources.txt

echo "== dex =="
"$BT/d8" --lib "$ANDROID_JAR" --min-api 29 \
  --output build/dex $(find build/classes -name "*.class")
cd build/dex && zip -q ../unsigned.apk classes.dex && cd ../..

echo "== assinar =="
if [ ! -f "$KS_FILE" ]; then
  keytool -genkeypair -keystore "$KS_FILE" \
    -alias blocobrasil -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=BLOCO BRASIL, O=Gilberto, C=BR"
fi
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --v2-signing-enabled true --v3-signing-enabled true \
  --ks "$KS_FILE" \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out "$OUT_DIR/BlocoBrasil.apk" build/aligned.apk

echo "== verificar =="
"$BT/apksigner" verify --verbose "$OUT_DIR/BlocoBrasil.apk" | head -3
"$BT/aapt2" dump badging "$OUT_DIR/BlocoBrasil.apk" | head -5
ls -la "$OUT_DIR/BlocoBrasil.apk"
echo "APK PRONTO"
