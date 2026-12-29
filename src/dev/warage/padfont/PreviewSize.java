// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java model of the v1.3.0 preview font size preference (no Android imports).
package dev.warage.padfont;

import java.util.Locale;

/**
 * Preview font size (sp) for the Home hero sample and the "compare my sentence" panels.
 *
 * <p>v1.2.x drew the hero sample at a fixed 22 sp and both compare panels at a fixed 18 sp. v1.3.0
 * lets the user set one size — 12–40 sp, default 22 sp — stored in {@code
 * SharedPreferences("ui").getString("preview_sp")}. The field follows the exact v1.2.9 unified
 * numeric-field rule of the transparency % controls: tap the number to type it on the numeric
 * keypad, [−]/[+] step by 1, [Pick] opens a 12–40 wheel, and anything outside the range shows
 * "invalid value (allowed range: 12–40 sp)" and is never applied or saved ({@link
 * GlassLevel#validateRangedInput(String, int, int)} is the shared rule).
 */
public final class PreviewSize {
  private PreviewSize() {}

  /** SharedPreferences key (file "ui"). */
  public static final String KEY = "preview_sp";

  /** Allowed range and default of the preview font size in sp. */
  public static final int MIN_SP = 12;
  public static final int MAX_SP = 40;
  public static final int DEFAULT_SP = 22;

  /** One [−]/[+] tap moves the size by 1 sp. */
  public static final int STEP = 1;

  /** Clamps a size into {@link #MIN_SP}..{@link #MAX_SP}. */
  public static int clamp(int sp) {
    return Math.max(MIN_SP, Math.min(MAX_SP, sp));
  }

  /** Display label of a preview size, e.g. "22 sp". */
  public static String label(int sp) {
    return clamp(sp) + " sp";
  }

  /** One stepper step from {@code current}: stays inside 12–40 (no wrap-around). */
  public static int step(int current, int delta) {
    return clamp(current + delta);
  }

  /**
   * Strips surrounding spaces and a trailing unit "sp" (any case, optional space before it, e.g.
   * "30 sp" / "30SP" / "30sp") from a typed value; null becomes "".
   */
  public static String digitsOf(String raw) {
    if (raw == null) return "";
    String s = raw.trim();
    String lower = s.toLowerCase(Locale.ROOT);
    if (lower.endsWith("sp")) s = s.substring(0, s.length() - 2).trim();
    return s;
  }

  /** Validates a typed value for the 12–40 sp field (see {@link GlassLevel#validateRangedInput}). */
  public static int validateInput(String raw) {
    return GlassLevel.validateRangedInput(digitsOf(raw), MIN_SP, MAX_SP);
  }

  /** The typed value when {@link #validateInput} says {@link GlassLevel#INPUT_OK}, else −1. */
  public static int inputValue(String raw) {
    return GlassLevel.rangedInputValue(digitsOf(raw), MIN_SP, MAX_SP);
  }

  /** Lang key of the message for a rejected entry (same keys as the transparency fields). */
  public static String inputErrorKey(int validation) {
    return GlassLevel.inputErrorKey(validation);
  }

  /**
   * Parses a stored value: a decimal number (optional "sp" suffix, out-of-range numbers clamped
   * to 12/40) or the default 22 sp when the value is missing, blank or not a number.
   */
  public static int spFromStored(String raw) {
    String s = digitsOf(raw);
    if (s.isEmpty()) return DEFAULT_SP;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return DEFAULT_SP;
    }
    if (s.length() > 9) return DEFAULT_SP;
    try {
      return clamp(Integer.parseInt(s));
    } catch (NumberFormatException e) {
      return DEFAULT_SP;
    }
  }

  /** Reads the stored preview size in sp (missing / invalid → {@link #DEFAULT_SP}). */
  public static int fromStore(Lang.Store store) {
    if (store == null) return DEFAULT_SP;
    return spFromStored(store.read(KEY, null));
  }

  /** Saves the clamped preview size as a decimal string. */
  public static void save(Lang.Store store, int sp) {
    if (store == null) return;
    store.write(KEY, String.valueOf(clamp(sp)));
  }

  // ---------------------------------------------------------------- v1.3.1 input draft (Draft)

  /**
   * v1.3.1: this field's in-progress text (blank mid-edit or a rejected entry such as 41 or -0)
   * kept across onPause, recreation, a language/theme switch and a page rebuild. The text is
   * cleaned with {@link GlassLevel#draftText(String)} (whitespace trimmed before the length cap)
   * and validated against 12–40 sp. Restoring a draft only puts the characters and the inline
   * range error back on screen — it never calls the size apply callback.
   */
  public static final class Draft {
    /** Characters as typed (digits, sign, '.', spaces only), trimmed, ≤ 4 characters. */
    public final String text;
    /** Classification for the 12–40 sp field (GlassLevel.INPUT_*). */
    public final int validation;

    private Draft(String text, int validation) {
      this.text = text;
      this.validation = validation;
    }

    public static Draft of(String raw) {
      String t = GlassLevel.draftText(raw);
      return new Draft(t, validateInput(t));
    }

    /** True when the text is a valid 12–40 sp value (the caller applies it and drops the draft). */
    public boolean valid() {
      return validation == GlassLevel.INPUT_OK;
    }

    /** True when the field should show its inline range error (rejected, not merely blank). */
    public boolean showError() {
      return validation != GlassLevel.INPUT_OK && validation != GlassLevel.INPUT_EMPTY;
    }

    public String errorKey() {
      return GlassLevel.inputErrorKey(validation);
    }

    public int value() {
      return inputValue(text);
    }
  }
}
