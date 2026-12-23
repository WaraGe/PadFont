// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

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

    System.out.println("PASS: FontInspector + FontRepository JVM tests (" + checks + " checks)");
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
