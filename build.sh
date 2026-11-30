#!/usr/bin/env bash
# 纯命令行构建 APK（aapt2 + javac + d8 + apksigner，无需 Gradle），含 Vosk 原生库与离线模型
set -euo pipefail
cd "$(dirname "$0")"

export JAVA_HOME=${JAVA_HOME:-/home/user/jdk11}
SDK=${ANDROID_SDK_ROOT:-$HOME/android-sdk}
BT="$SDK/build-tools/33.0.2"
PLATFORM="$SDK/platforms/android-33/android.jar"
PATH="$JAVA_HOME/bin:$BT:$PATH"

VERSION_CODE=26
VERSION_NAME=1.5.8
APK_NAME="开口说英语-v1.5.8.apk"

OUT=build
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "① 编译资源"
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"

echo "② 链接资源 + 生成 R.java（含 assets）"
"$BT/aapt2" link \
  -o "$OUT/base.apk" \
  -I "$PLATFORM" \
  --manifest AndroidManifest.xml \
  --auto-add-overlay \
  -R "$OUT/res.zip" \
  -A assets \
  --java "$OUT/gen" \
  --min-sdk-version 23 \
  --target-sdk-version 33 \
  --version-code "$VERSION_CODE" \
  --version-name "$VERSION_NAME"

echo "③ javac 编译"
javac -source 8 -target 8 -bootclasspath "$PLATFORM:$BT/core-lambda-stubs.jar" \
  -encoding UTF-8 -nowarn \
  -cp "lib/vosk.jar:lib/jna.jar" \
  -d "$OUT/classes" \
  java/com/talkid/app/*.java "$OUT/gen/com/talkid/app/R.java"

echo "④ d8 转 dex"
"$BT/d8" --release --min-api 23 --lib "$PLATFORM" \
  --output "$OUT/dex" "$OUT"/classes/com/talkid/app/*.class lib/vosk.jar lib/jna.jar

echo "⑤ 打包 dex + 原生库"
cd "$OUT/dex" && zip -q "$OLDPWD/$OUT/base.apk" classes.dex && cd "$OLDPWD"
mkdir -p "$OUT/lib"
for abi in x86 x86_64 arm64-v8a armeabi-v7a; do
  mkdir -p "$OUT/lib/$abi"
  cp "lib/$abi/libvosk.so" "$OUT/lib/$abi/"
  cp "lib/$abi/libjnidispatch.so" "$OUT/lib/$abi/"
done
cd "$OUT" && zip -q -r base.apk lib && cd "$OLDPWD"

echo "⑥ 对齐 + 签名"
"$BT/zipalign" -f -p 4 "$OUT/base.apk" "$OUT/aligned.apk"
if [ ! -f keystore.jks ]; then
  keytool -genkeypair -keystore keystore.jks -alias talkid -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass talkid2026 -keypass talkid2026 \
    -dname "CN=TalkId, OU=Personal, O=TalkId, L=Zibo, ST=Shandong, C=CN" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks keystore.jks --ks-pass pass:talkid2026 --key-pass pass:talkid2026 \
  --v1-signing-enabled true --v2-signing-enabled true \
  --out "$APK_NAME" "$OUT/aligned.apk"

echo "⑦ 校验"
"$BT/apksigner" verify --print-certs "$APK_NAME" | head -4
"$BT/aapt2" dump badging "$APK_NAME" | head -3
ls -lh "$APK_NAME"
echo "✅ 完成：$(pwd)/$APK_NAME"
