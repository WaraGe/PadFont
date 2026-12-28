// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

/**
 * Desktop JVM tests for v1.2.5's "compare my sentence" model (CompareSample): the default
 * sentence covers Hangul batchim / ₩ / ℃ / arrows / digits / mixed scripts, the example chips and
 * their 6-language labels exist, the input is sanitized to one bounded line, and missing-glyph
 * lists are formatted for the honest fallback warning. No Android dependencies.
 */
public final class CompareTest {
  private static int checks = 0;

  public static void main(String[] args) throws Exception {
    // ---- 1. Default sentence covers every glyph class the issue asks for ----
    String s = CompareSample.DEFAULT_SENTENCE;
    check(CompareSample.hasBatchim(s), "default sentence has a Hangul syllable with batchim");
    check(s.indexOf('₩') >= 0, "default sentence has ₩");
    check(s.indexOf('℃') >= 0, "default sentence has ℃");
    check(s.indexOf('←') >= 0 && s.indexOf('→') >= 0, "default sentence has arrows");
    check(s.indexOf('9') >= 0 && s.indexOf('0') >= 0, "default sentence has digits");
    check(hasLatin(s) && hasHangul(s), "default sentence mixes Latin and Hangul");
    check(CompareSample.COMPARE_SP == 18, "both panels use 18 sp");
    check(CompareSample.MAX_CODE_POINTS == 80, "input capped at 80 code points");
    check(CompareSample.MAX_GLYPHS_LISTED == 12, "fallback warning lists at most 12 glyphs");

    // ---- 2. Example chips ----
    check(CompareSample.CHIP_KEYS.length == 5 && CompareSample.CHIP_SENTENCES.length == 5,
        "five example chips");
    check(CompareSample.CHIP_SENTENCES[0].equals("뷁 닭 값 읽다 밝은 햇살")
            && CompareSample.hasBatchim(CompareSample.CHIP_SENTENCES[0]),
        "batchim chip really has batchim syllables");
    check(CompareSample.CHIP_SENTENCES[1].contains("₩") && CompareSample.CHIP_SENTENCES[1].contains("℃"),
        "symbols chip has ₩ and ℃");
    check(CompareSample.CHIP_SENTENCES[2].contains("←") && CompareSample.CHIP_SENTENCES[2].contains("→")
            && CompareSample.CHIP_SENTENCES[2].contains("↑") && CompareSample.CHIP_SENTENCES[2].contains("↓"),
        "arrows chip has ← → ↑ ↓");
    check(CompareSample.CHIP_SENTENCES[3].contains("0123456789"),
        "digits chip has all ten digits");
    check(hasLatin(CompareSample.CHIP_SENTENCES[4]) && hasHangul(CompareSample.CHIP_SENTENCES[4])
            && CompareSample.CHIP_SENTENCES[4].contains("₩") && CompareSample.CHIP_SENTENCES[4].contains("℃"),
        "mixed chip mixes scripts and symbols");
    java.util.HashSet<String> uniq = new java.util.HashSet<>();
    for (String chip : CompareSample.CHIP_SENTENCES) uniq.add(chip);
    check(uniq.size() == 5, "chip sentences are distinct");
    for (String key : CompareSample.CHIP_KEYS) {
      check(Lang.hasKey(key), "chip label key exists: " + key);
      for (String code : Lang.CODES) {
        String v = Lang.raw(code, key);
        check(v != null && !v.trim().isEmpty(), code + " chip label non-empty: " + key);
      }
    }
    for (String key :
        new String[] {
          "compare_title", "compare_desc", "compare_hint", "compare_input_desc",
          "compare_default_label", "compare_candidate_label", "compare_fallback_title",
          "compare_fallback_text", "compare_fallback_note", "compare_all_supported",
          "compare_coverage_unknown", "compare_read_failed_note", "compare_privacy_note",
          "compare_chip_reset", "compare_chip_desc", "scope_latin_bleed_title",
          "scope_latin_bleed_text", "recovery_title", "recovery_summary",
          "recovery_backup_label", "recovery_restore_label", "recovery_hook_label",
          "pill_backup_present", "pill_backup_none", "pill_restore_ok", "pill_restore_unverified",
          "pill_restore_error", "pill_restore_off", "pill_hook_on", "pill_hook_orphan",
          "pill_hook_missing", "pill_hook_none", "detail_backup_present", "detail_backup_none",
          "detail_restore_active", "detail_restore_mismatch", "detail_restore_error",
          "detail_restore_off", "detail_restore_unknown", "detail_hook_present",
          "detail_hook_orphan", "detail_hook_missing", "detail_hook_none"
        }) {
      check(Lang.hasKey(key), "v1.2.5 Lang key exists: " + key);
      for (String code : Lang.CODES) {
        String v = Lang.raw(code, key);
        check(v != null && !v.trim().isEmpty() && !v.equals(key),
            code + " v1.2.5 string non-empty: " + key);
      }
    }
    check(Lang.t("ko", "compare_candidate_label").contains("%1$s")
            && Lang.f("compare_candidate_label", "Pretendard.ttf").contains("Pretendard.ttf"),
        "candidate panel label formats the picked font name");
    check(Lang.f("compare_fallback_text", "₩").contains("₩")
            && Lang.f("detail_backup_present", "A.ttf").contains("A.ttf"),
        "v1.2.5 formatted strings carry their arguments");

    // ---- 3. Input sanitizing / normalization ----
    check(CompareSample.normalize(null).equals(CompareSample.DEFAULT_SENTENCE),
        "normalize(null) -> default sentence");
    check(CompareSample.normalize("").equals(CompareSample.DEFAULT_SENTENCE),
        "normalize(empty) -> default sentence");
    check(CompareSample.normalize("  \n\t  ").equals(CompareSample.DEFAULT_SENTENCE),
        "normalize(blank) -> default sentence");
    check(CompareSample.normalize("밝은\n\t한글  ₩").equals("밝은 한글 ₩"),
        "normalize turns newlines/tabs into one collapsed space and trims");
    check(CompareSample.normalize("밝은\u0000한글").equals("밝은한글"),
        "normalize drops control characters");
    check(CompareSample.isBlank(null) && CompareSample.isBlank("   ") && !CompareSample.isBlank("A"),
        "isBlank");
    check(CompareSample.sanitizeInput("ab ").equals("ab "),
        "sanitizeInput keeps a trailing space while typing");
    check(CompareSample.normalize("ab ").equals("ab"),
        "display trims the trailing space");
    String many = repeat("가", 120);
    String capped = CompareSample.normalize(many);
    check(capped.codePointCount(0, capped.length()) == CompareSample.MAX_CODE_POINTS,
        "normalize caps the sentence at 80 code points");
    String emoji = repeat("😀", 100);
    String cappedEmoji = CompareSample.sanitizeInput(emoji);
    check(cappedEmoji.codePointCount(0, cappedEmoji.length()) == CompareSample.MAX_CODE_POINTS
            && cappedEmoji.length() == CompareSample.MAX_CODE_POINTS * 2,
        "sanitizeInput truncates by code point, never splitting a surrogate pair");
    check(cappedEmoji.length() > 0 && Character.isHighSurrogate(cappedEmoji.charAt(cappedEmoji.length() - 2)),
        "the last kept emoji is still a complete surrogate pair");

    // ---- 4. Missing-glyph list formatting ----
    check(CompareSample.glyphList(new int[] {0x20A9, 0x2103, 0x1F600}, 2).equals("₩ ℃ …"),
        "glyphList joins with spaces and appends … when more than max");
    check(CompareSample.glyphList(new int[] {0x20A9, 0x2190}, 12).equals("₩ ←"),
        "glyphList prints all when under the limit");
    check(CompareSample.glyphList(new int[0], 12).isEmpty()
            && CompareSample.glyphList(null, 12).isEmpty()
            && CompareSample.glyphList(new int[] {'A'}, 0).isEmpty(),
        "glyphList empty cases");

    System.out.println("PASS: CompareSample JVM tests (" + checks + " checks)");
  }

  private static boolean hasLatin(String s) {
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) return true;
    }
    return false;
  }

  private static boolean hasHangul(String s) {
    for (int i = 0; i < s.length(); ) {
      int cp = s.codePointAt(i);
      i += Character.charCount(cp);
      if (cp >= 0xAC00 && cp <= 0xD7A3) return true;
    }
    return false;
  }

  private static String repeat(String s, int n) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < n; i++) sb.append(s);
    return sb.toString();
  }

  private static void check(boolean ok, String label) {
    checks++;
    if (!ok) throw new AssertionError("FAILED: " + label);
  }
}
