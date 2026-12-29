// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Desktop JVM tests for PadFont's pure-Java core (FontInspector + FontRepository helpers). No test
 * framework needed: plain assertions, exit code 1 on any failure.
 */
public final class FontInspectorTest {
  private static int checks = 0;

  public static void main(String[] args) throws Exception {
    File tmp = new File("build/jvm-tests/fixtures");
    deleteRec(tmp);
    tmp.mkdirs();

    // ---- 1. SFNT validation ----
    File garbage = new File(tmp, "garbage.ttf");
    write(garbage, "not a font at all, just text".getBytes(StandardCharsets.US_ASCII));
    expectIoError(garbage, "garbage");
    expectMsgContains(garbage, "TTF/OTF");

    File ttc = new File(tmp, "collection.ttc");
    write(ttc, new byte[] {'t', 't', 'c', 'f', 0, 1, 0, 0, 0, 0, 0, 2});
    expectIoError(ttc, "ttc");
    expectMsgContains(ttc, ".ttc");

    File tiny = new File(tmp, "tiny.ttf");
    write(tiny, new byte[] {0, 1, 0, 0});
    expectIoError(tiny, "tiny");
    expectMsgContains(tiny, "너무 작");

    File huge = new File(tmp, "huge.ttf");
    try (RandomAccessFile raf = new RandomAccessFile(huge, "rw")) {
      raf.setLength(FontInspector.MAX_FONT_BYTES + 1);
    }
    expectIoError(huge, "48MB limit");
    expectMsgContains(huge, "48MB");

    File noCmap = new File(tmp, "nocmap.ttf");
    writeSfnt(noCmap, 0x00010000, tables("name", new byte[32]));
    expectMsgContains(noCmap, "cmap");

    File missing = new File(tmp, "missing.ttf");
    expectIoError(missing, "missing file");

    // ---- 2. Coverage detection: cmap format 4 ----
    File latinOnly = new File(tmp, "latin-only.ttf");
    writeSfnt(
        latinOnly,
        0x00010000,
        tables("cmap", cmapFormat4(new int[][] {{0x0020, 0x007E, 1 - 0x0020}})));
    FontInspector.Info lat = FontInspector.inspect(latinOnly);
    check("TTF".equals(lat.format), "latin-only format TTF");
    check(!lat.hasKorean && lat.hasLatin, "latin-only coverage: " + lat.summary());
    check(!lat.hasWghtAxis && !lat.hasItalAxis && !lat.isVariable(), "latin-only static");
    check(lat.sizeBytes == latinOnly.length(), "sizeBytes matches file length");

    File bothStatic = new File(tmp, "ko-en-static.ttf");
    writeSfnt(
        bothStatic,
        0x00010000,
        tables(
            "cmap",
            cmapFormat4(
                new int[][] {{0x0020, 0x007E, 1 - 0x0020}, {0xAC00, 0xD7A3, 1 - 0xAC00}})));
    FontInspector.Info both = FontInspector.inspect(bothStatic);
    check(both.hasKorean && both.hasLatin, "ko+en static coverage: " + both.summary());
    check("정적".equals(axesStatic(both)), "summary says static");

    File koreanOnly = new File(tmp, "ko-only.ttf");
    writeSfnt(
        koreanOnly,
        0x00010000,
        tables("cmap", cmapFormat4(new int[][] {{0xAC00, 0xD7A3, 1 - 0xAC00}})));
    FontInspector.Info ko = FontInspector.inspect(koreanOnly);
    check(ko.hasKorean && !ko.hasLatin, "ko-only coverage: " + ko.summary());

    // Coverage where one sample is missing: hangul range excludes 다 (0xB2E4)? 없다 — test partial
    // latin (no digits) is reported as no Latin.
    File lettersOnly = new File(tmp, "letters-only.ttf");
    writeSfnt(
        lettersOnly,
        0x00010000,
        tables("cmap", cmapFormat4(new int[][] {{0x0041, 0x005A, 1 - 0x0041}, {0x0061, 0x007A, 1 - 0x0061}})));
    FontInspector.Info letters = FontInspector.inspect(lettersOnly);
    check(!letters.hasLatin && !letters.hasKorean, "letters without digits is not Latin-complete");

    // ---- 3. Coverage detection: cmap format 12 with OTF magic ----
    File otf = new File(tmp, "full.otf");
    writeSfnt(
        otf,
        0x4F54544F,
        tables(
            "cmap",
            cmapFormat12(
                new int[][] {
                  {0x0030, 0x007A, 5},
                  {0xAC00, 0xD7A3, 1000},
                  {0x1F600, 0x1F64F, 9000}
                })));
    FontInspector.Info otfInfo = FontInspector.inspect(otf);
    check("OTF".equals(otfInfo.format), "OTF format");
    check(otfInfo.hasKorean && otfInfo.hasLatin, "OTF format 12 coverage: " + otfInfo.summary());

    File otfGlyphZero = new File(tmp, "zero-glyph.otf");
    writeSfnt(
        otfGlyphZero,
        0x4F54544F,
        tables(
            "cmap",
            cmapFormat12(
                new int[][] {
                  {0x0030, 0x007A, 5},
                  {0xAC00, 0xAC00, 3},
                  {0xD55C, 0xD55C, 0},
                  {0xAE00, 0xAE00, 3},
                  {0xB2E4, 0xB2E4, 3}
                })));
    FontInspector.Info zero = FontInspector.inspect(otfGlyphZero);
    check(!zero.hasKorean, "format 12 glyph 0 is not coverage");

    // ---- 3b. v1.2.5: per-code-point cmap coverage for the compare preview (issue #1) ----
    FontInspector.Coverage latCov = FontInspector.coverage(latinOnly);
    check(!latCov.isEmpty() && latCov.supports('A') && latCov.supports('~') && !latCov.supports('₩'),
        "format 4 coverage: ASCII range supported, won sign missing");
    int[] missingLat = latCov.missing("A₩가 A₩");
    check(Arrays.equals(missingLat, new int[] {0x20A9, 0xAC00}),
        "missing() returns unique missing code points in first-appearance order: " + Arrays.toString(missingLat));
    check(latCov.missing("  A\tB\n").length == 0, "missing() ignores whitespace and control characters");
    check(latCov.missing(null).length == 0 && latCov.missing("").length == 0, "missing() handles null/empty");
    check(latCov.missing("A\u200DB\uFE0F").length == 0, "missing() ignores ZWJ and variation selectors");

    FontInspector.Coverage koCov = FontInspector.coverage(bothStatic);
    check(koCov.supports(0xAC00) && koCov.supports(0xD7A3) && koCov.supports('0')
            && !koCov.supports(0x20A9) && !koCov.supports(0x2103),
        "format 4 Hangul range coverage: 가..힣 supported, ₩/℃ missing");
    check(CompareSample.hasBatchim(CompareSample.DEFAULT_SENTENCE),
        "the default sentence contains a Hangul syllable with batchim");
    check(CompareSample.normalize(compareDefaultRaw()).equals(CompareSample.DEFAULT_SENTENCE),
        "CompareSample.normalize blank -> DEFAULT_SENTENCE");
    check(koCov.missing(CompareSample.DEFAULT_SENTENCE).length > 0,
        "the default sentence exercises at least one missing glyph on a ko+ASCII-only font");

    FontInspector.Coverage otfCov = FontInspector.coverage(otf);
    check(otfCov.supports(0x1F600) && otfCov.supports(0x1F64F) && otfCov.supports(0xAC00)
            && otfCov.supports('z') && !otfCov.supports(' '),
        "format 12 supplementary range coverage (emoji) works");
    check(Arrays.equals(otfCov.missing("😀😁₩←"), new int[] {0x20A9, 0x2190}),
        "missing() finds ₩ and arrow on the emoji+ko font");

    FontInspector.Coverage zeroCov = FontInspector.coverage(otfGlyphZero);
    check(zeroCov.supports(0xAC00) && !zeroCov.supports(0xD55C),
        "format 12 startGlyph 0 entry is not covered");

    // format 4 with an idRangeOffset glyph array that has a 0 hole at B.
    File hole = new File(tmp, "hole.ttf");
    writeSfnt(
        hole,
        0x00010000,
        tables("cmap", cmapFormat4GlyphArray(0x0041, new int[] {1, 0, 1}, 1)));
    FontInspector.Coverage holeCov = FontInspector.coverage(hole);
    check(holeCov.supports('A') && !holeCov.supports('B') && holeCov.supports('C') && !holeCov.supports('D'),
        "format 4 idRangeOffset glyph array: glyph 0 hole is missing");
    check(Arrays.equals(FontInspector.missingCodePoints(hole, "ABCD"), new int[] {'B', 'D'}),
        "missingCodePoints helper");
    boolean covThrew = false;
    try {
      FontInspector.coverage(garbage);
    } catch (IOException expected) {
      covThrew = true;
    }
    check(covThrew, "coverage rejects garbage like inspect");
    boolean covTtc = false;
    try {
      FontInspector.coverage(ttc);
    } catch (IOException expected) {
      covTtc = expected.getMessage().contains(".ttc");
    }
    check(covTtc, "coverage rejects .ttc");

    // Truncated SFNT payloads are reported as IOException, never as a runtime crash.
    File truncated = new File(tmp, "truncated.ttf");
    writeSfnt(
        truncated,
        0x00010000,
        tables("cmap", cmapFormat4(new int[][] {{0xAC00, 0xD7A3, 1 - 0xAC00}})));
    byte[] fullBytes = Files.readAllBytes(truncated.toPath());
    write(truncated, Arrays.copyOf(fullBytes, fullBytes.length / 2));
    expectIoError(truncated, "truncated cmap body");
    File truncatedHeader = new File(tmp, "truncated-header.ttf");
    write(truncatedHeader, Arrays.copyOf(fullBytes, 20));
    expectIoError(truncatedHeader, "truncated table directory");

    // fvar with an out-of-range axesArrayOffset just reports no axes (no overflow/crash).
    byte[] weirdFvar = new byte[16];
    weirdFvar[1] = 1; // majorVersion
    weirdFvar[4] = (byte) 0xFF;
    weirdFvar[5] = (byte) 0xFF; // axesArrayOffset = 65535
    weirdFvar[9] = 1; // axisCount
    weirdFvar[11] = 20; // axisSize
    File weirdFvarFont = new File(tmp, "weird-fvar.ttf");
    writeSfnt(
        weirdFvarFont,
        0x00010000,
        tables(
            "cmap",
            cmapFormat4(
                new int[][] {{0x0020, 0x007E, 1 - 0x0020}, {0xAC00, 0xD7A3, 1 - 0xAC00}}),
            "fvar",
            weirdFvar));
    FontInspector.Info weird = FontInspector.inspect(weirdFvarFont);
    check(!weird.hasWghtAxis && !weird.hasItalAxis && !weird.isVariable(), "out-of-range fvar offset -> static");

    // ---- 4. Variable font axes (fvar) ----
    File varWght = new File(tmp, "var-wght.ttf");
    writeSfnt(
        varWght,
        0x00010000,
        tables(
            "cmap",
            cmapFormat4(
                new int[][] {{0x0020, 0x007E, 1 - 0x0020}, {0xAC00, 0xD7A3, 1 - 0xAC00}}),
            "fvar",
            fvar(new String[] {"wght"})));
    FontInspector.Info vw = FontInspector.inspect(varWght);
    check(vw.hasWghtAxis && !vw.hasItalAxis && vw.isVariable(), "wght-only variable");

    File varBoth = new File(tmp, "var-both.ttf");
    writeSfnt(
        varBoth,
        0x00010000,
        tables(
            "cmap",
            cmapFormat4(
                new int[][] {{0x0020, 0x007E, 1 - 0x0020}, {0xAC00, 0xD7A3, 1 - 0xAC00}}),
            "fvar",
            fvar(new String[] {"wght", "ital", "opsz"})));
    FontInspector.Info vb = FontInspector.inspect(varBoth);
    check(vb.hasWghtAxis && vb.hasItalAxis, "wght+ital variable");
    check(vb.summary().contains("가변") && vb.summary().contains("한글 지원"), "Korean summary: " + vb.summary());

    File varItal = new File(tmp, "var-ital.ttf");
    writeSfnt(
        varItal,
        0x00010000,
        tables(
            "cmap",
            cmapFormat4(
                new int[][] {{0x0020, 0x007E, 1 - 0x0020}, {0xAC00, 0xD7A3, 1 - 0xAC00}}),
            "fvar",
            fvar(new String[] {"ital"})));
    FontInspector.Info vi = FontInspector.inspect(varItal);
    check(!vi.hasWghtAxis && vi.hasItalAxis, "ital-only variable detected");
    check(vi.summary().contains("가변 (ital)"), "ital-only summary: " + vi.summary());

    // ---- 5. Scope compatibility ----
    check(FontInspector.compatibilityError(lat, FontInspector.SCOPE_LATIN) == null, "latin-only can apply latin");
    check(FontInspector.compatibilityError(lat, FontInspector.SCOPE_ALL) != null, "latin-only cannot apply all");
    check(
        FontInspector.compatibilityError(lat, FontInspector.SCOPE_ALL).contains("영문만"),
        "latin-only error suggests 영문만");
    check(FontInspector.compatibilityError(lat, FontInspector.SCOPE_KOREAN) != null, "latin-only cannot apply korean");
    check(FontInspector.compatibilityError(ko, FontInspector.SCOPE_KOREAN) == null, "ko-only can apply korean");
    check(FontInspector.compatibilityError(ko, FontInspector.SCOPE_ALL) != null, "ko-only cannot apply all");
    check(
        FontInspector.compatibilityError(ko, FontInspector.SCOPE_ALL).contains("한글만"),
        "ko-only error suggests 한글만");
    check(FontInspector.compatibilityError(both, FontInspector.SCOPE_ALL) == null, "ko+en can apply all");
    check(FontInspector.compatibilityError(both, FontInspector.SCOPE_KOREAN) == null, "ko+en can apply korean");
    check(FontInspector.compatibilityError(both, FontInspector.SCOPE_LATIN) == null, "ko+en can apply latin");
    check(FontInspector.compatibilityError(both, "all; reboot") != null, "invalid scope rejected");
    check(FontInspector.compatibilityError(null, FontInspector.SCOPE_ALL) != null, "null info rejected");
    try {
      FontInspector.checkCompatibility(lat, FontInspector.SCOPE_ALL);
      throw new AssertionError("checkCompatibility should throw");
    } catch (IllegalArgumentException expected) {
      check(expected.getMessage().contains("한글"), "checkCompatibility Korean message");
    }
    check("한글 + 영문".equals(FontInspector.scopeLabel(FontInspector.SCOPE_ALL)), "scopeLabel all");
    check("한글만".equals(FontInspector.scopeLabel(FontInspector.SCOPE_KOREAN)), "scopeLabel korean");
    check("영문만".equals(FontInspector.scopeLabel(FontInspector.SCOPE_LATIN)), "scopeLabel latin");

    // ---- 6. XML patching ----
    String fallbackXml =
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<familyset>\n"
            + "  <family name=\"sans-serif\">\n"
            + "    <font supportedAxes=\"wght,ital\">\n"
            + "      Roboto-Regular.ttf\n"
            + "      <axis tag=\"wdth\" stylevalue=\"100.0\"/>\n"
            + "    </font>\n"
            + "  </family>\n"
            + "  <family lang=\"ja\">\n"
            + "    <font weight=\"400\" style=\"normal\" index=\"0\" supportedAxes=\"wght\">NotoSansCJK-Regular.ttc</font>\n"
            + "  </family>\n"
            + "  <family lang=\"zh-Hans\">\n"
            + "    <font weight=\"400\" style=\"normal\" index=\"2\">NotoSansCJK-Regular.ttc</font>\n"
            + "  </family>\n"
            + "  <family lang=\"ko\">\n"
            + "    <font weight=\"400\" style=\"normal\" index=\"1\" supportedAxes=\"wght\">NotoSansCJK-Regular.ttc</font>\n"
            + "    <font weight=\"400\" style=\"normal\" index=\"1\" fallbackFor=\"serif\">NotoSerifCJK-Regular.ttc</font>\n"
            + "  </family>\n"
            + "  <family lang=\"und-Zsye\">\n"
            + "    <font weight=\"400\" style=\"normal\">NotoColorEmoji.ttf</font>\n"
            + "  </family>\n"
            + "</familyset>\n";

    String allStatic =
        FontInspector.patchFontXml(
            fallbackXml, FontInspector.SCOPE_ALL, "SysSans-En-Regular.ttf", true, false, false);
    check(allStatic.contains("<font weight=\"400\" style=\"normal\">SysSans-En-Regular.ttf</font>"), "ALL static ko family patched");
    check(!allStatic.contains("index=\"1\" supportedAxes=\"wght\">NotoSansCJK"), "ALL replaced CJK ko entry");
    check(allStatic.contains("NotoSerifCJK-Regular.ttc"), "ALL preserves serif fallback");
    check(allStatic.contains("NotoSansCJK-Regular.ttc</font>"), "ALL preserves ja/zh");
    check(allStatic.contains("index=\"0\" supportedAxes=\"wght\">NotoSansCJK-Regular.ttc"), "ALL preserves ja index 0");
    check(allStatic.contains("index=\"2\">NotoSansCJK-Regular.ttc"), "ALL preserves zh");
    check(allStatic.contains("NotoColorEmoji.ttf"), "ALL preserves emoji");
    check(!allStatic.contains("supportedAxes=\"wght,ital\""), "ALL static strips wght,ital axes");
    check(!allStatic.contains("<axis tag=\"wdth\""), "ALL static drops axis children");
    check(allStatic.contains("weight=\"400\" style=\"normal\">"), "ALL static keeps weight/style");

    String koVar =
        FontInspector.patchFontXml(
            fallbackXml, FontInspector.SCOPE_KOREAN, "OplusOSUI-XThin.ttf", true, true, false);
    check(koVar.contains("supportedAxes=\"wght\">OplusOSUI-XThin.ttf</font>"), "KO var ko family patched");
    check(koVar.contains("NotoSerifCJK-Regular.ttc"), "KO var preserves serif");
    check(koVar.contains("supportedAxes=\"wght,ital\""), "KO var leaves sans-serif untouched");
    check(koVar.contains("index=\"0\" supportedAxes=\"wght\">NotoSansCJK-Regular.ttc</font>"), "KO var leaves ja untouched");

    String latVar =
        FontInspector.patchFontXml(
            fallbackXml, FontInspector.SCOPE_LATIN, "SysSans-En-Regular.ttf", true, true, false);
    check(!latVar.contains("supportedAxes=\"wght,ital\""), "LATIN var drops ital from sans-serif");
    check(latVar.contains("supportedAxes=\"wght\""), "LATIN var keeps wght");
    check(latVar.contains("index=\"1\" supportedAxes=\"wght\">NotoSansCJK-Regular.ttc"), "LATIN var leaves ko untouched");
    check(latVar.contains("fallbackFor=\"serif\">NotoSerifCJK-Regular.ttc"), "LATIN var preserves serif");

    String latStatic =
        FontInspector.patchFontXml(
            fallbackXml, FontInspector.SCOPE_LATIN, "SysSans-En-Regular.ttf", true, false, false);
    check(latStatic.contains("weight=\"400\" style=\"normal\">"), "LATIN static strips supportedAxes");
    check(latStatic.contains("index=\"1\" supportedAxes=\"wght\">NotoSansCJK"), "LATIN static leaves ko untouched");
    check(latStatic.contains("NotoColorEmoji.ttf"), "LATIN static preserves emoji");

    // fonts.xml style (not fallback xml): variable font writes weights 100..900 with axis children.
    String fontsXml =
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<familyset>\n"
            + "  <family name=\"sans-serif\">\n"
            + "    <font weight=\"400\" style=\"normal\" supportedAxes=\"wght,ital\">Roboto-Regular.ttf</font>\n"
            + "  </family>\n"
            + "  <family lang=\"ko\">\n"
            + "    <font weight=\"400\" style=\"normal\" index=\"1\">NotoSansCJK-Regular.ttc</font>\n"
            + "  </family>\n"
            + "</familyset>\n";
    String fontsKoVar =
        FontInspector.patchFontXml(
            fontsXml, FontInspector.SCOPE_ALL, "SysSans-En-Regular.ttf", false, true, false);
    check(fontsKoVar.contains("<font weight=\"100\" style=\"normal\">SysSans-En-Regular.ttf"), "fonts.xml ko var weight 100");
    check(fontsKoVar.contains("<font weight=\"900\" style=\"normal\">SysSans-En-Regular.ttf"), "fonts.xml ko var weight 900");
    check(fontsKoVar.contains("<axis tag=\"wght\" stylevalue=\"400\"/>"), "fonts.xml ko var wght axis 400");
    check(fontsKoVar.contains("supportedAxes=\"wght\">Roboto-Regular.ttf"), "fonts.xml var keeps wght for sans-serif");
    check(!fontsKoVar.contains("supportedAxes=\"wght,ital\""), "fonts.xml var drops ital for sans-serif");

    String fontsKoStatic =
        FontInspector.patchFontXml(
            fontsXml, FontInspector.SCOPE_KOREAN, "OplusOSUI-XThin.ttf", false, false, false);
    check(fontsKoStatic.contains("<font weight=\"400\" style=\"normal\">OplusOSUI-XThin.ttf</font>"), "fonts.xml ko static single weight");
    check(!fontsKoStatic.contains("weight=\"100\""), "fonts.xml ko static no weight ramp");

    // Pre-existing style/weight attributes must not be duplicated.
    String preAttrXml =
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<familyset>\n"
            + "  <family name=\"sans-serif\">\n"
            + "    <font style=\"normal\" supportedAxes=\"wght,ital\">Roboto-Regular.ttf</font>\n"
            + "  </family>\n"
            + "  <family lang=\"ko\">\n"
            + "    <font weight=\"400\" style=\"normal\" index=\"1\">NotoSansCJK-Regular.ttc</font>\n"
            + "  </family>\n"
            + "</familyset>\n";
    String preAttr =
        FontInspector.patchFontXml(
            preAttrXml, FontInspector.SCOPE_ALL, "SysSans-En-Regular.ttf", true, false, false);
    check(!preAttr.contains("style=\"normal\" style=\"normal\""), "no duplicated style attribute");
    check(preAttr.contains("weight=\"400\""), "missing weight added once");

    // Errors
    expectIllegalState(
        () ->
            FontInspector.patchFontXml(
                "<familyset><family name=\"sans-serif\"><font supportedAxes=\"wght\">Broken</family></familyset>",
                FontInspector.SCOPE_LATIN,
                "SysSans-En-Regular.ttf",
                true,
                false,
                false),
        "malformed XML rejected");
    expectIllegalArgument(
        () ->
            FontInspector.patchFontXml(
                "<fontconfig><family/></fontconfig>", FontInspector.SCOPE_ALL, "SysSans-En-Regular.ttf", true, false, false),
        "non-familyset XML rejected");
    expectIllegalState(
        () ->
            FontInspector.patchFontXml(
                "<familyset><family lang=\"ja\"><font>NotoSansCJK-Regular.ttc</font></family></familyset>",
                FontInspector.SCOPE_KOREAN,
                "SysSans-En-Regular.ttf",
                true,
                false,
                false),
        "missing ko family rejected");
    expectIllegalArgument(
        () ->
            FontInspector.patchFontXml(
                fallbackXml, FontInspector.SCOPE_KOREAN, "../evil.ttf", true, false, false),
        "korean target filename validated");
    expectIllegalArgument(
        () ->
            FontInspector.patchFontXml(
                fallbackXml, FontInspector.SCOPE_KOREAN, "Noto Sans.ttf", true, false, false),
        "korean target filename with space rejected");
    expectIllegalArgument(
        () -> FontInspector.patchFontXml(fallbackXml, "all; reboot", "SysSans-En-Regular.ttf", true, false, false),
        "invalid scope rejected in patchFontXml");
    expectIllegalState(
        () ->
            FontInspector.patchFontXml(
                "<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY a \"b\">]><familyset><family lang=\"ko\"><font>a.ttf</font></family></familyset>",
                FontInspector.SCOPE_KOREAN,
                "SysSans-En-Regular.ttf",
                true,
                false,
                false),
        "DTD/entity rejected");

    // ---- 7. Repository helpers ----
    check("Pretendard Variable.ttf".equals(FontRepository.sanitizeDisplayName(" Pretendard Variable.ttf ")), "sanitize trims");
    check(!FontRepository.sanitizeDisplayName("a\nb=c").contains("\n"), "sanitize strips newlines");
    check(!FontRepository.sanitizeDisplayName("a\nb=c").contains("="), "sanitize strips equals");
    check("custom.ttf".equals(FontRepository.sanitizeDisplayName(null)), "sanitize null default");
    check(FontRepository.sanitizeDisplayName(repeat("x", 200)).length() == 80, "sanitize caps length at 80");
    String dirtyName = FontRepository.sanitizeDisplayName("A\u001b[31m\u202Eevil\u2028B.ttf");
    check("Aevil B.ttf".equals(dirtyName),
        "v1.3.0: sanitizeDisplayName removes ANSI escapes, bidi overrides and line separators: " + dirtyName);
    check("custom.ttf".equals(FontRepository.sanitizeDisplayName("\u202E\u001b[0m")), "v1.3.0: a name that cleans to empty falls back to custom.ttf");
    // v1.3.1 audit: an 80-char cut must never split a surrogate pair (emoji) in half.
    String emojiTail = new String(new char[79]).replace('\0', 'a') + "\uD83D\uDE00" + "tail.ttf";
    String cutEmoji = FontRepository.sanitizeDisplayName(emojiTail);
    check(cutEmoji.length() == 79 && cutEmoji.equals(new String(new char[79]).replace('\0', 'a')),
        "v1.3.1: sanitizeDisplayName drops a high surrogate at the 80-char cut instead of writing broken UTF-16");
    String ascii81 = new String(new char[81]).replace('\0', 'b');
    check(FontRepository.sanitizeDisplayName(ascii81).length() == 80,
        "v1.3.1: an 81-char ASCII name is still cut to 80");

    Map<String, String> dump =
        FontRepository.parseXmlDump(
            "@@xml:fonts.xml\n<familyset>\n  <family/>\n</familyset>\n@@end\n@@xml:font_fallback.xml\n<a/>\n@@end\n");
    check(dump.size() == 2 && dump.get("fonts.xml").contains("<familyset>"), "parseXmlDump sections");
    check("<a/>".equals(dump.get("font_fallback.xml").trim()), "parseXmlDump second section");

    check(FontRepository.parseAppliedCount("applied 7\n@@rc=0\n") == 7, "parseAppliedCount");
    check(FontRepository.parseAppliedCount("error: nope\n") == 0, "parseAppliedCount no match");
    check(FontRepository.parseAppliedCount("applied abc\n") == 0, "parseAppliedCount bad number");

    // targets all live under allowed prefixes and are unique
    java.util.Set<String> seen = new java.util.HashSet<>();
    for (String t : FontRepository.LATIN_TARGETS) {
      check(seen.add(t) && t.startsWith("/system/fonts/"), "latin target well-formed: " + t);
    }
    check(FontRepository.KOREAN_ONLY_FONT_TARGET.startsWith("/system/fonts/"), "korean target prefix");
    for (String t : FontRepository.XML_TARGETS) {
      check(t.endsWith(".xml") && (t.startsWith("/system/etc/") || t.startsWith("/system_ext/etc/")), "xml target: " + t);
    }
    check(FontRepository.LATIN_TARGETS.length == 5, "latin target count 5 (3 proven + 2 optional)");

    // ---- 8. XML edge cases: attribute order, comments, self-closing tags, supportedAxes ----
    String attrOrderXml =
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<familyset>\n"
            + "  <family lang=\"und\" name=\"sans-serif\">\n"
            + "    <font supportedAxes=\"wght,ital\">Roboto-Regular.ttf\n"
            + "      <axis tag=\"wdth\" stylevalue=\"100\"/>\n"
            + "    </font>\n"
            + "  </family>\n"
            + "  <family name=\"Noto Sans CJK KR\" lang=\"ko\">\n"
            + "    <font weight=\"400\" style=\"normal\" index=\"1\">NotoSansCJK-Regular.ttc</font>\n"
            + "    <font weight=\"400\" style=\"normal\" index=\"1\" fallbackFor=\"serif\">NotoSerifCJK-Regular.ttc</font>\n"
            + "  </family>\n"
            + "</familyset>\n";
    String attrPatched =
        FontInspector.patchFontXml(
            attrOrderXml, FontInspector.SCOPE_ALL, "SysSans-En-Regular.ttf", true, false, false);
    check(attrPatched.contains("<family name=\"Noto Sans CJK KR\" lang=\"ko\">"), "attr-order ko open tag kept");
    check(attrPatched.contains("SysSans-En-Regular.ttf</font>"), "attr-order ko family patched");
    check(attrPatched.contains("NotoSerifCJK-Regular.ttc"), "attr-order serif preserved");
    check(!attrPatched.contains("supportedAxes=\"wght,ital\""), "attr-order sans-serif static patched");
    check(attrPatched.contains("<font weight=\"400\" style=\"normal\">Roboto-Regular.ttf"), "attr-order sans-serif font rebuilt");

    // Commented-out ko family must not be patched or counted as found.
    String commentedKoXml =
        "<?xml version=\"1.0\"?>\n<familyset>\n"
            + "  <!-- <family lang=\"ko\"><font>OldServer.ttf</font></family> -->\n"
            + "  <family lang=\"ko\">\n    <font weight=\"400\" style=\"normal\">NotoSansCJK-Regular.ttc</font>\n  </family>\n"
            + "</familyset>\n";
    String commentedPatched =
        FontInspector.patchFontXml(
            commentedKoXml, FontInspector.SCOPE_KOREAN, "OplusOSUI-XThin.ttf", true, false, false);
    check(commentedPatched.contains("<!-- <family lang=\"ko\"><font>OldServer.ttf</font></family> -->"), "commented ko family untouched");
    check(commentedPatched.contains("<font weight=\"400\" style=\"normal\">OplusOSUI-XThin.ttf</font>"), "real ko family patched despite comment");
    expectIllegalState(
        () ->
            FontInspector.patchFontXml(
                "<familyset><!-- <family lang=\"ko\"><font>x.ttf</font></family> --><family lang=\"ja\"><font>j.ttf</font></family></familyset>",
                FontInspector.SCOPE_KOREAN,
                "OplusOSUI-XThin.ttf",
                true,
                false,
                false),
        "only commented ko family -> not found");

    // Commented-out serif entry and self-closing <font/> inside the ko family.
    String koEdgeXml =
        "<?xml version=\"1.0\"?>\n<familyset>\n"
            + "  <family lang=\"ko\">\n"
            + "    <font weight=\"400\" style=\"normal\" />\n"
            + "    <font weight=\"700\" style=\"normal\">NotoSansCJK-Bold.ttc</font>\n"
            + "    <!-- <font weight=\"400\" style=\"normal\" fallbackFor=\"serif\">CommentedSerif.ttc</font> -->\n"
            + "    <font weight=\"400\" style=\"normal\" fallbackFor=\"serif\">RealSerif.ttc</font>\n"
            + "  </family>\n"
            + "</familyset>\n";
    String koEdge =
        FontInspector.patchFontXml(
            koEdgeXml, FontInspector.SCOPE_KOREAN, "OplusOSUI-XThin.ttf", true, false, false);
    check(koEdge.contains("OplusOSUI-XThin.ttf</font>"), "ko edge family patched");
    check(koEdge.contains("RealSerif.ttc"), "real serif entry preserved");
    check(!koEdge.contains("CommentedSerif.ttc"), "commented serif entry dropped, not activated");
    // Exactly one serif <font> entry survives (not duplicated by the self-closing tag swallowing).
    int serifCount = 0;
    for (int p = koEdge.indexOf("fallbackFor=\"serif\""); p >= 0; p = koEdge.indexOf("fallbackFor=\"serif\"", p + 1)) serifCount++;
    check(serifCount == 1, "exactly one serif entry preserved: " + serifCount);
    check(!koEdge.contains("NotoSansCJK-Bold.ttc"), "non-serif ko entries replaced");

    // supportedAxes variants + self-closing font tags in the primary sans family.
    String axesXml =
        "<?xml version=\"1.0\"?>\n<familyset>\n"
            + "  <family lang=\"und\" name=\"sans-serif\">\n"
            + "    <font supportedAxes=\"ital, wght\">Roboto-Regular.ttf</font>\n"
            + "    <!-- <font supportedAxes=\"wght,ital\">Commented.ttf</font> -->\n"
            + "  </family>\n"
            + "  <family name=\"sans-serif-condensed\">\n"
            + "    <font supportedAxes=\"wght,ital\" />\n"
            + "  </family>\n"
            + "  <family name=\"roboto\">\n"
            + "    <font weight=\"400\" style=\"normal\" supportedAxes=\"wght,ital,wdth\">\n"
            + "      Roboto-Regular.ttf\n"
            + "      <axis tag=\"ital\" stylevalue=\"0\"/>\n"
            + "      <axis tag=\"opsz\" stylevalue=\"14\"/>\n"
            + "      <axis tag=\"slnt\" stylevalue=\"0\"/>\n"
            + "    </font>\n"
            + "  </family>\n"
            + "</familyset>\n";
    String axesWghtOnly =
        FontInspector.patchFontXml(axesXml, FontInspector.SCOPE_LATIN, "SysSans-En-Regular.ttf", true, true, false);
    check(axesWghtOnly.contains("supportedAxes=\"wght\">Roboto-Regular.ttf"), "spaced/ordered supportedAxes normalized to wght");
    check(axesWghtOnly.contains("<!-- <font supportedAxes=\"wght,ital\">Commented.ttf</font> -->"), "commented font tag untouched");
    check(!axesWghtOnly.contains("<axis tag=\"ital\""), "ital axis child removed");
    check(axesWghtOnly.contains("<axis tag=\"opsz\""), "non-ital axis child kept for wght-only variable font");

    String axesStatic =
        FontInspector.patchFontXml(axesXml, FontInspector.SCOPE_LATIN, "SysSans-En-Regular.ttf", true, false, false);
    check(axesStatic.contains("<font weight=\"400\" style=\"normal\">Roboto-Regular.ttf</font>"), "static rebuild of font without attrs");
    check(axesStatic.contains("<font weight=\"400\" style=\"normal\" />"), "self-closing font tag stays self-closing");
    String axesStaticNoComments = axesStatic.replaceAll("(?s)<!--.*?-->", "");
    check(!axesStaticNoComments.contains("supportedAxes"), "static strips every active supportedAxes attribute");
    check(!axesStaticNoComments.contains("<axis"), "static removes every axis child (opsz/slnt included)");
    check(axesStatic.contains("weight=\"400\" style=\"normal\">\n      Roboto-Regular.ttf"), "static rebuild keeps existing weight/style once");

    // ital-only stock supportedAxes with a wght-only replacement becomes a static instance.
    String italOnlyXml =
        "<?xml version=\"1.0\"?>\n<familyset>\n"
            + "  <family name=\"sans-serif\">\n"
            + "    <font supportedAxes=\"ital\">Roboto-Regular.ttf\n      <axis tag=\"ital\" stylevalue=\"0\"/>\n      <axis tag=\"wght\" stylevalue=\"400\"/>\n    </font>\n"
            + "  </family>\n"
            + "  <family lang=\"ko\"><font>NotoSansCJK-Regular.ttc</font></family>\n"
            + "</familyset>\n";
    String italOnlyOut =
        FontInspector.patchFontXml(italOnlyXml, FontInspector.SCOPE_LATIN, "SysSans-En-Regular.ttf", true, true, false);
    check(!italOnlyOut.contains("supportedAxes"), "ital-only supportedAxes dropped for wght-only font");
    check(italOnlyOut.contains("<font weight=\"400\" style=\"normal\">Roboto-Regular.ttf"), "ital-only tag becomes static instance");
    check(!italOnlyOut.contains("<axis tag=\"ital\""), "ital-only axis child removed");
    check(italOnlyOut.contains("<axis tag=\"wght\" stylevalue=\"400\"/>"), "wght axis child kept");

    // Large 200KB+ font XML still patches cleanly and validates.
    StringBuilder big = new StringBuilder("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<familyset>\n");
    for (int i = 0; i < 3000; i++) {
      big.append("  <family lang=\"xx")
          .append(i)
          .append("\">\n    <font weight=\"400\" style=\"normal\">Font")
          .append(i)
          .append(".ttf</font>\n  </family>\n");
    }
    big.append("  <family name=\"sans-serif\">\n    <font supportedAxes=\"wght,ital\">Roboto-Regular.ttf</font>\n  </family>\n");
    big.append("  <family lang=\"ko\">\n    <font weight=\"400\" style=\"normal\" index=\"1\">NotoSansCJK-Regular.ttc</font>\n  </family>\n</familyset>\n");
    String bigXml = big.toString();
    check(bigXml.length() > 200_000, "big XML fixture is 200KB+: " + bigXml.length());
    long t0 = System.nanoTime();
    String bigOut =
        FontInspector.patchFontXml(
            bigXml, FontInspector.SCOPE_ALL, "SysSans-En-Regular.ttf", true, false, false);
    long elapsedMs = (System.nanoTime() - t0) / 1_000_000L;
    check(bigOut.contains("SysSans-En-Regular.ttf</font>"), "200KB+ XML ko family patched");
    check(bigOut.contains("<font weight=\"400\" style=\"normal\">Roboto-Regular.ttf"), "200KB+ XML sans-serif patched");
    check(bigOut.length() > 200_000, "200KB+ XML output size preserved");
    check(elapsedMs < 10_000, "200KB+ XML patched in reasonable time: " + elapsedMs + "ms");
    System.out.println("  info: 200KB+ XML patched in " + elapsedMs + " ms");

    // ---- 9. Repository helpers: target selection, mounts list, chunked writer, RootRunner ----
    check(FontInspector.keptSupportedAxes("wght,ital", true, false).equals("wght"), "kept axes wght only");
    check(FontInspector.keptSupportedAxes("ital, wght", true, false).equals("wght"), "kept axes order/space");
    check(FontInspector.keptSupportedAxes("wght,wght,ital", true, true).equals("wght,ital"), "kept axes de-duplicated");
    check(FontInspector.keptSupportedAxes("ital", false, true).equals("ital"), "kept axes ital only");
    check(FontInspector.keptSupportedAxes("wght,ital,wdth", true, true).equals("wght,ital"), "kept axes drops unknown token");
    check(FontInspector.keptSupportedAxes("wght,ital", false, false).isEmpty(), "kept axes static empty");

    Set<String> allTargets =
        new LinkedHashSet<>(
            Arrays.asList(
                "/system/fonts/Roboto-Regular.ttf",
                "/system/fonts/RobotoStatic-Regular.ttf",
                "/system/fonts/SysSans-En-Regular.ttf",
                "/system/fonts/OplusOSUI-XThin.ttf",
                "/system/fonts/OPSans-En-Regular.ttf",
                "/system/fonts/SysFont-Regular.ttf"));
    check("SysSans-En-Regular.ttf".equals(FontRepository.pickXmlFontTarget(FontInspector.SCOPE_ALL, allTargets)), "ALL prefers SysSans");
    Set<String> noSysSans = new LinkedHashSet<>(allTargets);
    noSysSans.remove("/system/fonts/SysSans-En-Regular.ttf");
    check("Roboto-Regular.ttf".equals(FontRepository.pickXmlFontTarget(FontInspector.SCOPE_ALL, noSysSans)), "ALL falls back to Roboto");
    check("OplusOSUI-XThin.ttf".equals(FontRepository.pickXmlFontTarget(FontInspector.SCOPE_KOREAN, allTargets)), "KOREAN prefers OplusOSUI");
    Set<String> onlyOpsans = new LinkedHashSet<>(Arrays.asList("/system/fonts/OPSans-En-Regular.ttf"));
    check("OPSans-En-Regular.ttf".equals(FontRepository.pickXmlFontTarget(FontInspector.SCOPE_KOREAN, onlyOpsans)), "KOREAN falls back to a present target");
    check(FontRepository.pickXmlFontTarget(FontInspector.SCOPE_ALL, new LinkedHashSet<String>()) == null, "no present targets -> null");
    check(FontRepository.fontTargetsForScope(FontInspector.SCOPE_ALL, allTargets).size() == 5, "ALL mounts all present Latin targets");
    check(FontRepository.fontTargetsForScope(FontInspector.SCOPE_KOREAN, allTargets).equals(Arrays.asList("/system/fonts/OplusOSUI-XThin.ttf")), "KOREAN mounts OplusOSUI");
    check(FontRepository.fontTargetsForScope(FontInspector.SCOPE_KOREAN, onlyOpsans).equals(Arrays.asList("/system/fonts/OPSans-En-Regular.ttf")), "KOREAN fallback target present in mounts");
    check(FontRepository.fontTargetsForScope(FontInspector.SCOPE_LATIN, onlyOpsans).size() == 1, "LATIN mounts only present targets");
    check(FontRepository.fontTargetsForScope(FontInspector.SCOPE_ALL, new LinkedHashSet<String>()).isEmpty(), "empty present -> no targets");

    Set<String> parsedTargets =
        FontRepository.parseFontTargets(
            "@@had=yes\n@@font:/system/fonts/SysSans-En-Regular.ttf\n@@font:/system/fonts/OplusOSUI-XThin.ttf\n@@xml:fonts.xml\n@@end\n");
    check(parsedTargets.size() == 2 && parsedTargets.contains("/system/fonts/SysSans-En-Regular.ttf"), "parseFontTargets");
    check(FontRepository.parseFontTargets("@@font:/etc/passwd\n").isEmpty(), "parseFontTargets ignores non-font paths");
    check(FontRepository.parseFontTargets(null).isEmpty(), "parseFontTargets null");

    Map<String, String> xmlTargets = new LinkedHashMap<>();
    xmlTargets.put("fonts.xml", "/system/etc/fonts.xml");
    xmlTargets.put("font_fallback.xml", "/system/etc/font_fallback.xml");
    String listBody =
        FontRepository.buildMountsList(
            Arrays.asList("/system/fonts/SysSans-En-Regular.ttf"),
            Arrays.asList("fonts.xml", "font_fallback.xml"),
            FontRepository.STAGE_FONT_FILE,
            FontRepository.STAGE_XML_DIR,
            xmlTargets);
    check(
        listBody.equals(
            FontRepository.STAGE_FONT_FILE
                + "|/system/fonts/SysSans-En-Regular.ttf\n"
                + FontRepository.STAGE_XML_DIR
                + "/fonts.xml|/system/etc/fonts.xml\n"
                + FontRepository.STAGE_XML_DIR
                + "/font_fallback.xml|/system/etc/font_fallback.xml\n"),
        "buildMountsList stage sources");
    check(listBody.endsWith("\n"), "mounts list ends with newline (font.sh read loop)");

    File writeDir = new File("build/jvm-tests/writes");
    deleteRec(writeDir);
    writeDir.mkdirs();
    testChunkedWrite(writeDir, "small.txt", "hello\nworld\n");
    testChunkedWrite(writeDir, "no-newline.txt", "last line without newline");
    testChunkedWrite(writeDir, "quotes.txt", "line with 'single' \"double\" $HOME `id` \\ backslash\nsecond\n");
    StringBuilder hugeText = new StringBuilder();
    for (int i = 0; i < 4000; i++) {
      hugeText
          .append("  <font weight=\"400\" style=\"normal\" index=\"")
          .append(i % 7)
          .append("\">Pretendard 가나다라-Regular.ttf</font>\n");
    }
    testChunkedWrite(writeDir, "big-200k.xml", hugeText.toString());
    List<String> bigScripts = FontRepository.writeFileChunkScripts("/tmp/x", hugeText.toString());
    check(bigScripts.size() > 1, "200KB+ content split into multiple su scripts: " + bigScripts.size());
    for (String s : bigScripts) {
      check(s.getBytes(StandardCharsets.UTF_8).length < 120_000, "each su script stays below 120KB");
    }
    StringBuilder longLine = new StringBuilder();
    for (int i = 0; i < 8000; i++) longLine.append("가나다abc\"'");
    testChunkedWrite(writeDir, "long-line.txt", longLine.append('\n').toString());
    testChunkedWrite(writeDir, "empty.txt", "");
    check(runSh("printf '%s' " + RootRunner.q("a'b c")).stdout.equals("a'b c"), "RootRunner.q quoting");

    RootRunner rrLocal = new RootRunner();
    RootRunner.Result echoRes = rrLocal.sh("echo hello-out; echo err-out >&2", 5);
    check(echoRes.ok() && echoRes.stdout.trim().equals("hello-out") && echoRes.stderr.trim().equals("err-out"), "RootRunner captures stdout/stderr");
    RootRunner.Result exitRes = rrLocal.sh("exit 3", 5);
    check(!exitRes.ok() && exitRes.exitCode == 3 && exitRes.failureDetail().contains("exit code 3"), "RootRunner exit code");
    RootRunner.Result toRes = rrLocal.sh("exec sleep 5", 1);
    check(toRes.timedOut && !toRes.ok() && toRes.failureDetail().contains("시간 초과"), "RootRunner timeout");

    // ---- restore script: removes leftover staging artifacts, stays valid sh ----
    String restoreFull = FontRepository.restoreScript("#!/system/bin/sh\necho test-font-sh\n", true);
    String rmLine = null;
    for (String line : restoreFull.split("\n")) {
      if (line.startsWith("rm -rf ")) rmLine = line;
    }
    check(rmLine != null, "restore script has an rm -rf cleanup line");
    check(rmLine.contains(FontRepository.DIR + "/xml "), "restore removes saved xml dir");
    check(rmLine.contains(FontRepository.FONT_FILE), "restore removes saved font copy");
    check(rmLine.contains(FontRepository.LIST_FILE), "restore removes canonical mounts list");
    check(rmLine.contains(FontRepository.META_FILE), "restore removes meta file");
    check(rmLine.contains(FontRepository.STAGE_DIR + " "), "restore removes leftover stage/ slot");
    check(rmLine.contains(FontRepository.STAGE_LIST_FILE + " "), "restore removes staged mounts list");
    check(rmLine.contains(FontRepository.LIST_FILE + ".new "), "restore removes mounts.list.new");
    check(rmLine.contains(FontRepository.META_FILE + ".new "), "restore removes meta.new");
    check(rmLine.contains(FontRepository.STATUS_FILE + ".tmp"), "restore removes status.tmp");
    check(rmLine.contains(" " + FontRepository.DIR + "/prev ") && rmLine.contains(" " + FontRepository.DIR + "/prev.tmp"),
        "v1.3.0: restore(deleteSaved) also removes the DIR/prev rollback snapshot (up to 48 MB) and prev.tmp");
    check(rmLine.endsWith(" || exit 14"), "restore cleanup failure is reported as exit 14");
    check(restoreFull.indexOf("font.sh restore") < restoreFull.indexOf("rm -rf "), "restore unmounts before deleting saved files");
    String restoreKeep = FontRepository.restoreScript("#!/system/bin/sh\necho test-font-sh\n", false);
    check(!restoreKeep.contains("rm -rf "), "unmount-only restore deletes no files");
    for (String script : new String[] {restoreFull, restoreKeep}) {
      File sf = new File(writeDir, "restore-script.sh");
      write(sf, script.getBytes(StandardCharsets.UTF_8));
      RootRunner.Result syntax = runSh("sh -n " + RootRunner.q(sf.getAbsolutePath()));
      check(syntax.ok(), "generated restore script is valid sh: " + syntax.failureDetail());
    }
    String restoreNoStderr = FontRepository.restoreFailureMessage("1", "");
    check(restoreNoStderr.equals("이전 임시 마운트 해제 실패 (restore exit 1)"), "restore failure message without stderr: " + restoreNoStderr);
    String restoreWithStderr = FontRepository.restoreFailureMessage("1", "Could not unmount /system/etc/fonts.xml\n");
    check(restoreWithStderr.endsWith(": Could not unmount /system/etc/fonts.xml") && !restoreWithStderr.contains("@@"), "restore failure message carries font.sh stderr: " + restoreWithStderr);
    check(FontRepository.restoreFailureMessage("1", null).equals("이전 임시 마운트 해제 실패 (restore exit 1)"), "restore failure message tolerates null stderr");
    StringBuilder longErr = new StringBuilder();
    for (int i = 0; i < 60; i++) longErr.append("0123456789");
    check(FontRepository.restoreFailureMessage("2", longErr.toString()).length() <= 340, "restore failure message is bounded");

    // ---- staging cleanup: a failed pre-apply restore must not leave the 48MB stage copy behind ----
    String stageCleanup = FontRepository.stagingCleanupScript();
    check(
        stageCleanup.equals(
            "rm -rf " + FontRepository.STAGE_DIR + " || true\n"
                + "rm -f " + FontRepository.STAGE_LIST_FILE + " " + FontRepository.LIST_FILE + ".new "
                + FontRepository.META_FILE + ".new " + FontRepository.DIR + "/font.sh.new "
                + FontRepository.DIR + "/xml/*.tmp " + FontRepository.FONT_FILE + ".tmp "
                + FontRepository.LIST_FILE + ".tmp " + FontRepository.META_FILE + ".tmp || true\n"),
        "staging cleanup removes only the stage slot and half-written canonical files (plus .tmp rollback siblings)");
    check(!stageCleanup.contains(FontRepository.FONT_FILE + " "), "staging cleanup keeps the saved font copy");
    check(!stageCleanup.contains("rm -rf " + FontRepository.DIR + "/xml"), "staging cleanup keeps the saved xml dir");
    check(!stageCleanup.contains(FontRepository.META_FILE + " "), "staging cleanup keeps canonical meta");
    check(!stageCleanup.contains(FontRepository.LIST_FILE + " "), "staging cleanup keeps canonical mounts list");
    File scf = new File(writeDir, "staging-cleanup.sh");
    write(scf, stageCleanup.getBytes(StandardCharsets.UTF_8));
    RootRunner.Result scSyntax = runSh("sh -n " + RootRunner.q(scf.getAbsolutePath()));
    check(scSyntax.ok(), "staging cleanup script is valid sh: " + scSyntax.failureDetail());

    // ---- v1.2.9 FontMM lesson: mapped/script files are never truncated in place ----
    check(
        restoreFull.contains("cat > " + FontRepository.DIR + "/font.sh.new <<"),
        "v1.2.9: font.sh is written to a sibling .new file first");
    check(
        restoreFull.contains("mv -f " + FontRepository.DIR + "/font.sh.new " + FontRepository.DIR + "/font.sh\n"),
        "v1.2.9: font.sh.new is renamed over font.sh atomically");
    check(
        !restoreFull.contains("cat > " + FontRepository.DIR + "/font.sh <<"),
        "v1.2.9: font.sh is never truncated in place");
    String repoNoTruncate = read(new File("src/dev/warage/padfont/FontRepository.java"));
    check(
        !repoNoTruncate.contains("\"truncate ") && !repoNoTruncate.contains("truncate -s"),
        "v1.2.9: FontRepository generates no truncate command");
    check(
        !repoNoTruncate.contains("writeFileChunked(FONT_FILE")
            && !repoNoTruncate.contains("writeFileChunked(LIST_FILE,")
            && !repoNoTruncate.contains("writeFileChunked(META_FILE,")
            && !repoNoTruncate.contains("writeFileChunked(DIR + \"/xml"),
        "v1.2.9: no canonical mapped file is written in place by writeFileChunked");
    check(
        repoNoTruncate.contains("writeFileChunked(STAGE_XML_DIR + \"/\" + key")
            && repoNoTruncate.contains("writeFileChunked(STAGE_LIST_FILE")
            && repoNoTruncate.contains("writeFileChunked(META_FILE + \".new\"")
            && repoNoTruncate.contains("writeFileChunked(LIST_FILE + \".new\""),
        "v1.2.9: every canonical file write goes to stage/ or *.new (never a mounted custom.ttf/xml)");
    String fontShSrc = read(new File("assets/padfont/font.sh"));
    check(!fontShSrc.contains("truncate"), "v1.2.9: font.sh never calls truncate");
    check(
        fontShSrc.contains("tmp=\"$STATUS.tmp.$$\"") && fontShSrc.contains("mv -f \"$tmp\" \"$STATUS\"")
            && !fontShSrc.contains("> \"$STATUS.tmp\""),
        "v1.3.2: font.sh writes status to a per-PID .tmp.$$ then renames (concurrent boot hook + app safe)");
    check(fontShSrc.contains("if printf '%s\\n' \"$1\" > \"$tmp\" 2>/dev/null && mv -f \"$tmp\" \"$STATUS\" 2>/dev/null; then")
            && fontShSrc.contains("rm -f \"$tmp\" 2>/dev/null || true"),
        "v1.3.2: a failed status write/rename removes only this PID's temp file and never aborts the caller");
    check(
        fontShSrc.contains("hook_tmp=\"$POST_FS.new.$$\"")
            && fontShSrc.contains("cat > \"$hook_tmp\"") && fontShSrc.contains("mv -f \"$hook_tmp\" \"$POST_FS\""),
        "v1.2.9/v1.3.4: font.sh writes the boot hook to a per-PID temp then renames");
    check(
        fontShSrc.contains("|| { rm -f \"$hook_tmp\"; return 1; }")
            && fontShSrc.contains("mv -f \"$hook_tmp\" \"$POST_FS\" || { rm -f \"$hook_tmp\"; return 1; }"),
        "v1.3.1/v1.3.4 audit: a failed boot-hook write/chmod/rename removes the temp and keeps the old hook");
    // v1.3.1 audit: writeHereDoc no longer falls through to `mv` after a failed/partial cat.
    check(
        restoreFull.contains("if [ $? -ne 0 ]; then rm -f " + FontRepository.DIR + "/font.sh.new; echo 'write failed: ")
            && restoreFull.contains("chmod 700 " + FontRepository.DIR + "/font.sh.new 2>/dev/null\nif [ $? -ne 0 ]; then rm -f ")
            && restoreFull.contains("mv -f " + FontRepository.DIR + "/font.sh.new " + FontRepository.DIR + "/font.sh\nif [ $? -ne 0 ]; then rm -f "),
        "v1.3.1 audit: every font.sh write step (cat / chmod / mv) is checked, so a failed write never replaces the working script");
    // Execute the guarded heredoc pattern against a full disk simulation is shell-specific; instead
    // verify a failed `cat` target directory keeps the old script and removes the .new file.
    File hereDir = new File(writeDir, "heredoc-guard");
    hereDir.mkdirs();
    File oldScript = new File(hereDir, "font.sh");
    write(oldScript, "OLD-SCRIPT\n".getBytes(StandardCharsets.UTF_8));
    File notADir = new File(hereDir, "blocker");
    write(notADir, "x".getBytes(StandardCharsets.UTF_8));
    File guarded = new File(writeDir, "heredoc-guard.sh");
    String guardScript =
        "cat > "
            + RootRunner.q(new File(notADir, "font.sh.new").getAbsolutePath())
            + " <<'PADFONT_EOF_g'\nbody\nPADFONT_EOF_g\n"
            + "if [ $? -ne 0 ]; then rm -f "
            + RootRunner.q(new File(notADir, "font.sh.new").getAbsolutePath())
            + "; echo 'write failed' >&2; exit 12; fi\n"
            + "mv -f "
            + RootRunner.q(new File(notADir, "font.sh.new").getAbsolutePath())
            + " "
            + RootRunner.q(oldScript.getAbsolutePath())
            + "\nif [ $? -ne 0 ]; then rm -f "
            + RootRunner.q(new File(notADir, "font.sh.new").getAbsolutePath())
            + "; exit 12; fi\n";
    write(guarded, guardScript.getBytes(StandardCharsets.UTF_8));
    RootRunner.Result guardRun = runSh("sh " + RootRunner.q(guarded.getAbsolutePath()));
    check(!guardRun.ok() && guardRun.exitCode == 12 && "OLD-SCRIPT\n".equals(read(oldScript)),
        "v1.3.1 audit: a failed heredoc write exits 12 and leaves the old font.sh script untouched");

    // ---- 10. Family name (name table, nameID 1) ----
    check(lat.familyName.isEmpty(), "missing name table -> empty family name");
    File namedWin = new File(tmp, "named-win.ttf");
    writeSfnt(
        namedWin,
        0x00010000,
        tables(
            "cmap", cmapFormat4(new int[][] {{0x0020, 0x007E, 1 - 0x0020}}),
            "name", nameTable(new int[][] {{3, 1, 0x0409, 1}}, new String[] {"Pretendard"})));
    FontInspector.Info named = FontInspector.inspect(namedWin);
    check("Pretendard".equals(named.familyName), "family from Windows English record: '" + named.familyName + "'");

    File namedBoth = new File(tmp, "named-both.ttf");
    writeSfnt(
        namedBoth,
        0x00010000,
        tables(
            "cmap", cmapFormat4(new int[][] {{0x0020, 0x007E, 1 - 0x0020}}),
            "name",
            nameTable(
                new int[][] {{3, 1, 0x0412, 1}, {3, 1, 0x0409, 1}},
                new String[] {"프리텐다드", "Pretendard"})));
    check("Pretendard".equals(FontInspector.inspect(namedBoth).familyName), "English record preferred over Korean");

    File macOnly = new File(tmp, "named-mac.ttf");
    writeSfnt(
        macOnly,
        0x00010000,
        tables(
            "cmap", cmapFormat4(new int[][] {{0x0020, 0x007E, 1 - 0x0020}}),
            "name", nameTable(new int[][] {{1, 0, 0, 1}}, new String[] {"Helvetica"})));
    check("Helvetica".equals(FontInspector.inspect(macOnly).familyName), "Mac Roman fallback record");

    File familyDirty = new File(tmp, "named-dirty.ttf");
    writeSfnt(
        familyDirty,
        0x00010000,
        tables(
            "cmap", cmapFormat4(new int[][] {{0x0020, 0x007E, 1 - 0x0020}}),
            "name", nameTable(new int[][] {{3, 1, 0x0409, 1}}, new String[] {"  My\nFont\t  Bold  "})));
    check("My Font Bold".equals(FontInspector.inspect(familyDirty).familyName), "family whitespace/control collapsed");

    File subfamilyOnly = new File(tmp, "named-subfamily.ttf");
    writeSfnt(
        subfamilyOnly,
        0x00010000,
        tables(
            "cmap", cmapFormat4(new int[][] {{0x0020, 0x007E, 1 - 0x0020}}),
            "name", nameTable(new int[][] {{3, 1, 0x0409, 2}}, new String[] {"Regular"})));
    check(FontInspector.inspect(subfamilyOnly).familyName.isEmpty(), "nameID 2 (subfamily) is not a family name");

    check(FontInspector.sanitizeFamilyName(repeat("A", 200)).length() <= 64, "family name length capped");
    check(FontInspector.sanitizeFamilyName(null).isEmpty(), "sanitizeFamilyName null");
    check(FontInspector.parseFamilyName(null, 0, 0, 0).isEmpty(), "parseFamilyName tolerates missing table");

    // ---- 11. Readiness checklist model ----
    Readiness.Summary sumNull = Readiness.overall(null, true);
    check(sumNull.level == Readiness.Level.UNKNOWN && "확인 중…".equals(sumNull.badge), "overall(null) -> 확인 중…");
    check("확인 중…".equals(Readiness.evaluate(Readiness.ITEM_ROOT, null, false).pill), "root unknown before first read");
    Readiness.Check checking = Readiness.evaluate(Readiness.ITEM_ROOT, new FontRepository.Status(), true);
    check(checking.level == Readiness.Level.CHECKING && "확인 중…".equals(checking.pill), "checking row shows 확인 중…");
    check("다시 확인하는 중…".equals(checking.detail), "checking row detail");

    FontRepository.Status noRoot = new FontRepository.Status();
    noRoot.rootError = "su 권한이 거부되었거나 임시 루팅이 꺼져 있어요. Shark-en으로 임시 루팅 후 KernelSU에서 PadFont를 허용하세요.";
    Readiness.Check rootFail = Readiness.evaluate(Readiness.ITEM_ROOT, noRoot, false);
    check(rootFail.level == Readiness.Level.FAIL && "권한 필요".equals(rootFail.pill), "root fail pill");
    check(rootFail.detail.contains("Shark-en"), "root fail detail mentions Shark-en");
    Readiness.Summary sumFail = Readiness.overall(noRoot, false);
    check(!sumFail.ready && "0/4 · 조치 필요".equals(sumFail.badge), "overall no-root badge: " + sumFail.badge);
    check(sumFail.detail.contains("임시 루팅"), "overall no-root detail: " + sumFail.detail);
    Readiness.Callout rootCo = Readiness.callout(Readiness.ITEM_ROOT, noRoot);
    check("임시 루팅이 필요해요".equals(rootCo.title) && rootCo.level == Readiness.Level.FAIL, "root callout title");
    check(rootCo.text.contains("KernelSU"), "root callout guidance mentions KernelSU");
    check("확인 불가".equals(Readiness.evaluate(Readiness.ITEM_STORAGE, noRoot, false).pill), "storage unverifiable without root");
    check(Readiness.callout(Readiness.ITEM_STORAGE, noRoot).text.contains("Shark-en"), "storage callout without root guides Shark-en");
    Readiness.Callout rootFallback = Readiness.callout(Readiness.ITEM_ROOT, new FontRepository.Status());
    check(rootFallback.text.contains("Shark-en"), "root callout fallback when rootError empty");

    FontRepository.Status rootOnly = new FontRepository.Status();
    rootOnly.rootOk = true;
    check(Readiness.evaluate(Readiness.ITEM_STORAGE, rootOnly, false).detail.contains("눌러"), "storage unknown tells to tap");
    check(!Readiness.overall(rootOnly, false).ready, "not ready before storage probe");
    check(Readiness.overall(rootOnly, false).detail.contains("마운트 · 폴더 쓰기"), "overall asks to check storage");

    FontRepository.Status readyBase = readyBase();
    Readiness.Check storageOk = Readiness.evaluate(Readiness.ITEM_STORAGE, readyBase, false);
    check(storageOk.level == Readiness.Level.OK && "가능".equals(storageOk.pill), "storage OK pill");
    Readiness.Check fontStock = Readiness.evaluate(Readiness.ITEM_FONT, readyBase, false);
    check(fontStock.level == Readiness.Level.NEUTRAL && "순정".equals(fontStock.pill), "stock font neutral");
    Readiness.Check seOk = Readiness.evaluate(Readiness.ITEM_SELINUX, readyBase, false);
    check(seOk.level == Readiness.Level.OK && "Enforcing".equals(seOk.pill), "selinux Enforcing OK");
    Readiness.Summary sumReady = Readiness.overall(readyBase, false);
    check(sumReady.ready && "3/4 준비됨".equals(sumReady.badge), "ready badge N/M 준비됨: " + sumReady.badge);
    check(sumReady.detail.contains("폰트를 골라 적용"), "ready detail: " + sumReady.detail);
    Readiness.Summary sumLoadingData = Readiness.overall(readyBase, true);
    check("3/4 준비됨".equals(sumLoadingData.badge) && sumLoadingData.detail.contains("다시 확인하는 중"), "loading keeps previous badge with loading detail");

    FontRepository.Status applied = readyBase();
    applied.mountedCount = 3;
    applied.mountedTargets = Arrays.asList("a", "b", "c");
    applied.hasSavedFont = true;
    applied.savedName = "Pretendard.ttf";
    applied.savedScope = FontInspector.SCOPE_ALL;
    Readiness.Check fontApplied = Readiness.evaluate(Readiness.ITEM_FONT, applied, false);
    check(fontApplied.level == Readiness.Level.OK && "적용 중".equals(fontApplied.pill), "mounted+saved pill");
    check(fontApplied.detail.contains("3개 마운트") && fontApplied.detail.contains("Pretendard.ttf"), "font detail: " + fontApplied.detail);
    check("4/4 준비됨".equals(Readiness.overall(applied, false).badge), "all four passed -> 4/4 준비됨");
    check(Readiness.callout(Readiness.ITEM_FONT, applied).title.contains("정상"), "mounted+saved callout");

    FontRepository.Status noBackup = readyBase();
    noBackup.mountedCount = 2;
    Readiness.Check noBackupCheck = Readiness.evaluate(Readiness.ITEM_FONT, noBackup, false);
    check(noBackupCheck.level == Readiness.Level.WARN && "백업 없음".equals(noBackupCheck.pill), "mounted without backup warns");
    check(Readiness.callout(Readiness.ITEM_FONT, noBackup).title.contains("백업"), "no-backup callout");

    FontRepository.Status unmounted = readyBase();
    unmounted.hasSavedFont = true;
    unmounted.savedName = "Pretendard.ttf";
    Readiness.Check reapply = Readiness.evaluate(Readiness.ITEM_FONT, unmounted, false);
    check(reapply.level == Readiness.Level.WARN && "재적용 필요".equals(reapply.pill), "saved-not-mounted pill");
    check(Readiness.callout(Readiness.ITEM_FONT, unmounted).text.contains("재적용"), "saved-not-mounted callout suggests reapply");
    check(Readiness.callout(Readiness.ITEM_FONT, readyBase()).title.contains("아직 적용한 폰트가 없어요"), "stock font callout");

    FontRepository.Status noNs = readyBase();
    noNs.nsenterOk = false;
    Readiness.Check noNsCheck = Readiness.evaluate(Readiness.ITEM_STORAGE, noNs, false);
    check(noNsCheck.level == Readiness.Level.FAIL && "nsenter 없음".equals(noNsCheck.pill), "missing nsenter pill");
    check("nsenter를 찾지 못했어요".equals(Readiness.callout(Readiness.ITEM_STORAGE, noNs).title), "nsenter callout title");
    check(!Readiness.overall(noNs, false).ready && Readiness.overall(noNs, false).detail.contains("nsenter"), "missing nsenter not ready");

    FontRepository.Status unwritable = readyBase();
    unwritable.storageWritable = false;
    Readiness.Check roCheck = Readiness.evaluate(Readiness.ITEM_STORAGE, unwritable, false);
    check(roCheck.level == Readiness.Level.FAIL && "쓰기 불가".equals(roCheck.pill), "unwritable storage pill");
    check(Readiness.callout(Readiness.ITEM_STORAGE, unwritable).text.contains("/data/adb/padfont"), "unwritable storage guidance");
    check(!Readiness.overall(unwritable, false).ready, "unwritable storage not ready");
    check(Readiness.overall(unwritable, false).badge.endsWith("조치 필요"), "unwritable storage badge");

    FontRepository.Status permissive = readyBase();
    permissive.selinux = "Permissive";
    check(Readiness.evaluate(Readiness.ITEM_SELINUX, permissive, false).level == Readiness.Level.WARN, "Permissive warns");
    check(Readiness.callout(Readiness.ITEM_SELINUX, permissive).title.contains("Permissive"), "Permissive callout");
    permissive.selinux = "Disabled";
    check("Disabled".equals(Readiness.evaluate(Readiness.ITEM_SELINUX, permissive, false).pill), "Disabled pill");
    permissive.selinux = "";
    Readiness.Check seUnk = Readiness.evaluate(Readiness.ITEM_SELINUX, permissive, false);
    check(seUnk.level == Readiness.Level.UNKNOWN && "확인 불가".equals(seUnk.pill), "unknown selinux pill");
    check(Readiness.callout(Readiness.ITEM_SELINUX, permissive).text.contains("getenforce"), "unknown selinux callout");

    Readiness.Callout rootOkCo = Readiness.callout(Readiness.ITEM_ROOT, readyBase());
    check(rootOkCo.level == Readiness.Level.OK && rootOkCo.text.contains("uid 0"), "root OK callout");
    check(Readiness.callout(Readiness.ITEM_STORAGE, noRoot).level == Readiness.Level.WARN, "storage callout without root is a warning");
    check(Readiness.callout(Readiness.ITEM_FONT, noRoot).title.contains("확인 불가"), "font callout without root");

    check(Readiness.validItem(Readiness.ITEM_ROOT) && !Readiness.validItem("bogus") && !Readiness.validItem(null), "validItem");
    check(
        "임시 루팅 (su)".equals(Readiness.label(Readiness.ITEM_ROOT))
            && "마운트 · 폴더 쓰기".equals(Readiness.label(Readiness.ITEM_STORAGE))
            && "적용 폰트 · 백업".equals(Readiness.label(Readiness.ITEM_FONT))
            && "SELinux".equals(Readiness.label(Readiness.ITEM_SELINUX)),
        "item labels");
    check(Readiness.callout("bogus", readyBase()) == null, "unknown item callout null");

    // ---- 11b. v1.2.5: recovery rows (pre-apply backup / post-apply verify / boot hook) ----
    check(Readiness.validRecovery(Readiness.RECOVERY_BACKUP)
            && Readiness.validRecovery(Readiness.RECOVERY_RESTORE)
            && Readiness.validRecovery(Readiness.RECOVERY_HOOK)
            && Readiness.validRecovery(Readiness.RECOVERY_LAST)
            && !Readiness.validRecovery("bogus")
            && !Readiness.validRecovery(null),
        "validRecovery (v1.2.6 adds the last apply/restore time row)");
    check(Readiness.RECOVERY_ITEMS.length == 4
            && Readiness.RECOVERY_LAST.equals(Readiness.RECOVERY_ITEMS[3]),
        "v1.2.6: fourth recovery row is the last apply/restore time");
    check("적용 전 백업".equals(Readiness.recoveryLabel(Readiness.RECOVERY_BACKUP))
            && "적용 후 복구 확인".equals(Readiness.recoveryLabel(Readiness.RECOVERY_RESTORE))
            && "재부팅 후 재적용".equals(Readiness.recoveryLabel(Readiness.RECOVERY_HOOK))
            && "마지막 적용·복구 시각".equals(Readiness.recoveryLabel(Readiness.RECOVERY_LAST)),
        "recovery labels");
    Readiness.Check recNull = Readiness.recovery(Readiness.RECOVERY_BACKUP, null);
    check(recNull.level == Readiness.Level.UNKNOWN && "확인 중…".equals(recNull.pill),
        "recovery null -> checking");
    Readiness.Check recNoRoot = Readiness.recovery(Readiness.RECOVERY_RESTORE, noRoot);
    check(recNoRoot.level == Readiness.Level.UNKNOWN && "확인 불가".equals(recNoRoot.pill),
        "recovery without root stays unverified");
    Readiness.Check backupNone = Readiness.recovery(Readiness.RECOVERY_BACKUP, readyBase());
    check(backupNone.level == Readiness.Level.NEUTRAL && "없음".equals(backupNone.pill)
            && backupNone.detail.contains("순정 파일"),
        "stock backup none");
    Readiness.Check backupSaved = Readiness.recovery(Readiness.RECOVERY_BACKUP, applied);
    check(backupSaved.level == Readiness.Level.OK && "저장됨".equals(backupSaved.pill)
            && backupSaved.detail.contains("Pretendard.ttf"),
        "saved backup present");
    Readiness.Check restoreUnknown = Readiness.recovery(Readiness.RECOVERY_RESTORE, readyBase());
    check(restoreUnknown.level == Readiness.Level.UNKNOWN && "확인 필요".equals(restoreUnknown.pill),
        "no record -> unverified");
    FontRepository.Status activeOk = applied.copy();
    activeOk.lastStatus = "active 3";
    Readiness.Check restoreOk = Readiness.recovery(Readiness.RECOVERY_RESTORE, activeOk);
    check(restoreOk.level == Readiness.Level.OK && "적용 확인".equals(restoreOk.pill)
            && restoreOk.detail.contains("3"),
        "active record matches live mounts");
    FontRepository.Status activeMismatch = applied.copy();
    activeMismatch.lastStatus = "active 9";
    Readiness.Check restoreMismatch = Readiness.recovery(Readiness.RECOVERY_RESTORE, activeMismatch);
    check(restoreMismatch.level == Readiness.Level.WARN && "확인 필요".equals(restoreMismatch.pill),
        "record count mismatch warns");
    FontRepository.Status restoreErr = applied.copy();
    restoreErr.lastStatus = "error: bind mount failed for /system/etc/fonts.xml";
    Readiness.Check restoreErrCheck = Readiness.recovery(Readiness.RECOVERY_RESTORE, restoreErr);
    check(restoreErrCheck.level == Readiness.Level.FAIL && "복구 오류".equals(restoreErrCheck.pill)
            && restoreErrCheck.detail.contains("bind mount failed"),
        "error record -> fail");
    FontRepository.Status offStatus = readyBase();
    offStatus.lastStatus = "off";
    Readiness.Check restoreOff = Readiness.recovery(Readiness.RECOVERY_RESTORE, offStatus);
    check(restoreOff.level == Readiness.Level.NEUTRAL && "순정 복구됨".equals(restoreOff.pill),
        "off record -> stock restored");
    FontRepository.Status hookOk = applied.copy();
    hookOk.bootHook = true;
    hookOk.hookHeaderOk = true;
    hookOk.hookExec = true;
    Readiness.Check hookOn = Readiness.recovery(Readiness.RECOVERY_HOOK, hookOk);
    check(hookOn.level == Readiness.Level.OK && "훅 있음".equals(hookOn.pill)
            && hookOn.detail.contains("헤더"),
        "hook + saved + header + exec -> OK");
    // v1.2.6: a hook that exists but lost its PadFont header or its execute permission is
    // flagged for repair instead of being reported as a healthy hook.
    FontRepository.Status hookNoHeader = hookOk.copy();
    hookNoHeader.hookHeaderOk = false;
    Readiness.Check hookNoHeaderCheck = Readiness.recovery(Readiness.RECOVERY_HOOK, hookNoHeader);
    check(hookNoHeaderCheck.level == Readiness.Level.WARN
            && "훅 점검 필요".equals(hookNoHeaderCheck.pill)
            && hookNoHeaderCheck.detail.contains("헤더"),
        "hook without PadFont header -> WARN");
    FontRepository.Status hookNoExec = hookOk.copy();
    hookNoExec.hookExec = false;
    Readiness.Check hookNoExecCheck = Readiness.recovery(Readiness.RECOVERY_HOOK, hookNoExec);
    check(hookNoExecCheck.level == Readiness.Level.WARN
            && "훅 점검 필요".equals(hookNoExecCheck.pill)
            && hookNoExecCheck.detail.contains("chmod 755"),
        "hook without execute permission -> WARN");
    Readiness.Check hookMissing = Readiness.recovery(Readiness.RECOVERY_HOOK, applied);
    check(hookMissing.level == Readiness.Level.WARN && "훅 없음".equals(hookMissing.pill),
        "saved without hook warns");
    FontRepository.Status hookOrphanBase = readyBase();
    hookOrphanBase.bootHook = true;
    hookOrphanBase.hookHeaderOk = true;
    hookOrphanBase.hookExec = true;
    Readiness.Check hookOrphan = Readiness.recovery(Readiness.RECOVERY_HOOK, hookOrphanBase);
    check(hookOrphan.level == Readiness.Level.WARN && "정리 필요".equals(hookOrphan.pill),
        "hook without saved warns orphan");
    Readiness.Check hookNone = Readiness.recovery(Readiness.RECOVERY_HOOK, readyBase());
    check(hookNone.level == Readiness.Level.NEUTRAL && hookNone.detail.contains("순정"),
        "stock without hook");
    // v1.2.6: last apply/restore time row from the status file mtime.
    Readiness.Check lastNone = Readiness.recovery(Readiness.RECOVERY_LAST, readyBase());
    check(lastNone.level == Readiness.Level.NEUTRAL && "기록 없음".equals(lastNone.pill),
        "last action: no record");
    FontRepository.Status lastApplied = applied.copy();
    lastApplied.lastStatus = "active 3";
    lastApplied.lastStatusTimeMs = 1_800_000_000_000L; // 2027-01-15 16:00 UTC
    Readiness.Check lastApplyCheck = Readiness.recovery(Readiness.RECOVERY_LAST, lastApplied);
    check(lastApplyCheck.level == Readiness.Level.OK && "적용 기록 있음".equals(lastApplyCheck.pill)
            && lastApplyCheck.detail.contains("3")
            && lastApplyCheck.detail.matches(".*\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}.*"),
        "last action: apply time + mount count");
    FontRepository.Status lastOff = readyBase();
    lastOff.lastStatus = "off";
    lastOff.lastStatusTimeMs = 1_800_000_000_000L;
    Readiness.Check lastRestoreCheck = Readiness.recovery(Readiness.RECOVERY_LAST, lastOff);
    check(lastRestoreCheck.level == Readiness.Level.NEUTRAL
            && "순정 복구 기록".equals(lastRestoreCheck.pill),
        "last action: restore time");
    FontRepository.Status lastErr = readyBase();
    lastErr.lastStatus = "error: bind mount failed";
    lastErr.lastStatusTimeMs = 1_800_000_000_000L;
    Readiness.Check lastErrCheck = Readiness.recovery(Readiness.RECOVERY_LAST, lastErr);
    check(lastErrCheck.level == Readiness.Level.FAIL && "오류 기록".equals(lastErrCheck.pill)
            && lastErrCheck.detail.contains("bind mount failed"),
        "last action: error record");
    FontRepository.Status lastNoTime = readyBase();
    lastNoTime.lastStatus = "active 1";
    Readiness.Check lastNoTimeCheck = Readiness.recovery(Readiness.RECOVERY_LAST, lastNoTime);
    check(lastNoTimeCheck.level == Readiness.Level.UNKNOWN && lastNoTimeCheck.detail.contains("시각"),
        "last action: record without readable time");
    check(Readiness.formatTime(0L).isEmpty() && Readiness.formatTime(-5L).isEmpty(),
        "formatTime ignores non-positive timestamps");
    Readiness.Check recBogus = Readiness.recovery("bogus", readyBase());
    check(recBogus.level == Readiness.Level.UNKNOWN && "확인 불가".equals(recBogus.pill),
        "unknown recovery item");

    // ---- 12. Per-item probe scripts + parsing ----
    check("Enforcing".equals(FontRepository.parseSelinux("Enforcing\n")), "parseSelinux Enforcing");
    check("Permissive".equals(FontRepository.parseSelinux(" permissive \r\n")), "parseSelinux Permissive");
    check("Disabled".equals(FontRepository.parseSelinux("Disabled")), "parseSelinux Disabled");
    check(FontRepository.parseSelinux("unknown").isEmpty() && FontRepository.parseSelinux(null).isEmpty(), "parseSelinux unknown");
    String sScript = FontRepository.statusScript();
    for (String marker : new String[] {"@@uid", "@@nsenter", "@@storage", "@@selinux", "@@mounts", "@@saved", "@@meta", "@@status", "@@hook", "@@hookheader", "@@hookexec", "@@statustime", "@@latin", "@@xml", "@@end"}) {
      check(sScript.contains(marker), "statusScript has " + marker);
    }
    check(sScript.contains("getenforce") && sScript.contains(".padfont_probe") && sScript.contains("/data/adb/padfont"), "statusScript probes selinux + folder write");
    check(sScript.contains("# PadFont: system font") && sScript.contains("head -n 3 ") && sScript.contains("[ -x " + FontRepository.HOOK_FILE + " ]"),
        "v1.2.6: hook probe verifies the PadFont header and execute permission");
    check(sScript.contains("stat -c %Y " + FontRepository.STATUS_FILE),
        "v1.2.6: status mtime is read as the last apply/restore time");
    String rootScript = FontRepository.probeScript(Readiness.ITEM_ROOT);
    check(rootScript != null && rootScript.contains("@@uid") && !rootScript.contains("@@mounts"), "root probe only checks uid");
    String storageScript = FontRepository.probeScript(Readiness.ITEM_STORAGE);
    check(storageScript != null && storageScript.contains("@@nsenter") && storageScript.contains("@@storage") && !storageScript.contains("@@mounts"), "storage probe checks nsenter + write");
    String fontScript = FontRepository.probeScript(Readiness.ITEM_FONT);
    check(fontScript != null && fontScript.contains("@@mounts") && fontScript.contains("@@saved") && fontScript.contains("@@meta") && fontScript.contains("@@status") && fontScript.contains("@@hook") && !fontScript.contains("@@storage"), "font probe checks mounts + saved + status + hook");
    check(FontRepository.probeScript(Readiness.ITEM_SELINUX) == null, "selinux uses plain sh, no su probe script");
    check(FontRepository.probeScript("bogus") == null, "unknown probe script null");
    for (String sc : new String[] {sScript, rootScript, storageScript, fontScript}) {
      File f = new File(writeDir, "probe.sh");
      write(f, sc.getBytes(StandardCharsets.UTF_8));
      RootRunner.Result syn = runSh("sh -n " + RootRunner.q(f.getAbsolutePath()));
      check(syn.ok(), "generated status/probe script is valid sh: " + syn.failureDetail());
    }

    RootRunner.Result notLaunched = new RootRunner.Result(false, "su not found", -1, false, "", "");
    FontRepository.Status deniedLaunch = FontRepository.applyProbe(Readiness.ITEM_ROOT, notLaunched, null);
    check(!deniedLaunch.rootOk && deniedLaunch.rootError.contains("Shark-en") && deniedLaunch.rootError.contains("su 명령을 실행할 수 없어요"), "root probe launched=false -> Shark-en guidance");
    RootRunner.Result timedOutRes = new RootRunner.Result(true, null, -1, true, "", "");
    FontRepository.Status timedOut = FontRepository.applyProbe(Readiness.ITEM_STORAGE, timedOutRes, readyBase());
    check(!timedOut.rootOk && timedOut.rootError.contains("초과") && timedOut.rootError.contains("KernelSU"), "storage probe timeout -> KernelSU guidance");
    check(!timedOut.storageKnown && !timedOut.storageWritable, "timeout keeps storage unverified");
    RootRunner.Result deniedRes = new RootRunner.Result(true, null, 1, false, "@@uid\nnone\n@@end\n", "");
    FontRepository.Status deniedUid = FontRepository.applyProbe(Readiness.ITEM_ROOT, deniedRes, readyBase());
    check(!deniedUid.rootOk && deniedUid.rootError.contains("거부"), "uid != 0 -> denied guidance");
    RootRunner.Result exitFailRes = new RootRunner.Result(true, null, 2, false, "@@uid\n0\n@@end\n", "");
    FontRepository.Status exitFail = FontRepository.applyProbe(Readiness.ITEM_ROOT, exitFailRes, readyBase());
    check(!exitFail.rootOk, "non-zero exit code is not root ok");

    RootRunner.Result rootOkRes = new RootRunner.Result(true, null, 0, false, "@@uid\n0\n@@end\n", "");
    FontRepository.Status afterRoot = FontRepository.applyProbe(Readiness.ITEM_ROOT, rootOkRes, null);
    check(afterRoot.rootOk && afterRoot.rootError.isEmpty(), "root probe success");
    RootRunner.Result storageRes = new RootRunner.Result(true, null, 0, false, "@@uid\n0\n@@nsenter\nyes\n@@storage\nyes\n@@end\n", "");
    FontRepository.Status afterStorage = FontRepository.applyProbe(Readiness.ITEM_STORAGE, storageRes, afterRoot);
    check(afterStorage.rootOk && afterStorage.nsenterOk && afterStorage.storageWritable && afterStorage.storageKnown, "storage probe yes");
    RootRunner.Result storageNo = new RootRunner.Result(true, null, 0, false, "@@uid\n0\n@@nsenter\nno\n@@storage\nno\n@@end\n", "");
    FontRepository.Status afterStorageNo = FontRepository.applyProbe(Readiness.ITEM_STORAGE, storageNo, afterRoot);
    check(afterStorageNo.storageKnown && !afterStorageNo.nsenterOk && !afterStorageNo.storageWritable, "storage probe no");
    check(!afterRoot.storageKnown, "storage probe does not mutate input snapshot");

    String fontOut = "@@uid\n0\n@@mounts\n/system/fonts/Roboto-Regular.ttf\n/system/fonts/SysSans-En-Regular.ttf\n@@saved\nyes\n@@meta\nname=Pretendard.ttf\nscope=korean\nsummary=TTF · 정적\n@@status\nerror:boom\n@@end\n";
    RootRunner.Result fontRes = new RootRunner.Result(true, null, 0, false, fontOut, "");
    FontRepository.Status afterFont = FontRepository.applyProbe(Readiness.ITEM_FONT, fontRes, afterStorage);
    check(afterFont.mountedCount == 2 && afterFont.mountedTargets.size() == 2, "font probe reads mounts");
    check(afterFont.hasSavedFont && "Pretendard.ttf".equals(afterFont.savedName) && FontInspector.SCOPE_KOREAN.equals(afterFont.savedScope), "font probe reads saved meta");
    check("TTF · 정적".equals(afterFont.savedSummary) && afterFont.lastStatusError(), "font probe reads summary/status");
    check(!afterFont.bootHook, "font probe without @@hook section defaults bootHook=false");
    RootRunner.Result fontHookRes =
        new RootRunner.Result(
            true, null, 0, false,
            "@@uid\n0\n@@mounts\n/system/fonts/Roboto-Regular.ttf\n@@saved\nyes\n@@meta\nname=A.ttf\n@@status\nactive 1\n@@hook\nyes\n@@end\n",
            "");
    FontRepository.Status hookProbe =
        FontRepository.applyProbe(Readiness.ITEM_FONT, fontHookRes, afterStorage);
    check(hookProbe.bootHook && hookProbe.hasSavedFont && "active 1".equals(hookProbe.lastStatus),
        "font probe reads @@hook yes and the active status record");
    check(!hookProbe.hookHeaderOk && !hookProbe.hookExec && hookProbe.lastStatusTimeMs == 0L
            && hookProbe.latinPresent.isEmpty() && hookProbe.xmlPresent.isEmpty(),
        "v1.2.6: missing hook header/exec/time/latin/xml sections default safely");
    RootRunner.Result fontV126Res =
        new RootRunner.Result(
            true, null, 0, false,
            "@@uid\n0\n@@mounts\n/system/fonts/OPSans-En-Regular.ttf\n@@saved\nyes\n@@meta\nname=A.ttf\n@@status\nactive 1\n@@hook\nyes\n@@hookheader\nyes\n@@hookexec\nyes\n@@statustime\n1800000000\n@@latin\n/system/fonts/Roboto-Regular.ttf\n/system/fonts/OPSans-En-Regular.ttf\n/system/fonts/Evil.sh\n@@xml\n/system/etc/font_fallback.xml\n/system/etc/fonts.xml\n@@end\n",
            "");
    FontRepository.Status v126Probe =
        FontRepository.applyProbe(Readiness.ITEM_FONT, fontV126Res, afterStorage);
    check(v126Probe.bootHook && v126Probe.hookHeaderOk && v126Probe.hookExec,
        "v1.2.6: font probe reads hook header + exec flags");
    check(v126Probe.lastStatusTimeMs == 1_800_000_000_000L,
        "v1.2.6: statustime epoch seconds become epoch ms");
    check(v126Probe.latinPresent.size() == 2
            && v126Probe.latinPresent.contains("/system/fonts/OPSans-En-Regular.ttf")
            && !v126Probe.latinPresent.contains("/system/fonts/Evil.sh"),
        "v1.2.6: latin target list keeps only known font paths (ignores echoed noise)");
    check(v126Probe.xmlPresent.size() == 2
            && "/system/etc/font_fallback.xml".equals(v126Probe.xmlPresent.get(0)),
        "v1.2.6: xml target list lists font_fallback.xml first");
    check(FontRepository.parseEpochSecondsMs("none") == 0L
            && FontRepository.parseEpochSecondsMs("abc") == 0L
            && FontRepository.parseEpochSecondsMs("-5") == 0L
            && FontRepository.parseEpochSecondsMs("99999999999") == 0L
            && FontRepository.parseEpochSecondsMs(" 1800000000 ") == 1_800_000_000_000L,
        "v1.2.6: parseEpochSecondsMs accepts only plausible epoch seconds");
    check(v126Probe.copy().hookHeaderOk && v126Probe.copy().hookExec
            && v126Probe.copy().lastStatusTimeMs == 1_800_000_000_000L
            && v126Probe.copy().latinPresent.size() == 2
            && v126Probe.copy().xmlPresent.size() == 2,
        "v1.2.6: Status.copy keeps the new hook/time/target fields");
    check(afterStorage.mountedCount == 0, "font probe does not mutate the previous status snapshot");
    RootRunner.Result fontEmpty = new RootRunner.Result(true, null, 0, false, "@@uid\n0\n@@mounts\n@@saved\nno\n@@meta\n@@status\n@@end\n", "");
    FontRepository.Status cleared = FontRepository.applyProbe(Readiness.ITEM_FONT, fontEmpty, afterFont);
    check(cleared.mountedCount == 0 && !cleared.hasSavedFont && cleared.savedName.isEmpty(), "font probe clears stale mounts/backup when none remain");

    FontRepository.Status copySource = readyBase();
    copySource.mountedCount = 2;
    copySource.mountedTargets = new ArrayList<>(Arrays.asList("a", "b"));
    FontRepository.Status cp = copySource.copy();
    cp.mountedTargets.add("c");
    cp.rootOk = false;
    check(copySource.mountedTargets.size() == 2 && copySource.rootOk, "Status.copy is deep and independent");
    check("Enforcing".equals(copySource.copy().selinux) && copySource.copy().storageKnown && copySource.copy().storageWritable, "Status.copy keeps new fields");
    check(copySource.copy().mountedTargets != copySource.mountedTargets, "Status.copy allocates a new target list");
    copySource.bootHook = true;
    check(copySource.copy().bootHook, "Status.copy keeps bootHook");

    // ---- 12. Launcher icon choice model (IconChoice) ----
    check(IconChoice.OPTIONS.length == 5, "five icon variants");
    String[] ids = {"amber", "cobalt", "sage", "titanium", "burgundy"};
    String[] labels = {"앰버", "코발트", "세이지", "티타늄", "버건디"};
    String[] aliases = {
      "LauncherAmber", "LauncherCobalt", "LauncherSage", "LauncherTitanium", "LauncherBurgundy"
    };
    for (int i = 0; i < ids.length; i++) {
      IconChoice.Option o = IconChoice.OPTIONS[i];
      check(
          o.id.equals(ids[i])
              && o.labelKey.equals("icon_" + ids[i])
              && o.alias.equals(aliases[i])
              && o.iconName.equals("ic_launcher_" + ids[i]),
          "icon option " + ids[i]);
      check(IconChoice.valid(ids[i]) && IconChoice.indexOf(ids[i]) == i, "valid/index " + ids[i]);
      check(IconChoice.normalize(ids[i]).equals(ids[i]), "normalize keeps " + ids[i]);
      check(
          IconChoice.aliasFor(ids[i]).equals(aliases[i])
              && IconChoice.iconNameFor(ids[i]).equals("ic_launcher_" + ids[i]),
          "alias/iconName " + ids[i]);
      check(IconChoice.labelFor(ids[i]).equals(labels[i]), "labelFor " + ids[i]);
    }
    check(IconChoice.DEFAULT_ID.equals("amber") && "amber".equals(IconChoice.normalize(null)), "default amber for null");
    check("amber".equals(IconChoice.normalize("")), "normalize empty -> amber");
    check("amber".equals(IconChoice.normalize("neon")), "normalize unknown -> amber");
    check(!IconChoice.valid("neon") && !IconChoice.valid(null) && !IconChoice.valid("Amber"), "invalid ids rejected");
    check(
        IconChoice.find(null) == null
            && IconChoice.find("neon") == null
            && "sage".equals(IconChoice.find("sage").id),
        "find");
    check(IconChoice.indexOf(null) == -1 && IconChoice.indexOf("neon") == -1, "indexOf unknown -1");
    check(
        IconChoice.aliasFor("neon") == null
            && IconChoice.iconNameFor(null) == null
            && IconChoice.labelFor("x") == null,
        "unknown lookups null");
    Set<String> aliasSet = new LinkedHashSet<>(Arrays.asList(IconChoice.allAliases()));
    check(IconChoice.allAliases().length == 5 && aliasSet.size() == 5, "aliases unique");
    for (String a : IconChoice.allAliases()) {
      check(a.matches("[A-Z][A-Za-z0-9]*"), "alias identifier " + a);
    }
    check(
        Arrays.equals(IconChoice.componentsToEnable("amber"), new String[] {"LauncherAmber"}),
        "enable list amber");
    for (String id : ids) {
      String[] en = IconChoice.componentsToEnable(id);
      String[] dis = IconChoice.componentsToDisable(id);
      check(en.length == 1 && en[0].equals(IconChoice.aliasFor(id)), "enable only " + id);
      check(dis.length == 4, "disable four for " + id);
      Set<String> partition = new LinkedHashSet<>();
      partition.addAll(Arrays.asList(en));
      partition.addAll(Arrays.asList(dis));
      check(partition.size() == 5 && partition.containsAll(aliasSet), "enable+disable partition for " + id);
      check(!Arrays.asList(dis).contains(en[0]), "disable excludes chosen " + id);
    }
    check(
        Arrays.equals(IconChoice.componentsToEnable("bogus"), new String[] {"LauncherAmber"}),
        "unknown enable -> amber");
    check(
        !Arrays.asList(IconChoice.componentsToDisable(null)).contains("LauncherAmber")
            && IconChoice.componentsToDisable("bogus").length == 4,
        "unknown disable falls back to amber");
    check(
        !IconChoice.needsSwitch("amber", "amber")
            && !IconChoice.needsSwitch(null, "amber")
            && !IconChoice.needsSwitch("amber", "bogus"),
        "no switch for same/default-invalid");
    check(
        IconChoice.needsSwitch("amber", "cobalt")
            && IconChoice.needsSwitch("cobalt", "amber")
            && IconChoice.needsSwitch("cobalt", "bogus"),
        "switch between variants or back to default");
    check(
        IconChoice.PREFS.equals("ui") && IconChoice.KEY.equals("icon"),
        "SharedPreferences file/key constants");

    // ---- 13. Apply commit order: unmount staged mounts -> atomic mv -> canonical mounts.list ----
    // v0.2.9 renamed stage/custom.ttf while it was the source of an active bind mount, so the
    // kernel refused with EBUSY. The scripts below must unmount first, move the staged files into
    // their canonical slots, and only then apply the canonical mounts.list.
    check(
        FontRepository.canonicalApplyScript()
            .equals(
                "sh /data/adb/padfont/font.sh apply\nrc=$?\necho \"@@rc=$rc\"\nexit $rc\n"),
        "canonical apply script runs font.sh apply without FONT_LIST");
    check(
        !FontRepository.canonicalApplyScript().contains("FONT_LIST"),
        "canonical apply script has no FONT_LIST override");
    check(
        FontRepository.listApplyScript(FontRepository.STAGE_LIST_FILE)
            .equals(
                "FONT_LIST='/data/adb/padfont/mounts.list.stage' sh /data/adb/padfont/font.sh apply\n"
                    + "rc=$?\necho \"@@rc=$rc\"\nexit $rc\n"),
        "staged apply script sets FONT_LIST to mounts.list.stage");
    check(
        FontRepository.commitUnmountScript()
            .equals(
                "FONT_KEEP_HOOK=1 sh /data/adb/padfont/font.sh restore\nrc=$?\necho \"@@rc=$rc\"\nexit $rc\n"),
        "commit unmount script runs font.sh restore first and keeps the boot hook");
    check(
        !FontRepository.commitUnmountScript().contains("apply"),
        "commit unmount script never applies a mounts list");
    check(
        new String(Files.readAllBytes(new File("assets/padfont/font.sh").toPath()), StandardCharsets.UTF_8)
            .contains("if [ -z \"${FONT_KEEP_HOOK:-}\" ]; then remove_boot_hook || true; fi"),
        "font.sh restore skips removing the boot hook when FONT_KEEP_HOOK=1 (v1.1.2)");
    List<String> commitKeys = Arrays.asList("fonts.xml", "font_fallback.xml");
    String commitMove = FontRepository.commitMoveScript(commitKeys);
    int cFont =
        commitMove.indexOf(
            "mv -f " + FontRepository.STAGE_FONT_FILE + " " + FontRepository.FONT_FILE + " || exit 51");
    int cXml =
        commitMove.indexOf(
            "mv -f "
                + FontRepository.STAGE_XML_DIR
                + "/fonts.xml "
                + FontRepository.DIR
                + "/xml/fonts.xml || exit 52");
    int cUnused =
        commitMove.indexOf("rm -f " + FontRepository.DIR + "/xml/fonts_base.xml");
    int cList =
        commitMove.indexOf(
            "mv -f " + FontRepository.LIST_FILE + ".new " + FontRepository.LIST_FILE + " || exit 53");
    int cMeta =
        commitMove.indexOf(
            "mv -f " + FontRepository.META_FILE + ".new " + FontRepository.META_FILE + " || exit 54");
    int cChmod =
        commitMove.indexOf(
            "chmod 644 "
                + FontRepository.FONT_FILE
                + " "
                + FontRepository.LIST_FILE
                + " "
                + FontRepository.META_FILE
                + " ");
    int cRmStage =
        commitMove.indexOf(
            "rm -rf " + FontRepository.STAGE_DIR + " " + FontRepository.STAGE_LIST_FILE);
    check(cFont >= 0 && cXml > cFont, "commit moves custom.ttf then the staged xml files");
    check(cList > cXml && cMeta > cList, "commit moves mounts.list.new then meta.new");
    check(cUnused > cXml && cUnused < cList, "commit removes canonical xml files that are no longer staged");
    check(
        commitMove.contains("rm -f " + FontRepository.DIR + "/xml/fonts_ule.xml")
            && !commitMove.contains("rm -f " + FontRepository.DIR + "/xml/fonts.xml"),
        "commit removes only unstaged canonical xml files");
    check(cChmod > cMeta && cRmStage > cChmod, "commit chmods canonical files before removing stage/");
    for (String script :
        new String[] {
          commitMove,
          FontRepository.commitUnmountScript(),
          FontRepository.canonicalApplyScript(),
          FontRepository.listApplyScript(FontRepository.STAGE_LIST_FILE)
        }) {
      File sf = new File(writeDir, "commit-script.sh");
      write(sf, script.getBytes(StandardCharsets.UTF_8));
      RootRunner.Result syn = runSh("sh -n " + RootRunner.q(sf.getAbsolutePath()));
      check(syn.ok(), "generated commit/apply script is valid sh: " + syn.failureDetail());
    }

    String stockXml =
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<familyset>\n"
            + "  <family name=\"sans-serif\">\n"
            + "    <font weight=\"400\" style=\"normal\" supportedAxes=\"wght,ital\">Roboto-Regular.ttf</font>\n"
            + "  </family>\n"
            + "  <family lang=\"ko\">\n"
            + "    <font weight=\"400\" style=\"normal\" index=\"1\">NotoSansCJK-Regular.ttc</font>\n"
            + "  </family>\n"
            + "</familyset>\n";
    String fontSh =
        new String(
            Files.readAllBytes(new File("assets/padfont/font.sh").toPath()),
            StandardCharsets.UTF_8);

    // Sandbox run: real shell scripts against a temp /data/adb tree; the fake su emulates the
    // kernel's EBUSY when mv renames a file that is currently a bind-mount source.
    File sandbox = new File("build/jvm-tests/apply-sandbox");
    deleteRec(sandbox);
    sandboxStock(sandbox, stockXml);
    SandboxRootRunner fake = new SandboxRootRunner(sandbox);
    FontRepository.ApplyResult appliedResult =
        new FontRepository(fake)
            .apply(bothStatic, "Pretendard.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    check(appliedResult.ok, "sandbox apply succeeds without EBUSY: " + appliedResult.message);
    check(
        appliedResult.mounts == 6,
        "sandbox apply reports 6 canonical mounts (2 fonts + 4 xml): " + appliedResult.mounts);
    check(appliedResult.message.contains("6"), "applied message carries the canonical mount count");
    check(fake.ebusyHits == 0, "no rename of an active bind-mount source was attempted");

    int prepIdx = -1;
    int stageIdx = -1;
    int unmountIdx = -1;
    int moveIdx = -1;
    int finalIdx = -1;
    for (int i = 0; i < fake.scripts.size(); i++) {
      String s = fake.scripts.get(i);
      if (s.contains("cat > " + FontRepository.DIR + "/font.sh.new <<")) prepIdx = i;
      else if (s.startsWith("FONT_LIST='") && s.contains("/font.sh apply")) stageIdx = i;
      else if (s.equals(FontRepository.commitUnmountScript())) unmountIdx = i;
      else if (s.startsWith("mv -f " + FontRepository.STAGE_FONT_FILE)) moveIdx = i;
      else if (s.equals(FontRepository.canonicalApplyScript())) finalIdx = i;
    }
    check(prepIdx >= 0 && stageIdx > prepIdx, "prep runs before the staged apply");
    check(unmountIdx > stageIdx, "staged mounts are unmounted after the staged apply");
    check(moveIdx > unmountIdx, "stage files are moved only after the unmount");
    check(finalIdx > moveIdx, "canonical mounts.list is applied only after the move");
    check(
        finalIdx == fake.scripts.size() - 1,
        "canonical apply is the final su call (got " + finalIdx + " of " + fake.scripts.size() + ")");
    check(
        !fake.scripts.get(finalIdx).contains("FONT_LIST"),
        "final apply uses the default canonical mounts.list");

    File pf = new File(sandbox, "data/adb/padfont");
    check(
        Arrays.equals(
            Files.readAllBytes(bothStatic.toPath()),
            Files.readAllBytes(new File(pf, "custom.ttf").toPath())),
        "canonical custom.ttf holds the picked font");
    check(
        new File(pf, "xml/fonts.xml").isFile()
            && new File(pf, "xml/font_fallback.xml").isFile()
            && new File(pf, "xml/fonts_base.xml").isFile()
            && new File(pf, "xml/fonts_ule.xml").isFile(),
        "all four patched xml files are in the canonical xml/ dir");
    String canonicalFontsXml = read(new File(pf, "xml/fonts.xml"));
    check(
        canonicalFontsXml.contains("SysSans-En-Regular.ttf") && canonicalFontsXml.contains("familyset"),
        "canonical fonts.xml is the patched xml");
    String canonicalList = read(new File(pf, "mounts.list"));
    String[] listLines = canonicalList.trim().split("\n");
    String canonicalFontPath = new File(pf, "custom.ttf").getAbsolutePath();
    String canonicalXmlPrefix = new File(pf, "xml").getAbsolutePath() + "/";
    boolean allCanonical = listLines.length == 6;
    for (String line : listLines) {
      int bar = line.indexOf('|');
      String src = bar > 0 ? line.substring(0, bar) : "";
      if (!(src.equals(canonicalFontPath) || src.startsWith(canonicalXmlPrefix))) allCanonical = false;
      if (line.contains("/stage/") || line.contains("mounts.list.stage")) allCanonical = false;
    }
    check(allCanonical, "canonical mounts.list lists 6 entries and references only canonical sources");
    check(
        canonicalList.contains("|/system/fonts/SysSans-En-Regular.ttf")
            && canonicalList.contains("|/system/fonts/Roboto-Regular.ttf")
            && canonicalList.contains("|/system/etc/fonts.xml"),
        "canonical mounts.list keeps the system font/xml targets");
    check(read(new File(pf, "meta")).contains("name=Pretendard.ttf"), "canonical meta saved the display name");
    check(
        !new File(pf, "stage").exists() && !new File(pf, "mounts.list.stage").exists(),
        "stage/ and mounts.list.stage are removed after commit");
    check(
        !new File(pf, "mounts.list.new").exists() && !new File(pf, "meta.new").exists(),
        "half-written .new files are gone");
    check("active 6".equals(read(new File(pf, "status")).trim()), "status file says active 6");
    check(
        new File(sandbox, "data/adb/post-fs-data.d/padfont.sh").isFile(),
        "boot hook is installed for the canonical list");
    // The same font source is mounted to two targets, so the unique sources are 1 font + 4 XML.
    boolean mountedCanonical =
        fake.mountedSources.size() == 5 && fake.mountedSources.contains(canonicalFontPath);
    for (String src : fake.mountedSources) {
      if (src.contains("/stage/") || !src.startsWith(pf.getAbsolutePath() + "/")) mountedCanonical = false;
    }
    check(mountedCanonical, "live bind-mount sources are the canonical files: " + fake.mountedSources);
    // Sanity: the fake su really rejects renaming an active bind-mount source (the v0.2.9 bug).
    int hitsBefore = fake.ebusyHits;
    RootRunner.Result ebusyProbe =
        fake.su("mv -f " + FontRepository.FONT_FILE + " " + FontRepository.FONT_FILE + ".probe", 5);
    check(
        !ebusyProbe.ok()
            && fake.ebusyHits == hitsBefore + 1
            && ebusyProbe.failureDetail().contains("Device or resource busy"),
        "sandbox fake su reproduces the EBUSY rename rejection: " + ebusyProbe.failureDetail());

    // Commit-time restore failure: failAndRollback runs; with no saved font the stage copy is
    // removed and the staged font is never moved into the canonical slot.
    File sandbox2 = new File("build/jvm-tests/apply-sandbox-restore-fail");
    deleteRec(sandbox2);
    sandboxStock(sandbox2, stockXml);
    SandboxRootRunner fake2 = new SandboxRootRunner(sandbox2);
    fake2.failRestoreWhileStageMounted = true;
    FontRepository.ApplyResult failedRestore =
        new FontRepository(fake2)
            .apply(bothStatic, "Pretendard.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    check(!failedRestore.ok, "a failed commit-time restore makes apply fail");
    check(
        failedRestore.message.contains("새 임시 마운트 해제 실패"),
        "restore failure uses the commit unmount message: " + failedRestore.message);
    File pf2 = new File(sandbox2, "data/adb/padfont");
    check(
        !new File(pf2, "custom.ttf").exists(),
        "failed restore never moves the staged font into the canonical slot");
    check(!new File(pf2, "stage").exists(), "failed restore cleans up stage/ when there is no saved font");
    check(!new File(pf2, "mounts.list").exists(), "failed restore leaves no canonical mounts.list");

    // Same failure with a previously saved font: failAndRollback re-mounts the old configuration.
    File sandbox3 = new File("build/jvm-tests/apply-sandbox-rollback");
    deleteRec(sandbox3);
    sandboxStock(sandbox3, stockXml);
    File pf3 = new File(sandbox3, "data/adb/padfont");
    File oldXmlDir = new File(pf3, "xml");
    oldXmlDir.mkdirs();
    write(new File(pf3, "custom.ttf"), "OLD-FONT".getBytes(StandardCharsets.UTF_8));
    write(new File(oldXmlDir, "fonts.xml"), "<familyset>old</familyset>\n".getBytes(StandardCharsets.UTF_8));
    write(
        new File(pf3, "mounts.list"),
        (new File(pf3, "custom.ttf").getAbsolutePath()
                + "|/system/fonts/Roboto-Regular.ttf\n"
                + new File(oldXmlDir, "fonts.xml").getAbsolutePath()
                + "|/system/etc/fonts.xml\n")
            .getBytes(StandardCharsets.UTF_8));
    write(new File(pf3, "meta"), "name=Old.ttf\n".getBytes(StandardCharsets.UTF_8));
    SandboxRootRunner fake3 = new SandboxRootRunner(sandbox3);
    fake3.failRestoreWhileStageMounted = true;
    FontRepository.ApplyResult rolledBack =
        new FontRepository(fake3)
            .apply(bothStatic, "Pretendard.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    check(!rolledBack.ok, "failed commit-time restore with a saved font fails");
    check(
        rolledBack.message.contains("이전에 적용하던 폰트 설정으로 되돌렸어요(2개 마운트)"),
        "failed restore rolls back to the previously saved configuration: " + rolledBack.message);
    check(
        "OLD-FONT".equals(read(new File(pf3, "custom.ttf"))),
        "rollback keeps the previously saved custom.ttf intact");
    check(
        read(new File(pf3, "mounts.list")).contains("|/system/fonts/Roboto-Regular.ttf")
            && !read(new File(pf3, "mounts.list")).contains("SysSans"),
        "rollback keeps the previously saved mounts.list");
    check(
        fake3.mountedSources.size() == 2 && !new File(pf3, "stage").exists(),
        "rollback re-mounts the old canonical files and removes stage/: " + fake3.mountedSources);

    // v1.2.5: failAndRollback used to run a plain font.sh restore, which deleted the boot hook
    // before the rollback apply. If that apply then failed, the saved font stayed unmounted with
    // no hook (a rooted cold reboot would no longer re-apply it). With FONT_KEEP_HOOK=1 the hook
    // survives even when the rollback apply fails.
    File sandbox6 = new File("build/jvm-tests/apply-sandbox-rollback-hook");
    deleteRec(sandbox6);
    sandboxStock(sandbox6, stockXml);
    File pf6 = new File(sandbox6, "data/adb/padfont");
    File oldXmlDir6 = new File(pf6, "xml");
    oldXmlDir6.mkdirs();
    write(new File(pf6, "custom.ttf"), "OLD-FONT".getBytes(StandardCharsets.UTF_8));
    write(new File(oldXmlDir6, "fonts.xml"), "<familyset>old</familyset>\n".getBytes(StandardCharsets.UTF_8));
    write(
        new File(pf6, "mounts.list"),
        (new File(pf6, "custom.ttf").getAbsolutePath()
                + "|/system/fonts/Roboto-Regular.ttf\n"
                + new File(oldXmlDir6, "fonts.xml").getAbsolutePath()
                + "|/system/etc/fonts.xml\n")
            .getBytes(StandardCharsets.UTF_8));
    write(new File(pf6, "meta"), "name=Old.ttf\n".getBytes(StandardCharsets.UTF_8));
    File bootDir6 = new File(sandbox6, "data/adb/post-fs-data.d");
    bootDir6.mkdirs();
    File hook6 = new File(bootDir6, "padfont.sh");
    write(
        hook6,
        "#!/system/bin/sh\n# PadFont: system font\nsh /data/adb/padfont/font.sh apply >/dev/null 2>&1 || true\n"
            .getBytes(StandardCharsets.UTF_8));
    SandboxRootRunner fake6 = new SandboxRootRunner(sandbox6);
    fake6.failRestoreWhileStageMounted = true;
    fake6.failRollbackApply = true;
    FontRepository.ApplyResult rollbackFailed =
        new FontRepository(fake6)
            .apply(bothStatic, "Pretendard.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    check(!rollbackFailed.ok && rollbackFailed.message.contains("되돌리지 못했"),
        "rollback apply failure reports repo_rollback_failed: " + rollbackFailed.message);
    check(hook6.isFile() && read(hook6).contains("font.sh apply"),
        "rollback keeps the boot hook (FONT_KEEP_HOOK=1) even when the rollback apply itself fails");
    check("OLD-FONT".equals(read(new File(pf6, "custom.ttf"))),
        "failed rollback apply still keeps the previously saved custom.ttf");

    // Re-apply over the previously saved font: the canonical files are replaced cleanly.
    fake3.failRestoreWhileStageMounted = false;
    FontRepository.ApplyResult reapplied =
        new FontRepository(fake3)
            .apply(bothStatic, "Pretendard.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    check(
        reapplied.ok && reapplied.mounts == 6,
        "re-apply over a saved font commits cleanly: " + reapplied.message);
    check(
        Arrays.equals(
            Files.readAllBytes(bothStatic.toPath()),
            Files.readAllBytes(new File(pf3, "custom.ttf").toPath())),
        "re-apply replaces the saved custom.ttf");
    check(
        read(new File(pf3, "meta")).contains("name=Pretendard.ttf")
            && read(new File(pf3, "mounts.list")).contains("|/system/fonts/SysSans-En-Regular.ttf"),
        "re-apply replaces the saved meta and mounts.list");

    // v1.1.2: final canonical apply fails after the staged files moved (the EBUSY-recovery commit
    // window). The commit unmount must NOT have removed the post-fs-data boot hook: with the
    // hook still present, a cold reboot re-applies the saved canonical configuration. Without
    // FONT_KEEP_HOOK the hook would be gone here (reproduced by the plain restore path).
    File sandbox4 = new File("build/jvm-tests/apply-sandbox-final-fail");
    deleteRec(sandbox4);
    sandboxStock(sandbox4, stockXml);
    SandboxRootRunner fake4 = new SandboxRootRunner(sandbox4);
    fake4.failFinalApply = true;
    FontRepository.ApplyResult finalFailed =
        new FontRepository(fake4)
            .apply(bothStatic, "Pretendard.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    check(!finalFailed.ok, "a failed final canonical apply makes apply fail");
    check(
        finalFailed.message.contains("마지막 마운트 적용 실패"),
        "final apply failure uses repo_final_apply_failed: " + finalFailed.message);
    File pf4 = new File(sandbox4, "data/adb/padfont");
    File hook4 = new File(sandbox4, "data/adb/post-fs-data.d/padfont.sh");
    check(
        hook4.isFile(),
        "boot hook survives the commit window (FONT_KEEP_HOOK) when the final apply fails");
    check(
        hook4.isFile() && read(hook4).contains("font.sh apply"),
        "surviving boot hook still runs the canonical font.sh apply");
    check(
        new File(pf4, "custom.ttf").isFile() && new File(pf4, "mounts.list").isFile(),
        "final apply failure leaves the canonical files in place for the boot hook");
    // v1.1.4: process death right after the prep step must not lose the boot hook when a saved
    // configuration exists. v1.1.3 ran a plain `font.sh restore` in prep, which deleted
    // /data/adb/post-fs-data.d/padfont.sh at the very start of every apply; if the app process
    // died before the final canonical apply, the saved font stayed unmounted and the hook was
    // gone, so a cold reboot stopped re-applying it. The prep now unmounts with FONT_KEEP_HOOK=1.
    File sandbox5 = new File("build/jvm-tests/apply-sandbox-prep-death");
    deleteRec(sandbox5);
    sandboxStock(sandbox5, stockXml);
    SandboxRootRunner fake5 = new SandboxRootRunner(sandbox5);
    FontRepository.ApplyResult prepSetup =
        new FontRepository(fake5)
            .apply(bothStatic, "Pretendard.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    check(prepSetup.ok, "prep-death setup: first apply succeeds: " + prepSetup.message);
    File hook5 = new File(sandbox5, "data/adb/post-fs-data.d/padfont.sh");
    check(hook5.isFile(), "prep-death setup: boot hook installed");
    fake5.dieAfterPrep = true;
    boolean diedAfterPrep = false;
    try {
      new FontRepository(fake5)
          .apply(bothStatic, "Second.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    } catch (RuntimeException e) {
      diedAfterPrep = true;
    }
    check(diedAfterPrep && fake5.prepDied, "fake process death after prep propagates");
    check(
        hook5.isFile(),
        "boot hook survives a process death right after prep (FONT_KEEP_HOOK=1 in prep, v1.1.4)");
    check(
        hook5.isFile() && read(hook5).contains("font.sh apply"),
        "surviving prep-window hook still runs the canonical font.sh apply");
    check(
        new File(sandbox5, "data/adb/padfont/custom.ttf").isFile()
            && new File(sandbox5, "data/adb/padfont/mounts.list").isFile(),
        "saved font and mounts.list stay in place after a prep-time death");

    // v1.2.8 rollback safety: a commit move that fails AFTER the font was moved must not leave
    // the old mounts.list mounted with the new font file. The snapshot taken before the commit
    // (DIR/prev) is copied back so the previously saved configuration is restored as a whole.
    File sandbox7 = new File("build/jvm-tests/apply-sandbox-partial-commit");
    deleteRec(sandbox7);
    sandboxStock(sandbox7, stockXml);
    File pf7 = new File(sandbox7, "data/adb/padfont");
    File oldXmlDir7 = new File(pf7, "xml");
    oldXmlDir7.mkdirs();
    write(new File(pf7, "custom.ttf"), "OLD-FONT".getBytes(StandardCharsets.UTF_8));
    write(new File(oldXmlDir7, "fonts.xml"), "<familyset>old</familyset>\n".getBytes(StandardCharsets.UTF_8));
    write(
        new File(pf7, "mounts.list"),
        (new File(pf7, "custom.ttf").getAbsolutePath()
                + "|/system/fonts/Roboto-Regular.ttf\n"
                + new File(oldXmlDir7, "fonts.xml").getAbsolutePath()
                + "|/system/etc/fonts.xml\n")
            .getBytes(StandardCharsets.UTF_8));
    write(new File(pf7, "meta"), "name=Old.ttf\n".getBytes(StandardCharsets.UTF_8));
    SandboxRootRunner fake7 = new SandboxRootRunner(sandbox7);
    fake7.failCommitAfterFontMove = true;
    FontRepository.ApplyResult partialCommit =
        new FontRepository(fake7)
            .apply(bothStatic, "Pretendard.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    check(!partialCommit.ok, "a commit move failure after the font move makes apply fail");
    check(partialCommit.message.contains("이전에 적용하던 폰트 설정으로 되돌렸어요(2개 마운트)"),
        "partial commit failure rolls back to the previously saved configuration: " + partialCommit.message);
    check("OLD-FONT".equals(read(new File(pf7, "custom.ttf"))),
        "v1.2.8: the snapshot restores the previously saved custom.ttf after a partial commit (no old list + new font mix)");
    check(read(new File(pf7, "xml/fonts.xml")).contains("<familyset>old</familyset>"),
        "v1.2.8: the snapshot restores the previously saved xml files");
    check(read(new File(pf7, "mounts.list")).contains("|/system/fonts/Roboto-Regular.ttf")
            && !read(new File(pf7, "mounts.list")).contains("SysSans"),
        "v1.2.8: the previously saved mounts.list is kept");
    check(!new File(pf7, "prev").exists() && !new File(pf7, "prev.tmp").exists()
            && !new File(pf7, "stage").exists(),
        "v1.2.8: the rollback snapshot and stage files are cleaned up after the rollback");
    check(fake7.mountedSources.size() == 2 && fake7.mountedSources.contains(new File(pf7, "custom.ttf").getAbsolutePath()),
        "v1.2.8: the rollback re-mounts the old canonical files: " + fake7.mountedSources);
    check(fake7.scripts.stream().anyMatch(s -> s.startsWith("rm -rf " + FontRepository.DIR + "/prev.tmp")),
        "v1.2.8: the snapshot script runs before the commit move");
    // v1.3.4 audit: the rollback restores canonical files via sibling .tmp + atomic mv (never
    // `cp -f` directly over a live file) and leaves no .tmp sibling behind.
    String rollbackScript7 =
        fake7.scripts.stream()
            .filter(s -> s.contains("/prev/custom.ttf"))
            .findFirst()
            .orElse("");
    check(rollbackScript7.contains("/prev/custom.ttf " + FontRepository.FONT_FILE + ".tmp && mv -f ")
            && rollbackScript7.contains("/prev/mounts.list " + FontRepository.LIST_FILE + ".tmp && mv -f ")
            && rollbackScript7.contains("/xml/$b.tmp && mv -f ")
            && !rollbackScript7.contains("rm -rf " + FontRepository.DIR + "/xml && mkdir -p "),
        "v1.3.4: the rollback script copies to .tmp siblings and renames each canonical file atomically (no in-place truncate, no xml-dir hole)");
    check(!new File(pf7, "custom.ttf.tmp").exists() && !new File(pf7, "mounts.list.tmp").exists()
            && !new File(pf7, "meta.tmp").exists() && !new File(pf7, "xml/fonts.xml.tmp").exists(),
        "v1.3.4: no .tmp rollback sibling is left after the rollback finishes");

    // v1.2.8 rollback safety: a prep failure BEFORE the @@had marker leaves hadSaved=false in
    // Java, but the saved configuration is still on disk. The rollback must decide on-device:
    // keep the boot hook and re-mount the saved configuration instead of removing the hook.
    File sandbox8 = new File("build/jvm-tests/apply-sandbox-prep-early");
    deleteRec(sandbox8);
    sandboxStock(sandbox8, stockXml);
    SandboxRootRunner fake8 = new SandboxRootRunner(sandbox8);
    FontRepository.ApplyResult setup8 =
        new FontRepository(fake8)
            .apply(bothStatic, "Pretendard.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    check(setup8.ok, "prep-early setup: first apply succeeds: " + setup8.message);
    File hook8 = new File(sandbox8, "data/adb/post-fs-data.d/padfont.sh");
    check(hook8.isFile(), "prep-early setup: boot hook installed");
    fake8.failPrepEarly = true;
    FontRepository.ApplyResult earlyFail =
        new FontRepository(fake8)
            .apply(bothStatic, "Second.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    check(!earlyFail.ok, "early prep failure makes apply fail");
    check(hook8.isFile() && read(hook8).contains("font.sh apply"),
        "v1.2.8: an early prep failure keeps the boot hook (saved config detected on-device)");
    check(earlyFail.message.contains("이전에 적용하던 폰트 설정으로 되돌렸어요"),
        "v1.2.8: the on-device check re-mounts the saved font even when hadSaved was unknown: " + earlyFail.message);
    check(fake8.mountedSources.size() == 5
            && fake8.mountedSources.contains(new File(sandbox8, "data/adb/padfont/custom.ttf").getAbsolutePath()),
        "v1.2.8: saved canonical files are mounted again after an early prep failure");

    // v1.3.1 audit: a FIRST apply (no saved configuration) whose commit fails after the font
    // moved used to leave custom.ttf + xml/*.xml in the canonical folder for good (the rollback's
    // "[ -s custom.ttf ] && [ -f mounts.list ]" check was false, so the else branch only removed
    // stage/.new). The half-committed copy must be removed instead.
    File sandbox9 = new File("build/jvm-tests/apply-sandbox-first-partial-commit");
    deleteRec(sandbox9);
    sandboxStock(sandbox9, stockXml);
    SandboxRootRunner fake9 = new SandboxRootRunner(sandbox9);
    fake9.failCommitAfterFontMove = true;
    FontRepository.ApplyResult firstPartial =
        new FontRepository(fake9)
            .apply(bothStatic, "Pretendard.ttf", both, FontInspector.SCOPE_ALL, fontSh);
    File pf9 = new File(sandbox9, "data/adb/padfont");
    check(!firstPartial.ok, "v1.3.1: a first apply whose commit move fails makes apply fail");
    check(!new File(pf9, "custom.ttf").exists() && !new File(pf9, "xml").exists()
            && !new File(pf9, "mounts.list").exists() && !new File(pf9, "mounts.list.new").exists()
            && !new File(pf9, "meta").exists() && !new File(pf9, "meta.new").exists()
            && !new File(pf9, "stage").exists(),
        "v1.3.1: a failed first apply leaves no half-committed custom.ttf / xml / .new / stage copy behind");
    check(fake9.mountedSources.isEmpty(),
        "v1.3.1: a failed first apply leaves nothing mounted: " + fake9.mountedSources);

    // v1.3.2 audit: a multi-chunk writeFileChunked() whose 2nd chunk fails used to leave the
    // first chunk's bytes on disk (e.g. a half-written *.new). The failure path must delete the
    // partial target itself, and the .new target must be gone after the failed write.
    File chunkDir = new File("build/jvm-tests/chunk-fail");
    deleteRec(chunkDir);
    chunkDir.mkdirs();
    SandboxRootRunner fake10 = new SandboxRootRunner(new File(chunkDir, "sandbox"));
    StringBuilder bigChunkContent = new StringBuilder();
    for (int i = 0; i < 4000; i++) {
      bigChunkContent.append("  <font weight=\"400\">Pretendard-Regular.ttf line ").append(i).append("</font>\n");
    }
    File partialNew = new File(chunkDir.getAbsoluteFile(), "meta.new");
    List<String> chunkScripts = FontRepository.writeFileChunkScripts(partialNew.getAbsolutePath(), bigChunkContent.toString());
    check(chunkScripts.size() > 1, "v1.3.2 setup: the test content needs several chunk scripts (" + chunkScripts.size() + ")");
    fake10.failChunkWriteAfterFirst = true;
    String chunkErr = new FontRepository(fake10).writeFileChunked(partialNew.getAbsolutePath(), bigChunkContent.toString(), 20);
    check(fake10.chunkWriteCount == 2 && chunkErr != null,
        "v1.3.2: a failed 2nd chunk makes writeFileChunked return the failure detail: " + chunkErr);
    check(!partialNew.exists(),
        "v1.3.2 audit: a failed intermediate chunk deletes the partial .new target (no half-written file left)");
    check(fake10.scripts.stream().anyMatch(s -> s.startsWith("rm -f ") && s.contains(partialNew.getName())),
        "v1.3.2: writeFileChunked issues an explicit rm -f cleanup for the partial target");
    // A long single line (printf chunks) that fails on the 2nd piece is cleaned up too.
    StringBuilder longLineContent = new StringBuilder();
    for (int i = 0; i < 12000; i++) longLineContent.append("가나다abc\"'");
    File partialLong = new File(chunkDir.getAbsoluteFile(), "long.xml.new");
    List<String> printfChunks = FontRepository.writeFileChunkScripts(partialLong.getAbsolutePath(), longLineContent.toString());
    check(printfChunks.size() > 1, "v1.3.2 setup: the long single line needs several printf chunk scripts (" + printfChunks.size() + ")");
    SandboxRootRunner fake11 = new SandboxRootRunner(new File(chunkDir, "sandbox2"));
    fake11.failChunkWriteAfterFirst = true;
    String printfErr = new FontRepository(fake11).writeFileChunked(partialLong.getAbsolutePath(), longLineContent.toString(), 20);
    check(printfErr != null && !partialLong.exists() && fake11.chunkWriteCount == 2,
        "v1.3.2 audit: a failed printf chunk also removes the partial target");
    // Success path: all chunks written and exact bytes kept (control for the cleanup seam).
    SandboxRootRunner fake12 = new SandboxRootRunner(new File(chunkDir, "sandbox3"));
    File okTarget = new File(chunkDir.getAbsoluteFile(), "ok.new");
    String okErr = new FontRepository(fake12).writeFileChunked(okTarget.getAbsolutePath(), bigChunkContent.toString(), 20);
    check(okErr == null && okTarget.isFile()
            && read(okTarget).equals(bigChunkContent.toString()),
        "v1.3.2 control: a multi-chunk write that succeeds keeps the complete exact content");

    String prepScript =
        FontRepository.applyPrepScript("#!/system/bin/sh\necho test-font-sh\n", bothStatic);
    check(
        prepScript.contains(
            "if [ -s "
                + FontRepository.FONT_FILE
                + " ] && [ -f "
                + FontRepository.LIST_FILE
                + " ]; then\nFONT_KEEP_HOOK=1 sh "
                + FontRepository.DIR
                + "/font.sh restore >/dev/null\nelse\nsh "
                + FontRepository.DIR
                + "/font.sh restore >/dev/null\nfi\n"),
        "apply prep keeps the hook only when a saved configuration exists (v1.1.4)");
    File prepFile = new File(writeDir, "prep-script.sh");
    write(prepFile, prepScript.getBytes(StandardCharsets.UTF_8));
    RootRunner.Result prepSyntax = runSh("sh -n " + RootRunner.q(prepFile.getAbsolutePath()));
    check(prepSyntax.ok(), "generated apply prep script is valid sh: " + prepSyntax.failureDetail());

    // Control: a plain font.sh restore (user's stock restore) still removes the hook.
    RootRunner.Result plainRestore =
        fake4.su("sh " + FontRepository.DIR + "/font.sh restore", 30);
    check(plainRestore.ok() && !hook4.isFile(), "plain restore still removes the boot hook");

    System.out.println("PASS: FontInspector + FontRepository JVM tests (" + checks + " checks)");
  }

  private static FontRepository.Status readyBase() {
    FontRepository.Status s = new FontRepository.Status();
    s.rootOk = true;
    s.nsenterOk = true;
    s.storageKnown = true;
    s.storageWritable = true;
    s.selinux = "Enforcing";
    return s;
  }

  /** name table (format 0): records {platformId, encodingId, languageId, nameId}. */
  private static byte[] nameTable(int[][] records, String[] values) throws IOException {
    ByteArrayOutputStream str = new ByteArrayOutputStream();
    int[] offsets = new int[values.length];
    int[] lengths = new int[values.length];
    for (int i = 0; i < values.length; i++) {
      offsets[i] = str.size();
      boolean utf16 = records[i][0] != 1;
      byte[] bytes =
          values[i].getBytes(utf16 ? StandardCharsets.UTF_16BE : StandardCharsets.ISO_8859_1);
      lengths[i] = bytes.length;
      str.write(bytes);
    }
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    DataOutputStream d = new DataOutputStream(out);
    d.writeShort(0); // format
    d.writeShort(records.length);
    d.writeShort(6 + records.length * 12); // stringOffset
    for (int i = 0; i < records.length; i++) {
      d.writeShort(records[i][0]);
      d.writeShort(records[i][1]);
      d.writeShort(records[i][2]);
      d.writeShort(records[i][3]);
      d.writeShort(lengths[i]);
      d.writeShort(offsets[i]);
    }
    d.write(str.toByteArray());
    d.flush();
    return out.toByteArray();
  }

  private static void testChunkedWrite(File dir, String name, String content) throws Exception {
    File out = new File(dir, name);
    List<String> scripts = FontRepository.writeFileChunkScripts(out.getAbsolutePath(), content);
    check(!scripts.isEmpty(), "chunk scripts non-empty for " + name);
    for (String script : scripts) {
      RootRunner.Result r = runSh(script);
      if (!r.ok()) {
        throw new AssertionError("chunk script failed for " + name + ": " + r.failureDetail());
      }
    }
    byte[] expected = content.getBytes(StandardCharsets.UTF_8);
    byte[] actual = Files.readAllBytes(out.toPath());
    check(Arrays.equals(expected, actual), "chunked write exact bytes for " + name + " (" + expected.length + ")");
    for (String script : scripts) {
      check(script.getBytes(StandardCharsets.UTF_8).length < 120_000, "script size bounded for " + name);
    }
  }

  private static RootRunner.Result runSh(String script) throws Exception {
    return new RootRunner().sh(script, 20);
  }

  /** Writes stock font targets and XMLs into a sandbox /system + /system_ext tree. */
  private static void sandboxStock(File sandbox, String stockXml) throws IOException {
    String[][] files = {
      {"system/fonts/SysSans-En-Regular.ttf", "STOCK-SYSSANS"},
      {"system/fonts/Roboto-Regular.ttf", "STOCK-ROBOTO"},
      {"system/fonts/OplusOSUI-XThin.ttf", "STOCK-XTHIN"},
      {"system/etc/fonts.xml", stockXml},
      {"system/etc/font_fallback.xml", stockXml},
      {"system_ext/etc/fonts_base.xml", stockXml},
      {"system_ext/etc/fonts_ule.xml", stockXml}
    };
    for (String[] f : files) {
      File out = new File(sandbox, f[0]);
      out.getParentFile().mkdirs();
      write(out, f[1].getBytes(StandardCharsets.UTF_8));
    }
    new File(sandbox, "data/adb/post-fs-data.d").mkdirs();
  }

  private static String read(File f) throws IOException {
    return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
  }

  private static String readQuiet(File f) {
    try {
      return read(f);
    } catch (IOException e) {
      return "";
    }
  }

  private static String between(String s, String start, String end) {
    int a = s.indexOf(start);
    if (a < 0) return null;
    int b = s.indexOf(end, a + start.length());
    return b < 0 ? null : s.substring(a + start.length(), b);
  }

  /**
   * Fake su for the apply-ordering test. It rewrites /data/adb into a sandbox, runs the real
   * scripts with /bin/sh (font.sh in FONT_DRY=1 mode, a fake nsenter mapping /system to the
   * sandbox) and reproduces the kernel's EBUSY when mv renames a file that is currently the
   * source of an active bind mount.
   */
  private static final class SandboxRootRunner extends RootRunner {
    final File sandbox;
    final File padfont;
    final File boot;
    final File mountsFile;
    final File bin;
    final List<String> scripts = new ArrayList<>();
    final Set<String> mountedSources = new LinkedHashSet<>();
    boolean failRestoreWhileStageMounted = false;
    /** v1.1.2: simulates the final canonical apply failing after the staged files were moved. */
    boolean failFinalApply = false;
    /** v1.2.5: simulates the apply inside failAndRollback failing too. */
    boolean failRollbackApply = false;
    /** v1.1.4: simulates the app process dying right after the apply prep step ran. */
    boolean dieAfterPrep = false;
    boolean prepDied = false;
    /** v1.2.8: simulates the commit move failing after the font was moved (an XML rename fails). */
    boolean failCommitAfterFontMove = false;
    /** v1.2.8: simulates the prep step failing before it prints @@had (hadSaved unknown). */
    boolean failPrepEarly = false;
    /** v1.3.2: simulates a multi-chunk write failing on its 2nd chunk script. */
    boolean failChunkWriteAfterFirst = false;
    int chunkWriteCount = 0;
    int ebusyHits = 0;
    int runCount = 0;

    SandboxRootRunner(File sandbox) throws IOException {
      this.sandbox = sandbox;
      this.padfont = new File(sandbox, "data/adb/padfont");
      this.boot = new File(sandbox, "data/adb/post-fs-data.d");
      this.mountsFile = new File(sandbox, "proc-mounts");
      this.bin = new File(sandbox, "bin");
      padfont.mkdirs();
      boot.mkdirs();
      bin.mkdirs();
      if (!mountsFile.isFile()) write(mountsFile, new byte[0]);
      File ns = new File(bin, "nsenter");
      write(
          ns,
          ("#!/bin/sh\n"
                  + "sandbox=${PADFONT_SANDBOX:?}\n"
                  + "while [ \"$#\" -gt 0 ] && [ \"$1\" != \"--\" ]; do shift; done\n"
                  + "[ \"$#\" -gt 0 ] && shift\n"
                  + "n=$#; i=0\n"
                  + "while [ \"$i\" -lt \"$n\" ]; do\n"
                  + "  a=\"$1\"; shift\n"
                  + "  case \"$a\" in /system/*|/system_ext/*) a=\"$sandbox$a\" ;; esac\n"
                  + "  set -- \"$@\" \"$a\"\n"
                  + "  i=$((i + 1))\n"
                  + "done\n"
                  + "exec \"$@\"\n")
              .getBytes(StandardCharsets.UTF_8));
      ns.setExecutable(true);
    }

    @Override
    public RootRunner.Result su(String script, long timeoutSec) {
      scripts.add(script);
      if (failChunkWriteAfterFirst
          && (script.contains("PADFONT_EOF_") || script.contains("printf '%s' '"))) {
        chunkWriteCount++;
        if (chunkWriteCount > 1) {
          return new RootRunner.Result(true, null, 1, false, "", "simulated chunk write failure");
        }
      }
      String adbDir = new File(sandbox, "data/adb").getAbsolutePath();
      String rewritten = script.replace("/data/adb", adbDir);
      if (dieAfterPrep && !prepDied && script.contains("@@had")) {
        prepDied = true;
        run(rewritten, timeoutSec);
        throw new RuntimeException("simulated process death after prep");
      }
      if (failPrepEarly && script.contains("@@had")) {
        // Failure before the @@had marker: the Java side never learns a saved font exists.
        return new RootRunner.Result(true, null, 11, false, "", "simulated early prep failure");
      }
      if (failCommitAfterFontMove
          && script.startsWith("mv -f " + FontRepository.STAGE_FONT_FILE + " " + FontRepository.FONT_FILE)) {
        // The first mv (stage/custom.ttf -> canonical custom.ttf) succeeds, the next one fails.
        String firstMv = rewritten.split("\n", 2)[0];
        run(firstMv, timeoutSec);
        return new RootRunner.Result(
            true, null, 52, false, "", "mv: simulated xml rename failure");
      }
      String padfontAbs = padfont.getAbsolutePath();
      String applyLine = "sh " + padfontAbs + "/font.sh apply";
      String restoreLine = "sh " + padfontAbs + "/font.sh restore";
      boolean lineRestore = false;
      boolean lineApply = false;
      String listFromLine = null;
      boolean stageMounted = false;
      for (String src : mountedSources) if (src.contains("/stage/")) stageMounted = true;
      for (String line : rewritten.split("\n")) {
        String t = line.trim();
        if (t.startsWith("FONT_LIST='") && t.contains("/font.sh apply")) {
          lineApply = true;
          listFromLine = between(t, "FONT_LIST='", "'");
        } else if (t.equals(applyLine)) {
          lineApply = true;
          listFromLine = null;
        } else if (t.startsWith(restoreLine) || t.startsWith("FONT_KEEP_HOOK=1 " + restoreLine)) {
          lineRestore = true;
        }
        if (t.startsWith("mv -f ")) {
          String[] parts = t.split("\\s+");
          if (parts.length >= 3 && mountedSources.contains(parts[2])) {
            ebusyHits++;
            return new RootRunner.Result(
                true, null, 51, false, "", "mv: bad '" + parts[2] + "': Device or resource busy");
          }
        }
      }
      if (failRestoreWhileStageMounted
          && script.equals(FontRepository.commitUnmountScript())
          && stageMounted) {
        return new RootRunner.Result(
            true,
            null,
            1,
            false,
            "",
            "Could not unmount /system/fonts/SysSans-En-Regular.ttf");
      }
      if (failFinalApply && script.equals(FontRepository.canonicalApplyScript())) {
        return new RootRunner.Result(
            true, null, 1, false, "", "Bind mount failed: /system/etc/fonts.xml");
      }
      if (failRollbackApply
          && rewritten.contains("FONT_KEEP_HOOK=1 sh " + padfontAbs + "/font.sh restore")
          && rewritten.contains("\nsh " + padfontAbs + "/font.sh apply\n")) {
        // Keep the FONT_KEEP_HOOK=1 restore but force the rollback apply to fail.
        rewritten = rewritten.replace("\nsh " + padfontAbs + "/font.sh apply\n", "\nfalse\n");
      }
      RootRunner.Result r = run(rewritten, timeoutSec);
      if (r.ok()) {
        if (lineRestore) mountedSources.clear();
        if (lineApply) {
          Set<String> next = new LinkedHashSet<>();
          File listFile = listFromLine == null ? new File(padfont, "mounts.list") : new File(listFromLine);
          if (listFile.isFile()) {
            for (String entry : readQuiet(listFile).split("\n")) {
              int bar = entry.indexOf('|');
              if (bar > 0) next.add(entry.substring(0, bar));
            }
          }
          mountedSources.clear();
          mountedSources.addAll(next);
        }
      }
      return r;
    }

    private RootRunner.Result run(String script, long timeoutSec) {
      runCount++;
      File outFile = new File(sandbox, "out-" + runCount + ".txt");
      File errFile = new File(sandbox, "err-" + runCount + ".txt");
      try {
        ProcessBuilder pb = new ProcessBuilder("/bin/sh", "-c", script);
        pb.redirectOutput(outFile);
        pb.redirectError(errFile);
        Map<String, String> env = pb.environment();
        env.put("FONT_DRY", "1");
        env.put("FONT_IN_GLOBAL_NS", "1");
        env.put("FONT_DIR", padfont.getAbsolutePath());
        env.put("FONT_MOUNTS", mountsFile.getAbsolutePath());
        env.put("FONT_BOOT_DIR", boot.getAbsolutePath());
        env.put("PADFONT_SANDBOX", sandbox.getAbsolutePath());
        env.put("PATH", bin.getAbsolutePath() + ":" + System.getenv("PATH"));
        Process p = pb.start();
        boolean finished = p.waitFor(timeoutSec, TimeUnit.SECONDS);
        if (!finished) {
          p.destroyForcibly();
          return new RootRunner.Result(true, null, -1, true, "", "");
        }
        String out = outFile.isFile() ? read(outFile) : "";
        String err = errFile.isFile() ? read(errFile) : "";
        return new RootRunner.Result(true, null, p.exitValue(), false, out, err);
      } catch (IOException e) {
        return new RootRunner.Result(false, e.getMessage(), -1, false, "", "");
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return new RootRunner.Result(true, null, -1, true, "", "");
      }
    }
  }

  private static String axesStatic(FontInspector.Info i) {
    return i.summary().contains("정적") ? "정적" : i.summary();
  }

  private static String repeat(String s, int n) {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < n; i++) b.append(s);
    return b.toString();
  }

  private static void check(boolean ok, String label) {
    checks++;
    if (!ok) throw new AssertionError("FAILED: " + label);
  }

  private static void expectIoError(File f, String label) {
    try {
      FontInspector.inspect(f);
      throw new AssertionError("expected IOException for " + label);
    } catch (IOException expected) {
      checks++;
    }
  }

  private static void expectMsgContains(File f, String needle) {
    try {
      FontInspector.inspect(f);
      throw new AssertionError("expected IOException for " + needle);
    } catch (IOException expected) {
      check(
          expected.getMessage() != null && expected.getMessage().contains(needle),
          "error message contains '" + needle + "' but was: " + expected.getMessage());
    }
  }

  private static void expectIllegalState(Runnable r, String label) {
    try {
      r.run();
      throw new AssertionError("expected IllegalStateException for " + label);
    } catch (IllegalStateException expected) {
      checks++;
    }
  }

  private static void expectIllegalArgument(Runnable r, String label) {
    try {
      r.run();
      throw new AssertionError("expected IllegalArgumentException for " + label);
    } catch (IllegalArgumentException expected) {
      checks++;
    }
  }

  private static void deleteRec(File f) {
    if (f.isDirectory()) {
      File[] kids = f.listFiles();
      if (kids != null) for (File k : kids) deleteRec(k);
    }
    f.delete();
  }

  private static void write(File f, byte[] data) throws IOException {
    try (FileOutputStream os = new FileOutputStream(f)) {
      os.write(data);
    }
  }

  // ---- synthetic font builders ----

  private static Map<String, byte[]> tables(Object... pairs) {
    Map<String, byte[]> m = new LinkedHashMap<>();
    for (int i = 0; i < pairs.length; i += 2) m.put((String) pairs[i], (byte[]) pairs[i + 1]);
    return m;
  }

  private static void writeSfnt(File f, int sfntVersion, Map<String, byte[]> tables)
      throws IOException {
    int numTables = tables.size();
    int headerSize = 12 + numTables * 16;
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    DataOutputStream d = new DataOutputStream(out);
    d.writeInt(sfntVersion);
    d.writeShort(numTables);
    d.writeShort(16); // searchRange (unchecked by inspector)
    d.writeShort(0);
    d.writeShort(0);
    int offset = headerSize;
    ByteArrayOutputStream body = new ByteArrayOutputStream();
    for (Map.Entry<String, byte[]> e : tables.entrySet()) {
      byte[] data = e.getValue();
      d.writeBytes(e.getKey());
      d.writeInt(0); // checksum
      d.writeInt(offset);
      d.writeInt(data.length);
      body.write(data);
      int pad = (4 - (data.length % 4)) % 4;
      for (int i = 0; i < pad; i++) body.write(0);
      offset += data.length + pad;
    }
    d.write(body.toByteArray());
    d.flush();
    write(f, out.toByteArray());
  }

  /** cmap with one Windows Unicode BMP (3,1) format 4 subtable. ranges: {start,end,delta}. */
  private static String compareDefaultRaw() {
    return "  \n\t ";
  }

  private static byte[] cmapFormat4GlyphArray(int start, int[] glyphs, int delta)
      throws IOException {
    int segCount = 2; // real segment + sentinel
    int subLen = 16 + segCount * 8 + glyphs.length * 2;
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    DataOutputStream d = new DataOutputStream(out);
    d.writeShort(0); // version
    d.writeShort(1); // numTables
    d.writeShort(3); // platform Windows
    d.writeShort(1); // encoding Unicode BMP
    d.writeInt(12); // subtable offset

    d.writeShort(4); // format
    d.writeShort(subLen);
    d.writeShort(0); // language
    d.writeShort(segCount * 2);
    d.writeShort(4);
    d.writeShort(1);
    d.writeShort(0);
    int end = start + glyphs.length - 1;
    d.writeShort(end);
    d.writeShort(0xFFFF); // sentinel end
    d.writeShort(0); // reservedPad
    d.writeShort(start);
    d.writeShort(0xFFFF); // sentinel start
    d.writeShort(delta); // real idDelta
    d.writeShort(1); // sentinel delta
    // idRangeOffset[0] points past the two-entry idRangeOffset array to glyphIdArray.
    d.writeShort(segCount * 2);
    d.writeShort(0); // sentinel
    for (int g : glyphs) d.writeShort(g);
    d.flush();
    return out.toByteArray();
  }

  private static byte[] cmapFormat4(int[][] ranges) throws IOException {
    int segCount = ranges.length + 1; // + sentinel
    int subLen = 16 + segCount * 8;
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    DataOutputStream d = new DataOutputStream(out);
    d.writeShort(0); // version
    d.writeShort(1); // numTables
    d.writeShort(3); // platform Windows
    d.writeShort(1); // encoding Unicode BMP
    d.writeInt(12); // subtable offset

    d.writeShort(4); // format
    d.writeShort(subLen);
    d.writeShort(0); // language
    d.writeShort(segCount * 2);
    d.writeShort(4); // searchRange
    d.writeShort(1); // entrySelector
    d.writeShort(0); // rangeShift
    for (int[] r : ranges) d.writeShort(r[1]);
    d.writeShort(0xFFFF); // sentinel end
    d.writeShort(0); // reservedPad
    for (int[] r : ranges) d.writeShort(r[0]);
    d.writeShort(0xFFFF); // sentinel start
    for (int[] r : ranges) d.writeShort(r[2]);
    d.writeShort(1); // sentinel delta -> glyph 0
    for (int i = 0; i < segCount; i++) d.writeShort(0); // idRangeOffset
    d.flush();
    return out.toByteArray();
  }

  /** cmap with one Windows Unicode full (3,10) format 12 subtable. groups: {start,end,startGlyph}. */
  private static byte[] cmapFormat12(int[][] groups) throws IOException {
    int subLen = 16 + groups.length * 12;
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    DataOutputStream d = new DataOutputStream(out);
    d.writeShort(0); // version
    d.writeShort(1); // numTables
    d.writeShort(3); // platform Windows
    d.writeShort(10); // encoding Unicode full
    d.writeInt(12); // subtable offset

    d.writeShort(12); // format
    d.writeShort(0); // reserved
    d.writeInt(subLen);
    d.writeInt(0); // language
    d.writeInt(groups.length);
    for (int[] g : groups) {
      d.writeInt(g[0]);
      d.writeInt(g[1]);
      d.writeInt(g[2]);
    }
    d.flush();
    return out.toByteArray();
  }

  /** fvar table with the given axis tags (20-byte axis records). */
  private static byte[] fvar(String[] axes) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    DataOutputStream d = new DataOutputStream(out);
    d.writeShort(1); // major
    d.writeShort(0); // minor
    d.writeShort(16); // axesArrayOffset
    d.writeShort(2); // reserved
    d.writeShort(axes.length);
    d.writeShort(20); // axisSize
    d.writeShort(0); // instanceCount
    d.writeShort(0); // instanceSize
    for (String axis : axes) {
      byte[] tag = axis.getBytes(StandardCharsets.US_ASCII);
      d.write(tag, 0, 4);
      d.writeInt(0); // minValue
      d.writeInt(0); // defaultValue
      d.writeInt(0); // maxValue
      d.writeShort(0); // flags
      d.writeShort(0); // axisNameID
    }
    d.flush();
    return out.toByteArray();
  }
}
