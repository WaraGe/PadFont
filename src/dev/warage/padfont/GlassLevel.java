// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java model of the Liquid Glass transparency preferences (no Android imports).
package dev.warage.padfont;

import java.util.Locale;

/**
 * Transparency preferences for the Liquid Glass surfaces. v1.2 had one 0–100% slider that moved
 * the bottom capsule dock AND every card together; v1.2.1 splits it into two independent sliders:
 *
 * <ul>
 *   <li><b>Dock transparency</b> — {@code SharedPreferences("ui").getString("dock_glass_pct")}:
 *       the floating bottom capsule bar and its sliding selection indicator only.
 *   <li><b>Card transparency</b> — {@code SharedPreferences("ui").getString("card_glass_pct")}:
 *       the card surfaces (and the update popup surface) only.
 * </ul>
 *
 * <p>Semantics stay the same for both: <b>0% = most opaque</b> (alpha 255) and <b>100% = fully
 * transparent</b> (alpha 0 — clear glass with only a thin specular rim). Defaults: dock 35%,
 * card 20% (crisp and readable).
 *
 * <p>Migration from v1.2's single {@code "glass"} key (and v1.1.x presets): the old value was
 * mostly used for the dock, so it becomes the dock value; the card value starts at its readable
 * default. The old preset ids still map to the percent that reproduces the old exact surface
 * alpha: {@code clear} (150) → 41%, {@code medium} (196) → 23%, {@code dense} (232) → 9%.
 */
public final class GlassLevel {
  public static final String PREFS = "ui";

  /** v1.2 legacy single-slider key — read only to migrate the dock value to {@link #DOCK_KEY}. */
  public static final String KEY = "glass";

  /** v1.2.1: bottom dock (capsule + selection indicator) transparency percent. */
  public static final String DOCK_KEY = "dock_glass_pct";

  /** v1.2.1: card surfaces (and update popup) transparency percent. */
  public static final String CARD_KEY = "card_glass_pct";

  /** Legacy preset ids (v1.0 – v1.1.9), read only to migrate the stored value. */
  public static final String CLEAR = "clear";
  public static final String MEDIUM = "medium";
  public static final String DENSE = "dense";
  public static final String[] LEGACY_IDS = {CLEAR, MEDIUM, DENSE};

  public static final int MIN_PERCENT = 0;
  public static final int MAX_PERCENT = 100;

  /** v1.2.1 default dock transparency: 35% (airy glass dock). */
  public static final int DEFAULT_DOCK_PERCENT = 35;

  /** v1.2.1 default card transparency: 20% (alpha 204 — crisp, readable cards). */
  public static final int DEFAULT_CARD_PERCENT = 20;

  /** Backwards-compatible alias of {@link #DEFAULT_DOCK_PERCENT}. */
  public static final int DEFAULT_PERCENT = DEFAULT_DOCK_PERCENT;

  /**
   * v1.2.1: dialogs / popups (update popup, install-blocked dialog) are excluded from BOTH
   * transparency sliders — they always stay a crisp, readable, opaque glass surface (0% = the
   * densest, fully opaque tint).
   */
  public static final int DIALOG_FIXED_PERCENT = 0;

  /** Legacy presets mapped to the percent that gives the same surface alpha (150 / 196 / 232). */
  public static final int LEGACY_CLEAR_PERCENT = 41;
  public static final int LEGACY_MEDIUM_PERCENT = 23;
  public static final int LEGACY_DENSE_PERCENT = 9;

  /** Surface kinds for {@link #alphaFor(int, int)}. */
  public static final int KIND_DOCK = 0;
  public static final int KIND_INDICATOR = 1;
  public static final int KIND_CARD = 2;
  public static final int KIND_DIALOG = 3;

  /**
   * Opacity curve exponent per kind: alpha = 255 × (1 − p/100)^gamma. Every kind hits exactly
   * 255 at 0% (opaque) and exactly 0 at 100% (clear) — the v1.2 additive offsets left residual
   * grey tint (alpha 28–40) at 100%, which made the glass look milky.
   */
  private static final float[] GAMMA = {1.15f, 0.85f, 1.00f, 0.90f};

  private GlassLevel() {}

  /** Clamps a slider percent into {@link #MIN_PERCENT}..{@link #MAX_PERCENT}. */
  public static int clamp(int percent) {
    return Math.max(MIN_PERCENT, Math.min(MAX_PERCENT, percent));
  }

  /**
   * Linear surface alpha (0..255) for a transparency percent: 0% → 255 (opaque), 100% → 0
   * (fully clear). Rounded so the legacy percents 41/23/9 reproduce the old preset alphas
   * 150/196/232 exactly.
   */
  public static int surfaceAlpha(int percent) {
    int p = clamp(percent);
    return Math.round(255f * (MAX_PERCENT - p) / 100f);
  }

  /**
   * Tint alpha (0..255) for a glass surface kind. 0% → 255 (fully opaque) and 100% → 0 (fully
   * clear, no tint at all) for every kind; values below 10 are floored to 0 so the last steps
   * of the slider never leave a visible haze.
   */
  public static int alphaFor(int kind, int percent) {
    int p = clamp(percent);
    if (p >= MAX_PERCENT) return 0;
    if (p <= MIN_PERCENT) return 255;
    float op = (MAX_PERCENT - p) / 100f;
    int idx = Math.max(0, Math.min(GAMMA.length - 1, kind));
    int a = Math.round(255f * (float) Math.pow(op, GAMMA[idx]));
    return a < 10 ? 0 : Math.min(255, a);
  }

  /** True when the kind belongs to the dock scope (capsule + sliding indicator). */
  public static boolean isDockKind(int kind) {
    return kind == KIND_DOCK || kind == KIND_INDICATOR;
  }

  /**
   * Parses a stored percent value: a decimal percent ("0".."100", optional "%" suffix and
   * surrounding blanks, out-of-range numbers clamped to 0/100) or a legacy preset id
   * ("clear"/"medium"/"dense"). Missing, blank or unknown values fall back to
   * {@link #DEFAULT_DOCK_PERCENT}.
   */
  public static int percentFromStored(String raw) {
    int parsed = parseStrict(raw);
    return parsed < 0 ? DEFAULT_DOCK_PERCENT : parsed;
  }

  /**
   * Strict parse of one stored value; -1 when it is missing, blank or not a known value.
   *
   * <p>v1.3.1 audit: only ASCII digits (plus an optional trailing %) are a stored percent.
   * Before, {@code Integer.parseInt} accepted a sign — a stored {@code "-0"}, {@code "-000"}
   * or {@code "+5"} was read as 0/5 %, and {@code "-5"} was silently clamped to 0 %.
   */
  static int parseStrict(String raw) {
    if (raw == null) return -1;
    String t = raw.trim().toLowerCase(Locale.ROOT);
    if (t.isEmpty()) return -1;
    if (CLEAR.equals(t)) return LEGACY_CLEAR_PERCENT;
    if (MEDIUM.equals(t)) return LEGACY_MEDIUM_PERCENT;
    if (DENSE.equals(t)) return LEGACY_DENSE_PERCENT;
    if (t.endsWith("%")) t = t.substring(0, t.length() - 1).trim();
    if (t.isEmpty() || t.length() > 9) return -1;
    for (int i = 0; i < t.length(); i++) {
      char c = t.charAt(i);
      if (c < '0' || c > '9') return -1;
    }
    try {
      return clamp(Integer.parseInt(t));
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  /**
   * Dock percent from the stored dock value and the v1.2 legacy single-slider value. A valid
   * stored dock value wins; otherwise a valid legacy value is migrated; otherwise the default.
   */
  public static int dockPercent(String dockRaw, String legacyRaw) {
    int dock = parseStrict(dockRaw);
    if (dock >= 0) return dock;
    int legacy = parseStrict(legacyRaw);
    return legacy >= 0 ? legacy : DEFAULT_DOCK_PERCENT;
  }

  /**
   * Card percent from the stored card value. Missing or invalid values fall back to the
   * readable default — the v1.2 shared slider value is deliberately NOT carried over to cards.
   */
  public static int cardPercent(String cardRaw) {
    int card = parseStrict(cardRaw);
    return card >= 0 ? card : DEFAULT_CARD_PERCENT;
  }

  /** Reads the stored dock transparency percent (v1.2 legacy single value migrated). */
  public static int dockFromStore(Lang.Store store) {
    if (store == null) return DEFAULT_DOCK_PERCENT;
    return dockPercent(store.read(DOCK_KEY, null), store.read(KEY, null));
  }

  /** Reads the stored card transparency percent (missing → readable default). */
  public static int cardFromStore(Lang.Store store) {
    if (store == null) return DEFAULT_CARD_PERCENT;
    return cardPercent(store.read(CARD_KEY, null));
  }

  /** v1.2 compatibility alias: the dock value. */
  public static int fromStore(Lang.Store store) {
    return dockFromStore(store);
  }

  /** Saves the clamped dock transparency percent as a decimal string. */
  public static void saveDock(Lang.Store store, int percent) {
    if (store == null) return;
    store.write(DOCK_KEY, String.valueOf(clamp(percent)));
  }

  /** Saves the clamped card transparency percent as a decimal string. */
  public static void saveCard(Lang.Store store, int percent) {
    if (store == null) return;
    store.write(CARD_KEY, String.valueOf(clamp(percent)));
  }

  /** v1.2 compatibility alias of {@link #saveDock(Lang.Store, int)}. */
  public static void save(Lang.Store store, int percent) {
    saveDock(store, percent);
  }

  /**
   * Writes the v1.2.1 split keys once when they are missing: the v1.2 {@code glass} value (or an
   * older preset id) becomes the dock value, and the card value starts at its readable default.
   * Existing v1.2.1 values are never overwritten.
   */
  public static void migrate(Lang.Store store) {
    if (store == null) return;
    if (parseStrict(store.read(DOCK_KEY, null)) < 0) saveDock(store, dockFromStore(store));
    if (parseStrict(store.read(CARD_KEY, null)) < 0) saveCard(store, cardFromStore(store));
  }

  // ---------------------------------------------------------------- unified numeric field (v1.2.9)

  /** One ± tap of the stepper buttons moves the value by this many percent. */
  public static final int STEP = 1;

  /** Validation results of a direct keypad entry for a 0–100 % field (v1.2.9). */
  public static final int INPUT_OK = 0, INPUT_EMPTY = 1, INPUT_NOT_NUMBER = 2,
      INPUT_OUT_OF_RANGE = 3;

  /** Display label of a transparency percent, e.g. "42%". */
  public static String label(int percent) {
    return clamp(percent) + "%";
  }

  /**
   * One stepper step from {@code current}: stays inside 0–100 (a − tap at 0 keeps 0, a + tap at
   * 100 keeps 100) instead of wrapping around.
   */
  public static int step(int current, int delta) {
    return clamp(current + delta);
  }

  /**
   * Strips surrounding spaces and one trailing percent sign (ASCII {@code %} or full-width
   * {@code ％}) from a typed value; null becomes "".
   */
  public static String digitsOf(String raw) {
    if (raw == null) return "";
    String s = raw.trim();
    if (s.endsWith("%") || s.endsWith("\uff05")) s = s.substring(0, s.length() - 1).trim();
    return s;
  }

  /**
   * Validates a typed value for the 0–100 % field (v1.2.9, same rule as PadCTS v1.2.9
   * GlassOpacity.validateInput). Only digits are accepted (a sign, a decimal point or letters are
   * {@link #INPUT_NOT_NUMBER}); leading zeros are ignored ("050" is 50); anything outside
   * {@link #MIN_PERCENT}–{@link #MAX_PERCENT} (e.g. 101, 150, 1000) is {@link
   * #INPUT_OUT_OF_RANGE} — it is never clamped silently, so the caller can show an error instead.
   */
  public static int validateInput(String raw) {
    return validateRangedInput(digitsOf(raw), MIN_PERCENT, MAX_PERCENT);
  }

  /**
   * v1.3.0: the same typed-number rule for any integer range {@code min..max} (the transparency
   * % fields 0–100 and the preview font size sp field 12–40 share it). {@code raw} is the
   * already unit-stripped text (callers such as PreviewSize strip their own "sp" suffix first).
   * Only ASCII digits are accepted; leading zeros are ignored; a value outside the range — or
   * more than 9 significant digits, which can never fit and would overflow parseInt — is
   * {@link #INPUT_OUT_OF_RANGE}, never clamped silently.
   */
  public static int validateRangedInput(String raw, int min, int max) {
    String s = raw == null ? "" : raw.trim();
    if (s.isEmpty()) return INPUT_EMPTY;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return INPUT_NOT_NUMBER;
    }
    int i = 0;
    while (i < s.length() - 1 && s.charAt(i) == '0') i++;
    String digits = s.substring(i);
    if (digits.length() > 9) return INPUT_OUT_OF_RANGE;
    long v;
    try {
      v = Long.parseLong(digits);
    } catch (NumberFormatException e) {
      return INPUT_OUT_OF_RANGE;
    }
    return v >= min && v <= max ? INPUT_OK : INPUT_OUT_OF_RANGE;
  }

  /** The typed value when {@link #validateInput} says {@link #INPUT_OK}, else −1. */
  public static int inputValue(String raw) {
    return rangedInputValue(digitsOf(raw), MIN_PERCENT, MAX_PERCENT);
  }

  /** v1.3.0: parsed value for a {@code min..max} field when {@link #validateRangedInput} is OK, else −1. */
  public static int rangedInputValue(String raw, int min, int max) {
    if (validateRangedInput(raw, min, max) != INPUT_OK) return -1;
    String s = raw.trim();
    int i = 0;
    while (i < s.length() - 1 && s.charAt(i) == '0') i++;
    return Integer.parseInt(s.substring(i));
  }

  /**
   * Lang key of the message for a rejected entry: out-of-range (or non-numeric) numbers say the
   * value is invalid and name the allowed range; an empty field asks for a value.
   */
  public static String inputErrorKey(int validation) {
    return validation == INPUT_EMPTY ? "num_err_empty" : "num_invalid_range";
  }

  // ---------------------------------------------------------------- v1.3.1 input draft (Draft)

  /** Longest draft text kept per field — the value pill accepts at most 4 characters. */
  public static final int DRAFT_MAX_TEXT = 4;

  /**
   * v1.3.1: keeps only what an integer entry can carry — ASCII digits, a sign, a decimal point,
   * a percent sign and spaces — at most {@link #DRAFT_MAX_TEXT} characters after trimming.
   *
   * <p>Audit: whitespace is trimmed BEFORE the length cap (same rule as PadGuard v0.2.7
   * NumberField.draftText), so a padded entry like {@code "        42"} is still {@code "42"}
   * instead of being cut to spaces, and control/format characters can never be stored.
   */
  public static String draftText(String raw) {
    if (raw == null) return "";
    // Trim FIRST (audit: a padded entry like "        42" must still become "42"), then keep the
    // numeric characters up to a small bound and cap the final text at DRAFT_MAX_TEXT.
    String trimmed = raw.trim();
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < trimmed.length() && b.length() < DRAFT_MAX_TEXT * 4; i++) {
      char c = trimmed.charAt(i);
      boolean ok =
          (c >= '0' && c <= '9')
              || c == '-'
              || c == '+'
              || c == '.'
              || c == '%'
              || c == '\uff05'
              || c == ' ';
      if (ok) b.append(c);
    }
    String t = b.toString().trim();
    return t.length() > DRAFT_MAX_TEXT ? t.substring(0, DRAFT_MAX_TEXT) : t;
  }

  /**
   * v1.3.1: one numeric field's in-progress text (blank mid-edit or a rejected entry such as
   * 150 or -0) kept across onPause, recreation, a language/theme switch and a page rebuild.
   * Restoring a draft puts the typed characters and the inline range error back on screen; it
   * never calls the field's apply callback, so a draft can never be applied by itself.
   */
  public static final class Draft {
    /** Characters as typed (digits, sign, '.', '%' and spaces only), trimmed, ≤ 4 characters. */
    public final String text;
    /** Classification for the 0–100 % field: INPUT_OK / EMPTY / NOT_NUMBER / OUT_OF_RANGE. */
    public final int validation;

    private Draft(String text, int validation) {
      this.text = text;
      this.validation = validation;
    }

    /** Builds a draft from raw typed text (cleaned with {@link #draftText(String)}). */
    public static Draft of(String raw) {
      String t = draftText(raw);
      return new Draft(t, validateInput(t));
    }

    /** True when the text is a valid 0–100 % value (the caller applies it and drops the draft). */
    public boolean valid() {
      return validation == INPUT_OK;
    }

    /** True when the field should show its inline range error (rejected, not merely blank). */
    public boolean showError() {
      return validation != INPUT_OK && validation != INPUT_EMPTY;
    }

    public String errorKey() {
      return inputErrorKey(validation);
    }

    public int value() {
      return inputValue(text);
    }
  }
}
