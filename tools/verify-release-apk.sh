#!/usr/bin/env bash
# Verify compatibility of a signed APK. This does not sign, upload, or access keys.
set -euo pipefail
if [[ $# != 3 || ! -f "$1" || ! "$2" =~ ^[0-9]+$ || ! "$3" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
    echo "Usage: $0 SIGNED_APK EXPECTED_VERSION_CODE EXPECTED_VERSION_NAME" >&2
    exit 2
fi
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}
[[ -n "$sdk" ]] || { echo "Android SDK is required" >&2; exit 2; }
tools="$sdk/build-tools/35.0.0"
expected_cert=e71850cc090b48c0f70c9af1aeb0f8a123c128b423aa008fd46861337f1cfec9
verification=$("$tools/apksigner" verify --verbose --print-certs "$1")
actual_cert=$(printf '%s\n' "$verification" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')
[[ "$actual_cert" == "$expected_cert" ]] || { echo "Unexpected signing certificate" >&2; exit 1; }
printf '%s\n' "$verification" | grep -Fx 'Number of signers: 1' >/dev/null
printf '%s\n' "$verification" | grep -Fx 'Verified using v2 scheme (APK Signature Scheme v2): true' >/dev/null
printf '%s\n' "$verification" | grep -Fx 'Verified using v3 scheme (APK Signature Scheme v3): true' >/dev/null
badging=$("$tools/aapt2" dump badging "$1")
package_line=$(printf '%s\n' "$badging" | sed -n '/^package: /p')
[[ "$package_line" == "package: name='dev.panelume.reader.next' versionCode='$2' versionName='$3'"* ]] || {
    echo "Unexpected application ID or version" >&2
    exit 1
}
"$tools/zipalign" -c -p 4 "$1"
sha256sum "$1"
echo "Release APK compatibility checks passed"
