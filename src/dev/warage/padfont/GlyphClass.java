// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java classification of characters missing from a font's cmap (no Android imports).
package dev.warage.padfont;

import java.util.ArrayList;
import java.util.List;

/**
 * v1.2.6: groups the code points that the picked font's cmap does not map (as reported by the
 * compare preview and the apply confirmation dialog) into readable categories — Hangul syllables,
 * Hangul jamo, Latin letters, digits, currency/unit symbols, arrows, punctuation, CJK, emoji and
 * other — so the user can see at a glance what kind of characters will fall back to the system
 * font.
 */
public final class GlyphClass {
  private GlyphClass() {}

  public static final String HANGUL = "glyph_hangul";
  public static final String JAMO = "glyph_jamo";
  public static final String LATIN = "glyph_latin";
  public static final String DIGIT = "glyph_digit";
  public static final String UNIT = "glyph_unit";
  public static final String ARROW = "glyph_arrow";
  public static final String PUNCT = "glyph_punct";
  public static final String CJK = "glyph_cjk";
  public static final String EMOJI = "glyph_emoji";
  public static final String OTHER = "glyph_other";

  /** Display order of the categories. */
  public static final String[] ORDER = {
    HANGUL, JAMO, LATIN, DIGIT, UNIT, ARROW, PUNCT, CJK, EMOJI, OTHER
  };

  /** One category with the missing code points that belong to it (first-appearance order). */
  public static final class Group {
    public final String key;
    public final int[] codePoints;

    Group(String key, int[] codePoints) {
      this.key = key;
      this.codePoints = codePoints;
    }
  }

  /** Category Lang key for one code point. */
  public static String categoryKey(int cp) {
    if (cp >= 0xAC00 && cp <= 0xD7A3) return HANGUL;
    if ((cp >= 0x1100 && cp <= 0x11FF)
        || (cp >= 0x3130 && cp <= 0x318F)
        || (cp >= 0xA960 && cp <= 0xA97F)
        || (cp >= 0xD7B0 && cp <= 0xD7FF)) return JAMO;
    if (isUnitSymbol(cp)) return UNIT;
    if (isArrow(cp)) return ARROW;
    if (Character.isDigit(cp)) return DIGIT;
    if (isEmoji(cp)) return EMOJI;
    Character.UnicodeScript script = Character.UnicodeScript.of(cp);
    if (script == Character.UnicodeScript.LATIN) return LATIN;
    if (script == Character.UnicodeScript.HAN
        || script == Character.UnicodeScript.HIRAGANA
        || script == Character.UnicodeScript.KATAKANA
        || script == Character.UnicodeScript.BOPOMOFO) return CJK;
    int type = Character.getType(cp);
    if (type == Character.CONNECTOR_PUNCTUATION
        || type == Character.DASH_PUNCTUATION
        || type == Character.START_PUNCTUATION
        || type == Character.END_PUNCTUATION
        || type == Character.INITIAL_QUOTE_PUNCTUATION
        || type == Character.FINAL_QUOTE_PUNCTUATION
        || type == Character.OTHER_PUNCTUATION
        || type == Character.MATH_SYMBOL
        || type == Character.MODIFIER_SYMBOL
        || type == Character.OTHER_SYMBOL) return PUNCT;
    return OTHER;
  }

  private static boolean isUnitSymbol(int cp) {
    switch (cp) {
      case '$': // dollar
      case '%': // percent
      case 0x00A2: // ¢
      case 0x00A3: // £
      case 0x00A5: // ¥
      case 0x00B0: // °
      case 0x00B1: // ±
      case 0x00D7: // ×
      case 0x00F7: // ÷
      case 0x2030: // ‰
      case 0x20A9: // ₩
      case 0x20AB: // ₫
      case 0x20AC: // €
      case 0x20B9: // ₹
      case 0x20BD: // ₽
      case 0x20BF: // ₿
      case 0x2103: // ℃
      case 0x2109: // ℉
      case 0xFFE6: // ￦ fullwidth won
        return true;
      default:
        return false;
    }
  }

  private static boolean isArrow(int cp) {
    return (cp >= 0x2190 && cp <= 0x21FF) // Arrows
        || (cp >= 0x27F0 && cp <= 0x27FF) // Supplemental Arrows-A
        || (cp >= 0x2900 && cp <= 0x297F) // Supplemental Arrows-B
        || (cp >= 0x2B00 && cp <= 0x2BFF); // Miscellaneous Symbols and Arrows
  }

  private static boolean isEmoji(int cp) {
    if (cp >= 0x1F000 && cp <= 0x1FAFF) return true; // emoji blocks (mahjong .. symbols extended-A)
    if (cp >= 0x2600 && cp <= 0x27BF) {
      // Miscellaneous symbols / dingbats that are not arrows (checked earlier).
      return !isArrow(cp);
    }
    return false;
  }

  /**
   * Groups {@code codePoints} (as returned by {@code FontInspector.Coverage.missing}) into
   * {@link #ORDER}: empty categories are omitted, code points inside a category keep their first
   * appearance order, duplicate code points are ignored. Never returns null.
   */
  public static Group[] group(int[] codePoints) {
    if (codePoints == null || codePoints.length == 0) return new Group[0];
    List<Group> out = new ArrayList<>();
    for (String key : ORDER) {
      List<Integer> cps = new ArrayList<>();
      for (int cp : codePoints) {
        if (categoryKey(cp).equals(key) && !cps.contains(cp)) cps.add(cp);
      }
      if (cps.isEmpty()) continue;
      int[] arr = new int[cps.size()];
      for (int i = 0; i < arr.length; i++) arr[i] = cps.get(i);
      out.add(new Group(key, arr));
    }
    return out.toArray(new Group[0]);
  }

  /** Total number of distinct missing code points across all groups. */
  public static int count(Group[] groups) {
    if (groups == null) return 0;
    int n = 0;
    for (Group g : groups) n += g == null || g.codePoints == null ? 0 : g.codePoints.length;
    return n;
  }
}
