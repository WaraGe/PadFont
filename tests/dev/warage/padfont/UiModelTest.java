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

    // ---- 2. GlassLevel model ----
    check(GlassLevel.IDS.length == 3, "three glass levels");
    check(Arrays.equals(GlassLevel.IDS, new String[] {"clear", "medium", "dense"}),
        "glass levels clear/medium/dense");
    check(GlassLevel.DEFAULT_ID.equals(GlassLevel.MEDIUM), "default glass level is medium");
    check(GlassLevel.normalize("clear").equals("clear"), "clear normalized");
    check(GlassLevel.normalize("bogus").equals("medium"), "unknown glass level -> medium");
    check(GlassLevel.normalize(null).equals("medium"), "null glass level -> medium");
    check(GlassLevel.indexOf("clear") == 0 && GlassLevel.indexOf("dense") == 2, "glass indexes");
    check(GlassLevel.surfaceAlpha("clear") < GlassLevel.surfaceAlpha("medium"), "clear < medium alpha");
    check(GlassLevel.surfaceAlpha("medium") < GlassLevel.surfaceAlpha("dense"), "medium < dense alpha");
    check(GlassLevel.surfaceAlpha("dense") <= 255 && GlassLevel.surfaceAlpha("clear") > 0,
        "glass alpha in 0..255");
    check(GlassLevel.PREFS.equals("ui") && GlassLevel.KEY.equals("glass"), "glass prefs keys");
    for (int i = 0; i < GlassLevel.IDS.length; i++) {
      String key = GlassLevel.LABEL_KEYS[i];
      check(Lang.hasKey(key), "glass label key exists: " + key);
      for (String code : Lang.CODES) {
        String v = Lang.raw(code, key);
        check(v != null && !v.trim().isEmpty(), code + " glass label non-empty: " + key);
      }
    }
    MapStore store = new MapStore();
    check(GlassLevel.fromStore(store).equals("medium"), "missing stored glass -> medium");
    GlassLevel.save(store, "dense");
    check("dense".equals(store.data.get(GlassLevel.KEY)), "save dence writes key");
    check(GlassLevel.fromStore(store).equals("dense"), "fromStore reads dense");
    GlassLevel.save(store, "bogus");
    check(GlassLevel.fromStore(store).equals("medium"), "save normalizes unknown -> medium");
    check(GlassLevel.fromStore(null).equals("medium"), "null store -> medium");
    GlassLevel.save(null, "clear");
    check(true, "save tolerates null store");
    Lang.setActive("en");
    check("Clear".equals(GlassLevel.labelFor("clear")), "en clear label");
    Lang.setActive("ko");
    check("맑게".equals(GlassLevel.labelFor("clear")), "ko clear label");

    // ---- 3. Liquid Glass drawable source checks ----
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
    check(glass.contains("highlightPaint.setShader"), "top-to-bottom sheen highlight");
    check(glass.contains("half4(a, a, a, a)") && !glass.contains("canvas.clipRect"), "premultiplied gloss without a hard seam");
    check(glass.contains("// 5) 1dp gradient specular border"), "1dp gradient specular border");
    check(glass.contains("setStrokeWidth(Math.max(1f, density))"), "border is 1dp");
    check(glass.contains("onBoundsChange(Rect bounds)"), "shaders built in onBoundsChange");
    String drawBody = methodBody(glass, "public void draw(Canvas canvas)");
    check(drawBody.length() > 200, "draw(Canvas) found");
    check(!drawBody.contains("new "), "draw() allocates nothing (no 'new' in draw body)");
    check(glass.contains("GlassLevel.surfaceAlpha"), "glass transparency follows GlassLevel");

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
      "Views.page(this, 108)",
      "frame.addView(GlassDock.wrap(scroll, buildNavBar(), 3), navLayoutParams())",
      "out.putString(\"tab\", tab);",
      "tab = Tabs.normalize(state.getString(\"tab\"));",
      "private void chooseTheme(boolean dark)",
      "private void chooseGlass(String id)",
      "GlassLevel.fromStore(langStore())",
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
    }) {
      check(main.contains(needle), "MainActivity update wiring: " + needle);
    }
    check(main.contains("updateChecking = true;") && main.contains("updateWorker.submit("),
        "update check runs on a background executor");
    // Order inside startUpdate: download -> verify -> beginInstall (permission -> installer).
    int dl = main.indexOf("AppUpdater.downloadToFile(rel.apkUrl, apk)");
    int verify = main.indexOf("AppUpdater.verifySha256(apk, expected)");
    int install = main.indexOf("beginInstall(apk);");
    check(dl > 0 && verify > dl && install > verify,
        "startUpdate order: download -> SHA-256 verify -> install permission/installer");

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
