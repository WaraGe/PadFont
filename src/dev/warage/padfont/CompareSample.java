// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java model for the v1.2.5 "compare my sentence" preview (issue #1): the one-line
// sentence the user types (never persisted), the built-in example chips (Hangul batchim, ₩ ℃,
// arrows, digits, mixed) and the honest fallback-glyph formatting. No Android imports.
package dev.warage.padfont;

/**
 * Sentence rules for the compare preview on the Home tab.
 *
 * <p>The user's sentence is kept only in the activity's memory for the current screen: it is
 * never written to SharedPreferences, files or the saved-instance-state Bundle (issue #1: "입력한
 * 문장은 기본 저장하지 않는다"). A blank input falls back to {@link #DEFAULT_SENTENCE}, which
 * deliberately contains a Hangul syllable with a final consonant (받침), the won sign, the degree
 * Celsius sign, arrows, digits and mixed scripts so a first comparison always exercises the glyphs
 * that commonly fall back on ColorOS.
 */
public final class CompareSample {
  private CompareSample() {}

  /** Default comparison sentence used while the input is empty. */
  public static final String DEFAULT_SENTENCE = "밝은 한글 ₩9,800 23℃ ← → Aa";

  /** Maximum code points kept from the input (one line, bounded). */
  public static final int MAX_CODE_POINTS = 80;

  /** At most this many distinct missing characters are listed in the fallback warning. */
  public static final int MAX_GLYPHS_LISTED = 12;

  /** Lang keys of the example chips, in display order. */
  public static final String[] CHIP_KEYS = {
    "compare_chip_batchim",
    "compare_chip_symbols",
    "compare_chip_arrows",
    "compare_chip_digits",
    "compare_chip_mixed"
  };

  /**
   * Example sentences: Hangul batchim (받침), currency/temperature symbols, arrows, digits and a
   * mixed-script line. Kept in the same order as {@link #CHIP_KEYS}.
   */
  public static final String[] CHIP_SENTENCES = {
    "뷁 닭 값 읽다 밝은 햇살",
    "₩ ℃ · ± × ÷ №",
    "← → ↑ ↓ ⇄ ⇒",
    "0123456789 1,234.56 ₩9,800",
    "가A 1₩ 2℃ ← → 밝은 한글"
  };

  /**
   * Sanitizes the raw EditText value into the stored-in-memory field: line breaks/tabs become a
   * space, ISO control characters and unpaired UTF-16 surrogates are dropped, and the text is
   * capped at {@link #MAX_CODE_POINTS} code points without splitting a surrogate pair. Surrounding
   * spaces are kept while the user types (so a space after a word is not swallowed); display uses
   * {@link #normalize(String)}.
   *
   * <p>v1.3.4 audit: a lone surrogate half from a damaged paste used to be kept as a broken UTF-16
   * code unit (rendered as a replacement glyph and listed as a missing cmap character). Well-formed
   * surrogate pairs are kept whole.
   */
  public static String sanitizeInput(String raw) {
    return cleanToMax(raw, MAX_CODE_POINTS);
  }

  /** Shared sanitizer: line breaks/tabs → space, ISO controls and lone surrogates dropped, capped. */
  private static String cleanToMax(String raw, int maxCodePoints) {
    if (raw == null) return "";
    StringBuilder sb = new StringBuilder();
    int count = 0;
    for (int i = 0; i < raw.length(); ) {
      char c = raw.charAt(i);
      int cp;
      if (Character.isHighSurrogate(c)) {
        if (i + 1 < raw.length() && Character.isLowSurrogate(raw.charAt(i + 1))) {
          cp = Character.toCodePoint(c, raw.charAt(i + 1));
          i += 2;
        } else {
          i++;
          continue;
        }
      } else if (Character.isLowSurrogate(c)) {
        i++;
        continue;
      } else {
        cp = c;
        i++;
      }
      if (cp == '\n' || cp == '\r' || cp == '\t') cp = ' ';
      if (Character.isISOControl(cp)) continue;
      if (count >= maxCodePoints) break;
      sb.appendCodePoint(cp);
      count++;
    }
    return sb.toString();
  }

  /**
   * v1.3.5: computed replacement for the compare field's {@code InputFilter}. The field used to
   * accept more than {@link #MAX_CODE_POINTS} code points while the preview only used the first
   * 80, so the field and the preview disagreed. This takes the would-be edit (dest with
   * {@code dstart..dend} replaced by {@code source[start..end)}), sanitizes the inserted text
   * (line breaks → space, controls and lone surrogates dropped) and returns only the part that
   * keeps the sanitized text within {@code MAX_CODE_POINTS} code points without ever splitting a
   * surrogate pair. Returns null when the edit can be accepted unchanged, and "" when nothing
   * can be inserted (a pure deletion is accepted as null).
   */
  public static CharSequence filterInsert(
      CharSequence dest, int dstart, int dend, CharSequence source, int start, int end) {
    String d = dest == null ? "" : dest.toString();
    if (source == null) return "";
    int ds = Math.max(0, Math.min(dstart, d.length()));
    int de = Math.max(ds, Math.min(dend, d.length()));
    int ss = Math.max(0, Math.min(start, source.length()));
    int se = Math.max(ss, Math.min(end, source.length()));
    String raw = source.subSequence(ss, se).toString();
    if (raw.isEmpty()) return null; // deletion / cursor change is always allowed
    String pre = cleanToMax(d.substring(0, ds), MAX_CODE_POINTS);
    String suf = cleanToMax(d.substring(de), MAX_CODE_POINTS);
    int base = pre.codePointCount(0, pre.length()) + suf.codePointCount(0, suf.length());
    int room = MAX_CODE_POINTS - base;
    String clean = cleanToMax(raw, Integer.MAX_VALUE);
    if (clean.isEmpty() || room <= 0) return "";
    StringBuilder out = new StringBuilder(clean.length());
    int count = 0;
    for (int i = 0; i < clean.length(); ) {
      int cp = clean.codePointAt(i);
      i += Character.charCount(cp);
      if (count >= room) break;
      out.appendCodePoint(cp);
      count++;
    }
    String fitted = out.toString();
    return fitted.equals(raw) ? null : fitted;
  }

  /**
   * Text shown in both preview panels: {@link #sanitizeInput(String)} with runs of spaces
   * collapsed and trimmed; a blank result uses {@link #DEFAULT_SENTENCE}.
   */
  public static String normalize(String raw) {
    String clean = sanitizeInput(raw);
    StringBuilder sb = new StringBuilder();
    boolean pendingSpace = false;
    for (int i = 0; i < clean.length(); ) {
      int cp = clean.codePointAt(i);
      i += Character.charCount(cp);
      if (cp == ' ') {
        if (sb.length() > 0) pendingSpace = true;
        continue;
      }
      if (pendingSpace) {
        sb.append(' ');
        pendingSpace = false;
      }
      sb.appendCodePoint(cp);
    }
    String out = sb.toString();
    return out.isEmpty() ? DEFAULT_SENTENCE : out;
  }

  /** True when {@code raw} is blank after sanitizing (the preview therefore shows the default). */
  public static boolean isBlank(String raw) {
    String clean = sanitizeInput(raw);
    for (int i = 0; i < clean.length(); ) {
      int cp = clean.codePointAt(i);
      i += Character.charCount(cp);
      if (cp != ' ') return false;
    }
    return true;
  }

  /**
   * Formats missing code points for the warning callout: each character as itself (a surrogate
   * pair stays one character), space-separated, with a trailing "…" when more than {@code max}
   * were found.
   */
  public static String glyphList(int[] codePoints, int max) {
    if (codePoints == null || codePoints.length == 0 || max <= 0) return "";
    StringBuilder sb = new StringBuilder();
    int n = Math.min(codePoints.length, max);
    for (int i = 0; i < n; i++) {
      if (i > 0) sb.append(' ');
      sb.appendCodePoint(codePoints[i]);
    }
    if (codePoints.length > max) sb.append(" …");
    return sb.toString();
  }

  /** True when the sentence has at least one Hangul syllable with a final consonant (받침). */
  public static boolean hasBatchim(String text) {
    if (text == null) return false;
    for (int i = 0; i < text.length(); ) {
      int cp = text.codePointAt(i);
      i += Character.charCount(cp);
      if (cp >= 0xAC00 && cp <= 0xD7A3 && (cp - 0xAC00) % 28 != 0) return true;
    }
    return false;
  }
}
