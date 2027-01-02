// SPDX-License-Identifier: GPL-3.0-only
// Ported into PadFont from GuardWire v0.0.2
// (app/src/com/adguard/vpn/wireguard/CrystalGlassDrawable.java, Apache-2.0, Copyright 2026
// 이성욱). Crystal lens shader adapted from LiquidDroid (Apache-2.0) — see THIRD_PARTY_NOTICES.md.
package dev.warage.padfont;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/**
 * {@link Drawable} wrapper so any view can use a crystal glass background (capsule, pill,
 * buttons, chips). The glass itself is drawn by {@link CrystalGlass} — LiquidDroid-adapted AGSL
 * lens on API 33+ hardware canvases, pure Canvas crystal everywhere else (with a crash-proof
 * fallback).
 */
final class CrystalGlassDrawable extends Drawable {
  /** Neutral crystal glass surface (monochrome ink on light / white on dark). */
  static final int KIND_SURFACE = 0;
  /** Monochrome primary CTA: #111111 on light, #FFFFFF on dark. */
  static final int KIND_ACCENT = 1;
  static final int KIND_DANGER = 2;

  private final boolean dark;
  private final float radiusPx;
  private final int baseColor;
  private final int fallbackFill;
  private final int glassAlpha;
  private final float power;
  private final float depth;
  private int drawableAlpha = 255;

  private CrystalGlassDrawable(
      boolean dark,
      float radiusPx,
      int baseColor,
      int fallbackKind,
      int glassAlpha,
      float power,
      float depth) {
    this.dark = dark;
    this.radiusPx = radiusPx;
    this.baseColor = baseColor;
    this.fallbackFill = fallbackKind < 0 ? 0 : CrystalGlass.fallbackFill(dark, fallbackKind);
    this.glassAlpha = glassAlpha;
    this.power = power;
    this.depth = depth;
  }

  /** Floating dock capsule glass (default dock transparency). */
  static CrystalGlassDrawable capsule(Context context, boolean dark) {
    float d = context.getResources().getDisplayMetrics().density;
    return new CrystalGlassDrawable(
        dark,
        UiTokens.TAB_OUTER_RADIUS_DP * d,
        UiTokens.glassBaseCapsule(dark),
        0,
        UiTokens.glassAlphaCapsule(dark, GlassLevel.DEFAULT_DOCK_PERCENT),
        UiTokens.GLASS_POWER_CAPSULE,
        UiTokens.GLASS_DEPTH_CAPSULE);
  }

  /** Sliding selection pill glass (concentric 24dp). */
  static CrystalGlassDrawable pill(Context context, boolean dark) {
    float d = context.getResources().getDisplayMetrics().density;
    return new CrystalGlassDrawable(
        dark,
        UiTokens.tabPillRadiusDp() * d,
        UiTokens.glassBasePill(dark),
        1,
        UiTokens.glassAlphaPill(dark, GlassLevel.DEFAULT_DOCK_PERCENT),
        UiTokens.GLASS_POWER_PILL,
        UiTokens.GLASS_DEPTH_PILL);
  }

  /** Button glass: surface (neutral), primary (monochrome black/white CTA) or danger. */
  static CrystalGlassDrawable button(Context context, boolean dark, int kind) {
    float d = context.getResources().getDisplayMetrics().density;
    int base;
    int fallbackKind;
    int alpha;
    if (kind == KIND_ACCENT) {
      base = dark ? UiTokens.GLASS_BASE_PRIMARY_DARK : UiTokens.GLASS_BASE_PRIMARY_LIGHT;
      fallbackKind = 3;
      alpha = 0xF4;
    } else if (kind == KIND_DANGER) {
      base = 0xFFC62828;
      fallbackKind = 4;
      alpha = 0xF4;
    } else {
      base = UiTokens.glassBaseSurface(dark);
      fallbackKind = 2;
      alpha = dark ? 0xE0 : 0xE8;
    }
    return new CrystalGlassDrawable(
        dark,
        UiTokens.BUTTON_RADIUS_DP * d,
        base,
        fallbackKind,
        alpha,
        UiTokens.GLASS_POWER_BUTTON,
        UiTokens.GLASS_DEPTH_BUTTON);
  }

  /** Quick-switch chip glass: primary crystal when selected, neutral crystal otherwise. */
  static CrystalGlassDrawable chip(Context context, boolean dark, boolean selected) {
    float d = context.getResources().getDisplayMetrics().density;
    int base =
        selected
            ? (dark ? UiTokens.GLASS_BASE_PRIMARY_DARK : UiTokens.GLASS_BASE_PRIMARY_LIGHT)
            : UiTokens.glassBaseSurface(dark);
    int fallbackKind = selected ? 3 : 2;
    int alpha = selected ? 0xF2 : (dark ? 0xDC : 0xE4);
    return new CrystalGlassDrawable(
        dark,
        UiTokens.CHIP_RADIUS_DP * d,
        base,
        fallbackKind,
        alpha,
        UiTokens.GLASS_POWER_CHIP,
        UiTokens.GLASS_DEPTH_CHIP);
  }

  @Override
  public void draw(Canvas canvas) {
    Rect b = getBounds();
    if (b.width() <= 0 || b.height() <= 0) return;
    int alpha = UiTokens.scaleAlpha(glassAlpha, drawableAlpha);
    CrystalGlass.draw(
        canvas,
        b.left,
        b.top,
        b.right,
        b.bottom,
        radiusPx,
        baseColor,
        fallbackFill,
        power,
        depth,
        alpha,
        0f,
        0f,
        0f,
        dark);
  }

  @Override
  public void setAlpha(int alpha) {
    int a = Math.max(0, Math.min(255, alpha));
    if (a == drawableAlpha) return;
    drawableAlpha = a;
    invalidateSelf();
  }

  @Override
  public int getAlpha() {
    return drawableAlpha;
  }

  @Override
  public void setColorFilter(ColorFilter cf) {}

  @Override
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
}
