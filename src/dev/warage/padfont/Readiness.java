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
    if (ITEM_ROOT.equals(item)) return "임시 루팅 (su)";
    if (ITEM_STORAGE.equals(item)) return "마운트 · 폴더 쓰기";
    if (ITEM_FONT.equals(item)) return "적용 폰트 · 백업";
    if (ITEM_SELINUX.equals(item)) return "SELinux";
    return item == null ? "" : item;
  }

  /** Display name of the saved (backup) font: "name · 범위", or a generic label when unnamed. */
  public static String savedLabel(FontRepository.Status s) {
    if (s == null) return "저장된 폰트";
    String name = s.savedName == null ? "" : s.savedName.trim();
    if (name.isEmpty()) name = "저장된 폰트";
    return name + " · " + FontInspector.scopeLabel(s.savedScope);
  }

  public static Check evaluate(String item, FontRepository.Status s, boolean checking) {
    String label = label(item);
    if (checking) {
      return new Check(item, label, Level.CHECKING, "확인 중…", "다시 확인하는 중…");
    }
    if (ITEM_ROOT.equals(item)) return rootCheck(s, label);
    if (ITEM_STORAGE.equals(item)) return storageCheck(s, label);
    if (ITEM_FONT.equals(item)) return fontCheck(s, label);
    if (ITEM_SELINUX.equals(item)) return selinuxCheck(s, label);
    return new Check(item, label, Level.UNKNOWN, "확인 불가", "알 수 없는 확인 항목이에요.");
  }

  private static Check rootCheck(FontRepository.Status s, String label) {
    if (s == null) return pending(ITEM_ROOT, label);
    if (s.rootOk) return new Check(ITEM_ROOT, label, Level.OK, "연결됨", "uid 0 · KernelSU 권한 허용됨");
    return new Check(
        ITEM_ROOT, label, Level.FAIL, "권한 필요", "su 응답 없음 · Shark-en 임시 루팅 필요");
  }

  private static Check storageCheck(FontRepository.Status s, String label) {
    if (s == null) return pending(ITEM_STORAGE, label);
    if (!s.rootOk) return unknown(ITEM_STORAGE, label, "su 권한이 있어야 확인할 수 있어요");
    if (!s.storageKnown) return unknown(ITEM_STORAGE, label, "항목을 눌러 다시 확인하세요");
    if (!s.nsenterOk) {
      return new Check(
          ITEM_STORAGE, label, Level.FAIL, "nsenter 없음", "/system/bin/nsenter가 없어 마운트 불가");
    }
    if (!s.storageWritable) {
      return new Check(ITEM_STORAGE, label, Level.FAIL, "쓰기 불가", "/data/adb 폴더에 쓸 수 없어요");
    }
    return new Check(
        ITEM_STORAGE, label, Level.OK, "가능", "nsenter 있음 · /data/adb 쓰기 가능");
  }

  private static Check fontCheck(FontRepository.Status s, String label) {
    if (s == null) return pending(ITEM_FONT, label);
    if (!s.rootOk) return unknown(ITEM_FONT, label, "su 권한이 있어야 확인할 수 있어요");
    String saved = savedLabel(s);
    if (s.mounted() && s.hasSavedFont) {
      return new Check(
          ITEM_FONT, label, Level.OK, "적용 중", s.mountedCount + "개 마운트 · 백업 " + saved);
    }
    if (s.mounted()) {
      return new Check(
          ITEM_FONT, label, Level.WARN, "백업 없음", s.mountedCount + "개 마운트 · 저장된 폰트 없음");
    }
    if (s.hasSavedFont) {
      return new Check(ITEM_FONT, label, Level.WARN, "재적용 필요", "백업 " + saved + " · 마운트 없음");
    }
    return new Check(ITEM_FONT, label, Level.NEUTRAL, "순정", "임시 마운트 없음 · 저장된 폰트 없음");
  }

  private static Check selinuxCheck(FontRepository.Status s, String label) {
    if (s == null) return pending(ITEM_SELINUX, label);
    String v = s.selinux == null ? "" : s.selinux;
    if ("Enforcing".equals(v)) {
      return new Check(ITEM_SELINUX, label, Level.OK, "Enforcing", "강제 모드 · chcon 후 마운트");
    }
    if ("Permissive".equals(v)) {
      return new Check(ITEM_SELINUX, label, Level.WARN, "Permissive", "관대 모드 · Enforcing 권장");
    }
    if ("Disabled".equals(v)) {
      return new Check(ITEM_SELINUX, label, Level.WARN, "Disabled", "SELinux 꺼짐 · 설정 확인 필요");
    }
    return unknown(ITEM_SELINUX, label, "getenforce 결과를 읽지 못했어요");
  }

  private static Check pending(String item, String label) {
    return new Check(item, label, Level.UNKNOWN, "확인 중…", "상태를 불러오는 중…");
  }

  private static Check unknown(String item, String label, String detail) {
    return new Check(item, label, Level.UNKNOWN, "확인 불가", detail);
  }

  /** Counts OK items and decides whether the app is ready to apply a font. */
  public static Summary overall(FontRepository.Status s, boolean loading) {
    int total = ITEMS.length;
    if (s == null) {
      return new Summary(Level.UNKNOWN, "확인 중…", "준비 상태를 확인하는 중…", 0, total, false);
    }
    int passed = 0;
    for (String item : ITEMS) {
      if (evaluate(item, s, false).passed()) passed++;
    }
    boolean ready = s.rootOk && s.storageKnown && s.nsenterOk && s.storageWritable;
    if (ready) {
      String detail =
          loading
              ? "다시 확인하는 중… (" + passed + "/" + total + " 통과)"
              : passed + "/" + total + " 항목 통과 · 폰트를 골라 적용할 수 있어요";
      return new Summary(Level.OK, passed + "/" + total + " 준비됨", detail, passed, total, true);
    }
    String badge = passed + "/" + total + " · 조치 필요";
    if (!s.rootOk) {
      return new Summary(
          Level.FAIL, badge, "임시 루팅(su)이 필요해요 · Shark-en + KernelSU", passed, total, false);
    }
    if (!s.storageKnown) {
      return new Summary(
          Level.WARN, badge, "항목을 눌러 마운트 · 폴더 쓰기를 확인하세요", passed, total, false);
    }
    if (!s.nsenterOk) {
      return new Summary(Level.FAIL, badge, "nsenter가 없어 임시 마운트를 할 수 없어요", passed, total, false);
    }
    return new Summary(
        Level.WARN, badge, "/data/adb 폴더에 쓸 수 없어요 · 저장 공간 확인", passed, total, false);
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
            ITEM_ROOT, Level.OK, "임시 루팅 (su) 정상", "uid 0 확인. 바로 폰트를 적용할 수 있어요.");
      }
      return new Callout(
          ITEM_ROOT,
          Level.FAIL,
          "임시 루팅이 필요해요",
          nonEmpty(
              s.rootError,
              "Shark-en v2.6.1로 임시 루팅(KernelSU v3.3.1)한 뒤 KernelSU 알림에서 PadFont의 su 요청을 허용하세요."));
    }
    if (ITEM_STORAGE.equals(item)) {
      if (!s.rootOk) {
        return new Callout(
            ITEM_STORAGE,
            Level.WARN,
            "마운트 · 폴더 쓰기 확인 불가",
            "su 권한이 있어야 확인할 수 있어요. Shark-en으로 임시 루팅 후 KernelSU에서 PadFont를 허용하세요.");
      }
      if (!s.storageKnown) {
        return new Callout(
            ITEM_STORAGE,
            Level.UNKNOWN,
            "마운트 · 폴더 쓰기 미확인",
            "항목을 눌러 nsenter와 /data/adb 쓰기 가능 여부를 확인하세요.");
      }
      if (!s.nsenterOk) {
        return new Callout(
            ITEM_STORAGE,
            Level.FAIL,
            "nsenter를 찾지 못했어요",
            "/system/bin/nsenter가 없어 임시 마운트를 적용할 수 없습니다.");
      }
      if (!s.storageWritable) {
        return new Callout(
            ITEM_STORAGE,
            Level.FAIL,
            "폴더에 쓸 수 없어요",
            "/data/adb/padfont 폴더에 쓰기 권한이 없어요. 저장 공간과 루트 권한을 확인하세요.");
      }
      return new Callout(
          ITEM_STORAGE,
          Level.OK,
          "마운트 · 폴더 쓰기 가능",
          "nsenter로 PID 1 마운트 네임스페이스에 접근할 수 있고 /data/adb/padfont에 쓸 수 있어요.");
    }
    if (ITEM_FONT.equals(item)) {
      if (!s.rootOk) {
        return new Callout(
            ITEM_FONT,
            Level.WARN,
            "적용 폰트 · 백업 확인 불가",
            "su 권한이 있어야 마운트와 백업 상태를 읽을 수 있어요. Shark-en으로 임시 루팅 후 다시 확인하세요.");
      }
      String saved = savedLabel(s);
      if (s.mounted() && s.hasSavedFont) {
        return new Callout(
            ITEM_FONT,
            Level.OK,
            "적용 폰트 · 백업 정상",
            s.mountedCount
                + "개 파일이 임시 마운트 중이고 백업("
                + saved
                + ")이 있어요. 소프트 리부팅하면 반영됩니다.");
      }
      if (s.mounted()) {
        return new Callout(
            ITEM_FONT,
            Level.WARN,
            "백업이 없어요",
            s.mountedCount
                + "개 파일이 마운트되어 있지만 저장된 폰트 사본이 없어 재적용·복구를 할 수 없어요. 폰트를 다시 적용해 주세요.");
      }
      if (s.hasSavedFont) {
        return new Callout(
            ITEM_FONT,
            Level.WARN,
            "저장된 폰트가 아직 마운트되지 않았어요",
            "백업(" + saved + ")이 있어요. [저장된 폰트 재적용]으로 다시 마운트할 수 있어요.");
      }
      return new Callout(
          ITEM_FONT,
          Level.NEUTRAL,
          "아직 적용한 폰트가 없어요",
          "폰트를 고르고 [폰트 적용]을 누르면 여기에 현재 마운트와 백업 상태가 표시돼요.");
    }
    // SELinux
    String v = s.selinux == null ? "" : s.selinux;
    if ("Enforcing".equals(v)) {
      return new Callout(
          ITEM_SELINUX,
          Level.OK,
          "SELinux Enforcing (정상)",
          "font.sh가 system_file 컨텍스트로 chcon한 뒤 마운트하므로 Enforcing에서도 동작해요.");
    }
    if ("Permissive".equals(v)) {
      return new Callout(
          ITEM_SELINUX,
          Level.WARN,
          "SELinux가 Permissive예요",
          "임시 마운트는 동작하지만 보안상 Enforcing 상태에서 쓰는 것을 권장해요.");
    }
    if ("Disabled".equals(v)) {
      return new Callout(
          ITEM_SELINUX,
          Level.WARN,
          "SELinux가 꺼져 있어요",
          "SELinux가 Disabled 상태예요. 임시 마운트는 동작하지만 기기 설정을 확인해 주세요.");
    }
    return new Callout(
        ITEM_SELINUX,
        Level.UNKNOWN,
        "SELinux 상태를 확인하지 못했어요",
        "getenforce 결과를 읽지 못했어요. 임시 루팅과 무관하게 폰트 적용은 계속 진행할 수 있어요.");
  }

  private static String nonEmpty(String value, String fallback) {
    if (value != null && !value.trim().isEmpty()) return value;
    return fallback;
  }
}
