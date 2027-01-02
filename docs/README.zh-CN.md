<div align="center">

# PadFont

[한국어](../README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadFont 图标">

**用 TTF/OTF 文件替换 OPPO Pad Mini（OPD2515 · ColorOS 17）系统字体的应用**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadFont?label=release&color=B45309)](https://github.com/WaraGe/PadFont/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](../LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-B45309) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ 下载最新版本（PadFont-2.0.2.apk）**](https://github.com/WaraGe/PadFont/releases/latest) · [更新记录（Releases）](https://github.com/WaraGe/PadFont/releases) · [详细安装指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md)

当前版本 **2.0.2**（versionCode 71） · 包名 `dev.warage.padfont` · [详细安装指南](../GUIDE-v1.0.md)

</div>

---

<div align="center">

### 5 种应用图标

可在应用设置中选择的启动器图标（默认**琥珀**，无需重新安装即可更换）。

<table>
  <tr>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_amber.webp" width="88" alt="琥珀图标"><br><sub><b>琥珀</b>（默认）</sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_cobalt.webp" width="88" alt="钴蓝图标"><br><sub><b>钴蓝</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_sage.webp" width="88" alt="鼠尾草绿图标"><br><sub><b>鼠尾草绿</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_titanium.webp" width="88" alt="钛银图标"><br><sub><b>钛银</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_burgundy.webp" width="88" alt="酒红图标"><br><sub><b>酒红</b></sub></td>
  </tr>
</table>

</div>

---

## 主要功能

| 功能 | 说明 |
|---|---|
| **更换字体** | 选择平板中保存的 `.ttf`/`.otf`，用示例文字预览后设为系统字体。应用范围可选**韩文 + 英文 / 仅韩文 / 仅英文**，缺少韩文的字体会警告并阻止应用。 |
| **只用临时 root（`su`）** | 不需要 Xposed、Zygisk、Vector、Ember 钩子，也不修改 `/system` 分区，只用临时 `mount --bind` 覆盖字体文件和字体 XML。 |
| **安全返回** | 锁定·解锁时保持已应用的字体，并通过应用内**软重启**生效。完全关机再开机会解除临时覆盖回到默认字体，**恢复原厂 → 软重启**可立即还原。 |
| **状态检查与重新应用** | 在首页查看临时 root、挂载文件夹写入、已应用字体/备份、SELinux 状态，完全重启后用**重新应用已保存字体**再次应用。 |
| **便捷功能** | 5 种应用图标（琥珀·钴蓝·鼠尾草绿·钛银·酒红）、主题（自动/浅色/深色）、Liquid Glass 界面、6 种语言（한국어·English·中文·日本語·Русский·ไทย）。 |
| **应用内更新** | 从 GitHub Releases 检查新版本，校验 SHA-256 后安装。还附带 PC 安装脚本（`tools/setup-windows.ps1` · `tools/setup-unix.sh`）。 |

## 支持环境

| 项目 | 内容 |
|---|---|
| 设备 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中国版）为准 · 国际版 ROM（OPD2516 等）未验证 |
| Android | Android 9.0 以上（minSdk 28） |
| 准备 | 临时 root — Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**（链接见下方折叠） |
| 权限 | 2 个（`INTERNET`, `REQUEST_INSTALL_PACKAGES`） |
| 字体文件 | 单个 `.ttf`/`.otf` 最大 48 MB · 不支持 `.ttc` 集合 |

## 安装与使用

1. 从 [Releases](https://github.com/WaraGe/PadFont/releases/latest) 下载 `PadFont-2.0.2.apk` 并安装。可用 `.sha256` 校验完整性。
2. 准备临时 root：启动 Shizuku → 在 Shark-en 选择 **Root manager → KernelSU** 后点 **[One-click root]**（确认 `DONE`）→ 在 KernelSU **超级用户**中允许 PadFont → 在 PadFont 首页点**重新检查**。已临时 root 可跳过。
3. 在首页 **FONT** 选择 `.ttf`/`.otf` 文件并选择应用范围，点**应用字体** → **软重启**（屏幕可能熄灭 10~20 秒）。
4. 重新亮起后在系统设置确认字体。完全重启后用**重新应用已保存字体 → 软重启**，要回到原厂字体则**恢复原厂 → 软重启**。

<details>
<summary><b>准备与首次安装（分步）</b></summary>

| 准备 | 作用 | 链接 |
|---|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | 通过无线调试或 PC ADB 启动，为 Shark-en 连接做准备 | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 在重启前启用临时 root（**固定 v2.6.1** — 2.6.10 在平板安装步骤卡住） | [Release](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | 授予 PadFont 超级用户权限（**固定 v3.3.1** — v3.3.2 以上可能与内核模块不匹配） | [Release](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |

1. 打开**开发者选项 → USB（或无线）调试**（设置 → 关于平板 → 版本号 7 次 → 开发者选项）。
2. 安装 Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1。出现 ColorOS 安全警告或滑动验证时在平板画面通过。**不需要 Zygisk Next · Vector · Ember。**
3. 启动 Shizuku 确认 `authorized`，在 Shark-en 将 Root manager 选为 **KernelSU** 后点 **[One-click root]**，日志出现 `DONE` 即成功。失败时不要在同一次启动中反复点击，重启后再试一次。
4. 在 KernelSU → **超级用户**中允许 PadFont，并在 PadFont 首页**重新检查**确认‘临时 root (su)’已连接。与 PadCTS 一起用时需**分别**允许。

**国际版 ROM 的 Shizuku 提示** — 如果 Shizuku 因 'Permission limited' 失败或 ADB 授权被拒绝，请打开开发者选项 → '权限监控停用'。ColorOS 16.0.7+ 国际版改名为 'Disable system optimization' 且可能被隐藏；把系统语言切到 English，在设置搜索中找到并打开（'Turn on anyway'）后再切回原语言。

PC 上批量安装多个应用，请参考 [GUIDE-v1.0.md](../GUIDE-v1.0.md) 的 Windows（含 Linux）安装命令与分步说明。

</details>

<details>
<summary><b>常见问题 · 注意事项</b></summary>

- **可以把 KernelSU 升到最新版吗？** 不可以。v3.3.2 以上与内核 LKM 不匹配，可能使软重启失效，请保持 **v3.3.1**。
- **不小心完全重启了。** 用 Shark-en 临时 root → 在 KernelSU 允许 PadFont → **重新应用已保存字体 → 软重启** 即可。已安装的应用和设置不受影响。
- **文字显示成方块（□□□）或字体异常。** **恢复原厂 → 软重启** 还原。缺少韩文的字体会在应用前警告并锁定按钮。
- **Shark-en [One-click root] 失败。** 不要在同一次启动中反复点击，重启后再试一次，并确认 Shizuku 为 `authorized`。
- **Chrome·Gmail·Google Play 里的文字为何不变？** 这些应用使用自带字体（`FontsProvider`），系统字体更改不会反映到部分画面。
- **能和 Ember 一起用吗？** PadFont 只使用 `/data/adb/padfont/`，与 Ember（`/data/adb/oppopilot/`）不冲突。如果还有其他改字体应用，请先在它的应用里恢复原厂再应用 PadFont。
- **会改动 Breeno·默认助手设置吗？** 不会。PadFont 只改系统字体（那是 PadCTS 的功能）。
- **字体文件限制** — 单个 `.ttf`/`.otf` 最大 48 MB，不支持 `.ttc` 集合。
- **更新时出现签名不一致** 请先恢复原厂并软重启；删除应用会丢失应用数据，重新安装后需再次在 KernelSU 允许。

</details>

<details>
<summary><b>权限与安全</b></summary>

- 只申请 **2 个权限** — `INTERNET`（从 GitHub 官方发布检查并下载应用内更新）、`REQUEST_INSTALL_PACKAGES`（打开更新安装页面）。没有存储、联系人、位置权限。
- root 仅用于执行 `su -c` 命令，钩子为 0。只写 `/data/adb/padfont/` 和 `/data/adb/post-fs-data.d/padfont.sh`，在 SELinux Enforcing 下也能工作。
- 不修改原系统文件，只做临时挂载，所以完全关机再开一定回到原厂字体（没有变砖风险）。
- 更新只会把 SHA-256 一致的 APK 交给安装页面，准备按钮只会用浏览器打开官方页面。

</details>

<details>
<summary><b>文档 · 许可证</b></summary>

- [详细安装指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [第三方软件（THIRD_PARTY_NOTICES.md）](../THIRD_PARTY_NOTICES.md)
- 许可证：**GPL-3.0-only**（[LICENSE](../LICENSE)）
- 真机确认：已在 OPD2515（ColorOS 17）确认字体应用 + 软重启。应用内更新流程与国际版 ROM 尚未验证。

</details>

## 更新记录

完整更新记录见 **[GitHub Releases](https://github.com/WaraGe/PadFont/releases)**。各版本说明在 `docs/releases/` 中。

## 许可证

**GPL-3.0-only** · [LICENSE](../LICENSE) · 第三方软件 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

Android、OPPO、OPPO Pad Mini、ColorOS 为各自所有者的商标，本项目与这些公司无关。
