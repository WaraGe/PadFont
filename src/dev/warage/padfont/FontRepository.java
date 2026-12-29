// SPDX-License-Identifier: GPL-3.0-only
// PadFont — staging and apply logic derived from wolfdate25/ember SystemFontRepository.java
// (GPL-3.0-only). See THIRD_PARTY_NOTICES.md.
package dev.warage.padfont;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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

  /** Staging slot used while a new font/XML set is prepared; never touched by font.sh reapply. */
  public static final String STAGE_DIR = DIR + "/stage";

  public static final String STAGE_FONT_FILE = STAGE_DIR + "/custom.ttf";
  public static final String STAGE_XML_DIR = STAGE_DIR + "/xml";
  public static final String STAGE_LIST_FILE = DIR + "/mounts.list.stage";

  /** Max bytes of file content in a single su script argument (kernel limit is 128KB). */
  static final int WRITE_CHUNK_BYTES = 32 * 1024;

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

  /**
   * XML font reference preference when Korean + Latin (or Latin only) is replaced: SysSans first
   * (the file Ember tested on OPD2515), then the remaining targets that exist on the device.
   */
  private static final String[] XML_FONT_PREFERENCE = {
    "/system/fonts/SysSans-En-Regular.ttf",
    "/system/fonts/Roboto-Regular.ttf",
    "/system/fonts/RobotoStatic-Regular.ttf",
    "/system/fonts/OPSans-En-Regular.ttf",
    "/system/fonts/SysFont-Regular.ttf",
  };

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
    /** True once the nsenter / folder-writable probe has actually run as root. */
    public boolean storageKnown;
    public boolean storageWritable;
    /** getenforce output: "Enforcing", "Permissive", "Disabled" or "" when unknown. */
    public String selinux = "";
    public int mountedCount;
    public List<String> mountedTargets = Collections.emptyList();
    public boolean hasSavedFont;
    public String savedName = "";
    public String savedScope = FontInspector.SCOPE_ALL;
    public String savedSummary = "";
    public String lastStatus = "";
    /** v1.2.5: post-fs-data boot hook (/data/adb/post-fs-data.d/padfont.sh) is present. */
    public boolean bootHook;
    /** v1.2.6: the boot hook starts with the PadFont header line (# PadFont: system font). */
    public boolean hookHeaderOk;
    /** v1.2.6: the boot hook carries the execute permission (chmod 755 in font.sh). */
    public boolean hookExec;
    /** v1.2.6: mtime of /data/adb/padfont/status in epoch ms (last apply / restore record); 0 unknown. */
    public long lastStatusTimeMs;
    /** v1.2.6: Latin font targets that exist on the device (Roboto, SysSans-En, OPSans-En…). */
    public List<String> latinPresent = Collections.emptyList();
    /** v1.2.6: font config XMLs that exist on the device (font_fallback.xml, fonts.xml…). */
    public List<String> xmlPresent = Collections.emptyList();

    public boolean mounted() {
      return mountedCount > 0;
    }

    public boolean lastStatusError() {
      return lastStatus != null && lastStatus.startsWith("error:");
    }

    /** Deep copy so a worker-thread probe never mutates the snapshot the UI is rendering. */
    public Status copy() {
      Status c = new Status();
      c.rootOk = rootOk;
      c.rootError = rootError;
      c.nsenterOk = nsenterOk;
      c.storageKnown = storageKnown;
      c.storageWritable = storageWritable;
      c.selinux = selinux;
      c.mountedCount = mountedCount;
      c.mountedTargets =
          new ArrayList<>(
              mountedTargets == null ? Collections.emptyList() : mountedTargets);
      c.hasSavedFont = hasSavedFont;
      c.savedName = savedName;
      c.savedScope = savedScope;
      c.savedSummary = savedSummary;
      c.lastStatus = lastStatus;
      c.bootHook = bootHook;
      c.hookHeaderOk = hookHeaderOk;
      c.hookExec = hookExec;
      c.lastStatusTimeMs = lastStatusTimeMs;
      c.latinPresent = new ArrayList<>(latinPresent == null ? Collections.emptyList() : latinPresent);
      c.xmlPresent = new ArrayList<>(xmlPresent == null ? Collections.emptyList() : xmlPresent);
      return c;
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

  // ---- status script blocks (shared by the full read and the per-item probes) ----

  static String uidBlock() {
    return "echo @@uid\nid -u 2>/dev/null || echo none\n";
  }

  static String nsenterBlock() {
    return "echo @@nsenter\nif [ -x /system/bin/nsenter ] || command -v nsenter >/dev/null 2>&1; then echo yes; else echo no; fi\n";
  }

  /**
   * Probes that /data/adb (or the existing /data/adb/padfont folder) can actually be written by
   * root. A touch+rm probe is used because [ -w ] alone reports true on a read-only mount for uid
   * 0. The probe file is removed immediately and never touches the saved font files.
   */
  static String storageBlock() {
    return "echo @@storage\n"
        + "p=/data/adb; [ -d /data/adb/padfont ] && p=/data/adb/padfont\n"
        + "if [ -d \"$p\" ] && touch \"$p/.padfont_probe\" 2>/dev/null; then rm -f \"$p/.padfont_probe\" 2>/dev/null; echo yes; else echo no; fi\n";
  }

  static String selinuxBlock() {
    return "echo @@selinux\ngetenforce 2>/dev/null || echo unknown\n";
  }

  static String mountsBlock() {
    StringBuilder b = new StringBuilder();
    b.append("echo @@mounts\nfor t in");
    for (String t : ALL_FONT_TARGETS) b.append(' ').append(t);
    for (String t : XML_TARGETS) b.append(' ').append(t);
    b.append("; do grep -qF \" $t \" /proc/1/mounts 2>/dev/null && echo \"$t\" || true; done\n");
    return b.toString();
  }

  static String savedBlock() {
    return "echo @@saved\nif [ -s "
        + FONT_FILE
        + " ] && [ -f "
        + LIST_FILE
        + " ]; then echo yes; else echo no; fi\n";
  }

  static String metaBlock() {
    return "echo @@meta\n[ -f " + META_FILE + " ] && cat " + META_FILE + " || true\n";
  }

  static String statusBlock() {
    return "echo @@status\n[ -f " + STATUS_FILE + " ] && cat " + STATUS_FILE + " || true\n";
  }

  /** v1.2.6: header line font.sh writes as line 2 of the boot hook. */
  static final String HOOK_HEADER = "# PadFont: system font";

  /**
   * v1.2.5: whether the post-fs-data boot hook that re-applies the saved font exists.
   * v1.2.6: also verifies the PadFont header line and the execute permission of the hook.
   */
  static String hookBlock() {
    return "echo @@hook\n[ -f " + HOOK_FILE + " ] && echo yes || echo no\n"
        + "echo @@hookheader\n[ -f " + HOOK_FILE
        + " ] && head -n 3 " + HOOK_FILE + " 2>/dev/null | grep -qF '" + HOOK_HEADER
        + "' && echo yes || echo no\n"
        + "echo @@hookexec\n[ -x " + HOOK_FILE + " ] && echo yes || echo no\n";
  }

  /** v1.2.6: mtime (epoch seconds) of the last font.sh status record — the apply/restore time. */
  static String statusTimeBlock() {
    return "echo @@statustime\n[ -f " + STATUS_FILE + " ] && stat -c %Y " + STATUS_FILE
        + " 2>/dev/null || echo none\n";
  }

  /** v1.2.6: which English/Latin font targets actually exist on this device (OPSans-En etc.). */
  static String latinBlock() {
    StringBuilder b = new StringBuilder("echo @@latin\nfor t in");
    for (String t : LATIN_TARGETS) b.append(' ').append(t);
    b.append("; do [ -f \"$t\" ] && echo \"$t\" || true; done\n");
    return b.toString();
  }

  /** v1.2.6: which font config XMLs exist on this device (font_fallback.xml, fonts.xml…). */
  static String xmlBlock() {
    StringBuilder b = new StringBuilder("echo @@xml\nfor t in");
    for (String t : XML_TARGETS) b.append(' ').append(t);
    b.append("; do [ -f \"$t\" ] && echo \"$t\" || true; done\n");
    return b.toString();
  }

  /** Full status read script: su uid, nsenter, folder write, SELinux, mounts, saved font, meta. */
  static String statusScript() {
    return uidBlock()
        + nsenterBlock()
        + storageBlock()
        + selinuxBlock()
        + mountsBlock()
        + savedBlock()
        + metaBlock()
        + statusBlock()
        + hookBlock()
        + statusTimeBlock()
        + latinBlock()
        + xmlBlock()
        + "echo @@end\n";
  }

  /**
   * Focused re-check script for one checklist item. The root probe only asks for uid; the storage
   * probe re-runs nsenter + folder write; the font probe re-reads mounts and the saved font/meta.
   * SELinux is read without root in {@link #check(String, Status)} via {@code sh getenforce}.
   */
  static String probeScript(String item) {
    if (Readiness.ITEM_ROOT.equals(item)) {
      return uidBlock() + "echo @@end\n";
    }
    if (Readiness.ITEM_STORAGE.equals(item)) {
      return uidBlock() + nsenterBlock() + storageBlock() + "echo @@end\n";
    }
    if (Readiness.ITEM_FONT.equals(item)) {
      return uidBlock()
          + mountsBlock()
          + savedBlock()
          + metaBlock()
          + statusBlock()
          + hookBlock()
          + statusTimeBlock()
          + latinBlock()
          + xmlBlock()
          + "echo @@end\n";
    }
    return null;
  }

  /** "Enforcing" / "Permissive" / "Disabled", or "" when getenforce printed anything else. */
  public static String parseSelinux(String raw) {
    if (raw == null) return "";
    String t = raw.trim();
    int nl = t.indexOf('\n');
    if (nl >= 0) t = t.substring(0, nl).trim();
    if (t.endsWith("\r")) t = t.substring(0, t.length() - 1).trim();
    String lower = t.toLowerCase(Locale.US);
    if ("enforcing".equals(lower)) return "Enforcing";
    if ("permissive".equals(lower)) return "Permissive";
    if ("disabled".equals(lower)) return "Disabled";
    return "";
  }

  /**
   * User-facing reason a root script could not run as uid 0. Shared by the full status read and
   * the per-item probes so the guidance text stays identical everywhere.
   */
  static String rootErrorFor(RootRunner.Result r, String uid) {
    if (r == null || !r.launched) {
      return Lang.t("repo_root_err_launch");
    }
    if (r.timedOut) {
      return Lang.t("repo_root_err_timeout");
    }
    if (r.exitCode != 0 || !"0".equals(uid)) {
      return Lang.t("repo_root_err_denied");
    }
    return "";
  }

  /** Parses one su probe result onto a copy of {@code base} (pure; desktop-testable). */
  static Status applyProbe(String item, RootRunner.Result r, Status base) {
    Status s = base == null ? new Status() : base.copy();
    if (r == null || !r.launched || r.timedOut) {
      s.rootOk = false;
      s.rootError = rootErrorFor(r, "");
      if (Readiness.ITEM_STORAGE.equals(item)) {
        s.storageWritable = false;
        s.storageKnown = false;
      }
      return s;
    }
    Map<String, List<String>> sec = sections(r.stdout);
    String uid = first(sec, "uid", "");
    if (r.exitCode != 0 || !"0".equals(uid)) {
      s.rootOk = false;
      s.rootError = rootErrorFor(r, uid);
      if (Readiness.ITEM_STORAGE.equals(item)) {
        s.storageWritable = false;
        s.storageKnown = false;
      }
      return s;
    }
    s.rootOk = true;
    s.rootError = "";
    if (Readiness.ITEM_STORAGE.equals(item)) {
      s.nsenterOk = "yes".equals(first(sec, "nsenter", "no"));
      s.storageWritable = "yes".equals(first(sec, "storage", "no"));
      s.storageKnown = true;
    } else if (Readiness.ITEM_FONT.equals(item)) {
      List<String> mounts = new ArrayList<>(sec.getOrDefault("mounts", Collections.emptyList()));
      s.mountedTargets = mounts;
      s.mountedCount = mounts.size();
      s.hasSavedFont = "yes".equals(first(sec, "saved", "no"));
      applyMeta(s, sec.getOrDefault("meta", Collections.emptyList()));
      applyStatusBlocks(s, sec);
    }
    return s;
  }

  /**
   * v1.2.6: shared parser for the font/hook status blocks so the full read and the focused font
   * probe can never disagree. Missing sections keep their safe defaults (no hook, 0 time, empty
   * target lists).
   */
  static void applyStatusBlocks(Status s, Map<String, List<String>> sec) {
    // v1.2.7 audit: the status record is device-side text shown in callouts/rows — sanitize it.
    s.lastStatus = Diagnostics.clip(first(sec, "status", ""), 300);
    s.bootHook = "yes".equals(first(sec, "hook", "no"));
    s.hookHeaderOk = "yes".equals(first(sec, "hookheader", "no"));
    s.hookExec = "yes".equals(first(sec, "hookexec", "no"));
    s.lastStatusTimeMs = parseEpochSecondsMs(first(sec, "statustime", ""));
    s.latinPresent = knownTargets(sec.get("latin"), LATIN_TARGETS);
    s.xmlPresent = knownTargets(sec.get("xml"), XML_TARGETS);
  }

  /** Parses a `stat -c %Y` epoch-seconds value into epoch ms; "none"/garbage/out of range → 0. */
  static long parseEpochSecondsMs(String raw) {
    if (raw == null) return 0L;
    String t = raw.trim();
    if (t.isEmpty() || "none".equals(t)) return 0L;
    try {
      long sec = Long.parseLong(t);
      if (sec <= 0L || sec > 4102444800L) return 0L; // after 2100-01-01 is not a device clock
      return sec * 1000L;
    } catch (NumberFormatException e) {
      return 0L;
    }
  }

  /** Keeps only lines that are one of the allowed target paths (ignore echoed noise / duplicates). */
  static List<String> knownTargets(List<String> lines, String[] allowed) {
    if (lines == null || lines.isEmpty() || allowed == null) return Collections.emptyList();
    List<String> out = new ArrayList<>();
    for (String line : lines) {
      String t = line == null ? "" : line.trim();
      for (String a : allowed) {
        if (a.equals(t) && !out.contains(a)) {
          out.add(a);
          break;
        }
      }
    }
    return out;
  }

  private static void applyMeta(Status s, List<String> metaLines) {
    s.savedName = "";
    s.savedScope = FontInspector.SCOPE_ALL;
    s.savedSummary = "";
    for (String line : metaLines) {
      int eq = line.indexOf('=');
      if (eq <= 0) continue;
      String k = line.substring(0, eq).trim();
      String v = line.substring(eq + 1).trim();
      if ("name".equals(k)) s.savedName = Diagnostics.clip(v, 80);
      else if ("scope".equals(k) && FontInspector.validScope(v)) s.savedScope = v;
      else if ("summary".equals(k)) s.savedSummary = Diagnostics.clip(v, 160);
    }
  }

  /**
   * Re-checks a single readiness item immediately. Root/storage/font probes run through su;
   * SELinux reads getenforce from a plain shell (no root needed) so it can still report a mode
   * while su is unavailable.
   */
  public Status check(String item, Status base) {
    if (Readiness.ITEM_SELINUX.equals(item)) {
      Status s = base == null ? new Status() : base.copy();
      RootRunner.Result r = root.sh("getenforce 2>/dev/null || true", 8);
      s.selinux = parseSelinux(r == null ? "" : r.stdout);
      return s;
    }
    String script = probeScript(item);
    if (script == null) return base == null ? new Status() : base.copy();
    RootRunner.Result r = root.su(script, 20);
    return applyProbe(item, r, base);
  }

  /** Reads root availability, active mounts and saved-font metadata in one su call. */
  public Status read() {
    Status s = new Status();
    RootRunner.Result r = root.su(statusScript(), 25);
    if (r == null || !r.launched || r.timedOut) {
      s.rootOk = false;
      s.rootError = rootErrorFor(r, "");
      return s;
    }
    Map<String, List<String>> sec = sections(r.stdout);
    String uid = first(sec, "uid", "");
    if (r.exitCode != 0 || !"0".equals(uid)) {
      s.rootOk = false;
      s.rootError = rootErrorFor(r, uid);
      return s;
    }
    s.rootOk = true;
    s.nsenterOk = "yes".equals(first(sec, "nsenter", "no"));
    s.storageWritable = "yes".equals(first(sec, "storage", "no"));
    s.storageKnown = true;
    s.selinux = parseSelinux(first(sec, "selinux", ""));
    List<String> mounts = new ArrayList<>(sec.getOrDefault("mounts", Collections.emptyList()));
    s.mountedTargets = mounts;
    s.mountedCount = mounts.size();
    s.hasSavedFont = "yes".equals(first(sec, "saved", "no"));
    applyMeta(s, sec.getOrDefault("meta", Collections.emptyList()));
    applyStatusBlocks(s, sec);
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
      return new ApplyResult(false, Lang.t("repo_font_missing"), 0);
    }
    String cleanName = sanitizeDisplayName(displayName);

    // 1. Deploy font.sh, unmount earlier bind mounts so stock XMLs are read cleanly, copy the new
    //    font into the staging slot and dump the stock XMLs + present font targets. The previously
    //    working saved configuration stays untouched until the new one is validated and committed,
    //    so any failure can roll back to it.
    String prep = applyPrepScript(fontShAsset, localFont);
    RootRunner.Result prepRes = root.su(prep, 90);
    Map<String, List<String>> prepSec = sections(prepRes.stdout);
    boolean hadSaved = "yes".equals(first(prepSec, "had", "no"));
    String restoreRc = first(prepSec, "restore_rc", "");
    if (!prepRes.ok()) {
      return failAndRollback(hadSaved, Lang.f("repo_prep_failed", prepRes.failureDetail()));
    }
    if (!"0".equals(restoreRc)) {
      // The prep script continues after the failed restore and still copies the picked font into
      // stage/, so drop that copy here; the saved configuration and any remaining mounts stay.
      root.su(stagingCleanupScript(), 15);
      return new ApplyResult(false, restoreFailureMessage(restoreRc, prepRes.stderr), 0);
    }

    Set<String> presentTargets = parseFontTargets(prepRes.stdout);
    if (presentTargets.isEmpty()) {
      return failAndRollback(
          hadSaved,
          Lang.t("repo_targets_missing"));
    }
    String koreanFile = pickXmlFontTarget(scope, presentTargets);
    if (koreanFile == null) {
      return failAndRollback(hadSaved, Lang.t("repo_scope_target_missing"));
    }

    // 2. Patch each present stock XML in Java.
    Map<String, String> stockXmls = parseXmlDump(prepRes.stdout);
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
        return failAndRollback(hadSaved, Lang.f("repo_xml_patch_failed", key, msg));
      }
      staged.put(key, patched);
      stagedPaths.put(key, xmlPath);
    }
    if (staged.isEmpty()) {
      return failAndRollback(
          hadSaved,
          Lang.t("repo_xml_read_failed"));
    }

    List<String> fontTargets = fontTargetsForScope(scope, presentTargets);
    if (fontTargets.isEmpty()) {
      return failAndRollback(hadSaved, Lang.t("repo_scope_mount_missing"));
    }

    // 3. Stage each patched XML in the staging slot with chunked heredoc/printf scripts. No single
    //    su argument ever approaches the kernel's 128KB limit, even for 200KB+ XML files.
    List<String> stagedKeys = new ArrayList<>(staged.keySet());
    for (String key : stagedKeys) {
      String err = writeFileChunked(STAGE_XML_DIR + "/" + key, staged.get(key), 30);
      if (err != null) {
        return failAndRollback(hadSaved, Lang.f("repo_xml_stage_failed", key, err));
      }
    }
    String stageList =
        buildMountsList(fontTargets, stagedKeys, STAGE_FONT_FILE, STAGE_XML_DIR, stagedPaths);
    String listErr = writeFileChunked(STAGE_LIST_FILE, stageList, 30);
    if (listErr != null) {
      return failAndRollback(hadSaved, Lang.f("repo_mount_list_stage_failed", listErr));
    }

    // 4. Apply the staged configuration. FONT_LIST points font.sh at the staging list; the old
    //    canonical files are still intact if anything below fails.
    RootRunner.Result applyRes = root.su(listApplyScript(STAGE_LIST_FILE), 60);
    int mounts = parseAppliedCount(applyRes.stdout);
    if (!applyRes.ok() || mounts <= 0) {
      return failAndRollback(hadSaved, Lang.f("repo_mount_apply_failed", applyRes.failureDetail()));
    }

    // 5. The staged list just bind-mounted stage/custom.ttf and stage/xml/* as sources. Linux
    //    refuses rename(2) on a file that is the source of an active bind mount with EBUSY
    //    (toybox: "mv: bad '...': Device or resource busy"), so unmount the staged mounts first.
    //    After the unmount the staged files are ordinary files and can be moved into their
    //    canonical slots with atomic same-filesystem renames.
    RootRunner.Result unmountRes = root.su(commitUnmountScript(), 60);
    if (!unmountRes.ok()) {
      return failAndRollback(
          hadSaved, Lang.f("repo_commit_unmount_failed", unmountRes.failureDetail()));
    }

    // 6. Commit the staged files into the canonical slots, then mount the canonical
    //    mounts.list (font.sh apply without FONT_LIST) so the live bind mounts use
    //    /data/adb/padfont/custom.ttf and /data/adb/padfont/xml/*.
    String canonicalList =
        buildMountsList(fontTargets, stagedKeys, FONT_FILE, DIR + "/xml", stagedPaths);
    String meta =
        "name=" + cleanName + "\nscope=" + scope + "\nsummary=" + info.summary() + "\n";
    String metaErr = writeFileChunked(META_FILE + ".new", meta, 30);
    if (metaErr != null) {
      return failAndRollback(hadSaved, Lang.f("repo_meta_save_failed", metaErr));
    }
    String newListErr = writeFileChunked(LIST_FILE + ".new", canonicalList, 30);
    if (newListErr != null) {
      return failAndRollback(hadSaved, Lang.f("repo_mount_list_save_failed", newListErr));
    }
    // v1.2.8 rollback safety: snapshot the previously saved canonical files into DIR/prev before
    // the commit move so a commit that fails midway (font moved but an XML/list rename failed)
    // can put the old files back instead of leaving an old mounts.list with a new font.
    if (hadSaved) {
      RootRunner.Result snapRes = root.su(snapshotSavedScript(), 30);
      if (!snapRes.ok()) {
        return failAndRollback(
            hadSaved, Lang.f("repo_snapshot_failed", snapRes.failureDetail()));
      }
    }
    RootRunner.Result commitRes = root.su(commitMoveScript(stagedKeys), 30);
    if (!commitRes.ok()) {
      return failAndRollback(
          hadSaved, Lang.f("repo_commit_move_failed", commitRes.failureDetail()));
    }
    RootRunner.Result finalRes = root.su(canonicalApplyScript(), 60);
    int finalMounts = parseAppliedCount(finalRes.stdout);
    if (!finalRes.ok() || finalMounts <= 0) {
      // The files are already in their canonical slots, so a later [Reapply saved font] or the
      // boot hook can still mount them.
      return new ApplyResult(
          false, Lang.f("repo_final_apply_failed", finalRes.failureDetail()), 0);
    }
    return new ApplyResult(true, Lang.f("repo_applied", finalMounts), finalMounts);
  }

  /**
   * Step 1 of {@link #apply}: deploy {@code font.sh}, unmount the old bind mounts, stage the
   * picked font and dump the stock XMLs + present font targets.
   *
   * <p>v1.1.4: when a saved configuration exists ({@code custom.ttf} + {@code mounts.list}), the
   * unmount runs with {@code FONT_KEEP_HOOK=1}. The plain restore used to delete the
   * {@code post-fs-data.d} boot hook right at the start of every apply; if the app process died
   * anywhere between this prep and the final canonical apply, the saved font stayed unmounted and
   * the hook was gone, so a cold reboot no longer re-applied it. Keeping the hook gives the same
   * recovery that v1.1.2 added for the commit window. With no saved font the hook is still
   * removed.
   */
  static String applyPrepScript(String fontShAsset, File localFont) {
    StringBuilder prep = new StringBuilder();
    prep.append("NS=/system/bin/nsenter; [ -x \"$NS\" ] || NS=nsenter\n");
    prep.append("mkdir -p ").append(DIR).append("/xml ").append(STAGE_XML_DIR).append(" || exit 11\n");
    prep.append("chmod 700 ").append(DIR).append(" || exit 11\n");
    prep.append(writeHereDoc(DIR + "/font.sh", fontShAsset));
    prep.append("chmod 700 ").append(DIR).append("/font.sh || exit 12\n");
    prep.append("echo '@@had'\n");
    prep.append("if [ -s ").append(FONT_FILE).append(" ] && [ -f ").append(LIST_FILE)
        .append(" ]; then echo yes; else echo no; fi\n");
    prep.append("if [ -s ").append(FONT_FILE).append(" ] && [ -f ").append(LIST_FILE).append(" ]; then\n");
    prep.append("FONT_KEEP_HOOK=1 sh ").append(DIR).append("/font.sh restore >/dev/null\n");
    prep.append("else\n");
    prep.append("sh ").append(DIR).append("/font.sh restore >/dev/null\n");
    prep.append("fi\n");
    prep.append("rrc=$?; echo '@@restore_rc'; echo \"$rrc\"\n");
    prep.append("rm -rf ").append(STAGE_DIR).append(" || exit 13\n");
    prep.append("mkdir -p ").append(STAGE_XML_DIR).append(" || exit 13\n");
    prep.append("cp ")
        .append(RootRunner.q(localFont.getAbsolutePath()))
        .append(' ')
        .append(STAGE_FONT_FILE)
        .append(" || exit 13\n");
    prep.append("chmod 644 ").append(STAGE_FONT_FILE).append(" || exit 14\n");
    prep.append("for t in");
    for (String t : ALL_FONT_TARGETS) prep.append(' ').append(t);
    prep.append("; do \"$NS\" -t 1 -m -- test -f \"$t\" && echo \"@@font:$t\" || true; done\n");
    for (String xmlPath : XML_TARGETS) {
      String key = baseName(xmlPath);
      prep.append("if \"$NS\" -t 1 -m -- test -f ")
          .append(xmlPath)
          .append("; then echo '@@xml:")
          .append(key)
          .append("'; \"$NS\" -t 1 -m -- cat ")
          .append(xmlPath)
          .append("; echo ''; echo '@@end'; fi\n");
    }
    return prep.toString();
  }

  /**
   * v1.2.8 rollback safety: copies the previously saved canonical configuration into
   * {@code DIR/prev} before the commit move starts. Written to {@code prev.tmp} first and swapped
   * in whole with a rename, so a partial snapshot can never be mistaken for a full backup.
   */
  static String snapshotSavedScript() {
    return "rm -rf " + DIR + "/prev.tmp " + DIR + "/prev || exit 61\n"
        + "mkdir -p " + DIR + "/prev.tmp/xml || exit 61\n"
        + "cp -f " + FONT_FILE + " " + DIR + "/prev.tmp/custom.ttf || exit 62\n"
        + "cp -f " + LIST_FILE + " " + DIR + "/prev.tmp/mounts.list || exit 63\n"
        + "cp -f " + META_FILE + " " + DIR + "/prev.tmp/meta 2>/dev/null || true\n"
        + "cp -f " + DIR + "/xml/*.xml " + DIR + "/prev.tmp/xml/ 2>/dev/null || true\n"
        + "mv " + DIR + "/prev.tmp " + DIR + "/prev || exit 64\n";
  }

  /**
   * Cleans the staging files and, when a previously saved configuration exists, re-mounts it so a
   * failed apply never leaves the device without the working font.
   *
   * <p>v1.2.8: whether a saved configuration exists is checked on the device inside the rollback
   * script instead of trusting the Java {@code hadSaved} flag (a prep failure before the
   * {@code @@had} marker used to look like "no saved font" and ran a plain restore that removed
   * the boot hook and left the saved font unmounted). When the commit had already started, the
   * {@code DIR/prev} snapshot is copied back over the canonical files first so a partial commit
   * (new custom.ttf but old mounts.list) cannot survive as a mixed configuration.
   */
  private ApplyResult failAndRollback(boolean hadSaved, String message) {
    StringBuilder s = new StringBuilder();
    s.append("if [ -s ").append(FONT_FILE).append(" ] && [ -f ").append(LIST_FILE).append(" ]; then\n");
    s.append("if [ -f ").append(DIR).append("/prev/custom.ttf ] && [ -f ").append(DIR).append("/prev/mounts.list ]; then\n");
    // v1.3.4 audit (FontMM lesson: never truncate a file in place while it can be read): the old
    // rollback ran `cp -f prev/... canonical` directly over the live custom.ttf / mounts.list /
    // meta / xml, so a concurrent boot-hook apply or a process kill mid-copy could bind-mount or
    // run with a half-written file. Every file is now copied to a sibling .tmp and renamed into
    // place atomically, and the XML folder is never deleted beforehand (no missing-source window).
    s.append("cp -f ").append(DIR).append("/prev/custom.ttf ").append(FONT_FILE).append(".tmp && mv -f ")
        .append(FONT_FILE).append(".tmp ").append(FONT_FILE).append(" || true\n");
    s.append("cp -f ").append(DIR).append("/prev/mounts.list ").append(LIST_FILE).append(".tmp && mv -f ")
        .append(LIST_FILE).append(".tmp ").append(LIST_FILE).append(" || true\n");
    s.append("if [ -f ").append(DIR).append("/prev/meta ]; then cp -f ").append(DIR).append("/prev/meta ")
        .append(META_FILE).append(".tmp && mv -f ").append(META_FILE).append(".tmp ")
        .append(META_FILE).append(" || true; fi\n");
    s.append("mkdir -p ").append(DIR).append("/xml || true\n");
    s.append("for f in ").append(DIR).append("/prev/xml/*.xml; do [ -f \"$f\" ] || continue; ")
        .append("b=${f##*/}; cp -f \"$f\" ").append(DIR).append("/xml/$b.tmp && mv -f ")
        .append(DIR).append("/xml/$b.tmp ").append(DIR).append("/xml/$b || true; done\n");
    for (String xmlPath : XML_TARGETS) {
      String key = baseName(xmlPath);
      s.append("[ -f ").append(DIR).append("/prev/xml/").append(key).append(" ] || rm -f ")
          .append(DIR).append("/xml/").append(key).append("\n");
    }
    s.append("rm -f ").append(DIR).append("/xml/*.tmp ").append(FONT_FILE).append(".tmp ")
        .append(LIST_FILE).append(".tmp ").append(META_FILE).append(".tmp || true\n");
    s.append("fi\n");
    s.append("rm -rf ").append(DIR).append("/prev ").append(STAGE_DIR).append(" || true\n");
    s.append("rm -f ").append(LIST_FILE).append(".new ").append(META_FILE).append(".new ").append(STAGE_LIST_FILE).append(" || true\n");
    // v1.2.5: keep the post-fs-data boot hook (FONT_KEEP_HOOK=1) while rolling back to the saved
    // configuration; if the rollback apply itself fails the hook still re-applies on cold boot.
    s.append("FONT_KEEP_HOOK=1 sh ").append(DIR).append("/font.sh restore >/dev/null 2>&1 || true\n");
    s.append("sh ").append(DIR).append("/font.sh apply\n");
    s.append("rc=$?\n");
    s.append("echo \"@@rc=$rc\"\n");
    s.append("exit $rc\n");
    s.append("else\n");
    // v1.3.1 audit: no complete saved configuration exists (neither a saved one nor a first
    // apply that finished its moves). A commit that failed midway can still have moved the new
    // custom.ttf and xml/*.xml into the canonical folder (exit 52/53/54 of commitMoveScript) —
    // without this cleanup that half-committed copy (up to 48 MB) stayed under
    // /data/adb/padfont for good even though the UI reported a failed apply and rollback.
    s.append("rm -rf ").append(DIR).append("/xml ").append(STAGE_DIR).append(" || true\n");
    s.append("rm -f ").append(FONT_FILE).append(' ').append(LIST_FILE).append(' ').append(META_FILE)
        .append(' ').append(STAGE_LIST_FILE).append(' ').append(LIST_FILE).append(".new ")
        .append(META_FILE).append(".new ").append(DIR).append("/font.sh.new || true\n");
    s.append("rm -rf ").append(DIR).append("/prev ").append(DIR).append("/prev.tmp || true\n");
    s.append("rm -f ").append(DIR).append("/status.tmp ").append(DIR).append("/status.tmp.* || true\n");
    s.append("sh ").append(DIR).append("/font.sh restore >/dev/null 2>&1 || true\n");
    s.append("exit 0\n");
    s.append("fi\n");
    RootRunner.Result rr = root.su(s.toString(), 60);
    int mounts = parseAppliedCount(rr.stdout);
    String suffix;
    if (rr.ok() && mounts > 0) {
      suffix = Lang.f("repo_rollback_ok", mounts);
    } else {
      suffix = Lang.t("repo_rollback_failed");
    }
    return new ApplyResult(false, message + suffix, 0);
  }

  /** Re-applies the previously saved font after a soft reboot or a reboot + re-root. */
  public ApplyResult reapplySaved(String fontShAsset) {
    StringBuilder s = new StringBuilder();
    s.append("mkdir -p ").append(DIR).append(" || exit 11\n");
    s.append("[ -s ")
        .append(FONT_FILE)
        .append(" ] && [ -f ")
        .append(LIST_FILE)
        .append(" ] || { echo ")
        .append(RootRunner.q(Lang.t("repo_no_saved_font")))
        .append(" >&2; exit 14; }\n");
    s.append(writeHereDoc(DIR + "/font.sh", fontShAsset));
    s.append("chmod 700 ").append(DIR).append("/font.sh || exit 12\n");
    s.append("sh ").append(DIR).append("/font.sh apply\n");
    s.append("rc=$?\n");
    s.append("echo \"@@rc=$rc\"\n");
    s.append("exit $rc\n");
    RootRunner.Result r = root.su(s.toString(), 60);
    if (!r.ok()) return new ApplyResult(false, Lang.f("repo_reapply_failed", r.failureDetail()), 0);
    int mounts = parseAppliedCount(r.stdout);
    if (mounts <= 0) {
      return new ApplyResult(false, Lang.f("repo_reapply_failed", r.failureDetail()), 0);
    }
    return new ApplyResult(true, Lang.f("repo_reapplied", mounts), mounts);
  }

  /** Unmounts all font bind mounts and optionally deletes the saved font copy. */
  public ApplyResult restore(String fontShAsset, boolean deleteSaved) {
    RootRunner.Result r = root.su(restoreScript(fontShAsset, deleteSaved), 60);
    if (!r.ok()) return new ApplyResult(false, Lang.f("repo_restore_failed", r.failureDetail()), 0);
    return new ApplyResult(
        true,
        Lang.t(deleteSaved ? "repo_restored_deleted" : "repo_restored_unmount"),
        0);
  }

  public ApplyResult softReboot() {
    RootRunner.Result r = root.su("setprop ctl.restart zygote", 8);
    if (r.ok()) return new ApplyResult(true, Lang.t("repo_reboot_started"), 0);
    return new ApplyResult(false, Lang.f("repo_reboot_failed", r.failureDetail()), 0);
  }

  /**
   * Script for {@link #restore}. With {@code deleteSaved} it also clears every leftover of an
   * interrupted apply (the {@code stage/} slot, the staged mounts list and the {@code *.new}
   * files) so a restored device has no stale copy of the old font left under
   * {@code /data/adb/padfont}.
   */
  static String restoreScript(String fontShAsset, boolean deleteSaved) {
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
          .append(' ')
          .append(STAGE_DIR)
          .append(' ')
          .append(STAGE_LIST_FILE)
          .append(' ')
          .append(LIST_FILE)
          .append(".new ")
          .append(META_FILE)
          .append(".new ")
          .append(STATUS_FILE)
          .append(".tmp* ")
          .append(DIR)
          .append("/font.sh.new ")
          // v1.3.4 audit: stale sibling temp files of an interrupted atomic rollback/rename.
          .append(DIR)
          .append("/xml/*.tmp ")
          .append(FONT_FILE)
          .append(".tmp ")
          .append(LIST_FILE)
          .append(".tmp ")
          .append(META_FILE)
          .append(".tmp ")
          // v1.3.0 audit: a crashed/failed commit can leave the DIR/prev rollback snapshot
          // (a full copy of the old font, up to 48 MB); deleting the saved font must drop it too.
          .append(DIR)
          .append("/prev ")
          .append(DIR)
          .append("/prev.tmp")
          .append(" || exit 14\n");
    }
    return s.toString();
  }

  /**
   * Removes the staging slot and any half-written canonical files without touching the saved
   * configuration or the active mounts. Used when the pre-apply {@code font.sh restore} fails:
   * the prep script still copied the picked font into {@code stage/} after that failure, so
   * without this the copy (up to 48MB) would stay under {@code /data/adb/padfont}.
   */
  static String stagingCleanupScript() {
    return "rm -rf "
        + STAGE_DIR
        + " || true\nrm -f "
        + STAGE_LIST_FILE
        + ' '
        + LIST_FILE
        + ".new "
        + META_FILE
        + ".new "
        + DIR
        + "/font.sh.new "
        + DIR
        + "/xml/*.tmp "
        + FONT_FILE
        + ".tmp "
        + LIST_FILE
        + ".tmp "
        + META_FILE
        + ".tmp || true\n";
  }

  /**
   * Runs {@code font.sh apply} with an explicit mounts list (the staged list while the new font is
   * being validated). The exit status is echoed as {@code @@rc=N} and also becomes the script's
   * exit code.
   */
  static String listApplyScript(String listPath) {
    return "FONT_LIST="
        + RootRunner.q(listPath)
        + " sh "
        + DIR
        + "/font.sh apply\n"
        + "rc=$?\n"
        + "echo \"@@rc=$rc\"\n"
        + "exit $rc\n";
  }

  /**
   * Runs {@code font.sh apply} with the default canonical {@code mounts.list} (no FONT_LIST
   * override). Used after the staged files have been committed to their canonical paths.
   */
  static String canonicalApplyScript() {
    return "sh "
        + DIR
        + "/font.sh apply\n"
        + "rc=$?\n"
        + "echo \"@@rc=$rc\"\n"
        + "exit $rc\n";
  }

  /**
   * Unmounts the staged bind mounts before the staged files are moved. A file that is the source
   * of an active bind mount cannot be renamed (the kernel rejects it with EBUSY), so this restore
   * must succeed before {@link #commitMoveScript(List)} runs.
   *
   * <p>v1.1.2: {@code FONT_KEEP_HOOK=1} keeps the post-fs-data boot hook that the staged apply
   * installed. A plain {@code font.sh restore} deletes the hook; then a process death or a failed
   * final apply in the commit window would leave the device without a hook, so a cold reboot
   * would silently stop applying the saved font. Keeping it means the hook always points at the
   * canonical {@code mounts.list} (old until the move, new after it) and a reboot recovers.
   */
  static String commitUnmountScript() {
    return "FONT_KEEP_HOOK=1 sh "
        + DIR
        + "/font.sh restore\n"
        + "rc=$?\n"
        + "echo \"@@rc=$rc\"\n"
        + "exit $rc\n";
  }

  /**
   * Moves the staged font and patched XMLs into their canonical slots with same-filesystem
   * renames, drops XMLs that are no longer staged, installs the new {@code mounts.list}/{@code
   * meta}, fixes permissions and removes the staging slot. It must run only after {@link
   * #commitUnmountScript()} released the bind mounts whose sources were the staged files.
   */
  static String commitMoveScript(List<String> stagedKeys) {
    StringBuilder commit = new StringBuilder();
    commit
        .append("mv -f ")
        .append(STAGE_FONT_FILE)
        .append(' ')
        .append(FONT_FILE)
        .append(" || exit 51\n");
    for (String key : stagedKeys) {
      commit
          .append("mv -f ")
          .append(STAGE_XML_DIR)
          .append('/')
          .append(key)
          .append(' ')
          .append(DIR)
          .append("/xml/")
          .append(key)
          .append(" || exit 52\n");
    }
    for (String xmlPath : XML_TARGETS) {
      String key = baseName(xmlPath);
      if (!stagedKeys.contains(key)) {
        commit.append("rm -f ").append(DIR).append("/xml/").append(key).append('\n');
      }
    }
    commit
        .append("mv -f ")
        .append(LIST_FILE)
        .append(".new ")
        .append(LIST_FILE)
        .append(" || exit 53\n");
    commit
        .append("mv -f ")
        .append(META_FILE)
        .append(".new ")
        .append(META_FILE)
        .append(" || exit 54\n");
    commit
        .append("chmod 644 ")
        .append(FONT_FILE)
        .append(' ')
        .append(LIST_FILE)
        .append(' ')
        .append(META_FILE)
        .append(' ')
        .append(DIR)
        .append("/xml/*.xml 2>/dev/null || true\n");
    commit.append("rm -rf ").append(STAGE_DIR).append(' ').append(STAGE_LIST_FILE).append(" || true\n");
    // v1.2.8: a successful move also drops the rollback snapshot (a failed move exits above and
    // leaves DIR/prev for failAndRollback to restore).
    commit.append("rm -rf ").append(DIR).append("/prev || true\n");
    return commit.toString();
  }

  /**
   * Message for a failed {@code font.sh restore} inside {@link #apply}. Only stderr is shown
   * (that is where font.sh writes its error); stdout holds the XML dump and must never leak into
   * the message when stderr is empty.
   */
  static String restoreFailureMessage(String restoreRc, String stderr) {
    // v1.2.7 audit: font.sh stderr is untrusted device output; clean ANSI/bidi/controls first.
    String err = Diagnostics.tail(stderr == null ? "" : stderr, 300);
    return Lang.f("repo_restore_step_failed", restoreRc) + (err.isEmpty() ? "" : ": " + err);
  }

  // ---- helpers ----

  public static String sanitizeDisplayName(String raw) {
    if (raw == null || raw.trim().isEmpty()) return "custom.ttf";
    // v1.3.0 audit: the display name comes from the document provider; clean controls, ANSI
    // escapes, bidi/format characters and line separators (same rule as every other untrusted
    // string, Diagnostics.clean) before it is written into the line-based meta file, and keep "="
    // out of the value so "name=..." stays unambiguous.
    String s = Diagnostics.clean(raw).replace('=', ' ').trim();
    if (s.isEmpty()) return "custom.ttf";
    if (s.length() <= 80) return s;
    // v1.3.1 audit: a plain substring(0, 80) could cut an emoji/surrogate pair in half and write
    // a broken UTF-16 name into meta; drop the high half instead.
    int end = 80;
    if (Character.isHighSurrogate(s.charAt(end - 1))) end--;
    return s.substring(0, end).trim();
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
    // v1.2.9 (FontMM lesson: never truncate a file in place while it can be read/executed): the
    // script is written to a sibling .new file and renamed over the old one atomically, so a cold
    // boot hook running font.sh and this update can never see a half-written script.
    //
    // v1.3.1 audit: every step is now checked. Before, a failed/partial `cat` (disk full, kill)
    // fell through to `mv -f font.sh.new font.sh` and replaced the working script with a truncated
    // or empty one. Now a failed write removes .new and aborts before the rename, and a `mv`
    // failure keeps the old font.sh and removes the leftover .new.
    return "cat > "
        + path
        + ".new <<'"
        + marker
        + "'\n"
        + body
        + marker
        + "\n"
        + "if [ $? -ne 0 ]; then rm -f "
        + path
        + ".new; echo 'write failed: "
        + path
        + "' >&2; exit 12; fi\n"
        + "chmod 700 "
        + path
        + ".new 2>/dev/null\n"
        + "if [ $? -ne 0 ]; then rm -f "
        + path
        + ".new; exit 12; fi\n"
        + "mv -f "
        + path
        + ".new "
        + path
        + "\n"
        + "if [ $? -ne 0 ]; then rm -f "
        + path
        + ".new; exit 12; fi\n";
  }

  /**
   * Writes {@code content} to {@code path} with one or more small su scripts. Null = success.
   *
   * <p>v1.3.2 audit: a failure in the middle of a multi-chunk write used to leave the first
   * chunks of the target file on disk until a caller happened to clean it up. Every chunk
   * failure now removes the partial target before returning. Callers only pass stage/ or *.new
   * paths, so this can never delete a saved canonical font/XML/list.
   */
  String writeFileChunked(String path, String content, long timeoutSec) {
    for (String script : writeFileChunkScripts(path, content)) {
      RootRunner.Result rr = root.su(script, timeoutSec);
      if (!rr.ok()) {
        root.su("rm -f " + RootRunner.q(path) + " || true\n", 15);
        return rr.failureDetail();
      }
    }
    return null;
  }

  /**
   * Splits {@code content} into a list of shell scripts, each well below the kernel's 128KB limit
   * on a single exec argument. Running the scripts in order recreates the file byte-for-byte:
   * line-aligned chunks use quoted heredocs, overlong single lines (or a missing trailing newline)
   * use single-quoted {@code printf '%s'} pieces so no extra newline is ever added.
   */
  static List<String> writeFileChunkScripts(String path, String content) {
    String text = content == null ? "" : content;
    List<String> scripts = new ArrayList<>();
    StringBuilder chunk = new StringBuilder();
    int chunkBytes = 0;
    int i = 0;
    int n = text.length();
    while (i < n) {
      int nl = text.indexOf('\n', i);
      String line = nl < 0 ? text.substring(i) : text.substring(i, nl + 1);
      int lineBytes = utf8Len(line);
      boolean endsWithNewline = line.endsWith("\n");
      if (lineBytes > WRITE_CHUNK_BYTES || !endsWithNewline) {
        if (chunk.length() > 0) {
          scripts.add(heredocScript(path, chunk.toString(), scripts.isEmpty()));
          chunk.setLength(0);
          chunkBytes = 0;
        }
        scripts.addAll(printfScripts(path, line, scripts.isEmpty()));
      } else if (chunkBytes + lineBytes > WRITE_CHUNK_BYTES) {
        scripts.add(heredocScript(path, chunk.toString(), scripts.isEmpty()));
        chunk.setLength(0);
        chunkBytes = 0;
        chunk.append(line);
        chunkBytes = lineBytes;
      } else {
        chunk.append(line);
        chunkBytes += lineBytes;
      }
      i = nl < 0 ? n : nl + 1;
    }
    if (chunk.length() > 0) {
      scripts.add(heredocScript(path, chunk.toString(), scripts.isEmpty()));
    }
    if (scripts.isEmpty()) {
      scripts.add(": > " + RootRunner.q(path) + "\n");
    }
    return scripts;
  }

  private static String heredocScript(String path, String chunk, boolean first) {
    String marker = "PADFONT_EOF_" + Integer.toHexString(chunk.hashCode());
    while (chunk.contains(marker)) marker += "X";
    return "cat "
        + (first ? ">" : ">>")
        + " "
        + RootRunner.q(path)
        + " <<'"
        + marker
        + "'\n"
        + chunk
        + marker
        + "\n";
  }

  private static List<String> printfScripts(String path, String text, boolean first) {
    List<String> scripts = new ArrayList<>();
    boolean isFirst = first;
    int i = 0;
    int n = text.length();
    while (i < n) {
      StringBuilder piece = new StringBuilder();
      int bytes = 0;
      while (i < n) {
        int cp = text.codePointAt(i);
        int cc = Character.charCount(cp);
        int cpBytes = utf8LenOfCodePoint(cp);
        // Conservative escaped-size bound: a single quote becomes '"'"' (6 bytes incl. quotes).
        int add = cp == '\'' ? 6 : cpBytes;
        if (bytes + add > WRITE_CHUNK_BYTES / 2 && piece.length() > 0) break;
        piece.appendCodePoint(cp);
        bytes += add;
        i += cc;
      }
      String esc = piece.toString().replace("'", "'\"'\"'");
      scripts.add(
          "printf '%s' '"
              + esc
              + "' "
              + (isFirst ? ">" : ">>")
              + " "
              + RootRunner.q(path)
              + "\n");
      isFirst = false;
    }
    return scripts;
  }

  private static int utf8Len(String s) {
    int total = 0;
    for (int i = 0; i < s.length(); ) {
      int cp = s.codePointAt(i);
      total += utf8LenOfCodePoint(cp);
      i += Character.charCount(cp);
    }
    return total;
  }

  private static int utf8LenOfCodePoint(int cp) {
    if (cp <= 0x7F) return 1;
    if (cp <= 0x7FF) return 2;
    if (cp <= 0xFFFF) return 3;
    return 4;
  }

  /** Font target paths that font.sh reported as present on the device ({@code @@font:<path>}). */
  static Set<String> parseFontTargets(String dump) {
    Set<String> out = new LinkedHashSet<>();
    if (dump == null) return out;
    for (String line : dump.split("\n")) {
      String t = line.trim();
      if (t.startsWith("@@font:")) {
        String p = t.substring("@@font:".length()).trim();
        if (p.startsWith("/system/fonts/")) out.add(p);
      }
    }
    return out;
  }

  /**
   * Picks the font filename the patched {@code <family lang="ko">} should reference. It must be a
   * file that actually exists on the device and is bind-mounted, so the XML never points at a
   * missing font (which would render Korean text blank).
   */
  static String pickXmlFontTarget(String scope, Set<String> present) {
    if (present == null || present.isEmpty()) return null;
    if (FontInspector.SCOPE_KOREAN.equals(scope) && present.contains(KOREAN_ONLY_FONT_TARGET)) {
      return baseName(KOREAN_ONLY_FONT_TARGET);
    }
    for (String t : XML_FONT_PREFERENCE) {
      if (present.contains(t)) return baseName(t);
    }
    return null;
  }

  /** Font target paths to bind-mount for the chosen scope, restricted to files present on device. */
  static List<String> fontTargetsForScope(String scope, Set<String> present) {
    List<String> out = new ArrayList<>();
    if (present == null || present.isEmpty()) return out;
    if (FontInspector.SCOPE_KOREAN.equals(scope)) {
      String pick = pickXmlFontTarget(scope, present);
      if (pick != null) out.add("/system/fonts/" + pick);
      return out;
    }
    for (String t : LATIN_TARGETS) {
      if (present.contains(t)) out.add(t);
    }
    return out;
  }

  /** Builds a {@code src|dst} mounts.list body for font.sh. */
  static String buildMountsList(
      List<String> fontTargets,
      List<String> stagedKeys,
      String fontSrc,
      String xmlSrcDir,
      Map<String, String> xmlTargetPaths) {
    StringBuilder sb = new StringBuilder();
    for (String target : fontTargets) {
      sb.append(fontSrc).append('|').append(target).append('\n');
    }
    for (String key : stagedKeys) {
      String target = xmlTargetPaths.get(key);
      if (target == null) continue;
      sb.append(xmlSrcDir).append('/').append(key).append('|').append(target).append('\n');
    }
    return sb.toString();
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
