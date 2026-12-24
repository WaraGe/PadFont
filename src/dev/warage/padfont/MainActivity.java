// SPDX-License-Identifier: GPL-3.0-only
// PadFont — UI built on the Ember-inspired design system (Views.java), GPL-3.0-only.
package dev.warage.padfont;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single-screen PadFont UI: status card, font picker with live preview, scope selector, apply /
 * restore / soft-reboot actions and a short Shark-en guide. No Xposed, Vector, Zygisk or launcher
 * hooks — only a bind-mount font swap through temporary root (su).
 */
public final class MainActivity extends Activity {
  private static final int REQ_PICK = 4101;
  private static final int MAX_PICKED_BYTES = (int) FontInspector.MAX_FONT_BYTES + 1;

  private final RootRunner root = new RootRunner();
  private final FontRepository repo = new FontRepository(root);
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private final Handler main = new Handler(Looper.getMainLooper());

  private FrameLayout frame;
  private ScrollView scroll;
  /**
   * Scroll offset to carry into the next laid-out ScrollView (recreate(), and renders that run
   * before the rebuilt ScrollView has been measured). Kept until a live ScrollView replaces it:
   * onCreate() renders, then refreshStatus() renders again before that first ScrollView is ever
   * attached, so reading scroll.getScrollY() (always 0 before layout) would drop the offset.
   */
  private int pendingScrollY;

  // ---- UI state ----
  private FontRepository.Status status;
  private boolean statusLoading;
  private String statusReadError;
  private boolean busy;
  private boolean firstResume = true;
  private String busyText = "";
  private String notice;
  private String problem;
  /** Readiness item whose focused re-check is running right now (null when idle). */
  private String checkingItem;
  /** Readiness item whose last check result callout is displayed (null = default callout). */
  private String checkedItem;
  /** Currently selected launcher icon variant id (see IconChoice). */
  private String iconId = IconChoice.DEFAULT_ID;
  /** Last icon-switch failure shown inside the ICON card (null when none). */
  private String iconError;

  // ---- Picked font ----
  private File pickedFile;
  private String pickedName;
  private FontInspector.Info pickedInfo;
  private String pickedError;
  private String scope = FontInspector.SCOPE_ALL;

  private String fontShAsset;

  // ---------------------------------------------------------------- lifecycle

  @Override
  protected void attachBaseContext(Context base) {
    super.attachBaseContext(base);
    applyOverrideConfiguration(ThemePreference.override(base));
  }

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    applyLanguage();
    fontShAsset = readAsset("padfont/font.sh");
    iconId = enabledIconFromPackage();
    if (Build.VERSION.SDK_INT >= 30) {
      getWindow().setDecorFitsSystemWindows(false);
    }
    frame = new FrameLayout(this);
    frame.setBackgroundColor(ink(R.color.op_background));
    if (Build.VERSION.SDK_INT >= 30) {
      frame.setOnApplyWindowInsetsListener(
          (v, insets) -> {
            android.graphics.Insets b =
                insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(b.left, b.top, b.right, b.bottom);
            return insets;
          });
    }
    setContentView(frame);

    if (state != null) restoreState(state);
    render();
    refreshStatus();
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putString("scope", scope);
    out.putString("pickedName", pickedName);
    out.putString("pickedPath", pickedFile == null ? null : pickedFile.getAbsolutePath());
    if (pickedInfo != null) {
      out.putString("infoFormat", pickedInfo.format);
      out.putString("infoFamily", pickedInfo.familyName);
      out.putBoolean("infoWght", pickedInfo.hasWghtAxis);
      out.putBoolean("infoItal", pickedInfo.hasItalAxis);
      out.putBoolean("infoKorean", pickedInfo.hasKorean);
      out.putBoolean("infoLatin", pickedInfo.hasLatin);
      out.putLong("infoSize", pickedInfo.sizeBytes);
    }
    out.putString("notice", notice);
    out.putString("problem", problem);
    out.putString("pickedError", pickedError);
    out.putString("checkedItem", checkedItem);
    out.putString("iconError", iconError);
    out.putInt("scrollY", currentScrollY());
  }

  private void restoreState(Bundle state) {
    String sc = state.getString("scope");
    if (FontInspector.validScope(sc)) scope = sc;
    pickedName = state.getString("pickedName");
    pickedError = state.getString("pickedError");
    iconError = state.getString("iconError");
    pendingScrollY = state.getInt("scrollY", 0);
    notice = state.getString("notice");
    problem = state.getString("problem");
    String ci = state.getString("checkedItem");
    if (Readiness.validItem(ci)) checkedItem = ci;
    String path = state.getString("pickedPath");
    if (path != null) {
      File f = new File(path);
      if (f.isFile()) {
        pickedFile = f;
        String fmt = state.getString("infoFormat");
        if (fmt != null) {
          // Restore the already-inspected metadata immediately (no flicker after a theme toggle /
          // recreation while the worker inspects the cached file again).
          pickedInfo =
              new FontInspector.Info(
                  fmt,
                  state.getString("infoFamily", ""),
                  state.getBoolean("infoWght", false),
                  state.getBoolean("infoItal", false),
                  state.getBoolean("infoKorean", false),
                  state.getBoolean("infoLatin", false),
                  state.getLong("infoSize", f.length()));
        } else {
          worker.submit(
              () -> {
                final FontInspector.Info info;
                final String err;
                try {
                  info = FontInspector.inspect(f);
                  err = null;
                } catch (Exception e) {
                  postUi(
                      () -> {
                        pickedFile = null;
                        pickedError = e.getMessage() == null ? e.toString() : e.getMessage();
                        render();
                      });
                  return;
                }
                postUi(
                    () -> {
                      pickedInfo = info;
                      pickedError = err;
                      render();
                    });
              });
        }
      }
    }
  }

  /**
   * Posts a UI update onto the main thread, dropping it when the activity is already finishing or
   * destroyed (e.g. the user left while a su command was still running). Without this guard the
   * completion dialog could be shown on a dead activity window (BadTokenException).
   */
  private void postUi(Runnable r) {
    main.post(
        () -> {
          if (isDestroyed() || isFinishing()) return;
          r.run();
        });
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (firstResume) {
      firstResume = false;
      return;
    }
    // GUIDE step 1 sends the user to Shark-en / KernelSU and back: without a re-read on return
    // the status card and buttons stay on the old "권한 필요" state until the refresh icon is
    // tapped. Runs after a cancelled picker too; a picked file already set busy in
    // onActivityResult, so this does not race the copy/inspect task.
    if (!busy && !statusLoading && checkingItem == null) refreshStatusQuiet();
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();
    worker.shutdown();
  }

  /**
   * Leaving while a root action (apply / restore / reapply) is still running would destroy this
   * activity while its worker keeps the su script going; reopening PadFont could then start a
   * second apply over the same staging files under /data/adb/padfont. Keep the screen and let the
   * user go back to the home screen (Home keeps the activity alive) until the action finishes.
   */
  @Override
  public void onBackPressed() {
    if (busy) {
      Toast.makeText(this, Lang.t("busy_back_toast"), Toast.LENGTH_SHORT).show();
      return;
    }
    super.onBackPressed();
  }

  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    // In auto mode the UI follows a device locale change; a manual pick stays put.
    applyLanguage();
    render();
  }

  // ---------------------------------------------------------------- language

  private Lang.Store langStore() {
    final SharedPreferences prefs = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    return new Lang.Store() {
      @Override
      public String read(String key, String fallback) {
        try {
          String v = prefs.getString(key, fallback);
          return v == null ? fallback : v;
        } catch (RuntimeException e) {
          return fallback;
        }
      }

      @Override
      public void write(String key, String value) {
        prefs.edit().putString(key, value).apply();
      }
    };
  }

  /** Device locale as a BCP-47 tag (e.g. "ko-KR"); unsupported locales fall back to English. */
  private String deviceLocaleTag() {
    try {
      Locale l = getResources().getConfiguration().getLocales().get(0);
      if (l != null) return l.toLanguageTag();
    } catch (RuntimeException ignored) {
    }
    Locale def = Locale.getDefault();
    return def == null ? "" : def.toLanguageTag();
  }

  /**
   * Applies the stored manual language, or the device locale while the stored value is "system"
   * (auto). Unsupported device locales always fall back to English inside {@link Lang}.
   */
  private void applyLanguage() {
    Lang.setActive(Lang.resolveFrom(langStore(), deviceLocaleTag()));
  }

  /** Saves the picker value and recreates the screen so every string switches immediately. */
  private void chooseLanguage(String value) {
    if (working()) return;
    Lang.Store store = langStore();
    if (Lang.selectedValue(store).equals(value)) return;
    Lang.saveSelection(store, value);
    applyLanguage();
    recreate();
  }

  // ---------------------------------------------------------------- rendering

  private int ink(int res) {
    return getColor(res);
  }

  private void styleSystemBars() {
    boolean dark = ThemePreference.dark(this);
    Window w = getWindow();
    if (Build.VERSION.SDK_INT >= 30) {
      WindowInsetsController c = w.getInsetsController();
      if (c != null) {
        int mask =
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        c.setSystemBarsAppearance(dark ? 0 : mask, mask);
      }
    } else {
      w.setStatusBarColor(ink(R.color.op_background));
      w.setNavigationBarColor(ink(R.color.op_background));
      View d = w.getDecorView();
      int flags =
          View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
      int cur = d.getSystemUiVisibility();
      d.setSystemUiVisibility(dark ? (cur & ~flags) : (cur | flags));
    }
  }

  /** Live ScrollView offset once it is laid out, otherwise the offset still waiting to be applied. */
  private int currentScrollY() {
    if (scroll != null && scroll.getHeight() > 0) return scroll.getScrollY();
    return pendingScrollY;
  }

  private void render() {
    int oldY = currentScrollY();
    pendingScrollY = oldY;
    styleSystemBars();
    frame.removeAllViews();

    LinearLayout shell = new LinearLayout(this);
    shell.setOrientation(LinearLayout.VERTICAL);
    shell.addView(topBar());

    LinearLayout page = Views.page(this);
    buildPage(page);

    scroll = (ScrollView) Views.scroll(page);
    scroll.setBackgroundColor(ink(R.color.op_background));
    shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
    frame.addView(shell, new FrameLayout.LayoutParams(-1, -1));
    final ScrollView target = scroll;
    if (oldY > 0) {
      // ScrollView.scrollTo() clamps to the laid-out height of the view and its child. When this
      // render() runs on an already attached screen (status refresh, quiet refresh, per-item
      // re-check), View.post() executes before the next traversal's measure/layout pass: the
      // rebuilt ScrollView is still 0px tall, so scrollTo() is clamped to 0 and the page jumps to
      // the top. Apply the offset once, right after the new ScrollView's first layout instead —
      // the listener also covers the onCreate()/recreate() path, where it fires at that first
      // traversal after layout.
      target.addOnLayoutChangeListener(
          new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(
                View v,
                int left,
                int top,
                int right,
                int bottom,
                int oldLeft,
                int oldTop,
                int oldRight,
                int oldBottom) {
              target.removeOnLayoutChangeListener(this);
              // A newer render may have replaced this ScrollView before it was laid out; that
              // render registers its own listener, so a stale one must not move the current one.
              if (target == scroll) target.scrollTo(0, oldY);
            }
          });
    }
  }

  private View topBar() {
    LinearLayout bar = new LinearLayout(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    bar.setPadding(Views.dp(this, 16), Views.dp(this, 6), Views.dp(this, 4), 0);
    ImageView logo = new ImageView(this);
    logo.setImageResource(R.drawable.ic_padfont);
    logo.setContentDescription("PadFont");
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(Views.dp(this, 28), Views.dp(this, 28));
    lp.setMargins(0, 0, Views.dp(this, 10), 0);
    bar.addView(logo, lp);
    TextView brand = new TextView(this);
    brand.setText("PadFont");
    brand.setTextSize(Views.TITLE);
    brand.setTypeface(Views.medium());
    brand.setTextColor(ink(R.color.op_text));
    bar.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
    bar.addView(
        Views.iconButton(
            this,
            R.drawable.op_ic_soft_reboot,
            Lang.t("soft_reboot"),
            this::confirmSoftReboot));
    final boolean dark = ThemePreference.dark(this);
    bar.addView(
        Views.iconButton(
            this,
            dark ? R.drawable.op_ic_light_mode : R.drawable.op_ic_dark_mode,
            dark ? Lang.t("theme_to_light") : Lang.t("theme_to_dark"),
            () -> {
              if (working()) return;
              ThemePreference.setDark(this, !dark);
              recreate();
            }));
    return bar;
  }

  private void buildPage(LinearLayout page) {
    View refresh =
        Views.tonalTextButton(
            this,
            Lang.t("refresh"),
            R.drawable.op_ic_refresh,
            Lang.t("refresh_desc"),
            this::onRefreshClick);
    refresh.setEnabled(!working() && !statusLoading);
    refresh.setAlpha((working() || statusLoading) ? 0.5f : 1f);
    Views.header(page, Lang.t("header_title"), Lang.t("app_tagline"), refresh);

    // ---- Card 0: Language (auto = device locale, or one of the six languages) ----
    buildLanguageCard(page);

    // ---- Card 1: Status + readiness checklist (tap a row to re-check it) ----
    LinearLayout stCard = Views.card(page);
    Views.cardHeader(stCard, Lang.t("status_overline"), Lang.t("status_title"), null);
    Readiness.Summary summary = Readiness.overall(status, statusLoading);
    LinearLayout sumRow = new LinearLayout(this);
    sumRow.setOrientation(LinearLayout.HORIZONTAL);
    sumRow.setGravity(Gravity.CENTER_VERTICAL);
    sumRow.setPadding(0, Views.dp(this, 2), 0, Views.dp(this, 4));
    sumRow.addView(Views.levelPill(this, summary.level, summary.badge));
    TextView sumDetail = new TextView(this);
    sumDetail.setText(summary.detail);
    sumDetail.setTextSize(Views.CAPTION);
    sumDetail.setTextColor(ink(R.color.op_text_secondary));
    sumDetail.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams sdp = new LinearLayout.LayoutParams(0, -2, 1);
    sdp.setMargins(Views.dp(this, 10), 0, 0, 0);
    sumRow.addView(sumDetail, sdp);
    stCard.addView(sumRow);
    Views.divider(stCard);
    for (int i = 0; i < Readiness.ITEMS.length; i++) {
      final String item = Readiness.ITEMS[i];
      boolean checking = item.equals(checkingItem);
      Readiness.Check chk = Readiness.evaluate(item, status, checking);
      Views.checkRow(stCard, item, chk, checking, () -> onItemCheckClick(item));
      if (i < Readiness.ITEMS.length - 1) Views.divider(stCard);
    }
    if (statusLoading && status != null) Views.caption(stCard, Lang.t("status_loading"));

    if (checkedItem != null && status != null) {
      addCheckCallout(stCard, Readiness.callout(checkedItem, status));
    }
    boolean needRoot = status != null && !status.rootOk;
    boolean needStorage =
        status != null
            && status.rootOk
            && status.storageKnown
            && (!status.nsenterOk || !status.storageWritable);
    if (needRoot && !Readiness.ITEM_ROOT.equals(checkedItem)) {
      addCheckCallout(stCard, Readiness.callout(Readiness.ITEM_ROOT, status));
    } else if (checkedItem == null && needStorage) {
      addCheckCallout(stCard, Readiness.callout(Readiness.ITEM_STORAGE, status));
    }
    if (status != null && status.lastStatusError()) {
      String detail = status.lastStatus.substring("error:".length()).trim();
      Views.callout(stCard, Views.Tone.WARNING, Lang.t("last_error_title"), detail);
    }
    if (statusReadError != null) {
      Views.callout(stCard, Views.Tone.DANGER, Lang.t("status_read_failed"), statusReadError);
    }

    // ---- Card 2: Font picker + live preview ----
    LinearLayout pickCard = Views.card(page);
    Views.cardHeader(
        pickCard,
        Lang.t("font_overline"),
        Lang.t("font_title"),
        Lang.t("font_summary"));
    if (pickedFile != null && pickedInfo != null) {
      TextView fn = new TextView(this);
      fn.setText(pickedName == null ? Lang.t("picked_font_fallback") : pickedName);
      fn.setTextSize(Views.HEADING - 1);
      fn.setTypeface(Views.medium());
      fn.setTextColor(ink(R.color.op_text));
      fn.setSingleLine(true);
      fn.setEllipsize(TextUtils.TruncateAt.MIDDLE);
      fn.setPadding(0, Views.dp(this, 10), 0, 0);
      pickCard.addView(fn);

      TextView fam = new TextView(this);
      String family = pickedInfo.familyName == null ? "" : pickedInfo.familyName.trim();
      fam.setText(
          family.isEmpty() ? Lang.t("family_unknown") : Lang.f("family_label", family));
      fam.setTextSize(Views.CAPTION + 1);
      fam.setTextColor(ink(R.color.op_text_secondary));
      fam.setSingleLine(true);
      fam.setEllipsize(TextUtils.TruncateAt.END);
      fam.setPadding(0, Views.dp(this, 2), 0, 0);
      pickCard.addView(fam);

      LinearLayout chips1 = new LinearLayout(this);
      chips1.setOrientation(LinearLayout.HORIZONTAL);
      chips1.setPadding(0, Views.dp(this, 8), 0, 0);
      chips1.addView(
          Views.chip(this, pickedInfo.format, R.color.op_text_secondary, R.color.op_surface_high));
      chips1.addView(
          Views.chip(
              this,
              axesLabel(pickedInfo),
              R.color.op_text_secondary,
              R.color.op_surface_high));
      chips1.addView(
          Views.chip(
              this,
              sizeLabel(pickedInfo.sizeBytes),
              R.color.op_text_secondary,
              R.color.op_surface_high));
      pickCard.addView(chips1);

      LinearLayout chips2 = new LinearLayout(this);
      chips2.setOrientation(LinearLayout.HORIZONTAL);
      chips2.setPadding(0, Views.dp(this, 2), 0, 0);
      chips2.addView(
          Views.chip(
              this,
              pickedInfo.hasKorean ? Lang.t("chip_korean_yes") : Lang.t("chip_korean_no"),
              pickedInfo.hasKorean ? R.color.op_success : R.color.op_danger,
              pickedInfo.hasKorean ? R.color.op_success_container : R.color.op_danger_container));
      chips2.addView(
          Views.chip(
              this,
              pickedInfo.hasLatin ? Lang.t("chip_latin_yes") : Lang.t("chip_latin_no"),
              pickedInfo.hasLatin ? R.color.op_success : R.color.op_danger,
              pickedInfo.hasLatin ? R.color.op_success_container : R.color.op_danger_container));
      pickCard.addView(chips2);

      // Live preview box rendered with the picked typeface.
      LinearLayout pv = new LinearLayout(this);
      pv.setOrientation(LinearLayout.VERTICAL);
      pv.setBackground(Views.rounded(this, ink(R.color.op_surface_high), 16));
      pv.setPadding(
          Views.dp(this, 16), Views.dp(this, 14), Views.dp(this, 16), Views.dp(this, 16));
      LinearLayout.LayoutParams pvp = new LinearLayout.LayoutParams(-1, -2);
      pvp.setMargins(0, Views.dp(this, 14), 0, 0);
      pickCard.addView(pv, pvp);

      TextView pvLabel = new TextView(this);
      pvLabel.setText(Lang.t("preview_label"));
      pvLabel.setTextSize(Views.LABEL);
      pvLabel.setTypeface(Views.medium());
      pvLabel.setLetterSpacing(0.08f);
      pvLabel.setTextColor(ink(R.color.op_primary));
      pv.addView(pvLabel);

      Typeface tf = null;
      try {
        tf = Typeface.createFromFile(pickedFile);
      } catch (Throwable ignored) {
      }
      TextView k1 = previewLine(pv, Lang.t("preview_sample_1"), 24, R.color.op_text, tf, 10);
      previewLine(pv, Lang.t("preview_sample_2"), 16, R.color.op_text, tf, 8);
      previewLine(pv, "The quick brown fox 0123456789", 15, R.color.op_text_secondary, tf, 8);
      if (k1 != null && tf == null) {
        Views.callout(
            pickCard,
            Views.Tone.WARNING,
            Lang.t("preview_failed_title"),
            Lang.t("preview_failed_text"));
      }
    } else if (pickedError == null) {
      Views.body(pickCard, Lang.t("no_font_picked"));
    }
    if (pickedError != null) {
      Views.callout(pickCard, Views.Tone.DANGER, Lang.t("file_unusable_title"), pickedError);
    }
    LinearLayout pickActions = Views.actions(pickCard);
    Button pickBtn =
        Views.button(
            pickActions,
            pickedFile == null ? Lang.t("pick_font") : Lang.t("pick_other_font"),
            this::pickFont);
    if (working()) {
      pickBtn.setEnabled(false);
      pickBtn.setAlpha(0.5f);
    }

    // ---- Card 3: Scope ----
    final String compatErr =
        pickedInfo == null ? null : FontInspector.compatibilityError(pickedInfo, scope);
    LinearLayout scopeCard = Views.card(page);
    Views.cardHeader(
        scopeCard, Lang.t("scope_overline"), Lang.t("scope_title"), scopeDescription(scope));
    LinearLayout scopeRow = Views.actions(scopeCard);
    String[][] scopes = {
      {FontInspector.SCOPE_ALL, Lang.t("scope_all")},
      {FontInspector.SCOPE_KOREAN, Lang.t("scope_korean")},
      {FontInspector.SCOPE_LATIN, Lang.t("scope_latin")}
    };
    for (String[] sc : scopes) {
      final String sid = sc[0];
      Runnable pick =
          () -> {
            if (working() || sid.equals(scope)) return;
            scope = sid;
            notice = null;
            problem = null;
            render();
          };
      if (sid.equals(scope)) Views.primaryButton(scopeRow, "✓ " + sc[1], pick);
      else Views.button(scopeRow, sc[1], pick);
    }
    if (compatErr != null) {
      Views.callout(scopeCard, Views.Tone.WARNING, Lang.t("scope_incompatible_title"), compatErr);
    }

    // ---- Card 4: Actions ----
    LinearLayout runCard = Views.card(page);
    Views.cardHeader(runCard, Lang.t("apply_overline"), Lang.t("apply_title"), null);
    if (busy) {
      LinearLayout busyRow = new LinearLayout(this);
      busyRow.setGravity(Gravity.CENTER_VERTICAL);
      busyRow.setPadding(0, Views.dp(this, 4), 0, Views.dp(this, 4));
      ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
      pb.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
      busyRow.addView(pb, new LinearLayout.LayoutParams(Views.dp(this, 24), Views.dp(this, 24)));
      TextView bt = new TextView(this);
      bt.setText(busyText);
      bt.setTextSize(Views.BODY);
      bt.setTypeface(Views.medium());
      bt.setTextColor(ink(R.color.op_primary));
      LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
      bp.setMargins(Views.dp(this, 10), 0, 0, 0);
      busyRow.addView(bt, bp);
      runCard.addView(busyRow);
    }
    if (notice != null) Views.callout(runCard, Views.Tone.SUCCESS, Lang.t("done_title"), notice);
    if (problem != null) {
      Views.callout(runCard, Views.Tone.DANGER, Lang.t("problem_title"), problem);
    }

    boolean rooted = status != null && status.rootOk && status.nsenterOk;
    boolean canApply =
        !working() && rooted && pickedFile != null && pickedInfo != null && compatErr == null;
    LinearLayout applyRow = Views.actions(runCard);
    Button applyBtn = Views.primaryButton(applyRow, Lang.t("apply_font"), this::confirmApply);
    applyBtn.setEnabled(canApply);
    applyBtn.setAlpha(canApply ? 1f : 0.45f);
    if (!canApply && !busy) {
      String reason = applyBlockedReason(rooted, compatErr);
      if (reason != null) Views.caption(runCard, reason);
    }

    boolean canRestore =
        !working()
            && rooted
            && (status.mounted() || status.hasSavedFont || status.lastStatusError());
    boolean canReboot = !working() && status != null && status.rootOk;
    LinearLayout subRow = Views.actions(runCard);
    Button restoreBtn = Views.dangerButton(subRow, Lang.t("restore_stock"), this::confirmRestore);
    restoreBtn.setEnabled(canRestore);
    restoreBtn.setAlpha(canRestore ? 1f : 0.45f);
    Button rebootBtn = Views.button(subRow, Lang.t("soft_reboot"), this::confirmSoftReboot);
    rebootBtn.setEnabled(canReboot);
    rebootBtn.setAlpha(canReboot ? 1f : 0.45f);

    if (rooted && status.hasSavedFont && !status.mounted()) {
      LinearLayout reRow = Views.actions(runCard);
      Button reBtn = Views.button(reRow, Lang.t("reapply_saved"), this::confirmReapply);
      reBtn.setEnabled(!working());
      reBtn.setAlpha(working() ? 0.5f : 1f);
      Views.caption(runCard, Lang.t("reapply_caption"));
    }

    // ---- Card 5: Launcher icon (five activity-alias variants) ----
    buildIconCard(page);

    // ---- Card 6: Guide (detailed manual, prepare-item links, Windows one-click setup) ----
    buildGuideCard(page);

    String ver = versionLabel();
    Views.caption(
        page,
        "PadFont"
            + (ver.isEmpty() ? "" : " " + ver)
            + " · "
            + Lang.t("footer_credit"));
  }

  /**
   * GUIDE card: a detailed, beginner-friendly manual for the whole temporary-root flow. PadFont has
   * zero permissions, so the prepare buttons never download anything themselves — they hand the
   * verified URL to the browser with {@link Intent#ACTION_VIEW} (falling back to copying the link
   * to the clipboard when no browser can open it). The Windows one-liner is copied with
   * {@link ClipboardManager}.
   */
  private void buildGuideCard(LinearLayout page) {
    LinearLayout guideCard = Views.card(page);
    Views.cardHeader(
        guideCard, Lang.t("guide_overline"), Lang.t("guide_title"), Lang.t("guide_summary"));

    Views.callout(guideCard, Views.Tone.INFO, Lang.t("guide_diff_title"), Lang.t("guide_diff_text"));
    Views.body(guideCard, Lang.t("guide_step1"));
    Views.body(guideCard, Lang.t("guide_step2"));
    Views.body(guideCard, Lang.t("guide_step3"));
    Views.callout(
        guideCard,
        Views.Tone.WARNING,
        Lang.t("guide_warn_title"),
        Lang.t("guide_warn_text"));

    // Prepare-item shortcuts: two buttons per row, each opens its verified URL in the browser.
    Views.subheading(guideCard, Lang.t("guide_req_title"));
    for (int i = 0; i < Guide.LINKS.length; i += 2) {
      LinearLayout row = pairRow(guideCard);
      for (int j = i; j < Math.min(i + 2, Guide.LINKS.length); j++) {
        final Guide.Link link = Guide.LINKS[j];
        Button b = Views.button(row, Lang.t(link.labelKey) + " ↗", () -> openGuideLink(link));
        b.setContentDescription(Lang.t(link.labelKey));
      }
    }
    Views.caption(guideCard, Lang.t("guide_perm_note"));

    // Detailed steps for first-time users.
    Views.subheading(guideCard, Lang.t("guide_steps_title"));
    for (String[] step : Guide.STEPS) {
      Views.subheading(guideCard, Lang.t(step[0]));
      Views.body(guideCard, Lang.t(step[1]));
    }

    // Windows PC one-click setup: PowerShell one-liner + CMD one-liner, each with a copy button.
    Views.subheading(guideCard, Lang.t("guide_pc_title"));
    Views.body(guideCard, Lang.t("guide_pc_desc"));
    Views.output(guideCard, Guide.SETUP_COMMAND);
    LinearLayout psRow = Views.actions(guideCard);
    Views.button(psRow, Lang.t("guide_pc_copy"), this::copySetupCommand);
    Views.caption(guideCard, Lang.t("guide_pc_cmd_desc"));
    Views.output(guideCard, Guide.SETUP_COMMAND_CMD);
    LinearLayout cmdRow = Views.actions(guideCard);
    Views.button(cmdRow, Lang.t("guide_pc_copy_cmd"), this::copyCmdCommand);
    Views.caption(guideCard, Lang.f("guide_pc_lang_note", Guide.setupCommandWithLang(Lang.current())));
    Views.caption(guideCard, Lang.t("guide_pc_manual"));

    // FAQ + cautions, then the original "good to know" notes.
    LinearLayout faq = Views.disclosure(guideCard, Lang.t("guide_faq_title"), "guide.faq", false);
    for (String key : Guide.FAQ) Views.caption(faq, Lang.t(key));
    LinearLayout more = Views.disclosure(guideCard, Lang.t("guide_more"), "guide.notes", false);
    for (String key : Guide.NOTES) Views.caption(more, Lang.t(key));
  }

  /** Opens a guide link in the browser; with no browser available, copies the URL instead. */
  private void openGuideLink(Guide.Link link) {
    Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(link.url));
    view.addCategory(Intent.CATEGORY_BROWSABLE);
    try {
      startActivity(view);
    } catch (RuntimeException e) {
      // ActivityNotFoundException (no browser), or a SecurityException on unusual ROMs.
      copyToClipboard(link.url);
      Toast.makeText(this, Lang.t("guide_link_copied"), Toast.LENGTH_LONG).show();
    }
  }

  /** Copies the Windows PowerShell one-line setup command and tells the user what to do next. */
  private void copySetupCommand() {
    copyToClipboard(Guide.SETUP_COMMAND);
    Toast.makeText(this, Lang.t("guide_pc_copied"), Toast.LENGTH_LONG).show();
  }

  /** Copies the Windows Command Prompt (CMD) one-line setup command. */
  private void copyCmdCommand() {
    copyToClipboard(Guide.SETUP_COMMAND_CMD);
    Toast.makeText(this, Lang.t("guide_pc_copied_cmd"), Toast.LENGTH_LONG).show();
  }

  private void copyToClipboard(String text) {
    try {
      ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
      if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("PadFont", text));
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * LANGUAGE card: "auto" (device locale) plus the six supported languages, each shown in its own
   * language. Tapping stores the picker value in SharedPreferences("ui").lang and recreates so the
   * whole screen switches immediately. Locked while a root action or check is in flight.
   */
  private void buildLanguageCard(LinearLayout page) {
    LinearLayout langCard = Views.card(page);
    Views.cardHeader(
        langCard, Lang.t("lang_overline"), Lang.t("lang_title"), Lang.t("lang_summary"));
    final String stored = Lang.selectedValue(langStore());
    final boolean locked = working();
    LinearLayout autoRow = pairRow(langCard);
    Button autoBtn =
        Lang.AUTO.equals(stored)
            ? Views.primaryButton(
                autoRow, "✓ " + Lang.t("lang_auto"), () -> chooseLanguage(Lang.AUTO))
            : Views.button(autoRow, Lang.t("lang_auto"), () -> chooseLanguage(Lang.AUTO));
    autoBtn.setEnabled(!locked);
    autoBtn.setAlpha(locked ? 0.5f : 1f);
    for (int r = 0; r < 3; r++) {
      LinearLayout row = pairRow(langCard);
      for (int c = 0; c < 2; c++) {
        int idx = r * 2 + c;
        final String code = Lang.CODES[idx];
        String name = Lang.NATIVE_NAMES[idx];
        boolean selected = code.equals(stored);
        Button b =
            selected
                ? Views.primaryButton(row, "✓ " + name, () -> chooseLanguage(code))
                : Views.button(row, name, () -> chooseLanguage(code));
        b.setEnabled(!locked);
        b.setAlpha(locked ? 0.5f : 1f);
      }
    }
  }

  /**
   * Always-horizontal two-button row (language picker and guide links: 2 buttons per row on any
   * screen).
   */
  private LinearLayout pairRow(LinearLayout parent) {
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, Views.dp(this, 4), 0, 0);
    parent.addView(row, lp);
    return row;
  }

  // ---------------------------------------------------------------- launcher icon

  private void buildIconCard(LinearLayout page) {
    LinearLayout iconCard = Views.card(page);
    Views.cardHeader(
        iconCard, Lang.t("icon_overline"), Lang.t("icon_title"), Lang.t("icon_summary"));
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setPadding(0, Views.dp(this, 8), 0, 0);
    boolean locked = working();
    for (int i = 0; i < IconChoice.OPTIONS.length; i++) {
      IconChoice.Option opt = IconChoice.OPTIONS[i];
      boolean selected = opt.id.equals(iconId);
      row.addView(
          iconOptionCell(opt, selected, locked), new LinearLayout.LayoutParams(0, -2, 1f));
    }
    iconCard.addView(row);
    if (iconError != null) {
      Views.callout(iconCard, Views.Tone.DANGER, Lang.t("icon_failed_title"), iconError);
    }
    Views.caption(iconCard, Lang.t("icon_launcher_delay"));
  }

  private View iconOptionCell(
      final IconChoice.Option opt, boolean selected, boolean locked) {
    LinearLayout cell = new LinearLayout(this);
    cell.setOrientation(LinearLayout.VERTICAL);
    cell.setGravity(Gravity.CENTER_HORIZONTAL);
    cell.setPadding(0, Views.dp(this, 4), 0, Views.dp(this, 4));
    cell.setClickable(true);
    cell.setFocusable(true);
    cell.setEnabled(!locked);
    cell.setAlpha(locked ? 0.5f : 1f);
    final String optLabel = IconChoice.labelFor(opt.id);
    cell.setContentDescription(
        optLabel + (selected ? Lang.t("icon_selected_suffix") : Lang.t("icon_choose_suffix")));
    cell.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(ink(R.color.op_outline)),
            null,
            Views.rounded(this, 0xffffffff, 14)));
    cell.setOnClickListener(v -> selectIcon(opt.id));

    int thumbSize = Views.dp(this, 48);
    FrameLayout wrap = new FrameLayout(this);
    GradientDrawable thumbBg = Views.rounded(this, 0x00000000, 14);
    thumbBg.setStroke(
        Views.dp(this, selected ? 2 : 1),
        ink(selected ? R.color.op_primary : R.color.op_outline));
    ImageView thumb = new ImageView(this);
    thumb.setImageResource(previewIconRes(opt.id));
    thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
    thumb.setBackground(thumbBg);
    thumb.setClipToOutline(true);
    thumb.setContentDescription(Lang.f("icon_label_suffix", optLabel));
    wrap.addView(thumb, new FrameLayout.LayoutParams(thumbSize, thumbSize));
    if (selected) {
      ImageView badge = new ImageView(this);
      badge.setImageResource(R.drawable.op_ic_check_circle);
      badge.setImageTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
      badge.setBackground(Views.rounded(this, ink(R.color.op_surface), 999));
      badge.setContentDescription(Lang.t("icon_selected_desc"));
      FrameLayout.LayoutParams bp =
          new FrameLayout.LayoutParams(Views.dp(this, 18), Views.dp(this, 18));
      bp.gravity = Gravity.TOP | Gravity.END;
      wrap.addView(badge, bp);
    }
    cell.addView(wrap, new LinearLayout.LayoutParams(thumbSize, thumbSize));

    TextView label = new TextView(this);
    label.setText(optLabel);
    label.setTextSize(Views.LABEL);
    label.setTypeface(
        selected ? Views.medium() : Typeface.create("sans-serif", Typeface.NORMAL));
    label.setTextColor(ink(selected ? R.color.op_primary : R.color.op_text_secondary));
    label.setGravity(Gravity.CENTER);
    label.setSingleLine(true);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
    lp.setMargins(0, Views.dp(this, 6), 0, 0);
    cell.addView(label, lp);
    return cell;
  }

  private static int previewIconRes(String id) {
    switch (id) {
      case "cobalt":
        return R.drawable.ic_padfont_icon_cobalt;
      case "sage":
        return R.drawable.ic_padfont_icon_sage;
      case "titanium":
        return R.drawable.ic_padfont_icon_titanium;
      case "burgundy":
        return R.drawable.ic_padfont_icon_burgundy;
      default:
        return R.drawable.ic_padfont_icon_amber;
    }
  }

  /**
   * Reads which launcher alias is currently enabled in PackageManager so the card reflects the
   * real launcher entry (and the stored preference is only a hint). Falls back to the stored id
   * and then to amber when nothing is explicitly enabled.
   */
  private String enabledIconFromPackage() {
    PackageManager pm = getPackageManager();
    String pkg = getPackageName();
    for (IconChoice.Option o : IconChoice.OPTIONS) {
      int state;
      try {
        state =
            pm.getComponentEnabledSetting(new ComponentName(pkg, pkg + "." + o.alias));
      } catch (RuntimeException e) {
        state = PackageManager.COMPONENT_ENABLED_STATE_DEFAULT;
      }
      boolean enabled =
          state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
              || (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                  && IconChoice.DEFAULT_ID.equals(o.id));
      if (enabled) return o.id;
    }
    String stored =
        getSharedPreferences(IconChoice.PREFS, Context.MODE_PRIVATE)
            .getString(IconChoice.KEY, IconChoice.DEFAULT_ID);
    return IconChoice.normalize(stored);
  }

  /**
   * Switches the launcher icon by enabling exactly one {@code <activity-alias>} and disabling the
   * other four (DONT_KILL_APP keeps this screen alive). Runs on the main thread and only touches
   * PackageManager — no su work — and is locked while a root action or check is in flight so the
   * UI cannot change underneath it.
   */
  private void selectIcon(final String id) {
    if (working()) return;
    final String target = IconChoice.normalize(id);
    if (!IconChoice.needsSwitch(iconId, target)) return;
    PackageManager pm = getPackageManager();
    final String pkg = getPackageName();
    try {
      // Enable the chosen alias first: the launcher never sees zero PadFont entry points.
      for (String alias : IconChoice.componentsToEnable(target)) {
        pm.setComponentEnabledSetting(
            new ComponentName(pkg, pkg + "." + alias),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP);
      }
      for (String alias : IconChoice.componentsToDisable(target)) {
        pm.setComponentEnabledSetting(
            new ComponentName(pkg, pkg + "." + alias),
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP);
      }
    } catch (RuntimeException e) {
      iconError = e.getMessage() == null ? e.toString() : e.getMessage();
      render();
      return;
    }
    iconId = target;
    iconError = null;
    getSharedPreferences(IconChoice.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(IconChoice.KEY, target)
        .apply();
    Toast.makeText(
            this,
            Lang.f("icon_switched_toast", IconChoice.labelFor(target)),
            Toast.LENGTH_SHORT)
        .show();
    render();
  }

  /**
   * "v0.1.5" taken from the installed APK's versionName. The footer used to be a hand-edited literal,
   * so any version bump that forgot to edit it (as happened to PadCTS v0.1.5) would show the wrong
   * version; read it from the package so the footer can never drift from the manifest version again.
   */
  private String versionLabel() {
    try {
      String v =
          Build.VERSION.SDK_INT >= 33
              ? getPackageManager()
                  .getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0))
                  .versionName
              : getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
      return v == null || v.trim().isEmpty() ? "" : "v" + v.trim();
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "";
    }
  }

  private TextView previewLine(
      LinearLayout parent, String text, int sp, int colorRes, Typeface tf, int topDp) {
    TextView t = new TextView(this);
    t.setText(text);
    t.setTextSize(sp);
    t.setTextColor(ink(colorRes));
    t.setLineSpacing(0, 1.15f);
    if (tf != null) t.setTypeface(tf);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, Views.dp(this, topDp), 0, 0);
    parent.addView(t, lp);
    return t;
  }

  private String applyBlockedReason(boolean rooted, String compatErr) {
    if (status == null) return Lang.t("blocked_checking_status");
    if (checkingItem != null) return Lang.t("blocked_checking_item");
    if (!status.rootOk) return Lang.t("blocked_no_root");
    if (!status.nsenterOk) return Lang.t("blocked_no_nsenter");
    if (pickedFile == null || pickedInfo == null) return Lang.t("blocked_no_font");
    if (compatErr != null) return Lang.t("blocked_incompatible");
    return null;
  }

  private static String scopeDescription(String scope) {
    if (FontInspector.SCOPE_KOREAN.equals(scope)) return Lang.t("scope_desc_korean");
    if (FontInspector.SCOPE_LATIN.equals(scope)) return Lang.t("scope_desc_latin");
    return Lang.t("scope_desc_all");
  }

  private static String axesLabel(FontInspector.Info info) {
    if (info.hasWghtAxis && info.hasItalAxis) return Lang.t("axes_var_wght_ital");
    if (info.hasWghtAxis) return Lang.t("axes_var_wght");
    if (info.hasItalAxis) return Lang.t("axes_var_ital");
    return Lang.t("axes_static");
  }

  private static String sizeLabel(long bytes) {
    if (bytes < 1024L * 1024L) return Lang.f("size_kb", bytes / 1024.0);
    return Lang.f("size_mb", bytes / (1024.0 * 1024.0));
  }

  // ---------------------------------------------------------------- status / refresh

  private boolean working() {
    return busy || checkingItem != null;
  }

  private void onRefreshClick() {
    if (busy || statusLoading || checkingItem != null) return;
    checkedItem = null;
    refreshStatus();
  }

  /**
   * Re-checks one readiness checklist item immediately. Ignored while another root action or
   * check is in flight so two su calls never overlap and the single worker thread stays serial.
   */
  private void onItemCheckClick(String item) {
    if (busy || statusLoading || checkingItem != null) return;
    if (!Readiness.validItem(item)) return;
    final FontRepository.Status base = status;
    checkingItem = item;
    checkedItem = null;
    render();
    worker.submit(
        () -> {
          final FontRepository.Status next;
          try {
            next = repo.check(item, base);
          } catch (Throwable t) {
            final String msg = t.getMessage() == null ? t.toString() : t.getMessage();
            postUi(
                () -> {
                  checkingItem = null;
                  statusReadError = msg;
                  render();
                });
            return;
          }
          postUi(
              () -> {
                checkingItem = null;
                if (next != null) status = next;
                statusReadError = null;
                checkedItem = item;
                render();
              });
        });
  }

  private void addCheckCallout(LinearLayout parent, Readiness.Callout c) {
    if (c == null) return;
    Views.callout(parent, toneFor(c.level), c.title, c.text);
  }

  private static Views.Tone toneFor(Readiness.Level level) {
    if (level == Readiness.Level.OK) return Views.Tone.SUCCESS;
    if (level == Readiness.Level.WARN) return Views.Tone.WARNING;
    if (level == Readiness.Level.FAIL) return Views.Tone.DANGER;
    return Views.Tone.INFO;
  }

  private void refreshStatus() {
    statusLoading = true;
    render();
    worker.submit(
        () -> {
          final FontRepository.Status st;
          final String err;
          try {
            st = repo.read();
            err = null;
          } catch (Throwable t) {
            final String msg = t.getMessage() == null ? t.toString() : t.getMessage();
            postUi(
                () -> {
                  statusLoading = false;
                  statusReadError = msg;
                  render();
                });
            return;
          }
          postUi(
              () -> {
                status = st;
                statusLoading = false;
                statusReadError = err;
                render();
              });
        });
  }

  /** Re-reads status after an action without flashing the "loading" caption. */
  private void refreshStatusQuiet() {
    if (statusLoading || checkingItem != null) return;
    worker.submit(
        () -> {
          final FontRepository.Status st;
          try {
            st = repo.read();
          } catch (Throwable t) {
            return;
          }
          postUi(
              () -> {
                status = st;
                statusReadError = null;
                render();
              });
        });
  }

  // ---------------------------------------------------------------- file picking

  private void pickFont() {
    if (working()) return;
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("*/*");
    try {
      startActivityForResult(i, REQ_PICK);
    } catch (Exception e) {
      problem = Lang.f("pick_open_failed", String.valueOf(e));
      render();
    }
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode != REQ_PICK || resultCode != RESULT_OK || data == null || data.getData() == null) {
      return;
    }
    final Uri uri = data.getData();
    final String displayName = queryDisplayName(uri);
    busy = true;
    busyText = Lang.t("busy_loading_font");
    notice = null;
    problem = null;
    render();
    worker.submit(
        () -> {
          File dst = new File(getCacheDir(), "picked-font.ttf");
          FontInspector.Info info = null;
          String err = null;
          try {
            copyUri(uri, dst);
            info = FontInspector.inspect(dst);
          } catch (Exception e) {
            err = e.getMessage() == null ? e.toString() : e.getMessage();
          }
          final FontInspector.Info finfo = info;
          final String ferr = err;
          final String fname =
              (displayName == null || displayName.trim().isEmpty())
                  ? "picked-font.ttf"
                  : displayName;
          postUi(
              () -> {
                busy = false;
                if (ferr != null) {
                  pickedFile = null;
                  pickedInfo = null;
                  pickedName = null;
                  pickedError = ferr;
                } else {
                  pickedFile = dst;
                  pickedInfo = finfo;
                  pickedName = fname;
                  pickedError = null;
                  if (finfo.hasKorean && finfo.hasLatin) scope = FontInspector.SCOPE_ALL;
                  else if (finfo.hasKorean) scope = FontInspector.SCOPE_KOREAN;
                  else if (finfo.hasLatin) scope = FontInspector.SCOPE_LATIN;
                }
                render();
              });
        });
  }

  private String queryDisplayName(Uri uri) {
    try (Cursor c =
        getContentResolver().query(uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
      if (c != null && c.moveToFirst()) {
        int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
        if (idx >= 0) return c.getString(idx);
      }
    } catch (Exception ignored) {
    }
    return null;
  }

  private void copyUri(Uri uri, File dst) throws IOException {
    try (InputStream in = getContentResolver().openInputStream(uri)) {
      if (in == null) throw new IOException(Lang.t("err_open_file"));
      try (OutputStream out = new FileOutputStream(dst)) {
        byte[] buf = new byte[64 * 1024];
        int total = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
          total += n;
          if (total > MAX_PICKED_BYTES) throw new IOException(Lang.t("err_too_large"));
          out.write(buf, 0, n);
        }
      }
    }
  }

  private String readAsset(String path) {
    try (InputStream in = getAssets().open(path)) {
      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
      return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
    } catch (Exception e) {
      return "#!/system/bin/sh\nexit 1\n";
    }
  }

  // ---------------------------------------------------------------- actions

  private void confirmApply() {
    if (working() || pickedFile == null || pickedInfo == null) return;
    String compat = FontInspector.compatibilityError(pickedInfo, scope);
    if (compat != null) {
      problem = compat;
      render();
      return;
    }
    if (status == null || !status.rootOk) {
      problem = Lang.t("err_root_not_connected_retry");
      render();
      return;
    }
    if (!status.nsenterOk) {
      problem = Lang.t("err_no_nsenter_apply");
      render();
      return;
    }
    final String fname = pickedName == null ? Lang.t("picked_font_fallback") : pickedName;
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("dialog_apply_title"))
        .setMessage(Lang.f("dialog_apply_message", fname, FontInspector.scopeLabel(scope)))
        .setNegativeButton(Lang.t("btn_cancel"), null)
        .setPositiveButton(Lang.t("btn_apply"), (d, w) -> runApply())
        .show();
  }

  private void runApply() {
    final File file = pickedFile;
    final String name = pickedName;
    final FontInspector.Info info = pickedInfo;
    final String sc = scope;
    busy = true;
    busyText = Lang.t("busy_applying");
    notice = null;
    problem = null;
    render();
    worker.submit(
        () -> {
          FontRepository.ApplyResult r;
          try {
            r = repo.apply(file, name, info, sc, fontShAsset);
          } catch (Throwable t) {
            r =
                new FontRepository.ApplyResult(
                    false,
                    Lang.f(
                        "err_apply_exception",
                        t.getMessage() == null ? t.toString() : t.getMessage()),
                    0);
          }
          final FontRepository.ApplyResult fr = r;
          postUi(
              () -> {
                busy = false;
                if (fr.ok) {
                  notice = fr.message;
                  problem = null;
                  render();
                  refreshStatusQuiet();
                  promptSoftReboot(
                      Lang.t("dialog_applied_title"), Lang.f("dialog_reboot_now_q", fr.message));
                } else {
                  problem = fr.message;
                  notice = null;
                  render();
                  refreshStatusQuiet();
                }
              });
        });
  }

  private void confirmRestore() {
    if (working()) return;
    if (status == null || !status.rootOk) {
      problem = Lang.t("err_root_not_connected");
      render();
      return;
    }
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("dialog_restore_title"))
        .setMessage(Lang.t("dialog_restore_message"))
        .setNegativeButton(Lang.t("btn_cancel"), null)
        .setPositiveButton(Lang.t("btn_restore"), (d, w) -> runRestore())
        .show();
  }

  private void runRestore() {
    busy = true;
    busyText = Lang.t("busy_restoring");
    notice = null;
    problem = null;
    render();
    worker.submit(
        () -> {
          FontRepository.ApplyResult r;
          try {
            r = repo.restore(fontShAsset, true);
          } catch (Throwable t) {
            r =
                new FontRepository.ApplyResult(
                    false,
                    Lang.f(
                        "err_restore_exception",
                        t.getMessage() == null ? t.toString() : t.getMessage()),
                    0);
          }
          final FontRepository.ApplyResult fr = r;
          postUi(
              () -> {
                busy = false;
                if (fr.ok) {
                  notice = fr.message;
                  problem = null;
                  render();
                  refreshStatusQuiet();
                  promptSoftReboot(
                      Lang.t("dialog_restored_title"), Lang.f("dialog_reboot_now_q", fr.message));
                } else {
                  problem = fr.message;
                  notice = null;
                  render();
                  refreshStatusQuiet();
                }
              });
        });
  }

  private void confirmReapply() {
    if (working()) return;
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("dialog_reapply_title"))
        .setMessage(Lang.t("dialog_reapply_message"))
        .setNegativeButton(Lang.t("btn_cancel"), null)
        .setPositiveButton(Lang.t("btn_reapply"), (d, w) -> runReapply())
        .show();
  }

  private void runReapply() {
    busy = true;
    busyText = Lang.t("busy_reapplying");
    notice = null;
    problem = null;
    render();
    worker.submit(
        () -> {
          FontRepository.ApplyResult r;
          try {
            r = repo.reapplySaved(fontShAsset);
          } catch (Throwable t) {
            r =
                new FontRepository.ApplyResult(
                    false,
                    Lang.f(
                        "err_reapply_exception",
                        t.getMessage() == null ? t.toString() : t.getMessage()),
                    0);
          }
          final FontRepository.ApplyResult fr = r;
          postUi(
              () -> {
                busy = false;
                if (fr.ok) {
                  notice = fr.message;
                  problem = null;
                  render();
                  refreshStatusQuiet();
                  promptSoftReboot(
                      Lang.t("dialog_reapplied_title"), Lang.f("dialog_reboot_now_q", fr.message));
                } else {
                  problem = fr.message;
                  notice = null;
                  render();
                  refreshStatusQuiet();
                }
              });
        });
  }

  private void promptSoftReboot(String title, String message) {
    new AlertDialog.Builder(this)
        .setTitle(title)
        .setMessage(message)
        .setNegativeButton(Lang.t("btn_later"), null)
        .setPositiveButton(Lang.t("btn_reboot_now"), (d, w) -> runSoftReboot())
        .show();
  }

  private void confirmSoftReboot() {
    if (working()) return;
    if (status == null || !status.rootOk) {
      problem = Lang.t("err_root_not_connected");
      render();
      return;
    }
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("dialog_reboot_title"))
        .setMessage(Lang.t("dialog_reboot_message"))
        .setNegativeButton(Lang.t("btn_cancel"), null)
        .setPositiveButton(Lang.t("soft_reboot"), (d, w) -> runSoftReboot())
        .show();
  }

  private void runSoftReboot() {
    if (working()) return;
    busy = true;
    busyText = Lang.t("busy_soft_reboot");
    notice = null;
    problem = null;
    render();
    worker.submit(
        () -> {
          final FontRepository.ApplyResult r = repo.softReboot();
          postUi(
              () -> {
                busy = false;
                if (!r.ok) {
                  problem = r.message;
                } else {
                  notice = Lang.t("notice_soft_reboot_started");
                }
                render();
              });
        });
  }
}
