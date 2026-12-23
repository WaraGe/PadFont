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

## Material Design icons (Apache License 2.0)

- Source: <https://fonts.google.com/icons>
- Icons used as vector drawables (`res/drawable/op_ic_*.xml`): `refresh`, `light_mode`,
  `dark_mode`, `restart_alt`, `warning`, `check_circle`, `info`, `expand_more`.

## Font filename note

`OPSans-En-Regular.ttf` and `SysFont-Regular.ttf` were noted as additional ColorOS 17 English
targets in the LiquidFont font module (`872446136-source/LiquidFont`). PadFont only bind-mounts
them when the files actually exist on the device.
