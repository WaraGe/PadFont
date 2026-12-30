// SPDX-License-Identifier: GPL-3.0-only
// PadFont v1.3.10 → v1.3.17 — desktop JVM tests for the screen-state backup JSON (PrefsBackup).
package dev.warage.padfont;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PrefsBackupTest {
  private static int checks = 0;

  public static void main(String[] args) throws Exception {
    // ---- 1. whitelist: 36 boolean keys + 2 filters = 38, accordion sections stay 17 ----
    List<String> boolKeys = PrefsBackup.booleanKeys();
    List<String> allKeys = PrefsBackup.allKeys();
    check(AccordionPrefs.KEYS.length == 17, "PrefsBackup: the accordion whitelist still has 17 sections");
    check(boolKeys.size() == 36 && allKeys.size() == 38,
        "PrefsBackup: 17 sections x (open+help) + update_history_open + update_records_open = 36 boolean keys, + 2 filter keys = 38");
    boolean everySection = true;
    for (String k : AccordionPrefs.KEYS) {
      if (!allKeys.contains("open." + k) || !allKeys.contains("help." + k)) everySection = false;
    }
    check(everySection && allKeys.contains("update_history_open") && allKeys.contains("update_history_filter")
            && allKeys.contains("update_records_open") && allKeys.contains("update_download_history_filter")
            && PrefsBackup.RECORDS_OPEN_KEY.equals("update_records_open")
            && PrefsBackup.DL_FILTER_KEY.equals("update_download_history_filter"),
        "PrefsBackup: every open.*/help.* key plus update_history_open, update_records_open, update_history_filter and update_download_history_filter is whitelisted");
    check(PrefsBackup.isAllowedKey("open.home.status") && PrefsBackup.isAllowedKey("help.guide.faq")
            && PrefsBackup.isAllowedKey("update_history_open") && PrefsBackup.isAllowedKey("update_history_filter")
            && PrefsBackup.isAllowedKey("update_records_open") && PrefsBackup.isAllowedKey("update_download_history_filter")
            && !PrefsBackup.isAllowedKey("lang") && !PrefsBackup.isAllowedKey("theme_mode")
            && !PrefsBackup.isAllowedKey("open.unknown.section") && !PrefsBackup.isAllowedKey("open.")
            && !PrefsBackup.isAllowedKey("Open.home.status") && !PrefsBackup.isAllowedKey("")
            && !PrefsBackup.isAllowedKey("update_download_history_filter ") && !PrefsBackup.isAllowedKey(null),
        "PrefsBackup.isAllowedKey accepts only exact whitelisted keys (no lang, theme or foreign open.* keys)");
    check(PrefsBackup.isBooleanKey("open.home.status") && PrefsBackup.isBooleanKey("update_history_open")
            && PrefsBackup.isBooleanKey("update_records_open")
            && !PrefsBackup.isBooleanKey("update_history_filter")
            && !PrefsBackup.isBooleanKey("update_download_history_filter")
            && !PrefsBackup.isBooleanKey("lang")
            && !PrefsBackup.isBooleanKey(null) && PrefsBackup.isValidFilter("all")
            && PrefsBackup.isValidFilter("success") && PrefsBackup.isValidFilter("failure")
            && !PrefsBackup.isValidFilter("bogus") && !PrefsBackup.isValidFilter("") && !PrefsBackup.isValidFilter(null),
        "PrefsBackup: boolean keys and the three check-filter values are typed precisely");
    check(PrefsBackup.isValidDownloadFilter("all") && PrefsBackup.isValidDownloadFilter("ok")
            && PrefsBackup.isValidDownloadFilter("http403") && PrefsBackup.isValidDownloadFilter("timeout")
            && PrefsBackup.isValidDownloadFilter("checksum") && PrefsBackup.isValidDownloadFilter("shaasset")
            && PrefsBackup.isValidDownloadFilter("space")
            && PrefsBackup.isValidDownloadFilter("http5xx") && PrefsBackup.isValidDownloadFilter("tls")
            && PrefsBackup.isValidDownloadFilter("other")
            && !PrefsBackup.isValidDownloadFilter("fail")
            && !PrefsBackup.isValidDownloadFilter("success")
            && !PrefsBackup.isValidDownloadFilter(" ok ")
            && !PrefsBackup.isValidDownloadFilter("")
            && !PrefsBackup.isValidDownloadFilter(null)
            && DownloadHistory.filterCount() == 10,
        "v1.3.17 · v1.3.18 · v1.3.22 PrefsBackup.isValidDownloadFilter: exactly the ten download filter keys (HTTP 5xx · TLS and 그 밖의 실패 included; the retired v1.3.16 'fail' is refused)");

    // ---- 2. export: only valid whitelisted values, sorted and compact ----
    Map<String, Object> prefs = new HashMap<>();
    prefs.put("open.home.status", Boolean.TRUE);
    prefs.put("help.guide.faq", Boolean.FALSE);
    prefs.put("update_history_open", Boolean.TRUE);
    prefs.put("update_records_open", Boolean.TRUE);
    prefs.put("update_history_filter", "success");
    prefs.put("update_download_history_filter", "http403");
    prefs.put("open.settings.update", Boolean.TRUE);
    // Everything below must never appear in the backup.
    prefs.put("lang", "ko");
    prefs.put("theme_mode", "dark");
    prefs.put("open.removed.section", Boolean.TRUE);
    prefs.put("update_history_open_bad", Boolean.TRUE);
    prefs.put("update_pending_apk", "evil.apk");
    String json = PrefsBackup.export(prefs);
    check(json.startsWith("{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{")
            && json.contains("\"open.home.status\":true")
            && json.contains("\"help.guide.faq\":false")
            && json.contains("\"update_history_open\":true")
            && json.contains("\"update_records_open\":true")
            && json.contains("\"update_history_filter\":\"success\"")
            && json.contains("\"update_download_history_filter\":\"http403\"")
            && json.contains("\"open.settings.update\":true"),
        "PrefsBackup.export: whitelisted booleans and both filters are written: " + json);
    check(!json.contains("lang") && !json.contains("theme_mode") && !json.contains("removed")
            && !json.contains("evil") && !json.contains("_bad") && !json.contains(" "),
        "PrefsBackup.export: foreign keys and outer whitespace are never written");
    int filterPos = json.indexOf("\"update_history_filter\"");
    int dlFilterPos = json.indexOf("\"update_download_history_filter\"");
    int histOpenPos = json.indexOf("\"update_history_open\"");
    int recOpenPos = json.indexOf("\"update_records_open\"");
    int helpPos = json.indexOf("\"help.guide.faq\"");
    int openPos = json.indexOf("\"open.home.status\"");
    check(helpPos > 0 && helpPos < openPos && openPos < dlFilterPos && dlFilterPos < filterPos
            && filterPos < histOpenPos && histOpenPos < recOpenPos,
        "PrefsBackup.export: keys are sorted deterministically (help. < open. < update_download_history_filter < update_history_filter < update_history_open < update_records_open)");
    String empty = PrefsBackup.export(null);
    check("{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{}}".equals(empty),
        "PrefsBackup.export(null) is a valid empty snapshot");
    PrefsBackup.Restore parsedEmpty = PrefsBackup.parse(empty);
    check(parsedEmpty.ok && parsedEmpty.values.isEmpty() && parsedEmpty.ignored == 0,
        "PrefsBackup: an empty snapshot parses as ok with no values and no ignored keys");

    // ---- 2b. v1.3.17: an invalid download filter is never written and never restored ----
    Map<String, Object> badDl = new HashMap<>();
    badDl.put("update_download_history_filter", "fail");
    badDl.put("update_records_open", "yes");
    String badDlJson = PrefsBackup.export(badDl);
    check("{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{}}".equals(badDlJson),
        "v1.3.17 export: a retired/invalid download filter ('fail') and a non-boolean update_records_open are dropped");
    PrefsBackup.Restore badDlParsed =
        PrefsBackup.parse(
            "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"update_download_history_filter\":\"fail\","
                + "\"update_records_open\":1,\"update_download_history_filter2\":\"ok\"}}");
    check(badDlParsed.ok && badDlParsed.values.isEmpty() && badDlParsed.ignored == 3,
        "v1.3.17 parse: a 'fail' download filter, a numeric update_records_open and an unknown filter key are ignored and counted");

    // ---- 3. round-trip + determinism ----
    PrefsBackup.Restore r = PrefsBackup.parse(json);
    check(r.ok && r.ignored == 0 && r.values.size() == 7
            && Boolean.TRUE.equals(r.values.get("open.home.status"))
            && Boolean.FALSE.equals(r.values.get("help.guide.faq"))
            && Boolean.TRUE.equals(r.values.get("update_history_open"))
            && Boolean.TRUE.equals(r.values.get("update_records_open"))
            && "success".equals(r.values.get("update_history_filter"))
            && "http403".equals(r.values.get("update_download_history_filter")),
        "PrefsBackup: a valid backup round-trips with only the whitelisted values (7 entries incl. the v1.3.17 keys)");
    check(PrefsBackup.export(r.values).equals(json),
        "PrefsBackup: export -> parse -> export is idempotent");
    // ---- 3b. v1.3.19: the v1.3.10–v1.3.18 backup filter key is accepted and mapped ----
    PrefsBackup.Restore legacy =
        PrefsBackup.parse(
            "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"update_check_history_filter\":\"failure\",\"update_records_open\":true}}");
    check(legacy.ok && legacy.ignored == 0 && legacy.values.size() == 2
            && "failure".equals(legacy.values.get(PrefsBackup.FILTER_KEY))
            && !legacy.values.containsKey("update_check_history_filter")
            && !PrefsBackup.isAllowedKey("update_check_history_filter")
            && !PrefsBackup.export(prefs).contains("update_check_history_filter"),
        "v1.3.19 PrefsBackup: a v1.3.10–v1.3.18 dump's update_check_history_filter is accepted on restore and stored under update_history_filter (never exported, not a whitelisted key)");
    PrefsBackup.Restore both =
        PrefsBackup.parse(
            "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"update_history_filter\":\"success\",\"update_check_history_filter\":\"failure\"}}");
    PrefsBackup.Restore badLegacy =
        PrefsBackup.parse(
            "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"update_check_history_filter\":\"bogus\"}}");
    check(both.ok && "success".equals(both.values.get(PrefsBackup.FILTER_KEY)) && both.ignored == 0
            && badLegacy.ok && badLegacy.values.isEmpty() && badLegacy.ignored == 1,
        "v1.3.19 PrefsBackup: the new update_history_filter wins over a legacy key in the same dump, and an invalid legacy value is ignored");

    // ---- 4. parse refuses a foreign or damaged document (never throws) ----
    String[] badDocs = {
      null, "", "   ", "[]", "\"text\"", "42", "null", "{", "{\"app\":\"PadFont\"}",
      "{\"app\":\"Other\",\"schema\":1,\"prefs\":{}}",
      "{\"app\":\"PadFont\",\"schema\":2,\"prefs\":{}}",
      "{\"app\":\"PadFont\",\"schema\":0,\"prefs\":{}}",
      "{\"app\":\"PadFont\",\"schema\":\"1\",\"prefs\":{}}",
      "{\"app\":\"PadFont\",\"schema\":1.5,\"prefs\":{}}",
      "{\"app\":\"PadFont\",\"schema\":true,\"prefs\":{}}",
      "{\"app\":\"PadFont\",\"schema\":null,\"prefs\":{}}",
      "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":[]}",
      "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":\"x\"}",
      "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{}} trailing",
      "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"lang\":\"ko\"}} trailing",
      repeat(' ', PrefsBackup.MAX_JSON_CHARS + 1) + "{}",
      "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":" + deepArray(80) + "}"
    };
    boolean allRejected = true;
    for (String bad : badDocs) {
      PrefsBackup.Restore br = PrefsBackup.parse(bad);
      if (br.ok || !br.values.isEmpty()) allRejected = false;
    }
    check(allRejected, "PrefsBackup.parse refuses null/empty/non-object/foreign app/schema 0,2,\"1\",1.5,true/non-map prefs/trailing data/over-long/deep JSON");
    String tooLong =
        "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\""
            + repeat('a', PrefsBackup.MAX_JSON_CHARS)
            + "\":true}}";
    check(tooLong.length() > PrefsBackup.MAX_JSON_CHARS
            && !PrefsBackup.parse(tooLong).ok
            && "too long".equals(PrefsBackup.parse(tooLong).error),
        "PrefsBackup.parse refuses a document over MAX_JSON_CHARS (8192)");

    // ---- 5. unknown, wrong-typed and invalid entries are dropped and counted ----
    String mixed =
        "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{"
            + "\"open.home.status\":true,"
            + "\"open.home.font\":\"true\","
            + "\"help.guide.faq\":false,"
            + "\"update_history_open\":1,"
            + "\"update_records_open\":\"true\","
            + "\"update_history_filter\":\"bogus\","
            + "\"update_download_history_filter\":\"bogus\","
            + "\"open.removed.section\":true,"
            + "\"lang\":\"ko\","
            + "\"theme_mode\":\"dark\","
            + "\"\":true,"
            + "\"__proto__\":true,"
            + "\"open.home.status \":true"
            + "}}";
    PrefsBackup.Restore mr = PrefsBackup.parse(mixed);
    check(mr.ok && mr.values.size() == 2
            && Boolean.TRUE.equals(mr.values.get("open.home.status"))
            && Boolean.FALSE.equals(mr.values.get("help.guide.faq"))
            && mr.ignored == 11,
        "PrefsBackup.parse keeps only whitelisted, correctly typed entries and counts the 11 dropped ones (got " + mr.ignored + ")");
    String wrongFilter =
        "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"update_history_filter\":42,\"update_history_open\":\"x\"}}";
    PrefsBackup.Restore wr = PrefsBackup.parse(wrongFilter);
    check(wr.ok && wr.values.isEmpty() && wr.ignored == 2,
        "PrefsBackup.parse drops a non-string filter and a non-boolean history toggle");
    String dup =
        "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"open.home.status\":true,\"open.home.status\":false}}";
    PrefsBackup.Restore dr = PrefsBackup.parse(dup);
    check(dr.ok && Boolean.FALSE.equals(dr.values.get("open.home.status")) && dr.ignored == 0,
        "PrefsBackup.parse: a duplicated key keeps the last value (standard JSON object rule)");

    // ---- 6. every valid section key round-trips (open/help) and every filter value ----
    Map<String, Object> full = new HashMap<>();
    for (String k : PrefsBackup.booleanKeys()) full.put(k, k.hashCode() % 2 == 0);
    boolean fullOk = true;
    for (String f : new String[] {"all", "success", "failure"}) {
      full.put(PrefsBackup.FILTER_KEY, f);
      PrefsBackup.Restore fr = PrefsBackup.parse(PrefsBackup.export(full));
      if (!fr.ok || fr.values.size() != 37 || !f.equals(fr.values.get(PrefsBackup.FILTER_KEY))) fullOk = false;
    }
    check(fullOk, "PrefsBackup: all 36 boolean keys + each of the 3 check-filter values round-trip (37 values)");
    boolean dlFullOk = true;
    for (String f : new String[] {"all", "ok", "http403", "http5xx", "timeout", "checksum", "shaasset", "space", "other"}) {
      full.put(PrefsBackup.DL_FILTER_KEY, f);
      PrefsBackup.Restore fr = PrefsBackup.parse(PrefsBackup.export(full));
      if (!fr.ok || fr.values.size() != 38 || !f.equals(fr.values.get(PrefsBackup.DL_FILTER_KEY))) dlFullOk = false;
    }
    check(dlFullOk, "v1.3.17 · v1.3.18 PrefsBackup: all 36 boolean keys + a filter + each of the 9 download filter values round-trip (38 values)");
    check(PrefsBackup.export(java.util.Collections.singletonMap("update_download_history_filter", "http5xx"))
                .contains("\"update_download_history_filter\":\"http5xx\"")
            && PrefsBackup.export(java.util.Collections.singletonMap("update_download_history_filter", "other"))
                .contains("\"update_download_history_filter\":\"other\"")
            && PrefsBackup.parse("{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"update_download_history_filter\":\"http5xx\"}}")
                .ok
            && "http5xx".equals(PrefsBackup.parse("{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"update_download_history_filter\":\"http5xx\"}}").values.get(PrefsBackup.DL_FILTER_KEY))
            && "other".equals(PrefsBackup.parse("{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"update_download_history_filter\":\"other\"}}").values.get(PrefsBackup.DL_FILTER_KEY)),
        "v1.3.18 PrefsBackup: the new HTTP 5xx / 그 밖의 실패 download filter values export and restore; a restored filter stays valid for the nine-key whitelist");
    check(Boolean.TRUE.equals(PrefsBackup.parse(PrefsBackup.export(full)).values.get("update_records_open"))
            == (Boolean) full.get("update_records_open"),
        "v1.3.17 PrefsBackup: update_records_open keeps its boolean value through export/parse");

    // ---- 7. source contract ----
    String src = read("src/dev/warage/padfont/PrefsBackup.java");
    String main = read("src/dev/warage/padfont/MainActivity.java");
    String runner = read("tests/run-tests.sh");
    check(src.contains("public final class PrefsBackup")
            && src.contains("public static final int MAX_JSON_CHARS = 8192;")
            && src.contains("public static String maskTokens") == false
            && src.contains("public static String export(Map<String, ?> prefs)")
            && src.contains("public static Restore parse(String json)")
            && src.contains("public static final String RECORDS_OPEN_KEY = \"update_records_open\";")
            && src.contains("public static final String FILTER_KEY = \"update_history_filter\";")
            && src.contains("public static final String LEGACY_FILTER_KEY = \"update_check_history_filter\";")
            && src.contains("public static final String DL_FILTER_KEY = \"update_download_history_filter\";")
            && src.contains("public static boolean isValidDownloadFilter(String filter) {")
            && src.contains("return DownloadHistory.isFilterKey(filter);")
            && runner.contains("src/dev/warage/padfont/PrefsBackup.java")
            && runner.contains("tests/dev/warage/padfont/PrefsBackupTest.java"),
        "PrefsBackup: model and test are wired into run-tests.sh and carry the v1.3.17 record-state keys");
    check(main.contains("private void buildPrefsBackupSection(LinearLayout page)")
            && main.contains("PrefsBackup.export(snapshotPrefs(p))")
            && main.contains("PrefsBackup.parse(text)")
            && main.contains("for (String key : PrefsBackup.allKeys()) {")
            && main.contains("ed.remove(key);")
            && main.contains("private static final String P_UPDATE_RECORDS_OPEN = \"update_records_open\";")
            && main.contains("private static final String P_UPDATE_DL_FILTER = \"update_download_history_filter\";")
            && main.contains("this::copyPrefsBackup")
            && main.contains("this::showRestorePrefsDialog"),
        "v1.3.10/v1.3.17 MainActivity: Settings card copies/restores the whitelisted screen-state backup, whose key names match the two ui prefs");

    // ---- 8. v1.3.20: check failure-class filter keys in the backup ----
    boolean classOk = true;
    for (String f : new String[] {"403", "5xx", "timeout", "offline", "other"}) {
      if (!PrefsBackup.isValidFilter(f)) classOk = false;
      full.put(PrefsBackup.FILTER_KEY, f);
      PrefsBackup.Restore fr = PrefsBackup.parse(PrefsBackup.export(full));
      if (!fr.ok || fr.values.size() != 38 || !f.equals(fr.values.get(PrefsBackup.FILTER_KEY))) classOk = false;
    }
    check(classOk
            && !PrefsBackup.isValidFilter("bogus") && !PrefsBackup.isValidFilter("fail")
            && PrefsBackup.parse("{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"update_history_filter\":\"5xx\"}}")
                .values.get(PrefsBackup.FILTER_KEY).equals("5xx")
            && src.contains("return UpdateHistory.isValidFilter(filter);"),
        "v1.3.20 PrefsBackup: the five check failure-class filter keys validate, export and restore (38-key whitelist unchanged; bogus/fail refused)");

    System.out.println("PASS: PrefsBackup JVM tests (" + checks + " checks)");
  }

  private static String repeat(char ch, int n) {
    StringBuilder sb = new StringBuilder(n);
    for (int i = 0; i < n; i++) sb.append(ch);
    return sb.toString();
  }

  private static String deepArray(int depth) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < depth; i++) sb.append('[');
    for (int i = 0; i < depth; i++) sb.append(']');
    return sb.toString();
  }

  private static String read(String path) throws Exception {
    return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
  }

  private static void check(boolean ok, String label) {
    checks++;
    if (!ok) throw new AssertionError("FAILED: " + label);
  }
}
