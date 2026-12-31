<div align="center">

# PadFont

[한국어](../README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<p align="center">
  <img src="icon.png" width="108" alt="PadFont 图标" style="border-radius:24px;">
</p>

在 OPPO Pad Mini 上预览 TTF 或 OTF 字体，单独更换韩文、拉丁文字或同时更换两者。需要临时 root 权限，完全重启后恢复默认字体。

> **v2.0.0** — **最终稳定重大版本（仅限中国版 OPD2515） · 全面缺陷审计（`font.sh` 末行无换行丢失 · 拒绝符号链接源 · 自动创建 boot hook 目录 · 校验旧版下载记录种子 · 未验证 APK 残留 · 更新日志代理对边界） · 六种语言与文档整理** — 版本从 `1.3.24` 升至 **`2.0.0`（`versionCode 69`）**，是最后一个稳定版本。不新增功能，对字体核心（`font.sh` · `FontInspector` · `FontRepository`）、更新/下载/安装、10 条记录、筛选芯片、[撤销]、存储清理、UI 规则与六种语言做了全面审计并修复 6 个实际问题。**以中国版 OPD2515 为准，未在国际版（OPD2516 等）上验证。** 详细变更：[CHANGELOG.md](CHANGELOG.md) · [v2.0.0 发行说明](releases/v2.0.0.md)
> **v1.3.24** — **[记录摘要] 数量行压缩（`summaryCountsLine` · `update_summary_counts`） · 被阻止的待装 APK 更新弹窗 [删除文件] 快捷按钮（连接确认窗口 · `pendingBlockReasonText` · `pendingMetaFor`） · 安装状态缓存生命周期（`lastUpdateTime` 失效 · `installedStamp` · `installedStateStale` · `noteInstalledState` · `refreshInstalledState`） · 诊断报告新增待装 APK 信息、兼容性提示与存储空间清理一行（15 参数 `diagnostics`） · 审计修正** — [记录摘要]的检查与下载数量行去掉按原因列举，改为 `成功 3 · 失败 2` / `成功 1 · 取消 1 · 失败 2`（`数量 · …`）；被阻止的待装 APK 会在更新弹窗中显示 [删除文件] 快捷按钮，打开与卡片相同的确认窗口。安装状态缓存（安装签名、指纹、versionCode 及待装 APK 缓存）在 resume 时通过一次戳记（`versionCode|lastUpdateTime`）比较在包变更后自行清空，诊断报告追加 `待装 APK 信息 · versionCode … · minSdk …`、安装前提示与 `存储空间清理 · …` 行。审计修正了卡片 [安装更新] 重新下载已验证待装 APK、用其他文件元数据解释阻止原因以及 installCompatibility 每次都查询 PackageManager 的问题。详细变更：[CHANGELOG.md](CHANGELOG.md) · [v1.3.24 发布说明](docs/releases/v1.3.24.md)
> **v1.3.23** — **存储空间清理提示（`UpdateStorage` · 十进制 KB/MB · 一键清理 · NOFOLLOW/目录安全） · 待装 APK 元数据安装前提示、成功详情元数据行，以及被阻止时的禁用 [无法安装] 按钮与 [删除文件] 提示（`pendingCompatNotice` · `pendingMetaLine` · `pendingMetaInfoLine` · `InstallCheck.pendingBlock`） · 摘要快捷按钮优先最新失败并交替分配（`SummaryShortcut` · `summaryFilterShortcuts`） + `summaryCategoryLine` 隐藏 0 条分类 · 审计修正** — 卡片以十进制 `KB`/`MB` 显示已下载更新文件与 `cache/updates` 中旧 `.idsig`/`.part` 残留的大小，并用 [清理旧文件] 一键清理。待装 APK 的 `minSdk` 高于本机或 `versionCode` 与已安装版本相同时，卡片、弹窗和阻止对话框会提前提示；被阻止时保留禁用的 [无法安装] 按钮并提示 [删除文件]，成功详情附上 `待装 APK 信息 · versionCode … · minSdk …` 一行。摘要快捷按钮在仅剩 1 格时给更新近的失败一方，2 格以上按检查 → 下载交替分配；摘要分类行隐藏 0 条分类。审计修正了阻止对话框使用错误待装文件元数据、`beginInstall` 空白阻止状态行以及残留清理陷阱。详细变更：[CHANGELOG.md](CHANGELOG.md) · [v1.3.23 发布说明](docs/releases/v1.3.23.md)
> **v1.3.22** — **TLS 专用失败分类标签与计数（`FILTER_TLS` · `TLS`） · 检查下一步提示优先使用所选失败分类（`categoryNextAction` · `update_next_other`） · 再次点按分类标签回到「全部」（`toggleSelection`） · [撤销]确认框在界面重建后保留（`undoDialogKind` · `canUndo` · `dialogDismissHook`） · 审计修正** — 检查记录失败分类增至 6 个键、下载记录增至 10 个键，TLS（安全连接）失败与「其他失败」分开计入标签、计数和快捷按钮（`检查 · TLS 1` / `下载 · TLS 1`）。选中失败分类筛选时，卡片和更新弹窗的下一步提示优先使用该分类的句子，其余「其他失败」也有专用的 `update_next_other`。再次点按已选分类标签会回到「全部」，[撤销]确认框在界面重建后仍会显示，任何关闭方式都会经 `dialogDismissHook` 清除记忆。审计修正了 `categoryCountsLine` 对未知结果代码窗口的处理、`filterShortcutLabel` 对非分类筛选的输出、摘要快捷按钮未展开 5 条折叠，以及下载撤销的空记录判断。详细变更：[CHANGELOG.md](CHANGELOG.md) · [v1.3.22 发布说明](docs/releases/v1.3.22.md)
> **v1.3.21** — **检查/下载筛选偏好整理（`migrateStoredFilter` · `cleanUpdateFilterPrefs`） · 检查记录 10 条中 6 条以上默认折叠为最新 5 条 + [查看全部]（`COLLAPSED_VISIBLE_RECORDS` 5 · `update_history_open`） · 下载失败行并记 `HTTP 503 (HTTP 5xx)` · TLS 统一为「安全连接失败」 · [记录摘要] 失败分类快捷按钮（最多 2 个，整列 ≤6 个按钮，`visibleFailureClasses` · `filterShortcutLabel`） · 审计修复** — 启动时 `cleanUpdateFilterPrefs` 一次性迁移前后带空格的筛选值并清除损坏、非字符串或未知值。检查记录 6 条以上折叠为最新 5 条，可用 [查看全部]/[收起] 展开；HTTP 5xx 显示 `HTTP 503 (HTTP 5xx)`，TLS 统一为「安全连接失败」；[记录摘要] 增加跳转到卡片筛选的快捷按钮，并修复 200 字详情分类截断、`isNewestFailure` 的 SHA 比较和下载筛选长度上限。完整变更：[CHANGELOG.md](CHANGELOG.md) · [v1.3.21 发布说明](docs/releases/v1.3.21.md)
> **v1.3.20** — **检查记录失败分类筛选标签（`HTTP 403` · `HTTP 5xx` · `超时` · `离线` · `其他失败`，`failureCategory` · `visibleCategoryFilters` · `effectiveFilter`） · 清空记录后一次性 [撤销] · HTTP 5xx / TLS 专用下一步与重试（`update_next_5xx` · `update_dl_next_5xx` · `update_dl_next_tls`） · 下载记录 10 条默认折叠为 5 条 + [查看全部]（`update_dl_history_open`） · 下载详情、安装阻止与更新弹窗统一使用 `GlassDialogBox` · `CappedScrollView` + `dialogBoxCapPx` 最低预算 · 400 字符分类审计修复** — 检查记录筛选新增五个失败分类标签，所有失败都恰好归入一类（`effectiveFilter` 只把已消失的分类退回“全部”，不显示 0 条孤立标签）；[分享诊断] 头部增加 `检查失败分类：…` 行，[记录摘要] 增加筛选状态与失败分类行。清空后立即出现的 [撤销] 只能恢复一次原记录，HTTP 5xx 与 TLS 失败获得专用下一步，10 条下载记录默认显示最新 5 条并可 [查看全部]，下载详情、安装阻止与更新弹窗共用 85% 高度预算与 `dialogBoxCapPx` 滚动下限。详情：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.20 发布说明](releases/v1.3.20.md)
> **v1.3.19** — **安装前兼容性检查共享一次归档读取（`InstallArchive` · `InstallArchiveCache`） · 记录上限 10 条（`MAX_RECORDS` 10 · 16,384 字符 · drop-oldest 丢弃最旧） · 检查记录筛选跨重启保留（`update_history_filter` · `cleanCheckFilterPref`） · [分享诊断] 头部增加失败分类计数与成功率趋势行（`下载失败分类：… · 成功率趋势 …`） · 空记录恢复筛选不再绘制 0 条孤立标签 · [记录摘要] 内容滚动上限（`GlassDialogBox` · `CappedScrollView`，屏幕高度 85%）审计修复** — `installCompatibility` 不再第二次调用 `getPackageArchiveInfo`，而是共享 `readPendingArchive` 的单次结果与 `InstallArchiveCache`。检查与下载记录保留最新 10 条（JSON 16,384 字符，超出时从最旧开始丢弃），旧的 3/5 条记录仍可读取。检查筛选改用与相邻应用相同的 `update_history_filter` 键，并在启动时一次性迁移 `update_check_history_filter`；[清空记录] 会重置为全部，[分享诊断] 遵循同一规则。分享头部新增下载失败分类计数与成功率趋势一行，0 条分类标签不再显示，[记录摘要] 内容在屏幕高度 85% 的预算内滚动，确保 5 个按钮不被挤出。详情：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.19 发布说明](releases/v1.3.19.md)

> **v1.3.18** — **HTTP 5xx/其他失败筛选标签（`HTTP 5xx` · `其他失败`） · [记录摘要] 成功率趋势行（`成功率趋势 · 之前 2 次 50% → 最新 1 次 100%（上升）`）与 [清空检查记录] / [清空下载记录] 快捷按钮 · 最近 4 秒窗口剩余时间（`EtaWindow`，反映停顿） · 待安装 APK 单次读取归档 + 元数据缓存（`PendingMetaCache`）审计修复** — 下载筛选标签扩展为 9 个，`failureClassOf` 现在把每个失败都归入唯一类别，并新增 HTTP 5xx 与其他失败。[记录摘要] 增加了检查·下载成功率趋势行，并且只为有记录的一侧显示清空快捷按钮（先弹数量确认框）；剩余时间按最近 4 秒平均速度计算，停顿时会增大。待安装 APK 的签名指纹、匹配状态与清单元数据共享一次 `getPackageArchiveInfo` 结果，并按路径·大小·修改时间缓存。详情：[CHANGELOG.md](CHANGELOG.md) · [v1.3.18 发布说明](releases/v1.3.18.md)
> **v1.3.17** — **按下载失败原因分类的筛选标签与数量徽章（`HTTP 403` · `超时` · `校验和不匹配` · `校验文件损坏` · `存储空间不足`） · 仅最新失败显示 [重新下载] · 记录界面状态备份（`update_records_open` · `update_download_history_filter`） · 成功详情签名密钥行（`待安装 APK 签名密钥 · 408e290b…fd239d · 一致`） · 签名指纹/状态缓存审计修复** — 全部/成功/失败 3 个标签扩展为按失败原因分类：`visibleFilters` 只显示有记录的类别，已从最近 3 条消失的类别筛选由 `effectiveFilter` 回到全部；统计与数量按所选筛选重新计算，空筛选提示 `没有HTTP 403记录`。[重新下载] 只出现在最新的失败记录上，界面状态备份 JSON 新增记录展开状态与下载筛选（38 键）。成功详情在待安装文件摘要后附加签名密钥指纹与一致状态，并按路径·大小·修改时间缓存。详情：[CHANGELOG.md](CHANGELOG.md) · [v1.3.17 发布说明](releases/v1.3.17.md)
> **v1.3.16** — **按平均速度估算剩余时间（`剩余约 3 秒`）· `.sha256` 校验文件自身损坏原因细分（`校验文件损坏`）· 下载次数一行 + 全部/成功/失败筛选标签 · 记录 3 条以上折叠（`[展开记录]`/`[收起记录]`）· `[删除文件]` 确认窗口 · 统一 `[记录摘要]` · NOFOLLOW/SHA 缓存审计修正** — 已知 Content-Length 的下载超过 1 秒会在进度行附加按平均速度估算的剩余时间（不足 1 秒、完成、chunked、超过 1 小时省略）；发布的校验文件自身损坏（len65 · name · two · empty · format）会以「校验文件损坏 · 原因：…」单独记录。下载记录新增 `成功 1 · 取消 1 · 失败 1 · …` 次数行与 `全部 N · 成功 N · 失败 N` 筛选标签，检查与下载记录都达到 3 条以上时折叠为 `检查 N 条(成功率 P%) · 下载 N 条(成功率 P%)` 一行。`[删除文件]` 先弹出显示文件名 · 十进制大小 · SHA-256 前 12 位的确认窗口，统一 `[记录摘要]` 提供 `[复制]`·`[分享]`。等待 APK 的读取全部使用 NOFOLLOW 并缓存 SHA-256。详情：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.16 发布说明](releases/v1.3.16.md)
> **v1.3.15** — **等待安装 APK 详情 + [删除文件] · 区分 API 摘要不匹配 / 校验和不匹配 · chunked 下载显示十进制大小 · 整数字面量审计修正** — 当已验证的等待安装 APK 仍在磁盘上时，成功记录也可以点按打开下载成功详情（已下载的更新文件 · 名称 · 大小 · SHA-256 前缀）；等待卡片与详情对话框中的 [删除文件] 会删除等待文件（符号链接只删除链接本身，目录保留）。API 摘要与已发布的 .sha256 文件不一致时显示 API 摘要不匹配（API 摘要 … · 校验文件 …），下载文件哈希不符时显示校验和不匹配（SHA 期望 … · 实际 …）。没有 Content-Length 的 chunked 下载不再显示 0%，而是显示已接收的十进制大小（KB/MB，开始时 0 B）。DownloadHistory.wholeElapsed 拒绝指数表示（1e3），空时间不再生成记录行。详情：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.15 发布说明](releases/v1.3.15.md)
> **v1.3.14** — **一行下载统计（`最近 3 次中成功 1 次（33%）· 平均 189 ms`）· 失败详情 [复制] + 长按失败行复制 · 长原因 ScrollView · SHA 前缀摘要 · 取消/历史锁审计修正** — 在下载记录标题下方显示最近 3 次下载的成功率与平均耗时 ms，并写入诊断报告。每个失败详情对话框新增 [复制] 按钮，失败行支持长按复制（含 TalkBack 提示），较长原因在限高 ScrollView 内滚动。校验失败时显示 `SHA 期望 01234567… · 实际 fedcba98…` 前缀摘要，并以 UPDATE_CANCEL_LOCK / UPDATE_DOWNLOAD_HISTORY_LOCK 消除取消、完成与清空历史之间的竞态。详情：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.14 发行说明](releases/v1.3.14.md)
> **v1.3.13** — **下载失败详情对话框 · [重新下载] · 耗时 ms · TalkBack 进度实时播报 · 审计修正** — 点按失败的下载记录行（48 dp）会打开详情对话框，显示经令牌屏蔽的完整原因（最多 200 字）、用单调时钟测得的耗时 ms、时间与下一步操作；可重试的失败会提供 [重新下载] 快捷按钮。TalkBack 仅在 10% / 1 MB 分档变化时播报进度行（重试、校验、取消会立即播报），重试时进度条重置为 0% 并保留“第 1/2 次重试”提示。详情：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.13 发布说明](releases/v1.3.13.md)
> **v1.3.12** — **折叠面板帮助 `?` → 圆形线框 `ⓘ` 图标 · 点击整个标题行（含箭头）展开/收起 · 横向进度条 · 最近 3 条下载记录 + [清空记录] · 审计修复** — 将纯文字 `?` 换成圆形线框 `ⓘ` 图标（展开时为 `×` 加选中圆底），整个 48 dp 标题行（标题、空白与 `>`/`▾` 箭头）均可点击展开或收起（仅 ⓘ 按钮切换帮助）。下载更新 APK 时，进度行下方新增纯色横向进度条（0–100%；未知总大小时为流动条，取消/完成/失败时隐藏），最近 3 条下载结果（成功/取消/失败 · 时间 · 文件 · 原因）显示在卡片与诊断报告中，并可用 [清空记录] 清除。审计修复：迟到的取消不再打开安装界面（`CANCEL_TOO_LATE`）、结果已在传递中的取消被忽略、取消后重试文字不再覆盖取消提示、旧版 `Bearer ******` 掩码规范化为 `Bearer ***`。详情：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.12 发布说明](releases/v1.3.12.md)
> **v1.3.11** — **下载进度（%）显示（`正在下载 45% · 273 KB / 606 KB`）· 按筛选统计一行（`成功率 67% · 平均 412 ms`）· 诊断报告扩展（上次下载结果 · 筛选统计 · 折叠状态）· 审计修复** — 下载更新 APK 时，进度行按 `Content-Length` 显示百分比与已下载/总大小的十进制值（`KB`/`MB`，无总长度时只显示已下载字节），重试时以 `第 1/2 次重试 · 正在下载 …` 继续（64 KB 与整数百分比节流；取消后优先显示 `正在取消下载…`）。卡片、弹窗与诊断报告新增所选筛选的成功率与平均耗时（ms），诊断报告加入上次下载结果、筛选统计与折叠状态。弹窗记录在 3 条以上时折叠为最新 1 条并可展开。审计修复：工作线程启动前的 [取消下载] 不再丢失，重试/校验回调送达重建后的界面而非旧界面，取消后的重渲染或迟到的进度回调不再恢复百分比，清空记录同时重置折叠状态。详情：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.11 发布说明](releases/v1.3.11.md)
> **v1.3.10** — **界面（折叠面板）状态备份/恢复 JSON · 下载 3 分钟总预算 · 失败原因令牌遮蔽（幂等）· `超时（16 秒预算）` 标签 · [分享诊断] 标题与开头模板 · 审计修复** — 设置页底部的卡片可将 17 个折叠面板的展开/帮助状态以及弹窗中检查记录的折叠与筛选选择复制为 JSON，并粘贴恢复（恢复时丢弃未知键）。下载在重试、正文读取与重定向跳转之间共享 3 分钟预算；失败原因在保存和显示前会遮蔽 GitHub 令牌、`Authorization` 头、URL 凭据和敏感查询参数。超时原因显示为 `超时（16 秒预算）`，[分享诊断] 使用标题 `PadFont v1.3.10 诊断` 与 `已选筛选：… · 检查摘要：…` 开头。另修复了空记录渲染会清除已恢复筛选、以及少于 4 个字符的头凭据未被遮蔽的问题。详情：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.10 发布说明](releases/v1.3.10.md)
> **v1.3.9** — **更新检查记录扩展至 5 条 · 带计数的筛选标签（全部 5 · 成功 3 · 失败 2）· 最近成功率一行 · 检查耗时（ms）· 下载重试进度提示（“重试 1/2”）与 [取消下载] · 弹窗中可折叠的“查看检查记录详情”及 [分享诊断] · [清空记录]** — 检查记录由 3 条增加到 5 条，每行同时显示本次检查耗时（毫秒）。更新卡片新增带计数的全部/成功/失败筛选标签和最近 5 条成功率一行；下载因暂时性错误重试时状态行显示“重试 1/2”，[取消下载] 会中断工作线程立即停止下载（不残留 `.part`）。更新弹窗在可折叠的“查看检查记录详情”下方加入与卡片一致的 [分享诊断] 与 [清空记录]（确认对话框）。审计修复：HTTP 状态码按单词边界识别、检查预算的时钟减法溢出防护、未捕获 `Error` 时清理 `.part`、重定向路径始终断开连接。详情：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.9 发布说明](releases/v1.3.9.md)

> 若旧版提示签名不匹配，请先恢复默认字体并软重启，再卸载应用。卸载会清除数据，重新安装后请再次授予 KernelSU 权限。

## 所需文件（仅官方链接）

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

## 手动安装 · 分步指南（初学者）

同样内容也以 6 种语言放在应用内 **指南（`GUIDE`）** 标签页中。

<div align="left">

1. **打开开发者选项 · USB（或无线）调试** — 设置 → 关于设备 → 连续点按 `版本号` 7 次 → 开发者选项 → 开启 **USB 调试**。用数据线连接电脑，或在同一 Wi-Fi 下开启无线调试。（使用电脑一键安装时需要）
2. **安装 Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1** — 从上面的准备表下载，或使用电脑一键安装。平板屏幕出现 ColorOS 安全警告（未知来源等）或滑动验证时，请在屏幕上直接通过。KernelSU 请务必使用 **v3.3.1**，Shark-en 固定使用 **v2.6.1**。
3. **启动 Shizuku + Shark-en [One-click root]** — 用无线调试（或电脑 ADB）启动 Shizuku 使其变为 `authorized`。在 Shark-en 中确认 Shizuku 已授权（`authorized`），把 `Root manager` 选为 **KernelSU** 并点按 **[One-click root]** → 日志出现 `DONE` 即成功。失败时不要在同一次开机中反复点击，重启后只再试一次。
4. **在 KernelSU 中允许 PadFont** — KernelSU 管理器 → **[超级用户]** 标签 → 允许 PadFont。回到 PadFont 后点按顶部 **[重新检查]**，确认显示 `临时 root(su) 已连接`。
5. **在 PadFont 中选择并应用字体** — 在 `FONT` 卡片中选择 `.ttf`/`.otf` → 选择应用范围（`韩文 + 英文` / `仅韩文` / `仅英文`）→ **[应用字体]**。
6. **软重启** — 点按 **[软重启]**，10~20 秒后应用到整个系统。**禁止普通重启！**

</div>

> 参考原文：[OPPO Pad Mini · Circle to Search — dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504)（OPD2515 · ColorOS 17.0.1.201 CN。原帖以 Ember/CTS 为准，包含 Zygisk Next · Vector · Ember 安装，但 **PadFont 不需要它们**。）

## 注意事项 · 常见问题

<div align="left">

- **Q. 可以把 KernelSU 更新到最新版本吗？** — 不行。v3.3.2 以上会与内核 LKM 版本不一致，导致软重启失效。请保持 **v3.3.1**。
- **Q. 不小心完全重启了。** — Shark-en 临时 root → 在 KernelSU 中允许 PadFont → **[重新应用已保存字体]** → **[软重启]**。已安装的应用和设置都会保留。
- **Q. 字体显示异常或没有生效。** — **[恢复原厂字体]** → **[软重启]** 即可还原。用不含韩文的字体应用韩文范围会显示 `□□□`，所以应用会提前警告并锁定按钮。
- **Q. Shark-en [One-click root] 失败。** — 不要在同一次开机中反复点击，重启后只再试一次，并重新确认 Shizuku 已 `authorized`。
- **Q. 为什么 Google Play、Chrome、Gmail 里的文字没有变化？** — 这些应用使用自带的下载字体（`FontsProvider`），不经过系统字体（正常现象）。
- **Q. 已经安装了 Ember 也可以吗？** — 可以。PadFont 只使用 `/data/adb/padfont/`，不会与 Ember（`/data/adb/oppopilot/`）混在一起。不过没必要同时应用两者。
- **Q. PadFont 会顺便更改 Breeno、默认助手或 safecenter 设置吗？** — **不会。** PadFont 只更换系统字体，绝不停用 Breeno、不更改默认助手、不修改 `safecenter_system_optimization`（那是 PadCTS 的工作）。
- **Q. 点按准备项按钮后应用内不会下载文件吗？** — 准备项按钮只会用浏览器打开官方页面（无法打开浏览器时复制链接）。`INTERNET` 仅用于**设置标签页的应用内更新**（检查 GitHub 正式版本 + 下载 APK），下载的 APK 只有在 **SHA-256** 校验一致时才会交给安装界面。

</div>

<details>
<summary>设置 · Windows</summary>

### Windows PowerShell（推荐）

<div align="left">

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex
```

</div>

### 命令提示符（CMD）

<div align="left">

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex"
```

</div>

打开 PowerShell（或 CMD），粘贴上面一行后按 Enter。脚本会：

<div align="left">

1. **确认版本** — KernelSU **v3.3.1**（固定）、Shizuku（最新）、Shark-en **v2.6.1**（固定标签）、PadFont（最新 · 含预发布），加 `-InstallPadCTS` 时还会安装 PadCTS。
2. **准备 ADB** — 没有 `adb` 时，自动下载 **Google 官方 Platform Tools** zip 并解压到 `%LOCALAPPDATA%\PadTools\platform-tools`。
3. **等待设备并安装** — 通过 `adb devices` 等待已授权的 USB 调试设备（`unauthorized` 时提示在平板上允许弹窗），并用 `adb install -r` 安装。
4. **自动打开 Google Play** — Shizuku 安装失败且平板上有 Google Play（`com.android.vending`）时，用 `am start -a android.intent.action.VIEW -d market://details?id=moe.shizuku.privileged.api -p com.android.vending` 在平板上直接打开 Shizuku 的 Play 页面（加 `-UsePlayStore` 则一开始就用此方式）。
5. **最终检查表** — 确认已安装的包，并用 `PASS / FAIL / SKIP / UNKNOWN` 表显示（adb · 设备连接 · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont · PadCTS）以及 `PASS n / FAIL n / SKIP n / UNKNOWN n` 汇总。
6. **后续步骤** — 需要在平板上亲自点按的 3 个步骤。

</div>

### 输出语言（`-Lang`）

脚本的所有提示、警告、错误、检查表项目和状态均以 **6 种语言（ko · en · zh · ja · ru · th）** 输出。省略 `-Lang` 时自动检测电脑界面语言（`Get-UICulture`），6 种之外的语言回退为 English。

<div align="left">

```powershell
# 强制中文（其他：-Lang ko | en | ja | ru | th，默认：-Lang auto）
iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -Lang zh"
```

</div>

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

<div align="left">

1. USB 调试允许弹窗 → **允许**
2. 启动 **Shizuku**（无线调试或电脑 ADB）直到显示 `authorized`
3. **Shark-en** 中 `Root manager: KernelSU` → **[One-click root]** → 日志出现 `DONE`（失败时不要连点，重启后只再试一次）
4. 在 KernelSU **[超级用户]** 中允许 PadFont → 在 PadFont 中应用字体 → **[软重启]**

</div>

### 签名冲突时

出现 `INSTALL_FAILED_UPDATE_INCOMPATIBLE` 说明已安装了签名不同（或版本更高）的同一应用。卸载一次后重新运行：

<div align="left">

```powershell
adb uninstall me.weishu.kernelsu         # KernelSU
adb uninstall moe.shizuku.privileged.api # Shizuku
adb uninstall dev.warage.padfont         # PadFont
adb uninstall dev.warage.padcts          # PadCTS（已安装时）
```

</div>

</details>

## 注意事项

<div align="left">

- **请勿普通重启** — 完全重启会清除临时 root 并恢复原厂字体。出错时一次完全重启总能恢复。
- **自带字体的应用** — Google Play、Chrome、Gmail 等使用 `FontsProvider`，其内部文字可能不变。
- **字体限制** — 单个 `.ttf` / `.otf`，最大 48MB；不支持 `.ttc`。
- **SELinux** — 在 Enforcing 下也可用（挂载前 `chcon` 为 `system_file`）；Permissive/Disabled 会显示警告。
- **不与 Ember 冲突** — PadFont 只使用 `/data/adb/padfont/` 与 `/data/adb/post-fs-data.d/padfont.sh`。
- **许可证** — GPL-3.0-only，参考 [`wolfdate25/ember`](https://github.com/wolfdate25/ember)。详见 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。

</div>

## 已在实机验证

<div align="left">

- **OPD2515 · ColorOS 17 实机**：字体应用 + 软重启已确认成功（含 v0.2.10 EBUSY 修复）——这是正式发布 v1.0.0 的依据。
- **仍未验证**：实机上的应用内更新流程（下载、SHA-256 校验、“安装未知应用”提示、安装界面）、`tools/setup-windows.ps1` 在 Windows PowerShell 5.1 / 7 的实际运行（构建环境没有 `pwsh`）、指南按钮打开浏览器/复制到剪贴板、6 种语言在实机上的文字宽度与换行、模拟器 UI 冒烟任务（本地没有 `/dev/kvm`）。
- **变更历史**：完整历史见 [CHANGELOG.md](../CHANGELOG.md)，v1.0.0 发布说明见 [docs/releases/v1.0.0.md](releases/v1.0.0.md)。

</div>

<details>
<summary>更多链接</summary>

[CHANGELOG.md](CHANGELOG.md)

</details>

</div>
