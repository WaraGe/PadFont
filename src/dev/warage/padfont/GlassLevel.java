// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java model of the Liquid Glass transparency preference (no Android imports).
package dev.warage.padfont;

/**
 * Three transparency levels for the Liquid Glass surfaces (bottom capsule navigation bar and
 * dialogs). Stored in {@code SharedPreferences("ui").getString("glass")}. Kept pure Java so the
 * stored-value normalization and the per-level surface opacity are covered by JVM tests.
 */
public final class GlassLevel {
  public static final String PREFS = "ui";
  public static final String KEY = "glass";

  public static final String CLEAR = "clear";
  public static final String MEDIUM = "medium";
  public static final String DENSE = "dense";

  /** The default level: balanced translucency and readability. */
  public static final String DEFAULT_ID = MEDIUM;

  /** Display order of the three levels. */
  public static final String[] IDS = {CLEAR, MEDIUM, DENSE};

  /** Lang keys of the three level labels, in the same order as {@link #IDS}. */
  public static final String[] LABEL_KEYS = {"glass_clear", "glass_medium", "glass_dense"};

  private GlassLevel() {}

  public static String normalize(String id) {
    for (String known : IDS) {
      if (known.equals(id)) return known;
    }
    return DEFAULT_ID;
  }

  public static int indexOf(String id) {
    String n = normalize(id);
    for (int i = 0; i < IDS.length; i++) {
      if (IDS[i].equals(n)) return i;
    }
    return 1;
  }

  /** Readability fallback while the preference is loaded. */
  public static String fromStore(Lang.Store store) {
    String raw = store == null ? null : store.read(KEY, DEFAULT_ID);
    return normalize(raw == null ? null : raw.trim());
  }

  public static void save(Lang.Store store, String id) {
    if (store == null) return;
    store.write(KEY, normalize(id));
  }

  /**
   * Base surface opacity (0..255) of the translucent glass tint for a level: clearer shows more of
   * the page behind it, denser keeps more contrast for long text.
   */
  public static int surfaceAlpha(String id) {
    switch (normalize(id)) {
      case CLEAR:
        return 150;
      case DENSE:
        return 232;
      default:
        return 196;
    }
  }

  /** Label for a level in the active UI language. */
  public static String labelFor(String id) {
    return Lang.t(LABEL_KEYS[indexOf(id)]);
  }
}
