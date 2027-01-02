// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Desktop JVM tests for PadFont v1.1.1's updater core (AppUpdater), pre-install compatibility
 * rules (InstallCheck) and the manifest permission contract: semver comparison, GitHub
 * latest-release JSON parsing (fixture), the 403 rate-limit fallback to the github.com release
 * redirect, SHA-256 parsing and verification, 6-line release-note summary, signing-key
 * mismatch/downgrade detection, and the "exactly two permissions" rule.
 */
public final class AppUpdaterTest {
  private static int checks = 0;

  public static void main(String[] args) throws Exception {
    // ---- 1. API constants ----
    check("WaraGe/PadFont".equals(AppUpdater.REPO), "repo is WaraGe/PadFont");
    check(
        "https://api.github.com/repos/WaraGe/PadFont/releases/latest"
            .equals(AppUpdater.RELEASES_LATEST_API),
        "latest release API URL");
    check("PadFont/2.0.2".equals(AppUpdater.USER_AGENT), "User-Agent is PadFont/2.0.2");
    // v1.1.9: only a manual check / check-then-install shows the busy state (busy line +
    // disabled update buttons); the silent daily auto check must not touch the UI state.
    check(!AppUpdater.checkShowsBusy(false, false),
        "silent daily auto check (manual=false, installAfter=false) does not show the busy state");
    check(AppUpdater.checkShowsBusy(true, false), "manual [check now] shows the busy state");
    check(AppUpdater.checkShowsBusy(true, true), "check-then-install shows the busy state");
    check(AppUpdater.checkShowsBusy(false, true), "install-after shows the busy state");
    // v1.2: launch popup toggle + same-version snooze + silent automatic failure rules.
    final long dayMs = 24L * 60L * 60L * 1000L;
    final long t0 = 1_800_000_000_000L;
    check(AppUpdater.shouldCheckOnLaunch(true, false, t0 - 1000L, t0, dayMs),
        "launch popup ON checks on every launch (no 24h gate)");
    check(AppUpdater.shouldCheckOnLaunch(true, true, t0, t0, dayMs),
        "launch popup ON ignores the daily interval");
    check(!AppUpdater.shouldCheckOnLaunch(false, false, 0L, t0, dayMs),
        "launch popup OFF and daily auto OFF never checks");
    check(!AppUpdater.shouldCheckOnLaunch(false, true, t0 - 1000L, t0, dayMs)
            && AppUpdater.shouldCheckOnLaunch(false, true, t0 - dayMs, t0, dayMs)
            && AppUpdater.shouldCheckOnLaunch(false, true, 0L, t0, dayMs)
            && AppUpdater.shouldCheckOnLaunch(false, true, t0 + 1L, t0, dayMs),
        "launch popup OFF keeps the daily auto check (first run / 24h / clock rollback)");
    check(AppUpdater.shouldShowUpdateDialog(true, "1.2", "", true, false)
            && !AppUpdater.shouldShowUpdateDialog(true, "1.2", "1.2", true, false)
            && AppUpdater.shouldShowUpdateDialog(true, "1.2", "1.1.9", true, false),
        "launch popup ON: unseen version pops, same-version 'Later' snooze suppresses repeats, a newer release pops again");
    check(!AppUpdater.shouldShowUpdateDialog(true, "1.2", "", false, false)
            && !AppUpdater.shouldShowUpdateDialog(false, "1.2", "", true, false),
        "launch popup OFF or no update available -> no automatic popup");
    check(AppUpdater.shouldShowUpdateDialog(true, "1.2", "1.2", false, true)
            && AppUpdater.shouldShowUpdateDialog(true, "1.2", "", false, true),
        "manual check always reopens the dialog for an available update");
    check(!AppUpdater.shouldShowUpdateDialog(true, " ", "", true, false)
            && !AppUpdater.shouldShowUpdateDialog(true, null, "", true, false),
        "blank latest version never pops automatically");
    check(AppUpdater.silentCheckFailure(false, false)
            && !AppUpdater.silentCheckFailure(true, false)
            && !AppUpdater.silentCheckFailure(true, true)
            && !AppUpdater.silentCheckFailure(false, true),
        "only automatic checks ignore a failure silently (403/offline)");
    check(
        "https://github.com/WaraGe/PadFont/releases/latest".equals(AppUpdater.RELEASES_LATEST_WEB),
        "web latest-release fallback URL");
    check(
        "https://github.com/WaraGe/PadFont/releases/download/".equals(AppUpdater.RELEASES_DOWNLOAD_BASE),
        "download base URL");
    check(
        "v1.1.1".equals(AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/PadFont/releases/tag/v1.1.1")),
        "tag from absolute release location");
    check(
        "v1.1.1".equals(AppUpdater.tagFromReleaseLocation("/WaraGe/PadFont/releases/tag/v1.1.1?x=1#top")),
        "tag from relative location ignores query and fragment");
    check(
        "v2.0.0-beta.1".equals(
            AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/PadFont/releases/tag/v2.0.0-beta.1/")),
        "tag allows +/dot/hyphen and trailing slash");
    check(AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/PadFont") == null,
        "non-tag location -> null");
    check(AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/PadFont/releases/tag/") == null,
        "empty tag -> null");
    check(AppUpdater.tagFromReleaseLocation("https://x/releases/tag/v1%20bad") == null,
        "invalid characters rejected");
    check(AppUpdater.tagFromReleaseLocation(null) == null, "null location -> null");
    check(AppUpdater.TIMEOUT_MS == 8000, "check timeout is 8 seconds");
    check(AppUpdater.MAX_NOTES_LINES == 6, "popup shows at most 6 changelog lines");
    check(AppUpdater.RELEASES_LATEST_API.startsWith("https://"), "API URL is https");

    // ---- 2. Version normalization + semver comparison ----
    check("1.0.0".equals(AppUpdater.normalizeVersion("v1.0.0")), "strip lowercase v");
    check("1.0.0".equals(AppUpdater.normalizeVersion("V1.0.0")), "strip uppercase V");
    check("1.0.0".equals(AppUpdater.normalizeVersion(" 1.0.0 ")), "trim version");
    check(("v" + AppUpdater.normalizeVersion("v1.0.0")).equals("v1.0.0"),
        "normalized version formats with v");
    check(AppUpdater.compareVersions("v1.0.0", "1.0.0") == 0, "v1.0.0 == 1.0.0");
    check(AppUpdater.compareVersions("v1.0.1", "1.0.0") > 0, "1.0.1 > 1.0.0");
    check(AppUpdater.compareVersions("1.0.0", "v1.0.1") < 0, "1.0.0 < 1.0.1");
    check(AppUpdater.compareVersions("v0.2.10", "v0.2.9") > 0, "numeric compare: 0.2.10 > 0.2.9");
    check(AppUpdater.compareVersions("v1.0.0", "v0.9.9") > 0, "1.0.0 > 0.9.9");
    check(AppUpdater.compareVersions("v2.0", "v1.9.9") > 0, "2.0 > 1.9.9");
    check(AppUpdater.compareVersions("v1.0.0", "v1.0") == 0, "missing part counts as 0");
    check(AppUpdater.compareVersions("v1.1", "v1.0") > 0, "1.1 > 1.0");
    check(AppUpdater.compareVersions("v1.1", "v1.0.0") > 0, "1.1 > 1.0.0");
    check(AppUpdater.compareVersions("v1.1", "1.1") == 0, "v1.1 == 1.1");
    check(!AppUpdater.isNewer("1.1", "v1.1"), "v1.1 is not newer than installed 1.1");
    check(!AppUpdater.isNewer("1.1", "v1.0"), "installed 1.1 does not offer older v1.0");
    check(AppUpdater.isNewer("1.1", "v1.2"), "v1.2 is newer than installed 1.1");
    check(AppUpdater.compareVersions("v1.0.0-beta.1", "v1.0.0") < 0, "prerelease < release");
    check(AppUpdater.compareVersions("v1.0.0", "v1.0.0-beta.1") > 0, "release > prerelease");
    check(AppUpdater.compareVersions("v1.0.0-beta.2", "v1.0.0-beta.1") > 0, "beta.2 > beta.1");
    check(AppUpdater.compareVersions(null, "1.0.0") < 0, "null version is oldest");
    check(AppUpdater.compareVersions("1.0.0", null) > 0, "anything > null version");
    check(AppUpdater.isNewer("v1.0.0", "v1.0.1"), "isNewer(1.0.0, v1.0.1)");
    check(!AppUpdater.isNewer("v1.0.0", "v1.0.0"), "not newer when equal");
    check(!AppUpdater.isNewer("1.0.0", "v1.0.0"), "not newer with/without v");
    check(!AppUpdater.isNewer("v1.0.0", "v0.9.9"), "not newer when older");

    // ---- 3. SHA-256 parsing + verification ----
    String abcSha = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
    check(abcSha.equals(AppUpdater.sha256Hex("abc".getBytes(StandardCharsets.UTF_8))),
        "sha256Hex(abc) known vector");
    check(
        abcSha.equals(AppUpdater.parseSha256File(abcSha + "  PadFont-1.0.0.apk\n")),
        "parseSha256File: hash + two spaces + filename");
    check(
        abcSha.equals(AppUpdater.parseSha256File(abcSha.toUpperCase() + "\n")),
        "parseSha256File lower-cases hex");
    check(AppUpdater.parseSha256File("sha256:" + abcSha) == null,
        "v1.3.8 strict .sha256 line parser rejects a 'sha256:' prefix in the asset file");
    check(AppUpdater.parseSha256File("not a hash") == null, "garbage -> null");
    check(AppUpdater.parseSha256File(abcSha.substring(0, 63)) == null, "63 hex chars -> null");
    check(AppUpdater.parseSha256File(null) == null, "null -> null");
    check(AppUpdater.parseSha256File("") == null, "empty -> null");

    File tmp = File.createTempFile("padfont-updater-test", ".apk");
    try {
      try (FileOutputStream out = new FileOutputStream(tmp)) {
        out.write("abc".getBytes(StandardCharsets.UTF_8));
      }
      check(AppUpdater.verifySha256(tmp, abcSha), "verifySha256 accepts matching file");
      check(
          AppUpdater.verifySha256(tmp, abcSha.toUpperCase() + "  PadFont-1.0.0.apk"),
          "verifySha256 accepts uppercase hash + filename");
      check(
          !AppUpdater.verifySha256(
              tmp, "0000000000000000000000000000000000000000000000000000000000000000"),
          "verifySha256 rejects mismatching hash");
      check(!AppUpdater.verifySha256(tmp, "short"), "verifySha256 rejects malformed hash");
      check(!AppUpdater.verifySha256(tmp, null), "verifySha256 rejects null hash");
      check(
          !AppUpdater.verifySha256(new File(tmp.getAbsolutePath() + ".missing"), abcSha),
          "verifySha256 rejects missing file");
    } finally {
      //noinspection ResultOfMethodCallIgnored
      tmp.delete();
    }

    // ---- 4. Changelog summary ----
    String body =
        "# Title\n\n## Fixes\n- One fix\n\n```\ncode fence\n```\n\n"
            + "- Two fix " + repeat('x', 200) + "\n- Three\n- Four\n- Five\n- Six\n- Seven\n";
    String notes = AppUpdater.summarizeNotes(body, 6);
    String[] lines = notes.split("\n");
    check(lines.length == 6, "summary limited to 6 lines (got " + lines.length + ")");
    check(!notes.contains("#"), "heading markers stripped");
    check(!notes.contains("```"), "code fences skipped");
    check(!notes.contains("code fence"), "code block content skipped");
    check(lines[0].equals("Title") && lines[1].equals("Fixes"), "headings kept without # markers");
    check(lines[2].contains("One fix"), "first changelog bullet kept");
    check(lines[3].endsWith("…"), "very long line shortened with ellipsis");
    check(!notes.contains("Seven"), "7th line is cut off");
    check(AppUpdater.summarizeNotes(null, 6).isEmpty(), "null body -> empty summary");
    check(AppUpdater.summarizeNotes("x", 0).isEmpty(), "maxLines 0 -> empty summary");

    // ---- 5. GitHub latest-release JSON parsing (fixture) ----
    String json =
        new String(
            Files.readAllBytes(
                new File("tests/fixtures/github/padfont-v1.0.0-latest.json").toPath()),
            StandardCharsets.UTF_8);
    AppUpdater.Release rel = AppUpdater.parseLatestRelease(json);
    check("v1.0.1".equals(rel.tagName), "fixture tag v1.0.1");
    check("1.0.1".equals(rel.version), "fixture version 1.0.1");
    check("v1.0.1".equals(rel.displayTag()), "displayTag prefixes v");
    check("PadFont v1.0.1 — Liquid Glass patch".equals(rel.name), "unicode in name parsed");
    check("https://github.com/WaraGe/PadFont/releases/tag/v1.0.1".equals(rel.htmlUrl), "html_url");
    check(!rel.prerelease && !rel.draft, "stable release flags");
    check("PadFont-1.0.1.apk".equals(rel.apkName), "apk asset picked");
    check(
        "https://github.com/WaraGe/PadFont/releases/download/v1.0.1/PadFont-1.0.1.apk"
            .equals(rel.apkUrl),
        "apk download URL");
    check(rel.apkSize == 479000L, "apk size parsed from numeric field");
    check("PadFont-1.0.1.apk.sha256".equals(rel.shaName), "sha256 asset picked");
    check(rel.shaUrl != null && rel.shaUrl.endsWith("PadFont-1.0.1.apk.sha256"), "sha256 URL");
    check(
        "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa".equals(rel.digestSha256),
        "API asset digest sha256:<hex> parsed");
    String rn = rel.notes();
    check(rn.split("\n").length <= 6 && rn.contains("Fix a small update dialog"), "release notes");
    check(!rn.contains("not part of the summary"), "fenced code skipped in release notes");

    // Escapes, compact whitespace and asset selection when the version match is missing.
    String compact =
        "{\"tag_name\":\"v2.0.0\",\"name\":\"N\",\"body\":\"line1\\nline2\\u0021\","
            + "\"draft\":false,\"prerelease\":true,\"assets\":["
            + "{\"name\":\"PadFont-2.0.0.apk.sha256\",\"size\":84,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v2.0.0/PadFont-2.0.0.apk.sha256\"},"
            + "{\"name\":\"PadFont-2.0.0.apk\",\"size\":100,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v2.0.0/PadFont-2.0.0.apk\",\"digest\":\"sha256:" + abcSha + "\"}"
            + "]}";
    AppUpdater.Release c = AppUpdater.parseLatestRelease(compact);
    check("2.0.0".equals(c.version), "compact JSON version");
    check("line1\nline2!".equals(c.body), "escaped newline and \\u unicode parsed");
    check(c.prerelease, "prerelease flag parsed");
    check("PadFont-2.0.0.apk".equals(c.apkName), "v1.3.5: the version-bound asset PadFont-<ver>.apk is picked");
    check(abcSha.equals(c.digestSha256), "digest parsed without sha asset");
    check("PadFont-2.0.0.apk.sha256".equals(c.shaName)
            && "https://github.com/WaraGe/PadFont/releases/download/v2.0.0/PadFont-2.0.0.apk.sha256".equals(c.shaUrl),
        "sha asset matched to the chosen apk");

    String noAssets = "{\"tag_name\":\"v3.0.0\",\"assets\":[]}";
    AppUpdater.Release na = AppUpdater.parseLatestRelease(noAssets);
    check(na.apkName == null && na.apkUrl == null, "release without APK asset tolerated");
    check(na.notes().isEmpty(), "missing body -> empty notes");

    boolean threw = false;
    try {
      AppUpdater.parseLatestRelease("not json");
    } catch (IOException expected) {
      threw = true;
    }
    check(threw, "malformed JSON throws IOException");
    threw = false;
    try {
      AppUpdater.parseLatestRelease("{\"assets\":[]}");
    } catch (IOException expected) {
      threw = true;
    }
    check(threw, "missing tag_name throws IOException");
    threw = false;
    try {
      AppUpdater.parseLatestRelease("[1,2,3]");
    } catch (IOException expected) {
      threw = true;
    }
    check(threw, "non-object JSON throws IOException");

    // Result factories
    AppUpdater.Result ok = AppUpdater.Result.available(rel);
    check(ok.ok && ok.updateAvailable && ok.release == rel && ok.error == null, "Result.available");
    AppUpdater.Result latest = AppUpdater.Result.upToDate(rel);
    check(latest.ok && !latest.updateAvailable && latest.release == rel, "Result.upToDate");
    AppUpdater.Result fail = AppUpdater.Result.failure("HTTP 403");
    check(!fail.ok && !fail.updateAvailable && "HTTP 403".equals(fail.error), "Result.failure");
    check("".equals(AppUpdater.Result.failure(null).error), "failure(null) sanitized");

    // ---- 6. Static source checks: timeouts, User-Agent, no cleartext ----
    String updaterSrc = read("src/dev/warage/padfont/AppUpdater.java");
    for (String needle : new String[] {
      "https://api.github.com/repos/", "PadFont/2.0.2", "setConnectTimeout(connectTimeoutMs)",
      "setReadTimeout(readTimeoutMs)", "MessageDigest.getInstance(\"SHA-256\")",
      "setRequestProperty(\"User-Agent\", USER_AGENT)", "MAX_NOTES_LINES = 6", "TIMEOUT_MS = 8000"
    }) {
      check(updaterSrc.contains(needle), "AppUpdater source has: " + needle);
    }
    check(!updaterSrc.contains("http://"), "AppUpdater has no cleartext http:// URL");
    for (String needle : new String[] {
      "RELEASES_LATEST_WEB",
      "fetchLatestTag(",
      "fallbackRelease(",
      "tagFromReleaseLocation(",
      "checkLatestFromUrls(",
      "setInstanceFollowRedirects(false)",
      "getHeaderField(\"Location\")"
    }) {
      check(updaterSrc.contains(needle), "AppUpdater fallback source has: " + needle);
    }

    // ---- 6a. Fallback release built from just a tag (asset naming rule) ----
    AppUpdater.Release fb = AppUpdater.fallbackRelease("v1.2.0");
    check("v1.2.0".equals(fb.tagName) && "1.2.0".equals(fb.version), "fallback tag/version");
    check("PadFont-1.2.0.apk".equals(fb.apkName), "fallback apk asset name");
    check(
        "https://github.com/WaraGe/PadFont/releases/download/v1.2.0/PadFont-1.2.0.apk".equals(fb.apkUrl),
        "fallback apk download URL");
    check("PadFont-1.2.0.apk.sha256".equals(fb.shaName) && fb.shaUrl != null, "fallback sha asset");
    check(
        "https://github.com/WaraGe/PadFont/releases/tag/v1.2.0".equals(fb.htmlUrl),
        "fallback html_url");
    check(fb.digestSha256 == null && fb.notes().isEmpty(), "fallback has no digest/notes");
    boolean fbThrew = false;
    try {
      AppUpdater.fallbackRelease("  ");
    } catch (IOException expected) {
      fbThrew = true;
    }
    check(fbThrew, "fallbackRelease rejects blank tag");

    // ---- 6c. API failure (403 rate limit) -> github.com redirect fallback + v1.3.0 manual API hops ----
    try (ServerSocket ss = new ServerSocket(0)) {
      final int port = ss.getLocalPort();
      final String base = "http://127.0.0.1:" + port;
      final String releaseJson =
          "{\"tag_name\":\"v1.3.0\",\"name\":\"PadFont v1.3.0\","
              + "\"html_url\":\"https://github.com/WaraGe/PadFont/releases/tag/v1.3.0\","
              + "\"assets\":[]}";
      Thread server = new Thread(() -> {
        for (int i = 0; i < 60; i++) {
          try (Socket sock = ss.accept()) {
            InputStream in = sock.getInputStream();
            byte[] buf = new byte[1024];
            int n;
            StringBuilder req = new StringBuilder();
            while ((n = in.read(buf)) != -1) {
              req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
              if (req.indexOf("\r\n\r\n") >= 0) break;
            }
            OutputStream out = sock.getOutputStream();
            String r = req.toString();
            if (r.startsWith("GET /api403 ")) {
              out.write("HTTP/1.1 403 Forbidden\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /redirect ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: https://github.com/WaraGe/PadFont/releases/tag/v1.2.0\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /noredirect ")) {
              out.write("HTTP/1.1 500 Oops\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /page200 ")) {
              String page = "<html><body><a href=\"/WaraGe/PadFont/releases/tag/v1.2.5\">latest</a></body></html>";
              out.write(("HTTP/1.1 200 OK\r\nContent-Type: text/html\r\nContent-Length: " + page.length()
                  + "\r\nConnection: close\r\n\r\n" + page).getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /pagebad ")) {
              String page = "<html><body><a href=\"/Other/Repo/releases/tag/v9.9.9\">latest</a></body></html>";
              out.write(("HTTP/1.1 200 OK\r\nContent-Type: text/html\r\nContent-Length: " + page.length()
                  + "\r\nConnection: close\r\n\r\n" + page).getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /evilredirect ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: https://evil.example/WaraGe/PadFont/releases/tag/v9.9.9\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /hop1 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /hop2\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /hop2 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /hop3\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /hop3 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /hop4\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /hop4 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /hopjson\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /hopoff ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: https://evil.example/steal\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /hopuser ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: https://api.github.com@evil.example/repos/WaraGe/PadFont/x\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /hopdot ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: https://api.github.com/repos/WaraGe/PadFont/../../Other/Repo\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /toomany1 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /toomany2\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /toomany2 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /toomany3\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /toomany3 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /toomany4\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /toomany4 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /toomany5\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /toomany5 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /hopjson\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /tagproto ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: //evil.example/WaraGe/PadFont/releases/tag/v9.9.9\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /tagrelbad ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /Other/Repo/releases/tag/v9.9.9\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /tagrelgood ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /WaraGe/PadFont/releases/tag/v1.2.4\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /webhop1 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /webhop2\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /webhop2 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: https://github.com/WaraGe/PadFont/releases/tag/v1.4.0\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /webbad1 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: /webbad2\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /webbad2 ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: https://evil.example/WaraGe/PadFont/releases/tag/v9.9.9\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /hopjson ")) {
              out.write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: "
                      + releaseJson.length() + "\r\nConnection: close\r\n\r\n" + releaseJson)
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else {
              out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                  .getBytes(StandardCharsets.ISO_8859_1));
            }
            out.flush();
          } catch (IOException ignored) {
          }
        }
      });
      server.setDaemon(true);
      server.start();
      // The production policy (isAllowedCheckUrl) only trusts https api.github.com this repo;
      // the local server tests inject a policy that also allows their own loopback base URL.
      java.util.function.Predicate<String> allowLocal =
          u -> AppUpdater.isAllowedCheckUrl(u) || u.startsWith(base + "/");
      AppUpdater.Result res =
          AppUpdater.checkLatestFromUrls("v1.1.1", base + "/api403", base + "/redirect", allowLocal);
      check(res.ok && res.updateAvailable, "403 on the API falls back to the latest-tag redirect");
      check("v1.2.0".equals(res.release.tagName), "fallback reports the redirected tag");
      check("PadFont-1.2.0.apk".equals(res.release.apkName), "fallback builds the asset name");
      AppUpdater.Result same =
          AppUpdater.checkLatestFromUrls("1.2.0", base + "/api403", base + "/redirect", allowLocal);
      check(same.ok && !same.updateAvailable, "fallback also decides up-to-date");
      AppUpdater.Result bothFail =
          AppUpdater.checkLatestFromUrls("v1.1.1", base + "/api403", base + "/noredirect", allowLocal);
      check(!bothFail.ok && bothFail.error.contains("403") && bothFail.error.contains("500"),
          "failure reports both the API and the fallback error");
      AppUpdater.Result page200 =
          AppUpdater.checkLatestFromUrls("v1.1.1", base + "/api403", base + "/page200", allowLocal);
      check(page200.ok && page200.updateAvailable && "v1.2.5".equals(page200.release.tagName),
          "v1.2.9: a 200 /releases/latest page body resolves this repository's tag");
      AppUpdater.Result pageBad =
          AppUpdater.checkLatestFromUrls("v1.1.1", base + "/api403", base + "/pagebad", allowLocal);
      check(!pageBad.ok, "v1.2.9: a 200 page linking to another repository is rejected");
      AppUpdater.Result evilRedirect =
          AppUpdater.checkLatestFromUrls("v1.1.1", base + "/api403", base + "/evilredirect", allowLocal);
      check(!evilRedirect.ok, "v1.2.9: a redirect Location to another host is rejected");
      // v1.3.0: the API check follows redirects manually (max 5 requests) and re-validates each hop.
      AppUpdater.Result hopOk =
          AppUpdater.checkLatestFromUrls("v1.2.9", base + "/hop1", base + "/redirect", allowLocal);
      check(hopOk.ok && hopOk.updateAvailable && "v1.3.0".equals(hopOk.release.tagName),
          "v1.3.0: a 4-redirect API hop chain (5 requests) resolves and parses the release JSON");
      AppUpdater.Result hopProductionPolicy =
          AppUpdater.checkLatestFromUrls("v1.2.9", base + "/hop1", base + "/redirect");
      check(!hopProductionPolicy.ok,
          "v1.3.0/v1.3.3: the production policy refuses a cleartext API URL and the cleartext web fallback (the first URL is policy-checked too)");
      boolean tooMany = false;
      try {
        AppUpdater.httpGetFollowing(
            base + "/toomany1", 3000, 3000, allowLocal, "disallowed check url");
      } catch (IOException e) {
        tooMany = e.getMessage() != null && e.getMessage().contains("too many redirects");
      }
      check(tooMany, "v1.3.0: more than 5 redirects (MAX_REDIRECT_HOPS) is refused");
      for (String badHop : new String[] {"/hopoff", "/hopuser", "/hopdot"}) {
        boolean refused = false;
        try {
          // The policy allows the loopback first hop and the real production URL rule for hop 2.
          AppUpdater.httpGetFollowing(
              base + badHop,
              3000,
              3000,
              u -> u.startsWith(base + "/") || AppUpdater.isAllowedCheckUrl(u),
              "disallowed check url");
        } catch (IOException e) {
          refused = e.getMessage() != null && e.getMessage().contains("disallowed check url");
        }
        check(refused, "v1.3.0: an API redirect to an off-host / userinfo / dot-segment URL is refused ("
            + badHop + ")");
      }
      // v1.3.0: tag Location validation only accepts THIS repository's tag path.
      AppUpdater.Result tagProto =
          AppUpdater.checkLatestFromUrls("v1.2.9", base + "/api403", base + "/tagproto", allowLocal);
      check(!tagProto.ok, "v1.3.0: a protocol-relative tag Location (//evil.example/...) is rejected");
      AppUpdater.Result tagRelBad =
          AppUpdater.checkLatestFromUrls("v1.2.9", base + "/api403", base + "/tagrelbad", allowLocal);
      check(!tagRelBad.ok, "v1.3.0: a root-relative Location of another repository is rejected");
      AppUpdater.Result tagRelGood =
          AppUpdater.checkLatestFromUrls("v1.2.9", base + "/api403", base + "/tagrelgood", allowLocal);
      check(tagRelGood.ok && "v1.2.4".equals(tagRelGood.release.tagName),
          "v1.3.0: a root-relative Location of this repository's tag path is accepted");
      // v1.3.1: the web fallback follows intermediate redirects of this repository manually and
      // refuses a hop to another host.
      check("v1.4.0".equals(AppUpdater.fetchLatestTag(base + "/webhop1", allowLocal)),
          "v1.3.1: fetchLatestTag follows an intermediate hop (max 5) before the tag Location");
      boolean webHopBlocked = false;
      try {
        AppUpdater.fetchLatestTag(base + "/webhop1", u -> false);
      } catch (IOException e) {
        webHopBlocked =
            e.getMessage() != null && e.getMessage().contains("redirect to untrusted tag location");
      }
      check(webHopBlocked, "v1.3.1: an intermediate hop that fails the policy is refused");
      boolean webBad = false;
      try {
        AppUpdater.fetchLatestTag(base + "/webbad1", allowLocal);
      } catch (IOException e) {
        webBad = true;
      }
      check(webBad, "v1.3.1: the web fallback refuses an intermediate hop to another host");
      boolean webFirstHopBlocked = false;
      try {
        AppUpdater.fetchLatestTag(base + "/redirect", u -> false);
      } catch (IOException e) {
        webFirstHopBlocked =
            e.getMessage() != null && e.getMessage().contains("redirect to untrusted tag location");
      }
      check(webFirstHopBlocked,
          "v1.3.3 audit: fetchLatestTag holds its FIRST URL to the hop policy before connecting");
    }

    // ---- 6d. Pre-install compatibility rules (InstallCheck) ----
    check("1.1.1".equals(AppUpdater.normalizeVersion("v1.1.1")), "1.1.1 version format");
    check(AppUpdater.isNewer("1.1.1", "v1.2") && !AppUpdater.isNewer("1.1.1", "v1.1.1"),
        "1.1.1 compares correctly with newer and equal tags");
    String fpA = abcSha;
    String fpB = "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff";
    check(InstallCheck.OK.equals(InstallCheck.check("dev.warage.padfont", "dev.warage.padfont", fpA, fpA, 24, 25)),
        "same key + higher code -> OK");
    check(InstallCheck.SIGNER_MISMATCH.equals(
            InstallCheck.check("dev.warage.padfont", "dev.warage.padfont", fpA, fpB, 24, 25)),
        "different key -> SIGNER_MISMATCH (mis-signed v1.0 case)");
    check(InstallCheck.DOWNGRADE.equals(
            InstallCheck.check("dev.warage.padfont", "dev.warage.padfont", fpA, fpA, 25, 24)),
        "lower versionCode -> DOWNGRADE");
    check(InstallCheck.PACKAGE_MISMATCH.equals(
            InstallCheck.check("dev.warage.padfont", "dev.warage.other", fpA, fpA, 24, 25)),
        "other package -> PACKAGE_MISMATCH");
    check(InstallCheck.OK.equals(InstallCheck.check("dev.warage.padfont", null, fpA, "", 24, 0)),
        "unknown archive info never blocks");
    check(InstallCheck.OK.equals(InstallCheck.check("dev.warage.padfont", "dev.warage.padfont", "", "", 0, 0)),
        "missing fingerprints never block");
    check(!InstallCheck.sameSigners(null, fpA) && !InstallCheck.sameSigners("", fpA),
        "blank fingerprints are not equal");
    check(InstallCheck.sameSigners(fpA.toUpperCase(), fpA), "fingerprint compare ignores case");
    String multi = InstallCheck.normalizeFingerprints(new String[] {fpB, " " + fpA + " ", fpA});
    check((fpA + "," + fpB).equals(multi), "normalizeFingerprints sorts and de-duplicates");
    check(InstallCheck.sameSigners(multi, fpA + "," + fpB), "signer set order does not matter");
    // v1.1.3: signing-key rotation — the archive's signing history still names the key that
    // signed the installed app, so the installed fingerprints are a subset of the archive's.
    check(InstallCheck.signersCoverInstalled(fpA, fpA + "," + fpB),
        "rotated archive (new key + previous key in its history) covers the installed signer");
    check(InstallCheck.signersCoverInstalled(fpA.toUpperCase(), fpA + ", " + fpB),
        "coverage ignores case and surrounding blanks");
    check(InstallCheck.signersCoverInstalled(fpA, fpA)
            && InstallCheck.signersCoverInstalled(fpA + "," + fpB, fpA + "," + fpB),
        "identical signer sets also count as covered");
    check(!InstallCheck.signersCoverInstalled(fpB, fpA),
        "an unrelated key is not covered (mis-signed v1.0 case stays blocked)");
    check(!InstallCheck.signersCoverInstalled(fpA + "," + fpB, fpA),
        "installed signers missing from the archive are not covered");
    check(!InstallCheck.signersCoverInstalled(fpA, "") && !InstallCheck.signersCoverInstalled(null, fpA)
            && !InstallCheck.signersCoverInstalled(", ,", fpA) && !InstallCheck.signersCoverInstalled(fpA, ","),
        "blank fingerprints are never covered");
    check(InstallCheck.OK.equals(
            InstallCheck.check("dev.warage.padfont", "dev.warage.padfont", fpA, fpA + "," + fpB, 26, 27)),
        "rotated archive + higher code -> OK instead of a false SIGNER_MISMATCH");
    check(InstallCheck.SIGNER_MISMATCH.equals(
            InstallCheck.check("dev.warage.padfont", "dev.warage.padfont", fpA, fpB, 26, 27)),
        "unrelated key is still SIGNER_MISMATCH after the rotation fix");
    check("update_sig_mismatch_text".equals(InstallCheck.messageKey(InstallCheck.SIGNER_MISMATCH))
            && "update_sig_mismatch_status".equals(InstallCheck.statusKey(InstallCheck.SIGNER_MISMATCH)),
        "signer mismatch has a dialog + status string");
    check("update_downgrade_text".equals(InstallCheck.messageKey(InstallCheck.DOWNGRADE))
            && "update_package_mismatch_text".equals(InstallCheck.messageKey(InstallCheck.PACKAGE_MISMATCH)),
        "downgrade / package mismatch strings");
    check("".equals(InstallCheck.messageKey(InstallCheck.OK)), "OK has no blocking message");
    for (String reason :
        new String[] {InstallCheck.SIGNER_MISMATCH, InstallCheck.DOWNGRADE, InstallCheck.PACKAGE_MISMATCH}) {
      check(Lang.hasKey(InstallCheck.messageKey(reason)) && Lang.hasKey(InstallCheck.statusKey(reason)),
          "Lang has keys for " + reason);
    }

    // ---- 6b. Real HTTP GET + downloadToFile + SHA-256 verification against a local server ----
    File dl = new File(System.getProperty("java.io.tmpdir"), "padfont-dl-test-" + System.nanoTime() + ".apk");
    try (ServerSocket ss = new ServerSocket(0)) {
      final int port = ss.getLocalPort();
      Thread server = new Thread(() -> {
        for (int i = 0; i < 3; i++) {
          try (Socket sock = ss.accept()) {
            InputStream in = sock.getInputStream();
            byte[] buf = new byte[1024];
            int n;
            StringBuilder req = new StringBuilder();
            while ((n = in.read(buf)) != -1) {
              req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
              if (req.indexOf("\r\n\r\n") >= 0) break;
            }
            OutputStream out = sock.getOutputStream();
            if (req.toString().startsWith("GET /missing ")) {
              out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (req.toString().startsWith("GET /apk ")) {
              out.write(("HTTP/1.1 200 OK\r\nContent-Length: 3\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
              out.write("abc".getBytes(StandardCharsets.UTF_8));
            } else {
              out.write(("HTTP/1.1 200 OK\r\nContent-Length: 3\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
              out.write("abc".getBytes(StandardCharsets.UTF_8));
            }
            out.flush();
          } catch (IOException ignored) {
          }
        }
      });
      server.setDaemon(true);
      server.start();
      // v1.3.0: httpGetString is the validated release-API GET (https api.github.com this repo
      // only), so the loopback server is exercised through httpGetFollowing with a test policy;
      // the production entry point must refuse the cleartext loopback URL before connecting.
      java.util.function.Predicate<String> allowLocal =
          u -> AppUpdater.isAllowedCheckUrl(u) || u.startsWith("http://127.0.0.1:");
      String httpBody =
          AppUpdater.httpGetFollowing(
              "http://127.0.0.1:" + port + "/hello", 3000, 3000, allowLocal,
              "disallowed check url");
      check("abc".equals(httpBody), "httpGetFollowing (validated GET) reads an HTTP 200 body");
      boolean apiRefusedLocal = false;
      try {
        AppUpdater.httpGetString("http://127.0.0.1:" + port + "/hello", 3000, 3000);
      } catch (IOException e) {
        apiRefusedLocal =
            e.getMessage() != null && e.getMessage().contains("disallowed check url");
      }
      check(apiRefusedLocal, "v1.3.0: httpGetString refuses a non-GitHub / cleartext API URL");
      // v1.2.8 security: the validated download paths refuse cleartext / non-GitHub hosts before
      // any connection is made (the test server seam passes a caller-supplied connection).
      HttpURLConnection dlConn =
          (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/apk").openConnection();
      long bytes = AppUpdater.downloadToFile(dlConn, dl);
      check(bytes == 3 && dl.isFile() && dl.length() == 3, "downloadToFile writes the APK atomically");
      File rejected = new File(System.getProperty("java.io.tmpdir"), "padfont-rejected-" + System.nanoTime() + ".apk");
      boolean rejectedDisallowed = false;
      try {
        AppUpdater.downloadToFile("http://127.0.0.1:" + port + "/apk", rejected);
      } catch (IOException e) {
        rejectedDisallowed = e.getMessage() != null && e.getMessage().contains("disallowed download url");
      }
      check(rejectedDisallowed && !rejected.exists(),
          "downloadToFile(String) refuses a cleartext / non-GitHub URL before downloading");
      boolean shaRejected = false;
      try {
        AppUpdater.httpGetAllowedString("http://127.0.0.1:" + port + "/hello", 3000, 3000);
      } catch (IOException e) {
        shaRejected = e.getMessage() != null && e.getMessage().contains("disallowed download url");
      }
      check(shaRejected, "httpGetAllowedString refuses a non-GitHub / cleartext .sha256 URL");
      check(AppUpdater.verifySha256(dl, abcSha), "downloaded file passes SHA-256 verification");
      check(!dl.getName().endsWith(".part") && !new File(dl.getAbsolutePath() + ".part").exists(),
          "download leaves no .part file behind");
      boolean http404 = false;
      try {
        AppUpdater.httpGetFollowing(
            "http://127.0.0.1:" + port + "/missing", 3000, 3000, allowLocal,
            "disallowed check url");
      } catch (IOException e) {
        http404 = e.getMessage() != null && e.getMessage().contains("404");
      }
      check(http404, "validated GET throws on HTTP 404");
    } finally {
      //noinspection ResultOfMethodCallIgnored
      dl.delete();
      //noinspection ResultOfMethodCallIgnored
      new File(dl.getAbsolutePath() + ".part").delete();
    }
    // ---- 6c. v1.1.5: download cleanup on RuntimeException, atomic replace, cache pruning ----
    File cacheDir = new File(System.getProperty("java.io.tmpdir"), "padfont-cache-test-" + System.nanoTime());
    check(cacheDir.mkdirs() || cacheDir.isDirectory(), "temp cache dir");
    File keep = new File(cacheDir, "PadFont-1.1.5.apk");
    File prev = new File(cacheDir, "PadFont-1.1.4.apk");
    File older = new File(cacheDir, "PadFont-1.1.3.apk");
    File stalePart = new File(cacheDir, "PadFont-1.1.2.apk.part");
    File unrelated = new File(cacheDir, "notes.txt");
    writeText(keep, "NEW-VERIFIED");
    writeText(prev, "PREV-VERIFIED");
    writeText(older, "OLDER");
    writeText(stalePart, "PART");
    writeText(unrelated, "KEEP-ME");
    int pruned = AppUpdater.pruneUpdateDownloads(cacheDir, keep.getName());
    check(pruned == 3 && keep.isFile() && !prev.exists() && !older.exists() && !stalePart.exists()
            && unrelated.isFile(),
        "pruneUpdateDownloads keeps the verified APK and unrelated files, drops older PadFont-*.apk/.part");
    check(AppUpdater.pruneUpdateDownloads(cacheDir, null) == 1 && !keep.isFile() && unrelated.isFile(),
        "pruneUpdateDownloads(dir, null) clears the whole download cache after the update is installed");
    check(AppUpdater.pruneUpdateDownloads(null, null) == 0
            && AppUpdater.pruneUpdateDownloads(new File(cacheDir, "missing"), null) == 0,
        "pruneUpdateDownloads tolerates null/missing dir");

    // Existing verified APK in place: a download failure (even a RuntimeException) must keep it
    // and leave no .part; a success replaces it atomically via rename.
    File dst = new File(cacheDir, "PadFont-1.1.5.apk");
    File dstPart = new File(dst.getAbsolutePath() + ".part");
    writeText(dst, "OLD-VERIFIED");
    InputStream exploding = new InputStream() {
      boolean first = true;
      @Override public int read() throws IOException {
        if (first) {
          first = false;
          return 'a';
        }
        throw new RuntimeException("simulated RuntimeException mid-download");
      }
    };
    boolean rte = false;
    try {
      AppUpdater.downloadToFile(new FakeHttp(200, exploding), dst);
    } catch (RuntimeException e) {
      rte = true;
    }
    check(rte, "downloadToFile rethrows a RuntimeException from the stream");
    check("OLD-VERIFIED".equals(readText(dst)) && !dstPart.exists(),
        "a RuntimeException leaves no .part file and keeps the previously verified APK (v1.1.5)");
    boolean httpFailed = false;
    try {
      AppUpdater.downloadToFile(new FakeHttp(500, null), dst);
    } catch (IOException e) {
      httpFailed = e.getMessage() != null && e.getMessage().contains("500");
    }
    check(httpFailed && "OLD-VERIFIED".equals(readText(dst)) && !dstPart.exists(),
        "an HTTP error keeps the existing APK and leaves no .part file");
    long replaced = AppUpdater.downloadToFile(
        new FakeHttp(200, new ByteArrayInputStream("NEW-APK".getBytes(StandardCharsets.UTF_8))), dst);
    check(replaced == 7 && "NEW-APK".equals(readText(dst)) && !dstPart.exists(),
        "a successful download replaces the existing APK in one rename and leaves no .part file");
    File oversized = new File(cacheDir, "PadFont-2.0.0.apk");
    boolean tooBig = false;
    try {
      AppUpdater.downloadToFile(new FakeHttp(200, new InputStream() {
        @Override public int read() {
          return 'x';
        }
        @Override public int read(byte[] b, int off, int len) {
          java.util.Arrays.fill(b, off, off + len, (byte) 'x');
          return len;
        }
      }), oversized);
    } catch (IOException e) {
      tooBig = e.getMessage() != null && e.getMessage().contains("64 MB");
    }
    check(tooBig && !oversized.exists() && !new File(oversized.getAbsolutePath() + ".part").exists(),
        "the 64 MB limit aborts the download and removes the .part file");

    // v1.1.5: UpdateFileProvider projection sanitizing + source contract.
    String[] defaults = {AppUpdater.COLUMN_DISPLAY_NAME, AppUpdater.COLUMN_SIZE};
    check(Arrays.equals(defaults, AppUpdater.sanitizeProjection(null))
            && "_display_name".equals(AppUpdater.COLUMN_DISPLAY_NAME)
            && "_size".equals(AppUpdater.COLUMN_SIZE),
        "sanitizeProjection defaults to OpenableColumns _display_name + _size");
    check(Arrays.equals(new String[] {"_display_name", "_data", "custom"},
            AppUpdater.sanitizeProjection(new String[] {"_display_name", "_data", "custom"})),
        "sanitizeProjection keeps unknown columns so they read back as null");
    check(Arrays.equals(new String[] {"_size"},
            AppUpdater.sanitizeProjection(new String[] {null, "", "  ", "_size"})),
        "sanitizeProjection drops null/blank column names (no null MatrixCursor column)");
    check(Arrays.equals(defaults, AppUpdater.sanitizeProjection(new String[] {null, ""})),
        "sanitizeProjection falls back to defaults when nothing usable remains");
    for (File f : new File[] {dst, cacheDir}) {
      if (f != null) {
        File[] kids = f.isDirectory() ? f.listFiles() : null;
        if (kids != null) for (File k : kids) k.delete();
        f.delete();
      }
    }

    // ---- 7. AndroidManifest.xml: exactly two permissions for the in-app update ----
    String manifest = read("AndroidManifest.xml");
    List<String> perms = new ArrayList<>();
    Matcher pm = Pattern.compile("<uses-permission\\s+android:name=\"([^\"]+)\"").matcher(manifest);
    while (pm.find()) perms.add(pm.group(1));
    check(perms.size() == 2, "manifest declares exactly 2 permissions (got " + perms + ")");
    Set<String> permSet = new LinkedHashSet<>(perms);
    check(
        permSet.equals(
            new HashSet<>(
                Arrays.asList(
                    "android.permission.INTERNET",
                    "android.permission.REQUEST_INSTALL_PACKAGES"))),
        "permissions are exactly INTERNET + REQUEST_INSTALL_PACKAGES");
    check(!manifest.contains("WRITE_EXTERNAL_STORAGE") && !manifest.contains("READ_EXTERNAL_STORAGE"),
        "no storage permissions");
    check(!manifest.contains("POST_NOTIFICATIONS") && !manifest.contains("FOREGROUND_SERVICE"),
        "no notification/foreground-service permissions");
    check(manifest.contains("android:versionName=\"2.0.2\""), "manifest versionName 2.0.2");
    check(manifest.contains("android:versionCode=\"71\""), "manifest versionCode 71");
    check(manifest.contains("android:name=\".UpdateFileProvider\""), "UpdateFileProvider declared");
    check(manifest.contains("android:authorities=\"dev.warage.padfont.updates\""),
        "UpdateFileProvider authority");
    check(manifest.contains("android:exported=\"false\""), "UpdateFileProvider not exported");
    check(manifest.contains("android:grantUriPermissions=\"true\""),
        "UpdateFileProvider grants temporary read URI permission");
    Matcher inlineAll = Pattern.compile("permission\\.").matcher(manifest);
    int permMentions = 0;
    while (inlineAll.find()) permMentions++;
    check(permMentions == 2, "no other android.permission.* mention in the manifest");

    // ---- 8. UpdateFileProvider safety rules in source ----
    String providerSrc = read("src/dev/warage/padfont/UpdateFileProvider.java");
    for (String needle : new String[] {
      "extends ContentProvider", "dev.warage.padfont.updates", "\"updates\"", "safeApkName",
      "endsWith(\".apk\")", "getCanonicalPath()", "MODE_READ_ONLY", "read-only provider",
      "application/vnd.android.package-archive", "getCacheDir()"
    }) {
      check(providerSrc.contains(needle), "UpdateFileProvider source has: " + needle);
    }
    check(providerSrc.contains("uri.getLastPathSegment()"), "provider takes only the last path segment");
    check(!providerSrc.contains("getExternal"), "provider never exposes external storage");
    // v1.1.5: query() answers DISPLAY_NAME/SIZE with a sanitized MatrixCursor instead of null.
    for (String needle : new String[] {
      "String[] cols = AppUpdater.sanitizeProjection(projection);",
      "MatrixCursor cursor = new MatrixCursor(cols, 1);",
      "OpenableColumns.DISPLAY_NAME.equals(col)",
      "OpenableColumns.SIZE.equals(col)",
      "else row[i] = null;",
      "if (file == null) return null;"
    }) {
      check(providerSrc.contains(needle), "UpdateFileProvider query source has: " + needle);
    }
    String mainSrc = read("src/dev/warage/padfont/MainActivity.java");
    check(mainSrc.contains("AppUpdater.pruneUpdateDownloads(dir, apk.getName());")
            && mainSrc.contains("AppUpdater.pruneUpdateDownloads(new File(getCacheDir(), \"updates\"), null);")
            && mainSrc.indexOf("AppUpdater.verifySha256(apk, expected)")
                < mainSrc.indexOf("AppUpdater.pruneUpdateDownloads(dir, apk.getName());")
            && mainSrc.indexOf("AppUpdater.pruneUpdateDownloads(dir, apk.getName());")
                < mainSrc.indexOf("beginInstall(apk);", mainSrc.indexOf("AppUpdater.verifySha256(apk, expected)")),
        "MainActivity prunes older downloads only after the new APK verified and on install completion");

    // ---- 8b. v1.2.5: strict AppUpdater parser, asset-name safety, sha/tag strictness ----
    final String[] strictBad = {
      "{\"tag_name\":\"v1.2.5\",\"assets\":[{\"name\":\"a.apk\",\"size\":01}]}",
      "{\"tag_name\":\"v1.2.5\",\"assets\":[{\"name\":\"a.apk\",\"size\":1.}]}",
      "{\"tag_name\":\"v1.2.5\",\"assets\":[{\"name\":\"a.apk\",\"size\":1e}]}",
      "{\"tag_name\":\"v1.2.5\",\"assets\":[{\"name\":\"a.apk\",\"size\":+1}]}",
      "{\"tag_name\":\"v1.2.5\",\"name\":\"raw\nnewline\"}",
      "{\"tag_name\":123}",
      "{\"tag_name\":\"v1.2.5\",\"draft\":\"false\"}",
      "{\"tag_name\":\"v1.2.5\",\"assets\":[{\"name\":\"PadFont-1.2.5.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.2.5/PadFont-1.2.5.apk\",\"size\":\"100\"}]}",
      "{\"tag_name\":\"not-a-version\"}",
      "{\"tag_name\":\"v\"}"
    };
    int strictRejected = 0;
    for (String bad : strictBad) {
      boolean rejected = false;
      try {
        AppUpdater.parseLatestRelease(bad);
      } catch (IOException expected) {
        rejected = true;
      }
      if (rejected) strictRejected++;
    }
    check(strictRejected == strictBad.length,
        "strict JSON: leading zero / trailing dot / bare exponent / +number / raw control char / non-string field / non-number size / bad tag are rejected ("
            + strictRejected + "/" + strictBad.length + ")");
    AppUpdater.Release strictOk =
        AppUpdater.parseLatestRelease(
            "{\"tag_name\":\"v1.2.5\",\"draft\":false,\"prerelease\":false,\"assets\":[{\"name\":\"PadFont-1.2.5.apk\",\"size\":512000,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.2.5/PadFont-1.2.5.apk\"}]}");
    check("1.2.5".equals(strictOk.version) && strictOk.apkSize == 512000L,
        "strict JSON: a well-formed release with a numeric size still parses");
    AppUpdater.Release nullables =
        AppUpdater.parseLatestRelease(
            "{\"tag_name\":\"v1.2.5\",\"name\":null,\"body\":null,\"html_url\":null}");
    check("v1.2.5".equals(nullables.name) && nullables.body.isEmpty() && nullables.htmlUrl.isEmpty(),
        "strict JSON: nullable string fields still accept null");
    // A crafted asset name with path parts never becomes the download file name.
    AppUpdater.Release evil =
        AppUpdater.parseLatestRelease(
            "{\"tag_name\":\"v1.2.5\",\"assets\":["
                + "{\"name\":\"../evil.apk\",\"size\":10,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.2.5/e.apk\"},"
                + "{\"name\":\"PadFont-1.2.5.apk\",\"size\":20,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.2.5/PadFont-1.2.5.apk\"}]}");
    check("PadFont-1.2.5.apk".equals(evil.apkName) && "https://github.com/WaraGe/PadFont/releases/download/v1.2.5/PadFont-1.2.5.apk".equals(evil.apkUrl),
        "asset selection skips an unsafe path-like name and picks the safe PadFont-*.apk");
    AppUpdater.Release onlyEvil =
        AppUpdater.parseLatestRelease(
            "{\"tag_name\":\"v1.2.5\",\"assets\":[{\"name\":\"../evil.apk\",\"size\":10,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.2.5/e.apk\"}]}");
    check(onlyEvil.apkName == null && onlyEvil.apkUrl == null,
        "a release with only an unsafe asset name has no downloadable APK");
    check(AppUpdater.safeApkName("PadFont-1.2.5.apk") && !AppUpdater.safeApkName("../PadFont-1.2.5.apk")
            && !AppUpdater.safeApkName("PadFont-1.2.5.apk/../x.apk")
            && !AppUpdater.safeApkName("other-1.2.5.apk")
            && !AppUpdater.safeApkName("PadFont-1.2.5.apk.sha256")
            && !AppUpdater.safeApkName(null),
        "safeApkName accepts only plain PadFont-*.apk names");
    check(AppUpdater.safeApkName("PadFont-1.2.5.apk")
            && mainSrc.contains("AppUpdater.safeApkName(rel.apkName)"),
        "MainActivity re-checks the asset name before creating the download file");
    // parseSha256File: a 64-hex substring inside a longer hex run is not a SHA-256.
    check(AppUpdater.parseSha256File(abcSha + "a") == null,
        "parseSha256File rejects a 65-hex run (the old scanner returned its first 64 chars)");
    check(AppUpdater.parseSha256File("x " + abcSha + "f  " + abcSha) == null,
        "v1.3.8: parseSha256File refuses a line with a longer hex run / embedded hash (strict line form)");
    check(abcSha.equals(AppUpdater.parseSha256File(abcSha + "  PadFont-1.0.0.apk\r\n")),
        "v1.3.8: parseSha256File still accepts the standard '<hex>  <file>' line with CRLF");
    check(abcSha.equals(AppUpdater.parseSha256File("\uFEFF" + abcSha + "\n")),
        "v1.3.8: parseSha256File strips a stray BOM before the digest line");
    check(AppUpdater.parseSha256File(abcSha + "  a\n" + "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789" + "  b") == null,
        "v1.3.8: parseSha256File refuses two conflicting digests in one file");
    check(AppUpdater.parseSha256File(abcSha + "  " + "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789") == null,
        "v1.3.8: parseSha256File refuses a second 64-hex run in the file name part");
    check(AppUpdater.parseSha256File("PadFont-" + abcSha + ".apk") == null,
        "v1.3.8: parseSha256File refuses a digest embedded in a file name (no leading digest)");
    check(AppUpdater.parseSha256File("garbage " + abcSha) == null,
        "v1.3.8: parseSha256File refuses a digest that does not start the line");
    check(AppUpdater.parseSha256File(abcSha + "  a\n" + abcSha + "  b").equals(abcSha),
        "v1.3.8: parseSha256File accepts the same digest repeated on two lines");
    check(AppUpdater.isValidVersion("1.2.5") && AppUpdater.isValidVersion("1.2.5-beta.1")
            && !AppUpdater.isValidVersion("v1.2.5") && !AppUpdater.isValidVersion("1..2")
            && !AppUpdater.isValidVersion("latest") && !AppUpdater.isValidVersion("1.2.")
            && !AppUpdater.isValidVersion("") && !AppUpdater.isValidVersion(null),
        "isValidVersion accepts numeric versions and rejects the rest");
    int badTagThrown = 0;
    for (String badTag : new String[] {"v", "latest", "v1..2", "v1.2."}) {
      boolean thrown = false;
      try {
        AppUpdater.fallbackRelease(badTag);
      } catch (IOException expected) {
        thrown = true;
      }
      if (thrown) badTagThrown++;
    }
    check(badTagThrown == 4, "fallbackRelease rejects tags that do not carry a numeric version");
    check(AppUpdater.fallbackRelease("v1.2.5").apkName.equals("PadFont-1.2.5.apk")
            && AppUpdater.safeApkName(AppUpdater.fallbackRelease("v1.2.5").apkName),
        "fallbackRelease keeps the PadFont-<version>.apk naming rule for a real version tag");

    // ---- 8c. v1.2.8 security: download host allowlist, redirect hops, release page + notes ----
    String updaterV128 = read("src/dev/warage/padfont/AppUpdater.java");
    check(updaterV128.contains("public static boolean isAllowedDownloadUrl(String url)")
            && updaterV128.contains("if (!isAllowedDownloadUrl(target)) throw new IOException(\"disallowed download url\");")
            && updaterV128.contains("MAX_REDIRECT_HOPS = 5")
            && updaterV128.contains("setInstanceFollowRedirects(false)")
            && updaterV128.contains("private static HttpURLConnection openNoRedirect(")
            && updaterV128.contains("public static String httpGetAllowedString("),
        "v1.2.8 security: downloadToFile / httpGetAllowedString validate every redirect hop manually");
    // v1.3.0 security: the release API GET also follows redirects manually with isAllowedCheckUrl;
    // no automatic setInstanceFollowRedirects(true) connection helper remains in the source.
    check(updaterV128.contains("public static boolean isAllowedCheckUrl(String url)")
            && updaterV128.contains("static String httpGetFollowing(")
            && updaterV128.contains("if (allowed == null || !allowed.test(target)) throw new IOException(deniedMessage);")
            && updaterV128.contains("AppUpdater::isAllowedCheckUrl,\n        \"disallowed check url\"")
            && !updaterV128.contains("setInstanceFollowRedirects(true)")
            && !updaterV128.contains("private static HttpURLConnection open("),
        "v1.3.0 security: httpGetString / checkLatestFromUrls follow redirects manually with isAllowedCheckUrl (no auto-redirect helper)");
    check(AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.2.8/PadFont-1.2.8.apk")
            && AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.2.8/PadFont-1.2.8.apk.sha256")
            && AppUpdater.isAllowedDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset-2e65be/x")
            && AppUpdater.isAllowedDownloadUrl("https://release-assets.githubusercontent.com/x")
            && AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadFont/releases/latest")
            && AppUpdater.isAllowedDownloadUrl("https://github.com:443/WaraGe/PadFont/releases/download/v1.3.1/PadFont-1.3.1.apk")
            && AppUpdater.isAllowedDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset-2e65be/x?X-Amz-Signature=ab%2Fcd&X-Amz-Algorithm=AWS4-HMAC-SHA256"),
        "v1.2.8/v1.3.1 security: https GitHub release paths of this repository (signed query kept) are allowed download targets");
    check(!AppUpdater.isAllowedDownloadUrl("http://github.com/WaraGe/PadFont/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://evil.example/PadFont-1.2.8.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com.evil.example/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://user@github.com/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com:8443/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com:443/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/Other/Repo/releases/download/v1/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1/../Other/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1/%2e%2e/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/Other/Repo/releases/assets/1")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1/x.apk\u202E")
            && !AppUpdater.isAllowedDownloadUrl("file:///etc/passwd")
            && !AppUpdater.isAllowedDownloadUrl("javascript:alert(1)")
            && !AppUpdater.isAllowedDownloadUrl(null)
            && !AppUpdater.isAllowedDownloadUrl(""),
        "v1.2.8/v1.3.1 security: other schemes, hosts, repos, dot-segments, percent escapes, format chars, userinfo and ports are refused");
    check(AppUpdater.isAllowedReleasePageUrl("https://github.com/WaraGe/PadFont/releases/tag/v1.2.8")
            && AppUpdater.isAllowedReleasePageUrl("https://github.com/WaraGe/PadFont/releases/latest")
            && !AppUpdater.isAllowedReleasePageUrl("https://github.com/WaraGe/PadFont.evil/releases/tag/v1")
            && !AppUpdater.isAllowedReleasePageUrl("https://github.com/other/repo/releases/tag/v1")
            && !AppUpdater.isAllowedReleasePageUrl("https://github.com/WaraGe/PadFont/releases/../../Other/Repo")
            && !AppUpdater.isAllowedReleasePageUrl("https://github.com/WaraGe/PadFont/releases/tag/v1?x=" + repeat('a', 2048))
            && !AppUpdater.isAllowedReleasePageUrl("http://github.com/WaraGe/PadFont/releases/tag/v1")
            && !AppUpdater.isAllowedReleasePageUrl("https://github.com/WaraGe/PadFont/releases/tag/v1\u202Eevil")
            && !AppUpdater.isAllowedReleasePageUrl(null),
        "v1.2.8/v1.3.1 security: the release-page button only opens this repo's https /releases/ paths (no dot segments, >2048, format chars)");
    check(AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadFont/releases/latest")
            && AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadFont/releases/latest?per_page=1")
            && AppUpdater.isAllowedCheckUrl("https://api.github.com:443/repos/WaraGe/PadFont/releases/latest")
            && AppUpdater.isAllowedCheckUrl("https://github.com/WaraGe/PadFont/releases/latest")
            && AppUpdater.isAllowedCheckUrl("https://github.com/WaraGe/PadFont")
            && AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadFont"),
        "v1.3.0/v1.3.1 security: https api.github.com and github.com paths of this repository are allowed check URLs");
    check(!AppUpdater.isAllowedCheckUrl("http://api.github.com/repos/WaraGe/PadFont/releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://evil.example/repos/WaraGe/PadFont/releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/Other/Repo/releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://github.com/Other/Repo/releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://github.com/WaraGe/PadFont.evil/releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadFont/../../Other/Repo")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadFont/releases/latest?x=" + repeat('a', 2048))
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com.evil.example/repos/WaraGe/PadFont/releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://user@api.github.com/repos/WaraGe/PadFont/releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com:8443/repos/WaraGe/PadFont/releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadFont/../../Other/Repo")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadFont/releases/latest\u202E")
            && !AppUpdater.isAllowedCheckUrl(" api.github.com")
            && !AppUpdater.isAllowedCheckUrl("file:///etc/passwd")
            && !AppUpdater.isAllowedCheckUrl(null)
            && !AppUpdater.isAllowedCheckUrl(""),
        "v1.3.0 security: cleartext, other hosts/repos, userinfo, odd ports, dot-segments and format chars are refused as API check targets");
    check(!AppUpdater.isAllowedTagLocation("//evil.example/WaraGe/PadFont/releases/tag/v9.9.9")
            && !AppUpdater.isAllowedTagLocation("/Other/Repo/releases/tag/v9.9.9")
            && !AppUpdater.isAllowedTagLocation("/WaraGe/PadFont/releases/tag/../../Other/x")
            && !AppUpdater.isAllowedTagLocation("https://github.com/WaraGe/PadFont/releases/tag/../x")
            && AppUpdater.isAllowedTagLocation("/WaraGe/PadFont/releases/tag/v1.2.9?x=1")
            && !AppUpdater.isAllowedTagLocation("https://github.com/WaraGe/PadFont/releases/tag/v1\u202Eevil")
            && !AppUpdater.isAllowedTagLocation("/WaraGe/PadFont/releases/tag/latest-draft")
            && !AppUpdater.isAllowedTagLocation(" /WaraGe/PadFont/releases/tag/v1.2.9")
            && !AppUpdater.isAllowedTagLocation("/WaraGe/PadFont/releases/tag/" + repeat('9', 2048)),
        "v1.3.0/v1.3.1 security: a tag Location must be THIS repository's tag path with a real version (protocol-relative, other-path, bogus tag and >2048 refused)");
    check(AppUpdater.isAllowedDownloadUrl(
            new java.net.URL(new java.net.URL("https://github.com/WaraGe/PadFont/releases/download/v1.2.8/PadFont-1.2.8.apk"),
                "https://objects.githubusercontent.com/github-production-release-asset-2e65be/x").toString()),
        "v1.2.8 security: a redirect from github.com to objects.githubusercontent.com resolves to an allowed hop");
    check(!AppUpdater.isAllowedDownloadUrl(
            new java.net.URL(new java.net.URL("https://github.com/WaraGe/PadFont/releases/download/v1.2.8/PadFont-1.2.8.apk"),
                "https://evil.example/steal.apk").toString()),
        "v1.2.8 security: a redirect to an unrelated host resolves to a refused hop");
    String notesDirty = "@@@# 제목\u001b[31m 빨강\u001b[0m\n\n\u202E미리보기\u2028다음 줄\n" + repeat('a', 200);
    String cleanedNotes = AppUpdater.summarizeNotes(notesDirty, 6);
    check(cleanedNotes.contains("제목 빨강")
            && !cleanedNotes.contains("\u001b") && !cleanedNotes.contains("\u202E") && !cleanedNotes.contains("\u2028")
            && cleanedNotes.contains("미리보기")
            && cleanedNotes.length() < 400,
        "v1.2.8 security: release-note lines are sanitized and clipped before the update popup");
    String mainV128 = read("src/dev/warage/padfont/MainActivity.java");
    check(mainV128.contains("AppUpdater.httpGetAllowedString(")
            && mainV128.contains("AppUpdater.isAllowedReleasePageUrl(rel.htmlUrl)")
            && mainV128.contains("Guide.isWebUrl(link.url)")
            && mainV128.contains("if (!Guide.isWebUrl(url)) return;"),
        "v1.2.8 security: MainActivity uses the validated sha fetch, release-page check and Guide.isWebUrl");

    // ---- 8d. v1.2.9: parse-time asset URL check, 200-page tag check, release page + install summary ----
    AppUpdater.Release tamperedAssets =
        AppUpdater.parseLatestRelease(
            "{\"tag_name\":\"v1.2.9\",\"html_url\":\"javascript:alert(1)\",\"assets\":["
                + "{\"name\":\"PadFont-1.2.9.apk\",\"size\":100,\"browser_download_url\":\"http://evil.example/PadFont-1.2.9.apk\"},"
                + "{\"name\":\"PadFont-1.2.9.apk.sha256\",\"size\":64,\"browser_download_url\":\"https://evil.example/hash\"},"
                + "{\"name\":\"notes-1.2.9.apk\",\"size\":50,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.2.9/notes-1.2.9.apk\"}]}");
    check(tamperedAssets.apkName == null && tamperedAssets.apkUrl == null,
        "v1.2.9: asset URLs that fail isAllowedDownloadUrl are dropped at parse time (apk null)");
    check(tamperedAssets.htmlUrl.isEmpty(),
        "v1.2.9: an html_url outside this repo's https release pages is cleared at parse time");
    AppUpdater.Release goodAsset =
        AppUpdater.parseLatestRelease(
            "{\"tag_name\":\"v1.2.9\",\"html_url\":\"https://github.com/WaraGe/PadFont/releases/tag/v1.2.9\",\"assets\":["
                + "{\"name\":\"PadFont-1.2.9.apk\",\"size\":100,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.2.9/PadFont-1.2.9.apk\"},"
                + "{\"name\":\"PadFont-1.2.9.apk.sha256\",\"size\":64,\"browser_download_url\":\"https://evil.example/hash\"}]}");
    check("PadFont-1.2.9.apk".equals(goodAsset.apkName) && goodAsset.shaUrl == null,
        "v1.2.9: a bad .sha256 asset URL is dropped while the good GitHub APK URL is kept");
    check("https://github.com/WaraGe/PadFont/releases/tag/v1.2.9".equals(goodAsset.htmlUrl),
        "v1.2.9: a valid release html_url is kept");
    check("v1.3.0".equals(AppUpdater.tagFromLatestPageBody("<a href=\"/WaraGe/PadFont/releases/tag/v1.3.0\">latest</a>")),
        "v1.2.9: tag read from the 200 latest page body (closing quote ends the tag)");
    check(AppUpdater.tagFromLatestPageBody("<a href=\"/Other/Repo/releases/tag/v9.9.9\">x</a>") == null,
        "v1.2.9: a release link of another repository in the page body is ignored");
    check(AppUpdater.tagFromLatestPageBody("/WaraGe/PadFont/releases/tag/latest") == null
            && AppUpdater.tagFromLatestPageBody(null) == null,
        "v1.2.9: a non-version tag / null body is rejected");
    check("v2.1.0".equals(AppUpdater.tagFromLatestPageBody("x /WaraGe/PadFont/releases/tag/bad /WaraGe/PadFont/releases/tag/v2.1.0 ")),
        "v1.2.9: the first valid version tag in the body wins");
    check(AppUpdater.isAllowedTagLocation("https://github.com/WaraGe/PadFont/releases/tag/v1.2.9")
            && AppUpdater.isAllowedTagLocation("/WaraGe/PadFont/releases/tag/v1.2.9")
            && !AppUpdater.isAllowedTagLocation("https://evil.example/WaraGe/PadFont/releases/tag/v1.2.9")
            && !AppUpdater.isAllowedTagLocation("https://github.com/Other/Repo/releases/tag/v1.2.9")
            && !AppUpdater.isAllowedTagLocation("http://github.com/WaraGe/PadFont/releases/tag/v1.2.9")
            && !AppUpdater.isAllowedTagLocation(null),
        "v1.2.9: tag redirect Location is limited to this repo's https /releases/tag/ path");
    check(AppUpdater.releasePageUrl("https://github.com/WaraGe/PadFont/releases/tag/v1.2.9")
            .equals("https://github.com/WaraGe/PadFont/releases/tag/v1.2.9"),
        "v1.2.9: a validated release html_url is used as the release page");
    check(AppUpdater.releasePageUrl("https://evil.example/x").equals(AppUpdater.RELEASES_LATEST_WEB)
            && AppUpdater.releasePageUrl("javascript:alert(1)").equals(AppUpdater.RELEASES_LATEST_WEB)
            && AppUpdater.releasePageUrl(null).equals(AppUpdater.RELEASES_LATEST_WEB),
        "v1.2.9: an invalid release page falls back to the fixed https latest-releases page");
    check(AppUpdater.shortSha(abcSha).equals("ba7816bf8f01\u2026")
            && AppUpdater.shortSha("abc").equals("abc") && AppUpdater.shortSha(null).isEmpty(),
        "v1.2.9: shortSha shortens a 64-hex hash and leaves short/null values safe");
    check("update_signer_match".equals(AppUpdater.signerSummaryKey(AppUpdater.SIGNER_MATCH))
            && "update_signer_mismatch".equals(AppUpdater.signerSummaryKey(AppUpdater.SIGNER_MISMATCH))
            && "update_signer_unknown".equals(AppUpdater.signerSummaryKey(AppUpdater.SIGNER_UNKNOWN)),
        "v1.2.9: signer summary keys map every signer state");
    check(Lang.hasKey("update_install_summary") && Lang.hasKey("update_pending_apk")
            && Lang.hasKey("update_open_release_page"),
        "v1.2.9: install summary, pending APK and release page strings exist in 6 languages");
    String mainV129 = read("src/dev/warage/padfont/MainActivity.java");
    check(mainV129.contains("AppUpdater.releasePageUrl(lastUpdatePageUrl)")
            && mainV129.contains("AppUpdater.shortSha(pendingApkSha)")
            && mainV129.contains("AppUpdater.signerSummaryKey(pendingApkSigner)")
            && mainV129.contains("P_UPDATE_PAGE = \"update_page\"")
            && mainV129.contains("private void refreshPendingSummary()")
            && mainV129.contains("private int signerStateFor(android.content.pm.PackageInfo archive)"),
        "v1.2.9: update card wires the verified release page link and the pending-APK SHA/signer summary");
    check(mainV129.contains("P_PICKED_NAME = \"picked_name\"")
            && mainV129.contains("private void restorePickedCache()")
            && mainV129.contains("picked-font.ttf.tmp")
            && mainV129.contains("restorePickedCache();"),
        "v1.2.9: the last picked font preview is restored from the atomic cache copy + saved display name");

    // ---- v1.3.1: decimal APK size, truncated page reads, shared URL rules ----
    check("0 B".equals(AppUpdater.formatBytes(0L))
            && "999 B".equals(AppUpdater.formatBytes(999L))
            && "1.00 KB".equals(AppUpdater.formatBytes(1000L))
            && "565.30 KB".equals(AppUpdater.formatBytes(565300L))
            && "1.00 MB".equals(AppUpdater.formatBytes(1000000L))
            && "1.23 MB".equals(AppUpdater.formatBytes(1234567L))
            && "999.99 KB".equals(AppUpdater.formatBytes(999994L)),
        "v1.3.1: formatBytes uses decimal KB/MB (1,000,000 B = 1.00 MB, no KiB/MiB)");
    check("1.00 MB".equals(AppUpdater.formatBytes(999999L)),
        "v1.3.1 audit: 999,999 B rounds up to 1.00 MB instead of printing 1000.00 KB");
    check("1.00 MB".equals(AppUpdater.formatBytes(999995L))
            && "1.00 GB".equals(AppUpdater.formatBytes(999999999L))
            && "1.00 TB".equals(AppUpdater.formatBytes(999999999999L))
            && "".equals(AppUpdater.formatBytes(-1L))
            && !AppUpdater.formatBytes(1234567L).contains("iB"),
        "v1.3.1: unit promotion works at KB→MB, MB→GB and GB→TB; negative is empty; no binary units");
    check(AppUpdater.hasUrlSafeChars("https://github.com/a?b=c%20d")
            && !AppUpdater.hasUrlSafeChars("https://github.com/a b")
            && !AppUpdater.hasUrlSafeChars("https://github.com/a\u202E")
            && !AppUpdater.hasUrlSafeChars("https://github.com/a\t")
            && !AppUpdater.hasUrlSafeChars(null),
        "v1.3.1: hasUrlSafeChars refuses whitespace, controls and invisible format characters");
    check("v1.3".equals(AppUpdater.tagFromLatestPageBody("/WaraGe/PadFont/releases/tag/v1.3"))
            && AppUpdater.tagFromLatestPageBody("/WaraGe/PadFont/releases/tag/v1.3", true) == null,
        "v1.3.1: a tag candidate cut at the read cap (ends at body end) is dropped only when the body was truncated");
    check("v1.3.1".equals(AppUpdater.tagFromLatestPageBody(
            "<a href=\"/WaraGe/PadFont/releases/tag/v1.3.1\">x</a> and more", true)),
        "v1.3.1: a complete tag link before the truncated tail is still accepted");
    StringBuilder bigPage = new StringBuilder();
    bigPage.append("<html>");
    for (int i = 0; i < 300000; i++) bigPage.append("x");
    bigPage.append("<a href=\"/WaraGe/PadFont/releases/tag/v1.5.0\">latest</a>");
    for (int i = 0; i < 300000; i++) bigPage.append("y");
    byte[] bigBytes = bigPage.toString().getBytes(StandardCharsets.UTF_8);
    String bigTag =
        AppUpdater.readHtmlTagScoped(new java.io.ByteArrayInputStream(bigBytes), 512 * 1024);
    check(bigBytes.length > 512 * 1024 && "v1.5.0".equals(bigTag),
        "v1.3.1 audit: a 200 /releases/latest page larger than 512 KB no longer fails ('response too large') — the tag before the cap is read");
    StringBuilder cutPage = new StringBuilder();
    for (int i = 0; i < 512 * 1024 - 37; i++) cutPage.append('z');
    cutPage.append("/WaraGe/PadFont/releases/tag/v1.6");
    cutPage.append("0000000000");
    byte[] cutBytes = cutPage.toString().getBytes(StandardCharsets.UTF_8);
    check(AppUpdater.readHtmlTagScoped(new java.io.ByteArrayInputStream(cutBytes), 512 * 1024) == null,
        "v1.3.1: a tag fragment cut by the 512 KB cap is discarded");
    check(AppUpdater.readHtmlTagScoped(
            new java.io.ByteArrayInputStream("<a href=\"/WaraGe/PadFont/releases/tag/v2.0.0\">x</a>".getBytes(StandardCharsets.UTF_8)),
            512 * 1024).equals("v2.0.0") && AppUpdater.readHtmlTagScoped(null, 0) == null,
        "v1.3.1: readHtmlTagScoped reads a normal short page and tolerates a null stream");
    check(updaterSrc.contains("public static String formatBytes(long bytes)")
            && updaterSrc.contains("static boolean hasUrlSafeChars(String s)")
            && updaterSrc.contains("static String readHtmlTagScoped(InputStream in, int maxBytes)")
            && updaterSrc.contains("public static String tagFromLatestPageBody(String body, boolean truncatedAtEnd)")
            && updaterSrc.contains("static String fetchLatestTag(String webLatestUrl, java.util.function.Predicate<String> hopAllowed)")
            && updaterSrc.contains("Math.round(v * 100.0) >= 100000L"),
        "v1.3.1: AppUpdater source has formatBytes, hasUrlSafeChars, truncated page tags and policy-aware multi-hop fetchLatestTag");
    check(Lang.hasKey("update_apk_size")
            && mainV129.contains("AppUpdater.formatBytes(pendingInstall.length())")
            && mainV129.contains("AppUpdater.formatBytes(pendingRelease.apkSize)")
            && mainV129.contains("AppUpdater.formatBytes(rel.apkSize)"),
        "v1.3.1: the update card and dialog show decimal APK size (pending file, known release, popup)");

    // ---- v1.3.2: exact asset hosts, 2048 URL cap, 302 Location shape, collapsible notes, fingerprint ----
    check(AppUpdater.DOWNLOAD_URL_MAX == 2048,
        "v1.3.2: DOWNLOAD_URL_MAX is 2048 (the real GitHub 302 Location is about 947 characters)");
    check(AppUpdater.isAllowedDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset-2e65be/x")
            && AppUpdater.isAllowedDownloadUrl("https://release-assets.githubusercontent.com/github-production-release-asset/1508845106/abc"),
        "v1.3.2: the exact GitHub release-asset hosts objects/release-assets.githubusercontent.com are accepted");
    check(!AppUpdater.isAllowedDownloadUrl("https://raw.githubusercontent.com/WaraGe/PadFont/main/x")
            && !AppUpdater.isAllowedDownloadUrl("https://user-images.githubusercontent.com/1/x.png")
            && !AppUpdater.isAllowedDownloadUrl("https://gist.githubusercontent.com/1/x")
            && !AppUpdater.isAllowedDownloadUrl("https://evil.githubusercontent.com/x")
            && !AppUpdater.isAllowedDownloadUrl("https://objects.githubusercontent.com.evil.example/x")
            && !AppUpdater.isAllowedDownloadUrl("https://sub.objects.githubusercontent.com/x"),
        "v1.3.2 audit: the githubusercontent allowlist is exact — raw/user-images/gist/subdomain hosts are refused");
    StringBuilder realLocation = new StringBuilder(
        "https://release-assets.githubusercontent.com/github-production-release-asset/1508845106/a2ccebe4-3771-40ea-9aeb-e097dbe84f2f?sp=r&sv=2018-11-09&sr=b&spr=https&se=2026-12-29T08%3A41%3A36Z&rscd=attachment%3B+filename%3DPadFont-1.3.2.apk&rsct=application%2Fvnd.android.package-archive&sig=");
    while (realLocation.length() < 947) realLocation.append('a');
    check(realLocation.length() == 947 && AppUpdater.isAllowedDownloadUrl(realLocation.toString()),
        "v1.3.2: a real-size 947-char signed 302 Location on release-assets.githubusercontent.com passes the download policy");
    StringBuilder overCap = new StringBuilder(realLocation);
    while (overCap.length() <= AppUpdater.DOWNLOAD_URL_MAX) overCap.append('a');
    check(!AppUpdater.isAllowedDownloadUrl(overCap.toString()),
        "v1.3.2: a download URL longer than DOWNLOAD_URL_MAX (2048) is refused");
    String fpFull = "408e290bda558fecf8bf5031134cba5d64ac4d55b7aa29ee6cae21c908fd239d";
    check("408e290b\u2026fd239d".equals(AppUpdater.shortFingerprint(fpFull))
            && "408e290b\u2026fd239d".equals(AppUpdater.shortFingerprint(fpFull.toUpperCase()))
            && "".equals(AppUpdater.shortFingerprint("abc"))
            && "".equals(AppUpdater.shortFingerprint(fpFull + "0"))
            && "".equals(AppUpdater.shortFingerprint(repeat('z', 64)))
            && "".equals(AppUpdater.shortFingerprint(null)),
        "v1.3.2: shortFingerprint shows first 8…last 6 hex of a 64-hex digest and rejects anything else");
    StringBuilder longNotes = new StringBuilder();
    for (int i = 0; i < 60; i++) {
      longNotes.append("- line ").append(i).append(' ').append(repeat('x', 80)).append('\n');
    }
    String longBody = longNotes.toString();
    check(AppUpdater.notesCollapsible(longBody),
        "v1.3.2: long release notes are collapsible");
    check(!AppUpdater.notesCollapsible("Just one short line")
            && !AppUpdater.notesCollapsible("")
            && !AppUpdater.notesCollapsible(null),
        "v1.3.2: short or empty release notes are not collapsible");
    String notesFull = AppUpdater.notesFull(longBody);
    check(notesFull.length() <= AppUpdater.NOTES_FULL_MAX_CHARS
            && notesFull.length() > AppUpdater.NOTES_SUMMARY_CHARS
            && notesFull.contains("line 0")
            && notesFull.contains("line 20")
            && notesFull.endsWith("\u2026"),
        "v1.3.2: notesFull returns cleaned multi-line notes capped at 4000 chars");
    String notesFullDirty = AppUpdater.notesFull(notesDirty);
    check(notesFullDirty.contains("제목 빨강")
            && !notesFullDirty.contains("\u001b")
            && !notesFullDirty.contains("\u202E"),
        "v1.3.2: notesFull sanitizes control/format characters like summarizeNotes");
    String collapsed = AppUpdater.summarizeNotes(longBody, AppUpdater.MAX_NOTES_LINES);
    check(collapsed.split("\n").length == AppUpdater.MAX_NOTES_LINES
            && collapsed.length() < notesFull.length(),
        "v1.3.2: the collapsed summary stays at MAX_NOTES_LINES while the expanded full notes show more");
    StringBuilder emojiBody = new StringBuilder();
    for (int i = 0; i < 40; i++) {
      for (int j = 0; j < 50; j++) emojiBody.append("\uD83D\uDE00");
      emojiBody.append('\n');
    }
    String emojiFull = AppUpdater.notesFull(emojiBody.toString());
    check(emojiFull.length() <= AppUpdater.NOTES_FULL_MAX_CHARS
            && emojiFull.endsWith("\u2026")
            && !Character.isHighSurrogate(emojiFull.charAt(emojiFull.length() - 2)),
        "v1.3.2: notesFull truncates at 4000 chars without splitting a surrogate pair (emoji)");
    String updaterV132 = read("src/dev/warage/padfont/AppUpdater.java");
    check(updaterV132.contains("public static final int DOWNLOAD_URL_MAX = 2048;")
            && updaterV132.contains("public static final int NOTES_SUMMARY_CHARS = 220;")
            && updaterV132.contains("public static final int NOTES_FULL_MAX_CHARS = 4000;")
            && updaterV132.contains("public static String shortFingerprint(String sha256)")
            && updaterV132.contains("public static boolean notesCollapsible(String body)")
            && updaterV132.contains("public static String notesFull(String body)")
            && !updaterV132.contains("endsWith(\".githubusercontent.com\")"),
        "v1.3.2: AppUpdater has the 2048 URL cap, note helpers, shortFingerprint and no wildcard githubusercontent host");
    String mainV132 = read("src/dev/warage/padfont/MainActivity.java");
    check(mainV132.contains("P_UPDATE_LAST_OK = \"update_last_ok\"")
            && mainV132.contains("P_UPDATE_LAST_ERROR = \"update_last_error\"")
            && mainV132.contains("recordCheckFailure(err);")
            && mainV132.contains(".putLong(P_UPDATE_LAST_MS, System.currentTimeMillis())")
            && mainV132.contains(".putBoolean(P_UPDATE_LAST_OK, false)")
            && mainV132.contains(".putString(P_UPDATE_LAST_ERROR, reason)"),
        "v1.3.2: an unexpected check failure records the failure time, last_ok=false and the reason");
    check(mainV132.contains("P_UPDATE_NOTES = \"update_notes\"")
            && mainV132.contains("P_UPDATE_NOTES_OPEN = \"update_notes_open\"")
            && mainV132.contains("AppUpdater.notesCollapsible(notesBody)")
            && mainV132.contains("AppUpdater.notesFull(notesBody)")
            && mainV132.contains("Lang.t(expanded ? \"update_notes_less\" : \"update_notes_more\")")
            && mainV132.contains("AppUpdater.shortFingerprint(AppUpdater.sha256Hex(sigs[0].toByteArray()))")
            && mainV132.contains("Lang.f(\"update_signer_fingerprint\", installedSignerFp)")
            && mainV132.contains("Lang.f(\"update_pending_signer_fingerprint\", pendingApkSignerFp)"),
        "v1.3.2: the update card collapses/expands release notes (state kept) and shows installed + pending signer fingerprints");
    check(Lang.hasKey("update_notes_more") && Lang.hasKey("update_notes_less")
            && Lang.hasKey("update_signer_fingerprint") && Lang.hasKey("update_pending_signer_fingerprint"),
        "v1.3.2: note toggle and signer fingerprint strings exist in 6 languages");

    // ---- v1.3.3: isSha256Hex, linear heading strip, full notes keep long lines, first hop ----
    check(AppUpdater.isSha256Hex(fpFull)
            && AppUpdater.isSha256Hex(fpFull.toUpperCase(java.util.Locale.ROOT))
            && !AppUpdater.isSha256Hex(fpFull.substring(1))
            && !AppUpdater.isSha256Hex(fpFull + "0")
            && !AppUpdater.isSha256Hex(" " + fpFull)
            && !AppUpdater.isSha256Hex(repeat('g', 64))
            && !AppUpdater.isSha256Hex(null)
            && !AppUpdater.isSha256Hex(""),
        "v1.3.3: isSha256Hex accepts exactly 64 hex chars (either case) and rejects short/long/spaced/non-hex values");
    check("Title\nHead\nNoSpace\n- item".equals(
            AppUpdater.summarizeNotes("# # Title\n###   Head\n#NoSpace\n- item", 6)),
        "v1.3.3: the linear heading scan keeps the old semantics (# # Title, ### Head, #NoSpace)");
    StringBuilder hashFlood = new StringBuilder();
    for (int i = 0; i < 200000; i++) hashFlood.append('#');
    hashFlood.append(' ').append("After heading");
    long hashT0 = System.nanoTime();
    String floodOut = AppUpdater.summarizeNotes(hashFlood.toString(), 6);
    long hashMs = (System.nanoTime() - hashT0) / 1000000L;
    check("After heading".equals(floodOut) && hashMs < 2000L,
        "v1.3.3 audit: a 200,000-'#' heading line is stripped in linear time (" + hashMs + " ms) and keeps its text");
    String veryLongLine = "- " + repeat('y', 500);
    String summaryLong = AppUpdater.summarizeNotes(veryLongLine, 6);
    String fullLong = AppUpdater.notesFull(veryLongLine);
    check(summaryLong.endsWith("\u2026") && summaryLong.length() <= 141
            && fullLong.equals(veryLongLine),
        "v1.3.3 audit: expanded notes keep a 500-char line complete while the 6-line summary still shortens it to 140 chars");
    StringBuilder manyLines = new StringBuilder();
    for (int i = 0; i < 5000; i++) {
      manyLines.append("- line ").append(i).append(' ').append(repeat('x', 60)).append('\n');
    }
    long capT0 = System.nanoTime();
    String cappedFull = AppUpdater.notesFull(manyLines.toString());
    long capMs = (System.nanoTime() - capT0) / 1000000L;
    check(cappedFull.length() <= AppUpdater.NOTES_FULL_MAX_CHARS
            && cappedFull.endsWith("\u2026")
            && cappedFull.contains("line 0")
            && !cappedFull.contains("line 4999")
            && capMs < 2000L,
        "v1.3.3: notesFull stops once the 4,000-char cap is exceeded (" + capMs + " ms)");
    String updaterV133 = read("src/dev/warage/padfont/AppUpdater.java");
    check(updaterV133.contains("public static boolean isSha256Hex(String s)")
            && updaterV133.contains("if (!isSha256Hex(sha256)) return \"\";")
            && updaterV133.contains("while (i < n && (line.charAt(i) == '#' || line.charAt(i) == ' ')) i++;")
            && !updaterV133.contains("while (line.startsWith(\"#\")) line = line.substring(1).trim();")
            && updaterV133.contains("final int lineCap = maxChars > 0 ? maxChars : 140;"),
        "v1.3.3: AppUpdater has isSha256Hex, the linear heading scan and the full-notes line cap");

    // ---- v1.3.4: asset size bounds (PadCTS v1.3.5 / NextStop v0.1.25 cross-patch) ----
    check(AppUpdater.isValidAssetSize(1L) && AppUpdater.isValidAssetSize(573492L)
            && AppUpdater.isValidAssetSize(AppUpdater.MAX_APK_BYTES)
            && !AppUpdater.isValidAssetSize(0L) && !AppUpdater.isValidAssetSize(-1L)
            && !AppUpdater.isValidAssetSize(AppUpdater.MAX_APK_BYTES + 1L)
            && !AppUpdater.isValidAssetSize(Long.MAX_VALUE)
            && !AppUpdater.isValidAssetSize(Long.MIN_VALUE)
            && AppUpdater.cleanAssetSize(573492L) == 573492L
            && AppUpdater.cleanAssetSize(0L) == 0L && AppUpdater.cleanAssetSize(-1L) == 0L
            && AppUpdater.cleanAssetSize(AppUpdater.MAX_APK_BYTES + 1L) == 0L
            && AppUpdater.cleanAssetSize(Long.MAX_VALUE) == 0L,
        "v1.3.4: isValidAssetSize accepts 1…MAX_APK_BYTES; cleanAssetSize refuses 0, negative and overflowing sizes");
    String sizeJsonTemplate =
        "{\"tag_name\":\"v9.9.9\",\"name\":\"size\",\"body\":\"\",\"html_url\":\"https://github.com/WaraGe/PadFont/releases/tag/v9.9.9\",\"assets\":[{\"name\":\"PadFont-9.9.9.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v9.9.9/PadFont-9.9.9.apk\",\"size\":%s}]}";
    check(AppUpdater.parseLatestRelease(String.format(sizeJsonTemplate, "-1")).apkSize == 0L
            && AppUpdater.parseLatestRelease(String.format(sizeJsonTemplate, "0")).apkSize == 0L
            && AppUpdater.parseLatestRelease(String.format(sizeJsonTemplate, "999999999999999999")).apkSize == 0L
            && AppUpdater.parseLatestRelease(String.format(sizeJsonTemplate, "1e30")).apkSize == 0L
            && AppUpdater.parseLatestRelease(String.format(sizeJsonTemplate, "" + (AppUpdater.MAX_APK_BYTES + 1L))).apkSize == 0L
            && AppUpdater.parseLatestRelease(String.format(sizeJsonTemplate, "" + AppUpdater.MAX_APK_BYTES)).apkSize == AppUpdater.MAX_APK_BYTES
            && AppUpdater.parseLatestRelease(String.format(sizeJsonTemplate, "573492")).apkSize == 573492L,
        "v1.3.4: parsed release JSON refuses negative/zero/overflowing/1e30/over-cap asset sizes (apkSize 0) while keeping valid sizes");
    check(new AppUpdater.Asset("PadFont-9.9.9.apk", "https://x", null, -5L).size == 0L
            && new AppUpdater.Asset("PadFont-9.9.9.apk", "https://x", null, 0L).size == 0L
            && new AppUpdater.Asset("PadFont-9.9.9.apk", "https://x", null, AppUpdater.MAX_APK_BYTES + 1L).size == 0L
            && new AppUpdater.Asset("PadFont-9.9.9.apk", "https://x", null, Long.MAX_VALUE).size == 0L
            && new AppUpdater.Asset("PadFont-9.9.9.apk", "https://x", null, 573492L).size == 573492L,
        "v1.3.4: the Asset constructor sanitizes size to 0 for negative/zero/over-cap/overflow values");
    String updaterV134 = read("src/dev/warage/padfont/AppUpdater.java");
    check(updaterV134.contains("public static boolean isValidAssetSize(long size)")
            && updaterV134.contains("public static long cleanAssetSize(long size)")
            && updaterV134.contains("this.size = cleanAssetSize(size);")
            && updaterV134.contains("this.apkSize = cleanAssetSize(apkSize);")
            && updaterV134.contains("USER_AGENT = \"PadFont/2.0.2\";"),
        "v1.3.4: AppUpdater source applies cleanAssetSize to Asset and Release.apkSize and carries the current 1.3.15 User-Agent");

    // ---- v1.3.5: release-path asset binding (SmoothOS v0.4.5 · PadRemote v0.1.24 · PadCTS v1.3.6) ----
    check(AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.5.apk")
            && AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.5.apk.sha256")
            && AppUpdater.isAllowedDownloadUrl("https://github.com:443/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.5.apk")
            && AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.3.5-beta.1/PadFont-1.3.5-beta.1.apk")
            && AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadFont/releases/latest")
            && AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadFont/releases/assets/123")
            && AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadFont/releases")
            && AppUpdater.isAllowedDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset-2e65be/x?X-Amz-Signature=ab%2Fcd"),
        "v1.3.5: github.com download paths bind exactly <tag>/PadFont-<ver>.apk[.sha256] and api.github.com only allows this repo's releases endpoints");
    check(!AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.4.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.5.apk.sig")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.3.5/extra/PadFont-1.3.5.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/V1.3.5/PadFont-1.3.5.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/PadFont-1.3.5.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.5.apk/")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.3.5/../v1.3.5/PadFont-1.3.5.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.5.apk.sha256.sig")
            && !AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadFont/issues")
            && !AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadFont")
            && !AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/Other/Repo/releases/assets/1"),
        "v1.3.5: mismatched tags/assets, extra segments, uppercase V, other API paths and other repos are refused as downloads");
    AppUpdater.Release mismatchedAsset =
        AppUpdater.parseLatestRelease(
            "{\"tag_name\":\"v1.3.5\",\"assets\":["
                + "{\"name\":\"PadFont-1.3.4.apk\",\"size\":100,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.4.apk\"}]}");
    check(mismatchedAsset.apkName == null && mismatchedAsset.apkUrl == null,
        "v1.3.5: an asset URL whose tag/asset pair does not match the release version is dropped at parse time");
    String updaterV135 = read("src/dev/warage/padfont/AppUpdater.java");
    check(updaterV135.contains("static boolean releaseDownloadPath(String path)")
            && updaterV135.contains("return releaseDownloadPath(path);")
            && updaterV135.contains("path.equals(\"/repos/\" + REPO + \"/releases\")")
            && updaterV135.contains("static Object parseJsonDocument(String json)"
            ),
        "v1.3.5: AppUpdater source has releaseDownloadPath, the releases-only api path and parseJsonDocument");

    // ---- v1.3.5: UpdateHistory (three-line check history) ----
    final long histAt = 1798536000000L;
    String hist0 = UpdateHistory.append("", true, histAt, "");
    check(hist0.equals("[{\"ok\":true,\"at\":1798536000000,\"error\":\"\"}]"),
        "v1.3.5: UpdateHistory.append serialises a success record");
    String hist1 = UpdateHistory.append(hist0, false, histAt + 1000L, "HTTP 403 rate limited");
    String hist2 = UpdateHistory.append(hist1, true, histAt + 2000L, "");
    String hist3 = UpdateHistory.append(hist2, false, histAt + 3000L, "timeout");
    List<UpdateHistory.Record> parsedHist = UpdateHistory.parse(hist3);
    check(parsedHist.size() == 4
            && parsedHist.get(0).atMs == histAt + 3000L && !parsedHist.get(0).ok && "timeout".equals(parsedHist.get(0).error)
            && parsedHist.get(1).atMs == histAt + 2000L && parsedHist.get(1).ok
            && parsedHist.get(2).atMs == histAt + 1000L && !parsedHist.get(2).ok && "HTTP 403 rate limited".equals(parsedHist.get(2).error)
            && parsedHist.get(3).atMs == histAt && parsedHist.get(3).ok,
        "v1.3.5: UpdateHistory keeps the newest records newest-first with ok/at/error (v1.3.9: up to 5)");
    check(parsedHist.get(0).hasError() && !parsedHist.get(1).hasError() && parsedHist.get(2).hasError(),
        "v1.3.5: Record.hasError() is true only for a failure with a reason");
    String dirtyErr = "\u001b[31mbad\u001b[0m\nline\u202Erev\uD83D\uDE00" + repeat('x', 200);
    String cleanErr = UpdateHistory.sanitizeError(dirtyErr);
    check(cleanErr.length() <= UpdateHistory.MAX_ERROR_CHARS
            && cleanErr.endsWith("\u2026")
            && !cleanErr.contains("\u001b") && !cleanErr.contains("\u202E") && !cleanErr.contains("\n")
            && cleanErr.startsWith("bad linerev\uD83D\uDE00"),
        "v1.3.5: sanitizeError strips ANSI/control/FORMAT, folds newlines, keeps surrogate pairs and clips to 120");
    StringBuilder giantErr = new StringBuilder();
    for (int i = 0; i < 200000; i++) giantErr.append('a');
    long errT0 = System.nanoTime();
    String cleanGiant = UpdateHistory.sanitizeError(giantErr.toString());
    long errMs = (System.nanoTime() - errT0) / 1000000L;
    check(cleanGiant.length() <= UpdateHistory.MAX_ERROR_CHARS && errMs < 2000L,
        "v1.3.5: sanitizeError caps a huge exception text before cleaning (" + errMs + " ms)");
    String quoted = UpdateHistory.append("", false, histAt, "say \"hi\" \\ slash");
    List<UpdateHistory.Record> quotedBack = UpdateHistory.parse(quoted);
    check(quotedBack.size() == 1 && "say \"hi\" \\ slash".equals(quotedBack.get(0).error),
        "v1.3.5: quotes and backslashes in a failure reason survive the JSON round trip");
    check(UpdateHistory.parse(null).isEmpty() && UpdateHistory.parse("").isEmpty()
            && UpdateHistory.parse("not json").isEmpty()
            && UpdateHistory.parse("{\"ok\":true}").isEmpty()
            && UpdateHistory.parse("[" + repeat('x', UpdateHistory.MAX_RAW_CHARS + 1) + "]").isEmpty(),
        "v1.3.5: a damaged or over-long stored history parses as an empty list, never throws");
    String tamperedHist =
        "[{\"ok\":\"true\",\"at\":" + histAt + "},{\"ok\":true,\"at\":0},{\"ok\":true,\"at\":-5},{\"ok\":true,\"at\":1.5},"
            + "{\"ok\":true,\"at\":99999999999999999},{\"ok\":false,\"at\":" + histAt + ",\"error\":\"\\u001b[31mboom\"},"
            + "{\"ok\":true,\"at\":" + (histAt + 7L) + "}] ";
    List<UpdateHistory.Record> tamperedParsed = UpdateHistory.parse(tamperedHist);
    check(tamperedParsed.size() == 2
            && !tamperedParsed.get(0).ok && "boom".equals(tamperedParsed.get(0).error)
            && tamperedParsed.get(1).ok && tamperedParsed.get(1).atMs == histAt + 7L,
        "v1.3.5: tampered entries (string ok, zero/negative/fractional/huge at) are skipped while valid ones remain");
    String keepPrev = UpdateHistory.append(hist1, true, 0L, "");
    check(UpdateHistory.parse(keepPrev).size() == 2 && UpdateHistory.parse(keepPrev).get(0).atMs == histAt + 1000L
            && UpdateHistory.parse(keepPrev).get(0).ok == false,
        "v1.3.5: append with a zero/negative time does not store a bogus record and keeps the previous history");
    check(AppUpdater.parseJsonDocument("not json") == null
            && AppUpdater.parseJsonDocument("[1,2]") instanceof List,
        "v1.3.5: parseJsonDocument returns null for invalid JSON and the parsed value otherwise");

    // ---- v1.3.5: update card/popup/compare source checks ----
    check(mainSrc.contains("UpdateHistory.parse(safeStringPref(p, P_UPDATE_HISTORY, \"\"))")
            && mainSrc.contains("UpdateHistory.cleanElapsed((System.nanoTime() - checkStartNanos) / 1_000_000L)")
            && mainSrc.contains("recordCheckHistory(\n                res.ok, System.currentTimeMillis(), res.ok ? \"\" : res.error, elapsedMs);")
            && mainSrc.contains("Lang.f(\"update_history_title\", checkHistory.size())")
            && mainSrc.contains("UpdateHistory.line(rec, formatHistoryTime(rec.atMs))")
            && mainSrc.contains("final String releasePage = AppUpdater.releasePageUrl(rel.htmlUrl);")
            && mainSrc.split("\\(\\) -> openUrl\\(releasePage\\)", -1).length - 1 == 2
            && mainSrc.split("\\(\\) -> copyReleasePage\\(releasePage\\)", -1).length - 1 == 2
            && mainSrc.split("\\(\\) -> shareReleasePage\\(releasePage\\)", -1).length - 1 == 2
            && mainSrc.contains("private static final String P_UPDATE_NOTES_VERSION = \"update_notes_version\";")
            && mainSrc.contains("private static final String P_UPDATE_SHA_APK = \"update_sha_apk\";")
            && mainSrc.contains("private static String safeStringPref(SharedPreferences prefs, String key, String def)")
            && mainSrc.contains("private static boolean safeBoolPref(SharedPreferences prefs, String key, boolean def)")
            && mainSrc.contains("private static long safeLongPref(SharedPreferences prefs, String key, long def)")
            && mainSrc.contains("Object v = snapshotPrefs(prefs).get(key);")
            && mainSrc.contains("syncNotesVersion(uiPrefs, rel.displayTag());")
            && mainSrc.contains("notesExpanded = safeBoolPref(uiPrefs, P_UPDATE_NOTES_OPEN, false);")
            && mainSrc.contains("syncShaApk(uiPrefs, pendingInstall.getName());")
            && mainSrc.contains("CompareSample.filterInsert(dest, dstart, dend, source, start, end)")
            && mainSrc.contains("Lang.t(\"compare_limit_note\")")
            && !mainSrc.contains("uiPrefs.getBoolean(P_UPDATE_NOTES_OPEN") ,
        "v1.3.5: MainActivity shows the 3-line history, records it for every check, adds popup link rows, uses safe typed prefs and filters the compare field");
    check(Lang.hasKey("update_history_title") && Lang.hasKey("update_hist_ok") && Lang.hasKey("update_hist_fail")
            && Lang.hasKey("compare_limit_note"),
        "v1.3.5: update history and compare limit strings exist in 6 languages");
    check(UpdateHistory.MAX_RECORDS == 10 && UpdateHistory.MAX_ERROR_CHARS == 120 && UpdateHistory.MAX_RAW_CHARS == 16384,
        "v1.3.9 · v1.3.19: UpdateHistory keeps the documented 10-record / 120-char / 16,384-raw limits");
    // ---- v1.3.6: other-version asset fallback removed, digest algorithm, JSON depth, MAX_AT_MS, classified reasons, diagnostics ----
    AppUpdater.Release otherVersionOnly =
        AppUpdater.parseLatestRelease(
            "{\"tag_name\":\"v1.3.6\",\"assets\":["
                + "{\"name\":\"PadFont-1.3.5.apk\",\"size\":100,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.5.apk\"}]}");
    check(otherVersionOnly.apkName == null && otherVersionOnly.apkUrl == null
            && otherVersionOnly.shaName == null && otherVersionOnly.shaUrl == null,
        "v1.3.6: a release carrying only another version's APK offers no download (fallback removed)");
    AppUpdater.Release mixedAssets =
        AppUpdater.parseLatestRelease(
            "{\"tag_name\":\"v1.3.6\",\"assets\":["
                + "{\"name\":\"PadFont-1.3.5.apk\",\"size\":100,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.5.apk\"},"
                + "{\"name\":\"PadFont-1.3.5.apk.sha256\",\"size\":64,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.5.apk.sha256\"},"
                + "{\"name\":\"PadFont-1.3.6.apk\",\"size\":300,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.3.6/PadFont-1.3.6.apk\"}]}");
    check("PadFont-1.3.6.apk".equals(mixedAssets.apkName) && mixedAssets.apkSize == 300L
            && "https://github.com/WaraGe/PadFont/releases/download/v1.3.6/PadFont-1.3.6.apk".equals(mixedAssets.apkUrl)
            && mixedAssets.shaName == null,
        "v1.3.6: only PadFont-<version>.apk is picked; an older version's APK/.sha256 is never bound");
    AppUpdater.Release onlyOldSha =
        AppUpdater.parseLatestRelease(
            "{\"tag_name\":\"v1.3.6\",\"assets\":["
                + "{\"name\":\"PadFont-1.3.6.apk\",\"size\":300,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.3.6/PadFont-1.3.6.apk\"},"
                + "{\"name\":\"PadFont-1.3.5.apk.sha256\",\"size\":64,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.3.5/PadFont-1.3.5.apk.sha256\"}]}");
    check("PadFont-1.3.6.apk".equals(onlyOldSha.apkName) && onlyOldSha.shaName == null,
        "v1.3.6: the .sha256 asset must belong to the chosen PadFont-<version>.apk");
    String hex128 = repeat('b', 128);
    String shaJsonTemplate =
        "{\"tag_name\":\"v1.3.6\",\"assets\":[{\"name\":\"PadFont-1.3.6.apk\",\"size\":300,"
            + "\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.3.6/PadFont-1.3.6.apk\","
            + "\"digest\":\"%s\"}]}";
    AppUpdater.Release sha512Rel = AppUpdater.parseLatestRelease(String.format(shaJsonTemplate, "sha512:" + hex128));
    check(sha512Rel.digestSha256 == null && "PadFont-1.3.6.apk".equals(sha512Rel.apkName),
        "v1.3.6 audit: a sha512: API digest is not misread as the first 64 hex characters of a SHA-256");
    AppUpdater.Release sha256Upper = AppUpdater.parseLatestRelease(String.format(shaJsonTemplate, "SHA256:" + abcSha.toUpperCase(java.util.Locale.ROOT)));
    check(abcSha.equals(sha256Upper.digestSha256),
        "v1.3.6 audit: a SHA256: digest (any case) is lower-cased and accepted");
    AppUpdater.Release bareDigest = AppUpdater.parseLatestRelease(String.format(shaJsonTemplate, abcSha));
    check(abcSha.equals(bareDigest.digestSha256), "v1.3.6 audit: a bare 64-hex digest is still accepted");
    AppUpdater.Release badDigest = AppUpdater.parseLatestRelease(String.format(shaJsonTemplate, "md5:" + abcSha));
    check(badDigest.digestSha256 == null, "v1.3.6 audit: another algorithm digest is never treated as SHA-256");

    // JSON nesting depth (v1.3.6 audit: StackOverflowError on a hostile deep response / stored pref)
    String deep5000 = repeat('[', 5000) + repeat(']', 5000);
    check(AppUpdater.parseJsonDocument(deep5000) == null,
        "v1.3.6 audit: parseJsonDocument refuses a 5,000-deep array instead of StackOverflowError");
    boolean deepRejected = false;
    try {
      AppUpdater.parseLatestRelease(deep5000);
    } catch (IOException expected) {
      deepRejected = true;
    }
    check(deepRejected, "v1.3.6 audit: parseLatestRelease rejects a deeply nested response with IOException");
    String depth63 = repeat('[', 63) + "1" + repeat(']', 63);
    String depth64 = repeat('[', 64) + "1" + repeat(']', 64);
    check(AppUpdater.parseJsonDocument(depth63) instanceof List,
        "v1.3.6 audit: JSON nesting of 64 levels (63 arrays + the number) still parses");
    check(AppUpdater.parseJsonDocument(depth64) == null,
        "v1.3.6 audit: JSON nesting past 64 levels is refused");
    String nestedHistory = repeat('[', 2000) + repeat(']', 2000);
    check(nestedHistory.length() <= UpdateHistory.MAX_RAW_CHARS && UpdateHistory.parse(nestedHistory).isEmpty(),
        "v1.3.6 audit: a deeply nested stored history parses as an empty list (no StackOverflowError)");
    check(updaterSrc.contains("private static final int MAX_DEPTH = 64;")
            && updaterSrc.contains("if (++depth > MAX_DEPTH) throw new IOException(\"JSON nesting too deep\");")
            && updaterSrc.contains("depth--;"),
        "v1.3.6 audit: AppUpdater Parser carries the MAX_DEPTH guard and decrements in finally");

    // UpdateHistory.MAX_AT_MS (2100-01-01T00:00:00Z) — 1e300 and far-future values are discarded
    check(UpdateHistory.MAX_AT_MS == 4_102_444_800_000L, "v1.3.6: MAX_AT_MS is 2100-01-01T00:00:00Z");
    String atBoundary = "[{\"ok\":true,\"at\":" + UpdateHistory.MAX_AT_MS + "}]";
    check(UpdateHistory.parse(atBoundary).size() == 1 && UpdateHistory.parse(atBoundary).get(0).atMs == UpdateHistory.MAX_AT_MS,
        "v1.3.6: a check time at MAX_AT_MS is accepted");
    String atRejected =
        "[{\"ok\":true,\"at\":" + (UpdateHistory.MAX_AT_MS + 1) + "},"
            + "{\"ok\":true,\"at\":1e300},"
            + "{\"ok\":true,\"at\":-1e300},"
            + "{\"ok\":true,\"at\":1.5},"
            + "{\"ok\":true,\"at\":\"1798536000000\"},"
            + "{\"ok\":true,\"at\":true},"
            + "{\"ok\":true,\"at\":" + histAt + "}]";
    List<UpdateHistory.Record> atParsed = UpdateHistory.parse(atRejected);
    check(atParsed.size() == 1 && atParsed.get(0).atMs == histAt,
        "v1.3.6: MAX_AT_MS+1, 1e300, -1e300, fractional, string and boolean times are discarded while a valid entry stays");
    check(UpdateHistory.cleanAt(0L) == 0L && UpdateHistory.cleanAt(-5L) == 0L
            && UpdateHistory.cleanAt(UpdateHistory.MAX_AT_MS) == UpdateHistory.MAX_AT_MS
            && UpdateHistory.cleanAt(UpdateHistory.MAX_AT_MS + 1) == 0L
            && UpdateHistory.cleanAt(Long.MAX_VALUE) == 0L,
        "v1.3.6: cleanAt accepts only 1..MAX_AT_MS");
    String appendHuge = UpdateHistory.append(hist0, false, UpdateHistory.MAX_AT_MS + 1, "x");
    List<UpdateHistory.Record> appendHugeParsed = UpdateHistory.parse(appendHuge);
    check(appendHugeParsed.size() == 1 && appendHugeParsed.get(0).ok && appendHugeParsed.get(0).atMs == histAt,
        "v1.3.6: append past MAX_AT_MS stores nothing and keeps the previous history");

    // Failure classification (HTTP 403 -> offline -> timeout -> other HTTP -> TLS -> format -> blocked)
    check("update_reason_http_403".equals(UpdateHistory.failureReasonKey("HTTP 403 rate limit exceeded")),
        "v1.3.6: HTTP 403 is its own class");
    check("update_reason_http_403".equals(UpdateHistory.failureReasonKey("HTTP 403 rate limit exceeded / timed out")),
        "v1.3.6: combined 'HTTP 403 / timed out' is HTTP 403 first");
    check("update_reason_http_403".equals(UpdateHistory.failureReasonKey("redirect HTTP 403 / Unable to resolve host api.github.com")),
        "v1.3.6: HTTP 403 also wins over an offline fallback error");
    check("update_reason_offline".equals(UpdateHistory.failureReasonKey("Unable to resolve host \"api.github.com\": No address associated with hostname")),
        "v1.3.6: DNS failure is offline");
    check("update_reason_offline".equals(UpdateHistory.failureReasonKey("api.github.com")),
        "v1.3.6: a host-only UnknownHostException message is offline");
    check("update_reason_offline".equals(UpdateHistory.failureReasonKey("api.github.com / github.com")),
        "v1.3.6: the checker's joined host-only message is offline");
    check("update_reason_offline".equals(UpdateHistory.failureReasonKey("failed to connect to api.github.com:443")),
        "v1.3.6: failed to connect is offline");
    check("update_reason_timeout".equals(UpdateHistory.failureReasonKey("request timed out")),
        "v1.3.6: timed out is the timeout class");
    check("update_reason_timeout".equals(UpdateHistory.failureReasonKey("java.net.SocketTimeoutException: timeout")),
        "v1.3.6: SocketTimeoutException is the timeout class");
    check("update_reason_http".equals(UpdateHistory.failureReasonKey("redirect HTTP 404")),
        "v1.3.6: another HTTP status is the generic HTTP class");
    check("update_reason_http".equals(UpdateHistory.failureReasonKey("HTTP 503 Service Unavailable / timed out")),
        "v1.3.6: another HTTP status is checked before timeout");
    check("update_reason_tls".equals(UpdateHistory.failureReasonKey("javax.net.ssl.SSLHandshakeException: certificate verify failed")),
        "v1.3.6: TLS handshake / certificate errors are the TLS class");
    check("update_reason_bad_response".equals(UpdateHistory.failureReasonKey("invalid release JSON")),
        "v1.3.6: invalid release JSON is a response format error");
    check("update_reason_bad_response".equals(UpdateHistory.failureReasonKey("bad release tag v")),
        "v1.3.6: a bogus tag is a response format error");
    check("update_reason_bad_response".equals(UpdateHistory.failureReasonKey("latest release tag not found in page")),
        "v1.3.6: a page without a tag is a response format error");
    check("update_reason_bad_response".equals(UpdateHistory.failureReasonKey("JSON nesting too deep")),
        "v1.3.6: a too-deep JSON response is a response format error");
    check("update_reason_blocked".equals(UpdateHistory.failureReasonKey("redirect to untrusted tag location")),
        "v1.3.6: an untrusted redirect is a blocked request");
    check("update_reason_blocked".equals(UpdateHistory.failureReasonKey("disallowed download url")),
        "v1.3.6: a disallowed download URL is a blocked request");
    check("".equals(UpdateHistory.failureReasonKey("something odd happened"))
            && UpdateHistory.reasonLabel("something odd happened").equals("something odd happened")
            && "".equals(UpdateHistory.failureReasonKey(null))
            && "".equals(UpdateHistory.failureReasonKey("\u001b[31m")),
        "v1.3.6: an unclassified reason returns no key and reasonLabel falls back to the cleaned text");
    check("HTTP 503 (HTTP 5xx)".equals(UpdateHistory.reasonLabel("HTTP 503 Service Unavailable / timed out")),
        "v1.3.6: the generic HTTP label carries the status code");
    check("HTTP 403 (한도 초과·접근 거부)".equals(UpdateHistory.reasonLabel("HTTP 403 rate limit exceeded")),
        "v1.3.6: reasonLabel localizes HTTP 403");
    check(UpdateHistory.httpStatus("HTTP 403") == 403 && UpdateHistory.httpStatus("redirect HTTP 404") == 404
            && UpdateHistory.httpStatus("HTTP 599") == 599 && UpdateHistory.httpStatus("HTTP 600") == 0
            && UpdateHistory.httpStatus("HTTP 399") == 0 && UpdateHistory.httpStatus("HTTPS 403") == 0
            && UpdateHistory.httpStatus("http 403") == 403 && UpdateHistory.httpStatus("HTTP 4030") == 0,
        "v1.3.6: httpStatus reads only a standalone HTTP 400–599 code");
    for (String code : Lang.CODES) {
      for (String key : new String[] {"update_reason_http_403", "update_reason_offline", "update_reason_timeout",
          "update_reason_tls", "update_reason_bad_response", "update_reason_blocked",
          "update_history_clear_btn", "update_history_clear_title", "update_history_clear_body",
          "update_history_clear_positive", "update_history_clear_negative", "update_history_cleared_toast",
          "update_diag_copy_btn", "update_diag_share_btn", "update_diag_copied_toast",
          "update_diag_share_chooser", "update_diag_share_fallback_copied",
          "update_diag_share_fallback_failed", "update_diag_title", "update_diag_app",
          "update_diag_last", "update_diag_latest", "update_diag_apk_size", "update_diag_pending",
          "update_diag_signer", "update_diag_history", "update_diag_never_checked"}) {
        String label = Lang.t(code, key);
        check(label != null && !label.isEmpty() && !label.equals(key),
            "v1.3.6: " + code + " has the 6-language string " + key);
      }
    }
    check(Lang.format("en", "update_reason_http", "503").equals("HTTP 503")
            && Lang.format("ko", "update_diag_latest_newer", "v1.3.6").equals("v1.3.6 · 새 버전 있음")
            && Lang.format("ko", "update_history_clear_a11y", 2).equals("업데이트 확인 기록 2건 비우기"),
        "v1.3.6: reason/diag/clear patterns substitute their placeholders in every language");

    // Card line + diagnostics report
    UpdateHistory.Record okRec = new UpdateHistory.Record(true, histAt, "");
    UpdateHistory.Record failRec = new UpdateHistory.Record(false, histAt, "HTTP 403 rate limit / timed out");
    check(UpdateHistory.line(okRec, "12-29 17:40").equals("성공 · 12-29 17:40")
            && UpdateHistory.line(failRec, "12-29 17:40").equals("실패 · 12-29 17:40 — HTTP 403 (한도 초과·접근 거부)")
            && UpdateHistory.line(failRec, "").equals("실패 — HTTP 403 (한도 초과·접근 거부)")
            && UpdateHistory.line(null, "x").isEmpty()
            && UpdateHistory.line(new UpdateHistory.Record(false, histAt, "raw oddity"), "12-29 17:40")
                    .equals("실패 · 12-29 17:40 — raw oddity"),
        "v1.3.6: UpdateHistory.line builds localized success/failure lines with the classified reason");
    List<String> diagHist = new ArrayList<>();
    diagHist.add("실패 · 12-29 17:40 — HTTP 403 (한도 초과·접근 거부)");
    diagHist.add("성공 · 12-29 17:30");
    String report =
        UpdateHistory.diagnostics(
            "v1.3.6", "12-29 17:40 · 실패 — HTTP 403 (한도 초과·접근 거부)", "v1.3.5 · 새 버전 있음",
            "581.68 KB", "PadFont-1.3.5.apk", "408e290b…fd239d", diagHist);
    check(report.startsWith("[PadFont 업데이트 진단]")
            && report.contains("\n앱: v1.3.6")
            && report.contains("\n마지막 확인: 12-29 17:40 · 실패 — HTTP 403 (한도 초과·접근 거부)")
            && report.contains("\n최신 버전: v1.3.5 · 새 버전 있음")
            && report.contains("\nAPK 크기: 581.68 KB")
            && report.contains("\n받아 둔 업데이트: PadFont-1.3.5.apk")
            && report.contains("\n설치 서명 키: 408e290b…fd239d")
            && report.contains("\n확인 기록 (최근 2건):\n• 실패 · 12-29 17:40 — HTTP 403 (한도 초과·접근 거부)\n• 성공 · 12-29 17:30")
            && !report.contains("null") && !report.contains("MiB") && !report.contains("KiB"),
        "v1.3.6: the diagnostics report carries the version, last/latest state, APK size, pending APK, signer key and the check lines");
    String dirtyReport =
        UpdateHistory.diagnostics(
            "v1.3.6\u001b[31m\nsecond", "", "", "", "", "fp\nline",
            Arrays.asList("a", "", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k"));
    check(dirtyReport.contains("\n앱: v1.3.6 second")
            && !dirtyReport.contains("\u001b")
            && !dirtyReport.contains("\n\n")
            && !dirtyReport.contains("\n마지막 확인:") && !dirtyReport.contains("\n최신 버전:")
            && dirtyReport.contains("\n설치 서명 키: fp line")
            && dirtyReport.contains("확인 기록 (최근 10건):")
            && dirtyReport.contains("• j") && !dirtyReport.contains("• k"),
        "v1.3.6: diagnostics cleans every value to one line, skips empty fields and caps the history at ten lines (v1.3.19)");
    StringBuilder hugeReportArg = new StringBuilder();
    for (int i = 0; i < 5000; i++) hugeReportArg.append('x');
    String hugeReport =
        UpdateHistory.diagnostics(
            hugeReportArg.toString(), hugeReportArg.toString(), hugeReportArg.toString(),
            hugeReportArg.toString(), hugeReportArg.toString(), hugeReportArg.toString(), null);
    check(hugeReport.length() <= UpdateHistory.MAX_REPORT_CHARS && hugeReport.endsWith("…"),
        "v1.3.6: a hostile diagnostics report is capped at MAX_REPORT_CHARS (" + hugeReport.length() + " chars)");
    check(UpdateHistory.clipReport("abc").equals("abc") && UpdateHistory.clipReport(null).isEmpty()
            && UpdateHistory.cleanLine(null).isEmpty()
            && UpdateHistory.cleanLine(repeat('x', 500)).length() == UpdateHistory.MAX_LINE_CHARS,
        "v1.3.6: clipReport/cleanLine guard null and the 2,000/200 character caps");
    check(UpdateHistory.shareFallbackMessage(true).equals(Lang.t("ko", "share_no_app_copied"))
            && UpdateHistory.shareFallbackMessage(false).equals(Lang.t("ko", "share_unavailable_failed")),
        "v1.3.10: the share fallback message distinguishes a successful clipboard fallback from a failed one");

    // Static source checks: MainActivity wiring of the new v1.3.6 features
    check(mainSrc.contains("private void confirmClearCheckHistory()")
            && mainSrc.contains("private int clearCheckHistory()")
            && mainSrc.contains("Lang.f(\"update_history_clear_a11y\", checkHistory.size())")
            && mainSrc.contains("Views.caption(body, \"\\u2022 \" + UpdateHistory.line(rec, formatHistoryTime(rec.atMs)));")
            && mainSrc.contains("private String buildUpdateDiagnostics()")
            && mainSrc.contains("private void copyUpdateDiagnostics()")
            && mainSrc.contains("private void shareUpdateDiagnostics()")
            && mainSrc.contains("private void toastCopied(boolean copied, String okMessage)")
            && mainSrc.contains("Intent.createChooser(send, Lang.t(\"update_diag_share_chooser\"))")
            && mainSrc.contains("UpdateHistory.shareFallbackMessage(copied)")
            && mainSrc.contains("toastCopied(copied, Lang.t(\"update_diag_copied_toast\"))")
            && mainSrc.contains("Lang.t(copied ? okMessage : \"copy_failed_toast\")")
            && mainSrc.contains("private static String formatHistoryTime(long ms)")
            && mainSrc.contains("lastUpdateCheckMs = UpdateHistory.cleanAt(safeLongPref(p, P_UPDATE_LAST_MS, 0L));")
            && mainSrc.contains("UPDATE_CHECK.reset();"),
        "v1.3.6: MainActivity wires history clear, classified lines, diagnostics copy/share and the slot reset");
    int failStart = mainSrc.indexOf("private void recordCheckFailure(final String error)");
    String failBody = failStart < 0 ? "" : mainSrc.substring(failStart, Math.min(mainSrc.length(), failStart + 800));
    check(failBody.contains("try {") && failBody.contains("catch (RuntimeException ignored)")
            && mainSrc.contains("try {\n            UPDATE_CHECK_MAIN.post(")
            && mainSrc.contains("UPDATE_CHECK.complete();"),
        "v1.3.6 audit: a prefs RuntimeException in recordCheckFailure cannot skip UPDATE_CHECK.complete(), and a rejected main-thread post resets the slot");

    // ---- v1.3.7: canonical release tag, next action, history summary, stale-latest guard, orphan prefs ----
    check(AppUpdater.canonicalReleaseTag("v1.3.7") && AppUpdater.canonicalReleaseTag("v1.3.5-beta.1")
            && !AppUpdater.canonicalReleaseTag("1.3.7") && !AppUpdater.canonicalReleaseTag("V1.3.7")
            && !AppUpdater.canonicalReleaseTag("vv1.3.7") && !AppUpdater.canonicalReleaseTag("v")
            && !AppUpdater.canonicalReleaseTag("v1..2") && !AppUpdater.canonicalReleaseTag(" v1.3.7")
            && !AppUpdater.canonicalReleaseTag("v1.3.7 ")
            && !AppUpdater.canonicalReleaseTag(null),
        "v1.3.7: canonicalReleaseTag accepts only a lower-case v<normalized version> tag");
    int nonCanonicalThrown = 0;
    for (String badTag : new String[] {"1.3.7", "V1.3.7", "vv1.3.7"}) {
      boolean thrown = false;
      try {
        AppUpdater.fallbackRelease(badTag);
      } catch (IOException expected) {
        thrown = expected.getMessage() != null && expected.getMessage().startsWith("bad release tag ");
      }
      if (thrown) nonCanonicalThrown++;
    }
    check(nonCanonicalThrown == 3,
        "v1.3.7 cross-patch: fallbackRelease refuses 1.3.7 / V1.3.7 / vv1.3.7 with a bad release tag error");
    AppUpdater.Release fb137 = AppUpdater.fallbackRelease("v1.3.7");
    check("v1.3.7".equals(fb137.tagName) && "1.3.7".equals(fb137.version)
            && "PadFont-1.3.7.apk".equals(fb137.apkName)
            && AppUpdater.isAllowedDownloadUrl(fb137.apkUrl)
            && AppUpdater.isAllowedDownloadUrl(fb137.shaUrl),
        "v1.3.7 cross-patch: every URL a canonical fallbackRelease builds passes the download policy");
    String updaterV137 = read("src/dev/warage/padfont/AppUpdater.java");
    check(updaterV137.contains("if (!canonicalReleaseTag(t)) throw new IOException(\"bad release tag \" + t);")
            && updaterV137.contains("if (!canonicalReleaseTag(tag)) return false;")
            && updaterV137.contains("public static boolean canonicalReleaseTag(String tag)")
            && updaterV137.contains("if (version.startsWith(\"v\") || version.startsWith(\"V\")) return false;"),
        "v1.3.7 cross-patch: fallbackRelease and releaseDownloadPath share one canonicalReleaseTag rule");
    check(!AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/1.3.7/PadFont-1.3.7.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/V1.3.7/PadFont-1.3.7.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/vv1.3.7/PadFont-1.3.7.apk")
            && AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadFont/releases/download/v1.3.7/PadFont-1.3.7.apk"),
        "v1.3.7: non-canonical release tags stay refused as download paths");
    // MAX_AT_MS: 1e309 (number out of range) and a huge integer are discarded too.
    check(UpdateHistory.parse("[{\"ok\":true,\"at\":1e309}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":999999999999999999999999999999}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":false,\"at\":1e300,\"error\":\"x\"}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":-1e309}]").isEmpty(),
        "v1.3.7 cross-patch: 1e309, huge integers and negative overflow times are refused by UpdateHistory");
    // Next-action guidance for the actionable failures (v1.3.22: the remaining non-blank
    // failures get the other-class sentence update_next_other; only a blank reason stays empty).
    check("update_next_offline".equals(UpdateHistory.nextActionKey("Unable to resolve host api.github.com"))
            && "update_next_http_403".equals(UpdateHistory.nextActionKey("HTTP 403 rate limit / timed out"))
            && "update_next_timeout".equals(UpdateHistory.nextActionKey("request timed out"))
            && "update_next_5xx".equals(UpdateHistory.nextActionKey("HTTP 503 Service Unavailable"))
            && "update_next_tls".equals(UpdateHistory.nextActionKey("SSL handshake failed"))
            && "update_next_other".equals(UpdateHistory.nextActionKey("HTTP 404 not found"))
            && "update_next_other".equals(UpdateHistory.nextActionKey("invalid release JSON"))
            && "update_next_other".equals(UpdateHistory.nextActionKey("something odd"))
            && "".equals(UpdateHistory.nextActionKey(""))
            && "".equals(UpdateHistory.nextActionKey("   "))
            && "".equals(UpdateHistory.nextActionKey(null)),
        "v1.3.7 · v1.3.20 · v1.3.22: nextActionKey maps offline / HTTP 403 / timeout / HTTP 5xx / TLS and gives other non-blank reasons update_next_other (blank/null stay empty)");
    check(UpdateHistory.nextAction("Unable to resolve host api.github.com").equals(Lang.t("update_next_offline"))
            && UpdateHistory.nextAction("HTTP 403 rate limit").equals(Lang.t("update_next_http_403"))
            && UpdateHistory.nextAction("request timed out").equals(Lang.t("update_next_timeout"))
            && UpdateHistory.nextAction("HTTP 503").equals(Lang.t("update_next_5xx"))
            && UpdateHistory.nextAction("SSL handshake failed").equals(Lang.t("update_next_tls"))
            && UpdateHistory.nextAction("odd").equals(Lang.t("update_next_other"))
            && UpdateHistory.nextAction("").isEmpty()
            && UpdateHistory.nextAction(okRec).isEmpty()
            && UpdateHistory.nextAction((UpdateHistory.Record) null).isEmpty()
            && UpdateHistory.nextAction(failRec).equals(Lang.t("update_next_http_403"))
            && UpdateHistory.nextAction(new UpdateHistory.Record(false, histAt, "odd"))
                .equals(Lang.t("update_next_other")),
        "v1.3.7 · v1.3.22: nextAction gives the localized step for a failed record only and the other-class sentence for a reasonless failure");
    // Summary line: counts + per-reason counts in first-seen order.
    List<UpdateHistory.Record> summaryRecs = new ArrayList<>();
    summaryRecs.add(new UpdateHistory.Record(false, histAt + 3000L, "HTTP 403 rate limit"));
    summaryRecs.add(new UpdateHistory.Record(true, histAt + 2000L, ""));
    summaryRecs.add(new UpdateHistory.Record(false, histAt + 1000L, "Unable to resolve host api.github.com"));
    List<UpdateHistory.Record> summaryMore = new ArrayList<>(summaryRecs);
    summaryMore.add(new UpdateHistory.Record(false, histAt, "HTTP 403 again"));
    summaryMore.add(new UpdateHistory.Record(false, histAt - 1L, ""));
    String summ = UpdateHistory.summaryLine(summaryRecs);
    check(summ.equals("성공 1 · 실패 2 · HTTP 403 (한도 초과·접근 거부) ×1, 오프라인 ×1"),
        "v1.3.7: summaryLine builds the success/failure counts and per-reason counts in first-seen order");
    check(UpdateHistory.summaryLine(summaryMore).equals("성공 1 · 실패 4 · HTTP 403 (한도 초과·접근 거부) ×2, 오프라인 ×1"),
        "v1.3.7: summaryLine counts repeated reasons and skips a failure without a reason");
    check(UpdateHistory.summaryLine(null).isEmpty() && UpdateHistory.summaryLine(new ArrayList<>()).isEmpty()
            && UpdateHistory.summaryLine(Arrays.asList((UpdateHistory.Record) null)).isEmpty(),
        "v1.3.7: summaryLine is empty for null/empty/all-null input");
    for (String code : Lang.CODES) {
      for (String key : new String[] {"update_next_title", "update_next_offline", "update_next_http_403",
          "update_next_timeout", "update_hist_summary", "update_error_unknown"}) {
        String label = Lang.t(code, key);
        check(label != null && !label.isEmpty() && !label.equals(key),
            "v1.3.7: " + code + " has the 6-language string " + key);
      }
    }
    check(Lang.format("ko", "update_hist_summary", 1, 2).equals("성공 1 · 실패 2")
            && Lang.t("ko", "update_error_unknown").equals("알 수 없는 오류")
            && Lang.t("ko", "update_next_title").equals("다음에 해볼 일")
            && !Lang.t("ko", "update_next_offline").isEmpty()
            && !Lang.t("ko", "update_next_http_403").isEmpty()
            && !Lang.t("ko", "update_next_timeout").isEmpty(),
        "v1.3.7: the Korean next-action / summary / unknown-error strings substitute and exist");
    // Stale-latest guard + popup history/diagnostics wiring + guarded prefs snapshot.
    check(mainSrc.contains("else if (lastUpdateCheckMs > 0) {")
            && mainSrc.contains("lastUpdateOk\n              ? Lang.f(\"update_up_to_date\", AppUpdater.normalizeVersion(versionLabel()))\n              : Lang.f(\"update_failed\", cleanUpdateError(lastUpdateError)));")
            && mainSrc.contains("private String cleanUpdateError(String raw)")
            && mainSrc.contains("String s = UpdateHistory.reasonLabel(raw);")
            && mainSrc.contains("return s.isEmpty() ? Lang.t(\"update_error_unknown\") : s;")
            && !mainSrc.contains("updateMessage = Lang.f(\"update_failed\", safeError);")
            && mainSrc.indexOf("Lang.f(\"update_failed\", cleanUpdateError(safeError))") > 0
            && mainSrc.indexOf("Lang.f(\"update_failed\", cleanUpdateError(safeError))", mainSrc.indexOf("Lang.f(\"update_failed\", cleanUpdateError(safeError))") + 1) > 0,
        "v1.3.7 cross-patch: a failed last check never shows the latest-version line from a stale success; failure text is classified and never blank");
    int dialogStart = mainSrc.indexOf("private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)");
    String dialogBody = dialogStart < 0 ? "" : mainSrc.substring(dialogStart, Math.min(mainSrc.length(), dialogStart + 18000));
    check(dialogBody.contains("java.util.List<UpdateHistory.Record> dialogHistory = checkHistory();")
            && dialogBody.contains("Views.caption(content, Lang.f(\"update_history_title\", dialogHistory.size()));")
            && dialogBody.contains("String dialogSummary = UpdateHistory.summaryLine(dialogHistory);")
            && dialogBody.contains("Views.caption(content, \"\\u2022 \" + UpdateHistory.line(rec, formatHistoryTime(rec.atMs)));")
            && dialogBody.contains("String dialogNext = UpdateHistory.nextAction(dialogHistory.get(0));")
            && dialogBody.contains("Views.callout(content, Views.Tone.WARNING, Lang.t(\"update_next_title\"), dialogNext);")
            && dialogBody.contains("Lang.t(\"update_diag_copy_btn\"), this::copyUpdateDiagnostics")
            && dialogBody.contains("dialogDiagCopy.setContentDescription(Lang.t(\"update_diag_copy_a11y\"));")
            && dialogBody.contains("Views.buttonColumn(content)")
            && dialogBody.contains("GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);")
            && dialogBody.contains("CappedScrollView sv = new CappedScrollView(this);")
            && dialogBody.contains("box.addView(sv, svLp);"),
        "v1.3.7 · v1.3.20: the update popup shows the 3-line history summary, next-action callout and [진단 복사] (full-width column, a11y) inside the GlassDialogBox + CappedScrollView budget");
    int cardStart = mainSrc.indexOf("private void buildUpdateCard(LinearLayout body)");
    String cardBodyV137 = cardStart < 0 ? "" : mainSrc.substring(cardStart, Math.min(mainSrc.length(), cardStart + 15000));
    check(cardBodyV137.contains("String historySummary = UpdateHistory.summaryLine(checkHistory);")
            && cardBodyV137.contains("if (!historySummary.isEmpty()) Views.caption(body, historySummary);")
            && cardBodyV137.contains("String nextAction = UpdateHistory.nextAction(checkHistory.get(0));")
            && cardBodyV137.contains("Views.callout(body, Views.Tone.WARNING, Lang.t(\"update_next_title\"), nextAction);"),
        "v1.3.7: the update card adds the summary line and the WARNING next-action callout under the history");
    check(mainSrc.contains("private static java.util.Map<String, ?> snapshotPrefs(SharedPreferences prefs)")
            && (mainSrc.length() - mainSrc.replace("Object v = snapshotPrefs(prefs).get(key);", "").length()) == 4 * "Object v = snapshotPrefs(prefs).get(key);".length()
            && !mainSrc.contains("prefs.getAll().get(")
            && mainSrc.contains("private void cleanOrphanAccordionPrefs()")
            && mainSrc.contains("java.util.List<String> stale = AccordionPrefs.staleKeys(snapshotPrefs(p));")
            && mainSrc.contains("for (String k : stale) ed.remove(k);")
            && mainSrc.contains("cleanOrphanAccordionPrefs();"),
        "v1.3.7: all pref reads use the guarded snapshotPrefs map and accordion open.*/help.* orphans are removed once on create");
    check(read("src/dev/warage/padfont/AccordionPrefs.java").contains("public final class AccordionPrefs")
            && read("tests/run-tests.sh").contains("AccordionPrefs.java"),
        "v1.3.7: AccordionPrefs is compiled by the JVM test runner");

    // ==================================================================== v1.3.8
    // ---- v1.3.8 A. UpdateCheck time budget (16 s) unit boundaries ----
    check(UpdateCheck.TOTAL_MS == 16000, "v1.3.8: UpdateCheck.TOTAL_MS is 16,000 ms (API + web fallback together)");
    check(UpdateCheck.deadline(1000L) == 1000L + 16_000_000_000L, "v1.3.8: deadline adds 16 s on the nanoTime scale");
    check(UpdateCheck.deadline(Long.MAX_VALUE - 10L) == Long.MAX_VALUE, "v1.3.8: deadline clamps an overflow to Long.MAX_VALUE");
    check(UpdateCheck.deadline(-5000L) == -5000L + 16_000_000_000L, "v1.3.8: deadline works with a negative nanoTime origin");
    check(UpdateCheck.remainingMs(1_000_000_000L, 0L) == 1000L, "v1.3.8: remainingMs converts ns to ms");
    check(UpdateCheck.remainingMs(500L, 500L) == 0L && UpdateCheck.remainingMs(500L, 900L) == 0L,
        "v1.3.8: remainingMs is 0 at and after the deadline (never negative)");
    check(UpdateCheck.remainingMs(Long.MAX_VALUE, 123L) == Long.MAX_VALUE / 4,
        "v1.3.8: a Long.MAX_VALUE deadline means no time limit");
    check(UpdateCheck.remainingMs(10L, Long.MIN_VALUE) == Long.MAX_VALUE / 4,
        "v1.3.8: a subtraction overflow reports a large remaining value instead of a negative one");
    check(!UpdateCheck.expired(1_000_000_000L, 0L) && UpdateCheck.expired(1_000_000_000L, 1_000_000_000L)
            && UpdateCheck.expired(1_000_000_000L, 2_000_000_000L) && !UpdateCheck.expired(Long.MAX_VALUE, 0L),
        "v1.3.8: expired() is true only once the budget is spent");
    check(UpdateCheck.hopTimeoutMs(8000, 0L) == 0 && UpdateCheck.hopTimeoutMs(8000, -10L) == 0,
        "v1.3.8: hopTimeoutMs returns 0 for a spent budget (callers must not connect on 0)");
    check(UpdateCheck.hopTimeoutMs(8000, 5000L) == 5000 && UpdateCheck.hopTimeoutMs(8000, 20000L) == 8000
            && UpdateCheck.hopTimeoutMs(8000, Long.MAX_VALUE / 4) == 8000,
        "v1.3.8: hopTimeoutMs is min(configured, remaining)");
    check(UpdateCheck.hopTimeoutMs(0, 5000L) == 5000 && UpdateCheck.hopTimeoutMs(-1, 5000L) == 5000,
        "v1.3.8: a 0/unset configured timeout is bounded by the remaining budget (not infinite)");
    check(UpdateCheck.hopTimeoutMs(0, Long.MAX_VALUE / 4) == Integer.MAX_VALUE,
        "v1.3.8: hopTimeoutMs caps at Integer.MAX_VALUE");

    // ---- v1.3.8 B. download retry policy unit rules ----
    check(AppUpdater.DOWNLOAD_MAX_TRIES == 3, "v1.3.8: DOWNLOAD_MAX_TRIES is 3");
    check(AppUpdater.DOWNLOAD_RETRY_BASE_MS == 800L && AppUpdater.downloadRetryPauseMs(0) == 0L
            && AppUpdater.downloadRetryPauseMs(1) == 800L && AppUpdater.downloadRetryPauseMs(2) == 1600L
            && AppUpdater.downloadRetryPauseMs(100) == 60_000L,
        "v1.3.8: retry pauses grow 800 ms -> 1,600 ms (capped at 60 s)");
    check(AppUpdater.isSpaceFailure("write failed: ENOSPC (No space left on device)")
            && AppUpdater.isSpaceFailure("No space left on device") && AppUpdater.isSpaceFailure("space")
            && AppUpdater.isSpaceFailure("space: 100 > 5") && !AppUpdater.isSpaceFailure("HTTP 503")
            && !AppUpdater.isSpaceFailure(null),
        "v1.3.8: ENOSPC / no space left on device are recognised as space failures");
    check(AppUpdater.isRetryableDownloadError("HTTP 503") && AppUpdater.isRetryableDownloadError("HTTP 500")
            && AppUpdater.isRetryableDownloadError("HTTP 408") && AppUpdater.isRetryableDownloadError("HTTP 429")
            && AppUpdater.isRetryableDownloadError("Read timed out") && AppUpdater.isRetryableDownloadError("Connection reset")
            && AppUpdater.isRetryableDownloadError("short read 5/20")
            && !AppUpdater.isRetryableDownloadError("HTTP 404") && !AppUpdater.isRetryableDownloadError("HTTP 403")
            && !AppUpdater.isRetryableDownloadError("disallowed download url")
            && !AppUpdater.isRetryableDownloadError("APK is larger than 64 MB")
            && !AppUpdater.isRetryableDownloadError("write failed: ENOSPC (No space left on device)")
            && !AppUpdater.isRetryableDownloadError("mkdirs failed: /x")
            && !AppUpdater.isRetryableDownloadError("rename failed: x")
            && !AppUpdater.isRetryableDownloadError("interrupted")
            && !AppUpdater.isRetryableDownloadError("") && !AppUpdater.isRetryableDownloadError(null),
        "v1.3.8: only transient network errors and 5xx/408/429 are retried; 4xx, ENOSPC, policy and size errors are final");

    // ---- v1.3.8 C. strict .sha256 parser, strict API digest and reconcileSha ----
    String hex2 = "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789";
    String sha512 = "sha512:" + abcSha + abcSha;
    String md5 = "md5:" + abcSha.substring(0, 32);
    check(abcSha.equals(AppUpdater.sha256Digest("sha256:" + abcSha))
            && abcSha.equals(AppUpdater.sha256Digest(" SHA256: " + abcSha.toUpperCase(Locale.ROOT) + " "))
            && abcSha.equals(AppUpdater.sha256Digest(abcSha.toUpperCase(Locale.ROOT)))
            && abcSha.equals(AppUpdater.sha256Digest("  " + abcSha + "  ")),
        "v1.3.8 digest: sha256:<64 hex> and bare 64-hex accepted and lower-cased");
    check(AppUpdater.sha256Digest(sha512) == null && AppUpdater.sha256Digest(md5) == null
            && AppUpdater.sha256Digest("md5:" + abcSha) == null && AppUpdater.sha256Digest("sha512:" + abcSha) == null
            && AppUpdater.sha256Digest("sha1:" + abcSha) == null && AppUpdater.sha256Digest("sha256:" + abcSha + "0") == null
            && AppUpdater.sha256Digest("sha256:") == null && AppUpdater.sha256Digest("sha256:garbage" + abcSha) == null
            && AppUpdater.sha256Digest(abcSha + "zz") == null && AppUpdater.sha256Digest("") == null
            && AppUpdater.sha256Digest(null) == null,
        "v1.3.8 digest: sha512:/md5:/other algorithm, malformed, 65-hex, garbage-prefixed and null are refused");
    String digestJson =
        "{\"tag_name\":\"v1.3.8\",\"assets\":["
            + "{\"name\":\"PadFont-1.3.8.apk\",\"size\":123,\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v1.3.8/PadFont-1.3.8.apk\",\"digest\":\"%s\"}]}";
    check(AppUpdater.parseLatestRelease(String.format(digestJson, "sha512:" + abcSha + abcSha)).digestSha256 == null
            && AppUpdater.parseLatestRelease(String.format(digestJson, "md5:" + abcSha)).digestSha256 == null
            && AppUpdater.parseLatestRelease(String.format(digestJson, "sha256:garbage" + abcSha)).digestSha256 == null
            && AppUpdater.parseLatestRelease(String.format(digestJson, "sha256:" + abcSha + "0")).digestSha256 == null
            && abcSha.equals(AppUpdater.parseLatestRelease(String.format(digestJson, "SHA256:" + abcSha.toUpperCase(Locale.ROOT))).digestSha256)
            && abcSha.equals(AppUpdater.parseLatestRelease(String.format(digestJson, abcSha)).digestSha256),
        "v1.3.8 release JSON: a strict sha256Digest is applied to the API digest (bad algorithms/garbage/65-hex refused)");
    check(abcSha.equals(AppUpdater.parseSha256File(abcSha))
            && abcSha.equals(AppUpdater.parseSha256File(abcSha + " *PadFont-1.3.8.apk"))
            && abcSha.equals(AppUpdater.parseSha256File("\n" + abcSha + "\tPadFont-1.3.8.apk"))
            && abcSha.equals(AppUpdater.parseSha256File(abcSha.toUpperCase(Locale.ROOT))),
        "v1.3.8 .sha256 file: bare hex, '*file', tab and uppercase forms are accepted");
    check(AppUpdater.parseSha256File(abcSha + "  a\n" + hex2 + "  b") == null
            && AppUpdater.parseSha256File(abcSha + "  " + hex2) == null
            && AppUpdater.parseSha256File(abcSha + "0  PadFont-1.3.8.apk") == null
            && AppUpdater.parseSha256File("PadFont-" + abcSha + ".apk") == null
            && AppUpdater.parseSha256File("garbage " + abcSha) == null
            && AppUpdater.parseSha256File("sha256:" + abcSha) == null
            && AppUpdater.parseSha256File("garbage") == null
            && AppUpdater.parseSha256File("") == null && AppUpdater.parseSha256File(null) == null,
        "v1.3.8 .sha256 file: conflicting digests, a second hash in the file name, a 65-hex line and malformed lines are refused");
    check(abcSha.equals(AppUpdater.reconcileSha(abcSha, abcSha + "  PadFont-1.3.8.apk"))
            && AppUpdater.reconcileSha(abcSha, hex2) == null
            && abcSha.equals(AppUpdater.reconcileSha(abcSha, "garbage " + abcSha))
            && AppUpdater.reconcileSha(null, "garbage " + abcSha) == null
            && abcSha.equals(AppUpdater.reconcileSha(null, abcSha))
            && hex2.equals(AppUpdater.reconcileSha(null, hex2))
            && AppUpdater.reconcileSha(md5, "garbage " + abcSha) == null
            && abcSha.equals(AppUpdater.reconcileSha(md5, abcSha + "  PadFont-1.3.8.apk")),
        "v1.3.8 reconcileSha: agreeing sources kept, disagreeing ones rejected (null), one usable source accepted");
    check(Lang.hasKey("update_download_space")
            && !Lang.t("ko", "update_download_space").isEmpty() && !Lang.t("en", "update_download_space").isEmpty()
            && !Lang.t("zh", "update_download_space").isEmpty() && !Lang.t("ja", "update_download_space").isEmpty()
            && !Lang.t("ru", "update_download_space").isEmpty() && !Lang.t("th", "update_download_space").isEmpty(),
        "v1.3.8: update_download_space exists in all six languages");

    // ---- v1.3.8 D. real local HTTP server: time budget + download retries + ENOSPC + .part ----
    final File dirV138 = new File(System.getProperty("java.io.tmpdir"), "padfont-v138-" + System.nanoTime());
    check(dirV138.mkdirs() || dirV138.isDirectory(), "v1.3.8 temp dir");
    final Map<String, AtomicInteger> hits = new ConcurrentHashMap<>();
    try (ServerSocket ss = new ServerSocket(0)) {
      final int port = ss.getLocalPort();
      final String base = "http://127.0.0.1:" + port;
      final java.util.function.Predicate<String> allowLocal =
          u -> AppUpdater.isAllowedCheckUrl(u) || u.startsWith("http://127.0.0.1:");
      Thread server = new Thread(() -> {
        while (true) {
          try {
            final Socket sock = ss.accept();
            Thread handler = new Thread(() -> {
              try {
                InputStream in = sock.getInputStream();
                byte[] buf = new byte[2048];
                int n;
                StringBuilder req = new StringBuilder();
                while ((n = in.read(buf)) != -1) {
                  req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
                  if (req.indexOf("\r\n\r\n") >= 0) break;
                }
                String r = req.toString();
                String path = "/";
                int sp1 = r.indexOf(' ');
                int sp2 = sp1 >= 0 ? r.indexOf(' ', sp1 + 1) : -1;
                if (sp1 >= 0 && sp2 > sp1) path = r.substring(sp1 + 1, sp2);
                hits.computeIfAbsent(path, k -> new AtomicInteger()).incrementAndGet();
                OutputStream out = sock.getOutputStream();
                if (path.equals("/slowapi")) {
                  Thread.sleep(1500L);
                  String slowBody = "{\"tag_name\":\"v9.9.9\",\"assets\":[]}";
                  out.write(("HTTP/1.1 200 OK\r\nContent-Length: " + slowBody.length()
                      + "\r\nConnection: close\r\n\r\n" + slowBody).getBytes(StandardCharsets.ISO_8859_1));
                } else if (path.equals("/webfallback")) {
                  out.write("HTTP/1.1 302 Found\r\nLocation: https://github.com/WaraGe/PadFont/releases/tag/v9.9.9\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                } else if (path.equals("/flaky2")) {
                  int count = hits.get(path).get();
                  if (count <= 2) {
                    out.write("HTTP/1.1 503 Service Unavailable\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                        .getBytes(StandardCharsets.ISO_8859_1));
                  } else {
                    String flakyBody = "APK-FLAKY-OK";
                    out.write(("HTTP/1.1 200 OK\r\nContent-Length: " + flakyBody.length()
                        + "\r\nConnection: close\r\n\r\n" + flakyBody).getBytes(StandardCharsets.ISO_8859_1));
                  }
                } else if (path.equals("/always503")) {
                  out.write("HTTP/1.1 503 Service Unavailable\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                } else if (path.equals("/404")) {
                  out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                } else if (path.equals("/trunc")) {
                  out.write("HTTP/1.1 200 OK\r\nContent-Length: 20\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                  out.write("short".getBytes(StandardCharsets.ISO_8859_1));
                } else if (path.equals("/enospc") || path.equals("/okapk")) {
                  String okBody = "OK-APK";
                  out.write(("HTTP/1.1 200 OK\r\nContent-Length: " + okBody.length()
                      + "\r\nConnection: close\r\n\r\n" + okBody).getBytes(StandardCharsets.ISO_8859_1));
                } else {
                  out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                }
                out.flush();
              } catch (Exception ignored) {
              } finally {
                try {
                  sock.close();
                } catch (IOException ignored) {
                }
              }
            });
            handler.setDaemon(true);
            handler.start();
          } catch (IOException e) {
            return;
          }
        }
      });
      server.setDaemon(true);
      server.start();
      java.util.function.Function<String, Integer> hitOf =
          p -> {
            AtomicInteger a = hits.get(p);
            return a == null ? 0 : a.get();
          };

      // D1. a spent budget throws "timeout" BEFORE opening any connection.
      AppUpdater.Result expiredRes =
          AppUpdater.checkLatestFromUrls(
              "1.3.7", base + "/neverhit", base + "/neverhit", allowLocal,
              System.nanoTime() - 1_000_000L);
      check(!expiredRes.ok && expiredRes.error != null && expiredRes.error.contains("timeout")
              && hitOf.apply("/neverhit") == 0,
          "v1.3.8 budget: an already-spent deadline fails with timeout without connecting (API or fallback)");
      boolean expiredGet = false;
      try {
        AppUpdater.httpGetFollowing(
            base + "/neverhit", 3000, 3000, allowLocal, "disallowed check url",
            System.nanoTime() - 1_000_000L);
      } catch (IOException e) {
        expiredGet = e.getMessage() != null && e.getMessage().contains("timeout");
      }
      boolean expiredTag = false;
      try {
        AppUpdater.fetchLatestTag(base + "/neverhit", allowLocal, System.nanoTime() - 1_000_000L);
      } catch (IOException e) {
        expiredTag = e.getMessage() != null && e.getMessage().contains("timeout");
      }
      boolean expiredHtml = false;
      try {
        AppUpdater.readHtmlTagScoped(
            new ByteArrayInputStream("<a href=\"/WaraGe/PadFont/releases/tag/v1.3.8\">x</a>".getBytes(StandardCharsets.UTF_8)),
            1024, System.nanoTime() - 1_000_000L);
      } catch (IOException e) {
        expiredHtml = "timeout".equals(e.getMessage());
      }
      check(expiredGet && expiredTag && expiredHtml && hitOf.apply("/neverhit") == 0,
          "v1.3.8 budget: httpGetFollowing, fetchLatestTag and readHtmlTagScoped stop at the deadline without connecting/reading");

      // D2. the API path spends the budget -> the web fallback never connects.
      long startNanos = System.nanoTime();
      AppUpdater.Result slowRes =
          AppUpdater.checkLatestFromUrls(
              "1.3.7", base + "/slowapi", base + "/webfallback", allowLocal,
              startNanos + 400_000_000L);
      long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
      check(!slowRes.ok && slowRes.error != null
              && (slowRes.error.toLowerCase(Locale.ROOT).contains("timed out") || slowRes.error.contains("timeout"))
              && hitOf.apply("/slowapi") == 1 && hitOf.apply("/webfallback") == 0 && elapsedMs < 4000L,
          "v1.3.8 budget: a slow API attempt spends the 16 s budget and the web fallback throws timeout before connecting (elapsed " + elapsedMs + " ms)");

      // D3. transient 503 + 503 + 200 -> succeeds on try 3 with 800/1600 ms pauses, no .part.
      File dstFlaky = new File(dirV138, "PadFont-1.3.8-flaky.apk");
      List<Long> pauses = new ArrayList<>();
      AppUpdater.DownloadResult flaky =
          AppUpdater.downloadWithRetries(
              base + "/flaky2", dstFlaky, AppUpdater.DOWNLOAD_MAX_TRIES, allowLocal, 3000, 3000,
              ms -> pauses.add(ms), null);
      check(flaky.ok && flaky.attempts == 3 && flaky.bytes == "APK-FLAKY-OK".length()
              && "APK-FLAKY-OK".equals(readText(dstFlaky))
              && pauses.equals(Arrays.asList(800L, 1600L))
              && !new File(dstFlaky.getAbsolutePath() + ".part").exists()
              && hitOf.apply("/flaky2") == 3,
          "v1.3.8 retry: two transient 503s then 200 succeed on try 3 (800/1600 ms pauses), .part renamed away");

      // D4. all 503 -> stops after 3 tries, keeps the old verified APK, leaves no .part.
      File dstFail = new File(dirV138, "PadFont-1.3.8-fail.apk");
      writeText(dstFail, "OLD-VERIFIED");
      List<Long> failPauses = new ArrayList<>();
      AppUpdater.DownloadResult alwaysFail =
          AppUpdater.downloadWithRetries(
              base + "/always503", dstFail, 3, allowLocal, 3000, 3000,
              ms -> failPauses.add(ms), null);
      check(!alwaysFail.ok && alwaysFail.attempts == 3 && "HTTP 503".equals(alwaysFail.error)
              && failPauses.equals(Arrays.asList(800L, 1600L)) && "OLD-VERIFIED".equals(readText(dstFail))
              && !new File(dstFail.getAbsolutePath() + ".part").exists() && hitOf.apply("/always503") == 3,
          "v1.3.8 retry: three failed tries give up with the last error, keep the existing APK and remove .part");

      // D5. HTTP 404 is final (1 try, no pause).
      File dst404 = new File(dirV138, "PadFont-1.3.8-404.apk");
      List<Long> p404 = new ArrayList<>();
      AppUpdater.DownloadResult notFound =
          AppUpdater.downloadWithRetries(
              base + "/404", dst404, 3, allowLocal, 3000, 3000, ms -> p404.add(ms), null);
      check(!notFound.ok && notFound.attempts == 1 && "HTTP 404".equals(notFound.error)
              && p404.isEmpty() && !dst404.exists() && !new File(dst404.getAbsolutePath() + ".part").exists(),
          "v1.3.8 retry: HTTP 404 is not retried and leaves no file/.part");

      // D6. a disallowed URL is refused in 1 try without connecting (no policy bypass on retry).
      File dstDeny = new File(dirV138, "PadFont-1.3.8-deny.apk");
      List<Long> pDeny = new ArrayList<>();
      AppUpdater.DownloadResult denied =
          AppUpdater.downloadWithRetries(
              base + "/okapk", dstDeny, 3, u -> false, 3000, 3000, ms -> pDeny.add(ms), null);
      check(!denied.ok && denied.attempts == 1 && "disallowed download url".equals(denied.error)
              && pDeny.isEmpty() && !dstDeny.exists() && hitOf.apply("/okapk") == 0,
          "v1.3.8 retry: a URL refused by the hop policy is final and never reaches the server");

      // D7. ENOSPC (disk full) stops after the first try and cleans .part.
      File dstSpace = new File(dirV138, "PadFont-1.3.8-space.apk");
      List<Long> pSpace = new ArrayList<>();
      AppUpdater.DownloadResult space =
          AppUpdater.downloadWithRetries(
              base + "/enospc", dstSpace, 3, allowLocal, 3000, 3000, ms -> pSpace.add(ms),
              part -> new FileOutputStream(part) {
                @Override
                public void write(byte[] b, int off, int len) throws IOException {
                  super.write(b, off, Math.min(len, 2));
                  throw new IOException("write failed: ENOSPC (No space left on device)");
                }
              });
      check(!space.ok && space.attempts == 1 && space.error != null && space.error.contains("ENOSPC")
              && space.isSpace() && pSpace.isEmpty() && !dstSpace.exists()
              && !new File(dstSpace.getAbsolutePath() + ".part").exists() && hitOf.apply("/enospc") == 1,
          "v1.3.8 retry: ENOSPC aborts after 1 try (no pause, no retry) and removes .part");

      // D8. a body cut short of Content-Length is a truncated download and is retried.
      File dstTrunc = new File(dirV138, "PadFont-1.3.8-trunc.apk");
      List<Long> pTrunc = new ArrayList<>();
      AppUpdater.DownloadResult truncated =
          AppUpdater.downloadWithRetries(
              base + "/trunc", dstTrunc, 3, allowLocal, 3000, 3000, ms -> pTrunc.add(ms), null);
      check(!truncated.ok && truncated.attempts == 3 && pTrunc.size() == 2
              && !dstTrunc.exists() && !new File(dstTrunc.getAbsolutePath() + ".part").exists(),
          "v1.3.8 retry: a short/truncated body is retried up to 3 tries and leaves no file/.part");
    }

    // ---- v1.3.8 E. declared Content-Length, truncation and source contracts ----
    final boolean[] readAttempted = {false};
    InputStream neverRead = new InputStream() {
      @Override public int read() {
        readAttempted[0] = true;
        return -1;
      }
      @Override public int read(byte[] b, int off, int len) {
        readAttempted[0] = true;
        return -1;
      }
    };
    File oversizedDeclared = new File(dirV138, "PadFont-9.9.9.apk");
    boolean declaredRejected = false;
    try {
      AppUpdater.downloadToFile(
          new FakeHttp(200, neverRead, AppUpdater.MAX_APK_BYTES + 1L), oversizedDeclared);
    } catch (IOException e) {
      declaredRejected = e.getMessage() != null && e.getMessage().contains("64 MB");
    }
    check(declaredRejected && !readAttempted[0] && !oversizedDeclared.exists()
            && !new File(oversizedDeclared.getAbsolutePath() + ".part").exists(),
        "v1.3.8 audit: a declared Content-Length over 64 MB is refused before reading a byte (no .part)");
    File shortDst = new File(dirV138, "PadFont-1.3.8-short.apk");
    boolean shortRejected = false;
    try {
      AppUpdater.downloadToFile(
          new FakeHttp(200, new ByteArrayInputStream("42".getBytes(StandardCharsets.UTF_8)), 10L),
          shortDst);
    } catch (IOException e) {
      shortRejected = e.getMessage() != null && e.getMessage().contains("short read 2/10");
    }
    check(shortRejected && !shortDst.exists() && !new File(shortDst.getAbsolutePath() + ".part").exists(),
        "v1.3.8 audit: a body shorter than its declared Content-Length fails as a short read and removes .part");
    for (File f : new File[] {dirV138}) {
      File[] kids = f.isDirectory() ? f.listFiles() : null;
      if (kids != null) for (File k : kids) k.delete();
      f.delete();
    }

    // ---- v1.3.8 F. source contracts (budget wiring, retry core, strict sha, audit fixes) ----
    String updaterV138 = read("src/dev/warage/padfont/AppUpdater.java");
    String updateCheckSrc = read("src/dev/warage/padfont/UpdateCheck.java");
    check(updateCheckSrc.contains("public static final int TOTAL_MS = 16000;")
            && updateCheckSrc.contains("public static long deadline(long startNanos)")
            && updateCheckSrc.contains("public static long remainingMs(long deadlineNanos, long nowNanos)")
            && updateCheckSrc.contains("public static boolean expired(long deadlineNanos, long nowNanos)")
            && updateCheckSrc.contains("public static int hopTimeoutMs(int configuredMs, long remainingMs)")
            && read("tests/run-tests.sh").contains("UpdateCheck.java"),
        "v1.3.8 UpdateCheck: 16 s budget model is compiled by the JVM test runner");
    check(updaterV138.contains("DOWNLOAD_MAX_TRIES = 3") && updaterV138.contains("DOWNLOAD_RETRY_BASE_MS = 800L")
            && updaterV138.contains("UpdateCheck.deadline(System.nanoTime())")
            && updaterV138.contains("UpdateCheck.hopTimeoutMs(") && updaterV138.contains("UpdateCheck.remainingMs(")
            && updaterV138.contains("UpdateCheck.expired(")
            && updaterV138.contains("if (connectTimeoutMs <= 0 || readTimeoutMs <= 0) throw new IOException(\"timeout\");")
            && updaterV138.contains("if (!isAllowedDownloadUrl(target)) throw new IOException(\"disallowed download url\");"),
        "v1.3.8 AppUpdater: per-hop budget wiring, setConnectTimeout(0) guard and download policy preserved");
    check(updaterV138.contains("static DownloadResult downloadWithRetries(")
            && updaterV138.contains("throw new IOException(r.error);")
            && updaterV138.contains("part.delete();") && updaterV138.contains("downloadRetryPauseMs(attempt)")
            && updaterV138.contains("private static final PartOpener FILE_PART_OPENER = FileOutputStream::new;")
            && updaterV138.contains("if (declared > MAX_APK_BYTES) throw new IOException(\"APK is larger than 64 MB\");")
            && updaterV138.contains("if (declared >= 0L && total != declared)"),
        "v1.3.8 AppUpdater: downloadToFile is wired to the pure-Java retry core with .part cleanup and declared-length checks");
    check(updaterV138.contains("public static String sha256Digest(String digest)")
            && updaterV138.contains("public static String reconcileSha(String apiDigestHex, String shaFileText)")
            && updaterV138.contains("private static boolean containsSha256HexRun(String s)")
            && updaterV138.contains("String digestSha = apk == null ? null : sha256Digest(apk.digest);")
            && !updaterV138.contains("String algo = colon >= 0"),
        "v1.3.8 AppUpdater: strict .sha256 line parser, strict API digest and reconcileSha replace the loose scanner");
    String mainV138 = read("src/dev/warage/padfont/MainActivity.java");
    check(mainV138.contains("AppUpdater.reconcileSha(digest, shaText)")
            && mainV138.contains("AppUpdater.isSpaceFailure(msg)")
            && mainV138.contains("Lang.t(\"update_download_space\")")
            && mainV138.contains("stateView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);")
            && mainV138.contains("private void announceUpdateStatus()")
            && mainV138.contains("root.announceForAccessibility(text)")
            && mainV138.contains("announceUpdateStatus();")
            && mainV138.contains("try {\n      UPDATE_CHECK_WORKER.execute(")
            && mainV138.contains("try {\n      UPDATE_DOWNLOAD_WORKER.execute(")
            && mainV138.contains("UPDATE_DOWNLOAD.reset();"),
        "v1.3.8 audit: MainActivity reconciles both SHA sources, maps ENOSPC to its own sentence, announces status changes and releases a rejected worker slot");
    check(!mainV138.contains("Lang.t(\"update_downloading\").equals(updateMessage)")
            && !mainV138.contains("Lang.t(\"update_verifying\").equals(updateMessage)")
            && mainV138.contains("updateDownloading = false;\n      updateMessage = \"\";"),
        "v1.3.8 audit: the interrupted-download message is cleared unconditionally (a different stored language no longer leaves a stale 'downloading…' line)");
    check(updaterV138.contains("static String httpGetFollowing(")
            && updaterV138.contains("static String fetchLatestTag(\n      String webLatestUrl,\n      java.util.function.Predicate<String> hopAllowed,\n      final long deadlineNanos)"),
        "v1.3.8: budget-aware httpGetFollowing/fetchLatestTag overloads exist alongside the existing seams");

    // ==================================================================== v1.3.9
    // ---- v1.3.9 A. five check records + elapsed ms unit boundaries ----
    check(UpdateHistory.MAX_RECORDS == 10 && UpdateHistory.MAX_ELAPSED_MS == 60000L,
        "v1.3.9 · v1.3.19: UpdateHistory keeps 10 records and caps a stored elapsed at 60,000 ms");
    check(UpdateHistory.cleanElapsed(0L) == 0L && UpdateHistory.cleanElapsed(-5L) == 0L
            && UpdateHistory.cleanElapsed(1L) == 1L && UpdateHistory.cleanElapsed(60000L) == 60000L
            && UpdateHistory.cleanElapsed(60001L) == 0L && UpdateHistory.cleanElapsed(Long.MAX_VALUE) == 0L,
        "v1.3.9: cleanElapsed accepts only 1..60,000 ms");
    check("1,234 ms".equals(UpdateHistory.elapsedText(1234L)) && "".equals(UpdateHistory.elapsedText(0L))
            && "".equals(UpdateHistory.elapsedText(-1L)) && "".equals(UpdateHistory.elapsedText(60001L))
            && "60,000 ms".equals(UpdateHistory.elapsedText(60000L)),
        "v1.3.9: elapsedText formats 1..60,000 ms with grouping and is empty otherwise");
    String hist5 = "";
    for (int i = 0; i < 12; i++) {
      hist5 = UpdateHistory.append(hist5, i % 2 == 0, histAt + i * 1000L, i % 2 == 0 ? "" : "HTTP 503", 100L + i);
    }
    List<UpdateHistory.Record> parsed5 = UpdateHistory.parse(hist5);
    check(parsed5.size() == 10 && parsed5.get(0).atMs == histAt + 11000L && parsed5.get(0).elapsedMs == 111L
            && parsed5.get(9).atMs == histAt + 2000L && parsed5.get(9).elapsedMs == 102L,
        "v1.3.9 · v1.3.19: append keeps the newest 10 records (oldest two dropped) with each elapsed ms");
    check(hist5.contains("\"ms\":111") && !hist5.contains("\"ms\":0"),
        "v1.3.9: a sane elapsed is stored as JSON \"ms\"");
    String noMs = UpdateHistory.append("", true, histAt, "", 0L);
    String badMs1 = UpdateHistory.append("", true, histAt, "", -10L);
    String badMs2 = UpdateHistory.append("", true, histAt, "", 60001L);
    check(!noMs.contains("\"ms\"") && !badMs1.contains("\"ms\"") && !badMs2.contains("\"ms\"")
            && UpdateHistory.parse(noMs).get(0).elapsedMs == 0L
            && UpdateHistory.parse(badMs1).get(0).elapsedMs == 0L
            && UpdateHistory.parse(badMs2).get(0).elapsedMs == 0L,
        "v1.3.9: an out-of-range elapsed is not stored and reads back as 0");
    String tamperedMs = "[{\"ok\":true,\"at\":" + histAt + ",\"ms\":\"123\"},"
        + "{\"ok\":true,\"at\":" + (histAt + 1L) + ",\"ms\":1.5},"
        + "{\"ok\":true,\"at\":" + (histAt + 2L) + ",\"ms\":-5},"
        + "{\"ok\":true,\"at\":" + (histAt + 3L) + ",\"ms\":60001},"
        + "{\"ok\":true,\"at\":" + (histAt + 4L) + ",\"ms\":1e300}]";
    List<UpdateHistory.Record> tamperedMsParsed = UpdateHistory.parse(tamperedMs);
    boolean allZeroMs = tamperedMsParsed.size() == 5;
    for (UpdateHistory.Record r : tamperedMsParsed) if (r.elapsedMs != 0L) allZeroMs = false;
    check(allZeroMs, "v1.3.9: tampered \"ms\" values (string, fraction, negative, over cap, 1e300) read as 0");
    String fiveHeavy = "";
    String heavyErr = repeat('\uD83D', 30) + repeat('\uDE00', 30) + repeat('x', 60);
    for (int i = 0; i < 5; i++) {
      fiveHeavy = UpdateHistory.append(fiveHeavy, false, histAt + i, heavyErr + i, 60000L);
    }
    check(fiveHeavy.length() < UpdateHistory.MAX_RAW_CHARS && UpdateHistory.parse(fiveHeavy).size() == 5,
        "v1.3.9: five worst-case emoji-reason records stay under MAX_RAW_CHARS and parse back (" + fiveHeavy.length() + " chars)");
    UpdateHistory.Record okRec139 = new UpdateHistory.Record(true, histAt, "", 1234L);
    UpdateHistory.Record failRec139 = new UpdateHistory.Record(false, histAt, "HTTP 403 rate limit / timed out", 2500L);
    UpdateHistory.Record noElapsed = new UpdateHistory.Record(false, histAt, "timeout");
    check("성공 · 12-29 17:40 · 1,234 ms".equals(UpdateHistory.line(okRec139, "12-29 17:40")),
        "v1.3.9: the card line shows the elapsed ms between time and reason: " + UpdateHistory.line(okRec139, "12-29 17:40"));
    check("실패 · 12-29 17:40 · 2,500 ms — HTTP 403 (한도 초과·접근 거부)".equals(UpdateHistory.line(failRec139, "12-29 17:40")),
        "v1.3.9: a failed line with elapsed ms and classified reason: " + UpdateHistory.line(failRec139, "12-29 17:40"));
    check("실패 · 12-29 17:40 — 시간 초과 (16초 예산)".equals(UpdateHistory.line(noElapsed, "12-29 17:40")),
        "v1.3.10: an old record without elapsed ms omits the elapsed fragment and a timeout names the 16 s budget");

    // ---- v1.3.9 B. filter chips, counts, success rate + word-boundary HTTP classification ----
    check(UpdateHistory.FILTERS.length == 3 && "all".equals(UpdateHistory.FILTERS[0])
            && "success".equals(UpdateHistory.FILTERS[1]) && "failure".equals(UpdateHistory.FILTERS[2])
            && "all".equals(UpdateHistory.normalizeFilter(null))
            && "all".equals(UpdateHistory.normalizeFilter("bogus"))
            && "success".equals(UpdateHistory.normalizeFilter("success")),
        "v1.3.9: FILTERS are all/success/failure and unknown filters normalize to all");
    List<UpdateHistory.Record> mixed =
        Arrays.asList(
            new UpdateHistory.Record(true, histAt + 4, "", 100L),
            new UpdateHistory.Record(false, histAt + 3, "HTTP 403", 200L),
            new UpdateHistory.Record(true, histAt + 2, "", 300L),
            new UpdateHistory.Record(true, histAt + 1, "", 400L),
            new UpdateHistory.Record(false, histAt, "timeout", 500L));
    check(UpdateHistory.count(mixed, "all") == 5 && UpdateHistory.count(mixed, "success") == 3
            && UpdateHistory.count(mixed, "failure") == 2 && UpdateHistory.count(null, "all") == 0
            && UpdateHistory.count(Arrays.asList((UpdateHistory.Record) null), "all") == 0,
        "v1.3.9: count(records, filter) counts all/success/failure and skips nulls");
    check("전체 5".equals(UpdateHistory.chipLabel("all", mixed))
            && "성공 3".equals(UpdateHistory.chipLabel("success", mixed))
            && "실패 2".equals(UpdateHistory.chipLabel("failure", mixed))
            && "전체 0".equals(UpdateHistory.chipLabel("all", null)),
        "v1.3.9: chip labels carry counts (전체 5 · 성공 3 · 실패 2)");
    List<UpdateHistory.Record> onlyOk = UpdateHistory.filter(mixed, "success");
    List<UpdateHistory.Record> onlyFail = UpdateHistory.filter(mixed, "failure");
    check(onlyOk.size() == 3 && onlyOk.get(0).atMs == histAt + 4 && onlyOk.get(2).atMs == histAt + 1
            && onlyFail.size() == 2 && onlyFail.get(0).atMs == histAt + 3 && UpdateHistory.filter(mixed, "nope").size() == 5
            && UpdateHistory.filter(null, "success").isEmpty(),
        "v1.3.9: filter keeps the newest-first order and an unknown filter shows everything");
    check("성공 기록이 없어요.".equals(UpdateHistory.emptyFilterText("success"))
            && "실패 기록이 없어요.".equals(UpdateHistory.emptyFilterText("failure"))
            && "".equals(UpdateHistory.emptyFilterText("all")),
        "v1.3.9: empty filter notes exist for success/failure and none for all");
    check("최근 5건 중 성공 3건 (60%)".equals(UpdateHistory.rateLine(mixed)),
        "v1.3.9: rateLine reports the recent success rate: " + UpdateHistory.rateLine(mixed));
    check("최근 3건 중 성공 1건 (33%)".equals(
            UpdateHistory.rateLine(Arrays.asList(
                new UpdateHistory.Record(true, histAt, ""), new UpdateHistory.Record(false, histAt - 1, ""),
                new UpdateHistory.Record(false, histAt - 2, ""))))
            && "최근 3건 중 성공 2건 (67%)".equals(
                UpdateHistory.rateLine(Arrays.asList(
                    new UpdateHistory.Record(true, histAt, ""), new UpdateHistory.Record(true, histAt - 1, ""),
                    new UpdateHistory.Record(false, histAt - 2, ""))))
            && "".equals(UpdateHistory.rateLine(null)) && "".equals(UpdateHistory.rateLine(Arrays.asList()))
            && "".equals(UpdateHistory.rateLine(Arrays.asList((UpdateHistory.Record) null))),
        "v1.3.9: rateLine rounds 1/3→33%, 2/3→67% and is empty without records");
    List<UpdateHistory.Record> sixOk = new ArrayList<>();
    for (int i = 0; i < 10; i++) sixOk.add(new UpdateHistory.Record(false, histAt - i, ""));
    sixOk.add(new UpdateHistory.Record(true, histAt - 10, ""));
    check("최근 10건 중 성공 0건 (0%)".equals(UpdateHistory.rateLine(sixOk)),
        "v1.3.9 · v1.3.19: rateLine only counts the newest 10 records");
    check(UpdateHistory.httpStatus("HTTP 403 rate limit / timed out") == 403
            && UpdateHistory.httpStatus("redirect HTTP 404") == 404
            && UpdateHistory.httpStatus("myhttp 500") == 0
            && UpdateHistory.httpStatus("http_403") == 0
            && "update_reason_http_403".equals(UpdateHistory.failureReasonKey("HTTP 403 rate limit / timed out"))
            && "update_reason_http".equals(UpdateHistory.failureReasonKey("HTTP 503 / timed out"))
            && "".equals(UpdateHistory.failureReasonKey("myhttp 500"))
            && "update_reason_offline".equals(UpdateHistory.failureReasonKey("api.github.com"))
            && "update_reason_offline".equals(UpdateHistory.failureReasonKey("github.com / api.github.com"))
            && "".equals(UpdateHistory.failureReasonKey(" / , "))
            && "".equals(UpdateHistory.failureReasonKey("/")),
        "v1.3.9: httpStatus requires a word boundary, HTTP is classified first and a separator-only reason is not offline");

    // ---- v1.3.9 C. UpdateCheck overflow-safe clock arithmetic + hopTimeout(deadline) ----
    check(UpdateCheck.NO_DEADLINE == Long.MAX_VALUE, "v1.3.9: NO_DEADLINE is Long.MAX_VALUE");
    check(!UpdateCheck.expired(1_000_000_001L, 1_000_000_000L) && UpdateCheck.expired(1_000_000_000L, 1_000_000_000L)
            && UpdateCheck.expired(Long.MIN_VALUE, Long.MAX_VALUE) && !UpdateCheck.expired(Long.MAX_VALUE, Long.MIN_VALUE)
            && !UpdateCheck.expired(UpdateCheck.NO_DEADLINE, Long.MAX_VALUE - 1),
        "v1.3.9: expired() compares directly — exact to 1 ns and overflow-free for any long pair");
    check(UpdateCheck.remainingMs(Long.MAX_VALUE - 1L, Long.MIN_VALUE) == Long.MAX_VALUE / 4
            && UpdateCheck.remainingMs(Long.MIN_VALUE, Long.MAX_VALUE) == 0L
            && UpdateCheck.remainingMs(1_000_000_001L, 1_000_000_000L) == 0L,
        "v1.3.9: remainingMs treats a wrapped subtraction as a large budget and a past deadline as 0");
    check(UpdateCheck.hopTimeout(8000, 1000L, 1000L) == 0 && UpdateCheck.hopTimeout(8000, 500L, 900L) == 0,
        "v1.3.9: hopTimeout is 0 once the deadline is reached (caller must not connect)");
    check(UpdateCheck.hopTimeout(8000, 1_000_000L, 0L) == 1
            && UpdateCheck.hopTimeout(8000, 1_000_001L, 0L) == 2
            && UpdateCheck.hopTimeout(8000, 5_000_500_000L, 0L) == 5001
            && UpdateCheck.hopTimeout(8000, 20_000_000_000L, 0L) == 8000,
        "v1.3.9: hopTimeout rounds a sub-ms remainder up to 1 ms and caps at the configured wait");
    check(UpdateCheck.hopTimeout(0, 500_000_000L, 0L) == 500
            && UpdateCheck.hopTimeout(-1, 500_000_000L, 0L) == 500
            && UpdateCheck.hopTimeout(8000, UpdateCheck.NO_DEADLINE, 0L) == 8000
            && UpdateCheck.hopTimeout(0, UpdateCheck.NO_DEADLINE, 0L) == Integer.MAX_VALUE
            && UpdateCheck.hopTimeout(8000, Long.MAX_VALUE - 1L, Long.MIN_VALUE) == 8000
            && UpdateCheck.hopTimeout(0, Long.MAX_VALUE - 1L, Long.MIN_VALUE) == Integer.MAX_VALUE,
        "v1.3.9: hopTimeout bounds a 0/unset wait by the budget, honours NO_DEADLINE and survives a wrapped subtraction");

    // ---- v1.3.9 D. real local server: retry progress listener, cancel, Error .part cleanup, redirect ----
    final File dirV139 = new File(System.getProperty("java.io.tmpdir"), "padfont-v139-" + System.nanoTime());
    check(dirV139.mkdirs() || dirV139.isDirectory(), "v1.3.9 temp dir");
    final Map<String, AtomicInteger> hits139 = new ConcurrentHashMap<>();
    try (ServerSocket ss = new ServerSocket(0)) {
      final int port = ss.getLocalPort();
      final String base = "http://127.0.0.1:" + port;
      final java.util.function.Predicate<String> allowLocal =
          u -> AppUpdater.isAllowedCheckUrl(u) || u.startsWith("http://127.0.0.1:");
      Thread server = new Thread(() -> {
        while (true) {
          try {
            final Socket sock = ss.accept();
            Thread handler = new Thread(() -> {
              try {
                InputStream in = sock.getInputStream();
                byte[] buf = new byte[2048];
                int n;
                StringBuilder req = new StringBuilder();
                while ((n = in.read(buf)) != -1) {
                  req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
                  if (req.indexOf("\r\n\r\n") >= 0) break;
                }
                String r = req.toString();
                String path = "/";
                int sp1 = r.indexOf(' ');
                int sp2 = sp1 >= 0 ? r.indexOf(' ', sp1 + 1) : -1;
                if (sp1 >= 0 && sp2 > sp1) path = r.substring(sp1 + 1, sp2);
                hits139.computeIfAbsent(path, k -> new AtomicInteger()).incrementAndGet();
                OutputStream out = sock.getOutputStream();
                if (path.equals("/flaky2") || path.equals("/flaky3")) {
                  if (hits139.get(path).get() <= 2) {
                    out.write("HTTP/1.1 503 Service Unavailable\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                        .getBytes(StandardCharsets.ISO_8859_1));
                  } else {
                    String body139 = "APK-139-OK";
                    out.write(("HTTP/1.1 200 OK\r\nContent-Length: " + body139.length()
                        + "\r\nConnection: close\r\n\r\n" + body139).getBytes(StandardCharsets.ISO_8859_1));
                  }
                } else if (path.equals("/always503")) {
                  out.write("HTTP/1.1 503 Service Unavailable\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                } else if (path.equals("/redir")) {
                  out.write("HTTP/1.1 302 Found\r\nLocation: /okapk\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                } else if (path.equals("/okapk")) {
                  String body139b = "OK-APK";
                  out.write(("HTTP/1.1 200 OK\r\nContent-Length: " + body139b.length()
                      + "\r\nConnection: close\r\n\r\n" + body139b).getBytes(StandardCharsets.ISO_8859_1));
                } else {
                  out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                }
                out.flush();
              } catch (Exception ignored) {
              } finally {
                try {
                  sock.close();
                } catch (IOException ignored) {
                }
              }
            });
            handler.setDaemon(true);
            handler.start();
          } catch (IOException e) {
            return;
          }
        }
      });
      server.setDaemon(true);
      server.start();
      java.util.function.Function<String, Integer> hitOf =
          p -> {
            AtomicInteger a = hits139.get(p);
            return a == null ? 0 : a.get();
          };

      // D1. retry progress listener sees (1/2) then (2/2) before each pause; success on try 3.
      File dstListener = new File(dirV139, "PadFont-1.3.9-listener.apk");
      List<String> retryEvents = new ArrayList<>();
      List<Long> pauses139 = new ArrayList<>();
      AppUpdater.DownloadResult withListener =
          AppUpdater.downloadWithRetries(
              base + "/flaky2", dstListener, 3, allowLocal, 3000, 3000,
              ms -> pauses139.add(ms),
              null,
              (retry, total) -> retryEvents.add(retry + "/" + total));
      check(withListener.ok && withListener.attempts == 3 && withListener.bytes == "APK-139-OK".length()
              && retryEvents.equals(Arrays.asList("1/2", "2/2")) && pauses139.equals(Arrays.asList(800L, 1600L))
              && !new File(dstListener.getAbsolutePath() + ".part").exists(),
          "v1.3.9: retry listener reports '1/2' then '2/2' before the 800/1,600 ms pauses and the 3rd try succeeds");

      // D2. cancel: the retry pause throws InterruptedException -> "interrupted", no .part, no further try.
      File dstCancel = new File(dirV139, "PadFont-1.3.9-cancel.apk");
      final int beforeCancel = hitOf.apply("/always503");
      List<String> cancelEvents = new ArrayList<>();
      AppUpdater.DownloadResult canceled =
          AppUpdater.downloadWithRetries(
              base + "/always503", dstCancel, 3, allowLocal, 3000, 3000,
              ms -> {
                throw new InterruptedException("cancel");
              },
              null,
              (retry, total) -> cancelEvents.add(retry + "/" + total));
      check(!canceled.ok && "interrupted".equals(canceled.error) && canceled.attempts == 1
              && cancelEvents.equals(Arrays.asList("1/2")) && hitOf.apply("/always503") == beforeCancel + 1
              && !dstCancel.exists() && !new File(dstCancel.getAbsolutePath() + ".part").exists()
              && AppUpdater.isInterruptError(canceled.error) && !AppUpdater.isInterruptError("HTTP 503")
              && !AppUpdater.isInterruptError(null),
          "v1.3.9 cancel: an interrupted retry pause returns 'interrupted' after 1 try with no .part and no retry");
      // The retry core restores the interrupt flag on the catching thread (the download worker clears
      // it in its finally); clear it on the test thread so the next latch await is not interrupted.
      Thread.interrupted();

      // D3. cancel by Thread.interrupt(): a real 800 ms Thread.sleep pause wakes up at once.
      File dstThreadCancel = new File(dirV139, "PadFont-1.3.9-thcancel.apk");
      final List<AppUpdater.DownloadResult> threadResult = new ArrayList<>();
      final java.util.concurrent.CountDownLatch inPause = new java.util.concurrent.CountDownLatch(1);
      Thread dlThread = new Thread(() -> {
        AppUpdater.DownloadResult r =
            AppUpdater.downloadWithRetries(
                base + "/always503", dstThreadCancel, 3, allowLocal, 3000, 3000,
                ms -> {
                  inPause.countDown();
                  Thread.sleep(ms);
                },
                null,
                null);
        synchronized (threadResult) {
          threadResult.add(r);
        }
      });
      dlThread.start();
      boolean latched = inPause.await(5, java.util.concurrent.TimeUnit.SECONDS);
      long cancelT0 = System.nanoTime();
      dlThread.interrupt();
      dlThread.join(5000L);
      long cancelMs = (System.nanoTime() - cancelT0) / 1_000_000L;
      AppUpdater.DownloadResult tc = threadResult.isEmpty() ? null : threadResult.get(0);
      check(latched && tc != null && !tc.ok && "interrupted".equals(tc.error) && tc.attempts == 1
              && cancelMs < 600L && !dstThreadCancel.exists()
              && !new File(dstThreadCancel.getAbsolutePath() + ".part").exists(),
          "v1.3.9 cancel: Thread.interrupt() wakes the 800 ms retry pause immediately ('interrupted', no .part, " + cancelMs + " ms)");

      // D4. an unchecked Error (OOM) deletes the .part before it is rethrown (no retry).
      File dstError = new File(dirV139, "PadFont-1.3.9-error.apk");
      final int beforeErrOk = hitOf.apply("/okapk");
      boolean errorRethrown = false;
      try {
        AppUpdater.downloadWithRetries(
            base + "/okapk", dstError, 3, allowLocal, 3000, 3000, ms -> {
            },
            part -> {
              new FileOutputStream(part).close();
              throw new OutOfMemoryError("oom-test");
            },
            null);
      } catch (OutOfMemoryError e) {
        errorRethrown = "oom-test".equals(e.getMessage());
      }
      check(errorRethrown && !dstError.exists() && !new File(dstError.getAbsolutePath() + ".part").exists()
              && hitOf.apply("/okapk") == beforeErrOk + 1,
          "v1.3.9 audit: an Error during a download deletes the .part and is rethrown without a retry");

      // D5. redirect hop (302 -> /okapk) is followed, disconnected and the final body is renamed.
      File dstRedirect = new File(dirV139, "PadFont-1.3.9-redir.apk");
      AppUpdater.DownloadResult redirected =
          AppUpdater.downloadWithRetries(
              base + "/redir", dstRedirect, 3, allowLocal, 3000, 3000, ms -> {
              }, null);
      check(redirected.ok && redirected.bytes == "OK-APK".length() && "OK-APK".equals(readText(dstRedirect))
              && hitOf.apply("/redir") == 1 && !new File(dstRedirect.getAbsolutePath() + ".part").exists(),
          "v1.3.9: a 302 download hop to a relative Location succeeds on the first try with no .part");

      // D6. the public downloadToFile(url, dst, listener) seam holds the production GitHub-only
      // URL policy (a 127.0.0.1 URL is refused before connecting, listener never fires).
      File dstPublic = new File(dirV139, "PadFont-1.3.9-public.apk");
      List<String> publicEvents = new ArrayList<>();
      boolean publicDenied = false;
      try {
        AppUpdater.downloadToFile(base + "/flaky3", dstPublic, (r1, t1) -> publicEvents.add(r1 + "/" + t1));
      } catch (IOException e) {
        publicDenied = "disallowed download url".equals(e.getMessage());
      }
      check(publicDenied && publicEvents.isEmpty() && !dstPublic.exists()
              && hitOf.apply("/flaky3") == 0
              && !new File(dstPublic.getAbsolutePath() + ".part").exists(),
          "v1.3.9: public downloadToFile(url, dst, RetryListener) keeps the GitHub-only policy and never connects to a refused URL");
    }
    File[] kids139 = dirV139.listFiles();
    if (kids139 != null) for (File k : kids139) k.delete();
    dirV139.delete();

    // ---- v1.3.9 E. source contracts ----
    String updaterV139 = read("src/dev/warage/padfont/AppUpdater.java");
    String updateCheckV139 = read("src/dev/warage/padfont/UpdateCheck.java");
    String historyV139 = read("src/dev/warage/padfont/UpdateHistory.java");
    check(updaterV139.contains("USER_AGENT = \"PadFont/2.0.2\";")
            && updaterV139.contains("interface RetryListener {")
            && updaterV139.contains("void onRetry(int retry, int totalRetries);")
            && updaterV139.contains("public static long downloadToFile(String url, File dst, RetryListener listener)")
            && updaterV139.contains("RetryListener retryListener,\n      long deadlineNanos) {")
            && updaterV139.contains("retryListener.onRetry(attempt, totalRetries);")
            && updaterV139.contains("public static boolean isInterruptError(String error)")
            && updaterV139.contains("if (t instanceof Error) {")
            && updaterV139.contains("if (Thread.currentThread().isInterrupted()) throw new IOException(\"interrupted\");")
            && updaterV139.contains("if (Thread.currentThread().isInterrupted()) {\n        return new DownloadResult(false, 0L, attempt, \"interrupted\");")
            && updaterV139.contains("if (!handedOff) c.disconnect();"),
        "v1.3.9 AppUpdater: RetryListener progress, interrupt cancel, Error .part cleanup and disconnect-on-every-path are wired");
    check(updateCheckV139.contains("public static final long NO_DEADLINE = Long.MAX_VALUE;")
            && updateCheckV139.contains("public static int hopTimeout(int configuredMs, long deadlineNanos, long nowNanos)")
            && updateCheckV139.contains("leftNanos % 1_000_000L == 0L")
            && updateCheckV139.contains("return nowNanos >= deadlineNanos;"),
        "v1.3.9 UpdateCheck: overflow-safe expired()/remainingMs() and the nanosecond hopTimeout(deadline) overload exist");
    check(historyV139.contains("public static final int MAX_RECORDS = 10;")
            && historyV139.contains("public static final long MAX_ELAPSED_MS = 60000L;")
            && historyV139.contains("public static final String[] FILTERS = {FILTER_ALL, FILTER_SUCCESS, FILTER_FAILURE};")
            && historyV139.contains("public static String rateLine(List<Record> history)")
            && historyV139.contains("public static String chipLabel(String filter, List<Record> history)")
            && historyV139.contains("public static String emptyFilterText(String filter)")
            && historyV139.contains("private static boolean isWordChar(char c)")
            && historyV139.contains("private static final String[] GITHUB_HOSTS"),
        "v1.3.9 UpdateHistory: 5 records, elapsed ms, counted filter chips, rate line and word-boundary HTTP classification exist");
    for (String key : new String[] {"update_hist_elapsed", "update_hist_rate", "update_filter_all",
        "update_filter_empty_ok", "update_filter_empty_fail", "update_history_more", "update_history_less",
        "update_download_retry", "update_download_cancel_btn", "update_download_canceling",
        "update_download_canceled", "a11y_chip_selected"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key) && !Lang.t("en", key).equals(key)
              && !Lang.t("zh", key).equals(key) && !Lang.t("ja", key).equals(key)
              && !Lang.t("ru", key).equals(key) && !Lang.t("th", key).equals(key),
          "v1.3.9: Lang has the 6-language string " + key);
    }
    check("다시 시도 1/2 — 연결이 끊겨 다시 내려받는 중…".equals(Lang.format("ko", "update_download_retry", 1, 2))
            && "Retry 2/2 — connection dropped, downloading again…".equals(Lang.format("en", "update_download_retry", 2, 2))
            && "자세히 보기".equals(Lang.t("ko", "update_history_more"))
            && "전체".equals(Lang.t("ko", "update_filter_all")),
        "v1.3.9: the retry progress sentence formats as '다시 시도 1/2 — 연결이 끊겨 다시 내려받는 중…' in all six languages");

    // ==================================================================== v1.3.10
    // ---- v1.3.10 A. token masking (idempotent) + the 16 s budget timeout label ----
    final long atV1310 = 1_800_000_000_000L;
    check(UpdateHistory.maskTokens(null).isEmpty() && UpdateHistory.maskTokens("").isEmpty(),
        "v1.3.10: maskTokens guards null/empty without throwing");
    String ghTok = "ghp_" + repeat('a', 36);
    check(("GET failed: " + ghTok + " done").replace(ghTok, "ghp_***")
            .equals(UpdateHistory.maskTokens("GET failed: " + ghTok + " done")),
        "v1.3.10: maskTokens masks a ghp_ GitHub token to ghp_***");
    check("github_pat_*** / gho_***".equals(
            UpdateHistory.maskTokens("github_pat_" + repeat('B', 20) + " / gho_12345678")),
        "v1.3.10: maskTokens masks github_pat_ and gho_ tokens");
    check("Authorization: Bearer ***".equals(UpdateHistory.maskTokens("Authorization: Bearer abc.def-123")),
        "v1.3.10: maskTokens masks an Authorization: Bearer header value");
    check("headers x-api-key: ***".equals(UpdateHistory.maskTokens("headers x-api-key: live1234567890")),
        "v1.3.10: maskTokens masks an X-Api-Key header value");
    check("x-api-key: ***".equals(UpdateHistory.maskTokens("x-api-key: ab"))
            && "authorization: ***".equals(UpdateHistory.maskTokens("authorization: bearer"))
            && "X-Auth-Token: ***".equals(UpdateHistory.maskTokens("X-Auth-Token: z")),
        "v1.3.10 audit: a header credential shorter than 4 characters (X-Api-Key: ab) is masked too");
    check("proxy-authorization=*** ***".equals(UpdateHistory.maskTokens("proxy-authorization=token abcd1234"))
            && "Authorization: Basic ***".equals(UpdateHistory.maskTokens("Authorization: Basic dXNlcjpwYXNz")),
        "v1.3.10: maskTokens masks authorization token/basic values (the query rule also clears the bare value)");
    check("used bearer *** here".equals(
            UpdateHistory.maskTokens("used bearer eyJhbGciOiJIUzI1NiJ9.payload.sig here")),
        "v1.3.10: maskTokens masks a bare Bearer token");
    check("https://***@example.com/x".equals(UpdateHistory.maskTokens("https://user:pass@example.com/x")),
        "v1.3.10: maskTokens masks URL user:pass credentials");
    check("https://x/y?access_token=***&sp=r&sv=2022&sig=***&X-Amz-Signature=***&key=***&lang=ko".equals(
            UpdateHistory.maskTokens(
                "https://x/y?access_token=abc123&sp=r&sv=2022&sig=ZZZ&X-Amz-Signature=QQQ&key=K&lang=ko")),
        "v1.3.10: maskTokens masks secret query parameters and keeps non-secret ones (sp, sv, lang)");
    String[] secretSamples = {
      ghTok, "Authorization: Bearer abc.def-123", "x-api-key: live1234567890",
      "proxy-authorization=token abcd1234", "used bearer eyJhbGciOiJIUzI1NiJ9.payload.sig here",
      "https://user:pass@example.com/x",
      "https://x/y?access_token=abc123&sp=r&sig=ZZZ&X-Amz-Signature=QQQ&key=K",
      "Authorization: Basic dXNlcjpwYXNz"
    };
    boolean maskIdempotent = true;
    for (String sample : secretSamples) {
      String once = UpdateHistory.maskTokens(sample);
      if (!once.equals(UpdateHistory.maskTokens(once))) maskIdempotent = false;
      if (sample.equals(once) && !sample.contains("Bearer") && !sample.contains("bearer")) maskIdempotent = false;
    }
    check(maskIdempotent, "v1.3.10: maskTokens is idempotent — masking a masked text returns the same text");
    String maskedErr = UpdateHistory.sanitizeError(
        "HTTP 401 Authorization: Bearer topsecretvalue ghp_" + repeat('c', 20));
    check(maskedErr.contains("Bearer ***") && maskedErr.contains("ghp_***")
            && !maskedErr.contains("topsecret") && !maskedErr.contains(repeat('c', 20)),
        "v1.3.10: sanitizeError masks tokens before the card, history and diagnostics ever see them: " + maskedErr);
    check("시간 초과 (16초 예산)".equals(UpdateHistory.timeoutBudgetLabel())
            && "시간 초과 (16초 예산)".equals(UpdateHistory.reasonLabel("request timed out"))
            && "update_reason_timeout".equals(UpdateHistory.failureReasonKey("request timed out"))
            && UpdateHistory.summaryLine(
                    Arrays.asList(new UpdateHistory.Record(false, atV1310, "timed out")))
                .contains("시간 초과 (16초 예산)"),
        "v1.3.10: a timeout reason carries the 16 s check budget (시간 초과 (16초 예산)) on the line, summary and diagnostics");
    for (String code : Lang.CODES) {
      String budget = Lang.f(code, "update_reason_timeout_budget", 16);
      if (budget.isEmpty() || budget.contains("%1") || budget.equals("update_reason_timeout_budget")) {
        throw new AssertionError("v1.3.10: timeout budget label missing in " + code);
      }
    }
    check(true, "v1.3.10: the timeout budget label formats in all six languages with the 16 s value");
    check("PadFont v1.3.10 진단".equals(UpdateHistory.diagShareSubject("1.3.10"))
            && "PadFont v1.3.10 진단".equals(UpdateHistory.diagShareSubject("v1.3.10"))
            && "PadFont v1.3.10 진단".equals(UpdateHistory.diagShareSubject(" v1.3.10\u001b\n "))
            && "PadFont v? 진단".equals(UpdateHistory.diagShareSubject(null))
            && "PadFont v? 진단".equals(UpdateHistory.diagShareSubject("  ")),
        "v1.3.10: diagShareSubject is 'PadFont v1.3.10 진단' (leading v stripped, cleaned, ? when missing)");

    // ---- v1.3.10 B. share template: filter state line, summary header, body ----
    List<UpdateHistory.Record> recsV1310 =
        Arrays.asList(
            new UpdateHistory.Record(true, atV1310, "", 300L),
            new UpdateHistory.Record(false, atV1310 - 1_000L, "request timed out", 16000L),
            new UpdateHistory.Record(true, atV1310 - 2_000L, "", 250L));
    check("필터 선택: 전체 3".equals(UpdateHistory.filterStateLine("all", recsV1310))
            && "필터 선택: 성공 2".equals(UpdateHistory.filterStateLine("success", recsV1310))
            && "필터 선택: 실패 1".equals(UpdateHistory.filterStateLine("failure", recsV1310))
            && "필터 선택: 전체 3".equals(UpdateHistory.filterStateLine("bogus", recsV1310))
            && "".equals(UpdateHistory.filterStateLine("success", null))
            && "".equals(UpdateHistory.filterStateLine("success", new ArrayList<UpdateHistory.Record>())),
        "v1.3.10: filterStateLine reports the selected chip with its count and is empty without records");
    String plainReport = UpdateHistory.diagnostics("v1.3.10", "성공", "", "", "", "", null);
    String shareBody = UpdateHistory.diagShareBody("v1.3.10", plainReport, "success", recsV1310);
    check(shareBody.startsWith(
            "PadFont v1.3.10 업데이트 진단 · 필터 선택: 성공 2 · 확인 요약: 성공 2 · 실패 1 · 시간 초과 (16초 예산) ×1\n"
                + "확인 실패 분류: HTTP 403 0 · HTTP 5xx 0 · 시간 초과 1 · 오프라인 0 · TLS 0 · 그 밖의 실패 0\n\n")
            && shareBody.endsWith(plainReport)
            && shareBody.contains("\n앱: v1.3.10"),
        "v1.3.10 · v1.3.20: the share body header carries version · 필터 선택: … · 확인 요약: …, then the check failure-class line, above the same report");
    String shareNoRecs = UpdateHistory.diagShareBody("1.3.10", plainReport, "success", new ArrayList<UpdateHistory.Record>());
    check("PadFont v1.3.10 업데이트 진단\n\n".concat(plainReport).equals(shareNoRecs),
        "v1.3.10: with no check records the share header keeps only the app version line");
    check("".equals(UpdateHistory.diagShareBody("1.3.10", "", "all", recsV1310))
            && "".equals(UpdateHistory.diagShareBody("1.3.10", null, "all", recsV1310))
            && "".equals(UpdateHistory.diagShareBody("1.3.10", "   ", "all", recsV1310)),
        "v1.3.10: an empty report never opens an empty share");
    check(shareBody.length() <= UpdateHistory.MAX_REPORT_CHARS + 400,
        "v1.3.10: the share body stays bounded (" + shareBody.length() + " chars)");
    check("공유 앱이 없어 복사했습니다".equals(Lang.t("ko", "share_no_app_copied"))
            && !Lang.t("en", "share_no_app_copied").equals("share_no_app_copied"),
        "v1.3.10: the no-share-app fallback sentence is 공유 앱이 없어 복사했습니다 (6 languages)");

    // ---- v1.3.10 C. 3-minute download budget + saturation ----
    final long threeMinNanos = 180_000L * 1_000_000L;
    check(AppUpdater.DOWNLOAD_TOTAL_MS == 180_000,
        "v1.3.10: DOWNLOAD_TOTAL_MS is 3 minutes (180,000 ms)");
    check(AppUpdater.downloadDeadline(0L) == threeMinNanos
            && AppUpdater.downloadDeadline(1_000L) == 1_000L + threeMinNanos
            && AppUpdater.downloadDeadline(-2_000_000_000L) == -2_000_000_000L + threeMinNanos
            && AppUpdater.downloadDeadline(Long.MAX_VALUE - threeMinNanos) == Long.MAX_VALUE
            && AppUpdater.downloadDeadline(Long.MAX_VALUE - threeMinNanos + 1L) == Long.MAX_VALUE
            && AppUpdater.downloadDeadline(Long.MAX_VALUE - threeMinNanos - 1L) == Long.MAX_VALUE - 1L
            && AppUpdater.downloadDeadline(Long.MAX_VALUE) == Long.MAX_VALUE
            && AppUpdater.downloadDeadline(Long.MIN_VALUE) == Long.MIN_VALUE + threeMinNanos,
        "v1.3.10: downloadDeadline saturates at Long.MAX_VALUE instead of wrapping into the past");

    // ---- v1.3.10 D. real local server: budget stop before start / crossing retry pause / mid-body ----
    final File dirV1310 = new File(System.getProperty("java.io.tmpdir"), "padfont-v1310-" + System.nanoTime());
    check(dirV1310.mkdirs() || dirV1310.isDirectory(), "v1.3.10 temp dir");
    final Map<String, AtomicInteger> hits1310 = new ConcurrentHashMap<>();
    try (ServerSocket ss = new ServerSocket(0)) {
      final int port = ss.getLocalPort();
      final String base = "http://127.0.0.1:" + port;
      final java.util.function.Predicate<String> allowLocal =
          u -> AppUpdater.isAllowedCheckUrl(u) || u.startsWith("http://127.0.0.1:");
      Thread server = new Thread(() -> {
        while (true) {
          try {
            final Socket sock = ss.accept();
            Thread handler = new Thread(() -> {
              try {
                InputStream in = sock.getInputStream();
                byte[] buf = new byte[2048];
                int n;
                StringBuilder req = new StringBuilder();
                while ((n = in.read(buf)) != -1) {
                  req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
                  if (req.indexOf("\r\n\r\n") >= 0) break;
                }
                String r = req.toString();
                String path = "/";
                int sp1 = r.indexOf(' ');
                int sp2 = sp1 >= 0 ? r.indexOf(' ', sp1 + 1) : -1;
                if (sp1 >= 0 && sp2 > sp1) path = r.substring(sp1 + 1, sp2);
                hits1310.computeIfAbsent(path, k -> new AtomicInteger()).incrementAndGet();
                OutputStream out = sock.getOutputStream();
                if (path.equals("/always500")) {
                  out.write("HTTP/1.1 500 Internal Server Error\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                } else if (path.equals("/slow")) {
                  out.write("HTTP/1.1 200 OK\r\nContent-Length: 100000\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                  byte[] chunk = repeat('A', 64).getBytes(StandardCharsets.ISO_8859_1);
                  for (int i = 0; i < 100; i++) {
                    out.write(chunk);
                    out.flush();
                    Thread.sleep(60L);
                  }
                } else if (path.equals("/ok")) {
                  String body1310 = "APK-1310-OK";
                  out.write(("HTTP/1.1 200 OK\r\nContent-Length: " + body1310.length()
                      + "\r\nConnection: close\r\n\r\n" + body1310).getBytes(StandardCharsets.ISO_8859_1));
                } else {
                  out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                }
                out.flush();
              } catch (Exception ignored) {
              } finally {
                try {
                  sock.close();
                } catch (IOException ignored) {
                }
              }
            });
            handler.setDaemon(true);
            handler.start();
          } catch (IOException e) {
            return;
          }
        }
      });
      server.setDaemon(true);
      server.start();
      java.util.function.Function<String, Integer> hitOf =
          p -> {
            AtomicInteger a = hits1310.get(p);
            return a == null ? 0 : a.get();
          };

      // D1. spent budget before the first try: no connection is opened.
      File dstExpired = new File(dirV1310, "PadFont-1.3.10-expired.apk");
      AppUpdater.DownloadResult expiredRes =
          AppUpdater.downloadWithRetries(
              base + "/ok", dstExpired, 3, allowLocal, 2000, 2000, ms -> {
              }, null, null, System.nanoTime() - 1L);
      check(!expiredRes.ok && expiredRes.attempts == 0 && "download timeout".equals(expiredRes.error)
              && hitOf.apply("/ok") == 0 && !dstExpired.exists()
              && !new File(dstExpired.getAbsolutePath() + ".part").exists(),
          "v1.3.10: a spent 3-minute download budget stops before the first try with no connection or .part");

      // D2. a retry pause that would cross the deadline is skipped (no retry listener, no 2nd try).
      File dstPause = new File(dirV1310, "PadFont-1.3.10-pause.apk");
      List<String> pauseEvents = new ArrayList<>();
      AppUpdater.DownloadResult pauseRes =
          AppUpdater.downloadWithRetries(
              base + "/always500", dstPause, 3, allowLocal, 2000, 2000, ms -> {
              }, null, (r1, t1) -> pauseEvents.add(r1 + "/" + t1),
              System.nanoTime() + 200_000_000L);
      check(!pauseRes.ok && pauseRes.attempts == 1 && "HTTP 500".equals(pauseRes.error)
              && pauseEvents.isEmpty() && hitOf.apply("/always500") == 1
              && !new File(dstPause.getAbsolutePath() + ".part").exists(),
          "v1.3.10: a retry pause (800 ms) that would cross the deadline is not taken — 1 try, HTTP 500 kept, no .part");

      // D3. the body loop stops with download timeout once the budget is spent mid-download.
      File dstSlow = new File(dirV1310, "PadFont-1.3.10-slow.apk");
      long slowStart = System.nanoTime();
      AppUpdater.DownloadResult slowRes =
          AppUpdater.downloadWithRetries(
              base + "/slow", dstSlow, 3, allowLocal, 2000, 2000, ms -> {
              }, null, null, System.nanoTime() + 300_000_000L);
      long slowMs = (System.nanoTime() - slowStart) / 1_000_000L;
      check(!slowRes.ok && slowRes.attempts == 1 && "download timeout".equals(slowRes.error)
              && slowMs < 3000L && !dstSlow.exists()
              && !new File(dstSlow.getAbsolutePath() + ".part").exists(),
          "v1.3.10: a slow body stops with download timeout at the next chunk after the budget (" + slowMs + " ms, no .part)");

      // D4. the 10-arg core with a generous deadline is the same download as before.
      File dstOk = new File(dirV1310, "PadFont-1.3.10-ok.apk");
      AppUpdater.DownloadResult okRes =
          AppUpdater.downloadWithRetries(
              base + "/ok", dstOk, 3, allowLocal, 2000, 2000, ms -> {
              }, null, null, AppUpdater.downloadDeadline(System.nanoTime()));
      check(okRes.ok && "APK-1310-OK".equals(readText(dstOk))
              && !new File(dstOk.getAbsolutePath() + ".part").exists(),
          "v1.3.10: a successful download under the real 3-minute deadline writes the APK on the first try");
    }
    File[] kids1310 = dirV1310.listFiles();
    if (kids1310 != null) for (File k : kids1310) k.delete();
    dirV1310.delete();

    // ---- v1.3.10 E. source contracts + 6-language strings ----
    String updaterV1310 = read("src/dev/warage/padfont/AppUpdater.java");
    String historyV1310 = read("src/dev/warage/padfont/UpdateHistory.java");
    check(updaterV1310.contains("public static final int DOWNLOAD_TOTAL_MS = 180_000;")
            && updaterV1310.contains("public static long downloadDeadline(long startNanos)")
            && updaterV1310.contains("startNanos > Long.MAX_VALUE - add ? Long.MAX_VALUE : startNanos + add;")
            && updaterV1310.contains("if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {")
            && updaterV1310.contains("UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()) <= pause")
            && updaterV1310.contains("int hopConnect = UpdateCheck.hopTimeout(connectTimeoutMs, deadlineNanos, System.nanoTime());")
            && updaterV1310.contains("if (hopConnect <= 0 || hopRead <= 0) throw new IOException(\"download timeout\");")
            && updaterV1310.contains("if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {\n            throw new IOException(\"download timeout\");\n          }"),
        "v1.3.10 AppUpdater: 3-minute download budget, saturated deadline, hop-timeout cap, retry-pause and body budget checks are wired");
    check(historyV1310.contains("public static String maskTokens(String raw)")
            && historyV1310.contains("static boolean sensitiveParamName(String name)")
            && historyV1310.contains("return Diagnostics.clip(maskTokens(Diagnostics.clean(bounded)), MAX_ERROR_CHARS);")
            && historyV1310.contains("public static String timeoutBudgetLabel()")
            && historyV1310.contains("Lang.f(\"update_reason_timeout_budget\", UpdateCheck.TOTAL_MS / 1000)")
            && historyV1310.contains("public static String filterStateLine(String filter, List<Record> records)")
            && historyV1310.contains("public static String diagShareSubject(String version)")
            && historyV1310.contains("public static String diagShareBody(")
            && historyV1310.contains("Lang.t(\"update_diag_summary\")"),
        "v1.3.10 UpdateHistory: maskTokens, the budget timeout label, filter state line and the share template exist");
    String mainV1310 = read("src/dev/warage/padfont/MainActivity.java");
    check(mainV1310.contains("UpdateHistory.diagShareBody(version, report, currentFilter, checkHist, dlHist)")
            && mainV1310.contains("send.putExtra(Intent.EXTRA_SUBJECT, UpdateHistory.diagShareSubject(version));")
            && mainV1310.contains("send.putExtra(Intent.EXTRA_TEXT, report);")
            && mainV1310.contains("UpdateHistory.shareFallbackMessage(copied)")
            && mainV1310.contains("private void buildPrefsBackupSection(LinearLayout page)")
            && mainV1310.contains("buildPrefsBackupSection(page);"),
        "v1.3.10 MainActivity: [진단 공유] uses the subject/body template and Settings renders the screen-state backup card");
    for (String key : new String[] {"update_reason_timeout_budget", "update_diag_subject", "update_diag_header",
        "update_diag_summary", "update_filter_state", "share_no_app_copied", "share_unavailable_failed",
        "settings_backup_title", "settings_backup_caption", "settings_backup_copy_btn", "settings_backup_restore_btn",
        "settings_backup_copied_toast", "settings_backup_restore_title", "settings_backup_restore_hint",
        "settings_backup_restore_positive", "settings_backup_restore_negative", "settings_backup_restored_toast",
        "settings_backup_restored_ignored_toast", "settings_backup_invalid_toast", "settings_backup_empty_toast"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key) && !Lang.t("en", key).equals(key)
              && !Lang.t("zh", key).equals(key) && !Lang.t("ja", key).equals(key)
              && !Lang.t("ru", key).equals(key) && !Lang.t("th", key).equals(key),
          "v1.3.10: Lang has the 6-language string " + key);
    }
    check(("PadFont v1.3.10 업데이트 진단 · 필터 선택: 성공 2 · 확인 요약: 성공 2 · 실패 1 · 시간 초과 (16초 예산) ×1\n"
                + "확인 실패 분류: HTTP 403 0 · HTTP 5xx 0 · 시간 초과 1 · 오프라인 0 · TLS 0 · 그 밖의 실패 0")
            .equals(shareBody.substring(0, shareBody.indexOf("\n\n"))),
        "v1.3.10 · v1.3.20: the exact Korean share header matches the brief's 필터 선택 · 확인 요약 wording plus the check failure-class line");

    // ==================================================================== v1.3.11
    // ---- v1.3.11 A. UpdateProgress: percent · decimal size · format ----
    check(!UpdateProgress.isDeterminate(0L) && !UpdateProgress.isDeterminate(-1L)
            && UpdateProgress.isDeterminate(1L),
        "v1.3.11: UpdateProgress.isDeterminate is true only for a positive Content-Length");
    check(UpdateProgress.percent(0L, 100L) == 0 && UpdateProgress.percent(50L, 100L) == 50
            && UpdateProgress.percent(99L, 100L) == 99 && UpdateProgress.percent(100L, 100L) == 100
            && UpdateProgress.percent(150L, 100L) == 100 && UpdateProgress.percent(-5L, 100L) == 0
            && UpdateProgress.percent(5L, 0L) == -1 && UpdateProgress.percent(5L, -1L) == -1,
        "v1.3.11: UpdateProgress.percent clamps to 0..100 and returns -1 for an unknown total");
    check(UpdateProgress.percent(Long.MAX_VALUE / 2L, Long.MAX_VALUE) >= 49
            && UpdateProgress.percent(Long.MAX_VALUE / 2L, Long.MAX_VALUE) <= 50
            && UpdateProgress.percent(Long.MAX_VALUE, Long.MAX_VALUE) == 100
            && UpdateProgress.percent(Long.MAX_VALUE - 1L, Long.MAX_VALUE) == 99,
        "v1.3.11: UpdateProgress.percent is overflow-safe for very large byte counts");
    check("".equals(UpdateProgress.size(-1L)) && "0 B".equals(UpdateProgress.size(0L))
            && "999 B".equals(UpdateProgress.size(999L)) && "1 KB".equals(UpdateProgress.size(1000L))
            && "273 KB".equals(UpdateProgress.size(273_400L))
            && "606 KB".equals(UpdateProgress.size(606_260L))
            && "999 KB".equals(UpdateProgress.size(999_499L))
            && "999.50 KB".equals(UpdateProgress.size(999_500L))
            && "1.00 MB".equals(UpdateProgress.size(999_999L))
            && "1.39 MB".equals(UpdateProgress.size(1_394_842L))
            && "1.50 GB".equals(UpdateProgress.size(1_500_000_000L))
            && "2.00 TB".equals(UpdateProgress.size(2_000_000_000_000L)),
        "v1.3.11: UpdateProgress.size uses decimal KB/MB/GB/TB only (no KiB/MiB, no 1000 KB)");
    check("45% · 273 KB / 606 KB".equals(UpdateProgress.format(273_000L, 606_260L))
            && "100% · 606 KB / 606 KB".equals(UpdateProgress.format(700_000L, 606_260L))
            && "0% · 0 B / 606 KB".equals(UpdateProgress.format(-10L, 606_260L))
            && "".equals(UpdateProgress.format(100L, -1L)) && "".equals(UpdateProgress.format(0L, 0L)),
        "v1.3.11: UpdateProgress.format shows '45% · 273 KB / 606 KB', clamps over-total and hides without a total");
    check(!UpdateProgress.format(273_000L, 606_260L).contains("KiB")
            && !UpdateProgress.format(273_000L, 606_260L).contains("MiB"),
        "v1.3.11: the progress text never contains binary units");

    // ---- v1.3.11 B. progress throttle rules ----
    check(AppUpdater.shouldNotifyProgress(false, 0L, 0L, 1000L),
        "v1.3.11: the first progress call is always posted");
    check(!AppUpdater.shouldNotifyProgress(true, 0L, 65_535L, 606_260L),
        "v1.3.11: a step smaller than 64 KB is not posted");
    check(AppUpdater.shouldNotifyProgress(true, 0L, 65_536L, 606_260L),
        "v1.3.11: 64 KB with a changed whole percent is posted");
    check(!AppUpdater.shouldNotifyProgress(true, 0L, 65_536L, 100_000_000L),
        "v1.3.11: 64 KB with the same whole percent is not posted");
    check(AppUpdater.shouldNotifyProgress(true, 606_250L, 606_260L, 606_260L),
        "v1.3.11: the final byte is always posted so 100% is never skipped");
    check(AppUpdater.shouldNotifyProgress(true, 100L, 65_636L, -1L)
            && !AppUpdater.shouldNotifyProgress(true, 100L, 65_635L, -1L),
        "v1.3.11: with an unknown total a 64 KB step is posted regardless of percent");
    check(AppUpdater.shouldNotifyProgress(true, 0L, 65_536L, 10L),
        "v1.3.11: a done value past the total is posted (final byte rule)");

    // ---- v1.3.11 C. real local server: progress events (known total, unknown total, retry reset, small, listener exception) ----
    final File dirV1311 = new File(System.getProperty("java.io.tmpdir"), "padfont-v1311-" + System.nanoTime());
    check(dirV1311.mkdirs() || dirV1311.isDirectory(), "v1.3.11 temp dir");
    final Map<String, AtomicInteger> hits1311 = new ConcurrentHashMap<>();
    try (ServerSocket ss = new ServerSocket(0)) {
      final int port = ss.getLocalPort();
      final String base = "http://127.0.0.1:" + port;
      final java.util.function.Predicate<String> allowLocal =
          u -> AppUpdater.isAllowedCheckUrl(u) || u.startsWith("http://127.0.0.1:");
      Thread server = new Thread(() -> {
        while (true) {
          try {
            final Socket sock = ss.accept();
            Thread handler = new Thread(() -> {
              try {
                InputStream in = sock.getInputStream();
                byte[] buf = new byte[2048];
                int n;
                StringBuilder req = new StringBuilder();
                while ((n = in.read(buf)) != -1) {
                  req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
                  if (req.indexOf("\r\n\r\n") >= 0) break;
                }
                String r = req.toString();
                String path = "/";
                int sp1 = r.indexOf(' ');
                int sp2 = sp1 >= 0 ? r.indexOf(' ', sp1 + 1) : -1;
                if (sp1 >= 0 && sp2 > sp1) path = r.substring(sp1 + 1, sp2);
                int hit = hits1311.computeIfAbsent(path, k -> new AtomicInteger()).incrementAndGet();
                OutputStream out = sock.getOutputStream();
                if (path.equals("/known")) {
                  out.write("HTTP/1.1 200 OK\r\nContent-Length: 400000\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                  byte[] chunk = repeat('A', 65536).getBytes(StandardCharsets.ISO_8859_1);
                  for (int sent = 0; sent < 400000; sent += chunk.length) {
                    out.write(chunk, 0, Math.min(chunk.length, 400000 - sent));
                  }
                } else if (path.equals("/unknown")) {
                  // No Content-Length: the client reads until the server closes the connection.
                  out.write("HTTP/1.1 200 OK\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                  byte[] chunk = repeat('B', 65536).getBytes(StandardCharsets.ISO_8859_1);
                  for (int sent = 0; sent < 150000; sent += chunk.length) {
                    out.write(chunk, 0, Math.min(chunk.length, 150000 - sent));
                  }
                } else if (path.equals("/small")) {
                  byte[] payload1311 = repeat('C', 1000).getBytes(StandardCharsets.ISO_8859_1);
                  out.write(("HTTP/1.1 200 OK\r\nContent-Length: " + payload1311.length
                      + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
                  out.write(payload1311);
                } else if (path.equals("/flaky")) {
                  if (hit == 1) {
                    out.write("HTTP/1.1 503 Service Unavailable\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                        .getBytes(StandardCharsets.ISO_8859_1));
                  } else {
                    out.write("HTTP/1.1 200 OK\r\nContent-Length: 200000\r\nConnection: close\r\n\r\n"
                        .getBytes(StandardCharsets.ISO_8859_1));
                    byte[] chunk = repeat('D', 65536).getBytes(StandardCharsets.ISO_8859_1);
                    for (int sent = 0; sent < 200000; sent += chunk.length) {
                      out.write(chunk, 0, Math.min(chunk.length, 200000 - sent));
                    }
                  }
                } else if (path.equals("/throws")) {
                  byte[] payload1311B = repeat('E', 5000).getBytes(StandardCharsets.ISO_8859_1);
                  out.write(("HTTP/1.1 200 OK\r\nContent-Length: " + payload1311B.length
                      + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
                  out.write(payload1311B);
                } else {
                  out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                      .getBytes(StandardCharsets.ISO_8859_1));
                }
                out.flush();
              } catch (Exception ignored) {
              } finally {
                try {
                  sock.close();
                } catch (IOException ignored) {
                }
              }
            });
            handler.setDaemon(true);
            handler.start();
          } catch (IOException e) {
            return;
          }
        }
      });
      server.setDaemon(true);
      server.start();

      // C1. known Content-Length: (0,total) first, throttled steps, final (total,total).
      final List<String> evKnown = new ArrayList<>();
      File dstKnown = new File(dirV1311, "PadFont-1.3.11-known.apk");
      AppUpdater.DownloadResult knownRes =
          AppUpdater.downloadWithRetries(
              base + "/known", dstKnown, 3, allowLocal, 2000, 2000, ms -> {
              }, null, null, AppUpdater.downloadDeadline(System.nanoTime()),
              (done, total) -> evKnown.add(done + "/" + total));
      boolean knownMonotonic = true;
      long prevDone = -1L;
      for (int i = 0; i < evKnown.size(); i++) {
        String[] parts = evKnown.get(i).split("/");
        long d = Long.parseLong(parts[0]);
        long t = Long.parseLong(parts[1]);
        if (t != 400000L || d <= prevDone) knownMonotonic = false;
        if (i > 0 && i < evKnown.size() - 1) {
          long p = Long.parseLong(evKnown.get(i - 1).split("/")[0]);
          if (d - p < AppUpdater.PROGRESS_MIN_STEP_BYTES) knownMonotonic = false;
        }
        prevDone = d;
      }
      check(knownRes.ok && knownRes.bytes == 400000L && dstKnown.length() == 400000L
              && evKnown.size() >= 3 && evKnown.size() <= 15
              && "0/400000".equals(evKnown.get(0))
              && "400000/400000".equals(evKnown.get(evKnown.size() - 1))
              && knownMonotonic,
          "v1.3.11: a download with Content-Length reports (0,total) … throttled >=64 KB / percent steps … (total,total) (" + evKnown.size() + " events)");

      // C2. unknown Content-Length: total stays -1 (bytes only), final byte is reported.
      final List<String> evUnknown = new ArrayList<>();
      File dstUnknown = new File(dirV1311, "PadFont-1.3.11-unknown.apk");
      AppUpdater.DownloadResult unknownRes =
          AppUpdater.downloadWithRetries(
              base + "/unknown", dstUnknown, 3, allowLocal, 2000, 2000, ms -> {
              }, null, null, AppUpdater.downloadDeadline(System.nanoTime()),
              (done, total) -> evUnknown.add(done + "/" + total));
      boolean unknownOk = !evUnknown.isEmpty() && "0/-1".equals(evUnknown.get(0))
          && "150000/-1".equals(evUnknown.get(evUnknown.size() - 1));
      long prevUnknown = -1L;
      for (int i = 0; i < evUnknown.size(); i++) {
        String[] parts = evUnknown.get(i).split("/");
        long d = Long.parseLong(parts[0]);
        if (!"-1".equals(parts[1]) || d <= prevUnknown) unknownOk = false;
        prevUnknown = d;
      }
      check(unknownRes.ok && unknownRes.bytes == 150000L && dstUnknown.length() == 150000L && unknownOk,
          "v1.3.11: without Content-Length every event carries total -1 (bytes only) and the final byte is reported ("
              + evUnknown.size() + " events)");

      // C3. a small file (below one 64 KB step) still reports its final byte.
      final List<String> evSmall = new ArrayList<>();
      File dstSmall = new File(dirV1311, "PadFont-1.3.11-small.apk");
      AppUpdater.DownloadResult smallRes =
          AppUpdater.downloadWithRetries(
              base + "/small", dstSmall, 3, allowLocal, 2000, 2000, ms -> {
              }, null, null, AppUpdater.downloadDeadline(System.nanoTime()),
              (done, total) -> evSmall.add(done + "/" + total));
      check(smallRes.ok && smallRes.bytes == 1000L && evSmall.size() == 2
              && "0/1000".equals(evSmall.get(0)) && "1000/1000".equals(evSmall.get(1)),
          "v1.3.11: a 1000-byte file reports exactly (0,1000) then the final (1000,1000)");

      // C4. a failed try resets progress to (0,-1) after the retry notice; the new try starts at (0,total).
      final List<String> evFlaky = new ArrayList<>();
      File dstFlaky = new File(dirV1311, "PadFont-1.3.11-flaky.apk");
      AppUpdater.DownloadResult flakyRes =
          AppUpdater.downloadWithRetries(
              base + "/flaky", dstFlaky, 3, allowLocal, 2000, 2000, ms -> {
              }, null, (r1, t1) -> evFlaky.add("r:" + r1 + "/" + t1),
              AppUpdater.downloadDeadline(System.nanoTime()),
              (done, total) -> evFlaky.add("p:" + done + "/" + total));
      int iRetry = evFlaky.indexOf("r:1/2");
      int iReset = evFlaky.indexOf("p:0/-1");
      int iSecond = evFlaky.indexOf("p:0/200000");
      check(flakyRes.ok && flakyRes.attempts == 2 && flakyRes.bytes == 200000L
              && iRetry >= 0 && iReset > iRetry && iSecond > iReset
              && ("p:200000/200000".equals(evFlaky.get(evFlaky.size() - 1))),
          "v1.3.11: a retry resets progress to (0,-1) after '다시 시도 1/2' and the next try restarts at (0,total)");

      // C5. a listener that throws must never fail the download.
      File dstThrows = new File(dirV1311, "PadFont-1.3.11-throws.apk");
      AppUpdater.DownloadResult throwsRes =
          AppUpdater.downloadWithRetries(
              base + "/throws", dstThrows, 3, allowLocal, 2000, 2000, ms -> {
              }, null, null, AppUpdater.downloadDeadline(System.nanoTime()),
              (done, total) -> {
                throw new IllegalStateException("listener boom");
              });
      check(throwsRes.ok && throwsRes.bytes == 5000L && dstThrows.length() == 5000L,
          "v1.3.11: a progress listener throwing RuntimeException does not fail the download");

      // C6. the public 4-argument downloadToFile exists (production wiring point).
      boolean publicProgressOverload = false;
      try {
        publicProgressOverload =
            AppUpdater.class.getDeclaredMethod(
                    "downloadToFile", String.class, File.class, AppUpdater.RetryListener.class,
                    AppUpdater.ProgressListener.class)
                != null;
      } catch (NoSuchMethodException ignored) {
      }
      check(publicProgressOverload,
          "v1.3.11: downloadToFile(url, dst, retryListener, progressListener) public overload exists");
    }
    File[] kids1311 = dirV1311.listFiles();
    if (kids1311 != null) for (File k : kids1311) k.delete();
    dirV1311.delete();

    // ---- v1.3.11 D. UpdateHistory filter stats / collapse / last download / extended diagnostics ----
    long tBase = 1_800_000_000_000L;
    UpdateHistory.Record ok400 = new UpdateHistory.Record(true, tBase - 4000L, "", 400L);
    UpdateHistory.Record fail2000 =
        new UpdateHistory.Record(false, tBase - 3000L, "HTTP 503", 2000L);
    UpdateHistory.Record ok800 = new UpdateHistory.Record(true, tBase - 2000L, "", 800L);
    UpdateHistory.Record ok0 = new UpdateHistory.Record(true, tBase - 1000L, "", 0L);
    UpdateHistory.Record fail1600 =
        new UpdateHistory.Record(false, tBase, "timed out", 1600L);
    List<UpdateHistory.Record> recs1311 =
        Arrays.asList(ok400, fail2000, ok800, ok0, fail1600);
    check("성공률 60% · 평균 1,200 ms".equals(UpdateHistory.filterStatsLine("all", recs1311))
            && "성공률 100% · 평균 600 ms".equals(UpdateHistory.filterStatsLine("success", recs1311))
            && "성공률 0% · 평균 1,800 ms".equals(UpdateHistory.filterStatsLine("failure", recs1311))
            && "성공률 60% · 평균 1,200 ms".equals(UpdateHistory.filterStatsLine("bogus", recs1311)),
        "v1.3.11: filterStatsLine gives 성공률·평균 ms per selected filter (전체/성공/실패, unknown = 전체)");
    check("".equals(UpdateHistory.filterStatsLine("all", null))
            && "".equals(UpdateHistory.filterStatsLine("all", new ArrayList<>()))
            && "".equals(UpdateHistory.filterStatsLine("success", Arrays.asList(fail2000, null)))
            && "성공률 50%".equals(
                UpdateHistory.filterStatsLine(
                    "all",
                    Arrays.asList(
                        new UpdateHistory.Record(true, tBase, "", 0L),
                        new UpdateHistory.Record(false, tBase, "offline", 0L)))),
        "v1.3.11: filterStatsLine is empty for no matching records and keeps the rate only without elapsed ms");
    List<UpdateHistory.Record> many1311 = new ArrayList<>();
    for (int i = 0; i < 10; i++) many1311.add(new UpdateHistory.Record(true, tBase - i, "", 100L));
    many1311.add(new UpdateHistory.Record(false, tBase - 19, "HTTP 503", 100L));
    check("성공률 100% · 평균 100 ms".equals(UpdateHistory.filterStatsLine("all", many1311)),
        "v1.3.11 · v1.3.19: filterStatsLine counts at most MAX_RECORDS (10) records");

    List<UpdateHistory.Record> six1311 = new ArrayList<>(recs1311);
    six1311.add(new UpdateHistory.Record(true, tBase - 5000L, "", 100L));
    check(UpdateHistory.collapsible(six1311) && !UpdateHistory.collapsible(recs1311)
            && !UpdateHistory.collapsible(recs1311.subList(1, 3))
            && !UpdateHistory.collapsible(recs1311.subList(0, 3))
            && !UpdateHistory.collapsible(null) && !UpdateHistory.collapsible(Arrays.asList((UpdateHistory.Record) null, null)),
        "v1.3.11 · v1.3.21: collapsible is true only for 6+ valid records (five or fewer always show in full)");
    check(UpdateHistory.visibleRecords(six1311, false).size() == 5
            && UpdateHistory.visibleRecords(six1311, false).get(0) == ok400
            && UpdateHistory.visibleRecords(recs1311, true).size() == 5
            && UpdateHistory.visibleRecords(six1311, true).size() == 6
            && UpdateHistory.visibleRecords(null, true).isEmpty(),
        "v1.3.11 · v1.3.21: visibleRecords keeps the newest 5 collapsed and every record (up to 10) expanded");
    check("자세히 보기".equals(UpdateHistory.toggleLabel(false))
            && "접기".equals(UpdateHistory.toggleLabel(true))
            && "확인 기록 5건 자세히 보기".equals(UpdateHistory.toggleA11y(recs1311, false))
            && "확인 기록 5건 접기".equals(UpdateHistory.toggleA11y(recs1311, true)),
        "v1.3.11 · v1.3.21: toggleLabel/toggleA11y name the fold toggle (확인 기록 5건 자세히 보기 / 접기)");
    check("접힘 · 5건 표시".equals(UpdateHistory.collapseStateLine("all", six1311, false))
            && "펼침 · 6건 표시".equals(UpdateHistory.collapseStateLine("all", six1311, true))
            && "전체 표시 · 5건".equals(UpdateHistory.collapseStateLine("all", recs1311, false))
            && "전체 표시 · 2건".equals(UpdateHistory.collapseStateLine("all", recs1311.subList(0, 2), false))
            && "전체 표시 · 3건".equals(UpdateHistory.collapseStateLine("success", recs1311, false))
            && "전체 표시 · 2건".equals(UpdateHistory.collapseStateLine("failure", recs1311, true))
            && "".equals(UpdateHistory.collapseStateLine("all", new ArrayList<>(), false))
            && "펼침 · 6건 표시".equals(UpdateHistory.collapseStateLine("bogus", six1311, true)),
        "v1.3.11 · v1.3.21: collapseStateLine reports 접힘·펼침·전체 표시 with the shown count for the selected filter");

    check("성공 · 12-29 21:40 · PadFont-1.3.11.apk".equals(
                UpdateHistory.lastDownloadLine("ok", "PadFont-1.3.11.apk", "", "12-29 21:40"))
            && "성공 · 12-29 21:40 · ?".equals(UpdateHistory.lastDownloadLine(" OK ", "", "", "12-29 21:40"))
            && "성공 · 12-29 21:40 · ghp_***".equals(
                UpdateHistory.lastDownloadLine("ok", "ghp_1234567890ab", "", "12-29 21:40"))
            && "성공 · 12-29 21:40 · PadFont-1.3.11.apk".equals(
                UpdateHistory.lastDownloadLine(
                    "ok", "PadFont-\u001b[31m1.3.11.apk", "", "12-29 21:40")),
        "v1.3.11: lastDownloadLine formats ok results, cleans escapes and masks tokens in the file name");
    check("취소 · 12-29 21:40".equals(UpdateHistory.lastDownloadLine("canceled", "x.apk", "", "12-29 21:40"))
            && "실패 · 12-29 21:40 · 저장 공간 부족".equals(
                UpdateHistory.lastDownloadLine("space", "", "ENOSPC", "12-29 21:40"))
            && "실패 · 12-29 21:40 · HTTP 503 (HTTP 5xx)".equals(
                UpdateHistory.lastDownloadLine("failed", "", "HTTP 503", "12-29 21:40"))
            && "실패 · 12-29 21:40 · 시간 초과 (16초 예산)".equals(
                UpdateHistory.lastDownloadLine("failed", "", "timed out", "12-29 21:40"))
            && "실패 · 12-29 21:40 · HTTP 401".equals(
                UpdateHistory.lastDownloadLine(
                    "failed", "", "HTTP 401 Authorization: Bearer ghp_1234567890ab", "12-29 21:40"))
            && "실패 · 12-29 21:40 · Authorization: Bearer ***".equals(
                UpdateHistory.lastDownloadLine(
                    "failed", "", "Authorization: Bearer ghp_1234567890ab", "12-29 21:40"))
            && "Authorization: Bearer ***".equals(
                UpdateHistory.maskTokens("Authorization: Bearer ghp_1234567890ab"))
            && "Authorization: Bearer ***".equals(
                UpdateHistory.maskTokens("Authorization: Bearer ghp_***"))
            && "Authorization: Bearer ***".equals(
                UpdateHistory.maskTokens(UpdateHistory.maskTokens("Authorization: Bearer ghp_1234567890ab")))
            && "실패 · 12-29 21:40 · 알 수 없는 오류".equals(
                UpdateHistory.lastDownloadLine("sha", "", "", "12-29 21:40"))
            && "실패 · 12-29 21:40 · 알 수 없는 오류".equals(
                UpdateHistory.lastDownloadLine("failed", "", null, "12-29 21:40")),
        "v1.3.11: lastDownloadLine formats canceled/space/failed/sha outcomes and classifies+masks the reason (a GitHub token inside an Authorization header masks to one Bearer ***)");
    check("".equals(UpdateHistory.lastDownloadLine("bogus", "a.apk", "HTTP 503", "12-29 21:40"))
            && "".equals(UpdateHistory.lastDownloadLine("ok", "a.apk", "", ""))
            && "".equals(UpdateHistory.lastDownloadLine(null, null, null, null))
            && "실패 · 12-29 21:40 · HTTP 503 (HTTP 5xx)".equals(
                UpdateHistory.lastDownloadLine("failed", "", "HTTP 503", " 12-29 21:40 \u001b[31m")),
        "v1.3.11: lastDownloadLine returns '' for unknown result codes or an empty time and cleans the time");

    List<String> histLines1311 = new ArrayList<>();
    histLines1311.add("성공 · 12-29 21:45 · 300 ms");
    histLines1311.add("실패 · 12-29 21:44 · 2,500 ms — 시간 초과 (16초 예산)");
    String diag1311 =
        UpdateHistory.diagnostics(
            "v1.3.11",
            "12-29 21:45 · 성공 · 300 ms",
            "v1.3.11 · 최신",
            "606 KB",
            "PadFont-1.3.11.apk",
            "408e290b…fd239d",
            histLines1311,
            "성공률 60% · 평균 1,200 ms",
            "접힘 · 1건 표시",
            "성공 · 12-29 21:40 · PadFont-1.3.11.apk");
    int pPending = diag1311.indexOf("받아 둔 업데이트: PadFont-1.3.11.apk");
    int pLastDl = diag1311.indexOf("마지막 다운로드 결과: 성공 · 12-29 21:40 · PadFont-1.3.11.apk");
    int pSigner = diag1311.indexOf("설치 서명 키: 408e290b…fd239d");
    int pStats = diag1311.indexOf("필터 통계: 성공률 60% · 평균 1,200 ms");
    int pCollapse = diag1311.indexOf("접힘 상태: 접힘 · 1건 표시");
    int pHist = diag1311.indexOf("확인 기록 (최근 2건):");
    check(pPending >= 0 && pLastDl > pPending && pSigner > pLastDl && pStats > pSigner
            && pCollapse > pStats && pHist > pCollapse,
        "v1.3.11: the diagnostics report adds 마지막 다운로드 결과 → 설치 서명 키 → 필터 통계 → 접힘 상태 → 확인 기록 in order");
    String diagPlain =
        UpdateHistory.diagnostics(
            "v1.3.11", "12-29 21:45 · 성공 · 300 ms", "v1.3.11 · 최신", "606 KB",
            "PadFont-1.3.11.apk", "408e290b…fd239d", histLines1311);
    check(diagPlain.equals(
            UpdateHistory.diagnostics(
                "v1.3.11", "12-29 21:45 · 성공 · 300 ms", "v1.3.11 · 최신", "606 KB",
                "PadFont-1.3.11.apk", "408e290b…fd239d", histLines1311, "", "", ""))
            && !diagPlain.contains("마지막 다운로드 결과") && !diagPlain.contains("필터 통계")
            && !diagPlain.contains("접힘 상태"),
        "v1.3.11: the 7-argument diagnostics report is unchanged and skips the three new labelled lines");
    StringBuilder bigVal1311 = new StringBuilder();
    for (int i = 0; i < 500; i++) bigVal1311.append("가");
    List<String> bigHist1311 = new ArrayList<>();
    for (int i = 0; i < 5; i++) bigHist1311.add(bigVal1311.toString());
    String longDiag1311 =
        UpdateHistory.diagnostics(
            "v1.3.11", bigVal1311.toString(), bigVal1311.toString(), bigVal1311.toString(),
            bigVal1311.toString(), bigVal1311.toString(), bigHist1311,
            bigVal1311.toString(), bigVal1311.toString(), bigVal1311.toString());
    check(longDiag1311.length() <= UpdateHistory.MAX_REPORT_CHARS
            && longDiag1311.endsWith("…"),
        "v1.3.11: the extended diagnostics report stays capped at MAX_REPORT_CHARS (2000)");

    // ---- v1.3.11 E. source contracts + 6-language strings ----
    String updaterV1311 = read("src/dev/warage/padfont/AppUpdater.java");
    check(updaterV1311.contains("public static final long PROGRESS_MIN_STEP_BYTES = 64L * 1024L;")
            && updaterV1311.contains("interface ProgressListener {")
            && updaterV1311.contains("void onProgress(long bytesRead, long totalBytes);")
            && updaterV1311.contains("static boolean shouldNotifyProgress(")
            && updaterV1311.contains("notifyProgress(progress, 0L, -1L);")
            && updaterV1311.contains("final long progressTotal = declared > 0L ? declared : -1L;")
            && updaterV1311.contains("notifyProgress(progress, 0L, progressTotal);")
            && updaterV1311.contains("shouldNotifyProgress(notified, lastNotifiedDone, total, progressTotal)")
            && updaterV1311.contains("if (lastNotifiedDone != total) {")
            && updaterV1311.contains("String url, File dst, RetryListener listener, ProgressListener progress)"),
        "v1.3.11 AppUpdater: ProgressListener, 64 KB + percent throttle, (0,-1) retry reset, final byte and the 4-arg downloadToFile are wired");
    check(read("src/dev/warage/padfont/UpdateProgress.java").contains("public final class UpdateProgress")
            && read("tests/run-tests.sh").contains("UpdateProgress.java"),
        "v1.3.11: UpdateProgress exists and is compiled by tests/run-tests.sh");
    check(UpdateProgress.format(273_000L, 606_260L).matches("[0-9]{1,3}% · [0-9.]+ (B|KB|MB) / [0-9.]+ (B|KB|MB)"),
        "v1.3.11: the progress format is '<percent>% · <done> / <total>'");
    for (String key : new String[] {"update_history_toggle_a11y", "update_download_progress",
        "update_download_retry_prefix", "update_filter_stats", "update_filter_stats_rate",
        "update_collapse_flat", "update_collapse_open", "update_collapse_closed", "update_last_dl_ok",
        "update_last_dl_canceled", "update_last_dl_space", "update_last_dl_failed",
        "update_diag_last_download", "update_diag_filter_stats", "update_diag_collapse"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key) && !Lang.t("en", key).equals(key)
              && !Lang.t("zh", key).equals(key) && !Lang.t("ja", key).equals(key)
              && !Lang.t("ru", key).equals(key) && !Lang.t("th", key).equals(key),
          "v1.3.11: Lang has the 6-language string " + key);
    }
    check("내려받는 중 45% · 273 KB / 606 KB".equals(
                Lang.format("ko", "update_download_progress", UpdateProgress.format(273_000L, 606_260L)))
            && "다시 시도 1/2 · 내려받는 중 45% · 273 KB / 606 KB".equals(
                Lang.format(
                    "ko", "update_download_retry_prefix", 1, 2,
                    Lang.format("ko", "update_download_progress", UpdateProgress.format(273_000L, 606_260L))))
            && "성공률 67% · 평균 412 ms".equals(Lang.format("ko", "update_filter_stats", 67, "412"))
            && "접힘 · 1건 표시".equals(Lang.format("ko", "update_collapse_closed", 1))
            && "성공 · 12-29 21:40 · PadFont-1.3.11.apk".equals(
                Lang.format("ko", "update_last_dl_ok", "12-29 21:40", "PadFont-1.3.11.apk")),
        "v1.3.11: the Korean strings match the brief (내려받는 중 45% · 273 KB / 606 KB · 다시 시도 1/2 · 성공률 67% · 평균 412 ms)");


    // ==================================================================== v1.3.12
    // ---- v1.3.12 A. horizontal progress bar + cancel model (PadCTS v1.3.14 parity) ----
    check(UpdateProgress.BAR_INDETERMINATE == -1 && UpdateProgress.BAR_HIDDEN == -2
            && UpdateProgress.barState(false, false, 50L, 1000L) == UpdateProgress.BAR_HIDDEN
            && UpdateProgress.barState(true, true, 500L, 1000L) == UpdateProgress.BAR_HIDDEN
            && UpdateProgress.barState(false, true, 0L, -1L) == UpdateProgress.BAR_HIDDEN,
        "v1.3.12 bar: constants are -1 indeterminate / -2 hidden and barState hides on inactive or cancelling");
    check(UpdateProgress.barState(true, false, 0L, -1L) == UpdateProgress.BAR_INDETERMINATE
            && UpdateProgress.barState(true, false, 500L, 0L) == UpdateProgress.BAR_INDETERMINATE
            && UpdateProgress.barState(true, false, 0L, 1000L) == 0
            && UpdateProgress.barState(true, false, 450L, 1000L) == 45
            && UpdateProgress.barState(true, false, 1000L, 1000L) == 100
            && UpdateProgress.barState(true, false, 2000L, 1000L) == 100
            && UpdateProgress.barState(true, false, -5L, 1000L) == 0
            && UpdateProgress.barState(true, false, Long.MAX_VALUE, Long.MAX_VALUE) == 100,
        "v1.3.12 bar: indeterminate while the total is unknown, otherwise 0..100 from UpdateProgress.percent");
    check(UpdateProgress.cancelOutcome(false, true, false) == UpdateProgress.CANCEL_NONE
            && UpdateProgress.cancelOutcome(false, false, true) == UpdateProgress.CANCEL_NONE
            && UpdateProgress.cancelOutcome(true, true, false) == UpdateProgress.CANCEL_TOO_LATE
            && UpdateProgress.cancelOutcome(true, false, true) == UpdateProgress.CANCEL_DONE
            && UpdateProgress.cancelOutcome(true, false, false) == UpdateProgress.CANCEL_NONE,
        "v1.3.12 cancel model: none without a request, CANCEL_TOO_LATE for a request that already succeeded, CANCEL_DONE for an interrupted failure");
    String progressSrc1312 = read("src/dev/warage/padfont/UpdateProgress.java");
    check(!progressSrc1312.contains("import android")
            && progressSrc1312.contains("public static int barState(boolean active, boolean canceling, long done, long total) {")
            && progressSrc1312.contains("public static int cancelOutcome(boolean cancelRequested, boolean ok, boolean interrupted) {")
            && progressSrc1312.contains("if (!active || canceling) return BAR_HIDDEN;")
            && progressSrc1312.contains("return percent(done, total);"),
        "v1.3.12 bar source: UpdateProgress stays pure Java and barState delegates to percent()");

    // ---- v1.3.12 B. legacy Bearer ****** masking normalisation (PadCTS v1.3.14 cross-patch) ----
    check("Authorization: Bearer ***".equals(UpdateHistory.maskTokens("Authorization: Bearer ******"))
            && "Bearer ***".equals(UpdateHistory.maskTokens("Bearer ******"))
            && "Authorization: Bearer ***".equals(
                UpdateHistory.maskTokens(UpdateHistory.maskTokens("Authorization: Bearer ******")))
            && "Authorization: token ***".equals(
                UpdateHistory.maskTokens("Authorization: token ghp_abcdefghijklmnop1234"))
            && "X-Api-Key: ***".equals(UpdateHistory.maskTokens("X-Api-Key: ghp_abcdefghijklmnop1234"))
            && "failed Authorization: Bearer *** (HTTP 401)".equals(
                UpdateHistory.maskTokens("failed Authorization: Bearer ghp_abcdefghijklmnop1234 (HTTP 401)"))
            && "HTTP 403 rate limit".equals(UpdateHistory.maskTokens("HTTP 403 rate limit")),
        "v1.3.12 mask: a legacy six-star run and a ghp_*** tail normalise to one Bearer *** (idempotent)");
    String historySrc1312 = read("src/dev/warage/padfont/UpdateHistory.java");
    check(historySrc1312.contains("(?:[A-Za-z0-9._~+/=-]+\\\\*{3,}|[A-Za-z0-9._~+/=-]{1,}|\\\\*{3,})")
            && historySrc1312.contains("[A-Za-z0-9._~+/=-]{8,}\\\\*{3,}"),
        "v1.3.12 mask source: AUTH_HEADER and BEARER consume a masked tail or a star run as one value");

    // ---- v1.3.12 C. DownloadHistory (last 3 outcomes), pure Java ----
    check(DownloadHistory.MAX_RECORDS == 10 && DownloadHistory.MAX_FILE_CHARS == 80
            && DownloadHistory.MAX_DETAIL_CHARS == 200 && DownloadHistory.MAX_RAW_CHARS == 16384,
        "v1.3.12 dlV1312 history: v1.3.19 keeps the recent 10 records (file 80 · detail 200 · raw 16,384)");
    long t0V1312 = 1_790_003_000_000L;
    String dlV1312 = "";
    dlV1312 = DownloadHistory.append(dlV1312, "failed", t0V1312, "", "HTTP 503 Service Unavailable");
    dlV1312 = DownloadHistory.append(dlV1312, "ok", t0V1312 + 1000L, "PadFont-1.3.12.apk", "");
    dlV1312 = DownloadHistory.append(dlV1312, "canceled", t0V1312 + 2000L, "", "interrupted");
    dlV1312 = DownloadHistory.append(dlV1312, "space", t0V1312 + 3000L, "", "No space left on device");
    List<DownloadHistory.Record> dlRecs = DownloadHistory.parse(dlV1312);
    check(dlRecs.size() == 4 && "space".equals(dlRecs.get(0).result) && dlRecs.get(0).atMs == t0V1312 + 3000L
            && "canceled".equals(dlRecs.get(1).result) && "ok".equals(dlRecs.get(2).result)
            && "PadFont-1.3.12.apk".equals(dlRecs.get(2).file) && "failed".equals(dlRecs.get(3).result)
            && dlV1312.contains("HTTP 503"),
        "v1.3.12 dlV1312 history (v1.3.19 10-record window): append keeps the newest first and all four records now fit");
    check(DownloadHistory.parse(DownloadHistory.append(dlV1312, "bogus", t0V1312 + 9000L, "x", "y")).size() == 4
            && "space".equals(DownloadHistory.parse(DownloadHistory.append(dlV1312, "bogus", t0V1312 + 9000L, "x", "y")).get(0).result)
            && "space".equals(DownloadHistory.parse(DownloadHistory.append(dlV1312, "ok", 0L, "x", "")).get(0).result)
            && "space".equals(DownloadHistory.parse(DownloadHistory.append(dlV1312, "ok", DownloadHistory.MAX_TIME_MS + 1L, "x", "")).get(0).result)
            && "".equals(DownloadHistory.append("", "bogus", t0V1312, "", ""))
            && "".equals(DownloadHistory.append("", "ok", -1L, "", "")),
        "v1.3.12 dlV1312 history: an unknown result code or an out-of-range time is ignored (older records stay)");
    check(DownloadHistory.parse(null).isEmpty()
            && DownloadHistory.parse("  ").isEmpty()
            && DownloadHistory.parse("{\"result\":\"ok\"}").isEmpty()
            && DownloadHistory.parse(repeat('x', DownloadHistory.MAX_RAW_CHARS + 1)).isEmpty()
            && DownloadHistory.parse("[{\"result\":7,\"at\":1}]").isEmpty()
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":\"1\"}]").isEmpty()
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1.5}]").isEmpty()
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1e300}]").isEmpty()
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"file\":{},\"detail\":[]}]").size() == 1,
        "v1.3.12 dlV1312 history: parse refuses a non-array, an over-long value, wrong types and non-integral times");
    check("성공 · 12-29 21:40 · PadFont-1.3.12.apk".equals(
                DownloadHistory.line(new DownloadHistory.Record("ok", t0V1312, "PadFont-1.3.12.apk", ""), "12-29 21:40"))
            && "취소 · 12-29 21:40".equals(
                DownloadHistory.line(new DownloadHistory.Record("canceled", t0V1312, "", "interrupted"), "12-29 21:40"))
            && "실패 · 12-29 21:40 · 저장 공간 부족".equals(
                DownloadHistory.line(new DownloadHistory.Record("space", t0V1312, "", "No space left on device"), "12-29 21:40"))
            && "실패 · 12-29 21:40 · HTTP 503 (HTTP 5xx)".equals(
                DownloadHistory.line(new DownloadHistory.Record("failed", t0V1312, "", "HTTP 503"), "12-29 21:40"))
            && "실패 · 12-29 21:40 · 체크섬 불일치".equals(
                DownloadHistory.line(new DownloadHistory.Record("sha", t0V1312, "", "SHA-256 mismatch"), "12-29 21:40"))
            && "".equals(DownloadHistory.line(null, "12-29 21:40"))
            && "".equals(DownloadHistory.line(new DownloadHistory.Record("ok", t0V1312, "x", ""), "")),
        "v1.3.12 dlV1312 history: line() reuses the v1.3.11 last-download wording for every result code");
    DownloadHistory.Record dirtyRec =
        new DownloadHistory.Record("failed", t0V1312, "\u001b[31mPadFont\n1.3.12.apk", "\u001b[31mbad X-Api-Key: ab\u202e\nsecond");
    String dirtyLine = DownloadHistory.line(dirtyRec, "12-29\u202e 21:40");
    check(!dirtyLine.contains("\u001b") && !dirtyLine.contains("\n") && !dirtyLine.contains("\u202e")
            && !dirtyLine.contains("ab") && dirtyLine.contains("X-Api-Key: ***")
            && noLoneSurrogate(dirtyLine),
        "v1.3.12 dlV1312 history: a dirty file/reason is cleaned, folded to one line, token-masked and never has lone surrogates");
    String worst = "";
    for (int i = 0; i < 3; i++) {
      worst = DownloadHistory.append(worst, "failed", t0V1312 + i, repeat('a', 200), repeat('"', 400));
    }
    List<DownloadHistory.Record> worstParsed = DownloadHistory.parse(worst);
    check(worst.length() <= DownloadHistory.MAX_RAW_CHARS && worstParsed.size() == 3
            && worstParsed.get(0).file.length() == DownloadHistory.MAX_FILE_CHARS
            && worstParsed.get(0).detail.length() == DownloadHistory.MAX_DETAIL_CHARS
            && noLoneSurrogate(worst),
        "v1.3.12 dlV1312 history: 3 worst-case records (escaped quotes, 80-char file) stay inside MAX_RAW_CHARS and round-trip");
    String dlSrc1312 = read("src/dev/warage/padfont/DownloadHistory.java");
    check(!dlSrc1312.contains("import android") && !dlSrc1312.contains("MiB") && !dlSrc1312.contains("KiB")
            && dlSrc1312.contains("public static String append(String raw, String result, long atMs, String file, String detail) {")
            && read("tests/run-tests.sh").contains("src/dev/warage/padfont/DownloadHistory.java"),
        "v1.3.12 dlV1312 history: source is pure Java (no Android imports), has no binary unit literals and is wired into run-tests.sh");

    // ---- v1.3.12 D. diagnostics report with the download history lines ----
    String rep1312 =
        UpdateHistory.diagnostics(
            "v1.3.12",
            "12-29 22:10 · 성공",
            "v1.3.12 · 최신",
            "0.61 MB",
            "PadFont-1.3.12.apk",
            "408e290b…fd239d",
            Arrays.asList("성공 · 12-29 22:10"),
            "성공률 60% · 평균 5,005 ms",
            "접힘 · 1건 표시",
            Arrays.asList(
                DownloadHistory.line(dlRecs.get(0), "12-29 21:40"),
                DownloadHistory.line(dlRecs.get(1), "12-29 21:40"),
                DownloadHistory.line(dlRecs.get(2), "12-29 21:40"),
                "성공 · 12-29 21:40 · 넘치는 기록"));
    int iDlHead = rep1312.indexOf(Lang.f("update_dl_history_title", 4) + ":\n");
    int iPending = rep1312.indexOf(Lang.t("update_diag_pending"));
    int iSigner = rep1312.indexOf(Lang.t("update_diag_signer"));
    int iStat = rep1312.indexOf(Lang.t("update_diag_filter_stats"));
    int iHist = rep1312.indexOf("확인 기록 (최근");
    check(iDlHead > 0 && iPending < iDlHead && iSigner > iDlHead && iStat > iSigner && iHist > iStat,
        "v1.3.12 report: the download history sits under its own heading after 받아 둔 업데이트 and before the signing key");
    String dlBlock = rep1312.substring(iDlHead, iSigner);
    check(countOf(dlBlock, "\u2022 ") == 4
            && dlBlock.contains("\u2022 " + Lang.f("update_last_dl_space", "12-29 21:40"))
            && dlBlock.contains("\u2022 취소 · 12-29 21:40")
            && dlBlock.contains("\u2022 성공 · 12-29 21:40 · PadFont-1.3.12.apk")
            && dlBlock.contains("넘치는 기록"),
        "v1.3.12 report (v1.3.19 10-record window): four download bullets are listed (newest first) — the old 3-line cap is gone");
    String rep1312EmptyList =
        UpdateHistory.diagnostics(
            "v1.3.12", "a", "b", "c", "d", "e", Arrays.asList("f"), "", "",
            new ArrayList<String>());
    String rep1312NullList =
        UpdateHistory.diagnostics(
            "v1.3.12", "a", "b", "c", "d", "e", Arrays.asList("f"), "", "",
            (List<String>) null);
    String rep1312EmptyStr =
        UpdateHistory.diagnostics(
            "v1.3.12", "a", "b", "c", "d", "e", Arrays.asList("f"), "", "", "");
    check(rep1312EmptyList.equals(rep1312EmptyStr) && rep1312NullList.equals(rep1312EmptyStr)
            && !rep1312EmptyStr.contains("다운로드 기록"),
        "v1.3.12 report: an empty or null download list is identical to the 10-argument string report with \"\"");
    String bigDl1312 =
        UpdateHistory.diagnostics(
            "a", "b", "c", "d", "e", "f", null, "", "",
            Arrays.asList(repeat('x', 300), repeat('y', 300), repeat('z', 300)));
    boolean dlLinesClipped1312 = true;
    int dlBullets1312 = 0;
    for (String ln : bigDl1312.split("\n")) {
      if (!ln.startsWith("\u2022 ")) continue;
      dlBullets1312++;
      if (ln.length() > 2 + UpdateHistory.MAX_LINE_CHARS) dlLinesClipped1312 = false;
      if (!ln.endsWith("\u2026")) dlLinesClipped1312 = false;
    }
    check(bigDl1312.length() <= UpdateHistory.MAX_REPORT_CHARS && dlBullets1312 == 3
            && dlLinesClipped1312 && noLoneSurrogate(bigDl1312),
        "v1.3.12 report: long download lines are clipped to 200 chars and the whole report stays within 2,000 ("
            + bigDl1312.length() + " chars, " + dlBullets1312 + " bullets)");

    // ---- v1.3.12 E. source contracts + 6-language strings ----
    check(historySrc1312.contains("static long wholeNumber(Object v) {")
            && historySrc1312.contains("static String jsonString(String s) {")
            && historySrc1312.contains("appendDownloadLines(sb, downloadLines);")
            && historySrc1312.contains("List<String> downloadLines) {"),
        "v1.3.12 UpdateHistory: the 11-arg diagnostics overload adds the download-history block and JSON helpers are package-private");
    for (String key : new String[] {"update_dl_history_title", "update_dl_history_clear_a11y",
        "update_dl_history_clear_title", "update_dl_history_clear_body",
        "update_dl_history_cleared_toast", "update_download_cancel_late"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key) && !Lang.t("en", key).equals(key)
              && !Lang.t("zh", key).equals(key) && !Lang.t("ja", key).equals(key)
              && !Lang.t("ru", key).equals(key) && !Lang.t("th", key).equals(key),
          "v1.3.12: Lang has the 6-language string " + key);
    }
    check("다운로드 기록 (최근 3건)".equals(Lang.format("ko", "update_dl_history_title", 3))
            && "최근 다운로드 기록 3건을 지웁니다. 받아 둔 업데이트는 그대로 남습니다.".equals(
                Lang.format("ko", "update_dl_history_clear_body", 3))
            && "다운로드 기록 3건 비우기".equals(Lang.format("ko", "update_dl_history_clear_a11y", 3))
            && "다운로드 기록을 비웠어요.".equals(Lang.t("ko", "update_dl_history_cleared_toast"))
            && Lang.t("ko", "update_download_cancel_late").startsWith("다운로드가 이미 끝나"),
        "v1.3.12: the Korean strings match the brief (다운로드 기록 (최근 3건) · 기록 비우기 · 늦은 취소 안내)");


    // ==================================================================== v1.3.13
    // ---- v1.3.13 A. monotonic elapsed ms + TalkBack announcement bucket (PadCTS v1.3.15 parity) ----
    check(UpdateProgress.elapsedMs(1_000_000_000L, 1_275_000_000L) == 275L
            && UpdateProgress.elapsedMs(0L, 500_000L) == 1L
            && UpdateProgress.elapsedMs(5L, 5L) == 0L
            && UpdateProgress.elapsedMs(10L, 5L) == 0L
            && UpdateProgress.elapsedMs(-100L, -100L) == 0L,
        "v1.3.13 progress: elapsedMs reads a monotonic nanoTime delta as ms and rounds a sub-ms delta up to 1");
    check(UpdateProgress.elapsedMs(0L, (DownloadHistory.MAX_ELAPSED_MS + 1000L) * 1_000_000L)
                == DownloadHistory.MAX_ELAPSED_MS
            && UpdateProgress.elapsedMs(Long.MAX_VALUE - 10L, Long.MIN_VALUE + 99_999_989L) == 100L,
        "v1.3.13 progress: elapsedMs clamps to MAX_ELAPSED_MS and stays correct across a nanoTime wrap-around");
    check(UpdateProgress.announceBucket(0L, 1_000_000L) == 0
            && UpdateProgress.announceBucket(99_999L, 1_000_000L) == 0
            && UpdateProgress.announceBucket(100_000L, 1_000_000L) == 1
            && UpdateProgress.announceBucket(999_999L, 1_000_000L) == 9
            && UpdateProgress.announceBucket(1_000_000L, 1_000_000L) == 10
            && UpdateProgress.announceBucket(5_000_000L, 1_000_000L) == 10
            && UpdateProgress.announceBucket(-50L, 1_000_000L) == 0,
        "v1.3.13 progress: announceBucket advances every 10% with a known total (0..10, capped at 100%)");
    check(UpdateProgress.announceBucket(0L, -1L) == 0
            && UpdateProgress.announceBucket(999_999L, 0L) == 0
            && UpdateProgress.announceBucket(1_000_000L, -1L) == 1
            && UpdateProgress.announceBucket(1_399_012L, -1L) == 1
            && UpdateProgress.announceBucket(2_500_000L, -1L) == 2
            && UpdateProgress.announceBucket(Long.MAX_VALUE, -1L) == 64
            && UpdateProgress.announceBucket(-10L, -1L) == 0,
        "v1.3.13 progress: announceBucket advances every decimal megabyte without a total (0..64)");
    // A retry zeroes the snapshot (0, -1): the bar drops the failed try's 45% (flows as unknown
    // total) and the first event of the new try starts it at 0% with the 다시 시도 1/2 prefix.
    check(UpdateProgress.barState(true, false, 450L, 1_000L) == 45
            && UpdateProgress.barState(true, false, 0L, -1L) == UpdateProgress.BAR_INDETERMINATE
            && UpdateProgress.barState(true, false, 0L, 614_526L) == 0
            && "0% · 0 B / 615 KB".equals(UpdateProgress.format(0L, 614_526L))
            && "다시 시도 1/2 · 내려받는 중 0% · 0 B / 615 KB".equals(
                Lang.format(
                    "ko",
                    "update_download_retry_prefix",
                    1,
                    2,
                    Lang.format(
                        "ko", "update_download_progress", UpdateProgress.format(0L, 614_526L)))),
        "v1.3.13 retry: a retry zeroes the progress snapshot (no stale 45%) and the next attempt starts at 0% with the 다시 시도 1/2 prefix");
    String progressSrc1313 = read("src/dev/warage/padfont/UpdateProgress.java");
    check(!progressSrc1313.contains("import android")
            && progressSrc1313.contains("public static long elapsedMs(long startNanos, long endNanos) {")
            && progressSrc1313.contains("public static int announceBucket(long done, long total) {")
            && progressSrc1313.contains("long delta = endNanos - startNanos;")
            && progressSrc1313.contains("return Math.min(10, p / 10);"),
        "v1.3.13 progress source: UpdateProgress stays pure Java and exposes elapsedMs/announceBucket");

    // ---- v1.3.13 B. DownloadHistory: elapsed ms stored, parsed, shown in line() ----
    long t0V1313 = 1_790_006_000_000L;
    String dlMs1313 = DownloadHistory.append("", "ok", t0V1313, 275L, "PadFont-1.3.13.apk", "");
    List<DownloadHistory.Record> dlMsRecs1313 = DownloadHistory.parse(dlMs1313);
    check(dlMsRecs1313.size() == 1 && dlMsRecs1313.get(0).elapsedMs == 275L
            && dlMs1313.contains("\"ms\":275")
            && "성공 · 12-29 21:40 · 275 ms · PadFont-1.3.13.apk".equals(
                DownloadHistory.line(dlMsRecs1313.get(0), "12-29 21:40")),
        "v1.3.13 dl history: a record keeps its elapsed ms and line() shows it right after the time");
    check("성공 · 12-29 21:40 · PadFont-1.3.12.apk".equals(
                DownloadHistory.line(
                    new DownloadHistory.Record("ok", t0V1313, "PadFont-1.3.12.apk", ""), "12-29 21:40"))
            && !DownloadHistory.append("", "ok", t0V1313, "PadFont-1.3.13.apk", "").contains("\"ms\""),
        "v1.3.13 dl history: an old record without ms keeps the v1.3.12 line (no elapsed fragment)");
    check(!DownloadHistory.append("", "ok", t0V1313, -5L, "x", "").contains("\"ms\"")
            && !DownloadHistory.append("", "ok", t0V1313, DownloadHistory.MAX_ELAPSED_MS + 1L, "x", "")
                .contains("\"ms\"")
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":1.5}]").get(0).elapsedMs == 0L
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":\"275\"}]").size() == 1
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":\"275\"}]").get(0).elapsedMs == 0L
            && DownloadHistory.parse(
                        "[{\"result\":\"ok\",\"at\":1,\"ms\":"
                            + (DownloadHistory.MAX_ELAPSED_MS + 1L)
                            + "}]")
                    .get(0)
                    .elapsedMs
                == 0L
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":true}]").get(0).elapsedMs == 0L,
        "v1.3.13 dl history: an invalid elapsed value is stored as 0 / omitted and a tampered ms field reads as 0");
    check("275 ms".equals(DownloadHistory.elapsedText(275L))
            && "1,234 ms".equals(DownloadHistory.elapsedText(1234L))
            && "".equals(DownloadHistory.elapsedText(0L))
            && "".equals(DownloadHistory.elapsedText(-1L))
            && "".equals(DownloadHistory.elapsedText(DownloadHistory.MAX_ELAPSED_MS + 1L))
            && DownloadHistory.cleanElapsed(DownloadHistory.MAX_ELAPSED_MS) == DownloadHistory.MAX_ELAPSED_MS,
        "v1.3.13 dl history: elapsedText formats with group separators and rejects 0 / out-of-range values");
    check(DownloadHistory.isFailure(new DownloadHistory.Record("space", t0V1313, "", "x"))
            && DownloadHistory.isFailure(new DownloadHistory.Record("sha", t0V1313, "", "x"))
            && DownloadHistory.isFailure(new DownloadHistory.Record("failed", t0V1313, "", "x"))
            && !DownloadHistory.isFailure(new DownloadHistory.Record("ok", t0V1313, "x", ""))
            && !DownloadHistory.isFailure(new DownloadHistory.Record("canceled", t0V1313, "", "x"))
            && !DownloadHistory.isFailure(null),
        "v1.3.13 dl history: isFailure covers space/sha/failed only, not ok or canceled");
    String worstV1313 = "";
    for (int i = 0; i < 3; i++) {
      worstV1313 =
          DownloadHistory.append(worstV1313, "failed", t0V1313 + i, 600_000L, repeat('f', 200), repeat('"', 400));
    }
    List<DownloadHistory.Record> worstParsed1313 = DownloadHistory.parse(worstV1313);
    check(worstV1313.length() <= DownloadHistory.MAX_RAW_CHARS && worstParsed1313.size() == 3
            && worstParsed1313.get(0).elapsedMs == 600_000L
            && worstParsed1313.get(0).file.length() == DownloadHistory.MAX_FILE_CHARS
            && worstParsed1313.get(0).detail.length() == DownloadHistory.MAX_DETAIL_CHARS
            && noLoneSurrogate(worstV1313),
        "v1.3.13 dl history: 3 worst-case records with elapsed ms stay inside MAX_RAW_CHARS and round-trip");
    String diagMs1313 =
        UpdateHistory.diagnostics(
            "v1.3.13", "12-29 22:45 · 성공 · 300 ms", "v1.3.13 · 최신", "0.61 MB",
            "PadFont-1.3.13.apk", "408e290b…fd239d", Arrays.asList("성공 · 12-29 22:45"), "", "",
            Arrays.asList(
                DownloadHistory.line(dlMsRecs1313.get(0), "12-29 21:40"),
                DownloadHistory.line(
                    new DownloadHistory.Record("failed", t0V1313, 1003L, "", "HTTP 503"),
                    "12-29 21:40")));
    check(diagMs1313.contains("• 성공 · 12-29 21:40 · 275 ms · PadFont-1.3.13.apk")
            && diagMs1313.contains("• 실패 · 12-29 21:40 · 1,003 ms · HTTP 503 (HTTP 5xx)"),
        "v1.3.13 diagnostics: the download-history block carries the monotonic elapsed ms of each record");

    // ---- v1.3.13 C. failed download detail dialog + [다시 다운로드] decision (pure Java) ----
    DownloadHistory.Record spaceRec1313 =
        new DownloadHistory.Record("space", t0V1313, 62L, "", "No space left on device");
    DownloadHistory.Record shaRec1313 =
        new DownloadHistory.Record("sha", t0V1313, 101L, "", "SHA-256 mismatch");
    DownloadHistory.Record http503Rec1313 =
        new DownloadHistory.Record("failed", t0V1313, 1_003L, "", "HTTP 503 Service Unavailable");
    DownloadHistory.Record offlineRec1313 =
        new DownloadHistory.Record("failed", t0V1313, 0L, "", "Unable to resolve host \"api.github.com\"");
    DownloadHistory.Record timeoutRec1313 =
        new DownloadHistory.Record("failed", t0V1313, 15_000L, "", "connect timed out");
    DownloadHistory.Record genericRec1313 =
        new DownloadHistory.Record("failed", t0V1313, 50L, "", "unexpected EOF");
    DownloadHistory.Record http404Rec1313 =
        new DownloadHistory.Record("failed", t0V1313, 50L, "", "HTTP 404 Not Found");
    DownloadHistory.Record http403Rec1313 =
        new DownloadHistory.Record("failed", t0V1313, 50L, "", "HTTP 403 rate limit");
    DownloadHistory.Record http429Rec1313 =
        new DownloadHistory.Record("failed", t0V1313, 50L, "", "HTTP 429 Too Many Requests");
    DownloadHistory.Record blockedRec1313 =
        new DownloadHistory.Record(
            "failed", t0V1313, 0L, "", "blocked redirect to disallowed download url");
    DownloadHistory.Record okRec1313 =
        new DownloadHistory.Record("ok", t0V1313, 275L, "PadFont-1.3.13.apk", "");
    check(DownloadHistory.detailTitle(http503Rec1313)
                .equals(Lang.f("update_dl_detail_title_fail", Lang.t("update_dl_class_http_5xx")))
            && DownloadHistory.detailTitle(http503Rec1313)
                .startsWith(Lang.t("update_dl_detail_title_plain") + " · ")
            // v1.3.14 audit: a space failure is named from its result code even when the raw OS
            // text is unclassified.
            && DownloadHistory.detailTitle(spaceRec1313)
                .equals(Lang.f("update_dl_detail_title_fail", Lang.t("update_dl_reason_space")))
            // v1.3.15 (SmoothOS v0.5.6 · PadCTS v1.3.17 parity): a checksum mismatch has its own
            // label (체크섬 불일치), while a truly unclassified sha failure keeps the plain title.
            && DownloadHistory.detailTitle(shaRec1313)
                .equals(Lang.f("update_dl_detail_title_fail", Lang.t("update_reason_checksum_mismatch")))
            && Lang.t("update_dl_detail_title_plain")
                .equals(DownloadHistory.detailTitle(new DownloadHistory.Record("sha", t0V1313, "", "x"))),
        "v1.3.13/1.3.14/1.3.15/1.3.20 dl detail: detailTitle adds the classified reason (HTTP 5xx class name · space by result code · 체크섬 불일치) and stays plain when unclassified");
    check(Lang.t("update_dl_next_space").equals(DownloadHistory.nextAction(spaceRec1313))
            && Lang.t("update_dl_next_verify").equals(DownloadHistory.nextAction(shaRec1313))
            && Lang.t("update_dl_next_offline").equals(DownloadHistory.nextAction(offlineRec1313))
            && Lang.t("update_dl_next_timeout").equals(DownloadHistory.nextAction(timeoutRec1313))
            && Lang.t("update_dl_next_5xx").equals(DownloadHistory.nextAction(http503Rec1313))
            && Lang.t("update_dl_next_http").equals(DownloadHistory.nextAction(http403Rec1313))
            && Lang.t("update_dl_next_failed").equals(DownloadHistory.nextAction(genericRec1313))
            && "".equals(DownloadHistory.nextAction(okRec1313))
            && "".equals(DownloadHistory.nextAction(null)),
        "v1.3.13 dl detail: nextAction picks the reason-specific step for space/sha/offline/timeout/HTTP and a generic retry step");
    check(DownloadHistory.retryable(shaRec1313)
            && DownloadHistory.retryable(timeoutRec1313)
            && DownloadHistory.retryable(offlineRec1313)
            && DownloadHistory.retryable(http503Rec1313)
            && DownloadHistory.retryable(http429Rec1313)
            && DownloadHistory.retryable(genericRec1313)
            && !DownloadHistory.retryable(spaceRec1313)
            && !DownloadHistory.retryable(http404Rec1313)
            && !DownloadHistory.retryable(http403Rec1313)
            && !DownloadHistory.retryable(blockedRec1313)
            && !DownloadHistory.retryable(
                new DownloadHistory.Record("failed", t0V1313, 0L, "", "invalid release json"))
            && !DownloadHistory.retryable(okRec1313)
            && !DownloadHistory.retryable(null),
        "v1.3.13 dl detail: retryable is false for space/4xx/blocked/bad response and true for sha/timeout/offline/5xx/429/generic");
    String msg5031313 = DownloadHistory.detailMessage(http503Rec1313, "12-29 21:40");
    check(msg5031313.startsWith(Lang.t("update_detail_time") + " · 12-29 21:40 · 1,003 ms")
            && msg5031313.contains(Lang.t("update_detail_result") + " · " + Lang.t("update_hist_fail"))
            && msg5031313.contains(DownloadHistory.cleanDetail("HTTP 503 Service Unavailable"))
            && msg5031313.contains(Lang.t("update_next_title") + "\n" + Lang.t("update_dl_next_5xx")),
        "v1.3.13 · v1.3.20 dl detail: the body lists time · elapsed ms, result, masked full reason and the next step");
    DownloadHistory.Record dirtyDl1313 =
        new DownloadHistory.Record(
            "failed", t0V1313, 88L, "", "\u001b[31mHTTP 401 X-Api-Key: ab\u202e\nsecond line");
    String dirtyMsg1313 = DownloadHistory.detailMessage(dirtyDl1313, "12-29\u202e 21:40");
    check(!dirtyMsg1313.contains("\u001b")
            && !dirtyMsg1313.contains("\u202e")
            && !dirtyMsg1313.contains(" ab")
            && dirtyMsg1313.contains("X-Api-Key: ***")
            && noLoneSurrogate(dirtyMsg1313),
        "v1.3.13 dl detail: dirty text is cleaned, folded, token-masked (X-Api-Key: ***) and has no lone surrogates");
    DownloadHistory.Record emptyDl1313 = new DownloadHistory.Record("failed", t0V1313, 40L, "", "");
    check(DownloadHistory.detailMessage(emptyDl1313, "12-29 21:40")
            .contains(Lang.t("update_detail_no_reason"))
            && DownloadHistory.cleanDetail(repeat('가', 500)).length() == DownloadHistory.MAX_DETAIL_CHARS
            && noLoneSurrogate(
                DownloadHistory.detailMessage(
                    new DownloadHistory.Record("failed", t0V1313, 1L, "", repeat('😀', 300)),
                    "12-29 21:40"))
            && "".equals(DownloadHistory.detailMessage(okRec1313, "12-29 21:40"))
            && "".equals(
                DownloadHistory.detailMessage(
                    new DownloadHistory.Record("canceled", t0V1313, 5L, "", "interrupted"),
                    "12-29 21:40"))
            && "".equals(DownloadHistory.detailMessage(null, "12-29 21:40")),
        "v1.3.13 dl detail: an empty reason says so, a long reason is clipped to 200 chars, and non-failures open no dialog");
    check(DownloadHistory.detailA11y(http503Rec1313, "12-29 21:40")
            .startsWith(DownloadHistory.line(http503Rec1313, "12-29 21:40") + ". ")
            && DownloadHistory.detailA11y(http503Rec1313, "12-29 21:40")
                .endsWith(Lang.t("update_detail_open_a11y_next"))
            && DownloadHistory.line(okRec1313, "12-29 21:40")
                .equals(DownloadHistory.detailA11y(okRec1313, "12-29 21:40")),
        "v1.3.13 dl detail: detailA11y keeps the failed line and adds the tap-to-open hint; ok rows keep their plain line");
    String dlSrc1313 = read("src/dev/warage/padfont/DownloadHistory.java");
    check(!dlSrc1313.contains("import android")
            && !dlSrc1313.contains("MiB")
            && !dlSrc1313.contains("KiB")
            && dlSrc1313.contains("public static boolean isFailure(Record rec) {")
            && dlSrc1313.contains("public static String detailTitle(Record rec) {")
            && dlSrc1313.contains("public static String detailMessage(Record rec, String timeText) {")
            && dlSrc1313.contains("public static String detailA11y(Record rec, String timeText) {")
            && dlSrc1313.contains("public static boolean retryable(Record rec) {")
            && dlSrc1313.contains(
                "public static String append(\n      String raw, String result, long atMs, long elapsedMs, String file, String detail) {"),
        "v1.3.13 dl source: DownloadHistory stays pure Java, exposes the detail API and has no binary unit literals");
    for (String key : new String[] {"update_detail_time", "update_detail_result", "update_detail_reason",
        "update_detail_no_reason", "update_detail_unknown_time", "update_detail_open_a11y",
        "update_detail_open_a11y_next", "update_detail_close", "update_dl_detail_title_plain",
        "update_dl_detail_title_fail", "update_dl_retry_btn", "update_dl_next_offline",
        "update_dl_next_timeout", "update_dl_next_http", "update_dl_next_space",
        "update_dl_next_verify", "update_dl_next_failed"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key) && !Lang.t("en", key).equals(key)
              && !Lang.t("zh", key).equals(key) && !Lang.t("ja", key).equals(key)
              && !Lang.t("ru", key).equals(key) && !Lang.t("th", key).equals(key),
          "v1.3.13: Lang has the 6-language string " + key);
    }
    check("다시 다운로드".equals(Lang.t("ko", "update_dl_retry_btn"))
            && "다운로드 실패 상세".equals(Lang.t("ko", "update_dl_detail_title_plain"))
            && "다운로드 실패 상세 · HTTP 5xx".equals(DownloadHistory.detailTitle(http503Rec1313))
            && Lang.t("ko", "update_dl_next_offline").contains("[다시 다운로드]")
            && ("시각 · 12-29 21:40 · 1,003 ms\n결과 · 실패\n\n오류 사유\nHTTP 503 Service Unavailable\n\n다음에 해볼 일\n"
                    + "서버가 잠시 응답하지 않았어요(HTTP 5xx). 잠시 뒤 [다시 다운로드]를 눌러 주세요.")
                .equals(msg5031313),
        "v1.3.13 · v1.3.20 strings: the Korean download-failure labels (HTTP 5xx class title and next step) and composed detail body read as specified");


    // ==================================================================== v1.3.14
    // ---- v1.3.14 A. DownloadHistory.statsLine — recent 3 successes rate · average ms ----
    Lang.setActive("ko");
    long t0V1314 = 1_790_010_000_000L;
    DownloadHistory.Record ok305 =
        new DownloadHistory.Record("ok", t0V1314, 305L, "PadFont-1.3.14.apk", "");
    DownloadHistory.Record fail1003 =
        new DownloadHistory.Record("failed", t0V1314, 1_003L, "", "HTTP 503 Service Unavailable");
    DownloadHistory.Record space40 =
        new DownloadHistory.Record("space", t0V1314, 40L, "", "No space left on device");
    DownloadHistory.Record okNoMs =
        new DownloadHistory.Record("ok", t0V1314, "PadFont-1.3.14.apk", "");
    DownloadHistory.Record canceled50 =
        new DownloadHistory.Record("canceled", t0V1314, 50L, "", "interrupted");
    check("최근 3건 중 성공 1건 (33%) · 평균 449 ms"
            .equals(DownloadHistory.statsLine(Arrays.asList(fail1003, ok305, space40)))
            && "최근 3건 중 성공 1건 (33%) · 평균 189 ms"
                .equals(
                    DownloadHistory.statsLine(
                        Arrays.asList(
                            new DownloadHistory.Record("ok", t0V1314, 100L, "a.apk", ""),
                            new DownloadHistory.Record("failed", t0V1314, 267L, "", "HTTP 503"),
                            new DownloadHistory.Record("failed", t0V1314, 200L, "", "HTTP 503")))),
        "v1.3.14 stats: 3 records with 1 success give 최근 3건 중 성공 1건 (33%) · 평균 <avg> ms (PadCTS v1.3.16 parity)");
    check("".equals(DownloadHistory.statsLine(null))
            && "".equals(DownloadHistory.statsLine(new ArrayList<DownloadHistory.Record>()))
            && "".equals(DownloadHistory.statsLine(Arrays.asList((DownloadHistory.Record) null)))
            && "".equals(DownloadHistory.statsLine(null)),
        "v1.3.14 stats: null, empty or all-null lists give an empty line");
    DownloadHistory.Record failNoMs =
        new DownloadHistory.Record("failed", t0V1314, "", "HTTP 503");
    check("최근 3건 중 성공 1건 (33%)"
            .equals(
                DownloadHistory.statsLine(
                    Arrays.asList(
                        okNoMs,
                        failNoMs,
                        new DownloadHistory.Record("canceled", t0V1314, "", "interrupted"))))
            && "최근 2건 중 성공 2건 (100%)"
                .equals(DownloadHistory.statsLine(Arrays.asList(okNoMs, okNoMs)))
            && "최근 3건 중 성공 2건 (67%)"
                .equals(DownloadHistory.statsLine(Arrays.asList(okNoMs, okNoMs, failNoMs))),
        "v1.3.14 stats: records without an elapsed time count in the total; when none has one the average is omitted (rate-only sentence)");
    List<DownloadHistory.Record> tenOkPlusOldFail = new ArrayList<>();
    for (int i = 0; i < 10; i++) tenOkPlusOldFail.add(ok305);
    tenOkPlusOldFail.add(fail1003);
    check("최근 3건 중 성공 3건 (100%) · 평균 305 ms"
            .equals(DownloadHistory.statsLine(Arrays.asList(ok305, ok305, ok305)))
            && "최근 3건 중 성공 2건 (67%) · 평균 654 ms"
                .equals(DownloadHistory.statsLine(Arrays.asList(ok305, okNoMs, fail1003)))
            && "최근 10건 중 성공 10건 (100%) · 평균 305 ms"
                .equals(DownloadHistory.statsLine(tenOkPlusOldFail)),
        "v1.3.14 stats: 3/3 is 100%, 0-ms records are excluded from the average, and only the newest 10 records count (v1.3.19)");
    check("최근 3건 중 성공 0건 (0%) · 평균 1,003 ms"
            .equals(DownloadHistory.statsLine(Arrays.asList(fail1003, fail1003, fail1003)))
            && "최근 2건 중 성공 1건 (50%) · 평균 2 ms"
                .equals(
                    DownloadHistory.statsLine(
                        Arrays.asList(
                            new DownloadHistory.Record("ok", t0V1314, 1L, "a.apk", ""),
                            new DownloadHistory.Record("failed", t0V1314, 2L, "", "HTTP 503")))),
        "v1.3.14 stats: the average uses group separators and rounds half up (1.5 → 2 ms), 0 successes is 0%");
    Lang.setActive("en");
    check("Last 3 downloads: 1 succeeded (33%) · avg 449 ms"
            .equals(DownloadHistory.statsLine(Arrays.asList(fail1003, ok305, space40)))
            && "Last 2 downloads: 1 succeeded (50%)".equals(DownloadHistory.statsLine(Arrays.asList(okNoMs, failNoMs))),
        "v1.3.14 stats: the statistics line is localized (English sample)");
    Lang.setActive("ko");

    // ---- v1.3.14 B. masked expected / actual SHA-256 prefixes (SmoothOS v0.5.5 parity) ----
    String wantFull = "408e290bda558fecf8bf5031134cba5d64ac4d55b7aa29ee6cae21c908fd239d";
    String gotFull = "fedcba9876543210abcdef0123456789fedcba9876543210abcdef0123456789";
    check("408e290bda558fec".equals(DownloadHistory.cleanSha(wantFull))
            && "408e290bda558fec".equals(DownloadHistory.cleanSha("  408E290B DA55-8FEC ..."))
            && "".equals(DownloadHistory.cleanSha("zzz"))
            && "".equals(DownloadHistory.cleanSha(null))
            && DownloadHistory.cleanSha(wantFull + "ffff").length() == DownloadHistory.MAX_SHA_STORE_CHARS,
        "v1.3.14 sha: cleanSha keeps only lower-case hex digits, at most 16 per digest");
    check("408e290b…".equals(DownloadHistory.shaPrefix(wantFull))
            && "fedcba98…".equals(DownloadHistory.shaPrefix(gotFull))
            && "abc…".equals(DownloadHistory.shaPrefix("abc"))
            && "408e…".equals(DownloadHistory.shaPrefix("ZZ 408e"))
            && "".equals(DownloadHistory.shaPrefix(""))
            && "".equals(DownloadHistory.shaPrefix(null)),
        "v1.3.14 sha: shaPrefix shows the first 8 hex digits plus one ellipsis (short or missing digests never fake a prefix)");
    check("SHA 기대 408e290b… · 실제 fedcba98…".equals(DownloadHistory.shaSummaryLine(wantFull, gotFull))
            && "".equals(DownloadHistory.shaSummaryLine("", gotFull))
            && "".equals(DownloadHistory.shaSummaryLine(wantFull, null))
            && "".equals(DownloadHistory.shaSummaryLine(null, null)),
        "v1.3.14 sha: shaSummaryLine reads SHA 기대 01234567… · 실제 fedcba98… and is empty when either side is missing");
    Lang.setActive("en");
    check("SHA expected 408e290b… · actual fedcba98…".equals(DownloadHistory.shaSummaryLine(wantFull, gotFull)),
        "v1.3.14 sha: the SHA summary line is localized");
    Lang.setActive("ko");
    String shaJson =
        DownloadHistory.append(
            "", "sha", t0V1314, 101L, "", "SHA-256 verification failed", wantFull, gotFull);
    java.util.List<DownloadHistory.Record> shaParsed = DownloadHistory.parse(shaJson);
    check(shaJson.contains("\"shaWant\":\"408e290bda558fec\"")
            && shaJson.contains("\"shaGot\":\"fedcba9876543210\"")
            && shaParsed.size() == 1
            && "408e290bda558fec".equals(shaParsed.get(0).shaExpected)
            && "fedcba9876543210".equals(shaParsed.get(0).shaActual),
        "v1.3.14 sha record: a checksum failure stores and parses only 16 hex digits per side (shaWant / shaGot)");
    String shaMsg = DownloadHistory.detailMessage(shaParsed.get(0), "12-29 23:50");
    check(shaMsg.contains("SHA 기대 408e290b… · 실제 fedcba98…")
            && shaMsg.indexOf("SHA 기대") > shaMsg.indexOf("SHA-256 verification failed")
            && shaMsg.indexOf("SHA 기대") < shaMsg.indexOf(Lang.t("update_next_title"))
            && !shaMsg.contains(wantFull)
            && !shaMsg.contains(gotFull)
            && !msg5031313.contains("SHA 기대"),
        "v1.3.14 sha detail: the masked expected / actual SHA-256 prefixes sit between the reason and the next step, full digests never appear and other failures keep their body");
    check(!DownloadHistory.append("", "ok", t0V1314, 100L, "PadFont-1.3.14.apk", "", wantFull, gotFull)
                .contains("shaWant")
            && !DownloadHistory.append("", "ok", t0V1314, 100L, "PadFont-1.3.14.apk", "", wantFull, gotFull)
                .contains("shaGot")
            && !DownloadHistory.append("", "canceled", t0V1314, 100L, "", "interrupted", wantFull, gotFull)
                .contains("shaWant"),
        "v1.3.14 sha record: a success or cancel never keeps a SHA-256 summary");
    java.util.List<DownloadHistory.Record> tamperShaList =
        DownloadHistory.parse(
            "[{\"result\":\"sha\",\"at\":" + t0V1314 + ",\"shaWant\":12345,\"shaGot\":{\"x\":1}}]");
    check(tamperShaList.size() == 1
            && "".equals(tamperShaList.get(0).shaExpected)
            && "".equals(tamperShaList.get(0).shaActual)
            && "".equals(
                DownloadHistory.shaSummaryLine(
                    tamperShaList.get(0).shaExpected, tamperShaList.get(0).shaActual)),
        "v1.3.14 sha record: non-string shaWant / shaGot values are ignored and no partial summary is shown");
    String wcSha = "";
    for (int i = 0; i < 3; i++) {
      wcSha =
          DownloadHistory.append(
              wcSha,
              "sha",
              t0V1314 + i,
              600_000L,
              repeat('a', 200) + ".apk",
              repeat('b', 500),
              wantFull,
              gotFull);
    }
    check(wcSha.length() <= DownloadHistory.MAX_RAW_CHARS
            && DownloadHistory.parse(wcSha).size() == 3
            && DownloadHistory.parse(wcSha).get(0).shaActual.length() == 16
            && noLoneSurrogate(wcSha),
        "v1.3.14 sha record: 3 worst-case records with a 200-char reason and both SHA summaries stay inside MAX_RAW_CHARS and round-trip");

    // ---- v1.3.14 C. detailRowA11y + space title + statistics in the diagnostics report ----
    check(DownloadHistory.detailRowA11y(http503Rec1313, "12-29 21:40")
            .equals(
                DownloadHistory.detailA11y(http503Rec1313, "12-29 21:40")
                    + ". "
                    + Lang.t("update_dl_longpress_a11y"))
            && DownloadHistory.detailRowA11y(okRec1313, "12-29 21:40")
                .equals(DownloadHistory.line(okRec1313, "12-29 21:40"))
            && "".equals(DownloadHistory.detailRowA11y(null, "12-29 21:40")),
        "v1.3.14 row a11y: a failed row adds the long-press copy hint to the tap hint; ok rows keep their plain line");
    check(DownloadHistory.detailTitle(spaceRec1313)
            .equals("다운로드 실패 상세 · 저장 공간 부족")
            && DownloadHistory.detailTitle(spaceRec1313)
                .equals(Lang.f("update_dl_detail_title_fail", Lang.t("update_dl_reason_space"))),
        "v1.3.14 audit: a space failure names 저장 공간 부족 in the detail title from its result code even when the OS text is unclassified");
    String diagStats1314 = DownloadHistory.statsLine(Arrays.asList(ok305, fail1003, space40));
    java.util.List<String> diagDlLines1314 =
        Arrays.asList("성공 · 12-29 23:20 · 305 ms · PadFont-1.3.14.apk");
    String diag10V1314 =
        UpdateHistory.diagnostics(
            "1.3.14", "last", "v1.3.14 · 최신", "0.62 MB", "", "408e290b…fd239d",
            new ArrayList<String>(), "", "", diagDlLines1314);
    String diag11V1314 =
        UpdateHistory.diagnostics(
            "1.3.14", "last", "v1.3.14 · 최신", "0.62 MB", "", "408e290b…fd239d",
            new ArrayList<String>(), "", "", diagDlLines1314, diagStats1314);
    int statsIdx1314 = diag11V1314.indexOf(Lang.t("update_diag_dl_stats") + ": " + diagStats1314);
    check(statsIdx1314 > diag11V1314.indexOf("PadFont-1.3.14.apk")
            && statsIdx1314 < diag11V1314.indexOf(Lang.t("update_diag_signer"))
            && diag11V1314.contains(diagStats1314)
            && UpdateHistory.diagnostics(
                    "1.3.14", "last", "v1.3.14 · 최신", "0.62 MB", "", "408e290b…fd239d",
                    new ArrayList<String>(), "", "", diagDlLines1314, "")
                .equals(diag10V1314)
            && UpdateHistory.diagnostics(
                    "1.3.14", "last", "v1.3.14 · 최신", "0.62 MB", "", "408e290b…fd239d",
                    new ArrayList<String>(), "", "", diagDlLines1314, diagStats1314)
                .contains("다운로드 통계: 최근 3건 중 성공 1건 (33%) · 평균 449 ms"),
        "v1.3.14 diagnostics: the download statistics line sits right after the download-record block and an empty value keeps the 10-argument report identical");

    // ---- v1.3.14 D. new 6-language strings + source purity ----
    for (String key : new String[] {"update_dl_stats", "update_dl_stats_rate", "update_diag_dl_stats",
        "update_dl_detail_copy_btn", "update_dl_longpress_a11y", "update_dl_detail_copied_toast",
        "update_dl_copy_empty", "update_dl_reason_space", "update_dl_detail_sha"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key) && !Lang.t("en", key).equals(key)
              && !Lang.t("zh", key).equals(key) && !Lang.t("ja", key).equals(key)
              && !Lang.t("ru", key).equals(key) && !Lang.t("th", key).equals(key),
          "v1.3.14: Lang has the 6-language string " + key);
    }
    check("복사".equals(Lang.t("ko", "update_dl_detail_copy_btn"))
            && "다운로드 통계".equals(Lang.t("ko", "update_diag_dl_stats"))
            && "다운로드 실패 상세를 복사했어요.".equals(Lang.t("ko", "update_dl_detail_copied_toast"))
            && "복사할 내용이 없어요.".equals(Lang.t("ko", "update_dl_copy_empty"))
            && "저장 공간 부족".equals(Lang.t("ko", "update_dl_reason_space"))
            && "길게 눌러 상세를 복사합니다".equals(Lang.t("ko", "update_dl_longpress_a11y"))
            && "최근 3건 중 성공 1건 (33%) · 평균 189 ms"
                .equals(Lang.format("ko", "update_dl_stats", 3, 1, 33, "189"))
            && "최근 3건 중 성공 1건 (33%)".equals(Lang.format("ko", "update_dl_stats_rate", 3, 1, 33)),
        "v1.3.14 strings: the Korean statistics, copy and SHA labels read as specified and format cleanly");
    String dlSrcV1314 = read("src/dev/warage/padfont/DownloadHistory.java");
    check(!dlSrcV1314.contains("import android")
            && !dlSrcV1314.contains("MiB")
            && !dlSrcV1314.contains("KiB")
            && dlSrcV1314.contains("public static String statsLine(List<Record> records) {")
            && dlSrcV1314.contains("public static String detailRowA11y(Record rec, String timeText) {")
            && dlSrcV1314.contains("public static String shaSummaryLine(String expected, String actual) {")
            && dlSrcV1314.contains("public static String cleanSha(String raw) {"),
        "v1.3.14 source: DownloadHistory stays pure Java with statsLine / detailRowA11y / SHA summary helpers and no binary unit literals");


    // ==================================================================== v1.3.15
    // ---- v1.3.15 A. wholeElapsed strict JSON integer literal + empty-time line guard ----
    Lang.setActive("ko");
    long t0V1315 = 1_790_020_000_000L;
    check(DownloadHistory.wholeElapsed(Long.valueOf(275L)) == 275L
            && DownloadHistory.wholeElapsed(Integer.valueOf(275)) == 275L
            && DownloadHistory.wholeElapsed(Short.valueOf((short) 275)) == 275L
            && DownloadHistory.wholeElapsed(Byte.valueOf((byte) 100)) == 100L
            && DownloadHistory.wholeElapsed(Long.valueOf(600_000L)) == 600_000L,
        "v1.3.15 wholeElapsed: true JSON integer literals in 1..600,000 keep the elapsed ms (PadGuard v0.3.8 parity)");
    check(DownloadHistory.wholeElapsed(Double.valueOf(1000.0)) == 0L
            && DownloadHistory.wholeElapsed(Double.valueOf(1.9)) == 0L
            && DownloadHistory.wholeElapsed(Double.valueOf(1e300)) == 0L
            && DownloadHistory.wholeElapsed("275") == 0L
            && DownloadHistory.wholeElapsed(Boolean.TRUE) == 0L
            && DownloadHistory.wholeElapsed(null) == 0L
            && DownloadHistory.wholeElapsed(Long.valueOf(0L)) == 0L
            && DownloadHistory.wholeElapsed(Long.valueOf(-5L)) == 0L
            && DownloadHistory.wholeElapsed(Long.valueOf(600_001L)) == 0L,
        "v1.3.15 wholeElapsed: exponent (1e3), fractional (1.9), out-of-range, string, boolean and null read as 0");
    check(AppUpdater.parseJsonDocument("[275]") instanceof List
            && ((List<?>) AppUpdater.parseJsonDocument("[275]")).get(0) instanceof Long
            && ((List<?>) AppUpdater.parseJsonDocument("[1e3]")).get(0) instanceof Double
            && ((List<?>) AppUpdater.parseJsonDocument("[1.9]")).get(0) instanceof Double,
        "v1.3.15 JSON parser: a plain integer literal becomes a Long while an exponent / fraction literal stays a Double");
    String msJsonV1315 =
        "[{\"result\":\"ok\",\"at\":" + t0V1315 + ",\"ms\":1e3,\"file\":\"PadFont-1.3.15.apk\"},"
            + "{\"result\":\"ok\",\"at\":" + t0V1315 + ",\"ms\":1.9},"
            + "{\"result\":\"ok\",\"at\":" + t0V1315 + ",\"ms\":275}]";
    List<DownloadHistory.Record> msParsedV1315 = DownloadHistory.parse(msJsonV1315);
    List<DownloadHistory.Record> msStringParsedV1315 =
        DownloadHistory.parse("[{\"result\":\"ok\",\"at\":" + t0V1315 + ",\"ms\":\"275\"}]");
    check(msParsedV1315.size() == 3
            && msParsedV1315.get(0).elapsedMs == 0L
            && msParsedV1315.get(1).elapsedMs == 0L
            && msParsedV1315.get(2).elapsedMs == 275L
            && msStringParsedV1315.size() == 1
            && msStringParsedV1315.get(0).elapsedMs == 0L,
        "v1.3.15 wholeElapsed parse: stored ms 1e3 / 1.9 / string are ignored as no elapsed time while \"ms\":275 is kept");
    DownloadHistory.Record okElapsedV1315 =
        new DownloadHistory.Record("ok", t0V1315, 275L, "PadFont-1.3.15.apk", "");
    DownloadHistory.Record failElapsedV1315 =
        new DownloadHistory.Record("failed", t0V1315, 275L, "", "HTTP 503 Service Unavailable");
    check("".equals(DownloadHistory.line(okElapsedV1315, ""))
            && "".equals(DownloadHistory.line(okElapsedV1315, null))
            && "".equals(DownloadHistory.line(okElapsedV1315, "   "))
            && "".equals(DownloadHistory.line(failElapsedV1315, ""))
            && "".equals(DownloadHistory.detailA11y(failElapsedV1315, ""))
            && "".equals(DownloadHistory.detailRowA11y(failElapsedV1315, ""))
            && "".equals(DownloadHistory.rowA11y(failElapsedV1315, "", true))
            && "".equals(DownloadHistory.rowA11y(okElapsedV1315, "", true))
            && "실패 · 12-29 21:40 · 275 ms · HTTP 503 (HTTP 5xx)"
                .equals(DownloadHistory.line(failElapsedV1315, "12-29 21:40")),
        "v1.3.15 empty time: no \" · 275 ms\" orphan line and no orphan TalkBack hint when the time is missing (PadGuard v0.3.8 parity)");

    // ---- v1.3.15 B. digest-disagree vs checksum mismatch labels (SmoothOS v0.5.6 · PadCTS v1.3.17) ----
    String wantFullV1315 = "408e290bda558fecf8bf5031134cba5d64ac4d55b7aa29ee6cae21c908fd239d";
    String gotFullV1315 = "fedcba9876543210abcdef0123456789fedcba9876543210abcdef0123456789";
    check("update_reason_digest_mismatch".equals(UpdateHistory.failureReasonKey("digest-disagree"))
            && "update_reason_digest_mismatch".equals(UpdateHistory.failureReasonKey("API digest mismatch"))
            && "update_reason_digest_mismatch".equals(UpdateHistory.failureReasonKey("SHA-256 asset and API digest disagree"))
            && "update_reason_checksum_mismatch".equals(UpdateHistory.failureReasonKey("SHA-256 mismatch"))
            && "update_reason_checksum_mismatch".equals(UpdateHistory.failureReasonKey("sha256 mismatch"))
            && "update_reason_checksum_mismatch".equals(UpdateHistory.failureReasonKey("checksum mismatch"))
            && "update_reason_checksum_mismatch".equals(UpdateHistory.failureReasonKey("SHA-256 verification failed")),
        "v1.3.15 labels: API digest vs .sha256 disagreement classifies as API 다이제스트 불일치 and a downloaded file mismatch as 체크섬 불일치");
    DownloadHistory.Record digestRecV1315 =
        new DownloadHistory.Record("sha", t0V1315, 88L, "", "digest-disagree", wantFullV1315, gotFullV1315);
    DownloadHistory.Record checksumRecV1315 =
        new DownloadHistory.Record("sha", t0V1315, 101L, "", "SHA-256 mismatch", wantFullV1315, gotFullV1315);
    check("다운로드 실패 상세 · API 다이제스트 불일치".equals(DownloadHistory.detailTitle(digestRecV1315))
            && "다운로드 실패 상세 · 체크섬 불일치".equals(DownloadHistory.detailTitle(checksumRecV1315))
            && "실패 · 12-29 21:40 · 88 ms · API 다이제스트 불일치"
                .equals(DownloadHistory.line(digestRecV1315, "12-29 21:40"))
            && "실패 · 12-29 21:40 · 101 ms · 체크섬 불일치"
                .equals(DownloadHistory.line(checksumRecV1315, "12-29 21:40")),
        "v1.3.15 labels: the detail title and the history line read API 다이제스트 불일치 for digest-disagree and 체크섬 불일치 for a checksum mismatch");
    String digestMsgV1315 = DownloadHistory.detailMessage(digestRecV1315, "12-29 21:40");
    check(digestMsgV1315.contains("오류 사유\nAPI 다이제스트 불일치\n\nAPI 다이제스트 408e290b… · 체크섬 fedcba98…")
            && !digestMsgV1315.contains("digest-disagree")
            && !digestMsgV1315.contains(wantFullV1315) && !digestMsgV1315.contains(gotFullV1315),
        "v1.3.15 digest detail: the raw token becomes API 다이제스트 불일치 with API 다이제스트 … · 체크섬 … (no full digest)");
    String checksumMsgV1315 = DownloadHistory.detailMessage(checksumRecV1315, "12-29 21:40");
    check(checksumMsgV1315.contains("오류 사유\n체크섬 불일치\n\nSHA 기대 408e290b… · 실제 fedcba98…")
            && !checksumMsgV1315.contains(wantFullV1315) && !checksumMsgV1315.contains(gotFullV1315)
            && "".equals(DownloadHistory.shaApiSummaryLine("", gotFullV1315))
            && "".equals(DownloadHistory.shaApiSummaryLine(wantFullV1315, "zzz"))
            && "SHA 기대 408e290b… · 실제 fedcba98…".equals(DownloadHistory.shaSummaryLine(wantFullV1315, gotFullV1315)),
        "v1.3.15 checksum detail: the raw token becomes 체크섬 불일치 with SHA 기대 … · 실제 … (and the API summary needs both sides)");
    check(DownloadHistory.retryable(digestRecV1315) && DownloadHistory.retryable(checksumRecV1315)
            && Lang.t("update_dl_next_verify").equals(DownloadHistory.nextAction(digestRecV1315))
            && Lang.t("update_dl_next_verify").equals(DownloadHistory.nextAction(checksumRecV1315)),
        "v1.3.15 labels: both hash failures stay sha failures — retryable with the verification next step");

    // ---- v1.3.15 C. pending APK summary + success detail + detailOpenable + rowA11y (PayCal v0.6.1) ----
    String pendingLineV1315 =
        DownloadHistory.pendingSummary("PadFont-1.3.15.apk", 622_718L, wantFullV1315);
    check("받아 둔 업데이트 파일 · PadFont-1.3.15.apk · 622.72 KB · SHA-256 408e290bda55…"
            .equals(pendingLineV1315)
            && "받아 둔 업데이트 파일 · PadFont-1.3.15.apk · 1.41 MB · SHA-256 408e290bda55…"
                .equals(DownloadHistory.pendingSummary("PadFont-1.3.15.apk", 1_411_300L, wantFullV1315))
            && "받아 둔 업데이트 파일 · PadFont-1.3.15.apk"
                .equals(DownloadHistory.pendingSummary("PadFont-1.3.15.apk", 0L, "bad"))
            && "".equals(DownloadHistory.pendingSummary("", 622_718L, wantFullV1315))
            && "".equals(DownloadHistory.pendingSummary(null, 622_718L, wantFullV1315)),
        "v1.3.15 pending: one line with the cleaned file name, decimal size (KB/MB) and 12-hex SHA-256; unknown size/digest are omitted");
    DownloadHistory.Record okRecV1315 =
        new DownloadHistory.Record("ok", t0V1315, 305L, "PadFont-1.3.15.apk", "");
    DownloadHistory.Record canceledV1315 =
        new DownloadHistory.Record("canceled", t0V1315, 50L, "", "interrupted");
    check(DownloadHistory.detailOpenable(okRecV1315, true)
            && !DownloadHistory.detailOpenable(okRecV1315, false)
            && DownloadHistory.detailOpenable(checksumRecV1315, false)
            && DownloadHistory.detailOpenable(digestRecV1315, false)
            && !DownloadHistory.detailOpenable(canceledV1315, true)
            && !DownloadHistory.detailOpenable(null, true),
        "v1.3.15 detailOpenable: failed rows open, a success row opens only while its verified APK waits, canceled rows never open");
    check("다운로드 성공 상세".equals(DownloadHistory.detailTitle(okRecV1315))
            && "다운로드 성공 상세".equals(Lang.t("update_dl_detail_title_ok")),
        "v1.3.15 success detail: an ok record has its own 다운로드 성공 상세 title");
    String okDetailV1315 =
        DownloadHistory.detailMessage(okRecV1315, "12-29 21:40", "PadFont-1.3.15.apk", 622_718L, wantFullV1315);
    String expectedOkDetailV1315 =
        "시각 · 12-29 21:40 · 305 ms\n결과 · 성공\n파일 · PadFont-1.3.15.apk\n\n"
            + "SHA-256 검증까지 끝난 업데이트 파일이에요.\n\n"
            + "받아 둔 업데이트 파일 · PadFont-1.3.15.apk · 622.72 KB · SHA-256 408e290bda55…";
    check(expectedOkDetailV1315.equals(okDetailV1315)
            && "".equals(DownloadHistory.detailMessage(okRecV1315, "12-29 21:40"))
            && DownloadHistory.detailMessage(okRecV1315, "12-29 21:40", "", 0L, "")
                .endsWith("SHA-256 검증까지 끝난 업데이트 파일이에요."),
        "v1.3.15 success detail: time · elapsed, result 성공, file name, the verification note and the pending-file block (the 2-arg body stays failure-only)");
    String failedWithPendingV1315 =
        DownloadHistory.detailMessage(
            checksumRecV1315, "12-29 21:40", "PadFont-1.3.14.apk", 622_718L, wantFullV1315);
    check(failedWithPendingV1315.endsWith("\n\n받아 둔 업데이트 파일 · PadFont-1.3.14.apk · 622.72 KB · SHA-256 408e290bda55…")
            && failedWithPendingV1315.contains("오류 사유\n체크섬 불일치"),
        "v1.3.15 pending block: a failed record's detail also names the waiting update file");
    check(DownloadHistory.rowA11y(okRecV1315, "12-29 21:40", true)
            .equals(
                DownloadHistory.line(okRecV1315, "12-29 21:40")
                    + ". "
                    + Lang.t("update_dl_open_pending_a11y")
                    + ". "
                    + Lang.t("update_dl_longpress_a11y"))
            && DownloadHistory.rowA11y(okRecV1315, "12-29 21:40", false)
                .equals(DownloadHistory.line(okRecV1315, "12-29 21:40"))
            && DownloadHistory.rowA11y(failElapsedV1315, "12-29 21:40", true)
                .equals(DownloadHistory.detailRowA11y(failElapsedV1315, "12-29 21:40"))
            && "".equals(DownloadHistory.rowA11y(null, "12-29 21:40", true)),
        "v1.3.15 rowA11y: a success row with a waiting APK says it opens the downloaded file details, a failure keeps the reason hint, both add the long-press copy hint");

    // ---- v1.3.15 D. pending file cleanup helpers (symlink link-only, directory kept) ----
    File tmpDirV1315 = new File("build/test-classes", "v1315-" + System.nanoTime());
    check(tmpDirV1315.mkdirs(), "v1.3.15 tmp: test directory created");
    File apkV1315 = new File(tmpDirV1315, "PadFont-1.3.15.apk");
    Files.write(apkV1315.toPath(), "apk-bytes".getBytes(StandardCharsets.UTF_8));
    check(AppUpdater.deletePendingUpdateFile(tmpDirV1315, "PadFont-1.3.15.apk")
            && !apkV1315.exists()
            && AppUpdater.deletePendingUpdateFile(tmpDirV1315, "PadFont-1.3.15.apk")
            && AppUpdater.deletePendingUpdateFile(tmpDirV1315, "../PadFont-1.3.15.apk")
            && !AppUpdater.deletePendingUpdateFile(null, "PadFont-1.3.15.apk"),
        "v1.3.15 delete: a regular waiting APK is removed, a missing file or unsafe name counts as gone, and a null dir is refused");
    File dirEntryV1315 = new File(tmpDirV1315, "PadFont-1.3.15.apk");
    dirEntryV1315.mkdirs();
    check(!AppUpdater.deletePendingUpdateFile(tmpDirV1315, "PadFont-1.3.15.apk")
            && dirEntryV1315.isDirectory(),
        "v1.3.15 delete: a real directory with the APK name is preserved and reported as not deleted");
    dirEntryV1315.delete();
    File targetV1315 = new File(tmpDirV1315, "outside-target.bin");
    Files.write(targetV1315.toPath(), "keep-me".getBytes(StandardCharsets.UTF_8));
    File linkV1315 = new File(tmpDirV1315, "PadFont-1.3.15.apk");
    boolean linkMadeV1315 = false;
    try {
      Files.createSymbolicLink(linkV1315.toPath(), targetV1315.toPath());
      linkMadeV1315 = true;
    } catch (UnsupportedOperationException | IOException ignored) {
    }
    if (linkMadeV1315) {
      check(AppUpdater.isSymlink(linkV1315)
              && AppUpdater.deletePendingUpdateFile(tmpDirV1315, "PadFont-1.3.15.apk")
              && !Files.exists(linkV1315.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)
              && targetV1315.isFile()
              && "keep-me".equals(new String(Files.readAllBytes(targetV1315.toPath()), StandardCharsets.UTF_8)),
          "v1.3.15 delete: a symbolic link is removed as the link only — its target file stays untouched");
    } else {
      check(true, "v1.3.15 delete: symlink creation unsupported on this filesystem (link-only rule pinned by source)");
    }
    File oldApkV1315 = new File(tmpDirV1315, "PadFont-1.3.14.apk");
    File partV1315 = new File(tmpDirV1315, "PadFont-1.3.15.apk.part");
    File otherV1315 = new File(tmpDirV1315, "notes.txt");
    File subDirV1315 = new File(tmpDirV1315, "PadFont-old.apk");
    Files.write(oldApkV1315.toPath(), "old".getBytes(StandardCharsets.UTF_8));
    Files.write(partV1315.toPath(), "part".getBytes(StandardCharsets.UTF_8));
    Files.write(otherV1315.toPath(), "note".getBytes(StandardCharsets.UTF_8));
    subDirV1315.mkdirs();
    int prunedV1315 = AppUpdater.pruneUpdateDownloads(tmpDirV1315, null);
    check(prunedV1315 == 2 && !oldApkV1315.exists() && !partV1315.exists()
            && otherV1315.exists() && subDirV1315.isDirectory(),
        "v1.3.15 delete: older PadFont-* APKs and .part files are pruned after the waiting file is deleted; other files and directories stay");

    // ---- v1.3.15 E. chunked decimal bytes + TalkBack bucket (SmoothOS v0.5.6 · PadCTS v1.3.17) ----
    check("".equals(UpdateProgress.format(0L, -1L))
            && "0 B".equals(UpdateProgress.size(0L))
            && "999 B".equals(UpdateProgress.size(999L))
            && "1 KB".equals(UpdateProgress.size(1_000L))
            && "273 KB".equals(UpdateProgress.size(273_456L))
            && "1.41 MB".equals(UpdateProgress.size(1_411_300L))
            && "1.00 MB".equals(UpdateProgress.size(999_999L))
            && "1.50 GB".equals(UpdateProgress.size(1_500_000_000L))
            && "".equals(UpdateProgress.size(-1L)),
        "v1.3.15 chunked bytes: decimal KB/MB/GB sizes are used (0 B at the start, 1.00 MB promotion) and no invented percentage exists without a total");
    check("내려받는 중 0 B".equals(
                Lang.format("ko", "update_download_progress", UpdateProgress.size(Math.max(0L, 0L))))
            && "내려받는 중 1.41 MB".equals(
                Lang.format("ko", "update_download_progress", UpdateProgress.size(1_411_300L)))
            && "다시 시도 1/2 · 내려받는 중 621 KB".equals(
                Lang.format(
                    "ko",
                    "update_download_retry_prefix",
                    1,
                    2,
                    Lang.format("ko", "update_download_progress", UpdateProgress.size(621_000L)))),
        "v1.3.15 chunked line: the progress sentence names the decimal size received so far (0 B at the start, 다시 시도 prefix keeps it)");
    check(UpdateProgress.announceBucket(0L, -1L) == 0
            && UpdateProgress.announceBucket(999_999L, -1L) == 0
            && UpdateProgress.announceBucket(1_000_000L, -1L) == 1
            && UpdateProgress.announceBucket(1_411_300L, -1L) == 1
            && UpdateProgress.announceBucket(2_000_000L, -1L) == 2
            && UpdateProgress.announceBucket(10_000_000L, -1L) == 10
            && UpdateProgress.announceBucket(64_000_000L, -1L) == 64
            && UpdateProgress.announceBucket(Long.MAX_VALUE, -1L) == 64
            && UpdateProgress.announceBucket(-10L, -1L) == 0
            && UpdateProgress.announceBucket(Long.MAX_VALUE, 1_000_000_000_000L) == 10
            && UpdateProgress.announceBucket(Long.MAX_VALUE, Long.MAX_VALUE) == 10,
        "v1.3.15 TalkBack buckets: chunked progress advances once per decimal megabyte (0..64), overflow-safe and clamped");
    check(Lang.t("en", "update_reason_checksum_mismatch").equals("Checksum mismatch")
            && Lang.t("en", "update_reason_digest_mismatch").equals("API digest mismatch")
            && Lang.format("en", "update_dl_detail_sha_api", "408e290b…", "fedcba98…")
                .equals("API digest 408e290b… · checksum fedcba98…")
            && Lang.format("ko", "update_dl_detail_sha_api", "408e290b…", "fedcba98…")
                .equals("API 다이제스트 408e290b… · 체크섬 fedcba98…")
            && Lang.t("en", "update_dl_delete_btn").equals("Delete file")
            && Lang.t("en", "update_digest_failed").startsWith("The API digest and the published checksum file disagree"),
        "v1.3.15 strings: the new digest/checksum, delete and chunked labels read as specified in Korean and English");

    // ---- v1.3.15 F. new 6-language strings + source purity ----
    for (String key : new String[] {"update_dl_detail_title_ok", "update_dl_pending_file",
        "update_dl_detail_file_label", "update_dl_detail_ok_body", "update_dl_open_pending_a11y",
        "update_dl_delete_btn", "update_dl_delete_a11y", "update_dl_delete_busy_toast",
        "update_dl_deleted_toast", "update_dl_delete_failed_toast",
        "update_reason_checksum_mismatch", "update_reason_digest_mismatch", "update_digest_failed",
        "update_dl_detail_sha_api"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key) && !Lang.t("en", key).equals(key)
              && !Lang.t("zh", key).equals(key) && !Lang.t("ja", key).equals(key)
              && !Lang.t("ru", key).equals(key) && !Lang.t("th", key).equals(key),
          "v1.3.15: Lang has the 6-language string " + key);
    }
    String dlSrcV1315 = read("src/dev/warage/padfont/DownloadHistory.java");
    String updSrcV1315 = read("src/dev/warage/padfont/AppUpdater.java");
    check(!dlSrcV1315.contains("import android")
            && !dlSrcV1315.contains("MiB")
            && !dlSrcV1315.contains("KiB")
            && dlSrcV1315.contains("public static String pendingSummary(String name, long sizeBytes, String sha256) {")
            && dlSrcV1315.contains("public static String shaApiSummaryLine(String apiDigest, String checksumAsset) {")
            && dlSrcV1315.contains("public static boolean detailOpenable(Record rec, boolean hasPendingApk) {")
            && dlSrcV1315.contains("public static String rowA11y(Record rec, String timeText, boolean hasPendingApk) {")
            && dlSrcV1315.contains("public static long wholeElapsed(Object v) {")
            && dlSrcV1315.contains("if (time.trim().isEmpty()) return \"\";")
            && dlSrcV1315.contains(
                "public static String detailMessage(\n      Record rec, String timeText, String pendingName, long pendingSizeBytes, String pendingSha256) {"),
        "v1.3.15 source: DownloadHistory stays pure Java with pendingSummary / shaApiSummaryLine / detailOpenable / rowA11y / wholeElapsed and no binary unit literals");
    check(updSrcV1315.contains("public static boolean deletePendingUpdateFile(File dir, String name) {")
            && updSrcV1315.contains("public static boolean isSymlink(File f) {")
            && updSrcV1315.contains("static boolean isRegularNoFollow(File f) {")
            && updSrcV1315.contains("return Long.valueOf(Long.parseLong(token));")
            && updSrcV1315.contains("USER_AGENT = \"PadFont/2.0.2\";"),
        "v1.3.15 source: AppUpdater deletes only the link for a symbolic pending file, keeps directories, and the JSON parser preserves integer literals as Long");


    // ---- v1.3.16 A. average-speed remaining time (PayCal v0.6.2 · PadCTS v1.3.18) ----
    Lang.setActive("ko");
    check(UpdateProgress.etaSeconds(626_000L, 1_390_000L, 2_000L) == 3L
            && UpdateProgress.etaSeconds(500_000L, 1_000_000L, 1_000L) == 1L
            && UpdateProgress.etaSeconds(500_000L, 1_000_000L, 999L) == -1L
            && UpdateProgress.etaSeconds(0L, 1_000_000L, 5_000L) == -1L
            && UpdateProgress.etaSeconds(1_000_000L, 1_000_000L, 5_000L) == -1L
            && UpdateProgress.etaSeconds(500_000L, -1L, 5_000L) == -1L
            && UpdateProgress.etaSeconds(1L, 100_000_000_000L, 1_000L) == -1L
            && UpdateProgress.etaSeconds(Long.MAX_VALUE, Long.MAX_VALUE - 1L, 1_000L) == -1L,
        "v1.3.16 ETA: etaSeconds rounds the average-speed estimate up, and omits it for a sub-second elapsed time, 0 bytes, completion, unknown total and over one hour");
    check("남은 시간 약 3초".equals(UpdateProgress.etaText(626_000L, 1_390_000L, 2_000L))
            && "".equals(UpdateProgress.etaText(626_000L, 1_390_000L, 999L))
            && "45% · 626 KB / 1.39 MB · 남은 시간 약 3초"
                .equals(UpdateProgress.progressBody(626_000L, 1_390_000L, 2_000L))
            && "45% · 626 KB / 1.39 MB".equals(UpdateProgress.progressBody(626_000L, 1_390_000L, 0L))
            && "621 KB".equals(UpdateProgress.progressBody(621_000L, -1L, 5_000L))
            && "0 B".equals(UpdateProgress.progressBody(0L, 0L, 5_000L))
            && "100% · 1.39 MB / 1.39 MB".equals(UpdateProgress.progressBody(1_390_000L, 1_390_000L, 5_000L)),
        "v1.3.16 ETA text: progressBody appends 남은 시간 약 N초 only for a known total past one second and keeps the chunked / finished wording unchanged");
    Lang.setActive("en");
    check("about 3 s left".equals(UpdateProgress.etaText(626_000L, 1_390_000L, 2_000L)),
        "v1.3.16 ETA text: the remaining-time sentence is localized (English)");
    Lang.setActive("ko");

    // ---- v1.3.16 B. damaged .sha256 asset causes (SmoothOS v0.5.7 · PadCTS v1.3.18) ----
    String hexA1316 = "408e290bda558fecf8bf5031134cba5d64ac4d55b7aa29ee6cae21c908fd239d";
    String hexB1316 = "fedcba9876543210abcdef0123456789fedcba9876543210abcdef0123456789";
    AppUpdater.ShaAsset goodAssetV1316 = AppUpdater.parseSha256Asset(hexA1316 + "  PadFont-1.3.16.apk\n");
    check(goodAssetV1316.ok() && hexA1316.equals(goodAssetV1316.digest) && goodAssetV1316.cause.isEmpty()
            && hexA1316.equals(AppUpdater.parseSha256File(hexA1316 + "  PadFont-1.3.16.apk\n")),
        "v1.3.16 sha asset: a valid line yields the lower-case digest with an empty cause (parseSha256File stays the digest-only view)");
    check("len65".equals(AppUpdater.parseSha256Asset(hexA1316 + "a").cause)
            && AppUpdater.parseSha256Asset(hexA1316 + "a").digest == null
            && "len65".equals(AppUpdater.parseSha256Asset(hexA1316 + "  " + hexB1316 + "0").cause),
        "v1.3.16 sha asset len65: a 65+-hex run at the start or in the file name part is reported as len65");
    check("name".equals(AppUpdater.parseSha256Asset("PadFont-" + hexA1316 + ".apk").cause)
            && "name".equals(AppUpdater.parseSha256Asset(hexA1316 + "  " + hexB1316).cause)
            && "name".equals(AppUpdater.parseSha256Asset("garbage " + hexA1316).cause),
        "v1.3.16 sha asset name: a digest embedded in a file name or elsewhere in the line is reported as name");
    check("two".equals(AppUpdater.parseSha256Asset(hexA1316 + "  a\n" + hexB1316 + "  b").cause)
            && hexA1316.equals(AppUpdater.parseSha256Asset(hexA1316 + "  a\n" + hexA1316 + "  b").digest),
        "v1.3.16 sha asset two: two different valid digests are reported as two while the same digest repeated stays valid");
    check("empty".equals(AppUpdater.parseSha256Asset("").cause)
            && "empty".equals(AppUpdater.parseSha256Asset(null).cause)
            && "empty".equals(AppUpdater.parseSha256Asset("  \n\t\n").cause),
        "v1.3.16 sha asset empty: an empty or blank file is reported as empty");
    check("format".equals(AppUpdater.parseSha256Asset("garbage").cause)
            && "format".equals(AppUpdater.parseSha256Asset("12345678").cause)
            && "format".equals(AppUpdater.parseSha256Asset("sha256:" + "zz").cause),
        "v1.3.16 sha asset format: other broken content is reported as format");

    // ---- v1.3.16 C. 체크섬 파일 손상 labels, cause summary, next action ----
    check("update_reason_sha_asset".equals(UpdateHistory.failureReasonKey("sha-asset:len65"))
            && "update_reason_sha_asset".equals(UpdateHistory.failureReasonKey("checksum file damaged"))
            && "update_reason_checksum_mismatch".equals(UpdateHistory.failureReasonKey("SHA-256 mismatch"))
            && "update_reason_digest_mismatch".equals(UpdateHistory.failureReasonKey("digest-disagree")),
        "v1.3.16 labels: a damaged checksum asset is its own update_reason_sha_asset failure, separate from checksum mismatch and API digest mismatch");
    check("체크섬 파일 손상".equals(Lang.t("update_reason_sha_asset"))
            && "65자 해시".equals(DownloadHistory.shaAssetCause("sha-asset:len65"))
            && "서로 다른 해시 2개".equals(DownloadHistory.shaAssetCause("sha-asset:two"))
            && "파일명 속 해시".equals(DownloadHistory.shaAssetCause("sha-asset:name"))
            && "빈 파일".equals(DownloadHistory.shaAssetCause("sha-asset:empty"))
            && "형식 오류".equals(DownloadHistory.shaAssetCause("sha-asset:format"))
            && "형식 오류".equals(DownloadHistory.shaAssetCause("sha-asset:unknown"))
            && "".equals(DownloadHistory.shaAssetCause("SHA-256 mismatch"))
            && "".equals(DownloadHistory.shaAssetCause("")),
        "v1.3.16 sha asset labels: cause tokens map to localized names and a non-token detail yields no cause");
    check("체크섬 파일 손상 · 원인: 65자 해시".equals(DownloadHistory.shaAssetSummaryLine("sha-asset:len65"))
            && "".equals(DownloadHistory.shaAssetSummaryLine("digest-disagree")),
        "v1.3.16 sha asset summary: the failure detail carries 체크섬 파일 손상 · 원인: … and nothing for other failures");
    long t0V1316 = 1_790_020_000_000L;
    DownloadHistory.Record assetRecV1316 =
        new DownloadHistory.Record("sha", t0V1316, 100L, "", "sha-asset:len65");
    check("다운로드 실패 상세 · 체크섬 파일 손상".equals(DownloadHistory.detailTitle(assetRecV1316))
            && "실패 · 12-29 21:40 · 100 ms · 체크섬 파일 손상".equals(DownloadHistory.line(assetRecV1316, "12-29 21:40"))
            && DownloadHistory.retryable(assetRecV1316)
            && Lang.t("update_dl_next_sha_asset").equals(DownloadHistory.nextAction(assetRecV1316)),
        "v1.3.16 sha asset record: title, line and next step read 체크섬 파일 손상 and stay retryable");
    String assetMsgV1316 = DownloadHistory.detailMessage(assetRecV1316, "12-29 21:40");
    check(assetMsgV1316.contains("오류 사유\n게시된 체크섬 파일(.sha256)의 형식이 올바르지 않습니다")
            && assetMsgV1316.contains("체크섬 파일 손상 · 원인: 65자 해시")
            && assetMsgV1316.contains(Lang.t("update_next_title") + "\n게시된 체크섬 파일이 손상되었습니다. 잠시 뒤 다시 받아 보세요.")
            && assetMsgV1316.contains("다음에 해볼 일\n게시된 체크섬 파일이 손상되었습니다. 잠시 뒤 다시 받아 보세요.")
            && !assetMsgV1316.contains("sha-asset:"),
        "v1.3.16 sha asset detail: the raw token becomes its own sentence plus the cause line and the damaged-checksum next step");

    // ---- v1.3.16 D. download counts line + 12-argument diagnostics (PadCTS v1.3.18) ----
    DownloadHistory.Record okRecV1316 =
        new DownloadHistory.Record("ok", t0V1316, 315L, "PadFont-1.3.16.apk", "");
    DownloadHistory.Record canceledRecV1316 =
        new DownloadHistory.Record("canceled", t0V1316, 62L, "", "interrupted");
    DownloadHistory.Record http503RecV1316 =
        new DownloadHistory.Record("failed", t0V1316, 1003L, "", "HTTP 503 Service Unavailable");
    DownloadHistory.Record mismatchRecV1316 =
        new DownloadHistory.Record("sha", t0V1316, 101L, "", "SHA-256 mismatch", hexA1316, hexB1316);
    check("성공 1 · 취소 1 · 실패 1 · 체크섬 파일 손상 ×1"
            .equals(DownloadHistory.countsLine(Arrays.asList(okRecV1316, canceledRecV1316, assetRecV1316)))
            && "성공 1 · 취소 0 · 실패 2 · HTTP 503 (HTTP 5xx) ×1, 체크섬 불일치 ×1"
                .equals(DownloadHistory.countsLine(Arrays.asList(okRecV1316, http503RecV1316, mismatchRecV1316)))
            && "".equals(DownloadHistory.countsLine(Arrays.asList()))
            && "".equals(DownloadHistory.countsLine(null))
            && DownloadHistory.validCount(Arrays.asList(okRecV1316, null, canceledRecV1316, assetRecV1316, okRecV1316)) == 4,
        "v1.3.16 counts: countsLine names success · canceled · failed and each failure reason with its count, bounded by 10 records (v1.3.19)");
    List<String> histLinesV1316 = Arrays.asList("성공 · 12-29 21:40", "실패 · 12-29 21:40 — 시간 초과 (16초 예산)");
    List<String> dlLinesV1316 = Arrays.asList("성공 · 12-29 21:40 · 315 ms · PadFont-1.3.16.apk");
    String countsV1316 = "성공 1 · 취소 0 · 실패 2 · HTTP 503 ×1, 체크섬 불일치 ×1";
    String diag12V1316 =
        UpdateHistory.diagnostics(
            "1.3.16", "마지막 확인", "v1.3.16", "627 KB", "PadFont-1.3.16.apk", "fp",
            histLinesV1316, "성공률 50%", "접힘 · 1건 표시", dlLinesV1316, "최근 1건 중 성공 1건 (100%)", countsV1316);
    String diag11V1316 =
        UpdateHistory.diagnostics(
            "1.3.16", "마지막 확인", "v1.3.16", "627 KB", "PadFont-1.3.16.apk", "fp",
            histLinesV1316, "성공률 50%", "접힘 · 1건 표시", dlLinesV1316, "최근 1건 중 성공 1건 (100%)");
    check(diag12V1316.contains("\n다운로드 건수: " + countsV1316)
            && !diag11V1316.contains("다운로드 건수:")
            && diag11V1316.equals(
                UpdateHistory.diagnostics(
                    "1.3.16", "마지막 확인", "v1.3.16", "627 KB", "PadFont-1.3.16.apk", "fp",
                    histLinesV1316, "성공률 50%", "접힘 · 1건 표시", dlLinesV1316,
                    "최근 1건 중 성공 1건 (100%)", "")),
        "v1.3.16 diagnostics: the 12-argument report adds a download-counts line right after the stats while the 11-argument report is unchanged");

    // ---- v1.3.16 E. record-area compression + toggle (PadGuard v0.3.9 · PadCTS v1.3.18) ----
    List<UpdateHistory.Record> checksV1316 = new ArrayList<>();
    checksV1316.add(new UpdateHistory.Record(true, t0V1316, "", 100L));
    checksV1316.add(new UpdateHistory.Record(true, t0V1316 - 1L, "", 120L));
    checksV1316.add(new UpdateHistory.Record(false, t0V1316 - 2L, "timed out", 16000L));
    checksV1316.add(new UpdateHistory.Record(true, t0V1316 - 3L, "", 90L));
    checksV1316.add(new UpdateHistory.Record(false, t0V1316 - 4L, "HTTP 403 rate limit", 80L));
    List<DownloadHistory.Record> dlsV1316 = Arrays.asList(okRecV1316, canceledRecV1316, assetRecV1316);
    check(UpdateHistory.recordsCompressible(checksV1316, dlsV1316)
            && !UpdateHistory.recordsCompressible(checksV1316, dlsV1316.subList(0, 2))
            && !UpdateHistory.recordsCompressible(checksV1316.subList(0, 2), dlsV1316)
            && !UpdateHistory.recordsCompressible(null, dlsV1316),
        "v1.3.16 compression: the record area compresses only when BOTH the check history and the download history hold at least 3 valid records");
    check("확인 5건(성공률 60%) · 다운로드 3건(성공률 33%)".equals(UpdateHistory.recordsSummary(checksV1316, dlsV1316))
            && "확인 2건(성공률 50%) · 다운로드 2건(성공률 0%)"
                .equals(UpdateHistory.recordsSummary(
                    Arrays.asList(checksV1316.get(0), null, checksV1316.get(2)),
                    Arrays.asList(null, canceledRecV1316, assetRecV1316)))
            && "".equals(UpdateHistory.recordsSummary(null, null)),
        "v1.3.16 compression summary: 확인 N건(성공률 P%) · 다운로드 N건(성공률 P%) counts ok only as success and skips null records");
    check("기록 펼치기".equals(UpdateHistory.recordsToggleLabel(false))
            && "기록 접기".equals(UpdateHistory.recordsToggleLabel(true))
            && "기록 요약, 확인 5건 · 다운로드 3건, 기록 펼치기"
                .equals(UpdateHistory.recordsToggleA11y(checksV1316, dlsV1316, false))
            && "기록 요약, 확인 5건 · 다운로드 3건, 기록 접기"
                .equals(UpdateHistory.recordsToggleA11y(checksV1316, dlsV1316, true)),
        "v1.3.16 compression toggle: 기록 펼치기 / 기록 접기 with a TalkBack description carrying both counts");

    // ---- v1.3.16 F. unified [기록 요약] dialog body (PayCal v0.6.3) ----
    check("업데이트 기록 요약".equals(UpdateHistory.summaryDialogTitle())
            && "PadFont 1.3.16 업데이트 기록 요약".equals(UpdateHistory.summaryShareSubject("1.3.16"))
            && "PadFont 1.3.16 업데이트 기록 요약".equals(UpdateHistory.summaryShareSubject("v1.3.16")),
        "v1.3.16 summary dialog: title and share subject (a leading v is dropped)");
    String summaryBodyV1316 = UpdateHistory.summaryDialogBody(checksV1316, dlsV1316);
    String[] summaryLinesV1316 = summaryBodyV1316.split("\n");
    check("확인 기록 · 최근 5건 중 성공 3건 (60%)".equals(summaryLinesV1316[0])
            && "건수 · 성공 3 · 실패 2".equals(summaryLinesV1316[2])
            && "최신 확인 실패 · 시간 초과 (16초 예산)".equals(summaryLinesV1316[3])
            && "확인 실패 분류 · HTTP 403 1 · 시간 초과 1".equals(summaryLinesV1316[4])
            && summaryBodyV1316.contains("\n\n다운로드 기록 · 최근 3건 중 성공 1건 (33%) · 평균 159 ms")
            && summaryBodyV1316.contains("\n건수 · 성공 1 · 취소 1 · 실패 1")
            && summaryBodyV1316.endsWith(
                "\n최신 다운로드 실패 · 체크섬 파일 손상\n다운로드 실패 분류 · 체크섬 파일 손상 1"),
        "v1.3.16 · v1.3.20 · v1.3.24 summary dialog body: check rate · compact counts · newest check failure · class counts, then download stats · compact counts · newest download failure · class counts (v1.3.18 trend line under each stats line)");
    check("확인 기록 · 없음\n\n다운로드 기록 · 없음".equals(UpdateHistory.summaryDialogBody(null, null))
            && UpdateHistory.summaryDialogBody(
                    Arrays.asList(new UpdateHistory.Record(true, t0V1316, "")), null)
                .startsWith("확인 기록 · 최근 1건 중 성공 1건 (100%)\n건수 · 성공 1 · 실패 0\n최신 확인 실패 · 없음"),
        "v1.3.16 · v1.3.24 summary dialog body: a missing side or a side without failures says 없음 honestly; the compact counts line sits under the stats line");

    // ---- v1.3.16 G. download-history newest failure label (PayCal v0.6.3) ----
    // v1.3.17: the 전체/성공/실패 3-chip filter was widened to failure-class filters — the
    // v1.3.17 block below pins the seven keys, chips, visibleFilters and effectiveFilter.
    List<DownloadHistory.Record> filterRecsV1316 = Arrays.asList(okRecV1316, canceledRecV1316, assetRecV1316);
    check("체크섬 파일 손상".equals(DownloadHistory.newestFailureLabel(Arrays.asList(okRecV1316, canceledRecV1316, assetRecV1316)))
            && "".equals(DownloadHistory.newestFailureLabel(Arrays.asList(okRecV1316, canceledRecV1316)))
            && "".equals(DownloadHistory.newestFailureLabel(null)),
        "v1.3.16 download filter: newestFailureLabel skips ok / canceled rows and names the newest failure");

    // ---- v1.3.16 H. waiting-APK digest cache + NOFOLLOW (PayCal v0.6.3 · SmoothOS v0.5.7) ----
    File cacheDirV1316 = Files.createTempDirectory("padfont-v1316-cache").toFile();
    File cacheApkV1316 = new File(cacheDirV1316, "PadFont-1.3.16.apk");
    writeText(cacheApkV1316, "abcdef");
    AppUpdater.DigestCache digestCacheV1316 = new AppUpdater.DigestCache();
    String d1V1316 = digestCacheV1316.digest(cacheApkV1316);
    String d2V1316 = digestCacheV1316.digest(cacheApkV1316);
    String wantD1V1316 = AppUpdater.sha256Hex("abcdef".getBytes(StandardCharsets.UTF_8));
    check(wantD1V1316.equals(d1V1316) && d1V1316.equals(d2V1316)
            && digestCacheV1316.hits == 1 && digestCacheV1316.misses == 1,
        "v1.3.16 digest cache: the first call hashes the file, a second call with the same path · size · mtime reuses the digest without hashing");
    writeText(cacheApkV1316, "abcdefgh");
    String d3V1316 = digestCacheV1316.digest(cacheApkV1316);
    check(!d1V1316.equals(d3V1316)
            && AppUpdater.sha256Hex("abcdefgh".getBytes(StandardCharsets.UTF_8)).equals(d3V1316)
            && digestCacheV1316.misses == 2,
        "v1.3.16 digest cache: a changed file (new size) is hashed again");
    digestCacheV1316.clear();
    check(digestCacheV1316.digest(cacheApkV1316).equals(d3V1316) && digestCacheV1316.misses == 3,
        "v1.3.16 digest cache: clear() drops the remembered digest (after a new download or [파일 지우기])");
    File targetV1316 = new File(cacheDirV1316, "target.bin");
    writeText(targetV1316, "secret-target");
    File linkV1316 = new File(cacheDirV1316, "link.apk");
    boolean linkMadeV1316 = false;
    try {
      Files.createSymbolicLink(linkV1316.toPath(), targetV1316.toPath());
      linkMadeV1316 = true;
    } catch (Exception ignored) {
    }
    if (linkMadeV1316) {
      boolean linkThrewV1316 = false;
      try {
        AppUpdater.sha256Hex(linkV1316);
      } catch (IOException e) {
        linkThrewV1316 = true;
      }
      int missesBeforeV1316 = digestCacheV1316.misses;
      check(linkThrewV1316
              && AppUpdater.isSymlink(linkV1316)
              && !AppUpdater.isRegularNoFollow(linkV1316)
              && "".equals(digestCacheV1316.digest(linkV1316))
              && digestCacheV1316.misses == missesBeforeV1316,
          "v1.3.16 NOFOLLOW: sha256Hex(File) refuses a symbolic link and the digest cache neither hashes nor caches it");
    } else {
      check(true, "v1.3.16 NOFOLLOW: symbolic links unavailable on this filesystem (skipped)");
    }

    // ==================================================================== v1.3.17
    // ---- v1.3.17 A. failure-class download filters (PadCTS v1.3.19 · PayCal v0.6.3 parity) ----
    DownloadHistory.Record http403RecV1317 =
        new DownloadHistory.Record("failed", t0V1316 + 10L, 88L, "", "HTTP 403 rate limit");
    DownloadHistory.Record timeoutRecV1317 =
        new DownloadHistory.Record("failed", t0V1316 + 20L, 210L, "", "connect timed out");
    DownloadHistory.Record spaceRecV1317 =
        new DownloadHistory.Record("space", t0V1316 + 30L, 40L, "", "No space left on device");
    DownloadHistory.Record spaceTextRecV1317 =
        new DownloadHistory.Record("failed", t0V1316 + 35L, 41L, "", "write failed: ENOSPC No space left on device");
    DownloadHistory.Record checksumRecV1317 =
        new DownloadHistory.Record("sha", t0V1316 + 40L, 101L, "", "SHA-256 mismatch");
    DownloadHistory.Record digestRecV1317 =
        new DownloadHistory.Record("sha", t0V1316 + 50L, 55L, "", "digest-disagree");
    DownloadHistory.Record untokenedShaRecV1317 =
        new DownloadHistory.Record("sha", t0V1316 + 60L, 66L, "", "weird failure text");
    DownloadHistory.Record offlineRecV1317 =
        new DownloadHistory.Record("failed", t0V1316 + 70L, 70L, "", "unable to resolve host api.github.com");
    check("".equals(DownloadHistory.failureClassOf(okRecV1316))
            && "".equals(DownloadHistory.failureClassOf(canceledRecV1316))
            && "".equals(DownloadHistory.failureClassOf(null))
            && "http403".equals(DownloadHistory.failureClassOf(http403RecV1317))
            && "timeout".equals(DownloadHistory.failureClassOf(timeoutRecV1317))
            && "space".equals(DownloadHistory.failureClassOf(spaceRecV1317))
            && "space".equals(DownloadHistory.failureClassOf(spaceTextRecV1317))
            && "checksum".equals(DownloadHistory.failureClassOf(checksumRecV1317))
            && "checksum".equals(DownloadHistory.failureClassOf(digestRecV1317))
            && "checksum".equals(DownloadHistory.failureClassOf(untokenedShaRecV1317))
            && "shaasset".equals(DownloadHistory.failureClassOf(assetRecV1316))
            && "http5xx".equals(DownloadHistory.failureClassOf(http503RecV1316))
            && "other".equals(DownloadHistory.failureClassOf(offlineRecV1317)),
        "v1.3.17 · v1.3.18 failureClassOf: space · damaged checksum file (sha-asset) · checksum/API digest mismatch (and untokened sha) · HTTP 403 · timeout — ok/cancel have no class; v1.3.18 sends HTTP 503 to http5xx and offline to other so every failure has exactly one class");
    check(DownloadHistory.filterCount() == 10
            && "all".equals(DownloadHistory.filterKeyAt(0))
            && "ok".equals(DownloadHistory.filterKeyAt(1))
            && "http403".equals(DownloadHistory.filterKeyAt(2))
            && "http5xx".equals(DownloadHistory.filterKeyAt(3))
            && "timeout".equals(DownloadHistory.filterKeyAt(4))
            && "checksum".equals(DownloadHistory.filterKeyAt(5))
            && "shaasset".equals(DownloadHistory.filterKeyAt(6))
            && "space".equals(DownloadHistory.filterKeyAt(7))
            && "tls".equals(DownloadHistory.filterKeyAt(8))
            && "other".equals(DownloadHistory.filterKeyAt(9))
            && "".equals(DownloadHistory.filterKeyAt(-1))
            && "".equals(DownloadHistory.filterKeyAt(10))
            && DownloadHistory.isFilterKey("http403") && DownloadHistory.isFilterKey("all")
            && DownloadHistory.isFilterKey("http5xx") && DownloadHistory.isFilterKey("other")
            && !DownloadHistory.isFilterKey("fail") && !DownloadHistory.isFilterKey("HTTP403")
            && !DownloadHistory.isFilterKey(null) && !DownloadHistory.isFilterKey("")
            && "all".equals(DownloadHistory.normalizeFilter("bogus"))
            && "all".equals(DownloadHistory.normalizeFilter(null))
            && "all".equals(DownloadHistory.normalizeFilter("fail"))
            && "ok".equals(DownloadHistory.normalizeFilter(" ok "))
            && "http403".equals(DownloadHistory.normalizeFilter("http403"))
            && "http5xx".equals(DownloadHistory.normalizeFilter("http5xx"))
            && "other".equals(DownloadHistory.normalizeFilter(" other "))
            && "전체".equals(DownloadHistory.filterLabel("all"))
            && "성공".equals(DownloadHistory.filterLabel("ok"))
            && "HTTP 403".equals(DownloadHistory.filterLabel("http403"))
            && "HTTP 5xx".equals(DownloadHistory.filterLabel("http5xx"))
            && "시간 초과".equals(DownloadHistory.filterLabel("timeout"))
            && "체크섬 불일치".equals(DownloadHistory.filterLabel("checksum"))
            && "체크섬 파일 손상".equals(DownloadHistory.filterLabel("shaasset"))
            && "저장 공간 부족".equals(DownloadHistory.filterLabel("space"))
            && "그 밖의 실패".equals(DownloadHistory.filterLabel("other")),
        "v1.3.17 · v1.3.18 filter keys: nine exact keys (all · ok · http403 · http5xx · timeout · checksum · shaasset · space · other), the retired v1.3.16 'fail' falls back to 전체, and every class has a Korean label");
    List<DownloadHistory.Record> classRecsV1317 =
        Arrays.asList(http403RecV1317, timeoutRecV1317, assetRecV1316);
    check("전체 3".equals(DownloadHistory.chipLabel("all", classRecsV1317))
            && "성공 0".equals(DownloadHistory.chipLabel("ok", classRecsV1317))
            && "HTTP 403 1".equals(DownloadHistory.chipLabel("http403", classRecsV1317))
            && "시간 초과 1".equals(DownloadHistory.chipLabel("timeout", classRecsV1317))
            && "체크섬 파일 손상 1".equals(DownloadHistory.chipLabel("shaasset", classRecsV1317))
            && "저장 공간 부족 0".equals(DownloadHistory.chipLabel("space", classRecsV1317))
            && DownloadHistory.filter(classRecsV1317, "http403").size() == 1
            && DownloadHistory.filter(classRecsV1317, "http403").get(0) == http403RecV1317
            && DownloadHistory.filter(classRecsV1317, "shaasset").size() == 1
            && DownloadHistory.filter(classRecsV1317, "space").isEmpty()
            && DownloadHistory.filter(classRecsV1317, "bogus").size() == 3
            && DownloadHistory.filter(classRecsV1317, "fail").size() == 3
            && DownloadHistory.filter(Arrays.asList(okRecV1316, canceledRecV1316, http403RecV1317), "ok").size() == 1
            && DownloadHistory.filter(Arrays.asList(okRecV1316, canceledRecV1316, http403RecV1317), "http403").size() == 1
            && DownloadHistory.filter(null, "ok").isEmpty()
            && DownloadHistory.filter(Arrays.asList(okRecV1316, canceledRecV1316, assetRecV1316, http403RecV1317, timeoutRecV1317), "all").size() == 5
            && DownloadHistory.countFilter(Arrays.asList(okRecV1316, canceledRecV1316, http403RecV1317), "http403") == 1,
        "v1.3.17 · v1.3.19 filter/count: only records of the selected failure class (or ok) are kept, up to the newest 10 records; counts carry the class label");
    check(Arrays.asList("all", "ok", "http403", "timeout", "shaasset")
                .equals(DownloadHistory.visibleFilters(classRecsV1317, "all"))
            && Arrays.asList("all", "ok", "http403", "timeout", "shaasset")
                .equals(DownloadHistory.visibleFilters(classRecsV1317, "space"))
            && Arrays.asList("all", "ok").equals(DownloadHistory.visibleFilters(Arrays.asList(okRecV1316), "all"))
            && Arrays.asList("all", "ok", "checksum")
                .equals(DownloadHistory.visibleFilters(Arrays.asList(checksumRecV1317), "all"))
            && DownloadHistory.visibleFilters(null, null).equals(Arrays.asList("all", "ok")),
        "v1.3.17 · v1.3.19 visibleFilters: 전체 and 성공 always, only failure classes with a record are drawn, and a selected 0-count class (or a filter restored on an empty history) is not drawn as an orphan chip");
    check("http403".equals(DownloadHistory.effectiveFilter("http403", classRecsV1317))
            && "all".equals(DownloadHistory.effectiveFilter("space", classRecsV1317))
            && "all".equals(DownloadHistory.effectiveFilter("fail", classRecsV1317))
            && "all".equals(DownloadHistory.effectiveFilter(null, classRecsV1317))
            && "all".equals(DownloadHistory.effectiveFilter("all", null))
            && "http403".equals(DownloadHistory.effectiveFilter("http403", null))
            && "http403".equals(DownloadHistory.effectiveFilter("http403", Arrays.<DownloadHistory.Record>asList()))
            && "ok".equals(DownloadHistory.effectiveFilter("ok", classRecsV1317))
            && "ok".equals(DownloadHistory.effectiveFilter("ok", Arrays.asList(okRecV1316)))
            && "timeout".equals(DownloadHistory.effectiveFilter("timeout", Arrays.asList(http403RecV1317, timeoutRecV1317))),
        "v1.3.17 effectiveFilter: a failure-class filter whose records rotated out falls back to 전체, while 전체 and 성공 (always-visible chips) keep the user's choice");
    check("다운로드 기록 (최근 3건)".equals(DownloadHistory.filteredTitle("all", classRecsV1317))
            && "다운로드 기록 · HTTP 403 1건 / 전체 3건".equals(DownloadHistory.filteredTitle("http403", classRecsV1317))
            && "다운로드 기록 · 성공 0건 / 전체 3건".equals(DownloadHistory.filteredTitle("ok", classRecsV1317))
            && "".equals(DownloadHistory.emptyFilterText("all"))
            && "".equals(DownloadHistory.emptyFilterText(null))
            && "• HTTP 403 기록이 없습니다".equals(DownloadHistory.emptyFilterText("http403"))
            && "• 성공 기록이 없습니다".equals(DownloadHistory.emptyFilterText("ok")),
        "v1.3.17 filteredTitle/emptyFilterText: the title names the selected class with its count over the stored total and an empty filter says which class is empty");
    check(DownloadHistory.newestFailure(Arrays.asList(okRecV1316, canceledRecV1316, assetRecV1316)) == assetRecV1316
            && DownloadHistory.newestFailure(Arrays.asList(http403RecV1317, timeoutRecV1317)) == http403RecV1317
            && DownloadHistory.newestFailure(Arrays.asList(okRecV1316, canceledRecV1316)) == null
            && DownloadHistory.newestFailure(null) == null
            && DownloadHistory.isNewestFailure(http403RecV1317, Arrays.asList(http403RecV1317, timeoutRecV1317))
            && !DownloadHistory.isNewestFailure(timeoutRecV1317, Arrays.asList(http403RecV1317, timeoutRecV1317))
            && DownloadHistory.isNewestFailure(assetRecV1316, Arrays.asList(okRecV1316, canceledRecV1316, assetRecV1316))
            && !DownloadHistory.isNewestFailure(okRecV1316, Arrays.asList(okRecV1316, assetRecV1316))
            && !DownloadHistory.isNewestFailure(null, Arrays.asList(assetRecV1316))
            && !DownloadHistory.isNewestFailure(assetRecV1316, null),
        "v1.3.17 newestFailure/isNewestFailure: only the newest failed record (first failure in newest-first order) is offered [다시 다운로드]");

    // ---- v1.3.17 B. waiting-APK signing-key line in the success detail (PadCTS v1.3.19 · PayCal v0.6.3) ----
    check(AppUpdater.isShortFingerprint("408e290b\u2026fd239d")
            && AppUpdater.isShortFingerprint(" 408E290B\u2026FD239D ")
            && !AppUpdater.isShortFingerprint("408e290b\u2026fd239")
            && !AppUpdater.isShortFingerprint("408e290b\u2026fd239dd")
            && !AppUpdater.isShortFingerprint("408e290b...fd239d")
            && !AppUpdater.isShortFingerprint("\u2026fd239d408e290b")
            && !AppUpdater.isShortFingerprint("408e290g\u2026fd239d")
            && !AppUpdater.isShortFingerprint("408e290bda558fecf8bf5031134cba5d64ac4d55b7aa29ee6cae21c908fd239d")
            && !AppUpdater.isShortFingerprint("")
            && !AppUpdater.isShortFingerprint(null)
            && AppUpdater.isShortFingerprint(AppUpdater.shortFingerprint(
                "408e290bda558fecf8bf5031134cba5d64ac4d55b7aa29ee6cae21c908fd239d")),
        "v1.3.17 isShortFingerprint: only the 8…6 hex shape shortFingerprint produces (15 chars, U+2026 at index 8) is accepted");
    check("대기 APK 서명 키 · 408e290b\u2026fd239d · 일치".equals(
                DownloadHistory.signerLine("408e290b\u2026fd239d", AppUpdater.SIGNER_MATCH))
            && "대기 APK 서명 키 · 408e290b\u2026fd239d · 불일치".equals(
                DownloadHistory.signerLine("408E290B\u2026FD239D", AppUpdater.SIGNER_MISMATCH))
            && "대기 APK 서명 키 · 408e290b\u2026fd239d · 확인 불가".equals(
                DownloadHistory.signerLine("408e290b\u2026fd239d", AppUpdater.SIGNER_UNKNOWN))
            && "대기 APK 서명 키 · 408e290b\u2026fd239d · 확인 불가".equals(
                DownloadHistory.signerLine("408e290b\u2026fd239d", 99))
            && "".equals(DownloadHistory.signerLine("", AppUpdater.SIGNER_MATCH))
            && "".equals(DownloadHistory.signerLine(null, AppUpdater.SIGNER_MATCH))
            && "".equals(DownloadHistory.signerLine("408e290bda558fecf8bf5031134cba5d64ac4d55b7aa29ee6cae21c908fd239d", AppUpdater.SIGNER_MATCH))
            && "".equals(DownloadHistory.signerLine("evil", AppUpdater.SIGNER_MATCH)),
        "v1.3.17 signerLine: 대기 APK 서명 키 · 408e290b…fd239d · 일치/불일치/확인 불가 (upper-case lowered, bad shapes empty)");
    String pendingShaV1317 = "3c99f80a4cfc4c89f38379b8d714ac625d4d7a32563c5735a27f7fc121251e64";
    String okDetail5V1317 =
        DownloadHistory.detailMessage(okRecV1316, "12-30 10:00", "PadFont-1.3.17.apk", 639102L, pendingShaV1317);
    String okDetail7V1317 =
        DownloadHistory.detailMessage(
            okRecV1316, "12-30 10:00", "PadFont-1.3.17.apk", 639102L, pendingShaV1317,
            "408e290b\u2026fd239d", AppUpdater.SIGNER_MATCH);
    check(!okDetail5V1317.contains("서명 키")
            && okDetail7V1317.startsWith(okDetail5V1317)
            && okDetail7V1317.equals(okDetail5V1317 + "\n대기 APK 서명 키 · 408e290b\u2026fd239d · 일치")
            && okDetail7V1317.contains("받아 둔 업데이트 파일 · PadFont-1.3.17.apk · 639.10 KB · SHA-256 3c99f80a4cfc…")
            && DownloadHistory.detailMessage(
                    okRecV1316, "12-30 10:00", "PadFont-1.3.17.apk", 639102L, pendingShaV1317, "", AppUpdater.SIGNER_MATCH)
                .equals(okDetail5V1317)
            && DownloadHistory.detailMessage(
                    okRecV1316, "12-30 10:00", "", 0L, "", "408e290b\u2026fd239d", AppUpdater.SIGNER_MATCH)
                .equals(DownloadHistory.detailMessage(okRecV1316, "12-30 10:00", "", 0L, "")),
        "v1.3.17 detailMessage (7-arg): the waiting APK's signing-key line sits under the pending-file block of the success detail; a missing fingerprint or pending file keeps the 5-arg / 2-arg body");
    String failDetail7V1317 =
        DownloadHistory.detailMessage(
            checksumRecV1317, "12-30 10:00", "PadFont-1.3.17.apk", 639102L, pendingShaV1317,
            "408e290b\u2026fd239d", AppUpdater.SIGNER_MISMATCH);
    check(failDetail7V1317.contains("체크섬 불일치")
            && failDetail7V1317.endsWith("\n대기 APK 서명 키 · 408e290b\u2026fd239d · 불일치")
            && "".equals(DownloadHistory.detailMessage(
                canceledRecV1316, "12-30 10:00", "PadFont-1.3.17.apk", 639102L, pendingShaV1317,
                "408e290b\u2026fd239d", AppUpdater.SIGNER_MATCH)),
        "v1.3.17 detailMessage (7-arg): a failed record with a waiting file also names the signing key; a canceled record stays unopenable (empty body)");

    // ---- v1.3.17 C. waiting-APK signer cache (SignerCache) + NOFOLLOW ----
    File signerDirV1317 = Files.createTempDirectory("padfont-v1317-signer").toFile();
    File signerApkV1317 = new File(signerDirV1317, "PadFont-1.3.17.apk");
    writeText(signerApkV1317, "pk-signer-test");
    AppUpdater.SignerCache signerCacheV1317 = new AppUpdater.SignerCache();
    boolean freshMatchV1317 = signerCacheV1317.matches(signerApkV1317);
    signerCacheV1317.store(signerApkV1317, "408E290B\u2026FD239D", AppUpdater.SIGNER_MATCH);
    boolean secondMatchV1317 = signerCacheV1317.matches(signerApkV1317);
    check(!freshMatchV1317 && secondMatchV1317
            && signerCacheV1317.hits == 1 && signerCacheV1317.misses == 1
            && "408e290b\u2026fd239d".equals(signerCacheV1317.fingerprint())
            && signerCacheV1317.state() == AppUpdater.SIGNER_MATCH,
        "v1.3.17 SignerCache: the first lookup misses, a store records the lower-cased fingerprint + state, and the next lookup with the same path · size · mtime is reused (hits=1 misses=1)");
    signerCacheV1317.store(signerApkV1317, "not-a-fingerprint", 77);
    check("".equals(signerCacheV1317.fingerprint()) && signerCacheV1317.state() == AppUpdater.SIGNER_UNKNOWN
            && signerCacheV1317.matches(signerApkV1317) && signerCacheV1317.hits == 2 && signerCacheV1317.misses == 2,
        "v1.3.17 SignerCache: a malformed fingerprint is stored as \"\" and an unknown state number as SIGNER_UNKNOWN (the same key still matches)");
    signerCacheV1317.store(signerApkV1317, "408e290b\u2026fd239d", AppUpdater.SIGNER_MISMATCH);
    writeText(signerApkV1317, "pk-signer-test-changed");
    check(!signerCacheV1317.matches(signerApkV1317)
            && "".equals(signerCacheV1317.fingerprint())
            && signerCacheV1317.state() == AppUpdater.SIGNER_UNKNOWN
            && signerCacheV1317.hits == 2 && signerCacheV1317.misses == 3,
        "v1.3.17 SignerCache: a changed file (new size) no longer matches the remembered key and clears the stale fingerprint/state");
    signerCacheV1317.store(signerApkV1317, "408e290b\u2026fd239d", AppUpdater.SIGNER_MATCH);
    signerCacheV1317.clear();
    check(!signerCacheV1317.matches(signerApkV1317)
            && "".equals(signerCacheV1317.fingerprint())
            && signerCacheV1317.state() == AppUpdater.SIGNER_UNKNOWN,
        "v1.3.17 SignerCache: clear() drops the remembered fingerprint and state (new download · [파일 지우기] · no waiting APK)");
    signerCacheV1317.store(signerApkV1317, "408e290b\u2026fd239d", AppUpdater.SIGNER_MATCH);
    File missingApkV1317 = new File(signerDirV1317, "missing.apk");
    boolean missingMatchV1317 = signerCacheV1317.matches(missingApkV1317);
    check(!missingMatchV1317 && "".equals(signerCacheV1317.fingerprint())
            && signerCacheV1317.state() == AppUpdater.SIGNER_UNKNOWN
            && !signerCacheV1317.matches(null)
            && "".equals(AppUpdater.SignerCache.cacheKey(null)),
        "v1.3.17 SignerCache: a missing file (or null) never matches and clears the returned values");
    signerCacheV1317.store(signerApkV1317, "408e290b\u2026fd239d", AppUpdater.SIGNER_MATCH);
    File signerLinkV1317 = new File(signerDirV1317, "link.apk");
    boolean signerLinkMadeV1317 = false;
    try {
      Files.createSymbolicLink(signerLinkV1317.toPath(), signerApkV1317.toPath());
      signerLinkMadeV1317 = true;
    } catch (Exception ignored) {
    }
    if (signerLinkMadeV1317) {
      int missesBeforeV1317 = signerCacheV1317.misses;
      check(!signerCacheV1317.matches(signerLinkV1317)
              && "".equals(AppUpdater.SignerCache.cacheKey(signerLinkV1317))
              && "".equals(signerCacheV1317.fingerprint()),
          "v1.3.17 SignerCache NOFOLLOW: a symbolic link never matches (key empty) and clears the remembered entry");
      signerCacheV1317.store(signerLinkV1317, "408e290b\u2026fd239d", AppUpdater.SIGNER_MATCH);
      check(!signerCacheV1317.matches(signerLinkV1317)
              && signerCacheV1317.misses == missesBeforeV1317
              && "".equals(signerCacheV1317.fingerprint()),
          "v1.3.17 SignerCache NOFOLLOW: storing a symbolic link is refused (nothing cached, misses unchanged)");
    } else {
      check(true, "v1.3.17 SignerCache NOFOLLOW: symbolic links unavailable on this filesystem (skipped)");
      check(true, "v1.3.17 SignerCache NOFOLLOW: symbolic links unavailable on this filesystem (skipped)");
    }
    String updSrcV1317 = read("src/dev/warage/padfont/AppUpdater.java");
    String mainV1317 = read("src/dev/warage/padfont/MainActivity.java");
    String dlSrcV1317 = read("src/dev/warage/padfont/DownloadHistory.java");
    String backupSrcV1317 = read("src/dev/warage/padfont/PrefsBackup.java");
    check(updSrcV1317.contains("public static final class SignerCache {")
            && updSrcV1317.contains("public static boolean isShortFingerprint(String s) {")
            && dlSrcV1317.contains("public static String signerLine(String fingerprint, int signerState) {")
            && dlSrcV1317.contains("String pendingFingerprint,\n      int signerState) {")
            && dlSrcV1317.contains("public static String failureClassOf(Record rec) {")
            && dlSrcV1317.contains("public static List<String> visibleFilters(List<Record> records, String selected) {")
            && dlSrcV1317.contains("public static String effectiveFilter(String saved, List<Record> records) {")
            && dlSrcV1317.contains("public static boolean isNewestFailure(Record rec, List<Record> records) {")
            && dlSrcV1317.contains("public static String filteredTitle(String filter, List<Record> records) {")
            && dlSrcV1317.contains("public static String emptyFilterText(String filter) {")
            && !dlSrcV1317.contains("FILTER_FAIL") && !dlSrcV1317.contains("import android")
            && mainV1317.contains("private static final AppUpdater.SignerCache pendingSignerCache = new AppUpdater.SignerCache();")
            && mainV1317.contains("final boolean signerHit = pendingSignerCache.matches(apk);")
            && mainV1317.contains("pendingSignerCache.store(apk, signerFp, signer);")
            && mainV1317.contains("private String installedSignerFingerprints() {")
            && mainV1317.contains("private static volatile String installedSignerFingerprintsCache = \"\";")
            && backupSrcV1317.contains("public static final String RECORDS_OPEN_KEY = \"update_records_open\";")
            && backupSrcV1317.contains("public static final String DL_FILTER_KEY = \"update_download_history_filter\";")
            && backupSrcV1317.contains("public static boolean isValidDownloadFilter(String filter) {"),
        "v1.3.17 source: failure-class filters + signer line in pure-Java DownloadHistory, SignerCache/isShortFingerprint in AppUpdater, the signer cache + installed-fingerprint cache in MainActivity, and the two new PrefsBackup keys");
    for (String key : new String[] {"update_dl_class_http_403", "update_dl_class_timeout", "update_dl_class_checksum",
        "update_dl_class_sha_asset", "update_dl_class_space", "update_dl_signer_line"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key) && !Lang.t("en", key).equals(key)
              && !Lang.t("zh", key).equals(key) && !Lang.t("ja", key).equals(key)
              && !Lang.t("ru", key).equals(key) && !Lang.t("th", key).equals(key),
          "v1.3.17: Lang has the 6-language string " + key);
    }

    // ==================================================================== v1.3.18
    // ---- v1.3.18 A. HTTP 5xx + 그 밖의 실패 failure classes (PadCTS v1.3.20 parity) ----
    long t0V1318 = 1_790_030_000_000L;
    DownloadHistory.Record http500RecV1318 =
        new DownloadHistory.Record("failed", t0V1318 + 1L, 90L, "", "HTTP 500 Internal Server Error");
    DownloadHistory.Record http503RecV1318 =
        new DownloadHistory.Record("failed", t0V1318 + 2L, 91L, "", "HTTP 503 Service Unavailable");
    DownloadHistory.Record http599RecV1318 =
        new DownloadHistory.Record("failed", t0V1318 + 3L, 92L, "", "HTTP 599 custom");
    DownloadHistory.Record http503timeoutRecV1318 =
        new DownloadHistory.Record("failed", t0V1318 + 4L, 93L, "", "HTTP 503 / connect timed out");
    DownloadHistory.Record http404RecV1318 =
        new DownloadHistory.Record("failed", t0V1318 + 5L, 94L, "", "HTTP 404 Not Found");
    DownloadHistory.Record offlineRecV1318 =
        new DownloadHistory.Record("failed", t0V1318 + 6L, 95L, "", "Unable to resolve host \"api.github.com\"");
    DownloadHistory.Record tlsRecV1318 =
        new DownloadHistory.Record("failed", t0V1318 + 7L, 96L, "", "SSL handshake failed");
    DownloadHistory.Record blockedRecV1318 =
        new DownloadHistory.Record("failed", t0V1318 + 8L, 97L, "", "disallowed download url");
    DownloadHistory.Record unknownRecV1318 =
        new DownloadHistory.Record("failed", t0V1318 + 9L, 98L, "", "something odd happened");
    check("http5xx".equals(DownloadHistory.failureClassOf(http500RecV1318))
            && "http5xx".equals(DownloadHistory.failureClassOf(http503RecV1318))
            && "http5xx".equals(DownloadHistory.failureClassOf(http599RecV1318))
            && "http5xx".equals(DownloadHistory.failureClassOf(http503timeoutRecV1318))
            && "http403".equals(DownloadHistory.failureClassOf(http403RecV1317))
            && "other".equals(DownloadHistory.failureClassOf(http404RecV1318))
            && "other".equals(DownloadHistory.failureClassOf(offlineRecV1318))
            && "tls".equals(DownloadHistory.failureClassOf(tlsRecV1318))
            && "other".equals(DownloadHistory.failureClassOf(blockedRecV1318))
            && "other".equals(DownloadHistory.failureClassOf(unknownRecV1318))
            && "timeout".equals(DownloadHistory.failureClassOf(timeoutRecV1317))
            && "checksum".equals(DownloadHistory.failureClassOf(checksumRecV1317))
            && "shaasset".equals(DownloadHistory.failureClassOf(assetRecV1316))
            && "space".equals(DownloadHistory.failureClassOf(spaceRecV1317))
            && "".equals(DownloadHistory.failureClassOf(okRecV1316))
            && "".equals(DownloadHistory.failureClassOf(canceledRecV1316)),
        "v1.3.18 failureClassOf: HTTP 500/503/599 → http5xx (even with a timeout phrase — HTTP wins), 404 · offline · TLS · blocked · unknown → other, and every failure lands in exactly one class");
    List<DownloadHistory.Record> classRecsV1318 =
        Arrays.asList(http503RecV1318, offlineRecV1318, assetRecV1316);
    check("HTTP 5xx 1".equals(DownloadHistory.chipLabel("http5xx", classRecsV1318))
            && "그 밖의 실패 1".equals(DownloadHistory.chipLabel("other", classRecsV1318))
            && "HTTP 403 0".equals(DownloadHistory.chipLabel("http403", classRecsV1318))
            && DownloadHistory.filter(classRecsV1318, "http5xx").size() == 1
            && DownloadHistory.filter(classRecsV1318, "http5xx").get(0) == http503RecV1318
            && DownloadHistory.filter(classRecsV1318, "other").size() == 1
            && DownloadHistory.filter(classRecsV1318, "other").get(0) == offlineRecV1318
            && DownloadHistory.countFilter(classRecsV1318, "http5xx") == 1
            && Arrays.asList("all", "ok", "http5xx", "shaasset", "other")
                .equals(DownloadHistory.visibleFilters(classRecsV1318, "all"))
            && Arrays.asList("all", "ok", "http5xx", "shaasset", "other")
                .equals(DownloadHistory.visibleFilters(classRecsV1318, "space"))
            && "다운로드 기록 · HTTP 5xx 1건 / 전체 3건"
                .equals(DownloadHistory.filteredTitle("http5xx", classRecsV1318))
            && "다운로드 기록 · 그 밖의 실패 1건 / 전체 3건"
                .equals(DownloadHistory.filteredTitle("other", classRecsV1318))
            && "• HTTP 5xx 기록이 없습니다".equals(DownloadHistory.emptyFilterText("http5xx"))
            && "• 그 밖의 실패 기록이 없습니다".equals(DownloadHistory.emptyFilterText("other"))
            && "http5xx".equals(DownloadHistory.effectiveFilter("http5xx", classRecsV1318))
            && "other".equals(DownloadHistory.effectiveFilter("other", classRecsV1318))
            && "all".equals(DownloadHistory.effectiveFilter("checksum", classRecsV1318))
            && "other".equals(DownloadHistory.effectiveFilter("other", Arrays.<DownloadHistory.Record>asList())),
        "v1.3.18 chips/filters: HTTP 5xx and 그 밖의 실패 get their own chips · counts · titles · empty captions, and a rotated-out class falls back to 전체");

    // ---- v1.3.18 B. success-rate trend line in [기록 요약] (PadCTS v1.3.20 · PayCal v0.6.4 parity) ----
    DownloadHistory.Record dlOkV1318 =
        new DownloadHistory.Record("ok", t0V1318 + 20L, 100L, "PadFont-1.3.18.apk", "");
    DownloadHistory.Record dlTimeoutV1318 =
        new DownloadHistory.Record("failed", t0V1318 + 21L, 200L, "", "connect timed out");
    DownloadHistory.Record dlFailV1318 =
        new DownloadHistory.Record("failed", t0V1318 + 22L, 300L, "", "HTTP 403 rate limit");
    check("성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)".equals(
                DownloadHistory.trendLine(Arrays.asList(dlOkV1318, dlTimeoutV1318, dlOkV1318)))
            && "성공률 추세 · 이전 2건 100% → 최신 1건 0% (하락)".equals(
                DownloadHistory.trendLine(Arrays.asList(dlTimeoutV1318, dlOkV1318, dlOkV1318)))
            && "성공률 추세 · 이전 1건 0% → 최신 1건 0% (유지)".equals(
                DownloadHistory.trendLine(Arrays.asList(dlFailV1318, dlTimeoutV1318)))
            && "성공률 추세 · 이전 1건 100% → 최신 1건 100% (유지)".equals(
                DownloadHistory.trendLine(Arrays.asList(dlOkV1318, dlOkV1318)))
            && "".equals(DownloadHistory.trendLine(Arrays.asList(dlOkV1318)))
            && "".equals(DownloadHistory.trendLine(null))
            && "".equals(DownloadHistory.trendLine(Arrays.asList((DownloadHistory.Record) null, dlOkV1318)))
            && DownloadHistory.trendLine(trendWindowV1319(t0V1318))
                .startsWith("성공률 추세 · 이전 9건 0% → 최신 1건 100% (상승)"),
        "v1.3.18 DownloadHistory.trendLine: compares the newest record with the older ones (up · down · same), skips null / <2 records and stays inside the 10-record window (v1.3.19)");
    List<UpdateHistory.Record> checkTrendUpV1318 =
        Arrays.asList(
            new UpdateHistory.Record(true, t0V1318 + 30L, "", 100L),
            new UpdateHistory.Record(false, t0V1318 + 31L, "timed out", 16000L),
            new UpdateHistory.Record(true, t0V1318 + 32L, "", 120L));
    List<UpdateHistory.Record> checkTrendDownV1318 =
        Arrays.asList(
            new UpdateHistory.Record(false, t0V1318 + 33L, "HTTP 403 rate limit", 80L),
            new UpdateHistory.Record(true, t0V1318 + 34L, "", 100L));
    check("확인 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)".equals(
                UpdateHistory.checkTrendLine(checkTrendUpV1318))
            && "확인 성공률 추세 · 이전 1건 100% → 최신 1건 0% (하락)".equals(
                UpdateHistory.checkTrendLine(checkTrendDownV1318))
            && "확인 성공률 추세 · 이전 1건 0% → 최신 1건 0% (유지)".equals(
                UpdateHistory.checkTrendLine(
                    Arrays.asList(
                        new UpdateHistory.Record(false, t0V1318 + 35L, "HTTP 403", 80L),
                        new UpdateHistory.Record(false, t0V1318 + 36L, "timed out", 100L))))
            && "".equals(UpdateHistory.checkTrendLine(
                Arrays.asList(new UpdateHistory.Record(true, t0V1318 + 37L, "", 100L))))
            && "".equals(UpdateHistory.checkTrendLine(null)),
        "v1.3.18 UpdateHistory.checkTrendLine: 확인 성공률 추세 · 이전 N건 P% → 최신 1건 P% (상승/하락/유지), empty under two records");
    String trendBodyV1318 =
        UpdateHistory.summaryDialogBody(checkTrendUpV1318, Arrays.asList(dlOkV1318, dlTimeoutV1318, dlFailV1318));
    String[] trendLinesV1318 = trendBodyV1318.split("\n");
    check(trendBodyV1318.startsWith("확인 기록 · 최근 3건 중 성공 2건 (67%)\n")
            && trendLinesV1318[1].equals("확인 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)")
            && trendLinesV1318[2].equals("건수 · 성공 2 · 실패 1")
            && trendLinesV1318[3].equals("최신 확인 실패 · 시간 초과 (16초 예산)")
            && trendBodyV1318.contains("\n\n다운로드 기록 · 최근 3건 중 성공 1건 (33%) · 평균 200 ms\n")
            && trendBodyV1318.contains("\n성공률 추세 · 이전 2건 0% → 최신 1건 100% (상승)\n건수 · 성공 1 · 취소 0 · 실패 2\n최신 다운로드 실패 · 시간 초과 (16초 예산)")
            && "".equals(UpdateHistory.checkTrendLine(Arrays.asList(
                    new UpdateHistory.Record(true, t0V1318, "", 100L), null))),
        "v1.3.18 summaryDialogBody: the trend line sits right under each side's stats line and above its newest failure; a side with one record gets no trend line");
    for (String[] tr : new String[][] {
        {"ko", "상승", "하락", "유지", "HTTP 5xx", "그 밖의 실패", "확인 기록 지우기", "다운로드 기록 지우기"},
        {"en", "Up", "Down", "Same", "HTTP 5xx", "Other failures", "Clear check records", "Clear download records"},
        {"zh", "上升", "下降", "持平", "HTTP 5xx", "其他失败", "清空检查记录", "清空下载记录"},
        {"ja", "上昇", "下降", "維持", "HTTP 5xx", "その他の失敗", "確認履歴を消去", "ダウンロード履歴を消去"},
        {"ru", "рост", "спад", "ровно", "HTTP 5xx", "Прочие ошибки", "Очистить проверки", "Очистить загрузки"},
        {"th", "ขึ้น", "ลง", "คงที่", "HTTP 5xx", "ล้มเหลวอื่นๆ", "ล้างประวัติตรวจ", "ล้างดาวน์โหลด"}
    }) {
      String code = tr[0];
      check(tr[1].equals(Lang.t(code, "update_trend_up"))
              && tr[2].equals(Lang.t(code, "update_trend_down"))
              && tr[3].equals(Lang.t(code, "update_trend_same"))
              && tr[4].equals(Lang.t(code, "update_dl_class_http_5xx"))
              && tr[5].equals(Lang.t(code, "update_dl_class_other"))
              && tr[6].equals(Lang.t(code, "update_summary_clear_checks"))
              && tr[7].equals(Lang.t(code, "update_summary_clear_downloads"))
              && Lang.format(code, "update_dl_trend", 2, 50, 100, tr[1]).contains("50%")
              && Lang.format(code, "update_check_trend", 4, 50, 100, tr[1]).contains("4")
              && !Lang.t(code, "update_dl_trend").equals("update_dl_trend")
              && !Lang.t(code, "update_check_trend").equals("update_check_trend"),
          "v1.3.18 Lang (" + code + "): trend direction · HTTP 5xx / 그 밖의 실패 chip labels · summary clear shortcuts · both trend patterns");
    }

    // ---- v1.3.18 C. recent 4 s window remaining time (PadGuard v0.3.11 parity) ----
    check(UpdateProgress.ETA_WINDOW_MS == 4_000L && UpdateProgress.ETA_WINDOW_MAX_SAMPLES == 32,
        "v1.3.18 EtaWindow constants: 4 s window and at most 32 samples");
    UpdateProgress.EtaWindow etaV1318 = new UpdateProgress.EtaWindow();
    check(etaV1318.size() == 0 && etaV1318.etaSeconds(1_000_000L) == -1L
            && "".equals(etaV1318.etaText(1_000_000L))
            && "45% · 626 KB / 1.39 MB".equals(UpdateProgress.progressBody(626_000L, 1_390_000L, etaV1318))
            && "45% · 626 KB / 1.39 MB".equals(UpdateProgress.progressBody(626_000L, 1_390_000L, null))
            && "626 KB".equals(UpdateProgress.progressBody(626_000L, -1L, etaV1318, 5_000L)),
        "v1.3.18 EtaWindow: an empty window omits the estimate, a null window omits it too and a chunked response keeps the decimal size only");
    etaV1318.add(0L, 0L);
    etaV1318.add(100_000L, 1_000L);
    etaV1318.add(200_000L, 2_000L);
    check(etaV1318.size() == 3
            && etaV1318.etaSeconds(1_000_000L) == 8L
            && "남은 시간 약 8초".equals(etaV1318.etaText(1_000_000L))
            && "20% · 200 KB / 1.00 MB · 남은 시간 약 8초"
                .equals(UpdateProgress.progressBody(200_000L, 1_000_000L, etaV1318, 2_000L)),
        "v1.3.18 EtaWindow: samples over the last 4 s give the rate (100 KB/s → 남은 시간 약 8초) and progressBody appends the sentence");
    check(etaV1318.etaSeconds(1_000_000L, 5_000L) == 32L
            && etaV1318.etaSeconds(1_000_000L, 2_000L) == 8L
            && etaV1318.etaSeconds(1_000_000L, 1_000L) == 8L
            && etaV1318.etaSeconds(1_000_000L, 10_000L) == -1L,
        "v1.3.18 EtaWindow stall-aware: time without a new sample counts against the rate (8 s → 32 s at 3 s stalled), and a full stall omits the estimate");
    UpdateProgress.EtaWindow etaBurstV1318 = new UpdateProgress.EtaWindow();
    etaBurstV1318.add(0L, 0L);
    etaBurstV1318.add(1_000_000L, 5_000L);
    etaBurstV1318.add(1_100_000L, 6_000L);
    etaBurstV1318.add(1_200_000L, 7_000L);
    check(UpdateProgress.etaSeconds(1_200_000L, 2_000_000L, 7_000L) == 5L
            && etaBurstV1318.etaSeconds(2_000_000L, 7_000L) == 8L
            && etaBurstV1318.etaSeconds(1_200_000L, 7_000L) == -1L,
        "v1.3.18 EtaWindow smoothing: an early burst leaves the recent window slower (8 s) than the since-start average (5 s), and a finished transfer omits the estimate");
    UpdateProgress.EtaWindow etaMinSpanV1318 = new UpdateProgress.EtaWindow();
    etaMinSpanV1318.add(100_000L, 0L);
    etaMinSpanV1318.add(200_000L, 900L);
    check(etaMinSpanV1318.etaSeconds(1_000_000L, 900L) == -1L
            && etaMinSpanV1318.etaSeconds(1_000_000L, 1_100L) == 9L
            && etaMinSpanV1318.etaSeconds(-1L, 1_100L) == -1L
            && etaMinSpanV1318.etaSeconds(1_000_000L, 0L) == -1L,
        "v1.3.18 EtaWindow: a span under 1 s (and an unknown total) omits the estimate, and an earlier now value never shrinks the newest sample");
    UpdateProgress.EtaWindow etaBoundsV1318 = new UpdateProgress.EtaWindow();
    etaBoundsV1318.add(1L, 1_000L);
    etaBoundsV1318.add(2L, 2_000L);
    check(etaBoundsV1318.etaSeconds(1_000_000_000_000L, 2_000L) == -1L
            && etaBoundsV1318.etaSeconds(Long.MAX_VALUE, 2_000L) == -1L
            && etaBoundsV1318.etaSeconds(1_000L, 2_000L) == 998L,
        "v1.3.18 EtaWindow: an estimate above one hour (or huge byte counts) is omitted instead of overflowing");
    UpdateProgress.EtaWindow etaOrderV1318 = new UpdateProgress.EtaWindow();
    etaOrderV1318.add(100L, 500L);
    etaOrderV1318.add(50L, 600L);
    etaOrderV1318.add(150L, 400L);
    etaOrderV1318.add(100L, 500L);
    etaOrderV1318.add(-1L, 600L);
    etaOrderV1318.add(100L, -1L);
    check(etaOrderV1318.size() == 1,
        "v1.3.18 EtaWindow ordering: out-of-order · duplicate · negative samples are ignored");
    UpdateProgress.EtaWindow etaCapV1318 = new UpdateProgress.EtaWindow();
    for (int i = 0; i < 40; i++) etaCapV1318.add(i * 1000L, i * 100L);
    check(etaCapV1318.size() == UpdateProgress.ETA_WINDOW_MAX_SAMPLES,
        "v1.3.18 EtaWindow cap: at most 32 samples are kept (oldest dropped)");
    etaCapV1318.reset();
    check(etaCapV1318.size() == 0 && etaCapV1318.etaSeconds(1_000_000L) == -1L,
        "v1.3.18 EtaWindow reset: drops every sample (new download · retry · cancel)");

    // ---- v1.3.18 D. waiting-APK metadata + PendingMetaCache (v1.3.17 SignerCache parity) ----
    AppUpdater.PendingMeta metaV1318 = new AppUpdater.PendingMeta(-1, -5L, "  1.3.18 ", -9L);
    check(metaV1318.minSdk == 0 && metaV1318.versionCode == 0L
            && "1.3.18".equals(metaV1318.versionName) && metaV1318.sizeBytes == 0L
            && "".equals(new AppUpdater.PendingMeta(28, 62L, null, 639102L).versionName)
            && new AppUpdater.PendingMeta(28, 62L, "1.3.18", 639102L).sizeBytes == 639102L,
        "v1.3.18 PendingMeta value: unknown fields stay 0 / empty, versionName is trimmed and negative values clamp to 0");
    File metaDirV1318 = Files.createTempDirectory("padfont-v1318-meta").toFile();
    File metaApkV1318 = new File(metaDirV1318, "PadFont-1.3.18.apk");
    writeText(metaApkV1318, "pk-meta-test");
    AppUpdater.PendingMetaCache metaCacheV1318 = new AppUpdater.PendingMetaCache();
    boolean metaFreshV1318 = metaCacheV1318.matches(metaApkV1318);
    AppUpdater.PendingMeta storedMetaV1318 = new AppUpdater.PendingMeta(28, 62L, "1.3.18", 639102L);
    metaCacheV1318.store(metaApkV1318, storedMetaV1318);
    boolean metaSecondV1318 = metaCacheV1318.matches(metaApkV1318);
    check(!metaFreshV1318 && metaSecondV1318 && metaCacheV1318.meta() == storedMetaV1318
            && metaCacheV1318.hits == 1 && metaCacheV1318.misses == 1,
        "v1.3.18 PendingMetaCache: the first lookup misses, a store remembers the metadata, and the same path · size · mtime is reused (hits=1 misses=1)");
    writeText(metaApkV1318, "pk-meta-test-changed");
    check(!metaCacheV1318.matches(metaApkV1318) && metaCacheV1318.meta() == null
            && metaCacheV1318.hits == 1 && metaCacheV1318.misses == 1,
        "v1.3.18 PendingMetaCache: a changed file (new size) no longer matches and clears the stale metadata");
    metaCacheV1318.store(metaApkV1318, storedMetaV1318);
    metaCacheV1318.clear();
    check(!metaCacheV1318.matches(metaApkV1318) && metaCacheV1318.meta() == null,
        "v1.3.18 PendingMetaCache: clear() drops the remembered metadata (no waiting APK · [파일 지우기] · new download)");
    metaCacheV1318.store(metaApkV1318, storedMetaV1318);
    int metaMissesBeforeV1318 = metaCacheV1318.misses;
    metaCacheV1318.store(new File(metaDirV1318, "missing.apk"), storedMetaV1318);
    check(metaCacheV1318.misses == metaMissesBeforeV1318
            && !metaCacheV1318.matches(new File(metaDirV1318, "missing.apk"))
            && !metaCacheV1318.matches(null) && metaCacheV1318.meta() == null,
        "v1.3.18 PendingMetaCache: a missing file or null is never cached and never matches");
    metaCacheV1318.store(metaApkV1318, storedMetaV1318);
    int metaMissesBeforeNullV1318 = metaCacheV1318.misses;
    metaCacheV1318.store(metaApkV1318, null);
    check(metaCacheV1318.misses == metaMissesBeforeNullV1318 && !metaCacheV1318.matches(metaApkV1318)
            && metaCacheV1318.meta() == null,
        "v1.3.18 PendingMetaCache: storing null metadata is refused (nothing cached, misses unchanged)");
    File metaLinkV1318 = new File(metaDirV1318, "link.apk");
    boolean metaLinkMadeV1318 = false;
    try {
      Files.createSymbolicLink(metaLinkV1318.toPath(), metaApkV1318.toPath());
      metaLinkMadeV1318 = true;
    } catch (Exception ignored) {
    }
    if (metaLinkMadeV1318) {
      metaCacheV1318.store(metaApkV1318, storedMetaV1318);
      int metaMissesV1318 = metaCacheV1318.misses;
      check(!metaCacheV1318.matches(metaLinkV1318) && metaCacheV1318.meta() == null
              && "".equals(AppUpdater.SignerCache.cacheKey(metaLinkV1318)),
          "v1.3.18 PendingMetaCache NOFOLLOW: a symbolic link never matches and clears the remembered metadata");
      metaCacheV1318.store(metaLinkV1318, storedMetaV1318);
      check(metaCacheV1318.misses == metaMissesV1318 && metaCacheV1318.meta() == null,
          "v1.3.18 PendingMetaCache NOFOLLOW: storing a symbolic link is refused (nothing cached)");
    } else {
      check(true, "v1.3.18 PendingMetaCache NOFOLLOW: symbolic links unavailable on this filesystem (skipped)");
      check(true, "v1.3.18 PendingMetaCache NOFOLLOW: symbolic links unavailable on this filesystem (skipped)");
    }
    String updSrcV1318 = read("src/dev/warage/padfont/AppUpdater.java");
    String mainV1318 = read("src/dev/warage/padfont/MainActivity.java");
    String dlSrcV1318 = read("src/dev/warage/padfont/DownloadHistory.java");
    String histSrcV1318 = read("src/dev/warage/padfont/UpdateHistory.java");
    String progSrcV1318 = read("src/dev/warage/padfont/UpdateProgress.java");
    String refreshV1318 = methodBody(mainV1318, "private void refreshPendingSummary()");
    String readArchiveV1318 = methodBody(mainV1318, "private PendingArchive readPendingArchive(File apk)");
    String detailV1318 = methodBody(mainV1318, "private void showDownloadHistoryDetail(");
    String summaryV1318 = methodBody(mainV1318, "private void showUpdateSummaryDialog()");
    String progressV1318 = methodBody(mainV1318, "static String downloadProgressText()");
    check(dlSrcV1318.contains("public static final String FILTER_HTTP_5XX = \"http5xx\";")
            && dlSrcV1318.contains("public static final String FILTER_OTHER = \"other\";")
            && dlSrcV1318.contains("public static String trendLine(List<Record> records) {")
            && histSrcV1318.contains("public static String checkTrendLine(List<Record> records) {")
            && progSrcV1318.contains("public static final long ETA_WINDOW_MS = 4_000L;")
            && progSrcV1318.contains("public static final class EtaWindow {")
            && progSrcV1318.contains("public static String progressBody(long done, long total, EtaWindow window) {")
            && progSrcV1318.contains("public static String progressBody(\n      long done, long total, EtaWindow window, long nowElapsedMs) {")
            && updSrcV1318.contains("public static final class PendingMeta {")
            && updSrcV1318.contains("public static final class PendingMetaCache {"),
        "v1.3.18 source: HTTP 5xx/other filters + trendLine in DownloadHistory, checkTrendLine in UpdateHistory, EtaWindow in UpdateProgress, PendingMeta + PendingMetaCache in AppUpdater");
    check(refreshV1318.contains("final boolean signerHit = pendingSignerCache.matches(apk);")
            && refreshV1318.contains("final boolean metaHit = pendingMetaCache.matches(apk);")
            && refreshV1318.contains("final PendingArchive archive = readPendingArchive(apk);")
            && refreshV1318.contains("pendingSignerCache.store(apk, signerFp, signer);")
            && refreshV1318.contains("pendingMetaCache.store(apk, meta);")
            && refreshV1318.contains("pendingMetaCache.clear();")
            && refreshV1318.indexOf("readPendingArchive(apk)") < refreshV1318.indexOf("pendingSignerCache.store(apk, signerFp, signer);")
            && readArchiveV1318.contains("pm.getPackageArchiveInfo(")
            && countOf(readArchiveV1318, "getPackageArchiveInfo(") == 2
            && readArchiveV1318.contains("PackageManager.GET_SIGNING_CERTIFICATES")
            && readArchiveV1318.contains("return new PendingArchive(")
            && readArchiveV1318.contains("archiveSignerFingerprint(archive),")
            && readArchiveV1318.contains("signerStateFor(archive),")
            && readArchiveV1318.contains("pendingMeta(archive, size),")
            && readArchiveV1318.contains("new AppUpdater.InstallArchive(archivePkg, archiveSigners, archiveCode));")
            && !methodBody(mainV1318, "private String archiveSignerFingerprint(android.content.pm.PackageInfo archive)")
                .contains("getPackageArchiveInfo")
            && !methodBody(mainV1318, "private int signerStateFor(android.content.pm.PackageInfo archive)")
                .contains("getPackageArchiveInfo")
            && !methodBody(mainV1318, "private AppUpdater.PendingMeta pendingMeta(\n      android.content.pm.PackageInfo archive, long sizeBytes)")
                .contains("getPackageArchiveInfo")
            && mainV1318.contains("private static final AppUpdater.PendingMetaCache pendingMetaCache =\n      new AppUpdater.PendingMetaCache();")
            && countOf(mainV1318, "pendingMetaCache.clear();") == 4,
        "v1.3.18 archive read: refreshPendingSummary reuses signer and meta caches and, on a miss, reads the archive ONCE (readPendingArchive) — fingerprint, signer state and metadata derive from that single PackageInfo; the cache is cleared with the digest/signer caches");
    check(progressV1318.contains("UpdateProgress.progressBody(p.done, p.total, UPDATE_ETA_WINDOW, elapsedNow)")
            && progressV1318.contains("long elapsedNow = start == 0L ? 0L : UpdateProgress.elapsedMs(start, System.nanoTime());")
            && methodBody(mainV1318, "private static void noteDownloadProgress(long done, long total)")
                .contains("UPDATE_ETA_WINDOW.add(d, elapsed);")
            && methodBody(mainV1318, "private static void noteDownloadRetry(int retry, int retryMax)")
                .contains("UPDATE_ETA_WINDOW.reset();")
            && methodBody(mainV1318, "private static void resetDownloadProgress()")
                .contains("UPDATE_ETA_WINDOW.reset();")
            && mainV1318.contains("private static final UpdateProgress.EtaWindow UPDATE_ETA_WINDOW = new UpdateProgress.EtaWindow();"),
        "v1.3.18 ETA wiring: progress events feed the 4 s window, a retry / new download resets it, and the progress line reads the stall-aware estimate");
    check(summaryV1318.contains("final java.util.List<UpdateHistory.Record> checks = checkHistory();")
            && summaryV1318.contains("final java.util.List<DownloadHistory.Record> downloads = downloadHistory();")
            && summaryV1318.contains("UpdateHistory.summaryDialogBody(checks, downloads, checkFilter, dlFilter)")
            && summaryV1318.contains("if (!checks.isEmpty()) {")
            && summaryV1318.contains("Lang.t(\"update_summary_clear_checks\")")
            && summaryV1318.contains("confirmClearCheckHistory();")
            && summaryV1318.contains("if (!downloads.isEmpty()) {")
            && summaryV1318.contains("Lang.t(\"update_summary_clear_downloads\")")
            && summaryV1318.contains("confirmClearDownloadHistory();")
            && summaryV1318.indexOf("update_summary_clear_checks") < summaryV1318.indexOf("Lang.t(\"update_share_btn\")")
            && summaryV1318.indexOf("update_summary_clear_downloads") < summaryV1318.indexOf("Lang.t(\"update_detail_close\")")
            && detailV1318.contains("body.setTextIsSelectable(true);")
            && detailV1318.contains("Views.buttonColumn(box)")
            && detailV1318.contains("Lang.t(\"update_dl_detail_copy_btn\")")
            && detailV1318.contains("Lang.t(\"update_detail_close\")")
            && detailV1318.contains("Lang.t(\"update_dl_retry_btn\")")
            && detailV1318.contains("Lang.t(\"update_dl_delete_btn\")"),
        "v1.3.18 summary dialog: [확인 기록 지우기] / [다운로드 기록 지우기] shortcuts (only for sides with records) lead to the existing count confirmations; the failure detail keeps its [복사] · [닫기] · [다시 다운로드] · [파일 지우기] column and selectable body");


    // v1.3.19 section runs in its own method (keeps main() under the 64 KB bytecode limit).
    v1319Tests();

    // v1.3.20 section runs in its own method (keeps main() under the 64 KB bytecode limit).
    v1320Tests();

    // v1.3.21 section runs in its own method (keeps main() under the 64 KB bytecode limit).
    v1321Tests();

    // v1.3.22 section runs in its own method (keeps main() under the 64 KB bytecode limit).
    v1322Tests();

    // v1.3.23 section runs in its own method (keeps main() under the 64 KB bytecode limit).
    v1323Tests();

    // v1.3.24 section runs in its own method (keeps main() under the 64 KB bytecode limit).
    v1324Tests();

    // v2.0.0 final stabilisation section (own method for the same 64 KB limit).
    v200Tests();

    System.out.println("PASS: AppUpdater + manifest JVM tests (" + checks + " checks)");
  }

  private static void v1319Tests() throws Exception {

    // ==================================================================== v1.3.19
    // ---- v1.3.19 A. ten-record histories (MAX_RECORDS 10 · MAX_RAW_CHARS 16,384 · drop-oldest) ----
    check(UpdateHistory.MAX_RECORDS == 10 && UpdateHistory.MAX_RAW_CHARS == 16384
            && DownloadHistory.MAX_RECORDS == 10 && DownloadHistory.MAX_RAW_CHARS == 16384,
        "v1.3.19 limits: both histories keep 10 records and accept 16,384 raw JSON chars");
    String old5Checks =
        "[{\"ok\":true,\"at\":1790000000000,\"error\":\"\"},"
            + "{\"ok\":false,\"at\":1790000001000,\"error\":\"HTTP 403\",\"ms\":300},"
            + "{\"ok\":true,\"at\":1790000002000,\"error\":\"\",\"ms\":250},"
            + "{\"ok\":false,\"at\":1790000003000,\"error\":\"request timed out\",\"ms\":16000},"
            + "{\"ok\":true,\"at\":1790000004000,\"error\":\"\",\"ms\":120}]";
    String old3Downloads =
        "[{\"result\":\"ok\",\"at\":1790000000000,\"file\":\"PadFont-1.3.18.apk\"},"
            + "{\"result\":\"failed\",\"at\":1790000001000,\"detail\":\"HTTP 503\"},"
            + "{\"result\":\"canceled\",\"at\":1790000002000}]";
    check(UpdateHistory.parse(old5Checks).size() == 5
            && DownloadHistory.parse(old3Downloads).size() == 3,
        "v1.3.19 compat: a v1.3.18 five-record check history and three-record download history still parse unchanged");
    String tenChecks = "";
    String quoteErr = repeat('"', 120);
    for (int i = 0; i < 12; i++) {
      tenChecks = UpdateHistory.append(tenChecks, i % 2 == 0, 1790000010000L + i, i % 2 == 0 ? "" : quoteErr, 100L + i);
    }
    List<UpdateHistory.Record> tenChecksParsed = UpdateHistory.parse(tenChecks);
    check(tenChecks.length() <= UpdateHistory.MAX_RAW_CHARS && tenChecksParsed.size() == 10
            && tenChecksParsed.get(0).atMs == 1790000010011L && tenChecksParsed.get(9).atMs == 1790000010002L
            && tenChecksParsed.get(9).elapsedMs == 102L,
        "v1.3.19 check window: 12 appends keep the newest 10 (oldest two dropped) and quote-heavy reasons stay inside 16,384 chars (" + tenChecks.length() + ")");
    String tenDownloads = "";
    for (int i = 0; i < 12; i++) {
      tenDownloads =
          DownloadHistory.append(
              tenDownloads,
              i % 3 == 0 ? "failed" : (i % 3 == 1 ? "ok" : "canceled"),
              1790000020000L + i,
              100L + i,
              repeat('"', 80) + ".apk",
              repeat('"', 200));
    }
    List<DownloadHistory.Record> tenDownloadsParsed = DownloadHistory.parse(tenDownloads);
    check(tenDownloads.length() <= DownloadHistory.MAX_RAW_CHARS && tenDownloadsParsed.size() == 10
            && tenDownloadsParsed.get(0).atMs == 1790000020011L
            && tenDownloadsParsed.get(9).atMs == 1790000020002L,
        "v1.3.19 download window: 12 appends keep the newest 10 (oldest two dropped) inside 16,384 chars (" + tenDownloads.length() + ")");
    String histSrcV1319 = read("src/dev/warage/padfont/UpdateHistory.java");
    String dlSrcV1319 = read("src/dev/warage/padfont/DownloadHistory.java");
    check(histSrcV1319.contains("while (json.length() > MAX_RAW_CHARS && all.size() > 1) {")
            && histSrcV1319.contains("private static String serialize(List<Record> all) {")
            && dlSrcV1319.contains("while (json.length() > MAX_RAW_CHARS && all.size() > 1) {")
            && dlSrcV1319.contains("private static String serialize(List<Record> all) {")
            && histSrcV1319.contains("public static final int MAX_RECORDS = 10;")
            && histSrcV1319.contains("public static final int MAX_RAW_CHARS = 16384;")
            && dlSrcV1319.contains("public static final int MAX_RECORDS = 10;")
            && dlSrcV1319.contains("public static final int MAX_RAW_CHARS = 16384;"),
        "v1.3.19 drop-oldest guard: both histories serialise in one place and drop the oldest records if a value would exceed MAX_RAW_CHARS");

    // ---- v1.3.19 B. newest-10 window across count / filter / summary / filterStateLine / toggleA11y ----
    List<UpdateHistory.Record> twelveChecks = new ArrayList<>();
    for (int i = 0; i < 12; i++) twelveChecks.add(new UpdateHistory.Record(i == 11, 1790000100000L - i, i == 11 ? "" : "HTTP 403", 100L));
    check(UpdateHistory.count(twelveChecks, "all") == 10 && UpdateHistory.count(twelveChecks, "failure") == 10
            && UpdateHistory.filter(twelveChecks, "all").size() == 10
            && UpdateHistory.filter(twelveChecks, "success").isEmpty()
            && UpdateHistory.summaryLine(twelveChecks).equals("성공 0 · 실패 10 · HTTP 403 (한도 초과·접근 거부) ×10")
            && UpdateHistory.filterStateLine("all", twelveChecks).equals("필터 선택: 전체 10")
            && UpdateHistory.toggleA11y(twelveChecks, false).startsWith("확인 기록 10건 "),
        "v1.3.19 check window: count · filter · summaryLine · filterStateLine · toggleA11y all stop at the newest 10 records");
    List<DownloadHistory.Record> twelveDownloads = new ArrayList<>();
    for (int i = 0; i < 12; i++) {
      twelveDownloads.add(
          new DownloadHistory.Record(
              i % 4 == 0 ? "ok" : (i % 4 == 1 ? "failed" : (i % 4 == 2 ? "failed" : "canceled")),
              1790000110000L - i,
              100L,
              "PadFont-1.3.19.apk",
              i % 4 == 1 ? "HTTP 403 rate limit" : (i % 4 == 2 ? "connect timed out" : "")));
    }
    // newest 10: indices 0..9 → ok at 0,4,8 (3 ok) · failed-403 at 1,5,9 (3) · failed-timeout at 2,6 (2) · canceled at 3,7 (2)
    check(DownloadHistory.validCount(twelveDownloads) == 10
            && DownloadHistory.filter(twelveDownloads, "all").size() == 10
            && DownloadHistory.countFilter(twelveDownloads, "ok") == 3
            && DownloadHistory.countsLine(twelveDownloads).startsWith("성공 3 · 취소 2 · 실패 5")
            && DownloadHistory.statsLine(twelveDownloads).startsWith("최근 10건 중 성공 3건 (30%)")
            && DownloadHistory.trendLine(twelveDownloads).startsWith("성공률 추세 · 이전 9건 22% → 최신 1건 100% (상승)"),
        "v1.3.19 download window: validCount · filter · countsLine · statsLine · trendLine all stop at the newest 10 records");

    // ---- v1.3.19 C. check filter remembered across restarts (update_history_filter) ----
    check("update_history_filter".equals(UpdateHistory.PREF_FILTER) && UpdateHistory.MAX_FILTER_CHARS == 16
            && UpdateHistory.isValidFilter("all") && UpdateHistory.isValidFilter("success")
            && UpdateHistory.isValidFilter("failure")
            && !UpdateHistory.isValidFilter("bogus") && !UpdateHistory.isValidFilter("")
            && !UpdateHistory.isValidFilter(null) && !UpdateHistory.isValidFilter(" success ")
            && !UpdateHistory.isValidFilter(repeat('a', 17))
            && !UpdateHistory.isValidFilter("ok") && !UpdateHistory.isValidFilter("http403"),
        "v1.3.19 check filter: PREF_FILTER is update_history_filter, MAX_FILTER_CHARS 16, and only all/success/failure pass isValidFilter");
    check("success".equals(UpdateHistory.sanitizeStoredFilter("success"))
            && "failure".equals(UpdateHistory.sanitizeStoredFilter("failure"))
            && "all".equals(UpdateHistory.sanitizeStoredFilter("all"))
            && "".equals(UpdateHistory.sanitizeStoredFilter("bogus"))
            && "".equals(UpdateHistory.sanitizeStoredFilter(repeat('x', 17)))
            && "".equals(UpdateHistory.sanitizeStoredFilter(null))
            && "success".equals(UpdateHistory.effectiveFilter("success", new ArrayList<>()))
            && "failure".equals(UpdateHistory.effectiveFilter("failure", twelveChecks))
            && "all".equals(UpdateHistory.effectiveFilter("bogus", twelveChecks))
            && "all".equals(UpdateHistory.effectiveFilter(null, twelveChecks))
            && "success".equals(UpdateHistory.effectiveFilter("success", null)),
        "v1.3.19 check filter: sanitizeStoredFilter cleans damaged values and effectiveFilter keeps a restored choice (all three chips are always drawn)");
    String mainV1319 = read("src/dev/warage/padfont/MainActivity.java");
    String onCreateV1319 = methodBody(mainV1319, "protected void onCreate(Bundle state)");
    String cleanV1319 = methodBody(mainV1319, "private void cleanUpdateFilterPrefs(SharedPreferences prefs)");
    String recordCheckV1319 = methodBody(mainV1319, "private void recordCheckHistory(boolean ok, long atMs, String error, long elapsedMs)");
    String clearCheckV1319 = methodBody(mainV1319, "private int clearCheckHistory()");
    check(mainV1319.contains("private static final String P_UPDATE_HISTORY_FILTER = \"update_history_filter\";")
            && mainV1319.contains("private static final String P_UPDATE_HISTORY_FILTER_LEGACY = \"update_check_history_filter\";")
            && onCreateV1319.contains("cleanUpdateFilterPrefs(getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE));")
            && cleanV1319.contains("UpdateHistory.migrateStoredFilter(raw)")
            && cleanV1319.contains("UpdateHistory.migrateStoredFilter(all.get(P_UPDATE_HISTORY_FILTER_LEGACY))")
            && cleanV1319.contains("DownloadHistory.migrateStoredFilter(raw)")
            && cleanV1319.contains("ed.remove(P_UPDATE_HISTORY_FILTER_LEGACY);")
            && cleanV1319.contains("ed.putString(P_UPDATE_HISTORY_FILTER, validLegacy);")
            && cleanV1319.contains("ed.remove(P_UPDATE_HISTORY_FILTER);")
            && cleanV1319.contains("ed.remove(P_UPDATE_DL_FILTER);")
            && recordCheckV1319.contains("synchronized (CHECK_HISTORY_LOCK) {")
            && clearCheckV1319.contains("synchronized (CHECK_HISTORY_LOCK) {")
            && clearCheckV1319.contains(".putString(P_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL)")
            && mainV1319.contains("private static final Object CHECK_HISTORY_LOCK = new Object();")
            && mainV1319.contains("UpdateHistory.effectiveFilter(\n              UpdateHistory.sanitizeStoredFilter(savedCheckFilter), checkHistory);")
            && !mainV1319.contains("UpdateHistory.normalizeFilter(safeStringPref(uiPrefs, P_UPDATE_HISTORY_FILTER"),
        "v1.3.19 · v1.3.21 check filter wiring: update_history_filter pref with legacy migration and download-filter hygiene in cleanUpdateFilterPrefs at onCreate, render sanitizes/effective-filters, and [기록 비우기] resets to 전체 under CHECK_HISTORY_LOCK");

    // ---- v1.3.19 D. [진단 공유] header: failure-class counts + success-rate trend ----
    DownloadHistory.Record dOkV1319 = new DownloadHistory.Record("ok", 1790000200000L, 120L, "PadFont-1.3.19.apk", "");
    DownloadHistory.Record d403V1319 = new DownloadHistory.Record("failed", 1790000201000L, 90L, "", "HTTP 403 rate limit");
    DownloadHistory.Record dTimeoutV1319 = new DownloadHistory.Record("failed", 1790000202000L, 80L, "", "connect timed out");
    DownloadHistory.Record dCancelV1319 = new DownloadHistory.Record("canceled", 1790000203000L, 50L, "", "interrupted");
    check("HTTP 403 1 · HTTP 5xx 0 · 시간 초과 1 · 체크섬 불일치 0 · 체크섬 파일 손상 0 · 저장 공간 부족 0 · TLS 0 · 그 밖의 실패 0"
            .equals(DownloadHistory.categoryCountsLine(Arrays.asList(dOkV1319, d403V1319, dTimeoutV1319, dCancelV1319)))
            && "실패 없음".equals(DownloadHistory.categoryCountsLine(Arrays.asList(dOkV1319, dCancelV1319)))
            && "".equals(DownloadHistory.categoryCountsLine(null))
            && "".equals(DownloadHistory.categoryCountsLine(new ArrayList<>())),
        "v1.3.19 categoryCountsLine: failure-class counts in chip order, 실패 없음 when nothing failed, empty without records");
    check("다운로드 실패 분류: HTTP 403 1 · HTTP 5xx 0 · 시간 초과 1 · 체크섬 불일치 0 · 체크섬 파일 손상 0 · 저장 공간 부족 0 · TLS 0 · 그 밖의 실패 0 · 성공률 추세 · 이전 2건 0% → 최신 1건 100% (상승)"
            .equals(UpdateHistory.diagShareDownloadLine(Arrays.asList(dOkV1319, dTimeoutV1319, d403V1319)))
            && "다운로드 실패 분류: 실패 없음"
                .equals(UpdateHistory.diagShareDownloadLine(Arrays.asList(dOkV1319)))
            && "".equals(UpdateHistory.diagShareDownloadLine(null))
            && UpdateHistory.diagShareDownloadLine(Arrays.asList(dCancelV1319, dOkV1319))
                .endsWith("성공률 추세 · 이전 1건 100% → 최신 1건 0% (하락)"),
        "v1.3.19 diagShareDownloadLine: 다운로드 실패 분류 counts plus the success-rate trend (omitted with one record)");
    String reportV1319 = UpdateHistory.diagnostics("1.3.19", "성공", "v1.3.19 · 최신", "0.64 MB", "", "408e290b…fd239d", null);
    String share4V1319 = UpdateHistory.diagShareBody("1.3.19", reportV1319, "all", null);
    String share5NullV1319 = UpdateHistory.diagShareBody("1.3.19", reportV1319, "all", null, null);
    String share5V1319 =
        UpdateHistory.diagShareBody(
            "1.3.19", reportV1319, "all", null, Arrays.asList(dOkV1319, dTimeoutV1319, d403V1319));
    String[] share5Lines = share5V1319.split("\n", 3);
    check(share4V1319.equals(share5NullV1319)
            && share5Lines[0].equals("PadFont v1.3.19 업데이트 진단")
            && share5Lines[1].equals(
                "다운로드 실패 분류: HTTP 403 1 · HTTP 5xx 0 · 시간 초과 1 · 체크섬 불일치 0 · 체크섬 파일 손상 0 · 저장 공간 부족 0 · TLS 0 · 그 밖의 실패 0 · 성공률 추세 · 이전 2건 0% → 최신 1건 100% (상승)")
            && share5Lines[2].startsWith("\n" + reportV1319)
            && share5V1319.length() <= UpdateHistory.MAX_REPORT_CHARS
            && UpdateHistory.diagShareBody("1.3.19", "", "all", null, Arrays.asList(dOkV1319)).isEmpty(),
        "v1.3.19 diagShareBody (5-arg): the download failure-class counts + trend form a second header line above the report; null downloads keep the 4-arg body and an empty report stays empty");
    for (String code : Lang.CODES) {
      check(Lang.hasKey("update_dl_no_failures") && !Lang.t(code, "update_dl_no_failures").equals("update_dl_no_failures")
              && Lang.hasKey("update_diag_dl_classes") && Lang.format(code, "update_diag_dl_classes", "x").contains("x")
              && !Lang.format(code, "update_diag_dl_classes", "x").equals("update_diag_dl_classes"),
          "v1.3.19 Lang (" + code + "): update_dl_no_failures and update_diag_dl_classes exist");
    }
    String shareSrcV1319 = methodBody(mainV1319, "private void shareUpdateDiagnostics()");
    String diagSrcV1319 = methodBody(mainV1319, "private String buildUpdateDiagnostics()");
    check(shareSrcV1319.contains("java.util.List<DownloadHistory.Record> dlHist = downloadHistory();")
            && shareSrcV1319.contains("UpdateHistory.diagShareBody(version, report, currentFilter, checkHist, dlHist)")
            && shareSrcV1319.contains("UpdateHistory.effectiveFilter(")
            && diagSrcV1319.contains("UpdateHistory.effectiveFilter(")
            && diagSrcV1319.contains("UpdateHistory.sanitizeStoredFilter("),
        "v1.3.19 share wiring: [진단 공유] passes the stored download records to the 5-arg diagShareBody, and both diagnostics and share read the check filter through sanitize + effectiveFilter");

    // ---- v1.3.19 E. empty-history restored filter: no orphan class chip ----
    DownloadHistory.Record d5xxV1319 =
        new DownloadHistory.Record("failed", 1790000205000L, 85L, "", "HTTP 503 Service Unavailable");
    check(Arrays.asList("all", "ok").equals(DownloadHistory.visibleFilters(new ArrayList<>(), "http5xx"))
            && Arrays.asList("all", "ok").equals(DownloadHistory.visibleFilters(null, "space"))
            && "http5xx".equals(DownloadHistory.effectiveFilter("http5xx", new ArrayList<>()))
            && Arrays.asList("all", "ok", "http5xx")
                .equals(DownloadHistory.visibleFilters(Arrays.asList(d5xxV1319, dOkV1319), DownloadHistory.effectiveFilter("http5xx", Arrays.asList(d5xxV1319, dOkV1319))))
            && "HTTP 5xx 1".equals(DownloadHistory.chipLabel("http5xx", Arrays.asList(d5xxV1319)))
            && Arrays.asList("all", "ok", "http5xx")
                .equals(DownloadHistory.visibleFilters(Arrays.asList(d5xxV1319), "http5xx")),
        "v1.3.19 orphan chip guard: a restored failure-class filter on an empty history draws no 0-count chip; once a matching record arrives the chip appears with its count");
    List<UpdateHistory.Record> allOkChecksV1319 = Arrays.asList(
        new UpdateHistory.Record(true, 1790000200000L, "", 100L),
        new UpdateHistory.Record(true, 1790000201000L, "", 100L));
    check("success".equals(UpdateHistory.effectiveFilter("success", allOkChecksV1319))
            && "failure".equals(UpdateHistory.effectiveFilter("failure", allOkChecksV1319)),
        "v1.3.19 check filter: 전체 · 성공 · 실패 chips are always drawn, so a restored 성공 · 실패 filter is kept even with 0 matching records");

    // ---- v1.3.19 F. strict integer-literal times + unknown results skipped in download stats ----
    check(UpdateHistory.parse("[{\"ok\":true,\"at\":1.7e12}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1.7900001e12}]").isEmpty()
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1.79e12}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1790000100000}]").size() == 1
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1790000100000}]").size() == 1,
        "v1.3.19 audit: a stored check/download time must be a true JSON integer literal — exponent and fractional literals (1.7e12 · 1.79e12) are refused");
    DownloadHistory.Record bogusV1319 = new DownloadHistory.Record("bogus", 1790000204000L, 70L, "x.apk", "y");
    List<DownloadHistory.Record> withBogusV1319 = Arrays.asList(bogusV1319, dOkV1319, dOkV1319);
    check(DownloadHistory.validCount(withBogusV1319) == 2
            && "성공 2 · 취소 0 · 실패 0".equals(DownloadHistory.countsLine(withBogusV1319))
            && DownloadHistory.statsLine(withBogusV1319).startsWith("최근 2건 중 성공 2건 (100%)")
            && DownloadHistory.trendLine(Arrays.asList(bogusV1319, dOkV1319)).isEmpty()
            && "".equals(DownloadHistory.countsLine(Arrays.asList(bogusV1319)))
            && "".equals(DownloadHistory.statsLine(Arrays.asList(bogusV1319)))
            && "".equals(DownloadHistory.categoryCountsLine(Arrays.asList(bogusV1319))),
        "v1.3.19 audit: an unknown download result code is skipped by validCount · countsLine · statsLine · trendLine · categoryCountsLine");
    check(UpdateHistory.recordsSummary(Arrays.asList(allOkChecksV1319.get(0), allOkChecksV1319.get(1)), withBogusV1319)
            .equals("확인 2건(성공률 100%) · 다운로드 2건(성공률 100%)")
            && UpdateHistory.recordsSummary(null, Arrays.asList(bogusV1319)).isEmpty(),
        "v1.3.19 audit: the compressed record summary skips an unknown download result code too");

    // ---- v1.3.19 G. install-compatibility archive fields + InstallArchiveCache ----
    AppUpdater.InstallArchive instV1319 =
        new AppUpdater.InstallArchive("  dev.warage.padfont  ", "  ABCDEF  ", -7L);
    check("dev.warage.padfont".equals(instV1319.packageName)
            && "abcdef".equals(instV1319.signers)
            && instV1319.versionCode == 0L
            && "".equals(new AppUpdater.InstallArchive(null, null, 5L).packageName)
            && "".equals(new AppUpdater.InstallArchive(null, null, 5L).signers)
            && new AppUpdater.InstallArchive("p", "s", 5L).versionCode == 5L
            && new AppUpdater.InstallArchive(repeat('a', 300), "s", 1L).packageName.length() == 255,
        "v1.3.19 InstallArchive: package name trimmed · signers lower-cased · negative versionCode clamps to 0 · long values clipped");
    check(InstallCheck.OK.equals(InstallCheck.check("dev.warage.padfont", instV1319.packageName, "abcdef", instV1319.signers, 62L, 63L))
            && InstallCheck.SIGNER_MISMATCH.equals(InstallCheck.check("dev.warage.padfont", "dev.warage.padfont", "111111", "222222", 62L, 63L))
            && InstallCheck.DOWNGRADE.equals(InstallCheck.check("dev.warage.padfont", "dev.warage.padfont", "abcdef", "abcdef", 63L, 62L))
            && InstallCheck.PACKAGE_MISMATCH.equals(InstallCheck.check("dev.warage.padfont", "other.pkg", "abcdef", "abcdef", 62L, 63L))
            && InstallCheck.OK.equals(InstallCheck.check("dev.warage.padfont", "", "abcdef", "", 62L, 0L)),
        "v1.3.19 InstallArchive fields drive InstallCheck: same key ok, different key signer_mismatch, lower code downgrade, other package mismatch, unknown archive fields never block");
    File instDirV1319 = Files.createTempDirectory("padfont-v1319-install").toFile();
    File instApkV1319 = new File(instDirV1319, "PadFont-1.3.19.apk");
    writeText(instApkV1319, "pk-install-test");
    AppUpdater.InstallArchiveCache instCacheV1319 = new AppUpdater.InstallArchiveCache();
    boolean instFreshV1319 = instCacheV1319.matches(instApkV1319);
    instCacheV1319.store(instApkV1319, instV1319);
    boolean instSecondV1319 = instCacheV1319.matches(instApkV1319);
    check(!instFreshV1319 && instSecondV1319 && instCacheV1319.value() == instV1319
            && instCacheV1319.hits == 1 && instCacheV1319.misses == 1,
        "v1.3.19 InstallArchiveCache: first lookup misses, store remembers the fields, the same path · size · mtime is reused (hits=1 misses=1)");
    writeText(instApkV1319, "pk-install-test-changed");
    check(!instCacheV1319.matches(instApkV1319) && instCacheV1319.value() == null
            && instCacheV1319.hits == 1 && instCacheV1319.misses == 1,
        "v1.3.19 InstallArchiveCache: a changed file (new size) misses at once and clears the stale fields");
    instCacheV1319.store(instApkV1319, new AppUpdater.InstallArchive("dev.warage.padfont", "abcdef", 63L));
    check(instCacheV1319.matches(instApkV1319) && instCacheV1319.hits == 2 && instCacheV1319.value().versionCode == 63L,
        "v1.3.19 InstallArchiveCache: re-storing after the change matches again (hits=2)");
    int instMissesBeforeNullV1319 = instCacheV1319.misses;
    instCacheV1319.store(instApkV1319, null);
    check(instCacheV1319.misses == instMissesBeforeNullV1319 && !instCacheV1319.matches(instApkV1319)
            && instCacheV1319.value() == null,
        "v1.3.19 InstallArchiveCache: storing null is refused and clears the entry");
    instCacheV1319.store(instApkV1319, instV1319);
    instCacheV1319.clear();
    check(!instCacheV1319.matches(instApkV1319) && instCacheV1319.value() == null
            && !instCacheV1319.matches(null) && !instCacheV1319.matches(new File(instDirV1319, "missing.apk")),
        "v1.3.19 InstallArchiveCache: clear() drops the remembered fields; null and a missing file never match");
    File instLinkV1319 = new File(instDirV1319, "link.apk");
    boolean instLinkMadeV1319 = false;
    try {
      Files.createSymbolicLink(instLinkV1319.toPath(), instApkV1319.toPath());
      instLinkMadeV1319 = true;
    } catch (Exception ignored) {
    }
    if (instLinkMadeV1319) {
      instCacheV1319.store(instApkV1319, instV1319);
      int instMissesBeforeLinkV1319 = instCacheV1319.misses;
      check(!instCacheV1319.matches(instLinkV1319) && instCacheV1319.value() == null
              && "".equals(AppUpdater.SignerCache.cacheKey(instLinkV1319)),
          "v1.3.19 InstallArchiveCache NOFOLLOW: a symbolic link never matches and clears the remembered fields");
      instCacheV1319.store(instLinkV1319, instV1319);
      check(instCacheV1319.misses == instMissesBeforeLinkV1319 && instCacheV1319.value() == null,
          "v1.3.19 InstallArchiveCache NOFOLLOW: storing a symbolic link is refused (nothing cached)");
    } else {
      check(true, "v1.3.19 InstallArchiveCache NOFOLLOW: symbolic links unavailable on this filesystem (skipped)");
      check(true, "v1.3.19 InstallArchiveCache NOFOLLOW: symbolic links unavailable on this filesystem (skipped)");
    }
    String mainV1319b = read("src/dev/warage/padfont/MainActivity.java");
    String installCompatV1319 = methodBody(mainV1319b, "private String installCompatibility(File apk)");
    String readArchiveV1319 = methodBody(mainV1319b, "private PendingArchive readPendingArchive(File apk)");
    String refreshV1319 = methodBody(mainV1319b, "private void refreshPendingSummary()");
    check(countOf(mainV1319b, "getPackageArchiveInfo(") == 2
            && countOf(readArchiveV1319, "getPackageArchiveInfo(") == 2
            && !installCompatV1319.contains("getPackageArchiveInfo(")
            && installCompatV1319.contains("pendingInstallCache.matches(apk)")
            && installCompatV1319.contains("PendingArchive archive = readPendingArchive(apk);")
            && installCompatV1319.contains("pendingInstallCache.store(apk, archive.install);")
            && installCompatV1319.contains("pendingSignerCache.store(apk, archive.fingerprint, archive.signerState);")
            && installCompatV1319.contains("pendingMetaCache.store(apk, archive.meta);")
            && readArchiveV1319.contains("new AppUpdater.InstallArchive(archivePkg, archiveSigners, archiveCode)")
            && readArchiveV1319.contains("archiveSigners = signerFingerprints(archive);")
            && refreshV1319.contains("final boolean installHit = pendingInstallCache.matches(apk);")
            && refreshV1319.contains("if (!installHit && archive != null) {")
            && refreshV1319.contains("pendingInstallCache.store(apk, archive.install);")
            && countOf(mainV1319b, "pendingInstallCache.clear();") == 4
            && mainV1319b.contains("private static final AppUpdater.InstallArchiveCache pendingInstallCache =\n      new AppUpdater.InstallArchiveCache();"),
        "v1.3.19 installCompatibility archive sharing: the only two getPackageArchiveInfo calls live in readPendingArchive; installCompatibility reuses the InstallArchive cache or that single read (no third read), and refreshPendingSummary fills/clears the same cache");

    // ---- v1.3.19 H. summary dialog height cap + scroll container (NarrowLayout) ----
    check(NarrowLayout.DIALOG_MAX_HEIGHT_PERCENT == 85 && NarrowLayout.DIALOG_MIN_SCROLL_DP == 72f
            && NarrowLayout.dialogMaxHeightPx(0) == 0 && NarrowLayout.dialogMaxHeightPx(-5) == 0
            && NarrowLayout.dialogMaxHeightPx(700) == 595
            && NarrowLayout.dialogMaxHeightPx(2000) == 1700
            && NarrowLayout.dialogScrollMaxPx(1700, 1400, 216) == 300
            && NarrowLayout.dialogScrollMaxPx(1700, 1700, 216) == 216
            && NarrowLayout.dialogScrollMaxPx(1700, 2600, 216) == 216
            && NarrowLayout.dialogVisibleScrollPx(100, 300) == 100
            && NarrowLayout.dialogVisibleScrollPx(500, 300) == 300
            && NarrowLayout.dialogVisibleScrollPx(0, 300) == 0
            && NarrowLayout.dialogVisibleScrollPx(100, 0) == 0,
        "v1.3.19 dialog height budget: 85 % of the screen caps the box, the scroll body gets the rest after chrome (min 72 dp), and visible height is min(content, cap)");
    String summaryV1319 = methodBody(mainV1319b, "private void showUpdateSummaryDialog()");
    check(summaryV1319.contains("int maxHeightPx =\n        NarrowLayout.dialogMaxHeightPx(getResources().getDisplayMetrics().heightPixels);")
            && summaryV1319.contains("GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);")
            && summaryV1319.contains("CappedScrollView sv = new CappedScrollView(this);")
            && summaryV1319.contains("sv.addView(body, new FrameLayout.LayoutParams(-1, -2));")
            && summaryV1319.contains("box.addView(sv, new LinearLayout.LayoutParams(-1, -2));")
            && summaryV1319.contains("body.setTextIsSelectable(true);")
            && mainV1319b.contains("static final class CappedScrollView extends ScrollView {")
            && mainV1319b.contains("static final class GlassDialogBox extends LinearLayout {")
            && mainV1319b.contains("int scrollMax = NarrowLayout.dialogScrollMaxPx(cap, chrome, minScrollPx);")
            && mainV1319b.contains("scroll.setMaxHeight(scrollMax);")
            && mainV1319b.contains("cap = NarrowLayout.dialogBoxCapPx(cap, chrome, scrollMax);")
            && mainV1319b.contains("NarrowLayout.dialogScrollMaxPx(cap, chrome, minScrollPx)"),
        "v1.3.19 summary dialog: the [기록 요약] box is a GlassDialogBox capped at 85 % of the screen whose CappedScrollView gets the remaining budget after padding · title · five stacked buttons");
    check(!summaryV1319.contains("Views.cappedScroll("),
        "v1.3.19 summary dialog: the old fixed 50 % Views.cappedScroll body is replaced by the height-budgeted CappedScrollView inside GlassDialogBox");

  }

  private static int countOf(String text, String needle) {
    if (text == null || needle == null || needle.isEmpty()) return 0;
    int n = 0, i = 0;
    while ((i = text.indexOf(needle, i)) >= 0) {
      n++;
      i += needle.length();
    }
    return n;
  }

  private static boolean noLoneSurrogate(String s) {
    if (s == null) return true;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (Character.isHighSurrogate(c)) {
        if (i + 1 >= s.length() || !Character.isLowSurrogate(s.charAt(i + 1))) return false;
        i++;
      } else if (Character.isLowSurrogate(c)) {
        return false;
      }
    }
    return true;
  }

  private static String repeat(char ch, int n) {
    StringBuilder sb = new StringBuilder(n);
    for (int i = 0; i < n; i++) sb.append(ch);
    return sb.toString();
  }

  private static void writeText(File f, String text) throws IOException {
    try (FileOutputStream out = new FileOutputStream(f)) {
      out.write(text.getBytes(StandardCharsets.UTF_8));
    }
  }

  private static String readText(File f) throws IOException {
    return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
  }

  /** Minimal HttpURLConnection stand-in for download failure / replace tests (JVM only). */
  private static final class FakeHttp extends HttpURLConnection {
    private final int code;
    private final InputStream body;
    private final long declared;

    FakeHttp(int code, InputStream body) throws IOException {
      this(code, body, -1L);
    }

    FakeHttp(int code, InputStream body, long declared) throws IOException {
      super(new URL("http://127.0.0.1/fake"));
      this.code = code;
      this.body = body;
      this.declared = declared;
    }

    @Override public long getContentLengthLong() {
      return declared;
    }

    @Override public void disconnect() {}

    @Override public boolean usingProxy() {
      return false;
    }

    @Override public void connect() throws IOException {}

    @Override public int getResponseCode() throws IOException {
      return code;
    }

    @Override public InputStream getInputStream() throws IOException {
      return body;
    }
  }

  private static String read(String path) throws IOException {
    return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
  }

  /** v1.3.18: the source text of one method — from its signature line to the matching closing brace. */
  private static String methodBody(String src, String signature) {
    int i = src.indexOf(signature);
    if (i < 0) return "";
    int brace = src.indexOf('{', i + signature.length() - 1);
    if (brace < 0) return "";
    int depth = 0;
    for (int k = brace; k < src.length(); k++) {
      char c = src.charAt(k);
      if (c == '{') depth++;
      else if (c == '}' && --depth == 0) return src.substring(i, k + 1);
    }
    return "";
  }

  /**
   * v1.3.19: 11 download records — newest ok, 9 older failures, then an 11th oldest ok. The
   * newest-10 window drops the 11th: older 9 = 0% → latest 100% (up); without the window cap the
   * older 10 would read 10%.
   */
  private static List<DownloadHistory.Record> trendWindowV1319(long t0) {
    DownloadHistory.Record ok = new DownloadHistory.Record("ok", t0, 100L, "PadFont-1.3.19.apk", "");
    DownloadHistory.Record fail = new DownloadHistory.Record("failed", t0, 200L, "", "connect timed out");
    List<DownloadHistory.Record> all = new ArrayList<>();
    all.add(ok);
    for (int i = 0; i < 9; i++) all.add(fail);
    all.add(ok);
    return all;
  }

  private static void v1320Tests() throws Exception {
    // ==================================================================== v1.3.20
    // ---- v1.3.20 A. check failure-class filter keys + classification ----
    check("403".equals(UpdateHistory.FILTER_HTTP_403) && "5xx".equals(UpdateHistory.FILTER_HTTP_5XX)
            && "timeout".equals(UpdateHistory.FILTER_TIMEOUT)
            && "offline".equals(UpdateHistory.FILTER_OFFLINE)
            && "tls".equals(UpdateHistory.FILTER_TLS)
            && "other".equals(UpdateHistory.FILTER_OTHER)
            && UpdateHistory.categoryFilterCount() == 6
            && "403".equals(UpdateHistory.categoryFilterKeyAt(0))
            && "tls".equals(UpdateHistory.categoryFilterKeyAt(4))
            && "other".equals(UpdateHistory.categoryFilterKeyAt(5))
            && "".equals(UpdateHistory.categoryFilterKeyAt(-1))
            && "".equals(UpdateHistory.categoryFilterKeyAt(6))
            && UpdateHistory.isCategoryFilter("5xx") && UpdateHistory.isCategoryFilter("tls")
            && !UpdateHistory.isCategoryFilter("all")
            && !UpdateHistory.isCategoryFilter(null),
        "v1.3.20 · v1.3.22 check filter keys: six failure classes 403 · 5xx · timeout · offline · tls · other in chip order");
    boolean validKeys = true;
    for (String k : new String[] {"all", "success", "failure", "403", "5xx", "timeout", "offline", "tls", "other"}) {
      if (!UpdateHistory.isValidFilter(k)
          || !k.equals(UpdateHistory.sanitizeStoredFilter(k))
          || !k.equals(UpdateHistory.normalizeFilter(k))
          || !k.equals(UpdateHistory.normalizeFilter(" " + k + " "))) {
        validKeys = false;
      }
    }
    check(validKeys && !UpdateHistory.isValidFilter("bogus") && !UpdateHistory.isValidFilter("")
            && !UpdateHistory.isValidFilter(null) && !UpdateHistory.isValidFilter("fail")
            && !UpdateHistory.isValidFilter(repeat('a', UpdateHistory.MAX_FILTER_CHARS + 1))
            && "".equals(UpdateHistory.sanitizeStoredFilter("bogus"))
            && "all".equals(UpdateHistory.normalizeFilter("bogus")),
        "v1.3.20 check filter validation: eight exact keys accepted, trimmed normalize, bogus/empty/over-long refused");
    check(UpdateHistory.isHttp5xx("HTTP 500 Internal Server Error")
            && UpdateHistory.isHttp5xx("HTTP 503 Service Unavailable")
            && UpdateHistory.isHttp5xx("HTTP 599 edge")
            && UpdateHistory.isHttp5xx("HTTP 503 / connect timed out")
            && !UpdateHistory.isHttp5xx("HTTP 499")
            && !UpdateHistory.isHttp5xx("HTTP 403 rate limit")
            && !UpdateHistory.isHttp5xx("myhttp 500")
            && !UpdateHistory.isHttp5xx("connect timed out")
            && !UpdateHistory.isHttp5xx("")
            && !UpdateHistory.isHttp5xx(null)
            && !UpdateHistory.isHttp5xx("SSL handshake failed"),
        "v1.3.20 isHttp5xx: 500–599 with a word-boundary HTTP first cause only (HTML 499/403/myhttp 500/timeout/TLS are false)");
    check("403".equals(UpdateHistory.failureCategory("HTTP 403 rate limit"))
            && "5xx".equals(UpdateHistory.failureCategory("HTTP 500 oops"))
            && "5xx".equals(UpdateHistory.failureCategory("HTTP 503 / connect timed out"))
            && "timeout".equals(UpdateHistory.failureCategory("request timed out"))
            && "offline".equals(UpdateHistory.failureCategory("Unable to resolve host api.github.com"))
            && "tls".equals(UpdateHistory.failureCategory("SSL handshake failed"))
            && "other".equals(UpdateHistory.failureCategory("HTTP 404 Not Found"))
            && "other".equals(UpdateHistory.failureCategory("invalid release JSON"))
            && "other".equals(UpdateHistory.failureCategory(""))
            && "other".equals(UpdateHistory.failureCategory("myhttp 500")),
        "v1.3.20 failureCategory: every failure lands in exactly one of HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · 그 밖의 실패");
    long at20 = 1_798_000_000_000L;
    UpdateHistory.Record ok20 = new UpdateHistory.Record(true, at20, "", 120L);
    UpdateHistory.Record r403 = new UpdateHistory.Record(false, at20 - 1, "HTTP 403 rate limit", 80L);
    UpdateHistory.Record r500 = new UpdateHistory.Record(false, at20 - 2, "HTTP 503 Service Unavailable", 90L);
    UpdateHistory.Record rTo = new UpdateHistory.Record(false, at20 - 3, "request timed out", 16000L);
    UpdateHistory.Record rOff = new UpdateHistory.Record(false, at20 - 4, "Unable to resolve host api.github.com", 50L);
    UpdateHistory.Record rTls = new UpdateHistory.Record(false, at20 - 5, "SSL handshake failed", 50L);
    check("".equals(UpdateHistory.failureCategory(ok20)) && "".equals(UpdateHistory.failureCategory((UpdateHistory.Record) null))
            && "403".equals(UpdateHistory.failureCategory(r403))
            && "5xx".equals(UpdateHistory.failureCategory(r500))
            && "timeout".equals(UpdateHistory.failureCategory(rTo))
            && "offline".equals(UpdateHistory.failureCategory(rOff))
            && "tls".equals(UpdateHistory.failureCategory(rTls)),
        "v1.3.20 failureCategory(Record): ok/null give empty, failures give their single class");
    List<UpdateHistory.Record> mix20 =
        Arrays.asList(ok20, r403, r500, rTo, rOff, rTls, null);
    check(UpdateHistory.failureCount(mix20) == 5
            && UpdateHistory.visibleCategoryFilters(mix20, "all").equals(Arrays.asList("403", "5xx", "timeout", "offline", "tls"))
            && UpdateHistory.visibleCategoryFilters(Arrays.asList(ok20), "all").isEmpty()
            && UpdateHistory.visibleCategoryFilters(new ArrayList<UpdateHistory.Record>(), "5xx").isEmpty()
            && UpdateHistory.filter(mix20, "5xx").size() == 1
            && UpdateHistory.filter(mix20, "5xx").get(0) == r500
            && UpdateHistory.count(mix20, "5xx") == 1
            && "HTTP 5xx 1".equals(UpdateHistory.chipLabel("5xx", mix20))
            && "HTTP 403".equals(UpdateHistory.filterLabel("403"))
            && "HTTP 5xx".equals(UpdateHistory.filterLabel("5xx"))
            && "시간 초과".equals(UpdateHistory.filterLabel("timeout"))
            && "오프라인".equals(UpdateHistory.filterLabel("offline"))
            && "TLS".equals(UpdateHistory.filterLabel("tls"))
            && "그 밖의 실패".equals(UpdateHistory.filterLabel("other"))
            && "HTTP 5xx 기록이 없어요.".equals(UpdateHistory.emptyFilterText("5xx"))
            && "".equals(UpdateHistory.emptyFilterText("all")),
        "v1.3.20 check chips: 5xx filter keeps only that class, count/label/empty text match, visibleCategoryFilters hides zero-count classes");
    String mixCounts = UpdateHistory.categoryCountsLine(mix20);
    check("HTTP 403 1 · HTTP 5xx 1 · 시간 초과 1 · 오프라인 1 · TLS 1 · 그 밖의 실패 0".equals(mixCounts)
            && "실패 없음".equals(UpdateHistory.categoryCountsLine(Arrays.asList(ok20)))
            && "".equals(UpdateHistory.categoryCountsLine(new ArrayList<UpdateHistory.Record>()))
            && "".equals(UpdateHistory.categoryCountsLine(null))
            && "HTTP 403 1 · HTTP 5xx 1".equals(UpdateHistory.summaryCategoryLine(Arrays.asList(ok20, r403, r500)))
            && "".equals(UpdateHistory.summaryCategoryLine(Arrays.asList(ok20)))
            && "확인 실패 분류: HTTP 403 1 · HTTP 5xx 1 · 시간 초과 1 · 오프라인 1 · TLS 1 · 그 밖의 실패 0".equals(UpdateHistory.diagShareCheckLine(mix20))
            && "".equals(UpdateHistory.diagShareCheckLine(new ArrayList<UpdateHistory.Record>())),
        "v1.3.20 class counts: zero-padded line for [진단 공유], compact non-zero line for [기록 요약], 실패 없음 for an all-ok history");
    check("5xx".equals(UpdateHistory.effectiveFilter("5xx", mix20))
            && "5xx".equals(UpdateHistory.effectiveFilter("5xx", new ArrayList<UpdateHistory.Record>()))
            && "all".equals(UpdateHistory.effectiveFilter("5xx", Arrays.asList(ok20, rTo)))
            && "success".equals(UpdateHistory.effectiveFilter("success", Arrays.asList(r500)))
            && "failure".equals(UpdateHistory.effectiveFilter("failure", mix20))
            && "all".equals(UpdateHistory.effectiveFilter("bogus", mix20))
            && "all".equals(UpdateHistory.effectiveFilter(null, mix20)),
        "v1.3.20 effectiveFilter: failures of a lost class fall back to 전체, empty history keeps a restored class, basic chips keep the user's choice");
    List<UpdateHistory.Record> twelve20 = new ArrayList<>();
    twelve20.add(ok20);
    for (int i = 0; i < 10; i++) twelve20.add(rTo);
    twelve20.add(r500); // 12th oldest: outside the newest-10 window
    check(UpdateHistory.failureCount(twelve20) == 9
            && UpdateHistory.count(twelve20, "5xx") == 0
            && "all".equals(UpdateHistory.effectiveFilter("5xx", twelve20))
            && UpdateHistory.count(twelve20, "timeout") == 9
            && UpdateHistory.visibleCategoryFilters(twelve20, "all").equals(Arrays.asList("timeout")),
        "v1.3.20 window: a 5xx record past the newest-10 window is not counted, its chip is hidden and its restored filter returns to 전체");

    // ---- v1.3.20 B. [진단 공유] 3-line header + [기록 요약] 4-arg filter/class lines ----
    List<DownloadHistory.Record> dl20 = new ArrayList<>();
    DownloadHistory.Record dlOk20 = new DownloadHistory.Record("ok", at20, 200L, "PadFont-1.3.20.apk", "");
    DownloadHistory.Record dl500 = new DownloadHistory.Record("failed", at20 - 1, 150L, "", "HTTP 503 Service Unavailable");
    DownloadHistory.Record dl403 = new DownloadHistory.Record("failed", at20 - 2, 150L, "", "HTTP 403 rate limit");
    dl20.add(dlOk20);
    dl20.add(dl500);
    dl20.add(dl403);
    String plain20 = UpdateHistory.diagnostics("v1.3.20", "성공", "", "", "", "", null);
    String share20 = UpdateHistory.diagShareBody("v1.3.20", plain20, "5xx", mix20, dl20);
    String[] shareLines20 = share20.split("\n\n")[0].split("\n");
    check(shareLines20.length == 3
            && shareLines20[0].startsWith("PadFont v1.3.20 업데이트 진단 · 필터 선택: HTTP 5xx 1 · 확인 요약: ")
            && "확인 실패 분류: HTTP 403 1 · HTTP 5xx 1 · 시간 초과 1 · 오프라인 1 · TLS 1 · 그 밖의 실패 0".equals(shareLines20[1])
            && shareLines20[2].startsWith("다운로드 실패 분류: HTTP 403 1 · HTTP 5xx 1 · 시간 초과 0")
            && UpdateHistory.diagShareBody("v1.3.20", plain20, "5xx", mix20)
                .equals(UpdateHistory.diagShareBody("v1.3.20", plain20, "5xx", mix20, null)),
        "v1.3.20 [진단 공유]: 3-line header (version · filter · summary / check failure classes / download failure classes), 4-arg == 5-arg(null)");
    String sum4 = UpdateHistory.summaryDialogBody(mix20, dl20, "5xx", "http5xx");
    String sum2 = UpdateHistory.summaryDialogBody(mix20, dl20);
    check(sum4.contains("\n필터 선택: HTTP 5xx 1")
            && sum4.contains("\n확인 실패 분류 · HTTP 403 1 · HTTP 5xx 1 · 시간 초과 1 · 오프라인 1 · TLS 1")
            && sum4.contains("\n필터 선택: HTTP 5xx 1")
            && sum4.contains("\n다운로드 실패 분류 · HTTP 403 1 · HTTP 5xx 1")
            && !sum2.contains("필터 선택")
            && sum2.contains("\n확인 실패 분류 · ")
            && sum2.contains("\n다운로드 실패 분류 · ")
            && sum4.split("\n", -1).length > sum2.split("\n", -1).length,
        "v1.3.20 [기록 요약]: 4-arg body states each side's filter and compact class counts; 2-arg keeps no filter line");
    String sumOk20 = UpdateHistory.summaryDialogBody(Arrays.asList(ok20), Arrays.asList(dlOk20), "all", "all");
    check(!sumOk20.contains("확인 실패 분류 ·") && !sumOk20.contains("다운로드 실패 분류 ·")
            && "필터 선택: 전체 1".equals(DownloadHistory.filterStateLine("all", Arrays.asList(dlOk20)))
            && "".equals(DownloadHistory.filterStateLine("all", new ArrayList<DownloadHistory.Record>())),
        "v1.3.20 [기록 요약]: a side without failures adds no class line; DownloadHistory.filterStateLine reports the download chip");
    check(DownloadHistory.failureCount(dl20) == 2
            && "HTTP 403 1 · HTTP 5xx 1".equals(DownloadHistory.summaryCategoryLine(dl20))
            && "".equals(DownloadHistory.summaryCategoryLine(Arrays.asList(dlOk20))),
        "v1.3.20 download class counts: failureCount and compact summaryCategoryLine in chip order");

    // ---- v1.3.20 C. one-shot undo messages ----
    check("확인 기록을 지웠습니다".equals(UpdateHistory.clearUndoTitle())
            && "다운로드 기록을 지웠습니다".equals(DownloadHistory.clearUndoTitle())
            && UpdateHistory.clearUndoBody(3).contains("3건")
            && UpdateHistory.clearUndoBody(3).contains("[되돌리기]")
            && UpdateHistory.clearUndoBody(3).contains("한 번만")
            && "".equals(UpdateHistory.clearUndoBody(0))
            && UpdateHistory.clearUndoBody(-1).isEmpty()
            && DownloadHistory.clearUndoBody(2).contains("다운로드 기록 2건")
            && "".equals(DownloadHistory.clearUndoBody(0))
            && "3건을 되돌렸습니다".equals(UpdateHistory.undoDoneToast(3))
            && "되돌릴 기록이 없어요.".equals(UpdateHistory.undoDoneToast(0))
            && "되돌릴 기록이 없어요.".equals(UpdateHistory.undoNoneToast())
            && "되돌리기".equals(Lang.t("ko", "update_undo_btn")),
        "v1.3.20 undo messages: check/download clear undo titles and bodies (count + one-time promise), done and none toasts");

    // ---- v1.3.20 D. HTTP 5xx / TLS next actions, retry, detail title ----
    check("update_next_5xx".equals(UpdateHistory.nextActionKey("HTTP 500 Internal Server Error"))
            && "update_next_5xx".equals(UpdateHistory.nextActionKey("HTTP 503 / connect timed out"))
            && "update_next_tls".equals(UpdateHistory.nextActionKey("SSL handshake failed"))
            && "update_next_offline".equals(UpdateHistory.nextActionKey("Unable to resolve host api.github.com"))
            && "update_next_http_403".equals(UpdateHistory.nextActionKey("HTTP 403 rate limit"))
            && "update_next_timeout".equals(UpdateHistory.nextActionKey("request timed out"))
            && "update_next_other".equals(UpdateHistory.nextActionKey("HTTP 404 Not Found"))
            && Lang.t("update_next_5xx").contains("HTTP 5xx")
            && Lang.t("update_next_5xx").contains("[업데이트 확인]")
            && Lang.t("update_next_tls").contains("TLS")
            && Lang.t("update_dl_next_5xx").equals(DownloadHistory.nextAction(dl500))
            && Lang.t("update_dl_next_tls").equals(DownloadHistory.nextAction(new DownloadHistory.Record("failed", at20, 10L, "", "SSL handshake failed")))
            && Lang.t("update_dl_next_offline").equals(DownloadHistory.nextAction(new DownloadHistory.Record("failed", at20, 10L, "", "Unable to resolve host api.github.com")))
            && Lang.t("update_dl_next_http").equals(DownloadHistory.nextAction(dl403))
            && Lang.t("update_dl_next_timeout").equals(DownloadHistory.nextAction(new DownloadHistory.Record("failed", at20, 10L, "", "connect timed out"))),
        "v1.3.20 next actions: check and download HTTP 5xx / TLS have dedicated sentences, offline/403/timeout/other statuses keep theirs");
    check((Lang.t("update_dl_detail_title_plain") + " · HTTP 5xx").equals(DownloadHistory.detailTitle(dl500))
            && (Lang.t("update_dl_detail_title_plain") + " · " + UpdateHistory.reasonLabel("HTTP 403 rate limit")).equals(DownloadHistory.detailTitle(dl403))
            && DownloadHistory.retryable(dl500)
            && DownloadHistory.retryable(new DownloadHistory.Record("failed", at20, 10L, "", "HTTP 599"))
            && DownloadHistory.retryable(new DownloadHistory.Record("failed", at20, 10L, "", "SSL handshake failed"))
            && DownloadHistory.retryable(new DownloadHistory.Record("failed", at20, 10L, "", "Unable to resolve host api.github.com"))
            && DownloadHistory.retryable(new DownloadHistory.Record("failed", at20, 10L, "", "connect timed out"))
            && !DownloadHistory.retryable(dl403)
            && DownloadHistory.isNewestFailure(dl500, dl20)
            && !DownloadHistory.isNewestFailure(dl403, dl20),
        "v1.3.20 download detail: HTTP 5xx title names the class, newest 5xx/TLS/offline/timeout failures stay retryable, 403 is refused");

    // ---- v1.3.20 E. download block fold (5 rows of 10) ----
    check(DownloadHistory.COLLAPSED_VISIBLE_RECORDS == 5 && DownloadHistory.MIN_COLLAPSE_RECORDS == 6
            && !DownloadHistory.collapsible(new ArrayList<DownloadHistory.Record>())
            && !DownloadHistory.collapsible(dl20)
            && DownloadHistory.collapsible(Arrays.asList(
                dlOk20, dl500, dl403, dlOk20, dl500, dl403))
            && !DownloadHistory.collapsible(Arrays.asList(dlOk20, dl500, dl403, dlOk20, dl500)),
        "v1.3.20 fold threshold: 5 or fewer rows never fold, 6 or more fold to the newest 5");
    String dlRaw20 = "";
    for (int i = 0; i < 12; i++) {
      dlRaw20 = DownloadHistory.append(
          dlRaw20, i % 3 == 0 ? "failed" : "ok", at20 + i * 1000L, 100L + i,
          "PadFont-1.3.20.apk", i % 3 == 0 ? "HTTP 503 Service Unavailable" : "");
    }
    List<DownloadHistory.Record> ten20 = DownloadHistory.parse(dlRaw20);
    List<DownloadHistory.Record> folded20 = DownloadHistory.visibleRecords(ten20, false);
    List<DownloadHistory.Record> unfolded20 = DownloadHistory.visibleRecords(ten20, true);
    check(ten20.size() == 10 && folded20.size() == 5 && unfolded20.size() == 10
            && folded20.get(0).atMs == ten20.get(0).atMs && folded20.get(4).atMs == ten20.get(4).atMs
            && folded20.get(0).atMs > folded20.get(4).atMs
            && "자세히 보기".equals(DownloadHistory.toggleLabel(false))
            && "접기".equals(DownloadHistory.toggleLabel(true))
            && "다운로드 기록 10건 자세히 보기".equals(DownloadHistory.toggleA11y(ten20, false))
            && "다운로드 기록 10건 접기".equals(DownloadHistory.toggleA11y(ten20, true)),
        "v1.3.20 download fold: 12 appends keep 10, collapsed shows the newest 5, expanded all 10, [자세히 보기]/[접기] with TalkBack count");
    List<DownloadHistory.Record> withUnknown20 = new ArrayList<>(dl20);
    withUnknown20.add(new DownloadHistory.Record("bogus", at20, 0L, "", ""));
    check(DownloadHistory.validCount(withUnknown20) == 3
            && DownloadHistory.failureCount(withUnknown20) == 2
            && DownloadHistory.summaryCategoryLine(withUnknown20).equals("HTTP 403 1 · HTTP 5xx 1"),
        "v1.3.20 audit: unknown result codes are skipped by validCount / failureCount / summaryCategoryLine");

    // ---- v1.3.20 F. dialog box cap floor (NarrowLayout.dialogBoxCapPx) ----
    check(NarrowLayout.dialogBoxCapPx(2040, 1200, 840) == 2040
            && NarrowLayout.dialogBoxCapPx(306, 360, 72) == 432
            && NarrowLayout.dialogBoxCapPx(2040, 2600, 72) == 2672
            && NarrowLayout.dialogBoxCapPx(0, 0, 0) == 0
            && NarrowLayout.dialogBoxCapPx(-5, -5, -5) == 0
            && NarrowLayout.dialogBoxCapPx(100, 0, 200) == 200,
        "v1.3.20 boxCapPx: the box stays at the 85 % budget unless fixed chrome + scroll floor is taller, then grows to chrome + scroll (never negative)");
    String glassSrc20 = read("src/dev/warage/padfont/MainActivity.java");
    check(glassSrc20.contains("cap = NarrowLayout.dialogBoxCapPx(cap, chrome, scrollMax);")
            && glassSrc20.contains("int scrollMax = NarrowLayout.dialogScrollMaxPx(cap, chrome, minScrollPx);")
            && glassSrc20.contains("scroll.setMaxHeight(scrollMax);"),
        "v1.3.20 GlassDialogBox: scroll cap computed once and the box cap widened through NarrowLayout.dialogBoxCapPx");

    // ---- v1.3.20 G. audit: classification reads 400 chars, not the 120-char card label ----
    String longPrefix = repeat('x', 150);
    UpdateHistory.Record longCheck = new UpdateHistory.Record(false, at20, longPrefix + " HTTP 503", 50L);
    DownloadHistory.Record longDl = new DownloadHistory.Record("failed", at20, 50L, "", longPrefix + " HTTP 503");
    check("5xx".equals(UpdateHistory.failureCategory(longCheck))
            && UpdateHistory.isHttp5xx(longPrefix + " HTTP 503")
            && DownloadHistory.FILTER_HTTP_5XX.equals(DownloadHistory.failureClassOf(longDl))
            && DownloadHistory.detailTitle(longDl).endsWith(" · HTTP 5xx")
            && Lang.t("update_dl_next_5xx").equals(DownloadHistory.nextAction(longDl))
            && UpdateHistory.sanitizeError(longPrefix + " HTTP 503").length() == UpdateHistory.MAX_ERROR_CHARS,
        "v1.3.20 audit: an HTTP status after the 120-char card label is still classified (5xx class · HTTP 5xx title · 5xx next step) while the card label stays 120 chars");
    boolean newKeys20 = true;
    for (String key : new String[] {"update_diag_check_classes", "update_summary_check_classes",
        "update_summary_dl_classes", "update_hist_filter_empty_cat", "update_undo_btn",
        "update_check_undo_title", "update_check_undo_body", "update_dl_undo_title",
        "update_dl_undo_body", "update_undo_done", "update_undo_none",
        "update_dl_history_toggle_a11y", "update_dl_history_more", "update_dl_history_less",
        "update_next_5xx", "update_next_tls", "update_dl_next_5xx", "update_dl_next_tls"}) {
      if (!Lang.hasKey(key) || Lang.t("ko", key).equals(key)) newKeys20 = false;
      for (String code : Lang.CODES) {
        String v = Lang.t(code, key);
        if (v == null || v.isEmpty() || v.equals(key)) newKeys20 = false;
      }
    }
    check(newKeys20 && "확인 실패 분류: x".equals(Lang.format("ko", "update_diag_check_classes", "x"))
            && "확인 실패 분류 · x".equals(Lang.format("ko", "update_summary_check_classes", "x"))
            && "다운로드 실패 분류 · x".equals(Lang.format("ko", "update_summary_dl_classes", "x"))
            && "Check failure classes: x".equals(Lang.format("en", "update_diag_check_classes", "x"))
            && "3건을 되돌렸습니다".equals(Lang.format("ko", "update_undo_done", 3)),
        "v1.3.20 Lang: 18 new strings exist in all six languages and the class/undo templates format");

    System.out.println("PASS: AppUpdater v1.3.20 checks (" + checks + ")");
  }

  private static void v1321Tests() throws Exception {
    // ==================================================================== v1.3.21
    // ---- v1.3.21 A. check-history fold: 6+ rows fold to the newest 5 ([자세히 보기]/[접기]) ----
    check(UpdateHistory.COLLAPSED_VISIBLE_RECORDS == 5 && UpdateHistory.MIN_COLLAPSE_RECORDS == 6,
        "v1.3.21 fold constants: COLLAPSED_VISIBLE_RECORDS 5 · MIN_COLLAPSE_RECORDS 6");
    long t21 = 1_790_000_000_000L;
    List<UpdateHistory.Record> ten21 = new ArrayList<>();
    for (int i = 0; i < 10; i++) {
      ten21.add(
          new UpdateHistory.Record(i % 2 == 0, t21 - i * 1000L, i % 2 == 0 ? "" : "HTTP 503", 100L + i));
    }
    List<UpdateHistory.Record> six21 = ten21.subList(0, 6);
    List<UpdateHistory.Record> five21 = ten21.subList(0, 5);
    check(UpdateHistory.collapsible(ten21) && UpdateHistory.collapsible(six21)
            && !UpdateHistory.collapsible(five21) && !UpdateHistory.collapsible(new ArrayList<>())
            && !UpdateHistory.collapsible(null)
            && !UpdateHistory.collapsible(Arrays.asList((UpdateHistory.Record) null, null)),
        "v1.3.21 collapsible: 6 or more valid rows fold, five or fewer stay in full (null skipped)");
    check(UpdateHistory.visibleRecords(ten21, false).size() == 5
            && UpdateHistory.visibleRecords(ten21, false).get(0) == ten21.get(0)
            && UpdateHistory.visibleRecords(ten21, false).get(4) == ten21.get(4)
            && UpdateHistory.visibleRecords(ten21, true).size() == 10
            && UpdateHistory.visibleRecords(six21, false).size() == 5
            && UpdateHistory.visibleRecords(five21, false).size() == 5
            && UpdateHistory.visibleRecords(null, false).isEmpty(),
        "v1.3.21 visibleRecords: collapsed keeps the newest 5 in order, expanded returns all 10");
    check("자세히 보기".equals(UpdateHistory.toggleLabel(false))
            && "접기".equals(UpdateHistory.toggleLabel(true))
            && "확인 기록 10건 자세히 보기".equals(UpdateHistory.toggleA11y(ten21, false))
            && "확인 기록 10건 접기".equals(UpdateHistory.toggleA11y(ten21, true))
            && "접힘 · 5건 표시".equals(UpdateHistory.collapseStateLine("all", ten21, false))
            && "펼침 · 10건 표시".equals(UpdateHistory.collapseStateLine("all", ten21, true))
            && "전체 표시 · 5건".equals(UpdateHistory.collapseStateLine("all", five21, false)),
        "v1.3.21 fold labels: [자세히 보기]/[접기], TalkBack 확인 기록 10건 …, diagnostics 접힘 · 5건 표시");
    check(!UpdateHistory.collapsible(UpdateHistory.filter(ten21, "success"))
            && !UpdateHistory.collapsible(UpdateHistory.filter(ten21, "5xx"))
            && UpdateHistory.filter(ten21, "5xx").size() == 5,
        "v1.3.21 fold counts the filtered rows (5 matching rows never fold)");

    // ---- v1.3.21 B. filter pref hygiene (migrateStoredFilter for check + download) ----
    check("all".equals(UpdateHistory.migrateStoredFilter("all"))
            && "success".equals(UpdateHistory.migrateStoredFilter("success"))
            && "failure".equals(UpdateHistory.migrateStoredFilter("failure"))
            && "403".equals(UpdateHistory.migrateStoredFilter("403"))
            && "5xx".equals(UpdateHistory.migrateStoredFilter("5xx"))
            && "timeout".equals(UpdateHistory.migrateStoredFilter("timeout"))
            && "offline".equals(UpdateHistory.migrateStoredFilter("offline"))
            && "other".equals(UpdateHistory.migrateStoredFilter("other"))
            && "5xx".equals(UpdateHistory.migrateStoredFilter(" 5xx "))
            && "all".equals(UpdateHistory.migrateStoredFilter("\tall\n"))
            && "".equals(UpdateHistory.migrateStoredFilter("bogus"))
            && "".equals(UpdateHistory.migrateStoredFilter("ALL"))
            && "".equals(UpdateHistory.migrateStoredFilter("  "))
            && "".equals(UpdateHistory.migrateStoredFilter(""))
            && "".equals(UpdateHistory.migrateStoredFilter(null))
            && "".equals(UpdateHistory.migrateStoredFilter(Long.valueOf(5L)))
            && "".equals(UpdateHistory.migrateStoredFilter(Boolean.TRUE))
            && "".equals(UpdateHistory.migrateStoredFilter(repeat('x', 17))),
        "v1.3.21 UpdateHistory.migrateStoredFilter: valid keys stay, padded keys are trimmed once, damaged/non-String/unknown/over-long become empty");
    check("update_download_history_filter".equals(DownloadHistory.PREF_FILTER)
            && DownloadHistory.MAX_FILTER_CHARS == 16
            && DownloadHistory.isValidFilter("all") && DownloadHistory.isValidFilter("ok")
            && DownloadHistory.isValidFilter("http403") && DownloadHistory.isValidFilter("http5xx")
            && DownloadHistory.isValidFilter("timeout") && DownloadHistory.isValidFilter("checksum")
            && DownloadHistory.isValidFilter("shaasset") && DownloadHistory.isValidFilter("space")
            && DownloadHistory.isValidFilter("other")
            && !DownloadHistory.isValidFilter("fail") && !DownloadHistory.isValidFilter(" http5xx ")
            && !DownloadHistory.isValidFilter("") && !DownloadHistory.isValidFilter(null)
            && !DownloadHistory.isValidFilter(repeat('a', 17)),
        "v1.3.21 DownloadHistory filter hygiene: PREF_FILTER key, MAX_FILTER_CHARS 16 and nine exact keys only (retired fail refused)");
    check("http5xx".equals(DownloadHistory.migrateStoredFilter(" http5xx "))
            && "ok".equals(DownloadHistory.migrateStoredFilter("\tok\n"))
            && "".equals(DownloadHistory.migrateStoredFilter("fail"))
            && "".equals(DownloadHistory.migrateStoredFilter("bogus"))
            && "".equals(DownloadHistory.migrateStoredFilter(Boolean.TRUE))
            && "".equals(DownloadHistory.migrateStoredFilter(Long.valueOf(1L)))
            && "".equals(DownloadHistory.migrateStoredFilter(null))
            && "".equals(DownloadHistory.sanitizeStoredFilter(" http5xx "))
            && "http5xx".equals(DownloadHistory.sanitizeStoredFilter("http5xx"))
            && "all".equals(DownloadHistory.normalizeFilter(repeat('a', 17))),
        "v1.3.21 DownloadHistory.migrateStoredFilter/sanitize/normalize: padded valid key trimmed once, damaged/non-String/retired values removed, over-long normalizes to all");
    String mainSrc21 = read("src/dev/warage/padfont/MainActivity.java");
    String onCreate21 = methodBody(mainSrc21, "protected void onCreate(Bundle state)");
    String cleanSrc21 = methodBody(mainSrc21, "private void cleanUpdateFilterPrefs(SharedPreferences prefs)");
    check(mainSrc21.contains("private void cleanUpdateFilterPrefs(SharedPreferences prefs)")
            && onCreate21.contains("cleanUpdateFilterPrefs(getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE));")
            && cleanSrc21.contains("String valid = UpdateHistory.migrateStoredFilter(raw);")
            && cleanSrc21.contains("validLegacy = UpdateHistory.migrateStoredFilter(all.get(P_UPDATE_HISTORY_FILTER_LEGACY));")
            && cleanSrc21.contains("String valid = DownloadHistory.migrateStoredFilter(raw);")
            && cleanSrc21.contains("ed.remove(P_UPDATE_HISTORY_FILTER);")
            && cleanSrc21.contains("ed.remove(P_UPDATE_DL_FILTER);")
            && cleanSrc21.contains("ed.remove(P_UPDATE_HISTORY_FILTER_LEGACY);")
            && !mainSrc21.contains("cleanCheckFilterPref"),
        "v1.3.21 start-up hygiene: cleanUpdateFilterPrefs migrates padded/legacy values once and removes damaged check + download filter prefs");

    // ---- v1.3.21 C. HTTP 5xx label pairing + TLS 보안 연결 실패 unification ----
    check("HTTP 503 (HTTP 5xx)".equals(UpdateHistory.reasonLabel("HTTP 503 Service Unavailable"))
            && "HTTP 503 (HTTP 5xx)".equals(UpdateHistory.reasonLabel("HTTP 503 / timed out"))
            && "HTTP 500 (HTTP 5xx)".equals(UpdateHistory.reasonLabel("HTTP 500 Internal Server Error"))
            && "HTTP 599 (HTTP 5xx)".equals(UpdateHistory.reasonLabel("HTTP 599 custom"))
            && "HTTP 404".equals(UpdateHistory.reasonLabel("HTTP 404 Not Found"))
            && "HTTP 429".equals(UpdateHistory.reasonLabel("HTTP 429 Too Many Requests"))
            && "myhttp 500".equals(UpdateHistory.reasonLabel("myhttp 500"))
            && "HTTP 403 (한도 초과·접근 거부)".equals(UpdateHistory.reasonLabel("HTTP 403 rate limit")),
        "v1.3.21 HTTP 5xx pairing: HTTP 503 (HTTP 5xx) pairs code and class; 404/429 stay unpaired and myhttp 500 is not HTTP");
    check("보안 연결 실패".equals(
                UpdateHistory.reasonLabel("javax.net.ssl.SSLHandshakeException: certificate verify failed"))
            && "실패 · 12-29 21:40 · 보안 연결 실패".equals(
                UpdateHistory.lastDownloadLine("failed", "", "SSL handshake aborted", "12-29 21:40"))
            && "다운로드 실패 상세 · 보안 연결 실패".equals(
                DownloadHistory.detailTitle(
                    new DownloadHistory.Record("failed", t21, 100L, "", "SSL handshake failed")))
            && "다운로드 실패 상세 · HTTP 5xx".equals(
                DownloadHistory.detailTitle(
                    new DownloadHistory.Record("failed", t21, 100L, "", "HTTP 503 Service Unavailable"))),
        "v1.3.21 TLS unification: 보안 연결 실패 on the row label and detail title (다운로드 실패 상세 · 보안 연결 실패); HTTP 5xx title keeps the class name");
    DownloadHistory.Record dl503_21 =
        new DownloadHistory.Record("failed", t21, 100L, "", "HTTP 503 Service Unavailable");
    DownloadHistory.Record dl403_21 =
        new DownloadHistory.Record("failed", t21 + 1000L, 90L, "", "HTTP 403 rate limit");
    DownloadHistory.Record dlOk_21 =
        new DownloadHistory.Record("ok", t21 + 2000L, 80L, "PadFont-1.3.21.apk", "");
    check("실패 · 12-29 21:40 · 100 ms · HTTP 503 (HTTP 5xx)"
                .equals(DownloadHistory.line(dl503_21, "12-29 21:40"))
            && "실패 · 12-29 21:40 · HTTP 503 (HTTP 5xx)"
                .equals(UpdateHistory.lastDownloadLine("failed", "", "HTTP 503", "12-29 21:40"))
            && "HTTP 503 (HTTP 5xx)"
                .equals(
                    DownloadHistory.newestFailureLabel(
                        Arrays.asList(dlOk_21, dl503_21, dl403_21))),
        "v1.3.21 download failure row pairs code and class: line · last-download line · newest failure label");
    check("성공 1 · 취소 0 · 실패 2 · HTTP 503 (HTTP 5xx) ×1, HTTP 403 (한도 초과·접근 거부) ×1"
                .equals(
                    DownloadHistory.countsLine(
                        Arrays.asList(dlOk_21, dl503_21, dl403_21)))
            && "성공 5 · 실패 5 · HTTP 503 (HTTP 5xx) ×5".equals(UpdateHistory.summaryLine(ten21)),
        "v1.3.21 pairing flows into countsLine and summaryLine reason counts");
    String long5xx21 = repeat('x', 150) + " HTTP 503 Service Unavailable";
    DownloadHistory.Record dlLong21 = new DownloadHistory.Record("failed", t21, 100L, "", long5xx21);
    check(dlLong21.detail.length() > 120 && dlLong21.detail.length() <= DownloadHistory.MAX_DETAIL_CHARS
            && "실패 · 12-29 21:40 · 100 ms · HTTP 503 (HTTP 5xx)"
                .equals(DownloadHistory.line(dlLong21, "12-29 21:40"))
            && "다운로드 실패 상세 · HTTP 5xx".equals(DownloadHistory.detailTitle(dlLong21))
            && Lang.t("update_dl_next_5xx").equals(DownloadHistory.nextAction(dlLong21))
            && "HTTP 5xx".equals(DownloadHistory.filterLabel(DownloadHistory.failureClassOf(dlLong21)))
            && "성공 0 · 취소 0 · 실패 1 · HTTP 503 (HTTP 5xx) ×1"
                .equals(DownloadHistory.countsLine(Arrays.asList(dlLong21))),
        "v1.3.21 audit: lastDownloadLine classifies the full 200-char detail (before: sanitizeError clipped it to 120 chars so an HTTP status past the clip read as plain text)");

    // ---- v1.3.21 D. [기록 요약] failure-class filter shortcuts ----
    check(Arrays.asList("5xx").equals(UpdateHistory.visibleFailureClasses(ten21))
            && "확인 · HTTP 5xx 5".equals(UpdateHistory.filterShortcutLabel("5xx", ten21))
            && UpdateHistory.filterShortcutLabel("5xx", ten21)
                .equals(
                    Lang.f(
                        "update_filter_shortcut_check",
                        UpdateHistory.chipLabel("5xx", ten21)))
            && UpdateHistory.visibleFailureClasses(new ArrayList<>()).isEmpty()
            && UpdateHistory.visibleFailureClasses(null).isEmpty()
            && UpdateHistory.visibleFailureClasses(
                    Arrays.asList(new UpdateHistory.Record(true, t21, "", 10L)))
                .isEmpty(),
        "v1.3.21 check filter shortcuts: visibleFailureClasses lists only classes with records and filterShortcutLabel reads 확인 · HTTP 5xx 5");
    List<DownloadHistory.Record> dls21 = Arrays.asList(dlOk_21, dl403_21, dl503_21);
    check(Arrays.asList("http403", "http5xx").equals(DownloadHistory.visibleFailureClasses(dls21))
            && "다운로드 · HTTP 5xx 1".equals(DownloadHistory.filterShortcutLabel("http5xx", dls21))
            && "다운로드 · HTTP 403 1".equals(DownloadHistory.filterShortcutLabel("http403", dls21))
            && DownloadHistory.visibleFailureClasses(Arrays.asList(dlOk_21)).isEmpty()
            && DownloadHistory.visibleFailureClasses(null).isEmpty(),
        "v1.3.21 download filter shortcuts: visibleFailureClasses in chip order and 다운로드 · HTTP 5xx 1 label");
    String summarySrc21 = methodBody(mainSrc21, "private void showUpdateSummaryDialog()");
    check(mainSrc21.contains("private static final int SUMMARY_MAX_FILTER_SHORTCUTS = 2;")
            && mainSrc21.contains("private static final int SUMMARY_MAX_BUTTONS = 6;")
            && summarySrc21.contains(
                "Math.min(SUMMARY_MAX_FILTER_SHORTCUTS, Math.max(0, SUMMARY_MAX_BUTTONS - baseButtons))")
            && summarySrc21.contains(
                "UpdateHistory.summaryFilterShortcuts(checks, downloads, checkFilter, dlFilter, maxShortcuts)")
            && summarySrc21.contains("if (sc.downloads) {")
            && summarySrc21.contains("UpdateHistory.filterShortcutLabel(key, checks)")
            && summarySrc21.contains("DownloadHistory.filterShortcutLabel(key, downloads)")
            && summarySrc21.contains(".putString(P_UPDATE_HISTORY_FILTER, key)")
            && summarySrc21.contains(".putString(P_UPDATE_DL_FILTER, key)")
            && summarySrc21.contains(".putBoolean(P_UPDATE_RECORDS_OPEN, true)")
            && summarySrc21.indexOf("UpdateHistory.filterShortcutLabel(key, checks)")
                < summarySrc21.indexOf("Lang.t(\"update_share_btn\")"),
        "v1.3.21 [기록 요약] shortcuts: check then download failure classes, capped at 2 and whole column ≤ 6 buttons, tapping sets the filter + expands records");
    int bothBase21 = 1 + 1 + 1 + 2;
    int oneBase21 = 1 + 1 + 0 + 2;
    check(Math.min(2, Math.max(0, 6 - bothBase21)) == 1
            && Math.min(2, Math.max(0, 6 - oneBase21)) == 2,
        "v1.3.21 summary button cap: 5 base buttons leave one shortcut, 4 leave two — never past six buttons");

    // ---- v1.3.21 E. card check-history fold wiring ----
    String cardSrc21 = methodBody(mainSrc21, "private void buildUpdateCard(LinearLayout body)");
    check(cardSrc21.contains("UpdateHistory.collapsible(shownHistory)")
            && cardSrc21.contains("UpdateHistory.visibleRecords(shownHistory, !histCollapsible || histExpanded)")
            && cardSrc21.contains("UpdateHistory.toggleLabel(histExpanded)")
            && cardSrc21.contains("UpdateHistory.toggleA11y(shownHistory, histExpanded)")
            && cardSrc21.contains("uiPrefs.edit().putBoolean(P_UPDATE_HISTORY_OPEN, !histExpanded).apply();")
            && cardSrc21.contains("if (!UpdateHistory.collapsible(shownHistory)\n          && uiPrefs.contains(P_UPDATE_HISTORY_OPEN)) {")
            && cardSrc21.indexOf("if (histCollapsible) {")
                < cardSrc21.indexOf("Lang.t(\"update_history_clear_btn\")")
            && cardSrc21.indexOf("UpdateHistory.visibleRecords(shownHistory, !histCollapsible || histExpanded)")
                < cardSrc21.indexOf(
                    "Views.callout(body, Views.Tone.WARNING, Lang.t(\"update_next_title\"), nextAction);"),
        "v1.3.21 card fold wiring: 6+ check rows fold to the newest 5 behind [자세히 보기] in update_history_open (pref dropped when not collapsible), toggle sits beside [기록 비우기]");

    // ---- v1.3.21 F. audit: newest-failure identity includes the masked SHA-256 prefixes ----
    DownloadHistory.Record shaA21 =
        new DownloadHistory.Record("sha", t21, 90L, "", "SHA-256 mismatch", "aaaaaaaaaaaaaaaa", "bbbbbbbbbbbbbbbb");
    DownloadHistory.Record shaB21 =
        new DownloadHistory.Record("sha", t21, 90L, "", "SHA-256 mismatch", "cccccccccccccccc", "dddddddddddddddd");
    check(DownloadHistory.isNewestFailure(shaA21, Arrays.asList(shaA21, shaB21))
            && !DownloadHistory.isNewestFailure(shaB21, Arrays.asList(shaA21, shaB21))
            && DownloadHistory.isNewestFailure(shaB21, Arrays.asList(shaB21, shaA21)),
        "v1.3.21 audit: isNewestFailure also compares the masked SHA-256 prefixes — an older same-time checksum failure with different hashes is not offered [다시 다운로드]");

    // ---- v1.3.21 G. Lang: shortcut templates + fold labels in six languages ----
    for (String code : Lang.CODES) {
      check(Lang.hasKey("update_filter_shortcut_check") && Lang.hasKey("update_filter_shortcut_dl")
              && Lang.format(code, "update_filter_shortcut_check", "HTTP 5xx 1").contains("HTTP 5xx 1")
              && Lang.format(code, "update_filter_shortcut_dl", "HTTP 5xx 1").contains("HTTP 5xx 1")
              && !Lang.format(code, "update_filter_shortcut_check", "x").equals("update_filter_shortcut_check")
              && !Lang.format(code, "update_filter_shortcut_dl", "x").equals("update_filter_shortcut_dl")
              && !Lang.t(code, "update_history_more").equals("update_history_more")
              && !Lang.t(code, "update_history_less").equals("update_history_less"),
          "v1.3.21 Lang (" + code + "): update_filter_shortcut_check · update_filter_shortcut_dl templates and the fold labels exist");
    }
    check("확인 · HTTP 5xx 1".equals(Lang.format("ko", "update_filter_shortcut_check", "HTTP 5xx 1"))
            && "다운로드 · HTTP 5xx 1".equals(Lang.format("ko", "update_filter_shortcut_dl", "HTTP 5xx 1"))
            && "Check · HTTP 5xx 1".equals(Lang.format("en", "update_filter_shortcut_check", "HTTP 5xx 1"))
            && "Download · HTTP 5xx 1".equals(Lang.format("en", "update_filter_shortcut_dl", "HTTP 5xx 1"))
            && "자세히 보기".equals(Lang.t("ko", "update_history_more"))
            && "접기".equals(Lang.t("ko", "update_history_less"))
            && "Show all".equals(Lang.t("en", "update_history_more"))
            && "Collapse".equals(Lang.t("en", "update_history_less")),
        "v1.3.21 Korean/English wording: 확인 · HTTP 5xx 1 · 다운로드 · HTTP 5xx 1 · 자세히 보기 / 접기");

    System.out.println("PASS: AppUpdater v1.3.21 checks (" + checks + ")");
  }

  private static void v1322Tests() throws Exception {
    // ==================================================================== v1.3.22
    // ---- v1.3.22 A. TLS failure-class chip + counts (PayCal v0.6.9 parity) ----
    check("tls".equals(UpdateHistory.FILTER_TLS) && "tls".equals(DownloadHistory.FILTER_TLS)
            && UpdateHistory.categoryFilterCount() == 6
            && "tls".equals(UpdateHistory.categoryFilterKeyAt(4))
            && "other".equals(UpdateHistory.categoryFilterKeyAt(5))
            && UpdateHistory.isCategoryFilter("tls")
            && "TLS".equals(UpdateHistory.categoryLabel("tls"))
            && "TLS".equals(UpdateHistory.filterLabel("tls"))
            && UpdateHistory.isValidFilter("tls")
            && "tls".equals(UpdateHistory.sanitizeStoredFilter("tls"))
            && "tls".equals(UpdateHistory.migrateStoredFilter(" tls "))
            && "tls".equals(UpdateHistory.normalizeFilter(" tls "))
            && DownloadHistory.filterCount() == 10
            && "tls".equals(DownloadHistory.filterKeyAt(8))
            && "other".equals(DownloadHistory.filterKeyAt(9))
            && DownloadHistory.isFilterKey("tls") && DownloadHistory.isValidFilter("tls")
            && "tls".equals(DownloadHistory.migrateStoredFilter(" tls "))
            && "TLS".equals(DownloadHistory.filterLabel("tls")),
        "v1.3.22 TLS class: FILTER_TLS=tls on both histories (6 check · 10 download keys), label TLS, valid/stored/migrated");
    check("tls".equals(UpdateHistory.failureCategory("SSL handshake failed"))
            && "tls".equals(UpdateHistory.failureCategory("javax.net.ssl.SSLHandshakeException: certificate verify failed"))
            && "tls".equals(UpdateHistory.failureCategory("trust anchor for certification path not found"))
            && "timeout".equals(UpdateHistory.failureCategory("SSL handshake timed out"))
            && "5xx".equals(UpdateHistory.failureCategory("HTTP 503 / SSL handshake"))
            && "offline".equals(UpdateHistory.failureCategory("Unable to resolve host api.github.com ssl"))
            && "other".equals(UpdateHistory.failureCategory("HTTP 404 Not Found"))
            && "other".equals(UpdateHistory.failureCategory("invalid release JSON")),
        "v1.3.22 failureCategory: TLS gets its own class while timeout · HTTP 5xx · offline still win when their cue comes first");
    long at22 = 1_799_000_000_000L;
    UpdateHistory.Record ok22 = new UpdateHistory.Record(true, at22, "", 100L);
    UpdateHistory.Record r403 = new UpdateHistory.Record(false, at22 - 1, "HTTP 403 rate limit", 80L);
    UpdateHistory.Record r500 = new UpdateHistory.Record(false, at22 - 2, "HTTP 503 Service Unavailable", 90L);
    UpdateHistory.Record rTo = new UpdateHistory.Record(false, at22 - 3, "request timed out", 16000L);
    UpdateHistory.Record rOff = new UpdateHistory.Record(false, at22 - 4, "Unable to resolve host api.github.com", 50L);
    UpdateHistory.Record rTls = new UpdateHistory.Record(false, at22 - 5, "SSL handshake failed", 50L);
    UpdateHistory.Record rOther = new UpdateHistory.Record(false, at22 - 6, "invalid release JSON", 60L);
    List<UpdateHistory.Record> mix22 = Arrays.asList(ok22, r403, r500, rTo, rOff, rTls, rOther, null);
    check(UpdateHistory.failureCount(mix22) == 6
            && UpdateHistory.visibleCategoryFilters(mix22, "all").equals(Arrays.asList("403", "5xx", "timeout", "offline", "tls", "other"))
            && UpdateHistory.filter(mix22, "tls").size() == 1
            && UpdateHistory.filter(mix22, "tls").get(0) == rTls
            && "TLS 1".equals(UpdateHistory.chipLabel("tls", mix22))
            && "TLS 기록이 없어요.".equals(UpdateHistory.emptyFilterText("tls"))
            && "tls".equals(UpdateHistory.effectiveFilter("tls", mix22))
            && "tls".equals(UpdateHistory.effectiveFilter("tls", new ArrayList<UpdateHistory.Record>()))
            && "all".equals(UpdateHistory.effectiveFilter("tls", Arrays.asList(ok22, r500)))
            && "HTTP 403 1 · HTTP 5xx 1 · 시간 초과 1 · 오프라인 1 · TLS 1 · 그 밖의 실패 1".equals(UpdateHistory.categoryCountsLine(mix22))
            && "HTTP 403 1 · HTTP 5xx 1 · 시간 초과 1 · 오프라인 1 · TLS 1 · 그 밖의 실패 1".equals(UpdateHistory.summaryCategoryLine(mix22))
            && "확인 실패 분류: HTTP 403 1 · HTTP 5xx 1 · 시간 초과 1 · 오프라인 1 · TLS 1 · 그 밖의 실패 1".equals(UpdateHistory.diagShareCheckLine(mix22))
            && "확인 · TLS 1".equals(UpdateHistory.filterShortcutLabel("tls", mix22))
            && UpdateHistory.visibleFailureClasses(mix22).contains("tls"),
        "v1.3.22 check TLS chip: filter/count/label/empty text, visibleCategoryFilters order, and TLS counted apart from 그 밖의 실패 in every counts line and shortcut");
    DownloadHistory.Record dlOk22 = new DownloadHistory.Record("ok", at22, 120L, "PadFont-1.3.22.apk", "");
    DownloadHistory.Record dlTls22 = new DownloadHistory.Record("failed", at22 - 1, 90L, "", "SSL handshake failed");
    DownloadHistory.Record dlTls408 = new DownloadHistory.Record("failed", at22 - 2, 90L, "", "trust anchor for certification path not found");
    DownloadHistory.Record dlOther22 = new DownloadHistory.Record("failed", at22 - 3, 90L, "", "HTTP 404 Not Found");
    DownloadHistory.Record dlTlsTimeout = new DownloadHistory.Record("failed", at22 - 4, 90L, "", "SSL connect timed out");
    DownloadHistory.Record dlShaTls = new DownloadHistory.Record("sha", at22 - 5, 90L, "", "SSL handshake failed");
    check("tls".equals(DownloadHistory.failureClassOf(dlTls22))
            && "tls".equals(DownloadHistory.failureClassOf(dlTls408))
            && "other".equals(DownloadHistory.failureClassOf(dlOther22))
            && "timeout".equals(DownloadHistory.failureClassOf(dlTlsTimeout))
            && "checksum".equals(DownloadHistory.failureClassOf(dlShaTls))
            && "http5xx".equals(DownloadHistory.failureClassOf(new DownloadHistory.Record("failed", at22, 10L, "", "HTTP 503 / SSL handshake"))),
        "v1.3.22 download failureClassOf: TLS gets its own class while timeout · sha result · HTTP 5xx still classify first");
    List<DownloadHistory.Record> dlMix22 = Arrays.asList(dlOk22, dlTls22, dlTls408, dlOther22);
    check(DownloadHistory.filter(dlMix22, "tls").size() == 2
            && DownloadHistory.countFilter(dlMix22, "tls") == 2
            && "TLS 2".equals(DownloadHistory.chipLabel("tls", dlMix22))
            && Arrays.asList("all", "ok", "tls", "other").equals(DownloadHistory.visibleFilters(dlMix22, "all"))
            && Arrays.asList("tls", "other").equals(DownloadHistory.visibleFailureClasses(dlMix22))
            && "다운로드 · TLS 2".equals(DownloadHistory.filterShortcutLabel("tls", dlMix22))
            && "tls".equals(DownloadHistory.effectiveFilter("tls", dlMix22))
            && "all".equals(DownloadHistory.effectiveFilter("tls", Arrays.asList(dlOk22)))
            && "tls".equals(DownloadHistory.effectiveFilter("tls", new ArrayList<DownloadHistory.Record>()))
            && "HTTP 403 0 · HTTP 5xx 0 · 시간 초과 0 · 체크섬 불일치 0 · 체크섬 파일 손상 0 · 저장 공간 부족 0 · TLS 2 · 그 밖의 실패 1".equals(DownloadHistory.categoryCountsLine(dlMix22))
            && "TLS 2 · 그 밖의 실패 1".equals(DownloadHistory.summaryCategoryLine(dlMix22))
            && DownloadHistory.filteredTitle("tls", dlMix22).equals("다운로드 기록 · TLS 2건 / 전체 4건")
            && "• TLS 기록이 없습니다".equals(DownloadHistory.emptyFilterText("tls")),
        "v1.3.22 download TLS chip: filter/count/labels/title/empty text, visibleFilters and counts lines count TLS apart from 그 밖의 실패");

    // ---- v1.3.22 B. category-next-action + update_next_other (PadGuard v0.3.14 · PayCal v0.6.9) ----
    check("update_next_http_403".equals(UpdateHistory.categoryNextActionKey("403"))
            && "update_next_5xx".equals(UpdateHistory.categoryNextActionKey("5xx"))
            && "update_next_timeout".equals(UpdateHistory.categoryNextActionKey("timeout"))
            && "update_next_offline".equals(UpdateHistory.categoryNextActionKey("offline"))
            && "update_next_tls".equals(UpdateHistory.categoryNextActionKey("tls"))
            && "update_next_other".equals(UpdateHistory.categoryNextActionKey("other"))
            && "update_next_tls".equals(UpdateHistory.categoryNextActionKey(" tls "))
            && "".equals(UpdateHistory.categoryNextActionKey("all"))
            && "".equals(UpdateHistory.categoryNextActionKey("success"))
            && "".equals(UpdateHistory.categoryNextActionKey("failure"))
            && "".equals(UpdateHistory.categoryNextActionKey("bogus"))
            && "".equals(UpdateHistory.categoryNextActionKey(null))
            && Lang.t("update_next_http_403").equals(UpdateHistory.categoryNextAction("403"))
            && Lang.t("update_next_5xx").equals(UpdateHistory.categoryNextAction("5xx"))
            && Lang.t("update_next_timeout").equals(UpdateHistory.categoryNextAction("timeout"))
            && Lang.t("update_next_offline").equals(UpdateHistory.categoryNextAction("offline"))
            && Lang.t("update_next_tls").equals(UpdateHistory.categoryNextAction("tls"))
            && Lang.t("update_next_other").equals(UpdateHistory.categoryNextAction("other"))
            && "".equals(UpdateHistory.categoryNextAction("all"))
            && "".equals(UpdateHistory.categoryNextAction(null)),
        "v1.3.22 categoryNextActionKey/categoryNextAction: one sentence for every failure class (six), empty for base/unknown filters");
    check("update_next_other".equals(UpdateHistory.nextActionKey("HTTP 404 Not Found"))
            && "update_next_other".equals(UpdateHistory.nextActionKey("blocked redirect"))
            && "update_next_other".equals(UpdateHistory.nextActionKey("something odd"))
            && "update_next_other".equals(UpdateHistory.nextActionKey("myhttp 500"))
            && "".equals(UpdateHistory.nextActionKey(""))
            && "".equals(UpdateHistory.nextActionKey("   "))
            && "".equals(UpdateHistory.nextActionKey(null))
            && Lang.t("update_next_other").equals(UpdateHistory.nextAction("invalid release JSON"))
            && Lang.t("update_next_other").equals(UpdateHistory.nextAction(new UpdateHistory.Record(false, at22, "odd")))
            && Lang.t("update_next_other").equals(UpdateHistory.nextAction(new UpdateHistory.Record(false, at22, "")))
            && "".equals(UpdateHistory.nextAction(ok22))
            && "".equals(UpdateHistory.nextAction((UpdateHistory.Record) null)),
        "v1.3.22 update_next_other: every remaining non-blank failure and reasonless failed record get the other-class sentence; blank/null stay empty");
    check(Lang.t("update_next_other").contains("403") && Lang.t("update_next_other").contains("[업데이트 확인]")
            && Lang.t("update_next_other").contains("[릴리스 페이지 열기]")
            && !Lang.t("update_next_other").contains("HTTP 5xx")
            && !Lang.t("update_next_other").contains("TLS)"),
        "v1.3.22 update_next_other wording: names response format · blocked · non-403 4xx and points at [업데이트 확인] / [릴리스 페이지 열기]");
    for (String code : Lang.CODES) {
      check(Lang.hasKey("update_next_other") && Lang.hasKey("update_dl_class_tls")
              && !Lang.t(code, "update_next_other").equals("update_next_other")
              && !Lang.t(code, "update_next_other").trim().isEmpty()
              && "TLS".equals(Lang.t(code, "update_dl_class_tls"))
              && !Lang.t(code, "update_next_other").contains("%"),
          "v1.3.22 Lang (" + code + "): update_next_other and update_dl_class_tls exist (TLS label in all six languages)");
    }
    check(!Lang.t("ko", "update_next_other").equals(Lang.t("en", "update_next_other"))
            && !Lang.t("en", "update_next_other").equals(Lang.t("ja", "update_next_other")),
        "v1.3.22 update_next_other is translated per language, not English copied over");

    // ---- v1.3.22 C. tap the selected class chip again to clear to 전체 (SmoothOS v0.6.3 · PadRemote v0.1.41) ----
    check("all".equals(UpdateHistory.toggleSelection("5xx", "5xx"))
            && "all".equals(UpdateHistory.toggleSelection("tls", "tls"))
            && "all".equals(UpdateHistory.toggleSelection(" tls ", "tls"))
            && "all".equals(UpdateHistory.toggleSelection(" 403 ", "403"))
            && "5xx".equals(UpdateHistory.toggleSelection("all", "5xx"))
            && "403".equals(UpdateHistory.toggleSelection("5xx", "403"))
            && "tls".equals(UpdateHistory.toggleSelection("all", "tls"))
            && "other".equals(UpdateHistory.toggleSelection("tls", "other"))
            && "success".equals(UpdateHistory.toggleSelection("success", "success"))
            && "failure".equals(UpdateHistory.toggleSelection("failure", "failure"))
            && "success".equals(UpdateHistory.toggleSelection("5xx", "success"))
            && "all".equals(UpdateHistory.toggleSelection("5xx", "all"))
            && "all".equals(UpdateHistory.toggleSelection("tls", "bogus"))
            && "all".equals(UpdateHistory.toggleSelection(null, null)),
        "v1.3.22 UpdateHistory.toggleSelection: a second tap on the selected failure-class chip clears to 전체, other taps select as-is, base chips keep plain selection");
    check("all".equals(DownloadHistory.toggleSelection("tls", "tls"))
            && "all".equals(DownloadHistory.toggleSelection("space", "space"))
            && "all".equals(DownloadHistory.toggleSelection(" tls ", "tls"))
            && "tls".equals(DownloadHistory.toggleSelection("all", "tls"))
            && "space".equals(DownloadHistory.toggleSelection("tls", "space"))
            && "ok".equals(DownloadHistory.toggleSelection("ok", "ok"))
            && "all".equals(DownloadHistory.toggleSelection("ok", "all"))
            && "ok".equals(DownloadHistory.toggleSelection("tls", "ok"))
            && "tls".equals(DownloadHistory.toggleSelection("ok", "tls"))
            && "all".equals(DownloadHistory.toggleSelection("tls", "bogus")),
        "v1.3.22 DownloadHistory.toggleSelection: tapping the selected class chip again clears to 전체 (전체 · 성공 keep plain selection)");
    String main32 = read("src/dev/warage/padfont/MainActivity.java");
    String card32 = methodBody(main32, "private void buildUpdateCard(LinearLayout body)");
    String popup32 = methodBody(main32, "private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)");
    String summary32 = methodBody(main32, "private void showUpdateSummaryDialog()");
    check(countOf(card32, "UpdateHistory.toggleSelection(currentFilter, f)") == 2
            && card32.contains("String next = UpdateHistory.toggleSelection(currentFilter, f);")
            && card32.contains("uiPrefs.edit().putString(P_UPDATE_HISTORY_FILTER, next).apply();")
            && card32.contains("String next = DownloadHistory.toggleSelection(currentDlFilter, f);")
            && card32.contains("uiPrefs.edit().putString(P_UPDATE_DL_FILTER, next).apply();")
            && !card32.contains("if (f.equals(currentFilter)) return;")
            && !card32.contains("if (f.equals(currentDlFilter)) return;"),
        "v1.3.22 card chip wiring: both check chip rows and the download chip row select through toggleSelection and store the returned filter");
    check(card32.contains("String categoryNext = UpdateHistory.categoryNextAction(currentFilter);")
            && card32.contains("if (!categoryNext.isEmpty()) nextAction = categoryNext;")
            && card32.indexOf("String nextAction = UpdateHistory.nextAction(checkHistory.get(0));")
                < card32.indexOf("String categoryNext = UpdateHistory.categoryNextAction(currentFilter);")
            && card32.indexOf("if (!categoryNext.isEmpty()) nextAction = categoryNext;")
                < card32.indexOf("if (nextAction.isEmpty() && lastUpdateCheckMs > 0L && !lastUpdateOk) {")
            && popup32.contains("String dialogCategoryNext = UpdateHistory.categoryNextAction(dialogFilter);")
            && popup32.contains("if (!dialogCategoryNext.isEmpty()) dialogNext = dialogCategoryNext;"),
        "v1.3.22 next-action wiring: a selected failure-class filter leads the callout on the card and the update popup before the last-error fallback");

    // ---- v1.3.22 D. [되돌리기] confirmation survives recreation (undoDialogKind · canUndo · dialogDismissHook) ----
    String emptyCheckStashJson = "[]";
    check(UpdateHistory.canUndo("raw", 3, "") && UpdateHistory.canUndo("raw", 3, null)
            && UpdateHistory.canUndo("raw", 3, emptyCheckStashJson)
            && !UpdateHistory.canUndo("", 3, "") && !UpdateHistory.canUndo(null, 3, "")
            && !UpdateHistory.canUndo("raw", 0, "") && !UpdateHistory.canUndo("raw", -1, "")
            && !UpdateHistory.canUndo("raw", 3, "[{\"ok\":true,\"at\":1790070000000,\"error\":\"\"}]")
            && DownloadHistory.canUndo("raw", 2, " ") && DownloadHistory.canUndo("raw", 2, "[]")
            && DownloadHistory.canUndo("raw", 2, null)
            && !DownloadHistory.canUndo("", 2, "") && !DownloadHistory.canUndo(null, 2, "")
            && !DownloadHistory.canUndo("raw", 0, "") && !DownloadHistory.canUndo("raw", -2, "")
            && !DownloadHistory.canUndo("raw", 2, "[{\"result\":\"ok\",\"at\":1790070000000}]"),
        "v1.3.22 canUndo: a stash with records + positive count restores only while the stored history parses to no records (matches the undo guard)");
    String showCheckUndo32 = methodBody(main32, "private void showCheckHistoryUndoDialog(final int cleared)");
    String showDlUndo32 = methodBody(main32, "private void showDownloadHistoryUndoDialog(final int cleared)");
    String attach32 = methodBody(main32, "private void attachDialogDismissHook(AlertDialog dialog)");
    String restore32 = methodBody(main32, "private void restoreUndoDialogAfterRecreate()");
    String undoableCheck32 = methodBody(main32, "private int undoableCheckHistoryCount()");
    String undoableDl32 = methodBody(main32, "private int undoableDownloadHistoryCount()");
    String onCreate32 = methodBody(main32, "protected void onCreate(Bundle state)");
    String restoreState32 = methodBody(main32, "private void restoreState(Bundle state)");
    String save32 = methodBody(main32, "protected void onSaveInstanceState(Bundle out)");
    check(main32.contains("private String undoDialogKind = \"\";")
            && main32.contains("private Runnable dialogDismissHook;")
            && save32.contains("out.putString(\"undoDialog\", undoDialogKind);")
            && restoreState32.contains("String undoKind = state.getString(\"undoDialog\", \"\");")
            && restoreState32.contains("undoDialogKind = \"check\".equals(undoKind) || \"download\".equals(undoKind) ? undoKind : \"\";")
            && onCreate32.contains("restoreUndoDialogAfterRecreate();")
            && onCreate32.indexOf("restoreUndoDialogAfterRecreate();") > onCreate32.indexOf("refreshStatus();")
            && onCreate32.indexOf("restoreUndoDialogAfterRecreate();") < onCreate32.indexOf("maybeAutoCheckUpdate();"),
        "v1.3.22 undo dialog state: undoDialogKind + dialogDismissHook fields, saved as undoDialog, only check/download accepted on restore, re-shown after render/refreshStatus in onCreate");
    check(showCheckUndo32.contains("dialogDismissHook = () -> undoDialogKind = \"\";")
            && showCheckUndo32.contains("attachDialogDismissHook(dialog);")
            && showCheckUndo32.contains("dialog.show();\n    undoDialogKind = \"check\";")
            && showDlUndo32.contains("dialogDismissHook = () -> undoDialogKind = \"\";")
            && showDlUndo32.contains("attachDialogDismissHook(dialog);")
            && showDlUndo32.contains("dialog.show();\n    undoDialogKind = \"download\";")
            && attach32.contains("final Runnable onDismissed = dialogDismissHook;")
            && attach32.contains("dialogDismissHook = null;")
            && attach32.contains("dialog.setOnDismissListener(")
            && restore32.contains("\"check\".equals(kind)")
            && restore32.contains("undoableCheckHistoryCount()")
            && restore32.contains("undoableDownloadHistoryCount()")
            && undoableCheck32.contains("synchronized (CHECK_HISTORY_LOCK) {")
            && undoableCheck32.contains("UpdateHistory.canUndo(")
            && undoableDl32.contains("synchronized (UPDATE_DOWNLOAD_HISTORY_LOCK) {")
            && undoableDl32.contains("DownloadHistory.canUndo("),
        "v1.3.22 undo dialog recreation: the hook clears undoDialogKind on any dismissal, restoreUndoDialogAfterRecreate re-shows it only when canUndo holds under each history lock");

    // ---- v1.3.22 E. audit fixes ----
    // E1: categoryCountsLine skipped unknown result codes only after its 10-record window count.
    List<DownloadHistory.Record> unknownHead22 = new ArrayList<>();
    unknownHead22.add(new DownloadHistory.Record("bogus", at22, 10L, "", ""));
    for (int i = 0; i < 9; i++) {
      unknownHead22.add(new DownloadHistory.Record("ok", at22 - i - 1, 10L, "PadFont-1.3.22.apk", ""));
    }
    unknownHead22.add(new DownloadHistory.Record("failed", at22 - 20, 10L, "", "HTTP 503 Service Unavailable"));
    check(DownloadHistory.validCount(unknownHead22) == 10
            && DownloadHistory.failureCount(unknownHead22) == 1
            && !"실패 없음".equals(DownloadHistory.categoryCountsLine(unknownHead22))
            && "HTTP 403 0 · HTTP 5xx 1 · 시간 초과 0 · 체크섬 불일치 0 · 체크섬 파일 손상 0 · 저장 공간 부족 0 · TLS 0 · 그 밖의 실패 0"
                .equals(DownloadHistory.categoryCountsLine(unknownHead22)),
        "v1.3.22 audit: categoryCountsLine skips an unknown result code before its newest-10 window — before, it counted the unknown record as a slot and printed 실패 없음 while failureCount and the 5xx chip saw one failure");
    List<DownloadHistory.Record> unknownMix22 = new ArrayList<>();
    unknownMix22.add(new DownloadHistory.Record("bogus", at22, 10L, "", ""));
    unknownMix22.add(new DownloadHistory.Record("ok", at22 - 1, 10L, "PadFont-1.3.22.apk", ""));
    unknownMix22.add(new DownloadHistory.Record("failed", at22 - 2, 10L, "", "HTTP 503 Service Unavailable"));
    unknownMix22.add(new DownloadHistory.Record("failed", at22 - 3, 10L, "", "SSL handshake failed"));
    check(DownloadHistory.validCount(unknownMix22) == 3
            && DownloadHistory.failureCount(unknownMix22) == 2
            && DownloadHistory.countFilter(unknownMix22, "http5xx") == 1
            && DownloadHistory.countFilter(unknownMix22, "tls") == 1
            && DownloadHistory.categoryCountsLine(unknownMix22)
                .equals(DownloadHistory.categoryCountsLine(unknownMix22.subList(1, 4))),
        "v1.3.22 audit: categoryCountsLine on a list with an unknown result equals the same list without it (same window as validCount · failureCount · filter)");
    // E2: filterShortcutLabel returned a button label for non-class filters.
    check("".equals(UpdateHistory.filterShortcutLabel("all", mix22))
            && "".equals(UpdateHistory.filterShortcutLabel("success", mix22))
            && "".equals(UpdateHistory.filterShortcutLabel("failure", mix22))
            && "".equals(UpdateHistory.filterShortcutLabel("bogus", mix22))
            && "".equals(UpdateHistory.filterShortcutLabel(null, mix22))
            && "확인 · TLS 1".equals(UpdateHistory.filterShortcutLabel("tls", mix22))
            && "".equals(DownloadHistory.filterShortcutLabel("all", dlMix22))
            && "".equals(DownloadHistory.filterShortcutLabel("ok", dlMix22))
            && "".equals(DownloadHistory.filterShortcutLabel("bogus", dlMix22))
            && "".equals(DownloadHistory.filterShortcutLabel(null, dlMix22))
            && "다운로드 · TLS 2".equals(DownloadHistory.filterShortcutLabel("tls", dlMix22)),
        "v1.3.22 audit: filterShortcutLabel gives a label only to a failure-class filter — 전체 · 성공 · 실패/unknown return \"\" like the sibling apps");
    // E3: the [기록 요약] shortcut did not open the side's own 5-row fold.
    check(summary32.contains("if (sc.downloads) {")
            && summary32.indexOf(".putString(P_UPDATE_HISTORY_FILTER, key)")
                < summary32.indexOf(".putBoolean(P_UPDATE_HISTORY_OPEN, true)")
            && summary32.indexOf(".putBoolean(P_UPDATE_RECORDS_OPEN, true)")
                < summary32.indexOf(".putBoolean(P_UPDATE_HISTORY_OPEN, true)")
            && summary32.indexOf(".putString(P_UPDATE_DL_FILTER, key)")
                < summary32.indexOf(".putBoolean(P_UPDATE_DL_HISTORY_OPEN, true)")
            && summary32.indexOf(".putBoolean(P_UPDATE_RECORDS_OPEN, true)")
                < summary32.indexOf(".putBoolean(P_UPDATE_DL_HISTORY_OPEN, true)"),
        "v1.3.22 audit: [기록 요약] filter shortcuts also set update_history_open / update_dl_history_open so a 6+ row class is not left folded at 5 after the jump");
    // E4: undoClearDownloadHistory used a raw trim test instead of the parse test canUndo uses.
    String undoDl32 = methodBody(main32, "private int undoClearDownloadHistory()");
    check(undoDl32.contains("if (!DownloadHistory.parse(safeStringPref(p, P_UPDATE_DOWNLOAD_HISTORY, \"\")).isEmpty()) {")
            && !undoDl32.contains("trim().isEmpty()")
            && methodBody(main32, "private int undoClearCheckHistory()")
                .contains("if (!UpdateHistory.parse(safeStringPref(p, P_UPDATE_HISTORY, \"\")).isEmpty()) return 0;"),
        "v1.3.22 audit: undoClearDownloadHistory now allows restoring when the stored download value parses to no records (\"\" · \"[]\" · damaged) — the same guard as UpdateHistory undo and canUndo");

    System.out.println("PASS: AppUpdater v1.3.22 checks (" + checks + ")");
  }


  private static void v1323Tests() throws Exception {
    // ==================================================================== v1.3.23
    // ---- v1.3.23 A. UpdateStorage (NextStop v0.1.42 · PadGuard v0.3.15 · SmoothOS v0.6.4 parity) ----
    File sdir = Files.createTempDirectory("padfont-storage-test").toFile();
    long now = System.currentTimeMillis();
    java.io.FileOutputStream fo;
    File pendingApk = new File(sdir, "PadFont-1.3.23.apk");
    fo = new java.io.FileOutputStream(pendingApk); fo.write(new byte[1000]); fo.close();
    File pendingIdsig = new File(sdir, "PadFont-1.3.23.apk.idsig");
    fo = new java.io.FileOutputStream(pendingIdsig); fo.write(new byte[40]); fo.close();
    File pendingPart = new File(sdir, "PadFont-1.3.23.apk.part");
    fo = new java.io.FileOutputStream(pendingPart); fo.write(new byte[50]); fo.close();
    File oldIdsig = new File(sdir, "PadFont-1.3.21.apk.idsig");
    fo = new java.io.FileOutputStream(oldIdsig); fo.write(new byte[200]); fo.close();
    File oldPart = new File(sdir, "PadFont-1.3.20.apk.part");
    fo = new java.io.FileOutputStream(oldPart); fo.write(new byte[300]); fo.close();
    check(oldPart.setLastModified(now - AppUpdater.STALE_PART_AGE_MS - 60_000L), "v1.3.23 storage fixture: old .part age");
    File recentPart = new File(sdir, "PadFont-1.3.19.apk.part");
    fo = new java.io.FileOutputStream(recentPart); fo.write(new byte[250]); fo.close();
    check(recentPart.setLastModified(now - 3_600_000L), "v1.3.23 storage fixture: recent .part age");
    File foreign = new File(sdir, "PadCTS-1.3.25.apk.idsig");
    fo = new java.io.FileOutputStream(foreign); fo.write(new byte[70]); fo.close();
    File dirNamed = new File(sdir, "PadFont-1.3.18.apk.idsig");
    check(dirNamed.mkdirs(), "v1.3.23 storage fixture: directory with .idsig name");
    File target = new File(sdir, "target.bin");
    fo = new java.io.FileOutputStream(target); fo.write(new byte[500]); fo.close();
    File linkIdsig = new File(sdir, "PadFont-1.3.17.apk.idsig");
    boolean links = true;
    try { Files.createSymbolicLink(linkIdsig.toPath(), target.toPath()); } catch (Exception e) { links = false; }

    List<UpdateStorage.Leftover> found = UpdateStorage.scan(sdir, "PadFont-1.3.23.apk", now);
    check(AppUpdater.STALE_PART_AGE_MS == 6L * 60L * 60L * 1000L
            && UpdateStorage.MAX_SCAN_FILES == 512
            && found.size() == (links ? 3 : 2),
        "v1.3.23 UpdateStorage.scan: pending companions, a recent .part, a foreign prefix and a directory named .idsig are skipped (found=" + found.size() + ")");
    boolean hasOldIdsig = false, hasOldPart = false, hasLink = false;
    for (UpdateStorage.Leftover l : found) {
      if (l.name.equals("PadFont-1.3.21.apk.idsig") && l.sizeBytes == 200 && !l.symlink && !l.part) hasOldIdsig = true;
      if (l.name.equals("PadFont-1.3.20.apk.part") && l.sizeBytes == 300 && !l.symlink && l.part) hasOldPart = true;
      if (l.name.equals("PadFont-1.3.17.apk.idsig") && l.sizeBytes == 0 && l.symlink && !l.part) hasLink = true;
    }
    check(hasOldIdsig && hasOldPart && (!links || hasLink)
            && (found.size() < 2 || found.get(0).name.compareTo(found.get(1).name) < 0)
            && (found.size() < 3 || found.get(1).name.compareTo(found.get(2).name) < 0)
            && UpdateStorage.totalBytes(found) == (links ? 500L : 500L)
            && UpdateStorage.totalBytes(null) == 0L,
        "v1.3.23 UpdateStorage.scan: sorted leftovers with sizes; a symlink counts 0 bytes and marks symlink; totalBytes sums");
    List<UpdateStorage.Leftover> noPending = UpdateStorage.scan(sdir, "", now);
    check(noPending.size() == (links ? 4 : 3),
        "v1.3.23 UpdateStorage.scan: with no waiting file the <pending> companions are leftovers too (count=" + noPending.size() + ")");
    List<UpdateStorage.Leftover> unsafePending = UpdateStorage.scan(sdir, "../../evil/PadFont-1.3.23.apk", now);
    check(unsafePending.size() == noPending.size(),
        "v1.3.23 UpdateStorage.scan: an unsafe pending name protects nothing (same count as no pending)");
    // A link named like a .part is a link, not an in-flight download — counted even when fresh.
    File linkPart = new File(sdir, "PadFont-1.3.16.apk.part");
    if (links) {
      Files.createSymbolicLink(linkPart.toPath(), target.toPath());
      List<UpdateStorage.Leftover> withLinkPart = UpdateStorage.scan(sdir, "", now);
      boolean sawLinkPart = false;
      for (UpdateStorage.Leftover l : withLinkPart) if (l.name.equals("PadFont-1.3.16.apk.part") && l.symlink && l.part) sawLinkPart = true;
      check(sawLinkPart && withLinkPart.size() == noPending.size() + 1,
          "v1.3.23 UpdateStorage.scan: a symlinked .part is a leftover (link itself, 0 bytes) even when fresh");
    }
    // Directory that is itself a symlink or not a directory is never scanned or cleaned.
    File dirLink = new File(sdir.getParentFile(), "padfont-storage-link-" + System.nanoTime());
    boolean dirLinkMade = false;
    if (links) {
      try { Files.createSymbolicLink(dirLink.toPath(), sdir.toPath()); dirLinkMade = true; } catch (Exception ignored) {}
    }
    if (dirLinkMade) {
      check(UpdateStorage.scan(dirLink, "PadFont-1.3.23.apk", now).isEmpty()
              && UpdateStorage.clean(dirLink, "PadFont-1.3.23.apk", now).removedCount == 0
              && UpdateStorage.clean(foreign, "PadFont-1.3.23.apk", now).removedCount == 0
              && UpdateStorage.scan(null, "", now).isEmpty()
              && UpdateStorage.clean(null, "", now).failedCount == 0,
          "v1.3.23 UpdateStorage: a directory that is a symlink, a file passed as dir and null are never scanned or cleaned");
    }
    long beforeBytes = UpdateStorage.totalBytes(UpdateStorage.scan(sdir, "PadFont-1.3.23.apk", now));
    UpdateStorage.CleanResult cr = UpdateStorage.clean(sdir, "PadFont-1.3.23.apk", now);
    check(cr.removedCount == found.size() + (links ? 1 : 0) && cr.failedCount == 0
            && cr.freedBytes == beforeBytes
            && !oldIdsig.exists() && !oldPart.exists()
            && (!links || (!linkIdsig.exists() && !linkPart.exists() && target.exists()))
            && pendingApk.exists() && pendingIdsig.exists() && pendingPart.exists()
            && recentPart.exists() && foreign.exists() && dirNamed.isDirectory() && target.exists(),
        "v1.3.23 UpdateStorage.clean: removes only the scanned leftovers (link itself, target kept); pending companions, recent .part, foreign file and directories stay");
    UpdateStorage.CleanResult again = UpdateStorage.clean(sdir, "PadFont-1.3.23.apk", now);
    check(again.removedCount == 0 && again.failedCount == 0 && again.freedBytes == 0L
            && UpdateStorage.cleanToast(again.removedCount, again.freedBytes, again.failedCount)
                .equals("정리할 오래된 파일이 없어요."),
        "v1.3.23 UpdateStorage.clean: a second cleanup removes nothing and toasts 정리할 오래된 파일이 없어요.");
    check(UpdateStorage.cleanToast(0, 0L, 2).equals("오래된 파일을 지우지 못했습니다")
            && UpdateStorage.cleanToast(2, 1500L, 1).equals("오래된 파일 2건 정리 · 1건은 지우지 못했습니다")
            && UpdateStorage.cleanToast(2, 1500L, 0).equals("오래된 파일 2건 · 1.50 KB를 정리했습니다"),
        "v1.3.23 UpdateStorage.cleanToast: honest all-failed · partial · cleaned messages in decimal KB");
    check(UpdateStorage.spaceLine(false, 0L, 0, 0L).isEmpty()
            && UpdateStorage.spaceLine(true, 1000L, 0, 0L)
                .equals("저장 공간 정리 · 받아 둔 업데이트 파일 1.00 KB · 오래된 .idsig/.part 없음")
            && UpdateStorage.spaceLine(true, 692050L, 3, 1500L)
                .equals("저장 공간 정리 · 받아 둔 업데이트 파일 692.05 KB · 오래된 .idsig/.part 3건 1.50 KB")
            && UpdateStorage.spaceLine(false, 0L, 2, 3150L)
                .equals("저장 공간 정리 · 오래된 .idsig/.part 2건 3.15 KB")
            && UpdateStorage.cleanButtonA11y(0, 0L).isEmpty()
            && UpdateStorage.cleanButtonA11y(2, 3150L).equals("오래된 .idsig·.part 파일 2건 (3.15 KB) 정리"),
        "v1.3.23 UpdateStorage.spaceLine / cleanButtonA11y: decimal KB/MB caption combinations and nothing-to-show empty line");
    check(AppUpdater.regularFileSizeNoFollow(target) == 500L
            && AppUpdater.regularFileSizeNoFollow(dirNamed) == 0L
            && AppUpdater.regularFileSizeNoFollow(pendingApk) == 1000L
            && (!links || AppUpdater.regularFileSizeNoFollow(linkIdsig) == 0L)
            && AppUpdater.regularFileSizeNoFollow(null) == 0L,
        "v1.3.23 AppUpdater.regularFileSizeNoFollow: regular file size only — directory, symlink and null give 0");
    for (File f : sdir.listFiles()) if (f != null && f.isFile() && !AppUpdater.isSymlink(f)) f.delete();
    for (File f : sdir.listFiles()) if (f != null) f.delete();
    sdir.delete();
    target.getParentFile().delete();

    // ---- v1.3.23 B. pending APK pre-install notice + meta line + 9-arg detailMessage ----
    String minWarn = UpdateHistory.pendingCompatNotice(37, 67, 35, 66);
    String sameWarn = UpdateHistory.pendingCompatNotice(28, 67, 35, 67);
    check(minWarn.contains("Android API 37") && minWarn.contains("API 35")
            && sameWarn.contains("versionCode") && sameWarn.contains("67")
            && UpdateHistory.pendingCompatNotice(28, 67, 35, 66).isEmpty()
            && UpdateHistory.pendingCompatNotice(0, 0, 35, 0).isEmpty()
            && UpdateHistory.pendingCompatNotice(0, 67, 0, 66).isEmpty()
            && UpdateHistory.pendingCompatNotice(-3, -1, 35, 67).isEmpty()
            && UpdateHistory.pendingCompatNotice(37, 67, 35, 67).contains("Android API 37")
            && UpdateHistory.pendingCompatNotice(2000, 0, 1, 0).contains("999")
            && UpdateHistory.pendingCompatNotice(0, Long.MAX_VALUE, 35, Long.MAX_VALUE).contains("9999999999"),
        "v1.3.23 pendingCompatNotice: minSdk newer than device or same versionCode warns; minSdk wins; unknown/zero never warns; huge values clamp");
    check(UpdateHistory.pendingCompatNotice(37, 67, 35, 66).equals(DownloadHistory.pendingCompatNotice(37, 67, 35, 66))
            && UpdateHistory.pendingCompatNotice(28, 67, 35, 67).equals(DownloadHistory.pendingCompatNotice(28, 67, 35, 67))
            && UpdateHistory.pendingCompatNotice(28, 67, 35, 66).equals(DownloadHistory.pendingCompatNotice(28, 67, 35, 66)),
        "v1.3.23 DownloadHistory.pendingCompatNotice delegates to the same rule as UpdateHistory");
    check(DownloadHistory.pendingMetaLine(67, 28).equals("versionCode 67 · minSdk 28")
            && DownloadHistory.pendingMetaLine(52, 0).equals("versionCode 52")
            && DownloadHistory.pendingMetaLine(0, 28).equals("minSdk 28")
            && DownloadHistory.pendingMetaLine(0, 0).isEmpty()
            && DownloadHistory.pendingMetaLine(Long.MAX_VALUE, 5000).equals("versionCode 9999999999 · minSdk 999")
            && DownloadHistory.pendingMetaInfoLine(67, 28).equals("대기 APK 정보 · versionCode 67 · minSdk 28")
            && DownloadHistory.pendingMetaInfoLine(0, 0).isEmpty(),
        "v1.3.23 pendingMetaLine / pendingMetaInfoLine: versionCode · minSdk line, unknown omitted, clamped, localized info line");
    long at23 = 1_800_000_000_000L;
    String sha23 = "4a7c1f92b0025ed5073a7fcf1b8de6b37f446c1a6f4ebc17c28e4099c087eaac";
    String fp23 = "408e290b…fd239d";
    DownloadHistory.Record ok23 = new DownloadHistory.Record("ok", at23, 120L, "PadFont-1.3.23.apk", "");
    DownloadHistory.Record fail23 = new DownloadHistory.Record("failed", at23 - 1000L, 90L, "", "HTTP 503 Service Unavailable");
    String d7ok = DownloadHistory.detailMessage(ok23, "12-30 17:00", "PadFont-1.3.23.apk", 653931L, sha23, fp23, AppUpdater.SIGNER_MATCH);
    String d9ok = DownloadHistory.detailMessage(ok23, "12-30 17:00", "PadFont-1.3.23.apk", 653931L, sha23, fp23, AppUpdater.SIGNER_MATCH, DownloadHistory.pendingMetaInfoLine(67, 28), "");
    String d9okNotice = DownloadHistory.detailMessage(ok23, "12-30 17:00", "PadFont-1.3.23.apk", 653931L, sha23, fp23, AppUpdater.SIGNER_MATCH, DownloadHistory.pendingMetaInfoLine(67, 28), minWarn);
    check(d9ok.equals(d7ok + "\n대기 APK 정보 · versionCode 67 · minSdk 28")
            && d9okNotice.equals(d9ok + "\n" + minWarn)
            && DownloadHistory.detailMessage(ok23, "12-30 17:00", "PadFont-1.3.23.apk", 653931L, sha23, fp23, AppUpdater.SIGNER_MATCH, "", "").equals(d7ok)
            && DownloadHistory.detailMessage(ok23, "12-30 17:00", "PadFont-1.3.23.apk", 653931L, sha23, fp23, AppUpdater.SIGNER_MATCH, "  ", null).equals(d7ok)
            && DownloadHistory.detailMessage(fail23, "12-30 17:00", "", 0L, "", "", AppUpdater.SIGNER_UNKNOWN, "", "")
                .equals(DownloadHistory.detailMessage(fail23, "12-30 17:00", "", 0L, "", "", AppUpdater.SIGNER_UNKNOWN)),
        "v1.3.23 9-arg detailMessage: appends the pending meta info line and the pre-install notice under the signer line; empty additions keep the 7-arg body");
    check(InstallCheck.pendingBlock(InstallCheck.OK, 28, 67, 35, 66).equals(InstallCheck.OK)
            && InstallCheck.pendingBlock(InstallCheck.SIGNER_MISMATCH, 37, 67, 35, 66).equals(InstallCheck.SIGNER_MISMATCH)
            && InstallCheck.pendingBlock(InstallCheck.OK, 37, 67, 35, 66).equals(InstallCheck.MIN_SDK)
            && InstallCheck.pendingBlock(InstallCheck.OK, 37, 67, 35, 67).equals(InstallCheck.MIN_SDK)
            && InstallCheck.pendingBlock(InstallCheck.OK, 28, 67, 35, 67).equals(InstallCheck.SAME_VERSION)
            && InstallCheck.pendingBlock(InstallCheck.OK, 0, 0, 35, 67).equals(InstallCheck.OK)
            && InstallCheck.pendingBlock("", 28, 67, 35, 66).equals(InstallCheck.OK)
            && InstallCheck.pendingBlock(null, 28, 67, 35, 66).equals(InstallCheck.OK)
            && InstallCheck.pendingBlock(" downgrade ", 28, 67, 35, 66).equals(InstallCheck.DOWNGRADE)
            && !InstallCheck.isBlocked(InstallCheck.OK) && !InstallCheck.isBlocked("") && !InstallCheck.isBlocked(null)
            && !InstallCheck.isBlocked("   ")
            && InstallCheck.isBlocked(InstallCheck.MIN_SDK) && InstallCheck.isBlocked(InstallCheck.SAME_VERSION)
            && InstallCheck.isBlocked(InstallCheck.SIGNER_MISMATCH)
            && "minsdk".equals(InstallCheck.MIN_SDK) && "same".equals(InstallCheck.SAME_VERSION)
            && InstallCheck.messageKey(InstallCheck.MIN_SDK).isEmpty()
            && InstallCheck.messageKey(InstallCheck.SAME_VERSION).isEmpty()
            && InstallCheck.statusKey(InstallCheck.MIN_SDK).isEmpty()
            && InstallCheck.statusKey(InstallCheck.SAME_VERSION).isEmpty(),
        "v1.3.23 InstallCheck.pendingBlock: install-check reasons first, then minSdk, then same versionCode; unknown values never block; isBlocked");

    // ---- v1.3.23 C. [기록 요약] shortcut allocation (recent-first · alternating) + 0-count hidden ----
    List<UpdateHistory.Record> chk23 = Arrays.asList(
        new UpdateHistory.Record(false, 100L, "HTTP 503 Service Unavailable"),
        new UpdateHistory.Record(false, 90L, "SSL handshake failed"),
        new UpdateHistory.Record(true, 80L, ""));
    List<DownloadHistory.Record> dl23 = Arrays.asList(
        new DownloadHistory.Record("failed", 300L, 10L, "", "HTTP 500 Internal Server Error"),
        new DownloadHistory.Record("ok", 290L, 10L, "PadFont-1.3.23.apk", ""));
    List<UpdateHistory.SummaryShortcut> oneSlotDlNewer =
        UpdateHistory.summaryFilterShortcuts(chk23, dl23, "all", "all", 1);
    check(oneSlotDlNewer.size() == 1 && oneSlotDlNewer.get(0).downloads
            && "http5xx".equals(oneSlotDlNewer.get(0).filter)
            && "다운로드 · HTTP 5xx 1".equals(DownloadHistory.filterShortcutLabel(oneSlotDlNewer.get(0).filter, dl23)),
        "v1.3.23 summaryFilterShortcuts: with one slot left the side whose newest failure is more recent wins (download here)");
    List<UpdateHistory.Record> chkNewer = Arrays.asList(
        new UpdateHistory.Record(false, 500L, "HTTP 503 Service Unavailable"));
    List<UpdateHistory.SummaryShortcut> oneSlotChkNewer =
        UpdateHistory.summaryFilterShortcuts(chkNewer, dl23, "all", "all", 1);
    check(oneSlotChkNewer.size() == 1 && !oneSlotChkNewer.get(0).downloads
            && "5xx".equals(oneSlotChkNewer.get(0).filter)
            && "확인 · HTTP 5xx 1".equals(UpdateHistory.filterShortcutLabel(oneSlotChkNewer.get(0).filter, chkNewer)),
        "v1.3.23 summaryFilterShortcuts: a newer check failure takes the single slot");
    List<UpdateHistory.Record> chkTie = Arrays.asList(
        new UpdateHistory.Record(false, 300L, "HTTP 503 Service Unavailable"));
    List<UpdateHistory.SummaryShortcut> tieSlot =
        UpdateHistory.summaryFilterShortcuts(chkTie, dl23, "all", "all", 1);
    check(tieSlot.size() == 1 && !tieSlot.get(0).downloads,
        "v1.3.23 summaryFilterShortcuts: a same-time tie gives the single slot to the check side");
    List<UpdateHistory.SummaryShortcut> twoSlots =
        UpdateHistory.summaryFilterShortcuts(chk23, dl23, "all", "all", 2);
    check(twoSlots.size() == 2 && !twoSlots.get(0).downloads && twoSlots.get(1).downloads
            && "5xx".equals(twoSlots.get(0).filter) && "http5xx".equals(twoSlots.get(1).filter),
        "v1.3.23 summaryFilterShortcuts: two slots alternate check → download so a download shortcut never starves");
    List<UpdateHistory.SummaryShortcut> threeSlots =
        UpdateHistory.summaryFilterShortcuts(chk23, null, "all", "all", 5);
    check(threeSlots.size() == 2 && !threeSlots.get(0).downloads && !threeSlots.get(1).downloads
            && "5xx".equals(threeSlots.get(0).filter) && "tls".equals(threeSlots.get(1).filter),
        "v1.3.23 summaryFilterShortcuts: only classes with records are offered, in chip order");
    List<UpdateHistory.SummaryShortcut> oddSlots =
        UpdateHistory.summaryFilterShortcuts(chk23, dl23, "all", "all", 3);
    check(oddSlots.size() == 3 && !oddSlots.get(0).downloads && oddSlots.get(1).downloads && !oddSlots.get(2).downloads
            && "tls".equals(oddSlots.get(2).filter),
        "v1.3.23 summaryFilterShortcuts: three slots alternate check → download → check");
    check(UpdateHistory.summaryFilterShortcuts(chk23, dl23, "all", "all", 0).isEmpty()
            && UpdateHistory.summaryFilterShortcuts(null, null, null, null, 2).isEmpty()
            && UpdateHistory.summaryFilterShortcuts(Arrays.asList(new UpdateHistory.Record(true, 1L, "")), dl23, "all", "all", 2).size() == 1
            && UpdateHistory.summaryFilterShortcuts(chk23, null, "bogus", "bogus", 2).size() == 2,
        "v1.3.23 summaryFilterShortcuts: zero budget, null/empty histories and all-success checks give only what exists");
    // 0-count classes stay hidden in both compact summary lines.
    check("HTTP 5xx 1 · TLS 1".equals(UpdateHistory.summaryCategoryLine(chk23))
            && !UpdateHistory.summaryCategoryLine(chk23).contains(" 0")
            && "HTTP 5xx 1".equals(DownloadHistory.summaryCategoryLine(dl23))
            && !DownloadHistory.summaryCategoryLine(dl23).contains(" 0")
            && DownloadHistory.summaryCategoryLine(Arrays.asList(new DownloadHistory.Record("ok", 1L, 1L, "a.apk", ""))).isEmpty()
            && UpdateHistory.summaryCategoryLine(Arrays.asList(new UpdateHistory.Record(true, 1L, ""))).isEmpty(),
        "v1.3.23 summaryCategoryLine: only classes that hold records are written — 0-count classes are hidden on both sides");
    // Randomized consistency: 600 trials of the allocator + summary lines + window counts.
    java.util.Random rnd = new java.util.Random(1323L);
    String[] chkReasons = {"HTTP 503 Service Unavailable", "HTTP 403 Forbidden", "connect timed out", "Unable to resolve host api.github.com", "SSL handshake failed", "HTTP 404 Not Found", ""};
    String[] dlReasons = {"HTTP 503 Service Unavailable", "HTTP 403 Forbidden", "connect timed out", "Unable to resolve host api.github.com", "SSL handshake failed", "HTTP 404 Not Found", "SHA-256 mismatch", ""};
    String[] dlResults = {"failed", "failed", "failed", "failed", "failed", "failed", "sha", "space", "ok", "canceled", "bogus"};
    int mismatchCount = 0;
    int trials = 600;
    for (int t = 0; t < trials; t++) {
      int nc = rnd.nextInt(14);
      int nd = rnd.nextInt(14);
      List<UpdateHistory.Record> c = new ArrayList<>();
      List<DownloadHistory.Record> d = new ArrayList<>();
      long base = 100_000L + rnd.nextInt(1000);
      for (int i = 0; i < nc; i++) {
        boolean ok = rnd.nextInt(3) == 0;
        c.add(new UpdateHistory.Record(ok, base - i * 10L, ok ? "" : chkReasons[rnd.nextInt(chkReasons.length)]));
      }
      for (int i = 0; i < nd; i++) {
        String res = dlResults[rnd.nextInt(dlResults.length)];
        d.add(new DownloadHistory.Record(res, base - i * 10L, 5L, "PadFont-1.3.23.apk", dlReasons[rnd.nextInt(dlReasons.length)]));
      }
      int max = rnd.nextInt(4);
      List<UpdateHistory.SummaryShortcut> out = UpdateHistory.summaryFilterShortcuts(c, d, "all", "all", max);
      boolean bad = out.size() > max;
      Set<String> seen = new HashSet<>();
      boolean hasC = false, hasD = false;
      for (UpdateHistory.SummaryShortcut sc : out) {
        if (!seen.add((sc.downloads ? "d:" : "c:") + sc.filter)) bad = true;
        if (sc.downloads) {
          hasD = true;
          if (!DownloadHistory.isFilterKey(sc.filter) || sc.filter.equals("all") || sc.filter.equals("ok")
              || DownloadHistory.countFilter(d, sc.filter) <= 0) bad = true;
        } else {
          hasC = true;
          if (!UpdateHistory.isCategoryFilter(sc.filter) || UpdateHistory.count(c, sc.filter) <= 0) bad = true;
        }
      }
      int chkFail = UpdateHistory.failureCount(c);
      int dlFail = DownloadHistory.failureCount(d);
      if (max == 1 && chkFail > 0 && dlFail > 0) {
        UpdateHistory.Record cf = UpdateHistory.newestFailure(c);
        DownloadHistory.Record df = DownloadHistory.newestFailure(d);
        boolean dlFirst = df != null && (cf == null || df.atMs > cf.atMs);
        if (out.size() != 1 || out.get(0).downloads != dlFirst) bad = true;
      }
      if (max >= 2 && chkFail > 0 && dlFail > 0) {
        if (!hasC || !hasD) bad = true;
      }
      if (chkFail > 0) {
        String line = UpdateHistory.summaryCategoryLine(c);
        int sum = 0;
        for (String k : new String[] {"403", "5xx", "timeout", "offline", "tls", "other"}) {
          if (!k.equals("other") || UpdateHistory.count(c, k) > 0) {
            // every positive class appears in the line
            if (UpdateHistory.count(c, k) > 0 && !line.contains(UpdateHistory.categoryLabel(k) + " " + UpdateHistory.count(c, k))) bad = true;
          }
          if (line.contains(UpdateHistory.categoryLabel(k) + " 0")) bad = true;
          sum += UpdateHistory.count(c, k);
        }
        if (sum != chkFail) bad = true;
      }
      if (dlFail > 0) {
        String line = DownloadHistory.summaryCategoryLine(d);
        int sum = 0;
        for (int i = 2; i < DownloadHistory.filterCount(); i++) {
          String k = DownloadHistory.filterKeyAt(i);
          int n = DownloadHistory.countFilter(d, k);
          if (n > 0 && !line.contains(DownloadHistory.filterLabel(k) + " " + n)) bad = true;
          if (line.contains(DownloadHistory.filterLabel(k) + " 0")) bad = true;
          sum += n;
        }
        if (sum != dlFail) bad = true;
      }
      if (bad) mismatchCount++;
    }
    check(mismatchCount == 0,
        "v1.3.23 randomized consistency (" + trials + " trials): shortcut budget · no duplicates · one-slot recent rule · alternating sides · class counts sum to failureCount · no 0-count class in summary lines (mismatches=" + mismatchCount + ")");

    // ---- v1.3.23 D. Lang rows in all six languages ----
    for (String code : Lang.CODES) {
      for (String key : new String[] {"update_pending_meta_line", "update_pending_warn_minsdk", "update_pending_warn_same",
          "update_pending_delete_hint", "update_install_blocked_btn", "update_summary_shortcut_a11y",
          "update_storage_title", "update_storage_pending", "update_storage_leftovers", "update_storage_none_left",
          "update_storage_clean_btn", "update_storage_clean_a11y", "update_storage_toast_none",
          "update_storage_toast_failed", "update_storage_toast_partial", "update_storage_toast_cleaned"}) {
        String v = Lang.t(code, key);
        check(Lang.hasKey(key) && !v.trim().isEmpty() && !v.equals(key), "v1.3.23 Lang (" + code + "): " + key + " exists");
      }
      check(Lang.format(code, "update_pending_warn_minsdk", 37, 35).contains("37")
              && Lang.format(code, "update_pending_warn_minsdk", 37, 35).contains("35")
              && Lang.format(code, "update_pending_warn_same", 67).contains("67")
              && Lang.format(code, "update_pending_warn_minsdk", 37, 35).length() <= 120
              && Lang.format(code, "update_pending_warn_same", 67).length() <= 120
              && Lang.format(code, "update_pending_meta_line", "versionCode 67 · minSdk 28").length() <= 120
              && Lang.format(code, "update_storage_leftovers", 3, "1.50 KB").contains("1.50 KB")
              && Lang.format(code, "update_summary_shortcut_a11y", "확인 · TLS 1").length() > 8,
          "v1.3.23 Lang (" + code + "): new placeholders substitute and compat notices stay within the 120-char detail clip");
    }
    check("설치할 수 없어요".equals(Lang.t("ko", "update_install_blocked_btn"))
            && "Can't install".equals(Lang.t("en", "update_install_blocked_btn"))
            && "저장 공간 정리 · 받아 둔 업데이트 파일 1.00 KB · 오래된 .idsig/.part 없음".equals(Lang.t("ko", "update_storage_title") + " · " + Lang.f("update_storage_pending", "1.00 KB") + " · " + Lang.t("ko", "update_storage_none_left"))
            && !Lang.t("en", "update_storage_title").equals(Lang.t("ko", "update_storage_title"))
            && !Lang.t("ja", "update_pending_warn_same").equals(Lang.t("en", "update_pending_warn_same")),
        "v1.3.23 Korean/English wording of the blocked CTA and the storage caption; translations differ per language");

    System.out.println("PASS: AppUpdater v1.3.23 checks (" + checks + ")");
  }

  private static void v1324Tests() throws Exception {
    // ==================================================================== v1.3.24
    long at24 = 1_790_030_000_000L;
    // ---- v1.3.24 A. [기록 요약] compact counts lines (PadGuard v0.3.16 · PadRemote v0.1.43 parity) ----
    UpdateHistory.Record cOk24 = new UpdateHistory.Record(true, at24, "", 90L);
    UpdateHistory.Record cTimeout24 = new UpdateHistory.Record(false, at24 - 1L, "timed out", 16000L);
    UpdateHistory.Record c40324 = new UpdateHistory.Record(false, at24 - 2L, "HTTP 403 rate limit", 80L);
    List<UpdateHistory.Record> c3_24 = Arrays.asList(cOk24, cTimeout24, c40324);
    check("성공 1 · 실패 2".equals(UpdateHistory.summaryCountsLine(c3_24))
            && "성공 3 · 실패 0".equals(UpdateHistory.summaryCountsLine(Arrays.asList(cOk24, cOk24, cOk24)))
            && "".equals(UpdateHistory.summaryCountsLine(null))
            && "".equals(UpdateHistory.summaryCountsLine(new ArrayList<UpdateHistory.Record>()))
            && "".equals(UpdateHistory.summaryCountsLine(Arrays.asList((UpdateHistory.Record) null)))
            && !UpdateHistory.summaryCountsLine(c3_24).contains("\u00d7")
            && !UpdateHistory.summaryCountsLine(c3_24).contains("HTTP")
            && UpdateHistory.summaryLine(c3_24).contains("\u00d7"),
        "v1.3.24 UpdateHistory.summaryCountsLine: compact 성공 N · 실패 M without per-reason labels; null / empty → \"\"; the card summaryLine keeps the detailed reasons");
    List<UpdateHistory.Record> c12_24 = new ArrayList<>();
    for (int i = 0; i < 12; i++) {
      c12_24.add(new UpdateHistory.Record(i % 3 == 0, at24 - i, i % 3 == 0 ? "" : "HTTP 503", 10L));
    }
    check("성공 4 · 실패 6".equals(UpdateHistory.summaryCountsLine(c12_24)),
        "v1.3.24 UpdateHistory.summaryCountsLine: counts only the newest 10 records (12 records → 4 OK · 6 failed)");
    DownloadHistory.Record dOk24 = new DownloadHistory.Record("ok", at24, 100L, "PadFont-1.3.24.apk", "");
    DownloadHistory.Record dCancel24 = new DownloadHistory.Record("canceled", at24 - 1L, 50L, "", "interrupted");
    DownloadHistory.Record dSha24 = new DownloadHistory.Record("sha", at24 - 2L, 110L, "", "SHA-256 mismatch");
    DownloadHistory.Record dSpace24 = new DownloadHistory.Record("space", at24 - 3L, 30L, "", "space");
    List<DownloadHistory.Record> d4_24 = Arrays.asList(dOk24, dCancel24, dSha24, dSpace24);
    check("성공 1 · 취소 1 · 실패 2".equals(DownloadHistory.summaryCountsLine(d4_24))
            && "".equals(DownloadHistory.summaryCountsLine(null))
            && "".equals(DownloadHistory.summaryCountsLine(new ArrayList<DownloadHistory.Record>()))
            && "".equals(DownloadHistory.summaryCountsLine(Arrays.asList((DownloadHistory.Record) null)))
            && !DownloadHistory.summaryCountsLine(d4_24).contains("\u00d7")
            && DownloadHistory.countsLine(d4_24).startsWith("성공 1 · 취소 1 · 실패 2")
            && DownloadHistory.countsLine(d4_24).contains("\u00d7"),
        "v1.3.24 DownloadHistory.summaryCountsLine: compact 성공 · 취소 · 실패 without the per-reason breakdown; the card/share countsLine keeps the detailed reasons");
    DownloadHistory.Record dBogus24 = new DownloadHistory.Record("bogus", at24 - 5L, 10L, "", "");
    check("성공 1 · 취소 0 · 실패 0".equals(DownloadHistory.summaryCountsLine(Arrays.asList(dBogus24, dOk24))),
        "v1.3.24 DownloadHistory.summaryCountsLine: an unknown result code is skipped (never counted as a failure)");
    List<DownloadHistory.Record> d12_24 = new ArrayList<>();
    for (int i = 0; i < 12; i++) {
      d12_24.add(new DownloadHistory.Record(i % 4 == 0 ? "ok" : "failed", at24 - i, 10L, "", i % 4 == 0 ? "" : "HTTP 503"));
    }
    check("성공 3 · 취소 0 · 실패 7".equals(DownloadHistory.summaryCountsLine(d12_24)),
        "v1.3.24 DownloadHistory.summaryCountsLine: counts only the newest 10 valid records (12 records → 3 OK · 7 failed)");
    String body24 = UpdateHistory.summaryDialogBody(c3_24, d4_24);
    check(body24.contains("\n건수 · 성공 1 · 실패 2\n")
            && body24.contains("\n건수 · 성공 1 · 취소 1 · 실패 2\n")
            && !body24.contains("\u00d7")
            && body24.indexOf("건수 · 성공 1 · 실패 2") < body24.indexOf("최신 확인 실패 · 시간 초과 (16초 예산)")
            && body24.indexOf("건수 · 성공 1 · 취소 1 · 실패 2") < body24.indexOf("최신 다운로드 실패 · "),
        "v1.3.24 [기록 요약]: both sides carry the compact 건수 line under the stats line and above the newest failure — no per-reason ×N listing anywhere");
    String body4x24 = UpdateHistory.summaryDialogBody(c3_24, d4_24, "5xx", "http5xx");
    check(body4x24.indexOf("\n필터 선택: HTTP 5xx 0\n건수 · 성공 1 · 실패 2\n") >= 0
            && body4x24.indexOf("\n필터 선택: HTTP 5xx 0\n건수 · 성공 1 · 취소 1 · 실패 2\n") >= 0,
        "v1.3.24 [기록 요약] 4-arg: the compact counts line sits right under the selected-filter line");
    for (String code : Lang.CODES) {
      String v = Lang.t(code, "update_summary_counts");
      check(Lang.hasKey("update_summary_counts") && !v.trim().isEmpty() && !v.equals("update_summary_counts")
              && Lang.format(code, "update_summary_counts", "성공 1 · 실패 2").contains("성공 1 · 실패 2"),
          "v1.3.24 Lang (" + code + "): update_summary_counts exists and substitutes the compact counts line");
    }
    check("건수 · 성공 3 · 실패 2".equals(Lang.format("ko", "update_summary_counts", "성공 3 · 실패 2"))
            && "Counts · 3 OK · 2 failed".equals(Lang.format("en", "update_summary_counts", "3 OK · 2 failed")),
        "v1.3.24 Korean/English wording of update_summary_counts");

    // ---- v1.3.24 B. installed-state cache lifecycle (SmoothOS v0.6.5 parity) ----
    check("68|1799000000000".equals(InstallCheck.installedStamp(68, 1_799_000_000_000L))
            && "0|5".equals(InstallCheck.installedStamp(0, 5))
            && "68|0".equals(InstallCheck.installedStamp(68, 0))
            && "68|0".equals(InstallCheck.installedStamp(68, -7))
            && "0|5".equals(InstallCheck.installedStamp(-3, 5))
            && "".equals(InstallCheck.installedStamp(0, 0))
            && "".equals(InstallCheck.installedStamp(-1, -5)),
        "v1.3.24 InstallCheck.installedStamp: \"versionCode|lastUpdateTime\" with unknown/negative parts clamped to 0; both unknown → \"\"");
    check(!InstallCheck.installedStateStale("", "68|100")
            && !InstallCheck.installedStateStale(null, "68|100")
            && !InstallCheck.installedStateStale("68|100", "")
            && !InstallCheck.installedStateStale("68|100", null)
            && !InstallCheck.installedStateStale("68|100", "68|100")
            && !InstallCheck.installedStateStale("", "")
            && InstallCheck.installedStateStale("68|100", "68|101")
            && InstallCheck.installedStateStale("67|100", "68|100")
            && InstallCheck.installedStateStale("68|100", "67|100"),
        "v1.3.24 InstallCheck.installedStateStale: a cold cache or unreadable stamp never drops anything; only two known, different stamps are stale");

    // ---- v1.3.24 C. diagnostics report adds pending APK info · compatibility notice · storage line ----
    String metaLine24 = DownloadHistory.pendingMetaInfoLine(68, 28);
    String compatLine24 = UpdateHistory.pendingCompatNotice(28, 68, 33, 68);
    String storageLine24 =
        UpdateStorage.spaceLine(true, 692050L, 3, 1500L);
    String diag15_24 = UpdateHistory.diagnostics(
        "1.3.24", "마지막 확인", "v1.3.24 · 최신", "690 KB", "PadFont-1.3.24.apk", "408e290b\u2026fd239d",
        Arrays.asList("성공 · 12-30 18:00"), "성공률 100%", "접힘 · 1건 표시",
        Arrays.asList("성공 · 12-30 18:00 · PadFont-1.3.24.apk"), "최근 1건 중 성공 1건 (100%)", "성공 1 · 취소 0 · 실패 0",
        metaLine24, compatLine24, storageLine24);
    int p24 = diag15_24.indexOf("\n받아 둔 업데이트: PadFont-1.3.24.apk\n");
    int m24 = diag15_24.indexOf("\n" + metaLine24 + "\n");
    int k24 = diag15_24.indexOf("\n" + compatLine24 + "\n");
    int s24 = diag15_24.indexOf("\n" + storageLine24 + "\n");
    int d24 = diag15_24.indexOf("\n다운로드 기록 (최근 1건):");
    check(p24 >= 0 && m24 > p24 && k24 > m24 && s24 > k24 && d24 > s24
            && metaLine24.startsWith("대기 APK 정보 · versionCode 68")
            && compatLine24.contains("versionCode") && storageLine24.startsWith("저장 공간 정리 · "),
        "v1.3.24 diagnostics 15-arg: waiting APK info · compatibility notice · storage cleanup line sit in that order right after 받아 둔 업데이트 and before the download block");
    String diag13_24 = UpdateHistory.diagnostics(
        "1.3.24", "마지막 확인", "v1.3.24 · 최신", "690 KB", "PadFont-1.3.24.apk", "fp", null,
        "성공률 100%", "접힘 · 1건 표시", null, "최근 1건 중 성공 1건 (100%)", "성공 1 · 취소 0 · 실패 0");
    String diag15Empty24 = UpdateHistory.diagnostics(
        "1.3.24", "마지막 확인", "v1.3.24 · 최신", "690 KB", "PadFont-1.3.24.apk", "fp", null,
        "성공률 100%", "접힘 · 1건 표시", null, "최근 1건 중 성공 1건 (100%)", "성공 1 · 취소 0 · 실패 0",
        "", "   ", null);
    check(diag13_24.equals(diag15Empty24)
            && !diag13_24.contains("대기 APK 정보")
            && !diag13_24.contains("저장 공간 정리"),
        "v1.3.24 diagnostics: empty / blank / null additions keep the 13-argument report unchanged");
    String diagRaw24 = UpdateHistory.diagnostics(
        "1.3.24", "", "", "", "", "", null, "", "", null, "", "",
        "대기 APK 정보 · x\n둘째 줄", "안내\n둘째 줄", "저장 공간 정리 · y\n둘째 줄");
    check(diagRaw24.contains("\n대기 APK 정보 · x 둘째 줄\n")
            && diagRaw24.contains("\n안내 둘째 줄\n")
            && diagRaw24.contains("\n저장 공간 정리 · y 둘째 줄"),
        "v1.3.24 diagnostics: every added line is cleaned to one line (embedded newlines collapse)");
    check(UpdateHistory.diagnostics(
                "1.3.24", "", "", "", "", "", null, "", "", null, "", "",
                "대기 APK 정보 · " + new String(new char[400]).replace((char) 0, 'x'), "", "")
            .length() <= UpdateHistory.MAX_REPORT_CHARS,
        "v1.3.24 diagnostics: the report stays capped at MAX_REPORT_CHARS even with long added lines");

    System.out.println("PASS: AppUpdater v1.3.24 checks (" + checks + ")");
  }

  // ==================================================================== v2.0.0 final release
  private static void v200Tests() throws Exception {
    // ---- A. major-version arithmetic and release binding for 2.0.0 ----
    check("PadFont/2.0.2".equals(AppUpdater.USER_AGENT),
        "v2.0.2 User-Agent is PadFont/2.0.2");
    check(AppUpdater.isNewer("1.3.24", "v2.0.0")
            && !AppUpdater.isNewer("2.0.0", "v2.0.0")
            && AppUpdater.isNewer("2.0.0", "v2.0.2")
            && AppUpdater.compareVersions("2.0.0", "1.3.24") > 0
            && AppUpdater.compareVersions("v2.0.0", "2.0.0") == 0
            && AppUpdater.compareVersions("1.3.24", "1.3.9") > 0,
        "v2.0.0 version comparison: 1.3.24 < 2.0.0 (major bump), 2.0.0 == v2.0.0, numeric 24 > 9 stays per-part");
    check(AppUpdater.isValidVersion("2.0.0") && AppUpdater.canonicalReleaseTag("v2.0.0")
            && !AppUpdater.canonicalReleaseTag("2.0.0") && !AppUpdater.canonicalReleaseTag("V2.0.0")
            && !AppUpdater.canonicalReleaseTag("v")
            && AppUpdater.safeApkName("PadFont-2.0.0.apk")
            && AppUpdater.releaseDownloadPath(
                "/WaraGe/PadFont/releases/download/v2.0.0/PadFont-2.0.0.apk")
            && AppUpdater.releaseDownloadPath(
                "/WaraGe/PadFont/releases/download/v2.0.0/PadFont-2.0.0.apk.sha256")
            && !AppUpdater.releaseDownloadPath(
                "/WaraGe/PadFont/releases/download/v2.0.0/PadFont-1.3.24.apk")
            && AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadFont/releases/download/v2.0.0/PadFont-2.0.0.apk"),
        "v2.0.0: canonical tag v2.0.0, PadFont-2.0.0.apk (+ .sha256) bound to the release and accepted by the download policy");
    String sha200 =
        "2222222222222222222222222222222222222222222222222222222222222222";
    String rel200 =
        "{\"tag_name\":\"v2.0.0\",\"name\":\"PadFont v2.0.0\",\"body\":\"final\",\"draft\":false,\"prerelease\":false,"
            + "\"html_url\":\"https://github.com/WaraGe/PadFont/releases/tag/v2.0.0\",\"assets\":["
            + "{\"name\":\"PadFont-2.0.0.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v2.0.0/PadFont-2.0.0.apk\",\"size\":123456,\"digest\":\"sha256:"
            + sha200
            + "\"},"
            + "{\"name\":\"PadFont-2.0.0.apk.sha256\",\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v2.0.0/PadFont-2.0.0.apk.sha256\",\"size\":85}]}";
    AppUpdater.Release parsed200 = AppUpdater.parseLatestRelease(rel200);
    check("2.0.0".equals(parsed200.version) && "v2.0.0".equals(parsed200.displayTag())
            && "PadFont-2.0.0.apk".equals(parsed200.apkName)
            && parsed200.apkSize == 123456L && sha200.equals(parsed200.digestSha256)
            && "PadFont-2.0.0.apk.sha256".equals(parsed200.shaName),
        "v2.0.0 parseLatestRelease: tag v2.0.0 resolves PadFont-2.0.0.apk + .sha256 and the API digest");
    String relOnlyOld =
        rel200.replace("PadFont-2.0.0.apk\"", "PadFont-1.3.24.apk\"");
    AppUpdater.Release parsedOld = AppUpdater.parseLatestRelease(relOnlyOld);
    check(parsedOld.apkName == null && parsedOld.digestSha256 == null,
        "v2.0.0 parseLatestRelease: a v2.0.0 release carrying only an older PadFont-1.3.24.apk offers no APK (version-bound asset rule)");

    // ---- B. v2.0.0 audit: legacy single last-download key seed is validated (DownloadHistory.legacyRecord) ----
    long at200 = 1767170000000L;
    DownloadHistory.Record legacyOk =
        DownloadHistory.legacyRecord(
            "ok", at200, "PadFont-1.3.24.apk", "");
    check(legacyOk != null && "ok".equals(legacyOk.result) && legacyOk.atMs == at200
            && legacyOk.elapsedMs == 0L && "PadFont-1.3.24.apk".equals(legacyOk.file)
            && legacyOk.detail.isEmpty() && legacyOk.shaExpected.isEmpty()
            && legacyOk.shaActual.isEmpty(),
        "v2.0.0 DownloadHistory.legacyRecord: a valid legacy outcome seeds one record (result · time · file, no elapsed / SHA)");
    DownloadHistory.Record legacyUpper =
        DownloadHistory.legacyRecord(" FAILED ", at200, "f", "HTTP 503");
    check(legacyUpper != null && "failed".equals(legacyUpper.result)
            && "HTTP 503".equals(legacyUpper.detail),
        "v2.0.0 DownloadHistory.legacyRecord: the legacy result code is trimmed and lower-cased");
    check(DownloadHistory.legacyRecord("weird", at200, "f", "d") == null
            && DownloadHistory.legacyRecord("", at200, "f", "d") == null
            && DownloadHistory.legacyRecord(null, at200, "f", "d") == null
            && DownloadHistory.legacyRecord("canceled", 0L, "f", "d") == null
            && DownloadHistory.legacyRecord("canceled", -5L, "f", "d") == null
            && DownloadHistory.legacyRecord("canceled", DownloadHistory.MAX_TIME_MS + 1L, "f", "d")
                == null
            && DownloadHistory.legacyRecord("space", DownloadHistory.MAX_TIME_MS, "f", "d") != null,
        "v2.0.0 DownloadHistory.legacyRecord: an unknown result code or a time outside 1..MAX_TIME_MS is refused (no phantom 최근 0건 record), MAX_TIME_MS itself still accepted");
    DownloadHistory.Record legacyClean =
        DownloadHistory.legacyRecord("failed", at200, "PadFont-\\u001b[31m.apk", "x\u0000y\u202E");
    check(legacyClean != null && !legacyClean.file.contains("\u001b")
            && !legacyClean.detail.contains("\u0000") && !legacyClean.detail.contains("\u202E")
            && legacyClean.detail.length() <= DownloadHistory.MAX_DETAIL_CHARS,
        "v2.0.0 DownloadHistory.legacyRecord: legacy name/detail still pass the sanitizer (controls and bidi dropped)");
    DownloadHistory.Record legacyCanceled =
        DownloadHistory.legacyRecord("canceled", at200, "", "");
    String rebuilt200 =
        DownloadHistory.append(
            "", legacyCanceled.result, legacyCanceled.atMs, 0L, legacyCanceled.file,
            legacyCanceled.detail);
    List<DownloadHistory.Record> back200 = DownloadHistory.parse(rebuilt200);
    check(back200.size() == 1 && "canceled".equals(back200.get(0).result)
            && back200.get(0).atMs == at200
            && DownloadHistory.validCount(back200) == 1
            && DownloadHistory.failureCount(back200) == 0
            && DownloadHistory.countsLine(back200).contains("1"),
        "v2.0.0 legacy seed round-trip: a validated legacy record survives append → parse and counts as one canceled download");

    // ---- C. bounded release notes keep surrogate pairs intact at the 8,000-char bound ----
    String mainSrc200 = read("src/dev/warage/padfont/MainActivity.java");
    check(mainSrc200.contains("if (Character.isHighSurrogate(body.charAt(end - 1))) end--;")
            && mainSrc200.contains("int end = 8000;"),
        "v2.0.0 boundedNotes: the 8,000-character bound never splits a surrogate pair");
    check(mainSrc200.contains("DownloadHistory.legacyRecord(")
            && !mainSrc200.contains("list.add(\n        new DownloadHistory.Record("),
        "v2.0.0 MainActivity.downloadHistory seeds the legacy single key only through DownloadHistory.legacyRecord");
    check(mainSrc200.contains("boolean wroteApk = false;")
            && mainSrc200.contains("wroteApk = true;")
            && mainSrc200.contains("verified = true;")
            && mainSrc200.contains("if (wroteApk && !verified) {")
            && mainSrc200.contains("new File(dir, apkName).delete();"),
        "v2.0.0 startUpdate: a failure after the .part rename deletes this try's unverified APK (an earlier verified file that was never replaced stays)");

    System.out.println("PASS: AppUpdater v2.0.0 checks (" + checks + ")");
  }

  private static void check(boolean ok, String label) {
    checks++;
    if (!ok) throw new AssertionError("FAILED: " + label);
  }

  private static final class MapStore implements Lang.Store {
    private final Map<String, String> data = new HashMap<>();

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
