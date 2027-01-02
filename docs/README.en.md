<div align="center">

# PadFont

[한국어](../README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadFont icon">

**Change the system font on the OPPO Pad Mini (OPD2515 · ColorOS 17) with a TTF/OTF file**

[**⬇ Download the latest release (PadFont-2.0.1.apk)**](https://github.com/WaraGe/PadFont/releases/latest) · [Changelog (Releases)](https://github.com/WaraGe/PadFont/releases)

Current version **2.0.1** (versionCode 70) · package `dev.warage.padfont` · [Detailed install guide](../GUIDE-v1.0.md)

</div>

---

## Features

- **Font change** — pick a `.ttf`/`.otf` stored on the tablet, preview it with sample text, then apply it as the system font. Choose the scope: **Korean + Latin / Korean only / Latin only**; a font without Korean glyphs is warned about and the apply button is locked.
- **Temporary root (`su`) only** — no Xposed, Zygisk, Vector or Ember hooks, and the `/system` partition is never modified. It only overlays the font file and font XML with a temporary `mount --bind`.
- **Safe return** — the applied font stays across screen lock/unlock; apply with the app's **Soft reboot**. A full power cycle releases the temporary apply and returns to the stock font; **Restore stock → Soft reboot** reverts at once.
- **Status check and re-apply** — home shows temporary root, mount folder write access, applied font/backup and SELinux state; after a full reboot use **Reapply saved font**.
- **In-app updates** — check GitHub Releases, verify SHA-256, then install. Themes (auto/light/dark), six languages (한국어·English·中文·日本語·Русский·ไทย) and five app icons.

## Requirements

| Item | Details |
|---|---|
| Device | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01 (Chinese ROM); global ROM (OPD2516 etc.) not verified |
| Android | Android 9.0 or later (minSdk 28) |
| Preparation | Temporary root — Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1** (links below) |
| Permissions | 2 (`INTERNET`, `REQUEST_INSTALL_PACKAGES`) |

## Install and use

1. Download `PadFont-2.0.1.apk` from [Releases](https://github.com/WaraGe/PadFont/releases/latest) and install it. Check integrity with `.sha256`.
2. Prepare temporary root: start Shizuku → in Shark-en choose **Root manager → KernelSU** and tap **[One-click root]** (wait for `DONE`) → allow PadFont in KernelSU **Superuser** → tap **Check again** on the PadFont home. Skip this if temporary root is already active.
3. On the home **FONT** card pick a `.ttf`/`.otf` file, choose the scope and tap **Apply font** → **Soft reboot** (the screen may go dark for 10–20 s).
4. After it turns on, check the font in the system Settings app. After a full reboot use **Reapply saved font → Soft reboot**; to return to the stock font use **Restore stock → Soft reboot**.

<details>
<summary><b>Requirements and first-time setup (step by step)</b></summary>

| Item | Purpose | Link |
|---|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | Start over wireless debugging or PC ADB to prepare the Shark-en connection | |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | Enables temporary root until the next reboot (**pinned to v2.6.1** — 2.6.10 stalls at the tablet install step) | |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | Grants PadFont superuser rights (**pinned to v3.3.1** — v3.3.2+ may not match the kernel module) | |

1. Turn on **Developer options → USB (or wireless) debugging** (Settings → About tablet → tap Build number 7 times → Developer options).
2. Install Shizuku, KernelSU v3.3.1 and Shark-en v2.6.1. Pass any ColorOS security warning or slide verification on the tablet screen. **Zygisk Next · Vector · Ember are not needed.**
3. Start Shizuku until it shows `authorized`; in Shark-en choose **KernelSU** as Root manager and tap **[One-click root]** → `DONE` in the log means success. If it fails, do not tap again in the same boot — reboot and try once more.
4. Allow PadFont in KernelSU → **Superuser**, then tap **Check again** on the PadFont home and confirm Temporary root (su) is connected. When used with PadCTS, allow each app separately.

**Global ROM Shizuku note** — If Shizuku fails with 'Permission limited' or the ADB permission grant is refused, turn on Developer options → 'Disable permission monitoring'. On ColorOS 16.0.7+ global ROM it may be renamed 'Disable system optimization' and hidden: switch the system language to English, find it in Settings search, turn it on with 'Turn on anyway', then switch back.

For installing several apps at once from a PC, see the Windows (and Linux) commands and step-by-step guide in [GUIDE-v1.0.md](../GUIDE-v1.0.md).

</details>

<details>
<summary><b>FAQ and cautions</b></summary>

- **Can I update KernelSU to the newest version?** No. v3.3.2 or newer may mismatch the kernel LKM and break soft reboot; stay on **v3.3.1**.
- **I rebooted fully by mistake.** Temporary root with Shark-en → allow PadFont in KernelSU → **Reapply saved font → Soft reboot**. Settings and apps stay.
- **Letters show as boxes (□□□) or the font looks wrong.** **Restore stock → Soft reboot** brings everything back. A font without Korean glyphs is warned about and blocked before applying.
- **Shark-en [One-click root] fails.** Do not tap repeatedly in the same boot; reboot and try once more. Check that Shizuku is `authorized`.
- **Why does text inside Chrome, Gmail or Google Play stay the same?** Those apps use their own downloadable fonts (`FontsProvider`), so the system font change does not reach every screen.
- **Is it OK with Ember?** PadFont only writes to `/data/adb/padfont/`, separate from Ember (`/data/adb/oppopilot/`). If another font app is installed, restore stock in that app first.
- **Does it change Breeno or the default assistant?** No. PadFont only changes system fonts (that is PadCTS's job).
- **Font limits** — a single `.ttf`/`.otf` up to 48 MB; `.ttc` collections are not supported.
- **If an update reports a signature mismatch**, restore stock and soft reboot first. Uninstalling clears app data, so allow KernelSU again after reinstalling.

</details>

<details>
<summary><b>Permissions and security</b></summary>

- It requests exactly **two permissions** — `INTERNET` (check and download in-app updates from the official GitHub releases) and `REQUEST_INSTALL_PACKAGES` (open the system installer). No storage, contacts or location.
- Root is used only for `su -c` commands and there are 0 hooks. It only uses `/data/adb/padfont/` and `/data/adb/post-fs-data.d/padfont.sh`, and works under SELinux Enforcing.
- System files are never modified — only temporarily overlaid — so a full power cycle always returns to the stock font (no brick risk).
- Updates hand only an APK whose SHA-256 matches to the installer, and the prepare buttons open official pages in the browser.

</details>

<details>
<summary><b>Docs · License</b></summary>

- [Detailed install guide (GUIDE-v1.0.md)](../GUIDE-v1.0.md) · [Third-party notices](../THIRD_PARTY_NOTICES.md)
- License: **GPL-3.0-only** ([LICENSE](../LICENSE))
- Verified on a real device: font apply + soft reboot on OPD2515 (ColorOS 17). The in-app update flow and the global ROM are unverified.

</details>

## Changelog

The full changelog is on **[GitHub Releases](https://github.com/WaraGe/PadFont/releases)**.
