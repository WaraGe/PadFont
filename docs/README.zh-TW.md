<div align="center">

# PadFont

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadFont 圖示">

**用 TTF·OTF 檔案更換 OPPO Pad Mini（OPD2515 · ColorOS 17）系統字型的應用程式**

[**⬇ 下載最新版本（PadFont-2.0.1.apk）**](https://github.com/WaraGe/PadFont/releases/latest) · [更新紀錄（Releases）](https://github.com/WaraGe/PadFont/releases)

目前版本 **2.0.1**（versionCode 70） · 套件名稱 `dev.warage.padfont` · [詳細安裝指南](../GUIDE-v1.0.md)

</div>

---

## 主要功能

- **更換字型** — 選擇平板中儲存的 `.ttf`/`.otf`，用範例文字預覽後套用為系統字型。適用範圍可選 **韓文 + 英文 / 僅韓文 / 僅英文**；缺少韓文字形的字型會先警告並鎖住套用按鈕。
- **只需暫時 root（`su`）** — 不需要 Xposed·Zygisk·Vector·Ember 鉤子，也不會修改 `/system` 分割區，只用暫時 `mount --bind` 覆蓋字型檔案與字型 XML。
- **安全還原** — 鎖定·解鎖後已套用的字型會保留，套用時使用應用程式內的**軟重開機**。完全關機再開機會解除暫時套用並回到預設字型，**還原原廠 → 軟重開機**可立即還原。
- **狀態檢查與重新套用** — 首頁查看暫時 root、掛載資料夾寫入、已套用字型/備份、SELinux 狀態；完整重新開機後用**重新套用已儲存字型**再次套用。
- **應用程式內更新** — 從 GitHub Releases 檢查新版本並驗證 SHA-256 後安裝。主題（自動/淺色/深色）、六種語言（한국어·English·中文·日本語·Русский·ไทย）、5 種應用程式圖示。

## 支援環境

| 項目 | 內容 |
|---|---|
| 裝置 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中國版）；國際版（OPD2516 等）未驗證 |
| Android | Android 9.0 以上（minSdk 28） |
| 準備 | 暫時 root — Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**（連結見下方摺疊） |
| 權限 | 2 個（`INTERNET`、`REQUEST_INSTALL_PACKAGES`） |

## 安裝與使用

1. 從 [Releases](https://github.com/WaraGe/PadFont/releases/latest) 下載 `PadFont-2.0.1.apk` 並安裝。可用 `.sha256` 驗證完整性。
2. 準備暫時 root：啟動 Shizuku → 在 Shark-en 選擇 **Root manager → KernelSU** 後按 **[One-click root]**（確認 `DONE`）→ 在 KernelSU **超級使用者**中允許 PadFont → 在 PadFont 首頁按**再次檢查**。已有暫時 root 時略過此步。
3. 在首頁 **FONT** 選擇 `.ttf`/`.otf` 檔案，選擇適用範圍後按**套用字型** → **軟重開機**（螢幕可能熄滅 10~20 秒）。
4. 重新亮屏後在系統設定中確認字型。完整重開機後用**重新套用已儲存字型 → 軟重開機**；回到預設字型用**還原原廠 → 軟重開機**。

<details>
<summary><b>準備與首次安裝（分步）</b></summary>

| 準備 | 作用 | 連結 |
|---|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | 透過無線偵錯或 PC 的 ADB 啟動，準備 Shark-en 連線 | |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 在重新開機前啟用暫時 root（**固定 v2.6.1** — 2.6.10 在平板安裝階段會卡住） | |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | 對 PadFont 授予超級使用者權限（**固定 v3.3.1** — v3.3.2 以上可能與核心模組不符） | |

1. 開啟**開發人員選項 → USB（或無線）偵錯**（設定 → 平板資訊 → 連點版本號 7 次 → 開發人員選項）。
2. 安裝 Shizuku、KernelSU v3.3.1、Shark-en v2.6.1。出現 ColorOS 安全警告或滑動驗證時在平板畫面上通過。**不需要 Zygisk Next · Vector · Ember。**
3. 啟動 Shizuku 確認 `authorized`；在 Shark-en 將 Root manager 選為 **KernelSU** 後按 **[One-click root]**，日誌出現 `DONE` 即成功。失敗時不要在同一次開機中反覆按，重開機後再試一次。
4. 在 KernelSU → **超級使用者**中允許 PadFont，並在 PadFont 首頁**再次檢查**確認「暫時 root (su)」已連線。與 PadCTS 一起使用時需**分別**允許。

**國際版 Shizuku 提示** — Shizuku 以 'Permission limited' 失敗或 ADB 授權被拒絕時，請開啟開發人員選項 →「關閉權限監控」。ColorOS 16.0.7+ 國際版可能改名為 'Disable system optimization' 且被隱藏：將系統語言改為 English，在設定搜尋中找到並點按 'Turn on anyway' 開啟，再把語言改回來。

想從 PC 一次安裝多個應用程式，請參考 [GUIDE-v1.0.md](../GUIDE-v1.0.md) 中的 Windows（含 Linux）安裝指令與分步說明。

</details>

<details>
<summary><b>常見問題 · 注意事項</b></summary>

- **可以把 KernelSU 升級到最新版嗎？** 不行。v3.3.2 以上可能與核心 LKM 不符並破壞軟重開機，請維持 **v3.3.1**。
- **不小心完整重開機了。** 用 Shark-en 再次暫時 root → 在 KernelSU 允許 PadFont → **重新套用已儲存字型 → 軟重開機**。已安裝的應用程式與設定不會遺失。
- **文字顯示成方框（□□□）或字型不對。** **還原原廠 → 軟重開機**即可還原。不含韓文的字型會在套用前警告並鎖住按鈕。
- **Shark-en [One-click root] 失敗。** 不要在同一次開機中反覆按，重開機後再試一次，並確認 Shizuku 為 `authorized`。
- **Chrome、Gmail、Google Play 內文字為何不變？** 這些應用程式使用自帶的字型（`FontsProvider`），系統字型變更不會套用到部分畫面。
- **可以和 Ember 一起用嗎？** PadFont 只使用 `/data/adb/padfont/`，與 Ember（`/data/adb/oppopilot/`）互不重疊。若裝了其他字型應用程式，請先在該應用程式還原原廠。
- **會改 Breeno 或預設助理設定嗎？** 不會。PadFont 只改系統字型（那是 PadCTS 的工作）。
- **字型檔案限制** — 單一 `.ttf`/`.otf` 最大 48 MB，不支援 `.ttc` 合集。
- **更新時提示簽章不一致**，請先還原原廠並軟重開機。解除安裝會清除應用程式資料，重新安裝後需再次在 KernelSU 中允許。

</details>

<details>
<summary><b>權限與安全</b></summary>

- 只申請 **2 個權限** — `INTERNET`（從官方 GitHub 發佈檢查並下載應用程式內更新）、`REQUEST_INSTALL_PACKAGES`（開啟系統安裝畫面）。沒有儲存、聯絡人、位置權限。
- root 僅用於執行 `su -c` 指令，鉤子為 0 個。只寫入 `/data/adb/padfont/` 與 `/data/adb/post-fs-data.d/padfont.sh`，在 SELinux Enforcing 下也能運作。
- 不修改系統原檔，只做暫時覆蓋，因此完全關機再開機總會回到原廠字型（無變磚風險）。
- 更新只把 SHA-256 相符的 APK 交給安裝畫面，準備按鈕只在瀏覽器開啟官方頁面。

</details>

<details>
<summary><b>文件 · 授權</b></summary>

- [詳細安裝指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [第三方軟體聲明](../THIRD_PARTY_NOTICES.md)
- 授權：**GPL-3.0-only**（[LICENSE](../LICENSE)）
- 實機確認：在 OPD2515（ColorOS 17）確認了字型套用 + 軟重開機。應用程式內更新流程與國際版尚未驗證。

</details>

## 更新紀錄

完整更新紀錄見 **[GitHub Releases](https://github.com/WaraGe/PadFont/releases)**。
