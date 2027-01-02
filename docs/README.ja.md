<div align="center">

# PadFont

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadFont アイコン">

**TTF・OTF ファイルで OPPO Pad Mini（OPD2515 · ColorOS 17）のシステムフォントを変えるアプリ**

[**⬇ 最新版をダウンロード（PadFont-2.0.1.apk）**](https://github.com/WaraGe/PadFont/releases/latest) · [変更履歴（Releases）](https://github.com/WaraGe/PadFont/releases)

現在のバージョン **2.0.1**（versionCode 70） · パッケージ `dev.warage.padfont` · [詳しいインストールガイド](../GUIDE-v1.0.md)

</div>

---

## 主な機能

- **フォント変更** — タブレットに保存した `.ttf`/`.otf` を選び、例文でプレビューしてからシステムフォントとして適用します。適用範囲は **韓国語 + 英語 / 韓国語のみ / 英語のみ** から選び、韓国語グリフがないフォントは警告して適用を止めます。
- **一時 root（`su`）だけを使用** — Xposed・Zygisk・Vector・Ember のフックは不要で、`/system` パーティションは書き換えません。一時的な `mount --bind` でフォントファイルとフォント XML を上書きするだけです。
- **安全な復帰** — ロック・解除でも適用したフォントは保たれ、アプリ内の**ソフト再起動**で適用します。完全に電源を切ると一時適用が外れて標準フォントに戻り、**純正復元 → ソフト再起動**ですぐ戻せます。
- **状態確認と再適用** — ホームで一時 root・マウントフォルダの書き込み・適用フォント/バックアップ・SELinux 状態を確認し、完全再起動後は**保存したフォントを再適用**します。
- **アプリ内更新** — GitHub Releases で新バージョンを確認し SHA-256 を検証してからインストール。テーマ（自動/ライト/ダーク）、6 言語（한국어·English·中文·日本語·Русский·ไทย）、アプリアイコン 5 種。

## 対応環境

| 項目 | 内容 |
|---|---|
| 端末 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中国版）基準 · グローバル ROM（OPD2516 など）は未検証 |
| Android | Android 9.0 以上（minSdk 28） |
| 準備 | 一時 root — Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**（リンクは下の折りたたみ） |
| 権限 | 2 個（`INTERNET`、`REQUEST_INSTALL_PACKAGES`） |

## インストールと使い方

1. [Releases](https://github.com/WaraGe/PadFont/releases/latest) から `PadFont-2.0.1.apk` をダウンロードしてインストールします。`.sha256` で整合性を確認できます。
2. 一時 root を準備します：Shizuku を開始 → Shark-en で **Root manager → KernelSU** を選んで **[One-click root]**（`DONE` を確認）→ KernelSU の**スーパーユーザー**で PadFont を許可 → PadFont ホームで**再確認**。すでに一時 root がある場合はこの手順を飛ばします。
3. ホームの **FONT** で `.ttf`/`.otf` を選び、適用範囲を選んで**フォント適用** → **ソフト再起動**を押します（画面が 10〜20 秒消えることがあります）。
4. 再び点いたらシステム設定でフォントを確認します。完全再起動後は**保存したフォントを再適用 → ソフト再起動**、標準フォントに戻すには**純正復元 → ソフト再起動**を押します。

<details>
<summary><b>準備と初回インストール（手順）</b></summary>

| 準備 | 役割 | リンク |
|---|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | ワイヤレスデバッグまたは PC の ADB で開始し Shark-en 接続を準備 | |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 再起動まで一時 root を有効化（**v2.6.1 固定** — 2.6.10 はタブレットのインストール段階で止まる） | |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | PadFont にスーパーユーザー権限を付与（**v3.3.1 固定** — v3.3.2 以降はカーネルモジュールと合わないことがある） | |

1. **開発者向けオプション → USB（またはワイヤレス）デバッグ**をオンにします（設定 → タブレット情報 → ビルド番号を 7 回 → 開発者向けオプション）。
2. Shizuku・KernelSU v3.3.1・Shark-en v2.6.1 をインストールします。ColorOS のセキュリティ警告やスライド認証が出たらタブレット画面で通します。**Zygisk Next・Vector・Ember は不要です。**
3. Shizuku を開始して `authorized` を確認し、Shark-en で Root manager を **KernelSU** にして **[One-click root]** → ログに `DONE` が出れば成功。失敗したら同じ起動で繰り返さず、再起動して一度だけやり直します。
4. KernelSU → **スーパーユーザー**で PadFont を許可し、PadFont ホームの**再確認**で「一時 root (su)」が接続しているのを確認します。PadCTS と併用する場合は**アプリごとに**許可します。

**グローバル ROM の Shizuku 案内** — Shizuku が 'Permission limited' で失敗したり ADB 権限の付与が拒否されたりする場合は、開発者向けオプション →「権限モニタリングを使用しない」をオンにしてください。ColorOS 16.0.7+ のグローバル ROM では 'Disable system optimization' に名前が変わり隠れている場合があります：システム言語を English にして設定検索で見つけ、'Turn on anyway' でオンにしてから言語を戻します。

PC から複数のアプリをまとめて入れる場合は [GUIDE-v1.0.md](../GUIDE-v1.0.md) の Windows（Linux 含む）コマンドと手順を参照してください。

</details>

<details>
<summary><b>よくある質問・注意事項</b></summary>

- **KernelSU を最新版に上げてもいい？** いいえ。v3.3.2 以降はカーネル LKM と合わずソフト再起動が壊れることがあるため **v3.3.1** を維持してください。
- **誤って完全再起動した。** Shark-en で一時 root → KernelSU で PadFont を許可 → **保存したフォントを再適用 → ソフト再起動**。インストールしたアプリと設定はそのままです。
- **文字が四角（□□□）になる／適用がおかしい。** **純正復元 → ソフト再起動**で戻ります。韓国語のないフォントは適用前に警告してボタンをロックします。
- **Shark-en [One-click root] が失敗する。** 同じ起動で連打せず、再起動後にもう一度だけ試し、Shizuku が `authorized` か確認します。
- **Chrome・Gmail・Google Play 内の文字が変わらないのは？** それらのアプリは独自フォント（`FontsProvider`）を使うため、システムフォントの変更は一部の画面に届きません。
- **Ember と併用できる？** PadFont は `/data/adb/padfont/` だけを使い、Ember（`/data/adb/oppopilot/`）と重なりません。別のフォント変更アプリがある場合は先にそちらで純正復元してください。
- **Breeno や既定アシスタントの設定を変える？** いいえ。PadFont はシステムフォントだけを変えます（それは PadCTS の役割）。
- **フォントファイルの制限** — 単一の `.ttf`/`.otf` は最大 48 MB、`.ttc` コレクションは非対応。
- **更新で署名不一致と出たら**先に純正復元とソフト再起動を。アンインストールはアプリデータを消すため、再インストール後に KernelSU 権限を再度許可します。

</details>

<details>
<summary><b>権限とセキュリティ</b></summary>

- 要求する権限は **2 個だけ** — `INTERNET`（公式 GitHub リリースのアプリ内更新確認・ダウンロード）、`REQUEST_INSTALL_PACKAGES`（更新のインストール画面を開く）。ストレージ・連絡先・位置権限はありません。
- root は `su -c` コマンドの実行にだけ使い、フックは 0 個。`/data/adb/padfont/` と `/data/adb/post-fs-data.d/padfont.sh` だけを使い、SELinux Enforcing でも動作します。
- 元のシステムファイルは書き換えず一時的に重ねるだけなので、完全に電源を切れば必ず純正フォントに戻ります（ブリックの危険なし）。
- 更新は SHA-256 が一致した APK だけをインストール画面に渡し、準備ボタンは公式ページをブラウザで開くだけです。

</details>

<details>
<summary><b>ドキュメント · ライセンス</b></summary>

- [詳しいインストールガイド（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [同梱ソフトウェア（THIRD_PARTY_NOTICES.md）](../THIRD_PARTY_NOTICES.md)
- ライセンス：**GPL-3.0-only**（[LICENSE](../LICENSE)）
- 実機確認：OPD2515（ColorOS 17）でフォント適用 + ソフト再起動を確認。アプリ内更新の流れとグローバル ROM は未検証です。

</details>

## 変更履歴

変更履歴の全文は **[GitHub Releases](https://github.com/WaraGe/PadFont/releases)** にあります。
