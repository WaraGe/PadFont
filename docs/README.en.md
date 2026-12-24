# PadFont

[한국어](../README.md) | **English** | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

A lightweight Android app that changes the **system font** on the OPPO Pad Mini (OPD2515 · ColorOS 17) using **temporary root (`su`) only**.

- **No Xposed, Vector, Zygisk or launcher hooks** — none of the hook code that caused the `system_server` (`oplus.fg`) `DeadObjectException` soft-reboot crash in Ember (`wolfdate25/ember`).
- **Zero permissions** — it does not even request `INTERNET`. Root is used only to run `su -c` commands.
- **`/system` is never modified** — fonts and patched font XMLs are only overlaid with temporary `mount --bind`. A full reboot always brings the stock font back, so there is no bootloop risk.
- **Five custom launcher icons** — Amber (default), Cobalt, Sage, Titanium and Burgundy. Tap one in the `ICON · App icon` card and the launcher icon switches immediately via `<activity-alias>`.
- **Six UI languages** — 한국어 · English · 中文 · 日本語 · Русский · ไทย, with automatic device-language detection (any other language falls back to English) and a manual picker.

Version: **v0.2.2** (pre-release, not yet verified on a physical OPD2515)

---

## How to use (3 steps)

1. Get temporary root with **Shark-en v2.6.1** and allow PadFont's `su` request in **KernelSU v3.3.1**.
2. In PadFont, choose a font file (`.ttf` / `.otf`), pick the **apply scope** (`Korean + English` / `Korean only` / `English only`) and tap **[Apply font]**.
3. Tap **[Soft reboot]**. The font takes effect system-wide after 10–20 seconds.

> ⚠️ **Do not use a normal reboot (power off and on).** It clears temporary root and returns the font to stock.
> Only use **[Soft reboot]** (top bar icon or the button in the Actions card) to apply a font.
> After re-rooting temporarily, tap **[Reapply saved font]** to restore your saved font.

### What the screen contains

| Card | Contents |
|---|---|
| Header | `PadFont` · soft reboot icon · dark/light theme toggle · **`Check again`** |
| LANGUAGE · Language | `Auto (device language)` plus `한국어` · `English` · `中文` · `日本語` · `Русский` · `ไทย`. Tapping saves to `SharedPreferences("ui").lang` and recreates the screen immediately (locked while a root action is running) |
| STATUS · Current status | `N/M ready` or `N/M · action needed` summary badge + four tappable checklist rows: `Temporary root (su)` · `Mount · folder write` · `Applied font · backup` · `SELinux`. Tap a row to re-check just that item |
| FONT · Choose a font | Pick a `.ttf/.otf` file, see family name, format, variable/static, size, Korean/Latin chips and a **live preview drawn with the chosen font** |
| SCOPE · Apply scope | Korean + English / Korean only / English only. Incompatible combinations show a warning and lock the apply button |
| APPLY · Actions | Apply font · Restore stock · Soft reboot · Reapply saved font, progress, result and error callouts |
| ICON · App icon | Tap one of five preview thumbnails (`Amber` · `Cobalt` · `Sage` · `Titanium` · `Burgundy`) to switch the launcher icon immediately |
| GUIDE | Three Shark-en root steps, the no-normal-reboot warning and a collapsible "Good to know" section |

---

## Five launcher icons

| Id | Name | Look |
|---|---|---|
| `amber` (default) | Amber | Obsidian slate + glowing amber `A` with a fountain-pen nib |
| `cobalt` | Cobalt | Light grey tile + cobalt-blue serif `A` |
| `sage` | Sage | Sage-green gradient + white calligraphy `A` × fountain pen |
| `titanium` | Titanium | Metallic silver rounded tile + dark metal `A` |
| `burgundy` | Burgundy | Burgundy gradient + cream script `A` |

Each variant ships legacy / round / adaptive foreground / monochrome (themed icon) in `mipmap-{mdpi..xxxhdpi}`, adaptive XML in `mipmap-anydpi-v26/`, and an in-app preview thumbnail. All are WebP-encoded, so the whole five-icon set is smaller than the old single PNG set.

---

## Six languages

- **한국어 (`ko`)** · **English (`en`)** · **中文 (`zh`)** · **日本語 (`ja`)** · **Русский (`ru`)** · **ไทย (`th`)**
- **Automatic detection**: when no manual choice is stored, or the stored value is `Auto (device language)` (`system`), the app follows the device locale. `zh-CN`, `zh-TW`, `zh-Hans` and `zh-Hant` all match `zh`; **any language outside these six (fr, de, es, vi, ar, …) always falls back to English**.
- **Manual choice**: pick a language in the `LANGUAGE · Language` card. The manual value is stored in `SharedPreferences("ui").lang` and always wins over the device locale. If the device language changes while in auto mode, `onConfigurationChanged()` re-applies it without recreating the screen.
- Every UI string (checklist, callouts, summary badge, preview chips, dialogs, toasts, error messages, icon labels, accessibility descriptions) is centralized in the pure-Java table `src/dev/warage/padfont/Lang.java`; JVM tests verify 0 missing keys and 0 empty strings across all six languages.

Other languages of this document: [한국어](../README.md) · [中文](README.zh.md) · [日本語](README.ja.md) · [Русский](README.ru.md) · [ไทย](README.th.md).

---

## Notes and cautions

- **No normal reboot** — a full reboot clears temporary root and returns the stock font. One full reboot always recovers a broken state.
- **Apps with their own downloadable fonts** — Google Play, Chrome, Gmail etc. use `FontsProvider`, so text inside those apps may stay unchanged.
- **Font limits** — single `.ttf` / `.otf` up to 48 MB; `.ttc` collections are not supported.
- **Missing glyphs** — if a font has no Korean glyphs, the app warns you and locks the apply button (prevents `□□□`).
- **SELinux** — the app works under Enforcing (it runs `chcon` to `system_file` before mounting), but Permissive/Disabled shows a warning.
- **No conflict with Ember** — PadFont only uses `/data/adb/padfont/` and `/data/adb/post-fs-data.d/padfont.sh`.
- **License** — GPL-3.0-only, following [`wolfdate25/ember`](https://github.com/wolfdate25/ember). See [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).

## Not yet verified on a real device

- **OPD2515 · ColorOS 17 physical device**: applying a font, soft reboot and OTF (CFF) rendering are still unverified (the reason v1.0.0 is on hold).
- **All six languages on a physical device**: text width, line wrapping and font coverage for Thai/Russian/Chinese/Japanese are unverified; Chinese uses one generic `zh` translation.
- **Launcher icon switching**: alias switching, launcher cache delay and themed (monochrome) icon rendering are unverified on a real ColorOS launcher.
- **Emulator UI smoke test**: could not run locally (no `/dev/kvm`); only script syntax, offline helper checks and the JVM unit tests were run here.
