// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ScrollView;

/**
 * v1.2.1: blurs only the strip behind the dock, and only while the dock is translucent. The
 * blur strength follows the dock transparency slider (the card slider never touches it); at 100%
 * clear transparency the backdrop layer draws nothing at all, so the page behind the dock shows
 * crisp and unblurred. Never captures the dock itself.
 *
 * <p>v1.2.6: the backdrop mask follows the floating capsule geometry (inset = the bar's
 * concentric padding, corner radius = the bar's outer radius) so the blur matches the capsule's
 * 28 dp corners exactly. The accessibility manager and interpolator are created once instead of
 * on every scroll event, and the backdrop is kept in a field instead of being looked up as
 * child 0 (which was the bar itself on API 28–30 where no backdrop view exists).
 */
final class GlassDock {
  static View wrap(ScrollView page, View bar, int insetDp) {
    FrameLayout dock = new FrameLayout(page.getContext());
    float d = page.getResources().getDisplayMetrics().density;
    Backdrop backdrop = null;
    if (Build.VERSION.SDK_INT >= 31) {
      backdrop = new Backdrop(page, d * insetDp, d * UiSpec.BAR_OUTER_RADIUS);
      dock.addView(backdrop, -1, -1);
    }
    dock.addView(bar, -1, -1);
    final Backdrop bd = backdrop;
    final AccessibilityManager am =
        page.getContext().getSystemService(AccessibilityManager.class);
    final DecelerateInterpolator decelerate = new DecelerateInterpolator();
    final Runnable invalidateBackdrop = () -> {
      if (bd != null) bd.invalidate();
    };
    page.setOnScrollChangeListener(new View.OnScrollChangeListener() {
      int travel;
      boolean hidden;
      public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
        if (!hidden) invalidateBackdrop.run();
        int delta = y - oldY;
        if (Integer.signum(delta) != Integer.signum(travel)) travel = 0;
        travel += delta;
        boolean accessible = am != null && am.isTouchExplorationEnabled();
        boolean hide = !accessible && y > 24 * d && v.canScrollVertically(1)
            && (hidden ? travel > -6 * d : travel > 14 * d);
        if (hide == hidden || dock.getHeight() == 0) return;
        hidden = hide;
        travel = 0;
        invalidateBackdrop.run();
        dock.animate().translationY(hide ? dock.getHeight() + 32 * d : 0)
            .setDuration(hide ? 170 : 215)
            .setInterpolator(decelerate)
            .setUpdateListener(a -> invalidateBackdrop.run()).start();
      }
    });
    return dock;
  }

  /** Live-updates the dock backdrop blur while the dock transparency slider is dragged. */
  static void setDockPercent(View root, int percent) {
    if (root instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) root;
      for (int i = 0; i < group.getChildCount(); i++) {
        setDockPercent(group.getChildAt(i), percent);
      }
      return;
    }
    if (root instanceof Backdrop) ((Backdrop) root).setPercent(percent);
  }

  private static final class Backdrop extends View {
    final ScrollView page;
    final float inset;
    final float cornerRadius;
    final float baseBlur;
    final int[] src = new int[2], dst = new int[2];
    final Path mask = new Path();
    final RenderNode node = new RenderNode("Dock backdrop");
    int percent;
    float blurPx;

    Backdrop(ScrollView page, float inset, float cornerRadius) {
      super(page.getContext());
      this.page = page;
      this.inset = inset;
      this.cornerRadius = cornerRadius;
      this.baseBlur = 11 * getResources().getDisplayMetrics().density;
      this.percent = readDockPercent(getContext());
      applyPercent();
      setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private static int readDockPercent(Context c) {
      try {
        android.content.SharedPreferences p =
            c.getSharedPreferences(GlassLevel.PREFS, Context.MODE_PRIVATE);
        return GlassLevel.dockPercent(
            p.getString(GlassLevel.DOCK_KEY, null), p.getString(GlassLevel.KEY, null));
      } catch (RuntimeException e) {
        return GlassLevel.DEFAULT_DOCK_PERCENT;
      }
    }

    void setPercent(int percent) {
      int p = GlassLevel.clamp(percent);
      if (p == this.percent) return;
      this.percent = p;
      applyPercent();
      invalidate();
    }

    /** Blur fades out with opacity and is exactly off at 100% clear transparency. */
    private void applyPercent() {
      float op = (GlassLevel.MAX_PERCENT - percent) / 100f;
      blurPx = percent >= GlassLevel.MAX_PERCENT ? 0f : baseBlur * (float) Math.pow(op, 1.6f);
      if (blurPx < 0.6f) blurPx = 0f;
      if (Build.VERSION.SDK_INT >= 31) {
        node.setRenderEffect(
            blurPx > 0f
                ? RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                : null);
      }
    }

    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
      mask.reset();
      float r = Math.min(cornerRadius, Math.max(0f, Math.min(w - 2 * inset, h - 2 * inset) * 0.5f));
      mask.addRoundRect(inset, inset, w - inset, h - inset, r, r, Path.Direction.CW);
      node.setPosition(0, 0, w, h);
    }

    protected void onDraw(Canvas c) {
      // 100% clear (or near it): no blur, no backing layer — the page behind shows through.
      if (percent >= GlassLevel.MAX_PERCENT || blurPx <= 0f) return;
      if (!c.isHardwareAccelerated() || !page.isLaidOut()) return;
      page.getLocationInWindow(src);
      getLocationInWindow(dst);
      Canvas layer = node.beginRecording();
      try {
        layer.translate(src[0] - dst[0], src[1] - dst[1] - page.getScrollY());
        page.draw(layer);
      } finally {
        node.endRecording();
      }
      c.save();
      c.clipPath(mask);
      c.drawRenderNode(node);
      c.restore();
    }
  }
}
