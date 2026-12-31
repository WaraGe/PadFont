// SPDX-License-Identifier: GPL-3.0-only
// PadFont v1.3.12 → v1.3.21 — last ten update-download outcomes (result · time · elapsed ms ·
// file · reason) with failed/success detail dialogs, the [다시 다운로드] shortcut, pending-APK
// cleanup, [복사] / long-press copy, one-line statistics, separate checksum / API digest labels,
// failure-class filter chips (HTTP 5xx · 그 밖의 실패 included), the success-rate trend line, the
// failure-class counts line of the [진단 공유] header, the signing-key line of the waiting APK and
// the filter pref helpers (update_download_history_filter), pure Java.
// PadCTS v1.3.14 → v1.3.23, SmoothOS v0.5.4 → v0.6.2, PayCal v0.6.1 → v0.6.8, PadGuard v0.3.12,
// PadRemote v0.1.40 parity.
// v1.3.21: migrateStoredFilter hygiene for the remembered download filter, [기록 요약] filter
// shortcuts (visibleFailureClasses · filterShortcutLabel) and isNewestFailure also comparing the
// SHA-256 prefixes.
// v1.3.22 (PayCal v0.6.9 · PadRemote v0.1.41 · PadGuard v0.3.14 parity): a TLS (secure
// connection) failure gets its own failure-class chip and count (FILTER_TLS), the selected
// failure-class chip clears back to 전체 on a second tap (toggleSelection), a non-class filter
// never gets a shortcut label, the cleared-history stash can be re-offered after recreation
// (canUndo), and categoryCountsLine skips unknown result codes before its 10-record window like
// every other aggregate.
package dev.warage.padfont;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * PadFont v1.3.12 (PadCTS v1.3.14 parity): the last {@link #MAX_RECORDS} (v1.3.19: 10 — was 3) update-download
 * outcomes, shown on the UPDATE card as {@code 다운로드 기록 (최근 3건)} with their own {@code
 * [기록 비우기]} and in the diagnostics report. Each record is structured:
 *
 * <ul>
 *   <li>{@link Record#result} — one of {@code ok}, {@code canceled}, {@code space}, {@code sha} or
 *       {@code failed} (the same codes v1.3.11 stored for the single last-download keys);
 *   <li>{@link Record#atMs} — when the download ended (sane range only, like {@link
 *       UpdateHistory#MAX_AT_MS});
 *   <li>{@link Record#elapsedMs} — v1.3.13: how long the download took in ms, measured with the
 *       monotonic {@link System#nanoTime()} clock (0 when not recorded / an old v1.3.12 record);
 *   <li>{@link Record#file} — the verified APK file name for a success (cleaned, token-masked,
 *       clipped to {@link #MAX_FILE_CHARS});
 *   <li>{@link Record#detail} — the cleaned, token-masked failure/cancel reason (clipped to
 *       {@link #MAX_DETAIL_CHARS}).
 * </ul>
 *
 * <p>{@link #append(String, String, long, String, String)} puts the newest record in front and
 * keeps at most three as compact JSON; an unknown result code, a zero/out-of-range time or a
 * damaged previous value never throws (the bad record is ignored / the old list is rewritten).
 * {@link #parse(String)} refuses a non-array, an over-long (over {@link #MAX_RAW_CHARS}) or
 * tampered value and every entry with a wrong-typed field. {@link #line(Record, String)} reuses
 * {@link UpdateHistory#lastDownloadLine(String, String, String, String)} so a record reads like
 * the v1.3.11 {@code 마지막 다운로드 결과} line — {@code 성공 · 12-29 21:40 · 275 ms ·
 * PadFont-1.3.13.apk}, {@code 취소 · 12-29 21:40 · 62 ms}, {@code 실패 · 12-29 21:40 · 1,003 ms ·
 * 저장 공간 부족}. The elapsed fragment is omitted when the record has none (old records).
 *
 * <p>v1.3.13 (PadCTS v1.3.15 parity): a failed record ({@code space} / {@code sha} / {@code
 * failed}) opens a detail dialog — {@link #detailTitle(Record)}, {@link #detailMessage(Record,
 * String)}, {@link #detailA11y(Record, String)} — with the token-masked full reason (up to {@link
 * #MAX_DETAIL_CHARS} = 200 chars), the elapsed time, the time, a next step ({@link
 * #nextAction(Record)}) and a {@code [다시 다운로드]} shortcut when {@link #retryable(Record)} says
 * trying the same release again can succeed.
 */
public final class DownloadHistory {
  private DownloadHistory() {}

  /** Records kept for the card and the diagnostics report (v1.3.19: 최근 10건 — was 3). */
  public static final int MAX_RECORDS = 10;
  /** Result code of a verified download (the newest pending APK is on disk). */
  public static final String RESULT_OK = "ok";
  /**
   * Longest stored JSON text read back (v1.3.19: 10 worst-case records round-trip comfortably —
   * raised from 4,096; {@link #append} drops the oldest records when a value would exceed it).
   */
  public static final int MAX_RAW_CHARS = 16384;
  /** Longest file name kept in one record. */
  public static final int MAX_FILE_CHARS = 80;
  /** Longest failure/cancel reason kept in one record. */
  public static final int MAX_DETAIL_CHARS = 200;
  /** Sane upper bound for a stored time (year 3000), same as {@link UpdateHistory#MAX_AT_MS}. */
  public static final long MAX_TIME_MS = UpdateHistory.MAX_AT_MS;
  /** v1.3.14 (SmoothOS v0.5.5 parity): hex digits kept from an expected / actual SHA-256 (8 per side). */
  public static final int MAX_SHA_STORE_CHARS = 16;
  /** v1.3.14: leading hex digits shown of a SHA-256 in the failure detail (8 followed by …). */
  public static final int SHA_PREFIX_CHARS = 8;
  /**
   * v1.3.13: sane upper bound for a stored download duration (10 minutes). The download core's
   * own budget is {@link AppUpdater#DOWNLOAD_TOTAL_MS} (3 minutes); a value above this is
   * treated as damaged and shown as no elapsed time.
   */
  public static final long MAX_ELAPSED_MS = 600_000L;
  /** Raw failure text inspected before cleaning (guards against huge exception text). */
  static final int MAX_RAW_DETAIL_CHARS = 2048;

  /** One download outcome. */
  public static final class Record {
    public final String result;
    public final long atMs;
    /** v1.3.13: download duration in ms from the monotonic clock, 0 when not recorded. */
    public final long elapsedMs;
    public final String file;
    public final String detail;
    /**
     * v1.3.14: cleaned hex prefixes (up to {@link #MAX_SHA_STORE_CHARS}) of the expected and the
     * received SHA-256 of a checksum failure — "" for every other outcome and for older records.
     */
    public final String shaExpected;
    public final String shaActual;

    /** v1.3.12 compatible constructor (no elapsed time). */
    public Record(String result, long atMs, String file, String detail) {
      this(result, atMs, 0L, file, detail, "", "");
    }

    Record(String result, long atMs, long elapsedMs, String file, String detail) {
      this(result, atMs, elapsedMs, file, detail, "", "");
    }

    /** v1.3.14: the full record, with the masked expected / actual SHA-256 of a sha failure. */
    Record(
        String result,
        long atMs,
        long elapsedMs,
        String file,
        String detail,
        String shaExpected,
        String shaActual) {
      this.result = normalizeResult(result);
      this.atMs = atMs;
      this.elapsedMs = cleanElapsed(elapsedMs);
      this.file = cleanFile(file);
      this.detail = cleanDetail(detail);
      // v1.3.14: only a failed outcome may carry SHA-256 prefixes — a success or cancel record
      // can never keep a stale expected / actual digest.
      boolean fail = isFailureCode(this.result);
      this.shaExpected = fail ? cleanSha(shaExpected) : "";
      this.shaActual = fail ? cleanSha(shaActual) : "";
    }
  }

  /**
   * v2.0.0 audit: builds the first record of an upgraded install from the legacy v1.3.11
   * single last-download keys ({@code update_last_dl_result} · {@code update_last_dl_at} ·
   * {@code update_last_dl_file} · {@code update_last_dl_detail}), or returns null when those
   * stored values are damaged. {@link #Record} normalizes an unknown result code to "" and keeps
   * {@code atMs} as given, so before a damaged legacy value (an unknown result code or a time
   * outside the sane range, e.g. year 3000 or a negative epoch) still became a list entry: the
   * card drew a download block with "최근 0건" records and [기록 비우기] counted and confirmed a
   * record that no aggregate ever showed. Only a known result code and a time inside
   * 1..{@link #MAX_TIME_MS} seed the record; anything else is ignored exactly like a damaged
   * stored JSON history.
   */
  public static Record legacyRecord(String result, long atMs, String file, String detail) {
    String res = normalizeResult(result);
    if (res.isEmpty() || atMs <= 0L || atMs > MAX_TIME_MS) return null;
    return new Record(res, atMs, 0L, file, detail, "", "");
  }

  /** v1.3.14: true for one of the three failure result codes (space · sha · failed). */
  private static boolean isFailureCode(String code) {
    return "space".equals(code) || "sha".equals(code) || "failed".equals(code);
  }

  /** Lower-case result code when it is one of the five known codes, else "". */
  public static String normalizeResult(String raw) {
    if (raw == null) return "";
    String r = raw.trim().toLowerCase(Locale.ROOT);
    if (RESULT_OK.equals(r)
        || "canceled".equals(r)
        || "space".equals(r)
        || "sha".equals(r)
        || "failed".equals(r)) {
      return r;
    }
    return "";
  }

  /** v1.3.13: true for a failed download record (space · sha · failed) — not ok or canceled. */
  public static boolean isFailure(Record rec) {
    if (rec == null) return false;
    return isFailureCode(rec.result);
  }

  /** v1.3.13: a plausible elapsed time — strictly positive and at most {@link #MAX_ELAPSED_MS}. */
  public static long cleanElapsed(long elapsedMs) {
    return elapsedMs > 0L && elapsedMs <= MAX_ELAPSED_MS ? elapsedMs : 0L;
  }

  /**
   * v1.3.13: localized elapsed-time fragment — {@code 275 ms} (group separators, six languages),
   * or "" when the record has no sane elapsed time (old v1.3.12 records, damaged values).
   */
  public static String elapsedText(long elapsedMs) {
    long ms = cleanElapsed(elapsedMs);
    if (ms <= 0L) return "";
    return Lang.f("update_hist_elapsed", String.format(Locale.ROOT, "%,d", ms));
  }

  /**
   * v1.3.14 (SmoothOS v0.5.5 parity): cleans one expected or received SHA-256 — only hex digits
   * are kept (lower-cased) and at most {@link #MAX_SHA_STORE_CHARS} of them, so a tampered or
   * foreign string can never smuggle anything else into the failure detail or the stored history.
   * "" when there is no hex digit at all.
   */
  public static String cleanSha(String raw) {
    if (raw == null) return "";
    StringBuilder b = new StringBuilder(MAX_SHA_STORE_CHARS);
    for (int i = 0; i < raw.length() && b.length() < MAX_SHA_STORE_CHARS; i++) {
      char c = Character.toLowerCase(raw.charAt(i));
      if ((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f')) b.append(c);
    }
    return b.toString();
  }

  /**
   * v1.3.14: the short front summary of one SHA-256 — its first {@link #SHA_PREFIX_CHARS} hex
   * digits plus one ellipsis (the rest is masked) — or "" when there is no hex digit. Always at
   * most {@link #SHA_PREFIX_CHARS} + 1 characters.
   */
  public static String shaPrefix(String raw) {
    String hex = cleanSha(raw);
    if (hex.isEmpty()) return "";
    return hex.substring(0, Math.min(SHA_PREFIX_CHARS, hex.length())) + "\u2026";
  }

  /**
   * v1.3.14 (SmoothOS v0.5.5 parity): one summary line comparing the expected and the received
   * SHA-256 prefixes ({@code SHA 기대 01234567… · 실제 fedcba98…}, six languages), or "" when
   * either side is missing so no partial line is ever shown.
   */
  public static String shaSummaryLine(String expected, String actual) {
    String e = shaPrefix(expected);
    String a = shaPrefix(actual);
    if (e.isEmpty() || a.isEmpty()) return "";
    return Lang.f("update_dl_detail_sha", e, a);
  }

  /**
   * v1.3.15 (SmoothOS v0.5.6 parity): {@code API 다이제스트 a1b2c3d4… · 체크섬 9f8e7d6c…} — the
   * separate wording for a digest-disagree failure (two published values, not a file hash). ""
   * when either side is missing.
   */
  public static String shaApiSummaryLine(String apiDigest, String checksumAsset) {
    String e = shaPrefix(apiDigest);
    String a = shaPrefix(checksumAsset);
    if (e.isEmpty() || a.isEmpty()) return "";
    return Lang.f("update_dl_detail_sha_api", e, a);
  }

  /**
   * v1.3.16 (SmoothOS v0.5.7 · PadCTS v1.3.18 parity): the localized cause of a damaged .sha256
   * asset whose detail token is {@code sha-asset:<cause>} ({@code len65} · {@code name} ·
   * {@code two} · {@code empty} · {@code format}), or "" for any other detail. An unknown cause
   * reads as the format error.
   */
  public static String shaAssetCause(String detail) {
    String d = cleanDetail(detail).toLowerCase(Locale.ROOT);
    if (!d.startsWith(AppUpdater.SHA_ASSET + ":")) return "";
    String cause = d.substring(AppUpdater.SHA_ASSET.length() + 1).trim();
    if (AppUpdater.ASSET_LEN65.equals(cause)) return Lang.t("update_dl_sha_asset_len65");
    if (AppUpdater.ASSET_TWO.equals(cause)) return Lang.t("update_dl_sha_asset_two");
    if (AppUpdater.ASSET_NAME.equals(cause)) return Lang.t("update_dl_sha_asset_name");
    if (AppUpdater.ASSET_EMPTY.equals(cause)) return Lang.t("update_dl_sha_asset_empty");
    return Lang.t("update_dl_sha_asset_format");
  }

  /**
   * v1.3.16 (SmoothOS v0.5.7 · PadCTS v1.3.18 parity): {@code 체크섬 파일 손상 · 원인: 65자 해시} —
   * the summary line of a damaged checksum file in the failure detail, separate from
   * {@link #shaSummaryLine} and {@link #shaApiSummaryLine}. "" when the detail is not a sha-asset
   * token.
   */
  public static String shaAssetSummaryLine(String detail) {
    String cause = shaAssetCause(detail);
    if (cause.isEmpty()) return "";
    return Lang.f("update_dl_detail_sha_asset", cause);
  }

  /** v1.3.16 (PadGuard v0.3.9 parity): number of non-null valid download records (bounded by MAX_RECORDS). */
  public static int validCount(List<Record> records) {
    int n = 0;
    if (records != null) {
      for (Record r : records) {
        if (r == null) continue;
        // v1.3.19 audit: an unknown result code ("") is not a valid outcome.
        if (normalizeResult(r.result).isEmpty()) continue;
        if (++n >= MAX_RECORDS) break;
      }
    }
    return n;
  }

  /**
   * v1.3.16 (PadCTS v1.3.18 parity): the per-outcome counts of the stored download records —
   * {@code 성공 1 · 취소 1 · 실패 1} plus each failure reason with its count in first-seen order
   * ({@code · 체크섬 불일치 ×1, 저장 공간 부족 ×1}). Success is {@code ok}; canceled is
   * {@code canceled}; every other result (space · sha · failed) counts as a failure. Empty list → "".
   */
  public static String countsLine(List<Record> records) {
    if (records == null) return "";
    int total = 0;
    int ok = 0;
    int canceled = 0;
    int failed = 0;
    Map<String, Integer> reasons = new java.util.LinkedHashMap<>();
    for (Record r : records) {
      if (r == null) continue;
      // v1.3.19 audit: a record whose result code is unknown (normalized to "") is not a valid
      // outcome — filter(), trendLine() and parse() already skip it, so the counts skip it too.
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (RESULT_OK.equals(res)) {
        ok++;
      } else if ("canceled".equals(res)) {
        canceled++;
      } else {
        failed++;
        String why = failureReasonLabel(r);
        if (!why.isEmpty()) {
          Integer prev = reasons.get(why);
          reasons.put(why, prev == null ? 1 : prev + 1);
        }
      }
    }
    if (total == 0) return "";
    StringBuilder sb = new StringBuilder(Lang.f("update_dl_counts", ok, canceled, failed));
    if (!reasons.isEmpty()) {
      sb.append(" \u00b7 ");
      boolean first = true;
      for (Map.Entry<String, Integer> e : reasons.entrySet()) {
        if (!first) sb.append(", ");
        first = false;
        sb.append(e.getKey()).append(" \u00d7").append(e.getValue());
      }
    }
    return sb.toString();
  }

  /**
   * v1.3.24 (PadGuard v0.3.16 · PadRemote v0.1.43 parity — [기록 요약] counts line compression):
   * the compact download counts line for the [기록 요약] dialog — {@code 성공 1 · 취소 1 · 실패 8}
   * without the per-reason breakdown. The failure-class line right under it already names every
   * class, so repeating long reason labels only padded the summary. The card and the share text
   * keep {@link #countsLine(List)}. Counts only the newest {@link #MAX_RECORDS} (10) valid
   * records (an unknown result code is skipped); "" when there is no valid record.
   */
  public static String summaryCountsLine(List<Record> records) {
    if (records == null) return "";
    int total = 0;
    int ok = 0;
    int canceled = 0;
    int failed = 0;
    for (Record r : records) {
      if (r == null) continue;
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (RESULT_OK.equals(res)) {
        ok++;
      } else if ("canceled".equals(res)) {
        canceled++;
      } else {
        failed++;
      }
    }
    if (total == 0) return "";
    return Lang.f("update_dl_counts", ok, canceled, failed);
  }

  /** Localized short label of one failed record's reason (space · checksum · digest · damaged asset · classified text). */
  private static String failureReasonLabel(Record rec) {
    if (rec == null) return "";
    if ("space".equals(rec.result)) return Lang.t("update_dl_reason_space");
    String why = UpdateHistory.reasonLabel(rec.detail);
    if (why.isEmpty()) why = Lang.t("update_error_unknown");
    return why;
  }

  /**
   * v1.3.16 (PayCal v0.6.3 parity): the short label of the newest failed download record (failure
   * only — ok and canceled rows are skipped), or "" when there is none. v1.3.17: reads the same
   * {@link #newestFailure(List)} record the [다시 다운로드] gate uses.
   */
  public static String newestFailureLabel(List<Record> records) {
    Record fail = newestFailure(records);
    if (fail == null) return "";
    return failureReasonLabel(fail);
  }

  // ---- v1.3.17 · v1.3.18: failure-class download filters (전체 · 성공 · HTTP 403 · HTTP 5xx · 시간 초과 · 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족 · 그 밖의 실패), PadCTS v1.3.19 · v1.3.20 parity

  /** v1.3.17: download-history filter key — every stored record. */
  public static final String FILTER_ALL = "all";
  /** v1.3.17: download-history filter key — verified ({@code ok}) downloads only. */
  public static final String FILTER_OK = "ok";
  /** v1.3.17: download-history filter key — failures classified as HTTP 403. */
  public static final String FILTER_HTTP_403 = "http403";
  /** v1.3.18: download-history filter key — failures classified as HTTP 5xx (500–599). */
  public static final String FILTER_HTTP_5XX = "http5xx";
  /** v1.3.17: download-history filter key — failures classified as a timeout. */
  public static final String FILTER_TIMEOUT = "timeout";
  /** v1.3.17: download-history filter key — checksum / API digest mismatch (and untokened sha failures). */
  public static final String FILTER_CHECKSUM = "checksum";
  /** v1.3.17: download-history filter key — a damaged published checksum file ({@code sha-asset:*}). */
  public static final String FILTER_SHA_ASSET = "shaasset";
  /** v1.3.17: download-history filter key — storage-space failures. */
  public static final String FILTER_SPACE = "space";
  /** v1.3.22 (PayCal v0.6.9 parity): download-history filter key — TLS (secure connection) failures. */
  public static final String FILTER_TLS = "tls";
  /** v1.3.18: every remaining failure outside the named classes (offline · 4xx other than 403 · blocked · unknown). */
  public static final String FILTER_OTHER = "other";
  private static final String[] FILTER_KEYS = {
    FILTER_ALL, FILTER_OK, FILTER_HTTP_403, FILTER_HTTP_5XX, FILTER_TIMEOUT, FILTER_CHECKSUM,
    FILTER_SHA_ASSET, FILTER_SPACE, FILTER_TLS, FILTER_OTHER
  };
  /**
   * v1.3.21 (PadCTS v1.3.23 · PayCal v0.6.8 parity): the "ui" pref that remembers the selected
   * download filter across restarts ({@code update_download_history_filter} — this app's own key,
   * mirrored in PrefsBackup.DL_FILTER_KEY). A valid key survives; a padded value is trimmed once
   * and anything damaged / non-String / unknown / over-long is removed at start-up.
   */
  public static final String PREF_FILTER = "update_download_history_filter";
  /** v1.3.21: longest stored download-filter value accepted (the longest real key is "checksum" = 8). */
  public static final int MAX_FILTER_CHARS = 16;
  /** v1.3.16 (PadGuard v0.3.9 parity): minimum records per history for the record-area compression. */
  public static final int MIN_COMPRESS_RECORDS = 3;

  /**
   * v1.3.17 · v1.3.18 (PadCTS v1.3.19 · v1.3.20 parity): the failure class of one failed record —
   * {@link #FILTER_HTTP_403} · {@link #FILTER_HTTP_5XX} · {@link #FILTER_TIMEOUT} ·
   * {@link #FILTER_CHECKSUM} · {@link #FILTER_SHA_ASSET} · {@link #FILTER_SPACE} ·
   * {@link #FILTER_TLS} · {@link #FILTER_OTHER} — or "" for a success or a cancel. Every failure
   * lands in exactly one class: the checks run in a fixed order — a space result or OS text is
   * storage, a {@code sha-asset:<cause>} token is a damaged checksum file (before its result
   * {@code sha} could read as a checksum mismatch), a checksum / digest mismatch label or any
   * other {@code sha} result is a checksum mismatch, then HTTP 403, timeout, TLS (v1.3.22 —
   * {@link UpdateHistory#failureReasonKey(String)} classifies HTTP and timeouts before TLS),
   * a server-side HTTP 5xx, and the catch-all 그 밖의 실패 (offline · HTTP 4xx other than 403 ·
   * blocked · unknown). Never throws.
   */
  public static String failureClassOf(Record rec) {
    if (rec == null) return "";
    String res = normalizeResult(rec.result);
    if (res.isEmpty() || RESULT_OK.equals(res) || "canceled".equals(res)) return "";
    if ("space".equals(res) || AppUpdater.isSpaceFailure(rec.detail)) return FILTER_SPACE;
    String key = UpdateHistory.failureReasonKey(rec.detail);
    if ("update_reason_sha_asset".equals(key)) return FILTER_SHA_ASSET;
    if ("update_reason_checksum_mismatch".equals(key)
        || "update_reason_digest_mismatch".equals(key)) {
      return FILTER_CHECKSUM;
    }
    if ("sha".equals(res)) return FILTER_CHECKSUM;
    if ("update_reason_http_403".equals(key)) return FILTER_HTTP_403;
    int status = UpdateHistory.httpStatus(rec.detail);
    if ("update_reason_http".equals(key) && status == 403) {
      return FILTER_HTTP_403;
    }
    if ("update_reason_timeout".equals(key)) return FILTER_TIMEOUT;
    // v1.3.22 (PayCal v0.6.9 parity): a TLS (secure connection) failure has its own filter now
    // instead of falling into the catch-all 그 밖의 실패.
    if ("update_reason_tls".equals(key)) return FILTER_TLS;
    // v1.3.18 (PadCTS v1.3.20 parity): a server-side HTTP 5xx gets its own filter before the
    // catch-all 그 밖의 실패.
    if ("update_reason_http".equals(key) && status >= 500 && status <= 599) {
      return FILTER_HTTP_5XX;
    }
    return FILTER_OTHER;
  }

  /** v1.3.18 · v1.3.22: number of download filter chip keys (10 — 전체 · 성공 · HTTP 403 · HTTP 5xx · 시간 초과 · 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족 · TLS · 그 밖의 실패). */
  public static int filterCount() {
    return FILTER_KEYS.length;
  }

  /** v1.3.17: filter key at a chip index ("" out of range). */
  public static String filterKeyAt(int index) {
    return index < 0 || index >= FILTER_KEYS.length ? "" : FILTER_KEYS[index];
  }

  /** v1.3.18 · v1.3.22: true only for one of the ten exact filter keys (a legacy v1.3.16 "fail" is not one). */
  public static boolean isFilterKey(String key) {
    if (key == null) return false;
    for (String k : FILTER_KEYS) if (k.equals(key)) return true;
    return false;
  }

  /** v1.3.17: accepts only a known filter key; null / unknown values (including the retired v1.3.16 "fail") fall back to 전체. */
  public static String normalizeFilter(String raw) {
    if (raw == null) return FILTER_ALL;
    String v = raw.trim();
    // v1.3.21 audit: an over-long value is refused the same way UpdateHistory.normalizeFilter does.
    if (v.isEmpty() || v.length() > MAX_FILTER_CHARS) return FILTER_ALL;
    for (String k : FILTER_KEYS) if (k.equals(v)) return k;
    return FILTER_ALL;
  }

  /**
   * v1.3.21 (PadCTS v1.3.23 parity): true when {@code raw} is exactly one of the ten
   * download-filter keys within {@link #MAX_FILTER_CHARS} — no trimming, no legacy "fail".
   */
  public static boolean isValidFilter(String raw) {
    if (raw == null || raw.isEmpty() || raw.length() > MAX_FILTER_CHARS) return false;
    for (String k : FILTER_KEYS) if (k.equals(raw)) return true;
    return false;
  }

  /**
   * v1.3.21: a filter value read back from prefs — the key itself when valid, or "" for a
   * damaged / unknown / over-long value so the caller removes it instead of keeping garbage.
   */
  public static String sanitizeStoredFilter(String raw) {
    return isValidFilter(raw) ? raw : "";
  }

  /**
   * v1.3.21 (PadCTS v1.3.23 · PayCal v0.6.8 · PadGuard v0.3.12 parity): start-up hygiene decision
   * for one stored download-filter value from SharedPreferences — an exact valid key stays, a
   * padded value whose trimmed text is a valid key ({@code " http5xx "}) is migrated to the
   * trimmed key once, and anything else (non-String, unknown, over-long) returns "" so the
   * caller removes the pref instead of keeping garbage.
   */
  public static String migrateStoredFilter(Object raw) {
    if (!(raw instanceof String)) return "";
    String text = (String) raw;
    if (isValidFilter(text)) return text;
    String trimmed = text.trim();
    return isValidFilter(trimmed) ? trimmed : "";
  }

  /**
   * v1.3.17 · v1.3.18: localized filter chip label — 전체 · 성공 · HTTP 403 · HTTP 5xx · 시간 초과 ·
   * 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족 · TLS · 그 밖의 실패. The two short chips reuse the
   * check-history labels.
   */
  public static String filterLabel(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_OK.equals(f)) return Lang.t("update_hist_ok");
    if (FILTER_HTTP_403.equals(f)) return Lang.t("update_dl_class_http_403");
    if (FILTER_HTTP_5XX.equals(f)) return Lang.t("update_dl_class_http_5xx");
    if (FILTER_TIMEOUT.equals(f)) return Lang.t("update_dl_class_timeout");
    if (FILTER_CHECKSUM.equals(f)) return Lang.t("update_dl_class_checksum");
    if (FILTER_SHA_ASSET.equals(f)) return Lang.t("update_dl_class_sha_asset");
    if (FILTER_SPACE.equals(f)) return Lang.t("update_dl_class_space");
    if (FILTER_TLS.equals(f)) return Lang.t("update_dl_class_tls");
    if (FILTER_OTHER.equals(f)) return Lang.t("update_dl_class_other");
    return Lang.t("update_filter_all");
  }

  /**
   * v1.3.22 (SmoothOS v0.6.3 · PadRemote v0.1.41 parity): the download filter chip to select after
   * a tap — tapping the already-selected failure-class chip clears it back to 전체, any other
   * tap selects the tapped chip as it is (전체 · 성공 keep their own plain selection).
   */
  public static String toggleSelection(String current, String tapped) {
    String cur = normalizeFilter(current);
    String t = normalizeFilter(tapped);
    boolean classKey = false;
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      if (FILTER_KEYS[i].equals(t)) {
        classKey = true;
        break;
      }
    }
    if (classKey && t.equals(cur)) return FILTER_ALL;
    return t;
  }

  /**
   * v1.3.17 (PadCTS v1.3.19 parity): the download records matching the filter in newest-first
   * order — ok keeps successes, a class filter keeps only failures of that class, 전체 keeps
   * every record; null records, unknown results and records past {@link #MAX_RECORDS} are skipped.
   */
  public static List<Record> filter(List<Record> records, String filter) {
    List<Record> out = new ArrayList<>();
    if (records == null) return out;
    String f = normalizeFilter(filter);
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (FILTER_OK.equals(f)) {
        if (!RESULT_OK.equals(res)) continue;
      } else if (!FILTER_ALL.equals(f)) {
        if (!f.equals(failureClassOf(r))) continue;
      }
      out.add(r);
    }
    return out;
  }

  /** v1.3.17: how many records match the filter (chip count). */
  public static int countFilter(List<Record> records, String filter) {
    return filter(records, filter).size();
  }

  /** v1.3.17: chip label with its count — {@code 전체 3} · {@code 성공 1} · {@code HTTP 403 1}. */
  public static String chipLabel(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    return filterLabel(f) + " " + countFilter(records, f);
  }

  /**
   * v1.3.17 (PadCTS v1.3.19 parity), v1.3.19 audit (PayCal v0.6.6 parity): the chips the card
   * draws — 전체 and 성공 always, then each failure class that has at least one matching record
   * (a zero-count class badge never clutters the card). A selected filter whose records have all
   * rotated out is already mapped back to 전체 by {@link #effectiveFilter(String, List)}, and a
   * remembered class filter restored on an empty history draws no orphan 0-count chip: only a
   * class with records is listed here.
   */
  public static List<String> visibleFilters(List<Record> records, String selected) {
    List<String> out = new ArrayList<>();
    out.add(FILTER_ALL);
    out.add(FILTER_OK);
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      String k = FILTER_KEYS[i];
      if (countFilter(records, k) > 0) out.add(k);
    }
    return out;
  }

  /**
   * v1.3.21 (SmoothOS v0.6.2 · PayCal v0.6.8 · PadRemote v0.1.40 parity): the download failure
   * classes that hold one or more records, in chip order — only these become the [기록 요약]
   * filter shortcut buttons (전체 · 성공 · zero-count classes are excluded).
   */
  public static List<String> visibleFailureClasses(List<Record> records) {
    List<String> out = new ArrayList<>();
    if (validCount(records) == 0) return out;
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      String k = FILTER_KEYS[i];
      if (countFilter(records, k) > 0) out.add(k);
    }
    return out;
  }

  /**
   * v1.3.21 (SmoothOS v0.6.2 · PadRemote v0.1.40 parity): the [기록 요약] filter shortcut button
   * label — {@code 다운로드 · HTTP 5xx 1} — the same class name and count badge as the download
   * chips. v1.3.22 audit (PadCTS v1.3.24 parity): only a failure-class filter gets a shortcut
   * label — 전체 · 성공 · unknown values return "".
   */
  public static String filterShortcutLabel(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f) || FILTER_OK.equals(f)) return "";
    return Lang.f("update_filter_shortcut_dl", chipLabel(f, records));
  }

  /**
   * v1.3.17 audit (PadCTS v1.3.19 parity): the filter that is actually shown — a remembered
   * failure-class filter whose records have all rotated out of the recent three falls back to
   * 전체 so a new record is never hidden behind a chip the user picked for an older list. The
   * always-visible 전체 / 성공 chips keep the user's own choice (성공 may honestly show its
   * empty-filter caption). With no stored record at all there is nothing to judge against, so a
   * restored class filter survives until the first download record arrives.
   */
  public static String effectiveFilter(String saved, List<Record> records) {
    String f = normalizeFilter(saved);
    if (FILTER_ALL.equals(f) || FILTER_OK.equals(f)) return f;
    if (validCount(records) == 0) return f;
    if (countFilter(records, f) > 0) return f;
    return FILTER_ALL;
  }

  /** v1.3.17: the newest failed record (first failure in newest-first order), or null. */
  public static Record newestFailure(List<Record> records) {
    if (records == null) return null;
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (isFailure(r)) return r;
    }
    return null;
  }

  /**
   * v1.3.17 (PadCTS v1.3.19 parity): true when {@code rec} is the newest failed record among the
   * stored download records — only that one is offered the [다시 다운로드] shortcut, older
   * failures stay read-only.
   */
  public static boolean isNewestFailure(Record rec, List<Record> records) {
    if (rec == null) return false;
    Record newest = newestFailure(records);
    // v1.3.21 audit: the masked SHA-256 prefixes are part of the record's identity too — two
    // checksum failures with the same time, file and detail text but different hashes must not
    // both be treated as the newest failure (only the newest gets [다시 다운로드]).
    return newest != null
        && newest.result.equals(rec.result)
        && newest.atMs == rec.atMs
        && newest.elapsedMs == rec.elapsedMs
        && newest.file.equals(rec.file)
        && newest.detail.equals(rec.detail)
        && newest.shaExpected.equals(rec.shaExpected)
        && newest.shaActual.equals(rec.shaActual);
  }

  /** v1.3.17: empty-filter caption — {@code • HTTP 403 기록이 없습니다}; "" for 전체. */
  public static String emptyFilterText(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f)) return "";
    return "\u2022 " + Lang.f("update_dl_filter_empty", filterLabel(f));
  }

  /**
   * v1.3.17: download-history caption — {@code 다운로드 기록 (최근 3건)} for 전체, or
   * {@code 다운로드 기록 · HTTP 403 1건 / 전체 3건} while a filter is selected.
   */
  public static String filteredTitle(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f)) return Lang.f("update_dl_history_title", validCount(records));
    return Lang.f(
        "update_dl_filter_title", filterLabel(f), countFilter(records, f), validCount(records));
  }

  /**
   * v1.3.15 (PayCal v0.6.1 parity): one line of the waiting update file —
   * {@code 받아 둔 업데이트 파일 · PadFont-1.3.15.apk · 0.62 MB · SHA-256 408e290bda55…}. The
   * decimal size (KB/MB/GB/TB) and the first-12-hex digest are omitted when unknown; "" when the
   * file name is empty.
   */
  public static String pendingSummary(String name, long sizeBytes, String sha256) {
    String file = cleanFile(name);
    if (file.isEmpty()) return "";
    StringBuilder sb = new StringBuilder(Lang.t("update_dl_pending_file"));
    sb.append(" \u00b7 ").append(file);
    if (sizeBytes > 0L) sb.append(" \u00b7 ").append(AppUpdater.formatBytes(sizeBytes));
    String sha =
        AppUpdater.isSha256Hex(sha256)
            ? AppUpdater.shortSha(sha256.trim().toLowerCase(Locale.ROOT))
            : "";
    if (!sha.isEmpty()) sb.append(" \u00b7 SHA-256 ").append(sha);
    return sb.toString();
  }

  /** v1.3.12: a safe single-line file name — cleaned, token-masked, clipped to 80 chars. */
  public static String cleanFile(String raw) {
    if (raw == null) return "";
    return Diagnostics.clip(UpdateHistory.sanitizeError(raw), MAX_FILE_CHARS);
  }

  /** v1.3.12: a safe single-line reason — cleaned, token-masked, clipped to 200 chars. */
  public static String cleanDetail(String raw) {
    if (raw == null) return "";
    String bounded =
        raw.length() > MAX_RAW_DETAIL_CHARS ? raw.substring(0, MAX_RAW_DETAIL_CHARS) : raw;
    return Diagnostics.clip(
        UpdateHistory.maskTokens(Diagnostics.clean(bounded)), MAX_DETAIL_CHARS);
  }

  /**
   * v1.3.12: one localized download-record line (same shape as the v1.3.11 last-download line):
   * {@code 성공 · 12-29 21:40 · PadFont-1.3.12.apk}, {@code 취소 · 12-29 21:40},
   * {@code 실패 · 12-29 21:40 · 저장 공간 부족} or {@code 실패 · 12-29 21:40 · HTTP 503}.
   * v1.3.13: when the record carries an elapsed time it sits right after the time —
   * {@code 성공 · 12-29 21:40 · 275 ms · PadFont-1.3.13.apk}. Never null; "" for null or an
   * unusable record/time.
   */
  public static String line(Record rec, String timeText) {
    if (rec == null) return "";
    String time = UpdateHistory.cleanLine(timeText);
    // v1.3.15 (PadGuard v0.3.8 parity): an empty time never turns into a line that starts with
    // " · 275 ms" — the record has no readable time, so there is nothing to show.
    if (time.trim().isEmpty()) return "";
    String elapsed = elapsedText(rec.elapsedMs);
    String timePart = elapsed.isEmpty() ? time : time + " \u00b7 " + elapsed;
    return UpdateHistory.lastDownloadLine(rec.result, rec.file, rec.detail, timePart);
  }

  /**
   * v1.3.13: the detail dialog title of a failed download — {@code 다운로드 실패 상세 · HTTP 503}
   * when the reason is classified (offline · HTTP · timeout · TLS …), otherwise the plain {@code
   * 다운로드 실패 상세}. Never null.
   */
  public static String detailTitle(Record rec) {
    // v1.3.15 (PayCal v0.6.1 parity): a successful record with a waiting APK has its own detail.
    if (rec != null && RESULT_OK.equals(normalizeResult(rec.result))) {
      return Lang.t("update_dl_detail_title_ok");
    }
    if (!isFailure(rec)) return Lang.t("update_dl_detail_title_plain");
    // v1.3.14 audit (PadCTS v1.3.16 parity): a space failure is known from its result code even
    // when the raw OS text ("No space left on device") is not classified by failureReasonKey —
    // name it in the title.
    if ("space".equals(rec.result)) {
      return Lang.f("update_dl_detail_title_fail", Lang.t("update_dl_reason_space"));
    }
    String key = UpdateHistory.failureReasonKey(rec.detail);
    if (key.isEmpty()) return Lang.t("update_dl_detail_title_plain");
    // v1.3.20 (PayCal v0.6.6 · PadRemote v0.1.39 parity): an HTTP 5xx detail names its class
    // (HTTP 5xx) instead of one status code.
    if (UpdateHistory.isHttp5xx(rec.detail)) {
      return Lang.f("update_dl_detail_title_fail", Lang.t("update_dl_class_http_5xx"));
    }
    return Lang.f("update_dl_detail_title_fail", UpdateHistory.reasonLabel(rec.detail));
  }

  /**
   * v1.3.13: the concrete next step of one failed download (six languages), or "" for a null or
   * non-failure record. Space and hash failures get their own sentence; an offline / timeout /
   * HTTP failure reuses the download-specific hint; any other failure points at [다시 다운로드].
   */
  public static String nextAction(Record rec) {
    if (!isFailure(rec)) return "";
    // v1.3.16 (SmoothOS v0.5.7 · PadCTS v1.3.18 parity): a damaged published checksum file
    // gets its own next step, not the generic checksum-mismatch hint.
    if ("update_reason_sha_asset".equals(UpdateHistory.failureReasonKey(rec.detail))) {
      return Lang.t("update_dl_next_sha_asset");
    }
    if ("space".equals(rec.result)) return Lang.t("update_dl_next_space");
    if ("sha".equals(rec.result)) return Lang.t("update_dl_next_verify");
    String key = UpdateHistory.failureReasonKey(rec.detail);
    if ("update_reason_offline".equals(key)) return Lang.t("update_dl_next_offline");
    if ("update_reason_timeout".equals(key)) return Lang.t("update_dl_next_timeout");
    // v1.3.20 (PayCal v0.6.6 · PadRemote v0.1.39 parity): HTTP 5xx and TLS failures get their
    // own next steps.
    if (UpdateHistory.isHttp5xx(rec.detail)) return Lang.t("update_dl_next_5xx");
    if ("update_reason_tls".equals(key)) return Lang.t("update_dl_next_tls");
    if ("update_reason_http_403".equals(key) || "update_reason_http".equals(key)) {
      return Lang.t("update_dl_next_http");
    }
    return Lang.t("update_dl_next_failed");
  }

  /**
   * v1.3.13: the token-masked detail dialog body of one failed download — time · elapsed ms, the
   * result, the full masked reason (up to 200 chars from the stored detail) and the next step.
   * Empty for null or non-failure records (successful and canceled rows never open a dialog).
   */
  public static String detailMessage(Record rec, String timeText) {
    if (!isFailure(rec)) return "";
    String t = UpdateHistory.cleanLine(timeText);
    StringBuilder sb = new StringBuilder();
    sb.append(Lang.t("update_detail_time"))
        .append(" \u00b7 ")
        .append(t.isEmpty() ? Lang.t("update_detail_unknown_time") : t);
    String elapsed = elapsedText(rec.elapsedMs);
    if (!elapsed.isEmpty()) sb.append(" \u00b7 ").append(elapsed);
    sb.append('\n')
        .append(Lang.t("update_detail_result"))
        .append(" \u00b7 ")
        .append(Lang.t("update_hist_fail"));
    String reason = cleanDetail(rec.detail);
    // v1.3.15: the two hash-failure tokens read as their localized labels instead of the raw
    // technical token; any other reason keeps its cleaned text.
    if ("digest-disagree".equals(reason)) {
      reason = Lang.t("update_reason_digest_mismatch");
    } else if ("SHA-256 mismatch".equalsIgnoreCase(reason)
        || "SHA-256 verification failed".equalsIgnoreCase(reason)) {
      reason = Lang.t("update_reason_checksum_mismatch");
    } else if (reason.toLowerCase(Locale.ROOT).startsWith(AppUpdater.SHA_ASSET + ":")) {
      // v1.3.16: a damaged .sha256 asset token reads as its own sentence as well.
      reason = Lang.t("update_sha_asset_failed");
    }
    sb.append("\n\n")
        .append(Lang.t("update_detail_reason"))
        .append('\n')
        .append(reason.isEmpty() ? Lang.t("update_detail_no_reason") : reason);
    // v1.3.14 (SmoothOS v0.5.5 parity) + v1.3.15 (SmoothOS v0.5.6): a hash failure adds one short
    // prefix line — the API digest vs the published checksum for digest-disagree, or expected
    // vs actual for a file hash mismatch. No full digest or non-hex text ever enters the dialog.
    String shaShown =
        "update_reason_digest_mismatch".equals(UpdateHistory.failureReasonKey(rec.detail))
            ? shaApiSummaryLine(rec.shaExpected, rec.shaActual)
            : shaSummaryLine(rec.shaExpected, rec.shaActual);
    if (!shaShown.isEmpty()) sb.append("\n\n").append(shaShown);
    // v1.3.16 (SmoothOS v0.5.7 · PadCTS v1.3.18 parity): a damaged checksum file names its cause.
    String assetShown = shaAssetSummaryLine(rec.detail);
    if (!assetShown.isEmpty()) sb.append("\n\n").append(assetShown);
    String next = nextAction(rec);
    if (!next.isEmpty()) {
      sb.append("\n\n").append(Lang.t("update_next_title")).append('\n').append(next);
    }
    return sb.toString();
  }

  /**
   * v1.3.15 (PayCal v0.6.1 parity): true when a record's detail dialog can be opened — a failed
   * (or canceled) record, or a successful record while its verified APK is still waiting on disk.
   */
  public static boolean detailOpenable(Record rec, boolean hasPendingApk) {
    if (rec == null) return false;
    if (isFailure(rec)) return true;
    return hasPendingApk && RESULT_OK.equals(normalizeResult(rec.result));
  }

  /**
   * v1.3.15: detail body of a successful download record (time · elapsed, result, file, note).
   */
  private static String successDetailMessage(Record rec, String timeText) {
    String t = UpdateHistory.cleanLine(timeText);
    StringBuilder sb = new StringBuilder();
    sb.append(Lang.t("update_detail_time"))
        .append(" \u00b7 ")
        .append(t.isEmpty() ? Lang.t("update_detail_unknown_time") : t);
    String elapsed = elapsedText(rec.elapsedMs);
    if (!elapsed.isEmpty()) sb.append(" \u00b7 ").append(elapsed);
    sb.append('\n')
        .append(Lang.t("update_detail_result"))
        .append(" \u00b7 ")
        .append(Lang.t("update_hist_ok"));
    if (!rec.file.isEmpty()) {
      sb.append('\n')
          .append(Lang.t("update_dl_detail_file_label"))
          .append(" \u00b7 ")
          .append(rec.file);
    }
    sb.append("\n\n").append(Lang.t("update_dl_detail_ok_body"));
    return sb.toString();
  }

  /**
   * v1.3.15 (PayCal v0.6.1 · PadCTS v1.3.17 parity): the detail body with the waiting APK summary
   * (name · decimal size · SHA-256 first 12 hex) appended as its own block. Works for a failed
   * record and for a successful record (when the verified file is still waiting); the 2-argument
   * {@link #detailMessage(Record, String)} stays failure-only.
   */
  public static String detailMessage(
      Record rec, String timeText, String pendingName, long pendingSizeBytes, String pendingSha256) {
    if (rec == null) return "";
    String base = detailMessage(rec, timeText);
    if (base.isEmpty()) {
      if (!RESULT_OK.equals(normalizeResult(rec.result))) return "";
      base = successDetailMessage(rec, timeText);
    }
    String pending = pendingSummary(pendingName, pendingSizeBytes, pendingSha256);
    if (pending.isEmpty()) return base;
    return base + "\n\n" + pending;
  }

  /**
   * v1.3.17 (PadCTS v1.3.19 · PayCal v0.6.3 parity): {@code 대기 APK 서명 키 · 408e290b…fd239d ·
   * 일치} — the waiting APK's signing-key fingerprint and whether it matches the installed app,
   * shown in the success detail before installing. "" when the fingerprint is not the 8…6 hex
   * shape ({@link AppUpdater#isShortFingerprint(String)}).
   */
  public static String signerLine(String fingerprint, int signerState) {
    if (!AppUpdater.isShortFingerprint(fingerprint)) return "";
    String fp = fingerprint.trim().toLowerCase(Locale.ROOT);
    return Lang.f(
        "update_dl_signer_line", fp, Lang.t(AppUpdater.signerSummaryKey(signerState)));
  }

  /**
   * v1.3.17 (PadCTS v1.3.19 · PayCal v0.6.3 parity): the 5-argument detail body plus the waiting
   * APK's signing-key line right under its pending-file block. Missing fingerprint (or no
   * waiting file) keeps the 5-argument body unchanged.
   */
  public static String detailMessage(
      Record rec,
      String timeText,
      String pendingName,
      long pendingSizeBytes,
      String pendingSha256,
      String pendingFingerprint,
      int signerState) {
    String base = detailMessage(rec, timeText, pendingName, pendingSizeBytes, pendingSha256);
    if (base.isEmpty()) return "";
    String pending = pendingSummary(pendingName, pendingSizeBytes, pendingSha256);
    if (pending.isEmpty()) return base;
    String signer = signerLine(pendingFingerprint, signerState);
    return signer.isEmpty() ? base : base + "\n" + signer;
  }

  /**
   * v1.3.23 (PadGuard v0.3.15 · NextStop v0.1.42 parity): the language-neutral waiting-APK
   * manifest fields — {@code versionCode 52 · minSdk 28}. Unknown values (0) are omitted and both
   * unknown give ""; huge values are clamped (10 digits · 999).
   */
  public static String pendingMetaLine(long versionCode, int minSdk) {
    StringBuilder b = new StringBuilder();
    if (versionCode > 0L) b.append("versionCode ").append(Math.min(versionCode, 9_999_999_999L));
    if (minSdk > 0) {
      if (b.length() > 0) b.append(" \u00b7 ");
      b.append("minSdk ").append(Math.min(minSdk, 999));
    }
    return b.toString();
  }

  /**
   * v1.3.23 (PadGuard v0.3.15 · NextStop v0.1.42 parity): the waiting-APK info line of the success
   * detail and popup — {@code 대기 APK 정보 · versionCode 52 · minSdk 28}. "" when the metadata
   * is unknown.
   */
  public static String pendingMetaInfoLine(long versionCode, int minSdk) {
    String meta = pendingMetaLine(versionCode, minSdk);
    return meta.isEmpty() ? "" : Lang.f("update_pending_meta_line", meta);
  }

  /**
   * v1.3.23 (SmoothOS v0.6.4 · PadCTS v1.3.25 · NextStop v0.1.42 parity): pre-install notice of a
   * waiting APK — the APK's minSdk is newer than this device or its versionCode equals the
   * installed app's. Same rule as {@link UpdateHistory#pendingCompatNotice(int, long, int, long)};
   * "" when fine or unknown (0).
   */
  public static String pendingCompatNotice(
      int minSdk, long versionCode, int deviceSdk, long installedVersionCode) {
    return UpdateHistory.pendingCompatNotice(minSdk, versionCode, deviceSdk, installedVersionCode);
  }

  /**
   * v1.3.23 (PadGuard v0.3.15 · NextStop v0.1.42 parity): the 7-argument detail body plus the
   * waiting APK info line ({@link #pendingMetaInfoLine}) and the pre-install notice
   * ({@link #pendingCompatNotice}) under the signing-key line — the success detail, the detail
   * dialog and the long-press copy all show the waiting APK's versionCode · minSdk · install
   * eligibility up front. Empty additions keep the 7-argument body.
   */
  public static String detailMessage(
      Record rec,
      String timeText,
      String pendingName,
      long pendingSizeBytes,
      String pendingSha256,
      String pendingFingerprint,
      int signerState,
      String pendingMetaInfo,
      String compatNotice) {
    String base =
        detailMessage(
            rec,
            timeText,
            pendingName,
            pendingSizeBytes,
            pendingSha256,
            pendingFingerprint,
            signerState);
    if (base.isEmpty()) return "";
    StringBuilder sb = new StringBuilder(base);
    String meta = UpdateHistory.sanitizeError(pendingMetaInfo == null ? "" : pendingMetaInfo);
    if (!meta.isEmpty()) sb.append('\n').append(meta);
    String notice = UpdateHistory.sanitizeError(compatNotice == null ? "" : compatNotice);
    if (!notice.isEmpty()) sb.append('\n').append(notice);
    return sb.toString();
  }

  /**
   * v1.3.13: TalkBack description of a failed download row — the visible line plus "tap to see
   * the full error reason (and next step)". Non-failure rows keep their plain line.
   */
  public static String detailA11y(Record rec, String timeText) {
    String line = line(rec, timeText);
    // v1.3.15 audit: with no readable time there is no line to describe — never emit an orphan
    // ". 탭하여 …" hint.
    if (line.isEmpty()) return "";
    if (!isFailure(rec)) return line;
    String tail =
        nextAction(rec).isEmpty()
            ? Lang.t("update_detail_open_a11y")
            : Lang.t("update_detail_open_a11y_next");
    return line + ". " + tail;
  }

  /**
   * v1.3.14 (PadCTS v1.3.16 parity): TalkBack text of a failed download row — the detail hint
   * above plus the long-press copy hint. Non-failure rows keep their plain line.
   */
  public static String detailRowA11y(Record rec, String timeText) {
    String base = detailA11y(rec, timeText);
    if (base.isEmpty() || !isFailure(rec)) return base;
    return base + ". " + Lang.t("update_dl_longpress_a11y");
  }

  /**
   * v1.3.15 (PayCal v0.6.1 parity): TalkBack description of a download row that can be opened —
   * a failed row keeps its tap-to-open-reason hint, a successful row with a waiting APK says it
   * opens the waiting file details, and both add the long-press copy hint. Rows that cannot be
   * opened keep their plain line.
   */
  public static String rowA11y(Record rec, String timeText, boolean hasPendingApk) {
    if (rec == null) return "";
    String line = line(rec, timeText);
    if (line.isEmpty()) return "";
    if (!detailOpenable(rec, hasPendingApk)) return line;
    String base =
        isFailure(rec)
            ? detailA11y(rec, timeText)
            : line + ". " + Lang.t("update_dl_open_pending_a11y");
    return base + ". " + Lang.t("update_dl_longpress_a11y");
  }

  /**
   * v1.3.14 (PadCTS v1.3.16 parity): one line of recent download statistics over the stored
   * records (at most {@link #MAX_RECORDS}): {@code 최근 3건 중 성공 1건 (33%) · 평균 189 ms} (six
   * languages). A success is the {@code ok} result; canceled and failed outcomes count in the
   * total but not as successes. The average covers only records with a sane elapsed time and is
   * omitted when none has one (the rate-only sentence is shown). An empty or all-null list
   * returns "".
   */
  public static String statsLine(List<Record> records) {
    if (records == null) return "";
    int total = 0;
    int ok = 0;
    int timed = 0;
    long sum = 0L;
    for (Record r : records) {
      if (r == null) continue;
      // v1.3.19 audit: unknown result codes are skipped, the same window filter() / trendLine() use.
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (RESULT_OK.equals(res)) ok++;
      long e = cleanElapsed(r.elapsedMs);
      if (e > 0L) {
        sum += e;
        timed++;
      }
    }
    if (total == 0) return "";
    int pct = (int) Math.round(ok * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    if (timed == 0) return Lang.f("update_dl_stats_rate", total, ok, pct);
    long avg = Math.round((double) sum / timed);
    if (avg < 0L) avg = 0L;
    return Lang.f("update_dl_stats", total, ok, pct, String.format(Locale.ROOT, "%,d", avg));
  }

  /**
   * v1.3.19 (PadCTS v1.3.21 · PadGuard v0.3.12 · PayCal v0.6.5 parity): failure-class counts for
   * the [진단 공유] header — {@code HTTP 403 1 · HTTP 5xx 0 · 시간 초과 1 · 체크섬 불일치 0 · 체크섬 파일 손상 0 · 저장 공간 부족 0 · 그 밖의 실패 0}
   * in chip order with the same localized names. "" when there is no valid record; the
   * no-failure sentence ({@code 실패 없음}) when no record failed.
   */
  public static String categoryCountsLine(List<Record> records) {
    if (validCount(records) == 0) return "";
    int failures = 0;
    int seen = 0;
    if (records != null) {
      for (Record r : records) {
        if (r == null) continue;
        // v1.3.22 audit (PayCal v0.6.9 · PadGuard v0.3.14 parity): an unknown result code is not a
        // valid outcome — it is skipped before the newest-10 window is counted, the same way
        // validCount · failureCount · filter · statsLine · trendLine · countsLine and
        // recordsSummary already skip it (before, an unknown record took a window slot here and
        // the failure count disagreed with failureCount and the per-class chips).
        String res = normalizeResult(r.result);
        if (res.isEmpty()) continue;
        if (seen >= MAX_RECORDS) break;
        seen++;
        if (RESULT_OK.equals(res) || "canceled".equals(res)) continue;
        failures++;
      }
    }
    if (failures == 0) return Lang.t("update_dl_no_failures");
    StringBuilder sb = new StringBuilder();
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      String k = FILTER_KEYS[i];
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(filterLabel(k)).append(' ').append(countFilter(records, k));
    }
    return sb.toString();
  }

  /**
   * v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): number of failed records inside the newest
   * {@link #MAX_RECORDS} window (unknown result codes and null entries are skipped).
   */
  public static int failureCount(List<Record> records) {
    if (records == null) return 0;
    int n = 0;
    int fail = 0;
    for (Record r : records) {
      if (r == null) continue;
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (isFailure(r)) fail++;
    }
    return fail;
  }

  /**
   * v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): the compact [기록 요약] download failure-class
   * line — only the classes that actually have records, in chip order (e.g. {@code HTTP 5xx 1}).
   * "" when there is no failure.
   */
  public static String summaryCategoryLine(List<Record> records) {
    if (failureCount(records) == 0) return "";
    StringBuilder sb = new StringBuilder();
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      String k = FILTER_KEYS[i];
      int n = countFilter(records, k);
      if (n <= 0) continue;
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(filterLabel(k)).append(' ').append(n);
    }
    return sb.toString();
  }

  /**
   * v1.3.20 (PadCTS v1.3.22 parity): one report/summary line of the selected filter with its
   * count — {@code 필터 선택: 전체 5} — or "" when there is no valid record.
   */
  public static String filterStateLine(String filter, List<Record> records) {
    if (filter(records, FILTER_ALL).isEmpty()) return "";
    return Lang.f("update_filter_state", chipLabel(normalizeFilter(filter), records));
  }

  /**
   * v1.3.20 (PadCTS v1.3.22 parity): the success-rate trend within the stored
   * window (at most {@link #MAX_RECORDS}) — how the newest record compares with the older ones,
   * e.g. {@code 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)}. A success is the {@code ok}
   * result; canceled and failed records count as non-success. Empty when fewer than two valid
   * records.
   */
  public static String trendLine(List<Record> records) {
    List<Record> valid = new ArrayList<>();
    if (records != null) {
      for (Record r : records) {
        if (r == null) continue;
        if (normalizeResult(r.result).isEmpty()) continue;
        valid.add(r);
        if (valid.size() >= MAX_RECORDS) break;
      }
    }
    if (valid.size() < 2) return "";
    int newestPct = RESULT_OK.equals(normalizeResult(valid.get(0).result)) ? 100 : 0;
    int olderOk = 0;
    for (int i = 1; i < valid.size(); i++) {
      if (RESULT_OK.equals(normalizeResult(valid.get(i).result))) olderOk++;
    }
    int olderTotal = valid.size() - 1;
    int olderPct = (int) Math.round(olderOk * 100.0 / olderTotal);
    if (olderPct < 0) olderPct = 0;
    if (olderPct > 100) olderPct = 100;
    String dir =
        newestPct > olderPct
            ? Lang.t("update_trend_up")
            : (newestPct < olderPct ? Lang.t("update_trend_down") : Lang.t("update_trend_same"));
    return Lang.f("update_dl_trend", olderTotal, olderPct, newestPct, dir);
  }

  /**
   * v1.3.13: true when the detail dialog may offer the {@code [다시 다운로드]} shortcut — a hash
   * (sha) failure, or a failed record where downloading the same release again can succeed
   * (offline · timeout · HTTP 5xx · 408/429 · generic). A full volume (free space first), a 4xx
   * refusal (e.g. 403 rate limit handing out a new request immediately would only fail again 403),
   * a blocked address or a bad release response returns false. Canceled/ok rows are not failures.
   */
  public static boolean retryable(Record rec) {
    if (!isFailure(rec)) return false;
    if ("sha".equals(rec.result)) return true;
    if ("space".equals(rec.result)) return false;
    String key = UpdateHistory.failureReasonKey(rec.detail);
    if ("update_reason_blocked".equals(key)
        || "update_reason_bad_response".equals(key)
        || "update_reason_http_403".equals(key)) {
      return false;
    }
    if ("update_reason_http".equals(key)) {
      int code = UpdateHistory.httpStatus(rec.detail);
      return code >= 500 || code == 408 || code == 429;
    }
    return true;
  }

  // ---------------------------------------------------------------- v1.3.20 block collapse (10-record window)

  /** v1.3.20 (PadCTS v1.3.22 parity): rows kept visible while the download block is collapsed (newest five). */
  public static final int COLLAPSED_VISIBLE_RECORDS = 5;

  /**
   * v1.3.20 (PadCTS v1.3.22 parity): the download block collapses once the shown list holds
   * more than {@link #COLLAPSED_VISIBLE_RECORDS} (5) valid records — the newest 5 stay visible
   * and [자세히 보기] reveals the rest up to {@link #MAX_RECORDS} (10). Up to five rows always
   * show in full so a three- or four-record history is never hidden.
   */
  public static final int MIN_COLLAPSE_RECORDS = COLLAPSED_VISIBLE_RECORDS + 1;

  /** v1.3.20: true when the shown download rows fold (more than five valid records). */
  public static boolean collapsible(List<Record> shown) {
    return validCount(shown) >= MIN_COLLAPSE_RECORDS;
  }

  /**
   * v1.3.20: the download rows to draw — collapsed keeps the newest
   * {@link #COLLAPSED_VISIBLE_RECORDS} (5) valid records, expanded returns every valid record
   * (at most {@link #MAX_RECORDS} = 10). Null lists and null records are skipped.
   */
  public static List<Record> visibleRecords(List<Record> shown, boolean expanded) {
    List<Record> out = new ArrayList<>();
    if (shown == null) return java.util.Collections.unmodifiableList(out);
    int limit = expanded ? MAX_RECORDS : COLLAPSED_VISIBLE_RECORDS;
    for (Record r : shown) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      out.add(r);
      if (out.size() >= limit) break;
    }
    return java.util.Collections.unmodifiableList(out);
  }

  /** v1.3.20: the block toggle label — 자세히 보기 when collapsed, 접기 when expanded. */
  public static String toggleLabel(boolean expanded) {
    return Lang.t(expanded ? "update_dl_history_less" : "update_dl_history_more");
  }

  /** v1.3.20: TalkBack description of the toggle — 다운로드 기록 10건 자세히 보기. */
  public static String toggleA11y(List<Record> shown, boolean expanded) {
    int n = 0;
    if (shown != null) {
      for (Record r : shown) {
        if (r == null) continue;
        if (normalizeResult(r.result).isEmpty()) continue;
        if (++n >= MAX_RECORDS) break;
      }
    }
    return Lang.f("update_dl_history_toggle_a11y", n, toggleLabel(expanded));
  }

  // ---------------------------------------------------------------- v1.3.20 undo-once messages

  /** v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): title of the one-shot undo dialog after clearing the download history. */
  public static String clearUndoTitle() {
    return Lang.t("update_dl_undo_title");
  }

  /** v1.3.20: body of the one-shot undo dialog — the cleared count and the one-time promise ("" for 0). */
  public static String clearUndoBody(int count) {
    if (count <= 0) return "";
    return Lang.f("update_dl_undo_body", count);
  }

  /**
   * v1.3.22 (PadGuard v0.3.14 · PadCTS v1.3.24 · PayCal v0.6.9 parity): true when a recreated
   * screen may re-show the [되돌리기] confirmation for the remembered download stash — the stash
   * still holds records, its count is positive, and no new download record filled the stored
   * history in between. The same condition the undo itself enforces.
   */
  public static boolean canUndo(String stashRaw, int count, String storedRaw) {
    if (stashRaw == null || stashRaw.isEmpty() || count <= 0) return false;
    // Same condition the undo itself enforces: the stored history parses to no records.
    return storedRaw == null || parse(storedRaw).isEmpty();
  }

  /** Reads the stored download records (newest first, at most 10). A damaged value is an empty list. */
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
      Object resultVal = m.get("result");
      if (!(resultVal instanceof String)) continue;
      String result = normalizeResult((String) resultVal);
      if (result.isEmpty()) continue;
      long at = wholeTime(m.get("at"));
      if (at <= 0L || at > MAX_TIME_MS) continue;
      long elapsed = wholeElapsed(m.get("ms"));
      Object fileVal = m.get("file");
      Object detailVal = m.get("detail");
      Object shaWantVal = m.get("shaWant");
      Object shaGotVal = m.get("shaGot");
      out.add(
          new Record(
              result,
              at,
              elapsed,
              fileVal instanceof String ? (String) fileVal : "",
              detailVal instanceof String ? (String) detailVal : "",
              shaWantVal instanceof String ? (String) shaWantVal : "",
              shaGotVal instanceof String ? (String) shaGotVal : ""));
    }
    return out;
  }

  /** An integral JSON number inside the sane time range, or -1 (booleans, NaN/Infinity refused). */
  private static long wholeTime(Object v) {
    long n = UpdateHistory.wholeNumber(v);
    return n <= 0L || n > MAX_TIME_MS ? -1L : n;
  }

  /**
   * v1.3.15 (PadGuard v0.3.8 · PadCTS v1.3.17 parity): the stored {@code ms} must be a true JSON
   * integer literal (Long/Integer/Short/Byte) in 1..{@link #MAX_ELAPSED_MS} — a fractional
   * ({@code 1.9}), exponent ({@code 1e3} / {@code 1e300}), NaN/Infinity, string or boolean reads
   * as 0 (no elapsed time).
   */
  public static long wholeElapsed(Object v) {
    if (v instanceof Long || v instanceof Integer || v instanceof Short || v instanceof Byte) {
      return cleanElapsed(((Number) v).longValue());
    }
    return 0L;
  }

  /**
   * Puts one new download outcome in front of the stored records and serialises the newest
   * {@link #MAX_RECORDS} as compact JSON. An unknown result code or an out-of-range time is not
   * stored (the older records are kept); a damaged previous value is ignored.
   */
  public static String append(String raw, String result, long atMs, String file, String detail) {
    return append(raw, result, atMs, 0L, file, detail);
  }

  /**
   * v1.3.13: the same append with the download's monotonic elapsed time in ms (stored as
   * {@code "ms"} only when sane and positive; an invalid value is stored as 0 / omitted).
   */
  public static String append(
      String raw, String result, long atMs, long elapsedMs, String file, String detail) {
    return append(raw, result, atMs, elapsedMs, file, detail, "", "");
  }

  /**
   * v1.3.14: the same append with the masked expected / actual SHA-256 of a checksum failure
   * (stored as {@code shaWant} / {@code shaGot} only when hex digits remain; empty otherwise).
   */
  public static String append(
      String raw,
      String result,
      long atMs,
      long elapsedMs,
      String file,
      String detail,
      String shaExpected,
      String shaActual) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    String res = normalizeResult(result);
    if (!res.isEmpty() && atMs > 0L && atMs <= MAX_TIME_MS) {
      all.add(new Record(res, atMs, elapsedMs, file, detail, shaExpected, shaActual));
    }
    for (Record r : prev) {
      if (all.size() >= MAX_RECORDS) break;
      if (r != null) all.add(r);
    }
    if (all.isEmpty()) return "";
    String json = serialize(all);
    // v1.3.19 audit (PadCTS v1.3.21 · PadGuard v0.3.12 · PayCal v0.6.5 parity): ten sanitized
    // records fit in MAX_RAW_CHARS (16,384), but if a hostile value ever overflows it, drop the
    // oldest records instead of writing a value parse() would reject whole on the next read.
    while (json.length() > MAX_RAW_CHARS && all.size() > 1) {
      all.remove(all.size() - 1);
      json = serialize(all);
    }
    return json.length() <= MAX_RAW_CHARS ? json : "";
  }

  /** v1.3.19: one place that serialises the download records as compact JSON. */
  private static String serialize(List<Record> all) {
    StringBuilder b = new StringBuilder("[");
    for (int i = 0; i < all.size(); i++) {
      Record r = all.get(i);
      if (i > 0) b.append(',');
      b.append("{\"result\":").append(UpdateHistory.jsonString(r.result))
          .append(",\"at\":").append(r.atMs);
      if (r.elapsedMs > 0L) {
        b.append(",\"ms\":").append(r.elapsedMs);
      }
      b.append(",\"file\":").append(UpdateHistory.jsonString(r.file));
      if (!r.detail.isEmpty()) {
        b.append(",\"detail\":").append(UpdateHistory.jsonString(r.detail));
      }
      if (!r.shaExpected.isEmpty()) {
        b.append(",\"shaWant\":").append(UpdateHistory.jsonString(r.shaExpected));
      }
      if (!r.shaActual.isEmpty()) {
        b.append(",\"shaGot\":").append(UpdateHistory.jsonString(r.shaActual));
      }
      b.append('}');
    }
    return b.append(']').toString();
  }
}
