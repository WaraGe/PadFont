// SPDX-License-Identifier: GPL-3.0-only
// Ported into PadFont from GuardWire v0.0.2 (app/src/com/adguard/vpn/wireguard/TabBarMath.java,
// Apache-2.0, Copyright 2026 이성욱) — extended for PadFont's v2.0.2 crystal dock: calm
// critically damped snap (140ms) and the compact centred dock width preference.
package dev.warage.padfont;

import java.util.Locale;

/** Pure geometry and motion for the crystal tab bar (host JVM testable, no Android imports). */
public final class TabBarMath {
  private TabBarMath() {}

  /** Snap animation duration in milliseconds (v2.0.2: GuardWire 140ms fast snap). */
  public static final long SNAP_MS = 140L;
  /** Default fast snap / transition baseline (ms) — matches GuardWire's 140ms. */
  public static final long FAST_SNAP_MS = 140L;
  /** Grab grow / release shrink and touch-lift energy duration (ms). */
  public static final long GRAB_MS = 120L;

  /** v2.0.2 compact centred floating dock: width preference key (file "ui"). */
  public static final String P_WIDTH = "dock_width_dp";
  /** Dock width limits in dp (default 320, user adjustable 240..720, 10dp steps, 16dp margin). */
  public static final int MIN_WIDTH_DP = 240;
  public static final int MAX_WIDTH_DP = 720;
  public static final int DEFAULT_WIDTH_DP = 320;
  public static final int WIDTH_STEP_DP = 10;
  public static final int WIDTH_SIDE_MARGIN_DP = 16;

  /** Grows {@code box} (left, top, right, bottom) around its centre without leaving the capsule. */
  public static void scaleRectInside(float[] box, float scale, float minX, float minY, float maxX, float maxY) {
    if (box == null || box.length < 4) return;
    float s = Float.isNaN(scale) || scale < 1f ? 1f : scale;
    float cx = (box[0] + box[2]) / 2f, cy = (box[1] + box[3]) / 2f;
    float hw = (box[2] - box[0]) / 2f * s, hh = (box[3] - box[1]) / 2f * s;
    box[0] = Math.max(minX, cx - hw);
    box[1] = Math.max(minY, cy - hh);
    box[2] = Math.min(maxX, cx + hw);
    box[3] = Math.min(maxY, cy + hh);
  }

  /** Fractional pill position under a finger x inside a bar of width w with side padding pad. */
  public static float dragPosition(float x, int width, int count, int pad) {
    if (count <= 0) return 0f;
    float cell = (width - 2f * pad) / count;
    if (cell <= 0f) return 0f;
    float pos = (x - pad) / cell - 0.5f;
    return Math.max(0f, Math.min(count - 1, pos));
  }

  /** Tab slot index at x. */
  public static int indexAtX(float x, int width, int count, int pad) {
    if (count <= 0) return 0;
    float cell = (width - 2f * pad) / count;
    if (cell <= 0f) return 0;
    return Math.max(0, Math.min(count - 1, (int) ((x - pad) / cell)));
  }

  /** Pill left edge for fractional position. */
  public static float pillLeft(float pos, int width, int count, int pad) {
    if (count <= 0) return pad;
    float cell = (width - 2f * pad) / count;
    return pad + pos * cell;
  }

  /** Nearest slot for a released drag. */
  public static int nearestIndex(float pos, int count) {
    if (count <= 0) return 0;
    return Math.max(0, Math.min(count - 1, Math.round(pos)));
  }

  /**
   * v2.0.2 GuardWire port: calm critically damped spring, no overshoot (팅팅거리지 않는
   * settle). 0 → 0, 1 → 1 and monotonic in between; uses {@link Spring#fraction} with the
   * LiquidDroid response convention (duration = response × 7000, so t maps to u = 7t).
   */
  public static float springFraction(float t) {
    if (t <= 0f) return 0f;
    if (t >= 1f) return 1f;
    return Spring.fraction(1f / 7f, t);
  }

  /** Pill position during the release snap from {@code from} to {@code to} at linear t 0..1. */
  public static float snapValue(float from, float to, float t) {
    float c = t <= 0f ? 0f : (t >= 1f ? 1f : t);
    return from + (to - from) * springFraction(c);
  }

  /** Clamps a dock width to the absolute 240..720 dp range. */
  public static int clampWidth(int widthDp) {
    return Math.max(MIN_WIDTH_DP, Math.min(MAX_WIDTH_DP, widthDp));
  }

  /** Largest dock width that still leaves 16dp on both sides of a screen of this width. */
  public static int widthMaxDp(int screenWidthDp) {
    int fit = screenWidthDp - 2 * WIDTH_SIDE_MARGIN_DP;
    return Math.max(MIN_WIDTH_DP, Math.min(MAX_WIDTH_DP, fit));
  }

  /** Clamps the stored width to [240dp, min(720dp, screen − 32dp)]. */
  public static int clampWidthDp(int widthDp, int screenWidthDp) {
    int max = widthMaxDp(screenWidthDp);
    int min = Math.min(MIN_WIDTH_DP, max);
    return Math.max(min, Math.min(max, widthDp));
  }

  /** Stored dock width in dp; missing/corrupt values fall back to 320. */
  public static int widthFromStore(Lang.Store store) {
    String v = store == null ? null : store.read(P_WIDTH, null);
    if (v == null) return DEFAULT_WIDTH_DP;
    String s = widthDigits(v);
    if (s.isEmpty() || s.length() > 9) return DEFAULT_WIDTH_DP;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return DEFAULT_WIDTH_DP;
    }
    try {
      return clampWidth(Integer.parseInt(s));
    } catch (NumberFormatException e) {
      return DEFAULT_WIDTH_DP;
    }
  }

  /** Saves the clamped dock width (240..720 dp; the screen clamp is applied at layout time). */
  public static void saveWidth(Lang.Store store, int widthDp) {
    if (store != null) store.write(P_WIDTH, String.valueOf(clampWidth(widthDp)));
  }

  /** Strips spaces and a trailing "dp" unit (any case) from a typed dock width. */
  public static String widthDigits(String raw) {
    if (raw == null) return "";
    String s = raw.trim();
    String lower = s.toLowerCase(Locale.ROOT);
    if (lower.endsWith("dp")) s = s.substring(0, s.length() - 2).trim();
    return s;
  }

  /** Display label of a dock width, e.g. "320 dp". */
  public static String widthLabel(int widthDp) {
    return clampWidth(widthDp) + " dp";
  }

  /** One stepper step from {@code current}: stays inside 240..720 (no wrap-around). */
  public static int widthStep(int current, int delta) {
    return clampWidth(current + delta);
  }
}
