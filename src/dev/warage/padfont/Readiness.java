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
    String name = s.savedName == null ? "" : s.savedName.trim();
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
}
