// SPDX-License-Identifier: GPL-3.0-only
// PadFont — v1.2.2 flat neutral page backdrop: a single clean solid fill behind the transparent
// cards and the dock. It replaces v1.2.1's gradient + coloured light orbs, which looked loud and
// garish in light mode. v1.2.5: pure solid white (#FFFFFF) in light mode and pure black (#000000)
// in dark mode (the user's pure white/black backdrop rule), with no gradient and no orbs.
// onDraw() allocates nothing.
package dev.warage.padfont;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

final class AmbientBackground extends View {
  /** Clean neutral page backgrounds — kept in sync with op_background in values/values-night. */
  static final int LIGHT_BG = 0xFFFFFFFF;
  static final int DARK_BG = 0xFF000000;

  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

  AmbientBackground(Context c, boolean dark) {
    super(c);
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(dark ? DARK_BG : LIGHT_BG);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    setFocusable(false);
    setClickable(false);
  }

  @Override
  protected void onDraw(Canvas canvas) {
    int w = getWidth();
    int h = getHeight();
    if (w <= 0 || h <= 0) return;
    canvas.drawRect(0, 0, w, h, paint);
  }
}
