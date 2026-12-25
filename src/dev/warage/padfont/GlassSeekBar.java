// SPDX-License-Identifier: GPL-3.0-only
// PadFont — v1.2.1 custom 0–100% glass slider: a rounded track (inactive + active fill) and a
// circular thumb drawn entirely inside the view bounds (20dp side padding), so the thumb, its
// ring and soft shadow are never clipped at 360 dp or in landscape. onDraw() allocates nothing.
package dev.warage.padfont;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

final class GlassSeekBar extends View {
  interface OnChangeListener {
    void onProgressChanged(GlassSeekBar bar, int progress, boolean fromUser);

    void onStartTrackingTouch(GlassSeekBar bar);

    void onStopTrackingTouch(GlassSeekBar bar);
  }

  private final float density;
  private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint thumbShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint thumbFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint thumbRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint thumbDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

  private int max = 100;
  private int progress;
  private int touchPad;
  private float trackHalf;
  private float thumbRadius;
  private float ringHalf;
  private boolean dragging;
  private OnChangeListener listener;

  GlassSeekBar(Context c) {
    super(c);
    density = c.getResources().getDisplayMetrics().density;
    trackHalf = 3f * density;
    thumbRadius = 11f * density;
    ringHalf = 1.4f * density;
    touchPad = Math.round(20f * density);
    trackPaint.setStyle(Paint.Style.FILL);
    activePaint.setStyle(Paint.Style.FILL);
    thumbShadowPaint.setStyle(Paint.Style.FILL);
    thumbShadowPaint.setColor(0x33000000);
    thumbShadowPaint.setMaskFilter(new BlurMaskFilter(2.5f * density, BlurMaskFilter.Blur.NORMAL));
    thumbFillPaint.setStyle(Paint.Style.FILL);
    thumbRingPaint.setStyle(Paint.Style.STROKE);
    thumbRingPaint.setStrokeWidth(2.4f * density);
    thumbDotPaint.setStyle(Paint.Style.FILL);
    setFocusable(true);
    setClickable(true);
    setContentDescription(null);
  }

  void setColors(int track, int active, int thumbFill, int thumbRing) {
    trackPaint.setColor(track);
    activePaint.setColor(active);
    thumbFillPaint.setColor(thumbFill);
    thumbRingPaint.setColor(thumbRing);
    thumbDotPaint.setColor(thumbRing);
    invalidate();
  }

  void setMax(int max) {
    this.max = Math.max(1, max);
    if (progress > max) progress = max;
    invalidate();
  }

  int getMax() {
    return max;
  }

  void setProgress(int progress) {
    int p = clamp(progress);
    if (p == this.progress) return;
    this.progress = p;
    invalidate();
  }

  int getProgress() {
    return progress;
  }

  void setOnChangeListener(OnChangeListener listener) {
    this.listener = listener;
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    int desiredH = Math.round(48f * density);
    int h = resolveSize(desiredH, heightMeasureSpec);
    int w = resolveSize(Math.round(200f * density), widthMeasureSpec);
    setMeasuredDimension(w, h);
  }

  @Override
  protected void onDraw(Canvas canvas) {
    int w = getWidth();
    int h = getHeight();
    if (w <= 0 || h <= 0) return;
    float cy = h * 0.5f;
    float left = touchPad;
    float right = w - touchPad;
    if (right <= left) return;
    float t = max <= 0 ? 0f : progress / (float) max;
    float cx = left + (right - left) * t;

    // Track (inactive) + active fill up to the thumb centre.
    canvas.drawRoundRect(left, cy - trackHalf, right, cy + trackHalf, trackHalf, trackHalf,
        trackPaint);
    if (cx > left) {
      canvas.drawRoundRect(left, cy - trackHalf, cx, cy + trackHalf, trackHalf, trackHalf,
          activePaint);
    }

    // Soft thumb shadow, thumb fill, ring and centre dot — all inside the 20dp side padding.
    canvas.drawCircle(cx, cy + 1.4f * density, thumbRadius + 1.5f * density, thumbShadowPaint);
    canvas.drawCircle(cx, cy, thumbRadius, thumbFillPaint);
    canvas.drawCircle(cx, cy, thumbRadius - ringHalf, thumbRingPaint);
    canvas.drawCircle(cx, cy, 3.6f * density, thumbDotPaint);
  }

  @Override
  public boolean onTouchEvent(MotionEvent e) {
    if (!isEnabled()) return false;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        dragging = true;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        if (listener != null) listener.onStartTrackingTouch(this);
        updateFromTouch(e.getX());
        return true;
      case MotionEvent.ACTION_MOVE:
        if (dragging) updateFromTouch(e.getX());
        return true;
      case MotionEvent.ACTION_UP:
        if (dragging) {
          updateFromTouch(e.getX());
          dragging = false;
          if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
          if (listener != null) listener.onStopTrackingTouch(this);
          performClick();
        }
        return true;
      case MotionEvent.ACTION_CANCEL:
        if (dragging) {
          dragging = false;
          if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
          if (listener != null) listener.onStopTrackingTouch(this);
        }
        return true;
      default:
        return super.onTouchEvent(e);
    }
  }

  @Override
  public boolean performClick() {
    return super.performClick();
  }

  private void updateFromTouch(float x) {
    float left = touchPad;
    float span = getWidth() - 2f * touchPad;
    if (span <= 0) return;
    int p = clamp(Math.round((x - left) / span * max));
    if (p == progress) return;
    progress = p;
    invalidate();
    if (listener != null) listener.onProgressChanged(this, p, true);
  }

  private int clamp(int p) {
    return Math.max(0, Math.min(max, p));
  }

  @Override
  public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
    super.onInitializeAccessibilityNodeInfo(info);
    info.setClassName("android.widget.SeekBar");
    if (Build.VERSION.SDK_INT >= 21) {
      info.setRangeInfo(
          AccessibilityNodeInfo.RangeInfo.obtain(
              AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_PERCENT, 0, max, progress));
    }
    if (isEnabled()) {
      if (progress < max) info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
      if (progress > 0) info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
    }
  }

  @Override
  public boolean performAccessibilityAction(int action, android.os.Bundle args) {
    if (super.performAccessibilityAction(action, args)) return true;
    int step = Math.max(1, max / 20);
    int next = progress;
    if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) next = clamp(progress + step);
    else if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) next = clamp(progress - step);
    else return false;
    if (next == progress) return false;
    progress = next;
    invalidate();
    if (listener != null) listener.onProgressChanged(this, next, true);
    return true;
  }

  @Override
  public CharSequence getAccessibilityClassName() {
    return "android.widget.SeekBar";
  }

}
