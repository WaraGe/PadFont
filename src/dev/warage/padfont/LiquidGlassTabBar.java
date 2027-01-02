// SPDX-License-Identifier: GPL-3.0-only
// PadFont — v2.0.2 GuardWire crystal liquid-glass floating tab bar.
// Crystal glass renderer ported from GuardWire v0.0.2 (AgslLens / CrystalGlass / Spring /
// TabBarMath, Apache-2.0) which adapts LiquidDroid (Apache-2.0, lens.wgsl / Optics.kt).
// See THIRD_PARTY_NOTICES.md.
package dev.warage.padfont;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * PadFont v2.0.2 — <b>GuardWire crystal liquid-glass floating tab bar</b> (pure Android Java,
 * no blur, zero new dependencies/permissions).
 *
 * <h3>Shape — concentric radius formula</h3>
 * <ul>
 *   <li>Floating capsule: height {@code 72dp} ({@link UiSpec#BAR_HEIGHT}), outer radius
 *       {@code 28dp}, inner padding {@code 4dp}; the dock itself is a compact centred floating
 *       capsule (320dp default, user adjustable in Settings → 하단 바).</li>
 *   <li>Sliding selection pill: radius {@code 24dp = 28 − 4} (concentric), 4dp inset.</li>
 * </ul>
 *
 * <h3>Glass — GuardWire / LiquidDroid crystal (v2.0.2 full replacement of the old glass bar)</h3>
 * <p>The capsule and sliding pill are drawn by {@link CrystalGlass}: on API 33+ hardware canvases
 * the LiquidDroid-adapted AGSL lens ({@link AgslLens}) renders the refraction lip, specular return
 * and glow; on API 28–32, software canvases or any lens shader error the pure Canvas crystal
 * (translucent fill + alpha-gradient specular rim + top lens sheen) draws instead — guarded so a
 * vendor shader problem can never crash the app. All glass tones are monochrome white/black
 * ({@link UiTokens#glassBaseCapsule} / {@link UiTokens#glassBasePill}) over the pure #FFFFFF /
 * #000000 canvas; the dock transparency slider maps to the crystal layer opacity.
 *
 * <h3>Motion — calm critically damped spring, 140ms fast snap</h3>
 * <p>No overshoot / "ting-ting" bounce: the pill follows the finger and settles with
 * {@link TabBarMath#snapValue} (critically damped {@link Spring}, {@link TabBarMath#SNAP_MS} =
 * 140ms). Pressing lifts the glass energy (AGSL touch highlight) and scales the pill to 1.07×
 * with a 120ms spring.
 */
final class LiquidGlassTabBar extends LinearLayout {
  /** Called when the user selects a different tab (tap or drag-snap). */
  interface Listener {
    void onTabSelected(String id);
  }

  private final float density;
  private final int padPx;
  private final int outerRadiusPx;
  private final int pillRadiusPx;
  private final int touchSlop;
  private final int count = Tabs.TABS.length;

  private final LinearLayout[] cells = new LinearLayout[Tabs.TABS.length];
  private final ImageView[] icons = new ImageView[Tabs.TABS.length];
  private final TextView[] labels = new TextView[Tabs.TABS.length];

  private String selected = Tabs.DEFAULT_ID;
  private Listener listener;

  /** Indicator position in tab units (0 .. count−1). */
  private float pos;
  private float pillScale = 1f;
  /** Press-lift energy 0..1 fed to the AGSL touch highlight. */
  private float energy;
  private float pointerX;
  private float pointerY;

  private boolean grabbing;
  private boolean dragging;
  private float downX;
  private float downY;
  private float grabStartPos;
  /** v1.2.8: event time of the last drag boundary tick (throttle for CLOCK_TICK haptics). */
  private long lastBoundaryTickMs;

  /** Dock transparency percent (0 = opaque, 100 = clearest), from the Settings slider. */
  private int dockPercent = GlassLevel.DEFAULT_DOCK_PERCENT;

  private ValueAnimator snapAnim;
  private ValueAnimator scaleAnim;
  private ValueAnimator energyAnim;

  private final android.graphics.RectF pillRect = new android.graphics.RectF();
  private final float[] pillBox = new float[4];

  LiquidGlassTabBar(Context c) {
    super(c);
    density = getResources().getDisplayMetrics().density;
    padPx = Math.round(UiSpec.BAR_PADDING * density);
    outerRadiusPx = Math.round(UiSpec.BAR_OUTER_RADIUS * density);
    pillRadiusPx = Math.round(UiSpec.BAR_INNER_RADIUS * density); // 28 − 4 = 24dp concentric
    touchSlop = Math.max(1, ViewConfiguration.get(c).getScaledTouchSlop());
    setOrientation(HORIZONTAL);
    setGravity(Gravity.CENTER_VERTICAL);
    setClipToPadding(false);
    setClipChildren(false);
    setWillNotDraw(false);
    setClickable(true);
    setFocusable(true);
    setContentDescription(Lang.t("tab_bar_desc"));
    setPadding(padPx, padPx, padPx, padPx);
    for (int i = 0; i < count; i++) {
      final int index = i;
      final Tabs.Tab t = Tabs.TABS[i];
      final String label = Lang.t(t.labelKey);
      LinearLayout cell = new LinearLayout(c);
      cell.setOrientation(LinearLayout.VERTICAL);
      cell.setGravity(Gravity.CENTER);
      cell.setClickable(true);
      cell.setFocusable(true);
      cell.setClipChildren(false);
      cell.setContentDescription(label);
      cell.setBackground(
          new RippleDrawable(
              ColorStateList.valueOf(0x33FFFFFF), null, Views.rounded(c, 0xFFFFFFFF, UiSpec.PILL_RADIUS)));
      cell.setOnClickListener(v -> selectIndex(index));
      ImageView icon = new ImageView(c);
      icon.setImageResource(tabIconRes(t.id));
      icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      icon.setLayoutParams(
          new LinearLayout.LayoutParams(
              Math.round(UiSpec.ICON_TAB * density), Math.round(UiSpec.ICON_TAB * density)));
      cell.addView(icon);
      TextView text = new TextView(c);
      text.setText(label);
      text.setTextSize(11);
      text.setGravity(Gravity.CENTER);
      text.setSingleLine(true);
      text.setEllipsize(TextUtils.TruncateAt.END);
      text.setPadding(0, Math.round(UiSpec.GROUP_GAP * density * 0.25f), 0, 0);
      text.setIncludeFontPadding(false);
      text.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      cell.addView(text);
      addView(cell, new LinearLayout.LayoutParams(0, -1, 1f));
      icons[i] = icon;
      labels[i] = text;
      cells[i] = cell;
    }
    pos = Tabs.indexOf(selected);
    applyTints();
    applyPosition();
  }

  void setListener(Listener l) {
    listener = l;
  }

  /** Live dock transparency update from the Settings slider (0 = opaque, 100 = clearest). */
  void setDockPercent(int percent) {
    int p = GlassLevel.clamp(percent);
    if (p == dockPercent) return;
    dockPercent = p;
    invalidate();
  }

  int dockPercent() {
    return dockPercent;
  }

  /** Moves the selection (programmatic tab switch); does not call the listener. */
  void setSelectedTab(String id, boolean animate) {
    int idx = Tabs.indexOf(id);
    selected = Tabs.TABS[idx].id;
    applyTints();
    if (!animate) {
      cancelSnap();
      pos = idx;
      applyPosition();
      return;
    }
    if (Math.abs(pos - idx) < 0.001f) {
      pos = idx;
      applyPosition();
      return;
    }
    snapTo(idx);
  }

  String selectedTab() {
    return selected;
  }

  /** Current fractional pill position (may be mid-drag or mid-snap). */
  float pillPosition() {
    return pos;
  }

  /** Current pill scale (1.0 idle, 1.07 while grabbed). */
  float pillScale() {
    return pillScale;
  }

  /** Current press-lift energy 0..1 fed to the AGSL touch highlight. */
  float energy() {
    return energy;
  }

  private int selectedIndex() {
    return Tabs.indexOf(selected);
  }

  private static int tabIconRes(String id) {
    switch (Tabs.normalize(id)) {
      case Tabs.SETTINGS:
        return R.drawable.op_ic_tab_settings;
      case Tabs.GUIDE:
        return R.drawable.op_ic_tab_guide;
      default:
        return R.drawable.op_ic_tab_home;
    }
  }

  private void applyTints() {
    int sel = selectedIndex();
    int selectedInk =
        LiquidGlassDrawable.selectedTabTextColor(ThemePreference.dark(getContext()));
    int mutedInk = getContext().getColor(R.color.op_text_muted);
    for (int i = 0; i < count; i++) {
      boolean on = i == sel;
      int color = on ? selectedInk : mutedInk;
      icons[i].setImageTintList(ColorStateList.valueOf(color));
      labels[i].setTextColor(color);
      labels[i].setTypeface(
          on ? Views.medium() : Typeface.create("sans-serif", Typeface.NORMAL));
      cells[i].setSelected(on);
    }
  }

  private float cellWidthPx() {
    return LiquidGlassTabBarModel.cellWidth(getWidth(), padPx, count);
  }

  private void applyPosition() {
    for (int i = 0; i < count; i++) {
      float scale = dragging ? LiquidGlassTabBarModel.emphasisScale(pos - i) : 1f;
      icons[i].setScaleX(scale);
      icons[i].setScaleY(scale);
    }
    invalidate();
  }

  // ---------------------------------------------------------------- drawing

  /**
   * v2.0.2 — draws the whole bar with the GuardWire crystal glass renderer ({@link CrystalGlass}):
   * the floating capsule first, then the concentric sliding selection pill. API 33+ hardware
   * canvases use the LiquidDroid AGSL lens; every other case (API 28–32, software canvas,
   * lens failure) automatically falls back to the Canvas crystal inside CrystalGlass.
   */
  @Override
  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    int w = getWidth(), h = getHeight();
    if (w <= 0 || h <= 0 || count == 0) return;
    boolean dark = ThemePreference.dark(getContext());

    // 1) Floating capsule crystal glass (monochrome base tone + dock transparency slider alpha).
    CrystalGlass.draw(
        canvas,
        0f,
        0f,
        w,
        h,
        outerRadiusPx,
        UiTokens.glassBaseCapsule(dark),
        CrystalGlass.fallbackFill(dark, 0),
        UiTokens.GLASS_POWER_CAPSULE,
        UiTokens.GLASS_DEPTH_CAPSULE,
        UiTokens.glassAlphaCapsule(dark, dockPercent),
        pointerX,
        pointerY,
        energy,
        dark);

    // 2) Sliding selection pill — concentric 24dp, denser crystal, same lens renderer.
    float cellW = (w - 2f * padPx) / count;
    float left = padPx + pos * cellW;
    float right = left + cellW;
    float top = padPx;
    float bottom = h - padPx;
    if (right > left && bottom > top) {
      float safeScale = Float.isNaN(pillScale) || pillScale < 1f ? 1f : pillScale;
      pillBox[0] = left;
      pillBox[1] = top;
      pillBox[2] = right;
      pillBox[3] = bottom;
      TabBarMath.scaleRectInside(pillBox, safeScale, 0f, 0f, w, h);
      float halfW = (pillBox[2] - pillBox[0]) / 2f;
      float halfH = (pillBox[3] - pillBox[1]) / 2f;
      float cx = (pillBox[0] + pillBox[2]) / 2f;
      float cy = (pillBox[1] + pillBox[3]) / 2f;
      float pr = Math.min(pillRadiusPx * (halfW / Math.max(1f, cellW / 2f)), Math.min(halfW, halfH));
      pillRect.set(cx - halfW, cy - halfH, cx + halfW, cy + halfH);
      CrystalGlass.draw(
          canvas,
          pillRect.left,
          pillRect.top,
          pillRect.right,
          pillRect.bottom,
          pr,
          UiTokens.glassBasePill(dark),
          CrystalGlass.fallbackFill(dark, 1),
          UiTokens.GLASS_POWER_PILL,
          UiTokens.GLASS_DEPTH_PILL,
          UiTokens.glassAlphaPill(dark, dockPercent),
          pointerX - pillRect.left,
          pointerY - pillRect.top,
          energy,
          dark);
    }
  }

  // ---------------------------------------------------------------- touch / drag

  @Override
  public boolean onInterceptTouchEvent(MotionEvent ev) {
    // The bar owns every touch in its bounds (drag-to-select); cells stay clickable only for
    // accessibility / keyboard activation.
    return true;
  }

  @Override
  public boolean onTouchEvent(MotionEvent ev) {
    if (count == 0) return super.onTouchEvent(ev);
    switch (ev.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        cancelSnap();
        downX = ev.getX();
        downY = ev.getY();
        pointerX = downX;
        pointerY = downY;
        // v1.3.1 (PadGuard v0.2.7 cross-patch): a non-finite DOWN never starts a grab, tick or
        // landing selection — it would poison pos/grabStartPos with NaN.
        boolean finiteDown =
            !Float.isNaN(downX) && !Float.isInfinite(downX)
                && !Float.isNaN(downY) && !Float.isInfinite(downY);
        grabbing = finiteDown;
        dragging = false;
        grabStartPos = pos;
        lastBoundaryTickMs = 0L;
        if (finiteDown) {
          // v1.2.7: haptic tick the moment the pill is grabbed (lens magnify 1.07×).
          performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        animateGrabScale(finiteDown);
        animateEnergy(finiteDown ? 1f : 0f);
        return true;
      case MotionEvent.ACTION_MOVE:
        if (!grabbing) return true;
        float dx = ev.getX() - downX;
        float dy = ev.getY() - downY;
        if (Float.isNaN(dx) || Float.isNaN(dy) || Float.isInfinite(dx) || Float.isInfinite(dy)) {
          return true; // v1.2.9/v1.3.1: NaN / infinite touch never drags
        }
        pointerX = ev.getX();
        pointerY = ev.getY();
        boolean wasDragging = dragging; // v1.3.1: the move that STARTS the drag adds no boundary tick
        if (!dragging && Math.abs(dx) > touchSlop && Math.abs(dx) >= Math.abs(dy)) {
          dragging = true;
        }
        if (dragging) {
          float cell = cellWidthPx();
          if (cell > 0f) {
            float prevPos = pos;
            pos = LiquidGlassTabBarModel.clampPosition(grabStartPos + dx / cell, count);
            // v1.2.8: a light CLOCK_TICK each time the dragged pill crosses a tab boundary
            // (throttled by BOUNDARY_HAPTIC_MIN_MS so a fast drag stays subtle).
            // v1.3.1 (PadGuard v0.2.7 wasDragging parity): the grab tick on DOWN already sounds
            // for the start of the drag, so the first move that begins dragging never adds a
            // second CLOCK_TICK in the same gesture start.
            if (wasDragging) {
              int crossed = LiquidGlassTabBarModel.crossedBoundary(prevPos, pos);
              long now = SystemClock.uptimeMillis();
              if (crossed >= 1
                  && LiquidGlassTabBarModel.boundaryHapticDue(lastBoundaryTickMs, now)) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                lastBoundaryTickMs = now;
              }
            }
            applyPosition();
          }
        } else {
          invalidate();
        }
        return true;
      case MotionEvent.ACTION_UP:
        if (!grabbing) return true;
        grabbing = false;
        animateGrabScale(false);
        animateEnergy(0f);
        if (dragging) {
          dragging = false;
          int target = LiquidGlassTabBarModel.nearestIndex(pos, count);
          String id = Tabs.TABS[target].id;
          boolean changed = !id.equals(selected);
          selected = id;
          applyTints();
          if (changed) performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
          snapTo(target);
          if (changed && listener != null) listener.onTabSelected(id);
        } else {
          // v1.2.9 (PayCal v0.4.4 isTapWithin parity): a press released outside the bar or moved
          // past the touch slop (e.g. a vertical page scroll that started on the bar) is not a
          // tap — it must not select whichever tab sat under the finger at release.
          if (!LiquidGlassTabBarModel.isTapWithin(
              downX, downY, ev.getX(), ev.getY(), getWidth(), getHeight(), touchSlop)) {
            snapTo(selectedIndex());
            return true;
          }
          int idx =
              LiquidGlassTabBarModel.indexAtX(
                  ev.getX(), getWidth(), padPx, count);
          if (idx >= 0) {
            selectIndex(idx);
          } else {
            snapTo(selectedIndex());
          }
        }
        performClick();
        return true;
      case MotionEvent.ACTION_POINTER_UP:
        // v1.2.9 (PayCal v0.4.4 parity): another finger lifting cancels the grab/drag and snaps
        // back to the current tab instead of turning the remaining finger into a tab tap.
        if (grabbing) {
          grabbing = false;
          dragging = false;
          animateGrabScale(false);
          animateEnergy(0f);
          snapTo(selectedIndex());
        }
        return true;
      case MotionEvent.ACTION_CANCEL:
        if (grabbing) {
          grabbing = false;
          dragging = false;
          animateGrabScale(false);
          animateEnergy(0f);
          snapTo(selectedIndex());
        }
        return true;
      default:
        return true;
    }
  }

  @Override
  public boolean performClick() {
    super.performClick();
    return true;
  }

  private void selectIndex(int index) {
    if (index < 0 || index >= count) return;
    String id = Tabs.TABS[index].id;
    boolean changed = !id.equals(selected);
    selected = id;
    applyTints();
    if (changed) performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
    snapTo(index);
    if (changed && listener != null) listener.onTabSelected(id);
  }

  // ---------------------------------------------------------------- springs

  private void cancelSnap() {
    if (snapAnim != null) {
      snapAnim.cancel();
      snapAnim = null;
    }
  }

  /**
   * v2.0.2 GuardWire crystal motion: critically damped snap in {@link TabBarMath#SNAP_MS}
   * (140ms), no overshoot — the pill glides to the tab and stops.
   */
  private void snapTo(int index) {
    cancelSnap();
    final float from = pos;
    final float to = Math.max(0, Math.min(count - 1, index));
    if (Math.abs(from - to) < 0.001f) {
      pos = to;
      applyPosition();
      return;
    }
    snapAnim = ValueAnimator.ofFloat(0f, 1f);
    snapAnim.setDuration(TabBarMath.SNAP_MS);
    snapAnim.setInterpolator(new LinearInterpolator());
    snapAnim.addUpdateListener(
        a -> {
          float t = ((Float) a.getAnimatedValue()).floatValue();
          pos = TabBarMath.snapValue(from, to, t);
          applyPosition();
        });
    snapAnim.start();
  }

  private void animateGrabScale(boolean grabbed) {
    float target = LiquidGlassTabBarModel.grabScale(grabbed);
    if (scaleAnim != null) {
      scaleAnim.cancel();
      scaleAnim = null;
    }
    final float from = pillScale;
    if (Math.abs(from - target) < 0.001f) {
      pillScale = target;
      invalidate();
      return;
    }
    scaleAnim = ValueAnimator.ofFloat(0f, 1f);
    scaleAnim.setDuration(TabBarMath.GRAB_MS);
    scaleAnim.setInterpolator(new LinearInterpolator());
    scaleAnim.addUpdateListener(
        a -> {
          float t = ((Float) a.getAnimatedValue()).floatValue();
          pillScale = Spring.value(from, target, 1f / 7f, t);
          invalidate();
        });
    scaleAnim.start();
    applyPosition();
  }

  private void animateEnergy(float target) {
    if (energyAnim != null) {
      energyAnim.cancel();
      energyAnim = null;
    }
    final float from = energy;
    if (Math.abs(from - target) < 0.001f) {
      energy = target;
      invalidate();
      return;
    }
    energyAnim = ValueAnimator.ofFloat(0f, 1f);
    energyAnim.setDuration(TabBarMath.GRAB_MS);
    energyAnim.setInterpolator(new LinearInterpolator());
    energyAnim.addUpdateListener(
        a -> {
          float t = ((Float) a.getAnimatedValue()).floatValue();
          energy = Spring.value(from, target, 1f / 7f, t);
          invalidate();
        });
    energyAnim.start();
  }

  @Override
  protected void onDetachedFromWindow() {
    super.onDetachedFromWindow();
    cancelSnap();
    if (scaleAnim != null) {
      scaleAnim.cancel();
      scaleAnim = null;
    }
    if (energyAnim != null) {
      energyAnim.cancel();
      energyAnim = null;
    }
  }
}
