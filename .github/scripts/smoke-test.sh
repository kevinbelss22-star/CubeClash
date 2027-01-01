#!/usr/bin/env bash
set -euo pipefail
APK="app/build/outputs/apk/debug/app-debug.apk"
PACKAGE="com.cubeclash.game"
mkdir -p smoke-results
# Dismiss emulator-only tutorials and launcher dialogs; retain all app log checks.
adb shell settings put secure immersive_mode_confirmations confirmed || true
adb shell settings put global hide_error_dialogs 1 || true
adb shell input keyevent KEYCODE_WAKEUP || true
adb shell wm dismiss-keyguard || true
adb logcat -c
adb install -r "$APK"
adb shell am start -W -n "$PACKAGE/.MainActivity" | tee smoke-results/start.txt || true
sleep 8
adb shell pidof "$PACKAGE" | tee smoke-results/pid.txt || true
adb shell dumpsys activity activities > smoke-results/activities.txt
adb exec-out screencap -p > smoke-results/home.png
# Test actual navigation by touch and horizontal swipe on the emulator.
size="$(adb shell wm size | tail -1 | grep -oE '[0-9]+x[0-9]+' | tr -d '\r')"
w="${size%x*}"; h="${size#*x}"
adb shell input tap "$((w*30/100))" "$((h-w*10/100))"
sleep 2
adb exec-out screencap -p > smoke-results/cards.png
adb logcat -d -s CubeClash:I > smoke-results/cards-logs.txt
adb shell input swipe "$((w*24/100))" "$((h/2))" "$((w*76/100))" "$((h/2))" 300
sleep 2
adb exec-out screencap -p > smoke-results/returned-home.png
adb logcat -d -s AndroidRuntime:E CubeClash:E > smoke-results/crashes.txt
adb logcat -d -s CubeClash:I > smoke-results/navigation.txt
cat smoke-results/crashes.txt smoke-results/navigation.txt
grep -Eq '[0-9]+' smoke-results/pid.txt
grep -Eq '(mResumedActivity|topResumedActivity).*com.cubeclash.game/.MainActivity' smoke-results/activities.txt
if grep -E 'FATAL EXCEPTION|Startup failure|Rendering failure' smoke-results/crashes.txt; then
  echo "Cube Clash encountered a launch or render error."
  exit 1
fi
grep -q 'Screen: CARDS' smoke-results/cards-logs.txt
test "$(grep 'Screen:' smoke-results/navigation.txt | tail -1 | grep -c 'Screen: HOME')" -eq 1
echo "Cube Clash started and successfully switched HOME -> CARDS -> HOME."
