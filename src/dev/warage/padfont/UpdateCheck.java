// SPDX-License-Identifier: GPL-3.0-only
// PadFont v1.3.8 — the total time budget of one update check (16 s) and the per-hop timeout rule.
// Pure Java (no Android imports) so the desktop JVM tests pin every boundary.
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
 */
public final class UpdateCheck {
  private UpdateCheck() {}

  /**
   * v1.3.8: the hard total wall-clock cap of one check (API attempt + web fallback), 16 seconds
   * — the same value as SmoothOS v0.4.8 and PayCal v0.5.4.
   */
  public static final int TOTAL_MS = 16000;

  /**
   * v1.3.8: the monotonic deadline ({@code System.nanoTime()} scale) of a check started at
   * {@code startNanos}. The addition is clamped to {@link Long#MAX_VALUE} so it can never overflow.
   */
  public static long deadline(long startNanos) {
    final long add = TOTAL_MS * 1_000_000L;
    return startNanos > Long.MAX_VALUE - add ? Long.MAX_VALUE : startNanos + add;
  }

  /**
   * v1.3.8: milliseconds left until {@code deadlineNanos} at {@code nowNanos} — 0 when the
   * budget is spent (never negative). A {@link Long#MAX_VALUE} deadline (test seam for "no
   * time limit") and a subtraction overflow report a very large value.
   */
  public static long remainingMs(long deadlineNanos, long nowNanos) {
    if (deadlineNanos == Long.MAX_VALUE) return Long.MAX_VALUE / 4;
    if (nowNanos >= deadlineNanos) return 0L;
    final long left = deadlineNanos - nowNanos;
    if (left < 0L) return Long.MAX_VALUE / 4;
    return left / 1_000_000L;
  }

  /** v1.3.8: true when no budget is left and a check must stop before connecting again. */
  public static boolean expired(long deadlineNanos, long nowNanos) {
    return remainingMs(deadlineNanos, nowNanos) <= 0L;
  }

  /**
   * v1.3.8: the connect/read timeout (ms) for one hop — the smaller of the configured value and
   * the remaining budget. Returns 0 when the budget is spent; the caller must NOT open a
   * connection with 0, because {@code HttpURLConnection} treats 0 as "infinite wait". A
   * configured value of 0 or below is treated as "no per-hop cap" and bounded by the remaining
   * budget only.
   */
  public static int hopTimeoutMs(int configuredMs, long remainingMs) {
    if (remainingMs <= 0L) return 0;
    final long cap = configuredMs <= 0 ? remainingMs : Math.min((long) configuredMs, remainingMs);
    if (cap <= 0L) return 0;
    return cap > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) cap;
  }
}
