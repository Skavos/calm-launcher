#!/usr/bin/env bash
# Temporary: see .github/workflows/firefox-check.yml
source <(sed '/^# --- Device like/,$d' "$(dirname "$0")/run.sh")
DIR=$(cd "$(dirname "$0")" && pwd)
FF=org.mozilla.firefox

try() { # try <text> [mode] [seconds]
  local start=$SECONDS pos
  while [ $((SECONDS - start)) -lt "${3:-6}" ]; do
    dump
    if pos=$(python3 "$DIR/find.py" "$OUT/ui.xml" "$1" "${2:-exact}"); then
      echo "tap: $1 ($pos)"; adb shell input tap $pos; sleep 1.5; return 0
    fi
    sleep 0.5
  done
  echo "not there: $1"; return 1
}
up() { adb shell input swipe 540 1700 540 500 250; sleep 1.2; }

(cd /tmp/www && python3 -m http.server 8080 >/dev/null 2>&1) &
adb shell wm size 1080x2340
adb shell wm density 450
adb shell svc power stayon true
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb install -r -g "$APK"
adb install -r -g firefox.apk
adb shell cmd role add-role-holder android.app.role.HOME "$PKG" 0
adb shell cmd role add-role-holder android.app.role.BROWSER "$FF" 0
adb reverse tcp:8080 tcp:8080
sleep 3

log "A: the link, in a tab"
adb shell am start -W -a android.intent.action.VIEW -d "http://localhost:8080/siebenschlaefer/" "$FF"
sleep 15
shot a1-firefox
for t in "Not now" "Skip" "Close" "Dismiss" "Continue"; do has_text "$t" && try "$t" exact 2; done
adb shell am start -W -a android.intent.action.VIEW -d "http://localhost:8080/siebenschlaefer/" "$FF" >/dev/null
sleep 5
shot a2-page
try "Rest wie empfohlen" exact 10 || adb shell input tap 540 1700
sleep 2
shot a3-home
try "Plan" exact 10
sleep 1
up; up; up; up
shot a4-plan
try "An Calm geben" exact 4 || try "Calm, Startbildschirm" prefix 6
sleep 3
shot a5-after-tap
foreground
if ! has_text "Übernehmen"; then
  for t in "Open" "Open in app" "Open app" "OK" "Allow"; do try "$t" exact 2 && break; done
  sleep 3
  shot a6-after-confirm
fi
foreground
has_text "Übernehmen" && echo "RESULT A: Calm asks" || echo "RESULT A: Calm did not open"
try "Übernehmen" exact 4
sleep 2
shot a7-taken-over

log "B: pinning the live web app with Firefox"
adb shell am start -W -a android.intent.action.VIEW -d "https://skavos.github.io/siebenschlaefer/" "$FF" >/dev/null
sleep 12
shot b1-live
try "Menu" exact 4 || try "More options" exact 3 || try "Main menu" prefix 3
shot b2-menu
try "More" exact 2 || true
for t in "Add app to Home screen" "Add to Home screen" "Add app to home screen" "Add to home screen" "Install"; do try "$t" prefix 2 && break; done
sleep 2
shot b3-add
if ! has_text "Siebenschläfer"; then up; shot b3b; fi
for t in "Add" "ADD" "Add to Home screen" "Install" "Hinzufügen"; do try "$t" exact 2 && break; done
sleep 3
shot b4-calm-asks
for t in "Hinzufügen" "Add"; do try "$t" exact 2 && break; done
sleep 2
adb shell dumpsys shortcut | grep -A60 "Launcher: $PKG" | grep -iE "mozilla|id=|http" | head -10
adb shell dumpsys shortcut | grep -E "ShortcutInfo \{" | grep -i mozilla | head -5

log "C: the lines with the real web app"
adb root >/dev/null 2>&1; sleep 3; adb reverse tcp:8080 tcp:8080
adb shell settings put global auto_time 0
adb shell cmd alarm set-time "$(( $(date -d "$(date -u +%F) 07:05" +%s) * 1000 ))"
adb shell setprop persist.sys.timezone UTC
adb shell date
sleep 2
adb shell input keyevent KEYCODE_HOME
sleep 3
shot c1-morning
try "Letzte Nacht eintragen" exact 6
sleep 10
shot c2-opened
foreground
adb shell input keyevent KEYCODE_HOME
sleep 3
shot c3-home-again
adb shell cat "/data/data/$PKG/files/nutzung.csv"
adb logcat -d -b crash | tail -30
exit 0
