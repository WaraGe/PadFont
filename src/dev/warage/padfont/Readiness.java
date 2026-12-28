// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java readiness checklist model (no Android dependencies, desktop-testable).
package dev.warage.padfont;

/**
 * Turns a {@link FontRepository.Status} snapshot into the four readiness checklist items shown at
 * the top of the screen. Each item can be re-checked on its own: tapping a row runs the focused
 * probe in {@link FontRepository#check(String, FontRepository.Status)} and the result is rendered
 * from the same mapping below, so the checklist row, the summary badge and the result callout can
 * never disagree with each other.
 */
public final class Readiness {
  private Readiness() {}

  public static final String ITEM_ROOT = "root";
  public static final String ITEM_STORAGE = "storage";
  public static final String ITEM_FONT = "font";
  public static final String ITEM_SELINUX = "selinux";

  /** Display order of the checklist rows. */
  public static final String[] ITEMS = {ITEM_ROOT, ITEM_STORAGE, ITEM_FONT, ITEM_SELINUX};

  // ---- v1.2.5: backup / restore-status rows linked to the same Status snapshot (issue #1) ----
  /** Saved pre-apply copy (custom.ttf + mounts.list) exists under /data/adb/padfont. */
  public static final String RECOVERY_BACKUP = "recovery_backup";
  /** Post-apply check: live mounts vs the last font.sh status record (active/off/error). */
  public static final String RECOVERY_RESTORE = "recovery_restore";
  /** post-fs-data boot hook that re-applies the saved font after a rooted reboot. */
  public static final String RECOVERY_HOOK = "recovery_hook";
  /** v1.2.6: time of the last apply / restore recorded in /data/adb/padfont/status. */
  public static final String RECOVERY_LAST = "recovery_last";

  /** Display order of the read-only recovery rows shown under the checklist. */
  public static final String[] RECOVERY_ITEMS = {
    RECOVERY_BACKUP, RECOVERY_RESTORE, RECOVERY_HOOK, RECOVERY_LAST
  };

  public enum Level {
    /** Passed; green pill. */
    OK,
    /** Normal neutral state with nothing to fix (e.g. stock fonts); gray pill. */
    NEUTRAL,
    /** Attention recommended; amber pill. */
    WARN,
    /** Blocking problem; red pill. */
    FAIL,
    /** Not verified or not verifiable; gray pill. */
    UNKNOWN,
    /** Re-check in flight; gray pill with "확인 중…". */
    CHECKING
  }

  /** One checklist row: label, status dot colour (from level), pill text and short helper line. */
  public static final class Check {
    public final String item;
    public final String label;
    public final Level level;
    public final String pill;
    public final String detail;

    public Check(String item, String label, Level level, String pill, String detail) {
      this.item = item;
      this.label = label;
      this.level = level;
      this.pill = pill;
      this.detail = detail;
    }

    public boolean passed() {
      return level == Level.OK;
    }
  }

  /** Top-of-card summary: "N/M 준비됨" when all blocking items pass, otherwise "N/M · 조치 필요". */
  public static final class Summary {
    public final Level level;
    public final String badge;
    public final String detail;
    public final int passed;
    public final int total;
    public final boolean ready;

    public Summary(Level level, String badge, String detail, int passed, int total, boolean ready) {
      this.level = level;
      this.badge = badge;
      this.detail = detail;
      this.passed = passed;
      this.total = total;
      this.ready = ready;
    }
  }

  /** Result callout shown after a single item was tapped and re-checked. */
  public static final class Callout {
    public final String item;
    public final Level level;
    public final String title;
    public final String text;

    public Callout(String item, Level level, String title, String text) {
      this.item = item;
      this.level = level;
      this.title = title;
      this.text = text;
    }
  }

  public static boolean validItem(String item) {
    if (item == null) return false;
    for (String known : ITEMS) if (known.equals(item)) return true;
    return false;
  }

  public static boolean validRecovery(String item) {
    if (item == null) return false;
    for (String known : RECOVERY_ITEMS) if (known.equals(item)) return true;
    return false;
  }

  public static String recoveryLabel(String item) {
    if (RECOVERY_BACKUP.equals(item)) return Lang.t("recovery_backup_label");
    if (RECOVERY_RESTORE.equals(item)) return Lang.t("recovery_restore_label");
    if (RECOVERY_HOOK.equals(item)) return Lang.t("recovery_hook_label");
    if (RECOVERY_LAST.equals(item)) return Lang.t("recovery_last_label");
    return item == null ? "" : item;
  }

  /**
   * Read-only recovery row built from the same {@link FontRepository.Status} as the checklist, so
   * the pre-apply backup, the post-apply verify state (mounts vs the last font.sh record, or the
   * last error) and the boot hook can never disagree with the checklist above it. Before the
   * first status read every row is "checking"; without root the saved files cannot be inspected
   * and the rows stay unverified instead of claiming stock.
   */
  public static Check recovery(String item, FontRepository.Status s) {
    String label = recoveryLabel(item);
    if (!validRecovery(item)) {
      return new Check(item, label, Level.UNKNOWN, Lang.t("pill_unavailable"), Lang.t("detail_unknown_item"));
    }
    if (s == null) {
      return new Check(
          item, label, Level.UNKNOWN, Lang.t("pill_checking"), Lang.t("detail_status_loading"));
    }
    if (!s.rootOk) {
      return new Check(
          item,
          label,
          Level.UNKNOWN,
          Lang.t("pill_unavailable"),
          Lang.t("detail_need_root_check"));
    }
    if (RECOVERY_BACKUP.equals(item)) return backupCheck(s, label);
    if (RECOVERY_RESTORE.equals(item)) return restoreCheck(s, label);
    if (RECOVERY_LAST.equals(item)) return lastActionCheck(s, label);
    return hookCheck(s, label);
  }

  private static Check backupCheck(FontRepository.Status s, String label) {
    if (s.hasSavedFont) {
      return new Check(
          RECOVERY_BACKUP,
          label,
          Level.OK,
          Lang.t("pill_backup_present"),
          Lang.f("detail_backup_present", savedLabel(s)));
    }
    return new Check(
        RECOVERY_BACKUP,
        label,
        Level.NEUTRAL,
        Lang.t("pill_backup_none"),
        Lang.t("detail_backup_none"));
  }

  private static Check restoreCheck(FontRepository.Status s, String label) {
    if (s.lastStatusError()) {
      String detail =
          s.lastStatus == null
              ? ""
              : Diagnostics.clip(s.lastStatus.substring("error:".length()).trim(), 200);
      return new Check(
          RECOVERY_RESTORE,
          label,
          Level.FAIL,
          Lang.t("pill_restore_error"),
          Lang.f("detail_restore_error", detail.isEmpty() ? "unknown" : detail));
    }
    String status = s.lastStatus == null ? "" : s.lastStatus.trim();
    if (s.mounted() && status.startsWith("active ")
        && status.equals("active " + s.mountedCount)) {
      return new Check(
          RECOVERY_RESTORE,
          label,
          Level.OK,
          Lang.t("pill_restore_ok"),
          Lang.f("detail_restore_active", s.mountedCount));
    }
    if (s.mounted()) {
      return new Check(
          RECOVERY_RESTORE,
          label,
          Level.WARN,
          Lang.t("pill_restore_unverified"),
          Lang.f("detail_restore_mismatch", s.mountedCount));
    }
    if ("off".equals(status)) {
      return new Check(
          RECOVERY_RESTORE,
          label,
          Level.NEUTRAL,
          Lang.t("pill_restore_off"),
          Lang.t("detail_restore_off"));
    }
    return new Check(
        RECOVERY_RESTORE,
        label,
        Level.UNKNOWN,
        Lang.t("pill_restore_unverified"),
        Lang.t("detail_restore_unknown"));
  }

  /**
   * v1.2.6: deep hook verification — a hook is only OK when it also carries the PadFont header
   * line and the execute permission (chmod 755 written by font.sh). A hook missing either is
   * flagged for repair even when a saved font exists.
   */
  private static Check hookCheck(FontRepository.Status s, String label) {
    if (s.bootHook && (!s.hookHeaderOk || !s.hookExec)) {
      String detail =
          !s.hookHeaderOk
              ? Lang.t("detail_hook_bad_header")
              : Lang.t("detail_hook_not_exec");
      return new Check(RECOVERY_HOOK, label, Level.WARN, Lang.t("pill_hook_check"), detail);
    }
    if (s.bootHook && s.hasSavedFont) {
      return new Check(
          RECOVERY_HOOK,
          label,
          Level.OK,
          Lang.t("pill_hook_on"),
          Lang.t("detail_hook_ok"));
    }
    if (s.bootHook) {
      return new Check(
          RECOVERY_HOOK,
          label,
          Level.WARN,
          Lang.t("pill_hook_orphan"),
          Lang.t("detail_hook_orphan"));
    }
    if (s.hasSavedFont) {
      return new Check(
          RECOVERY_HOOK,
          label,
          Level.WARN,
          Lang.t("pill_hook_missing"),
          Lang.t("detail_hook_missing"));
    }
    return new Check(
        RECOVERY_HOOK,
        label,
        Level.NEUTRAL,
        Lang.t("pill_hook_none"),
        Lang.t("detail_hook_none"));
  }

  /** Formats an epoch-millis timestamp as yyyy-MM-dd HH:mm in the device time zone. */
  public static String formatTime(long ms) {
    if (ms <= 0L) return "";
    try {
      java.text.SimpleDateFormat f =
          new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.ROOT);
      return f.format(new java.util.Date(ms));
    } catch (RuntimeException e) {
      return String.valueOf(ms);
    }
  }

  /**
   * v1.2.6: the last apply / restore time (mtime of /data/adb/padfont/status) plus what the
   * status record says: "active N" (applied N mounts), "off" (restored to stock) or an error.
   */
  private static Check lastActionCheck(FontRepository.Status s, String label) {
    long ms = s.lastStatusTimeMs;
    if (ms <= 0L) {
      if (s.lastStatus != null && !s.lastStatus.trim().isEmpty()) {
        return new Check(
            RECOVERY_LAST,
            label,
            Level.UNKNOWN,
            Lang.t("pill_last_none"),
            Lang.t("detail_last_unknown_time"));
      }
      return new Check(
          RECOVERY_LAST, label, Level.NEUTRAL, Lang.t("pill_last_none"), Lang.t("detail_last_none"));
    }
    String time = formatTime(ms);
    String status = s.lastStatus == null ? "" : s.lastStatus.trim();
    if (status.startsWith("error:")) {
      String detail = status.substring("error:".length()).trim();
      return new Check(
          RECOVERY_LAST,
          label,
          Level.FAIL,
          Lang.t("pill_last_error"),
          Lang.f("detail_last_error", time, detail.isEmpty() ? "unknown" : detail));
    }
    if (status.startsWith("active ")) {
      int n = parsePositiveInt(status.substring("active ".length()).trim());
      return new Check(
          RECOVERY_LAST,
          label,
          Level.OK,
          Lang.t("pill_last_apply"),
          n > 0 ? Lang.f("detail_last_apply", time, n) : Lang.f("detail_last_other", time, status));
    }
    if ("off".equals(status)) {
      return new Check(
          RECOVERY_LAST,
          label,
          Level.NEUTRAL,
          Lang.t("pill_last_restore"),
          Lang.f("detail_last_restore", time));
    }
    return new Check(
        RECOVERY_LAST,
        label,
        Level.UNKNOWN,
        Lang.t("pill_restore_unverified"),
        Lang.f("detail_last_other", time, status.isEmpty() ? "—" : status));
  }

  private static int parsePositiveInt(String raw) {
    if (raw == null) return -1;
    try {
      int n = Integer.parseInt(raw.trim());
      return n > 0 ? n : -1;
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  public static String label(String item) {
    if (ITEM_ROOT.equals(item)) return Lang.t("readiness_root_label");
    if (ITEM_STORAGE.equals(item)) return Lang.t("readiness_storage_label");
    if (ITEM_FONT.equals(item)) return Lang.t("readiness_font_label");
    if (ITEM_SELINUX.equals(item)) return Lang.t("readiness_selinux_label");
    return item == null ? "" : item;
  }

  /** Display name of the saved (backup) font: "name · 범위", or a generic label when unnamed. */
  public static String savedLabel(FontRepository.Status s) {
    if (s == null) return Lang.t("saved_font_fallback");
    String name = s.savedName == null ? "" : Diagnostics.clip(s.savedName.trim(), 80);
    if (name.isEmpty()) name = Lang.t("saved_font_fallback");
    return Lang.f("saved_label_format", name, FontInspector.scopeLabel(s.savedScope));
  }

  public static Check evaluate(String item, FontRepository.Status s, boolean checking) {
    String label = label(item);
    if (checking) {
      return new Check(
          item,
          label,
          Level.CHECKING,
          Lang.t("pill_checking"),
          Lang.t("detail_checking"));
    }
    if (ITEM_ROOT.equals(item)) return rootCheck(s, label);
    if (ITEM_STORAGE.equals(item)) return storageCheck(s, label);
    if (ITEM_FONT.equals(item)) return fontCheck(s, label);
    if (ITEM_SELINUX.equals(item)) return selinuxCheck(s, label);
    return new Check(
        item, label, Level.UNKNOWN, Lang.t("pill_unavailable"), Lang.t("detail_unknown_item"));
  }

  private static Check rootCheck(FontRepository.Status s, String label) {
    if (s == null) return pending(ITEM_ROOT, label);
    if (s.rootOk) {
      return new Check(
          ITEM_ROOT, label, Level.OK, Lang.t("pill_connected"), Lang.t("detail_root_ok"));
    }
    return new Check(
        ITEM_ROOT,
        label,
        Level.FAIL,
        Lang.t("pill_need_root"),
        Lang.t("detail_root_fail"));
  }

  private static Check storageCheck(FontRepository.Status s, String label) {
    if (s == null) return pending(ITEM_STORAGE, label);
    if (!s.rootOk) return unknown(ITEM_STORAGE, label, Lang.t("detail_need_root_check"));
    if (!s.storageKnown) return unknown(ITEM_STORAGE, label, Lang.t("detail_tap_to_check"));
    if (!s.nsenterOk) {
      return new Check(
          ITEM_STORAGE,
          label,
          Level.FAIL,
          Lang.t("pill_no_nsenter"),
          Lang.t("detail_no_nsenter"));
    }
    if (!s.storageWritable) {
      return new Check(
          ITEM_STORAGE,
          label,
          Level.FAIL,
          Lang.t("pill_not_writable"),
          Lang.t("detail_not_writable"));
    }
    return new Check(
        ITEM_STORAGE, label, Level.OK, Lang.t("pill_storage_ok"), Lang.t("detail_storage_ok"));
  }

  private static Check fontCheck(FontRepository.Status s, String label) {
    if (s == null) return pending(ITEM_FONT, label);
    if (!s.rootOk) return unknown(ITEM_FONT, label, Lang.t("detail_need_root_check"));
    String saved = savedLabel(s);
    if (s.mounted() && s.hasSavedFont) {
      return new Check(
          ITEM_FONT,
          label,
          Level.OK,
          Lang.t("pill_applied"),
          Lang.f("detail_font_applied", s.mountedCount, saved));
    }
    if (s.mounted()) {
      return new Check(
          ITEM_FONT,
          label,
          Level.WARN,
          Lang.t("pill_no_backup"),
          Lang.f("detail_font_no_backup", s.mountedCount));
    }
    if (s.hasSavedFont) {
      return new Check(
          ITEM_FONT,
          label,
          Level.WARN,
          Lang.t("pill_reapply_needed"),
          Lang.f("detail_font_reapply_needed", saved));
    }
    return new Check(
        ITEM_FONT,
        label,
        Level.NEUTRAL,
        Lang.t("pill_stock"),
        Lang.t("detail_font_stock"));
  }

  private static Check selinuxCheck(FontRepository.Status s, String label) {
    if (s == null) return pending(ITEM_SELINUX, label);
    String v = s.selinux == null ? "" : s.selinux;
    if ("Enforcing".equals(v)) {
      return new Check(
          ITEM_SELINUX,
          label,
          Level.OK,
          "Enforcing",
          Lang.t("detail_selinux_enforcing"));
    }
    if ("Permissive".equals(v)) {
      return new Check(
          ITEM_SELINUX,
          label,
          Level.WARN,
          "Permissive",
          Lang.t("detail_selinux_permissive"));
    }
    if ("Disabled".equals(v)) {
      return new Check(
          ITEM_SELINUX,
          label,
          Level.WARN,
          "Disabled",
          Lang.t("detail_selinux_disabled"));
    }
    return unknown(ITEM_SELINUX, label, Lang.t("detail_selinux_unknown"));
  }

  private static Check pending(String item, String label) {
    return new Check(
        item, label, Level.UNKNOWN, Lang.t("pill_checking"), Lang.t("detail_status_loading"));
  }

  private static Check unknown(String item, String label, String detail) {
    return new Check(item, label, Level.UNKNOWN, Lang.t("pill_unavailable"), detail);
  }

  /** Counts OK items and decides whether the app is ready to apply a font. */
  public static Summary overall(FontRepository.Status s, boolean loading) {
    int total = ITEMS.length;
    if (s == null) {
      return new Summary(
          Level.UNKNOWN,
          Lang.t("summary_checking"),
          Lang.t("summary_checking_detail"),
          0,
          total,
          false);
    }
    int passed = 0;
    for (String item : ITEMS) {
      if (evaluate(item, s, false).passed()) passed++;
    }
    boolean ready = s.rootOk && s.storageKnown && s.nsenterOk && s.storageWritable;
    if (ready) {
      String detail =
          loading
              ? Lang.f("summary_loading_detail", passed, total)
              : Lang.f("summary_ready_detail", passed, total);
      return new Summary(
          Level.OK, Lang.f("summary_ready_badge", passed, total), detail, passed, total, true);
    }
    String badge = Lang.f("summary_action_badge", passed, total);
    if (!s.rootOk) {
      return new Summary(
          Level.FAIL, badge, Lang.t("summary_need_root"), passed, total, false);
    }
    if (!s.storageKnown) {
      return new Summary(
          Level.WARN, badge, Lang.t("summary_check_storage"), passed, total, false);
    }
    if (!s.nsenterOk) {
      return new Summary(
          Level.FAIL, badge, Lang.t("summary_no_nsenter"), passed, total, false);
    }
    return new Summary(
        Level.WARN, badge, Lang.t("summary_not_writable"), passed, total, false);
  }

  /**
   * One-line callout for a tapped checklist item: the pass reason, or the failure reason with the
   * next action (Shark-en / KernelSU, reapply, etc.). Returns null before the first status read.
   */
  public static Callout callout(String item, FontRepository.Status s) {
    if (s == null || !validItem(item)) return null;
    if (ITEM_ROOT.equals(item)) {
      if (s.rootOk) {
        return new Callout(
            ITEM_ROOT,
            Level.OK,
            Lang.t("callout_root_ok_title"),
            Lang.t("callout_root_ok_text"));
      }
      return new Callout(
          ITEM_ROOT,
          Level.FAIL,
          Lang.t("callout_root_need_title"),
          nonEmpty(s.rootError, Lang.t("callout_root_need_fallback")));
    }
    if (ITEM_STORAGE.equals(item)) {
      if (!s.rootOk) {
        return new Callout(
            ITEM_STORAGE,
            Level.WARN,
            Lang.t("callout_storage_noroot_title"),
            Lang.t("callout_storage_noroot_text"));
      }
      if (!s.storageKnown) {
        return new Callout(
            ITEM_STORAGE,
            Level.UNKNOWN,
            Lang.t("callout_storage_unknown_title"),
            Lang.t("callout_storage_unknown_text"));
      }
      if (!s.nsenterOk) {
        return new Callout(
            ITEM_STORAGE,
            Level.FAIL,
            Lang.t("callout_nsenter_missing_title"),
            Lang.t("callout_nsenter_missing_text"));
      }
      if (!s.storageWritable) {
        return new Callout(
            ITEM_STORAGE,
            Level.FAIL,
            Lang.t("callout_folder_unwritable_title"),
            Lang.t("callout_folder_unwritable_text"));
      }
      return new Callout(
          ITEM_STORAGE,
          Level.OK,
          Lang.t("callout_storage_ok_title"),
          Lang.t("callout_storage_ok_text"));
    }
    if (ITEM_FONT.equals(item)) {
      if (!s.rootOk) {
        return new Callout(
            ITEM_FONT,
            Level.WARN,
            Lang.t("callout_font_noroot_title"),
            Lang.t("callout_font_noroot_text"));
      }
      String saved = savedLabel(s);
      if (s.mounted() && s.hasSavedFont) {
        return new Callout(
            ITEM_FONT,
            Level.OK,
            Lang.t("callout_font_ok_title"),
            Lang.f("callout_font_ok_text", s.mountedCount, saved));
      }
      if (s.mounted()) {
        return new Callout(
            ITEM_FONT,
            Level.WARN,
            Lang.t("callout_font_nobackup_title"),
            Lang.f("callout_font_nobackup_text", s.mountedCount));
      }
      if (s.hasSavedFont) {
        return new Callout(
            ITEM_FONT,
            Level.WARN,
            Lang.t("callout_font_unmounted_title"),
            Lang.f("callout_font_unmounted_text", saved));
      }
      return new Callout(
          ITEM_FONT,
          Level.NEUTRAL,
          Lang.t("callout_font_stock_title"),
          Lang.t("callout_font_stock_text"));
    }
    // SELinux
    String v = s.selinux == null ? "" : s.selinux;
    if ("Enforcing".equals(v)) {
      return new Callout(
          ITEM_SELINUX,
          Level.OK,
          Lang.t("callout_selinux_enforcing_title"),
          Lang.t("callout_selinux_enforcing_text"));
    }
    if ("Permissive".equals(v)) {
      return new Callout(
          ITEM_SELINUX,
          Level.WARN,
          Lang.t("callout_selinux_permissive_title"),
          Lang.t("callout_selinux_permissive_text"));
    }
    if ("Disabled".equals(v)) {
      return new Callout(
          ITEM_SELINUX,
          Level.WARN,
          Lang.t("callout_selinux_disabled_title"),
          Lang.t("callout_selinux_disabled_text"));
    }
    return new Callout(
        ITEM_SELINUX,
        Level.UNKNOWN,
        Lang.t("callout_selinux_unknown_title"),
        Lang.t("callout_selinux_unknown_text"));
  }

  private static String nonEmpty(String value, String fallback) {
    if (value != null && !value.trim().isEmpty()) return value;
    return fallback;
  }

  // ---------------------------------------------------------------- v1.2.7 hero

  /**
   * v1.2.7 hero headline on the pure #FFFFFF/#000000 canvas: the picked font name while a font
   * is selected for preview, otherwise the current font state (applied / re-apply needed / stock
   * / root needed / checking). Pure Java so the desktop JVM tests cover every branch.
   */
  public static String heroTitle(FontRepository.Status s, String pickedName, boolean loading) {
    if (pickedName != null && !pickedName.trim().isEmpty()) return pickedName.trim();
    if (s == null) return Lang.t(loading ? "status_loading" : "hero_checking");
    if (!s.rootOk) return Lang.t("hero_need_root");
    if (s.mounted() && s.hasSavedFont) return Lang.t("hero_applied");
    if (s.mounted()) return Lang.t("hero_applied_nobackup");
    if (s.hasSavedFont) return Lang.t("hero_reapply");
    return Lang.t("hero_stock");
  }

  /**
   * v1.2.7 hero summary line: the picked font's family name (or the preview caption) while a font
   * is selected, otherwise the readiness summary detail from {@link #overall}.
   */
  public static String heroSummary(
      FontRepository.Status s, String pickedName, String pickedFamily, boolean loading) {
    if (pickedName != null && !pickedName.trim().isEmpty()) {
      String family = pickedFamily == null ? "" : pickedFamily.trim();
      return family.isEmpty()
          ? Lang.t("hero_picked_summary")
          : Lang.f("hero_picked_family", family);
    }
    return overall(s, loading).detail;
  }
}
