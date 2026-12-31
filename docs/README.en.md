<div align="center">

# PadFont

[한국어](../README.md) | **English** | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<p align="center">
  <img src="icon.png" width="108" alt="PadFont icon" style="border-radius:24px;">
</p>

Preview a TTF or OTF file and apply it to Korean text, Latin text or both on the OPPO Pad Mini. Temporary root is required. A full reboot restores the original font.

> **v2.0.0** — **final stabilization major release (Chinese-ROM OPD2515 only) · full bug audit (`font.sh` last line without a newline · symlink source refused · boot-hook directory created · validated legacy download record seed · unverified APK leftover · release-note surrogate bound) · six-language and docs cleanup** — the version moves from `1.3.24` to **`2.0.0` (`versionCode 69`)** as the last stabilization release. With no new features, the font core (`font.sh` · `FontInspector` · `FontRepository`), update/download/install, ten-record histories, filter chips, [Undo], storage cleanup, UI rules and six languages were audited end to end and six real bugs were fixed. **Built for the Chinese-ROM OPD2515 and not verified on the global ROM (OPD2516 etc.).** Full changes: [CHANGELOG.md](CHANGELOG.md) · [v2.0.0 release notes](releases/v2.0.0.md)
> **v1.3.24** — **compact counts lines in [Records summary] (`summaryCountsLine` · `update_summary_counts`) · [Delete file] shortcut in the blocked waiting-APK update popup (linked to the confirmation dialog · `pendingBlockReasonText` · `pendingMetaFor`) · installed-state cache lifecycle (`lastUpdateTime` invalidation · `installedStamp` · `installedStateStale` · `noteInstalledState` · `refreshInstalledState`) · diagnostics report gains waiting-APK info, compatibility notice and storage cleanup lines (15-argument `diagnostics`) · audit fixes** — the check and download count lines of [Records summary] drop the per-reason listing and read `Success 3 · Failed 2` / `OK 1 · canceled 1 · failed 2` (`Counts · …`), and a blocked waiting APK adds a [Delete file] shortcut to the update popup that opens the same confirmation dialog as the card. The installed-state caches (installed signer, fingerprints, versionCode and waiting-APK caches) clear themselves when one resume stamp check (`versionCode|lastUpdateTime`) shows the package changed, and the diagnostics report appends `Pending APK info · versionCode … · minSdk …`, the pre-install notice and `Storage cleanup · …`. The audit fixes [Install update] downloading a verified waiting APK again, another file's metadata explaining a block, and installCompatibility querying PackageManager every time. Full changes: [CHANGELOG.md](CHANGELOG.md) · [v1.3.24 release notes](docs/releases/v1.3.24.md)
> **v1.3.23** — **storage cleanup guide (`UpdateStorage` · decimal KB/MB · one-tap clean · NOFOLLOW and directory safe) · waiting-APK pre-install notice and success-detail meta line, plus a disabled [Can't install] CTA and [Delete file] hint when blocked (`pendingCompatNotice` · `pendingMetaLine` · `pendingMetaInfoLine` · `InstallCheck.pendingBlock`) · summary shortcuts favour the newest failure and alternate sides (`SummaryShortcut` · `summaryFilterShortcuts`) and `summaryCategoryLine` hides zero-count classes · audit fixes** — the card shows the decimal size of the downloaded update file and stale `.idsig`/`.part` leftovers in `cache/updates` and cleans them in one tap with [Clean old files]. When the waiting APK's `minSdk` is newer than this device or its `versionCode` matches the installed app, the card, popup and blocked dialog warn beforehand; a blocked file keeps a disabled [Can't install] button and points at [Delete file], and the success detail carries a `Pending APK info · versionCode … · minSdk …` line. Summary shortcuts give a single leftover slot to the side with the newer failure and alternate check → download with two or more; the summary class lines hide zero-count classes. The audit fixes the blocked dialog explaining from the wrong pending file, the blank block status line in `beginInstall`, and the leftover cleanup trap. Full changes: [CHANGELOG.md](CHANGELOG.md) · [v1.3.23 release notes](docs/releases/v1.3.23.md)
> **v1.3.22** — **TLS failure-class chip and counts (`FILTER_TLS` · `TLS`) · the check next-step callout follows the selected failure class (`categoryNextAction` · `update_next_other`) · tapping the selected class chip again clears it to All (`toggleSelection`) · the [Undo] confirmation survives screen recreation (`undoDialogKind` · `canUndo` · `dialogDismissHook`) · audit fixes** — check-history failure classes grow to six keys and download history to ten, so TLS (secure connection) failures are counted apart from "Other failures" in chips, counts and shortcuts (`Check · TLS 1` / `Download · TLS 1`). With a failure-class filter on, the card and update-popup callout uses that class's sentence first, and the remaining other failures get their own `update_next_other`. A second tap on the selected class chip returns to All, and the [Undo] confirmation reappears after recreation while its stash applies; `dialogDismissHook` clears the memory on any dismissal. The audit fixes the `categoryCountsLine` window around unknown result codes, `filterShortcutLabel` on non-class filters, the summary shortcut not opening the 5-row fold, and the download undo empty-history test. Full changes: [CHANGELOG.md](CHANGELOG.md) · [v1.3.22 release notes](docs/releases/v1.3.22.md)
> **v1.3.21** — **check/download filter pref hygiene (`migrateStoredFilter` · `cleanUpdateFilterPrefs`) · check history folds to 5 of 10 rows from 6+ behind [Show all] (`COLLAPSED_VISIBLE_RECORDS` 5 · `update_history_open`) · download failure rows pair code and class (`HTTP 503 (HTTP 5xx)`) · TLS unified as `TLS connection failed` in row labels and detail titles · [Records summary] failure-class shortcut buttons (max 2, whole column ≤ 6 buttons, `visibleFailureClasses` · `filterShortcutLabel`) · audit fixes** — at start-up `cleanUpdateFilterPrefs` migrates padded check/download filter prefs once and drops damaged, non-String or unknown values. Six or more check rows fold to the newest five behind [Show all]/[Collapse]; HTTP 5xx failures read `HTTP 503 (HTTP 5xx)` and TLS failures read `TLS connection failed`; [Records summary] offers shortcut buttons to the card filter, and the audit fixes 200-char detail classification, the `isNewestFailure` SHA comparison and the download filter length cap. Full changes: [CHANGELOG.md](CHANGELOG.md) · [v1.3.21 release notes](docs/releases/v1.3.21.md)
> **v1.3.20** — **check-history failure-class filter chips (`HTTP 403` · `HTTP 5xx` · `Timeout` · `Offline` · `Other failures`, `failureCategory` · `visibleCategoryFilters` · `effectiveFilter`) · one-shot [Undo] after clearing records · HTTP 5xx / TLS next actions and retry (`update_next_5xx` · `update_dl_next_5xx` · `update_dl_next_tls`) · download history folds to 5 of 10 rows behind [Show all] (`update_dl_history_open`) · download detail, install-blocked and update popup join `GlassDialogBox` · `CappedScrollView` with `dialogBoxCapPx` floor budget · 400-char classification audit fix** — the check-history filter grows five failure-class chips where every failure lands in exactly one class (`effectiveFilter` returns only a lost class to All, no orphan zero-count chip); [Share diagnostics] adds a `Check failure classes: …` header line and [Records summary] adds filter-state and class lines. [Undo] right after clearing restores exactly what was deleted once, HTTP 5xx and TLS failures get dedicated next steps, ten download records show the newest five behind [Show all], and the download detail, install-blocked and update popup dialogs share the 85 % height budget plus the `dialogBoxCapPx` scroll floor. Details: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.20 release notes](releases/v1.3.20.md)
> **v1.3.19** — **pre-install compatibility check shares one archive read (`InstallArchive` · `InstallArchiveCache`) · ten-record histories (`MAX_RECORDS` 10 · 16,384 chars · drop-oldest guard) · check-history filter kept across restarts (`update_history_filter` · `cleanCheckFilterPref`) · [Share diagnostics] header line with failure-class counts and success-rate trend (`Download failure classes: … · Success trend …`) · no orphan chip for a filter restored on an empty history · [Records summary] scroll cap (`GlassDialogBox` · `CappedScrollView`, 85 % of screen height) audit fixes** — `installCompatibility` no longer reads `getPackageArchiveInfo` a second time: it shares `readPendingArchive`'s single result and `InstallArchiveCache`. Check and download histories keep the newest ten records (16,384-char JSON, oldest dropped first when over) and still read old 3/5-record values. The check filter uses the sibling apps' `update_history_filter` key with a one-time migration of `update_check_history_filter`; [Clear records] resets it to All and [Share diagnostics] follows the same rules. The share header gains a line of download failure-class counts and the success-rate trend, zero-count class chips are never drawn, and the [Records summary] body scrolls inside an 85 % screen-height budget so its five buttons stay reachable. Details: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.19 release notes](releases/v1.3.19.md)

> **v1.3.18** — **HTTP 5xx / Other failures filter chips (`HTTP 5xx` · `Other failures`) · [Records summary] success-rate trend line (`Success trend · previous 2: 50% → latest: 100% (Up)`) and [Clear check records] / [Clear download records] shortcuts · recent 4-second window remaining time (`EtaWindow`, stall-aware) · waiting-APK single archive read + metadata cache (`PendingMetaCache`) audit fixes** — The download filter chips grow to nine so `failureClassOf` places every failure in exactly one class, now including HTTP 5xx and Other failures. [Records summary] adds the check and download success-rate trend lines and clear shortcuts only for sides with records (each through its count confirmation), and the remaining time comes from the recent 4-second average speed so it grows on a stall. The waiting APK's signing fingerprint, match state and manifest metadata share one `getPackageArchiveInfo` result and are cached by path · size · modified time. Details: [CHANGELOG.md](CHANGELOG.md) · [v1.3.18 release notes](releases/v1.3.18.md)
> **v1.3.17** — **Download failure-class filter chips with counts (`HTTP 403` · `Timeout` · `Checksum mismatch` · `Checksum file damaged` · `Not enough storage`) · [Download again] only on the newest failure · records screen-state backup (`update_records_open` · `update_download_history_filter`) · success-detail signing-key line (`Pending APK signing key · 408e290b…fd239d · matches`) · signer fingerprint/state cache audit fixes** — The All/OK/Failed download chips grow into per-reason failure classes: `visibleFilters` draws only classes with records and `effectiveFilter` returns a class filter whose records rotated out to All. Stats and counts are recalculated for the selected filter, and an empty filter says `No HTTP 403 download records`. [Download again] appears only on the newest failed record, and the screen-state backup JSON now carries the record-area expand state and the download filter (38 keys). The success detail adds one line with the waiting APK's signing-key fingerprint and match state, and the fingerprint/state are cached by path · size · modified time. Details: [CHANGELOG.md](CHANGELOG.md) · [v1.3.17 release notes](releases/v1.3.17.md)
> **v1.3.16** — **Average-speed remaining time (`about 3 s left`) · damaged `.sha256` asset causes (`Checksum file damaged`) · download counts line + All/OK/Failed filter chips · record-area compression (`[Show records]`/`[Collapse records]`) · [Delete file] confirmation · unified [Records summary] · NOFOLLOW / SHA cache audit fixes** — Past one second a download with a known Content-Length appends the average-speed estimate (남은 시간 약 3초; omitted under 1 s, on completion, for chunked responses and over one hour). A published checksum file that is itself damaged (len65 · name · two · empty · format) is recorded as Checksum file damaged with its cause. The download history gains a `OK 1 · canceled 1 · failed 1 · …` counts line and 전체/성공/실패 filter chips, and when both the check and download histories hold 3+ records they fold into one line `Checks N (pass P%) · Downloads N (ok P%)`. [Delete file] asks first with the file name · decimal size · SHA-256 prefix; [Records summary] gathers both histories with [Copy] · [Share]. Waiting-APK reads are NOFOLLOW and the digest is cached. Details: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.16 release notes](releases/v1.3.16.md)
> **v1.3.15** — **Waiting-APK details + [Delete file] · separate API digest mismatch / Checksum mismatch labels · decimal size for chunked downloads · strict integer-literal audit fixes** — With a verified waiting APK on disk, its success record is tappable too and opens Download success details (Downloaded update file · name · size · SHA-256 prefix); [Delete file] on the waiting card and in the detail dialog removes the waiting file (a symbolic link is removed as the link only, a directory is preserved). An API digest that disagrees with the published .sha256 asset is labelled API digest mismatch (API digest … · checksum …), while a downloaded file whose hash differs is Checksum mismatch (SHA expected … · actual …). A chunked download without Content-Length shows the decimal size received so far (KB/MB, 0 B at the start) instead of 0%. DownloadHistory.wholeElapsed rejects exponent literals (1e3) and an empty time never produces a line. Details: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.15 release notes](releases/v1.3.15.md)
> **v1.3.14** — **One-line download statistics (`Last 3 downloads: 1 succeeded (33%) · avg 189 ms`) · failure detail [Copy] + long-press copy on a failed row · ScrollView for long reasons · SHA prefix summary · cancel/history lock audit fixes** — A one-line success rate and average ms of the last 3 downloads sits under the download-history title and goes into the diagnostics report too. Every failure dialog has a [Copy] button, a failed row copies its detail on a long press (with a TalkBack hint), and long reasons scroll inside a height-capped ScrollView. A checksum mismatch shows the masked `SHA expected 01234567… · actual fedcba98…` prefixes, and UPDATE_CANCEL_LOCK / UPDATE_DOWNLOAD_HISTORY_LOCK close the cancel / completion / history-clear races. Details: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.14 release notes](releases/v1.3.14.md)
> **v1.3.13** — **Failed download detail dialog · [Download again] · elapsed ms · TalkBack progress live region · audit fixes** — Tapping a failed download record row (48 dp) opens a detail dialog with the token-masked full reason (up to 200 chars), the elapsed ms measured with a monotonic clock, the time and the next step, plus a [Download again] shortcut when retrying can succeed. TalkBack reads the progress row only at 10% / 1 MB buckets (retry, verify and canceling notices are always announced), and a retry resets the progress bar to 0% while keeping the "Retry 1/2" notice. Details: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.13 release notes](releases/v1.3.13.md)
> **v1.3.12** — **Accordion help `?` → round outlined `ⓘ` icon · whole header row (chevron included) toggles the section · horizontal progress bar · last 3 download records + [Clear history] · audit fixes** — The bare question-mark glyph becomes a round outlined `ⓘ` icon (× with an accent circle when open), and the whole 48 dp header row — title, gap, and the `>`/`▾` chevron — now expands or collapses the section (only the ⓘ button toggles help on its own). While the update APK streams in, a solid horizontal progress bar fills 0–100% under the progress row (indeterminate without a total, hidden on cancel/complete/fail), and the last three download outcomes (OK/canceled/failed · time · file · reason) are recorded on the card and in the diagnostics report with their own [Clear history]. Audit fixes: a late cancel no longer opens the installer (`CANCEL_TOO_LATE`), a cancel while the result is already being delivered is ignored, retry text cannot overwrite the canceling sentence, and legacy `Bearer ******` masking normalises to `Bearer ***`. Details: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.12 release notes](releases/v1.3.12.md)
> **v1.3.11** — **Download progress (%) (`Downloading 45% · 273 KB / 606 KB`) · per-filter statistics line (`Success rate 67% · avg 412 ms`) · richer diagnostics (last download result · filter stats · collapse state) · audit fixes** — While the update APK streams in, the status line shows the percentage from `Content-Length` with decimal received/total sizes (`KB`/`MB`) — bytes only when no total is declared — and a retry continues as `Retry 1/2 · Downloading …` (64 KB + whole-percent throttle; `Canceling the download…` wins once you cancel). The card, popup and diagnostics gain the selected filter's success rate and average elapsed ms, and the diagnostics report adds the last download result, filter stats and collapse state. The popup history collapses to its newest row once it has 3+ records and expands on request. Audit fixes: a cancel before the worker starts is no longer lost, retry/verify callbacks reach a recreated screen instead of the old one, a re-render or late progress callback can no longer restore the percentage after cancel, and clearing the history also resets the collapse state. Details: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.11 release notes](releases/v1.3.11.md)
> **v1.3.10** — **Screen (accordion) state backup/restore JSON · 3-minute total download budget · token masking of failure reasons (idempotent) · `Timed out (16 s budget)` label · [Share diagnostics] subject/header template · audit fixes** — A card at the bottom of Settings copies the 17 accordion sections' open/help state plus the popup's history toggle and filter choice as JSON and restores them from pasted JSON (unknown keys are discarded). Downloads now share a 3-minute budget across retries, body reads and redirect hops, and failure reasons mask GitHub tokens, `Authorization` headers, URL credentials and secret query parameters before they are stored or shown. Timeout reasons read `Timed out (16 s budget)`, and [Share diagnostics] carries the subject `PadFont v1.3.10 diagnostics` with a `Selected filter: … · Check summary: …` header. Audit fixes: rendering an empty history no longer wipes a restored filter, and header credentials shorter than 4 characters are masked too. Details: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.10 release notes](releases/v1.3.10.md)
> **v1.3.9** — **5 update-check records · counted filter chips (All 5 · OK 3 · Failed 2) · recent success-rate line · check elapsed time (ms) · download retry progress ("Retry 1/2") and [Cancel download] · collapsible "Check history details" in the popup with [Share diagnostics] · [Clear history]** — The check history now keeps five records and shows how long each check took in milliseconds. The update card gets whole/success/failure filter chips with counts and a one-line recent success rate; when a download retries after a transient error the status line shows "Retry 1/2" and [Cancel download] interrupts the worker thread so the download stops at once with no `.part` left behind. The update popup carries the same [Share diagnostics] and [Clear history] (confirmation dialog) actions under a collapsible "Check history details" section. Audit fixes: word-boundary HTTP status classification, overflow-safe clock subtraction in the check budget, `.part` cleanup on an unchecked `Error` and disconnect on every redirect path. Details: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.9 release notes](releases/v1.3.9.md)

> If an older build reports a signature mismatch, restore the stock font and perform a soft reboot before uninstalling. Uninstalling clears app data. Grant KernelSU access again after reinstalling.

## Requirements (official links only)

| Item | Purpose | Download |
|---|---|---|
| **Shizuku** | Connects Shark-en (wireless debugging / PC ADB) | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) · [GitHub latest](https://github.com/RikkaApps/Shizuku/releases/latest) |
| **KernelSU v3.3.1** (pinned) | `su` permission manager. **Never update to v3.3.2+** | [v3.3.1 release](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| **Shark-en v2.6.1 (pinned)** | Temporary root (`One-click root`) — **pinned to v2.6.1** (2.6.10 stalls at the tablet install step) | [GitHub v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| **PadFont** (this app) | System font change | [GitHub latest release](https://github.com/WaraGe/PadFont/releases/latest) |
| **PadCTS** (optional companion) | Circle to Search · Gemini | [GitHub latest](https://github.com/WaraGe/PadCTS/releases/latest) |
| **Google Platform Tools (ADB)** | Needed on Windows (the script downloads it) | [official zip](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) |
| Reference: original DCInside guide | OPD2515 ColorOS 17.0.1.201 CN temporary root guide | [dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) |

> **Zygisk Next · Vector · Ember are NOT needed.** Temporary root (`Shark-en` + `KernelSU`) is all you need to prepare.

## Manual install — step by step (for beginners)

The same content is in the app's **Guide (`GUIDE`)** tab in six languages.

<div align="left">

1. **Developer options · USB (or wireless) debugging** — Settings → About device → tap Build number 7 times → Developer options → turn on **USB debugging**. Connect the tablet to the PC with a cable, or turn on wireless debugging on the same Wi-Fi. (Needed for the PC one-click setup.)
2. **Install Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1** — download from the requirements table above or use the PC one-click setup. If a ColorOS security warning (unknown sources) or a slide verification appears on the tablet screen, pass it on the screen. Use KernelSU **v3.3.1** only, and keep Shark-en pinned to **v2.6.1**.
3. **Start Shizuku + Shark-en [One-click root]** — start Shizuku via wireless debugging (or PC ADB) until it shows `authorized`. In Shark-en confirm Shizuku (`authorized`), choose **KernelSU** as the Root manager and tap **[One-click root]** → `DONE` in the log means success. If it fails, do not keep tapping in the same boot — reboot and try once more.
4. **Allow PadFont in KernelSU** — KernelSU Manager → **[Superuser]** tab → allow PadFont. Back in PadFont tap **[Check again]** at the top and confirm Temporary root (su) turns Connected.
5. **Pick and apply a font in PadFont** — in the `FONT` card pick a `.ttf`/`.otf`, choose the scope (`Korean + English` / `Korean only` / `English only`) and tap **[Apply font]**.
6. **Soft reboot** — tap **[Soft reboot]**; the font applies system-wide after 10–20 seconds. **Never a normal reboot!**

</div>

> Original reference: [OPPO Pad Mini · Circle to Search — dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) (OPD2515 · ColorOS 17.0.1.201 CN. That guide is for Ember/CTS and includes Zygisk Next · Vector · Ember — **PadFont does not need them**.)

## FAQ and cautions

<div align="left">

- **Q. Can I update KernelSU to the newest version?** — No. v3.3.2 or newer can mismatch the kernel LKM and break soft reboot. Stay on **v3.3.1**.
- **Q. I rebooted fully by mistake.** — Shark-en temporary root → allow PadFont in KernelSU → **[Reapply saved font]** → **[Soft reboot]**. Installed apps and settings stay.
- **Q. The font looks wrong or does not apply.** — **[Restore stock]** → **[Soft reboot]** brings everything back. A font without Korean glyphs would show `□□□`, so the app warns you and locks the apply button.
- **Q. Shark-en [One-click root] fails.** — Do not tap repeatedly in the same boot: reboot and try once more. Check that Shizuku is `authorized` again.
- **Q. Why does text inside Google Play, Chrome or Gmail stay the same?** — Those apps use their own downloadable fonts (`FontsProvider`) instead of the system font. This is normal.
- **Q. Is it OK if Ember is already installed?** — Yes. PadFont only writes to `/data/adb/padfont/`, separate from Ember (`/data/adb/oppopilot/`). You do not need to apply both.
- **Q. Does PadFont change Breeno, the default assistant or safecenter settings?** — **No.** PadFont only changes system fonts. It never disables Breeno, changes the default assistant or edits `safecenter_system_optimization` (that is PadCTS's job).
- **Q. Tapping a prepare button does not download anything inside the app?** — The prepare buttons only open the official page in your browser (or copy the link when no browser can open). `INTERNET` is used only for the **in-app update** in the Settings tab (official GitHub release check + APK download), and the downloaded APK goes to the installer only when its **SHA-256** matches.

</div>

<details>
<summary>Setup · Windows</summary>

### Windows PowerShell (recommended)

<div align="left">

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex
```

</div>

### Command Prompt (CMD)

<div align="left">

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex"
```

</div>

Open PowerShell (or CMD), paste the line and press Enter. The script:

<div align="left">

1. **Resolves releases** — KernelSU **v3.3.1** (pinned), Shizuku (latest), Shark-en **v2.6.1** (pinned tag), PadFont (latest, prereleases included), plus PadCTS with `-InstallPadCTS`.
2. **Prepares ADB** — if `adb` is missing, downloads Google's official Platform Tools zip into `%LOCALAPPDATA%\PadTools\platform-tools`.
3. **Waits for the device and installs** — waits for an authorized USB-debugging device (`adb devices`, explains the `unauthorized` popup) and installs the APKs with `adb install -r`.
4. **Opens Google Play when needed** — if the Shizuku APK cannot be installed and Google Play (`com.android.vending`) exists on the tablet, it opens Shizuku's Play page on the tablet with `am start -a android.intent.action.VIEW -d market://details?id=moe.shizuku.privileged.api -p com.android.vending`. With `-UsePlayStore` this is used instead of the GitHub download.
5. **Final summary table** — verifies the installed packages and prints a `PASS / FAIL / SKIP / UNKNOWN` table (adb · device · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont · PadCTS) plus `PASS n / FAIL n / SKIP n / UNKNOWN n` counts.
6. **Next steps** — the three steps to tap on the tablet itself.

</div>

### Output language (`-Lang`)

Every message, warning, error, table item and status is printed in **six languages (ko · en · zh · ja · ru · th)**. Without `-Lang` the script follows the PC UI language (`Get-UICulture`); anything else falls back to English.

<div align="left">

```powershell
# Force Korean (others: -Lang en | zh | ja | ru | th, default: -Lang auto)
iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -Lang ko"
```

</div>

### Options

Pass options with `iex "& { $(irm <script url>) } -Option"`.
Example: `iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -DryRun -Lang ko"`

| Option | Meaning |
|---|---|
| `-Lang auto\|ko\|en\|zh\|ja\|ru\|th` | Output language (default `auto` = PC UI language, otherwise `en`) |
| `-InstallPadCTS` | Also install the companion app PadCTS |
| `-SkipKernelSU` / `-SkipShizuku` / `-SkipShark` | Skip that app (shown as `SKIP` in the table) |
| `-IncludeShark` | Explicitly include Shark-en (included by default) |
| `-UsePlayStore` | Open Shizuku's Google Play page on the tablet instead of installing its APK |
| `-DryRun` | Preview which release/asset would be installed; nothing is downloaded |

### What must still be tapped on the tablet

For Android security the following are always tapped on the tablet itself; the script only automates installing the apps.

<div align="left">

1. USB debugging allow popup → **Allow**
2. Start **Shizuku** (wireless debugging or PC ADB) until it says `authorized`
3. In **Shark-en**: `Root manager: KernelSU` → **[One-click root]** → wait for `DONE` (if it fails, do not tap repeatedly; reboot and try once more)
4. Allow PadFont in KernelSU **[Superuser]** → in PadFont apply a font → **[Soft reboot]**

</div>

### Signature conflict

`INSTALL_FAILED_UPDATE_INCOMPATIBLE` means the same app is already installed with a different signature (or a newer version). Remove it once and run again:

<div align="left">

```powershell
adb uninstall me.weishu.kernelsu         # KernelSU
adb uninstall moe.shizuku.privileged.api # Shizuku
adb uninstall dev.warage.padfont         # PadFont
adb uninstall dev.warage.padcts          # PadCTS (if installed)
```

</div>

</details>

## Notes and cautions

<div align="left">

- **No normal reboot** — a full reboot clears temporary root and returns the stock font. One full reboot always recovers a broken state.
- **Apps with their own downloadable fonts** — Google Play, Chrome, Gmail etc. use `FontsProvider`, so text inside those apps may stay unchanged.
- **Font limits** — single `.ttf` / `.otf` up to 48 MB; `.ttc` collections are not supported.
- **SELinux** — the app works under Enforcing (`chcon` to `system_file` before mounting); Permissive/Disabled shows a warning.
- **No conflict with Ember** — PadFont only uses `/data/adb/padfont/` and `/data/adb/post-fs-data.d/padfont.sh`.
- **License** — GPL-3.0-only, following [`wolfdate25/ember`](https://github.com/wolfdate25/ember). See [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).

</div>

## Verified on a real device

<div align="left">

- **OPD2515 · ColorOS 17 physical device**: applying a font + soft reboot was confirmed successful (v0.2.10 EBUSY fix included) — the basis of the stable v1.0.0 release.
- **Still unverified**: the in-app update flow on a physical device (download, SHA-256 check, "Install unknown apps" prompt and installer screen), a real Windows PowerShell 5.1 / 7 run of `tools/setup-windows.ps1` (no `pwsh` in the build sandbox), guide buttons opening the browser / copying to the clipboard, text width and wrapping of all six languages on a physical device, and the emulator UI smoke job (no `/dev/kvm` locally).
- **Changelog**: the full history is in [CHANGELOG.md](../CHANGELOG.md) and the v1.0.0 release notes are in [docs/releases/v1.0.0.md](releases/v1.0.0.md).

</div>

<details>
<summary>More links</summary>

[CHANGELOG.md](CHANGELOG.md)

</details>

</div>
