#!/usr/bin/env bash
set -u

PKG=dev.pambudi.moka
OUT="shots/api${API_LEVEL:-34}"
DBG="$OUT/debug"
mkdir -p "$OUT" "$DBG"
exec > >(tee -a "$DBG/script.log") 2>&1

log() { echo "[$(date +%H:%M:%S)] $*"; }

dump_raw() {
  rm -f ui.xml
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml ui.xml >/dev/null 2>&1
  [ -s ui.xml ]
}

# System "isn't responding" dialogs cover the app on a busy emulator: wait for Moka, close anything else.
dump() {
  dump_raw || return 1
  if grep -qE "isn(&apos;|')t responding" ui.xml; then
    local btn='^Close app$'
    grep -qE "Moka isn(&apos;|')t responding" ui.xml && btn='^Wait$'
    local cx cy
    if read -r cx cy _ < <(find_xy "$btn"); then
      log "dismissing an ANR dialog with /$btn/"
      adb shell input tap "$cx" "$cy"
      sleep 3
      demo
    fi
    dump_raw || return 1
  fi
  return 0
}

# Prints "cx cy x1 y1 x2 y2 desc" of the node whose text or content-desc matches the regex.
find_xy() {
  python3 - "$1" "${2:-first}" <<'PY'
import re, sys, xml.etree.ElementTree as ET
pat = re.compile(sys.argv[1]); pick = sys.argv[2]
try:
    root = ET.parse('ui.xml').getroot()
except Exception:
    sys.exit(1)
hits = []
for n in root.iter('node'):
    t = n.get('text') or ''; d = n.get('content-desc') or ''
    if pat.search(t) or pat.search(d):
        x1, y1, x2, y2 = map(int, re.findall(r'-?\d+', n.get('bounds', '')))
        if x2 > x1 and y2 > y1:
            hits.append(((x1 + x2) // 2, (y1 + y2) // 2, x1, y1, x2, y2, (t or d).replace(' ', '_')))
if not hits:
    sys.exit(1)
h = hits[0]
if pick == 'last':
    h = hits[-1]
elif pick == 'lowest':
    h = max(hits, key=lambda v: v[1])
print(*h)
PY
}

wait_for() {
  local pat="$1" timeout="${2:-30}" t=0
  while [ "$t" -lt "$timeout" ]; do
    if dump && find_xy "$pat" >/dev/null; then return 0; fi
    sleep 2; t=$((t + 3))
  done
  log "timeout waiting for /$pat/"
  return 1
}

tap() {
  local pat="$1" pick="${2:-first}"
  wait_for "$pat" "${3:-30}" || return 1
  read -r cx cy _ < <(find_xy "$pat" "$pick")
  log "tap /$pat/ at $cx,$cy"
  adb shell input tap "$cx" "$cy"
  sleep 2
}

demo() {
  local b="am broadcast -a com.android.systemui.demo -e command"
  adb shell "$b enter" >/dev/null
  adb shell "$b clock -e hhmm 0941" >/dev/null
  adb shell "$b battery -e level 100 -e plugged false" >/dev/null
  adb shell "$b network -e wifi show -e level 4" >/dev/null
  adb shell "$b network -e mobile show -e datatype none -e level 4" >/dev/null
  adb shell "$b notifications -e visible false" >/dev/null
}

night() {
  adb shell cmd uimode night "$1"
  sleep 4
  demo
  sleep 1
}

launch() {
  adb shell am force-stop "$PKG"
  sleep 1
  adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 6
}

shot() {
  if adb shell dumpsys input_method | grep -q 'mInputShown=true'; then
    adb shell input keyevent 4
    sleep 1
  fi
  sleep 1
  adb exec-out screencap -p > "$OUT/$1.png"
  dump && cp ui.xml "$DBG/$1.xml"
  log "captured $1"
}

finish() {
  log "collecting logs"
  adb logcat -d > "$DBG/logcat.txt" 2>/dev/null
  adb logcat -b crash -d > "$DBG/crash.txt" 2>/dev/null
  adb exec-out screencap -p > "$DBG/last.png" 2>/dev/null
  dump && cp ui.xml "$DBG/last-ui.xml"
}
trap finish EXIT

swipe_v() {
  log "swipe y $1 -> $2"
  adb shell input swipe 540 "$1" 540 "$2" "${3:-1200}"
  sleep 2
}

adb wait-for-device
log "device sdk $(adb shell getprop ro.build.version.sdk) abilist $(adb shell getprop ro.product.cpu.abilist)"
{ adb shell getprop | grep -i -E 'native.bridge|abilist|version.sdk'; adb shell ls /proc/sys/fs/binfmt_misc; } > "$DBG/props.txt" 2>&1
DENSITY=$(adb shell wm density | grep -o '[0-9]*' | tail -1)
log "density $DENSITY"

APK=$(ls apk/*.apk | head -1)
log "installing $APK"
if ! adb install -r -g "$APK"; then
  log "install failed"
  exit 1
fi

adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural
adb shell settings put global hide_error_dialogs 1
adb shell settings put global sysui_demo_allowed 1
sleep 3
demo

# Onboarding (first start only).
night no
launch
if wait_for '^Welcome to Moka$' 90; then
  sleep 2
  shot 00-onboarding-light
  night yes
  wait_for '^Welcome to Moka$' 30 && sleep 2 && shot 00-onboarding-dark
  night no
  wait_for '^Welcome to Moka$' 30
  tap '^Next$'
  ready=no
  retries=0
  for _ in $(seq 1 100); do
    if dump; then
      if find_xy '^Ready$' >/dev/null; then ready=yes; break; fi
      if find_xy '^Failed$' >/dev/null; then
        cp ui.xml "$DBG/engine-failed-$retries.xml"
        adb exec-out screencap -p > "$DBG/engine-failed-$retries.png"
        log "engine failed"
        retries=$((retries + 1))
        [ "$retries" -gt 2 ] && break
        tap '^Try again$'
      fi
    fi
    sleep 5
  done
  log "engine ready: $ready"
  adb exec-out screencap -p > "$DBG/engine-step.png"
  [ "$ready" = yes ] || exit 1
  tap '^Next$'
  tap '^Get started$'
else
  log "no onboarding shown"
fi

pass() {
  local mode="$1"
  log "=== $mode pass ==="
  if [ "$mode" = dark ]; then night yes; else night no; fi
  launch
  wait_for 'Paste or share a link' 60
  sleep 3
  shot "01-home-$mode"

  tap '^Settings$' lowest
  wait_for '^Appearance$' 30
  sleep 3
  shot "02-settings-$mode"

  swipe_v 1700 700 1500
  sleep 2
  tap '^yt-dlp'
  wait_for 'Nothing goes through a server' 30
  sleep 3
  shot "03-engine-$mode"
  adb shell input keyevent 4
  sleep 2
}

pass light
pass dark
log "done"
