// SPDX-License-Identifier: GPL-3.0-only
// PadFont — v1.2.7 clear Liquid Glass surface (blur 0 %).
package dev.warage.padfont;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;

/**
 * PadFont v1.2.7 clear Liquid Glass surface (blur 0 %). Same formula as PayCal v0.4.2 and
 * PadCTS v1.2.6.
 *
 * <p><b>Cards / dialogs (background layer, 0 % gradient):</b> one flat solid neutral surface
 * ({@code #F5F6F8} light / {@code #141414} dark, {@link UiTokens#surface(boolean)}) with a 1 dp
 * solid hairline ({@code #E8EAED} / {@code #262626}) and one elevation level drawn outside the
 * glass path. Panel fills follow the card transparency slider (0 % dense → 100 % clear); dialogs
 * are always opaque ({@link GlassLevel#DIALOG_FIXED_PERCENT}). No shader is ever created for
 * these surfaces.
 *
 * <p><b>Floating tab capsule ({@link #capsule}) and selection pill ({@link #indicator}) — v1.2.7
 * clear crystal glass:</b>
 * <ul>
 *   <li>no {@code RenderEffect} / backdrop blur — content behind the bar stays sharp;</li>
 *   <li>outer capsule: low-alpha clear glass ({@link UiTokens#crystalCapsuleAlpha(boolean, int)}:
 *       light white 0.22–0.35 / dark white 0.08–0.14) with a {@code 1.5 dp} white <b>specular
 *       rim</b> and a top <b>lens highlight</b> — the only place in the app that uses an alpha
 *       {@link LinearGradient}, confined to the rim/lens paints;</li>
 *   <li>selection pill (radius 24 dp = outer 28 − padding 4): <b>translucent glass</b>, never an
 *       opaque inverted pill — light = ink glass {@code rgba(0,0,0,0.09~0.14)}, dark = white
 *       glass {@code rgba(255,255,255,0.18~0.26)} + {@code 1.25 dp} specular rim + top lens;</li>
 *   <li>selected tab ink is light {@code #111111} / dark {@code #FFFFFF}
 *       ({@link UiTokens#selectedTabInk(boolean)}).</li>
 * </ul>
 *
 * <p>Safe on API 28–35: no RenderEffect / BlurMaskFilter / shadow layer. {@link #draw(Canvas)}
 * allocates nothing: every Paint, RectF and the glass Path is created in the constructor /
 * onBoundsChange.
 */
public final class LiquidGlassDrawable extends Drawable {

  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint lensPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint contactPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

  private final RectF rect = new RectF();
  private final RectF rimRect = new RectF();
  private final RectF tmp = new RectF();
  private final RectF shadowRect = new RectF();
  private final Path outerPath = new Path();
  private final Path clipPath = new Path();

  private final float density;
  private final float radius;
  private final int kind;
  private final boolean dark;
  private final int elevation;
  private final float borderWidth;
  private final float rimWidth;
  private final float shadowPad;

  private final int surfaceRgb;
  private final int hairlineColor;
  private final int capsuleBorder;
  private final int pillBorder;
  private final int rimTop;
  private final int rimMid;
  private final int rimBottom;
  private final int lensTop;
  private final int shadowColor;
  private final int contactColor;

  private int percent;
  private int tintAlpha;
  private int rimColor;
  private int fillColorArgb;
  private int borderColorArgb;
  private int alpha = 255;
  private ColorFilter colorFilter;

  private LiquidGlassDrawable(
      Context c, int kind, boolean dark, int percent, float radiusPx, int elevation) {
    Context app = c.getApplicationContext() == null ? c : c.getApplicationContext();
    this.density = app.getResources().getDisplayMetrics().density;
    this.kind = kind;
    this.dark = dark;
    this.percent = GlassLevel.clamp(percent);
    this.radius = radiusPx;
    this.elevation = elevation;
    this.shadowPad =
        Math.max(2, Math.round((elevation >= UiSpec.ELEVATION_FLOATING ? 5f : 3f) * density));
    this.borderWidth = Math.max(1f, density);
    this.rimWidth =
        Math.max(1f, density * (kind == GlassLevel.KIND_INDICATOR ? UiTokens.PILL_RIM_DP : UiTokens.SPECULAR_RIM_DP));

    surfaceRgb = UiTokens.surface(dark) & 0x00FFFFFF;
    hairlineColor = UiTokens.hairline(dark);
    if (dark) {
      capsuleBorder = 0x59E7EBF0;
      pillBorder = 0xCCFFFFFF;
      rimTop = 0xB3FFFFFF;
      rimMid = 0x1FFFFFFF;
      rimBottom = 0x59FFFFFF;
      lensTop = 0x40FFFFFF;
      shadowColor = 0x66000000;
      contactColor = 0x40000000;
    } else {
      capsuleBorder = 0x3D14202C;
      pillBorder = 0xB3FFFFFF;
      rimTop = 0xD9FFFFFF;
      rimMid = 0x1AFFFFFF;
      rimBottom = 0x80FFFFFF;
      lensTop = 0x59FFFFFF;
      shadowColor = 0x1F0B2540;
      contactColor = 0x1A0B2540;
    }

    fillPaint.setStyle(Paint.Style.FILL);
    borderPaint.setStyle(Paint.Style.STROKE);
    borderPaint.setStrokeWidth(borderWidth);
    rimPaint.setStyle(Paint.Style.STROKE);
    rimPaint.setStrokeWidth(rimWidth);
    lensPaint.setStyle(Paint.Style.FILL);
    shadowPaint.setStyle(Paint.Style.FILL);
    contactPaint.setStyle(Paint.Style.FILL);
    updateFill();
    applyPaintAlpha();
  }

  /** Floating capsule navigation bar: dock scope, concentric 28 dp corners, elevation 2. */
  public static LiquidGlassDrawable capsule(Context c) {
    return create(
        c,
        GlassLevel.KIND_DOCK,
        UiSpec.BAR_OUTER_RADIUS * c.getResources().getDisplayMetrics().density,
        UiSpec.ELEVATION_FLOATING);
  }

  /** Sliding selection pill inside the capsule bar: dock scope, 24 dp = 28 − 4 concentric radius. */
  public static LiquidGlassDrawable indicator(Context c) {
    return create(
        c,
        GlassLevel.KIND_INDICATOR,
        UiSpec.BAR_INNER_RADIUS * c.getResources().getDisplayMetrics().density,
        UiSpec.ELEVATION_FLAT);
  }

  /**
   * Update popup / dialog surface: FIXED opaque glass (dialogs are excluded from both
   * transparency sliders, so a popup over a dimmed screen always stays crisp and readable).
   */
  public static LiquidGlassDrawable dialog(Context c) {
    return new LiquidGlassDrawable(
        c,
        GlassLevel.KIND_DIALOG,
        ThemePreference.dark(c),
        GlassLevel.DIALOG_FIXED_PERCENT,
        UiSpec.DIALOG_RADIUS * c.getResources().getDisplayMetrics().density,
        UiSpec.ELEVATION_FLOATING);
  }

  /** Card / detail panel surface: card scope, 24 dp concentric corner radius, elevation 1. */
  public static LiquidGlassDrawable card(Context c) {
    return create(
        c,
        GlassLevel.KIND_CARD,
        UiSpec.CARD_RADIUS * c.getResources().getDisplayMetrics().density,
        UiSpec.ELEVATION_CARD);
  }

  private static LiquidGlassDrawable create(Context c, int kind, float radiusPx, int elevation) {
    return new LiquidGlassDrawable(
        c, kind, ThemePreference.dark(c), readPercent(c, kind), radiusPx, elevation);
  }

  /** Reads the transparency percent for this kind's own preference (dock vs card). */
  private static int readPercent(Context c, int kind) {
    try {
      SharedPreferences p = c.getSharedPreferences(GlassLevel.PREFS, Context.MODE_PRIVATE);
      // v1.3.5: type-safe pref reads via getAll() instanceof (wrong-typed value = missing).
      Object dockVal = p.getAll().get(GlassLevel.DOCK_KEY);
      Object legacyVal = p.getAll().get(GlassLevel.KEY);
      Object cardVal = p.getAll().get(GlassLevel.CARD_KEY);
      if (GlassLevel.isDockKind(kind)) {
        return GlassLevel.dockPercent(
            dockVal instanceof String ? (String) dockVal : null,
            legacyVal instanceof String ? (String) legacyVal : null);
      }
      return GlassLevel.cardPercent(cardVal instanceof String ? (String) cardVal : null);
    } catch (RuntimeException e) {
      return GlassLevel.isDockKind(kind)
          ? GlassLevel.DEFAULT_DOCK_PERCENT
          : GlassLevel.DEFAULT_CARD_PERCENT;
    }
  }

  /** True for dock surfaces (capsule + indicator); false for cards and dialogs. */
  public boolean isDockSurface() {
    return GlassLevel.isDockKind(kind);
  }

  /**
   * True for surfaces that follow a transparency slider (dock kinds and cards). Dialogs/popups
   * are excluded and stay fixed opaque regardless of either slider.
   */
  public boolean followsTransparencySlider() {
    return kind != GlassLevel.KIND_DIALOG;
  }

  /** Current transparency percent (tests / diagnostics). */
  public int transparencyPercent() {
    return percent;
  }

  /** Shadow tier: 0 indicator, 1 card, 2 floating capsule / dialog (UiSpec.ELEVATION_*). */
  public int elevation() {
    return elevation;
  }

  /** Current glass tier: crystal, clear (100 % card) or gradient-free fallback (dock only). */
  public int glassTier() {
    if (!isDockSurface()) {
      return percent >= GlassLevel.MAX_PERCENT
          ? LiquidGlassTabBarModel.TIER_CLEAR
          : LiquidGlassTabBarModel.TIER_CRYSTAL;
    }
    return LiquidGlassTabBarModel.tierFor(true);
  }

  /** Corner radius in px (concentric: capsule 28 dp, indicator 24 dp, card / dialog 24 dp). */
  public float cornerRadiusPx() {
    return radius;
  }

  /**
   * Live-updates this surface's tint for a 0–100% transparency percent (0% densest, 100% clearest).
   * Called by the Settings sliders while dragging; each slider only touches the surfaces of its
   * own scope.
   */
  public void setTransparencyPercent(int percent) {
    if (kind == GlassLevel.KIND_DIALOG) return; // dialogs/popups are fixed opaque
    int p = GlassLevel.clamp(percent);
    if (p == this.percent) return;
    this.percent = p;
    int before = tintAlpha;
    updateFill();
    if (before != tintAlpha) {
      applyPaintAlpha();
      invalidateSelf();
    }
  }

  /** Selected tab label/icon ink on the translucent crystal pill (light #111111 / dark #FFFFFF). */
  public static int selectedTabTextColor(boolean dark) {
    return UiTokens.selectedTabInk(dark);
  }

  /** Current glass tint alpha 0..255 (tests / diagnostics). */
  int tintAlpha() {
    return tintAlpha;
  }

  /** Current solid hairline color ARGB (tests / diagnostics). */
  int rimColor() {
    return rimColor;
  }

  /** True when this surface is a dock glass layer (capsule or selection pill). */
  public boolean hasSpecularHighlights() {
    return isDockSurface();
  }

  /**
   * Recomputes the fill colour for the current transparency — no allocation, no shader here.
   * Dock surfaces use the crystal alpha ranges ({@link UiTokens#crystalCapsuleAlpha} /
   * {@link UiTokens#crystalPillAlpha}); cards/dialogs use the flat GlassLevel fill.
   */
  private void updateFill() {
    if (isDockSurface()) {
      if (kind == GlassLevel.KIND_INDICATOR) {
        tintAlpha = UiTokens.crystalPillAlpha(dark, percent);
        fillColorArgb = (tintAlpha << 24) | UiTokens.crystalPillRgb(dark);
      } else {
        tintAlpha = UiTokens.crystalCapsuleAlpha(dark, percent);
        fillColorArgb = (tintAlpha << 24) | UiTokens.crystalCapsuleRgb(dark);
      }
    } else {
      tintAlpha = GlassLevel.alphaFor(kind, percent);
      fillColorArgb = withAlpha(surfaceRgb, tintAlpha);
    }
    rimColor = isDockSurface() ? capsuleBorder : hairlineColor;
    borderColorArgb = kind == GlassLevel.KIND_INDICATOR ? pillBorder : rimColor;
  }

  /** Applies the Drawable-level alpha on top of the per-surface colour alphas. */
  private void applyPaintAlpha() {
    fillPaint.setColor(
        withAlpha(fillColorArgb & 0x00FFFFFF, ((fillColorArgb >>> 24) & 0xFF) * alpha / 255));
    borderPaint.setColor(
        withAlpha(borderColorArgb & 0x00FFFFFF, ((borderColorArgb >>> 24) & 0xFF) * alpha / 255));
    shadowPaint.setColor(
        withAlpha(shadowColor & 0x00FFFFFF, ((shadowColor >>> 24) & 0xFF) * alpha / 255));
    contactPaint.setColor(
        withAlpha(contactColor & 0x00FFFFFF, ((contactColor >>> 24) & 0xFF) * alpha / 255));
    rimPaint.setAlpha(alpha);
    lensPaint.setAlpha(alpha);
  }

  @Override
  protected void onBoundsChange(Rect bounds) {
    int w = bounds.width();
    int h = bounds.height();
    if (w <= 0 || h <= 0) return;
    float pad = shadowPad;
    rect.set(
        bounds.left + pad,
        bounds.top + pad * 0.55f,
        bounds.right - pad,
        bounds.bottom - pad);
    if (rect.width() <= 0 || rect.height() <= 0) rect.set(bounds);
    float r = Math.min(radius, Math.min(rect.width(), rect.height()) * 0.5f);
    outerPath.reset();
    outerPath.addRoundRect(rect, r, r, Path.Direction.CW);
    float half = borderWidth * 0.5f;
    rimRect.set(rect);
    rimRect.inset(half, half);
    if (isDockSurface()) {
      buildCapsuleHighlights();
    } else {
      rimPaint.setShader(null);
      lensPaint.setShader(null);
    }
  }

  /**
   * Builds the two alpha LinearGradients of the iPhone UIGlassEffect look (specular rim around
   * the outer edge + top lens sheen). Called only for dock surfaces from onBoundsChange — the
   * background, cards and dialogs never create a shader.
   */
  private void buildCapsuleHighlights() {
    float l = rect.left, t = rect.top, r = rect.right, b = rect.bottom;
    rimPaint.setShader(
        new LinearGradient(
            l, t, r, b,
            new int[] {rimTop, rimMid, rimBottom},
            new float[] {0f, 0.45f, 1f},
            Shader.TileMode.CLAMP));
    float lensBottom = t + rect.height() * (kind == GlassLevel.KIND_INDICATOR ? 0.48f : 0.45f);
    lensPaint.setShader(
        new LinearGradient(
            0f, t, 0f, lensBottom,
            new int[] {lensTop, 0x00FFFFFF},
            null,
            Shader.TileMode.CLAMP));
  }

  @Override
  public void draw(Canvas canvas) {
    if (rect.width() <= 0 || rect.height() <= 0) return;
    float r = Math.min(radius, Math.min(rect.width(), rect.height()) * 0.5f);
    float d = density;
    boolean dock = isDockSurface();
    boolean crystal =
        dock && UiTokens.crystalTier(canvas.isHardwareAccelerated()) == UiTokens.GLASS_CRYSTAL;

    // 1) Shadow tier: at most two cheap translucent layers, clipped OUT of the glass shape so no
    //    shadow is ever painted under the translucent interior. Elevation 0 draws no shadow.
    if (elevation > 0) {
      canvas.save();
      canvas.clipOutPath(outerPath);
      if (elevation >= UiSpec.ELEVATION_FLOATING) {
        float grow = d * 4f;
        shadowRect.set(
            rect.left - grow * 0.2f,
            rect.top + d * 3f,
            rect.right + grow * 0.2f,
            rect.bottom + d * 3f + grow * 0.4f);
        canvas.drawRoundRect(shadowRect, r + grow * 0.5f, r + grow * 0.5f, shadowPaint);
      }
      shadowRect.set(rect.left, rect.top + d * 0.8f, rect.right, rect.bottom + d * 0.8f);
      canvas.drawRoundRect(
          shadowRect, r, r, elevation >= UiSpec.ELEVATION_FLOATING ? contactPaint : shadowPaint);
      canvas.restore();
    }

    // 2) Flat solid translucent tint (no gradient). Cards hit alpha 0 at 100 % — clear glass.
    if (tintAlpha > 0) {
      canvas.drawRoundRect(rect, r, r, fillPaint);
    }

    // 3) 1 dp solid hairline inside the glass edge.
    float half = borderWidth * 0.5f;
    canvas.drawRoundRect(
        rimRect, Math.max(0f, r - half), Math.max(0f, r - half), borderPaint);

    // 3b) Dock surfaces only — iPhone UIGlassEffect: crisp white specular rim around the outer
    //     edge and a subtle top lens highlight inside the glass (alpha gradients confined to the
    //     rim/lens paints of the tab bar; cards, dialogs and the background have none).
    if (crystal) {
      float rh = rimWidth * 0.5f;
      tmp.set(rect.left + rh, rect.top + rh, rect.right - rh, rect.bottom - rh);
      float rr = Math.max(0f, r - rh);
      canvas.drawRoundRect(tmp, rr, rr, rimPaint);
      clipPath.reset();
      clipPath.addRoundRect(rect, r, r, Path.Direction.CW);
      canvas.save();
      canvas.clipPath(clipPath);
      canvas.drawRoundRect(rect, r, r, lensPaint);
      canvas.restore();
    }
  }

  @Override
  public void setAlpha(int alpha) {
    this.alpha = Math.max(0, Math.min(255, alpha));
    applyPaintAlpha();
    invalidateSelf();
  }

  @Override
  public int getAlpha() {
    return alpha;
  }

  @Override
  public void setColorFilter(ColorFilter cf) {
    colorFilter = cf;
    fillPaint.setColorFilter(cf);
    borderPaint.setColorFilter(cf);
    rimPaint.setColorFilter(cf);
    lensPaint.setColorFilter(cf);
    shadowPaint.setColorFilter(cf);
    contactPaint.setColorFilter(cf);
    invalidateSelf();
  }

  @Override
  public ColorFilter getColorFilter() {
    return colorFilter;
  }

  @Override
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }

  private static int withAlpha(int color, int alpha) {
    return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
  }
}
