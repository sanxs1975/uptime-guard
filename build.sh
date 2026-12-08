#!/bin/bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"

if [[ -z "${JAVA_HOME:-}" ]]; then
  if [[ -d "/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home" ]]; then
    export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
  elif [[ -d "/usr/local/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home" ]]; then
    export JAVA_HOME="/usr/local/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
  fi
fi
if [[ -n "${JAVA_HOME:-}" ]]; then
  export PATH="$JAVA_HOME/bin:$PATH"
fi

SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
BUILD_TOOLS="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"

AAPT2="$BUILD_TOOLS/aapt2"
D8="$BUILD_TOOLS/d8"
ZIPALIGN="$BUILD_TOOLS/zipalign"
APKSIGNER="$BUILD_TOOLS/apksigner"

BUILD="$ROOT/build"
DIST="$ROOT/dist"
rm -rf "$BUILD"
mkdir -p "$BUILD/res_flat" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex" "$DIST"

# 1. 编译资源
"$AAPT2" compile --dir "$ROOT/res" -o "$BUILD/res_flat/"

# 2. 链接资源并生成 R.java 与未对齐 APK
"$AAPT2" link \
  -o "$BUILD/app.unaligned.apk" \
  -I "$PLATFORM" \
  --manifest "$ROOT/AndroidManifest.xml" \
  --java "$BUILD/gen" \
  --auto-add-overlay \
  "$BUILD"/res_flat/*.flat

# 3. 编译 Java 源码
javac --release 8 \
  -classpath "$PLATFORM" \
  -d "$BUILD/classes" \
  "$BUILD/gen/com/sanx/uptimeguard/R.java" \
  "$ROOT"/src/com/sanx/uptimeguard/*.java

# 4. 转换为 DEX
"$D8" --min-api 26 --lib "$PLATFORM" --output "$BUILD/dex" "$BUILD"/classes/com/sanx/uptimeguard/*.class

# 5. 将 classes.dex 打包进 APK
(cd "$BUILD/dex" && zip -q "$BUILD/app.unaligned.apk" classes.dex)

# 6. Zipalign 对齐
"$ZIPALIGN" -f 4 "$BUILD/app.unaligned.apk" "$BUILD/app.aligned.apk"

# 7. 生成或复用调试签名密钥
KEYSTORE="$ROOT/debug.keystore"
if [[ ! -f "$KEYSTORE" ]]; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass android \
    -alias androiddebugkey \
    -keypass android \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi

# 8. APK 签名
"$APKSIGNER" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:android \
  --ks-key-alias androiddebugkey \
  --key-pass pass:android \
  --out "$DIST/uptime-guard.apk" \
  "$BUILD/app.aligned.apk"

ls -lh "$DIST/uptime-guard.apk"
VERSION_NAME="$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' "$ROOT/AndroidManifest.xml" | head -n 1)"
VERSION_CODE="$(sed -n 's/.*android:versionCode="\([^"]*\)".*/\1/p' "$ROOT/AndroidManifest.xml" | head -n 1)"
echo "Built uptime-guard v${VERSION_NAME} (versionCode=${VERSION_CODE})"
