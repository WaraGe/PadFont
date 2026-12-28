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
#
# PadFont v0.2 auto-selects the app language from the device locale (ko on Korean devices,
# English for every other locale — the CI emulator is en-US). The expected UI strings below
# are picked from the device locale so the same checks pass on either default locale.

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

# PadFont v0.2 auto mode follows the device locale: Korean only on Korean devices, English on
# every other locale. Read the primary device locale and pick matching expected strings.
DEVICE_LOCALE=$(adb shell 'getprop persist.sys.locale; getprop ro.product.locale; settings get system system_locales' 2>/dev/null | tr -d '\r' | awk 'NF { print; exit }' || true)
case "$DEVICE_LOCALE" in
  ko|ko-*|ko_*) UI_LANG=ko ;;
  *) UI_LANG=en ;;
esac
log "device locale: '${DEVICE_LOCALE:-unknown}' -> expecting $UI_LANG UI strings"
if [ "$UI_LANG" = "ko" ]; then
  T_STATUS="상태 자세히 보기"
  T_FONT="내 문장 비교"
  T_SCOPE="적용 범위"
  T_APPLY="복구 · 다시 적용"
  T_NEED_ROOT="임시 루팅(su)이 필요해요"
  T_REFRESH="전체 상태 다시 확인"
  T_ACTION="폰트 고르기"
  T_ROOT_ITEM="임시 루팅 (su)"
  T_STORAGE_ITEM="마운트 · 폴더 쓰기"
  T_FONT_ITEM="적용 폰트 · 백업"
  T_THEME_TO_LIGHT="라이트 테마로 전환"
  T_THEME_TO_DARK="다크 테마로 전환"
  T_LANG_TITLE="언어"
  T_LANG_AUTO="자동 (기기 언어)"
  T_TAB_HOME="홈"
  T_TAB_SETTINGS="설정"
else
  T_STATUS="Status details"
  T_FONT="Compare my sentence"
  T_SCOPE="Apply scope"
  T_APPLY="Recovery & re-apply"
  T_NEED_ROOT="Temporary root needed"
  T_REFRESH="Re-check all status"
  T_ACTION="Choose font"
  T_ROOT_ITEM="Temporary root (su)"
  T_STORAGE_ITEM="Mount · folder write"
  T_FONT_ITEM="Applied font · backup"
  T_THEME_TO_LIGHT="Switch to light theme"
  T_THEME_TO_DARK="Switch to dark theme"
  T_LANG_TITLE="Language"
  T_LANG_AUTO="Auto (device language)"
  T_TAB_HOME="Home"
  T_TAB_SETTINGS="Settings"
fi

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
# v1.2.7: the Home tab shows the hero (no-root state), the single CTA and four divider-row
# accordions (status details / compare / scope / recovery) — the checklist lives inside the
# "상태 자세히 보기" accordion.
$CHECK require "$OUT/ui-home-dark.xml" "PadFont" "$T_STATUS" "$T_FONT" "$T_SCOPE" "$T_APPLY" "$T_NEED_ROOT"
$CHECK require "$OUT/ui-home-dark.xml" "$T_REFRESH" "$T_ACTION" "$T_TAB_HOME" "$T_TAB_SETTINGS"
# Default theme is dark, so the header button offers switching to light.
$CHECK require "$OUT/ui-home-dark.xml" "$T_THEME_TO_LIGHT"
log "open Settings tab -> divider-row accordions"
POS=$($CHECK center-desc "$OUT/ui-home-dark.xml" "$T_TAB_SETTINGS")
read -r TAPX TAPY <<< "$POS"
adb shell input tap "$TAPX" "$TAPY"
sleep 4
screenshot "$OUT/ui-settings-dark.png"
dump_ui "$OUT/ui-settings-dark.xml"
# Language and update accordions live in the Settings tab (collapsed by default).
$CHECK require "$OUT/ui-settings-dark.xml" "$T_LANG_TITLE" "$T_TAB_HOME" "$T_TAB_SETTINGS"

log "back to Home tab"
POS=$($CHECK center-desc "$OUT/ui-settings-dark.xml" "$T_TAB_HOME")
read -r TAPX TAPY <<< "$POS"
adb shell input tap "$TAPX" "$TAPY"
sleep 4
screenshot "$OUT/ui-home-return.png"
dump_ui "$OUT/ui-home-return.xml"
$CHECK require "$OUT/ui-home-return.xml" "$T_STATUS" "$T_FONT"

log "expand status accordion -> readiness rows -> per-item re-check"
POS=$($CHECK center-text "$OUT/ui-home-return.xml" "$T_STATUS")
read -r TAPX TAPY <<< "$POS"
adb shell input tap "$TAPX" "$TAPY"
sleep 3
dump_ui "$OUT/ui-status-panel.xml"
$CHECK require "$OUT/ui-status-panel.xml" "$T_ROOT_ITEM" "$T_STORAGE_ITEM" "$T_FONT_ITEM" "SELinux"
POS=$($CHECK center-text "$OUT/ui-status-panel.xml" "$T_ROOT_ITEM")
read -r TAPX TAPY <<< "$POS"
adb shell input tap "$TAPX" "$TAPY"
sleep 4
PID=$(adb shell pidof "$PKG" | tr -d '\r' || true)
[ -n "$PID" ] || { log "app process died after readiness row tap"; exit 1; }
screenshot "$OUT/ui-check-root.png"
dump_ui "$OUT/ui-check-root.xml"
$CHECK require "$OUT/ui-check-root.xml" "$T_REFRESH" "$T_NEED_ROOT"

log "toggle dark -> light"
POS=$($CHECK center-desc "$OUT/ui-home-return.xml" "$T_THEME_TO_LIGHT")
read -r TAPX TAPY <<< "$POS"
adb shell input tap "$TAPX" "$TAPY"
sleep 4
PID=$(adb shell pidof "$PKG" | tr -d '\r' || true)
[ -n "$PID" ] || { log "app process died after theme toggle"; exit 1; }
screenshot "$OUT/ui-home-light.png"
dump_ui "$OUT/ui-home-light.xml"
$CHECK require "$OUT/ui-home-light.xml" "$T_THEME_TO_DARK"

log "relaunch keeps light theme (SharedPreferences)"
adb shell am force-stop "$PKG"
sleep 1
adb shell am start -W -n "$ACTIVITY" >/dev/null
sleep 5
dump_ui "$OUT/ui-relaunch-light.xml"
$CHECK require "$OUT/ui-relaunch-light.xml" "$T_THEME_TO_DARK"

log "toggle light -> dark"
POS=$($CHECK center-desc "$OUT/ui-relaunch-light.xml" "$T_THEME_TO_DARK")
read -r TAPX TAPY <<< "$POS"
adb shell input tap "$TAPX" "$TAPY"
sleep 4
screenshot "$OUT/ui-home-dark-again.png"
dump_ui "$OUT/ui-home-dark-again.xml"
$CHECK require "$OUT/ui-home-dark-again.xml" "$T_THEME_TO_LIGHT"

log "tablet-width layout (800dp wide) + scroll"
adb shell wm size 1600x2560
adb shell wm density 320
sleep 4
screenshot "$OUT/ui-tablet-dark.png"
dump_ui "$OUT/ui-tablet-dark.xml"
$CHECK require "$OUT/ui-tablet-dark.xml" "PadFont" "$T_STATUS" "$T_FONT"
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
