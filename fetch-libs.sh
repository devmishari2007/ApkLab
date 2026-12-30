#!/usr/bin/env bash
# Download every third-party library from its official repository
# (Google Maven / Maven Central) and verify its pinned SHA-256.
# Nothing binary is committed to this repository; see
# THIRD-PARTY-NOTICES.txt for sources and licenses.
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p libs libs/jni/arm64-v8a

fetch() { # file url sha256
  if [ -f "$1" ] && echo "$3  $1" | sha256sum -c - >/dev/null 2>&1; then
    echo "ok (cached): $1"; return
  fi
  echo "downloading: $1"
  curl -fsSL --retry 3 -o "$1.tmp" "$2"
  echo "$3  $1.tmp" | sha256sum -c -
  mv "$1.tmp" "$1"
}

GM=https://dl.google.com/dl/android/maven2
MC=https://repo1.maven.org/maven2

fetch libs/apksig-8.7.3.jar \
  "$GM/com/android/tools/build/apksig/8.7.3/apksig-8.7.3.jar" \
  c070ed1394629d74641aa0906f60b2ffa1ee77e6366a1f93437f59717b1aeb89
fetch libs/guava-27.0.1-android.jar \
  "$MC/com/google/guava/guava/27.0.1-android/guava-27.0.1-android.jar" \
  caf0955aed29a1e6d149f85cfb625a89161b5cf88e0e246552b7ffa358204e28
fetch libs/protobuf-javalite-4.26.1.jar \
  "$MC/com/google/protobuf/protobuf-javalite/4.26.1/protobuf-javalite-4.26.1.jar" \
  ae83d2b063988c4565462845269472ddc817117506b6e467a2c3222c96636829
fetch libs/smali-2.5.2.jar \
  "$MC/org/smali/smali/2.5.2/smali-2.5.2.jar" \
  136c5c4653d6531bd7b6f10f35f8691cb96432e727d30b4d5579826ee01e9419
fetch libs/baksmali-2.5.2.jar \
  "$MC/org/smali/baksmali/2.5.2/baksmali-2.5.2.jar" \
  1ed236266d7dc4907aade0b19a34f77efac25342b63c8ace52e579039941b389
fetch libs/dexlib2-2.5.2.jar \
  "$MC/org/smali/dexlib2/2.5.2/dexlib2-2.5.2.jar" \
  5a5c8982d8bd7d6e3bb1a0713049e3c78b719ec32b20f6b619885cec30a0dd61
fetch libs/util-2.5.2.jar \
  "$MC/org/smali/util/2.5.2/util-2.5.2.jar" \
  4f580a9cff3ebb83cb3fd20bec88e37e4f183796ca652732992611620282daea
fetch libs/antlr-runtime-3.5.2.jar \
  "$MC/org/antlr/antlr-runtime/3.5.2/antlr-runtime-3.5.2.jar" \
  ce3fc8ecb10f39e9a3cddcbb2ce350d272d9cd3d0b1e18e6fe73c3b9389c8734
fetch libs/jcommander-1.64.jar \
  "$MC/com/beust/jcommander/1.64/jcommander-1.64.jar" \
  156be736199c990321d9ff77090b199629cfc9865e2d6c13f7cd291bb1641817

# MediaPipe Tasks GenAI ships as an AAR; extract its jar and arm64 engine.
if [ -f libs/mediapipe-tasks-genai-0.10.35.jar ] && \
   [ -f libs/jni/arm64-v8a/libllm_inference_engine_jni.so ] && \
   echo "e07161692b2abda9b3d34b8a656c33571c01bb4a08c34a8dea430882064f0360  libs/mediapipe-tasks-genai-0.10.35.jar" | sha256sum -c - >/dev/null 2>&1 && \
   echo "6fdf70c5ac70a8182fbffd000e00f58ab9d5d2362f1f535657327432b684ea0f  libs/jni/arm64-v8a/libllm_inference_engine_jni.so" | sha256sum -c - >/dev/null 2>&1; then
  echo "ok (cached): MediaPipe 0.10.35"
else
  echo "downloading: MediaPipe tasks-genai 0.10.35 AAR"
  curl -fsSL --retry 3 -o libs/tasks-genai-0.10.35.aar.tmp \
    "$GM/com/google/mediapipe/tasks-genai/0.10.35/tasks-genai-0.10.35.aar"
  python3 - <<'PY'
import zipfile, hashlib, os
z = zipfile.ZipFile('libs/tasks-genai-0.10.35.aar.tmp')
jobs = [('classes.jar', 'libs/mediapipe-tasks-genai-0.10.35.jar',
         'e07161692b2abda9b3d34b8a656c33571c01bb4a08c34a8dea430882064f0360'),
        ('jni/arm64-v8a/libllm_inference_engine_jni.so',
         'libs/jni/arm64-v8a/libllm_inference_engine_jni.so',
         '6fdf70c5ac70a8182fbffd000e00f58ab9d5d2362f1f535657327432b684ea0f')]
for name, out, sha in jobs:
    data = z.read(name)
    digest = hashlib.sha256(data).hexdigest()
    assert digest == sha, (name, digest)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    open(out, 'wb').write(data)
    print('ok:', out)
PY
  rm -f libs/tasks-genai-0.10.35.aar.tmp
fi
echo "All libraries present and verified."
