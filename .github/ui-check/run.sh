#!/usr/bin/env bash
# Drives Calm on an emulator the way a person would and writes everything worth reviewing
# into the job log: screenshots (base64 between ===SHOT/===END markers), on-screen texts,
# start-up times, frame statistics and crashes. Run by .github/workflows/ui-check.yml.
set -u

PKG=io.github.skavos.calmlauncher.dev
MAIN=io.github.skavos.calmlauncher.MainActivity
DIR=$(cd "$(dirname "$0")" && pwd)
OUT=ui-check-out
mkdir -p "$OUT"
FAILURES=0

log() { echo "### $*"; }
problem() { echo "::warning::$*"; FAILURES=$((FAILURES + 1)); }

dump() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml "$OUT/ui.xml" >/dev/null 2>&1
}

# Screenshot + visible texts. Downscaled to half size to keep the log small.
shot() {
  local name=$1
  sleep "${2:-1.2}"
  adb exec-out screencap -p > "$OUT/$name.png"
  if command -v convert >/dev/null; then
    convert "$OUT/$name.png" -resize 50% "$OUT/$name.small.png" && mv "$OUT/$name.small.png" "$OUT/$name.png"
  fi
  dump
  echo "::group::screen $name"
  python3 "$DIR/texts.py" "$OUT/ui.xml"
  echo "===SHOT $name==="
  base64 -w 120 "$OUT/$name.png"
  echo "===END==="
  echo "::endgroup::"
}

# Taps the first element showing exactly this text (or starting with it, with "prefix").
tap_text() {
  dump
  local pos
  if pos=$(python3 "$DIR/find.py" "$OUT/ui.xml" "$1" "${2:-exact}"); then
    adb shell input tap $pos
    sleep 0.8
    return 0
  fi
  problem "Element \"$1\" not found"
  return 1
}

has_text() { dump; python3 "$DIR/find.py" "$OUT/ui.xml" "$1" "${2:-exact}" >/dev/null; }

long_press() { adb shell input swipe "$1" "$2" "$1" "$2" 900; sleep 0.8; }
back() { adb shell input keyevent KEYCODE_BACK; sleep 0.8; }
home() { adb shell input keyevent KEYCODE_HOME; sleep 1.2; }

# --- Device like the S24 FE: 1080 x 2340, One UI default density -----------------------
adb shell wm size 1080x2340
adb shell wm density 450
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard

log "Installing"
adb install -r -g app/build/outputs/apk/debug/app-debug.apk || { echo "::error::install failed"; exit 1; }
adb logcat -c
adb shell cmd role add-role-holder android.app.role.HOME "$PKG" 0
sleep 2

log "Start-up time (cold start, 3 runs)"
for i in 1 2 3; do
  adb shell am force-stop "$PKG"
  sleep 1
  adb shell am start -W -n "$PKG/$MAIN" | grep -E "TotalTime|WaitTime"
done
home
shot 01-home-empty

log "Settings before any permission"
long_press 540 450
shot 02-settings-setup

log "Granting permissions like a user would after reading the setup list"
adb shell appops set "$PKG" GET_USAGE_STATS allow
adb shell cmd notification allow_listener "$PKG/io.github.skavos.calmlauncher.data.notifications.CalmNotificationListener"
adb shell settings put secure enabled_accessibility_services "$PKG/io.github.skavos.calmlauncher.data.system.CalmAccessibilityService"
adb shell settings put secure accessibility_enabled 1
sleep 2
back
home
long_press 540 450
shot 03-settings-main

# Apps that exist on the google_apis image, with English labels.
CANDIDATES=("Camera" "Clock" "Contacts" "Files" "Phone" "Messages" "Maps" "Calendar")
log "Favourites"
tap_text "Favoriten"
shot 04-favorites-empty
added=0
for app in "${CANDIDATES[@]}"; do
  [ $added -ge 4 ] && break
  if has_text "$app"; then tap_text "$app" && added=$((added + 1)); fi
done
shot 05-favorites
back

log "Gestures"
tap_text "Wischgesten"
shot 06-gestures
tap_text "Nach rechts wischen"
shot 07-swipe-picker
for app in Calendar Clock; do has_text "$app" && { tap_text "$app"; break; }; done
back

log "Distracting apps"
tap_text "Ablenkende Apps"
tap_text "Chrome"
SECOND=""
for pair in "YouTube:com.google.android.youtube" "Maps:com.google.android.apps.maps" "Files:com.google.android.documentsui" "Messages:com.google.android.apps.messaging"; do
  label=${pair%%:*}; pkg=${pair#*:}
  if adb shell pm path "$pkg" >/dev/null 2>&1 && has_text "$label"; then tap_text "$label"; SECOND=$pkg; SECOND_LABEL=$label; break; fi
done
shot 08-distracting
back
shot 09-settings-filled
tap_text "Mehr"
shot 10-more
back
tap_text "Fertig"
shot 11-home

log "Long-press on the first favourite"
dump
first_fav=$(python3 - "$OUT/ui.xml" <<'PY'
import re, sys, xml.etree.ElementTree as ET
root = ET.parse(sys.argv[1]).getroot()
best = None
for n in root.iter("node"):
    t = n.get("text", "")
    if t and t not in ("Suchen",) and ":" not in t and "Bildschirmzeit" not in t:
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        if y1 > 1000 and (best is None or y1 < best[1]):
            best = ((x1 + x2) // 2, (y1 + y2) // 2)
print(*best) if best else sys.exit(1)
PY
) && { long_press $first_fav; shot 12-favorite-menu; back; } || problem "no favourite row found"

log "Search and A-Z list (swipe up)"
adb shell input swipe 540 1700 540 500 150
shot 13-az-list
log "Frame statistics while flinging the A-Z list"
adb shell dumpsys gfxinfo "$PKG" reset >/dev/null
for i in 1 2 3; do
  adb shell input swipe 500 1500 500 500 120; sleep 0.6
  adb shell input swipe 500 600 500 1600 120; sleep 0.6
done
adb shell dumpsys gfxinfo "$PKG" | grep -E "Total frames|Janky frames|percentile|Number (Missed|High|Slow)" | head -12

log "Long-press in the list"
dump
pos=$(python3 "$DIR/find.py" "$OUT/ui.xml" "Camera") && { long_press $pos; shot 14-list-menu; back; }

log "Typing a distracting app (needs >= 3 letters)"
adb shell input text "ch"
shot 15-search-ch
adb shell input text "r"
shot 16-search-chr
adb shell input keyevent KEYCODE_ENTER
shot 17-gate-start 1.5
has_text "Trotzdem öffnen" && echo "(link exists in tree before the pause ends: expected disabled)"
sleep 5
shot 18-gate-ready 0.5
tap_text "Trotzdem öffnen"
sleep 3
current=$(adb shell dumpsys activity activities | grep -m1 -E "topResumedActivity|mResumedActivity")
echo "Foreground after 'Trotzdem öffnen': $current"
echo "$current" | grep -q "com.android.chrome" || problem "Chrome did not open after the pause"
home

if [ -n "$SECOND" ]; then
  log "Opening $SECOND_LABEL from outside Calm (accessibility catch-all)"
  adb shell monkey -p "$SECOND" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  shot 19-gate-from-outside 2
  has_text "Zurück zum Alltag" || problem "No breathing pause when $SECOND_LABEL was opened from outside"
  tap_text "Zurück zum Alltag"
  sleep 1.5
  current=$(adb shell dumpsys activity activities | grep -m1 -E "topResumedActivity|mResumedActivity")
  echo "Foreground after 'Zurück zum Alltag': $current"
  echo "$current" | grep -q "$PKG" || problem "'Zurück zum Alltag' did not return to Calm"
fi

log "Collected notifications via search"
home
adb shell input swipe 540 1700 540 500 150
adb shell input text "ben"
shot 20-search-ben
tap_text "Gesammelte Benachrichtigungen"
shot 21-hub
back

log "Side swipe (right) opens the configured app"
home
adb shell input swipe 150 1200 950 1200 150
sleep 2
adb shell dumpsys activity activities | grep -m1 -E "topResumedActivity|mResumedActivity"
home

log "Double tap locks the screen"
adb shell "input tap 540 450 & sleep 0.08; input tap 540 450"
sleep 2
adb shell dumpsys window | grep -m1 -E "mDreamingLockscreen|isKeyguardShowing|mShowingLockscreen" || true
adb shell dumpsys power | grep -m1 -E "mWakefulness=" || true
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 1

log "Memory"
adb shell dumpsys meminfo "$PKG" | grep -E "TOTAL PSS|TOTAL RSS|Java Heap|Native Heap" | head -6

log "Crashes and ANRs"
if adb logcat -d -b crash | grep -q "$PKG"; then
  adb logcat -d -b crash
  echo "::error::Calm crashed during the UI check"
  FAILURES=$((FAILURES + 100))
fi
adb logcat -d | grep -E "ANR in $PKG|FATAL EXCEPTION" -A20 | head -60

echo "### Problems: $FAILURES"
[ "$FAILURES" -lt 100 ]
