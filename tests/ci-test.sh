#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# Syntax + offline checks for the CI emulator smoke-test helpers (no emulator needed).
set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

passes=0
fails=0
ok() { passes=$((passes + 1)); echo "  ok: $1"; }
fail() { fails=$((fails + 1)); echo "  FAIL: $1" >&2; }

echo "[1] shell syntax"
if command -v bash >/dev/null 2>&1; then
  if bash -n ci/emulator-smoke.sh; then ok "bash -n emulator-smoke.sh"; else fail "bash -n emulator-smoke.sh"; fi
else
  fail "bash not found (emulator-smoke.sh needs bash)"
fi
if sh -n tests/ci-test.sh; then ok "sh -n ci-test.sh"; else fail "sh -n ci-test.sh"; fi

echo "[2] ci/build.yml contains the emulator job + KVM steps"
BUILD=ci/build.yml
SMOKE=ci/emulator-smoke.sh
for needle in "emulator-ui-smoke" "reactivecircus/android-emulator-runner@v2" "api-level: 35" "x86_64" "google_apis" "swiftshader_indirect" "upload-artifact"; do
  if grep -qF "$needle" "$BUILD"; then ok "build.yml has: $needle"; else fail "build.yml missing: $needle"; fi
done
for needle in "adb install -r" "am start -W" "screencap" "logcat -d -b crash" "wm size"; do
  if grep -qF "$needle" "$SMOKE"; then ok "emulator-smoke.sh has: $needle"; else fail "emulator-smoke.sh missing: $needle"; fi
done
if grep -qF "ci/emulator-smoke.sh" "$BUILD" && grep -qF "ui-artifacts/" "$BUILD"; then
  ok "build.yml runs the smoke script and uploads ui-artifacts"
else
  fail "build.yml smoke script / artifacts wiring"
fi

echo "[3] emulator-ui-check.py against a synthetic uiautomator dump"
if command -v python3 >/dev/null 2>&1; then
  FIX=tests/emulator-ui-sample.xml
  if python3 ci/emulator-ui-check.py require "$FIX" "PadFont" "지금 상태" "폰트 선택" "임시 루팅이 필요해요" >/dev/null; then
    ok "require accepts present text"
  else
    fail "require rejected present text"
  fi
  if python3 ci/emulator-ui-check.py require "$FIX" "없는 문구" >/dev/null 2>&1; then
    fail "require accepted missing text"
  else
    ok "require rejects missing text"
  fi
  POS=$(python3 ci/emulator-ui-check.py center-desc "$FIX" "라이트 테마로 전환" 2>/dev/null)
  if [ "$POS" = "1044 84" ]; then ok "center-desc prints tap coordinates: $POS"; else fail "center-desc got: '$POS'"; fi
  if python3 ci/emulator-ui-check.py center-desc "$FIX" "없는 버튼" >/dev/null 2>&1; then
    fail "center-desc accepted missing content-desc"
  else
    ok "center-desc rejects missing content-desc"
  fi
else
  echo "  skip: python3 not available"
fi

echo "[4] pipefail-safe checks in emulator-smoke.sh"
# grep -q exits at the first match; piping a large adb dump into it under pipefail lets adb hit
# SIGPIPE and the pipeline reports a false failure (or hides a crash match).
if grep -qE '\|[[:space:]]*grep -q' "$SMOKE"; then
  fail "emulator-smoke.sh pipes into grep -q under pipefail (SIGPIPE false failure)"
else
  ok "emulator-smoke.sh avoids piping into grep -q"
fi
for needle in 'activities-final.txt' 'crash-final.txt'; do
  if grep -qF "$needle" "$SMOKE"; then ok "emulator-smoke.sh has: $needle"; else fail "emulator-smoke.sh missing: $needle"; fi
done

echo "[5] MainActivity state restore + back guard + footer version + manifest version"
MAIN=src/dev/warage/padfont/MainActivity.java
if grep -qF 'out.putString("pickedError", pickedError);' "$MAIN" && grep -qF 'pickedError = state.getString("pickedError");' "$MAIN"; then
  ok "pickedError survives recreate (saved + restored)"
else
  fail "pickedError is not saved/restored in MainActivity"
fi
if awk '/public void onBackPressed\(\)/{f=1} f&&/if \(busy\)/{found=1} f&&/super\.onBackPressed\(\)/{f=0} END{exit found?0:1}' "$MAIN"; then
  ok "back is blocked while a root action is running"
else
  fail "MainActivity onBackPressed has no busy guard"
fi
if grep -qF 'private String versionLabel() {' "$MAIN" && grep -qF 'getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0))' "$MAIN" && ! grep -qF 'PadFont v0.' "$MAIN"; then
  ok "footer version is read from the installed package, never a hand-edited literal"
else
  fail "footer version is still a hard-coded literal (or versionLabel is missing)"
fi
if grep -qF '(ver.isEmpty() ? "" : " " + ver)' "$MAIN"; then
  ok "footer caption appends the package version label"
else
  fail "footer caption does not use the package version label"
fi
if awk '/protected void onResume\(\)/{f=1} f&&/if \(firstResume\)/{seen=1} f&&/!busy && !statusLoading\) refreshStatusQuiet\(\);/{ref=1} f&&/^  }/{f=0} END{exit seen&&ref?0:1}' "$MAIN"; then
  ok "status is re-read quietly when the app returns to the foreground"
else
  fail "MainActivity has no onResume quiet status refresh"
fi
if awk '/private void runSoftReboot\(\)/{f=1} f&&/notice = null;/{n=1} f&&/problem = null;/{p=1} f&&/render\(\);/{f=0} END{exit n&&p?0:1}' "$MAIN"; then
  ok "soft reboot clears stale result/error callouts"
else
  fail "runSoftReboot leaves previous notice/problem on screen"
fi
if grep -qF 'android:configChanges="uiMode|orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden|fontScale|density|locale|layoutDirection"' AndroidManifest.xml; then
  ok "MainActivity keeps busy state across font scale / display size / locale changes (no recreation)"
else
  fail "configChanges lacks fontScale|density|locale|layoutDirection: a background config change destroys the activity mid-apply and lets a second apply overlap the running su script"
fi
if grep -qF 'android:versionName="0.1.7"' AndroidManifest.xml && grep -qF 'android:versionCode="8"' AndroidManifest.xml; then
  ok "manifest version 0.1.7 / code 8"
else
  fail "manifest version is not 0.1.7 / code 8"
fi

echo ""
if [ "$fails" -gt 0 ]; then
  echo "FAIL: CI helper tests ($passes passed, $fails failed)" >&2
  exit 1
fi
echo "PASS: CI helper tests ($passes checks)"
