#!/usr/bin/env bash
# Drives Calm on an emulator the way a person would and writes everything worth reviewing
# into the job log: screenshots (base64 between ===SHOT/===END markers), on-screen texts,
# start-up times, frame statistics and crashes. Run by .github/workflows/ui-check.yml with
# APK (path) and PKG (application id) set.
set -u

APK=${APK:?path to the APK}
PKG=${PKG:?application id}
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
  sleep "${2:-1}"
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

has_text() { dump; python3 "$DIR/find.py" "$OUT/ui.xml" "$1" "${2:-exact}" >/dev/null; }

# Waits until the text is on screen (the emulator renders in software and is slow).
wait_text() {
  local text=$1 timeout=${2:-12} start=$SECONDS
  while [ $((SECONDS - start)) -lt "$timeout" ]; do
    has_text "$text" "${3:-exact}" && return 0
    sleep 0.5
  done
  problem "\"$text\" did not appear within ${timeout}s"
  return 1
}

# Taps the first element showing exactly this text (or starting with it, with "prefix").
tap_text() {
  local pos
  if wait_text "$1" "${3:-12}" "${2:-exact}" && pos=$(python3 "$DIR/find.py" "$OUT/ui.xml" "$1" "${2:-exact}"); then
    adb shell input tap $pos
    sleep 0.8
    return 0
  fi
  return 1
}

# Taps the search field itself (an EditText node), wherever it currently sits.
tap_field() {
  dump
  local pos
  pos=$(python3 - "$OUT/ui.xml" <<'PY2'
import re, sys, xml.etree.ElementTree as ET
for n in ET.parse(sys.argv[1]).getroot().iter("node"):
    if n.get("class") == "android.widget.EditText":
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        print((x1 + x2) // 2, (y1 + y2) // 2); sys.exit(0)
sys.exit(1)
PY2
) && { adb shell input tap $pos; sleep 0.8; return 0; }
  problem "search field not found"
  return 1
}

foreground() { adb shell dumpsys activity activities | grep -m1 -E "topResumedActivity|mResumedActivity"; }
long_press() { adb shell input swipe "$1" "$2" "$1" "$2" 900; sleep 0.8; }
back() { adb shell input keyevent KEYCODE_BACK; sleep 0.8; }
home() { adb shell input keyevent KEYCODE_HOME; sleep 0.8; wait_text "Suchen" 10 prefix || true; }
open_search() { adb shell input swipe 540 1300 540 400 150; sleep 1.5; }

cold_starts() {
  for i in 1 2 3; do
    adb shell am force-stop "$PKG"
    sleep 1
    adb shell am start -W -n "$PKG/$MAIN" | grep -E "TotalTime"
  done
}

frame_stats() {
  adb shell dumpsys gfxinfo "$PKG" | grep -E "Total frames|Janky frames|50th|90th|99th" | head -6
}

# --- Device like the S24 FE: 1080 x 2340, One UI default density -----------------------
adb shell wm size 1080x2340
adb shell wm density 450
adb shell settings put system screen_off_timeout 1800000
adb shell settings put system time_12_24 24
adb shell svc power stayon true
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard

log "Installing $APK"
adb install -r -g "$APK" || { echo "::error::install failed"; exit 1; }
# Calm asks for the calendar itself; -g would skip that.
adb shell pm revoke "$PKG" android.permission.READ_CALENDAR
adb logcat -c
adb shell cmd role add-role-holder android.app.role.HOME "$PKG" 0
sleep 2

log "Cold start right after installing (ms)"
cold_starts
sleep 6
log "Cold start once Android has optimised the app in the background (ms)"
adb shell cmd package compile -m speed-profile -f "$PKG" >/dev/null
cold_starts
log "For comparison: Google's Clock app on the same emulator (ms)"
for i in 1 2; do
  adb shell am force-stop com.google.android.deskclock
  sleep 1
  adb shell am start -W -n com.google.android.deskclock/com.android.deskclock.DeskClock | grep -E "TotalTime"
done
home
shot 01-home-empty

log "Settings before any permission"
long_press 540 1000
wait_text "Einstellungen"
shot 02-settings-setup
tap_text "Nächsten Termin anzeigen"
shot 02b-calendar-permission
tap_text "Allow" || problem "Android did not ask for the calendar"
wait_text "Einstellungen"
has_text "Nächsten Termin anzeigen" && problem "calendar still under 'Noch einrichten' after allowing it"

log "Granting permissions like a user would after reading the setup list"
adb shell appops set "$PKG" GET_USAGE_STATS allow
adb shell cmd notification allow_listener "$PKG/io.github.skavos.calmlauncher.data.notifications.CalmNotificationListener"
adb shell settings put secure enabled_accessibility_services "$PKG/io.github.skavos.calmlauncher.data.system.CalmAccessibilityService"
adb shell settings put secure accessibility_enabled 1
sleep 2
back
home
long_press 540 1000
wait_text "Favoriten"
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
# Clock first: Calendar may open a Google sign-in that Home does not leave cleanly.
for app in Clock Calendar; do has_text "$app" && { tap_text "$app"; break; }; done
# Again: the current choice is marked now.
tap_text "Nach rechts wischen"
shot 07b-swipe-picker-chosen
back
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

# Only looked at, never switched on: the CI clock may well be inside 23:00 – 7:00.
log "Night rest"
tap_text "Nachtruhe"
shot 10a-night
tap_text "Schlafzeiten"
tap_text "Licht aus"
shot 10b-night-time-picker
tap_text "Abbrechen"
back
back
# Last in settings: a new wallpaper makes Android rebuild Calm, which lands on the home screen.
tap_text "Mehr"
if tap_text "Sperrbildschirm in Calm-Farbe"; then
  shot 10c-lock-screen-dialog
  tap_text "Ersetzen" || problem "lock-screen dialog did not appear"
  sleep 3
fi
has_text "Suchen" || { back; tap_text "Fertig"; }
home
shot 11-home

log "Long-press on the first favourite"
dump
first_fav=$(python3 - "$OUT/ui.xml" <<'PY'
import re, sys, xml.etree.ElementTree as ET
root = ET.parse(sys.argv[1]).getroot()
best = None
for n in root.iter("node"):
    t = n.get("text", "")
    if t and not t.startswith("Suchen") and ":" not in t and "Bildschirmzeit" not in t:
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        if y1 > 1000 and (best is None or y1 < best[1]):
            best = ((x1 + x2) // 2, (y1 + y2) // 2)
print(*best) if best else sys.exit(1)
PY
) && { long_press $first_fav; shot 12-favorite-menu; back; } || problem "no favourite row found"

log "Search and A-Z list (swipe up)"
open_search
shot 13-az-list
log "Frame statistics while flinging the A-Z list (keyboard folds away on the first drag)"
adb shell dumpsys gfxinfo "$PKG" reset >/dev/null
# A swipe back to the top must never close the search, however brisk.
for i in 1 2 3; do
  adb shell input swipe 500 1100 500 300 100; sleep 0.8
  adb shell input swipe 500 500 500 1300 100; sleep 0.8
done
frame_stats
adb shell input swipe 500 1100 500 300 100; sleep 0.8
shot 14-az-list-scrolled
has_text "Calendar" && problem "Swiping through the list closed the search or did not scroll"
foreground | grep -q "$PKG" || problem "Flinging the list left Calm"

log "Frame statistics of pulling the search up and down again, five times"
home
adb shell dumpsys gfxinfo "$PKG" reset >/dev/null
for i in 1 2 3 4 5; do
  adb shell input swipe 540 1300 540 400 150; sleep 1.2
  adb shell input swipe 540 400 540 1300 150; sleep 1.2
done
frame_stats
wait_text "Suchen" 5 || { shot 14b-pull-failed; problem "Pulling the list down at its top did not lead home"; home; }
log "Turning the search round halfway: back at home, nothing opened"
adb shell input swipe 540 1300 540 1150 400
sleep 1
wait_text "Suchen" 5
open_search

log "Long-press in the list"
if has_text "Camera"; then
  long_press $(python3 "$DIR/find.py" "$OUT/ui.xml" "Camera")
  shot 15-list-menu
  has_text "App-Info" || problem "No menu after a long press in the list"
  back
else
  problem "The list was not there for the long press"
fi

log "Typing a distracting app quickly (needs >= 3 letters)"
has_text "App suchen oder rechnen" || problem "Search hint not visible to TalkBack"
tap_field
adb shell input text "chr"
shot 16-search-chr
has_text "chr" || problem "Fast typing lost letters (field does not show 'chr')"
has_text "Chrome" || problem "Chrome not offered for 'chr'"
adb shell dumpsys gfxinfo "$PKG" reset >/dev/null
adb shell input keyevent KEYCODE_ENTER
wait_text "Zurück zum Alltag" 10
foreground | grep -q "GateActivity" && problem "the pause came as a window of its own instead of in place"
shot 17-gate-start 0.5
sleep 11
log "Frame statistics of the breathing pause"
frame_stats
shot 18-gate-ready 0
tap_text "Trotzdem öffnen"
sleep 3
current=$(foreground)
echo "Foreground after 'Trotzdem öffnen': $current"
echo "$current" | grep -q "com.android.chrome" || problem "Chrome did not open after the pause"
home

if [ -n "$SECOND" ]; then
  log "Opening $SECOND_LABEL from outside Calm (accessibility catch-all)"
  adb shell monkey -p "$SECOND" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  wait_text "Zurück zum Alltag" 10
  shot 19-gate-from-outside 0.5
  tap_text "Zurück zum Alltag"
  sleep 1.5
  current=$(foreground)
  echo "Foreground after 'Zurück zum Alltag': $current"
  echo "$current" | grep -q "$PKG" || problem "'Zurück zum Alltag' did not return to Calm"
fi

log "Calculating in the search field, then clearing it"
home
open_search
adb shell input text "12+30"
shot 19b-search-calculation
has_text "= 42" || problem "12+30 is not calculated"
tap_text "Eingabe löschen"
has_text "App suchen oder rechnen" || problem "Clearing did not empty the search field"

log "Collected notifications via search"
home
open_search
adb shell input text "ben"
shot 20-search-ben
tap_text "Gesammelt"
wait_text "Nichts Neues." 10
shot 21-hub
back

log "Focus: settings page, start, home line, pause without a way through"
FOCUS_TILE="$PKG/io.github.skavos.calmlauncher.feature.focus.FocusTileService"
HUB_TILE="$PKG/io.github.skavos.calmlauncher.feature.hub.HubTileService"
home
long_press 540 1000
tap_text "Fokus"
shot 22-focus-page
# The system's own "add tile" dialog; the row disappears once the tile is in.
if tap_text "Als Taste oben in die Leiste"; then
  sleep 2
  shot 22b-add-tile-dialog 0
  tap_text "Add tile" exact 5 || problem "system 'add tile' dialog did not appear"
  sleep 1
  has_text "Als Taste oben in die Leiste" && problem "tile still offered after adding it"
else
  problem "tile not offered on the focus page"
fi
tap_text "Jetzt starten"
wait_text "Läuft bis" 10 prefix
shot 23-focus-running
back
tap_text "Fertig"
wait_text "Fokus bis" 10 prefix
shot 24-home-focus
open_search
tap_field
adb shell input text "chr"
adb shell input keyevent KEYCODE_ENTER
wait_text "Fokus läuft." 10
sleep 11
shot 25-gate-focus 0
has_text "Trotzdem öffnen" && problem "'Trotzdem öffnen' offered during focus"
tap_text "Zurück zum Alltag"
home

log "Quick Settings tiles"
# Re-adding puts both tiles on the first panel page, where a person sees them.
adb shell cmd statusbar remove-tile "$FOCUS_TILE"
adb shell cmd statusbar add-tile "$FOCUS_TILE"
adb shell cmd statusbar add-tile "$HUB_TILE"
adb shell cmd statusbar expand-settings
sleep 2
shot 26-quick-settings
# During focus the tile leads to the focus settings, where it can be ended deliberately.
# Tapped in the open panel, as a person would.
adb logcat -c || true
tap_text "Fokus" exact 5 || problem "focus tile not on the first panel page"
if ! wait_text "Früher beenden" 10; then
  problem "focus tile did not open the focus page during a session"
  adb logcat -d | grep -iE "CalmTile|TileService|BackgroundActivity|START u0" | tail -40 || true
fi
tap_text "Früher beenden"
wait_text "Jetzt starten" 10
shot 28-focus-ended
home
adb shell cmd statusbar expand-settings
sleep 2
tap_text "Gesammelt" exact 5 || problem "hub tile not on the first panel page"
wait_text "Nichts Neues." 10 && shot 27-hub-from-tile
home

log "Side swipe (right) opens the configured app"
home
adb shell input swipe 150 1200 950 1200 150
sleep 2
foreground
home

log "Double tap on free space locks the screen"
adb shell svc power stayon false
locked=false
for gap in 0.08 0.15 0.22; do
  adb shell "input tap 540 1000 & sleep $gap; input tap 540 1000"
  sleep 2
  if adb shell dumpsys power | grep -qE "mWakefulness=(Asleep|Dozing)"; then locked=true; echo "Locked (tap gap ${gap}s)"; break; fi
done
$locked || problem "Double tap did not lock the screen"
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 1

# --- What is next: the appointment, the three lines, the sleep times, the journal --------
# Needs the emulator's own clock, so it comes last. Two ordinary apps are renamed like the
# person's web apps; Calm finds those by their name as well.
# Like after a while with the phone away: Calm leaves the screen, so its minute starts anew.
set_time() {
  adb shell am start -a android.settings.SETTINGS >/dev/null
  adb shell cmd alarm set-time "$(date -u -d "$1" +%s)000" >/dev/null
  echo "clock of the device: $(adb shell date)"
  sleep 7
  home
  wait_text "$(date -u -d "$1" +%H:%M)"
}
# The dialog opens with the old name in its field.
rename_app() {
  home; open_search; tap_field
  adb shell input text "$1"
  wait_text "$1" 10 row || return 1
  long_press $(python3 "$DIR/find.py" "$OUT/ui.xml" "$1" row)
  tap_text "Umbenennen" || return 1
  adb shell input keyevent KEYCODE_MOVE_END
  for _ in $(seq 1 ${#1}); do adb shell input keyevent KEYCODE_DEL; done
  adb shell input text "$2"
  tap_text "Speichern"
}

log "What is next: settings page"
adb shell svc power stayon true
home
long_press 540 1000
tap_text "Was ansteht"
shot 30-upcoming
has_text "Kommt erst, wenn Klarheit in der App-Liste steht" || problem "missing web app is not mentioned"
has_text "Letzte Nacht eintragen" && problem "a line for a web app that is not there"
back
tap_text "Fertig"

log "Clock, calendar and stand-ins for the web apps"
adb root >/dev/null; adb wait-for-device; sleep 2
adb shell settings put global auto_time 0
rename_app "Clock" "Klarheit"
rename_app "Contacts" "Siebenschlafer"
DAY=$(date -u -d "next monday" +%Y-%m-%d) # neither evening belongs to a free day
NEXT=$(date -u -d "$DAY +1 day" +%Y-%m-%d)
ACCOUNT="caller_is_syncadapter=true&account_name=check&account_type=LOCAL"
adb shell "content insert --uri 'content://com.android.calendar/calendars?$ACCOUNT' --bind account_name:s:check --bind account_type:s:LOCAL --bind name:s:check --bind calendar_displayName:s:check --bind calendar_access_level:i:700 --bind ownerAccount:s:check --bind visible:i:1 --bind sync_events:i:1"
CAL=$(adb shell "content query --uri content://com.android.calendar/calendars --projection _id --where \"account_name='check'\"" | grep -oE "_id=[0-9]+" | head -1 | cut -d= -f2)
add_event() {
  adb shell "content insert --uri content://com.android.calendar/events --bind calendar_id:i:$CAL --bind title:s:$1 --bind dtstart:l:$(date -u -d "$2" +%s)000 --bind dtend:l:$(date -u -d "$3" +%s)000 --bind eventTimezone:s:UTC"
}
add_event Zahnarzt "$DAY 14:00" "$DAY 15:00"
add_event Kurs "$DAY 17:30" "$DAY 18:30"

log "Noon: the next appointment, no line, day background"
set_time "$DAY 12:00:05"
wait_text "14:00 Zahnarzt"
shot 31-home-noon
has_text "Tag abschließen" && problem "closing the day offered at noon"

log "18:10: a course is still on, so the day is not closed yet"
set_time "$DAY 18:10:05"
has_text "Tag abschließen" && problem "closing the day offered during an appointment"

log "19:00: closing the day; gone after the tap"
set_time "$DAY 19:00:05"
wait_text "Tag abschließen"
shot 32-home-evening
tap_text "Tag abschließen"
sleep 2
foreground | grep -q deskclock || problem "the line did not open its app"
home
has_text "Tag abschließen" && problem "the line is still there after the tap"

log "The two optional lines are off until switched on"
long_press 540 1000
tap_text "Was ansteht"
shot 32b-upcoming-optional
tap_text "Letzte Nacht eintragen"
tap_text "Licht aus"
back
tap_text "Fertig"

log "Sleep times handed over by a link"
adb shell "am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -d 'calm://zeiten?licht=22:45&auf=06:45&frei=6,7&licht_frei=23:45&auf_frei=07:45'" >/dev/null
wait_text "Zeiten aus Siebenschläfer"
shot 33-sleep-plan
tap_text "Übernehmen"
sleep 1
adb shell "am start -a android.intent.action.VIEW -d 'calm://zeiten?licht=99:99&auf=06:45'" >/dev/null
sleep 1
has_text "Übernehmen" && problem "a broken link was offered"

log "22:30: lights out"
set_time "$DAY 22:30:05"
wait_text "Licht aus ab" 12 prefix
shot 34-home-night
long_press 540 1000
tap_text "Was ansteht"
shot 35-upcoming-filled
tap_text "Schlafzeiten"
shot 36-sleep-times
back
back
tap_text "Mehr"
shot 37-more
back
tap_text "Fertig"

log "07:00: the diary; opening it by search settles it too"
set_time "$NEXT 07:00:05"
wait_text "Letzte Nacht eintragen"
shot 38-home-morning
open_search
tap_field
adb shell input text "siebe"
adb shell input keyevent KEYCODE_ENTER
sleep 2
home
has_text "Letzte Nacht eintragen" && problem "the diary line is still there after opening the app"

log "The journal"
adb shell cat "/data/data/$PKG/files/nutzung.csv" | tail -60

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
