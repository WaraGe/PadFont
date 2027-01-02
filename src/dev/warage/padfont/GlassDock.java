// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ScrollView;

/**
 * Floating dock host for the capsule tab bar.
 *
 * <p>v2.0.2 (GuardWire crystal glass port): the bar itself is drawn by {@link LiquidGlassTabBar}
 * through {@link CrystalGlass} (LiquidDroid-adapted AGSL lens on API 33+ hardware canvases, pure
 * Canvas crystal fallback below or on any RuntimeShader error — no frosted backdrop / RenderEffect
 * blur anywhere). The dock is a compact centred capsule (320 dp default, adjustable 240..720 dp in
 * Settings → 하단 바) and this wrapper owns the scroll auto-hide animation plus the live width
 * updates. (Legacy notes: v1.2.1–v1.2.6 captured the page behind the dock into a RenderNode and
 * applied a 12 dp RenderEffect blur — removed in v1.2.7, blur stays 0 %.)
 *
 * <ul>
 *   <li>no RenderEffect / RenderNode snapshot — content behind the dock stays sharp and readable
 *       through the crystal capsule;</li>
 *   <li>the auto-hide travel on scroll (hide when scrolling down, come back on scroll up) is
 *       unchanged.</li>
 * </ul>
 */
final class GlassDock {

  /**
   * Wraps the page and the floating tab bar in a full-size FrameLayout host. {@code insetDp} is
   * kept for the caller's layout contract (4 dp shadow inset circle); no backdrop view is added.
   */
  static View wrap(ScrollView page, View bar, int insetDp) {
    FrameLayout dock = new FrameLayout(page.getContext());
    float d = page.getResources().getDisplayMetrics().density;
    dock.addView(bar, -1, -1);
    page.setOnScrollChangeListener(new DockScroll(dock, d));
    return dock;
  }

  /**
   * v2.0.2: updates the compact centred dock width live from the Settings width field. The bar
   * fills the wrapper FrameLayout that MainActivity lays out with navLayoutParams(), so the width
   * is written to that wrapper's LayoutParams (centred by Gravity.CENTER_HORIZONTAL).
   */
  static void setDockWidthPx(View bar, int widthPx) {
    if (bar == null || widthPx <= 0) return;
    View parent = bar.getParent() instanceof View ? (View) bar.getParent() : null;
    if (parent == null) return;
    ViewGroup.LayoutParams lp = parent.getLayoutParams();
    if (lp != null && lp.width != widthPx) {
      lp.width = widthPx;
      parent.setLayoutParams(lp);
    }
  }

  /** Scroll listener for the floating dock: runs the auto-hide travel logic only. */
  private static final class DockScroll implements View.OnScrollChangeListener {
    final FrameLayout dock;
    final float d;
    final AccessibilityManager am;
    final DecelerateInterpolator decelerate = new DecelerateInterpolator();
    int travel;
    boolean hidden;

    DockScroll(FrameLayout dock, float d) {
      this.dock = dock;
      this.d = d;
      this.am =
          dock.getContext().getSystemService(AccessibilityManager.class);
    }

    @Override
    public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
      int delta = y - oldY;
      if (Integer.signum(delta) != Integer.signum(travel)) travel = 0;
      travel += delta;
      boolean accessible = am != null && am.isTouchExplorationEnabled();
      boolean hide = !accessible && y > 24 * d && v.canScrollVertically(1)
          && (hidden ? travel > -6 * d : travel > 14 * d);
      if (hide == hidden || dock.getHeight() == 0) return;
      hidden = hide;
      travel = 0;
      dock.animate().translationY(hide ? dock.getHeight() + 32 * d : 0)
          .setDuration(hide ? 170 : 215)
          .setInterpolator(decelerate)
          .start();
    }
  }
}
