#!/bin/bash
set -e
cd "$(dirname "$0")"
export JAVA_HOME=$PWD/toolchain/jdk
export PATH=$JAVA_HOME/bin:$PATH
BT=toolchain/sdk/build-tools/34.0.0
AJ=toolchain/sdk/platforms/android-34/android.jar
rm -rf build && mkdir -p build/classes build/dex build/aar
# Tesseract embarqué (OCR) : classes + libs natives arm64 (Redmi)
cd build/aar && unzip -q ../../libs/tesseract4android.aar && cd ../..
# Ressources (v16 : config du service d'accessibilité + description)
$BT/aapt2 compile --dir app/src/main/res -o build/res.zip
$BT/aapt2 link -o build/base.apk -I $AJ --manifest app/src/main/AndroidManifest.xml \
  -A app/src/main/assets \
  --min-sdk-version 26 --target-sdk-version 34 --version-code 72 --version-name 72.0 \
  build/res.zip
$JAVA_HOME/bin/javac -g:none -encoding UTF-8 -source 8 -target 8 -cp $AJ:build/aar/classes.jar \
  -d build/classes app/src/main/java/fr/tristan/brawldraft/*.java
$BT/d8 --lib $AJ --min-api 26 --output build/dex \
  $(find build/classes -name '*.class') build/aar/classes.jar
cp build/base.apk build/unsigned.apk
cd build/dex && zip -9 -q ../unsigned.apk classes.dex && cd ../..
mkdir -p build/lib/arm64-v8a
cp build/aar/jni/arm64-v8a/*.so build/lib/arm64-v8a/
cd build && zip -9 -q unsigned.apk lib/arm64-v8a/*.so && cd ..
$BT/zipalign -z -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f debug.keystore ]; then
  $JAVA_HOME/bin/keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
    -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=BrawlDraft Debug" >/dev/null 2>&1
fi
$BT/apksigner sign --v1-signing-enabled false --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out BrawlDraftOverlay-v72.apk build/aligned.apk
$BT/apksigner verify BrawlDraftOverlay-v72.apk && echo SIGN_OK
ls -la BrawlDraftOverlay-v72.apk
