// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java boundary rules for the last-picked font preview cache (v1.3.4 audit).
// No Android imports.
package dev.warage.padfont;

/**
 * Rules for restoring the last picked font's preview cache ({@code picked-font.ttf}) after the app
 * is reopened.
 *
 * <p>v1.2.9 saved the display name and cache size in the {@code ui} prefs and re-inspected the
 * cache copy on start. v1.3.4 pulls the boundary decisions into this pure-Java helper so the
 * desktop tests can pin the error cases: a blank/damaged stored name, a missing or empty file, a
 * file larger than the 48 MB font limit, a size that disagrees with the stored size (stale or
 * swapped cache copy) and an older build's unknown size ({@code -1}).
 */
public final class PickedCache {
  private PickedCache() {}

  /** Name of the single cache copy under {@code Context.getCacheDir()}. */
  public static final String FILE_NAME = "picked-font.ttf";

  /** Temporary sibling used while copying/inspecting a new pick (never read back). */
  public static final String TMP_NAME = "picked-font.ttf.tmp";

  /** Maximum stored display-name length (same 80-character cap as FontRepository.meta). */
  public static final int NAME_MAX = 80;

  /**
   * Cleans a stored display name the same way as every other untrusted string (controls, ANSI
   * escapes, bidi/format characters removed) and clips it to 80 characters without splitting a
   * surrogate pair. Null or a blank result yields "" — not a usable cache entry.
   */
  public static String cleanName(String raw) {
    if (raw == null) return "";
    return Diagnostics.clip(raw, NAME_MAX).trim();
  }

  /** Display name of a new pick: the cleaned name, or the fallback file name when blank. */
  public static String displayName(String raw) {
    String n = cleanName(raw);
    return n.isEmpty() ? FILE_NAME : n;
  }

  /**
   * True when the cache copy with {@code fileLength} bytes may be restored for {@code savedSize}.
   *
   * <ul>
   *   <li>a missing file ({@code fileLength < 0}) or an empty one (0 bytes) is refused;
   *   <li>a file larger than {@link FontInspector#MAX_FONT_BYTES} (48 MB) is refused before any
   *       read happens;
   *   <li>a positive stored size must match the file exactly (a stale or swapped copy is refused);
   *   <li>a zero/negative stored size means "unknown" (older build stored {@code -1}) and accepts
   *       any non-empty, bounded file.
   * </ul>
   */
  public static boolean cacheUsable(long fileLength, long savedSize) {
    if (fileLength <= 0L || fileLength > FontInspector.MAX_FONT_BYTES) return false;
    return savedSize <= 0L || savedSize == fileLength;
  }
}
