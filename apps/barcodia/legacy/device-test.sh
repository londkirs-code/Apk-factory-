#!/usr/bin/env bash
set -euo pipefail
apk=$(find packages -name legacy-debug.apk -print -quit)
tests=$(find packages -name '*androidTest.apk' -print -quit)
adb install -r "$apk"
adb install -r "$tests"
adb shell am instrument -w com.londkirs.barcodia.legacy.test/android.test.InstrumentationTestRunner | tee results.txt
grep -Eq 'OK \([1-9][0-9]* tests?\)' results.txt
