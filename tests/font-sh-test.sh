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

echo "[15] status uses fixed-string mount matching (regex dots cannot collide)"
cat > "$MOUNTS" <<MAP
/data/adb/padfont/custom.ttf /system/etc/fontsXxml ext4 rw 0 0
/data/adb/padfont/custom.ttf /system/etc/fonts.xml.bak ext4 rw 0 0
/data/adb/padfont/custom.ttf /system/fonts/OPSans-En-Regular.ttf ext4 rw 0 0
MAP
run status
if [ "$rc" -eq 0 ] && contains "$out" "count:1" && contains "$out" "mount:/system/fonts/OPSans-En-Regular.ttf" && ! contains "$out" "mount:/system/etc/fonts.xml"; then
  ok "look-alike targets (fontsXxml / fonts.xml.bak) are not counted"
else
  fail "fixed-string status rc=$rc out=$out"
fi

echo "[16] FONT_LIST override + staging slot sources are allowlisted"
mkdir -p "$D/stage/xml"
printf 'FONT' > "$D/stage/custom.ttf"
printf '<familyset/>' > "$D/stage/xml/fonts.xml"
printf '%s\n' "$D/stage/custom.ttf|/system/fonts/SysSans-En-Regular.ttf" "$D/stage/xml/fonts.xml|/system/etc/fonts.xml" > "$TMP/stage.list"
out=$(FONT_DRY=1 FONT_DIR="$D" FONT_MOUNTS="$MOUNTS" FONT_LIST="$TMP/stage.list" sh "$SCRIPT" apply 2>&1)
rc=$?
if [ "$rc" -eq 0 ] && contains "$out" "applied 2"; then ok "FONT_LIST staging list applied (2)"; else fail "FONT_LIST rc=$rc out=$out"; fi

# restore default list for the hook tests
cat > "$D/mounts.list" <<LIST
$D/custom.ttf|/system/fonts/SysSans-En-Regular.ttf
LIST

BOOT="$TMP/boot"
mkdir -p "$BOOT"
run_boot() {
  out=$(FONT_DRY=1 FONT_DIR="$D" FONT_MOUNTS="$MOUNTS" FONT_BOOT_DIR="$BOOT" sh "$SCRIPT" "$@" 2>&1)
  rc=$?
}

echo "[17] boot hook installed by apply"
run_boot apply
if [ "$rc" -eq 0 ] && [ -f "$BOOT/padfont.sh" ] && grep -qF '# PadFont: system font' "$BOOT/padfont.sh" && grep -qF '[ -f /data/adb/padfont/font.sh ]' "$BOOT/padfont.sh"; then
  ok "apply installs padfont.sh hook"
else
  fail "hook install rc=$rc out=$out"
fi
if [ "$(stat -c '%a' "$BOOT/padfont.sh" 2>/dev/null || stat -f '%Lp' "$BOOT/padfont.sh" 2>/dev/null)" = "755" ]; then ok "hook is executable (755)"; else fail "hook mode: $(ls -l "$BOOT/padfont.sh")"; fi

echo "[18] restore removes only our hook"
run_boot restore
if [ "$rc" -eq 0 ] && [ ! -f "$BOOT/padfont.sh" ]; then ok "restore removes our hook"; else fail "restore hook rc=$rc"; fi
printf '#!/system/bin/sh\n# Someone else\necho other\n' > "$BOOT/padfont.sh"
run_boot restore
if [ -f "$BOOT/padfont.sh" ] && grep -qF '# Someone else' "$BOOT/padfont.sh"; then ok "restore keeps a foreign padfont.sh"; else fail "foreign hook removed"; fi
run_boot apply
if [ -f "$BOOT/padfont.sh" ] && grep -qF '# Someone else' "$BOOT/padfont.sh"; then ok "apply never overwrites a foreign padfont.sh"; else fail "foreign hook overwritten"; fi

echo "[19] concurrent applies use per-PID status temp files"
cat > "$D/mounts.list" <<LIST
$D/custom.ttf|/system/fonts/SysSans-En-Regular.ttf
LIST
for i in 1 2 3 4 5 6 7 8; do
  FONT_DRY=1 FONT_DIR="$D" FONT_MOUNTS="$MOUNTS" sh "$SCRIPT" apply >/dev/null 2>&1 &
done
wait
if [ "$(cat "$D/status")" = "active 1" ]; then ok "parallel apply leaves a complete status line"; else fail "parallel status: $(cat "$D/status")"; fi
stale=$(find "$D" -maxdepth 1 -name 'status.tmp.*' 2>/dev/null | wc -l | tr -d ' ')
if [ "$stale" = "0" ]; then ok "no per-PID status temp files left behind"; else fail "stale status temp files: $stale"; fi
if grep -qF 'tmp="$STATUS.tmp.$$"' "$SCRIPT"; then ok "status temp name includes the PID"; else fail "status temp is not PID-specific"; fi
if grep -qF '> "$STATUS.tmp"' "$SCRIPT"; then fail "shared status.tmp writer still present"; else ok "no shared status.tmp writer remains"; fi

# v1.3.2: restore script deletes stale per-PID status temps (source check).
if grep -qF 'status.tmp.*' "$ROOT/src/dev/warage/padfont/FontRepository.java"; then ok "restore/rollback cleanup globs stale status.tmp.* files"; else fail "status.tmp.* cleanup missing"; fi

echo "[20] concurrent boot-hook installs use per-PID hook temps"
if grep -qF 'hook_tmp="$POST_FS.new.$$"' "$SCRIPT"; then ok "boot hook temp name includes the PID"; else fail "boot hook temp is not PID-specific"; fi
if grep -qF 'cat > "$hook_tmp"' "$SCRIPT" && grep -qF 'mv -f "$hook_tmp" "$POST_FS"' "$SCRIPT"; then ok "boot hook writes to the per-PID temp then renames"; else fail "boot hook temp wiring missing"; fi
rm -f "$BOOT/padfont.sh"
for i in 1 2 3 4 5 6 7 8; do
  FONT_DRY=1 FONT_DIR="$D" FONT_MOUNTS="$MOUNTS" FONT_BOOT_DIR="$BOOT" sh "$SCRIPT" apply >/dev/null 2>&1 &
done
wait
if [ -f "$BOOT/padfont.sh" ] && grep -qF '# PadFont: system font' "$BOOT/padfont.sh" && grep -qF '[ -f /data/adb/padfont/font.sh ]' "$BOOT/padfont.sh"; then
  ok "parallel applies leave one complete padfont.sh hook"
else
  fail "parallel hook install produced a broken hook"
fi
hookstale=$(find "$BOOT" -maxdepth 1 -name 'padfont.sh.new*' 2>/dev/null | wc -l | tr -d ' ')
if [ "$hookstale" = "0" ]; then ok "no per-PID hook temp files left behind"; else fail "stale hook temp files: $hookstale"; fi

echo "[21] v2.0.0 audit: final mounts.list line without a trailing newline is still applied"
printf '%s|%s\n%s|%s' "$D/custom.ttf" '/system/fonts/SysSans-En-Regular.ttf' "$D/xml/fonts.xml" '/system/etc/fonts.xml' > "$D/mounts.list"
run apply
if [ "$rc" -eq 0 ] && contains "$out" "applied 2" && [ "$(cat "$D/status")" = "active 2" ]; then ok "last line without newline -> applied 2"; else fail "no-newline list rc=$rc out=$out status=$(cat "$D/status")"; fi

# second variant: only the single last line lacks a newline, list otherwise normal
printf '%s|%s\n%s|%s' "$D/custom.ttf" '/system/fonts/Roboto-Regular.ttf' "$D/xml/fonts.xml" '/system/etc/fonts.xml' > "$D/mounts.list"
run apply
if [ "$rc" -eq 0 ] && contains "$out" "applied 2"; then ok "mixed newline/EOF list -> applied 2"; else fail "mixed newline list rc=$rc out=$out"; fi

# empty line at the end still ignored (no phantom mount)
printf '%s|%s\n' "$D/custom.ttf" '/system/fonts/Roboto-Regular.ttf' > "$D/mounts.list"
run apply
if [ "$rc" -eq 0 ] && contains "$out" "applied 1"; then ok "single newline-terminated line -> applied 1"; else fail "single line rc=$rc out=$out"; fi

echo "[22] v2.0.0 audit: symbolic-link source inside the font dir is refused"
ln -sf "$D/custom.ttf" "$D/link.ttf"
printf '%s|%s\n' "$D/link.ttf" '/system/fonts/Roboto-Regular.ttf' > "$D/mounts.list"
run apply
if [ "$rc" -eq 1 ] && contains "$out" "Symlink source" && contains "$(cat "$D/status")" "symlink source"; then ok "symlink source rejected"; else fail "symlink source rc=$rc out=$out status=$(cat "$D/status")"; fi
rm -f "$D/link.ttf"
printf '%s|%s\n' "$D/custom.ttf" '/system/fonts/Roboto-Regular.ttf' > "$D/mounts.list"

if grep -qF 'if [ -L "$src" ]; then' "$SCRIPT"; then ok "apply checks -L on every source"; else fail "symlink source check missing"; fi
if grep -qF 'read -r src dst || [ -n "$src" ]' "$SCRIPT"; then ok "read loop keeps the final no-newline entry"; else fail "no-newline read guard missing"; fi

if grep -qF 'mkdir -p "$BOOT_DIR"' "$SCRIPT"; then ok "boot hook creates a missing post-fs-data.d in real mode"; else fail "boot dir creation missing"; fi
MISSING_BOOT="$TMP/no-such-boot-dir"
if [ ! -d "$MISSING_BOOT" ]; then
  out=$(FONT_DRY=1 FONT_DIR="$D" FONT_MOUNTS="$MOUNTS" FONT_BOOT_DIR="$MISSING_BOOT" sh "$SCRIPT" apply 2>&1); rc=$?
  if [ "$rc" -eq 0 ] && [ ! -d "$MISSING_BOOT" ]; then ok "dry run never creates the boot dir"; else fail "dry run boot dir rc=$rc exists=$([ -d "$MISSING_BOOT" ] && echo yes || echo no)"; fi
else
  fail "missing boot dir unexpectedly exists"
fi

echo ""
if [ "$fails" -gt 0 ]; then
  echo "FAIL: font.sh tests ($passes passed, $fails failed)" >&2
  exit 1
fi
echo "PASS: font.sh syntax + dry-run tests ($passes checks)"
