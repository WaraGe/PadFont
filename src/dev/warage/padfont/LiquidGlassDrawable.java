// SPDX-License-Identifier: GPL-3.0-only
// PadFont — Liquid Glass drawable (Morphe 2.8.0-dev.4 / PR #6768 · #4338 inspired):
// translucent tint, top-to-bottom sheen highlight, 1dp gradient specular border, soft outer
// shadow and a light API 33+ RuntimeShader gloss with a safe fallback for older APIs.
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
 */
public final class LiquidGlassDrawable extends Drawable {
  private static final String AGSL_GLOSS =
      "uniform float2 size;\n"
          + "uniform float strength;\n"
          + "half4 main(float2 p) {\n"
          + "  float y = clamp(p.y / max(size.y, 1.0), 0.0, 1.0);\n"
          + "  float sheen = smoothstep(0.0, 0.16, y) * (1.0 - smoothstep(0.16, 0.52, y));\n"
          + "  float rim = smoothstep(0.84, 1.0, y);\n"
          + "  float a = (sheen * 0.10 + rim * 0.06) * strength;\n"
          + "  return half4(1.0, 1.0, 1.0, a);\n"
          + "}\n";

  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint glossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF rect = new RectF();
  private final RectF shadowRect = new RectF();

  private final float density;
  private final float radius;
  private final int tintColor;
  private final int tintAlpha;
  private final int shadowPad;
  private final int listBackgroundAlpha;
  private Shader glossShader;
  private boolean runtimeGloss;

  private LiquidGlassDrawable(Context c, int tintColor, int tintAlpha, float radiusPx) {
    Context app = c.getApplicationContext() == null ? c : c.getApplicationContext();
    this.density = app.getResources().getDisplayMetrics().density;
    this.tintColor = tintColor;
    this.tintAlpha = Math.max(0, Math.min(255, tintAlpha));
    this.radius = radiusPx;
    this.shadowPad = Math.max(1, Math.round(3f * density));
    this.listBackgroundAlpha = tintAlpha;
    fillPaint.setStyle(Paint.Style.FILL);
    highlightPaint.setStyle(Paint.Style.FILL);
    borderPaint.setStyle(Paint.Style.STROKE);
    borderPaint.setStrokeWidth(Math.max(1f, density));
    shadowPaint.setStyle(Paint.Style.FILL);
    glossPaint.setStyle(Paint.Style.FILL);
    setupRuntimeShader();
  }

  /** Floating capsule navigation bar: strongest glass look, follows the picked transparency. */
  public static LiquidGlassDrawable capsule(Context c) {
    int base = c.getColor(R.color.op_surface);
    int alpha = Math.min(244, GlassLevel.surfaceAlpha(glassLevel(c)) + 16);
    return new LiquidGlassDrawable(c, base, alpha, 999f * c.getResources().getDisplayMetrics().density);
  }

  /** Sliding selection pill inside the capsule bar. */
  public static LiquidGlassDrawable indicator(Context c) {
    int base = c.getColor(R.color.op_primary_container);
    int alpha = Math.min(248, GlassLevel.surfaceAlpha(glassLevel(c)) + 36);
    float d = c.getResources().getDisplayMetrics().density;
    return new LiquidGlassDrawable(c, base, alpha, 999f * d);
  }

  /** Update popup dialog surface. */
  public static LiquidGlassDrawable dialog(Context c) {
    int base = c.getColor(R.color.op_surface);
    int alpha = Math.min(250, GlassLevel.surfaceAlpha(glassLevel(c)) + 40);
    return new LiquidGlassDrawable(c, base, alpha, 28f * c.getResources().getDisplayMetrics().density);
  }

  /** Card surface: readable glass with a 20dp corner radius (mirrors Views.card). */
  public static LiquidGlassDrawable card(Context c) {
    int base = c.getColor(R.color.op_surface);
    int alpha = Math.min(242, GlassLevel.surfaceAlpha(glassLevel(c)) + 28);
    return new LiquidGlassDrawable(c, base, alpha, 20f * c.getResources().getDisplayMetrics().density);
  }

  private static String glassLevel(Context c) {
    try {
      return GlassLevel.normalize(
          c.getSharedPreferences(GlassLevel.PREFS, Context.MODE_PRIVATE)
              .getString(GlassLevel.KEY, GlassLevel.DEFAULT_ID));
    } catch (RuntimeException e) {
      return GlassLevel.DEFAULT_ID;
    }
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
    // Leave a few dp inside the view bounds for the soft outer shadow.
    float pad = shadowPad;
    rect.set(
        bounds.left + pad,
        bounds.top + pad * 0.5f,
        bounds.right - pad,
        bounds.bottom - pad);
    if (rect.width() <= 0 || rect.height() <= 0) {
      rect.set(bounds);
    }
    float r = Math.min(radius, Math.min(rect.width(), rect.height()) * 0.5f);
    boolean light = luminance(tintColor) > 0.62f;
    int top = withAlpha(mix(tintColor, Color.WHITE, light ? 0.30f : 0.16f), tintAlpha);
    int mid = withAlpha(tintColor, tintAlpha);
    int bottom = withAlpha(mix(tintColor, Color.BLACK, light ? 0.04f : 0.14f),
        Math.max(0, tintAlpha - 6));
    fillPaint.setShader(
        new LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom, new int[] {top, mid, bottom},
            new float[] {0f, 0.46f, 1f}, Shader.TileMode.CLAMP));

    highlightPaint.setColor(light ? 0x40FFFFFF : 0x14FFFFFF);

    int specA = light ? 0xCCFFFFFF : 0x99FFFFFF;
    int specB = light ? 0x38FFFFFF : 0x26FFFFFF;
    int specC = light ? 0x22000000 : 0x0AFFFFFF;
    borderPaint.setShader(
        new LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            new int[] {specA, specB, specC}, new float[] {0f, 0.55f, 1f},
            Shader.TileMode.CLAMP));

    shadowPaint.setColor(light ? 0x16000000 : 0x40000000);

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

    // 1) Soft outer shadow: three cheap translucent layers, hardware accelerated friendly.
    for (int i = 3; i >= 1; i--) {
      float grow = i * d * 0.8f;
      float drop = i * d * 0.9f;
      shadowRect.set(
          rect.left - grow * 0.5f,
          rect.top + drop,
          rect.right + grow * 0.5f,
          rect.bottom + drop + grow * 0.5f);
      shadowPaint.setAlpha(Math.min(255, 14 / i));
      canvas.drawRoundRect(shadowRect, r + grow, r + grow, shadowPaint);
    }

    // 2) Translucent tint with top-to-bottom sheen gradient.
    canvas.drawRoundRect(rect, r, r, fillPaint);

    // 3) Upper-half sheen highlight.
    canvas.save();
    canvas.clipRect(rect.left, rect.top, rect.right, rect.top + rect.height() * 0.5f);
    canvas.drawRoundRect(rect, r, r, highlightPaint);
    canvas.restore();

    // 4) API 33+ RuntimeShader gloss (safe fallback: skip when unavailable).
    if (runtimeGloss && glossPaint.getShader() != null) {
      try {
        canvas.drawRoundRect(rect, r, r, glossPaint);
      } catch (Throwable t) {
        runtimeGloss = false;
        glossPaint.setShader(null);
      }
    }

    // 5) 1dp gradient specular border.
    canvas.drawRoundRect(rect, r, r, borderPaint);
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
