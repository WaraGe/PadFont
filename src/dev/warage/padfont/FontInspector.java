// SPDX-License-Identifier: GPL-3.0-only
// PadFont — derived from wolfdate25/ember FontInspector.java (GPL-3.0-only).
// See THIRD_PARTY_NOTICES.md.
package dev.warage.padfont;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;

/**
 * Pure-Java TrueType/OpenType (SFNT) font inspector and ColorOS font XML patcher.
 *
 * <p>Validates font headers, variable-font axes ({@code fvar}: {@code wght}, {@code ital}) and
 * Unicode glyph coverage ({@code cmap}: Hangul + Latin) before touching any system mount, so broken
 * files or English-only fonts cannot blank out Korean UI text.
 *
 * <p>This class has no Android dependencies so it can be unit-tested on a desktop JVM.
 */
public final class FontInspector {
  private FontInspector() {}

  public static final String SCOPE_ALL = "all";
  public static final String SCOPE_KOREAN = "korean";
  public static final String SCOPE_LATIN = "latin";

  public static final long MAX_FONT_BYTES = 48L * 1024 * 1024;

  private static final int[] HANGUL_SAMPLES = {0xAC00, 0xD55C, 0xAE00, 0xB2E4}; // 가, 한, 글, 다
  private static final int[] LATIN_SAMPLES = {'A', 'a', '0', '9'};

  public static final class Info {
    public final String format; // "TTF" or "OTF"
    public final String familyName; // name table family (nameID 1); "" when absent
    public final boolean hasWghtAxis;
    public final boolean hasItalAxis;
    public final boolean hasKorean;
    public final boolean hasLatin;
    public final long sizeBytes;

    public Info(
        String format,
        String familyName,
        boolean hasWghtAxis,
        boolean hasItalAxis,
        boolean hasKorean,
        boolean hasLatin,
        long sizeBytes) {
      this.format = format;
      this.familyName = familyName == null ? "" : familyName;
      this.hasWghtAxis = hasWghtAxis;
      this.hasItalAxis = hasItalAxis;
      this.hasKorean = hasKorean;
      this.hasLatin = hasLatin;
      this.sizeBytes = sizeBytes;
    }

    public boolean isVariable() {
      return hasWghtAxis || hasItalAxis;
    }

    /** One-line localized summary, safe to store in the meta file (no newlines). */
    public String summary() {
      String axes;
      if (hasWghtAxis && hasItalAxis) axes = Lang.t("summary_axes_var_wght_ital");
      else if (hasWghtAxis) axes = Lang.t("summary_axes_var_wght");
      else if (hasItalAxis) axes = Lang.t("summary_axes_var_ital");
      else axes = Lang.t("summary_axes_static");
      return Lang.f(
          "summary_format",
          format,
          axes,
          Lang.t(hasKorean ? "summary_yes" : "summary_no"),
          Lang.t(hasLatin ? "summary_yes" : "summary_no"));
    }
  }

  /**
   * v1.2.5: per-code-point glyph coverage of one font file's Unicode cmap (format 4 / 12). The
   * issue #1 "compare my sentence" preview uses this to tell the user which characters of their
   * sentence the candidate font does not contain: Android silently draws those with the system
   * fallback font, so the glyph shape alone can look like the candidate font.
   */
  public static final class Coverage {
    private final int[] starts;
    private final int[] ends;

    Coverage(int[] starts, int[] ends) {
      this.starts = starts == null ? new int[0] : starts;
      this.ends = ends == null ? new int[0] : ends;
    }

    public boolean isEmpty() {
      return starts.length == 0;
    }

    public int rangeCount() {
      return starts.length;
    }

    /** True when the font's cmap maps {@code cp} to a non-zero glyph. */
    public boolean supports(int cp) {
      int lo = 0;
      int hi = starts.length - 1;
      while (lo <= hi) {
        int mid = (lo + hi) >>> 1;
        if (cp < starts[mid]) hi = mid - 1;
        else if (cp > ends[mid]) lo = mid + 1;
        else return true;
      }
      return false;
    }

    /**
     * Unique code points of {@code text} (in first-appearance order) that the font does not map.
     * Whitespace, control characters, ZWJ and variation selectors are ignored because the system
     * always resolves them without a visible glyph of their own.
     */
    public int[] missing(String text) {
      if (text == null || text.isEmpty()) return new int[0];
      List<Integer> out = new ArrayList<>();
      for (int i = 0; i < text.length(); ) {
        int cp = text.codePointAt(i);
        i += Character.charCount(cp);
        if (ignoreForCoverage(cp)) continue;
        if (!supports(cp) && !out.contains(cp)) out.add(cp);
      }
      int[] res = new int[out.size()];
      for (int i = 0; i < res.length; i++) res[i] = out.get(i);
      return res;
    }

    static boolean ignoreForCoverage(int cp) {
      if (cp == 0x200D) return true; // zero-width joiner (emoji sequences)
      if (cp >= 0xFE00 && cp <= 0xFE0F) return true; // variation selectors
      if (cp >= 0xE0100 && cp <= 0xE01EF) return true;
      return Character.isWhitespace(cp)
          || Character.isSpaceChar(cp)
          || Character.isISOControl(cp);
    }
  }

  /**
   * Reads the font's Unicode cmap (format 4 and 12 subtables) into sorted, merged code point
   * ranges. Same header validation as {@link #inspect(File)}; never throws for a malformed
   * subtable alone (an unreadable subtable simply contributes no ranges).
   */
  public static Coverage coverage(File file) throws IOException {
    if (file == null || !file.isFile()) throw new IOException(Lang.t("err_font_not_found"));
    long len = file.length();
    if (len < 12) throw new IOException(Lang.t("err_file_too_small"));
    if (len > MAX_FONT_BYTES) throw new IOException(Lang.t("err_too_large"));
    try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
      int sfnt = raf.readInt();
      if (sfnt == 0x74746366) throw new IOException(Lang.t("err_ttc_unsupported"));
      if (sfnt != 0x00010000 && sfnt != 0x74727565 && sfnt != 0x4F54544F) {
        throw new IOException(Lang.t("err_not_ttf_otf"));
      }
      int numTables = raf.readUnsignedShort();
      if (numTables == 0 || numTables > 128 || 12L + numTables * 16L > len) {
        throw new IOException(Lang.t("err_sfnt_structure"));
      }
      raf.skipBytes(6);
      long cmapOff = -1;
      long cmapLen = 0;
      byte[] tagBuf = new byte[4];
      for (int i = 0; i < numTables; i++) {
        raf.readFully(tagBuf);
        String tag = new String(tagBuf, StandardCharsets.US_ASCII);
        raf.skipBytes(4);
        long offset = raf.readInt() & 0xFFFFFFFFL;
        long tLen = raf.readInt() & 0xFFFFFFFFL;
        if (offset + tLen > len) continue;
        if ("cmap".equals(tag)) {
          cmapOff = offset;
          cmapLen = tLen;
        }
      }
      if (cmapOff < 0 || cmapLen < 4) throw new IOException(Lang.t("err_no_cmap"));
      List<int[]> ranges = new ArrayList<>();
      readCmapRanges(raf, cmapOff, cmapLen, len, ranges);
      return mergeRanges(ranges);
    }
  }

  /** Code points of {@code text} missing from the font file's cmap (see {@link Coverage#missing}). */
  public static int[] missingCodePoints(File font, String text) throws IOException {
    return coverage(font).missing(text);
  }

  private static void readCmapRanges(
      RandomAccessFile raf, long off, long tLen, long fileLen, List<int[]> out) throws IOException {
    if (off + tLen > fileLen) return;
    raf.seek(off);
    raf.skipBytes(2); // version
    int numSubtables = raf.readUnsignedShort();
    if (numSubtables > 64) numSubtables = 64;
    List<Long> subOffsets = new ArrayList<>();
    for (int i = 0; i < numSubtables; i++) {
      if (4L + (i + 1) * 8L > tLen) break;
      int platformId = raf.readUnsignedShort();
      int encodingId = raf.readUnsignedShort();
      long subOff = raf.readInt() & 0xFFFFFFFFL;
      if (platformId == 0 || (platformId == 3 && (encodingId == 1 || encodingId == 10))) {
        if (subOff < tLen && !subOffsets.contains(off + subOff)) subOffsets.add(off + subOff);
      }
    }
    for (long subPos : subOffsets) {
      if (subPos + 4 > fileLen) continue;
      raf.seek(subPos);
      int fmt = raf.readUnsignedShort();
      if (fmt == 4) readFormat4Ranges(raf, subPos, fileLen, out);
      else if (fmt == 12) readFormat12Ranges(raf, subPos, fileLen, out);
    }
  }

  private static void readFormat4Ranges(
      RandomAccessFile raf, long subPos, long fileLen, List<int[]> out) throws IOException {
    if (subPos + 14 > fileLen) return;
    raf.seek(subPos + 2);
    int length = raf.readUnsignedShort();
    if (length < 14 || subPos + length > fileLen) return;
    raf.skipBytes(2); // language
    int segCountX2 = raf.readUnsignedShort();
    int segCount = segCountX2 / 2;
    if (segCount <= 0 || 16L + segCount * 8L > length) return;
    raf.skipBytes(6); // searchRange, entrySelector, rangeShift
    int[] endCode = new int[segCount];
    for (int i = 0; i < segCount; i++) endCode[i] = raf.readUnsignedShort();
    raf.skipBytes(2); // reservedPad
    int[] startCode = new int[segCount];
    for (int i = 0; i < segCount; i++) startCode[i] = raf.readUnsignedShort();
    int[] idDelta = new int[segCount];
    for (int i = 0; i < segCount; i++) idDelta[i] = raf.readShort();
    long idRangeOffPos = raf.getFilePointer();
    int[] idRangeOffset = new int[segCount];
    for (int i = 0; i < segCount; i++) idRangeOffset[i] = raf.readUnsignedShort();
    long subEnd = subPos + length;
    for (int i = 0; i < segCount; i++) {
      int start = startCode[i];
      int end = endCode[i];
      if (start == 0xFFFF && end == 0xFFFF) continue;
      if (end < start) continue;
      int hi = Math.min(end, 0xFFFE);
      if (idRangeOffset[i] == 0) {
        for (int cp = start; cp <= hi; cp++) {
          if (((cp + idDelta[i]) & 0xFFFF) != 0) addRange(out, cp, cp);
        }
      } else {
        long arrStart = idRangeOffPos + i * 2L + idRangeOffset[i];
        int n = hi - start + 1;
        if (arrStart < 0 || arrStart >= subEnd) continue;
        long room = (subEnd - arrStart) / 2L;
        if (n > room) n = (int) room;
        if (n <= 0) continue;
        byte[] buf = new byte[n * 2];
        raf.seek(arrStart);
        raf.readFully(buf);
        for (int k = 0; k < n; k++) {
          int g = ((buf[k * 2] & 0xFF) << 8) | (buf[k * 2 + 1] & 0xFF);
          if (g != 0 && ((g + idDelta[i]) & 0xFFFF) != 0) addRange(out, start + k, start + k);
        }
      }
    }
  }

  private static void readFormat12Ranges(
      RandomAccessFile raf, long subPos, long fileLen, List<int[]> out) throws IOException {
    if (subPos + 16 > fileLen) return;
    raf.seek(subPos + 4);
    long length = raf.readInt() & 0xFFFFFFFFL;
    if (length < 16 || subPos + length > fileLen) return;
    raf.skipBytes(4); // language
    long numGroups = raf.readInt() & 0xFFFFFFFFL;
    if (numGroups > 200000 || 16L + numGroups * 12L > length) return;
    for (long i = 0; i < numGroups; i++) {
      long start = raf.readInt() & 0xFFFFFFFFL;
      long end = raf.readInt() & 0xFFFFFFFFL;
      long startGlyph = raf.readInt() & 0xFFFFFFFFL;
      if (end < start || start > 0x10FFFFL) continue;
      if (end > 0x10FFFFL) end = 0x10FFFFL;
      if (startGlyph == 0) {
        if (start == end) continue;
        start++;
      }
      addRange(out, (int) start, (int) end);
    }
  }

  private static void addRange(List<int[]> out, int start, int end) {
    if (end < start) return;
    int n = out.size();
    if (n > 0) {
      int[] last = out.get(n - 1);
      if (last[1] + 1 >= start) {
        if (end > last[1]) last[1] = end;
        return;
      }
    }
    out.add(new int[] {start, end});
  }

  private static Coverage mergeRanges(List<int[]> ranges) {
    if (ranges.isEmpty()) return new Coverage(new int[0], new int[0]);
    List<int[]> copy = new ArrayList<>();
    for (int[] r : ranges) copy.add(new int[] {r[0], r[1]});
    Collections.sort(
        copy,
        new Comparator<int[]>() {
          @Override
          public int compare(int[] a, int[] b) {
            return a[0] == b[0] ? Integer.compare(a[1], b[1]) : Integer.compare(a[0], b[0]);
          }
        });
    List<int[]> merged = new ArrayList<>();
    for (int[] r : copy) {
      if (!merged.isEmpty() && r[0] <= merged.get(merged.size() - 1)[1] + 1) {
        int[] last = merged.get(merged.size() - 1);
        if (r[1] > last[1]) last[1] = r[1];
      } else {
        merged.add(new int[] {r[0], r[1]});
      }
    }
    int[] starts = new int[merged.size()];
    int[] ends = new int[merged.size()];
    for (int i = 0; i < merged.size(); i++) {
      starts[i] = merged.get(i)[0];
      ends[i] = merged.get(i)[1];
    }
    return new Coverage(starts, ends);
  }

  public static boolean validScope(String scope) {
    return SCOPE_ALL.equals(scope) || SCOPE_KOREAN.equals(scope) || SCOPE_LATIN.equals(scope);
  }

  public static void checkScope(String scope) {
    if (!validScope(scope)) {
      throw new IllegalArgumentException(Lang.f("err_unsupported_scope_arg", scope));
    }
  }

  public static boolean scopeNeedsKorean(String scope) {
    return SCOPE_ALL.equals(scope) || SCOPE_KOREAN.equals(scope);
  }

  public static boolean scopeNeedsLatin(String scope) {
    return SCOPE_ALL.equals(scope) || SCOPE_LATIN.equals(scope);
  }

  public static String scopeLabel(String scope) {
    if (SCOPE_KOREAN.equals(scope)) return Lang.t("scope_korean");
    if (SCOPE_LATIN.equals(scope)) return Lang.t("scope_latin");
    return Lang.t("scope_all");
  }

  /** Returns {@code null} when the font can be applied with {@code scope}, else a localized reason. */
  public static String compatibilityError(Info info, String scope) {
    if (!validScope(scope)) return Lang.t("err_unsupported_scope");
    if (info == null) return Lang.t("err_select_font_first");
    if (scopeNeedsKorean(scope) && !info.hasKorean) {
      return Lang.t("err_no_korean_font");
    }
    if (scopeNeedsLatin(scope) && !info.hasLatin) {
      return Lang.t("err_no_latin_font");
    }
    return null;
  }

  public static void checkCompatibility(Info info, String scope) {
    checkScope(scope);
    if (info == null) throw new IllegalArgumentException(Lang.t("err_select_font_first"));
    String err = compatibilityError(info, scope);
    if (err != null) throw new IllegalArgumentException(err);
  }

  /** Inspects a single-face TTF or OTF font file. Rejects TTC collections and invalid files. */
  public static Info inspect(File file) throws IOException {
    if (file == null || !file.isFile()) throw new IOException(Lang.t("err_font_not_found"));
    long len = file.length();
    if (len < 12) throw new IOException(Lang.t("err_file_too_small"));
    if (len > MAX_FONT_BYTES) throw new IOException(Lang.t("err_too_large"));

    try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
      int sfnt = raf.readInt();
      String format;
      if (sfnt == 0x00010000 || sfnt == 0x74727565) { // 0x00010000 or 'true'
        format = "TTF";
      } else if (sfnt == 0x4F54544F) { // 'OTTO'
        format = "OTF";
      } else if (sfnt == 0x74746366) { // 'ttcf'
        throw new IOException(Lang.t("err_ttc_unsupported"));
      } else {
        throw new IOException(Lang.t("err_not_ttf_otf"));
      }

      int numTables = raf.readUnsignedShort();
      if (numTables == 0 || numTables > 128 || 12L + numTables * 16L > len) {
        throw new IOException(Lang.t("err_sfnt_structure"));
      }
      raf.skipBytes(6); // searchRange, entrySelector, rangeShift

      long cmapOff = -1, cmapLen = 0;
      long fvarOff = -1, fvarLen = 0;
      long nameOff = -1, nameLen = 0;
      byte[] tagBuf = new byte[4];
      for (int i = 0; i < numTables; i++) {
        raf.readFully(tagBuf);
        String tag = new String(tagBuf, StandardCharsets.US_ASCII);
        raf.skipBytes(4); // checkSum
        long offset = raf.readInt() & 0xFFFFFFFFL;
        long tLen = raf.readInt() & 0xFFFFFFFFL;
        if (offset + tLen > len) continue;
        if ("cmap".equals(tag)) {
          cmapOff = offset;
          cmapLen = tLen;
        } else if ("fvar".equals(tag)) {
          fvarOff = offset;
          fvarLen = tLen;
        } else if ("name".equals(tag)) {
          nameOff = offset;
          nameLen = tLen;
        }
      }
      if (cmapOff < 0 || cmapLen < 4) {
        throw new IOException(Lang.t("err_no_cmap"));
      }

      boolean[] axes = parseFvar(raf, fvarOff, fvarLen, len);
      boolean[] coverage = parseCmap(raf, cmapOff, cmapLen, len);
      String family = parseFamilyName(raf, nameOff, nameLen, len);
      return new Info(
          format, family, axes[0], axes[1], coverage[0], coverage[1], len);
    }
  }

  private static final int MAX_FAMILY_LEN = 64;

  /**
   * Reads the font family name (name table, nameID 1). Prefers Windows English (3/1/0x0409),
   * then Unicode (0), then any Windows record, then Mac Roman. Returns "" when the font has no
   * readable family name — never throws out of {@link #inspect(File)}.
   */
  static String parseFamilyName(RandomAccessFile raf, long off, long tLen, long fileLen) {
    if (off < 0 || tLen < 6 || off + tLen > fileLen) return "";
    try {
      raf.seek(off);
      raf.readUnsignedShort(); // format
      int count = raf.readUnsignedShort();
      int stringOffset = raf.readUnsignedShort();
      if (count <= 0 || count > 512) return "";
      if (off + 6 + (long) count * 12 > off + tLen) return "";
      String best = "";
      int bestRank = Integer.MAX_VALUE;
      for (int i = 0; i < count; i++) {
        raf.seek(off + 6 + (long) i * 12);
        int platformId = raf.readUnsignedShort();
        raf.readUnsignedShort(); // encodingId
        int languageId = raf.readUnsignedShort();
        int nameId = raf.readUnsignedShort();
        int length = raf.readUnsignedShort();
        int strOff = raf.readUnsignedShort();
        if (nameId != 1 || length <= 0 || length > 1024) continue;
        long strStart = off + stringOffset + strOff;
        if (strStart + length > off + tLen) continue;
        int rank;
        boolean utf16;
        if (platformId == 3 && languageId == 0x0409) {
          rank = 0;
          utf16 = true;
        } else if (platformId == 0) {
          rank = 1;
          utf16 = true;
        } else if (platformId == 3) {
          rank = 2;
          utf16 = true;
        } else if (platformId == 1 && languageId == 0) {
          rank = 3;
          utf16 = false;
        } else {
          continue;
        }
        if (rank >= bestRank) continue;
        byte[] bytes = new byte[length];
        raf.seek(strStart);
        raf.readFully(bytes);
        String name =
            sanitizeFamilyName(
                utf16
                    ? new String(bytes, StandardCharsets.UTF_16BE)
                    : new String(bytes, StandardCharsets.ISO_8859_1));
        if (!name.isEmpty()) {
          best = name;
          bestRank = rank;
          if (rank == 0) break;
        }
      }
      return best;
    } catch (IOException e) {
      return "";
    }
  }

  /** Collapses whitespace/control characters and bounds the family name for safe UI display. */
  static String sanitizeFamilyName(String raw) {
    if (raw == null) return "";
    StringBuilder sb = new StringBuilder();
    boolean pendingSpace = false;
    for (int i = 0; i < raw.length() && sb.length() < MAX_FAMILY_LEN; i++) {
      char ch = raw.charAt(i);
      if (ch < 0x20 || ch == 0x7F || Character.isWhitespace(ch) || ch == '\uFFFD' || ch == '\uFEFF') {
        if (sb.length() > 0) pendingSpace = true;
        continue;
      }
      if (pendingSpace) {
        sb.append(' ');
        pendingSpace = false;
        if (sb.length() >= MAX_FAMILY_LEN) break;
      }
      sb.append(ch);
    }
    return sb.toString().trim();
  }

  private static boolean[] parseFvar(RandomAccessFile raf, long off, long tLen, long fileLen)
      throws IOException {
    boolean hasWght = false, hasItal = false;
    if (off < 0 || tLen < 16 || off + tLen > fileLen) return new boolean[] {false, false};
    raf.seek(off);
    raf.skipBytes(4); // majorVersion, minorVersion
    int axesArrayOffset = raf.readUnsignedShort();
    raf.skipBytes(2); // reserved
    int axisCount = raf.readUnsignedShort();
    int axisSize = raf.readUnsignedShort();
    if (axisSize < 20 || axisCount > 64) return new boolean[] {false, false};
    byte[] tagBuf = new byte[4];
    for (int i = 0; i < axisCount; i++) {
      long pos = off + axesArrayOffset + (long) i * axisSize;
      if (pos + 20 > off + tLen) break;
      raf.seek(pos);
      raf.readFully(tagBuf);
      String axis = new String(tagBuf, StandardCharsets.US_ASCII);
      if ("wght".equals(axis)) hasWght = true;
      else if ("ital".equals(axis)) hasItal = true;
    }
    return new boolean[] {hasWght, hasItal};
  }

  private static boolean[] parseCmap(RandomAccessFile raf, long off, long tLen, long fileLen)
      throws IOException {
    if (off + tLen > fileLen) return new boolean[] {false, false};
    raf.seek(off);
    raf.skipBytes(2); // version
    int numSubtables = raf.readUnsignedShort();
    if (numSubtables > 64) numSubtables = 64;
    List<Long> subOffsets = new ArrayList<>();
    for (int i = 0; i < numSubtables; i++) {
      if (4L + (i + 1) * 8L > tLen) break;
      int platformId = raf.readUnsignedShort();
      int encodingId = raf.readUnsignedShort();
      long subOff = raf.readInt() & 0xFFFFFFFFL;
      // Unicode (platform 0) or Windows Unicode BMP/Full (platform 3, enc 1 or 10).
      if (platformId == 0 || (platformId == 3 && (encodingId == 1 || encodingId == 10))) {
        if (subOff < tLen) subOffsets.add(off + subOff);
      }
    }
    boolean hasKorean = false;
    boolean hasLatin = false;
    for (long subPos : subOffsets) {
      if (subPos + 4 > fileLen) continue;
      raf.seek(subPos);
      int fmt = raf.readUnsignedShort();
      if (fmt == 4) {
        boolean[] r = checkFormat4(raf, subPos, fileLen);
        hasKorean |= r[0];
        hasLatin |= r[1];
      } else if (fmt == 12) {
        boolean[] r = checkFormat12(raf, subPos, fileLen);
        hasKorean |= r[0];
        hasLatin |= r[1];
      }
      if (hasKorean && hasLatin) break;
    }
    return new boolean[] {hasKorean, hasLatin};
  }

  private static boolean[] checkFormat4(RandomAccessFile raf, long subPos, long fileLen)
      throws IOException {
    if (subPos + 14 > fileLen) return new boolean[] {false, false};
    raf.seek(subPos + 2);
    int length = raf.readUnsignedShort();
    if (length < 14 || subPos + length > fileLen) return new boolean[] {false, false};
    raf.skipBytes(2); // language
    int segCountX2 = raf.readUnsignedShort();
    int segCount = segCountX2 / 2;
    if (segCount <= 0 || 16L + segCount * 8L > length) return new boolean[] {false, false};
    raf.skipBytes(6); // searchRange, entrySelector, rangeShift
    int[] endCode = new int[segCount];
    for (int i = 0; i < segCount; i++) endCode[i] = raf.readUnsignedShort();
    raf.skipBytes(2); // reservedPad
    int[] startCode = new int[segCount];
    for (int i = 0; i < segCount; i++) startCode[i] = raf.readUnsignedShort();
    int[] idDelta = new int[segCount];
    for (int i = 0; i < segCount; i++) idDelta[i] = raf.readShort();
    long idRangeOffPos = raf.getFilePointer();
    int[] idRangeOffset = new int[segCount];
    for (int i = 0; i < segCount; i++) idRangeOffset[i] = raf.readUnsignedShort();

    boolean kr = true;
    for (int cp : HANGUL_SAMPLES) {
      if (!format4Has(
          raf, cp, segCount, startCode, endCode, idDelta, idRangeOffset, idRangeOffPos, subPos + length)) {
        kr = false;
        break;
      }
    }
    boolean lat = true;
    for (int cp : LATIN_SAMPLES) {
      if (!format4Has(
          raf, cp, segCount, startCode, endCode, idDelta, idRangeOffset, idRangeOffPos, subPos + length)) {
        lat = false;
        break;
      }
    }
    return new boolean[] {kr, lat};
  }

  private static boolean format4Has(
      RandomAccessFile raf,
      int cp,
      int segCount,
      int[] startCode,
      int[] endCode,
      int[] idDelta,
      int[] idRangeOffset,
      long idRangeOffPos,
      long subEnd)
      throws IOException {
    for (int i = 0; i < segCount; i++) {
      if (cp >= startCode[i] && cp <= endCode[i]) {
        if (idRangeOffset[i] == 0) {
          return ((cp + idDelta[i]) & 0xFFFF) != 0;
        }
        long glyphOff = idRangeOffPos + i * 2L + idRangeOffset[i] + (cp - startCode[i]) * 2L;
        if (glyphOff + 2 > subEnd) return false;
        raf.seek(glyphOff);
        int g = raf.readUnsignedShort();
        return g != 0 && ((g + idDelta[i]) & 0xFFFF) != 0;
      }
    }
    return false;
  }

  private static boolean[] checkFormat12(RandomAccessFile raf, long subPos, long fileLen)
      throws IOException {
    if (subPos + 16 > fileLen) return new boolean[] {false, false};
    raf.seek(subPos + 4);
    long length = raf.readInt() & 0xFFFFFFFFL;
    if (length < 16 || subPos + length > fileLen) return new boolean[] {false, false};
    raf.skipBytes(4); // language
    long numGroups = raf.readInt() & 0xFFFFFFFFL;
    if (numGroups > 200000 || 16L + numGroups * 12L > length) return new boolean[] {false, false};

    int krMask = 0, latMask = 0;
    for (long i = 0; i < numGroups; i++) {
      long start = raf.readInt() & 0xFFFFFFFFL;
      long end = raf.readInt() & 0xFFFFFFFFL;
      long startGlyph = raf.readInt() & 0xFFFFFFFFL;
      for (int k = 0; k < HANGUL_SAMPLES.length; k++) {
        int cp = HANGUL_SAMPLES[k];
        if (cp >= start && cp <= end && (startGlyph + (cp - start)) != 0) krMask |= (1 << k);
      }
      for (int k = 0; k < LATIN_SAMPLES.length; k++) {
        int cp = LATIN_SAMPLES[k];
        if (cp >= start && cp <= end && (startGlyph + (cp - start)) != 0) latMask |= (1 << k);
      }
      if (krMask == ((1 << HANGUL_SAMPLES.length) - 1)
          && latMask == ((1 << LATIN_SAMPLES.length) - 1)) break;
    }
    return new boolean[] {
      krMask == ((1 << HANGUL_SAMPLES.length) - 1),
      latMask == ((1 << LATIN_SAMPLES.length) - 1)
    };
  }

  /**
   * Patches a ColorOS/Android font XML ({@code font_fallback.xml}, {@code fonts.xml}, {@code
   * fonts_base.xml}, {@code fonts_ule.xml}) for the chosen scope and font capabilities.
   *
   * <p>Patch rules are kept identical to wolfdate25/ember's tested rules. Preserves all non-target
   * languages (Japanese, Chinese, emoji, serif fallbacks) untouched.
   */
  public static String patchFontXml(
      String xml,
      String scope,
      String koreanTargetFilename,
      boolean isFallbackXml,
      boolean hasWght,
      boolean hasItal) {
    checkScope(scope);
    if (xml == null || !xml.contains("<familyset") || !xml.contains("</familyset>")) {
      throw new IllegalArgumentException(Lang.t("err_invalid_font_xml"));
    }
    String result = xml;

    // 1. Patch <family lang="ko"> for Korean replacement.
    if (SCOPE_ALL.equals(scope) || SCOPE_KOREAN.equals(scope)) {
      if (koreanTargetFilename == null || !koreanTargetFilename.matches("[A-Za-z0-9._-]+\\.ttf")) {
        throw new IllegalArgumentException(Lang.t("err_invalid_korean_target"));
      }
      // Attribute order can vary between ColorOS XML files (<family lang="ko"> is the usual
      // form, but accept lang="ko" anywhere in the open tag). Commented-out samples are ignored,
      // and a self-closing tag is never matched because it cannot contain font entries.
      Pattern koPat =
          Pattern.compile(
              "(<family\\b[^>]*\\slang=\"ko\"[^>]*?(?<!/)>)(.*?)(</family>)", Pattern.DOTALL);
      List<int[]> comments = commentRanges(result);
      Matcher m = koPat.matcher(result);
      StringBuffer sb = new StringBuffer();
      boolean foundKo = false;
      while (m.find()) {
        if (inRanges(comments, m.start())) continue;
        foundKo = true;
        String open = m.group(1);
        String body = m.group(2);
        String close = m.group(3);
        String patchedBody = patchKoreanFamilyBody(body, koreanTargetFilename, isFallbackXml, hasWght);
        m.appendReplacement(sb, Matcher.quoteReplacement(open + patchedBody + close));
      }
      m.appendTail(sb);
      if (!foundKo) throw new IllegalStateException(Lang.t("err_xml_no_ko_family"));
      result = sb.toString();
    }

    // 2. Patch sans-serif / roboto / sans-serif-condensed variable axes when Latin is replaced by a
    //    static font (or a variable font without an ital axis).
    if ((SCOPE_ALL.equals(scope) || SCOPE_LATIN.equals(scope)) && (!hasWght || !hasItal)) {
      result = patchPrimarySansAxes(result, hasWght, hasItal);
    }

    if (!result.contains("<familyset") || !result.contains("</familyset>")) {
      throw new IllegalStateException(Lang.t("err_xml_lost_familyset"));
    }
    validateFontXml(result);
    return result;
  }

  private static void validateFontXml(String xml) {
    if (xml.contains("<!DOCTYPE") || xml.contains("<!ENTITY")) {
      throw new IllegalStateException(Lang.t("err_xml_dtd"));
    }
    try {
      DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
      f.setExpandEntityReferences(false);
      javax.xml.parsers.DocumentBuilder builder = f.newDocumentBuilder();
      builder.setErrorHandler(
          new org.xml.sax.ErrorHandler() {
            @Override
            public void warning(org.xml.sax.SAXParseException e) {}

            @Override
            public void error(org.xml.sax.SAXParseException e) throws org.xml.sax.SAXException {
              throw e;
            }

            @Override
            public void fatalError(org.xml.sax.SAXParseException e)
                throws org.xml.sax.SAXException {
              throw e;
            }
          });
      Document doc =
          builder.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
      if (doc.getDocumentElement() == null
          || !"familyset".equals(doc.getDocumentElement().getNodeName())) {
        throw new IllegalStateException(Lang.t("err_xml_root_not_familyset"));
      }
    } catch (IllegalStateException e) {
      throw e;
    } catch (Exception e) {
      throw new IllegalStateException(Lang.f("err_xml_broken", e.getMessage()), e);
    }
  }

  private static String patchKoreanFamilyBody(
      String body, String targetFile, boolean isFallbackXml, boolean hasWght) {
    // Preserve any fallbackFor="serif" font (NotoSerifCJK-Regular.ttc) untouched. Skip
    // commented-out entries and never let a self-closing <font/> swallow the next </font>.
    StringBuilder preserved = new StringBuilder();
    List<int[]> comments = commentRanges(body);
    Matcher fontTag =
        Pattern.compile("<font\\b[^>]*?(?<!/)>.*?</font>", Pattern.DOTALL).matcher(body);
    while (fontTag.find()) {
      if (inRanges(comments, fontTag.start())) continue;
      String entry = fontTag.group();
      if (entry.contains("fallbackFor=\"serif\"")) {
        preserved.append("\n    ").append(entry.trim());
      }
    }
    StringBuilder out = new StringBuilder();
    if (isFallbackXml) {
      if (hasWght) {
        out.append("\n    <font weight=\"400\" style=\"normal\" supportedAxes=\"wght\">")
            .append(targetFile)
            .append("</font>");
      } else {
        out.append("\n    <font weight=\"400\" style=\"normal\">")
            .append(targetFile)
            .append("</font>");
      }
    } else if (hasWght) {
      for (int w = 100; w <= 900; w += 100) {
        out.append("\n        <font weight=\"")
            .append(w)
            .append("\" style=\"normal\">")
            .append(targetFile)
            .append("\n            <axis tag=\"wght\" stylevalue=\"")
            .append(w)
            .append("\"/>\n        </font>");
      }
    } else {
      out.append("\n        <font weight=\"400\" style=\"normal\">")
          .append(targetFile)
          .append("</font>");
    }
    out.append(preserved).append("\n  ");
    return out.toString();
  }

  private static String patchPrimarySansAxes(String xml, boolean hasWght, boolean hasItal) {
    // Accept name="sans-serif" etc. anywhere in the open tag, ignore commented-out families and
    // self-closing family tags (they carry no font entries).
    Pattern famPat =
        Pattern.compile(
            "(<family\\b[^>]*\\sname=\"(?:sans-serif|roboto|sans-serif-condensed)\"[^>]*?(?<!/)>)(.*?)(</family>)",
            Pattern.DOTALL);
    List<int[]> comments = commentRanges(xml);
    Matcher m = famPat.matcher(xml);
    StringBuffer sb = new StringBuffer();
    while (m.find()) {
      if (inRanges(comments, m.start())) continue;
      String open = m.group(1);
      String body = m.group(2);
      String close = m.group(3);
      body = patchFamilyFontTags(body, hasWght, hasItal);
      m.appendReplacement(sb, Matcher.quoteReplacement(open + body + close));
    }
    m.appendTail(sb);
    return sb.toString();
  }

  /**
   * Rewrites the {@code supportedAxes} attribute of each {@code <font>} tag in a primary sans
   * family so it only lists axes the replacement font really has. When no dynamic axis remains
   * (static replacement font, or a variable font that lacks the stock family's axes) the tag is
   * turned into a static instance with mandatory {@code weight}/{@code style} attributes.
   */
  private static String patchFamilyFontTags(String body, boolean hasWght, boolean hasItal) {
    Pattern fontTagPat = Pattern.compile("<font\\b([^>]*?)(/?)>", Pattern.DOTALL);
    Pattern supportedAxesPat = Pattern.compile("supportedAxes\\s*=\\s*\"([^\"]*)\"");
    Pattern hasWeightPat = Pattern.compile("\\bweight\\s*=");
    Pattern hasStylePat = Pattern.compile("\\bstyle\\s*=");
    List<int[]> comments = commentRanges(body);
    Matcher fm = fontTagPat.matcher(body);
    StringBuffer fbuf = new StringBuffer();
    while (fm.find()) {
      if (inRanges(comments, fm.start())) continue;
      String attrs = fm.group(1);
      boolean selfClosing = "/".equals(fm.group(2));
      Matcher ax = supportedAxesPat.matcher(attrs);
      if (!ax.find()) {
        fm.appendReplacement(fbuf, Matcher.quoteReplacement(fm.group(0)));
        continue;
      }
      String kept = keptSupportedAxes(ax.group(1), hasWght, hasItal);
      String stripped = ax.replaceAll("").trim();
      List<String> parts = new ArrayList<>();
      if (!stripped.isEmpty()) parts.add(stripped);
      if (!kept.isEmpty()) {
        parts.add("supportedAxes=\"" + kept + "\"");
      } else {
        if (!hasWeightPat.matcher(stripped).find()) parts.add("weight=\"400\"");
        if (!hasStylePat.matcher(stripped).find()) parts.add("style=\"normal\"");
      }
      String rebuilt = parts.isEmpty() ? "" : " " + String.join(" ", parts);
      fm.appendReplacement(
          fbuf, Matcher.quoteReplacement("<font" + rebuilt + (selfClosing ? " />" : ">")));
    }
    fm.appendTail(fbuf);
    String out = fbuf.toString();
    if (!hasWght) {
      // Static replacement: the stock family's variable-font instance settings no longer apply.
      out = out.replaceAll("<axis\\b[^>]*?(?:/>|>\\s*</axis>)", "");
    } else if (!hasItal) {
      out =
          out.replaceAll(
              "<axis\\b[^>]*?\\btag\\s*=\\s*\"ital\"[^>]*?(?:/>|>\\s*</axis>)", "");
    }
    return out;
  }

  /**
   * Keeps only {@code wght}/{@code ital} tokens the replacement font actually supports, tolerating
   * whitespace, duplicates and token order (Android only understands those two axis tags).
   */
  static String keptSupportedAxes(String axes, boolean hasWght, boolean hasItal) {
    if (axes == null) return "";
    List<String> kept = new ArrayList<>();
    for (String raw : axes.split(",")) {
      String t = raw.trim();
      boolean keep = ("wght".equals(t) && hasWght) || ("ital".equals(t) && hasItal);
      if (keep && !kept.contains(t)) kept.add(t);
    }
    return String.join(",", kept);
  }

  /** Half-open [start, end) ranges of XML comments ({@code <!-- ... -->}) in {@code s}. */
  private static List<int[]> commentRanges(String s) {
    List<int[]> ranges = new ArrayList<>();
    int from = 0;
    while (true) {
      int start = s.indexOf("<!--", from);
      if (start < 0) break;
      int end = s.indexOf("-->", start + 4);
      if (end < 0) {
        ranges.add(new int[] {start, s.length()});
        break;
      }
      ranges.add(new int[] {start, end + 3});
      from = end + 3;
    }
    return ranges;
  }

  private static boolean inRanges(List<int[]> ranges, int pos) {
    for (int[] r : ranges) {
      if (pos >= r[0] && pos < r[1]) return true;
    }
    return false;
  }
}
