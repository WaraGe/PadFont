// SPDX-License-Identifier: GPL-3.0-only
// PadFont v1.3.8 → v1.3.9 — the total time budget of one update check (16 s) and the per-hop
// timeout rule, with overflow-safe clock subtraction. Pure Java (no Android imports) so the
// desktop JVM tests pin every boundary.
package dev.warage.padfont;

/**
 * v1.3.8 (SmoothOS v0.4.8 · PayCal v0.5.4 cross-patch): one update check's <b>total wall-clock
 * budget</b> and the per-hop timeout rule.
 *
 * <p>Why: {@link AppUpdater#checkLatest(String)} used to run the release API path (up to 5
 * redirect hops × 8 s connect/read) and then the github.com web fallback path (up to 5 hops ×
 * 8 s) with no shared limit, so on a black-holed network one check could take about 80 seconds
 * while the card showed "checking for updates…". Now the check starts one deadline
 * ({@link #TOTAL_MS} = 16 s) and passes it down: every hop takes {@code min(configured,
 * remaining)} as its connect/read timeout ({@link #hopTimeoutMs(int, long)}), the body read
 * checks the deadline between reads, and when the budget is spent the next hop throws
 * {@code timeout} <em>before</em> opening a connection.
 *
 * <p>0 means "wait forever" in {@code HttpURLConnection.setConnectTimeout} / {@code
 * setReadTimeout}, so {@link #hopTimeoutMs(int, long)} returns 0 only to signal "no budget" and
 * every caller refuses to connect on 0 (AppUpdater.openNoRedirect also refuses a 0 timeout).
 *
 * <p>v1.3.9 audit (NextStop v0.1.30 · PadCTS v1.3.10 cross-patch): {@code System.nanoTime()} can
 * be any {@code long} (including negative), so every comparison below is written so that a
 * subtraction can never wrap: {@link #expired(long, long)} only compares, {@link
 * #remainingMs(long, long)} checks the ordering before subtracting and treats a wrapped
 * (negative) difference as "a very large budget left", and {@link #hopTimeoutMs(int, long)} never
 * adds to {@code remainingMs} (so no {@code +999999} ceiling overflow).
 */
public final class UpdateCheck {
  private UpdateCheck() {}

  /**
   * v1.3.8: the hard total wall-clock cap of one check (API attempt + web fallback), 16 seconds
   * — the same value as SmoothOS v0.4.8 and PayCal v0.5.4.
   */
  public static final int TOTAL_MS = 16000;

  /** v1.3.9: deadline value meaning "no time limit" (test seams that keep the old per-hop wait). */
  public static final long NO_DEADLINE = Long.MAX_VALUE;

  /**
   * v1.3.8: the monotonic deadline ({@code System.nanoTime()} scale) of a check started at
   * {@code startNanos}. The addition is clamped to {@link Long#MAX_VALUE} so it can never overflow.
   */
  public static long deadline(long startNanos) {
    final long add = TOTAL_MS * 1_000_000L;
    return startNanos > Long.MAX_VALUE - add ? NO_DEADLINE : startNanos + add;
  }

  /**
   * v1.3.9: true when no budget is left and a check must stop before connecting again. Compares
   * the two clock values directly (no subtraction), so it stays exact to the nanosecond and can
   * never overflow for any pair of {@code long} values; {@link #NO_DEADLINE} is never expired.
   */
  public static boolean expired(long deadlineNanos, long nowNanos) {
    if (deadlineNanos == NO_DEADLINE) return false;
    return nowNanos >= deadlineNanos;
  }

  /**
   * v1.3.8: milliseconds left until {@code deadlineNanos} at {@code nowNanos} — 0 when the
   * budget is spent (never negative). A {@link #NO_DEADLINE} deadline (test seam for "no time
   * limit") and a subtraction overflow report a very large value.
   *
   * <p>v1.3.9: the ordering is checked before any subtraction ({@code nowNanos >= deadlineNanos}
   * returns 0 at once) and a negative difference (which can only be a wrapped subtraction when
   * the deadline is still ahead) reports a large budget instead of 0.
   */
  public static long remainingMs(long deadlineNanos, long nowNanos) {
    if (deadlineNanos == NO_DEADLINE) return Long.MAX_VALUE / 4;
    if (nowNanos >= deadlineNanos) return 0L;
    final long left = deadlineNanos - nowNanos;
    // now < deadline here, so a negative difference means the subtraction wrapped: budget left.
    if (left < 0L) return Long.MAX_VALUE / 4;
    return left / 1_000_000L;
  }

  /**
   * v1.3.8: the connect/read timeout (ms) for one hop — the smaller of the configured value and
   * the remaining budget. Returns 0 when the budget is spent; the caller must NOT open a
   * connection with 0, because {@code HttpURLConnection} treats 0 as "infinite wait". A
   * configured value of 0 or below is treated as "no per-hop cap" and bounded by the remaining
   * budget only.
   *
   * <p>v1.3.9: only min/clamp is used (no addition), so a {@code Long.MAX_VALUE / 4} remaining
   * value simply yields {@link Integer#MAX_VALUE} instead of overflowing.
   */
  public static int hopTimeoutMs(int configuredMs, long remainingMs) {
    if (remainingMs <= 0L) return 0;
    final long cap = configuredMs <= 0 ? remainingMs : Math.min((long) configuredMs, remainingMs);
    if (cap <= 0L) return 0;
    return cap > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) cap;
  }

  /**
   * v1.3.9 (PadCTS v1.3.10 hopTimeout parity): one hop's connect/read timeout directly from the
   * deadline — {@code min(configured, ceiling(deadline - now in ms))}. Returns 0 when the budget
   * is spent (the caller must not connect); a sub-millisecond remainder is rounded up to 1 ms
   * with quotient + remainder (never {@code leftNanos + 999999}, which could overflow near
   * {@link Long#MAX_VALUE}). A configured value of 0 or below means only the budget caps the wait.
   */
  public static int hopTimeout(int configuredMs, long deadlineNanos, long nowNanos) {
    if (deadlineNanos == NO_DEADLINE) {
      return configuredMs <= 0 ? Integer.MAX_VALUE : configuredMs;
    }
    if (nowNanos >= deadlineNanos) return 0;
    long leftNanos = deadlineNanos - nowNanos;
    if (leftNanos < 0L) {
      // now < deadline, so this wrapped subtraction means a huge remaining budget.
      return configuredMs <= 0 ? Integer.MAX_VALUE : configuredMs;
    }
    final long leftMs = leftNanos / 1_000_000L + (leftNanos % 1_000_000L == 0L ? 0L : 1L);
    final long cap = configuredMs <= 0 ? leftMs : Math.min((long) configuredMs, leftMs);
    if (cap <= 0L) return 1;
    return cap > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) cap;
  }
}
