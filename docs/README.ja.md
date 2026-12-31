<div align="center">

# PadFont

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh.md) | [繁體中文](README.zh.md) | **日本語** | [Русский](README.ru.md) | [ไทย](README.th.md)

<p align="center">
  <img src="icon.png" width="108" alt="PadFont アイコン" style="border-radius:24px;">
</p>

OPPO Pad Mini で TTF・OTF フォントをプレビューし、ハングルと英字に個別またはまとめて適用できます。一時的な root 権限が必要です。完全に再起動すると標準フォントに戻ります。

> **v2.0.0** — **最終安定化メジャーリリース（中国版 OPD2515 専用） · 全体バグ監査（`font.sh` の改行なし最終行 · シンボリックリンク元を拒否 · boot hook ディレクトリ作成 · 旧ダウンロード記録シードの検証 · 未検証 APK の残留 · リリースノートのサロゲート境界） · 6 言語・文書整理** — バージョンを `1.3.24` から **`2.0.0`（`versionCode 69`）** に上げた最後の安定化リリースです。新機能は増やさず、フォントコア（`font.sh` · `FontInspector` · `FontRepository`）、更新/ダウンロード/インストール、10 件の記録、フィルターチップ、[元に戻す]、ストレージ整理、UI ルール、6 言語を全体監査し実際のバグ 6 件を修正しました。**中国版 OPD2515 基準のリリースで、グローバル版（OPD2516 など）では未検証です。** 詳細: [CHANGELOG.md](CHANGELOG.md) · [v2.0.0 リリースノート](releases/v2.0.0.md)
> **v1.3.24** — **要約（記録）の件数行を圧縮（`summaryCountsLine` · `update_summary_counts`） · ブロックされた待機 APK のアップデートポップアップに [ファイルを削除] ショートカット（確認ダイアログ接続 · `pendingBlockReasonText` · `pendingMetaFor`） · インストール状態キャッシュのライフサイクル（`lastUpdateTime` 無効化 · `installedStamp` · `installedStateStale` · `noteInstalledState` · `refreshInstalledState`） · 診断レポートに待機 APK 情報·互換性案内·ストレージ整理の行を追加（15 引数 `diagnostics`） · 監査修正** — [記録要約] の確認·ダウンロード件数行から理由ごとの列挙を除き `成功 3 · 失敗 2` / `成功 1 · キャンセル 1 · 失敗 2` に短縮（`件数 · …`）、ブロックされた待機 APK があるとアップデートポップアップに [ファイルを削除] ボタンが付きカードと同じ確認ダイアログを開きます。インストール状態キャッシュ（インストール署名·指紋·versionCode·待機 APK キャッシュ）は resume 時の一度のスタンプ（`versionCode|lastUpdateTime`）比較でパッケージが変われば自動で破棄され、診断レポートには `待機 APK 情報 · versionCode … · minSdk …` · 事前案内 · `ストレージ整理 · …` 行が追加されます。監査で [アップデートをインストール] が検証済みの待機 APK を再ダウンロードする不具合、別ファイルのメタでブロックを説明する不具合、installCompatibility の毎回の PackageManager 照会を直しました。詳細：[CHANGELOG.md](CHANGELOG.md) · [v1.3.24 リリースノート](docs/releases/v1.3.24.md)
> **v1.3.23** — **ストレージ整理の案内（`UpdateStorage` · 10 進 KB/MB · ワンタップ整理 · NOFOLLOW・ディレクトリ安全） · 待機 APK のメタ事前案内・成功詳細のメタ行、ブロック時の無効 [インストールできません] ボタンと [ファイルを削除] 案内（`pendingCompatNotice` · `pendingMetaLine` · `pendingMetaInfoLine` · `InstallCheck.pendingBlock`） · 要約ショートカットは最新の失敗を優先し交互に配分（`SummaryShortcut` · `summaryFilterShortcuts`）、`summaryCategoryLine` は 0 件の分類を非表示 · 監査修正** — カードにダウンロード済みアップデートファイルと `cache/updates` に残った古い `.idsig`/`.part` のサイズを 10 進 `KB`/`MB` で示し、[古いファイルを整理] でワンタップ整理します。待機 APK の `minSdk` が本機より新しいか `versionCode` がインストール済みと同じなら、カード・ポップアップ・ブロックダイアログが事前に知らせ、ブロック時は [インストールできません] ボタンを無効にして [ファイルを削除] を案内し、成功詳細には `待機 APK 情報 · versionCode … · minSdk …` 行が付きます。要約ショートカットは残り 1 枠ならより新しい失敗の側、2 枠以上は確認 → ダウンロードの交互配分にし、要約の分類行は 0 件の分類を隠します。監査でブロックダイアログが別の待機ファイルのメタで説明する不具合・`beginInstall` の空のブロック状態行・残存整理の落とし穴を直しました。詳細：[CHANGELOG.md](CHANGELOG.md) · [v1.3.23 リリースノート](docs/releases/v1.3.23.md)
> **v1.3.22** — **TLS 専用の失敗分類チップと件数（`FILTER_TLS` · `TLS`） · 確認の次の行動を選択中の失敗分類優先に（`categoryNextAction` · `update_next_other`） · 選択中の分類チップ再タップで「すべて」に解除（`toggleSelection`） · [元に戻す] 確認ダイアログを画面再生成後も維持（`undoDialogKind` · `canUndo` · `dialogDismissHook`） · 監査修正** — 確認履歴の失敗分類は 6 キー、ダウンロード履歴は 10 キーになり、TLS（セキュア接続）失敗は「その他の失敗」と別にチップ・件数・ショートカット（`確認 · TLS 1` / `ダウンロード · TLS 1`）で数えます。失敗分類フィルター選択中はカードと更新ポップアップの次の行動がその分類の文を優先し、残りの「その他の失敗」にも専用の `update_next_other` が付きます。選択中の分類チップをもう一度押すと「すべて」に戻り、[元に戻す] 確認ダイアログは画面再生成後も残り、どの閉じ方でも `dialogDismissHook` が記憶を消します。監査で `categoryCountsLine` の未知の結果コードの窓・`filterShortcutLabel` の非分類ラベル・サマリーのショートカットが 5 件折りたたみを開かない不具合・ダウンロード undo の空履歴判定を直しました。詳細：[CHANGELOG.md](CHANGELOG.md) · [v1.3.22 リリースノート](docs/releases/v1.3.22.md)
> **v1.3.21** — **確認・ダウンロードのフィルター設定整理（`migrateStoredFilter` · `cleanUpdateFilterPrefs`） · 確認履歴 10 件のうち 6 件以上を最新 5 件に折りたたみ + [すべて表示]（`COLLAPSED_VISIBLE_RECORDS` 5 · `update_history_open`） · ダウンロード失敗行に `HTTP 503 (HTTP 5xx)` を併記 · TLS を「セキュア接続に失敗」に統一 · [記録の要約] 失敗分類ショートカットボタン（最大 2 個・全体 ≤6 ボタン、`visibleFailureClasses` · `filterShortcutLabel`） · 監査修正** — 起動時に `cleanUpdateFilterPrefs` が前後に空白のあるフィルター値を一度だけ移行し、破損・非文字列・不明な値を削除します。確認履歴は 6 件以上で最新 5 件に折りたたみ、HTTP 5xx は `HTTP 503 (HTTP 5xx)`、TLS は「セキュア接続に失敗」と表示し、[記録の要約] にカードフィルターへのショートカットボタンを追加しました。詳細：[CHANGELOG.md](CHANGELOG.md) · [v1.3.21 リリースノート](docs/releases/v1.3.21.md)
> **v1.3.20** — **確認履歴の失敗分類フィルターチップ（`HTTP 403` · `HTTP 5xx` · `タイムアウト` · `オフライン` · `その他の失敗`、`failureCategory` · `visibleCategoryFilters` · `effectiveFilter`） · 記録を消した直後の 1 回限り [元に戻す] · HTTP 5xx / TLS 専用の次の行動と再試行（`update_next_5xx` · `update_dl_next_5xx` · `update_dl_next_tls`） · ダウンロード履歴 10 件を 5 件に折りたたみ + [すべて表示]（`update_dl_history_open`） · ダウンロード詳細・インストールブロック・アップデートポップアップを `GlassDialogBox` · `CappedScrollView` + `dialogBoxCapPx` の下限予算に統合 · 400 文字分類監査修正** — 確認履歴のフィルターに 5 つの失敗分類チップが加わり、すべての失敗がちょうど 1 つの分類に入ります（`effectiveFilter` は消えた分類だけを全体に戻し、0 件の孤立チップは描画しません）。[診断を共有] ヘッダーに `確認失敗分類: …` 行、[記録要約] にフィルター状態と失敗分類の行が付きます。消去直後の [元に戻す] は 1 回だけ元の記録を復元し、HTTP 5xx・TLS の失敗には専用の次の行動、ダウンロード履歴 10 件は最新 5 件のみ折りたたんで [すべて表示] で展開、ダウンロード詳細・インストールブロック・アップデートポップアップは 85% 高さ予算と `dialogBoxCapPx` スクロール下限を共有します。詳細: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.20 リリースノート](releases/v1.3.20.md)
> **v1.3.19** — **インストール直前の互換性チェックがアーカイブを 1 回の読み取りで共有（`InstallArchive` · `InstallArchiveCache`） · 記録の上限 10 件（`MAX_RECORDS` 10 · 16,384 文字 · drop-oldest で古い記録から削除） · 確認履歴フィルターを再起動後も保持（`update_history_filter` · `cleanCheckFilterPref`） · [診断を共有] のヘッダーに失敗分類別件数と成功率推移の行（`ダウンロード失敗分類: … · 成功率の推移 …`） · 空の記録で復元されたフィルターの 0 件孤立チップを防止 · [記録要約] の本文スクロール上限（`GlassDialogBox` · `CappedScrollView`、画面高さの 85%）監査修正** — `installCompatibility` が `getPackageArchiveInfo` を 2 回読んでいたのを、`readPendingArchive` の 1 回の結果と `InstallArchiveCache` で共有します。確認・ダウンロード履歴は最新 10 件（JSON 16,384 文字、超えたら古いものから破棄）を保持し、旧 3/5 件の記録もそのまま読み込めます。確認フィルターは隣接アプリと同じ `update_history_filter` キーを使い、旧 `update_check_history_filter` は起動時に 1 回移行します。[履歴を消去] は全体に戻し、[診断を共有] も同じ規則に従います。共有ヘッダーにはダウンロード失敗分類の件数と成功率推移が 1 行加わり、0 件の分類チップは描画せず、[記録要約] は画面高さ 85% の予算内で本文がスクロールして 5 つのボタンを守ります。詳細: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.19 リリースノート](releases/v1.3.19.md)

> **v1.3.18** — **HTTP 5xx・その他の失敗フィルターチップ（`HTTP 5xx` · `その他の失敗`） · [記録要約] の成功率推移行（`成功率の推移 · 以前 2 件 50% → 最新 1 件 100%（上昇）`）と [確認履歴を消去] / [ダウンロード履歴を消去] のショートカット · 直近 4 秒ウィンドウの残り時間（`EtaWindow`、停止を反映） · 待機中 APK のアーカイブ 1 回読み取り + メタデータキャッシュ（`PendingMetaCache`）監査修正** — ダウンロードのフィルターチップを 9 個に拡張し、`failureClassOf` がすべての失敗を `HTTP 5xx`・`その他の失敗` まで必ず 1 つの分類に入れます。[記録要約] には確認・ダウンロードの成功率推移行と、記録のある側だけの消去ショートカット（件数確認ダイアログ付き）が付き、残り時間は直近 4 秒の平均速度で計算するため停止すると増えます。待機中 APK の署名指紋・一致状態・マニフェストメタは `getPackageArchiveInfo` 1 回の結果を共有し、パス・サイズ・更新時刻でキャッシュします。詳細: [CHANGELOG.md](CHANGELOG.md) · [v1.3.18 リリースノート](releases/v1.3.18.md)
> **v1.3.17** — **ダウンロード失敗分類別のフィルターチップ・件数バッジ（`HTTP 403` · `タイムアウト` · `チェックサム不一致` · `チェックサムファイル破損` · `保存容量不足`） · 最新の失敗だけに [再ダウンロード] · 記録画面の状態バックアップ（`update_records_open` · `update_download_history_filter`） · 成功詳細の署名キー行（`待機中 APK の署名キー · 408e290b…fd239d · 一致`） · 署名フィンガープリント/状態キャッシュの監査修正** — すべて/成功/失敗の 3 チップを失敗理由別に拡張し、`visibleFilters` は記録のある分類だけを表示、直近 3 件から消えた分類フィルターは `effectiveFilter` が「すべて」に戻します。選択フィルターだけで統計・件数を再計算し、空のフィルターは `HTTP 403の記録はありません` と表示します。[再ダウンロード] は最新の失敗記録にだけ付き、画面状態バックアップ JSON に記録の展開状態とダウンロードフィルターが入ります（38 キー）。成功詳細には待機中 APK の署名キー指紋と一致状態が 1 行追加され、パス・サイズ・更新時刻でキャッシュします。詳細: [CHANGELOG.md](CHANGELOG.md) · [v1.3.17 リリースノート](releases/v1.3.17.md)
> **v1.3.16** — **平均速度からの残り時間（`残り約 3 秒`）· `.sha256` ファイル自体の破損原因の細分化（`チェックサムファイル破損`）· ダウンロード件数 1 行 + すべて/成功/失敗フィルターチップ · 記録 3 件以上で折りたたみ（`[記録を表示]`/`[記録を折りたたむ]`）· `[ファイルを削除]` 確認ダイアログ · 統合 `[記録要約]` · NOFOLLOW/SHA キャッシュ監査修正** — Content-Length が分かるダウンロードは 1 秒を超えると進行行に平均速度からの残り時間を付け（1 秒未満・完了・chunked・1 時間超は省略）、公開されたチェックサムファイル自体が壊れている場合（len65 · name · two · empty · format）は「チェックサムファイル破損 · 原因: …」として別に記録します。ダウンロード履歴に `成功 1 · キャンセル 1 · 失敗 1 · …` の件数行と `すべて N · 成功 N · 失敗 N` のフィルターチップを追加し、確認・ダウンロード履歴が両方 3 件以上なら `確認 N 件(成功率 P%) · ダウンロード N 件(成功率 P%)` の 1 行に折りたたみます。`[ファイルを削除]` はファイル名・十進サイズ・SHA-256 先頭 12 桁の確認ダイアログを先に表示し、統合 `[記録要約]` で `[コピー]`・`[共有]` を提供します。待機 APK の読み取りはすべて NOFOLLOW にし、SHA-256 をキャッシュします。詳細：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.16 リリースノート](releases/v1.3.16.md)
> **v1.3.15** — **待機 APK の詳細 + [ファイルを削除] · API ダイジェスト不一致 / チェックサム不一致の区別 · chunked ダウンロードの十進サイズ表示 · 整数リテラル監査修正** — 検証済みの待機 APK が残っているときは成功行もタップでき、ダウンロード成功の詳細（ダウンロード済みのアップデートファイル · 名前 · サイズ · SHA-256 先頭）を開きます。待機カードと詳細ダイアログの [ファイルを削除] で待機ファイルを削除します（シンボリックリンクはリンクのみ削除、ディレクトリは保持）。API ダイジェストと公開 .sha256 ファイルが異なれば API ダイジェスト不一致（API ダイジェスト … · チェックサム …）、ダウンロードしたファイルのハッシュが異なればチェックサム不一致（SHA 期待 … · 実際 …）と表示します。Content-Length のない chunked ダウンロードは 0% ではなく受信済みの十進サイズ（KB/MB、開始時 0 B）を表示します。DownloadHistory.wholeElapsed は指数表記（1e3）を拒否し、空の時刻では行を作りません。詳細：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.15 リリースノート](releases/v1.3.15.md)
> **v1.3.14** — **ダウンロード統計 1 行（`直近 3 件中 成功 1 件（33%）· 平均 189 ms`）· 失敗詳細の [コピー] + 失敗行の長押しコピー · 長い理由の ScrollView · SHA 先頭要約 · キャンセル/履歴ロックの監査修正** — ダウンロード履歴の見出しの下に直近 3 件の成功率と平均所要 ms を 1 行で表示し、診断レポートにも載せます。すべての失敗詳細ダイアログに [コピー] ボタンを、失敗行には長押しコピー（TalkBack の案内付き）を付け、長い理由は高さを制限した ScrollView でスクロールします。チェックサム失敗には `SHA 期待 01234567… · 実際 fedcba98…` の先頭要約を表示し、UPDATE_CANCEL_LOCK / UPDATE_DOWNLOAD_HISTORY_LOCK でキャンセル・完了・履歴消去の競合を防ぎます。詳細: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.14 リリースノート](releases/v1.3.14.md)
> **v1.3.13** — **ダウンロード失敗の詳細ダイアログ · [再ダウンロード] · 所要 ms · TalkBack の進行ライブ通知 · 監査修正** — 失敗したダウンロード履歴の行（48 dp）をタップすると、トークンを隠した完全な理由（最大 200 文字）・単調時計で測った所要 `ms`・時刻・次の行動を表示する詳細ダイアログが開き、再試行可能な失敗には [再ダウンロード] の近道を付けます。TalkBack が進行行を読むのは 10% / 1 MB の区切りごと（再試行・検証・キャンセルは即時）で、再試行時はプログレスバーを 0% に戻して「再試行 1/2」案内を保ちます。詳細：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.13 リリースノート](releases/v1.3.13.md)
> **v1.3.12** — **アコーディオンのヘルプ `?` → 円形アウトライン `ⓘ` アイコン · ヘッダー行全体（矢印含む）タップで開閉 · 横プログレスバー · 直近 3 件のダウンロード履歴 + [履歴を消去] · 監査修正** — セクション見出しの文字だけの `?` を円形アウトラインの `ⓘ` アイコン（開くと `×` + 選択円背景）に置き換え、48 dp のヘッダー行全体（タイトル・余白・`>`/`▾` 矢印）のどこをタップしても開閉するようにしました（ⓘ ボタンだけがヘルプを切り替えます）。更新 APK のダウンロード中は進行行の下に単色の横プログレスバーが 0〜100% で進み（総量不明なら流れるバー、キャンセル・完了・失敗で非表示）、直近 3 件のダウンロード結果（成功・キャンセル・失敗 · 時刻 · ファイル · 理由）をカードと診断レポートに記録し、[履歴を消去] で消せます。監査修正：遅いキャンセルでインストーラーを開かない（`CANCEL_TOO_LATE`）、結果配信中はキャンセル無視、キャンセル中の再試行文言の上書き防止、旧 `Bearer ******` マスクの正規化。詳細：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.12 リリースノート](releases/v1.3.12.md)
> **v1.3.11** — **ダウンロード進行率（%）表示（`ダウンロード中 45% · 273 KB / 606 KB`）· フィルター別統計 1 行（`成功率 67% · 平均 412 ms`）· 診断レポート拡張（最後のダウンロード結果 · フィルター統計 · 折りたたみ状態）· 監査修正** — 更新 APK のダウンロード中、進行行が `Content-Length` からの百分率と受信済み/全体サイズ（十進 `KB`/`MB`、総長が無ければ受信バイトのみ）を表示し、再試行時は `再試行 1/2 · ダウンロード中 …` と続きます（64 KB・整数パーセントで間引き、キャンセル中は `ダウンロードをキャンセル中…` を優先）。カード・ポップアップ・診断レポートに選択フィルターの成功率と平均時間（ms）が付き、診断レポートに最後のダウンロード結果・フィルター統計・折りたたみ状態が加わりました。ポップアップの履歴は 3 件以上で最新 1 件に折りたたまれ、展開できます。監査修正：ワーカー開始前の [ダウンロードをキャンセル] が失われる競合、再試行·検証コールバックが再生成前の画面に届く競合、キャンセル後の再描画・遅れた進行コールバックが百分率を戻す経路、履歴を消去しても折りたたみ状態が残る問題を修正。詳細：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.11 リリースノート](releases/v1.3.11.md)
> **v1.3.10** — **画面（アコーディオン）状態のバックアップ/復元 JSON · ダウンロード全体 3 分予算 · 失敗理由のトークン遮蔽（冪等）· `タイムアウト（16秒予算）` ラベル · [診断を共有] の題名・冒頭テンプレート · 監査修正** — 設定ページ最下部のカードで、17 セクションのアコーディオンの開閉・ヘルプ状態と、ポップアップの確認履歴の折りたたみ・フィルター選択を JSON としてコピーし、貼り付けて復元します（不明なキーは復元時に破棄）。ダウンロードは再試行・本文読み取り・リダイレクトの各ホップで 3 分の予算を共有し、失敗理由は保存・表示の前に GitHub トークン・`Authorization` ヘッダー・URL 認証情報・秘密クエリパラメーターを遮蔽します。タイムアウト理由は `タイムアウト（16秒予算）` と表示し、[診断を共有] は題名 `PadFont v1.3.10 診断` と `選択フィルター: … · 確認の要約: …` の冒頭行を付けます。空の履歴を描画すると復元したフィルターが消える不具合や、4 文字未満のヘッダー認証情報が遮蔽されない問題も修正しました。詳細：[CHANGELOG.md](../CHANGELOG.md) · [v1.3.10 リリースノート](releases/v1.3.10.md)
> **v1.3.9** — **更新確認履歴を 5 件に拡張 · 件数付きフィルターチップ（すべて 5 · 成功 3 · 失敗 2）· 直近の成功率 1 行 · 確認の所要時間（ms）· ダウンロード再試行の進行案内（「再試行 1/2」）と [ダウンロードをキャンセル] · ポップアップの折りたたみ「確認履歴の詳細」と [診断を共有]・[履歴を消去]** — 確認履歴を 3 件から 5 件に増やし、各行に確認にかかった時間（ミリ秒）を並べて表示します。更新カードには件数付きのすべて/成功/失敗フィルターチップと直近 5 件の成功率 1 行が付き、ダウンロードが一時的な失敗で再試行するときは「再試行 1/2」を表示し、[ダウンロードをキャンセル] がワーカースレッドを中断してすぐ停止します（`.part` は残りません）。更新ポップアップでは折りたたみ「確認履歴の詳細」の下に、カードと同じ [診断を共有] と [履歴を消去]（確認ダイアログ）を置きました。監査修正：HTTP ステータスの単語境界判定、確認予算の時計引き算オーバーフロー対策、未捕捉 `Error` 時の `.part` 整理、リダイレクト経路の接続解放を常に実施。詳細: [CHANGELOG.md](../CHANGELOG.md) · [v1.3.9 リリースノート](releases/v1.3.9.md)

> 旧版と署名が一致しない場合は、標準フォントに戻してソフト再起動してからアンインストールしてください。アプリのデータは消去されます。再インストール後に KernelSU の権限を再度許可してください。

## 準備するもの（公式リンクのみ）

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

## 手動インストール・ステップごとの手順（初心者向け）

同じ内容はアプリ内 **ガイド（`GUIDE`）** タブにも 6 言語で入っています。

<div align="left">

1. **開発者オプション・USB（またはワイヤレス）デバッグ** — 設定 → デバイス情報 → `ビルド番号` を 7 回タップ → 開発者オプション → **USB デバッグ** をオン。PC とケーブルで接続するか、同じ Wi-Fi でワイヤレスデバッグをオンにします。（PC のワンクリックインストールを使う場合は必須）
2. **Shizuku・KernelSU v3.3.1・Shark-en v2.6.1 をインストール** — 上の準備表のリンクまたは PC のワンクリックインストールを使います。タブレット画面に ColorOS のセキュリティ警告（提供元不明のアプリなど）やスライド認証が出たら、画面でそのまま通してください。KernelSU は必ず **v3.3.1**、Shark-en は **v2.6.1** 固定です。
3. **Shizuku 起動 + Shark-en [One-click root]** — ワイヤレスデバッグ（または PC ADB）で Shizuku を起動し `authorized` にします。Shark-en で Shizuku（`authorized`）を確認し、`Root manager` を **KernelSU** にして **[One-click root]** → ログに `DONE` と出れば成功。失敗したら同じ起動中に連打せず、再起動後に一度だけ再試行してください。
4. **KernelSU で PadFont を許可** — KernelSU マネージャー → **[スーパーユーザー]** タブ → PadFont を許可。PadFont に戻り上部の **[再確認]** →「一時 root(su) 接続済み」を確認。
5. **PadFont でフォントを選んで適用** — `FONT` カードで `.ttf`/`.otf` を選び、適用範囲（`韓国語 + 英語` / `韓国語のみ` / `英語のみ`）を選んで **[フォントを適用]**。
6. **ソフトリブート** — **[ソフトリブート]** を押すと 10〜20 秒後にシステム全体へ反映。**通常の再起動は禁止！**

</div>

> 参考原文: [OPPO Pad Mini · Circle to Search — dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504)（OPD2515 · ColorOS 17.0.1.201 CN。原文は Ember/CTS 向けで Zygisk Next・Vector・Ember のインストールを含みますが、**PadFont には不要**です。）

## 注意事項・よくある質問

<div align="left">

- **Q. KernelSU を最新版に更新してもいいですか？** — だめです。v3.3.2 以上はカーネル LKM とバージョンが合わず、ソフトリブートが効かなくなることがあります。**v3.3.1 のまま**にしてください。
- **Q. うっかり完全再起動しました。** — Shark-en で一時 root → KernelSU で PadFont を許可 → **[保存済みフォントを再適用]** → **[ソフトリブート]**。アプリと設定はそのまま残ります。
- **Q. フォントの表示がおかしい、または適用されません。** — **[純正に復元]** → **[ソフトリブート]** ですぐ戻せます。韓国語グリフのないフォントで韓国語範囲を適用すると `□□□` になるため、アプリが警告してボタンをロックします。
- **Q. Shark-en [One-click root] が失敗します。** — 同じ起動中に連打せず、再起動後に一度だけ再試行し、Shizuku が `authorized` か確認し直してください。
- **Q. Google Play・Chrome・Gmail の中の文字が変わらないのはなぜ？** — これらのアプリは独自のダウンロードフォント（`FontsProvider`）を使い、システムフォントを通らないためです（正常な動作）。
- **Q. Ember がすでに入っていても大丈夫ですか？** — はい。PadFont は `/data/adb/padfont/` だけを使い、Ember（`/data/adb/oppopilot/`）とは混ざりません。ただ両方を同時に適用する必要はありません。
- **Q. PadFont は Breeno やデフォルト アシスタント、safecenter の設定も変えますか？** — **いいえ。** PadFont はシステムフォントだけを変更します。Breeno の無効化、デフォルト アシスタントの変更、`safecenter_system_optimization` の修正は一切行いません（それは PadCTS の役割です）。
- **Q. 準備ボタンを押してもアプリ内でダウンロードされないのですか？** — 準備ボタンはブラウザで公式ページを開くだけです（開けない場合はリンクをコピー）。`INTERNET` は**設定タブのアプリ内アップデート**（GitHub 公式リリースの確認＋APK ダウンロード）にだけ使い、ダウンロードした APK は **SHA-256** が一致したときだけインストール画面へ渡します。

</div>

<details>
<summary>設定 · Windows</summary>

### Windows PowerShell（推奨）

<div align="left">

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex
```

</div>

### コマンド プロンプト（CMD）

<div align="left">

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex"
```

</div>

PowerShell（または CMD）を開いて上の 1 行を貼り付け、Enter を押します。スクリプトの流れ:

<div align="left">

1. **リリース確認** — KernelSU **v3.3.1**（固定）、Shizuku（最新）、Shark-en **v2.6.1**（タグ固定）、PadFont（最新・プレリリース含む）、`-InstallPadCTS` で PadCTS も。
2. **ADB 準備** — `adb` がなければ **Google 公式 Platform Tools** zip を `%LOCALAPPDATA%\PadTools\platform-tools` に自動ダウンロード・展開。
3. **端末確認とインストール** — `adb devices` で許可済みの USB デバッグ端末を待ち（`unauthorized` ならタブレットの許可ポップアップを案内）、`adb install -r` でインストール。
4. **Google Play を自動で開く** — Shizuku のインストールに失敗し、タブレットに Google Play（`com.android.vending`）がある場合は `am start -a android.intent.action.VIEW -d market://details?id=moe.shizuku.privileged.api -p com.android.vending` でタブレットに **Shizuku の Play ページをすぐ開きます**（`-UsePlayStore` なら最初からこの方法）。
5. **最終チェック表** — インストール済みパッケージを確認し、`PASS / FAIL / SKIP / UNKNOWN` 表（adb・端末接続・KernelSU v3.3.1・Shizuku・Shark-en v2.6.1・PadFont・PadCTS）と `PASS n / FAIL n / SKIP n / UNKNOWN n` の集計を表示。
6. **次のステップ** — タブレットで直接押す 3 ステップを案内。

</div>

### 出力言語（`-Lang`）

案内・警告・エラー・チェック表の項目と状態はすべて **6 言語（ko · en · zh · ja · ru · th）** で出力されます。`-Lang` を省略すると PC の UI 言語（`Get-UICulture`）を自動検出し、6 言語以外は English にフォールバックします。

<div align="left">

```powershell
# 日本語で固定（ほか: -Lang ko | en | zh | ru | th、既定: -Lang auto）
iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -Lang ja"
```

</div>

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

<div align="left">

1. USB デバッグ許可ポップアップ → **許可**
2. **Shizuku** を起動（ワイヤレスデバッグまたは PC ADB）して `authorized` にする
3. **Shark-en** の `Root manager: KernelSU` → **[One-click root]** → ログに `DONE`（失敗したら連打せず、再起動後に一度だけ再試行）
4. KernelSU **[スーパーユーザー]** で PadFont を許可 → PadFont でフォント適用 → **[ソフトリブート]**

</div>

### 署名の競合

`INSTALL_FAILED_UPDATE_INCOMPATIBLE` は、署名の異なる（または新しいバージョンの）同じアプリが既に入っている場合に出ます。一度削除してから再実行してください。

<div align="left">

```powershell
adb uninstall me.weishu.kernelsu         # KernelSU
adb uninstall moe.shizuku.privileged.api # Shizuku
adb uninstall dev.warage.padfont         # PadFont
adb uninstall dev.warage.padcts          # PadCTS（入れた場合）
```

</div>

</details>

## 注意事項

<div align="left">

- **通常の再起動は禁止** — 完全再起動で一時 root が解除され、純正フォントに戻ります。壊れても完全再起動 1 回で必ず復帰します。
- **独自フォントを使うアプリ** — Google Play、Chrome、Gmail などは `FontsProvider` を使うため、アプリ内の文字は変わらないことがあります。
- **フォントの制限** — 単一の `.ttf` / `.otf`、最大 48MB。`.ttc` は非対応です。
- **SELinux** — Enforcing でも動作します（マウント前に `system_file` へ `chcon`）。Permissive/Disabled では警告を表示します。
- **Ember と競合しません** — PadFont は `/data/adb/padfont/` と `/data/adb/post-fs-data.d/padfont.sh` のみを使います。
- **ライセンス** — GPL-3.0-only。[`wolfdate25/ember`](https://github.com/wolfdate25/ember) を参考にしています。[THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) を参照。

</div>

## 実機で検証済み

<div align="left">

- **OPD2515 · ColorOS 17 実機**: フォント適用＋ソフトリブートの成功を確認しました（v0.2.10 の EBUSY 修正を含む）— 正式版 v1.0.0 の根拠です。
- **未検証のまま**: 実機でのアプリ内アップデート（ダウンロード・SHA-256 検証・「提供元不明のアプリ」案内・インストール画面）、Windows PowerShell 5.1 / 7 での `tools/setup-windows.ps1` 実実行（ビルド環境に `pwsh` なし）、ガイドボタンのブラウザ起動・クリップボードコピー、実機での 6 言語の文字幅と折り返し、エミュレーター UI スモーク（ローカルに `/dev/kvm` なし）。
- **変更履歴**: 全履歴は [CHANGELOG.md](../CHANGELOG.md)、v1.0.0 のリリースノートは [docs/releases/v1.0.0.md](releases/v1.0.0.md)。

</div>

<details>
<summary>関連リンク</summary>

[CHANGELOG.md](CHANGELOG.md)

</details>

</div>
