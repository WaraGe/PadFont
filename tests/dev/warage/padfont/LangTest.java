// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Desktop JVM tests for PadFont's pure-Java localization (Lang): language codes, device-locale
 * matching, English fallback for unsupported locales, stored-preference priority and the 6-language
 * string table (no missing keys, no empty strings, placeholder parity).
 */
public final class LangTest {
  private static int checks = 0;

  public static void main(String[] args) throws Exception {
    // ---- 1. Supported languages ----
    check(Lang.CODES.length == 6, "six supported languages");
    check(Arrays.equals(Lang.CODES, new String[] {"ko", "en", "zh", "ja", "ru", "th"}),
        "language codes ko/en/zh/ja/ru/th in picker order");
    check(Arrays.equals(Lang.NATIVE_NAMES,
            new String[] {"한국어", "English", "中文", "日本語", "Русский", "ไทย"}),
        "native language names");
    check(Lang.PREFS.equals("ui") && Lang.KEY.equals("lang") && Lang.AUTO.equals("system"),
        "SharedPreferences file/key and auto value");

    // ---- 2. Locale matching for the six supported languages ----
    check("ko".equals(Lang.matchLocale("ko")), "ko");
    check("ko".equals(Lang.matchLocale("ko-KR")), "ko-KR -> ko");
    check("ko".equals(Lang.matchLocale("ko_KR")), "ko_KR -> ko");
    check("en".equals(Lang.matchLocale("en")), "en");
    check("en".equals(Lang.matchLocale("en-US")), "en-US -> en");
    check("en".equals(Lang.matchLocale("en-GB")), "en-GB -> en");
    check("zh".equals(Lang.matchLocale("zh")), "zh");
    check("zh".equals(Lang.matchLocale("zh-CN")), "zh-CN -> zh");
    check("zh".equals(Lang.matchLocale("zh-TW")), "zh-TW -> zh");
    check("zh".equals(Lang.matchLocale("zh-Hans-CN")), "zh-Hans-CN -> zh");
    check("zh".equals(Lang.matchLocale("zh-Hant")), "zh-Hant -> zh");
    check("zh".equals(Lang.matchLocale("zh_CN")), "zh_CN -> zh");
    check("ja".equals(Lang.matchLocale("ja")), "ja");
    check("ja".equals(Lang.matchLocale("ja-JP")), "ja-JP -> ja");
    check("ru".equals(Lang.matchLocale("ru-RU")), "ru-RU -> ru");
    check("th".equals(Lang.matchLocale("th-TH")), "th-TH -> th");

    // ---- 3. Unsupported device locales always fall back to English ----
    String[] unsupported = {
      "fr", "fr-FR", "de", "de-DE", "es-ES", "vi-VN", "ar", "ar-EG", "pt-BR", "it-IT",
      "nl-NL", "pl-PL", "tr-TR", "id-ID", "hi-IN", "fil-PH", "uk-UA", "sv-SE", "system", "und",
      "", "   ", null, "-", "zz-ZZ"
    };
    for (String tag : unsupported) {
      check("en".equals(Lang.matchLocale(tag)),
          "unsupported device locale '" + tag + "' -> en (got " + Lang.matchLocale(tag) + ")");
    }

    // ---- 4. Stored preference priority (SharedPreferences-backed Store) ----
    MapStore manualKo = new MapStore().put(Lang.KEY, "ko");
    check("ko".equals(Lang.resolveFrom(manualKo, "en-US")),
        "manual ko wins over en-US device");
    check("ko".equals(Lang.resolveFrom(manualKo, "ja-JP")),
        "manual ko wins over ja-JP device");
    check("ko".equals(Lang.resolveFrom(manualKo, "fr-FR")),
        "manual ko wins over unsupported fr-FR device");
    MapStore manualEn = new MapStore().put(Lang.KEY, "en");
    check("en".equals(Lang.resolveFrom(manualEn, "ko-KR")),
        "manual en wins over ko-KR device");
    for (String code : new String[] {"zh", "ja", "ru", "th"}) {
      MapStore st = new MapStore().put(Lang.KEY, code);
      check(code.equals(Lang.resolveFrom(st, "en-US")),
          "manual " + code + " wins over en-US device");
      check(code.equals(Lang.resolveFrom(st, "ko-KR")),
          "manual " + code + " wins over ko-KR device");
      check(code.equals(Lang.resolve(code, "ko-KR")), "resolve(" + code + ") manual");
    }
    check("zh".equals(Lang.resolveFrom(new MapStore().put(Lang.KEY, "zh-TW"), "en-US")),
        "stored zh-TW normalizes to zh");
    check(Lang.selectedValue(new MapStore().put(Lang.KEY, "zh-TW")).equals("zh"),
        "selectedValue normalizes zh-TW to zh");

    // Missing / blank / system / unknown stored values follow the device locale.
    MapStore missing = new MapStore();
    check(Lang.AUTO.equals(Lang.selectedValue(missing)), "missing stored value -> system");
    check("ko".equals(Lang.resolveFrom(missing, "ko-KR")), "missing + ko-KR -> ko");
    check("ja".equals(Lang.resolveFrom(missing, "ja-JP")), "missing + ja-JP -> ja");
    check("zh".equals(Lang.resolveFrom(missing, "zh-CN")), "missing + zh-CN -> zh");
    check("ru".equals(Lang.resolveFrom(missing, "ru-RU")), "missing + ru-RU -> ru");
    check("th".equals(Lang.resolveFrom(missing, "th-TH")), "missing + th-TH -> th");
    check("en".equals(Lang.resolveFrom(missing, "fr-FR")), "missing + fr-FR -> en");
    check("en".equals(Lang.resolveFrom(missing, "de-DE")), "missing + de-DE -> en");
    check("en".equals(Lang.resolveFrom(missing, null)), "missing + null locale -> en");
    for (String auto : new String[] {"system", "SYSTEM", "", "  ", null, "bogus", "fr"}) {
      MapStore st = new MapStore().put(Lang.KEY, auto);
      check(Lang.AUTO.equals(Lang.selectedValue(st)),
          "stored '" + auto + "' treated as system");
      check("ko".equals(Lang.resolveFrom(st, "ko-KR")),
          "stored '" + auto + "' + ko-KR -> ko");
      check("en".equals(Lang.resolveFrom(st, "vi-VN")),
          "stored '" + auto + "' + vi-VN -> en");
    }
    check("en".equals(Lang.resolveFrom(null, "fr-FR")), "null store + fr-FR -> en");
    check("en".equals(Lang.resolveFrom(null, null)), "null store + null locale -> en");
    check("ja".equals(Lang.resolve("system", "ja-JP")), "resolve(system, ja-JP) -> ja");
    check("en".equals(Lang.resolve("system", "ar-EG")), "resolve(system, ar-EG) -> en");
    check("en".equals(Lang.resolve(null, null)), "resolve(null, null) -> en");

    // saveSelection writes normalized picker values ("system" for auto/unknown).
    MapStore saved = new MapStore();
    Lang.saveSelection(saved, "th");
    check("th".equals(saved.get(Lang.KEY)) && "th".equals(Lang.resolveFrom(saved, "ko-KR")),
        "saveSelection(th) persists manual th");
    Lang.saveSelection(saved, "system");
    check("system".equals(saved.get(Lang.KEY)), "saveSelection(system) stores auto");
    Lang.saveSelection(saved, "bogus");
    check("system".equals(saved.get(Lang.KEY)), "saveSelection(unknown) falls back to auto");
    Lang.saveSelection(saved, null);
    check("system".equals(saved.get(Lang.KEY)), "saveSelection(null) stores auto");
    Lang.saveSelection(null, "ko");
    check(true, "saveSelection tolerates null store");

    // ---- 5. String table: all keys present, no empty strings, placeholder parity ----
    String[] keys = Lang.allKeys();
    check(keys.length == Lang.keyCount() && keys.length >= 200,
        "key table has a full set (" + keys.length + " keys)");
    Set<String> unique = new LinkedHashSet<>(Arrays.asList(keys));
    check(unique.size() == keys.length, "every key is unique");
    Pattern placeholder = Pattern.compile("%(?:\\d+\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?[a-zA-Z%]");
    int missingCount = 0;
    int emptyCount = 0;
    int placeholderMismatch = 0;
    for (String key : keys) {
      check(Lang.hasKey(key), "hasKey " + key);
      String ko = Lang.raw("ko", key);
      List<String> koPh = placeholders(placeholder, ko);
      for (String code : Lang.CODES) {
        String v = Lang.t(code, key);
        if (v == null || v.equals(key)) {
          missingCount++;
        } else if (v.trim().isEmpty()) {
          emptyCount++;
        } else if (!placeholders(placeholder, v).equals(koPh)) {
          placeholderMismatch++;
        }
      }
    }
    check(missingCount == 0,
        "no missing keys in any of the 6 languages (missing=" + missingCount + ")");
    check(emptyCount == 0,
        "no empty strings in any of the 6 languages (empty=" + emptyCount + ")");
    check(placeholderMismatch == 0,
        "placeholders match across all 6 languages (mismatch=" + placeholderMismatch + ")");
    for (String code : Lang.CODES) {
      int perLang = 0;
      for (String key : keys) {
        String v = Lang.raw(code, key);
        check(v != null && !v.trim().isEmpty(), code + " " + key + " non-empty");
        perLang++;
      }
      check(perLang == keys.length, code + " has every key (" + perLang + ")");
    }
    check(Lang.hasKey("lang_title") && !Lang.hasKey("no_such_key_xyz"), "hasKey unknown false");
    check("no_such_key_xyz".equals(Lang.t("no_such_key_xyz")),
        "unknown key returns the key itself");

    // Every language's table is distinct from English for at least most keys (actually translated).
    int translatedEn = 0;
    int translatedKo = 0;
    for (String key : keys) {
      if (!Lang.raw("en", key).equals(Lang.raw("ko", key))) translatedKo++;
      if (!Lang.raw("en", key).equals(Lang.raw("ja", key))) translatedEn++;
    }
    check(translatedKo > keys.length * 3 / 4, "Korean table differs from English");
    check(translatedEn > keys.length * 3 / 4, "Japanese table differs from English");

    // ---- 6. Active-language switching and formatting ----
    check("ko".equals(Lang.current()), "default active language is Korean");
    Lang.setActive("en");
    check("en".equals(Lang.current()), "setActive(en)");
    check("Language".equals(Lang.t("lang_title")), "en lang_title");
    check("Temporary root (su)".equals(Readiness.label(Readiness.ITEM_ROOT)),
        "en readiness root label");
    check("Korean + English".equals(FontInspector.scopeLabel(FontInspector.SCOPE_ALL)),
        "en scope label");
    check("Amber".equals(IconChoice.labelFor("amber")), "en icon label");
    check("Amber".equals(Lang.t("en", "icon_amber")), "explicit en icon label");
    check("1/4 ready".equals(Lang.f("summary_ready_badge", 1, 4)), "en formatted badge");
    Lang.setActive("ja");
    check("言語".equals(Lang.t("lang_title")), "ja lang_title");
    check("アンバー".equals(IconChoice.labelFor("amber")), "ja icon label");
    Lang.setActive("zh-CN");
    check("zh".equals(Lang.current()) && "语言".equals(Lang.t("lang_title")),
        "zh-CN switches to zh");
    check("仅英文".equals(Lang.t("zh", "scope_latin")), "zh scope label");
    Lang.setActive("ru");
    check("Язык".equals(Lang.t("lang_title")), "ru lang_title");
    Lang.setActive("th");
    check("ภาษา".equals(Lang.t("lang_title")), "th lang_title");
    Lang.setActive("fr");
    check("en".equals(Lang.current()), "setActive(unsupported) falls back to en");
    Lang.setActive(null);
    check("en".equals(Lang.current()), "setActive(null) falls back to en");
    Lang.setActive("ko");
    check("ko".equals(Lang.current()) && "언어".equals(Lang.t("lang_title")), "back to ko");
    check("1/4 준비됨".equals(Lang.f("summary_ready_badge", 1, 4)), "ko formatted badge");
    check("%1$s · %2$s".length() > 0 && Lang.format("en", "family_label", "Noto").equals("Family · Noto"),
        "explicit en format");

    // ---- 7. Locale-neutral lookups: native names and raw ----
    check("한국어".equals(Lang.nativeName("ko")) && "English".equals(Lang.nativeName("en"))
            && "中文".equals(Lang.nativeName("zh")) && "日本語".equals(Lang.nativeName("ja"))
            && "Русский".equals(Lang.nativeName("ru")) && "ไทย".equals(Lang.nativeName("th")),
        "native names by code");
    check(Lang.nativeName("fr") == null && Lang.nativeName(null) == null, "nativeName unknown null");
    check(Lang.raw("en", "lang_auto") != null && Lang.raw("fr", "lang_auto").equals(Lang.raw("en", "lang_auto")),
        "raw unknown language falls back to en");

    // ---- 8. Localized model messages change with the active language ----
    FontRepository.Status st = new FontRepository.Status();
    st.rootOk = false;
    Readiness.Callout rootCallout = Readiness.callout(Readiness.ITEM_ROOT, st);
    check(rootCallout.title.contains("임시 루팅"), "ko root callout");
    Lang.setActive("en");
    check(Readiness.callout(Readiness.ITEM_ROOT, st).title.contains("Temporary root"),
        "en root callout");
    check(Readiness.overall(st, false).badge.endsWith("action needed"),
        "en summary action badge");
    check(FontInspector.compatibilityError(
                new FontInspector.Info("TTF", "", false, false, false, true, 100),
                FontInspector.SCOPE_ALL)
            .contains("English only"),
        "en compatibility error");
    RootRunner.Result timeout = new RootRunner.Result(true, null, -1, true, "", "");
    check(timeout.failureDetail().contains("timeout"), "en RootRunner timeout message");
    check(FontRepository.restoreFailureMessage("1", "").startsWith("Failed to remove"),
        "en restore failure message");
    Lang.setActive("ko");
    check(timeout.failureDetail().contains("시간 초과"), "ko RootRunner timeout message restored");
    check(FontRepository.restoreFailureMessage("1", "").equals("이전 임시 마운트 해제 실패 (restore exit 1)"),
        "ko restore failure message restored");

    // ---- 9. v1.1.5: 6-language formatting, call-site arity, fixed-width label budget ----
    // 9a. Every placeholder string formats cleanly for dummy arguments in all six languages:
    // no leftover %1$s / {1} shown to the user when the arguments are passed.
    Pattern leftSpec = Pattern.compile("%\\d+\\$|\\{\\d+\\}");
    int formatLeaks = 0;
    int formatted = 0;
    for (String key : keys) {
      for (String code : Lang.CODES) {
        String pattern = Lang.t(code, key);
        int max = maxPlaceholder(pattern);
        if (max <= 0) continue;
        String out = Lang.format(code, key, dummyArgs(pattern, max));
        formatted++;
        // A formatting failure inside Lang.format returns the raw pattern, still containing %.
        // A single trailing '%' is the percent sign itself (glass_value: "%1$d%%" -> "42%").
        String checkOut = out.endsWith("%") ? out.substring(0, out.length() - 1) : out;
        // v1.2.9: an escaped literal percent (%%) legitimately stays in the output (e.g. "1%%" → "1%");
        // only an unescaped stray % (String.format would have thrown and returned the pattern) is a leak.
        boolean literalPercent = pattern.contains("%%");
        if (leftSpec.matcher(checkOut).find()
            || (!literalPercent && checkOut.contains("%"))
            || out.equals(pattern)) formatLeaks++;
      }
    }
    check(formatLeaks == 0 && formatted >= 6 * 30,
        "every placeholder string formats cleanly in all 6 languages (" + formatted + " checks, leaks="
            + formatLeaks + ")");

    // v1.3.2 (PadCTS v1.3.3 cross-patch audit): Lang.format is single-pass — an argument value
    // that looks like another placeholder ("%2$s", "%1$s", "%s", "{2}") is printed verbatim and
    // is never re-scanned/expanded by the next substitution (template re-substitution blocked).
    String singlePassMulti = Lang.format("ko", "dialog_apply_message", "%2$s", "B");
    check("Family · %2$s".equals(Lang.format("en", "family_label", "%2$s"))
            && "Family · %1$s".equals(Lang.format("en", "family_label", "%1$s"))
            && "패밀리 · %s".equals(Lang.format("ko", "family_label", "%s"))
            && "Family · {2}".equals(Lang.format("en", "family_label", "{2}")),
        "v1.3.2: Lang.format is single-pass — placeholder-like argument text is never re-expanded");
    check(singlePassMulti.startsWith("%2$s (B)")
            && !singlePassMulti.contains("%1$s")
            && singlePassMulti.contains("\n\n"),
        "v1.3.2: Lang.format never re-expands a substituted placeholder even with several arguments");
    check("100%".equals(Lang.format("ko", "glass_value", 100))
            && "0%".equals(Lang.format("en", "glass_value", 0))
            && Lang.format("ko", "family_label", "A").equals("패밀리 · A")
            && "%1$d%%".equals(Lang.format("ko", "glass_value", "50%")),
        "v1.3.2 audit: normal substitution and literal %% still work after the single-pass check "
            + "(a bad argument type returns the raw pattern safely)");

    // 9b. Every Lang.f("key", ...) call site in the app passes as many arguments as the pattern
    // needs in every language — a missing argument used to make String.format throw and
    // Lang.format silently return the raw "%1$s" pattern.
    int[] scanned = scanLangCalls();
    check(scanned[1] == 0,
        "all " + scanned[0] + " Lang.f/format call sites pass enough arguments in all 6 languages (mismatches="
            + scanned[1] + ")");
    check(scanned[0] >= 50, "scanned Lang.f/format call sites (" + scanned[0] + ")");

    // 9c. ThemeMode x IconChoice x Tabs x GlassLevel x Lang: all 6 languages resolve to real
    // labels, formatted strings carry no placeholder, and single-line fixed-width labels fit
    // their cells at the smallest supported tablet width (600 dp).
    final float iconCellDp = (600f - 2f * 28f - 2f * 18f - 8f) / 5f;
    final float tabCellDp = Math.min(520f, 600f - 40f) / 3f;
    int overBudget = 0;
    String worst = "";
    int combinationBad = 0;
    for (String code : Lang.CODES) {
      Lang.setActive(code);
      for (String mode : ThemeMode.ALL) {
        String label = ThemeMode.labelFor(mode);
        if (label == null || label.equals(ThemeMode.labelKey(mode)) || label.trim().isEmpty()) {
          combinationBad++;
        }
      }
      for (String glassKey :
          new String[] {"glass_title", "glass_summary", "glass_slider_desc", "glass_slider_hint"}) {
        String label = Lang.t(code, glassKey);
        if (label == null || label.trim().isEmpty() || label.equals(glassKey)) combinationBad++;
      }
      String glassValue = Lang.format(code, "glass_value", 42);
      if (!"42%".equals(glassValue)) combinationBad++;
      for (String popupKey : new String[] {"update_launch_popup", "update_launch_popup_desc"}) {
        String label = Lang.t(code, popupKey);
        if (label == null || label.trim().isEmpty() || label.equals(popupKey)) combinationBad++;
      }
      for (IconChoice.Option o : IconChoice.OPTIONS) {
        String label = IconChoice.labelFor(o.id);
        if (label == null || label.equals(o.labelKey) || label.trim().isEmpty()) combinationBad++;
        String toast = Lang.f("icon_switched_toast", label);
        if (leftSpec.matcher(toast).find() || !toast.contains(label)) combinationBad++;
        double width = estWidthDp(label, 12f);
        if (width > iconCellDp) {
          overBudget++;
          worst = code + ":" + label;
        }
      }
      for (Tabs.Tab t : Tabs.TABS) {
        String label = Tabs.labelFor(t.id);
        if (label == null || label.equals(t.labelKey) || label.trim().isEmpty()) combinationBad++;
        double width = estWidthDp(label, 11f);
        if (width > tabCellDp) {
          overBudget++;
          worst = code + ":" + label;
        }
      }
    }
    Lang.setActive("ko");
    check(combinationBad == 0,
        "ThemeMode / IconChoice / GlassLevel labels resolve in all 6 languages (bad=" + combinationBad + ")");
    check(overBudget == 0,
        "icon (5-up, 12sp, " + Math.round(iconCellDp) + "dp cell) and tab (3-up, 11sp, "
            + Math.round(tabCellDp) + "dp cell) labels fit in all 6 languages"
            + (overBudget > 0 ? " — over: " + worst : ""));

    // ---- 10. v1.1.6: narrow window (360–480 dp, multi-window / split-screen) label budget ----
    // The full-width 5-up icon row and the side-by-side readiness pill were budgeted for 600 dp.
    // In a split-screen window the card is only ~290–340 dp wide:
    //   - a 5-up icon cell is ~58 dp at 360 dp, narrower than the widest 12 sp icon label;
    //   - a ~190 dp state pill leaves the readiness label ~26 dp;
    //   - the Russian/Thai fact chips (format · axes · size, Korean · Latin) are wider than the card.
    // These checks reproduce each overflow on the old layout numbers, then verify the v1.1.6 rules
    // (3-column icon grid, pill under the label, wrapping chip flow) fit every language.
    check(NarrowLayout.iconColumns(360) == 3 && NarrowLayout.iconColumns(411) == 3
            && NarrowLayout.iconColumns(480) == 3 && NarrowLayout.iconColumns(559) == 3
            && NarrowLayout.iconColumns(560) == 5 && NarrowLayout.iconColumns(600) == 5
            && NarrowLayout.iconColumns(900) == 5,
        "icon columns: 3 columns below 560 dp, 5 columns from 560 dp up");
    double maxIconLabel = 0;
    String maxIconName = "";
    double maxTabLabel = 0;
    for (String code : Lang.CODES) {
      Lang.setActive(code);
      for (IconChoice.Option o : IconChoice.OPTIONS) {
        double w = estWidthDp(IconChoice.labelFor(o.id), 12f);
        if (w > maxIconLabel) {
          maxIconLabel = w;
          maxIconName = code + ":" + IconChoice.labelFor(o.id);
        }
      }
      for (Tabs.Tab t : Tabs.TABS) {
        maxTabLabel = Math.max(maxTabLabel, estWidthDp(Tabs.labelFor(t.id), 11f));
      }
    }
    Lang.setActive("ko");
    double fiveUpCell360 = NarrowLayout.iconCellWidthDp(360, 5);
    check(maxIconLabel > fiveUpCell360,
        "reproduced: 5-up cell at 360 dp (" + Math.round(fiveUpCell360) + "dp) is narrower than the widest 12sp icon label "
            + maxIconName + " (" + Math.round(maxIconLabel) + "dp)");
    int iconOver = 0;
    int iconChecked = 0;
    for (int w : new int[] {360, 411, 480}) {
      int cols = NarrowLayout.iconColumns(w);
      double cell = NarrowLayout.iconCellWidthDp(w, cols);
      for (String code : Lang.CODES) {
        Lang.setActive(code);
        for (IconChoice.Option o : IconChoice.OPTIONS) {
          iconChecked++;
          if (estWidthDp(IconChoice.labelFor(o.id), NarrowLayout.iconLabelSp(w)) > cell) iconOver++;
        }
      }
    }
    Lang.setActive("ko");
    check(iconOver == 0,
        "v1.2.7 icon labels fit their cell at 360/411/480 dp with the 3-column grid and 11 sp labels (" + iconChecked
            + " checks, over=" + iconOver + ")");
    check(NarrowLayout.iconLabelSp(360) == 11f && NarrowLayout.iconLabelSp(560) == 12f,
        "v1.2.7 icon label size: 11 sp narrow (< 560 dp), 12 sp wide");
    // Tab labels (3-up capsule): v2.0.2 compact centred dock is 320 dp wide (360−32=328 dp max
    // on a 360 dp window), so each cell is (320 − 2×4 dp padding) / 3 = 104 dp.
    double tabCell360 = (Math.min(320f, 360f - 32f) - 8f) / 3f;
    check(maxTabLabel <= tabCell360,
        "tab labels fit the 3-up dock even at 360 dp (" + Math.round(maxTabLabel) + " ≤ "
            + Math.round(tabCell360) + " dp)");

    // Readiness row: pill beside the label at 600 dp+, under the label below 600 dp.
    check(NarrowLayout.stackCheckPill(360) && NarrowLayout.stackCheckPill(480)
            && NarrowLayout.stackCheckPill(599) && !NarrowLayout.stackCheckPill(600),
        "readiness pill stacks under the label below 600 dp and stays inline from 600 dp");
    String[] pillKeys = {
      "pill_checking", "pill_unavailable", "pill_connected", "pill_need_root", "pill_no_nsenter",
      "pill_not_writable", "pill_storage_ok", "pill_applied", "pill_no_backup",
      "pill_reapply_needed", "pill_stock"
    };
    String[] labelKeys = {
      "readiness_root_label", "readiness_storage_label", "readiness_font_label",
      "readiness_selinux_label"
    };
    double maxPill = 0;
    double maxLabel = 0;
    String maxPillName = "";
    for (String code : Lang.CODES) {
      for (String k : pillKeys) {
        // levelPill: 12sp label + 10/12 dp horizontal padding + 8 dp dot + 6 dp gap.
        double w = estWidthDp(Lang.t(code, k), 12f) + 22 + 14;
        if (w > maxPill) {
          maxPill = w;
          maxPillName = code + ":" + Lang.t(code, k);
        }
      }
      for (String k : labelKeys) {
        maxLabel = Math.max(maxLabel, estWidthDp(Lang.t(code, k), 15f));
      }
    }
    // Row inner width = card content - 2×8 row padding; dot (9+2+12), words right margin 10,
    // refresh hint (16+8) = 57 dp before the words column.
    double oldWords360 = NarrowLayout.cardContentWidthDp(360) - 16 - 57 - maxPill;
    check(oldWords360 < maxLabel / 4,
        "reproduced: with the pill beside the label at 360 dp the widest pill " + maxPillName
            + " (" + Math.round(maxPill) + "dp) leaves the label " + Math.round(oldWords360)
            + "dp — under a quarter of the widest label (" + Math.round(maxLabel) + "dp)");
    int rowOver = 0;
    for (int w : new int[] {360, 411, 480}) {
      double words = NarrowLayout.cardContentWidthDp(w) - 16 - 57;
      if (maxPill > words) rowOver++;
      // The label may wrap onto at most two lines in the stacked layout.
      if (maxLabel > 2 * words) rowOver++;
    }
    check(rowOver == 0,
        "v1.1.6 stacked pill fits the words column at 360/411/480 dp (pill " + Math.round(maxPill)
            + "dp ≤ " + Math.round(NarrowLayout.cardContentWidthDp(360) - 73)
            + "dp; labels fit in ≤ 2 lines)");

    // Font-fact chips: reproduce the old single-line overflow, then confirm each chip fits alone.
    double chipsRu = 0;
    double chipsTh = 0;
    double maxChipsAny = 0;
    double maxChip360 = 0;
    for (String code : Lang.CODES) {
      double c1 = chipWidth(Lang.t(code, "axes_var_wght_ital"), 12f)
          + chipWidth("TTF", 12f) + chipWidth(Lang.f(code, "size_mb", 12.4), 12f);
      double c2 = chipWidth(Lang.t(code, "chip_korean_yes"), 12f)
          + chipWidth(Lang.t(code, "chip_latin_yes"), 12f);
      double biggest = 0;
      for (String k : new String[] {"axes_var_wght_ital", "chip_korean_yes", "chip_latin_yes", "chip_korean_no", "chip_latin_no"}) {
        biggest = Math.max(biggest, chipWidth(Lang.t(code, k), 12f));
      }
      biggest = Math.max(biggest, chipWidth(Lang.f(code, "size_mb", 12.4), 12f));
      biggest = Math.max(biggest, chipWidth(Lang.f(code, "size_kb", 900), 12f));
      if ("ru".equals(code)) chipsRu = Math.max(c1, c2);
      if ("th".equals(code)) chipsTh = Math.max(c1, c2);
      maxChipsAny = Math.max(maxChipsAny, Math.max(c1, c2));
      maxChip360 = Math.max(maxChip360, biggest);
    }
    check(chipsRu > NarrowLayout.cardContentWidthDp(360)
            && chipsTh > NarrowLayout.cardContentWidthDp(360)
            && chipsRu > NarrowLayout.cardContentWidthDp(411)
            && chipsTh > NarrowLayout.cardContentWidthDp(411),
        "reproduced: Russian/Thai chip rows (" + Math.round(chipsRu) + "dp / "
            + Math.round(chipsTh) + "dp) are wider than the 360–411 dp card ("
            + Math.round(NarrowLayout.cardContentWidthDp(360)) + "–"
            + Math.round(NarrowLayout.cardContentWidthDp(411)) + "dp) — the old row clipped at the edge");
    check(maxChipsAny <= NarrowLayout.cardContentWidthDp(480),
        "at 480 dp the widest chip row fits on one line (" + Math.round(maxChipsAny) + "dp ≤ "
            + Math.round(NarrowLayout.cardContentWidthDp(480)) + "dp)");
    check(maxChip360 <= NarrowLayout.cardContentWidthDp(360),
        "every single chip fits the 360 dp card on its own (widest " + Math.round(maxChip360)
            + "dp ≤ " + Math.round(NarrowLayout.cardContentWidthDp(360)) + "dp) so the flow layout wraps cleanly");

    // Source contracts: the views actually use these rules.
    String viewsSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padfont/Views.java")), StandardCharsets.UTF_8);
    String mainUi =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padfont/MainActivity.java")), StandardCharsets.UTF_8);
    check(viewsSrc.contains("NarrowLayout.stackCheckPill(c.getResources().getConfiguration().screenWidthDp)")
            && viewsSrc.contains("static ViewGroup chipFlow(Context c)")
            && viewsSrc.contains("private static final class FlowLayout extends ViewGroup")
            && viewsSrc.contains("measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, 0)"),
        "Views: readiness pill stacks via NarrowLayout.stackCheckPill; chipFlow wraps chips onto new lines");
    check(mainUi.contains("NarrowLayout.iconColumns(getResources().getConfiguration().screenWidthDp)")
            && mainUi.contains("for (int start = 0; start < IconChoice.OPTIONS.length; start += columns)")
            && mainUi.contains("row.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1f));")
            && mainUi.contains("label.setEllipsize(TextUtils.TruncateAt.END);")
            && countOf(mainUi, "Views.chipFlow(this)") == 5
            && !mainUi.contains("LinearLayout chips1 = new LinearLayout(this)")
            && !mainUi.contains("LinearLayout chips2 = new LinearLayout(this)"),
        "MainActivity: adaptive 3/5-column icon grid with spacer cells, ellipsized icon labels, both fact chip rows + the v1.2.5 compare chips + the v1.3.9 update-history filter chips + the v1.3.16 download-history filter chips use chipFlow");
    int linksAt = mainUi.indexOf("for (Guide.Link link : Guide.LINKS)");
    check(linksAt > 0
            && mainUi.substring(Math.max(0, linksAt - 260), linksAt).contains("Views.buttonColumn(linksPanel)")
            && !mainUi.contains("for (int i = 0; i < Guide.LINKS.length; i += 2)"),
        "v1.3.4: guide link buttons use one full-width column (600 dp 2-up rows wrapped in every language at 1.15×)");

    // ---- 11. v1.2: 0-100% transparency slider + narrow-window button rows ----
    // v1.1.7 stacked the 3-up Liquid Glass preset row below 600 dp because Russian
    // "✓ Прозрачный" (~108 dp) wrapped at 360–480 dp. v1.2 replaces the presets with a full-width
    // SeekBar (0–100%) + a right-aligned "%d%%" value label, so there is no 3-up row any more.
    // NarrowLayout.buttonTextBudgetDp: button 15 sp, 18 dp side padding, 8 dp right margin per
    // column. The blocked-install dialog's two-button row cannot hold Russian
    // "Открыть страницу релиза" even in the 520 dp dialog, so it stacks.
    double maxThemeLabel = 0;
    String maxThemeName = "";
    double maxLangLabel = 0;
    String maxLangName = "";
    double maxBlockedBtn = 0;
    String maxBlockedName = "";
    for (String code : Lang.CODES) {
      Lang.setActive(code);
      for (String m : ThemeMode.ALL) {
        String label = "✓ " + ThemeMode.labelFor(m);
        double w = estWidthDp(label, 15f);
        if (w > maxThemeLabel) {
          maxThemeLabel = w;
          maxThemeName = code + ":" + label;
        }
      }
      for (int i = 0; i < Lang.NATIVE_NAMES.length; i++) {
        String label = "✓ " + Lang.NATIVE_NAMES[i];
        double w = estWidthDp(label, 15f);
        if (w > maxLangLabel) {
          maxLangLabel = w;
          maxLangName = code + ":" + label;
        }
      }
      for (String key : new String[] {"update_close", "update_open_release_page"}) {
        double w = estWidthDp(Lang.t(code, key), 15f);
        if (w > maxBlockedBtn) {
          maxBlockedBtn = w;
          maxBlockedName = code + ":" + Lang.t(code, key);
        }
      }
    }
    Lang.setActive("ko");
    // v1.2 slider: the SeekBar fills the card (288–408 dp of content at 360–480 dp) and the
    // right-aligned live value ("100%" at 20 sp) fits beside nothing else — full trailer width.
    double maxGlassValue = 0;
    for (int p = 0; p <= 100; p++) {
      maxGlassValue = Math.max(maxGlassValue, estWidthDp(Lang.f("glass_value", p), 20f));
    }
    check(maxGlassValue < NarrowLayout.cardContentWidthDp(360),
        "the 0-100% value label (widest " + Math.round(maxGlassValue) + "dp) fits the slider card at 360 dp");
    int sliderStringBad = 0;
    for (String code : Lang.CODES) {
      for (String key :
          new String[] {"glass_title", "glass_summary", "glass_slider_desc", "glass_slider_hint",
              "glass_dock_title", "glass_dock_summary", "glass_dock_scope",
              "glass_dock_slider_desc", "glass_dock_hint", "glass_card_title",
              "glass_card_summary", "glass_card_scope", "glass_card_slider_desc", "glass_card_hint",
              "glass_end_min", "glass_end_max",
              "update_launch_popup", "update_launch_popup_desc"}) {
        String v = Lang.t(code, key);
        if (v == null || v.trim().isEmpty() || v.equals(key)) sliderStringBad++;
      }
      if (!"100%".equals(Lang.format(code, "glass_value", 100))) sliderStringBad++;
    }
    check(sliderStringBad == 0,
        "v1.2 slider + launch popup strings resolve in all 6 languages (bad=" + sliderStringBad + ")");
    // Theme auto (single full-width button) and the 2-up language picker stay horizontal.
    double themeAutoFull360 = NarrowLayout.cardContentWidthDp(360) - 8 - 36;
    check(maxThemeLabel <= themeAutoFull360,
        "theme auto button fits its full-width narrow cell (" + Math.round(maxThemeLabel) + " ≤ "
            + Math.round(themeAutoFull360) + "dp, " + maxThemeName + ")");
    check(NarrowLayout.buttonRowFits(360, 2, (float) maxLangLabel),
        "2-up language picker fits at 360 dp (" + Math.round(maxLangLabel) + " ≤ "
            + Math.round(NarrowLayout.buttonTextBudgetDp(360, 2)) + "dp, " + maxLangName + ")");
    // Blocked-install dialog: 520 dp dialog − 2×22 padding = 476 dp content; 2-up cell budget 194.
    double dialogContent520 = 520f - 2f * 22f;
    double dialogTwoUp = (dialogContent520 - 16f) / 2f - 36f;
    double dialogStacked = dialogContent520 - 36f;
    check(maxBlockedBtn > dialogTwoUp && maxBlockedBtn <= dialogStacked,
        "reproduced: blocked-install dialog 2-up label budget " + Math.round(dialogTwoUp)
            + "dp < " + maxBlockedName + " (" + Math.round(maxBlockedBtn)
            + "dp), so the button stacks full width (" + Math.round(dialogStacked) + "dp)");
    check(viewsSrc.contains("static LinearLayout buttonColumn(LinearLayout parent)")
            && viewsSrc.contains("static LinearLayout actions(LinearLayout parent)")
            && mainUi.contains("final GlassSeekBar seek = new GlassSeekBar(this);")
            && mainUi.contains("seek.setMax(span);")
            && mainUi.contains("seek.setProgress(spec.start - spec.min);")
            && mainUi.contains("\"settings.glass_dock\"")
            && mainUi.contains("\"settings.glass_card\"")
            && !mainUi.contains("for (String gid : GlassLevel.IDS)")
            && !mainUi.contains("LinearLayout glassRow = Views.actions(glassCard);")
            && mainUi.contains("LinearLayout buttons = Views.buttonColumn(box);"),
        "MainActivity: the two glass transparency accordions (dock/card) replace the presets and the blocked dialog uses Views.buttonColumn");
    // v1.2.9 unified numeric field: keypad edit + −/+ stepper + wheel picker + explicit range error
    // (v1.3.0: one shared builder serves both transparency % fields and the preview size sp field).
    check(mainUi.contains("final EditText value = new EditText(this);")
            && mainUi.contains("value.setInputType(InputType.TYPE_CLASS_NUMBER);")
            && mainUi.contains("openNumberPicker(")
            && mainUi.contains("final NumberPicker picker = new NumberPicker(this);")
            && mainUi.contains("picker.setMinValue(spec.min);")
            && mainUi.contains("picker.setMaxValue(spec.max);")
            && mainUi.contains("Views.numberPickerInput(picker)")
            && mainUi.contains("spec.validate.applyAsInt(raw)")
            && mainUi.contains("spec.step.applyAsInt(applied[0], delta)")
            && mainUi.contains("spec.valueOf.applyAsInt(raw)")
            && mainUi.contains("GlassLevel.inputErrorKey(result)")
            && mainUi.contains("error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);")
            && mainUi.contains("Toast.makeText(MainActivity.this, error.getText(), Toast.LENGTH_SHORT).show();")
            && !mainUi.contains("FOCUS_BLOCK_DESCENDANTS"),
        "v1.2.9: every numeric field has keypad edit, −/+ 1-unit stepper, a ranged NumberPicker and an inline polite range error (no FOCUS_BLOCK_DESCENDANTS)");
    check(viewsSrc.contains("static EditText numberPickerInput(View root)")
            && viewsSrc.contains("static LinearLayout clamped(Context c)"),
        "v1.2.9: Views has numberPickerInput (NumberPicker EditText lookup) and clamped (wide top bar)");
    // v1.3.0: preview font size (12–40 sp, default 22 sp) reuses the unified numeric field and
    // drives the Home hero sample and both compare panels.
    check(mainUi.contains("\"settings.preview_size\"")
            && mainUi.contains("private void buildPreviewSizeCard(LinearLayout body)")
            && mainUi.contains("field.min = PreviewSize.MIN_SP;")
            && mainUi.contains("field.max = PreviewSize.MAX_SP;")
            && mainUi.contains("PreviewSize::validateInput")
            && mainUi.contains("PreviewSize::inputValue")
            && mainUi.contains("PreviewSize::step")
            && mainUi.contains("PreviewSize::label")
            && mainUi.contains("private int previewSp()")
            && mainUi.contains("Views.heroSample(page, CompareSample.normalize(compareSentence), tf, previewSp());")
            && mainUi.contains("comparePanel(row, pickedLabel, sideBySide, 1, tf, compareSizeSp)")
            && mainUi.contains("text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, PreviewSize.clamp(sp));")
            && !mainUi.contains("text.setTextSize(CompareSample.COMPARE_SP);"),
        "v1.3.0: Settings has a preview font size sp field (12–40) via the shared numeric builder, and the Home hero + compare panels follow previewSp()");

    // v2.0.1: global-ROM Shizuku guidance in the three guide keys for all six languages
    int guideGlobal = 0;
    for (String code : Lang.CODES) {
      for (String key : new String[] {"guide_step1_body", "guide_step3_body", "guide_pc_manual"}) {
        String v = Lang.t(code, key);
        if (v.contains("Permission limited") && v.contains("Disable system optimization")
            && v.contains("Turn on anyway") && v.contains("ColorOS 16.0.7")) guideGlobal++;
      }
    }
    check(guideGlobal == 18,
        "v2.0.1: all 6 languages x 3 guide keys carry the global-ROM Shizuku guidance (" + guideGlobal + "/18)");

    System.out.println("PASS: Lang JVM tests (" + checks + " checks)");
  }

  /** Chip width: 12sp label + 11/11 horizontal padding + 6 dp right margin (Views.chip v1.2). */
  private static double chipWidth(String label, float sp) {
    return estWidthDp(label, sp) + 22 + 6;
  }

  private static int countOf(String haystack, String needle) {
    int n = 0;
    int at = 0;
    while ((at = haystack.indexOf(needle, at)) >= 0) {
      n++;
      at += needle.length();
    }
    return n;
  }

  /** Highest placeholder index used in a Lang pattern: %1$s style, or plain %s counted in order. */
  private static int maxPlaceholder(String pattern) {
    if (pattern == null) return 0;
    Pattern p = Pattern.compile("%(?:(\\d+)\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?[a-zA-Z%]");
    Matcher m = p.matcher(pattern);
    int max = 0;
    int order = 0;
    while (m.find()) {
      if ("%%".equals(m.group())) continue;
      if (m.group(1) != null) {
        max = Math.max(max, Integer.parseInt(m.group(1)));
      } else {
        order++;
        max = Math.max(max, order);
      }
    }
    return max;
  }

  /** Dummy arguments with the types each format specifier expects (so valid patterns format). */
  private static Object[] dummyArgs(String pattern, int max) {
    Object[] args = new Object[max];
    for (int i = 0; i < max; i++) args[i] = "X" + (i + 1);
    Pattern p = Pattern.compile("%(?:(\\d+)\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?[a-zA-Z%]");
    Matcher m = p.matcher(pattern);
    int order = 0;
    while (m.find()) {
      String spec = m.group();
      if ("%%".equals(spec) || spec.endsWith("n")) continue;
      int idx;
      if (m.group(1) != null) idx = Integer.parseInt(m.group(1)) - 1;
      else idx = order;
      order = idx + 1;
      char conv = spec.charAt(spec.length() - 1);
      if (idx < 0 || idx >= max) continue;
      switch (conv) {
        case 'd':
        case 'o':
        case 'x':
        case 'X':
          args[idx] = Integer.valueOf(7);
          break;
        case 'f':
        case 'e':
        case 'E':
        case 'g':
        case 'G':
        case 'a':
        case 'A':
          args[idx] = Double.valueOf(1.5);
          break;
        case 'c':
          args[idx] = Character.valueOf('X');
          break;
        default:
          args[idx] = "X" + (idx + 1);
      }
    }
    return args;
  }

  /** Conservative single-line width estimate in dp (CJK/Hangul/Thai base 1em, other 0.62em, marks 0). */
  private static double estWidthDp(String s, float sp) {
    if (s == null) return 0;
    double em = 0;
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      int type = Character.getType(ch);
      if (type == Character.NON_SPACING_MARK
          || type == Character.COMBINING_SPACING_MARK
          || type == Character.ENCLOSING_MARK) continue;
      if (ch == ' ') {
        em += 0.35;
        continue;
      }
      Character.UnicodeScript script = Character.UnicodeScript.of(ch);
      if (script == Character.UnicodeScript.HAN
          || script == Character.UnicodeScript.HIRAGANA
          || script == Character.UnicodeScript.KATAKANA
          || script == Character.UnicodeScript.HANGUL
          || script == Character.UnicodeScript.THAI) {
        em += 1.0;
      } else {
        em += 0.62;
      }
    }
    return em * sp;
  }

  /**
   * Scans every src/dev/warage/padfont/*.java file for Lang.f / Lang.format calls with a literal
   * key and returns {calls, mismatches}: mismatches counts languages where the pattern needs more
   * arguments than the call passes.
   */
  private static int[] scanLangCalls() throws Exception {
    java.io.File dir = new java.io.File("src/dev/warage/padfont");
    java.io.File[] files = dir.listFiles((d, name) -> name.endsWith(".java") && !name.equals("Lang.java"));
    int calls = 0;
    int mismatches = 0;
    if (files == null) return new int[] {0, 0};
    Pattern call = Pattern.compile("Lang\\.(f|format)\\s*\\(");
    Pattern keyLiteral = Pattern.compile("^\"([a-z0-9_]+)\"$");
    for (java.io.File f : files) {
      String src = stripComments(
          new String(java.nio.file.Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.UTF_8));
      Matcher m = call.matcher(src);
      while (m.find()) {
        List<String> args = splitArgs(src, m.end() - 1);
        if (args == null || args.isEmpty()) continue;
        int keyIdx = "format".equals(m.group(1)) ? 1 : 0;
        if (args.size() <= keyIdx) continue;
        Matcher km = keyLiteral.matcher(args.get(keyIdx).trim());
        if (!km.matches()) continue;
        String key = km.group(1);
        int argCount = 0;
        for (int i = keyIdx + 1; i < args.size(); i++) {
          if (!args.get(i).isEmpty()) argCount++;
        }
        if (!Lang.hasKey(key)) {
          mismatches++;
          continue;
        }
        for (String code : Lang.CODES) {
          if (maxPlaceholder(Lang.t(code, key)) > argCount) mismatches++;
        }
        calls++;
      }
    }
    return new int[] {calls, mismatches};
  }

  /** Removes // and block comments while keeping string/char literals intact. */
  private static String stripComments(String s) {
    StringBuilder out = new StringBuilder(s.length());
    int i = 0;
    int n = s.length();
    while (i < n) {
      char c = s.charAt(i);
      if (c == '"') {
        out.append(c);
        i++;
        while (i < n) {
          char d = s.charAt(i);
          out.append(d);
          i++;
          if (d == '\\' && i < n) {
            out.append(s.charAt(i));
            i++;
          } else if (d == '"') {
            break;
          }
        }
      } else if (c == '\'') {
        out.append(c);
        i++;
        while (i < n) {
          char d = s.charAt(i);
          out.append(d);
          i++;
          if (d == '\\' && i < n) {
            out.append(s.charAt(i));
            i++;
          } else if (d == '\'') {
            break;
          }
        }
      } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '/') {
        while (i < n && s.charAt(i) != '\n') i++;
      } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') {
        i += 2;
        while (i + 1 < n && !(s.charAt(i) == '*' && s.charAt(i + 1) == '/')) i++;
        i = Math.min(n, i + 2);
      } else {
        out.append(c);
        i++;
      }
    }
    return out.toString();
  }

  /** Splits the argument list of the call whose '(' is at {@code openParen}; null if unbalanced. */
  private static List<String> splitArgs(String s, int openParen) {
    List<String> args = new ArrayList<>();
    StringBuilder cur = new StringBuilder();
    int depth = 1;
    char inStr = 0;
    boolean esc = false;
    for (int i = openParen + 1; i < s.length(); i++) {
      char c = s.charAt(i);
      if (inStr != 0) {
        cur.append(c);
        if (esc) esc = false;
        else if (c == '\\') esc = true;
        else if (c == inStr) inStr = 0;
        continue;
      }
      if (c == '"' || c == '\'') {
        inStr = c;
        cur.append(c);
      } else if (c == '(' || c == '[' || c == '{') {
        depth++;
        cur.append(c);
      } else if (c == ')' || c == ']' || c == '}') {
        depth--;
        if (depth == 0) {
          args.add(cur.toString().trim());
          return args;
        }
        cur.append(c);
      } else if (c == ',' && depth == 1) {
        args.add(cur.toString().trim());
        cur.setLength(0);
      } else {
        cur.append(c);
      }
    }
    return null;
  }

  private static List<String> placeholders(Pattern p, String text) {
    List<String> out = new ArrayList<>();
    if (text == null) return out;
    Matcher m = p.matcher(text);
    while (m.find()) out.add(m.group());
    java.util.Collections.sort(out);
    return out;
  }

  private static void check(boolean ok, String label) {
    checks++;
    if (!ok) throw new AssertionError("FAILED: " + label);
  }

  /** In-memory Lang.Store mirroring SharedPreferences string storage. */
  private static final class MapStore implements Lang.Store {
    private final Map<String, String> data = new HashMap<>();

    MapStore put(String key, String value) {
      data.put(key, value);
      return this;
    }

    String get(String key) {
      return data.get(key);
    }

    @Override
    public String read(String key, String fallback) {
      String v = data.get(key);
      return v == null ? fallback : v;
    }

    @Override
    public void write(String key, String value) {
      data.put(key, value);
    }
  }
}
