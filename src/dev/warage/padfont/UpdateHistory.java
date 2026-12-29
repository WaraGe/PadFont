// SPDX-License-Identifier: GPL-3.0-only
// PadFont v1.3.6 → v1.3.7 — the last three update-check results (success/failure, time, classified reason),
// per-failure next-step guidance and a failure-count summary, plus diagnostics text, pure Java.
package dev.warage.padfont;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * v1.3.6 (PadCTS v1.3.7 · PadRemote v0.1.25 · PayCal v0.5.2 cross-patch): the last three
 * update-check results shown as three lines on the update card — success or failure, the check
 * time and a short classified failure reason — plus the multi-line diagnostics report copied or
 * shared from the card. Pure Java (only the strict release JSON reader and the pure-Java {@link
 * Lang} table, no Android imports), so the JVM tests pin every boundary:
 *
 * <ul>
 *   <li>{@link #append(String, boolean, long, String)} puts the newest result first and keeps at
 *       most {@link #MAX_RECORDS} (3) entries; a time of 0 or below (or beyond {@link
 *       #MAX_AT_MS}) is not stored, and a damaged previous value starts an empty history instead
 *       of throwing;</li>
 *   <li>{@link #parse(String)} ignores a non-array, an over-long (over {@link #MAX_RAW_CHARS}) or
 *       tampered value and every entry whose ok/at has the wrong shape, never throws; a stored
 *       time past {@link #MAX_AT_MS} (for example {@code 1e300}) is a damaged value and is
 *       skipped;</li>
 *   <li>a failure reason goes through {@link #sanitizeError(String)}: ANSI escapes, control and
 *       FORMAT characters are dropped, newlines fold to one space and the text is clipped to
 *       {@link #MAX_ERROR_CHARS} (surrogate safe) — remote or device text never reaches the card
 *       or TalkBack raw;</li>
 *   <li>{@link #failureReasonKey(String)} classifies the reason (HTTP status — HTTP 403 its own
 *       class, another HTTP code with its number — then offline → timed out → TLS → unexpected
 *       response → blocked request; a combined {@code HTTP 403 / timed out} is HTTP 403 first)
 *       and {@link #line(Record, String)} builds
 *       one localized card line: {@code 성공 · 12-29 17:40} or
 *       {@code 실패 · 12-29 17:40 — HTTP 403 (한도 초과·접근 거부)};</li>
 *   <li>{@link #diagnostics(String, String, String, String, String, String, List)} builds the
 *       report for [진단 복사]/[진단 공유]: every value is cleaned to one line, the history part
 *       keeps at most three lines and the whole report is capped at {@link #MAX_REPORT_CHARS}.</li>
 *   <li>v1.3.7 (PadCTS v1.3.8 · SmoothOS v0.4.7 · PayCal v0.5.3 cross-patch): {@link
 *       #nextActionKey(String)} / {@link #nextAction(Record)} give the one-line next step for the
 *       three failures a user can act on (offline · HTTP 403 · timed out), shown as a callout on
 *       the update card and popup; {@link #summaryLine(List)} condenses the stored records into
 *       one localized line (success/failure counts and per-reason counts).</li>
 * </ul>
 */
public final class UpdateHistory {
  private UpdateHistory() {}

  /** Entries kept for the card (three lines). */
  public static final int MAX_RECORDS = 3;
  /** Longest failure reason on one line (surrogate-safe clip with an ellipsis). */
  public static final int MAX_ERROR_CHARS = 120;
  /** Stored history text longer than this is treated as damaged and not read. */
  public static final int MAX_RAW_CHARS = 4096;
  /** Longest raw failure text inspected before cleaning (guards against huge exception text). */
  static final int MAX_RAW_ERROR_CHARS = 4096;
  /**
   * Sane upper bound for a stored check time (ms, 2100-01-01T00:00:00Z). Anything beyond is a
   * damaged value and is discarded — before, a crafted {@code "at":1e300} (or a far-future
   * clock) could still be shown as a bogus date on the card.
   */
  public static final long MAX_AT_MS = 4_102_444_800_000L;
  /** Longest single line of the diagnostics report (surrogate-safe clip with an ellipsis). */
  public static final int MAX_LINE_CHARS = 200;
  /** Longest whole diagnostics report shared or copied (surrogate-safe clip with an ellipsis). */
  public static final int MAX_REPORT_CHARS = 2000;

  /** One check result. */
  public static final class Record {
    public final boolean ok;
    public final long atMs;
    public final String error;

    public Record(boolean ok, long atMs, String error) {
      this.ok = ok;
      this.atMs = atMs;
      this.error = error == null ? "" : error;
    }

    /** True only for a failed check with a reason. */
    public boolean hasError() {
      return !ok && !error.isEmpty();
    }
  }

  /** A sane stored/derived check time: 0 or below and anything past {@link #MAX_AT_MS} → 0. */
  public static long cleanAt(long atMs) {
    return atMs > 0L && atMs <= MAX_AT_MS ? atMs : 0L;
  }

  /**
   * One safe line of a failure reason: the input is capped first, then {@link Diagnostics#clip}
   * drops ANSI escapes, control/FORMAT characters and lone surrogates, folds whitespace runs
   * into single spaces and clips to {@link #MAX_ERROR_CHARS} (surrogate safe, with an ellipsis).
   * Never null.
   */
  public static String sanitizeError(String raw) {
    if (raw == null) return "";
    String bounded = raw.length() > MAX_RAW_ERROR_CHARS ? raw.substring(0, MAX_RAW_ERROR_CHARS) : raw;
    return Diagnostics.clip(bounded, MAX_ERROR_CHARS);
  }

  /** One safe value line for the diagnostics report (capped first, cleaned, clipped to 200). */
  public static String cleanLine(String raw) {
    if (raw == null) return "";
    String bounded = raw.length() > MAX_RAW_ERROR_CHARS ? raw.substring(0, MAX_RAW_ERROR_CHARS) : raw;
    return Diagnostics.clip(bounded, MAX_LINE_CHARS);
  }

  // ---------------------------------------------------------------- v1.3.6 failure classification

  /**
   * Lang key of the short failure classification, or "" when the text matches none. The checks
   * run in this order:
   *
   * <ol>
   *   <li>HTTP status — the first {@code HTTP <3-digit>} code (400–599): 403 is its own class,
   *       any other status {@code update_reason_http} (formatted with the code by {@link
   *       #reasonLabel(String)}). Checked before everything else because the checker joins the
   *       API error and the web-fallback error with " / ", so {@code HTTP 403 rate limit /
   *       timed out} is a rate-limited API first and {@code HTTP 503 / timed out} keeps its
   *       status;</li>
   *   <li>offline — DNS failure ("unable to resolve host", "unknownhost", "no address
   *       associated", "could not resolve host", or a message that is only a GitHub host name
   *       such as {@code api.github.com}), "failed to connect", "network is unreachable",
   *       "no route to host", "enetcunnreach", "enetunreach", "errname not resolved";</li>
   *   <li>timed out — "timed out", "timeout", "time out";</li>
   *   <li>TLS — "ssl", "handshake", "certificate", "trust anchor";</li>
   *   <li>unexpected response format — "invalid release json", "bad release tag", "not found in
   *       page", "invalid json", "release JSON is not an object", "release has no tag_name",
   *       "empty JSON", JSON parse errors;</li>
   *   <li>blocked request / redirect — "blocked redirect", "disallowed download url", "disallowed
   *       check url", "bad redirect", "redirect without location", "too many redirects",
   *       "redirect to untrusted tag location".</li>
   * </ol>
   *
   * Never throws.
   */
  public static String failureReasonKey(String rawError) {
    String error = sanitizeError(rawError);
    if (error.isEmpty()) return "";
    String lower = error.toLowerCase(Locale.ROOT);
    int code = httpStatus(error);
    if (code == 403) return "update_reason_http_403";
    if (code > 0) return "update_reason_http";
    if (containsAny(lower, "unable to resolve host", "unknownhost", "no address associated",
        "failed to connect", "network is unreachable", "network unreachable", "no route to host",
        "enetcunnreach", "enetunreach", "errname not resolved", "could not resolve host")
        || isHostOnlyOffline(lower)) {
      return "update_reason_offline";
    }
    if (containsAny(lower, "timed out", "timeout", "time out")) return "update_reason_timeout";
    if (containsAny(lower, "ssl", "handshake", "certificate", "trust anchor")) {
      return "update_reason_tls";
    }
    if (containsAny(lower, "invalid release json", "bad release tag", "not found in page",
        "invalid json", "draft release", "prerelease release", "release json is not an object",
        "release has no tag_name", "no release tag", "empty json", "trailing data in json",
        "unexpected end of json", "unterminated", "bad unicode escape",
        "unescaped control character", "bad release asset name", "bad escape", "bad number",
        "leading zero in number", "bad fraction in number", "bad exponent in number",
        "number out of range", "is not a string", "is not a boolean", "is not a number",
        "nesting too deep", "html response unreadable")) {
      return "update_reason_bad_response";
    }
    if (containsAny(lower, "blocked redirect", "disallowed download url", "disallowed check url",
        "bad redirect", "redirect without location", "too many redirects",
        "redirect to untrusted tag location", "untrusted tag location", "request blocked")) {
      return "update_reason_blocked";
    }
    return "";
  }

  /**
   * Localized short reason for the card: the classified label when one matches, otherwise the
   * cleaned error text itself (already bounded and single-line). Never null.
   */
  public static String reasonLabel(String rawError) {
    String key = failureReasonKey(rawError);
    if (key.isEmpty()) return sanitizeError(rawError);
    if ("update_reason_http".equals(key)) {
      int code = httpStatus(rawError);
      return Lang.f(key, String.valueOf(code));
    }
    return Lang.t(key);
  }

  /**
   * The first {@code HTTP <3-digit>} status code (400–599) in the cleaned reason — also matches
   * the checker's {@code redirect HTTP 404} wording — or 0 when there is none.
   */
  public static int httpStatus(String rawError) {
    String lower = sanitizeError(rawError).toLowerCase(Locale.ROOT);
    int from = 0;
    while (from < lower.length()) {
      int i = lower.indexOf("http ", from);
      if (i < 0) return 0;
      int p = i + 5;
      if (p + 3 <= lower.length()) {
        char a = lower.charAt(p);
        char b = lower.charAt(p + 1);
        char c = lower.charAt(p + 2);
        boolean digits = a >= '0' && a <= '9' && b >= '0' && b <= '9' && c >= '0' && c <= '9';
        boolean end = p + 3 == lower.length() || lower.charAt(p + 3) < '0' || lower.charAt(p + 3) > '9';
        if (digits && end) {
          int code = (a - '0') * 100 + (b - '0') * 10 + (c - '0');
          if (code >= 400 && code <= 599) return code;
        }
      }
      from = i + 5;
    }
    return 0;
  }

  private static boolean containsAny(String text, String... needles) {
    for (String n : needles) {
      if (n != null && !n.isEmpty() && text.contains(n)) return true;
    }
    return false;
  }

  /**
   * True when the cleaned error text is nothing but this project's GitHub hosts (one or two of
   * them joined by the checker's " / " separator or spaces) — a DNS failure whose exception
   * message is only the host name ({@code UnknownHostException: api.github.com}).
   */
  private static boolean isHostOnlyOffline(String lower) {
    boolean anyHost = false;
    String rest = lower;
    for (String host : new String[] {"api.github.com", "github.com",
        "objects.githubusercontent.com", "release-assets.githubusercontent.com"}) {
      if (rest.contains(host)) {
        anyHost = true;
        rest = rest.replace(host, " ");
      }
    }
    if (!anyHost) return false;
    rest = rest.replace("/", " ").replace(",", " ").replace(" ", "");
    return rest.isEmpty();
  }

  /**
   * One localized card line: {@code 성공 · 12-29 17:40} or {@code 실패 · 12-29 17:40 — HTTP 403
   * (한도 초과·접근 거부)}. A reason that matches no classification is shown as the cleaned text.
   * When {@code timeText} is empty the time is omitted.
   */
  public static String line(Record rec, String timeText) {
    if (rec == null) return "";
    String t = cleanLine(timeText);
    StringBuilder sb = new StringBuilder();
    sb.append(Lang.t(rec.ok ? "update_hist_ok" : "update_hist_fail"));
    if (!t.isEmpty()) sb.append(" \u00b7 ").append(t);
    if (rec.hasError()) {
      String why = reasonLabel(rec.error);
      if (!why.isEmpty()) sb.append(" \u2014 ").append(why);
    }
    return sb.toString();
  }

  // ---------------------------------------------------------------- v1.3.7 next action + summary

  /**
   * v1.3.7: Lang key of the one-line next step for a failure reason — offline · HTTP 403 · timed
   * out only (the three failures the user can do something about), or "" for any other reason.
   * Never throws.
   */
  public static String nextActionKey(String rawError) {
    String key = failureReasonKey(rawError);
    if ("update_reason_offline".equals(key)) return "update_next_offline";
    if ("update_reason_http_403".equals(key)) return "update_next_http_403";
    if ("update_reason_timeout".equals(key)) return "update_next_timeout";
    return "";
  }

  /** v1.3.7: localized one-line next step for a raw failure reason, or "" when none applies. */
  public static String nextAction(String rawError) {
    String key = nextActionKey(rawError);
    return key.isEmpty() ? "" : Lang.t(key);
  }

  /** v1.3.7: next step for a failed record only (null / successful records give ""). */
  public static String nextAction(Record rec) {
    if (rec == null || rec.ok) return "";
    return nextAction(rec.error);
  }

  /**
   * v1.3.7: one localized summary line of the stored records (newest-first list, null entries
   * skipped): success/failure counts plus how many times each classified failure reason occurred,
   * for example {@code 성공 1 · 실패 2 · HTTP 403 (한도 초과·접근 거부) ×1, 오프라인 ×1}. Reasons
   * keep their first-seen order and are counted by their localized label (already cleaned and
   * bounded by {@link #reasonLabel(String)}). Empty when there is no valid record.
   */
  public static String summaryLine(List<Record> records) {
    if (records == null || records.isEmpty()) return "";
    int ok = 0;
    int fail = 0;
    Map<String, Integer> reasons = new java.util.LinkedHashMap<>();
    for (Record r : records) {
      if (r == null) continue;
      if (r.ok) {
        ok++;
        continue;
      }
      fail++;
      if (!r.hasError()) continue;
      String why = reasonLabel(r.error);
      if (why.isEmpty()) continue;
      Integer prev = reasons.get(why);
      reasons.put(why, prev == null ? 1 : prev + 1);
    }
    if (ok + fail == 0) return "";
    StringBuilder sb = new StringBuilder(Lang.f("update_hist_summary", ok, fail));
    if (!reasons.isEmpty()) {
      sb.append(" · ");
      boolean first = true;
      for (Map.Entry<String, Integer> e : reasons.entrySet()) {
        if (!first) sb.append(", ");
        first = false;
        sb.append(e.getKey()).append(" \u00d7").append(e.getValue());
      }
    }
    return sb.toString();
  }

  // ---------------------------------------------------------------- v1.3.6 diagnostics report

  /**
   * The [진단 복사]/[진단 공유] report: a title line plus app version, last check result, latest
   * version, APK size, downloaded update, installed signing key and the last three check lines
   * (each already built with {@link #line(Record, String)}). Empty values are skipped, every
   * value is cleaned to one line with {@link #cleanLine(String)} and the whole report is capped
   * at {@link #MAX_REPORT_CHARS}. Never null.
   */
  public static String diagnostics(
      String appVersion,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines) {
    StringBuilder sb = new StringBuilder();
    sb.append(Lang.t("update_diag_title"));
    appendReportLine(sb, "update_diag_app", appVersion);
    appendReportLine(sb, "update_diag_last", lastLine);
    appendReportLine(sb, "update_diag_latest", latestLine);
    appendReportLine(sb, "update_diag_apk_size", apkSizeLine);
    appendReportLine(sb, "update_diag_pending", pendingLine);
    appendReportLine(sb, "update_diag_signer", installedFp);
    if (historyLines != null && !historyLines.isEmpty()) {
      int shown = 0;
      StringBuilder hist = new StringBuilder();
      for (String h : historyLines) {
        if (shown >= MAX_RECORDS) break;
        String clean = cleanLine(h);
        if (clean.isEmpty()) continue;
        if (hist.length() > 0) hist.append('\n');
        hist.append("\u2022 ").append(clean);
        shown++;
      }
      if (shown > 0) {
        sb.append('\n').append(Lang.f("update_diag_history", shown)).append(":\n").append(hist);
      }
    }
    return clipReport(sb.toString());
  }

  private static void appendReportLine(StringBuilder sb, String labelKey, String value) {
    String clean = cleanLine(value);
    if (clean.isEmpty()) return;
    sb.append('\n').append(Lang.t(labelKey)).append(": ").append(clean);
  }

  /** Surrogate-safe length cap of the whole diagnostics report ({@link #MAX_REPORT_CHARS}). */
  public static String clipReport(String raw) {
    if (raw == null) return "";
    if (raw.length() <= MAX_REPORT_CHARS) return raw;
    int end = MAX_REPORT_CHARS - 1;
    if (end > 0 && Character.isHighSurrogate(raw.charAt(end - 1))) end--;
    return raw.substring(0, end) + "\u2026";
  }

  /** Toast sentence when the OS share sheet could not be opened and the clipboard was used instead. */
  public static String shareFallbackMessage(boolean copied) {
    return Lang.t(copied ? "update_diag_share_fallback_copied" : "update_diag_share_fallback_failed");
  }

  // ---------------------------------------------------------------- storage

  /** Reads the stored history (newest first, at most MAX_RECORDS). A damaged value is an empty list. */
  public static List<Record> parse(String raw) {
    List<Record> out = new ArrayList<>();
    if (raw == null) return out;
    String text = raw.trim();
    if (text.isEmpty() || text.length() > MAX_RAW_CHARS) return out;
    Object root = AppUpdater.parseJsonDocument(text);
    if (!(root instanceof List)) return out;
    for (Object o : (List<?>) root) {
      if (out.size() >= MAX_RECORDS) break;
      if (!(o instanceof Map)) continue;
      Map<?, ?> m = (Map<?, ?>) o;
      Object okVal = m.get("ok");
      Object atVal = m.get("at");
      if (!(okVal instanceof Boolean)) continue;
      long at = wholeNumber(atVal);
      if (at <= 0L || at > MAX_AT_MS) continue;
      boolean ok = (Boolean) okVal;
      Object errVal = m.get("error");
      String err = !ok && errVal instanceof String ? sanitizeError((String) errVal) : "";
      out.add(new Record(ok, at, err));
    }
    return out;
  }

  /**
   * An integral JSON number inside the sane time range (0 &lt; at ≤ {@link #MAX_AT_MS}), or -1
   * (booleans, strings, NaN/Infinity, fractions and 1e300 are refused before any narrowing cast).
   */
  private static long wholeNumber(Object v) {
    if (v instanceof Long || v instanceof Integer || v instanceof Short || v instanceof Byte) {
      long n = ((Number) v).longValue();
      return n > 0L && n <= MAX_AT_MS ? n : -1L;
    }
    if (v instanceof Number) {
      double d = ((Number) v).doubleValue();
      if (Double.isNaN(d) || Double.isInfinite(d) || d != Math.rint(d)) return -1L;
      if (d <= 0.0 || d > (double) MAX_AT_MS) return -1L;
      return (long) d;
    }
    return -1L;
  }

  /**
   * Puts one new result in front of the stored history and serialises the newest MAX_RECORDS
   * entries as compact JSON. A time of 0 or below (or beyond {@link #MAX_AT_MS}) is not stored;
   * a damaged old value is ignored.
   */
  public static String append(String raw, boolean ok, long atMs, String error) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    if (atMs > 0L && atMs <= MAX_AT_MS) {
      all.add(new Record(ok, atMs, ok ? "" : sanitizeError(error)));
    }
    for (Record r : prev) {
      if (all.size() >= MAX_RECORDS) break;
      if (r != null) all.add(r);
    }
    if (all.isEmpty()) return "";
    StringBuilder b = new StringBuilder("[");
    for (int i = 0; i < all.size(); i++) {
      Record r = all.get(i);
      if (i > 0) b.append(',');
      b.append("{\"ok\":").append(r.ok)
          .append(",\"at\":").append(r.atMs)
          .append(",\"error\":").append(jsonString(r.error)).append('}');
    }
    return b.append(']').toString();
  }

  /** Minimal JSON string literal (only control / quote / backslash need escaping after sanitizeError). */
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
