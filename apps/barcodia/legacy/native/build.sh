#!/usr/bin/env bash
set -euo pipefail
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to NDK r17c}"
root=$(cd "$(dirname "$0")" && pwd)
work=${BARCODIA_NATIVE_WORK:-"$root/../build/native-reader"}
mkdir -p "$work"
archive="$work/zxing-2.3.0.tar.gz"
if [[ ! -f "$archive" ]]; then
  curl -fLsS --retry 3 https://codeload.github.com/zxing-cpp/zxing-cpp/tar.gz/refs/tags/v2.3.0 -o "$archive.tmp"
  mv "$archive.tmp" "$archive"
fi
echo "64e4139103fdbc57752698ee15b5f0b0f7af9a0331ecbdc492047e0772c417ba  $archive" | sha256sum -c
tar xzf "$archive" -C "$work"
src="$work/zxing-cpp-2.3.0"
patch -d "$src" -p1 < "$root/ndk17.patch"
for abi in armeabi-v7a x86; do
  cmake -S "$root" -B "$work/$abi" -DCMAKE_BUILD_TYPE=Release \
    -DZXING_SOURCE="$src" -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI="$abi" -DANDROID_PLATFORM=android-14 -DANDROID_STL=c++_static
  cmake --build "$work/$abi" --parallel 4
  dest="$root/../src/main/assets/decoder/$abi"
  mkdir -p "$dest"
  cp "$work/$abi/libbarcodia4.so" "$dest/libbarcodia4.so"
  strip_tool=$(find "$ANDROID_NDK_HOME/toolchains" -path "*/bin/*-strip" | grep -E "$(if [[ $abi == x86 ]]; then echo i686-linux-android; else echo arm-linux-androideabi; fi)-strip$" | head -1)
  "$strip_tool" --strip-unneeded "$dest/libbarcodia4.so"
done
mkdir -p "$root/../src/main/assets/licenses"
cp "$src/LICENSE" "$root/../src/main/assets/licenses/zxing-cpp.txt"
