# PadFont

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | **日本語** | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadFont アイコン" style="border-radius:24px;">

OPPO Pad Mini（OPD2515 · ColorOS 17）で**一時 root（`su`）だけを使ってシステムフォントを変更する**軽量 Android アプリです。

- **Xposed・Vector・Zygisk・Ember フックは一切不要** — Ember（`wolfdate25/ember`）で起きた `system_server`（`oplus.fg`）`DeadObjectException` ソフトリブート クラッシュの原因だったフック系コードを完全に排除しました。
- **権限はアプリ内アップデート用の 2 個だけ** — `INTERNET` と `REQUEST_INSTALL_PACKAGES` のみで、どちらも GitHub 公式リリースのアプリ内チェック・ダウンロード・インストールにだけ使います。root は `su -c` コマンドの実行にだけ使います。フックは 0 です。
- **Liquid Glass 3 タブ UI** — 下部のフローティング Liquid Glass カプセル ナビゲーションバーで **ホーム（適用）・設定・ガイド** の 3 タブに整理。半透明ティント、sheen ハイライト、1dp スペキュラーボーダー、柔らかい影、200ms のスライディング選択インジケーター（API 33+ RuntimeShader グロス＋安全なフォールバック）を Android API だけで実装しました。
- **アプリ内アップデート** — 設定タブで GitHub の最新公式リリースを確認（起動時 1 日 1 回自動＋手動確認）。Liquid Glass ポップアップの `[アップデート]` で APK をダウンロードし、**SHA-256 検証**後にシステムのインストール画面へ進みます。
- **`/system` パーティションは変更しません** — フォントファイルとパッチしたフォント XML を一時的な `mount --bind` で上書きするだけです。**完全再起動で必ず純正フォントに戻る**ので、ブートループの心配はありません。
- **アプリ内詳しい説明書（`GUIDE`）** — 準備物へのショートカットボタン 8 個（公式ページをブラウザで開く）、初心者向け 6 ステップ、PowerShell・CMD のコピーボタン、`-Lang` の例、FAQ を 6 言語で提供します。
- **Windows ワンクリックインストール（`tools/setup-windows.ps1`）** — ADB がなければ自動取得し、KernelSU v3.3.1・Shizuku・Shark-en・PadFont を自動でダウンロード・インストール、必要ならタブレットで Google Play を開き、最後に `PASS / FAIL / SKIP / UNKNOWN` のチェック表を出します。出力は 6 言語（`ko`/`en`/`zh`/`ja`/`ru`/`th`）。
- **ランチャー アイコン 5 種** — アンバー（既定）・コバルト・セージ・チタン・バーガンディ。
- **UI は 6 言語対応** — 한국어 · English · 中文 · 日本語 · Русский · ไทย（端末言語の自動検出、その他の言語は English にフォールバック、手動選択も可）。

- **狭いウィンドウの 6 言語レイアウト・インストール画面の直接起動（v1.1.6）** — マルチウィンドウ／分割画面（360–480 dp）では、5 列のアイコンラベル（タイ語 "ไทเทเนียม" ≈ 96 dp、日本語 "バーガンディ" ≈ 72 dp）、右側の準備状態 pill（ロシア語 "Нужно применить снова" ≈ 186 dp）、フォント情報のチップ行、ガイドのリンクボタンが切れたり押しつぶされたりしていました。560 dp 未満ではアイコンカードを 3 列（3+2、空のスペーサー付き）に、600 dp 未満では pill をラベルの下へ移し（ラベルは最大 2 行）、チップは `Views.chipFlow` で折り返し、ガイドのリンクは `Views.actions` で縦積みにします。`launchInstaller()` は `Intent.resolveActivity()`（Android 11+ のパッケージ可視性でフィルタ）のゲートをやめ、ファイルを再確認して ACTION_VIEW を直接開始し、実際の `ActivityNotFoundException` だけを報告します。
- **自動テーマ切替でフォント操作が中断される問題を修正 (v1.2.4)** — 「自動」テーマで端末のライト/ダークが変わると `onConfigurationChanged` が無条件に `recreate()` を呼び、フォント適用・純正復元・再適用・ソフトリブート（`busy`）や準備項目の再確認（`checkingItem`）の最中は、実行中の su スクリプトを所有する画面が破棄されていました。新しい画面は `busy=false` でボタンが有効なまま始まるため、2 回目の適用が同じ `stage/` ファイルや `mounts.list.new` に重なるおそれがあり、終わった操作の通知 / ソフトリブート案内ダイアログは破棄済みの画面に送られて失われました。今後はこうした切替を `pendingThemeRecreate` に記録するだけにし、作業が終わった後の最初の `render()` で 1 回だけ再生成します（破棄される画面にソフトリブートのダイアログは出さず、再生成された画面が保存された通知と上部バーのリブートボタンを表示）。待機中の自動テーマ切替と、更新確認・ダウンロード中の再生成（引き継ぎ対応）はそのままです。
- **スライダーのスクロール・誤タッチ修正 (v1.2.3)** — 透明度スライダーが ACTION_DOWN で直ちにタッチを奪い（`requestDisallowInterceptTouchEvent(true)`）値へジャンプしていたため、全幅スライダーの上から始めた縦スワイプで設定画面をスクロールできず、少し触れるだけで透明度が変わって保存されていました。プラットフォームの SeekBar と同じ動作（`GlassSliderGesture`）にし、横移動がタッチスロップを超えて初めてドラッグ開始（その時点でドラッグを要求し最初の値を反映）、縦優勢のスワイプは ScrollView に譲り、ドラッグなしの UP はタップ位置へ移動、ACTION_CANCEL でドラッグ終了としました。
- **クリーンでミニマルなホワイト/ダーク背景に戻しました（v1.2.2）** — v1.2.1 のカラフルなアンビエントグラデーションと光のオーブ（ライトモードで黄/緑がかって見えたもの）が実機でダサいと指摘され、ページ背景をクリーンでミニマルな単色に戻しました。ライトモードは `#F5F6F8` のオフホワイト、ダークモードは `#0E1014` の深いニュートラルダークで、グラデーションや色付きオーブは完全にありません（`op_background` も同じ色に合わせ、ウィンドウ・ステータスバー・ナビゲーションバーが継ぎ目なくつながります）。v1.2.1 の改善はすべて維持：下部バー 100% の澄んだガラスとぼかしの自動消滅、下部バー/カードの独立した 2 つの透明度スライダー、更新ポップアップ/ダイアログの固定不透明、カスタム丸つまみスライダー、ライトモードのコントラスト強化。署名キーは元のキー `408e290b…fd239d` のままです。
- **100% で本当に澄んだガラス · 下部バー/カードの透明度を分離 · ライトモードのコントラスト修正（v1.2.1）** — 設定の透明度スライダーを**下部バー**（フローティングカプセルバー・選択インジケーター・ドックのぼかし）と**カード**（カード表面のみ）の 2 つに完全分離し、アップデートポップアップとダイアログは両スライダーから除外して常に鮮明で不透明な背景に固定します。片方を動かしてももう片方は変わりません（既定値：下部バー 35%・カード 20%、旧 v1.2 の値は下部バーにのみ移行）。100% ではティント・sheen・bounce・光沢・ドックのぼかしがすべて消え、後ろの背景・カード・文字が澄んで透け、影はガラスの外側にのみ描きます（`clipOutPath`）。ライト/ダークのアンビエントグラデーションと光のオーブ、右上にリアルタイム `XX%` を出す丸いつまみのスライダー、ライトモードのコントラスト強化（`op_text_muted`・`op_track`）を追加しました。署名キーは元のキー `408e290b…fd239d` のままです。
- **起動時のアップデート通知ポップアップ ON/OFF · Liquid Glass 0〜100% スライダー（v1.2）** — アプリを開くたびに新しいバージョンを静かに確認し、あればすぐにポップアップで知らせます。設定 → アップデートカードの「起動時にアップデート通知をポップアップ」スイッチでオフにできます（オフなら手動確認と 1 日 1 回の自動確認のみ）。403 レート制限やオフラインなど自動確認の失敗は静かに無視します。3 段階の透明度ボタンは 0〜100% スライダーになり、ドラッグ中に即反映・保存されます（0% 最も濃く不透明、100% 完全に透明。旧プリセット clear/medium/dense は 41% / 23% / 9% に自動変換）。ガラス質感は上端 sheen + 下端 bounce、1dp 以下のグラデーション内側リム、5 層シャドウに仕上げました。署名キーは元のキー `408e290b…fd239d` のままです。
- **静かな毎日の自動確認が再生成画面で busy 表示を出していた問題（v1.1.9）** — v1.1.8 の `startCheck()` は `manual` を見る前に `updateChecking=true` と設定カードの再描画を行っていたため、24 時間の自動確認（`manual=false`）の実行中にテーマ/言語切替などで画面が再生成されると、新しい設定画面に「アップデートを確認中…」が表示され [今すぐ確認]・[アップデートをインストール] ボタンが確認終了まで無効になっていました。busy 状態は手動確認と確認後インストールのみに従うようになり（`AppUpdater.checkShowsBusy`）、静かな自動確認は単一スロットを共有するだけで UI 状態を触りません（PadCTS `checkQuiet` と同等）。`lastUpdateCheckMs` は生きている画面が結果を受け取った後にのみ記録されるため、引き継がれなかった場合は次の起動（24 時間経過）でそのまま再実行されます。署名キーは元のキー `408e290b…fd239d` のままです。
- **更新確認中の画面再生成を引き継ぎ（v1.1.8）** — アプリ内の更新確認は画面インスタンスの `updateWorker` で動き結果をその画面へ投げていたため、手動の更新確認や確認後インストールの途中で画面が再生成されると（テーマ/言語切替、自動テーマでのシステムダークモード切替）、ワーカーが停止し busy 行・更新ダイアログ・「最新です」/エラー表示がすべて失われていました。確認はプロセス共有の `UPDATE_CHECK`（`SingleFlight`）と `UPDATE_CHECK_WORKER` で実行し、`onCreate` の `adoptUpdateCheck()` が busy 状態を保ってコールバックを引き継ぎ、新しい画面がダイアログ/インストーラー/エラーを受け取ります。静かな毎日の自動確認は引き継ぎません（PadCTS `checkQuiet` と同等）。署名キーは元のキー `408e290b…fd239d` のままです。
- **ダウンロード中の画面再生成を引き継ぎ・狭いウィンドウの 3 列ボタン整理（v1.1.7）** — アプリ内アップデートのダウンロードは画面インスタンスのワーカーで動き、`onDestroy()` で停止して結果は破棄された画面にしか届かなかったため、ダウンロード中の再生成（自動テーマでのシステムのダークモード切替など）で検証済み APK を失っていました。プロセス共有のワーカーと `SingleFlight` の引き継ぎで、新しい画面が完了コールバックを受け取り（メインスレッドの配信直前まで引き継ぎ可能）、そのままインストーラーへ進みます。狭いウィンドウ（360–480 dp）では 3 列の Liquid Glass 透明度ボタン（ロシア語 "✓ Прозрачный" ≈ 108 dp、文字幅の予算は約 53–93 dp）とインストール不可ダイアログのボタンを全幅の縦並びにしました。
- **古い更新 APK の整理・部分ファイルの安全性・provider の query（v1.1.5）** — PadFont は `cache/updates` を整理しなかったため、アプリ内更新のたびに前の約 0.5 MB の APK がずっと残っていました。新しい APK が SHA-256 検証を通った後（および更新のインストール完了後）に古い `PadFont-*.apk` と残った `*.part` を削除し、インストール中の検証済み APK は残します。`downloadToFile()` は IOException だけでなく RuntimeException/Error を含む失敗時に `.part` を削除し、既存の APK を先に消さずに直接 rename で置き換えます。`UpdateFileProvider.query()` は `_display_name`/`_size` を整理した MatrixCursor で返し（null ではなく）、null・空白の列名を除きます。`_data` などの未知の列は null として返ります。
- **適用準備段階でブートフックを保持 · ダウンロード状態の整理（v1.1.4）** — 保存済みのフォント設定があるとき、`FontRepository.apply()` の 1 段目（prep）は `FONT_KEEP_HOOK=1` でアンマウントするようになり、prep 直後にプロセスが終了しても `/data/adb/post-fs-data.d/padfont.sh` が残ります（以前は適用開始時に通常の restore がフックを消していました）。アプリ内アップデートのダウンロード中にテーマ・言語・アイコンの切替やシステムのダークモードで画面が再生成されると、保存した `update_active` 印で残った「ダウンロード中…」表示を消し、ダウンロード中は `working()` がそれらの切替を止めます。
- **署名キーローテーション lineage（v1.1.3）** — インストール前チェックは、署名履歴（`getSigningCertificateHistory()`）にインストール済みアプリの署名を含むローテーション APK を互換として扱うようになりました（`InstallCheck.signersCoverInstalled`、部分集合判定）。以前は署名集合が完全一致しないと「署名キーが違う」とブロックしていました。無関係なキー（再署名された v1.0）は引き続きブロックします。
- **EBUSY コミット区間のブートフック保持（v1.1.2）** — コミット順 `font.sh restore` → `mv` → `font.sh apply` の `restore` が `/data/adb/post-fs-data.d/padfont.sh` ブートフックまで消していたため、その間にプロセスが終了したり最後の `apply` が失敗すると、コールドリブート後に保存済みフォントが自動で再適用されませんでした。コミット用のアンマウントは `FONT_KEEP_HOOK=1` で実行してフックを残します（通常の純正復元は従来どおり削除）。バージョン **v1.1.2**（versionCode 26、元の署名キー `408e290b…fd239d`）。
バージョン: **v1.2.4** (auto-theme flip deferred while a font action runs · slider scroll & stray-touch fix · v1.2.2 （正式リリース · クリーンでミニマルなホワイト/ダーク背景を復元 · **v1.2.1** · 100% の澄んだガラス · 下部バー/カードの透明度分離 · ライトモードのコントラスト修正 · **v1.2** · 起動時アップデートポップアップ ON/OFF · Liquid Glass 0〜100% スライダー · プレミアムガラス · v1.1.9 · 正式リリース · v1.1 以降の改善を含む · **OPD2515 · ColorOS 17 実機でフォント適用＋ソフトリブート検証済み** · Liquid Glass UI · アプリ内アップデート（403 フォールバック · 署名確認 · キーローテーション lineage · 原子的保存）· アプリ内アイコン連動 · 自動テーマ · すべての適用区間でブートフックを保持 · 権限 2 個 · 全履歴は [CHANGELOG.md](CHANGELOG.md)）

> **署名キーとアプリ内アップデートのお知らせ (v1.1.1)** · v0.1.0〜v1.1 と同じ元の署名キー（`408e290b…fd239d`）です。`v1.0.0`・`v0.2.x`・`v1.1` ユーザーは上書きアップデートできます。別の署名キーで配信された v1.0（2026-12-25 01:05 KST）をインストールした場合は、純正復元 → ソフトリブートのあと既存アプリを削除し、新しい APK をインストールしてください。v1.1.1 からはアプリ内アップデートがインストール画面を開く前に署名キーを確認し、この不一致を案内します（再インストール後は KernelSU で再許可が必要です）。

---

## 5 分でわかる概要

| 順番 | やること | 場所 |
|---|---|---|
| 1 | （任意）PowerShell か CMD で**1 行**実行し、KernelSU v3.3.1・Shizuku・Shark-en・PadFont を自動インストール | PC |
| 2 | Shizuku を起動（ワイヤレスデバッグ / PC ADB）→ Shark-en `Root manager: KernelSU` → **[One-click root]** → KernelSU `[スーパーユーザー]` で PadFont を許可 | タブレット（自分でタップ） |
| 3 | PadFont でフォントを選択 → 適用範囲を選択 → **[フォントを適用]** → **[ソフトリブート]** | タブレット |

> ⚠️ **通常の再起動（電源オフ→オン）は使わないでください。** 一時 root が解除され、フォントも純正に戻ります。
> フォント適用には必ず **[ソフトリブート]**（上部アイコンまたは実行カードのボタン）だけを使ってください。
> もう一度一時 root したあと **[保存済みフォントを再適用]** を押せば保存済みフォントに戻せます。

---

## ① PadFont と Ember の比較

| 項目 | PadFont | Ember（`wolfdate25/ember`） |
|---|---|---|
| フックモジュール | **なし**（Zygisk Next・Vector 不要） | Zygisk Next・Vector が必要（DCInside 原文ガイド基準） |
| root の用途 | `su` コマンド実行のみ | Vector デーモン・ランチャーフック |
| Android 権限 | **2 個**（`INTERNET`・`REQUEST_INSTALL_PACKAGES`、アプリ内アップデート専用） | — |
| システムパーティション | 変更しない（一時 `mount --bind`） | — |
| 完全再起動後 | 一時 root とフォントが解除 → 純正フォントに自動復帰（アプリ・設定は維持） | — |
| 再適用 | Shark-en → KernelSU → PadFont の順でもう一度 | — |
| アプリ内説明書 | **ガイドタブ**（実機検証バッジ・準備ボタン・6 ステップ・FAQ） | — |

PadFont は Zygisk Next・Vector・Ember フックなしで、`su`（KernelSU）だけでシステムフォントを変更します。ずっと軽く、フック関連のクラッシュもありません。ただし完全再起動すると一時 root とフォントが解除されるので、Shark-en → KernelSU → PadFont の順でもう一度適用してください（インストールしたアプリと設定はそのまま残ります）。

### PadFont が絶対にしないこと（安全境界）

- **Breeno の無効化、デフォルト アシスタントの変更、`safecenter_system_optimization` の修正は一切行いません。** それは [`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest) の役割です。
- システムフォント以外の設定（パッケージの有効/無効、`settings put`、アクセシビリティなど）には触れません。

---

## ② 準備するもの（公式リンクのみ）

| 項目 | 用途 | ダウンロード |
|---|---|---|
| **Shizuku** | Shark-en の接続（ワイヤレスデバッグ / PC ADB）に使用 | [Play ストア](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) · [GitHub 最新](https://github.com/RikkaApps/Shizuku/releases/latest) |
| **KernelSU v3.3.1**（固定） | `su` 権限管理。**v3.3.2 以上への更新は禁止** | [v3.3.1 リリース](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| **Shark-en v2.6.1（固定）** | 一時 root（`One-click root`）— **v2.6.1 に固定**（v2.6.10 はタブレットのインストールで止まります） | [GitHub v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| **PadFont**（本アプリ） | システムフォントの変更 | [GitHub 最新リリース](https://github.com/WaraGe/PadFont/releases/latest) |
| **PadCTS**（任意・相棒アプリ） | サークル トゥ サーチ・Gemini 呼び出し | [GitHub 最新](https://github.com/WaraGe/PadCTS/releases/latest) |
| **Google Platform Tools（ADB）** | Windows からインストールするときに必要（スクリプトが自動取得） | [公式 zip](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) |
| 参考: DCInside 原文ガイド | OPD2515 ColorOS 17.0.1.201 CN の一時 root 原典 | [dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) |

> **Zygisk Next・Vector・Ember は不要です。** 一時 root（`Shark-en` + `KernelSU`）まで準備すれば大丈夫です。

---

## ③ Windows ワンクリック自動インストール

### Windows PowerShell（推奨）

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex
```

### コマンド プロンプト（CMD）

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex"
```

PowerShell（または CMD）を開いて上の 1 行を貼り付け、Enter を押します。スクリプトの流れ:

1. **リリース確認** — KernelSU **v3.3.1**（固定）、Shizuku（最新）、Shark-en **v2.6.1**（タグ固定）、PadFont（最新・プレリリース含む）、`-InstallPadCTS` で PadCTS も。
2. **ADB 準備** — `adb` がなければ **Google 公式 Platform Tools** zip を `%LOCALAPPDATA%\PadTools\platform-tools` に自動ダウンロード・展開。
3. **端末確認とインストール** — `adb devices` で許可済みの USB デバッグ端末を待ち（`unauthorized` ならタブレットの許可ポップアップを案内）、`adb install -r` でインストール。
4. **Google Play を自動で開く** — Shizuku のインストールに失敗し、タブレットに Google Play（`com.android.vending`）がある場合は `am start -a android.intent.action.VIEW -d market://details?id=moe.shizuku.privileged.api -p com.android.vending` でタブレットに **Shizuku の Play ページをすぐ開きます**（`-UsePlayStore` なら最初からこの方法）。
5. **最終チェック表** — インストール済みパッケージを確認し、`PASS / FAIL / SKIP / UNKNOWN` 表（adb・端末接続・KernelSU v3.3.1・Shizuku・Shark-en v2.6.1・PadFont・PadCTS）と `PASS n / FAIL n / SKIP n / UNKNOWN n` の集計を表示。
6. **次のステップ** — タブレットで直接押す 3 ステップを案内。

### 出力言語（`-Lang`）

案内・警告・エラー・チェック表の項目と状態はすべて **6 言語（ko · en · zh · ja · ru · th）** で出力されます。`-Lang` を省略すると PC の UI 言語（`Get-UICulture`）を自動検出し、6 言語以外は English にフォールバックします。

```powershell
# 日本語で固定（ほか: -Lang ko | en | zh | ru | th、既定: -Lang auto）
iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -Lang ja"
```

### オプション

オプションは `iex "& { $(irm <スクリプト URL>) } -オプション"` の形で渡します。
例: `iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -DryRun -Lang ja"`

| オプション | 説明 |
|---|---|
| `-Lang auto\|ko\|en\|zh\|ja\|ru\|th` | 出力言語（既定 `auto` = PC の UI 言語、それ以外は `en`） |
| `-InstallPadCTS` | 相棒アプリ PadCTS も一緒にインストール |
| `-SkipKernelSU` / `-SkipShizuku` / `-SkipShark` | そのアプリのインストールを省略（チェック表は `SKIP`） |
| `-IncludeShark` | Shark-en を明示的に含める（既定で含みます） |
| `-UsePlayStore` | Shizuku の APK を入れず、タブレットで Google Play ページを開く |
| `-DryRun` | ダウンロード・インストールせず、どのリリース/ファイルを入れるかだけ表示 |

### タブレットで直接押す必要があること（スクリプトでは自動化できない）

Android のセキュリティ上、以下はタブレットで直接押す必要があります。スクリプトはアプリのインストールまでを自動化します。

1. USB デバッグ許可ポップアップ → **許可**
2. **Shizuku** を起動（ワイヤレスデバッグまたは PC ADB）して `authorized` にする
3. **Shark-en** の `Root manager: KernelSU` → **[One-click root]** → ログに `DONE`（失敗したら連打せず、再起動後に一度だけ再試行）
4. KernelSU **[スーパーユーザー]** で PadFont を許可 → PadFont でフォント適用 → **[ソフトリブート]**

### 署名の競合

`INSTALL_FAILED_UPDATE_INCOMPATIBLE` は、署名の異なる（または新しいバージョンの）同じアプリが既に入っている場合に出ます。一度削除してから再実行してください。

```powershell
adb uninstall me.weishu.kernelsu         # KernelSU
adb uninstall moe.shizuku.privileged.api # Shizuku
adb uninstall dev.warage.padfont         # PadFont
adb uninstall dev.warage.padcts          # PadCTS（入れた場合）
```

---

## ④ 手動インストール・ステップごとの手順（初心者向け）

同じ内容はアプリ内 **ガイド（`GUIDE`）** タブにも 6 言語で入っています。

1. **開発者オプション・USB（またはワイヤレス）デバッグ** — 設定 → デバイス情報 → `ビルド番号` を 7 回タップ → 開発者オプション → **USB デバッグ** をオン。PC とケーブルで接続するか、同じ Wi-Fi でワイヤレスデバッグをオンにします。（PC のワンクリックインストールを使う場合は必須）
2. **Shizuku・KernelSU v3.3.1・Shark-en v2.6.1 をインストール** — 上の準備表のリンクまたは PC のワンクリックインストールを使います。タブレット画面に ColorOS のセキュリティ警告（提供元不明のアプリなど）やスライド認証が出たら、画面でそのまま通してください。KernelSU は必ず **v3.3.1**、Shark-en は **v2.6.1** 固定です。
3. **Shizuku 起動 + Shark-en [One-click root]** — ワイヤレスデバッグ（または PC ADB）で Shizuku を起動し `authorized` にします。Shark-en で Shizuku（`authorized`）を確認し、`Root manager` を **KernelSU** にして **[One-click root]** → ログに `DONE` と出れば成功。失敗したら同じ起動中に連打せず、再起動後に一度だけ再試行してください。
4. **KernelSU で PadFont を許可** — KernelSU マネージャー → **[スーパーユーザー]** タブ → PadFont を許可。PadFont に戻り上部の **[再確認]** →「一時 root(su) 接続済み」を確認。
5. **PadFont でフォントを選んで適用** — `FONT` カードで `.ttf`/`.otf` を選び、適用範囲（`韓国語 + 英語` / `韓国語のみ` / `英語のみ`）を選んで **[フォントを適用]**。
6. **ソフトリブート** — **[ソフトリブート]** を押すと 10〜20 秒後にシステム全体へ反映。**通常の再起動は禁止！**

> 参考原文: [오패미 임시 루팅 + 서클 투 서치 — dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504)（OPD2515 · ColorOS 17.0.1.201 CN。原文は Ember/CTS 向けで Zygisk Next・Vector・Ember のインストールを含みますが、**PadFont には不要**です。）

---

## ⑤ 注意事項・よくある質問

- **Q. KernelSU を最新版に更新してもいいですか？** — だめです。v3.3.2 以上はカーネル LKM とバージョンが合わず、ソフトリブートが効かなくなることがあります。**v3.3.1 のまま**にしてください。
- **Q. うっかり完全再起動しました。** — Shark-en で一時 root → KernelSU で PadFont を許可 → **[保存済みフォントを再適用]** → **[ソフトリブート]**。アプリと設定はそのまま残ります。
- **Q. フォントの表示がおかしい、または適用されません。** — **[純正に復元]** → **[ソフトリブート]** ですぐ戻せます。韓国語グリフのないフォントで韓国語範囲を適用すると `□□□` になるため、アプリが警告してボタンをロックします。
- **Q. Shark-en [One-click root] が失敗します。** — 同じ起動中に連打せず、再起動後に一度だけ再試行し、Shizuku が `authorized` か確認し直してください。
- **Q. Google Play・Chrome・Gmail の中の文字が変わらないのはなぜ？** — これらのアプリは独自のダウンロードフォント（`FontsProvider`）を使い、システムフォントを通らないためです（正常な動作）。
- **Q. Ember がすでに入っていても大丈夫ですか？** — はい。PadFont は `/data/adb/padfont/` だけを使い、Ember（`/data/adb/oppopilot/`）とは混ざりません。ただ両方を同時に適用する必要はありません。
- **Q. PadFont は Breeno やデフォルト アシスタント、safecenter の設定も変えますか？** — **いいえ。** PadFont はシステムフォントだけを変更します。Breeno の無効化、デフォルト アシスタントの変更、`safecenter_system_optimization` の修正は一切行いません（それは PadCTS の役割です）。
- **Q. 準備ボタンを押してもアプリ内でダウンロードされないのですか？** — 準備ボタンはブラウザで公式ページを開くだけです（開けない場合はリンクをコピー）。`INTERNET` は**設定タブのアプリ内アップデート**（GitHub 公式リリースの確認＋APK ダウンロード）にだけ使い、ダウンロードした APK は **SHA-256** が一致したときだけインストール画面へ渡します。

---

## ⑥ PadCTS（相棒アプリ）

[`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest) は同じ一時 root（`su`）の上で **サークル トゥ サーチ（CTS）・Gemini 呼び出し**を担当する相棒アプリです。PadFont はフォントだけ、PadCTS はアシスタント呼び出しだけを行います。

- 一緒に入れる: `iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -InstallPadCTS"`
- PadCTS は Google アプリ・デフォルト アシスタント・Breeno 無効化などを扱い、保存フォルダーは PadFont と完全に分離されています。

---

## ⑦ 権限 2 個・セキュリティ

- **Android 権限はちょうど 2 個** — `INTERNET` と `REQUEST_INSTALL_PACKAGES` のみで、どちらも**アプリ内アップデート専用**です。`INTERNET` は `api.github.com` の `WaraGe/PadFont` 最新正式リリース確認と `github.com` のリリース資産（`PadFont-*.apk`・`.sha256`）取得にだけ使い、`REQUEST_INSTALL_PACKAGES` は `[アップデート]` を押した後にシステムのインストール画面を開くだけに使います。ストレージ・連絡先・通知などの権限はありません。
- **SHA-256 検証** — ダウンロードした APK をリリースの `.sha256` 資産（または GitHub API の `digest`）と比較し、一致したときだけインストール画面へ渡します。不一致ならファイルを削除してエラーを表示します。
- **フックなし** — Xposed・Zygisk Next・Vector・ランチャーフックのコードはありません。
- **`/system` は変更しない** — 一時 `mount --bind` のみ。完全再起動で必ず純正に戻ります。
- **書き込み範囲** — `/data/adb/padfont/` と（任意の）`/data/adb/post-fs-data.d/padfont.sh` のみ。アプリ内アップデートはアプリの `cache/updates/*.apk` にだけ書き、追加ライブラリ不要の非公開な純 Java `ContentProvider`（`UpdateFileProvider`）と一時的な読み取り許可でそのファイルだけをインストーラーに渡します。
- **常駐サービス・通知なし** — アップデート確認はアプリを開いたときに 1 日 1 回までバックグラウンドで静かに試み、オフラインでもエラーにせずスキップします。
- **PC スクリプト** — 書き込むのは `%TEMP%` と `%LOCALAPPDATA%\PadTools` だけで、接続先は公式 https ホスト（`api.github.com`・`github.com`・`raw.githubusercontent.com`・`dl.google.com`・`play.google.com`）のみ。Breeno・アシスタント・`safecenter_system_optimization`・`settings put` には一切触れません。

---


## 注意事項

- **通常の再起動は禁止** — 完全再起動で一時 root が解除され、純正フォントに戻ります。壊れても完全再起動 1 回で必ず復帰します。
- **独自フォントを使うアプリ** — Google Play、Chrome、Gmail などは `FontsProvider` を使うため、アプリ内の文字は変わらないことがあります。
- **フォントの制限** — 単一の `.ttf` / `.otf`、最大 48MB。`.ttc` は非対応です。
- **SELinux** — Enforcing でも動作します（マウント前に `system_file` へ `chcon`）。Permissive/Disabled では警告を表示します。
- **Ember と競合しません** — PadFont は `/data/adb/padfont/` と `/data/adb/post-fs-data.d/padfont.sh` のみを使います。
- **ライセンス** — GPL-3.0-only。[`wolfdate25/ember`](https://github.com/wolfdate25/ember) を参考にしています。[THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) を参照。

## 実機で検証済み

- **OPD2515 · ColorOS 17 実機**: フォント適用＋ソフトリブートの成功を確認しました（v0.2.10 の EBUSY 修正を含む）— 正式版 v1.0.0 の根拠です。
- **未検証のまま**: 実機でのアプリ内アップデート（ダウンロード・SHA-256 検証・「提供元不明のアプリ」案内・インストール画面）、Windows PowerShell 5.1 / 7 での `tools/setup-windows.ps1` 実実行（ビルド環境に `pwsh` なし）、ガイドボタンのブラウザ起動・クリップボードコピー、実機での 6 言語の文字幅と折り返し、エミュレーター UI スモーク（ローカルに `/dev/kvm` なし）。
- **変更履歴**: 全履歴は [CHANGELOG.md](../CHANGELOG.md)、v1.0.0 のリリースノートは [docs/releases/v1.0.0.md](releases/v1.0.0.md)。

この文書の他の言語: [한국어](../README.md) · [English](README.en.md) · [中文](README.zh.md) · [Русский](README.ru.md) · [ไทย](README.th.md).
