<div align="center">

# PadFont

[한국어](../README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadFont 图标">

**用 TTF·OTF 文件更换 OPPO Pad Mini（OPD2515 · ColorOS 17）系统字体的应用**

[**⬇ 下载最新版本（PadFont-2.0.1.apk）**](https://github.com/WaraGe/PadFont/releases/latest) · [更新记录（Releases）](https://github.com/WaraGe/PadFont/releases)

当前版本 **2.0.1**（versionCode 70） · 包名 `dev.warage.padfont` · [详细安装指南](../GUIDE-v1.0.md)

</div>

---

## 主要功能

- **更换字体** — 选择平板中保存的 `.ttf`/`.otf`，用示例文字预览后应用为系统字体。适用范围可选 **韩文 + 英文 / 仅韩文 / 仅英文**；缺少韩文字形的字体会先警告并锁住应用按钮。
- **只需临时 root（`su`）** — 不需要 Xposed·Zygisk·Vector·Ember 钩子，也不会修改 `/system` 分区，只用临时 `mount --bind` 覆盖字体文件和字体 XML。
- **安全恢复** — 锁屏·解锁后已应用的字体会保持，应用时使用应用内的**软重启**。完全关机再开机会解除临时应用并回到默认字体，**恢复原厂 → 软重启**可立即还原。
- **状态检查与重新应用** — 首页查看临时 root、挂载文件夹写入、已应用字体/备份、SELinux 状态；完全重启后用**重新应用已保存字体**再次应用。
- **应用内更新** — 从 GitHub Releases 检查新版本并校验 SHA-256 后安装。主题（自动/浅色/深色）、六种语言（한국어·English·中文·日本語·Русский·ไทย）、5 种应用图标。

## 支持环境

| 项目 | 内容 |
|---|---|
| 设备 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中国版）；国际版（OPD2516 等）未验证 |
| Android | Android 9.0 以上（minSdk 28） |
| 准备 | 临时 root — Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**（链接见下方折叠） |
| 权限 | 2 个（`INTERNET`、`REQUEST_INSTALL_PACKAGES`） |

## 安装与使用

1. 从 [Releases](https://github.com/WaraGe/PadFont/releases/latest) 下载 `PadFont-2.0.1.apk` 并安装。可用 `.sha256` 校验完整性。
2. 准备临时 root：启动 Shizuku → 在 Shark-en 选择 **Root manager → KernelSU** 后点 **[One-click root]**（确认 `DONE`）→ 在 KernelSU **超级用户**中允许 PadFont → 在 PadFont 首页点**再次检查**。已有临时 root 时跳过此步。
3. 在首页 **FONT** 选择 `.ttf`/`.otf` 文件，选择适用范围后点**应用字体** → **软重启**（屏幕可能熄灭 10~20 秒）。
4. 重新亮屏后在系统设置中确认字体。完全重启后用**重新应用已保存字体 → 软重启**；回到默认字体用**恢复原厂 → 软重启**。

<details>
<summary><b>准备与首次安装（分步）</b></summary>

| 准备 | 作用 | 链接 |
|---|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | 通过无线调试或 PC 的 ADB 启动，准备 Shark-en 连接 | |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 在重启前启用临时 root（**固定 v2.6.1** — 2.6.10 在平板安装阶段会卡住） | |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | 向 PadFont 授予超级用户权限（**固定 v3.3.1** — v3.3.2 以上可能与内核模块不匹配） | |

1. 打开**开发者选项 → USB（或无线）调试**（设置 → 平板信息 → 连点版本号 7 次 → 开发者选项）。
2. 安装 Shizuku、KernelSU v3.3.1、Shark-en v2.6.1。出现 ColorOS 安全警告或滑动验证时在平板屏幕上通过。**不需要 Zygisk Next · Vector · Ember。**
3. 启动 Shizuku 确认 `authorized`；在 Shark-en 将 Root manager 选为 **KernelSU** 后点 **[One-click root]**，日志出现 `DONE` 即成功。失败时不要在同一次开机中反复点，重启后再试一次。
4. 在 KernelSU → **超级用户**中允许 PadFont，并在 PadFont 首页**再次检查**确认‘临时 root (su)’已连接。与 PadCTS 一起使用时需**分别**允许。

**国际版 Shizuku 提示** — Shizuku 以 'Permission limited' 失败或 ADB 授权被拒绝时，请开启开发者选项 →“关闭权限监控”。ColorOS 16.0.7+ 国际版可能改名为 'Disable system optimization' 且被隐藏：将系统语言改为 English，在设置搜索中找到并点按 'Turn on anyway' 开启，再把语言改回来。

想从 PC 一次安装多个应用，请参考 [GUIDE-v1.0.md](../GUIDE-v1.0.md) 中的 Windows（含 Linux）安装命令和分步说明。

</details>

<details>
<summary><b>常见问题 · 注意事项</b></summary>

- **可以把 KernelSU 升级到最新版吗？** 不行。v3.3.2 以上可能与内核 LKM 不匹配并破坏软重启，请保持 **v3.3.1**。
- **不小心完全重启了。** 用 Shark-en 再次临时 root → 在 KernelSU 允许 PadFont → **重新应用已保存字体 → 软重启**。已安装的应用和设置不会丢失。
- **文字显示成方框（□□□）或字体不对。** **恢复原厂 → 软重启**即可还原。不含韩文的字体会在应用前警告并锁住按钮。
- **Shark-en [One-click root] 失败。** 不要在同一次开机中反复点，重启后再试一次，并确认 Shizuku 为 `authorized`。
- **Chrome、Gmail、Google Play 内文字为何不变？** 这些应用使用自带的字体（`FontsProvider`），系统字体更改不会作用于部分画面。
- **可以和 Ember 一起用吗？** PadFont 只使用 `/data/adb/padfont/`，与 Ember（`/data/adb/oppopilot/`）互不重叠。若装了其他字体应用，请先在那个应用恢复原厂。
- **会改 Breeno 或默认助手设置吗？** 不会。PadFont 只改系统字体（那是 PadCTS 的工作）。
- **字体文件限制** — 单个 `.ttf`/`.otf` 最大 48 MB，不支持 `.ttc` 合集。
- **更新时提示签名不一致**，请先恢复原厂并软重启。卸载会清除应用数据，重新安装后需再次在 KernelSU 中允许。

</details>

<details>
<summary><b>权限与安全</b></summary>

- 只申请 **2 个权限** — `INTERNET`（从官方 GitHub 发布检查并下载应用内更新）、`REQUEST_INSTALL_PACKAGES`（打开系统安装界面）。没有存储、联系人、位置权限。
- root 仅用于执行 `su -c` 命令，钩子为 0 个。只写入 `/data/adb/padfont/` 与 `/data/adb/post-fs-data.d/padfont.sh`，在 SELinux Enforcing 下也能工作。
- 不修改系统原文件，只做临时覆盖，因此完全关机再开机总会回到原厂字体（无变砖风险）。
- 更新只把 SHA-256 匹配的 APK 交给安装界面，准备按钮只在浏览器打开官方页面。

</details>

<details>
<summary><b>文档 · 许可证</b></summary>

- [详细安装指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [第三方软件声明](../THIRD_PARTY_NOTICES.md)
- 许可证：**GPL-3.0-only**（[LICENSE](../LICENSE)）
- 真机确认：在 OPD2515（ColorOS 17）上确认了字体应用 + 软重启。应用内更新流程与国际版尚未验证。

</details>

## 更新记录

完整更新记录见 **[GitHub Releases](https://github.com/WaraGe/PadFont/releases)**。
