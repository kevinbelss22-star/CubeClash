#!/usr/bin/env bash
set -euo pipefail
APK="app/build/outputs/apk/debug/app-debug.apk"
PACKAGE="com.cubeclash.game"
mkdir -p smoke-results
adb shell settings put secure immersive_mode_confirmations confirmed || true
adb shell settings put global hide_error_dialogs 1 || true
adb shell input keyevent KEYCODE_WAKEUP || true
adb shell wm dismiss-keyguard || true
adb logcat -c
adb install -r "$APK"
adb shell am start -W -n "$PACKAGE/.MainActivity" | tee smoke-results/start.txt
sleep 8
adb shell pidof "$PACKAGE" | tee smoke-results/pid.txt
adb shell dumpsys activity activities > smoke-results/activities.txt
size="$(adb shell wm size | tail -1 | grep -oE '[0-9]+x[0-9]+' | tr -d '\r')"
w="${size%x*}"; h="${size#*x}"
tap() { adb shell input tap "$((w*$1/400))" "$2"; sleep 1; }
shot() { adb exec-out screencap -p > "smoke-results/$1.png"; }
prefs() { adb shell run-as "$PACKAGE" cat "shared_prefs/$1.xml"; }
back() { adb shell input keyevent 4; sleep 1; }
shot modes
tap 200 "$((h/2+w*92/400))"
shot normal-home
prefs cubeclash_profile > smoke-results/normal-initial.xml
grep -q 'name="essence_holzpfahl" value="1"' smoke-results/normal-initial.xml
grep -q 'name="gold" value="10000"' smoke-results/normal-initial.xml
grep -q 'name="rubies" value="250"' smoke-results/normal-initial.xml
for id in funken golem drohnen barrikade; do
  grep -q "name=\"level_${id}\" value=\"0\"" smoke-results/normal-initial.xml
done
tap 120 "$((h-w*42/400))"
shot cards
tap 120 "$((w*255/400))"
shot unit-health-info
tap 285 "$((w*449/400))"
shot unit-health-stats
back
tap 45 "$((w*255/400))"
shot info
tap 285 "$((w*449/400))"
shot stats
tap 110 "$((h-w*52/400))"
shot upgrade-blocked
tap 200 "$((h-w*52/400))"
prefs cubeclash_profile > smoke-results/normal-no-upgrade.xml
grep -q 'name="essence_holzpfahl" value="1"' smoke-results/normal-no-upgrade.xml
grep -q 'name="level_holzpfahl" value="1"' smoke-results/normal-no-upgrade.xml
grep -q 'name="gold" value="10000"' smoke-results/normal-no-upgrade.xml
back
tap 285 "$((h-w*52/400))"
shot removed
tap 285 "$((h-w*52/400))"
shot slots
tap 267 "$((h/2+w*64/400))"
shot added
prefs cubeclash_profile > smoke-results/normal-deck.xml
grep -q 'name="deck_0" value="-1"' smoke-results/normal-deck.xml
grep -q 'name="deck_8" value="0"' smoke-results/normal-deck.xml
back
adb shell input swipe "$((w*24/100))" "$((h/2))" "$((w*76/100))" "$((h/2))" 300
sleep 2
shot returned-home
back
tap 200 "$((h/2+w*154/400))"
shot development-home
prefs cubeclash_development > smoke-results/development-initial.xml
for id in holzpfahl funken rekrut speer hammer bogen heiler golem segel drohnen puppe barrikade; do
  grep -q "name=\"level_${id}\" value=\"1\"" smoke-results/development-initial.xml
  grep -q "name=\"essence_${id}\" value=\"1\"" smoke-results/development-initial.xml
done
tap 352 "$((h-w*142/400))"
shot development-tools
tap 285 "$((h/2-w*52/400))"
tap 285 "$((h/2+w*42/400))"
shot development-added
back
tap 120 "$((h-w*42/400))"
shot dev-all-cards
tap 279 "$((w*350/400))"
shot dev-free-slot
tap 69 "$((h/2-w*95/400))"
shot dev-unlocked-card-added
back
back
sleep 1
tap 352 "$((h-w*142/400))"
prefs cubeclash_development > smoke-results/development.xml
grep -q 'name="gold" value="20000"' smoke-results/development.xml
grep -q 'name="rubies" value="500"' smoke-results/development.xml
grep -q 'name="deck_0" value="0"' smoke-results/development.xml
grep -q 'name="deck_8" value="1"' smoke-results/development.xml
prefs cubeclash_profile > smoke-results/normal-after-dev.xml
cmp smoke-results/normal-deck.xml smoke-results/normal-after-dev.xml
tap 200 "$((h/2+w*130/400))"
tap 200 "$((h/2+w*92/400))"
shot normal-return
adb shell am force-stop "$PACKAGE"
adb shell am start -W -n "$PACKAGE/.MainActivity" | tee smoke-results/restart.txt
sleep 7
tap 200 "$((h/2+w*92/400))"
shot restart-normal
prefs cubeclash_profile > smoke-results/normal-restarted.xml
cmp smoke-results/normal-deck.xml smoke-results/normal-restarted.xml
back
tap 200 "$((h/2+w*154/400))"
shot restart-development
prefs cubeclash_development > smoke-results/development-restarted.xml
cmp smoke-results/development.xml smoke-results/development-restarted.xml
adb logcat -d -s AndroidRuntime:E CubeClash:E > smoke-results/crashes.txt
adb logcat -d -s CubeClash:I > smoke-results/navigation.txt
cat smoke-results/crashes.txt smoke-results/navigation.txt
grep -Eq '[0-9]+' smoke-results/pid.txt
grep -Eq '(mResumedActivity|topResumedActivity).*com.cubeclash.game/.MainActivity' smoke-results/activities.txt
if grep -E 'FATAL EXCEPTION|Startup failure|Rendering failure' smoke-results/crashes.txt; then exit 1; fi
if grep -q 'Upgrade success:' smoke-results/navigation.txt; then exit 1; fi
grep -q 'Mode: START' smoke-results/navigation.txt
grep -q 'Mode: DEVELOPMENT' smoke-results/navigation.txt
grep -q 'Stats opened: holzpfahl' smoke-results/navigation.txt
grep -q 'Stats opened: rekrut' smoke-results/navigation.txt
grep -q 'Deck added: funken slot 9' smoke-results/navigation.txt
grep -q 'Deck removed: holzpfahl' smoke-results/navigation.txt
grep -q 'Deck added: holzpfahl slot 9' smoke-results/navigation.txt
grep -q 'Development balance: 20000 / 500' smoke-results/navigation.txt
echo "PASS: modes, 1 essence, blocked upgrade, deck placement and persistence, all twelve development cards unlocked, exclusive card placement, private test currency, isolated normal save and restart."
