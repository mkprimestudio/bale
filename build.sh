#!/usr/bin/env bash
# Scripted build for Norva. No Gradle, no AndroidX: aapt2 + javac + d8 + zipalign + apksigner.
set -euo pipefail

export JAVA_HOME="${JAVA_HOME:-$HOME/toolchain/jdk-17.0.21.1+2}"
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/toolchain/android-sdk}"
BT="$ANDROID_HOME/build-tools/34.0.0"
AJ="$ANDROID_HOME/platforms/android-34/android.jar"
KS="${KS:-$HOME/keys/mkprime-daily.jks}"
ALIAS="${ALIAS:-mkprime-daily}"
KS_PASS_FILE="${KS_PASS_FILE:-}"

rm -rf build
mkdir -p build/classes build/dex

echo "[1/6] resources"
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml -R build/res.zip --auto-add-overlay

echo "[2/6] javac"
javac -encoding UTF-8 --release 11 -classpath "$AJ" -d build/classes $(find src -name '*.java')

echo "[3/6] d8"
"$BT/d8" --lib "$AJ" --min-api 24 --output build/dex $(find build/classes -name '*.class')

echo "[4/6] package"
python3 - <<'PY'
import shutil, zipfile
shutil.copy('build/base.apk', 'build/withdex.apk')
with zipfile.ZipFile('build/withdex.apk', 'a', zipfile.ZIP_DEFLATED) as archive:
    archive.write('build/dex/classes.dex', 'classes.dex')
PY
"$BT/zipalign" -p -f 4 build/withdex.apk build/aligned.apk

if [ -z "$KS_PASS_FILE" ]; then
  echo "[5/6] no keystore password given — leaving the APK unsigned at build/aligned.apk"
  exit 0
fi

echo "[5/6] sign"
"$BT/apksigner" sign --ks "$KS" --ks-pass "file:$KS_PASS_FILE" --ks-key-alias "$ALIAS" \
  --out build/bale.apk build/aligned.apk

echo "[6/6] verify"
"$BT/apksigner" verify -v build/bale.apk | head -5
"$BT/aapt2" dump badging build/bale.apk | head -4
ls -l build/bale.apk
