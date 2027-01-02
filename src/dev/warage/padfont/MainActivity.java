// SPDX-License-Identifier: GPL-3.0-only
// PadFont — UI built on the Ember-inspired design system (Views.java) with a Liquid Glass bottom
// capsule navigation bar, three tabs (Home/Apply · Settings · Guide) and in-app updates, GPL-3.0-only.
package dev.warage.padfont;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * PadFont UI: three tabs behind a floating Liquid Glass capsule navigation bar — Home (status
 * badge, font picker, scope, apply / reapply / restore), Settings (theme, Liquid Glass
 * transparency, language, app icon, in-app update) and Guide (the detailed beginner manual).
 * No Xposed, Vector, Zygisk or launcher hooks — only a bind-mount font swap through temporary
 * root (su). The only two permissions are INTERNET and REQUEST_INSTALL_PACKAGES for the in-app
 * update (GitHub Releases + SHA-256 verified install).
 */
public final class MainActivity extends Activity {
  private static final int REQ_PICK = 4101;
  private static final int MAX_PICKED_BYTES = (int) FontInspector.MAX_FONT_BYTES + 1;
  /** v1.2.9: saved display name / cache size of the last picked font for preview restore. */
  private static final String P_PICKED_NAME = "picked_name";

  private static final String P_PICKED_SIZE = "picked_size";

  // Update SharedPreferences (file "ui", alongside Lang / Theme / Icon / Glass keys).
  private static final String P_UPDATE_AUTO = "update_auto";
  /** v1.2: show the update popup on launch (default ON). */
  private static final String P_UPDATE_POPUP = "update_popup";
  private static final String P_UPDATE_LAST_MS = "update_last_ms";
  private static final String P_UPDATE_MSG = "update_msg";
  private static final String P_UPDATE_TAG = "update_tag";
  private static final String P_UPDATE_NEWER = "update_newer";
  private static final String P_UPDATE_PROMPTED = "update_prompted";
  private static final String P_UPDATE_PENDING = "update_pending_apk";
  /** v1.2.9: last checked release page URL (validated before it can be opened). */
  private static final String P_UPDATE_PAGE = "update_page";
  /** True while an update download/verify is active (v1.1.4, survives recreate). */
  private static final String P_UPDATE_ACTIVE = "update_active";
  /** v1.3.2: last check result and its reason (recorded even when the check throws unexpectedly). */
  private static final String P_UPDATE_LAST_OK = "update_last_ok";
  private static final String P_UPDATE_LAST_ERROR = "update_last_error";
  /** v1.3.2: raw release notes of the last checked release (update card collapse/expand source). */
  private static final String P_UPDATE_NOTES = "update_notes";
  /** v1.3.2: whether the update card release notes are expanded (kept across renders/recreates). */
  private static final String P_UPDATE_NOTES_OPEN = "update_notes_open";
  /** v1.3.3: whether the pending APK's full 64-hex SHA-256 is shown (card + popup share it). */
  private static final String P_UPDATE_SHA_OPEN = "update_sha_open";
  /** v1.3.5 (PadCTS v1.3.6 cross-patch): the release tag the notes toggle was opened for. */
  private static final String P_UPDATE_NOTES_VERSION = "update_notes_version";
  /** v1.3.5: the pending APK file name the SHA-256 toggle was opened for. */
  private static final String P_UPDATE_SHA_APK = "update_sha_apk";
  /** v1.3.5: last three update-check results as compact JSON (UpdateHistory). */
  private static final String P_UPDATE_HISTORY = "update_check_history";
  /**
   * v1.3.9: 전체/성공/실패 filter chip of the check history (ui prefs, cleared with the history).
   * v1.3.19 (PadCTS v1.3.20 · PadGuard v0.3.12 parity): stored under the sibling apps' shared key
   * {@code update_history_filter} (UpdateHistory.PREF_FILTER); the v1.3.9–v1.3.18 key
   * {@code update_check_history_filter} is migrated once at start-up (cleanUpdateFilterPrefs).
   */
  private static final String P_UPDATE_HISTORY_FILTER = "update_history_filter";
  /** v1.3.19: the v1.3.9–v1.3.18 check filter key — read once for migration and removed. */
  private static final String P_UPDATE_HISTORY_FILTER_LEGACY = "update_check_history_filter";
  /**
   * v1.3.9: whether the check-history list is expanded past its fold (popup since v1.3.9, update
   * card since v1.3.21 — 6+ shown rows fold to the newest 5 behind [자세히 보기]); ui prefs.
   */
  private static final String P_UPDATE_HISTORY_OPEN = "update_history_open";
  /** v1.3.11: the last download outcome (time, result code, file, cleaned reason) for diagnostics. */
  private static final String P_UPDATE_LAST_DL_AT = "update_last_download_at";
  private static final String P_UPDATE_LAST_DL_RESULT = "update_last_download_result";
  private static final String P_UPDATE_LAST_DL_FILE = "update_last_download_file";
  private static final String P_UPDATE_LAST_DL_DETAIL = "update_last_download_detail";
  /** v1.3.12: the recent three download outcomes (DownloadHistory JSON, newest first). */
  private static final String P_UPDATE_DOWNLOAD_HISTORY = "update_download_history";
  /**
   * v1.3.16 (PadGuard v0.3.9 · PadCTS v1.3.18 parity): ui pref holding whether the compressed
   * record area (check + download history, both 3+ records) is expanded.
   */
  private static final String P_UPDATE_RECORDS_OPEN = "update_records_open";
  /**
   * v1.3.16: 전체/성공/실패 filter chip of the download history (ui prefs, cleared with the history).
   * v1.3.21 (PadCTS v1.3.23 · PayCal v0.6.8 parity): the same key as DownloadHistory.PREF_FILTER;
   * cleanUpdateFilterPrefs hygiene-checks it at start-up like the check filter.
   */
  private static final String P_UPDATE_DL_FILTER = "update_download_history_filter";
  /**
   * v1.3.20 (PadCTS v1.3.22 parity): ui pref holding whether the downloaded block's ten-record
   * list is expanded past its first five rows ([자세히 보기]/[접기]); dropped when the block can
   * no longer fold or the history is cleared.
   */
  private static final String P_UPDATE_DL_HISTORY_OPEN = "update_dl_history_open";
  /**
   * v1.3.21 (SmoothOS v0.6.2 · PayCal v0.6.8 · PadRemote v0.1.40 parity): [기록 요약] filter
   * shortcut buttons are capped at two, and the summary dialog keeps its whole button column at
   * six or fewer so the 85 % dialog budget still holds on a short screen / large font.
   */
  private static final int SUMMARY_MAX_FILTER_SHORTCUTS = 2;
  private static final int SUMMARY_MAX_BUTTONS = 6;
  /** v1.3.9: the thread running the in-flight update download; [다운로드 취소] interrupts it. */
  private static volatile Thread UPDATE_DOWNLOAD_THREAD;
  /**
   * v1.3.11 audit: set by cancelUpdateDownload() before the worker starts so an early cancel is
   * never lost (the worker checks it before its first hop and interrupts itself).
   */
  private static volatile boolean updateDownloadCancelRequested;
  /**
   * v1.3.11 audit: true from [다운로드 취소] until the download result is delivered. The progress
   * line shows the "취소하는 중…" sentence instead of the last percentage, even after a re-render.
   */
  private static volatile boolean updateDownloadCanceling;
  /**
   * v1.3.14 audit (PadCTS v1.3.16 · SmoothOS v0.5.5 parity): serialises [다운로드 취소] against
   * the start of a new download and the worker's completion, so a cancel that loses the race to
   * a finished download never leaves updateDownloadCanceling stuck true, and a cancel landing
   * right after a new download began can never be wiped by the new download's flag reset.
   */
  private static final Object UPDATE_CANCEL_LOCK = new Object();
  /**
   * v1.3.14 audit (PadCTS v1.3.16 · NextStop v0.1.34 parity): guards the download-history pref
   * read-modify-write (worker append vs. main-thread [기록 비우기]) so a clear can never be
   * undone by a concurrent append or lose a record.
   */
  private static final Object UPDATE_DOWNLOAD_HISTORY_LOCK = new Object();
  /**
   * v1.3.19 audit (PadGuard v0.3.12 · PayCal v0.6.5 parity): the check history pref is also a
   * read-modify-write — the check worker appends its outcome on its own thread while the main
   * thread can clear the history ([기록 비우기] on the card, the popup or the [기록 요약]
   * shortcut). Both sides hold this lock so a clear can never be undone by a concurrent append
   * that read the older list before it.
   */
  private static final Object CHECK_HISTORY_LOCK = new Object();
  /**
   * v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): the raw check-history JSON and record count
   * kept in memory by the last [기록 비우기], restored exactly once by the [되돌리기] dialog.
   * Written and consumed under {@link #CHECK_HISTORY_LOCK}.
   */
  private static String clearedCheckSnapshot = "";
  private static int clearedCheckCount = 0;
  /**
   * v1.3.20: the same one-shot snapshot for the cleared download history (structured JSON, also
   * built from the v1.3.11 single last-download keys when only those existed), under {@link
   * #UPDATE_DOWNLOAD_HISTORY_LOCK}.
   */
  private static String clearedDownloadSnapshot = "";
  private static int clearedDownloadCount = 0;
  /**
   * v1.3.22 (PadGuard v0.3.14 · PadCTS v1.3.24 · PayCal v0.6.9 parity): which one-shot [되돌리기]
   * confirmation is on screen — "check", "download" or "" — saved with the instance state so a
   * recreated screen (theme / language recreate(), system recreation) shows the same confirmation
   * again while the stash still applies. Any dismissal clears it through {@link #dialogDismissHook}.
   */
  private String undoDialogKind = "";
  /** v1.3.22: one-shot hook run when the dialog being shown now closes for any reason. */
  private Runnable dialogDismissHook;
  /**
   * v1.3.11: immutable download-progress snapshot (the worker replaces it, the UI reads it). One
   * volatile reference means the screen never sees a mixed state like retry=1 with the previous
   * try's byte count — retry, bytes and total always change together (PadCTS v1.3.13 parity).
   */
  private static final class DownloadProgress {
    final long done;
    final long total;
    final int retry;
    final int retryMax;

    DownloadProgress(long done, long total, int retry, int retryMax) {
      this.done = done;
      this.total = total;
      this.retry = retry;
      this.retryMax = retryMax;
    }
  }

  private static volatile DownloadProgress downloadProgress =
      new DownloadProgress(0L, -1L, 0, 0);
  /**
   * v1.3.16 (PayCal v0.6.2 · PadCTS v1.3.18 parity): monotonic start of the current transfer for
   * the remaining-time estimate. Reset when a download starts and whenever progress restarts from
   * 0 (retry), so the retry pause is never counted as transfer time.
   */
  private static volatile long downloadStartedNanos = 0L;
  /**
   * v1.3.16 audit (PadCTS v1.3.18 parity): serialises starting a download (UPDATE_DOWNLOAD.begin)
   * against [파일 지우기], so deleting the waiting file can never race a new download's first step.
   */
  private static final Object UPDATE_DOWNLOAD_LOCK = new Object();
  /**
   * v1.3.16 (PayCal v0.6.3 · SmoothOS v0.5.7 parity): SHA-256 digest cache of the waiting APK —
   * re-rendering the card or returning from the install-permission screen does not hash the whole
   * file again while path · size · modified time stay the same.
   */
  private static final AppUpdater.DigestCache pendingDigestCache = new AppUpdater.DigestCache();
  /**
   * v1.3.17 (PadCTS v1.3.19 · PayCal v0.6.3 parity): signing-key fingerprint + signer match
   * state cache of the waiting APK — a redraw, the install-permission return or the success
   * detail reuses the remembered values while path · size · modified time stay the same instead
   * of reading the archive through PackageManager again.
   */
  private static final AppUpdater.SignerCache pendingSignerCache = new AppUpdater.SignerCache();
  /**
   * v1.3.18 (v1.3.17 SignerCache parity): manifest metadata cache of the waiting APK (version name ·
   * version code · minSdk · size) keyed by path · size · modified time — a redraw reuses the
   * remembered metadata instead of parsing the archive through PackageManager again.
   */
  private static final AppUpdater.PendingMetaCache pendingMetaCache =
      new AppUpdater.PendingMetaCache();
  /**
   * v1.3.19: install-compatibility fields (package name · signing history · version code) of the
   * waiting APK, filled by the same single archive read that fills the signer and metadata caches
   * — the pre-install check (installCompatibility) reuses it instead of calling
   * getPackageArchiveInfo a second time.
   */
  private static final AppUpdater.InstallArchiveCache pendingInstallCache =
      new AppUpdater.InstallArchiveCache();
  /**
   * v1.3.18 (PadGuard v0.3.11 parity): recent 4-second window of (elapsed ms, bytes) progress
   * samples feeding the remaining-time estimate — a stalled or bursty second no longer distorts
   * every later estimate the way the since-start average did.
   */
  private static final UpdateProgress.EtaWindow UPDATE_ETA_WINDOW = new UpdateProgress.EtaWindow();
  private static final long UPDATE_INTERVAL_MS = 24L * 60L * 60L * 1000L;

  private final RootRunner root = new RootRunner();
  private final FontRepository repo = new FontRepository(root);
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private final Handler main = new Handler(Looper.getMainLooper());

  /**
   * v1.1.7: the update download+verify task runs on a process-wide worker, not on this instance,
   * and its completion callback can be adopted by a screen recreated mid-download (system
   * dark-mode flip in Auto theme, low-memory recreation, "don't keep activities"). Before, the
   * per-instance check worker was shut down in onDestroy() and postUi() dropped the verified
   * APK result with the destroyed activity, so the recreated screen showed neither the finished
   * download nor the installer (PadCTS's UpdateCenter.adoptDownload parity).
   */
  private static final SingleFlight<UpdateDelivery> UPDATE_DOWNLOAD = new SingleFlight<>();
  private static final ExecutorService UPDATE_DOWNLOAD_WORKER = Executors.newSingleThreadExecutor();
  private static final Handler UPDATE_MAIN = new Handler(Looper.getMainLooper());

  /**
   * v1.1.8: the release check (manual [check now], check-then-install and the daily auto check)
   * runs on a process-wide worker too, and its result is handed over through SingleFlight. Before,
   * it ran on the per-instance updateWorker and posted to this activity: a recreation during the
   * check (theme/language switch, system dark-mode flip in Auto theme) shut the worker down and
   * dropped the result, leaving the recreated screen with no busy line, no dialog and no
   * "up to date"/error message (PadCTS UpdateCenter.adoptCheck parity).
   */
  private static final SingleFlight<CheckDelivery> UPDATE_CHECK = new SingleFlight<>();
  private static final ExecutorService UPDATE_CHECK_WORKER = Executors.newSingleThreadExecutor();
  private static final Handler UPDATE_CHECK_MAIN = new Handler(Looper.getMainLooper());
  /** What the running check should do with its result; kept for a recreated screen adopting it. */
  private static volatile boolean checkManual;

  private static volatile boolean checkInstallAfter;

  /** Result channel of the in-flight release check; every call lands on the main thread. */
  private interface CheckDelivery {
    void onChecked(AppUpdater.Result res, String current);
  }

  /** Result channel of the in-flight update download; every call lands on the main thread. */
  private interface UpdateDelivery {
    /** v1.3.9: the download failed a try and will retry — retry 1..totalRetries ("다시 시도 1/2"). */
    void onRetry(int retry, int totalRetries);

    /**
     * v1.3.11: called on the main thread with throttled download progress — bytes written so far
     * and the Content-Length total (-1 when the response declared none).
     */
    void onDownloadProgress(long bytesRead, long totalBytes);

    /** The download finished and SHA-256 verification is starting (progress line). */
    void onVerifying();

    /** {@code ok} true: {@code apk} is the verified file in cache/updates. */
    void onDownloaded(boolean ok, File apk, String message, boolean toast);
  }

  private FrameLayout frame;
  private ScrollView scroll;
  /**
   * Scroll offset to carry into the next laid-out ScrollView (recreate(), and renders that run
   * before the rebuilt ScrollView has been measured). Kept until a live ScrollView replaces it:
   * onCreate() renders, then refreshStatus() renders again before that first ScrollView is ever
   * attached, so reading scroll.getScrollY() (always 0 before layout) would drop the offset.
   */
  private int pendingScrollY;
  /** v1.2.8: section anchor to restore after the next layout (rotation, re-check, re-render). */
  private ScrollAnchor.Anchor pendingAnchor;

  // ---- UI state ----
  private FontRepository.Status status;
  private boolean statusLoading;
  private String statusReadError;
  private boolean busy;
  private boolean firstResume = true;
  private String busyText = "";
  private String notice;
  private String problem;
  /** Readiness item whose focused re-check is running right now (null when idle). */
  private String checkingItem;
  /** Readiness item whose last check result callout is displayed (null = default callout). */
  private String checkedItem;
  /** Currently selected launcher icon variant id (see IconChoice). */
  private String iconId = IconChoice.DEFAULT_ID;
  /** Last icon-switch failure shown inside the ICON card (null when none). */
  private String iconError;

  // ---- Bottom navigation (v1.2.6 native liquid glass capsule bar) ----
  private String tab = Tabs.DEFAULT_ID;
  private LiquidGlassTabBar navBar;

  // ---- In-app update ----
  private boolean autoUpdate = true;
  private boolean launchPopup = true;
  private boolean updateChecking;
  private boolean updateDownloading;
  private String updateMessage = "";
  /**
   * v1.3.11: the UPDATE card's status line view while it is drawn — throttled download progress
   * and retry updates change its text in place instead of rebuilding the whole page. Cleared on
   * every render.
   */
  private TextView updateStateView;
  /**
   * v1.3.12: the solid horizontal progress bar under the UPDATE card's progress row. Determinate
   * 0..100 from UpdateProgress.percent, indeterminate while the total is unknown, GONE on cancel /
   * completion / failure. Cleared on every render like {@link #updateStateView}.
   */
  private ProgressBar updateProgressBar;
  /**
   * v1.3.13 (PadCTS v1.3.15 parity): last TalkBack announcement bucket of the streaming progress
   * row (10% steps with a known total, 1 MB steps without one). The polite live region's
   * contentDescription is updated only when the bucket changes (or when a retry / verify /
   * canceling notice resets it to -1), so TalkBack reads at most ~11 times per download instead
   * of every 64 KB step. Cleared on every render.
   */
  private int updateAnnounceBucket = -1;
  private long lastUpdateCheckMs;
  private String lastUpdateTag = "";
  private boolean lastUpdateHadNewer;
  private String promptedVersion = "";
  /** v1.2.9: html_url of the last checked release (shown as the verified release-page link). */
  private String lastUpdatePageUrl = "";
  /** v1.2.9: SHA-256 of the APK waiting for the install permission (short form in the card). */
  private String pendingApkSha = "";
  /** v1.3.2: short signing-key fingerprint (first 8…last 6 hex) of the installed app. */
  private String installedSignerFp = "";
  /** v1.3.2: short signing-key fingerprint (first 8…last 6 hex) of the pending APK. */
  private String pendingApkSignerFp = "";
  /** v1.3.3: manifest metadata of the pending APK, read off the UI thread (null when none). */
  private AppUpdater.PendingMeta pendingApkMeta;
  /**
   * v1.3.3 (SmoothOS v0.4.3 cross-patch): the installed app's signer cannot change while this
   * process lives (reinstalling kills the process), so a successful non-empty fingerprint is
   * cached for the process lifetime instead of re-querying PackageManager on every call.
   * Failures and empty reads are NOT cached, so a transient failure is retried next time.
   */
  private static volatile String installedSignerFpCache = "";
  /**
   * v1.3.17: normalized signing-certificate fingerprints of the installed app, cached for the
   * process lifetime — signerStateFor() no longer asks PackageManager for the installed package
   * on every pending-APK verification. Only a successful non-empty read is cached.
   */
  private static volatile String installedSignerFingerprintsCache = "";
  /**
   * v1.3.23 (PadCTS v1.3.25 · NextStop v0.1.42 audit parity): the installed app's versionCode,
   * read once per process — the waiting-APK pre-install notice asks for it on every card render.
   * A failed read (0) is never cached.
   */
  private static volatile long installedVersionCodeCache = 0L;
  /**
   * v1.3.24 (SmoothOS v0.6.5 parity — installed-state cache lifecycle): stamp of the installed
   * package state the in-memory caches were filled from (versionCode · lastUpdateTime, see
   * {@link InstallCheck#installedStamp}) — empty until the first resume read. When the stamp
   * changes, {@link #noteInstalledState(long, long)} drops every installed-state and waiting-APK
   * cache so a post-update process never judges a new install with old signer/versionCode values.
   */
  private static volatile String installedStateStamp = "";
  /** Serialises the installed-state stamp check and the cache drops. */
  private static final Object INSTALLED_STATE_LOCK = new Object();
  /** v1.2.9: signer comparison state of the pending APK (AppUpdater.SIGNER_*). */
  private int pendingApkSigner = AppUpdater.SIGNER_UNKNOWN;
  /** v1.3.2: last check result flag/reason + release notes body + expanded state for the card. */
  private boolean lastUpdateOk;
  private String lastUpdateError = "";
  private String latestNotesBody = "";
  private boolean notesExpanded;
  /** Release fetched by the last update check (v1.1.1: remembered so the install button works). */
  private AppUpdater.Release pendingRelease;
  /** APK waiting for the user to grant "Install unknown apps" in system settings. */
  private File pendingInstall;
  /** Resolved dark/light of the last render (auto theme detects a system night-mode flip). */
  private boolean lastRenderedDark = true;
  /**
   * v1.2.4: a system light/dark flip arrived in auto theme while a root action (apply / restore /
   * reapply / soft reboot) or a readiness-row re-check was running. The recreate is deferred to
   * the next render() once that work has finished.
   */
  private boolean pendingThemeRecreate;

  // ---- Picked font ----
  private File pickedFile;
  private String pickedName;
  private FontInspector.Info pickedInfo;
  /** v1.2.5: cmap coverage of pickedFile for the compare preview (null until read). */
  private FontInspector.Coverage pickedCoverage;
  private String pickedError;
  private String scope = FontInspector.SCOPE_ALL;
  /**
   * v1.2.5 (issue #1): the user's one-line sentence for the compare preview. Kept only in memory
   * for this screen — never in SharedPreferences, files or onSaveInstanceState.
   */
  private String compareSentence = "";

  // ---- v1.3.1 numeric field drafts (in-progress text kept across rebuild / recreate) ----
  /** Draft of the dock transparency % field (null = no draft; the field shows the saved value). */
  private GlassLevel.Draft glassDraftDock;
  /** Draft of the card transparency % field. */
  private GlassLevel.Draft glassDraftCard;
  /** Draft of the preview font size sp field (12–40 sp). */
  private PreviewSize.Draft previewDraft;
  /** v2.0.2: draft of the compact dock width dp field (blank / rejected entries only). */
  private String dockWidthDraft;
  /**
   * v1.3.1: true while render()/renderPageContent() rebuilds the page. Text fields lose focus
   * when their view is detached during a rebuild — that is not a user commit, so the focus-loss
   * handler must not reset a blank/invalid draft or show a toast when this is set.
   */
  private boolean rebuildingPage;

  private String fontShAsset;

  // ---------------------------------------------------------------- lifecycle

  @Override
  protected void attachBaseContext(Context base) {
    super.attachBaseContext(base);
    // Explicit dark/light overrides the night resources; auto mode keeps the system uiMode so the
    // whole screen (colors, Liquid Glass, dock, status bar) follows the device setting.
    if (!ThemePreference.followsSystem(base)) {
      applyOverrideConfiguration(ThemePreference.override(base));
    }
  }

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    applyLanguage();
    // v1.2.1: split the v1.2 single glass slider into dock_glass_pct + card_glass_pct once.
    GlassLevel.migrate(langStore());
    fontShAsset = readAsset("padfont/font.sh");
    iconId = enabledIconFromPackage();
    loadUpdateState();
    // v1.3.7: drop accordion state left over from removed sections (open.*/help.* whitelist).
    cleanOrphanAccordionPrefs();
    // v1.3.19: start-up hygiene + one-time migration of the remembered check filter.
    // v1.3.21 (PadCTS v1.3.23 · PayCal v0.6.8 parity): the download filter is cleaned in the same
    // pass (padded values trimmed once, damaged / non-String / unknown removed).
    cleanUpdateFilterPrefs(getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE));
    refreshPendingSummary();
    installedSignerFp = installedSignerFingerprint();
    adoptUpdateDownload();
    adoptUpdateCheck();
    if (Build.VERSION.SDK_INT >= 30) {
      getWindow().setDecorFitsSystemWindows(false);
    }
    frame = new FrameLayout(this);
    frame.setBackgroundColor(ink(R.color.op_background));
    if (Build.VERSION.SDK_INT >= 30) {
      frame.setOnApplyWindowInsetsListener(
          (v, insets) -> {
            android.graphics.Insets b =
                insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(b.left, b.top, b.right, b.bottom);
            return insets;
          });
    }
    setContentView(frame);

    if (state != null) restoreState(state);
    restorePickedCache();
    render();
    refreshStatus();
    // v1.3.22 (PadGuard v0.3.14 · PadCTS v1.3.24 parity): a recreated screen shows the one-shot
    // [되돌리기] confirmation again while its stash still applies (no new record filled the
    // history in between).
    restoreUndoDialogAfterRecreate();
    maybeAutoCheckUpdate();
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putString("scope", scope);
    out.putString("pickedName", pickedName);
    out.putString("pickedPath", pickedFile == null ? null : pickedFile.getAbsolutePath());
    if (pickedInfo != null) {
      out.putString("infoFormat", pickedInfo.format);
      out.putString("infoFamily", pickedInfo.familyName);
      out.putBoolean("infoWght", pickedInfo.hasWghtAxis);
      out.putBoolean("infoItal", pickedInfo.hasItalAxis);
      out.putBoolean("infoKorean", pickedInfo.hasKorean);
      out.putBoolean("infoLatin", pickedInfo.hasLatin);
      out.putLong("infoSize", pickedInfo.sizeBytes);
    }
    out.putString("notice", notice);
    out.putString("problem", problem);
    out.putString("pickedError", pickedError);
    out.putString("checkedItem", checkedItem);
    out.putString("iconError", iconError);
    out.putString("tab", tab);
    // v1.3.22 (PadGuard v0.3.14 parity): remember which [되돌리기] confirmation is showing.
    out.putString("undoDialog", undoDialogKind);
    // v1.3.1: in-progress numeric field text (blank / rejected entries) survives recreation.
    out.putString("draft.glass_dock", glassDraftDock == null ? null : glassDraftDock.text);
    out.putString("draft.glass_card", glassDraftCard == null ? null : glassDraftCard.text);
    out.putString("draft.preview_sp", previewDraft == null ? null : previewDraft.text);
    // v2.0.2: compact dock width dp field draft.
    out.putString("draft.dock_width", dockWidthDraft);
    out.putInt("scrollY", currentScrollY());
    // v1.2.8: remember the top visible section (child index + offset) so rotation/recreation
    // keeps the same section on top even when line wrapping or row heights change.
    ScrollAnchor.Anchor anchorNow = liveAnchor();
    if (anchorNow == null) anchorNow = pendingAnchor;
    if (anchorNow != null) {
      out.putInt("anchorIndex", anchorNow.index);
      out.putInt("anchorOffset", anchorNow.offset);
    }
  }

  private void restoreState(Bundle state) {
    String sc = state.getString("scope");
    if (FontInspector.validScope(sc)) scope = sc;
    pickedName = state.getString("pickedName");
    pickedError = state.getString("pickedError");
    iconError = state.getString("iconError");
    tab = Tabs.normalize(state.getString("tab"));
    // v1.3.22 (PadGuard v0.3.14 parity): remember which [되돌리기] confirmation was showing so
    // the recreated screen can show it again (only "check" / "download" are accepted).
    String undoKind = state.getString("undoDialog", "");
    undoDialogKind = "check".equals(undoKind) || "download".equals(undoKind) ? undoKind : "";
    pendingScrollY = state.getInt("scrollY", 0);
    if (state.containsKey("anchorIndex")) {
      pendingAnchor =
          new ScrollAnchor.Anchor(
              state.getInt("anchorIndex", 0), state.getInt("anchorOffset", 0));
    }
    notice = state.getString("notice");
    problem = state.getString("problem");
    restoreDraft("glass_dock", state.getString("draft.glass_dock"));
    restoreDraft("glass_card", state.getString("draft.glass_card"));
    restoreDraft("preview_sp", state.getString("draft.preview_sp"));
    restoreDraft("dock_width", state.getString("draft.dock_width"));
    String ci = state.getString("checkedItem");
    if (Readiness.validItem(ci)) checkedItem = ci;
    String path = state.getString("pickedPath");
    if (path != null) {
      File f = new File(path);
      if (f.isFile()) {
        pickedFile = f;
        String fmt = state.getString("infoFormat");
        if (fmt != null) {
          // Restore the already-inspected metadata immediately (no flicker after a theme toggle /
          // recreation while the worker inspects the cached file again).
          pickedInfo =
              new FontInspector.Info(
                  fmt,
                  state.getString("infoFamily", ""),
                  state.getBoolean("infoWght", false),
                  state.getBoolean("infoItal", false),
                  state.getBoolean("infoKorean", false),
                  state.getBoolean("infoLatin", false),
                  state.getLong("infoSize", f.length()));
          restoreCoverage(f);
        } else {
          worker.submit(
              () -> {
                final FontInspector.Info info;
                final FontInspector.Coverage cov;
                final String err;
                try {
                  info = FontInspector.inspect(f);
                  cov = coverageQuiet(f);
                  err = null;
                } catch (Exception e) {
                  postUi(
                      () -> {
                        pickedFile = null;
                        pickedCoverage = null;
                        pickedError = e.getMessage() == null ? e.toString() : e.getMessage();
                        render();
                      });
                  return;
                }
                postUi(
                    () -> {
                      pickedInfo = info;
                      pickedCoverage = cov;
                      pickedError = err;
                      render();
                    });
              });
        }
      }
    }
  }

  /**
   * Posts a UI update onto the main thread, dropping it when the activity is already finishing or
   * destroyed (e.g. the user left while a su command was still running). Without this guard the
   * completion dialog could be shown on a dead activity window (BadTokenException).
   */
  private void postUi(Runnable r) {
    main.post(
        () -> {
          if (isDestroyed() || isFinishing()) return;
          r.run();
        });
  }

  @Override
  protected void onResume() {
    super.onResume();
    boolean first = firstResume;
    firstResume = false;
    // v1.3.24 (SmoothOS v0.6.5 parity — installed-state cache lifecycle): one PackageManager read
    // per resume — when the installed package changed (lastUpdateTime · versionCode), the
    // installed-state caches and waiting-APK caches are dropped and the waiting summary is rebuilt
    // before anything below judges install compatibility.
    if (refreshInstalledState()) refreshPendingSummary();
    // Returning from the "Install unknown apps" settings screen: continue the pending install.
    // Checked before the first-resume guard too, because the pending APK is restored from
    // SharedPreferences in onCreate (it survives the activity being recreated in settings).
    if (pendingInstall != null
        && Build.VERSION.SDK_INT >= 26
        && getPackageManager().canRequestPackageInstalls()) {
      File apk = pendingInstall;
      pendingInstall = null;
      savePendingInstall(null);
      refreshPendingSummary();
      if (isPendingRegularFile(apk)) {
        beginInstall(apk);
      } else {
        updateMessage = Lang.t("update_cache_missing");
        saveUpdateState();
        if (Tabs.SETTINGS.equals(tab)) render();
      }
    }
    reconcileUpdateState();
    if (first) return;
    // GUIDE step 1 sends the user to Shark-en / KernelSU and back: without a re-read on return
    // the status card and buttons stay on the old "권한 필요" state until the refresh icon is
    // tapped. Runs after a cancelled picker too; a picked file already set busy in
    // onActivityResult, so this does not race the copy/inspect task.
    if (!busy && !statusLoading && checkingItem == null) refreshStatusQuiet();
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();
    worker.shutdown();
    // The update check and download flights live in UPDATE_CHECK / UPDATE_DOWNLOAD and their
    // process-wide workers so a recreated screen can adopt them (v1.1.7, v1.1.8).
  }

  /**
   * Leaving while a root action (apply / restore / reapply) is still running would destroy this
   * activity while its worker keeps the su script going; reopening PadFont could then start a
   * second apply over the same staging files under /data/adb/padfont. Keep the screen and let the
   * user go back to the home screen (Home keeps the activity alive) until the action finishes.
   */
  @Override
  public void onBackPressed() {
    if (busy) {
      Toast.makeText(this, Lang.t("busy_back_toast"), Toast.LENGTH_SHORT).show();
      return;
    }
    super.onBackPressed();
  }

  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    // Auto theme: when the device switches between light and dark, recreate once so colors,
    // Liquid Glass, the dock, the status-bar icon tint and the dialog theme all re-resolve from
    // the new night resources in one go.
    if (ThemePreference.followsSystem(this)) {
      boolean darkNow =
          ThemeMode.isDark(ThemeMode.AUTO, newConfig.uiMode & ThemeMode.NIGHT_MASK);
      if (darkNow != lastRenderedDark) {
        // v1.2.4: never recreate() mid-action. The recreated screen would start with busy=false
        // and enabled Apply / Restore buttons while the old instance's su script is still running
        // (a second apply could overlap the first on the same stage/ files and mounts.list.new),
        // and the finished action's notice / soft-reboot prompt would be posted to the destroyed
        // instance and dropped. Defer the recreate to render() once the work is done — the same
        // guard the theme / language / icon buttons already get from working().
        if (busy || checkingItem != null) {
          pendingThemeRecreate = true;
        } else {
          recreate();
        }
        return;
      }
      // The device flipped back before a deferred recreate ran: nothing left to apply.
      pendingThemeRecreate = false;
    }
    // In auto mode the UI follows a device locale change; a manual pick stays put.
    applyLanguage();
    render();
  }

  /**
   * v1.2.4: runs a deferred auto-theme recreate now that no root action / row re-check is in
   * flight. Returns true when recreate() was requested (the caller stops touching this instance's
   * views and skips dialogs; notice / problem / picked font are restored from the saved state).
   */
  private boolean applyDeferredThemeRecreate() {
    if (!pendingThemeRecreate || busy || checkingItem != null) return false;
    pendingThemeRecreate = false;
    recreate();
    return true;
  }

  // ---------------------------------------------------------------- language

  private Lang.Store langStore() {
    final SharedPreferences prefs = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    return new Lang.Store() {
      @Override
      public String read(String key, String fallback) {
        // v1.3.5/v1.3.7: type-safe pref read — a damaged/wrong-typed value returns the fallback,
        // and a guarded snapshot keeps a broken prefs file from throwing here.
        Object v = snapshotPrefs(prefs).get(key);
        return v instanceof String ? (String) v : fallback;
      }

      @Override
      public void write(String key, String value) {
        prefs.edit().putString(key, value).apply();
      }
    };
  }

  /** Device locale as a BCP-47 tag (e.g. "ko-KR"); unsupported locales fall back to English. */
  private String deviceLocaleTag() {
    try {
      Locale l = getResources().getConfiguration().getLocales().get(0);
      if (l != null) return l.toLanguageTag();
    } catch (RuntimeException ignored) {
    }
    Locale def = Locale.getDefault();
    return def == null ? "" : def.toLanguageTag();
  }

  /**
   * Applies the stored manual language, or the device locale while the stored value is "system"
   * (auto). Unsupported device locales always fall back to English inside {@link Lang}.
   */
  private void applyLanguage() {
    Lang.setActive(Lang.resolveFrom(langStore(), deviceLocaleTag()));
  }

  /** Saves the picker value and recreates the screen so every string switches immediately. */
  private void chooseLanguage(String value) {
    if (working()) return;
    Lang.Store store = langStore();
    if (Lang.selectedValue(store).equals(value)) return;
    Lang.saveSelection(store, value);
    applyLanguage();
    recreate();
  }

  // ---------------------------------------------------------------- rendering

  private int ink(int res) {
    return getColor(res);
  }

  private void styleSystemBars() {
    // v2.0.2 (GuardWire v0.0.2 crash #18129 guard): the window insets controller must only be
    // read after setContentView() and on the window's DecorView — never before the content
    // view exists (DecorView.getWindowInsetsController() on a null object reference). render()
    // runs after setContentView(frame); when the decor is not attached yet the call is posted to
    // it, and every step is null-checked + try/catch guarded so a window quirk never crashes.
    try {
      Window w = getWindow();
      if (w == null) return;
      View decor = w.getDecorView();
      if (decor == null) return;
      if (!decor.isAttachedToWindow()) {
        decor.post(this::applySystemBarsNow);
        return;
      }
      applySystemBarsNow();
    } catch (RuntimeException ignored) {
      // Status-bar icon tint is cosmetic — a detached window/decor must never crash the app.
    }
  }

  /** Applies the light/dark status + navigation bar icon tint (see {@link #styleSystemBars}). */
  private void applySystemBarsNow() {
    try {
      boolean dark = ThemePreference.dark(this);
      Window w = getWindow();
      if (w == null) return;
      if (Build.VERSION.SDK_INT >= 30) {
        WindowInsetsController c = w.getInsetsController();
        if (c != null) {
          int mask =
              WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                  | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
          c.setSystemBarsAppearance(dark ? 0 : mask, mask);
        }
      } else {
        View d = w.getDecorView();
        if (d == null) return;
        w.setStatusBarColor(ink(R.color.op_background));
        w.setNavigationBarColor(ink(R.color.op_background));
        int flags =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        int cur = d.getSystemUiVisibility();
        d.setSystemUiVisibility(dark ? (cur & ~flags) : (cur | flags));
      }
    } catch (RuntimeException ignored) {
      // Status-bar icon tint is cosmetic — never crash on a vendor window quirk.
    }
  }

  /** Live ScrollView offset once it is laid out, otherwise the offset still waiting to be applied. */
  private int currentScrollY() {
    if (scroll != null && scroll.getHeight() > 0) return scroll.getScrollY();
    return pendingScrollY;
  }

  /**
   * v1.2.8: anchor of the top visible section in the currently laid-out page (null before the
   * first layout). Used instead of a raw pixel offset so a re-render keeps the same section in
   * view when the page width or a row's height changes.
   */
  private ScrollAnchor.Anchor liveAnchor() {
    if (scroll == null || scroll.getHeight() <= 0 || scroll.getChildCount() == 0) return null;
    View child = scroll.getChildAt(0);
    if (!(child instanceof ViewGroup)) return null;
    ViewGroup page = (ViewGroup) child;
    int n = page.getChildCount();
    if (n == 0) return null;
    int[] tops = new int[n];
    int[] bottoms = new int[n];
    for (int i = 0; i < n; i++) {
      View v = page.getChildAt(i);
      tops[i] = v.getTop();
      bottoms[i] = v.getBottom();
    }
    return ScrollAnchor.capture(tops, bottoms, scroll.getScrollY());
  }

  private void render() {
    if (applyDeferredThemeRecreate()) return;
    int oldY = currentScrollY();
    ScrollAnchor.Anchor oldAnchor = liveAnchor();
    if (oldAnchor == null) oldAnchor = pendingAnchor;
    pendingAnchor = oldAnchor;
    pendingScrollY = oldY;
    lastRenderedDark = ThemePreference.dark(this);
    styleSystemBars();
    frame.setBackgroundColor(ink(R.color.op_background));
    // v1.3.1: detaching the old page clears focus of the numeric fields — a rebuild, not a user
    // commit, so the focus-loss handler must leave drafts alone.
    rebuildingPage = true;
    frame.removeAllViews();
    updateStateView = null;
    updateProgressBar = null;
    updateAnnounceBucket = -1;

    // v1.2.2: flat neutral backdrop behind the transparent cards and dock (clean off-white in
    // light mode, deep neutral dark in dark mode). No gradient and no coloured orbs.
    frame.addView(
        new AmbientBackground(this, lastRenderedDark), new FrameLayout.LayoutParams(-1, -1));

    LinearLayout shell = new LinearLayout(this);
    shell.setOrientation(LinearLayout.VERTICAL);
    // v1.2.9 (PadCTS v1.2.8 parity): the top bar is width-capped at the same 960 dp and centred
    // like the page, so on wide/landscape tablets its logo sits on the page's left start line
    // instead of staying at the far left edge of the screen.
    LinearLayout top = (LinearLayout) topBar();
    LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(-1, -2);
    topLp.gravity = Gravity.CENTER_HORIZONTAL;
    shell.addView(top, topLp);

    LinearLayout page = Views.page(this, UiSpec.PAGE_BOTTOM_PADDING);
    buildPage(page);

    scroll = (ScrollView) Views.scroll(page);
    // Transparent so the flat backdrop shows through the cards; the dock sits on top of it.
    scroll.setBackgroundColor(0x00000000);
    shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
    frame.addView(shell, new FrameLayout.LayoutParams(-1, -1));

    // Floating Liquid Glass capsule navigation bar over the bottom of the page (v1.2.6:
    // native drag-to-select bar, backdrop blur inset = the bar's 4 dp concentric padding).
    frame.addView(GlassDock.wrap(scroll, buildNavBar(), UiSpec.BAR_PADDING), navLayoutParams());
    rebuildingPage = false;
    final ScrollView target = scroll;
    final ScrollAnchor.Anchor anchor = oldAnchor;
    if (anchor != null || oldY > 0) {
      // ScrollView.scrollTo() clamps to the laid-out height of the view and its child. When this
      // render() runs on an already attached screen (status refresh, quiet refresh, per-item
      // re-check), View.post() executes before the next traversal's measure/layout pass: the
      // rebuilt ScrollView is still 0px tall, so scrollTo() is clamped to 0 and the page jumps to
      // the top. Apply the offset once, right after the new ScrollView's first layout instead —
      // the listener also covers the onCreate()/recreate() path, where it fires at that first
      // traversal after layout.
      // v1.2.8: prefer the section anchor (child index + offset) over the raw pixel offset so a
      // rotation (different line wrapping) or a re-checked row whose height changed keeps the
      // same section at the top; fall back to oldY when there is no anchor.
      target.addOnLayoutChangeListener(
          new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(
                View v,
                int left,
                int top,
                int right,
                int bottom,
                int oldLeft,
                int oldTop,
                int oldRight,
                int oldBottom) {
              target.removeOnLayoutChangeListener(this);
              // A newer render may have replaced this ScrollView before it was laid out; that
              // render registers its own listener, so a stale one must not move the current one.
              if (target != scroll) return;
              int y = oldY;
              View pageView = target.getChildAt(0);
              if (anchor != null && pageView instanceof ViewGroup) {
                ViewGroup pageGroup = (ViewGroup) pageView;
                if (pageGroup.getChildCount() > 0) {
                  int idx = Math.min(anchor.index, pageGroup.getChildCount() - 1);
                  y =
                      ScrollAnchor.restore(
                          anchor,
                          pageGroup.getChildAt(idx).getTop(),
                          pageGroup.getHeight(),
                          target.getHeight());
                }
              }
              target.scrollTo(0, y);
            }
          });
    }
  }

  /**
   * Rebuilds only the page inside the existing ScrollView (tab switch), so the Liquid Glass
   * navigation bar stays in place and its selection indicator can slide for 200ms.
   */
  private void renderPageContent() {
    if (scroll == null) {
      render();
      return;
    }
    rebuildingPage = true;
    updateStateView = null;
    updateProgressBar = null;
    updateAnnounceBucket = -1;
    try {
      LinearLayout page = Views.page(this, UiSpec.PAGE_BOTTOM_PADDING);
      buildPage(page);
      scroll.removeAllViews();
      scroll.addView(page, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
    } finally {
      rebuildingPage = false;
    }
    // A tab switch starts at the top of the new page (drop any carried section anchor).
    pendingAnchor = null;
    pendingScrollY = 0;
    scroll.scrollTo(0, 0);
  }

  private FrameLayout.LayoutParams navLayoutParams() {
    // v2.0.2 (GuardWire crystal glass port): compact centred floating dock — 320 dp default,
    // user adjustable 240..720 dp (bounded by screen − 32 dp), always centred horizontally.
    int screenWidthDp = getResources().getConfiguration().screenWidthDp;
    int widthDp = TabBarMath.clampWidthDp(TabBarMath.widthFromStore(langStore()), screenWidthDp);
    FrameLayout.LayoutParams lp =
        new FrameLayout.LayoutParams(
            Views.dp(this, widthDp),
            Views.dp(this, UiSpec.BAR_HEIGHT),
            Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    lp.setMargins(0, 0, 0, Views.dp(this, UiSpec.BAR_BOTTOM_MARGIN));
    return lp;
  }

  /**
   * v2.0.2: GuardWire crystal liquid-glass floating bar (LiquidGlassTabBar) — 28 dp outer
   * radius, 4 dp padding, 24 dp selection pill (concentric), 140ms critically damped snap. The
   * bar draws through {@link CrystalGlass} (LiquidDroid AGSL lens on API 33+, Canvas crystal
   * fallback otherwise) and reports user selections through {@link #selectTab(String)}.
   */
  private View buildNavBar() {
    LiquidGlassTabBar bar = new LiquidGlassTabBar(this);
    bar.setListener(this::selectTab);
    bar.setSelectedTab(tab, false);
    bar.setDockPercent(GlassLevel.dockFromStore(langStore()));
    navBar = bar;
    return bar;
  }

  private void selectTab(String id) {
    String next = Tabs.normalize(id);
    if (next.equals(tab)) return;
    tab = next;
    if (navBar != null) navBar.setSelectedTab(next, true);
    renderPageContent();
  }

  private View topBar() {
    LinearLayout bar = Views.clamped(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    // One left start line: the header logo uses the same page side padding as the cards below.
    int side = Views.wide(this) ? UiSpec.PAGE_SIDE_WIDE : UiSpec.PAGE_SIDE_NARROW;
    bar.setPadding(
        Views.dp(this, side), Views.dp(this, UiSpec.GROUP_GAP), Views.dp(this, UiSpec.GROUP_GAP), 0);
    // In-app logo follows the icon picked in Settings (same five designs as the launcher icon):
    // amber is the default, so the header shows the amber mark until another one is chosen.
    ImageView logo = new ImageView(this);
    logo.setImageResource(previewIconRes(iconId));
    logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
    logo.setBackground(Views.rounded(this, 0x00000000, UiSpec.INNER_RADIUS));
    logo.setClipToOutline(true);
    logo.setContentDescription("PadFont");
    // v1.2.8: decorative — the brand TextView beside it already reads "PadFont" to TalkBack.
    logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(Views.dp(this, 32), Views.dp(this, 32));
    lp.setMargins(0, 0, Views.dp(this, UiSpec.GROUP_GAP), 0);
    bar.addView(logo, lp);
    TextView brand = new TextView(this);
    brand.setText("PadFont");
    brand.setTextSize(Views.TITLE);
    brand.setTypeface(Views.medium());
    brand.setTextColor(ink(R.color.op_text));
    bar.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
    bar.addView(
        Views.iconButton(
            this,
            R.drawable.op_ic_soft_reboot,
            Lang.t("soft_reboot"),
            this::confirmSoftReboot));
    final boolean dark = ThemePreference.dark(this);
    bar.addView(
        Views.iconButton(
            this,
            dark ? R.drawable.op_ic_light_mode : R.drawable.op_ic_dark_mode,
            dark ? Lang.t("theme_to_light") : Lang.t("theme_to_dark"),
            () -> {
              if (working()) return;
              // Quick toggle stores an explicit light/dark choice (leaves auto mode).
              ThemePreference.setDark(this, !dark);
              recreate();
            }));
    return bar;
  }

  private void buildPage(LinearLayout page) {
    if (Tabs.SETTINGS.equals(tab)) {
      buildSettingsPage(page);
      return;
    }
    if (Tabs.GUIDE.equals(tab)) {
      buildGuidePage(page);
      return;
    }
    buildHomePage(page);
  }

  private void footer(LinearLayout page) {
    String ver = versionLabel();
    Views.caption(
        page,
        "PadFont"
            + (ver.isEmpty() ? "" : " " + ver)
            + " · "
            + Lang.t("footer_credit"));
  }

  // ---------------------------------------------------------------- HOME tab

  /**
   * HOME tab (v1.2.7 Nothing OS · Apple Settings redesign): a pure-background hero — the current
   * font state (or the picked font name) at 34 sp bold, a one-line summary and a large sample
   * sentence preview in the picked typeface — followed by ONE core one-tap action (Choose font /
   * Apply font). Status details, the compare-my-sentence preview with its cmap warning, the apply
   * scope and the recovery actions sit inside 1 dp divider rows + collapsed accordions
   * ("자세히 보기") with "?" help — every feature is kept.
   */
  private void buildHomePage(LinearLayout page) {
    final String pickedLabel =
        pickedFile == null
            ? null
            : (pickedName == null ? Lang.t("picked_font_fallback") : pickedName);
    final String family = pickedInfo == null ? null : pickedInfo.familyName;
    Typeface tf = null;
    if (pickedFile != null) {
      try {
        tf = Typeface.createFromFile(pickedFile);
      } catch (Throwable ignored) {
      }
    }
    TextView headline =
        Views.hero(
            page,
            Readiness.heroTitle(status, pickedLabel, statusLoading),
            Readiness.heroSummary(status, pickedLabel, family, statusLoading),
            this::onRefreshClick);
    if (tf != null) headline.setTypeface(tf);
    // v1.2.7: the hero's large sample sentence in the picked font (or the system font while
    // nothing is picked). It follows the compare sentence the user typed and v1.3.0's preview
    // font size (12–40 sp, default 22 sp — PreviewSize).
    Views.heroSample(page, CompareSample.normalize(compareSentence), tf, previewSp());

    final String compatErr =
        pickedInfo == null ? null : FontInspector.compatibilityError(pickedInfo, scope);
    boolean rooted = status != null && status.rootOk && status.nsenterOk;

    // ---- Single core one-tap CTA: Choose font (nothing picked) / Apply font (picked) ----
    LinearLayout ctaBlock = new LinearLayout(this);
    ctaBlock.setOrientation(LinearLayout.VERTICAL);
    page.addView(ctaBlock, new LinearLayout.LayoutParams(-1, -2));
    if (pickedFile == null) {
      Button pickCta = Views.ctaButton(ctaBlock, Lang.t("cta_pick_font"), this::pickFont);
      boolean enabled = !working();
      pickCta.setEnabled(enabled);
      pickCta.setAlpha(enabled ? 1f : 0.45f);
    } else {
      boolean canApply =
          !working() && rooted && pickedInfo != null && compatErr == null;
      Button applyCta = Views.ctaButton(ctaBlock, Lang.t("apply_font"), this::confirmApply);
      applyCta.setEnabled(canApply);
      applyCta.setAlpha(canApply ? 1f : 0.45f);
      if (!canApply && !busy) {
        String reason = applyBlockedReason(rooted, compatErr);
        if (reason != null) Views.caption(ctaBlock, reason);
      }
    }
    if (busy) {
      LinearLayout busyRow = new LinearLayout(this);
      busyRow.setGravity(Gravity.CENTER_VERTICAL);
      busyRow.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, Views.dp(this, UiSpec.GROUP_GAP));
      ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
      pb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      pb.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
      busyRow.addView(pb, new LinearLayout.LayoutParams(Views.dp(this, UiSpec.THREE), Views.dp(this, UiSpec.THREE)));
      TextView bt = new TextView(this);
      bt.setText(busyText);
      bt.setTextSize(Views.BODY);
      bt.setTypeface(Views.medium());
      bt.setTextColor(ink(R.color.op_primary));
      LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
      bp.setMargins(Views.dp(this, UiSpec.GROUP_GAP), 0, 0, 0);
      busyRow.addView(bt, bp);
      ctaBlock.addView(busyRow);
    }
    if (notice != null) Views.callout(ctaBlock, Views.Tone.SUCCESS, Lang.t("done_title"), notice);
    if (problem != null) {
      Views.callout(ctaBlock, Views.Tone.DANGER, Lang.t("problem_title"), problem);
    }

    Views.divider(page);

    // ---- 1. Status details (readiness checklist + recovery rows + callouts) ----
    LinearLayout statusPanel =
        Views.sectionAccordion(
            page, "home.status", Lang.t("status_details_row"), Lang.t("status_help"), false);
    buildStatusPanel(statusPanel);
    Views.rowDivider(page);

    // ---- 2. Font preview / compare my sentence / cmap fallback warning ----
    LinearLayout fontPanel =
        Views.sectionAccordion(
            page, "home.font", Lang.t("compare_title"), Lang.t("compare_desc"), false);
    buildFontPanel(fontPanel, tf);
    Views.rowDivider(page);

    // ---- 3. Apply scope ----
    LinearLayout scopePanel =
        Views.sectionAccordion(
            page, "home.scope", Lang.t("scope_title"), scopeDescription(scope), false);
    buildScopePanel(scopePanel, compatErr);
    Views.rowDivider(page);

    // ---- 4. Recovery & re-apply actions ----
    LinearLayout recoveryPanel =
        Views.sectionAccordion(
            page,
            "home.recovery",
            Lang.t("recovery_actions_row"),
            Lang.t("recovery_actions_help"),
            false);
    buildRecoveryPanel(recoveryPanel);
    footer(page);
  }

  /** STATUS panel inside the "상태 자세히 보기" accordion: summary pill, checklist, recovery. */
  private void buildStatusPanel(LinearLayout stCard) {
    Readiness.Summary summary = Readiness.overall(status, statusLoading);
    LinearLayout sumRow = new LinearLayout(this);
    sumRow.setOrientation(LinearLayout.HORIZONTAL);
    sumRow.setGravity(Gravity.CENTER_VERTICAL);
    sumRow.setPadding(0, 0, 0, Views.dp(this, UiSpec.GROUP_GAP));
    sumRow.addView(Views.levelPill(this, summary.level, summary.badge));
    TextView sumDetail = new TextView(this);
    sumDetail.setText(summary.detail);
    sumDetail.setTextSize(Views.CAPTION);
    sumDetail.setTextColor(ink(R.color.op_text_secondary));
    sumDetail.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams sdp = new LinearLayout.LayoutParams(0, -2, 1);
    sdp.setMargins(Views.dp(this, UiSpec.GROUP_GAP), 0, 0, 0);
    sumRow.addView(sumDetail, sdp);
    stCard.addView(sumRow);
    Views.rowDivider(stCard);
    for (int i = 0; i < Readiness.ITEMS.length; i++) {
      final String item = Readiness.ITEMS[i];
      boolean checking = item.equals(checkingItem);
      Readiness.Check chk = Readiness.evaluate(item, status, checking);
      Views.checkRow(stCard, item, chk, checking, () -> onItemCheckClick(item));
      if (i < Readiness.ITEMS.length - 1) Views.rowDivider(stCard);
    }
    // Pre-apply backup, post-apply verify state (live mounts vs the last font.sh record) and the
    // boot hook, built from the same Status snapshot as the rows above so they can never disagree.
    Views.rowDivider(stCard);
    Views.subheading(stCard, Lang.t("recovery_title"));
    Views.caption(stCard, Lang.t("recovery_summary"));
    for (int i = 0; i < Readiness.RECOVERY_ITEMS.length; i++) {
      Views.statusRow(stCard, Readiness.recovery(Readiness.RECOVERY_ITEMS[i], status));
      if (i < Readiness.RECOVERY_ITEMS.length - 1) Views.rowDivider(stCard);
    }
    if (statusLoading && status != null) Views.caption(stCard, Lang.t("status_loading"));

    if (checkedItem != null && status != null) {
      addCheckCallout(stCard, Readiness.callout(checkedItem, status));
    }
    boolean needRoot = status != null && !status.rootOk;
    boolean needStorage =
        status != null
            && status.rootOk
            && status.storageKnown
            && (!status.nsenterOk || !status.storageWritable);
    if (needRoot && !Readiness.ITEM_ROOT.equals(checkedItem)) {
      addCheckCallout(stCard, Readiness.callout(Readiness.ITEM_ROOT, status));
    } else if (checkedItem == null && needStorage) {
      addCheckCallout(stCard, Readiness.callout(Readiness.ITEM_STORAGE, status));
    }
    if (status != null && status.lastStatusError()) {
      String detail =
          Diagnostics.clip(status.lastStatus.substring("error:".length()).trim(), 200);
      Views.callout(stCard, Views.Tone.WARNING, Lang.t("last_error_title"), detail);
    }
    if (statusReadError != null) {
      Views.callout(stCard, Views.Tone.DANGER, Lang.t("status_read_failed"), statusReadError);
    }
  }

  /** FONT panel inside the "내 문장 비교" accordion: picked font facts + compare + cmap warning. */
  private void buildFontPanel(LinearLayout pickCard, Typeface tf) {
    if (pickedFile != null && pickedInfo != null) {
      TextView fn = new TextView(this);
      fn.setText(pickedName == null ? Lang.t("picked_font_fallback") : pickedName);
      fn.setTextSize(Views.HEADING - 1);
      fn.setTypeface(Views.medium());
      fn.setTextColor(ink(R.color.op_text));
      fn.setSingleLine(true);
      fn.setEllipsize(TextUtils.TruncateAt.MIDDLE);
      fn.setPadding(0, 0, 0, Views.dp(this, UiSpec.GROUP_GAP));
      pickCard.addView(fn);

      TextView fam = new TextView(this);
      String family = pickedInfo.familyName == null ? "" : pickedInfo.familyName.trim();
      fam.setText(
          family.isEmpty() ? Lang.t("family_unknown") : Lang.f("family_label", family));
      fam.setTextSize(Views.CAPTION + 1);
      fam.setTextColor(ink(R.color.op_text_secondary));
      fam.setSingleLine(true);
      fam.setEllipsize(TextUtils.TruncateAt.END);
      fam.setPadding(0, 0, 0, 0);
      pickCard.addView(fam);

      // The chip rows flow onto extra lines in a narrow window (360–480 dp) instead of being
      // clipped at the right panel edge (Russian/Thai chips are wider than the panel there).
      ViewGroup chips1 = Views.chipFlow(this);
      chips1.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
      chips1.addView(
          Views.chip(this, pickedInfo.format, R.color.op_text_secondary, R.color.op_surface_high));
      chips1.addView(
          Views.chip(
              this,
              axesLabel(pickedInfo),
              R.color.op_text_secondary,
              R.color.op_surface_high));
      chips1.addView(
          Views.chip(
              this,
              sizeLabel(pickedInfo.sizeBytes),
              R.color.op_text_secondary,
              R.color.op_surface_high));
      pickCard.addView(chips1);

      ViewGroup chips2 = Views.chipFlow(this);
      chips2.setPadding(0, 0, 0, 0);
      chips2.addView(
          Views.chip(
              this,
              pickedInfo.hasKorean ? Lang.t("chip_korean_yes") : Lang.t("chip_korean_no"),
              pickedInfo.hasKorean ? R.color.op_success : R.color.op_danger,
              pickedInfo.hasKorean ? R.color.op_success_container : R.color.op_danger_container));
      chips2.addView(
          Views.chip(
              this,
              pickedInfo.hasLatin ? Lang.t("chip_latin_yes") : Lang.t("chip_latin_no"),
              pickedInfo.hasLatin ? R.color.op_success : R.color.op_danger,
              pickedInfo.hasLatin ? R.color.op_success_container : R.color.op_danger_container));
      pickCard.addView(chips2);

      // "Compare my sentence" — the user's one line is drawn with the stock system typeface and
      // with the candidate typeface at the same size, with honest cmap fallback information.
      buildCompareBlock(pickCard, tf);
      if (tf == null) {
        Views.callout(
            pickCard,
            Views.Tone.WARNING,
            Lang.t("preview_failed_title"),
            Lang.t("preview_failed_text"));
      }
      LinearLayout pickActions = Views.actions(pickCard);
      Button pickBtn = Views.button(pickActions, Lang.t("pick_other_font"), this::pickFont);
      if (working()) {
        pickBtn.setEnabled(false);
        pickBtn.setAlpha(0.5f);
      }
    } else if (pickedError == null) {
      Views.body(pickCard, Lang.t("no_font_picked"));
      LinearLayout pickActions = Views.actions(pickCard);
      Button pickBtn = Views.button(pickActions, Lang.t("pick_font"), this::pickFont);
      if (working()) {
        pickBtn.setEnabled(false);
        pickBtn.setAlpha(0.5f);
      }
    }
    if (pickedError != null) {
      Views.callout(pickCard, Views.Tone.DANGER, Lang.t("file_unusable_title"), pickedError);
    }
  }

  /** SCOPE panel inside the "적용 범위" accordion: three scope options + compatibility warnings. */
  private void buildScopePanel(LinearLayout scopeCard, String compatErr) {
    // v1.3.4 large-font / 600 dp budget: 3 buttons in one 600 dp row leave only ~124 dp of text
    // each, so English/Russian/Thai scope labels (up to 226 dp at 1.15×) wrapped. A full-width
    // column fits every scope label on one line from 360 dp to 600 dp and beyond.
    LinearLayout scopeRow = Views.buttonColumn(scopeCard);
    String[][] scopes = {
      {FontInspector.SCOPE_ALL, Lang.t("scope_all")},
      {FontInspector.SCOPE_KOREAN, Lang.t("scope_korean")},
      {FontInspector.SCOPE_LATIN, Lang.t("scope_latin")}
    };
    for (String[] sc : scopes) {
      final String sid = sc[0];
      Runnable pick =
          () -> {
            if (working() || sid.equals(scope)) return;
            scope = sid;
            notice = null;
            problem = null;
            render();
          };
      // Selected option uses the outlined selected style — the single filled accent CTA of the
      // Home tab stays the hero capsule button (Choose font / Apply font).
      if (sid.equals(scope)) Views.selectedButton(scopeRow, "✓ " + sc[1], pick);
      else Views.button(scopeRow, sc[1], pick);
    }
    if (compatErr != null) {
      Views.callout(scopeCard, Views.Tone.WARNING, Lang.t("scope_incompatible_title"), compatErr);
    } else if (FontInspector.SCOPE_LATIN.equals(scope)
        && pickedInfo != null
        && pickedInfo.hasKorean) {
      // ColorOS 17 lists the sans-serif family before the Korean family, so a Western font that
      // also carries Hangul glyphs draws Korean too even in "English only" scope (LiquidFont
      // README). Tell the user instead of promising stock Korean text.
      Views.callout(
          scopeCard,
          Views.Tone.WARNING,
          Lang.t("scope_latin_bleed_title"),
          Lang.t("scope_latin_bleed_text"));
    }
  }

  /** RECOVERY panel inside the "복구 · 다시 적용" accordion: restore, soft reboot, re-apply. */
  private void buildRecoveryPanel(LinearLayout runCard) {
    boolean rooted = status != null && status.rootOk;
    boolean canRestore =
        !working()
            && rooted
            && (status.mounted() || status.hasSavedFont || status.lastStatusError());
    boolean canReboot = !working() && status != null && status.rootOk;
    // v1.3.4 large-font / 600 dp budget: [Restore stock] · [Soft reboot] side by side on a 600 dp
    // screen left ~208 dp per button, so Russian/Thai labels wrapped; full-width column rows keep
    // both on one line.
    LinearLayout subRow = Views.buttonColumn(runCard);
    Button restoreBtn = Views.dangerButton(subRow, Lang.t("restore_stock"), this::confirmRestore);
    restoreBtn.setEnabled(canRestore);
    restoreBtn.setAlpha(canRestore ? 1f : 0.45f);
    Button rebootBtn = Views.button(subRow, Lang.t("soft_reboot"), this::confirmSoftReboot);
    rebootBtn.setEnabled(canReboot);
    rebootBtn.setAlpha(canReboot ? 1f : 0.45f);

    if (rooted && status.hasSavedFont && !status.mounted()) {
      LinearLayout reRow = Views.buttonColumn(runCard);
      Button reBtn = Views.button(reRow, Lang.t("reapply_saved"), this::confirmReapply);
      reBtn.setEnabled(!working());
      reBtn.setAlpha(working() ? 0.5f : 1f);
      Views.caption(runCard, Lang.t("reapply_caption"));
    }
  }

  // ---------------------------------------------------------------- SETTINGS tab

  /**
   * SETTINGS tab (v1.2.7): plain list rows separated by 1 dp dividers (no English overlines, no
   * nested card boxes). Each section is a collapsed accordion with a "?" help toggle whose state
   * is remembered under "open.settings.<key>".
   */
  private void buildSettingsPage(LinearLayout page) {
    Views.header(page, Lang.t("settings_title"), null, null);
    buildThemeCard(
        Views.sectionAccordion(
            page, "settings.theme", Lang.t("theme_title"), Lang.t("theme_summary"), false));
    Views.rowDivider(page);
    buildGlassSliderCard(
        Views.sectionAccordion(
            page,
            "settings.glass_dock",
            Lang.t("glass_dock_title"),
            Lang.t("glass_dock_summary"),
            false),
        true);
    Views.rowDivider(page);
    buildGlassSliderCard(
        Views.sectionAccordion(
            page,
            "settings.glass_card",
            Lang.t("glass_card_title"),
            Lang.t("glass_card_summary"),
            false),
        false);
    Views.rowDivider(page);
    buildPreviewSizeCard(
        Views.sectionAccordion(
            page,
            "settings.preview_size",
            Lang.t("preview_size_title"),
            Lang.t("preview_size_summary"),
            false));
    Views.rowDivider(page);
    buildLanguageCard(
        Views.sectionAccordion(
            page, "settings.lang", Lang.t("lang_title"), Lang.t("lang_summary"), false));
    Views.rowDivider(page);
    buildIconCard(
        Views.sectionAccordion(
            page, "settings.icon", Lang.t("icon_title"), Lang.t("icon_summary"), false));
    Views.rowDivider(page);
    buildUpdateCard(
        Views.sectionAccordion(
            page, "settings.update", Lang.t("update_title"), Lang.t("update_summary"), false));
    // v1.3.10: screen-state backup card (17 accordion open/help pairs + update_history_open +
    // update_check_history_filter) as a strictly validated JSON — no new accordion section key.
    buildPrefsBackupSection(page);
    footer(page);
  }

  /**
   * v1.3.10: the screen-state backup card at the bottom of Settings — [백업 복사] copies the
   * whitelisted prefs as JSON, [백업 복원] opens a paste dialog and applies only whitelisted keys
   * (unknown keys are dropped). A plain card, not an accordion, so AccordionPrefs.KEYS stays 17.
   */
  private void buildPrefsBackupSection(LinearLayout page) {
    Views.rowDivider(page);
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackground(LiquidGlassDrawable.card(this));
    card.setPadding(
        Views.dp(this, UiTokens.PANEL_PAD_H_DP),
        Views.dp(this, UiTokens.PANEL_PAD_V_DP),
        Views.dp(this, UiTokens.PANEL_PAD_H_DP),
        Views.dp(this, UiTokens.PANEL_PAD_V_DP));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    page.addView(card, lp);
    Views.heading(card, Lang.t("settings_backup_title"));
    Views.caption(card, Lang.t("settings_backup_caption"));
    LinearLayout column = Views.buttonColumn(card);
    Button copyBtn = Views.button(column, Lang.t("settings_backup_copy_btn"), this::copyPrefsBackup);
    copyBtn.setContentDescription(Lang.t("settings_backup_copy_btn"));
    Button restoreBtn =
        Views.button(column, Lang.t("settings_backup_restore_btn"), this::showRestorePrefsDialog);
    restoreBtn.setContentDescription(Lang.t("settings_backup_restore_btn"));
  }

  /** Theme group (Auto / Dark / Light) inside its accordion panel. */
  private void buildThemeCard(LinearLayout body) {
    final String themeMode = ThemePreference.mode(this);
    boolean locked = working();
    // Auto (system): follows the device's dark-mode setting (Configuration UI_MODE_NIGHT_MASK).
    LinearLayout themeAutoRow = pairRow(body);
    Button autoBtn =
        ThemeMode.AUTO.equals(themeMode)
            ? Views.selectedButton(
                themeAutoRow, "✓ " + Lang.t("theme_auto"), () -> chooseTheme(ThemeMode.AUTO))
            : Views.button(themeAutoRow, Lang.t("theme_auto"), () -> chooseTheme(ThemeMode.AUTO));
    LinearLayout themeRow = pairRow(body);
    Button darkBtn =
        ThemeMode.DARK.equals(themeMode)
            ? Views.selectedButton(
                themeRow, "✓ " + Lang.t("theme_dark"), () -> chooseTheme(ThemeMode.DARK))
            : Views.button(themeRow, Lang.t("theme_dark"), () -> chooseTheme(ThemeMode.DARK));
    Button lightBtn =
        ThemeMode.LIGHT.equals(themeMode)
            ? Views.selectedButton(
                themeRow, "✓ " + Lang.t("theme_light"), () -> chooseTheme(ThemeMode.LIGHT))
            : Views.button(themeRow, Lang.t("theme_light"), () -> chooseTheme(ThemeMode.LIGHT));
    autoBtn.setEnabled(!locked);
    darkBtn.setEnabled(!locked);
    lightBtn.setEnabled(!locked);
    autoBtn.setAlpha(locked ? 0.5f : 1f);
    darkBtn.setAlpha(locked ? 0.5f : 1f);
    lightBtn.setAlpha(locked ? 0.5f : 1f);
    Views.caption(body, Lang.t("theme_auto_hint"));
  }

  /**
   * v1.3.0: one ranged integer preference rendered with the v1.2.9 unified numeric-field rule
   * (tap the number → numeric keypad EditText, [−]/[+] 1-unit stepper, [Pick] wheel picker that
   * validates its own number field, inline polite range error + toast; nothing is applied or saved
   * outside the range). Shared by the two Liquid Glass transparency % fields (0–100, GlassLevel)
   * and the preview font size sp field (12–40, PreviewSize).
   */
  private static final class NumberField {
    String labelText;
    String unit;
    int min;
    int max;
    int start;
    String rangeText;
    String sliderDesc;
    String endMin;
    String endMax;
    String caption;
    String hint;
    String decKey;
    String incKey;
    /** v1.3.1: draft slot key — "glass_dock", "glass_card" or "preview_sp". */
    String draftKey;
    java.util.function.IntFunction<String> label;
    java.util.function.ToIntFunction<String> validate;
    java.util.function.ToIntFunction<String> valueOf;
    java.util.function.IntBinaryOperator step;
    java.util.function.IntConsumer apply;
  }

  // ---------------------------------------------------------------- v1.3.1 numeric drafts

  /**
   * v1.3.1: the in-progress text kept for one numeric field (null when there is no draft).
   * A draft is only kept for a blank mid-edit or a rejected entry; a valid value is applied at
   * once and its draft cleared.
   */
  private String draftTextFor(String key) {
    if ("glass_dock".equals(key)) return glassDraftDock == null ? null : glassDraftDock.text;
    if ("glass_card".equals(key)) return glassDraftCard == null ? null : glassDraftCard.text;
    if ("preview_sp".equals(key)) return previewDraft == null ? null : previewDraft.text;
    if ("dock_width".equals(key)) return dockWidthDraft;
    return null;
  }

  /** v1.3.1: stores one field's pending raw text, or clears the draft when {@code raw} is null. */
  private void rememberDraft(String key, String raw) {
    if (key == null) return;
    if ("dock_width".equals(key)) {
      if (raw == null) {
        dockWidthDraft = null;
      } else {
        String t = GlassLevel.draftText(raw);
        int maxWidthDp = TabBarMath.widthMaxDp(getResources().getConfiguration().screenWidthDp);
        int minWidthDp = Math.min(TabBarMath.MIN_WIDTH_DP, maxWidthDp);
        boolean valid = GlassLevel.validateRangedInput(TabBarMath.widthDigits(t), minWidthDp, maxWidthDp)
            == GlassLevel.INPUT_OK;
        dockWidthDraft = valid ? null : t;
      }
      return;
    }
    if ("preview_sp".equals(key)) {
      if (raw == null) {
        previewDraft = null;
      } else {
        PreviewSize.Draft d = PreviewSize.Draft.of(raw);
        previewDraft = d.valid() ? null : d;
      }
      return;
    }
    boolean dock = "glass_dock".equals(key);
    if (!dock && !"glass_card".equals(key)) return;
    if (raw == null) {
      if (dock) glassDraftDock = null;
      else glassDraftCard = null;
      return;
    }
    GlassLevel.Draft d = GlassLevel.Draft.of(raw);
    GlassLevel.Draft kept = d.valid() ? null : d;
    if (dock) glassDraftDock = kept;
    else glassDraftCard = kept;
  }

  /** v1.3.1: recreates one draft from its saved text (recreation / recreate()). */
  private void restoreDraft(String key, String text) {
    if (text == null) return;
    rememberDraft(key, text);
  }


  /**
   * One Liquid Glass transparency section: {@code dock == true} builds the bottom-bar field
   * ({@link GlassLevel#DOCK_KEY}); false builds the card field ({@link GlassLevel#CARD_KEY}).
   *
   * <p>v1.2.9 unified numeric field (same rule as PadCTS v1.2.9): the label row carries an
   * editable number pill — tap the number and type it on the numeric keypad; below it the
   * full-width {@link GlassSeekBar} with its 0 % / 100 % endpoint captions; then a stepper row:
   * [−] 1 % down, [고르기] opens a 0–100 wheel picker (NumberPicker), [+] 1 % up. Every control
   * goes through {@code GlassLevel.validateInput}: a typed value outside 0–100 (e.g. 150) or
   * non-numeric shows "잘못된 값입니다 (허용 범위: 0~100%)." inline (polite live region) + toast
   * and is never applied or saved until corrected.
   */
  private void buildGlassSliderCard(LinearLayout body, final boolean dock) {
    final Lang.Store store = langStore();
    final int startPercent =
        dock ? GlassLevel.dockFromStore(store) : GlassLevel.cardFromStore(store);
    NumberField field = new NumberField();
    field.labelText = Lang.t(dock ? "glass_dock_scope" : "glass_card_scope");
    field.unit = "%";
    field.min = GlassLevel.MIN_PERCENT;
    field.max = GlassLevel.MAX_PERCENT;
    field.start = GlassLevel.clamp(startPercent);
    field.rangeText = Lang.t("num_range_percent");
    field.sliderDesc = Lang.t(dock ? "glass_dock_slider_desc" : "glass_card_slider_desc");
    field.endMin = Lang.t("glass_end_min");
    field.endMax = Lang.t("glass_end_max");
    field.caption = Lang.f("num_field_caption", field.rangeText);
    field.hint = Lang.t(dock ? "glass_dock_hint" : "glass_card_hint");
    field.decKey = "a11y_num_dec";
    field.incKey = "a11y_num_inc";
    field.draftKey = dock ? "glass_dock" : "glass_card";
    field.label = GlassLevel::label;
    field.validate = GlassLevel::validateInput;
    field.valueOf = GlassLevel::inputValue;
    field.step = GlassLevel::step;
    field.apply =
        p -> {
          if (dock) {
            if (GlassLevel.dockFromStore(store) != p) GlassLevel.saveDock(store, p);
            applyDockPercentLive(p);
          } else {
            if (GlassLevel.cardFromStore(store) != p) GlassLevel.saveCard(store, p);
            applyCardPercentLive(p);
          }
        };
    buildNumberFieldCard(body, field);
    // v2.0.2: the dock accordion also carries the compact dock width (240..screen−32 dp, 10 dp
    // steps, 320 dp default) so the same accordion updates both crystal dock look and size.
    if (dock) buildDockWidthCard(body);
  }

  /**
   * v2.0.2 (GuardWire crystal glass port): compact centred dock width — 320 dp default, editable
   * by numeric keypad / −+ in 10 dp steps (240 dp .. min(720 dp, screen − 32 dp)). Values outside
   * the range show the inline error and are never applied; valid values save and resize the dock
   * immediately.
   */
  private void buildDockWidthCard(LinearLayout body) {
    final Lang.Store store = langStore();
    final int screenWidthDp = getResources().getConfiguration().screenWidthDp;
    final int maxWidthDp = TabBarMath.widthMaxDp(screenWidthDp);
    final int minWidthDp = Math.min(TabBarMath.MIN_WIDTH_DP, maxWidthDp);
    final int startDp = TabBarMath.clampWidthDp(TabBarMath.widthFromStore(store), screenWidthDp);
    final String rangeText = minWidthDp + "~" + maxWidthDp + " dp";
    NumberField field = new NumberField();
    field.labelText = Lang.t("dock_width_scope");
    field.unit = "dp";
    field.min = minWidthDp;
    field.max = maxWidthDp;
    field.start = startDp;
    field.rangeText = rangeText;
    field.sliderDesc = Lang.t("dock_width_slider_desc");
    field.endMin = TabBarMath.widthLabel(minWidthDp);
    field.endMax = TabBarMath.widthLabel(maxWidthDp);
    field.caption = Lang.f("dock_width_caption", rangeText);
    field.hint = Lang.t("dock_width_hint");
    field.decKey = "a11y_num_dec_dp";
    field.incKey = "a11y_num_inc_dp";
    field.draftKey = "dock_width";
    field.label = TabBarMath::widthLabel;
    field.validate = raw -> GlassLevel.validateRangedInput(TabBarMath.widthDigits(raw), minWidthDp, maxWidthDp);
    field.valueOf = raw -> GlassLevel.rangedInputValue(TabBarMath.widthDigits(raw), minWidthDp, maxWidthDp);
    field.step = TabBarMath::widthStep;
    field.apply =
        dp -> {
          if (TabBarMath.widthFromStore(store) != dp) TabBarMath.saveWidth(store, dp);
          applyDockWidthLive(dp);
        };
    buildNumberFieldCard(body, field);
  }

  /**
   * v1.3.0: preview font size section (12–40 sp, default 22 sp). The same unified numeric field
   * as the transparency controls; valid values are saved to {@code preview_sp} and apply to the
   * Home hero sample and both "compare my sentence" panels ({@link PreviewSize}).
   */
  private void buildPreviewSizeCard(LinearLayout body) {
    final Lang.Store store = langStore();
    NumberField field = new NumberField();
    field.labelText = Lang.t("preview_size_scope");
    field.unit = "sp";
    field.min = PreviewSize.MIN_SP;
    field.max = PreviewSize.MAX_SP;
    field.start = PreviewSize.fromStore(store);
    field.rangeText = Lang.t("num_range_sp");
    field.sliderDesc = Lang.t("preview_size_slider_desc");
    field.endMin = PreviewSize.label(PreviewSize.MIN_SP);
    field.endMax = PreviewSize.label(PreviewSize.MAX_SP);
    field.caption = Lang.f("preview_size_caption", field.rangeText);
    field.hint = Lang.t("preview_size_hint");
    field.decKey = "a11y_num_dec_sp";
    field.incKey = "a11y_num_inc_sp";
    field.draftKey = "preview_sp";
    field.label = PreviewSize::label;
    field.validate = PreviewSize::validateInput;
    field.valueOf = PreviewSize::inputValue;
    field.step = PreviewSize::step;
    field.apply =
        sp -> {
          if (PreviewSize.fromStore(store) != sp) PreviewSize.save(store, sp);
        };
    buildNumberFieldCard(body, field);
  }

  /**
   * v1.2.9/v1.3.0 unified numeric field shared by the transparency % and preview size sp cards:
   * editable value pill + unit (numeric keypad, max 4 characters, select-all on focus), the
   * custom {@link GlassSeekBar} mapped to {@code min..max}, endpoint captions, the
   * [−] [Pick] [+] stepper row, an inline polite range error and a caption + hint. A typed value
   * outside {@code min..max} or non-numeric is never applied or saved.
   */
  private void buildNumberFieldCard(LinearLayout body, final NumberField spec) {
    final String labelText = spec.labelText;

    LinearLayout valueRow = new LinearLayout(this);
    valueRow.setOrientation(LinearLayout.HORIZONTAL);
    valueRow.setGravity(Gravity.CENTER_VERTICAL);
    TextView scope = new TextView(this);
    scope.setText(labelText);
    scope.setTextSize(Views.CAPTION + 1);
    scope.setTextColor(ink(R.color.op_text_secondary));
    scope.setMaxLines(2);
    LinearLayout.LayoutParams scopeLp = new LinearLayout.LayoutParams(0, -2, 1f);
    scopeLp.setMargins(0, 0, Views.dp(this, UiSpec.GROUP_GAP), 0);
    valueRow.addView(scope, scopeLp);

    // v1.2.9: the live value badge is a pill with an editable number field + unit (tap → keypad).
    LinearLayout pill = new LinearLayout(this);
    pill.setOrientation(LinearLayout.HORIZONTAL);
    pill.setGravity(Gravity.CENTER_VERTICAL);
    pill.setBackground(Views.rounded(this, ink(R.color.op_primary_container), UiSpec.PILL_RADIUS));
    pill.setPadding(Views.dp(this, UiSpec.BAR_PADDING), 0, Views.dp(this, 10), 0);
    final EditText value = new EditText(this);
    // v1.3.1: a pending draft (blank mid-edit or a rejected entry such as 150 / -0) is put back
    // as the initial text of this field. setText runs before the listeners below are attached, so
    // restoring a draft never calls spec.apply — a draft can never be applied by itself.
    final String draftText = draftTextFor(spec.draftKey);
    value.setText(draftText != null ? draftText : String.valueOf(spec.start));
    value.setInputType(InputType.TYPE_CLASS_NUMBER);
    value.setImeOptions(EditorInfo.IME_ACTION_DONE);
    value.setFilters(new InputFilter[] {new InputFilter.LengthFilter(4)});
    value.setTextSize(Views.HEADING);
    value.setTypeface(Views.medium());
    value.setTextColor(ink(R.color.op_primary));
    value.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
    value.setSingleLine(true);
    value.setSelectAllOnFocus(true);
    value.setBackground(null);
    value.setIncludeFontPadding(false);
    value.setPadding(
        Views.dp(this, UiSpec.GROUP_GAP),
        Views.dp(this, 6),
        Views.dp(this, 2),
        Views.dp(this, 6));
    value.setMinWidth(Views.dp(this, UiSpec.TOUCH_MIN));
    value.setContentDescription(
        Lang.f("a11y_num_value", labelText, spec.label.apply(spec.start)));
    pill.addView(value, new LinearLayout.LayoutParams(-2, -2));
    TextView unit = new TextView(this);
    unit.setText(spec.unit);
    unit.setTextSize(Views.HEADING);
    unit.setTypeface(Views.medium());
    unit.setTextColor(ink(R.color.op_primary));
    unit.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    pill.addView(unit, new LinearLayout.LayoutParams(-2, -2));
    valueRow.addView(pill, new LinearLayout.LayoutParams(-2, -2));
    body.addView(valueRow, new LinearLayout.LayoutParams(-1, -2));

    final int span = spec.max - spec.min;
    final GlassSeekBar seek = new GlassSeekBar(this);
    seek.setMax(span);
    seek.setProgress(spec.start - spec.min);
    seek.setContentDescription(spec.sliderDesc);
    seek.setColors(
        ink(R.color.op_track),
        ink(R.color.op_primary),
        ink(R.color.op_surface),
        ink(R.color.op_primary));
    boolean locked = working();
    seek.setEnabled(!locked);
    seek.setAlpha(locked ? 0.5f : 1f);
    value.setEnabled(!locked);
    LinearLayout.LayoutParams seekLp = new LinearLayout.LayoutParams(-1, -2);
    seekLp.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    body.addView(seek, seekLp);

    LinearLayout ends = new LinearLayout(this);
    ends.setOrientation(LinearLayout.HORIZONTAL);
    ends.setGravity(Gravity.CENTER_VERTICAL);
    TextView endMin = new TextView(this);
    endMin.setText(spec.endMin);
    endMin.setTextSize(Views.CAPTION);
    endMin.setTextColor(ink(R.color.op_text_muted));
    ends.addView(endMin, new LinearLayout.LayoutParams(0, -2, 1f));
    TextView endMax = new TextView(this);
    endMax.setText(spec.endMax);
    endMax.setTextSize(Views.CAPTION);
    endMax.setTextColor(ink(R.color.op_text_muted));
    endMax.setGravity(Gravity.END);
    ends.addView(endMax, new LinearLayout.LayoutParams(-2, -2));
    body.addView(ends, new LinearLayout.LayoutParams(-1, -2));

    // v1.2.9: the last value applied by any control (slider, stepper, keypad, picker) and a
    // re-entry guard so writing the field text from a value does not trigger validation again.
    final int[] applied = {spec.start};
    final boolean[] syncing = {false};

    // Inline range error under the stepper row (polite live region so TalkBack reads it).
    final TextView error = new TextView(this);
    error.setTextSize(Views.CAPTION);
    error.setTextColor(ink(R.color.op_danger));
    error.setVisibility(View.GONE);
    error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);

    final java.util.function.IntConsumer applyValue =
        raw -> {
          int v = Math.max(spec.min, Math.min(spec.max, raw));
          applied[0] = v;
          // v1.3.1: a valid value applied by any control replaces any pending draft.
          rememberDraft(spec.draftKey, null);
          syncing[0] = true;
          String text = String.valueOf(v);
          if (!value.getText().toString().equals(text)) value.setText(text);
          syncing[0] = false;
          seek.setProgress(v - spec.min);
          error.setVisibility(View.GONE);
          value.setTextColor(ink(R.color.op_primary));
          value.setContentDescription(Lang.f("a11y_num_value", labelText, spec.label.apply(v)));
          // Live reflection while dragging + persist every step (also set via accessibility).
          spec.apply.accept(v);
        };

    seek.setOnChangeListener(
        new GlassSeekBar.OnChangeListener() {
          @Override
          public void onProgressChanged(GlassSeekBar bar, int progress, boolean fromUser) {
            applyValue.accept(spec.min + progress);
          }

          @Override
          public void onStartTrackingTouch(GlassSeekBar bar) {}

          @Override
          public void onStopTrackingTouch(GlassSeekBar bar) {
            applyValue.accept(spec.min + bar.getProgress());
          }
        });

    // One place that shows the inline range error (e.g. "잘못된 값입니다 (허용 범위: 0~100%).").
    final java.util.function.Consumer<String> showError =
        message -> {
          error.setText(message);
          error.setVisibility(View.VISIBLE);
          value.setTextColor(ink(R.color.op_danger));
          error.announceForAccessibility(message);
        };
    final Runnable clearError =
        () -> {
          error.setVisibility(View.GONE);
          value.setTextColor(ink(R.color.op_primary));
        };
    final java.util.function.Consumer<Boolean> commitText =
        announceEmpty -> {
          String raw = value.getText().toString();
          int result = spec.validate.applyAsInt(raw);
          if (result == GlassLevel.INPUT_OK) {
            clearError.run();
            rememberDraft(spec.draftKey, null);
            int next = spec.valueOf.applyAsInt(raw);
            if (next != applied[0]) applyValue.accept(next);
          } else if (result == GlassLevel.INPUT_EMPTY && !announceEmpty) {
            clearError.run();
            rememberDraft(spec.draftKey, raw);
          } else {
            rememberDraft(spec.draftKey, raw);
            showError.accept(
                Lang.f(GlassLevel.inputErrorKey(result), spec.rangeText));
          }
        };

    value.addTextChangedListener(
        new TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {}

          @Override
          public void afterTextChanged(Editable s) {
            if (syncing[0]) return;
            String raw = s == null ? "" : s.toString();
            int result = spec.validate.applyAsInt(raw);
            if (result == GlassLevel.INPUT_OK) {
              clearError.run();
              // v1.3.1: a valid entry is applied at once — drop the draft.
              rememberDraft(spec.draftKey, null);
              int next = spec.valueOf.applyAsInt(raw);
              if (next != applied[0]) applyValue.accept(next);
            } else if (result == GlassLevel.INPUT_EMPTY) {
              // Mid-edit: no error while the field is momentarily empty; the blank draft is kept.
              clearError.run();
              rememberDraft(spec.draftKey, raw);
            } else {
              // Out of range (e.g. 150) or not a number: show the range error, apply nothing.
              rememberDraft(spec.draftKey, raw);
              showError.accept(
                  Lang.f(GlassLevel.inputErrorKey(result), spec.rangeText));
            }
          }
        });
    value.setOnEditorActionListener(
        (v, actionId, event) -> {
          if (actionId != EditorInfo.IME_ACTION_DONE) return false;
          commitText.accept(true);
          if (error.getVisibility() == View.VISIBLE && !error.getText().toString().isEmpty()) {
            Toast.makeText(MainActivity.this, error.getText(), Toast.LENGTH_SHORT).show();
          }
          InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
          if (imm != null) imm.hideSoftInputFromWindow(value.getWindowToken(), 0);
          return true;
        });
    value.setOnFocusChangeListener(
        (v, hasFocus) -> {
          if (hasFocus) return;
          // v1.3.1 audit (PadCTS v1.3.1 parity): a page rebuild (render) clears focus while the
          // field is being detached. That is not a user commit — never reset/commit a draft or
          // show a toast for it, only for a real user focus change.
          if (rebuildingPage || !v.isAttachedToWindow()) return;
          String raw = value.getText().toString();
          int result = spec.validate.applyAsInt(raw);
          if (result == GlassLevel.INPUT_OK) {
            rememberDraft(spec.draftKey, null);
            int next = spec.valueOf.applyAsInt(raw);
            if (next != applied[0]) applyValue.accept(next);
            clearError.run();
          } else if (result == GlassLevel.INPUT_EMPTY) {
            // Empty on leave: restore the last applied number instead of keeping a blank field.
            rememberDraft(spec.draftKey, null);
            syncing[0] = true;
            value.setText(String.valueOf(applied[0]));
            syncing[0] = false;
            clearError.run();
          } else {
            // Invalid text stays visible with its error (not applied) so it can be corrected.
            rememberDraft(spec.draftKey, raw);
            showError.accept(
                Lang.f(GlassLevel.inputErrorKey(result), spec.rangeText));
            Toast.makeText(MainActivity.this, error.getText(), Toast.LENGTH_SHORT).show();
          }
        });

    // v1.3.1: rebuild the inline range error of a restored draft in the active language (the
    // draft is only shown — the applied value, slider and saved preference are unchanged).
    if (draftText != null) {
      int draftResult = spec.validate.applyAsInt(draftText);
      if (draftResult != GlassLevel.INPUT_OK && draftResult != GlassLevel.INPUT_EMPTY) {
        error.setText(Lang.f(GlassLevel.inputErrorKey(draftResult), spec.rangeText));
        error.setVisibility(View.VISIBLE);
        value.setTextColor(ink(R.color.op_danger));
      }
    }

    // v1.2.9: [−] / [Pick] / [+] stepper row — one horizontal row even in a narrow window.
    LinearLayout steps = new LinearLayout(this);
    steps.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
    stp.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    body.addView(steps, stp);
    final java.util.function.IntConsumer stepBy =
        delta -> {
          int next = spec.step.applyAsInt(applied[0], delta);
          if (next != applied[0]) {
            applyValue.accept(next);
          } else {
            // v1.3.1 (PadCTS v1.3.1 parity): at the min/max edge a stepper tap still replaces a
            // pending blank/invalid draft with the applied value and clears the error.
            rememberDraft(spec.draftKey, null);
            clearError.run();
            syncing[0] = true;
            String canon = String.valueOf(applied[0]);
            if (!value.getText().toString().equals(canon)) value.setText(canon);
            syncing[0] = false;
          }
        };
    Button dec = Views.button(steps, "\u2212", () -> stepBy.accept(-1));
    dec.setContentDescription(Lang.f(spec.decKey, labelText));
    Button pick =
        Views.button(
            steps,
            Lang.t("num_pick_btn"),
            () ->
                openNumberPicker(
                    spec,
                    applied[0],
                    picked -> {
                      rememberDraft(spec.draftKey, null);
                      clearError.run();
                      if (picked != applied[0]) {
                        applyValue.accept(picked);
                      } else {
                        syncing[0] = true;
                        String canon = String.valueOf(applied[0]);
                        if (!value.getText().toString().equals(canon)) value.setText(canon);
                        syncing[0] = false;
                      }
                    }));
    pick.setContentDescription(Lang.f("a11y_num_pick", labelText));
    Button inc = Views.button(steps, "+", () -> stepBy.accept(1));
    inc.setContentDescription(Lang.f(spec.incKey, labelText));

    body.addView(error, new LinearLayout.LayoutParams(-1, -2));
    Views.caption(body, spec.caption);
    Views.caption(body, spec.hint);
  }

  /**
   * v1.2.9/v1.3.0 unified numeric field: a {@code min..max} wheel picker dialog for one number
   * field. The wheel's number can be tapped and typed on the keypad (NumberPicker's own editable
   * text); both that field and [OK] use the field's validator, so an out-of-range entry (e.g.
   * 150 for 0–100 %, 41 for 12–40 sp) shows the range error at once and [OK] never applies it
   * until fixed.
   */
  private void openNumberPicker(
      final NumberField spec, int current, java.util.function.IntConsumer onPicked) {
    final int startValue = Math.max(spec.min, Math.min(spec.max, current));
    final Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = Views.dp(this, UiSpec.DIALOG_PADDING);
    box.setPadding(pad, pad, pad, pad);

    TextView title = new TextView(this);
    title.setText(spec.labelText);
    title.setTextSize(Views.TITLE);
    title.setTypeface(Views.medium());
    title.setTextColor(ink(R.color.op_text));
    box.addView(title);

    final NumberPicker picker = new NumberPicker(this);
    picker.setMinValue(spec.min);
    picker.setMaxValue(spec.max);
    picker.setValue(startValue);
    picker.setWrapSelectorWheel(false);
    picker.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
    picker.setContentDescription(
        Lang.f("a11y_num_picker", spec.labelText, spec.label.apply(startValue)));
    LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, Views.dp(this, 168));
    pp.setMargins(0, Views.dp(this, 10), 0, 0);
    box.addView(picker, pp);

    Views.caption(box, Lang.f("num_picker_hint", spec.rangeText));

    final TextView error = new TextView(this);
    error.setTextSize(Views.CAPTION);
    error.setTextColor(ink(R.color.op_danger));
    error.setVisibility(View.GONE);
    error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    box.addView(error, new LinearLayout.LayoutParams(-1, -2));

    // The NumberPicker's own editable number field (platform internal EditText). Typing there is
    // validated live with the same rule, so "150" shows the range error instead of being clamped.
    final EditText input = Views.numberPickerInput(picker);
    if (input != null) {
      input.addTextChangedListener(
          new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
              String raw = s == null ? "" : s.toString();
              int result = spec.validate.applyAsInt(raw);
              if (result == GlassLevel.INPUT_EMPTY) {
                error.setVisibility(View.GONE);
                input.setTextColor(ink(R.color.op_primary));
                return;
              }
              showPickerValidation(
                  result, error, input, result != GlassLevel.INPUT_OK, spec.rangeText);
            }
          });
    }

    LinearLayout column = Views.buttonColumn(box);
    Views.button(column, Lang.t("num_cancel_btn"), dialog::dismiss);
    Button ok = Views.primaryButton(column, Lang.t("num_confirm_btn"), () -> {});
    ok.setOnClickListener(
        v -> {
          int result;
          int picked;
          if (input != null) {
            String raw = input.getText().toString();
            result = spec.validate.applyAsInt(raw);
            picked = spec.valueOf.applyAsInt(raw);
          } else {
            result = GlassLevel.INPUT_OK;
            picked = picker.getValue();
          }
          if (!showPickerValidation(result, error, input, true, spec.rangeText)) {
            Toast.makeText(MainActivity.this, error.getText(), Toast.LENGTH_SHORT).show();
            return; // never apply an empty / out-of-range value
          }
          onPicked.accept(Math.max(spec.min, Math.min(spec.max, picked)));
          dialog.dismiss();
        });

    dialog.setContentView(box);
    Window w = dialog.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
      int width =
          Math.min(
              Views.dp(this, 520),
              getResources().getDisplayMetrics().widthPixels - Views.dp(this, UiSpec.TWO * 2));
      w.setLayout(Math.max(1, width), WindowManager.LayoutParams.WRAP_CONTENT);
    }
    dialog.show();
  }

  /**
   * Shows or clears the picker dialog's range error; returns true when {@code result} is valid.
   * Out-of-range / non-numeric text shows "잘못된 값입니다 (허용 범위: …)." (inline, danger tone)
   * and is never applied; an empty field asks for a value.
   */
  private boolean showPickerValidation(
      int result, TextView error, EditText input, boolean announce, String rangeText) {
    if (result == GlassLevel.INPUT_OK) {
      error.setVisibility(View.GONE);
      if (input != null) input.setTextColor(ink(R.color.op_primary));
      return true;
    }
    String msg = Lang.f(GlassLevel.inputErrorKey(result), rangeText);
    error.setText(msg);
    error.setVisibility(View.VISIBLE);
    if (input != null) input.setTextColor(ink(R.color.op_danger));
    if (announce) error.announceForAccessibility(msg);
    return false;
  }

  private void chooseTheme(String mode) {
    if (working()) return;
    String next = ThemeMode.normalize(mode);
    if (ThemePreference.mode(this).equals(next)) return;
    ThemePreference.setMode(this, next);
    recreate();
  }

  /**
   * v1.2.7/v2.0.2: dock slider live update — only the crystal capsule bar and its selection pill
   * change (cards are never touched). There is no backdrop blur layer any more (blur 0 %).
   */
  private void applyDockPercentLive(int percent) {
    applyGlassPercent(frame, percent, true);
    if (navBar != null) navBar.setDockPercent(percent);
  }

  /** v2.0.2: applies a newly entered compact dock width to the floating bar immediately. */
  private void applyDockWidthLive(int widthDp) {
    if (navBar == null) return;
    int screenWidthDp = getResources().getConfiguration().screenWidthDp;
    int w = Views.dp(this, TabBarMath.clampWidthDp(widthDp, screenWidthDp));
    GlassDock.setDockWidthPx(navBar, w);
  }

  /** v1.2.1: card slider live update — only card surfaces (and the popup) change. */
  private void applyCardPercentLive(int percent) {
    applyGlassPercent(frame, percent, false);
  }

  private static void applyGlassPercent(View v, int percent, boolean dockScope) {
    if (v == null) return;
    Drawable bg = v.getBackground();
    if (bg instanceof LiquidGlassDrawable) {
      LiquidGlassDrawable g = (LiquidGlassDrawable) bg;
      if (g.followsTransparencySlider() && g.isDockSurface() == dockScope) {
        g.setTransparencyPercent(percent);
      }
    }
    if (v instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) v;
      for (int i = 0; i < group.getChildCount(); i++) {
        applyGlassPercent(group.getChildAt(i), percent, dockScope);
      }
    }
  }

  private void buildUpdateCard(LinearLayout body) {
    Views.caption(body, Lang.f("update_current", versionLabel()));

    // v1.2: launch popup toggle (default ON) — on every app launch, check quietly and pop up
    // right away when a newer version exists (same-version "Later" snooze is kept).
    Switch popupSwitch = new Switch(this);
    popupSwitch.setText(Lang.t("update_launch_popup"));
    popupSwitch.setTextSize(Views.BODY);
    popupSwitch.setTextColor(ink(R.color.op_text));
    popupSwitch.setChecked(launchPopup);
    popupSwitch.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    popupSwitch.setOnCheckedChangeListener(
        (btn, checked) -> {
          launchPopup = checked;
          getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE)
              .edit()
              .putBoolean(P_UPDATE_POPUP, checked)
              .apply();
        });
    body.addView(popupSwitch);
    Views.caption(body, Lang.t("update_launch_popup_desc"));

    Switch autoSwitch = new Switch(this);
    autoSwitch.setText(Lang.t("update_auto"));
    autoSwitch.setTextSize(Views.BODY);
    autoSwitch.setTextColor(ink(R.color.op_text));
    autoSwitch.setChecked(autoUpdate);
    autoSwitch.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, Views.dp(this, UiSpec.GROUP_GAP));
    autoSwitch.setOnCheckedChangeListener(
        (btn, checked) -> {
          autoUpdate = checked;
          getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE)
              .edit()
              .putBoolean(P_UPDATE_AUTO, checked)
              .apply();
        });
    body.addView(autoSwitch);

    LinearLayout upRow = Views.actions(body);
    Button checkBtn = Views.button(upRow, Lang.t("update_check_now"), this::onCheckUpdateClick);
    boolean running = updateChecking || updateDownloading;
    checkBtn.setEnabled(!running);
    checkBtn.setAlpha(running ? 0.5f : 1f);
    // v1.3.9: while a download (or its retry pause) runs, [다운로드 취소] interrupts the worker.
    // The download stops at once (InterruptedException in the retry pause), removes its .part
    // and leaves any earlier verified APK untouched.
    if (updateDownloading) {
      Button cancelDownloadBtn =
          Views.button(upRow, Lang.t("update_download_cancel_btn"), this::cancelUpdateDownload);
      cancelDownloadBtn.setContentDescription(Lang.t("update_download_cancel_btn"));
    }
    // A newer release is already known (last check or before): give the install action its own
    // prominent button so dismissing the popup with "Later" never locks the user out of updating.
    // v1.3.23 (SmoothOS v0.6.4 · PadCTS v1.3.25 parity): when a waiting APK cannot be installed
    // (signer mismatch · downgrade · package · minSdk newer than device · same versionCode) the
    // main CTA is replaced by a disabled [설치할 수 없어요] button and the card explains why + the
    // [파일 지우기] hint below.
    final boolean queuedBlocked =
        pendingInstall != null
            && isPendingRegularFile(pendingInstall)
            && InstallCheck.isBlocked(pendingInstallBlockState(pendingInstall));
    if (lastUpdateHadNewer && !lastUpdateTag.isEmpty()) {
      LinearLayout upInstallRow = Views.actions(body);
      if (queuedBlocked) {
        Button blockedBtn =
            Views.primaryButton(
                upInstallRow, Lang.t("update_install_blocked_btn"), () -> {});
        blockedBtn.setEnabled(false);
        blockedBtn.setAlpha(0.45f);
      } else {
        Button installBtn =
            Views.primaryButton(
                upInstallRow,
                Lang.f("update_install_button", lastUpdateTag),
                this::onInstallUpdateClick);
        installBtn.setEnabled(!running);
        installBtn.setAlpha(running ? 0.5f : 1f);
      }
    }

    TextView stateView = new TextView(this);
    stateView.setText(updateStatusText());
    stateView.setTextSize(Views.CAPTION + 1);
    stateView.setTextColor(ink(R.color.op_text_secondary));
    stateView.setLineSpacing(0, 1.15f);
    stateView.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    // v1.3.8 accessibility: the status line changes asynchronously (checking → result).
    stateView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    // v1.3.13 (PadCTS v1.3.15 parity): TalkBack reads this polite live region's contentDescription
    // — pin it to the initial text so the in-place progress text swaps stay silent until a new
    // 10% / 1 MB bucket (or a retry / verify / canceling notice) updates it.
    stateView.setContentDescription(stateView.getText());
    body.addView(stateView);
    // v1.3.11: throttled progress / retry updates write into this view instead of re-rendering.
    updateStateView = stateView;
    // v1.3.12: the horizontal progress bar sits right under the progress row — determinate
    // 0..100 from UpdateProgress.percent, indeterminate while the total is unknown, hidden
    // while there is no in-flight download or it is being cancelled.
    if (updateDownloading && UPDATE_DOWNLOAD.isBusy()) {
      // v1.3.13: the initial progress text is already on this polite live region, so the first
      // announcement waits for the next 10% / 1 MB bucket (downloadAnnounceBucket).
      updateAnnounceBucket = downloadAnnounceBucket();
      updateProgressBar = addUpdateProgressBar(body);
      applyUpdateProgressBar();
    }

    // v1.3.5 (SmoothOS v0.4.5 · PadRemote v0.1.24 cross-patch): the last three check results
    // (success/failure · time — cleaned reason) so a flaky connection is visible at a glance.
    // v1.3.6 (PadCTS v1.3.7 · PadRemote v0.1.25 · PayCal v0.5.2 cross-patch): classified reason
    // lines, a count-checked [기록 비우기] button (clears only the history; the last result and
    // any pending APK stay) and the [진단 복사] / [진단 공유] full-width column.
    // v1.3.9: five records, the recent success-rate line, counted 전체/성공/실패 filter chips
    // (전체 5 · 성공 3 · 실패 2) and each line's elapsed ms.
    final SharedPreferences uiPrefs = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    java.util.List<UpdateHistory.Record> checkHistory = checkHistory();
    java.util.List<DownloadHistory.Record> downloadHistory = downloadHistory();
    // v1.3.16 (PadGuard v0.3.9 · PadCTS v1.3.18 parity): record-area compression — when BOTH the
    // check history and the download history hold 3+ records the two blocks fold into one summary
    // line and a [기록 펼치기] toggle so the update card stays short at 360 dp / 600 dp. The open
    // state lives in the ui prefs (update_records_open) and is dropped once a side falls below 3.
    final boolean recordsCompressible =
        UpdateHistory.recordsCompressible(checkHistory, downloadHistory);
    if (!recordsCompressible && uiPrefs.contains(P_UPDATE_RECORDS_OPEN)) {
      uiPrefs.edit().remove(P_UPDATE_RECORDS_OPEN).apply();
    }
    final boolean recordsExpanded =
        recordsCompressible && safeBoolPref(uiPrefs, P_UPDATE_RECORDS_OPEN, false);
    final boolean recordsCompressed = recordsCompressible && !recordsExpanded;
    if (recordsCompressed) {
      String recordsSummary = UpdateHistory.recordsSummary(checkHistory, downloadHistory);
      if (!recordsSummary.isEmpty()) Views.caption(body, recordsSummary);
      Button recordsToggle =
          Views.button(
              Views.actions(body),
              UpdateHistory.recordsToggleLabel(false),
              () -> {
                uiPrefs.edit().putBoolean(P_UPDATE_RECORDS_OPEN, true).apply();
                if (Tabs.SETTINGS.equals(tab)) render();
              });
      recordsToggle.setContentDescription(
          UpdateHistory.recordsToggleA11y(checkHistory, downloadHistory, false));
    }
    // v1.3.10 audit: an empty history no longer deletes the remembered filter chip — a restored
    // screen-state backup (update_check_history_filter) must survive on a fresh install until the
    // first check fills the history, and [기록 비우기] still clears the filter explicitly.
    // No chips are drawn while the history is empty (the block below is skipped).
    // v1.3.16: while the record area is compressed (both histories 3+), the summary + toggle
    // replace both blocks.
    if (!recordsCompressed && !checkHistory.isEmpty()) {
      Views.caption(body, Lang.f("update_history_title", checkHistory.size()));
      // v1.3.9: recent success rate (최근 5건 중 성공 3건 (60%)) — always over the whole history.
      String historyRate = UpdateHistory.rateLine(checkHistory);
      if (!historyRate.isEmpty()) Views.caption(body, historyRate);
      // v1.3.7: one summary line (success/failure counts + per-reason counts) and a one-line
      // next step for the newest failure (offline · HTTP 403 · timed out).
      String historySummary = UpdateHistory.summaryLine(checkHistory);
      if (!historySummary.isEmpty()) Views.caption(body, historySummary);
      // v1.3.9: 전체/성공/실패 filter chips with counts — kept in the ui prefs across rotation,
      // theme and language changes; they flow onto a second line in a 360 dp window.
      // v1.3.19 (PadCTS v1.3.20 · PadGuard v0.3.12 parity): the selected filter is remembered in
      // the "ui" prefs (update_history_filter) across app restarts; only 전체 · 성공 · 실패 within
      // 16 chars are accepted, the restored value is cleaned at start-up, and all three chips are
      // always drawn so the restored filter is kept even with 0 successes or an empty history.
      final String savedCheckFilter = safeStringPref(uiPrefs, P_UPDATE_HISTORY_FILTER, "");
      final String currentFilter =
          UpdateHistory.effectiveFilter(
              UpdateHistory.sanitizeStoredFilter(savedCheckFilter), checkHistory);
      if (!currentFilter.equals(savedCheckFilter)) {
        uiPrefs.edit().putString(P_UPDATE_HISTORY_FILTER, currentFilter).apply();
      }
      ViewGroup filterRow = Views.chipFlow(this);
      for (String f : UpdateHistory.FILTERS) {
        filterRow.addView(
            Views.filterChip(
                this,
                UpdateHistory.chipLabel(f, checkHistory),
                f.equals(currentFilter),
                () -> {
                  // v1.3.22 (SmoothOS v0.6.3 · PadRemote v0.1.41 parity): tapping the selected
                  // failure-class chip again clears it back to 전체 (base chips keep plain selection).
                  String next = UpdateHistory.toggleSelection(currentFilter, f);
                  if (next.equals(currentFilter)) return;
                  uiPrefs.edit().putString(P_UPDATE_HISTORY_FILTER, next).apply();
                  if (Tabs.SETTINGS.equals(tab)) render();
                }));
      }
      // v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): the five failure-class chips
      // (HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · 그 밖의 실패) follow the three basic chips
      // for classes with records in the newest ten-record window (no orphan zero-count chip).
      for (String f : UpdateHistory.visibleCategoryFilters(checkHistory, currentFilter)) {
        filterRow.addView(
            Views.filterChip(
                this,
                UpdateHistory.chipLabel(f, checkHistory),
                f.equals(currentFilter),
                () -> {
                  // v1.3.22: tapping the selected class chip again clears it back to 전체.
                  String next = UpdateHistory.toggleSelection(currentFilter, f);
                  if (next.equals(currentFilter)) return;
                  uiPrefs.edit().putString(P_UPDATE_HISTORY_FILTER, next).apply();
                  if (Tabs.SETTINGS.equals(tab)) render();
                }));
      }
      LinearLayout.LayoutParams filterParams = new LinearLayout.LayoutParams(-1, -2);
      filterParams.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
      body.addView(filterRow, filterParams);
      // v1.3.11 (PadCTS v1.3.13 parity): one line of the selected filter's own statistics —
      // success rate and average check time in ms (성공률 67% · 평균 412 ms).
      String filterStats = UpdateHistory.filterStatsLine(currentFilter, checkHistory);
      if (!filterStats.isEmpty()) Views.caption(body, filterStats);
      java.util.List<UpdateHistory.Record> shownHistory =
          UpdateHistory.filter(checkHistory, currentFilter);
      if (shownHistory.isEmpty()) {
        Views.caption(body, UpdateHistory.emptyFilterText(currentFilter));
      }
      // v1.3.21 (SmoothOS v0.6.2 · PayCal v0.6.8 parity): the check-history block folds to its
      // newest 5 rows once 6 or more match ([자세히 보기] reveals the rest up to 10). The open
      // state lives in the ui prefs (update_history_open) and is dropped when the block can no
      // longer fold (before v1.3.21 only the update popup folded 3+ rows to the newest one).
      if (!UpdateHistory.collapsible(shownHistory)
          && uiPrefs.contains(P_UPDATE_HISTORY_OPEN)) {
        uiPrefs.edit().remove(P_UPDATE_HISTORY_OPEN).apply();
      }
      final boolean histCollapsible = UpdateHistory.collapsible(shownHistory);
      final boolean histExpanded =
          histCollapsible && safeBoolPref(uiPrefs, P_UPDATE_HISTORY_OPEN, false);
      for (UpdateHistory.Record rec :
          UpdateHistory.visibleRecords(shownHistory, !histCollapsible || histExpanded)) {
        Views.caption(body, "\u2022 " + UpdateHistory.line(rec, formatHistoryTime(rec.atMs)));
      }
      String nextAction = UpdateHistory.nextAction(checkHistory.get(0));
      // v1.3.22 (PadRemote v0.1.41 · PadGuard v0.3.14 · PayCal v0.6.9 parity): when a failure-class
      // filter is chosen the callout shows that class's next step instead of the newest record's.
      String categoryNext = UpdateHistory.categoryNextAction(currentFilter);
      if (!categoryNext.isEmpty()) nextAction = categoryNext;
      // v1.3.9 audit: when the last check failed but its history write did not land, the newest
      // stored record can still be an older success — fall back to the last error so the
      // [다음 행동] callout is not lost.
      if (nextAction.isEmpty() && lastUpdateCheckMs > 0L && !lastUpdateOk) {
        nextAction = UpdateHistory.nextAction(lastUpdateError);
      }
      if (!nextAction.isEmpty()) {
        Views.callout(body, Views.Tone.WARNING, Lang.t("update_next_title"), nextAction);
      }
      LinearLayout historyRow = Views.actions(body);
      if (histCollapsible) {
        Button histToggle =
            Views.button(
                historyRow,
                UpdateHistory.toggleLabel(histExpanded),
                () -> {
                  uiPrefs.edit().putBoolean(P_UPDATE_HISTORY_OPEN, !histExpanded).apply();
                  if (Tabs.SETTINGS.equals(tab)) render();
                });
        histToggle.setContentDescription(UpdateHistory.toggleA11y(shownHistory, histExpanded));
      }
      Button clearHistory =
          Views.button(
              historyRow, Lang.t("update_history_clear_btn"), this::confirmClearCheckHistory);
      clearHistory.setContentDescription(
          Lang.f("update_history_clear_a11y", checkHistory.size()));
    }
    // v1.3.12 (PadCTS v1.3.14 parity): the recent three download outcomes (result · time · file ·
    // reason) with their own [기록 비우기] — independent of the check history, so they stay visible
    // when the last check failed or the check history was cleared. The same lines go into the
    // diagnostics report.
    if (!recordsCompressed && !downloadHistory.isEmpty()) {
      // v1.3.15 (PayCal v0.6.1 · PadCTS v1.3.17 parity): the waiting APK's name, decimal size
      // and SHA-256 prefix are shown in the download detail dialog, and a success row becomes
      // tappable while its verified file is still waiting on disk.
      final String dlPending =
          pendingInstall != null && AppUpdater.isRegularNoFollow(pendingInstall)
              ? pendingInstall.getName()
              : "";
      final long dlPendingSize = dlPending.isEmpty() ? 0L : pendingApkSizeBytes(dlPending);
      final String dlPendingSha = dlPending.isEmpty() ? "" : pendingApkSha;
      final boolean dlHasPending = !dlPending.isEmpty();
      // v1.3.17 (PadCTS v1.3.19 · PayCal v0.6.3 parity): the success detail also names the waiting
      // APK's signing-key fingerprint and whether it matches the installed app (7-argument
      // detailMessage). Both come from refreshPendingSummary's cached archive read.
      final String dlPendingFp = dlPending.isEmpty() ? "" : pendingApkSignerFp;
      final int dlSignerState = dlPending.isEmpty() ? AppUpdater.SIGNER_UNKNOWN : pendingApkSigner;
      // v1.3.23 (PadGuard v0.3.15 · NextStop v0.1.42 parity): the detail/copy body also names the
      // waiting APK's versionCode · minSdk and any pre-install notice (9-argument detailMessage).
      final String dlPendingMetaInfo =
          dlPending.isEmpty() || pendingApkMeta == null
              ? ""
              : DownloadHistory.pendingMetaInfoLine(
                  pendingApkMeta.versionCode, pendingApkMeta.minSdk);
      final String dlPendingCompat =
          dlPending.isEmpty() || pendingApkMeta == null
              ? ""
              : UpdateHistory.pendingCompatNotice(
                  pendingApkMeta.minSdk,
                  pendingApkMeta.versionCode,
                  Build.VERSION.SDK_INT,
                  installedVersionCode());
      // v1.3.17 (PadCTS v1.3.19 parity): failure-class filter chips with count badges (전체 ·
      // 성공 · HTTP 403 · 시간 초과 · 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족). A remembered
      // failure-class filter whose records have all rotated out falls back to 전체 so a new record
      // is never hidden; a stale v1.3.16 "fail" value is rewritten to 전체 as well.
      final String savedDlFilter = safeStringPref(uiPrefs, P_UPDATE_DL_FILTER, "");
      final String currentDlFilter =
          DownloadHistory.effectiveFilter(
              DownloadHistory.sanitizeStoredFilter(savedDlFilter), downloadHistory);
      if (!savedDlFilter.isEmpty() && !savedDlFilter.equals(currentDlFilter)) {
        uiPrefs.edit().putString(P_UPDATE_DL_FILTER, currentDlFilter).apply();
      }
      Views.caption(body, DownloadHistory.filteredTitle(currentDlFilter, downloadHistory));
      ViewGroup dlFilterRow = Views.chipFlow(this);
      for (String f : DownloadHistory.visibleFilters(downloadHistory, currentDlFilter)) {
        dlFilterRow.addView(
            Views.filterChip(
                this,
                DownloadHistory.chipLabel(f, downloadHistory),
                f.equals(currentDlFilter),
                () -> {
                  // v1.3.22 (SmoothOS v0.6.3 · PadRemote v0.1.41 parity): tapping the selected
                  // download failure-class chip again clears it back to 전체 (전체 · 성공 keep
                  // their plain selection).
                  String next = DownloadHistory.toggleSelection(currentDlFilter, f);
                  if (next.equals(currentDlFilter)) return;
                  uiPrefs.edit().putString(P_UPDATE_DL_FILTER, next).apply();
                  if (Tabs.SETTINGS.equals(tab)) render();
                }));
      }
      LinearLayout.LayoutParams dlFilterParams = new LinearLayout.LayoutParams(-1, -2);
      dlFilterParams.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
      body.addView(dlFilterRow, dlFilterParams);
      java.util.List<DownloadHistory.Record> shownDownloads =
          DownloadHistory.filter(downloadHistory, currentDlFilter);
      if (shownDownloads.isEmpty()) {
        String emptyFilter = DownloadHistory.emptyFilterText(currentDlFilter);
        if (!emptyFilter.isEmpty()) Views.caption(body, emptyFilter);
      }
      // v1.3.20 (PadCTS v1.3.22 parity): the 10-record window folds the download block to the
      // newest 5 rows by default once more than 5 match ([자세히 보기] reveals the rest up to
      // 10). The open state lives in the ui prefs (update_dl_history_open) and is dropped when
      // the block can no longer fold.
      if (!DownloadHistory.collapsible(shownDownloads)
          && uiPrefs.contains(P_UPDATE_DL_HISTORY_OPEN)) {
        uiPrefs.edit().remove(P_UPDATE_DL_HISTORY_OPEN).apply();
      }
      final boolean dlCollapsible = DownloadHistory.collapsible(shownDownloads);
      final boolean dlExpanded =
          dlCollapsible && safeBoolPref(uiPrefs, P_UPDATE_DL_HISTORY_OPEN, false);
      java.util.List<DownloadHistory.Record> visibleDownloads =
          DownloadHistory.visibleRecords(shownDownloads, !dlCollapsible || dlExpanded);
      // v1.3.14 (PadCTS v1.3.16 parity): one line of recent download statistics right under the
      // history title — recalculated for the selected filter (v1.3.17).
      String dlStats = DownloadHistory.statsLine(shownDownloads);
      if (!dlStats.isEmpty()) Views.caption(body, dlStats);
      // v1.3.16 (PadCTS v1.3.18 parity): per-outcome counts — 성공 1 · 취소 1 · 실패 1 · 체크섬 파일 손상 ×1.
      String dlCounts = DownloadHistory.countsLine(shownDownloads);
      if (!dlCounts.isEmpty()) Views.caption(body, dlCounts);
      for (DownloadHistory.Record dlRec : visibleDownloads) {
        final String dlTime = formatHistoryTime(dlRec.atMs);
        // v1.3.15 audit (PadGuard v0.3.8 parity): a record with no readable time produces no
        // line — skip it instead of drawing an empty bullet row.
        final String dlText = DownloadHistory.line(dlRec, dlTime);
        if (dlText.isEmpty()) continue;
        final String dlLine = "\u2022 " + dlText;
        if (DownloadHistory.detailOpenable(dlRec, dlHasPending)) {
          // v1.3.13 (PadCTS v1.3.15 parity): tapping a failed download row (48 dp, TalkBack)
          // opens the detail dialog with the masked full reason, elapsed ms and [다시 다운로드].
          // v1.3.14 (PadCTS v1.3.16 parity): long-pressing the same row copies the masked detail.
          // v1.3.15 (PayCal v0.6.1 parity): a success row with a waiting APK opens the pending
          // file info (name · decimal size · SHA-256 prefix) with [파일 지우기].
          // v1.3.17: both carry the waiting APK's signing-key line (7-argument detailMessage).
          Views.detailRow(
              body,
              dlLine,
              DownloadHistory.rowA11y(dlRec, dlTime, dlHasPending),
              () -> showDownloadHistoryDetail(dlRec, dlTime, dlPending),
              () ->
                  copyDownloadDetail(
                      DownloadHistory.detailMessage(
                          dlRec,
                          dlTime,
                          dlPending,
                          dlPendingSize,
                          dlPendingSha,
                          dlPendingFp,
                          dlSignerState,
                          dlPendingMetaInfo,
                          dlPendingCompat)));
        } else {
          Views.caption(body, dlLine);
        }
      }
      LinearLayout dlRow = Views.actions(body);
      if (dlCollapsible) {
        Button dlToggle =
            Views.button(
                dlRow,
                DownloadHistory.toggleLabel(dlExpanded),
                () -> {
                  uiPrefs.edit().putBoolean(P_UPDATE_DL_HISTORY_OPEN, !dlExpanded).apply();
                  if (Tabs.SETTINGS.equals(tab)) render();
                });
        dlToggle.setContentDescription(
            DownloadHistory.toggleA11y(shownDownloads, dlExpanded));
      }
      Button clearDownloads =
          Views.button(
              dlRow, Lang.t("update_history_clear_btn"), this::confirmClearDownloadHistory);
      clearDownloads.setContentDescription(
          Lang.f("update_dl_history_clear_a11y", downloadHistory.size()));
    }
    if (recordsCompressible && recordsExpanded) {
      // v1.3.16: the expanded record area folds back into the one-line summary.
      Button recordsCollapse =
          Views.button(
              Views.actions(body),
              UpdateHistory.recordsToggleLabel(true),
              () -> {
                uiPrefs.edit().putBoolean(P_UPDATE_RECORDS_OPEN, false).apply();
                if (Tabs.SETTINGS.equals(tab)) render();
              });
      recordsCollapse.setContentDescription(
          UpdateHistory.recordsToggleA11y(checkHistory, downloadHistory, true));
    }
    // v1.3.6: [진단 복사] (honest success/failure toast) and [진단 공유] (ACTION_SEND, no new
    // permission; clipboard fallback when no share sheet opens) use the same report text.
    // v1.3.6 budget: a 600 dp 2-up row left 208 dp of text per button and the Russian/Thai
    // labels ("Поделиться диагностикой" 241 dp, "копировать диагностику" 224 dp at 1.15×) wrapped,
    // so the buttons use the full-width column (same rule as the v1.3.4 guide links).
    // v1.3.16: drawn outside the record-area compression gate so diagnostics stay reachable
    // while the two record blocks are folded into the summary line. [기록 요약] opens the unified
    // check + download summary dialog with [복사] · [공유].
    if (!checkHistory.isEmpty() || !downloadHistory.isEmpty()) {
      Button summaryBtn =
          Views.button(
              Views.actions(body), Lang.t("update_summary_btn"), this::showUpdateSummaryDialog);
      summaryBtn.setContentDescription(Lang.t("update_summary_btn_a11y"));
    }
    LinearLayout diagColumn = Views.buttonColumn(body);
    Button diagCopy =
        Views.button(diagColumn, Lang.t("update_diag_copy_btn"), this::copyUpdateDiagnostics);
    diagCopy.setContentDescription(Lang.t("update_diag_copy_a11y"));
    Button diagShare =
        Views.button(diagColumn, Lang.t("update_diag_share_btn"), this::shareUpdateDiagnostics);
    diagShare.setContentDescription(Lang.t("update_diag_share_a11y"));

    // v1.3.4 audit + v1.3.5 (PadCTS v1.3.6 cross-patch): pref hygiene — the remembered
    // release-notes toggle and its version marker only mean something while a newer release is
    // known. Once that release is installed (no newer version), both are dropped so the next
    // release starts collapsed again; a different release clears the previous expand state.
    if (!(lastUpdateHadNewer && !lastUpdateTag.isEmpty())) {
      clearNotesToggle(uiPrefs);
      notesExpanded = false;
    } else {
      syncNotesVersion(uiPrefs, lastUpdateTag);
      // v1.3.5 audit: the field may still hold the previous release's expanded state (a manual
      // check found a newer tag without a recreate); re-read so the card follows the cleaned pref.
      notesExpanded = safeBoolPref(uiPrefs, P_UPDATE_NOTES_OPEN, false);
    }

    // v1.3.2: release notes of the known newer release — collapsed to the summary and expanded
    // on request (expanded state is kept in prefs across re-renders, recreates and language
    // switches) + the installed app's short signing-key fingerprint (first 8…last 6 hex).
    if (lastUpdateHadNewer && !lastUpdateTag.isEmpty()) {
      String notesBody = latestNotesBody;
      String notesSummary = AppUpdater.summarizeNotes(notesBody, AppUpdater.MAX_NOTES_LINES);
      if (!notesSummary.isEmpty()) {
        final boolean collapsible = AppUpdater.notesCollapsible(notesBody);
        final boolean expanded = collapsible && notesExpanded;
        Views.body(body, expanded ? AppUpdater.notesFull(notesBody) : notesSummary);
        if (collapsible) {
          Views.button(
              Views.actions(body),
              Lang.t(expanded ? "update_notes_less" : "update_notes_more"),
              () -> {
                notesExpanded = !expanded;
                getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(P_UPDATE_NOTES_OPEN, notesExpanded)
                    .apply();
                if (Tabs.SETTINGS.equals(tab)) render();
              });
        }
      }
      if (!installedSignerFp.isEmpty()) {
        Views.caption(body, Lang.f("update_signer_fingerprint", installedSignerFp));
      }
    }

    // v1.3.4 audit + v1.3.5: with no verified pending APK (or no 64-hex digest) there is no
    // SHA-256 toggle on the card, so the open state and its APK marker are removed; a different
    // pending APK file clears the previous file's open state before the toggle is drawn.
    final SharedPreferences shaPrefs = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    boolean hasVerifiedPending =
        pendingInstall != null
            && isPendingRegularFile(pendingInstall)
            && AppUpdater.isSha256Hex(pendingApkSha);
    if (!hasVerifiedPending) {
      clearShaToggle(shaPrefs);
    } else {
      syncShaApk(shaPrefs, pendingInstall.getName());
    }

    // v1.2.9: pending-APK install summary — the verified file's SHA-256 (short) and whether its
    // signing certificate matches the installed app.
    if (pendingInstall != null && isPendingRegularFile(pendingInstall)) {
      Views.caption(body, Lang.f("update_pending_apk", pendingInstall.getName()));
      // v1.3.3: manifest metadata of the verified pending APK (version, version code, minSdk,
      // decimal size) read off the UI thread; the plain size caption is the fallback when the
      // archive metadata could not be parsed. v1.3.1: decimal APK size (KB/MB only).
      // v1.3.23 (SmoothOS v0.6.4 · PadCTS v1.3.25 parity): the manifest metadata warns beforehand
      // when its minSdk is newer than this device or its versionCode equals the installed app.
      final String pendingCompat =
          pendingApkMeta == null
              ? ""
              : UpdateHistory.pendingCompatNotice(
                  pendingApkMeta.minSdk,
                  pendingApkMeta.versionCode,
                  Build.VERSION.SDK_INT,
                  installedVersionCode());
      if (pendingApkMeta != null) {
        Views.caption(body, pendingMetaCaption(pendingApkMeta));
        if (!pendingCompat.isEmpty()) Views.caption(body, pendingCompat);
      } else {
        Views.caption(body, Lang.f("update_apk_size", AppUpdater.formatBytes(pendingInstall.length())));
      }
      // v1.3.3 audit (PadCTS v1.3.4 cross-patch): only a strict 64-hex digest may be shown as
      // "SHA-256 matches" — an empty, old-format or damaged value is never printed as verified.
      if (AppUpdater.isSha256Hex(pendingApkSha)) {
        Views.caption(
            body,
            Lang.f(
                "update_install_summary",
                AppUpdater.shortSha(pendingApkSha),
                Lang.t(AppUpdater.signerSummaryKey(pendingApkSigner))));
        // v1.3.3 (PadCTS v1.3.4 · PayCal v0.4.8 · PadRemote v0.1.22 cross-patch): the 64-hex
        // SHA-256 is long, so the caption shows the short form by default and the full digest
        // sits behind [Show full SHA-256]; the open state lives in the ui prefs.
        final boolean shaOpen = safeBoolPref(shaPrefs, P_UPDATE_SHA_OPEN, false);
        Views.caption(
            body, Lang.f("update_sha_ok_caption", shaOpen ? pendingApkSha : AppUpdater.shortSha(pendingApkSha)));
        Views.button(
            Views.actions(body),
            Lang.t(shaOpen ? "update_sha_less" : "update_sha_more"),
            () -> {
              shaPrefs.edit().putBoolean(P_UPDATE_SHA_OPEN, !shaOpen).apply();
              if (Tabs.SETTINGS.equals(tab)) render();
            });
      }
      // v1.3.2: short signing-key fingerprint of the verified pending APK.
      if (!pendingApkSignerFp.isEmpty()) {
        Views.caption(body, Lang.f("update_pending_signer_fingerprint", pendingApkSignerFp));
      }
      // v1.3.23 (SmoothOS v0.6.4 · PadCTS v1.3.25 parity): a blocked waiting APK is explained up
      // front — the same single decision as the disabled CTA — and points at [파일 지우기] below.
      final String pendingBlock = pendingInstallBlockState(pendingInstall);
      if (InstallCheck.isBlocked(pendingBlock)) {
        // v1.3.24: one shared reason sentence for the card · popup · blocked dialog.
        String blockWhy = pendingBlockReasonText(pendingBlock, pendingInstall);
        Views.callout(
            body,
            Views.Tone.WARNING,
            Lang.t("update_blocked_title"),
            blockWhy + "\n" + Lang.t("update_pending_delete_hint"));
      }
      // v1.3.15 (PayCal v0.6.1 · PadCTS v1.3.17 parity): remove the waiting update file right
      // from the card — refuses while a download runs, deletes only the link for a symbolic link
      // and clears the pending prefs.
      LinearLayout delPendingRow = Views.actions(body);
      Button deletePendingBtn =
          Views.button(delPendingRow, Lang.t("update_dl_delete_btn"), this::confirmDeletePendingApk);
      deletePendingBtn.setContentDescription(Lang.t("update_dl_delete_a11y"));
    } else if (pendingRelease != null && pendingRelease.apkSize > 0L) {
      // v1.3.1: the release API reports the APK size — shown in decimal KB/MB before download.
      Views.caption(body, Lang.f("update_apk_size", AppUpdater.formatBytes(pendingRelease.apkSize)));
    }

    // v1.3.23 (NextStop v0.1.42 · PadGuard v0.3.15 · SmoothOS v0.6.4 parity): storage cleanup —
    // the waiting update file and stale .idsig/.part leftovers in cache/updates in decimal KB/MB,
    // with a one-tap cleanup (NOFOLLOW · directory safe) that refuses while a download runs.
    final File storageDir = new File(getCacheDir(), "updates");
    final String storagePending =
        pendingInstall != null && isPendingRegularFile(pendingInstall) ? pendingInstall.getName() : "";
    final long storagePendingBytes = storagePending.isEmpty() ? 0L : Math.max(0L, pendingInstall.length());
    final java.util.List<UpdateStorage.Leftover> storageLeftovers =
        UpdateStorage.scan(storageDir, storagePending, System.currentTimeMillis());
    final int storageLeftoverCount = storageLeftovers.size();
    final long storageLeftoverBytes = UpdateStorage.totalBytes(storageLeftovers);
    String storageLine =
        UpdateStorage.spaceLine(
            !storagePending.isEmpty(), storagePendingBytes, storageLeftoverCount, storageLeftoverBytes);
    if (!storageLine.isEmpty()) Views.caption(body, storageLine);
    if (storageLeftoverCount > 0) {
      Button cleanStorageBtn =
          Views.button(
              Views.actions(body),
              Lang.t("update_storage_clean_btn"),
              this::cleanStaleUpdateFiles);
      cleanStorageBtn.setContentDescription(
          UpdateStorage.cleanButtonA11y(storageLeftoverCount, storageLeftoverBytes));
      boolean storageBusy = running || UPDATE_DOWNLOAD.isBusy();
      cleanStorageBtn.setEnabled(!storageBusy);
      cleanStorageBtn.setAlpha(storageBusy ? 0.45f : 1f);
    }

    // v1.2.9: the verified release page — the checked release's html_url when it passes the
    // update-metadata validation, else this repository's fixed https latest-releases page.
    final String releasePage = AppUpdater.releasePageUrl(lastUpdatePageUrl);
    if (Guide.isWebUrl(releasePage)) {
      // v1.3.3 (PadCTS v1.3.4 · PayCal v0.4.8 · PadRemote v0.1.22 cross-patch): [Open release
      // page] keeps its own full-width action row and [Copy address] · [Share] share a second
      // row. Three buttons in one 600 dp tablet row left ~130 dp of text each (cut at 1.15×
      // font); two rows keep every label readable at 600 dp and 360 dp.
      LinearLayout pageRow = Views.actions(body);
      Views.button(pageRow, Lang.t("update_open_release_page"), () -> openUrl(releasePage));
      LinearLayout linkRow = Views.actions(body);
      Views.button(linkRow, Lang.t("update_copy_url_btn"), () -> copyReleasePage(releasePage));
      Views.button(linkRow, Lang.t("update_share_btn"), () -> shareReleasePage(releasePage));
    }
  }

  /** v1.3.3: copies the verified release page address; refuses anything the page rule rejects. */
  private void copyReleasePage(String url) {
    if (!AppUpdater.isAllowedReleasePageUrl(url)) return;
    boolean copied = copyToClipboard(url);
    Toast.makeText(
            this,
            Lang.t(copied ? "update_url_copied_toast" : "copy_failed_toast"),
            Toast.LENGTH_LONG)
        .show();
  }

  /**
   * v1.3.3 (PadCTS v1.3.4 · PayCal v0.4.8 · PadRemote v0.1.22 cross-patch): shares the verified
   * release page address with another app (ACTION_SEND chooser). Re-checks the release-page rule
   * first; when no share target can be opened the address is copied to the clipboard instead.
   */
  private void shareReleasePage(String url) {
    if (!AppUpdater.isAllowedReleasePageUrl(url)) return;
    try {
      Intent send = new Intent(Intent.ACTION_SEND);
      send.setType("text/plain");
      send.putExtra(Intent.EXTRA_TEXT, url);
      startActivity(Intent.createChooser(send, Lang.t("update_share_chooser")));
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(url);
      Toast.makeText(
              this,
              Lang.t(copied ? "update_url_copied_toast" : "copy_failed_toast"),
              Toast.LENGTH_LONG)
          .show();
    }
  }

  /**
   * v1.3.3 (PadCTS v1.3.0 · PayCal v0.4.6 parity): reads the pending APK's manifest metadata
   * (version name, version code, minSdk) with PackageManager plus its byte size. Runs on the
   * worker thread (refreshPendingSummary) so parsing the archive never blocks the UI thread.
   * Fields the platform could not parse stay 0 / "" instead of being guessed.
   * v1.3.18: takes the PackageInfo that {@link #readPendingArchive(File)} read ONCE (signing key
   * and manifest metadata share one getPackageArchiveInfo result) and returns the cached value
   * type {@link AppUpdater.PendingMeta}.
   */
  private AppUpdater.PendingMeta pendingMeta(
      android.content.pm.PackageInfo archive, long sizeBytes) {
    int minSdk = 0;
    long code = 0L;
    String versionName = "";
    if (archive != null) {
      try {
        if (archive.applicationInfo != null) minSdk = archive.applicationInfo.minSdkVersion;
        code = archive.getLongVersionCode();
        versionName = archive.versionName == null ? "" : archive.versionName.trim();
      } catch (RuntimeException ignored) {
      }
    }
    return new AppUpdater.PendingMeta(minSdk, code, versionName, sizeBytes);
  }

  /** v1.3.3: one caption for the pending APK metadata (unknown fields show "?"). */
  private String pendingMetaCaption(AppUpdater.PendingMeta meta) {
    if (meta == null) return "";
    String vName = meta.versionName.isEmpty() ? "?" : "v" + meta.versionName;
    String codeText = meta.versionCode > 0L ? String.valueOf(meta.versionCode) : "?";
    String minText = meta.minSdk > 0 ? String.valueOf(meta.minSdk) : "?";
    return Lang.f(
        "update_pending_meta",
        vName,
        codeText,
        minText,
        AppUpdater.formatBytes(meta.sizeBytes));
  }

  /**
   * v1.3.18: the single PackageManager archive read of the waiting APK shared by the signing-key
   * fingerprint, the signer match state and the manifest metadata — exactly ONE
   * getPackageArchiveInfo call per fresh waiting file instead of three.
   */
  private static final class PendingArchive {
    final String fingerprint;
    final int signerState;
    final AppUpdater.PendingMeta meta;
    /** v1.3.19: package name · signing history · version code from the same single read. */
    final AppUpdater.InstallArchive install;

    PendingArchive(
        String fingerprint,
        int signerState,
        AppUpdater.PendingMeta meta,
        AppUpdater.InstallArchive install) {
      this.fingerprint = fingerprint == null ? "" : fingerprint;
      this.signerState = signerState;
      this.meta = meta;
      this.install = install;
    }
  }

  /**
   * v1.3.18: reads the waiting APK archive once — PackageManager.getPackageArchiveInfo with
   * GET_SIGNING_CERTIFICATES — and derives the short signing-key fingerprint
   * ({@link #archiveSignerFingerprint(android.content.pm.PackageInfo)}), the signer match state
   * ({@link #signerStateFor(android.content.pm.PackageInfo)}) and the manifest metadata
   * ({@link #pendingMeta(android.content.pm.PackageInfo, long)}) from that one result. A symbolic
   * link, directory or special file is never handed to PackageManager (null).
   * v1.3.19: the same read also yields the install-compatibility fields (package name · signing
   * history fingerprints · version code) for {@link #installCompatibility(File)} — this is the
   * only getPackageArchiveInfo call in the app.
   */
  private PendingArchive readPendingArchive(File apk) {
    if (apk == null || AppUpdater.isSymlink(apk) || !AppUpdater.isRegularNoFollow(apk)) return null;
    long size = Math.max(0L, apk.length());
    android.content.pm.PackageInfo archive = null;
    try {
      PackageManager pm = getPackageManager();
      if (Build.VERSION.SDK_INT >= 33) {
        archive =
            pm.getPackageArchiveInfo(
                apk.getAbsolutePath(),
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES));
      } else {
        archive =
            pm.getPackageArchiveInfo(
                apk.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
      }
    } catch (RuntimeException ignored) {
    }
    String archivePkg = "";
    String archiveSigners = "";
    long archiveCode = 0L;
    if (archive != null) {
      try {
        archivePkg = archive.packageName == null ? "" : archive.packageName;
        archiveSigners = signerFingerprints(archive);
        archiveCode = archive.getLongVersionCode();
      } catch (RuntimeException ignored) {
      }
    }
    return new PendingArchive(
        archiveSignerFingerprint(archive),
        signerStateFor(archive),
        pendingMeta(archive, size),
        new AppUpdater.InstallArchive(archivePkg, archiveSigners, archiveCode));
  }

  /**
   * v1.2.9: hashes the APK waiting for the install permission and compares its signing
   * certificate with the installed app off the main thread; the update card shows the summary.
   * v1.3.18: the signer fingerprint/state and the manifest metadata come from ONE archive read
   * ({@link #readPendingArchive(File)}) and each is reused from its own path · size · mtime cache
   * (SignerCache · PendingMetaCache) while the file is unchanged.
   */
  private void refreshPendingSummary() {
    final File apk = pendingInstall;
    // v1.3.16 audit (PadCTS v1.3.18 parity): a symbolic link, directory or special file named
    // like the waiting APK is never hashed for the summary.
    if (apk == null || AppUpdater.isSymlink(apk) || !AppUpdater.isRegularNoFollow(apk)) {
      pendingApkSha = "";
      pendingApkSignerFp = "";
      pendingApkSigner = AppUpdater.SIGNER_UNKNOWN;
      pendingApkMeta = null;
      // v1.3.16: no waiting APK — drop the cached digest too.
      pendingDigestCache.clear();
      // v1.3.17: …and the cached signer fingerprint / state.
      pendingSignerCache.clear();
      // v1.3.18: …and the cached manifest metadata.
      pendingMetaCache.clear();
      // v1.3.19: …and the cached install-compatibility fields.
      pendingInstallCache.clear();
      // v1.3.4 audit + v1.3.5: no pending APK means no full-SHA toggle — drop its remembered
      // open state and APK marker.
      clearShaToggle(getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE));
      return;
    }
    worker.submit(
        () -> {
          // v1.3.16 (PayCal v0.6.3 · SmoothOS v0.5.7 parity): the digest cache reuses the previous
          // SHA-256 while path · byte size · modified time are unchanged — no re-hash per render.
          // It never follows a symbolic link and accepts only a strict 64-hex digest.
          final String fSha = pendingDigestCache.digest(apk);
          // v1.3.17 (PadCTS v1.3.19 · PayCal v0.6.3 parity): the fingerprint and signer match
          // state come from the cache while the pending file (path · size · mtime) is unchanged;
          // only a fresh file reads the archive through PackageManager again.
          // v1.3.18: the same fresh read (ONE getPackageArchiveInfo) now also yields the manifest
          // metadata, and the PendingMetaCache reuses it on every later render.
          final int signer;
          final String signerFp;
          final AppUpdater.PendingMeta meta;
          final boolean signerHit = pendingSignerCache.matches(apk);
          final boolean metaHit = pendingMetaCache.matches(apk);
          // v1.3.19: the install-compatibility fields share the same single read and cache.
          final boolean installHit = pendingInstallCache.matches(apk);
          if (signerHit && metaHit && installHit && pendingMetaCache.meta() != null) {
            signer = pendingSignerCache.state();
            signerFp = pendingSignerCache.fingerprint();
            meta = pendingMetaCache.meta();
          } else {
            final PendingArchive archive = readPendingArchive(apk);
            if (signerHit) {
              signer = pendingSignerCache.state();
              signerFp = pendingSignerCache.fingerprint();
            } else if (archive != null) {
              signer = archive.signerState;
              signerFp = archive.fingerprint;
              pendingSignerCache.store(apk, signerFp, signer);
            } else {
              signer = AppUpdater.SIGNER_UNKNOWN;
              signerFp = "";
            }
            if (metaHit && pendingMetaCache.meta() != null) {
              meta = pendingMetaCache.meta();
            } else {
              meta = archive == null ? null : archive.meta;
              pendingMetaCache.store(apk, meta);
            }
            if (!installHit && archive != null) {
              pendingInstallCache.store(apk, archive.install);
            }
          }
          // v1.3.3: manifest metadata is parsed on the worker thread (never on the UI thread) and
          // shown on both the update card and the update popup.
          postUi(
              () -> {
                if (pendingInstall != apk) return;
                pendingApkSha = fSha;
                pendingApkSigner = signer;
                pendingApkSignerFp = signerFp;
                pendingApkMeta = meta;
                if (Tabs.SETTINGS.equals(tab)) render();
              });
        });
  }

  /**
   * v1.3.2: keeps the stored release notes bounded (the card's expanded view caps display at
   * AppUpdater.NOTES_FULL_MAX_CHARS = 4000 characters).
   */
  private static String boundedNotes(String body) {
    if (body == null) return "";
    if (body.length() <= 8000) return body;
    // v2.0.0 audit: never cut an emoji / supplementary character's surrogate pair in half at the
    // 8,000-character bound (same rule as Diagnostics.clip and buildNotes) — a lone high
    // surrogate cannot be stored cleanly in the prefs XML and came back as '?'.
    int end = 8000;
    if (Character.isHighSurrogate(body.charAt(end - 1))) end--;
    return body.substring(0, end);
  }

  /**
   * v1.3.2: records a failed release check (time, last_ok=false, reason) from the worker thread
   * without touching activity fields — SharedPreferences edits are thread-safe and the next
   * launch's loadUpdateState picks the stamp up.
   */
  private void recordCheckFailure(final String error) {
    final String reason = Diagnostics.clip(error == null ? "" : error, 300);
    // v1.3.6 audit: a prefs failure (restricted ROM, disk full, ClassCastException) must never
    // abort the check worker before UPDATE_CHECK.complete() — that left the update check slot
    // busy forever and every later [check now] / [install] tap was ignored.
    try {
      getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE)
          .edit()
          .putLong(P_UPDATE_LAST_MS, System.currentTimeMillis())
          .putBoolean(P_UPDATE_LAST_OK, false)
          .putString(P_UPDATE_LAST_ERROR, reason)
          .apply();
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v1.3.5 (SmoothOS v0.4.5 · PadRemote v0.1.24 cross-patch): the last three update-check
   * results read from prefs (newest first, at most 3; damaged value = empty list).
   */
  private java.util.List<UpdateHistory.Record> checkHistory() {
    SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    return UpdateHistory.parse(safeStringPref(p, P_UPDATE_HISTORY, ""));
  }

  /**
   * v1.3.5: appends one finished check to the stored history (worker or main thread; SharedPrefs
   * edits are thread-safe and a prefs failure never throws).
   */
  private void recordCheckHistory(boolean ok, long atMs, String error) {
    recordCheckHistory(ok, atMs, error, 0L);
  }

  /** v1.3.9: the same append with the check's elapsed time in milliseconds (stored as "ms"). */
  private void recordCheckHistory(boolean ok, long atMs, String error, long elapsedMs) {
    try {
      // v1.3.19 audit: the same lock clearCheckHistory holds — a check finishing at the moment
      // of [기록 비우기] can no longer write its pre-clear list back over the clear.
      synchronized (CHECK_HISTORY_LOCK) {
        SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
        String updated =
            UpdateHistory.append(
                safeStringPref(p, P_UPDATE_HISTORY, ""), ok, atMs, ok ? "" : error, elapsedMs);
        if (!updated.isEmpty()) p.edit().putString(P_UPDATE_HISTORY, updated).apply();
      }
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v1.3.6 (PadCTS v1.3.7 · PadRemote v0.1.25 cross-patch): [기록 비우기] — removes only the
   * stored check history. The last check result, the remembered newer release and any pending
   * APK stay exactly as they are.
   */
  private int clearCheckHistory() {
    int cleared = 0;
    try {
      // v1.3.19 audit: the same CHECK_HISTORY_LOCK the check worker holds, and the remembered
      // check filter (update_history_filter) resets to 전체 instead of being left behind.
      // v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): keep the cleared raw JSON and count in
      // memory under the same lock so [되돌리기] can restore exactly what was deleted once.
      synchronized (CHECK_HISTORY_LOCK) {
        SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
        String raw = safeStringPref(p, P_UPDATE_HISTORY, "");
        java.util.List<UpdateHistory.Record> list = UpdateHistory.parse(raw);
        clearedCheckSnapshot = list.isEmpty() ? "" : raw;
        clearedCheckCount = list.size();
        cleared = clearedCheckCount;
        p.edit()
            .remove(P_UPDATE_HISTORY)
            // v1.3.9: clearing the history also resets the 전체/성공/실패 filter chip.
            .putString(P_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL)
            // v1.3.11: and the popup's history collapse state (the next history starts collapsed).
            .remove(P_UPDATE_HISTORY_OPEN)
            .apply();
      }
    } catch (RuntimeException ignored) {
    }
    return cleared;
  }

  /**
   * v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): restores the check history cleared just now
   * — exactly once. The snapshot is consumed on the first call whether it succeeds or not. If a
   * new check landed in between (the stored history is no longer empty) nothing is overwritten
   * and 0 is returned; otherwise the cleared raw JSON goes back as it was and the restored count
   * is returned.
   */
  private int undoClearCheckHistory() {
    synchronized (CHECK_HISTORY_LOCK) {
      String snapshot = clearedCheckSnapshot;
      int count = clearedCheckCount;
      clearedCheckSnapshot = "";
      clearedCheckCount = 0;
      if (snapshot.isEmpty() || count <= 0) return 0;
      try {
        SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
        if (!UpdateHistory.parse(safeStringPref(p, P_UPDATE_HISTORY, "")).isEmpty()) return 0;
        p.edit().putString(P_UPDATE_HISTORY, snapshot).apply();
        return UpdateHistory.parse(snapshot).size();
      } catch (RuntimeException ignored) {
        return 0;
      }
    }
  }

  /** v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): the one-shot [되돌리기] dialog right after clearing the check history. */
  private void showCheckHistoryUndoDialog(final int cleared) {
    if (isDestroyed() || isFinishing() || cleared <= 0) return;
    // v1.3.22 (PadGuard v0.3.14 parity): a recreated screen shows this confirmation again; any
    // dismissal (button, back key, outside tap) clears the remembered kind through the hook.
    dialogDismissHook = () -> undoDialogKind = "";
    AlertDialog dialog =
        new AlertDialog.Builder(this)
            .setTitle(UpdateHistory.clearUndoTitle())
            .setMessage(UpdateHistory.clearUndoBody(cleared))
            .setNegativeButton(Lang.t("update_detail_close"), null)
            .setPositiveButton(
                Lang.t("update_undo_btn"),
                (d, w) -> {
                  int restored = undoClearCheckHistory();
                  Toast.makeText(
                          this,
                          restored > 0
                              ? UpdateHistory.undoDoneToast(restored)
                              : UpdateHistory.undoNoneToast(),
                          Toast.LENGTH_SHORT)
                      .show();
                  if (Tabs.SETTINGS.equals(tab)) render();
                })
            .create();
    attachDialogDismissHook(dialog);
    dialog.show();
    undoDialogKind = "check";
  }

  /**
   * v1.3.22 (PadGuard v0.3.14 parity): hangs the pending one-shot {@link #dialogDismissHook} on a
   * dialog about to be shown — the hook runs once however the dialog closes (button, back key,
   * outside tap, replacement), so the [되돌리기] confirmation clears its remembered kind there.
   */
  private void attachDialogDismissHook(AlertDialog dialog) {
    final Runnable onDismissed = dialogDismissHook;
    dialogDismissHook = null;
    dialog.setOnDismissListener(
        d -> {
          if (onDismissed != null) onDismissed.run();
        });
  }

  /**
   * v1.3.22 (PadGuard v0.3.14 parity): re-shows the [되돌리기] confirmation after the activity
   * was recreated (theme / language recreate(), system recreation). Shown only when the one-shot
   * stash still applies — the remembered kind plus {@code canUndo} under each history lock.
   */
  private void restoreUndoDialogAfterRecreate() {
    String kind = undoDialogKind;
    undoDialogKind = "";
    if ("check".equals(kind)) {
      int count = undoableCheckHistoryCount();
      if (count > 0) showCheckHistoryUndoDialog(count);
    } else if ("download".equals(kind)) {
      int count = undoableDownloadHistoryCount();
      if (count > 0) showDownloadHistoryUndoDialog(count);
    }
  }

  /**
   * v1.3.22 (PadGuard v0.3.14 parity): the cleared check count a recreated screen may still
   * offer [되돌리기] for — read under {@link #CHECK_HISTORY_LOCK} with {@link UpdateHistory#canUndo}.
   */
  private int undoableCheckHistoryCount() {
    synchronized (CHECK_HISTORY_LOCK) {
      try {
        SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
        if (!UpdateHistory.canUndo(
            clearedCheckSnapshot, clearedCheckCount, safeStringPref(p, P_UPDATE_HISTORY, ""))) {
          return 0;
        }
        return clearedCheckCount;
      } catch (RuntimeException ignored) {
        return 0;
      }
    }
  }

  /**
   * v1.3.22 (PadGuard v0.3.14 parity): the cleared download count a recreated screen may still
   * offer [되돌리기] for — read under {@link #UPDATE_DOWNLOAD_HISTORY_LOCK} with
   * {@link DownloadHistory#canUndo}.
   */
  private int undoableDownloadHistoryCount() {
    synchronized (UPDATE_DOWNLOAD_HISTORY_LOCK) {
      try {
        SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
        if (!DownloadHistory.canUndo(
            clearedDownloadSnapshot,
            clearedDownloadCount,
            safeStringPref(p, P_UPDATE_DOWNLOAD_HISTORY, ""))) {
          return 0;
        }
        return clearedDownloadCount;
      } catch (RuntimeException ignored) {
        return 0;
      }
    }
  }

  /**
   * v1.3.19 (PadCTS v1.3.20 · PadGuard v0.3.12 parity), v1.3.21 (PadCTS v1.3.23 · PayCal v0.6.8
   * parity): start-up hygiene for the remembered check and download filters
   * ({@code update_history_filter} / {@code update_download_history_filter}). A value that is not
   * a String, is not one of the filter keys or is longer than the cap is removed
   * ({@link UpdateHistory#migrateStoredFilter(Object)} · {@link DownloadHistory#migrateStoredFilter(Object)});
   * a padded value whose trimmed text is a valid key ({@code " 5xx "}) is migrated to the exact
   * key once. The v1.3.9–v1.3.18 check key {@code update_check_history_filter} is migrated once (a
   * valid legacy value fills the new key when it is absent) and then removed.
   */
  private void cleanUpdateFilterPrefs(SharedPreferences prefs) {
    if (prefs == null) return;
    try {
      java.util.Map<String, ?> all = snapshotPrefs(prefs);
      boolean hasNew = all.containsKey(P_UPDATE_HISTORY_FILTER);
      String validLegacy = "";
      if (all.containsKey(P_UPDATE_HISTORY_FILTER_LEGACY)) {
        validLegacy = UpdateHistory.migrateStoredFilter(all.get(P_UPDATE_HISTORY_FILTER_LEGACY));
      }
      SharedPreferences.Editor ed = prefs.edit();
      boolean write = false;
      if (hasNew) {
        Object raw = all.get(P_UPDATE_HISTORY_FILTER);
        String valid = UpdateHistory.migrateStoredFilter(raw);
        if (valid.isEmpty()) {
          ed.remove(P_UPDATE_HISTORY_FILTER);
          write = true;
        } else if (!valid.equals(raw)) {
          ed.putString(P_UPDATE_HISTORY_FILTER, valid);
          write = true;
        }
      }
      if (!hasNew && !validLegacy.isEmpty()) {
        ed.putString(P_UPDATE_HISTORY_FILTER, validLegacy);
        write = true;
      }
      if (all.containsKey(P_UPDATE_HISTORY_FILTER_LEGACY)) {
        ed.remove(P_UPDATE_HISTORY_FILTER_LEGACY);
        write = true;
      }
      // v1.3.21: the download filter pref is cleaned the same way.
      if (all.containsKey(P_UPDATE_DL_FILTER)) {
        Object raw = all.get(P_UPDATE_DL_FILTER);
        String valid = DownloadHistory.migrateStoredFilter(raw);
        if (valid.isEmpty()) {
          ed.remove(P_UPDATE_DL_FILTER);
          write = true;
        } else if (!valid.equals(raw)) {
          ed.putString(P_UPDATE_DL_FILTER, valid);
          write = true;
        }
      }
      if (write) ed.apply();
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v1.3.6: confirmation dialog for [기록 비우기]. The count is read again here, so a stale card
   * (history already cleared, or a new check finished since the last render) never clears the
   * wrong number of entries.
   */
  private void confirmClearCheckHistory() {
    confirmClearCheckHistory(null);
  }

  /**
   * v1.3.9: the same confirmation with a continuation — the update popup reopens itself after
   * the history was cleared so the cleared state shows there right away.
   */
  private void confirmClearCheckHistory(final Runnable onCleared) {
    final int count = checkHistory().size();
    if (count <= 0) return;
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("update_history_clear_title"))
        .setMessage(Lang.f("update_history_clear_body", count))
        .setNegativeButton(Lang.t("update_history_clear_negative"), null)
        .setPositiveButton(
            Lang.t("update_history_clear_positive"),
            (d, w) -> {
              int cleared = clearCheckHistory();
              Toast.makeText(this, Lang.t("update_history_cleared_toast"), Toast.LENGTH_SHORT)
                  .show();
              if (Tabs.SETTINGS.equals(tab)) render();
              if (onCleared != null) onCleared.run();
              // v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): one-shot [되돌리기] right after clearing.
              showCheckHistoryUndoDialog(cleared);
            })
        .show();
  }

  /**
   * v1.3.12 (PadCTS v1.3.14 parity): the recent download records (newest first, at most 3) for the
   * UPDATE card and the diagnostics report. An install upgraded from v1.3.11 has only the single
   * last-download keys, so those seed the first record until the next download writes the
   * structured history. A damaged history pref reads as empty.
   */
  private java.util.List<DownloadHistory.Record> downloadHistory() {
    SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    java.util.List<DownloadHistory.Record> list =
        DownloadHistory.parse(safeStringPref(p, P_UPDATE_DOWNLOAD_HISTORY, ""));
    if (!list.isEmpty()) return list;
    String result = safeStringPref(p, P_UPDATE_LAST_DL_RESULT, "");
    long at = safeLongPref(p, P_UPDATE_LAST_DL_AT, 0L);
    if (result.isEmpty() || at <= 0L) return list;
    // v2.0.0 audit: seed only a valid legacy outcome (known result code, sane time) through the
    // shared rule — a damaged single key no longer becomes a phantom "최근 0건" record.
    DownloadHistory.Record legacy =
        DownloadHistory.legacyRecord(
            result,
            at,
            safeStringPref(p, P_UPDATE_LAST_DL_FILE, ""),
            safeStringPref(p, P_UPDATE_LAST_DL_DETAIL, ""));
    if (legacy != null) list.add(legacy);
    return list;
  }

  /**
   * v1.3.12: [기록 비우기] for the download history — clears the stored records and the legacy
   * v1.3.11 single keys (otherwise the last record would come back through the migration
   * fallback). The pending APK and the check history stay untouched.
   */
  private int clearDownloadHistory() {
    int cleared = 0;
    // v1.3.14 audit (PadCTS v1.3.16 parity): the worker's history append holds the same lock, so
    // a clear can never be undone by a concurrent append or lose a record.
    // v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): keep a one-shot snapshot (structured JSON,
    // including the v1.3.11 single last-download keys when only those existed) for [되돌리기].
    synchronized (UPDATE_DOWNLOAD_HISTORY_LOCK) {
      try {
        SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
        String raw = safeStringPref(p, P_UPDATE_DOWNLOAD_HISTORY, "");
        java.util.List<DownloadHistory.Record> list = DownloadHistory.parse(raw);
        if (list.isEmpty()) {
          list = downloadHistory();
          String snap = "";
          for (int i = list.size() - 1; i >= 0; i--) {
            DownloadHistory.Record r = list.get(i);
            if (r == null) continue;
            snap =
                DownloadHistory.append(
                    snap,
                    r.result,
                    r.atMs,
                    r.elapsedMs,
                    r.file,
                    r.detail,
                    r.shaExpected,
                    r.shaActual);
          }
          list = DownloadHistory.parse(snap);
          raw = snap;
        }
        clearedDownloadSnapshot = list.isEmpty() ? "" : raw;
        clearedDownloadCount = list.size();
        cleared = clearedDownloadCount;
        p.edit()
            .remove(P_UPDATE_DOWNLOAD_HISTORY)
            .remove(P_UPDATE_LAST_DL_AT)
            .remove(P_UPDATE_LAST_DL_RESULT)
            .remove(P_UPDATE_LAST_DL_FILE)
            .remove(P_UPDATE_LAST_DL_DETAIL)
            // v1.3.16 audit (PayCal v0.6.3 parity): the download filter chip belongs to the
            // records — clearing them resets the filter to 전체 as well (v1.3.19: written as
            // "all" like PadGuard, so an empty history never restores a dangling class filter).
            .putString(P_UPDATE_DL_FILTER, DownloadHistory.FILTER_ALL)
            // v1.3.20: the download block's 5-row fold state belongs to the records too.
            .remove(P_UPDATE_DL_HISTORY_OPEN)
            .apply();
      } catch (RuntimeException ignored) {
      }
    }
    return cleared;
  }

  /**
   * v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): restores the download history cleared just
   * now — exactly once. The snapshot is consumed on the first call. If a new download record
   * arrived in between (the current history is no longer empty) nothing is overwritten and 0 is
   * returned; otherwise the cleared raw JSON is stored back and the restored count is returned.
   */
  private int undoClearDownloadHistory() {
    synchronized (UPDATE_DOWNLOAD_HISTORY_LOCK) {
      String snapshot = clearedDownloadSnapshot;
      int count = clearedDownloadCount;
      clearedDownloadSnapshot = "";
      clearedDownloadCount = 0;
      if (snapshot.isEmpty() || count <= 0) return 0;
      try {
        SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
        // v1.3.22 audit (PadGuard v0.3.14 · PayCal v0.6.9 parity): the same empty-history test the
        // check undo and canUndo use — a stored value that parses to no records ("", "[]",
        // damaged text) no longer blocks the restore.
        if (!DownloadHistory.parse(safeStringPref(p, P_UPDATE_DOWNLOAD_HISTORY, "")).isEmpty()) {
          return 0;
        }
        p.edit().putString(P_UPDATE_DOWNLOAD_HISTORY, snapshot).apply();
        return DownloadHistory.parse(snapshot).size();
      } catch (RuntimeException ignored) {
        return 0;
      }
    }
  }

  /** v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): the one-shot [되돌리기] dialog right after clearing the download history. */
  private void showDownloadHistoryUndoDialog(final int cleared) {
    if (isDestroyed() || isFinishing() || cleared <= 0) return;
    // v1.3.22 (PadGuard v0.3.14 parity): a recreated screen shows this confirmation again; any
    // dismissal clears the remembered kind through the hook.
    dialogDismissHook = () -> undoDialogKind = "";
    AlertDialog dialog =
        new AlertDialog.Builder(this)
            .setTitle(DownloadHistory.clearUndoTitle())
            .setMessage(DownloadHistory.clearUndoBody(cleared))
            .setNegativeButton(Lang.t("update_detail_close"), null)
            .setPositiveButton(
                Lang.t("update_undo_btn"),
                (d, w) -> {
                  int restored = undoClearDownloadHistory();
                  Toast.makeText(
                          this,
                          restored > 0
                              ? UpdateHistory.undoDoneToast(restored)
                              : UpdateHistory.undoNoneToast(),
                          Toast.LENGTH_SHORT)
                      .show();
                  if (Tabs.SETTINGS.equals(tab)) render();
                })
            .create();
    attachDialogDismissHook(dialog);
    dialog.show();
    undoDialogKind = "download";
  }

  /**
   * v1.3.12: [기록 비우기] for the download history — clears only the stored download records
   * after a count confirmation dialog; the pending APK and the update-check history stay as they
   * are.
   */
  private void confirmClearDownloadHistory() {
    final int count = downloadHistory().size();
    if (count <= 0) return;
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("update_dl_history_clear_title"))
        .setMessage(Lang.f("update_dl_history_clear_body", count))
        .setNegativeButton(Lang.t("update_history_clear_negative"), null)
        .setPositiveButton(
            Lang.t("update_history_clear_positive"),
            (d, w) -> {
              int cleared = clearDownloadHistory();
              Toast.makeText(this, Lang.t("update_dl_history_cleared_toast"), Toast.LENGTH_SHORT)
                  .show();
              if (Tabs.SETTINGS.equals(tab)) render();
              // v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): one-shot [되돌리기] right after clearing.
              showDownloadHistoryUndoDialog(cleared);
            })
        .show();
  }

  /**
   * v1.3.13 (PadCTS v1.3.15 parity): failure-detail dialog for one failed download-history row —
   * time · elapsed ms, result, the token-masked full reason (up to 200 chars) and the next step.
   * v1.3.14 (PadCTS v1.3.16 · SmoothOS v0.5.4 parity): every failure dialog also offers [복사]
   * (copies the same masked body with an honest toast) and its body scrolls inside a
   * height-capped ScrollView. A retryable failure with a known newer release additionally offers
   * [다시 다운로드] (stacked column so the labels never wrap at 360 dp / 1.15×); otherwise a
   * single [닫기] button.
   */
  private void showDownloadHistoryDetail(
      final DownloadHistory.Record rec, final String timeText, final String pendingName) {
    final String pending = pendingName == null ? "" : pendingName;
    if (isDestroyed() || isFinishing() || rec == null
        || !DownloadHistory.detailOpenable(rec, !pending.isEmpty())) return;
    // v1.3.15 (PayCal v0.6.1 · PadCTS v1.3.17 parity): the body carries the waiting APK info
    // (name · decimal size · SHA-256 first 12 hex) as its own block — for a failed record and
    // for a success record. The size is read from the file on disk (never followed when it is a
    // symbolic link); the digest only when it is the verified pending APK's digest.
    // v1.3.17 (PadCTS v1.3.19 · PayCal v0.6.3 parity): the same block names the waiting APK's
    // signing-key fingerprint and match state (7-argument detailMessage) — only for that file.
    final boolean samePending = pendingInstall != null && pending.equals(pendingInstall.getName());
    // v1.3.23 (PadGuard v0.3.15 · NextStop v0.1.42 parity): the dialog body also names the
    // waiting APK's versionCode · minSdk and any pre-install notice (9-argument detailMessage).
    final String detailMetaInfo =
        samePending && pendingApkMeta != null
            ? DownloadHistory.pendingMetaInfoLine(
                pendingApkMeta.versionCode, pendingApkMeta.minSdk)
            : "";
    final String detailCompat =
        samePending && pendingApkMeta != null
            ? UpdateHistory.pendingCompatNotice(
                pendingApkMeta.minSdk,
                pendingApkMeta.versionCode,
                Build.VERSION.SDK_INT,
                installedVersionCode())
            : "";
    String msg =
        DownloadHistory.detailMessage(
            rec,
            timeText,
            pending,
            pendingApkSizeBytes(pending),
            samePending ? pendingApkSha : "",
            samePending ? pendingApkSignerFp : "",
            samePending ? pendingApkSigner : AppUpdater.SIGNER_UNKNOWN,
            detailMetaInfo,
            detailCompat);
    if (msg.isEmpty()) return;
    final Runnable copyDetail = () -> copyDownloadDetail(msg);
    // v1.3.20 (PadCTS v1.3.21 · PadRemote v0.1.39 parity): every detail dialog uses the same
    // GlassDialogBox (85 % screen budget + boxCap floor) and CappedScrollView as [기록 요약], so
    // [복사] · [닫기] · [다시 다운로드] · [파일 지우기] buttons are never pushed off a short
    // screen or a large font and the body scrolls with a 72 dp floor.
    int maxHeightPx =
        NarrowLayout.dialogMaxHeightPx(getResources().getDisplayMetrics().heightPixels);
    GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = Views.dp(this, UiSpec.DIALOG_PADDING);
    box.setPadding(pad, pad, pad, Views.dp(this, UiSpec.TWO));
    Views.title(box, DownloadHistory.detailTitle(rec));
    TextView body = new TextView(this);
    body.setText(msg);
    body.setTextSize(Views.CAPTION + 1);
    body.setTextColor(ink(R.color.op_text_secondary));
    body.setLineSpacing(0, 1.18f);
    // v1.3.16 (PadCTS v1.3.18 parity): the detail body can be partially selected and copied
    // from the text; the [복사] button still copies the whole body.
    body.setTextIsSelectable(true);
    CappedScrollView sv = new CappedScrollView(this);
    sv.addView(body, new FrameLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(-1, -2);
    svLp.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, Views.dp(this, UiSpec.GROUP_GAP));
    box.addView(sv, svLp);
    final AlertDialog[] holder = new AlertDialog[1];
    LinearLayout buttons = Views.buttonColumn(box);
    // v1.3.14 (PadCTS v1.3.16 parity): [복사] sits on top of the stacked column (neutral ·
    // [닫기] · [다시 다운로드]) and copies the same masked body the dialog shows.
    Views.button(
        buttons,
        Lang.t("update_dl_detail_copy_btn"),
        () -> {
          if (holder[0] != null) holder[0].dismiss();
          copyDetail.run();
        });
    Views.button(
        buttons,
        Lang.t("update_detail_close"),
        () -> {
          if (holder[0] != null) holder[0].dismiss();
        });
    if (DownloadHistory.isFailure(rec)) {
      boolean canRetry =
          DownloadHistory.retryable(rec) && lastUpdateHadNewer && !lastUpdateTag.isEmpty();
      // v1.3.17 (PadCTS v1.3.19 parity): [다시 다운로드] belongs to the newest failed record only —
      // an older failure that still sits in the three-record window stays read-only.
      if (canRetry && !DownloadHistory.isNewestFailure(rec, downloadHistory())) {
        canRetry = false;
      }
      if (canRetry) {
        Views.primaryButton(
            buttons,
            Lang.t("update_dl_retry_btn"),
            () -> {
              if (holder[0] != null) holder[0].dismiss();
              startRedownload();
            });
      }
      if (!pending.isEmpty()) {
        // v1.3.16 (PadCTS v1.3.18 parity): a failed record with a waiting file can clean it up
        // from its own detail dialog too — always after the confirmation dialog.
        Views.button(
            buttons,
            Lang.t("update_dl_delete_btn"),
            () -> {
              if (holder[0] != null) holder[0].dismiss();
              confirmDeletePendingApk();
            });
      }
    } else if (!pending.isEmpty()) {
      // v1.3.15 (PayCal v0.6.1 · PadCTS v1.3.17 parity): success + waiting APK — [복사] · [닫기]
      // · [파일 지우기] stacked in one column. v1.3.16: asks first with the file summary.
      Views.primaryButton(
          buttons,
          Lang.t("update_dl_delete_btn"),
          () -> {
            if (holder[0] != null) holder[0].dismiss();
            confirmDeletePendingApk();
          });
    }
    AlertDialog dialog = new AlertDialog.Builder(this).setView(box).create();
    holder[0] = dialog;
    dialog.show();
    Window w = dialog.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
      int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.9f);
      w.setLayout(Math.min(width, Views.dp(this, 520)), ViewGroup.LayoutParams.WRAP_CONTENT);
    }
  }

  /**
   * v1.3.15 (PayCal v0.6.1 parity): byte size of the waiting APK file (0 when the file is
   * missing, the name is not a safe update name, or it is a symbolic link).
   */
  /**
   * v1.3.16 audit (PadCTS v1.3.18 parity): true only for a regular waiting-APK file that is not a
   * symbolic link — the meta, signer, hash, summary and installer paths never follow a link.
   */
  private static boolean isPendingRegularFile(File f) {
    return f != null && !AppUpdater.isSymlink(f) && AppUpdater.isRegularNoFollow(f);
  }

  private long pendingApkSizeBytes(String fileName) {
    if (fileName == null || !AppUpdater.safeApkName(fileName)) return 0L;
    try {
      File f = new File(new File(getCacheDir(), "updates"), fileName);
      // v1.3.16 audit: NOFOLLOW regular-file check (link · directory · special file read as 0).
      if (AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) return 0L;
      return Math.max(0L, f.length());
    } catch (RuntimeException e) {
      return 0L;
    }
  }

  /**
   * v1.3.16 (PadCTS v1.3.18 parity): [파일 지우기] asks first — the confirmation repeats the
   * waiting file's name, decimal size and SHA-256 prefix (the same pending summary as the card)
   * so a wrong tap can never delete the verified update file. A running download is refused
   * before any dialog.
   */
  private void confirmDeletePendingApk() {
    if (isDestroyed() || isFinishing()) return;
    if (updateDownloading || UPDATE_DOWNLOAD.isBusy()) {
      Toast.makeText(this, Lang.t("update_dl_delete_busy_toast"), Toast.LENGTH_SHORT).show();
      return;
    }
    String pending = "";
    try {
      SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
      pending = safeStringPref(p, P_UPDATE_PENDING, "");
      if (!AppUpdater.safeApkName(pending) && pendingInstall != null
          && AppUpdater.isRegularNoFollow(pendingInstall)) {
        pending = pendingInstall.getName();
      }
    } catch (RuntimeException ignored) {
    }
    // v1.3.16 audit: nothing waiting on disk (pref only, or a zero-byte entry) — clear the stale
    // pending record directly instead of showing a confirmation for a file that is not there.
    if (pending.isEmpty() || pendingApkSizeBytes(pending) <= 0L) {
      deletePendingApkNow();
      return;
    }
    String summary =
        DownloadHistory.pendingSummary(pending, pendingApkSizeBytes(pending), pendingApkSha);
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("update_dl_delete_title"))
        .setMessage(Lang.f("update_dl_delete_body", summary))
        .setNegativeButton(Lang.t("update_history_clear_negative"), null)
        .setPositiveButton(
            Lang.t("update_dl_delete_confirm"), (d, w) -> deletePendingApkNow())
        .show();
  }

  /**
   * v1.3.15 (PayCal v0.6.1 · PadCTS v1.3.17 parity): [파일 지우기] after the v1.3.16 confirmation —
   * refuses while a download runs, then deletes the verified file (a symbolic link as the link
   * only) and clears the pending prefs, with an honest toast and a re-render.
   */
  private void deletePendingApkNow() {
    if (isDestroyed() || isFinishing()) return;
    final boolean deleted;
    // v1.3.16 audit (PadCTS v1.3.18 parity): the busy check and the deletion share
    // UPDATE_DOWNLOAD_LOCK with UPDATE_DOWNLOAD.begin(), so a download starting at the same
    // moment can never end up without its file or a stale busy state.
    synchronized (UPDATE_DOWNLOAD_LOCK) {
      if (updateDownloading || UPDATE_DOWNLOAD.isBusy()) {
        Toast.makeText(this, Lang.t("update_dl_delete_busy_toast"), Toast.LENGTH_SHORT).show();
        return;
      }
      deleted = deletePendingApk();
    }
    Toast.makeText(
            this,
            Lang.t(deleted ? "update_dl_deleted_toast" : "update_dl_delete_failed_toast"),
            Toast.LENGTH_SHORT)
        .show();
    if (Tabs.SETTINGS.equals(tab)) render();
  }

  /**
   * v1.3.15: deletes the waiting update APK and its pending prefs, then removes older
   * PadFont-* leftovers. A symbolic link is deleted as the link itself (its target is never
   * followed), a real directory or special file is left untouched (false), and a missing or
   * unsafe name still clears the pending record (true).
   */
  private boolean deletePendingApk() {
    try {
      SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
      String name = safeStringPref(p, P_UPDATE_PENDING, "");
      if (!AppUpdater.safeApkName(name) && pendingInstall != null) {
        name = pendingInstall.getName();
      }
      File dir = new File(getCacheDir(), "updates");
      boolean gone = AppUpdater.deletePendingUpdateFile(dir, name);
      p.edit().remove(P_UPDATE_PENDING).apply();
      pendingInstall = null;
      pendingDigestCache.clear();
      // v1.3.17: the waiting file is gone — drop its cached signer fingerprint / state as well.
      pendingSignerCache.clear();
      // v1.3.18: …and its cached manifest metadata.
      pendingMetaCache.clear();
      // v1.3.19: …and its cached install-compatibility fields.
      pendingInstallCache.clear();
      refreshPendingSummary();
      clearShaToggle(p);
      try {
        AppUpdater.pruneUpdateDownloads(dir, null);
      } catch (RuntimeException ignored) {
      }
      return gone;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /**
   * v1.3.14 (PadCTS v1.3.16 · SmoothOS v0.5.4 parity): copies the masked failure-detail body of
   * a failed download (from the dialog's [복사] or a long press on the failed row). Empty text
   * says there is nothing to copy instead of reporting a fake success; a missing or refusing
   * clipboard says the copy failed.
   */
  private void copyDownloadDetail(String text) {
    if (text == null || text.trim().isEmpty()) {
      Toast.makeText(this, Lang.t("update_dl_copy_empty"), Toast.LENGTH_SHORT).show();
      return;
    }
    boolean copied = copyToClipboard(text);
    Toast.makeText(
            this,
            Lang.t(copied ? "update_dl_detail_copied_toast" : "copy_failed_toast"),
            Toast.LENGTH_SHORT)
        .show();
  }

  /**
   * v1.3.6: [진단 복사]·[진단 공유] share one report: app version, last check result, latest
   * version, APK size, downloaded update, installed signing key and the last three check lines
   * (with the classified reason). Built by the pure-Java UpdateHistory.diagnostics so every value
   * is cleaned to one line and the whole report is capped at 2,000 characters.
   */
  private String buildUpdateDiagnostics() {
    String lastLine;
    // v1.3.9: the newest history record carries the last check's elapsed ms.
    java.util.List<UpdateHistory.Record> hist = checkHistory();
    if (lastUpdateCheckMs <= 0L) {
      lastLine = Lang.t("update_diag_never_checked");
    } else {
      StringBuilder sb = new StringBuilder(formatCheckTime(lastUpdateCheckMs));
      sb.append(" \u00b7 ").append(Lang.t(lastUpdateOk ? "update_hist_ok" : "update_hist_fail"));
      if (!hist.isEmpty() && hist.get(0) != null && hist.get(0).atMs == lastUpdateCheckMs) {
        String elapsed = UpdateHistory.elapsedText(hist.get(0).elapsedMs);
        if (!elapsed.isEmpty()) sb.append(" \u00b7 ").append(elapsed);
      }
      if (!lastUpdateOk && lastUpdateError != null && !lastUpdateError.isEmpty()) {
        sb.append(" \u2014 ").append(UpdateHistory.reasonLabel(lastUpdateError));
      }
      lastLine = sb.toString();
    }
    String latestLine = "";
    if (!lastUpdateTag.isEmpty()) {
      String ver =
          lastUpdateTag.startsWith("v") || lastUpdateTag.startsWith("V")
              ? lastUpdateTag
              : "v" + lastUpdateTag;
      latestLine =
          Lang.f(
              lastUpdateHadNewer ? "update_diag_latest_newer" : "update_diag_latest_current", ver);
    }
    long apkSize = 0L;
    String pendingLine = "";
    if (pendingInstall != null && isPendingRegularFile(pendingInstall)) {
      apkSize = pendingInstall.length();
      pendingLine = pendingInstall.getName();
    } else if (pendingRelease != null && pendingRelease.apkSize > 0L) {
      apkSize = pendingRelease.apkSize;
    }
    String apkSizeLine = apkSize > 0L ? AppUpdater.formatBytes(apkSize) : "";
    // v1.3.24 (PadGuard v0.3.15 · NextStop v0.1.42 candidate parity): the waiting APK's own
    // manifest info line and its pre-install notice go into the report right after the waiting
    // file line. Only the waiting APK's own metadata is read (pendingMetaFor).
    String diagPendingMeta = "";
    String diagPendingCompat = "";
    if (!pendingLine.isEmpty()) {
      AppUpdater.PendingMeta diagMeta = pendingMetaFor(pendingInstall);
      if (diagMeta != null) {
        diagPendingMeta =
            DownloadHistory.pendingMetaInfoLine(diagMeta.versionCode, diagMeta.minSdk);
        diagPendingCompat =
            UpdateHistory.pendingCompatNotice(
                diagMeta.minSdk, diagMeta.versionCode, Build.VERSION.SDK_INT, installedVersionCode());
      }
    }
    // v1.3.24: the storage cleanup line (waiting file + stale .idsig/.part leftovers in decimal
    // KB/MB) — the same scan the update card shows.
    final File diagStorageDir = new File(getCacheDir(), "updates");
    final String diagStoragePending = pendingLine;
    final long diagStoragePendingBytes =
        diagStoragePending.isEmpty() ? 0L : Math.max(0L, pendingInstall.length());
    final java.util.List<UpdateStorage.Leftover> diagLeftovers =
        UpdateStorage.scan(diagStorageDir, diagStoragePending, System.currentTimeMillis());
    String storageLine =
        UpdateStorage.spaceLine(
            !diagStoragePending.isEmpty(),
            diagStoragePendingBytes,
            diagLeftovers.size(),
            UpdateStorage.totalBytes(diagLeftovers));
    List<String> histLines = new ArrayList<>();
    for (UpdateHistory.Record rec : checkHistory()) {
      histLines.add(UpdateHistory.line(rec, formatHistoryTime(rec.atMs)));
    }
    // v1.3.11 (PadCTS v1.3.13 parity): the selected filter's statistics (success rate ·
    // average ms), the collapse state of the shown history and the last download result are
    // added to the report.
    SharedPreferences uiPrefs = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    String currentFilter =
        UpdateHistory.effectiveFilter(
            UpdateHistory.sanitizeStoredFilter(
                safeStringPref(uiPrefs, P_UPDATE_HISTORY_FILTER, "")),
            hist);
    String filterStats = UpdateHistory.filterStatsLine(currentFilter, hist);
    String collapseLine =
        UpdateHistory.collapseStateLine(
            currentFilter, hist, safeBoolPref(uiPrefs, P_UPDATE_HISTORY_OPEN, false));
    // v1.3.12: the single v1.3.11 last-download line becomes the recent structured download
    // records — the same lines the UPDATE card shows — listed under their own heading in the report.
    java.util.List<DownloadHistory.Record> dlHistory = downloadHistory();
    java.util.List<String> downloadLines = new java.util.ArrayList<>();
    for (DownloadHistory.Record dlRec : dlHistory) {
      if (downloadLines.size() >= DownloadHistory.MAX_RECORDS) break;
      downloadLines.add(DownloadHistory.line(dlRec, formatHistoryTime(dlRec.atMs)));
    }
    // v1.3.14 (PadCTS v1.3.16 parity): the one-line download statistics go into the report too —
    // 최근 3건 중 성공 1건 (33%) · 평균 189 ms.
    String dlStats = DownloadHistory.statsLine(dlHistory);
    // v1.3.16 (PadCTS v1.3.18 parity): per-outcome counts and failure reason counts go into
    // the report too — 성공 1 · 취소 1 · 실패 1 · 체크섬 파일 손상 ×1.
    String dlCounts = DownloadHistory.countsLine(dlHistory);
    return UpdateHistory.diagnostics(
        versionLabel(),
        lastLine,
        latestLine,
        apkSizeLine,
        pendingLine,
        installedSignerFingerprint(),
        histLines,
        filterStats,
        collapseLine,
        downloadLines,
        dlStats,
        dlCounts,
        diagPendingMeta,
        diagPendingCompat,
        storageLine);
  }

  /** v1.3.6: honest toast — the success sentence only when the clipboard really took the text. */
  private void toastCopied(boolean copied, String okMessage) {
    Toast.makeText(this, Lang.t(copied ? okMessage : "copy_failed_toast"), Toast.LENGTH_LONG).show();
  }

  /**
   * v1.3.7 audit: classified update error text for the card status line — the same localized
   * reason label as the history line (HTTP 403 · offline · timed out …), cleaned and clipped;
   * an empty or unclassifiable blank value becomes the localized "unknown error".
   */
  private String cleanUpdateError(String raw) {
    String s = UpdateHistory.reasonLabel(raw);
    return s.isEmpty() ? Lang.t("update_error_unknown") : s;
  }

  /** v1.3.6: [진단 복사] — copies the diagnostics report; a failure shows copy_failed_toast. */
  private void copyUpdateDiagnostics() {
    boolean copied = copyToClipboard(buildUpdateDiagnostics());
    toastCopied(copied, Lang.t("update_diag_copied_toast"));
  }

  /**
   * v1.3.6: [진단 공유] — sends the same diagnostics report through the OS share sheet
   * (ACTION_SEND text/plain, no new permission). When the share sheet cannot be opened the
   * report is copied to the clipboard instead and a toast says which outcome happened.
   */
  private void shareUpdateDiagnostics() {
    String report = buildUpdateDiagnostics();
    if (report == null || report.isEmpty()) return;
    // v1.3.10 (PadCTS v1.3.12 · SmoothOS v0.5.1 cross-patch): the share carries a subject
    // (EXTRA_SUBJECT: "PadFont v1.3.10 진단") and a body header (version · 필터 선택: … ·
    // 확인 요약: …) above the same report; the [진단 복사] clipboard copy stays the plain report.
    SharedPreferences uiPrefs = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    java.util.List<UpdateHistory.Record> checkHist = checkHistory();
    String currentFilter =
        UpdateHistory.effectiveFilter(
            UpdateHistory.sanitizeStoredFilter(
                safeStringPref(uiPrefs, P_UPDATE_HISTORY_FILTER, "")),
            checkHist);
    String version = versionLabel();
    // v1.3.19 (PadCTS v1.3.21 · PadGuard v0.3.12 · PayCal v0.6.5 parity): the share header also
    // carries the download failure-class counts and the success-rate trend (diagShareBody 5-arg).
    java.util.List<DownloadHistory.Record> dlHist = downloadHistory();
    report = UpdateHistory.diagShareBody(version, report, currentFilter, checkHist, dlHist);
    if (report.isEmpty()) return;
    Intent send = new Intent(Intent.ACTION_SEND);
    send.setType("text/plain");
    send.putExtra(Intent.EXTRA_SUBJECT, UpdateHistory.diagShareSubject(version));
    send.putExtra(Intent.EXTRA_TEXT, report);
    try {
      startActivity(Intent.createChooser(send, Lang.t("update_diag_share_chooser")));
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(report);
      Toast.makeText(this, UpdateHistory.shareFallbackMessage(copied), Toast.LENGTH_LONG).show();
    }
  }

  /**
   * v1.3.16 (PayCal v0.6.3 parity): [기록 요약] — check and download records in one dialog with
   * the recent success rate, average ms and the newest failure of each side, and [복사] · [공유] ·
   * [닫기] in one stacked column. The body is selectable as well.
   * v1.3.18 (PadCTS v1.3.20 · PayCal v0.6.4 parity): the same column also offers [확인 기록 지우기]
   * and [다운로드 기록 지우기] shortcuts for the sides that hold records — each opens its own
   * count confirmation dialog (confirmClearCheckHistory · confirmClearDownloadHistory) instead of
   * clearing immediately — and the body carries the success-rate trend line of each side
   * (UpdateHistory.summaryDialogBody · checkTrendLine · DownloadHistory.trendLine).
   * v1.3.21 (SmoothOS v0.6.2 · PayCal v0.6.8 · PadRemote v0.1.40 parity): a failure class with
   * records also gets a shortcut button ([확인 · HTTP 5xx 1] · [다운로드 · HTTP 5xx 1]) — at most
   * two, whole column ≤ six buttons — that turns that chip on, expands the record area and
   * redraws the card.
   */
  private void showUpdateSummaryDialog() {
    if (isDestroyed() || isFinishing()) return;
    final java.util.List<UpdateHistory.Record> checks = checkHistory();
    final java.util.List<DownloadHistory.Record> downloads = downloadHistory();
    // v1.3.20 (PayCal v0.6.6 · PadCTS v1.3.22 parity): the body also states each side's selected
    // filter (effectiveFilter) and, when failures exist, the per-class failure counts.
    SharedPreferences uiPrefs = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    final String checkFilter =
        UpdateHistory.effectiveFilter(
            UpdateHistory.sanitizeStoredFilter(
                safeStringPref(uiPrefs, P_UPDATE_HISTORY_FILTER, "")),
            checks);
    final String dlFilter =
        DownloadHistory.effectiveFilter(
            DownloadHistory.sanitizeStoredFilter(safeStringPref(uiPrefs, P_UPDATE_DL_FILTER, "")),
            downloads);
    final String bodyText =
        UpdateHistory.summaryDialogBody(checks, downloads, checkFilter, dlFilter);
    if (bodyText.isEmpty()) return;
    // v1.3.19 (PadCTS v1.3.21 · PayCal v0.2.5 · SmoothOS v0.6.0 parity): the box is capped at
    // 85 % of the screen height and the body scrolls inside a CappedScrollView whose cap is the
    // remaining budget after the padding · title · stacked buttons are measured, so five buttons
    // (복사 · 확인 기록 지우기 · 다운로드 기록 지우기 · 공유 · 닫기) are never pushed off a short
    // screen or a large font.
    int maxHeightPx =
        NarrowLayout.dialogMaxHeightPx(getResources().getDisplayMetrics().heightPixels);
    GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = Views.dp(this, UiSpec.DIALOG_PADDING);
    box.setPadding(pad, pad, pad, Views.dp(this, UiSpec.TWO));
    Views.title(box, UpdateHistory.summaryDialogTitle());
    TextView body = new TextView(this);
    body.setText(bodyText);
    body.setTextSize(Views.CAPTION + 1);
    body.setTextColor(ink(R.color.op_text_secondary));
    body.setLineSpacing(0, 1.18f);
    body.setTextIsSelectable(true);
    body.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, Views.dp(this, UiSpec.GROUP_GAP));
    CappedScrollView sv = new CappedScrollView(this);
    sv.addView(body, new FrameLayout.LayoutParams(-1, -2));
    box.addView(sv, new LinearLayout.LayoutParams(-1, -2));
    final AlertDialog[] holder = new AlertDialog[1];
    LinearLayout buttons = Views.buttonColumn(box);
    Views.button(
        buttons,
        Lang.t("update_dl_detail_copy_btn"),
        () -> {
          if (holder[0] != null) holder[0].dismiss();
          boolean copied = copyToClipboard(bodyText);
          Toast.makeText(
                  MainActivity.this,
                  Lang.t(copied ? "update_summary_copied_toast" : "copy_failed_toast"),
                  Toast.LENGTH_SHORT)
              .show();
        });
    if (!checks.isEmpty()) {
      Views.button(
          buttons,
          Lang.t("update_summary_clear_checks"),
          () -> {
            if (holder[0] != null) holder[0].dismiss();
            confirmClearCheckHistory();
          });
    }
    if (!downloads.isEmpty()) {
      Views.button(
          buttons,
          Lang.t("update_summary_clear_downloads"),
          () -> {
            if (holder[0] != null) holder[0].dismiss();
            confirmClearDownloadHistory();
          });
    }
    // v1.3.21 (SmoothOS v0.6.2 · PayCal v0.6.8 · PadRemote v0.1.40 parity): failure-class counts
    // lead straight to the card filter — one button per class that holds records, at most two and
    // never pushing the whole column past six buttons so the 85 % dialog budget holds. Tapping one
    // selects that chip and expands the record area.
    // v1.3.23 (PadGuard v0.3.15 · NextStop v0.1.42 parity): the shared allocator picks the two
    // shortcuts — with one slot left the side whose newest failure is more recent goes first; with
    // two or more slots they alternate check → download so a download shortcut never starves.
    int baseButtons = 1 + (checks.isEmpty() ? 0 : 1) + (downloads.isEmpty() ? 0 : 1) + 2;
    final int maxShortcuts =
        Math.min(SUMMARY_MAX_FILTER_SHORTCUTS, Math.max(0, SUMMARY_MAX_BUTTONS - baseButtons));
    for (UpdateHistory.SummaryShortcut sc :
        UpdateHistory.summaryFilterShortcuts(checks, downloads, checkFilter, dlFilter, maxShortcuts)) {
      final String key = sc.filter;
      if (sc.downloads) {
        String dlLabel = DownloadHistory.filterShortcutLabel(key, downloads);
        Button dlShortcut =
            Views.button(
                buttons,
                dlLabel,
                () -> {
                  if (holder[0] != null) holder[0].dismiss();
                  uiPrefs
                      .edit()
                      .putString(P_UPDATE_DL_FILTER, key)
                      .putBoolean(P_UPDATE_RECORDS_OPEN, true)
                      // v1.3.22 audit (PadCTS v1.3.24 parity): the shortcut also opens the download
                      // block's own 5-row fold so the chosen class shows its rows right away.
                      .putBoolean(P_UPDATE_DL_HISTORY_OPEN, true)
                      .apply();
                  if (Tabs.SETTINGS.equals(tab)) render();
                });
        dlShortcut.setContentDescription(Lang.f("update_summary_shortcut_a11y", dlLabel));
      } else {
        String checkLabel = UpdateHistory.filterShortcutLabel(key, checks);
        Button checkShortcut =
            Views.button(
                buttons,
                checkLabel,
                () -> {
                  if (holder[0] != null) holder[0].dismiss();
                  uiPrefs
                      .edit()
                      .putString(P_UPDATE_HISTORY_FILTER, key)
                      .putBoolean(P_UPDATE_RECORDS_OPEN, true)
                      // v1.3.22 audit (PadCTS v1.3.24 parity): the shortcut also opens the check
                      // block's own 5-row fold so the chosen class shows its rows right away.
                      .putBoolean(P_UPDATE_HISTORY_OPEN, true)
                      .apply();
                  if (Tabs.SETTINGS.equals(tab)) render();
                });
        checkShortcut.setContentDescription(Lang.f("update_summary_shortcut_a11y", checkLabel));
      }
    }
    Views.button(
        buttons,
        Lang.t("update_share_btn"),
        () -> {
          if (holder[0] != null) holder[0].dismiss();
          shareUpdateSummary(bodyText);
        });
    Views.button(
        buttons,
        Lang.t("update_detail_close"),
        () -> {
          if (holder[0] != null) holder[0].dismiss();
        });
    AlertDialog dialog = new AlertDialog.Builder(this).setView(box).create();
    holder[0] = dialog;
    dialog.show();
    Window w = dialog.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
      int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.9f);
      w.setLayout(Math.min(width, Views.dp(this, 520)), ViewGroup.LayoutParams.WRAP_CONTENT);
    }
  }

  /**
   * v1.3.19 (PadCTS v1.3.21 · PayCal v0.2.5 CappedScrollView parity): a ScrollView that measures
   * its content up to a maximum height (px) and scrolls beyond it — short content keeps its own
   * height. Its LayoutParams stay (MATCH_PARENT, WRAP_CONTENT) and are never changed while
   * measuring.
   */
  static final class CappedScrollView extends ScrollView {
    private int maxHeightPx;

    CappedScrollView(Context c) {
      super(c);
      setFillViewport(false);
      setVerticalScrollBarEnabled(true);
    }

    void setMaxHeight(int px) {
      int next = Math.max(0, px);
      if (next != maxHeightPx) {
        maxHeightPx = next;
        requestLayout();
      }
    }

    int getMaxHeight() {
      return maxHeightPx;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      int mode = View.MeasureSpec.getMode(heightMeasureSpec);
      int size = View.MeasureSpec.getSize(heightMeasureSpec);
      int cap = maxHeightPx;
      if (mode == View.MeasureSpec.AT_MOST || mode == View.MeasureSpec.EXACTLY) {
        if (cap <= 0 || size <= 0) cap = size;
        else cap = Math.min(cap, size);
      }
      super.onMeasure(
          widthMeasureSpec,
          View.MeasureSpec.makeMeasureSpec(Math.max(0, cap), View.MeasureSpec.AT_MOST));
    }
  }

  /**
   * v1.3.19 (PadCTS v1.3.21 · PayCal v0.2.5 FormDialogBox parity): the Liquid Glass dialog box.
   * Its height is capped at maxHeightPx (85 % of the screen from NarrowLayout.dialogMaxHeightPx);
   * before the scroll child is measured, the chrome outside it (padding · title · buttons) is
   * measured and the scroll area gets the rest of the budget (at least 72 dp) through
   * NarrowLayout.dialogScrollMaxPx.
   */
  static final class GlassDialogBox extends LinearLayout {
    private final int maxHeightPx;
    private final int minScrollPx;

    GlassDialogBox(Context c, int maxHeightPx) {
      super(c);
      this.maxHeightPx = Math.max(0, maxHeightPx);
      this.minScrollPx =
          Math.round(
              c.getResources().getDisplayMetrics().density * NarrowLayout.DIALOG_MIN_SCROLL_DP);
      setOrientation(VERTICAL);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      int mode = View.MeasureSpec.getMode(heightMeasureSpec);
      int size = View.MeasureSpec.getSize(heightMeasureSpec);
      boolean windowBounded = mode == View.MeasureSpec.AT_MOST || mode == View.MeasureSpec.EXACTLY;
      int cap = maxHeightPx;
      if (windowBounded && size > 0) cap = cap <= 0 ? size : Math.min(cap, size);
      CappedScrollView scroll = null;
      int chrome = getPaddingTop() + getPaddingBottom();
      for (int i = 0; i < getChildCount(); i++) {
        View child = getChildAt(i);
        if (child.getVisibility() == GONE) continue;
        if (child instanceof CappedScrollView) {
          scroll = (CappedScrollView) child;
          LinearLayout.LayoutParams slp = (LinearLayout.LayoutParams) child.getLayoutParams();
          chrome += slp.topMargin + slp.bottomMargin;
          continue;
        }
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) child.getLayoutParams();
        int ml = lp.leftMargin, mr = lp.rightMargin, mt = lp.topMargin, mb = lp.bottomMargin;
        int childWSpec =
            getChildMeasureSpec(
                widthMeasureSpec, getPaddingLeft() + getPaddingRight() + ml + mr, lp.width);
        int childHSpec =
            getChildMeasureSpec(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), 0, lp.height);
        child.measure(childWSpec, childHSpec);
        chrome += child.getMeasuredHeight() + mt + mb;
      }
      if (scroll != null) {
        int scrollMax = NarrowLayout.dialogScrollMaxPx(cap, chrome, minScrollPx);
        scroll.setMaxHeight(scrollMax);
        // v1.3.20 (PadRemote v0.1.39 ScreenFit.dialogBoxCapPx parity): if the fixed chrome plus
        // the 72 dp scroll floor is taller than the 85 % budget (a short window with a vertical
        // button column), grow the box to chrome + scroll so the bottom buttons stay on screen
        // and only the body scrolls.
        cap = NarrowLayout.dialogBoxCapPx(cap, chrome, scrollMax);
      }
      super.onMeasure(
          widthMeasureSpec,
          View.MeasureSpec.makeMeasureSpec(Math.max(0, cap), View.MeasureSpec.AT_MOST));
    }
  }

  /** v1.3.16: shares the [기록 요약] body (ACTION_SEND, clipboard fallback when no share sheet opens). */
  private void shareUpdateSummary(String summary) {
    if (summary == null || summary.isEmpty()) return;
    Intent send = new Intent(Intent.ACTION_SEND);
    send.setType("text/plain");
    send.putExtra(Intent.EXTRA_SUBJECT, UpdateHistory.summaryShareSubject(versionLabel()));
    send.putExtra(Intent.EXTRA_TEXT, summary);
    try {
      startActivity(Intent.createChooser(send, Lang.t("update_summary_share_chooser")));
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(summary);
      Toast.makeText(this, UpdateHistory.shareFallbackMessage(copied), Toast.LENGTH_LONG).show();
    }
  }

  /** v1.3.10: [백업 복사] — copies the screen-state backup JSON (whitelisted prefs only). */
  private void copyPrefsBackup() {
    SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    String json = PrefsBackup.export(snapshotPrefs(p));
    boolean copied = copyToClipboard(json);
    toastCopied(copied, Lang.t("settings_backup_copied_toast"));
  }

  /**
   * v1.3.10: [백업 복원] — a paste dialog whose content is validated by {@link PrefsBackup#parse}
   * before anything is written: only the whitelisted screen-state keys are applied, whitelisted
   * keys missing from the snapshot are cleared, and every unknown key or wrong value is dropped
   * (and counted in the toast). The clipboard is not modified.
   */
  private void showRestorePrefsDialog() {
    final EditText input = new EditText(this);
    input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    input.setHint(Lang.t("settings_backup_restore_hint"));
    input.setTextSize(Views.CAPTION + 1);
    input.setTextColor(ink(R.color.op_text));
    input.setHintTextColor(ink(R.color.op_text_muted));
    input.setBackground(Views.rounded(this, ink(R.color.op_surface_high), UiSpec.INNER_RADIUS));
    input.setPadding(
        Views.dp(this, UiSpec.TWO),
        Views.dp(this, UiSpec.GROUP_GAP),
        Views.dp(this, UiSpec.TWO),
        Views.dp(this, UiSpec.GROUP_GAP));
    input.setMinLines(3);
    input.setMaxLines(8);
    input.setContentDescription(Lang.t("settings_backup_restore_hint"));
    // Prefill from the clipboard only when it already holds a small backup JSON.
    try {
      ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
      if (cm != null && cm.hasPrimaryClip()) {
        ClipData clip = cm.getPrimaryClip();
        if (clip != null && clip.getItemCount() > 0) {
          CharSequence cs = clip.getItemAt(0).coerceToText(this);
          String s = cs == null ? "" : cs.toString().trim();
          if (s.startsWith("{") && s.length() <= PrefsBackup.MAX_JSON_CHARS) input.setText(s);
        }
      }
    } catch (RuntimeException ignored) {
    }
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("settings_backup_restore_title"))
        .setView(input)
        .setNegativeButton(Lang.t("settings_backup_restore_negative"), null)
        .setPositiveButton(
            Lang.t("settings_backup_restore_positive"),
            (d, w) -> {
              String text = input.getText() == null ? "" : input.getText().toString();
              PrefsBackup.Restore r = PrefsBackup.parse(text);
              if (!r.ok) {
                Toast.makeText(this, Lang.t("settings_backup_invalid_toast"), Toast.LENGTH_LONG)
                    .show();
                return;
              }
              int applied = applyPrefsBackup(r);
              String msg =
                  r.ignored > 0
                      ? Lang.f("settings_backup_restored_ignored_toast", applied, r.ignored)
                      : applied == 0
                          ? Lang.t("settings_backup_empty_toast")
                          : Lang.f("settings_backup_restored_toast", applied);
              Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
              if (Tabs.SETTINGS.equals(tab)) render();
            })
        .show();
  }

  /**
   * v1.3.10: applies a validated screen-state backup in one prefs commit — every whitelisted key
   * gets the backup's value or is removed when the snapshot omits it; nothing else is touched.
   * Returns how many whitelisted keys were written (0 when the snapshot was valid but empty).
   */
  private int applyPrefsBackup(PrefsBackup.Restore r) {
    if (r == null || !r.ok) return 0;
    int applied = 0;
    try {
      SharedPreferences prefs = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
      SharedPreferences.Editor ed = prefs.edit();
      for (String key : PrefsBackup.allKeys()) {
        if (r.values.containsKey(key)) {
          Object v = r.values.get(key);
          if (v instanceof Boolean) {
            ed.putBoolean(key, (Boolean) v);
            applied++;
          } else if (v instanceof String) {
            ed.putString(key, (String) v);
            applied++;
          }
        } else {
          ed.remove(key);
        }
      }
      ed.apply();
    } catch (RuntimeException ignored) {
    }
    return applied;
  }

  // ---- v1.3.5 type-safe prefs + toggle hygiene helpers ----

  /**
   * v1.3.7 audit (PadCTS v1.3.8 snapshotPrefs parity): guarded getAll() snapshot — a damaged
   * prefs file that makes getAll() throw falls back to an empty snapshot (every read returns its
   * default) instead of crashing the screen.
   */
  private static java.util.Map<String, ?> snapshotPrefs(SharedPreferences prefs) {
    if (prefs == null) return java.util.Collections.emptyMap();
    try {
      return prefs.getAll();
    } catch (RuntimeException e) {
      return java.util.Collections.emptyMap();
    }
  }

  /** String pref via getAll(): a wrong-typed value returns the fallback instead of throwing. */
  private static String safeStringPref(SharedPreferences prefs, String key, String def) {
    Object v = snapshotPrefs(prefs).get(key);
    return v instanceof String ? (String) v : def;
  }

  /** Boolean pref via getAll(): a wrong-typed value returns the fallback instead of throwing. */
  private static boolean safeBoolPref(SharedPreferences prefs, String key, boolean def) {
    Object v = snapshotPrefs(prefs).get(key);
    return v instanceof Boolean ? (Boolean) v : def;
  }

  /** Long pref via getAll(): a wrong-typed value returns the fallback instead of throwing. */
  private static long safeLongPref(SharedPreferences prefs, String key, long def) {
    Object v = snapshotPrefs(prefs).get(key);
    return v instanceof Long ? (Long) v : def;
  }

  /**
   * v1.3.7: removes accordion state left over from removed sections (or a damaged non-Boolean
   * value under a real key) — only {@code open.*}/{@code help.*} keys outside the
   * {@link AccordionPrefs#KEYS} whitelist; lang, theme, update and other prefs are untouched.
   */
  private void cleanOrphanAccordionPrefs() {
    try {
      SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
      java.util.List<String> stale = AccordionPrefs.staleKeys(snapshotPrefs(p));
      if (stale.isEmpty()) return;
      SharedPreferences.Editor ed = p.edit();
      for (String k : stale) ed.remove(k);
      ed.apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v1.3.5: removes the notes-expanded state and its version marker (contains() cleans any type). */
  private static void clearNotesToggle(SharedPreferences prefs) {
    if (prefs.contains(P_UPDATE_NOTES_OPEN) || prefs.contains(P_UPDATE_NOTES_VERSION)) {
      prefs.edit().remove(P_UPDATE_NOTES_OPEN).remove(P_UPDATE_NOTES_VERSION).apply();
    }
  }

  /** v1.3.5: a different release always starts collapsed and records the release it belongs to. */
  private static void syncNotesVersion(SharedPreferences prefs, String tag) {
    String recorded = safeStringPref(prefs, P_UPDATE_NOTES_VERSION, "");
    if (!tag.equals(recorded)) {
      prefs.edit().remove(P_UPDATE_NOTES_OPEN).putString(P_UPDATE_NOTES_VERSION, tag).apply();
    }
  }

  /** v1.3.5: removes the full-SHA open state and its APK marker (contains() cleans any type). */
  private static void clearShaToggle(SharedPreferences prefs) {
    if (prefs.contains(P_UPDATE_SHA_OPEN) || prefs.contains(P_UPDATE_SHA_APK)) {
      prefs.edit().remove(P_UPDATE_SHA_OPEN).remove(P_UPDATE_SHA_APK).apply();
    }
  }

  /** v1.3.5: a different pending APK file always starts collapsed and records its name. */
  private static void syncShaApk(SharedPreferences prefs, String apkName) {
    String recorded = safeStringPref(prefs, P_UPDATE_SHA_APK, "");
    if (!apkName.equals(recorded)) {
      prefs.edit().remove(P_UPDATE_SHA_OPEN).putString(P_UPDATE_SHA_APK, apkName).apply();
    }
  }

  /** v1.3.2/v1.3.3: short signing-key fingerprint (first 8…last 6 hex) of the installed app.
   * A successful non-empty read is cached for the process lifetime (SmoothOS v0.4.3 cross-patch). */
  private String installedSignerFingerprint() {
    String cached = installedSignerFpCache;
    if (!cached.isEmpty()) return cached;
    try {
      android.content.pm.PackageInfo mine =
          getPackageManager()
              .getPackageInfo(getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
      android.content.pm.SigningInfo si = mine == null ? null : mine.signingInfo;
      if (si == null) return "";
      android.content.pm.Signature[] sigs =
          si.hasMultipleSigners() ? si.getApkContentsSigners() : si.getSigningCertificateHistory();
      if (sigs == null || sigs.length == 0) return "";
      String fp = AppUpdater.shortFingerprint(AppUpdater.sha256Hex(sigs[0].toByteArray()));
      if (!fp.isEmpty()) installedSignerFpCache = fp;
      return fp;
    } catch (Exception e) {
      return "";
    }
  }

  /**
   * v1.3.2: short signing-key fingerprint (first 8…last 6 hex) of a pending APK archive.
   * v1.3.18: derived from the PackageInfo that {@link #readPendingArchive(File)} read once — this
   * method no longer calls getPackageArchiveInfo itself.
   */
  private String archiveSignerFingerprint(android.content.pm.PackageInfo archive) {
    try {
      android.content.pm.SigningInfo si = archive == null ? null : archive.signingInfo;
      if (si == null) return "";
      android.content.pm.Signature[] sigs =
          si.hasMultipleSigners() ? si.getApkContentsSigners() : si.getSigningCertificateHistory();
      if (sigs == null || sigs.length == 0) return "";
      return AppUpdater.shortFingerprint(AppUpdater.sha256Hex(sigs[0].toByteArray()));
    } catch (Exception e) {
      return "";
    }
  }

  /**
   * v1.3.17: normalized signing-certificate fingerprints of the installed app (the form
   * {@link InstallCheck} compares) — read once per process and reused by
   * {@link #signerStateFor(android.content.pm.PackageInfo)}, so verifying a waiting APK no longer
   * asks PackageManager for the installed package on every refresh. Failures and empty reads are
   * not cached.
   */
  private String installedSignerFingerprints() {
    String cached = installedSignerFingerprintsCache;
    if (!cached.isEmpty()) return cached;
    try {
      android.content.pm.PackageInfo mine =
          getPackageManager()
              .getPackageInfo(getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
      if (mine == null) return "";
      String fps = signerFingerprints(mine);
      if (!fps.isEmpty()) installedSignerFingerprintsCache = fps;
      return fps;
    } catch (Exception e) {
      return "";
    }
  }

  /**
   * v1.3.23 (PadCTS v1.3.25 · NextStop v0.1.42 parity): the installed app's versionCode, cached
   * for the process lifetime (a reinstall starts a new process). A failed read returns 0 without
   * caching so the next card render retries.
   */
  private long installedVersionCode() {
    long cached = installedVersionCodeCache;
    if (cached > 0L) return cached;
    try {
      android.content.pm.PackageInfo mine =
          getPackageManager().getPackageInfo(getPackageName(), 0);
      if (mine == null) return 0L;
      long code = mine.getLongVersionCode();
      if (code > 0L) installedVersionCodeCache = code;
      return code;
    } catch (Exception e) {
      return 0L;
    }
  }

  /**
   * v1.3.24 (SmoothOS v0.6.5 parity — installed-state cache lifecycle): drops the installed-state
   * caches (installed signer fingerprint · signing fingerprints · versionCode · waiting-APK
   * SHA/signer/meta/install caches) when the package's lastUpdateTime or versionCode changed
   * since they were filled. The pure comparison rule is {@link InstallCheck#installedStateStale};
   * a cold stamp only records the stamp, an unreadable stamp (empty) never drops anything.
   * Returns true when the caches were dropped.
   */
  private static boolean noteInstalledState(long versionCode, long lastUpdateTime) {
    String stamp = InstallCheck.installedStamp(versionCode, lastUpdateTime);
    if (stamp.isEmpty()) return false;
    synchronized (INSTALLED_STATE_LOCK) {
      if (installedStateStamp.isEmpty()) {
        installedStateStamp = stamp;
        return false;
      }
      if (!InstallCheck.installedStateStale(installedStateStamp, stamp)) return false;
      installedSignerFpCache = "";
      installedSignerFingerprintsCache = "";
      installedVersionCodeCache = 0L;
      pendingDigestCache.clear();
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      installedStateStamp = stamp;
      return true;
    }
  }

  /**
   * v1.3.24 (SmoothOS v0.6.5 parity): reads the installed package's versionCode · lastUpdateTime
   * once and drops the installed-state caches when the package changed (called from
   * {@link #onResume}, so the card refresh never calls PackageManager for this). When the caches
   * are dropped the waiting-APK fields of this screen are reset too and the pending summary is
   * rebuilt from the fresh read by the caller. An unreadable package info leaves everything as is.
   */
  private boolean refreshInstalledState() {
    try {
      android.content.pm.PackageInfo info =
          Build.VERSION.SDK_INT >= 33
              ? getPackageManager()
                  .getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0))
              : getPackageManager().getPackageInfo(getPackageName(), 0);
      if (info == null) return false;
      boolean stale = noteInstalledState(info.getLongVersionCode(), info.lastUpdateTime);
      if (stale) {
        pendingApkSha = "";
        pendingApkSignerFp = "";
        pendingApkSigner = AppUpdater.SIGNER_UNKNOWN;
        pendingApkMeta = null;
        installedSignerFp = installedSignerFingerprint();
      }
      return stale;
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return false;
    }
  }

  /**
   * Signer comparison of one archive against the installed app (AppUpdater.SIGNER_*).
   * v1.3.18: compares the PackageInfo from the single {@link #readPendingArchive(File)} read
   * instead of asking PackageManager for the archive again.
   */
  private int signerStateFor(android.content.pm.PackageInfo archive) {
    try {
      // v1.3.17: the installed side is process-cached — only the archive is inspected here.
      String mineSigners = installedSignerFingerprints();
      if (archive == null) return AppUpdater.SIGNER_UNKNOWN;
      String archiveSigners = signerFingerprints(archive);
      if (mineSigners.isEmpty() || archiveSigners.isEmpty()) return AppUpdater.SIGNER_UNKNOWN;
      boolean compatible =
          InstallCheck.sameSigners(mineSigners, archiveSigners)
              || InstallCheck.signersCoverInstalled(mineSigners, archiveSigners);
      return compatible ? AppUpdater.SIGNER_MATCH : AppUpdater.SIGNER_MISMATCH;
    } catch (Exception e) {
      return AppUpdater.SIGNER_UNKNOWN;
    }
  }

  // ---------------------------------------------------------------- GUIDE tab

  /**
   * GUIDE tab (v1.2.7): the same detailed guide, reorganised into 1 dp divider rows + collapsed
   * accordions with "?" help — no English overline, no nested card boxes. Every link, tip, step,
   * FAQ, PC command and honest limit is preserved.
   */
  private void buildGuidePage(LinearLayout page) {
    Views.header(page, Lang.t("guide_title"), null, null);
    Views.divider(page);

    LinearLayout overview =
        Views.sectionAccordion(
            page, "guide.overview", Lang.t("guide_diff_title"), Lang.t("guide_summary"), false);
    // Real-device verification badge (v1.0.0): OPD2515 · ColorOS 17 apply + soft reboot passed.
    Views.callout(
        overview,
        Views.Tone.SUCCESS,
        Lang.t("guide_verified_title"),
        Lang.t("guide_verified_text"));
    Views.callout(overview, Views.Tone.INFO, Lang.t("guide_diff_title"), Lang.t("guide_diff_text"));
    // v1.2.6 (ColorOS 17 / LiquidFont · FontMM findings): which English font paths (OPSans-En…)
    // and font XMLs (font_fallback.xml replaces the DEPRECATED fonts.xml) exist on this device,
    // plus the Play Store / Chrome / Gmail downloadable-font bypass warning.
    addColorOs17Guide(overview);
    Views.callout(
        overview,
        Views.Tone.WARNING,
        Lang.t("guide_store_title"),
        Lang.t("guide_store_text"));
    Views.body(overview, Lang.t("guide_step1"));
    Views.body(overview, Lang.t("guide_step2"));
    Views.body(overview, Lang.t("guide_step3"));
    Views.callout(
        overview,
        Views.Tone.WARNING,
        Lang.t("guide_warn_title"),
        Lang.t("guide_warn_text"));
    Views.rowDivider(page);

    // Prepare-item shortcuts: one full-width button per row (v1.3.4 large-font / 600 dp budget:
    // two buttons side by side on a 600 dp screen left ~208 dp each, less than most Korean/
    // English/Russian/Thai guide labels at 1.15×, so the one-line labels wrapped).
    LinearLayout linksPanel =
        Views.sectionAccordion(
            page, "guide.links", Lang.t("guide_req_title"), null, false);
    LinearLayout linkColumn = Views.buttonColumn(linksPanel);
    for (Guide.Link link : Guide.LINKS) {
      Button b = Views.button(linkColumn, Lang.t(link.labelKey) + " ↗", () -> openGuideLink(link));
      b.setContentDescription(Lang.t(link.labelKey));
    }
    Views.caption(linksPanel, Lang.t("guide_perm_note"));
    Views.rowDivider(page);

    // Detailed steps for first-time users.
    LinearLayout stepsPanel =
        Views.sectionAccordion(
            page, "guide.steps", Lang.t("guide_steps_title"), null, false);
    for (String[] step : Guide.STEPS) {
      Views.subheading(stepsPanel, Lang.t(step[0]));
      Views.body(stepsPanel, Lang.t(step[1]));
    }
    Views.rowDivider(page);

    // Windows PC one-click setup: PowerShell one-liner + CMD one-liner, each with a copy button.
    LinearLayout pcPanel =
        Views.sectionAccordion(
            page, "guide.pc", Lang.t("guide_pc_title"), Lang.t("guide_pc_desc"), false);
    Views.output(pcPanel, Guide.SETUP_COMMAND);
    LinearLayout psRow = Views.actions(pcPanel);
    Views.button(psRow, Lang.t("guide_pc_copy"), this::copySetupCommand);
    Views.caption(pcPanel, Lang.t("guide_pc_cmd_desc"));
    Views.output(pcPanel, Guide.SETUP_COMMAND_CMD);
    LinearLayout cmdRow = Views.actions(pcPanel);
    Views.button(cmdRow, Lang.t("guide_pc_copy_cmd"), this::copyCmdCommand);
    Views.caption(pcPanel, Lang.f("guide_pc_lang_note", Guide.setupCommandWithLang(Lang.current())));
    Views.caption(pcPanel, Lang.t("guide_pc_manual"));
    Views.rowDivider(page);

    // FAQ + cautions, then the original "good to know" notes.
    LinearLayout faqPanel =
        Views.sectionAccordion(
            page, "guide.faq", Lang.t("guide_faq_title"), null, false);
    for (String key : Guide.FAQ) Views.caption(faqPanel, Lang.t(key));
    Views.rowDivider(page);

    LinearLayout morePanel =
        Views.sectionAccordion(page, "guide.more", Lang.t("guide_more"), null, false);
    for (String key : Guide.NOTES) Views.caption(morePanel, Lang.t(key));
    footer(page);
  }

  /**
   * v1.2.6: ColorOS 17 font path check callout — lists the detected Latin font targets
   * (Roboto, SysSans-En, OPSans-En…) and font config XMLs (font_fallback.xml first, because
   * fonts.xml is marked DEPRECATED on ColorOS 17). Without root the lists cannot be read, so it
   * shows the "connect temporary root" hint instead of guessing.
   */
  private void addColorOs17Guide(LinearLayout guideCard) {
    String text;
    if (status == null || !status.rootOk) {
      text = Lang.t("guide_c17_need_root");
    } else {
      String latin = joinBaseNames(status.latinPresent);
      String xml = joinBaseNames(status.xmlPresent);
      text =
          (latin.isEmpty()
                  ? Lang.t("guide_c17_latin_none")
                  : Lang.f("guide_c17_latin_found", latin))
              + "\n"
              + (xml.isEmpty()
                  ? Lang.t("guide_c17_xml_none")
                  : Lang.f("guide_c17_xml_found", xml));
    }
    Views.callout(guideCard, Views.Tone.INFO, Lang.t("guide_c17_title"), text);
  }

  /** Comma-separated file names of detected target paths (empty for a null/empty list). */
  private static String joinBaseNames(java.util.List<String> paths) {
    if (paths == null || paths.isEmpty()) return "";
    StringBuilder sb = new StringBuilder();
    for (String p : paths) {
      if (p == null || p.trim().isEmpty()) continue;
      String name = p.trim();
      int slash = name.lastIndexOf('/');
      if (slash >= 0) name = name.substring(slash + 1);
      if (sb.length() > 0) sb.append(", ");
      sb.append(name);
    }
    return sb.toString();
  }

  /** Opens a guide link in the browser; with no browser available, copies the URL instead. */
  private void openGuideLink(Guide.Link link) {
    // v1.2.8 security: only https web URLs may reach the browser (no cleartext / intent / format
    // character tricks); a rejected link is copied instead of opened.
    if (link == null || !Guide.isWebUrl(link.url)) {
      boolean copied = link != null && copyToClipboard(link.url);
      Toast.makeText(
              this, Lang.t(copied ? "guide_link_copied" : "copy_failed_toast"), Toast.LENGTH_LONG)
          .show();
      return;
    }
    Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(link.url));
    view.addCategory(Intent.CATEGORY_BROWSABLE);
    try {
      startActivity(view);
    } catch (RuntimeException e) {
      // ActivityNotFoundException (no browser), or a SecurityException on unusual ROMs.
      boolean copied = copyToClipboard(link.url);
      Toast.makeText(
              this, Lang.t(copied ? "guide_link_copied" : "copy_failed_toast"), Toast.LENGTH_LONG)
          .show();
    }
  }

  /** Copies the Windows PowerShell one-line setup command and tells the user what to do next. */
  private void copySetupCommand() {
    boolean copied = copyToClipboard(Guide.SETUP_COMMAND);
    Toast.makeText(
            this, Lang.t(copied ? "guide_pc_copied" : "copy_failed_toast"), Toast.LENGTH_LONG)
        .show();
  }

  /** Copies the Windows Command Prompt (CMD) one-line setup command. */
  private void copyCmdCommand() {
    boolean copied = copyToClipboard(Guide.SETUP_COMMAND_CMD);
    Toast.makeText(
            this, Lang.t(copied ? "guide_pc_copied_cmd" : "copy_failed_toast"), Toast.LENGTH_LONG)
        .show();
  }

  /**
   * Copies plain text (a guide URL or the PowerShell command) to the system clipboard.
   *
   * <p>v1.3.4 audit (PadCTS v1.3.5 · NextStop v0.1.25 cross-patch): a null or empty text is
   * refused before touching the clipboard (the old void helper let every caller show a "copied"
   * toast even when nothing usable was copied). A missing ClipboardManager, a null ClipData or any
   * RuntimeException (e.g. SecurityException on a restricted ROM) returns false, and the caller
   * shows the honest failure toast instead.
   */
  private boolean copyToClipboard(String text) {
    if (text == null || text.isEmpty()) return false;
    try {
      ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
      if (cm == null) return false;
      ClipData clip = ClipData.newPlainText("PadFont", text);
      if (clip == null) return false;
      cm.setPrimaryClip(clip);
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /**
   * LANGUAGE panel (Settings tab): "auto" (device locale) plus the six supported languages, each
   * shown in its own language. Tapping stores the picker value in SharedPreferences("ui").lang and
   * recreates so the whole screen switches immediately. Locked while an action or check is running.
   */
  private void buildLanguageCard(LinearLayout body) {
    final String stored = Lang.selectedValue(langStore());
    final boolean locked = working();
    LinearLayout autoRow = pairRow(body);
    Button autoBtn =
        Lang.AUTO.equals(stored)
            ? Views.selectedButton(
                autoRow, "✓ " + Lang.t("lang_auto"), () -> chooseLanguage(Lang.AUTO))
            : Views.button(autoRow, Lang.t("lang_auto"), () -> chooseLanguage(Lang.AUTO));
    autoBtn.setEnabled(!locked);
    autoBtn.setAlpha(locked ? 0.5f : 1f);
    for (int r = 0; r < 3; r++) {
      LinearLayout row = pairRow(body);
      for (int c = 0; c < 2; c++) {
        int idx = r * 2 + c;
        final String code = Lang.CODES[idx];
        String name = Lang.NATIVE_NAMES[idx];
        boolean selected = code.equals(stored);
        Button b =
            selected
                ? Views.selectedButton(row, "✓ " + name, () -> chooseLanguage(code))
                : Views.button(row, name, () -> chooseLanguage(code));
        b.setEnabled(!locked);
        b.setAlpha(locked ? 0.5f : 1f);
      }
    }
  }

  /**
   * Always-horizontal multi-button row (language picker, theme, glass level and guide links).
   */
  private LinearLayout pairRow(LinearLayout parent) {
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    parent.addView(row, lp);
    return row;
  }

  // ---------------------------------------------------------------- launcher icon

  private void buildIconCard(LinearLayout body) {
    boolean locked = working();
    // v1.1.6: 5 icon cells are ~58 dp wide at 360 dp, narrower than the longest 12 sp labels
    // (Thai "ไทเทเนียม" ≈ 96 dp, Japanese "バーガンディ" ≈ 72 dp), which clipped the single-line
    // label. Narrow windows use 3 columns per row (3 + 2 with an empty spacer so all cells keep
    // the same width); full-width screens keep the 5-up row.
    final int columns =
        NarrowLayout.iconColumns(getResources().getConfiguration().screenWidthDp);
    for (int start = 0; start < IconChoice.OPTIONS.length; start += columns) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
      int end = Math.min(start + columns, IconChoice.OPTIONS.length);
      for (int i = start; i < end; i++) {
        IconChoice.Option opt = IconChoice.OPTIONS[i];
        boolean selected = opt.id.equals(iconId);
        row.addView(
            iconOptionCell(opt, selected, locked), new LinearLayout.LayoutParams(0, -2, 1f));
      }
      // Keep the last row's cells the same width as the full rows.
      for (int i = end - start; i < columns; i++) {
        row.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1f));
      }
      body.addView(row);
    }
    if (iconError != null) {
      Views.callout(body, Views.Tone.DANGER, Lang.t("icon_failed_title"), iconError);
    }
    Views.caption(body, Lang.t("icon_launcher_delay"));
  }

  private View iconOptionCell(
      final IconChoice.Option opt, boolean selected, boolean locked) {
    LinearLayout cell = new LinearLayout(this);
    cell.setOrientation(LinearLayout.VERTICAL);
    cell.setGravity(Gravity.CENTER_HORIZONTAL);
    cell.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, Views.dp(this, UiSpec.GROUP_GAP));
    cell.setClickable(true);
    cell.setFocusable(true);
    cell.setEnabled(!locked);
    cell.setAlpha(locked ? 0.5f : 1f);
    final String optLabel = IconChoice.labelFor(opt.id);
    cell.setContentDescription(
        optLabel + (selected ? Lang.t("icon_selected_suffix") : Lang.t("icon_choose_suffix")));
    cell.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(ink(R.color.op_outline)),
            null,
            Views.rounded(this, 0xffffffff, UiSpec.INNER_RADIUS)));
    cell.setOnClickListener(v -> selectIcon(opt.id));

    int thumbSize = Views.dp(this, 48);
    FrameLayout wrap = new FrameLayout(this);
    GradientDrawable thumbBg = Views.rounded(this, 0x00000000, UiSpec.INNER_RADIUS);
    thumbBg.setStroke(
        Views.dp(this, selected ? 2 : 1),
        ink(selected ? R.color.op_primary : R.color.op_outline));
    ImageView thumb = new ImageView(this);
    thumb.setImageResource(previewIconRes(opt.id));
    thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
    thumb.setBackground(thumbBg);
    thumb.setClipToOutline(true);
    thumb.setContentDescription(Lang.f("icon_label_suffix", optLabel));
    wrap.addView(thumb, new FrameLayout.LayoutParams(thumbSize, thumbSize));
    if (selected) {
      ImageView badge = new ImageView(this);
      badge.setImageResource(R.drawable.op_ic_check_circle);
      badge.setImageTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
      badge.setBackground(Views.rounded(this, ink(R.color.op_surface), UiSpec.PILL_RADIUS));
      badge.setContentDescription(Lang.t("icon_selected_desc"));
      FrameLayout.LayoutParams bp =
          new FrameLayout.LayoutParams(Views.dp(this, UiSpec.ICON_HINT), Views.dp(this, UiSpec.ICON_HINT));
      bp.gravity = Gravity.TOP | Gravity.END;
      wrap.addView(badge, bp);
    }
    cell.addView(wrap, new LinearLayout.LayoutParams(thumbSize, thumbSize));

    TextView label = new TextView(this);
    label.setText(optLabel);
    label.setTextSize(
        NarrowLayout.iconLabelSp(getResources().getConfiguration().screenWidthDp));
    label.setTypeface(
        selected ? Views.medium() : Typeface.create("sans-serif", Typeface.NORMAL));
    label.setTextColor(ink(selected ? R.color.op_primary : R.color.op_text_secondary));
    label.setGravity(Gravity.CENTER);
    // v1.2.9 large-font audit (PadCTS v1.2.8 parity): at a big system font a 12 sp icon name
    // ellipsized to one line; wrap it onto two lines instead.
    label.setSingleLine(true);
    if (getResources().getConfiguration().fontScale > 1.3f) {
      label.setSingleLine(false);
      label.setMaxLines(2);
    }
    label.setEllipsize(TextUtils.TruncateAt.END);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
    lp.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    cell.addView(label, lp);
    return cell;
  }

  /**
   * In-app drawable for an icon id (top-bar logo and the ICON card thumbnails). Mirrors
   * {@link IconChoice#inAppDrawableName(String)}: ic_padfont_icon_<id>, amber for unknown ids.
   */
  private static int inAppIconRes(String id) {
    String name = IconChoice.inAppDrawableName(id);
    switch (name) {
      case "ic_padfont_icon_cobalt":
        return R.drawable.ic_padfont_icon_cobalt;
      case "ic_padfont_icon_sage":
        return R.drawable.ic_padfont_icon_sage;
      case "ic_padfont_icon_titanium":
        return R.drawable.ic_padfont_icon_titanium;
      case "ic_padfont_icon_burgundy":
        return R.drawable.ic_padfont_icon_burgundy;
      default:
        return R.drawable.ic_padfont_icon_amber;
    }
  }

  /** Preview thumbnail for the ICON card — the same drawable the header logo uses. */
  private static int previewIconRes(String id) {
    return inAppIconRes(id);
  }

  /**
   * Reads which launcher alias is currently enabled in PackageManager so the card reflects the
   * real launcher entry (and the stored preference is only a hint). Falls back to the stored id
   * and then to amber when nothing is explicitly enabled.
   */
  private String enabledIconFromPackage() {
    PackageManager pm = getPackageManager();
    String pkg = getPackageName();
    for (IconChoice.Option o : IconChoice.OPTIONS) {
      int state;
      try {
        state =
            pm.getComponentEnabledSetting(new ComponentName(pkg, pkg + "." + o.alias));
      } catch (RuntimeException e) {
        state = PackageManager.COMPONENT_ENABLED_STATE_DEFAULT;
      }
      boolean enabled =
          state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
              || (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                  && IconChoice.DEFAULT_ID.equals(o.id));
      if (enabled) return o.id;
    }
    String stored =
        safeStringPref(
            getSharedPreferences(IconChoice.PREFS, Context.MODE_PRIVATE),
            IconChoice.KEY,
            IconChoice.DEFAULT_ID);
    return IconChoice.normalize(stored);
  }

  /**
   * Switches the launcher icon by enabling exactly one {@code <activity-alias>} and disabling the
   * other four (DONT_KILL_APP keeps this screen alive). Runs on the main thread and only touches
   * PackageManager — no su work — and is locked while a root action or check is in flight so the
   * UI cannot change underneath it.
   */
  private void selectIcon(final String id) {
    if (working()) return;
    final String target = IconChoice.normalize(id);
    if (!IconChoice.needsSwitch(iconId, target)) return;
    PackageManager pm = getPackageManager();
    final String pkg = getPackageName();
    try {
      // Enable the chosen alias first: the launcher never sees zero PadFont entry points.
      for (String alias : IconChoice.componentsToEnable(target)) {
        pm.setComponentEnabledSetting(
            new ComponentName(pkg, pkg + "." + alias),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP);
      }
      for (String alias : IconChoice.componentsToDisable(target)) {
        pm.setComponentEnabledSetting(
            new ComponentName(pkg, pkg + "." + alias),
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP);
      }
    } catch (RuntimeException e) {
      iconError = e.getMessage() == null ? e.toString() : e.getMessage();
      render();
      return;
    }
    iconId = target;
    iconError = null;
    getSharedPreferences(IconChoice.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(IconChoice.KEY, target)
        .apply();
    Toast.makeText(
            this,
            Lang.f("icon_switched_toast", IconChoice.labelFor(target)),
            Toast.LENGTH_SHORT)
        .show();
    render();
  }

  /**
   * "v1.0.0" taken from the installed APK's versionName. The footer used to be a hand-edited
   * literal, so any version bump that forgot to edit it (as happened to PadCTS v0.1.5) would show
   * the wrong version; read it from the package so the footer can never drift from the manifest
   * version again.
   */
  private String versionLabel() {
    try {
      String v =
          Build.VERSION.SDK_INT >= 33
              ? getPackageManager()
                  .getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0))
                  .versionName
              : getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
      return v == null || v.trim().isEmpty() ? "" : "v" + v.trim();
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "";
    }
  }

  /**
   * v1.2.5 (issue #1): the "compare my sentence" block inside the FONT card. The EditText keeps
   * the sentence only in {@link #compareSentence} (memory for this screen; never persisted). The
   * same text is drawn in two panels with the same preview font size (v1.3.0+, 12–40 sp default
   * 22 sp, see {@link PreviewSize}): the default (currently applied) system typeface and the
   * picked font file. When the picked
   * font's cmap does not map some characters, the system draws them with a fallback typeface —
   * the warning callout lists those characters and says so instead of claiming the font
   * supports them. Example chips fill the field with batchim / ₩ ℃ / arrow / digit / mixed lines.
   */
  private void buildCompareBlock(LinearLayout pickCard, final Typeface tf) {
    final EditText input = new EditText(this);
    input.setSingleLine(true);
    input.setMaxLines(1);
    input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_NORMAL);
    input.setImeOptions(EditorInfo.IME_ACTION_DONE);
    input.setHint(Lang.t("compare_hint"));
    input.setTextSize(Views.BODY);
    input.setTextColor(ink(R.color.op_text));
    input.setHintTextColor(ink(R.color.op_text_muted));
    input.setBackground(Views.rounded(this, ink(R.color.op_surface_high), UiSpec.INNER_RADIUS));
    input.setPadding(
        Views.dp(this, UiSpec.TWO),
        Views.dp(this, UiSpec.GROUP_GAP),
        Views.dp(this, UiSpec.TWO),
        Views.dp(this, UiSpec.GROUP_GAP));
    input.setMinimumHeight(Views.dp(this, UiSpec.TOUCH_MIN));
    input.setContentDescription(Lang.t("compare_input_desc"));
    // v1.3.5: match the field to the preview — the filter caps the input at 80 code points
    // (CompareSample.MAX_CODE_POINTS) and drops controls/lone surrogates as it is entered, so the
    // field no longer shows characters the preview silently ignored.
    input.setFilters(
        new InputFilter[] {
          new InputFilter() {
            @Override
            public CharSequence filter(
                CharSequence source,
                int start,
                int end,
                android.text.Spanned dest,
                int dstart,
                int dend) {
              return CompareSample.filterInsert(dest, dstart, dend, source, start, end);
            }
          }
        });
    input.setText(compareSentence);
    try {
      input.setSelection(input.getText().length());
    } catch (RuntimeException ignored) {
    }
    LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
    ilp.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    pickCard.addView(input, ilp);
    Views.caption(pickCard, Lang.t("compare_limit_note"));

    final boolean sideBySide = Views.wide(this);
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(sideBySide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
    pickCard.addView(row, new LinearLayout.LayoutParams(-1, -2));
    final String pickedLabel =
        Lang.f(
            "compare_candidate_label",
            pickedName == null ? Lang.t("picked_font_fallback") : pickedName);
    // v1.3.0: both compare panels follow the preview font size setting (12–40 sp, default 22 sp).
    final int compareSizeSp = previewSp();
    final TextView defaultView =
        comparePanel(row, Lang.t("compare_default_label"), sideBySide, 0, null, compareSizeSp);
    final TextView pickedView =
        comparePanel(row, pickedLabel, sideBySide, 1, tf, compareSizeSp);

    final LinearLayout warnBox = new LinearLayout(this);
    warnBox.setOrientation(LinearLayout.VERTICAL);
    pickCard.addView(warnBox, new LinearLayout.LayoutParams(-1, -2));

    final TextView note = new TextView(this);
    note.setTextSize(Views.CAPTION);
    note.setTextColor(ink(R.color.op_text_muted));
    note.setLineSpacing(0, 1.15f);
    note.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    pickCard.addView(note);

    final FontInspector.Coverage coverage = pickedCoverage;
    final Runnable update =
        () ->
            renderCompareState(
                defaultView, pickedView, warnBox, note, pickedLabel, tf, coverage, compareSizeSp);
    input.addTextChangedListener(
        new TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {}

          @Override
          public void afterTextChanged(Editable s) {
            compareSentence = CompareSample.sanitizeInput(s == null ? "" : s.toString());
            update.run();
          }
        });

    ViewGroup chips = Views.chipFlow(this);
    chips.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    for (int i = 0; i < CompareSample.CHIP_SENTENCES.length && i < CompareSample.CHIP_KEYS.length; i++) {
      final String sentence = CompareSample.CHIP_SENTENCES[i];
      chips.addView(
          Views.actionChip(
              this,
              Lang.t(CompareSample.CHIP_KEYS[i]),
              () -> {
                compareSentence = sentence;
                input.setText(sentence);
                try {
                  input.setSelection(input.getText().length());
                } catch (RuntimeException ignored) {
                }
              }));
    }
    chips.addView(
        Views.actionChip(
            this,
            Lang.t("compare_chip_reset"),
            () -> {
              compareSentence = "";
              input.setText("");
            }));
    pickCard.addView(chips, new LinearLayout.LayoutParams(-1, -2));
    Views.caption(pickCard, Lang.t("compare_privacy_note"));
    update.run();
  }

  /** Preview font size (sp) saved in Settings (12–40, default 22). */
  private int previewSp() {
    return PreviewSize.fromStore(langStore());
  }

  /**
   * One comparison panel (label + sentence) drawn with {@code tf} (null = system default) at the
   * given preview font size in sp ({@link PreviewSize}; clamped to 12–40).
   */
  private TextView comparePanel(
      LinearLayout row, String label, boolean sideBySide, int index, Typeface tf, int sp) {
    LinearLayout panel = new LinearLayout(this);
    panel.setOrientation(LinearLayout.VERTICAL);
    panel.setBackground(Views.rounded(this, ink(R.color.op_surface_high), UiSpec.INNER_RADIUS));
    panel.setPadding(
        Views.dp(this, UiSpec.TWO),
        Views.dp(this, UiSpec.TWO),
        Views.dp(this, UiSpec.TWO),
        Views.dp(this, UiSpec.TWO));
    TextView cap = new TextView(this);
    cap.setText(label);
    cap.setTextSize(Views.CAPTION);
    cap.setTypeface(Views.medium());
    cap.setTextColor(ink(R.color.op_text_secondary));
    cap.setSingleLine(true);
    cap.setEllipsize(TextUtils.TruncateAt.END);
    panel.addView(cap);
    TextView text = new TextView(this);
    text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, PreviewSize.clamp(sp));
    text.setLineSpacing(0, 1.15f);
    text.setTextColor(ink(R.color.op_text));
    text.setTypeface(tf == null ? Typeface.DEFAULT : tf);
    text.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    panel.addView(text);
    LinearLayout.LayoutParams lp;
    if (sideBySide) {
      lp = new LinearLayout.LayoutParams(0, -2, 1f);
      lp.setMargins(index == 0 ? 0 : Views.dp(this, UiSpec.GROUP_GAP), Views.dp(this, UiSpec.GROUP_GAP), index == 0 ? Views.dp(this, UiSpec.GROUP_GAP) : 0, 0);
    } else {
      lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    }
    row.addView(panel, lp);
    return text;
  }

  /** Updates both panels and the honest fallback / coverage line for the current sentence. */
  private void renderCompareState(
      TextView defaultView,
      TextView pickedView,
      LinearLayout warnBox,
      TextView note,
      String pickedLabel,
      Typeface tf,
      FontInspector.Coverage coverage,
      int sp) {
    String sentence = CompareSample.normalize(compareSentence);
    defaultView.setText(sentence);
    pickedView.setText(sentence);
    // v1.3.4 TalkBack: read the preview font size with each panel so a screen-reader user knows
    // that both sides use the same 12–40 sp preview size (the panels are text-replaced, not sized).
    String sizeLabel = PreviewSize.label(sp);
    defaultView.setContentDescription(
        Lang.t("compare_default_label") + ", " + sizeLabel + ", " + sentence);
    pickedView.setContentDescription(pickedLabel + ", " + sizeLabel + ", " + sentence);
    warnBox.removeAllViews();
    if (tf == null) {
      note.setText(Lang.t("compare_read_failed_note"));
      return;
    }
    if (coverage == null) {
      note.setText(Lang.t("compare_coverage_unknown"));
      return;
    }
    int[] missing = coverage.missing(sentence);
    if (missing.length == 0) {
      note.setText(Lang.t("compare_all_supported"));
      return;
    }
    Views.callout(
        warnBox,
        Views.Tone.WARNING,
        Lang.t("compare_fallback_title"),
        Lang.f(
            "compare_fallback_text",
            CompareSample.glyphList(missing, CompareSample.MAX_GLYPHS_LISTED)));
    note.setText(Lang.t("compare_fallback_note"));
  }

  private String applyBlockedReason(boolean rooted, String compatErr) {
    if (status == null) return Lang.t("blocked_checking_status");
    if (checkingItem != null) return Lang.t("blocked_checking_item");
    if (!status.rootOk) return Lang.t("blocked_no_root");
    if (!status.nsenterOk) return Lang.t("blocked_no_nsenter");
    if (pickedFile == null || pickedInfo == null) return Lang.t("blocked_no_font");
    if (compatErr != null) return Lang.t("blocked_incompatible");
    return null;
  }

  private static String scopeDescription(String scope) {
    if (FontInspector.SCOPE_KOREAN.equals(scope)) return Lang.t("scope_desc_korean");
    if (FontInspector.SCOPE_LATIN.equals(scope)) return Lang.t("scope_desc_latin");
    return Lang.t("scope_desc_all");
  }

  private static String axesLabel(FontInspector.Info info) {
    if (info.hasWghtAxis && info.hasItalAxis) return Lang.t("axes_var_wght_ital");
    if (info.hasWghtAxis) return Lang.t("axes_var_wght");
    if (info.hasItalAxis) return Lang.t("axes_var_ital");
    return Lang.t("axes_static");
  }

  private static String sizeLabel(long bytes) {
    if (bytes < 1024L * 1024L) return Lang.f("size_kb", bytes / 1024.0);
    return Lang.f("size_mb", bytes / (1024.0 * 1024.0));
  }

  // ---------------------------------------------------------------- status / refresh

  private boolean working() {
    // v1.1.4: a download/install in flight blocks theme/language/icon switches so the screen does
    // not change under the installer flow (the download itself also survives a recreate through
    // UPDATE_DOWNLOAD, v1.1.7).
    return busy || checkingItem != null || updateDownloading;
  }

  private void onRefreshClick() {
    if (busy || statusLoading || checkingItem != null) return;
    checkedItem = null;
    refreshStatus();
  }

  /**
   * Re-checks one readiness checklist item immediately. Ignored while another root action or
   * check is in flight so two su calls never overlap and the single worker thread stays serial.
   */
  private void onItemCheckClick(String item) {
    if (busy || statusLoading || checkingItem != null) return;
    if (!Readiness.validItem(item)) return;
    final FontRepository.Status base = status;
    checkingItem = item;
    checkedItem = null;
    render();
    worker.submit(
        () -> {
          final FontRepository.Status next;
          try {
            next = repo.check(item, base);
          } catch (Throwable t) {
            final String msg = t.getMessage() == null ? t.toString() : t.getMessage();
            postUi(
                () -> {
                  checkingItem = null;
                  statusReadError = Diagnostics.clip(msg, 200);
                  render();
                });
            return;
          }
          postUi(
              () -> {
                checkingItem = null;
                if (next != null) status = next;
                statusReadError = null;
                checkedItem = item;
                render();
              });
        });
  }

  private void addCheckCallout(LinearLayout parent, Readiness.Callout c) {
    if (c == null) return;
    Views.callout(parent, toneFor(c.level), c.title, c.text);
  }

  private static Views.Tone toneFor(Readiness.Level level) {
    if (level == Readiness.Level.OK) return Views.Tone.SUCCESS;
    if (level == Readiness.Level.WARN) return Views.Tone.WARNING;
    if (level == Readiness.Level.FAIL) return Views.Tone.DANGER;
    return Views.Tone.INFO;
  }

  private void refreshStatus() {
    statusLoading = true;
    render();
    worker.submit(
        () -> {
          final FontRepository.Status st;
          final String err;
          try {
            st = repo.read();
            err = null;
          } catch (Throwable t) {
            final String msg = t.getMessage() == null ? t.toString() : t.getMessage();
            postUi(
                () -> {
                  statusLoading = false;
                  statusReadError = Diagnostics.clip(msg, 200);
                  render();
                });
            return;
          }
          postUi(
              () -> {
                status = st;
                statusLoading = false;
                statusReadError = err;
                render();
              });
        });
  }

  /** Re-reads status after an action without flashing the "loading" caption. */
  private void refreshStatusQuiet() {
    if (statusLoading || checkingItem != null) return;
    worker.submit(
        () -> {
          final FontRepository.Status st;
          try {
            st = repo.read();
          } catch (Throwable t) {
            return;
          }
          postUi(
              () -> {
                status = st;
                statusReadError = null;
                render();
              });
        });
  }

  // ---------------------------------------------------------------- file picking

  private void pickFont() {
    if (working()) return;
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("*/*");
    try {
      startActivityForResult(i, REQ_PICK);
    } catch (Exception e) {
      problem = Lang.f("pick_open_failed", String.valueOf(e));
      render();
    }
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode != REQ_PICK || resultCode != RESULT_OK || data == null || data.getData() == null) {
      return;
    }
    final Uri uri = data.getData();
    // v1.3.0 audit: the document-provider display name is untrusted text shown in the hero,
    // compare label and apply dialog, so strip controls/bidi and bound it (Diagnostics.clip).
    final String displayName = Diagnostics.clip(queryDisplayName(uri), 80);
    busy = true;
    busyText = Lang.t("busy_loading_font");
    notice = null;
    problem = null;
    render();
    worker.submit(
        () -> {
          File dst = new File(getCacheDir(), "picked-font.ttf");
          // v1.2.9: copy to a temp file first and rename only after inspect succeeds, so a failed
          // or partial copy no longer truncates the last good cached preview / preview cache.
          File tmp = new File(getCacheDir(), "picked-font.ttf.tmp");
          FontInspector.Info info = null;
          FontInspector.Coverage cov = null;
          String err = null;
          try {
            copyUri(uri, tmp);
            info = FontInspector.inspect(tmp);
            cov = coverageQuiet(tmp);
            if (!tmp.renameTo(dst)) {
              // rename(2) replaces the destination atomically; fall back only if refused.
              if (dst.exists()) dst.delete();
              if (!tmp.renameTo(dst)) throw new IOException("rename failed: picked-font.ttf");
            }
          } catch (Exception e) {
            //noinspection ResultOfMethodCallIgnored
            tmp.delete();
            err = e.getMessage() == null ? e.toString() : e.getMessage();
          }
          final FontInspector.Info finfo = info;
          final FontInspector.Coverage fcov = cov;
          final String ferr = err;
          final String fname = PickedCache.displayName(displayName);
          final long fsize = dst.length();
          postUi(
              () -> {
                busy = false;
                if (ferr != null) {
                  // v1.3.0 audit: a failed pick no longer wipes the previous still-valid preview
                  // (its cache copy picked-font.ttf was left intact by the .tmp rename); only the
                  // error callout changes, so the hero/compare keep showing the last good font.
                  pickedError = ferr;
                } else {
                  pickedFile = dst;
                  pickedInfo = finfo;
                  pickedCoverage = fcov;
                  pickedName = fname;
                  pickedError = null;
                  // v1.2.9: remember the display name + cache size so the preview survives an app
                  // restart without the original URI permission.
                  savePickedCache(fname, fsize);
                  if (finfo.hasKorean && finfo.hasLatin) scope = FontInspector.SCOPE_ALL;
                  else if (finfo.hasKorean) scope = FontInspector.SCOPE_KOREAN;
                  else if (finfo.hasLatin) scope = FontInspector.SCOPE_LATIN;
                }
                render();
              });
        });
  }

  /** v1.2.9: remembers the last successfully picked font's cache copy (display name + size). */
  private void savePickedCache(String name, long size) {
    getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(P_PICKED_NAME, PickedCache.cleanName(name))
        .putLong(P_PICKED_SIZE, size > 0 ? size : -1L)
        .apply();
  }

  /** v1.2.9: drops the remembered preview when the cached copy is missing or unreadable. */
  private void clearPickedCache() {
    getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE)
        .edit()
        .remove(P_PICKED_NAME)
        .remove(P_PICKED_SIZE)
        .apply();
  }

  /**
   * v1.3.4 audit: drops the remembered preview AND its stale cache copy. Before, a missing, empty,
   * size-mismatched or corrupt {@code picked-font.ttf} cleared only the prefs and left the file
   * (up to 48 MB) in the cache folder for good.
   */
  private void discardPickedCache(File cache) {
    clearPickedCache();
    if (cache != null && cache.exists()) {
      //noinspection ResultOfMethodCallIgnored
      cache.delete();
    }
  }

  /**
   * v1.2.9: restores the last picked font's preview after the app is reopened (fresh process):
   * the cache copy picked-font.ttf plus its saved display name and size are re-inspected off the
   * main thread, so the hero and compare preview show that font again without the original
   * document URI permission. A missing or size-mismatched copy drops the stale name instead.
   */
  private void restorePickedCache() {
    // v1.3.0 audit: a process killed mid-copy leaves picked-font.ttf.tmp (up to 48 MB) in the
    // cache; drop it on every start instead of waiting for the next pick to overwrite it.
    File leftover = new File(getCacheDir(), "picked-font.ttf.tmp");
    if (leftover.exists()) {
      //noinspection ResultOfMethodCallIgnored
      leftover.delete();
    }
    if (pickedFile != null) return;
    SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    // v1.3.4 audit + v1.3.5: prefs are plain XML on disk — wrong-typed values read through
    // getAll() instanceof checks never throw ClassCastException on the start screen.
    String storedName = safeStringPref(p, P_PICKED_NAME, "");
    long size = safeLongPref(p, P_PICKED_SIZE, -1L);
    // v1.3.0 audit: re-sanitize the stored name (controls/bidi, 80 chars) before it reaches the UI.
    String name = PickedCache.cleanName(storedName);
    final File cache = new File(getCacheDir(), "picked-font.ttf");
    if (name.isEmpty()) {
      // No usable name: drop the remembered entry (and any orphaned cache file).
      if (!name.equals(storedName == null ? "" : storedName) || cache.exists()) {
        discardPickedCache(cache);
      }
      return;
    }
    // v1.3.4 (PickedCache boundary rules): empty/missing file, a file over the 48 MB font cap or
    // a size that disagrees with the stored size means the cache copy is not the font we remember.
    if (!PickedCache.cacheUsable(cache.isFile() ? cache.length() : -1L, size)) {
      discardPickedCache(cache);
      return;
    }
    pickedFile = cache;
    pickedName = name;
    pickedError = null;
    worker.submit(
        () -> {
          FontInspector.Info info;
          FontInspector.Coverage cov;
          String err = null;
          try {
            info = FontInspector.inspect(cache);
            cov = coverageQuiet(cache);
          } catch (Exception e) {
            err = e.getMessage() == null ? e.toString() : e.getMessage();
            info = null;
            cov = null;
          }
          final FontInspector.Info fi = info;
          final FontInspector.Coverage fc = cov;
          final String ferr = err;
          postUi(
              () -> {
                if (pickedFile != cache) return;
                if (ferr != null) {
                  pickedFile = null;
                  pickedName = null;
                  pickedInfo = null;
                  pickedCoverage = null;
                  pickedError = ferr;
                  discardPickedCache(cache);
                } else {
                  pickedInfo = fi;
                  pickedCoverage = fc;
                  pickedError = null;
                  if (FontInspector.compatibilityError(fi, scope) != null) {
                    if (fi.hasKorean && fi.hasLatin) scope = FontInspector.SCOPE_ALL;
                    else if (fi.hasKorean) scope = FontInspector.SCOPE_KOREAN;
                    else if (fi.hasLatin) scope = FontInspector.SCOPE_LATIN;
                  }
                }
                render();
              });
        });
  }

  /** Reads the picked font's cmap coverage for the compare preview; null when unreadable. */
  private static FontInspector.Coverage coverageQuiet(File font) {
    try {
      return FontInspector.coverage(font);
    } catch (Throwable ignored) {
      return null;
    }
  }

  /** Re-reads cmap coverage after a screen recreation restored the already-inspected font. */
  private void restoreCoverage(final File f) {
    worker.submit(
        () -> {
          final FontInspector.Coverage cov = coverageQuiet(f);
          postUi(
              () -> {
                if (pickedFile == f && pickedCoverage != cov) {
                  pickedCoverage = cov;
                  render();
                }
              });
        });
  }

  private String queryDisplayName(Uri uri) {
    try (Cursor c =
        getContentResolver().query(uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
      if (c != null && c.moveToFirst()) {
        int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
        if (idx >= 0) return c.getString(idx);
      }
    } catch (Exception ignored) {
    }
    return null;
  }

  private void copyUri(Uri uri, File dst) throws IOException {
    try (InputStream in = getContentResolver().openInputStream(uri)) {
      if (in == null) throw new IOException(Lang.t("err_open_file"));
      try (OutputStream out = new FileOutputStream(dst)) {
        byte[] buf = new byte[64 * 1024];
        int total = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
          total += n;
          if (total > MAX_PICKED_BYTES) throw new IOException(Lang.t("err_too_large"));
          out.write(buf, 0, n);
        }
      }
    }
  }

  private String readAsset(String path) {
    try (InputStream in = getAssets().open(path)) {
      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
      return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
    } catch (Exception e) {
      return "#!/system/bin/sh\nexit 1\n";
    }
  }

  // ---------------------------------------------------------------- actions

  private void confirmApply() {
    if (working() || pickedFile == null || pickedInfo == null) return;
    String compat = FontInspector.compatibilityError(pickedInfo, scope);
    if (compat != null) {
      problem = compat;
      render();
      return;
    }
    if (status == null || !status.rootOk) {
      problem = Lang.t("err_root_not_connected_retry");
      render();
      return;
    }
    if (!status.nsenterOk) {
      problem = Lang.t("err_no_nsenter_apply");
      render();
      return;
    }
    final String fname = pickedName == null ? Lang.t("picked_font_fallback") : pickedName;
    // v1.2.6: link the compare sentence into the apply confirmation — the sentence, the cmap
    // coverage summary (missing glyphs fall back to the system font) and a grouped breakdown of
    // the missing characters are shown before the user commits.
    final String sentence = CompareSample.normalize(compareSentence);
    final int[] missing = pickedCoverage == null ? null : pickedCoverage.missing(sentence);

    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    int boxPad = Views.dp(this, UiSpec.DIALOG_PADDING);
    box.setPadding(boxPad, Views.dp(this, UiSpec.GROUP_GAP), boxPad, 0);

    TextView message = new TextView(this);
    message.setText(Lang.f("dialog_apply_message", fname, FontInspector.scopeLabel(scope)));
    message.setTextSize(Views.BODY);
    message.setTextColor(ink(R.color.op_text_secondary));
    message.setLineSpacing(0, 1.2f);
    box.addView(message);

    Views.heading(box, Lang.t("apply_confirm_compare_title"));
    TextView sentenceView = new TextView(this);
    sentenceView.setText(Lang.f("apply_confirm_sentence_label", sentence));
    // v1.3.4: the confirmation sentence follows the preview font size (12–40 sp, default 22 sp) so
    // what you tuned in the Home preview and compare panels is what you check before applying.
    sentenceView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, PreviewSize.clamp(previewSp()));
    sentenceView.setTextColor(ink(R.color.op_text));
    sentenceView.setLineSpacing(0, 1.15f);
    Typeface preview = null;
    if (pickedFile != null) {
      try {
        preview = Typeface.createFromFile(pickedFile);
      } catch (Throwable ignored) {
      }
    }
    if (preview != null) sentenceView.setTypeface(preview);
    sentenceView.setBackground(Views.rounded(this, ink(R.color.op_surface_high), UiSpec.INNER_RADIUS));
    sentenceView.setPadding(
        Views.dp(this, UiSpec.TWO),
        Views.dp(this, UiSpec.GROUP_GAP),
        Views.dp(this, UiSpec.TWO),
        Views.dp(this, UiSpec.GROUP_GAP));
    LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(-1, -2);
    svLp.setMargins(0, 0, 0, Views.dp(this, UiSpec.GROUP_GAP));
    box.addView(sentenceView, svLp);

    final LinearLayout breakdown = new LinearLayout(this);
    breakdown.setOrientation(LinearLayout.VERTICAL);
    breakdown.setVisibility(View.GONE);

    if (preview == null) {
      addDialogNote(box, Views.Tone.WARNING, Lang.t("apply_confirm_coverage_read_failed"));
    } else if (pickedCoverage == null) {
      addDialogNote(box, Views.Tone.WARNING, Lang.t("apply_confirm_coverage_unknown"));
    } else if (missing == null || missing.length == 0) {
      addDialogNote(box, Views.Tone.SUCCESS, Lang.t("apply_confirm_coverage_ok"));
    } else {
      addDialogNote(
          box,
          Views.Tone.WARNING,
          Lang.f(
              "apply_confirm_coverage_missing",
              missing.length,
              CompareSample.glyphList(missing, CompareSample.MAX_GLYPHS_LISTED)));
      final GlyphClass.Group[] groups = GlyphClass.group(missing);
      if (groups.length > 0) {
        TextView title = new TextView(this);
        title.setText(Lang.t("apply_confirm_breakdown_title"));
        title.setTextSize(Views.CAPTION);
        title.setTypeface(Views.medium());
        title.setTextColor(ink(R.color.op_text_secondary));
        title.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
        breakdown.addView(title);
        for (GlyphClass.Group g : groups) {
          TextView row = new TextView(this);
          row.setText(
              Lang.f(
                  "apply_confirm_group_row",
                  Lang.t(g.key),
                  g.codePoints.length,
                  CompareSample.glyphList(g.codePoints, CompareSample.MAX_GLYPHS_LISTED)));
          row.setTextSize(Views.CAPTION + 1);
          row.setTextColor(ink(R.color.op_text));
          row.setLineSpacing(0, 1.15f);
          row.setPadding(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
          breakdown.addView(row);
        }
      } else {
        TextView empty = new TextView(this);
        empty.setText(Lang.t("apply_confirm_breakdown_empty"));
        empty.setTextSize(Views.CAPTION + 1);
        empty.setTextColor(ink(R.color.op_text_secondary));
        breakdown.addView(empty);
      }
      box.addView(breakdown, new LinearLayout.LayoutParams(-1, -2));
      LinearLayout toggleRow = Views.actions(box);
      final Button toggle =
          Views.button(toggleRow, Lang.t("apply_confirm_breakdown_button"), () -> {});
      toggle.setOnClickListener(
          v -> {
            boolean show = breakdown.getVisibility() != View.VISIBLE;
            breakdown.setVisibility(show ? View.VISIBLE : View.GONE);
            String nextLabel =
                Lang.t(show ? "apply_confirm_breakdown_hide" : "apply_confirm_breakdown_button");
            toggle.setText(nextLabel);
            toggle.setContentDescription(nextLabel);
          });
      toggle.setContentDescription(Lang.t("apply_confirm_breakdown_button"));
    }

    // v1.3.4: at 40 sp preview size (or 1.15× system font) the confirmation content can exceed a
    // 360 dp split-screen window; a ScrollView keeps [Cancel] / [Apply] reachable.
    ScrollView confirmScroll = new ScrollView(this);
    confirmScroll.addView(box);
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("dialog_apply_title"))
        .setView(confirmScroll)
        .setNegativeButton(Lang.t("btn_cancel"), null)
        .setPositiveButton(Lang.t("btn_apply"), (d, w) -> runApply())
        .show();
  }

  /** Small tone-colored note inside the apply confirmation dialog (tree node, not a card). */
  private void addDialogNote(LinearLayout parent, Views.Tone tone, String text) {
    int fgRes =
        tone == Views.Tone.SUCCESS
            ? R.color.op_success
            : tone == Views.Tone.DANGER ? R.color.op_danger : R.color.op_warning;
    int bgRes =
        tone == Views.Tone.SUCCESS
            ? R.color.op_success_container
            : tone == Views.Tone.DANGER
                ? R.color.op_danger_container
                : R.color.op_warning_container;
    TextView note = new TextView(this);
    note.setText(text);
    note.setTextSize(Views.CAPTION + 1);
    note.setTextColor(ink(R.color.op_text));
    note.setLineSpacing(0, 1.18f);
    note.setBackground(Views.rounded(this, ink(bgRes), UiSpec.INNER_RADIUS));
    note.setPadding(
        Views.dp(this, UiSpec.TWO),
        Views.dp(this, UiSpec.GROUP_GAP),
        Views.dp(this, UiSpec.TWO),
        Views.dp(this, UiSpec.GROUP_GAP));
    note.setContentDescription(text);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, 0, 0, Views.dp(this, UiSpec.GROUP_GAP));
    parent.addView(note, lp);
    // fgRes is kept meaningful for future tones; tint the note text on danger/warning.
    if (tone != Views.Tone.SUCCESS) note.setTextColor(ink(fgRes));
    else note.setTextColor(ink(R.color.op_text));
  }

  private void runApply() {
    final File file = pickedFile;
    final String name = pickedName;
    final FontInspector.Info info = pickedInfo;
    final String sc = scope;
    busy = true;
    busyText = Lang.t("busy_applying");
    notice = null;
    problem = null;
    render();
    worker.submit(
        () -> {
          FontRepository.ApplyResult r;
          try {
            r = repo.apply(file, name, info, sc, fontShAsset);
          } catch (Throwable t) {
            r =
                new FontRepository.ApplyResult(
                    false,
                    Lang.f(
                        "err_apply_exception",
                        t.getMessage() == null ? t.toString() : t.getMessage()),
                    0);
          }
          final FontRepository.ApplyResult fr = r;
          postUi(
              () -> {
                busy = false;
                if (fr.ok) {
                  notice = fr.message;
                  problem = null;
                  // v1.2.4: when a deferred auto-theme recreate runs here, the recreated screen
                  // restores notice/problem and shows the top bar's reboot button; a dialog on this
                  // about-to-be-destroyed instance must not be shown.
                  if (!applyDeferredThemeRecreate()) {
                    render();
                    refreshStatusQuiet();
                    promptSoftReboot(
                        Lang.t("dialog_applied_title"), Lang.f("dialog_reboot_now_q", fr.message));
                  }
                } else {
                  problem = fr.message;
                  notice = null;
                  if (!applyDeferredThemeRecreate()) {
                    render();
                    refreshStatusQuiet();
                  }
                }
              });
        });
  }

  private void confirmRestore() {
    if (working()) return;
    if (status == null || !status.rootOk) {
      problem = Lang.t("err_root_not_connected");
      render();
      return;
    }
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("dialog_restore_title"))
        .setMessage(Lang.t("dialog_restore_message"))
        .setNegativeButton(Lang.t("btn_cancel"), null)
        .setPositiveButton(Lang.t("btn_restore"), (d, w) -> runRestore())
        .show();
  }

  private void runRestore() {
    busy = true;
    busyText = Lang.t("busy_restoring");
    notice = null;
    problem = null;
    render();
    worker.submit(
        () -> {
          FontRepository.ApplyResult r;
          try {
            r = repo.restore(fontShAsset, true);
          } catch (Throwable t) {
            r =
                new FontRepository.ApplyResult(
                    false,
                    Lang.f(
                        "err_restore_exception",
                        t.getMessage() == null ? t.toString() : t.getMessage()),
                    0);
          }
          final FontRepository.ApplyResult fr = r;
          postUi(
              () -> {
                busy = false;
                if (fr.ok) {
                  notice = fr.message;
                  problem = null;
                  if (!applyDeferredThemeRecreate()) {
                    render();
                    refreshStatusQuiet();
                    promptSoftReboot(
                        Lang.t("dialog_restored_title"), Lang.f("dialog_reboot_now_q", fr.message));
                  }
                } else {
                  problem = fr.message;
                  notice = null;
                  if (!applyDeferredThemeRecreate()) {
                    render();
                    refreshStatusQuiet();
                  }
                }
              });
        });
  }

  private void confirmReapply() {
    if (working()) return;
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("dialog_reapply_title"))
        .setMessage(Lang.t("dialog_reapply_message"))
        .setNegativeButton(Lang.t("btn_cancel"), null)
        .setPositiveButton(Lang.t("btn_reapply"), (d, w) -> runReapply())
        .show();
  }

  private void runReapply() {
    busy = true;
    busyText = Lang.t("busy_reapplying");
    notice = null;
    problem = null;
    render();
    worker.submit(
        () -> {
          FontRepository.ApplyResult r;
          try {
            r = repo.reapplySaved(fontShAsset);
          } catch (Throwable t) {
            r =
                new FontRepository.ApplyResult(
                    false,
                    Lang.f(
                        "err_reapply_exception",
                        t.getMessage() == null ? t.toString() : t.getMessage()),
                    0);
          }
          final FontRepository.ApplyResult fr = r;
          postUi(
              () -> {
                busy = false;
                if (fr.ok) {
                  notice = fr.message;
                  problem = null;
                  if (!applyDeferredThemeRecreate()) {
                    render();
                    refreshStatusQuiet();
                    promptSoftReboot(
                        Lang.t("dialog_reapplied_title"), Lang.f("dialog_reboot_now_q", fr.message));
                  }
                } else {
                  problem = fr.message;
                  notice = null;
                  if (!applyDeferredThemeRecreate()) {
                    render();
                    refreshStatusQuiet();
                  }
                }
              });
        });
  }

  private void promptSoftReboot(String title, String message) {
    new AlertDialog.Builder(this)
        .setTitle(title)
        .setMessage(message)
        .setNegativeButton(Lang.t("btn_later"), null)
        .setPositiveButton(Lang.t("btn_reboot_now"), (d, w) -> runSoftReboot())
        .show();
  }

  private void confirmSoftReboot() {
    if (working()) return;
    if (status == null || !status.rootOk) {
      problem = Lang.t("err_root_not_connected");
      render();
      return;
    }
    new AlertDialog.Builder(this)
        .setTitle(Lang.t("dialog_reboot_title"))
        .setMessage(Lang.t("dialog_reboot_message"))
        .setNegativeButton(Lang.t("btn_cancel"), null)
        .setPositiveButton(Lang.t("soft_reboot"), (d, w) -> runSoftReboot())
        .show();
  }

  private void runSoftReboot() {
    if (working()) return;
    busy = true;
    busyText = Lang.t("busy_soft_reboot");
    notice = null;
    problem = null;
    render();
    worker.submit(
        () -> {
          final FontRepository.ApplyResult r = repo.softReboot();
          postUi(
              () -> {
                busy = false;
                if (!r.ok) {
                  problem = r.message;
                } else {
                  notice = Lang.t("notice_soft_reboot_started");
                }
                render();
              });
        });
  }

  // ---------------------------------------------------------------- in-app update

  private void loadUpdateState() {
    SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    // v1.3.5 (PadCTS v1.3.6 · PadRemote v0.1.24 cross-patch): pref reads go through getAll()
    // instanceof checks so a wrong-typed value in the plain XML prefs can never throw
    // ClassCastException and crash the start screen.
    autoUpdate = safeBoolPref(p, P_UPDATE_AUTO, true);
    launchPopup = safeBoolPref(p, P_UPDATE_POPUP, true);
    // v1.3.6 audit: a damaged or far-future timestamp (for example 1e300 written into the prefs
    // XML, or a negative value) is discarded instead of being shown as a bogus "last checked"
    // date and defeating the daily check gate.
    lastUpdateCheckMs = UpdateHistory.cleanAt(safeLongPref(p, P_UPDATE_LAST_MS, 0L));
    updateMessage = safeStringPref(p, P_UPDATE_MSG, "");
    lastUpdateTag = safeStringPref(p, P_UPDATE_TAG, "");
    lastUpdatePageUrl = safeStringPref(p, P_UPDATE_PAGE, "");
    lastUpdateHadNewer = safeBoolPref(p, P_UPDATE_NEWER, false);
    promptedVersion = safeStringPref(p, P_UPDATE_PROMPTED, "");
    lastUpdateOk = safeBoolPref(p, P_UPDATE_LAST_OK, false);
    lastUpdateError = UpdateHistory.sanitizeError(safeStringPref(p, P_UPDATE_LAST_ERROR, ""));
    latestNotesBody = safeStringPref(p, P_UPDATE_NOTES, "");
    notesExpanded = safeBoolPref(p, P_UPDATE_NOTES_OPEN, false);
    pendingInstall = null;
    String pendingName = safeStringPref(p, P_UPDATE_PENDING, "");
    // v1.3.3 audit: the stored pending file name must still pass the asset-name rule
    // (PadFont-<version>.apk, no ".."/path part) before it may name a file in cache/updates.
    if (pendingName != null && AppUpdater.safeApkName(pendingName)) {
      File f = new File(new File(getCacheDir(), "updates"), pendingName);
      // v1.3.15: a planted symbolic link is never treated as the waiting update file.
      // v1.3.16 audit: NOFOLLOW regular-file check closes the directory/special-file hole.
      if (!AppUpdater.isSymlink(f) && AppUpdater.isRegularNoFollow(f)) pendingInstall = f;
    }
    // v1.3.4 audit + v1.3.5 (PadCTS v1.3.6 cross-patch): pref hygiene — the remembered
    // notes-expanded state belongs to one newer release only; a new release, or no newer release
    // at all, starts collapsed. The pending APK's full-SHA toggle likewise belongs to one file.
    boolean hasNewer = lastUpdateHadNewer && !lastUpdateTag.isEmpty();
    if (!hasNewer) {
      clearNotesToggle(p);
      notesExpanded = false;
    } else {
      syncNotesVersion(p, lastUpdateTag);
      notesExpanded = safeBoolPref(p, P_UPDATE_NOTES_OPEN, false);
    }
    if (pendingInstall == null) {
      clearShaToggle(p);
    } else {
      syncShaApk(p, pendingInstall.getName());
    }
    // v1.3.8 audit: P_UPDATE_ACTIVE is only saved while a download runs, so the stored message
    // is always a progress line (in the language active at that moment). Clear it
    // unconditionally — comparing against the current language's string left a stale
    // "downloading…" line forever when the process died mid-download and the app was reopened
    // in another language. adoptUpdateDownload() sets the progress line again when the download
    // really survived the recreate.
    if (safeBoolPref(p, P_UPDATE_ACTIVE, false)) {
      updateDownloading = false;
      updateMessage = "";
      // v1.3.11: no download flight survived (the process died mid-download) — drop any stale
      // progress/cancel snapshot so the next download starts clean.
      if (!UPDATE_DOWNLOAD.isBusy()) {
        updateDownloadCancelRequested = false;
        updateDownloadCanceling = false;
        resetDownloadProgress();
      }
      p.edit().putBoolean(P_UPDATE_ACTIVE, false).apply();
    }
  }

  private void saveUpdateState() {
    getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putLong(P_UPDATE_LAST_MS, lastUpdateCheckMs)
        .putString(P_UPDATE_MSG, updateMessage == null ? "" : updateMessage)
        .putString(P_UPDATE_TAG, lastUpdateTag == null ? "" : lastUpdateTag)
        .putString(P_UPDATE_PAGE, lastUpdatePageUrl == null ? "" : lastUpdatePageUrl)
        .putBoolean(P_UPDATE_NEWER, lastUpdateHadNewer)
        .putString(P_UPDATE_PROMPTED, promptedVersion == null ? "" : promptedVersion)
        .putBoolean(P_UPDATE_ACTIVE, updateDownloading)
        .putBoolean(P_UPDATE_LAST_OK, lastUpdateOk)
        .putString(P_UPDATE_LAST_ERROR, lastUpdateError == null ? "" : lastUpdateError)
        .putString(P_UPDATE_NOTES, latestNotesBody == null ? "" : latestNotesBody)
        .putBoolean(P_UPDATE_NOTES_OPEN, notesExpanded)
        .apply();
  }

  /** Remembers the APK waiting for the "Install unknown apps" toggle across recreations. */
  private void savePendingInstall(File apk) {
    getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(P_UPDATE_PENDING, apk == null ? "" : apk.getName())
        .apply();
  }

  /**
   * Once the installed build is no longer older than the remembered newer release (the user
   * finished updating, or installed the APK by hand), clear the "update available" state and
   * its install button.
   */
  private void reconcileUpdateState() {
    if (!lastUpdateHadNewer || lastUpdateTag.isEmpty()) return;
    if (AppUpdater.isNewer(versionLabel(), lastUpdateTag)) return;
    lastUpdateHadNewer = false;
    notesExpanded = false;
    pendingInstall = null;
    refreshPendingSummary();
    pendingRelease = null;
    // v1.3.5: the update is installed — neither toggle has anything left to expand.
    SharedPreferences p = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    clearNotesToggle(p);
    clearShaToggle(p);
    updateMessage = Lang.f("update_up_to_date", AppUpdater.normalizeVersion(lastUpdateTag));
    saveUpdateState();
    // v1.1.5: the update is installed, so the verified APK and any older download in
    // cache/updates are no longer needed; drop them now instead of letting fall upgrades pile up.
    savePendingInstall(null);
    AppUpdater.pruneUpdateDownloads(new File(getCacheDir(), "updates"), null);
    if (Tabs.SETTINGS.equals(tab)) render();
  }

  /**
   * v1.2: on launch, when the launch popup toggle is ON every launch checks quietly and a newer
   * release pops up right away (same-version "Later" snooze via promptedVersion stops repeats).
   * With the toggle OFF only the old daily silent check runs when automatic checking is enabled.
   * Any failure (403 rate limit, offline) is ignored silently.
   */
  private void maybeAutoCheckUpdate() {
    long now = System.currentTimeMillis();
    if (!AppUpdater.shouldCheckOnLaunch(
        launchPopup, autoUpdate, lastUpdateCheckMs, now, UPDATE_INTERVAL_MS)) return;
    checkForUpdate(false);
  }

  private void onCheckUpdateClick() {
    if (updateChecking || updateDownloading) return;
    checkForUpdate(true);
  }

  private void checkForUpdate(final boolean manual) {
    startCheck(manual, false);
  }

  /**
   * The primary "[업데이트 설치]" button of the update card: installs the release already fetched
   * by the last check, or re-checks first when it is no longer in memory (after a recreate).
   */
  private void onInstallUpdateClick() {
    if (updateChecking || updateDownloading) return;
    // v1.3.24 audit (PadGuard v0.3.16 parity): a verified waiting APK of the known release is
    // installed right away instead of downloading the same release again (app restart after the
    // installer was dismissed leaves no pendingRelease, only the file + last tag). A blocked
    // waiting file is left to the card's disabled CTA and [파일 지우기] explanation.
    if (pendingMatchesKnownRelease()
        && !InstallCheck.isBlocked(pendingInstallBlockState(pendingInstall))) {
      beginInstall(pendingInstall);
      return;
    }
    AppUpdater.Release rel = pendingRelease;
    if (rel != null && AppUpdater.isNewer(versionLabel(), rel.tagName)) {
      startUpdate(rel);
      return;
    }
    checkThenInstall();
  }

  /**
   * v1.3.24 audit (PadGuard v0.3.16 parity): true when the waiting APK is the verified file of
   * the release this screen already knows about — {@code pendingRelease.apkName}, or
   * {@code PadFont-<version>.apk} of {@code lastUpdateTag} after a recreate.
   */
  private boolean pendingMatchesKnownRelease() {
    if (pendingInstall == null || !isPendingRegularFile(pendingInstall)) return false;
    String name = pendingInstall.getName();
    if (pendingRelease != null && pendingRelease.apkName != null) {
      return name.equals(pendingRelease.apkName);
    }
    String tag = AppUpdater.normalizeVersion(lastUpdateTag);
    return !tag.isEmpty() && name.equals(AppUpdater.APK_PREFIX + tag + AppUpdater.APK_SUFFIX);
  }

  /**
   * Re-checks the latest release and, when it is newer, downloads and opens the installer without
   * another confirmation popup (the user just tapped the install button).
   */
  private void checkThenInstall() {
    startCheck(true, true);
  }

  /**
   * v1.3.13 (PadCTS v1.3.15 parity): [다시 다운로드] from a failed download-history detail dialog.
   * Always re-checks the latest release (the cached state has no asset URLs) and downloads it
   * again when it is still newer than the installed app — the same path as the card's [업데이트
   * 설치] button, so a failed attempt is retried for real.
   */
  private void startRedownload() {
    if (isDestroyed() || isFinishing() || updateChecking || updateDownloading) return;
    checkThenInstall();
  }

  /**
   * Starts (or joins) the single in-flight release check on the process-wide worker (v1.1.8).
   * A manual check or check-then-install ({@code manual} true) keeps its busy row, its guard and
   * its result (dialog / install / error) across a recreation; the silent daily auto check
   * ({@code manual} false, {@code installAfter} false) is not adopted, so a recreated screen does
   * not show a busy line for it (PadCTS checkQuiet parity).
   *
   * <p>v1.1.9: the silent daily auto check no longer sets {@code updateChecking} or re-renders
   * the SETTINGS card either. v1.1.8 set both before looking at {@code manual}, so a silent
   * check started on (or joined by) a recreated SETTINGS screen showed "checking for
   * updates…" and disabled [check now] / [install update] while it ran. The busy state now
   * follows {@link AppUpdater#checkShowsBusy(boolean, boolean)}.
   */
  private void startCheck(final boolean manual, final boolean installAfter) {
    if (updateChecking || updateDownloading) return;
    if (AppUpdater.checkShowsBusy(manual, installAfter)) {
      updateChecking = true;
      updateMessage = "";
      if (Tabs.SETTINGS.equals(tab)) render();
    }
    checkManual = manual;
    checkInstallAfter = installAfter;
    final CheckDelivery delivery = checkDelivery(manual, installAfter);
    if (!UPDATE_CHECK.begin(delivery)) {
      // Another screen instance already runs a check: take its result over.
      UPDATE_CHECK.adopt(delivery);
      return;
    }
    final String current = versionLabel();
    try {
      UPDATE_CHECK_WORKER.execute(
          () -> {
          AppUpdater.Result res;
          // v1.3.9: how long this check took (monotonic clock, success or failure) — stored with
          // the history record and shown on the card line and in the diagnostics report.
          final long checkStartNanos = System.nanoTime();
          try {
            try {
              res = AppUpdater.checkLatest(current);
            } catch (Throwable t) {
              final String err = t.getMessage() == null ? t.toString() : t.getMessage();
              // v1.3.2 audit: an unexpected runtime failure of the background check must still
              // record the failed check time, last_ok=false and the reason, so the retry/snooze
              // state advances instead of re-checking on every launch (PadCTS v1.3.3 cross-patch).
              recordCheckFailure(err);
              res = AppUpdater.Result.failure(err);
            }
            // v1.3.5: every finished check (manual, launch popup, silent daily, check-then-install
            // and a runtime failure) is kept in the five-line history before delivery, so it is
            // recorded even when no screen is left to receive the result.
            // v1.3.9: the check's elapsed ms is stored in the same record.
            final long elapsedMs =
                UpdateHistory.cleanElapsed((System.nanoTime() - checkStartNanos) / 1_000_000L);
            recordCheckHistory(
                res.ok, System.currentTimeMillis(), res.ok ? "" : res.error, elapsedMs);
          } catch (Throwable fatal) {
            // v1.3.6 audit: nothing done before delivery (even an unexpected Error) may leave the
            // single-flight slot RUNNING forever — a later [check now] would be silently ignored.
            res =
                AppUpdater.Result.failure(
                    fatal.getMessage() == null ? fatal.toString() : fatal.getMessage());
          }
          // Mark the flight deliverable first, then take the callback on the main thread. A
          // screen recreated in between still adopts and receives this result. complete() is
          // always reached (both catches above return a Result) so the slot never sticks.
          UPDATE_CHECK.complete();

          final AppUpdater.Result result = res;
          try {
            UPDATE_CHECK_MAIN.post(
                () -> {
                  CheckDelivery target = UPDATE_CHECK.take();
                  if (target != null) target.onChecked(result, current);
                });
          } catch (RuntimeException e) {
            // v1.3.6: if the main looper rejects the delivery, release the slot instead of
            // leaving it in DELIVERING forever (no take() would ever run).
            UPDATE_CHECK.reset();
          }
        });
    } catch (RuntimeException e) {
      // v1.3.8 audit: the same release on the other side — a rejected execute() (shutdown or
      // exhausted worker) used to leave UPDATE_CHECK RUNNING and the busy state stuck forever.
      UPDATE_CHECK.reset();
      if (AppUpdater.checkShowsBusy(manual, installAfter)) {
        updateChecking = false;
        lastUpdateCheckMs = System.currentTimeMillis();
        lastUpdateOk = false;
        final String err = e.getMessage() == null ? e.toString() : e.getMessage();
        lastUpdateError = Diagnostics.clip(err, 220);
        updateMessage = Lang.f("update_failed", cleanUpdateError(err));
        saveUpdateState();
        if (Tabs.SETTINGS.equals(tab)) render();
      }
    }
  }

  /**
   * v1.1.8: a screen recreated while a release check runs takes the completion callback over and
   * keeps the busy state (manual check / check-then-install only; the silent auto check is not
   * adopted so a fresh screen does not suddenly show a busy line for it).
   */
  private void adoptUpdateCheck() {
    if (!UPDATE_CHECK.isBusy()) return;
    if (!checkManual && !checkInstallAfter) return;
    updateChecking = true;
    updateMessage = "";
    UPDATE_CHECK.adopt(checkDelivery(checkManual, checkInstallAfter));
  }

  private CheckDelivery checkDelivery(final boolean manual, final boolean installAfter) {
    return new CheckDelivery() {
      @Override
      public void onChecked(AppUpdater.Result res, String current) {
        if (isDestroyed() || isFinishing()) return;
        updateChecking = false;
        // v1.2: a launch/daily automatic check never bothers the user about 403 rate limits or
        // being offline — leave the stored status and last-check stamp untouched so the next
        // launch retries quietly.
        if (!res.ok && AppUpdater.silentCheckFailure(manual, installAfter)) return;
        lastUpdateCheckMs = System.currentTimeMillis();
        lastUpdateOk = res.ok;
        // v1.3.5 audit: a failed check's reason can carry characters from a remote response (for
        // example the offending character quoted by the JSON parser or a bogus tag). It used to
        // reach the card's status text raw; clean it like every other diagnostic line.
        final String safeError = res.ok ? "" : Diagnostics.clip(res.error, 220);
        lastUpdateError = safeError;
        if (installAfter) {
          // checkThenInstall: go straight to the download/installer when a newer release exists.
          if (res.ok && res.updateAvailable) {
            pendingRelease = res.release;
            lastUpdateTag = res.release.displayTag();
            lastUpdatePageUrl = res.release.htmlUrl == null ? "" : res.release.htmlUrl;
            lastUpdateHadNewer = true;
            latestNotesBody = boundedNotes(res.release.body);
            updateMessage = Lang.f("update_available_status", res.release.version);
            saveUpdateState();
            if (Tabs.SETTINGS.equals(tab)) render();
            startUpdate(res.release);
            return;
          }
          if (res.ok) {
            pendingRelease = null;
            lastUpdateTag = res.release.displayTag();
            lastUpdatePageUrl = res.release.htmlUrl == null ? "" : res.release.htmlUrl;
            lastUpdateHadNewer = false;
            latestNotesBody = "";
            updateMessage = Lang.f("update_up_to_date", res.release.version);
          } else {
            updateMessage = Lang.f("update_failed", cleanUpdateError(safeError));
          }
          saveUpdateState();
          if (Tabs.SETTINGS.equals(tab)) render();
          // v1.3.8 accessibility: the status line changed asynchronously, so TalkBack users hear
          // the result (up to date / failed / new version) right away.
          announceUpdateStatus();
          return;
        }
        if (res.ok) {
          lastUpdateTag = res.release.displayTag();
          lastUpdatePageUrl = res.release.htmlUrl == null ? "" : res.release.htmlUrl;
          lastUpdateHadNewer = res.updateAvailable;
          pendingRelease = res.updateAvailable ? res.release : null;
          latestNotesBody = res.updateAvailable ? boundedNotes(res.release.body) : "";
          updateMessage =
              res.updateAvailable
                  ? Lang.f("update_available_status", res.release.version)
                  : Lang.f("update_up_to_date", res.release.version);
        } else {
          // Keep any earlier "newer release known" state so the install button stays
          // usable when only this check failed (offline, rate-limited, ...).
          updateMessage = Lang.f("update_failed", cleanUpdateError(safeError));
        }
        saveUpdateState();
        if (Tabs.SETTINGS.equals(tab)) render();
        // v1.3.8 accessibility: announce the finished check's status line to TalkBack.
        announceUpdateStatus();
        // Auto checks announce a version once (until "Later"), but a manual "check now"
        // always reopens the install dialog — v1.1.1: "Later" used to hide the dialog for
        // that version forever, which made in-app updates look broken.
        if (res.ok
            && AppUpdater.shouldShowUpdateDialog(
                res.updateAvailable,
                res.release.version,
                promptedVersion,
                launchPopup,
                manual)) {
          if (!res.release.version.equals(promptedVersion)) {
            promptedVersion = res.release.version;
            saveUpdateState();
          }
          showUpdateDialog(res.release, current);
        }
      }
    };
  }

  /**
   * Liquid Glass popup for a newly found release: versions, release notes, release size,
   * signing-key fingerprints, pending-APK details and [Later] / [Update].
   *
   * <p>v1.3.3: the popup now shares the update card's collapse/expand notes state
   * ({@code update_notes_open}), the installed-app signing-key fingerprint summary, the pending
   * APK metadata summary ({@link #pendingMeta}) and the pending APK full SHA-256 toggle
   * ({@code update_sha_open}). The content sits in a ScrollView so expanded notes (up to 4,000
   * characters) can never push the [Later] / [Update] buttons off a small screen.
   */
  private void showUpdateDialog(final AppUpdater.Release rel, String currentVersion) {
    if (rel == null) return;
    final SharedPreferences uiPrefs = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
    // v1.3.5: the notes-open toggle belongs to one release only — a different release starts
    // collapsed even when the card was not rendered in between (e.g. manual check from Home).
    syncNotesVersion(uiPrefs, rel.displayTag());
    // v1.3.20 (PadCTS v1.3.21 · PadRemote v0.1.39 parity): the update popup uses the same
    // GlassDialogBox (85 % screen budget + boxCap floor) and CappedScrollView as [기록 요약]:
    // the release info · notes · pending APK · check history scroll inside the box and the
    // [나중에] / [업데이트] row stays fixed at the bottom, so long release notes (4,000 chars) or
    // a large font never push the CTA off a small screen.
    int maxHeightPx =
        NarrowLayout.dialogMaxHeightPx(getResources().getDisplayMetrics().heightPixels);
    GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = Views.dp(this, UiSpec.DIALOG_PADDING);
    box.setPadding(pad, pad, pad, Views.dp(this, UiSpec.TWO));
    Views.title(box, Lang.f("update_dialog_title", rel.version));
    final LinearLayout content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    TextView versions = new TextView(this);
    versions.setText(
        Lang.f("update_dialog_versions", AppUpdater.normalizeVersion(currentVersion), rel.version));
    versions.setTextSize(Views.BODY);
    versions.setTextColor(ink(R.color.op_text_secondary));
    versions.setPadding(0, 0, 0, Views.dp(this, UiSpec.GROUP_GAP));
    content.addView(versions);
    // v1.3.1: decimal APK size of the release when the API reported it (fallback path = 0).
    if (rel.apkSize > 0L) {
      Views.caption(content, Lang.f("update_apk_size", AppUpdater.formatBytes(rel.apkSize)));
    }
    Views.subheading(content, Lang.t("update_dialog_notes_title"));
    // v1.3.3: the popup's release notes collapse to the 6-line summary and expand on request
    // through the same AppUpdater.notesCollapsible / notesFull rule and the same saved state
    // (update_notes_open) as the update card; short notes never show a toggle.
    final String notesBody = boundedNotes(rel.body);
    final boolean collapsible = AppUpdater.notesCollapsible(notesBody);
    final boolean expanded = collapsible && safeBoolPref(uiPrefs, P_UPDATE_NOTES_OPEN, false);
    String notes =
        expanded
            ? AppUpdater.notesFull(notesBody)
            : AppUpdater.summarizeNotes(notesBody, AppUpdater.MAX_NOTES_LINES);
    TextView notesView = new TextView(this);
    notesView.setText(notes.isEmpty() ? Lang.t("update_dialog_notes_empty") : notes);
    notesView.setTextSize(Views.CAPTION + 1);
    notesView.setTextColor(ink(R.color.op_text_secondary));
    notesView.setLineSpacing(0, 1.18f);
    content.addView(notesView);
    final AlertDialog[] holder = new AlertDialog[1];
    if (collapsible) {
      Views.button(
          Views.buttonColumn(content),
          Lang.t(expanded ? "update_notes_less" : "update_notes_more"),
          () -> {
            boolean next = !expanded;
            notesExpanded = next;
            uiPrefs
                .edit()
                .putBoolean(P_UPDATE_NOTES_OPEN, next)
                .putString(P_UPDATE_NOTES_VERSION, rel.displayTag())
                .apply();
            if (holder[0] != null) holder[0].dismiss();
            // keep the card behind the popup in the same expanded/collapsed state right away
            if (Tabs.SETTINGS.equals(tab)) render();
            showUpdateDialog(rel, currentVersion);
          });
    }
    // v1.3.3: installed app signing-key fingerprint (v1.3.2 card parity), read from the
    // process-cached helper so opening the popup never re-queries PackageManager.
    String installedFp = installedSignerFingerprint();
    if (!installedFp.isEmpty()) {
      Views.caption(content, Lang.f("update_signer_fingerprint", installedFp));
    }
    // v1.3.5: the full-SHA toggle and its APK marker belong to one pending APK file.
    boolean hasVerifiedPending =
        pendingInstall != null
            && isPendingRegularFile(pendingInstall)
            && AppUpdater.isSha256Hex(pendingApkSha);
    if (!hasVerifiedPending) {
      clearShaToggle(uiPrefs);
    } else {
      syncShaApk(uiPrefs, pendingInstall.getName());
    }
    // v1.3.3: pending verified APK — metadata summary, short/full SHA-256 toggle and signer key.
    // v1.3.23 (SmoothOS v0.6.4 · PadCTS v1.3.25 parity): the popup also carries the waiting APK's
    // pre-install notice (minSdk newer than the device · same versionCode).
    final String dialogPendingBlock =
        pendingInstall != null && isPendingRegularFile(pendingInstall)
            ? pendingInstallBlockState(pendingInstall)
            : InstallCheck.OK;
    final boolean dialogPendingBlocked = InstallCheck.isBlocked(dialogPendingBlock);
    if (pendingInstall != null && isPendingRegularFile(pendingInstall)) {
      String dialogCompat =
          pendingApkMeta == null
              ? ""
              : UpdateHistory.pendingCompatNotice(
                  pendingApkMeta.minSdk,
                  pendingApkMeta.versionCode,
                  Build.VERSION.SDK_INT,
                  installedVersionCode());
      if (pendingApkMeta != null) {
        Views.caption(content, pendingMetaCaption(pendingApkMeta));
        if (!dialogCompat.isEmpty()) Views.caption(content, dialogCompat);
      } else {
        Views.caption(content, Lang.f("update_apk_size", AppUpdater.formatBytes(pendingInstall.length())));
      }
      if (dialogPendingBlocked) {
        // v1.3.24: same shared reason sentence the card and the blocked dialog use.
        String blockWhy = pendingBlockReasonText(dialogPendingBlock, pendingInstall);
        Views.callout(
            content,
            Views.Tone.WARNING,
            Lang.t("update_blocked_title"),
            blockWhy + "\n" + Lang.t("update_pending_delete_hint"));
        // v1.3.24 (SmoothOS v0.6.5 parity): a blocked waiting APK can be deleted right from the
        // popup — [파일 지우기] closes this popup and opens the same confirmation dialog the card
        // uses (name · decimal size · SHA-256 prefix) before anything is deleted.
        Button popupDeleteBtn =
            Views.button(
                Views.buttonColumn(content),
                Lang.t("update_dl_delete_btn"),
                () -> {
                  if (holder[0] != null) holder[0].dismiss();
                  confirmDeletePendingApk();
                });
        popupDeleteBtn.setContentDescription(Lang.t("update_dl_delete_a11y"));
      }
      if (AppUpdater.isSha256Hex(pendingApkSha)) {
        final boolean shaOpen = safeBoolPref(uiPrefs, P_UPDATE_SHA_OPEN, false);
        Views.caption(
            content, Lang.f("update_sha_ok_caption", shaOpen ? pendingApkSha : AppUpdater.shortSha(pendingApkSha)));
        Views.button(
            Views.buttonColumn(content),
            Lang.t(shaOpen ? "update_sha_less" : "update_sha_more"),
            () -> {
              uiPrefs
                  .edit()
                  .putBoolean(P_UPDATE_SHA_OPEN, !shaOpen)
                  .putString(P_UPDATE_SHA_APK, pendingInstall.getName())
                  .apply();
              if (holder[0] != null) holder[0].dismiss();
              if (Tabs.SETTINGS.equals(tab)) render();
              showUpdateDialog(rel, currentVersion);
            });
      }
      if (!pendingApkSignerFp.isEmpty()) {
        Views.caption(content, Lang.f("update_pending_signer_fingerprint", pendingApkSignerFp));
      }
    }
    // v1.3.7: the popup carries the same check history as the card (summary line, classified
    // lines, a next-step callout for the newest failure) plus [진단 복사] so a check that just ran
    // from the launch popup can be diagnosed without opening Settings.
    // v1.3.9: the history sits behind a collapsible "확인 기록 자세히" toggle (state kept in
    // update_history_open) and the popup offers the same [진단 공유] · [기록 비우기](확인 창)
    // actions as the card, full-width column like [진단 복사].
    // v1.3.11 (PadCTS v1.3.13 parity): the shown (filtered) history collapses to its newest row
    // once it has 3+ records; 1–2 records show every line without a toggle. The selected filter's
    // statistics line and the same filter/empty text as the card are shown here too.
    final java.util.List<UpdateHistory.Record> dialogHistory = checkHistory();
    final String dialogFilter =
        UpdateHistory.effectiveFilter(
            UpdateHistory.sanitizeStoredFilter(
                safeStringPref(uiPrefs, P_UPDATE_HISTORY_FILTER, "")),
            dialogHistory);
    final java.util.List<UpdateHistory.Record> dialogShown =
        UpdateHistory.filter(dialogHistory, dialogFilter);
    final boolean historyCollapsible = UpdateHistory.collapsible(dialogShown);
    final boolean historyOpen =
        historyCollapsible && safeBoolPref(uiPrefs, P_UPDATE_HISTORY_OPEN, false);
    if (historyCollapsible) {
      Button historyToggle =
          Views.button(
              Views.buttonColumn(content),
              UpdateHistory.toggleLabel(historyOpen),
              () -> {
                uiPrefs.edit().putBoolean(P_UPDATE_HISTORY_OPEN, !historyOpen).apply();
                if (holder[0] != null) holder[0].dismiss();
                showUpdateDialog(rel, currentVersion);
              });
      historyToggle.setContentDescription(UpdateHistory.toggleA11y(dialogShown, historyOpen));
    }
    if (!dialogHistory.isEmpty()) {
      Views.caption(content, Lang.f("update_history_title", dialogHistory.size()));
      String dialogRate = UpdateHistory.rateLine(dialogHistory);
      if (!dialogRate.isEmpty()) Views.caption(content, dialogRate);
      String dialogSummary = UpdateHistory.summaryLine(dialogHistory);
      if (!dialogSummary.isEmpty()) Views.caption(content, dialogSummary);
      String dialogFilterStats = UpdateHistory.filterStatsLine(dialogFilter, dialogHistory);
      if (!dialogFilterStats.isEmpty()) Views.caption(content, dialogFilterStats);
      if (dialogShown.isEmpty()) {
        Views.caption(content, UpdateHistory.emptyFilterText(dialogFilter));
      }
      for (UpdateHistory.Record rec :
          UpdateHistory.visibleRecords(dialogShown, !historyCollapsible || historyOpen)) {
        Views.caption(content, "\u2022 " + UpdateHistory.line(rec, formatHistoryTime(rec.atMs)));
      }
      String dialogNext = UpdateHistory.nextAction(dialogHistory.get(0));
      // v1.3.22 (PadRemote v0.1.41 · PadGuard v0.3.14 · PayCal v0.6.9 parity): same category-first
      // callout as the card.
      String dialogCategoryNext = UpdateHistory.categoryNextAction(dialogFilter);
      if (!dialogCategoryNext.isEmpty()) dialogNext = dialogCategoryNext;
      if (dialogNext.isEmpty() && lastUpdateCheckMs > 0L && !lastUpdateOk) {
        dialogNext = UpdateHistory.nextAction(lastUpdateError);
      }
      if (!dialogNext.isEmpty()) {
        Views.callout(content, Views.Tone.WARNING, Lang.t("update_next_title"), dialogNext);
      }
    }
    // v1.3.7 budget: full-width column, same rule as the card's [진단 복사] (the Russian/Thai
    // labels wrap in a 2-up row even at 600 dp).
    Button dialogDiagCopy =
        Views.button(
            Views.buttonColumn(content), Lang.t("update_diag_copy_btn"), this::copyUpdateDiagnostics);
    dialogDiagCopy.setContentDescription(Lang.t("update_diag_copy_a11y"));
    // v1.3.9: [진단 공유] · [기록 비우기](확인 창) match the card's actions inside the popup;
    // clearing the history reopens the popup so the cleared state shows there right away.
    Button dialogDiagShare =
        Views.button(
            Views.buttonColumn(content), Lang.t("update_diag_share_btn"), this::shareUpdateDiagnostics);
    dialogDiagShare.setContentDescription(Lang.t("update_diag_share_a11y"));
    if (!dialogHistory.isEmpty()) {
      Button dialogClearHistory =
          Views.button(
              Views.buttonColumn(content),
              Lang.t("update_history_clear_btn"),
              () ->
                  confirmClearCheckHistory(
                      () -> {
                        if (holder[0] != null) holder[0].dismiss();
                        showUpdateDialog(rel, currentVersion);
                      }));
      dialogClearHistory.setContentDescription(
          Lang.f("update_history_clear_a11y", dialogHistory.size()));
    }
    // v1.3.5 (SmoothOS v0.4.4 · PadCTS v1.3.4 cross-patch): the popup now carries the same
    // two-row release-page buttons as the update card — [Open release page] on its own full-width
    // row and [Copy address] · [Share] on the second row. Every handler re-checks the page rule.
    final String releasePage = AppUpdater.releasePageUrl(rel.htmlUrl);
    if (Guide.isWebUrl(releasePage)) {
      Views.button(
          Views.buttonColumn(content),
          Lang.t("update_open_release_page"),
          () -> openUrl(releasePage));
      LinearLayout linkRow = pairRow(content);
      Views.button(linkRow, Lang.t("update_copy_url_btn"), () -> copyReleasePage(releasePage));
      Views.button(linkRow, Lang.t("update_share_btn"), () -> shareReleasePage(releasePage));
    }
    CappedScrollView sv = new CappedScrollView(this);
    sv.addView(content, new FrameLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(-1, -2);
    svLp.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, 0);
    box.addView(sv, svLp);
    LinearLayout buttons = pairRow(box);
    Views.button(
        buttons,
        Lang.t("update_later"),
        () -> {
          if (holder[0] != null) holder[0].dismiss();
        });
    // v1.3.23 (SmoothOS v0.6.4 · PadCTS v1.3.25 parity): a blocked waiting APK turns the primary
    // CTA into a disabled [설치할 수 없어요] button instead of [업데이트].
    if (dialogPendingBlocked) {
      Button blockedDialogBtn =
          Views.primaryButton(buttons, Lang.t("update_install_blocked_btn"), () -> {});
      blockedDialogBtn.setEnabled(false);
      blockedDialogBtn.setAlpha(0.45f);
    } else {
      Views.primaryButton(
          buttons,
          Lang.t("update_now"),
          () -> {
            if (holder[0] != null) holder[0].dismiss();
            startUpdate(rel);
          });
    }
    AlertDialog dialog = new AlertDialog.Builder(this).setView(box).create();
    holder[0] = dialog;
    dialog.show();
    Window w = dialog.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
      int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.9f);
      w.setLayout(Math.min(width, Views.dp(this, 520)), ViewGroup.LayoutParams.WRAP_CONTENT);
    }
  }

  /**
   * Downloads the release APK, verifies its SHA-256 (from the release .sha256 asset or the API
   * asset digest), then opens the system installer — asking for "Install unknown apps" first
   * when that permission is not granted yet.
   */
  private void startUpdate(final AppUpdater.Release rel) {
    if (updateChecking || updateDownloading) return;
    if (rel == null || rel.apkUrl == null || rel.apkName == null
        || !AppUpdater.safeApkName(rel.apkName)) {
      updateMessage = Lang.t("update_no_asset");
      saveUpdateState();
      if (Tabs.SETTINGS.equals(tab)) render();
      return;
    }
    // v1.3.16 audit (PadCTS v1.3.18 parity): begin() and [파일 지우기] share UPDATE_DOWNLOAD_LOCK so
    // deleting the waiting file can never race the first step of a new download.
    final boolean begun;
    synchronized (UPDATE_DOWNLOAD_LOCK) {
      begun = UPDATE_DOWNLOAD.begin(updateDelivery());
    }
    if (!begun) {
      // Another screen instance already started this download: take its result over.
      updateDownloading = true;
      String live = downloadProgressText();
      updateMessage = live.isEmpty() ? Lang.t("update_downloading") : live;
      saveUpdateState();
      UPDATE_DOWNLOAD.adopt(updateDelivery());
      if (Tabs.SETTINGS.equals(tab)) render();
      return;
    }
    pendingRelease = rel;
    final String digest = rel.digestSha256;
    final String apkName = rel.apkName;
    updateDownloading = true;
    // v1.3.11: a new download starts with clean cancel flags and a zeroed progress snapshot.
    // v1.3.14 audit (PadCTS v1.3.16 parity): begin() and the flag reset share UPDATE_CANCEL_LOCK
    // with cancelUpdateDownload(), so a cancel landing right after begin() can never be wiped by
    // this reset.
    synchronized (UPDATE_CANCEL_LOCK) {
      updateDownloadCancelRequested = false;
      updateDownloadCanceling = false;
    }
    resetDownloadProgress();
    updateMessage = Lang.t("update_downloading");
    saveUpdateState();
    if (Tabs.SETTINGS.equals(tab)) render();
    final Context app = getApplicationContext();
    try {
      UPDATE_DOWNLOAD_WORKER.execute(
          () -> {
          final Thread self = Thread.currentThread();
          // v1.3.14 audit (PadCTS v1.3.16 parity): the thread reference and the early-cancel
          // check share UPDATE_CANCEL_LOCK with cancelUpdateDownload(), so [다운로드 취소] can
          // never miss this worker between the two steps.
          synchronized (UPDATE_CANCEL_LOCK) {
            UPDATE_DOWNLOAD_THREAD = self;
            if (updateDownloadCancelRequested) {
              // v1.3.11 audit: a cancel that landed before this worker started is honoured here.
              updateDownloadCancelRequested = false;
              self.interrupt();
            }
          }
          final File dir = new File(app.getCacheDir(), "updates");
          File apk = new File(dir, apkName);
          boolean ok = false;
          String message;
          boolean toast = false;
          // v1.3.11: the last download outcome for the diagnostics report (ok · canceled ·
          // space · sha · failed) and its cleaned reason.
          String resultCode = "failed";
          String detail = "";
          // v1.3.14 (SmoothOS v0.5.5 parity): masked expected / actual SHA-256 prefixes of a
          // checksum failure (SHA 기대 01234567… · 실제 fedcba98…).
          String shaWant = "";
          String shaGot = "";
          // v1.3.13: monotonic download duration in ms (System.nanoTime around the retry core).
          long elapsedMs = 0L;
          long dlStartNanos = 0L;
          // v2.0.0 audit: a failure after the .part was renamed into the canonical name (for
          // example an Error inside the SHA-256 verification) used to leave that unverified file
          // at PadFont-<version>.apk while ok=false pruned nothing. wroteApk/verified tell the
          // catch block whether the file at that name is this try's (unverified) output; an
          // earlier verified APK that was never replaced stays untouched.
          boolean wroteApk = false;
          boolean verified = false;
          try {
            if (!dir.isDirectory() && !dir.mkdirs()) {
              throw new IOException("cache/updates mkdirs failed");
            }
            // SHA-256 comes from the .sha256 asset when present, else from the API asset digest;
            // when both are known, both must agree so a swapped asset cannot slip through.
            // v1.3.8: the strict .sha256 line parser and the strict API digest rule feed
            // reconcileSha, which refuses disagreeing sources.
            String shaText = null;
            if (rel.shaUrl != null) {
              try {
                shaText =
                    AppUpdater.httpGetAllowedString(
                        rel.shaUrl, AppUpdater.TIMEOUT_MS, AppUpdater.TIMEOUT_MS);
              } catch (IOException ignored) {
              }
            }
            AppUpdater.ShaAsset parsedSha = AppUpdater.parseSha256Asset(shaText);
            String assetSha = parsedSha.digest;
            if (assetSha != null && digest != null && !assetSha.equals(digest)) {
              // v1.3.15 (SmoothOS v0.5.6 · PadCTS v1.3.17 parity): the API digest and the
              // published .sha256 asset disagreeing is its own failure (digest-disagree) with
              // both published prefixes, separate from a downloaded file that did not match.
              shaWant = digest;
              shaGot = assetSha;
              throw new IOException("digest-disagree");
            }
            if (digest == null && shaText != null && !parsedSha.ok() && !parsedSha.cause.isEmpty()) {
              // v1.3.16 (SmoothOS v0.5.7 · PadCTS v1.3.18 parity): the API digest is absent and the
              // published .sha256 asset itself is damaged — keep its cause (len65 · name · two ·
              // empty · format) in the token sha-asset:<cause>, separate from a file hash mismatch.
              throw new IOException(AppUpdater.SHA_ASSET + ":" + parsedSha.cause);
            }
            String expected = AppUpdater.reconcileSha(digest, shaText);
            if (expected == null) throw new IOException(Lang.t("update_no_asset"));

            // v1.3.9: retry progress ("다시 시도 1/2") goes to whichever screen owns the callback
            // right now; the same worker thread can be interrupted by [다운로드 취소].
            // v1.3.11: throttled download progress (bytes / Content-Length) uses the same path;
            // the callback is peeked inside the main-thread runnable so a recreated screen gets
            // it (never a stale callback captured on the worker thread).
            // v1.3.13: measure the download with the monotonic clock — includes retries and
            // their pauses, unaffected by a wall-clock change.
            dlStartNanos = System.nanoTime();
            AppUpdater.downloadToFile(
                rel.apkUrl,
                apk,
                (retry, totalRetries) -> {
                  noteDownloadRetry(retry, totalRetries);
                  UPDATE_MAIN.post(
                      () -> {
                        UpdateDelivery running = UPDATE_DOWNLOAD.peek();
                        if (running != null) running.onRetry(retry, totalRetries);
                      });
                },
                (bytesRead, totalBytes) -> {
                  noteDownloadProgress(bytesRead, totalBytes);
                  UPDATE_MAIN.post(
                      () -> {
                        UpdateDelivery target = UPDATE_DOWNLOAD.peek();
                        if (target != null) target.onDownloadProgress(bytesRead, totalBytes);
                      });
                });
            wroteApk = true;
            // Progress goes to whichever screen owns the callback right now (nil when the
            // screen is gone and nobody adopted the flight yet).
            UPDATE_MAIN.post(
                () -> {
                  UpdateDelivery target = UPDATE_DOWNLOAD.peek();
                  if (target != null) target.onVerifying();
                });
            if (!AppUpdater.verifySha256(apk, expected)) {
              // v1.3.14 (SmoothOS v0.5.5 parity): on a checksum mismatch read the received file's
              // digest once more so the failure detail can show the masked prefixes of the
              // expected and the actual SHA-256 (this second hash only runs on a mismatch).
              shaWant = expected;
              try {
                shaGot = AppUpdater.sha256Hex(apk);
              } catch (IOException ignored) {
              }
              //noinspection ResultOfMethodCallIgnored
              apk.delete();
              apk = null;
              message = Lang.t("update_verify_failed");
              resultCode = "sha";
              detail = "SHA-256 mismatch";
              toast = true;
            } else {
              // v1.1.5: a verified new APK is in place — remove older PadFont-*.apk files and
              // stale *.part files from cache/updates (after the commit, never before).
              verified = true;
              AppUpdater.pruneUpdateDownloads(dir, apk.getName());
              message = Lang.t("update_install_ready");
              resultCode = "ok";
              ok = true;
              // v1.3.16: a newly saved waiting APK invalidates the cached digest.
              pendingDigestCache.clear();
              // v1.3.17: a newly saved waiting APK also invalidates the cached signer values.
              pendingSignerCache.clear();
              // v1.3.18: …and its cached manifest metadata.
              pendingMetaCache.clear();
              // v1.3.19: …and its cached install-compatibility fields.
              pendingInstallCache.clear();
            }
          } catch (Throwable t) {
            final String msg = t.getMessage() == null ? t.toString() : t.getMessage();
            detail = msg;
            // v1.3.8: a full cache volume (ENOSPC) is reported with its own sentence — the retry
            // loop stops at once, and the raw OS error ("write failed: ENOSPC ...") never reaches
            // the card.
            // v1.3.9: a user-cancelled download (worker interrupted by [다운로드 취소]) is not an
            // error — show the canceled sentence instead of the internal "interrupted".
            if (AppUpdater.isInterruptError(msg)) {
              message = Lang.t("update_download_canceled");
              resultCode = "canceled";
            } else if (AppUpdater.isSpaceFailure(msg)) {
              message = Lang.t("update_download_space");
              resultCode = "space";
            } else if ("digest-disagree".equals(msg)) {
              // v1.3.15 (SmoothOS v0.5.6 · PadCTS v1.3.17 parity): the API digest and the
              // published checksum file disagree — stop before downloading a byte.
              message = Lang.t("update_digest_failed");
              resultCode = "sha";
              detail = "digest-disagree";
            } else if (msg.startsWith(AppUpdater.SHA_ASSET + ":")) {
              // v1.3.16 (SmoothOS v0.5.7 · PadCTS v1.3.18 parity): the published checksum file
              // itself is damaged — its own sentence and a separate label in the history.
              message = Lang.t("update_sha_asset_failed");
              resultCode = "sha";
              detail = msg;
            } else {
              message = Lang.f("update_download_failed", msg);
              resultCode = "failed";
            }
            apk = null;
            ok = false;
            if (wroteApk && !verified) {
              // v2.0.0 audit: drop this try's unverified output (verifySha256 already deleted a
              // hash mismatch; this covers an Error/exception between the rename and the verdict).
              //noinspection ResultOfMethodCallIgnored
              new File(dir, apkName).delete();
            }
          } finally {
            // v1.3.9: clear the interrupt flag so the pooled worker thread stays reusable.
            Thread.interrupted();
            // v1.3.13: record the monotonic duration on every exit (success, failure, cancel).
            if (dlStartNanos != 0L) {
              elapsedMs = UpdateProgress.elapsedMs(dlStartNanos, System.nanoTime());
            }
            // v1.3.14 audit (PadCTS v1.3.16 · SmoothOS v0.5.5 parity): only this worker clears
            // its own thread reference; the cancel flags are cleared by the main-thread delivery
            // (onDownloaded) under UPDATE_CANCEL_LOCK so an old worker can never wipe a newer
            // download's cancel request, and a cancel racing the completion is still seen as
            // CANCEL_TOO_LATE.
            if (UPDATE_DOWNLOAD_THREAD == self) UPDATE_DOWNLOAD_THREAD = null;
          }
          // v1.3.11: remember the last download outcome for the diagnostics report (time,
          // result code, file, cleaned reason). A damaged prefs file must not turn the
          // already-decided result into a failure — the write is guarded.
          // v1.3.13 audit: one finish timestamp for both the single keys and the history record
          // (two System.currentTimeMillis() calls could differ by a millisecond).
          try {
            // v1.3.14 audit (PadCTS v1.3.16 parity): the history read-modify-write and
            // clearDownloadHistory() hold UPDATE_DOWNLOAD_HISTORY_LOCK so a clear can never be
            // undone by a concurrent append.
            synchronized (UPDATE_DOWNLOAD_HISTORY_LOCK) {
              SharedPreferences sp = getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE);
              final long finishedAt = System.currentTimeMillis();
              sp.edit()
                  .putLong(P_UPDATE_LAST_DL_AT, finishedAt)
                  .putString(P_UPDATE_LAST_DL_RESULT, resultCode)
                  .putString(P_UPDATE_LAST_DL_FILE, ok ? apkName : "")
                  .putString(
                      P_UPDATE_LAST_DL_DETAIL,
                      Diagnostics.clip(detail == null ? "" : detail, 200))
                  // v1.3.12: the same edit appends the outcome to the structured three-record
                  // download history (result · time · elapsed ms · file · reason) shown on the card
                  // and report. v1.3.14: a sha failure also keeps the masked expected / actual
                  // SHA-256 prefixes.
                  .putString(
                      P_UPDATE_DOWNLOAD_HISTORY,
                      DownloadHistory.append(
                          safeStringPref(sp, P_UPDATE_DOWNLOAD_HISTORY, ""),
                          resultCode,
                          finishedAt,
                          elapsedMs,
                          ok ? apkName : "",
                          detail == null ? "" : detail,
                          shaWant,
                          shaGot))
                  .apply();
            }
          } catch (RuntimeException ignored) {
          }
          // v1.1.7: mark the flight deliverable first, then take the callback on the main
          // thread. A screen recreated in between still adopts and receives this result.
          // v1.3.14 audit (PadCTS v1.3.16 parity): complete() shares UPDATE_CANCEL_LOCK with
          // cancelUpdateDownload(), so a [다운로드 취소] racing the completion either wins (the
          // delivery handles it as CANCEL_TOO_LATE) or is refused — the canceling flag can never
          // stay stuck true after the result is delivered.
          synchronized (UPDATE_CANCEL_LOCK) {
            UPDATE_DOWNLOAD.complete();
          }
          final boolean fOk = ok;
          final File fApk = apk;
          final String fMessage = message;
          final boolean fToast = toast;
          UPDATE_MAIN.post(
              () -> {
                UpdateDelivery target = UPDATE_DOWNLOAD.take();
                if (target != null) target.onDownloaded(fOk, fApk, fMessage, fToast);
                else {
                  // v1.3.11: nobody to deliver to (screen gone) — clear the live progress state.
                  synchronized (UPDATE_CANCEL_LOCK) {
                    updateDownloadCancelRequested = false;
                    updateDownloadCanceling = false;
                  }
                  resetDownloadProgress();
                }
              });
        });
    } catch (RuntimeException e) {
      // v1.3.8 audit: a rejected execute() used to leave UPDATE_DOWNLOAD RUNNING and
      // updateDownloading true, so every later tap was ignored. Release both and report it.
      // v1.3.14 audit: the slot and the cancel flags are released together under the cancel lock.
      synchronized (UPDATE_CANCEL_LOCK) {
        UPDATE_DOWNLOAD.reset();
        updateDownloadCancelRequested = false;
        updateDownloadCanceling = false;
      }
      updateDownloading = false;
      resetDownloadProgress();
      final String err = e.getMessage() == null ? e.toString() : e.getMessage();
      updateMessage = Lang.f("update_download_failed", err);
      saveUpdateState();
      if (Tabs.SETTINGS.equals(tab)) render();
      announceUpdateStatus();
    }
  }

  /**
   * v1.1.7: a screen recreated while the update download runs takes the completion callback
   * over, so the verified APK still opens the installer on this instance. A process that was
   * killed mid-download has no in-flight task: the persisted active flag stays cleared by
   * loadUpdateState().
   */
  private void adoptUpdateDownload() {
    if (!UPDATE_DOWNLOAD.isBusy()) return;
    updateDownloading = true;
    // v1.3.11: restore the live progress / retry snapshot after a recreate instead of a stale
    // "downloading…" line (fell back when no bytes/retry arrived yet).
    String live = downloadProgressText();
    updateMessage = live.isEmpty() ? Lang.t("update_downloading") : live;
    saveUpdateState();
    UPDATE_DOWNLOAD.adopt(updateDelivery());
  }

  /**
   * v1.3.9: [다운로드 취소] — interrupts the download worker. The retry pause wakes up with
   * InterruptedException (and the body/redirect loops notice the flag at the next step), so the
   * download ends as "interrupted" with its .part removed and any earlier verified APK untouched.
   *
   * <p>v1.3.11 audit: the cancel is recorded first ({@link #updateDownloadCancelRequested} for a
   * worker that has not started yet, {@link #updateDownloadCanceling} so a re-render or a late
   * progress callback never brings the percentage back).
   */
  private void cancelUpdateDownload() {
    if (!updateDownloading) return;
    if (updateDownloadCancelRequested) return;
    // v1.3.12 audit (PadCTS v1.3.14 parity): when the background work already finished and only
    // the main-thread delivery is pending there is nothing left to interrupt — keep the normal
    // result (the worker's verified APK) and re-render instead of pretending it was cancelled.
    // v1.3.14 audit (PadCTS v1.3.16 parity): the busy/delivering check and the flag set happen
    // under UPDATE_CANCEL_LOCK, shared with the worker's complete() and the delivery's flag
    // clear, so a cancel racing a finished download can never leave updateDownloadCanceling
    // stuck true.
    final Thread t;
    synchronized (UPDATE_CANCEL_LOCK) {
      if (!UPDATE_DOWNLOAD.isBusy() || UPDATE_DOWNLOAD.isDelivering()) {
        updateMessage = downloadProgressText();
        saveUpdateState();
        if (Tabs.SETTINGS.equals(tab)) render();
        return;
      }
      updateDownloadCancelRequested = true;
      updateDownloadCanceling = true;
      t = UPDATE_DOWNLOAD_THREAD;
    }
    updateMessage = Lang.t("update_download_canceling");
    saveUpdateState();
    if (Tabs.SETTINGS.equals(tab)) {
      if (updateStateView != null) {
        // v1.3.13: the canceling sentence is announced in place of the last percentage.
        updateAnnounceBucket = -1;
        applyUpdateStateText();
      } else render();
    }
    if (t != null) t.interrupt();
  }

  private UpdateDelivery updateDelivery() {
    return new UpdateDelivery() {
      @Override
      public void onRetry(int retry, int totalRetries) {
        // v1.3.12 audit: once the user asked to cancel, retry/progress callbacks no longer
        // overwrite the canceling sentence (PadCTS v1.3.14 parity).
        if (isDestroyed() || isFinishing() || updateDownloadCanceling) return;
        // v1.3.9: the retry pause is running — show "다시 시도 1/2" (6 languages).
        updateMessage = Lang.f("update_download_retry", retry, totalRetries);
        // v1.3.13: the retry notice is always announced, and the next percentage announces again.
        updateAnnounceBucket = -1;
        applyUpdateStateText();
      }

      @Override
      public void onDownloadProgress(long bytesRead, long totalBytes) {
        if (isDestroyed() || isFinishing() || updateDownloadCanceling) return;
        // v1.3.11: the throttled progress line (45% · 273 KB / 606 KB) — once the user asked to
        // cancel, downloadProgressText() keeps the "취소하는 중…" sentence instead of the %.
        updateMessage = downloadProgressText();
        applyUpdateStateText();
      }

      @Override
      public void onVerifying() {
        if (isDestroyed() || isFinishing() || updateDownloadCanceling) return;
        updateMessage = Lang.t("update_verifying");
        // v1.3.13: the verifying sentence replaces the last percentage, so it is announced too.
        updateAnnounceBucket = -1;
        applyUpdateStateText();
      }

      @Override
      public void onDownloaded(boolean ok, File apk, String message, boolean toast) {
        // v1.3.12: capture the user's cancel request before the flight's flags are cleared — a
        // cancel that landed after the worker had already verified the APK must not open the
        // installer behind their back (CANCEL_TOO_LATE).
        // v1.3.14 audit (PadCTS v1.3.16 parity): the capture and clear share UPDATE_CANCEL_LOCK
        // with cancelUpdateDownload() and complete(), so neither the flag nor the cancel request
        // can slip between them.
        final boolean cancelRequested;
        synchronized (UPDATE_CANCEL_LOCK) {
          cancelRequested = updateDownloadCanceling;
          // v1.3.11: the flight is over (even when this old screen is already gone) — clear the
          // cancel flags and the progress snapshot before anything else.
          updateDownloadCancelRequested = false;
          updateDownloadCanceling = false;
        }
        resetDownloadProgress();
        // v1.3.12: the progress bar is hidden as soon as the download ends (complete, cancel, fail).
        if (updateProgressBar != null) updateProgressBar.setVisibility(View.GONE);
        if (isDestroyed() || isFinishing()) return;
        updateDownloading = false;
        updateMessage = message == null ? "" : message;
        final boolean interrupted = !ok && message != null && message.equals(Lang.t("update_download_canceled"));
        if (UpdateProgress.cancelOutcome(cancelRequested, ok, interrupted)
            == UpdateProgress.CANCEL_TOO_LATE) {
          // v1.3.12 audit (PadCTS v1.3.14 parity): the download had already finished — say it
          // was too late and leave the verified pending APK for the [업데이트 설치] button.
          updateMessage = Lang.t("update_download_cancel_late");
          saveUpdateState();
          if (Tabs.SETTINGS.equals(tab)) render();
          announceUpdateStatus();
          return;
        }
        saveUpdateState();
        if (Tabs.SETTINGS.equals(tab)) render();
        // v1.3.8 accessibility: announce the finished download's status line to TalkBack.
        announceUpdateStatus();
        if (ok && apk != null) {
          beginInstall(apk);
        } else if (toast && !updateMessage.isEmpty()) {
          Toast.makeText(MainActivity.this, updateMessage, Toast.LENGTH_LONG).show();
        }
      }
    };
  }

  // ---------------------------------------------------------------- v1.3.11 download progress snapshot

  /** v1.3.11: clears the progress snapshot (a new download starts from 0 of unknown size). */
  private static void resetDownloadProgress() {
    downloadProgress = new DownloadProgress(0L, -1L, 0, 0);
    // v1.3.16: the remaining-time clock starts with the new transfer.
    downloadStartedNanos = System.nanoTime();
    // v1.3.18: a new download starts with an empty recent-window (last 4 s) sample set.
    UPDATE_ETA_WINDOW.reset();
  }

  /**
   * v1.3.11: records the bytes received so far; keeps the current retry counters.
   * v1.3.16: a progress restart (first bytes of a try, retry reset) restarts the ETA clock.
   * v1.3.18 (PadGuard v0.3.11 parity): each event also feeds the recent-window estimate
   * ({@link UpdateProgress.EtaWindow}) with (done, elapsed since the attempt started).
   */
  private static void noteDownloadProgress(long done, long total) {
    DownloadProgress p = downloadProgress;
    long d = Math.max(0L, done);
    long t = total > 0L ? total : -1L;
    if (d <= 0L || downloadStartedNanos == 0L) {
      downloadStartedNanos = System.nanoTime();
      UPDATE_ETA_WINDOW.reset();
    }
    long elapsed = UpdateProgress.elapsedMs(downloadStartedNanos, System.nanoTime());
    UPDATE_ETA_WINDOW.add(d, elapsed);
    downloadProgress = new DownloadProgress(d, t, p.retry, p.retryMax);
  }

  /**
   * v1.3.11: starts a retry attempt — zeroes the byte progress and remembers retry/max.
   * v1.3.16: the retry pause is not transfer time — restart the estimate clock.
   * v1.3.18: the retry attempt gets a fresh recent window (no ETA until 1 s of its own).
   */
  private static void noteDownloadRetry(int retry, int retryMax) {
    downloadProgress = new DownloadProgress(0L, -1L, retry, retryMax);
    downloadStartedNanos = System.nanoTime();
    UPDATE_ETA_WINDOW.reset();
  }

  /**
   * v1.3.11 (PadCTS v1.3.13 parity): the UPDATE card's progress line —
   * {@code 내려받는 중 45% · 273 KB / 606 KB} when the Content-Length was declared,
   * {@code 내려받는 중 273 KB} (bytes only) without one, and the retry sentence while a retry
   * is about to start (with the progress after its first bytes: {@code 다시 시도 1/2 · 내려받는 중 …}).
   * v1.3.16 (PayCal v0.6.2 · PadCTS v1.3.18 parity): a known total past one second adds the
   * remaining time ({@code 45% · 621 KB / 1.1 MB · 남은 시간 약 3초}); a chunked response, a
   * finished transfer and a sub-second elapsed time keep the previous wording.
   * v1.3.18 (PadGuard v0.3.11 parity): the estimate comes from the recent 4-second window
   * ({@link UpdateProgress.EtaWindow}) with the attempt's current elapsed time — the window is
   * reset when a retry attempt begins, so a retry shows its ETA only after a full second of its
   * own transfer, and a stalled transfer grows its estimate instead of freezing at the last
   * sample's value.
   */
  static String downloadProgressText() {
    // v1.3.11 audit: once the user asked to cancel, the row says so instead of the last %
    // (a re-render or a late progress callback must not bring the percentage back).
    if (updateDownloadCanceling) return Lang.t("update_download_canceling");
    DownloadProgress p = downloadProgress;
    long start = downloadStartedNanos;
    long elapsedNow = start == 0L ? 0L : UpdateProgress.elapsedMs(start, System.nanoTime());
    String body =
        Lang.f(
            "update_download_progress",
            UpdateProgress.progressBody(p.done, p.total, UPDATE_ETA_WINDOW, elapsedNow));
    if (p.retry > 0) {
      body = Lang.f("update_download_retry_prefix", p.retry, p.retryMax, body);
    }
    return body;
  }

  /**
   * v1.3.11 (PadCTS v1.3.13 applyUpdateBusyText parity): writes the current status text into the
   * UPDATE card's status line without re-rendering the page (a render would rebuild every card
   * for each progress update). When the card is not on screen the text is picked up on the next
   * render from {@link #updateMessage}.
   */
  private void applyUpdateStateText() {
    if (updateStateView == null) return;
    updateStateView.setText(updateStatusText());
    // v1.3.13 (PadCTS v1.3.15 parity): TalkBack reads the progress only at 10% / 1 MB bucket
    // boundaries (downloadAnnounceBucket), or when a retry / verify / canceling notice resets
    // the bucket to -1 (force). The visible text still updates on every progress event.
    String text = updateStateView.getText().toString();
    boolean announce = updateAnnounceBucket < 0;
    int bucket = downloadAnnounceBucket();
    if (bucket != updateAnnounceBucket) {
      updateAnnounceBucket = bucket;
      announce = true;
    }
    if (announce) updateStateView.setContentDescription(text);
    applyUpdateProgressBar();
  }

  /**
   * v1.3.13 (PadCTS v1.3.15 parity): TalkBack announcement bucket of the current progress
   * snapshot — 10% steps with a known total, 1 MB steps without one
   * ({@link UpdateProgress#announceBucket}). The progress row updates its contentDescription
   * only when this number changes, so TalkBack does not read out every 64 KB step while the
   * visible line keeps updating.
   */
  static int downloadAnnounceBucket() {
    DownloadProgress p = downloadProgress;
    return UpdateProgress.announceBucket(p.done, p.total);
  }

  /**
   * v1.3.12 (PadCTS v1.3.14 parity): state of the solid horizontal progress bar under the progress
   * row — 0..100 when the download is active and the Content-Length is known, -1
   * ({@link UpdateProgress#BAR_INDETERMINATE}) when the total is unknown, and -2
   * ({@link UpdateProgress#BAR_HIDDEN}) when there is no active download or the user asked to
   * cancel (the bar hides on cancel/complete/failure).
   */
  static int downloadProgressBarPercent() {
    DownloadProgress p = downloadProgress;
    return UpdateProgress.barState(UPDATE_DOWNLOAD.isBusy(), updateDownloadCanceling, p.done, p.total);
  }

  /**
   * v1.3.12: solid horizontal progress bar under the UPDATE card's progress row — an 8 dp rounded
   * track drawn by Views.ProgressBarTrack (primary fill on op_track, single solid colour each,
   * 0% gradient). Hidden from TalkBack because the progress row beside it already carries the
   * same state as its contentDescription.
   */
  private ProgressBar addUpdateProgressBar(LinearLayout parent) {
    ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(100);
    bar.setProgressDrawable(new Views.ProgressBarTrack(this));
    bar.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
    bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(-1, Views.dp(this, Views.PROGRESS_TRACK_DP));
    lp.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, Views.dp(this, 4));
    parent.addView(bar, lp);
    return bar;
  }

  /**
   * v1.3.12: applies {@link #downloadProgressBarPercent()} to the bar without a rebuild —
   * determinate 0..100 from UpdateProgress.percent, indeterminate while the total is unknown, and
   * GONE (hidden) when there is no active download or it is being cancelled.
   */
  private void applyUpdateProgressBar() {
    if (updateProgressBar == null) return;
    int pct = downloadProgressBarPercent();
    if (pct == UpdateProgress.BAR_HIDDEN) {
      updateProgressBar.setVisibility(View.GONE);
      return;
    }
    if (updateProgressBar.getVisibility() != View.VISIBLE) {
      updateProgressBar.setVisibility(View.VISIBLE);
    }
    if (pct == UpdateProgress.BAR_INDETERMINATE) {
      if (!updateProgressBar.isIndeterminate()) updateProgressBar.setIndeterminate(true);
      return;
    }
    if (updateProgressBar.isIndeterminate()) updateProgressBar.setIndeterminate(false);
    if (updateProgressBar.getProgress() != pct) updateProgressBar.setProgress(pct);
  }

  /**
   * Pre-install compatibility check between the running app and the downloaded APK. Android's
   * installer only shows "App not installed" when the signing key differs (e.g. the mis-signed
   * v1.0 from 2026-12-25 01:05 KST signed with key 1fe61230…18ae81 trying to update an install
   * signed with the original key 408e290b…fd239d), so that is detected and explained up front.
   */
  private String installCompatibility(File apk) {
    // v1.3.24 audit (SmoothOS v0.6.5 parity): the installed side comes from the process caches
    // (installedSignerFingerprints · installedVersionCode), which the installed-state stamp
    // invalidates on resume after an update — no direct PackageManager query per call.
    String mineSigners = installedSignerFingerprints();
    long mineCode = installedVersionCode();
    // v1.3.19: the archive fields come from the cache/one read shared with the card summary
    // (readPendingArchive · SignerCache · PendingMetaCache · InstallArchiveCache) instead of a
    // second getPackageArchiveInfo call right before the installer opens.
    AppUpdater.InstallArchive install =
        pendingInstallCache.matches(apk) ? pendingInstallCache.value() : null;
    AppUpdater.PendingMeta meta =
        pendingMetaCache.matches(apk) ? pendingMetaCache.meta() : null;
    if (install == null || meta == null) {
      PendingArchive archive = readPendingArchive(apk);
      if (archive != null) {
        if (install == null) {
          pendingInstallCache.store(apk, archive.install);
          install = archive.install;
        }
        if (meta == null && archive.meta != null) {
          pendingMetaCache.store(apk, archive.meta);
          meta = archive.meta;
        }
        if (!pendingSignerCache.matches(apk)) {
          pendingSignerCache.store(apk, archive.fingerprint, archive.signerState);
        }
      }
    }
    String archivePkg = install == null ? "" : install.packageName;
    String archiveSigners = install == null ? "" : install.signers;
    long archiveCode = install == null ? 0L : install.versionCode;
    String base =
        InstallCheck.check(
            getPackageName(), archivePkg, mineSigners, archiveSigners, mineCode, archiveCode);
    // v1.3.23 (SmoothOS v0.6.4 · PadCTS v1.3.25 parity): the same decision also blocks an APK
    // whose minSdk is newer than this device or whose versionCode equals the installed app's
    // (installing changes nothing). Unknown archive values never block; the metadata comes from
    // the cached archive read that already produced the install fields.
    int minSdk = meta == null ? 0 : meta.minSdk;
    long code = archiveCode > 0L ? archiveCode : (meta == null ? 0L : meta.versionCode);
    return InstallCheck.pendingBlock(
        base, minSdk, code, Build.VERSION.SDK_INT, mineCode);
  }

  /**
   * v1.3.24 audit: the waiting APK's own manifest metadata — the already-parsed field when this
   * file is the screen's waiting APK, else the cache entry for exactly this file. Never another
   * file's remembered metadata (pendingApkMeta of an older download could block the new one).
   */
  private AppUpdater.PendingMeta pendingMetaFor(File apk) {
    if (apk == null) return null;
    if (apk == pendingInstall && pendingApkMeta != null) return pendingApkMeta;
    if (pendingMetaCache.matches(apk)) return pendingMetaCache.meta();
    return null;
  }

  /**
   * v1.3.24 (SmoothOS v0.6.5 parity — blocked pending APK popup [파일 지우기] shortcut): one
   * human-readable sentence for a blocked waiting APK, shared by the card callout, the update
   * popup and the install-blocked dialog. minSdk · same versionCode blocks use the waiting APK's
   * own pre-install notice ({@link UpdateHistory#pendingCompatNotice}); signer · downgrade ·
   * package blocks use the install-check explanation; an unknown reason falls back to the blocked
   * title so the sentence is never blank.
   */
  private String pendingBlockReasonText(String reason, File apk) {
    if (reason == null) return Lang.t("update_blocked_title");
    if (InstallCheck.MIN_SDK.equals(reason) || InstallCheck.SAME_VERSION.equals(reason)) {
      AppUpdater.PendingMeta meta = pendingMetaFor(apk);
      String compat =
          meta == null
              ? ""
              : UpdateHistory.pendingCompatNotice(
                  meta.minSdk, meta.versionCode, Build.VERSION.SDK_INT, installedVersionCode());
      if (!compat.isEmpty()) return compat;
    } else {
      String key = InstallCheck.messageKey(reason);
      if (!key.isEmpty()) {
        String text = Lang.t(key);
        if (!text.isEmpty() && !key.equals(text)) return text;
      }
    }
    return Lang.t("update_blocked_title");
  }

  /**
   * v1.3.23 (SmoothOS v0.6.4 · PadCTS v1.3.25 parity): the waiting APK's block state for a card
   * render — computed only from the caches the pending-summary worker filled (InstallArchiveCache
   * · PendingMetaCache · installedVersionCode cache) so drawing the card never parses the archive
   * on the UI thread. A cold cache answers OK and the worker's re-render shows the result.
   */
  private String pendingInstallBlockState(File apk) {
    if (apk == null || !isPendingRegularFile(apk)) return InstallCheck.OK;
    AppUpdater.InstallArchive install =
        pendingInstallCache.matches(apk) ? pendingInstallCache.value() : null;
    // v1.3.24 audit: never borrow another file's remembered metadata — only this APK's own.
    AppUpdater.PendingMeta meta = pendingMetaFor(apk);
    String base = InstallCheck.OK;
    if (install != null) {
      base =
          InstallCheck.check(
              getPackageName(),
              install.packageName,
              installedSignerFingerprints(),
              install.signers,
              installedVersionCode(),
              install.versionCode);
    }
    int minSdk = meta == null ? 0 : meta.minSdk;
    long code =
        install != null && install.versionCode > 0L
            ? install.versionCode
            : (meta == null ? 0L : meta.versionCode);
    return InstallCheck.pendingBlock(
        base, minSdk, code, Build.VERSION.SDK_INT, installedVersionCode());
  }

  /**
   * v1.3.23 (NextStop v0.1.42 · PadGuard v0.3.15 · SmoothOS v0.6.4 parity): [오래된 파일 정리] — deletes
   * the stale .idsig/.part leftovers under cache/updates (NOFOLLOW · directory safe) and reports
   * the honest removed count / size in a toast. Refuses while a download runs.
   */
  private void cleanStaleUpdateFiles() {
    if (updateChecking || updateDownloading || UPDATE_DOWNLOAD.isBusy()) return;
    final File dir = new File(getCacheDir(), "updates");
    final String pendingName =
        pendingInstall != null && isPendingRegularFile(pendingInstall) ? pendingInstall.getName() : "";
    UpdateStorage.CleanResult res = UpdateStorage.clean(dir, pendingName, System.currentTimeMillis());
    Toast.makeText(
            this,
            UpdateStorage.cleanToast(res.removedCount, res.freedBytes, res.failedCount),
            Toast.LENGTH_LONG)
        .show();
    if (Tabs.SETTINGS.equals(tab)) render();
  }

  /**
   * SHA-256 fingerprints of an app's signing certificates, as one canonical string.
   * v1.1.3: a single-signer app uses its signing history (getSigningCertificateHistory), which
   * includes the previous key after a signing-key rotation; InstallCheck.signersCoverInstalled
   * then accepts the rotated APK because the installed key is covered by that history.
   */
  private static String signerFingerprints(android.content.pm.PackageInfo info) {
    android.content.pm.SigningInfo si = info == null ? null : info.signingInfo;
    if (si == null) return "";
    android.content.pm.Signature[] sigs =
        si.hasMultipleSigners() ? si.getApkContentsSigners() : si.getSigningCertificateHistory();
    if (sigs == null) return "";
    String[] hex = new String[sigs.length];
    for (int i = 0; i < sigs.length; i++) {
      hex[i] = AppUpdater.sha256Hex(sigs[i].toByteArray());
    }
    return InstallCheck.normalizeFingerprints(hex);
  }

  /** Asks for "Install unknown apps" when needed; otherwise opens the APK install screen. */
  private void beginInstall(File apk) {
    if (apk == null || AppUpdater.isSymlink(apk) || !AppUpdater.isRegularNoFollow(apk)) {
      updateMessage = Lang.t("update_cache_missing");
      saveUpdateState();
      if (Tabs.SETTINGS.equals(tab)) render();
      return;
    }
    final String reason = installCompatibility(apk);
    if (!InstallCheck.OK.equals(reason)) {
      // v1.3.23: minSdk / same-versionCode blocks have no short status string — use their advance
      // notice (or the blocked title) so the card status line is never blank.
      // v1.3.24: the shared reason sentence (pendingBlockReasonText) for the installed APK.
      String blockedStatus = Lang.t(InstallCheck.statusKey(reason));
      if (blockedStatus.isEmpty()) {
        blockedStatus = pendingBlockReasonText(reason, apk);
      }
      updateMessage = blockedStatus;
      saveUpdateState();
      if (Tabs.SETTINGS.equals(tab)) render();
      showInstallBlockedDialog(reason, apk);
      return;
    }
    if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
      // v1.3.24 audit: a different waiting file starts with its own fresh summary — never the
      // previous file's SHA / signer / metadata.
      if (pendingInstall != apk) {
        pendingApkSha = "";
        pendingApkSignerFp = "";
        pendingApkSigner = AppUpdater.SIGNER_UNKNOWN;
        pendingApkMeta = null;
      }
      pendingInstall = apk;
      savePendingInstall(apk);
      refreshPendingSummary();
      Toast.makeText(this, Lang.t("update_need_install_permission"), Toast.LENGTH_LONG).show();
      try {
        Intent i =
            new Intent(
                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + getPackageName()));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
      } catch (RuntimeException e) {
        String msg = e.getMessage() == null ? e.toString() : e.getMessage();
        updateMessage = Lang.f("update_install_open_failed", msg);
        saveUpdateState();
        if (Tabs.SETTINGS.equals(tab)) render();
      }
      return;
    }
    launchInstaller(apk);
  }

  /**
   * Liquid Glass dialog that explains why the downloaded APK cannot be installed over this app
   * (signing-key mismatch, downgrade, other package) with the recovery steps and a shortcut to
   * the release page where the APK can be installed after a clean uninstall.
   */
  private void showInstallBlockedDialog(final String reason, final File apk) {
    // v1.3.20 (PadCTS v1.3.21 · PadRemote v0.1.39 parity): same GlassDialogBox · CappedScrollView
    // height budget as the other detail dialogs.
    int maxHeightPx =
        NarrowLayout.dialogMaxHeightPx(getResources().getDisplayMetrics().heightPixels);
    GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = Views.dp(this, UiSpec.DIALOG_PADDING);
    box.setPadding(pad, pad, pad, Views.dp(this, UiSpec.TWO));
    Views.title(box, Lang.t("update_blocked_title"));
    // v1.3.23 (SmoothOS v0.6.4 · PadCTS v1.3.25 parity): a minSdk / same-versionCode block is
    // explained with the waiting APK's own metadata notice, and every blocked dialog points at
    // [파일 지우기]. v1.3.24 audit: the sentence comes from the one shared helper
    // (pendingBlockReasonText) so the card · popup · dialog can never disagree, and the archived
    // metadata is read only from the APK being installed.
    String blockedBody = pendingBlockReasonText(reason, apk);
    String deleteHint = Lang.t("update_pending_delete_hint");
    if (!deleteHint.isEmpty() && !blockedBody.contains(deleteHint)) {
      blockedBody = blockedBody + "\n\n" + deleteHint;
    }
    TextView body = new TextView(this);
    body.setText(blockedBody);
    body.setTextSize(Views.CAPTION + 1);
    body.setTextColor(ink(R.color.op_text_secondary));
    body.setLineSpacing(0, 1.18f);
    body.setTextIsSelectable(true);
    CappedScrollView sv = new CappedScrollView(this);
    sv.addView(body, new FrameLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(-1, -2);
    svLp.setMargins(0, Views.dp(this, UiSpec.GROUP_GAP), 0, Views.dp(this, UiSpec.GROUP_GAP));
    box.addView(sv, svLp);
    final AlertDialog[] holder = new AlertDialog[1];
    LinearLayout buttons = Views.buttonColumn(box);
    Views.button(
        buttons,
        Lang.t("update_close"),
        () -> {
          if (holder[0] != null) holder[0].dismiss();
        });
    final AppUpdater.Release rel = pendingRelease;
    if (rel != null
        && AppUpdater.isAllowedReleasePageUrl(rel.htmlUrl)) {
      Views.primaryButton(
          buttons,
          Lang.t("update_open_release_page"),
          () -> {
            if (holder[0] != null) holder[0].dismiss();
            openUrl(rel.htmlUrl);
          });
    }
    AlertDialog dialog = new AlertDialog.Builder(this).setView(box).create();
    holder[0] = dialog;
    dialog.show();
    Window w = dialog.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
      int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.9f);
      w.setLayout(Math.min(width, Views.dp(this, 520)), ViewGroup.LayoutParams.WRAP_CONTENT);
    }
  }

  /** Opens a link in the browser, falling back to the clipboard when no browser is available. */
  private void openUrl(String url) {
    // v1.2.8 security: refuse anything that is not a plain https web URL.
    if (!Guide.isWebUrl(url)) return;
    try {
      Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
      view.addCategory(Intent.CATEGORY_BROWSABLE);
      startActivity(view);
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(url);
      Toast.makeText(
              this, Lang.t(copied ? "guide_link_copied" : "copy_failed_toast"), Toast.LENGTH_LONG)
          .show();
    }
  }

  /** Hands the verified APK to the system installer through UpdateFileProvider (read grant). */
  private void launchInstaller(File apk) {
    if (apk == null || AppUpdater.isSymlink(apk) || !AppUpdater.isRegularNoFollow(apk)) {
      updateMessage = Lang.t("update_cache_missing");
      saveUpdateState();
      if (Tabs.SETTINGS.equals(tab)) render();
      return;
    }
    try {
      Uri uri = UpdateFileProvider.uriFor(apk.getName());
      Intent i = new Intent(Intent.ACTION_VIEW);
      i.setDataAndType(uri, UpdateFileProvider.MIME_APK);
      i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      // The same URI in ClipData keeps the read grant with OEM installers that copy the clip.
      i.setClipData(ClipData.newRawUri("apk", uri));
      // v1.1.6: start the install screen directly and catch ActivityNotFoundException. Since
      // Android 11 (targetSdk 35 here) Intent.resolveActivity() is filtered by package
      // visibility, so it can return null for the system installer even though startActivity()
      // opens it fine (Android's own guidance: invoke the intent and handle the exception). The
      // old resolveActivity gate could refuse a working install with "no installer".
      startActivity(i);
    } catch (ActivityNotFoundException e) {
      updateMessage = Lang.t("update_no_installer");
      saveUpdateState();
      if (Tabs.SETTINGS.equals(tab)) render();
    } catch (RuntimeException e) {
      String msg = e.getMessage() == null ? e.toString() : e.getMessage();
      updateMessage = Lang.f("update_install_open_failed", msg);
      saveUpdateState();
      if (Tabs.SETTINGS.equals(tab)) render();
    }
  }

  private String updateStatusText() {
    if (updateChecking) return Lang.t("update_checking");
    if (updateDownloading && !updateMessage.isEmpty()) return updateMessage;
    StringBuilder sb = new StringBuilder();
    if (!updateMessage.isEmpty()) {
      sb.append(updateMessage);
    } else if (lastUpdateCheckMs > 0) {
      // v1.3.7 cross-patch (PadCTS v1.3.8 · NextStop v0.1.27): a failed last check never shows
      // "you are on the latest version" from a latest version left over by an earlier success.
      sb.append(
          lastUpdateOk
              ? Lang.f("update_up_to_date", AppUpdater.normalizeVersion(versionLabel()))
              : Lang.f("update_failed", cleanUpdateError(lastUpdateError)));
    } else {
      sb.append(Lang.t("update_never_checked"));
    }
    if (lastUpdateCheckMs > 0) {
      if (sb.length() > 0) sb.append('\n');
      sb.append(Lang.f("update_last_checked", formatCheckTime(lastUpdateCheckMs)));
      if (!lastUpdateTag.isEmpty()) sb.append(" · ").append(lastUpdateTag);
    }
    return sb.toString();
  }

  private static String formatCheckTime(long ms) {
    long safe = UpdateHistory.cleanAt(ms);
    if (safe <= 0L) return "";
    try {
      return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date(safe));
    } catch (RuntimeException e) {
      return String.valueOf(safe);
    }
  }

  /**
   * v1.3.8 accessibility: reads the update status line to TalkBack after an async change (a
   * finished check or download). Does nothing when the screen is not attached or the line is empty.
   */
  private void announceUpdateStatus() {
    FrameLayout root = frame;
    if (root == null) return;
    String text = updateStatusText();
    if (!text.isEmpty()) root.announceForAccessibility(text);
  }

  /**
   * v1.3.6 (PadCTS v1.3.7 cross-patch): short check-history time (MM-dd HH:mm) so a line with a
   * classified reason stays compact at 360 dp · 1.15× font. Out-of-range values show "".
   */
  private static String formatHistoryTime(long ms) {
    long safe = UpdateHistory.cleanAt(ms);
    if (safe <= 0L) return "";
    try {
      return new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(new Date(safe));
    } catch (RuntimeException e) {
      return String.valueOf(safe);
    }
  }
}
