// SPDX-License-Identifier: GPL-3.0-only
// PadFont — narrow-window (multi-window / split-screen) layout rules. Pure Java (no Android
// imports) so LongLabelTest can verify the label budget at 360–480 dp on the desktop JVM.
package dev.warage.padfont;

/**
 * Layout decisions for narrow windows (v1.1.6).
 *
 * <p>On a tablet in full screen (≥ 600 dp wide) the 5-up launcher icon row and the single-line
 * readiness rows (label | pill | refresh hint) have plenty of room. In a multi-window or
 * split-screen window the same screen can be only 360–480 dp wide:
 *
 * <ul>
 *   <li>5 icon cells get ~58 dp each at 360 dp, less than the widest 12 sp icon label
 *       (Thai "ไทเทเนียม" ≈ 96 dp, Japanese "バーガンディ" ≈ 72 dp) — the single-line label is
 *       clipped. Below {@link #ICON_FIVE_MIN_DP} the grid uses {@link #ICON_THREE_COLUMNS}
 *       columns (3 + 2 with a spacer) so every label fits.
 *   <li>a right-hand state pill such as Russian "Нужно применить снова" takes ~200 dp, leaving
 *       the single-line label of a readiness row almost no width at 360 dp. Below the full-width
 *       tablet threshold ({@link #WIDE_MIN_DP}) the pill moves under the label instead.
 *   <li>the font-fact chips (format · axes · size, Korean/Latin) are wider than a 360–480 dp card
 *       in Russian/Thai, so their row flows onto extra lines ({@code Views.chipFlow}).
 * </ul>
 */
public final class NarrowLayout {
  private NarrowLayout() {}

  /** Full-width tablet layout threshold, the same 600 dp used by {@code Views.wide()}. */
  public static final int WIDE_MIN_DP = 600;

  /** Narrow (multi-window) range checked by the tests: 360 dp … 480 dp. */
  public static final int NARROW_MIN_DP = 360;
  public static final int NARROW_MAX_DP = 480;

  /**
   * From this screen width up the card content (screen − 2×16 side − 2×18 card padding) divided
   * by 5 still leaves ≥ 96 dp per icon cell, enough for the widest 12 sp icon label.
   */
  public static final int ICON_FIVE_MIN_DP = 560;

  public static final int ICON_FIVE_COLUMNS = 5;
  public static final int ICON_THREE_COLUMNS = 3;

  /**
   * Below the full-width tablet threshold the readiness state pill is placed under the label
   * instead of beside it: side by side, a ~200 dp pill leaves the single-line label only
   * ~90–140 dp at 360–480 dp, cutting even short labels mid-word.
   */
  public static final int STACK_PILL_BELOW_DP = WIDE_MIN_DP;

  /** 5 icon columns on full-width screens, 3 columns in narrow windows. */
  public static int iconColumns(int screenWidthDp) {
    return screenWidthDp >= ICON_FIVE_MIN_DP ? ICON_FIVE_COLUMNS : ICON_THREE_COLUMNS;
  }

  /**
   * v1.2.7: icon label size — 12 sp in the 5-up grid, 11 sp in the narrow 3-up grid (the panel's
   * 24 dp padding leaves a 93 dp cell at 360 dp, which the 12 sp Thai label overflows).
   */
  public static float iconLabelSp(int screenWidthDp) {
    return iconColumns(screenWidthDp) == ICON_THREE_COLUMNS ? 11f : 12f;
  }

  /** True when a readiness row should put its state pill under the label (narrow window). */
  public static boolean stackCheckPill(int screenWidthDp) {
    return screenWidthDp < STACK_PILL_BELOW_DP;
  }

  /** Horizontal padding of the page body for the given screen width (Views.page: 16 / 24 dp). */
  public static int pageSideDp(int screenWidthDp) {
    return screenWidthDp >= WIDE_MIN_DP ? UiTokens.WIDE_PAGE_SIDE_DP : UiTokens.PAGE_SIDE_DP;
  }

  /** Width of an expanded panel's inner content area (page side + 24 dp panel padding both sides). */
  public static float cardContentWidthDp(int screenWidthDp) {
    return screenWidthDp - 2f * pageSideDp(screenWidthDp) - 2f * UiTokens.PANEL_PAD_H_DP;
  }

  /** Width of one icon cell in an N-column icon row at the given screen width. */
  public static float iconCellWidthDp(int screenWidthDp, int columns) {
    if (columns <= 0) return 0f;
    return cardContentWidthDp(screenWidthDp) / columns;
  }

  /**
   * v1.1.7: text width left for one label in a horizontal k-up button row. The design system's
   * button (Views.styledButton) is 15 sp with 18 dp left/right padding and an 8 dp right margin
   * between buttons in a horizontal row. At 360 dp the 3-up Liquid Glass row left only ~53 dp
   * per button (~93 dp at 480 dp), so Russian "✓ Прозрачный" (~113 dp) wrapped onto two lines.
   */
  public static float buttonTextBudgetDp(int screenWidthDp, int columns) {
    if (columns <= 0) return 0f;
    float button = (cardContentWidthDp(screenWidthDp) - 8f * columns) / columns;
    return button - 36f;
  }

  /** True when a k-up horizontal button row leaves room for {@code labelDp} on one line. */
  public static boolean buttonRowFits(int screenWidthDp, int columns, float labelDp) {
    return labelDp <= buttonTextBudgetDp(screenWidthDp, columns);
  }

  /**
   * Historical v1.1.7 constant: the width from which the old 3-up Liquid Glass preset button row
   * fit the widest label (Russian "✓ Прозрачный" ≈ 108 dp): 523 dp. v1.2 replaced that row with
   * the 0–100% SeekBar slider; kept for budget checks of other k-up rows.
   */
  public static final int THREE_UP_FITS_MIN_DP = 523;

  // ---------------------------------------------------------------- v1.3.19 dialog height budget

  /**
   * v1.3.19 (PadCTS v1.3.21 · PayCal v0.2.5 · SmoothOS v0.6.0 parity): a Liquid Glass dialog box
   * may use at most this share of the screen height (85 %). The [기록 요약] dialog stacks up to
   * five buttons under a multi-line body — on a short split-screen window or with large fonts the
   * body must scroll instead of pushing the buttons off screen.
   */
  public static final int DIALOG_MAX_HEIGHT_PERCENT = 85;
  /** v1.3.19: the scroll body keeps at least this many dp even on a very short screen. */
  public static final float DIALOG_MIN_SCROLL_DP = 72f;

  /** v1.3.19: dialog box height cap in px (85 % of the screen height, 0 when unknown). */
  public static int dialogMaxHeightPx(int screenHeightPx) {
    if (screenHeightPx <= 0) return 0;
    return (int) Math.round(screenHeightPx * (DIALOG_MAX_HEIGHT_PERCENT / 100.0));
  }

  /**
   * v1.3.19: tallest the scrollable dialog body may measure — the box budget minus the fixed
   * chrome outside the scroll (padding · title · buttons), never below the minimum scroll height.
   * All values and the result are px.
   */
  public static int dialogScrollMaxPx(int budgetPx, int chromePx, int minScrollPx) {
    int budget = Math.max(0, budgetPx);
    int chrome = Math.max(0, chromePx);
    return Math.max(Math.max(0, minScrollPx), budget - chrome);
  }

  /** v1.3.19: height the scroll body actually occupies — the smaller of content and cap. */
  public static int dialogVisibleScrollPx(int contentPx, int maxHeightPx) {
    if (contentPx <= 0 || maxHeightPx <= 0) return 0;
    return Math.min(contentPx, maxHeightPx);
  }

  /**
   * v1.3.20 (PadRemote v0.1.39 ScreenFit.dialogBoxCapPx · PadCTS v1.3.21 parity): the box height
   * cap — the 85 % budget, except when the fixed chrome plus the minimum scroll floor is taller
   * (a short split-screen window with a long vertical button column): then only as tall as
   * chrome + scroll so the bottom buttons are never pushed off screen and the body still scrolls.
   */
  public static int dialogBoxCapPx(int measureCapPx, int chromePx, int scrollMaxPx) {
    int cap = Math.max(0, measureCapPx);
    int needed = Math.max(0, chromePx) + Math.max(0, scrollMaxPx);
    return Math.max(cap, needed);
  }
}
