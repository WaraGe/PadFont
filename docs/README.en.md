# PadFont

[한국어](../README.md) | **English** | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadFont icon" style="border-radius:24px;">

A lightweight Android app that changes the **system font** on the OPPO Pad Mini (OPD2515 · ColorOS 17) using **temporary root (`su`) only**.

- **No Xposed, Vector, Zygisk or Ember hooks** — none of the hook code that caused the `system_server` (`oplus.fg`) `DeadObjectException` soft-reboot crash in Ember (`wolfdate25/ember`).
 - **Only two permissions, both for in-app updates** — `INTERNET` and `REQUEST_INSTALL_PACKAGES`, used only to check, download and install official GitHub releases from inside the app. Root is used only to run `su -c` commands. Zero hooks.
- **Liquid Glass 3-tab UI** — a floating Liquid Glass capsule navigation bar with **Home (Apply) · Settings · Guide**. Translucent tint, sheen highlight, 1dp specular border, soft shadow and a 200ms sliding selection indicator (API 33+ RuntimeShader gloss with a safe fallback), built only with Android APIs.
- **In-app update** — the Settings tab checks the latest official GitHub release (once a day on launch + manual check); the Liquid Glass popup offers `[Update]`, downloads the APK, verifies its **SHA-256** and opens the system installer.
- **`/system` is never modified** — fonts and patched font XMLs are only overlaid with temporary `mount --bind`. A full reboot always brings the stock font back, so there is no bootloop risk.
- **In-app detailed guide (`GUIDE`)** — eight prepare-item buttons that open the official pages in your browser, six beginner steps, PowerShell and CMD copy buttons, a `-Lang` example and an FAQ, all in six languages.
- **Windows one-click setup script (`tools/setup-windows.ps1`)** — installs ADB if missing, downloads and installs KernelSU v3.3.1 · Shizuku · Shark-en · PadFont, opens Google Play when needed and prints a `PASS / FAIL / SKIP / UNKNOWN` summary table. Output in six languages (`ko`/`en`/`zh`/`ja`/`ru`/`th`).
- **Five custom launcher icons** — Amber (default), Cobalt, Sage, Titanium and Burgundy.
- **Six UI languages** — 한국어 · English · 中文 · 日本語 · Русский · ไทย, with automatic device-language detection (any other language falls back to English) and a manual picker.

- **Auto-theme flip no longer recreates mid-action (v1.2.4)** — in Auto theme, a device light/dark change made `onConfigurationChanged` call `recreate()` unconditionally. During a font apply / restore / reapply / soft reboot (`busy`) or a readiness-row re-check (`checkingItem`) that destroyed the activity that owned the running su script: the recreated screen started with `busy=false` and enabled buttons (a second apply could overlap the first on the same `stage/` files and `mounts.list.new`), and the finished action's notice / soft-reboot prompt went to the destroyed instance and was dropped. Such a flip is now only remembered (`pendingThemeRecreate`) and replayed once by the first `render()` after the work ends (no soft-reboot dialog opens on the soon-destroyed screen; the recreated screen shows the saved notice and the top-bar reboot button). Idle auto-theme flips and recreates during an update check/download (which are adopted) stay the same.
- **Slider scroll & stray-touch fix (v1.2.3)** — the transparency slider used to claim the touch on ACTION_DOWN (`requestDisallowInterceptTouchEvent(true)`) and jump the value right away, so a vertical swipe that started on the full-width slider could not scroll the Settings page and an accidental touch changed the saved transparency. It now behaves like the platform SeekBar (`GlassSliderGesture`): a drag starts only after the horizontal touch slop (then it claims the drag and applies the first value), a vertical-dominant swipe is yielded to the ScrollView, a tap without a drag seeks to that position, and ACTION_CANCEL ends the drag.
- **Clean minimal white/dark backdrop restored (v1.2.2)** — the v1.2.1 coloured ambient gradient and light orbs (which looked yellow/green in light mode) looked garish on the device, so the page background is back to a clean, minimal neutral solid: light mode `#F5F6F8` off-white, dark mode `#0E1014` deep neutral dark, with no gradient or coloured orbs (`op_background` matches them, so the window, status bar and navigation bar join seamlessly). Everything from v1.2.1 stays: truly clear 100% dock glass with blur fading to zero, separate dock/card transparency sliders, fixed opaque update popups/dialogs, the custom circular-thumb slider and stronger light-mode contrast. Same original signing key `408e290b…fd239d`.
- **Truly clear 100% glass · separate dock/card transparency · light-mode contrast fix (v1.2.1)** — the transparency slider is split into two independent sliders: **Dock** (floating capsule bar, selection indicator and dock blur) and **Card** (card surfaces only); update popups and dialogs are excluded from both sliders and always stay crisp and opaque. Moving one never changes the other (defaults: dock 35%, card 20%; the old v1.2 value migrates to the dock only). At 100% the tint, sheen, bounce, gloss and dock blur all drop to zero, so the background, cards and text behind show through clear, and the shadow is clipped outside the glass (`clipOutPath`). Adds a light/dark ambient gradient with light orbs, a custom circular-thumb slider with the live `XX%` value at the top right, and stronger light-mode contrast (`op_text_muted`, `op_track`). Same original signing key `408e290b…fd239d`.
- **Launch update popup with an ON/OFF switch · 0–100% Liquid Glass slider (v1.2)** — each time the app opens it checks quietly for a new version and pops it up right away; turn automatic popups off with "Update popup on launch" in Settings → updates (manual check and the daily check stay). Automatic failures such as 403 rate limits or offline are ignored silently. The three transparency presets are now a 0–100% slider that applies and saves while dragging (0% = densest and opaque, 100% = fully clear; old presets clear/medium/dense migrate to 41% / 23% / 9%). The glass has a top sheen + bottom bounce, a sub-1dp gradient inner rim and a five-layer shadow. Same original signing key `408e290b…fd239d`.
- **Silent daily check no longer shows the busy state on a recreated screen (v1.1.9)** — v1.1.8's `startCheck()` set `updateChecking=true` and re-rendered the Settings card before looking at `manual`, so while the 24-hour daily auto check (`manual=false`) was running a recreation (theme/language switch, Auto-theme dark-mode flip) made the new Settings screen show "Checking for updates…" and disabled [Check now] / [Install update] until it finished. The busy state now follows `AppUpdater.checkShowsBusy(manual, installAfter)` — manual checks and check-then-install only — and the silent check shares the single-flight slot without touching the UI state (PadCTS `checkQuiet` parity). `lastUpdateCheckMs` is recorded only after a live screen receives the result, so when a silent check is not adopted the next launch (24 h elapsed) simply runs the daily check again. Same original signing key `408e290b…fd239d`.
- **Update check hand-over across a recreation (v1.1.8)** — the in-app update check used to run on the activity's own `updateWorker` and post its result to that activity, so a recreation during a manual check or check-then-install (theme/language switch, system dark-mode flip in Auto theme) shut the worker down and dropped the busy line, the update dialog and the up-to-date/error message. The check now runs on a process-wide `UPDATE_CHECK` (`SingleFlight`) and `UPDATE_CHECK_WORKER`; `onCreate`'s `adoptUpdateCheck()` keeps the busy state and adopts the callback so the recreated screen receives the dialog / installer / error. The silent daily auto check is not adopted (PadCTS `checkQuiet` parity). Same original signing key `408e290b…fd239d`.
- **Update download hand-over across a recreation · narrow 3-up buttons (v1.1.7)** — the in-app update download used to run on a per-activity worker that `onDestroy()` shut down, and its result was posted only to the destroyed screen, so a recreation mid-download (system dark-mode flip in Auto theme, low memory) lost the verified APK. The download now runs on a process-wide worker and `SingleFlight` lets the recreated screen adopt the completion callback (still adoptable until the main-thread delivery), so the verified APK still opens the installer. In narrow windows (360–480 dp) the 3-up Liquid Glass transparency row (Russian "✓ Прозрачный" ≈ 108 dp over a ~53–93 dp text budget) and the install-blocked dialog buttons stack full width instead of wrapping to two lines.
- **Narrow-window 6-language layout · direct install intent (v1.1.6)** — in a multi-window / split-screen window (360–480 dp) the 5-up icon labels (Thai "ไทเทเนียม" ≈ 96 dp, Japanese "バーガンディ" ≈ 72 dp), the right-hand readiness pill (Russian "Нужно применить снова" ≈ 186 dp), the font-fact chip rows and the guide link buttons were clipped or squeezed. Below 560 dp the icon card uses 3 columns (3+2 with a spacer), below 600 dp the readiness pill moves under the label (up to 2 lines), chips wrap onto the next line (`Views.chipFlow`), and guide links stack vertically in narrow windows (`Views.actions`). `launchInstaller()` no longer gates on `Intent.resolveActivity()` (filtered by Android 11+ package visibility): it re-checks the file, starts ACTION_VIEW directly and reports only a real `ActivityNotFoundException`.
- **Older update APK cleanup · partial-file safety · provider query (v1.1.5)** — PadFont never pruned `cache/updates`, so every in-app update left the previous ~0.5 MB APK behind for good. After the new APK passes SHA-256 verification (and again once the update is installed) older `PadFont-*.apk` files and stale `*.part` files are deleted, keeping the verified APK that is being installed. `downloadToFile()` now removes its `.part` file on any failure (RuntimeException/Error too, not only IOException) and renames straight over an existing APK instead of deleting it first. `UpdateFileProvider.query()` answers `_display_name`/`_size` with a sanitized MatrixCursor instead of null, and drops null/blank column names; unknown columns such as `_data` read back as null.
- **Boot hook kept through the apply prep step · download state cleanup (v1.1.4)** — when a saved font configuration exists, step 1 (prep) of `FontRepository.apply()` now unmounts with `FONT_KEEP_HOOK=1`, so `/data/adb/post-fs-data.d/padfont.sh` survives a process death right after prep (before, the plain restore deleted the hook as soon as an apply started). A recreate during an in-app update download (theme/language/icon switch or system dark mode) clears the stale "downloading…" message via the saved `update_active` flag, and `working()` blocks those switches while the download runs.
- **Signing-key rotation lineage (v1.1.3)** — the pre-install check now accepts a rotated APK whose signing history (`getSigningCertificateHistory()`) still contains the installed app's signer (`InstallCheck.signersCoverInstalled`, a subset test). Before, only an identical signer set passed, so a valid rotated release was blocked with "different signing key". Unrelated keys (the re-signed v1.0 case) stay blocked.
- **Boot-hook preservation in the EBUSY commit window (v1.1.2)** — the commit order `font.sh restore` → `mv` → `font.sh apply` deleted the `/data/adb/post-fs-data.d/padfont.sh` boot hook during the unmount, so if the app process died or the final apply failed in between, a cold reboot silently stopped re-applying the saved font. The commit unmount now runs `FONT_KEEP_HOOK=1` so the hook survives (a normal stock restore still removes it). Version **v1.1.2** (versionCode 26, original key `408e290b…fd239d`).
Version: **v1.2.4** (auto-theme flip deferred while a font action runs · slider scroll & stray-touch fix · v1.2.2 (stable release · clean minimal white/dark backdrop restored · **v1.2.1** · truly clear 100% glass · separate dock/card transparency · light-mode contrast · **v1.2** · launch update popup ON/OFF · 0–100% Liquid Glass slider · premium glass · v1.1.9 · stable release · builds on v1.1 · **verified on a physical OPD2515 · ColorOS 17: font apply + soft reboot** · Liquid Glass UI · in-app update (403 fallback · signer check · rotation lineage · atomic store) · in-app icon sync · auto theme · boot hook kept in every apply window · two permissions · full history in [CHANGELOG.md](CHANGELOG.md))

> **Signing key & in-app update (v1.1.1)** · Signed with the same original key as v0.1.0–v1.1 (`408e290b…fd239d`). `v1.0.0` / `v0.2.x` / `v1.1` users can update in place. If you installed the mis-signed v1.0 (2026-12-25 01:05 KST, a different key), restore stock → soft reboot, uninstall that app, then install the new APK. From v1.1.1 the in-app updater checks signing keys before opening the installer and explains this mismatch (allow KernelSU again after reinstalling).

---

## Quick summary (5 minutes)

| Step | What to do | Where |
|---|---|---|
| 1 | (Optional) Run **one line** in PowerShell or CMD to auto-install KernelSU v3.3.1 · Shizuku · Shark-en · PadFont | PC |
| 2 | Start Shizuku (wireless debugging / PC ADB) → Shark-en `Root manager: KernelSU` → **[One-click root]** → allow PadFont in KernelSU `[Superuser]` | Tablet (tap it yourself) |
| 3 | In PadFont choose a font → pick the scope → **[Apply font]** → **[Soft reboot]** | Tablet |

> ⚠️ **Do not use a normal reboot (power off and on).** It clears temporary root and returns the font to stock.
> Only use **[Soft reboot]** (top bar icon or the button in the Actions card) to apply a font.
> After re-rooting temporarily, tap **[Reapply saved font]** to restore your saved font.

---

## ① PadFont vs Ember at a glance

| Item | PadFont | Ember (`wolfdate25/ember`) |
|---|---|---|
| Hook modules | **None** (no Zygisk Next · Vector) | Needs Zygisk Next · Vector (per the original DCInside guide) |
| Root usage | `su` commands only | Vector daemon · launcher hooks |
| Android permissions | **Two** (`INTERNET` · `REQUEST_INSTALL_PACKAGES`, in-app update only) | — |
| System partition | Never modified (temporary `mount --bind`) | — |
| After a full reboot | Temporary root and font are cleared → stock font returns (apps and settings stay) | — |
| Re-applying | Shark-en → KernelSU → PadFont again | — |
| In-app guide | **Guide tab** (device-verified badge · prepare buttons · 6 steps · FAQ) | — |

PadFont changes the system font with su (KernelSU) alone — no Zygisk Next, Vector or Ember hooks. It is much lighter and avoids hook-related crashes. A full reboot clears temporary root and the font, so just apply again in the order Shark-en → KernelSU → PadFont; installed apps and settings stay.

### What PadFont never does (safety boundary)

- **It never disables Breeno, never changes the default digital assistant and never edits `safecenter_system_optimization`.** That is [`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest)'s job.
- It never touches settings other than the system font (package enable/disable, `settings put`, accessibility, ...).

---

## ② Requirements (official links only)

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

---

## ③ Windows one-click setup

### Windows PowerShell (recommended)

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex
```

### Command Prompt (CMD)

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex"
```

Open PowerShell (or CMD), paste the line and press Enter. The script:

1. **Resolves releases** — KernelSU **v3.3.1** (pinned), Shizuku (latest), Shark-en **v2.6.1** (pinned tag), PadFont (latest, prereleases included), plus PadCTS with `-InstallPadCTS`.
2. **Prepares ADB** — if `adb` is missing, downloads Google's official Platform Tools zip into `%LOCALAPPDATA%\PadTools\platform-tools`.
3. **Waits for the device and installs** — waits for an authorized USB-debugging device (`adb devices`, explains the `unauthorized` popup) and installs the APKs with `adb install -r`.
4. **Opens Google Play when needed** — if the Shizuku APK cannot be installed and Google Play (`com.android.vending`) exists on the tablet, it opens Shizuku's Play page on the tablet with `am start -a android.intent.action.VIEW -d market://details?id=moe.shizuku.privileged.api -p com.android.vending`. With `-UsePlayStore` this is used instead of the GitHub download.
5. **Final summary table** — verifies the installed packages and prints a `PASS / FAIL / SKIP / UNKNOWN` table (adb · device · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont · PadCTS) plus `PASS n / FAIL n / SKIP n / UNKNOWN n` counts.
6. **Next steps** — the three steps to tap on the tablet itself.

### Output language (`-Lang`)

Every message, warning, error, table item and status is printed in **six languages (ko · en · zh · ja · ru · th)**. Without `-Lang` the script follows the PC UI language (`Get-UICulture`); anything else falls back to English.

```powershell
# Force Korean (others: -Lang en | zh | ja | ru | th, default: -Lang auto)
iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -Lang ko"
```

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

1. USB debugging allow popup → **Allow**
2. Start **Shizuku** (wireless debugging or PC ADB) until it says `authorized`
3. In **Shark-en**: `Root manager: KernelSU` → **[One-click root]** → wait for `DONE` (if it fails, do not tap repeatedly; reboot and try once more)
4. Allow PadFont in KernelSU **[Superuser]** → in PadFont apply a font → **[Soft reboot]**

### Signature conflict

`INSTALL_FAILED_UPDATE_INCOMPATIBLE` means the same app is already installed with a different signature (or a newer version). Remove it once and run again:

```powershell
adb uninstall me.weishu.kernelsu         # KernelSU
adb uninstall moe.shizuku.privileged.api # Shizuku
adb uninstall dev.warage.padfont         # PadFont
adb uninstall dev.warage.padcts          # PadCTS (if installed)
```

---

## ④ Manual install — step by step (for beginners)

The same content is in the app's **Guide (`GUIDE`)** tab in six languages.

1. **Developer options · USB (or wireless) debugging** — Settings → About device → tap Build number 7 times → Developer options → turn on **USB debugging**. Connect the tablet to the PC with a cable, or turn on wireless debugging on the same Wi-Fi. (Needed for the PC one-click setup.)
2. **Install Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1** — download from the requirements table above or use the PC one-click setup. If a ColorOS security warning (unknown sources) or a slide verification appears on the tablet screen, pass it on the screen. Use KernelSU **v3.3.1** only, and keep Shark-en pinned to **v2.6.1**.
3. **Start Shizuku + Shark-en [One-click root]** — start Shizuku via wireless debugging (or PC ADB) until it shows `authorized`. In Shark-en confirm Shizuku (`authorized`), choose **KernelSU** as the Root manager and tap **[One-click root]** → `DONE` in the log means success. If it fails, do not keep tapping in the same boot — reboot and try once more.
4. **Allow PadFont in KernelSU** — KernelSU Manager → **[Superuser]** tab → allow PadFont. Back in PadFont tap **[Check again]** at the top and confirm Temporary root (su) turns Connected.
5. **Pick and apply a font in PadFont** — in the `FONT` card pick a `.ttf`/`.otf`, choose the scope (`Korean + English` / `Korean only` / `English only`) and tap **[Apply font]**.
6. **Soft reboot** — tap **[Soft reboot]**; the font applies system-wide after 10–20 seconds. **Never a normal reboot!**

> Original reference: [오패미 임시 루팅 + 서클 투 서치 — dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) (OPD2515 · ColorOS 17.0.1.201 CN. That guide is for Ember/CTS and includes Zygisk Next · Vector · Ember — **PadFont does not need them**.)

---

## ⑤ FAQ and cautions

- **Q. Can I update KernelSU to the newest version?** — No. v3.3.2 or newer can mismatch the kernel LKM and break soft reboot. Stay on **v3.3.1**.
- **Q. I rebooted fully by mistake.** — Shark-en temporary root → allow PadFont in KernelSU → **[Reapply saved font]** → **[Soft reboot]**. Installed apps and settings stay.
- **Q. The font looks wrong or does not apply.** — **[Restore stock]** → **[Soft reboot]** brings everything back. A font without Korean glyphs would show `□□□`, so the app warns you and locks the apply button.
- **Q. Shark-en [One-click root] fails.** — Do not tap repeatedly in the same boot: reboot and try once more. Check that Shizuku is `authorized` again.
- **Q. Why does text inside Google Play, Chrome or Gmail stay the same?** — Those apps use their own downloadable fonts (`FontsProvider`) instead of the system font. This is normal.
- **Q. Is it OK if Ember is already installed?** — Yes. PadFont only writes to `/data/adb/padfont/`, separate from Ember (`/data/adb/oppopilot/`). You do not need to apply both.
- **Q. Does PadFont change Breeno, the default assistant or safecenter settings?** — **No.** PadFont only changes system fonts. It never disables Breeno, changes the default assistant or edits `safecenter_system_optimization` (that is PadCTS's job).
- **Q. Tapping a prepare button does not download anything inside the app?** — The prepare buttons only open the official page in your browser (or copy the link when no browser can open). `INTERNET` is used only for the **in-app update** in the Settings tab (official GitHub release check + APK download), and the downloaded APK goes to the installer only when its **SHA-256** matches.

---

## ⑥ PadCTS (companion app)

[`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest) handles **Circle to Search (CTS) · Gemini** on top of the same temporary root (`su`). PadFont only changes fonts; PadCTS only launches the assistant.

- Add it to the one-click setup: `iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -InstallPadCTS"`
- PadCTS manages the Google app, the default assistant and Breeno; its storage folder is fully separate from PadFont.

---

## ⑦ Two permissions · security

- **Exactly two Android permissions** — `INTERNET` and `REQUEST_INSTALL_PACKAGES`, both for the **in-app update only**: `INTERNET` checks the latest stable release of `WaraGe/PadFont` at `api.github.com` and downloads the release asset (`PadFont-*.apk` · `.sha256`) from `github.com`; `REQUEST_INSTALL_PACKAGES` only opens the system installer after you tap `[Update]`. No storage, contacts, notification or other permissions.
- **SHA-256 verification** — a downloaded APK is compared with the release `.sha256` asset (or the GitHub API `digest`); only a match reaches the installer. A mismatch deletes the file and shows an error.
- **No hooks** — no Xposed, Zygisk Next, Vector or launcher hook code.
- **`/system` untouched** — temporary `mount --bind` only; a full reboot always restores stock.
- **Write scope** — only `/data/adb/padfont/` and (optional) `/data/adb/post-fs-data.d/padfont.sh`. The in-app update writes only `cache/updates/*.apk` and exposes just that file to the installer through a dependency-free, non-exported `ContentProvider` (`UpdateFileProvider`) with a temporary read grant.
- **No background service or notifications** — the update check runs silently at most once a day when the app opens and is skipped without errors when offline.
- **PC script** — writes only to `%TEMP%` and `%LOCALAPPDATA%\PadTools`, and only contacts official https hosts (`api.github.com` · `github.com` · `raw.githubusercontent.com` · `dl.google.com` · `play.google.com`). It never touches Breeno, the assistant, `safecenter_system_optimization` or `settings put`.

---


## Notes and cautions

- **No normal reboot** — a full reboot clears temporary root and returns the stock font. One full reboot always recovers a broken state.
- **Apps with their own downloadable fonts** — Google Play, Chrome, Gmail etc. use `FontsProvider`, so text inside those apps may stay unchanged.
- **Font limits** — single `.ttf` / `.otf` up to 48 MB; `.ttc` collections are not supported.
- **SELinux** — the app works under Enforcing (`chcon` to `system_file` before mounting); Permissive/Disabled shows a warning.
- **No conflict with Ember** — PadFont only uses `/data/adb/padfont/` and `/data/adb/post-fs-data.d/padfont.sh`.
- **License** — GPL-3.0-only, following [`wolfdate25/ember`](https://github.com/wolfdate25/ember). See [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).

## Verified on a real device

- **OPD2515 · ColorOS 17 physical device**: applying a font + soft reboot was confirmed successful (v0.2.10 EBUSY fix included) — the basis of the stable v1.0.0 release.
- **Still unverified**: the in-app update flow on a physical device (download, SHA-256 check, "Install unknown apps" prompt and installer screen), a real Windows PowerShell 5.1 / 7 run of `tools/setup-windows.ps1` (no `pwsh` in the build sandbox), guide buttons opening the browser / copying to the clipboard, text width and wrapping of all six languages on a physical device, and the emulator UI smoke job (no `/dev/kvm` locally).
- **Changelog**: the full history is in [CHANGELOG.md](../CHANGELOG.md) and the v1.0.0 release notes are in [docs/releases/v1.0.0.md](releases/v1.0.0.md).

Other languages of this document: [한국어](../README.md) · [中文](README.zh.md) · [日本語](README.ja.md) · [Русский](README.ru.md) · [ไทย](README.th.md).
Other languages of this document: [한국어](../README.md) · [中文](README.zh.md) · [日本語](README.ja.md) · [Русский](README.ru.md) · [ไทย](README.th.md).
