#!/usr/bin/env bash
# fetch-deps — one command downloads every large library/package once,
# verifies SHA-256, and keeps them in libs/ (persistent, outside build
# output, never deleted by cleaning). Re-running downloads nothing that
# is already present and valid. Interrupted downloads resume.
# After this succeeds once online, ./build.sh --offline builds fully
# offline any time.
set -uo pipefail
cd "$(dirname "$0")"
OFFLINE=0
[ "${1:-}" = "--offline" ] && OFFLINE=1
mkdir -p libs libs/jni/arm64-v8a
FAIL=0

err() { echo "خطأ: فشل تجهيز الحزمة «$1». $2" >&2; FAIL=1; }

fetch() { # name file url sha256
  local name="$1" file="$2" url="$3" sha="$4"
  if [ -f "$file" ] && echo "$sha  $file" | sha256sum -c - >/dev/null 2>&1; then
    echo "موجودة وسليمة: $name"; return
  fi
  if [ "$OFFLINE" = 1 ]; then
    err "$name" "غير موجودة محليًا والوضع أوفلاين. شغّل ./fetch-deps.sh مرة واحدة بالنت، وبعدها البناء أوفلاين دائمًا."
    return
  fi
  echo "تنزيل: $name (يستأنف لو انقطع)"
  # -C - resumes a partial .tmp; keep it on failure for the next run.
  if ! curl -fsSL --retry 3 -C - -o "$file.tmp" "$url"; then
    err "$name" "انقطع التنزيل من $url — أعد تشغيل ./fetch-deps.sh وسيستأنف من حيث وقف."
    return
  fi
  if ! echo "$sha  $file.tmp" | sha256sum -c - >/dev/null 2>&1; then
    rm -f "$file.tmp"
    err "$name" "بصمة SHA-256 غير مطابقة، حُذف الملف الفاسد. أعد تشغيل ./fetch-deps.sh لتنزيل نظيف."
    return
  fi
  mv "$file.tmp" "$file"
  echo "تم وتحققت البصمة: $name"
}

GM=https://dl.google.com/dl/android/maven2
MC=https://repo1.maven.org/maven2

fetch "apksig 8.7.3" libs/apksig-8.7.3.jar \
  "$GM/com/android/tools/build/apksig/8.7.3/apksig-8.7.3.jar" \
  c070ed1394629d74641aa0906f60b2ffa1ee77e6366a1f93437f59717b1aeb89
fetch "guava 27.0.1-android" libs/guava-27.0.1-android.jar \
  "$MC/com/google/guava/guava/27.0.1-android/guava-27.0.1-android.jar" \
  caf0955aed29a1e6d149f85cfb625a89161b5cf88e0e246552b7ffa358204e28
fetch "protobuf-javalite 4.26.1" libs/protobuf-javalite-4.26.1.jar \
  "$MC/com/google/protobuf/protobuf-javalite/4.26.1/protobuf-javalite-4.26.1.jar" \
  ae83d2b063988c4565462845269472ddc817117506b6e467a2c3222c96636829
fetch "smali 2.5.2" libs/smali-2.5.2.jar \
  "$MC/org/smali/smali/2.5.2/smali-2.5.2.jar" \
  136c5c4653d6531bd7b6f10f35f8691cb96432e727d30b4d5579826ee01e9419
fetch "baksmali 2.5.2" libs/baksmali-2.5.2.jar \
  "$MC/org/smali/baksmali/2.5.2/baksmali-2.5.2.jar" \
  1ed236266d7dc4907aade0b19a34f77efac25342b63c8ace52e579039941b389
fetch "dexlib2 2.5.2" libs/dexlib2-2.5.2.jar \
  "$MC/org/smali/dexlib2/2.5.2/dexlib2-2.5.2.jar" \
  5a5c8982d8bd7d6e3bb1a0713049e3c78b719ec32b20f6b619885cec30a0dd61
fetch "smali-util 2.5.2" libs/util-2.5.2.jar \
  "$MC/org/smali/util/2.5.2/util-2.5.2.jar" \
  4f580a9cff3ebb83cb3fd20bec88e37e4f183796ca652732992611620282daea
fetch "antlr-runtime 3.5.2" libs/antlr-runtime-3.5.2.jar \
  "$MC/org/antlr/antlr-runtime/3.5.2/antlr-runtime-3.5.2.jar" \
  ce3fc8ecb10f39e9a3cddcbb2ce350d272d9cd3d0b1e18e6fe73c3b9389c8734
fetch "jcommander 1.64" libs/jcommander-1.64.jar \
  "$MC/com/beust/jcommander/1.64/jcommander-1.64.jar" \
  156be736199c990321d9ff77090b199629cfc9865e2d6c13f7cd291bb1641817

# MediaPipe Tasks GenAI ships as an AAR; extract its jar and arm64 engine.
MP_JAR=libs/mediapipe-tasks-genai-0.10.35.jar
MP_SO=libs/jni/arm64-v8a/libllm_inference_engine_jni.so
if [ -f "$MP_JAR" ] && [ -f "$MP_SO" ] && \
   echo "e07161692b2abda9b3d34b8a656c33571c01bb4a08c34a8dea430882064f0360  $MP_JAR" | sha256sum -c - >/dev/null 2>&1 && \
   echo "6fdf70c5ac70a8182fbffd000e00f58ab9d5d2362f1f535657327432b684ea0f  $MP_SO" | sha256sum -c - >/dev/null 2>&1; then
  echo "موجودة وسليمة: MediaPipe tasks-genai 0.10.35"
elif [ "$OFFLINE" = 1 ]; then
  err "MediaPipe tasks-genai 0.10.35" "غير موجودة محليًا والوضع أوفلاين. شغّل ./fetch-deps.sh مرة واحدة بالنت."
else
  echo "تنزيل: MediaPipe tasks-genai 0.10.35 (يستأنف لو انقطع)"
  if curl -fsSL --retry 3 -C - -o libs/tasks-genai-0.10.35.aar.tmp \
      "$GM/com/google/mediapipe/tasks-genai/0.10.35/tasks-genai-0.10.35.aar" && \
     python3 - <<'PY'
import zipfile, hashlib, os, sys
try:
    z = zipfile.ZipFile('libs/tasks-genai-0.10.35.aar.tmp')
    jobs = [('classes.jar', 'libs/mediapipe-tasks-genai-0.10.35.jar',
             'e07161692b2abda9b3d34b8a656c33571c01bb4a08c34a8dea430882064f0360'),
            ('jni/arm64-v8a/libllm_inference_engine_jni.so',
             'libs/jni/arm64-v8a/libllm_inference_engine_jni.so',
             '6fdf70c5ac70a8182fbffd000e00f58ab9d5d2362f1f535657327432b684ea0f')]
    for name, out, sha in jobs:
        data = z.read(name)
        assert hashlib.sha256(data).hexdigest() == sha, name
        os.makedirs(os.path.dirname(out), exist_ok=True)
        open(out, 'wb').write(data)
except Exception as e:
    print('extract failed:', e, file=sys.stderr); sys.exit(1)
PY
  then
    rm -f libs/tasks-genai-0.10.35.aar.tmp
    echo "تم وتحققت البصمة: MediaPipe tasks-genai 0.10.35"
  else
    err "MediaPipe tasks-genai 0.10.35" "فشل التنزيل أو فك الحزمة أو البصمة. أعد تشغيل ./fetch-deps.sh وسيستأنف/يعيد نظيفًا."
  fi
fi

# On-device build tools: aapt2 arm64 (bundled as native lib so Android
# lets the app execute it) + R8/D8 jar (dexed at build time into assets).
fetch "aapt2 arm64-v8a (ReVanced/AOSP)" libs/jni/arm64-v8a/libaapt2.so \
  "https://github.com/ReVanced/aapt2/releases/download/v1.1.0/aapt2-arm64-v8a" \
  7e5ae2e1f62fc24cab14072555ffd0a1a7e1ce27e82cc1008967b835b6d8df5b
fetch "R8/D8 8.7.18" libs/r8-8.7.18.jar \
  "$GM/com/android/tools/r8/8.7.18/r8-8.7.18.jar" \
  58366f77067207c39a17d469de7b05701d2877212a9c55201bcb0af43e59e903

if [ "$FAIL" != 0 ]; then
  echo "لم تكتمل كل الحزم — أصلح السبب أعلاه ثم أعد ./fetch-deps.sh (الموجود السليم لن يُعاد تنزيله)." >&2
  exit 1
fi
echo "كل الحزم موجودة محليًا وبصماتها سليمة. البناء الآن أوفلاين: ./build.sh --offline"
