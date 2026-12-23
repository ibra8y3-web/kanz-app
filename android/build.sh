#!/bin/bash
# Build Kanz. The app is plain Java: aapt2, javac, d8, zipalign, apksigner.
#
#   bash build.sh                 build, sign with $KANZ_KS, verify
#   bash build.sh --unsigned-only build and align only, for signing elsewhere
#
# The NAYR engine ships inside the APK as lib/arm64-v8a/libnayr_jni.so. The
# source of that file is the NAYR repository:
#   cargo build --release -p nayr-jni --target aarch64-linux-android
set -e
cd "$(dirname "$0")"

BT=${BT:-/home/sandbox/android/build-tools/34.0.0}
AJ=${AJ:-/home/sandbox/android/platforms/android-33/android.jar}
JAVA_HOME=${JAVA_HOME:-/home/sandbox/android/jdk-17.0.11+9}
PATH=$JAVA_HOME/bin:$BT:$PATH
NAYR_SO=${NAYR_SO:-/home/sandbox/work/nayr/target/aarch64-linux-android/release/libnayr_jni.so}

rm -rf out && mkdir -p out/res out/cls
$BT/aapt2 compile --dir app/res -o out/res.zip
$BT/aapt2 link -o out/base.apk -I $AJ --manifest app/AndroidManifest.xml \
  --min-sdk-version 24 --target-sdk-version 34 --compile-sdk-version-code 34 --compile-sdk-version-name 14 out/res.zip --java out/gen
javac -encoding UTF-8 -nowarn -source 8 -target 8 -cp $AJ -d out/cls $(find app/src out/gen -name '*.java')
$BT/d8 --min-api 24 --lib $AJ --output out $(find out/cls -name '*.class')

# The engine, inside the APK.
if [ ! -f "$NAYR_SO" ]; then
  echo "missing $NAYR_SO: build it with cargo build --release -p nayr-jni --target aarch64-linux-android"
  exit 1
fi
mkdir -p out/lib/arm64-v8a
cp "$NAYR_SO" out/lib/arm64-v8a/libnayr_jni.so

cp out/base.apk out/unsigned.apk
(cd out && zip -q unsigned.apk classes.dex)
(cd app && zip -q -r ../out/unsigned.apk assets)
(cd out && zip -q unsigned.apk lib/arm64-v8a/libnayr_jni.so)
$BT/zipalign -f 4 out/unsigned.apk out/aligned.apk

if [ "$1" = "--unsigned-only" ]; then
  echo "unsigned, aligned: out/aligned.apk"
  ls -la out/aligned.apk
  exit 0
fi

: "${KANZ_KS:?set KANZ_KS to your keystore path}"
: "${KANZ_KS_PASS:?set KANZ_KS_PASS to your keystore password}"
: "${KANZ_KEY_ALIAS:=k}"
$BT/apksigner sign --ks "$KANZ_KS" --ks-key-alias "$KANZ_KEY_ALIAS" \
  --ks-pass "pass:$KANZ_KS_PASS" --key-pass "pass:$KANZ_KS_PASS" \
  --out out/kanz-4.49.apk out/aligned.apk
$BT/apksigner verify --print-certs out/kanz-4.49.apk
ls -la out/kanz-4.49.apk
