# PadFont

[한국어](../README.md) | [English](README.en.md) | **中文** | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadFont 图标" style="border-radius:24px;">

在 OPPO Pad Mini（OPD2515 · ColorOS 17）上，仅通过**临时 root（`su`）即可更换系统字体**的轻量 Android 应用。

- **完全不需要 Xposed、Vector、Zygisk 或 Ember 钩子** — 彻底排除了导致 Ember（`wolfdate25/ember`）中 `system_server`（`oplus.fg`）`DeadObjectException` 软重启崩溃的那类钩子代码。
- **仅 2 个权限，全部用于应用内更新** — 只有 `INTERNET` 和 `REQUEST_INSTALL_PACKAGES`，仅用于在应用内检查、下载并安装 GitHub 正式版本。root 只用于执行 `su -c` 命令。钩子为 0。
- **Liquid Glass 3 标签 UI** — 底部悬浮 Liquid Glass 胶囊导航栏：**主页（应用）· 设置 · 指南**。半透明着色、sheen 高光、1dp 镜面渐变边框、柔和外阴影与 200ms 滑动选择指示器（API 33+ RuntimeShader 光泽 + 安全回退），全部使用纯 Android API 实现。
- **应用内更新** — 设置标签页检查 GitHub 最新正式版本（启动时每天自动一次 + 手动检查）；Liquid Glass 弹窗中点击 `[更新]` 后下载 APK、校验 **SHA-256**，再打开系统安装界面。
- **不修改 `/system` 分区** — 只用临时 `mount --bind` 覆盖字体文件和修补后的字体 XML。**完全重启后总会自动恢复原厂字体**，没有变砖（bootloop）风险。
- **应用内详细说明（`GUIDE`）** — 8 个准备项快捷按钮（用浏览器打开官方页面）、6 步入门教程、PowerShell·CMD 复制按钮、`-Lang` 示例和 FAQ，全部支持 6 种语言。
- **Windows 一键安装脚本（`tools/setup-windows.ps1`）** — 缺少 ADB 时自动下载，自动下载并安装 KernelSU v3.3.1 · Shizuku · Shark-en · PadFont，必要时在平板上打开 Google Play，最后显示 `PASS / FAIL / SKIP / UNKNOWN` 检查表。输出支持 6 种语言（`ko`/`en`/`zh`/`ja`/`ru`/`th`）。
- **5 种自定义启动器图标** — 琥珀（默认）、钴蓝、鼠尾草绿、钛银、酒红。
- **支持 6 种界面语言** — 한국어 · English · 中文 · 日本語 · Русский · ไทย（自动跟随设备语言，其他语言回退为 English，也可手动选择）。

- **窄窗口六语言布局 · 直接启动安装界面（v1.1.6）** — 在多窗口/分屏（360–480 dp）下，5 列图标标签（泰语 "ไทเทเนียม" ≈ 96 dp、日语 "バーガンディ" ≈ 72 dp）、右侧就绪状态标签（俄语 "Нужно применить снова" ≈ 186 dp）、字体信息标签行和指南链接按钮会被裁切或挤压。低于 560 dp 时图标卡片改为 3 列（3+2，带空占位），低于 600 dp 时状态标签移到名称下方（名称最多 2 行），标签行用 `Views.chipFlow` 换行，指南链接在窄窗口用 `Views.actions` 纵向排列。`launchInstaller()` 不再以 `Intent.resolveActivity()`（Android 11+ 包可见性过滤）为门槛，重新确认文件后直接 startActivity，只报告真正的 `ActivityNotFoundException`。
- **修复自动主题切换时打断字体操作的问题 (v1.2.4)** — 在“自动”主题下，设备切换浅色/深色会让 `onConfigurationChanged` 无条件调用 `recreate()`。若此时正在应用字体、恢复原厂、重新应用、软重启（`busy`）或重新检查准备项（`checkingItem`），拥有运行中 su 脚本的界面会被销毁：新界面以 `busy=false`、按钮可用的状态启动，第二次应用可能与第一次同时写入相同的 `stage/` 文件和 `mounts.list.new`，而已完成操作的通知 / 软重启提示会发往已销毁的界面而丢失。现在这种切换只会记为 `pendingThemeRecreate`，待操作结束后由第一次 `render()` 执行一次重建（不会在即将销毁的界面上弹出软重启对话框；重建后的界面显示已保存的通知和顶栏重启按钮）。空闲时的自动主题切换以及更新检查/下载中的重建（支持接续）保持不变。
- **滑块滚动与误触修复 (v1.2.3)** — 透明度滑块原先在 ACTION_DOWN 时立即抢占触摸（`requestDisallowInterceptTouchEvent(true)`）并跳到触点位置，导致从整行滑块上开始的竖向滑动无法滚动设置页，轻轻碰到也会改动并保存透明度。现在与平台 SeekBar 一致（`GlassSliderGesture`）：只有横向移动超过触摸阈值才开始拖动（此时才抢占并应用第一个值），竖向滑动交给 ScrollView，未拖动的抬手按点击位置定位，ACTION_CANCEL 结束拖动。
- **恢复纯净简约的白色/深色背景（v1.2.2）** — v1.2.1 的彩色氛围渐变和光球（浅色模式下发黄/发绿）在真机上显得俗气，因此页面背景恢复为纯净的极简单色：浅色模式 `#F5F6F8` 米白，深色模式 `#0E1014` 深中性黑，完全去掉渐变和彩色光球（`op_background` 同步改为相同颜色，窗口、状态栏和导航栏无缝衔接）。v1.2.1 的改进全部保留：底部栏 100% 透明玻璃且模糊随滑块消失、底部栏/卡片两个独立透明度滑块、更新弹窗/对话框固定不透明、自定义圆形滑块以及浅色模式对比度增强。签名密钥仍是原来的密钥 `408e290b…fd239d`。
- **100% 真正清透的玻璃 · 底部栏/卡片透明度分离 · 浅色模式对比度修复（v1.2.1）** — 设置中的透明度滑块拆分为两个独立滑块：**底部栏**（悬浮胶囊栏、选择指示器和底部模糊）与**卡片**（仅卡片表面）；更新弹窗和对话框完全不受两个滑块影响，始终保持清晰不透明。调节其中一个不会影响另一个（默认底部栏 35%、卡片 20%；旧 v1.2 数值只迁移到底部栏）。100% 时着色、sheen、bounce、光泽和底部模糊全部消失，后方背景、卡片和文字清晰透出，阴影只画在玻璃外侧（`clipOutPath`）。新增浅色/深色环境渐变与光斑、带右上角实时 `XX%` 的圆形滑块，并加强浅色模式对比度（`op_text_muted`、`op_track`）。签名密钥仍为原始密钥 `408e290b…fd239d`。
- **启动时更新弹窗开关 · Liquid Glass 0–100% 滑块（v1.2）** — 每次打开应用都会静默检查新版本，有新版本时立即弹窗通知；可在设置 → 更新卡片中用“启动时更新弹窗”开关关闭（关闭后只保留手动检查和每日自动检查）。403 限流、离线等自动检查失败会静默忽略。原来的三档透明度按钮改为 0–100% 滑块，拖动时立即生效并保存（0% 最浓且不透明，100% 完全透明；旧预设 clear/medium/dense 自动换算为 41% / 23% / 9%）。玻璃质感升级为顶部 sheen + 底部 bounce、1dp 以下渐变内边框和五层阴影。签名密钥仍为原始密钥 `408e290b…fd239d`。
- **静默每日自动检查不再在重建后的界面显示 busy 状态（v1.1.9）** — v1.1.8 的 `startCheck()` 在判断 `manual` 之前就先设置 `updateChecking=true` 并重绘设置卡片，因此 24 小时每日自动检查（`manual=false`）运行期间若因主题/语言切换等重建界面，新的设置界面会显示“正在检查更新…”并禁用 [立即检查更新] / [更新安装] 按钮直到检查结束。现在 busy 状态只作用于手动检查和检查后安装（`AppUpdater.checkShowsBusy`），静默检查只共享单飞槽位、不触碰 UI 状态（与 PadCTS `checkQuiet` 一致）。`lastUpdateCheckMs` 只在存活的界面收到结果后才记录，因此未被接管的静默检查会在下次启动（已过 24 小时）时照常再次运行。签名密钥仍为原始密钥 `408e290b…fd239d`。
- **更新检查中重建界面时接力结果（v1.1.8）** — 应用内更新检查原先运行在界面实例的 `updateWorker` 并把结果投递给该界面，因此手动检查或检查后安装期间界面重建（主题/语言切换、自动主题下系统深色模式切换）会关闭工作线程并丢失 busy 行、更新对话框与“已是最新”/错误提示。现在检查运行在进程级 `UPDATE_CHECK`（`SingleFlight`）与 `UPDATE_CHECK_WORKER`，`onCreate` 的 `adoptUpdateCheck()` 保留 busy 状态并接管回调，新界面照常收到对话框/安装/错误。静默每日自动检查不接管（与 PadCTS `checkQuiet` 一致）。签名密钥仍为原始密钥 `408e290b…fd239d`。
- **下载中重建界面时接力完成结果 · 窄窗口三列按钮整理（v1.1.7）** — 应用内更新下载原先运行在界面实例的工作线程上，`onDestroy()` 会将其关闭且结果只投递给已销毁的界面，因此下载中重建（自动主题下系统深色模式切换等）会丢失已验证的 APK。现在下载运行在进程级工作线程上，`SingleFlight` 让重建后的界面接管完成回调（在主线线程投递前仍可接管），验证成功的 APK 会继续打开安装界面。窄窗口（360–480 dp）中，三列 Liquid Glass 透明度按钮（俄语 "✓ Прозрачный" ≈ 108 dp，文字预算约 53–93 dp）和安装阻止对话框按钮改为全宽竖排，不再折成两行。
- **清理旧版更新 APK · 部分文件安全 · provider 查询（v1.1.5）** — PadFont 以前不会清理 `cache/updates`，每次应用内更新都会永久留下上一个约 0.5 MB 的 APK。新 APK 通过 SHA-256 校验后（以及更新安装完成后）会删除旧的 `PadFont-*.apk` 和残留 `*.part`，保留正在安装的已验证 APK。`downloadToFile()` 现在在任何失败（包括 RuntimeException/Error，不仅是 IOException）时都删除 `.part`，并直接 rename 覆盖已有 APK 而不是先删除它。`UpdateFileProvider.query()` 用清理过的 MatrixCursor 返回 `_display_name`/`_size` 而不是 null，并过滤 null/空白列名；`_data` 等未知列以 null 值返回。
- **应用准备阶段保留启动钩子 · 下载状态整理（v1.1.4）** — 存在已保存的字体配置时，`FontRepository.apply()` 第 1 步（prep）改用 `FONT_KEEP_HOOK=1` 卸载，因此即使 prep 之后进程退出，`/data/adb/post-fs-data.d/padfont.sh` 也能保留（此前一旦开始应用，普通 restore 就会删除钩子）。应用内更新下载期间因主题/语言/图标切换或系统深色模式导致界面重建时，通过保存的 `update_active` 标记清除残留的“下载中…”提示，且下载期间 `working()` 会阻止这些切换。
- **签名密钥轮换 lineage（v1.1.3）** — 安装前检查现在接受签名历史（`getSigningCertificateHistory()`）中包含已安装应用签名者的轮换 APK（`InstallCheck.signersCoverInstalled`，子集判断）。此前只有签名集合完全相同才通过，导致正常的密钥轮换更新被误判为“签名密钥不同”。无关密钥（重新签名过的 v1.0）仍会拦截。
- **保留 EBUSY 提交窗口的启动钩子（v1.1.2）** — 提交顺序 `font.sh restore` → `mv` → `font.sh apply` 中 `restore` 会连带删除 `/data/adb/post-fs-data.d/padfont.sh` 启动钩子，若期间进程退出或最后的 `apply` 失败，冷重启后将不会自动重新应用已保存的字体。提交卸载现在以 `FONT_KEEP_HOOK=1` 运行，保守钩子（普通“恢复原厂”仍会删除）。版本 **v1.1.2**（versionCode 26，原签名密钥 `408e290b…fd239d`）。
版本：**v1.2.4** (auto-theme flip deferred while a font action runs · slider scroll & stray-touch fix · v1.2.2 （正式发布 · 恢复纯净简约的白色/深色背景 · **v1.2.1** · 100% 通透玻璃 · 底部栏/卡片透明度分离 · 浅色模式对比度修复 · **v1.2** · 启动时更新弹窗开关 · Liquid Glass 0–100% 滑块 · 高级玻璃质感 · v1.1.9 · 正式发布 · 包含 v1.1 之后的改进 · **已在 OPD2515 · ColorOS 17 实机验证：字体应用 + 软重启成功** · Liquid Glass UI · 应用内更新（403 回退 · 签名检查 · 密钥轮换 lineage · 原子保存）· 应用内外图标联动 · 自动主题 · 每个应用窗口保留启动钩子 · 权限 2 个 · 完整历史见 [CHANGELOG.md](CHANGELOG.md)）

> **签名密钥与应用内更新（v1.1.1）** · 与 v0.1.0–v1.1 相同的原始签名密钥（`408e290b…fd239d`）。`v1.0.0`/`v0.2.x`/`v1.1` 用户可直接覆盖升级。如果安装了使用不同密钥的 v1.0（2026-12-25 01:05 KST），请先恢复原厂字体 → 软重启，卸载该应用后再安装新 APK。从 v1.1.1 起应用内更新会在打开安装界面之前检查签名密钥并说明这一不匹配（重装后需在 KernelSU 重新授权）。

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
| Android 权限 | **2 个**（`INTERNET` · `REQUEST_INSTALL_PACKAGES`，仅用于应用内更新） | — |
| 系统分区 | 不修改（临时 `mount --bind`） | — |
| 完全重启后 | 临时 root 与字体失效 → 自动恢复原厂字体（已装应用和设置保留） | — |
| 重新应用 | 再按 Shark-en → KernelSU → PadFont 操作 | — |
| 应用内说明 | **指南标签页**（实机验证标记 · 准备按钮 · 6 步 · FAQ） | — |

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

同样内容也以 6 种语言放在应用内 **指南（`GUIDE`）** 标签页中。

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
- **Q. 点按准备项按钮后应用内不会下载文件吗？** — 准备项按钮只会用浏览器打开官方页面（无法打开浏览器时复制链接）。`INTERNET` 仅用于**设置标签页的应用内更新**（检查 GitHub 正式版本 + 下载 APK），下载的 APK 只有在 **SHA-256** 校验一致时才会交给安装界面。

---

## ⑥ PadCTS（配套应用）

[`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest) 在同样的临时 root（`su`）上负责 **圈选搜索（CTS）· Gemini 调用**。PadFont 只管字体，PadCTS 只管助手调用。

- 一起安装：`iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -InstallPadCTS"`
- PadCTS 处理 Google 应用、默认助手、停用 Breeno 等，存储目录与 PadFont 完全分开。

---

## ⑦ 权限 2 个 · 安全说明

- **Android 权限正好 2 个** — 只有 `INTERNET` 和 `REQUEST_INSTALL_PACKAGES`，且都**仅用于应用内更新**：`INTERNET` 只用于访问 `api.github.com` 上 `WaraGe/PadFont` 的最新正式版本，并从 `github.com` 下载发布资产（`PadFont-*.apk` · `.sha256`）；`REQUEST_INSTALL_PACKAGES` 只在用户点按 `[更新]` 后打开系统安装界面。没有存储、通讯录、通知等其他权限。
- **SHA-256 校验** — 下载的 APK 会与发布 `.sha256` 资产（或 GitHub API `digest`）比对，只有一致时才会进入安装界面；不一致会删除文件并提示错误。
- **无钩子** — 没有 Xposed · Zygisk Next · Vector · 启动器钩子代码。
- **不修改 `/system`** — 只用临时 `mount --bind`；完全重启后总是恢复原厂。
- **写入范围** — 只使用 `/data/adb/padfont/` 和（可选的）`/data/adb/post-fs-data.d/padfont.sh`。应用内更新只写 `cache/updates/*.apk`，并通过无额外依赖、不导出的纯 Java `ContentProvider`（`UpdateFileProvider`）配合临时读取授权，仅向安装界面提供该文件。
- **无后台服务 · 无通知** — 更新检查仅在应用打开时每天最多静默尝试一次，离线时静默跳过。
- **电脑脚本** — 只写入 `%TEMP%` 和 `%LOCALAPPDATA%\PadTools`，只连接官方 https 主机（`api.github.com` · `github.com` · `raw.githubusercontent.com` · `dl.google.com` · `play.google.com`）。绝不触碰 Breeno、助手、`safecenter_system_optimization` 或 `settings put`。

---


## 注意事项

- **请勿普通重启** — 完全重启会清除临时 root 并恢复原厂字体。出错时一次完全重启总能恢复。
- **自带字体的应用** — Google Play、Chrome、Gmail 等使用 `FontsProvider`，其内部文字可能不变。
- **字体限制** — 单个 `.ttf` / `.otf`，最大 48MB；不支持 `.ttc`。
- **SELinux** — 在 Enforcing 下也可用（挂载前 `chcon` 为 `system_file`）；Permissive/Disabled 会显示警告。
- **不与 Ember 冲突** — PadFont 只使用 `/data/adb/padfont/` 与 `/data/adb/post-fs-data.d/padfont.sh`。
- **许可证** — GPL-3.0-only，参考 [`wolfdate25/ember`](https://github.com/wolfdate25/ember)。详见 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。

## 已在实机验证

- **OPD2515 · ColorOS 17 实机**：字体应用 + 软重启已确认成功（含 v0.2.10 EBUSY 修复）——这是正式发布 v1.0.0 的依据。
- **仍未验证**：实机上的应用内更新流程（下载、SHA-256 校验、“安装未知应用”提示、安装界面）、`tools/setup-windows.ps1` 在 Windows PowerShell 5.1 / 7 的实际运行（构建环境没有 `pwsh`）、指南按钮打开浏览器/复制到剪贴板、6 种语言在实机上的文字宽度与换行、模拟器 UI 冒烟任务（本地没有 `/dev/kvm`）。
- **变更历史**：完整历史见 [CHANGELOG.md](../CHANGELOG.md)，v1.0.0 发布说明见 [docs/releases/v1.0.0.md](releases/v1.0.0.md)。

本文档的其他语言：[한국어](../README.md) · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md) · [ไทย](README.th.md).
