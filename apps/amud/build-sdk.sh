#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to Android SDK}"
: "${AMUD_KEYSTORE:?Set AMUD_KEYSTORE to PKCS12 keystore path}"
: "${AMUD_PASSWORD_FILE:?Set AMUD_PASSWORD_FILE to a file containing the password}"
BT="$ANDROID_HOME/build-tools/${BUILD_TOOLS:-34.0.0}"
API="$ANDROID_HOME/platforms/android-34/android.jar"
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
mkdir -p "$OUT/classes"
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -I "$API" --manifest AndroidManifest.xml -A assets -o "$OUT/base.apk" "$OUT/res.zip" --java "$OUT"
javac -encoding UTF-8 -source 8 -target 8 -cp "$API" -d "$OUT/classes" Main.java Study.java AmudViews.java DailyWidget.java "$OUT/il/co/londkirs/amud/R.java"
"$BT/d8" --lib "$API" --min-api 14 --output "$OUT" "$OUT"/classes/il/co/londkirs/amud/*.class
(cd "$OUT"; zip -q base.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/base.apk" "$OUT/aligned.apk"
extra=()
if [[ -n "${AMUD_ALIAS:-}" ]]; then extra+=(--ks-key-alias "$AMUD_ALIAS" --key-pass env:AMUD_KEY_PASSWORD); fi
"$BT/apksigner" sign "${extra[@]}" --v1-signing-enabled true --ks "$AMUD_KEYSTORE" --ks-pass "file:$AMUD_PASSWORD_FILE" --out Amud.apk "$OUT/aligned.apk"
"$BT/apksigner" verify --verbose Amud.apk
