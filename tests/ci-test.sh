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
  if python3 ci/emulator-ui-check.py require "$FIX" "다시 확인" "0/4 · 조치 필요" "임시 루팅 (su)" "마운트 · 폴더 쓰기" "적용 폰트 · 백업" "SELinux" >/dev/null; then
    ok "require accepts readiness checklist text"
  else
    fail "require rejected readiness checklist text"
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
  TPOS=$(python3 ci/emulator-ui-check.py center-text "$FIX" "임시 루팅 (su)" 2>/dev/null)
  if [ "$TPOS" = "410 550" ]; then ok "center-text prints tap coordinates: $TPOS"; else fail "center-text got: '$TPOS'"; fi
  if python3 ci/emulator-ui-check.py center-text "$FIX" "없는 문구" >/dev/null 2>&1; then
    fail "center-text accepted missing text"
  else
    ok "center-text rejects missing text"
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
for needle in 'activities-final.txt' 'crash-final.txt' 'logcat-final.txt'; do
  if grep -qF "$needle" "$SMOKE"; then ok "emulator-smoke.sh has: $needle"; else fail "emulator-smoke.sh missing: $needle"; fi
done

echo "[4b] smoke crash checks are scoped to PadFont"
# Only crash entries that name this package may fail the smoke test, so an unrelated
# system-process FATAL EXCEPTION on the emulator image does not cause a false failure.
if grep -qF 'grep -qE "FATAL EXCEPTION|$PKG"' "$SMOKE"; then
  fail "emulator-smoke.sh still matches every FATAL EXCEPTION (not package-scoped)"
else
  ok "emulator-smoke.sh does not match unrelated FATAL EXCEPTION lines"
fi
if grep -qF 'grep -qF "$PKG" "$OUT/crash.txt"' "$SMOKE" && grep -qF 'grep -qF "$PKG" "$OUT/crash-final.txt"' "$SMOKE"; then
  ok "crash buffer checks only match entries naming dev.warage.padfont"
else
  fail "crash buffer checks are not scoped to dev.warage.padfont"
fi
if grep -qF 'grep -qF "Process: $PKG" "$OUT/logcat-final.txt"' "$SMOKE"; then
  ok "logcat FATAL check is scoped with Process: dev.warage.padfont"
else
  fail "logcat FATAL check does not use Process: dev.warage.padfont"
fi
if grep -qF 'center-text "$OUT/ui-home-dark.xml" "임시 루팅 (su)"' "$SMOKE"; then
  ok "smoke test taps a readiness row for a per-item re-check"
else
  fail "smoke test does not tap a readiness checklist row"
fi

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
if awk '/protected void onResume\(\)/{f=1} f&&/if \(firstResume\)/{seen=1} f&&/checkingItem == null\) refreshStatusQuiet\(\);/{ref=1} f&&/^  }/{f=0} END{exit seen&&ref?0:1}' "$MAIN"; then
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
if grep -qF 'android:versionName="0.1.8"' AndroidManifest.xml && grep -qF 'android:versionCode="9"' AndroidManifest.xml; then
  ok "manifest version 0.1.8 / code 9"
else
  fail "manifest version is not 0.1.8 / code 9"
fi
if grep -qF '<uses-permission' AndroidManifest.xml; then
  fail "manifest declares a permission (PadFont must stay at zero permissions)"
else
  ok "manifest declares zero permissions"
fi

echo "[6] readiness checklist UI + per-item re-check guards"
READ=src/dev/warage/padfont/Readiness.java
VIEWS=src/dev/warage/padfont/Views.java
REPO=src/dev/warage/padfont/FontRepository.java
if grep -qF 'ITEM_ROOT = "root"' "$READ" && grep -qF 'ITEM_STORAGE = "storage"' "$READ" && grep -qF 'ITEM_FONT = "font"' "$READ" && grep -qF 'ITEM_SELINUX = "selinux"' "$READ"; then
  ok "Readiness defines the four checklist items"
else
  fail "Readiness checklist items are missing"
fi
for needle in '"임시 루팅 (su)"' '"마운트 · 폴더 쓰기"' '"적용 폰트 · 백업"' '"SELinux"' '"확인 중…"'; do
  if grep -qF "$needle" "$READ"; then ok "Readiness label/text: $needle"; else fail "Readiness missing: $needle"; fi
done
if grep -qF 'passed + "/" + total + " 준비됨"' "$READ"; then
  ok "Readiness summary badge is N/M 준비됨"
else
  fail "Readiness summary badge missing N/M 준비됨"
fi
if grep -qF 'Readiness.overall(status, statusLoading)' "$MAIN" && grep -qF 'Views.levelPill(this, summary.level, summary.badge)' "$MAIN"; then
  ok "STATUS card shows the summary badge at the top"
else
  fail "STATUS card has no summary badge"
fi
if grep -qF 'Readiness.evaluate(item, status, checking)' "$MAIN" && grep -qF 'Views.checkRow(stCard, item, chk, checking, () -> onItemCheckClick(item))' "$MAIN"; then
  ok "STATUS card renders every checklist item as a tappable row"
else
  fail "checklist rows are not wired to Readiness.evaluate / Views.checkRow"
fi
if grep -qF 'private void onItemCheckClick(String item) {' "$MAIN" && grep -qF 'if (busy || statusLoading || checkingItem != null) return;' "$MAIN" && grep -qF 'repo.check(item, base)' "$MAIN"; then
  ok "onItemCheckClick guards busy/statusLoading/checkingItem and runs repo.check(item, base)"
else
  fail "onItemCheckClick guard or repo.check wiring is missing"
fi
if grep -qF 'private boolean working() {' "$MAIN" && grep -qF 'return busy || checkingItem != null;' "$MAIN" && grep -qF 'if (working() || pickedFile == null || pickedInfo == null) return;' "$MAIN"; then
  ok "root actions are blocked while busy or a check is running"
else
  fail "working() guard is missing from root actions"
fi
if grep -qF 'tonalTextButton(' "$VIEWS" && grep -qF '"다시 확인", R.drawable.op_ic_refresh, "전체 상태 다시 확인"' "$MAIN"; then
  ok "top-level 다시 확인 action is kept"
else
  fail "top-level 다시 확인 action is missing"
fi
if awk '/static LinearLayout checkRow\(/{f=1} f&&/new RippleDrawable\(/{r=1} f&&/ProgressBar pb/{p=1} f&&/setContentDescription\(/{d=1} f&&/parent\.addView\(row/{f=0} END{exit r&&p&&d?0:1}' "$VIEWS"; then
  ok "checkRow has ripple feedback, a checking spinner and an accessibility description"
else
  fail "checkRow feedback / spinner / description is incomplete"
fi
if grep -qF 'static String statusScript()' "$REPO" && grep -qF 'static String probeScript(String item)' "$REPO" && grep -qF 'static Status applyProbe(String item, RootRunner.Result r, Status base)' "$REPO" && grep -qF 'public Status check(String item, Status base)' "$REPO"; then
  ok "FontRepository exposes full read plus per-item probe/check"
else
  fail "FontRepository probe/check API is missing"
fi


echo ""
if [ "$fails" -gt 0 ]; then
  echo "FAIL: CI helper tests ($passes passed, $fails failed)" >&2
  exit 1
fi
echo "PASS: CI helper tests ($passes checks)"
