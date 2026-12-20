#!/usr/bin/env bash
# Creates a signed, optimized APK. The local key stays outside version control.
set -euo pipefail
cd "$(dirname "$0")/.."
task_sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$task_sdk" && -f local.properties ]]; then
  task_sdk=$(sed -n 's/^sdk.dir=//p' local.properties)
fi
if [[ -z "$task_sdk" ]]; then
  echo 'Set ANDROID_HOME to your Android SDK directory.' >&2
  exit 1
fi
task_signer="$task_sdk/build-tools/36.0.0/apksigner"
task_align="$task_sdk/build-tools/36.0.0/zipalign"
if [[ ! -f "$task_signer" || ! -f "$task_align" ]]; then
  echo 'Install Android SDK Build Tools 36.0.0.' >&2
  exit 1
fi
mkdir -p .keys artifacts
chmod 700 .keys
if [[ ! -f .keys/tiho-release.jks ]]; then
  umask 077
  python3 -c 'import secrets; print(secrets.token_urlsafe(36))' > .keys/password
  "${JAVA_HOME:+$JAVA_HOME/bin/}keytool" -genkeypair -keystore .keys/tiho-release.jks \
    -storepass:file .keys/password -keypass:file .keys/password -alias tiho \
    -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=Tiho, OU=Independent Android application' \
    -storetype JKS
fi
task_gradle_args=()
if [[ -n "${JAVA_HOME:-}" ]]; then task_gradle_args+=("-Dorg.gradle.java.home=$JAVA_HOME"); fi
./gradlew "${task_gradle_args[@]}" :app:assembleRelease :app:testDebugUnitTest :app:lintRelease "$@" --console=plain
"$task_align" -f -p 4 app/build/outputs/apk/release/app-release-unsigned.apk artifacts/tiho-aligned.apk
bash "$task_signer" sign --ks .keys/tiho-release.jks --ks-key-alias tiho \
  --ks-pass file:.keys/password \
  --out artifacts/tiho-3.0.0.apk artifacts/tiho-aligned.apk
bash "$task_signer" verify --verbose --print-certs artifacts/tiho-3.0.0.apk > artifacts/signature.txt
rm artifacts/tiho-aligned.apk
sha256sum artifacts/tiho-3.0.0.apk > artifacts/SHA256SUMS
echo 'Signed APK: artifacts/tiho-3.0.0.apk'
