// SPDX-License-Identifier: GPL-3.0-only
// PadFont — v1.2.8 UI/UX design tokens (pure Java, no Android imports).
package dev.warage.padfont;

/**
 * PadFont v1.2.8 — Nothing OS / Apple Settings monochrome design tokens (pure Java).
 *
 * <p>On a pure {@code #FFFFFF} (light) / {@code #000000} (dark) canvas only a subtle single-step
 * flat surface is used for expanded detail panels:
 * <ul>
 *   <li>light: canvas {@code #FFFFFF} · surface {@code #F5F6F8} · hairline {@code #E8EAED}</li>
 *   <li>dark: canvas {@code #000000} · surface {@code #141414} · hairline {@code #262626}</li>
 * </ul>
 * Background, panels and dialogs have 0 % gradients. Every nested corner follows the concentric
 * formula {@code inner = outer − padding} (tab bar 28 − 4 = 24, panel 24, button 16).
 *
 * <p><b>v1.2.7 clear crystal glass (blur 0 %)</b>: the floating tab bar only carries the iPhone
 * {@code UIGlassEffect} look — a specular rim + top lens highlight — and both the outer capsule
 * and the sliding selection pill are translucent glass (no opaque inverted pill):
 * <ul>
 *   <li>outer capsule: light white 0.22–0.35, dark white 0.08–0.14</li>
 *   <li>selection pill: light ink 0.09–0.14, dark white 0.18–0.26</li>
 *   <li>selected tab ink: light {@code #111111}, dark {@code #FFFFFF}</li>
 * </ul>
 * Same formula as PayCal v0.4.2 and PadCTS v1.2.6. Pure Java so the desktop JVM tests cover the
 * alpha ranges, contrast and tokens.
 */
public final class UiTokens {
  private UiTokens() {}

  // ---------------------------------------------------------------- canvas / surface / hairline
  /** Light canvas — #FFFFFF. */
  public static final int LIGHT_CANVAS = 0xFFFFFFFF;
  /** Dark canvas — #000000. */
  public static final int DARK_CANVAS = 0xFF000000;
  /** Light flat surface step (expanded detail panel, dialog). */
  public static final int LIGHT_SURFACE = 0xFFF5F6F8;
  /** Dark flat surface step. */
  public static final int DARK_SURFACE = 0xFF141414;
  /** Light 1dp hairline. */
  public static final int LIGHT_HAIRLINE = 0xFFE8EAED;
  /** Dark 1dp hairline. */
  public static final int DARK_HAIRLINE = 0xFF262626;

  // ---------------------------------------------------------------- spacing (8 / 16 / 24 only)
  public static final int GRID_DP = 8;
  public static final int SPACE_8_DP = 8;
  public static final int SPACE_16_DP = 16;
  public static final int SPACE_24_DP = 24;
  /** Page side padding — the single left alignment axis (16 dp narrow / 24 dp wide). */
  public static final int PAGE_SIDE_DP = SPACE_16_DP;
  public static final int WIDE_PAGE_SIDE_DP = SPACE_24_DP;
  /** Detail panel inner padding (24 dp left/right, 16 dp top/bottom). */
  public static final int PANEL_PAD_H_DP = SPACE_24_DP;
  public static final int PANEL_PAD_V_DP = SPACE_16_DP;
  /** Minimum touch target 48 × 48 dp. */
  public static final int MIN_TOUCH_DP = 48;
  /** Minimum gap between adjacent buttons 8 dp. */
  public static final int CONTROL_GAP_DP = SPACE_8_DP;

  /** True when a dp spacing value is on the 8 / 16 / 24 scale (0 = no spacing allowed). */
  public static boolean isSpacingScale(int dp) {
    return dp == 0 || dp == SPACE_8_DP || dp == SPACE_16_DP || dp == SPACE_24_DP;
  }

  /** True when a touch target meets the 48 × 48 dp minimum. */
  public static boolean meetsTouchTarget(int widthDp, int heightDp) {
    return widthDp >= MIN_TOUCH_DP && heightDp >= MIN_TOUCH_DP;
  }

  // ---------------------------------------------------------------- concentric radii (dp)
  public static final int CARD_RADIUS_DP = 24;
  public static final int CARD_INSET_DP = 12;
  public static final int CARD_INNER_RADIUS_DP = 12;
  public static final int BUTTON_RADIUS_DP = 16;
  public static final int BUTTON_INSET_DP = 4;
  public static final int BUTTON_INNER_RADIUS_DP = 12;
  /** Single-color capsule CTA (radius 28, height 56). */
  public static final int CTA_RADIUS_DP = 28;
  public static final int CTA_HEIGHT_DP = 56;
  public static final int TAB_OUTER_RADIUS_DP = 28;
  public static final int TAB_PADDING_DP = 4;
  public static final int TAB_PILL_RADIUS_DP = 24;
  public static final int TAB_HEIGHT_DP = 72;
  public static final int TAB_MARGIN_BOTTOM_DP = 16;
  public static final int PAGE_BOTTOM_DP = 120;

  /** Concentric corner formula: {@code inner = max(0, outer − padding)}. */
  public static int concentric(int outerDp, int paddingDp) {
    if (outerDp <= 0) return 0;
    return Math.max(0, outerDp - Math.max(0, paddingDp));
  }

  /** True when {@code innerDp} is concentric with {@code outerDp} and {@code paddingDp}. */
  public static boolean isConcentric(int outerDp, int paddingDp, int innerDp) {
    return outerDp >= 0 && paddingDp >= 0 && innerDp == concentric(outerDp, paddingDp);
  }

  /** Tab bar selection pill radius (concentric 28 − 4 = 24). */
  public static int tabPillRadiusDp() {
    return concentric(TAB_OUTER_RADIUS_DP, TAB_PADDING_DP);
  }

  // ---------------------------------------------------------------- typography
  /** Hero headline (status hero) 34 sp — inside the 32–36 sp range. */
  public static final float HERO_SP = 34f;
  public static final float HERO_MIN_SP = 32f;
  public static final float HERO_MAX_SP = 36f;
  /** Tight hero letter spacing −0.02em. */
  public static final float HERO_LETTER_SPACING = -0.02f;
  /** Large sample sentence preview under the hero (sp). */
  public static final float HERO_SAMPLE_SP = 22f;
  /** Caption/meta label size. */
  public static final float META_LABEL_SP = 12f;
  public static final float META_CAPTION_SP = 13f;

  // ---------------------------------------------------------------- v1.2.7 clear crystal glass
  /** Hardware accelerated — crisp translucent crystal glass (specular rim + lens). */
  public static final int GLASS_CRYSTAL = 1;
  /** Software layer fallback — no gradient rim/lens. */
  public static final int GLASS_OPAQUE_FALLBACK = 0;

  /** Outer capsule specular rim 1.5 dp. */
  public static final float SPECULAR_RIM_DP = 1.5f;
  /** Selection pill specular rim 1.25 dp. */
  public static final float PILL_RIM_DP = 1.25f;
  /** Light outer capsule white glass alpha: 0.22–0.35. */
  public static final int CAPSULE_LIGHT_ALPHA_MIN = 56;
  public static final int CAPSULE_LIGHT_ALPHA_MAX = 89;
  /** Dark outer capsule white glass alpha: 0.08–0.14. */
  public static final int CAPSULE_DARK_ALPHA_MIN = 20;
  public static final int CAPSULE_DARK_ALPHA_MAX = 36;
  /** Light selection pill ink glass alpha: 0.09–0.14; v1.2.8 floor 26 (0.102) for device contrast. */
  public static final int PILL_LIGHT_ALPHA_MIN = 26;
  public static final int PILL_LIGHT_ALPHA_MAX = 36;
  /** Dark selection pill white glass alpha: 0.18–0.26; v1.2.8 floor 51 (0.20) for device contrast. */
  public static final int PILL_DARK_ALPHA_MIN = 51;
  public static final int PILL_DARK_ALPHA_MAX = 66;
  /** Selected tab icon/label ink: light #111111 / dark #FFFFFF. */
  public static final int SELECTED_INK_LIGHT = 0xFF111111;
  public static final int SELECTED_INK_DARK = 0xFFFFFFFF;

  /** Glass tier from hardware acceleration (no blur: crystal or gradient-free fallback). */
  public static int crystalTier(boolean hardwareAccelerated) {
    return hardwareAccelerated ? GLASS_CRYSTAL : GLASS_OPAQUE_FALLBACK;
  }

  /**
   * Outer capsule translucent glass alpha (0..255): maximum at 0 % transparency, minimum at
   * 100 %. Light = white 0.22–0.35, dark = white 0.08–0.14.
   */
  public static int crystalCapsuleAlpha(boolean dark, int percent) {
    int p = GlassLevel.clamp(percent);
    int max = dark ? CAPSULE_DARK_ALPHA_MAX : CAPSULE_LIGHT_ALPHA_MAX;
    int min = dark ? CAPSULE_DARK_ALPHA_MIN : CAPSULE_LIGHT_ALPHA_MIN;
    return min + (int) Math.round((max - min) * (1.0 - p / 100.0));
  }

  /**
   * Selection pill translucent glass alpha (0..255): never an opaque inverted pill.
   * Light = ink 0.09–0.14, dark = white 0.18–0.26.
   */
  public static int crystalPillAlpha(boolean dark, int percent) {
    int p = GlassLevel.clamp(percent);
    int max = dark ? PILL_DARK_ALPHA_MAX : PILL_LIGHT_ALPHA_MAX;
    int min = dark ? PILL_DARK_ALPHA_MIN : PILL_LIGHT_ALPHA_MIN;
    return min + (int) Math.round((max - min) * (1.0 - p / 100.0));
  }

  /** Outer capsule glass tint RGB — white glass in both themes (alpha carries the shade). */
  public static int crystalCapsuleRgb(boolean dark) {
    return 0x00FFFFFF;
  }

  /** Selection pill glass tint RGB — light ink / dark white. */
  public static int crystalPillRgb(boolean dark) {
    return dark ? 0x00FFFFFF : 0x000000;
  }

  /** Selected tab icon/label ink (light #111111 / dark #FFFFFF). */
  public static int selectedTabInk(boolean dark) {
    return dark ? SELECTED_INK_DARK : SELECTED_INK_LIGHT;
  }

  /** Flat surface step (expanded detail panel, dialog). */
  public static int surface(boolean dark) {
    return dark ? DARK_SURFACE : LIGHT_SURFACE;
  }

  /** 1 dp hairline. */
  public static int hairline(boolean dark) {
    return dark ? DARK_HAIRLINE : LIGHT_HAIRLINE;
  }

  /** Canvas colour. */
  public static int canvas(boolean dark) {
    return dark ? DARK_CANVAS : LIGHT_CANVAS;
  }

  // ------------------------------------------- v2.0.2 GuardWire crystal glass (LiquidDroid port)
  // The GuardWire crystal-glass renderer (AgslLens/CrystalGlass/CrystalGlassDrawable) feeds an
  // opaque monochrome glass body colour to the LiquidDroid-adapted AGSL lens; these tokens mirror
  // GuardWire's optics: power/depth per piece, #FFFFFF/#000000-family base tones and layer alpha.
  /** AGSL lens optic strength (power) and depth per glass piece. */
  public static final float GLASS_POWER_CAPSULE = 0.72f;
  public static final float GLASS_DEPTH_CAPSULE = 0.00f;
  public static final float GLASS_POWER_PILL = 0.88f;
  public static final float GLASS_DEPTH_PILL = 0.36f;
  public static final float GLASS_POWER_BUTTON = 0.78f;
  public static final float GLASS_DEPTH_BUTTON = 0.14f;
  public static final float GLASS_POWER_CHIP = 0.74f;
  public static final float GLASS_DEPTH_CHIP = 0.08f;
  /** Opaque monochrome glass body tones fed to the lens shader (light/dark). */
  public static final int GLASS_BASE_CAPSULE_LIGHT = 0xFFF2F2F2;
  public static final int GLASS_BASE_CAPSULE_DARK = 0xFF101010;
  public static final int GLASS_BASE_PILL_LIGHT = 0xFFD8D8D8;
  public static final int GLASS_BASE_PILL_DARK = 0xFF2E2E2E;
  public static final int GLASS_BASE_SURFACE_LIGHT = 0xFFE8E8E8;
  public static final int GLASS_BASE_SURFACE_DARK = 0xFF1C1C1C;
  public static final int GLASS_BASE_PRIMARY_LIGHT = 0xFF111111;
  public static final int GLASS_BASE_PRIMARY_DARK = 0xFFFFFFFF;
  /** GuardWire's overall AGSL crystal layer opacity at the default 35% dock transparency. */
  public static final int GLASS_ALPHA_CAPSULE_LIGHT = 0xE0;
  public static final int GLASS_ALPHA_CAPSULE_DARK = 0xD8;
  public static final int GLASS_ALPHA_PILL_LIGHT = 0xE6;
  public static final int GLASS_ALPHA_PILL_DARK = 0xE8;
  /** Chip corner radius (16dp, concentric with the 4dp inset). */
  public static final int CHIP_RADIUS_DP = 16;

  /** Opaque monochrome glass body colour for the floating dock capsule. */
  public static int glassBaseCapsule(boolean dark) {
    return dark ? GLASS_BASE_CAPSULE_DARK : GLASS_BASE_CAPSULE_LIGHT;
  }

  /** Opaque monochrome glass body colour for the sliding selection pill. */
  public static int glassBasePill(boolean dark) {
    return dark ? GLASS_BASE_PILL_DARK : GLASS_BASE_PILL_LIGHT;
  }

  /** Opaque monochrome glass body colour for surface buttons / chips. */
  public static int glassBaseSurface(boolean dark) {
    return dark ? GLASS_BASE_SURFACE_DARK : GLASS_BASE_SURFACE_LIGHT;
  }

  /**
   * v2.0.2 crystal layer opacity for the dock transparency slider (0 = opaque, 100 = clear):
   * at the default 35% it equals GuardWire's crystal alpha (capsule 0xE0 light / 0xD8 dark), 0%
   * reaches fully opaque 255, and 100% shrinks to 48% of the base so the glass stays visible.
   */
  public static int glassAlphaCapsule(boolean dark, int percent) {
    return glassAlphaAt(dark ? GLASS_ALPHA_CAPSULE_DARK : GLASS_ALPHA_CAPSULE_LIGHT, percent);
  }

  /** v2.0.2 crystal layer opacity for the sliding selection pill (see glassAlphaCapsule). */
  public static int glassAlphaPill(boolean dark, int percent) {
    return glassAlphaAt(dark ? GLASS_ALPHA_PILL_DARK : GLASS_ALPHA_PILL_LIGHT, percent);
  }

  /** Maps a 0..100 dock transparency percent onto a crystal layer alpha around its 35% base. */
  static int glassAlphaAt(int baseAlphaAtDefault, int percent) {
    int p = Math.max(0, Math.min(100, percent));
    int base = Math.max(0, Math.min(255, baseAlphaAtDefault));
    int def = GlassLevel.DEFAULT_DOCK_PERCENT;
    if (p < def) return base + (int) Math.round((255 - base) * (def - p) / (double) def);
    if (p == def) return base;
    return Math.max(0, base - (int) Math.round(base * 0.52 * (p - def) / (double) (100 - def)));
  }

  /** Multiplies an 8-bit alpha by an 8-bit drawable-alpha factor (rounded), clamped to 0..255. */
  public static int scaleAlpha(int baseAlpha, int drawableAlpha) {
    int a = Math.max(0, Math.min(255, baseAlpha));
    int f = Math.max(0, Math.min(255, drawableAlpha));
    return (a * f + 127) / 255;
  }

  /** Composites a translucent colour over an opaque background (contrast verification, pure Java). */
  public static int compositeOver(int rgbWithAlpha, int opaqueBg) {
    int a = (rgbWithAlpha >>> 24) & 0xFF;
    int fg = rgbWithAlpha & 0x00FFFFFF;
    int bg = opaqueBg & 0x00FFFFFF;
    int r = (((fg >>> 16) & 0xFF) * a + ((bg >>> 16) & 0xFF) * (255 - a)) / 255;
    int g = (((fg >>> 8) & 0xFF) * a + ((bg >>> 8) & 0xFF) * (255 - a)) / 255;
    int b = ((fg & 0xFF) * a + (bg & 0xFF) * (255 - a)) / 255;
    return 0xFF000000 | (r << 16) | (g << 8) | b;
  }
}
