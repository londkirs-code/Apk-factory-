#!/usr/bin/env bash
set -euo pipefail
apk=$(find packages -name legacy-debug.apk -print -quit)
tests=$(find packages -name '*androidTest.apk' -print -quit)
adb install -r "$apk" | tee install.txt
grep -q Success install.txt
adb install -r "$tests" | tee install.txt
grep -q Success install.txt
adb shell am instrument -w com.londkirs.barcodia.legacy.test/android.test.InstrumentationTestRunner | tee results.txt
grep -Eq 'OK \([1-9][0-9]* tests?\)' results.txt

# Install the actual minified, release-signed APK after the debug instrumentation.
# Emulator images are fresh per job; removing the debug app avoids certificate conflicts.
pkg=com.londkirs.barcodia.legacy
adb uninstall "$pkg.test"
adb uninstall "$pkg"
adb install "$(find packages -name legacy-release.apk -print -quit)" | tee install.txt
grep -q Success install.txt
adb logcat -c
adb shell am start -W -n "$pkg/.LegacyActivity" | tee launch.txt
grep -q 'Status: ok' launch.txt
adb shell input keyevent 9
sleep 2
adb shell dumpsys activity activities > activity.txt
grep -E "(mResumedActivity|mFocusedActivity).*com.londkirs.barcodia.legacy" activity.txt
adb logcat -d -s AndroidRuntime:E > runtime.txt
if grep -F 'FATAL EXCEPTION' runtime.txt; then cat runtime.txt; exit 1; fi
