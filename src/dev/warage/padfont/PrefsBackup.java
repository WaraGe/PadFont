// SPDX-License-Identifier: GPL-3.0-only
// PadFont v1.3.10 → v1.3.19 — screen-state backup/restore JSON (accordion open/help state +
// update-history collapse/filter + record-area expand state + download-history filter),
// pure Java so the JVM tests pin every boundary. v1.3.19: the check filter key follows the
// sibling apps' update_history_filter; a v1.3.10–v1.3.18 backup's update_check_history_filter is
// still accepted on restore and mapped to the new key.
package dev.warage.padfont;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * v1.3.10 (v1.3.9 next candidate 1): the settings backup JSON for screen state — the accordion
 * open/help booleans of every {@link AccordionPrefs#KEYS} section (17 sections × 2 = 34 keys),
 * the update popup's history toggle ({@code update_history_open}) and the check-history filter
 * chip ({@code update_history_filter} — v1.3.19; v1.3.10–v1.3.18 wrote
 * {@code update_check_history_filter}, which restore still accepts and maps to the new key).
 *
 * <p>v1.3.17 (v1.3.16 candidate 2): the record-area expand state ({@code update_records_open},
 * boolean) and the download-history filter chip ({@code update_download_history_filter}, one of
 * all/ok/http403/http5xx/timeout/checksum/shaasset/space/other — v1.3.18 widened the seven keys
 * with HTTP 5xx and 그 밖의 실패) join the whitelist so a restored backup on a new device brings
 * back the same records screen as well (36 booleans + 2 strings = 38 keys).
 *
 * <p>Why: those preferences live only in the app's {@code ui} prefs file, so a reinstall, a new
 * device or a cleared data folder resets every accordion and the history filter. The backup is a
 * small, strictly validated JSON document:
 *
 * <pre>
 * {"app":"PadFont","schema":1,"prefs":{"help.guide.faq":false,"open.home.status":true,
 *  "update_history_filter":"success","update_download_history_filter":"http403",
 *  "update_history_open":true,"update_records_open":true}}
 * </pre>
 *
 * <ul>
 *   <li>{@link #export(Map)} writes only whitelisted keys that hold a valid value (Boolean for
 *       the accordion/help/history toggle/record-area keys, one of all/success/failure for the
 *       check filter, one of the seven download filter keys for the download filter) in sorted
 *       order — never lang, theme, update or any other preference;</li>
 *   <li>{@link #parse(String)} accepts only this app's {@code schema 1} document (up to
 *       {@link #MAX_JSON_CHARS} characters, parsed by the depth-capped JSON reader), keeps only
 *       whitelisted keys with the right type and counts every unknown key or wrong-typed value
 *       as ignored — a tampered backup can never write an arbitrary preference;</li>
 *   <li>{@link #allKeys()} is the complete whitelist; on restore every whitelisted key missing
 *       from the backup is cleared so the restored screen state is exactly the backup's snapshot
 *       (no other pref is ever touched).</li>
 * </ul>
 */
public final class PrefsBackup {
  private PrefsBackup() {}

  /** App marker written to and required from a backup document. */
  public static final String APP = "PadFont";
  /** Backup schema version (1 = PadFont v1.3.10). */
  public static final int SCHEMA = 1;
  /** The update popup's "확인 기록 자세히" toggle pref (boolean). */
  public static final String HISTORY_OPEN_KEY = "update_history_open";
  /** v1.3.17: the update card's record-area expand toggle pref (boolean, 기록 펼치기/접기). */
  public static final String RECORDS_OPEN_KEY = "update_records_open";
  /** The check-history filter chip pref (all/success/failure) — the sibling apps' key since v1.3.19. */
  public static final String FILTER_KEY = "update_history_filter";
  /**
   * v1.3.19: the key v1.3.10–v1.3.18 wrote in backups. Restore accepts it (only when the new key
   * is absent) and stores it under {@link #FILTER_KEY}; it is never exported or applied as-is.
   */
  public static final String LEGACY_FILTER_KEY = "update_check_history_filter";
  /** v1.3.17: the download-history filter chip pref (all/ok/http403/http5xx/timeout/checksum/shaasset/space/other). */
  public static final String DL_FILTER_KEY = "update_download_history_filter";
  /** Longest backup JSON accepted (a full snapshot is under 1.5 KB). */
  public static final int MAX_JSON_CHARS = 8192;

  /** Result of {@link #parse(String)}: ok + allowed values (sorted) or an error code. */
  public static final class Restore {
    public final boolean ok;
    /** Whitelisted keys with validated values (Boolean or String), sorted; empty on failure. */
    public final Map<String, Object> values;
    /** How many entries were dropped (unknown key, wrong type or invalid filter value). */
    public final int ignored;
    /** Short internal error code ("empty", "too long", "not object", "app", "schema", "prefs"). */
    public final String error;

    Restore(boolean ok, Map<String, Object> values, int ignored, String error) {
      this.ok = ok;
      this.values = values == null ? Collections.<String, Object>emptyMap() : values;
      this.ignored = ignored;
      this.error = error == null ? "" : error;
    }
  }

  /** Every boolean key in the backup: open.* / help.* of the 17 sections + update_history_open + update_records_open. */
  public static List<String> booleanKeys() {
    List<String> keys = new ArrayList<>(AccordionPrefs.KEYS.length * 2 + 2);
    for (String section : AccordionPrefs.KEYS) {
      keys.add(AccordionPrefs.OPEN_PREFIX + section);
      keys.add(AccordionPrefs.HELP_PREFIX + section);
    }
    keys.add(HISTORY_OPEN_KEY);
    keys.add(RECORDS_OPEN_KEY);
    return Collections.unmodifiableList(keys);
  }

  /** Every key in the backup whitelist (36 booleans + the two filter keys = 38). */
  public static List<String> allKeys() {
    List<String> keys = new ArrayList<>(booleanKeys());
    keys.add(FILTER_KEY);
    keys.add(DL_FILTER_KEY);
    return Collections.unmodifiableList(keys);
  }

  /** True for a key that may appear in a backup (exact, case-sensitive). */
  public static boolean isAllowedKey(String key) {
    if (key == null) return false;
    return HISTORY_OPEN_KEY.equals(key)
        || RECORDS_OPEN_KEY.equals(key)
        || FILTER_KEY.equals(key)
        || DL_FILTER_KEY.equals(key)
        || AccordionPrefs.isKnownPref(key);
  }

  /** True for keys whose backup value must be a JSON boolean. */
  public static boolean isBooleanKey(String key) {
    return key != null
        && (HISTORY_OPEN_KEY.equals(key)
            || RECORDS_OPEN_KEY.equals(key)
            || AccordionPrefs.isKnownPref(key));
  }

  /**
   * True only for a check-history filter value — the three basic chips (all / success / failure)
   * and, since v1.3.20, the five failure-class keys (403 / 5xx / timeout / offline / other).
   */
  public static boolean isValidFilter(String filter) {
    return UpdateHistory.isValidFilter(filter);
  }

  /**
   * v1.3.17 · v1.3.18: true only for one of the nine download-history filter keys of this app
   * (all / ok / http403 / http5xx / timeout / checksum / shaasset / space / other) — the exact
   * stored value, no trimming or legacy v1.3.16 "fail".
   */
  public static boolean isValidDownloadFilter(String filter) {
    return DownloadHistory.isFilterKey(filter);
  }

  /**
   * Serialises the current screen-state prefs to the compact backup JSON. Only whitelisted keys
   * holding a valid type are written (sorted), so a damaged or foreign pref never leaks into the
   * backup. Null or empty prefs give a valid empty snapshot.
   */
  public static String export(Map<String, ?> prefs) {
    TreeMap<String, Object> sorted = new TreeMap<>();
    if (prefs != null) {
      for (String key : booleanKeys()) {
        Object v = prefs.get(key);
        if (v instanceof Boolean) sorted.put(key, v);
      }
      Object filter = prefs.get(FILTER_KEY);
      if (filter instanceof String && isValidFilter((String) filter)) {
        sorted.put(FILTER_KEY, filter);
      }
      Object dlFilter = prefs.get(DL_FILTER_KEY);
      if (dlFilter instanceof String && isValidDownloadFilter((String) dlFilter)) {
        sorted.put(DL_FILTER_KEY, dlFilter);
      }
    }
    StringBuilder sb = new StringBuilder();
    sb.append("{\"app\":\"").append(APP).append("\",\"schema\":").append(SCHEMA).append(",\"prefs\":{");
    boolean first = true;
    for (Map.Entry<String, Object> e : sorted.entrySet()) {
      if (!first) sb.append(',');
      first = false;
      sb.append(jsonString(e.getKey())).append(':');
      if (e.getValue() instanceof Boolean) sb.append(e.getValue());
      else sb.append(jsonString((String) e.getValue()));
    }
    return sb.append("}}").toString();
  }

  /**
   * Parses and validates a backup JSON. Never throws: a wrong app marker, another schema, a
   * non-object root, a missing/non-object "prefs" map, an empty or over-long document is
   * refused ({@code ok == false}); inside a valid document only whitelisted keys with the right
   * type survive and every unknown key or wrong value is counted in {@link Restore#ignored}.
   */
  public static Restore parse(String json) {
    if (json == null) return new Restore(false, null, 0, "empty");
    String text = json.trim();
    if (text.isEmpty()) return new Restore(false, null, 0, "empty");
    if (text.length() > MAX_JSON_CHARS) return new Restore(false, null, 0, "too long");
    Object root = AppUpdater.parseJsonDocument(text);
    if (!(root instanceof Map)) return new Restore(false, null, 0, "not object");
    Map<?, ?> m = (Map<?, ?>) root;
    Object app = m.get("app");
    if (!(app instanceof String) || !APP.equals(app)) return new Restore(false, null, 0, "app");
    Object schema = m.get("schema");
    if (!isSchemaOne(schema)) return new Restore(false, null, 0, "schema");
    Object prefsObj = m.get("prefs");
    if (!(prefsObj instanceof Map)) return new Restore(false, null, 0, "prefs");
    Map<?, ?> prefs = (Map<?, ?>) prefsObj;
    TreeMap<String, Object> out = new TreeMap<>();
    String legacyFilter = null;
    int ignored = 0;
    for (Map.Entry<?, ?> e : prefs.entrySet()) {
      Object rawKey = e.getKey();
      if (!(rawKey instanceof String)) {
        ignored++;
        continue;
      }
      String key = (String) rawKey;
      Object v = e.getValue();
      if (isBooleanKey(key)) {
        if (v instanceof Boolean) out.put(key, v);
        else ignored++;
      } else if (FILTER_KEY.equals(key)) {
        if (v instanceof String && isValidFilter((String) v)) out.put(key, v);
        else ignored++;
      } else if (LEGACY_FILTER_KEY.equals(key)) {
        // v1.3.19: a backup from v1.3.10–v1.3.18 keeps its remembered check filter.
        if (v instanceof String && isValidFilter((String) v)) legacyFilter = (String) v;
        else ignored++;
      } else if (DL_FILTER_KEY.equals(key)) {
        if (v instanceof String && isValidDownloadFilter((String) v)) out.put(key, v);
        else ignored++;
      } else {
        ignored++;
      }
    }
    if (legacyFilter != null && !out.containsKey(FILTER_KEY)) {
      out.put(FILTER_KEY, legacyFilter);
    }
    return new Restore(true, Collections.unmodifiableMap(out), ignored, "");
  }

  /** Schema must be the integral number 1 (a string "1", 1.5, 2 or true is refused). */
  private static boolean isSchemaOne(Object schema) {
    if (schema instanceof Long || schema instanceof Integer || schema instanceof Short || schema instanceof Byte) {
      return ((Number) schema).longValue() == SCHEMA;
    }
    if (schema instanceof Number) {
      double d = ((Number) schema).doubleValue();
      return !Double.isNaN(d) && !Double.isInfinite(d) && d == (double) SCHEMA;
    }
    return false;
  }

  /** Minimal JSON string literal for keys (ASCII letters, '.', '_') and filter values. */
  private static String jsonString(String s) {
    if (s == null) return "\"\"";
    StringBuilder b = new StringBuilder("\"");
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '"' || c == '\\') {
        b.append('\\').append(c);
      } else if (c < 0x20 || c == 0x7F) {
        b.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
      } else {
        b.append(c);
      }
    }
    return b.append('"').toString();
  }
}
