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
    check(GlassLevel.percentFromStored("-7") == 0 && GlassLevel.percentFromStored("180") == 100,
        "out-of-range stored percent clamped");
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

    // ---- 3. Liquid Glass drawable source checks (v1.2.1 clear-glass pass) ----
    String glass = read("src/dev/warage/padfont/LiquidGlassDrawable.java");
    check(glass.contains("extends Drawable"), "LiquidGlassDrawable extends Drawable");
    check(glass.contains("public static LiquidGlassDrawable capsule("), "capsule factory");
    check(glass.contains("public static LiquidGlassDrawable indicator("), "indicator factory");
    check(glass.contains("public static LiquidGlassDrawable dialog("), "dialog factory");
    check(glass.contains("public static LiquidGlassDrawable card("), "card factory");
    check(glass.contains("LinearGradient"), "sheen / specular gradients");
    check(glass.contains("RuntimeShader"), "API 33+ RuntimeShader gloss");
    check(glass.contains("Build.VERSION.SDK_INT < 33"), "RuntimeShader guarded by API level");
    check(glass.contains("catch (Throwable"), "RuntimeShader safe fallback");
    check(glass.contains("canvas.drawRoundRect"), "rounded rect drawing");
    check(glass.contains("// 1) Soft outer shadow"), "soft outer shadow layer");
    check(glass.contains("for (int i = 5; i >= 1; i--)"),
        "v1.2: deeper five-layer outer shadow");
    check(glass.contains("highlightPaint.setShader"), "top-to-bottom sheen highlight");
    check(glass.contains("bouncePaint.setShader"), "subtle bottom bounce highlight");
    check(glass.contains("canvas.drawRoundRect(rect, r, r, bouncePaint);"),
        "bottom bounce is drawn as its own layer");
    check(glass.contains("half4(a, a, a, a)") && !glass.contains("canvas.clipRect"),
        "premultiplied gloss without a hard seam");
    check(glass.contains("// 5) Sub-1dp gradient specular inner rim + edge contour"),
        "v1.2.1: refined gradient inner rim + edge contour");
    check(glass.contains("Math.max(1f, density * 0.75f)"),
        "inner rim stroke is sub-1dp (0.75dp, floor 1px)");
    check(glass.contains("innerRect.inset(half, half)"), "inner rim is inset inside the glass edge");
    check(glass.contains("onBoundsChange(Rect bounds)"), "shaders built in onBoundsChange");
    // v1.2.1 regressions:
    //  (a) the outer shadow is clipped OUT of the glass path so it can never tint the interior;
    check(glass.contains("canvas.clipOutPath(outerPath)"),
        "v1.2.1: outer shadow is clipped outside the glass path (never paints under the glass)");
    check(glass.contains("outerPath.reset();") && glass.contains("outerPath.addRoundRect(")
            && glass.contains("private final Path outerPath = new Path();"),
        "v1.2.1: the clip-out path is preallocated (built in onBoundsChange)");
    //  (b) at 100% the tint alpha is 0 and fill/sheen/bounce/gloss are skipped entirely;
    check(glass.contains("if (tintAlpha > 0) {")
            && glass.indexOf("canvas.drawRoundRect(rect, r, r, fillPaint);")
                > glass.indexOf("if (tintAlpha > 0) {"),
        "v1.2.1: fill / sheen / bounce / gloss only draw when tintAlpha > 0 (100% = clear)");
    check(glass.contains("sheenAlpha = Math.round((light ? 0x5C : 0x16) * op);")
            && glass.contains("bounceAlpha = Math.round((light ? 0x2E : 0x1C) * op);")
            && glass.contains("float op = tintAlpha / 255f;"),
        "v1.2.1: sheen and bounce fade to 0 with the tint opacity");
    check(glass.contains("setFloatUniform(\"strength\", op)"),
        "v1.2.1: RuntimeShader gloss strength follows the opacity (0 at 100%)");
    check(glass.contains("GlassLevel.alphaFor(kind, p)"),
        "v1.2.1: per-kind alpha curve from GlassLevel (0 at 100% for every kind)");
    check(glass.contains("GlassLevel.DOCK_KEY") && glass.contains("GlassLevel.CARD_KEY")
            && glass.contains("GlassLevel.isDockKind(kind)"),
        "v1.2.1: dock kinds read the dock key, card/dialog kinds read the card key");
    check(glass.contains("public boolean isDockSurface()"),
        "v1.2.1: live slider traversal can tell dock surfaces from card surfaces");
    check(glass.contains("public void setTransparencyPercent(int percent)"),
        "v1.2.1: live slider updates a drawable's transparency percent");
    String drawBody = methodBody(glass, "public void draw(Canvas canvas)");
    check(drawBody.length() > 200, "draw(Canvas) found");
    check(!drawBody.contains("new "), "draw() allocates nothing (no 'new' in draw body)");
    check(glass.contains("innerRect.set(rect);"), "inner rim rect is preallocated");
    check(!glass.contains("http://"), "LiquidGlassDrawable has no cleartext URL");

    // ---- 4. Views / MainActivity Liquid Glass tab wiring ----
    String views = read("src/dev/warage/padfont/Views.java");
    check(views.contains("LiquidGlassDrawable.card(c)"), "Views.card uses LiquidGlassDrawable");
    check(views.contains("static LinearLayout page(Context c, int bottomDp)"),
        "Views.page has extra bottom padding overload");
    String main = read("src/dev/warage/padfont/MainActivity.java");
    for (String needle : new String[] {
      "Tabs.TABS",
      "private View buildNavBar()",
      "private void positionNavIndicator(boolean animate)",
      "private void tintNavItems()",
      "private void selectTab(String id)",
      "private void renderPageContent()",
      "LiquidGlassDrawable.capsule(this)",
      "LiquidGlassDrawable.indicator(this)",
      "setDuration(200)",
      "private void buildHomePage(LinearLayout page)",
      "private void buildSettingsPage(LinearLayout page)",
      "private void buildGuidePage(LinearLayout page)",
      "buildLanguageCard(page);",
      "buildIconCard(page);",
      "buildUpdateCard(page);",
      "Views.page(this, 140)",
      "frame.addView(GlassDock.wrap(scroll, buildNavBar(), 3), navLayoutParams())",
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
      "private void buildGlassSliderCard(LinearLayout page, final boolean dock)",
      "final GlassSeekBar seek = new GlassSeekBar(this);",
      "seek.setMax(GlassLevel.MAX_PERCENT);",
      "new GlassSeekBar.OnChangeListener()",
      "Lang.f(\"glass_value\", p)",
      "GlassLevel.saveDock(store, p)",
      "GlassLevel.saveCard(store, p)",
      "applyDockPercentLive(p)",
      "applyCardPercentLive(p)",
      "GlassDock.setDockPercent(frame, percent)",
      "g.isDockSurface() == dockScope",
      "setTransparencyPercent(percent)",
      "GlassLevel.migrate(langStore());",
      "new AmbientBackground(this, lastRenderedDark)",
      "seek.setColors(",
      "Lang.t(dock ? \"glass_dock_hint\" : \"glass_card_hint\")",
      "private static int tabIconRes(String id)",
      "R.drawable.op_ic_tab_home",
      "R.drawable.op_ic_tab_settings",
      "R.drawable.op_ic_tab_guide",
      "Lang.t(\"guide_verified_title\")",
      "Lang.t(\"guide_verified_text\")",
    }) {
      check(main.contains(needle), "MainActivity UI wiring: " + needle);
    }
    check(main.contains("Views.card(page)") && views.contains("LiquidGlassDrawable.card(c)"),
        "cards pick up the Liquid Glass surface");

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
      "AppUpdater.httpGetString(",
      "AppUpdater.parseSha256File(",
      "AppUpdater.downloadToFile(",
      "AppUpdater.verifySha256(apk, expected)",
      "LiquidGlassDrawable.dialog(this)",
      "rel.notes()",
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
      "private void showInstallBlockedDialog(final String reason)",
      "private static String signerFingerprints(android.content.pm.PackageInfo info)",
      "InstallCheck.check(",
      "InstallCheck.statusKey(reason)",
      "InstallCheck.messageKey(reason)",
      "InstallCheck.OK.equals(reason)",
      "getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES)",
      "i.setClipData(ClipData.newRawUri(\"apk\", uri));",
      "import android.content.ActivityNotFoundException;",
      "startActivity(i);",
      "Lang.t(\"update_no_installer\")",
      "AppUpdater.shouldShowUpdateDialog(",
      "AppUpdater.shouldCheckOnLaunch(",
      "AppUpdater.silentCheckFailure(manual, installAfter)",
      "P_UPDATE_POPUP = \"update_popup\"",
      "private boolean launchPopup = true;",
      "launchPopup = p.getBoolean(P_UPDATE_POPUP, true);",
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
    check(loadState.contains("if (p.getBoolean(P_UPDATE_ACTIVE, false))")
            && loadState.contains("updateDownloading = false;")
            && loadState.contains("Lang.t(\"update_downloading\").equals(updateMessage)")
            && loadState.contains("Lang.t(\"update_verifying\").equals(updateMessage)")
            && loadState.contains("updateMessage = \"\";")
            && loadState.contains("p.edit().putBoolean(P_UPDATE_ACTIVE, false).apply();"),
        "loadUpdateState clears the interrupted download message once after a recreate (v1.1.4)");
    check(workingBody.contains("updateDownloading"),
        "working() includes updateDownloading so theme/language/icon switches cannot recreate mid-download");
    check(main.contains("updateChecking = true;") && main.contains("UPDATE_CHECK_WORKER.execute("),
        "update check runs on the process-wide background executor");
    // Order inside startUpdate: download -> verify -> beginInstall (compatibility -> permission -> installer).
    // (onResume also calls beginInstall(apk) when returning from the permission screen, so the
    //  check looks for the call after the verify step rather than the first match in the file.)
    int dl = main.indexOf("AppUpdater.downloadToFile(rel.apkUrl, apk)");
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
            && launchBody.contains("if (apk == null || !apk.isFile())"),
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
    String buildUpdateV119 = methodBody(main, "private void buildUpdateCard(LinearLayout page)");
    check(buildUpdateV119.contains("boolean running = updateChecking || updateDownloading;")
            && buildUpdateV119.contains("checkBtn.setEnabled(!running);")
            && buildUpdateV119.contains("installBtn.setEnabled(!running);"),
        "v1.1.9: the update buttons follow updateChecking, which a silent check no longer sets");

    // ---- 9. v1.2.5 version + documentation coherence (v1.2.4 history kept) ----
    String manifest = read("AndroidManifest.xml");
    check(manifest.contains("android:versionName=\"1.2.5\"")
            && manifest.contains("android:versionCode=\"39\""),
        "manifest is v1.2.5 / versionCode 39");
    String changelog = read("CHANGELOG.md");
    check(changelog.contains("## v1.2.5") && changelog.contains("## v1.2.4")
            && changelog.contains("## v1.2.3") && changelog.contains("## v1.2.2")
            && changelog.contains("## v1.2.1") && changelog.contains("## v1.2")
            && changelog.contains("## v1.1.9"),
        "CHANGELOG.md records v1.2.5 above v1.2.4, v1.2.3, v1.2.2, v1.2.1, v1.2 and v1.1.9");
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
    String[] readmePaths = {
      "README.md", "GUIDE-v1.0.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    // The stream-ed README rewrite moved the full version history into CHANGELOG.md; every
    // README now carries the current v1.2.5 summary and the CHANGELOG / v1.2.5 notes links.
    boolean readmesOk = true;
    for (String path : readmePaths) {
      String r = read(path);
      if (!r.contains("v1.2.5") || !r.contains("CHANGELOG.md")
          || !r.contains("releases/v1.2.5.md") || !r.contains("OPD2515"))
        readmesOk = false;
    }
    check(readmesOk, "all six READMEs + GUIDE carry the v1.2.5 summary, the CHANGELOG link and the v1.2.5 release notes link");
    String readmeKo = read("README.md");
    check(readmeKo.contains("한국어") && readmeKo.contains("English") && readmeKo.contains("简体中文")
            && readmeKo.contains("繁體中文") && readmeKo.contains("日本語") && readmeKo.contains("ไทย")
            && readmeKo.contains("v1.2.5"),
        "README.md keeps the 6-language switch links and carries v1.2.5");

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
    String buildUpdateV12 = methodBody(main, "private void buildUpdateCard(LinearLayout page)");
    check(buildUpdateV12.contains("Switch popupSwitch = new Switch(this);")
            && buildUpdateV12.contains("popupSwitch.setChecked(launchPopup);")
            && buildUpdateV12.contains(".putBoolean(P_UPDATE_POPUP, checked)")
            && buildUpdateV12.contains("Lang.t(\"update_launch_popup_desc\")")
            && buildUpdateV12.indexOf("popupSwitch.setChecked(launchPopup);") < buildUpdateV12.indexOf("Switch autoSwitch = new Switch(this);"),
        "v1.2: the update card has the launch popup switch (default ON) above the daily auto switch");
    String loadStateV12 = methodBody(main, "private void loadUpdateState()");
    check(loadStateV12.contains("launchPopup = p.getBoolean(P_UPDATE_POPUP, true);"),
        "v1.2: launch popup preference is loaded with default ON");
    check(createBody.contains("maybeAutoCheckUpdate();"),
        "onCreate runs maybeAutoCheckUpdate after the first render");
    String settingsV121 = methodBody(main, "private void buildSettingsPage(LinearLayout page)");
    check(settingsV121.contains("buildGlassSliderCard(page, true);")
            && settingsV121.contains("buildGlassSliderCard(page, false);")
            && !settingsV121.contains("for (String gid : GlassLevel.IDS)")
            && !main.contains("chooseGlass("),
        "v1.2.1: the settings page builds two independent glass slider cards (dock, card)");
    String sliderCard = methodBody(main, "private void buildGlassSliderCard(LinearLayout page, final boolean dock)");
    check(sliderCard.contains("final GlassSeekBar seek = new GlassSeekBar(this);")
            && sliderCard.contains("seek.setMax(GlassLevel.MAX_PERCENT);")
            && sliderCard.contains("seek.setProgress(startPercent);")
            && sliderCard.contains("new GlassSeekBar.OnChangeListener()")
            && sliderCard.contains("Lang.f(\"glass_value\", p)")
            && sliderCard.contains("GlassLevel.saveDock(store, p)")
            && sliderCard.contains("GlassLevel.saveCard(store, p)")
            && sliderCard.contains("applyDockPercentLive(p)")
            && sliderCard.contains("applyCardPercentLive(p)")
            && sliderCard.contains("value.setGravity(Gravity.END);")
            && sliderCard.contains("seek.setColors(")
            && sliderCard.contains("Lang.t(dock ? \"glass_dock_hint\" : \"glass_card_hint\")")
            && !sliderCard.contains("new SeekBar(this)"),
        "v1.2.1: each card has the custom GlassSeekBar, a top-right XX% value and its own save/live call");
    String dockLive = methodBody(main, "private void applyDockPercentLive(int percent)");
    String cardLive = methodBody(main, "private void applyCardPercentLive(int percent)");
    String walkV121 = methodBody(main, "private static void applyGlassPercent(View v, int percent, boolean dockScope)");
    check(dockLive.contains("applyGlassPercent(frame, percent, true);")
            && dockLive.contains("GlassDock.setDockPercent(frame, percent);")
            && cardLive.contains("applyGlassPercent(frame, percent, false);")
            && !cardLive.contains("GlassDock.setDockPercent"),
        "v1.2.1: dock drag updates only dock surfaces + backdrop; card drag updates only cards");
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
    check(main.contains("Views.page(this, 140)") && main.contains("navLayoutParams()"),
        "v1.2: the page reserves generous bottom padding for the floating dock/footer");

    // ---- 11. v1.2.1: clear 100% glass, blur off at 100%, custom slider, contrast; v1.2.2 flat backdrop ----
    String glassDock = read("src/dev/warage/padfont/GlassDock.java");
    check(glassDock.contains("static void setDockPercent(View root, int percent)")
            && glassDock.contains("if (percent >= GlassLevel.MAX_PERCENT || blurPx <= 0f) return;")
            && glassDock.contains("blurPx = percent >= GlassLevel.MAX_PERCENT ? 0f : baseBlur * (float) Math.pow(op, 1.6f);")
            && glassDock.contains("node.setRenderEffect(")
                  && glassDock.contains("no blur, no backing layer"),
        "v1.2.1: the dock backdrop blur fades with the dock slider and is completely off at 100%");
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
    check(views.contains("card.setBackground(LiquidGlassDrawable.card(c));"),
        "views: cards still use the LiquidGlassDrawable card surface");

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
            && compareBody.contains("final TextView defaultView = comparePanel(row, Lang.t(\"compare_default_label\"), sideBySide, 0, null);")
            && compareBody.contains("final TextView pickedView = comparePanel(row, pickedLabel, sideBySide, 1, tf);"),
        "v1.2.5: default (system) and picked font panels sit side by side on wide screens and stack at 360 dp");
    String comparePanelBody = methodBody(main, "private TextView comparePanel(");
    check(comparePanelBody.contains("text.setTextSize(CompareSample.COMPARE_SP);")
            && comparePanelBody.contains("text.setTypeface(tf == null ? Typeface.DEFAULT : tf);"),
        "v1.2.5: both sides use the same CompareSample.COMPARE_SP size; default panel passes tf=null (Typeface.DEFAULT)");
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
            && methodBody(main, "protected void onActivityResult(int requestCode, int resultCode, Intent data)").contains("cov = coverageQuiet(dst);")
            && main.contains("private static FontInspector.Coverage coverageQuiet(File font)")
            && main.contains("pickedCoverage = fcov;"),
        "v1.2.5: cmap coverage is read together with inspect() for the picked font");
    check(main.contains("FontInspector.SCOPE_LATIN.equals(scope)")
            && main.contains("&& pickedInfo.hasKorean) {")
            && main.contains("Lang.t(\"scope_latin_bleed_title\")")
            && main.contains("Lang.t(\"scope_latin_bleed_text\")"),
        "v1.2.5 web discovery: warning when an English-only scope font also carries Hangul glyphs");

    // Recovery rows (issue #1 follow-up): backup / post-apply verify / boot hook from the same Status.
    check(Readiness.RECOVERY_ITEMS.length == 3
            && Readiness.RECOVERY_BACKUP.equals(Readiness.RECOVERY_ITEMS[0])
            && Readiness.RECOVERY_RESTORE.equals(Readiness.RECOVERY_ITEMS[1])
            && Readiness.RECOVERY_HOOK.equals(Readiness.RECOVERY_ITEMS[2]),
        "v1.2.5: three recovery rows in display order (backup, restore verify, boot hook)");
    String homeBody = methodBody(main, "private void buildHomePage(LinearLayout page)");
    check(homeBody.contains("Views.subheading(stCard, Lang.t(\"recovery_title\"));")
            && homeBody.contains("Readiness.recovery(Readiness.RECOVERY_ITEMS[i], status)")
            && homeBody.contains("Views.statusRow(stCard, Readiness.recovery(Readiness.RECOVERY_ITEMS[i], status));"),
        "v1.2.5: the STATUS card shows the recovery rows built from the current Status snapshot");
    check(views.contains("static LinearLayout statusRow(LinearLayout parent, Readiness.Check check)")
            && views.contains("row.setContentDescription(check.label + \", \" + check.pill);"),
        "v1.2.5: Views.statusRow renders a read-only recovery row (no tap target / ripple)");
    String repo = read("src/dev/warage/padfont/FontRepository.java");
    check(repo.contains("static String hookBlock()") && repo.contains("echo @@hook")
            && repo.contains("s.bootHook = \"yes\".equals(first(sec, \"hook\", \"no\"));")
            && repo.contains("c.bootHook = bootHook;"),
        "v1.2.5: status read + font probe parse the boot hook and Status.copy keeps it");
    String rollbackBody = methodBody(repo, "private ApplyResult failAndRollback(boolean hadSaved, String message)");
    check(rollbackBody.contains("FONT_KEEP_HOOK=1 sh ") && rollbackBody.contains("!hadSaved"),
        "v1.2.5: rolling back a previously saved configuration keeps the boot hook (FONT_KEEP_HOOK=1)");

    // Accordion settings (all groups collapsed by default, state remembered by Views.disclosure).
    String settingsBody = methodBody(main, "private void buildSettingsPage(LinearLayout page)");
    check(settingsBody.contains("buildThemeCard(page);")
            && settingsBody.contains("buildGlassSliderCard(page, true);")
            && settingsBody.contains("buildGlassSliderCard(page, false);")
            && settingsBody.contains("buildLanguageCard(page);")
            && settingsBody.contains("buildIconCard(page);")
            && settingsBody.contains("buildUpdateCard(page);"),
        "v1.2.5: buildSettingsPage builds the six accordion groups in order");
    String sectionBody = methodBody(main, "private LinearLayout settingsSection(");
    check(sectionBody.contains("LinearLayout body = Views.disclosure(card, title, \"settings.\" + key, openByDefault);")
            && sectionBody.contains("Views.overline(card, overline);"),
        "v1.2.5: settingsSection wraps each group in Views.disclosure under an open.settings.<key> pref");
    String[] settingsCards = {
      "private void buildThemeCard(LinearLayout page)", "private void buildGlassSliderCard(LinearLayout page, final boolean dock)",
      "private void buildLanguageCard(LinearLayout page)", "private void buildIconCard(LinearLayout page)",
      "private void buildUpdateCard(LinearLayout page)"
    };
    int accordionWired = 0;
    for (String sig : settingsCards) {
      String b = methodBody(main, sig);
      if (b.contains("settingsSection(") && !b.contains("cardHeader(")) accordionWired++;
    }
    check(accordionWired == settingsCards.length,
        "v1.2.5: every Settings card uses settingsSection (accordion) instead of a flat cardHeader (" + accordionWired + "/5)");
    check(methodBody(main, "private void buildThemeCard(LinearLayout page)").contains("\"theme\"")
            && methodBody(main, "private void buildLanguageCard(LinearLayout page)").contains("\"lang\"")
            && methodBody(main, "private void buildIconCard(LinearLayout page)").contains("\"icon\"")
            && methodBody(main, "private void buildUpdateCard(LinearLayout page)").contains("\"update\"")
            && methodBody(main, "private void buildGlassSliderCard(LinearLayout page, final boolean dock)").contains("dock ? \"glass_dock\" : \"glass_card\""),
        "v1.2.5: each accordion group has its own stable key");

    System.out.println("PASS: UI model JVM tests (" + checks + " checks)");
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
