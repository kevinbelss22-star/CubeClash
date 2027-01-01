#!/usr/bin/env bash
set -euo pipefail
APK="app/build/outputs/apk/debug/app-debug.apk"
PACKAGE="com.cubeclash.game"
mkdir -p smoke-results
adb logcat -c
adb install -r "$APK"
adb shell am start -W -n "$PACKAGE/.MainActivity" | tee smoke-results/start.txt || true
sleep 8
adb shell pidof "$PACKAGE" | tee smoke-results/pid.txt || true
adb shell dumpsys activity activities > smoke-results/activities.txt
adb logcat -d -s AndroidRuntime:E CubeClash:E > smoke-results/crashes.txt
adb exec-out screencap -p > smoke-results/screen.png
cat smoke-results/crashes.txt
grep -Eq "[0-9]+" smoke-results/pid.txt
grep -Eq '(mResumedActivity|topResumedActivity).*com.cubeclash.game/.MainActivity' smoke-results/activities.txt
if grep -E 'FATAL EXCEPTION|Startup failure|Rendering failure' smoke-results/crashes.txt; then
  echo "Cube Clash encountered a launch or render error."
  exit 1
fi
echo "Cube Clash remained running beyond the loading screen."
