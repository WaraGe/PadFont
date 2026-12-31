#!/system/bin/sh
# PadFont: system font bind-mount manager for ColorOS 17 (OPD2515).
# SPDX-License-Identifier: GPL-3.0-only
#
# Derived from wolfdate25/ember's font.sh (GPL-3.0-only). See THIRD_PARTY_NOTICES.md.
#
# Mounts the user-chosen font file and PadFont's patched font XMLs over /system and /system_ext
# without touching any read-only partition. A cold reboot always returns to stock fonts.
#
# Usage: font.sh apply | restore | status
# FONT_DIR / FONT_MOUNTS / FONT_DRY / FONT_LIST / FONT_BOOT_DIR / FONT_POST_FS exist for tests.

set -eu

D=${FONT_DIR:-/data/adb/padfont}
MOUNTS=${FONT_MOUNTS:-/proc/1/mounts}
LIST=${FONT_LIST:-$D/mounts.list}
STATUS=$D/status
BOOT_DIR=${FONT_BOOT_DIR:-/data/adb/post-fs-data.d}
POST_FS=${FONT_POST_FS:-$BOOT_DIR/padfont.sh}
HOOK_HEADER='# PadFont: system font'

# Android apps (including PadFont's su shell) run in an isolated per-app mount namespace.
# Re-enter PID 1's global mount namespace so bind mounts are inherited by zygote on soft reboot.
if [ -z "${FONT_DRY:-}" ] && [ -z "${FONT_IN_GLOBAL_NS:-}" ]; then
  self_ns=$(readlink /proc/self/ns/mnt 2>/dev/null || true)
  init_ns=$(readlink /proc/1/ns/mnt 2>/dev/null || true)
  if [ -n "$self_ns" ] && [ -n "$init_ns" ] && [ "$self_ns" != "$init_ns" ]; then
    NSENTER=/system/bin/nsenter
    if [ ! -x "$NSENTER" ]; then
      NSENTER=$(command -v nsenter 2>/dev/null || true)
    fi
    if [ -z "$NSENTER" ] || [ ! -x "$NSENTER" ]; then
      echo "nsenter not found; cannot enter PID 1 mount namespace" >&2
      exit 70
    fi
    export FONT_IN_GLOBAL_NS=1
    exec "$NSENTER" -t 1 -m -- /system/bin/sh "$0" "$@"
  fi
fi

# Only files tested by Ember (/system/fonts + the four ColorOS font XMLs) and the two extra
# English targets noted by LiquidFont (OPSans-En-Regular.ttf, SysFont-Regular.ttf, which only
# get mounted when they actually exist on the device) may be bind-mounted.
ALL_TARGETS="
/system/fonts/Roboto-Regular.ttf
/system/fonts/RobotoStatic-Regular.ttf
/system/fonts/SysSans-En-Regular.ttf
/system/fonts/OplusOSUI-XThin.ttf
/system/fonts/OPSans-En-Regular.ttf
/system/fonts/SysFont-Regular.ttf
/system/etc/font_fallback.xml
/system/etc/fonts.xml
/system_ext/etc/fonts_base.xml
/system_ext/etc/fonts_ule.xml
"

set_status() {
  mkdir -p "$D" 2>/dev/null || return 0
  # v1.3.2: per-process temporary file. The post-fs-data boot hook and the app can run font.sh
  # at the same time; a shared status.tmp let one run overwrite or rename the other's pending
  # status (and the second mv then failed under set -e). $$ makes each run's rename its own
  # atomic step; a failed write/rename removes only this PID's temp file and never aborts the
  # caller's real work (status is informational).
  tmp="$STATUS.tmp.$$"
  if printf '%s\n' "$1" > "$tmp" 2>/dev/null && mv -f "$tmp" "$STATUS" 2>/dev/null; then
    return 0
  fi
  rm -f "$tmp" 2>/dev/null || true
  return 0
}

is_mounted() {
  # Fixed-string match on the full target field so regex metacharacters and look-alike paths
  # (/system/etc/fonts.xml.bak, fontsXxml) can never collide.
  grep -qF " $1 " "$MOUNTS" 2>/dev/null
}

selinux_enforcing() {
  [ "$(getenforce 2>/dev/null || echo Permissive)" = "Enforcing" ]
}

is_allowed_target() {
  case "$1" in
    *..*|*' '*) return 1 ;;
  esac
  for t in $ALL_TARGETS; do
    if [ "$t" = "$1" ]; then return 0; fi
  done
  return 1
}

is_allowed_source() {
  case "$1" in
    "$D"/*) ;;
    *) return 1 ;;
  esac
  case "$1" in
    *..*|*' '*) return 1 ;;
  esac
  return 0
}

unmount_all() {
  for t in $ALL_TARGETS; do
    if [ -n "${FONT_DRY:-}" ]; then continue; fi
    n=0
    while is_mounted "$t" && [ "$n" -lt 4 ]; do
      umount "$t" 2>/dev/null || umount -l "$t" 2>/dev/null || break
      n=$((n + 1))
    done
    if is_mounted "$t"; then
      set_status "error: could not unmount $t"
      echo "Could not unmount $t" >&2
      exit 1
    fi
  done
}

install_boot_hook() {
  if [ -z "${FONT_BOOT_DIR:-}" ] && [ -n "${FONT_DRY:-}" ]; then return 0; fi
  if [ -n "${FONT_DRY:-}" ]; then
    # Dry runs never create directories; only an existing boot dir gets a hook file.
    [ -d "$BOOT_DIR" ] || return 0
  else
    # v2.0.0 audit: a device whose /data/adb/post-fs-data.d does not exist yet (fresh KernelSU)
    # used to skip the hook silently while apply still reported success — the font was mounted
    # now but a cold reboot no longer re-applied it. Create the standard directory (root) first.
    [ -d "$BOOT_DIR" ] || mkdir -p "$BOOT_DIR" 2>/dev/null || return 0
  fi
  [ -d "$BOOT_DIR" ] || return 0
  if [ -f "$POST_FS" ] && ! head -n 3 "$POST_FS" | grep -qF "$HOOK_HEADER"; then
    return 0
  fi
  # v1.3.4: per-PID temp file like status ($POST_FS.new.$$). The boot hook and the app can run
  # font.sh at the same time; a shared $POST_FS.new let one run overwrite the other's pending
  # hook and made the second mv fail under set -e.
  hook_tmp="$POST_FS.new.$$"
  cat > "$hook_tmp" <<'EOF' || { rm -f "$hook_tmp"; return 1; }
#!/system/bin/sh
# PadFont: system font
[ -f /data/adb/padfont/font.sh ] && [ -f /data/adb/padfont/mounts.list ] || exit 0
sh /data/adb/padfont/font.sh apply >/dev/null 2>&1 || true
EOF
  chmod 755 "$hook_tmp" || { rm -f "$hook_tmp"; return 1; }
  # v1.3.1 audit: a failed rename must not leave a stale half-written boot hook behind; the old
  # hook stays in place and the error is reported to the caller (which only warns).
  mv -f "$hook_tmp" "$POST_FS" || { rm -f "$hook_tmp"; return 1; }
}

remove_boot_hook() {
  if [ -z "${FONT_BOOT_DIR:-}" ]; then
    if [ -n "${FONT_DRY:-}" ]; then return 0; fi
  fi
  if [ -f "$POST_FS" ] && head -n 3 "$POST_FS" | grep -qF "$HOOK_HEADER"; then
    rm -f "$POST_FS" || return 1
  fi
}

cmd=${1:-status}
case "$cmd" in
  apply)
    [ -d "$D" ] && [ ! -L "$D" ] || { echo "Font directory missing" >&2; exit 1; }
    [ -f "$LIST" ] || { set_status off; echo "applied 0"; exit 0; }
    unmount_all
    count=0
    # v2.0.0 audit: `read` returns non-zero on a last line without a trailing newline, so the
    # plain `while read` dropped that entry silently (a hand-edited or cut-short mounts.list
    # mounted one target fewer than it listed). `|| [ -n "$src" ]` keeps the final partial line.
    while IFS='|' read -r src dst || [ -n "$src" ]; do
      [ -n "$src" ] && [ -n "$dst" ] || continue
      if ! is_allowed_target "$dst"; then
        unmount_all
        set_status "error: disallowed target $dst"
        echo "Disallowed target: $dst" >&2
        exit 1
      fi
      if ! is_allowed_source "$src"; then
        unmount_all
        set_status "error: disallowed source $src"
        echo "Disallowed source: $src" >&2
        exit 1
      fi
      # v2.0.0 audit (path safety): a symbolic link placed inside the font directory passed the
      # prefix check and `-f` follows it, so it could bind-mount a file from outside the staged
      # set over a system font/XML (and chown/chcon its target). Only regular staged files mount.
      if [ -L "$src" ]; then
        unmount_all
        set_status "error: symlink source $src"
        echo "Symlink source: $src" >&2
        exit 1
      fi
      if [ ! -f "$src" ]; then
        unmount_all
        set_status "error: missing staged file $src"
        echo "Missing staged file: $src" >&2
        exit 1
      fi
      if [ -z "${FONT_DRY:-}" ]; then
        [ -f "$dst" ] || continue
      fi
      chmod 644 "$src" 2>/dev/null || true
      if [ -z "${FONT_DRY:-}" ]; then
        if ! chown root:root "$src" 2>/dev/null; then
          unmount_all
          set_status "error: chown failed for $src"
          echo "chown failed: $src" >&2
          exit 1
        fi
        if ! chcon u:object_r:system_file:s0 "$src" 2>/dev/null; then
          if selinux_enforcing; then
            unmount_all
            set_status "error: chcon failed for $src"
            echo "chcon failed: $src (SELinux enforcing)" >&2
            exit 1
          fi
          echo "warning: chcon failed for $src (SELinux permissive, continuing)" >&2
        fi
        if ! mount --bind "$src" "$dst"; then
          unmount_all
          set_status "error: bind mount failed for $dst"
          echo "Bind mount failed: $dst" >&2
          exit 1
        fi
        if ! cmp -s "$src" "$dst"; then
          unmount_all
          set_status "error: readback mismatch for $dst"
          echo "Readback mismatch: $dst" >&2
          exit 1
        fi
      fi
      count=$((count + 1))
    done < "$LIST"
    [ "$count" -gt 0 ] || { set_status "error: no mounts applied"; echo "No mounts applied" >&2; exit 1; }
    if ! install_boot_hook; then
      echo "warning: boot hook not installed (mounts are active)" >&2
    fi
    set_status "active $count"
    echo "applied $count"
    ;;
  restore)
    unmount_all
    # PadFont v1.1.2: FONT_KEEP_HOOK=1 is used while a new on-disk configuration is being
    # committed (staged mounts unmounted -> files moved -> canonical list applied). The boot hook
    # must survive that window: if the app process dies or the final apply fails, a cold reboot
    # still re-applies the saved canonical configuration through the hook.
    if [ -z "${FONT_KEEP_HOOK:-}" ]; then remove_boot_hook || true; fi
    set_status off
    echo "restored"
    ;;
  status)
    count=0
    for t in $ALL_TARGETS; do
      if is_mounted "$t"; then
        count=$((count + 1))
        echo "mount:$t"
      fi
    done
    echo "count:$count"
    ;;
  *)
    echo "Unknown command: $cmd" >&2
    exit 2
    ;;
esac
