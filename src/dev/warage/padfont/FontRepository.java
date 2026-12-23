// SPDX-License-Identifier: GPL-3.0-only
// PadFont — staging and apply logic derived from wolfdate25/ember SystemFontRepository.java
// (GPL-3.0-only). See THIRD_PARTY_NOTICES.md.
package dev.warage.padfont;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages temporary-root-safe system font bind mounts on ColorOS 17 (OPD2515).
 *
 * <p>Never modifies /system or /system_ext. Staged font and patched XML files live under {@code
 * /data/adb/padfont/} (separate from Ember's /data/adb/oppopilot/) and are bind-mounted via {@code
 * font.sh}; a cold reboot always returns the device to stock fonts.
 */
public final class FontRepository {
  public static final String DIR = "/data/adb/padfont";
  public static final String FONT_FILE = DIR + "/custom.ttf";
  public static final String LIST_FILE = DIR + "/mounts.list";
  public static final String META_FILE = DIR + "/meta";
  public static final String STATUS_FILE = DIR + "/status";
  public static final String HOOK_FILE = "/data/adb/post-fs-data.d/padfont.sh";

  public static final String[] XML_TARGETS = {
    "/system/etc/font_fallback.xml",
    "/system/etc/fonts.xml",
    "/system_ext/etc/fonts_base.xml",
    "/system_ext/etc/fonts_ule.xml",
  };

  /**
   * Ember's tested Latin targets first. OPSans-En-Regular.ttf and SysFont-Regular.ttf (ColorOS 17
   * English/number fonts seen in LiquidFont) are optional: font.sh only mounts targets that exist
   * on the device.
   */
  public static final String[] LATIN_TARGETS = {
    "/system/fonts/Roboto-Regular.ttf",
    "/system/fonts/RobotoStatic-Regular.ttf",
    "/system/fonts/SysSans-En-Regular.ttf",
    "/system/fonts/OPSans-En-Regular.ttf",
    "/system/fonts/SysFont-Regular.ttf",
  };

  public static final String KOREAN_ONLY_FONT_TARGET = "/system/fonts/OplusOSUI-XThin.ttf";

  public static final String[] ALL_FONT_TARGETS = {
    "/system/fonts/Roboto-Regular.ttf",
    "/system/fonts/RobotoStatic-Regular.ttf",
    "/system/fonts/SysSans-En-Regular.ttf",
    "/system/fonts/OplusOSUI-XThin.ttf",
    "/system/fonts/OPSans-En-Regular.ttf",
    "/system/fonts/SysFont-Regular.ttf",
  };

  private final RootRunner root;

  public FontRepository(RootRunner root) {
    this.root = root;
  }

  public static final class Status {
    public boolean rootOk;
    public String rootError = "";
    public boolean nsenterOk;
    public int mountedCount;
    public List<String> mountedTargets = Collections.emptyList();
    public boolean hasSavedFont;
    public String savedName = "";
    public String savedScope = FontInspector.SCOPE_ALL;
    public String savedSummary = "";
    public String lastStatus = "";

    public boolean mounted() {
      return mountedCount > 0;
    }

    public boolean lastStatusError() {
      return lastStatus != null && lastStatus.startsWith("error:");
    }
  }

  public static final class ApplyResult {
    public final boolean ok;
    public final String message;
    public final int mounts;

    public ApplyResult(boolean ok, String message, int mounts) {
      this.ok = ok;
      this.message = message;
      this.mounts = mounts;
    }
  }

  /** Reads root availability, active mounts and saved-font metadata in one su call. */
  public Status read() {
    Status s = new Status();
    StringBuilder script = new StringBuilder();
    script.append("echo @@uid\nid -u 2>/dev/null || echo none\n");
    script.append("echo @@nsenter\n[ -x /system/bin/nsenter ] && echo yes || echo no\n");
    script.append("echo @@mounts\nfor t in");
    for (String t : ALL_FONT_TARGETS) script.append(' ').append(t);
    for (String t : XML_TARGETS) script.append(' ').append(t);
    script.append("; do grep -q \" $t \" /proc/1/mounts 2>/dev/null && echo \"$t\" || true; done\n");
    script.append("echo @@saved\nif [ -s ")
        .append(FONT_FILE)
        .append(" ] && [ -f ")
        .append(LIST_FILE)
        .append(" ]; then echo yes; else echo no; fi\n");
    script.append("echo @@meta\n[ -f ")
        .append(META_FILE)
        .append(" ] && cat ")
        .append(META_FILE)
        .append(" || true\n");
    script.append("echo @@status\n[ -f ")
        .append(STATUS_FILE)
        .append(" ] && cat ")
        .append(STATUS_FILE)
        .append(" || true\n");
    script.append("echo @@end\n");

    RootRunner.Result r = root.su(script.toString(), 25);
    if (!r.launched) {
      s.rootOk = false;
      s.rootError = "su 명령을 실행할 수 없어요. Shark-en으로 임시 루팅(KernelSU v3.3.1) 후 다시 시도하세요.";
      return s;
    }
    if (r.timedOut) {
      s.rootOk = false;
      s.rootError = "su 응답 시간이 초과됐어요. KernelSU 알림에서 PadFont의 su 요청을 허용했는지 확인하세요.";
      return s;
    }
    Map<String, List<String>> sec = sections(r.stdout);
    String uid = first(sec, "uid", "");
    if (r.exitCode != 0 || !"0".equals(uid)) {
      s.rootOk = false;
      s.rootError =
          "su 권한이 거부되었거나 임시 루팅이 꺼져 있어요. Shark-en으로 임시 루팅 후 KernelSU에서 PadFont를 허용하세요.";
      return s;
    }
    s.rootOk = true;
    s.nsenterOk = "yes".equals(first(sec, "nsenter", "no"));
    List<String> mounts = new ArrayList<>(sec.getOrDefault("mounts", Collections.emptyList()));
    s.mountedTargets = mounts;
    s.mountedCount = mounts.size();
    s.hasSavedFont = "yes".equals(first(sec, "saved", "no"));
    for (String line : sec.getOrDefault("meta", Collections.emptyList())) {
      int eq = line.indexOf('=');
      if (eq <= 0) continue;
      String k = line.substring(0, eq).trim();
      String v = line.substring(eq + 1).trim();
      if ("name".equals(k)) s.savedName = v;
      else if ("scope".equals(k) && FontInspector.validScope(v)) s.savedScope = v;
      else if ("summary".equals(k)) s.savedSummary = v;
    }
    s.lastStatus = first(sec, "status", "");
    return s;
  }

  /**
   * Validates the chosen font file against {@code scope}, stages the font and patched stock XMLs
   * under {@code /data/adb/padfont}, and runs {@code font.sh apply}.
   */
  public ApplyResult apply(
      File localFont, String displayName, FontInspector.Info info, String scope, String fontShAsset) {
    FontInspector.checkCompatibility(info, scope);
    if (localFont == null || !localFont.isFile()) {
      return new ApplyResult(false, "폰트 파일을 찾을 수 없어요. 파일을 다시 선택해 주세요.", 0);
    }
    String cleanName = sanitizeDisplayName(displayName);

    // 1. Deploy font.sh, remove earlier bind mounts so stock XMLs are read cleanly, copy the font.
    StringBuilder prep = new StringBuilder();
    prep.append("mkdir -p ").append(DIR).append("/xml || exit 11\n");
    prep.append("chmod 700 ").append(DIR).append(" || exit 11\n");
    prep.append(writeHereDoc(DIR + "/font.sh", fontShAsset));
    prep.append("chmod 700 ").append(DIR).append("/font.sh || exit 12\n");
    prep.append("sh ").append(DIR).append("/font.sh restore >/dev/null 2>&1 || true\n");
    prep.append("cp ")
        .append(RootRunner.q(localFont.getAbsolutePath()))
        .append(' ')
        .append(DIR)
        .append("/custom.ttf.new || exit 13\n");
    prep.append("chmod 644 ").append(DIR).append("/custom.ttf.new || exit 14\n");
    prep.append("mv -f ")
        .append(DIR)
        .append("/custom.ttf.new ")
        .append(DIR)
        .append("/custom.ttf || exit 15\n");
    for (String xmlPath : XML_TARGETS) {
      String key = baseName(xmlPath);
      prep.append("if /system/bin/nsenter -t 1 -m -- test -f ")
          .append(xmlPath)
          .append("; then echo '@@xml:")
          .append(key)
          .append("'; /system/bin/nsenter -t 1 -m -- cat ")
          .append(xmlPath)
          .append("; echo ''; echo '@@end'; fi\n");
    }
    RootRunner.Result prepRes = root.su(prep.toString(), 60);
    if (!prepRes.ok()) {
      return new ApplyResult(false, "준비 단계 실패: " + prepRes.failureDetail(), 0);
    }

    // 2. Patch each present stock XML in Java and build mounts.list.
    Map<String, String> stockXmls = parseXmlDump(prepRes.stdout);
    String koreanFile =
        FontInspector.SCOPE_KOREAN.equals(scope) ? "OplusOSUI-XThin.ttf" : "SysSans-En-Regular.ttf";
    LinkedHashMap<String, String> staged = new LinkedHashMap<>(); // key -> patched xml
    LinkedHashMap<String, String> stagedPaths = new LinkedHashMap<>(); // key -> target path
    for (String xmlPath : XML_TARGETS) {
      String key = baseName(xmlPath);
      String raw = stockXmls.get(key);
      if (raw == null || raw.trim().isEmpty()) continue;
      boolean isFallback = xmlPath.endsWith("font_fallback.xml");
      String patched;
      try {
        patched =
            FontInspector.patchFontXml(
                raw, scope, koreanFile, isFallback, info.hasWghtAxis, info.hasItalAxis);
      } catch (RuntimeException e) {
        String msg = e.getMessage() == null ? e.toString() : e.getMessage();
        return new ApplyResult(false, "폰트 XML 패치 실패 (" + key + "): " + msg, 0);
      }
      staged.put(key, patched);
      stagedPaths.put(key, xmlPath);
    }
    if (staged.isEmpty()) {
      return new ApplyResult(
          false,
          "기기에서 ColorOS 폰트 XML을 읽지 못했어요. 임시 루팅과 nsenter 상태를 확인해 주세요.",
          0);
    }

    StringBuilder mountsList = new StringBuilder();
    if (FontInspector.SCOPE_KOREAN.equals(scope)) {
      mountsList.append(DIR).append("/custom.ttf|").append(KOREAN_ONLY_FONT_TARGET).append('\n');
    } else {
      for (String target : LATIN_TARGETS) {
        mountsList.append(DIR).append("/custom.ttf|").append(target).append('\n');
      }
    }
    for (String key : staged.keySet()) {
      mountsList.append(DIR).append("/xml/").append(key).append('|').append(stagedPaths.get(key)).append('\n');
    }

    // 3. Stage each patched XML in its own su call so no single command-line argument can get
    //    near the kernel's 128KB per-argument limit.
    int idx = 0;
    for (Map.Entry<String, String> e : staged.entrySet()) {
      String key = e.getKey();
      String path = DIR + "/xml/" + key;
      String script =
          writeHereDoc(path + ".new", e.getValue())
              + "chmod 644 "
              + path
              + ".new || exit 21\n"
              + "mv -f "
              + path
              + ".new "
              + path
              + " || exit 22\n"
              + "chmod 644 "
              + path
              + " || exit 23\n";
      RootRunner.Result rr = root.su(script, 30);
      if (!rr.ok()) {
        return new ApplyResult(false, "XML 준비 실패 (" + key + "): " + rr.failureDetail(), 0);
      }
      idx++;
    }

    // 4. Write mounts.list + meta, then run font.sh apply.
    String meta =
        "name=" + cleanName + "\nscope=" + scope + "\nsummary=" + info.summary() + "\n";
    StringBuilder stage = new StringBuilder();
    stage.append(writeHereDoc(DIR + "/mounts.list.new", mountsList.toString()));
    stage.append("mv -f ")
        .append(DIR)
        .append("/mounts.list.new ")
        .append(DIR)
        .append("/mounts.list || exit 31\n");
    stage.append(writeHereDoc(DIR + "/meta.new", meta));
    stage.append("mv -f ")
        .append(DIR)
        .append("/meta.new ")
        .append(DIR)
        .append("/meta || exit 32\n");
    stage.append("chmod 644 ").append(DIR).append("/mounts.list ").append(DIR).append("/meta || exit 33\n");
    stage.append("sh ").append(DIR).append("/font.sh apply\n");
    stage.append("rc=$?\n");
    stage.append("echo \"@@rc=$rc\"\n");
    stage.append("exit $rc\n");
    RootRunner.Result stageRes = root.su(stage.toString(), 60);
    if (!stageRes.ok()) {
      return new ApplyResult(false, "마운트 적용 실패: " + stageRes.failureDetail(), 0);
    }
    int mounts = parseAppliedCount(stageRes.stdout);
    if (mounts <= 0) {
      return new ApplyResult(false, "마운트 적용 실패: " + stageRes.failureDetail(), 0);
    }
    return new ApplyResult(
        true,
        "폰트를 준비하고 "
            + mounts
            + "개 파일을 임시 마운트했어요. 소프트 리부팅하면 모든 앱에 적용됩니다.",
        mounts);
  }

  /** Re-applies the previously saved font after a soft reboot or a reboot + re-root. */
  public ApplyResult reapplySaved(String fontShAsset) {
    StringBuilder s = new StringBuilder();
    s.append("mkdir -p ").append(DIR).append(" || exit 11\n");
    s.append("[ -s ")
        .append(FONT_FILE)
        .append(" ] && [ -f ")
        .append(LIST_FILE)
        .append(" ] || { echo '저장된 폰트가 없어요.' >&2; exit 14; }\n");
    s.append(writeHereDoc(DIR + "/font.sh", fontShAsset));
    s.append("chmod 700 ").append(DIR).append("/font.sh || exit 12\n");
    s.append("sh ").append(DIR).append("/font.sh apply\n");
    s.append("rc=$?\n");
    s.append("echo \"@@rc=$rc\"\n");
    s.append("exit $rc\n");
    RootRunner.Result r = root.su(s.toString(), 60);
    if (!r.ok()) return new ApplyResult(false, "재적용 실패: " + r.failureDetail(), 0);
    int mounts = parseAppliedCount(r.stdout);
    if (mounts <= 0) return new ApplyResult(false, "재적용 실패: " + r.failureDetail(), 0);
    return new ApplyResult(
        true, "저장된 폰트를 다시 마운트했어요(" + mounts + "개). 소프트 리부팅하면 적용됩니다.", mounts);
  }

  /** Unmounts all font bind mounts and optionally deletes the saved font copy. */
  public ApplyResult restore(String fontShAsset, boolean deleteSaved) {
    StringBuilder s = new StringBuilder();
    s.append("mkdir -p ").append(DIR).append(" || exit 11\n");
    s.append(writeHereDoc(DIR + "/font.sh", fontShAsset));
    s.append("chmod 700 ").append(DIR).append("/font.sh || exit 12\n");
    s.append("sh ").append(DIR).append("/font.sh restore || exit 13\n");
    if (deleteSaved) {
      s.append("rm -rf ")
          .append(DIR)
          .append("/xml ")
          .append(FONT_FILE)
          .append(' ')
          .append(LIST_FILE)
          .append(' ')
          .append(META_FILE)
          .append(" || exit 14\n");
    }
    RootRunner.Result r = root.su(s.toString(), 60);
    if (!r.ok()) return new ApplyResult(false, "복구 실패: " + r.failureDetail(), 0);
    return new ApplyResult(
        true,
        deleteSaved
            ? "순정 폰트로 복구했어요. 소프트 리부팅하면 모든 앱이 순정 폰트로 돌아갑니다."
            : "임시 마운트를 해제했어요. 소프트 리부팅하면 순정 폰트로 돌아갑니다.",
        0);
  }

  public ApplyResult softReboot() {
    RootRunner.Result r = root.su("setprop ctl.restart zygote", 8);
    if (r.ok()) return new ApplyResult(true, "소프트 리부팅을 시작했어요.", 0);
    return new ApplyResult(false, "소프트 리부팅 실패: " + r.failureDetail(), 0);
  }

  // ---- helpers ----

  public static String sanitizeDisplayName(String raw) {
    if (raw == null || raw.trim().isEmpty()) return "custom.ttf";
    String s = raw.trim().replaceAll("[\\r\\n=]", " ");
    return s.length() > 80 ? s.substring(0, 80) : s;
  }

  private static String baseName(String path) {
    return path.substring(path.lastIndexOf('/') + 1);
  }

  static Map<String, String> parseXmlDump(String dump) {
    Map<String, String> out = new LinkedHashMap<>();
    String current = null;
    StringBuilder buf = new StringBuilder();
    for (String line : dump.split("\n", -1)) {
      if (line.startsWith("@@xml:")) {
        if (current != null) out.put(current, buf.toString());
        current = line.substring(6).trim();
        buf.setLength(0);
      } else if (line.equals("@@end")) {
        if (current != null) {
          out.put(current, buf.toString());
          current = null;
          buf.setLength(0);
        }
      } else if (current != null) {
        buf.append(line).append('\n');
      }
    }
    if (current != null) out.put(current, buf.toString());
    return out;
  }

  static int parseAppliedCount(String stdout) {
    if (stdout == null) return 0;
    for (String line : stdout.split("\n")) {
      String t = line.trim();
      if (t.startsWith("applied ")) {
        try {
          return Integer.parseInt(t.substring("applied ".length()).trim());
        } catch (NumberFormatException ignored) {
          return 0;
        }
      }
    }
    return 0;
  }

  private static String writeHereDoc(String path, String content) {
    String marker = "PADFONT_EOF_" + Integer.toHexString(content.hashCode());
    while (content.contains(marker)) marker += "X";
    String body = content.endsWith("\n") ? content : content + "\n";
    return "cat > " + path + " <<'" + marker + "'\n" + body + marker + "\n";
  }

  private static Map<String, List<String>> sections(String out) {
    Map<String, List<String>> sections = new HashMap<>();
    List<String> current = null;
    for (String line : (out == null ? "" : out).split("\n")) {
      line = line.trim();
      if (line.startsWith("@@")) {
        current = new ArrayList<>();
        sections.put(line.substring(2), current);
      } else if (current != null && !line.isEmpty()) {
        current.add(line);
      }
    }
    return sections;
  }

  private static String first(Map<String, List<String>> s, String key, String def) {
    List<String> v = s.get(key);
    return v == null || v.isEmpty() ? def : v.get(0);
  }
}
