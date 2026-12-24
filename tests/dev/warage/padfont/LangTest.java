// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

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

  public static void main(String[] args) {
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

    System.out.println("PASS: Lang JVM tests (" + checks + " checks)");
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
