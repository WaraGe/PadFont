<div align="center">

# PadFont

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadFont 圖示">

**用 TTF/OTF 檔案替換 OPPO Pad Mini（OPD2515 · ColorOS 17）系統字型的應用程式**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadFont?label=release&color=B45309)](https://github.com/WaraGe/PadFont/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](../LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-B45309) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ 下載最新版本（PadFont-2.0.2.apk）**](https://github.com/WaraGe/PadFont/releases/latest) · [更新紀錄（Releases）](https://github.com/WaraGe/PadFont/releases) · [詳細安裝指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md)

目前版本 **2.0.2**（versionCode 71） · 套件名稱 `dev.warage.padfont` · [詳細安裝指南](../GUIDE-v1.0.md)

</div>

---

<div align="center">

### 5 種應用程式圖示

可在應用程式設定中選擇的啟動器圖示（預設**琥珀**，不必重新安裝即可更換）。

<table>
  <tr>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_amber.webp" width="88" alt="琥珀圖示"><br><sub><b>琥珀</b>（預設）</sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_cobalt.webp" width="88" alt="鈷藍圖示"><br><sub><b>鈷藍</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_sage.webp" width="88" alt="鼠尾草綠圖示"><br><sub><b>鼠尾草綠</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_titanium.webp" width="88" alt="鈦銀圖示"><br><sub><b>鈦銀</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_burgundy.webp" width="88" alt="酒紅圖示"><br><sub><b>酒紅</b></sub></td>
  </tr>
</table>

</div>

---

## 主要功能

| 功能 | 說明 |
|---|---|
| **更換字型** | 選擇平板中儲存的 `.ttf`/`.otf`，以範例文字預覽後設為系統字型。套用範圍可選**韓文 + 英文 / 僅韓文 / 僅英文**，缺少韓文的字型會警告並阻止套用。 |
| **只用暫時 root（`su`）** | 不需要 Xposed、Zygisk、Vector、Ember 鉤子，也不修改 `/system` 分割區，只用暫時 `mount --bind` 覆蓋字型檔案與字型 XML。 |
| **安全返回** | 鎖定·解鎖時保留已套用的字型，並透過應用程式內**軟重開機**生效。完全關機再開機會解除暫時覆蓋回到預設字型，**還原原廠 → 軟重開機**可立即還原。 |
| **狀態檢查與重新套用** | 在首頁查看暫時 root、掛載資料夾寫入、已套用字型/備份、SELinux 狀態，完全重開機後用**重新套用已儲存字型**再次套用。 |
| **便利功能** | 5 種應用程式圖示（琥珀·鈷藍·鼠尾草綠·鈦銀·酒紅）、主題（自動/淺色/深色）、Liquid Glass 介面、6 種語言（한국어·English·中文·日本語·Русский·ไทย）。 |
| **應用程式內更新** | 從 GitHub Releases 檢查新版本，驗證 SHA-256 後安裝。也附 PC 安裝腳本（`tools/setup-windows.ps1` · `tools/setup-unix.sh`）。 |

## 支援環境

| 項目 | 內容 |
|---|---|
| 裝置 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中國版）為準 · 國際版 ROM（OPD2516 等）未驗證 |
| Android | Android 9.0 以上（minSdk 28） |
| 準備 | 暫時 root — Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**（連結見下方摺疊） |
| 權限 | 2 個（`INTERNET`, `REQUEST_INSTALL_PACKAGES`） |
| 字型檔案 | 單一 `.ttf`/`.otf` 最大 48 MB · 不支援 `.ttc` 集合 |

## 安裝與使用

1. 從 [Releases](https://github.com/WaraGe/PadFont/releases/latest) 下載 `PadFont-2.0.2.apk` 並安裝。可用 `.sha256` 驗證完整性。
2. 準備暫時 root：啟動 Shizuku → 在 Shark-en 選擇 **Root manager → KernelSU** 後按 **[One-click root]**（確認 `DONE`）→ 在 KernelSU **超級使用者**中允許 PadFont → 在 PadFont 首頁按**重新檢查**。已暫時 root 可跳過。
3. 在首頁 **FONT** 選擇 `.ttf`/`.otf` 檔案並選擇套用範圍，按**套用字型** → **軟重開機**（螢幕可能熄滅 10~20 秒）。
4. 重新亮起後在系統設定確認字型。完全重開機後用**重新套用已儲存字型 → 軟重開機**，要回到原廠字型則**還原原廠 → 軟重開機**。

<details>
<summary><b>準備與首次安裝（逐步）</b></summary>

| 準備 | 作用 | 連結 |
|---|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | 透過無線偵錯或 PC ADB 啟動，為 Shark-en 連線做準備 | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 在重開機前啟用暫時 root（**固定 v2.6.1** — 2.6.10 在平板安裝步驟卡住） | [Release](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | 授予 PadFont 超級使用者權限（**固定 v3.3.1** — v3.3.2 以上可能與核心模組不符） | [Release](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |

1. 開啟**開發者選項 → USB（或無線）偵錯**（設定 → 關於平板 → 版本號碼 7 次 → 開發者選項）。
2. 安裝 Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1。出現 ColorOS 安全警告或滑動驗證時在平板畫面通過。**不需要 Zygisk Next · Vector · Ember。**
3. 啟動 Shizuku 確認 `authorized`，在 Shark-en 將 Root manager 選為 **KernelSU** 後按 **[One-click root]**，日誌出現 `DONE` 即成功。失敗時不要在同一次啟動中反覆點擊，重開機後再試一次。
4. 在 KernelSU → **超級使用者**中允許 PadFont，並在 PadFont 首頁**重新檢查**確認‘暫時 root (su)’已連線。與 PadCTS 一起使用時需**分別**允許。

**國際版 ROM 的 Shizuku 提示** — 如果 Shizuku 因 'Permission limited' 失敗或 ADB 授權被拒絕，請開啟開發者選項 → '停用權限監控'。ColorOS 16.0.7+ 國際版改名為 'Disable system optimization' 且可能被隱藏；把系統語言切到 English，在設定搜尋中找到並開啟（'Turn on anyway'）後再切回原語言。

PC 上批次安裝多個應用程式，請參考 [GUIDE-v1.0.md](../GUIDE-v1.0.md) 的 Windows（含 Linux）安裝指令與逐步說明。

</details>

<details>
<summary><b>常見問題 · 注意事項</b></summary>

- **可以把 KernelSU 升到最新版嗎？** 不可以。v3.3.2 以上與核心 LKM 不符，可能使軟重開機失效，請維持 **v3.3.1**。
- **不小心完全重開機了。** 用 Shark-en 暫時 root → 在 KernelSU 允許 PadFont → **重新套用已儲存字型 → 軟重開機** 即可。已安裝的應用程式與設定不受影響。
- **文字顯示成方塊（□□□）或字型異常。** **還原原廠 → 軟重開機** 還原。缺少韓文的字型會在套用前警告並鎖定按鈕。
- **Shark-en [One-click root] 失敗。** 不要在同一次啟動中反覆點擊，重開機後再試一次，並確認 Shizuku 為 `authorized`。
- **Chrome·Gmail·Google Play 裡的文字為何不變？** 這些應用程式使用自帶字型（`FontsProvider`），系統字型變更不會反映到部分畫面。
- **能和 Ember 一起用嗎？** PadFont 只使用 `/data/adb/padfont/`，與 Ember（`/data/adb/oppopilot/`）不衝突。如果還有其他改字型應用程式，請先在它的應用程式裡還原原廠再套用 PadFont。
- **會改動 Breeno·預設助理設定嗎？** 不會。PadFont 只改系統字型（那是 PadCTS 的功能）。
- **字型檔案限制** — 單一 `.ttf`/`.otf` 最大 48 MB，不支援 `.ttc` 集合。
- **更新時出現簽章不一致** 請先還原原廠並軟重開機；刪除應用程式會遺失資料，重新安裝後需再次在 KernelSU 允許。

</details>

<details>
<summary><b>權限與安全</b></summary>

- 只要求 **2 個權限** — `INTERNET`（從 GitHub 官方發佈檢查並下載應用程式內更新）、`REQUEST_INSTALL_PACKAGES`（開啟更新安裝頁面）。沒有儲存、聯絡人、位置權限。
- root 僅用於執行 `su -c` 指令，鉤子為 0。只寫 `/data/adb/padfont/` 與 `/data/adb/post-fs-data.d/padfont.sh`，在 SELinux Enforcing 下也能運作。
- 不修改原系統檔案，只做暫時掛載，所以完全關機再開一定回到原廠字型（沒有變磚風險）。
- 更新只會把 SHA-256 一致的 APK 交給安裝頁面，準備按鈕只會用瀏覽器開啟官方頁面。

</details>

<details>
<summary><b>文件 · 授權</b></summary>

- [詳細安裝指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [第三方軟體（THIRD_PARTY_NOTICES.md）](../THIRD_PARTY_NOTICES.md)
- 授權：**GPL-3.0-only**（[LICENSE](../LICENSE)）
- 實機確認：已在 OPD2515（ColorOS 17）確認字型套用 + 軟重開機。應用程式內更新流程與國際版 ROM 尚未驗證。

</details>

## 更新紀錄

完整更新紀錄見 **[GitHub Releases](https://github.com/WaraGe/PadFont/releases)**。各版本說明在 `docs/releases/` 中。

## 授權

**GPL-3.0-only** · [LICENSE](../LICENSE) · 第三方軟體 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

Android、OPPO、OPPO Pad Mini、ColorOS 為各自所有者的商標，本專案與這些公司無關。
