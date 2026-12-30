// SPDX-License-Identifier: GPL-3.0-only
// PadFont — in-app update core: GitHub latest-release check, semver comparison, minimal JSON
// parsing, SHA-256 verification and APK download. Pure Java (java.net / java.security only, no
// Android imports) so every rule is desktop-testable on the JVM.
package dev.warage.padfont;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Update checker for PadFont. It asks the public GitHub Releases API for the latest release of
 * {@link #REPO} (8-second connect/read timeout, {@code User-Agent: PadFont/1.3.8}), compares the
 * tag with the installed version, extracts this release's own {@code PadFont-<version>.apk} and
 * its {@code .sha256} asset (or the API {@code digest}) and verifies the downloaded APK before
 * it is handed to the system installer. If the API is rate-limited (403) it falls back to the
 * github.com {@code /releases/latest} redirect and the {@code PadFont-<version>.apk} naming rule.
 *
 * <p>v1.3.8: one check runs inside the shared {@link UpdateCheck#TOTAL_MS} (16 s) budget (every
 * hop takes the smaller of its timeout and the remaining budget; a spent budget throws
 * {@code timeout} before connecting), and an APK download is retried up to
 * {@link #DOWNLOAD_MAX_TRIES} times (800 ms / 1,600 ms pauses) with {@code .part} cleanup — an
 * ENOSPC (storage full) failure stops at once.
 */
public final class AppUpdater {
  private AppUpdater() {}

  public static final String REPO = "WaraGe/PadFont";
  public static final String RELEASES_LATEST_API =
      "https://api.github.com/repos/" + REPO + "/releases/latest";
  /**
   * Web page that 302-redirects to the latest release tag. Used as a fallback when the REST API
   * is unavailable (for example HTTP 403 rate-limit on a shared mobile carrier IP: the
   * unauthenticated API allows only 60 requests per hour per IP).
   */
  public static final String RELEASES_LATEST_WEB = "https://github.com/" + REPO + "/releases/latest";
  public static final String RELEASES_TAG_BASE = "https://github.com/" + REPO + "/releases/tag/";
  public static final String RELEASES_DOWNLOAD_BASE =
      "https://github.com/" + REPO + "/releases/download/";
  public static final String USER_AGENT = "PadFont/1.3.23";
  public static final int TIMEOUT_MS = 8000;
  public static final int DOWNLOAD_READ_TIMEOUT_MS = 30000;
  public static final long MAX_APK_BYTES = 64L * 1024L * 1024L;
  /** v1.3.8: maximum download tries (the first attempt + two retries) for one update APK. */
  public static final int DOWNLOAD_MAX_TRIES = 3;
  /**
   * v1.3.8: pause before a retry grows linearly by failed attempt — 800 ms after the first
   * failure, 1,600 ms after the second (the same backoff as SmoothOS UpdateFeed.downloadWithRetries).
   */
  public static final long DOWNLOAD_RETRY_BASE_MS = 800L;
  /**
   * v1.3.11 (PadCTS v1.3.13 parity): progress throttle — after the first (0, total) call, the
   * next update is posted only once at least this many bytes arrived AND (with a known total)
   * the whole percent changed, or on the final byte (100%). A 606 KB file therefore reports about
   * ten times instead of once per 64 KB chunk.
   */
  public static final long PROGRESS_MIN_STEP_BYTES = 64L * 1024L;
  /**
   * v1.3.10 (PadCTS v1.3.12 · SmoothOS v0.5.1 · PadRemote v0.1.29 · PayCal v0.5.6 cross-patch):
   * whole-download wall-clock budget (3 minutes) shared by every try, retry pause and body read
   * of one update-APK download, so a black-holed connection can no longer keep "다운로드 중…"
   * up forever across retries.
   */
  public static final int DOWNLOAD_TOTAL_MS = 180_000;
  public static final int MAX_NOTES_LINES = 6;

  /**
   * v1.3.4 (PadCTS v1.3.5 · SmoothOS v0.4.4 cross-patch): true for a plausible APK asset size —
   * strictly positive and within {@link #MAX_APK_BYTES}. 0 (unknown), negative values and huge or
   * overflowing numbers from remote release JSON are all rejected so the update card can never
   * print a bogus size.
   */
  public static boolean isValidAssetSize(long size) {
    return size > 0L && size <= MAX_APK_BYTES;
  }

  /** v1.3.4: returns {@code size} when {@link #isValidAssetSize(long)} accepts it, else 0 (unknown). */
  public static long cleanAssetSize(long size) {
    return isValidAssetSize(size) ? size : 0L;
  }
  /**
   * v1.3.2 (SmoothOS v0.4.2 / PadCTS v1.3.3 cross-patch): maximum length of any update URL
   * (check, release page, tag Location, download and every redirect hop). GitHub's real
   * release-asset 302 Location carries a signed query of about 947 characters, so the cap must
   * stay at 2048 (a shorter cap would refuse the real redirect).
   */
  public static final int DOWNLOAD_URL_MAX = 2048;
  /** v1.3.2: collapsed release-note summary boundary on the update card (characters). */
  public static final int NOTES_SUMMARY_CHARS = 220;
  /** v1.3.2: safety cap of the expanded release notes shown on the update card (characters). */
  public static final int NOTES_FULL_MAX_CHARS = 4000;
  /**
   * Maximum redirect hops followed by a validated GET or a download: every hop must pass
   * {@link #isAllowedDownloadUrl(String)} (APK / .sha256) or {@link #isAllowedCheckUrl(String)}
   * (release API check).
   */
  public static final int MAX_REDIRECT_HOPS = 5;

  // ---------------------------------------------------------------- v1.2.9 update card helpers

  /** Signer comparison states used by the pending-APK install summary. */
  public static final int SIGNER_UNKNOWN = 0, SIGNER_MATCH = 1, SIGNER_MISMATCH = 2;

  /**
   * Short display form of a verified SHA-256 for the one-line install summary: the first 12 hex
   * characters plus an ellipsis. Anything shorter (or null) comes back trimmed and unchanged.
   */
  public static String shortSha(String sha) {
    if (sha == null) return "";
    String s = sha.trim();
    if (s.length() <= 16) return s;
    return s.substring(0, 12) + "\u2026";
  }

  /**
   * v1.3.3 (PadCTS v1.3.4 audit cross-patch): true only for a 64-character hexadecimal SHA-256
   * digest (upper or lower case). No whitespace, sign or prefix is accepted — a stored pending
   * SHA value or a signing fingerprint must pass this before it is shown as "verified".
   */
  public static boolean isSha256Hex(String s) {
    if (s == null || s.length() != 64) return false;
    for (int i = 0; i < 64; i++) {
      if (!isHex(s.charAt(i))) return false;
    }
    return true;
  }

  /**
   * v1.3.2: short signing-certificate fingerprint for the update card — the first 8 hex
   * characters, an ellipsis and the last 6 hex characters of a SHA-256
   * (e.g. "408e290b\u2026fd239d"). Anything that is not a 64-hex digest returns "".
   */
  public static String shortFingerprint(String sha256) {
    if (!isSha256Hex(sha256)) return "";
    String s = sha256.toLowerCase(Locale.ROOT);
    return s.substring(0, 8) + "\u2026" + s.substring(s.length() - 6);
  }

  /**
   * v1.3.17 (PadCTS v1.3.19 · PayCal v0.6.3 parity): true only for the short fingerprint shape
   * {@link #shortFingerprint(String)} produces — exactly 15 characters: 8 hex digits, one
   * ellipsis (U+2026) at index 8 and 6 hex digits. Leading/trailing spaces are ignored for the
   * check; every other string (a full 64-hex digest, a different ellipsis, text) is refused, so
   * the success detail's signing-key line can never print a foreign string.
   */
  public static boolean isShortFingerprint(String s) {
    if (s == null) return false;
    String fp = s.trim();
    if (fp.length() != 15 || fp.charAt(8) != '\u2026') return false;
    for (int i = 0; i < fp.length(); i++) {
      if (i == 8) continue;
      if (!isHex(fp.charAt(i))) return false;
    }
    return true;
  }

  /** Lang key of the signer part of the pending-APK install summary (v1.2.9). */
  public static String signerSummaryKey(int signerState) {
    if (signerState == SIGNER_MATCH) return "update_signer_match";
    if (signerState == SIGNER_MISMATCH) return "update_signer_mismatch";
    return "update_signer_unknown";
  }

  /**
   * v1.2.9: the release page the update card opens. The checked release's {@code html_url} is
   * used only when it passes the same validation as the update metadata ({@link
   * Guide#isWebUrl(String)} + {@link #isAllowedReleasePageUrl(String)}); otherwise the fixed
   * https latest-releases page of this repository. Never returns a non-https or off-GitHub URL.
   */
  public static String releasePageUrl(String checkedHtmlUrl) {
    if (checkedHtmlUrl != null
        && Guide.isWebUrl(checkedHtmlUrl)
        && isAllowedReleasePageUrl(checkedHtmlUrl)) {
      return checkedHtmlUrl;
    }
    return RELEASES_LATEST_WEB;
  }

  /**
   * v1.2.9: a redirect Location may only be a root-relative path or an https github.com URL of
   * THIS repository's {@code /releases/tag/} pages — no user-info, unusual port, other host or
   * scheme.
   *
   * <p>v1.3.1 (PadCTS v1.3.1 / PadGuard v0.2.7 cross-patch): the Location is also held to the
   * same character/length rules as every other URL ({@link #hasUrlSafeChars}, at most 2048
   * chars) and the tag part must be a real version ({@link #isValidVersion(String)}), so a
   * padded/bidi Location or a bogus {@code /releases/tag/latest-draft} path is refused here
   * instead of later.
   */
  static boolean isAllowedTagLocation(String location) {
    if (location == null) return false;
    String l = location.trim();
    if (l.isEmpty() || l.length() > DOWNLOAD_URL_MAX || !l.equals(location)) return false;
    if (!hasUrlSafeChars(l)) return false;
    // v1.3.0 audit fix: a root-relative Location must still be THIS repository's tag path.
    // Before, any string starting with "/" was accepted, so a protocol-relative
    // "//evil.example/WaraGe/PadFont/releases/tag/v9.9.9" or "/Other/Repo/releases/tag/v1"
    // passed and its tag string was trusted as the latest release.
    if (l.startsWith("/")) {
      if (l.startsWith("//")) return false;
      String path = l;
      int cut = path.length();
      for (char stop : new char[] {'?', '#'}) {
        int k = path.indexOf(stop);
        if (k >= 0 && k < cut) cut = k;
      }
      path = path.substring(0, cut);
      return hasSafePath(path)
          && path.startsWith("/" + REPO + "/releases/tag/")
          && isValidVersion(normalizeVersion(tagFromReleaseLocation(path)));
    }
    try {
      URL u = new URL(l);
      if (!"https".equalsIgnoreCase(u.getProtocol())) return false;
      if (u.getUserInfo() != null) return false;
      int port = u.getPort();
      if (port != -1 && port != 443) return false;
      String host = u.getHost();
      if (host == null) return false;
      host = host.toLowerCase(Locale.ROOT);
      if (!host.equals("github.com")) return false;
      String path = u.getPath();
      return path != null
          && hasSafePath(path)
          && path.startsWith("/" + REPO + "/releases/tag/")
          && isValidVersion(normalizeVersion(tagFromReleaseLocation(path)));
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v1.3.0: path segments must stay literal — no "." or ".." dot segments, and only plain URL
   * path characters (letters, digits, '-', '_', '.', '~', '/'). A path like
   * {@code /repos/WaraGe/PadFont/../../Other/Repo} would escape the allowed prefix once a
   * server normalises it.
   */
  static boolean hasSafePath(String path) {
    if (path == null || path.isEmpty() || !path.startsWith("/")) return false;
    for (int i = 0; i < path.length(); i++) {
      char ch = path.charAt(i);
      boolean ok =
          (ch >= 'a' && ch <= 'z')
              || (ch >= 'A' && ch <= 'Z')
              || (ch >= '0' && ch <= '9')
              || ch == '/'
              || ch == '-'
              || ch == '_'
              || ch == '.'
              || ch == '~';
      if (!ok) return false;
    }
    for (String seg : path.split("/", -1)) {
      if (seg.equals(".") || seg.equals("..")) return false;
    }
    return true;
  }

  /**
   * v1.3.1 (PadGuard v0.2.7 / PadCTS v1.3.1 parity): no whitespace, control or invisible format
   * (bidi/zero-width) characters anywhere in a URL — the single character rule that {@link
   * #isAllowedCheckUrl(String)}, {@link #isAllowedDownloadUrl(String)}, {@link
   * #isAllowedReleasePageUrl(String)} and {@link #isAllowedTagLocation(String)} share.
   */
  static boolean hasUrlSafeChars(String s) {
    if (s == null) return false;
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      if (ch <= 0x20 || ch >= 0x7f || Character.getType(ch) == Character.FORMAT) return false;
    }
    return true;
  }

  /**
   * v1.2.9: extracts the latest tag from a 200 {@code /releases/latest} HTML body. Only links of
   * THIS repository's {@code /<repo>/releases/tag/<tag>} path are accepted, the tag is read up to
   * the first character that cannot be part of a tag (e.g. the closing quote of an {@code href})
   * and must be a valid numeric version via {@link #isValidVersion(String)}. Pages of other
   * repositories or bogus tags are rejected (null).
   *
   * <p>v1.3.1 (PayCal v0.4.7 cross-patch): a candidate that runs to the very end of the body is
   * dropped when {@code truncatedAtEnd} is true — the HTML was read to the byte cap and the page
   * had more to send, so that tag could be a half-read fragment (e.g. "v1.3.").
   */
  public static String tagFromLatestPageBody(String body, boolean truncatedAtEnd) {
    if (body == null) return null;
    String marker = "/" + REPO + "/releases/tag/";
    int from = 0;
    while (true) {
      int i = body.indexOf(marker, from);
      if (i < 0) return null;
      int start = i + marker.length();
      int end = start;
      while (end < body.length()) {
        char ch = body.charAt(end);
        boolean ok =
            (ch >= 'a' && ch <= 'z')
                || (ch >= 'A' && ch <= 'Z')
                || (ch >= '0' && ch <= '9')
                || ch == '.'
                || ch == '_'
                || ch == '-'
                || ch == '+';
        if (!ok) break;
        end++;
      }
      boolean atEnd = end == body.length();
      String t = body.substring(start, end);
      if (!t.isEmpty() && isValidVersion(normalizeVersion(t)) && !(truncatedAtEnd && atEnd)) {
        return t;
      }
      from = i + marker.length();
    }
  }

  /** v1.3.1: same as {@link #tagFromLatestPageBody(String, boolean)} without a truncation flag. */
  public static String tagFromLatestPageBody(String body) {
    return tagFromLatestPageBody(body, false);
  }

  /** Byte cap of the 200 /releases/latest HTML page read on the fallback path. */
  public static final int MAX_HTML_BYTES = 512 * 1024;

  /**
   * v1.3.1 audit: reads at most {@code maxBytes} of the 200 /releases/latest HTML body and
   * returns this repository's latest tag, or null. Before, the whole page was read and a body
   * larger than 512 KB threw "response too large" — GitHub's release page is far bigger than
   * that, so the proxy-resolved 200 fallback could never succeed. A candidate cut at the cap is
   * discarded ({@link #tagFromLatestPageBody(String, boolean)}).
   */
  static String readHtmlTagScoped(InputStream in, int maxBytes) throws IOException {
    return readHtmlTagScoped(in, maxBytes, Long.MAX_VALUE);
  }

  /**
   * v1.3.8: same as {@link #readHtmlTagScoped(InputStream, int)} inside one check's time budget —
   * the deadline is checked between reads, so a slow or trickling page cannot outlast
   * {@link UpdateCheck#TOTAL_MS}.
   */
  static String readHtmlTagScoped(InputStream in, int maxBytes, long deadlineNanos)
      throws IOException {
    if (in == null) return null;
    int cap = maxBytes <= 0 ? MAX_HTML_BYTES : maxBytes;
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[8 * 1024];
    boolean eof = false;
    int zeroReads = 0;
    while (out.size() < cap) {
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) throw new IOException("timeout");
      int n = in.read(buf, 0, Math.min(buf.length, cap - out.size()));
      if (n < 0) {
        eof = true;
        break;
      }
      if (n == 0) {
        if (++zeroReads > 64) throw new IOException("HTML response unreadable");
        continue;
      }
      zeroReads = 0;
      out.write(buf, 0, n);
    }
    boolean truncated = false;
    if (!eof && out.size() >= cap) {
      int peek = 0;
      for (int tries = 0; tries < 8 && peek == 0; tries++) peek = in.read(buf, 0, 1);
      truncated = peek >= 0;
    }
    String body = new String(out.toByteArray(), StandardCharsets.UTF_8);
    return tagFromLatestPageBody(body, truncated);
  }

  /** One release asset from the GitHub API. */
  public static final class Asset {
    public final String name;
    public final String url;
    public final String digest;
    public final long size;

    Asset(String name, String url, String digest, long size) {
      this.name = name;
      this.url = url;
      this.digest = digest;
      // v1.3.4 (PadCTS v1.3.5 · NextStop v0.1.25 cross-patch): the asset size comes from remote
      // release JSON. A 0, negative or overflowing/over-cap value (e.g. 1e30 parses to
      // Long.MAX_VALUE) is refused and stored as 0 (unknown).
      this.size = cleanAssetSize(size);
    }
  }

  /** A parsed GitHub release, reduced to what the in-app update needs. */
  public static final class Release {
    public final String tagName;
    /** Version without a leading "v", e.g. "1.0.1". */
    public final String version;
    public final String name;
    public final String body;
    public final String htmlUrl;
    public final boolean prerelease;
    public final boolean draft;
    public final String apkName;
    public final String apkUrl;
    public final long apkSize;
    public final String shaName;
    public final String shaUrl;
    /** SHA-256 hex from the API asset {@code digest} field ("sha256:<hex>") when present. */
    public final String digestSha256;

    Release(
        String tagName,
        String version,
        String name,
        String body,
        String htmlUrl,
        boolean prerelease,
        boolean draft,
        String apkName,
        String apkUrl,
        long apkSize,
        String shaName,
        String shaUrl,
        String digestSha256) {
      this.tagName = tagName;
      this.version = version;
      this.name = name;
      this.body = body;
      this.htmlUrl = htmlUrl;
      this.prerelease = prerelease;
      this.draft = draft;
      this.apkName = apkName;
      this.apkUrl = apkUrl;
      // v1.3.4: the release APK size is always sanitized, so a bogus remote size can never reach
      // formatBytes() / the update card or dialog.
      this.apkSize = cleanAssetSize(apkSize);
      this.shaName = shaName;
      this.shaUrl = shaUrl;
      this.digestSha256 = digestSha256;
    }

    /** Changelog summary shown in the update popup (at most {@link #MAX_NOTES_LINES} lines). */
    public String notes() {
      return summarizeNotes(body, MAX_NOTES_LINES);
    }

    /** Display tag, always prefixed with "v" (e.g. "v1.0.1"). */
    public String displayTag() {
      return "v" + version;
    }
  }

  /** Result of one update check. */
  public static final class Result {
    public final boolean ok;
    public final boolean updateAvailable;
    public final Release release;
    public final String error;

    private Result(boolean ok, boolean updateAvailable, Release release, String error) {
      this.ok = ok;
      this.updateAvailable = updateAvailable;
      this.release = release;
      this.error = error;
    }

    public static Result upToDate(Release latest) {
      return new Result(true, false, latest, null);
    }

    public static Result available(Release latest) {
      return new Result(true, true, latest, null);
    }

    public static Result failure(String error) {
      return new Result(false, false, null, error == null ? "" : error);
    }
  }

  // ---------------------------------------------------------------- network

  /**
   * v1.1.9: whether a release check shows the busy state (the "checking for updates…" line and
   * the disabled update buttons). Only the manual [check now] and check-then-install show it;
   * the silent daily auto check ({@code manual} false, {@code installAfter} false) runs without
   * touching the UI state (PadCTS {@code checkQuiet} parity), so a screen recreated while it is
   * in flight does not suddenly show "checking for updates…" and grey out the update buttons.
   */
  public static boolean checkShowsBusy(boolean manual, boolean installAfter) {
    return manual || installAfter;
  }

  /**
   * v1.2: whether a launch should run the automatic release check. With the launch popup toggle
   * ON, every app launch checks (no 24-hour gate) so a new version pops up right away. With the
   * toggle OFF the old daily behaviour stays: only when the daily auto check is enabled and either
   * no check has run yet, 24 hours have passed, or the clock moved backwards.
   */
  public static boolean shouldCheckOnLaunch(
      boolean launchPopup, boolean autoUpdate, long lastCheckMs, long now, long intervalMs) {
    if (launchPopup) return true;
    if (!autoUpdate) return false;
    if (lastCheckMs <= 0) return true;
    if (now < lastCheckMs) return true;
    return now - lastCheckMs >= intervalMs;
  }

  /**
   * v1.2: whether a finished check should open the update popup dialog. A manual [check now]
   * always opens it for an available update. Automatic checks open it only when the launch popup
   * toggle is ON and this version has not been shown already — the persisted "Later" snooze
   * (promptedVersion) stops the same version from popping up again on every launch or screen
   * recreation, while a newer release pops up again.
   */
  public static boolean shouldShowUpdateDialog(
      boolean updateAvailable,
      String latestVersion,
      String promptedVersion,
      boolean launchPopup,
      boolean manual) {
    if (!updateAvailable) return false;
    if (manual) return true;
    if (!launchPopup) return false;
    String v = latestVersion == null ? "" : latestVersion.trim();
    if (v.isEmpty()) return false;
    String p = promptedVersion == null ? "" : promptedVersion.trim();
    return !v.equals(p);
  }

  /**
   * v1.2: a failed check is ignored silently (no error status, no message change) when it was an
   * automatic check (launch popup check or daily auto check) — 403 rate limits and offline phones
   * must not bother the user on launch. Manual checks and check-then-install still report the error.
   */
  public static boolean silentCheckFailure(boolean manual, boolean installAfter) {
    return !manual && !installAfter;
  }

  /**
   * Fetches the latest release and compares it with {@code currentVersion}. Never throws: a
   * network error, HTTP 403/404, timeout or malformed JSON comes back as {@link Result#failure}.
   *
   * <p>When the REST API call fails (rate-limited 403 on a shared carrier IP, 5xx, timeout), it
   * falls back to the plain github.com {@code /releases/latest} redirect to read the tag and
   * builds the download URLs from the repository's {@code PadFont-<version>.apk} naming rule.
   */
  public static Result checkLatest(String currentVersion) {
    return checkLatestFromUrls(currentVersion, RELEASES_LATEST_API, RELEASES_LATEST_WEB);
  }

  /** Test seam for {@link #checkLatest(String)}: the API URL and web redirect URL are injectable. */
  static Result checkLatestFromUrls(
      String currentVersion, String apiUrl, String webLatestUrl) {
    return checkLatestFromUrls(currentVersion, apiUrl, webLatestUrl, AppUpdater::isAllowedCheckUrl);
  }

  /**
   * Test seam that also injects the API-hop URL policy: production passes {@link
   * #isAllowedCheckUrl(String)} (https api.github.com, this repository only); the local HTTP
   * server tests pass a policy that additionally permits their own 127.0.0.1 URL.
   *
   * <p>v1.3.8: starts one shared {@link UpdateCheck#TOTAL_MS} (16 s) budget for the API attempt
   * and the web fallback together (see the deadline overload below).
   */
  static Result checkLatestFromUrls(
      String currentVersion,
      String apiUrl,
      String webLatestUrl,
      java.util.function.Predicate<String> apiAllowed) {
    return checkLatestFromUrls(
        currentVersion, apiUrl, webLatestUrl, apiAllowed, UpdateCheck.deadline(System.nanoTime()));
  }

  /**
   * v1.3.8 (SmoothOS v0.4.8 · PayCal v0.5.4 cross-patch): the whole check — API attempt plus
   * web fallback — runs inside one deadline ({@code deadlineNanos}, {@code System.nanoTime()}
   * scale). Once the API path has spent the budget, the first fallback hop fails with
   * {@code timeout} before opening a connection instead of waiting another 5 × 8 s.
   */
  static Result checkLatestFromUrls(
      String currentVersion,
      String apiUrl,
      String webLatestUrl,
      java.util.function.Predicate<String> apiAllowed,
      final long deadlineNanos) {
    String apiError;
    try {
      String json =
          httpGetFollowing(
              apiUrl, TIMEOUT_MS, TIMEOUT_MS, apiAllowed, "disallowed check url", deadlineNanos);
      Release rel = parseLatestRelease(json);
      return isNewer(currentVersion, rel.tagName)
          ? Result.available(rel)
          : Result.upToDate(rel);
    } catch (Throwable t) {
      apiError = t.getMessage() == null ? t.toString() : t.getMessage();
    }
    try {
      String tag = fetchLatestTag(webLatestUrl, apiAllowed, deadlineNanos);
      Release rel = fallbackRelease(tag);
      return isNewer(currentVersion, rel.tagName)
          ? Result.available(rel)
          : Result.upToDate(rel);
    } catch (Throwable t) {
      String fallbackError = t.getMessage() == null ? t.toString() : t.getMessage();
      return Result.failure(apiError + " / " + fallbackError);
    }
  }

  /**
   * Reads the latest release tag from the {@code /releases/latest} redirect without following
   * it. GitHub answers 302 with {@code Location: https://github.com/WaraGe/PadFont/releases/tag/v1.1}.
   */
  static String fetchLatestTag(String webLatestUrl) throws IOException {
    return fetchLatestTag(
        webLatestUrl, AppUpdater::isAllowedCheckUrl, UpdateCheck.deadline(System.nanoTime()));
  }

  /**
   * v1.3.1: follows up to {@link #MAX_REDIRECT_HOPS} redirects of the web fallback manually.
   * A redirect whose Location is this repository's {@code /releases/tag/<version>} path returns
   * the tag at once; any other intermediate hop must pass {@code hopAllowed} (production: {@link
   * #isAllowedCheckUrl(String)} — https github.com / api.github.com paths of THIS repository
   * only) and is re-checked on every hop. A 200 page (some networks/proxies already resolve the
   * redirect) is read up to {@link #MAX_HTML_BYTES} bytes and only this repository's tag link is
   * accepted; a tag fragment cut at the cap is discarded by {@link #readHtmlTagScoped}.
   */
  static String fetchLatestTag(String webLatestUrl, java.util.function.Predicate<String> hopAllowed)
      throws IOException {
    return fetchLatestTag(webLatestUrl, hopAllowed, UpdateCheck.deadline(System.nanoTime()));
  }

  /**
   * v1.3.8: the web fallback inside the check's shared time budget. Every hop takes the smaller
   * of {@link #TIMEOUT_MS} and the remaining budget, and a spent budget throws {@code timeout}
   * before connecting (never {@code setConnectTimeout(0)}).
   */
  static String fetchLatestTag(
      String webLatestUrl,
      java.util.function.Predicate<String> hopAllowed,
      final long deadlineNanos)
      throws IOException {
    String target = webLatestUrl;
    for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
      // v1.3.3 audit: the first URL is held to the same hop policy as every redirect Location
      // before connecting (httpGetFollowing already did this; this loop skipped hop 0, so a
      // caller-supplied seam URL was fetched without any policy check).
      if (hopAllowed == null || !hopAllowed.test(target)) {
        throw new IOException("redirect to untrusted tag location");
      }
      int hopTimeout = UpdateCheck.hopTimeoutMs(TIMEOUT_MS, UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()));
      if (hopTimeout <= 0) throw new IOException("timeout");
      HttpURLConnection c = openNoRedirect(target, hopTimeout, hopTimeout);
      try {
        int code = c.getResponseCode();
        String location = c.getHeaderField("Location");
        if (location == null) location = c.getHeaderField("location");
        if (isRedirect(code)) {
          // v1.2.9: a redirect to another host/scheme/repository is not this repo's release tag.
          if (isAllowedTagLocation(location)) {
            String tag = tagFromReleaseLocation(location);
            if (tag != null) return tag;
          }
          if (location == null || location.isEmpty()) {
            throw new IOException("redirect without location");
          }
          URL next = new URL(new URL(target), location);
          if (hopAllowed == null || !hopAllowed.test(next.toString())) {
            throw new IOException("redirect to untrusted tag location");
          }
          target = next.toString();
          continue;
        }
        if (code == 200) {
          // Some networks/proxies already resolve the redirect: look for this repository's
          // /releases/tag/<tag> link in the body (validated: this repo's path + a numeric version).
          // v1.3.8: re-arm the read timeout with what is left of the budget before reading.
          int bodyTimeout = UpdateCheck.hopTimeoutMs(TIMEOUT_MS, UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()));
          if (bodyTimeout <= 0) throw new IOException("timeout");
          c.setReadTimeout(bodyTimeout);
          try (InputStream in = c.getInputStream()) {
            String t = readHtmlTagScoped(in, MAX_HTML_BYTES, deadlineNanos);
            if (t != null) return t;
          }
          throw new IOException("latest release tag not found in page");
        }
        throw new IOException("redirect HTTP " + code);
      } finally {
        c.disconnect();
      }
    }
    throw new IOException("too many redirects");
  }

  /**
   * Extracts the tag (e.g. "v1.1") from a github.com {@code /releases/tag/<tag>} location. Returns
   * null when the location is not a release-tag URL. Query, fragment and extra path parts are
   * ignored.
   */
  public static String tagFromReleaseLocation(String location) {
    if (location == null) return null;
    String l = location.trim();
    int i = l.indexOf("/releases/tag/");
    if (i < 0) return null;
    String t = l.substring(i + "/releases/tag/".length());
    int cut = t.length();
    for (char stop : new char[] {'?', '#', '/'}) {
      int k = t.indexOf(stop);
      if (k >= 0 && k < cut) cut = k;
    }
    t = t.substring(0, cut).trim();
    if (t.isEmpty()) return null;
    for (int k = 0; k < t.length(); k++) {
      char ch = t.charAt(k);
      boolean ok =
          (ch >= 'a' && ch <= 'z')
              || (ch >= 'A' && ch <= 'Z')
              || (ch >= '0' && ch <= '9')
              || ch == '.'
              || ch == '_'
              || ch == '-'
              || ch == '+';
      if (!ok) return null;
    }
    return t;
  }

  /**
   * Builds a {@link Release} from just a tag using the repository's asset naming rule:
   * {@code https://github.com/WaraGe/PadFont/releases/download/<tag>/PadFont-<version>.apk} plus
   * {@code .sha256}. Release notes and the API digest are unavailable on this path (empty / null);
   * the .sha256 asset is still downloaded and checked before installing.
   *
   * <p>v1.2.5: the tag must actually carry a numeric version ({@link #isValidVersion(String)}); a
   * bogus redirect target such as "v" or "latest-draft" is rejected instead of building a
   * PadFont-latest-draft.apk URL.
   */
  public static Release fallbackRelease(String tag) throws IOException {
    if (tag == null || tag.trim().isEmpty()) throw new IOException("no release tag");
    String t = tag.trim();
    // v1.3.7 cross-patch (PadCTS v1.3.8 · SmoothOS v0.4.7 · PayCal v0.5.3): the fallback
    // release must build exactly the URLs the download policy accepts. Before, a tag such as
    // "1.3.7" (no v) or "V1.3.7" (uppercase) still built a release whose asset URL
    // (.../releases/download/<tag>/PadFont-<ver>.apk) releaseDownloadPath refused, so the check
    // "succeeded" and the download failed with "disallowed download url". Only the canonical
    // lower-case v<version> tag is accepted now — the same rule releaseDownloadPath and the
    // release page URL follow.
    if (!canonicalReleaseTag(t)) throw new IOException("bad release tag " + t);
    String version = normalizeVersion(t);
    String apkName = "PadFont-" + version + ".apk";
    if (!safeApkName(apkName)) throw new IOException("bad release asset name " + apkName);
    String base = RELEASES_DOWNLOAD_BASE + t + "/";
    return new Release(
        t,
        version,
        "PadFont " + t,
        "",
        RELEASES_TAG_BASE + t,
        false,
        false,
        apkName,
        base + apkName,
        0,
        apkName + ".sha256",
        base + apkName + ".sha256",
        null);
  }

  /**
   * v1.3.7 cross-patch: true only for a canonical release tag — lower-case {@code v} followed by
   * the exact normalized version ({@code "v" + normalizeVersion(tag) == tag}) that {@link
   * #isValidVersion(String)} accepts. {@link #fallbackRelease(String)} and {@link
   * #releaseDownloadPath(String)} share this one rule, so every URL a fallback release builds
   * passes {@link #isAllowedDownloadUrl(String)}. "1.3.7", "V1.3.7", "vv1.3.7" and "v" are
   * refused.
   */
  public static boolean canonicalReleaseTag(String tag) {
    if (tag == null) return false;
    if (!tag.startsWith("v")) return false;
    String version = normalizeVersion(tag);
    if (version.startsWith("v") || version.startsWith("V")) return false;
    if (!isValidVersion(version)) return false;
    return ("v" + version).equals(tag);
  }

  /**
   * v1.2.5: true when {@code version} (already normalized, no leading v) is a numeric version
   * such as {@code 1.2.5} or {@code 1.2.5-beta.1}: dot-separated digit groups with an optional
   * {@code -prerelease} suffix made of letters, digits, dots and hyphens. Empty groups, leading
   * zeros are tolerated (1.02 is still numeric), non-digits and whitespace are not.
   */
  public static boolean isValidVersion(String version) {
    if (version == null) return false;
    String t = version.trim();
    if (t.isEmpty() || t.length() > 40 || !t.equals(version)) return false;
    String core = t;
    int dash = t.indexOf('-');
    if (dash >= 0) {
      core = t.substring(0, dash);
      String pre = t.substring(dash + 1);
      if (pre.isEmpty()) return false;
      for (int i = 0; i < pre.length(); i++) {
        char ch = pre.charAt(i);
        boolean ok =
            (ch >= '0' && ch <= '9')
                || (ch >= 'a' && ch <= 'z')
                || (ch >= 'A' && ch <= 'Z')
                || ch == '.'
                || ch == '-';
        if (!ok) return false;
      }
    }
    if (core.isEmpty()) return false;
    String[] parts = core.split("\\.", -1);
    for (String p : parts) {
      if (p.isEmpty() || p.length() > 6) return false;
      for (int i = 0; i < p.length(); i++) {
        char ch = p.charAt(i);
        if (ch < '0' || ch > '9') return false;
      }
    }
    return true;
  }

  /**
   * v1.2.5: the only asset names the in-app updater accepts as a download target. The name from
   * the API used to become the file name under cache/updates directly; a crafted response with
   * "../" or another path part could write outside that folder. Only plain
   * {@code PadFont-<version>.apk} names (letters, digits, dot, underscore, hyphen, at most 96
   * chars, no "..") are accepted.
   */
  public static boolean safeApkName(String name) {
    if (name == null) return false;
    int len = name.length();
    if (len < 12 || len > 96) return false;
    if (!name.startsWith("PadFont-") || !name.endsWith(".apk")) return false;
    if (name.contains("..")) return false;
    for (int i = 0; i < len; i++) {
      char ch = name.charAt(i);
      boolean ok =
          (ch >= 'a' && ch <= 'z')
              || (ch >= 'A' && ch <= 'Z')
              || (ch >= '0' && ch <= '9')
              || ch == '.'
              || ch == '_'
              || ch == '-';
      if (!ok) return false;
    }
    return true;
  }

  /**
   * v1.2.8 security audit (same rule as PadCTS v1.2.7 AppUpdater.isAllowedDownloadUrl): update
   * downloads and every redirect hop must be https on GitHub's release hosts only — the asset URL
   * comes from GitHub's API JSON / the release naming rule, and GitHub redirects release
   * downloads to objects.githubusercontent.com. A tampered redirect (other scheme, host,
   * {@code user@host} or non-standard port) is refused before any byte is written.
   *
   * <p>v1.3.1 (PadCTS v1.3.2 / SmoothOS v0.4.1 cross-patch): the URL is also held to the same
   * literal-path and character rules as the check API — {@link #hasUrlSafeChars}, a 2048-character
   * cap and {@link #hasSafePath} (no dot segments, no percent/backslash/space escapes) — and
   * github.com / api.github.com paths must belong to THIS repository ({@code
   * /WaraGe/PadFont/releases/download/...}, {@code /repos/WaraGe/PadFont/...}). Signed
   * githubusercontent asset URLs keep their query string (not part of the path) and literal path.
   *
   * <p>v1.3.2 audit (PadCTS v1.3.3 / PadGuard v0.2.8 cross-patch): the githubusercontent host
   * allowlist is now EXACT — only {@code objects.githubusercontent.com} and
   * {@code release-assets.githubusercontent.com}, the two hosts GitHub redirects release assets
   * to. The old {@code *.githubusercontent.com} suffix also admitted raw/user-images/gist hosts.
   *
   * <p>v1.3.5 (SmoothOS v0.4.5 · PadRemote v0.1.24 · PadCTS v1.3.6 cross-patch): the github.com
   * release path is bound to exactly two segments — {@code <tag>/<asset>} with the canonical
   * {@code v<version>} tag and only this release's own {@code PadFont-<version>.apk} or
   * {@code PadFont-<version>.apk.sha256} asset. The old prefix-only rule admitted any file of any
   * release. api.github.com downloads are limited to this repository's {@code /releases...}
   * endpoints (no other API path).
   */
  public static boolean isAllowedDownloadUrl(String url) {
    if (url == null) return false;
    String u = url.trim();
    if (u.isEmpty() || u.length() > DOWNLOAD_URL_MAX || !u.equals(url)) return false;
    if (!hasUrlSafeChars(u)) return false;
    try {
      URL parsed = new URL(u);
      if (!"https".equalsIgnoreCase(parsed.getProtocol())) return false;
      if (parsed.getUserInfo() != null) return false;
      int port = parsed.getPort();
      if (port != -1 && port != 443) return false;
      String path = parsed.getPath();
      if (!hasSafePath(path)) return false;
      String host = parsed.getHost();
      if (host == null || host.isEmpty()) return false;
      host = host.toLowerCase(Locale.ROOT);
      if (host.equals("github.com")) {
        return releaseDownloadPath(path);
      }
      if (host.equals("api.github.com")) {
        // v1.3.5: only this repository's releases endpoints (e.g. releases/assets/<id>) —
        // issues / other API paths are not update downloads.
        return (path.equals("/repos/" + REPO + "/releases")
            || path.startsWith("/repos/" + REPO + "/releases/"));
      }
      return host.equals("objects.githubusercontent.com")
          || host.equals("release-assets.githubusercontent.com");
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v1.3.5 (SmoothOS v0.4.5 · PadRemote v0.1.24 cross-patch): binds a github.com release download
   * path to exactly {@code /WaraGe/PadFont/releases/download/<tag>/<asset>} where the tag is the
   * canonical lowercase {@code v<version>} and the asset is this version's own
   * {@code PadFont-<version>.apk} or {@code PadFont-<version>.apk.sha256}. Any other tag, asset
   * name, extra path segment, uppercase {@code V} or dot-segment escape is refused.
   */
  static boolean releaseDownloadPath(String path) {
    String prefix = "/" + REPO + "/releases/download/";
    if (path == null || !path.startsWith(prefix)) return false;
    String rest = path.substring(prefix.length());
    int slash = rest.indexOf('/');
    if (slash <= 0 || slash == rest.length() - 1 || rest.indexOf('/', slash + 1) >= 0) return false;
    String tag = rest.substring(0, slash);
    String asset = rest.substring(slash + 1);
    // v1.3.7 cross-patch: one shared canonical-tag rule (fallbackRelease builds with the same).
    if (!canonicalReleaseTag(tag)) return false;
    String ver = normalizeVersion(tag);
    return asset.equals(APK_PREFIX + ver + APK_SUFFIX)
        || asset.equals(APK_PREFIX + ver + APK_SUFFIX + ".sha256");
  }

  /**
   * v1.2.8 security: the "open release page" link of the install-blocked dialog comes from the
   * API {@code html_url}. Only this repository's https release pages are allowed to be opened.
   * v1.3.1: the same character, length (≤ 2048) and literal-path rules as every other URL
   * ({@link #hasUrlSafeChars}, {@link #hasSafePath}) — a dot-segment path such as
   * {@code /WaraGe/PadFont/releases/../../Other/Repo} is refused.
   */
  public static boolean isAllowedReleasePageUrl(String url) {
    if (url == null) return false;
    String u = url.trim();
    if (u.isEmpty() || u.length() > DOWNLOAD_URL_MAX || !u.equals(url) || !hasUrlSafeChars(u)) {
      return false;
    }
    if (!u.startsWith("https://github.com/" + REPO + "/releases/")) return false;
    try {
      URL parsed = new URL(u);
      if (!"https".equalsIgnoreCase(parsed.getProtocol())) return false;
      if (parsed.getUserInfo() != null) return false;
      int port = parsed.getPort();
      if (port != -1 && port != 443) return false;
      String host = parsed.getHost();
      if (host == null || !host.toLowerCase(Locale.ROOT).equals("github.com")) return false;
      String path = parsed.getPath();
      return path != null && hasSafePath(path) && path.startsWith("/" + REPO + "/releases/");
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v1.3.0 security audit (closes the last automatic-redirect point): the release API check may
   * only talk to https {@code api.github.com} paths of THIS repository ({@code
   * /repos/WaraGe/PadFont/...}) — no cleartext, no other host, no {@code user@host}, no unusual
   * port, no dot-segment path escape, no control/format characters.
   *
   * <p>v1.3.1 (PadCTS v1.3.2 / PayCal v0.4.7 cross-patch): this repository's https
   * {@code github.com/WaraGe/PadFont[/...]} pages are accepted too (the web fallback target and
   * intermediate tag redirects), the length is capped at 2048 and the character rule is the
   * shared {@link #hasUrlSafeChars(String)} (whitespace/control/format characters refused). An
   * exact repository path or a path under it only — another repository on GitHub is refused.
   */
  public static boolean isAllowedCheckUrl(String url) {
    if (url == null) return false;
    String u = url.trim();
    if (u.isEmpty() || u.length() > DOWNLOAD_URL_MAX || !u.equals(url)) return false;
    if (!hasUrlSafeChars(u)) return false;
    try {
      URL parsed = new URL(u);
      if (!"https".equalsIgnoreCase(parsed.getProtocol())) return false;
      if (parsed.getUserInfo() != null) return false;
      int port = parsed.getPort();
      if (port != -1 && port != 443) return false;
      String host = parsed.getHost();
      if (host == null || host.isEmpty()) return false;
      host = host.toLowerCase(Locale.ROOT);
      String path = parsed.getPath();
      if (!hasSafePath(path)) return false;
      if (host.equals("api.github.com")) {
        return path.equals("/repos/" + REPO) || path.startsWith("/repos/" + REPO + "/");
      }
      if (host.equals("github.com")) {
        return path.equals("/" + REPO) || path.startsWith("/" + REPO + "/");
      }
      return false;
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v1.3.1: decimal size label using only KB/MB/GB/TB (1,000 B = 1 KB, 1,000,000 B = 1 MB).
   * Negative input returns "". Never emits binary units (KiB/MiB/GiB).
   *
   * <p>v1.3.1 audit (PadCTS v1.3.1 / PayCal v0.4.7 cross-patch): promote the unit when the value
   * ROUNDS to 1000.00 — 999,999 B used to print "1000.00 KB" instead of "1.00 MB".
   */
  public static String formatBytes(long bytes) {
    if (bytes < 0L) return "";
    if (bytes < 1000L) return bytes + " B";
    double v = bytes / 1000.0;
    String[] units = {"KB", "MB", "GB", "TB"};
    int u = 0;
    while (u < units.length - 1 && Math.round(v * 100.0) >= 100000L) {
      v /= 1000.0;
      u++;
    }
    return String.format(Locale.ROOT, "%.2f %s", v, units[u]);
  }

  /**
   * Opens a connection that does not follow redirects by itself (each hop is validated here).
   *
   * <p>v1.3.8: a connect/read timeout of 0 (or below) means "wait forever" in
   * {@code HttpURLConnection}, so it is refused here — the time-budget code never passes the 0
   * that {@link UpdateCheck#hopTimeoutMs(int, long)} returns for a spent budget.
   */
  private static HttpURLConnection openNoRedirect(
      String url, int connectTimeoutMs, int readTimeoutMs) throws IOException {
    if (connectTimeoutMs <= 0 || readTimeoutMs <= 0) throw new IOException("timeout");
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    c.setConnectTimeout(connectTimeoutMs);
    c.setReadTimeout(readTimeoutMs);
    c.setInstanceFollowRedirects(false);
    c.setRequestProperty("User-Agent", USER_AGENT);
    c.setRequestProperty("Accept", "application/vnd.github+json");
    c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
    return c;
  }

  /** True for the redirect status codes GitHub answers with on release asset downloads. */
  private static boolean isRedirect(int code) {
    return code == 301 || code == 302 || code == 303 || code == 307 || code == 308;
  }

  /**
   * GETs a small text resource from a validated download URL (used for the {@code .sha256} asset):
   * https GitHub hosts only, every redirect hop re-validated, at most {@link #MAX_REDIRECT_HOPS}
   * hops, response capped at 1 MB.
   */
  public static String httpGetAllowedString(String url, int connectTimeoutMs, int readTimeoutMs)
      throws IOException {
    return httpGetFollowing(
        url, connectTimeoutMs, readTimeoutMs, AppUpdater::isAllowedDownloadUrl,
        "disallowed download url");
  }

  /**
   * GETs a small text resource (release API check): https api.github.com paths of this repository
   * only, every redirect hop re-validated with {@link #isAllowedCheckUrl(String)}, at most
   * {@link #MAX_REDIRECT_HOPS} hops, response capped at 1 MB.
   *
   * <p>v1.3.0: redirects are no longer left to the platform ({@code setInstanceFollowRedirects}),
   * which would follow any Location a response named — the same manual-hop rule the download and
   * .sha256 paths got in v1.2.8.
   */
  public static String httpGetString(String url, int connectTimeoutMs, int readTimeoutMs)
      throws IOException {
    return httpGetFollowing(
        url, connectTimeoutMs, readTimeoutMs, AppUpdater::isAllowedCheckUrl,
        "disallowed check url");
  }

  /**
   * Shared manual-redirect GET for small text resources: each hop (including the first URL) must
   * pass {@code allowed}; at most {@link #MAX_REDIRECT_HOPS} requests; a relative Location is
   * resolved against the current URL; non-200 answers throw {@code HTTP <code>}. Package-private
   * so the desktop tests can drive the hop logic against a local HTTP server.
   */
  static String httpGetFollowing(
      String url,
      int connectTimeoutMs,
      int readTimeoutMs,
      java.util.function.Predicate<String> allowed,
      String deniedMessage)
      throws IOException {
    return httpGetFollowing(
        url, connectTimeoutMs, readTimeoutMs, allowed, deniedMessage,
        UpdateCheck.deadline(System.nanoTime()));
  }

  /**
   * v1.3.8 (SmoothOS v0.4.8 · PayCal v0.5.4 cross-patch): the same manual-redirect GET inside one
   * check's time budget. Every hop takes {@code min(configured, remaining)} as its connect/read
   * timeout; a spent budget throws {@code timeout} before connecting (never
   * {@code setConnectTimeout(0)}), and the body read checks the deadline between reads.
   */
  static String httpGetFollowing(
      String url,
      int connectTimeoutMs,
      int readTimeoutMs,
      java.util.function.Predicate<String> allowed,
      String deniedMessage,
      final long deadlineNanos)
      throws IOException {
    String target = url;
    for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
      if (allowed == null || !allowed.test(target)) throw new IOException(deniedMessage);
      long remaining = UpdateCheck.remainingMs(deadlineNanos, System.nanoTime());
      int connectTimeout = UpdateCheck.hopTimeoutMs(connectTimeoutMs, remaining);
      int readTimeout = UpdateCheck.hopTimeoutMs(readTimeoutMs, remaining);
      if (connectTimeout <= 0 || readTimeout <= 0) throw new IOException("timeout");
      HttpURLConnection c = openNoRedirect(target, connectTimeout, readTimeout);
      try {
        int code = c.getResponseCode();
        if (isRedirect(code)) {
          String loc = c.getHeaderField("Location");
          if (loc == null || loc.isEmpty()) throw new IOException("redirect without location");
          target = new URL(new URL(target), loc).toString();
          continue;
        }
        if (code != 200) throw new IOException("HTTP " + code);
        // v1.3.8: waiting for headers may have used part of the budget — re-arm before reading.
        int bodyTimeout =
            UpdateCheck.hopTimeoutMs(
                readTimeoutMs, UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()));
        if (bodyTimeout <= 0) throw new IOException("timeout");
        c.setReadTimeout(bodyTimeout);
        try (InputStream in = c.getInputStream()) {
          return readUtf8(in, 1024 * 1024, deadlineNanos);
        }
      } finally {
        c.disconnect();
      }
    }
    throw new IOException("too many redirects");
  }

  /** v1.3.8: the result of one update-APK download (up to {@link #DOWNLOAD_MAX_TRIES} tries). */
  public static final class DownloadResult {
    public final boolean ok;
    public final long bytes;
    public final int attempts;
    public final String error;

    DownloadResult(boolean ok, long bytes, int attempts, String error) {
      this.ok = ok;
      this.bytes = bytes;
      this.attempts = attempts;
      this.error = error == null ? "" : error;
    }

    /** True when the failure was a full cache volume (ENOSPC / "No space left on device"). */
    public boolean isSpace() {
      return !ok && isSpaceFailure(error);
    }
  }

  /** v1.3.8: the pause between download tries (tests record the pauses). */
  interface Sleeper {
    void sleep(long ms) throws InterruptedException;
  }

  /**
   * v1.3.9: download retry progress — called before each retry pause with the retry number
   * (1..totalRetries) and the number of retries that will be attempted (DOWNLOAD_MAX_TRIES - 1 = 2),
   * so the card can show "다시 시도 1/2".
   */
  interface RetryListener {
    void onRetry(int retry, int totalRetries);
  }

  /**
   * v1.3.11 (PadCTS v1.3.13 parity): download progress — called on the worker thread with the
   * bytes written to the {@code .part} so far and the total declared by {@code Content-Length}
   * (-1 when the response did not declare one, so the UI shows bytes only and never invents a
   * percentage). Throttled by {@link AppUpdater#shouldNotifyProgress}: the first call is
   * (0, total), then only when the whole percent changes and at least
   * {@link #PROGRESS_MIN_STEP_BYTES} arrived, or on the final byte. A listener exception is
   * ignored (it must never fail the download).
   */
  interface ProgressListener {
    void onProgress(long bytesRead, long totalBytes);
  }

  /**
   * v1.3.9: true when a download failure is an interrupted (user-cancelled) download — the
   * worker thread was interrupted while pausing between retries or while reading the body.
   */
  public static boolean isInterruptError(String error) {
    if (error == null) return false;
    return error.toLowerCase(Locale.ROOT).contains("interrupted");
  }

  /** v1.3.8: opens the .part writer (tests inject an ENOSPC / short-write stream). */
  interface PartOpener {
    OutputStream open(File part) throws IOException;
  }

  private static final Sleeper THREAD_SLEEPER = ms -> Thread.sleep(ms);
  private static final PartOpener FILE_PART_OPENER = FileOutputStream::new;

  /** v1.3.8: pause after failed attempt 1 → 800 ms, after failed attempt 2 → 1,600 ms. */
  public static long downloadRetryPauseMs(int failedAttempt) {
    if (failedAttempt < 1) return 0L;
    long pause = DOWNLOAD_RETRY_BASE_MS * failedAttempt;
    return pause > 60_000L ? 60_000L : pause;
  }

  /**
   * v1.3.11 (PadCTS v1.3.13 parity): progress throttle — true when a new progress value is worth
   * posting. The first call is always sent; after that a post needs at least
   * {@link #PROGRESS_MIN_STEP_BYTES} new bytes and, when the total is known (positive), a changed
   * whole percent. The final byte (done reached the total) always goes out so 100% is never
   * skipped. Values are clamped to >= 0.
   */
  static boolean shouldNotifyProgress(boolean hasLast, long lastDone, long done, long total) {
    if (!hasLast) return true;
    long d = Math.max(0L, done);
    long prev = Math.max(0L, lastDone);
    if (total > 0L && d >= total) return true;
    if (d - prev < PROGRESS_MIN_STEP_BYTES) return false;
    if (total > 0L) return UpdateProgress.percent(d, total) != UpdateProgress.percent(prev, total);
    return true;
  }

  /** v1.3.11: calls the progress listener, swallowing any RuntimeException it throws. */
  private static void notifyProgress(ProgressListener listener, long done, long total) {
    if (listener == null) return;
    try {
      listener.onProgress(done, total);
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v1.3.10: the monotonic deadline of a download that started at {@code startNanos} —
   * {@link #DOWNLOAD_TOTAL_MS} (3 minutes) later, saturated at {@link Long#MAX_VALUE} so the
   * addition can never wrap into the past and turn a huge start value into an instantly expired
   * download.
   */
  public static long downloadDeadline(long startNanos) {
    final long add = DOWNLOAD_TOTAL_MS * 1_000_000L;
    return startNanos > Long.MAX_VALUE - add ? Long.MAX_VALUE : startNanos + add;
  }

  /** v1.3.8: true for a full cache volume (ENOSPC / "No space left on device"). */
  public static boolean isSpaceFailure(String error) {
    if (error == null) return false;
    String lower = error.toLowerCase(Locale.ROOT);
    return lower.contains("enospc")
        || lower.contains("no space left")
        || lower.equals("space")
        || lower.startsWith("space:");
  }

  /**
   * v1.3.8: whether a failed download try is worth repeating. A full volume (ENOSPC), a refused
   * URL or redirect, an oversized asset, a local filesystem error and a 4xx response other than
   * 408/429 are final; network errors and HTTP 5xx / 408 / 429 are retried after the pause.
   */
  public static boolean isRetryableDownloadError(String error) {
    if (error == null || error.isEmpty()) return false;
    if (isSpaceFailure(error)) return false;
    String lower = error.toLowerCase(Locale.ROOT);
    if (lower.contains("disallowed")
        || lower.contains("redirect")
        || lower.contains("too many redirects")
        || lower.contains("64 mb")
        || lower.contains("mkdirs failed")
        || lower.contains("rename failed")) {
      return false;
    }
    if (lower.startsWith("http ")) {
      if (lower.startsWith("http 408") || lower.startsWith("http 429")) return true;
      return !lower.startsWith("http 4") && !lower.startsWith("http 3");
    }
    return lower.contains("timed out")
        || lower.contains("timeout")
        || lower.contains("connect")
        || lower.contains("reset")
        || lower.contains("broken pipe")
        || lower.contains("short read")
        || lower.contains("socket")
        || lower.contains("stream")
        || lower.contains("unexpected end")
        || lower.contains("eof")
        || lower.contains("network")
        || lower.contains("unreachable")
        || lower.contains("unknownhost")
        || lower.contains("host");
  }

  /**
   * Downloads an APK to {@code dst} atomically (writes {@code dst.part} first, then renames) and
   * returns the number of bytes written. Refuses files larger than {@link #MAX_APK_BYTES}.
   *
   * <p>v1.1.5: the partial file is removed on any failure, not only IOException — a
   * RuntimeException/Error (for example OutOfMemoryError while buffering) used to leave a
   * {@code .part} file in cache/updates for good. The rename now goes straight over an existing
   * destination (rename(2) replaces it atomically); the old APK is deleted first only when the
   * platform refuses that rename, so a crash mid-replace cannot lose the previously verified
   * download.
   * <p>v1.2.8 security: the URL and every redirect hop must pass {@link #isAllowedDownloadUrl}
   * (https on GitHub's release hosts). Redirects are followed manually (at most
   * {@link #MAX_REDIRECT_HOPS} hops) because the platform's automatic redirect following would
   * jump to any host a response named.
   * <p>v1.3.8: wired to the pure-Java retry core {@link #downloadWithRetries} — up to
   * {@link #DOWNLOAD_MAX_TRIES} tries with an 800 ms / 1,600 ms pause, a fresh {@code .part} per
   * try, and an immediate stop on a full volume (ENOSPC) or any non-retryable failure.
   */
  public static long downloadToFile(String url, File dst) throws IOException {
    return downloadToFile(url, dst, null);
  }

  /**
   * v1.3.9: the same download with a retry-progress listener — before each retry pause the
   * listener receives (retry 1/2, 2/2) so the update card can show "다시 시도 1/2". Cancelling
   * the download interrupts the worker thread (Thread.interrupt()): the pause throws
   * InterruptedException and the retry core returns the final error "interrupted" without
   * leaving a .part file.
   */
  public static long downloadToFile(String url, File dst, RetryListener listener)
      throws IOException {
    return downloadToFile(url, dst, listener, null);
  }

  /**
   * v1.3.11 (PadCTS v1.3.13 parity): the production download with a retry listener and a throttled
   * progress listener (bytes written · Content-Length total, -1 when the response declared none).
   */
  public static long downloadToFile(
      String url, File dst, RetryListener listener, ProgressListener progress) throws IOException {
    DownloadResult r =
        downloadWithRetries(
            url,
            dst,
            DOWNLOAD_MAX_TRIES,
            null,
            TIMEOUT_MS,
            DOWNLOAD_READ_TIMEOUT_MS,
            THREAD_SLEEPER,
            FILE_PART_OPENER,
            listener,
            downloadDeadline(System.nanoTime()),
            progress);
    if (r.ok) return r.bytes;
    throw new IOException(r.error);
  }

  /**
   * v1.3.8 (SmoothOS v0.4.5 UpdateFeed.downloadWithRetries parity): the pure-Java download retry
   * core. Each try calls {@link #downloadAttempt} on a fresh {@code .part}; a failed try deletes
   * its {@code .part} before a retry, a successful try renames it over {@code dst} (so no
   * {@code .part} stays behind), and the loop stops at once on ENOSPC or a non-retryable error.
   * Package-private test seam: {@code allowed == null} means the production
   * {@link #isAllowedDownloadUrl(String)}, and the sleeper/opener are injectable.
   */
  static DownloadResult downloadWithRetries(
      String url,
      File dst,
      int maxTries,
      java.util.function.Predicate<String> allowed,
      int connectTimeoutMs,
      int readTimeoutMs,
      Sleeper sleeper,
      PartOpener opener) {
    return downloadWithRetries(
        url, dst, maxTries, allowed, connectTimeoutMs, readTimeoutMs, sleeper, opener, null);
  }

  /**
   * v1.3.9: the retry core with a retry-progress listener (null = none) and interruption cancel.
   * An unchecked Error (for example OutOfMemoryError) deletes the .part file before it is
   * rethrown, so a cancelled or failed download never leaves a partial file behind.
   */
  static DownloadResult downloadWithRetries(
      String url,
      File dst,
      int maxTries,
      java.util.function.Predicate<String> allowed,
      int connectTimeoutMs,
      int readTimeoutMs,
      Sleeper sleeper,
      PartOpener opener,
      RetryListener retryListener) {
    return downloadWithRetries(
        url,
        dst,
        maxTries,
        allowed,
        connectTimeoutMs,
        readTimeoutMs,
        sleeper,
        opener,
        retryListener,
        downloadDeadline(System.nanoTime()));
  }

  /**
   * v1.3.10: the retry core with an explicit monotonic deadline (test seam) — the 3-minute
   * {@link #DOWNLOAD_TOTAL_MS} budget is shared by every try, the retry pause and the body read.
   * No new try starts once the deadline is reached; a retry pause that would cross the deadline is
   * skipped; the body loop stops at the next chunk with {@code download timeout}. A run that
   * makes no progress keeps its last real error message when it fails on the budget.
   */
  static DownloadResult downloadWithRetries(
      String url,
      File dst,
      int maxTries,
      java.util.function.Predicate<String> allowed,
      int connectTimeoutMs,
      int readTimeoutMs,
      Sleeper sleeper,
      PartOpener opener,
      RetryListener retryListener,
      long deadlineNanos) {
    return downloadWithRetries(
        url,
        dst,
        maxTries,
        allowed,
        connectTimeoutMs,
        readTimeoutMs,
        sleeper,
        opener,
        retryListener,
        deadlineNanos,
        null);
  }

  /**
   * v1.3.11 (PadCTS v1.3.13 parity): the retry core with the optional progress listener. Before a
   * retry starts the progress is reset to (0, -1) so the row never keeps the failed try's
   * percentage.
   */
  static DownloadResult downloadWithRetries(
      String url,
      File dst,
      int maxTries,
      java.util.function.Predicate<String> allowed,
      int connectTimeoutMs,
      int readTimeoutMs,
      Sleeper sleeper,
      PartOpener opener,
      RetryListener retryListener,
      long deadlineNanos,
      ProgressListener progress) {
    final int tries = Math.max(1, maxTries);
    final int totalRetries = Math.max(0, tries - 1);
    String lastError = "";
    for (int attempt = 1; attempt <= tries; attempt++) {
      File part = new File(dst.getAbsolutePath() + ".part");
      //noinspection ResultOfMethodCallIgnored
      part.delete();
      // v1.3.9: a download cancelled before this attempt starts stops here (no new connection).
      if (Thread.currentThread().isInterrupted()) {
        return new DownloadResult(false, 0L, attempt, "interrupted");
      }
      // v1.3.10: no new try once the 3-minute download budget is spent.
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
        return new DownloadResult(
            false, 0L, attempt - 1, lastError.isEmpty() ? "download timeout" : lastError);
      }
      try {
        long bytes =
            downloadAttempt(
                url, dst, allowed, connectTimeoutMs, readTimeoutMs, opener, deadlineNanos, progress);
        return new DownloadResult(true, bytes, attempt, "");
      } catch (Throwable t) {
        if (t instanceof Error) {
          // v1.3.9 audit: an unchecked Error (OOM …) must not leave a .part behind either.
          //noinspection ResultOfMethodCallIgnored
          part.delete();
          throw (Error) t;
        }
        lastError = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
      }
      //noinspection ResultOfMethodCallIgnored
      part.delete();
      if (isSpaceFailure(lastError) || !isRetryableDownloadError(lastError) || attempt >= tries) {
        return new DownloadResult(false, 0L, attempt, lastError);
      }
      final long pause = downloadRetryPauseMs(attempt);
      // v1.3.10: a retry pause that would cross the deadline is not started.
      if (UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()) <= pause) {
        return new DownloadResult(false, 0L, attempt, lastError);
      }
      // v1.3.9: tell the UI which retry is about to run ("다시 시도 1/2") before the pause.
      if (retryListener != null) {
        try {
          retryListener.onRetry(attempt, totalRetries);
        } catch (RuntimeException ignored) {
        }
      }
      // v1.3.11: reset the progress row to (0, -1) — the failed try's percentage must not stay.
      notifyProgress(progress, 0L, -1L);
      try {
        if (sleeper != null) sleeper.sleep(pause);
      } catch (InterruptedException ie) {
        Thread.currentThread().interrupt();
        //noinspection ResultOfMethodCallIgnored
        part.delete();
        return new DownloadResult(false, 0L, attempt, "interrupted");
      }
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
        return new DownloadResult(false, 0L, attempt, lastError);
      }
    }
    return new DownloadResult(false, 0L, tries, lastError);
  }

  /**
   * v1.3.8: one download try — manual redirect hops (every hop validated; {@code allowed == null}
   * means the production {@link #isAllowedDownloadUrl(String)}), then the atomic .part writer.
   *
   * <p>v1.3.10: the shared download deadline bounds each hop's connect/read wait
   * ({@link UpdateCheck#hopTimeout(int, long, long)}) and is checked between chunks; a spent
   * budget throws {@code download timeout} before opening another connection.
   */
  static long downloadAttempt(
      String url,
      File dst,
      java.util.function.Predicate<String> allowed,
      int connectTimeoutMs,
      int readTimeoutMs,
      PartOpener opener)
      throws IOException {
    return downloadAttempt(
        url, dst, allowed, connectTimeoutMs, readTimeoutMs, opener, UpdateCheck.NO_DEADLINE);
  }

  static long downloadAttempt(
      String url,
      File dst,
      java.util.function.Predicate<String> allowed,
      int connectTimeoutMs,
      int readTimeoutMs,
      PartOpener opener,
      long deadlineNanos)
      throws IOException {
    return downloadAttempt(
        url, dst, allowed, connectTimeoutMs, readTimeoutMs, opener, deadlineNanos, null);
  }

  /** v1.3.11: one download try that also reports throttled byte progress (optional listener). */
  static long downloadAttempt(
      String url,
      File dst,
      java.util.function.Predicate<String> allowed,
      int connectTimeoutMs,
      int readTimeoutMs,
      PartOpener opener,
      long deadlineNanos,
      ProgressListener progress)
      throws IOException {
    String target = url;
    for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
      // v1.3.9: a cancelled download stops between redirect hops (no further connection).
      if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");
      if (allowed == null) {
        if (!isAllowedDownloadUrl(target)) throw new IOException("disallowed download url");
      } else if (!allowed.test(target)) {
        throw new IOException("disallowed download url");
      }
      // v1.3.10: every hop's connect/read wait is capped by the remaining download budget.
      int hopConnect = UpdateCheck.hopTimeout(connectTimeoutMs, deadlineNanos, System.nanoTime());
      int hopRead = UpdateCheck.hopTimeout(readTimeoutMs, deadlineNanos, System.nanoTime());
      if (hopConnect <= 0 || hopRead <= 0) throw new IOException("download timeout");
      HttpURLConnection c = openNoRedirect(target, hopConnect, hopRead);
      boolean handedOff = false;
      try {
        int code = c.getResponseCode();
        if (isRedirect(code)) {
          String loc = c.getHeaderField("Location");
          if (loc == null || loc.isEmpty()) throw new IOException("redirect without location");
          target = new URL(new URL(target), loc).toString();
          continue;
        }
        // Not a redirect: the live connection goes to the atomic writer below (getResponseCode()
        // is cached on the connection, so it reads the same status again).
        handedOff = true;
        return downloadToFile(c, dst, opener, deadlineNanos, progress);
      } finally {
        // v1.3.9 audit (NextStop v0.1.30 openFollowingRedirects parity): every non-return path
        // (redirect hop, error status, exception while reading status/headers) disconnects here;
        // the live 200 connection is disconnected inside downloadToFile's own finally.
        if (!handedOff) c.disconnect();
      }
    }
    throw new IOException("too many redirects");
  }

  /** Same as {@link #downloadToFile(String, File)} with a caller-supplied connection (test seam). */
  static long downloadToFile(HttpURLConnection c, File dst) throws IOException {
    return downloadToFile(c, dst, FILE_PART_OPENER);
  }

  /** v1.3.8: single-attempt atomic writer with an injectable .part stream (ENOSPC test seam). */
  static long downloadToFile(HttpURLConnection c, File dst, PartOpener opener) throws IOException {
    return downloadToFile(c, dst, opener, UpdateCheck.NO_DEADLINE);
  }

  /**
   * v1.3.10: the same writer with the download deadline — the body loop stops with
   * {@code download timeout} at the next chunk once the budget is spent.
   */
  static long downloadToFile(HttpURLConnection c, File dst, PartOpener opener, long deadlineNanos)
      throws IOException {
    return downloadToFile(c, dst, opener, deadlineNanos, null);
  }

  /**
   * v1.3.11 (PadCTS v1.3.13 parity): the same writer with throttled progress — the total comes
   * from the declared Content-Length only (else -1 so the UI shows bytes only) and the final
   * byte is always reported once the stream ends.
   */
  static long downloadToFile(
      HttpURLConnection c,
      File dst,
      PartOpener opener,
      long deadlineNanos,
      ProgressListener progress)
      throws IOException {
    File parent = dst.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
      c.disconnect();
      throw new IOException("mkdirs failed: " + parent);
    }
    File part = new File(dst.getAbsolutePath() + ".part");
    long total = 0;
    try {
      int code = c.getResponseCode();
      if (code != 200) throw new IOException("HTTP " + code);
      // v1.3.8: a declared Content-Length beyond the 64 MB cap is refused before reading a byte.
      long declared = c.getContentLengthLong();
      if (declared > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");
      // v1.3.11: progress total comes from the declared Content-Length only; when the response
      // declares none, the total stays -1 so the UI shows bytes only (never an invented %).
      final long progressTotal = declared > 0L ? declared : -1L;
      notifyProgress(progress, 0L, progressTotal);
      long lastNotifiedDone = 0L;
      boolean notified = true;
      try (InputStream in = c.getInputStream();
          OutputStream out = opener == null ? new FileOutputStream(part) : opener.open(part)) {
        byte[] buf = new byte[64 * 1024];
        int n;
        while ((n = in.read(buf)) != -1) {
          // v1.3.9: a cancelled download stops at the next chunk (Thread.interrupt() cancel).
          if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");
          // v1.3.10: a download past the 3-minute budget stops at the next chunk.
          if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
            throw new IOException("download timeout");
          }
          total += n;
          if (total > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");
          out.write(buf, 0, n);
          // v1.3.11: throttled progress (first 0 bytes, whole percent changes of >= 64 KB, and
          // the final byte). A slow listener cannot stall the transfer — exceptions are
          // swallowed by notifyProgress.
          if (shouldNotifyProgress(notified, lastNotifiedDone, total, progressTotal)) {
            lastNotifiedDone = total;
            notified = true;
            notifyProgress(progress, total, progressTotal);
          }
        }
        // v1.3.11 audit: with an unknown total (or a file smaller than one 64 KB step) the last
        // bytes may be shorter than the step, so the stream's end is reported once more — the
        // row ends on the final byte count instead of stopping at the last throttled step.
        if (lastNotifiedDone != total) {
          notifyProgress(progress, total, progressTotal);
        }
      }
      // v1.3.8: a body cut short of its declared Content-Length is a truncated download (retried).
      if (declared >= 0L && total != declared) {
        throw new IOException("short read " + total + "/" + declared);
      }
    } catch (Throwable t) {
      //noinspection ResultOfMethodCallIgnored
      part.delete();
      if (t instanceof IOException) throw (IOException) t;
      if (t instanceof RuntimeException) throw (RuntimeException) t;
      if (t instanceof Error) throw (Error) t;
      throw new IOException(t);
    } finally {
      c.disconnect();
    }
    if (!part.renameTo(dst)) {
      // rename(2) replaces the destination atomically on Android; fall back only if refused.
      if (dst.exists()) {
        //noinspection ResultOfMethodCallIgnored
        dst.delete();
      }
      if (!part.renameTo(dst)) {
        //noinspection ResultOfMethodCallIgnored
        part.delete();
        throw new IOException("rename failed: " + dst.getName());
      }
    }
    return total;
  }

  private static String readUtf8(InputStream in, int cap) throws IOException {
    return readUtf8(in, cap, Long.MAX_VALUE);
  }

  /** v1.3.8: bounded UTF-8 read that stops with {@code timeout} once the check budget is spent. */
  private static String readUtf8(InputStream in, int cap, long deadlineNanos) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[16 * 1024];
    int total = 0;
    while (true) {
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) throw new IOException("timeout");
      int n = in.read(buf);
      if (n == -1) break;
      total += n;
      if (total > cap) throw new IOException("response too large");
      out.write(buf, 0, n);
    }
    return new String(out.toByteArray(), StandardCharsets.UTF_8);
  }

  // ---------------------------------------------------------------- parsing

  /** Parses the JSON body of {@code GET /repos/WaraGe/PadFont/releases/latest}. */
  public static Release parseLatestRelease(String json) throws IOException {
    Object root = parseJson(json);
    if (!(root instanceof Map)) throw new IOException("release JSON is not an object");
    @SuppressWarnings("unchecked")
    Map<String, Object> map = (Map<String, Object>) root;
    String tag = optString(map, "tag_name");
    if (tag == null || tag.trim().isEmpty()) throw new IOException("release has no tag_name");
    tag = tag.trim();
    String version = normalizeVersion(tag);
    if (!isValidVersion(version)) throw new IOException("bad release tag " + tag);
    String name = optString(map, "name");
    String body = optString(map, "body");
    String htmlUrl = optString(map, "html_url");
    // v1.2.9: html_url comes from remote JSON and is shown/opened from the update card, so it
    // must pass the same https this-repository release-page rule as every other link; invalid → "".
    if (htmlUrl == null || !Guide.isWebUrl(htmlUrl) || !isAllowedReleasePageUrl(htmlUrl)) {
      htmlUrl = "";
    }
    boolean prerelease = optBool(map, "prerelease");
    boolean draft = optBool(map, "draft");

    List<Asset> assets = new ArrayList<>();
    Object rawAssets = map.get("assets");
    if (rawAssets instanceof List) {
      for (Object item : (List<?>) rawAssets) {
        if (!(item instanceof Map)) continue;
        @SuppressWarnings("unchecked")
        Map<String, Object> am = (Map<String, Object>) item;
        String an = optString(am, "name");
        String au = optString(am, "browser_download_url");
        if (an == null || au == null) continue;
        // v1.2.9: every asset URL is checked against isAllowedDownloadUrl (https GitHub release
        // hosts only) when the release is loaded, so a tampered JSON can never select an APK or
        // .sha256 URL on another host/scheme even before the download path re-checks it.
        if (!isAllowedDownloadUrl(au)) continue;
        assets.add(
            new Asset(an, au, optString(am, "digest"), (long) optNumber(am, "size", 0)));
      }
    }

    // v1.3.6 (PadGuard v0.3.0 · NextStop v0.1.27 cross-patch): the update asset is bound to THIS
    // release's version — only PadFont-<version>.apk (and its .apk.sha256) is accepted. Before,
    // any safe PadFont-*.apk asset was taken when the exact name was missing, so a release
    // carrying only an older version's APK could still be offered as this update.
    Asset apk = null;
    String desired = "PadFont-" + version + ".apk";
    for (Asset a : assets) {
      if (a.name.equals(desired) && safeApkName(a.name)) {
        apk = a;
        break;
      }
    }
    Asset sha = null;
    if (apk != null) {
      for (Asset a : assets) {
        if (a.name.equals(apk.name + ".sha256")) {
          sha = a;
          break;
        }
      }
    }
    // v1.3.6 audit: only a SHA-256 digest is accepted here. Before, another algorithm such as
    // "sha512:<128 hex>" had its first 64 hex characters taken as a SHA-256 value, so a perfectly
    // good APK failed verification (or a mismatched digest was compared under the wrong rule).
    // v1.3.8 cross-patch (PadCTS v1.3.9 · PayCal v0.5.4): the API digest now goes through the
    // strict sha256Digest rule — only "sha256:<64 hex>" (any case) or a bare 64-hex value is
    // accepted; another algorithm, a malformed digest or a 65-hex run becomes null.
    String digestSha = apk == null ? null : sha256Digest(apk.digest);
    return new Release(
        tag,
        version,
        name == null ? tag : name,
        body == null ? "" : body,
        htmlUrl == null ? "" : htmlUrl,
        prerelease,
        draft,
        apk == null ? null : apk.name,
        apk == null ? null : apk.url,
        apk == null ? 0 : apk.size,
        sha == null ? null : sha.name,
        sha == null ? null : sha.url,
        digestSha);
  }

  /**
   * v1.3.8 cross-patch (PadCTS v1.3.9 · PayCal v0.5.4): strict SHA-256 digest parsing for the
   * GitHub API {@code digest} field. Only {@code sha256:<64 hex>} (case-insensitive prefix) or a
   * bare 64-hex value is accepted and returned lower-cased; another algorithm ({@code
   * sha512:<128 hex>}, {@code md5:<32 hex>} or {@code md5:<64 hex>}), a malformed value or a
   * 65-hex run returns null. Before, the digest was cut after the first colon and scanned for any
   * 64-hex token, so {@code sha256:garbage<64 hex>} was accepted.
   */
  public static String sha256Digest(String digest) {
    if (digest == null) return null;
    String d = digest.trim();
    if (d.isEmpty() || d.length() > 128) return null;
    int colon = d.indexOf(':');
    if (colon >= 0) {
      if (!"sha256".equalsIgnoreCase(d.substring(0, colon).trim())) return null;
      d = d.substring(colon + 1).trim();
    }
    return isSha256Hex(d) ? d.toLowerCase(Locale.ROOT) : null;
  }

  /**
   * v1.3.8 audit: strict line parser for the downloaded {@code .sha256} asset text. Each non-empty
   * line must start with a 64-hex digest followed by end, whitespace or '*' (the usual
   * "<hex>  <file>" form); CR/LF/U+2028/U+2029 line breaks and stray BOMs are handled. A line
   * that embeds another 64-hex run (for example a digest inside a file name), two conflicting
   * digests, a 65-hex line or any malformed hash line rejects the whole file (null). Before, the
   * first standalone 64-hex token anywhere in the text was taken, so a crafted line could select
   * a different digest than the one the file is about, and two conflicting digests were not
   * refused.
   */
  public static String parseSha256File(String content) {
    String digest = parseSha256Asset(content).digest;
    return digest == null || digest.isEmpty() ? null : digest;
  }

  /**
   * v1.3.16 (SmoothOS v0.5.7 · PadCTS v1.3.18 parity): failure token of a published .sha256 asset
   * whose own content is damaged — distinct from a downloaded file that does not match (SHA-256
   * mismatch) and from the API digest disagreeing with the checksum asset (digest-disagree).
   */
  public static final String SHA_ASSET = "sha-asset";
  /** v1.3.16: the cause codes of a damaged .sha256 asset. */
  public static final String ASSET_LEN65 = "len65";
  public static final String ASSET_NAME = "name";
  public static final String ASSET_TWO = "two";
  public static final String ASSET_EMPTY = "empty";
  public static final String ASSET_FORMAT = "format";

  /**
   * v1.3.16 (SmoothOS v0.5.7 · PadCTS v1.3.18 parity): what {@link #parseSha256Asset(String)}
   * found — the strict lower-case 64-hex digest when the file is valid (otherwise null) and an
   * empty cause on success or one of {@link #ASSET_LEN65}·{@link #ASSET_NAME}·{@link #ASSET_TWO}·
   * {@link #ASSET_EMPTY}·{@link #ASSET_FORMAT} when it is not.
   */
  public static final class ShaAsset {
    public final String digest;
    public final String cause;

    ShaAsset(String digest, String cause) {
      this.digest = digest == null || digest.isEmpty() ? null : digest;
      this.cause = cause == null ? "" : cause;
    }

    public boolean ok() {
      return digest != null && cause.isEmpty();
    }
  }

  /**
   * v1.3.16: the same strict line parser as v1.3.8 ({@link #parseSha256File(String)}) and the
   * reason a damaged asset was refused: every non-empty line must start with a 64-hex digest
   * followed by the end of the line or one of space, tab, '*'. The cause is chosen in a fixed
   * order — a 65+-hex run (len65), a digest inside a file name or elsewhere in a line (name), two
   * different valid digests on separate lines (two), an empty/blank file (empty), otherwise
   * another bad line (format). A valid file ignores plain lines without any digest, as before.
   */
  public static ShaAsset parseSha256Asset(String text) {
    if (text == null || text.isEmpty()) return new ShaAsset(null, ASSET_EMPTY);
    String body = text.replace("\uFEFF", "");
    String normalized =
        body.replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace('\u2028', '\n')
            .replace('\u2029', '\n');
    String found = null;
    boolean any = false;
    boolean bad = false;
    boolean len65 = false;
    boolean name = false;
    boolean two = false;
    boolean format = false;
    for (String raw : normalized.split("\n", -1)) {
      String line = raw.trim();
      if (line.isEmpty()) continue;
      any = true;
      boolean startsHex64 = line.length() >= 64 && isSha256Hex(line.substring(0, 64));
      boolean validLine =
          startsHex64
              && (line.length() == 64
                  || line.charAt(64) == ' '
                  || line.charAt(64) == '\t'
                  || line.charAt(64) == '*');
      if (!validLine) {
        if (startsHex64) {
          bad = true;
          if (isHexDigit(line.charAt(64))) len65 = true;
          else format = true;
        } else if (containsSha256HexRun(line)) {
          bad = true;
          if (containsHexRun(line, 65)) len65 = true;
          else name = true;
        }
        continue;
      }
      String rest = line.length() > 64 ? line.substring(65) : "";
      if (containsSha256HexRun(rest)) {
        bad = true;
        if (containsHexRun(rest, 65)) len65 = true;
        else name = true;
        continue;
      }
      String hex = line.substring(0, 64).toLowerCase(Locale.ROOT);
      if (found != null && !found.equals(hex)) {
        two = true;
        bad = true;
      } else if (found == null) {
        found = hex;
      }
    }
    if (!any) return new ShaAsset(null, ASSET_EMPTY);
    if (!bad && found != null) return new ShaAsset(found, "");
    String cause =
        len65 ? ASSET_LEN65
            : name ? ASSET_NAME
                : two ? ASSET_TWO : format ? ASSET_FORMAT : ASSET_FORMAT;
    return new ShaAsset(null, cause);
  }

  /** v1.3.16: true for one hexadecimal character (0-9, a-f, A-F). */
  private static boolean isHexDigit(char c) {
    return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
  }

  /** True when a run of 64 consecutive hex characters appears anywhere in {@code s}. */
  private static boolean containsSha256HexRun(String s) {
    return containsHexRun(s, 64);
  }

  /** v1.3.16: true when a run of at least {@code min} consecutive hex characters appears in {@code s}. */
  private static boolean containsHexRun(String s, int min) {
    if (s == null || s.length() < min) return false;
    int run = 0;
    for (int i = 0; i < s.length(); i++) {
      run = isHexDigit(s.charAt(i)) ? run + 1 : 0;
      if (run >= min) return true;
    }
    return false;
  }

  /**
   * v1.3.8: reconciles the two independent SHA-256 sources — the API asset {@code digest} (64-hex
   * or null) and the text of the release's {@code .sha256} asset — into the digest to verify
   * against. Returns null when neither source has a usable digest OR when both are present and
   * disagree, so a swapped asset can never pass (the caller refuses the update).
   */
  public static String reconcileSha(String apiDigestHex, String shaFileText) {
    String fromApi = isSha256Hex(apiDigestHex) ? apiDigestHex.toLowerCase(Locale.ROOT) : null;
    String fromFile = parseSha256File(shaFileText);
    if (fromApi != null && fromFile != null) {
      return fromApi.equals(fromFile) ? fromApi : null;
    }
    return fromApi != null ? fromApi : fromFile;
  }

  /**
   * v1.2.5 strict form: a run of 64 hex characters that is part of a longer hex run (65+ chars)
   * is not a SHA-256. The old scanner returned the first 64 characters of such a run as if it
   * were a valid hash.
   */
  private static boolean isHex(char ch) {
    return (ch >= '0' && ch <= '9') || (ch >= 'a' && ch <= 'f') || (ch >= 'A' && ch <= 'F');
  }

  /**
   * Summarises a release body for the popup: at most {@code maxLines} non-empty lines, with
   * markdown heading markers and code fences stripped and very long lines shortened.
   */
  public static String summarizeNotes(String body, int maxLines) {
    if (body == null || maxLines <= 0) return "";
    return buildNotes(body, maxLines, 0);
  }

  /**
   * v1.3.2: true when the cleaned release notes are longer than the collapsed summary, so the
   * update card offers the 접기/펼치기 control. Short notes never show a toggle.
   */
  public static boolean notesCollapsible(String body) {
    String full = notesFull(body);
    return !full.isEmpty() && full.length() > NOTES_SUMMARY_CHARS;
  }

  /**
   * v1.3.2: the expanded release notes for the update card — the same cleaned, markdown-stripped
   * multi-line text as the popup, capped at {@link #NOTES_FULL_MAX_CHARS} (surrogate-safe).
   */
  public static String notesFull(String body) {
    return buildNotes(body, Integer.MAX_VALUE, NOTES_FULL_MAX_CHARS);
  }

  /**
   * Shared release-note builder: cleaned non-empty lines (markdown headings and code fences
   * stripped), at most {@code maxLines} lines and, when {@code maxChars > 0}, a surrogate-safe
   * total length cap with a trailing ellipsis.
   *
   * <p>v1.3.3 audit: the 6-line summary ({@code maxChars == 0}) still shortens a very long line
   * to 140 characters, but the expanded notes ({@code maxChars = NOTES_FULL_MAX_CHARS}) keep
   * their long lines — before, every line of the "full" notes was also cut at 140 characters, so
   * expanding a release note full of long bullets still hid most of its text. Once the total cap
   * is exceeded the loop stops, so a huge body costs O(maxChars) instead of building the whole
   * text first. The heading '#' run is stripped with a single index scan: the old repeated
   * {@code substring(1).trim()} was quadratic on a hostile release note of many '#'.
   */
  private static String buildNotes(String body, int maxLines, int maxChars) {
    if (body == null || maxLines <= 0) return "";
    String[] lines = body.replace("\r\n", "\n").replace('\r', '\n').split("\n");
    StringBuilder sb = new StringBuilder();
    int used = 0;
    boolean inCode = false;
    final int lineCap = maxChars > 0 ? maxChars : 140;
    for (String raw : lines) {
      // v1.2.8: release notes come from the GitHub API — sanitize control / format characters
      // before a line can reach the popup.
      String line = raw == null ? "" : Diagnostics.clean(raw);
      if (line.startsWith("```")) {
        inCode = !inCode;
        continue;
      }
      if (inCode) continue;
      if (line.isEmpty() || line.equals("---") || line.startsWith("<!--")) continue;
      // v1.3.3 (PadCTS v1.3.4 / SmoothOS v0.4.3 cross-patch): one scan strips the leading '#'
      // run (and any spaces between the markers), same result as the old loop in linear time.
      if (line.startsWith("#")) {
        int i = 0;
        int n = line.length();
        while (i < n && (line.charAt(i) == '#' || line.charAt(i) == ' ')) i++;
        line = line.substring(i);
      }
      if (line.isEmpty()) continue;
      if (line.length() > lineCap) {
        int end = lineCap - 1;
        if (Character.isHighSurrogate(line.charAt(end - 1))) end--;
        line = line.substring(0, end) + "…";
      }
      if (sb.length() > 0) sb.append('\n');
      sb.append(line);
      used++;
      if (used >= maxLines) break;
      // v1.3.3: stop once the total cap is already exceeded — the tail is cut below anyway.
      if (maxChars > 0 && sb.length() > maxChars) break;
    }
    String out = sb.toString();
    if (maxChars > 0 && out.length() > maxChars) {
      int end = Math.max(0, maxChars - 1);
      if (end > 0 && Character.isHighSurrogate(out.charAt(end - 1))) end--;
      out = out.substring(0, end).trim();
      if (!out.endsWith("\u2026")) out = out + "\u2026";
    }
    return out;
  }

  // ---------------------------------------------------------------- versions

  /** Removes surrounding whitespace and a single leading "v"/"V". */
  public static String normalizeVersion(String value) {
    if (value == null) return "";
    String t = value.trim();
    if ((t.startsWith("v") || t.startsWith("V")) && t.length() > 1
        && Character.isDigit(t.charAt(1))) {
      t = t.substring(1);
    }
    return t;
  }

  /**
   * Compares two version strings ("v1.0.0", "1.0.1", "1.0.0-beta.1"). Returns a negative number
   * when {@code a} is older, 0 when equal and a positive number when {@code a} is newer.
   * Missing numeric parts count as 0; a pre-release suffix sorts before the plain release.
   */
  public static int compareVersions(String a, String b) {
    String na = normalizeVersion(a);
    String nb = normalizeVersion(b);
    String acore = na;
    String apre = "";
    int ad = na.indexOf('-');
    if (ad >= 0) {
      acore = na.substring(0, ad);
      apre = na.substring(ad + 1);
    }
    String bcore = nb;
    String bpre = "";
    int bd = nb.indexOf('-');
    if (bd >= 0) {
      bcore = nb.substring(0, bd);
      bpre = nb.substring(bd + 1);
    }
    String[] as = acore.split("\\.");
    String[] bs = bcore.split("\\.");
    int len = Math.max(as.length, bs.length);
    for (int i = 0; i < len; i++) {
      long an = i < as.length ? parseLongOrZero(as[i]) : 0;
      long bn = i < bs.length ? parseLongOrZero(bs[i]) : 0;
      if (an != bn) return an < bn ? -1 : 1;
    }
    boolean aPre = !apre.isEmpty();
    boolean bPre = !bpre.isEmpty();
    if (aPre != bPre) return aPre ? -1 : 1;
    if (!aPre) return 0;
    return apre.compareToIgnoreCase(bpre);
  }

  private static long parseLongOrZero(String s) {
    if (s == null) return 0;
    int i = 0;
    while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
    if (i == 0) return 0;
    try {
      return Long.parseLong(s.substring(0, i));
    } catch (NumberFormatException e) {
      return Long.MAX_VALUE;
    }
  }

  /** True when {@code latestTag} (e.g. "v1.0.1") is newer than {@code currentVersion} ("1.0.0"). */
  public static boolean isNewer(String currentVersion, String latestTag) {
    return compareVersions(latestTag, currentVersion) > 0;
  }

  // ---------------------------------------------------------------- SHA-256

  public static String sha256Hex(byte[] data) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] d = md.digest(data);
      StringBuilder sb = new StringBuilder(d.length * 2);
      for (byte x : d) sb.append(String.format(Locale.ROOT, "%02x", x & 0xff));
      return sb.toString();
    } catch (Exception e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }

  public static String sha256Hex(File file) throws IOException {
    // v1.3.16 audit (SmoothOS v0.5.7 · PadCTS v1.3.18 parity): never hash through a symbolic
    // link, directory or special file — only a regular file opened with NOFOLLOW_LINKS.
    if (file == null || isSymlink(file) || !isRegularNoFollow(file)) {
      throw new IOException("not a regular file");
    }
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      try (InputStream in =
          java.nio.file.Files.newInputStream(
              file.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        if (!isRegularNoFollow(file)) throw new IOException("not a regular file");
        byte[] buf = new byte[64 * 1024];
        int n;
        while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
      }
      byte[] d = md.digest();
      StringBuilder sb = new StringBuilder(d.length * 2);
      for (byte x : d) sb.append(String.format(Locale.ROOT, "%02x", x & 0xff));
      return sb.toString();
    } catch (IOException e) {
      throw e;
    } catch (Exception e) {
      throw new IOException("SHA-256 unavailable", e);
    }
  }

  /**
   * v1.3.16 (PayCal v0.6.3 · SmoothOS v0.5.7 parity): caches a waiting APK's SHA-256 digest keyed
   * by path · byte size · last-modified millis, so re-rendering the update card or returning from
   * the install-permission screen does not hash the whole file again. A symbolic link, directory
   * or special file is never followed, hashed or cached; an unreadable file is not cached either
   * so a transient failure is retried next time.
   */
  public static final class DigestCache {
    private String key = "";
    private String digest = "";
    /** How many times the remembered digest was reused without hashing. */
    public int hits;
    /** How many times the file was actually hashed. */
    public int misses;

    public synchronized String digest(File file) {
      if (file == null || isSymlink(file) || !isRegularNoFollow(file)) {
        key = "";
        digest = "";
        return "";
      }
      String k = file.getAbsolutePath() + "|" + file.length() + "|" + file.lastModified();
      if (k.equals(key)) {
        hits++;
        return digest;
      }
      misses++;
      String hex;
      try {
        hex = sha256Hex(file);
      } catch (IOException e) {
        key = "";
        digest = "";
        return "";
      }
      if (!isSha256Hex(hex)) {
        key = "";
        digest = "";
        return "";
      }
      key = k;
      digest = hex.toLowerCase(Locale.ROOT);
      return digest;
    }

    /** Forgets the remembered digest (after a new download, [파일 지우기] or an installed update). */
    public synchronized void clear() {
      key = "";
      digest = "";
    }
  }

  /**
   * v1.3.17 (PadCTS v1.3.19 · PayCal v0.6.3 parity): caches the waiting APK's short signing-key
   * fingerprint and signer match state ({@link #SIGNER_UNKNOWN} · {@link #SIGNER_MATCH} ·
   * {@link #SIGNER_MISMATCH}) keyed by path · byte size · last-modified millis. Re-rendering the
   * card, returning from the install-permission screen or reopening the success detail reuses
   * the remembered result instead of reading the archive through PackageManager again. A symbolic
   * link, directory or special file is never cached (and clears the remembered entry), and a
   * fingerprint that is not the 8…6 hex shape is stored as "". {@link #hits} counts reused
   * results, {@link #misses} counts fresh stores.
   */
  public static final class SignerCache {
    private String key = "";
    private String fingerprint = "";
    private int state = SIGNER_UNKNOWN;
    /** How many times the remembered fingerprint/state was reused without reading the archive. */
    public int hits;
    /** How many times a freshly read fingerprint/state was stored. */
    public int misses;

    /**
     * True when the remembered fingerprint/state still describe this file. A different file
     * (another path, size or modified time) and an invalid path (null, link, directory, missing,
     * zero bytes) clear the remembered entry and return false — a false answer never leaves an
     * old fingerprint readable through {@link #fingerprint()}.
     */
    public synchronized boolean matches(File file) {
      String k = cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        fingerprint = "";
        state = SIGNER_UNKNOWN;
        return false;
      }
      if (k.equals(key)) {
        hits++;
        return true;
      }
      key = "";
      fingerprint = "";
      state = SIGNER_UNKNOWN;
      return false;
    }

    /** The remembered short fingerprint (8…6 hex) — "" when none matches the current file. */
    public synchronized String fingerprint() {
      return fingerprint;
    }

    /** The remembered signer state ({@link #SIGNER_UNKNOWN} · {@link #SIGNER_MATCH} · {@link #SIGNER_MISMATCH}). */
    public synchronized int state() {
      return state;
    }

    /**
     * Stores a freshly read fingerprint and signer state for {@code file}. A bad state becomes
     * {@link #SIGNER_UNKNOWN}; a fingerprint that is not the 8…6 hex shape becomes "". An invalid
     * file clears the cache instead of storing anything.
     */
    public synchronized void store(File file, String fp, int signerState) {
      String k = cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        fingerprint = "";
        state = SIGNER_UNKNOWN;
        return;
      }
      misses++;
      key = k;
      fingerprint = isShortFingerprint(fp) ? fp.trim().toLowerCase(Locale.ROOT) : "";
      state =
          signerState == SIGNER_MATCH || signerState == SIGNER_MISMATCH
              ? signerState
              : SIGNER_UNKNOWN;
    }

    /** Drops the remembered result (no waiting APK, after [파일 지우기], a new download or install). */
    public synchronized void clear() {
      key = "";
      fingerprint = "";
      state = SIGNER_UNKNOWN;
    }

    /** Cache key — path · size · modified time; "" for links, directories, special or missing files. */
    static String cacheKey(File file) {
      if (file == null) return "";
      try {
        if (isSymlink(file) || !isRegularNoFollow(file)) return "";
        long len = file.length();
        long mtime = file.lastModified();
        if (len <= 0L || len > MAX_APK_BYTES || mtime <= 0L) return "";
        return file.getAbsolutePath() + "|" + len + "|" + mtime;
      } catch (RuntimeException e) {
        return "";
      }
    }
  }

  /**
   * v1.3.18: manifest metadata read from the waiting APK archive — version name, version code,
   * minSdk and byte size. Fields the platform could not parse stay 0 / "" instead of being
   * guessed (same values v1.3.3's MainActivity.PendingMeta held).
   */
  public static final class PendingMeta {
    public final int minSdk;
    public final long versionCode;
    public final String versionName;
    public final long sizeBytes;

    public PendingMeta(int minSdk, long versionCode, String versionName, long sizeBytes) {
      this.minSdk = Math.max(0, minSdk);
      this.versionCode = Math.max(0L, versionCode);
      String v = versionName == null ? "" : versionName.trim();
      this.versionName = v;
      this.sizeBytes = Math.max(0L, sizeBytes);
    }
  }

  /**
   * v1.3.18 (v1.3.17 SignerCache parity): caches the waiting APK's manifest metadata
   * ({@link PendingMeta}) keyed by path · byte size · last-modified millis so a card re-render,
   * the install-permission return or the update popup reuses the remembered version · minSdk ·
   * size instead of parsing the archive through PackageManager again. A symbolic link, directory
   * or special file is never cached (and clears the remembered entry); a changed file misses at
   * once. {@link #hits} counts reused results, {@link #misses} counts fresh stores.
   */
  public static final class PendingMetaCache {
    private String key = "";
    private PendingMeta meta;
    /** How many times the remembered metadata was reused without reading the archive. */
    public int hits;
    /** How many times freshly read metadata was stored. */
    public int misses;

    /**
     * True when the remembered metadata still describes this file. A different file (another path,
     * size or modified time) and an invalid path (null, link, directory, missing, zero bytes) clear
     * the remembered entry and return false — a false answer never leaves old metadata readable
     * through {@link #meta()}.
     */
    public synchronized boolean matches(File file) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        meta = null;
        return false;
      }
      if (k.equals(key)) {
        hits++;
        return true;
      }
      key = "";
      meta = null;
      return false;
    }

    /** The remembered metadata — null when none matches the current file. */
    public synchronized PendingMeta meta() {
      return meta;
    }

    /**
     * Stores freshly read metadata for {@code file}. A null value or an invalid file (null, link,
     * directory, missing, zero bytes) clears the cache instead of storing anything.
     */
    public synchronized void store(File file, PendingMeta value) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty() || value == null) {
        key = "";
        meta = null;
        return;
      }
      misses++;
      key = k;
      meta = value;
    }

    /** Drops the remembered metadata (no waiting APK, after [파일 지우기], a new download or install). */
    public synchronized void clear() {
      key = "";
      meta = null;
    }
  }

  /**
   * v1.3.19: install-compatibility fields read from the waiting APK archive in the same single
   * {@code PackageManager.getPackageArchiveInfo} read that yields the short signing key and the
   * manifest metadata — package name, canonical signing-certificate fingerprints (signing history
   * included) and version code. Fields the platform could not parse stay "" / 0 and never block
   * the install ({@link InstallCheck}); MainActivity.installCompatibility no longer reads the
   * archive a second time.
   */
  public static final class InstallArchive {
    public final String packageName;
    public final String signers;
    public final long versionCode;

    public InstallArchive(String packageName, String signers, long versionCode) {
      String p = packageName == null ? "" : packageName.trim();
      this.packageName = p.length() > 255 ? p.substring(0, 255) : p;
      this.signers = signers == null ? "" : signers.trim().toLowerCase(Locale.ROOT);
      this.versionCode = Math.max(0L, versionCode);
    }
  }

  /**
   * v1.3.19 (v1.3.17 SignerCache · v1.3.18 PendingMetaCache parity): caches the waiting APK's
   * install-compatibility fields ({@link InstallArchive}) keyed by path · byte size · last-modified
   * millis so the pre-install check reuses the archive read the card already did instead of
   * calling {@code getPackageArchiveInfo} again. A symbolic link, directory or special file is
   * never cached (and clears the remembered entry); a changed file misses at once. {@link #hits}
   * counts reused results, {@link #misses} counts fresh stores.
   */
  public static final class InstallArchiveCache {
    private String key = "";
    private InstallArchive value;
    /** How many times the remembered install fields were reused without reading the archive. */
    public int hits;
    /** How many times freshly read install fields were stored. */
    public int misses;

    /**
     * True when the remembered install fields still describe this file. A different file (another
     * path, size or modified time) and an invalid path (null, link, directory, missing, zero
     * bytes) clear the remembered entry and return false — a false answer never leaves old fields
     * readable through {@link #value()}.
     */
    public synchronized boolean matches(File file) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        value = null;
        return false;
      }
      if (k.equals(key)) {
        hits++;
        return true;
      }
      key = "";
      value = null;
      return false;
    }

    /** The remembered install fields — null when none matches the current file. */
    public synchronized InstallArchive value() {
      return value;
    }

    /**
     * Stores freshly read install fields for {@code file}. A null value or an invalid file (null,
     * link, directory, missing, zero bytes) clears the cache instead of storing anything.
     */
    public synchronized void store(File file, InstallArchive v) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty() || v == null) {
        key = "";
        value = null;
        return;
      }
      misses++;
      key = k;
      value = v;
    }

    /** Drops the remembered install fields (no waiting APK, after [파일 지우기], a new download or install). */
    public synchronized void clear() {
      key = "";
      value = null;
    }
  }

  /** True only when the file exists and its SHA-256 equals {@code expectedHex}. */
  public static boolean verifySha256(File file, String expectedHex) {
    if (file == null || !file.isFile() || expectedHex == null) return false;
    String want = parseSha256File(expectedHex);
    if (want == null) return false;
    try {
      return want.equals(sha256Hex(file));
    } catch (IOException e) {
      return false;
    }
  }

  // ---------------------------------------------------------------- update cache hygiene

  public static final String APK_PREFIX = "PadFont-";
  public static final String APK_SUFFIX = ".apk";

  /**
   * v1.3.23 (NextStop v0.1.42 · PadGuard v0.3.15 parity): a {@code .part} file younger than six
   * hours may belong to a download that is still running, so {@link UpdateStorage} leaves it alone
   * — the same rule the stale-file cleanup uses.
   */
  public static final long STALE_PART_AGE_MS = 6L * 60L * 60L * 1000L;

  /** Column names of {@link android.provider.OpenableColumns} used by UpdateFileProvider.query(). */
  public static final String COLUMN_DISPLAY_NAME = "_display_name";

  public static final String COLUMN_SIZE = "_size";

  /**
   * Sanitizes the projection a ContentResolver caller passed to UpdateFileProvider.query()
   * (v1.1.5). Unknown columns (for example {@code _data}) are kept so the caller sees the column
   * with a null value, but a null or blank column name is dropped: MatrixCursor would otherwise
   * be built with a null column name, which crashes callers that scan the cursor with
   * columnName.equals(...). A null projection or one with no usable name falls back to
   * [_display_name, _size], the two columns AndroidX FileProvider reports. Always a fresh copy.
   */
  public static String[] sanitizeProjection(String[] projection) {
    String[] defaults = {COLUMN_DISPLAY_NAME, COLUMN_SIZE};
    if (projection == null) return defaults;
    String[] out = new String[projection.length];
    int n = 0;
    for (String col : projection) {
      if (col == null || col.trim().isEmpty()) continue;
      out[n++] = col;
    }
    if (n == 0) return defaults;
    return n == out.length ? out : java.util.Arrays.copyOf(out, n);
  }

  /**
   * Deletes older downloaded update APKs ({@code PadFont-*.apk}) and stale {@code *.part} files
   * from {@code dir}, keeping {@code keepName} (the verified APK that is being installed now; pass
   * null to clear the whole download cache once the update is installed). Returns how many files
   * were removed. v1.1.5: PadFont never pruned cache/updates, so every in-app update left the
   * previous ~0.5 MB APK behind for good (PadCTS already cleaned up on commit).
   */
  public static int pruneUpdateDownloads(File dir, String keepName) {
    if (dir == null || !dir.isDirectory()) return 0;
    File[] files = dir.listFiles();
    if (files == null) return 0;
    int deleted = 0;
    for (File f : files) {
      if (f == null || !f.isFile()) continue;
      String n = f.getName();
      if (keepName != null && n.equals(keepName)) continue;
      boolean oldApk = n.startsWith(APK_PREFIX) && n.endsWith(APK_SUFFIX);
      boolean part = n.endsWith(".part");
      if ((oldApk || part) && f.delete()) deleted++;
    }
    return deleted;
  }

  /**
   * v1.3.23 (NextStop v0.1.42 · PadGuard v0.3.15 parity): byte size of a regular file without
   * following symbolic links — 0 for a link, directory, special file, missing file or error.
   */
  public static long regularFileSizeNoFollow(File f) {
    try {
      if (f == null || isSymlink(f) || !isRegularNoFollow(f)) return 0L;
      Object size =
          java.nio.file.Files.getAttribute(
              f.toPath(), "size", java.nio.file.LinkOption.NOFOLLOW_LINKS);
      return size instanceof Number ? Math.max(0L, ((Number) size).longValue()) : 0L;
    } catch (java.io.IOException | RuntimeException e) {
      return 0L;
    }
  }

  /**
   * v1.3.15: true when {@code f} is a symbolic link — a waiting update file that is a link is
   * never followed (the link itself is removed, its target is left alone).
   */
  public static boolean isSymlink(File f) {
    try {
      return f != null && java.nio.file.Files.isSymbolicLink(f.toPath());
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** True when {@code f} is a regular file without following symbolic links. */
  static boolean isRegularNoFollow(File f) {
    try {
      return f != null
          && java.nio.file.Files.isRegularFile(f.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS);
    } catch (RuntimeException e) {
      return false;
    }
  }

  /**
   * v1.3.15 (PayCal v0.6.1 · PadCTS v1.3.17 parity): [파일 지우기] for the waiting update file.
   * A symbolic link is deleted as the link only (its target is never followed), a regular file
   * is deleted, and a real directory or special entry is left untouched (false). A missing file
   * or an unsafe name counts as gone (true) — only the pending preference needs clearing. Never
   * throws.
   */
  public static boolean deletePendingUpdateFile(File dir, String name) {
    if (dir == null) return false;
    if (!safeApkName(name)) return true;
    File f = new File(dir, name);
    try {
      if (isSymlink(f)) return f.delete();
      if (isRegularNoFollow(f)) return f.delete();
      if (f.exists()) return false; // a real directory or special file is never removed
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  // ---------------------------------------------------------------- minimal JSON

  /** v1.3.5: package-private JSON reader for the pure-Java {@link UpdateHistory} (null on error). */
  static Object parseJsonDocument(String json) {
    try {
      return parseJson(json);
    } catch (IOException | RuntimeException e) {
      return null;
    }
  }

  private static Object parseJson(String json) throws IOException {
    if (json == null) throw new IOException("empty JSON");
    Parser p = new Parser(json);
    Object v = p.value();
    p.ws();
    if (!p.eof()) throw new IOException("trailing data in JSON at " + p.pos);
    return v;
  }

  private static String optString(Map<String, Object> m, String key) throws IOException {
    Object v = m.get(key);
    if (v == null) return null;
    if (!(v instanceof String)) throw new IOException("field " + key + " is not a string");
    return (String) v;
  }

  private static boolean optBool(Map<String, Object> m, String key) throws IOException {
    Object v = m.get(key);
    if (v == null) return false;
    if (!(v instanceof Boolean)) throw new IOException("field " + key + " is not a boolean");
    return (Boolean) v;
  }

  private static double optNumber(Map<String, Object> m, String key, double fallback)
      throws IOException {
    Object v = m.get(key);
    if (v == null) return fallback;
    if (!(v instanceof Number)) throw new IOException("field " + key + " is not a number");
    return ((Number) v).doubleValue();
  }

  private static final class Parser {
    /**
     * v1.3.6 audit: nesting cap (objects + arrays). A crafted 20k-deep array used to recurse
     * until StackOverflowError, which parseJsonDocument (IOException | RuntimeException) did
     * not catch and which could crash the update card from a stored pref. A real release JSON
     * nests at most 3 levels.
     */
    private static final int MAX_DEPTH = 64;
    private final String s;
    private int pos;
    private int depth;

    Parser(String s) {
      this.s = s;
    }

    boolean eof() {
      return pos >= s.length();
    }

    void ws() {
      while (pos < s.length()) {
        char c = s.charAt(pos);
        if (c == ' ' || c == '\n' || c == '\r' || c == '\t') pos++;
        else break;
      }
    }

    Object value() throws IOException {
      ws();
      if (eof()) throw new IOException("unexpected end of JSON");
      if (++depth > MAX_DEPTH) throw new IOException("JSON nesting too deep");
      try {
        char c = s.charAt(pos);
        switch (c) {
          case '{':
            return object();
          case '[':
            return array();
          case '"':
            return string();
          case 't':
            expect("true");
            return Boolean.TRUE;
          case 'f':
            expect("false");
            return Boolean.FALSE;
          case 'n':
            expect("null");
            return null;
          default:
            if (c == '-' || (c >= '0' && c <= '9')) return number();
            throw new IOException("unexpected character '" + c + "' at " + pos);
        }
      } finally {
        depth--;
      }
    }

    private Map<String, Object> object() throws IOException {
      Map<String, Object> m = new LinkedHashMap<>();
      pos++; // {
      ws();
      if (!eof() && s.charAt(pos) == '}') {
        pos++;
        return m;
      }
      while (true) {
        ws();
        if (eof() || s.charAt(pos) != '"') throw new IOException("object key expected at " + pos);
        String k = string();
        ws();
        if (eof() || s.charAt(pos) != ':') throw new IOException("':' expected at " + pos);
        pos++;
        m.put(k, value());
        ws();
        if (eof()) throw new IOException("unterminated object");
        char c = s.charAt(pos);
        if (c == ',') {
          pos++;
          continue;
        }
        if (c == '}') {
          pos++;
          return m;
        }
        throw new IOException("',' or '}' expected at " + pos);
      }
    }

    private List<Object> array() throws IOException {
      List<Object> l = new ArrayList<>();
      pos++; // [
      ws();
      if (!eof() && s.charAt(pos) == ']') {
        pos++;
        return l;
      }
      while (true) {
        l.add(value());
        ws();
        if (eof()) throw new IOException("unterminated array");
        char c = s.charAt(pos);
        if (c == ',') {
          pos++;
          continue;
        }
        if (c == ']') {
          pos++;
          return l;
        }
        throw new IOException("',' or ']' expected at " + pos);
      }
    }

    private String string() throws IOException {
      pos++; // opening quote
      StringBuilder sb = new StringBuilder();
      while (pos < s.length()) {
        char c = s.charAt(pos++);
        if (c == '"') return sb.toString();
        if (c == '\\') {
          if (eof()) throw new IOException("unterminated escape");
          char e = s.charAt(pos++);
          switch (e) {
            case '"':
            case '\\':
            case '/':
              sb.append(e);
              break;
            case 'b':
              sb.append('\b');
              break;
            case 'f':
              sb.append('\f');
              break;
            case 'n':
              sb.append('\n');
              break;
            case 'r':
              sb.append('\r');
              break;
            case 't':
              sb.append('\t');
              break;
            case 'u':
              if (pos + 4 > s.length()) throw new IOException("bad unicode escape");
              String hex = s.substring(pos, pos + 4);
              try {
                sb.append((char) Integer.parseInt(hex, 16));
              } catch (NumberFormatException ex) {
                throw new IOException("bad unicode escape \\u" + hex);
              }
              pos += 4;
              break;
            default:
              throw new IOException("bad escape \\" + e);
          }
        } else if (c < 0x20) {
          // RFC 8259: unescaped control characters (raw newline, tab, NUL…) are not valid JSON.
          throw new IOException("unescaped control character in string at " + (pos - 1));
        } else {
          sb.append(c);
        }
      }
      throw new IOException("unterminated string");
    }

    private Object number() throws IOException {
      int start = pos;
      if (!eof() && s.charAt(pos) == '-') pos++;
      if (eof()) throw new IOException("bad number at " + start);
      char c = s.charAt(pos);
      if (c == '0') {
        pos++;
        if (!eof() && s.charAt(pos) >= '0' && s.charAt(pos) <= '9') {
          throw new IOException("leading zero in number at " + start);
        }
      } else if (c >= '1' && c <= '9') {
        while (!eof() && s.charAt(pos) >= '0' && s.charAt(pos) <= '9') pos++;
      } else {
        throw new IOException("bad number at " + start);
      }
      boolean integral = true;
      if (!eof() && s.charAt(pos) == '.') {
        integral = false;
        pos++;
        if (eof() || s.charAt(pos) < '0' || s.charAt(pos) > '9') {
          throw new IOException("bad fraction in number at " + start);
        }
        while (!eof() && s.charAt(pos) >= '0' && s.charAt(pos) <= '9') pos++;
      }
      if (!eof() && (s.charAt(pos) == 'e' || s.charAt(pos) == 'E')) {
        integral = false;
        pos++;
        if (!eof() && (s.charAt(pos) == '+' || s.charAt(pos) == '-')) pos++;
        if (eof() || s.charAt(pos) < '0' || s.charAt(pos) > '9') {
          throw new IOException("bad exponent in number at " + start);
        }
        while (!eof() && s.charAt(pos) >= '0' && s.charAt(pos) <= '9') pos++;
      }
      String token = s.substring(start, pos);
      // v1.3.15 (PadGuard v0.3.8 parity): a plain integer literal becomes a Long so callers can
      // tell it apart from a fractional / exponent literal (1e3, 1.9), which stays a Double.
      if (integral) {
        try {
          return Long.valueOf(Long.parseLong(token));
        } catch (NumberFormatException ignored) {
          // falls through to the Double parse (huge integer literal)
        }
      }
      try {
        double d = Double.parseDouble(token);
        if (Double.isInfinite(d) || Double.isNaN(d)) {
          throw new IOException("number out of range at " + start);
        }
        return Double.valueOf(d);
      } catch (NumberFormatException e) {
        throw new IOException("bad number at " + start);
      }
    }

    private void expect(String word) throws IOException {
      if (!s.startsWith(word, pos)) throw new IOException("expected " + word + " at " + pos);
      pos += word.length();
    }
  }
}
