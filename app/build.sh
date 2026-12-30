#!/usr/bin/env bash
# Build script puro con Android SDK (aapt2 + aidl + javac + d8 + zipalign + apksigner)
# Cero dependencias de Gradle/Maven externas — compila en pocos segundos.
set -euo pipefail

APP_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SDK="${ANDROID_HOME:-/opt/android-sdk}"
BT="${SDK}/build-tools/35.0.0"
PLATFORM="${SDK}/platforms/android-35/android.jar"

if [ ! -f "$PLATFORM" ]; then
    echo "[ERROR] No se encontró android.jar en $PLATFORM" >&2
    exit 1
fi

BUILD="$APP_DIR/build"
GEN="$BUILD/gen"
OBJ="$BUILD/obj"
DEX="$BUILD/dex"
OUT_APK="$BUILD/G15Apex-v1.0.0.apk"
KEYSTORE="${KEYSTORE_PATH:-$BUILD/debug.keystore}"

rm -rf "$BUILD"
mkdir -p "$GEN" "$OBJ" "$DEX"

echo "[1/7] Compilando recursos con aapt2..."
"$BT/aapt2" compile --dir "$APP_DIR/res" -o "$BUILD/res.zip"

echo "[2/7] Enlazando recursos y AndroidManifest.xml..."
"$BT/aapt2" link \
    -o "$BUILD/unsigned.apk" \
    -I "$PLATFORM" \
    --manifest "$APP_DIR/AndroidManifest.xml" \
    --java "$GEN" \
    --auto-add-overlay \
    "$BUILD/res.zip"

echo "[3/7] Generando stubs Java desde AIDL (Shizuku v13)..."
FW_AIDL="${SDK}/platforms/android-35/framework.aidl"
for aidl_file in "$APP_DIR"/src/moe/shizuku/server/*.aidl; do
    "$BT/aidl" -p"$FW_AIDL" -I"$APP_DIR/src" -o"$GEN" "$aidl_file"
done

echo "[4/7] Compilando código fuente Java (target Java 11 bytecode para Android 10-15)..."
find "$APP_DIR/src" "$GEN" -name '*.java' > "$BUILD/sources.txt"
javac -source 11 -target 11 \
    -cp "$PLATFORM" \
    -d "$OBJ" \
    @"$BUILD/sources.txt"

echo "[5/7] Convirtiendo bytecode a DEX con d8..."
find "$OBJ" -name '*.class' > "$BUILD/classes.txt"
"$BT/d8" \
    --lib "$PLATFORM" \
    --min-api 29 \
    --output "$DEX" \
    $(cat "$BUILD/classes.txt")

echo "[6/7] Empaquetando classes.dex y alineando con zipalign..."
cp "$BUILD/unsigned.apk" "$BUILD/with_dex.apk"
zip -q -j "$BUILD/with_dex.apk" "$DEX"/classes*.dex
"$BT/zipalign" -f 4 "$BUILD/with_dex.apk" "$BUILD/aligned.apk"

echo "[7/7] Firmando APK (v1 + v2 + v3) con apksigner..."
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -v \
        -keystore "$KEYSTORE" \
        -alias g15apex \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -storepass android -keypass android \
        -dname "CN=G15 Apex, O=OpenSource, C=DO" >/dev/null 2>&1
fi

"$BT/apksigner" sign \
    --v1-signing-enabled true \
    --v2-signing-enabled true \
    --v3-signing-enabled true \
    --ks "$KEYSTORE" \
    --ks-key-alias g15apex \
    --ks-pass pass:android \
    --key-pass pass:android \
    --out "$OUT_APK" \
    "$BUILD/aligned.apk"

"$BT/apksigner" verify --verbose "$OUT_APK" | head -n 10
ls -lh "$OUT_APK"
echo "[OK] APK compilada y verificada: $OUT_APK"
