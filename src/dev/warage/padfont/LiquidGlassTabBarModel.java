// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java model of the v1.2.6 native liquid glass floating tab bar (no Android imports).
package dev.warage.padfont;

/**
 * Geometry, motion and glass-fallback rules of the floating capsule tab bar, ported from the
 * {@code Kashifstar151/rn-liquid-glass-bottom-tabs} concept to plain Java so they can be tested
 * on a desktop JVM:
 *
 * <ul>
 *   <li><b>Concentric geometry</b>: outer capsule 28 dp, 4 dp padding, so the selection pill is
 *       24 dp ({@link UiSpec#BAR_INNER_RADIUS}). The pill is one cell wide inside the padded row.
 *   <li><b>Grab &amp; drag</b>: the pill follows the finger while the bar is grabbed and grows
 *       symmetrically ({@link #GRAB_SCALE}, 1.05 — inside the 1.04–1.06 window); tabs near the
 *       pill flex slightly ({@link #emphasisScale}).
 *   <li><b>Snap</b>: on release the pill springs to the nearest tab (rounded with a 0.5 cell
 *       threshold) using the library's spring defaults (stiffness 220, damping 16, mass 0.8).
 *   <li><b>3-tier glass fallback</b>: API 31+ RenderEffect blur → flat translucent tint → clear
 *       rim only (100%). No gradient anywhere.
 * </ul>
 */
public final class LiquidGlassTabBarModel {
  private LiquidGlassTabBarModel() {}

  /** Magnify on grab: 1.07 (v1.2.7 lens magnify range 1.06–1.08, same as PadCTS v1.2.6). */
  public static final float GRAB_SCALE = 1.07f;
  /** Lower / upper bounds of the magnify-on-grab lens range. */
  public static final float GRAB_SCALE_MIN = 1.06f;
  public static final float GRAB_SCALE_MAX = 1.08f;
  /** Rest scale of the selection pill. */
  public static final float REST_SCALE = 1.0f;

  /** Fraction of a tab cell the pill must cross before the release snaps to it. */
  public static final float SNAP_THRESHOLD = 0.5f;

  /** Spring defaults of rn-liquid-glass-bottom-tabs (stiffness 220, damping 16, mass 0.8). */
  public static final float SPRING_STIFFNESS = 220f;
  public static final float SPRING_DAMPING = 16f;
  public static final float SPRING_MASS = 0.8f;

  /** Integration step for the semi-implicit Euler spring (seconds). */
  public static final float SPRING_STEP = 0.002f;

  /** Position (tab units) and velocity (tab units/s) under which the pill is considered settled. */
  public static final float SETTLE_POSITION = 0.004f;
  public static final float SETTLE_VELOCITY = 0.05f;

  /** Extra scale a tab icon gains while the pill passes over its centre (ripple deformation). */
  public static final float EMPHASIS_SCALE = 0.06f;

  /** v1.2.8: minimum gap between drag boundary tick haptics (ms) so fast drags stay light. */
  public static final long BOUNDARY_HAPTIC_MIN_MS = 45L;

  // ---- v1.2.7 crystal glass tiers (blur 0 %) ----
  /** Tier 0: gradient-free fallback (software canvas) — flat tint + hairline only. */
  public static final int TIER_FALLBACK = 0;
  /** Tier 1: 100 % clear card — no tint at all (alpha 0). */
  public static final int TIER_CLEAR = 1;
  /** Tier 2: hardware accelerated crystal glass — translucent tint + specular rim + lens. */
  public static final int TIER_CRYSTAL = 2;

  /** Concentric inner radius of the selection pill: outer − padding (28 − 4 = 24). */
  public static int innerRadiusDp(int outerDp, int paddingDp) {
    return UiSpec.concentric(outerDp, paddingDp);
  }

  /** Width of one tab cell inside the padded capsule (px). */
  public static float cellWidth(int barWidthPx, int paddingPx, int count) {
    if (count <= 0) return 0f;
    return Math.max(0f, (barWidthPx - 2f * paddingPx) / count);
  }

  /** Indicator translation X (px) for a fractional position in tab units (0 .. count−1). */
  public static float indicatorX(int barWidthPx, int paddingPx, int count, float position) {
    float cell = cellWidth(barWidthPx, paddingPx, count);
    return paddingPx + clampPosition(position, count) * cell;
  }

  /** Indicator translation Y (px): vertical centring inside the padded capsule. */
  public static float indicatorY(int barHeightPx, int paddingPx, int count) {
    if (count <= 0) return 0f;
    return paddingPx;
  }

  /** Indicator width (px): one tab cell. */
  public static float indicatorWidth(int barWidthPx, int paddingPx, int count) {
    return cellWidth(barWidthPx, paddingPx, count);
  }

  /** Indicator height (px): bar height minus the concentric padding on both sides. */
  public static float indicatorHeight(int barHeightPx, int paddingPx, int count) {
    if (count <= 0) return 0f;
    return Math.max(0f, barHeightPx - 2f * paddingPx);
  }

  /** Clamps an indicator position (tab units) into 0 .. count−1. */
  public static float clampPosition(float position, int count) {
    if (count <= 0) return 0f;
    // v1.2.9 (PayCal v0.4.4 / PadCTS v1.2.9 parity): a NaN position never poisons the pill.
    // v1.3.1: an infinite position is treated the same way (clamping +Inf would park the pill at
    // the last tab and −Inf at the first).
    if (Float.isNaN(position) || Float.isInfinite(position)) return 0f;
    if (position < 0f) return 0f;
    if (position > count - 1) return count - 1;
    return position;
  }

  /** Nearest tab index for a position in tab units (clamped). */
  public static int nearestIndex(float position, int count) {
    if (count <= 0) return 0;
    if (Float.isNaN(position) || Float.isInfinite(position)) return 0;
    int idx = Math.round(position);
    if (idx < 0) return 0;
    if (idx > count - 1) return count - 1;
    return idx;
  }

  /**
   * Tab index for a tap at {@code xPx} inside the bar, or −1 when the point falls in the capsule
   * padding outside any cell.
   */
  public static int indexAtX(float xPx, int barWidthPx, int paddingPx, int count) {
    if (count <= 0) return -1;
    if (Float.isNaN(xPx) || Float.isInfinite(xPx)) return -1;
    float cell = cellWidth(barWidthPx, paddingPx, count);
    if (cell <= 0f) return 0;
    float rel = xPx - paddingPx;
    if (rel < 0f || rel >= cell * count) return -1;
    int idx = (int) (rel / cell);
    return Math.max(0, Math.min(count - 1, idx));
  }

  /**
   * v1.2.9 (PayCal v0.4.4 parity): true only for a tap that ends inside the bar and within the
   * touch slop of where it started. A press released outside the bar, or moved past the touch
   * slop without becoming a horizontal drag, is not a tap and must not select a tab; NaN or
   * non-finite coordinates fail closed.
   */
  public static boolean isTapWithin(
      float downX, float downY, float upX, float upY, int widthPx, int heightPx, float touchSlopPx) {
    if (widthPx <= 0 || heightPx <= 0) return false;
    if (Float.isNaN(downX) || Float.isNaN(downY) || Float.isNaN(upX) || Float.isNaN(upY)) {
      return false;
    }
    if (Float.isInfinite(downX) || Float.isInfinite(downY)
        || Float.isInfinite(upX) || Float.isInfinite(upY)) {
      return false;
    }
    if (upX < 0f || upX > widthPx || upY < 0f || upY > heightPx) return false;
    float slop = Math.max(0f, touchSlopPx);
    return Math.abs(upX - downX) <= slop && Math.abs(upY - downY) <= slop;
  }

  /**
   * v1.2.9 (PayCal v0.4.4 / PadCTS v1.2.9 parity): scales the rect {@code [left, top, right,
   * bottom]} stored in {@code rect[0..3]} around its centre by {@code scale} and clips it inside
   * {@code [minLeft, minTop, maxRight, maxBottom]} in place (no allocation). Keeps a magnified
   * selection pill inside the capsule glass on wide screens and at the first/last tab. A NaN or
   * below-1 scale is treated as 1.
   */
  public static void scaleRectInside(
      float[] rect, float scale, float minLeft, float minTop, float maxRight, float maxBottom) {
    if (rect == null || rect.length < 4) return;
    float s = (Float.isNaN(scale) || scale < 1f) ? 1f : scale;
    float cx = (rect[0] + rect[2]) / 2f;
    float cy = (rect[1] + rect[3]) / 2f;
    float hw = Math.max(0f, rect[2] - rect[0]) * s / 2f;
    float hh = Math.max(0f, rect[3] - rect[1]) * s / 2f;
    float l = cx - hw, r = cx + hw, t = cy - hh, b = cy + hh;
    if (l < minLeft) l = minLeft;
    if (r > maxRight) r = maxRight;
    if (t < minTop) t = minTop;
    if (b > maxBottom) b = maxBottom;
    rect[0] = l;
    rect[1] = t;
    rect[2] = Math.max(l, r);
    rect[3] = Math.max(t, b);
  }

  /**
   * Snap target for a drag position: the pill snaps to a tab once it has moved past the snap
   * threshold (0.5 cell) toward it; otherwise it returns to the index it started from.
   */
  public static int snapIndex(float position, float startIndex, int count) {
    if (count <= 0) return 0;
    if (Float.isNaN(position)) position = startIndex;
    float p = clampPosition(position, count);
    int nearest = nearestIndex(p, count);
    if (Math.abs(nearest - startIndex) > 0) {
      float boundary = (nearest + startIndex) / 2f;
      float crossed = nearest > startIndex ? (p - boundary) : (boundary - p);
      if (crossed >= 0f && Math.abs(nearest - startIndex) == 1) return nearest;
      // Multiple cells crossed: always snap to the nearest tab.
      return nearest;
    }
    return nearest;
  }

  /** Magnified pill scale while grabbed (1.07), 1.0 otherwise. */
  public static float grabScale(boolean grabbed) {
    return grabbed ? GRAB_SCALE : REST_SCALE;
  }

  /**
   * v1.2.8: the tab boundary crossed when the dragged pill moves from {@code prevPos} to
   * {@code nextPos} (a continuous 0 … count−1 slot position). Returns the boundary index k
   * (between slot k−1 and k, 1 … count−1), or −1 when no integer boundary was crossed.
   */
  public static int crossedBoundary(float prevPos, float nextPos) {
    if (Float.isNaN(prevPos) || Float.isNaN(nextPos) || prevPos == nextPos) return -1;
    if (Float.isInfinite(prevPos) || Float.isInfinite(nextPos)) return -1;
    int a = (int) Math.floor(prevPos);
    int b = (int) Math.floor(nextPos);
    // v1.3.0 audit fix: only an actual slot change crosses a boundary. Before, any move inside
    // the same slot k (k >= 1) — e.g. 1.1 → 1.9 — returned k and fired a CLOCK_TICK haptic on
    // every move, even though no tab boundary was crossed.
    if (a == b) return -1;
    int boundary = Math.max(a, b);
    return boundary >= 1 ? boundary : -1;
  }

  /**
   * v1.3.1 (PadGuard v0.2.7 / PadCTS v1.3.1 cross-patch): true when a drag boundary tick may
   * fire now — the first tick of a gesture ({@code lastTickMs <= 0}) or at least
   * {@link #BOUNDARY_HAPTIC_MIN_MS} after the previous one. A clock that moved backwards (negative
   * gap) is not "due", so a system time reset never buzzes repeatedly on every move.
   */
  public static boolean boundaryHapticDue(long lastTickMs, long nowMs) {
    if (lastTickMs <= 0L) return true;
    // v1.3.3 (PadCTS v1.3.4 / SmoothOS v0.4.3 cross-patch): reject a backwards clock BEFORE
    // subtracting. nowMs - lastTickMs can overflow to a positive value (for example nowMs =
    // Long.MIN_VALUE with a positive lastTickMs), which used to fire a tick on every move.
    if (nowMs < lastTickMs) return false;
    return nowMs - lastTickMs >= BOUNDARY_HAPTIC_MIN_MS;
  }

  /** Ripple emphasis scale for a tab icon {@code dist} cells from the held/settling pill centre. */
  public static float emphasisScale(float dist) {
    // v1.2.9: a NaN distance means no ripple deformation (setScaleX(NaN) would hide the icon).
    if (Float.isNaN(dist) || Float.isInfinite(dist)) return 1f;
    float d = Math.abs(dist);
    if (d >= 1f) return 1f;
    return 1f + EMPHASIS_SCALE * (1f - d);
  }

  /**
   * v1.2.7 glass tier: hardware accelerated canvases get clear crystal glass (translucent tint +
   * specular rim + top lens); a software canvas falls back to the flat tint + hairline only. No
   * backdrop blur exists anywhere.
   */
  public static int tierFor(boolean hardwareAccelerated) {
    return hardwareAccelerated ? TIER_CRYSTAL : TIER_FALLBACK;
  }

  /** Name of a tier for diagnostics and tests. */
  public static String tierName(int tier) {
    if (tier == TIER_FALLBACK) return "fallback";
    if (tier == TIER_CLEAR) return "clear";
    return "crystal";
  }

  /**
   * Advances the spring state {position, velocity} toward {@code target} by {@code dtSeconds}
   * using semi-implicit Euler in 2 ms sub-steps (stable at any frame rate, matching the
   * reference implementation).
   */
  public static void stepSpring(float[] state, float target, float dtSeconds) {
    if (state == null || state.length < 2) return;
    float dt = dtSeconds;
    if (dt < 0.001f) dt = 0.001f;
    if (dt > 0.05f) dt = 0.05f;
    float remaining = dt;
    while (remaining > 0f) {
      float h = Math.min(SPRING_STEP, remaining);
      float accel =
          (SPRING_STIFFNESS * (target - state[0]) - SPRING_DAMPING * state[1]) / SPRING_MASS;
      state[1] += accel * h;
      state[0] += state[1] * h;
      remaining -= h;
    }
  }

  /** True when the spring has come to rest on {@code target}. */
  public static boolean settled(float position, float velocity, float target) {
    return Math.abs(position - target) <= SETTLE_POSITION
        && Math.abs(velocity) <= SETTLE_VELOCITY;
  }

  /** Approximate duration (ms) a spring started from rest at {@code distance} tabs takes to settle. */
  public static int settleDurationMs(float distance) {
    float[] st = {0f, 0f};
    int frames = 0;
    while (frames < 120 && !settled(st[0], st[1], distance)) {
      stepSpring(st, distance, 1f / 60f);
      frames++;
    }
    return frames * 16;
  }
}
