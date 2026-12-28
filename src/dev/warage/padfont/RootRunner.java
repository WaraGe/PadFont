// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Runs shell commands through {@code su} (temporary root from Shark-en + KernelSU) and captures
 * exit code, stdout and stderr with a timeout.
 */
public class RootRunner {
  private static final int MAX_CAPTURE_BYTES = 16 * 1024 * 1024;

  public static final class Result {
    public final boolean launched;
    public final String launchError;
    public final int exitCode;
    public final boolean timedOut;
    public final String stdout;
    public final String stderr;

    Result(
        boolean launched,
        String launchError,
        int exitCode,
        boolean timedOut,
        String stdout,
        String stderr) {
      this.launched = launched;
      this.launchError = launchError;
      this.exitCode = exitCode;
      this.timedOut = timedOut;
      this.stdout = stdout;
      this.stderr = stderr;
    }

    public boolean ok() {
      return launched && !timedOut && exitCode == 0;
    }

    /**
     * Short, user-presentable reason the command failed. v1.2.7 audit: su / shell stderr is
     * untrusted device output and goes through the shared {@link Diagnostics} sanitizer before it
     * reaches a callout, a toast or a stored log line (same root cause as the PadCTS v1.2.6
     * RootRunner fix — this shared helper was the remaining unsanitized entry point).
     */
    public String failureDetail() {
      if (!launched) {
        return launchError == null
            ? Lang.t("cmd_launch_failed")
            : Diagnostics.clip(launchError, 300);
      }
      if (timedOut) return Lang.t("cmd_timeout");
      String e = stderr == null ? "" : stderr.trim();
      String o = stdout == null ? "" : stdout.trim();
      String detail = Diagnostics.tail(!e.isEmpty() ? e : o, 300);
      return detail.isEmpty() ? ("exit code " + exitCode) : detail;
    }
  }

  public Result su(String script, long timeoutSec) {
    return exec(new String[] {"su", "-c", script}, timeoutSec);
  }

  public Result sh(String script, long timeoutSec) {
    return exec(new String[] {"sh", "-c", script}, timeoutSec);
  }

  private static Result exec(String[] cmd, long timeoutSec) {
    Process p;
    try {
      p = new ProcessBuilder(cmd).redirectErrorStream(false).start();
    } catch (IOException e) {
      String msg = e.getMessage() == null ? e.toString() : e.getMessage();
      return new Result(false, msg, -1, false, "", "");
    }
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    final ByteArrayOutputStream err = new ByteArrayOutputStream();
    Thread tOut = drain(p.getInputStream(), out);
    Thread tErr = drain(p.getErrorStream(), err);

    boolean finished;
    try {
      finished = p.waitFor(timeoutSec, TimeUnit.SECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      p.destroyForcibly();
      return new Result(true, null, -1, true, "", "");
    }
    boolean timedOut = !finished;
    if (timedOut) {
      p.destroyForcibly();
      try {
        p.waitFor(2, TimeUnit.SECONDS);
      } catch (InterruptedException ignored) {
        Thread.currentThread().interrupt();
      }
    }
    joinQuietly(tOut);
    joinQuietly(tErr);
    int code = timedOut ? -1 : p.exitValue();
    return new Result(
        true,
        null,
        code,
        timedOut,
        new String(out.toByteArray(), StandardCharsets.UTF_8),
        new String(err.toByteArray(), StandardCharsets.UTF_8));
  }

  private static Thread drain(final InputStream in, final ByteArrayOutputStream sink) {
    Thread t =
        new Thread(
            () -> {
              byte[] buf = new byte[8192];
              try (InputStream s = in) {
                int n;
                while ((n = s.read(buf)) != -1) {
                  synchronized (sink) {
                    if (sink.size() < MAX_CAPTURE_BYTES) {
                      sink.write(buf, 0, Math.min(n, MAX_CAPTURE_BYTES - sink.size()));
                    }
                  }
                }
              } catch (IOException ignored) {
              }
            });
    t.setDaemon(true);
    t.start();
    return t;
  }

  private static void joinQuietly(Thread t) {
    try {
      t.join(3000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  /** Single-quotes a string for POSIX sh. */
  public static String q(String s) {
    if (s == null) return "''";
    return "'" + s.replace("'", "'\"'\"'") + "'";
  }
}
