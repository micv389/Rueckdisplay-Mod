#!/bin/bash
# Baut Rueckdisplay.apk ohne Gradle. Pakete (Debian/Ubuntu) stehen in der README.
# "./build.sh musik" baut zusaetzlich Musikkarte und Hinweise ein (Rueckdisplay_Musik.apk). Dafuer muss die App
# Mitteilungen lesen duerfen, und solche APKs blockiert Google Play Protect oft beim Installieren.
set -e
cd "$(dirname "$0")"
J=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
KEY=${KEY_FILE:-key.jks}
[ -f "$J" ] || { echo "android.jar fehlt: $J"; exit 1; }
# Das Passwort kommt aus KEYSTORE_PASSWORD, KEY_PASS oder key.pass, nie aus diesem Skript.
if [ -z "$KEY_PASS" ] && [ -n "$KEYSTORE_PASSWORD" ]; then KEY_PASS="$KEYSTORE_PASSWORD"; fi
if [ -z "$KEY_PASS" ] && [ -f key.pass ]; then KEY_PASS=$(cat key.pass); fi
KEY_ALIAS="${KEY_ALIAS:-k}"
if [ ! -f "$KEY" ]; then
  echo "Kein Schluessel vorhanden, erzeuge einen neuen (passt nicht zu Updates der Original-APK)."
  if [ -z "$KEY_PASS" ]; then KEY_PASS=$(od -An -N16 -tx1 /dev/urandom | tr -d ' \n'); (umask 077; echo "$KEY_PASS" > key.pass); fi
  export KEY_PASS
  keytool -genkeypair -keystore "$KEY" -storepass:env KEY_PASS -keypass:env KEY_PASS -alias "$KEY_ALIAS" -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Rueckdisplay"
fi
[ -n "$KEY_PASS" ] || { echo "Passwort fehlt: KEYSTORE_PASSWORD/KEY_PASS setzen oder key.pass anlegen"; exit 1; }
KEY_PASSWORD="${KEY_PASSWORD:-$KEY_PASS}"
export KEY_PASS KEY_PASSWORD KEY_ALIAS
rm -rf out gen && mkdir -p out/classes out/stubs gen
APK=Rueckdisplay.apk
if [ "$1" = musik ]; then APK=Rueckdisplay_Musik.apk; cp AndroidManifest.xml out/; else sed '/<!-- Musik/,/<!-- \/Musik -->/d' AndroidManifest.xml > out/AndroidManifest.xml; fi
APP_ID="${APP_ID:-de.micv.rueckdisplay}"
# SDK-aapt2 immer vor dem veralteten Ubuntu-/usr/bin/aapt2 bevorzugen (noetig fuer android-35/android.jar)
if [ -z "$AAPT2_BIN" ] || [ ! -x "$AAPT2_BIN" ]; then
  AAPT2_BIN="$(find "${ANDROID_HOME:-/usr/local/lib/android/sdk}/build-tools" "${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}/build-tools" /usr/local/lib/android/sdk/build-tools -name aapt2 2>/dev/null | sort -V | tail -n 1 || true)"
fi
if [ -z "$AAPT2_BIN" ] || [ ! -x "$AAPT2_BIN" ]; then
  AAPT2_BIN="$(command -v aapt2 || true)"
fi
if [ -n "$AAPT2_BIN" ] && [ -x "$AAPT2_BIN" ]; then
  echo "Nutze aapt2: $AAPT2_BIN (Paket: $APP_ID)"
  "$AAPT2_BIN" compile --dir res -o out/res.zip
  "$AAPT2_BIN" link -o out/base.apk \
    -I "$J" \
    --manifest out/AndroidManifest.xml \
    --rename-manifest-package "$APP_ID" \
    --custom-package de.rueckdisplay.app \
    -A assets \
    -0 arsc \
    --java gen \
    --auto-add-overlay \
    out/res.zip
else
  echo "Nutze Legacy-aapt (Paket: $APP_ID)"
  aapt package -f -m -J gen --rename-manifest-package "$APP_ID" -M out/AndroidManifest.xml -S res -A assets -I "$J" -0 arsc -F out/base.apk
fi
cp out/base.apk out/base-res.apk
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath "$J" -d out/stubs $(find stubs -name '*.java')
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath "$J" -cp out/stubs -d out/classes $(find src gen -name '*.java')
if command -v dalvik-exchange >/dev/null 2>&1; then
  dalvik-exchange --dex --min-sdk-version=29 --output=out/classes.dex out/classes
else
  D8_BIN=$(command -v d8 || find "${ANDROID_HOME:-/usr/local/lib/android/sdk}/build-tools" -name d8 2>/dev/null | sort -V | tail -n 1 || true)
  [ -n "$D8_BIN" ] || { echo "Weder dalvik-exchange noch d8 gefunden."; exit 1; }
  "$D8_BIN" --min-api 29 --lib "$J" --output out $(find out/classes -name '*.class')
fi
(cd out && zip -q base.apk classes.dex)
zipalign -f -p 4 out/base.apk out/aligned.apk
apksigner sign --ks "$KEY" --ks-key-alias "$KEY_ALIAS" --ks-pass env:KEY_PASS --key-pass env:KEY_PASSWORD --min-sdk-version 29 --v2-signing-enabled true --v3-signing-enabled true --out $APK out/aligned.apk
apksigner verify --min-sdk-version 29 $APK
ls -la $APK
