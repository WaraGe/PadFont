# Third-party notices

PadFont is licensed under **GPL-3.0-only** (see `LICENSE`). It reuses and adapts work from the
projects below.

## wolfdate25/ember (GPL-3.0-only)

- Source: <https://github.com/wolfdate25/ember>
- License: GNU General Public License v3.0 only
- What PadFont adapts:
  - `src/dev/warage/padfont/FontInspector.java` — SFNT/fvar/cmap validation and the ColorOS font
    XML patch rules (`patchFontXml`), adapted from `features/display/.../FontInspector.java`.
  - `assets/padfont/font.sh` — bind-mount manager approach (PID 1 namespace re-entry via
    `nsenter -t 1 -m`, `chcon u:object_r:system_file:s0`, `cmp -s` readback, boot hook), adapted
    from Ember's `features/display/src/main/assets/oppopilot/display/font.sh`.
  - `src/dev/warage/padfont/FontRepository.java` — staging flow (read stock XMLs from the PID 1
    mount namespace, patch, write `mounts.list`/`meta`, run `font.sh apply`), adapted from
    Ember's `SystemFontRepository.java`.
  - `src/dev/warage/padfont/Views.java`, `ThemePreference.java`, `res/values*/colors.xml`,
    `res/values*/styles.xml`, `res/drawable/op_dialog_background.xml` and the `op_ic_*` icon
    layout — PadFont's UI follows Ember's design system (semantic `op_*` palette, dark default
    with light toggle, rounded cards, status pills, callouts).
- PadFont keeps its own isolated paths (`/data/adb/padfont/` and
  `/data/adb/post-fs-data.d/padfont.sh`) and does **not** include any Xposed, Vector, Zygisk or
  launcher hook code from Ember.

## LiquidDroid (Apache License 2.0) — crystal glass lens shader, via GuardWire

- Source: <https://github.com/NiladriHazra/LiquidDroid>
- License: Apache License 2.0
- What PadFont adapts (v2.0.2, GPL-3.0-only port from GuardWire v0.0.2, itself Apache-2.0):
  - `src/dev/warage/padfont/AgslLens.java` — LiquidDroid's `launcher/Optics.kt` `LENS_SOURCE` and
    `library/glass/src/lens.wgsl` AGSL lens shader (rounded-box distance field, circular sag lip,
    directional light ray `(−0.49, −0.87)`, `pow(|n·l|, 4)` specular, focus/rim falloff, mist and
    glow), fed a uniform monochrome glass base colour instead of a wallpaper bitmap.
  - `src/dev/warage/padfont/CrystalGlass.java` · `CrystalGlassDrawable.java` — the crystal lens
    renderer (API 33+ RuntimeShader with a guarded API 28–32 Canvas crystal fallback and a
    plain solid last resort), ported from GuardWire (`app/src/com/adguard/vpn/wireguard/`).
  - `src/dev/warage/padfont/Spring.java` · `TabBarMath.java` · `LiquidGlassTabBar.java` — the
    critically damped 140 ms snap / calm press-lift spring (LiquidDroid `BoundedSpring` response
    convention) and the crystal floating tab bar built on it.
- No Rust or Compose binary from LiquidDroid is embedded; PadFont's port is pure Android Java.
- The packaged summary is in `NOTICE` at the repository root.

## Material Design icons (Apache License 2.0)

- Source: <https://fonts.google.com/icons>
- Icons used as vector drawables (`res/drawable/op_ic_*.xml`): `refresh`, `light_mode`,
  `dark_mode`, `restart_alt`, `warning`, `check_circle`, `info`, `expand_more`.

## Font filename note

`OPSans-En-Regular.ttf` and `SysFont-Regular.ttf` were noted as additional ColorOS 17 English
targets in the LiquidFont font module (`872446136-source/LiquidFont`). PadFont only bind-mounts
them when the files actually exist on the device.
