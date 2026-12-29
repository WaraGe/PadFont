// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Desktop JVM tests for the in-app guide data (Guide): verified https links only, the Windows
 * PowerShell one-liner points at the real script path in this repository, every guide text key
 * exists in all six languages, and the step / FAQ lists are complete and well-formed.
 */
public final class GuideTest {
  private static int checks = 0;

  public static void main(String[] args) {
    // ---- 1. Repository + setup command ----
    check("WaraGe/PadFont".equals(Guide.REPO), "repo is WaraGe/PadFont");
    check("main".equals(Guide.BRANCH), "branch is main");
    check("setup-windows.ps1".equals(Guide.SCRIPT_NAME), "script name");
    check("tools/setup-windows.ps1".equals(Guide.SCRIPT_PATH), "script path is tools/setup-windows.ps1");
    check(
        "https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1"
            .equals(Guide.SCRIPT_RAW_URL),
        "script raw URL");
    check(
        ("irm " + Guide.SCRIPT_RAW_URL + " | iex").equals(Guide.SETUP_COMMAND),
        "SETUP_COMMAND is irm <raw url> | iex");
    check(Guide.SETUP_COMMAND.startsWith("irm "), "command starts with irm");
    check(Guide.SETUP_COMMAND.endsWith(" | iex"), "command ends with | iex");
    check(Guide.SCRIPT_RAW_URL.endsWith(".ps1"), "raw URL ends with .ps1");

    // ---- 2. Verified URLs (only these official hosts) ----
    Set<String> allowedHosts = new HashSet<>(
        Arrays.asList(
            "play.google.com",
            "github.com",
            "raw.githubusercontent.com",
            "gall.dcinside.com",
            "dl.google.com"));
    String[] urls = {
      Guide.SCRIPT_RAW_URL,
      Guide.URL_SHIZUKU_PLAY,
      Guide.URL_SHIZUKU_GITHUB,
      Guide.URL_KERNELSU_331,
      Guide.URL_SHARK_EN,
      Guide.URL_PADCTS,
      Guide.URL_PADFONT,
      Guide.URL_DCINSIDE,
      Guide.URL_README,
      Guide.URL_PLATFORM_TOOLS,
    };
    for (String u : urls) {
      check(u != null && u.startsWith("https://"), "https URL: " + u);
      String host = hostOf(u);
      check(allowedHosts.contains(host), "allowed host for " + u + " (got " + host + ")");
      check(!u.contains(" "), "no spaces in URL: " + u);
    }
    check(
        "https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api"
            .equals(Guide.URL_SHIZUKU_PLAY),
        "Shizuku Play Store URL");
    check(
        "https://github.com/RikkaApps/Shizuku/releases/latest".equals(Guide.URL_SHIZUKU_GITHUB),
        "Shizuku GitHub latest URL");
    check(
        "https://github.com/tiann/KernelSU/releases/tag/v3.3.1".equals(Guide.URL_KERNELSU_331),
        "KernelSU v3.3.1 pinned URL");
    check(
        "https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1".equals(Guide.URL_SHARK_EN),
        "Shark-en v2.6.1 pinned URL");
    check(
        "https://github.com/WaraGe/PadCTS/releases/latest".equals(Guide.URL_PADCTS),
        "PadCTS latest URL");
    check(
        "https://github.com/WaraGe/PadFont/releases/latest".equals(Guide.URL_PADFONT),
        "PadFont latest URL");
    check(
        "https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504"
            .equals(Guide.URL_DCINSIDE),
        "DCInside original guide URL");
    check("https://github.com/WaraGe/PadFont#readme".equals(Guide.URL_README), "README URL");
    check(
        "https://dl.google.com/android/repository/platform-tools-latest-windows.zip"
            .equals(Guide.URL_PLATFORM_TOOLS),
        "Google Platform Tools (Windows) URL");

    // ---- 3. Prepare-item links ----
    check(Guide.LINKS.length == 8, "eight prepare-item links (got " + Guide.LINKS.length + ")");
    Set<String> linkUrls = new LinkedHashSet<>();
    Set<String> linkLabels = new LinkedHashSet<>();
    for (Guide.Link l : Guide.LINKS) {
      check(l != null && l.url != null && l.url.startsWith("https://"), "link url https: " + l.url);
      check(l.labelKey != null && Lang.hasKey(l.labelKey), "link label key exists: " + l.labelKey);
      check(linkUrls.add(l.url), "link URL is unique: " + l.url);
      check(linkLabels.add(l.labelKey), "link label key is unique: " + l.labelKey);
      check(allowedHosts.contains(hostOf(l.url)), "link host allowed: " + l.url);
    }
    check(linkUrls.contains(Guide.URL_KERNELSU_331), "links include KernelSU v3.3.1");
    check(linkUrls.contains(Guide.URL_SHARK_EN), "links include Shark-en v2.6.1");
    check(
        Lang.t("en", "guide_link_shark").contains("Shark-en v2.6.1")
            && Lang.t("ko", "guide_link_shark").contains("Shark-en v2.6.1")
            && Lang.t("zh", "guide_link_shark").contains("Shark-en v2.6.1")
            && Lang.t("ja", "guide_link_shark").contains("Shark-en v2.6.1")
            && Lang.t("ru", "guide_link_shark").contains("Shark-en v2.6.1")
            && Lang.t("th", "guide_link_shark").contains("Shark-en v2.6.1"),
        "guide_link_shark names Shark-en v2.6.1 in all six languages");
    check(linkUrls.contains(Guide.URL_SHIZUKU_GITHUB), "links include Shizuku GitHub");
    check(linkUrls.contains(Guide.URL_SHIZUKU_PLAY), "links include Shizuku Play");
    check(linkUrls.contains(Guide.URL_PADCTS), "links include PadCTS latest");
    check(linkUrls.contains(Guide.URL_PADFONT), "links include PadFont latest");
    check(linkUrls.contains(Guide.URL_DCINSIDE), "links include the DCInside guide");
    check(linkUrls.contains(Guide.URL_README), "links include the GitHub README");

    // ---- 4. Steps, FAQ, notes, options ----
    check(Guide.STEPS.length == 6, "six detailed steps");
    for (int i = 0; i < Guide.STEPS.length; i++) {
      String[] step = Guide.STEPS[i];
      check(step != null && step.length == 2, "step " + (i + 1) + " has title + body keys");
      check(Lang.hasKey(step[0]), "step title key exists: " + step[0]);
      check(Lang.hasKey(step[1]), "step body key exists: " + step[1]);
      check(!step[0].equals(step[1]), "step title/body keys differ");
      String title = Lang.t("ko", step[0]);
      check(title.startsWith(String.valueOf(i + 1) + "."), "ko step title starts with number: " + title);
    }
    check(Guide.FAQ.length == 8, "eight FAQ entries");
    Set<String> faqKeys = new LinkedHashSet<>();
    for (String key : Guide.FAQ) {
      check(Lang.hasKey(key), "FAQ key exists: " + key);
      check(faqKeys.add(key), "FAQ key unique: " + key);
    }
    check(Guide.NOTES.length == 6, "five original notes kept + v1.2.9 OPD2515 C.10 OTA note");
    for (String key : Guide.NOTES) {
      check(Lang.hasKey(key), "note key exists: " + key);
    }
    for (String code : Lang.CODES) {
      check(
          Lang.t(code, "guide_ota_c10_note").contains("OPD2515 17.0.2.300(CN01)"),
          "guide_ota_c10_note names the OPD2515 17.0.2.300(CN01) OTA in " + code);
    }
    check(Guide.SETUP_OPTIONS.length >= 5, "setup options documented");
    Set<String> opts = new HashSet<>(Arrays.asList(Guide.SETUP_OPTIONS));
    for (String o : new String[] {
      "-InstallPadCTS", "-SkipKernelSU", "-SkipShizuku", "-SkipShark", "-IncludeShark",
      "-UsePlayStore", "-DryRun"
    }) {
      check(opts.contains(o), "setup option listed: " + o);
    }
    check(Guide.SETUP_OPTIONS[0].startsWith("-Lang"), "-Lang option is listed first");
    for (String o : Guide.SETUP_OPTIONS) {
      check(o.startsWith("-") && o.length() > 1, "option looks like a switch: " + o);
    }

    // ---- 4b. Windows PowerShell + CMD commands and -Lang examples ----
    check(
        "powershell -NoProfile -Command \"irm "
            .concat(Guide.SCRIPT_RAW_URL)
            .concat(" | iex\"")
            .equals(Guide.SETUP_COMMAND_CMD),
        "SETUP_COMMAND_CMD wraps the PowerShell one-liner for Command Prompt");
    check(Guide.SETUP_COMMAND_CMD.startsWith("powershell -NoProfile -Command \""),
        "CMD command launches Windows PowerShell");
    check(Guide.SETUP_COMMAND_CMD.contains(Guide.SETUP_COMMAND), "CMD command embeds SETUP_COMMAND");
    check(
        Arrays.equals(
            Guide.SCRIPT_LANGS, new String[] {"ko", "en", "zh", "ja", "ru", "th"}),
        "six script languages ko/en/zh/ja/ru/th");
    for (String code : Guide.SCRIPT_LANGS) {
      String cmd = Guide.setupCommandWithLang(code);
      check(cmd.startsWith("iex \"& { $(irm "), "lang command starts with iex & { $(irm: " + cmd);
      check(cmd.endsWith(" -Lang " + code + "\""), "lang command passes -Lang " + code + ": " + cmd);
      check(cmd.contains(Guide.SCRIPT_RAW_URL), "lang command embeds the script URL");
    }
    check(Guide.setupCommandWithLang("fr").endsWith("-Lang en\""), "unknown lang falls back to en");
    check(Guide.setupCommandWithLang(null).endsWith("-Lang en\""), "null lang falls back to en");
    check(Guide.setupCommandWithLang("zh-CN").endsWith("-Lang zh\""), "zh-CN normalizes to zh");
    check(
        Lang.t("ko", "guide_pc_lang_note").contains("%1$s"),
        "guide_pc_lang_note carries the -Lang example placeholder");
    check(
        Lang.t("en", "guide_pc_copy_cmd").contains("CMD"),
        "guide_pc_copy_cmd names the CMD copy action");
    check(
        Lang.t("ko", "guide_faq8").contains("safecenter_system_optimization"),
        "ko guide_faq8 says PadFont never edits safecenter_system_optimization");
    check(
        Lang.t("en", "guide_faq8").contains("never disables Breeno"),
        "en guide_faq8 says PadFont never disables Breeno / changes the assistant");

    // ---- 5. Every guide text key is translated in all six languages ----
    String[] guideKeys = guideTextKeys();
    check(guideKeys.length >= 40, "guide has a full set of text keys (" + guideKeys.length + ")");
    for (String key : guideKeys) {
      check(Lang.hasKey(key), "guide text key exists: " + key);
      for (String code : Lang.CODES) {
        String v = Lang.raw(code, key);
        check(v != null && !v.trim().isEmpty(), code + " " + key + " non-empty");
      }
      String ko = Lang.raw("ko", key);
      String en = Lang.raw("en", key);
      // "GitHub README" is a product name and stays identical in every language.
      if (!"guide_link_readme".equals(key)) {
        check(!ko.equals(en), "ko differs from en: " + key);
      }
      // FAQ entries carry both a question and an answer, and step bodies are sentences.
      if (key.matches("guide_faq[0-9]+")) {
        for (String code : Lang.CODES) {
          String v = Lang.raw(code, key);
          check(v.contains("Q.") && v.contains("A."), code + " " + key + " has Q. and A.");
          check(v.contains("\n"), code + " " + key + " has a line break between Q and A");
        }
      }
    }
    check("사용 설명서".equals(Lang.t("ko", "guide_title")), "ko guide_title");
    check("User guide".equals(Lang.t("en", "guide_title")), "en guide_title");
    check(
        Lang.t("en", "guide_diff_text").contains("Zygisk Next"),
        "en guide_diff_text mentions Zygisk Next (no hooks)");
    check(
        Lang.t("ko", "guide_diff_text").contains("Shark-en → KernelSU → PadFont"),
        "ko guide_diff_text describes the re-apply order");
    check(
        Lang.t("en", "guide_pc_manual").contains("tablet"),
        "en guide_pc_manual explains what must be tapped on the tablet");
    check(
        Lang.t("en", "guide_perm_note").contains("INTERNET"),
        "en guide_perm_note honestly states zero permissions");
    check(
        Lang.t("en", "guide_faq1").contains("v3.3.1"),
        "en guide_faq1 warns to stay on KernelSU v3.3.1");
    check(
        Lang.t("ko", "guide_faq4").contains("연타"),
        "ko guide_faq4 warns not to tap repeatedly after a failed root");

    System.out.println("PASS: Guide JVM tests (" + checks + " checks)");
  }

  private static String[] guideTextKeys() {
    Set<String> keys = new LinkedHashSet<>();
    keys.add("guide_title");
    keys.add("guide_summary");
    keys.add("guide_diff_title");
    keys.add("guide_diff_text");
    keys.add("guide_req_title");
    keys.add("guide_perm_note");
    keys.add("guide_link_copied");
    keys.add("guide_steps_title");
    keys.add("guide_pc_title");
    keys.add("guide_pc_desc");
    keys.add("guide_pc_copy");
    keys.add("guide_pc_copy_cmd");
    keys.add("guide_pc_cmd_desc");
    keys.add("guide_pc_lang_note");
    keys.add("guide_pc_copied");
    keys.add("guide_pc_copied_cmd");
    keys.add("guide_pc_manual");
    keys.add("guide_faq_title");
    keys.add("guide_more");
    for (Guide.Link l : Guide.LINKS) keys.add(l.labelKey);
    for (String[] step : Guide.STEPS) {
      keys.add(step[0]);
      keys.add(step[1]);
    }
    for (String k : Guide.FAQ) keys.add(k);
    for (String k : Guide.NOTES) keys.add(k);
    return keys.toArray(new String[0]);
  }

  private static String hostOf(String url) {
    int i = url.indexOf("://");
    if (i < 0) return "";
    String rest = url.substring(i + 3);
    int slash = rest.indexOf('/');
    String host = slash < 0 ? rest : rest.substring(0, slash);
    int hash = host.indexOf('#');
    return hash < 0 ? host : host.substring(0, hash);
  }

  private static void check(boolean ok, String label) {
    checks++;
    if (!ok) throw new AssertionError("FAILED: " + label);
  }
}
