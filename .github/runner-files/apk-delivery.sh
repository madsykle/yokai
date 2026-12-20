#!/usr/bin/env bash
set -euo pipefail

: "${OBORO_APK_MODE:?Set OBORO_APK_MODE to signed or unsigned}"
: "${OBORO_VERSION_CODE:?Set the expected clone versionCode}"
[[ "$OBORO_VERSION_CODE" =~ ^[0-9]+$ ]] && (( OBORO_VERSION_CODE > 0 && OBORO_VERSION_CODE <= 2100000000 )) || {
  printf '%s\n' 'Invalid Oboro versionCode.' >&2; exit 1;
}
case "$OBORO_APK_MODE" in
  signed)
    for secret in SIGNING_KEY ALIAS KEY_STORE_PASSWORD KEY_PASSWORD; do
      [[ -n "${!secret:-}" ]] || { printf 'Missing signing secret: %s; installable delivery requires all four secrets.\n' "$secret" >&2; exit 1; }
    done
    ;;
  unsigned) ;;
  *) printf '%s\n' 'Unknown APK mode; expected signed or unsigned.' >&2; exit 1 ;;
esac

: "${ANDROID_HOME:?Android SDK is required}"
tools="$ANDROID_HOME/build-tools/35.0.0"
for tool in aapt apksigner zipalign; do
  [[ -x "$tools/$tool" ]] || { printf 'Missing Android SDK tool: %s\n' "$tools/$tool" >&2; exit 1; }
done
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
if [[ "$OBORO_APK_MODE" == signed ]]; then
  umask 077
  printf '%s' "$SIGNING_KEY" | base64 --decode > "$work/oboro.keystore"
fi
mkdir -p oboro-artifacts
for abi in arm64-v8a universal; do
  source_apk="app/build/outputs/apk/standard/release/app-standard-$abi-release-unsigned.apk"
  [[ -f "$source_apk" ]] || { printf 'Missing unsigned standardRelease APK: %s\n' "$source_apk" >&2; exit 1; }
  # Never silently re-sign an unexpected upstream/debug-signed build.
  if "$tools/apksigner" verify "$source_apk" >/dev/null 2>&1; then
    printf 'Expected an unsigned input: %s\n' "$source_apk" >&2; exit 1
  fi
  output="oboro-artifacts/oboro-$OBORO_VERSION_CODE-$abi-$OBORO_APK_MODE.apk"
  if [[ "$OBORO_APK_MODE" == signed ]]; then
    "$tools/zipalign" -P 16 -f 4 "$source_apk" "$work/$abi-aligned.apk"
    "$tools/apksigner" sign --ks "$work/oboro.keystore" --ks-key-alias "$ALIAS" \
      --ks-pass env:KEY_STORE_PASSWORD --key-pass env:KEY_PASSWORD \
      --out "$output" "$work/$abi-aligned.apk"
    "$tools/apksigner" verify --verbose --print-certs "$output" > "$output.signature.txt"
    "$tools/zipalign" -c -P 16 4 "$output"
  else
    cp "$source_apk" "$output"
  fi
  "$tools/aapt" dump badging "$output" > "$output.badging.txt"
  grep -Eq "^package: name='app[.]oboro[.]reader' versionCode='$OBORO_VERSION_CODE' " "$output.badging.txt" || {
    printf 'Wrong package or versionCode: %s\n' "$output" >&2; exit 1;
  }
  grep -qx "sdkVersion:'26'" "$output.badging.txt" || {
    printf 'Unexpected minSdk (expected API 26): %s\n' "$output" >&2; exit 1;
  }
  if [[ "$abi" == arm64-v8a ]]; then
    grep -qx "native-code: 'arm64-v8a'" "$output.badging.txt"
  else
    for native_abi in arm64-v8a armeabi-v7a x86 x86_64; do
      grep '^native-code:' "$output.badging.txt" | grep -q "'$native_abi'"
    done
  fi
done
(cd oboro-artifacts && sha256sum ./*.apk > SHA256SUMS)
