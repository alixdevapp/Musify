#!/usr/bin/env bash
# Signs an APK with the update key, in place, and checks that it has the certificate of the installed app.
# Usage: sign.sh <keystore> <apk> <SHA-256 of the certificate>
set -euo pipefail
key="$1" apk="$2" certificate="$3"
tools="${ANDROID_HOME:?}/build-tools/36.0.0"
[ -d "$tools" ] || tools="$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)"

# The password protects nothing: the key is secret because its file is. The app's own build uses it too.
"$tools/apksigner" sign --ks "$key" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android \
  --v3-signing-enabled true --out "$apk.signed" "$apk"
found="$("$tools/apksigner" verify --print-certs "$apk.signed" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')"
if [ "$found" != "$certificate" ]; then
  rm -f "$apk.signed"
  echo "::error::The APK has the certificate '$found', not that of the installed app. Is it the right key?"
  exit 1
fi
"$tools/zipalign" -c -P 16 4 "$apk.signed"
mv "$apk.signed" "$apk"
rm -f "$apk.signed.idsig"
echo "Signed with the key of the installed app."
