#!/bin/bash
# 腕表商店构建脚本：aapt2 + javac + d8 + apksigner，无 Gradle、无第三方依赖。
set -e
ROOT=$(cd "$(dirname "$0")" && pwd)
SDK=${SDK:-/home/user/android-sdk}
JDK=${JDK:-/home/user/jdk17}
BT=$SDK/build-tools/34.0.0
AJ=$SDK/platforms/android-34/android.jar
export JAVA_HOME=$JDK
export PATH=$JDK/bin:$BT:$PATH

OUT=$ROOT/build
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "[1/6] aapt2 compile"
"$BT/aapt2" compile --dir "$ROOT/res" -o "$OUT/res.zip"

echo "[2/6] aapt2 link"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$AJ" \
  --manifest "$ROOT/AndroidManifest.xml" \
  --java "$OUT/gen" --auto-add-overlay \
  --min-sdk-version 21 --target-sdk-version 33 \
  "$OUT/res.zip"

echo "[3/6] javac"
find "$ROOT/src" -name '*.java' > "$OUT/sources.txt"
find "$OUT/gen" -name '*.java' >> "$OUT/sources.txt"
if ! javac -nowarn -source 8 -target 8 -encoding UTF-8 -bootclasspath "$AJ" \
  -d "$OUT/classes" @"$OUT/sources.txt" > "$OUT/javac.log" 2>&1; then
  cat "$OUT/javac.log"; echo "COMPILE FAILED"; exit 1
fi
cat "$OUT/javac.log"

echo "[4/6] d8"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$JDK/bin/java" -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 \
  --release --min-api 21 --lib "$AJ" --output "$OUT/dex" @"$OUT/classes.txt"

echo "[5/6] package"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -X "$OUT/unsigned.apk" classes.dex)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "[6/6] sign"
KS=$ROOT/keystore.jks
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass watchstore -keypass watchstore \
    -alias watchstore -keyalg RSA -keysize 2048 -validity 36500 \
    -dname "CN=WatchStore, OU=Watch, O=WatchStore, L=Baoji, ST=Shaanxi, C=CN"
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:watchstore --key-pass pass:watchstore \
  --min-sdk-version 21 --v1-signing-enabled true --v2-signing-enabled true \
  --out "$ROOT/build/WatchStore.apk" "$OUT/aligned.apk"

ls -l "$ROOT/build/WatchStore.apk"
echo "OK: $ROOT/build/WatchStore.apk"
