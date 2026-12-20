#!/usr/bin/env bash
# Focused contract check with fake SDK tools; not an APK/signature runtime test.
set -euo pipefail
script="$(cd "$(dirname "$0")" && pwd)/apk-delivery.sh"
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
mkdir -p "$work/sdk/build-tools/35.0.0" "$work/app/build/outputs/apk/standard/release"
export ANDROID_HOME="$work/sdk" OBORO_VERSION_CODE=1000000001
export SIGNING_KEY=dGVzdA== ALIAS=test KEY_STORE_PASSWORD=test KEY_PASSWORD=test
export BAD_PACKAGE=app.oboro.reader BAD_SDK=26
for abi in arm64-v8a universal; do
  printf 'unsigned' > "$work/app/build/outputs/apk/standard/release/app-standard-$abi-release-unsigned.apk"
done
printf '%s\n' "#!$(command -v bash)" 'set -eu' '
case "$(basename "$0")" in
  aapt)
    printf "package: name=\047%s\047 versionCode=\047%s\047 versionName=\047test\047\nsdkVersion:\047%s\047\n" "$BAD_PACKAGE" "$OBORO_VERSION_CODE" "$BAD_SDK"
    case "$3" in
      *universal*) printf "native-code: \047armeabi-v7a\047 \047arm64-v8a\047 \047x86\047 \047x86_64\047\n" ;;
      *) printf "native-code: \047arm64-v8a\047\n" ;;
    esac ;;
  zipalign)
    [[ "$1" == -c ]] || cp "${@: -2:1}" "${@: -1}" ;;
  apksigner)
    case "$1" in
      verify) [[ "$(< "${@: -1}")" == signed ]] ;;
      sign)
        while [[ "$1" != --out ]]; do shift; done
        printf signed > "$2" ;;
    esac ;;
esac' > "$work/sdk/build-tools/35.0.0/aapt"
cp "$work/sdk/build-tools/35.0.0/aapt" "$work/sdk/build-tools/35.0.0/apksigner"
cp "$work/sdk/build-tools/35.0.0/aapt" "$work/sdk/build-tools/35.0.0/zipalign"
chmod +x "$work/sdk/build-tools/35.0.0/"*
cd "$work"
expect_failure() {
  if bash "$script" > check.log 2>&1; then
    printf 'Expected failure: %s\n' "$1" >&2; exit 1
  fi
  grep -q "$1" check.log
}
export OBORO_APK_MODE=unsigned
bash "$script"
[[ -f oboro-artifacts/oboro-1000000001-universal-unsigned.apk ]]
BAD_PACKAGE=eu.kanade.tachiyomi expect_failure 'Wrong package'
BAD_SDK=29 expect_failure 'Unexpected minSdk'
OBORO_VERSION_CODE=invalid expect_failure 'Invalid Oboro versionCode'
OBORO_APK_MODE=other expect_failure 'Unknown APK mode'
source_apk=app/build/outputs/apk/standard/release/app-standard-arm64-v8a-release-unsigned.apk
printf signed > "$source_apk"
expect_failure 'Expected an unsigned input'
printf unsigned > "$source_apk"
mv "$source_apk" "$source_apk.saved"
expect_failure 'Missing unsigned standardRelease APK'
mv "$source_apk.saved" "$source_apk"
export OBORO_APK_MODE=signed
SIGNING_KEY= expect_failure 'Missing signing secret: SIGNING_KEY'
bash "$script"
[[ "$(< oboro-artifacts/oboro-1000000001-arm64-v8a-signed.apk)" == signed ]]
[[ -f oboro-artifacts/oboro-1000000001-universal-signed.apk.signature.txt ]]
(cd oboro-artifacts && sha256sum --check SHA256SUMS)
printf '%s\n' 'APK delivery contract checks passed (mock SDK).'
