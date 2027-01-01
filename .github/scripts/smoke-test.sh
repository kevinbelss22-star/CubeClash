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
d() { tap "$1" "$((w*$2/400))"; }
center() { tap "$1" "$((h/2+w*$2/400))"; }
shot() { adb exec-out screencap -p > "smoke-results/$1.png"; }
prefs() { adb shell run-as "$PACKAGE" cat "shared_prefs/$1.xml"; }
back() { adb shell input keyevent 4; sleep 1; }
shot modes
center 200 92
shot normal-home
tap 200 "$((h-w*218/400))"
shot training-stage-road
adb shell input swipe "$((w/2))" "$((h*27/100))" "$((w/2))" "$((h*75/100))" 350
sleep 1
shot locked-forest-stage
back
prefs cubeclash_profile > smoke-results/normal-initial.xml
grep -q 'name="essence_holzpfahl" value="1"' smoke-results/normal-initial.xml
grep -q 'name="gold" value="10000"' smoke-results/normal-initial.xml
grep -q 'name="rubies" value="250"' smoke-results/normal-initial.xml
for id in funken golem drohnen barrikade waldhueter mooswacht dornenwirbel waldturm; do grep -q "name=\"level_${id}\" value=\"0\"" smoke-results/normal-initial.xml; done
d 346 169
shot normal-settings
back
tap 120 "$((h-w*42/400))"
shot decks
d 125 202
shot deck2-empty
d 45 310
shot deck2-picker
center 69 -110
shot deck2-card-added
back
d 200 643
shot cheap-deck-essence
back
prefs cubeclash_profile > smoke-results/deck2.xml
grep -q 'name="active_deck" value="1"' smoke-results/deck2.xml
grep -q 'name="deck_1_slot_0" value="0"' smoke-results/deck2.xml
grep -q 'name="deck_0" value="0"' smoke-results/deck2.xml
d 350 202
shot deck5
d 49 202
shot deck1-restored
d 200 643
shot essence-test
center 60 8
shot essence-spent
sleep 4
shot essence-recharged
back
d 295 145
shot collection
d 322 204
shot filters
center 199 -62
shot filters-spell
center 285 190
shot filtered-spells
d 322 204
center 199 -62
center 285 190
shot collection-restored
d 322 315
shot unit-health-info
d 285 449
shot unit-health-stats
back
d 108 145
shot deck-return
back
sleep 1
prefs cubeclash_profile > smoke-results/normal-deck.xml
back
center 200 154
shot development-home
prefs cubeclash_development > smoke-results/development-initial.xml
for id in holzpfahl funken rekrut speer hammer bogen heiler golem segel drohnen puppe barrikade waldhueter mooswacht dornenwirbel waldturm; do
  grep -q "name=\"level_${id}\" value=\"1\"" smoke-results/development-initial.xml
  grep -q "name=\"essence_${id}\" value=\"1\"" smoke-results/development-initial.xml
done
d 346 169
shot development-settings
center 200 -15
shot development-tools
center 285 -52
center 285 42
shot development-added
back
shot development-back-settings
back
tap 120 "$((h-w*42/400))"
d 295 145
shot dev-all-cards
d 200 315
shot dev-exclusive-info
back
d 108 145
d 125 202
d 45 310
center 155 -110
shot dev-exclusive-card-added
back
prefs cubeclash_development > smoke-results/development.xml
grep -q 'name="gold" value="20000"' smoke-results/development.xml
grep -q 'name="rubies" value="500"' smoke-results/development.xml
grep -q 'name="deck_1_slot_0" value="1"' smoke-results/development.xml
grep -q 'name="active_deck" value="1"' smoke-results/development.xml
prefs cubeclash_profile > smoke-results/normal-after-dev.xml
cmp smoke-results/normal-deck.xml smoke-results/normal-after-dev.xml
adb shell am force-stop "$PACKAGE"
adb shell am start -W -n "$PACKAGE/.MainActivity" | tee smoke-results/restart.txt
sleep 7
center 200 92
shot restart-normal
prefs cubeclash_profile > smoke-results/normal-restarted.xml
cmp smoke-results/normal-deck.xml smoke-results/normal-restarted.xml
back
center 200 154
shot restart-development
prefs cubeclash_development > smoke-results/development-restarted.xml
cmp smoke-results/development.xml smoke-results/development-restarted.xml
# Test-only match result entry: the normal save must remain unchanged.
d 346 169
center 200 -15
center 200 187
shot stage-test
for i in {1..8}; do center 200 104; done
shot stage-unlock
prefs cubeclash_development > smoke-results/stage-unlocked.xml
grep -q 'name="victory_points" value="256"' smoke-results/stage-unlocked.xml
grep -q 'name="rewarded_milestones" value="31"' smoke-results/stage-unlocked.xml
grep -q 'name="stage_celebration" value="1"' smoke-results/stage-unlocked.xml
grep -q 'name="gold" value="23500"' smoke-results/stage-unlocked.xml
grep -q 'name="rubies" value="675"' smoke-results/stage-unlocked.xml
back
shot forest-stage-road
back
shot forest-home
d 346 169
center 200 -15
center 200 187
center 157 -65
center 241 15
shot stage-loss-preview
center 200 104
shot stage-loss
prefs cubeclash_development > smoke-results/stage-loss.xml
grep -q 'name="victory_points" value="228"' smoke-results/stage-loss.xml
grep -q 'name="rewarded_milestones" value="31"' smoke-results/stage-loss.xml
grep -q 'name="stage_celebration" value="0"' smoke-results/stage-loss.xml
grep -q 'name="gold" value="23500"' smoke-results/stage-loss.xml
grep -q 'name="rubies" value="675"' smoke-results/stage-loss.xml
prefs cubeclash_profile > smoke-results/normal-after-stage.xml
cmp smoke-results/normal-deck.xml smoke-results/normal-after-stage.xml
adb shell am force-stop "$PACKAGE"
adb shell am start -W -n "$PACKAGE/.MainActivity" | tee smoke-results/stage-restart.txt
sleep 7
center 200 154
shot stage-restarted
prefs cubeclash_development > smoke-results/stage-restarted.xml
cmp smoke-results/stage-loss.xml smoke-results/stage-restarted.xml
# Normal free chest: grant once, save timer and pending reward, and recover after restart.
back
center 200 92
shot earth-available
tap 49 "$((h-w*143/400))"
shot earth-detail
tap 200 "$((h-w*86/400))"
sleep 2
shot earth-reward
prefs cubeclash_profile > smoke-results/earth-pending.xml
grep -q 'name="earth_next"' smoke-results/earth-pending.xml
grep -q 'name="pending_chest">EARTH;' smoke-results/earth-pending.xml
adb shell am force-stop "$PACKAGE"
adb shell am start -W -n "$PACKAGE/.MainActivity" | tee smoke-results/chest-restart.txt
sleep 7
center 200 92
shot earth-recovered
prefs cubeclash_profile > smoke-results/earth-recovered.xml
cmp smoke-results/earth-pending.xml smoke-results/earth-recovered.xml
back
shot chest-catalog
back
shot earth-cooldown
prefs cubeclash_profile > smoke-results/earth-claimed.xml
grep -q 'name="earth_next"' smoke-results/earth-claimed.xml
! grep -q 'name="pending_chest">EARTH;' smoke-results/earth-claimed.xml
# Actual offline match, card deployment, pause/resume and end-of-match atomic result.
tap 200 "$((h-w*143/400))"
shot live-battle
tap 123 "$((h-w*70/400))"
shot live-card-selected
tap 150 "$((h-w*260/400))"
sleep 5
shot live-battle-action
back
shot match-paused
back
sleep 1
shot match-resumed
back
center 200 65
shot surrender-confirm
center 200 39
shot battle-result
prefs cubeclash_profile > smoke-results/battle-result.xml
grep -q 'name="last_battle_id"' smoke-results/battle-result.xml
grep -q 'name="last_battle_delta" value="-32"' smoke-results/battle-result.xml
grep -q 'name="victory_points" value="0"' smoke-results/battle-result.xml
back
shot returned-from-match
prefs cubeclash_profile > smoke-results/battle-returned.xml
cmp smoke-results/battle-result.xml smoke-results/battle-returned.xml
adb logcat -d -s AndroidRuntime:E CubeClash:E > smoke-results/crashes.txt
adb logcat -d -s CubeClash:I > smoke-results/navigation.txt
cat smoke-results/crashes.txt smoke-results/navigation.txt
grep -Eq '[0-9]+' smoke-results/pid.txt
grep -Eq '(mResumedActivity|topResumedActivity).*com.cubeclash.game/.MainActivity' smoke-results/activities.txt
if grep -E 'FATAL EXCEPTION|Startup failure|Rendering failure' smoke-results/crashes.txt; then exit 1; fi
grep -q 'Mode: START' smoke-results/navigation.txt
grep -q 'Mode: DEVELOPMENT' smoke-results/navigation.txt
grep -q 'Active deck: 5' smoke-results/navigation.txt
grep -q 'Active deck: 2' smoke-results/navigation.txt
grep -q 'Collection filters: 8 results 3' smoke-results/navigation.txt
grep -q 'Collection filters: 0 results 16' smoke-results/navigation.txt
grep -q 'Stats opened: rekrut' smoke-results/navigation.txt
grep -q 'Essence test interval: 2000 ms' smoke-results/navigation.txt
grep -q 'Essence test interval: 3000 ms' smoke-results/navigation.txt
grep -q 'Essence test spent: 2 balance 10' smoke-results/navigation.txt
test "$(grep -c 'Development settings opened' smoke-results/navigation.txt)" -eq 3
grep -q 'Development balance: 20000 / 500' smoke-results/navigation.txt
grep -q 'Stage road opened: 0 points' smoke-results/navigation.txt
grep -q 'Stage result: 3:0 delta 32 points 256' smoke-results/navigation.txt
grep -q 'Stage unlocked: Waldlichtung' smoke-results/navigation.txt
grep -q 'Stage result: 1:2 delta -28 points 228' smoke-results/navigation.txt
grep -q "Chest opened: EARTH rewards " smoke-results/navigation.txt
grep -q 'Battle started: Ausbildungs Lager deck' smoke-results/navigation.txt
grep -q 'Battle deployed: rekrut' smoke-results/navigation.txt
grep -q 'Battle result saved: 0:3 delta -32 points 0' smoke-results/navigation.txt
echo "PASS: stage, deck, isolated profiles, chest recovery, real combat deployment, pause and surrender result."
