// SPDX-License-Identifier: GPL-3.0-only
// PadFont — Liquid Glass drawable (v1.2 premium glass pass):
// translucent multi-stop tint, top sheen + subtle bottom bounce highlight, a sub-1dp gradient
// inner rim, a deeper five-layer soft shadow and a light API 33+ RuntimeShader gloss with a safe
// fallback for older APIs. The tint follows the 0–100% transparency slider (GlassLevel).
// Pure Android API, zero external dependencies. onDraw() allocates nothing.
package dev.warage.padfont;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;

/**
 * One Drawable for every Liquid Glass surface: the floating bottom capsule navigation bar, its
 * sliding selection indicator, cards and the update popup. API 28–30 use the clean translucent
 * gradient fallback; API 31+ may add hardware blur; API 33+ adds a subtle RuntimeShader gloss and
 * falls back silently if the shader cannot be created.
 *
 * <p>v1.2: every surface re-reads the 0–100% transparency preference, and
 * {@link #setTransparencyPercent(int)} lets the Settings slider update every visible glass
 * surface live while dragging without rebuilding the page.
 */
public final class LiquidGlassDrawable extends Drawable {
  private static final String AGSL_GLOSS =
      "uniform float2 size;\n"
          + "uniform float strength;\n"
          + "half4 main(float2 p) {\n"
          + "  float y = clamp(p.y / max(size.y, 1.0), 0.0, 1.0);\n"
          + "  float sheen = smoothstep(0.0, 0.035, y) * (1.0 - smoothstep(0.035, 0.20, y));\n"
          + "  float bounce = smoothstep(0.88, 0.99, y);\n"
          + "  float a = (sheen * 0.11 + bounce * 0.045) * strength;\n"
          + "  return half4(a, a, a, a);\n"
          + "}\n";

  private static final int KIND_CAPSULE = 0;
  private static final int KIND_INDICATOR = 1;
  private static final int KIND_DIALOG = 2;
  private static final int KIND_CARD = 3;

  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint bouncePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint glossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF rect = new RectF();
  private final RectF innerRect = new RectF();
  private final RectF shadowRect = new RectF();

  private final float density;
  private final float radius;
  private final int kind;
  private final int tintColor;
  private final int shadowPad;
  private int tintAlpha;
  private Shader glossShader;
  private boolean runtimeGloss;

  private LiquidGlassDrawable(Context c, int kind, int tintColor, int tintAlpha, float radiusPx) {
    Context app = c.getApplicationContext() == null ? c : c.getApplicationContext();
    this.density = app.getResources().getDisplayMetrics().density;
    this.kind = kind;
    this.tintColor = tintColor;
    this.tintAlpha = Math.max(0, Math.min(255, tintAlpha));
    this.radius = radiusPx;
    // Deeper multi-layer shadow needs a little more room inside the view bounds.
    this.shadowPad = Math.max(2, Math.round(4f * density));
    fillPaint.setStyle(Paint.Style.FILL);
    highlightPaint.setStyle(Paint.Style.FILL);
    bouncePaint.setStyle(Paint.Style.FILL);
    borderPaint.setStyle(Paint.Style.STROKE);
    borderPaint.setStrokeWidth(Math.max(1f, density * 0.75f));
    shadowPaint.setStyle(Paint.Style.FILL);
    glossPaint.setStyle(Paint.Style.FILL);
    setupRuntimeShader();
  }

  /** Floating capsule navigation bar: strongest glass look, follows the picked transparency. */
  public static LiquidGlassDrawable capsule(Context c) {
    return create(c, KIND_CAPSULE, 999f * c.getResources().getDisplayMetrics().density);
  }

  /** Sliding selection pill inside the capsule bar. */
  public static LiquidGlassDrawable indicator(Context c) {
    return create(c, KIND_INDICATOR, 999f * c.getResources().getDisplayMetrics().density);
  }

  /** Update popup dialog surface. */
  public static LiquidGlassDrawable dialog(Context c) {
    return create(c, KIND_DIALOG, 28f * c.getResources().getDisplayMetrics().density);
  }

  /** Card surface: readable glass with a 22dp corner radius (mirrors Views.card). */
  public static LiquidGlassDrawable card(Context c) {
    return create(c, KIND_CARD, 22f * c.getResources().getDisplayMetrics().density);
  }

  private static LiquidGlassDrawable create(Context c, int kind, float radiusPx) {
    int base = c.getColor(kind == KIND_INDICATOR ? R.color.op_primary_container : R.color.op_surface);
    int alpha = alphaFor(kind, GlassLevel.surfaceAlpha(glassPercent(c)));
    return new LiquidGlassDrawable(c, kind, base, alpha, radiusPx);
  }

  /** Surface alpha for a kind, derived from the base glass alpha (0..255). */
  static int alphaFor(int kind, int baseAlpha) {
    switch (kind) {
      case KIND_CAPSULE:
        return Math.max(0, baseAlpha - 14);
      case KIND_INDICATOR:
        return Math.min(248, baseAlpha + 36);
      case KIND_DIALOG:
        return Math.min(250, baseAlpha + 40);
      default:
        return Math.min(242, baseAlpha + 28);
    }
  }

  private static int glassPercent(Context c) {
    try {
      String raw =
          c.getSharedPreferences(GlassLevel.PREFS, Context.MODE_PRIVATE)
              .getString(GlassLevel.KEY, null);
      return GlassLevel.percentFromStored(raw);
    } catch (RuntimeException e) {
      return GlassLevel.DEFAULT_PERCENT;
    }
  }

  /**
   * v1.2: live-updates the glass tint for a 0–100% transparency percent (0% opaque, 100% clear)
   * without recreating the page. Called by the Settings slider while dragging.
   */
  public void setTransparencyPercent(int percent) {
    int alpha = alphaFor(kind, GlassLevel.surfaceAlpha(percent));
    if (alpha == tintAlpha) return;
    tintAlpha = alpha;
    if (rect.width() > 0 && rect.height() > 0) buildShaders();
    invalidateSelf();
  }

  private void setupRuntimeShader() {
    runtimeGloss = false;
    glossShader = null;
    if (Build.VERSION.SDK_INT < 33) return;
    try {
      RuntimeShader shader = new RuntimeShader(AGSL_GLOSS);
      shader.setFloatUniform("strength", 1f);
      glossPaint.setShader(shader);
      glossShader = shader;
      runtimeGloss = true;
    } catch (Throwable ignored) {
      runtimeGloss = false;
      glossShader = null;
      glossPaint.setShader(null);
    }
  }

  @Override
  protected void onBoundsChange(Rect bounds) {
    int w = bounds.width();
    int h = bounds.height();
    if (w <= 0 || h <= 0) return;
    // Leave a few dp inside the view bounds for the soft multi-layer outer shadow.
    float pad = shadowPad;
    rect.set(
        bounds.left + pad,
        bounds.top + pad * 0.55f,
        bounds.right - pad,
        bounds.bottom - pad);
    if (rect.width() <= 0 || rect.height() <= 0) {
      rect.set(bounds);
    }
    buildShaders();
  }

  /** Builds every gradient/shader from the current rect and tint alpha (never called from draw). */
  private void buildShaders() {
    float r = Math.min(radius, Math.min(rect.width(), rect.height()) * 0.5f);
    boolean light = luminance(tintColor) > 0.62f;

    // Multi-stop glass tint: bright top, tint body, deeper bottom for more depth.
    int top = withAlpha(mix(tintColor, Color.WHITE, light ? 0.11f : 0.055f), tintAlpha);
    int mid = withAlpha(tintColor, tintAlpha);
    int low = withAlpha(mix(tintColor, Color.BLACK, light ? 0.05f : 0.17f),
        Math.max(0, tintAlpha - 4));
    int bottom = withAlpha(mix(tintColor, Color.BLACK, light ? 0.07f : 0.22f),
        Math.max(0, tintAlpha - 8));
    fillPaint.setShader(
        new LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            new int[] {top, mid, low, bottom},
            new float[] {0f, 0.42f, 0.82f, 1f}, Shader.TileMode.CLAMP));

    // Top sheen: a soft curved-looking specular band that fades over the top ~20%.
    highlightPaint.setShader(
        new LinearGradient(
            rect.left, rect.top, rect.left, rect.top + rect.height() * 0.20f,
            light ? 0x66FFFFFF : 0x16FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));

    // Subtle bottom bounce: light catching the lower inner edge.
    bouncePaint.setShader(
        new LinearGradient(
            rect.left, rect.bottom, rect.left, rect.bottom - rect.height() * 0.18f,
            light ? 0x33FFFFFF : 0x1CFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));

    // Refined inner rim: a sub-1dp gradient specular border just inside the glass edge.
    float rimW = Math.max(1f, density * 0.75f);
    borderPaint.setStrokeWidth(rimW);
    innerRect.set(rect);
    float half = rimW * 0.5f;
    innerRect.inset(half, half);
    int specA = light ? 0xE6FFFFFF : 0xB8FFFFFF;
    int specB = light ? 0x70FFFFFF : 0x48FFFFFF;
    int specC = light ? 0x30FFFFFF : 0x22FFFFFF;
    borderPaint.setShader(
        new LinearGradient(
            innerRect.left, innerRect.top, innerRect.right, innerRect.bottom,
            new int[] {specA, specB, specC}, new float[] {0f, 0.52f, 1f},
            Shader.TileMode.CLAMP));

    shadowPaint.setColor(light ? 0xFF000000 : 0xFF000000);

    glossPaint.setColor(withAlpha(0xFFFFFFFF, 255));
    if (runtimeGloss && glossShader != null) {
      try {
        ((RuntimeShader) glossShader).setFloatUniform("size", rect.width(), rect.height());
      } catch (Throwable ignored) {
        runtimeGloss = false;
        glossPaint.setShader(null);
      }
    }
  }

  @Override
  public void draw(Canvas canvas) {
    if (rect.width() <= 0 || rect.height() <= 0) return;
    float r = Math.min(radius, Math.min(rect.width(), rect.height()) * 0.5f);
    float d = density;

    // 1) Soft outer shadow: five cheap translucent layers for a deeper, smoother drop shadow.
    for (int i = 5; i >= 1; i--) {
      float grow = i * d * 0.62f;
      float drop = d * 1.1f + i * d * 0.48f;
      shadowRect.set(
          rect.left - grow * 0.32f,
          rect.top + drop,
          rect.right + grow * 0.32f,
          rect.bottom + drop + grow * 0.42f);
      shadowPaint.setAlpha(Math.max(3, 20 / i));
      canvas.drawRoundRect(shadowRect, r + grow, r + grow, shadowPaint);
    }
    // Contact shadow hugging the glass edge.
    shadowRect.set(rect.left, rect.top + d * 0.6f, rect.right, rect.bottom + d * 0.6f);
    shadowPaint.setAlpha(26);
    canvas.drawRoundRect(shadowRect, r, r, shadowPaint);

    // 2) Translucent multi-stop tint.
    canvas.drawRoundRect(rect, r, r, fillPaint);

    // 3) Top sheen + subtle bottom bounce specular highlights.
    canvas.drawRoundRect(rect, r, r, highlightPaint);
    canvas.drawRoundRect(rect, r, r, bouncePaint);

    // 4) API 33+ RuntimeShader gloss (safe fallback: skip when unavailable).
    if (runtimeGloss && glossPaint.getShader() != null) {
      try {
        canvas.drawRoundRect(rect, r, r, glossPaint);
      } catch (Throwable t) {
        runtimeGloss = false;
        glossPaint.setShader(null);
      }
    }

    // 5) Sub-1dp gradient specular inner rim.
    float rimHalf = borderPaint.getStrokeWidth() * 0.5f;
    canvas.drawRoundRect(innerRect, Math.max(0f, r - rimHalf), Math.max(0f, r - rimHalf),
        borderPaint);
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

  /** Whether the API 33+ RuntimeShader gloss is active (tests / diagnostics). */
  public boolean hasRuntimeGloss() {
    return runtimeGloss;
  }

  /** Current glass tint alpha 0..255 (tests / diagnostics). */
  int tintAlpha() {
    return tintAlpha;
  }

  private static int withAlpha(int color, int alpha) {
    return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
  }

  private static int mix(int a, int b, float f) {
    float t = Math.max(0f, Math.min(1f, f));
    int ar = (a >> 16) & 0xFF;
    int ag = (a >> 8) & 0xFF;
    int ab = a & 0xFF;
    int br = (b >> 16) & 0xFF;
    int bg = (b >> 8) & 0xFF;
    int bb = b & 0xFF;
    int r = Math.round(ar + (br - ar) * t);
    int g = Math.round(ag + (bg - ag) * t);
    int bl = Math.round(ab + (bb - ab) * t);
    return 0xFF000000 | (r << 16) | (g << 8) | bl;
  }

  private static float luminance(int color) {
    return (0.2126f * ((color >> 16) & 0xFF)
            + 0.7152f * ((color >> 8) & 0xFF)
            + 0.0722f * (color & 0xFF))
        / 255f;
  }
}
