// SPDX-License-Identifier: GPL-3.0-only
// Adapted from wolfdate25/ember's core Views.java design system (GPL-3.0-only).
// See THIRD_PARTY_NOTICES.md.
// v1.2.7: Nothing OS · Apple Settings redesign — pure #FFFFFF/#000000 canvas, 34 sp hero,
// single capsule CTA, 1 dp divider-row accordions with "?" help, and the v1.2.7 clear crystal
// glass tokens (UiTokens). Spacing stays on the 8 · 16 · 24 dp scale with 48×48 dp touch targets
// and 8 dp gaps between adjacent buttons.
package dev.warage.padfont;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Shared design system: theme-aware colors from res/values[-night]/colors.xml, a small type scale,
 * and the components every screen is built from.
 */
final class Views {
  private Views() {}

  /** Type scale, in sp. HERO 34 sp (32–36 range) headline; DISPLAY 26 sp page title. */
  static final int DISPLAY = 26, TITLE = 20, HEADING = 17, BODY = 15, CAPTION = 13, LABEL = 12;
  static final int HERO_SP = Math.round(UiTokens.HERO_SP);

  private static final int READABLE_WIDTH = 960;

  enum Tone {
    INFO,
    WARNING,
    DANGER,
    SUCCESS
  }

  static int dp(Context c, int n) {
    return Math.round(c.getResources().getDisplayMetrics().density * n);
  }

  static int color(Context c, int res) {
    return c.getColor(res);
  }

  static Typeface medium() {
    return Typeface.create("sans-serif-medium", Typeface.NORMAL);
  }

  static boolean wide(Context c) {
    return c.getResources().getConfiguration().screenWidthDp >= 600;
  }

  static GradientDrawable rounded(Context c, int fill, int radiusDp) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(fill);
    d.setCornerRadius(dp(c, radiusDp));
    return d;
  }

  /** Outlined variant used by the selected (non-CTA) option buttons. */
  static GradientDrawable roundedStroke(
      Context c, int fill, int stroke, int strokeDp, int radiusDp) {
    GradientDrawable d = rounded(c, fill, radiusDp);
    d.setStroke(dp(c, strokeDp), stroke);
    return d;
  }

  // ---- Layout ----

  /**
   * v1.2.9 (PadCTS v1.2.8 parity): host container whose width is capped at {@link
   * #READABLE_WIDTH} dp (960) so the top bar lines up with the centred page on wide/landscape
   * tablets (before, the page was clamped and centred while the top bar stayed at the far left
   * edge).
   */
  static LinearLayout clamped(Context c) {
    LinearLayout l = new Clamped(c, dp(c, READABLE_WIDTH));
    l.setOrientation(LinearLayout.HORIZONTAL);
    return l;
  }

  /** A page body whose width is capped for readable line lengths on large screens. */
  static LinearLayout page(Context c) {
    return page(c, UiSpec.PAGE_BOTTOM_PADDING);
  }

  /**
   * Page body with extra bottom padding so the floating Liquid Glass capsule navigation bar never
   * covers the last row or button (bar 72 + margin 16 + breathing room → 120 dp = 5 × 24).
   */
  static LinearLayout page(Context c, int bottomDp) {
    LinearLayout l = new Clamped(c, dp(c, READABLE_WIDTH));
    l.setOrientation(LinearLayout.VERTICAL);    int side = wide(c) ? UiSpec.PAGE_SIDE_WIDE : UiSpec.PAGE_SIDE_NARROW;
    l.setPadding(dp(c, side), dp(c, UiSpec.GROUP_GAP), dp(c, side), dp(c, bottomDp));
    return l;
  }

  static View scroll(LinearLayout l) {
    ScrollView s = new ScrollView(l.getContext());
    s.setFillViewport(true);
    s.setClipToPadding(false);
    s.setVerticalScrollBarEnabled(false);
    s.addView(l, new android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
    return s;
  }

  /** Buttons side by side on wide screens, stacked on phones (16 dp above the group). */
  static LinearLayout actions(LinearLayout parent) {
    Context c = parent.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setOrientation(wide(c) ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, UiSpec.TWO), 0, 0);
    parent.addView(row, p);
    return row;
  }

  /**
   * Always-vertical button column for dialog boxes: a dialog is at most 520 dp wide, and side by
   * side the update-blocked dialog's long labels do not fit their half-width cell in any language.
   */
  static LinearLayout buttonColumn(LinearLayout parent) {
    Context c = parent.getContext();
    LinearLayout col = new LinearLayout(c);
    col.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
    parent.addView(col, p);
    return col;
  }

  /** 1 dp thin horizontal divider row between accordion rows (Nothing OS · Apple Settings). */
  static void rowDivider(LinearLayout parent) {
    Context c = parent.getContext();
    View line = new View(c);
    line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    line.setBackgroundColor(color(c, R.color.op_outline));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1)));
    p.setMargins(0, 0, 0, 0);
    parent.addView(line, p);
  }

  /** Section divider with 24 dp above and 16 dp below (group gap). */
  static void divider(LinearLayout parent) {
    Context c = parent.getContext();
    View line = new View(c);
    line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    line.setBackgroundColor(color(c, R.color.op_outline));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1)));
    p.setMargins(0, dp(c, UiSpec.SECTION_GAP), 0, dp(c, UiSpec.TWO));
    parent.addView(line, p);
  }

  /**
   * v1.2.7 status hero on the pure #FFFFFF/#000000 background: one 34 sp bold headline
   * (32–36 sp range, −0.02em) + optional refresh button (48 × 48 dp) and a 1–2 line summary.
   * v1.2.8: the headline auto-sizes with {@link HeroFit} — growth is capped at 1.3× (44.2 sp) and
   * the text may shrink to 28 sp so large system fonts (1.3–2.0×) and narrow windows still fit
   * in two lines instead of clipping.
   */
  static TextView hero(LinearLayout page, String headline, String summary, Runnable refresh) {
    Context c = page.getContext();
    LinearLayout block = new LinearLayout(c);
    block.setOrientation(LinearLayout.VERTICAL);
    LinearLayout top = new LinearLayout(c);
    top.setGravity(Gravity.CENTER_VERTICAL);
    TextView h = new TextView(c);
    h.setText(headline);
    float fontScale = c.getResources().getConfiguration().fontScale;
    h.setTextSize(TypedValue.COMPLEX_UNIT_SP, UiTokens.HERO_SP);
    // v1.2.8: 34 sp capped at 1.3× font growth (44.2 sp) and auto-shrunk to 28 sp to fit 2 lines.
    int heroMinSp = HeroFit.minTextSizeSp(fontScale);
    int heroMaxSp = HeroFit.maxTextSizeSp(fontScale);
    if (heroMaxSp > heroMinSp) {
      h.setAutoSizeTextTypeUniformWithConfiguration(
          heroMinSp, heroMaxSp, 1, TypedValue.COMPLEX_UNIT_SP);
    } else {
      h.setTextSize(TypedValue.COMPLEX_UNIT_SP, heroMaxSp);
    }
    h.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    h.setLetterSpacing(UiTokens.HERO_LETTER_SPACING);
    h.setTextColor(color(c, R.color.op_text));
    h.setSingleLine(false);
    h.setMaxLines(2);
    h.setEllipsize(TextUtils.TruncateAt.END);
    h.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    top.addView(h, new LinearLayout.LayoutParams(0, -2, 1f));
    if (refresh != null) {
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48));
      rp.setMargins(dp(c, UiSpec.GROUP_GAP), 0, 0, 0);
      top.addView(iconButton(c, R.drawable.op_ic_refresh, Lang.t("refresh_desc"), refresh), rp);
    }
    block.addView(top, new LinearLayout.LayoutParams(-1, -2));
    if (summary != null && !summary.isEmpty()) {
      TextView sum = new TextView(c);
      sum.setText(summary);
      sum.setTextSize(BODY);
      sum.setTextColor(color(c, R.color.op_text_secondary));
      sum.setLineSpacing(0, 1.18f);
      sum.setSingleLine(false);
      sum.setMaxLines(2);
      sum.setEllipsize(TextUtils.TruncateAt.END);
      LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
      sp.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
      block.addView(sum, sp);
    }
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, dp(c, UiSpec.TWO));
    page.addView(block, p);
    return h;
  }

  /**
   * Large sample sentence preview under the hero: the default 22 sp, drawn with the picked font
   * when one is loaded ({@code tf == null} → system default). Max 3 lines, ellipsized.
   */
  static TextView heroSample(LinearLayout parent, String sentence, Typeface tf) {
    return heroSample(parent, sentence, tf, PreviewSize.DEFAULT_SP);
  }

  /**
   * v1.3.0: the same hero sample at the user's preview font size (12–40 sp, default 22 sp; the
   * value is clamped so a corrupt caller can never pass 0 or a huge size). Larger sizes get one
   * extra line before ellipsis so the sample stays readable at 30–40 sp.
   */
  static TextView heroSample(LinearLayout parent, String sentence, Typeface tf, int sp) {
    Context c = parent.getContext();
    int size = PreviewSize.clamp(sp);
    TextView sample = new TextView(c);
    sample.setText(sentence);
    sample.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
    sample.setTypeface(tf == null ? Typeface.DEFAULT : tf);
    sample.setTextColor(color(c, R.color.op_text));
    sample.setLineSpacing(0, 1.15f);
    sample.setSingleLine(false);
    sample.setMaxLines(size > 28 ? 4 : 3);
    sample.setEllipsize(TextUtils.TruncateAt.END);
    sample.setContentDescription(
        Lang.t("preview_label") + ", " + PreviewSize.label(size) + ", " + sentence);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(c, UiSpec.TWO));
    parent.addView(sample, p);
    return sample;
  }

  /** v1.2.7 single-color capsule CTA (56 dp tall, radius 28, full width) — one core action. */
  static Button ctaButton(LinearLayout parent, String title, Runnable action) {
    Context c = parent.getContext();
    Button b = new Button(c);
    b.setText(title);
    b.setAllCaps(false);
    b.setTextSize(BODY + 1);
    b.setTypeface(medium());
    b.setTextColor(color(c, R.color.op_on_primary));
    b.setStateListAnimator(null);
    b.setBackgroundTintList(null);
    int radius = UiTokens.CTA_RADIUS_DP;
    b.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf((color(c, R.color.op_on_primary) & 0x00ffffff) | 0x33000000),
            rounded(c, color(c, R.color.op_primary), radius),
            rounded(c, 0xffffffff, UiTokens.concentric(radius, 4))));
    b.setMinHeight(dp(c, UiTokens.CTA_HEIGHT_DP));
    b.setMinimumHeight(dp(c, UiTokens.CTA_HEIGHT_DP));
    b.setPadding(dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP));
    b.setSingleLine(true);
    b.setEllipsize(TextUtils.TruncateAt.END);
    b.setGravity(Gravity.CENTER);
    b.setOnClickListener(v -> action.run());
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(c, UiSpec.GROUP_GAP));
    parent.addView(b, p);
    return b;
  }

  // ---- Text ----

  private static TextView styled(
      LinearLayout parent, String value, int size, int colorRes, boolean emphasis) {
    Context c = parent.getContext();
    TextView t = new TextView(c);
    t.setText(value);
    t.setTextSize(size);
    t.setTextColor(color(c, colorRes));
    if (emphasis) t.setTypeface(medium());
    t.setLineSpacing(0, 1.18f);
    parent.addView(t);
    return t;
  }

  static TextView title(LinearLayout parent, String value) {
    TextView t = styled(parent, value, TITLE, R.color.op_text, true);
    t.setPadding(0, 0, 0, dp(parent.getContext(), UiSpec.GROUP_GAP));
    return t;
  }

  static TextView heading(LinearLayout parent, String value) {
    TextView t = styled(parent, value, HEADING, R.color.op_text, true);
    t.setPadding(
        0, dp(parent.getContext(), UiSpec.GROUP_GAP), 0, dp(parent.getContext(), UiSpec.GROUP_GAP));
    return t;
  }

  /** Section title inside a panel (GUIDE sections, step titles): emphasized, 24 dp top gap. */
  static TextView subheading(LinearLayout parent, String value) {
    Context c = parent.getContext();
    TextView t = styled(parent, value, HEADING - 2, R.color.op_text, true);
    t.setPadding(0, dp(c, UiSpec.SECTION_GAP), 0, dp(c, UiSpec.GROUP_GAP));
    return t;
  }

  static TextView body(LinearLayout parent, String value) {
    TextView t = styled(parent, value, BODY, R.color.op_text_secondary, false);
    t.setLineSpacing(0, 1.24f);
    t.setPadding(0, 0, 0, dp(parent.getContext(), UiSpec.GROUP_GAP));
    return t;
  }

  static TextView caption(LinearLayout parent, String value) {
    TextView t = styled(parent, value, CAPTION, R.color.op_text_muted, false);
    t.setLineSpacing(0, 1.16f);
    t.setPadding(0, 0, 0, dp(parent.getContext(), UiSpec.GROUP_GAP));
    return t;
  }

  /**
   * v1.3.13 (PadCTS v1.3.15 parity): a full-width tappable caption row for a failed download
   * record — opens the detail dialog. 48 dp minimum touch target, focusable and clickable with a
   * ripple, wraps up to 4 lines at large fonts, no decorative icon. TalkBack reads
   * {@code contentDesc} (the visible line plus "tap to see the error reason"), set by the caller.
   */
  static LinearLayout detailRow(
      LinearLayout parent, String value, String contentDesc, Runnable action) {
    return detailRow(parent, value, contentDesc, action, null);
  }

  /**
   * v1.3.14 (PadCTS v1.3.16 · SmoothOS v0.5.4 parity): the same 48 dp detail row with an optional
   * long-press action — a failed download row long-pressed copies its masked detail (TalkBack
   * exposes the long click as a standard action).
   */
  static LinearLayout detailRow(
      LinearLayout parent,
      String value,
      String contentDesc,
      Runnable action,
      Runnable longPressAction) {
    Context c = parent.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    row.setClickable(true);
    row.setFocusable(true);
    row.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            null,
            rounded(c, 0xffffffff, UiSpec.INNER_RADIUS)));
    row.setContentDescription(contentDesc);
    TextView label = new TextView(c);
    label.setText(value);
    label.setTextSize(CAPTION);
    label.setTextColor(color(c, R.color.op_text_secondary));
    label.setLineSpacing(0, 1.16f);
    label.setSingleLine(false);
    label.setMaxLines(4);
    label.setEllipsize(TextUtils.TruncateAt.END);
    label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    row.addView(label, new LinearLayout.LayoutParams(-1, -2));
    row.setOnClickListener(v -> action.run());
    if (longPressAction != null) {
      row.setLongClickable(true);
      row.setOnLongClickListener(
          v -> {
            longPressAction.run();
            return true;
          });
    }
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(c, UiSpec.GROUP_GAP));
    parent.addView(row, p);
    return row;
  }

  /**
   * v1.3.14: a ScrollView that never grows taller than {@code maxPx} — a long failure reason
   * (200 chars at 1.15×) scrolls inside the download-detail dialog instead of pushing its
   * buttons off a 360 dp screen. Content shorter than the cap keeps its natural height.
   */
  static ScrollView cappedScroll(Context c, View content, int maxPx) {
    final int cap = Math.max(0, maxPx);
    ScrollView sv =
        new ScrollView(c) {
          @Override
          protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            // A missing screen height (cap 0) falls back to the normal measure so the body never
            // collapses to zero height.
            if (cap <= 0) {
              super.onMeasure(widthMeasureSpec, heightMeasureSpec);
              return;
            }
            super.onMeasure(
                widthMeasureSpec,
                View.MeasureSpec.makeMeasureSpec(cap, View.MeasureSpec.AT_MOST));
          }
        };
    sv.setFillViewport(false);
    sv.setVerticalScrollBarEnabled(true);
    sv.addView(
        content,
        new android.widget.FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return sv;
  }

  /** Selectable monospace box for raw device output (concentric 8 dp radius inside a panel). */
  static TextView output(LinearLayout parent, String value) {
    Context c = parent.getContext();
    TextView t = new TextView(c);
    t.setText(value);
    t.setTextSize(CAPTION);
    t.setTypeface(Typeface.MONOSPACE);
    t.setTextColor(color(c, R.color.op_text_secondary));
    t.setTextIsSelectable(true);
    t.setBackground(rounded(c, color(c, R.color.op_surface_high), UiSpec.INNER_RADIUS));
    t.setPadding(
        dp(c, UiSpec.TWO), dp(c, UiSpec.TWO), dp(c, UiSpec.TWO), dp(c, UiSpec.TWO));
    t.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, dp(c, UiSpec.GROUP_GAP));
    parent.addView(t, p);
    return t;
  }

  /** Page title with an optional one-line summary and an optional trailing action. */
  static void header(LinearLayout page, String title, String summary, View trailing) {
    Context c = page.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout words = new LinearLayout(c);
    words.setOrientation(LinearLayout.VERTICAL);
    TextView t = styled(words, title, DISPLAY, R.color.op_text, false);
    t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    if (summary != null) {
      TextView s = styled(words, summary, BODY, R.color.op_text_secondary, false);
      s.setLineSpacing(0, 1.22f);
      s.setPadding(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
    }
    row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
    if (trailing != null) {
      LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
      tp.setMargins(dp(c, UiSpec.GROUP_GAP), 0, 0, 0);
      row.addView(trailing, tp);
    }
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(c, UiSpec.SECTION_GAP));
    page.addView(row, p);
  }

  // ---- Buttons ----

  /** Tonal button for ordinary actions (16 dp concentric radius, 48 dp tall). */
  static Button button(LinearLayout l, String title, Runnable action) {
    Context c = l.getContext();
    return styledButton(
        l,
        title,
        action,
        color(c, R.color.op_primary_container),
        color(c, R.color.op_on_primary_container),
        0);
  }

  /**
   * The one filled accent CTA of a screen/section (the Apply font / Choose font capsule CTA,
   * Install update when a newer release is known, the positive button of dialogs).
   */
  static Button primaryButton(LinearLayout l, String title, Runnable action) {
    Context c = l.getContext();
    return styledButton(
        l,
        title,
        action,
        color(c, R.color.op_primary),
        color(c, R.color.op_on_primary),
        0);
  }

  /**
   * Selected option style (scope / theme / language) — tonal fill with an accent outline and
   * accent text instead of a filled accent fill, so the accent colour only marks the single core
   * CTA of the screen.
   */
  static Button selectedButton(LinearLayout l, String title, Runnable action) {
    Context c = l.getContext();
    return styledButton(
        l,
        title,
        action,
        color(c, R.color.op_surface_high),
        color(c, R.color.op_primary),
        2);
  }

  /** Button for removal, restore-to-stock and other actions that undo work. */
  static Button dangerButton(LinearLayout l, String title, Runnable action) {
    Context c = l.getContext();
    return styledButton(
        l,
        title,
        action,
        color(c, R.color.op_danger_container),
        color(c, R.color.op_danger),
        0);
  }

  private static Button styledButton(
      LinearLayout l, String title, Runnable action, int fill, int textColor, int strokePx) {
    Context c = l.getContext();
    Button b = new Button(c);
    b.setText(title);
    b.setAllCaps(false);
    b.setTextSize(BODY);
    b.setTypeface(medium());
    b.setTextColor(textColor);
    b.setStateListAnimator(null);
    b.setBackgroundTintList(null);
    GradientDrawable shape =
        roundedStroke(
            c,
            fill,
            strokePx > 0 ? color(c, R.color.op_primary) : 0x00000000,
            strokePx > 0 ? 2 : 0,
            UiTokens.BUTTON_RADIUS_DP);
    b.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf((textColor & 0x00ffffff) | 0x33000000), shape, null));
    b.setMinHeight(dp(c, UiSpec.BUTTON_HEIGHT));
    b.setMinimumHeight(dp(c, UiSpec.BUTTON_HEIGHT));
    b.setPadding(
        dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP));
    b.setOnClickListener(v -> action.run());
    LinearLayout.LayoutParams p;
    if (l.getOrientation() == LinearLayout.HORIZONTAL) {
      p = new LinearLayout.LayoutParams(0, -2, 1);
      // Adjacent buttons keep at least 8 dp between them (right gap only: left edge stays on the
      // single start line).
      p.setMargins(0, 0, dp(c, UiSpec.BUTTON_GAP), 0);
    } else {
      p = new LinearLayout.LayoutParams(-1, -2);
      p.setMargins(0, 0, 0, dp(c, UiSpec.BUTTON_GAP));
    }
    l.addView(b, p);
    return b;
  }

  static ImageView icon(Context c, int res, int tint, int sizeDp) {
    ImageView i = new ImageView(c);
    i.setImageResource(res);
    i.setImageTintList(ColorStateList.valueOf(tint));
    i.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
    return i;
  }

  static ImageButton iconButton(Context c, int res, String description, Runnable action) {
    ImageButton b = new ImageButton(c);
    b.setImageResource(res);
    b.setImageTintList(ColorStateList.valueOf(color(c, R.color.op_text_secondary)));
    b.setBackground(
        new RippleDrawable(ColorStateList.valueOf(color(c, R.color.op_outline)), null, null));
    b.setContentDescription(description);
    b.setTooltipText(description);
    b.setOnClickListener(v -> action.run());
    b.setLayoutParams(new LinearLayout.LayoutParams(dp(c, UiSpec.TOUCH_MIN), dp(c, UiSpec.TOUCH_MIN)));
    return b;
  }

  // ---- Status / readiness checklist ----

  static int levelColor(Context c, Readiness.Level level) {
    if (level == null) return color(c, R.color.op_text_secondary);
    switch (level) {
      case OK:
        return color(c, R.color.op_success);
      case WARN:
        return color(c, R.color.op_warning);
      case FAIL:
        return color(c, R.color.op_danger);
      default:
        return color(c, R.color.op_text_secondary);
    }
  }

  private static int levelContainer(Context c, Readiness.Level level) {
    if (level == null) return color(c, R.color.op_surface_high);
    switch (level) {
      case OK:
        return color(c, R.color.op_success_container);
      case WARN:
        return color(c, R.color.op_warning_container);
      case FAIL:
        return color(c, R.color.op_danger_container);
      default:
        return color(c, R.color.op_surface_high);
    }
  }

  /** Colored, text-labeled state pill: green OK, amber WARN, red FAIL, gray otherwise. */
  static TextView levelPill(Context c, Readiness.Level level, String label) {
    int fg = levelColor(c, level);
    int bg = levelContainer(c, level);
    TextView t = new TextView(c);
    t.setText(label);
    t.setTextSize(LABEL);
    t.setTypeface(medium());
    t.setLetterSpacing(0.04f);
    t.setTextColor(fg);
    t.setSingleLine(true);
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setGravity(Gravity.CENTER_VERTICAL);
    t.setBackground(rounded(c, bg, UiTokens.CTA_RADIUS_DP));
    t.setPadding(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
    GradientDrawable dot = new GradientDrawable();
    dot.setShape(GradientDrawable.OVAL);
    dot.setColor(fg);
    dot.setSize(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
    t.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, null, null, null);
    t.setCompoundDrawablePadding(dp(c, UiSpec.GROUP_GAP));
    return t;
  }

  /**
   * Tappable readiness checklist row: status dot + label + short helper line + state pill and a
   * refresh hint (or a small spinner while this row is being re-checked). The whole row is the
   * tap target with a clipped ripple, so tapping anywhere re-runs that one check.
   */
  static LinearLayout checkRow(
      LinearLayout parent,
      String item,
      Readiness.Check check,
      boolean checking,
      Runnable onTap) {
    return checkRow(parent, item, check, checking, onTap, true);
  }

  /** Read-only variant for the recovery rows — same dot/label/detail/pill layout, no tap target. */
  static LinearLayout statusRow(LinearLayout parent, Readiness.Check check) {
    return checkRow(parent, check == null ? "" : check.item, check, false, null, false);
  }

  private static LinearLayout checkRow(
      LinearLayout parent,
      String item,
      Readiness.Check check,
      boolean checking,
      Runnable onTap,
      boolean tappable) {
    Context c = parent.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(c, tappable ? UiSpec.TOUCH_MIN + UiSpec.GROUP_GAP : UiSpec.TOUCH_MIN));
    // No extra left padding: the dot starts on the panel's single left start line.
    row.setPadding(0, dp(c, UiSpec.GROUP_GAP), 0, dp(c, UiSpec.GROUP_GAP));
    if (tappable) {
      row.setClickable(true);
      row.setFocusable(true);
      row.setBackground(
          new RippleDrawable(
              ColorStateList.valueOf(color(c, R.color.op_outline)),
              null,
              rounded(c, 0xffffffff, UiSpec.INNER_RADIUS)));
      row.setContentDescription(
          check.label
              + ", "
              + check.pill
              + (checking ? Lang.t("a11y_checking") : Lang.t("a11y_tap_recheck")));
      row.setOnClickListener(v -> onTap.run());
    } else {
      row.setContentDescription(check.label + ", " + check.pill);
    }

    int dotColor = levelColor(c, check.level);
    View dot = new View(c);
    dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    GradientDrawable dotBg = new GradientDrawable();
    dotBg.setShape(GradientDrawable.OVAL);
    dotBg.setColor(dotColor);
    dot.setBackground(dotBg);
    LinearLayout.LayoutParams dp =
        new LinearLayout.LayoutParams(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
    dp.setMargins(0, 0, dp(c, UiSpec.GROUP_GAP), 0);
    row.addView(dot, dp);

    LinearLayout words = new LinearLayout(c);
    words.setOrientation(LinearLayout.VERTICAL);
    final boolean stacked =
        NarrowLayout.stackCheckPill(c.getResources().getConfiguration().screenWidthDp);
    TextView name = new TextView(c);
    name.setText(check.label);
    name.setTextSize(BODY);
    name.setTypeface(medium());
    name.setTextColor(color(c, R.color.op_text));
    if (stacked) {
      // The pill sits below the label, so the label has the whole row width: wrap a long
      // 6-language label onto at most two lines instead of cutting it to one.
      name.setSingleLine(false);
      name.setMaxLines(2);
    } else {
      name.setSingleLine(true);
    }
    name.setEllipsize(TextUtils.TruncateAt.END);
    words.addView(name);
    TextView detail = new TextView(c);
    detail.setText(check.detail);
    detail.setTextSize(CAPTION);
    detail.setTextColor(color(c, R.color.op_text_muted));
    detail.setLineSpacing(0, 1.12f);
    detail.setPadding(0, 0, 0, 0);
    words.addView(detail);
    LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, -2, 1);
    wp.setMargins(0, 0, dp(c, UiSpec.GROUP_GAP), 0);
    row.addView(words, wp);

    TextView pill = levelPill(c, check.level, check.pill);
    // In a narrow window (multi-window / split-screen, 360–480 dp) a long pill such as
    // "Нужно применить снова" would squeeze the single-line label to a few characters, so the
    // pill moves under the label instead of staying at the right edge.
    if (stacked) {
      LinearLayout.LayoutParams inline = new LinearLayout.LayoutParams(-2, -2);
      inline.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
      words.addView(pill, inline);
    } else {
      row.addView(pill, new LinearLayout.LayoutParams(-2, -2));
    }

    if (checking) {
      ProgressBar pb = new ProgressBar(c, null, android.R.attr.progressBarStyleSmall);
      pb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      pb.setIndeterminateTintList(ColorStateList.valueOf(color(c, R.color.op_primary)));
      LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(c, 16), dp(c, 16));
      pp.setMargins(dp(c, UiSpec.GROUP_GAP), 0, 0, 0);
      row.addView(pb, pp);
    } else if (tappable) {
      ImageView hint = icon(c, R.drawable.op_ic_refresh, color(c, R.color.op_text_muted), UiSpec.ICON_HINT);
      hint.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(dp(c, UiSpec.ICON_HINT), dp(c, UiSpec.ICON_HINT));
      hp.setMargins(dp(c, UiSpec.GROUP_GAP), 0, 0, 0);
      row.addView(hint, hp);
    }
    parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
    return row;
  }

  /** Neutral capsule chip for font facts (format, axes, size). */
  static TextView chip(Context c, String label, int fgRes, int bgRes) {
    TextView t = new TextView(c);
    t.setText(label);
    t.setTextSize(LABEL);
    t.setTypeface(medium());
    t.setTextColor(color(c, fgRes));
    t.setBackground(rounded(c, color(c, bgRes), UiTokens.CTA_RADIUS_DP));
    t.setPadding(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
    p.setMargins(0, 0, dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
    t.setLayoutParams(p);
    return t;
  }

  /**
   * Tappable example-sentence chip for the "compare my sentence" input. Same capsule shape
   * as {@link #chip} with a ripple, 48 dp touch height and an accessible button role.
   */
  static TextView actionChip(Context c, String label, Runnable onClick) {
    TextView t = new TextView(c);
    t.setText(label);
    t.setTextSize(LABEL);
    t.setTypeface(medium());
    t.setTextColor(color(c, R.color.op_on_primary_container));
    t.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            rounded(c, color(c, R.color.op_primary_container), UiTokens.CTA_RADIUS_DP),
            null));
    t.setPadding(
        dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP));
    t.setMinHeight(dp(c, UiSpec.TOUCH_MIN));
    t.setClickable(true);
    t.setFocusable(true);
    t.setContentDescription(Lang.f("compare_chip_desc", label));
    t.setOnClickListener(v -> onClick.run());
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
    p.setMargins(0, dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), 0);
    t.setLayoutParams(p);
    return t;
  }

  /**
   * Row of chips that flows onto extra lines when it does not fit the panel width: on a full-width
   * tablet the chips stay on one line; in a 360–480 dp window the Russian/Thai chip set wraps
   * instead of being clipped at the right edge. Chips keep their own 8 dp right / 8 dp top margins.
   */
  static ViewGroup chipFlow(Context c) {
    return new FlowLayout(c);
  }

  /**
   * v1.3.9 (PadCTS v1.3.10 parity): single-select filter chip for the update check-history
   * (전체 5 · 성공 3 · 실패 2). Selected: primary-container fill + 2 dp primary stroke; unselected:
   * surface-high fill + 1 dp outline. 48 dp touch height, ripple, TalkBack reads "&lt;label&gt;,
   * 선택됨" when selected.
   */
  static TextView filterChip(Context c, String label, boolean selected, Runnable onClick) {
    TextView t = new TextView(c);
    t.setText(label);
    t.setTextSize(CAPTION);
    t.setTypeface(medium());
    t.setTextColor(color(c, selected ? R.color.op_on_primary_container : R.color.op_text));
    GradientDrawable bg = rounded(c, color(c, selected ? R.color.op_primary_container : R.color.op_surface_high), 999);
    if (selected) {
      bg.setStroke(2 * Math.max(1, dp(c, 1)), color(c, R.color.op_primary));
    } else {
      bg.setStroke(Math.max(1, dp(c, 1)), color(c, R.color.op_outline));
    }
    t.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            bg,
            rounded(c, 0xffffffff, 999)));
    t.setPadding(dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP));
    t.setMinHeight(dp(c, UiSpec.TOUCH_MIN));
    t.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    t.setMinWidth(dp(c, UiSpec.TOUCH_MIN));
    t.setGravity(Gravity.CENTER);
    t.setClickable(true);
    t.setFocusable(true);
    t.setSelected(selected);
    t.setContentDescription(
        selected ? Lang.f("a11y_chip_selected", label) : label);
    t.setOnClickListener(v -> onClick.run());
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
    p.setMargins(0, dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), 0);
    t.setLayoutParams(p);
    return t;
  }

  /** Minimal wrap layout for chips (rows of children broken at the available width). */
  private static final class FlowLayout extends ViewGroup {
    FlowLayout(Context c) {
      super(c);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      int widthMode = MeasureSpec.getMode(widthMeasureSpec);
      int widthSize = MeasureSpec.getSize(widthMeasureSpec);
      int available =
          widthMode == MeasureSpec.UNSPECIFIED
              ? Integer.MAX_VALUE
              : Math.max(0, widthSize - getPaddingLeft() - getPaddingRight());
      int x = 0;
      int y = 0;
      int rowHeight = 0;
      int maxRow = 0;
      for (int i = 0; i < getChildCount(); i++) {
        View child = getChildAt(i);
        if (child.getVisibility() == GONE) continue;
        measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, 0);
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) child.getLayoutParams();
        int cw = child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
        int ch = child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;
        if (x > 0 && x + cw > available) {
          maxRow = Math.max(maxRow, x);
          x = 0;
          y += rowHeight;
          rowHeight = 0;
        }
        x += cw;
        rowHeight = Math.max(rowHeight, ch);
      }
      maxRow = Math.max(maxRow, x);
      int height = getPaddingTop() + y + rowHeight + getPaddingBottom();
      int measuredWidth =
          widthMode == MeasureSpec.EXACTLY
              ? widthSize
              : Math.min(maxRow + getPaddingLeft() + getPaddingRight(), widthSize);
      setMeasuredDimension(measuredWidth, resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
      int available = Math.max(0, getWidth() - getPaddingLeft() - getPaddingRight());
      int x = 0;
      int y = 0;
      int rowHeight = 0;
      for (int i = 0; i < getChildCount(); i++) {
        View child = getChildAt(i);
        if (child.getVisibility() == GONE) continue;
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) child.getLayoutParams();
        int cw = child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
        int ch = child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;
        if (x > 0 && x + cw > available) {
          x = 0;
          y += rowHeight;
          rowHeight = 0;
        }
        int left = getPaddingLeft() + x + lp.leftMargin;
        int top = getPaddingTop() + y + lp.topMargin;
        child.layout(left, top, left + child.getMeasuredWidth(), top + child.getMeasuredHeight());
        x += cw;
        rowHeight = Math.max(rowHeight, ch);
      }
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
      return new MarginLayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }

    @Override
    public LayoutParams generateLayoutParams(android.util.AttributeSet attrs) {
      return new MarginLayoutParams(getContext(), attrs);
    }

    @Override
    protected LayoutParams generateLayoutParams(LayoutParams p) {
      return p instanceof MarginLayoutParams ? p : new MarginLayoutParams(p);
    }

    @Override
    protected boolean checkLayoutParams(LayoutParams p) {
      return p instanceof MarginLayoutParams;
    }
  }

  // ---- Explanations ----

  /**
   * Flat inline note with a tone-coloured title: information, caution or a problem that needs
   * attention. No filled box and no icon inset, so its text starts on the single left alignment
   * axis and there are no nested boxes inside a panel.
   */
  static LinearLayout callout(LinearLayout parent, Tone tone, String title, String text) {
    Context c = parent.getContext();
    int fg;
    switch (tone) {
      case WARNING:
        fg = R.color.op_warning;
        break;
      case DANGER:
        fg = R.color.op_danger;
        break;
      case SUCCESS:
        fg = R.color.op_success;
        break;
      default:
        fg = R.color.op_primary;
    }
    LinearLayout box = new LinearLayout(c);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(null);
    LinearLayout words = new LinearLayout(c);
    words.setOrientation(LinearLayout.VERTICAL);
    if (title != null) {
      TextView t = styled(words, title, BODY, fg, true);
      t.setPadding(0, 0, 0, dp(c, UiSpec.GROUP_GAP));
    }
    TextView bodyText = styled(words, text, CAPTION + 1, R.color.op_text, false);
    bodyText.setLineSpacing(0, 1.18f);
    box.addView(words, new LinearLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, dp(c, UiSpec.GROUP_GAP));
    parent.addView(box, p);
    return box;
  }

  /** v1.3.7: guarded prefs snapshot for the accordion reads (empty map if getAll() throws). */
  private static java.util.Map<String, ?> prefSnapshot(
      android.content.SharedPreferences prefs) {
    if (prefs == null) return java.util.Collections.emptyMap();
    try {
      return prefs.getAll();
    } catch (RuntimeException e) {
      return java.util.Collections.emptyMap();
    }
  }

  /**
   * v1.3.12: 48 dp round background of the accordion help toggle — ripple only when the help is
   * closed, and a solid primary_container circle under the ripple when it is open (selected
   * state; a single solid fill, no gradient).
   */
  private static Drawable helpToggleBackground(Context c, boolean open) {
    Drawable content = open ? rounded(c, color(c, R.color.op_primary_container), 24) : null;
    return new RippleDrawable(
        ColorStateList.valueOf(color(c, R.color.op_outline)), content, rounded(c, 0xffffffff, 24));
  }

  /**
   * v1.2.7 divider-row accordion (Nothing OS · Apple Settings): a 48 dp header row with the
   * section title, an optional round ⓘ help toggle (48 × 48 dp) and a chevron. The whole header
   * row is the expand/collapse tap target (v1.3.12). The expanded content sits on one flat
   * surface panel ({@link LiquidGlassDrawable#card}, 24 dp radius, 24/16/24/16 padding — the
   * single left alignment axis). Open state persists under "open." + key in the "ui" preferences.
   *
   * <p>v1.2.8: the ⓘ help open state persists too ("help." + key), so a re-render (rotation,
   * dark-mode switch, row re-check, language change, process recreation) no longer closes an
   * open help text. TalkBack traversal order is explicit: title/expand → ⓘ → help text → the
   * expanded panel (pane title = section title).
   */
  static LinearLayout sectionAccordion(
      LinearLayout parent, String key, String title, String help, boolean openByDefault) {
    Context c = parent.getContext();
    android.content.SharedPreferences prefs =
        c.getSharedPreferences("ui", Context.MODE_PRIVATE);
    final String pref = AccordionPrefs.OPEN_PREFIX + key;
    // v1.3.7 (PadCTS v1.3.8 prefBool parity): one guarded snapshot of the prefs map (a damaged
    // file that makes getAll() throw falls back to an empty map) and one type-safe Boolean read
    // shared with MainActivity's orphan cleanup — a wrong-typed value falls back, never throws.
    final java.util.Map<String, ?> prefMap = prefSnapshot(prefs);
    final boolean open = AccordionPrefs.bool(prefMap, pref, openByDefault);
    final String helpPref = AccordionPrefs.HELP_PREFIX + key;
    final boolean helpOpen =
        help != null && !help.isEmpty() && AccordionPrefs.bool(prefMap, helpPref, false);

    LinearLayout block = new LinearLayout(c);
    block.setOrientation(LinearLayout.VERTICAL);
    block.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
    parent.addView(block);

    LinearLayout header = new LinearLayout(c);
    header.setOrientation(LinearLayout.HORIZONTAL);
    header.setGravity(Gravity.CENTER_VERTICAL);
    // v1.3.12 (user UI directive): the whole header row — title, empty space and the chevron —
    // is one 48 dp tap target that expands/collapses the section. Before, the click listener sat
    // on the title-only child, so tapping the chevron (or the area below it) did nothing.
    header.setId(View.generateViewId());
    header.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    header.setClickable(true);
    header.setFocusable(true);
    header.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            null,
            rounded(c, 0xffffffff, UiSpec.INNER_RADIUS)));
    header.setContentDescription(
        title + (open ? Lang.t("a11y_expanded") : Lang.t("a11y_collapsed")));

    LinearLayout tap = new LinearLayout(c);
    tap.setOrientation(LinearLayout.HORIZONTAL);
    tap.setGravity(Gravity.CENTER_VERTICAL);
    // v1.2.7 TalkBack: explicit traversal order — accordion header (title/expand) → ⓘ help →
    // help text → the expanded panel — instead of relying on the default tree order.
    // v1.3.12: tap is only the title container now (not clickable/focusable) — the header row
    // handles the tap and carries the expanded/collapsed description.
    tap.setId(View.generateViewId());
    tap.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    TextView label = new TextView(c);
    label.setText(title);
    label.setTextSize(HEADING);
    label.setTypeface(medium());
    label.setTextColor(color(c, R.color.op_text));
    label.setSingleLine(false);
    // v1.2.9 (PadCTS v1.2.8 large-font parity): 17 sp × 2.0 = 34 sp can need a third line; allow
    // 3 so long 6-language section titles are not ellipsized at big system fonts.
    label.setMaxLines(3);
    label.setEllipsize(TextUtils.TruncateAt.END);
    // v1.3.12 TalkBack: the header row's contentDescription already names the section and its
    // expanded/collapsed state, so the title child is not read a second time.
    label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    tap.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
    header.addView(tap, new LinearLayout.LayoutParams(0, -2, 1f));

    int lastHeaderId = header.getId();
    final TextView helpView;
    if (help != null && !help.isEmpty()) {
      // v1.3.12 (user UI directive): the bare question-mark glyph is replaced by a round
      // outlined ⓘ line icon (op_ic_info, 24 dp, single solid colour, 0% gradient) inside the
      // same 48 dp touch target. An open help swaps to a × (op_ic_close) with the accent tint
      // and a solid primary_container circle behind it, so open and closed are unmistakable.
      final ImageButton helpBtn = new ImageButton(c);
      helpBtn.setId(View.generateViewId());
      helpBtn.setAccessibilityTraversalAfter(lastHeaderId);
      lastHeaderId = helpBtn.getId();
      helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);
      helpBtn.setImageTintList(
          ColorStateList.valueOf(
              color(c, helpOpen ? R.color.op_primary : R.color.op_text_secondary)));
      helpBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
      helpBtn.setPadding(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
      helpBtn.setMinimumWidth(dp(c, UiSpec.TOUCH_MIN));
      helpBtn.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
      helpBtn.setClickable(true);
      helpBtn.setFocusable(true);
      helpBtn.setBackground(helpToggleBackground(c, helpOpen));
      helpBtn.setContentDescription(
          Lang.f(helpOpen ? "a11y_help_hide" : "a11y_help_show", title));
      helpBtn.setTooltipText(Lang.f(helpOpen ? "a11y_help_hide" : "a11y_help_show", title));
      helpView = new TextView(c);
      helpView.setId(View.generateViewId());
      helpView.setAccessibilityTraversalAfter(helpBtn.getId());
      helpView.setText(help);
      helpView.setTextSize(CAPTION);
      helpView.setTextColor(color(c, R.color.op_text_secondary));
      helpView.setLineSpacing(0, 1.15f);
      // v1.2.9 (PadCTS v1.2.8 TalkBack parity): the help body is a polite live region and opening
      // it announces the text right away (focus stays on the ⓘ button, whose description switches
      // to hide).
      helpView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
      helpView.setVisibility(helpOpen ? View.VISIBLE : View.GONE);
      helpBtn.setOnClickListener(
          v -> {
            boolean show = helpView.getVisibility() != View.VISIBLE;
            helpView.setVisibility(show ? View.VISIBLE : View.GONE);
            helpBtn.setImageResource(show ? R.drawable.op_ic_close : R.drawable.op_ic_info);
            helpBtn.setImageTintList(
                ColorStateList.valueOf(
                    color(c, show ? R.color.op_primary : R.color.op_text_secondary)));
            helpBtn.setBackground(helpToggleBackground(c, show));
            helpBtn.setContentDescription(
                Lang.f(show ? "a11y_help_hide" : "a11y_help_show", title));
            helpBtn.setTooltipText(Lang.f(show ? "a11y_help_hide" : "a11y_help_show", title));
            if (show) helpView.announceForAccessibility(help);
            prefs.edit().putBoolean(helpPref, show).apply();
          });
      header.addView(
          helpBtn, new LinearLayout.LayoutParams(dp(c, UiSpec.TOUCH_MIN), dp(c, UiSpec.TOUCH_MIN)));
    } else {
      helpView = null;
    }

    ImageView chevron =
        icon(c, R.drawable.op_ic_expand_more, color(c, R.color.op_text_muted), UiSpec.ICON_BUTTON);
    chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    // v1.3.12: the chevron is decoration only — it must never take the tap away from the header
    // row, so every point of the row (title, gap, chevron and its lower area) toggles alike.
    chevron.setClickable(false);
    chevron.setFocusable(false);
    header.addView(chevron, new LinearLayout.LayoutParams(dp(c, UiSpec.ICON_BUTTON), dp(c, UiSpec.ICON_BUTTON)));
    block.addView(header, new LinearLayout.LayoutParams(-1, -2));

    if (helpView != null) {
      LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
      hp.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
      block.addView(helpView, hp);
      lastHeaderId = helpView.getId();
    }

    LinearLayout panel = new LinearLayout(c);
    panel.setId(View.generateViewId());
    panel.setAccessibilityTraversalAfter(lastHeaderId);
    panel.setAccessibilityPaneTitle(title);
    panel.setOrientation(LinearLayout.VERTICAL);
    panel.setBackground(LiquidGlassDrawable.card(c));
    panel.setPadding(
        dp(c, UiTokens.PANEL_PAD_H_DP),
        dp(c, UiTokens.PANEL_PAD_V_DP),
        dp(c, UiTokens.PANEL_PAD_H_DP),
        dp(c, UiTokens.PANEL_PAD_V_DP));
    panel.setVisibility(open ? View.VISIBLE : View.GONE);
    LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, -2);
    pp.setMargins(0, dp(c, UiSpec.TWO), 0, 0);
    block.addView(panel, pp);
    chevron.setRotation(open ? 180 : 0);
    header.setOnClickListener(
        v -> {
          boolean show = panel.getVisibility() != View.VISIBLE;
          panel.setVisibility(show ? View.VISIBLE : View.GONE);
          chevron.animate().rotation(show ? 180 : 0).setDuration(150).start();
          header.setContentDescription(
              title + (show ? Lang.t("a11y_expanded") : Lang.t("a11y_collapsed")));
          prefs.edit().putBoolean(pref, show).apply();
        });
    return panel;
  }

  /** v1.3.12: height (dp) of the solid horizontal progress bar under the update progress row. */
  static final int PROGRESS_TRACK_DP = 8;

  /**
   * v1.3.12: solid horizontal progress track for the UPDATE card — an 8 dp rounded track in
   * op_track with an op_primary fill driven by the ProgressBar level (0..10000). One solid colour
   * each, 0% gradient, no blur.
   */
  static final class ProgressBarTrack extends Drawable {
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int height;
    private int level;

    ProgressBarTrack(Context c) {
      height = Math.max(2, dp(c, PROGRESS_TRACK_DP));
      trackPaint.setColor(color(c, R.color.op_track));
      fillPaint.setColor(color(c, R.color.op_primary));
    }

    @Override
    public int getIntrinsicHeight() {
      return height;
    }

    @Override
    public int getIntrinsicWidth() {
      return -1;
    }

    @Override
    protected boolean onLevelChange(int lv) {
      if (lv != level) {
        level = lv;
        invalidateSelf();
        return true;
      }
      return false;
    }

    @Override
    public void draw(Canvas canvas) {
      Rect b = getBounds();
      if (b.width() <= 0 || b.height() <= 0) return;
      float top = b.top + Math.max(0f, (b.height() - height) / 2f);
      float bottom = Math.min(b.bottom, top + height);
      float r = (bottom - top) / 2f;
      canvas.drawRoundRect(b.left, top, b.right, bottom, r, r, trackPaint);
      int lv = Math.max(0, Math.min(10000, level));
      if (lv <= 0) return;
      float width = b.right - b.left;
      float right = Math.min(b.right, b.left + Math.max(height, width * lv / 10000f));
      canvas.drawRoundRect(b.left, top, right, bottom, r, r, fillPaint);
    }

    @Override
    public void setAlpha(int alpha) {
      trackPaint.setAlpha(alpha);
      fillPaint.setAlpha(alpha);
      invalidateSelf();
    }

    @Override
    public int getAlpha() {
      return fillPaint.getAlpha();
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
      trackPaint.setColorFilter(cf);
      fillPaint.setColorFilter(cf);
      invalidateSelf();
    }

    @Override
    public int getOpacity() {
      return PixelFormat.TRANSLUCENT;
    }
  }

  /** LinearLayout capped at a maximum width, centered by its parent. */
  private static final class Clamped extends LinearLayout {
    private final int max;

    Clamped(Context c, int max) {
      super(c);
      this.max = max;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
      int size = MeasureSpec.getSize(widthSpec);
      if (size > max) widthSpec = MeasureSpec.makeMeasureSpec(max, MeasureSpec.EXACTLY);
      super.onMeasure(widthSpec, heightSpec);
    }
  }

  /**
   * v1.2.9: the EditText inside a platform NumberPicker (its editable number field), or null
   * when the platform build has none (same helper as PadCTS v1.2.9 Views.numberPickerInput).
   * Used to validate direct keypad entry on the wheel with the same rule as the number field:
   * an out-of-range text must show an error instead of being clamped silently.
   */
  static EditText numberPickerInput(View root) {
    if (root instanceof EditText) return (EditText) root;
    if (root instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) root;
      for (int i = 0; i < group.getChildCount(); i++) {
        EditText found = numberPickerInput(group.getChildAt(i));
        if (found != null) return found;
      }
    }
    return null;
  }
}
