// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java pre-install compatibility check for the in-app update.
// Android's package installer only says "App not installed" when the downloaded APK was signed
// with a different key (for example the mis-signed v1.0 from 2026-12-25 01:05 KST, key
// 1fe61230…18ae81, against the original key 408e290b…fd239d), when its versionCode is lower than
// the installed one, or when the package name differs. This class decides that up front so the
// app can show a clear explanation instead of letting the installer fail silently.
package dev.warage.padfont;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Pure-Java install compatibility rules (no Android imports, JVM-testable). */
public final class InstallCheck {
  /** The downloaded APK may be installed over the running app. */
  public static final String OK = "ok";
  /** Installed app and downloaded APK are signed by different keys. */
  public static final String SIGNER_MISMATCH = "signer_mismatch";
  /** Downloaded APK has a lower versionCode than the installed app. */
  public static final String DOWNGRADE = "downgrade";
  /** Downloaded APK is a different package. */
  public static final String PACKAGE_MISMATCH = "package_mismatch";
  /** v1.3.23: downloaded APK requires an Android API newer than this device's SDK. */
  public static final String MIN_SDK = "minsdk";
  /** v1.3.23: downloaded APK's versionCode equals the installed app's (installing changes nothing). */
  public static final String SAME_VERSION = "same";

  private InstallCheck() {}

  /**
   * Turns a set of certificate fingerprints (lower/upper-case SHA-256 hex) into one canonical
   * comma-joined value: trimmed, lower-cased, de-duplicated and sorted so signer order does not
   * matter. Returns "" when nothing usable was supplied.
   */
  public static String normalizeFingerprints(String[] sha256Hexes) {
    if (sha256Hexes == null) return "";
    TreeSet<String> set = new TreeSet<>();
    for (String h : sha256Hexes) {
      if (h == null) continue;
      String t = h.trim().toLowerCase(Locale.ROOT);
      if (!t.isEmpty()) set.add(t);
    }
    StringBuilder sb = new StringBuilder();
    for (String h : set) {
      if (sb.length() > 0) sb.append(',');
      sb.append(h);
    }
    return sb.toString();
  }

  /** True when both canonical signer sets are known and identical. */
  public static boolean sameSigners(String installedSigners, String archiveSigners) {
    if (installedSigners == null || archiveSigners == null) return false;
    String a = installedSigners.trim().toLowerCase(Locale.ROOT);
    String b = archiveSigners.trim().toLowerCase(Locale.ROOT);
    if (a.isEmpty() || b.isEmpty()) return false;
    return a.equals(b);
  }

  /**
   * True when every signer fingerprint of the installed app also appears in the archive's signer
   * list (v1.1.3). An ordinary re-sign gives two equal sets, which {@link #sameSigners} already
   * accepts. With Android's APK Signature Scheme v3 key rotation the new APK's signing history
   * ({@code getSigningCertificateHistory()}) lists its new key first and the previous key that
   * signed the installed app after it, so the installed set is a strict subset while Android
   * still accepts the update through the lineage proof. Requiring equality raised a false
   * "different signing key" block — PadFont would tell the user to uninstall before updating a
   * perfectly valid rotated release. Parity with PadCTS's AppUpdater.signerSetCoveredBy.
   */
  public static boolean signersCoverInstalled(String installedSigners, String archiveSigners) {
    if (installedSigners == null || archiveSigners == null) return false;
    String a = installedSigners.trim().toLowerCase(Locale.ROOT);
    String b = archiveSigners.trim().toLowerCase(Locale.ROOT);
    if (a.isEmpty() || b.isEmpty()) return false;
    Set<String> archive = new TreeSet<>();
    for (String s : b.split(",")) {
      String t = s.trim();
      if (!t.isEmpty()) archive.add(t);
    }
    if (archive.isEmpty()) return false;
    int count = 0;
    for (String s : a.split(",")) {
      String t = s.trim();
      if (t.isEmpty()) continue;
      count++;
      if (!archive.contains(t)) return false;
    }
    return count > 0;
  }

  /** True when the archive would be refused with INSTALL_FAILED_VERSION_DOWNGRADE. */
  public static boolean isDowngrade(long installedVersionCode, long archiveVersionCode) {
    return installedVersionCode > 0
        && archiveVersionCode > 0
        && archiveVersionCode < installedVersionCode;
  }

  /**
   * Returns one of {@link #OK}, {@link #PACKAGE_MISMATCH}, {@link #SIGNER_MISMATCH} or
   * {@link #DOWNGRADE}. Unknown archive values (null/blank signers, versionCode 0) never block
   * the install: the system installer stays the final authority.
   */
  public static String check(
      String installedPackage,
      String archivePackage,
      String installedSigners,
      String archiveSigners,
      long installedVersionCode,
      long archiveVersionCode) {
    if (installedPackage != null
        && archivePackage != null
        && !archivePackage.trim().isEmpty()
        && !installedPackage.equals(archivePackage.trim())) {
      return PACKAGE_MISMATCH;
    }
    if (archiveSigners != null
        && !archiveSigners.trim().isEmpty()
        && installedSigners != null
        && !installedSigners.trim().isEmpty()
        && !sameSigners(installedSigners, archiveSigners)
        && !signersCoverInstalled(installedSigners, archiveSigners)) {
      return SIGNER_MISMATCH;
    }
    if (isDowngrade(installedVersionCode, archiveVersionCode)) return DOWNGRADE;
    return OK;
  }

  /** Lang key of the dialog body explaining {@code reason} (the blocking reasons only). */
  public static String messageKey(String reason) {
    if (SIGNER_MISMATCH.equals(reason)) return "update_sig_mismatch_text";
    if (DOWNGRADE.equals(reason)) return "update_downgrade_text";
    if (PACKAGE_MISMATCH.equals(reason)) return "update_package_mismatch_text";
    return "";
  }

  /** Lang key of the short one-line status shown in the update card for {@code reason}. */
  public static String statusKey(String reason) {
    if (SIGNER_MISMATCH.equals(reason)) return "update_sig_mismatch_status";
    if (DOWNGRADE.equals(reason)) return "update_downgrade_status";
    if (PACKAGE_MISMATCH.equals(reason)) return "update_package_mismatch_status";
    return "";
  }

  /**
   * v1.3.23 (SmoothOS v0.6.4 · PadCTS v1.3.25 · NextStop v0.1.42 parity): one decision for whether
   * the waiting APK can be installed at all. An install-check block ({@link #SIGNER_MISMATCH} ·
   * {@link #DOWNGRADE} · {@link #PACKAGE_MISMATCH}) comes first, then a minSdk newer than the
   * device SDK ({@link #MIN_SDK}) and finally a versionCode equal to the installed app's
   * ({@link #SAME_VERSION}); unknown values (0) never raise a false block and minSdk is checked
   * before the same versionCode. Returns {@link #OK} when the install may proceed.
   */
  public static String pendingBlock(
      String blockReason,
      int minSdk,
      long archiveVersionCode,
      int deviceSdk,
      long installedVersionCode) {
    if (blockReason != null && !blockReason.trim().isEmpty() && !OK.equals(blockReason.trim())) {
      return blockReason.trim();
    }
    if (minSdk > 0 && deviceSdk > 0 && minSdk > deviceSdk) return MIN_SDK;
    if (archiveVersionCode > 0L
        && installedVersionCode > 0L
        && archiveVersionCode == installedVersionCode) {
      return SAME_VERSION;
    }
    return OK;
  }

  /** v1.3.23: true when {@code block} is any blocking reason (not null, not blank, not OK). */
  public static boolean isBlocked(String block) {
    return block != null && !block.trim().isEmpty() && !OK.equals(block.trim());
  }

  /**
   * v1.3.24 (SmoothOS v0.6.5 parity — installed-state cache lifecycle): stamp of the installed
   * package state the in-memory caches were filled from — "versionCode|lastUpdateTime" (negative
   * or unknown parts clamp to 0). "" when both are unknown (0), so a failed read never looks like
   * a new package.
   */
  public static String installedStamp(long versionCode, long lastUpdateTime) {
    if (versionCode <= 0L && lastUpdateTime <= 0L) return "";
    return Math.max(0L, versionCode) + "|" + Math.max(0L, lastUpdateTime);
  }

  /**
   * v1.3.24 (SmoothOS v0.6.5 parity): true when the installed-state caches filled under
   * {@code cachedStamp} must be dropped because the installed package changed. A cold cache (no
   * stamp yet) or an unreadable current stamp ("") never drops anything — only a known,
   * different stamp does.
   */
  public static boolean installedStateStale(String cachedStamp, String currentStamp) {
    String c = cachedStamp == null ? "" : cachedStamp;
    String n = currentStamp == null ? "" : currentStamp;
    if (c.isEmpty() || n.isEmpty()) return false;
    return !c.equals(n);
  }
}
