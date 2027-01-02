// SPDX-License-Identifier: GPL-3.0-only
// Ported into PadFont from GuardWire v0.0.2 (app/src/com/adguard/vpn/wireguard/Spring.java,
// Apache-2.0, Copyright 2026 이성욱). Spring response-time convention matches LiquidDroid
// (Apache-2.0). Pure Java so the desktop JVM tests cover the curve.
package dev.warage.padfont;

/**
 * Critically damped spring curve used by the crystal pill morph and the touch lift on glass
 * (v2.0.2 GuardWire port — calm, no overshoot / no "ting-ting" bounce).
 *
 * <p>The response-time convention (reach the target in roughly one response time, settle without
 * overshoot) matches LiquidDroid's BoundedSpring / Free lens responses (0.155s lift, 0.225s
 * release). {@link #durationMs(float)} is {@code response × 7000}, so the animator runs the
 * chosen duration (default 140ms fast snap) and the curve shape stays the same at every speed.
 */
public final class Spring {
  private Spring() {}

  /** Normalised critically damped step response 0→1 for {@code elapsedSec} at {@code responseSec}. */
  public static float fraction(float responseSec, float elapsedSec) {
    if (responseSec <= 0f) return 1f;
    if (elapsedSec <= 0f) return 0f;
    float u = elapsedSec / responseSec;
    return 1f - (1f + u) * (float) Math.exp(-u);
  }

  /** Value of a critically damped spring that started at {@code from} and aims at {@code to}. */
  public static float value(float from, float to, float responseSec, float elapsedSec) {
    return from + (to - from) * fraction(responseSec, elapsedSec);
  }

  /** Animation length: seven response times leaves under 0.6% of the travel. */
  public static long durationMs(float responseSec) {
    return Math.max(1L, Math.round(Math.max(0.01f, responseSec) * 7000f));
  }
}
