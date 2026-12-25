// SPDX-License-Identifier: GPL-3.0-only
// PadFont — v1.2.1 ambient backdrop: a soft vertical gradient with a few large light orbs in
// the active light/dark palette. It sits behind the transparent cards and the dock so the glass
// transparency and specular rims actually read as glass instead of disappearing on a flat fill.
// onDraw() allocates nothing.
package dev.warage.padfont;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

final class AmbientBackground extends View {
  /** fx, fy (fraction of the view), radius factor (of max(w,h)), centre ARGB colour. */
  private static final float[][] LIGHT_ORBS = {
    {0.10f, 0.08f, 0.62f, 0x99B4D0FA},
    {0.94f, 0.20f, 0.50f, 0x8CD8C6F4},
    {0.02f, 0.74f, 0.55f, 0x7FFADFC2},
    {0.90f, 0.90f, 0.52f, 0x73B8E3D9},
  };
  private static final float[][] DARK_ORBS = {
    {0.12f, 0.10f, 0.66f, 0x661E3F78},
    {0.92f, 0.20f, 0.52f, 0x553B2A78},
    {0.04f, 0.78f, 0.56f, 0x4D0E4A55},
    {0.88f, 0.90f, 0.52f, 0x40224466},
  };

  private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Shader[] orbShaders = new Shader[4];
  private final float[] orbCx = new float[4];
  private final float[] orbCy = new float[4];
  private final float[] orbRad = new float[4];
  private final int orbCount;
  private final boolean dark;

  AmbientBackground(Context c, boolean dark) {
    super(c);
    this.dark = dark;
    this.orbCount = (dark ? DARK_ORBS : LIGHT_ORBS).length;
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    setFocusable(false);
    setClickable(false);
  }

  @Override
  protected void onSizeChanged(int w, int h, int oldW, int oldH) {
    if (w <= 0 || h <= 0) return;
    basePaint.setShader(
        new LinearGradient(
            0, 0, 0, h,
            dark ? new int[] {0xFF070B14, 0xFF03050A} : new int[] {0xFFFCFDFF, 0xFFE9EFF8},
            null, Shader.TileMode.CLAMP));
    float[][] orbs = dark ? DARK_ORBS : LIGHT_ORBS;
    float max = Math.max(w, h);
    for (int i = 0; i < orbCount; i++) {
      float[] o = orbs[i];
      orbCx[i] = w * o[0];
      orbCy[i] = h * o[1];
      orbRad[i] = max * o[2];
      int centre = (int) o[3];
      orbShaders[i] =
          new RadialGradient(
              orbCx[i], orbCy[i], orbRad[i],
              new int[] {centre, centre & 0x00FFFFFF},
              new float[] {0f, 1f}, Shader.TileMode.CLAMP);
    }
  }

  @Override
  protected void onDraw(Canvas canvas) {
    int w = getWidth();
    int h = getHeight();
    if (w <= 0 || h <= 0) return;
    canvas.drawRect(0, 0, w, h, basePaint);
    for (int i = 0; i < orbCount; i++) {
      Shader s = orbShaders[i];
      if (s == null) continue;
      orbPaint.setShader(s);
      canvas.drawCircle(orbCx[i], orbCy[i], orbRad[i], orbPaint);
    }
  }
}
