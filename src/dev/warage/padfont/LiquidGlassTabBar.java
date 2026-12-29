// SPDX-License-Identifier: GPL-3.0-only
// PadFont — v1.2.6 native liquid glass floating tab bar (pure Android Java, zero dependencies).
package dev.warage.padfont;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Floating liquid glass capsule tab bar implementing the
 * {@code Kashifstar151/rn-liquid-glass-bottom-tabs} concept natively:
 *
 * <ul>
 *   <li><b>Concentric geometry</b>: outer capsule radius 28 dp, 4 dp padding → 24 dp selection
 *       pill ({@link UiSpec#BAR_INNER_RADIUS} = 28 − 4). Height 72 dp → pill 64 dp.
 *   <li><b>Drag to select</b>: press and drag — the pill follows the finger; tabs near it flex
 *       slightly ({@link LiquidGlassTabBarModel#emphasisScale}).
 *   <li><b>Magnify on grab</b>: the pill scales to 1.07 (1.06–1.08 lens range) the moment it is
 *       grabbed with a haptic tick and shrinks back when released; v1.2.8 adds a light
 *       {@code CLOCK_TICK} each time the dragged pill crosses a tab boundary (throttled by
 *       {@link LiquidGlassTabBarModel#BOUNDARY_HAPTIC_MIN_MS}).
 *   <li><b>Spring snap</b>: on release the pill springs to the nearest tab (stiffness 220,
 *       damping 16, mass 0.8, semi-implicit Euler in 2 ms sub-steps — all in
 *       {@link LiquidGlassTabBarModel}, desktop-tested).
 *   <li><b>v1.2.7 clear crystal glass (blur 0 %)</b>: outer capsule white glass light 0.22–0.35 /
 *       dark 0.08–0.14 and selection pill ink 0.09–0.14 / white 0.18–0.26 ({@link UiTokens}),
 *       each with a specular rim + top lens highlight; selected ink light {@code #111111} / dark
 *       {@code #FFFFFF}; software canvases fall back to the flat tint + hairline only.
 * </ul>
 *
 * <p>Accessibility: the bar exposes each tab as a clickable, focusable cell (TalkBack can still
 * tap tabs); touch input goes through {@link #onTouchEvent(MotionEvent)} on the bar itself.
 */
final class LiquidGlassTabBar extends FrameLayout {
  /** Called when the user selects a different tab (tap or drag-snap). */
  interface Listener {
    void onTabSelected(String id);
  }

  private final float density;
  private final float paddingPx;
  private final int touchSlop;
  private final int count = Tabs.TABS.length;

  private final View indicator;
  private final LinearLayout row;
  private final ImageView[] icons = new ImageView[Tabs.TABS.length];
  private final TextView[] labels = new TextView[Tabs.TABS.length];
  private final LinearLayout[] cells = new LinearLayout[Tabs.TABS.length];

  private String selected = Tabs.DEFAULT_ID;
  private Listener listener;

  /** Indicator position in tab units (0 .. count−1). */
  private float pos;
  /** Spring state {position, velocity} for the snap animation. */
  private final float[] spring = new float[2];
  private float springTarget;
  private boolean settling;
  private long lastFrameMs;
  private int indicatorWidth;
  private int indicatorHeight;

  private boolean grabbing;
  private boolean dragging;
  private float downX;
  private float downY;
  private float grabStartPos;
  /** v1.2.8: event time of the last drag boundary tick (throttle for CLOCK_TICK haptics). */
  private long lastBoundaryTickMs;

  private final DecelerateInterpolator decelerate = new DecelerateInterpolator();
  private final Runnable frame =
      new Runnable() {
        @Override
        public void run() {
          onFrame();
        }
      };

  LiquidGlassTabBar(Context c) {
    super(c);
    density = getResources().getDisplayMetrics().density;
    paddingPx = UiSpec.BAR_PADDING * density;
    touchSlop = ViewConfiguration.get(c).getScaledTouchSlop();
    setBackground(LiquidGlassDrawable.capsule(c));
    setContentDescription(Lang.t("tab_bar_desc"));
    setClipToPadding(false);
    setClipChildren(false);

    indicator = new View(c);
    indicator.setBackground(LiquidGlassDrawable.indicator(c));
    indicator.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    addView(indicator, new FrameLayout.LayoutParams(0, 0));

    row = new LinearLayout(c);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setPadding(UiSpec.BAR_PADDING, UiSpec.BAR_PADDING, UiSpec.BAR_PADDING, UiSpec.BAR_PADDING);
    for (int i = 0; i < count; i++) {
      final int index = i;
      final Tabs.Tab t = Tabs.TABS[i];
      final String label = Lang.t(t.labelKey);
      LinearLayout cell = new LinearLayout(c);
      cell.setOrientation(LinearLayout.VERTICAL);
      cell.setGravity(Gravity.CENTER);
      cell.setClickable(true);
      cell.setFocusable(true);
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
      text.setEllipsize(android.text.TextUtils.TruncateAt.END);
      text.setPadding(0, Math.round(UiSpec.GROUP_GAP * density), 0, 0);
      text.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      cell.addView(text);
      row.addView(cell, new LinearLayout.LayoutParams(0, -1, 1f));
      icons[i] = icon;
      labels[i] = text;
      cells[i] = cell;
    }
    addView(row, new FrameLayout.LayoutParams(-1, -1));
    pos = Tabs.indexOf(selected);
    spring[0] = pos;
    applyTints();
  }

  void setListener(Listener l) {
    listener = l;
  }

  /** Moves the selection (programmatic tab switch); does not call the listener. */
  void setSelectedTab(String id, boolean animate) {
    int idx = Tabs.indexOf(id);
    selected = Tabs.TABS[idx].id;
    applyTints();
    if (!animate) {
      cancelSettle();
      pos = idx;
      spring[0] = idx;
      spring[1] = 0f;
      applyPosition();
      return;
    }
    if (Math.abs(pos - idx) < 0.001f && !settling) {
      pos = idx;
      applyPosition();
      return;
    }
    snapTo(idx);
  }

  String selectedTab() {
    return selected;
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
    return LiquidGlassTabBarModel.cellWidth(getWidth(), Math.round(paddingPx), count);
  }

  @Override
  protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
    super.onLayout(changed, left, top, right, bottom);
    int w = right - left;
    int h = bottom - top;
    if (w <= 0 || h <= 0) return;
    int cw = Math.round(LiquidGlassTabBarModel.indicatorWidth(w, Math.round(paddingPx), count));
    int ch = Math.round(LiquidGlassTabBarModel.indicatorHeight(h, Math.round(paddingPx), count));
    if (cw != indicatorWidth || ch != indicatorHeight) {
      indicatorWidth = cw;
      indicatorHeight = ch;
      FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) indicator.getLayoutParams();
      lp.width = cw;
      lp.height = ch;
      lp.leftMargin = Math.round(paddingPx);
      lp.topMargin = Math.round(LiquidGlassTabBarModel.indicatorY(h, Math.round(paddingPx), count));
      indicator.setLayoutParams(lp);
    }
    applyPosition();
  }

  private void applyPosition() {
    if (indicatorWidth <= 0 || getWidth() <= 0) return;
    float cell = cellWidthPx();
    indicator.setTranslationX(pos * cell);
    indicator.setTranslationY(0f);
    for (int i = 0; i < count; i++) {
      float scale = LiquidGlassTabBarModel.emphasisScale(pos - i);
      icons[i].setScaleX(scale);
      icons[i].setScaleY(scale);
    }
  }

  private void animateGrabScale(boolean grabbed) {
    float target = LiquidGlassTabBarModel.grabScale(grabbed);
    indicator.animate().cancel();
    indicator
        .animate()
        .scaleX(target)
        .scaleY(target)
        .setDuration(grabbed ? 110 : 140)
        .setInterpolator(decelerate)
        .start();
  }

  private void cancelSettle() {
    settling = false;
    removeCallbacks(frame);
  }

  private void snapTo(int index) {
    springTarget = Math.max(0, Math.min(count - 1, index));
    spring[0] = pos;
    spring[1] = 0f;
    settling = true;
    lastFrameMs = SystemClock.uptimeMillis();
    removeCallbacks(frame);
    postOnAnimation(frame);
  }

  private void onFrame() {
    if (!settling) return;
    long now = SystemClock.uptimeMillis();
    float dt = Math.max(0.001f, Math.min(0.05f, (now - lastFrameMs) / 1000f));
    lastFrameMs = now;
    LiquidGlassTabBarModel.stepSpring(spring, springTarget, dt);
    pos = LiquidGlassTabBarModel.clampPosition(spring[0], count);
    applyPosition();
    if (LiquidGlassTabBarModel.settled(spring[0], spring[1], springTarget)) {
      pos = springTarget;
      spring[0] = springTarget;
      spring[1] = 0f;
      settling = false;
      applyPosition();
    } else {
      postOnAnimation(frame);
    }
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
        cancelSettle();
        downX = ev.getX();
        downY = ev.getY();
        // v1.3.1 (PadGuard v0.2.7 cross-patch): a non-finite DOWN never starts a grab, tick or
        // landing selection — it would poison pos/grabStartPos with NaN.
        boolean finiteDown =
            !Float.isNaN(downX) && !Float.isInfinite(downX)
                && !Float.isNaN(downY) && !Float.isInfinite(downY);
        grabbing = finiteDown;
        dragging = false;
        grabStartPos = pos;
        spring[0] = pos;
        spring[1] = 0f;
        lastBoundaryTickMs = 0L;
        if (finiteDown) {
          // v1.2.7: haptic tick the moment the pill is grabbed (lens magnify 1.07×).
          performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        animateGrabScale(finiteDown);
        return true;
      case MotionEvent.ACTION_MOVE:
        if (!grabbing) return true;
        float dx = ev.getX() - downX;
        float dy = ev.getY() - downY;
        if (Float.isNaN(dx) || Float.isNaN(dy) || Float.isInfinite(dx) || Float.isInfinite(dy)) {
          return true; // v1.2.9/v1.3.1: NaN / infinite touch never drags
        }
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
            spring[0] = pos;
            spring[1] = 0f;
            applyPosition();
          }
        }
        return true;
      case MotionEvent.ACTION_UP:
        if (!grabbing) return true;
        grabbing = false;
        animateGrabScale(false);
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
                  ev.getX(), getWidth(), Math.round(paddingPx), count);
          if (idx >= 0) {
            selectIndex(idx);
          } else {
            snapTo(selectedIndex());
          }
        }
        return true;
      case MotionEvent.ACTION_POINTER_UP:
        // v1.2.9 (PayCal v0.4.4 parity): another finger lifting cancels the grab/drag and snaps
        // back to the current tab instead of turning the remaining finger into a tab tap.
        if (grabbing) {
          grabbing = false;
          dragging = false;
          animateGrabScale(false);
          snapTo(selectedIndex());
        }
        return true;
      case MotionEvent.ACTION_CANCEL:
        if (grabbing) {
          grabbing = false;
          dragging = false;
          animateGrabScale(false);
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
}
