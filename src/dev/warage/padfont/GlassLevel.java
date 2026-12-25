// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java model of the Liquid Glass transparency preference (no Android imports).
package dev.warage.padfont;

import java.util.Locale;

/**
 * Transparency preference for the Liquid Glass surfaces (bottom capsule navigation bar, cards,
 * dialogs and the update popup). v1.2 replaced the three-step preset buttons (clear/medium/dense)
 * with a fine 0–100% slider.
 *
 * <p>Semantics: <b>0% = most opaque</b> (glass tint alpha 255) and <b>100% = fully transparent</b>
 * (glass tint alpha 0). The stored value in {@code SharedPreferences("ui").getString("glass")} is
 * a decimal percent ("42"). The old preset ids still stored on devices that upgraded from v1.1.x
 * are mapped to the percent that reproduces the old exact surface alpha: {@code clear} (150) →
 * 41%, {@code medium} (196) → 23% (the default), {@code dense} (232) → 9%. Round-tripping those
 * percents through {@link #surfaceAlpha(int)} gives 150, 196 and 232 again.
 */
public final class GlassLevel {
  public static final String PREFS = "ui";
  public static final String KEY = "glass";

  /** Legacy preset ids (v1.0 – v1.1.9), read only to migrate the stored value. */
  public static final String CLEAR = "clear";
  public static final String MEDIUM = "medium";
  public static final String DENSE = "dense";
  public static final String[] LEGACY_IDS = {CLEAR, MEDIUM, DENSE};

  public static final int MIN_PERCENT = 0;
  public static final int MAX_PERCENT = 100;

  /** v1.2 default: the old "medium" preset (surface alpha 196 = 23% transparency). */
  public static final int DEFAULT_PERCENT = 23;

  /** Legacy presets mapped to the percent that gives the same surface alpha (150 / 196 / 232). */
  public static final int LEGACY_CLEAR_PERCENT = 41;
  public static final int LEGACY_MEDIUM_PERCENT = 23;
  public static final int LEGACY_DENSE_PERCENT = 9;

  private GlassLevel() {}

  /** Clamps a slider percent into {@link #MIN_PERCENT}..{@link #MAX_PERCENT}. */
  public static int clamp(int percent) {
    return Math.max(MIN_PERCENT, Math.min(MAX_PERCENT, percent));
  }

  /**
   * Surface opacity (0..255) of the translucent glass tint for a transparency percent.
   * 0% → 255 (opaque), 100% → 0 (fully clear). Rounded so the legacy percents 41/23/9 reproduce
   * the old preset alphas 150/196/232 exactly.
   */
  public static int surfaceAlpha(int percent) {
    int p = clamp(percent);
    return Math.round(255f * (MAX_PERCENT - p) / 100f);
  }

  /**
   * Parses a stored preference value: a decimal percent ("0".."100", optional "%" suffix and
   * surrounding blanks, out-of-range numbers clamped to 0/100) or a legacy preset id
   * ("clear"/"medium"/"dense"). Missing, blank or unknown values fall back to
   * {@link #DEFAULT_PERCENT}.
   */
  public static int percentFromStored(String raw) {
    if (raw == null) return DEFAULT_PERCENT;
    String t = raw.trim().toLowerCase(Locale.ROOT);
    if (t.isEmpty()) return DEFAULT_PERCENT;
    if (CLEAR.equals(t)) return LEGACY_CLEAR_PERCENT;
    if (MEDIUM.equals(t)) return LEGACY_MEDIUM_PERCENT;
    if (DENSE.equals(t)) return LEGACY_DENSE_PERCENT;
    if (t.endsWith("%")) t = t.substring(0, t.length() - 1).trim();
    if (t.isEmpty()) return DEFAULT_PERCENT;
    try {
      return clamp(Integer.parseInt(t));
    } catch (NumberFormatException e) {
      return DEFAULT_PERCENT;
    }
  }

  /** Reads the stored transparency percent (legacy preset ids migrated, invalid → default). */
  public static int fromStore(Lang.Store store) {
    String raw = store == null ? null : store.read(KEY, null);
    return percentFromStored(raw);
  }

  /** Saves the clamped transparency percent as a decimal string. */
  public static void save(Lang.Store store, int percent) {
    if (store == null) return;
    store.write(KEY, String.valueOf(clamp(percent)));
  }
}
