#!/usr/bin/env bash
# Does Calm start at all? A home screen that crashes on start locks its owner out of the phone,
# so this comes before the walkthrough (run.sh):
#   1. updating from the published version in OLD (path to an APK), with its saved state,
#   2. every font size and display size Android offers.
# NEW is the APK to check, PKG the application id.
set -u

NEW=${NEW:?path to the APK}
OLD=${OLD:-}
PKG=${PKG:?application id}
OUT=ui-check-out
mkdir -p "$OUT"
FAILURES=0

log() { echo "### $*"; }
home() { adb shell input keyevent KEYCODE_HOME; }
crashes() { adb logcat -d -b crash | grep -c "Process: $PKG"; }

# Is Calm alive, in front and has it drawn its home screen?
check_start() {
  local name=$1 shown=
  for _ in $(seq 1 24); do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    if adb shell cat /sdcard/ui.xml 2>/dev/null | grep -q "package=\"$PKG\"[^>]*content-desc=\"Suchen\|text=\"Suchen[^>]*package=\"$PKG\""; then
      shown=yes
      break
    fi
    [ "$(crashes)" -gt 1 ] && break
    sleep 0.5
  done
  if [ "$(crashes)" -gt 0 ]; then
    echo "::error::$name: Calm crashed $(crashes) times"
    adb logcat -d -b crash | grep -m1 -A14 "Process: $PKG"
    FAILURES=$((FAILURES + 1))
  elif [ -z "$shown" ]; then
    echo "::error::$name: no home screen"
    adb shell cat /sdcard/ui.xml | head -c 1500
    FAILURES=$((FAILURES + 1))
  else
    echo "ok: $name"
  fi
  adb logcat -b crash -c
}

picture() {
  adb exec-out screencap -p > "$OUT/$1.png"
  convert "$OUT/$1.png" -resize 50% "$OUT/$1.small.png" && mv "$OUT/$1.small.png" "$OUT/$1.png"
  echo "::group::screen $1"
  echo "===SHOT $1==="
  base64 -w 120 "$OUT/$1.png"
  echo "===END==="
  echo "::endgroup::"
}

adb shell wm size 1080x2340
adb shell wm density 450
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard

make_home() { adb shell cmd role add-role-holder android.app.role.HOME "$PKG" 0; }

# The state of a screen is written down when another app covers it, and read by the version after.
update_from() {
  local where=$1
  adb uninstall "$PKG" >/dev/null 2>&1
  adb install -g "$OLD" >/dev/null || { echo "::error::the old version does not install"; FAILURES=$((FAILURES + 1)); return; }
  make_home
  home
  sleep 5
  if [ "$where" = settings ]; then
    adb shell input swipe 540 1000 540 1000 900
    sleep 3
  fi
  adb shell am start -a android.settings.SETTINGS >/dev/null
  sleep 3
  adb logcat -b crash -c
  # Going on would test the old version under the new one's name.
  adb install -r "$NEW" >/dev/null || { echo "::error::the update does not install"; exit 1; }
  sleep 1
  home
  sleep 4
  check_start "updated while $where was open"
}

if [ -n "$OLD" ]; then
  log "Updating from the published version"
  update_from home
  update_from settings
else
  adb install -g "$NEW" >/dev/null
  make_home
  home
  sleep 5
fi

log "Font sizes"
for font in 0.7 0.8 0.85 0.9 1.0 1.1 1.3 1.5 1.7 2.0; do
  adb shell settings put system font_scale "$font"
  sleep 1
  adb shell am force-stop "$PKG"
  home
  sleep 3
  check_start "font size $font"
  case $font in 0.8 | 2.0) picture "font-$font" ;; esac
done
adb shell settings put system font_scale 1.0

log "Display sizes, with small type"
adb shell settings put system font_scale 0.8
for density in 360 400 500 560; do
  adb shell wm density "$density"
  sleep 1
  adb shell am force-stop "$PKG"
  home
  sleep 3
  check_start "density $density"
done
adb shell wm density 450
adb shell settings put system font_scale 1.0
adb uninstall "$PKG" >/dev/null

echo "### Starts failed: $FAILURES"
[ "$FAILURES" -eq 0 ]
