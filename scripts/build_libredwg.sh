#!/usr/bin/env bash
# Builds LibreDWG (GPL-3.0) as a static library for Android arm64-v8a.
set -euo pipefail
VER="${LIBREDWG_VERSION:-0.13.3}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CPP="$ROOT/app/src/main/cpp"
NDK="${ANDROID_NDK_LATEST_HOME:-${ANDROID_NDK_HOME:?set ANDROID_NDK_HOME}}"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64"
API=24
rm -rf "$CPP/libredwg-src" "$CPP/prebuilt"; mkdir -p "$CPP/libredwg-src" "$CPP/prebuilt/arm64-v8a"
curl -fL -o /tmp/libredwg.tar.xz "https://github.com/LibreDWG/libredwg/releases/download/$VER/libredwg-$VER.tar.xz"
tar -xf /tmp/libredwg.tar.xz --strip-components=1 -C "$CPP/libredwg-src"
cd "$CPP/libredwg-src"
export CC="$TC/bin/aarch64-linux-android${API}-clang" AR="$TC/bin/llvm-ar" RANLIB="$TC/bin/llvm-ranlib"
./configure --host=aarch64-linux-android --disable-shared --enable-static \
  --disable-bindings --disable-docs CFLAGS="-fPIC -O2"
make -C src -j"$(nproc)" libredwg.la
cp src/.libs/libredwg.a "$CPP/prebuilt/arm64-v8a/libredwg.a"
echo "LibreDWG $VER built OK"
