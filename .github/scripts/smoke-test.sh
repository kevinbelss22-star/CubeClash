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
# Choose the first deck card, inspect upgrade cost, then explicitly confirm.
tap() { adb shell input tap "$((w*$1/400))" "$2"; sleep 1; }
tap 45 "$((w*255/400))"
adb exec-out screencap -p > smoke-results/card-menu.png
tap 118 "$((h/2+w*96/400))"
adb exec-out screencap -p > smoke-results/upgrade-before.png
adb logcat -d -s CubeClash:I > smoke-results/pre-confirm.txt
grep -q 'Upgrade opened: holzpfahl' smoke-results/pre-confirm.txt
if grep -q 'Upgrade success:' smoke-results/pre-confirm.txt; then exit 1; fi
tap 200 "$((h-w*63/400))"
adb exec-out screencap -p > smoke-results/upgrade-after.png
adb shell run-as "$PACKAGE" cat shared_prefs/cubeclash_profile.xml > smoke-results/profile-after.xml
grep -q 'name="gold" value="9880"' smoke-results/profile-after.xml
grep -q 'name="level_holzpfahl" value="2"' smoke-results/profile-after.xml
grep -q 'name="essence_holzpfahl" value="9"' smoke-results/profile-after.xml
adb shell input keyevent 4
sleep 1
tap 282 "$((h/2+w*96/400))"
adb exec-out screencap -p > smoke-results/info.png
tap 282 "$((w*232/400))"
adb exec-out screencap -p > smoke-results/stats.png
adb shell input keyevent 4
sleep 1
adb shell input keyevent 4
sleep 1
adb shell input swipe "$((w*24/100))" "$((h/2))" "$((w*76/100))" "$((h/2))" 300
sleep 2
adb exec-out screencap -p > smoke-results/returned-home.png
adb logcat -d -s AndroidRuntime:E CubeClash:E > smoke-results/crashes.txt
adb logcat -d -s CubeClash:I > smoke-results/navigation.txt
cat smoke-results/crashes.txt smoke-results/navigation.txt
grep -q 'Upgrade success: holzpfahl Lv.2' smoke-results/navigation.txt
grep -q 'Info opened: holzpfahl' smoke-results/navigation.txt
grep -q 'Stats opened: holzpfahl' smoke-results/navigation.txt
grep -Eq '[0-9]+' smoke-results/pid.txt
grep -Eq '(mResumedActivity|topResumedActivity).*com.cubeclash.game/.MainActivity' smoke-results/activities.txt
if grep -E 'FATAL EXCEPTION|Startup failure|Rendering failure' smoke-results/crashes.txt; then
  echo "Cube Clash encountered a launch or render error."
  exit 1
fi
grep -q 'Screen: CARDS' smoke-results/cards-logs.txt
test "$(grep 'Screen:' smoke-results/navigation.txt | tail -1 | grep -c 'Screen: HOME')" -eq 1
# Force a process restart and verify the upgraded profile has survived.
adb shell am force-stop "$PACKAGE"
adb shell am start -W -n "$PACKAGE/.MainActivity" | tee smoke-results/restart.txt
sleep 7
adb exec-out screencap -p > smoke-results/restarted-home.png
adb shell run-as "$PACKAGE" cat shared_prefs/cubeclash_profile.xml > smoke-results/profile-restarted.xml
cmp smoke-results/profile-after.xml smoke-results/profile-restarted.xml
adb logcat -d -s AndroidRuntime:E CubeClash:E > smoke-results/crashes.txt
if grep -E 'FATAL EXCEPTION|Startup failure|Rendering failure' smoke-results/crashes.txt; then exit 1; fi
echo "Cube Clash started, navigated to cards, confirmed an upgrade, opened both info tabs, and retained saved progress after restart."
