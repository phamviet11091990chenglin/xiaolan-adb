#!/bin/sh
# 小蓝ADB 构建脚本
# 依赖：JDK、Android SDK 的 aapt2 / d8 / apksigner、android.jar (API 31+)、Node.js
set -e
ROOT=$(cd "$(dirname "$0")" && pwd)
cd "$ROOT"

# ---- 1. 工具链 ----
# 普通 Linux / macOS：直接使用 PATH 中的 aapt2、java、javac、jar、keytool、d8、apksigner。
# Android / Termux：设置 TOOLCHAIN_ROOT=<termux-prefix> 后通过 /system/bin/linker64 调用。
if [ -n "${TOOLCHAIN_ROOT:-}" ]; then
  TC="$TOOLCHAIN_ROOT"
  JH="$TC/lib/jvm/java-21-openjdk"
  export LD_LIBRARY_PATH="$TC/lib:$JH/lib:$JH/lib/jli${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
  LINKER="${LINKER:-/system/bin/linker64}"
  run_aapt2()   { "$LINKER" "$TC/bin/aapt2" "$@"; }
  run_java()    { "$LINKER" "$JH/bin/java" "$@"; }
  run_javac()   { "$LINKER" "$JH/bin/javac" "$@"; }
  run_jar()     { "$LINKER" "$JH/bin/jar" "$@"; }
  run_keytool() { "$LINKER" "$JH/bin/keytool" "$@"; }
  run_d8()      { run_java -cp "$TC/share/java/d8.jar" com.android.tools.r8.D8 "$@"; }
  run_apksigner() { run_java -jar "$TC/share/java/apksigner.jar" "$@"; }
else
  run_aapt2()   { "${AAPT2:-aapt2}" "$@"; }
  run_java()    { "${JAVA:-java}" "$@"; }
  run_javac()   { "${JAVAC:-javac}" "$@"; }
  run_jar()     { "${JAR:-jar}" "$@"; }
  run_keytool() { "${KEYTOOL:-keytool}" "$@"; }
  run_d8()      { "${D8:-d8}" "$@"; }
  run_apksigner() { "${APKSIGNER:-apksigner}" "$@"; }
fi

if [ -z "${ANDROID_JAR:-}" ]; then
  SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  ANDROID_JAR="$SDK/platforms/android-31/android.jar"
fi
if [ ! -f "$ANDROID_JAR" ]; then
  echo "错误：未找到 android.jar。请设置 ANDROID_JAR=/path/to/android.jar" >&2
  exit 1
fi

VERSION_CODE=$(sed -n 's/.*android:versionCode="\([0-9]*\)".*/\1/p' AndroidManifest.xml | head -n 1)
VERSION_NAME=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml | head -n 1)

rm -rf build_local
mkdir -p build_local/gen build_local/classes build_local/dex build_local/out

echo "== 生成原生库 =="
node shell/patch_libs.js

echo "== aapt2 compile =="
run_aapt2 compile --dir res -o build_local/res.zip

echo "== aapt2 link =="
run_aapt2 link -o build_local/base.apk -A assets -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml --java build_local/gen build_local/res.zip \
  --min-sdk-version 31 --target-sdk-version 37 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" --auto-add-overlay

echo "== javac =="
find src build_local/gen -name '*.java' > build_local/sources.txt
run_javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options \
  -bootclasspath "$ANDROID_JAR" -cp "$ANDROID_JAR" \
  -d build_local/classes @build_local/sources.txt

echo "== d8 =="
run_d8 --release --min-api 31 --lib "$ANDROID_JAR" --output build_local/dex \
  $(find build_local/classes -name '*.class')

echo "== package =="
cp build_local/base.apk build_local/unsigned.apk
run_jar uf build_local/unsigned.apk -C build_local/dex classes.dex
run_jar uf build_local/unsigned.apk -C . lib

# ---- 2. 签名 ----
# 默认生成一个仅供测试的本机调试密钥；正式分发请通过环境变量指定自己的 KEYSTORE。
KEYSTORE="${KEYSTORE:-$ROOT/build_local/xiaolan-debug.keystore}"
KEY_ALIAS="${KEY_ALIAS:-xiaolanadb}"
KEYSTORE_PASS="${KEYSTORE_PASS:-android}"
KEY_PASS="${KEY_PASS:-android}"
if [ ! -f "$KEYSTORE" ]; then
  run_keytool -genkeypair -keystore "$KEYSTORE" -alias "$KEY_ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$KEYSTORE_PASS" -keypass "$KEY_PASS" \
    -dname "CN=XiaoLanADB,O=OpenSource,C=CN" >/dev/null 2>&1
fi

OUT="build_local/out/xiaolanADB-${VERSION_NAME}.apk"
echo "== sign =="
run_apksigner sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEYSTORE_PASS" --key-pass "pass:$KEY_PASS" \
  --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true \
  --out "$OUT" build_local/unsigned.apk
run_apksigner verify --verbose "$OUT"
ls -lh "$OUT"
echo "BUILD_OK: $OUT"
