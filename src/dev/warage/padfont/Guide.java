// SPDX-License-Identifier: GPL-3.0-only
// PadFont — static content of the in-app guide: verified download links, the one-line Windows
// setup commands and the order of the step/FAQ text keys. Pure Java (no Android imports) so the
// whole guide can be checked on a desktop JVM by GuideTest.
package dev.warage.padfont;

/**
 * In-app guide data for PadFont.
 *
 * <p>Every URL here was checked against the official source and must only be changed together with
 * the README and the docs. The app has zero permissions (not even INTERNET), so the guide buttons
 * never download anything themselves — they only hand the URL to the browser via
 * {@code Intent.ACTION_VIEW}.
 */
public final class Guide {
  private Guide() {}

  /** GitHub repository and branch the one-line setup command pulls the script from. */
  public static final String REPO = "WaraGe/PadFont";

  public static final String BRANCH = "main";

  /** Path of the Windows PowerShell script inside the repository. */
  public static final String SCRIPT_NAME = "setup-windows.ps1";

  public static final String SCRIPT_PATH = "tools/" + SCRIPT_NAME;

  /** Raw URL of {@code tools/setup-windows.ps1} on the main branch. */
  public static final String SCRIPT_RAW_URL =
      "https://raw.githubusercontent.com/" + REPO + "/" + BRANCH + "/" + SCRIPT_PATH;

  /** Windows PowerShell one-liner: paste into PowerShell and press Enter. */
  public static final String SETUP_COMMAND = "irm " + SCRIPT_RAW_URL + " | iex";

  /** Windows Command Prompt (CMD) one-liner that launches PowerShell with the same command. */
  public static final String SETUP_COMMAND_CMD =
      "powershell -NoProfile -Command \"irm " + SCRIPT_RAW_URL + " | iex\"";

  /** Script output languages accepted by -Lang; anything else falls back to English. */
  public static final String[] SCRIPT_LANGS = {Lang.KO, Lang.EN, Lang.ZH, Lang.JA, Lang.RU, Lang.TH};

  /** Optional arguments accepted by the setup script (documented in the README). */
  public static final String[] SETUP_OPTIONS = {
    "-Lang <ko|en|zh|ja|ru|th>",
    "-InstallPadCTS",
    "-SkipKernelSU",
    "-SkipShizuku",
    "-SkipShark",
    "-IncludeShark",
    "-UsePlayStore",
    "-DryRun"
  };

  // ---- Verified links (used by the prepare buttons, the README and the setup script) ----

  public static final String URL_SHIZUKU_PLAY =
      "https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api";

  public static final String URL_SHIZUKU_GITHUB =
      "https://github.com/RikkaApps/Shizuku/releases/latest";

  /** KernelSU v3.3.1 is pinned: v3.3.2+ can break soft reboot on the OPD2515 kernel LKM. */
  public static final String URL_KERNELSU_331 =
      "https://github.com/tiann/KernelSU/releases/tag/v3.3.1";

  /** Shark-en temporary root pinned to v2.6.1 (the version verified in the DCInside guide). */
  public static final String URL_SHARK_EN =
      "https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1";

  public static final String URL_PADCTS = "https://github.com/WaraGe/PadCTS/releases/latest";

  public static final String URL_PADFONT = "https://github.com/WaraGe/PadFont/releases/latest";

  /** Original temporary-root guide on DCInside (OPD2515 ColorOS 17.0.1.201 CN). */
  public static final String URL_DCINSIDE =
      "https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504";

  public static final String URL_README = "https://github.com/WaraGe/PadFont#readme";

  /** Google's official ADB (platform-tools) zip for Windows, downloaded by the setup script. */
  public static final String URL_PLATFORM_TOOLS =
      "https://dl.google.com/android/repository/platform-tools-latest-windows.zip";

  /**
   * Setup command that forces the script's output language, e.g.
   * {@code iex "& { $(irm <url>) } -Lang ko"}. Unknown codes fall back to English.
   */
  public static String setupCommandWithLang(String lang) {
    String code = Lang.normalize(lang);
    if (code == null) code = Lang.EN;
    return "iex \"& { $(irm " + SCRIPT_RAW_URL + ") } -Lang " + code + "\"";
  }

  /** One quick-link button: a Lang label key and the verified URL it opens in the browser. */
  public static final class Link {
    public final String labelKey;
    public final String url;

    Link(String labelKey, String url) {
      this.labelKey = labelKey;
      this.url = url;
    }
  }

  /** Prepare-item buttons, shown in rows of two in the GUIDE card. */
  public static final Link[] LINKS = {
    new Link("guide_link_shizuku_play", URL_SHIZUKU_PLAY),
    new Link("guide_link_shizuku_github", URL_SHIZUKU_GITHUB),
    new Link("guide_link_kernelsu", URL_KERNELSU_331),
    new Link("guide_link_shark", URL_SHARK_EN),
    new Link("guide_link_padcts", URL_PADCTS),
    new Link("guide_link_padfont", URL_PADFONT),
    new Link("guide_link_dc", URL_DCINSIDE),
    new Link("guide_link_readme", URL_README),
  };

  /** Detailed beginner steps: {title key, body key}, in display order. */
  public static final String[][] STEPS = {
    {"guide_step1_title", "guide_step1_body"},
    {"guide_step2_title", "guide_step2_body"},
    {"guide_step3_title", "guide_step3_body"},
    {"guide_step4_title", "guide_step4_body"},
    {"guide_step5_title", "guide_step5_body"},
    {"guide_step6_title", "guide_step6_body"},
  };

  /** FAQ / caution entries (single Lang key each, "Q. ... A. ..." inside). */
  public static final String[] FAQ = {
    "guide_faq1",
    "guide_faq2",
    "guide_faq3",
    "guide_faq4",
    "guide_faq5",
    "guide_faq6",
    "guide_faq7",
    "guide_faq8",
  };

  /** "Good to know" notes from the original short guide, kept inside the FAQ section. */
  public static final String[] NOTES = {
    "guide_note1",
    "guide_note2",
    "guide_note3",
    "guide_note4",
    "guide_note5",
    // v1.2.9: OPD2515 17.0.2.300(CN01) (C.10) OTA re-check checklist (6 languages).
    "guide_ota_c10_note",
  };

  /**
   * v1.2.8 security (same rule as PadCTS v1.2.7 GuideLinks): a link handed to the browser must be
   * an absolute {@code https://} URL with a host and no whitespace, control or invisible format
   * characters. Unencrypted HTTP URLs, {@code javascript:}/{@code file:}/intent schemes, spaces and
   * bidi/zero-width characters are rejected before {@code Intent.ACTION_VIEW} is built.
   */
  public static boolean isWebUrl(String url) {
    if (url == null) return false;
    String u = url.trim();
    if (u.length() < 9 || !u.equals(url) || !u.regionMatches(true, 0, "https://", 0, 8)) {
      return false;
    }
    for (int i = 0; i < u.length(); i++) {
      char ch = u.charAt(i);
      if (ch <= 0x20 || ch == 0x7f) return false;
      if (Character.getType(ch) == Character.FORMAT || Character.isWhitespace(ch)) return false;
      if (Character.isSpaceChar(ch)) return false;
    }
    String rest = u.substring(8);
    int end = rest.length();
    for (char stop : new char[] {'/', '?', '#'}) {
      int k = rest.indexOf(stop);
      if (k >= 0 && k < end) end = k;
    }
    String host = rest.substring(0, end);
    if (host.isEmpty() || host.indexOf('@') >= 0) return false;
    int colon = host.indexOf(':');
    if (colon >= 0) {
      String port = host.substring(colon + 1);
      if (!"443".equals(port)) return false;
      host = host.substring(0, colon);
    }
    return !host.isEmpty() && host.indexOf('.') > 0 && !host.startsWith(".") && !host.endsWith(".");
  }
}
