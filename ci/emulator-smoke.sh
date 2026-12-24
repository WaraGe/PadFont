#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# PadFont Android emulator UI smoke test.
# Runs inside reactivecircus/android-emulator-runner (`script:` step) on a GitHub runner
# with KVM. Requires a debug-signed APK at $PADFONT_APK (default: PadFont-emulator.apk).
#
# What it proves on a real Android framework (no root / no `su` on the emulator):
#   1. MainActivity launches without a crash and renders its cards in dark theme.
#   2. With no `su` binary the app reports the denied/required-root state instead of crashing.
#   3. Tapping the theme button switches to light theme (recreate) and the choice survives
#      force-stop + relaunch (SharedPreferences persistence).
#   4. The tablet-width layout (>=600dp via wm size/density) renders and scrolls.
#   5. The crash logcat buffer stays free of PadFont fatal exceptions.
# Artifacts (screenshots, UI dumps, logcat, crash log) are written to $PADFONT_UI_OUT.

set -euo pipefail

APK="${PADFONT_APK:-PadFont-emulator.apk}"
PKG="dev.warage.padfont"
ACTIVITY="$PKG/.MainActivity"
OUT="${PADFONT_UI_OUT:-ui-artifacts}"
CHECK="python3 ci/emulator-ui-check.py"
mkdir -p "$OUT"

log() { echo "[smoke] $*"; }

screenshot() {
  adb exec-out screencap -p > "$1"
  [ -s "$1" ] || { echo "[smoke] screenshot is empty: $1" >&2; return 1; }
}

dump_ui() {
  local dest="$1" i
  for i in 1 2 3 4 5 6; do
    adb shell rm -f /sdcard/window.xml >/dev/null 2>&1 || true
    adb shell uiautomator dump /sdcard/window.xml >/dev/null 2>&1 || true
    if adb pull /sdcard/window.xml "$dest" >/dev/null 2>&1 && [ -s "$dest" ]; then
      return 0
    fi
    sleep 2
  done
  echo "[smoke] could not dump UI hierarchy to $dest" >&2
  return 1
}

cleanup() {
  rc=$?
  set +e
  log "collecting artifacts (rc=$rc)"
  adb logcat -d > "$OUT/logcat.txt" 2>/dev/null
  adb logcat -d -b crash > "$OUT/crash.txt" 2>/dev/null
  adb shell dumpsys activity activities > "$OUT/activities.txt" 2>/dev/null
  adb shell pidof "$PKG" > "$OUT/pidof.txt" 2>/dev/null
  adb exec-out screencap -p > "$OUT/ui-final.png" 2>/dev/null
  # Scope crash judgment to this package: the emulator image can log unrelated system-process
  # FATAL EXCEPTIONs in the crash buffer, which must not fail PadFont's smoke test.
  if [ -s "$OUT/crash.txt" ] && grep -qF "$PKG" "$OUT/crash.txt"; then
    log "crash buffer mentions $PKG"
    [ "$rc" -eq 0 ] && rc=1
  fi
  if [ "$rc" -eq 0 ]; then log "PASS"; else log "FAIL (rc=$rc)"; fi
  exit "$rc"
}
trap cleanup EXIT

log "waiting for emulator"
adb wait-for-device
for i in $(seq 1 60); do
  if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; then break; fi
  sleep 5
done
[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] || {
  log "emulator did not finish booting"
  exit 1
}
adb shell svc power stayon true >/dev/null 2>&1 || true
adb shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1 || true
adb shell wm dismiss-keyguard >/dev/null 2>&1 || true

log "installing $APK"
adb install -r "$APK"
adb logcat -c || true
adb logcat -b crash -c || true

log "cold launch"
adb shell am start -W -n "$ACTIVITY" | tee "$OUT/am-start.txt"
sleep 6
PID=$(adb shell pidof "$PKG" | tr -d '\r' || true)
[ -n "$PID" ] || { log "app process is not alive after launch"; exit 1; }
screenshot "$OUT/ui-home-dark.png"
dump_ui "$OUT/ui-home-dark.xml"
# UI renders the readiness checklist + cards and the no-root state (emulator has no `su`).
$CHECK require "$OUT/ui-home-dark.xml" "PadFont" "지금 상태" "폰트 선택" "적용 범위" "실행" "임시 루팅이 필요해요"
$CHECK require "$OUT/ui-home-dark.xml" "다시 확인" "조치 필요" "임시 루팅 (su)" "마운트 · 폴더 쓰기" "적용 폰트 · 백업" "SELinux"
# Default theme is dark, so the header button offers switching to light.
$CHECK require "$OUT/ui-home-dark.xml" "라이트 테마로 전환"

log "tap readiness row -> per-item re-check"
POS=$($CHECK center-text "$OUT/ui-home-dark.xml" "임시 루팅 (su)")
read -r TAPX TAPY <<< "$POS"
adb shell input tap "$TAPX" "$TAPY"
sleep 4
PID=$(adb shell pidof "$PKG" | tr -d '\r' || true)
[ -n "$PID" ] || { log "app process died after readiness row tap"; exit 1; }
screenshot "$OUT/ui-check-root.png"
dump_ui "$OUT/ui-check-root.xml"
$CHECK require "$OUT/ui-check-root.xml" "다시 확인" "임시 루팅이 필요해요"

log "toggle dark -> light"
POS=$($CHECK center-desc "$OUT/ui-home-dark.xml" "라이트 테마로 전환")
read -r TAPX TAPY <<< "$POS"
adb shell input tap "$TAPX" "$TAPY"
sleep 4
PID=$(adb shell pidof "$PKG" | tr -d '\r' || true)
[ -n "$PID" ] || { log "app process died after theme toggle"; exit 1; }
screenshot "$OUT/ui-home-light.png"
dump_ui "$OUT/ui-home-light.xml"
$CHECK require "$OUT/ui-home-light.xml" "다크 테마로 전환"

log "relaunch keeps light theme (SharedPreferences)"
adb shell am force-stop "$PKG"
sleep 1
adb shell am start -W -n "$ACTIVITY" >/dev/null
sleep 5
dump_ui "$OUT/ui-relaunch-light.xml"
$CHECK require "$OUT/ui-relaunch-light.xml" "다크 테마로 전환"

log "toggle light -> dark"
POS=$($CHECK center-desc "$OUT/ui-relaunch-light.xml" "다크 테마로 전환")
read -r TAPX TAPY <<< "$POS"
adb shell input tap "$TAPX" "$TAPY"
sleep 4
screenshot "$OUT/ui-home-dark-again.png"
dump_ui "$OUT/ui-home-dark-again.xml"
$CHECK require "$OUT/ui-home-dark-again.xml" "라이트 테마로 전환"

log "tablet-width layout (800dp wide) + scroll"
adb shell wm size 1600x2560
adb shell wm density 320
sleep 4
screenshot "$OUT/ui-tablet-dark.png"
dump_ui "$OUT/ui-tablet-dark.xml"
$CHECK require "$OUT/ui-tablet-dark.xml" "PadFont" "지금 상태" "폰트 선택"
adb shell input swipe 800 2100 800 500 300 || true
sleep 2
screenshot "$OUT/ui-tablet-scrolled.png"
dump_ui "$OUT/ui-tablet-scrolled.xml"
# After scrolling only the fixed top bar is guaranteed to be on screen; the screenshot is kept
# for visual review of the lower cards (SCOPE / APPLY / GUIDE).
$CHECK require "$OUT/ui-tablet-scrolled.xml" "PadFont"
adb shell wm size reset
adb shell wm density reset
sleep 2

log "final health checks"
PID=$(adb shell pidof "$PKG" | tr -d '\r' || true)
[ -n "$PID" ] || { log "app process is not alive at the end"; exit 1; }
# Write the dumps to files before grepping: under `set -o pipefail`, piping a large adb dump into
# `grep -q` lets grep exit at the first match, adb hits SIGPIPE, and the pipeline reports a false
# failure (or hides a real crash match).
adb shell dumpsys activity activities > "$OUT/activities-final.txt" 2>/dev/null || true
grep -q "$PKG" "$OUT/activities-final.txt" || { log "activity no longer in activity stack"; exit 1; }
# Crash judgment is package-scoped: only entries naming PadFont fail the test. Unrelated system
# FATAL EXCEPTION lines in the emulator image's crash buffer are ignored.
adb logcat -d -b crash > "$OUT/crash-final.txt" 2>/dev/null || true
if grep -qF "$PKG" "$OUT/crash-final.txt"; then
  log "crash buffer mentions $PKG"
  exit 1
fi
# A FATAL EXCEPTION in the main logcat only counts when its "Process: <pkg>" line is PadFont.
adb logcat -d > "$OUT/logcat-final.txt" 2>/dev/null || true
if grep -qF "Process: $PKG" "$OUT/logcat-final.txt"; then
  log "FATAL EXCEPTION for $PKG found in logcat"
  grep -n -A8 "Process: $PKG" "$OUT/logcat-final.txt" || true
  exit 1
fi
log "all emulator UI checks passed"
