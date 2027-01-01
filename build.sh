#!/usr/bin/env bash
# Build ApkLab.apk without Gradle, using Android build-tools directly.
# Requirements: JDK 17, Android SDK platforms;android-34 + build-tools;34.0.0
# Signing key: apklab-release.p12 + signing.properties in this folder
# (kept out of the source zip; back them up to sign future updates).
set -euo pipefail
cd "$(dirname "$0")"
# Usage: ./build.sh [--offline] [output.apk]
# --offline: no network at all; libraries must already be in libs/
# (run ./fetch-deps.sh once online first).
OFFLINE=""
ARGS=()
for a in "$@"; do
  if [ "$a" = "--offline" ]; then OFFLINE="--offline"; else ARGS+=("$a"); fi
done
set -- "${ARGS[@]:-}"

if [ -z "${ANDROID_HOME:-}" ]; then
  if [ -d "$HOME/workspace/android-toolchain/sdk" ]; then
    ANDROID_HOME="$HOME/workspace/android-toolchain/sdk"
  else
    ANDROID_HOME=/opt/android-sdk
  fi
fi
if [ -x "$HOME/workspace/android-toolchain/jdk/bin/java" ]; then
  export JAVA_HOME="$HOME/workspace/android-toolchain/jdk"
  export PATH="$JAVA_HOME/bin:$PATH"
fi
BT="$ANDROID_HOME/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
OUT="${1:-$HOME/workspace/your_files/apklab/ApkLab-v2.2.apk}"
VERSION_CODE="${VERSION_CODE:-14}"
VERSION_NAME="${VERSION_NAME:-2.2.1}"

echo "==> Checking libraries (fetch-deps; cached = no download)"
./fetch-deps.sh $OFFLINE

mkdir -p build/classes build/gen build/dex "$(dirname "$OUT")"
rm -rf build/classes build/dex
mkdir -p build/classes build/dex

echo "==> Dexing D8 tool into assets (on-device builder)"
mkdir -p assets
"$BT/d8" --min-api 26 --output assets/d8-dex.zip libs/r8-8.7.18.jar

echo "==> Compiling resources"
"$BT/aapt2" compile --dir res -o build/res.zip

echo "==> Linking APK"
ASSETS_ARG=""
if [ -d assets ]; then ASSETS_ARG="-A assets"; fi
"$BT/aapt2" link -o build/unsigned.apk \
  -I "$ANDROID_JAR" $ASSETS_ARG \
  --manifest AndroidManifest.xml \
  --java build/gen \
  --min-sdk-version 26 \
  --target-sdk-version 34 \
  --version-code "$VERSION_CODE" \
  --version-name "$VERSION_NAME" \
  build/res.zip

echo "==> Compiling Java"
find src build/gen -name '*.java' > build/sources.txt
javac -encoding UTF-8 -source 8 -target 8 \
  -classpath "$ANDROID_JAR:libs/apksig-8.7.3.jar:libs/mediapipe-tasks-genai-0.10.35.jar:libs/guava-27.0.1-android.jar:libs/protobuf-javalite-4.26.1.jar:libs/smali-2.5.2.jar:libs/baksmali-2.5.2.jar:libs/dexlib2-2.5.2.jar:libs/util-2.5.2.jar:libs/antlr-runtime-3.5.2.jar:libs/jcommander-1.64.jar" \
  -d build/classes @build/sources.txt

echo "==> Dexing (app + apksig + MediaPipe + smali/baksmali/dexlib2)"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output build/dex \
  $(find build/classes -name '*.class') \
  libs/apksig-8.7.3.jar \
  libs/mediapipe-tasks-genai-0.10.35.jar \
  libs/guava-27.0.1-android.jar \
  libs/protobuf-javalite-4.26.1.jar \
  libs/smali-2.5.2.jar \
  libs/baksmali-2.5.2.jar \
  libs/dexlib2-2.5.2.jar \
  libs/util-2.5.2.jar \
  libs/antlr-runtime-3.5.2.jar \
  libs/jcommander-1.64.jar

echo "==> Adding dex files + native LLM engine (arm64-v8a)"
python3 - <<'PY'
import zipfile, shutil, glob, os
shutil.copy('build/unsigned.apk', 'build/with-dex.apk')
with zipfile.ZipFile('build/with-dex.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    for dex in sorted(glob.glob('build/dex/classes*.dex')):
        z.write(dex, os.path.basename(dex))
    # MediaPipe LLM inference engine; model itself is downloaded manually
    # by the user in-app and is NOT bundled.
    z.write('libs/jni/arm64-v8a/libllm_inference_engine_jni.so',
            'lib/arm64-v8a/libllm_inference_engine_jni.so')
    # aapt2 arm64 as a native lib: the only place Android lets an app
    # execute a bundled binary from (nativeLibraryDir).
    z.write('libs/jni/arm64-v8a/libaapt2.so',
            'lib/arm64-v8a/libaapt2.so')
PY

echo "==> Aligning"
"$BT/zipalign" -f 4 build/with-dex.apk build/aligned.apk

if [ ! -f signing.properties ]; then
  echo "==> Generating signing password (signing.properties, keep private)"
  python3 - <<'PY'
import secrets
with open('signing.properties', 'w') as f:
    f.write('storepass=' + secrets.token_urlsafe(24) + '\n')
    f.write('alias=apklab\n')
PY
  chmod 600 signing.properties
fi
STOREPASS=$(grep '^storepass=' signing.properties | cut -d= -f2-)
ALIAS=$(grep '^alias=' signing.properties | cut -d= -f2-)

if [ ! -f apklab-release.p12 ]; then
  echo "==> Generating release keystore"
  keytool -genkeypair -keystore apklab-release.p12 -storetype PKCS12 \
    -storepass "$STOREPASS" -keypass "$STOREPASS" -alias "$ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=APK Lab,O=defha,C=YE"
  chmod 600 apklab-release.p12
fi

echo "==> Signing"
"$BT/apksigner" sign --ks apklab-release.p12 \
  --ks-pass "pass:$STOREPASS" --key-pass "pass:$STOREPASS" \
  --ks-key-alias "$ALIAS" \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --v4-signing-enabled false \
  --out "$OUT" build/aligned.apk

"$BT/apksigner" verify --verbose "$OUT"
echo "APK ready: $OUT"
ls -lh "$OUT"
