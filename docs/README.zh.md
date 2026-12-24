# PadFont

[한국어](../README.md) | [English](README.en.md) | **中文** | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadFont 图标" style="border-radius:24px;">

在 OPPO Pad Mini（OPD2515 · ColorOS 17）上，仅通过**临时 root（`su`）即可更换系统字体**的轻量 Android 应用。

- **完全不需要 Xposed、Vector、Zygisk 或 Ember 钩子** — 彻底排除了导致 Ember（`wolfdate25/ember`）中 `system_server`（`oplus.fg`）`DeadObjectException` 软重启崩溃的那类钩子代码。
- **零权限** — 连 `INTERNET` 权限都不申请。root 只用于执行 `su -c` 命令。
- **不修改 `/system` 分区** — 只用临时 `mount --bind` 覆盖字体文件和修补后的字体 XML。**完全重启后总会自动恢复原厂字体**，没有变砖（bootloop）风险。
- **应用内详细说明（`GUIDE`）** — 8 个准备项快捷按钮（用浏览器打开官方页面）、6 步入门教程、PowerShell·CMD 复制按钮、`-Lang` 示例和 FAQ，全部支持 6 种语言。
- **Windows 一键安装脚本（`tools/setup-windows.ps1`）** — 缺少 ADB 时自动下载，自动下载并安装 KernelSU v3.3.1 · Shizuku · Shark-en · PadFont，必要时在平板上打开 Google Play，最后显示 `PASS / FAIL / SKIP / UNKNOWN` 检查表。输出支持 6 种语言（`ko`/`en`/`zh`/`ja`/`ru`/`th`）。
- **5 种自定义启动器图标** — 琥珀（默认）、钴蓝、鼠尾草绿、钛银、酒红。
- **支持 6 种界面语言** — 한국어 · English · 中文 · 日本語 · Русский · ไทย（自动跟随设备语言，其他语言回退为 English，也可手动选择）。

版本：**v0.2.9**（实机验证前的预发布版 · 将 Shark-en 固定为 DCInside 原帖确认版本 v2.6.1 · 新增 ColorOS 安全警告/滑动验证提示）

---

## 5 分钟概览

| 步骤 | 要做的事 | 在哪里 |
|---|---|---|
| 1 | （可选）在 PowerShell 或 CMD 中运行**一行命令**，自动安装 KernelSU v3.3.1 · Shizuku · Shark-en · PadFont | 电脑 |
| 2 | 启动 Shizuku（无线调试 / 电脑 ADB）→ Shark-en `Root manager: KernelSU` → **[One-click root]** → 在 KernelSU `[超级用户]` 中允许 PadFont | 平板（需亲自点按） |
| 3 | 在 PadFont 中选择字体 → 选择应用范围 → **[应用字体]** → **[软重启]** | 平板 |

> ⚠️ **请勿使用普通重启（关机再开机）。** 它会清除临时 root，字体也会恢复为原厂。
> 应用字体时务必只使用 **[软重启]**（顶部图标或执行卡片中的按钮）。
> 重新临时 root 后点按 **[重新应用已保存字体]** 即可恢复已保存的字体。

---

## ① PadFont 与 Ember 对比

| 项目 | PadFont | Ember（`wolfdate25/ember`） |
|---|---|---|
| 钩子模块 | **无**（不需要 Zygisk Next · Vector） | 需要 Zygisk Next · Vector（依据 DCInside 原帖） |
| root 用途 | 仅执行 `su` 命令 | Vector 守护进程 · 启动器钩子 |
| Android 权限 | **0 个**（连 `INTERNET` 都没有） | — |
| 系统分区 | 不修改（临时 `mount --bind`） | — |
| 完全重启后 | 临时 root 与字体失效 → 自动恢复原厂字体（已装应用和设置保留） | — |
| 重新应用 | 再按 Shark-en → KernelSU → PadFont 操作 | — |
| 应用内说明 | `GUIDE` 卡片（准备按钮 · 6 步 · FAQ） | — |

PadFont 不需要 Zygisk Next、Vector 或 Ember 钩子，只用 `su`（KernelSU）更换系统字体，更轻量，也没有钩子相关的崩溃。但完全重启后临时 root 和字体会失效，按 Shark-en → KernelSU → PadFont 的顺序重新应用即可（已安装的应用和设置都会保留）。

### PadFont 绝不做的事（安全边界）

- **绝不停用 Breeno、绝不更改默认数字助手、绝不修改 `safecenter_system_optimization`。** 那是 [`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest) 的工作。
- 除系统字体外不改动其他设置（启用/停用包、`settings put`、无障碍等）。

---

## ② 所需文件（仅官方链接）

| 项目 | 用途 | 下载 |
|---|---|---|
| **Shizuku** | 连接 Shark-en（无线调试 / 电脑 ADB） | [Play 商店](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) · [GitHub 最新](https://github.com/RikkaApps/Shizuku/releases/latest) |
| **KernelSU v3.3.1**（固定） | `su` 权限管理。**请勿升级到 v3.3.2 以上** | [v3.3.1 发布页](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| **Shark-en v2.6.1（固定）** | 临时 root（`One-click root`）— **固定 v2.6.1**（v2.6.10 会在平板安装步骤卡住） | [GitHub v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| **PadFont**（本应用） | 更换系统字体 | [GitHub 最新发布](https://github.com/WaraGe/PadFont/releases/latest) |
| **PadCTS**（可选 · 配套应用） | 圈选搜索 · Gemini | [GitHub 最新](https://github.com/WaraGe/PadCTS/releases/latest) |
| **Google Platform Tools（ADB）** | Windows 上安装时需要（脚本会自动下载） | [官方 zip](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) |
| 参考：DCInside 原文指南 | OPD2515 ColorOS 17.0.1.201 CN 临时 root 原帖 | [dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) |

> **不需要 Zygisk Next · Vector · Ember。** 只要准备好临时 root（`Shark-en` + `KernelSU`）即可。

---

## ③ Windows 一键自动安装

### Windows PowerShell（推荐）

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex
```

### 命令提示符（CMD）

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex"
```

打开 PowerShell（或 CMD），粘贴上面一行后按 Enter。脚本会：

1. **确认版本** — KernelSU **v3.3.1**（固定）、Shizuku（最新）、Shark-en **v2.6.1**（固定标签）、PadFont（最新 · 含预发布），加 `-InstallPadCTS` 时还会安装 PadCTS。
2. **准备 ADB** — 没有 `adb` 时，自动下载 **Google 官方 Platform Tools** zip 并解压到 `%LOCALAPPDATA%\PadTools\platform-tools`。
3. **等待设备并安装** — 通过 `adb devices` 等待已授权的 USB 调试设备（`unauthorized` 时提示在平板上允许弹窗），并用 `adb install -r` 安装。
4. **自动打开 Google Play** — Shizuku 安装失败且平板上有 Google Play（`com.android.vending`）时，用 `am start -a android.intent.action.VIEW -d market://details?id=moe.shizuku.privileged.api -p com.android.vending` 在平板上直接打开 Shizuku 的 Play 页面（加 `-UsePlayStore` 则一开始就用此方式）。
5. **最终检查表** — 确认已安装的包，并用 `PASS / FAIL / SKIP / UNKNOWN` 表显示（adb · 设备连接 · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont · PadCTS）以及 `PASS n / FAIL n / SKIP n / UNKNOWN n` 汇总。
6. **后续步骤** — 需要在平板上亲自点按的 3 个步骤。

### 输出语言（`-Lang`）

脚本的所有提示、警告、错误、检查表项目和状态均以 **6 种语言（ko · en · zh · ja · ru · th）** 输出。省略 `-Lang` 时自动检测电脑界面语言（`Get-UICulture`），6 种之外的语言回退为 English。

```powershell
# 强制中文（其他：-Lang ko | en | ja | ru | th，默认：-Lang auto）
iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -Lang zh"
```

### 选项

选项写法：`iex "& { $(irm <脚本地址>) } -选项"`。
例如：`iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -DryRun -Lang zh"`

| 选项 | 说明 |
|---|---|
| `-Lang auto\|ko\|en\|zh\|ja\|ru\|th` | 输出语言（默认 `auto` = 电脑界面语言，否则 `en`） |
| `-InstallPadCTS` | 同时安装配套应用 PadCTS |
| `-SkipKernelSU` / `-SkipShizuku` / `-SkipShark` | 跳过该应用的安装（检查表中显示 `SKIP`） |
| `-IncludeShark` | 明确包含 Shark-en（默认已包含） |
| `-UsePlayStore` | 不安装 Shizuku APK，改为在平板上直接打开 Google Play 页面 |
| `-DryRun` | 只预览将要安装的版本/文件，不下载也不安装 |

### 仍需在平板上亲自操作（脚本无法自动完成）

出于 Android 安全限制，以下操作必须在平板上亲自点按；脚本只自动完成应用安装。

1. USB 调试允许弹窗 → **允许**
2. 启动 **Shizuku**（无线调试或电脑 ADB）直到显示 `authorized`
3. **Shark-en** 中 `Root manager: KernelSU` → **[One-click root]** → 日志出现 `DONE`（失败时不要连点，重启后只再试一次）
4. 在 KernelSU **[超级用户]** 中允许 PadFont → 在 PadFont 中应用字体 → **[软重启]**

### 签名冲突时

出现 `INSTALL_FAILED_UPDATE_INCOMPATIBLE` 说明已安装了签名不同（或版本更高）的同一应用。卸载一次后重新运行：

```powershell
adb uninstall me.weishu.kernelsu         # KernelSU
adb uninstall moe.shizuku.privileged.api # Shizuku
adb uninstall dev.warage.padfont         # PadFont
adb uninstall dev.warage.padcts          # PadCTS（已安装时）
```

---

## ④ 手动安装 · 分步指南（初学者）

同样内容也以 6 种语言放在应用内 **`GUIDE`** 卡片中。

1. **打开开发者选项 · USB（或无线）调试** — 设置 → 关于设备 → 连续点按 `版本号` 7 次 → 开发者选项 → 开启 **USB 调试**。用数据线连接电脑，或在同一 Wi-Fi 下开启无线调试。（使用电脑一键安装时需要）
2. **安装 Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1** — 从上面的准备表下载，或使用电脑一键安装。平板屏幕出现 ColorOS 安全警告（未知来源等）或滑动验证时，请在屏幕上直接通过。KernelSU 请务必使用 **v3.3.1**，Shark-en 固定使用 **v2.6.1**。
3. **启动 Shizuku + Shark-en [One-click root]** — 用无线调试（或电脑 ADB）启动 Shizuku 使其变为 `authorized`。在 Shark-en 中确认 Shizuku 已授权（`authorized`），把 `Root manager` 选为 **KernelSU** 并点按 **[One-click root]** → 日志出现 `DONE` 即成功。失败时不要在同一次开机中反复点击，重启后只再试一次。
4. **在 KernelSU 中允许 PadFont** — KernelSU 管理器 → **[超级用户]** 标签 → 允许 PadFont。回到 PadFont 后点按顶部 **[重新检查]**，确认显示 `临时 root(su) 已连接`。
5. **在 PadFont 中选择并应用字体** — 在 `FONT` 卡片中选择 `.ttf`/`.otf` → 选择应用范围（`韩文 + 英文` / `仅韩文` / `仅英文`）→ **[应用字体]**。
6. **软重启** — 点按 **[软重启]**，10~20 秒后应用到整个系统。**禁止普通重启！**

> 参考原文：[오패미 임시 루팅 + 서클 투 서치 — dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504)（OPD2515 · ColorOS 17.0.1.201 CN。原帖以 Ember/CTS 为准，包含 Zygisk Next · Vector · Ember 安装，但 **PadFont 不需要它们**。）

---

## ⑤ 注意事项 · 常见问题

- **Q. 可以把 KernelSU 更新到最新版本吗？** — 不行。v3.3.2 以上会与内核 LKM 版本不一致，导致软重启失效。请保持 **v3.3.1**。
- **Q. 不小心完全重启了。** — Shark-en 临时 root → 在 KernelSU 中允许 PadFont → **[重新应用已保存字体]** → **[软重启]**。已安装的应用和设置都会保留。
- **Q. 字体显示异常或没有生效。** — **[恢复原厂字体]** → **[软重启]** 即可还原。用不含韩文的字体应用韩文范围会显示 `□□□`，所以应用会提前警告并锁定按钮。
- **Q. Shark-en [One-click root] 失败。** — 不要在同一次开机中反复点击，重启后只再试一次，并重新确认 Shizuku 已 `authorized`。
- **Q. 为什么 Google Play、Chrome、Gmail 里的文字没有变化？** — 这些应用使用自带的下载字体（`FontsProvider`），不经过系统字体（正常现象）。
- **Q. 已经安装了 Ember 也可以吗？** — 可以。PadFont 只使用 `/data/adb/padfont/`，不会与 Ember（`/data/adb/oppopilot/`）混在一起。不过没必要同时应用两者。
- **Q. PadFont 会顺便更改 Breeno、默认助手或 safecenter 设置吗？** — **不会。** PadFont 只更换系统字体，绝不停用 Breeno、不更改默认助手、不修改 `safecenter_system_optimization`（那是 PadCTS 的工作）。
- **Q. 点按按钮后应用内不会下载文件吗？** — 是的。PadFont 权限为 **0 个**（没有 `INTERNET`），按钮只会用浏览器打开官方页面；无法打开浏览器时会把链接复制到剪贴板。

---

## ⑥ PadCTS（配套应用）

[`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest) 在同样的临时 root（`su`）上负责 **圈选搜索（CTS）· Gemini 调用**。PadFont 只管字体，PadCTS 只管助手调用。

- 一起安装：`iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -InstallPadCTS"`
- PadCTS 处理 Google 应用、默认助手、停用 Breeno 等，存储目录与 PadFont 完全分开。

---

## ⑦ 零权限 · 安全说明

- **Android 权限 0 个** — 清单中没有任何 `<uses-permission>`，连 `INTERNET` 都没有。应用不会自己下载文件，指南按钮只通过 `Intent.ACTION_VIEW` 打开浏览器。
- **无钩子** — 没有 Xposed · Zygisk Next · Vector · 启动器钩子代码。
- **不修改 `/system`** — 只用临时 `mount --bind`；完全重启后总是恢复原厂。
- **写入范围** — 只使用 `/data/adb/padfont/` 和（可选的）`/data/adb/post-fs-data.d/padfont.sh`。
- **电脑脚本** — 只写入 `%TEMP%` 和 `%LOCALAPPDATA%\PadTools`，只连接官方 https 主机（`api.github.com` · `github.com` · `raw.githubusercontent.com` · `dl.google.com` · `play.google.com`）。绝不触碰 Breeno、助手、`safecenter_system_optimization` 或 `settings put`。

---

## 注意事项

- **请勿普通重启** — 完全重启会清除临时 root 并恢复原厂字体。出错时一次完全重启总能恢复。
- **自带字体的应用** — Google Play、Chrome、Gmail 等使用 `FontsProvider`，其内部文字可能不变。
- **字体限制** — 单个 `.ttf` / `.otf`，最大 48MB；不支持 `.ttc`。
- **SELinux** — 在 Enforcing 下也可用（挂载前 `chcon` 为 `system_file`）；Permissive/Disabled 会显示警告。
- **不与 Ember 冲突** — PadFont 只使用 `/data/adb/padfont/` 与 `/data/adb/post-fs-data.d/padfont.sh`。
- **许可证** — GPL-3.0-only，参考 [`wolfdate25/ember`](https://github.com/wolfdate25/ember)。详见 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。

## 尚未在实机上验证

- **OPD2515 · ColorOS 17 实机**：应用字体、软重启、OTF（CFF）渲染尚未验证（v1.0.0 暂缓的原因）。
- **Windows PowerShell 5.1 / 7 实际运行 `tools/setup-windows.ps1`**：构建环境中没有 `pwsh`，只做了词法/语法和静态检查；ADB 下载、安装、检查表、Google Play 打开等实际运行尚未验证。
- **应用内指南按钮**：`Intent.ACTION_VIEW` 打开浏览器和剪贴板复制尚未在实机上验证。
- **6 种语言在实机上的显示**：泰语/俄语/中文/日文的文字宽度、换行、字体覆盖尚未验证。
- **模拟器 UI 冒烟测试**：本地无法运行（没有 `/dev/kvm`），只运行了脚本语法、离线辅助检查和 JVM 单元测试。

本文档的其他语言：[한국어](../README.md) · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md) · [ไทย](README.th.md).
