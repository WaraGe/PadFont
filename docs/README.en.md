<div align="center">

# PadFont

[한국어](../README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadFont icon">

**Change the system font on the OPPO Pad Mini (OPD2515 · ColorOS 17) with a TTF/OTF file**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadFont?label=release&color=B45309)](https://github.com/WaraGe/PadFont/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](../LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-B45309) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ Download the latest release (PadFont-2.0.2.apk)**](https://github.com/WaraGe/PadFont/releases/latest) · [Changelog (Releases)](https://github.com/WaraGe/PadFont/releases) · [Detailed install guide (GUIDE-v1.0.md)](../GUIDE-v1.0.md)

Current version **2.0.2** (versionCode 71) · package `dev.warage.padfont` · [detailed install guide](../GUIDE-v1.0.md)

</div>

---

<div align="center">

### Five app icons

Launcher icons you can pick in the app settings (default **Amber** — changed without reinstalling).

<table>
  <tr>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_amber.webp" width="88" alt="Amber icon"><br><sub><b>Amber</b> (default)</sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_cobalt.webp" width="88" alt="Cobalt icon"><br><sub><b>Cobalt</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_sage.webp" width="88" alt="Sage icon"><br><sub><b>Sage</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_titanium.webp" width="88" alt="Titanium icon"><br><sub><b>Titanium</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_burgundy.webp" width="88" alt="Burgundy icon"><br><sub><b>Burgundy</b></sub></td>
  </tr>
</table>

</div>

---

## Features

| Feature | What it does |
|---|---|
| **Font change** | Pick a `.ttf`/`.otf` saved on the tablet, preview it with sample text and apply it as the system font. Scope can be **Korean + English / Korean only / English only**, and a font without Hangul is blocked with a warning. |
| **Temporary root (`su`) only** | No Xposed, Zygisk, Vector or Ember hooks, and `/system` is never modified — font files and font XML are only overlaid with a temporary `mount --bind`. |
| **Safe return** | The applied font survives lock/unlock and is activated by the in-app **soft reboot**. A full power-off clears the temporary overlay and returns to the stock font; **Restore stock → soft reboot** reverts at once. |
| **Status and re-apply** | Check temporary root, mount-folder write access, applied font/backup and SELinux status on the home screen, and re-apply the saved font after a full reboot. |
| **Convenience** | 5 app icons (Amber · Cobalt · Sage · Titanium · Burgundy), themes (auto/light/dark), Liquid Glass UI, 6 languages (한국어·English·中文·日本語·Русский·ไทย). |
| **In-app updates** | Check GitHub Releases, verify SHA-256 and install. PC setup scripts (`tools/setup-windows.ps1` · `tools/setup-unix.sh`) are included too. |

## Requirements

| Item | Details |
|---|---|
| Device | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01 (Chinese ROM) baseline · global ROM (OPD2516 etc.) not verified |
| Android | Android 9.0 or later (minSdk 28) |
| Prerequisites | Temporary root — Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1** (links in the fold below) |
| Permissions | 2 (`INTERNET`, `REQUEST_INSTALL_PACKAGES`) |
| Font files | Single `.ttf`/`.otf` up to 48 MB · `.ttc` collections unsupported |

## Install and use

1. Download `PadFont-2.0.2.apk` from [Releases](https://github.com/WaraGe/PadFont/releases/latest) and install it. Check integrity with `.sha256`.
2. Prepare temporary root: start Shizuku → in Shark-en choose **Root manager → KernelSU** and tap **[One-click root]** (wait for `DONE`) → allow PadFont under KernelSU **Superuser** → tap **Re-check** on PadFont's home. Skip this if temporary root is already active.
3. In **FONT** on the home screen pick a `.ttf`/`.otf` file, choose the scope and tap **Apply font** → **Soft reboot** (the screen may go dark for 10–20 s).
4. After it comes back, check the font in system settings. After a full reboot use **Re-apply saved font → Soft reboot**; to return to the stock font use **Restore stock → Soft reboot**.

<details>
<summary><b>Prerequisites and first install (step by step)</b></summary>

| Item | Role | Link |
|---|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | Start over wireless debugging or PC ADB to prepare the Shark-en connection | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | Activates temporary root until reboot (**pin v2.6.1** — 2.6.10 stalls at the tablet install step) | [Release](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | Grants superuser to PadFont (**pin v3.3.1** — v3.3.2+ may not match the kernel module) | [Release](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |

1. Turn on **Developer options → USB (or wireless) debugging** (Settings → About tablet → tap Build number 7 times → Developer options).
2. Install Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1. Pass any ColorOS security warning or swipe-to-verify on the tablet screen. **Zygisk Next · Vector · Ember are not needed.**
3. Start Shizuku, confirm `authorized`, choose **KernelSU** as Root manager in Shark-en and tap **[One-click root]** — success shows `DONE` in the log. If it fails, do not repeat in the same boot; reboot and try once more.
4. Under KernelSU → **Superuser** allow PadFont, then check that ‘Temporary root (su)’ is connected in PadFont's **Re-check**. If you also use PadCTS, allow them **per app**.

**Global ROM Shizuku note** — if Shizuku fails with 'Permission limited' or ADB grant is refused, turn on Developer options → 'Disable permission monitoring'. On ColorOS 16.0.7+ global ROM it is renamed 'Disable system optimization' and may be hidden; switch the system language to English, find it in Settings search, turn it on ('Turn on anyway') and switch the language back.

To install several apps at once from a PC, see the Windows (and Linux) commands and step-by-step guide in [GUIDE-v1.0.md](../GUIDE-v1.0.md).

</details>

<details>
<summary><b>FAQ and cautions</b></summary>

- **Can I update KernelSU to the newest version?** No. v3.3.2+ may not match the kernel LKM and can break the soft reboot — keep **v3.3.1**.
- **I did a full reboot by mistake.** Shark-en temporary root → allow PadFont in KernelSU → **Re-apply saved font → Soft reboot**. Installed apps and settings stay.
- **Letters show as boxes (□□□) or the font looks wrong.** **Restore stock → Soft reboot** brings it back. Fonts without Hangul are warned about and the button is locked before applying.
- **Shark-en [One-click root] fails.** Do not keep tapping in the same boot; reboot and try once. Check that Shizuku is `authorized`.
- **Why is text inside Chrome·Gmail·Google Play unchanged?** Those apps use their own fonts (`FontsProvider`), so the system font change does not reach some screens.
- **Can it be used with Ember?** PadFont only uses `/data/adb/padfont/` and does not collide with Ember (`/data/adb/oppopilot/`). If another font-changing app is installed, restore stock in that app first, then apply with PadFont.
- **Does it change Breeno or the default assistant?** No. PadFont only changes the system font (that is PadCTS's job).
- **Font file limits** — single `.ttf`/`.otf` up to 48 MB; `.ttc` collections are not supported.
- **If a signature mismatch appears during an update**, restore stock and soft reboot first; deleting the app loses its data, so allow KernelSU again after reinstalling.

</details>

<details>
<summary><b>Permissions and security</b></summary>

- Only **two** permissions are requested — `INTERNET` (in-app update check and download from official GitHub releases), `REQUEST_INSTALL_PACKAGES` (open the update install screen). No storage, contacts or location permissions.
- Root is used only to run `su -c` commands with 0 hooks. It writes only `/data/adb/padfont/` and `/data/adb/post-fs-data.d/padfont.sh`, and works under SELinux Enforcing.
- Original system files are never modified — only temporarily overlaid — so a full power-off always returns to the stock font (no brick risk).
- Updates pass only an APK whose SHA-256 matches to the install screen, and preparation buttons open only official pages in the browser.

</details>

<details>
<summary><b>Docs · License</b></summary>

- [Detailed install guide (GUIDE-v1.0.md)](../GUIDE-v1.0.md) · [Third-party notices (THIRD_PARTY_NOTICES.md)](../THIRD_PARTY_NOTICES.md)
- License: **GPL-3.0-only** ([LICENSE](../LICENSE))
- Real-device check: font apply + soft reboot verified on OPD2515 (ColorOS 17). The in-app update flow and global ROM are not yet verified.

</details>

## Changelog

The full changelog is on **[GitHub Releases](https://github.com/WaraGe/PadFont/releases)**. Per-version notes are in `docs/releases/`.

## License

**GPL-3.0-only** · [LICENSE](../LICENSE) · third-party notices [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

Android, OPPO, OPPO Pad Mini and ColorOS are trademarks of their respective owners; this project is not affiliated with them.
