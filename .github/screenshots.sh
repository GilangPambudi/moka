#!/usr/bin/env bash
set -u

PKG=dev.pambudi.moka
LINK='https://www.youtube.com/watch?v=aqz-KE-bpKQ'
CLIP_START=65
CLIP_END=100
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

# A y position for vertical swipes that is not on the range slider (it takes any drag).
safe_y() {
  local want="$1"
  if dump && read -r _ _ _ sy1 _ sy2 _ < <(find_xy '^Start .*End '); then
    if [ "$want" -gt $((sy1 - 80)) ] && [ "$want" -lt $((sy2 + 80)) ]; then
      if [ $((sy2 + 200)) -lt 1750 ]; then want=$((sy2 + 200)); else want=$((sy1 - 200)); fi
    fi
  fi
  echo "$want"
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

# Emulator only: the x86_64 emulator runs Moka's arm64 Python through ARM translation. The x86_64
# translation runner inherits the engine's LD_LIBRARY_PATH and refuses to start when an arm64 copy
# of a system library sits there. Move only those clashing files aside, inside the app data.
fix_engine() {
  local base="/data/data/$PKG/no_backup/youtubedl-android/packages"
  adb root >/dev/null 2>&1
  sleep 5
  adb wait-for-device
  local apkdir
  apkdir=$(adb shell pm path "$PKG" | head -1 | tr -d '\r' | sed 's/^package://; s#/base.apk$##')
  local libdir="$apkdir/lib/arm64"
  {
    echo "libdir $libdir"
    adb shell ls -la "$libdir"
    adb shell ls "$base"
    adb shell "ls -la $base/*/usr/lib | head -150"
  } > "$DBG/engine-files.txt" 2>&1
  local ldp="$base/python/usr/lib:$base/ffmpeg/usr/lib:$base/aria2c/usr/lib"
  local out lib
  for _ in $(seq 1 20); do
    out=$(adb shell "cd /data/local/tmp && LD_LIBRARY_PATH=$ldp PYTHONHOME=$base/python/usr HOME=$base/python/usr PYTHONDONTWRITEBYTECODE=1 $libdir/libpython.so -B -c 'print(40 + 2)'" 2>&1 | tr -d '\r')
    echo "$out" | head -5 >> "$DBG/engine-fix.txt"
    lib=$(echo "$out" | grep -o '"[^"]*" is for EM_AARCH64' | head -1 | cut -d'"' -f2)
    case "$lib" in
      "$base"/*) log "moving aside $lib"; adb shell mv "$lib" "$lib.x86emu" ;;
      *) break ;;
    esac
  done
  log "python check: $(echo "$out" | tail -1)"
  adb unroot >/dev/null 2>&1
  sleep 5
  adb wait-for-device
  sleep 2
}

fix_engine
PROBE=yes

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
  shot "04-settings-$mode"
  tap '^Clip$' lowest
  sleep 2

  [ "$PROBE" = yes ] || return 0
  log "sharing link"
  adb shell "am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '$LINK' -n $PKG/.MainActivity" >/dev/null
  local t=0 state=wait
  while [ "$t" -lt 480 ]; do
    if dump; then
      if find_xy '^Range$' >/dev/null; then state=ready; break; fi
      if find_xy '^Copy details$' >/dev/null; then state=failed; break; fi
    fi
    sleep 5; t=$((t + 7))
  done
  log "probe state: $state after ~${t}s"
  if [ "$state" != ready ]; then
    cp ui.xml "$DBG/probe-$mode.xml" 2>/dev/null
    adb exec-out screencap -p > "$DBG/probe-$mode.png"
    PROBE=no
    return 0
  fi
  sleep 9
  adb exec-out screencap -p > "$DBG/loaded-top-$mode.png"

  dump
  local ry
  read -r _ ry _ < <(find_xy '^Range$')
  local delta=$((ry - 220))
  while [ "$delta" -gt 60 ]; do
    local step=$delta
    [ "$step" -gt 1300 ] && step=1300
    swipe_v 1700 $((1700 - step - 25)) 1500
    delta=$((delta - step))
  done
  local ys
  ys=$(safe_y 900)
  swipe_v "$ys" $((ys + 170)) 800
  sleep 2

  dump
  local plan
  plan=$(python3 - "$DENSITY" "$CLIP_START" "$CLIP_END" <<'PY'
import re, sys, xml.etree.ElementTree as ET
dens, s, e = int(sys.argv[1]), int(sys.argv[2]), int(sys.argv[3])
root = ET.parse('ui.xml').getroot()
for n in root.iter('node'):
    d = n.get('content-desc') or ''
    m = re.match(r'Start (\S+), End (\S+)', d)
    if not m:
        continue
    x1, y1, x2, y2 = map(int, re.findall(r'-?\d+', n.get('bounds')))
    parts = [int(p) for p in m.group(2).split(':')]
    dur = 0
    for p in parts:
        dur = dur * 60 + p
    pad = 14 * dens / 160
    inner = (x2 - x1) - 2 * pad
    y = (y1 + y2) // 2
    sx0 = x1 + pad / 2
    sx1 = x1 + pad / 2 + (s + 0.5) / dur * inner
    ex0 = x2 - pad / 2
    ex1 = x1 + pad * 1.5 + (e + 0.5) / dur * inner
    print(int(sx0), int(sx1), int(ex0), int(ex1), y, dur)
    break
PY
)
  log "slider plan: $plan"
  if [ -n "$plan" ]; then
    read -r sx0 sx1 ex0 ex1 sy dur <<< "$plan"
    adb shell input swipe "$sx0" "$sy" "$sx1" "$sy" 1200
    sleep 2
    adb shell input swipe "$ex0" "$sy" "$ex1" "$sy" 1200
    sleep 6
  fi
  shot "03-clip-range-$mode"

  for _ in 1 2 3; do
    ys=$(safe_y 1300)
    swipe_v "$ys" $((ys + 800)) 600
  done
  sleep 4
  shot "02-clip-loaded-$mode"
}

pass light
pass dark
log "done"
