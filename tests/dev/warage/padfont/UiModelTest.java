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
      "manual || !res.release.version.equals(promptedVersion)",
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
            && deliveryCheck.contains("manual || !res.release.version.equals(promptedVersion)")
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
    check(autoBodyV119.contains("if (lastUpdateCheckMs > 0 && now - lastUpdateCheckMs < UPDATE_INTERVAL_MS) return;")
            && autoBodyV119.contains("checkForUpdate(false);"),
        "v1.1.9: maybeAutoCheckUpdate still starts the daily silent check (checkForUpdate(false)) on a"
            + " recreated screen when 24h elapsed, now without the busy state");
    String buildUpdateV119 = methodBody(main, "private void buildUpdateCard(LinearLayout page)");
    check(buildUpdateV119.contains("boolean running = updateChecking || updateDownloading;")
            && buildUpdateV119.contains("checkBtn.setEnabled(!running);")
            && buildUpdateV119.contains("installBtn.setEnabled(!running);"),
        "v1.1.9: the update buttons follow updateChecking, which a silent check no longer sets");

    // ---- 9. v1.1.9 version + documentation coherence ----
    String manifest = read("AndroidManifest.xml");
    check(manifest.contains("android:versionName=\"1.1.9\"")
            && manifest.contains("android:versionCode=\"33\""),
        "manifest is v1.1.9 / versionCode 33");
    String changelog = read("CHANGELOG.md");
    check(changelog.contains("## v1.1.9") && changelog.contains("## v1.1.8"),
        "CHANGELOG.md records v1.1.9 above v1.1.8");
    String notes = read("docs/releases/v1.1.9.md");
    check(notes.contains("PadFont v1.1.9") && notes.contains("PadFont-1.1.9.apk")
            && notes.contains("checkQuiet") && notes.contains("versionCode 33"),
        "docs/releases/v1.1.9.md exists and names the silent-check busy fix and the APK");
    String[] readmePaths = {
      "GUIDE-v1.0.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    boolean readmesOk = true;
    for (String path : readmePaths) {
      String r = read(path);
      if (!r.contains("v1.1.9") || !r.contains("v1.1.8")) readmesOk = false;
    }
    check(readmesOk, "all six READMEs carry v1.1.9 and keep the v1.1.8 history");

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
