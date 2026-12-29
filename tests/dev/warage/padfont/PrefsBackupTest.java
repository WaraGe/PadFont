// SPDX-License-Identifier: GPL-3.0-only
// PadFont v1.3.10 — desktop JVM tests for the screen-state backup JSON (PrefsBackup).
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
    // ---- 1. whitelist: 35 boolean keys + filter = 36, accordion sections stay 17 ----
    List<String> boolKeys = PrefsBackup.booleanKeys();
    List<String> allKeys = PrefsBackup.allKeys();
    check(AccordionPrefs.KEYS.length == 17, "PrefsBackup: the accordion whitelist still has 17 sections");
    check(boolKeys.size() == 35 && allKeys.size() == 36,
        "PrefsBackup: 17 sections x (open+help) + update_history_open = 35 boolean keys, + filter = 36");
    boolean everySection = true;
    for (String k : AccordionPrefs.KEYS) {
      if (!allKeys.contains("open." + k) || !allKeys.contains("help." + k)) everySection = false;
    }
    check(everySection && allKeys.contains("update_history_open") && allKeys.contains("update_check_history_filter"),
        "PrefsBackup: every open.*/help.* key plus update_history_open and update_check_history_filter is whitelisted");
    check(PrefsBackup.isAllowedKey("open.home.status") && PrefsBackup.isAllowedKey("help.guide.faq")
            && PrefsBackup.isAllowedKey("update_history_open") && PrefsBackup.isAllowedKey("update_check_history_filter")
            && !PrefsBackup.isAllowedKey("lang") && !PrefsBackup.isAllowedKey("theme_mode")
            && !PrefsBackup.isAllowedKey("open.unknown.section") && !PrefsBackup.isAllowedKey("open.")
            && !PrefsBackup.isAllowedKey("Open.home.status") && !PrefsBackup.isAllowedKey("")
            && !PrefsBackup.isAllowedKey(null),
        "PrefsBackup.isAllowedKey accepts only exact whitelisted keys (no lang, theme or foreign open.* keys)");
    check(PrefsBackup.isBooleanKey("open.home.status") && PrefsBackup.isBooleanKey("update_history_open")
            && !PrefsBackup.isBooleanKey("update_check_history_filter") && !PrefsBackup.isBooleanKey("lang")
            && !PrefsBackup.isBooleanKey(null) && PrefsBackup.isValidFilter("all")
            && PrefsBackup.isValidFilter("success") && PrefsBackup.isValidFilter("failure")
            && !PrefsBackup.isValidFilter("bogus") && !PrefsBackup.isValidFilter("") && !PrefsBackup.isValidFilter(null),
        "PrefsBackup: boolean keys and the three filter values are typed precisely");

    // ---- 2. export: only valid whitelisted values, sorted and compact ----
    Map<String, Object> prefs = new HashMap<>();
    prefs.put("open.home.status", Boolean.TRUE);
    prefs.put("help.guide.faq", Boolean.FALSE);
    prefs.put("update_history_open", Boolean.TRUE);
    prefs.put("update_check_history_filter", "success");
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
            && json.contains("\"update_check_history_filter\":\"success\"")
            && json.contains("\"open.settings.update\":true"),
        "PrefsBackup.export: whitelisted booleans and the filter are written: " + json);
    check(!json.contains("lang") && !json.contains("theme_mode") && !json.contains("removed")
            && !json.contains("evil") && !json.contains("_bad") && !json.contains(" "),
        "PrefsBackup.export: foreign keys and outer whitespace are never written");
    int filterPos = json.indexOf("\"update_check_history_filter\"");
    int helpPos = json.indexOf("\"help.guide.faq\"");
    int openPos = json.indexOf("\"open.home.status\"");
    check(helpPos > 0 && helpPos < openPos && openPos < filterPos,
        "PrefsBackup.export: keys are sorted deterministically (help. < open. < update_)");
    String empty = PrefsBackup.export(null);
    check("{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{}}".equals(empty),
        "PrefsBackup.export(null) is a valid empty snapshot");
    PrefsBackup.Restore parsedEmpty = PrefsBackup.parse(empty);
    check(parsedEmpty.ok && parsedEmpty.values.isEmpty() && parsedEmpty.ignored == 0,
        "PrefsBackup: an empty snapshot parses as ok with no values and no ignored keys");

    // ---- 3. round-trip + determinism ----
    PrefsBackup.Restore r = PrefsBackup.parse(json);
    check(r.ok && r.ignored == 0 && r.values.size() == 5
            && Boolean.TRUE.equals(r.values.get("open.home.status"))
            && Boolean.FALSE.equals(r.values.get("help.guide.faq"))
            && Boolean.TRUE.equals(r.values.get("update_history_open"))
            && "success".equals(r.values.get("update_check_history_filter")),
        "PrefsBackup: a valid backup round-trips with only the whitelisted values");
    check(PrefsBackup.export(r.values).equals(json),
        "PrefsBackup: export -> parse -> export is idempotent");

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
            + "\"update_check_history_filter\":\"bogus\","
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
            && mr.ignored == 9,
        "PrefsBackup.parse keeps only whitelisted, correctly typed entries and counts the 9 dropped ones (got " + mr.ignored + ")");
    String wrongFilter =
        "{\"app\":\"PadFont\",\"schema\":1,\"prefs\":{\"update_check_history_filter\":42,\"update_history_open\":\"x\"}}";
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
      if (!fr.ok || fr.values.size() != 36 || !f.equals(fr.values.get(PrefsBackup.FILTER_KEY))) fullOk = false;
    }
    check(fullOk, "PrefsBackup: all 35 boolean keys + each of the 3 filter values round-trip (36 values)");

    // ---- 7. source contract ----
    String src = read("src/dev/warage/padfont/PrefsBackup.java");
    String main = read("src/dev/warage/padfont/MainActivity.java");
    String runner = read("tests/run-tests.sh");
    check(src.contains("public final class PrefsBackup")
            && src.contains("public static final int MAX_JSON_CHARS = 8192;")
            && src.contains("public static String maskTokens") == false
            && src.contains("public static String export(Map<String, ?> prefs)")
            && src.contains("public static Restore parse(String json)")
            && runner.contains("src/dev/warage/padfont/PrefsBackup.java")
            && runner.contains("tests/dev/warage/padfont/PrefsBackupTest.java"),
        "PrefsBackup: model and test are wired into run-tests.sh");
    check(main.contains("private void buildPrefsBackupSection(LinearLayout page)")
            && main.contains("PrefsBackup.export(snapshotPrefs(p))")
            && main.contains("PrefsBackup.parse(text)")
            && main.contains("for (String key : PrefsBackup.allKeys()) {")
            && main.contains("ed.remove(key);")
            && main.contains("this::copyPrefsBackup")
            && main.contains("this::showRestorePrefsDialog"),
        "v1.3.10 MainActivity: Settings card copies/restores the whitelisted screen-state backup");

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
