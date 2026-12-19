#!/bin/bash
# Build a local, updatable Android package without putting signing credentials in Gradle.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -z "${JAVA_HOME:-}" && -x "/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/java" ]]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
tools="$sdk/build-tools/36.0.0"
if [[ ! -x "$tools/apksigner" ]]; then
  echo "Install Android SDK Build Tools 36.0.0 or set ANDROID_HOME." >&2
  exit 1
fi
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
mkdir -p dist
keydir="${PALM_RUSH_KEY_DIR:-$PWD/.signing}"
mkdir -p "$keydir"
if [[ ! -e "$keydir/palm-rush.p12" && ! -e "$keydir/store.pass" ]]; then
  (
    umask 077
    openssl rand -hex 32 > "$keydir/store.pass"
    "${JAVA_HOME:+$JAVA_HOME/bin/}keytool" -genkeypair -alias palm-rush -keyalg RSA -keysize 3072 \
      -keystore "$keydir/palm-rush.p12" -storetype PKCS12 -storepass:file "$keydir/store.pass" \
      -validity 10000 -dname 'CN=Palm Rush Android'
  )
fi
apk="dist/PalmRush.apk"
"$tools/apksigner" sign --ks "$keydir/palm-rush.p12" --ks-key-alias palm-rush \
  --ks-pass "file:$keydir/store.pass" --out "$apk" app/build/outputs/apk/release/app-release-unsigned.apk
"$tools/apksigner" verify --verbose "$apk"
"$tools/zipalign" -c -P 16 4 "$apk"
( cd dist && shasum -a 256 PalmRush.apk > PalmRush.apk.sha256 )
echo "Ready: $PWD/$apk"
