#!/bin/bash
set -eu
cd "$(dirname "$0")"
k="$HOME/.local/share/dictflow"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
out="releases/DictFlow-0.2.5-arm64.apk"
mkdir -p releases
./gradlew assembleRelease
"$sdk/build-tools/36.0.0/apksigner" sign --ks "$k/key.p12" --ks-pass "file:$k/pass" --out "$out" app/build/outputs/apk/release/app-release-unsigned.apk
"$sdk/build-tools/36.0.0/apksigner" verify --verbose "$out"
shasum -a 256 "$out"
