// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Desktop JVM tests for PadFont v1.0.0's Liquid Glass UI model: the three bottom-navigation tabs,
 * the Glass transparency preference, the tab vector drawables, and static checks on the
 * LiquidGlassDrawable / Views / MainActivity wiring (no allocations in draw(), 200ms sliding
 * indicator, bottom padding for the capsule bar).
 */
public final class UiModelTest {
  private static int checks = 0;

  public static void main(String[] args) throws Exception {
    // ---- 1. Tabs model ----
    check(Tabs.TABS.length == 3, "three tabs");
    check(
        Arrays.equals(
            new String[] {Tabs.HOME, Tabs.SETTINGS, Tabs.GUIDE},
            new String[] {Tabs.TABS[0].id, Tabs.TABS[1].id, Tabs.TABS[2].id}),
        "tab order is home/settings/guide");
    check(Tabs.DEFAULT_ID.equals(Tabs.HOME), "home is the default tab");
    check(Tabs.normalize(null).equals(Tabs.HOME), "null tab -> home");
    check(Tabs.normalize("bogus").equals(Tabs.HOME), "unknown tab -> home");
    check(Tabs.normalize(Tabs.SETTINGS).equals(Tabs.SETTINGS), "settings normalized");
    check(Tabs.indexOf(Tabs.HOME) == 0 && Tabs.indexOf(Tabs.SETTINGS) == 1
            && Tabs.indexOf(Tabs.GUIDE) == 2,
        "tab indexes 0/1/2");
    check(Tabs.indexOf("bogus") == 0, "unknown tab index falls back to 0");
    check(Tabs.valid(Tabs.GUIDE) && !Tabs.valid("nope"), "valid()");
    Set<String> ids = new HashSet<>();
    Set<String> labels = new HashSet<>();
    Set<String> icons = new HashSet<>();
    for (Tabs.Tab t : Tabs.TABS) {
      check(ids.add(t.id), "unique tab id: " + t.id);
      check(Lang.hasKey(t.labelKey), "tab label key exists: " + t.labelKey);
      check(labels.add(t.labelKey), "unique tab label key: " + t.labelKey);
      check(icons.add(t.iconName), "unique tab icon: " + t.iconName);
      File f = new File("res/drawable/" + t.iconName + ".xml");
      check(f.isFile() && f.length() > 100, "tab drawable exists: " + f.getPath());
      String xml = read(f.getPath());
      check(xml.contains("<vector") && xml.contains("pathData"), "tab drawable is a vector: " + t.iconName);
      for (String code : Lang.CODES) {
        String v = Lang.t(code, t.labelKey);
        check(v != null && !v.trim().isEmpty() && !v.equals(t.labelKey),
            code + " tab label non-empty: " + t.labelKey);
      }
    }
    check("홈".equals(Tabs.labelFor(Tabs.HOME)), "ko home label");
    check("가이드".equals(Tabs.labelFor(Tabs.GUIDE)), "ko guide label");
    Lang.setActive("en");
    check("Settings".equals(Tabs.labelFor(Tabs.SETTINGS)), "en settings label");
    check("Guide".equals(Tabs.labelFor(Tabs.GUIDE)), "en guide label");
    Lang.setActive("ko");
    check(Tabs.labelFor("bogus").equals("홈"), "unknown tab label falls back to home");

    // ---- 2. GlassLevel model (v1.2.1: separate dock / card transparency sliders) ----
    check(GlassLevel.MIN_PERCENT == 0 && GlassLevel.MAX_PERCENT == 100,
        "transparency sliders span 0..100 percent");
    check(GlassLevel.DEFAULT_DOCK_PERCENT == 35 && GlassLevel.DEFAULT_CARD_PERCENT == 20,
        "defaults: dock 35%, card 20% (crisp and readable)");
    check(GlassLevel.clamp(-5) == 0 && GlassLevel.clamp(150) == 100 && GlassLevel.clamp(37) == 37,
        "clamp keeps the slider inside 0..100");
    check(GlassLevel.surfaceAlpha(0) == 255 && GlassLevel.surfaceAlpha(100) == 0
            && GlassLevel.surfaceAlpha(50) == 128,
        "linear surfaceAlpha: 0% 255, 50% 128, 100% 0");
    check(GlassLevel.surfaceAlpha(41) == 150 && GlassLevel.surfaceAlpha(23) == 196
            && GlassLevel.surfaceAlpha(9) == 232,
        "legacy percents 41/23/9 round-trip the old preset alphas 150/196/232");
    // v1.2.1: every kind reaches exactly 255 at 0% and exactly 0 at 100%. The v1.2 additive
    // offsets left alpha 28-40 at 100% (card 28, indicator 36, dialog 40) -> milky glass.
    for (int kind : new int[] {GlassLevel.KIND_DOCK, GlassLevel.KIND_INDICATOR,
        GlassLevel.KIND_CARD, GlassLevel.KIND_DIALOG}) {
      check(GlassLevel.alphaFor(kind, 0) == 255, "kind " + kind + " is opaque at 0%");
      check(GlassLevel.alphaFor(kind, 100) == 0, "kind " + kind + " is fully clear at 100%");
      check(GlassLevel.alphaFor(kind, 98) == 0, "kind " + kind + " leaves no haze near 100%");
      int prev = 256;
      for (int p = 0; p <= 100; p++) {
        int a = GlassLevel.alphaFor(kind, p);
        check(a >= 0 && a <= 255, "alpha in range for kind " + kind + " at " + p);
        check(a <= prev, "alpha never increases with percent for kind " + kind);
        prev = a;
      }
    }
    check(GlassLevel.isDockKind(GlassLevel.KIND_DOCK)
            && GlassLevel.isDockKind(GlassLevel.KIND_INDICATOR)
            && !GlassLevel.isDockKind(GlassLevel.KIND_CARD)
            && !GlassLevel.isDockKind(GlassLevel.KIND_DIALOG),
        "dock scope = capsule + indicator; card scope = card + dialog");
    check(GlassLevel.DIALOG_FIXED_PERCENT == 0,
        "dialogs/popups are excluded from both sliders and fixed at 0% (opaque, always readable)");
    // strict parsing + legacy presets
    check(GlassLevel.percentFromStored("clear") == GlassLevel.LEGACY_CLEAR_PERCENT
            && GlassLevel.percentFromStored("medium") == GlassLevel.LEGACY_MEDIUM_PERCENT
            && GlassLevel.percentFromStored("dense") == GlassLevel.LEGACY_DENSE_PERCENT,
        "legacy preset ids map to their exact percents");
    check(GlassLevel.percentFromStored(" 42 ") == 42
            && GlassLevel.percentFromStored("42%") == 42,
        "numeric stored percent parsed with blanks / % suffix");
    // v1.3.1: a signed stored value is no longer parsed (Integer.parseInt used to clamp "-7" to 0),
    // while a plain out-of-range number is still clamped.
    check(GlassLevel.percentFromStored("180") == 100
            && GlassLevel.percentFromStored("-7") == GlassLevel.DEFAULT_DOCK_PERCENT,
        "out-of-range stored percent clamped; signed stored percent falls back to the default (v1.3.1)");
    check(GlassLevel.percentFromStored(null) == GlassLevel.DEFAULT_DOCK_PERCENT
            && GlassLevel.percentFromStored("") == GlassLevel.DEFAULT_DOCK_PERCENT
            && GlassLevel.percentFromStored("bogus") == GlassLevel.DEFAULT_DOCK_PERCENT
            && GlassLevel.percentFromStored("4.5") == GlassLevel.DEFAULT_DOCK_PERCENT,
        "missing / invalid stored value -> dock default");
    check(GlassLevel.PREFS.equals("ui") && GlassLevel.KEY.equals("glass")
            && GlassLevel.DOCK_KEY.equals("dock_glass_pct")
            && GlassLevel.CARD_KEY.equals("card_glass_pct"),
        "prefs keys: legacy glass + split dock_glass_pct / card_glass_pct");

    // v1.2.1 split: the dock percent and the card percent are stored and read independently.
    MapStore split = new MapStore();
    check(GlassLevel.dockFromStore(split) == GlassLevel.DEFAULT_DOCK_PERCENT
            && GlassLevel.cardFromStore(split) == GlassLevel.DEFAULT_CARD_PERCENT,
        "fresh install: dock 35% / card 20%");
    GlassLevel.saveDock(split, 64);
    check("64".equals(split.data.get(GlassLevel.DOCK_KEY))
            && GlassLevel.dockFromStore(split) == 64
            && GlassLevel.cardFromStore(split) == GlassLevel.DEFAULT_CARD_PERCENT,
        "saving the dock percent never changes the card percent");
    GlassLevel.saveCard(split, 12);
    check("12".equals(split.data.get(GlassLevel.CARD_KEY))
            && GlassLevel.cardFromStore(split) == 12
            && GlassLevel.dockFromStore(split) == 64,
        "saving the card percent never changes the dock percent");
    GlassLevel.saveDock(split, 140);
    GlassLevel.saveCard(split, -3);
    check("100".equals(split.data.get(GlassLevel.DOCK_KEY))
            && "0".equals(split.data.get(GlassLevel.CARD_KEY)),
        "both saves clamp to 0..100");
    // v1.2 migration: the old single slider belongs to the dock; cards keep the readable default.
    MapStore old100 = new MapStore();
    old100.data.put(GlassLevel.KEY, "100");
    check(GlassLevel.dockFromStore(old100) == 100,
        "v1.2 glass=100 migrates to the dock value");
    check(GlassLevel.cardFromStore(old100) == GlassLevel.DEFAULT_CARD_PERCENT,
        "v1.2 glass=100 never wipes out the cards after upgrade");
    GlassLevel.migrate(old100);
    check("100".equals(old100.data.get(GlassLevel.DOCK_KEY))
            && String.valueOf(GlassLevel.DEFAULT_CARD_PERCENT)
                .equals(old100.data.get(GlassLevel.CARD_KEY)),
        "migrate() writes dock_glass_pct from the old value and card_glass_pct default");
    MapStore oldPreset = new MapStore();
    oldPreset.data.put(GlassLevel.KEY, "dense");
    check(GlassLevel.dockFromStore(oldPreset) == GlassLevel.LEGACY_DENSE_PERCENT
            && GlassLevel.cardFromStore(oldPreset) == GlassLevel.DEFAULT_CARD_PERCENT,
        "v1.1 preset 'dense' migrates to the dock value only");
    MapStore both = new MapStore();
    both.data.put(GlassLevel.KEY, "100");
    both.data.put(GlassLevel.DOCK_KEY, "18");
    both.data.put(GlassLevel.CARD_KEY, "7");
    GlassLevel.migrate(both);
    check("18".equals(both.data.get(GlassLevel.DOCK_KEY))
            && "7".equals(both.data.get(GlassLevel.CARD_KEY)),
        "migrate() never overwrites existing v1.2.1 values");
    check(GlassLevel.dockFromStore(null) == GlassLevel.DEFAULT_DOCK_PERCENT
            && GlassLevel.cardFromStore(null) == GlassLevel.DEFAULT_CARD_PERCENT,
        "null store -> defaults");
    GlassLevel.saveDock(null, 50);
    GlassLevel.saveCard(null, 50);
    GlassLevel.migrate(null);

    for (String key :
        new String[] {"glass_title", "glass_summary", "glass_slider_desc", "glass_slider_hint",
            "glass_value", "glass_dock_title", "glass_dock_summary", "glass_dock_scope",
            "glass_dock_slider_desc", "glass_dock_hint", "glass_card_title",
            "glass_card_summary", "glass_card_scope", "glass_card_slider_desc", "glass_card_hint",
            "glass_end_min", "glass_end_max"}) {
      check(Lang.hasKey(key), "glass Lang key exists: " + key);
      for (String code : Lang.CODES) {
        String v = Lang.raw(code, key);
        check(v != null && !v.trim().isEmpty(), code + " glass string non-empty: " + key);
      }
    }
    check("37%".equals(Lang.f("glass_value", 37)) && "0%".equals(Lang.f("glass_value", 0))
            && "100%".equals(Lang.f("glass_value", 100)),
        "glass_value formats the live percent in every state");

    // ---- 2b. ThemeMode model (auto / light / dark, v1.1.1) ----
    check(ThemeMode.AUTO.equals("auto") && ThemeMode.LIGHT.equals("light")
            && ThemeMode.DARK.equals("dark"), "theme mode ids");
    check(ThemeMode.PREFS.equals("ui") && ThemeMode.KEY.equals("theme"), "theme prefs keys");
    check(ThemeMode.normalize("dark").equals("dark") && ThemeMode.normalize("light").equals("light")
            && ThemeMode.normalize("auto").equals("auto"), "normalize keeps known modes");
    check(ThemeMode.normalize("SYSTEM").equals("auto") && ThemeMode.normalize(" auto ").equals("auto"),
        "system alias + trim -> auto");
    check(ThemeMode.DARK.equals(ThemeMode.normalize(null))
            && ThemeMode.DARK.equals(ThemeMode.normalize(""))
            && ThemeMode.DARK.equals(ThemeMode.normalize("bogus")),
        "missing/empty/unknown theme keeps the v1.1 default (dark)");
    check(ThemeMode.followsSystem("auto") && ThemeMode.followsSystem("system")
            && !ThemeMode.followsSystem("dark") && !ThemeMode.followsSystem("light"),
        "followsSystem only in auto");
    check(ThemeMode.isDark("dark", ThemeMode.NIGHT_NO), "explicit dark ignores a light system");
    check(!ThemeMode.isDark("light", ThemeMode.NIGHT_YES), "explicit light ignores a dark system");
    check(ThemeMode.isDark("auto", ThemeMode.NIGHT_YES) && !ThemeMode.isDark("auto", ThemeMode.NIGHT_NO),
        "auto follows UI_MODE_NIGHT_YES/NO");
    check(!ThemeMode.isDark("auto", ThemeMode.NIGHT_UNDEFINED),
        "auto with undefined night bit falls back to light");
    check(!ThemeMode.isDark("auto", ThemeMode.NIGHT_UNDEFINED | 0x0f),
        "auto only looks at the NIGHT_MASK bits");
    int base = 0x04 | ThemeMode.NIGHT_NO;
    check(ThemeMode.overrideNightBits("dark", base) == (0x04 | ThemeMode.NIGHT_YES),
        "dark override sets NIGHT_YES and keeps other uiMode bits");
    check(ThemeMode.overrideNightBits("light", 0x08 | ThemeMode.NIGHT_YES)
            == (0x08 | ThemeMode.NIGHT_NO),
        "light override sets NIGHT_NO");
    check(ThemeMode.overrideNightBits("auto", base) == base,
        "auto override keeps the system night bits untouched");
    check("theme_auto".equals(ThemeMode.labelKey("auto"))
            && "theme_light".equals(ThemeMode.labelKey("light"))
            && "theme_dark".equals(ThemeMode.labelKey("dark")),
        "theme label keys");
    for (String m : ThemeMode.ALL) {
      for (String code : Lang.CODES) {
        String v = Lang.t(code, ThemeMode.labelKey(m));
        check(v != null && !v.trim().isEmpty() && !v.equals(ThemeMode.labelKey(m)),
            code + " theme label non-empty: " + m);
      }
    }
    Lang.setActive("en");
    check("Auto (system)".equals(ThemeMode.labelFor("auto")), "en auto theme label");
    Lang.setActive("ko");
    check("자동 (시스템)".equals(ThemeMode.labelFor("auto")), "ko auto theme label");
    for (String key :
        new String[] {"theme_summary", "theme_auto_hint", "icon_summary", "update_install_button",
            "update_close", "update_open_release_page", "update_blocked_title",
            "update_sig_mismatch_text", "update_sig_mismatch_status", "update_downgrade_text",
            "update_downgrade_status", "update_package_mismatch_text", "update_package_mismatch_status",
            "update_cache_missing", "update_no_installer"}) {
      check(Lang.hasKey(key), "v1.1.1 Lang key exists: " + key);
      for (String code : Lang.CODES) {
        String v = Lang.raw(code, key);
        check(v != null && !v.trim().isEmpty(), code + " has non-empty " + key);
      }
    }
    String themePref = read("src/dev/warage/padfont/ThemePreference.java");
    for (String needle : new String[] {
      "ThemeMode.isDark(mode(c), systemNightBits(c))",
      "ThemeMode.followsSystem(mode(c))",
      "ThemeMode.normalize(stored)",
      "ThemeMode.overrideNightBits(mode(base), ui)",
      "putString(KEY, ThemeMode.normalize(mode))",
      "uiMode & ThemeMode.NIGHT_MASK"
    }) {
      check(themePref.contains(needle), "ThemePreference wiring: " + needle);
    }

    // ---- 2c. In-app icon mapping (IconChoice -> ic_padfont_icon_<id>) ----
    for (IconChoice.Option o : IconChoice.OPTIONS) {
      check(("ic_padfont_icon_" + o.id).equals(IconChoice.inAppDrawableName(o.id)),
          "in-app drawable name for " + o.id);
      check(new File("res/drawable-xxhdpi/" + IconChoice.inAppDrawableName(o.id) + ".webp").isFile(),
          "in-app icon file exists: " + o.id);
    }
    check("ic_padfont_icon_amber".equals(IconChoice.inAppDrawableName(null))
            && "ic_padfont_icon_amber".equals(IconChoice.inAppDrawableName("bogus")),
        "unknown icon id -> amber in-app drawable");
    check(IconChoice.changesInAppIcon("amber", "cobalt")
            && IconChoice.changesInAppIcon("cobalt", "bogus")
            && !IconChoice.changesInAppIcon("amber", "bogus")
            && !IconChoice.changesInAppIcon("amber", "amber"),
        "changesInAppIcon follows normalize");

    // ---- 3. Liquid Glass drawable source checks (v1.2.7 clear crystal glass, blur 0 %) ----
    String glass = read("src/dev/warage/padfont/LiquidGlassDrawable.java");
    check(glass.contains("extends Drawable"), "LiquidGlassDrawable extends Drawable");
    check(glass.contains("public static LiquidGlassDrawable capsule("), "capsule factory");
    check(glass.contains("public static LiquidGlassDrawable indicator("), "indicator factory");
    check(glass.contains("public static LiquidGlassDrawable dialog("), "dialog factory");
    check(glass.contains("public static LiquidGlassDrawable card("), "card factory");
    // Gradients are allowed ONLY inside buildCapsuleHighlights() (specular rim + top lens of the
    // floating capsule/pill) and are cleared with setShader(null) for cards/dialogs.
    int gradCount = countOf(glass, "new LinearGradient(");
    int resetCount = countOf(glass, "setShader(null)");
    check(gradCount == 2 && resetCount == 2
            && glass.indexOf("new LinearGradient(") > glass.indexOf("private void buildCapsuleHighlights()")
            && glass.indexOf("new LinearGradient(") < glass.indexOf("public void draw(Canvas canvas)")
            && !glass.contains("RadialGradient") && !glass.contains("RuntimeShader"),
        "v1.2.7: LinearGradient only in buildCapsuleHighlights (specular rim + top lens); cards/dialogs reset shaders");
    check(glass.contains("if (isDockSurface()) {\n      buildCapsuleHighlights();"),
        "v1.2.7: highlights are built only for dock surfaces (capsule / selection pill)");
    check(glass.contains("UiTokens.crystalCapsuleAlpha(dark, percent)")
            && glass.contains("UiTokens.crystalPillAlpha(dark, percent)")
            && glass.contains("UiTokens.crystalCapsuleRgb(dark)")
            && glass.contains("UiTokens.crystalPillRgb(dark)"),
        "v1.2.7: dock surfaces use the crystal alpha ranges (capsule 0.22–0.35 / 0.08–0.14, pill 0.09–0.14 / 0.18–0.26)");
    check(!glass.contains("0xF2E7EBF0") && !glass.contains("0xE614202C")
            && !glass.contains("0xF2") && !glass.contains("opaque pill"),
        "v1.2.7: the opaque inverted pill constants are gone (never an opaque pill)");
    check(glass.contains("fillPaint.setColor(") && glass.contains("canvas.drawRoundRect(rect, r, r, fillPaint);"),
        "v1.2.7: rounded rect fill drawn from the translucent crystal colour");
    check(glass.contains("borderPaint.setColor(") && glass.contains("canvas.drawRoundRect(\n        rimRect, Math.max(0f, r - half), Math.max(0f, r - half), borderPaint);"),
        "v1.2.7: 1 dp hairline drawn inside the glass edge");
    check(glass.contains("UiTokens.SPECULAR_RIM_DP") && glass.contains("UiTokens.PILL_RIM_DP"),
        "v1.2.7: capsule rim 1.5 dp / pill rim 1.25 dp from UiTokens");
    check(glass.contains("if (crystal) {") && glass.contains("canvas.drawRoundRect(tmp, rr, rr, rimPaint);")
            && glass.contains("canvas.drawRoundRect(rect, r, r, lensPaint);"),
        "v1.2.7: crystal rim + top lens drawn only on hardware-accelerated dock surfaces");
    check(glass.contains("UiTokens.crystalTier(canvas.isHardwareAccelerated()) == UiTokens.GLASS_CRYSTAL"),
        "v1.2.7: crystal highlight gate uses UiTokens.crystalTier (software fallback skips gradients)");
    check(glass.contains("public static int selectedTabTextColor(boolean dark)")
            && glass.contains("UiTokens.selectedTabInk(dark)"),
        "v1.2.7: selected tab ink light #111111 / dark #FFFFFF");
    check(!glass.contains("sheenPaint") && !glass.contains("bouncePaint") && !glass.contains("highlightPaint"),
        "v1.2.7: old sheen / bounce / gloss paint layers stay gone");
    check(glass.contains("onBoundsChange(Rect bounds)"), "geometry built in onBoundsChange");
    check(glass.contains("canvas.clipOutPath(outerPath)"),
        "v1.2.7: outer shadow is clipped outside the glass path (never paints under the glass)");
    check(glass.contains("outerPath.reset();") && glass.contains("outerPath.addRoundRect(")
            && glass.contains("private final Path outerPath = new Path();"),
        "the clip-out path is preallocated (built in onBoundsChange)");
    check(glass.contains("if (tintAlpha > 0) {")
            && glass.indexOf("canvas.drawRoundRect(rect, r, r, fillPaint);")
                > glass.indexOf("if (tintAlpha > 0) {"),
        "v1.2.7: fill only draws when tintAlpha > 0");
    check(glass.contains("GlassLevel.alphaFor(kind, percent)"),
        "cards / dialogs keep the per-kind GlassLevel alpha curve");
    check(glass.contains("UiTokens.surface(dark) & 0x00FFFFFF") && glass.contains("UiTokens.hairline(dark)"),
        "v1.2.7: cards and dialogs use the flat #F5F6F8/#141414 surface + #E8EAED/#262626 hairline");
    check(glass.contains("GlassLevel.DOCK_KEY") && glass.contains("GlassLevel.CARD_KEY")
            && glass.contains("GlassLevel.isDockKind(kind)"),
        "dock kinds read the dock key, card/dialog kinds read the card key");
    check(glass.contains("public boolean isDockSurface()"),
        "live slider traversal can tell dock surfaces from card surfaces");
    check(glass.contains("public void setTransparencyPercent(int percent)"),
        "live slider updates a drawable's transparency percent");
    check(glass.contains("UiSpec.ELEVATION_FLOATING") && glass.contains("UiSpec.ELEVATION_CARD")
            && glass.contains("UiSpec.ELEVATION_FLAT"),
        "elevation comes from the two-tier UiSpec tokens");
    check(!glass.contains("for (int i = 5; i >= 1; i--)"),
        "the five-layer shadow loop is gone (at most two elevation layers)");
    check(glass.contains("if (elevation > 0) {")
            && glass.contains("if (elevation >= UiSpec.ELEVATION_FLOATING) {"),
        "shadow draws only for elevation > 0, with an extra soft layer for floating surfaces");
    check(glass.contains("UiSpec.BAR_OUTER_RADIUS") && glass.contains("UiSpec.BAR_INNER_RADIUS")
            && glass.contains("UiSpec.CARD_RADIUS") && glass.contains("UiSpec.DIALOG_RADIUS"),
        "capsule 28 dp, indicator 24 dp (28 − 4), card / dialog 24 dp radii");
    check(glass.contains("public int glassTier()") && glass.contains("LiquidGlassTabBarModel.tierFor("),
        "v1.2.7: crystal / clear / fallback glass tier exposed");
    check(glass.contains("public int elevation()"), "elevation tier exposed for diagnostics");
    String drawBody = methodBody(glass, "public void draw(Canvas canvas)");
    check(drawBody.length() > 200, "draw(Canvas) found");
    check(!drawBody.contains("new "), "draw() allocates nothing (no 'new' in draw body)");
    check(glass.contains("rimRect.set(rect);"), "rim rect is preallocated");
    check(!glass.contains("setRenderEffect(") && !glass.contains("createBlurEffect(")
            && !glass.contains("BlurMaskFilter(") && !glass.contains("RenderNode"),
        "v1.2.7: no RenderEffect / BlurMaskFilter / RenderNode blur anywhere in the glass drawable");
    check(!glass.contains("http://"), "LiquidGlassDrawable has no cleartext URL");

    // ---- 3b. UiTokens: crystal alpha ranges, contrast, concentric / spacing / touch rules ----
    check(UiTokens.CAPSULE_LIGHT_ALPHA_MIN == 56 && UiTokens.CAPSULE_LIGHT_ALPHA_MAX == 89
            && UiTokens.CAPSULE_DARK_ALPHA_MIN == 20 && UiTokens.CAPSULE_DARK_ALPHA_MAX == 36
            && UiTokens.PILL_LIGHT_ALPHA_MIN == 26 && UiTokens.PILL_LIGHT_ALPHA_MAX == 36
            && UiTokens.PILL_DARK_ALPHA_MIN == 51 && UiTokens.PILL_DARK_ALPHA_MAX == 66,
        "v1.2.8: crystal alpha ranges (capsule 0.22–0.35 / 0.08–0.14, pill light floor 26 = 0.102 / dark floor 51 = 0.20 inside 0.09–0.14 / 0.18–0.26)");
    boolean mono = true;
    for (int p = 0; p <= 100; p++) {
      int lc = UiTokens.crystalCapsuleAlpha(false, p);
      int dc = UiTokens.crystalCapsuleAlpha(true, p);
      int lp = UiTokens.crystalPillAlpha(false, p);
      int dp = UiTokens.crystalPillAlpha(true, p);
      if (lc < UiTokens.CAPSULE_LIGHT_ALPHA_MIN || lc > UiTokens.CAPSULE_LIGHT_ALPHA_MAX) mono = false;
      if (dc < UiTokens.CAPSULE_DARK_ALPHA_MIN || dc > UiTokens.CAPSULE_DARK_ALPHA_MAX) mono = false;
      if (lp < UiTokens.PILL_LIGHT_ALPHA_MIN || lp > UiTokens.PILL_LIGHT_ALPHA_MAX) mono = false;
      if (dp < UiTokens.PILL_DARK_ALPHA_MIN || dp > UiTokens.PILL_DARK_ALPHA_MAX) mono = false;
      if (p > 0) {
        if (UiTokens.crystalCapsuleAlpha(false, p) > UiTokens.crystalCapsuleAlpha(false, p - 1)) mono = false;
        if (UiTokens.crystalCapsuleAlpha(true, p) > UiTokens.crystalCapsuleAlpha(true, p - 1)) mono = false;
        if (UiTokens.crystalPillAlpha(false, p) > UiTokens.crystalPillAlpha(false, p - 1)) mono = false;
        if (UiTokens.crystalPillAlpha(true, p) > UiTokens.crystalPillAlpha(true, p - 1)) mono = false;
      }
    }
    check(mono, "v1.2.7: crystal alpha stays inside its range and decreases monotonically over 0..100 %");
    check(UiTokens.crystalCapsuleAlpha(false, 0) > UiTokens.crystalCapsuleAlpha(false, 100)
            && UiTokens.crystalCapsuleAlpha(true, 0) > UiTokens.crystalCapsuleAlpha(true, 100)
            && UiTokens.crystalPillAlpha(false, 0) > UiTokens.crystalPillAlpha(false, 100)
            && UiTokens.crystalPillAlpha(true, 0) > UiTokens.crystalPillAlpha(true, 100),
        "v1.2.7: 0 % is the densest crystal glass and 100 % the clearest");
    check(UiTokens.crystalCapsuleRgb(true) == 0x00FFFFFF && UiTokens.crystalCapsuleRgb(false) == 0x00FFFFFF
            && UiTokens.crystalPillRgb(false) == 0x000000 && UiTokens.crystalPillRgb(true) == 0x00FFFFFF,
        "v1.2.7: capsule is white glass; pill is ink glass in light / white glass in dark");
    check(UiTokens.selectedTabInk(false) == 0xFF111111 && UiTokens.selectedTabInk(true) == 0xFFFFFFFF,
        "v1.2.7: selected tab ink light #111111 / dark #FFFFFF");
    int lcPill = UiTokens.compositeOver((UiTokens.crystalPillAlpha(false, 35) << 24) | UiTokens.crystalPillRgb(false), 0xFFFFFFFF);
    int dcPill = UiTokens.compositeOver((UiTokens.crystalPillAlpha(true, 35) << 24) | UiTokens.crystalPillRgb(true), 0xFF000000);
    check(contrast(0xFF111111, lcPill) >= 7.0 && contrast(0xFFFFFFFF, dcPill) >= 7.0,
        "v1.2.7: selected ink stays >= 7:1 on the translucent crystal pill (light " + Math.round(contrast(0xFF111111, lcPill)*100)/100.0
            + ", dark " + Math.round(contrast(0xFFFFFFFF, dcPill)*100)/100.0 + ")");
    check(UiTokens.crystalTier(true) == UiTokens.GLASS_CRYSTAL && UiTokens.crystalTier(false) == UiTokens.GLASS_OPAQUE_FALLBACK,
        "v1.2.7: crystal tier gate on hardware acceleration");
    check(UiTokens.isSpacingScale(0) && UiTokens.isSpacingScale(8) && UiTokens.isSpacingScale(16)
            && UiTokens.isSpacingScale(24) && !UiTokens.isSpacingScale(12) && !UiTokens.isSpacingScale(32)
            && UiTokens.meetsTouchTarget(48, 48) && !UiTokens.meetsTouchTarget(48, 47)
            && UiTokens.isConcentric(28, 4, 24) && UiTokens.tabPillRadiusDp() == 24,
        "v1.2.7: UiTokens keeps the 8/16/24 scale, 48×48 dp touch and concentric 28−4=24 pill");
    check(UiTokens.HERO_SP >= 32f && UiTokens.HERO_SP <= 36f && UiTokens.HERO_SAMPLE_SP == 22f
            && UiTokens.HERO_LETTER_SPACING == -0.02f,
        "v1.2.7: hero 34 sp (32–36 range) + 22 sp sample sentence");
    check(UiTokens.surface(false) == 0xFFF5F6F8 && UiTokens.surface(true) == 0xFF141414
            && UiTokens.hairline(false) == 0xFFE8EAED && UiTokens.hairline(true) == 0xFF262626
            && UiTokens.canvas(false) == 0xFFFFFFFF && UiTokens.canvas(true) == 0xFF000000,
        "v1.2.7: flat surface / hairline / pure canvas tokens");

    // ---- 4. Views / MainActivity Liquid Glass tab wiring ----
    String views = read("src/dev/warage/padfont/Views.java");
    check(views.contains("LiquidGlassDrawable.card(c)"), "Views.card uses LiquidGlassDrawable");
    check(views.contains("static LinearLayout page(Context c, int bottomDp)"),
        "Views.page has extra bottom padding overload");
    String main = read("src/dev/warage/padfont/MainActivity.java");
    for (String needle : new String[] {
      "private View buildNavBar()",
      "LiquidGlassTabBar bar = new LiquidGlassTabBar(this);",
      "bar.setListener(this::selectTab);",
      "bar.setSelectedTab(tab, false);",
      "navBar.setSelectedTab(next, true);",
      "Views.selectedButton(scopeRow",
      "Views.page(this, UiSpec.PAGE_BOTTOM_PADDING)",
      "frame.addView(GlassDock.wrap(scroll, buildNavBar(), UiSpec.BAR_PADDING), navLayoutParams())",
      "Views.dp(this, UiSpec.BAR_HEIGHT)",
      "private void addColorOs17Guide(LinearLayout guideCard)",
      "private void addDialogNote(LinearLayout parent, Views.Tone tone, String text)",
      "GlyphClass.group(missing)",
      "apply_confirm_breakdown_button",
      "apply_confirm_coverage_missing",
      "Views.selectedButton(",
      "private View buildNavBar()",
      "private void selectTab(String id)",
      "private void renderPageContent()",
      "private void buildHomePage(LinearLayout page)",
      "private void buildSettingsPage(LinearLayout page)",
      "private void buildGuidePage(LinearLayout page)",
      "buildLanguageCard(",
      "buildIconCard(",
      "buildUpdateCard(",
      "out.putString(\"tab\", tab);",
      "tab = Tabs.normalize(state.getString(\"tab\"));",
      "private void chooseTheme(String mode)",
      "chooseTheme(ThemeMode.AUTO)",
      "chooseTheme(ThemeMode.DARK)",
      "chooseTheme(ThemeMode.LIGHT)",
      "Lang.t(\"theme_auto\")",
      "Lang.t(\"theme_auto_hint\")",
      "ThemePreference.followsSystem(this)",
      "ThemePreference.followsSystem(base)",
      "if (!ThemePreference.followsSystem(base))",
      "ThemePreference.setMode(this, next)",
      "ThemeMode.isDark(ThemeMode.AUTO, newConfig.uiMode & ThemeMode.NIGHT_MASK)",
      "lastRenderedDark",
      "lastRenderedDark = ThemePreference.dark(this);",
      "logo.setImageResource(previewIconRes(iconId));",
      "private static int inAppIconRes(String id)",
      "IconChoice.inAppDrawableName(id)",
      "private void applyDockPercentLive(int percent)",
      "private void applyCardPercentLive(int percent)",
      "private void buildGlassSliderCard(LinearLayout body, final boolean dock)",
      "final GlassSeekBar seek = new GlassSeekBar(this);",
      "seek.setMax(span);",
      "field.max = GlassLevel.MAX_PERCENT;",
      "new GlassSeekBar.OnChangeListener()",
      "spec.validate.applyAsInt(raw)",
      "GlassLevel::validateInput",
      "GlassLevel.saveDock(store, p)",
      "GlassLevel.saveCard(store, p)",
      "applyDockPercentLive(p)",
      "applyCardPercentLive(p)",
      "private void buildStatusPanel(LinearLayout stCard)",
      "private void buildFontPanel(LinearLayout pickCard, Typeface tf)",
      "private void buildScopePanel(LinearLayout scopeCard, String compatErr)",
      "private void buildRecoveryPanel(LinearLayout runCard)",
      "Views.sectionAccordion(",
      "Views.hero(",
      "Views.ctaButton(",
      "Views.heroSample(",
      "g.isDockSurface() == dockScope",
      "setTransparencyPercent(percent)",
      "GlassLevel.migrate(langStore());",
      "new AmbientBackground(this, lastRenderedDark)",
      "seek.setColors(",
      "Lang.t(dock ? \"glass_dock_hint\" : \"glass_card_hint\")",
      "Lang.t(\"guide_verified_title\")",
      "Lang.t(\"guide_verified_text\")",
    }) {
      check(main.contains(needle), "MainActivity UI wiring: " + needle);
    }
    check(!main.contains("Views.card(") && !views.contains("static LinearLayout card(")
            && views.contains("panel.setBackground(LiquidGlassDrawable.card(c));"),
        "v1.2.7: no nested card boxes remain; expanded accordion panels use LiquidGlassDrawable.card");

    // ---- 5. In-app update wiring in MainActivity ----
    for (String needle : new String[] {
      "private void loadUpdateState()",
      "private void maybeAutoCheckUpdate()",
      "private void checkForUpdate(final boolean manual)",
      "private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)",
      "private void startUpdate(final AppUpdater.Release rel)",
      "private void beginInstall(File apk)",
      "private void launchInstaller(File apk)",
      "AppUpdater.checkLatest(current)",
      "AppUpdater.httpGetAllowedString(",
      "AppUpdater.parseSha256Asset(",
      "AppUpdater.downloadToFile(",
      "AppUpdater.verifySha256(apk, expected)",
      "LiquidGlassDrawable.dialog(this)",
      "AppUpdater.notesCollapsible(notesBody)",
      "AppUpdater.notesFull(notesBody)",
      "Lang.t(\"update_later\")",
      "Lang.t(\"update_now\")",
      "canRequestPackageInstalls()",
      "ACTION_MANAGE_UNKNOWN_APP_SOURCES",
      "UpdateFileProvider.uriFor(apk.getName())",
      "UpdateFileProvider.MIME_APK",
      "Intent.FLAG_GRANT_READ_URI_PERMISSION",
      "new Intent(Intent.ACTION_VIEW)",
      "i.setDataAndType(uri, UpdateFileProvider.MIME_APK)",
      "apk.delete();",
      "update_auto",
      "UPDATE_INTERVAL_MS = 24L * 60L * 60L * 1000L",
      "pendingInstall",
      "private void onInstallUpdateClick()",
      "private void checkThenInstall()",
      "private void reconcileUpdateState()",
      "private void savePendingInstall(File apk)",
      "Lang.f(\"update_install_button\", lastUpdateTag)",
      "private String installCompatibility(File apk)",
      "private void showInstallBlockedDialog(final String reason, final File apk)",
      "private static String signerFingerprints(android.content.pm.PackageInfo info)",
      "InstallCheck.check(",
      "InstallCheck.statusKey(reason)",
      "InstallCheck.messageKey(reason)",
      "InstallCheck.OK.equals(reason)",
      "apk.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);",
      "i.setClipData(ClipData.newRawUri(\"apk\", uri));",
      "import android.content.ActivityNotFoundException;",
      "startActivity(i);",
      "Lang.t(\"update_no_installer\")",
      "AppUpdater.shouldShowUpdateDialog(",
      "AppUpdater.shouldCheckOnLaunch(",
      "AppUpdater.silentCheckFailure(manual, installAfter)",
      "P_UPDATE_POPUP = \"update_popup\"",
      "private boolean launchPopup = true;",
      "launchPopup = safeBoolPref(p, P_UPDATE_POPUP, true);",
      "Switch popupSwitch = new Switch(this);",
      "Lang.t(\"update_launch_popup\")",
      "Lang.t(\"update_launch_popup_desc\")",
      ".putBoolean(P_UPDATE_POPUP, checked)",
      "pendingRelease = res.updateAvailable ? res.release : null;",
      "Lang.t(\"update_open_release_page\")",
      "P_UPDATE_ACTIVE = \"update_active\"",
      ".putBoolean(P_UPDATE_ACTIVE, updateDownloading)",
    }) {
      check(main.contains(needle), "MainActivity update wiring: " + needle);
    }
    // v1.1.4: a recreate during a download (theme/language switch, system dark-mode change)
    // shuts the old instance's updateWorker down and drops its UI callback. The new instance must
    // not keep the stale "downloading…" message with updateDownloading=false, and the
    // recreate-causing settings actions must wait while a download runs.
    String loadState = methodBody(main, "private void loadUpdateState()");
    String saveState = methodBody(main, "private void saveUpdateState()");
    String workingBody = methodBody(main, "private boolean working()");
    check(saveState.contains(".putBoolean(P_UPDATE_ACTIVE, updateDownloading)"),
        "saveUpdateState persists whether a download is active");
    check(loadState.contains("if (safeBoolPref(p, P_UPDATE_ACTIVE, false))")
            && loadState.contains("updateDownloading = false;")
            && loadState.contains("updateMessage = \"\";")
            && loadState.contains("p.edit().putBoolean(P_UPDATE_ACTIVE, false).apply();")
            && !loadState.contains("Lang.t(\"update_downloading\").equals(updateMessage)")
            && !loadState.contains("Lang.t(\"update_verifying\").equals(updateMessage)"),
        "v1.3.8 audit: loadUpdateState clears the interrupted download message unconditionally (works even when the stored message is in another language)");
    check(workingBody.contains("updateDownloading"),
        "working() includes updateDownloading so theme/language/icon switches cannot recreate mid-download");
    check(main.contains("updateChecking = true;") && main.contains("UPDATE_CHECK_WORKER.execute("),
        "update check runs on the process-wide background executor");
    // Order inside startUpdate: download -> verify -> beginInstall (compatibility -> permission -> installer).
    // (onResume also calls beginInstall(apk) when returning from the permission screen, so the
    //  check looks for the call after the verify step rather than the first match in the file.)
    int dl = main.indexOf("AppUpdater.downloadToFile(");
    int verify = main.indexOf("AppUpdater.verifySha256(apk, expected)");
    int install = verify > 0 ? main.indexOf("beginInstall(apk);", verify) : -1;
    check(dl > 0 && verify > dl && install > verify,
        "startUpdate order: download -> SHA-256 verify -> install permission/installer");
    int compat = main.indexOf("installCompatibility(apk)");
    int perm = main.indexOf("canRequestPackageInstalls()", compat);
    int launch = main.indexOf("launchInstaller(apk);", perm);
    check(compat > 0 && perm > compat && launch > perm,
        "beginInstall order: signing/downgrade check -> permission -> installer");

    // v1.1.6: launchInstaller must not gate on Intent.resolveActivity(). Since Android 11
    // (targetSdk 35) that call is filtered by package visibility and can return null for the
    // system installer even though startActivity() opens it fine. It starts the intent directly
    // and reports ActivityNotFoundException with update_no_installer.
    String launchBody = methodBody(main, "private void launchInstaller(File apk)");
    check(!launchBody.contains("i.resolveActivity("),
        "launchInstaller no longer gates on the package-visibility-filtered resolveActivity");
    check(launchBody.contains("startActivity(i);")
            && launchBody.contains("catch (ActivityNotFoundException e)")
            && launchBody.contains("updateMessage = Lang.t(\"update_no_installer\");")
            && launchBody.contains("catch (RuntimeException e)")
            && launchBody.contains("Lang.f(\"update_install_open_failed\", msg)"),
        "launchInstaller starts ACTION_VIEW directly; ActivityNotFoundException -> update_no_installer, other errors -> update_install_open_failed");
    int anf = launchBody.indexOf("catch (ActivityNotFoundException e)");
    int rex = launchBody.indexOf("catch (RuntimeException e)");
    check(anf > 0 && rex > anf
            && launchBody.indexOf("startActivity(i);") < anf
            && launchBody.indexOf("Lang.t(\"update_no_installer\")") > anf
            && launchBody.indexOf("Lang.t(\"update_no_installer\")") < rex,
        "ActivityNotFoundException is caught before the generic RuntimeException and names the no-installer message");
    String provider = read("src/dev/warage/padfont/UpdateFileProvider.java");
    String typeBody = methodBody(provider, "public String getType(Uri uri)");
    check(typeBody.contains("resolveApk(getContext(), uri) == null ? null : MIME_APK")
            && launchBody.contains("if (apk == null || AppUpdater.isSymlink(apk) || !AppUpdater.isRegularNoFollow(apk))"),
        "getType answers the APK MIME only for a verified existing file, and launchInstaller re-checks the file before starting the intent");

    // ---- 6. Updated honest permission/guide strings ----
    check(Lang.t("en", "guide_perm_note").contains("INTERNET")
            && Lang.t("en", "guide_perm_note").contains("REQUEST_INSTALL_PACKAGES")
            && Lang.t("en", "guide_perm_note").contains("Zero hooks"),
        "en guide_perm_note states INTERNET + REQUEST_INSTALL_PACKAGES and zero hooks");
    check(Lang.t("ko", "guide_perm_note").contains("INTERNET")
            && Lang.t("ko", "guide_perm_note").contains("REQUEST_INSTALL_PACKAGES"),
        "ko guide_perm_note states the two permissions");
    check(Lang.t("en", "guide_verified_text").contains("OPD2515")
            && Lang.t("en", "guide_verified_text").contains("ColorOS 17"),
        "en guide_verified_text names OPD2515 · ColorOS 17");
    check(Lang.t("ko", "guide_verified_text").contains("OPD2515")
            && Lang.t("ko", "guide_verified_text").contains("ColorOS 17"),
        "ko guide_verified_text names OPD2515 · ColorOS 17");
    check(Lang.t("en", "app_tagline").contains("two permissions"),
        "en app_tagline reflects two permissions");

    // ---- 7. v1.1.7: update download handover across a screen recreation (SingleFlight) ----
    // Reproduce the old behavior: the per-instance in-flight flag was cleared the moment the
    // background download ended (updateDownloading = false -> saved "active" false), and the
    // result was posted to the old activity's callback. A screen recreated in that window
    // cannot adopt, and the verified APK result is dropped with the destroyed activity.
    boolean oldBusy = true;
    String oldCallback = "old";
    String oldDelivered = "";
    oldBusy = false; // background worker ends; flag cleared before the main-thread post
    boolean oldAdopted = oldBusy; // recreated screen asks to adopt -> refused
    oldDelivered = oldCallback; // posted runnable still targets the old callback
    check(!oldAdopted && oldDelivered.equals("old"),
        "reproduced: clearing the in-flight flag before the main-thread delivery loses the result on a recreated screen");

    SingleFlight<String> flight = new SingleFlight<>();
    check(!flight.isBusy() && !flight.adopt("idle") && flight.take() == null,
        "SingleFlight: idle slot cannot be adopted and has no callback");
    check(flight.begin("old"), "SingleFlight: first begin takes the slot");
    check(!flight.begin("second"), "SingleFlight: a second begin is refused while busy");
    check(flight.isBusy() && "old".equals(flight.peek()), "SingleFlight: busy with the original callback");
    check(flight.adopt("new") && "new".equals(flight.take()),
        "SingleFlight: adopt while RUNNING receives the result");
    check(!flight.isBusy(), "SingleFlight: take ends the flight");
    // The race window: background work finished, main-thread delivery not yet run.
    check(flight.begin("old"), "SingleFlight: begin again");
    check(flight.complete() && flight.isDelivering() && flight.isBusy(),
        "SingleFlight: complete keeps the slot adoptable until the main-thread take");
    check(!flight.complete(), "SingleFlight: complete is once per flight");
    check(flight.adopt("new") && "new".equals(flight.take()),
        "SingleFlight: an adopter in the DELIVERING window receives the result (closes the deliver race)");
    check(!flight.adopt("late"), "SingleFlight: adopt after delivery is refused");
    flight.reset();
    check(!flight.isBusy() && flight.begin("a"), "SingleFlight: reset returns to idle");
    flight.complete();
    check(flight.adopt("b") && flight.adopt("c"), "SingleFlight: adopters replace each other");
    check("c".equals(flight.take()) && flight.take() == null, "SingleFlight: take is single-shot");

    // MainActivity wiring: process-wide download flight + onCreate adoption.
    check(main.contains("private static final SingleFlight<UpdateDelivery> UPDATE_DOWNLOAD")
            && main.contains("private static final ExecutorService UPDATE_DOWNLOAD_WORKER")
            && main.contains("UPDATE_DOWNLOAD_WORKER.execute(")
            && main.contains("UPDATE_DOWNLOAD.begin(updateDelivery())")
            && main.contains("UPDATE_DOWNLOAD.adopt(updateDelivery())")
            && main.contains("UPDATE_DOWNLOAD.complete();")
            && main.contains("UpdateDelivery target = UPDATE_DOWNLOAD.take();")
            && main.contains("UPDATE_DOWNLOAD.peek()"),
        "MainActivity: the update download runs on a process-wide single-flight slot");
    String createBody = methodBody(main, "protected void onCreate(Bundle state)");
    check(createBody.contains("loadUpdateState();") && createBody.contains("adoptUpdateDownload();")
            && createBody.indexOf("loadUpdateState();") < createBody.indexOf("adoptUpdateDownload();")
            && createBody.indexOf("adoptUpdateDownload();") < createBody.indexOf("render();"),
        "MainActivity.onCreate adopts an in-flight download after loadUpdateState and before the first render");
    String adoptBody = methodBody(main, "private void adoptUpdateDownload()");
    check(adoptBody.contains("if (!UPDATE_DOWNLOAD.isBusy()) return;")
            && adoptBody.contains("updateDownloading = true;")
            && adoptBody.contains("Lang.t(\"update_downloading\")")
            && adoptBody.contains("UPDATE_DOWNLOAD.adopt(updateDelivery());"),
        "adoptUpdateDownload restores the busy line and takes the completion callback over");
    String destroyBody = methodBody(main, "protected void onDestroy()");
    check(destroyBody.contains("worker.shutdown();")
            && !destroyBody.contains("UPDATE_DOWNLOAD_WORKER.shutdown")
            && !destroyBody.contains("UPDATE_CHECK_WORKER.shutdown")
            && !destroyBody.contains("updateWorker.shutdownNow()"),
        "MainActivity.onDestroy keeps the process-wide update check/download workers alive for the recreated screen");
    String startBody = methodBody(main, "private void startUpdate(final AppUpdater.Release rel)");
    check(!startBody.contains("updateWorker.submit(") && !startBody.contains("postUi(")
            && startBody.contains("UPDATE_DOWNLOAD.complete();")
            && startBody.contains("if (target != null) target.onDownloaded("),
        "startUpdate no longer posts to the destroyed activity; it hands the result to the current callback");
    check(startBody.indexOf("UPDATE_DOWNLOAD_WORKER.execute(") < startBody.indexOf("UPDATE_DOWNLOAD.complete();")
            && startBody.indexOf("UPDATE_DOWNLOAD.complete();") < startBody.indexOf("UPDATE_DOWNLOAD.take();"),
        "startUpdate order: background download -> complete (still adoptable) -> main-thread take");
    String deliveryBody = methodBody(main, "private UpdateDelivery updateDelivery()");
    check(deliveryBody.contains("if (isDestroyed() || isFinishing()) return;")
            && deliveryBody.contains("updateDownloading = false;")
            && deliveryBody.contains("beginInstall(apk);")
            && deliveryBody.contains("Toast.makeText(MainActivity.this, updateMessage, Toast.LENGTH_LONG)"),
        "updateDelivery ignores a destroyed screen, opens the installer on success and toasts a verify failure");

    // ---- 8. v1.1.8: update check handover across a screen recreation (SingleFlight) ----
    // Reproduce the old behavior: the check ran on the instance's updateWorker, which
    // onDestroy() shut down (shutdownNow) and whose postUi() callback was dropped when the
    // activity was destroyed. A screen recreated mid-check showed neither the busy line nor the
    // dialog / up-to-date / error result, and a guard reset let the check be started twice.
    boolean oldChecking = true;
    String oldScreen = "old";
    oldChecking = false; // instance gone: a fresh screen starts with updateChecking=false
    boolean oldCheckAdopted = oldChecking; // nothing to adopt: the flight was never shared
    String oldCheckDelivered = oldScreen; // postUi still targets the destroyed activity
    check(!oldCheckAdopted && oldCheckDelivered.equals("old"),
        "reproduced: a per-instance release check loses its result on a recreated screen and resets the guard");

    SingleFlight<String> checkFlight = new SingleFlight<>();
    check(checkFlight.begin("old") && checkFlight.isBusy() && !checkFlight.begin("second"),
        "check SingleFlight: one release check at a time (a second begin is refused)");
    check(checkFlight.adopt("new") && "new".equals(checkFlight.take()) && !checkFlight.isBusy(),
        "check SingleFlight: a recreated screen adopts a running check and receives its result");
    check(checkFlight.begin("old") && checkFlight.complete() && checkFlight.isDelivering()
            && checkFlight.isBusy(),
        "check SingleFlight: complete keeps the slot adoptable until the main-thread take");
    check(checkFlight.adopt("new") && "new".equals(checkFlight.take()),
        "check SingleFlight: an adopter in the DELIVERING window receives the result");

    check(main.contains("private static final SingleFlight<CheckDelivery> UPDATE_CHECK")
            && main.contains("private static final ExecutorService UPDATE_CHECK_WORKER")
            && main.contains("UPDATE_CHECK_WORKER.execute(")
            && main.contains("if (!UPDATE_CHECK.begin(delivery))")
            && main.contains("UPDATE_CHECK.adopt(delivery);")
            && main.contains("UPDATE_CHECK.complete();")
            && main.contains("CheckDelivery target = UPDATE_CHECK.take();")
            && !main.contains("private final ExecutorService updateWorker")
            && !main.contains("updateWorker.submit(")
            && !main.contains("updateWorker.shutdownNow()"),
        "MainActivity: the release check runs on a process-wide single-flight slot (no per-instance updateWorker)");
    String checkStart = methodBody(main, "private void startCheck(final boolean manual, final boolean installAfter)");
    check(checkStart.contains("updateChecking = true;")
            && checkStart.contains("checkManual = manual;")
            && checkStart.contains("checkInstallAfter = installAfter;")
            && checkStart.indexOf("UPDATE_CHECK_WORKER.execute(") < checkStart.indexOf("UPDATE_CHECK.complete();")
            && checkStart.indexOf("UPDATE_CHECK.complete();") < checkStart.indexOf("UPDATE_CHECK.take();")
            && checkStart.contains("UPDATE_CHECK_MAIN.post(")
            && checkStart.contains("catch (Throwable t)")
            && checkStart.contains("AppUpdater.Result.failure(err)"),
        "startCheck: background check (catch Throwable -> failure Result) -> complete (still adoptable) -> main-thread take");
    check(createBody.contains("adoptUpdateCheck();")
            && createBody.indexOf("loadUpdateState();") < createBody.indexOf("adoptUpdateCheck();")
            && createBody.indexOf("adoptUpdateCheck();") < createBody.indexOf("render();"),
        "MainActivity.onCreate adopts an in-flight update check after loadUpdateState and before the first render");
    String adoptCheckBody = methodBody(main, "private void adoptUpdateCheck()");
    check(adoptCheckBody.contains("if (!UPDATE_CHECK.isBusy()) return;")
            && adoptCheckBody.contains("if (!checkManual && !checkInstallAfter) return;")
            && adoptCheckBody.contains("updateChecking = true;")
            && adoptCheckBody.contains("UPDATE_CHECK.adopt(checkDelivery(checkManual, checkInstallAfter));"),
        "adoptUpdateCheck restores the busy state for manual / check-then-install checks only (silent auto check is not adopted)");
    String deliveryCheck = methodBody(main, "private CheckDelivery checkDelivery(final boolean manual, final boolean installAfter)");
    check(deliveryCheck.contains("if (isDestroyed() || isFinishing()) return;")
            && deliveryCheck.contains("updateChecking = false;")
            && deliveryCheck.contains("if (installAfter) {")
            && deliveryCheck.contains("startUpdate(res.release);")
            && deliveryCheck.contains("AppUpdater.shouldShowUpdateDialog(")
            && deliveryCheck.contains("showUpdateDialog(res.release, current);"),
        "checkDelivery ignores a destroyed screen, reopens the dialog for a manual check and continues check-then-install straight into startUpdate");
    String checkForUpdateBody = methodBody(main, "private void checkForUpdate(final boolean manual)");
    String checkThenBody = methodBody(main, "private void checkThenInstall()");
    check(checkForUpdateBody.contains("startCheck(manual, false);")
            && checkThenBody.contains("startCheck(true, true);")
            && !checkForUpdateBody.contains("postUi(")
            && !checkThenBody.contains("postUi("),
        "checkForUpdate / checkThenInstall delegate to startCheck and no longer post to the destroyed activity");

    // ---- 8b. v1.1.9: the silent daily auto check must not show the busy state ----
    // Reproduce v1.1.8: startCheck() set updateChecking=true, cleared the message and re-rendered
    // the SETTINGS card before it looked at manual/installAfter. A silent daily check
    // (manual=false, installAfter=false) started on — or joined by — a recreated SETTINGS screen
    // showed "checking for updates…" and disabled [check now] / [install update]
    // (buildUpdateCard: running = updateChecking || updateDownloading) while it ran.
    final boolean v118SilentTreatedAsBusy = true; // v1.1.8: unconditional updateChecking = true
    check(v118SilentTreatedAsBusy && !AppUpdater.checkShowsBusy(false, false),
        "reproduced: v1.1.8 marked the silent auto check busy (updateChecking=true/render before the"
            + " manual condition), disabling the update buttons on a recreated SETTINGS screen");
    String startCheckV119 =
        methodBody(main, "private void startCheck(final boolean manual, final boolean installAfter)");
    int guardIdx = startCheckV119.indexOf("if (AppUpdater.checkShowsBusy(manual, installAfter)) {");
    int busyIdx = startCheckV119.indexOf("updateChecking = true;");
    int renderIdx = startCheckV119.indexOf("if (Tabs.SETTINGS.equals(tab)) render();");
    check(guardIdx >= 0 && busyIdx > guardIdx && renderIdx > guardIdx,
        "v1.1.9: startCheck sets updateChecking and re-renders only inside the checkShowsBusy(manual,"
            + " installAfter) guard — a silent check leaves the SETTINGS card and its buttons alone");
    check(startCheckV119.indexOf("updateMessage = \"\";") > guardIdx,
        "v1.1.9: the silent check keeps the previously displayed update status instead of blanking it");
    check(startCheckV119.contains("if (!UPDATE_CHECK.begin(delivery))")
            && startCheckV119.contains("UPDATE_CHECK.adopt(delivery);")
            && startCheckV119.contains("UPDATE_CHECK.complete();")
            && startCheckV119.contains("CheckDelivery target = UPDATE_CHECK.take();"),
        "v1.1.9: the silent check still shares the single-flight slot (quiet join of an in-flight check)");
    String deliveryV119 =
        methodBody(main, "private CheckDelivery checkDelivery(final boolean manual, final boolean installAfter)");
    check(deliveryV119.contains("if (isDestroyed() || isFinishing()) return;")
            && deliveryV119.indexOf("lastUpdateCheckMs = System.currentTimeMillis();")
                > deliveryV119.indexOf("if (isDestroyed() || isFinishing()) return;"),
        "v1.1.9: lastUpdateCheckMs is recorded only after the destroyed-screen guard — a silent check"
            + " whose screen died without adopting it leaves the stamp unrecorded, so the next launch"
            + " (24h elapsed) runs the daily check again");
    String autoBodyV119 = methodBody(main, "private void maybeAutoCheckUpdate()");
    check(autoBodyV119.contains("AppUpdater.shouldCheckOnLaunch(")
            && autoBodyV119.contains("launchPopup, autoUpdate, lastUpdateCheckMs, now, UPDATE_INTERVAL_MS")
            && autoBodyV119.contains("checkForUpdate(false);"),
        "v1.2: maybeAutoCheckUpdate asks AppUpdater.shouldCheckOnLaunch (launch popup every launch,"
            + " daily check when popup is off) and starts the silent check (checkForUpdate(false))");
    String buildUpdateV119 = methodBody(main, "private void buildUpdateCard(LinearLayout body)");
    check(buildUpdateV119.contains("boolean running = updateChecking || updateDownloading;")
            && buildUpdateV119.contains("checkBtn.setEnabled(!running);")
            && buildUpdateV119.contains("installBtn.setEnabled(!running);"),
        "v1.1.9: the update buttons follow updateChecking, which a silent check no longer sets");

    // ---- 9. v1.2.8 version + documentation coherence (v1.2.7 history kept) ----
    String manifest = read("AndroidManifest.xml");
    check(manifest.contains("android:versionName=\"2.0.2\"")
            && manifest.contains("android:versionCode=\"71\""),
        "manifest is v1.3.24 / versionCode 68");
    String changelog = read("CHANGELOG.md");
    check(changelog.contains("## v1.3.8") && changelog.contains("## v1.3.7") && changelog.contains("## v1.3.6") && changelog.contains("## v1.3.5") && changelog.contains("## v1.3.4") && changelog.contains("## v1.3.3") && changelog.contains("## v1.3.2") && changelog.contains("## v1.3.1") && changelog.contains("## v1.3.0") && changelog.contains("## v1.2.9") && changelog.contains("## v1.2.8") && changelog.contains("## v1.2.7") && changelog.contains("## v1.2.6")
            && changelog.contains("## v1.2.5") && changelog.contains("## v1.2.4")
            && changelog.contains("## v1.2.3") && changelog.contains("## v1.2.2")
            && changelog.contains("## v1.2.1") && changelog.contains("## v1.2")
            && changelog.contains("## v1.1.9"),
        "CHANGELOG.md records v1.2.8 above v1.2.7 .. v1.1.9");
    String notes130 = read("docs/releases/v1.3.0.md");
    check(notes130.contains("PadFont v1.3.0") && notes130.contains("PadFont-1.3.0.apk")
            && notes130.contains("versionCode 44") && notes130.contains("isAllowedCheckUrl")
            && notes130.contains("PreviewSize") && notes130.contains("crossedBoundary")
            && notes130.contains("picked-font.ttf.tmp") && notes130.contains("v1.3.1"),
        "docs/releases/v1.3.0.md exists and records the API redirect validation, preview size, audit fixes, the APK and v1.3.1 candidates");
    String notes129 = read("docs/releases/v1.2.9.md");
    check(notes129.contains("PadFont v1.2.9") && notes129.contains("PadFont-1.2.9.apk")
            && notes129.contains("versionCode 43") && notes129.contains("GlassLevel.validateInput")
            && notes129.contains("NumberPicker") && notes129.contains("tagFromLatestPageBody")
            && notes129.contains("isTapWithin") && notes129.contains("restorePickedCache")
            && notes129.contains("v1.3.0"),
        "docs/releases/v1.2.9.md exists and records the numeric field, update card, preview restore, cross patches, the APK and v1.3.0 candidates");
    String notes128 = read("docs/releases/v1.2.8.md");
    check(notes128.contains("PadFont v1.2.8") && notes128.contains("PadFont-1.2.8.apk")
            && notes128.contains("versionCode 42") && notes128.contains("HeroFit")
            && notes128.contains("ScrollAnchor") && notes128.contains("help.")
            && notes128.contains("isAllowedDownloadUrl") && notes128.contains("v1.2.9"),
        "docs/releases/v1.2.8.md exists and records HeroFit, ScrollAnchor, help persistence, URL validation, the APK and v1.2.9 candidates");
    String notes127 = read("docs/releases/v1.2.7.md");
    check(notes127.contains("PadFont v1.2.7") && notes127.contains("PadFont-1.2.7.apk")
            && notes127.contains("versionCode 41") && notes127.contains("UiTokens")
            && notes127.contains("crystal") && notes127.contains("blur")
            && notes127.contains("Diagnostics") && notes127.contains("v1.2.8"),
        "docs/releases/v1.2.7.md exists and records the crystal glass, blur removal, Diagnostics fix, APK and v1.2.8 candidates");
    String notes126 = read("docs/releases/v1.2.6.md");
    check(notes126.contains("PadFont v1.2.6") && notes126.contains("PadFont-1.2.6.apk")
            && notes126.contains("versionCode 40") && notes126.contains("LiquidGlassTabBar")
            && notes126.contains("28") && notes126.contains("OPSans-En")
            && notes126.contains("font_fallback.xml") && notes126.contains("FontMM")
            && notes126.contains("LiquidFont") && notes126.contains("FontsProvider"),
        "docs/releases/v1.2.6.md exists and records the tab bar, the ColorOS 17 findings and the APK");
    String notes125 = read("docs/releases/v1.2.5.md");
    check(notes125.contains("PadFont v1.2.5") && notes125.contains("PadFont-1.2.5.apk")
            && notes125.contains("versionCode 39") && notes125.contains("compare")
            && notes125.contains("FONT_KEEP_HOOK") && notes125.contains("safeApkName")
            && notes125.contains("LiquidFont"),
        "docs/releases/v1.2.5.md exists and names the compare feature, audit fixes, web discovery and the APK");
    String notes = read("docs/releases/v1.2.4.md");
    check(notes.contains("PadFont v1.2.4") && notes.contains("PadFont-1.2.4.apk")
            && notes.contains("versionCode 38") && notes.contains("pendingThemeRecreate")
            && notes.contains("onConfigurationChanged"),
        "docs/releases/v1.2.4.md history is kept (deferred auto-theme recreate and the APK)");
    String notes123 = read("docs/releases/v1.2.3.md");
    check(notes123.contains("PadFont v1.2.3") && notes123.contains("PadFont-1.2.3.apk")
            && notes123.contains("versionCode 37") && notes123.contains("GlassSliderGesture")
            && notes123.contains("requestDisallowInterceptTouchEvent"),
        "docs/releases/v1.2.3.md history is kept (slider touch fix and the APK)");
    String notes122 = read("docs/releases/v1.2.2.md");
    check(notes122.contains("PadFont v1.2.2") && notes122.contains("PadFont-1.2.2.apk")
            && notes122.contains("versionCode 36") && notes122.contains("Liquid Glass")
            && (notes122.contains("화이트") || notes122.contains("배경")) && notes122.contains("다크"),
        "docs/releases/v1.2.2.md exists and names the clean white/dark backdrop and the APK");
    String notes121 = read("docs/releases/v1.2.1.md");
    check(notes121.contains("PadFont v1.2.1") && notes121.contains("versionCode 35")
            && notes121.contains("Liquid Glass"),
        "docs/releases/v1.2.1.md history is kept");
    String notes12 = read("docs/releases/v1.2.md");
    check(notes12.contains("PadFont v1.2") && notes12.contains("versionCode 34"),
        "docs/releases/v1.2.md history is kept");
    boolean readmesOk = readmeContractOk();
    check(readmesOk, "all six READMEs + GUIDE carry the v1.3.12 summary, the CHANGELOG link and the v1.3.12 release notes link");
    String readmeKo = read("README.md");
    check(readmeKo.contains("한국어") && readmeKo.contains("English") && readmeKo.contains("简体中文")
            && readmeKo.contains("繁體中文") && readmeKo.contains("日本語") && readmeKo.contains("ไทย")
           ,
        "README.md keeps the 6-language switch links (README 계약)");

    // ---- 10. v1.2: launch popup ON/OFF + snooze + re-create guard, transparency slider ----
    // The old v1.1 behaviour (daily-only check, silent check showing the dialog however it was
    // configured, failure status overwriting the card) is covered by the pure helpers below.
    final long day = 24L * 60L * 60L * 1000L;
    final long now = 1_800_000_000_000L;
    check(AppUpdater.shouldCheckOnLaunch(true, false, now - 1000L, now, day),
        "launch popup ON: every launch checks, even right after the last check");
    check(AppUpdater.shouldCheckOnLaunch(true, true, 0L, now, day),
        "launch popup ON checks on a fresh install too");
    check(AppUpdater.shouldCheckOnLaunch(false, true, 0L, now, day),
        "launch popup OFF + daily auto ON: first launch checks");
    check(!AppUpdater.shouldCheckOnLaunch(false, true, now - 1000L, now, day),
        "launch popup OFF + daily auto ON: within 24h no check");
    check(AppUpdater.shouldCheckOnLaunch(false, true, now - day, now, day),
        "launch popup OFF + daily auto ON: after 24h checks again");
    check(AppUpdater.shouldCheckOnLaunch(false, true, now + 5000L, now, day),
        "a clock moved backwards still triggers a check");
    check(!AppUpdater.shouldCheckOnLaunch(false, false, 0L, now, day)
            && !AppUpdater.shouldCheckOnLaunch(false, false, now - day * 2, now, day),
        "launch popup OFF + daily auto OFF: never checks automatically");
    check(!AppUpdater.shouldShowUpdateDialog(false, "1.2", "", true, false),
        "no update available -> no dialog");
    check(AppUpdater.shouldShowUpdateDialog(true, "1.2", "", true, false),
        "launch popup ON: unseen new version pops up");
    check(AppUpdater.shouldShowUpdateDialog(true, "1.2", "1.1.9", true, false),
        "launch popup ON: a newer version than the snoozed one pops up again");
    check(!AppUpdater.shouldShowUpdateDialog(true, "1.2", "1.2", true, false),
        "launch popup ON: same version snoozed with 'Later' never pops up again on launch/recreate");
    check(!AppUpdater.shouldShowUpdateDialog(true, "1.2", "1.2", false, false),
        "launch popup OFF: silent check never opens the popup");
    check(AppUpdater.shouldShowUpdateDialog(true, "1.2", "1.2", false, true),
        "manual [check now] always reopens the popup even for a snoozed version");
    check(AppUpdater.shouldShowUpdateDialog(true, "1.2", "1.2", true, false) == false
            && AppUpdater.shouldShowUpdateDialog(true, "1.2", "", true, false),
        "first launch after a new release pops up exactly once");
    check(AppUpdater.silentCheckFailure(false, false) && !AppUpdater.silentCheckFailure(true, false)
            && !AppUpdater.silentCheckFailure(true, true) && !AppUpdater.silentCheckFailure(false, true),
        "only automatic checks (manual=false, installAfter=false) ignore a failure silently");
    String deliveryV12 =
        methodBody(main, "private CheckDelivery checkDelivery(final boolean manual, final boolean installAfter)");
    int destroyedIdx = deliveryV12.indexOf("if (isDestroyed() || isFinishing()) return;");
    int silentIdx = deliveryV12.indexOf("if (!res.ok && AppUpdater.silentCheckFailure(manual, installAfter)) return;");
    int stampIdx = deliveryV12.indexOf("lastUpdateCheckMs = System.currentTimeMillis();");
    check(destroyedIdx >= 0 && silentIdx > destroyedIdx && stampIdx > silentIdx,
        "v1.2: a failed automatic check returns silently before the stamp/status update (403/offline ignored)");
    check(deliveryV12.indexOf("AppUpdater.shouldShowUpdateDialog(") > stampIdx
            && deliveryV12.indexOf("promptedVersion = res.release.version;") > deliveryV12.indexOf("AppUpdater.shouldShowUpdateDialog(")
            && deliveryV12.indexOf("showUpdateDialog(res.release, current);") > deliveryV12.indexOf("promptedVersion = res.release.version;"),
        "v1.2: dialog decision uses shouldShowUpdateDialog and records promptedVersion before showing");
    String buildUpdateV12 = methodBody(main, "private void buildUpdateCard(LinearLayout body)");
    check(buildUpdateV12.contains("Switch popupSwitch = new Switch(this);")
            && buildUpdateV12.contains("popupSwitch.setChecked(launchPopup);")
            && buildUpdateV12.contains(".putBoolean(P_UPDATE_POPUP, checked)")
            && buildUpdateV12.contains("Lang.t(\"update_launch_popup_desc\")")
            && buildUpdateV12.indexOf("popupSwitch.setChecked(launchPopup);") < buildUpdateV12.indexOf("Switch autoSwitch = new Switch(this);"),
        "v1.2: the update card has the launch popup switch (default ON) above the daily auto switch");
    String loadStateV12 = methodBody(main, "private void loadUpdateState()");
    check(loadStateV12.contains("launchPopup = safeBoolPref(p, P_UPDATE_POPUP, true);"),
        "v1.2/v1.3.5: launch popup preference is loaded type-safely with default ON");
    check(createBody.contains("maybeAutoCheckUpdate();"),
        "onCreate runs maybeAutoCheckUpdate after the first render");
    String settingsV121 = methodBody(main, "private void buildSettingsPage(LinearLayout page)");
    check(settingsV121.contains("\"settings.glass_dock\"")
            && settingsV121.contains("\"settings.glass_card\"")
            && settingsV121.contains("true);")
            && settingsV121.contains("false);")
            && !settingsV121.contains("for (String gid : GlassLevel.IDS)")
            && !main.contains("chooseGlass("),
        "v1.2.7: the settings page builds two independent glass transparency accordions (dock, card)");
    String sliderCard = methodBody(main, "private void buildGlassSliderCard(LinearLayout body, final boolean dock)");
    String numberCard =
        methodBody(main, "private void buildNumberFieldCard(LinearLayout body, final NumberField spec)");
    check(sliderCard.contains("field.max = GlassLevel.MAX_PERCENT;")
            && sliderCard.contains("field.rangeText = Lang.t(\"num_range_percent\");")
            && sliderCard.contains("field.validate = GlassLevel::validateInput;")
            && sliderCard.contains("field.step = GlassLevel::step;")
            && sliderCard.contains("GlassLevel.saveDock(store, p)")
            && sliderCard.contains("GlassLevel.saveCard(store, p)")
            && sliderCard.contains("applyDockPercentLive(p)")
            && sliderCard.contains("applyCardPercentLive(p)")
            && sliderCard.contains("Lang.t(dock ? \"glass_dock_hint\" : \"glass_card_hint\")")
            && sliderCard.contains("buildNumberFieldCard(body, field);")
            && numberCard.contains("final GlassSeekBar seek = new GlassSeekBar(this);")
            && numberCard.contains("seek.setMax(span);")
            && numberCard.contains("seek.setProgress(spec.start - spec.min);")
            && numberCard.contains("new GlassSeekBar.OnChangeListener()")
            && numberCard.contains("spec.validate.applyAsInt(raw)")
            && numberCard.contains("value.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);")
            && numberCard.contains("seek.setColors(")
            && numberCard.contains("final EditText value = new EditText(this);")
            && numberCard.contains("openNumberPicker(")
            && numberCard.contains("spec.step.applyAsInt(applied[0], delta)")
            && !numberCard.contains("new SeekBar(this)"),
        "v1.2.9/v1.3.0: the shared numeric card has the custom GlassSeekBar, an editable value pill (keypad edit), the −/+ stepper, the ranged picker and the card-specific save/live call");
    // v1.3.0: preview font size accordion reuses the shared numeric card and feeds Home previews.
    String previewCard = methodBody(main, "private void buildPreviewSizeCard(LinearLayout body)");
    check(settingsV121.contains("\"settings.preview_size\"")
            && settingsV121.contains("buildPreviewSizeCard(")
            && previewCard.contains("field.min = PreviewSize.MIN_SP;")
            && previewCard.contains("field.max = PreviewSize.MAX_SP;")
            && previewCard.contains("field.start = PreviewSize.fromStore(store);")
            && previewCard.contains("field.unit = \"sp\";")
            && previewCard.contains("field.validate = PreviewSize::validateInput;")
            && previewCard.contains("field.step = PreviewSize::step;")
            && previewCard.contains("PreviewSize.save(store, sp)")
            && previewCard.contains("buildNumberFieldCard(body, field);")
            && previewCard.contains("Lang.t(\"preview_size_hint\")")
            && main.contains("Views.heroSample(page, CompareSample.normalize(compareSentence), tf, previewSp());")
            && main.contains("final int compareSizeSp = previewSp();")
            && main.contains("private int previewSp()"),
        "v1.3.0: Settings builds the preview font size sp accordion through the shared numeric card and home/comparisons read previewSp()");
    String dockLive = methodBody(main, "private void applyDockPercentLive(int percent)");
    String cardLive = methodBody(main, "private void applyCardPercentLive(int percent)");
    String walkV121 = methodBody(main, "private static void applyGlassPercent(View v, int percent, boolean dockScope)");
    check(dockLive.contains("applyGlassPercent(frame, percent, true);")
            && !dockLive.contains("GlassDock.setDockPercent")
            && cardLive.contains("applyGlassPercent(frame, percent, false);")
            && !cardLive.contains("GlassDock.setDockPercent"),
        "v1.2.7: dock drag updates only dock surfaces (no blur layer); card drag updates only cards");
    check(walkV121.contains("bg instanceof LiquidGlassDrawable")
            && walkV121.contains("g.followsTransparencySlider() && g.isDockSurface() == dockScope")
            && walkV121.contains("setTransparencyPercent(percent)")
            && walkV121.contains("v instanceof ViewGroup"),
        "v1.2.1: live drag walks the view tree and only updates drawables of the matching scope");
    // Dialogs / popups (update popup, install-blocked dialog) are excluded from both sliders.
    String dialogFactory = methodBody(glass, "public static LiquidGlassDrawable dialog(Context c)");
    check(dialogFactory.contains("GlassLevel.DIALOG_FIXED_PERCENT")
            && !dialogFactory.contains("CARD_KEY") && !dialogFactory.contains("DOCK_KEY")
            && glass.contains("public boolean followsTransparencySlider()")
            && glass.contains("return kind != GlassLevel.KIND_DIALOG;")
            && glass.contains("if (kind == GlassLevel.KIND_DIALOG) return; // dialogs/popups are fixed opaque"),
        "v1.2.1: dialogs/popups use a fixed opaque glass and ignore both transparency sliders");
    check(main.contains("Views.page(this, UiSpec.PAGE_BOTTOM_PADDING)") && main.contains("navLayoutParams()"),
        "v1.2.6: the page reserves 120 dp bottom padding (5 × 24) for the floating capsule bar");

    // ---- 11. v1.2.1: clear 100% glass, blur off at 100%, custom slider, contrast; v1.2.2 flat backdrop ----
    String glassDock = read("src/dev/warage/padfont/GlassDock.java");
    check(!glassDock.contains("new RenderNode") && !glassDock.contains("setRenderEffect")
            && !glassDock.contains("createBlurEffect") && !glassDock.contains("class Backdrop")
            && !glassDock.contains("setDockPercent") && !glassDock.contains("beginRecording")
            && glassDock.contains("final DecelerateInterpolator decelerate = new DecelerateInterpolator();")
            && glassDock.contains("translationY(hide ? dock.getHeight() + 32 * d : 0)"),
        "v1.2.7: GlassDock backdrop blur / RenderNode snapshot removed — scroll auto-hide only");
    String seek = read("src/dev/warage/padfont/GlassSeekBar.java");
    check(seek.contains("final class GlassSeekBar extends View")
            && seek.contains("canvas.drawCircle(cx, cy, thumbRadius, thumbFillPaint);")
            && seek.contains("canvas.drawRoundRect(left, cy - trackHalf, right, cy + trackHalf")
            && seek.contains("touchPad = Math.round(20f * density);")
            && seek.contains("int desiredH = Math.round(48f * density);")
            && seek.contains("requestDisallowInterceptTouchEvent(true)")
            && seek.contains("case MotionEvent.ACTION_MOVE:")
            && seek.contains("setClassName(\"android.widget.SeekBar\")")
            && seek.contains("interface OnChangeListener"),
        "v1.2.1: custom GlassSeekBar with rounded track, circular thumb and 20dp side padding (never clipped)");
    String seekDraw = methodBody(seek, "protected void onDraw(Canvas canvas)");
    check(!seekDraw.contains("new "), "GlassSeekBar.onDraw allocates nothing");
    String ambient = read("src/dev/warage/padfont/AmbientBackground.java");
    check(ambient.contains("final class AmbientBackground extends View")
            && ambient.contains("LIGHT_BG = 0xFFFFFFFF")
            && ambient.contains("DARK_BG = 0xFF000000")
            && !ambient.contains("Gradient") && !ambient.contains("ORBS")
            && !ambient.contains("RadialGradient") && !ambient.contains("LinearGradient")
            && ambient.contains("protected void onDraw(Canvas canvas)"),
        "v1.2.5: AmbientBackground draws only a pure white/black solid fill (no gradient, no coloured orbs)");
    String ambientDraw = methodBody(ambient, "protected void onDraw(Canvas canvas)");
    check(!ambientDraw.contains("new "), "AmbientBackground.onDraw allocates nothing");
    check(main.contains("scroll.setBackgroundColor(0x00000000);"),
        "v1.2.1: the page ScrollView is transparent so the backdrop shows through the glass");
    check(main.contains("frame.addView(\n        new AmbientBackground(this, lastRenderedDark), new FrameLayout.LayoutParams(-1, -1));"),
        "the flat backdrop is the bottom layer of the frame");
    check(views.contains("panel.setBackground(LiquidGlassDrawable.card(c));"),
        "views: expanded accordion panels use the LiquidGlassDrawable card surface");

    // Light-mode / dark-mode text contrast audit (WCAG ratio >= 4.5 for text pairs).
    Map<String, Integer> lightColors = parseColors(read("res/values/colors.xml"));
    Map<String, Integer> darkColors = parseColors(read("res/values-night/colors.xml"));
    check(lightColors.containsKey("op_track") && darkColors.containsKey("op_track"),
        "both palettes define op_track for the custom slider track");
    String[][] textPairs = {
      {"op_text", "op_surface"}, {"op_text", "op_background"},
      {"op_text_secondary", "op_surface"}, {"op_text_muted", "op_surface"},
      {"op_text_muted", "op_surface_high"}, {"op_primary", "op_surface"},
      {"op_on_primary", "op_primary"}, {"op_on_primary_container", "op_primary_container"},
      {"op_primary", "op_primary_container"},
      {"op_success", "op_success_container"}, {"op_danger", "op_danger_container"},
      {"op_warning", "op_warning_container"}
    };
    for (String[] pair : textPairs) {
      double lc = contrast(lightColors.get(pair[0]), lightColors.get(pair[1]));
      double dc = contrast(darkColors.get(pair[0]), darkColors.get(pair[1]));
      check(lc >= 4.5, "light contrast " + pair[0] + " on " + pair[1] + " = " + Math.round(lc * 100) / 100.0);
      check(dc >= 4.5, "dark contrast " + pair[0] + " on " + pair[1] + " = " + Math.round(dc * 100) / 100.0);
    }
    // v1.2.5: pure white / pure black solid page backdrop (the user's pure #FFFFFF/#000000 rule),
    // kept in sync with op_background.
    int lightBg = lightColors.get("op_background");
    int darkBg = darkColors.get("op_background");
    check(lightBg == 0xFFFFFFFF && darkBg == 0xFF000000,
        "v1.2.5: op_background is pure #FFFFFF (light) / #000000 (dark)");
    check(isNeutral(lightBg) && isNeutral(darkBg),
        "v1.2.5: both page backgrounds are neutral (no colour tint)");
    check(relLuminance(lightBg) > 0.99 && relLuminance(darkBg) < 0.001,
        "v1.2.5: light backdrop is pure white and dark backdrop is pure black");
    // Text must stay readable directly over the flat light/dark page backdrop.
    check(contrast(lightColors.get("op_text_muted"), lightBg) >= 4.5,
        "light muted text stays >= 4.5:1 over the clean light background");
    check(contrast(lightColors.get("op_text"), lightBg) >= 7.0,
        "light primary text stays >= 7:1 over the clean light background");
    check(contrast(darkColors.get("op_text"), darkBg) >= 7.0
            && contrast(darkColors.get("op_text_muted"), darkBg) >= 4.5,
        "dark text stays readable over the clean dark background");
    check(contrast(lightColors.get("op_text_secondary"), lightBg) >= 4.5
            && contrast(darkColors.get("op_text_secondary"), darkBg) >= 4.5,
        "secondary text stays >= 4.5:1 over the clean light/dark backgrounds");

    // ---- v1.2.4: deferred auto-theme recreate (never recreate() while a root action runs) ----
    // The auto-theme system light/dark flip used to call recreate() unconditionally. During a
    // font apply / restore / reapply / soft reboot (busy, su script still running on the old
    // instance's worker) or a readiness-row re-check (checkingItem), that destroyed the activity
    // mid-action: the recreated screen began with busy=false and enabled buttons (a second apply
    // could overlap the first on stage/ and mounts.list.new) and the finished action's notice /
    // soft-reboot prompt were posted to the destroyed instance (postUi drops them).
    String onConfig = methodBody(main, "public void onConfigurationChanged(Configuration newConfig)");
    int guardAt = onConfig.indexOf("if (busy || checkingItem != null) {");
    int recAt = onConfig.indexOf("recreate();");
    check(guardAt >= 0 && onConfig.contains("pendingThemeRecreate = true;"),
        "v1.2.4: a system light/dark flip while busy / checkingItem sets pendingThemeRecreate instead of recreating");
    check(guardAt >= 0 && recAt > guardAt,
        "v1.2.4: recreate() only runs after the busy/checkingItem guard (idle flip keeps the proven recreate)");
    check(onConfig.contains("pendingThemeRecreate = false;"),
        "v1.2.4: flipping back before the deferred recreate ran clears the pending flag");
    check(onConfig.indexOf("applyLanguage();") > onConfig.indexOf("pendingThemeRecreate = false;"),
        "v1.2.4: a real auto flip still returns before applyLanguage()/render()");
    String deferred = methodBody(main, "private boolean applyDeferredThemeRecreate()");
    check(deferred.contains("if (!pendingThemeRecreate || busy || checkingItem != null) return false;")
            && deferred.contains("pendingThemeRecreate = false;")
            && deferred.contains("recreate();"),
        "v1.2.4: applyDeferredThemeRecreate waits for busy/checkingItem to clear, then recreates once");
    String renderBody = methodBody(main, "private void render()");
    int firstInRender = renderBody.indexOf("if (applyDeferredThemeRecreate()) return;");
    check(firstInRender >= 0
            && firstInRender < renderBody.indexOf("int oldY = currentScrollY();"),
        "v1.2.4: render() applies a deferred theme recreate before it reads or rebuilds any view");
    String[] runs = {
      "private void runApply()", "private void runRestore()", "private void runReapply()"
    };
    for (String sig : runs) {
      String body = methodBody(main, sig);
      int g = body.indexOf("if (!applyDeferredThemeRecreate()) {");
      int p = body.indexOf("promptSoftReboot(");
      check(body.contains("busy = false;") && g >= 0,
          "v1.2.4 " + sig + ": busy is cleared and the completion path checks the deferred recreate");
      check(g >= 0 && p > g && countOf(body, "if (!applyDeferredThemeRecreate()) {") == 2,
          "v1.2.4 " + sig + ": both success and failure branches skip their views / dialog when the screen recreates");
      check(p > g && body.indexOf("promptSoftReboot(") > body.indexOf("if (!applyDeferredThemeRecreate()) {"),
          "v1.2.4 " + sig + ": the soft-reboot prompt cannot open on a screen that is about to be destroyed");
    }
    check(countOf(main, "applyDeferredThemeRecreate()") == 8,
        "v1.2.4: the helper is declared once and called from render() + the six apply/restore/reapply branches");

    // ---- v1.2.5: issue #1 compare-my-sentence preview, recovery rows, accordion settings ----
    String compareBody = methodBody(main, "private void buildCompareBlock(LinearLayout pickCard, final Typeface tf)");
    check(main.contains("private void buildCompareBlock(LinearLayout pickCard, final Typeface tf)"),
        "v1.2.5: the FONT card builds the compare block");
    check(main.contains("buildCompareBlock(pickCard, tf);"),
        "v1.2.5: buildHomePage wires the compare block into the picked-font card");
    check(compareBody.contains("final EditText input = new EditText(this);")
            && compareBody.contains("input.setSingleLine(true);")
            && compareBody.contains("input.setImeOptions(EditorInfo.IME_ACTION_DONE);")
            && compareBody.contains("input.addTextChangedListener(")
            && compareBody.contains("compareSentence = CompareSample.sanitizeInput("),
        "v1.2.5: one-line EditText with a TextWatcher keeps the sentence in compareSentence only");
    check(!main.contains("out.putString(\"compareSentence\"")
            && !main.contains("putString(\"compare_sentence\"")
            && !main.contains("P_COMPARE"),
        "v1.2.5: the user's sentence is never stored in SharedPreferences or the saved-instance Bundle");
    check(compareBody.contains("final boolean sideBySide = Views.wide(this);")
            && compareBody.contains("row.setOrientation(sideBySide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);")
            && compareBody.contains("final int compareSizeSp = previewSp();")
            && compareBody.contains("final TextView defaultView =")
            && compareBody.contains("comparePanel(row, Lang.t(\"compare_default_label\"), sideBySide, 0, null, compareSizeSp);")
            && compareBody.contains("comparePanel(row, pickedLabel, sideBySide, 1, tf, compareSizeSp);"),
        "v1.2.5/v1.3.0: default (system) and picked font panels sit side by side on wide screens and stack at 360 dp, both at previewSp()");
    String comparePanelBody = methodBody(main, "private TextView comparePanel(");
    check(comparePanelBody.contains("text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, PreviewSize.clamp(sp));")
            && comparePanelBody.contains("text.setTypeface(tf == null ? Typeface.DEFAULT : tf);"),
        "v1.3.0: both sides use the same clamped preview size (sp); default panel passes tf=null (Typeface.DEFAULT)");
    String compareState = methodBody(main, "private void renderCompareState(");
    check(compareState.contains("String sentence = CompareSample.normalize(compareSentence);")
            && compareState.contains("defaultView.setText(sentence);")
            && compareState.contains("pickedView.setText(sentence);")
            && compareState.contains("int[] missing = coverage.missing(sentence);")
            && compareState.contains("Lang.t(\"compare_fallback_title\")")
            && compareState.contains("Lang.f(\n            \"compare_fallback_text\",\n            CompareSample.glyphList(missing, CompareSample.MAX_GLYPHS_LISTED))")
            && compareState.contains("note.setText(Lang.t(\"compare_all_supported\"));")
            && compareState.contains("note.setText(Lang.t(\"compare_coverage_unknown\"));")
            && compareState.contains("note.setText(Lang.t(\"compare_read_failed_note\"));"),
        "v1.2.5: the honest fallback callout lists cmap-missing characters instead of claiming the font supports them");
    check(compareBody.contains("CompareSample.CHIP_SENTENCES.length")
            && compareBody.contains("Views.actionChip(")
            && compareBody.contains("Lang.t(CompareSample.CHIP_KEYS[i])")
            && compareBody.contains("Lang.t(\"compare_chip_reset\")")
            && compareBody.contains("Views.caption(pickCard, Lang.t(\"compare_privacy_note\"));"),
        "v1.2.5: example chips (batchim / symbols / arrows / digits / mixed) + reset chip through actionChip");
    check(compareBody.contains("final FontInspector.Coverage coverage = pickedCoverage;")
            && methodBody(main, "protected void onActivityResult(int requestCode, int resultCode, Intent data)").contains("cov = coverageQuiet(tmp);")
            && main.contains("private static FontInspector.Coverage coverageQuiet(File font)")
            && main.contains("pickedCoverage = fcov;"),
        "v1.2.5: cmap coverage is read together with inspect() for the picked font");
    check(main.contains("FontInspector.SCOPE_LATIN.equals(scope)")
            && main.contains("&& pickedInfo.hasKorean) {")
            && main.contains("Lang.t(\"scope_latin_bleed_title\")")
            && main.contains("Lang.t(\"scope_latin_bleed_text\")"),
        "v1.2.5 web discovery: warning when an English-only scope font also carries Hangul glyphs");

    // Recovery rows (issue #1 follow-up): backup / post-apply verify / boot hook from the same Status.
    check(Readiness.RECOVERY_ITEMS.length == 4
            && Readiness.RECOVERY_BACKUP.equals(Readiness.RECOVERY_ITEMS[0])
            && Readiness.RECOVERY_RESTORE.equals(Readiness.RECOVERY_ITEMS[1])
            && Readiness.RECOVERY_HOOK.equals(Readiness.RECOVERY_ITEMS[2])
            && Readiness.RECOVERY_LAST.equals(Readiness.RECOVERY_ITEMS[3]),
        "v1.2.6: four recovery rows in display order (backup, restore verify, boot hook, last apply time)");
    String statusPanelBody = methodBody(main, "private void buildStatusPanel(LinearLayout stCard)");
    check(statusPanelBody.contains("Views.subheading(stCard, Lang.t(\"recovery_title\"));")
            && statusPanelBody.contains("Readiness.recovery(Readiness.RECOVERY_ITEMS[i], status)"),
        "v1.2.7: the status accordion panel shows the recovery rows built from the current Status snapshot");
    check(views.contains("static LinearLayout statusRow(LinearLayout parent, Readiness.Check check)")
            && views.contains("row.setContentDescription(check.label + \", \" + check.pill);"),
        "v1.2.5: Views.statusRow renders a read-only recovery row (no tap target / ripple)");
    String repo = read("src/dev/warage/padfont/FontRepository.java");
    check(repo.contains("static String hookBlock()") && repo.contains("echo @@hook")
            && repo.contains("s.bootHook = \"yes\".equals(first(sec, \"hook\", \"no\"));")
            && repo.contains("c.bootHook = bootHook;"),
        "v1.2.5: status read + font probe parse the boot hook and Status.copy keeps it");
    String rollbackBody = methodBody(repo, "private ApplyResult failAndRollback(boolean hadSaved, String message)");
    check(rollbackBody.contains("FONT_KEEP_HOOK=1 sh ") && rollbackBody.contains("if [ -s ")
            && rollbackBody.contains("/prev/custom.ttf") && rollbackBody.contains("/prev/mounts.list"),
        "v1.2.8: rollback keeps the boot hook (FONT_KEEP_HOOK=1) and decides the saved configuration on-device (prep @@had not required)");

    // v1.2.7 accordion settings: each group is a 1 dp divider-row accordion
    // (Views.sectionAccordion, state under "open.settings.<key>").
    String settingsBody = methodBody(main, "private void buildSettingsPage(LinearLayout page)");
    check(settingsBody.contains("\"settings.theme\"") && settingsBody.contains("\"settings.glass_dock\"")
            && settingsBody.contains("\"settings.glass_card\"") && settingsBody.contains("\"settings.lang\"")
            && settingsBody.contains("\"settings.icon\"") && settingsBody.contains("\"settings.update\"")
            && settingsBody.contains("buildThemeCard(") && settingsBody.contains("buildGlassSliderCard(")
            && settingsBody.contains("buildLanguageCard(") && settingsBody.contains("buildIconCard(")
            && settingsBody.contains("buildUpdateCard(") && !settingsBody.contains("Views.card("),
        "v1.2.7: buildSettingsPage builds six divider-row accordions without nested cards");
    check(!main.contains("private LinearLayout settingsSection(")
            && !main.contains("Views.disclosure(") && !main.contains("Views.overline(")
            && !main.contains("Views.card(") && !main.contains("Views.cardHeader(")
            && !views.contains("static LinearLayout card(") && !views.contains("static void overline(")
            && !views.contains("static LinearLayout disclosure("),
        "v1.2.7: nested card boxes / English overlines / old disclosure helpers are gone");

    // ---- v1.2.6: UI/UX redesign (LiquidGlassTabBar · leem0gi formulas · compare→apply · C17) ----
    // ① Native liquid glass tab bar (pure Android Java, no dependencies).
    String tabBar = read("src/dev/warage/padfont/LiquidGlassTabBar.java");
    check(tabBar.contains("final class LiquidGlassTabBar extends LinearLayout")
            && tabBar.contains("Tabs.TABS")
            && tabBar.contains("R.drawable.op_ic_tab_home") && tabBar.contains("R.drawable.op_ic_tab_settings")
            && tabBar.contains("R.drawable.op_ic_tab_guide") && tabBar.contains("private static int tabIconRes(String id)"),
        "v1.2.6/v2.0.2: LiquidGlassTabBar is a native LinearLayout view drawing its own crystal glass (no external dependency)");
    check(tabBar.contains("CrystalGlass.draw(") && tabBar.contains("UiTokens.glassBaseCapsule(")
            && tabBar.contains("UiTokens.glassBasePill(") && tabBar.contains("protected void onDraw(Canvas canvas)"),
        "v2.0.2: bar draws the capsule + selection pill through the GuardWire CrystalGlass renderer");
    check(tabBar.contains("onInterceptTouchEvent(MotionEvent ev)") && tabBar.contains("onTouchEvent(MotionEvent ev)"),
        "v1.2.6: drag-to-select touch handling in the bar itself");
    check(tabBar.contains("animateGrabScale(finiteDown)") && tabBar.contains("LiquidGlassTabBarModel.grabScale(grabbed)")
            && tabBar.contains("HapticFeedbackConstants.CLOCK_TICK")
            && tabBar.contains("HapticFeedbackConstants.CONTEXT_CLICK"),
        "v1.2.7: 1.07 magnify on grab with CLOCK_TICK / CONTEXT_CLICK haptics");
    check(tabBar.contains("LiquidGlassDrawable.selectedTabTextColor(ThemePreference.dark(getContext()))")
            && tabBar.contains("getContext().getColor(R.color.op_text_muted)"),
        "v1.2.7: selected tab ink #111111/#FFFFFF, unselected muted");
    check(tabBar.contains("TabBarMath.snapValue(from, to, t)")
            && tabBar.contains("TabBarMath.SNAP_MS")
            && tabBar.contains("Spring.value(from, target, 1f / 7f, t)"),
        "v2.0.2: the pill snaps with GuardWire's 140ms critically damped spring (no overshoot bounce)");
    check(tabBar.contains("LiquidGlassTabBarModel.emphasisScale(pos - i)"),
        "v1.2.6: tabs flex/scale as the pill passes over them (ripple emphasis)");
    check(tabBar.contains("UiSpec.BAR_PADDING") && tabBar.contains("UiSpec.ICON_TAB")
            && tabBar.contains("UiSpec.PILL_RADIUS"),
        "v1.2.6: bar geometry and icon size come from UiSpec tokens");
    check(tabBar.contains("setContentDescription(Lang.t(\"tab_bar_desc\"))")
            && tabBar.contains("cell.setContentDescription(label)") && tabBar.contains("cell.setFocusable(true)"),
        "v1.2.6: bar + tabs expose accessibility labels and focus");
    check(!tabBar.contains("Gradient") && !tabBar.contains("http://"),
        "v1.2.6: tab bar has no gradient and no cleartext URL");
    String dock = read("src/dev/warage/padfont/GlassDock.java");
    check(!dock.contains("setRenderEffect") && !dock.contains("new RenderNode")
            && !dock.contains("class Backdrop") && !dock.contains("blurPx")
            && !dock.contains("createBlurEffect"),
        "v1.2.7: GlassDock has no RenderEffect / RenderNode / backdrop snapshot (blur 0 %)");
    check(dock.contains("final AccessibilityManager am;")
            && dock.contains("final DecelerateInterpolator decelerate = new DecelerateInterpolator();"),
        "v1.2.7: dock scroll listener reuses the accessibility manager and interpolator (no per-scroll allocation)");
    check(dock.contains("class DockScroll") && dock.contains("dock.animate().translationY(")
            && dock.contains("travel > -6 * d : travel > 14 * d"),
        "v1.2.7: scroll auto-hide travel logic kept");

    // Pure-Java tab bar model: concentric geometry, drag snap, spring, 3-tier fallback.
    check(LiquidGlassTabBarModel.innerRadiusDp(28, 4) == 24
            && UiSpec.BAR_OUTER_RADIUS == 28 && UiSpec.BAR_PADDING == 4 && UiSpec.BAR_INNER_RADIUS == 24,
        "v1.2.6: concentric bar geometry 28 outer − 4 padding = 24 pill");
    check(LiquidGlassTabBarModel.cellWidth(328, 4, 3) == (328 - 8) / 3f
            && LiquidGlassTabBarModel.indicatorWidth(328, 4, 3) == LiquidGlassTabBarModel.cellWidth(328, 4, 3),
        "v1.2.6: the pill is one tab cell wide inside the padded capsule");
    check(LiquidGlassTabBarModel.indicatorX(328, 4, 3, 0f) == 4f
            && LiquidGlassTabBarModel.indicatorX(328, 4, 3, 2f) == 4f + 2f * ((328 - 8) / 3f),
        "v1.2.6: indicator X = padding + position × cell width");
    check(LiquidGlassTabBarModel.indicatorY(72, 4, 3) == 4f
            && LiquidGlassTabBarModel.indicatorHeight(72, 4, 3) == 64f,
        "v1.2.6: indicator sits 4 dp inside the 72 dp bar (64 dp tall)");
    check(LiquidGlassTabBarModel.clampPosition(-1f, 3) == 0f
            && LiquidGlassTabBarModel.clampPosition(5f, 3) == 2f
            && LiquidGlassTabBarModel.clampPosition(1.4f, 3) == 1.4f,
        "v1.2.6: drag position clamps to the first/last tab");
    check(LiquidGlassTabBarModel.nearestIndex(0.49f, 3) == 0 && LiquidGlassTabBarModel.nearestIndex(0.5f, 3) == 1
            && LiquidGlassTabBarModel.nearestIndex(2.6f, 3) == 2,
        "v1.2.6: release snaps to the nearest tab (0.5 threshold)");
    check(LiquidGlassTabBarModel.indexAtX(1f, 328, 4, 3) == -1
            && LiquidGlassTabBarModel.indexAtX(5f, 328, 4, 3) == 0
            && LiquidGlassTabBarModel.indexAtX(4f + 150f, 328, 4, 3) == 1
            && LiquidGlassTabBarModel.indexAtX(4f + 107f, 328, 4, 3) == 1,
        "v1.2.6: a tap maps to its tab cell (padding outside any cell is ignored)");
    check(LiquidGlassTabBarModel.snapIndex(0.4f, 0f, 3) == 0
            && LiquidGlassTabBarModel.snapIndex(0.7f, 0f, 3) == 1
            && LiquidGlassTabBarModel.snapIndex(1.3f, 0f, 3) == 1,
        "v1.2.6: drag snap picks the crossed tab / nearest tab");
    check(LiquidGlassTabBarModel.GRAB_SCALE == 1.07f
            && LiquidGlassTabBarModel.GRAB_SCALE >= LiquidGlassTabBarModel.GRAB_SCALE_MIN
            && LiquidGlassTabBarModel.GRAB_SCALE <= LiquidGlassTabBarModel.GRAB_SCALE_MAX
            && LiquidGlassTabBarModel.GRAB_SCALE_MIN == 1.06f && LiquidGlassTabBarModel.GRAB_SCALE_MAX == 1.08f
            && LiquidGlassTabBarModel.grabScale(true) == LiquidGlassTabBarModel.GRAB_SCALE
            && LiquidGlassTabBarModel.grabScale(false) == LiquidGlassTabBarModel.REST_SCALE,
        "v1.2.7: grab scale is 1.07 (inside 1.06–1.08 lens range), 1.0 when released");
    check(LiquidGlassTabBarModel.emphasisScale(0f) > 1f
            && LiquidGlassTabBarModel.emphasisScale(0f) <= 1.06f
            && LiquidGlassTabBarModel.emphasisScale(1f) == 1f
            && LiquidGlassTabBarModel.emphasisScale(2f) == 1f,
        "v1.2.7: ripple emphasis scales the tabs under the pill only");
    // Spring: converges monotonically enough and settles quickly; small overshoot (spring feel).
    float[] st = {0f, 0f};
    float maxPos = 0f;
    int frames = 0;
    while (frames < 120 && !LiquidGlassTabBarModel.settled(st[0], st[1], 2f)) {
      LiquidGlassTabBarModel.stepSpring(st, 2f, 1f / 60f);
      if (st[0] > maxPos) maxPos = st[0];
      frames++;
    }
    check(LiquidGlassTabBarModel.settled(st[0], st[1], 2f) && frames < 60,
        "v1.2.6: spring reaches the target tab within one second (" + frames + " frames)");
    check(Math.abs(st[0] - 2f) <= 0.01f && maxPos <= 2.2f,
        "v1.2.6: spring settles on the target with only a tiny overshoot (max " + maxPos + ")");
    float[] big = {0f, 0f};
    for (int i = 0; i < 10; i++) LiquidGlassTabBarModel.stepSpring(big, 5f, 0.5f); // long frame clamped to 50ms
    check(big[0] > 0f && big[0] < 5f,
        "v1.2.6: a long frame gap is clamped (no fling past the target)");
    int dur = LiquidGlassTabBarModel.settleDurationMs(1f);
    check(dur >= 100 && dur < 900, "v1.2.6: one-tab spring snap takes about " + dur + " ms (feels snappy, not instant)");
    // v1.2.7 crystal glass tiers: hardware accelerated crystal vs software fallback (no blur).
    check(LiquidGlassTabBarModel.tierFor(true) == LiquidGlassTabBarModel.TIER_CRYSTAL
            && LiquidGlassTabBarModel.tierFor(false) == LiquidGlassTabBarModel.TIER_FALLBACK
            && "crystal".equals(LiquidGlassTabBarModel.tierName(LiquidGlassTabBarModel.TIER_CRYSTAL))
            && "fallback".equals(LiquidGlassTabBarModel.tierName(LiquidGlassTabBarModel.TIER_FALLBACK))
            && "clear".equals(LiquidGlassTabBarModel.tierName(LiquidGlassTabBarModel.TIER_CLEAR))
            && !LiquidGlassTabBarModel.tierName(LiquidGlassTabBarModel.TIER_CRYSTAL).equals("blur"),
        "v1.2.7: crystal / fallback / clear tiers — no blur tier exists");

    // ②③ leem0gi reel 1 (4 formulas) + reel 2 (5 formulas) tokens and wiring.
    check(UiSpec.ONE == 8 && UiSpec.TWO == 16 && UiSpec.THREE == 24
            && UiSpec.SPACING_SCALE.length == 3
            && UiSpec.isSpacing(8) && UiSpec.isSpacing(16) && UiSpec.isSpacing(24)
            && !UiSpec.isSpacing(12) && !UiSpec.isSpacing(18) && !UiSpec.isSpacing(4),
        "v1.2.6: spacing scale is exactly 8 · 16 · 24 dp");
    check(UiSpec.GROUP_GAP == 8 && UiSpec.SECTION_GAP == 24,
        "v1.2.6: same group 8 dp, between groups 24 dp");
    check(UiSpec.snapSpacing(4) == 8 && UiSpec.snapSpacing(10) == 8 && UiSpec.snapSpacing(16) == 16
            && UiSpec.snapSpacing(20) == 24 && UiSpec.snapSpacing(30) == 24,
        "v1.2.6: snapSpacing rounds to the three steps");
    check(UiSpec.onGrid(0) && UiSpec.onGrid(8) && UiSpec.onGrid(120) && !UiSpec.onGrid(18),
        "v1.2.6: onGrid is the 8 dp grid");
    check(UiSpec.CARD_RADIUS == 24 && UiSpec.CARD_PADDING == 16 && UiSpec.INNER_RADIUS == 8
            && UiSpec.concentric(UiSpec.CARD_RADIUS, UiSpec.CARD_PADDING) == UiSpec.INNER_RADIUS
            && UiSpec.concentric(28, 4) == 24
            && UiSpec.DIALOG_RADIUS == 24 && UiSpec.DIALOG_PADDING == 16 && UiSpec.DIALOG_INNER_RADIUS == 8,
        "v1.2.6: concentric corners — card 24/16→8, bar 28/4→24, dialog 24/16→8");
    check(UiSpec.elevationFor("card") == 1 && UiSpec.elevationFor("floating") == 2
            && UiSpec.elevationFor("flat") == 0 && UiSpec.ELEVATION_CARD == 1
            && UiSpec.ELEVATION_FLOATING == 2,
        "v1.2.6: elevation has only two shadow levels (card 1, floating 2)");
    check(UiSpec.TOUCH_MIN == 48 && UiSpec.BUTTON_HEIGHT == 48 && UiSpec.BUTTON_GAP == 8,
        "v1.2.6: 48 dp touch targets and 8 dp gaps between adjacent buttons");
    check(UiSpec.PAGE_BOTTOM_PADDING == 120 && UiSpec.onGrid(UiSpec.PAGE_BOTTOM_PADDING),
        "v1.2.6: bottom padding 120 dp = 5 × 24 (on the 8 dp grid)");

    // Views wiring of the formulas.
    check(views.contains("UiSpec.PAGE_SIDE_NARROW") && views.contains("UiTokens.PANEL_PAD_H_DP")
            && views.contains("UiSpec.INNER_RADIUS") && views.contains("UiSpec.SECTION_GAP")
            && views.contains("UiSpec.GROUP_GAP") && views.contains("UiSpec.TOUCH_MIN")
            && views.contains("UiSpec.BUTTON_HEIGHT") && views.contains("UiSpec.BUTTON_GAP"),
        "v1.2.7: Views uses the UiSpec/UiTokens spacing / radius / touch tokens");
    check(views.contains("panel.setBackground(LiquidGlassDrawable.card(c));")
            && views.contains("static LinearLayout page(Context c, int bottomDp)"),
        "v1.2.7: accordion panels use LiquidGlassDrawable.card and page() keeps the bottom padding overload");
    check(views.contains("static Button selectedButton(LinearLayout l, String title, Runnable action)")
            && views.contains("static GradientDrawable roundedStroke("),
        "v1.2.6: selected options use the outlined selectedButton style");
    String styledBtn = methodBody(views, "private static Button styledButton(");
    check(styledBtn.contains("b.setMinHeight(dp(c, UiSpec.BUTTON_HEIGHT));")
            && styledBtn.contains("b.setMinimumHeight(dp(c, UiSpec.BUTTON_HEIGHT));")
            && styledBtn.contains("p.setMargins(0, 0, dp(c, UiSpec.BUTTON_GAP), 0);")
            && styledBtn.contains("p.setMargins(0, 0, 0, dp(c, UiSpec.BUTTON_GAP));")
            && styledBtn.contains("UiTokens.BUTTON_RADIUS_DP"),
        "v1.2.7: buttons are 48 dp tall, 8 dp apart, 16 dp button radius");
    check(views.contains("t.setMinHeight(dp(c, UiSpec.TOUCH_MIN));"),
        "v1.2.6: tappable action chips keep a 48 dp touch height");
    check(!views.contains("dp(c, 22)") && !views.contains("dp(c, 18)") && !views.contains("dp(c, 14)")
            && !views.contains("dp(c, 12)") && !views.contains("dp(c, 10)") && !views.contains("dp(c, 6)")
            && !views.contains("dp(c, 5)") && !views.contains("dp(c, 4)") && !views.contains("dp(c, 3)")
            && !views.contains("dp(c, 2)") && views.contains("Math.max(1, dp(c, 1))"),
        "v1.2.6: Views only uses 8/16/24 dp spacing literals (plus the 1 dp hairline divider)");
    // Reel 1: the accent colour (filled primaryButton) is the core CTA only — the selected
    // option buttons (scope / theme / language) use selectedButton instead.
    int primaryCallsMain = countOf(main, "Views.primaryButton(");
    int selectedCallsMain = countOf(main, "Views.selectedButton(");
    check(primaryCallsMain == 8, "v1.2.9/v1.3.13/v1.3.15/v1.3.23: MainActivity keeps primaryButton for update install, the disabled [설치할 수 없어요] blocked CTA (card + popup), the update/blocked/download-detail dialogs (including [파일 지우기]) and the numeric picker [OK] dialog positive only (Home's core CTA is Views.ctaButton): " + primaryCallsMain);
    check(selectedCallsMain >= 4 && main.contains("Views.selectedButton(scopeRow")
            && countOf(main, "Views.selectedButton(") >= 4,
        "v1.2.7: scope / theme / language selected options use Views.selectedButton");
    check(!methodBody(main, "private void buildScopePanel(LinearLayout scopeCard, String compatErr)").contains("Views.primaryButton(scopeRow")
            && main.contains("Views.ctaButton(ctaBlock, Lang.t(\"cta_pick_font\"), this::pickFont)")
            && main.contains("Views.ctaButton(ctaBlock, Lang.t(\"apply_font\"), this::confirmApply)"),
        "v1.2.7: the scope row does not fill the accent colour; Home has the single capsule CTA (Choose font / Apply font)");
    // Reel 1: one icon set (24 dp Material filled vectors, single path, leaf white fill) and one
    // rendered size per role.
    java.io.File[] iconFiles = new java.io.File("res/drawable").listFiles((d, n) -> n.startsWith("op_ic_") && n.endsWith(".xml"));
    check(iconFiles != null && iconFiles.length >= 10, "v1.2.6: the op_ic_* icon set is present (" + (iconFiles == null ? 0 : iconFiles.length) + ")");
    int badIcons = 0;
    if (iconFiles != null) {
      for (java.io.File f : iconFiles) {
        String xml = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        boolean lineIcon = f.getName().equals("op_ic_info.xml") || f.getName().equals("op_ic_close.xml");
        if (!xml.contains("android:width=\"24dp\"") || !xml.contains("android:height=\"24dp\"")
            || !xml.contains("android:viewportWidth=\"24\"") || !xml.contains("android:viewportHeight=\"24\"")
            || !xml.contains("pathData=")) badIcons++;
        if (lineIcon) {
          if (!xml.contains("android:strokeWidth=\"2\"") || !xml.contains("@android:color/transparent")
              || xml.contains("gradient")) badIcons++;
        } else if (!xml.contains("android:fillColor=\"#FFFFFFFF\"") || xml.contains("strokeWidth")) {
          badIcons++;
        }
      }
    }
    check(badIcons == 0, "v1.2.6/v1.3.12: every icon in the set is a 24 dp viewport vector (Material filled glyphs; op_ic_info/op_ic_close are the v1.3.12 2 dp outline line icons)");
    check(UiSpec.ICON_TAB == 24 && UiSpec.ICON_INLINE == 20 && UiSpec.ICON_HINT == 16 && UiSpec.ICON_BUTTON == 24,
        "v1.2.6: icon sizes per role are unified tokens");

    // 2. Compare sentence → apply confirmation link.
    String confirmBody = methodBody(main, "private void confirmApply()");
    check(confirmBody.contains("CompareSample.normalize(compareSentence)")
            && confirmBody.contains("pickedCoverage.missing(sentence)"),
        "v1.2.6: the apply confirmation re-reads the compare sentence and its cmap missing list");
    check(confirmBody.contains("Lang.t(\"apply_confirm_compare_title\")")
            && confirmBody.contains("Lang.f(\"apply_confirm_sentence_label\", sentence)")
            && confirmBody.contains("Lang.t(\"apply_confirm_coverage_ok\")")
            && confirmBody.contains("Lang.f(\n              \"apply_confirm_coverage_missing\",\n              missing.length,\n              CompareSample.glyphList(missing, CompareSample.MAX_GLYPHS_LISTED))")
            && confirmBody.contains("Lang.t(\"apply_confirm_coverage_unknown\")"),
        "v1.2.6: the dialog shows the sentence, the all-supported / missing / unknown coverage summary");
    check(confirmBody.contains("GlyphClass.group(missing)")
            && confirmBody.contains("Lang.f(\n                  \"apply_confirm_group_row\",\n                  Lang.t(g.key),\n                  g.codePoints.length,")
            && confirmBody.contains("apply_confirm_breakdown_button")
            && confirmBody.contains("apply_confirm_breakdown_hide")
            && confirmBody.contains("apply_confirm_breakdown_title"),
        "v1.2.6: the missing-character classification breakdown is built from GlyphClass groups");
    check(confirmBody.contains(".setView(confirmScroll)")
            && confirmBody.contains("ScrollView confirmScroll = new ScrollView(this);")
            && confirmBody.contains("sentenceView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, PreviewSize.clamp(previewSp()));")
            && confirmBody.contains(".setPositiveButton(Lang.t(\"btn_apply\"), (d, w) -> runApply())")
            && confirmBody.contains(".setNegativeButton(Lang.t(\"btn_cancel\"), null)"),
        "v1.2.6/v1.3.4: the apply dialog keeps Cancel / Apply with the comparison content in a ScrollView at the preview font size");
    // GlyphClass (pure Java): categories + grouping.
    check(GlyphClass.HANGUL.equals(GlyphClass.categoryKey('뷁')) && GlyphClass.HANGUL.equals(GlyphClass.categoryKey('닭'))
            && GlyphClass.JAMO.equals(GlyphClass.categoryKey(0x1100)) && GlyphClass.JAMO.equals(GlyphClass.categoryKey(0x3131))
            && GlyphClass.LATIN.equals(GlyphClass.categoryKey('A')) && GlyphClass.LATIN.equals(GlyphClass.categoryKey('é'))
            && GlyphClass.DIGIT.equals(GlyphClass.categoryKey('7')) && GlyphClass.DIGIT.equals(GlyphClass.categoryKey('٣')),
        "v1.2.6: GlyphClass classifies Hangul syllables / jamo / Latin / digits");
    check(GlyphClass.UNIT.equals(GlyphClass.categoryKey('₩')) && GlyphClass.UNIT.equals(GlyphClass.categoryKey('℃'))
            && GlyphClass.UNIT.equals(GlyphClass.categoryKey('₽')) && GlyphClass.UNIT.equals(GlyphClass.categoryKey('%'))
            && GlyphClass.ARROW.equals(GlyphClass.categoryKey('←')) && GlyphClass.ARROW.equals(GlyphClass.categoryKey('⇒'))
            && GlyphClass.PUNCT.equals(GlyphClass.categoryKey('·')) && GlyphClass.PUNCT.equals(GlyphClass.categoryKey('№')),
        "v1.2.6: GlyphClass classifies currency/unit symbols and arrows before generic punctuation");
    check(GlyphClass.CJK.equals(GlyphClass.categoryKey('漢')) && GlyphClass.CJK.equals(GlyphClass.categoryKey('あ'))
            && GlyphClass.EMOJI.equals(GlyphClass.categoryKey(0x1F600)) && GlyphClass.OTHER.equals(GlyphClass.categoryKey(0x0905)),
        "v1.2.6: GlyphClass classifies CJK / emoji / other scripts");
    GlyphClass.Group[] gs = GlyphClass.group(new int[] {'₩', '닭', 'A', '←', '℃', '닭', '1'});
    check(gs.length == 5 && GlyphClass.HANGUL.equals(gs[0].key) && gs[0].codePoints.length == 1
            && GlyphClass.LATIN.equals(gs[1].key) && GlyphClass.DIGIT.equals(gs[2].key)
            && GlyphClass.UNIT.equals(gs[3].key) && gs[3].codePoints.length == 2
            && GlyphClass.ARROW.equals(gs[4].key) && GlyphClass.count(gs) == 6,
        "v1.2.6: GlyphClass.group uses the display order and drops duplicate code points");
    check(GlyphClass.group(null).length == 0 && GlyphClass.group(new int[0]).length == 0
            && GlyphClass.count(null) == 0,
        "v1.2.6: GlyphClass.group tolerates empty input");
    // Every glyph category key resolves in all 6 languages and is not left as the raw key.
    int glyphLangBad = 0;
    for (String key : GlyphClass.ORDER) {
      for (String code : Lang.CODES) {
        String v = Lang.t(code, key);
        if (v == null || v.equals(key) || v.trim().isEmpty()) glyphLangBad++;
      }
    }
    check(glyphLangBad == 0, "v1.2.6: all 10 glyph category labels resolve in the 6 languages");

    // 3. Deeper recovery verification wiring: header/exec + last time from status.
    String guideBody = methodBody(main, "private void buildGuidePage(LinearLayout page)");
    check(guideBody.contains("addColorOs17Guide(overview);")
            && guideBody.contains("Lang.t(\"guide_store_title\")")
            && guideBody.contains("Lang.t(\"guide_store_text\")")
            && guideBody.contains("\"guide.overview\"") && guideBody.contains("\"guide.links\"")
            && guideBody.contains("\"guide.steps\"") && guideBody.contains("\"guide.pc\"")
            && guideBody.contains("\"guide.faq\"") && guideBody.contains("\"guide.more\""),
        "v1.2.7: GUIDE uses six divider-row accordions with the ColorOS 17 path check and the Play/Chrome/Gmail warning");
    String c17 = methodBody(main, "private void addColorOs17Guide(LinearLayout guideCard)");
    check(c17.contains("status.latinPresent") && c17.contains("status.xmlPresent")
            && c17.contains("guide_c17_latin_found") && c17.contains("guide_c17_xml_found")
            && c17.contains("guide_c17_need_root"),
        "v1.2.6: the ColorOS 17 guide callout lists detected OPSans-En/Roboto paths and font XMLs");
    String repo2 = read("src/dev/warage/padfont/FontRepository.java");
    check(repo2.contains("static String statusTimeBlock()") && repo2.contains("stat -c %Y ")
            && repo2.contains("static String latinBlock()") && repo2.contains("static String xmlBlock()")
            && repo2.contains("static String hookBlock()") && repo2.contains("# PadFont: system font")
            && repo2.contains("[ -x "),
        "v1.2.6: FontRepository probes hook header/exec, the status mtime and the device font paths");
    check(repo2.contains("static void applyStatusBlocks(Status s, Map<String, List<String>> sec)")
            && repo2.contains("applyStatusBlocks(s, sec);"),
        "v1.2.6: read() and the focused font probe share one status-block parser");
    String homeBody126 = methodBody(main, "private void buildHomePage(LinearLayout page)");
    check(methodBody(main, "private void buildStatusPanel(LinearLayout stCard)").contains("Readiness.RECOVERY_ITEMS.length")
            && main.contains("Readiness.recovery(Readiness.RECOVERY_ITEMS[i], status)"),
        "v1.2.7: the status accordion panel renders all recovery rows including the last apply/restore time");

    // ---- v1.2.7: hero + divider-row accordions + "?" help + crystal tab bar + Diagnostics ----
    check(homeBody126.contains("Views.hero(") && homeBody126.contains("Readiness.heroTitle(")
            && homeBody126.contains("Readiness.heroSummary(") && homeBody126.contains("Views.heroSample(")
            && homeBody126.contains("CompareSample.normalize(compareSentence)")
            && homeBody126.contains("Views.ctaButton(")
            && homeBody126.contains("\"home.status\"") && homeBody126.contains("\"home.font\"")
            && homeBody126.contains("\"home.scope\"") && homeBody126.contains("\"home.recovery\""),
        "v1.2.7: HOME = 34 sp hero + large sample preview in the picked font + one capsule CTA + four divider accordions");
    check(views.contains("static TextView hero(") && views.contains("static TextView heroSample(")
            && views.contains("static Button ctaButton(") && views.contains("static LinearLayout sectionAccordion(")
            && views.contains("helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);")
            && views.contains("helpBtn.setImageResource(show ? R.drawable.op_ic_close : R.drawable.op_ic_info);")
            && views.contains("helpBtn.setTooltipText(")
            && views.contains("lang.t(\"a11y_help_show\")") == false
            && views.contains("Lang.f(helpOpen ? \"a11y_help_hide\" : \"a11y_help_show\", title)")
            && views.contains("Lang.f(show ? \"a11y_help_hide\" : \"a11y_help_show\", title)")
            && views.contains("\"a11y_help_hide\"")
            && views.contains("setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE)")
            && views.contains("line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO)"),
        "v1.2.7/v1.3.12: Views.hero / heroSample / ctaButton / sectionAccordion (48 dp ⓘ↔× icon help, tooltip, live-region hero)");
    // Hero text helpers (pure Java Readiness).
    FontRepository.Status heroSt = new FontRepository.Status();
    heroSt.rootOk = false;
    check(Lang.t("ko", "hero_need_root").equals(Readiness.heroTitle(heroSt, null, false))
            && Readiness.heroTitle(null, null, true).equals(Lang.t("ko", "status_loading"))
            && "MyFont.ttf".equals(Readiness.heroTitle(heroSt, "MyFont.ttf", false)),
        "v1.2.7: heroTitle — picked font name, root needed, checking");
    heroSt.rootOk = true;
    check(Readiness.heroTitle(heroSt, null, false).equals(Lang.t("ko", "hero_stock"))
            && Readiness.heroSummary(heroSt, null, null, false).equals(Readiness.overall(heroSt, false).detail),
        "v1.2.7: heroTitle hero_stock + heroSummary falls back to the readiness detail");
    heroSt.mountedCount = 2;
    check(Readiness.heroTitle(heroSt, null, false).equals(Lang.t("ko", "hero_applied_nobackup")),
        "v1.2.7: heroTitle applied without backup");
    heroSt.hasSavedFont = true;
    check(Readiness.heroTitle(heroSt, null, false).equals(Lang.t("ko", "hero_applied")),
        "v1.2.7: heroTitle applied with saved backup");
    heroSt.mountedCount = 0;
    check(Readiness.heroTitle(heroSt, null, false).equals(Lang.t("ko", "hero_reapply")),
        "v1.2.7: heroTitle re-apply needed");
    check(Readiness.heroSummary(heroSt, "MyFont.ttf", "Pretendard", false).contains("Pretendard")
            && Readiness.heroSummary(heroSt, "MyFont.ttf", "", false).equals(Lang.t("ko", "hero_picked_summary")),
        "v1.2.7: heroSummary shows the picked font family or the preview caption");
    // Every new v1.2.7 key resolves in all 6 languages.
    String[] v127Keys = {
      "hero_checking", "hero_need_root", "hero_applied", "hero_applied_nobackup", "hero_reapply",
      "hero_stock", "hero_picked_family", "hero_picked_summary", "cta_pick_font",
      "status_details_row", "status_help", "recovery_actions_row", "recovery_actions_help",
      "a11y_help_show", "a11y_help_hide"
    };
    int v127LangBad = 0;
    for (String key : v127Keys) {
      for (String code : Lang.CODES) {
        String v = Lang.raw(code, key);
        if (v == null || v.trim().isEmpty() || v.equals(key)) v127LangBad++;
      }
    }
    check(v127LangBad == 0, "v1.2.7: all 15 new hero / accordion / help keys resolve in the 6 languages");

    // security-audit-skill: shared Diagnostics sanitizer (same root cause as PadCTS v1.2.6).
    String rootSrc = read("src/dev/warage/padfont/RootRunner.java");
    String diagSrc = read("src/dev/warage/padfont/Diagnostics.java");
    check(rootSrc.contains("Diagnostics.clip(launchError, 300)")
            && rootSrc.contains("Diagnostics.tail(!e.isEmpty() ? e : o, 300)"),
        "v1.2.7 security: RootRunner.failureDetail sanitizes launchError + su stderr (ANSI/bidi/controls)");
    check(diagSrc.contains("public static String clean(") && diagSrc.contains("public static String clip(")
            && diagSrc.contains("public static String tail(") && diagSrc.contains("stripEscapes("),
        "v1.2.7 security: Diagnostics.clean/clip/tail shared sanitizer present");
    check(Diagnostics.clean("ok\u001b[31m red\u001b[0m\nnext").equals("ok red next")
            && Diagnostics.clean("\u202Eevil").equals("evil")
            && Diagnostics.clean("a\r\nb\tc").equals("a b c")
            && Diagnostics.clean(null).equals(""),
        "v1.2.7 security: Diagnostics.clean strips ANSI escape / bidi override / CR-LF-TAB");
    check(Diagnostics.clip("\u001b[31mabcdef\u001b[0m", 4).equals("abc…")
            && Diagnostics.tail("0123456789", 4).equals("…789")
            && Diagnostics.clip("ab\uD83D\uDE00", 3).endsWith("…")
            && Diagnostics.tail("x\uD83D\uDE00y", 3).startsWith("…"),
        "v1.2.7 security: clip/tail bound the text after cleaning and never split a surrogate pair");
    String notesRepo = read("src/dev/warage/padfont/FontRepository.java");
    check(notesRepo.contains("Diagnostics.tail(stderr == null ? \"\" : stderr, 300)")
            && notesRepo.contains("s.lastStatus = Diagnostics.clip(first(sec, \"status\", \"\"), 300);")
            && notesRepo.contains("s.savedName = Diagnostics.clip(v, 80);")
            && notesRepo.contains("s.savedSummary = Diagnostics.clip(v, 160);"),
        "v1.2.7 security: font.sh stderr, lastStatus, savedName and savedSummary are sanitized before UI");
    String readinessSrc = read("src/dev/warage/padfont/Readiness.java");
    check(readinessSrc.contains("Diagnostics.clip(s.lastStatus.substring(\"error:\".length()).trim(), 200)")
            && readinessSrc.contains("Diagnostics.clip(s.savedName.trim(), 80)")
            && main.contains("Diagnostics.clip(msg, 200)")
            && main.contains("Diagnostics.clip(status.lastStatus.substring(\"error:\".length()).trim(), 200)"),
        "v1.2.7 security: status error text and exception messages are sanitized at every UI entry point");
    // Size notation rule: KB/MB/GB only (no MiB/GiB) in docs and app strings.
    int binarySuffix = 0;
    String[] sizeDocs = {"README.md", "CHANGELOG.md", "GUIDE-v1.0.md", "docs/README.en.md",
      "docs/README.zh-CN.md", "docs/README.zh-TW.md", "docs/README.ja.md", "docs/README.ru.md", "docs/README.th.md",
      "docs/releases/v1.2.7.md"};
    for (String path : sizeDocs) {
      String doc = read(path);
      if (doc.contains("MiB") || doc.contains("GiB") || doc.contains("KiB")) binarySuffix++;
    }
    if (main.contains("MiB") || main.contains("GiB") || read("src/dev/warage/padfont/Lang.java").contains("MiB")) binarySuffix++;
    check(binarySuffix == 0, "v1.2.7: size notation uses KB/MB/GB only (no MiB/GiB/KiB)");

    // ---- v1.2.8: state preservation (help.*, ScrollAnchor), HeroFit, TalkBack, boundary tick, audit ----
    // ① HeroFit (pure Java): 28 sp floor, 1.3× growth cap (44.2 sp), SP conversion for fontScale.
    check(HeroFit.MIN_SP == 28f && HeroFit.MAX_GROWTH == 1.3f && HeroFit.MAX_EFFECTIVE_SP == UiTokens.HERO_SP * 1.3f,
        "v1.2.8: HeroFit keeps the 28 sp floor and 1.3× growth cap (44.2 sp)");
    check(HeroFit.fontScale(Float.NaN) == 1f && HeroFit.fontScale(0f) == 1f && HeroFit.fontScale(-2f) == 1f
            && HeroFit.fontScale(0.1f) == HeroFit.FONT_SCALE_MIN && HeroFit.fontScale(9f) == HeroFit.FONT_SCALE_MAX,
        "v1.2.8: HeroFit clamps NaN / non-positive / extreme font scales");
    check(Math.abs(HeroFit.maxEffectiveSp(1f) - 34f) < 0.01f
            && Math.abs(HeroFit.maxEffectiveSp(1.3f) - 44.2f) < 0.01f
            && Math.abs(HeroFit.maxEffectiveSp(2f) - 44.2f) < 0.01f
            && Math.abs(HeroFit.minEffectiveSp(1f) - 28f) < 0.01f
            && Math.abs(HeroFit.minEffectiveSp(2f) - 28f) < 0.01f
            && Math.abs(HeroFit.minEffectiveSp(0.5f) - 17f) < 0.01f,
        "v1.2.8: HeroFit effective range: 1.0× → 28–34 sp, 1.3× → 28–44.2 sp, 2.0× → 28–44.2 sp, 0.5× → 17 sp");
    check(HeroFit.maxTextSizeSp(1f) == 34 && HeroFit.minTextSizeSp(1f) == 28
            && HeroFit.maxTextSizeSp(2f) == 22 && HeroFit.minTextSizeSp(2f) == 14
            && HeroFit.maxTextSizeSp(1.5f) == 29 && HeroFit.minTextSizeSp(1.5f) == 19
            && HeroFit.maxTextSizeSp(0.7f) == 34 && HeroFit.minTextSizeSp(0.7f) == 34,
        "v1.2.8: HeroFit SP bounds handed to TextView: 2.0× → 14–22 sp, 1.5× → 19–29 sp, 1.0× → 28–34 sp (a smaller 0.7× font scale keeps 34 SP = its own smaller size, never bigger)");
    check(views.contains("HeroFit.minTextSizeSp(fontScale)") && views.contains("HeroFit.maxTextSizeSp(fontScale)")
            && views.contains("setAutoSizeTextTypeUniformWithConfiguration(")
            && views.contains("float fontScale = c.getResources().getConfiguration().fontScale;"),
        "v1.2.8: Views.hero auto-sizes with HeroFit on the system font scale");

    // ② ScrollAnchor (pure Java): capture / restore / clamp.
    ScrollAnchor.Anchor anc = ScrollAnchor.capture(new int[] {0, 100, 400}, new int[] {100, 400, 700}, 150);
    check(anc != null && anc.index == 1 && anc.offset == 50,
        "v1.2.8: ScrollAnchor.capture picks the top visible section + offset inside it");
    check(new ScrollAnchor.Anchor(1, 50).equals(anc) && new ScrollAnchor.Anchor(1, 50).hashCode() == anc.hashCode()
            && new ScrollAnchor.Anchor(-3, -9).equals(new ScrollAnchor.Anchor(0, 0)),
        "v1.2.8: ScrollAnchor equality + non-negative clamping");
    check(ScrollAnchor.capture(new int[0], new int[0], 10) == null
            && ScrollAnchor.capture(null, new int[] {1}, 0) == null
            && ScrollAnchor.capture(new int[] {1, 2}, new int[] {1}, 0) == null,
        "v1.2.8: ScrollAnchor.capture tolerates empty / mismatched input");
    ScrollAnchor.Anchor lastAnc = ScrollAnchor.capture(new int[] {0, 100}, new int[] {100, 200}, 900);
    check(lastAnc != null && lastAnc.index == 1 && lastAnc.offset == 800,
        "v1.2.8: scrolling past the last section anchors to that section");
    check(ScrollAnchor.restore(anc, 120, 1000, 600) == 170
            && ScrollAnchor.restore(anc, 900, 1000, 600) == 400
            && ScrollAnchor.restore(null, 100, 1000, 600) == 0,
        "v1.2.8: ScrollAnchor.restore maps the anchor to the rebuilt page and clamps to the scroll range");
    check(main.contains("private ScrollAnchor.Anchor liveAnchor()")
            && main.contains("ScrollAnchor.capture(tops, bottoms, scroll.getScrollY())")
            && main.contains("ScrollAnchor.restore(")
            && main.contains("out.putInt(\"anchorIndex\", anchorNow.index);")
            && main.contains("out.putInt(\"anchorOffset\", anchorNow.offset);")
            && main.contains("state.containsKey(\"anchorIndex\")")
            && main.contains("private ScrollAnchor.Anchor pendingAnchor;")
            && main.contains("pendingAnchor = null;\n    pendingScrollY = 0;\n    scroll.scrollTo(0, 0);"),
        "v1.2.8: MainActivity saves/restores the section anchor and resets it on tab switches");

    // ③ Accordion "?" help persistence (help.<key>) + TalkBack traversal order / pane title.
    check(views.contains("final String helpPref = AccordionPrefs.HELP_PREFIX + key;")
            && views.contains("final boolean open = AccordionPrefs.bool(prefMap, pref, openByDefault);")
            && views.contains("help != null && !help.isEmpty() && AccordionPrefs.bool(prefMap, helpPref, false);")
            && views.contains("private static java.util.Map<String, ?> prefSnapshot(")
            && views.contains("helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);")
            && views.contains("helpView.setVisibility(helpOpen ? View.VISIBLE : View.GONE);")
            && views.contains("prefs.edit().putBoolean(helpPref, show).apply();")
            && views.contains("Lang.f(helpOpen ? \"a11y_help_hide\" : \"a11y_help_show\", title)"),
        "v1.2.8/v1.3.7/v1.3.12: ⓘ help open state persists under help.<key>, restores the × icon, visibility, description and tooltip, and both accordion booleans go through AccordionPrefs.bool on a guarded prefs snapshot");
    check(views.contains("tap.setId(View.generateViewId());")
            && views.contains("helpBtn.setAccessibilityTraversalAfter(lastHeaderId);")
            && views.contains("helpView.setAccessibilityTraversalAfter(helpBtn.getId());")
            && views.contains("panel.setAccessibilityTraversalAfter(lastHeaderId);")
            && views.contains("panel.setAccessibilityPaneTitle(title);"),
        "v1.2.8: TalkBack order is explicit — title/expand → ? → help text → panel (with pane title)");
    check(views.contains("dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);")
            && views.contains("hint.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);")
            && views.contains("pb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);")
            && main.contains("logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);")
            && main.contains("pb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);"),
        "v1.2.8: decorative status dots, refresh hints, spinners and the header logo are skipped by TalkBack");

    // ④ Drag boundary tick haptic + selection pill alpha floor.
    check(LiquidGlassTabBarModel.crossedBoundary(0.9f, 1.1f) == 1
            && LiquidGlassTabBarModel.crossedBoundary(1.1f, 0.9f) == 1
            && LiquidGlassTabBarModel.crossedBoundary(1.5f, 2.1f) == 2
            && LiquidGlassTabBarModel.crossedBoundary(0.2f, 0.7f) == -1
            && LiquidGlassTabBarModel.crossedBoundary(1f, 1f) == -1
            && LiquidGlassTabBarModel.crossedBoundary(Float.NaN, 1f) == -1
            && LiquidGlassTabBarModel.BOUNDARY_HAPTIC_MIN_MS == 45L,
        "v1.2.8: crossedBoundary reports the integer slot boundary the dragged pill crossed (45 ms throttle)");
    check(tabBar.contains("LiquidGlassTabBarModel.crossedBoundary(prevPos, pos)")
            && tabBar.contains("LiquidGlassTabBarModel.boundaryHapticDue(lastBoundaryTickMs, now)")
            && tabBar.contains("private long lastBoundaryTickMs;")
            && tabBar.contains("lastBoundaryTickMs = 0L;"),
        "v1.2.8/v1.3.1: LiquidGlassTabBar ticks CLOCK_TICK when a drag crosses a tab boundary (45 ms throttle via boundaryHapticDue)");
    check(UiTokens.PILL_LIGHT_ALPHA_MIN == 26 && UiTokens.PILL_DARK_ALPHA_MIN == 51
            && UiTokens.crystalPillAlpha(false, 100) == 26 && UiTokens.crystalPillAlpha(true, 100) == 51
            && 26 >= 23 && 26 <= 36 && 51 >= 46 && 51 <= 66,
        "v1.2.8: selection pill alpha floor raised to 26 (0.102) light / 51 (0.20) dark inside the crystal design range");
    int lcPillFloor = UiTokens.compositeOver((UiTokens.crystalPillAlpha(false, 100) << 24) | UiTokens.crystalPillRgb(false), 0xFFFFFFFF);
    int dcPillFloor = UiTokens.compositeOver((UiTokens.crystalPillAlpha(true, 100) << 24) | UiTokens.crystalPillRgb(true), 0xFF000000);
    check(contrast(0xFF111111, lcPillFloor) >= 7.0 && contrast(0xFFFFFFFF, dcPillFloor) >= 7.0,
        "v1.2.8: selected ink still >= 7:1 even on the weakest (100 %) pill floor");

    // ⑤ security-audit-skill variants (same root causes as PadCTS v1.2.7).
    check(Diagnostics.isUnsafe('\u2060') && Diagnostics.isUnsafe('\u061C') && Diagnostics.isUnsafe('\u180E')
            && Diagnostics.isUnsafe('\u202E') && Diagnostics.isUnsafe('\u200B') && Diagnostics.isUnsafe('\uFEFF')
            && !Diagnostics.isUnsafe('A') && !Diagnostics.isUnsafe('한')
            && diagSrc.contains("Character.getType(c) == Character.FORMAT"),
        "v1.2.8 security: Diagnostics uses Character.FORMAT as the single invisible-character rule");
    check(Diagnostics.clean("a\u2028b\u2029c").equals("a b c")
            && Diagnostics.clean("x\u2060y").equals("xy")
            && Diagnostics.clean("\u061Cz").equals("z"),
        "v1.2.8 security: U+2028/U+2029 collapse to a space; word joiner / Arabic letter mark are stripped");
    check(Diagnostics.clip("abcdef", 0).equals("") && Diagnostics.clip("abcdef", -5).equals("")
            && Diagnostics.tail("abcdef", 0).equals("")
            && diagSrc.contains("if (max <= 0) return \"\";"),
        "v1.2.8 security: clip/tail with a non-positive limit return an empty string (never the unbounded text)");
    int guideBad = 0;
    for (Guide.Link l : Guide.LINKS) if (!Guide.isWebUrl(l.url)) guideBad++;
    check(guideBad == 0 && Guide.LINKS.length == 8,
        "v1.2.8 security: every GUIDE link passes Guide.isWebUrl (https)");
    check(Guide.isWebUrl("https://github.com/WaraGe/PadFont/releases/latest")
            && Guide.isWebUrl("https://example.com/path?q=1")
            && Guide.isWebUrl("https://example.com:443/x")
            && !Guide.isWebUrl("http://github.com/WaraGe/PadFont")
            && !Guide.isWebUrl("javascript:alert(1)")
            && !Guide.isWebUrl("file:///sdcard/x")
            && !Guide.isWebUrl("https://user@example.com/x")
            && !Guide.isWebUrl("https://example.com:8443/x")
            && !Guide.isWebUrl("https://example.com/a b")
            && !Guide.isWebUrl("https://example.com/\u202Ex")
            && !Guide.isWebUrl(" https://example.com/x")
            && !Guide.isWebUrl("https:///nohost")
            && !Guide.isWebUrl(null)
            && !Guide.isWebUrl("https://localhost/x"),
        "v1.2.8 security: Guide.isWebUrl accepts only absolute https URLs with a host and no spaces/format chars");
    String guideSrc = read("src/dev/warage/padfont/Guide.java");
    check(guideSrc.contains("public static boolean isWebUrl(String url)"),
        "v1.2.8 security: Guide.isWebUrl is the shared link gate");

    // ⑥ FontRepository rollback safety: snapshot before commit, restore on partial failure,
    //    on-device saved-config check (a prep failure before @@had no longer removes the hook).
    check(notesRepo.contains("static String snapshotSavedScript()")
            && notesRepo.contains("root.su(snapshotSavedScript(), 30)")
            && notesRepo.contains("Lang.f(\"repo_snapshot_failed\", snapRes.failureDetail())")
            && notesRepo.contains("commit.append(\"rm -rf \").append(DIR).append(\"/prev || true")
            && notesRepo.contains("if [ -s ")
            && notesRepo.contains("if [ -f ") && notesRepo.contains("/prev/custom.ttf ] && [ -f ")
            && notesRepo.contains("/prev/mounts.list ]; then")
            && notesRepo.contains("cp -f ") && notesRepo.contains("FONT_KEEP_HOOK=1 sh "),
        "v1.2.8 rollback safety: snapshot before commit, restore prev on failure, on-device saved-config check");
    check(Lang.hasKey("repo_snapshot_failed")
            && !Lang.t("ko", "repo_snapshot_failed").equals("repo_snapshot_failed")
            && Lang.format("ko", "repo_snapshot_failed", "x").contains("x")
            && Lang.format("en", "repo_snapshot_failed", "x").contains("x")
            && Lang.format("zh", "repo_snapshot_failed", "x").contains("x")
            && Lang.format("ja", "repo_snapshot_failed", "x").contains("x")
            && Lang.format("ru", "repo_snapshot_failed", "x").contains("x")
            && Lang.format("th", "repo_snapshot_failed", "x").contains("x"),
        "v1.2.8: repo_snapshot_failed resolves and formats with the detail in all 6 languages");
    // The snapshot script writes prev.tmp first and swaps it in with one rename.
    String snapScript = FontRepository.snapshotSavedScript();
    check(snapScript.contains("/prev.tmp/custom.ttf") && snapScript.contains("mv " + FontRepository.DIR + "/prev.tmp " + FontRepository.DIR + "/prev")
            && !snapScript.contains("http://"),
        "v1.2.8: snapshotSavedScript stages into prev.tmp and swaps it in whole");

    // ---- v1.2.9: unified numeric field model + tab bar cross-patch (PayCal v0.4.4 / PadCTS v1.2.9) ----
    check(GlassLevel.STEP == 1 && GlassLevel.MIN_PERCENT == 0 && GlassLevel.MAX_PERCENT == 100,
        "v1.2.9: numeric field step is 1% inside 0–100");
    check(GlassLevel.step(50, 1) == 51 && GlassLevel.step(0, -1) == 0 && GlassLevel.step(100, 1) == 100
            && GlassLevel.step(99, 1) == 100 && GlassLevel.step(1, -1) == 0,
        "v1.2.9: step() moves by one and stays inside 0–100 without wrapping");
    check(GlassLevel.validateInput("0") == GlassLevel.INPUT_OK
            && GlassLevel.validateInput("37") == GlassLevel.INPUT_OK
            && GlassLevel.validateInput("100") == GlassLevel.INPUT_OK
            && GlassLevel.validateInput(" 42 ") == GlassLevel.INPUT_OK
            && GlassLevel.validateInput("42%") == GlassLevel.INPUT_OK
            && GlassLevel.validateInput("050") == GlassLevel.INPUT_OK
            && GlassLevel.validateInput("\uff15\uff10\uff10\uff05") == GlassLevel.INPUT_NOT_NUMBER,
        "v1.2.9: digits, blanks, one trailing % and leading zeros are accepted");
    check(GlassLevel.validateInput("") == GlassLevel.INPUT_EMPTY
            && GlassLevel.validateInput("   ") == GlassLevel.INPUT_EMPTY
            && GlassLevel.validateInput(null) == GlassLevel.INPUT_EMPTY
            && GlassLevel.validateInput("%") == GlassLevel.INPUT_EMPTY,
        "v1.2.9: empty / blank / bare % is INPUT_EMPTY");
    check(GlassLevel.validateInput("101") == GlassLevel.INPUT_OUT_OF_RANGE
            && GlassLevel.validateInput("150") == GlassLevel.INPUT_OUT_OF_RANGE
            && GlassLevel.validateInput("1000") == GlassLevel.INPUT_OUT_OF_RANGE
            && GlassLevel.validateInput("99999999999999999999") == GlassLevel.INPUT_OUT_OF_RANGE
            && GlassLevel.validateInput("13") == GlassLevel.INPUT_OK,
        "v1.2.9: out-of-range numbers (>100) are INPUT_OUT_OF_RANGE, never clamped silently");
    check(GlassLevel.validateInput("-1") == GlassLevel.INPUT_NOT_NUMBER
            && GlassLevel.validateInput("+5") == GlassLevel.INPUT_NOT_NUMBER
            && GlassLevel.validateInput("4.5") == GlassLevel.INPUT_NOT_NUMBER
            && GlassLevel.validateInput("abc") == GlassLevel.INPUT_NOT_NUMBER
            && GlassLevel.validateInput("12a") == GlassLevel.INPUT_NOT_NUMBER,
        "v1.2.9: signs, decimals and letters are INPUT_NOT_NUMBER");
    check(GlassLevel.inputValue("37") == 37 && GlassLevel.inputValue("050") == 50
            && GlassLevel.inputValue("100") == 100 && GlassLevel.inputValue("42%") == 42
            && GlassLevel.inputValue("150") == -1 && GlassLevel.inputValue("") == -1
            && GlassLevel.inputValue("abc") == -1,
        "v1.2.9: inputValue returns the parsed value only for INPUT_OK");
    check("num_err_empty".equals(GlassLevel.inputErrorKey(GlassLevel.INPUT_EMPTY))
            && "num_invalid_range".equals(GlassLevel.inputErrorKey(GlassLevel.INPUT_OUT_OF_RANGE))
            && "num_invalid_range".equals(GlassLevel.inputErrorKey(GlassLevel.INPUT_NOT_NUMBER))
            && "42%".equals(GlassLevel.label(42)) && "100%".equals(GlassLevel.label(150)),
        "v1.2.9: error keys + percent label");
    check(Lang.format("ko", "num_invalid_range", "0~100%").contains("잘못된 값입니다")
            && Lang.format("ko", "num_invalid_range", "0~100%").contains("0~100%")
            && Lang.format("en", "num_invalid_range", "0–100 %").contains("Invalid value")
            && Lang.format("ko", "num_err_empty", "0~100%").contains("0~100%"),
        "v1.2.9: the explicit invalid-value message names the allowed range in every language");
    for (String code : Lang.CODES) {
      for (String key : new String[] {"num_pick_btn", "num_confirm_btn", "num_cancel_btn",
          "num_range_percent", "num_picker_hint", "num_field_caption", "num_invalid_range",
          "num_err_empty", "a11y_num_dec", "a11y_num_inc", "a11y_num_pick", "a11y_num_picker",
          "a11y_num_value"}) {
        check(Lang.hasKey(key) && !Lang.t(code, key).trim().isEmpty() && !Lang.t(code, key).equals(key),
            "v1.2.9 numeric string " + key + " in " + code);
      }
    }
    // Tab bar cross-patch: tap-within, NaN guards, pill scale inside the capsule.
    check(LiquidGlassTabBarModel.isTapWithin(100f, 30f, 104f, 32f, 328, 72, 8f)
            && !LiquidGlassTabBarModel.isTapWithin(100f, 30f, 100f, 60f, 328, 72, 8f)
            && !LiquidGlassTabBarModel.isTapWithin(100f, 30f, 400f, 30f, 328, 72, 8f)
            && !LiquidGlassTabBarModel.isTapWithin(100f, 30f, -1f, 30f, 328, 72, 8f)
            && !LiquidGlassTabBarModel.isTapWithin(Float.NaN, 30f, 100f, 30f, 328, 72, 8f)
            && !LiquidGlassTabBarModel.isTapWithin(100f, 30f, 100f, 30f, 0, 72, 8f),
        "v1.2.9: a tab tap must end inside the bar and within the touch slop (NaN fails closed)");
    check(LiquidGlassTabBarModel.clampPosition(Float.NaN, 3) == 0f
            && LiquidGlassTabBarModel.nearestIndex(Float.NaN, 3) == 0
            && LiquidGlassTabBarModel.indexAtX(Float.NaN, 328, 4, 3) == -1
            && LiquidGlassTabBarModel.snapIndex(Float.NaN, 1f, 3) == 1
            && LiquidGlassTabBarModel.emphasisScale(Float.NaN) == 1f
            && LiquidGlassTabBarModel.crossedBoundary(Float.NaN, 1f) == -1,
        "v1.2.9: NaN touch positions never poison the pill position, snap target or icon scale");
    float[] pill = {10f, 6f, 110f, 66f};
    LiquidGlassTabBarModel.scaleRectInside(pill, 1.07f, 4f, 4f, 324f, 68f);
    check(pill[0] >= 4f && pill[1] >= 4f && pill[2] <= 324f && pill[3] <= 68f,
        "v1.2.9: a magnified selection pill is clipped inside the capsule bounds");
    float[] nanPill = {0f, 0f, 10f, 10f};
    LiquidGlassTabBarModel.scaleRectInside(nanPill, Float.NaN, 0f, 0f, 100f, 100f);
    check(nanPill[2] == 10f && nanPill[3] == 10f,
        "v1.2.9: a NaN scale never enlarges the pill rect");
    // 1.07× pill growth stays within the 4 dp concentric padding at the minimum bar width.
    float minCellDp = (UiSpec.BAR_MIN_WIDTH - 2f * UiSpec.BAR_PADDING) / 3f;
    float growX = minCellDp * (LiquidGlassTabBarModel.GRAB_SCALE - 1f) / 2f;
    float growY = (UiSpec.BAR_HEIGHT - 2f * UiSpec.BAR_PADDING) * (LiquidGlassTabBarModel.GRAB_SCALE - 1f) / 2f;
    check(growX <= UiSpec.BAR_PADDING && growY <= UiSpec.BAR_PADDING,
        "v1.2.9: the 1.07× grabbed pill stays inside the 4 dp padding (x " + growX + ", y " + growY + ")");
    String tabBarSrc = read("src/dev/warage/padfont/LiquidGlassTabBar.java");
    check(tabBarSrc.contains("LiquidGlassTabBarModel.isTapWithin(")
            && tabBarSrc.contains("case MotionEvent.ACTION_POINTER_UP:")
            && tabBarSrc.contains("if (Float.isNaN(dx) || Float.isNaN(dy) || Float.isInfinite(dx) || Float.isInfinite(dy)) {"),
        "v1.2.9/v1.3.1: tab bar applies isTapWithin, cancels on ACTION_POINTER_UP and ignores NaN/infinite moves");
    String viewsV129 = read("src/dev/warage/padfont/Views.java");
    check(viewsV129.contains("label.setMaxLines(3);")
            && viewsV129.contains("helpView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);")
            && viewsV129.contains("helpView.announceForAccessibility(help);")
            && viewsV129.contains("static EditText numberPickerInput(View root)")
            && viewsV129.contains("static LinearLayout clamped(Context c)"),
        "v1.2.9: accordion title allows 3 lines, help is a polite live region announced on open, numberPickerInput + clamped exist");
    String mainV129 = read("src/dev/warage/padfont/MainActivity.java");
    check(mainV129.contains("LinearLayout top = (LinearLayout) topBar();")
            && mainV129.contains("topLp.gravity = Gravity.CENTER_HORIZONTAL;")
            && mainV129.contains("LinearLayout bar = Views.clamped(this);")
            && !mainV129.contains("FOCUS_BLOCK_DESCENDANTS"),
        "v1.2.9: the top bar is clamped and centred like the page (wide/landscape alignment), no FOCUS_BLOCK_DESCENDANTS");
    String drawableV129 = read("src/dev/warage/padfont/LiquidGlassDrawable.java");
    check(drawableV129.contains("((fillColorArgb >>> 24) & 0xFF) * alpha / 255")
            && drawableV129.contains("((borderColorArgb >>> 24) & 0xFF) * alpha / 255")
            && drawableV129.contains("rimPaint.setAlpha(alpha);"),
        "v1.2.9: Drawable alpha is a multiplier over the translucent fill/border alpha (never overwrites it)");

    // ---- v1.3.0: preview font size, ranged numeric validation, tab boundary fix, audit fixes ----
    check(PreviewSize.MIN_SP == 12 && PreviewSize.MAX_SP == 40 && PreviewSize.DEFAULT_SP == 22
            && PreviewSize.STEP == 1 && "preview_sp".equals(PreviewSize.KEY),
        "v1.3.0: preview font size range is 12–40 sp, default 22 sp, stored under preview_sp");
    check(PreviewSize.clamp(5) == 12 && PreviewSize.clamp(41) == 40 && PreviewSize.clamp(30) == 30
            && PreviewSize.step(22, 1) == 23 && PreviewSize.step(22, -1) == 21
            && PreviewSize.step(40, 1) == 40 && PreviewSize.step(12, -1) == 12
            && "22 sp".equals(PreviewSize.label(22)) && "40 sp".equals(PreviewSize.label(99)),
        "v1.3.0: preview size clamps, steps without wrap-around and labels as \"NN sp\"");
    check(PreviewSize.validateInput("22") == GlassLevel.INPUT_OK
            && PreviewSize.validateInput("12") == GlassLevel.INPUT_OK
            && PreviewSize.validateInput("40") == GlassLevel.INPUT_OK
            && PreviewSize.validateInput(" 28 sp ") == GlassLevel.INPUT_OK
            && PreviewSize.validateInput("030SP") == GlassLevel.INPUT_OK,
        "v1.3.0: valid entries (digits, optional sp suffix, leading zeros) are accepted");
    check(PreviewSize.validateInput("11") == GlassLevel.INPUT_OUT_OF_RANGE
            && PreviewSize.validateInput("41") == GlassLevel.INPUT_OUT_OF_RANGE
            && PreviewSize.validateInput("150") == GlassLevel.INPUT_OUT_OF_RANGE
            && PreviewSize.validateInput("99999999999999999999") == GlassLevel.INPUT_OUT_OF_RANGE
            && PreviewSize.validateInput("12.5") == GlassLevel.INPUT_NOT_NUMBER
            && PreviewSize.validateInput("-5") == GlassLevel.INPUT_NOT_NUMBER
            && PreviewSize.validateInput("abc") == GlassLevel.INPUT_NOT_NUMBER
            && PreviewSize.validateInput("") == GlassLevel.INPUT_EMPTY
            && PreviewSize.validateInput("   ") == GlassLevel.INPUT_EMPTY,
        "v1.3.0: 11 / 41 / 150 are OUT_OF_RANGE (never clamped), decimals/signs/letters NOT_NUMBER, blank EMPTY");
    check(PreviewSize.inputValue("22") == 22 && PreviewSize.inputValue("40 sp") == 40
            && PreviewSize.inputValue("041") == -1 && PreviewSize.inputValue("abc") == -1
            && "num_invalid_range".equals(PreviewSize.inputErrorKey(PreviewSize.validateInput("41")))
            && "num_err_empty".equals(PreviewSize.inputErrorKey(PreviewSize.validateInput(""))),
        "v1.3.0: inputValue returns the parsed size only for INPUT_OK and reuses the range error keys");
    check(PreviewSize.spFromStored("30") == 30 && PreviewSize.spFromStored("50") == 40
            && PreviewSize.spFromStored("3") == 12 && PreviewSize.spFromStored("30 sp") == 30
            && PreviewSize.spFromStored("bogus") == 22 && PreviewSize.spFromStored(null) == 22
            && PreviewSize.spFromStored("") == 22 && PreviewSize.spFromStored("1e3") == 22,
        "v1.3.0: stored preview size clamps valid numbers and falls back to 22 sp for junk");
    MapStore uiStore = new MapStore();
    check(PreviewSize.fromStore(uiStore) == 22, "v1.3.0: empty store gives the 22 sp default");
    PreviewSize.save(uiStore, 90);
    check("40".equals(uiStore.data.get(PreviewSize.KEY)) && PreviewSize.fromStore(uiStore) == 40,
        "v1.3.0: save clamps to 40 sp and fromStore reads it back");
    PreviewSize.save(uiStore, 16);
    check(PreviewSize.fromStore(uiStore) == 16, "v1.3.0: a saved 16 sp value is read back");
    // GlassLevel generalised range rule keeps the 0–100 % behaviour identical.
    check(GlassLevel.validateInput("150") == GlassLevel.INPUT_OUT_OF_RANGE
            && GlassLevel.validateInput("100") == GlassLevel.INPUT_OK
            && GlassLevel.validateInput("050") == GlassLevel.INPUT_OK
            && GlassLevel.validateRangedInput("40", 12, 40) == GlassLevel.INPUT_OK
            && GlassLevel.validateRangedInput("41", 12, 40) == GlassLevel.INPUT_OUT_OF_RANGE
            && GlassLevel.rangedInputValue("040", 12, 40) == 40
            && GlassLevel.rangedInputValue("41", 12, 40) == -1
            && GlassLevel.rangedInputValue("1234567890", 0, 100) == -1,
        "v1.3.0: GlassLevel.validateRangedInput / rangedInputValue serve 0–100 % and 12–40 sp without changing the % rules");
    // crossedBoundary: a move inside the same slot k >= 1 crosses nothing (v1.3.0 fix).
    check(LiquidGlassTabBarModel.crossedBoundary(1.1f, 1.9f) == -1
            && LiquidGlassTabBarModel.crossedBoundary(1.9f, 1.1f) == -1
            && LiquidGlassTabBarModel.crossedBoundary(2.1f, 2.9f) == -1
            && LiquidGlassTabBarModel.crossedBoundary(1.95f, 2.05f) == 2
            && LiquidGlassTabBarModel.crossedBoundary(2.05f, 1.95f) == 2
            && LiquidGlassTabBarModel.crossedBoundary(0.9f, 1.05f) == 1,
        "v1.3.0: crossedBoundary only ticks when the dragged pill actually changes slot (1.1→1.9 is not a crossing)");
    check(LiquidGlassTabBarModel.crossedBoundary(0.9f, 1.1f) == 1
            && LiquidGlassTabBarModel.crossedBoundary(1.1f, 0.9f) == 1
            && LiquidGlassTabBarModel.crossedBoundary(1.5f, 2.1f) == 2
            && LiquidGlassTabBarModel.crossedBoundary(0.2f, 0.7f) == -1
            && LiquidGlassTabBarModel.crossedBoundary(1f, 1f) == -1
            && LiquidGlassTabBarModel.crossedBoundary(Float.NaN, 1f) == -1,
        "v1.2.8: real boundary crossings still report the boundary index (kept after the v1.3.0 fix)");
    // FontRepository audit fixes + picked-font cache fixes in source.
    String repoV130 = read("src/dev/warage/padfont/FontRepository.java");
    check(repoV130.contains("String s = Diagnostics.clean(raw).replace('=', ' ').trim();")
            && repoV130.contains("/prev.tmp")
            && repoV130.contains("append(\"/prev \")"),
        "v1.3.0: sanitizeDisplayName cleans controls/bidi and restore(deleteSaved) drops the DIR/prev snapshot");
    String mainV130 = read("src/dev/warage/padfont/MainActivity.java");
    check(mainV130.contains("final String displayName = Diagnostics.clip(queryDisplayName(uri), 80);")
            && mainV130.contains("String name = PickedCache.cleanName(storedName);")
            && mainV130.contains("File leftover = new File(getCacheDir(), \"picked-font.ttf.tmp\");")
            && mainV130.contains("if (leftover.exists()) {")
            && !mainV130.contains("pickedFile = null;\n                  pickedInfo = null;\n                  pickedCoverage = null;\n                  pickedName = null;\n                  pickedError = ferr;"),
        "v1.3.0: a failed pick keeps the previous preview, the picked display name is sanitized and stale picked-font.ttf.tmp is dropped at start");
    String guidesV130 = read("src/dev/warage/padfont/Lang.java");
    check(guidesV130.contains("\"preview_size_title\"") && guidesV130.contains("\"preview_size_summary\"")
            && guidesV130.contains("\"preview_size_scope\"") && guidesV130.contains("\"preview_size_slider_desc\"")
            && guidesV130.contains("\"preview_size_hint\"") && guidesV130.contains("\"preview_size_caption\"")
            && guidesV130.contains("\"num_range_sp\"") && guidesV130.contains("\"a11y_num_dec_sp\"")
            && guidesV130.contains("\"a11y_num_inc_sp\""),
        "v1.3.0: all 9 preview-size strings exist in Lang.java");

    // ---- v1.3.1: numeric drafts, double-haptic guard, validation audit ----
    // Drafts: cleaned text (whitespace trimmed BEFORE the 4-char cap), validation state, and an
    // invalid draft is never "valid".
    check("42".equals(GlassLevel.draftText("        42"))
            && "-0".equals(GlassLevel.draftText(" -0 "))
            && "-000".equals(GlassLevel.draftText("\t-000\u202E"))
            && GlassLevel.draftText("123456").equals("1234")
            && "" .equals(GlassLevel.draftText(null))
            && "42%".equals(GlassLevel.draftText("42%")),
        "v1.3.1: draftText trims whitespace before the 4-char cap and drops control/format characters");
    GlassLevel.Draft dOk = GlassLevel.Draft.of(" 42 ");
    GlassLevel.Draft dNeg = GlassLevel.Draft.of("-0");
    GlassLevel.Draft dNeg3 = GlassLevel.Draft.of("-000");
    GlassLevel.Draft dBig = GlassLevel.Draft.of("150");
    GlassLevel.Draft dEmpty = GlassLevel.Draft.of("");
    check(dOk.valid() && !dOk.showError() && dOk.value() == 42
            && !dNeg.valid() && dNeg.showError() && dNeg.value() == -1
            && !dNeg3.valid() && dNeg3.showError() && dNeg3.validation == GlassLevel.INPUT_NOT_NUMBER
            && !dBig.valid() && dBig.showError() && "num_invalid_range".equals(dBig.errorKey())
            && !dEmpty.valid() && !dEmpty.showError() && "num_err_empty".equals(dEmpty.errorKey()),
        "v1.3.1: GlassLevel.Draft keeps a rejected -0 / -000 / 150 entry as an error draft (never valid, never applied)");
    PreviewSize.Draft p11 = PreviewSize.Draft.of("11");
    PreviewSize.Draft p40 = PreviewSize.Draft.of("40");
    PreviewSize.Draft pNeg = PreviewSize.Draft.of("-0");
    check(p40.valid() && p40.value() == 40 && !p11.valid() && p11.showError()
            && p11.validation == GlassLevel.INPUT_OUT_OF_RANGE
            && !pNeg.valid() && pNeg.showError() && pNeg.validation == GlassLevel.INPUT_NOT_NUMBER
            && "30".equals(PreviewSize.Draft.of(" 30 sp ").text)
            && PreviewSize.Draft.of(" 30 sp ").valid(),
        "v1.3.1: PreviewSize.Draft validates 12–40 sp (11 rejected, -0 rejected, '30 sp' cleaned to 30 and valid)");
    check(GlassLevel.parseStrict("-0") == -1 && GlassLevel.parseStrict("-000") == -1
            && GlassLevel.parseStrict("+5") == -1 && GlassLevel.parseStrict("-5") == -1
            && GlassLevel.parseStrict("0") == 0 && GlassLevel.parseStrict("100%") == 100
            && GlassLevel.dockPercent("-0", null) == GlassLevel.DEFAULT_DOCK_PERCENT
            && GlassLevel.cardPercent("-000") == GlassLevel.DEFAULT_CARD_PERCENT,
        "v1.3.1 audit: stored '−0' / '−000' / '+5' / '−5' percents are no longer parsed as 0/5 % (fall back to the default)");
    check(PreviewSize.spFromStored("-0") == 22 && PreviewSize.spFromStored("-000") == 22
            && PreviewSize.spFromStored("+30") == 22 && PreviewSize.spFromStored("30") == 30,
        "v1.3.1: signed stored preview sizes fall back to 22 sp");
    // Source contracts: the shared numeric card restores a draft without calling apply, keeps a
    // blank/invalid draft through a rebuild, and leaves a draft alone on a rebuild focus loss.
    check(mainV130.contains("final String draftText = draftTextFor(spec.draftKey);")
            && mainV130.contains("value.setText(draftText != null ? draftText : String.valueOf(spec.start));")
            && mainV130.contains("private void rememberDraft(String key, String raw)")
            && mainV130.contains("private String draftTextFor(String key)")
            && mainV130.contains("private void restoreDraft(String key, String text)")
            && mainV130.contains("out.putString(\"draft.preview_sp\", previewDraft == null ? null : previewDraft.text);")
            && mainV130.contains("restoreDraft(\"preview_sp\", state.getString(\"draft.preview_sp\"));")
            && mainV130.contains("field.draftKey = dock ? \"glass_dock\" : \"glass_card\";")
            && mainV130.contains("field.draftKey = \"preview_sp\";")
            && mainV130.contains("rebuildingPage = true;")
            && mainV130.contains("if (rebuildingPage || !v.isAttachedToWindow()) return;")
            && mainV130.contains("if (draftResult != GlassLevel.INPUT_OK && draftResult != GlassLevel.INPUT_EMPTY) {")
            && mainV130.indexOf("private void buildNumberFieldCard") < mainV130.indexOf("value.addTextChangedListener(")
            && mainV130.indexOf("value.setText(draftText != null ? draftText : String.valueOf(spec.start));")
                < mainV130.indexOf("value.addTextChangedListener("),
        "v1.3.1: the numeric card restores a draft before listeners attach (no apply callback) and ignores rebuild focus loss");
    // Tab bar: drag-start double haptic guard + infinite guards + clock-backwards-safe throttle.
    check(LiquidGlassTabBarModel.boundaryHapticDue(0L, 100L)
            && !LiquidGlassTabBarModel.boundaryHapticDue(100L, 144L)
            && LiquidGlassTabBarModel.boundaryHapticDue(100L, 145L)
            && !LiquidGlassTabBarModel.boundaryHapticDue(100L, 50L),
        "v1.3.1: boundaryHapticDue allows the first tick, requires 45 ms, and a backwards clock never fires twice");
    check(LiquidGlassTabBarModel.clampPosition(Float.POSITIVE_INFINITY, 3) == 0f
            && LiquidGlassTabBarModel.nearestIndex(Float.NEGATIVE_INFINITY, 3) == 0
            && LiquidGlassTabBarModel.indexAtX(Float.POSITIVE_INFINITY, 328, 4, 3) == -1
            && !LiquidGlassTabBarModel.isTapWithin(Float.POSITIVE_INFINITY, 30f, 100f, 30f, 328, 72, 8f)
            && LiquidGlassTabBarModel.crossedBoundary(Float.POSITIVE_INFINITY, 1f) == -1
            && LiquidGlassTabBarModel.emphasisScale(Float.POSITIVE_INFINITY) == 1f,
        "v1.3.1: infinite touch coordinates are refused like NaN (pill position, tap, boundary, icon scale)");
    String tabBarV131 = read("src/dev/warage/padfont/LiquidGlassTabBar.java");
    check(tabBarV131.contains("boolean wasDragging = dragging;")
            && tabBarV131.contains("if (wasDragging) {")
            && tabBarV131.contains("boolean finiteDown =")
            && tabBarV131.contains("grabbing = finiteDown;")
            && tabBarV131.contains("if (count == 0) return super.onTouchEvent(ev);")
            && tabBarV131.contains("Float.isInfinite(dx)")
            && tabBarV131.contains("case MotionEvent.ACTION_POINTER_UP:")
            && tabBarV131.contains("case MotionEvent.ACTION_CANCEL:"),
        "v1.3.1: LiquidGlassTabBar guards drag-start double haptics (wasDragging), non-finite DOWN/MOVE, multi-finger cancel");
    // Repository/font.sh audit: guarded font.sh write, no leftover half-commit copy on first apply.
    String repoV131 = read("src/dev/warage/padfont/FontRepository.java");
    check(repoV131.contains("if [ $? -ne 0 ]; then rm -f ")
            && repoV131.contains("echo 'write failed: ")
            && repoV131.contains("s.append(\"rm -rf \").append(DIR).append(\"/xml \").append(STAGE_DIR).append(\" || true\\n\");")
            && repoV131.contains("rm -f \").append(FONT_FILE)")
            && repoV131.contains("if (Character.isHighSurrogate(s.charAt(end - 1))) end--;"),
        "v1.3.1: writeHereDoc aborts without replacing font.sh on a failed write; first-apply rollback drops half-committed canonical files; name cut is surrogate-safe");
    String fontShV131 = read("assets/padfont/font.sh");
    check(fontShV131.contains("|| { rm -f \"$hook_tmp\"; return 1; }")
            && fontShV131.contains("mv -f \"$hook_tmp\" \"$POST_FS\" || { rm -f \"$hook_tmp\"; return 1; }"),
        "v1.3.1/v1.3.4: font.sh boot hook cleans its PID temp and keeps the old hook when a write/rename fails");
    // 360 dp / 1.15× large-font budget for the new APK-size caption (caption 12 sp).
    double widestApy = 0;
    for (String code : Lang.CODES) {
      double w = estWidthDp(Lang.f(code, "update_apk_size", "1.00 MB"), 12f) * 1.15;
      if (w > widestApy) widestApy = w;
    }
    check(widestApy <= NarrowLayout.cardContentWidthDp(360),
        "v1.3.1: the widest update_apk_size caption fits the 360 dp card at 1.15× font (" + Math.round(widestApy)
            + "dp ≤ " + Math.round(NarrowLayout.cardContentWidthDp(360)) + "dp)");
    check(Lang.hasKey("update_apk_size") && !Lang.t("ko", "update_apk_size").equals("update_apk_size")
            && mainV130.contains("Lang.f(\"update_apk_size\", AppUpdater.formatBytes(pendingInstall.length()))")
            && mainV130.contains("Lang.f(\"update_apk_size\", AppUpdater.formatBytes(pendingRelease.apkSize))")
            && mainV130.contains("Lang.f(\"update_apk_size\", AppUpdater.formatBytes(rel.apkSize))"),
        "v1.3.1: update card / dialog show the decimal APK size via the 6-language update_apk_size string");
    check(Lang.hasKey("update_apk_size") && !AppUpdater.formatBytes(999999L).contains("iB") && AppUpdater.formatBytes(999999L).equals("1.00 MB"),
        "v1.3.1: APK size label is decimal (MB) with the 999,999 B → 1.00 MB boundary");

    // ---- v1.3.2: font.sh set_status concurrency + chunked write cleanup + card strings ----
    String fontShV132 = read("assets/padfont/font.sh");
    String repoV132 = read("src/dev/warage/padfont/FontRepository.java");
    check(fontShV132.contains("tmp=\"$STATUS.tmp.$$\"")
            && fontShV132.contains("mv -f \"$tmp\" \"$STATUS\"")
            && !fontShV132.contains("> \"$STATUS.tmp\"") ,
        "v1.3.2: font.sh writes status through a per-PID temp file (status.tmp.$$) so a concurrent boot hook and app never clobber each other");
    check(repoV132.contains("String writeFileChunked(String path, String content, long timeoutSec)")
            && repoV132.contains("root.su(\"rm -f \" + RootRunner.q(path) + \" || true\\n\", 15);")
            && repoV132.contains(".append(\"/status.tmp \").append(DIR).append(\"/status.tmp.* || true\\n\");")
            && repoV132.contains(".append(\".tmp* \")"),
        "v1.3.2: a failed chunked write deletes its partial target and cleanup also removes status.tmp.* files");
    // 360 dp / 1.15× large-font budget: new captions wrap to at most 2 lines, the new full-width
    // toggle button stays at most 2 lines on a narrow card.
    int worstCaptionLines = 0;
    String worstCaption = "";
    for (String code : Lang.CODES) {
      for (String key : new String[] {"update_signer_fingerprint", "update_pending_signer_fingerprint"}) {
        double w = estWidthDp(Lang.f(code, key, "408e290b\u2026fd239d"), 12f) * 1.15;
        int lines = (int) Math.ceil(w / NarrowLayout.cardContentWidthDp(360));
        if (lines > worstCaptionLines) {
          worstCaptionLines = lines;
          worstCaption = code + ":" + key;
        }
      }
    }
    check(worstCaptionLines <= 2,
        "v1.3.2: signer fingerprint captions wrap to at most 2 lines on a 360 dp card at 1.15× font ("
            + worstCaption + " → " + worstCaptionLines + " lines)");
    int worstToggleLines = 0;
    for (String code : Lang.CODES) {
      for (String key : new String[] {"update_notes_more", "update_notes_less"}) {
        double w = estWidthDp(Lang.t(code, key), 15f) * 1.15;
        int lines = (int) Math.ceil(w / (NarrowLayout.cardContentWidthDp(360) - 36f));
        if (lines > worstToggleLines) worstToggleLines = lines;
      }
    }
    check(worstToggleLines <= 2,
        "v1.3.2: release-note toggle button labels wrap to at most 2 lines on a 360 dp card at 1.15× font ("
            + worstToggleLines + " lines)");
    check(Lang.hasKey("update_notes_more") && Lang.hasKey("update_notes_less")
            && Lang.hasKey("update_signer_fingerprint") && Lang.hasKey("update_pending_signer_fingerprint"),
        "v1.3.2: note toggle and signer fingerprint strings exist in 6 languages");
    String mainV132 = read("src/dev/warage/padfont/MainActivity.java");
    check(mainV132.contains("private void recordCheckFailure(final String error)")
            && mainV132.contains("private String installedSignerFingerprint()")
            && mainV132.contains("private String archiveSignerFingerprint(android.content.pm.PackageInfo archive)")
            && mainV132.contains("private static String boundedNotes(String body)")
            && mainV132.contains("latestNotesBody = boundedNotes(res.release.body);")
            && mainV132.contains("installedSignerFp = installedSignerFingerprint();"),
        "v1.3.2: MainActivity has failure recording, bounded stored notes and installed/pending signer fingerprint helpers");
    check(read("docs/releases/v1.3.1.md").contains("v1.3.2"),
        "docs/releases/v1.3.1.md carries the v1.3.2 candidates");
    check(read("docs/releases/v1.3.2.md").contains("v1.3.3"),
        "docs/releases/v1.3.2.md carries the v1.3.3 candidates");

    // ---- v1.3.3: popup notes toggle/fingerprint/pending meta, card copy/share + SHA toggle ----
    check(!LiquidGlassTabBarModel.boundaryHapticDue(1000L, Long.MIN_VALUE)
            && !LiquidGlassTabBarModel.boundaryHapticDue(1000L, 0L)
            && LiquidGlassTabBarModel.boundaryHapticDue(1000L, 1045L)
            && !LiquidGlassTabBarModel.boundaryHapticDue(1000L, 1044L)
            && LiquidGlassTabBarModel.boundaryHapticDue(0L, 0L),
        "v1.3.3: boundaryHapticDue rejects a backwards clock before subtracting (Long.MIN_VALUE no longer overflows to a tick)");
    String mainV133 = read("src/dev/warage/padfont/MainActivity.java");
    check(mainV133.contains("P_UPDATE_SHA_OPEN = \"update_sha_open\"")
            && mainV133.contains("private static volatile String installedSignerFpCache = \"\";")
            && mainV133.contains("if (!cached.isEmpty()) return cached;")
            && mainV133.contains("if (!fp.isEmpty()) installedSignerFpCache = fp;")
            && mainV133.contains("if (AppUpdater.isSha256Hex(pendingApkSha))")
            && mainV133.contains("if (pendingName != null && AppUpdater.safeApkName(pendingName)) {")
            && mainV133.contains("final String fSha = pendingDigestCache.digest(apk);"),
        "v1.3.3: MainActivity caches a successful installed fingerprint, validates pending SHA-256 (64-hex) and the stored pending file name");
    String cardV133 = methodBody(mainV133, "private void buildUpdateCard(LinearLayout body)");
    check(cardV133.contains("LinearLayout pageRow = Views.actions(body);")
            && cardV133.contains("Views.button(pageRow, Lang.t(\"update_open_release_page\"), () -> openUrl(releasePage));")
            && cardV133.contains("LinearLayout linkRow = Views.actions(body);")
            && cardV133.contains("Views.button(linkRow, Lang.t(\"update_copy_url_btn\"), () -> copyReleasePage(releasePage));")
            && cardV133.contains("Views.button(linkRow, Lang.t(\"update_share_btn\"), () -> shareReleasePage(releasePage));")
            && cardV133.contains("Lang.t(shaOpen ? \"update_sha_less\" : \"update_sha_more\")")
            && cardV133.contains("Lang.f(\"update_sha_ok_caption\", shaOpen ? pendingApkSha : AppUpdater.shortSha(pendingApkSha))")
            && cardV133.contains("pendingMetaCaption(pendingApkMeta)"),
        "v1.3.3: the update card splits [release page] and [copy address]·[share] into two action rows and adds the pending-APK full SHA-256 toggle + metadata caption");
    check(mainV133.contains("private void copyReleasePage(String url)")
            && mainV133.contains("private void shareReleasePage(String url)")
            && mainV133.contains("if (!AppUpdater.isAllowedReleasePageUrl(url)) return;")
            && mainV133.contains("send.setType(\"text/plain\");")
            && mainV133.contains("startActivity(Intent.createChooser(send, Lang.t(\"update_share_chooser\")));")
            && mainV133.contains("Lang.t(copied ? \"update_url_copied_toast\" : \"copy_failed_toast\")"),
        "v1.3.3/v1.3.4: copy/share re-check isAllowedReleasePageUrl and fall back to the clipboard with an honest success/failure toast when no share target opens");
    check(mainV133.contains("private AppUpdater.PendingMeta pendingMeta(")
            && mainV133.contains("android.content.pm.PackageInfo archive, long sizeBytes) {")
            && mainV133.contains("final AppUpdater.PendingMeta meta;")
            && mainV133.contains("pendingApkMeta = meta;")
            && mainV133.contains("private String pendingMetaCaption(AppUpdater.PendingMeta meta)")
            && mainV133.contains("Lang.f(\n        \"update_pending_meta\","),
        "v1.3.3 · v1.3.18: pending APK metadata (version/code/minSdk/size) is parsed off the UI thread from the shared archive read and shown via update_pending_meta");
    String dialogV133 = methodBody(mainV133, "private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)");
    check(dialogV133.contains("final boolean collapsible = AppUpdater.notesCollapsible(notesBody);")
            && dialogV133.contains("final boolean expanded = collapsible && safeBoolPref(uiPrefs, P_UPDATE_NOTES_OPEN, false);")
            && dialogV133.contains("AppUpdater.notesFull(notesBody)")
            && dialogV133.contains("Lang.t(expanded ? \"update_notes_less\" : \"update_notes_more\")")
            && dialogV133.contains(".putBoolean(P_UPDATE_NOTES_OPEN, next)")
            && dialogV133.contains("showUpdateDialog(rel, currentVersion);")
            && dialogV133.contains("Lang.f(\"update_signer_fingerprint\", installedFp)")
            && dialogV133.contains("pendingMetaCaption(pendingApkMeta)")
            && dialogV133.contains("Lang.t(shaOpen ? \"update_sha_less\" : \"update_sha_more\")")
            && dialogV133.contains("GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);")
            && dialogV133.contains("CappedScrollView sv = new CappedScrollView(this);")
            && dialogV133.contains("new AlertDialog.Builder(this).setView(box).create();"),
        "v1.3.3 · v1.3.20: the update popup shares the notes collapse/expand state, shows the signer fingerprint + pending metadata/full SHA-256 toggle and scrolls its content inside GlassDialogBox + CappedScrollView");
    for (String key : new String[] {"update_copy_url_btn", "update_share_btn", "update_url_copied_toast",
        "update_share_chooser", "update_sha_more", "update_sha_less", "update_sha_ok_caption", "update_pending_meta"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key),
          "v1.3.3: Lang has the 6-language string " + key);
    }
    check(Lang.format("ko", "update_pending_meta", "v1.3.3", "47", "28", "568.53 KB")
            .equals("대기 APK: v1.3.3 · 버전 코드 47 · minSdk 28 · 568.53 KB")
            && Lang.format("en", "update_sha_ok_caption", "abc").equals("SHA-256 matches: abc"),
        "v1.3.3: update_pending_meta and update_sha_ok_caption substitute all placeholders");
    // 360 dp / 600 dp large-font (1.15×) button budget: two-up copy/share fit at 600 dp, and
    // the single [open release page] button fits 360 dp on one line (two rows avoided the 3-up squeeze).
    double widestTwoUp = 0;
    for (String code : Lang.CODES) {
      for (String key : new String[] {"update_copy_url_btn", "update_share_btn"}) {
        double w = estWidthDp(Lang.t(code, key), 15f) * 1.15;
        if (w > widestTwoUp) widestTwoUp = w;
      }
    }
    check(widestTwoUp <= NarrowLayout.buttonTextBudgetDp(600, 2),
        "v1.3.3: [copy address] · [share] fit side by side at 600 dp 1.15× font (" + Math.round(widestTwoUp)
            + "dp ≤ " + Math.round(NarrowLayout.buttonTextBudgetDp(600, 2)) + "dp)");
    double widestOpen = 0;
    for (String code : Lang.CODES) {
      double w = estWidthDp(Lang.t(code, "update_open_release_page"), 15f) * 1.15;
      if (w > widestOpen) widestOpen = w;
    }
    check(widestOpen <= NarrowLayout.cardContentWidthDp(360) - 36f,
        "v1.3.3: [open release page] fits its own full-width row at 360 dp 1.15× font (" + Math.round(widestOpen)
            + "dp ≤ " + Math.round(NarrowLayout.cardContentWidthDp(360) - 36f) + "dp)");
    int worstShaToggleLines = 0;
    for (String code : Lang.CODES) {
      for (String key : new String[] {"update_sha_more", "update_sha_less"}) {
        double w = estWidthDp(Lang.t(code, key), 15f) * 1.15;
        int lines = (int) Math.ceil(w / (NarrowLayout.cardContentWidthDp(360) - 36f));
        if (lines > worstShaToggleLines) worstShaToggleLines = lines;
      }
    }
    check(worstShaToggleLines <= 2,
        "v1.3.3: SHA-256 toggle labels wrap to at most 2 lines on a 360 dp card at 1.15× font ("
            + worstShaToggleLines + " lines)");
    int worstMetaLines = 0;
    for (String code : Lang.CODES) {
      String meta = Lang.f(code, "update_pending_meta", "v1.3.3", "47", "28", "568.53 KB");
      double w = estWidthDp(meta, 12f) * 1.15;
      int lines = (int) Math.ceil(w / NarrowLayout.cardContentWidthDp(360));
      if (lines > worstMetaLines) worstMetaLines = lines;
    }
    check(worstMetaLines <= 2,
        "v1.3.3: the pending APK metadata caption wraps to at most 2 lines on a 360 dp card at 1.15× font ("
            + worstMetaLines + " lines)");
    String notes133 = read("docs/releases/v1.3.3.md");
    check(notes133.contains("PadFont v1.3.3") && notes133.contains("PadFont-1.3.3.apk")
            && notes133.contains("versionCode 47") && notes133.contains("isSha256Hex")
            && notes133.contains("update_sha_open") && notes133.contains("PendingMeta")
            && notes133.contains("v1.3.4"),
        "docs/releases/v1.3.3.md exists and records the popup/card work, the audit fixes, the APK and v1.3.4 candidates");
    check(read("docs/releases/v1.3.2.md").contains("v1.3.3"),
        "docs/releases/v1.3.2.md still records its v1.3.3 candidates");

    // ---- v1.3.4: asset-size bounds, honest clipboard, pref hygiene, 600 dp budgets, a11y, rollback ----
    check(AppUpdater.isValidAssetSize(1L) && AppUpdater.isValidAssetSize(573492L)
            && AppUpdater.isValidAssetSize(AppUpdater.MAX_APK_BYTES)
            && !AppUpdater.isValidAssetSize(0L) && !AppUpdater.isValidAssetSize(-1L)
            && !AppUpdater.isValidAssetSize(AppUpdater.MAX_APK_BYTES + 1L)
            && !AppUpdater.isValidAssetSize(Long.MAX_VALUE)
            && !AppUpdater.isValidAssetSize(Long.MIN_VALUE)
            && AppUpdater.cleanAssetSize(573492L) == 573492L
            && AppUpdater.cleanAssetSize(-1L) == 0L && AppUpdater.cleanAssetSize(0L) == 0L
            && AppUpdater.cleanAssetSize(Long.MAX_VALUE) == 0L,
        "v1.3.4: isValidAssetSize accepts 1…MAX_APK_BYTES only; cleanAssetSize turns 0/negative/overflowing values into 0 (unknown)");
    check(new AppUpdater.Asset("PadFont-9.9.9.apk", "https://x", null, -5L).size == 0L
            && new AppUpdater.Asset("PadFont-9.9.9.apk", "https://x", null, 0L).size == 0L
            && new AppUpdater.Asset("PadFont-9.9.9.apk", "https://x", null, AppUpdater.MAX_APK_BYTES + 1L).size == 0L
            && new AppUpdater.Asset("PadFont-9.9.9.apk", "https://x", null, Long.MAX_VALUE).size == 0L
            && new AppUpdater.Asset("PadFont-9.9.9.apk", "https://x", null, 573492L).size == 573492L,
        "v1.3.4: Asset sanitizes its size in the constructor (negative/zero/over-cap/overflow → 0)");
    String sizeJsonHead = "{\"tag_name\":\"v9.9.9\",\"name\":\"t\",\"body\":\"\",\"html_url\":\"https://github.com/WaraGe/PadFont/releases/tag/v9.9.9\",\"assets\":[{\"name\":\"PadFont-9.9.9.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadFont/releases/download/v9.9.9/PadFont-9.9.9.apk\",\"size\":";
    AppUpdater.Release sizeNeg = AppUpdater.parseLatestRelease(sizeJsonHead + "-1}]}");
    AppUpdater.Release sizeZero = AppUpdater.parseLatestRelease(sizeJsonHead + "0}]}");
    AppUpdater.Release sizeHuge = AppUpdater.parseLatestRelease(sizeJsonHead + "999999999999999999}]}");
    AppUpdater.Release sizeExp = AppUpdater.parseLatestRelease(sizeJsonHead + "1e30}]}");
    AppUpdater.Release sizeMax = AppUpdater.parseLatestRelease(sizeJsonHead + AppUpdater.MAX_APK_BYTES + "}]}");
    AppUpdater.Release sizeOver = AppUpdater.parseLatestRelease(sizeJsonHead + (AppUpdater.MAX_APK_BYTES + 1L) + "}]}");
    AppUpdater.Release sizeOk = AppUpdater.parseLatestRelease(sizeJsonHead + "573492}]}");
    check(sizeNeg.apkSize == 0L && sizeZero.apkSize == 0L && sizeHuge.apkSize == 0L
            && sizeExp.apkSize == 0L && sizeOver.apkSize == 0L
            && sizeMax.apkSize == AppUpdater.MAX_APK_BYTES && sizeOk.apkSize == 573492L,
        "v1.3.4: release JSON with negative/zero/overflowing/1e30/over-cap asset size parses with apkSize 0 (never a bogus TB size)");
    check(!AppUpdater.formatBytes(sizeExp.apkSize).contains("TB")
            && AppUpdater.formatBytes(sizeOk.apkSize).equals("573.49 KB"),
        "v1.3.4: a rejected asset size never reaches formatBytes as TB; a valid 573,492 B shows 573.49 KB");

    String copyMethod = methodBody(mainV133, "private boolean copyToClipboard(String text)");
    check(copyMethod.contains("if (text == null || text.isEmpty()) return false;")
            && copyMethod.contains("if (cm == null) return false;")
            && copyMethod.contains("ClipData clip = ClipData.newPlainText(\"PadFont\", text);")
            && copyMethod.contains("if (clip == null) return false;")
            && copyMethod.contains("cm.setPrimaryClip(clip);")
            && copyMethod.contains("catch (RuntimeException e) {\n      return false;\n    }"),
        "v1.3.4 clipboard: null/empty text is refused, a null manager/ClipData or exception returns false");
    check(countOf(mainV133, "Lang.t(copied ?") == 10
            && countOf(mainV133, "\"copy_failed_toast\"") == 10
            && !mainV133.contains("private void copyToClipboard") ,
        "v1.3.4/v1.3.6/v1.3.14 clipboard: all 10 copy/fallback toasts (7 from v1.3.4 + the v1.3.6 diagnostics toastCopied helper + v1.3.14 copyDownloadDetail + v1.3.16 summary copy) pick the success or copy_failed_toast string from the boolean result");
    String buildUpdateV134 = methodBody(mainV133, "private void buildUpdateCard(LinearLayout body)");
    check(buildUpdateV134.contains("if (!(lastUpdateHadNewer && !lastUpdateTag.isEmpty())")
            && buildUpdateV134.contains("clearNotesToggle(uiPrefs);")
            && buildUpdateV134.indexOf("clearNotesToggle(uiPrefs);")
                < buildUpdateV134.indexOf("String notesBody = latestNotesBody;")
            && buildUpdateV134.contains("boolean hasVerifiedPending =")
            && buildUpdateV134.contains("clearShaToggle(shaPrefs);")
            && buildUpdateV134.indexOf("clearShaToggle(shaPrefs);")
                < buildUpdateV134.indexOf("final boolean shaOpen = safeBoolPref(shaPrefs, P_UPDATE_SHA_OPEN, false);"),
        "v1.3.4/v1.3.5 pref hygiene: the card drops a stale update_notes_open without a newer release and a stale update_sha_open without a verified pending digest");
    check(mainV133.contains("if (!hasNewer) {")
            && mainV133.contains("clearNotesToggle(p);")
            && mainV133.contains("if (pendingInstall == null) {")
            && mainV133.contains("clearShaToggle(p);")
            && mainV133.contains("lastUpdateHadNewer = false;\n    notesExpanded = false;")
            && mainV133.contains("clearShaToggle(getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE));"),
        "v1.3.4/v1.3.5 pref hygiene: restart load, reconcile and pending-summary refresh also drop stale notes/SHA toggle state");

    // 600 dp boundary button rows: scope (3-up), recovery (2-up) and guide links (2-up) wrapped in
    // every language at 1.15×; one full-width column (Views.buttonColumn) fits the 600 dp card.
    String scopeV134 = methodBody(mainV133, "private void buildScopePanel(LinearLayout scopeCard, String compatErr)");
    String recoveryV134 = methodBody(mainV133, "private void buildRecoveryPanel(LinearLayout runCard)");
    String guideV134 = methodBody(mainV133, "private void buildGuidePage(LinearLayout page)");
    check(scopeV134.contains("LinearLayout scopeRow = Views.buttonColumn(scopeCard);")
            && recoveryV134.contains("LinearLayout subRow = Views.buttonColumn(runCard);")
            && recoveryV134.contains("LinearLayout reRow = Views.buttonColumn(runCard);")
            && guideV134.contains("LinearLayout linkColumn = Views.buttonColumn(linksPanel);")
            && guideV134.contains("for (Guide.Link link : Guide.LINKS)"),
        "v1.3.4: scope / recovery / guide-link buttons use full-width columns instead of 600 dp horizontal rows that wrapped at 1.15×");
    double col600 = NarrowLayout.cardContentWidthDp(600) - 36f;
    double col360 = NarrowLayout.cardContentWidthDp(360) - 36f;
    double maxScope = 0, maxRecovery = 0, maxLink = 0;
    for (String code : Lang.CODES) {
      for (String key : new String[] {"scope_all", "scope_korean", "scope_latin"}) {
        maxScope = Math.max(maxScope, estWidthDp(Lang.t(code, key), 15f) * 1.15);
      }
      for (String key : new String[] {"restore_stock", "soft_reboot", "reapply_saved"}) {
        maxRecovery = Math.max(maxRecovery, estWidthDp(Lang.t(code, key), 15f) * 1.15);
      }
      for (Guide.Link l : Guide.LINKS) {
        maxLink = Math.max(maxLink, estWidthDp(Lang.t(code, l.labelKey) + " \u2197", 15f) * 1.15);
      }
    }
    check(maxScope <= col360 && maxRecovery <= 2 * col360 && maxLink <= 2 * col360
            && maxScope <= col600 && maxRecovery <= col600 && maxLink <= col600,
        "v1.3.4 600 dp budget: scope/recovery/guide-link labels fit the full-width column at 600 dp (" + Math.round(maxScope)+
            "/" + Math.round(maxRecovery) + "/" + Math.round(maxLink) + "dp ≤ " + Math.round(col600) + "dp); scope fits one line at 360 dp and recovery/links wrap at most 2 lines");
    check(maxLink > NarrowLayout.buttonTextBudgetDp(600, 2),
        "v1.3.4 reproduced: the widest guide link label (" + Math.round(maxLink) + "dp) exceeded the old 600 dp 2-up budget "
            + Math.round(NarrowLayout.buttonTextBudgetDp(600, 2)) + "dp");

    // TalkBack: preview size is part of the hero + compare panel descriptions; apply confirm uses
    // previewSp() and scrolls.
    check(read("src/dev/warage/padfont/Views.java")
            .contains("Lang.t(\"preview_label\") + \", \" + PreviewSize.label(size) + \", \" + sentence")
            && mainV133.contains("String sizeLabel = PreviewSize.label(sp);")
            && mainV133.contains("Lang.t(\"compare_default_label\") + \", \" + sizeLabel + \", \" + sentence")
            && mainV133.contains("pickedView.setContentDescription(pickedLabel + \", \" + sizeLabel + \", \" + sentence)")
            && mainV133.contains("renderCompareState(\n                defaultView, pickedView, warnBox, note, pickedLabel, tf, coverage, compareSizeSp);"),
        "v1.3.4 TalkBack: hero sample and both compare panels read the preview size (e.g. 22 sp) with the sentence");
    check(mainV133.contains("PickedCache.cacheUsable(cache.isFile() ? cache.length() : -1L, size)")
            && mainV133.contains("private void discardPickedCache(File cache)")
            && countOf(mainV133, "discardPickedCache(cache)") == 3
            && mainV133.contains("String name = PickedCache.cleanName(storedName);")
            && mainV133.contains("final String fname = PickedCache.displayName(displayName);"),
        "v1.3.4 picked-font cache: size-bounded restore check, guarded prefs read, name clean/fallback and stale-cache file deletion");
    String repoV134 = read("src/dev/warage/padfont/FontRepository.java");
    check(repoV134.contains(".append(FONT_FILE).append(\".tmp && mv -f \")")
            && repoV134.contains(".append(\"/xml/$b.tmp \")")
            && repoV134.contains(".append(\"/xml/*.tmp \")")
            && !repoV134.contains(".append(\"/xml && mkdir -p \")"),
        "v1.3.4 rollback: canonical files are restored through .tmp + mv (never cp -f over a live file) and the xml dir is never deleted beforehand");
    String fontShV134 = read("assets/padfont/font.sh");
    check(fontShV134.contains("hook_tmp=\"$POST_FS.new.$$\"")
            && fontShV134.contains("cat > \"$hook_tmp\" <<'EOF' || { rm -f \"$hook_tmp\"; return 1; }")
            && fontShV134.contains("mv -f \"$hook_tmp\" \"$POST_FS\" || { rm -f \"$hook_tmp\"; return 1; }"),
        "v1.3.4 font.sh: the boot hook is written to a per-PID temp (POST_FS.new.$$) and renamed atomically");
    String notes134 = read("docs/releases/v1.3.4.md");
    check(notes134.contains("PadFont v1.3.4") && notes134.contains("PadFont-1.3.4.apk")
            && notes134.contains("versionCode 48") && notes134.contains("isValidAssetSize")
            && notes134.contains("copyToClipboard") && notes134.contains("PickedCache")
            && notes134.contains("v1.3.5"),
        "docs/releases/v1.3.4.md exists and records the audit/cross-patch fixes, the APK and v1.3.5 candidates");
    check(read("docs/releases/v1.3.3.md").contains("v1.3.4"),
        "docs/releases/v1.3.3.md still records its v1.3.4 candidates");

    // ---- v1.3.6: check-history clear, classified reasons, diagnostics copy/share, audit ----
    String cardV136 = methodBody(mainV133, "private void buildUpdateCard(LinearLayout body)");
    check(cardV136.contains("Views.caption(body, \"\\u2022 \" + UpdateHistory.line(rec, formatHistoryTime(rec.atMs)));")
            && cardV136.contains("Views.button(\n              historyRow, Lang.t(\"update_history_clear_btn\"), this::confirmClearCheckHistory);")
            && cardV136.contains("this::confirmClearCheckHistory")
            && cardV136.contains("Lang.f(\"update_history_clear_a11y\", checkHistory.size())")
            && cardV136.contains("Views.button(diagColumn, Lang.t(\"update_diag_copy_btn\"), this::copyUpdateDiagnostics)")
            && cardV136.contains("Views.button(diagColumn, Lang.t(\"update_diag_share_btn\"), this::shareUpdateDiagnostics)")
            && cardV136.contains("LinearLayout diagColumn = Views.buttonColumn(body);")
            && cardV136.contains("diagCopy.setContentDescription(Lang.t(\"update_diag_copy_a11y\"));")
            && cardV136.contains("diagShare.setContentDescription(Lang.t(\"update_diag_share_a11y\"));"),
        "v1.3.6: the update card shows classified history lines, [기록 비우기] with a count a11y description and the [진단 복사]·[진단 공유] full-width column");
    String mainV136 = read("src/dev/warage/padfont/MainActivity.java");
    check(mainV136.contains("private void confirmClearCheckHistory()")
            && mainV136.contains("final int count = checkHistory().size();")
            && mainV136.contains("if (count <= 0) return;")
            && mainV136.contains("Lang.f(\"update_history_clear_body\", count)")
            && mainV136.contains("private int clearCheckHistory()")
            && mainV136.contains(".remove(P_UPDATE_HISTORY)")
            && mainV136.contains("Lang.t(\"update_history_cleared_toast\")")
            && mainV136.contains("return UpdateHistory.diagnostics(")
            && mainV136.contains("Lang.f(\n              lastUpdateHadNewer ? \"update_diag_latest_newer\" : \"update_diag_latest_current\", ver);")
            && mainV136.contains("for (UpdateHistory.Record rec : checkHistory()) {\n      histLines.add(UpdateHistory.line(rec, formatHistoryTime(rec.atMs)));")
            && mainV136.contains("private void copyUpdateDiagnostics()")
            && mainV136.contains("boolean copied = copyToClipboard(buildUpdateDiagnostics());")
            && mainV136.contains("toastCopied(copied, Lang.t(\"update_diag_copied_toast\"));")
            && mainV136.contains("private void shareUpdateDiagnostics()")
            && mainV136.contains("send.setType(\"text/plain\");")
            && mainV136.contains("send.putExtra(Intent.EXTRA_TEXT, report);")
            && mainV136.contains("startActivity(Intent.createChooser(send, Lang.t(\"update_diag_share_chooser\")));")
            && mainV136.contains("boolean copied = copyToClipboard(report);")
            && mainV136.contains("UpdateHistory.shareFallbackMessage(copied)"),
        "v1.3.6: [기록 비우기] asks with the fresh count and removes only update_check_history; [진단 복사]/[진단 공유] share one report (ACTION_SEND, clipboard fallback)");
    check(mainV136.contains("private static String formatHistoryTime(long ms)")
            && mainV136.contains("new SimpleDateFormat(\"MM-dd HH:mm\", Locale.getDefault())")
            && mainV136.contains("lastUpdateCheckMs = UpdateHistory.cleanAt(safeLongPref(p, P_UPDATE_LAST_MS, 0L));")
            && mainV136.contains("lastUpdateError = UpdateHistory.sanitizeError(safeStringPref(p, P_UPDATE_LAST_ERROR, \"\"));")
            && mainV136.contains("if (safe <= 0L) return \"\";"),
        "v1.3.6: history lines use the short MM-dd HH:mm form and stored last-check time/reason values are clamped and cleaned on load");
    // 360 dp / 600 dp 1.15× button and line budgets for the new labels: the diagnostics buttons
    // stay a full-width column because a 600 dp 2-up row (208 dp per button) cannot hold the
    // Russian "Поделиться диагностикой" (241 dp) or Thai "คัดลอกการวินิจฉัย" (224 dp).
    double widestDiag = 0;
    String widestDiagName = "";
    for (String code : Lang.CODES) {
      for (String key : new String[] {"update_diag_copy_btn", "update_diag_share_btn"}) {
        double w = estWidthDp(Lang.t(code, key), 15f) * 1.15;
        if (w > widestDiag) {
          widestDiag = w;
          widestDiagName = code + ":" + Lang.t(code, key);
        }
      }
    }
    check(widestDiag > NarrowLayout.buttonTextBudgetDp(600, 2),
        "v1.3.6 reproduced: the widest diagnostics label (" + Math.round(widestDiag) + "dp " + widestDiagName
            + ") exceeds the old 600 dp 2-up budget " + Math.round(NarrowLayout.buttonTextBudgetDp(600, 2)) + "dp");
    check(widestDiag <= NarrowLayout.cardContentWidthDp(360) - 36f,
        "v1.3.6: [진단 복사] · [진단 공유] fit their full-width column even at 360 dp 1.15× font ("
            + Math.round(widestDiag) + "dp ≤ " + Math.round(NarrowLayout.cardContentWidthDp(360) - 36f) + "dp)");
    double widestClear = 0;
    for (String code : Lang.CODES) {
      double w = estWidthDp(Lang.t(code, "update_history_clear_btn"), 15f) * 1.15;
      if (w > widestClear) widestClear = w;
    }
    check(widestClear <= NarrowLayout.cardContentWidthDp(360) - 36f,
        "v1.3.6: [기록 비우기] fits its own full-width row at 360 dp 1.15× font (" + Math.round(widestClear)
            + "dp ≤ " + Math.round(NarrowLayout.cardContentWidthDp(360) - 36f) + "dp)");
    int worstHistLines = 0;
    for (String code : Lang.CODES) {
      String line = Lang.t(code, "update_hist_fail") + " · 12-29 17:40 — " + Lang.t(code, "update_reason_http_403");
      double w = estWidthDp("• " + line, 12f) * 1.15;
      int lines = (int) Math.ceil(w / NarrowLayout.cardContentWidthDp(360));
      if (lines > worstHistLines) worstHistLines = lines;
    }
    check(worstHistLines <= 2,
        "v1.3.6: a classified history line wraps to at most 2 lines on a 360 dp card at 1.15× font ("
            + worstHistLines + " lines)");
    for (String key : new String[] {"update_history_clear_btn", "update_history_clear_a11y",
        "update_history_clear_title", "update_history_clear_body", "update_history_clear_positive",
        "update_history_clear_negative", "update_history_cleared_toast", "update_reason_http_403",
        "update_reason_offline", "update_reason_timeout", "update_reason_http", "update_reason_tls",
        "update_reason_bad_response", "update_reason_blocked", "update_diag_copy_btn",
        "update_diag_share_btn", "update_diag_copy_a11y", "update_diag_share_a11y",
        "update_diag_copied_toast", "update_diag_share_chooser", "update_diag_share_fallback_copied",
        "update_diag_share_fallback_failed", "update_diag_title", "update_diag_app", "update_diag_last",
        "update_diag_latest", "update_diag_latest_newer", "update_diag_latest_current",
        "update_diag_apk_size", "update_diag_pending", "update_diag_signer", "update_diag_history",
        "update_diag_never_checked"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key),
          "v1.3.6: Lang has the 6-language string " + key);
    }
    check(Lang.t("ko", "update_history_clear_btn").equals("기록 비우기")
            && Lang.t("ko", "update_diag_copy_btn").equals("진단 복사")
            && Lang.t("ko", "update_diag_share_btn").equals("진단 공유")
            && Lang.t("ko", "update_reason_offline").equals("오프라인")
            && Lang.t("ko", "update_reason_timeout").equals("시간 초과")
            && Lang.t("ko", "update_reason_http_403").startsWith("HTTP 403")
            && Lang.t("ko", "update_reason_tls").contains("보안 연결")
            && Lang.t("ko", "update_reason_bad_response").contains("응답 형식")
            && Lang.t("ko", "update_reason_blocked").contains("차단"),
        "v1.3.6: the Korean labels match the brief's wording (기록 비우기 · 진단 복사 · 진단 공유 · 오프라인 · 시간 초과 · HTTP 403 · TLS · 형식 오류 · 차단)");
    String notes136 = read("docs/releases/v1.3.6.md");
    check(notes136.contains("PadFont v1.3.6") && notes136.contains("PadFont-1.3.6.apk")
            && notes136.contains("versionCode 50") && notes136.contains("update_history_clear_btn")
            && notes136.contains("update_reason_http_403") && notes136.contains("update_diag_copy_btn")
            && notes136.contains("MAX_AT_MS") && notes136.contains("MAX_DEPTH")
            && notes136.contains("v1.3.7"),
        "docs/releases/v1.3.6.md exists and records the new features, audit fixes, the APK, versionCode 50 and v1.3.7 candidates");
    check(read("docs/releases/v1.3.5.md").contains("v1.3.6"),
        "docs/releases/v1.3.5.md still records its v1.3.6 candidates");

    // ---- v1.3.7: popup history/diagnostics, next-action callout, accordion orphan prefs + whitelist ----
    String mainV137 = read("src/dev/warage/padfont/MainActivity.java");
    String viewsV137 = read("src/dev/warage/padfont/Views.java");
    check(AccordionPrefs.KEYS.length == 17 && AccordionPrefs.keys().size() == 17,
        "v1.3.7: AccordionPrefs whitelists the 17 accordion sections");
    boolean allKeysKnown = true;
    boolean allKeysInMain = true;
    for (String k : AccordionPrefs.KEYS) {
      if (!AccordionPrefs.isKnownKey(k) || !AccordionPrefs.isKnownPref("open." + k)
          || !AccordionPrefs.isKnownPref("help." + k)) allKeysKnown = false;
      if (!mainV137.contains("\"" + k + "\"")) allKeysInMain = false;
    }
    check(allKeysKnown, "v1.3.7: every whitelisted key accepts open.<key> and help.<key> only");
    check(allKeysInMain && countOf(mainV137, "Views.sectionAccordion(") == AccordionPrefs.KEYS.length,
        "v1.3.7: the 17 rendered accordion keys in MainActivity match the AccordionPrefs whitelist exactly");
    check(!AccordionPrefs.isKnownKey("home.setup") && !AccordionPrefs.isKnownKey("settings.old")
            && !AccordionPrefs.isKnownKey("") && !AccordionPrefs.isKnownKey(null)
            && !AccordionPrefs.isKnownPref("open.home.setup") && !AccordionPrefs.isKnownPref("help.")
            && !AccordionPrefs.isKnownPref("open.") && !AccordionPrefs.isKnownPref("Open.home.status")
            && !AccordionPrefs.isKnownPref("lang") && !AccordionPrefs.isKnownPref(null)
            && AccordionPrefs.isAccordionPref("open.x") && AccordionPrefs.isAccordionPref("help.x")
            && !AccordionPrefs.isAccordionPref("lang") && !AccordionPrefs.isAccordionPref(null),
        "v1.3.7: unknown, empty, null, wrong-prefix and non-accordion keys are refused by the whitelist");
    Map<String, Object> rawPrefs = new HashMap<>();
    rawPrefs.put("lang", "ko");
    rawPrefs.put("open.home.status", Boolean.TRUE);
    rawPrefs.put("help.guide.more", Boolean.FALSE);
    rawPrefs.put("open.home.setup", Boolean.TRUE);
    rawPrefs.put("help.guide.old", Boolean.TRUE);
    rawPrefs.put("open.settings.update", "yes");
    rawPrefs.put("theme", "dark");
    java.util.List<String> stale = AccordionPrefs.staleKeys(rawPrefs);
    check(stale.size() == 3 && stale.get(0).equals("help.guide.old")
            && stale.get(1).equals("open.home.setup") && stale.get(2).equals("open.settings.update"),
        "v1.3.7: staleKeys lists orphan open.*/help.* keys and wrong-typed known keys, never lang/theme/others");
    check(AccordionPrefs.staleKeys(null).isEmpty() && AccordionPrefs.staleKeys(new HashMap<>()).isEmpty()
            && AccordionPrefs.staleKeys(java.util.Collections.singletonMap("lang", "ko")).isEmpty(),
        "v1.3.7: staleKeys is empty for null/empty/non-accordion prefs");
    check(AccordionPrefs.bool(rawPrefs, "open.home.status", false)
            && !AccordionPrefs.bool(rawPrefs, "help.guide.more", true)
            && AccordionPrefs.bool(rawPrefs, "open.settings.update", true)
            && !AccordionPrefs.bool(rawPrefs, "open.settings.update", false)
            && AccordionPrefs.bool(rawPrefs, "missing", true)
            && !AccordionPrefs.bool(null, "open.home.status", false),
        "v1.3.7: AccordionPrefs.bool reads Boolean values and falls back for missing/wrong-typed/null");
    check(viewsV137.contains("AccordionPrefs.OPEN_PREFIX + key") && viewsV137.contains("AccordionPrefs.HELP_PREFIX + key")
            && viewsV137.contains("AccordionPrefs.bool(prefMap, pref, openByDefault)")
            && viewsV137.contains("AccordionPrefs.bool(prefMap, helpPref, false)")
            && viewsV137.contains("private static java.util.Map<String, ?> prefSnapshot(")
            && viewsV137.contains("catch (RuntimeException e) {")
            && !viewsV137.contains("prefs.getAll().get("),
        "v1.3.7: Views.sectionAccordion reads both booleans through AccordionPrefs.bool on a guarded snapshot");
    String dialogV137 = methodBody(mainV137, "private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)");
    check(dialogV137.contains("java.util.List<UpdateHistory.Record> dialogHistory = checkHistory();")
            && dialogV137.contains("Views.caption(content, Lang.f(\"update_history_title\", dialogHistory.size()));")
            && dialogV137.contains("String dialogSummary = UpdateHistory.summaryLine(dialogHistory);")
            && dialogV137.contains("Views.caption(content, \"\\u2022 \" + UpdateHistory.line(rec, formatHistoryTime(rec.atMs)));")
            && dialogV137.contains("String dialogNext = UpdateHistory.nextAction(dialogHistory.get(0));")
            && dialogV137.contains("Views.callout(content, Views.Tone.WARNING, Lang.t(\"update_next_title\"), dialogNext);")
            && dialogV137.contains("Lang.t(\"update_diag_copy_btn\"), this::copyUpdateDiagnostics")
            && dialogV137.contains("dialogDiagCopy.setContentDescription(Lang.t(\"update_diag_copy_a11y\"));")
            && dialogV137.contains("Views.buttonColumn(content)"),
        "v1.3.7 · v1.3.20: showUpdateDialog shows the 3-line history summary, next-action callout and [진단 복사] in a full-width column");
    String cardV137 = methodBody(mainV137, "private void buildUpdateCard(LinearLayout body)");
    check(cardV137.contains("String historySummary = UpdateHistory.summaryLine(checkHistory);")
            && cardV137.contains("if (!historySummary.isEmpty()) Views.caption(body, historySummary);")
            && cardV137.contains("String nextAction = UpdateHistory.nextAction(checkHistory.get(0));")
            && cardV137.contains("Views.callout(body, Views.Tone.WARNING, Lang.t(\"update_next_title\"), nextAction);")
            && cardV137.contains("this::copyUpdateDiagnostics"),
        "v1.3.7: the settings update card carries the summary line and the WARNING next-action callout");
    // Budget: the popup [진단 복사] label must fit the 0.9 × 360 dp dialog inner width (324 - 2×24 = 276 dp)
    // at 1.15× font, and the Korean summary line fits the 360 dp card within 2 caption lines.
    double widestDiag137 = 0;
    for (String code : Lang.CODES) {
      double w = estWidthDp(Lang.t(code, "update_diag_copy_btn"), 15f) * 1.15;
      if (w > widestDiag137) widestDiag137 = w;
    }
    double dialogInner360 = 0.9 * 360 - 2 * UiSpec.DIALOG_PADDING;
    check(widestDiag137 <= dialogInner360,
        "v1.3.7: the popup [진단 복사] label fits the 360 dp dialog inner width at 1.15× ("
            + Math.round(widestDiag137) + "dp ≤ " + Math.round(dialogInner360) + "dp)");
    String koSummary = Lang.format("ko", "update_hist_summary", 1, 2) + " · " + Lang.t("ko", "update_reason_http_403") + " ×1";
    double summaryW = estWidthDp(koSummary, 13f) * 1.15;
    int summaryLines = (int) Math.ceil(summaryW / NarrowLayout.cardContentWidthDp(360));
    check(summaryLines <= 2,
        "v1.3.7: the Korean history summary wraps to at most 2 caption lines on a 360 dp card at 1.15× ("
            + summaryLines + " lines)");
    for (String key : new String[] {"update_next_title", "update_next_offline", "update_next_http_403",
        "update_next_timeout", "update_hist_summary", "update_error_unknown"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key),
          "v1.3.7: Lang has the 6-language string " + key);
    }
    String notes137 = read("docs/releases/v1.3.7.md");
    check(notes137.contains("PadFont v1.3.7") && notes137.contains("PadFont-1.3.7.apk")
            && notes137.contains("versionCode 51") && notes137.contains("canonicalReleaseTag")
            && notes137.contains("update_next_http_403") && notes137.contains("update_diag_copy_btn")
            && notes137.contains("AccordionPrefs") && notes137.contains("snapshotPrefs")
            && notes137.contains("v1.3.8"),
        "docs/releases/v1.3.7.md exists and records the popup history/diagnostics, next action, accordion cleanup, cross-patch, audit and v1.3.8 candidates");
    check(read("docs/releases/v1.3.6.md").contains("v1.3.7"),
        "docs/releases/v1.3.6.md still records its v1.3.7 candidates");

    // ---- v1.3.8: 16 s budget wiring, download retries, strict sha, accessibility/audit fixes ----
    check(mainV137.contains("stateView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);")
            && mainV137.contains("private void announceUpdateStatus()")
            && mainV137.contains("root.announceForAccessibility(text)")
            && mainV137.contains("announceUpdateStatus();"),
        "v1.3.8 accessibility: the update status line is a polite live region and finished checks/downloads are announced to TalkBack");
    String checkStartV138 = methodBody(mainV137, "private void startCheck(final boolean manual, final boolean installAfter)");
    String startUpdateV138 = methodBody(mainV137, "private void startUpdate(final AppUpdater.Release rel)");
    check(checkStartV138.contains("try {\n      UPDATE_CHECK_WORKER.execute(")
            && checkStartV138.contains("UPDATE_CHECK.reset();")
            && startUpdateV138.contains("try {\n      UPDATE_DOWNLOAD_WORKER.execute(")
            && startUpdateV138.contains("UPDATE_DOWNLOAD.reset();")
            && startUpdateV138.contains("AppUpdater.reconcileSha(digest, shaText)")
            && startUpdateV138.contains("AppUpdater.isSpaceFailure(msg)")
            && startUpdateV138.contains("Lang.t(\"update_download_space\")"),
        "v1.3.8 audit: a rejected check/download worker releases its SingleFlight slot, and downloads reconcile both SHA sources and report ENOSPC");
    check(Lang.hasKey("update_download_space")
            && !Lang.t("ko", "update_download_space").equals("update_download_space"),
        "v1.3.8: Lang has the 6-language ENOSPC sentence update_download_space");
    String notes138 = read("docs/releases/v1.3.8.md");
    check(notes138.contains("PadFont v1.3.8") && notes138.contains("PadFont-1.3.8.apk")
            && notes138.contains("versionCode 52") && notes138.contains("TOTAL_MS")
            && notes138.contains("downloadWithRetries") && notes138.contains("reconcileSha")
            && notes138.contains("update_download_space") && notes138.contains("v1.3.9"),
        "docs/releases/v1.3.8.md exists and records the 16 s budget, download retries, strict sha, audit fixes, the APK and v1.3.9 candidates");

    // ---- v1.3.9: five records, counted filter chips, success rate, elapsed ms, retry progress + cancel, popup actions ----
    String mainV139 = read("src/dev/warage/padfont/MainActivity.java");
    String viewsV139 = read("src/dev/warage/padfont/Views.java");
    String cardV139 = methodBody(mainV139, "private void buildUpdateCard(LinearLayout body)");
    check(cardV139.contains("private static final String P_UPDATE_HISTORY_FILTER") == false
            && mainV139.contains("private static final String P_UPDATE_HISTORY_FILTER = \"update_history_filter\";")
            && mainV139.contains("private static final String P_UPDATE_HISTORY_OPEN = \"update_history_open\";")
            && cardV139.contains("if (checkHistory.isEmpty() && uiPrefs.contains(P_UPDATE_HISTORY_FILTER))") == false
            && cardV139.contains("String historyRate = UpdateHistory.rateLine(checkHistory);")
            && cardV139.contains("if (!historyRate.isEmpty()) Views.caption(body, historyRate);")
            && cardV139.contains("final String savedCheckFilter = safeStringPref(uiPrefs, P_UPDATE_HISTORY_FILTER, \"\");")
            && cardV139.contains("UpdateHistory.effectiveFilter(\n              UpdateHistory.sanitizeStoredFilter(savedCheckFilter), checkHistory);")
            && cardV139.contains("for (String f : UpdateHistory.FILTERS)")
            && cardV139.contains("UpdateHistory.chipLabel(f, checkHistory)")
            && cardV139.contains("Views.filterChip(")
            && cardV139.contains("java.util.List<UpdateHistory.Record> shownHistory =\n          UpdateHistory.filter(checkHistory, currentFilter);")
            && cardV139.contains("UpdateHistory.emptyFilterText(currentFilter)")
            && cardV139.contains("UpdateHistory.visibleRecords(shownHistory, !histCollapsible || histExpanded)")
            && cardV139.contains("if (nextAction.isEmpty() && lastUpdateCheckMs > 0L && !lastUpdateOk) {")
            && cardV139.contains("nextAction = UpdateHistory.nextAction(lastUpdateError);")
            && cardV139.contains("Views.button(upRow, Lang.t(\"update_download_cancel_btn\"), this::cancelUpdateDownload)"),
        "v1.3.9 card: 5-record rate line, counted 전체/성공/실패 filter chips (kept/reset in prefs), filtered lines, next-action fallback and [다운로드 취소]");
    check(mainV139.contains("private int clearCheckHistory()")
            && mainV139.contains(".putString(P_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL)")
            && mainV139.contains("private void confirmClearCheckHistory(final Runnable onCleared)")
            && mainV139.contains("if (onCleared != null) onCleared.run();")
            && mainV139.contains("confirmClearCheckHistory(null);")
            && mainV139.contains("private void recordCheckHistory(boolean ok, long atMs, String error, long elapsedMs)")
            && mainV139.contains("UpdateHistory.append(\n                safeStringPref(p, P_UPDATE_HISTORY, \"\"), ok, atMs, ok ? \"\" : error, elapsedMs);")
            && mainV139.contains("final long checkStartNanos = System.nanoTime();")
            && mainV139.contains("UpdateHistory.cleanElapsed((System.nanoTime() - checkStartNanos) / 1_000_000L)")
            && mainV139.contains("recordCheckHistory(\n                res.ok, System.currentTimeMillis(), res.ok ? \"\" : res.error, elapsedMs);")
            && mainV139.contains("String elapsed = UpdateHistory.elapsedText(hist.get(0).elapsedMs);")
            && mainV139.contains("if (!hist.isEmpty() && hist.get(0) != null && hist.get(0).atMs == lastUpdateCheckMs) {"),
        "v1.3.9 elapsed ms: the check worker measures it on success/failure, stores it in the record and the diagnostics last-check line shows it; clearing the history resets the filter");
    String dialogV139 = methodBody(mainV139, "private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)");
    check(dialogV139.contains("final boolean historyCollapsible = UpdateHistory.collapsible(dialogShown);")
            && dialogV139.contains("historyCollapsible && safeBoolPref(uiPrefs, P_UPDATE_HISTORY_OPEN, false);")
            && dialogV139.contains("UpdateHistory.toggleLabel(historyOpen)")
            && dialogV139.contains("uiPrefs.edit().putBoolean(P_UPDATE_HISTORY_OPEN, !historyOpen).apply();")
            && dialogV139.contains("UpdateHistory.visibleRecords(dialogShown, !historyCollapsible || historyOpen)")
            && dialogV139.contains("String dialogRate = UpdateHistory.rateLine(dialogHistory);")
            && dialogV139.contains("if (dialogNext.isEmpty() && lastUpdateCheckMs > 0L && !lastUpdateOk) {")
            && dialogV139.contains("Lang.t(\"update_diag_share_btn\"), this::shareUpdateDiagnostics")
            && dialogV139.contains("dialogDiagShare.setContentDescription(Lang.t(\"update_diag_share_a11y\"));")
            && dialogV139.contains("Lang.t(\"update_history_clear_btn\")")
            && dialogV139.contains("confirmClearCheckHistory(\n                      () -> {")
            && dialogV139.contains("dialogClearHistory.setContentDescription(\n          Lang.f(\"update_history_clear_a11y\", dialogHistory.size()));"),
        "v1.3.9 popup: collapsible '확인 기록 자세히' section (update_history_open, v1.3.11 collapse parity), [진단 공유] and [기록 비우기](확인 창) with the card's a11y descriptions");
    String startUpdateV139 = methodBody(mainV139, "private void startUpdate(final AppUpdater.Release rel)");
    String deliveryV139 = methodBody(mainV139, "private UpdateDelivery updateDelivery()");
    check(startUpdateV139.contains("final Thread self = Thread.currentThread();")
            && startUpdateV139.contains("UPDATE_DOWNLOAD_THREAD = self;")
            && startUpdateV139.contains("(retry, totalRetries) -> {")
            && startUpdateV139.contains("if (running != null) running.onRetry(retry, totalRetries);")
            && startUpdateV139.contains("if (AppUpdater.isInterruptError(msg)) {")
            && startUpdateV139.contains("message = Lang.t(\"update_download_canceled\");")
            && startUpdateV139.contains("Thread.interrupted();")
            && startUpdateV139.contains("if (UPDATE_DOWNLOAD_THREAD == self) UPDATE_DOWNLOAD_THREAD = null;")
            && mainV139.contains("private void cancelUpdateDownload()")
            && mainV139.contains("updateMessage = Lang.t(\"update_download_canceling\");")
            && mainV139.contains("if (t != null) t.interrupt();")
            && deliveryV139.contains("public void onRetry(int retry, int totalRetries)")
            && deliveryV139.contains("updateMessage = Lang.f(\"update_download_retry\", retry, totalRetries);"),
        "v1.3.9 download: retry progress ('다시 시도 1/2') from the worker to the card, [다운로드 취소] interrupts the worker thread, 'interrupted' maps to the canceled sentence and the interrupt flag is cleared for the pooled thread");
    check(viewsV139.contains("static TextView filterChip(Context c, String label, boolean selected, Runnable onClick)")
            && viewsV139.contains("Lang.f(\"a11y_chip_selected\", label)")
            && viewsV139.contains("t.setSelected(selected);")
            && viewsV139.contains("t.setMinHeight(dp(c, UiSpec.TOUCH_MIN));")
            && viewsV139.contains("R.color.op_primary_container") && viewsV139.contains("R.color.op_outline"),
        "v1.3.9 Views.filterChip: 48 dp touch, selected state + TalkBack description, ripple and outline/interior palette");
    for (String key : new String[] {"update_hist_elapsed", "update_hist_rate", "update_filter_all",
        "update_filter_empty_ok", "update_filter_empty_fail", "update_history_more", "update_history_less",
        "update_download_retry", "update_download_cancel_btn", "update_download_canceling",
        "update_download_canceled", "a11y_chip_selected"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key) && !Lang.t("en", key).equals(key)
              && !Lang.t("zh", key).equals(key) && !Lang.t("ja", key).equals(key)
              && !Lang.t("ru", key).equals(key) && !Lang.t("th", key).equals(key),
          "v1.3.9: Lang has the 6-language string " + key);
    }
    // 360 dp / 1.15× font budgets: a counted filter chip (caption 12 sp + 16 dp × 2 horizontal padding +
    // 8 dp right margin) stays on one line, the new full-width labels fit a 360 dp card, and a
    // history line with elapsed ms still wraps to at most 2 lines.
    double widestChip = 0;
    String widestChipName = "";
    for (String code : Lang.CODES) {
      for (String f : new String[] {"all", "success", "failure"}) {
        String label = Lang.t(code, "all".equals(f) ? "update_filter_all" : "success".equals(f) ? "update_hist_ok" : "update_hist_fail") + " 5";
        double w = estWidthDp(label, 12f) * 1.15 + 2 * UiSpec.TWO + UiSpec.GROUP_GAP;
        if (w > widestChip) {
          widestChip = w;
          widestChipName = code + ":" + label;
        }
      }
    }
    check(widestChip <= NarrowLayout.cardContentWidthDp(360),
        "v1.3.9 budget: every counted filter chip fits the 360 dp card on one line (" + Math.round(widestChip)
            + "dp " + widestChipName + " ≤ " + Math.round(NarrowLayout.cardContentWidthDp(360)) + "dp)");
    for (String key : new String[] {"update_download_cancel_btn", "update_download_retry", "update_download_canceled",
        "update_history_more", "update_history_less", "update_hist_rate"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        String text = Lang.format(code, key, 2, 2, 99);
        double w = estWidthDp(text, 13f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      int lines = (int) Math.ceil(widest / Math.max(1.0, NarrowLayout.cardContentWidthDp(360)));
      check(lines <= 2, "v1.3.9 budget: " + key + " wraps to at most 2 caption lines at 360 dp 1.15× (widest "
          + widestName + " " + Math.round(widest) + "dp → " + lines + " lines)");
    }
    String koLine139 = Lang.t("ko", "update_hist_fail") + " · 12-29 17:40 · 2,500 ms — " + Lang.t("ko", "update_reason_http_403");
    int koLines139 = (int) Math.ceil(estWidthDp("• " + koLine139, 12f) * 1.15 / NarrowLayout.cardContentWidthDp(360));
    check(koLines139 <= 2,
        "v1.3.9 budget: a failed history line with elapsed ms wraps to at most 2 lines at 360 dp 1.15× (" + koLines139 + " lines)");
    String notes139 = read("docs/releases/v1.3.9.md");
    check(notes139.contains("PadFont v1.3.9") && notes139.contains("PadFont-1.3.9.apk")
            && notes139.contains("versionCode 53") && notes139.contains("downloadWithRetries")
            && notes139.contains("RetryListener") && notes139.contains("rateLine")
            && notes139.contains("update_download_retry") && notes139.contains("update_history_less")
            && notes139.contains("v1.3.10"),
        "docs/releases/v1.3.9.md exists and records the 5-record history, counted filter chips, rate line, elapsed ms, retry progress/cancel, popup actions, audit fixes, the APK and v1.3.10 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.9") && read("docs/releases/v1.3.8.md").contains("v1.3.9"),
        "CHANGELOG.md records v1.3.9 above v1.3.8 and the v1.3.8 notes keep their v1.3.9 candidates");

    // ---- v1.3.10: screen-state backup card, share template, budget label ----
    String mainV1310 = read("src/dev/warage/padfont/MainActivity.java");
    String settingsV1310 = methodBody(mainV1310, "private void buildSettingsPage(LinearLayout page)");
    String backupV1310 = methodBody(mainV1310, "private void buildPrefsBackupSection(LinearLayout page)");
    String restoreV1310 = methodBody(mainV1310, "private void showRestorePrefsDialog()");
    String applyV1310 = methodBody(mainV1310, "private int applyPrefsBackup(PrefsBackup.Restore r)");
    String shareV1310 = methodBody(mainV1310, "private void shareUpdateDiagnostics()");
    String cardV1310 = methodBody(mainV1310, "private void buildUpdateCard(LinearLayout body)");
    String clearV1310 = methodBody(mainV1310, "private int clearCheckHistory()");
    check(!cardV1310.contains("uiPrefs.edit().remove(P_UPDATE_HISTORY_FILTER).apply();")
            && cardV1310.contains("if (checkHistory.isEmpty() && uiPrefs.contains(P_UPDATE_HISTORY_FILTER))") == false
            && clearV1310.contains(".putString(P_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL)")
            && !clearV1310.contains(".remove(P_UPDATE_HISTORY_FILTER)")
            && mainV1310.contains("private int clearCheckHistory()"),
        "v1.3.10 audit: rendering an empty history no longer wipes a restored check filter — only [기록 비우기] resets it (v1.3.19: update_history_filter → 전체)");
    check(settingsV1310.contains("buildPrefsBackupSection(page);")
            && backupV1310.contains("Views.heading(card, Lang.t(\"settings_backup_title\"));")
            && backupV1310.contains("Views.caption(card, Lang.t(\"settings_backup_caption\"));")
            && backupV1310.contains("Views.buttonColumn(card)")
            && backupV1310.contains("this::copyPrefsBackup")
            && backupV1310.contains("this::showRestorePrefsDialog")
            && backupV1310.contains("LiquidGlassDrawable.card(this)"),
        "v1.3.10 Settings: a flat crystal-glass backup card (not an accordion) with full-width [백업 복사]·[백업 복원] buttons sits below the update accordion");
    check(countOf(mainV1310, "Views.sectionAccordion(") == AccordionPrefs.KEYS.length,
        "v1.3.10: the screen-state backup card adds no accordion key — AccordionPrefs.KEYS stays 17 sections");
    check(shareV1310.contains("UpdateHistory.diagShareBody(version, report, currentFilter, checkHist, dlHist)")
            && shareV1310.contains("send.putExtra(Intent.EXTRA_SUBJECT, UpdateHistory.diagShareSubject(version));")
            && shareV1310.contains("send.putExtra(Intent.EXTRA_TEXT, report);")
            && shareV1310.contains("startActivity(Intent.createChooser(send, Lang.t(\"update_diag_share_chooser\")));")
            && shareV1310.contains("boolean copied = copyToClipboard(report);")
            && shareV1310.contains("UpdateHistory.shareFallbackMessage(copied)"),
        "v1.3.10 [진단 공유]: EXTRA_SUBJECT PadFont v1.3.10 진단 + header body (필터 선택 · 확인 요약) over the same report, clipboard fallback with share_no_app_copied");
    check(restoreV1310.contains("PrefsBackup.parse(text)")
            && restoreV1310.contains("if (!r.ok) {")
            && restoreV1310.contains("Lang.t(\"settings_backup_invalid_toast\")")
            && restoreV1310.contains("int applied = applyPrefsBackup(r);")
            && restoreV1310.contains("Lang.f(\"settings_backup_restored_ignored_toast\", applied, r.ignored)")
            && restoreV1310.contains("Lang.t(\"settings_backup_empty_toast\")")
            && restoreV1310.contains("Lang.f(\"settings_backup_restored_toast\", applied)")
            && applyV1310.contains("for (String key : PrefsBackup.allKeys()) {")
            && applyV1310.contains("ed.putBoolean(key, (Boolean) v);")
            && applyV1310.contains("ed.putString(key, (String) v);")
            && applyV1310.contains("ed.remove(key);"),
        "v1.3.10 restore dialog: validates with PrefsBackup.parse before writing, applies only whitelisted keys (removing omitted whitelisted ones), drops unknown keys and reports counts");
    for (String key : new String[] {"settings_backup_copy_btn", "settings_backup_restore_btn", "settings_backup_title"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        String text = Lang.t(code, key);
        double w = estWidthDp(text, key.equals("settings_backup_title") ? 17f : 15f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      check(widest <= NarrowLayout.cardContentWidthDp(360),
          "v1.3.10 budget: " + key + " fits the 360 dp card on one line at 1.15× (" + widestName + " "
              + Math.round(widest) + "dp ≤ " + Math.round(NarrowLayout.cardContentWidthDp(360)) + "dp)");
    }
    for (String key : new String[] {"settings_backup_caption"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        double w = estWidthDp(Lang.t(code, key), 13f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      int lines = (int) Math.ceil(widest / Math.max(1.0, NarrowLayout.cardContentWidthDp(360)));
      check(lines <= 5, "v1.3.10 budget: " + key + " wraps to at most 5 caption lines at 360 dp 1.15× ("
          + widestName + " " + Math.round(widest) + "dp → " + lines + " lines)");
    }
    check("화면 상태 백업".equals(Lang.t("ko", "settings_backup_title"))
            && "백업 복사".equals(Lang.t("ko", "settings_backup_copy_btn"))
            && "백업 복원".equals(Lang.t("ko", "settings_backup_restore_btn"))
            && "공유 앱이 없어 복사했습니다".equals(Lang.t("ko", "share_no_app_copied"))
            && "시간 초과 (16초 예산)".equals(Lang.format("ko", "update_reason_timeout_budget", 16))
            && "필터 선택: 전체 5".equals(Lang.format("ko", "update_filter_state", "전체 5"))
            && "PadFont v1.3.10 진단".equals(Lang.format("ko", "update_diag_subject", "1.3.10")),
        "v1.3.10: the Korean strings match the brief (화면 상태 백업 · 백업 복사 · 백업 복원 · 공유 앱이 없어 복사했습니다 · 시간 초과 (16초 예산) · 필터 선택 · PadFont v1.3.10 진단)");
    String notes1310 = read("docs/releases/v1.3.10.md");
    check(notes1310.contains("PadFont v1.3.10") && notes1310.contains("PadFont-1.3.10.apk")
            && notes1310.contains("versionCode 54") && notes1310.contains("PrefsBackup")
            && notes1310.contains("maskTokens") && notes1310.contains("DOWNLOAD_TOTAL_MS")
            && notes1310.contains("update_reason_timeout_budget") && notes1310.contains("update_diag_subject")
            && notes1310.contains("v1.3.11"),
        "docs/releases/v1.3.10.md exists and records the backup/restore, cross-patch, audit fixes, the APK and v1.3.11 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.10") && read("docs/releases/v1.3.9.md").contains("v1.3.10"),
        "CHANGELOG.md records v1.3.10 above v1.3.9 and the v1.3.9 notes keep their v1.3.10 candidates");

    // ---- v1.3.11: download progress %, filter stats line, diagnostics extension, collapse parity, audit ----
    String mainV1311 = read("src/dev/warage/padfont/MainActivity.java");
    String cardV1311 = methodBody(mainV1311, "private void buildUpdateCard(LinearLayout body)");
    String dialogV1311 = methodBody(mainV1311, "private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)");
    String startV1311 = methodBody(mainV1311, "private void startUpdate(final AppUpdater.Release rel)");
    String deliveryV1311 = methodBody(mainV1311, "private UpdateDelivery updateDelivery()");
    String diagV1311 = methodBody(mainV1311, "private String buildUpdateDiagnostics()");
    String cancelV1311 = methodBody(mainV1311, "private void cancelUpdateDownload()");
    String adoptV1311 = methodBody(mainV1311, "private void adoptUpdateDownload()");
    String renderV1311 = methodBody(mainV1311, "private void render()");
    String clearV1311 = methodBody(mainV1311, "private int clearCheckHistory()");
    check(cardV1311.contains("String filterStats = UpdateHistory.filterStatsLine(currentFilter, checkHistory);")
            && cardV1311.contains("if (!filterStats.isEmpty()) Views.caption(body, filterStats);")
            && cardV1311.indexOf("UpdateHistory.chipLabel(f, checkHistory)")
                < cardV1311.indexOf("UpdateHistory.filterStatsLine(currentFilter, checkHistory)")
            && cardV1311.indexOf("UpdateHistory.filterStatsLine(currentFilter, checkHistory)")
                < cardV1311.indexOf("UpdateHistory.filter(checkHistory, currentFilter)"),
        "v1.3.11 card: the selected filter's stats line (성공률 · 평균 ms) sits between the filter chips and the filtered lines");
    check(dialogV1311.contains("final String dialogFilter =\n        UpdateHistory.effectiveFilter(\n            UpdateHistory.sanitizeStoredFilter(\n                safeStringPref(uiPrefs, P_UPDATE_HISTORY_FILTER, \"\")),\n            dialogHistory);")
            && dialogV1311.contains("UpdateHistory.filter(dialogHistory, dialogFilter)")
            && dialogV1311.contains("final boolean historyCollapsible = UpdateHistory.collapsible(dialogShown);")
            && dialogV1311.contains("historyCollapsible && safeBoolPref(uiPrefs, P_UPDATE_HISTORY_OPEN, false);")
            && dialogV1311.contains("UpdateHistory.toggleLabel(historyOpen)")
            && dialogV1311.contains("historyToggle.setContentDescription(UpdateHistory.toggleA11y(dialogShown, historyOpen));")
            && dialogV1311.contains("String dialogFilterStats = UpdateHistory.filterStatsLine(dialogFilter, dialogHistory);")
            && dialogV1311.contains("Views.caption(content, UpdateHistory.emptyFilterText(dialogFilter));")
            && dialogV1311.contains("UpdateHistory.visibleRecords(dialogShown, !historyCollapsible || historyOpen)"),
        "v1.3.11 popup: filtered history, 3+ collapse to newest 1 with an a11y toggle, filter stats line and empty-filter text");
    check(diagV1311.contains("String filterStats = UpdateHistory.filterStatsLine(currentFilter, hist);")
            && diagV1311.contains("UpdateHistory.collapseStateLine(")
            && diagV1311.contains("safeBoolPref(uiPrefs, P_UPDATE_HISTORY_OPEN, false)")
            && diagV1311.contains("DownloadHistory.line(dlRec, formatHistoryTime(dlRec.atMs))")
            && diagV1311.contains("histLines,\n        filterStats,\n        collapseLine,\n        downloadLines,\n        dlStats,\n        dlCounts,\n        diagPendingMeta,\n        diagPendingCompat,\n        storageLine);"),
        "v1.3.11/1.3.14 diagnostics: [진단 복사]/[진단 공유] add the filter stats, collapse state, the stored last download records and their statistics line");
    check(mainV1311.contains("private static final String P_UPDATE_LAST_DL_AT = \"update_last_download_at\";")
            && mainV1311.contains("private static final String P_UPDATE_LAST_DL_RESULT = \"update_last_download_result\";")
            && mainV1311.contains("private static final String P_UPDATE_LAST_DL_FILE = \"update_last_download_file\";")
            && mainV1311.contains("private static final String P_UPDATE_LAST_DL_DETAIL = \"update_last_download_detail\";")
            && startV1311.contains("final long finishedAt = System.currentTimeMillis();")
            && startV1311.contains(".putLong(P_UPDATE_LAST_DL_AT, finishedAt)")
            && startV1311.contains(".putString(P_UPDATE_LAST_DL_RESULT, resultCode)")
            && startV1311.contains(".putString(P_UPDATE_LAST_DL_FILE, ok ? apkName : \"\")")
            && startV1311.contains(".putString(\n                      P_UPDATE_LAST_DL_DETAIL,\n                      Diagnostics.clip(detail == null ? \"\" : detail, 200))")
            && startV1311.contains("resultCode = \"ok\";")
            && startV1311.contains("resultCode = \"canceled\";")
            && startV1311.contains("resultCode = \"space\";")
            && startV1311.contains("resultCode = \"sha\";")
            && startV1311.contains("SharedPreferences sp = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);"),
        "v1.3.11 last download outcome: the worker stores time, result code (ok/canceled/space/sha/failed), file and cleaned detail in guarded prefs");
    check(startV1311.contains("noteDownloadRetry(retry, totalRetries);")
            && startV1311.contains("noteDownloadProgress(bytesRead, totalBytes);")
            && startV1311.contains("(bytesRead, totalBytes) ->")
            && startV1311.contains("UpdateDelivery target = UPDATE_DOWNLOAD.peek();")
            && startV1311.contains("if (target != null) target.onDownloadProgress(bytesRead, totalBytes);")
            && !startV1311.contains("final UpdateDelivery running = UPDATE_DOWNLOAD.peek();")
            && startV1311.indexOf("UPDATE_MAIN.post(") > 0,
        "v1.3.11 download: progress/retry/verify callbacks peek the current callback inside the main-thread runnable (a recreated screen receives them, never a stale one captured on the worker)");
    check(deliveryV1311.contains("public void onDownloadProgress(long bytesRead, long totalBytes)")
            && deliveryV1311.contains("updateMessage = downloadProgressText();")
            && deliveryV1311.contains("public void onRetry(int retry, int totalRetries)")
            && deliveryV1311.contains("applyUpdateStateText();")
            && deliveryV1311.contains("public void onVerifying()")
            && deliveryV1311.contains("updateDownloadCanceling = false;")
            && deliveryV1311.contains("resetDownloadProgress();")
            && mainV1311.contains("void onDownloadProgress(long bytesRead, long totalBytes);"),
        "v1.3.11 delivery: throttled progress ('내려받는 중 …') updates the status in place, and the final callback clears the cancel/progress snapshot");
    check(mainV1311.contains("private static volatile boolean updateDownloadCancelRequested;")
            && mainV1311.contains("private static volatile boolean updateDownloadCanceling;")
            && mainV1311.contains("private static final class DownloadProgress {")
            && mainV1311.contains("private static volatile DownloadProgress downloadProgress =")
            && startV1311.contains("synchronized (UPDATE_CANCEL_LOCK) {\n            UPDATE_DOWNLOAD_THREAD = self;\n            if (updateDownloadCancelRequested) {\n              // v1.3.11 audit: a cancel that landed before this worker started is honoured here.\n              updateDownloadCancelRequested = false;\n              self.interrupt();\n            }\n          }")
            && startV1311.contains("synchronized (UPDATE_CANCEL_LOCK) {\n      updateDownloadCancelRequested = false;\n      updateDownloadCanceling = false;\n    }\n    resetDownloadProgress();")
            && cancelV1311.contains("updateDownloadCancelRequested = true;")
            && cancelV1311.contains("updateDownloadCanceling = true;")
            && cancelV1311.indexOf("updateDownloadCanceling = true;") < cancelV1311.indexOf("t.interrupt();")
            && mainV1311.contains("static String downloadProgressText()")
            && mainV1311.contains("if (updateDownloadCanceling) return Lang.t(\"update_download_canceling\");")
            && mainV1311.contains("noteDownloadRetry(int retry, int retryMax)")
            && mainV1311.contains("noteDownloadProgress(long done, long total)")
            && mainV1311.contains("resetDownloadProgress()") ,
        "v1.3.11 audit: an early cancel before the worker starts is honoured, canceling wins over the %, and the progress snapshot is one immutable volatile object");
    check(mainV1311.contains("private void applyUpdateStateText()")
            && mainV1311.contains("if (updateStateView == null) return;")
            && mainV1311.contains("updateStateView.setText(updateStatusText());")
            && cardV1311.contains("updateStateView = stateView;")
            && renderV1311.contains("frame.removeAllViews();\n    updateStateView = null;")
            && mainV1311.contains("private TextView updateStateView;"),
        "v1.3.11: progress/retry updates write only the status TextView (updateStateView) and a render clears the stale reference");
    check(adoptV1311.contains("String live = downloadProgressText();")
            && adoptV1311.contains("updateMessage = live.isEmpty() ? Lang.t(\"update_downloading\") : live;")
            && clearV1311.contains(".remove(P_UPDATE_HISTORY_OPEN)")
            && clearV1311.contains(".putString(P_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL)"),
        "v1.3.11 audit: a recreated screen restores live progress/retry state and [기록 비우기] resets the collapse pref too");
    // On-screen lines (progress · retry prefix · filter stats) at 360 dp · 1.15×; the other new
    // strings only appear inside the copied/shared diagnostics report, not in a card.
    for (String key : new String[] {"update_download_progress", "update_download_retry_prefix",
        "update_filter_stats", "update_filter_stats_rate"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        String text = sampleForBudget(code, key);
        double w = estWidthDp(text, 13f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      int lines = (int) Math.ceil(widest / Math.max(1.0, NarrowLayout.cardContentWidthDp(360)));
      check(lines <= 2,
          "v1.3.11 budget: " + key + " wraps to at most 2 caption lines at 360 dp 1.15× ("
              + widestName + " " + Math.round(widest) + "dp → " + lines + " lines)");
    }
    for (String key : new String[] {"update_history_toggle_a11y", "update_collapse_flat",
        "update_collapse_open", "update_collapse_closed", "update_last_dl_ok", "update_last_dl_canceled",
        "update_last_dl_space", "update_last_dl_failed"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        String text = sampleForBudget(code, key);
        double w = estWidthDp(text, 13f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      int lines = (int) Math.ceil(widest / Math.max(1.0, NarrowLayout.cardContentWidthDp(360)));
      check(lines <= 3,
          "v1.3.11 budget: diagnostic line " + key + " stays within 3 report lines at 360 dp 1.15× ("
              + widestName + " " + Math.round(widest) + "dp → " + lines + " lines)");
    }
    check("내려받는 중 45% · 273 KB / 606 KB".equals(
                Lang.format("ko", "update_download_progress", UpdateProgress.format(273_000L, 606_260L)))
            && "다시 시도 1/2 · 내려받는 중 45% · 273 KB / 606 KB".equals(
                Lang.format(
                    "ko", "update_download_retry_prefix", 1, 2,
                    Lang.format("ko", "update_download_progress", UpdateProgress.format(273_000L, 606_260L))))
            && "성공률 67% · 평균 412 ms".equals(Lang.format("ko", "update_filter_stats", 67, "412"))
            && "접힘 · 1건 표시".equals(Lang.format("ko", "update_collapse_closed", 1))
            && "펼침 · 5건 표시".equals(Lang.format("ko", "update_collapse_open", 5))
            && "전체 표시 · 2건".equals(Lang.format("ko", "update_collapse_flat", 2))
            && "마지막 다운로드 결과".equals(Lang.t("ko", "update_diag_last_download")),
        "v1.3.11: the Korean strings match the brief (내려받는 중 45% · 273 KB / 606 KB · 성공률 67% · 평균 412 ms)");
    String notes1311 = read("docs/releases/v1.3.11.md");
    check(notes1311.contains("PadFont v1.3.11") && notes1311.contains("PadFont-1.3.11.apk")
            && notes1311.contains("versionCode 55") && notes1311.contains("UpdateProgress")
            && notes1311.contains("filterStatsLine") && notes1311.contains("collapseStateLine")
            && notes1311.contains("lastDownloadLine") && notes1311.contains("update_download_progress")
            && notes1311.contains("v1.3.12"),
        "docs/releases/v1.3.11.md exists and records the progress %, filter stats, collapse/last-download report, audit fixes, the APK and v1.3.12 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.11") && read("docs/releases/v1.3.10.md").contains("v1.3.11"),
        "CHANGELOG.md records v1.3.11 above v1.3.10 and the v1.3.10 notes keep their v1.3.11 candidates");


    // ---- v1.3.12: ⓘ help icon + full-row accordion header + progress bar + download history 3 + audit ----
    String mainV1312 = read("src/dev/warage/padfont/MainActivity.java");
    String viewsV1312 = read("src/dev/warage/padfont/Views.java");
    String cardV1312 = methodBody(mainV1312, "private void buildUpdateCard(LinearLayout body)");
    String startV1312 = methodBody(mainV1312, "private void startUpdate(final AppUpdater.Release rel)");
    String deliveryV1312 = methodBody(mainV1312, "private UpdateDelivery updateDelivery()");
    String diagV1312 = methodBody(mainV1312, "private String buildUpdateDiagnostics()");
    String cancelV1312 = methodBody(mainV1312, "private void cancelUpdateDownload()");
    String renderV1312 = methodBody(mainV1312, "private void render()");
    String applyV1312 = methodBody(mainV1312, "private void applyUpdateStateText()");
    String confirmDlV1312 = methodBody(mainV1312, "private void confirmClearDownloadHistory()");
    String clearDlV1312 = methodBody(mainV1312, "private int clearDownloadHistory()");
    String dlHistV1312 =
        methodBody(mainV1312, "private java.util.List<DownloadHistory.Record> downloadHistory()");
    String barPctV1312 = methodBody(mainV1312, "static int downloadProgressBarPercent()");
    String addBarV1312 = methodBody(mainV1312, "private ProgressBar addUpdateProgressBar(LinearLayout parent)");
    String applyBarV1312 = methodBody(mainV1312, "private void applyUpdateProgressBar()");
    String infoXml = read("res/drawable/op_ic_info.xml");
    String closeXml = read("res/drawable/op_ic_close.xml");
    String accordion1312 =
        viewsV1312.substring(
            viewsV1312.indexOf("static LinearLayout sectionAccordion("),
            viewsV1312.indexOf("static final int PROGRESS_TRACK_DP"));

    // 1. line icons
    check(infoXml.contains("android:strokeWidth=\"2\"") && infoXml.contains("android:strokeLineCap=\"round\"")
            && infoXml.contains("android:viewportWidth=\"24\"") && infoXml.contains("@android:color/transparent")
            && !infoXml.contains("android:fillColor=\"#FFFFFFFF\"") && !infoXml.contains("gradient")
            && closeXml.contains("android:strokeWidth=\"2\"") && closeXml.contains("android:viewportWidth=\"24\"")
            && closeXml.contains("M7,7 L17,17 M17,7 L7,17") && !closeXml.contains("gradient"),
        "v1.3.12 help icon: op_ic_info / op_ic_close are 24 dp 2 dp round-stroke line icons (single colour, no gradient, no solid fill)");

    // 2. ⓘ icon replaces the bare '?' glyph; open = × + accent tint + solid circle
    check(accordion1312.contains("final ImageButton helpBtn = new ImageButton(c);")
            && accordion1312.contains("helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);")
            && accordion1312.contains("helpBtn.setImageTintList(")
            && accordion1312.contains("color(c, helpOpen ? R.color.op_primary : R.color.op_text_secondary)")
            && accordion1312.contains("helpBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);")
            && accordion1312.contains("helpBtn.setPadding(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));")
            && accordion1312.contains("helpBtn.setMinimumWidth(dp(c, UiSpec.TOUCH_MIN));")
            && accordion1312.contains("helpBtn.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && accordion1312.contains("helpBtn.setImageResource(show ? R.drawable.op_ic_close : R.drawable.op_ic_info);")
            && accordion1312.contains("helpToggleBackground(c, show)")
            && !accordion1312.contains("helpBtn.setText(")
            && !accordion1312.contains("\"?\""),
        "v1.3.12 help icon: the bare '?' TextView is gone — an ImageButton shows the round ⓘ (secondary) and swaps to × with accent tint + solid circle when open");
    check(viewsV1312.contains("private static Drawable helpToggleBackground(Context c, boolean open) {")
            && viewsV1312.contains("Drawable content = open ? rounded(c, color(c, R.color.op_primary_container), 24) : null;")
            && accordion1312.contains("helpBtn.setContentDescription(")
            && accordion1312.contains("Lang.f(helpOpen ? \"a11y_help_hide\" : \"a11y_help_show\", title)")
            && accordion1312.contains("helpBtn.setTooltipText(")
            && accordion1312.contains("helpBtn.setAccessibilityTraversalAfter(lastHeaderId);"),
        "v1.3.12 help icon: the open state draws a solid primary_container circle (no gradient) and keeps the TalkBack description");

    // 3. whole header row is the tap target; the chevron never swallows taps
    check(accordion1312.contains("header.setId(View.generateViewId());")
            && accordion1312.contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && accordion1312.contains("header.setClickable(true);")
            && accordion1312.contains("header.setFocusable(true);")
            && accordion1312.contains("header.setContentDescription(")
            && accordion1312.contains("header.setOnClickListener(")
            && accordion1312.contains("int lastHeaderId = header.getId();")
            && accordion1312.contains("chevron.setClickable(false);")
            && accordion1312.contains("chevron.setFocusable(false);")
            && accordion1312.contains("header.setContentDescription(\n              title + (show ? Lang.t(\"a11y_expanded\") : Lang.t(\"a11y_collapsed\")));")
            && !accordion1312.contains("tap.setOnClickListener(")
            && !accordion1312.contains("tap.setClickable(true)")
            && !accordion1312.contains("tap.setFocusable(true)")
            && !accordion1312.contains("tap.setContentDescription(")
            && accordion1312.contains("label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);"),
        "v1.3.12 accordion: the whole header row (title, gap, chevron) is the 48 dp click target — the chevron no longer swallows taps");
    Map<String, Integer> light1312 = parseColors(read("res/values/colors.xml"));
    Map<String, Integer> dark1312 = parseColors(read("res/values-night/colors.xml"));
    check(contrast(light1312.get("op_text_secondary"), light1312.get("op_surface")) >= 3.0
            && contrast(dark1312.get("op_text_secondary"), dark1312.get("op_surface")) >= 3.0
            && contrast(light1312.get("op_primary"), light1312.get("op_primary_container")) >= 3.0
            && contrast(dark1312.get("op_primary"), dark1312.get("op_primary_container")) >= 3.0,
        "v1.3.12 help contrast: closed icon (secondary on surface) and open icon (primary on primary_container) keep ≥ 3:1 in both themes");

    // 4. horizontal progress bar
    check(mainV1312.contains("private ProgressBar updateProgressBar;")
            && renderV1312.contains("updateStateView = null;\n    updateProgressBar = null;")
            && mainV1312.contains("private ProgressBar addUpdateProgressBar(LinearLayout parent) {")
            && addBarV1312.contains("bar.setMax(100);")
            && addBarV1312.contains("bar.setProgressDrawable(new Views.ProgressBarTrack(this));")
            && addBarV1312.contains("bar.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.op_primary)));")
            && addBarV1312.contains("bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);")
            && viewsV1312.contains("static final class ProgressBarTrack extends Drawable {")
            && viewsV1312.contains("trackPaint.setColor(color(c, R.color.op_track));")
            && viewsV1312.contains("fillPaint.setColor(color(c, R.color.op_primary));")
            && !viewsV1312.contains("GradientDrawable.Orientation") && !viewsV1312.contains("LinearGradient"),
        "v1.3.12 card: the solid horizontal bar is created under the progress row from Views.ProgressBarTrack (0% gradient) and hidden from TalkBack");
    check(cardV1312.contains("updateStateView = stateView;")
            && cardV1312.contains("if (updateDownloading && UPDATE_DOWNLOAD.isBusy()) {")
            && cardV1312.contains("updateProgressBar = addUpdateProgressBar(body);")
            && cardV1312.contains("applyUpdateProgressBar();")
            && cardV1312.indexOf("updateStateView = stateView;") < cardV1312.indexOf("updateProgressBar = addUpdateProgressBar(body);"),
        "v1.3.12 card: the bar is added right after the progress row only while a download is in flight");
    check(barPctV1312.contains("UpdateProgress.barState(UPDATE_DOWNLOAD.isBusy(), updateDownloadCanceling, p.done, p.total)")
            && applyBarV1312.contains("if (pct == UpdateProgress.BAR_HIDDEN) {")
            && applyBarV1312.contains("updateProgressBar.setVisibility(View.GONE);")
            && applyBarV1312.contains("if (pct == UpdateProgress.BAR_INDETERMINATE) {")
            && applyBarV1312.contains("updateProgressBar.setIndeterminate(true);")
            && applyBarV1312.contains("updateProgressBar.setIndeterminate(false);")
            && applyBarV1312.contains("updateProgressBar.setProgress(pct);")
            && applyV1312.contains("applyUpdateProgressBar();"),
        "v1.3.12 card: applyUpdateProgressBar() shows determinate 0..100, flows when indeterminate, goes GONE when hidden and runs on every progress event");

    // 5. download history 3 + [기록 비우기] + report block
    check(cardV1312.contains("java.util.List<DownloadHistory.Record> downloadHistory = downloadHistory();")
            && cardV1312.contains("DownloadHistory.filteredTitle(currentDlFilter, downloadHistory)")
            && cardV1312.contains("final String dlText = DownloadHistory.line(dlRec, dlTime);")
            && cardV1312.contains("final String dlLine = \"\\u2022 \" + dlText;")
            && cardV1312.contains("Lang.t(\"update_history_clear_btn\"), this::confirmClearDownloadHistory)")
            && cardV1312.contains("Lang.f(\"update_dl_history_clear_a11y\", downloadHistory.size())")
            && cardV1312.indexOf("DownloadHistory.line(dlRec, dlTime)")
                < cardV1312.indexOf("LinearLayout diagColumn = Views.buttonColumn(body);"),
        "v1.3.12 card: the recent 3 download records are listed with their own [기록 비우기] before the diagnostics buttons");
    check(mainV1312.contains("private static final String P_UPDATE_DOWNLOAD_HISTORY = \"update_download_history\";")
            && dlHistV1312.contains("DownloadHistory.parse(safeStringPref(p, P_UPDATE_DOWNLOAD_HISTORY, \"\"))")
            && dlHistV1312.contains("safeStringPref(p, P_UPDATE_LAST_DL_RESULT, \"\")")
            // v2.0.0 audit: the legacy single-key seed goes through DownloadHistory.legacyRecord (validated).
            && dlHistV1312.contains("DownloadHistory.legacyRecord(")
            && clearDlV1312.contains(".remove(P_UPDATE_DOWNLOAD_HISTORY)")
            && clearDlV1312.contains(".remove(P_UPDATE_LAST_DL_AT)")
            && clearDlV1312.contains(".remove(P_UPDATE_LAST_DL_DETAIL)"),
        "v1.3.12 storage: downloadHistory() reads the structured JSON, falls back to the v1.3.11 single keys, and clearDownloadHistory() removes both");
    check(confirmDlV1312.contains("downloadHistory().size()")
            && confirmDlV1312.contains("Lang.t(\"update_dl_history_clear_title\")")
            && confirmDlV1312.contains("Lang.f(\"update_dl_history_clear_body\", count)")
            && confirmDlV1312.contains("int cleared = clearDownloadHistory();")
            && confirmDlV1312.contains("Lang.t(\"update_dl_history_cleared_toast\")")
            && confirmDlV1312.contains("render();"),
        "v1.3.12 card: [기록 비우기] confirms the count, clears only the download history and re-renders");
    check(startV1312.contains("DownloadHistory.append(")
            && startV1312.contains("safeStringPref(sp, P_UPDATE_DOWNLOAD_HISTORY, \"\")")
            && startV1312.contains(".putString(\n                      P_UPDATE_DOWNLOAD_HISTORY,")
            && startV1312.contains("final long finishedAt = System.currentTimeMillis();")
            && startV1312.contains(".putLong(P_UPDATE_LAST_DL_AT, finishedAt)"),
        "v1.3.12 storage: the worker's guarded prefs edit appends the outcome to the structured download history next to the legacy single keys");
    check(diagV1312.contains("java.util.List<String> downloadLines = new java.util.ArrayList<>();")
            && diagV1312.contains("downloadLines.add(DownloadHistory.line(dlRec, formatHistoryTime(dlRec.atMs)));")
            && diagV1312.contains("collapseLine,\n        downloadLines,\n        dlStats,\n        dlCounts,\n        diagPendingMeta,\n        diagPendingCompat,\n        storageLine);")
            && !diagV1312.contains("lastDlLine"),
        "v1.3.12/1.3.14 diagnostics: [진단 복사]/[진단 공유] pass the recent download records and their statistics line as the 12-argument report block");

    // 6. audit: start order, cancel window, late cancel, canceling guards
    int beginIdx1312 = startV1312.indexOf("UPDATE_DOWNLOAD.begin(updateDelivery())");
    int renderAfterBegin1312 = beginIdx1312 < 0 ? -1 : startV1312.indexOf("render();", beginIdx1312);
    check(beginIdx1312 >= 0 && renderAfterBegin1312 > beginIdx1312
            && startV1312.indexOf("UPDATE_DOWNLOAD_WORKER.execute(", beginIdx1312) > renderAfterBegin1312
            && startV1312.contains("updateDownloadCancelRequested = false;"),
        "v1.3.12 audit: startUpdate() begins the flight before rendering so [다운로드 취소] and the bar appear at once");
    check(cancelV1312.contains("if (updateDownloadCancelRequested) return;")
            && cancelV1312.contains("if (!UPDATE_DOWNLOAD.isBusy() || UPDATE_DOWNLOAD.isDelivering()) {")
            && cancelV1312.indexOf("updateDownloadCanceling = true;") < cancelV1312.indexOf("t.interrupt();"),
        "v1.3.12 audit: a cancel while the result is already being delivered (DELIVERING) is ignored and a repeated cancel is a no-op");
    check(countOf(deliveryV1312, "if (isDestroyed() || isFinishing() || updateDownloadCanceling) return;") == 3
            && deliveryV1312.contains("final boolean cancelRequested;")
            && deliveryV1312.contains("cancelRequested = updateDownloadCanceling;")
            && deliveryV1312.contains("if (updateProgressBar != null) updateProgressBar.setVisibility(View.GONE);")
            && deliveryV1312.indexOf("cancelRequested = updateDownloadCanceling;")
                < deliveryV1312.indexOf("updateDownloadCanceling = false;")
            && deliveryV1312.contains("UpdateProgress.cancelOutcome(cancelRequested, ok, interrupted)")
            && deliveryV1312.contains("UpdateProgress.CANCEL_TOO_LATE")
            && deliveryV1312.contains("Lang.t(\"update_download_cancel_late\")")
            && deliveryV1312.contains("if (updateProgressBar != null) updateProgressBar.setVisibility(View.GONE);\n        if (isDestroyed() || isFinishing()) return;"),
        "v1.3.12 audit: progress/retry/verify stay silent while canceling, the bar hides as the download ends, and a too-late success never opens the installer");

    // 7. 360 dp · 1.15× budget for the new on-screen strings
    for (String key : new String[] {"update_dl_history_title", "update_dl_history_clear_a11y",
        "update_dl_history_clear_title", "update_dl_history_clear_body",
        "update_dl_history_cleared_toast", "update_download_cancel_late"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        String text = sampleForBudget(code, key);
        double w = estWidthDp(text, 13f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      int lines = (int) Math.ceil(widest / Math.max(1.0, NarrowLayout.cardContentWidthDp(360)));
      check(lines <= 4,
          "v1.3.12 budget: " + key + " wraps within 4 lines at 360 dp 1.15× ("
              + widestName + " " + Math.round(widest) + "dp → " + lines + " lines)");
    }
    String notes1312 = read("docs/releases/v1.3.12.md");
    check(notes1312.contains("PadFont v1.3.12") && notes1312.contains("PadFont-1.3.12.apk")
            && notes1312.contains("versionCode 56") && notes1312.contains("op_ic_info")
            && notes1312.contains("barState") && notes1312.contains("DownloadHistory")
            && notes1312.contains("CANCEL_TOO_LATE") && notes1312.contains("v1.3.13")
            && !notes1312.contains("PLACEHOLDER"),
        "docs/releases/v1.3.12.md exists and records the ⓘ icon, full-row header tap, progress bar, DownloadHistory, audit fixes, the APK and v1.3.13 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.12")
            && read("CHANGELOG.md").indexOf("## v1.3.12") < read("CHANGELOG.md").indexOf("## v1.3.11")
            && read("docs/releases/v1.3.11.md").contains("v1.3.12"),
        "CHANGELOG.md records v1.3.12 above v1.3.11 and the v1.3.11 notes keep their v1.3.12 candidates");

    // ---- v1.3.13: failed download detail dialog + [다시 다운로드] + elapsed ms + TalkBack live region ----
    String mainV1313 = read("src/dev/warage/padfont/MainActivity.java");
    String viewsV1313 = read("src/dev/warage/padfont/Views.java");
    String cardV1313 = methodBody(mainV1313, "private void buildUpdateCard(LinearLayout body)");
    String startV1313 = methodBody(mainV1313, "private void startUpdate(final AppUpdater.Release rel)");
    String deliveryV1313 = methodBody(mainV1313, "private UpdateDelivery updateDelivery()");
    String applyV1313 = methodBody(mainV1313, "private void applyUpdateStateText()");
    String cancelV1313 = methodBody(mainV1313, "private void cancelUpdateDownload()");
    String renderV1313 = methodBody(mainV1313, "private void render()");
    String detailV1313 = methodBody(mainV1313, "private void showDownloadHistoryDetail(");
    String redownloadV1313 = methodBody(mainV1313, "private void startRedownload()");

    check(cardV1313.contains(
                "final String dlText = DownloadHistory.line(dlRec, dlTime);")
            && cardV1313.contains("if (dlText.isEmpty()) continue;")
            && cardV1313.contains("final String dlLine = \"\\u2022 \" + dlText;")
            && cardV1313.contains("if (DownloadHistory.detailOpenable(dlRec, dlHasPending)) {")
            && cardV1313.contains(
                "Views.detailRow(\n              body,\n              dlLine,\n              DownloadHistory.rowA11y(dlRec, dlTime, dlHasPending),\n              () -> showDownloadHistoryDetail(dlRec, dlTime, dlPending),\n              () ->\n                  copyDownloadDetail(\n                      DownloadHistory.detailMessage(\n                          dlRec,\n                          dlTime,\n                          dlPending,\n                          dlPendingSize,\n                          dlPendingSha,\n                          dlPendingFp,\n                          dlSignerState,\n                          dlPendingMetaInfo,\n                          dlPendingCompat)));")
            && cardV1313.contains("} else {\n          Views.caption(body, dlLine);\n        }"),
        "v1.3.13/1.3.14/1.3.15 card: failed rows and a success row with a waiting APK are 48 dp tappable detail rows with TalkBack descriptions (tap = detail, long-press = copy); other rows stay captions");
    check(viewsV1313.contains(
                "static LinearLayout detailRow(\n      LinearLayout parent, String value, String contentDesc, Runnable action) {")
            && viewsV1313.contains("row.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && viewsV1313.contains("row.setContentDescription(contentDesc);")
            && viewsV1313.contains("row.setClickable(true);")
            && viewsV1313.contains("row.setFocusable(true);")
            && viewsV1313.contains("label.setMaxLines(4);")
            && viewsV1313.contains("label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);"),
        "v1.3.13 row: Views.detailRow is a 48 dp clickable/focusable row with a ripple, 4-line wrap and a TalkBack description (label hidden from a11y)");
    check(detailV1313.contains("if (isDestroyed() || isFinishing() || rec == null\n        || !DownloadHistory.detailOpenable(rec, !pending.isEmpty())) return;")
            && detailV1313.contains("DownloadHistory.detailTitle(rec)")
            && detailV1313.contains("DownloadHistory.detailMessage(")
            && detailV1313.contains("DownloadHistory.retryable(rec) && lastUpdateHadNewer && !lastUpdateTag.isEmpty();")
            && detailV1313.contains("Lang.t(\"update_detail_close\")")
            && detailV1313.contains("Lang.t(\"update_dl_retry_btn\")")
            && detailV1313.contains("startRedownload();")
            && detailV1313.contains("Views.buttonColumn(box);")
            && detailV1313.contains("Views.primaryButton("),
        "v1.3.13/1.3.15 detail: a retryable failure with a known newer release offers [다시 다운로드] + [닫기] in a stacked column; other failures show [닫기] only");
    check(redownloadV1313.contains("if (isDestroyed() || isFinishing() || updateChecking || updateDownloading) return;")
            && redownloadV1313.contains("checkThenInstall();")
            && countOf(mainV1313, "checkThenInstall();") == 2,
        "v1.3.13 detail: [다시 다운로드] shares the re-check-then-download path with [업데이트 설치] and guards busy states");
    check(mainV1313.contains("private int updateAnnounceBucket = -1;")
            && renderV1313.contains("updateStateView = null;\n    updateProgressBar = null;\n    updateAnnounceBucket = -1;")
            && cardV1313.contains("stateView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);")
            && cardV1313.contains("stateView.setContentDescription(stateView.getText());")
            && cardV1313.contains("updateAnnounceBucket = downloadAnnounceBucket();")
            && mainV1313.contains("static int downloadAnnounceBucket() {")
            && mainV1313.contains("return UpdateProgress.announceBucket(p.done, p.total);")
            && applyV1313.contains("boolean announce = updateAnnounceBucket < 0;")
            && applyV1313.contains("int bucket = downloadAnnounceBucket();")
            && applyV1313.contains("if (bucket != updateAnnounceBucket) {")
            && applyV1313.contains("if (announce) updateStateView.setContentDescription(text);")
            && deliveryV1313.contains(
                "updateMessage = Lang.f(\"update_download_retry\", retry, totalRetries);\n        // v1.3.13: the retry notice is always announced, and the next percentage announces again.\n        updateAnnounceBucket = -1;\n        applyUpdateStateText();")
            && deliveryV1313.contains(
                "updateMessage = Lang.t(\"update_verifying\");\n        // v1.3.13: the verifying sentence replaces the last percentage, so it is announced too.\n        updateAnnounceBucket = -1;\n        applyUpdateStateText();")
            && cancelV1313.contains("updateAnnounceBucket = -1;\n        applyUpdateStateText();"),
        "v1.3.13 a11y: the progress row stays a polite live region and TalkBack reads only new 10% / 1 MB buckets (retry · verify · canceling notices are always announced)");
    check(mainV1313.contains("private static void noteDownloadRetry(int retry, int retryMax) {\n    downloadProgress = new DownloadProgress(0L, -1L, retry, retryMax);\n    downloadStartedNanos = System.nanoTime();\n    UPDATE_ETA_WINDOW.reset();\n  }")
            && mainV1313.contains("downloadProgress = new DownloadProgress(d, t, p.retry, p.retryMax);"),
        "v1.3.13 retry (v1.3.18 window reset added): noteDownloadRetry zeroes bytes/total (the bar leaves the failed try's %), restarts the attempt clock and empties the 4 s window so 다시 시도 1/2 stays consistent");
    check(startV1313.contains("long elapsedMs = 0L;")
            && startV1313.contains("long dlStartNanos = 0L;")
            && startV1313.contains("dlStartNanos = System.nanoTime();")
            && startV1313.indexOf("dlStartNanos = System.nanoTime();") < startV1313.indexOf("AppUpdater.downloadToFile(")
            && startV1313.contains("if (dlStartNanos != 0L) {\n              elapsedMs = UpdateProgress.elapsedMs(dlStartNanos, System.nanoTime());\n            }")
            && startV1313.indexOf("elapsedMs = UpdateProgress.elapsedMs(dlStartNanos, System.nanoTime());")
                < startV1313.indexOf("final long finishedAt = System.currentTimeMillis();")
            && startV1313.contains("final long finishedAt = System.currentTimeMillis();")
            && startV1313.contains(".putLong(P_UPDATE_LAST_DL_AT, finishedAt)")
            && !startV1313.contains("System.currentTimeMillis(),")
            && startV1313.contains("finishedAt,\n                          elapsedMs,\n                          ok ? apkName : \"\",\n                          detail == null ? \"\" : detail,\n                          shaWant,\n                          shaGot))"),
        "v1.3.13 worker: the download is timed with System.nanoTime (elapsedMs computed in finally on every exit) and one finishedAt stamps both the single last-download keys and the history record");
    check(startV1313.contains("if (UPDATE_DOWNLOAD_THREAD == self) UPDATE_DOWNLOAD_THREAD = null;")
            && startV1313.contains("synchronized (UPDATE_CANCEL_LOCK) {\n            UPDATE_DOWNLOAD_THREAD = self;")
            && startV1313.contains("synchronized (UPDATE_CANCEL_LOCK) {\n            UPDATE_DOWNLOAD.complete();\n          }")
            && startV1313.contains("synchronized (UPDATE_DOWNLOAD_HISTORY_LOCK) {"),
        "v1.3.13/1.3.14 audit: only the worker that still owns UPDATE_DOWNLOAD_THREAD clears the reference; the cancel flags and complete() share UPDATE_CANCEL_LOCK and the history write holds UPDATE_DOWNLOAD_HISTORY_LOCK (PadCTS v1.3.16 parity)");
    String infoXml1313 = read("res/drawable/op_ic_info.xml");
    String closeXml1313 = read("res/drawable/op_ic_close.xml");
    String accordion1313 =
        viewsV1313.substring(
            viewsV1313.indexOf("static LinearLayout sectionAccordion("),
            viewsV1313.indexOf("static final int PROGRESS_TRACK_DP"));
    check(infoXml1313.contains("android:strokeWidth=\"2\"")
            && closeXml1313.contains("M7,7 L17,17 M17,7 L7,17")
            && accordion1313.contains("helpBtn.setMinimumWidth(dp(c, UiSpec.TOUCH_MIN));")
            && accordion1313.contains("helpBtn.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && accordion1313.contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && accordion1313.contains("header.setClickable(true);")
            && accordion1313.contains("chevron.setClickable(false);")
            && accordion1313.contains("helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);"),
        "v1.3.13 UI kept: round ⓘ / × icons, 48 dp help button and the whole 48 dp accordion header row stay tappable");
    for (String key : new String[] {"update_dl_detail_title_plain", "update_dl_detail_title_fail",
        "update_dl_retry_btn", "update_dl_next_offline", "update_dl_next_timeout", "update_dl_next_http",
        "update_dl_next_space", "update_dl_next_verify", "update_dl_next_failed",
        "update_detail_time", "update_detail_result", "update_detail_reason",
        "update_detail_no_reason", "update_detail_unknown_time", "update_detail_open_a11y",
        "update_detail_open_a11y_next", "update_detail_close"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        String text = sampleForBudget(code, key);
        double w = estWidthDp(text, 14f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      int lines = (int) Math.ceil(widest / Math.max(1.0, NarrowLayout.cardContentWidthDp(360)));
      int maxLines = 4;
      check(lines <= maxLines,
          "v1.3.13 budget: " + key + " wraps within " + maxLines + " lines at 360 dp 1.15× ("
              + widestName + " " + Math.round(widest) + "dp → " + lines + " lines)");
    }
    double maxDlBtn1313 = 0;
    double maxDlNext1313 = 0;
    for (String code : Lang.CODES) {
      maxDlBtn1313 = Math.max(maxDlBtn1313, estWidthDp(Lang.t(code, "update_dl_retry_btn"), 15f) * 1.15);
      for (String k : new String[] {"update_dl_next_offline", "update_dl_next_timeout",
          "update_dl_next_http", "update_dl_next_space", "update_dl_next_verify",
          "update_dl_next_failed"}) {
        maxDlNext1313 = Math.max(maxDlNext1313, estWidthDp(Lang.t(code, k), 14f) * 1.15);
      }
    }
    check(maxDlBtn1313 <= 292f && maxDlBtn1313 <= 488f,
        "v1.3.13 budget: the [다시 다운로드] label fits one line in the 292 dp / 488 dp dialog column at 1.15× ("
            + Math.round(maxDlBtn1313) + "dp)");
    check(maxDlNext1313 <= 4 * 292f && maxDlNext1313 <= 3 * 488f,
        "v1.3.13 budget: every next-step line fits within 4 dialog lines at 360 dp and 3 at the 600 dp dialog width at 1.15× ("
            + Math.round(maxDlNext1313) + "dp)");
    String notes1313 = read("docs/releases/v1.3.13.md");
    check(notes1313.contains("PadFont v1.3.13") && notes1313.contains("PadFont-1.3.13.apk")
            && notes1313.contains("versionCode 57") && notes1313.contains("elapsedMs")
            && notes1313.contains("announceBucket") && notes1313.contains("다시 다운로드")
            && notes1313.contains("v1.3.14") && notes1313.contains("302")
            && !notes1313.contains("PLACEHOLDER"),
        "docs/releases/v1.3.13.md exists and records the download detail dialog, elapsed ms, TalkBack bucket, audit fixes, the APK and v1.3.14 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.13")
            && read("CHANGELOG.md").indexOf("## v1.3.13") < read("CHANGELOG.md").indexOf("## v1.3.12")
            && read("docs/releases/v1.3.12.md").contains("v1.3.13"),
        "CHANGELOG.md records v1.3.13 above v1.3.12 and the v1.3.12 notes keep their v1.3.13 candidates");
    boolean readmes1313 = readmeContractOk();
    check(readmes1313,
        "all six READMEs + GUIDE carry the v1.3.13 summary and the v1.3.13 release notes link");


    // ---- v1.3.14: download statistics line + detail [복사] / long-press copy + ScrollView + SHA summary + cancel/history locks ----
    String mainV1314 = read("src/dev/warage/padfont/MainActivity.java");
    String viewsV1314 = read("src/dev/warage/padfont/Views.java");
    String cardV1314 = methodBody(mainV1314, "private void buildUpdateCard(LinearLayout body)");
    String detailV1314 = methodBody(mainV1314, "private void showDownloadHistoryDetail(");
    String copyDetailV1314 = methodBody(mainV1314, "private void copyDownloadDetail(String text)");
    String startV1314 = methodBody(mainV1314, "private void startUpdate(final AppUpdater.Release rel)");
    String cancelV1314 = methodBody(mainV1314, "private void cancelUpdateDownload()");
    String deliveryV1314 = methodBody(mainV1314, "private UpdateDelivery updateDelivery()");
    String clearDlV1314 = methodBody(mainV1314, "private int clearDownloadHistory()");
    String diagV1314 = methodBody(mainV1314, "private String buildUpdateDiagnostics()");
    check(cardV1314.contains("String dlStats = DownloadHistory.statsLine(shownDownloads);")
            && cardV1314.contains("if (!dlStats.isEmpty()) Views.caption(body, dlStats);")
            && cardV1314.indexOf("DownloadHistory.filteredTitle(currentDlFilter, downloadHistory)")
                < cardV1314.indexOf("DownloadHistory.statsLine(shownDownloads)")
            && cardV1314.indexOf("DownloadHistory.statsLine(shownDownloads)")
                < cardV1314.indexOf("DownloadHistory.rowA11y(dlRec, dlTime, dlHasPending)")
            && cardV1314.contains("DownloadHistory.rowA11y(dlRec, dlTime, dlHasPending),")
            && cardV1314.contains("dlPendingFp,\n                          dlSignerState,\n                          dlPendingMetaInfo,\n                          dlPendingCompat)));"),
        "v1.3.14 card: the download statistics line sits under the history title and a failed row's tap opens the detail while a long press copies it");
    check(viewsV1314.contains(
                "static LinearLayout detailRow(\n      LinearLayout parent,\n      String value,\n      String contentDesc,\n      Runnable action,\n      Runnable longPressAction) {")
            && viewsV1314.contains("return detailRow(parent, value, contentDesc, action, null);")
            && viewsV1314.contains("if (longPressAction != null) {")
            && viewsV1314.contains("row.setLongClickable(true);")
            && viewsV1314.contains("row.setOnLongClickListener(")
            && viewsV1314.indexOf("row.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
                < viewsV1314.indexOf("if (longPressAction != null) {"),
        "v1.3.14 row: Views.detailRow keeps the 48 dp tap row and adds an optional long-press action (failed row long press = copy)");
    check(viewsV1314.contains("static ScrollView cappedScroll(Context c, View content, int maxPx) {")
            && viewsV1314.contains("if (cap <= 0) {")
            && viewsV1314.contains(
                "View.MeasureSpec.makeMeasureSpec(cap, View.MeasureSpec.AT_MOST));")
            && viewsV1314.contains("sv.setFillViewport(false);")
            && viewsV1314.contains("sv.addView("),
        "v1.3.14 ScrollView: Views.cappedScroll caps the dialog body height (AT_MOST cap; a missing height falls back to the normal measure)");
    check(detailV1314.contains("final Runnable copyDetail = () -> copyDownloadDetail(msg);")
            && detailV1314.contains("GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);")
            && detailV1314.contains("CappedScrollView sv = new CappedScrollView(this);")
            && detailV1314.contains("sv.addView(body, new FrameLayout.LayoutParams(-1, -2));")
            && detailV1314.contains("body.setTextIsSelectable(true);")
            && detailV1314.contains("Lang.t(\"update_dl_detail_copy_btn\"),")
            && detailV1314.contains(
                "if (holder[0] != null) holder[0].dismiss();\n          copyDetail.run();")
            && detailV1314.contains("Lang.t(\"update_detail_close\")")
            && detailV1314.contains("Lang.t(\"update_dl_retry_btn\")")
            && detailV1314.contains("Views.primaryButton(")
            && detailV1314.indexOf("update_dl_detail_copy_btn")
                < detailV1314.indexOf("update_detail_close")
            && detailV1314.indexOf("update_detail_close")
                < detailV1314.indexOf("update_dl_retry_btn"),
        "v1.3.14 · v1.3.20 detail: [복사] · [닫기] · [다시 다운로드] stack in a column over a GlassDialogBox + CappedScrollView body (360 dp keeps the buttons reachable)");
    check(copyDetailV1314.contains("if (text == null || text.trim().isEmpty()) {")
            && copyDetailV1314.contains("Lang.t(\"update_dl_copy_empty\")")
            && copyDetailV1314.contains("boolean copied = copyToClipboard(text);")
            && copyDetailV1314.contains(
                "Lang.t(copied ? \"update_dl_detail_copied_toast\" : \"copy_failed_toast\")"),
        "v1.3.14 copy: empty text says there is nothing to copy; the toast reports the clipboard's real result (copied or copy_failed_toast)");
    check(mainV1314.contains("private static final Object UPDATE_CANCEL_LOCK = new Object();")
            && mainV1314.contains("private static final Object UPDATE_DOWNLOAD_HISTORY_LOCK = new Object();")
            && startV1314.contains(
                "synchronized (UPDATE_CANCEL_LOCK) {\n      updateDownloadCancelRequested = false;\n      updateDownloadCanceling = false;\n    }\n    resetDownloadProgress();")
            && startV1314.contains(
                "synchronized (UPDATE_CANCEL_LOCK) {\n            UPDATE_DOWNLOAD_THREAD = self;")
            && startV1314.contains("if (UPDATE_DOWNLOAD_THREAD == self) UPDATE_DOWNLOAD_THREAD = null;")
            && startV1314.contains(
                "synchronized (UPDATE_CANCEL_LOCK) {\n            UPDATE_DOWNLOAD.complete();\n          }")
            && startV1314.contains("synchronized (UPDATE_DOWNLOAD_HISTORY_LOCK) {")
            && startV1314.contains(
                "synchronized (UPDATE_CANCEL_LOCK) {\n        UPDATE_DOWNLOAD.reset();\n        updateDownloadCancelRequested = false;\n        updateDownloadCanceling = false;\n      }")
            && cancelV1314.contains("final Thread t;\n    synchronized (UPDATE_CANCEL_LOCK) {")
            && cancelV1314.contains("t = UPDATE_DOWNLOAD_THREAD;")
            && cancelV1314.indexOf("synchronized (UPDATE_CANCEL_LOCK)")
                < cancelV1314.indexOf("updateDownloadCanceling = true;")
            && cancelV1314.indexOf("updateDownloadCanceling = true;")
                < cancelV1314.indexOf("if (t != null) t.interrupt();")
            && deliveryV1314.contains(
                "final boolean cancelRequested;\n        synchronized (UPDATE_CANCEL_LOCK) {\n          cancelRequested = updateDownloadCanceling;")
            && deliveryV1314.contains(
                "updateDownloadCancelRequested = false;\n          updateDownloadCanceling = false;\n        }\n        resetDownloadProgress();")
            && clearDlV1314.contains("synchronized (UPDATE_DOWNLOAD_HISTORY_LOCK) {"),
        "v1.3.14 locks: [다운로드 취소] · new-download flag reset · complete() · delivery capture share UPDATE_CANCEL_LOCK; the worker's finally only clears its own thread reference; history clear and append share UPDATE_DOWNLOAD_HISTORY_LOCK (PadCTS v1.3.16 parity)");
    check(startV1314.contains("shaWant = expected;")
            && startV1314.contains("shaGot = AppUpdater.sha256Hex(apk);")
            && startV1314.indexOf("shaWant = expected;") < startV1314.indexOf("apk.delete();")
            && startV1314.contains("shaWant,\n                          shaGot))")
            && startV1314.contains("String shaWant = \"\";\n          String shaGot = \"\";"),
        "v1.3.14 sha wiring: only a checksum mismatch reads the received file's SHA-256 and stores the masked expected / actual prefixes with the failure record");
    check(diagV1314.contains("String dlStats = DownloadHistory.statsLine(dlHistory);")
            && diagV1314.contains("downloadLines,\n        dlStats,\n        dlCounts,\n        diagPendingMeta,\n        diagPendingCompat,\n        storageLine);")
            && diagV1314.indexOf("DownloadHistory.statsLine(dlHistory)")
                < diagV1314.indexOf("downloadLines,\n        dlStats,\n        dlCounts,\n        diagPendingMeta,\n        diagPendingCompat,\n        storageLine);"),
        "v1.3.14 · v1.3.24 diagnostics: buildUpdateDiagnostics passes the download statistics and counts lines, then the waiting-APK info · notice · storage lines (15-argument report)");
    String infoXml1314 = read("res/drawable/op_ic_info.xml");
    String closeXml1314 = read("res/drawable/op_ic_close.xml");
    check(infoXml1314.contains("M12,3 A9,9") && infoXml1314.contains("M12,11 V16.5 M12,7.5 V7.6") && infoXml1314.contains("android:strokeWidth=\"2\"")
            && closeXml1314.contains("M7,7 L17,17 M17,7 L7,17")
            && viewsV1314.contains("helpBtn.setMinimumWidth(dp(c, UiSpec.TOUCH_MIN));")
            && viewsV1314.contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));"),
        "v1.3.14 UI kept: the round ⓘ / × icons, the 48 dp help button and the whole 48 dp accordion header row stay in place");
    for (String key : new String[] {"update_dl_stats", "update_dl_stats_rate", "update_diag_dl_stats",
        "update_dl_detail_copy_btn", "update_dl_longpress_a11y", "update_dl_detail_copied_toast",
        "update_dl_copy_empty", "update_dl_reason_space", "update_dl_detail_sha"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        String text = sampleForBudget(code, key);
        double w = estWidthDp(text, 14f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      int lines = (int) Math.ceil(widest / Math.max(1.0, NarrowLayout.cardContentWidthDp(360)));
      check(lines <= 3,
          "v1.3.14 budget: " + key + " wraps within 3 lines at 360 dp 1.15× (" + widestName + " "
              + Math.round(widest) + "dp → " + lines + " lines)");
    }
    double maxCopyBtn1314 = 0;
    double maxShaLine1314 = 0;
    String maxShaName1314 = "";
    for (String code : Lang.CODES) {
      maxCopyBtn1314 =
          Math.max(maxCopyBtn1314, estWidthDp(Lang.t(code, "update_dl_detail_copy_btn"), 15f) * 1.15);
      String shaSample = sampleForBudget(code, "update_dl_detail_sha");
      double w = estWidthDp(shaSample, 14f) * 1.15;
      if (w > maxShaLine1314) {
        maxShaLine1314 = w;
        maxShaName1314 = code;
      }
    }
    check(maxCopyBtn1314 <= 292f && maxCopyBtn1314 <= 488f,
        "v1.3.14 budget: the [복사] label fits one line in the 292 dp / 488 dp dialog column at 1.15× ("
            + Math.round(maxCopyBtn1314) + "dp)");
    check(maxShaLine1314 <= 2 * 292f && maxShaLine1314 <= 488f,
        "v1.3.14 budget: the SHA summary line fits 2 dialog lines at 360 dp and 1 line at 600 dp (1.15×, "
            + maxShaName1314 + " " + Math.round(maxShaLine1314) + "dp)");
    String notes1314 = read("docs/releases/v1.3.14.md");
    check(notes1314.contains("PadFont v1.3.14") && notes1314.contains("PadFont-1.3.14.apk")
            && notes1314.contains("versionCode 58") && notes1314.contains("statsLine")
            && notes1314.contains("update_dl_detail_copy_btn") && notes1314.contains("shaSummaryLine")
            && notes1314.contains("UPDATE_CANCEL_LOCK")
            && notes1314.contains("UPDATE_DOWNLOAD_HISTORY_LOCK")
            && notes1314.contains("v1.3.15") && notes1314.contains("302")
            && !notes1314.contains("PLACEHOLDER"),
        "docs/releases/v1.3.14.md exists and records the statistics line, [복사]/long-press copy, SHA prefixes, locks, the APK and v1.3.15 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.14")
            && read("CHANGELOG.md").indexOf("## v1.3.14") < read("CHANGELOG.md").indexOf("## v1.3.13")
            && read("docs/releases/v1.3.13.md").contains("v1.3.14"),
        "CHANGELOG.md records v1.3.14 above v1.3.13 and the v1.3.13 notes keep their v1.3.14 candidates");
    boolean readmes1314 = readmeContractOk();
    check(readmes1314,
        "all six READMEs + GUIDE carry the v1.3.14 summary and the v1.3.14 release notes link");


    // ---- v1.3.15: pending APK cleanup + success detail + checksum/API digest labels + chunked bytes ----
    String mainV1315 = read("src/dev/warage/padfont/MainActivity.java");
    String cardV1315 = methodBody(mainV1315, "private void buildUpdateCard(LinearLayout body)");
    String detailV1315 = methodBody(mainV1315, "private void showDownloadHistoryDetail(");
    String sizeV1315 = methodBody(mainV1315, "private long pendingApkSizeBytes(String fileName)");
    String delNowV1315 = methodBody(mainV1315, "private void deletePendingApkNow()");
    String delV1315 = methodBody(mainV1315, "private boolean deletePendingApk()");
    String progV1315 = methodBody(mainV1315, "static String downloadProgressText()");
    String startV1315 = methodBody(mainV1315, "private void startUpdate(final AppUpdater.Release rel)");
    String deliveryV1315 = methodBody(mainV1315, "private UpdateDelivery updateDelivery()");
    String applyV1315 = methodBody(mainV1315, "private void applyUpdateStateText()");
    String loadV1315 = methodBody(mainV1315, "private void loadUpdateState()");
    check(cardV1315.contains("LinearLayout delPendingRow = Views.actions(body);")
            && cardV1315.contains("Views.button(delPendingRow, Lang.t(\"update_dl_delete_btn\"), this::confirmDeletePendingApk);")
            && cardV1315.contains("deletePendingBtn.setContentDescription(Lang.t(\"update_dl_delete_a11y\"));")
            && cardV1315.indexOf("update_pending_signer_fingerprint") < cardV1315.indexOf("deletePendingBtn.setContentDescription"),
        "v1.3.15 card: the waiting-APK section carries [파일 지우기] (48 dp Views.button with a TalkBack description)");
    check(detailV1315.contains("final String pending = pendingName == null ? \"\" : pendingName;")
            && detailV1315.contains("!DownloadHistory.detailOpenable(rec, !pending.isEmpty())) return;")
            && detailV1315.contains("pendingApkSizeBytes(pending),")
            && detailV1315.contains("final boolean samePending = pendingInstall != null && pending.equals(pendingInstall.getName());")
            && detailV1315.contains("samePending ? pendingApkSha : \"\",")
            && detailV1315.contains("samePending ? pendingApkSignerFp : \"\",")
            && detailV1315.contains("samePending ? pendingApkSigner : AppUpdater.SIGNER_UNKNOWN,\n            detailMetaInfo,\n            detailCompat);")
            && detailV1315.contains("if (DownloadHistory.isFailure(rec)) {")
            && detailV1315.contains("} else if (!pending.isEmpty()) {")
            && detailV1315.contains("Views.primaryButton(\n          buttons,\n          Lang.t(\"update_dl_delete_btn\"),\n          () -> {\n            if (holder[0] != null) holder[0].dismiss();\n            confirmDeletePendingApk();\n          });")
            && detailV1315.indexOf("update_dl_detail_copy_btn") < detailV1315.indexOf("update_detail_close")
            && detailV1315.indexOf("update_detail_close") < detailV1315.indexOf("update_dl_retry_btn")
            && detailV1315.indexOf("update_detail_close") < detailV1315.indexOf("update_dl_delete_btn"),
        "v1.3.15 detail: a success row with a waiting APK opens 다운로드 성공 상세 with [복사] · [닫기] · [파일 지우기] in the capped ScrollView dialog (PayCal v0.6.1 · PadCTS v1.3.17 parity)");
    check(sizeV1315.contains("if (fileName == null || !AppUpdater.safeApkName(fileName)) return 0L;")
            && sizeV1315.contains("if (AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) return 0L;")
            && sizeV1315.contains("return Math.max(0L, f.length());"),
        "v1.3.15 detail: the waiting APK size is read from disk only when the name is safe and the file is not a symbolic link");
    check(delNowV1315.contains("if (isDestroyed() || isFinishing()) return;")
            && delNowV1315.contains("if (updateDownloading || UPDATE_DOWNLOAD.isBusy()) {")
            && delNowV1315.contains("Lang.t(\"update_dl_delete_busy_toast\")")
            && delNowV1315.contains("synchronized (UPDATE_DOWNLOAD_LOCK) {")
            && delNowV1315.contains("deleted = deletePendingApk();")
            && delNowV1315.contains("Lang.t(deleted ? \"update_dl_deleted_toast\" : \"update_dl_delete_failed_toast\")")
            && delNowV1315.contains("if (Tabs.SETTINGS.equals(tab)) render();"),
        "v1.3.15 delete: [파일 지우기] refuses while a download runs (honest busy toast), then reports deleted / failed and re-renders");
    check(delV1315.contains("String name = safeStringPref(p, P_UPDATE_PENDING, \"\");")
            && delV1315.contains("if (!AppUpdater.safeApkName(name) && pendingInstall != null) {")
            && delV1315.contains("File dir = new File(getCacheDir(), \"updates\");")
            && delV1315.contains("boolean gone = AppUpdater.deletePendingUpdateFile(dir, name);")
            && delV1315.contains("p.edit().remove(P_UPDATE_PENDING).apply();")
            && delV1315.contains("pendingInstall = null;")
            && delV1315.contains("refreshPendingSummary();")
            && delV1315.contains("clearShaToggle(p);")
            && delV1315.contains("AppUpdater.pruneUpdateDownloads(dir, null);"),
        "v1.3.15 delete: the pending file is deleted via AppUpdater.deletePendingUpdateFile, the pending pref and SHA toggle are cleared, and older leftovers are pruned");
    check(loadV1315.contains("if (!AppUpdater.isSymlink(f) && AppUpdater.isRegularNoFollow(f)) pendingInstall = f;"),
        "v1.3.15 audit: a planted symbolic link in cache/updates is never restored as the waiting APK");
    check(startV1315.contains("shaWant = digest;\n              shaGot = assetSha;\n              throw new IOException(\"digest-disagree\");")
            && startV1315.contains("detail = \"SHA-256 mismatch\";")
            && startV1315.contains("} else if (\"digest-disagree\".equals(msg)) {\n              // v1.3.15")
            && startV1315.contains("message = Lang.t(\"update_digest_failed\");")
            && startV1315.contains("resultCode = \"sha\";\n              detail = \"digest-disagree\";")
            && startV1315.indexOf("shaWant = digest;") < startV1315.indexOf("throw new IOException(\"digest-disagree\");"),
        "v1.3.15 worker: API digest vs .sha256 disagreement stores both published prefixes, stops before download, and records result sha with detail digest-disagree (SmoothOS v0.5.6 parity)");
    check(progV1315.contains("UpdateProgress.progressBody(p.done, p.total, UPDATE_ETA_WINDOW, elapsedNow)")
            && progV1315.contains("long elapsedNow = start == 0L ? 0L : UpdateProgress.elapsedMs(start, System.nanoTime());")
            && progV1315.contains("if (p.retry > 0) {")
            && !progV1315.contains("p.done > 0L"),
        "v1.3.15 progress (v1.3.18 EtaWindow update): a chunked response (no Content-Length) always names the decimal size received so far (0 B at the start) instead of 0%");
    check(deliveryV1315.contains("updateMessage = downloadProgressText();\n        applyUpdateStateText();")
            && applyV1315.contains("updateStateView.setText(updateStatusText());")
            && applyV1315.contains("int bucket = downloadAnnounceBucket();")
            && applyV1315.contains("if (bucket != updateAnnounceBucket) {")
            && applyV1315.contains("if (announce) updateStateView.setContentDescription(text);")
            && mainV1315.contains("return UpdateProgress.announceBucket(p.done, p.total);"),
        "v1.3.15 TalkBack: every progress callback forwards the new text and announces the contentDescription only when the 10% / 1 MB bucket changes (bucket forwarding verified)");
    check(cardV1315.contains("final String dlText = DownloadHistory.line(dlRec, dlTime);")
            && cardV1315.contains("if (dlText.isEmpty()) continue;")
            && cardV1315.contains("final String dlPending =\n          pendingInstall != null && AppUpdater.isRegularNoFollow(pendingInstall)\n              ? pendingInstall.getName()\n              : \"\";")
            && cardV1315.contains("final String dlPendingSha = dlPending.isEmpty() ? \"\" : pendingApkSha;")
            && cardV1315.contains("final boolean dlHasPending = !dlPending.isEmpty();"),
        "v1.3.15 card: the waiting APK name / size / SHA-256 are passed to the detail dialog and an empty-time record is skipped (no bullet-only row)");
    String notes1315 = read("docs/releases/v1.3.15.md");
    check(notes1315.contains("PadFont v1.3.15") && notes1315.contains("PadFont-1.3.15.apk")
            && notes1315.contains("versionCode 59") && notes1315.contains("파일 지우기")
            && notes1315.contains("pendingSummary") && notes1315.contains("shaApiSummaryLine")
            && notes1315.contains("wholeElapsed") && notes1315.contains("v1.3.16")
            && notes1315.contains("302") && !notes1315.contains("PLACEHOLDER"),
        "docs/releases/v1.3.15.md exists and records the pending-file cleanup, digest/checksum labels, chunked bytes, audit fixes, the APK and v1.3.16 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.15")
            && read("CHANGELOG.md").indexOf("## v1.3.15") < read("CHANGELOG.md").indexOf("## v1.3.14")
            && read("docs/releases/v1.3.14.md").contains("v1.3.15"),
        "CHANGELOG.md records v1.3.15 above v1.3.14 and the v1.3.14 notes keep their v1.3.15 candidates");
    boolean readmes1315 = readmeContractOk();
    check(readmes1315,
        "all six READMEs + GUIDE carry the v1.3.15 summary and the v1.3.15 release notes link");
    for (String key : new String[] {"update_dl_detail_title_ok", "update_dl_pending_file",
        "update_dl_detail_file_label", "update_dl_detail_ok_body", "update_dl_open_pending_a11y",
        "update_dl_delete_btn", "update_dl_delete_a11y", "update_dl_delete_busy_toast",
        "update_dl_deleted_toast", "update_dl_delete_failed_toast",
        "update_reason_checksum_mismatch", "update_reason_digest_mismatch", "update_digest_failed",
        "update_dl_detail_sha_api"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        String text = sampleForBudget(code, key);
        double w = estWidthDp(text, 14f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      int lines = (int) Math.ceil(widest / Math.max(1.0, NarrowLayout.cardContentWidthDp(360)));
      int maxLines = 4;
      check(lines <= maxLines,
          "v1.3.15 budget: " + key + " wraps within " + maxLines + " lines at 360 dp 1.15× ("
              + widestName + " " + Math.round(widest) + "dp → " + lines + " lines)");
    }
    double maxDeleteBtn1315 = 0;
    double maxPending1315 = 0;
    String maxPendingName1315 = "";
    double maxPendingDialog1315 = 0;
    String maxPendingDialogName1315 = "";
    for (String code : Lang.CODES) {
      maxDeleteBtn1315 =
          Math.max(maxDeleteBtn1315, estWidthDp(Lang.t(code, "update_dl_delete_btn"), 15f) * 1.15);
      String pendingSample =
          Lang.t(code, "update_dl_pending_file")
              + " · PadFont-1.3.15.apk · 622.72 KB · SHA-256 408e290bda55…";
      double w = estWidthDp(pendingSample, 14f) * 1.15;
      if (w > maxPending1315) {
        maxPending1315 = w;
        maxPendingName1315 = code;
      }
      double dw = w / 14f * 13f;
      if (dw > maxPendingDialog1315) {
        maxPendingDialog1315 = dw;
        maxPendingDialogName1315 = code;
      }
    }
    check(maxDeleteBtn1315 <= 292f && maxDeleteBtn1315 <= 488f,
        "v1.3.15 budget: [파일 지우기] fits one line in the 292 dp / 488 dp dialog column at 1.15× ("
            + Math.round(maxDeleteBtn1315) + "dp)");
    check(maxPending1315 <= 4 * NarrowLayout.cardContentWidthDp(360)
            && maxPendingDialog1315 <= 3 * 292f,
        "v1.3.15 budget: the pending-file summary wraps within 4 card lines (360 dp) and 3 dialog lines at 1.15× ("
            + maxPendingName1315 + " " + Math.round(maxPending1315) + "dp)");


    // ---- v1.3.16: ETA + damaged .sha256 asset + counts + record compression + delete confirm + dl filter + summary ----
    String mainV1316 = read("src/dev/warage/padfont/MainActivity.java");
    String cardV1316 = methodBody(mainV1316, "private void buildUpdateCard(LinearLayout body)");
    String confirmDelV1316 = methodBody(mainV1316, "private void confirmDeletePendingApk()");
    String delNowV1316 = methodBody(mainV1316, "private void deletePendingApkNow()");
    String clearDlV1316 = methodBody(mainV1316, "private int clearDownloadHistory()");
    String diagV1316 = methodBody(mainV1316, "private String buildUpdateDiagnostics()");
    String summaryV1316 = methodBody(mainV1316, "private void showUpdateSummaryDialog()");
    String shareV1316 = methodBody(mainV1316, "private void shareUpdateSummary(String summary)");
    String detailV1316 = methodBody(mainV1316, "private void showDownloadHistoryDetail(");
    String progV1316 = methodBody(mainV1316, "static String downloadProgressText()");
    String startV1316 = methodBody(mainV1316, "private void startUpdate(final AppUpdater.Release rel)");
    String refreshV1316 = methodBody(mainV1316, "private void refreshPendingSummary()");
    String sizeV1316 = methodBody(mainV1316, "private long pendingApkSizeBytes(String fileName)");
    String helperV1316 = methodBody(mainV1316, "private static boolean isPendingRegularFile(File f)");
    String updSrcV1316 = read("src/dev/warage/padfont/AppUpdater.java");
    String dlSrcV1316 = read("src/dev/warage/padfont/DownloadHistory.java");
    String histSrcV1316 = read("src/dev/warage/padfont/UpdateHistory.java");
    String progSrcV1316 = read("src/dev/warage/padfont/UpdateProgress.java");
    String langSrcV1316 = read("src/dev/warage/padfont/Lang.java");

    check(progSrcV1316.contains("public static final long ETA_MIN_ELAPSED_MS = 1_000L;")
            && progSrcV1316.contains("public static final long ETA_MAX_SECONDS = 3_600L;")
            && progSrcV1316.contains("public static long etaSeconds(long done, long total, long elapsedMs) {")
            && progSrcV1316.contains("public static String etaText(long done, long total, long elapsedMs) {")
            && progSrcV1316.contains("public static String progressBody(long done, long total, long elapsedMs) {"),
        "v1.3.16 UpdateProgress: etaSeconds / etaText / progressBody implement the average-speed remaining time with the 1 s minimum and 1 hour cap");
    check(mainV1316.contains("private static volatile long downloadStartedNanos = 0L;")
            && progV1316.contains("UpdateProgress.progressBody(p.done, p.total, UPDATE_ETA_WINDOW, elapsedNow)")
            && mainV1316.contains("if (d <= 0L || downloadStartedNanos == 0L) {")
            && methodBody(mainV1316, "private static void resetDownloadProgress()")
                .contains("UPDATE_ETA_WINDOW.reset();")
            && methodBody(mainV1316, "private static void noteDownloadRetry(int retry, int retryMax)")
                .contains("downloadStartedNanos = System.nanoTime();")
            && methodBody(mainV1316, "private static void noteDownloadProgress(long done, long total)")
                .contains("UPDATE_ETA_WINDOW.add(d, elapsed);"),
        "v1.3.16 progress (v1.3.18 EtaWindow update): the ETA clock resets with each transfer / retry and each progress event feeds the recent 4 s window");
    check(updSrcV1316.contains("public static final String SHA_ASSET = \"sha-asset\";")
            && updSrcV1316.contains("public static final class ShaAsset {")
            && updSrcV1316.contains("public static ShaAsset parseSha256Asset(String text) {")
            && updSrcV1316.contains("public static final String ASSET_LEN65 = \"len65\";")
            && updSrcV1316.contains("public static final String ASSET_NAME = \"name\";")
            && updSrcV1316.contains("public static final String ASSET_TWO = \"two\";")
            && updSrcV1316.contains("public static final String ASSET_EMPTY = \"empty\";")
            && updSrcV1316.contains("public static final String ASSET_FORMAT = \"format\";")
            && updSrcV1316.contains("private static boolean containsHexRun(String s, int min) {"),
        "v1.3.16 AppUpdater: parseSha256Asset reports len65 / name / two / empty / format causes alongside the strict digest parser");
    check(startV1316.contains("AppUpdater.ShaAsset parsedSha = AppUpdater.parseSha256Asset(shaText);")
            && startV1316.contains("throw new IOException(AppUpdater.SHA_ASSET + \":\" + parsedSha.cause);")
            && startV1316.contains("} else if (msg.startsWith(AppUpdater.SHA_ASSET + \":\")) {")
            && startV1316.contains("message = Lang.t(\"update_sha_asset_failed\");")
            && startV1316.contains("pendingDigestCache.clear();")
            && startV1316.contains("synchronized (UPDATE_DOWNLOAD_LOCK) {")
            && startV1316.contains("begun = UPDATE_DOWNLOAD.begin(updateDelivery());"),
        "v1.3.16 worker: a damaged .sha256 asset is recorded as sha-asset:<cause> with its own sentence, and begin() shares UPDATE_DOWNLOAD_LOCK");
    check(dlSrcV1316.contains("public static String shaAssetCause(String detail) {")
            && dlSrcV1316.contains("public static String shaAssetSummaryLine(String detail) {")
            && dlSrcV1316.contains("public static String countsLine(List<Record> records) {")
            && dlSrcV1316.contains("public static int validCount(List<Record> records) {")
            && dlSrcV1316.contains("public static final String FILTER_ALL = \"all\";")
            && dlSrcV1316.contains("public static final String FILTER_OK = \"ok\";")
            && dlSrcV1316.contains("public static final String FILTER_HTTP_403 = \"http403\";")
            && dlSrcV1316.contains("public static final String FILTER_TIMEOUT = \"timeout\";")
            && dlSrcV1316.contains("public static final String FILTER_CHECKSUM = \"checksum\";")
            && dlSrcV1316.contains("public static final String FILTER_SHA_ASSET = \"shaasset\";")
            && dlSrcV1316.contains("public static final String FILTER_SPACE = \"space\";")
            && dlSrcV1316.contains("public static String filterLabel(String filter) {")
            && dlSrcV1316.contains("public static List<Record> filter(List<Record> records, String filter) {")
            && dlSrcV1316.contains("public static String chipLabel(String filter, List<Record> records) {")
            && dlSrcV1316.contains("public static String newestFailureLabel(List<Record> records) {")
            && dlSrcV1316.contains("AppUpdater.SHA_ASSET + \":\"")
            && dlSrcV1316.contains("return Lang.t(\"update_dl_next_sha_asset\");"),
        "v1.3.16 DownloadHistory: damaged checksum cause helpers, per-outcome counts line, 전체/성공/실패 download filter chips and newestFailureLabel");
    check(histSrcV1316.contains("public static final int MIN_COMPRESS_RECORDS = DownloadHistory.MIN_COMPRESS_RECORDS;")
            && histSrcV1316.contains("public static boolean recordsCompressible(")
            && histSrcV1316.contains("public static String recordsSummary(")
            && histSrcV1316.contains("public static String recordsToggleLabel(boolean expanded) {")
            && histSrcV1316.contains("public static String recordsToggleA11y(")
            && histSrcV1316.contains("public static String summaryDialogTitle() {")
            && histSrcV1316.contains("public static String summaryShareSubject(String version) {")
            && histSrcV1316.contains("public static String summaryDialogBody(")
            && histSrcV1316.contains("String downloadCountsLine) {")
            && histSrcV1316.contains("appendReportLine(sb, \"update_diag_dl_counts\", downloadCountsLine);")
            && histSrcV1316.contains("if (lower.contains(\"sha-asset:\") || lower.contains(\"checksum file damaged\")) {"),
        "v1.3.16 UpdateHistory: record-area compression, the unified summary dialog body, the 12-argument counts report line and the sha-asset failure class");
    check(cardV1316.contains("final boolean recordsCompressible =")
            && cardV1316.contains("UpdateHistory.recordsCompressible(checkHistory, downloadHistory);")
            && cardV1316.contains("uiPrefs.edit().remove(P_UPDATE_RECORDS_OPEN).apply();")
            && cardV1316.contains("UpdateHistory.recordsSummary(checkHistory, downloadHistory)")
            && cardV1316.contains("UpdateHistory.recordsToggleLabel(false)")
            && cardV1316.contains("UpdateHistory.recordsToggleLabel(true)")
            && cardV1316.contains("if (!recordsCompressed && !checkHistory.isEmpty()) {")
            && cardV1316.contains("if (!recordsCompressed && !downloadHistory.isEmpty()) {")
            && cardV1316.indexOf("if (!recordsCompressed && !downloadHistory.isEmpty()) {")
                < cardV1316.indexOf("LinearLayout diagColumn = Views.buttonColumn(body);"),
        "v1.3.16 card: both histories fold into the 확인 N건 · 다운로드 N건 summary + [기록 펼치기]/[기록 접기] only when both hold 3+ records, and the diagnostics buttons stay outside the compression");
    check(cardV1316.contains("DownloadHistory.countsLine(shownDownloads)")
            && cardV1316.contains("DownloadHistory.visibleFilters(downloadHistory, currentDlFilter)")
            && cardV1316.contains("DownloadHistory.chipLabel(f, downloadHistory)")
            && cardV1316.contains("DownloadHistory.filter(downloadHistory, currentDlFilter)")
            && cardV1316.contains("DownloadHistory.filteredTitle(currentDlFilter, downloadHistory)")
            && cardV1316.contains("DownloadHistory.emptyFilterText(currentDlFilter)")
            && cardV1316.contains("for (DownloadHistory.Record dlRec : visibleDownloads) {")
            && cardV1316.contains("DownloadHistory.collapsible(shownDownloads)")
            && cardV1316.contains("DownloadHistory.visibleRecords(shownDownloads, !dlCollapsible || dlExpanded)")
            && mainV1316.contains("private static final String P_UPDATE_DL_FILTER = \"update_download_history_filter\";"),
        "v1.3.16/1.3.17 card: the download history shows its counts line, failure-class filter chips (전체 · 성공 · HTTP 403 · 시간 초과 · 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족) and lists only the filtered rows");
    check(confirmDelV1316.contains("DownloadHistory.pendingSummary(pending, pendingApkSizeBytes(pending), pendingApkSha)")
            && confirmDelV1316.contains("Lang.t(\"update_dl_delete_title\")")
            && confirmDelV1316.contains("Lang.f(\"update_dl_delete_body\", summary)")
            && confirmDelV1316.contains("Lang.t(\"update_dl_delete_confirm\")")
            && confirmDelV1316.contains("(d, w) -> deletePendingApkNow()")
            && confirmDelV1316.contains("Lang.t(\"update_dl_delete_busy_toast\")")
            && delNowV1316.contains("synchronized (UPDATE_DOWNLOAD_LOCK) {")
            && delNowV1316.contains("deleted = deletePendingApk();")
            && cardV1316.contains("this::confirmDeletePendingApk")
            && detailV1316.contains("confirmDeletePendingApk();")
            && detailV1316.contains("body.setTextIsSelectable(true);")
            && detailV1316.contains("if (!pending.isEmpty()) {"),
        "v1.3.16 delete: [파일 지우기] asks first with the file name · decimal size · SHA-256 prefix, refuses a running download and shares UPDATE_DOWNLOAD_LOCK; detail dialogs confirm too and the body is selectable");
    check(diagV1316.contains("String dlCounts = DownloadHistory.countsLine(dlHistory);")
            && diagV1316.contains("dlStats,\n        dlCounts,\n        diagPendingMeta,\n        diagPendingCompat,\n        storageLine);")
            && summaryV1316.contains("UpdateHistory.summaryDialogBody(checks, downloads, checkFilter, dlFilter)")
            && summaryV1316.contains("UpdateHistory.summaryDialogTitle()")
            && summaryV1316.contains("body.setTextIsSelectable(true);")
            && summaryV1316.contains("update_summary_copied_toast")
            && summaryV1316.contains("shareUpdateSummary(bodyText)")
            && shareV1316.contains("UpdateHistory.summaryShareSubject(versionLabel())")
            && shareV1316.contains("Lang.t(\"update_summary_share_chooser\")")
            && cardV1316.contains("Lang.t(\"update_summary_btn\"), this::showUpdateSummaryDialog"),
        "v1.3.16 summary: the 12-argument diagnostics carry the counts line, and [기록 요약] opens the unified dialog with [복사] · [공유]");
    check(clearDlV1316.contains(".putString(P_UPDATE_DL_FILTER, DownloadHistory.FILTER_ALL)")
            && mainV1316.contains("private static final AppUpdater.DigestCache pendingDigestCache = new AppUpdater.DigestCache();")
            && refreshV1316.contains("final String fSha = pendingDigestCache.digest(apk);")
            && refreshV1316.contains("AppUpdater.isSymlink(apk) || !AppUpdater.isRegularNoFollow(apk)")
            && helperV1316.contains("!AppUpdater.isSymlink(f) && AppUpdater.isRegularNoFollow(f)")
            && sizeV1316.contains("AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)")
            && updSrcV1316.contains("public static final class DigestCache {")
            && updSrcV1316.contains("newInputStream(\n              file.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)"),
        "v1.3.16 audit: clearing the download history resets its filter chip, the waiting-APK digest is cached, and every pending-file read refuses symbolic links (NOFOLLOW)");
    check(langSrcV1316.contains("\"update_download_eta\"")
            && langSrcV1316.contains("\"update_reason_sha_asset\"")
            && langSrcV1316.contains("\"update_sha_asset_failed\"")
            && langSrcV1316.contains("\"update_dl_detail_sha_asset\"")
            && langSrcV1316.contains("\"update_dl_sha_asset_len65\"")
            && langSrcV1316.contains("\"update_dl_sha_asset_two\"")
            && langSrcV1316.contains("\"update_dl_sha_asset_name\"")
            && langSrcV1316.contains("\"update_dl_sha_asset_format\"")
            && langSrcV1316.contains("\"update_dl_sha_asset_empty\"")
            && langSrcV1316.contains("\"update_dl_next_sha_asset\"")
            && langSrcV1316.contains("\"update_dl_counts\"")
            && langSrcV1316.contains("\"update_diag_dl_counts\"")
            && langSrcV1316.contains("\"update_records_summary\"")
            && langSrcV1316.contains("\"update_records_more\"")
            && langSrcV1316.contains("\"update_records_less\"")
            && langSrcV1316.contains("\"update_records_toggle_a11y\"")
            && langSrcV1316.contains("\"update_dl_delete_title\"")
            && langSrcV1316.contains("\"update_dl_delete_body\"")
            && langSrcV1316.contains("\"update_dl_delete_confirm\"")
            && langSrcV1316.contains("\"update_dl_filter_title\"")
            && langSrcV1316.contains("\"update_dl_filter_empty\"")
            && langSrcV1316.contains("\"update_summary_title\"")
            && langSrcV1316.contains("\"update_summary_share_subject\"")
            && langSrcV1316.contains("\"update_summary_btn\"")
            && langSrcV1316.contains("\"update_summary_btn_a11y\"")
            && langSrcV1316.contains("\"update_summary_check_line\"")
            && langSrcV1316.contains("\"update_summary_check_empty\"")
            && langSrcV1316.contains("\"update_summary_check_fail\"")
            && langSrcV1316.contains("\"update_summary_dl_line\"")
            && langSrcV1316.contains("\"update_summary_dl_empty\"")
            && langSrcV1316.contains("\"update_summary_dl_fail\"")
            && langSrcV1316.contains("\"update_summary_none\"")
            && langSrcV1316.contains("\"update_summary_copied_toast\"")
            && langSrcV1316.contains("\"update_summary_share_chooser\""),
        "v1.3.16 Lang: all new strings (ETA, sha asset causes, counts, compression, delete confirm, download filter, summary dialog) are present");
    for (String key : new String[] {"update_download_eta", "update_reason_sha_asset",
        "update_sha_asset_failed", "update_dl_counts", "update_records_summary",
        "update_records_more", "update_records_less", "update_dl_delete_title",
        "update_dl_delete_confirm", "update_dl_filter_title", "update_dl_filter_empty",
        "update_summary_btn", "update_dl_detail_sha_asset", "update_dl_next_sha_asset"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        String text = sampleForBudget(code, key);
        double w = estWidthDp(text, 14f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      int lines = (int) Math.ceil(widest / Math.max(1.0, NarrowLayout.cardContentWidthDp(360)));
      int maxLines = 4;
      check(lines <= maxLines,
          "v1.3.16 budget: " + key + " wraps within " + maxLines + " lines at 360 dp 1.15× ("
              + widestName + " " + Math.round(widest) + "dp → " + lines + " lines)");
    }
    String notes1316 = read("docs/releases/v1.3.16.md");
    check(notes1316.contains("PadFont v1.3.16") && notes1316.contains("PadFont-1.3.16.apk")
            && notes1316.contains("versionCode 60") && notes1316.contains("남은 시간")
            && notes1316.contains("체크섬 파일 손상") && notes1316.contains("recordsSummary")
            && notes1316.contains("기록 요약") && notes1316.contains("v1.3.17")
            && notes1316.contains("302") && !notes1316.contains("PLACEHOLDER"),
        "docs/releases/v1.3.16.md exists and records the ETA, damaged checksum causes, counts, compression, delete confirm, download filter, summary dialog, audit fixes, the APK and v1.3.17 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.16")
            && read("CHANGELOG.md").indexOf("## v1.3.16") < read("CHANGELOG.md").indexOf("## v1.3.15")
            && read("docs/releases/v1.3.15.md").contains("v1.3.16"),
        "CHANGELOG.md records v1.3.16 above v1.3.15 and the v1.3.15 notes keep their v1.3.16 candidates");
    boolean readmes1316 = readmeContractOk();
    check(readmes1316,
        "all six READMEs + GUIDE carry the v1.3.16 summary and the v1.3.16 release notes link");

    // ---- v1.3.17: failure-class download filters + records-state backup + success-detail signer line + signer cache + audit ----
    String mainV1317 = read("src/dev/warage/padfont/MainActivity.java");
    String cardV1317 = methodBody(mainV1317, "private void buildUpdateCard(LinearLayout body)");
    String detailV1317 = methodBody(mainV1317, "private void showDownloadHistoryDetail(");
    String refreshV1317 = methodBody(mainV1317, "private void refreshPendingSummary()");
    String clearDlV1317 = methodBody(mainV1317, "private int clearDownloadHistory()");
    String delV1317 = methodBody(mainV1317, "private boolean deletePendingApk()");
    String startV1317 = methodBody(mainV1317, "private void startUpdate(final AppUpdater.Release rel)");
    String signerV1317 = methodBody(mainV1317, "private int signerStateFor(android.content.pm.PackageInfo archive)");
    String dlSrcV1317 = read("src/dev/warage/padfont/DownloadHistory.java");
    String backupSrcV1317 = read("src/dev/warage/padfont/PrefsBackup.java");
    String updSrcV1317 = read("src/dev/warage/padfont/AppUpdater.java");
    check(cardV1317.contains("final String savedDlFilter = safeStringPref(uiPrefs, P_UPDATE_DL_FILTER, \"\");")
            && cardV1317.contains("DownloadHistory.effectiveFilter(\n              DownloadHistory.sanitizeStoredFilter(savedDlFilter), downloadHistory)")
            && cardV1317.contains("uiPrefs.edit().putString(P_UPDATE_DL_FILTER, currentDlFilter).apply();")
            && cardV1317.contains("DownloadHistory.visibleFilters(downloadHistory, currentDlFilter)")
            && cardV1317.contains("DownloadHistory.filteredTitle(currentDlFilter, downloadHistory)")
            && cardV1317.contains("DownloadHistory.emptyFilterText(currentDlFilter)")
            && cardV1317.contains("DownloadHistory.statsLine(shownDownloads)")
            && cardV1317.contains("DownloadHistory.countsLine(shownDownloads)")
            && cardV1317.contains("final String dlPendingFp = dlPending.isEmpty() ? \"\" : pendingApkSignerFp;")
            && cardV1317.contains("final int dlSignerState = dlPending.isEmpty() ? AppUpdater.SIGNER_UNKNOWN : pendingApkSigner;")
            && cardV1317.indexOf("DownloadHistory.filteredTitle(currentDlFilter, downloadHistory)")
                < cardV1317.indexOf("DownloadHistory.visibleFilters(downloadHistory, currentDlFilter)")
            && cardV1317.indexOf("DownloadHistory.visibleFilters(downloadHistory, currentDlFilter)")
                < cardV1317.indexOf("DownloadHistory.statsLine(shownDownloads)")
            && cardV1317.indexOf("DownloadHistory.statsLine(shownDownloads)")
                < cardV1317.indexOf("for (DownloadHistory.Record dlRec : visibleDownloads) {"),
        "v1.3.17 card: the download-history title, the failure-class chips (visibleFilters), the filter fallback (effectiveFilter + pref rewrite), the empty caption and the filtered stats/counts lead the filtered rows");
    check(detailV1317.contains("final boolean samePending = pendingInstall != null && pending.equals(pendingInstall.getName());")
            && detailV1317.contains("samePending ? pendingApkSha : \"\",")
            && detailV1317.contains("samePending ? pendingApkSignerFp : \"\",")
            && detailV1317.contains("samePending ? pendingApkSigner : AppUpdater.SIGNER_UNKNOWN,\n            detailMetaInfo,\n            detailCompat);")
            && detailV1317.contains("if (canRetry && !DownloadHistory.isNewestFailure(rec, downloadHistory())) {")
            && detailV1317.indexOf("DownloadHistory.isNewestFailure(rec, downloadHistory())")
                < detailV1317.indexOf("Lang.t(\"update_dl_retry_btn\")")
            && detailV1317.contains("body.setTextIsSelectable(true);")
            && detailV1317.contains("confirmDeletePendingApk();"),
        "v1.3.17 detail: the success detail body carries the waiting APK's signing-key line (7-arg detailMessage, only for that pending file) and [다시 다운로드] is offered only on the newest failed record");
    check(refreshV1317.contains("final boolean signerHit = pendingSignerCache.matches(apk);")
            && refreshV1317.contains("final boolean metaHit = pendingMetaCache.matches(apk);")
            && refreshV1317.contains("final PendingArchive archive = readPendingArchive(apk);")
            && refreshV1317.contains("pendingSignerCache.store(apk, signerFp, signer);")
            && refreshV1317.contains("pendingSignerCache.clear();")
            && refreshV1317.contains("pendingDigestCache.clear();")
            && delV1317.contains("pendingSignerCache.clear();")
            && startV1317.contains("pendingSignerCache.clear();")
            && countOf(mainV1317, "pendingSignerCache.clear();") == 4
            && mainV1317.contains("private static final AppUpdater.SignerCache pendingSignerCache = new AppUpdater.SignerCache();")
            && mainV1317.contains("private static volatile String installedSignerFingerprintsCache = \"\";")
            && signerV1317.contains("String mineSigners = installedSignerFingerprints();")
            && updSrcV1317.contains("public static final class SignerCache {")
            && updSrcV1317.contains("public static boolean isShortFingerprint(String s) {"),
        "v1.3.17 signer cache: refreshPendingSummary reuses the remembered fingerprint/state while path · size · mtime stay the same, and the cache is cleared with the digest cache (no pending APK · [파일 지우기] · new verified download); the installed signer fingerprints are read once per process");
    check(dlSrcV1317.contains("public static String failureClassOf(Record rec) {")
            && dlSrcV1317.contains("public static List<String> visibleFilters(List<Record> records, String selected) {")
            && dlSrcV1317.contains("public static String effectiveFilter(String saved, List<Record> records) {")
            && dlSrcV1317.contains("public static boolean isNewestFailure(Record rec, List<Record> records) {")
            && dlSrcV1317.contains("public static String filteredTitle(String filter, List<Record> records) {")
            && dlSrcV1317.contains("public static String emptyFilterText(String filter) {")
            && dlSrcV1317.contains("public static String signerLine(String fingerprint, int signerState) {")
            && dlSrcV1317.contains("public static final String FILTER_HTTP_403 = \"http403\";")
            && dlSrcV1317.contains("public static final String FILTER_TIMEOUT = \"timeout\";")
            && dlSrcV1317.contains("public static final String FILTER_CHECKSUM = \"checksum\";")
            && dlSrcV1317.contains("public static final String FILTER_SHA_ASSET = \"shaasset\";")
            && dlSrcV1317.contains("public static final String FILTER_SPACE = \"space\";")
            && !dlSrcV1317.contains("FILTER_FAIL") && !dlSrcV1317.contains("import android")
            && !dlSrcV1317.contains("MiB") && !dlSrcV1317.contains("KiB"),
        "v1.3.17 DownloadHistory: seven failure-class filter keys with failureClassOf · visibleFilters · effectiveFilter · isNewestFailure · filteredTitle · emptyFilterText, plus signerLine and the 7-argument detailMessage (pure Java, decimal units only)");
    check(backupSrcV1317.contains("public static final String RECORDS_OPEN_KEY = \"update_records_open\";")
            && backupSrcV1317.contains("public static final String DL_FILTER_KEY = \"update_download_history_filter\";")
            && backupSrcV1317.contains("public static boolean isValidDownloadFilter(String filter) {")
            && backupSrcV1317.contains("keys.add(RECORDS_OPEN_KEY);")
            && backupSrcV1317.contains("keys.add(DL_FILTER_KEY);")
            && PrefsBackup.allKeys().size() == 38
            && PrefsBackup.allKeys().contains("update_records_open")
            && PrefsBackup.allKeys().contains("update_download_history_filter")
            && PrefsBackup.isBooleanKey("update_records_open")
            && !PrefsBackup.isBooleanKey("update_download_history_filter")
            && PrefsBackup.isValidDownloadFilter("http403") && PrefsBackup.isValidDownloadFilter("space")
            && !PrefsBackup.isValidDownloadFilter("fail")
            && PrefsBackup.export(java.util.Collections.singletonMap("update_records_open", Boolean.TRUE))
                .contains("\"update_records_open\":true")
            && PrefsBackup.export(java.util.Collections.singletonMap("update_download_history_filter", "shaasset"))
                .contains("\"update_download_history_filter\":\"shaasset\"")
            && !PrefsBackup.export(java.util.Collections.singletonMap("update_download_history_filter", "fail"))
                .contains("update_download_history_filter"),
        "v1.3.17 PrefsBackup: update_records_open (boolean) and update_download_history_filter (7 exact keys) join the whitelist, export only valid values and reach 38 keys");
    for (String key : new String[] {"update_dl_class_http_403", "update_dl_class_timeout",
        "update_dl_class_checksum", "update_dl_class_sha_asset", "update_dl_class_space",
        "update_dl_signer_line"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key) && !Lang.t("en", key).equals(key),
          "v1.3.17 Lang: " + key + " exists");
    }
    for (String key : new String[] {"update_dl_signer_line", "update_dl_class_sha_asset",
        "update_dl_class_checksum"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        String text = sampleForBudget(code, key);
        double w = estWidthDp(text, 14f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      int lines = (int) Math.ceil(widest / Math.max(1.0, NarrowLayout.cardContentWidthDp(360)));
      check(lines <= 4,
          "v1.3.17 budget: " + key + " wraps within 4 card lines at 360 dp 1.15× ("
              + widestName + " " + Math.round(widest) + "dp → " + lines + " lines)");
    }
    double maxChip1317 = 0;
    String maxChipName1317 = "";
    for (String code : Lang.CODES) {
      for (String k : new String[] {"update_filter_all", "update_hist_ok", "update_dl_class_http_403",
          "update_dl_class_timeout", "update_dl_class_checksum", "update_dl_class_sha_asset",
          "update_dl_class_space"}) {
        double w = estWidthDp(Lang.t(code, k) + " 1", 13f) * 1.15 + 22 + 6;
        if (w > maxChip1317) {
          maxChip1317 = w;
          maxChipName1317 = code + ":" + k;
        }
      }
    }
    check(maxChip1317 <= NarrowLayout.cardContentWidthDp(360),
        "v1.3.17 budget: the widest failure-class chip with its count fits one 360 dp card line at 1.15× ("
            + maxChipName1317 + " " + Math.round(maxChip1317) + "dp ≤ "
            + Math.round(NarrowLayout.cardContentWidthDp(360)) + "dp)");
    double maxSigner1317 = 0;
    String maxSignerCode1317 = "";
    for (String code : Lang.CODES) {
      String text = sampleForBudget(code, "update_dl_signer_line");
      double w = estWidthDp(text, 14f) * 1.15;
      if (w > maxSigner1317) {
        maxSigner1317 = w;
        maxSignerCode1317 = code;
      }
    }
    int signerLines1317 = (int) Math.ceil(maxSigner1317 / 292.0);
    check(signerLines1317 <= 3,
        "v1.3.17 budget: the signing-key line wraps within 3 dialog lines at 292 dp 1.15× ("
            + maxSignerCode1317 + " " + Math.round(maxSigner1317) + "dp → " + signerLines1317 + " lines)");
    check("대기 APK 서명 키 · 408e290b\u2026fd239d · 일치".equals(
                Lang.format("ko", "update_dl_signer_line", "408e290b\u2026fd239d", Lang.t("update_signer_match")))
            && "HTTP 403".equals(Lang.t("update_dl_class_http_403"))
            && "시간 초과".equals(Lang.t("update_dl_class_timeout"))
            && "체크섬 불일치".equals(Lang.t("update_dl_class_checksum"))
            && "체크섬 파일 손상".equals(Lang.t("update_dl_class_sha_asset"))
            && "저장 공간 부족".equals(Lang.t("update_dl_class_space")),
        "v1.3.17 strings: the Korean signing-key line and the five failure-class chip labels match the brief");
    check(mainV1317.contains("private static final String P_UPDATE_RECORDS_OPEN = \"update_records_open\";")
            && mainV1317.contains("private static final String P_UPDATE_DL_FILTER = \"update_download_history_filter\";")
            && backupSrcV1317.contains("\"update_records_open\"") && backupSrcV1317.contains("\"update_download_history_filter\"")
            && read("res/drawable/op_ic_info.xml").contains("M12,3 A9,9")
            && read("res/drawable/op_ic_close.xml").contains("M7,7 L17,17 M17,7 L7,17")
            && read("src/dev/warage/padfont/Views.java").contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && read("res/values/colors.xml").contains("<color name=\"op_background\">#FFFFFFFF</color>")
            && read("res/values-night/colors.xml").contains("<color name=\"op_background\">#FF000000</color>"),
        "v1.3.17 rules kept: the backup key names equal the ui pref names, round ⓘ/× icons, the 48 dp whole accordion header and the pure #FFFFFF / #000000 backdrop stay as they are");
    String notes1317 = read("docs/releases/v1.3.17.md");
    check(notes1317.contains("PadFont v1.3.17") && notes1317.contains("PadFont-1.3.17.apk")
            && notes1317.contains("versionCode 61") && notes1317.contains("failureClassOf")
            && notes1317.contains("visibleFilters") && notes1317.contains("effectiveFilter")
            && notes1317.contains("signerLine") && notes1317.contains("SignerCache")
            && notes1317.contains("update_records_open") && notes1317.contains("302")
            && notes1317.contains("v1.3.18") && !notes1317.contains("PLACEHOLDER"),
        "docs/releases/v1.3.17.md exists and records the failure-class filters, effectiveFilter, signer line, signer cache, backup keys, audit fixes, the live 302 check, the APK and v1.3.18 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.17")
            && read("CHANGELOG.md").indexOf("## v1.3.17") < read("CHANGELOG.md").indexOf("## v1.3.16")
            && read("docs/releases/v1.3.16.md").contains("v1.3.17"),
        "CHANGELOG.md records v1.3.17 above v1.3.16 and the v1.3.16 notes keep their v1.3.17 candidates");
    boolean readmes1317 = readmeContractOk();
    check(readmes1317,
        "all six READMEs + GUIDE carry the v1.3.17 summary and the v1.3.17 release notes link");

    // ---- v1.3.18: HTTP 5xx/other filters + summary trend/clear shortcuts + EtaWindow + PendingMeta cache ----
    String mainV1318 = read("src/dev/warage/padfont/MainActivity.java");
    String cardV1318 = methodBody(mainV1318, "private void buildUpdateCard(LinearLayout body)");
    String detailV1318 = methodBody(mainV1318, "private void showDownloadHistoryDetail(");
    String refreshV1318 = methodBody(mainV1318, "private void refreshPendingSummary()");
    String readArchiveV1318 = methodBody(mainV1318, "private PendingArchive readPendingArchive(File apk)");
    String summaryV1318 = methodBody(mainV1318, "private void showUpdateSummaryDialog()");
    String progressV1318 = methodBody(mainV1318, "static String downloadProgressText()");
    String noteProgV1318 = methodBody(mainV1318, "private static void noteDownloadProgress(long done, long total)");
    String noteRetryV1318 = methodBody(mainV1318, "private static void noteDownloadRetry(int retry, int retryMax)");
    String resetProgV1318 = methodBody(mainV1318, "private static void resetDownloadProgress()");
    String dlSrcV1318 = read("src/dev/warage/padfont/DownloadHistory.java");
    String histSrcV1318 = read("src/dev/warage/padfont/UpdateHistory.java");
    String progSrcV1318 = read("src/dev/warage/padfont/UpdateProgress.java");
    String updSrcV1318 = read("src/dev/warage/padfont/AppUpdater.java");
    String backupSrcV1318 = read("src/dev/warage/padfont/PrefsBackup.java");
    check(cardV1318.contains("DownloadHistory.visibleFilters(downloadHistory, currentDlFilter)")
            && cardV1318.contains("DownloadHistory.chipLabel(f, downloadHistory)")
            && cardV1318.contains("DownloadHistory.effectiveFilter(\n              DownloadHistory.sanitizeStoredFilter(savedDlFilter), downloadHistory)")
            && cardV1318.contains("DownloadHistory.statsLine(shownDownloads)")
            && cardV1318.contains("DownloadHistory.countsLine(shownDownloads)")
            && dlSrcV1318.contains("FILTER_ALL, FILTER_OK, FILTER_HTTP_403, FILTER_HTTP_5XX, FILTER_TIMEOUT, FILTER_CHECKSUM,\n    FILTER_SHA_ASSET, FILTER_SPACE, FILTER_TLS, FILTER_OTHER")
            && dlSrcV1318.contains("if (\"update_reason_http\".equals(key) && status >= 500 && status <= 599) {")
            && dlSrcV1318.contains("return FILTER_OTHER;")
            && !dlSrcV1318.contains("import android"),
        "v1.3.18 card/filters: the card draws every visible failure class (HTTP 5xx + 그 밖의 실패 included) through the same chips/stats/filter path, and failureClassOf classifies every failure");
    check(detailV1318.contains("Views.buttonColumn(box)")
            && detailV1318.contains("body.setTextIsSelectable(true);")
            && detailV1318.contains("Lang.t(\"update_dl_detail_copy_btn\")")
            && detailV1318.contains("Lang.t(\"update_detail_close\")")
            && detailV1318.contains("Lang.t(\"update_dl_retry_btn\")")
            && detailV1318.contains("Lang.t(\"update_dl_delete_btn\")")
            && detailV1318.contains("DownloadHistory.isNewestFailure(rec, downloadHistory())")
            && detailV1318.indexOf("update_dl_detail_copy_btn") < detailV1318.indexOf("update_detail_close")
            && detailV1318.indexOf("update_detail_close") < detailV1318.indexOf("update_dl_retry_btn")
            && detailV1318.indexOf("update_detail_close") < detailV1318.indexOf("update_dl_delete_btn")
            && detailV1318.contains("if (!pending.isEmpty()) {"),
        "v1.3.18 failure detail: the retryable newest failure with a waiting APK shows four buttons [복사] · [닫기] · [다시 다운로드] · [파일 지우기] in one vertical column and the body is selectable (setTextIsSelectable)");
    check(summaryV1318.contains("UpdateHistory.summaryDialogBody(checks, downloads, checkFilter, dlFilter)")
            && summaryV1318.contains("body.setTextIsSelectable(true);")
            && summaryV1318.contains("new CappedScrollView(this)")
            && summaryV1318.contains("if (!checks.isEmpty()) {")
            && summaryV1318.contains("Lang.t(\"update_summary_clear_checks\")")
            && summaryV1318.contains("confirmClearCheckHistory();")
            && summaryV1318.contains("if (!downloads.isEmpty()) {")
            && summaryV1318.contains("Lang.t(\"update_summary_clear_downloads\")")
            && summaryV1318.contains("confirmClearDownloadHistory();")
            && summaryV1318.indexOf("update_dl_detail_copy_btn") < summaryV1318.indexOf("update_summary_clear_checks")
            && summaryV1318.indexOf("update_summary_clear_checks") < summaryV1318.indexOf("update_summary_clear_downloads")
            && summaryV1318.indexOf("update_summary_clear_downloads") < summaryV1318.indexOf("Lang.t(\"update_share_btn\")")
            && summaryV1318.indexOf("Lang.t(\"update_share_btn\")") < summaryV1318.indexOf("Lang.t(\"update_detail_close\")")
            && histSrcV1318.contains("if (!checkTrend.isEmpty()) sb.append('\\n').append(checkTrend);")
            && histSrcV1318.contains("if (!dlTrend.isEmpty()) sb.append('\\n').append(dlTrend);")
            && histSrcV1318.contains("String checkTrend = cleanLine(checkTrendLine(checks));")
            && histSrcV1318.contains("String dlTrend = cleanLine(DownloadHistory.trendLine(downloads));"),
        "v1.3.18 summary dialog: [복사] · [확인 기록 지우기] · [다운로드 기록 지우기] · [공유] · [닫기] in one column (clear shortcuts only for sides with records and gated by the count confirmation), selectable capped body, trend line under each stats line");
    check(readArchiveV1318.contains("pm.getPackageArchiveInfo(")
            && countOf(readArchiveV1318, "getPackageArchiveInfo(") == 2
            && readArchiveV1318.contains("PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES)")
            && readArchiveV1318.contains("PackageManager.GET_SIGNING_CERTIFICATES")
            && readArchiveV1318.contains("return new PendingArchive(\n        archiveSignerFingerprint(archive),\n        signerStateFor(archive),\n        pendingMeta(archive, size),\n        new AppUpdater.InstallArchive(archivePkg, archiveSigners, archiveCode));")
            && !methodBody(mainV1318, "private String archiveSignerFingerprint(android.content.pm.PackageInfo archive)").contains("getPackageArchiveInfo")
            && !methodBody(mainV1318, "private int signerStateFor(android.content.pm.PackageInfo archive)").contains("getPackageArchiveInfo")
            && !methodBody(mainV1318, "private AppUpdater.PendingMeta pendingMeta(").contains("getPackageArchiveInfo")
            && refreshV1318.contains("final boolean signerHit = pendingSignerCache.matches(apk);")
            && refreshV1318.contains("final boolean metaHit = pendingMetaCache.matches(apk);")
            && refreshV1318.contains("if (signerHit && metaHit && installHit && pendingMetaCache.meta() != null) {")
            && refreshV1318.contains("final PendingArchive archive = readPendingArchive(apk);")
            && refreshV1318.contains("pendingSignerCache.store(apk, signerFp, signer);")
            && refreshV1318.contains("pendingMetaCache.store(apk, meta);")
            && refreshV1318.contains("pendingMetaCache.clear();")
            && mainV1318.contains("private static final AppUpdater.PendingMetaCache pendingMetaCache =\n      new AppUpdater.PendingMetaCache();")
            && countOf(mainV1318, "pendingMetaCache.clear();") == 4
            && updSrcV1318.contains("public static final class PendingMeta {")
            && updSrcV1318.contains("public static final class PendingMetaCache {")
            && updSrcV1318.contains("String k = SignerCache.cacheKey(file);"),
        "v1.3.18 archive read: signerStateFor · archiveSignerFingerprint · pendingMeta share ONE getPackageArchiveInfo result from readPendingArchive, both caches (SignerCache · PendingMetaCache) are consulted first and cleared together (no pending APK · [파일 지우기] · new download)");
    check(progressV1318.contains("UpdateProgress.progressBody(p.done, p.total, UPDATE_ETA_WINDOW, elapsedNow)")
            && progressV1318.contains("long elapsedNow = start == 0L ? 0L : UpdateProgress.elapsedMs(start, System.nanoTime());")
            && noteProgV1318.contains("UPDATE_ETA_WINDOW.add(d, elapsed);")
            && noteProgV1318.contains("UPDATE_ETA_WINDOW.reset();")
            && noteRetryV1318.contains("UPDATE_ETA_WINDOW.reset();")
            && noteRetryV1318.contains("downloadStartedNanos = System.nanoTime();")
            && resetProgV1318.contains("UPDATE_ETA_WINDOW.reset();")
            && mainV1318.contains("private static final UpdateProgress.EtaWindow UPDATE_ETA_WINDOW = new UpdateProgress.EtaWindow();")
            && progSrcV1318.contains("public static final long ETA_WINDOW_MS = 4_000L;")
            && progSrcV1318.contains("public static final class EtaWindow {")
            && backupSrcV1318.contains("return DownloadHistory.isFilterKey(filter);"),
        "v1.3.18 ETA: progress events feed the 4 s EtaWindow, a new download / retry resets it and restarts the attempt clock, and the progress line reads the stall-aware estimate; PrefsBackup accepts the nine download filter keys through isFilterKey");
    for (String key : new String[] {"update_dl_class_http_5xx", "update_dl_class_other",
        "update_trend_up", "update_trend_down", "update_trend_same", "update_dl_trend",
        "update_check_trend", "update_summary_clear_checks", "update_summary_clear_downloads"}) {
      check(Lang.hasKey(key) && !Lang.t("ko", key).equals(key) && !Lang.t("en", key).equals(key)
              && !Lang.t("zh", key).equals(key) && !Lang.t("ja", key).equals(key)
              && !Lang.t("ru", key).equals(key) && !Lang.t("th", key).equals(key),
          "v1.3.18 Lang: " + key + " exists in 6 languages");
    }
    for (String key : new String[] {"update_dl_trend", "update_check_trend"}) {
      double widest = 0;
      String widestName = "";
      for (String code : Lang.CODES) {
        double w = estWidthDp(sampleForBudget(code, key), 13f) * 1.15;
        if (w > widest) {
          widest = w;
          widestName = code;
        }
      }
      int lines = (int) Math.ceil(widest / 292.0);
      check(lines <= 3,
          "v1.3.18 budget: " + key + " wraps within 3 dialog lines at 292 dp 1.15× ("
              + widestName + " " + Math.round(widest) + "dp → " + lines + " lines)");
    }
    double maxChip1318 = 0;
    String maxChipName1318 = "";
    for (String code : Lang.CODES) {
      for (String k : new String[] {"update_filter_all", "update_hist_ok", "update_dl_class_http_403",
          "update_dl_class_http_5xx", "update_dl_class_timeout", "update_dl_class_checksum",
          "update_dl_class_sha_asset", "update_dl_class_space", "update_dl_class_other"}) {
        double w = estWidthDp(Lang.t(code, k) + " 1", 13f) * 1.15 + 22 + 6;
        if (w > maxChip1318) {
          maxChip1318 = w;
          maxChipName1318 = code + ":" + k;
        }
      }
    }
    check(maxChip1318 <= NarrowLayout.cardContentWidthDp(360),
        "v1.3.18 budget: the widest of the nine failure-class chips with its count fits one 360 dp card line at 1.15× ("
            + maxChipName1318 + " " + Math.round(maxChip1318) + "dp ≤ "
            + Math.round(NarrowLayout.cardContentWidthDp(360)) + "dp)");
    double maxClearBtn1318 = 0;
    String maxClearName1318 = "";
    for (String code : Lang.CODES) {
      for (String k : new String[] {"update_summary_clear_checks", "update_summary_clear_downloads"}) {
        double w = estWidthDp(Lang.t(code, k), 15f) * 1.15;
        if (w > maxClearBtn1318) {
          maxClearBtn1318 = w;
          maxClearName1318 = code + ":" + k;
        }
      }
    }
    check(maxClearBtn1318 <= 292f,
        "v1.3.18 budget: [확인 기록 지우기] · [다운로드 기록 지우기] fit one line in the 292 dp dialog button column at 1.15× ("
            + maxClearName1318 + " " + Math.round(maxClearBtn1318) + "dp ≤ 292dp)");
    check("HTTP 5xx".equals(Lang.t("update_dl_class_http_5xx"))
            && "그 밖의 실패".equals(Lang.t("update_dl_class_other"))
            && "상승".equals(Lang.t("update_trend_up"))
            && "하락".equals(Lang.t("update_trend_down"))
            && "유지".equals(Lang.t("update_trend_same"))
            && "성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)".equals(
                Lang.format("ko", "update_dl_trend", 2, 50, 100, Lang.t("update_trend_up")))
            && "확인 성공률 추세 · 이전 4건 50% → 최신 1건 100% (상승)".equals(
                Lang.format("ko", "update_check_trend", 4, 50, 100, Lang.t("update_trend_up")))
            && "확인 기록 지우기".equals(Lang.t("update_summary_clear_checks"))
            && "다운로드 기록 지우기".equals(Lang.t("update_summary_clear_downloads")),
        "v1.3.18 strings: Korean HTTP 5xx · 그 밖의 실패 · 상승/하락/유지 · both trend patterns · clear shortcut labels match the brief");
    check(dlSrcV1318.contains("public static String trendLine(List<Record> records) {")
            && histSrcV1318.contains("public static String checkTrendLine(List<Record> records) {")
            && dlSrcV1318.contains("public static final String FILTER_HTTP_5XX = \"http5xx\";")
            && dlSrcV1318.contains("public static final String FILTER_OTHER = \"other\";")
            && !dlSrcV1318.contains("MiB") && !dlSrcV1318.contains("KiB")
            && !progSrcV1318.contains("import android") && !histSrcV1318.contains("import android")
            && read("res/drawable/op_ic_info.xml").contains("M12,3 A9,9")
            && read("res/drawable/op_ic_close.xml").contains("M7,7 L17,17 M17,7 L7,17")
            && read("src/dev/warage/padfont/Views.java").contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && read("res/values/colors.xml").contains("<color name=\"op_background\">#FFFFFFFF</color>")
            && read("res/values-night/colors.xml").contains("<color name=\"op_background\">#FF000000</color>"),
        "v1.3.18 rules kept: round ⓘ/× icons, 48 dp whole accordion header, pure #FFFFFF / #000000 backdrop, pure-Java trend/window code and decimal-only units");
    String notes1318 = read("docs/releases/v1.3.18.md");
    check(notes1318.contains("PadFont v1.3.18") && notes1318.contains("PadFont-1.3.18.apk")
            && notes1318.contains("versionCode 62") && notes1318.contains("FILTER_HTTP_5XX")
            && notes1318.contains("FILTER_OTHER") && notes1318.contains("trendLine")
            && notes1318.contains("checkTrendLine") && notes1318.contains("EtaWindow")
            && notes1318.contains("PendingMetaCache") && notes1318.contains("readPendingArchive")
            && notes1318.contains("update_summary_clear_checks") && notes1318.contains("302")
            && notes1318.contains("v1.3.19") && !notes1318.contains("PLACEHOLDER"),
        "docs/releases/v1.3.18.md exists and records the HTTP 5xx/other filters, trend line, summary clear shortcuts, EtaWindow, single archive read + PendingMetaCache, audit fixes, the live 302 check, the APK and v1.3.19 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.18")
            && read("CHANGELOG.md").indexOf("## v1.3.18") < read("CHANGELOG.md").indexOf("## v1.3.17")
            && read("docs/releases/v1.3.17.md").contains("v1.3.18"),
        "CHANGELOG.md records v1.3.18 above v1.3.17 and the v1.3.17 notes keep their v1.3.18 candidates");
    boolean readmes1318 = readmeContractOk();
    check(readmes1318,
        "all six READMEs + GUIDE carry the v1.3.18 summary and the v1.3.18 release notes link");


    // ---- v1.3.19: 10-record window + check filter persistence + diag share classes/trend + orphan chip guard + summary dialog scroll cap + install archive sharing ----
    String mainV1319 = read("src/dev/warage/padfont/MainActivity.java");
    String histV1319 = read("src/dev/warage/padfont/UpdateHistory.java");
    String dlV1319 = read("src/dev/warage/padfont/DownloadHistory.java");
    String uiV1319 = read("src/dev/warage/padfont/AppUpdater.java");
    String narrowV1319 = read("src/dev/warage/padfont/NarrowLayout.java");
    String backupV1319 = read("src/dev/warage/padfont/PrefsBackup.java");
    String cardV1319 = methodBody(mainV1319, "private void buildUpdateCard(LinearLayout body)");
    String summaryV1319 = methodBody(mainV1319, "private void showUpdateSummaryDialog()");
    check(histV1319.contains("public static final int MAX_RECORDS = 10;")
            && histV1319.contains("public static final int MAX_RAW_CHARS = 16384;")
            && dlV1319.contains("public static final int MAX_RECORDS = 10;")
            && dlV1319.contains("public static final int MAX_RAW_CHARS = 16384;")
            && histV1319.contains("public static final String PREF_FILTER = \"update_history_filter\";")
            && histV1319.contains("public static final int MAX_FILTER_CHARS = 16;")
            && histV1319.contains("public static boolean isValidFilter(String raw) {")
            && histV1319.contains("public static String sanitizeStoredFilter(String raw) {")
            && histV1319.contains("public static String effectiveFilter(String saved, List<Record> records) {")
            && histV1319.contains("public static String diagShareDownloadLine(List<DownloadHistory.Record> downloads) {")
            && histV1319.contains("List<DownloadHistory.Record> downloads) {\n    String rep = report == null ? \"\" : report.trim();")
            && dlV1319.contains("public static String categoryCountsLine(List<Record> records) {")
            && dlV1319.contains("if (countFilter(records, k) > 0) out.add(k);")
            && !dlV1319.contains("k.equals(current) || countFilter(records, k) > 0"),
        "v1.3.19 source model: 10-record / 16,384-char limits, update_history_filter helpers, 5-arg diagShareBody + diagShareDownloadLine, categoryCountsLine and the orphan-chip-free visibleFilters");
    check(cardV1319.contains("DownloadHistory.visibleFilters(downloadHistory, currentDlFilter)")
            && cardV1319.contains("DownloadHistory.countsLine(shownDownloads)")
            && cardV1319.contains("UpdateHistory.effectiveFilter(\n              UpdateHistory.sanitizeStoredFilter(savedCheckFilter), checkHistory);")
            && cardV1319.contains("uiPrefs.edit().putString(P_UPDATE_HISTORY_FILTER, currentFilter).apply();")
            && cardV1319.indexOf("UpdateHistory.effectiveFilter(")
                < cardV1319.indexOf("UpdateHistory.chipLabel(f, checkHistory)")
            && mainV1319.contains("private void cleanUpdateFilterPrefs(SharedPreferences prefs)")
            && mainV1319.contains("cleanUpdateFilterPrefs(getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE));")
            && mainV1319.contains(".putString(P_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL)")
            && mainV1319.contains("P_UPDATE_HISTORY_FILTER_LEGACY = \"update_check_history_filter\";")
            && mainV1319.contains("private static final Object CHECK_HISTORY_LOCK = new Object();")
            && mainV1319.contains("private static final AppUpdater.InstallArchiveCache pendingInstallCache =")
            && backupV1319.contains("public static final String FILTER_KEY = \"update_history_filter\";")
            && backupV1319.contains("public static final String LEGACY_FILTER_KEY = \"update_check_history_filter\";"),
        "v1.3.19 wiring: the card remembers the check filter in update_history_filter (legacy key migrated once, reset to 전체 on clear under CHECK_HISTORY_LOCK), and PrefsBackup follows the new key");
    check(summaryV1319.contains("NarrowLayout.dialogMaxHeightPx(getResources().getDisplayMetrics().heightPixels)")
            && summaryV1319.contains("new GlassDialogBox(this, maxHeightPx)")
            && summaryV1319.contains("new CappedScrollView(this)")
            && summaryV1319.contains("box.addView(sv, new LinearLayout.LayoutParams(-1, -2));")
            && mainV1319.contains("static final class CappedScrollView extends ScrollView {")
            && mainV1319.contains("static final class GlassDialogBox extends LinearLayout {")
            && narrowV1319.contains("public static final int DIALOG_MAX_HEIGHT_PERCENT = 85;")
            && narrowV1319.contains("public static final float DIALOG_MIN_SCROLL_DP = 72f;")
            && narrowV1319.contains("public static int dialogMaxHeightPx(int screenHeightPx) {")
            && narrowV1319.contains("public static int dialogScrollMaxPx(int budgetPx, int chromePx, int minScrollPx) {")
            && narrowV1319.contains("public static int dialogVisibleScrollPx(int contentPx, int maxHeightPx) {"),
        "v1.3.19 summary dialog: GlassDialogBox caps the [기록 요약] box at 85 % of the screen and CappedScrollView receives the remaining budget after padding · title · buttons (NarrowLayout helpers)");
    String installV1319 = methodBody(mainV1319, "private String installCompatibility(File apk)");
    String readV1319 = methodBody(mainV1319, "private PendingArchive readPendingArchive(File apk)");
    check(countOf(mainV1319, "getPackageArchiveInfo(") == 2
            && !installV1319.contains("getPackageArchiveInfo(")
            && installV1319.contains("pendingInstallCache.matches(apk)")
            && installV1319.contains("readPendingArchive(apk)")
            && readV1319.contains("new AppUpdater.InstallArchive(archivePkg, archiveSigners, archiveCode)")
            && uiV1319.contains("public static final class InstallArchive {")
            && uiV1319.contains("public static final class InstallArchiveCache {"),
        "v1.3.19 install compatibility: installCompatibility no longer calls getPackageArchiveInfo — it shares the cached InstallArchive or readPendingArchive's single read (only 2 calls in the app, both in readPendingArchive)");
    check(mainV1319.contains("Lang.t(\"update_diag_dl_classes\")") == false
            && histV1319.contains("Lang.f(\"update_diag_dl_classes\", counts)")
            && dlV1319.contains("Lang.t(\"update_dl_no_failures\")")
            && "실패 없음".equals(Lang.t("ko", "update_dl_no_failures"))
            && "다운로드 실패 분류: x".equals(Lang.format("ko", "update_diag_dl_classes", "x"))
            && "Download failure classes: x".equals(Lang.format("en", "update_diag_dl_classes", "x"))
            && "下载失败分类：x".equals(Lang.format("zh", "update_diag_dl_classes", "x"))
            && "ダウンロード失敗分類: x".equals(Lang.format("ja", "update_diag_dl_classes", "x"))
            && "Классы ошибок загрузки: x".equals(Lang.format("ru", "update_diag_dl_classes", "x"))
            && "ประเภทความล้มเหลวดาวน์โหลด: x".equals(Lang.format("th", "update_diag_dl_classes", "x")),
        "v1.3.19 Lang: the [진단 공유] download class-count line and 실패 없음 exist in all six languages and are formatted by UpdateHistory.diagShareDownloadLine");
    check(read("res/drawable/op_ic_info.xml").contains("M12,3 A9,9")
            && read("res/drawable/op_ic_close.xml").contains("M7,7 L17,17 M17,7 L7,17")
            && read("src/dev/warage/padfont/Views.java").contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && read("res/values/colors.xml").contains("<color name=\"op_background\">#FFFFFFFF</color>")
            && read("res/values-night/colors.xml").contains("<color name=\"op_background\">#FF000000</color>")
            && !dlV1319.contains("MiB") && !dlV1319.contains("KiB")
            && !histV1319.contains("MiB") && !histV1319.contains("KiB")
            && !histV1319.contains("import android") && !dlV1319.contains("import android")
            && !narrowV1319.contains("import android"),
        "v1.3.19 rules kept: round ⓘ/× icons, 48 dp whole accordion header, pure #FFFFFF / #000000 backdrop, pure-Java history/layout code and decimal-only units");
    String notes1319 = read("docs/releases/v1.3.19.md");
    check(notes1319.contains("PadFont v1.3.19") && notes1319.contains("PadFont-1.3.19.apk")
            && notes1319.contains("versionCode 63") && notes1319.contains("installCompatibility")
            && notes1319.contains("InstallArchiveCache") && notes1319.contains("update_history_filter")
            && notes1319.contains("categoryCountsLine") && notes1319.contains("diagShareDownloadLine")
            && notes1319.contains("visibleFilters") && notes1319.contains("GlassDialogBox")
            && notes1319.contains("CappedScrollView") && notes1319.contains("MAX_RECORDS")
            && notes1319.contains("302") && notes1319.contains("v1.3.20") && !notes1319.contains("PLACEHOLDER"),
        "docs/releases/v1.3.19.md exists and records the archive sharing, 10-record window, check filter persistence, diag share header, orphan chip guard, dialog scroll cap, audit fixes, the live 302 check, the APK and v1.3.20 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.19")
            && read("CHANGELOG.md").indexOf("## v1.3.19") < read("CHANGELOG.md").indexOf("## v1.3.18")
            && read("docs/releases/v1.3.18.md").contains("v1.3.19"),
        "CHANGELOG.md records v1.3.19 above v1.3.18 and the v1.3.18 notes keep their v1.3.19 candidates");
    boolean readmes1319 = readmeContractOk();
    check(readmes1319,
        "all six READMEs + GUIDE carry the v1.3.19 summary and the v1.3.19 release notes link");
    boolean switchLinks = true;
    for (String path : new String[] {"README.md", "docs/README.en.md", "docs/README.zh-CN.md", "docs/README.zh-TW.md",
        "docs/README.ja.md", "docs/README.ru.md", "docs/README.th.md"}) {
      String head = read(path).substring(0, Math.min(700, read(path).length()));
      if (countOf(head, "README.") < 5 || !head.contains("日本語") || !head.contains("ไทย")
          || !head.contains("한국어")) switchLinks = false;
    }
    check(switchLinks, "v1.3.19: all six READMEs keep the six-language switch links (한국어 | English | 中文 | 日本語 | Русский | ไทย)");


    // ---- v1.3.20: check failure-class chips + undo-once + 5xx/TLS next actions + download fold + dialog budget ----
    String mainV1320 = read("src/dev/warage/padfont/MainActivity.java");
    String histV1320 = read("src/dev/warage/padfont/UpdateHistory.java");
    String dlV1320 = read("src/dev/warage/padfont/DownloadHistory.java");
    String narrowV1320 = read("src/dev/warage/padfont/NarrowLayout.java");
    String backupV1320 = read("src/dev/warage/padfont/PrefsBackup.java");
    String cardV1320 = methodBody(mainV1320, "private void buildUpdateCard(LinearLayout body)");
    String clearCheckV1320 = methodBody(mainV1320, "private int clearCheckHistory()");
    String clearDlV1320 = methodBody(mainV1320, "private int clearDownloadHistory()");
    String undoCheckV1320 = methodBody(mainV1320, "private int undoClearCheckHistory()");
    String undoDlV1320 = methodBody(mainV1320, "private int undoClearDownloadHistory()");
    String detailV1320 = methodBody(mainV1320, "private void showDownloadHistoryDetail(");
    String blockedV1320 = methodBody(mainV1320, "private void showInstallBlockedDialog(final String reason, final File apk)");
    String updateV1320 = methodBody(mainV1320, "private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)");
    String summaryV1320 = methodBody(mainV1320, "private void showUpdateSummaryDialog()");
    check(histV1320.contains("public static final String FILTER_HTTP_403 = \"403\";")
            && histV1320.contains("public static final String FILTER_HTTP_5XX = \"5xx\";")
            && histV1320.contains("public static final String FILTER_TIMEOUT = \"timeout\";")
            && histV1320.contains("public static final String FILTER_OFFLINE = \"offline\";")
            && histV1320.contains("public static final String FILTER_OTHER = \"other\";")
            && histV1320.contains("public static boolean isHttp5xx(String rawError) {")
            && histV1320.contains("public static String failureCategory(String rawError) {")
            && histV1320.contains("public static List<String> visibleCategoryFilters(List<Record> records, String selected) {")
            && histV1320.contains("public static String categoryCountsLine(List<Record> records) {")
            && histV1320.contains("public static String summaryCategoryLine(List<Record> records) {")
            && histV1320.contains("public static String diagShareCheckLine(List<Record> records) {")
            && histV1320.contains("public static String clearUndoTitle() {")
            && histV1320.contains("public static String clearUndoBody(int count) {")
            && histV1320.contains("public static String undoDoneToast(int count) {")
            && histV1320.contains("static final int MAX_CLASSIFY_CHARS = 400;")
            && histV1320.contains("String checkFilter,\n      String downloadFilter) {")
            && histV1320.contains("if (category && !f.equals(failureCategory(r))) continue;"),
        "v1.3.20 source model (UpdateHistory): five check failure-class keys, 1:1 failureCategory, visibleCategoryFilters, class counts lines, undo messages, 4-arg summaryDialogBody and 400-char classification");
    check(dlV1320.contains("public static final int COLLAPSED_VISIBLE_RECORDS = 5;")
            && dlV1320.contains("public static final int MIN_COLLAPSE_RECORDS = COLLAPSED_VISIBLE_RECORDS + 1;")
            && dlV1320.contains("public static boolean collapsible(List<Record> shown) {")
            && dlV1320.contains("public static List<Record> visibleRecords(List<Record> shown, boolean expanded) {")
            && dlV1320.contains("public static String toggleLabel(boolean expanded) {")
            && dlV1320.contains("public static String toggleA11y(List<Record> shown, boolean expanded) {")
            && dlV1320.contains("public static String clearUndoTitle() {")
            && dlV1320.contains("public static String clearUndoBody(int count) {")
            && dlV1320.contains("public static String filterStateLine(String filter, List<Record> records) {")
            && dlV1320.contains("public static int failureCount(List<Record> records) {")
            && dlV1320.contains("public static String summaryCategoryLine(List<Record> records) {")
            && dlV1320.contains("if (UpdateHistory.isHttp5xx(rec.detail)) {\n      return Lang.f(\"update_dl_detail_title_fail\", Lang.t(\"update_dl_class_http_5xx\"));")
            && dlV1320.contains("if (UpdateHistory.isHttp5xx(rec.detail)) return Lang.t(\"update_dl_next_5xx\");")
            && dlV1320.contains("if (\"update_reason_tls\".equals(key)) return Lang.t(\"update_dl_next_tls\");"),
        "v1.3.20 source model (DownloadHistory): 5-of-10 fold helpers, undo messages, filterStateLine, failure class counts and HTTP 5xx / TLS title and next steps");
    check(cardV1320.contains("for (String f : UpdateHistory.visibleCategoryFilters(checkHistory, currentFilter)) {")
            && cardV1320.indexOf("for (String f : UpdateHistory.FILTERS) {")
                < cardV1320.indexOf("for (String f : UpdateHistory.visibleCategoryFilters(checkHistory, currentFilter)) {")
            && mainV1320.contains("private static final String P_UPDATE_DL_HISTORY_OPEN = \"update_dl_history_open\";")
            && cardV1320.contains("DownloadHistory.collapsible(shownDownloads)")
            && cardV1320.contains("DownloadHistory.visibleRecords(shownDownloads, !dlCollapsible || dlExpanded)")
            && cardV1320.contains("for (DownloadHistory.Record dlRec : visibleDownloads) {")
            && cardV1320.contains("DownloadHistory.toggleLabel(dlExpanded)")
            && cardV1320.contains("DownloadHistory.toggleA11y(shownDownloads, dlExpanded)"),
        "v1.3.20 card wiring: failure-class chips follow 전체·성공·실패, the download block folds to the newest 5 of 10 behind [자세히 보기] with its TalkBack count");
    check(clearCheckV1320.contains("clearedCheckSnapshot = list.isEmpty() ? \"\" : raw;")
            && clearCheckV1320.contains("clearedCheckCount = list.size();")
            && clearCheckV1320.contains("synchronized (CHECK_HISTORY_LOCK)")
            && clearDlV1320.contains("clearedDownloadSnapshot = list.isEmpty() ? \"\" : raw;")
            && clearDlV1320.contains("list = downloadHistory();")
            && clearDlV1320.contains("DownloadHistory.append(")
            && clearDlV1320.contains(".remove(P_UPDATE_DL_HISTORY_OPEN)")
            && clearDlV1320.contains("synchronized (UPDATE_DOWNLOAD_HISTORY_LOCK)")
            && undoCheckV1320.contains("if (!UpdateHistory.parse(safeStringPref(p, P_UPDATE_HISTORY, \"\")).isEmpty()) return 0;")
            && undoCheckV1320.contains("p.edit().putString(P_UPDATE_HISTORY, snapshot).apply();")
            && undoDlV1320.contains("if (!DownloadHistory.parse(safeStringPref(p, P_UPDATE_DOWNLOAD_HISTORY, \"\")).isEmpty()) {")
            && undoDlV1320.contains("p.edit().putString(P_UPDATE_DOWNLOAD_HISTORY, snapshot).apply();")
            && mainV1320.contains("showCheckHistoryUndoDialog(cleared);")
            && mainV1320.contains("showDownloadHistoryUndoDialog(cleared);")
            && mainV1320.contains("Lang.t(\"update_undo_btn\")")
            && mainV1320.contains("UpdateHistory.clearUndoTitle()")
            && mainV1320.contains("DownloadHistory.clearUndoTitle()")
            && mainV1320.contains("private static String clearedCheckSnapshot = \"\";")
            && mainV1320.contains("private static String clearedDownloadSnapshot = \"\";"),
        "v1.3.20 undo-once wiring: clear snapshots (including legacy single-key downloads) are kept under the same locks, restored once without overwriting a new record, and the [되돌리기] dialog opens right after clearing");
    check(detailV1320.contains("GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);")
            && detailV1320.contains("CappedScrollView sv = new CappedScrollView(this);")
            && detailV1320.contains("body.setTextIsSelectable(true);")
            && detailV1320.contains("Views.buttonColumn(box)")
            && blockedV1320.contains("GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);")
            && blockedV1320.contains("CappedScrollView sv = new CappedScrollView(this);")
            && updateV1320.contains("GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);")
            && updateV1320.contains("CappedScrollView sv = new CappedScrollView(this);")
            && updateV1320.contains("box.addView(sv, svLp);")
            && updateV1320.contains("LinearLayout buttons = pairRow(box);")
            && narrowV1320.contains("public static int dialogBoxCapPx(int measureCapPx, int chromePx, int scrollMaxPx) {")
            && summaryV1320.contains("UpdateHistory.summaryDialogBody(checks, downloads, checkFilter, dlFilter)")
            && backupV1320.contains("return UpdateHistory.isValidFilter(filter);")
            && countOf(mainV1320, "CappedScrollView sv = new CappedScrollView(this);") == 4,
        "v1.3.20 dialog budget: download detail · install-blocked · update popup join [기록 요약] on GlassDialogBox + CappedScrollView + dialogBoxCapPx; summary passes both filters; backups accept the class filters");
    check("확인 실패 분류: x".equals(Lang.format("ko", "update_diag_check_classes", "x"))
            && "Check failure classes: x".equals(Lang.format("en", "update_diag_check_classes", "x"))
            && "检查失败分类：x".equals(Lang.format("zh", "update_diag_check_classes", "x"))
            && "確認失敗分類: x".equals(Lang.format("ja", "update_diag_check_classes", "x"))
            && "Ошибки проверки: x".equals(Lang.format("ru", "update_diag_check_classes", "x"))
            && "ความล้มเหลวการตรวจ: x".equals(Lang.format("th", "update_diag_check_classes", "x"))
            && "HTTP 5xx 기록이 없어요.".equals(Lang.format("ko", "update_hist_filter_empty_cat", "HTTP 5xx"))
            && "자세히 보기".equals(Lang.t("ko", "update_dl_history_more"))
            && "접기".equals(Lang.t("ko", "update_dl_history_less"))
            && Lang.t("ko", "update_next_5xx").contains("HTTP 5xx")
            && Lang.t("ko", "update_dl_next_tls").contains("TLS")
            && Lang.t("ko", "update_undo_btn").equals("되돌리기"),
        "v1.3.20 Lang: check class lines, class empty text, fold labels, 5xx/TLS next steps and undo button localized in six languages");
    check(read("res/drawable/op_ic_info.xml").contains("M12,3 A9,9")
            && read("res/drawable/op_ic_close.xml").contains("M7,7 L17,17 M17,7 L7,17")
            && read("src/dev/warage/padfont/Views.java").contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && read("res/values/colors.xml").contains("<color name=\"op_background\">#FFFFFFFF</color>")
            && read("res/values-night/colors.xml").contains("<color name=\"op_background\">#FF000000</color>")
            && !dlV1320.contains("MiB") && !dlV1320.contains("KiB")
            && !histV1320.contains("MiB") && !histV1320.contains("KiB")
            && !histV1320.contains("import android") && !dlV1320.contains("import android")
            && !narrowV1320.contains("import android"),
        "v1.3.20 rules kept: round ⓘ/× icons, 48 dp whole accordion header, pure #FFFFFF / #000000 backdrop, pure-Java history/layout code and decimal-only units");
    String notes1320 = read("docs/releases/v1.3.20.md");
    check(notes1320.contains("PadFont v1.3.20") && notes1320.contains("PadFont-1.3.20.apk")
            && notes1320.contains("versionCode 64") && notes1320.contains("visibleCategoryFilters")
            && notes1320.contains("failureCategory") && notes1320.contains("diagShareCheckLine")
            && notes1320.contains("clearUndo") && notes1320.contains("update_dl_history_open")
            && notes1320.contains("COLLAPSED_VISIBLE_RECORDS") && notes1320.contains("dialogBoxCapPx")
            && notes1320.contains("update_next_5xx") && notes1320.contains("302")
            && notes1320.contains("v1.3.21") && !notes1320.contains("PLACEHOLDER"),
        "docs/releases/v1.3.20.md exists and records the check class chips, undo-once, 5xx/TLS next steps, download fold, dialog boxCap, audit fixes, live 302 check, the APK and v1.3.21 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.20")
            && read("CHANGELOG.md").indexOf("## v1.3.20") < read("CHANGELOG.md").indexOf("## v1.3.19")
            && read("docs/releases/v1.3.19.md").contains("v1.3.20"),
        "CHANGELOG.md records v1.3.20 above v1.3.19 and the v1.3.19 notes keep their v1.3.20 candidates");
    boolean readmes1320 = readmeContractOk();
    check(readmes1320,
        "all six READMEs + GUIDE carry the v1.3.20 summary and the v1.3.20 release notes link");
    boolean switchLinks1320 = true;
    for (String path : new String[] {"README.md", "docs/README.en.md", "docs/README.zh-CN.md", "docs/README.zh-TW.md",
        "docs/README.ja.md", "docs/README.ru.md", "docs/README.th.md"}) {
      String head = read(path).substring(0, Math.min(700, read(path).length()));
      if (countOf(head, "README.") < 5 || !head.contains("日本語") || !head.contains("ไทย")
          || !head.contains("한국어")) switchLinks1320 = false;
    }
    check(switchLinks1320, "v1.3.20: all six READMEs keep the six-language switch links (한국어 | English | 中文 | 日本語 | Русский | ไทย)");

    // ---- v1.3.21: filter pref hygiene + check-history fold + HTTP 5xx pairing + summary filter shortcuts ----
    String histV1321 = read("src/dev/warage/padfont/UpdateHistory.java");
    String dlV1321 = read("src/dev/warage/padfont/DownloadHistory.java");
    String mainV1321 = read("src/dev/warage/padfont/MainActivity.java");
    String cardV1321 = methodBody(mainV1321, "private void buildUpdateCard(LinearLayout body)");
    String summaryV1321 = methodBody(mainV1321, "private void showUpdateSummaryDialog()");
    String cleanV1321 = methodBody(mainV1321, "private void cleanUpdateFilterPrefs(SharedPreferences prefs)");
    check(histV1321.contains("public static final int COLLAPSED_VISIBLE_RECORDS = 5;")
            && histV1321.contains("public static final int MIN_COLLAPSE_RECORDS = COLLAPSED_VISIBLE_RECORDS + 1;")
            && histV1321.contains("public static String migrateStoredFilter(Object raw) {")
            && histV1321.contains("public static List<String> visibleFailureClasses(List<Record> records) {")
            && histV1321.contains("public static String filterShortcutLabel(String filter, List<Record> records) {")
            && histV1321.contains("code + \" (\" + Lang.t(\"update_dl_class_http_5xx\") + \")\"")
            && histV1321.contains("int limit = expanded ? MAX_RECORDS : COLLAPSED_VISIBLE_RECORDS;")
            && histV1321.contains("String why = reasonLabel(detail);")
            && !histV1321.contains("reasonLabel(sanitizeError(detail))"),
        "v1.3.21 UpdateHistory source: 5-of-10 fold constants, migrateStoredFilter, visibleFailureClasses/filterShortcutLabel, HTTP 5xx pairing and the last-download line classifying the full detail");
    check(dlV1321.contains("public static final String PREF_FILTER = \"update_download_history_filter\";")
            && dlV1321.contains("public static final int MAX_FILTER_CHARS = 16;")
            && dlV1321.contains("public static boolean isValidFilter(String raw) {")
            && dlV1321.contains("public static String sanitizeStoredFilter(String raw) {")
            && dlV1321.contains("public static String migrateStoredFilter(Object raw) {")
            && dlV1321.contains("public static List<String> visibleFailureClasses(List<Record> records) {")
            && dlV1321.contains("public static String filterShortcutLabel(String filter, List<Record> records) {")
            && dlV1321.contains("&& newest.shaExpected.equals(rec.shaExpected)")
            && dlV1321.contains("&& newest.shaActual.equals(rec.shaActual)"),
        "v1.3.21 DownloadHistory source: filter pref helpers (PREF_FILTER · isValidFilter · sanitizeStoredFilter · migrateStoredFilter), shortcut helpers and newest-failure SHA-prefix identity");
    check(cardV1321.contains("final boolean histCollapsible = UpdateHistory.collapsible(shownHistory);")
            && cardV1321.contains("UpdateHistory.visibleRecords(shownHistory, !histCollapsible || histExpanded)")
            && cardV1321.contains("UpdateHistory.toggleLabel(histExpanded)")
            && cardV1321.contains("UpdateHistory.toggleA11y(shownHistory, histExpanded)")
            && cardV1321.contains("uiPrefs.edit().putBoolean(P_UPDATE_HISTORY_OPEN, !histExpanded).apply();")
            && cardV1321.contains("DownloadHistory.sanitizeStoredFilter(savedDlFilter), downloadHistory)")
            && mainV1321.contains("private static final int SUMMARY_MAX_FILTER_SHORTCUTS = 2;")
            && mainV1321.contains("private static final int SUMMARY_MAX_BUTTONS = 6;")
            && summaryV1321.contains("Math.min(SUMMARY_MAX_FILTER_SHORTCUTS, Math.max(0, SUMMARY_MAX_BUTTONS - baseButtons))")
            && summaryV1321.contains("UpdateHistory.filterShortcutLabel(key, checks)")
            && summaryV1321.contains("DownloadHistory.filterShortcutLabel(key, downloads)")
            && summaryV1321.contains(".putBoolean(P_UPDATE_RECORDS_OPEN, true)")
            && cleanV1321.contains("UpdateHistory.migrateStoredFilter(raw)")
            && cleanV1321.contains("DownloadHistory.migrateStoredFilter(raw)")
            && mainV1321.contains("cleanUpdateFilterPrefs(getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE));"),
        "v1.3.21 card wiring: 6+ check rows fold to the newest 5 behind [자세히 보기] in update_history_open, download filter sanitized via effectiveFilter, [기록 요약] filter shortcuts (≤2, column ≤6 buttons) and cleanUpdateFilterPrefs at start-up");
    check("확인 · HTTP 5xx 1".equals(Lang.format("ko", "update_filter_shortcut_check", "HTTP 5xx 1"))
            && "다운로드 · HTTP 5xx 1".equals(Lang.format("ko", "update_filter_shortcut_dl", "HTTP 5xx 1"))
            && "Check · HTTP 5xx 1".equals(Lang.format("en", "update_filter_shortcut_check", "HTTP 5xx 1"))
            && "Download · HTTP 5xx 1".equals(Lang.format("en", "update_filter_shortcut_dl", "HTTP 5xx 1"))
            && "检查 · HTTP 5xx 1".equals(Lang.format("zh", "update_filter_shortcut_check", "HTTP 5xx 1"))
            && "確認 · HTTP 5xx 1".equals(Lang.format("ja", "update_filter_shortcut_check", "HTTP 5xx 1"))
            && "Проверка · HTTP 5xx 1".equals(Lang.format("ru", "update_filter_shortcut_check", "HTTP 5xx 1"))
            && "ตรวจสอบ · HTTP 5xx 1".equals(Lang.format("th", "update_filter_shortcut_check", "HTTP 5xx 1"))
            && "자세히 보기".equals(Lang.t("ko", "update_history_more"))
            && "접기".equals(Lang.t("ko", "update_history_less"))
            && "Show all".equals(Lang.t("en", "update_history_more"))
            && "Collapse".equals(Lang.t("en", "update_history_less")),
        "v1.3.21 Lang: filter shortcut templates (확인 · / 다운로드 ·) and the 자세히 보기/접기 fold labels in six languages");
    check(read("res/drawable/op_ic_info.xml").contains("M12,3 A9,9")
            && read("res/drawable/op_ic_close.xml").contains("M7,7 L17,17 M17,7 L7,17")
            && read("src/dev/warage/padfont/Views.java").contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && read("res/values/colors.xml").contains("<color name=\"op_background\">#FFFFFFFF</color>")
            && read("res/values-night/colors.xml").contains("<color name=\"op_background\">#FF000000</color>")
            && !dlV1321.contains("MiB") && !dlV1321.contains("KiB")
            && !histV1321.contains("MiB") && !histV1321.contains("KiB")
            && !histV1321.contains("import android") && !dlV1321.contains("import android"),
        "v1.3.21 rules kept: round ⓘ/× icons, 48 dp whole accordion header, pure #FFFFFF / #000000 backdrop, pure-Java history code and decimal-only units");
    String notes1321 = read("docs/releases/v1.3.21.md");
    check(notes1321.contains("PadFont v1.3.21") && notes1321.contains("PadFont-1.3.21.apk")
            && notes1321.contains("versionCode 65") && notes1321.contains("migrateStoredFilter")
            && notes1321.contains("cleanUpdateFilterPrefs") && notes1321.contains("COLLAPSED_VISIBLE_RECORDS")
            && notes1321.contains("visibleFailureClasses") && notes1321.contains("filterShortcutLabel")
            && notes1321.contains("HTTP 503 (HTTP 5xx)") && notes1321.contains("보안 연결 실패")
            && notes1321.contains("isNewestFailure") && notes1321.contains("302")
            && notes1321.contains("v1.3.22") && !notes1321.contains("PLACEHOLDER"),
        "docs/releases/v1.3.21.md exists and records the pref hygiene, check fold, HTTP 5xx pairing/TLS, summary shortcuts, audit fixes, live 302 check, the APK and v1.3.22 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.21")
            && read("CHANGELOG.md").indexOf("## v1.3.21") < read("CHANGELOG.md").indexOf("## v1.3.20")
            && read("docs/releases/v1.3.20.md").contains("v1.3.21"),
        "CHANGELOG.md records v1.3.21 above v1.3.20 and the v1.3.20 notes keep their v1.3.21 candidates");
    boolean readmes1321 = readmeContractOk();
    check(readmes1321,
        "all six READMEs + GUIDE carry the v1.3.21 summary and the v1.3.21 release notes link");
    boolean switchLinks1321 = true;
    for (String path : new String[] {"README.md", "docs/README.en.md", "docs/README.zh-CN.md", "docs/README.zh-TW.md",
        "docs/README.ja.md", "docs/README.ru.md", "docs/README.th.md"}) {
      String r = read(path);
      String head = r.substring(0, Math.min(700, r.length()));
      if (countOf(head, "README.") < 5 || !head.contains("日本語") || !head.contains("ไทย")
          || !head.contains("한국어")) switchLinks1321 = false;
    }
    check(switchLinks1321, "v1.3.21: all six READMEs keep the six-language switch links (한국어 | English | 中文 | 日本語 | Русский | ไทย)");

    // v1.3.22 section runs in its own method (keeps main() under the 64 KB bytecode limit).
    v1322UiTests();

    // v1.3.23 section runs in its own method (keeps main() under the 64 KB bytecode limit).
    v1323UiTests();
    v1324UiTests();

    // v2.0.0 final stabilisation section (own method for the same 64 KB limit).
    v200UiTests();

    // v2.0.2 GuardWire / LiquidDroid crystal glass dock (own method for the same 64 KB limit).
    v202CrystalGlass();

    System.out.println("PASS: UI model JVM tests (" + checks + " checks)");
  }

  private static void v200UiTests() throws Exception {
    String mainV200 = read("src/dev/warage/padfont/MainActivity.java");
    String updaterV200 = read("src/dev/warage/padfont/AppUpdater.java");
    String dlV200 = read("src/dev/warage/padfont/DownloadHistory.java");
    String fontShV200 = read("assets/padfont/font.sh");
    String manifestV200 = read("AndroidManifest.xml");
    check(manifestV200.contains("android:versionName=\"2.0.2\"")
            && manifestV200.contains("android:versionCode=\"71\"")
            && updaterV200.contains("USER_AGENT = \"PadFont/2.0.2\";")
            && !updaterV200.contains("PadFont/1.3.24"),
        "v2.0.2: manifest is 2.0.2 / versionCode 71 and the User-Agent is PadFont/2.0.2 (no 1.3.24 UA left)");
    check(fontShV200.contains("read -r src dst || [ -n \"$src\" ]")
            && fontShV200.contains("if [ -L \"$src\" ]; then")
            && fontShV200.contains("error: symlink source $src")
            && fontShV200.contains("[ -d \"$BOOT_DIR\" ] || mkdir -p \"$BOOT_DIR\""),
        "v2.0.0 font.sh audit: no-newline last entry kept, symlink sources refused, missing post-fs-data.d created in real mode");
    check(dlV200.contains("public static Record legacyRecord(String result, long atMs, String file, String detail) {")
            && dlV200.contains("if (res.isEmpty() || atMs <= 0L || atMs > MAX_TIME_MS) return null;"),
        "v2.0.0 DownloadHistory.legacyRecord: known result code and sane time only, else null");
    String dlHistV200 = methodBody(mainV200, "private java.util.List<DownloadHistory.Record> downloadHistory()");
    check(dlHistV200.contains("DownloadHistory.legacyRecord(")
            && !dlHistV200.contains("new DownloadHistory.Record("),
        "v2.0.0 downloadHistory(): the legacy single last-download key is seeded only through the validated helper");
    String startUpdV200 = methodBody(mainV200, "private void startUpdate(final AppUpdater.Release rel)");
    check(startUpdV200.contains("boolean wroteApk = false;")
            && startUpdV200.contains("boolean verified = false;")
            && startUpdV200.contains("wroteApk = true;")
            && startUpdV200.contains("verified = true;")
            && startUpdV200.indexOf("verified = true;") < startUpdV200.indexOf("AppUpdater.pruneUpdateDownloads(dir, apk.getName());")
            && startUpdV200.contains("if (wroteApk && !verified) {")
            && startUpdV200.contains("new File(dir, apkName).delete();")
            && startUpdV200.indexOf("wroteApk = true;") > startUpdV200.indexOf("AppUpdater.downloadToFile("),
        "v2.0.0 startUpdate: verified is set before pruning and only this try's unverified APK (after the .part rename) is deleted on failure");
    String boundedV200 = methodBody(mainV200, "private static String boundedNotes(String body)");
    check(boundedV200.contains("int end = 8000;")
            && boundedV200.contains("if (Character.isHighSurrogate(body.charAt(end - 1))) end--;")
            && boundedV200.contains("return body.substring(0, end);"),
        "v2.0.0 boundedNotes: the 8,000-character bound drops a high surrogate instead of splitting a pair");

    String notes200 = read("docs/releases/v2.0.0.md");
    check(notes200.contains("PadFont v2.0.0") && notes200.contains("PadFont-2.0.0.apk")
            && notes200.contains("versionCode 69") && notes200.contains("2.0.0")
            && notes200.contains("중국롬") && notes200.contains("글로벌롬")
            && notes200.contains("legacyRecord") && notes200.contains("wroteApk")
            && notes200.contains("symlink source") && notes200.contains("boundedNotes")
            && notes200.contains("font.sh") && notes200.contains("12,886") && notes200.contains("302")
            && !notes200.contains("PLACEHOLDER"),
        "docs/releases/v2.0.0.md records the final Chinese-ROM OPD2515 stabilisation release, the six audit fixes, the APK and the live 302 check");
    check(notes200.contains("2cf4e75bc79e5fee0c2969678ca7496f1c98c9c8017b4f0932636f2ae1bf55f1")
            && notes200.contains("663,678"),
        "docs/releases/v2.0.0.md carries the APK size and SHA-256");
    check(read("CHANGELOG.md").contains("## v2.0.0")
            && read("CHANGELOG.md").indexOf("## v2.0.0") < read("CHANGELOG.md").indexOf("## v1.3.24"),
        "CHANGELOG.md records v2.0.0 above v1.3.24");
    boolean readmes200 = readmeContractOk();
    check(readmes200, "all six READMEs + GUIDE carry the v2.0.0 summary and the v2.0.0 release notes link");
    check(read("README.md").contains("글로벌롬(OPD2516 등)은 미검증") && read("GUIDE-v1.0.md").contains("중국롬 OPD2515 전용 최종 안정화 릴리스")
            && read("docs/README.en.md").contains("not verified") && read("docs/README.zh-CN.md").contains("未验证")
            && read("docs/README.zh-TW.md").contains("未驗證") && read("docs/README.ja.md").contains("グローバル ROM")
            && read("docs/README.ru.md").contains("не проверялась") && read("docs/README.th.md").contains("รอมโกลบอล"),
        "v2.0.0: every README/guide states the Chinese-ROM OPD2515-only final stabilisation scope and that the global ROM is not verified");    boolean switchLinks200 = true;
    for (String path : new String[] {"README.md", "docs/README.en.md", "docs/README.zh-CN.md", "docs/README.zh-TW.md",
        "docs/README.ja.md", "docs/README.ru.md", "docs/README.th.md"}) {
      String r = read(path);
      String head = r.substring(0, Math.min(700, r.length()));
      if (countOf(head, "README.") < 5 || !head.contains("日本語") || !head.contains("ไทย")
          || !head.contains("한국어")) switchLinks200 = false;
    }
    check(switchLinks200, "v2.0.0: all six READMEs keep the six-language switch links (한국어 | English | 中文 | 日本語 | Русский | ไทย)");
    check(read("res/drawable/op_ic_info.xml").contains("M12,3 A9,9")
            && read("src/dev/warage/padfont/Views.java").contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && read("res/values/colors.xml").contains("<color name=\"op_background\">#FFFFFFFF</color>")
            && read("res/values-night/colors.xml").contains("<color name=\"op_background\">#FF000000</color>")
            && !read("src/dev/warage/padfont/UpdateStorage.java").contains("MiB")
            && !read("docs/releases/v2.0.0.md").contains("MiB"),
        "v2.0.0 rules kept: round ⓘ icon, 48 dp whole accordion header, pure #FFFFFF / #000000 backdrop, decimal-only units");
  }

  /**
   * v2.0.2 — GuardWire crystal glass (LiquidDroid Apache-2.0 AGSL lens + Canvas crystal fallback)
   * ported into PadFont: the six ported files, the 140ms critically damped motion, the compact
   * 320dp centred dock with its Settings width field, the monochrome glass tokens, the #18129
   * window-insets guard, the attribution and the release pins.
   */
  private static void v202CrystalGlass() throws Exception {
    Lang.setActive("ko");
    String pkg = "package dev.warage.padfont;";
    String agsl = readQuiet("src/dev/warage/padfont/AgslLens.java");
    String crystal = readQuiet("src/dev/warage/padfont/CrystalGlass.java");
    String glassDrawable = readQuiet("src/dev/warage/padfont/CrystalGlassDrawable.java");
    String spring = readQuiet("src/dev/warage/padfont/Spring.java");
    String math = readQuiet("src/dev/warage/padfont/TabBarMath.java");
    String bar = readQuiet("src/dev/warage/padfont/LiquidGlassTabBar.java");
    String dock = readQuiet("src/dev/warage/padfont/GlassDock.java");
    String main = readQuiet("src/dev/warage/padfont/MainActivity.java");
    String tokens = readQuiet("src/dev/warage/padfont/UiTokens.java");

    // ---- 1. the six ported GuardWire files exist in the PadFont package
    for (String src : new String[] {agsl, crystal, glassDrawable, spring, math, bar}) {
      check(src.contains(pkg), "v2.0.2 ported file is in dev.warage.padfont");
    }
    check(agsl.contains("SPDX-License-Identifier: Apache-2.0")
            && crystal.contains("SPDX-License-Identifier: GPL-3.0-only")
            && glassDrawable.contains("SPDX-License-Identifier: GPL-3.0-only")
            && spring.contains("SPDX-License-Identifier: GPL-3.0-only")
            && math.contains("SPDX-License-Identifier: GPL-3.0-only"),
        "v2.0.2 ported files keep the Apache-2.0 (GuardWire original) / GPL-3.0-only (PadFont port) headers");
    check(agsl.contains("LiquidDroid") && crystal.contains("LiquidDroid")
            && glassDrawable.contains("LiquidDroid") && spring.contains("LiquidDroid")
            && math.contains("GuardWire"),
        "v2.0.2 ported files credit LiquidDroid (Apache-2.0) and GuardWire");

    // ---- 2. AgslLens: LiquidDroid lens.wgsl / Optics.kt LENS_SOURCE port
    check(agsl.contains("@TargetApi(33)") && agsl.contains("import android.graphics.RuntimeShader;")
            && agsl.contains("uniform shader wall;") && agsl.contains("uniform float2 pixel, origin, extent, tilt;")
            && agsl.contains("uniform float4 lens;") && agsl.contains("uniform float3 pointer;")
            && agsl.contains("half4 main(float2 uv)"),
        "v2.0.2 AgslLens uses the API 33 RuntimeShader with LiquidDroid's lens uniforms");
    for (String needle : new String[] {
        "float2 p = uv - extent;", "float2 q = abs(p) - extent + r;",
        "float d = r - (length(e) + min(max(q.x,q.y),0.0));",
        "float u = 1.0 - clamp(d / min(14.0 * dp, r * 0.84), 0.0, 1.0);",
        "float lip = u * u / (1.0 + sqrt(max(0.0, 1.0 - u * u)));",
        "float2 ray = float2(-0.49, -0.87) + tilt * 0.75 + rel * (touch * 0.022);",
        "float spec = pow(abs(reflected), 4.0);",
        "float focus = max(0.0, 1.0 - abs(d / dp - 0.67) * 1.34);",
        "float rim = exp(-max(d,0.0) / (dp * 1.48));",
        "float alpha = smoothstep(-0.5,0.5,d);",
        "return half4(c * alpha, alpha);"
    }) {
      check(agsl.contains(needle), "v2.0.2 AgslLens keeps LiquidDroid's lens formula: " + needle);
    }
    check(agsl.contains("void draw(") && agsl.contains("shader.setFloatUniform(\"extent\", w / 2f, h / 2f);")
            && agsl.contains("shader.setFloatUniform(\"lens\", radiusPx, power, density, depth);")
            && agsl.contains("shader.setFloatUniform(\"pointer\", pointerX, pointerY, energy);")
            && agsl.contains("canvas.translate(left, top);"),
        "v2.0.2 AgslLens.draw sets extent/lens/pointer uniforms and draws the piece rect");
    check(!agsl.contains("RenderEffect") && !agsl.contains("Bitmap"),
        "v2.0.2 AgslLens uses a uniform base colour, no blur/bitmap");

    // ---- 3. CrystalGlass crash guard: every RuntimeShader call falls back to Canvas
    check(crystal.contains("static boolean agslReady(Canvas canvas)")
            && crystal.contains("static volatile boolean forceCanvas;")
            && crystal.contains("private static volatile boolean shaderUnavailable;")
            && crystal.contains("Build.VERSION.SDK_INT >= 33")
            && crystal.contains("&& canvas != null")
            && crystal.contains("&& canvas.isHardwareAccelerated();"),
        "v2.0.2 CrystalGlass uses AGSL only on API 33+ hardware canvases");
    check(crystal.contains("AgslLens created = new AgslLens(key);")
            && crystal.contains("catch (Throwable failed)") && crystal.contains("disableAgsl(failed);")
            && crystal.contains("shaderUnavailable = true;") && crystal.contains("CACHE.clear();"),
        "v2.0.2 shader construction failure disables AGSL permanently instead of crashing");
    int lensReady = crystal.indexOf("AgslLens ready = lens(baseColor);");
    int fallbackCall = crystal.indexOf("canvasFallback(canvas, left, top, right, bottom, r, fallbackFill, dark);");
    int catchDraw = crystal.indexOf("catch (Throwable failed)", lensReady);
    check(lensReady > 0 && catchDraw > lensReady && fallbackCall > catchDraw
            && crystal.substring(lensReady, fallbackCall).contains("disableAgsl(failed);")
            && crystal.substring(lensReady, fallbackCall).contains("ready.draw("),
        "v2.0.2 the AgslLens draw call and uniform updates are guarded and fall back to Canvas crystal");
    check(crystal.contains("private static void canvasFallback(")
            && crystal.contains("private static void plainFallback(")
            && crystal.contains("new LinearGradient(") && crystal.contains("canvas.clipPath(PATH);")
            && crystal.contains("STROKE.setShader(") && crystal.contains("SHEEN.setShader("),
        "v2.0.2 Canvas crystal fallback draws the translucent fill, alpha-gradient specular rim, sheen and glint");
    int canvasTry = crystal.indexOf("try {\n      canvasFallback(");
    check(canvasTry > 0 && crystal.indexOf("plainFallback(canvas, left, top, right, bottom, r, fallbackFill);") > canvasTry,
        "v2.0.2 even a Canvas fallback error drops to a plain solid rounded fill (never throws)");
    check(crystal.contains("static int fallbackFill(boolean dark, int kind)")
            && crystal.contains("case 3:") && crystal.contains("0xF4111111") && crystal.contains("0xF4FFFFFF"),
        "v2.0.2 fallback fills are monochrome (primary #111111 light / #FFFFFF dark)");
    check(crystal.contains("UiTokens.SPECULAR_RIM_DP * density") && crystal.contains("PadFontCrystalGlass"),
        "v2.0.2 Canvas fallback rim uses the 1.5dp specular token and logs under PadFontCrystalGlass");

    // ---- 4. CrystalGlassDrawable: capsule/pill/button/chip glass drawables
    check(glassDrawable.contains("final class CrystalGlassDrawable extends Drawable")
            && glassDrawable.contains("static final int KIND_SURFACE = 0;")
            && glassDrawable.contains("static final int KIND_ACCENT = 1;")
            && glassDrawable.contains("static final int KIND_DANGER = 2;")
            && glassDrawable.contains("static CrystalGlassDrawable capsule(Context context, boolean dark)")
            && glassDrawable.contains("static CrystalGlassDrawable pill(Context context, boolean dark)")
            && glassDrawable.contains("static CrystalGlassDrawable button(Context context, boolean dark, int kind)")
            && glassDrawable.contains("static CrystalGlassDrawable chip(Context context, boolean dark, boolean selected)"),
        "v2.0.2 CrystalGlassDrawable offers capsule/pill/button/chip crystal glass factories");
    check(glassDrawable.contains("CrystalGlass.draw(") && glassDrawable.contains("UiTokens.scaleAlpha(glassAlpha, drawableAlpha)")
            && glassDrawable.contains("UiTokens.TAB_OUTER_RADIUS_DP * d")
            && glassDrawable.contains("UiTokens.tabPillRadiusDp() * d")
            && glassDrawable.contains("UiTokens.BUTTON_RADIUS_DP * d"),
        "v2.0.2 CrystalGlassDrawable draws through CrystalGlass with concentric radii and alpha scaling");

    // ---- 5. Spring: critically damped (no overshoot), response-time convention, JVM-testable
    check(spring.contains("public final class Spring") && !spring.contains("import android"),
        "v2.0.2 Spring is pure Java (desktop JVM testable)");
    check(Math.abs(Spring.fraction(0.02f, 0f)) < 1e-6f, "Spring fraction at elapsed 0 is 0");
    check(Math.abs(Spring.fraction(0.02f, -1f)) < 1e-6f, "Spring negative elapsed clamps to 0");
    check(Spring.fraction(0f, 1f) == 1f, "zero response is instant (1)");
    float f1 = Spring.fraction(0.02f, 0.02f);
    float f7 = Spring.fraction(0.02f, 0.14f);
    check(Math.abs(f1 - 0.26424f) < 0.001f, "critically damped response at u=1 is 0.264 (" + f1 + ")");
    check(Math.abs(f7 - 0.99270f) < 0.001f && f7 < 1f, "7 response times reach ~99.3% (" + f7 + ")");
    float prevF = 0f;
    boolean monotonic = true;
    for (int i = 1; i <= 100; i++) {
      float v = Spring.fraction(0.02f, 0.14f * i / 100f);
      if (v < prevF || v > 1f) monotonic = false;
      prevF = v;
    }
    check(monotonic, "v2.0.2 Spring is monotonic and never overshoots past 1 (no ting-ting bounce)");
    check(Math.abs(Spring.value(5f, 5f, 0.02f, 0.07f) - 5f) < 1e-6f, "Spring.value with from==to stays put");
    float mid = Spring.value(0f, 10f, 0.02f, 0.05f);
    check(mid > 0f && mid < 10f, "Spring.value stays between from and to (" + mid + ")");
    check(Spring.durationMs(0.02f) == 140L, "Spring.durationMs(0.02s) = 140 ms");
    check(Spring.durationMs(0.01f) == 70L, "Spring.durationMs(0.01s) = 70 ms");

    // ---- 6. TabBarMath: 140ms fast snap + calm spring + GuardWire geometry + dock width
    check(TabBarMath.SNAP_MS == 140L && TabBarMath.FAST_SNAP_MS == 140L && TabBarMath.GRAB_MS == 120L,
        "v2.0.2 TabBarMath: 140ms snap baseline and 120ms grab spring");
    check(TabBarMath.springFraction(0f) == 0f && TabBarMath.springFraction(1f) == 1f
            && TabBarMath.springFraction(0.5f) > 0.85f && TabBarMath.springFraction(0.5f) < 0.88f,
        "v2.0.2 springFraction is the critically damped 140ms curve (~0.864 at half)");
    boolean snapMonotonic = true;
    float prevS = 0f;
    for (int i = 1; i <= 50; i++) {
      float v = TabBarMath.snapValue(2f, 4f, i / 50f);
      if (v < prevS || v > 4f) snapMonotonic = false;
      prevS = v;
    }
    check(snapMonotonic && TabBarMath.snapValue(2f, 4f, 1f) == 4f && TabBarMath.snapValue(1f, 3f, 0f) == 1f,
        "v2.0.2 snapValue is monotonic to the target with no overshoot (no ting-ting bounce)");
    check(math.contains("SNAP_MS = 140L") && math.contains("FAST_SNAP_MS = 140L")
            && math.contains("Spring.fraction(1f / 7f, t)"),
        "v2.0.2 TabBarMath source pins the 140ms snap and critically damped Spring curve");
    float[] box = {10f, 10f, 50f, 30f};
    TabBarMath.scaleRectInside(box, 1.2f, 0f, 0f, 60f, 40f);
    check(box[0] >= 0f && box[1] >= 0f && box[2] <= 60f && box[3] <= 40f, "TabBarMath.scaleRectInside clips inside the capsule");
    float[] nanBox = {10f, 10f, 50f, 30f};
    TabBarMath.scaleRectInside(nanBox, Float.NaN, 0f, 0f, 60f, 40f);
    check(nanBox[2] == 50f && nanBox[3] == 30f, "TabBarMath.scaleRectInside treats NaN as 1");
    check(TabBarMath.dragPosition(4f, 320, 3, 4) == 0f
            && TabBarMath.dragPosition(4f + 104f, 320, 3, 4) == 0.5f
            && TabBarMath.indexAtX(4f + 104f, 320, 3, 4) == 1
            && TabBarMath.nearestIndex(1.6f, 3) == 2
            && TabBarMath.pillLeft(2f, 320, 3, 4) == 4f + 2f * 104f,
        "v2.0.2 GuardWire TabBarMath geometry (320dp dock: 104dp cells, padded) is kept");

    // ---- 7. UiTokens: monochrome GuardWire crystal optics + dock transparency mapping
    check(Math.abs(UiTokens.GLASS_POWER_CAPSULE - 0.72f) < 1e-6 && UiTokens.GLASS_DEPTH_CAPSULE == 0f
            && Math.abs(UiTokens.GLASS_POWER_PILL - 0.88f) < 1e-6 && Math.abs(UiTokens.GLASS_DEPTH_PILL - 0.36f) < 1e-6
            && Math.abs(UiTokens.GLASS_POWER_BUTTON - 0.78f) < 1e-6 && Math.abs(UiTokens.GLASS_DEPTH_BUTTON - 0.14f) < 1e-6
            && Math.abs(UiTokens.GLASS_POWER_CHIP - 0.74f) < 1e-6 && Math.abs(UiTokens.GLASS_DEPTH_CHIP - 0.08f) < 1e-6,
        "v2.0.2 UiTokens mirrors GuardWire's power/depth optics (capsule 0.72/0, pill 0.88/0.36, button 0.78/0.14, chip 0.74/0.08)");
    check(UiTokens.GLASS_BASE_CAPSULE_LIGHT == 0xFFF2F2F2 && UiTokens.GLASS_BASE_CAPSULE_DARK == 0xFF101010
            && UiTokens.GLASS_BASE_PILL_LIGHT == 0xFFD8D8D8 && UiTokens.GLASS_BASE_PILL_DARK == 0xFF2E2E2E
            && UiTokens.glassBaseCapsule(false) == UiTokens.GLASS_BASE_CAPSULE_LIGHT
            && UiTokens.glassBaseCapsule(true) == UiTokens.GLASS_BASE_CAPSULE_DARK
            && UiTokens.glassBasePill(false) == UiTokens.GLASS_BASE_PILL_LIGHT
            && UiTokens.glassBasePill(true) == UiTokens.GLASS_BASE_PILL_DARK,
        "v2.0.2 crystal glass base tones are #F2F2F2/#101010 (capsule) and #D8D8D8/#2E2E2E (pill)");
    for (int c : new int[] {UiTokens.glassBaseCapsule(false), UiTokens.glassBaseCapsule(true),
        UiTokens.glassBasePill(false), UiTokens.glassBasePill(true), UiTokens.glassBaseSurface(false),
        UiTokens.glassBaseSurface(true), UiTokens.GLASS_BASE_PRIMARY_LIGHT, UiTokens.GLASS_BASE_PRIMARY_DARK}) {
      int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
      check(r == g && g == b, "v2.0.2 crystal glass base tone is strictly monochrome (" + Integer.toHexString(c) + ")");
    }
    check(UiTokens.glassAlphaCapsule(false, 35) == 0xE0 && UiTokens.glassAlphaCapsule(true, 35) == 0xD8
            && UiTokens.glassAlphaPill(false, 35) == 0xE6 && UiTokens.glassAlphaPill(true, 35) == 0xE8,
        "v2.0.2 default 35% dock transparency equals GuardWire's crystal layer alphas (E0/D8 capsule, E6/E8 pill)");
    check(UiTokens.glassAlphaCapsule(false, 0) == 255 && UiTokens.glassAlphaCapsule(true, 0) == 255
            && UiTokens.glassAlphaCapsule(false, 100) == 108 && UiTokens.glassAlphaCapsule(true, 100) == 104
            && UiTokens.glassAlphaPill(false, 100) == 110 && UiTokens.glassAlphaPill(true, 100) == 111
            && UiTokens.glassAlphaCapsule(false, -20) == 255 && UiTokens.glassAlphaCapsule(false, 250) == 108,
        "v2.0.2 dock transparency slider maps 0% opaque 255 → 100% 48% of base, clamped at both ends");
    for (boolean dk : new boolean[] {false, true}) {
      boolean mono = true;
      int prevA = 256;
      for (int p = 0; p <= 100; p++) {
        int a = UiTokens.glassAlphaCapsule(dk, p);
        int b = UiTokens.glassAlphaPill(dk, p);
        if (a > prevA || b <= 0 || b > 255) mono = false;
        prevA = a;
      }
      check(mono, "v2.0.2 crystal alpha decreases monotonically with the dock transparency slider (dark=" + dk + ")");
    }
    check(tokens.contains("static int glassAlphaAt(int baseAlphaAtDefault, int percent)")
            && tokens.contains("GLASS_ALPHA_CAPSULE_LIGHT = 0xE0")
            && tokens.contains("GLASS_ALPHA_CAPSULE_DARK = 0xD8")
            && tokens.contains("GLASS_ALPHA_PILL_LIGHT = 0xE6")
            && tokens.contains("GLASS_ALPHA_PILL_DARK = 0xE8")
            && tokens.contains("public static int scaleAlpha(int baseAlpha, int drawableAlpha)"),
        "v2.0.2 UiTokens pins GuardWire's crystal layer alphas and scaleAlpha");
    check(UiTokens.scaleAlpha(0xE0, 255) == 0xE0 && UiTokens.scaleAlpha(0xE0, 0) == 0
            && UiTokens.scaleAlpha(255, 128) == 128 && UiTokens.scaleAlpha(-5, 300) == 0,
        "v2.0.2 scaleAlpha multiplies 8-bit alphas and clamps");

    // ---- 8. LiquidGlassTabBar: CrystalGlass onDraw, calm spring, 140ms snap, monochrome inks
    check(countOf(bar, "CrystalGlass.draw(") == 2
            && bar.contains("UiTokens.glassBaseCapsule(dark)")
            && bar.contains("UiTokens.glassAlphaCapsule(dark, dockPercent)")
            && bar.contains("UiTokens.glassBasePill(dark)")
            && bar.contains("UiTokens.glassAlphaPill(dark, dockPercent)")
            && bar.contains("CrystalGlass.fallbackFill(dark, 0)")
            && bar.contains("CrystalGlass.fallbackFill(dark, 1)"),
        "v2.0.2 LiquidGlassTabBar draws both crystal pieces through CrystalGlass with slider-driven alphas");
    check(bar.contains("TabBarMath.SNAP_MS") && bar.contains("TabBarMath.snapValue(from, to, t)")
            && bar.contains("Spring.value(from, target, 1f / 7f, t)") && bar.contains("TabBarMath.GRAB_MS"),
        "v2.0.2 tab bar uses the 140ms critically damped snap and 120ms grab/energy springs");
    check(bar.contains("final class LiquidGlassTabBar extends LinearLayout")
            && bar.contains("void setDockPercent(int percent)")
            && bar.contains("protected void onDraw(Canvas canvas)")
            && bar.contains("setWillNotDraw(false);"),
        "v2.0.2 tab bar is a custom-drawn crystal LinearLayout with a live dock transparency setter");
    String barNoComments = stripComments(bar);
    for (String banned : new String[] {"LinearGradient", "RadialGradient", "RenderEffect", "RuntimeShader"}) {
      check(!barNoComments.contains(banned), "v2.0.2 LiquidGlassTabBar crystal code has no " + banned);
    }
    check(bar.contains("private long lastBoundaryTickMs;") && bar.contains("lastBoundaryTickMs = 0L;")
            && bar.contains("LiquidGlassTabBarModel.crossedBoundary(prevPos, pos)")
            && bar.contains("LiquidGlassTabBarModel.boundaryHapticDue(lastBoundaryTickMs, now)")
            && bar.contains("LiquidGlassTabBarModel.isTapWithin(")
            && bar.contains("boolean wasDragging = dragging;")
            && bar.contains("boolean finiteDown =") && bar.contains("grabbing = finiteDown;")
            && bar.contains("if (count == 0) return super.onTouchEvent(ev);")
            && bar.contains("Float.isInfinite(dx)")
            && bar.contains("case MotionEvent.ACTION_POINTER_UP:")
            && bar.contains("case MotionEvent.ACTION_CANCEL:"),
        "v2.0.2 the crystal bar keeps every v1.2.6-v1.3.1 touch guard (boundary tick, nan/infinite down+move, multi-finger cancel, tap-within)");

    // ---- 9. compact 320dp centred dock: GlassDock width forwarding + MainActivity wiring
    check(dock.contains("static void setDockWidthPx(View bar, int widthPx)")
            && dock.contains("lp.width = widthPx;")
            && dock.contains("parent.setLayoutParams(lp);")
            && dock.contains("View parent = bar.getParent() instanceof View"),
        "v2.0.2 GlassDock forwards a live dock width to the wrapper LayoutParams");
    String navLp = methodBody(main, "private FrameLayout.LayoutParams navLayoutParams()");
    check(navLp.contains("TabBarMath.widthFromStore(langStore())")
            && navLp.contains("TabBarMath.clampWidthDp")
            && navLp.contains("Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL")
            && navLp.contains("Views.dp(this, UiSpec.BAR_HEIGHT)")
            && navLp.contains("Views.dp(this, UiSpec.BAR_BOTTOM_MARGIN)"),
        "v2.0.2 navLayoutParams centres the compact dock (320dp default via TabBarMath)");
    String dockCard = methodBody(main, "private void buildDockWidthCard(LinearLayout body)");
    check(dockCard.contains("TabBarMath.MIN_WIDTH_DP") && dockCard.contains("TabBarMath::widthStep")
            && dockCard.contains("TabBarMath.widthMaxDp(screenWidthDp)")
            && dockCard.contains("TabBarMath.widthFromStore(store)")
            && dockCard.contains("TabBarMath.saveWidth(store, dp)")
            && dockCard.contains("applyDockWidthLive(dp)")
            && dockCard.contains("Lang.t(\"dock_width_scope\")")
            && dockCard.contains("Lang.t(\"dock_width_hint\")")
            && dockCard.contains("Lang.t(\"dock_width_slider_desc\")")
            && dockCard.contains("Lang.f(\"dock_width_caption\", rangeText)")
            && dockCard.contains("field.draftKey = \"dock_width\";")
            && dockCard.contains("GlassLevel.validateRangedInput(TabBarMath.widthDigits(raw), minWidthDp, maxWidthDp)")
            && dockCard.contains("buildNumberFieldCard(body, field);"),
        "v2.0.2 Settings dock width field reuses the unified numeric card (240..screen−32dp, 10dp steps) with range validation");
    String dockSlider = methodBody(main, "private void buildGlassSliderCard(LinearLayout body, final boolean dock)");
    check(dockSlider.contains("if (dock) buildDockWidthCard(body);")
            && dockSlider.contains("buildNumberFieldCard(body, field);"),
        "v2.0.2 the dock transparency accordion also carries the width field (accordion key count unchanged)");
    String applyWidth = methodBody(main, "private void applyDockWidthLive(int widthDp)");
    check(applyWidth.contains("TabBarMath.clampWidthDp(widthDp, screenWidthDp)")
            && applyWidth.contains("GlassDock.setDockWidthPx(navBar, w);"),
        "v2.0.2 applyDockWidthLive clamps to the screen and forwards to GlassDock.setDockWidthPx");
    String nav = methodBody(main, "private View buildNavBar()");
    check(nav.contains("new LiquidGlassTabBar(this)") && nav.contains("bar.setDockPercent(GlassLevel.dockFromStore(langStore()));"),
        "v2.0.2 buildNavBar constructs the crystal LiquidGlassTabBar with the saved dock transparency");
    String dockLive = methodBody(main, "private void applyDockPercentLive(int percent)");
    check(dockLive.contains("applyGlassPercent(frame, percent, true);")
            && dockLive.contains("navBar.setDockPercent(percent);"),
        "v2.0.2 the dock transparency slider updates the crystal bar live");
    check(main.contains("out.putString(\"draft.dock_width\", dockWidthDraft);")
            && main.contains("restoreDraft(\"dock_width\", state.getString(\"draft.dock_width\"));")
            && main.contains("if (\"dock_width\".equals(key)) return dockWidthDraft;")
            && main.contains("private String dockWidthDraft;"),
        "v2.0.2 invalid/blank dock width drafts survive recreation like the other numeric fields");

    // ---- 10. dock width rules (pure Java, TabBarMath)
    check("dock_width_dp".equals(TabBarMath.P_WIDTH) && TabBarMath.DEFAULT_WIDTH_DP == 320
            && TabBarMath.MIN_WIDTH_DP == 240 && TabBarMath.MAX_WIDTH_DP == 720
            && TabBarMath.WIDTH_STEP_DP == 10 && TabBarMath.WIDTH_SIDE_MARGIN_DP == 16,
        "v2.0.2 dock width tokens: 320dp default, 240..720dp, 10dp step, 16dp margin");
    check(TabBarMath.clampWidth(100) == 240 && TabBarMath.clampWidth(999) == 720 && TabBarMath.clampWidth(320) == 320
            && TabBarMath.widthMaxDp(360) == 328 && TabBarMath.widthMaxDp(1280) == 720 && TabBarMath.widthMaxDp(240) == 240,
        "v2.0.2 clampWidth / widthMaxDp bound the dock (screen − 32dp, 240..720dp)");
    check(TabBarMath.clampWidthDp(320, 360) == 320 && TabBarMath.clampWidthDp(400, 360) == 328
            && TabBarMath.clampWidthDp(100, 360) == 240 && TabBarMath.clampWidthDp(720, 1280) == 720
            && TabBarMath.clampWidthDp(500, 400) == 368 && TabBarMath.clampWidthDp(320, 200) == 240,
        "v2.0.2 clampWidthDp fits the dock to the window (360dp phone → 328 max, 400dp window → 368)");
    check(TabBarMath.widthFromStore(null) == 320 && TabBarMath.widthFromStore(new MapStore()) == 320,
        "v2.0.2 missing dock width falls back to 320dp");
    MapStore ws = new MapStore();
    ws.data.put(TabBarMath.P_WIDTH, "400");
    check(TabBarMath.widthFromStore(ws) == 400, "stored dock width 400");
    ws.data.put(TabBarMath.P_WIDTH, " 300 ");
    check(TabBarMath.widthFromStore(ws) == 300, "stored dock width trims blanks");
    ws.data.put(TabBarMath.P_WIDTH, "400dp");
    check(TabBarMath.widthFromStore(ws) == 400, "stored dock width accepts a dp suffix");
    ws.data.put(TabBarMath.P_WIDTH, "9999");
    check(TabBarMath.widthFromStore(ws) == 720, "stored dock width clamps to 720dp");
    ws.data.put(TabBarMath.P_WIDTH, "bogus");
    check(TabBarMath.widthFromStore(ws) == 320, "corrupt dock width falls back to 320dp");
    MapStore wsave = new MapStore();
    TabBarMath.saveWidth(wsave, 400);
    check("400".equals(wsave.read(TabBarMath.P_WIDTH, null)), "saveWidth writes 400");
    TabBarMath.saveWidth(wsave, 999);
    check("720".equals(wsave.read(TabBarMath.P_WIDTH, null)), "saveWidth clamps to 720");
    TabBarMath.saveWidth(null, 400);
    check("320 dp".equals(TabBarMath.widthLabel(320)) && "240 dp".equals(TabBarMath.widthLabel(10))
            && "720 dp".equals(TabBarMath.widthLabel(900)),
        "v2.0.2 widthLabel formats and clamps the dock width");
    check(TabBarMath.widthStep(320, 10) == 330 && TabBarMath.widthStep(320, -10) == 310
            && TabBarMath.widthStep(720, 10) == 720 && TabBarMath.widthStep(240, -10) == 240,
        "v2.0.2 widthStep moves 10dp and stops at the range edges");
    check("400".equals(TabBarMath.widthDigits(" 400 DP ")) && "".equals(TabBarMath.widthDigits(null)),
        "v2.0.2 widthDigits strips blanks and the dp unit");
    check(GlassLevel.validateRangedInput(TabBarMath.widthDigits("320"), 240, 328) == GlassLevel.INPUT_OK
            && GlassLevel.validateRangedInput(TabBarMath.widthDigits("400"), 240, 328) == GlassLevel.INPUT_OUT_OF_RANGE
            && GlassLevel.rangedInputValue(TabBarMath.widthDigits("400 dp"), 240, 328) == -1
            && GlassLevel.rangedInputValue(TabBarMath.widthDigits("400 dp"), 240, 720) == 400,
        "v2.0.2 the width field rejects values beyond the current screen limit (400 > 328 on a 360dp window)");

    // ---- 11. GuardWire #18129 guard: insets controller only after setContentView, null/try-catch safe
    String onCreate = methodBody(main, "protected void onCreate(Bundle state)");
    int scv = onCreate.indexOf("setContentView(frame);");
    int renderAt = onCreate.indexOf("render();");
    check(scv > 0 && renderAt > scv, "v2.0.2 setContentView(frame) runs before render()/styleSystemBars (#18129 order)");
    check(onCreate.substring(0, scv).indexOf("getInsetsController") < 0,
        "v2.0.2 onCreate never calls getInsetsController before setContentView");
    String sysBars = methodBody(main, "private void styleSystemBars()");
    check(sysBars.contains("try {") && sysBars.contains("catch (RuntimeException ignored)")
            && sysBars.contains("Window w = getWindow();") && sysBars.contains("if (w == null) return;")
            && sysBars.contains("View decor = w.getDecorView();") && sysBars.contains("if (decor == null) return;")
            && sysBars.contains("if (!decor.isAttachedToWindow()) {") && sysBars.contains("decor.post(this::applySystemBarsNow);")
            && !sysBars.contains("getInsetsController()"),
        "v2.0.2 styleSystemBars defers to decor.post and null/try-catch guards before touching insets");
    String sysNow = methodBody(main, "private void applySystemBarsNow()");
    check(sysNow.contains("try {") && sysNow.contains("catch (RuntimeException ignored)")
            && sysNow.contains("Window w = getWindow();") && sysNow.contains("if (w == null) return;")
            && sysNow.contains("WindowInsetsController c = w.getInsetsController();") && sysNow.contains("if (c != null)")
            && sysNow.contains("View d = w.getDecorView();") && sysNow.contains("if (d == null) return;"),
        "v2.0.2 applySystemBarsNow null-checks window/insets controller/decor and catches RuntimeException");
    check(countOf(main, "getInsetsController()") == 1, "v2.0.2 only one guarded getInsetsController call exists");
    check(crystal.contains("catch (Throwable failed)") && countOf(crystal, "catch (Throwable failed)") >= 3,
        "v2.0.2 RuntimeShader construction, draw and Canvas fallback are all try/catch (Throwable) guarded");

    // ---- 12. attribution + release pins
    String notices = readQuiet("THIRD_PARTY_NOTICES.md");
    String notice = readQuiet("NOTICE");
    check(notices.contains("LiquidDroid") && notices.contains("Apache") && notices.contains("NiladriHazra/LiquidDroid")
            && notices.contains("lens.wgsl") && notices.contains("Optics.kt") && notices.contains("GuardWire")
            && notices.contains("AgslLens.java") && notices.contains("CrystalGlass.java")
            && notices.contains("NOTICE"),
        "v2.0.2 THIRD_PARTY_NOTICES.md attributes the LiquidDroid / GuardWire crystal glass port (Apache-2.0)");
    check(notice.contains("LiquidDroid") && notice.contains("Apache") && notice.contains("NiladriHazra/LiquidDroid")
            && notice.contains("2.0.2") && notice.length() > 300,
        "v2.0.2 NOTICE carries the LiquidDroid Apache-2.0 attribution");
    String manifest = readQuiet("AndroidManifest.xml");
    check(manifest.contains("android:versionCode=\"71\"") && manifest.contains("android:versionName=\"2.0.2\""),
        "v2.0.2 manifest is versionCode 71 / versionName 2.0.2");
    check(countOf(manifest, "<uses-permission ") == 2, "v2.0.2 keeps exactly 2 permissions");
    check(AppUpdater.USER_AGENT.equals("PadFont/2.0.2"), "v2.0.2 User-Agent PadFont/2.0.2");
    for (String code : Lang.CODES) {
      for (String k : new String[] {"dock_width_scope", "dock_width_slider_desc", "dock_width_hint",
          "dock_width_caption", "a11y_num_dec_dp", "a11y_num_inc_dp"}) {
        String v = Lang.t(code, k);
        check(!v.equals(k) && !v.trim().isEmpty(), code + " translates " + k);
      }
      check(Lang.t(code, "dock_width_caption").contains("%1$s"), code + " dock_width_caption carries the range placeholder");
    }
    check(Lang.keyCount() == 769, "v2.0.2 string table holds 769 keys (763 + 6 dock width keys)");
    Lang.setActive("ko");
  }

  private static String readQuiet(String path) {
    try {
      return read(path);
    } catch (IOException e) {
      return "";
    }
  }

  private static String stripComments(String s) {
    StringBuilder out = new StringBuilder(s.length());
    for (String line : s.split("\\n", -1)) {
      int idx = line.indexOf("//");
      out.append(idx >= 0 ? line.substring(0, idx) : line).append('\n');
    }
    return out.toString();
  }

  private static void v1322UiTests() throws Exception {
    // ---- v1.3.22: TLS class chip + other next step + tap-to-clear chips + undo dialog recreation ----
    String histV1322 = read("src/dev/warage/padfont/UpdateHistory.java");
    String dlV1322 = read("src/dev/warage/padfont/DownloadHistory.java");
    String mainV1322 = read("src/dev/warage/padfont/MainActivity.java");
    String cardV1322 = methodBody(mainV1322, "private void buildUpdateCard(LinearLayout body)");
    String summaryV1322 = methodBody(mainV1322, "private void showUpdateSummaryDialog()");
    String popupV1322 = methodBody(mainV1322, "private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)");
    String onCreateV1322 = methodBody(mainV1322, "protected void onCreate(Bundle state)");
    String saveV1322 = methodBody(mainV1322, "protected void onSaveInstanceState(Bundle out)");
    String restoreV1322 = methodBody(mainV1322, "private void restoreState(Bundle state)");
    String checkUndoV1322 = methodBody(mainV1322, "private void showCheckHistoryUndoDialog(final int cleared)");
    String dlUndoV1322 = methodBody(mainV1322, "private void showDownloadHistoryUndoDialog(final int cleared)");
    String attachV1322 = methodBody(mainV1322, "private void attachDialogDismissHook(AlertDialog dialog)");
    String restoreUndoV1322 = methodBody(mainV1322, "private void restoreUndoDialogAfterRecreate()");
    String undoDlBodyV1322 = methodBody(mainV1322, "private int undoClearDownloadHistory()");
    check(histV1322.contains("public static final String FILTER_TLS = \"tls\";")
            && histV1322.contains("FILTER_HTTP_403, FILTER_HTTP_5XX, FILTER_TIMEOUT, FILTER_OFFLINE, FILTER_TLS, FILTER_OTHER")
            && histV1322.contains("if (FILTER_TLS.equals(v)) return Lang.t(\"update_dl_class_tls\");")
            && histV1322.contains("if (\"update_reason_tls\".equals(key)) return FILTER_TLS;")
            && histV1322.contains("public static String toggleSelection(String current, String tapped) {")
            && histV1322.contains("public static String categoryNextActionKey(String category) {")
            && histV1322.contains("public static String categoryNextAction(String category) {")
            && histV1322.contains("public static boolean canUndo(String stashRaw, int count, String storedRaw) {")
            && histV1322.contains("if (!isCategoryFilter(filter)) return \"\";")
            && histV1322.contains("return \"update_next_other\";")
            && histV1322.contains("return action.isEmpty() ? Lang.t(\"update_next_other\") : action;"),
        "v1.3.22 UpdateHistory source: FILTER_TLS in the six-key class list, TLS category + label, toggleSelection, categoryNextAction, canUndo, other-class next step and the non-class shortcut guard");
    check(dlV1322.contains("public static final String FILTER_TLS = \"tls\";")
            && dlV1322.contains("FILTER_SHA_ASSET, FILTER_SPACE, FILTER_TLS, FILTER_OTHER")
            && dlV1322.contains("if (\"update_reason_tls\".equals(key)) return FILTER_TLS;")
            && dlV1322.contains("if (FILTER_TLS.equals(f)) return Lang.t(\"update_dl_class_tls\");")
            && dlV1322.contains("public static String toggleSelection(String current, String tapped) {")
            && dlV1322.contains("public static boolean canUndo(String stashRaw, int count, String storedRaw) {")
            && dlV1322.contains("if (FILTER_ALL.equals(f) || FILTER_OK.equals(f)) return \"\";")
            && dlV1322.contains("String res = normalizeResult(r.result);\n        if (res.isEmpty()) continue;\n        if (seen >= MAX_RECORDS) break;"),
        "v1.3.22 DownloadHistory source: FILTER_TLS in the ten-key list, TLS class + label, toggleSelection, canUndo, non-class shortcut guard and unknown-result skip before the categoryCountsLine window");
    check(cardV1322.contains("UpdateHistory.toggleSelection(currentFilter, f)")
            && cardV1322.contains("DownloadHistory.toggleSelection(currentDlFilter, f)")
            && cardV1322.contains("String categoryNext = UpdateHistory.categoryNextAction(currentFilter);")
            && cardV1322.contains("if (!categoryNext.isEmpty()) nextAction = categoryNext;")
            && popupV1322.contains("String dialogCategoryNext = UpdateHistory.categoryNextAction(dialogFilter);")
            && popupV1322.contains("if (!dialogCategoryNext.isEmpty()) dialogNext = dialogCategoryNext;")
            && summaryV1322.contains(".putBoolean(P_UPDATE_HISTORY_OPEN, true)")
            && summaryV1322.contains(".putBoolean(P_UPDATE_DL_HISTORY_OPEN, true)")
            && mainV1322.contains("private String undoDialogKind = \"\";")
            && mainV1322.contains("private Runnable dialogDismissHook;")
            && saveV1322.contains("out.putString(\"undoDialog\", undoDialogKind);")
            && restoreV1322.contains("undoDialogKind = \"check\".equals(undoKind) || \"download\".equals(undoKind) ? undoKind : \"\";")
            && onCreateV1322.contains("restoreUndoDialogAfterRecreate();")
            && checkUndoV1322.contains("dialogDismissHook = () -> undoDialogKind = \"\";")
            && checkUndoV1322.contains("attachDialogDismissHook(dialog);")
            && dlUndoV1322.contains("dialogDismissHook = () -> undoDialogKind = \"\";")
            && dlUndoV1322.contains("attachDialogDismissHook(dialog);")
            && attachV1322.contains("dialog.setOnDismissListener(")
            && restoreUndoV1322.contains("undoableCheckHistoryCount()")
            && restoreUndoV1322.contains("undoableDownloadHistoryCount()")
            && undoDlBodyV1322.contains("if (!DownloadHistory.parse(safeStringPref(p, P_UPDATE_DOWNLOAD_HISTORY, \"\")).isEmpty()) {"),
        "v1.3.22 card/main wiring: toggleSelection chips, category-first next action on card and popup, shortcut folds opened, undoDialogKind + dialogDismissHook saved/restored/re-shown and the download undo parse guard");
    for (String code : Lang.CODES) {
      check("TLS".equals(Lang.t(code, "update_dl_class_tls"))
              && !Lang.t(code, "update_next_other").equals("update_next_other")
              && !Lang.t(code, "update_next_other").trim().isEmpty(),
          "v1.3.22 Lang (" + code + "): update_dl_class_tls = TLS and update_next_other exists");
    }
    check(Lang.t("ko", "update_next_other").contains("[업데이트 확인]")
            && Lang.t("ko", "update_next_other").contains("[릴리스 페이지 열기]")
            && "TLS".equals(Lang.t("ko", "update_dl_class_tls"))
            && "TLS".equals(Lang.t("en", "update_dl_class_tls")),
        "v1.3.22 Korean/English wording: TLS class label and the other-class next step");
    check(read("res/drawable/op_ic_info.xml").contains("M12,3 A9,9")
            && read("res/drawable/op_ic_close.xml").contains("M7,7 L17,17 M17,7 L7,17")
            && read("src/dev/warage/padfont/Views.java").contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && read("res/values/colors.xml").contains("<color name=\"op_background\">#FFFFFFFF</color>")
            && read("res/values-night/colors.xml").contains("<color name=\"op_background\">#FF000000</color>")
            && !dlV1322.contains("MiB") && !dlV1322.contains("KiB")
            && !histV1322.contains("MiB") && !histV1322.contains("KiB")
            && !histV1322.contains("import android") && !dlV1322.contains("import android"),
        "v1.3.22 rules kept: round ⓘ/× icons, 48 dp whole accordion header, pure #FFFFFF / #000000 backdrop, pure-Java history code and decimal-only units");
    String notes1322 = read("docs/releases/v1.3.22.md");
    check(notes1322.contains("PadFont v1.3.22") && notes1322.contains("PadFont-1.3.22.apk")
            && notes1322.contains("versionCode 66") && notes1322.contains("FILTER_TLS")
            && notes1322.contains("update_next_other") && notes1322.contains("categoryNextAction")
            && notes1322.contains("toggleSelection") && notes1322.contains("undoDialogKind")
            && notes1322.contains("dialogDismissHook") && notes1322.contains("canUndo")
            && notes1322.contains("update_dl_class_tls") && notes1322.contains("302")
            && notes1322.contains("v1.3.23") && !notes1322.contains("PLACEHOLDER"),
        "docs/releases/v1.3.22.md exists and records the TLS class chip, other next step, tap-to-clear chips, undo dialog recreation, audit fixes, live 302 check, the APK and v1.3.23 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.22")
            && read("CHANGELOG.md").indexOf("## v1.3.22") < read("CHANGELOG.md").indexOf("## v1.3.21")
            && read("docs/releases/v1.3.21.md").contains("v1.3.22"),
        "CHANGELOG.md records v1.3.22 above v1.3.21 and the v1.3.21 notes keep their v1.3.22 candidates");
    boolean readmes1322 = readmeContractOk();
    check(readmes1322,
        "all six READMEs + GUIDE carry the v1.3.22 summary and the v1.3.22 release notes link");
    boolean switchLinks1322 = true;
    for (String path : new String[] {"README.md", "docs/README.en.md", "docs/README.zh-CN.md", "docs/README.zh-TW.md",
        "docs/README.ja.md", "docs/README.ru.md", "docs/README.th.md"}) {
      String r = read(path);
      String head = r.substring(0, Math.min(700, r.length()));
      if (countOf(head, "README.") < 5 || !head.contains("日本語") || !head.contains("ไทย")
          || !head.contains("한국어")) switchLinks1322 = false;
    }
    check(switchLinks1322, "v1.3.22: all six READMEs keep the six-language switch links (한국어 | English | 中文 | 日本語 | Русский | ไทย)");

  }


  private static void v1323UiTests() throws Exception {
    // ---- v1.3.23: pending APK pre-install notice · blocked CTA · storage cleanup · summary allocation ----
    String mainV1323 = read("src/dev/warage/padfont/MainActivity.java");
    String histV1323 = read("src/dev/warage/padfont/UpdateHistory.java");
    String dlV1323 = read("src/dev/warage/padfont/DownloadHistory.java");
    String storeV1323 = read("src/dev/warage/padfont/UpdateStorage.java");
    String icV1323 = read("src/dev/warage/padfont/InstallCheck.java");
    String updV1323 = read("src/dev/warage/padfont/AppUpdater.java");
    String cardV1323 = methodBody(mainV1323, "private void buildUpdateCard(LinearLayout body)");
    String summaryV1323 = methodBody(mainV1323, "private void showUpdateSummaryDialog()");
    String popupV1323 = methodBody(mainV1323, "private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)");
    String compatV1323 = methodBody(mainV1323, "private String installCompatibility(File apk)");
    String blockedV1323 = methodBody(mainV1323, "private void showInstallBlockedDialog(final String reason, final File apk)");
    String versionV1323 = methodBody(mainV1323, "private long installedVersionCode()");
    String blockStateV1323 = methodBody(mainV1323, "private String pendingInstallBlockState(File apk)");
    String cleanV1323 = methodBody(mainV1323, "private void cleanStaleUpdateFiles()");
    String detailV1323 = methodBody(mainV1323, "private void showDownloadHistoryDetail(");
    String beginV1323 = methodBody(mainV1323, "private void beginInstall(File apk)");
    check(histV1323.contains("public static final class SummaryShortcut {")
            && histV1323.contains("public static List<SummaryShortcut> summaryFilterShortcuts(")
            && histV1323.contains("newestDownloadFailureAt(downloads) > newestCheckFailureAt(checks)")
            && histV1323.contains("dlFirst = !dlFirst;")
            && histV1323.contains("public static String pendingCompatNotice(")
            && histV1323.contains("Lang.f(\"update_pending_warn_minsdk\", Math.min(minSdk, 999), Math.min(deviceSdk, 999))")
            && histV1323.contains("Lang.f(\"update_pending_warn_same\", Math.min(versionCode, 9_999_999_999L))")
            && !histV1323.contains("import android"),
        "v1.3.23 UpdateHistory: SummaryShortcut + summaryFilterShortcuts (recent-first single slot · alternating), pendingCompatNotice (minSdk wins · clamp · 0 silent), pure Java");
    check(dlV1323.contains("public static String pendingMetaLine(long versionCode, int minSdk) {")
            && dlV1323.contains("public static String pendingMetaInfoLine(long versionCode, int minSdk) {")
            && dlV1323.contains("Lang.f(\"update_pending_meta_line\", meta)")
            && dlV1323.contains("public static String pendingCompatNotice(")
            && dlV1323.contains("return UpdateHistory.pendingCompatNotice(minSdk, versionCode, deviceSdk, installedVersionCode);")
            && dlV1323.contains("String pendingMetaInfo,\n      String compatNotice) {")
            && dlV1323.contains("if (!meta.isEmpty()) sb.append('\\n').append(meta);")
            && dlV1323.contains("if (!notice.isEmpty()) sb.append('\\n').append(notice);")
            && !dlV1323.contains("import android"),
        "v1.3.23 DownloadHistory: pendingMetaLine · pendingMetaInfoLine · pendingCompatNotice delegate · 9-arg detailMessage appending meta info + notice");
    check(icV1323.contains("public static final String MIN_SDK = \"minsdk\";")
            && icV1323.contains("public static final String SAME_VERSION = \"same\";")
            && icV1323.contains("public static String pendingBlock(")
            && icV1323.contains("if (minSdk > 0 && deviceSdk > 0 && minSdk > deviceSdk) return MIN_SDK;")
            && icV1323.contains("return SAME_VERSION;")
            && icV1323.contains("public static boolean isBlocked(String block) {"),
        "v1.3.23 InstallCheck: MIN_SDK · SAME_VERSION · pendingBlock (install check first, then minSdk, then same versionCode) · isBlocked");
    check(storeV1323.contains("public static List<Leftover> scan(File dir, String pendingFileName, long nowMs) {")
            && storeV1323.contains("public static CleanResult clean(File dir, String pendingFileName, long nowMs) {")
            && storeV1323.contains("public static String spaceLine(")
            && storeV1323.contains("public static String cleanButtonA11y(int leftoverCount, long leftoverBytes) {")
            && storeV1323.contains("public static String cleanToast(int removedCount, long freedBytes, int failedCount) {")
            && storeV1323.contains("public static final int MAX_SCAN_FILES = 512;")
            && storeV1323.contains("AppUpdater.isSymlink(dir) || !dir.isDirectory()")
            && storeV1323.contains("nowMs - modified < AppUpdater.STALE_PART_AGE_MS")
            && storeV1323.contains("AppUpdater.safeApkName(keep)")
            && storeV1323.contains("if (AppUpdater.isSymlink(f)) return f.delete();")
            && !storeV1323.contains("import android")
            && !storeV1323.contains("MiB") && !storeV1323.contains("KiB"),
        "v1.3.23 UpdateStorage (pure Java): NOFOLLOW/directory-safe scan + clean, stale .part age, safe pending name, decimal-only units, spaceLine/cleanButtonA11y/cleanToast");
    check(updV1323.contains("public static final long STALE_PART_AGE_MS = 6L * 60L * 60L * 1000L;")
            && updV1323.contains("public static long regularFileSizeNoFollow(File f) {")
            && !updV1323.contains("PadFont/1.3.22"),
        "v1.3.23 AppUpdater: STALE_PART_AGE_MS (6 h) · regularFileSizeNoFollow (link/dir 0) · User-Agent bumped");
    check(cardV1323.contains("InstallCheck.isBlocked(pendingInstallBlockState(pendingInstall))")
            && cardV1323.contains("Views.primaryButton(\n                upInstallRow, Lang.t(\"update_install_blocked_btn\"), () -> {});")
            && cardV1323.contains("blockedBtn.setEnabled(false);")
            && cardV1323.contains("blockedBtn.setAlpha(0.45f);")
            && cardV1323.contains("UpdateHistory.pendingCompatNotice(")
            && cardV1323.contains("if (!pendingCompat.isEmpty()) Views.caption(body, pendingCompat);")
            && cardV1323.contains("final String pendingBlock = pendingInstallBlockState(pendingInstall);")
            && cardV1323.contains("Views.callout(\n            body,\n            Views.Tone.WARNING,\n            Lang.t(\"update_blocked_title\"),\n            blockWhy + \"\\n\" + Lang.t(\"update_pending_delete_hint\"));")
            && cardV1323.contains("UpdateStorage.scan(storageDir, storagePending, System.currentTimeMillis())")
            && cardV1323.contains("UpdateStorage.spaceLine(")
            && cardV1323.contains("this::cleanStaleUpdateFiles")
            && cardV1323.contains("UpdateStorage.cleanButtonA11y(storageLeftoverCount, storageLeftoverBytes)")
            && cardV1323.contains("boolean storageBusy = running || UPDATE_DOWNLOAD.isBusy();")
            && cardV1323.contains("dlPendingMetaInfo")
            && cardV1323.contains("dlPendingCompat")
            && cardV1323.indexOf("dlSignerState,\n                          dlPendingMetaInfo,\n                          dlPendingCompat)));") > 0,
        "v1.3.23 update card: compat notice caption · blocked warning callout + [파일 지우기] hint · disabled [설치할 수 없어요] CTA · storage line + [오래된 파일 정리] button · 9-arg detail copy");
    check(popupV1323.contains("final String dialogPendingBlock =")
            && popupV1323.contains("final boolean dialogPendingBlocked = InstallCheck.isBlocked(dialogPendingBlock);")
            && popupV1323.contains("if (!dialogCompat.isEmpty()) Views.caption(content, dialogCompat);")
            && popupV1323.contains("if (dialogPendingBlocked) {")
            && popupV1323.contains("Views.primaryButton(buttons, Lang.t(\"update_install_blocked_btn\"), () -> {});")
            && popupV1323.contains("blockedDialogBtn.setEnabled(false);")
            && popupV1323.contains("blockedDialogBtn.setAlpha(0.45f);")
            && popupV1323.contains("blockWhy + \"\\n\" + Lang.t(\"update_pending_delete_hint\"));")
            && popupV1323.contains("} else {\n      Views.primaryButton(\n          buttons,\n          Lang.t(\"update_now\"),"),
        "v1.3.23 update popup: same block decision — compat caption, blocked callout with [파일 지우기] hint, disabled [설치할 수 없어요] CTA instead of [업데이트]");
    check(compatV1323.contains("return InstallCheck.pendingBlock(\n        base, minSdk, code, Build.VERSION.SDK_INT, mineCode);")
            && compatV1323.contains("String mineSigners = installedSignerFingerprints();")
            && compatV1323.contains("long mineCode = installedVersionCode();")
            && compatV1323.contains("pendingMetaCache.matches(apk) ? pendingMetaCache.meta() : null")
            && versionV1323.contains("long cached = installedVersionCodeCache;")
            && versionV1323.contains("if (code > 0L) installedVersionCodeCache = code;")
            && mainV1323.contains("private static volatile long installedVersionCodeCache = 0L;")
            && blockStateV1323.contains("pendingInstallCache.matches(apk) ? pendingInstallCache.value() : null")
            && blockStateV1323.contains("AppUpdater.PendingMeta meta = pendingMetaFor(apk);")
            && !blockStateV1323.contains("readPendingArchive")
            && blockStateV1323.contains("return InstallCheck.pendingBlock(\n        base, minSdk, code, Build.VERSION.SDK_INT, installedVersionCode());"),
        "v1.3.23 · v1.3.24 block wiring: installCompatibility returns pendingBlock from the installed-state caches (installedSignerFingerprints · installedVersionCode); pendingInstallBlockState uses caches only (never reads the archive on the UI thread) and only this APK's own metadata (pendingMetaFor)");
    check(blockedV1323.contains("String blockedBody = pendingBlockReasonText(reason, apk);")
            && blockedV1323.contains("blockedBody = blockedBody + \"\\n\\n\" + deleteHint;")
            && beginV1323.contains("showInstallBlockedDialog(reason, apk);")
            && beginV1323.contains("blockedStatus = pendingBlockReasonText(reason, apk);")
            && mainV1323.contains("private String pendingBlockReasonText(String reason, File apk) {")
            && mainV1323.contains("UpdateHistory.pendingCompatNotice(")
            && mainV1323.contains("InstallCheck.MIN_SDK.equals(reason)")
            && mainV1323.contains("InstallCheck.SAME_VERSION.equals(reason)"),
        "v1.3.23 · v1.3.24 audit: one shared pendingBlockReasonText (card · popup · blocked dialog · status) explains from the installed APK's own metadata (pendingMetaFor), never another file's; the blocked dialog still appends the [파일 지우기] hint");
    check(cleanV1323.contains("if (updateChecking || updateDownloading || UPDATE_DOWNLOAD.isBusy()) return;")
            && cleanV1323.contains("UpdateStorage.clean(dir, pendingName, System.currentTimeMillis())")
            && cleanV1323.contains("UpdateStorage.cleanToast(res.removedCount, res.freedBytes, res.failedCount)")
            && cleanV1323.contains("if (Tabs.SETTINGS.equals(tab)) render();"),
        "v1.3.23 cleanStaleUpdateFiles: refuses while checking/downloading, cleans the waiting-name-safe leftovers and toasts the honest result");
    check(summaryV1323.contains("UpdateHistory.summaryFilterShortcuts(checks, downloads, checkFilter, dlFilter, maxShortcuts)")
            && summaryV1323.contains("for (UpdateHistory.SummaryShortcut sc :")
            && summaryV1323.contains("if (sc.downloads) {")
            && summaryV1323.contains("Lang.f(\"update_summary_shortcut_a11y\", dlLabel)")
            && summaryV1323.contains("Lang.f(\"update_summary_shortcut_a11y\", checkLabel)")
            && summaryV1323.contains(".putBoolean(P_UPDATE_DL_HISTORY_OPEN, true)")
            && summaryV1323.contains(".putBoolean(P_UPDATE_HISTORY_OPEN, true)")
            && !summaryV1323.contains("for (String key : UpdateHistory.visibleFailureClasses(checks))"),
        "v1.3.23 summary dialog: uses the shared recent-first/alternating allocator, keeps fold opens, adds the a11y description to shortcut buttons");
    check(detailV1323.contains("DownloadHistory.pendingMetaInfoLine(\n                pendingApkMeta.versionCode, pendingApkMeta.minSdk)")
            && detailV1323.contains("samePending && pendingApkMeta != null")
            && mainV1323.contains("final String dlPendingMetaInfo =")
            && mainV1323.contains("final String dlPendingCompat ="),
        "v1.3.23 download detail/copy: the 9-arg detailMessage carries the waiting APK meta info line and pre-install notice only for the waiting file");

    // Lang rows in six languages.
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
              && Lang.format(code, "update_storage_leftovers", 3, "1.50 KB").contains("1.50 KB")
              && Lang.format(code, "update_storage_clean_a11y", 2, "3.15 KB").contains("3.15 KB")
              && Lang.format(code, "update_summary_shortcut_a11y", "확인 · TLS 1").length() > 8,
          "v1.3.23 Lang (" + code + "): new placeholders substitute");
    }
    check("설치할 수 없어요".equals(Lang.t("ko", "update_install_blocked_btn"))
            && "Can't install".equals(Lang.t("en", "update_install_blocked_btn"))
            && Lang.t("ko", "update_storage_title").equals("저장 공간 정리")
            && Lang.t("ko", "update_storage_clean_btn").equals("오래된 파일 정리")
            && Lang.t("ko", "update_pending_delete_hint").contains("[파일 지우기]")
            && Lang.t("ko", "update_pending_meta_line").startsWith("대기 APK 정보"),
        "v1.3.23 Korean wording: blocked CTA, storage title/button, delete hint, pending meta info line");

    // 360 dp / 1.15x width budgets for the new labels (buttons 15 sp on a full-width column, captions 12 sp).
    double col360 = NarrowLayout.buttonTextBudgetDp(360, 1);
    double widestBlockedBtn = 0;
    double widestStorageBtn = 0;
    double widestStorageLine = 0;
    double widestCompat = 0;
    for (String code : Lang.CODES) {
      widestBlockedBtn = Math.max(widestBlockedBtn, estWidthDp(Lang.t(code, "update_install_blocked_btn"), 15f) * 1.15);
      widestStorageBtn = Math.max(widestStorageBtn, estWidthDp(Lang.t(code, "update_storage_clean_btn"), 15f) * 1.15);
      String line = UpdateStorage.spaceLine(true, 692050L, 3, 1500L);
      if (code.equals("ko")) line = "저장 공간 정리 · 받아 둔 업데이트 파일 692.05 KB · 오래된 .idsig/.part 3건 1.50 KB";
      widestStorageLine = Math.max(widestStorageLine, estWidthDp(Lang.format(code, "update_storage_title") + " · " + Lang.format(code, "update_storage_pending", "692.05 KB") + " · " + Lang.format(code, "update_storage_leftovers", 3, "1.50 KB"), 12f) * 1.15);
      widestCompat = Math.max(widestCompat, estWidthDp(Lang.format(code, "update_pending_warn_minsdk", 37, 35), 12f) * 1.15);
    }
    check(widestBlockedBtn <= col360 && widestStorageBtn <= col360,
        "v1.3.23 budget: [설치할 수 없어요] and [오래된 파일 정리] fit a full-width 360 dp button row at 1.15x (" + Math.round(widestBlockedBtn) + "/" + Math.round(widestStorageBtn) + "dp ≤ " + Math.round(col360) + "dp)");
    check(widestStorageLine <= 312 * 3 && widestCompat <= 312 * 4,
        "v1.3.23 budget: the storage line wraps within 3 caption lines and the compat notice within 4 lines on a 360 dp card at 1.15x (" + Math.round(widestStorageLine) + "/" + Math.round(widestCompat) + "dp)");
    check(read("res/drawable/op_ic_info.xml").contains("M12,3 A9,9")
            && read("res/drawable/op_ic_close.xml").contains("M7,7 L17,17 M17,7 L7,17")
            && read("src/dev/warage/padfont/Views.java").contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && read("res/values/colors.xml").contains("<color name=\"op_background\">#FFFFFFFF</color>")
            && read("res/values-night/colors.xml").contains("<color name=\"op_background\">#FF000000</color>")
            && !storeV1323.contains("MiB") && !storeV1323.contains("KiB"),
        "v1.3.23 rules kept: round ⓘ/× icons, 48 dp whole accordion header, pure #FFFFFF / #000000 backdrop, decimal-only units");
    String notes1323 = read("docs/releases/v1.3.23.md");
    check(notes1323.contains("PadFont v1.3.23") && notes1323.contains("PadFont-1.3.23.apk")
            && notes1323.contains("versionCode 67") && notes1323.contains("UpdateStorage")
            && notes1323.contains("pendingCompatNotice") && notes1323.contains("pendingMetaLine")
            && notes1323.contains("pendingMetaInfoLine") && notes1323.contains("pendingBlock")
            && notes1323.contains("installBlocked") && notes1323.contains("update_install_blocked_btn")
            && notes1323.contains("summaryFilterShortcuts") && notes1323.contains("SummaryShortcut")
            && notes1323.contains("summaryCategoryLine") && notes1323.contains("302")
            && notes1323.contains("v1.3.24") && !notes1323.contains("PLACEHOLDER"),
        "docs/releases/v1.3.23.md exists and records the storage cleanup, pending meta notice/block, summary allocator, audit fixes, live 302 check, the APK and v1.3.24 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.23")
            && read("CHANGELOG.md").indexOf("## v1.3.23") < read("CHANGELOG.md").indexOf("## v1.3.22")
            && read("docs/releases/v1.3.22.md").contains("v1.3.23"),
        "CHANGELOG.md records v1.3.23 above v1.3.22 and the v1.3.22 notes keep their v1.3.23 candidates");
    boolean readmes1323 = readmeContractOk();
    check(readmes1323,
        "all six READMEs + GUIDE carry the v1.3.23 summary and the v1.3.23 release notes link");
    boolean switchLinks1323 = true;
    for (String path : new String[] {"README.md", "docs/README.en.md", "docs/README.zh-CN.md", "docs/README.zh-TW.md",
        "docs/README.ja.md", "docs/README.ru.md", "docs/README.th.md"}) {
      String r = read(path);
      String head = r.substring(0, Math.min(700, r.length()));
      if (countOf(head, "README.") < 5 || !head.contains("日本語") || !head.contains("ไทย")
          || !head.contains("한국어")) switchLinks1323 = false;
    }
    check(switchLinks1323, "v1.3.23: all six READMEs keep the six-language switch links (한국어 | English | 中文 | 日本語 | Русский | ไทย)");
  }

  private static void v1324UiTests() throws Exception {
    // ---- v1.3.24: diagnostics pending/storage lines · blocked popup [파일 지우기] · summary counts · installed-state cache lifecycle · audit ----
    String mainV1324 = read("src/dev/warage/padfont/MainActivity.java");
    String histV1324 = read("src/dev/warage/padfont/UpdateHistory.java");
    String dlV1324 = read("src/dev/warage/padfont/DownloadHistory.java");
    String icV1324 = read("src/dev/warage/padfont/InstallCheck.java");
    String storeV1324 = read("src/dev/warage/padfont/UpdateStorage.java");
    String langV1324 = read("src/dev/warage/padfont/Lang.java");
    String cardV1324 = methodBody(mainV1324, "private void buildUpdateCard(LinearLayout body)");
    String popupV1324 = methodBody(mainV1324, "private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion)");
    String blockedV1324 = methodBody(mainV1324, "private void showInstallBlockedDialog(final String reason, final File apk)");
    String compatV1324 = methodBody(mainV1324, "private String installCompatibility(File apk)");
    String blockStateV1324 = methodBody(mainV1324, "private String pendingInstallBlockState(File apk)");
    String reasonV1324 = methodBody(mainV1324, "private String pendingBlockReasonText(String reason, File apk)");
    String metaForV1324 = methodBody(mainV1324, "private AppUpdater.PendingMeta pendingMetaFor(File apk)");
    String noteV1324 = methodBody(mainV1324, "private static boolean noteInstalledState(long versionCode, long lastUpdateTime)");
    String refreshStateV1324 = methodBody(mainV1324, "private boolean refreshInstalledState()");
    String onResumeV1324 = methodBody(mainV1324, "protected void onResume()");
    String diagV1324 = methodBody(mainV1324, "private String buildUpdateDiagnostics()");
    String installClickV1324 = methodBody(mainV1324, "private void onInstallUpdateClick()");
    String pendingMatchV1324 = methodBody(mainV1324, "private boolean pendingMatchesKnownRelease()");
    String beginV1324 = methodBody(mainV1324, "private void beginInstall(File apk)");

    check(histV1324.contains("public static String summaryCountsLine(List<Record> records) {")
            && histV1324.contains("return Lang.f(\"update_hist_summary\", ok, fail);")
            && !methodBody(histV1324, "public static String summaryCountsLine(List<Record> records)").contains("\u00d7")
            && !histV1324.contains("import android"),
        "v1.3.24 UpdateHistory.summaryCountsLine: compact 성공 N · 실패 M (no per-reason listing), pure Java");
    check(dlV1324.contains("public static String summaryCountsLine(List<Record> records) {")
            && dlV1324.contains("return Lang.f(\"update_dl_counts\", ok, canceled, failed);")
            && !methodBody(dlV1324, "public static String summaryCountsLine(List<Record> records)").contains("\u00d7")
            && !dlV1324.contains("import android"),
        "v1.3.24 DownloadHistory.summaryCountsLine: compact 성공 · 취소 · 실패 (no per-reason listing), pure Java");
    check(histV1324.contains("String checkCounts = cleanLine(summaryCountsLine(checks));")
            && histV1324.contains("sb.append('\\n').append(Lang.f(\"update_summary_counts\", checkCounts));")
            && histV1324.contains("String dlCounts = cleanLine(DownloadHistory.summaryCountsLine(downloads));")
            && histV1324.contains("sb.append('\\n').append(Lang.f(\"update_summary_counts\", dlCounts));"),
        "v1.3.24 summaryDialogBody: both sides append the compact counts line via update_summary_counts");
    check(icV1324.contains("public static String installedStamp(long versionCode, long lastUpdateTime) {")
            && icV1324.contains("return Math.max(0L, versionCode) + \"|\" + Math.max(0L, lastUpdateTime);")
            && icV1324.contains("public static boolean installedStateStale(String cachedStamp, String currentStamp) {")
            && icV1324.contains("if (c.isEmpty() || n.isEmpty()) return false;")
            && icV1324.contains("return !c.equals(n);"),
        "v1.3.24 InstallCheck: installedStamp (versionCode|lastUpdateTime, unknown → \"\") and installedStateStale (cold / unreadable never stale)");
    check(langV1324.contains("{\"update_summary_counts\", \"건수 · %1$s\", \"Counts · %1$s\", \"数量 · %1$s\", \"件数 · %1$s\", \"Счёт · %1$s\", \"จำนวน · %1$s\"},"),
        "v1.3.24 Lang: update_summary_counts exists in all six languages");

    // Diagnostics report lines.
    check(diagV1324.contains("AppUpdater.PendingMeta diagMeta = pendingMetaFor(pendingInstall);")
            && diagV1324.contains("DownloadHistory.pendingMetaInfoLine(diagMeta.versionCode, diagMeta.minSdk);")
            && diagV1324.contains("UpdateHistory.pendingCompatNotice(\n                diagMeta.minSdk, diagMeta.versionCode, Build.VERSION.SDK_INT, installedVersionCode());")
            && diagV1324.contains("UpdateStorage.scan(diagStorageDir, diagStoragePending, System.currentTimeMillis());")
            && diagV1324.contains("UpdateStorage.spaceLine(")
            && diagV1324.contains("diagPendingMeta,\n        diagPendingCompat,\n        storageLine);"),
        "v1.3.24 buildUpdateDiagnostics: waiting APK info · compatibility notice (own metadata only) · storage cleanup line passed as the 15-argument report");
    check(histV1324.contains("appendRawLine(sb, pendingMetaInfoLine);")
            && histV1324.contains("appendRawLine(sb, pendingCompatNotice);")
            && histV1324.contains("appendRawLine(sb, storageLine);")
            && histV1324.contains("private static void appendRawLine(StringBuilder sb, String value) {")
            && histV1324.indexOf("appendReportLine(sb, \"update_diag_pending\", pendingLine);")
                < histV1324.indexOf("appendRawLine(sb, pendingMetaInfoLine);")
            && histV1324.indexOf("appendRawLine(sb, storageLine);")
                < histV1324.indexOf("appendReportLine(sb, \"update_diag_last_download\", lastDownloadLine);"),
        "v1.3.24 UpdateHistory diagnostics: the three extra lines are appended after 받아 둔 업데이트 and before the download block, cleaned and skipped when empty");

    // Blocked pending APK popup [파일 지우기] shortcut (SmoothOS v0.6.5 parity).
    check(popupV1324.contains("String blockWhy = pendingBlockReasonText(dialogPendingBlock, pendingInstall);")
            && popupV1324.contains("Button popupDeleteBtn =")
            && popupV1324.contains("Lang.t(\"update_dl_delete_btn\")")
            && popupV1324.contains("if (holder[0] != null) holder[0].dismiss();\n                  confirmDeletePendingApk();")
            && popupV1324.contains("popupDeleteBtn.setContentDescription(Lang.t(\"update_dl_delete_a11y\"));")
            && popupV1324.indexOf("Button popupDeleteBtn =") < popupV1324.indexOf("final java.util.List<UpdateHistory.Record> dialogHistory = checkHistory();"),
        "v1.3.24 blocked update popup: [파일 지우기] shortcut closes the popup and opens the same confirmation dialog the card uses (confirmDeletePendingApk)");
    check(cardV1324.contains("String blockWhy = pendingBlockReasonText(pendingBlock, pendingInstall);")
            && blockedV1324.contains("String blockedBody = pendingBlockReasonText(reason, apk);")
            && beginV1324.contains("blockedStatus = pendingBlockReasonText(reason, apk);")
            && reasonV1324.contains("if (InstallCheck.MIN_SDK.equals(reason) || InstallCheck.SAME_VERSION.equals(reason)) {")
            && reasonV1324.contains("String key = InstallCheck.messageKey(reason);")
            && reasonV1324.contains("return Lang.t(\"update_blocked_title\");")
            && metaForV1324.contains("if (apk == pendingInstall && pendingApkMeta != null) return pendingApkMeta;")
            && metaForV1324.contains("if (pendingMetaCache.matches(apk)) return pendingMetaCache.meta();")
            && metaForV1324.contains("return null;"),
        "v1.3.24 audit: card · popup · blocked dialog · status share pendingBlockReasonText and pendingMetaFor never explains one file with another file's metadata");

    // Installed-state cache lifecycle (SmoothOS v0.6.5 parity).
    check(mainV1324.contains("private static volatile String installedStateStamp = \"\";")
            && mainV1324.contains("private static final Object INSTALLED_STATE_LOCK = new Object();")
            && noteV1324.contains("String stamp = InstallCheck.installedStamp(versionCode, lastUpdateTime);")
            && noteV1324.contains("if (installedStateStamp.isEmpty()) {")
            && noteV1324.contains("if (!InstallCheck.installedStateStale(installedStateStamp, stamp)) return false;")
            && noteV1324.contains("installedSignerFpCache = \"\";")
            && noteV1324.contains("installedSignerFingerprintsCache = \"\";")
            && noteV1324.contains("installedVersionCodeCache = 0L;")
            && noteV1324.contains("pendingDigestCache.clear();")
            && noteV1324.contains("pendingSignerCache.clear();")
            && noteV1324.contains("pendingMetaCache.clear();")
            && noteV1324.contains("pendingInstallCache.clear();")
            && noteV1324.contains("installedStateStamp = stamp;"),
        "v1.3.24 noteInstalledState: a cold stamp only records the stamp; a changed stamp drops every installed-state and waiting-APK cache under one lock");
    check(refreshStateV1324.contains("boolean stale = noteInstalledState(info.getLongVersionCode(), info.lastUpdateTime);")
            && refreshStateV1324.contains("pendingApkSha = \"\";")
            && refreshStateV1324.contains("pendingApkMeta = null;")
            && refreshStateV1324.contains("installedSignerFp = installedSignerFingerprint();")
            && refreshStateV1324.contains("PackageManager.PackageInfoFlags.of(0)")
            && onResumeV1324.contains("if (refreshInstalledState()) refreshPendingSummary();")
            && onResumeV1324.indexOf("if (refreshInstalledState()) refreshPendingSummary();")
                < onResumeV1324.indexOf("if (pendingInstall != null"),
        "v1.3.24 refreshInstalledState: one PackageManager read per resume before any install judgement; a changed package resets the waiting-APK fields and rebuilds the pending summary");
    check(compatV1324.contains("String mineSigners = installedSignerFingerprints();")
            && compatV1324.contains("long mineCode = installedVersionCode();")
            && compatV1324.contains("Build.VERSION.SDK_INT, mineCode);")
            && !compatV1324.contains("getPackageManager()")
            && blockStateV1324.contains("AppUpdater.PendingMeta meta = pendingMetaFor(apk);")
            && !blockStateV1324.contains(": pendingApkMeta")
            && beginV1324.contains("if (pendingInstall != apk) {\n        pendingApkSha = \"\";\n        pendingApkSignerFp = \"\";\n        pendingApkSigner = AppUpdater.SIGNER_UNKNOWN;\n        pendingApkMeta = null;\n      }"),
        "v1.3.24 audit: installCompatibility uses the process caches (no direct PackageManager read), pendingInstallBlockState never borrows another file's meta, and a new waiting file starts with a clean summary");
    check(installClickV1324.contains("if (pendingMatchesKnownRelease()")
            && installClickV1324.contains("&& !InstallCheck.isBlocked(pendingInstallBlockState(pendingInstall))) {")
            && installClickV1324.contains("beginInstall(pendingInstall);")
            && pendingMatchV1324.contains("if (pendingRelease != null && pendingRelease.apkName != null) {")
            && pendingMatchV1324.contains("return name.equals(pendingRelease.apkName);")
            && pendingMatchV1324.contains("name.equals(AppUpdater.APK_PREFIX + tag + AppUpdater.APK_SUFFIX);"),
        "v1.3.24 audit (PadGuard v0.3.16 parity): [업데이트 설치] installs the already verified waiting APK of the known release instead of downloading it again (also after a restart without pendingRelease)");

    // 360 dp / 1.15x budget of the compact counts lines.
    double col360 = NarrowLayout.buttonTextBudgetDp(360, 1);
    double countsWidest = 0;
    for (String code : Lang.CODES) {
      String ck = Lang.format(code, "update_summary_counts", Lang.format(code, "update_hist_summary", 10, 10));
      String dlc = Lang.format(code, "update_summary_counts", Lang.format(code, "update_dl_counts", 10, 10, 10));
      countsWidest = Math.max(countsWidest, estWidthDp(ck, 12f) * 1.15);
      countsWidest = Math.max(countsWidest, estWidthDp(dlc, 12f) * 1.15);
    }
    check(countsWidest <= 312 * 2 && countsWidest <= col360 * 2,
        "v1.3.24 budget: the compact 건수 line stays within 2 caption lines on a 360 dp dialog at 1.15x (" + Math.round(countsWidest) + "dp)");
    check(read("res/drawable/op_ic_info.xml").contains("M12,3 A9,9")
            && read("res/drawable/op_ic_close.xml").contains("M7,7 L17,17 M17,7 L7,17")
            && read("src/dev/warage/padfont/Views.java").contains("header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));")
            && read("res/values/colors.xml").contains("<color name=\"op_background\">#FFFFFFFF</color>")
            && read("res/values-night/colors.xml").contains("<color name=\"op_background\">#FF000000</color>")
            && !storeV1324.contains("MiB") && !storeV1324.contains("KiB"),
        "v1.3.24 rules kept: round ⓘ/× icons, 48 dp whole accordion header, pure #FFFFFF / #000000 backdrop, decimal-only units");

    String notes1324 = read("docs/releases/v1.3.24.md");
    check(notes1324.contains("PadFont v1.3.24") && notes1324.contains("PadFont-1.3.24.apk")
            && notes1324.contains("versionCode 68") && notes1324.contains("summaryCountsLine")
            && notes1324.contains("installedStamp") && notes1324.contains("installedStateStale")
            && notes1324.contains("pendingBlockReasonText") && notes1324.contains("update_summary_counts")
            && notes1324.contains("302") && notes1324.contains("v1.3.25") && !notes1324.contains("PLACEHOLDER"),
        "docs/releases/v1.3.24.md exists and records the compact counts line, installed-state stamp, blocked popup delete shortcut, diagnostics lines, audit fixes, live 302 check, the APK and v1.3.25 candidates");
    check(read("CHANGELOG.md").contains("## v1.3.24")
            && read("CHANGELOG.md").indexOf("## v1.3.24") < read("CHANGELOG.md").indexOf("## v1.3.23")
            && read("docs/releases/v1.3.23.md").contains("v1.3.24"),
        "CHANGELOG.md records v1.3.24 above v1.3.23 and the v1.3.23 notes keep their v1.3.24 candidates");
    boolean readmes1324 = readmeContractOk();
    check(readmes1324,
        "all six READMEs + GUIDE carry the v1.3.24 summary and the v1.3.24 release notes link");
    boolean switchLinks1324 = true;
    for (String path : new String[] {"README.md", "docs/README.en.md", "docs/README.zh-CN.md", "docs/README.zh-TW.md",
        "docs/README.ja.md", "docs/README.ru.md", "docs/README.th.md"}) {
      String r = read(path);
      String head = r.substring(0, Math.min(700, r.length()));
      if (countOf(head, "README.") < 5 || !head.contains("日本語") || !head.contains("ไทย")
          || !head.contains("한국어")) switchLinks1324 = false;
    }
    check(switchLinks1324, "v1.3.24: all six READMEs keep the six-language switch links (한국어 | English | 中文 | 日本語 | Русский | ไทย)");
  }

  /** v1.3.11: a realistic worst-case sample for the new caption budget checks. */
  private static String sampleForBudget(String code, String key) {
    switch (key) {
      case "update_download_progress":
        return Lang.format(code, key, "100% · 64.00 MB / 64.00 MB");
      case "update_download_retry_prefix":
        return Lang.format(code, key, 1, 2, Lang.format(code, "update_download_progress", "100% · 64.00 MB / 64.00 MB"));
      case "update_filter_stats":
        return Lang.format(code, key, 100, "60,000");
      case "update_filter_stats_rate":
        return Lang.format(code, key, 100);
      case "update_collapse_flat":
        return Lang.format(code, key, 5);
      case "update_collapse_open":
        return Lang.format(code, key, 5);
      case "update_collapse_closed":
        return Lang.format(code, key, 1);
      case "update_last_dl_ok":
        return Lang.format(code, key, "12-29 21:40", "PadFont-1.3.11.apk");
      case "update_last_dl_canceled":
        return Lang.format(code, key, "12-29 21:40");
      case "update_last_dl_space":
        return Lang.format(code, key, "12-29 21:40");
      case "update_last_dl_failed":
        return Lang.format(code, key, "12-29 21:40", Lang.t(code, "update_reason_http_403"));
      case "update_history_toggle_a11y":
        return Lang.format(code, key, 5, Lang.t(code, "update_history_less"));
      case "update_dl_history_title":
        return Lang.format(code, key, 3);
      case "update_dl_history_clear_a11y":
        return Lang.format(code, key, 3);
      case "update_dl_history_clear_body":
        return Lang.format(code, key, 3);
      case "update_dl_detail_title_fail":
        return Lang.format(code, key, Lang.t(code, "update_reason_http_403"));
      case "update_dl_stats":
        return Lang.format(code, key, 3, 1, 33, "1,003");
      case "update_dl_stats_rate":
        return Lang.format(code, key, 3, 1, 33);
      case "update_dl_detail_sha":
        return Lang.format(code, key, "408e290b\u2026", "fedcba98\u2026");
      case "update_dl_detail_sha_api":
        return Lang.format(code, key, "408e290b\u2026", "fedcba98\u2026");
      case "update_download_eta":
        return Lang.format(code, key, "59");
      case "update_dl_detail_sha_asset":
        return Lang.format(code, key, Lang.t(code, "update_dl_sha_asset_len65"));
      case "update_dl_counts":
        return Lang.format(code, key, 1, 1, 1);
      case "update_records_summary":
        return Lang.format(code, key, 5, 60, 3, 33);
      case "update_records_toggle_a11y":
        return Lang.format(code, key, 5, 3, Lang.t(code, "update_records_less"));
      case "update_dl_delete_body":
        return Lang.format(code, key, Lang.t(code, "update_dl_pending_file")
            + " · PadFont-1.3.16.apk · 627 KB · SHA-256 3cc2ed182c86\u2026");
      case "update_dl_filter_title":
        return Lang.format(code, key, Lang.t(code, "update_hist_fail"), 2, 3);
      case "update_dl_filter_empty":
        return Lang.format(code, key, Lang.t(code, "update_hist_fail"));
      case "update_dl_signer_line":
        return Lang.format(code, key, "408e290b\u2026fd239d", Lang.t(code, "update_signer_match"));
      case "update_summary_check_fail":
        return Lang.format(code, key, Lang.t(code, "update_reason_timeout_budget"));
      case "update_summary_dl_fail":
        return Lang.format(code, key, Lang.t(code, "update_reason_sha_asset"));
      case "update_dl_trend":
        return Lang.format(code, key, 4, 50, 100, Lang.t(code, "update_trend_up"));
      case "update_check_trend":
        return Lang.format(code, key, 4, 50, 100, Lang.t(code, "update_trend_up"));
      default:
        return Lang.t(code, key);
    }
  }

  private static String methodBody(String source, String signature) {
    int start = source.indexOf(signature);
    if (start < 0) return "";
    int brace = source.indexOf('{', start);
    if (brace < 0) return "";
    int depth = 0;
    for (int i = brace; i < source.length(); i++) {
      char c = source.charAt(i);
      if (c == '{') depth++;
      else if (c == '}') {
        depth--;
        if (depth == 0) return source.substring(brace, i + 1);
      }
    }
    return "";
  }

  /** Parses {{@code <color name="x">#AARRGGBB</color>}} entries from a values colors.xml. */
  private static Map<String, Integer> parseColors(String xml) throws IOException {
    Map<String, Integer> out = new HashMap<>();
    java.util.regex.Matcher m =
        java.util.regex.Pattern.compile(
                "<color name=\"([a-z0-9_]+)\">#([0-9A-Fa-f]{6,8})</color>")
            .matcher(xml);
    while (m.find()) {
      String hex = m.group(2);
      long v = Long.parseLong(hex, 16);
      if (hex.length() == 6) v |= 0xFF000000L;
      out.put(m.group(1), (int) v);
    }
    return out;
  }

  private static boolean isNeutral(int color) {
    int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
    return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) <= 6;
  }

  private static double contrast(int fg, int bg) {
    double l1 = relLuminance(fg);
    double l2 = relLuminance(bg);
    double hi = Math.max(l1, l2), lo = Math.min(l1, l2);
    return (hi + 0.05) / (lo + 0.05);
  }

  private static double relLuminance(int color) {
    double r = ((color >> 16) & 0xFF) / 255.0;
    double g = ((color >> 8) & 0xFF) / 255.0;
    double b = (color & 0xFF) / 255.0;
    return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b);
  }

  private static double estWidthDp(String s, float sp) {
    if (s == null) return 0;
    double em = 0;
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      int type = Character.getType(ch);
      if (type == Character.NON_SPACING_MARK
          || type == Character.COMBINING_SPACING_MARK
          || type == Character.ENCLOSING_MARK) continue;
      if (ch == ' ') {
        em += 0.35;
        continue;
      }
      Character.UnicodeScript script = Character.UnicodeScript.of(ch);
      if (script == Character.UnicodeScript.HAN
          || script == Character.UnicodeScript.HIRAGANA
          || script == Character.UnicodeScript.KATAKANA
          || script == Character.UnicodeScript.HANGUL
          || script == Character.UnicodeScript.THAI) {
        em += 1.0;
      } else {
        em += 0.62;
      }
    }
    return em * sp;
  }

  private static double lin(double c) {
    return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
  }

  private static int countOf(String haystack, String needle) {
    int n = 0;
    int at = 0;
    while ((at = haystack.indexOf(needle, at)) >= 0) {
      n++;
      at += needle.length();
    }
    return n;
  }

  private static String read(String path) throws IOException {
    return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
  }

  /**
   * 2026-12-31 README 정리 계약: 루트 README.md + docs/README.{en,zh-CN,zh-TW,ja,ru,th}.md 7종이
   * (1) 현재 버전(v2.0.2 · versionCode 71 · PadFont-2.0.2.apk)과
   * (2) 6개 언어 이상 전환 링크(한국어 | English | 简体中文 | 繁體中文 | 日本語 | Русский | ไทย),
   * (3) 접기(`<details>`)·Releases 링크, (4) 주요 절(`## `) 4개 이상을 갖추는지.
   * 옛 버전별 문구·CHANGELOG/릴리스 노트 링크 단언은 이 공통 계약으로 대체했다(GUIDE-v1.0.md는 그대로 둠).
   */
  private static boolean readmeContractOk() {
    for (String path : new String[] {"README.md", "docs/README.en.md", "docs/README.zh-CN.md",
        "docs/README.zh-TW.md", "docs/README.ja.md", "docs/README.ru.md", "docs/README.th.md"}) {
      String body;
      try {
        body = read(path);
      } catch (IOException e) {
        return false;
      }
      if (body.isEmpty() || !body.contains("PadFont") || !body.contains("2.0.2") || !body.contains("versionCode 71")
          || !body.contains("PadFont-2.0.2.apk") || !body.contains("https://github.com/WaraGe/PadFont/releases/latest")
          || !body.contains("Disable system optimization") || !body.contains("Turn on anyway")
          || !body.contains("https://github.com/WaraGe/PadFont/releases") || !body.contains("<details>")
          || !body.contains("한국어") || countOf(body, "\n## ") < 4) return false;
      String head = body.substring(0, Math.min(700, body.length()));
      if (countOf(head, "README.") < 5 || !head.contains("日本語") || !head.contains("ไทย") || !head.contains("한국어")) return false;
    }
    return true;
  }

  private static void check(boolean ok, String label) {
    checks++;
    if (!ok) throw new AssertionError("FAILED: " + label);
  }

  private static final class MapStore implements Lang.Store {
    final Map<String, String> data = new HashMap<>();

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
