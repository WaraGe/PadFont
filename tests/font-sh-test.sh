#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# Syntax (`sh -n`) and FONT_DRY=1 dry-run tests for assets/padfont/font.sh.
set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
SCRIPT="$ROOT/assets/padfont/font.sh"
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

passes=0
fails=0
ok() { passes=$((passes + 1)); echo "  ok: $1"; }
fail() { fails=$((fails + 1)); echo "  FAIL: $1" >&2; }

contains() { case "$1" in *"$2"*) return 0 ;; *) return 1 ;; esac; }

D="$TMP/padfont"
MOUNTS="$TMP/mounts"
mkdir -p "$D/xml"
printf 'FONT' > "$D/custom.ttf"
printf '<familyset/>' > "$D/xml/fonts.xml"
printf '<familyset/>' > "$D/xml/font_fallback.xml"
printf '<familyset/>' > "$D/xml/fonts_base.xml"
printf '<familyset/>' > "$D/xml/fonts_ule.xml"
: > "$MOUNTS"

run() {
  out=$(FONT_DRY=1 FONT_DIR="$D" FONT_MOUNTS="$MOUNTS" sh "$SCRIPT" "$@" 2>&1)
  rc=$?
}

echo "[1] sh -n syntax check"
if sh -n "$SCRIPT"; then ok "sh -n passes"; else fail "sh -n failed"; fi

echo "[2] apply (dry run) with 10 mount entries"
cat > "$D/mounts.list" <<LIST
$D/custom.ttf|/system/fonts/Roboto-Regular.ttf
$D/custom.ttf|/system/fonts/RobotoStatic-Regular.ttf
$D/custom.ttf|/system/fonts/SysSans-En-Regular.ttf
$D/custom.ttf|/system/fonts/OPSans-En-Regular.ttf
$D/custom.ttf|/system/fonts/SysFont-Regular.ttf
$D/custom.ttf|/system/fonts/OplusOSUI-XThin.ttf
$D/xml/fonts.xml|/system/etc/fonts.xml
$D/xml/font_fallback.xml|/system/etc/font_fallback.xml
$D/xml/fonts_base.xml|/system_ext/etc/fonts_base.xml
$D/xml/fonts_ule.xml|/system_ext/etc/fonts_ule.xml
LIST
run apply
if [ "$rc" -eq 0 ] && contains "$out" "applied 10"; then ok "apply -> applied 10"; else fail "apply rc=$rc out=$out"; fi
if [ "$(cat "$D/status")" = "active 10" ]; then ok "status file active 10"; else fail "status file: $(cat "$D/status")"; fi

echo "[3] status reads the mounts file"
cat > "$MOUNTS" <<MAP
/data/adb/padfont/custom.ttf /system/fonts/Roboto-Regular.ttf ext4 rw,seclabel 0 0
/data/adb/padfont/xml/fonts.xml /system/etc/fonts.xml ext4 rw,seclabel 0 0
/data/adb/padfont/custom.ttf /system/fonts/SysFont-Regular.ttf ext4 rw,seclabel 0 0
/data/adb/padfont/other.ttf /system/fonts/NotAnAllowedTarget.ttf ext4 rw 0 0
MAP
run status
if [ "$rc" -eq 0 ] && contains "$out" "mount:/system/fonts/Roboto-Regular.ttf" && contains "$out" "mount:/system/etc/fonts.xml" && contains "$out" "mount:/system/fonts/SysFont-Regular.ttf"; then
  ok "status lists allowed mounts"
else
  fail "status output: $out"
fi
if contains "$out" "count:3"; then ok "status ignores non-allowlisted mount (count:3)"; else fail "status count: $out"; fi

echo "[4] restore (dry run)"
run restore
if [ "$rc" -eq 0 ] && contains "$out" "restored" && [ "$(cat "$D/status")" = "off" ]; then ok "restore -> restored, status off"; else fail "restore rc=$rc out=$out status=$(cat "$D/status")"; fi

echo "[5] apply without mounts.list"
rm -f "$D/mounts.list"
run apply
if [ "$rc" -eq 0 ] && contains "$out" "applied 0" && [ "$(cat "$D/status")" = "off" ]; then ok "no mounts.list -> applied 0, status off"; else fail "rc=$rc out=$out status=$(cat "$D/status")"; fi

echo "[6] disallowed target rejected"
printf '%s\n' "$D/custom.ttf|/system/etc/passwd" > "$D/mounts.list"
run apply
if [ "$rc" -eq 1 ] && contains "$out" "Disallowed target" && contains "$(cat "$D/status")" "disallowed target"; then ok "disallowed target rejected"; else fail "rc=$rc out=$out status=$(cat "$D/status")"; fi

echo "[7] target outside allowlist prefix rejected"
printf '%s\n' "$D/custom.ttf|/system/fonts/NotAllowed.ttf" > "$D/mounts.list"
run apply
if [ "$rc" -eq 1 ] && contains "$out" "Disallowed target"; then ok "non-allowlisted font target rejected"; else fail "rc=$rc out=$out"; fi

echo "[8] disallowed source rejected"
printf '%s\n' "/system/etc/passwd|/system/fonts/Roboto-Regular.ttf" > "$D/mounts.list"
run apply
if [ "$rc" -eq 1 ] && contains "$out" "Disallowed source"; then ok "source outside font dir rejected"; else fail "rc=$rc out=$out"; fi

echo "[9] path traversal source rejected"
printf '%s\n' "$D/../evil.ttf|/system/fonts/Roboto-Regular.ttf" > "$D/mounts.list"
run apply
if [ "$rc" -eq 1 ] && contains "$out" "Disallowed source"; then ok ".. traversal rejected"; else fail "rc=$rc out=$out"; fi

echo "[10] missing staged file rejected"
printf '%s\n' "$D/not-there.ttf|/system/fonts/Roboto-Regular.ttf" > "$D/mounts.list"
run apply
if [ "$rc" -eq 1 ] && contains "$out" "Missing staged file"; then ok "missing staged file rejected"; else fail "rc=$rc out=$out"; fi

echo "[11] empty mounts.list rejected"
: > "$D/mounts.list"
run apply
if [ "$rc" -eq 1 ] && contains "$out" "No mounts applied"; then ok "no mounts applied"; else fail "rc=$rc out=$out"; fi

echo "[12] unknown command"
run bogus
if [ "$rc" -eq 2 ] && contains "$out" "Unknown command"; then ok "unknown command exit 2"; else fail "rc=$rc out=$out"; fi

echo "[13] korean-only list (1 font + 4 xml)"
cat > "$D/mounts.list" <<LIST
$D/custom.ttf|/system/fonts/OplusOSUI-XThin.ttf
$D/xml/fonts.xml|/system/etc/fonts.xml
$D/xml/font_fallback.xml|/system/etc/font_fallback.xml
$D/xml/fonts_base.xml|/system_ext/etc/fonts_base.xml
$D/xml/fonts_ule.xml|/system_ext/etc/fonts_ule.xml
LIST
run apply
if [ "$rc" -eq 0 ] && contains "$out" "applied 5"; then ok "korean-only apply -> applied 5"; else fail "rc=$rc out=$out"; fi

echo "[14] script ships PadFont paths, not Ember's"
if grep -q '/data/adb/padfont' "$SCRIPT" && grep -q '# PadFont: system font' "$SCRIPT" && ! grep -q 'oppopilot' "$SCRIPT"; then
  ok "isolated path + hook header"
else
  fail "script paths/header"
fi

echo ""
if [ "$fails" -gt 0 ]; then
  echo "FAIL: font.sh tests ($passes passed, $fails failed)" >&2
  exit 1
fi
echo "PASS: font.sh syntax + dry-run tests ($passes checks)"
