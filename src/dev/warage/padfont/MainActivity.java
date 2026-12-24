// SPDX-License-Identifier: GPL-3.0-only
// PadFont — UI built on the Ember-inspired design system (Views.java), GPL-3.0-only.
package dev.warage.padfont;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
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
  }

  private void restoreState(Bundle state) {
    String sc = state.getString("scope");
    if (FontInspector.validScope(sc)) scope = sc;
    pickedName = state.getString("pickedName");
    pickedError = state.getString("pickedError");
    iconError = state.getString("iconError");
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
      Toast.makeText(this, "작업이 진행 중이에요. 끝날 때까지 기다려 주세요.", Toast.LENGTH_SHORT).show();
      return;
    }
    super.onBackPressed();
  }

  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    render();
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

  private void render() {
    int oldY = scroll == null ? 0 : scroll.getScrollY();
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
    scroll.post(() -> scroll.scrollTo(0, oldY));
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
            this, R.drawable.op_ic_soft_reboot, "소프트 리부팅", this::confirmSoftReboot));
    final boolean dark = ThemePreference.dark(this);
    bar.addView(
        Views.iconButton(
            this,
            dark ? R.drawable.op_ic_light_mode : R.drawable.op_ic_dark_mode,
            dark ? "라이트 테마로 전환" : "다크 테마로 전환",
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
            this, "다시 확인", R.drawable.op_ic_refresh, "전체 상태 다시 확인", this::onRefreshClick);
    refresh.setEnabled(!working() && !statusLoading);
    refresh.setAlpha((working() || statusLoading) ? 0.5f : 1f);
    Views.header(
        page, "시스템 폰트", "임시 루팅(su)으로 시스템 폰트만 바꿔요. 훅 없음 · 권한 0개.", refresh);

    // ---- Card 1: Status + readiness checklist (tap a row to re-check it) ----
    LinearLayout stCard = Views.card(page);
    Views.cardHeader(stCard, "STATUS", "지금 상태", null);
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
    if (statusLoading && status != null) Views.caption(stCard, "상태를 확인하는 중…");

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
      Views.callout(stCard, Views.Tone.WARNING, "마지막 작업에서 문제가 있었어요", detail);
    }
    if (statusReadError != null) {
      Views.callout(stCard, Views.Tone.DANGER, "상태 확인 실패", statusReadError);
    }

    // ---- Card 2: Font picker + live preview ----
    LinearLayout pickCard = Views.card(page);
    Views.cardHeader(
        pickCard,
        "FONT",
        "폰트 선택",
        "단일 .ttf / .otf · 최대 48MB · .ttc는 지원하지 않아요.");
    if (pickedFile != null && pickedInfo != null) {
      TextView fn = new TextView(this);
      fn.setText(pickedName == null ? "선택한 폰트" : pickedName);
      fn.setTextSize(Views.HEADING - 1);
      fn.setTypeface(Views.medium());
      fn.setTextColor(ink(R.color.op_text));
      fn.setSingleLine(true);
      fn.setEllipsize(TextUtils.TruncateAt.MIDDLE);
      fn.setPadding(0, Views.dp(this, 10), 0, 0);
      pickCard.addView(fn);

      TextView fam = new TextView(this);
      String family = pickedInfo.familyName == null ? "" : pickedInfo.familyName.trim();
      fam.setText(family.isEmpty() ? "패밀리 이름을 읽지 못했어요" : "패밀리 · " + family);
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
              pickedInfo.hasKorean ? "한글 지원" : "한글 없음",
              pickedInfo.hasKorean ? R.color.op_success : R.color.op_danger,
              pickedInfo.hasKorean ? R.color.op_success_container : R.color.op_danger_container));
      chips2.addView(
          Views.chip(
              this,
              pickedInfo.hasLatin ? "영문 지원" : "영문 없음",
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
      pvLabel.setText("미리보기");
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
      TextView k1 = previewLine(pv, "다람쥐 헌 쳇바퀴에 타고파", 24, R.color.op_text, tf, 10);
      previewLine(pv, "가나다라마바사 아자차카타파하", 16, R.color.op_text, tf, 8);
      previewLine(pv, "The quick brown fox 0123456789", 15, R.color.op_text_secondary, tf, 8);
      if (k1 != null && tf == null) {
        Views.callout(
            pickCard,
            Views.Tone.WARNING,
            "미리보기를 표시하지 못했어요",
            "시스템 폰트 엔진이 이 파일을 읽지 못했습니다. 적용은 시도할 수 있지만 권장하지 않아요.");
      }
    } else if (pickedError == null) {
      Views.body(pickCard, "아직 선택한 폰트가 없어요. 아래에서 파일을 고르세요.");
    }
    if (pickedError != null) {
      Views.callout(pickCard, Views.Tone.DANGER, "이 파일은 쓸 수 없어요", pickedError);
    }
    LinearLayout pickActions = Views.actions(pickCard);
    Button pickBtn =
        Views.button(
            pickActions,
            pickedFile == null ? "폰트 파일 선택 (.ttf / .otf)" : "다른 폰트 선택",
            this::pickFont);
    if (working()) {
      pickBtn.setEnabled(false);
      pickBtn.setAlpha(0.5f);
    }

    // ---- Card 3: Scope ----
    final String compatErr =
        pickedInfo == null ? null : FontInspector.compatibilityError(pickedInfo, scope);
    LinearLayout scopeCard = Views.card(page);
    Views.cardHeader(scopeCard, "SCOPE", "적용 범위", scopeDescription(scope));
    LinearLayout scopeRow = Views.actions(scopeCard);
    String[][] scopes = {
      {FontInspector.SCOPE_ALL, "한글 + 영문"},
      {FontInspector.SCOPE_KOREAN, "한글만"},
      {FontInspector.SCOPE_LATIN, "영문만"}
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
      Views.callout(scopeCard, Views.Tone.WARNING, "이 조합으로는 적용할 수 없어요", compatErr);
    }

    // ---- Card 4: Actions ----
    LinearLayout runCard = Views.card(page);
    Views.cardHeader(runCard, "APPLY", "실행", null);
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
    if (notice != null) Views.callout(runCard, Views.Tone.SUCCESS, "완료", notice);
    if (problem != null) Views.callout(runCard, Views.Tone.DANGER, "문제가 생겼어요", problem);

    boolean rooted = status != null && status.rootOk && status.nsenterOk;
    boolean canApply =
        !working() && rooted && pickedFile != null && pickedInfo != null && compatErr == null;
    LinearLayout applyRow = Views.actions(runCard);
    Button applyBtn = Views.primaryButton(applyRow, "폰트 적용", this::confirmApply);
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
    Button restoreBtn = Views.dangerButton(subRow, "순정 복구", this::confirmRestore);
    restoreBtn.setEnabled(canRestore);
    restoreBtn.setAlpha(canRestore ? 1f : 0.45f);
    Button rebootBtn = Views.button(subRow, "소프트 리부팅", this::confirmSoftReboot);
    rebootBtn.setEnabled(canReboot);
    rebootBtn.setAlpha(canReboot ? 1f : 0.45f);

    if (rooted && status.hasSavedFont && !status.mounted()) {
      LinearLayout reRow = Views.actions(runCard);
      Button reBtn = Views.button(reRow, "저장된 폰트 재적용", this::confirmReapply);
      reBtn.setEnabled(!working());
      reBtn.setAlpha(working() ? 0.5f : 1f);
      Views.caption(runCard, "재부팅으로 풀린 임시 마운트를 저장된 폰트로 다시 채워요.");
    }

    // ---- Card 5: Launcher icon (five activity-alias variants) ----
    buildIconCard(page);

    // ---- Card 6: Guide ----
    LinearLayout guideCard = Views.card(page);
    Views.cardHeader(guideCard, "GUIDE", "Shark-en 임시 루팅 3단계", null);
    Views.body(
        guideCard,
        "1  Shark-en v2.6.1로 임시 루팅(KernelSU v3.3.1)하고, PadFont의 su 요청을 허용하세요.");
    Views.body(guideCard, "2  폰트를 고르고 적용 범위를 선택한 뒤 [폰트 적용]을 누르세요.");
    Views.body(guideCard, "3  [소프트 리부팅]을 누르면 10~20초 뒤 시스템 전체에 적용됩니다.");
    Views.callout(
        guideCard,
        Views.Tone.WARNING,
        "일반 재부팅은 쓰지 마세요",
        "일반 재부팅(전원 껐다 켜기)은 임시 루팅이 풀리며 폰트도 순정으로 돌아가요. 폰트 적용에는 반드시 소프트 리부팅만 사용하세요. 다시 임시 루팅한 뒤 [저장된 폰트 재적용]을 누르면 됩니다.");
    LinearLayout more = Views.disclosure(guideCard, "알아두면 좋은 점", "guide.notes", false);
    Views.caption(more, "• /system 파티션은 수정하지 않아요(임시 bind 마운트). 완전 재부팅하면 항상 순정으로 돌아갑니다.");
    Views.caption(more, "• 작업 파일은 /data/adb/padfont/ 에만 저장되고 Ember(/data/adb/oppopilot/)와 섞이지 않아요.");
    Views.caption(more, "• Google Play·Chrome·Gmail 등은 자체 다운로드 폰트(FontsProvider)를 써서 앱 안 글자는 그대로일 수 있어요.");
    Views.caption(more, "• 영문 대상: Roboto-Regular · RobotoStatic-Regular · SysSans-En-Regular, 기기에 있을 때만 OPSans-En-Regular · SysFont-Regular.");
    Views.caption(more, "• 적용이 꼬여도 완전 재부팅 한 번이면 항상 순정으로 돌아옵니다.");

    String ver = versionLabel();
    Views.caption(
        page,
        "PadFont"
            + (ver.isEmpty() ? "" : " " + ver)
            + " · GPL-3.0-only · 폰트 패치 규칙 참고: wolfdate25/ember");
  }

  // ---------------------------------------------------------------- launcher icon

  private void buildIconCard(LinearLayout page) {
    LinearLayout iconCard = Views.card(page);
    Views.cardHeader(iconCard, "ICON", "앱 아이콘", "런처에 표시할 아이콘을 골라요. 누르면 바로 바뀝니다.");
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
      Views.callout(iconCard, Views.Tone.DANGER, "아이콘을 바꾸지 못했어요", iconError);
    }
    Views.caption(iconCard, "일부 런처는 아이콘 반영까지 몇 초 걸릴 수 있어요.");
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
    cell.setContentDescription(opt.label + (selected ? ", 선택됨" : ", 아이콘으로 선택"));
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
    thumb.setContentDescription(opt.label + " 아이콘");
    wrap.addView(thumb, new FrameLayout.LayoutParams(thumbSize, thumbSize));
    if (selected) {
      ImageView badge = new ImageView(this);
      badge.setImageResource(R.drawable.op_ic_check_circle);
      badge.setImageTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
      badge.setBackground(Views.rounded(this, ink(R.color.op_surface), 999));
      badge.setContentDescription("선택됨");
      FrameLayout.LayoutParams bp =
          new FrameLayout.LayoutParams(Views.dp(this, 18), Views.dp(this, 18));
      bp.gravity = Gravity.TOP | Gravity.END;
      wrap.addView(badge, bp);
    }
    cell.addView(wrap, new LinearLayout.LayoutParams(thumbSize, thumbSize));

    TextView label = new TextView(this);
    label.setText(opt.label);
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
            IconChoice.labelFor(target) + " 아이콘으로 바꿨어요. 일부 런처는 반영까지 몇 초 걸릴 수 있어요.",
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
    if (status == null) return "상태를 확인하는 중…";
    if (checkingItem != null) return "확인 중… 끝나면 적용할 수 있어요.";
    if (!status.rootOk) return "임시 루팅(su)을 연결하면 적용할 수 있어요.";
    if (!status.nsenterOk) return "nsenter가 없어 적용할 수 없어요.";
    if (pickedFile == null || pickedInfo == null) return "폰트를 선택하면 적용할 수 있어요.";
    if (compatErr != null) return "선택한 적용 범위와 폰트가 맞지 않아 적용 버튼이 잠겨 있어요.";
    return null;
  }

  private static String scopeDescription(String scope) {
    if (FontInspector.SCOPE_KOREAN.equals(scope)) {
      return "한글 글자만 선택한 폰트로 바꾸고, 영문·숫자는 순정(로보토)을 유지해요.";
    }
    if (FontInspector.SCOPE_LATIN.equals(scope)) {
      return "영문·숫자만 선택한 폰트로 바꾸고, 한글은 순정(노토 산스 CJK)을 유지해요.";
    }
    return "한글과 영문·숫자 모두 선택한 폰트로 바꿔요.";
  }

  private static String axesLabel(FontInspector.Info info) {
    if (info.hasWghtAxis && info.hasItalAxis) return "가변 · wght, ital";
    if (info.hasWghtAxis) return "가변 · wght";
    if (info.hasItalAxis) return "가변 · ital";
    return "정적";
  }

  private static String sizeLabel(long bytes) {
    if (bytes < 1024L * 1024L) return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
    return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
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
      problem = "파일 선택 화면을 열 수 없어요: " + e;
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
    busyText = "폰트 파일을 불러오는 중…";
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
      if (in == null) throw new IOException("파일을 열 수 없어요.");
      try (OutputStream out = new FileOutputStream(dst)) {
        byte[] buf = new byte[64 * 1024];
        int total = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
          total += n;
          if (total > MAX_PICKED_BYTES) throw new IOException("폰트 파일이 48MB 제한을 넘어요.");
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
      problem = "임시 루팅(su)이 연결되지 않았어요. Shark-en으로 임시 루팅 후 다시 시도하세요.";
      render();
      return;
    }
    if (!status.nsenterOk) {
      problem = "nsenter를 찾을 수 없어 임시 마운트를 적용할 수 없어요.";
      render();
      return;
    }
    final String fname = pickedName == null ? "선택한 폰트" : pickedName;
    new AlertDialog.Builder(this)
        .setTitle("폰트를 적용할까요?")
        .setMessage(
            fname
                + " ("
                + FontInspector.scopeLabel(scope)
                + ")\n\n"
                + "시스템 파티션은 수정하지 않고 임시 마운트만 해요.\n"
                + "적용 후 [소프트 리부팅]을 하면 모든 앱에 반영됩니다.")
        .setNegativeButton("취소", null)
        .setPositiveButton("적용", (d, w) -> runApply())
        .show();
  }

  private void runApply() {
    final File file = pickedFile;
    final String name = pickedName;
    final FontInspector.Info info = pickedInfo;
    final String sc = scope;
    busy = true;
    busyText = "폰트를 준비하고 마운트하는 중…";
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
                    false, "적용 중 오류: " + (t.getMessage() == null ? t.toString() : t.getMessage()), 0);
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
                  promptSoftReboot("적용 준비 완료", fr.message + "\n\n지금 소프트 리부팅할까요?");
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
      problem = "임시 루팅(su)이 연결되지 않았어요.";
      render();
      return;
    }
    new AlertDialog.Builder(this)
        .setTitle("순정 폰트로 복구할까요?")
        .setMessage(
            "임시 마운트를 모두 해제하고 저장된 폰트 사본과 남은 준비 파일을 삭제해요.\n소프트 리부팅 후 모든 앱이 순정 폰트로 돌아갑니다.")
        .setNegativeButton("취소", null)
        .setPositiveButton("복구", (d, w) -> runRestore())
        .show();
  }

  private void runRestore() {
    busy = true;
    busyText = "순정 복구 중…";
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
                    false, "복구 중 오류: " + (t.getMessage() == null ? t.toString() : t.getMessage()), 0);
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
                  promptSoftReboot("순정 복구 완료", fr.message + "\n\n지금 소프트 리부팅할까요?");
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
        .setTitle("저장된 폰트를 재적용할까요?")
        .setMessage("재부팅으로 풀린 임시 마운트를 저장된 폰트로 다시 채워요.\n재적용 후 [소프트 리부팅]을 하면 반영됩니다.")
        .setNegativeButton("취소", null)
        .setPositiveButton("재적용", (d, w) -> runReapply())
        .show();
  }

  private void runReapply() {
    busy = true;
    busyText = "저장된 폰트를 다시 마운트하는 중…";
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
                    false, "재적용 중 오류: " + (t.getMessage() == null ? t.toString() : t.getMessage()), 0);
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
                  promptSoftReboot("재적용 준비 완료", fr.message + "\n\n지금 소프트 리부팅할까요?");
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
        .setNegativeButton("나중에", null)
        .setPositiveButton("지금 소프트 리부팅", (d, w) -> runSoftReboot())
        .show();
  }

  private void confirmSoftReboot() {
    if (working()) return;
    if (status == null || !status.rootOk) {
      problem = "임시 루팅(su)이 연결되지 않았어요.";
      render();
      return;
    }
    new AlertDialog.Builder(this)
        .setTitle("소프트 리부팅할까요?")
        .setMessage(
            "화면이 잠깐 꺼졌다가 10~20초 뒤 다시 켜져요. 임시 루팅은 유지되고 적용한 폰트가 시스템 전체에 반영됩니다.\n\n"
                + "일반 재부팅(전원 꺼짐)은 임시 루팅이 풀리고 폰트가 순정으로 돌아가니 쓰지 마세요.")
        .setNegativeButton("취소", null)
        .setPositiveButton("소프트 리부팅", (d, w) -> runSoftReboot())
        .show();
  }

  private void runSoftReboot() {
    if (working()) return;
    busy = true;
    busyText = "소프트 리부팅 중…";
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
                  notice = "소프트 리부팅을 시작했어요. 화면이 다시 켜질 때까지 기다려 주세요.";
                }
                render();
              });
        });
  }
}
