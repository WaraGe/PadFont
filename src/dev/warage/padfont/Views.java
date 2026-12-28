// SPDX-License-Identifier: GPL-3.0-only
// Adapted from wolfdate25/ember's core Views.java design system (GPL-3.0-only).
// See THIRD_PARTY_NOTICES.md.
// v1.2.6: every spacing value comes from UiSpec (8 · 16 · 24 dp only), corners follow the
// concentric formula (card 24 dp / padding 16 dp → inner 8 dp), buttons are 48 dp tall with
// 8 dp gaps, and the filled accent style is reserved for the single core CTA per screen
// (Views.primaryButton); selected options use Views.selectedButton (outlined, not filled).
package dev.warage.padfont;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Shared design system (same visual language as Ember): theme-aware colors from
 * res/values[-night]/colors.xml, a small type scale, and the components every card is built from.
 */
final class Views {
  private Views() {}

  /** Type scale, in sp. */
  static final int DISPLAY = 26, TITLE = 20, HEADING = 17, BODY = 15, CAPTION = 13, LABEL = 12;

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

  /** A page body whose width is capped for readable line lengths on large screens. */
  static LinearLayout page(Context c) {
    return page(c, UiSpec.PAGE_BOTTOM_PADDING);
  }

  /**
   * Page body with extra bottom padding so the floating Liquid Glass capsule navigation bar never
   * covers the last card or button (bar 72 + margin 16 + breathing room → 120 dp = 5 × 24).
   */
  static LinearLayout page(Context c, int bottomDp) {
    LinearLayout l = new Clamped(c, dp(c, READABLE_WIDTH));
    l.setOrientation(LinearLayout.VERTICAL);
    int side = wide(c) ? UiSpec.PAGE_SIDE_WIDE : UiSpec.PAGE_SIDE_NARROW;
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

  /** Buttons side by side on wide screens, stacked on phones. */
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
   * Always-vertical button column for dialog boxes (v1.1.7). A dialog is at most 520 dp wide, and
   * side by side the update-blocked dialog's "Открыть страницу релиза" (~206 dp at 15 sp) does
   * not fit its half-width cell in any language setting, so its buttons stack.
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

  static LinearLayout card(LinearLayout parent) {
    Context c = parent.getContext();
    LinearLayout card = new LinearLayout(c);
    card.setOrientation(LinearLayout.VERTICAL);
    // v1.2.1 Liquid Glass card surface: follows the card transparency slider only (cards and
    // the dock are independent), with a clear 100% state (no tint, rim + outside shadow only).
    // v1.2.6: radius 24 dp with 16 dp padding → nested boxes use the concentric 8 dp radius.
    card.setBackground(LiquidGlassDrawable.card(c));
    card.setPadding(
        dp(c, UiSpec.CARD_PADDING),
        dp(c, UiSpec.CARD_PADDING),
        dp(c, UiSpec.CARD_PADDING),
        dp(c, UiSpec.CARD_PADDING));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(c, UiSpec.SECTION_GAP));
    parent.addView(card, p);
    return card;
  }

  static void divider(LinearLayout parent) {
    Context c = parent.getContext();
    View line = new View(c);
    line.setBackgroundColor(color(c, R.color.op_outline));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1)));
    p.setMargins(0, dp(c, UiSpec.TWO), 0, 0);
    parent.addView(line, p);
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
    t.setLineSpacing(0, 1.2f);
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

  /** Section title inside a card (GUIDE sections, step titles): body-sized, emphasized, top gap. */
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

  /** Small all-caps label above a heading. */
  static TextView overline(LinearLayout parent, String value) {
    TextView t = styled(parent, value, LABEL, R.color.op_primary, true);
    t.setLetterSpacing(0.10f);
    t.setPadding(0, 0, 0, dp(parent.getContext(), UiSpec.GROUP_GAP));
    return t;
  }

  /** Selectable monospace box for raw device output (concentric 8 dp radius inside a card). */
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

  /** Page title with a one-line summary and an optional trailing action (e.g. "다시 확인"). */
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

  /**
   * Compact tonal pill with an icon and a text label ("다시 확인"). Kept as a TextView label so
   * screen readers and uiautomator see the text. 48 dp tall touch target.
   */
  static View tonalTextButton(
      Context c, String label, int iconRes, String description, Runnable action) {
    int fg = color(c, R.color.op_on_primary_container);
    LinearLayout b = new LinearLayout(c);
    b.setOrientation(LinearLayout.HORIZONTAL);
    b.setGravity(Gravity.CENTER_VERTICAL);
    b.setClickable(true);
    b.setFocusable(true);
    b.setContentDescription(description == null ? label : description);
    b.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf((fg & 0x00ffffff) | 0x33000000),
            rounded(c, color(c, R.color.op_primary_container), UiSpec.PILL_RADIUS),
            null));
    b.setPadding(
        dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.TWO), dp(c, UiSpec.GROUP_GAP));
    b.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    ImageView i = icon(c, iconRes, fg, UiSpec.ICON_INLINE);
    b.addView(i);
    TextView t = new TextView(c);
    t.setText(label);
    t.setTextSize(CAPTION);
    t.setTypeface(medium());
    t.setTextColor(fg);
    t.setSingleLine(true);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
    lp.setMargins(dp(c, UiSpec.GROUP_GAP), 0, 0, 0);
    b.addView(t, lp);
    b.setOnClickListener(v -> action.run());
    return b;
  }

  /** Card heading trio used at the top of every card: overline, title, plain-language summary. */
  static void cardHeader(LinearLayout card, String overline, String title, String summary) {
    overline(card, overline);
    title(card, title);
    if (summary != null && !summary.isEmpty()) {
      TextView s = styled(card, summary, BODY, R.color.op_text_secondary, false);
      s.setLineSpacing(0, 1.22f);
      s.setPadding(0, 0, 0, dp(card.getContext(), UiSpec.GROUP_GAP));
    }
  }

  // ---- Buttons ----

  /** Tonal button for ordinary actions. */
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
   * The one filled accent CTA of a screen/section (Apply font on Home, Install update when a
   * newer release is known, the positive button of dialogs). Do not use for selected options.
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
   * v1.2.6: selected option style (scope / theme / language) — tonal fill with an accent outline
   * and accent text instead of a filled accent fill, so the accent colour only marks the single
   * core CTA of the screen.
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
            UiSpec.INNER_RADIUS);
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
    t.setBackground(rounded(c, bg, UiSpec.PILL_RADIUS));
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

  /**
   * v1.2.5: read-only variant for the recovery rows (pre-apply backup, post-apply verify state,
   * boot hook, last apply time) under the readiness checklist — same dot/label/detail/pill layout,
   * no tap target, no ripple and no refresh hint.
   */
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
    // No extra left padding: the dot starts on the card's single left start line.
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
    // v1.1.6: in a narrow window (multi-window / split-screen, 360–480 dp) a long pill such as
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
      pb.setIndeterminateTintList(ColorStateList.valueOf(color(c, R.color.op_primary)));
      LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(c, 16), dp(c, 16));
      pp.setMargins(dp(c, UiSpec.GROUP_GAP), 0, 0, 0);
      row.addView(pb, pp);
    } else if (tappable) {
      ImageView hint = icon(c, R.drawable.op_ic_refresh, color(c, R.color.op_text_muted), UiSpec.ICON_HINT);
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
    t.setBackground(rounded(c, color(c, bgRes), UiSpec.PILL_RADIUS));
    t.setPadding(dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
    p.setMargins(0, 0, dp(c, UiSpec.GROUP_GAP), dp(c, UiSpec.GROUP_GAP));
    t.setLayoutParams(p);
    return t;
  }

  /**
   * v1.2.5: tappable example-sentence chip for the "compare my sentence" input. Same capsule shape
   * as {@link #chip} with a ripple, 48 dp touch height and an accessible button role (v1.2.6
   * touch-target rule).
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
            rounded(c, color(c, R.color.op_primary_container), UiSpec.PILL_RADIUS),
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
   * Row of chips that flows onto extra lines when it does not fit the card width (v1.1.6).
   * On a full-width tablet the chips stay on one line like before; in a 360–480 dp window the
   * Russian/Thai chip set (format · axes · size, Korean · Latin) wraps instead of being clipped
   * at the right card edge. Chips keep their own 8 dp right / 8 dp top margins as the gaps.
   */
  static ViewGroup chipFlow(Context c) {
    return new FlowLayout(c);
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

  /** Highlighted note with an icon: information, caution or a problem that needs attention. */
  static LinearLayout callout(LinearLayout parent, Tone tone, String title, String text) {
    Context c = parent.getContext();
    int fg, bg, glyph;
    switch (tone) {
      case WARNING:
        fg = R.color.op_warning;
        bg = R.color.op_warning_container;
        glyph = R.drawable.op_ic_warning;
        break;
      case DANGER:
        fg = R.color.op_danger;
        bg = R.color.op_danger_container;
        glyph = R.drawable.op_ic_warning;
        break;
      case SUCCESS:
        fg = R.color.op_success;
        bg = R.color.op_success_container;
        glyph = R.drawable.op_ic_check_circle;
        break;
      default:
        fg = R.color.op_primary;
        bg = R.color.op_primary_container;
        glyph = R.drawable.op_ic_info;
    }
    LinearLayout box = new LinearLayout(c);
    // Concentric 8 dp radius inside the 24 dp / 16 dp padded card.
    box.setBackground(rounded(c, color(c, bg), UiSpec.INNER_RADIUS));
    box.setPadding(
        dp(c, UiSpec.TWO), dp(c, UiSpec.TWO), dp(c, UiSpec.TWO), dp(c, UiSpec.TWO));
    ImageView i = icon(c, glyph, color(c, fg), UiSpec.ICON_INLINE);
    ((LinearLayout.LayoutParams) i.getLayoutParams()).setMargins(0, 0, dp(c, UiSpec.GROUP_GAP), 0);
    box.addView(i);
    LinearLayout words = new LinearLayout(c);
    words.setOrientation(LinearLayout.VERTICAL);
    if (title != null) {
      TextView t = styled(words, title, BODY, fg, true);
      t.setPadding(0, 0, 0, dp(c, UiSpec.GROUP_GAP));
    }
    TextView bodyText = styled(words, text, CAPTION + 1, R.color.op_text, false);
    bodyText.setLineSpacing(0, 1.18f);
    box.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, dp(c, UiSpec.GROUP_GAP));
    parent.addView(box, p);
    return box;
  }

  /** Collapsible section; its open/closed state is remembered under the given key. */
  static LinearLayout disclosure(
      LinearLayout parent, String title, String key, boolean openByDefault) {
    Context c = parent.getContext();
    android.content.SharedPreferences prefs =
        c.getSharedPreferences("ui", Context.MODE_PRIVATE);
    String pref = "open." + key;
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(c, UiSpec.TOUCH_MIN));
    row.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            null,
            rounded(c, 0xffffffff, UiSpec.INNER_RADIUS)));
    TextView label = new TextView(c);
    label.setText(title);
    label.setTextSize(BODY);
    label.setTypeface(medium());
    label.setTextColor(color(c, R.color.op_primary));
    row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
    ImageView chevron = icon(c, R.drawable.op_ic_expand_more, color(c, R.color.op_primary), UiSpec.ICON_BUTTON);
    row.addView(chevron);
    LinearLayout content = new LinearLayout(c);
    content.setOrientation(LinearLayout.VERTICAL);
    boolean open = prefs.getBoolean(pref, openByDefault);
    content.setVisibility(open ? View.VISIBLE : View.GONE);
    chevron.setRotation(open ? 180 : 0);
    row.setContentDescription(
        title + (open ? Lang.t("a11y_expanded") : Lang.t("a11y_collapsed")));
    row.setOnClickListener(
        v -> {
          boolean show = content.getVisibility() != View.VISIBLE;
          content.setVisibility(show ? View.VISIBLE : View.GONE);
          chevron.animate().rotation(show ? 180 : 0).setDuration(150).start();
          row.setContentDescription(
              title + (show ? Lang.t("a11y_expanded") : Lang.t("a11y_collapsed")));
          prefs.edit().putBoolean(pref, show).apply();
        });
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, dp(c, UiSpec.GROUP_GAP), 0, 0);
    parent.addView(row, rp);
    parent.addView(content, new LinearLayout.LayoutParams(-1, -2));
    return content;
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
}
