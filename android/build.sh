#!/usr/bin/env bash
# Builds the APK with plain Android SDK tools (no Gradle).
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/android-sdk}}"
BT="$SDK/build-tools/$(ls "$SDK/build-tools" | sort -V | tail -1)"
AJ="$SDK/platforms/$(ls "$SDK/platforms" | grep -E '^android-[0-9]+$' | sort -t- -k2 -n | tail -1)/android.jar"
VERSION="${1:-1}"
rm -rf build assets && mkdir -p build/res build/gen build/classes build/dex assets
cp -r ../web assets/web
sed -i "s/android:versionCode=\"[0-9]*\"/android:versionCode=\"$VERSION\"/; s/android:versionName=\"[^\"]*\"/android:versionName=\"1.0.$VERSION\"/" AndroidManifest.xml
"$BT/aapt2" compile --dir res -o build/res/res.zip
"$BT/aapt2" link -I "$AJ" --manifest AndroidManifest.xml -o build/base.apk build/res/res.zip --java build/gen -A assets --auto-add-overlay -0 jpg -0 json
javac --release 11 -classpath "$AJ" -d build/classes $(find src build/gen -name "*.java")
"$BT/d8" --min-api 24 --lib "$AJ" --output build/dex $(find build/classes -name "*.class")
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -j ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --ks release.keystore --ks-pass pass:awards123 --key-pass pass:awards123 --out ../Awards-Archive.apk build/aligned.apk
"$BT/apksigner" verify ../Awards-Archive.apk
echo "Built Awards-Archive.apk"
