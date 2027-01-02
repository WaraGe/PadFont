<div align="center">

# PadFont

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadFont アイコン">

**OPPO Pad Mini（OPD2515 · ColorOS 17）のシステムフォントを TTF・OTF ファイルで変更するアプリ**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadFont?label=release&color=B45309)](https://github.com/WaraGe/PadFont/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](../LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-B45309) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ 最新版をダウンロード（PadFont-2.0.2.apk）**](https://github.com/WaraGe/PadFont/releases/latest) · [変更履歴（Releases）](https://github.com/WaraGe/PadFont/releases) · [詳しいインストールガイド（GUIDE-v1.0.md）](../GUIDE-v1.0.md)

現在のバージョン **2.0.2**（versionCode 71） · パッケージ `dev.warage.padfont` · [詳しいインストールガイド](../GUIDE-v1.0.md)

</div>

---

<div align="center">

### アプリアイコン 5 種

アプリ設定から選べるランチャーアイコンです（既定は**アンバー** · 再インストールせずに変更できます）。

<table>
  <tr>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_amber.webp" width="88" alt="アンバーアイコン"><br><sub><b>アンバー</b>（既定）</sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_cobalt.webp" width="88" alt="コバルトアイコン"><br><sub><b>コバルト</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_sage.webp" width="88" alt="セージアイコン"><br><sub><b>セージ</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_titanium.webp" width="88" alt="チタンアイコン"><br><sub><b>チタン</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_burgundy.webp" width="88" alt="バーガンディアイコン"><br><sub><b>バーガンディ</b></sub></td>
  </tr>
</table>

</div>

---

## 主な機能

| 機能 | 説明 |
|---|---|
| **フォント変更** | タブレットに保存した `.ttf`/`.otf` を選び、サンプル文でプレビューしてからシステムフォントとして適用します。適用範囲は**韓国語 + 英語 / 韓国語のみ / 英語のみ**から選び、ハングルのないフォントは警告して適用を止めます。 |
| **一時 root（`su`）のみ使用** | Xposed・Zygisk・Vector・Ember のフックは不要で `/system` パーティションも変更しません。フォントファイルとフォント XML を一時的な `mount --bind` で上書きするだけです。 |
| **安全な復帰** | ロック・解除でも適用したフォントが保たれ、アプリ内の**ソフト再起動**で反映します。電源を完全に切ると一時適用が外れて既定フォントに戻り、**純正復元 → ソフト再起動**ですぐ戻せます。 |
| **状態確認と再適用** | 一時 root・マウントフォルダの書き込み・適用フォント/バックアップ・SELinux の状態をホームで確認し、完全再起動後は**保存したフォントを再適用**で再び適用します。 |
| **便利機能** | アプリアイコン 5 種（アンバー・コバルト・セージ・チタン・バーガンディ）、テーマ（自動/ライト/ダーク）、Liquid Glass UI、6 言語（한국어·English·中文·日本語·Русский·ไทย）。 |
| **アプリ内更新** | GitHub Releases で新バージョンを確認し、SHA-256 を検証してからインストールします。PC 用セットアップスクリプト（`tools/setup-windows.ps1` · `tools/setup-unix.sh`）も付属します。 |

## 対応環境

| 項目 | 内容 |
|---|---|
| 端末 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中国版）基準 · グローバル ROM（OPD2516 など）は未検証 |
| Android | Android 9.0 以上（minSdk 28） |
| 準備 | 一時 root — Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**（リンクは下の折りたたみ） |
| 権限 | 2 個（`INTERNET`, `REQUEST_INSTALL_PACKAGES`） |
| フォントファイル | 単体 `.ttf`/`.otf` 最大 48 MB · `.ttc` コレクションは非対応 |

## インストールと使い方

1. [Releases](https://github.com/WaraGe/PadFont/releases/latest) から `PadFont-2.0.2.apk` をダウンロードしてインストールします。`.sha256` で整合性を確認できます。
2. 一時 root を準備します：Shizuku を起動 → Shark-en で **Root manager → KernelSU** を選び **[One-click root]**（`DONE` を確認）→ KernelSU の**スーパーユーザー**で PadFont を許可 → PadFont ホームの**再確認**。すでに一時 root がある場合は省略できます。
3. ホームの **FONT** で `.ttf`/`.otf` ファイルを選び適用範囲を選んでから**フォント適用** → **ソフト再起動**を押します（画面が 10〜20 秒消えることがあります）。
4. 再び点灯したらシステム設定でフォントを確認します。完全再起動後は**保存したフォントを再適用 → ソフト再起動**、既定フォントに戻すには**純正復元 → ソフト再起動**を押します。

<details>
<summary><b>準備と最初のインストール（ステップごと）</b></summary>

| 準備 | 役割 | リンク |
|---|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | ワイヤレスデバッグまたは PC の ADB で起動し Shark-en の接続を準備 | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 再起動まで一時 root を有効化（**v2.6.1 固定** — 2.6.10 はタブレットのインストール手順で止まる） | [Release](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | PadFont にスーパーユーザー権限を付与（**v3.3.1 固定** — v3.3.2 以上はカーネルモジュールと合わないことがある） | [Release](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |

1. **開発者オプション → USB（またはワイヤレス）デバッグ**をオンにします（設定 → タブレット情報 → ビルド番号 7 回 → 開発者オプション）。
2. Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1 をインストールします。ColorOS のセキュリティ警告やスワイプ認証が出たらタブレット画面で通します。**Zygisk Next · Vector · Ember は不要です。**
3. Shizuku を起動して `authorized` を確認し、Shark-en で Root manager を **KernelSU** にして **[One-click root]**、ログに `DONE` が出れば成功です。失敗したら同じ起動で繰り返さず、再起動してから一度だけ試します。
4. KernelSU の**スーパーユーザー**で PadFont を許可し、PadFont ホームの**再確認**で「一時 root (su)」が接続されているのを確認します。PadCTS と併用する場合は**アプリごとに**許可します。

**グローバル ROM の Shizuku 案内** — Shizuku が 'Permission limited' で失敗したり ADB 権限付与が拒否されたら、開発者オプション → 「権限モニタリングを使用しない」をオンにします。ColorOS 16.0.7+ のグローバル ROM では 'Disable system optimization' に変わり非表示のことがあるため、システム言語を English にして設定検索で見つけてオンにし（'Turn on anyway'）、言語を戻します。

PC から複数のアプリをまとめて入れるには [GUIDE-v1.0.md](../GUIDE-v1.0.md) の Windows（Linux 含む）コマンドと手順を参照してください。

</details>

<details>
<summary><b>よくある質問 · 注意事項</b></summary>

- **KernelSU を最新版にしてよいですか？** いいえ。v3.3.2 以上はカーネル LKM と合わずソフト再起動が壊れることがあるため **v3.3.1** を維持してください。
- **誤って完全再起動しました。** Shark-en で一時 root → KernelSU で PadFont を許可 → **保存したフォントを再適用 → ソフト再起動**を押します。インストール済みのアプリと設定はそのままです。
- **文字が□（豆腐）になる・適用がおかしい。** **純正復元 → ソフト再起動**で戻します。ハングルのないフォントは適用前に警告しボタンをロックします。
- **Shark-en [One-click root] が失敗する。** 同じ起動で連打せず、再起動後に一度だけ試します。Shizuku が `authorized` か確認します。
- **Chrome・Gmail・Google Play 内の文字が変わらないのはなぜ？** これらのアプリは独自フォント（`FontsProvider`）を使うため、システムフォントの変更が一部の画面に反映されません。
- **Ember と併用できますか？** PadFont は `/data/adb/padfont/` だけを使い Ember（`/data/adb/oppopilot/`）と重なりません。他のフォント変更アプリがある場合は、そのアプリで先に純正復元を済ませてから PadFont を適用してください。
- **Breeno・既定のアシスタント設定を変えますか？** いいえ。PadFont はシステムフォントだけを変えます（PadCTS の役割です）。
- **フォントファイルの制限** — 単体 `.ttf`/`.otf` 最大 48 MB、`.ttc` コレクションは非対応です。
- **更新中に署名不一致が出た場合** 先に純正復元とソフト再起動を行い、アプリを削除するとデータが消えるため再インストール後に KernelSU で再度許可してください。

</details>

<details>
<summary><b>権限とセキュリティ</b></summary>

- 要求する権限は **2 個だけ** — `INTERNET`（GitHub 公式リリースのアプリ内更新確認・ダウンロード）、`REQUEST_INSTALL_PACKAGES`（更新インストール画面を開く）。ストレージ・連絡先・位置情報の権限はありません。
- root は `su -c` コマンドの実行にのみ使用し、フックは 0 個です。`/data/adb/padfont/` と `/data/adb/post-fs-data.d/padfont.sh` だけを使い、SELinux Enforcing でも動作します。
- 元のシステムファイルは変更せず一時的に接続するだけなので、電源を完全に切れば必ず純正フォントに戻ります（文鎮化の危険なし）。
- 更新は SHA-256 が一致した APK だけをインストール画面に渡し、準備ボタンは公式ページだけをブラウザで開きます。

</details>

<details>
<summary><b>ドキュメント · ライセンス</b></summary>

- [詳しいインストールガイド（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [同梱ソフトウェア（THIRD_PARTY_NOTICES.md）](../THIRD_PARTY_NOTICES.md)
- ライセンス: **GPL-3.0-only**（[LICENSE](../LICENSE)）
- 実機確認: OPD2515（ColorOS 17）でフォント適用 + ソフト再起動を確認しました。アプリ内更新の流れとグローバル ROM は検証前です。

</details>

## 変更履歴

変更履歴の全文は **[GitHub Releases](https://github.com/WaraGe/PadFont/releases)** にあります。バージョン別の詳細は `docs/releases/` にあります。

## ライセンス

**GPL-3.0-only** · [LICENSE](../LICENSE) · 同梱ソフトウェア [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

Android、OPPO、OPPO Pad Mini、ColorOS は各所有者の商標であり、本プロジェクトはそれらと関係ありません。
