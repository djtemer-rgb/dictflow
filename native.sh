#!/bin/bash
set -eu
cd "$(dirname "$0")"
src="${1:?Give TinyASR c2e03f2 source path}"
lib="${2:?Give path to aarch64-linux-android libtinyasr.a}"
ndk="${ANDROID_NDK_HOME:-$HOME/Library/Android/sdk/ndk/28.2.13676358}"
"$ndk/toolchains/llvm/prebuilt/darwin-x86_64/bin/aarch64-linux-android29-clang" \
 -shared -O2 -Wl,-z,max-page-size=16384,--exclude-libs,ALL,--gc-sections,-z,defs,-s \
 -I"$src/include" app/src/main/cpp/tiny.c "$lib" \
 -llog -ldl -lm -o app/src/main/jniLibs/arm64-v8a/librecflow_tiny.so
