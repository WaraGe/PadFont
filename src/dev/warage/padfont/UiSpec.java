// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java design tokens for the v1.2.6 UI/UX rules (no Android imports).
package dev.warage.padfont;

/**
 * The v1.2.6 design tokens derived from the three UI references:
 *
 * <ul>
 *   <li><b>Concentric corners</b> (reel 1): a nested rounded box uses
 *       {@code inner = outer − padding}. Cards are 24 dp with 16 dp padding, so boxes inside a
 *       card use 8 dp. The floating liquid glass tab bar is 28 dp with 4 dp padding, so its
 *       selection pill is 24 dp — the same formula as the rn-liquid-glass-bottom-tabs bar.
 *   <li><b>Elevation</b> (reel 1): only two shadow levels — cards (1) and floating surfaces
 *       (2: tab bar, dialog). Nothing else casts a shadow.
 *   <li><b>Accent</b> (reel 1): one filled accent CTA per screen; selected options use an
 *       outlined "selected" style instead of a filled primary fill.
 *   <li><b>Spacing scale</b> (reel 2): margins and paddings use 8, 16 or 24 dp only. Items in
 *       the same group sit 8 dp apart; groups are separated by 24 dp. Every column shares one
 *       left start line (the card content edge). Touch targets are at least 48×48 dp and
 *       adjacent buttons keep at least 8 dp between them.
 * </ul>
 */
public final class UiSpec {
  private UiSpec() {}

  // ---- Spacing scale (8 · 16 · 24 dp only) ----
  public static final int ONE = 8;
  public static final int TWO = 16;
  public static final int THREE = 24;
  public static final int[] SPACING_SCALE = {ONE, TWO, THREE};

  /** Same-group gap. */
  public static final int GROUP_GAP = ONE;

  /** Gap between two groups / sections / cards. */
  public static final int SECTION_GAP = THREE;

  /** Page side padding on narrow windows and on wide screens. */
  public static final int PAGE_SIDE_NARROW = ONE * 2;
  public static final int PAGE_SIDE_WIDE = THREE;

  // ---- Radii (concentric: inner = outer − padding) ----
  public static final int CARD_RADIUS = THREE; // 24
  public static final int CARD_PADDING = TWO; // 16
  public static final int INNER_RADIUS = CARD_RADIUS - CARD_PADDING; // 8

  public static final int BAR_OUTER_RADIUS = 28;
  public static final int BAR_PADDING = 4;
  public static final int BAR_INNER_RADIUS = BAR_OUTER_RADIUS - BAR_PADDING; // 24
  public static final int BAR_HEIGHT = 72; // 3 × 24
  public static final int BAR_BOTTOM_MARGIN = TWO; // 16
  public static final int BAR_MAX_WIDTH = 440;
  public static final int BAR_MIN_WIDTH = 240;

  public static final int DIALOG_RADIUS = CARD_RADIUS; // 24
  public static final int DIALOG_PADDING = CARD_PADDING; // 16
  public static final int DIALOG_INNER_RADIUS = DIALOG_RADIUS - DIALOG_PADDING; // 8

  /** Pill / capsule radius: fully rounded. */
  public static final int PILL_RADIUS = 999;

  // ---- Touch & button rules ----
  public static final int TOUCH_MIN = 48;
  public static final int BUTTON_HEIGHT = 48;
  public static final int BUTTON_GAP = ONE; // 8 dp between adjacent buttons

  // ---- Elevation: only two shadow levels ----
  public static final int ELEVATION_FLAT = 0;
  public static final int ELEVATION_CARD = 1;
  public static final int ELEVATION_FLOATING = 2;

  // ---- Icon set (one 24dp Material set, consistent rendered sizes) ----
  public static final int ICON_INLINE = 20;
  public static final int ICON_HINT = 16;
  public static final int ICON_BUTTON = 24;
  public static final int ICON_TAB = 24;

  /** Scroll content bottom padding: tab bar 72 + margin 16 + breathing room 32 = 120 (5 × 24). */
  public static final int PAGE_BOTTOM_PADDING = THREE * 5;

  /**
   * Concentric corner formula: the radius of a box nested inside an outer box of radius
   * {@code outerDp} with {@code paddingDp} of space between them.
   */
  public static int concentric(int outerDp, int paddingDp) {
    return Math.max(0, outerDp - paddingDp);
  }

  /** True when {@code dp} is one of the three spacing steps (8, 16, 24). */
  public static boolean isSpacing(int dp) {
    return dp == ONE || dp == TWO || dp == THREE;
  }

  /** Snaps a dp value to the nearest spacing step (ties round up: 12 → 16, 20 → 24). */
  public static int snapSpacing(int dp) {
    if (dp < (ONE + TWO) / 2) return ONE;
    if (dp < (TWO + THREE) / 2) return TWO;
    return THREE;
  }

  /** True when {@code dp} sits on the 8 dp grid (0 included). */
  public static boolean onGrid(int dp) {
    return dp >= 0 && dp % ONE == 0;
  }

  /** Elevation level for a surface role name: "flat", "card" or "floating". */
  public static int elevationFor(String role) {
    if ("card".equals(role)) return ELEVATION_CARD;
    if ("floating".equals(role)) return ELEVATION_FLOATING;
    return ELEVATION_FLAT;
  }
}
