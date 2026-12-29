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

    // ---- 5. v1.3.4: preview size + picked-font cache boundary cases + compare sentence edges ----
    check(PreviewSize.MIN_SP == 12 && PreviewSize.MAX_SP == 40 && PreviewSize.DEFAULT_SP == 22
            && PreviewSize.clamp(-1) == 12 && PreviewSize.clamp(41) == 40
            && PreviewSize.label(22).equals("22 sp") && PreviewSize.label(99).equals("40 sp"),
        "v1.3.4: preview size clamps to 12–40 sp and labels in sp");
    check(PreviewSize.spFromStored(null) == 22 && PreviewSize.spFromStored("  ") == 22
            && PreviewSize.spFromStored("40 sp") == 40 && PreviewSize.spFromStored("999") == 40
            && PreviewSize.spFromStored("-1") == 22 && PreviewSize.spFromStored("0") == 12,
        "v1.3.4: stored preview size: missing/garbage → 22 sp, out-of-range numbers clamp, signed values fall back");
    // v1.3.4 audit: unpaired UTF-16 surrogates from a damaged paste are dropped (kept as broken
    // UTF-16 before); complete pairs stay whole.
    check(CompareSample.sanitizeInput("A\uD83DB").equals("AB")
            && CompareSample.sanitizeInput("\uDE00A").equals("A")
            && CompareSample.sanitizeInput("A\uD83D\uDE00B").equals("A\uD83D\uDE00B")
            && CompareSample.sanitizeInput("\uD83D").equals(""),
        "v1.3.4 audit: CompareSample.sanitizeInput drops lone surrogate halves and keeps complete pairs");
    check(CompareSample.normalize("\uD83D").equals(CompareSample.DEFAULT_SENTENCE),
        "v1.3.4: an all-unpaired-surrogate input falls back to the default sentence");
    check(CompareSample.normalize("\u202Eevil").equals("\u202Eevil")
            && CompareSample.normalize("a\uD83Db").equals("ab"),
        "v1.3.4: sanitizeInput keeps the documented behaviour for normal text");
    // PickedCache (v1.3.4): boundary rules of the last-picked font preview cache.
    check(PickedCache.cleanName(null).isEmpty() && PickedCache.cleanName("   ").isEmpty()
            && PickedCache.cleanName("\u202EPretendard.ttf").equals("Pretendard.ttf")
            && PickedCache.cleanName("  Bold.ttf  ").equals("Bold.ttf")
            && PickedCache.cleanName(new String(new char[100]).replace('\0', 'a')).length()
                == PickedCache.NAME_MAX,
        "v1.3.4: PickedCache.cleanName strips controls/format chars, trims and clips to 80 chars");
    StringBuilder emojiName = new StringBuilder();
    for (int i = 0; i < 50; i++) emojiName.append("\uD83D\uDE00");
    String cutEmoji = PickedCache.cleanName(emojiName.toString());
    check(cutEmoji.length() <= PickedCache.NAME_MAX && cutEmoji.endsWith("\u2026")
            && !Character.isHighSurrogate(cutEmoji.charAt(cutEmoji.length() - 2)),
        "v1.3.4: PickedCache.cleanName never splits a surrogate pair when clipping");
    check(PickedCache.displayName(null).equals(PickedCache.FILE_NAME)
            && PickedCache.displayName("  ").equals(PickedCache.FILE_NAME)
            && PickedCache.displayName("My Font.otf").equals("My Font.otf"),
        "v1.3.4: PickedCache.displayName falls back to picked-font.ttf when the provider name is blank");
    long maxFont = FontInspector.MAX_FONT_BYTES;
    check(PickedCache.cacheUsable(-1L, -1L) == false
            && PickedCache.cacheUsable(0L, 0L) == false
            && PickedCache.cacheUsable(0L, -1L) == false
            && PickedCache.cacheUsable(1L, 1L)
            && PickedCache.cacheUsable(1L, -1L)
            && PickedCache.cacheUsable(1L, 0L)
            && PickedCache.cacheUsable(1000L, 1000L)
            && !PickedCache.cacheUsable(1000L, 999L)
            && PickedCache.cacheUsable(maxFont, maxFont)
            && !PickedCache.cacheUsable(maxFont + 1L, maxFont + 1L)
            && !PickedCache.cacheUsable(maxFont + 1L, -1L),
        "v1.3.4: PickedCache.cacheUsable refuses missing/empty/over-48MB/mismatched cache copies and accepts an unknown (-1/0) saved size");
    for (String code : Lang.CODES) {
      String desc = Lang.t(code, "compare_desc");
      check(desc.contains("sp") && !desc.contains("18sp") && !desc.contains("18 sp"),
          "v1.3.4: compare_desc (" + code + ") no longer promises a fixed 18 sp size");
      check(Lang.hasKey("copy_failed_toast") && !Lang.t(code, "copy_failed_toast").equals("copy_failed_toast")
              && !Lang.t(code, "copy_failed_toast").trim().isEmpty(),
          "v1.3.4: copy_failed_toast resolves in " + code);
      check(Lang.t(code, "guide_ota_c10_note").contains("OPD2515 17.0.2.300(CN01)"),
          "v1.3.4: the C.10 OTA checklist note names the OTA in " + code);
    }

    // ---- 6. v1.3.5: compare field InputFilter matches the 80-code-point preview ----
    check(CompareSample.filterInsert("", 0, 0, "abc", 0, 3) == null,
        "v1.3.5: a short insert is accepted unchanged (null)");
    check(CompareSample.filterInsert(null, 0, 0, "abc", 0, 3) == null,
        "v1.3.5: null dest is treated as an empty field");
    String d78 = repeat("a", 78);
    check("bc".equals(CompareSample.filterInsert(d78, 78, 78, "bcd", 0, 3)),
        "v1.3.5: an insert past 80 code points is cut to the remaining room");
    String d79 = repeat("a", 79);
    String emojiFit = (String) CompareSample.filterInsert(d79, 79, 79, "\uD83D\uDE00x", 0, 3);
    check("\uD83D\uDE00".equals(emojiFit) && !Character.isHighSurrogate(emojiFit.charAt(emojiFit.length() - 1)),
        "v1.3.5: the filter never splits a surrogate pair at the 80-code-point boundary");
    check("".equals(CompareSample.filterInsert(repeat("a", 80), 80, 80, "x", 0, 1)),
        "v1.3.5: an insert into a full 80-code-point field is rejected");
    check(CompareSample.filterInsert(repeat("a", 80), 0, 68, "hello", 0, 5) == null,
        "v1.3.5: replacing a selection frees room for the new insert");
    check("ab c".equals(CompareSample.filterInsert("", 0, 0, "a\u0007b\nc", 0, 5)),
        "v1.3.5: the filter drops ISO controls and turns a newline into a space");
    check("".equals(CompareSample.filterInsert("", 0, 0, "\u0001", 0, 1)),
        "v1.3.5: a control-only insert is rejected");
    check("AB".equals(CompareSample.filterInsert("", 0, 0, "A\uD83DB", 0, 4)),
        "v1.3.5: the filter drops a lone surrogate half");
    check(CompareSample.filterInsert("abc", 1, 2, "", 0, 0) == null,
        "v1.3.5: a pure deletion is always accepted");
    check("bc".equals(CompareSample.filterInsert(d78, 78, 78, "XXbcd", 2, 5)),
        "v1.3.5: the filter honours the source sub-range [start, end)");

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
