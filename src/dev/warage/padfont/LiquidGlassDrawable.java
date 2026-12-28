// SPDX-License-Identifier: GPL-3.0-only
// PadFont — Liquid Glass drawable (v1.2.6 flat-glass pass):
// • No gradients at all: every surface is a flat solid translucent tint, a single solid rim and
//   one of two shadow tiers (card = 1, floating bar/dialog = 2). The top sheen / bottom bounce
//   gradients and the API 33 shader gloss were removed with the "no gradient" rule.
// • 0% = opaque, 100% = genuinely clear glass: the tint reaches alpha 0 and only the thin rim
//   remains. The drop shadow is clipped OUT of the glass shape (Canvas.clipOutPath) so it can
//   never tint the glass interior grey.
// • Three-tier fallback (LiquidGlassTabBarModel.tierFor): API 31+ backdrop blur (GlassDock) →
//   flat translucent tint → clear rim only. Cards and dialogs never blur, so they only use the
//   tint / clear tiers.
// • Concentric radii (UiSpec): capsule 28 dp, selection pill 24 dp (28 − 4), card / dialog 24 dp.
// Pure Android API, zero external dependencies. onDraw() allocates nothing.
package dev.warage.padfont;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;

/**
 * One Drawable for every Liquid Glass surface: the floating bottom capsule navigation bar, its
 * sliding selection indicator, cards and the update popup. Every surface is a flat solid tint
 * (no gradient shaders); API 31+ adds the RenderEffect backdrop blur behind the dock in
 * {@link GlassDock}, scaled down to nothing at 100%.
 *
 * <p>v1.2.1: dock kinds read {@link GlassLevel#DOCK_KEY} (migrating the v1.2 {@code glass} value),
 * card/dialog kinds read {@link GlassLevel#CARD_KEY}, so moving one slider never changes the
 * other. {@link #setTransparencyPercent(int)} updates only this drawable's own kind live while
 * dragging.
 */
public final class LiquidGlassDrawable extends Drawable {
  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF rect = new RectF();
  private final RectF rimRect = new RectF();
  private final RectF shadowRect = new RectF();
  private final Path outerPath = new Path();

  private final float density;
  private final float radius;
  private final int kind;
  private final int tintColor;
  private final int elevation;
  private final int shadowPad;
  private int percent;
  private int tintAlpha;
  private int rimColor;

  private LiquidGlassDrawable(
      Context c, int kind, int tintColor, int percent, float radiusPx, int elevation) {
    Context app = c.getApplicationContext() == null ? c : c.getApplicationContext();
    this.density = app.getResources().getDisplayMetrics().density;
    this.kind = kind;
    this.tintColor = tintColor;
    this.percent = GlassLevel.clamp(percent);
    this.tintAlpha = GlassLevel.alphaFor(kind, this.percent);
    this.radius = radiusPx;
    this.elevation = elevation;
    // Room inside the view bounds for the outer shadow of this elevation tier.
    this.shadowPad = Math.max(2, Math.round((elevation >= UiSpec.ELEVATION_FLOATING ? 5f : 3f) * density));
    fillPaint.setStyle(Paint.Style.FILL);
    rimPaint.setStyle(Paint.Style.STROKE);
    rimPaint.setStrokeWidth(Math.max(1f, density * 0.75f));
    shadowPaint.setStyle(Paint.Style.FILL);
    shadowPaint.setColor(0xFF000000);
    updateRim();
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
   * Update popup / dialog surface: FIXED opaque glass (v1.2.1 — dialogs are excluded from both
   * transparency sliders, so a popup over a dimmed screen always stays crisp and readable).
   */
  public static LiquidGlassDrawable dialog(Context c) {
    Context app = c.getApplicationContext() == null ? c : c.getApplicationContext();
    int base = c.getColor(R.color.op_surface);
    return new LiquidGlassDrawable(
        c,
        GlassLevel.KIND_DIALOG,
        base,
        GlassLevel.DIALOG_FIXED_PERCENT,
        UiSpec.DIALOG_RADIUS * c.getResources().getDisplayMetrics().density,
        UiSpec.ELEVATION_FLOATING);
  }

  /** Card surface: card scope, 24 dp concentric corner radius, elevation 1. */
  public static LiquidGlassDrawable card(Context c) {
    return create(
        c,
        GlassLevel.KIND_CARD,
        UiSpec.CARD_RADIUS * c.getResources().getDisplayMetrics().density,
        UiSpec.ELEVATION_CARD);
  }

  private static LiquidGlassDrawable create(Context c, int kind, float radiusPx, int elevation) {
    int base =
        c.getColor(kind == GlassLevel.KIND_INDICATOR ? R.color.op_primary_container : R.color.op_surface);
    return new LiquidGlassDrawable(c, kind, base, readPercent(c, kind), radiusPx, elevation);
  }

  /** Reads the transparency percent for this kind's own preference (dock vs card). */
  private static int readPercent(Context c, int kind) {
    try {
      SharedPreferences p = c.getSharedPreferences(GlassLevel.PREFS, Context.MODE_PRIVATE);
      if (GlassLevel.isDockKind(kind)) {
        return GlassLevel.dockPercent(
            p.getString(GlassLevel.DOCK_KEY, null), p.getString(GlassLevel.KEY, null));
      }
      return GlassLevel.cardPercent(p.getString(GlassLevel.CARD_KEY, null));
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

  /** Current glass tier: 0 clear rim, 1 flat translucent tint, 2 API 31+ blur (dock only). */
  public int glassTier() {
    if (!isDockSurface()) {
      return percent >= GlassLevel.MAX_PERCENT
          ? LiquidGlassTabBarModel.TIER_CLEAR
          : LiquidGlassTabBarModel.TIER_TINT;
    }
    return LiquidGlassTabBarModel.tierFor(Build.VERSION.SDK_INT, percent);
  }

  /** Corner radius in px (concentric: capsule 28 dp, indicator 24 dp, card / dialog 24 dp). */
  public float cornerRadiusPx() {
    return radius;
  }

  /**
   * v1.2.1: live-updates this surface's tint for a 0–100% transparency percent (0% opaque,
   * 100% clear). Called by the Settings sliders while dragging; each slider only touches the
   * surfaces of its own scope.
   */
  public void setTransparencyPercent(int percent) {
    if (kind == GlassLevel.KIND_DIALOG) return; // dialogs/popups are fixed opaque
    int p = GlassLevel.clamp(percent);
    if (p == this.percent) return;
    this.percent = p;
    int alpha = GlassLevel.alphaFor(kind, p);
    if (alpha == tintAlpha) return;
    tintAlpha = alpha;
    invalidateSelf();
  }

  @Override
  protected void onBoundsChange(Rect bounds) {
    int w = bounds.width();
    int h = bounds.height();
    if (w <= 0 || h <= 0) return;
    // Leave a few dp inside the view bounds for the soft outer shadow of this tier.
    float pad = shadowPad;
    rect.set(
        bounds.left + pad,
        bounds.top + pad * 0.55f,
        bounds.right - pad,
        bounds.bottom - pad);
    if (rect.width() <= 0 || rect.height() <= 0) {
      rect.set(bounds);
    }
    float r = Math.min(radius, Math.min(rect.width(), rect.height()) * 0.5f);
    outerPath.reset();
    outerPath.addRoundRect(rect, r, r, Path.Direction.CW);
    float rimHalf = rimPaint.getStrokeWidth() * 0.5f;
    rimRect.set(rect);
    rimRect.inset(rimHalf, rimHalf);
  }

  /** Builds the flat tint and rim colors from the current alpha (never called from draw). */
  private void updateRim() {
    boolean light = luminance(tintColor) > 0.62f;
    // Flat solid tint: one color, no gradient stops.
    fillPaint.setColor(withAlpha(tintColor, tintAlpha));
    // Thin solid rim: brighter on the floating dock, softer on cards; stays visible at 100%.
    int rimAlpha = isDockSurface() ? (light ? 0x4D : 0x40) : (light ? 0x26 : 0x1F);
    rimColor = withAlpha(light ? 0xFF12202C : 0xFFFFFFFF, rimAlpha);
    rimPaint.setColor(rimColor);
  }

  @Override
  public void draw(Canvas canvas) {
    if (rect.width() <= 0 || rect.height() <= 0) return;
    float r = Math.min(radius, Math.min(rect.width(), rect.height()) * 0.5f);
    float d = density;
    float rimHalf = rimPaint.getStrokeWidth() * 0.5f;

    // 1) Shadow tier: at most two cheap translucent layers, clipped OUT of the glass shape so no
    //    shadow is ever painted under the translucent interior. Elevation 0 draws no shadow.
    if (elevation > 0) {
      canvas.save();
      canvas.clipOutPath(outerPath);
      if (elevation >= UiSpec.ELEVATION_FLOATING) {
        // Layer 2: soft spread.
        float grow = d * 4f;
        shadowRect.set(rect.left - grow * 0.2f, rect.top + d * 3f, rect.right + grow * 0.2f,
            rect.bottom + d * 3f + grow * 0.4f);
        shadowPaint.setAlpha(10);
        canvas.drawRoundRect(shadowRect, r + grow * 0.5f, r + grow * 0.5f, shadowPaint);
      }
      // Layer 1: contact shadow hugging the glass edge.
      shadowRect.set(rect.left, rect.top + d * 0.8f, rect.right, rect.bottom + d * 0.8f);
      shadowPaint.setAlpha(elevation >= UiSpec.ELEVATION_FLOATING ? 22 : 14);
      canvas.drawRoundRect(shadowRect, r, r, shadowPaint);
      canvas.restore();
    }

    // 2) Flat solid translucent tint (no gradients). At 100% tintAlpha is 0 — clear glass.
    if (tintAlpha > 0) {
      canvas.drawRoundRect(rect, r, r, fillPaint);
    }

    // 3) Sub-1dp solid rim (kept at 100% clear glass so the glass edge stays readable).
    canvas.drawRoundRect(
        rimRect, Math.max(0f, r - rimHalf), Math.max(0f, r - rimHalf), rimPaint);
  }

  @Override
  public void setAlpha(int alpha) {
    fillPaint.setAlpha(Math.max(0, Math.min(255, alpha)));
    invalidateSelf();
  }

  @Override
  public int getAlpha() {
    return fillPaint.getAlpha();
  }

  @Override
  public void setColorFilter(ColorFilter cf) {
    fillPaint.setColorFilter(cf);
    invalidateSelf();
  }

  @Override
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }

  /** Current glass tint alpha 0..255 (tests / diagnostics). */
  int tintAlpha() {
    return tintAlpha;
  }

  /** Current solid rim color ARGB (tests / diagnostics). */
  int rimColor() {
    return rimColor;
  }

  private static int withAlpha(int color, int alpha) {
    return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
  }

  private static float luminance(int color) {
    return (0.2126f * ((color >> 16) & 0xFF)
            + 0.7152f * ((color >> 8) & 0xFF)
            + 0.0722f * (color & 0xFF))
        / 255f;
  }
}
