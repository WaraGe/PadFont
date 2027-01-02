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

# 2026-12-31 README 정리 계약: 루트 README.md + docs/README.{en,zh-CN,zh-TW,ja,ru,th}.md 7종이
# 현재 버전(v2.0.2 · versionCode 71 · PadFont-2.0.2.apk) · Releases 링크 · 접기(<details>) · 6개 언어 전환 링크를 갖추고
# 주요 절(## )이 4개 이상인지. 옛 버전별 문구·docs/README.zh-CN.md docs/README.zh-TW.md 경로 단언은 이 공통 계약으로 대체했다(GUIDE-v1.0.md는 그대로).
readme_contract() {
  for f in README.md docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
    [ -s "$f" ] || return 1
    grep -qF 'PadFont-2.0.2.apk' "$f" || return 1
    grep -qF 'versionCode 71' "$f" || return 1
    grep -qF 'https://github.com/WaraGe/PadFont/releases/latest' "$f" || return 1
    grep -qF 'https://github.com/WaraGe/PadFont/releases' "$f" || return 1
    grep -qF '<details>' "$f" || return 1
    grep -qF '한국어' "$f" || return 1
    [ "$(grep -c '^## ' "$f")" -ge 4 ] || return 1
  done
  return 0
}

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
  # v0.2: English UI sample (non-Korean default locale -> English fallback).
  FIX_EN=tests/emulator-ui-sample-en.xml
  if python3 ci/emulator-ui-check.py require "$FIX_EN" "PadFont" "Current status" "Choose a font" "Temporary root is needed" >/dev/null; then
    ok "require accepts English UI text"
  else
    fail "require rejected English UI text"
  fi
  if python3 ci/emulator-ui-check.py require "$FIX_EN" "Check again" "0/4 · action needed" "Temporary root (su)" "Mount · folder write" "Applied font · backup" "SELinux" "Language" "Auto (device language)" >/dev/null; then
    ok "require accepts English readiness + language card text"
  else
    fail "require rejected English readiness + language card text"
  fi
  POS_EN=$(python3 ci/emulator-ui-check.py center-desc "$FIX_EN" "Switch to light theme" 2>/dev/null)
  if [ "$POS_EN" = "1044 84" ]; then ok "center-desc works on English sample: $POS_EN"; else fail "center-desc English sample got: '$POS_EN'"; fi
  TPOS_EN=$(python3 ci/emulator-ui-check.py center-text "$FIX_EN" "Temporary root (su)" 2>/dev/null)
  if [ "$TPOS_EN" = "410 550" ]; then ok "center-text works on English sample: $TPOS_EN"; else fail "center-text English sample got: '$TPOS_EN'"; fi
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
if grep -qF 'center-text "$OUT/ui-status-panel.xml" "$T_ROOT_ITEM"' "$SMOKE"; then
  ok "smoke test expands the status accordion and taps a readiness row for a per-item re-check (locale-aware)"
else
  fail "smoke test does not tap a readiness checklist row"
fi
if grep -qF 'T_TAB_SETTINGS' "$SMOKE" && grep -qF 'ui-settings-dark.xml' "$SMOKE" && grep -qF 'center-desc "$OUT/ui-home-dark.xml" "$T_TAB_SETTINGS"' "$SMOKE"; then
  ok "smoke test opens the Settings tab for the LANGUAGE + UPDATE cards and returns Home"
else
  fail "smoke test does not visit the Settings tab"
fi
echo "[4c] smoke expects Korean or English strings depending on the device locale"
for needle in 'DEVICE_LOCALE=' 'UI_LANG=ko' 'UI_LANG=en' 'T_STATUS="상태 자세히 보기"' 'T_STATUS="Status details"' 'T_NEED_ROOT="임시 루팅(su)이 필요해요"' 'T_NEED_ROOT="Temporary root needed"' 'T_LANG_TITLE="Language"' '"$T_ACTION"' '"$T_NEED_ROOT"' '"$T_THEME_TO_LIGHT"' '"$T_THEME_TO_DARK"'; do
  if grep -qF "$needle" "$SMOKE"; then ok "emulator-smoke.sh locale-aware: $needle"; else fail "emulator-smoke.sh missing locale-aware piece: $needle"; fi
done
if grep -qF '"다시 확인" "조치 필요" "임시 루팅 (su)"' "$SMOKE" || grep -qF 'require "$OUT/ui-home-dark.xml" "지금 상태"' "$SMOKE"; then
  fail "emulator-smoke.sh still hard-codes Korean-only UI text"
else
  ok "emulator-smoke.sh has no Korean-only hard-coded requirements"
fi

echo "[5] MainActivity state restore + back guard + footer version + manifest version"
MAIN=src/dev/warage/padfont/MainActivity.java
if grep -qF 'out.putString("pickedError", pickedError);' "$MAIN" && grep -qF 'pickedError = state.getString("pickedError");' "$MAIN"; then
  ok "pickedError survives recreate (saved + restored)"
else
  fail "pickedError is not saved/restored in MainActivity"
fi
if grep -qF 'out.putInt("scrollY", currentScrollY());' "$MAIN" && grep -qF 'pendingScrollY = state.getInt("scrollY", 0);' "$MAIN" && grep -qF 'private int currentScrollY() {' "$MAIN" && grep -qF 'if (scroll != null && scroll.getHeight() > 0) return scroll.getScrollY();' "$MAIN" && grep -qF 'return pendingScrollY;' "$MAIN"; then
  ok "scroll position survives recreate (language switch / theme toggle) instead of jumping to top"
else
  fail "MainActivity does not save/restore the scroll position across recreate"
fi
if awk '/private void render\(\)/{f=1} f&&/int oldY = currentScrollY\(\);/{a=1} f&&/ScrollAnchor.Anchor oldAnchor = liveAnchor\(\);/{an=1} f&&/pendingScrollY = oldY;/{b=1} f&&/if \(target != scroll\) return;/{c=1} f&&/target\.scrollTo\(0, y\);/{d=1} f&&/^  }/{f=0} END{exit a&&an&&b&&c&&d?0:1}' "$MAIN" && awk '/private void renderPageContent\(\)/{f=1} f&&/pendingScrollY = 0;/{p=1} f&&/^  }/{f=0} END{exit p?0:1}' "$MAIN"; then
  ok "v1.2.8: render() keeps the restored offset/anchor across onCreate's second render before layout, resets it only on tab switch"
else
  fail "render() clears pendingScrollY before the rebuilt ScrollView is laid out, so recreate() still jumps to top"
fi
if grep -qF 'if (anchor != null || oldY > 0) {' "$MAIN" && grep -qF 'target.addOnLayoutChangeListener(' "$MAIN" && grep -qF 'new View.OnLayoutChangeListener()' "$MAIN" && grep -qF 'target.removeOnLayoutChangeListener(this);' "$MAIN" && grep -qF 'ScrollAnchor.restore(' "$MAIN" && ! grep -qF 'target.post(' "$MAIN"; then
  ok "restored section anchor/scroll offset is applied after the rebuilt ScrollView is laid out, not in a pre-layout post()"
else
  fail "render() applies the scroll offset in a post() that runs before the rebuilt ScrollView is laid out (ScrollView clamps it to 0)"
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
if awk '/protected void onResume\(\)/{f=1} f&&/boolean first = firstResume;/{seen=1} f&&/checkingItem == null\) refreshStatusQuiet\(\);/{ref=1} f&&/^  }/{f=0} END{exit seen&&ref?0:1}' "$MAIN"; then
  ok "status is re-read quietly when the app returns to the foreground"
else
  fail "MainActivity has no onResume quiet status refresh"
fi
if awk '/protected void onResume\(\)/{f=1} f&&/pendingInstall != null/{p=1} f&&/beginInstall\(apk\);/{b=1} f&&/reconcileUpdateState\(\);/{r=1} f&&/^  }/{f=0} END{exit p&&b&&r?0:1}' "$MAIN"; then
  ok "onResume resumes a pending install and reconciles the update state (v1.1.1)"
else
  fail "onResume does not resume pendingInstall / reconcileUpdateState"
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
if grep -qF 'android:versionName="2.0.2"' AndroidManifest.xml && grep -qF 'android:versionCode="71"' AndroidManifest.xml; then
  ok "manifest version 2.0.2 / code 71"
else
  fail "manifest version is not 2.0.2 / code 71"
fi
if command -v python3 >/dev/null 2>&1; then
  PERM_OUT=$(python3 - <<'PYEOF'
import re, sys
m = open("AndroidManifest.xml", encoding="utf-8").read()
perms = re.findall(r'<uses-permission\s+android:name="([^"]+)"', m)
want = {"android.permission.INTERNET", "android.permission.REQUEST_INSTALL_PACKAGES"}
ok = len(perms) == 2 and set(perms) == want
print(("OK" if ok else "BAD") + " " + ",".join(perms))
sys.exit(0 if ok else 1)
PYEOF
)
  if printf '%s' "$PERM_OUT" | grep -q '^OK '; then
    ok "manifest declares exactly two permissions for the in-app update: $PERM_OUT"
  else
    fail "manifest permissions must be exactly INTERNET + REQUEST_INSTALL_PACKAGES (got: $PERM_OUT)"
  fi
else
  if [ "$(grep -c '<uses-permission' AndroidManifest.xml)" = "2" ] && grep -qF 'android.permission.INTERNET' AndroidManifest.xml && grep -qF 'android.permission.REQUEST_INSTALL_PACKAGES' AndroidManifest.xml; then
    ok "manifest declares exactly two permissions (INTERNET + REQUEST_INSTALL_PACKAGES)"
  else
    fail "manifest permissions must be exactly INTERNET + REQUEST_INSTALL_PACKAGES"
  fi
fi
if grep -qF 'android:name=".UpdateFileProvider"' AndroidManifest.xml && grep -qF 'android:authorities="dev.warage.padfont.updates"' AndroidManifest.xml && grep -qF 'android:grantUriPermissions="true"' AndroidManifest.xml; then
  ok "manifest declares the read-only UpdateFileProvider (cache/updates/*.apk)"
else
  fail "manifest is missing the UpdateFileProvider declaration"
fi

echo "[6] readiness checklist UI + per-item re-check guards"
READ=src/dev/warage/padfont/Readiness.java
VIEWS=src/dev/warage/padfont/Views.java
REPO=src/dev/warage/padfont/FontRepository.java
LANG=src/dev/warage/padfont/Lang.java
if grep -qF 'ITEM_ROOT = "root"' "$READ" && grep -qF 'ITEM_STORAGE = "storage"' "$READ" && grep -qF 'ITEM_FONT = "font"' "$READ" && grep -qF 'ITEM_SELINUX = "selinux"' "$READ"; then
  ok "Readiness defines the four checklist items"
else
  fail "Readiness checklist items are missing"
fi
for needle in '"readiness_root_label", "임시 루팅 (su)", "Temporary root (su)"' '"readiness_storage_label", "마운트 · 폴더 쓰기", "Mount · folder write"' '"readiness_font_label", "적용 폰트 · 백업", "Applied font · backup"' '"readiness_selinux_label", "SELinux", "SELinux"' '"pill_checking", "확인 중…", "Checking…"'; do
  if grep -qF "$needle" "$LANG"; then ok "Lang table has: $needle"; else fail "Lang table missing: $needle"; fi
done
if grep -qF 'Lang.t("readiness_root_label")' "$READ" && grep -qF 'Lang.t("readiness_storage_label")' "$READ" && grep -qF 'Lang.t("readiness_font_label")' "$READ" && grep -qF 'Lang.t("readiness_selinux_label")' "$READ" && grep -qF 'Lang.t("pill_checking")' "$READ"; then
  ok "Readiness label/text goes through Lang.t"
else
  fail "Readiness is not wired to Lang.t"
fi
if grep -qF 'Lang.f("summary_ready_badge", passed, total)' "$READ" && grep -qF '"summary_ready_badge", "%1$d/%2$d 준비됨"' "$LANG"; then
  ok "Readiness summary badge is N/M 준비됨 via Lang"
else
  fail "Readiness summary badge missing N/M 준비됨 via Lang"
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
if grep -qF 'private boolean working() {' "$MAIN" && grep -qF 'return busy || checkingItem != null || updateDownloading;' "$MAIN" && grep -qF 'if (working() || pickedFile == null || pickedInfo == null) return;' "$MAIN"; then
  ok "root actions are blocked while busy, a check is running or an update download is active (v1.1.4)"
else
  fail "working() guard is missing from root actions"
fi
if grep -qF 'static ImageButton iconButton(' "$VIEWS" && grep -qF 'Views.hero(' "$MAIN" && grep -qF 'Lang.t("refresh_desc")' "$VIEWS" && grep -qF '"refresh_desc"' "$LANG"; then
  ok "top-level 다시 확인 icon action is kept inside the v1.2.8 hero (localized)"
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
if awk '/commitUnmountScript\(\)/ && /unmountRes/ {u=NR} /commitMoveScript\(stagedKeys\)/ {m=NR} /canonicalApplyScript\(\)/ && /finalRes/ {f=NR} END{exit (u&&m&&f&&u<m&&m<f)?0:1}' "$REPO"; then
  ok "FontRepository apply commits in order: unmount staged mounts -> mv -> canonical mounts.list apply"
else
  fail "FontRepository apply no longer unmounts staged mounts before mv / canonical apply (EBUSY regression)"
fi


echo "[7] five launcher icon aliases: exactly one enabled, no duplicate MAIN/LAUNCHER, resources present"
if command -v python3 >/dev/null 2>&1; then
  mkdir -p build
  ICHK=build/ci-icon-checks.txt
  python3 - > "$ICHK" <<'PYEOF'
import glob, os, xml.etree.ElementTree as ET

NS = "{http://schemas.android.com/apk/res/android}"
IDS = ["amber", "cobalt", "sage", "titanium", "burgundy"]
ALIAS = ["LauncherAmber", "LauncherCobalt", "LauncherSage", "LauncherTitanium", "LauncherBurgundy"]
LABEL = {"amber": "앰버", "cobalt": "코발트", "sage": "세이지", "titanium": "티타늄", "burgundy": "버건디"}
rows = []


def ck(cond, label):
    rows.append(("ok" if cond else "FAIL", label))


root = ET.parse("AndroidManifest.xml").getroot()
app = root.find("application")
aliases = app.findall("activity-alias")
by_name = {a.get(NS + "name"): a for a in aliases}
ck(len(aliases) == 5, "exactly 5 activity-alias entries")
ck(sorted(by_name) == sorted("." + n for n in ALIAS), "aliases are .LauncherAmber ... .LauncherBurgundy")
ck(
    all(a.get(NS + "targetActivity") == ".MainActivity" for a in aliases)
    and all(a.get(NS + "exported") == "true" for a in aliases)
    and all(a.get(NS + "label") == "@string/app_name" for a in aliases),
    "aliases target .MainActivity, exported=true, label=@string/app_name",
)
enabled = [a.get(NS + "name") for a in aliases if a.get(NS + "enabled") == "true"]
disabled = [a.get(NS + "name") for a in aliases if a.get(NS + "enabled") == "false"]
ck(enabled == [".LauncherAmber"] and len(disabled) == 4, "exactly one alias enabled=true: amber; other four false")


def launcher_filter(itf):
    act = itf.find("action")
    if act is None or act.get(NS + "name") != "android.intent.action.MAIN":
        return False
    return any(c.get(NS + "name") == "android.intent.category.LAUNCHER" for c in itf.findall("category"))


acts = app.findall("activity")
ck(not any(launcher_filter(i) for a in acts for i in a.findall("intent-filter")), "MainActivity has no MAIN/LAUNCHER filter of its own")
ck(
    all(sum(1 for i in a.findall("intent-filter") if launcher_filter(i)) == 1 for a in aliases),
    "each alias has exactly one MAIN/LAUNCHER filter (no duplicate icons)",
)
for i, vid in enumerate(IDS):
    a = by_name.get("." + ALIAS[i])
    ck(
        a is not None
        and a.get(NS + "icon") == "@mipmap/ic_launcher_" + vid
        and a.get(NS + "roundIcon") == "@mipmap/ic_launcher_" + vid + "_round",
        "alias " + vid + " points to ic_launcher_" + vid + " / _round",
    )
ck(
    app.get(NS + "icon") == "@mipmap/ic_launcher_amber"
    and app.get(NS + "roundIcon") == "@mipmap/ic_launcher_amber_round",
    "application icon defaults to amber",
)

colors = open("res/values/colors.xml", encoding="utf-8").read()
night = open("res/values-night/colors.xml", encoding="utf-8").read()
total = 0
for vid in IDS:
    files_ok = True
    for dpi in ("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"):
        for suf in ("", "_round", "_foreground", "_monochrome"):
            p = "res/mipmap-" + dpi + "/ic_launcher_" + vid + suf + ".webp"
            if not os.path.isfile(p) or os.path.getsize(p) < 200:
                files_ok = False
            else:
                total += os.path.getsize(p)
    ck(files_ok, "variant " + vid + " has legacy/round/foreground/monochrome in all 5 densities (webp)")
    xml_ok = True
    for name in ("ic_launcher_" + vid + ".xml", "ic_launcher_" + vid + "_round.xml"):
        p = "res/mipmap-anydpi-v26/" + name
        if not os.path.isfile(p):
            xml_ok = False
            continue
        txt = open(p, encoding="utf-8").read()
        if (
            "@color/icon_bg_" + vid not in txt
            or "@mipmap/ic_launcher_" + vid + "_foreground" not in txt
            or "@mipmap/ic_launcher_" + vid + "_monochrome" not in txt
        ):
            xml_ok = False
    ck(xml_ok, "variant " + vid + " adaptive XML (background color + foreground + monochrome)")
    prev = "res/drawable-xxhdpi/ic_padfont_icon_" + vid + ".webp"
    ck(os.path.isfile(prev) and os.path.getsize(prev) > 200, "variant " + vid + " in-app preview drawable")
    total += os.path.getsize(prev) if os.path.isfile(prev) else 0
    ck("icon_bg_" + vid in colors and "icon_bg_" + vid in night, "color icon_bg_" + vid + " in light and night palettes")
ck(not glob.glob("res/mipmap-*/ic_launcher.png") and not glob.glob("res/mipmap-*/ic_launcher_foreground.png"), "old single amber PNG icon set is gone (no duplicates)")
ck(not glob.glob("res/mipmap-*/ic_launcher*.png"), "launcher icons are encoded as WebP (size optimization)")
ck(total < 400000, "all five icon sets + previews total under 400KB (actual " + str(total) + " bytes)")
for st, label in rows:
    print(st + "\t" + label)
PYEOF
  while IFS="$(printf '\t')" read -r st label; do
    if [ "$st" = "ok" ]; then ok "$label"; else fail "$label"; fi
  done < "$ICHK"
else
  echo "  skip: python3 not available"
fi

echo "[8] IconChoice model + launcher icon card wiring"
ICON=src/dev/warage/padfont/IconChoice.java
if [ -f "$ICON" ] && ! grep -q 'import android' "$ICON" && grep -qF 'DEFAULT_ID = "amber"' "$ICON" && grep -qF 'componentsToEnable' "$ICON" && grep -qF 'componentsToDisable' "$ICON" && grep -qF 'needsSwitch' "$ICON"; then
  ok "IconChoice is pure Java with enable/disable lists and switch rule"
else
  fail "IconChoice pure-Java model is missing"
fi
for needle in '"amber", "icon_amber", "LauncherAmber", "ic_launcher_amber"' '"cobalt", "icon_cobalt", "LauncherCobalt", "ic_launcher_cobalt"' '"sage", "icon_sage", "LauncherSage", "ic_launcher_sage"' '"titanium", "icon_titanium", "LauncherTitanium", "ic_launcher_titanium"' '"burgundy", "icon_burgundy", "LauncherBurgundy", "ic_launcher_burgundy"'; do
  if grep -qF "$needle" "$ICON"; then ok "IconChoice option: $needle"; else fail "IconChoice option missing: $needle"; fi
done
for needle in '"icon_amber", "앰버", "Amber"' '"icon_cobalt", "코발트", "Cobalt"' '"icon_sage", "세이지", "Sage"' '"icon_titanium", "티타늄", "Titanium"' '"icon_burgundy", "버건디", "Burgundy"'; do
  if grep -qF "$needle" "$LANG"; then ok "Lang icon label: $needle"; else fail "Lang icon label missing: $needle"; fi
done
for needle in '"settings.icon", Lang.t("icon_title"), Lang.t("icon_summary")' 'Lang.t("icon_launcher_delay")' 'setComponentEnabledSetting' 'COMPONENT_ENABLED_STATE_ENABLED' 'COMPONENT_ENABLED_STATE_DISABLED' 'PackageManager.DONT_KILL_APP' 'IconChoice.componentsToEnable(target)' 'IconChoice.componentsToDisable(target)' 'putString(IconChoice.KEY, target)' 'enabledIconFromPackage()' 'previewIconRes(opt.id)' 'out.putString("iconError", iconError);' 'iconError = state.getString("iconError");'; do
  if grep -qF "$needle" "$MAIN"; then ok "MainActivity icon wiring: $needle"; else fail "MainActivity icon wiring missing: $needle"; fi
done
if awk '/private void selectIcon\(/{f=1} f&&/if \(working\(\)\) return;/{g=1} f&&/setComponentEnabledSetting/{s=1} f&&/^  }/{f=0} END{exit g&&s?0:1}' "$MAIN"; then
  ok "selectIcon guards working() and toggles aliases via PackageManager"
else
  fail "selectIcon working() guard or PackageManager toggle is missing"
fi
if awk '/private void selectIcon\(/{f=1} f&&/componentsToEnable\(target\)/{e=1} f&&/componentsToDisable\(target\)/{d=1} f&&/^  }/{f=0} END{exit e&&d?0:1}' "$MAIN" && awk '/private void selectIcon\(/{f=1} f&&/componentsToEnable/{line=NR} f&&/componentsToDisable/{if (NR>line) d=1} f&&/^  }/{f=0} END{exit d?0:1}' "$MAIN"; then
  ok "selectIcon enables the chosen alias before disabling the other four"
else
  fail "selectIcon does not enable-then-disable the aliases"
fi
if grep -qF 'R.drawable.ic_padfont_icon_amber' "$MAIN" && grep -qF 'R.drawable.ic_padfont_icon_cobalt' "$MAIN" && grep -qF 'R.drawable.ic_padfont_icon_sage' "$MAIN" && grep -qF 'R.drawable.ic_padfont_icon_titanium' "$MAIN" && grep -qF 'R.drawable.ic_padfont_icon_burgundy' "$MAIN"; then
  ok "ICON card maps all five in-app preview drawables"
else
  fail "ICON card preview drawable mapping is incomplete"
fi
if grep -qF 'src/dev/warage/padfont/IconChoice.java' tests/run-tests.sh && grep -qF 'IconChoice.OPTIONS.length == 5' tests/dev/warage/padfont/FontInspectorTest.java; then
  ok "IconChoice is compiled in run-tests.sh and covered by JVM tests"
else
  fail "IconChoice is not wired into run-tests.sh / JVM tests"
fi


echo "[9] six-language support: Lang.java, language picker card, auto-detect, docs"
if [ -f "$LANG" ] && ! grep -q 'import android' "$LANG"; then
  ok "Lang.java is pure Java (no Android imports)"
else
  fail "Lang.java missing or imports Android"
fi
for needle in 'public static final String[] CODES = {KO, EN, ZH, JA, RU, TH};' 'public static final String[] NATIVE_NAMES = {"한국어", "English", "中文", "日本語", "Русский", "ไทย"};' 'public static final String AUTO = "system";' 'public static String matchLocale(String deviceLocale)' 'return c == null ? FALLBACK : c;' 'public static String resolve(String storedPreference, String deviceLocale)' 'public static String resolveFrom(Store store, String deviceLocale)' 'public static void saveSelection(Store store, String value)' 'public static final String FALLBACK = EN;'; do
  if grep -qF "$needle" "$LANG"; then ok "Lang API: $needle"; else fail "Lang API missing: $needle"; fi
done
for needle in 'public static final String PREFS = "ui";' 'public static final String KEY = "lang";'; do
  if grep -qF "$needle" "$LANG"; then ok "Lang constants: $needle"; else fail "Lang constants missing: $needle"; fi
done
for needle in 'applyLanguage();' 'Lang.resolveFrom(langStore(), deviceLocaleTag())' 'Lang.setActive(' 'buildLanguageCard(' 'private void buildLanguageCard(LinearLayout body)' '"settings.lang", Lang.t("lang_title"), Lang.t("lang_summary")' 'Lang.AUTO.equals(stored)' 'Lang.CODES[idx]' 'Lang.NATIVE_NAMES[idx]' 'Lang.saveSelection(store, value)' 'private void chooseLanguage(String value)' 'recreate();' 'Lang.selectedValue(langStore())' 'getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE)' 'Object v = snapshotPrefs(prefs).get(key);' 'v instanceof String ? (String) v : fallback' 'putString(key, value)' 'getResources().getConfiguration().getLocales().get(0)' 'toLanguageTag()'; do
  if grep -qF "$needle" "$MAIN"; then ok "MainActivity language wiring: $needle"; else fail "MainActivity language wiring missing: $needle"; fi
done
if awk '/private void chooseLanguage\(/{f=1} f&&/if \(working\(\)\) return;/{g=1} f&&/recreate\(\);/{r=1} f&&/^  }/{f=0} END{exit g&&r?0:1}' "$MAIN"; then
  ok "chooseLanguage guards working() and recreates immediately"
else
  fail "chooseLanguage working() guard or recreate() is missing"
fi
if awk '/public void onConfigurationChanged\(/{f=1} f&&/applyLanguage\(\);/{a=1} f&&/render\(\);/{r=1} f&&/^  }/{f=0} END{exit a&&r?0:1}' "$MAIN"; then
  ok "auto language follows a device locale change in onConfigurationChanged"
else
  fail "onConfigurationChanged does not re-apply the language"
fi
if awk '/protected void onCreate\(Bundle state\)/{f=1} f&&/applyLanguage\(\);/{a=1} f&&/render\(\);/{r=1} f&&/^  }/{f=0} END{exit a&&r?0:1}' "$MAIN"; then
  ok "onCreate applies the stored/device language before the first render"
else
  fail "onCreate does not call applyLanguage before render"
fi
if grep -qF 'Lang.t("a11y_checking")' "$VIEWS" && grep -qF 'Lang.t("a11y_expanded")' "$VIEWS"; then
  ok "Views accessibility descriptions are localized"
else
  fail "Views accessibility descriptions are not localized"
fi
if grep -qF 'lang_auto' "$LANG" && grep -qF '"lang_auto", "자동 (기기 언어)", "Auto (device language)"' "$LANG"; then
  ok "auto option label is localized"
else
  fail "auto option label is missing"
fi
if grep -qF 'src/dev/warage/padfont/Lang.java' tests/run-tests.sh && grep -qF 'dev.warage.padfont.LangTest' tests/run-tests.sh && [ -f tests/dev/warage/padfont/LangTest.java ]; then
  ok "Lang + LangTest are compiled and run by tests/run-tests.sh"
else
  fail "LangTest is not wired into tests/run-tests.sh"
fi
for needle in 'unsupported device locale' 'manual ko wins' 'manual en wins' 'no missing keys in any of the 6 languages' 'no empty strings in any of the 6 languages' 'zh-CN' 'zh-TW' 'fr-FR' 'vi-VN'; do
  if grep -qF "$needle" tests/dev/warage/padfont/LangTest.java; then ok "LangTest covers: $needle"; else fail "LangTest missing coverage: $needle"; fi
done
if readme_contract; then
  ok "README language bar links all six languages (한국어 | English | 简体中文 | 繁體中文 | 日本語 | Русский | ไทย)"
else
  fail "README language bar is missing or incomplete"
fi
if grep -qF 'public static boolean isAllowedDownloadUrl(String url)' src/dev/warage/padfont/AppUpdater.java \
  && grep -qF 'public static boolean isAllowedReleasePageUrl(String url)' src/dev/warage/padfont/AppUpdater.java \
  && grep -qF 'public static String httpGetAllowedString(' src/dev/warage/padfont/AppUpdater.java \
  && grep -qF 'public static boolean isWebUrl(String url)' src/dev/warage/padfont/Guide.java \
  && grep -qF 'Character.getType(c) == Character.FORMAT' src/dev/warage/padfont/Diagnostics.java \
  && grep -qF 'static String snapshotSavedScript()' src/dev/warage/padfont/FontRepository.java \
  && grep -qF 'public final class HeroFit' src/dev/warage/padfont/HeroFit.java \
  && grep -qF 'public final class ScrollAnchor' src/dev/warage/padfont/ScrollAnchor.java; then
  ok "v1.2.8: URL gates, Diagnostics FORMAT rule, rollback snapshot, HeroFit and ScrollAnchor are present"
else
  fail "v1.2.8: audit helper or rollback snapshot wiring is missing"
fi
if grep -qF 'final String helpPref = AccordionPrefs.HELP_PREFIX + key;' src/dev/warage/padfont/Views.java \
  && grep -qF 'panel.setAccessibilityPaneTitle(title);' src/dev/warage/padfont/Views.java \
  && grep -qF 'setAutoSizeTextTypeUniformWithConfiguration(' src/dev/warage/padfont/Views.java \
  && grep -qF 'LiquidGlassTabBarModel.crossedBoundary(prevPos, pos)' src/dev/warage/padfont/LiquidGlassTabBar.java \
  && grep -qF 'ScrollAnchor.capture(' src/dev/warage/padfont/MainActivity.java; then
  ok "v1.2.8: help persistence, TalkBack pane, HeroFit auto-size, boundary tick haptic and section anchor wiring are present"
else
  fail "v1.2.8: state-preservation / accessibility wiring is missing"
fi
for code in en zh-CN zh-TW ja ru th; do
  f="docs/README.$code.md"
  if [ -f "$f" ] && [ "$(wc -c < "$f")" -gt 1500 ]; then
    if grep -qF "../README.md" "$f" && grep -qF "(README." "$f"; then
      ok "docs/README.$code.md exists with language bar"
    else
      fail "docs/README.$code.md has no language navigation"
    fi
  else
    fail "docs/README.$code.md is missing or too short"
  fi
done
if [ -f docs/releases/v0.2.md ] && grep -qF 'v0.2' docs/releases/v0.2.md; then
  ok "docs/releases/v0.2.md exists"
else
  fail "docs/releases/v0.2.md is missing"
fi
if [ -f docs/releases/v0.2.1.md ] && grep -qF 'v0.2.1' docs/releases/v0.2.1.md; then
  ok "docs/releases/v0.2.1.md exists"
else
  fail "docs/releases/v0.2.1.md is missing"
fi
if [ -f docs/releases/v0.2.2.md ] && grep -qF 'v0.2.2' docs/releases/v0.2.2.md; then
  ok "docs/releases/v0.2.2.md exists"
else
  fail "docs/releases/v0.2.2.md is missing"
fi
if [ -f docs/releases/v0.2.3.md ] && grep -qF 'v0.2.3' docs/releases/v0.2.3.md; then
  ok "docs/releases/v0.2.3.md exists"
else
  fail "docs/releases/v0.2.3.md is missing"
fi
if [ -f docs/releases/v0.2.4.md ] && grep -qF 'v0.2.4' docs/releases/v0.2.4.md; then
  ok "docs/releases/v0.2.4.md exists"
else
  fail "docs/releases/v0.2.4.md is missing"
fi
if [ -f docs/releases/v0.2.10.md ] && grep -qF 'v0.2.10' docs/releases/v0.2.10.md; then
  ok "docs/releases/v0.2.10.md exists"
else
  fail "docs/releases/v0.2.10.md is missing"
fi
if readme_contract; then
  ok "README mentions all six language names"
else
  fail "README does not list all six languages"
fi

echo "[10] v0.2.4 GUIDE card: detailed manual, prepare links, 6-language PowerShell/CMD setup"
GUIDE=src/dev/warage/padfont/Guide.java
PS1=tools/setup-windows.ps1
if [ -f "$GUIDE" ] && ! grep -q 'import android' "$GUIDE"; then
  ok "Guide.java is pure Java (no Android imports)"
else
  fail "Guide.java is missing or imports Android"
fi
for needle in \
  'public static final String REPO = "WaraGe/PadFont";' \
  'public static final String BRANCH = "main";' \
  'public static final String SCRIPT_NAME = "setup-windows.ps1";' \
  'public static final String SCRIPT_PATH = "tools/" + SCRIPT_NAME;' \
  '"https://raw.githubusercontent.com/" + REPO + "/" + BRANCH + "/" + SCRIPT_PATH;' \
  'public static final String SETUP_COMMAND = "irm " + SCRIPT_RAW_URL + " | iex";' \
  'public static final String SETUP_COMMAND_CMD =' \
  '"powershell -NoProfile -Command \"irm " + SCRIPT_RAW_URL + " | iex\"";' \
  'public static String setupCommandWithLang(String lang) {' \
  '"iex \"& { $(irm " + SCRIPT_RAW_URL + ") } -Lang " + code + "\"";' \
  'public static final String[] SCRIPT_LANGS = {Lang.KO, Lang.EN, Lang.ZH, Lang.JA, Lang.RU, Lang.TH};' \
  '"-Lang <ko|en|zh|ja|ru|th>",' '"-InstallPadCTS",' \
  '"-SkipKernelSU",' '"-SkipShizuku",' '"-SkipShark",' '"-IncludeShark",' '"-UsePlayStore",' '"-DryRun"' \
  '"https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api"' \
  '"https://github.com/RikkaApps/Shizuku/releases/latest"' \
  '"https://github.com/tiann/KernelSU/releases/tag/v3.3.1"' \
  '"https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1"' \
  '"https://github.com/WaraGe/PadCTS/releases/latest"' \
  '"https://github.com/WaraGe/PadFont/releases/latest"' \
  '"https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504"' \
  '"https://github.com/WaraGe/PadFont#readme"' \
  '"https://dl.google.com/android/repository/platform-tools-latest-windows.zip"' \
  '"guide_link_shizuku_play"' '"guide_link_shizuku_github"' '"guide_link_kernelsu"' '"guide_link_shark"' \
  '"guide_link_padcts"' '"guide_link_padfont"' '"guide_link_dc"' '"guide_link_readme"' \
  '"guide_step1_title", "guide_step1_body"' '"guide_step6_title", "guide_step6_body"' \
  '"guide_faq1"' '"guide_faq8"'; do
  if grep -qF "$needle" "$GUIDE"; then ok "Guide.java has: $needle"; else fail "Guide.java missing: $needle"; fi
done
if grep -q 'http://' "$GUIDE" "$MAIN"; then
  fail "cleartext http:// URL found in Guide.java or MainActivity.java"
else
  ok "Guide.java and MainActivity.java use https only"
fi
for needle in \
  'private void buildGuidePage(LinearLayout page) {' \
  '"guide.overview"' \
  '"guide.links"' \
  '"guide.steps"' \
  '"guide.pc"' \
  '"guide.faq"' \
  '"guide.more"' \
  'Guide.LINKS' \
  'Guide.STEPS' \
  'Guide.FAQ' \
  'Guide.NOTES' \
  'Guide.SETUP_COMMAND' \
  'Guide.SETUP_COMMAND_CMD' \
  'Guide.setupCommandWithLang(Lang.current())' \
  'Lang.f("guide_pc_lang_note"' \
  'Views.subheading(stepsPanel' \
  'Views.output(pcPanel, Guide.SETUP_COMMAND);' \
  'Views.output(pcPanel, Guide.SETUP_COMMAND_CMD);' \
  'Views.buttonColumn(linksPanel)' \
  'Intent.ACTION_VIEW' \
  'Uri.parse(link.url)' \
  'Intent.CATEGORY_BROWSABLE' \
  'ClipboardManager' \
  'ClipData.newPlainText("PadFont", text)' \
  'getSystemService(CLIPBOARD_SERVICE)' \
  '"guide_link_copied"' \
  '"guide_pc_copied"' \
  'this::copySetupCommand' \
  'this::copyCmdCommand' \
  'private void copyCmdCommand() {'; do
  if grep -qF "$needle" "$MAIN"; then ok "MainActivity guide wiring: $needle"; else fail "MainActivity guide wiring missing: $needle"; fi
done
if awk '/private void openGuideLink\(Guide.Link link\)/{f=1} f&&/Intent.ACTION_VIEW/{a=1} f&&/startActivity\(view\)/{s=1} f&&/catch \(RuntimeException e\)/{c=1} f&&/copyToClipboard\(link.url\)/{p=1} f&&/^  }/{f=0} END{exit a&&s&&c&&p?0:1}' "$MAIN"; then
  ok "openGuideLink opens ACTION_VIEW and falls back to copying the URL"
else
  fail "openGuideLink is missing the browser intent or its copy fallback"
fi
if awk '/private boolean copyToClipboard\(String text\)/{f=1} f&&/ClipboardManager/{c=1} f&&/setPrimaryClip/{s=1} f&&/^  }/{f=0} END{exit c&&s?0:1}' "$MAIN"; then
  ok "copyToClipboard writes to the clipboard"
else
  fail "copyToClipboard does not use ClipboardManager.setPrimaryClip"
fi
if awk '/private void copySetupCommand\(\)/{f=1} f&&/Guide.SETUP_COMMAND/{a=1} f&&/guide_pc_copied"/{t=1} f&&/^  }/{f=0} END{exit a&&t?0:1}' "$MAIN" && awk '/private void copyCmdCommand\(\)/{f=1} f&&/Guide.SETUP_COMMAND_CMD/{a=1} f&&/guide_pc_copied_cmd"/{t=1} f&&/^  }/{f=0} END{exit a&&t?0:1}' "$MAIN"; then
  ok "both the PowerShell and the CMD command have their own copy button handler"
else
  fail "copySetupCommand / copyCmdCommand wiring is incomplete"
fi
if grep -qF 'static TextView subheading(LinearLayout parent, String value) {' "$VIEWS"; then
  ok "Views.subheading exists"
else
  fail "Views.subheading is missing"
fi
if grep -qF 'private LinearLayout pairRow(LinearLayout parent) {' "$MAIN" && ! grep -qF 'langRow(' "$MAIN"; then
  ok "language card and guide links share the two-button pairRow"
else
  fail "pairRow is missing or langRow is still referenced"
fi
if [ -f "$LANG" ]; then
  for needle in \
    '"guide_title", "사용 설명서", "User guide", "使用说明", "ユーザーガイド", "Руководство пользователя", "คู่มือการใช้งาน"' \
    '"guide_summary", "처음 쓰는 분도' \
    '"guide_diff_title"' '"guide_diff_text"' '"guide_req_title"' '"guide_perm_note"' \
    '"guide_steps_title"' '"guide_pc_title"' '"guide_pc_desc"' '"guide_pc_copy", "명령어 복사", "Copy command"' \
    '"guide_pc_copy_cmd"' '"guide_pc_cmd_desc"' '"guide_pc_lang_note"' \
    '"guide_pc_copied"' '"guide_pc_copied_cmd"' '"guide_pc_manual"' '"guide_faq_title"' '"guide_faq1"' '"guide_faq8"' \
    '"guide_link_copied"'; do
    if grep -qF "$needle" "$LANG"; then ok "Lang table has guide key: $needle"; else fail "Lang table missing guide key: $needle"; fi
  done
else
  fail "Lang.java is missing"
fi
if grep -qF 'src/dev/warage/padfont/Guide.java' tests/run-tests.sh && grep -qF 'dev.warage.padfont.GuideTest' tests/run-tests.sh && [ -f tests/dev/warage/padfont/GuideTest.java ]; then
  ok "Guide + GuideTest are compiled and run by tests/run-tests.sh"
else
  fail "GuideTest is not wired into tests/run-tests.sh"
fi
if grep -qF 'SETUP_COMMAND is irm <raw url> | iex' tests/dev/warage/padfont/GuideTest.java && grep -qF 'allowed host for' tests/dev/warage/padfont/GuideTest.java && grep -qF 'six detailed steps' tests/dev/warage/padfont/GuideTest.java && grep -qF 'eight FAQ entries' tests/dev/warage/padfont/GuideTest.java && grep -qF 'has Q. and A.' tests/dev/warage/padfont/GuideTest.java && grep -qF 'SETUP_COMMAND_CMD wraps the PowerShell one-liner' tests/dev/warage/padfont/GuideTest.java && grep -qF 'lang command passes -Lang' tests/dev/warage/padfont/GuideTest.java; then
  ok "GuideTest covers the commands, hosts, steps, FAQ, Q/A format and -Lang examples"
else
  fail "GuideTest is missing expected checks"
fi
if [ -s "$PS1" ]; then
  ok "tools/setup-windows.ps1 exists ($(wc -c < "$PS1") bytes)"
else
  fail "tools/setup-windows.ps1 is missing"
fi
if [ -f tests/ps1-static-check.py ]; then
  if command -v python3 >/dev/null 2>&1; then
    if PS1_OUT=$(python3 tests/ps1-static-check.py "$PS1" 2>&1); then
      ok "setup-windows.ps1 static checks: $(printf '%s\n' "$PS1_OUT" | tail -1)"
    else
      fail "setup-windows.ps1 static checks failed: $(printf '%s\n' "$PS1_OUT" | grep FAIL | head -5 | tr '\n' ';')"
    fi
  else
    echo "  skip: python3 not available (setup-windows.ps1 static checks)"
  fi
else
  fail "tests/ps1-static-check.py is missing"
fi
if grep -qF 'function Invoke-AdbCapture(' "$PS1" && grep -qF "\$ErrorActionPreference = 'Continue'" "$PS1" && grep -qF 'ErrorRecord' "$PS1"; then
  ok "setup-windows.ps1 captures adb stderr safely on PowerShell 5.1 (Invoke-AdbCapture + local Continue)"
else
  fail "setup-windows.ps1 lacks the PowerShell 5.1 stderr-safe adb capture"
fi
if grep -qF 'irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex' GUIDE-v1.0.md; then
  ok "README has the PowerShell one-liner"
else
  fail "README is missing the PowerShell one-liner"
fi
if grep -qF 'powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex"' GUIDE-v1.0.md; then
  ok "README has the CMD one-liner"
else
  fail "README is missing the CMD one-liner"
fi
for needle in \
  'tools/setup-windows.ps1' '-InstallPadCTS' '-DryRun' '-SkipKernelSU' '-UsePlayStore' '-Lang ko' \
  'https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api' \
  'https://github.com/RikkaApps/Shizuku/releases/latest' \
  'https://github.com/tiann/KernelSU/releases/tag/v3.3.1' \
  'https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1' \
  'https://github.com/WaraGe/PadCTS/releases/latest' \
  'https://github.com/WaraGe/PadFont/releases/latest' \
  'https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504' \
  'https://dl.google.com/android/repository/platform-tools-latest-windows.zip' \
  'PASS' 'FAIL' 'SKIP' 'UNKNOWN' 'market://details' \
  'v1.0.0' '사용 설명서' 'GUIDE' 'Ember' 'safecenter_system_optimization' 'CHANGELOG.md' 'Liquid Glass' 'REQUEST_INSTALL_PACKAGES' 'OPD2515'; do
  if grep -qF -- "$needle" GUIDE-v1.0.md; then ok "README has: $needle"; else fail "README missing: $needle"; fi
done
for code in en zh-CN zh-TW ja ru th; do
  f="docs/README.$code.md"
  if [ -f "$f" ] && readme_contract; then
    ok "docs/README.$code.md has the new guide, links, one-liners, -Lang/-UsePlayStore, summary table and v1.0.0"
  else
    fail "docs/README.$code.md is missing the new guide sections / links / v0.2.10"
  fi
done

echo "[11] v1.0.0 Liquid Glass UI + in-app update (GitHub Releases, SHA-256, FileProvider)"
for f in \
  src/dev/warage/padfont/LiquidGlassDrawable.java \
  src/dev/warage/padfont/AppUpdater.java \
  src/dev/warage/padfont/UpdateFileProvider.java \
  src/dev/warage/padfont/Tabs.java \
  src/dev/warage/padfont/GlassLevel.java \
  res/drawable/op_ic_tab_home.xml \
  res/drawable/op_ic_tab_settings.xml \
  res/drawable/op_ic_tab_guide.xml \
  tests/dev/warage/padfont/AppUpdaterTest.java \
  tests/dev/warage/padfont/UiModelTest.java \
  tests/fixtures/github/padfont-v1.0.0-latest.json \
  docs/releases/v1.0.0.md \
  CHANGELOG.md; do
  if [ -s "$f" ]; then ok "v1.0.0 file exists: $f"; else fail "v1.0.0 file missing: $f"; fi
done
GLASS=src/dev/warage/padfont/LiquidGlassDrawable.java
for needle in \
  'extends Drawable' \
  'public static LiquidGlassDrawable capsule(' \
  'public static LiquidGlassDrawable indicator(' \
  'public static LiquidGlassDrawable dialog(' \
  'public static LiquidGlassDrawable card(' \
  'fillPaint.setColor(' \
  'UiTokens.crystalCapsuleAlpha(dark, percent)' \
  'UiTokens.crystalPillAlpha(dark, percent)' \
  'canvas.drawRoundRect(rect, r, r, fillPaint);' \
  'canvas.clipOutPath(outerPath)' \
  'UiSpec.BAR_OUTER_RADIUS' \
  'UiSpec.BAR_INNER_RADIUS' \
  'UiSpec.CARD_RADIUS' \
  'UiSpec.DIALOG_RADIUS' \
  'UiSpec.ELEVATION_FLOATING' \
  'UiSpec.ELEVATION_CARD' \
  'if (elevation > 0) {' \
  'public int glassTier()' \
  'LiquidGlassTabBarModel.tierFor(' \
  'borderPaint.setColor(' \
  'UiTokens.surface(dark) & 0x00FFFFFF' \
  'setTransparencyPercent' \
  'GlassLevel.alphaFor' \
  'GlassLevel.DOCK_KEY' \
  'GlassLevel.CARD_KEY'; do
  if grep -qF -- "$needle" "$GLASS"; then ok "LiquidGlassDrawable has: $needle"; else fail "LiquidGlassDrawable missing: $needle"; fi
done
if grep -qE 'RadialGradient|RuntimeShader' "$GLASS" || [ "$(grep -c 'new LinearGradient(' "$GLASS")" != "2" ] || [ "$(grep -c 'setShader(null)' "$GLASS")" != "2" ]; then
  fail "v1.2.7: LiquidGlassDrawable gradient rule broken (only 2 LinearGradient + 2 setShader(null) in buildCapsuleHighlights)"
else
  ok "v1.2.7: LiquidGlassDrawable gradients confined to the capsule/pill specular rim + top lens (2 + 2 resets)"
fi
if grep -qE '0xF2E7EBF0|0xE614202C' "$GLASS"; then
  fail "v1.2.7: opaque inverted pill constants are back"
else
  ok "v1.2.7: no opaque inverted pill constants (crystal translucent pill only)"
fi
if grep -qF 'for (int i = 5; i >= 1; i--)' "$GLASS"; then
  fail "v1.2.6: old five-layer shadow loop is back"
else
  ok "v1.2.6: shadow has at most two elevation layers"
fi
if awk '/public void draw\(Canvas canvas\)/{f=1} f{print} f&&/^  }/{f=0}' "$GLASS" | grep -qE '(^|[^A-Za-z_])new[[:space:]]'; then
  fail "LiquidGlassDrawable.draw() allocates (new inside draw body)"
else
  ok "LiquidGlassDrawable.draw() allocates nothing"
fi
if grep -qF 'LiquidGlassDrawable.card(c)' src/dev/warage/padfont/Views.java && grep -qF 'static LinearLayout page(Context c, int bottomDp)' src/dev/warage/padfont/Views.java; then
  ok "Views.card uses LiquidGlassDrawable and page() reserves bottom padding for the capsule bar"
else
  fail "Views Liquid Glass card / bottom padding wiring is missing"
fi
AMBIENT=src/dev/warage/padfont/AmbientBackground.java
if grep -qF 'LIGHT_BG = 0xFFFFFFFF' "$AMBIENT" && grep -qF 'DARK_BG = 0xFF000000' "$AMBIENT" \
  && ! grep -qE 'Gradient|ORBS' "$AMBIENT" \
  && grep -qF '<color name="op_background">#FFFFFFFF</color>' res/values/colors.xml \
  && grep -qF '<color name="op_background">#FF000000</color>' res/values-night/colors.xml; then
  ok "v1.2.5: pure #FFFFFF / #000000 solid backdrop (no gradient or coloured orbs) matches op_background"
else
  fail "v1.2.5: AmbientBackground is not a pure white/black backdrop matching op_background"
fi
UPD=src/dev/warage/padfont/AppUpdater.java
for needle in \
  'https://api.github.com/repos/' \
  'REPO = "WaraGe/PadFont"' \
  'RELEASES_LATEST_API' \
  'USER_AGENT = "PadFont/2.0.2"' \
  'RELEASES_LATEST_WEB' \
  'fetchLatestTag(' \
  'fallbackRelease(' \
  'tagFromReleaseLocation(' \
  'checkLatestFromUrls(' \
  'TIMEOUT_MS = 8000' \
  'MAX_NOTES_LINES = 6' \
  'setConnectTimeout' \
  'setReadTimeout' \
  'parseLatestRelease' \
  'compareVersions' \
  'parseSha256File' \
  'sha256Hex' \
  'verifySha256' \
  'summarizeNotes' \
  'downloadToFile' \
  'MessageDigest.getInstance("SHA-256")'; do
  if grep -qF -- "$needle" "$UPD"; then ok "AppUpdater has: $needle"; else fail "AppUpdater missing: $needle"; fi
done
if grep -qF 'GlassDock.setDockPercent' "$MAIN" || grep -qF 'setDockPercent' src/dev/warage/padfont/GlassDock.java; then
  fail "v1.2.7: old blur-live-update GlassDock.setDockPercent hook is back"
else
  ok "v1.2.7: GlassDock blur live-update hook removed (blur 0 %)"
fi
if grep -q 'http://' "$UPD" src/dev/warage/padfont/LiquidGlassDrawable.java src/dev/warage/padfont/UpdateFileProvider.java; then
  fail "cleartext http:// URL in updater/glass/provider sources"
else
  ok "updater, LiquidGlassDrawable and UpdateFileProvider use https / no cleartext URLs"
fi
PROV=src/dev/warage/padfont/UpdateFileProvider.java
for needle in \
  'extends ContentProvider' \
  'dev.warage.padfont.updates' \
  'safeApkName' \
  'getCanonicalPath()' \
  'MODE_READ_ONLY' \
  'application/vnd.android.package-archive' \
  'getCacheDir()'; do
  if grep -qF -- "$needle" "$PROV"; then ok "UpdateFileProvider has: $needle"; else fail "UpdateFileProvider missing: $needle"; fi
done
for needle in \
  'private View buildNavBar()' \
  'LiquidGlassTabBar bar = new LiquidGlassTabBar(this);' \
  'bar.setListener(this::selectTab);' \
  'Views.selectedButton(scopeRow' \
  'Views.page(this, UiSpec.PAGE_BOTTOM_PADDING)' \
  'frame.addView(GlassDock.wrap(scroll, buildNavBar(), UiSpec.BAR_PADDING), navLayoutParams())' \
  'GlyphClass.group(missing)' \
  'apply_confirm_breakdown_button' \
  'addColorOs17Guide(overview);' \
  'guide_store_title' \
  'private void selectTab(String id)' \
  'private void renderPageContent()' \
  'private void buildHomePage(LinearLayout page)' \
  'private void buildSettingsPage(LinearLayout page)' \
  'private void buildGuidePage(LinearLayout page)' \
  '"settings.update", Lang.t("update_title"), Lang.t("update_summary")' \
  'out.putString("tab", tab);' \
  'private void chooseTheme(String mode)' \
  'chooseTheme(ThemeMode.AUTO)' \
  'Lang.t("theme_auto")' \
  'ThemeMode.isDark(ThemeMode.AUTO, newConfig.uiMode & ThemeMode.NIGHT_MASK)' \
  'ThemePreference.followsSystem(this)' \
  'logo.setImageResource(previewIconRes(iconId));' \
  'IconChoice.inAppDrawableName(id)' \
  'private void onInstallUpdateClick()' \
  'private void checkThenInstall()' \
  'private void reconcileUpdateState()' \
  'private String installCompatibility(File apk)' \
  'private void showInstallBlockedDialog(final String reason, final File apk)' \
  'InstallCheck.check(' \
  'i.setClipData(ClipData.newRawUri("apk", uri));' \
  'private void applyDockPercentLive(int percent)' \
  'private void applyCardPercentLive(int percent)' \
  'private void buildGlassSliderCard(LinearLayout body, final boolean dock)' \
  'final GlassSeekBar seek = new GlassSeekBar(this);' \
  'seek.setMax(span);' \
  'new GlassSeekBar.OnChangeListener()' \
  'GlassLevel.saveDock(store, p)' \
  'GlassLevel.saveCard(store, p)' \
  'applyDockPercentLive(p)' \
  'applyCardPercentLive(p)' \
  'private void buildStatusPanel(LinearLayout stCard)' \
  'private void buildFontPanel(LinearLayout pickCard, Typeface tf)' \
  'private void buildScopePanel(LinearLayout scopeCard, String compatErr)' \
  'private void buildRecoveryPanel(LinearLayout runCard)' \
  'Views.hero(' \
  'Views.heroSample(' \
  'Views.ctaButton(' \
  'Views.sectionAccordion(' \
  'new AmbientBackground(this, lastRenderedDark)' \
  'Switch popupSwitch = new Switch(this);' \
  'Lang.t("update_launch_popup")' \
  'P_UPDATE_POPUP = "update_popup"' \
  'AppUpdater.shouldCheckOnLaunch(' \
  'AppUpdater.shouldShowUpdateDialog(' \
  'AppUpdater.silentCheckFailure(manual, installAfter)' \
  'private void checkForUpdate(final boolean manual)' \
  'private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)' \
  'private void startUpdate(final AppUpdater.Release rel)' \
  'private void beginInstall(File apk)' \
  'private void launchInstaller(File apk)' \
  'AppUpdater.checkLatest(current)' \
  'AppUpdater.verifySha256(apk, expected)' \
  'LiquidGlassDrawable.dialog(this)' \
  'canRequestPackageInstalls()' \
  'ACTION_MANAGE_UNKNOWN_APP_SOURCES' \
  'UpdateFileProvider.uriFor(apk.getName())' \
  'Intent.FLAG_GRANT_READ_URI_PERMISSION' \
  'UPDATE_INTERVAL_MS = 24L * 60L * 60L * 1000L' \
  'Lang.t("guide_verified_title")' \
  'Lang.t("guide_verified_text")'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "MainActivity v1.0.0 wiring: $needle"; else fail "MainActivity v1.0.0 wiring missing: $needle"; fi
done
if grep -qF 'src/dev/warage/padfont/AppUpdater.java' tests/run-tests.sh && grep -qF 'dev.warage.padfont.AppUpdaterTest' tests/run-tests.sh && grep -qF 'src/dev/warage/padfont/Tabs.java' tests/run-tests.sh && grep -qF 'src/dev/warage/padfont/GlassLevel.java' tests/run-tests.sh && grep -qF 'dev.warage.padfont.UiModelTest' tests/run-tests.sh; then
  ok "AppUpdater/Tabs/GlassLevel + AppUpdaterTest/UiModelTest are wired into run-tests.sh"
else
  fail "new update/UI sources or tests are not wired into run-tests.sh"
fi
if grep -qF '0.1.0' CHANGELOG.md && grep -qF 'v0.2.10' CHANGELOG.md && grep -qF 'v1.0.0' CHANGELOG.md; then
  ok "CHANGELOG.md holds the past history (v0.1.0 .. v0.2.10) and v1.0.0"
else
  fail "CHANGELOG.md is missing past releases or v1.0.0"
fi
if grep -qF 'v1.0.0' GUIDE-v1.0.md && grep -qF 'CHANGELOG.md' GUIDE-v1.0.md && grep -qF 'OPD2515' GUIDE-v1.0.md && grep -qF 'REQUEST_INSTALL_PACKAGES' GUIDE-v1.0.md && grep -qF 'Liquid Glass' GUIDE-v1.0.md; then
  ok "GUIDE-v1.0.md presents v1.0.0, Liquid Glass, two permissions, device verification and CHANGELOG link"
else
  fail "GUIDE-v1.0.md is missing v1.0.0 presentation pieces"
fi
for code in en zh-CN zh-TW ja ru th; do
  f="docs/README.$code.md"
  if [ -f "$f" ] && readme_contract; then
    ok "docs/README.$code.md presents v1.3.12, the INTERNET update note, OPD2515 and the CHANGELOG / v1.3.12 notes links"
  else
    fail "docs/README.$code.md is missing v1.3.12 presentation pieces"
  fi
done
if grep -qF 'v1.0.0' docs/releases/v1.0.0.md && grep -qF 'SHA-256' docs/releases/v1.0.0.md && grep -qF 'OPD2515' docs/releases/v1.0.0.md && grep -qF 'Liquid Glass' docs/releases/v1.0.0.md && grep -qF 'REQUEST_INSTALL_PACKAGES' docs/releases/v1.0.0.md; then
  ok "docs/releases/v1.0.0.md covers device verification, Liquid Glass, in-app update and SHA-256"
else
  fail "docs/releases/v1.0.0.md is incomplete"
fi

echo "[12] v1.2.9: unified numeric field, update card helpers, picked-font preview, cross patches"
GL=src/dev/warage/padfont/GlassLevel.java
for needle in 'public static int validateInput(String raw)' 'public static int inputValue(String raw)' 'public static int step(int current, int delta)' 'public static String inputErrorKey(int validation)' 'INPUT_OUT_OF_RANGE' 'INPUT_NOT_NUMBER' 'INPUT_EMPTY' 'STEP = 1'; do
  if grep -qF -- "$needle" "$GL"; then ok "v1.2.9 GlassLevel has: $needle"; else fail "v1.2.9 GlassLevel missing: $needle"; fi
done
if grep -qF 'FOCUS_BLOCK_DESCENDANTS' "$MAIN"; then
  fail "v1.2.9: FOCUS_BLOCK_DESCENDANTS forbids keypad editing of the number field"
else
  ok "v1.2.9: no FOCUS_BLOCK_DESCENDANTS (the number field is keypad-editable)"
fi
for needle in 'final EditText value = new EditText(this);' 'value.setInputType(InputType.TYPE_CLASS_NUMBER);' 'final NumberPicker picker = new NumberPicker(this);' 'Views.numberPickerInput(picker)' 'private void openNumberPicker(' 'private boolean showPickerValidation(' 'spec.validate.applyAsInt(raw)' 'spec.step.applyAsInt(applied[0], delta)' 'spec.valueOf.applyAsInt(raw)' 'GlassLevel.inputErrorKey(result)' 'error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);' 'Toast.makeText(MainActivity.this, error.getText(), Toast.LENGTH_SHORT).show();' 'private void restorePickedCache()' 'savePickedCache(fname, fsize);' 'picked-font.ttf.tmp' 'private void refreshPendingSummary()' 'private int signerStateFor(android.content.pm.PackageInfo archive)' 'AppUpdater.releasePageUrl(lastUpdatePageUrl)' 'AppUpdater.shortSha(pendingApkSha)' 'P_UPDATE_PAGE = "update_page"' 'LinearLayout bar = Views.clamped(this);' 'topLp.gravity = Gravity.CENTER_HORIZONTAL;'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.2.9 MainActivity has: $needle"; else fail "v1.2.9 MainActivity missing: $needle"; fi
done
for needle in 'public static boolean isTapWithin(' 'public static void scaleRectInside(' 'if (Float.isNaN(position) || Float.isInfinite(position)) return 0f;' 'if (Float.isNaN(xPx) || Float.isInfinite(xPx)) return -1;' 'if (Float.isNaN(dist) || Float.isInfinite(dist)) return 1f;'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/LiquidGlassTabBarModel.java; then ok "v1.2.9 tab bar model has: $needle"; else fail "v1.2.9 tab bar model missing: $needle"; fi
done
for needle in 'LiquidGlassTabBarModel.isTapWithin(' 'case MotionEvent.ACTION_POINTER_UP:' 'if (Float.isNaN(dx) || Float.isNaN(dy) || Float.isInfinite(dx) || Float.isInfinite(dy)) {'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/LiquidGlassTabBar.java; then ok "v1.2.9 tab bar has: $needle"; else fail "v1.2.9 tab bar missing: $needle"; fi
done
for needle in 'public static String tagFromLatestPageBody(String body)' 'static boolean isAllowedTagLocation(String location)' 'public static String releasePageUrl(String checkedHtmlUrl)' 'public static String shortSha(String sha)' 'public static String signerSummaryKey(int signerState)' 'if (!isAllowedDownloadUrl(au)) continue;' 'String t = readHtmlTagScoped(in, MAX_HTML_BYTES, deadlineNanos);'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.2.9 AppUpdater has: $needle"; else fail "v1.2.9 AppUpdater missing: $needle"; fi
done
for needle in 'static LinearLayout clamped(Context c)' 'static EditText numberPickerInput(View root)' 'label.setMaxLines(3);' 'helpView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);' 'helpView.announceForAccessibility(help);'; do
  if grep -qF -- "$needle" "$VIEWS"; then ok "v1.2.9 Views has: $needle"; else fail "v1.2.9 Views missing: $needle"; fi
done
if grep -qF 'cat > "' "$REPO" 2>/dev/null; then :; fi
if grep -qF 'mv -f ' "$REPO" && grep -qF '.new <<' "$REPO"; then ok "v1.2.9 FontRepository writes script to .new and renames atomically"; else fail "v1.2.9 FontRepository writeHereDoc is not atomic"; fi
if grep -qF '"guide_ota_c10_note"' src/dev/warage/padfont/Guide.java && grep -qF '"guide_ota_c10_note", "• OPD2515 17.0.2.300(CN01)(C.10) OTA' "$LANG"; then ok "v1.2.9 GUIDE 6-language OPD2515 17.0.2.300(CN01) OTA note present"; else fail "v1.2.9 OPD2515 C.10 OTA guide note is missing"; fi
if [ -f docs/releases/v1.2.9.md ] && grep -qF 'PadFont v1.2.9' docs/releases/v1.2.9.md && grep -qF 'v1.3.0' docs/releases/v1.2.9.md; then ok "docs/releases/v1.2.9.md exists with the v1.3.0 candidates"; else fail "docs/releases/v1.2.9.md is missing"; fi

echo "[13] v1.3.0: preview font size, manual API redirects, audit fixes"
PS=src/dev/warage/padfont/PreviewSize.java
if [ -f "$PS" ] && grep -qF 'src/dev/warage/padfont/PreviewSize.java' tests/run-tests.sh; then ok "v1.3.0 PreviewSize.java exists and is wired into run-tests.sh"; else fail "v1.3.0 PreviewSize.java missing or not wired into run-tests.sh"; fi
for needle in 'public static final int MIN_SP = 12;' 'public static final int MAX_SP = 40;' 'public static final int DEFAULT_SP = 22;' 'public static final String KEY = "preview_sp";' 'public static int validateInput(String raw)' 'public static int inputValue(String raw)' 'public static int step(int current, int delta)' 'public static String label(int sp)' 'public static int spFromStored(String raw)' 'public static int fromStore(Lang.Store store)' 'public static void save(Lang.Store store, int sp)' 'GlassLevel.validateRangedInput('; do
  if grep -qF -- "$needle" "$PS"; then ok "v1.3.0 PreviewSize has: $needle"; else fail "v1.3.0 PreviewSize missing: $needle"; fi
done
for needle in 'public static int validateRangedInput(String raw, int min, int max)' 'public static int rangedInputValue(String raw, int min, int max)' 'return validateRangedInput(digitsOf(raw), MIN_PERCENT, MAX_PERCENT);' 'return rangedInputValue(digitsOf(raw), MIN_PERCENT, MAX_PERCENT);'; do
  if grep -qF -- "$needle" "$GL"; then ok "v1.3.0 GlassLevel has: $needle"; else fail "v1.3.0 GlassLevel missing: $needle"; fi
done
for needle in 'public static boolean isAllowedCheckUrl(String url)' 'static String httpGetFollowing(' 'if (allowed == null || !allowed.test(target)) throw new IOException(deniedMessage);' 'AppUpdater::isAllowedCheckUrl' 'static boolean hasSafePath(String path)' 'private static HttpURLConnection openNoRedirect('; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.0 AppUpdater has: $needle"; else fail "v1.3.0 AppUpdater missing: $needle"; fi
done
if grep -qF 'setInstanceFollowRedirects(true)' "$UPD"; then fail "v1.3.0: an automatic-redirect connection helper remains in AppUpdater"; else ok "v1.3.0: no automatic setInstanceFollowRedirects(true) helper remains in AppUpdater"; fi
if grep -qF 'private static HttpURLConnection open(' "$UPD"; then fail "v1.3.0: old auto-redirect open() helper remains"; else ok "v1.3.0: old auto-redirect open() helper removed"; fi
for needle in 'private void buildPreviewSizeCard(LinearLayout body)' 'private void buildNumberFieldCard(LinearLayout body, final NumberField spec)' '"settings.preview_size"' 'field.min = PreviewSize.MIN_SP;' 'field.max = PreviewSize.MAX_SP;' 'PreviewSize::validateInput' 'private int previewSp()' 'Views.heroSample(page, CompareSample.normalize(compareSentence), tf, previewSp());' 'final int compareSizeSp = previewSp();' 'final String displayName = Diagnostics.clip(queryDisplayName(uri), 80);' 'String name = PickedCache.cleanName(storedName);' 'File leftover = new File(getCacheDir(), "picked-font.ttf.tmp");'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.0 MainActivity has: $needle"; else fail "v1.3.0 MainActivity missing: $needle"; fi
done
for needle in '"preview_size_title"' '"preview_size_summary"' '"preview_size_scope"' '"preview_size_slider_desc"' '"preview_size_hint"' '"preview_size_caption"' '"num_range_sp"' '"a11y_num_dec_sp"' '"a11y_num_inc_sp"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.0 Lang has: $needle"; else fail "v1.3.0 Lang missing: $needle"; fi
done
for needle in 'static TextView heroSample(LinearLayout parent, String sentence, Typeface tf, int sp)' 'sample.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);' 'PreviewSize.clamp(sp)'; do
  if grep -qF -- "$needle" "$VIEWS"; then ok "v1.3.0 Views has: $needle"; else fail "v1.3.0 Views missing: $needle"; fi
done
if grep -qF 'if (a == b) return -1;' src/dev/warage/padfont/LiquidGlassTabBarModel.java; then ok "v1.3.0 crossedBoundary same-slot fix present"; else fail "v1.3.0 crossedBoundary same-slot fix missing"; fi
if grep -qF 'String s = Diagnostics.clean(raw).replace(' src/dev/warage/padfont/FontRepository.java && grep -qF 'append("/prev.tmp")' src/dev/warage/padfont/FontRepository.java; then ok "v1.3.0 FontRepository sanitizeDisplayName + prev cleanup present"; else fail "v1.3.0 FontRepository audit fixes missing"; fi
if [ -f docs/releases/v1.3.0.md ] && grep -qF 'PadFont v1.3.0' docs/releases/v1.3.0.md && grep -qF 'v1.3.1' docs/releases/v1.3.0.md; then ok "docs/releases/v1.3.0.md exists with the v1.3.1 candidates"; else fail "docs/releases/v1.3.0.md is missing"; fi

echo "[14] v1.3.1: numeric drafts, cross-patch audit, release page/tag hardening"
for needle in 'public static final class Draft' 'public static String draftText(String raw)' 'public static Draft of(String raw)' 'public static final int DRAFT_MAX_TEXT = 4;' 'only ASCII digits' 'if (t.isEmpty() || t.length() > 9) return -1;'; do
  if grep -qF -- "$needle" "$GL"; then ok "v1.3.1 GlassLevel has: $needle"; else fail "v1.3.1 GlassLevel missing: $needle"; fi
done
for needle in 'public static final class Draft' 'public static Draft of(String raw)' 'GlassLevel.draftText(raw)'; do
  if grep -qF -- "$needle" "$PS"; then ok "v1.3.1 PreviewSize has: $needle"; else fail "v1.3.1 PreviewSize missing: $needle"; fi
done
for needle in 'private String draftTextFor(String key)' 'private void rememberDraft(String key, String raw)' 'private void restoreDraft(String key, String text)' 'final String draftText = draftTextFor(spec.draftKey);' 'value.setText(draftText != null ? draftText : String.valueOf(spec.start));' 'String draftKey;' 'field.draftKey = "preview_sp";' 'private boolean rebuildingPage;' 'rebuildingPage = true;' 'if (rebuildingPage || !v.isAttachedToWindow()) return;' 'out.putString("draft.preview_sp"' 'restoreDraft("preview_sp"' 'AppUpdater.formatBytes(pendingInstall.length())' 'AppUpdater.formatBytes(pendingRelease.apkSize)' 'AppUpdater.formatBytes(rel.apkSize)'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.1 MainActivity has: $needle"; else fail "v1.3.1 MainActivity missing: $needle"; fi
done
for needle in 'static boolean hasUrlSafeChars(String s)' 'static String readHtmlTagScoped(InputStream in, int maxBytes)' 'public static String tagFromLatestPageBody(String body, boolean truncatedAtEnd)' 'public static String formatBytes(long bytes)' 'Math.round(v * 100.0) >= 100000L' 'static String fetchLatestTag(String webLatestUrl, java.util.function.Predicate<String> hopAllowed)' 'redirect to untrusted tag location' 'path.equals("/repos/" + REPO) || path.startsWith("/repos/" + REPO + "/")' 'path.equals("/" + REPO) || path.startsWith("/" + REPO + "/")'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.1 AppUpdater has: $needle"; else fail "v1.3.1 AppUpdater missing: $needle"; fi
done
for needle in 'public static boolean boundaryHapticDue(long lastTickMs, long nowMs)' 'Float.isInfinite(position)' 'Float.isInfinite(xPx)' 'Float.isInfinite(prevPos)'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/LiquidGlassTabBarModel.java; then ok "v1.3.1 tab bar model has: $needle"; else fail "v1.3.1 tab bar model missing: $needle"; fi
done
for needle in 'boolean wasDragging = dragging;' 'if (wasDragging) {' 'boolean finiteDown =' 'grabbing = finiteDown;' 'LiquidGlassTabBarModel.boundaryHapticDue(lastBoundaryTickMs, now)'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/LiquidGlassTabBar.java; then ok "v1.3.1 tab bar has: $needle"; else fail "v1.3.1 tab bar missing: $needle"; fi
done
if grep -qF 'if [ $? -ne 0 ]; then rm -f ' src/dev/warage/padfont/FontRepository.java && grep -qF "echo 'write failed: " src/dev/warage/padfont/FontRepository.java && grep -qF 'if (Character.isHighSurrogate(s.charAt(end - 1))) end--;' src/dev/warage/padfont/FontRepository.java; then ok "v1.3.1 FontRepository writeHereDoc guards + surrogate-safe name cut present"; else fail "v1.3.1 FontRepository audit fixes missing"; fi
if grep -qF '|| { rm -f "$hook_tmp"; return 1; }' assets/padfont/font.sh; then ok "v1.3.1/v1.3.4 font.sh boot hook cleans its temp on failure"; else fail "v1.3.1 font.sh boot hook guard missing"; fi
if grep -qF '"update_apk_size"' "$LANG"; then ok "v1.3.1 Lang has update_apk_size"; else fail "v1.3.1 Lang missing update_apk_size"; fi
if [ -f docs/releases/v1.3.1.md ] && grep -qF 'PadFont v1.3.1' docs/releases/v1.3.1.md && grep -qF 'PadFont-1.3.1.apk' docs/releases/v1.3.1.md && grep -qF 'versionCode 45' docs/releases/v1.3.1.md && grep -qF 'v1.3.2' docs/releases/v1.3.1.md; then ok "docs/releases/v1.3.1.md exists with the APK, versionCode 45 and v1.3.2 candidates"; else fail "docs/releases/v1.3.1.md is missing or incomplete"; fi

echo "[15] v1.3.2: script concurrency, chunk-failure cleanup, collapsible notes, signer fingerprints, 302 policy"
for needle in 'tmp="$STATUS.tmp.$$"' 'mv -f "$tmp" "$STATUS"' 'rm -f "$tmp" 2>/dev/null || true'; do
  if grep -qF -- "$needle" assets/padfont/font.sh; then ok "v1.3.2 font.sh has: $needle"; else fail "v1.3.2 font.sh missing: $needle"; fi
done
if grep -qF '> "$STATUS.tmp"' assets/padfont/font.sh; then fail "v1.3.2: shared status.tmp writer remains in font.sh"; else ok "v1.3.2: font.sh has no shared status.tmp writer"; fi
for needle in 'String writeFileChunked(String path, String content, long timeoutSec)' 'root.su("rm -f " + RootRunner.q(path) + " || true\n", 15);' '.append("/status.tmp ").append(DIR).append("/status.tmp.* || true\n");' '.append(".tmp* ")'; do
  if grep -qF -- "$needle" "$REPO"; then ok "v1.3.2 FontRepository has: $needle"; else fail "v1.3.2 FontRepository missing: $needle"; fi
done
for needle in 'public static final int DOWNLOAD_URL_MAX = 2048;' 'public static final int NOTES_SUMMARY_CHARS = 220;' 'public static final int NOTES_FULL_MAX_CHARS = 4000;' 'public static String shortFingerprint(String sha256)' 'public static boolean notesCollapsible(String body)' 'public static String notesFull(String body)' 'return host.equals("objects.githubusercontent.com")' '|| host.equals("release-assets.githubusercontent.com");'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.2 AppUpdater has: $needle"; else fail "v1.3.2 AppUpdater missing: $needle"; fi
done
if grep -qF 'endsWith(".githubusercontent.com")' "$UPD"; then fail "v1.3.2: wildcard *.githubusercontent.com host allowlist remains"; else ok "v1.3.2: githubusercontent host allowlist is exact (objects + release-assets only)"; fi
for needle in 'P_UPDATE_LAST_OK = "update_last_ok"' 'P_UPDATE_LAST_ERROR = "update_last_error"' 'P_UPDATE_NOTES = "update_notes"' 'P_UPDATE_NOTES_OPEN = "update_notes_open"' 'recordCheckFailure(err);' '.putBoolean(P_UPDATE_LAST_OK, false)' '.putString(P_UPDATE_LAST_ERROR, reason)' 'AppUpdater.notesCollapsible(notesBody)' 'AppUpdater.notesFull(notesBody)' 'Lang.t(expanded ? "update_notes_less" : "update_notes_more")' 'private String installedSignerFingerprint()' 'private String archiveSignerFingerprint(android.content.pm.PackageInfo archive)' 'Lang.f("update_signer_fingerprint", installedSignerFp)' 'Lang.f("update_pending_signer_fingerprint", pendingApkSignerFp)'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.2 MainActivity has: $needle"; else fail "v1.3.2 MainActivity missing: $needle"; fi
done
for needle in '"update_notes_more"' '"update_notes_less"' '"update_signer_fingerprint"' '"update_pending_signer_fingerprint"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.2 Lang has: $needle"; else fail "v1.3.2 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.2.md ] && grep -qF 'PadFont v1.3.2' docs/releases/v1.3.2.md && grep -qF 'PadFont-1.3.2.apk' docs/releases/v1.3.2.md && grep -qF 'versionCode 46' docs/releases/v1.3.2.md && grep -qF 'v1.3.3' docs/releases/v1.3.2.md; then ok "docs/releases/v1.3.2.md exists with the APK, versionCode 46 and v1.3.3 candidates"; else fail "docs/releases/v1.3.2.md is missing or incomplete"; fi

echo "[16] v1.3.3: popup notes/fingerprint/pending meta, card two-row buttons + SHA toggle, cross-patch audit"
for needle in 'public static boolean isSha256Hex(String s)' 'if (!isSha256Hex(sha256)) return "";' 'while (i < n && (line.charAt(i) == '\''#'\'' || line.charAt(i) == '\'' '\'')) i++;' 'final int lineCap = maxChars > 0 ? maxChars : 140;' 'if (maxChars > 0 && sb.length() > maxChars) break;' 'if (hopAllowed == null || !hopAllowed.test(target)) {'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.3 AppUpdater has: $needle"; else fail "v1.3.3 AppUpdater missing: $needle"; fi
done
if grep -qF 'while (line.startsWith("#")) line = line.substring(1).trim();' "$UPD"; then fail "v1.3.3: quadratic heading strip loop remains in AppUpdater"; else ok "v1.3.3: AppUpdater heading strip is linear"; fi
if grep -qF 'if (nowMs < lastTickMs) return false;' src/dev/warage/padfont/LiquidGlassTabBarModel.java; then ok "v1.3.3 tab bar model guards a backwards clock before subtracting"; else fail "v1.3.3 boundaryHapticDue backwards-clock precheck missing"; fi
for needle in 'P_UPDATE_SHA_OPEN = "update_sha_open"' 'private static volatile String installedSignerFpCache = "";' 'if (AppUpdater.isSha256Hex(pendingApkSha))' 'if (pendingName != null && AppUpdater.safeApkName(pendingName)) {' 'LinearLayout pageRow = Views.actions(body);' 'LinearLayout linkRow = Views.actions(body);' 'Lang.t("update_copy_url_btn")' 'Lang.t("update_share_btn")' 'private void copyReleasePage(String url)' 'private void shareReleasePage(String url)' 'Intent.ACTION_SEND' 'private AppUpdater.PendingMeta pendingMeta(' 'android.content.pm.PackageInfo archive, long sizeBytes) {' 'private String pendingMetaCaption(AppUpdater.PendingMeta meta)' '"update_pending_meta",' 'Lang.t(shaOpen ? "update_sha_less" : "update_sha_more")' 'GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);' 'new AlertDialog.Builder(this).setView(box).create();' 'AppUpdater.notesCollapsible(notesBody)' 'AppUpdater.notesFull(notesBody)' 'Lang.f("update_signer_fingerprint", installedFp)'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.3 MainActivity has: $needle"; else fail "v1.3.3 MainActivity missing: $needle"; fi
done
for needle in '"update_copy_url_btn"' '"update_share_btn"' '"update_url_copied_toast"' '"update_share_chooser"' '"update_sha_more"' '"update_sha_less"' '"update_sha_ok_caption"' '"update_pending_meta"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.3 Lang has: $needle"; else fail "v1.3.3 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.3.md ] && grep -qF 'PadFont v1.3.3' docs/releases/v1.3.3.md && grep -qF 'PadFont-1.3.3.apk' docs/releases/v1.3.3.md && grep -qF 'versionCode 47' docs/releases/v1.3.3.md && grep -qF 'isSha256Hex' docs/releases/v1.3.3.md && grep -qF 'update_sha_open' docs/releases/v1.3.3.md && grep -qF 'PendingMeta' docs/releases/v1.3.3.md && grep -qF 'v1.3.4' docs/releases/v1.3.3.md; then ok "docs/releases/v1.3.3.md exists with the APK, versionCode 47, audit fixes and v1.3.4 candidates"; else fail "docs/releases/v1.3.3.md is missing or incomplete"; fi

echo "[17] v1.3.4: asset-size bounds, honest clipboard, pref hygiene, 600 dp columns, a11y, atomic rollback"
for needle in 'public static boolean isValidAssetSize(long size)' 'public static long cleanAssetSize(long size)' 'this.size = cleanAssetSize(size);' 'this.apkSize = cleanAssetSize(apkSize);' 'USER_AGENT = "PadFont/2.0.2";'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.4 AppUpdater has: $needle"; else fail "v1.3.4 AppUpdater missing: $needle"; fi
done
if [ -f src/dev/warage/padfont/PickedCache.java ] && grep -qF 'public static boolean cacheUsable(long fileLength, long savedSize)' src/dev/warage/padfont/PickedCache.java && grep -qF 'PickedCache.java' tests/run-tests.sh; then ok "v1.3.4 PickedCache model wired into run-tests.sh"; else fail "v1.3.4 PickedCache missing or not wired"; fi
for needle in 'private boolean copyToClipboard(String text)' 'if (text == null || text.isEmpty()) return false;' '"copy_failed_toast"' 'if (!(lastUpdateHadNewer && !lastUpdateTag.isEmpty())' 'clearNotesToggle(uiPrefs);' 'clearShaToggle(shaPrefs);' 'LinearLayout scopeRow = Views.buttonColumn(scopeCard);' 'LinearLayout subRow = Views.buttonColumn(runCard);' 'LinearLayout linkColumn = Views.buttonColumn(linksPanel);' 'for (Guide.Link link : Guide.LINKS)' 'String sizeLabel = PreviewSize.label(sp);' 'ScrollView confirmScroll = new ScrollView(this);' 'PreviewSize.clamp(previewSp())' 'private void discardPickedCache(File cache)' 'PickedCache.cacheUsable(cache.isFile() ? cache.length() : -1L, size)' 'final String fname = PickedCache.displayName(displayName);'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.4 MainActivity has: $needle"; else fail "v1.3.4 MainActivity missing: $needle"; fi
done
for needle in 'Lang.t("preview_label") + ", " + PreviewSize.label(size) + ", " + sentence' 'static TextView heroSample(LinearLayout parent, String sentence, Typeface tf, int sp)'; do
  if grep -qF -- "$needle" "$VIEWS"; then ok "v1.3.4 Views has: $needle"; else fail "v1.3.4 Views missing: $needle"; fi
done
for needle in '.append(FONT_FILE).append(".tmp && mv -f ")' '.append("/xml/$b.tmp ")' '.append("/xml/*.tmp ")' 'private static String baseName(String path)'; do
  if grep -qF -- "$needle" "$REPO"; then ok "v1.3.4 FontRepository has: $needle"; else fail "v1.3.4 FontRepository missing: $needle"; fi
done
for needle in 'hook_tmp="$POST_FS.new.$$"' 'cat > "$hook_tmp"' 'mv -f "$hook_tmp" "$POST_FS"'; do
  if grep -qF -- "$needle" assets/padfont/font.sh; then ok "v1.3.4 font.sh has: $needle"; else fail "v1.3.4 font.sh missing: $needle"; fi
done
for needle in '"copy_failed_toast"' 'compare_desc' 'guide_ota_c10_note'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.4 Lang has: $needle"; else fail "v1.3.4 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.4.md ] && grep -qF 'PadFont v1.3.4' docs/releases/v1.3.4.md && grep -qF 'PadFont-1.3.4.apk' docs/releases/v1.3.4.md && grep -qF 'versionCode 48' docs/releases/v1.3.4.md && grep -qF 'isValidAssetSize' docs/releases/v1.3.4.md && grep -qF 'copyToClipboard' docs/releases/v1.3.4.md && grep -qF 'PickedCache' docs/releases/v1.3.4.md && grep -qF 'v1.3.5' docs/releases/v1.3.4.md; then ok "docs/releases/v1.3.4.md exists with the APK, versionCode 48, audit fixes and v1.3.5 candidates"; else fail "docs/releases/v1.3.4.md is missing or incomplete"; fi

echo "[18] v1.3.5: popup link rows, 3-line check history, release-path binding, typed prefs, compare filter"
for needle in 'static boolean releaseDownloadPath(String path)' 'return releaseDownloadPath(path);' 'path.equals("/repos/" + REPO + "/releases")' 'static Object parseJsonDocument(String json)' 'USER_AGENT = "PadFont/2.0.2";'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.5 AppUpdater has: $needle"; else fail "v1.3.5 AppUpdater missing: $needle"; fi
done
if [ -f src/dev/warage/padfont/UpdateHistory.java ] && grep -qF 'public static final int MAX_RECORDS = 10;' src/dev/warage/padfont/UpdateHistory.java && grep -qF 'public static final int MAX_ERROR_CHARS = 120;' src/dev/warage/padfont/UpdateHistory.java && grep -qF 'UpdateHistory.java' tests/run-tests.sh; then ok "v1.3.5 UpdateHistory model wired into run-tests.sh"; else fail "v1.3.5 UpdateHistory missing or not wired"; fi
for needle in 'private static final String P_UPDATE_NOTES_VERSION = "update_notes_version";' 'private static final String P_UPDATE_SHA_APK = "update_sha_apk";' 'private static final String P_UPDATE_HISTORY = "update_check_history";' 'private java.util.List<UpdateHistory.Record> checkHistory()' 'private void recordCheckHistory(boolean ok, long atMs, String error)' 'res.ok, System.currentTimeMillis(), res.ok ? "" : res.error, elapsedMs);' 'Lang.f("update_history_title", checkHistory.size())' 'UpdateHistory.line(rec, formatHistoryTime(rec.atMs))' 'private static String safeStringPref(SharedPreferences prefs, String key, String def)' 'private static boolean safeBoolPref(SharedPreferences prefs, String key, boolean def)' 'private static long safeLongPref(SharedPreferences prefs, String key, long def)' 'Object v = snapshotPrefs(prefs).get(key);' 'private static void clearNotesToggle(SharedPreferences prefs)' 'private static void syncNotesVersion(SharedPreferences prefs, String tag)' 'private static void clearShaToggle(SharedPreferences prefs)' 'private static void syncShaApk(SharedPreferences prefs, String apkName)' 'syncNotesVersion(uiPrefs, rel.displayTag());' 'notesExpanded = safeBoolPref(uiPrefs, P_UPDATE_NOTES_OPEN, false);' 'syncShaApk(uiPrefs, pendingInstall.getName());' 'final String releasePage = AppUpdater.releasePageUrl(rel.htmlUrl);' 'CompareSample.filterInsert(dest, dstart, dend, source, start, end)' 'Lang.t("compare_limit_note")' 'Diagnostics.clip(res.error, 220)'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.5 MainActivity has: $needle"; else fail "v1.3.5 MainActivity missing: $needle"; fi
done
if [ "$(grep -cF '() -> openUrl(releasePage)' "$MAIN")" -ge 2 ] && [ "$(grep -cF '() -> copyReleasePage(releasePage)' "$MAIN")" -ge 2 ] && [ "$(grep -cF '() -> shareReleasePage(releasePage)' "$MAIN")" -ge 2 ]; then ok "v1.3.5 popup and card both carry the release-page link rows"; else fail "v1.3.5 popup link rows missing"; fi
if grep -qF 'public static CharSequence filterInsert' src/dev/warage/padfont/CompareSample.java; then ok "v1.3.5 CompareSample has filterInsert"; else fail "v1.3.5 CompareSample filterInsert missing"; fi
for needle in '"update_history_title"' '"update_hist_ok"' '"update_hist_fail"' '"compare_limit_note"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.5 Lang has: $needle"; else fail "v1.3.5 Lang missing: $needle"; fi
done
if grep -qF 'AccordionPrefs.bool(prefMap, pref, openByDefault)' "$VIEWS"; then ok "v1.3.5/v1.3.7 Views accordion reads prefs type-safely via AccordionPrefs"; else fail "v1.3.5/v1.3.7 Views accordion safe read missing"; fi
if [ -f docs/releases/v1.3.5.md ] && grep -qF 'PadFont v1.3.5' docs/releases/v1.3.5.md && grep -qF 'PadFont-1.3.5.apk' docs/releases/v1.3.5.md && grep -qF 'versionCode 49' docs/releases/v1.3.5.md && grep -qF 'releaseDownloadPath' docs/releases/v1.3.5.md && grep -qF 'UpdateHistory' docs/releases/v1.3.5.md && grep -qF 'filterInsert' docs/releases/v1.3.5.md && grep -qF 'v1.3.6' docs/releases/v1.3.5.md; then ok "docs/releases/v1.3.5.md exists with the APK, versionCode 49, the new features, audit fixes and v1.3.6 candidates"; else fail "docs/releases/v1.3.5.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.9' GUIDE-v1.0.md; then ok "README.md and GUIDE-v1.0.md present v1.3.9"; else fail "README/GUIDE missing v1.3.9"; fi

echo "[19] v1.3.6: check-history clear, classified failure reasons, diagnostics copy/share, audit"
HIST=src/dev/warage/padfont/UpdateHistory.java
for needle in 'public static final long MAX_AT_MS = 4_102_444_800_000L;' 'public static String failureReasonKey(String rawError)' 'public static String reasonLabel(String rawError)' 'public static int httpStatus(String rawError)' 'public static String line(Record rec, String timeText)' 'Lang.t(rec.ok ? "update_hist_ok" : "update_hist_fail")' 'public static String diagnostics(' 'public static String shareFallbackMessage(boolean copied)' 'public static final int MAX_REPORT_CHARS = 2000;' 'public static long cleanAt(long atMs)'; do
  if grep -qF -- "$needle" "$HIST"; then ok "v1.3.6 UpdateHistory has: $needle"; else fail "v1.3.6 UpdateHistory missing: $needle"; fi
done
for needle in 'private static final int MAX_DEPTH = 64;' 'JSON nesting too deep' 'public static String sha256Digest(String digest)' 'String digestSha = apk == null ? null : sha256Digest(apk.digest);' 'String desired = "PadFont-" + version + ".apk";'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.6 AppUpdater has: $needle"; else fail "v1.3.6 AppUpdater missing: $needle"; fi
done
if [ "$(grep -cF 'safeApkName(a.name)' src/dev/warage/padfont/AppUpdater.java)" -eq 1 ] && grep -qF 'if (a.name.equals(desired) && safeApkName(a.name)) {' src/dev/warage/padfont/AppUpdater.java; then ok "v1.3.6 AppUpdater parseLatestRelease binds only PadFont-<version>.apk (no other-version fallback)"; else fail "v1.3.6 AppUpdater still falls back to another version asset"; fi
for needle in 'private void confirmClearCheckHistory()' 'private int clearCheckHistory()' 'Lang.f("update_history_clear_a11y", checkHistory.size())' 'Lang.t("update_diag_copy_btn")' 'Lang.t("update_diag_share_btn")' 'UpdateHistory.line(rec, formatHistoryTime(rec.atMs))' 'private String buildUpdateDiagnostics()' 'private void copyUpdateDiagnostics()' 'private void shareUpdateDiagnostics()' 'private void toastCopied(boolean copied, String okMessage)' 'UpdateHistory.shareFallbackMessage(copied)' 'private static String formatHistoryTime(long ms)' 'lastUpdateCheckMs = UpdateHistory.cleanAt(safeLongPref(p, P_UPDATE_LAST_MS, 0L));' 'catch (RuntimeException ignored)' 'UPDATE_CHECK.reset();' 'UpdateHistory.reasonLabel(lastUpdateError)'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.6 MainActivity has: $needle"; else fail "v1.3.6 MainActivity missing: $needle"; fi
done
for needle in '"update_history_clear_btn"' '"update_history_clear_title"' '"update_history_clear_body"' '"update_history_cleared_toast"' '"update_reason_http_403"' '"update_reason_offline"' '"update_reason_timeout"' '"update_reason_tls"' '"update_reason_bad_response"' '"update_reason_blocked"' '"update_diag_copy_btn"' '"update_diag_share_btn"' '"update_diag_copied_toast"' '"update_diag_share_fallback_copied"' '"update_diag_title"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.6 Lang has: $needle"; else fail "v1.3.6 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.6.md ] && grep -qF 'PadFont v1.3.6' docs/releases/v1.3.6.md && grep -qF 'PadFont-1.3.6.apk' docs/releases/v1.3.6.md && grep -qF 'versionCode 50' docs/releases/v1.3.6.md && grep -qF 'update_history_clear_btn' docs/releases/v1.3.6.md && grep -qF 'update_reason_http_403' docs/releases/v1.3.6.md && grep -qF 'update_diag_copy_btn' docs/releases/v1.3.6.md && grep -qF 'MAX_AT_MS' docs/releases/v1.3.6.md && grep -qF 'MAX_DEPTH' docs/releases/v1.3.6.md && grep -qF 'v1.3.7' docs/releases/v1.3.6.md; then ok "docs/releases/v1.3.6.md exists with the APK, versionCode 50, the new features, audit fixes and v1.3.7 candidates"; else fail "docs/releases/v1.3.6.md is missing or incomplete"; fi


echo "[20] v1.3.7: popup history/diagnostics, next-action callout, canonical tag, accordion pref cleanup, snapshotPrefs"
for needle in 'public static String nextActionKey(String rawError)' 'public static String nextAction(String rawError)' 'public static String nextAction(Record rec)' 'public static String summaryLine(List<Record> records)' 'update_next_offline' 'update_next_http_403' 'update_next_timeout' 'update_hist_summary'; do
  if grep -qF -- "$needle" "$HIST"; then ok "v1.3.7 UpdateHistory has: $needle"; else fail "v1.3.7 UpdateHistory missing: $needle"; fi
done
for needle in 'public static boolean canonicalReleaseTag(String tag)' 'if (!canonicalReleaseTag(t)) throw new IOException("bad release tag " + t);' 'if (!canonicalReleaseTag(tag)) return false;' '("v" + version).equals(tag)'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.7 AppUpdater has: $needle"; else fail "v1.3.7 AppUpdater missing: $needle"; fi
done
if [ -f src/dev/warage/padfont/AccordionPrefs.java ] && grep -qF 'public final class AccordionPrefs' src/dev/warage/padfont/AccordionPrefs.java && grep -qF 'AccordionPrefs.java' tests/run-tests.sh && grep -qF 'public static List<String> staleKeys(Map<String, ?> all)' src/dev/warage/padfont/AccordionPrefs.java; then ok "v1.3.7 AccordionPrefs whitelist/cleanup model wired into run-tests.sh"; else fail "v1.3.7 AccordionPrefs missing or not wired"; fi
for needle in 'AccordionPrefs.OPEN_PREFIX + key' 'AccordionPrefs.HELP_PREFIX + key' 'AccordionPrefs.bool(prefMap, pref, openByDefault)' 'private static java.util.Map<String, ?> prefSnapshot(' ; do
  if grep -qF -- "$needle" "$VIEWS"; then ok "v1.3.7 Views has: $needle"; else fail "v1.3.7 Views missing: $needle"; fi
done
for needle in 'private void cleanOrphanAccordionPrefs()' 'AccordionPrefs.staleKeys(snapshotPrefs(p))' 'private static java.util.Map<String, ?> snapshotPrefs(SharedPreferences prefs)' 'Object v = snapshotPrefs(prefs).get(key);' 'java.util.List<UpdateHistory.Record> dialogHistory = checkHistory();' 'Views.caption(content, Lang.f("update_history_title", dialogHistory.size()));' 'String dialogSummary = UpdateHistory.summaryLine(dialogHistory);' 'String dialogNext = UpdateHistory.nextAction(dialogHistory.get(0));' 'Views.callout(content, Views.Tone.WARNING, Lang.t("update_next_title"), dialogNext);' 'dialogDiagCopy.setContentDescription(Lang.t("update_diag_copy_a11y"));' 'String historySummary = UpdateHistory.summaryLine(checkHistory);' 'String nextAction = UpdateHistory.nextAction(checkHistory.get(0));' 'Views.callout(body, Views.Tone.WARNING, Lang.t("update_next_title"), nextAction);' 'private String cleanUpdateError(String raw)' 'Lang.f("update_failed", cleanUpdateError(safeError))' ': Lang.f("update_failed", cleanUpdateError(lastUpdateError))'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.7 MainActivity has: $needle"; else fail "v1.3.7 MainActivity missing: $needle"; fi
done
for needle in '"update_next_title"' '"update_next_offline"' '"update_next_http_403"' '"update_next_timeout"' '"update_hist_summary"' '"update_error_unknown"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.7 Lang has: $needle"; else fail "v1.3.7 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.7.md ] && grep -qF 'PadFont v1.3.7' docs/releases/v1.3.7.md && grep -qF 'PadFont-1.3.7.apk' docs/releases/v1.3.7.md && grep -qF 'versionCode 51' docs/releases/v1.3.7.md && grep -qF 'canonicalReleaseTag' docs/releases/v1.3.7.md && grep -qF 'update_next_http_403' docs/releases/v1.3.7.md && grep -qF 'update_diag_copy_btn' docs/releases/v1.3.7.md && grep -qF 'AccordionPrefs' docs/releases/v1.3.7.md && grep -qF 'snapshotPrefs' docs/releases/v1.3.7.md && grep -qF 'v1.3.8' docs/releases/v1.3.7.md; then ok "docs/releases/v1.3.7.md exists with the APK, versionCode 51, the new features, audit fixes and v1.3.8 candidates"; else fail "docs/releases/v1.3.7.md is missing or incomplete"; fi

echo "[21] v1.3.8: 16 s check budget, download retries + .part, strict sha256/digest/reconcileSha, audit"
UPDCHECK=src/dev/warage/padfont/UpdateCheck.java
if [ -f "$UPDCHECK" ] && grep -qF 'public static final int TOTAL_MS = 16000;' "$UPDCHECK" && grep -qF 'public static long deadline(long startNanos)' "$UPDCHECK" && grep -qF 'public static long remainingMs(long deadlineNanos, long nowNanos)' "$UPDCHECK" && grep -qF 'public static boolean expired(long deadlineNanos, long nowNanos)' "$UPDCHECK" && grep -qF 'public static int hopTimeoutMs(int configuredMs, long remainingMs)' "$UPDCHECK" && grep -qF 'UpdateCheck.java' tests/run-tests.sh; then ok "v1.3.8 UpdateCheck 16 s budget model wired into run-tests.sh"; else fail "v1.3.8 UpdateCheck missing or not wired"; fi
for needle in 'public static final int DOWNLOAD_MAX_TRIES = 3;' 'public static final long DOWNLOAD_RETRY_BASE_MS = 800L;' 'public static final class DownloadResult' 'static DownloadResult downloadWithRetries(' 'static long downloadAttempt(' 'public static long downloadRetryPauseMs(int failedAttempt)' 'public static boolean isSpaceFailure(String error)' 'public static boolean isRetryableDownloadError(String error)' 'if (connectTimeoutMs <= 0 || readTimeoutMs <= 0) throw new IOException("timeout");' 'UpdateCheck.deadline(System.nanoTime())' 'UpdateCheck.hopTimeoutMs(' 'UpdateCheck.remainingMs(' 'UpdateCheck.expired(' 'public static String sha256Digest(String digest)' 'public static String reconcileSha(String apiDigestHex, String shaFileText)' 'private static boolean containsSha256HexRun(String s)' 'String digestSha = apk == null ? null : sha256Digest(apk.digest);' 'if (declared > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");' 'if (declared >= 0L && total != declared)'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.8 AppUpdater has: $needle"; else fail "v1.3.8 AppUpdater missing: $needle"; fi
done
if [ "$(grep -cF 'throw new IOException(r.error);' "$UPD")" -ge 1 ] && grep -qF 'downloadWithRetries(' "$UPD" && grep -qF 'DOWNLOAD_MAX_TRIES,' "$UPD" && grep -qF 'part.delete();' "$UPD"; then ok "v1.3.8 downloadToFile is wired to the pure-Java retry core with .part cleanup"; else fail "v1.3.8 downloadToFile retry wiring missing"; fi
for needle in 'UPDATE_CHECK_WORKER.execute(' 'UPDATE_DOWNLOAD_WORKER.execute(' 'UPDATE_CHECK.reset();' 'UPDATE_DOWNLOAD.reset();' 'AppUpdater.reconcileSha(digest, shaText)' 'AppUpdater.isSpaceFailure(msg)' 'Lang.t("update_download_space")' 'stateView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);' 'private void announceUpdateStatus()' 'root.announceForAccessibility(text)' 'announceUpdateStatus();'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.8 MainActivity has: $needle"; else fail "v1.3.8 MainActivity missing: $needle"; fi
done
if ! grep -qF 'Lang.t("update_downloading").equals(updateMessage)' "$MAIN" && ! grep -qF 'Lang.t("update_verifying").equals(updateMessage)' "$MAIN"; then ok "v1.3.8 audit: the interrupted-download message is cleared unconditionally (no stale message across languages)"; else fail "v1.3.8 audit: old language-dependent download message comparison is still present"; fi
if grep -qF '"update_download_space"' "$LANG"; then ok "v1.3.8 Lang has: update_download_space (6 languages)"; else fail "v1.3.8 Lang missing: update_download_space"; fi
if [ -f docs/releases/v1.3.8.md ] && grep -qF 'PadFont v1.3.8' docs/releases/v1.3.8.md && grep -qF 'PadFont-1.3.8.apk' docs/releases/v1.3.8.md && grep -qF 'versionCode 52' docs/releases/v1.3.8.md && grep -qF 'TOTAL_MS' docs/releases/v1.3.8.md && grep -qF 'downloadWithRetries' docs/releases/v1.3.8.md && grep -qF 'reconcileSha' docs/releases/v1.3.8.md && grep -qF 'update_download_space' docs/releases/v1.3.8.md && grep -qF 'v1.3.9' docs/releases/v1.3.8.md; then ok "docs/releases/v1.3.8.md exists with the APK, versionCode 52, the new features, audit fixes and v1.3.9 candidates"; else fail "docs/releases/v1.3.8.md is missing or incomplete"; fi

echo "[22] v1.3.9: 5 records, counted filter chips, success rate, elapsed ms, retry progress + cancel, popup history details"
for needle in 'public static final int MAX_RECORDS = 10;' 'public static final long MAX_ELAPSED_MS = 60000L;' 'public static long cleanElapsed(long elapsedMs)' 'public static String elapsedText(long elapsedMs)' 'public static final String[] FILTERS = {FILTER_ALL, FILTER_SUCCESS, FILTER_FAILURE};' 'public static String normalizeFilter(String filter)' 'public static String filterLabel(String filter)' 'public static List<Record> filter(List<Record> source, String filter)' 'public static String emptyFilterText(String filter)' 'public static int count(List<Record> source, String filter)' 'public static String chipLabel(String filter, List<Record> history)' 'public static String rateLine(List<Record> history)' 'private static boolean isWordChar(char c)' 'private static final String[] GITHUB_HOSTS' ',\"ms\":' ; do
  if grep -qF -- "$needle" "$HIST"; then ok "v1.3.9 UpdateHistory has: $needle"; else fail "v1.3.9 UpdateHistory missing: $needle"; fi
done
for needle in 'public static final long NO_DEADLINE = Long.MAX_VALUE;' 'public static int hopTimeout(int configuredMs, long deadlineNanos, long nowNanos)' 'leftNanos % 1_000_000L == 0L' 'return nowNanos >= deadlineNanos;' ; do
  if grep -qF -- "$needle" "$UPDCHECK"; then ok "v1.3.9 UpdateCheck has: $needle"; else fail "v1.3.9 UpdateCheck missing: $needle"; fi
done
for needle in 'interface RetryListener' 'void onRetry(int retry, int totalRetries);' 'public static long downloadToFile(String url, File dst, RetryListener listener)' 'RetryListener retryListener,' 'retryListener.onRetry(attempt, totalRetries);' 'public static boolean isInterruptError(String error)' 'if (t instanceof Error) {' 'if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");' 'if (!handedOff) c.disconnect();' 'USER_AGENT = "PadFont/2.0.2";' ; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.9 AppUpdater has: $needle"; else fail "v1.3.9 AppUpdater missing: $needle"; fi
done
for needle in 'P_UPDATE_HISTORY_FILTER = "update_history_filter"' 'P_UPDATE_HISTORY_OPEN = "update_history_open"' 'UpdateHistory.rateLine(checkHistory)' 'Views.filterChip(' 'UpdateHistory.chipLabel(f, checkHistory)' 'UpdateHistory.filter(checkHistory, currentFilter)' 'UpdateHistory.emptyFilterText(currentFilter)' 'this::cancelUpdateDownload' 'private void cancelUpdateDownload()' 'if (t != null) t.interrupt();' 'UPDATE_DOWNLOAD_THREAD' '(retry, totalRetries) ->' 'running.onRetry(retry, totalRetries)' 'public void onRetry(int retry, int totalRetries)' 'Lang.f("update_download_retry", retry, totalRetries)' 'AppUpdater.isInterruptError(msg)' 'Lang.t("update_download_canceled")' 'Thread.interrupted();' 'checkStartNanos' 'UpdateHistory.cleanElapsed((System.nanoTime() - checkStartNanos) / 1_000_000L)' 'UpdateHistory.elapsedText(hist.get(0).elapsedMs)' '.putString(P_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL)' 'confirmClearCheckHistory(final Runnable onCleared)' 'UpdateHistory.toggleLabel(historyOpen)' 'UpdateHistory.toggleA11y(dialogShown, historyOpen)' 'Lang.t("update_diag_share_btn"), this::shareUpdateDiagnostics' ; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.9 MainActivity has: $needle"; else fail "v1.3.9 MainActivity missing: $needle"; fi
done
for needle in 'static TextView filterChip(Context c, String label, boolean selected, Runnable onClick)' 'Lang.f("a11y_chip_selected", label)' 't.setSelected(selected);' ; do
  if grep -qF -- "$needle" "$VIEWS"; then ok "v1.3.9 Views has: $needle"; else fail "v1.3.9 Views missing: $needle"; fi
done
for needle in '"update_hist_elapsed"' '"update_hist_rate"' '"update_filter_all"' '"update_filter_empty_ok"' '"update_filter_empty_fail"' '"update_history_more"' '"update_history_less"' '"update_download_retry"' '"update_download_cancel_btn"' '"update_download_canceling"' '"update_download_canceled"' '"a11y_chip_selected"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.9 Lang has: $needle"; else fail "v1.3.9 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.9.md ] && grep -qF 'PadFont v1.3.9' docs/releases/v1.3.9.md && grep -qF 'PadFont-1.3.9.apk' docs/releases/v1.3.9.md && grep -qF 'versionCode 53' docs/releases/v1.3.9.md && grep -qF 'downloadWithRetries' docs/releases/v1.3.9.md && grep -qF 'RetryListener' docs/releases/v1.3.9.md && grep -qF 'rateLine' docs/releases/v1.3.9.md && grep -qF 'update_download_retry' docs/releases/v1.3.9.md && grep -qF 'update_history_less' docs/releases/v1.3.9.md && grep -qF 'MAX_RECORDS' docs/releases/v1.3.9.md && grep -qF 'v1.3.10' docs/releases/v1.3.9.md; then ok "docs/releases/v1.3.9.md exists with the APK, versionCode 53, the new features, audit fixes and v1.3.10 candidates"; else fail "docs/releases/v1.3.9.md is missing or incomplete"; fi

echo "[23] v1.3.10: PrefsBackup screen-state JSON, 3-minute download budget, token masking, budget timeout label, share template"
if [ -f src/dev/warage/padfont/PrefsBackup.java ] && grep -qF 'public final class PrefsBackup' src/dev/warage/padfont/PrefsBackup.java && grep -qF 'PrefsBackup.java' tests/run-tests.sh && grep -qF 'PrefsBackupTest.java' tests/run-tests.sh; then ok "v1.3.10 PrefsBackup model and test wired into run-tests.sh"; else fail "v1.3.10 PrefsBackup missing or not wired"; fi
for needle in 'public static final int MAX_JSON_CHARS = 8192;' 'public static String export(Map<String, ?> prefs)' 'public static Restore parse(String json)' 'public static boolean isAllowedKey(String key)' 'public static boolean isValidFilter(String filter)' 'HISTORY_OPEN_KEY = "update_history_open"' 'FILTER_KEY = "update_history_filter"' ; do
  if grep -qF -- "$needle" src/dev/warage/padfont/PrefsBackup.java; then ok "v1.3.10 PrefsBackup has: $needle"; else fail "v1.3.10 PrefsBackup missing: $needle"; fi
done
for needle in 'public static String maskTokens(String raw)' 'static boolean sensitiveParamName(String name)' 'public static String timeoutBudgetLabel()' 'update_reason_timeout_budget' 'public static String filterStateLine(String filter, List<Record> records)' 'public static String diagShareSubject(String version)' 'public static String diagShareBody(' 'update_diag_summary' 'return Diagnostics.clip(maskTokens(Diagnostics.clean(bounded)), MAX_ERROR_CHARS);' ; do
  if grep -qF -- "$needle" "$HIST"; then ok "v1.3.10 UpdateHistory has: $needle"; else fail "v1.3.10 UpdateHistory missing: $needle"; fi
done
for needle in 'public static final int DOWNLOAD_TOTAL_MS = 180_000;' 'public static long downloadDeadline(long startNanos)' 'startNanos > Long.MAX_VALUE - add ? Long.MAX_VALUE : startNanos + add;' 'int hopConnect = UpdateCheck.hopTimeout(connectTimeoutMs, deadlineNanos, System.nanoTime());' 'UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()) <= pause' 'USER_AGENT = "PadFont/2.0.2";' ; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.10 AppUpdater has: $needle"; else fail "v1.3.10 AppUpdater missing: $needle"; fi
done
for needle in 'private void buildPrefsBackupSection(LinearLayout page)' 'buildPrefsBackupSection(page);' 'private void copyPrefsBackup()' 'private void showRestorePrefsDialog()' 'private int applyPrefsBackup(PrefsBackup.Restore r)' 'PrefsBackup.export(snapshotPrefs(p))' 'PrefsBackup.parse(text)' 'for (String key : PrefsBackup.allKeys()) {' 'UpdateHistory.diagShareBody(version, report, currentFilter, checkHist, dlHist)' 'UpdateHistory.diagShareSubject(version)' 'this::copyPrefsBackup' 'this::showRestorePrefsDialog' ; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.10 MainActivity has: $needle"; else fail "v1.3.10 MainActivity missing: $needle"; fi
done
if ! grep -qF 'uiPrefs.edit().remove(P_UPDATE_HISTORY_FILTER).apply();' "$MAIN"; then ok "v1.3.10 audit: rendering an empty history no longer deletes a restored filter pref"; else fail "v1.3.10 audit: empty-history render still deletes the filter pref"; fi
for needle in '"update_reason_timeout_budget"' '"update_diag_subject"' '"update_diag_header"' '"update_diag_summary"' '"update_filter_state"' '"share_no_app_copied"' '"share_unavailable_failed"' '"settings_backup_title"' '"settings_backup_caption"' '"settings_backup_copy_btn"' '"settings_backup_restore_btn"' '"settings_backup_copied_toast"' '"settings_backup_restore_title"' '"settings_backup_restore_hint"' '"settings_backup_restore_positive"' '"settings_backup_restore_negative"' '"settings_backup_restored_toast"' '"settings_backup_restored_ignored_toast"' '"settings_backup_invalid_toast"' '"settings_backup_empty_toast"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.10 Lang has: $needle"; else fail "v1.3.10 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.10.md ] && grep -qF 'PadFont v1.3.10' docs/releases/v1.3.10.md && grep -qF 'PadFont-1.3.10.apk' docs/releases/v1.3.10.md && grep -qF 'versionCode 54' docs/releases/v1.3.10.md && grep -qF 'PrefsBackup' docs/releases/v1.3.10.md && grep -qF 'maskTokens' docs/releases/v1.3.10.md && grep -qF 'DOWNLOAD_TOTAL_MS' docs/releases/v1.3.10.md && grep -qF 'update_reason_timeout_budget' docs/releases/v1.3.10.md && grep -qF 'update_diag_subject' docs/releases/v1.3.10.md && grep -qF 'v1.3.11' docs/releases/v1.3.10.md; then ok "docs/releases/v1.3.10.md exists with the APK, versionCode 54, the new features, audit fixes and v1.3.11 candidates"; else fail "docs/releases/v1.3.10.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.10' GUIDE-v1.0.md && grep -qF '## v1.3.10' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.10"; else fail "README/GUIDE/CHANGELOG missing v1.3.10"; fi

echo "[24] v1.3.11: download progress % (UpdateProgress), filter stats line, diagnostics extension (last download · filter stats · collapse), collapse parity, audit"
PROG=src/dev/warage/padfont/UpdateProgress.java
if [ -f "$PROG" ] && grep -qF 'public final class UpdateProgress' "$PROG" && grep -qF 'UpdateProgress.java' tests/run-tests.sh; then ok "v1.3.11 UpdateProgress model wired into run-tests.sh"; else fail "v1.3.11 UpdateProgress missing or not wired"; fi
for needle in 'public static boolean isDeterminate(long total)' 'public static int percent(long done, long total)' 'public static String size(long bytes)' 'public static String format(long done, long total)'; do
  if grep -qF -- "$needle" "$PROG"; then ok "v1.3.11 UpdateProgress has: $needle"; else fail "v1.3.11 UpdateProgress missing: $needle"; fi
done
for needle in 'public static final long PROGRESS_MIN_STEP_BYTES = 64L * 1024L;' 'interface ProgressListener' 'void onProgress(long bytesRead, long totalBytes);' 'static boolean shouldNotifyProgress(' 'notifyProgress(progress, 0L, -1L);' 'final long progressTotal = declared > 0L ? declared : -1L;' 'shouldNotifyProgress(notified, lastNotifiedDone, total, progressTotal)' 'if (lastNotifiedDone != total) {' 'String url, File dst, RetryListener listener, ProgressListener progress)' 'notifyProgress(progress, 0L, progressTotal);'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.11 AppUpdater has: $needle"; else fail "v1.3.11 AppUpdater missing: $needle"; fi
done
for needle in 'public static final int COLLAPSED_VISIBLE_RECORDS = 5;' 'public static final int MIN_COLLAPSE_RECORDS = COLLAPSED_VISIBLE_RECORDS + 1;' 'public static boolean collapsible(List<Record> shown)' 'public static List<Record> visibleRecords(List<Record> shown, boolean expanded)' 'public static String toggleLabel(boolean expanded)' 'public static String toggleA11y(List<Record> shown, boolean expanded)' 'public static String filterStatsLine(String filter, List<Record> records)' 'public static String collapseStateLine(String filter, List<Record> records, boolean open)' 'public static String lastDownloadLine(' 'update_diag_last_download' 'update_diag_filter_stats' 'update_diag_collapse' 'update_collapse_closed'; do
  if grep -qF -- "$needle" "$HIST"; then ok "v1.3.11 UpdateHistory has: $needle"; else fail "v1.3.11 UpdateHistory missing: $needle"; fi
done
for needle in 'P_UPDATE_LAST_DL_AT = "update_last_download_at"' 'P_UPDATE_LAST_DL_RESULT = "update_last_download_result"' 'P_UPDATE_LAST_DL_FILE = "update_last_download_file"' 'P_UPDATE_LAST_DL_DETAIL = "update_last_download_detail"' 'private static final class DownloadProgress {' 'private static volatile DownloadProgress downloadProgress =' 'static String downloadProgressText()' 'private void applyUpdateStateText()' 'updateStateView = stateView;' 'private static volatile boolean updateDownloadCancelRequested;' 'private static volatile boolean updateDownloadCanceling;' 'updateDownloadCancelRequested = true;' 'updateDownloadCanceling = true;' 'noteDownloadProgress(bytesRead, totalBytes);' 'noteDownloadRetry(retry, totalRetries);' 'public void onDownloadProgress(long bytesRead, long totalBytes)' 'updateMessage = downloadProgressText();' 'UpdateHistory.filterStatsLine(currentFilter, checkHistory)' 'UpdateHistory.filterStatsLine(dialogFilter, dialogHistory)' 'UpdateHistory.collapseStateLine(' 'DownloadHistory.line(dlRec, formatHistoryTime(dlRec.atMs))' 'UpdateHistory.toggleLabel(historyOpen)' 'UpdateHistory.toggleA11y(dialogShown, historyOpen)' 'UpdateHistory.visibleRecords(dialogShown, !historyCollapsible || historyOpen)' '.remove(P_UPDATE_HISTORY_OPEN)' 'if (updateDownloadCancelRequested) {' 'UpdateDelivery target = UPDATE_DOWNLOAD.peek();' 'UpdateDelivery running = UPDATE_DOWNLOAD.peek();' 'String live = downloadProgressText();' 'applyUpdateStateText();' 'resetDownloadProgress();'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.11 MainActivity has: $needle"; else fail "v1.3.11 MainActivity missing: $needle"; fi
done
if ! grep -qF 'final UpdateDelivery running = UPDATE_DOWNLOAD.peek();' "$MAIN"; then ok "v1.3.11 audit: retry/verify callbacks are peeked inside the main-thread runnable (no stale worker-thread capture)"; else fail "v1.3.11 audit: stale worker-thread peek capture is back"; fi
for needle in '"update_history_toggle_a11y"' '"update_download_progress"' '"update_download_retry_prefix"' '"update_filter_stats"' '"update_filter_stats_rate"' '"update_collapse_flat"' '"update_collapse_open"' '"update_collapse_closed"' '"update_last_dl_ok"' '"update_last_dl_canceled"' '"update_last_dl_space"' '"update_last_dl_failed"' '"update_diag_last_download"' '"update_diag_filter_stats"' '"update_diag_collapse"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.11 Lang has: $needle"; else fail "v1.3.11 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.11.md ] && grep -qF 'PadFont v1.3.11' docs/releases/v1.3.11.md && grep -qF 'PadFont-1.3.11.apk' docs/releases/v1.3.11.md && grep -qF 'versionCode 55' docs/releases/v1.3.11.md && grep -qF 'UpdateProgress' docs/releases/v1.3.11.md && grep -qF 'filterStatsLine' docs/releases/v1.3.11.md && grep -qF 'collapseStateLine' docs/releases/v1.3.11.md && grep -qF 'lastDownloadLine' docs/releases/v1.3.11.md && grep -qF 'update_download_progress' docs/releases/v1.3.11.md && grep -qF 'v1.3.12' docs/releases/v1.3.11.md; then ok "docs/releases/v1.3.11.md exists with the APK, versionCode 55, the new features, audit fixes and v1.3.12 candidates"; else fail "docs/releases/v1.3.11.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.11' GUIDE-v1.0.md && grep -qF '## v1.3.11' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.11"; else fail "README/GUIDE/CHANGELOG missing v1.3.11"; fi

echo "[25] v1.3.12: ⓘ help icon + full-row accordion header + horizontal progress bar + download history 3 + audit"
DLH=src/dev/warage/padfont/DownloadHistory.java
if [ -f "$DLH" ] && grep -qF 'public final class DownloadHistory' "$DLH" && grep -qF 'DownloadHistory.java' tests/run-tests.sh; then ok "v1.3.12 DownloadHistory model wired into run-tests.sh"; else fail "v1.3.12 DownloadHistory missing or not wired"; fi
for needle in 'public static final int MAX_RECORDS = 10;' 'public static String normalizeResult(String raw)' 'public static String line(Record rec, String timeText)' 'public static List<Record> parse(String raw)' 'public static String append(String raw, String result, long atMs, String file, String detail) {'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.12 DownloadHistory has: $needle"; else fail "v1.3.12 DownloadHistory missing: $needle"; fi
done
for needle in 'public static final int BAR_INDETERMINATE = -1;' 'public static final int BAR_HIDDEN = -2;' 'public static int barState(boolean active, boolean canceling, long done, long total)' 'public static int cancelOutcome(boolean cancelRequested, boolean ok, boolean interrupted)'; do
  if grep -qF -- "$needle" "$PROG"; then ok "v1.3.12 UpdateProgress has: $needle"; else fail "v1.3.12 UpdateProgress missing: $needle"; fi
done
for needle in 'List<String> downloadLines)' 'appendDownloadLines(sb, downloadLines);' 'static long wholeNumber(Object v) {' 'static String jsonString(String s) {' 'A-Za-z0-9._~+/=-]+\\*{3,}'; do
  if grep -qF -- "$needle" "$HIST"; then ok "v1.3.12 UpdateHistory has: $needle"; else fail "v1.3.12 UpdateHistory missing: $needle"; fi
done
for needle in 'P_UPDATE_DOWNLOAD_HISTORY = "update_download_history"' 'private ProgressBar updateProgressBar;' 'private ProgressBar addUpdateProgressBar(LinearLayout parent)' 'static int downloadProgressBarPercent()' 'private void applyUpdateProgressBar()' 'private java.util.List<DownloadHistory.Record> downloadHistory()' 'private int clearDownloadHistory()' 'private void confirmClearDownloadHistory()' 'DownloadHistory.append(' 'Views.ProgressBarTrack(this)' 'if (pct == UpdateProgress.BAR_INDETERMINATE) {' 'if (updateProgressBar != null) updateProgressBar.setVisibility(View.GONE);' 'UpdateProgress.cancelOutcome(cancelRequested, ok, interrupted)' 'UpdateProgress.CANCEL_TOO_LATE' 'Lang.t("update_download_cancel_late")' 'if (!UPDATE_DOWNLOAD.isBusy() || UPDATE_DOWNLOAD.isDelivering()) {' 'if (isDestroyed() || isFinishing() || updateDownloadCanceling) return;' 'Lang.t("update_history_clear_btn"), this::confirmClearDownloadHistory)' 'downloadLines.add(DownloadHistory.line(dlRec, formatHistoryTime(dlRec.atMs)));'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.12 MainActivity has: $needle"; else fail "v1.3.12 MainActivity missing: $needle"; fi
done
for needle in 'static LinearLayout sectionAccordion(' 'final ImageButton helpBtn = new ImageButton(c);' 'helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);' 'helpToggleBackground(c, helpOpen)' 'header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));' 'header.setOnClickListener(' 'chevron.setClickable(false);' 'static final class ProgressBarTrack extends Drawable {' 'private static Drawable helpToggleBackground(Context c, boolean open) {'; do
  if grep -qF -- "$needle" "$VIEWS"; then ok "v1.3.12 Views has: $needle"; else fail "v1.3.12 Views missing: $needle"; fi
done
if [ -f res/drawable/op_ic_info.xml ] && [ -f res/drawable/op_ic_close.xml ] && grep -qF 'android:strokeWidth="2"' res/drawable/op_ic_info.xml && grep -qF 'android:strokeWidth="2"' res/drawable/op_ic_close.xml && grep -qF '@android:color/transparent' res/drawable/op_ic_info.xml; then ok "v1.3.12 drawables: op_ic_info / op_ic_close outline line icons"; else fail "v1.3.12 drawables missing"; fi
for needle in '"update_dl_history_title"' '"update_dl_history_clear_a11y"' '"update_dl_history_clear_title"' '"update_dl_history_clear_body"' '"update_dl_history_cleared_toast"' '"update_download_cancel_late"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.12 Lang has: $needle"; else fail "v1.3.12 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.12.md ] && grep -qF 'PadFont v1.3.12' docs/releases/v1.3.12.md && grep -qF 'PadFont-1.3.12.apk' docs/releases/v1.3.12.md && grep -qF 'versionCode 56' docs/releases/v1.3.12.md && grep -qF 'op_ic_info' docs/releases/v1.3.12.md && grep -qF 'barState' docs/releases/v1.3.12.md && grep -qF 'DownloadHistory' docs/releases/v1.3.12.md && grep -qF 'CANCEL_TOO_LATE' docs/releases/v1.3.12.md && grep -qF 'v1.3.13' docs/releases/v1.3.12.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.12.md; then ok "docs/releases/v1.3.12.md exists with the APK, versionCode 56, the new features, audit fixes and v1.3.13 candidates"; else fail "docs/releases/v1.3.12.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.12' GUIDE-v1.0.md && grep -qF '## v1.3.12' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.12"; else fail "README/GUIDE/CHANGELOG missing v1.3.12"; fi

echo "[26] v1.3.13: failed download detail dialog + [다시 다운로드] + elapsed ms + TalkBack live region + audit"
for needle in 'public static final long MAX_ELAPSED_MS = 600_000L;' 'public static boolean isFailure(Record rec) {' 'public static boolean retryable(Record rec) {' 'public static String detailTitle(Record rec) {' 'public static String detailMessage(Record rec, String timeText) {' 'public static String detailA11y(Record rec, String timeText) {' 'long atMs, long elapsedMs, String file, String detail) {' 'public static String elapsedText(long elapsedMs) {'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.13 DownloadHistory has: $needle"; else fail "v1.3.13 DownloadHistory missing: $needle"; fi
done
for needle in 'public static long elapsedMs(long startNanos, long endNanos)' 'public static int announceBucket(long done, long total)' 'return Math.min(10, p / 10);' 'long delta = endNanos - startNanos;'; do
  if grep -qF -- "$needle" "$PROG"; then ok "v1.3.13 UpdateProgress has: $needle"; else fail "v1.3.13 UpdateProgress missing: $needle"; fi
done
for needle in 'private int updateAnnounceBucket = -1;' 'static int downloadAnnounceBucket()' 'private void showDownloadHistoryDetail(' 'private void startRedownload()' 'Views.detailRow(' 'updateAnnounceBucket = -1;' 'stateView.setContentDescription(stateView.getText());' 'dlStartNanos = System.nanoTime();' 'elapsedMs = UpdateProgress.elapsedMs(dlStartNanos, System.nanoTime());' 'final long finishedAt = System.currentTimeMillis();' 'DownloadHistory.retryable(rec) && lastUpdateHadNewer && !lastUpdateTag.isEmpty();' 'boolean announce = updateAnnounceBucket < 0;' 'if (announce) updateStateView.setContentDescription(text);' 'startRedownload();' 'if (UPDATE_DOWNLOAD_THREAD == self) UPDATE_DOWNLOAD_THREAD = null;' 'synchronized (UPDATE_CANCEL_LOCK) {' 'synchronized (UPDATE_DOWNLOAD_HISTORY_LOCK) {'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.13 MainActivity has: $needle"; else fail "v1.3.13 MainActivity missing: $needle"; fi
done
for needle in 'static LinearLayout detailRow(' 'row.setContentDescription(contentDesc);' 'label.setMaxLines(4);' 'row.setFocusable(true);'; do
  if grep -qF -- "$needle" "$VIEWS"; then ok "v1.3.13 Views has: $needle"; else fail "v1.3.13 Views missing: $needle"; fi
done
for needle in '"update_detail_time"' '"update_detail_result"' '"update_detail_reason"' '"update_detail_no_reason"' '"update_detail_unknown_time"' '"update_detail_open_a11y"' '"update_detail_open_a11y_next"' '"update_detail_close"' '"update_dl_detail_title_plain"' '"update_dl_detail_title_fail"' '"update_dl_retry_btn"' '"update_dl_next_offline"' '"update_dl_next_timeout"' '"update_dl_next_http"' '"update_dl_next_space"' '"update_dl_next_verify"' '"update_dl_next_failed"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.13 Lang has: $needle"; else fail "v1.3.13 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.13.md ] && grep -qF 'PadFont v1.3.13' docs/releases/v1.3.13.md && grep -qF 'PadFont-1.3.13.apk' docs/releases/v1.3.13.md && grep -qF 'versionCode 57' docs/releases/v1.3.13.md && grep -qF 'elapsedMs' docs/releases/v1.3.13.md && grep -qF 'announceBucket' docs/releases/v1.3.13.md && grep -qF '다시 다운로드' docs/releases/v1.3.13.md && grep -qF 'v1.3.14' docs/releases/v1.3.13.md && grep -qF '302' docs/releases/v1.3.13.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.13.md; then ok "docs/releases/v1.3.13.md exists with the APK, versionCode 57, the new features, audit fixes and v1.3.14 candidates"; else fail "docs/releases/v1.3.13.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.13' GUIDE-v1.0.md && grep -qF 'releases/v1.3.13.md' GUIDE-v1.0.md && grep -qF '## v1.3.13' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.13"; else fail "README/GUIDE/CHANGELOG missing v1.3.13"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.13 and its release notes link"; else fail "$f missing v1.3.13"; fi
done

echo "[27] v1.3.14: download stats line + detail [복사] / long-press copy + ScrollView + SHA prefix summary + cancel/history locks"
for needle in 'public static String statsLine(List<Record> records) {' 'public static String detailRowA11y(Record rec, String timeText) {' 'public static String shaSummaryLine(String expected, String actual) {' 'public static String cleanSha(String raw) {' 'public static String shaPrefix(String raw) {' 'public static final int SHA_PREFIX_CHARS = 8;' 'public static final int MAX_SHA_STORE_CHARS = 16;' '"shaWant"' '"shaGot"'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.14 DownloadHistory has: $needle"; else fail "v1.3.14 DownloadHistory missing: $needle"; fi
done
for needle in 'private static final Object UPDATE_CANCEL_LOCK = new Object();' 'private static final Object UPDATE_DOWNLOAD_HISTORY_LOCK = new Object();' 'private void copyDownloadDetail(String text)' 'CappedScrollView sv = new CappedScrollView(this);' 'DownloadHistory.statsLine(shownDownloads)' 'DownloadHistory.rowA11y(dlRec, dlTime, dlHasPending)' 'shaWant = expected;' 'shaGot = AppUpdater.sha256Hex(apk);' 'if (UPDATE_DOWNLOAD_THREAD == self) UPDATE_DOWNLOAD_THREAD = null;' 'synchronized (UPDATE_DOWNLOAD_HISTORY_LOCK) {' 'update_dl_detail_copy_btn'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.14 MainActivity has: $needle"; else fail "v1.3.14 MainActivity missing: $needle"; fi
done
for needle in 'static ScrollView cappedScroll(Context c, View content, int maxPx)' 'Runnable longPressAction' 'row.setLongClickable(true);' 'View.MeasureSpec.AT_MOST' 'sv.setFillViewport(false);' 'row.setOnLongClickListener('; do
  if grep -qF -- "$needle" "$VIEWS"; then ok "v1.3.14 Views has: $needle"; else fail "v1.3.14 Views missing: $needle"; fi
done
for needle in '"update_dl_stats"' '"update_dl_stats_rate"' '"update_diag_dl_stats"' '"update_dl_detail_copy_btn"' '"update_dl_longpress_a11y"' '"update_dl_detail_copied_toast"' '"update_dl_copy_empty"' '"update_dl_reason_space"' '"update_dl_detail_sha"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.14 Lang has: $needle"; else fail "v1.3.14 Lang missing: $needle"; fi
done
for needle in 'String downloadStatsLine)' 'appendReportLine(sb, "update_diag_dl_stats", downloadStatsLine);'; do
  if grep -qF -- "$needle" "$HIST"; then ok "v1.3.14 UpdateHistory has: $needle"; else fail "v1.3.14 UpdateHistory missing: $needle"; fi
done
if [ -f docs/releases/v1.3.14.md ] && grep -qF 'PadFont v1.3.14' docs/releases/v1.3.14.md && grep -qF 'PadFont-1.3.14.apk' docs/releases/v1.3.14.md && grep -qF 'versionCode 58' docs/releases/v1.3.14.md && grep -qF 'statsLine' docs/releases/v1.3.14.md && grep -qF 'shaSummaryLine' docs/releases/v1.3.14.md && grep -qF 'UPDATE_CANCEL_LOCK' docs/releases/v1.3.14.md && grep -qF 'UPDATE_DOWNLOAD_HISTORY_LOCK' docs/releases/v1.3.14.md && grep -qF 'v1.3.15' docs/releases/v1.3.14.md && grep -qF '302' docs/releases/v1.3.14.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.14.md; then ok "docs/releases/v1.3.14.md exists with the APK, versionCode 58, the new features, audit fixes and v1.3.15 candidates"; else fail "docs/releases/v1.3.14.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.14' GUIDE-v1.0.md && grep -qF 'releases/v1.3.14.md' GUIDE-v1.0.md && grep -qF '## v1.3.14' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.14"; else fail "README/GUIDE/CHANGELOG missing v1.3.14"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.14 and its release notes link"; else fail "$f missing v1.3.14"; fi
done

echo "[28] v1.3.15: pending APK detail + [파일 지우기] + API digest / checksum labels + chunked decimal bytes + wholeElapsed audit"
for needle in 'public static String pendingSummary(String name, long sizeBytes, String sha256) {' 'public static String shaApiSummaryLine(String apiDigest, String checksumAsset) {' 'public static boolean detailOpenable(Record rec, boolean hasPendingApk) {' 'public static String rowA11y(Record rec, String timeText, boolean hasPendingApk) {' 'public static long wholeElapsed(Object v) {' 'if (time.trim().isEmpty()) return "";' 'pendingName, long pendingSizeBytes, String pendingSha256) {' '"digest-disagree"' 'update_dl_detail_sha_api' 'update_reason_digest_mismatch'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.15 DownloadHistory has: $needle"; else fail "v1.3.15 DownloadHistory missing: $needle"; fi
done
for needle in 'private void deletePendingApkNow()' 'private boolean deletePendingApk()' 'AppUpdater.deletePendingUpdateFile(dir, name)' 'throw new IOException("digest-disagree");' 'detail = "SHA-256 mismatch";' 'message = Lang.t("update_digest_failed");' 'UpdateProgress.progressBody(p.done, p.total, UPDATE_ETA_WINDOW, elapsedNow)' 'if (!AppUpdater.isSymlink(f) && AppUpdater.isRegularNoFollow(f)) pendingInstall = f;' 'DownloadHistory.detailOpenable(dlRec, dlHasPending)' 'update_dl_delete_btn' 'update_dl_delete_busy_toast' 'this::confirmDeletePendingApk'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.15 MainActivity has: $needle"; else fail "v1.3.15 MainActivity missing: $needle"; fi
done
for needle in 'public static boolean deletePendingUpdateFile(File dir, String name) {' 'public static boolean isSymlink(File f) {' 'static boolean isRegularNoFollow(File f) {' 'return Long.valueOf(Long.parseLong(token));' 'USER_AGENT = "PadFont/2.0.2";'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.15 AppUpdater has: $needle"; else fail "v1.3.15 AppUpdater missing: $needle"; fi
done
for needle in 'update_reason_checksum_mismatch' 'update_reason_digest_mismatch' 'asset and api digest disagree'; do
  if grep -qF -- "$needle" "$HIST"; then ok "v1.3.15 UpdateHistory has: $needle"; else fail "v1.3.15 UpdateHistory missing: $needle"; fi
done
for needle in '"update_dl_detail_title_ok"' '"update_dl_pending_file"' '"update_dl_detail_file_label"' '"update_dl_detail_ok_body"' '"update_dl_open_pending_a11y"' '"update_dl_delete_btn"' '"update_dl_delete_a11y"' '"update_dl_delete_busy_toast"' '"update_dl_deleted_toast"' '"update_dl_delete_failed_toast"' '"update_reason_checksum_mismatch"' '"update_reason_digest_mismatch"' '"update_digest_failed"' '"update_dl_detail_sha_api"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.15 Lang has: $needle"; else fail "v1.3.15 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.15.md ] && grep -qF 'PadFont v1.3.15' docs/releases/v1.3.15.md && grep -qF 'PadFont-1.3.15.apk' docs/releases/v1.3.15.md && grep -qF 'versionCode 59' docs/releases/v1.3.15.md && grep -qF '파일 지우기' docs/releases/v1.3.15.md && grep -qF 'pendingSummary' docs/releases/v1.3.15.md && grep -qF 'shaApiSummaryLine' docs/releases/v1.3.15.md && grep -qF 'wholeElapsed' docs/releases/v1.3.15.md && grep -qF 'v1.3.16' docs/releases/v1.3.15.md && grep -qF '302' docs/releases/v1.3.15.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.15.md; then ok "docs/releases/v1.3.15.md exists with the APK, versionCode 59, the new features, audit fixes and v1.3.16 candidates"; else fail "docs/releases/v1.3.15.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.15' GUIDE-v1.0.md && grep -qF 'releases/v1.3.15.md' GUIDE-v1.0.md && grep -qF '## v1.3.15' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.15"; else fail "README/GUIDE/CHANGELOG missing v1.3.15"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.15 and its release notes link"; else fail "$f missing v1.3.15"; fi
done

echo "[29] v1.3.16: ETA + damaged .sha256 asset causes + counts + record compression + delete confirm + download filter + summary dialog + NOFOLLOW/SHA cache audit"
for needle in 'public static String shaAssetCause(String detail) {' 'public static String shaAssetSummaryLine(String detail) {' 'public static String countsLine(List<Record> records) {' 'public static int validCount(List<Record> records) {' 'public static final String FILTER_OK = "ok";' 'public static String chipLabel(String filter, List<Record> records) {' 'public static String newestFailureLabel(List<Record> records) {' 'update_dl_next_sha_asset'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.16 DownloadHistory has: $needle"; else fail "v1.3.16 DownloadHistory missing: $needle"; fi
done
for needle in 'private static final String P_UPDATE_RECORDS_OPEN = "update_records_open";' 'private static final String P_UPDATE_DL_FILTER = "update_download_history_filter";' 'private static volatile long downloadStartedNanos = 0L;' 'private static final AppUpdater.DigestCache pendingDigestCache = new AppUpdater.DigestCache();' 'private void confirmDeletePendingApk()' 'this::confirmDeletePendingApk' 'UpdateHistory.recordsCompressible(checkHistory, downloadHistory);' 'UpdateHistory.summaryDialogBody(checks, downloads, checkFilter, dlFilter)' 'private void showUpdateSummaryDialog()' 'DownloadHistory.countsLine(shownDownloads)' 'DownloadHistory.filter(downloadHistory, currentDlFilter)' 'body.setTextIsSelectable(true);' 'synchronized (UPDATE_DOWNLOAD_LOCK) {' 'pendingDigestCache.digest(apk)' 'private static boolean isPendingRegularFile(File f)' 'UpdateProgress.progressBody(p.done, p.total, UPDATE_ETA_WINDOW, elapsedNow)'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.16 MainActivity has: $needle"; else fail "v1.3.16 MainActivity missing: $needle"; fi
done
for needle in 'public static final String SHA_ASSET = "sha-asset";' 'public static ShaAsset parseSha256Asset(String text) {' 'public static final class ShaAsset {' 'public static final class DigestCache {' 'private static boolean isHexDigit(char c) {' 'USER_AGENT = "PadFont/2.0.2";'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.16 AppUpdater has: $needle"; else fail "v1.3.16 AppUpdater missing: $needle"; fi
done
for needle in 'public static boolean recordsCompressible(' 'public static String recordsSummary(' 'public static String recordsToggleLabel(boolean expanded) {' 'public static String recordsToggleA11y(' 'public static String summaryDialogBody(' 'String downloadCountsLine) {' 'appendReportLine(sb, "update_diag_dl_counts", downloadCountsLine);' 'if (lower.contains("sha-asset:") || lower.contains("checksum file damaged")) {'; do
  if grep -qF -- "$needle" "$HIST"; then ok "v1.3.16 UpdateHistory has: $needle"; else fail "v1.3.16 UpdateHistory missing: $needle"; fi
done
for needle in 'public static final long ETA_MIN_ELAPSED_MS = 1_000L;' 'public static final long ETA_MAX_SECONDS = 3_600L;' 'public static long etaSeconds(long done, long total, long elapsedMs) {' 'public static String etaText(long done, long total, long elapsedMs) {' 'public static String progressBody(long done, long total, long elapsedMs) {'; do
  if grep -qF -- "$needle" "$PROG"; then ok "v1.3.16 UpdateProgress has: $needle"; else fail "v1.3.16 UpdateProgress missing: $needle"; fi
done
for needle in '"update_download_eta"' '"update_reason_sha_asset"' '"update_sha_asset_failed"' '"update_dl_detail_sha_asset"' '"update_dl_sha_asset_len65"' '"update_dl_sha_asset_two"' '"update_dl_sha_asset_name"' '"update_dl_sha_asset_format"' '"update_dl_sha_asset_empty"' '"update_dl_next_sha_asset"' '"update_dl_counts"' '"update_diag_dl_counts"' '"update_records_summary"' '"update_records_more"' '"update_records_less"' '"update_records_toggle_a11y"' '"update_dl_delete_title"' '"update_dl_delete_body"' '"update_dl_delete_confirm"' '"update_dl_filter_title"' '"update_dl_filter_empty"' '"update_summary_title"' '"update_summary_share_subject"' '"update_summary_btn"' '"update_summary_btn_a11y"' '"update_summary_copied_toast"' '"update_summary_share_chooser"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.16 Lang has: $needle"; else fail "v1.3.16 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.16.md ] && grep -qF 'PadFont v1.3.16' docs/releases/v1.3.16.md && grep -qF 'PadFont-1.3.16.apk' docs/releases/v1.3.16.md && grep -qF 'versionCode 60' docs/releases/v1.3.16.md && grep -qF '남은 시간' docs/releases/v1.3.16.md && grep -qF '체크섬 파일 손상' docs/releases/v1.3.16.md && grep -qF 'recordsSummary' docs/releases/v1.3.16.md && grep -qF '기록 요약' docs/releases/v1.3.16.md && grep -qF 'v1.3.17' docs/releases/v1.3.16.md && grep -qF '302' docs/releases/v1.3.16.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.16.md; then ok "docs/releases/v1.3.16.md exists with the APK, versionCode 60, the new features, audit fixes and v1.3.17 candidates"; else fail "docs/releases/v1.3.16.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.16' GUIDE-v1.0.md && grep -qF 'releases/v1.3.16.md' GUIDE-v1.0.md && grep -qF '## v1.3.16' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.16"; else fail "README/GUIDE/CHANGELOG missing v1.3.16"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.16 and its release notes link"; else fail "$f missing v1.3.16"; fi
done

echo "[30] v1.3.17: failure-class download filters + records-state backup + success-detail signer line + signer cache + audit"
for needle in 'public static String failureClassOf(Record rec) {' 'public static List<String> visibleFilters(List<Record> records, String selected) {' 'public static String effectiveFilter(String saved, List<Record> records) {' 'public static Record newestFailure(List<Record> records) {' 'public static boolean isNewestFailure(Record rec, List<Record> records) {' 'public static String filteredTitle(String filter, List<Record> records) {' 'public static String emptyFilterText(String filter) {' 'public static String signerLine(String fingerprint, int signerState) {' 'public static final String FILTER_HTTP_403 = "http403";' 'public static final String FILTER_TIMEOUT = "timeout";' 'public static final String FILTER_CHECKSUM = "checksum";' 'public static final String FILTER_SHA_ASSET = "shaasset";' 'public static final String FILTER_SPACE = "space";' 'public static boolean isFilterKey(String key) {' 'String pendingFingerprint,'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.17 DownloadHistory has: $needle"; else fail "v1.3.17 DownloadHistory missing: $needle"; fi
done
for needle in 'private static final AppUpdater.SignerCache pendingSignerCache = new AppUpdater.SignerCache();' 'final boolean signerHit = pendingSignerCache.matches(apk);' 'pendingSignerCache.store(apk, signerFp, signer);' 'pendingSignerCache.clear();' 'private String installedSignerFingerprints() {' 'private static volatile String installedSignerFingerprintsCache = "";' 'DownloadHistory.sanitizeStoredFilter(savedDlFilter), downloadHistory)' 'DownloadHistory.visibleFilters(downloadHistory, currentDlFilter)' 'DownloadHistory.filteredTitle(currentDlFilter, downloadHistory)' 'DownloadHistory.emptyFilterText(currentDlFilter)' 'DownloadHistory.isNewestFailure(rec, downloadHistory())' 'final String dlPendingFp = dlPending.isEmpty() ? "" : pendingApkSignerFp;' 'final boolean samePending = pendingInstall != null && pending.equals(pendingInstall.getName());'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.17 MainActivity has: $needle"; else fail "v1.3.17 MainActivity missing: $needle"; fi
done
for needle in 'public static final class SignerCache {' 'public static boolean isShortFingerprint(String s) {' 'USER_AGENT = "PadFont/2.0.2";'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.17 AppUpdater has: $needle"; else fail "v1.3.17 AppUpdater missing: $needle"; fi
done
PB=src/dev/warage/padfont/PrefsBackup.java
for needle in 'public static final String RECORDS_OPEN_KEY = "update_records_open";' 'public static final String DL_FILTER_KEY = "update_download_history_filter";' 'public static boolean isValidDownloadFilter(String filter) {' 'return DownloadHistory.isFilterKey(filter);'; do
  if grep -qF -- "$needle" "$PB"; then ok "v1.3.17 PrefsBackup has: $needle"; else fail "v1.3.17 PrefsBackup missing: $needle"; fi
done
for needle in '"update_dl_class_http_403"' '"update_dl_class_timeout"' '"update_dl_class_checksum"' '"update_dl_class_sha_asset"' '"update_dl_class_space"' '"update_dl_signer_line"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.17 Lang has: $needle"; else fail "v1.3.17 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.17.md ] && grep -qF 'PadFont v1.3.17' docs/releases/v1.3.17.md && grep -qF 'PadFont-1.3.17.apk' docs/releases/v1.3.17.md && grep -qF 'versionCode 61' docs/releases/v1.3.17.md && grep -qF 'failureClassOf' docs/releases/v1.3.17.md && grep -qF 'visibleFilters' docs/releases/v1.3.17.md && grep -qF 'effectiveFilter' docs/releases/v1.3.17.md && grep -qF 'signerLine' docs/releases/v1.3.17.md && grep -qF 'SignerCache' docs/releases/v1.3.17.md && grep -qF 'update_records_open' docs/releases/v1.3.17.md && grep -qF 'v1.3.18' docs/releases/v1.3.17.md && grep -qF '302' docs/releases/v1.3.17.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.17.md; then ok "docs/releases/v1.3.17.md exists with the APK, versionCode 61, the new features, audit fixes and v1.3.18 candidates"; else fail "docs/releases/v1.3.17.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.17' GUIDE-v1.0.md && grep -qF 'releases/v1.3.17.md' GUIDE-v1.0.md && grep -qF '## v1.3.17' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.17"; else fail "README/GUIDE/CHANGELOG missing v1.3.17"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.17 and its release notes link"; else fail "$f missing v1.3.17"; fi
done

echo "[31] v1.3.18: HTTP 5xx/other filters + trend line + summary clear shortcuts + EtaWindow + single archive read + PendingMetaCache + audit"
for needle in 'public static final String FILTER_HTTP_5XX = "http5xx";' 'public static final String FILTER_OTHER = "other";' 'return FILTER_OTHER;' 'public static String trendLine(List<Record> records) {' 'public static final String FILTER_ALL = "all";' 'public static String failureClassOf(Record rec) {'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.18 DownloadHistory has: $needle"; else fail "v1.3.18 DownloadHistory missing: $needle"; fi
done
for needle in 'public static String checkTrendLine(List<Record> records) {' 'String checkTrend = cleanLine(checkTrendLine(checks));' 'String dlTrend = cleanLine(DownloadHistory.trendLine(downloads));' 'update_check_trend'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/UpdateHistory.java; then ok "v1.3.18 UpdateHistory has: $needle"; else fail "v1.3.18 UpdateHistory missing: $needle"; fi
done
for needle in 'public static final long ETA_WINDOW_MS = 4_000L;' 'public static final int ETA_WINDOW_MAX_SAMPLES = 32;' 'public static final class EtaWindow {' 'public static String progressBody(long done, long total, EtaWindow window) {' 'long done, long total, EtaWindow window, long nowElapsedMs) {'; do
  if grep -qF -- "$needle" "$PROG"; then ok "v1.3.18 UpdateProgress has: $needle"; else fail "v1.3.18 UpdateProgress missing: $needle"; fi
done
for needle in 'private static final AppUpdater.PendingMetaCache pendingMetaCache =' 'private PendingArchive readPendingArchive(File apk)' 'private static final class PendingArchive {' 'final boolean signerHit = pendingSignerCache.matches(apk);' 'final boolean metaHit = pendingMetaCache.matches(apk);' 'final PendingArchive archive = readPendingArchive(apk);' 'pendingMetaCache.store(apk, meta);' 'pendingMetaCache.clear();' 'private AppUpdater.PendingMeta pendingMeta(' 'private String pendingMetaCaption(AppUpdater.PendingMeta meta)' 'private static final UpdateProgress.EtaWindow UPDATE_ETA_WINDOW = new UpdateProgress.EtaWindow();' 'UPDATE_ETA_WINDOW.add(d, elapsed);' 'UPDATE_ETA_WINDOW.reset();' 'UpdateProgress.progressBody(p.done, p.total, UPDATE_ETA_WINDOW, elapsedNow)' 'Lang.t("update_summary_clear_checks")' 'Lang.t("update_summary_clear_downloads")' 'confirmClearCheckHistory();' 'confirmClearDownloadHistory();'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.18 MainActivity has: $needle"; else fail "v1.3.18 MainActivity missing: $needle"; fi
done
for needle in 'public static final class PendingMeta {' 'public static final class PendingMetaCache {' 'String k = SignerCache.cacheKey(file);' 'USER_AGENT = "PadFont/2.0.2";'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.18 AppUpdater has: $needle"; else fail "v1.3.18 AppUpdater missing: $needle"; fi
done
for needle in '"update_dl_class_http_5xx"' '"update_dl_class_other"' '"update_trend_up"' '"update_trend_down"' '"update_trend_same"' '"update_dl_trend"' '"update_check_trend"' '"update_summary_clear_checks"' '"update_summary_clear_downloads"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.18 Lang has: $needle"; else fail "v1.3.18 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.18.md ] && grep -qF 'PadFont v1.3.18' docs/releases/v1.3.18.md && grep -qF 'PadFont-1.3.18.apk' docs/releases/v1.3.18.md && grep -qF 'versionCode 62' docs/releases/v1.3.18.md && grep -qF 'FILTER_HTTP_5XX' docs/releases/v1.3.18.md && grep -qF 'FILTER_OTHER' docs/releases/v1.3.18.md && grep -qF 'trendLine' docs/releases/v1.3.18.md && grep -qF 'checkTrendLine' docs/releases/v1.3.18.md && grep -qF 'EtaWindow' docs/releases/v1.3.18.md && grep -qF 'PendingMetaCache' docs/releases/v1.3.18.md && grep -qF 'readPendingArchive' docs/releases/v1.3.18.md && grep -qF 'update_summary_clear_checks' docs/releases/v1.3.18.md && grep -qF 'v1.3.19' docs/releases/v1.3.18.md && grep -qF '302' docs/releases/v1.3.18.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.18.md; then ok "docs/releases/v1.3.18.md exists with the APK, versionCode 62, the new features, audit fixes and v1.3.19 candidates"; else fail "docs/releases/v1.3.18.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.18' GUIDE-v1.0.md && grep -qF 'releases/v1.3.18.md' GUIDE-v1.0.md && grep -qF '## v1.3.18' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.18"; else fail "README/GUIDE/CHANGELOG missing v1.3.18"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.18 and its release notes link"; else fail "$f missing v1.3.18"; fi
done

echo "[32] v1.3.19: install archive sharing + 10-record window + check filter persistence + diag share classes/trend + orphan chip guard + summary dialog scroll cap + audit"
for needle in 'public static final int MAX_RECORDS = 10;' 'public static final int MAX_RAW_CHARS = 16384;' 'while (json.length() > MAX_RAW_CHARS && all.size() > 1) {' 'private static String serialize(List<Record> all) {' 'public static final String PREF_FILTER = "update_history_filter";' 'public static final int MAX_FILTER_CHARS = 16;' 'public static boolean isValidFilter(String raw) {' 'public static String sanitizeStoredFilter(String raw) {' 'public static String effectiveFilter(String saved, List<Record> records) {' 'public static String checkTrendLine(List<Record> records) {' 'public static String diagShareDownloadLine(List<DownloadHistory.Record> downloads) {' 'List<DownloadHistory.Record> downloads) {' 'Lang.f("update_diag_dl_classes", counts)'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/UpdateHistory.java; then ok "v1.3.19 UpdateHistory has: $needle"; else fail "v1.3.19 UpdateHistory missing: $needle"; fi
done
for needle in 'public static final int MAX_RECORDS = 10;' 'public static final int MAX_RAW_CHARS = 16384;' 'while (json.length() > MAX_RAW_CHARS && all.size() > 1) {' 'private static String serialize(List<Record> all) {' 'public static String categoryCountsLine(List<Record> records) {' 'Lang.t("update_dl_no_failures")' 'if (countFilter(records, k) > 0) out.add(k);'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.19 DownloadHistory has: $needle"; else fail "v1.3.19 DownloadHistory missing: $needle"; fi
done
for needle in 'public static final class InstallArchive {' 'public static final class InstallArchiveCache {' 'public final String packageName;' 'public final String signers;' 'public final long versionCode;' 'USER_AGENT = "PadFont/2.0.2";'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.19 AppUpdater has: $needle"; else fail "v1.3.19 AppUpdater missing: $needle"; fi
done
for needle in 'private static final String P_UPDATE_HISTORY_FILTER = "update_history_filter";' 'private static final String P_UPDATE_HISTORY_FILTER_LEGACY = "update_check_history_filter";' 'private void cleanUpdateFilterPrefs(SharedPreferences prefs)' 'cleanUpdateFilterPrefs(getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE));' 'private static final Object CHECK_HISTORY_LOCK = new Object();' 'synchronized (CHECK_HISTORY_LOCK) {' '.putString(P_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL)' 'private static final AppUpdater.InstallArchiveCache pendingInstallCache =' 'new AppUpdater.InstallArchiveCache();' 'final boolean installHit = pendingInstallCache.matches(apk);' 'pendingInstallCache.store(apk, archive.install);' 'pendingInstallCache.clear();' 'new AppUpdater.InstallArchive(archivePkg, archiveSigners, archiveCode)' 'UpdateHistory.diagShareBody(version, report, currentFilter, checkHist, dlHist)' 'java.util.List<DownloadHistory.Record> dlHist = downloadHistory();' 'int maxHeightPx =' 'GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);' 'CappedScrollView sv = new CappedScrollView(this);' 'static final class CappedScrollView extends ScrollView {' 'static final class GlassDialogBox extends LinearLayout {' 'NarrowLayout.dialogScrollMaxPx(cap, chrome, minScrollPx)' '.putString(P_UPDATE_DL_FILTER, DownloadHistory.FILTER_ALL)'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.19 MainActivity has: $needle"; else fail "v1.3.19 MainActivity missing: $needle"; fi
done
if [ "$(grep -c -F 'getPackageArchiveInfo(' "$MAIN")" = "2" ]; then ok "v1.3.19 MainActivity: exactly two getPackageArchiveInfo calls (both readPendingArchive API branches)"; else fail "v1.3.19 MainActivity getPackageArchiveInfo count is not 2"; fi
for needle in 'public static final int DIALOG_MAX_HEIGHT_PERCENT = 85;' 'public static final float DIALOG_MIN_SCROLL_DP = 72f;' 'public static int dialogMaxHeightPx(int screenHeightPx) {' 'public static int dialogScrollMaxPx(int budgetPx, int chromePx, int minScrollPx) {' 'public static int dialogVisibleScrollPx(int contentPx, int maxHeightPx) {'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/NarrowLayout.java; then ok "v1.3.19 NarrowLayout has: $needle"; else fail "v1.3.19 NarrowLayout missing: $needle"; fi
done
for needle in 'public static final String FILTER_KEY = "update_history_filter";' 'public static final String LEGACY_FILTER_KEY = "update_check_history_filter";' 'if (legacyFilter != null && !out.containsKey(FILTER_KEY)) {'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/PrefsBackup.java; then ok "v1.3.19 PrefsBackup has: $needle"; else fail "v1.3.19 PrefsBackup missing: $needle"; fi
done
for needle in '"update_dl_no_failures"' '"update_diag_dl_classes"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.19 Lang has: $needle"; else fail "v1.3.19 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.19.md ] && grep -qF 'PadFont v1.3.19' docs/releases/v1.3.19.md && grep -qF 'PadFont-1.3.19.apk' docs/releases/v1.3.19.md && grep -qF 'versionCode 63' docs/releases/v1.3.19.md && grep -qF 'installCompatibility' docs/releases/v1.3.19.md && grep -qF 'InstallArchiveCache' docs/releases/v1.3.19.md && grep -qF 'update_history_filter' docs/releases/v1.3.19.md && grep -qF 'categoryCountsLine' docs/releases/v1.3.19.md && grep -qF 'diagShareDownloadLine' docs/releases/v1.3.19.md && grep -qF 'visibleFilters' docs/releases/v1.3.19.md && grep -qF 'GlassDialogBox' docs/releases/v1.3.19.md && grep -qF 'CappedScrollView' docs/releases/v1.3.19.md && grep -qF 'MAX_RECORDS' docs/releases/v1.3.19.md && grep -qF 'v1.3.20' docs/releases/v1.3.19.md && grep -qF '302' docs/releases/v1.3.19.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.19.md; then ok "docs/releases/v1.3.19.md exists with the APK, versionCode 63, the new features, audit fixes and v1.3.20 candidates"; else fail "docs/releases/v1.3.19.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.19' GUIDE-v1.0.md && grep -qF 'releases/v1.3.19.md' GUIDE-v1.0.md && grep -qF '## v1.3.19' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.19"; else fail "README/GUIDE/CHANGELOG missing v1.3.19"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.19 and its release notes link"; else fail "$f missing v1.3.19"; fi
done
for link in 'docs/README.en.md' 'docs/README.zh-CN.md' 'docs/README.zh-TW.md' 'docs/README.ja.md' 'docs/README.ru.md' 'docs/README.th.md'; do
  if head -8 README.md | grep -qF "$link"; then ok "v1.3.19 README.md switch links include: $link"; else fail "v1.3.19 README.md switch link missing: $link"; fi
done
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if head -8 "$f" | grep -qF '한국어' && head -8 "$f" | grep -qF '日本語' && head -8 "$f" | grep -qF 'ไทย' && head -8 "$f" | grep -qF 'README.md'; then ok "v1.3.19 $f keeps the six-language switch links"; else fail "v1.3.19 $f switch links incomplete"; fi
done

echo "[33] v1.3.20: check failure-class chips + undo-once + 5xx/TLS next actions + download fold + dialog boxCap + 400-char classification audit"
for needle in 'public static final String FILTER_HTTP_403 = "403";' 'public static final String FILTER_HTTP_5XX = "5xx";' 'public static final String FILTER_TIMEOUT = "timeout";' 'public static final String FILTER_OFFLINE = "offline";' 'public static final String FILTER_OTHER = "other";' 'public static boolean isHttp5xx(String rawError) {' 'public static String failureCategory(String rawError) {' 'public static List<String> visibleCategoryFilters(List<Record> records, String selected) {' 'public static String categoryCountsLine(List<Record> records) {' 'public static String summaryCategoryLine(List<Record> records) {' 'public static String diagShareCheckLine(List<Record> records) {' 'public static String clearUndoTitle() {' 'public static String clearUndoBody(int count) {' 'public static String undoDoneToast(int count) {' 'static final int MAX_CLASSIFY_CHARS = 400;' 'String checkFilter,' 'if (category && !f.equals(failureCategory(r))) continue;' 'if (isHttp5xx(rawError)) return "update_next_5xx";' 'if ("update_reason_tls".equals(key)) return "update_next_tls";'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/UpdateHistory.java; then ok "v1.3.20 UpdateHistory has: $needle"; else fail "v1.3.20 UpdateHistory missing: $needle"; fi
done
for needle in 'public static final int COLLAPSED_VISIBLE_RECORDS = 5;' 'public static final int MIN_COLLAPSE_RECORDS = COLLAPSED_VISIBLE_RECORDS + 1;' 'public static boolean collapsible(List<Record> shown) {' 'public static List<Record> visibleRecords(List<Record> shown, boolean expanded) {' 'public static String toggleLabel(boolean expanded) {' 'public static String toggleA11y(List<Record> shown, boolean expanded) {' 'public static String clearUndoTitle() {' 'public static String filterStateLine(String filter, List<Record> records) {' 'public static int failureCount(List<Record> records) {' 'if (UpdateHistory.isHttp5xx(rec.detail)) return Lang.t("update_dl_next_5xx");' 'if ("update_reason_tls".equals(key)) return Lang.t("update_dl_next_tls");'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.20 DownloadHistory has: $needle"; else fail "v1.3.20 DownloadHistory missing: $needle"; fi
done
for needle in 'for (String f : UpdateHistory.visibleCategoryFilters(checkHistory, currentFilter)) {' 'private static final String P_UPDATE_DL_HISTORY_OPEN = "update_dl_history_open";' 'DownloadHistory.collapsible(shownDownloads)' 'DownloadHistory.visibleRecords(shownDownloads, !dlCollapsible || dlExpanded)' 'DownloadHistory.toggleA11y(shownDownloads, dlExpanded)' 'private static String clearedCheckSnapshot = "";' 'private static String clearedDownloadSnapshot = "";' 'private int undoClearCheckHistory() {' 'private int undoClearDownloadHistory() {' 'private void showCheckHistoryUndoDialog(final int cleared) {' 'private void showDownloadHistoryUndoDialog(final int cleared) {' 'showCheckHistoryUndoDialog(cleared);' 'showDownloadHistoryUndoDialog(cleared);' 'Lang.t("update_undo_btn")' 'cap = NarrowLayout.dialogBoxCapPx(cap, chrome, scrollMax);' 'UpdateHistory.summaryDialogBody(checks, downloads, checkFilter, dlFilter)'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.20 MainActivity has: $needle"; else fail "v1.3.20 MainActivity missing: $needle"; fi
done
if [ "$(grep -c -F 'CappedScrollView sv = new CappedScrollView(this);' "$MAIN")" = "4" ]; then ok "v1.3.20 MainActivity: four GlassDialogBox + CappedScrollView dialogs (summary · download detail · install blocked · update popup)"; else fail "v1.3.20 MainActivity CappedScrollView dialog count is not 4"; fi
for needle in 'public static int dialogBoxCapPx(int measureCapPx, int chromePx, int scrollMaxPx) {'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/NarrowLayout.java; then ok "v1.3.20 NarrowLayout has: $needle"; else fail "v1.3.20 NarrowLayout missing: $needle"; fi
done
for needle in 'return UpdateHistory.isValidFilter(filter);'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/PrefsBackup.java; then ok "v1.3.20 PrefsBackup has: $needle"; else fail "v1.3.20 PrefsBackup missing: $needle"; fi
done
for needle in '"update_diag_check_classes"' '"update_summary_check_classes"' '"update_summary_dl_classes"' '"update_hist_filter_empty_cat"' '"update_undo_btn"' '"update_check_undo_title"' '"update_check_undo_body"' '"update_dl_undo_title"' '"update_dl_undo_body"' '"update_undo_done"' '"update_undo_none"' '"update_dl_history_toggle_a11y"' '"update_dl_history_more"' '"update_dl_history_less"' '"update_next_5xx"' '"update_next_tls"' '"update_dl_next_5xx"' '"update_dl_next_tls"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.20 Lang has: $needle"; else fail "v1.3.20 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.20.md ] && grep -qF 'PadFont v1.3.20' docs/releases/v1.3.20.md && grep -qF 'PadFont-1.3.20.apk' docs/releases/v1.3.20.md && grep -qF 'versionCode 64' docs/releases/v1.3.20.md && grep -qF 'visibleCategoryFilters' docs/releases/v1.3.20.md && grep -qF 'failureCategory' docs/releases/v1.3.20.md && grep -qF 'diagShareCheckLine' docs/releases/v1.3.20.md && grep -qF 'clearUndo' docs/releases/v1.3.20.md && grep -qF 'update_dl_history_open' docs/releases/v1.3.20.md && grep -qF 'COLLAPSED_VISIBLE_RECORDS' docs/releases/v1.3.20.md && grep -qF 'dialogBoxCapPx' docs/releases/v1.3.20.md && grep -qF 'update_next_5xx' docs/releases/v1.3.20.md && grep -qF 'v1.3.21' docs/releases/v1.3.20.md && grep -qF '302' docs/releases/v1.3.20.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.20.md; then ok "docs/releases/v1.3.20.md exists with the APK, versionCode 64, the new features, audit fixes and v1.3.21 candidates"; else fail "docs/releases/v1.3.20.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.20' GUIDE-v1.0.md && grep -qF 'releases/v1.3.20.md' GUIDE-v1.0.md && grep -qF '## v1.3.20' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.20"; else fail "README/GUIDE/CHANGELOG missing v1.3.20"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.20 and its release notes link"; else fail "$f missing v1.3.20"; fi
done
for link in 'docs/README.en.md' 'docs/README.zh-CN.md' 'docs/README.zh-TW.md' 'docs/README.ja.md' 'docs/README.ru.md' 'docs/README.th.md'; do
  if head -8 README.md | grep -qF "$link"; then ok "v1.3.20 README.md switch links include: $link"; else fail "v1.3.20 README.md switch link missing: $link"; fi
done
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if head -8 "$f" | grep -qF '한국어' && head -8 "$f" | grep -qF '日本語' && head -8 "$f" | grep -qF 'ไทย' && head -8 "$f" | grep -qF 'README.md'; then ok "v1.3.20 $f keeps the six-language switch links"; else fail "v1.3.20 $f switch links incomplete"; fi
done
echo "[34] v1.3.21: filter pref hygiene (migrateStoredFilter · cleanUpdateFilterPrefs) + check-history 5-of-10 fold + HTTP 5xx pairing/TLS + [기록 요약] filter shortcuts + audit"
for needle in 'public static final int COLLAPSED_VISIBLE_RECORDS = 5;' 'public static final int MIN_COLLAPSE_RECORDS = COLLAPSED_VISIBLE_RECORDS + 1;' 'public static String migrateStoredFilter(Object raw) {' 'public static List<String> visibleFailureClasses(List<Record> records) {' 'public static String filterShortcutLabel(String filter, List<Record> records) {' 'code + " (" + Lang.t("update_dl_class_http_5xx") + ")"' 'String why = reasonLabel(detail);' 'int limit = expanded ? MAX_RECORDS : COLLAPSED_VISIBLE_RECORDS;'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/UpdateHistory.java; then ok "v1.3.21 UpdateHistory has: $needle"; else fail "v1.3.21 UpdateHistory missing: $needle"; fi
done
for needle in 'public static final String PREF_FILTER = "update_download_history_filter";' 'public static final int MAX_FILTER_CHARS = 16;' 'public static boolean isValidFilter(String raw) {' 'public static String sanitizeStoredFilter(String raw) {' 'public static String migrateStoredFilter(Object raw) {' 'public static List<String> visibleFailureClasses(List<Record> records) {' 'public static String filterShortcutLabel(String filter, List<Record> records) {' '&& newest.shaExpected.equals(rec.shaExpected)' '&& newest.shaActual.equals(rec.shaActual)'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.21 DownloadHistory has: $needle"; else fail "v1.3.21 DownloadHistory missing: $needle"; fi
done
for needle in 'private static final int SUMMARY_MAX_FILTER_SHORTCUTS = 2;' 'private static final int SUMMARY_MAX_BUTTONS = 6;' 'private void cleanUpdateFilterPrefs(SharedPreferences prefs)' 'cleanUpdateFilterPrefs(getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE));' 'UpdateHistory.collapsible(shownHistory)' 'UpdateHistory.visibleRecords(shownHistory, !histCollapsible || histExpanded)' 'UpdateHistory.toggleA11y(shownHistory, histExpanded)' 'UpdateHistory.summaryFilterShortcuts(checks, downloads, checkFilter, dlFilter, maxShortcuts)' 'if (sc.downloads) {' 'UpdateHistory.filterShortcutLabel(key, checks)' 'DownloadHistory.filterShortcutLabel(key, downloads)' 'Math.min(SUMMARY_MAX_FILTER_SHORTCUTS, Math.max(0, SUMMARY_MAX_BUTTONS - baseButtons))'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.21 MainActivity has: $needle"; else fail "v1.3.21 MainActivity missing: $needle"; fi
done
for needle in '"update_filter_shortcut_check"' '"update_filter_shortcut_dl"' '"update_history_more", "자세히 보기"' '"update_history_less", "접기"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.21 Lang has: $needle"; else fail "v1.3.21 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.21.md ] && grep -qF 'PadFont v1.3.21' docs/releases/v1.3.21.md && grep -qF 'PadFont-1.3.21.apk' docs/releases/v1.3.21.md && grep -qF 'versionCode 65' docs/releases/v1.3.21.md && grep -qF 'migrateStoredFilter' docs/releases/v1.3.21.md && grep -qF 'cleanUpdateFilterPrefs' docs/releases/v1.3.21.md && grep -qF 'COLLAPSED_VISIBLE_RECORDS' docs/releases/v1.3.21.md && grep -qF 'visibleFailureClasses' docs/releases/v1.3.21.md && grep -qF 'filterShortcutLabel' docs/releases/v1.3.21.md && grep -qF 'HTTP 503 (HTTP 5xx)' docs/releases/v1.3.21.md && grep -qF '보안 연결 실패' docs/releases/v1.3.21.md && grep -qF 'isNewestFailure' docs/releases/v1.3.21.md && grep -qF 'v1.3.22' docs/releases/v1.3.21.md && grep -qF '302' docs/releases/v1.3.21.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.21.md; then ok "docs/releases/v1.3.21.md exists with the APK, versionCode 65, the new features, audit fixes and v1.3.22 candidates"; else fail "docs/releases/v1.3.21.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.21' GUIDE-v1.0.md && grep -qF 'releases/v1.3.21.md' GUIDE-v1.0.md && grep -qF '## v1.3.21' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.21"; else fail "README/GUIDE/CHANGELOG missing v1.3.21"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.21 and its release notes link"; else fail "$f missing v1.3.21"; fi
done
for link in 'docs/README.en.md' 'docs/README.zh-CN.md' 'docs/README.zh-TW.md' 'docs/README.ja.md' 'docs/README.ru.md' 'docs/README.th.md'; do
  if head -8 README.md | grep -qF "$link"; then ok "v1.3.21 README.md switch links include: $link"; else fail "v1.3.21 README.md switch link missing: $link"; fi
done
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if head -8 "$f" | grep -qF '한국어' && head -8 "$f" | grep -qF '日本語' && head -8 "$f" | grep -qF 'ไทย' && head -8 "$f" | grep -qF 'README.md'; then ok "v1.3.21 $f keeps the six-language switch links"; else fail "v1.3.21 $f switch links incomplete"; fi
done
echo "[35] v1.3.22: TLS failure-class chip (FILTER_TLS · update_dl_class_tls) + category-next-action / update_next_other + tap-to-clear class chips (toggleSelection) + [되돌리기] dialog recreation (undoDialogKind · canUndo · dialogDismissHook) + audit"
for needle in 'public static final String FILTER_TLS = "tls";' 'FILTER_HTTP_403, FILTER_HTTP_5XX, FILTER_TIMEOUT, FILTER_OFFLINE, FILTER_TLS, FILTER_OTHER' 'if (FILTER_TLS.equals(v)) return Lang.t("update_dl_class_tls");' 'if ("update_reason_tls".equals(key)) return FILTER_TLS;' 'public static String toggleSelection(String current, String tapped) {' 'public static String categoryNextActionKey(String category) {' 'public static String categoryNextAction(String category) {' 'public static boolean canUndo(String stashRaw, int count, String storedRaw) {' 'if (!isCategoryFilter(filter)) return "";' 'return "update_next_other";' 'return action.isEmpty() ? Lang.t("update_next_other") : action;'; do
  if grep -qF -- "$needle" src/dev/warage/padfont/UpdateHistory.java; then ok "v1.3.22 UpdateHistory has: $needle"; else fail "v1.3.22 UpdateHistory missing: $needle"; fi
done
for needle in 'public static final String FILTER_TLS = "tls";' 'FILTER_SHA_ASSET, FILTER_SPACE, FILTER_TLS, FILTER_OTHER' 'if ("update_reason_tls".equals(key)) return FILTER_TLS;' 'if (FILTER_TLS.equals(f)) return Lang.t("update_dl_class_tls");' 'public static String toggleSelection(String current, String tapped) {' 'public static boolean canUndo(String stashRaw, int count, String storedRaw) {' 'if (FILTER_ALL.equals(f) || FILTER_OK.equals(f)) return "";'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.22 DownloadHistory has: $needle"; else fail "v1.3.22 DownloadHistory missing: $needle"; fi
done
for needle in 'private String undoDialogKind = "";' 'private Runnable dialogDismissHook;' 'out.putString("undoDialog", undoDialogKind);' 'undoDialogKind = "check".equals(undoKind) || "download".equals(undoKind) ? undoKind : "";' 'restoreUndoDialogAfterRecreate();' 'private void attachDialogDismissHook(AlertDialog dialog) {' 'private void restoreUndoDialogAfterRecreate() {' 'private int undoableCheckHistoryCount() {' 'private int undoableDownloadHistoryCount() {' 'dialogDismissHook = () -> undoDialogKind = "";' 'attachDialogDismissHook(dialog);' 'undoDialogKind = "check";' 'undoDialogKind = "download";' 'UpdateHistory.toggleSelection(currentFilter, f)' 'DownloadHistory.toggleSelection(currentDlFilter, f)' 'String categoryNext = UpdateHistory.categoryNextAction(currentFilter);' 'String dialogCategoryNext = UpdateHistory.categoryNextAction(dialogFilter);' '.putBoolean(P_UPDATE_HISTORY_OPEN, true)' '.putBoolean(P_UPDATE_DL_HISTORY_OPEN, true)' 'if (!DownloadHistory.parse(safeStringPref(p, P_UPDATE_DOWNLOAD_HISTORY, "")).isEmpty()) {'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.22 MainActivity has: $needle"; else fail "v1.3.22 MainActivity missing: $needle"; fi
done
for needle in '"update_next_other"' '"update_dl_class_tls", "TLS", "TLS", "TLS", "TLS", "TLS", "TLS"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.22 Lang has: $needle"; else fail "v1.3.22 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.22.md ] && grep -qF 'PadFont v1.3.22' docs/releases/v1.3.22.md && grep -qF 'PadFont-1.3.22.apk' docs/releases/v1.3.22.md && grep -qF 'versionCode 66' docs/releases/v1.3.22.md && grep -qF 'FILTER_TLS' docs/releases/v1.3.22.md && grep -qF 'update_next_other' docs/releases/v1.3.22.md && grep -qF 'categoryNextAction' docs/releases/v1.3.22.md && grep -qF 'toggleSelection' docs/releases/v1.3.22.md && grep -qF 'undoDialogKind' docs/releases/v1.3.22.md && grep -qF 'dialogDismissHook' docs/releases/v1.3.22.md && grep -qF 'canUndo' docs/releases/v1.3.22.md && grep -qF 'update_dl_class_tls' docs/releases/v1.3.22.md && grep -qF 'v1.3.23' docs/releases/v1.3.22.md && grep -qF '302' docs/releases/v1.3.22.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.22.md; then ok "docs/releases/v1.3.22.md exists with the APK, versionCode 66, the new features, audit fixes and v1.3.23 candidates"; else fail "docs/releases/v1.3.22.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.22' GUIDE-v1.0.md && grep -qF 'releases/v1.3.22.md' GUIDE-v1.0.md && grep -qF '## v1.3.22' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.22"; else fail "README/GUIDE/CHANGELOG missing v1.3.22"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.22 and its release notes link"; else fail "$f missing v1.3.22"; fi
done
for link in 'docs/README.en.md' 'docs/README.zh-CN.md' 'docs/README.zh-TW.md' 'docs/README.ja.md' 'docs/README.ru.md' 'docs/README.th.md'; do
  if head -8 README.md | grep -qF "$link"; then ok "v1.3.22 README.md switch links include: $link"; else fail "v1.3.22 README.md switch link missing: $link"; fi
done
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if head -8 "$f" | grep -qF '한국어' && head -8 "$f" | grep -qF '日本語' && head -8 "$f" | grep -qF 'ไทย' && head -8 "$f" | grep -qF 'README.md'; then ok "v1.3.22 $f keeps the six-language switch links"; else fail "v1.3.22 $f switch links incomplete"; fi
done


echo "[36] v1.3.23: UpdateStorage·pending APK compat/meta·blocked CTA·summary allocator·audit"
for needle in 'public static final class SummaryShortcut {' 'public static List<SummaryShortcut> summaryFilterShortcuts(' 'dlFirst = !dlFirst;' 'public static String pendingCompatNotice(' 'update_pending_warn_minsdk' 'update_pending_warn_same' 'if (minSdk > 0 && deviceSdk > 0 && minSdk > deviceSdk) {'; do
  if grep -qF -- "$needle" "$HIST"; then ok "v1.3.23 UpdateHistory has: $needle"; else fail "v1.3.23 UpdateHistory missing: $needle"; fi
done
for needle in 'public static String pendingMetaLine(long versionCode, int minSdk) {' 'public static String pendingMetaInfoLine(long versionCode, int minSdk) {' 'update_pending_meta_line' 'return UpdateHistory.pendingCompatNotice(minSdk, versionCode, deviceSdk, installedVersionCode);' 'String pendingMetaInfo,' 'if (!meta.isEmpty()) sb.append('; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.23 DownloadHistory has: $needle"; else fail "v1.3.23 DownloadHistory missing: $needle"; fi
done
STORE=src/dev/warage/padfont/UpdateStorage.java
for needle in 'public final class UpdateStorage {' 'public static final int MAX_SCAN_FILES = 512;' 'public static List<Leftover> scan(File dir, String pendingFileName, long nowMs) {' 'public static CleanResult clean(File dir, String pendingFileName, long nowMs) {' 'public static long totalBytes(List<Leftover> leftovers) {' 'public static String spaceLine(' 'public static String cleanButtonA11y(int leftoverCount, long leftoverBytes) {' 'public static String cleanToast(int removedCount, long freedBytes, int failedCount) {' 'AppUpdater.STALE_PART_AGE_MS' 'AppUpdater.safeApkName(keep)' 'AppUpdater.isSymlink(dir) || !dir.isDirectory()'; do
  if grep -qF -- "$needle" "$STORE"; then ok "v1.3.23 UpdateStorage has: $needle"; else fail "v1.3.23 UpdateStorage missing: $needle"; fi
done
if ! grep -qF 'import android' "$STORE" && ! grep -qF 'MiB' "$STORE" && ! grep -qF 'KiB' "$STORE"; then ok "v1.3.23 UpdateStorage is pure Java with decimal-only units"; else fail "v1.3.23 UpdateStorage has android imports or binary units"; fi
IC=src/dev/warage/padfont/InstallCheck.java
for needle in 'public static final String MIN_SDK = "minsdk";' 'public static final String SAME_VERSION = "same";' 'public static String pendingBlock(' 'public static boolean isBlocked(String block) {'; do
  if grep -qF -- "$needle" "$IC"; then ok "v1.3.23 InstallCheck has: $needle"; else fail "v1.3.23 InstallCheck missing: $needle"; fi
done
for needle in 'public static final long STALE_PART_AGE_MS = 6L * 60L * 60L * 1000L;' 'public static long regularFileSizeNoFollow(File f) {'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v1.3.23 AppUpdater has: $needle"; else fail "v1.3.23 AppUpdater missing: $needle"; fi
done
for needle in 'private static volatile long installedVersionCodeCache = 0L;' 'private long installedVersionCode() {' 'private String pendingInstallBlockState(File apk) {' 'private void cleanStaleUpdateFiles() {' 'private void showInstallBlockedDialog(final String reason, final File apk) {' 'showInstallBlockedDialog(reason, apk);' 'InstallCheck.pendingBlock(' 'update_install_blocked_btn' 'update_pending_delete_hint' 'UpdateHistory.pendingCompatNotice(' 'UpdateStorage.scan(' 'UpdateStorage.spaceLine(' 'UpdateStorage.cleanButtonA11y(' 'UpdateStorage.clean(' 'UpdateStorage.cleanToast(' 'this::cleanStaleUpdateFiles' 'update_storage_clean_btn' 'UpdateHistory.summaryFilterShortcuts(checks, downloads, checkFilter, dlFilter, maxShortcuts)' 'update_summary_shortcut_a11y' 'pendingMetaCache.matches(apk)' 'dlPendingMetaInfo' 'dlPendingCompat'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.23 MainActivity has: $needle"; else fail "v1.3.23 MainActivity missing: $needle"; fi
done
for needle in '"update_pending_meta_line"' '"update_pending_warn_minsdk"' '"update_pending_warn_same"' '"update_pending_delete_hint"' '"update_install_blocked_btn"' '"update_summary_shortcut_a11y"' '"update_storage_title"' '"update_storage_pending"' '"update_storage_leftovers"' '"update_storage_none_left"' '"update_storage_clean_btn"' '"update_storage_clean_a11y"' '"update_storage_toast_none"' '"update_storage_toast_failed"' '"update_storage_toast_partial"' '"update_storage_toast_cleaned"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.23 Lang has: $needle"; else fail "v1.3.23 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.23.md ] && grep -qF 'PadFont v1.3.23' docs/releases/v1.3.23.md && grep -qF 'PadFont-1.3.23.apk' docs/releases/v1.3.23.md && grep -qF 'versionCode 67' docs/releases/v1.3.23.md && grep -qF 'UpdateStorage' docs/releases/v1.3.23.md && grep -qF 'pendingCompatNotice' docs/releases/v1.3.23.md && grep -qF 'pendingMetaInfoLine' docs/releases/v1.3.23.md && grep -qF 'pendingBlock' docs/releases/v1.3.23.md && grep -qF 'update_install_blocked_btn' docs/releases/v1.3.23.md && grep -qF 'summaryFilterShortcuts' docs/releases/v1.3.23.md && grep -qF 'summaryCategoryLine' docs/releases/v1.3.23.md && grep -qF 'v1.3.24' docs/releases/v1.3.23.md && grep -qF '302' docs/releases/v1.3.23.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.23.md; then ok "docs/releases/v1.3.23.md exists with the APK, versionCode 67, the new features, audit fixes and v1.3.24 candidates"; else fail "docs/releases/v1.3.23.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.23' GUIDE-v1.0.md && grep -qF 'releases/v1.3.23.md' GUIDE-v1.0.md && grep -qF '## v1.3.23' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.23"; else fail "README/GUIDE/CHANGELOG missing v1.3.23"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.23 and its release notes link"; else fail "$f missing v1.3.23"; fi
done
for link in 'docs/README.en.md' 'docs/README.zh-CN.md' 'docs/README.zh-TW.md' 'docs/README.ja.md' 'docs/README.ru.md' 'docs/README.th.md'; do
  if head -8 README.md | grep -qF "$link"; then ok "v1.3.23 README.md switch links include: $link"; else fail "v1.3.23 README.md switch link missing: $link"; fi
done
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if head -8 "$f" | grep -qF '한국어' && head -8 "$f" | grep -qF '日本語' && head -8 "$f" | grep -qF 'ไทย' && head -8 "$f" | grep -qF 'README.md'; then ok "v1.3.23 $f keeps the six-language switch links"; else fail "v1.3.23 $f switch links incomplete"; fi
done

echo "[37] v1.3.24: summary counts compression · blocked popup [파일 지우기] · installed-state cache lifecycle · diagnostics lines · audit"
for needle in 'public static String summaryCountsLine(List<Record> records) {' 'return Lang.f("update_hist_summary", ok, fail);' 'String checkCounts = cleanLine(summaryCountsLine(checks));' 'sb.append('\''\n'\'').append(Lang.f("update_summary_counts", checkCounts));' 'String dlCounts = cleanLine(DownloadHistory.summaryCountsLine(downloads));' 'sb.append('\''\n'\'').append(Lang.f("update_summary_counts", dlCounts));' 'appendRawLine(sb, pendingMetaInfoLine);' 'appendRawLine(sb, pendingCompatNotice);' 'appendRawLine(sb, storageLine);' 'private static void appendRawLine(StringBuilder sb, String value) {' 'public static String diagnostics('; do
  if grep -qF -- "$needle" "$HIST"; then ok "v1.3.24 UpdateHistory has: $needle"; else fail "v1.3.24 UpdateHistory missing: $needle"; fi
done
for needle in 'public static String summaryCountsLine(List<Record> records) {' 'return Lang.f("update_dl_counts", ok, canceled, failed);'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v1.3.24 DownloadHistory has: $needle"; else fail "v1.3.24 DownloadHistory missing: $needle"; fi
done
for needle in 'public static String installedStamp(long versionCode, long lastUpdateTime) {' 'public static boolean installedStateStale(String cachedStamp, String currentStamp) {' 'if (c.isEmpty() || n.isEmpty()) return false;' 'return !c.equals(n);'; do
  if grep -qF -- "$needle" "$IC"; then ok "v1.3.24 InstallCheck has: $needle"; else fail "v1.3.24 InstallCheck missing: $needle"; fi
done
for needle in 'private static volatile String installedStateStamp = "";' 'private static final Object INSTALLED_STATE_LOCK = new Object();' 'private static boolean noteInstalledState(long versionCode, long lastUpdateTime) {' 'private boolean refreshInstalledState() {' 'if (refreshInstalledState()) refreshPendingSummary();' 'private String pendingBlockReasonText(String reason, File apk) {' 'private AppUpdater.PendingMeta pendingMetaFor(File apk) {' 'private boolean pendingMatchesKnownRelease() {' 'Button popupDeleteBtn =' 'popupDeleteBtn.setContentDescription(Lang.t("update_dl_delete_a11y"));' 'confirmDeletePendingApk();' 'DownloadHistory.pendingMetaInfoLine(diagMeta.versionCode, diagMeta.minSdk);' 'UpdateStorage.scan(diagStorageDir, diagStoragePending, System.currentTimeMillis());' 'diagPendingMeta,' 'diagPendingCompat,' 'storageLine);' 'pendingBlockReasonText(pendingBlock, pendingInstall)' 'pendingBlockReasonText(dialogPendingBlock, pendingInstall)' 'pendingBlockReasonText(reason, apk)' 'AppUpdater.PendingMeta meta = pendingMetaFor(apk);' 'String mineSigners = installedSignerFingerprints();' 'long mineCode = installedVersionCode();' 'beginInstall(pendingInstall);'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v1.3.24 MainActivity has: $needle"; else fail "v1.3.24 MainActivity missing: $needle"; fi
done
for needle in '"update_summary_counts", "건수 · %1$s", "Counts · %1$s", "数量 · %1$s", "件数 · %1$s", "Счёт · %1$s", "จำนวน · %1$s"'; do
  if grep -qF -- "$needle" "$LANG"; then ok "v1.3.24 Lang has: $needle"; else fail "v1.3.24 Lang missing: $needle"; fi
done
if [ -f docs/releases/v1.3.24.md ] && grep -qF 'PadFont v1.3.24' docs/releases/v1.3.24.md && grep -qF 'PadFont-1.3.24.apk' docs/releases/v1.3.24.md && grep -qF 'versionCode 68' docs/releases/v1.3.24.md && grep -qF 'summaryCountsLine' docs/releases/v1.3.24.md && grep -qF 'update_summary_counts' docs/releases/v1.3.24.md && grep -qF 'pendingBlockReasonText' docs/releases/v1.3.24.md && grep -qF 'pendingMetaFor' docs/releases/v1.3.24.md && grep -qF 'installedStamp' docs/releases/v1.3.24.md && grep -qF 'installedStateStale' docs/releases/v1.3.24.md && grep -qF 'refreshInstalledState' docs/releases/v1.3.24.md && grep -qF 'v1.3.25' docs/releases/v1.3.24.md && grep -qF '302' docs/releases/v1.3.24.md && ! grep -qF 'PLACEHOLDER' docs/releases/v1.3.24.md; then ok "docs/releases/v1.3.24.md exists with the APK, versionCode 68, the new features, audit fixes and v1.3.25 candidates"; else fail "docs/releases/v1.3.24.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v1.3.24' GUIDE-v1.0.md && grep -qF 'releases/v1.3.24.md' GUIDE-v1.0.md && grep -qF '## v1.3.24' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v1.3.24"; else fail "README/GUIDE/CHANGELOG missing v1.3.24"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v1.3.24 and its release notes link"; else fail "$f missing v1.3.24"; fi
done
for link in 'docs/README.en.md' 'docs/README.zh-CN.md' 'docs/README.zh-TW.md' 'docs/README.ja.md' 'docs/README.ru.md' 'docs/README.th.md'; do
  if head -8 README.md | grep -qF "$link"; then ok "v1.3.24 README.md switch links include: $link"; else fail "v1.3.24 README.md switch link missing: $link"; fi
done
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if head -8 "$f" | grep -qF '한국어' && head -8 "$f" | grep -qF '日本語' && head -8 "$f" | grep -qF 'ไทย' && head -8 "$f" | grep -qF 'README.md'; then ok "v1.3.24 $f keeps the six-language switch links"; else fail "v1.3.24 $f switch links incomplete"; fi
done

echo "[38] v2.0.0: final Chinese-ROM OPD2515 stabilisation release · full audit (font.sh last line · symlink source · boot dir · legacyRecord · wroteApk · boundedNotes) · docs"
FONTSH=assets/padfont/font.sh
for needle in 'read -r src dst || [ -n "$src" ]' 'if [ -L "$src" ]; then' 'error: symlink source $src' 'Symlink source: $src' '[ -d "$BOOT_DIR" ] || mkdir -p "$BOOT_DIR"' 'if [ -n "${FONT_DRY:-}" ]; then'; do
  if grep -qF -- "$needle" "$FONTSH"; then ok "v2.0.0 font.sh has: $needle"; else fail "v2.0.0 font.sh missing: $needle"; fi
done
for needle in 'public static Record legacyRecord(String result, long atMs, String file, String detail) {' 'if (res.isEmpty() || atMs <= 0L || atMs > MAX_TIME_MS) return null;' 'v2.0.0 audit: builds the first record of an upgraded install from the legacy v1.3.11'; do
  if grep -qF -- "$needle" "$DLH"; then ok "v2.0.0 DownloadHistory has: $needle"; else fail "v2.0.0 DownloadHistory missing: $needle"; fi
done
for needle in 'DownloadHistory.legacyRecord(' 'boolean wroteApk = false;' 'boolean verified = false;' 'wroteApk = true;' 'verified = true;' 'if (wroteApk && !verified) {' 'new File(dir, apkName).delete();' 'int end = 8000;' 'if (Character.isHighSurrogate(body.charAt(end - 1))) end--;' 'return body.substring(0, end);'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v2.0.0 MainActivity has: $needle"; else fail "v2.0.0 MainActivity missing: $needle"; fi
done
for needle in 'USER_AGENT = "PadFont/2.0.2";'; do
  if grep -qF -- "$needle" "$UPD"; then ok "v2.0.0 AppUpdater has: $needle"; else fail "v2.0.0 AppUpdater missing: $needle"; fi
done
if [ -f docs/releases/v2.0.0.md ] && grep -qF 'PadFont v2.0.0' docs/releases/v2.0.0.md && grep -qF 'PadFont-2.0.0.apk' docs/releases/v2.0.0.md && grep -qF 'versionCode 69' docs/releases/v2.0.0.md && grep -qF '중국롬' docs/releases/v2.0.0.md && grep -qF '글로벌롬' docs/releases/v2.0.0.md && grep -qF 'legacyRecord' docs/releases/v2.0.0.md && grep -qF 'wroteApk' docs/releases/v2.0.0.md && grep -qF 'boundedNotes' docs/releases/v2.0.0.md && grep -qF 'symlink source' docs/releases/v2.0.0.md && grep -qF '12,886' docs/releases/v2.0.0.md && grep -qF '2cf4e75bc79e5fee0c2969678ca7496f1c98c9c8017b4f0932636f2ae1bf55f1' docs/releases/v2.0.0.md && grep -qF '663,678' docs/releases/v2.0.0.md && grep -qF '302' docs/releases/v2.0.0.md && ! grep -qF 'PLACEHOLDER' docs/releases/v2.0.0.md; then ok "docs/releases/v2.0.0.md exists with the APK, versionCode 69, the audit fixes, the Chinese-ROM-only scope and the live 302 record"; else fail "docs/releases/v2.0.0.md is missing or incomplete"; fi
if readme_contract && grep -qF 'v2.0.0' GUIDE-v1.0.md && grep -qF 'releases/v2.0.0.md' GUIDE-v1.0.md && grep -qF '중국롬 OPD2515 전용 최종 안정화 릴리스' GUIDE-v1.0.md && grep -qF '## v2.0.0' CHANGELOG.md; then ok "README.md, GUIDE-v1.0.md and CHANGELOG.md present v2.0.0 with the Chinese-ROM-only scope notice"; else fail "README/GUIDE/CHANGELOG missing v2.0.0"; fi
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if readme_contract; then ok "$f presents v2.0.0 and its release notes link"; else fail "$f missing v2.0.0"; fi
done
for link in 'docs/README.en.md' 'docs/README.zh-CN.md' 'docs/README.zh-TW.md' 'docs/README.ja.md' 'docs/README.ru.md' 'docs/README.th.md'; do
  if head -12 README.md | grep -qF "$link"; then ok "v2.0.0 README.md switch links include: $link"; else fail "v2.0.0 README.md switch link missing: $link"; fi
done
for f in docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if head -12 "$f" | grep -qF '한국어' && head -12 "$f" | grep -qF '日本語' && head -12 "$f" | grep -qF 'ไทย' && head -12 "$f" | grep -qF 'README.md'; then ok "v2.0.0 $f keeps the six-language switch links"; else fail "v2.0.0 $f switch links incomplete"; fi
done

echo "[39] v2.0.1: global-ROM Shizuku guidance (Permission limited → Disable permission monitoring / ColorOS 16.0.7+ 'Disable system optimization' hidden → English search 'Turn on anyway') in 6 languages, PS1, GUIDE and READMEs"
for key in guide_step1_body guide_step3_body guide_pc_manual; do
  row=$(grep -F "{\"$key\", " "$LANG" | head -1)
  cnt=$(printf '%s' "$row" | grep -oF "Permission limited" | wc -l | tr -d ' ')
  cnt2=$(printf '%s' "$row" | grep -oF "Disable system optimization" | wc -l | tr -d ' ')
  cnt3=$(printf '%s' "$row" | grep -oF "Turn on anyway" | wc -l | tr -d ' ')
  if [ "$cnt" = "6" ] && [ "$cnt2" = "6" ] && [ "$cnt3" = "6" ]; then ok "v2.0.1 Lang $key has the global-ROM Shizuku guidance in all 6 languages"; else fail "v2.0.1 Lang $key guidance count permission=$cnt rename=$cnt2 anyway=$cnt3 (expected 6 each)"; fi
done
for needle in 'Disable system optimization' 'Turn on anyway' 'Permission limited'; do
  cnt=$(grep -oF -- "$needle" "$LANG" | wc -l | tr -d ' ')
  if [ "$cnt" -ge 18 ]; then ok "v2.0.1 Lang mentions: $needle ($cnt)"; else fail "v2.0.1 Lang missing: $needle ($cnt)"; fi
done
cnt=$(grep -oF -- '권한 모니터링 사용 안 함' "$LANG" | wc -l | tr -d ' ')
if [ "$cnt" -ge 3 ]; then ok "v2.0.1 Lang mentions the Korean setting name ($cnt)"; else fail "v2.0.1 Lang missing the Korean setting name ($cnt)"; fi
for needle in 'Permission limited' 'Disable system optimization' 'Turn on anyway'; do
  cnt=$(grep -oF -- "$needle" "$PS1" | wc -l | tr -d ' ')
  if [ "$cnt" -ge 6 ]; then ok "v2.0.1 setup-windows.ps1 has the global-ROM note: $needle ($cnt)"; else fail "v2.0.1 setup-windows.ps1 missing: $needle ($cnt)"; fi
done
for needle in '글로벌롬 Shizuku 안내' '권한 모니터링 사용 안 함' 'Disable system optimization' 'Turn on anyway' 'Permission limited'; do
  if grep -qF -- "$needle" GUIDE-v1.0.md; then ok "v2.0.1 GUIDE-v1.0.md has: $needle"; else fail "v2.0.1 GUIDE-v1.0.md missing: $needle"; fi
done
for f in README.md docs/README.en.md docs/README.zh-CN.md docs/README.zh-TW.md docs/README.ja.md docs/README.ru.md docs/README.th.md; do
  if grep -qF 'Disable system optimization' "$f" && grep -qF 'Turn on anyway' "$f" && grep -qF '2.0.2' "$f" && grep -qF 'versionCode 71' "$f" && grep -qF 'PadFont-2.0.2.apk' "$f" && ! grep -qF 'PadFont-2.0.1.apk' "$f"; then ok "v2.0.2 $f: version 2.0.2 / 71, PadFont-2.0.2.apk and the folded global-ROM Shizuku note"; else fail "v2.0.2 $f missing version bump or global-ROM note"; fi
done
if [ -f docs/releases/v2.0.1.md ] && grep -qF 'PadFont v2.0.1' docs/releases/v2.0.1.md && grep -qF 'PadFont-2.0.1.apk' docs/releases/v2.0.1.md && grep -qF 'versionCode 70' docs/releases/v2.0.1.md && grep -qF 'Disable system optimization' docs/releases/v2.0.1.md && grep -qF 'Permission limited' docs/releases/v2.0.1.md && grep -qF '302' docs/releases/v2.0.1.md && ! grep -qF 'PLACEHOLDER' docs/releases/v2.0.1.md; then ok "docs/releases/v2.0.1.md exists with the APK, versionCode 70, the global-ROM Shizuku guidance and the live 302 record"; else fail "docs/releases/v2.0.1.md is missing or incomplete"; fi
if grep -qF 'v2.0.1' GUIDE-v1.0.md && grep -qF 'releases/v2.0.1.md' GUIDE-v1.0.md && grep -qF '## v2.0.1' CHANGELOG.md; then ok "GUIDE-v1.0.md and CHANGELOG.md present v2.0.1 and its release notes link"; else fail "GUIDE/CHANGELOG missing v2.0.1"; fi

echo "[40] v2.0.2: GuardWire / LiquidDroid crystal glass dock — six ported files, 140ms calm snap, compact 320dp centred dock + width field, #18129 insets guard, attribution, docs"
for f in AgslLens CrystalGlass CrystalGlassDrawable Spring TabBarMath LiquidGlassTabBar; do
  if [ -f "src/dev/warage/padfont/$f.java" ] && grep -qF 'package dev.warage.padfont;' "src/dev/warage/padfont/$f.java"; then ok "v2.0.2 ported file exists in dev.warage.padfont: $f.java"; else fail "v2.0.2 ported file missing: $f.java"; fi
done
PORT_SRC=src/dev/warage/padfont
for needle in 'LiquidDroid' 'NiladriHazra/LiquidDroid' 'uniform shader wall;' 'float u = 1.0 - clamp(d / min(14.0 * dp, r * 0.84), 0.0, 1.0);' 'float spec = pow(abs(reflected), 4.0);' 'half4 main(float2 uv)'; do
  if grep -qF -- "$needle" "$PORT_SRC/AgslLens.java"; then ok "v2.0.2 AgslLens has: $needle"; else fail "v2.0.2 AgslLens missing: $needle"; fi
done
for needle in 'static boolean agslReady(Canvas canvas)' 'static volatile boolean forceCanvas;' 'private static volatile boolean shaderUnavailable;' 'Build.VERSION.SDK_INT >= 33' 'AgslLens created = new AgslLens(key);' 'disableAgsl(failed);' 'shaderUnavailable = true;' 'CACHE.clear();' 'private static void canvasFallback(' 'private static void plainFallback(' 'static int fallbackFill(boolean dark, int kind)' 'PadFontCrystalGlass' 'UiTokens.SPECULAR_RIM_DP * density'; do
  if grep -qF -- "$needle" "$PORT_SRC/CrystalGlass.java"; then ok "v2.0.2 CrystalGlass has: $needle"; else fail "v2.0.2 CrystalGlass missing: $needle"; fi
done
cnt=$(grep -oF 'catch (Throwable failed)' "$PORT_SRC/CrystalGlass.java" | wc -l | tr -d ' ')
if [ "$cnt" -ge 3 ]; then ok "v2.0.2 CrystalGlass RuntimeShader/Canvas/plain fallbacks are all guarded ($cnt catch Throwable)"; else fail "v2.0.2 CrystalGlass guards missing ($cnt)"; fi
for needle in 'final class CrystalGlassDrawable extends Drawable' 'static final int KIND_SURFACE = 0;' 'static final int KIND_ACCENT = 1;' 'static CrystalGlassDrawable capsule(Context context, boolean dark)' 'static CrystalGlassDrawable pill(Context context, boolean dark)' 'static CrystalGlassDrawable button(Context context, boolean dark, int kind)' 'static CrystalGlassDrawable chip(Context context, boolean dark, boolean selected)' 'CrystalGlass.draw(' 'UiTokens.scaleAlpha(glassAlpha, drawableAlpha)'; do
  if grep -qF -- "$needle" "$PORT_SRC/CrystalGlassDrawable.java"; then ok "v2.0.2 CrystalGlassDrawable has: $needle"; else fail "v2.0.2 CrystalGlassDrawable missing: $needle"; fi
done
for needle in 'public final class Spring' 'return 1f - (1f + u) * (float) Math.exp(-u);' 'public static long durationMs(float responseSec)'; do
  if grep -qF -- "$needle" "$PORT_SRC/Spring.java"; then ok "v2.0.2 Spring has: $needle"; else fail "v2.0.2 Spring missing: $needle"; fi
done
if grep -qF 'import android' "$PORT_SRC/Spring.java" || grep -qF 'import android' "$PORT_SRC/TabBarMath.java"; then fail "v2.0.2 Spring/TabBarMath must stay pure Java (no Android imports)"; else ok "v2.0.2 Spring and TabBarMath are pure Java (JVM testable)"; fi
for needle in 'SNAP_MS = 140L' 'FAST_SNAP_MS = 140L' 'GRAB_MS = 120L' 'Spring.fraction(1f / 7f, t)' 'public static float snapValue(float from, float to, float t)' 'P_WIDTH = "dock_width_dp"' 'DEFAULT_WIDTH_DP = 320' 'MIN_WIDTH_DP = 240' 'MAX_WIDTH_DP = 720' 'WIDTH_STEP_DP = 10' 'WIDTH_SIDE_MARGIN_DP = 16' 'public static int widthMaxDp(int screenWidthDp)' 'public static int clampWidthDp(int widthDp, int screenWidthDp)' 'public static int widthFromStore(Lang.Store store)' 'public static void saveWidth(Lang.Store store, int widthDp)'; do
  if grep -qF -- "$needle" "$PORT_SRC/TabBarMath.java"; then ok "v2.0.2 TabBarMath has: $needle"; else fail "v2.0.2 TabBarMath missing: $needle"; fi
done
for needle in 'final class LiquidGlassTabBar extends LinearLayout' 'CrystalGlass.draw(' 'UiTokens.glassBaseCapsule(dark)' 'UiTokens.glassAlphaCapsule(dark, dockPercent)' 'UiTokens.glassBasePill(dark)' 'UiTokens.glassAlphaPill(dark, dockPercent)' 'TabBarMath.SNAP_MS' 'TabBarMath.snapValue(from, to, t)' 'Spring.value(from, target, 1f / 7f, t)' 'void setDockPercent(int percent)' 'LiquidGlassTabBarModel.crossedBoundary(prevPos, pos)' 'LiquidGlassTabBarModel.boundaryHapticDue(lastBoundaryTickMs, now)' 'LiquidGlassTabBarModel.isTapWithin(' 'boolean wasDragging = dragging;' 'boolean finiteDown =' 'case MotionEvent.ACTION_POINTER_UP:' 'case MotionEvent.ACTION_CANCEL:'; do
  if grep -qF -- "$needle" "$PORT_SRC/LiquidGlassTabBar.java"; then ok "v2.0.2 LiquidGlassTabBar has: $needle"; else fail "v2.0.2 LiquidGlassTabBar missing: $needle"; fi
done
cnt=$(grep -oF 'CrystalGlass.draw(' "$PORT_SRC/LiquidGlassTabBar.java" | wc -l | tr -d ' ')
if [ "$cnt" = "2" ]; then ok "v2.0.2 LiquidGlassTabBar draws capsule + pill through CrystalGlass (2 calls)"; else fail "v2.0.2 LiquidGlassTabBar CrystalGlass.draw calls = $cnt (expected 2)"; fi
for needle in 'GLASS_POWER_CAPSULE = 0.72f' 'GLASS_DEPTH_CAPSULE = 0.00f' 'GLASS_POWER_PILL = 0.88f' 'GLASS_DEPTH_PILL = 0.36f' 'GLASS_BASE_CAPSULE_LIGHT = 0xFFF2F2F2' 'GLASS_BASE_CAPSULE_DARK = 0xFF101010' 'GLASS_BASE_PILL_LIGHT = 0xFFD8D8D8' 'GLASS_BASE_PILL_DARK = 0xFF2E2E2E' 'GLASS_ALPHA_CAPSULE_LIGHT = 0xE0' 'GLASS_ALPHA_CAPSULE_DARK = 0xD8' 'GLASS_ALPHA_PILL_LIGHT = 0xE6' 'GLASS_ALPHA_PILL_DARK = 0xE8' 'static int glassAlphaAt(int baseAlphaAtDefault, int percent)' 'public static int glassAlphaCapsule(boolean dark, int percent)' 'public static int glassAlphaPill(boolean dark, int percent)' 'public static int scaleAlpha(int baseAlpha, int drawableAlpha)'; do
  if grep -qF -- "$needle" "$PORT_SRC/UiTokens.java"; then ok "v2.0.2 UiTokens has: $needle"; else fail "v2.0.2 UiTokens missing: $needle"; fi
done
for needle in 'static void setDockWidthPx(View bar, int widthPx)' 'lp.width = widthPx;' 'parent.setLayoutParams(lp);'; do
  if grep -qF -- "$needle" "$PORT_SRC/GlassDock.java"; then ok "v2.0.2 GlassDock has: $needle"; else fail "v2.0.2 GlassDock missing: $needle"; fi
done
for needle in 'TabBarMath.widthFromStore(langStore())' 'TabBarMath.clampWidthDp(TabBarMath.widthFromStore(langStore()), screenWidthDp)' 'Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL' 'bar.setDockPercent(GlassLevel.dockFromStore(langStore()));' 'if (navBar != null) navBar.setDockPercent(percent);' 'private void buildDockWidthCard(LinearLayout body)' 'if (dock) buildDockWidthCard(body);' 'GlassDock.setDockWidthPx(navBar, w);' 'field.draftKey = "dock_width";' 'out.putString("draft.dock_width", dockWidthDraft);' 'restoreDraft("dock_width", state.getString("draft.dock_width"));' 'decor.post(this::applySystemBarsNow);' 'if (!decor.isAttachedToWindow()) {' 'private void applySystemBarsNow()'; do
  if grep -qF -- "$needle" "$MAIN"; then ok "v2.0.2 MainActivity has: $needle"; else fail "v2.0.2 MainActivity missing: $needle"; fi
done
cnt=$(grep -oF 'getInsetsController()' "$MAIN" | wc -l | tr -d ' ')
if [ "$cnt" = "1" ]; then ok "v2.0.2 MainActivity has exactly one guarded getInsetsController call (applySystemBarsNow)"; else fail "v2.0.2 MainActivity getInsetsController calls = $cnt (expected 1)"; fi
for needle in 'LiquidDroid' 'NiladriHazra/LiquidDroid' 'Apache License 2.0' 'lens.wgsl' 'Optics.kt' 'GuardWire' 'AgslLens.java' 'CrystalGlass.java' 'NOTICE'; do
  if grep -qF -- "$needle" THIRD_PARTY_NOTICES.md; then ok "v2.0.2 THIRD_PARTY_NOTICES.md has: $needle"; else fail "v2.0.2 THIRD_PARTY_NOTICES.md missing: $needle"; fi
done
for needle in 'LiquidDroid' 'NiladriHazra/LiquidDroid' 'Apache' '2.0.2' 'CrystalGlass.java' 'GPL-3.0-only'; do
  if grep -qF -- "$needle" NOTICE; then ok "v2.0.2 NOTICE has: $needle"; else fail "v2.0.2 NOTICE missing: $needle"; fi
done
for key in dock_width_scope dock_width_slider_desc dock_width_hint dock_width_caption a11y_num_dec_dp a11y_num_inc_dp; do
  row=$(grep -F "{\"$key\", " "$LANG" | head -1)
  cnt=$(printf '%s' "$row" | grep -oF '", "' | wc -l | tr -d ' ')
  if [ "$cnt" = "6" ]; then ok "v2.0.2 Lang $key has all 6 languages"; else fail "v2.0.2 Lang $key language columns = $cnt (expected 6 separators)"; fi
done
if [ -f docs/releases/v2.0.2.md ] && grep -qF 'PadFont v2.0.2' docs/releases/v2.0.2.md && grep -qF 'PadFont-2.0.2.apk' docs/releases/v2.0.2.md && grep -qF 'versionCode 71' docs/releases/v2.0.2.md && grep -qF 'LiquidDroid' docs/releases/v2.0.2.md && grep -qF 'AgslLens' docs/releases/v2.0.2.md && grep -qF 'CrystalGlass' docs/releases/v2.0.2.md && grep -qF 'TabBarMath' docs/releases/v2.0.2.md && grep -qF 'Spring' docs/releases/v2.0.2.md && grep -qF '140ms' docs/releases/v2.0.2.md && grep -qF '320dp' docs/releases/v2.0.2.md && grep -qF 'RuntimeShader' docs/releases/v2.0.2.md && grep -qF 'Canvas' docs/releases/v2.0.2.md && grep -qF '18129' docs/releases/v2.0.2.md && grep -qF '675,966' docs/releases/v2.0.2.md && grep -qF '63208c34860eebc8dc4548da6cda01d158bbf0f9796d1b28c62c9f8d597b3846' docs/releases/v2.0.2.md && grep -qF '302' docs/releases/v2.0.2.md && ! grep -qF 'PLACEHOLDER' docs/releases/v2.0.2.md; then ok "docs/releases/v2.0.2.md exists with the APK, versionCode 71, the crystal glass port, the size/SHA and the live 302 record"; else fail "docs/releases/v2.0.2.md is missing or incomplete"; fi
if grep -qF '## v2.0.2' CHANGELOG.md && grep -qF 'docs/releases/v2.0.2.md' CHANGELOG.md && grep -qF 'v2.0.2' docs/releases/v2.0.2.md; then ok "CHANGELOG.md presents v2.0.2 and its release notes link"; else fail "CHANGELOG missing v2.0.2"; fi

echo ""
if [ "$fails" -gt 0 ]; then
  echo "FAIL: CI helper tests ($passes passed, $fails failed)" >&2
  exit 1
fi
echo "PASS: CI helper tests ($passes checks)"
