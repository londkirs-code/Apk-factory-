#!/usr/bin/env bash
# Recent emulator builds dropped the classic machine used by Ice Cream Sandwich.
set -euo pipefail
api=${1:?API required}
work=${RUNNER_TEMP:-/tmp}/barcodia-emu-$api
mkdir -p "$work"
case "$api" in
  14) archive=sysimg_armv7a-14_r02.zip; checksum=d8991b0c06b18d7d6ed4169d67460ee1add6661b; abi=armeabi-v7a; cpu=arm ;;
  19) archive=x86-19_r06.zip; checksum=2ac82153aae97f7eae4c5a0761224fe04321d03d; abi=x86; cpu=x86 ;;
  *) exit 2 ;;
esac
fetch() { curl -fLsS --retry 3 "$1" -o "$2"; }
fetch https://dl.google.com/android/repository/tools_r25.2.5-linux.zip "$work/tools.zip"
unzip -oq "$work/tools.zip" -d "$work"
fetch "https://dl.google.com/android/repository/sys-img/android/$archive" "$work/image.zip"
echo "$checksum  $work/image.zip" | sha1sum -c
unzip -oq "$work/image.zip" -d "$work/image"
system=$(dirname "$(find "$work/image" -name system.img -print -quit)")
export ANDROID_AVD_HOME="$work/avds"
avd="$ANDROID_AVD_HOME/legacy.avd"
mkdir -p "$avd"
printf 'path=%s\ntarget=android-%s\n' "$avd" "$api" > "$ANDROID_AVD_HOME/legacy.ini"
cat > "$avd/config.ini" <<CFG
avd.ini.encoding=UTF-8
abi.type=$abi
hw.cpu.arch=$cpu
hw.ramSize=512
hw.keyboard=yes
hw.dPad=yes
hw.gpu.enabled=no
hw.sdCard=no
hw.lcd.width=320
hw.lcd.height=480
image.sysdir.1=$system/
tag.id=default
target=android-$api
CFG
if [[ $cpu == arm ]]; then echo 'hw.cpu.model=cortex-a8' >> "$avd/config.ini"; fi
# Some hosted images have the SDK installed without platform-tools on PATH.
if ! command -v adb >/dev/null; then
  if [[ -x "${ANDROID_HOME:-/usr/local/lib/android/sdk}/platform-tools/adb" ]]; then
    export PATH="${ANDROID_HOME:-/usr/local/lib/android/sdk}/platform-tools:$PATH"
  else
    fetch https://dl.google.com/android/repository/platform-tools-latest-linux.zip "$work/platform-tools.zip"
    unzip -oq "$work/platform-tools.zip" -d "$work"
    export PATH="$work/platform-tools:$PATH"
  fi
fi
export ANDROID_HOME="$work" ANDROID_SDK_ROOT="$work"
export ANDROID_SERIAL=emulator-5554
adb start-server
export LD_LIBRARY_PATH="$work/tools/lib64/qt/lib:$work/tools/lib64:${LD_LIBRARY_PATH:-}"
"$work/tools/emulator64-$cpu" -avd legacy -no-window -no-audio -gpu off -no-boot-anim -no-snapshot -port 5554 > "$work/boot.log" 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
for attempt in $(seq 1 180); do
  kill -0 "$pid" || { cat "$work/boot.log"; exit 1; }
  [[ "$(timeout 5 adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]] && break
  sleep 2
done
[[ "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" == "$api" ]]
adb shell input keyevent 82
bash "$(dirname "$0")/device-test.sh"
