// SPDX-License-Identifier: GPL-3.0-only
// Ported into PadFont from GuardWire v0.0.2 (app/src/com/adguard/vpn/wireguard/CrystalGlass.java,
// Apache-2.0, Copyright 2026 이성욱). Crystal lens shader adapted from LiquidDroid
// (https://github.com/NiladriHazra/LiquidDroid, Apache-2.0) — see THIRD_PARTY_NOTICES.md.
package dev.warage.padfont;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.util.Log;
import java.util.HashMap;

/**
 * One crystal liquid-glass renderer for the whole app (v2.0.2 GuardWire / LiquidDroid port).
 *
 * <ul>
 *   <li><b>API 33+ (hardware accelerated)</b> — the LiquidDroid-adapted AGSL lens
 *       ({@link AgslLens}) draws the rounded-box refraction lip, specular return, focus ring and
 *       white glow; no blur (RenderEffect) is used, content behind stays sharp.</li>
 *   <li><b>Fallback (API 28–32, software canvas, or any RuntimeShader error)</b> — pure Canvas
 *       crystal: translucent solid fill, 1dp inner edge, alpha-gradient specular rim, inner lens
 *       sheen and a bottom reflection sliver — all clipped inside the glass shape.</li>
 * </ul>
 *
 * <p><b>Crash guard (v2.0.2):</b> constructing or drawing the RuntimeShader and every uniform
 * update are wrapped in {@code try/catch (Throwable)}. Any failure (unsupported driver, shader
 * compile error, uniform mismatch, vendor ROM quirk) permanently marks the AGSL lens unavailable
 * and falls back to the Canvas crystal for the rest of the process — never a crash.
 *
 * <p>The glass optics (power, depth) map into LiquidDroid's lens model: sag lip
 * {@code u = 1 − clamp(d / min(14dp, r·0.84))}, light ray (−0.49, −0.87), {@code pow(|n·l|, 4)}.
 */
final class CrystalGlass {
  private CrystalGlass() {}

  /** Test/diagnostic hook: force the Canvas fallback even on API 33+. */
  static volatile boolean forceCanvas;

  private static final String TAG = "PadFontCrystalGlass";

  private static final HashMap<Integer, AgslLens> CACHE = new HashMap<>();
  private static volatile boolean shaderUnavailable;

  private static final Paint FILL = new Paint(Paint.ANTI_ALIAS_FLAG);
  private static final Paint STROKE = new Paint(Paint.ANTI_ALIAS_FLAG);
  private static final Paint SHEEN = new Paint(Paint.ANTI_ALIAS_FLAG);
  private static final RectF RECT = new RectF();
  private static final Path PATH = new Path();

  /** True when the AGSL RuntimeShader path may be used for this canvas. */
  static boolean agslReady(Canvas canvas) {
    return !forceCanvas
        && !shaderUnavailable
        && Build.VERSION.SDK_INT >= 33
        && canvas != null
        && canvas.isHardwareAccelerated();
  }

  /** True once a RuntimeShader construction/draw failure permanently disabled the AGSL path. */
  static boolean shaderUnavailable() {
    return shaderUnavailable;
  }

  private static AgslLens lens(int baseColor) {
    int key = baseColor | 0xFF000000;
    AgslLens cached = CACHE.get(key);
    if (cached != null) return cached;
    if (shaderUnavailable) return null;
    try {
      AgslLens created = new AgslLens(key);
      CACHE.put(key, created);
      return created;
    } catch (Throwable failed) {
      // A shader compile problem on a vendor ROM must never break the UI.
      disableAgsl(failed);
      return null;
    }
  }

  private static void disableAgsl(Throwable failed) {
    shaderUnavailable = true;
    CACHE.clear();
    try {
      Log.w(TAG, "AGSL lens unavailable, using Canvas crystal: " + failed);
    } catch (Throwable ignored) {
    }
  }

  /**
   * Draws a crystal glass piece. Never throws: the AGSL path is guarded and falls back to the
   * Canvas crystal (and, as a last resort, a plain solid rounded fill) on any error.
   *
   * @param baseColor opaque glass body colour fed to the AGSL lens
   * @param fallbackFill translucent fill (ARGB) for the Canvas fallback
   * @param alpha overall opacity 0..255 of the AGSL crystal layer (keeps the glass see-through)
   */
  static void draw(
      Canvas canvas,
      float left,
      float top,
      float right,
      float bottom,
      float radiusPx,
      int baseColor,
      int fallbackFill,
      float power,
      float depth,
      int alpha,
      float pointerX,
      float pointerY,
      float energy,
      boolean dark) {
    if (canvas == null) return;
    float w = right - left, h = bottom - top;
    if (w <= 0f || h <= 0f) return;
    float r = Math.min(radiusPx, Math.min(w, h) / 2f);
    if (agslReady(canvas)) {
      AgslLens ready = lens(baseColor);
      if (ready != null) {
        try {
          float density = android.content.res.Resources.getSystem().getDisplayMetrics().density;
          ready.draw(
              canvas,
              left,
              top,
              right,
              bottom,
              r,
              power,
              depth,
              density,
              pointerX,
              pointerY,
              energy,
              alpha);
          return;
        } catch (Throwable failed) {
          // RuntimeShader uniform/draw error: fall back to Canvas crystal from this frame on.
          disableAgsl(failed);
        }
      }
    }
    try {
      canvasFallback(canvas, left, top, right, bottom, r, fallbackFill, dark);
    } catch (Throwable failed) {
      try {
        Log.w(TAG, "Canvas crystal failed, using solid fill: " + failed);
      } catch (Throwable ignored) {
      }
      plainFallback(canvas, left, top, right, bottom, r, fallbackFill);
    }
  }

  /** Last-resort solid rounded fill — no gradients, no shaders, cannot fail. */
  private static void plainFallback(
      Canvas canvas, float left, float top, float right, float bottom, float r, int fill) {
    FILL.setShader(null);
    FILL.setStyle(Paint.Style.FILL);
    FILL.setColor(fill);
    RECT.set(left, top, right, bottom);
    canvas.drawRoundRect(RECT, r, r, FILL);
  }

  /** Pure Canvas crystal: translucent solid fill + hairline + alpha-gradient specular rim. */
  private static void canvasFallback(
      Canvas canvas,
      float left,
      float top,
      float right,
      float bottom,
      float r,
      int fallbackFill,
      boolean dark) {
    float w = right - left, h = bottom - top;
    float density = android.content.res.Resources.getSystem().getDisplayMetrics().density;
    RECT.set(left, top, right, bottom);
    PATH.reset();
    PATH.addRoundRect(RECT, r, r, Path.Direction.CW);

    // 1) translucent solid fill (single colour, 0% gradient at the body level)
    FILL.setShader(null);
    FILL.setStyle(Paint.Style.FILL);
    FILL.setColor(fallbackFill);
    canvas.drawPath(PATH, FILL);

    canvas.save();
    canvas.clipPath(PATH);

    // 2) inner edge depth (light) — a faint ink stroke gradient along the inner lip
    float rimW = Math.max(1f, UiTokens.SPECULAR_RIM_DP * density);
    STROKE.setShader(null);
    STROKE.setStyle(Paint.Style.STROKE);
    if (!dark) {
      STROKE.setStrokeWidth(Math.max(1f, 2f * density));
      STROKE.setShader(
          new LinearGradient(
              left,
              top,
              right,
              bottom,
              new int[] {0x1C000000, 0x00000000, 0x16000000},
              new float[] {0f, 0.48f, 1f},
              Shader.TileMode.CLAMP));
      insetStroke(canvas, RECT, r, STROKE.getStrokeWidth() * 0.5f, STROKE);
    }
    // 3) alpha-gradient specular rim (white .72 -> clear -> white .41)
    STROKE.setStrokeWidth(rimW);
    int rimTop = dark ? 0xB8FFFFFF : 0xF2FFFFFF;
    int rimBottom = dark ? 0x66FFFFFF : 0x99FFFFFF;
    STROKE.setShader(
        new LinearGradient(
            left,
            top,
            right,
            bottom,
            new int[] {rimTop, 0x00FFFFFF, rimBottom},
            new float[] {0f, 0.46f, 1f},
            Shader.TileMode.CLAMP));
    insetStroke(canvas, RECT, r, rimW * 0.5f + (dark ? 0f : density), STROKE);

    // 4) top lens sheen — vertical white alpha gradient confined to the upper glass
    RECT.set(left + rimW, top + rimW, right - rimW, top + h * 0.5f);
    SHEEN.setStyle(Paint.Style.FILL);
    SHEEN.setShader(
        new LinearGradient(
            0f,
            RECT.top,
            0f,
            RECT.bottom,
            new int[] {dark ? 0x40FFFFFF : 0x66FFFFFF, 0x00FFFFFF},
            new float[] {0f, 1f},
            Shader.TileMode.CLAMP));
    canvas.drawRoundRect(RECT, Math.max(0f, r - rimW), Math.max(0f, r - rimW), SHEEN);

    // 5) bottom reflection sliver (small lens glint near the lower-right edge)
    SHEEN.setShader(null);
    SHEEN.setColor(dark ? 0x26FFFFFF : 0x55FFFFFF);
    float glintW = Math.max(12f * density, w * 0.22f);
    float glintH = Math.max(2f * density, h * 0.07f);
    RECT.set(
        right - 8f * density - glintW,
        bottom - 4f * density - glintH,
        right - 8f * density,
        bottom - 4f * density);
    canvas.drawRoundRect(RECT, glintH / 2f, glintH / 2f, SHEEN);
    canvas.restore();
  }

  private static void insetStroke(Canvas canvas, RectF outer, float radius, float inset, Paint paint) {
    RECT.set(outer.left + inset, outer.top + inset, outer.right - inset, outer.bottom - inset);
    float ir = Math.max(0f, radius - inset);
    canvas.drawRoundRect(RECT, ir, ir, paint);
  }

  /** Default translucent fill for the Canvas fallback by glass kind (monochrome). */
  static int fallbackFill(boolean dark, int kind) {
    // kind: 0 capsule, 1 pill, 2 surface button, 3 primary (black/white), 4 danger
    switch (kind) {
      case 1:
        return dark ? 0x52FFFFFF : 0xE6D8D8D8;
      case 2:
        return dark ? 0xE61C1C1C : 0xE6E8E8E8;
      case 3:
        return dark ? 0xF4FFFFFF : 0xF4111111;
      case 4:
        return 0xF4C62828;
      default:
        return dark ? 0x3DFFFFFF : 0xE6F2F2F2;
    }
  }
}
