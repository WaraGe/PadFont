<#
.SYNOPSIS
  PadFont one-click Windows setup (Windows PowerShell 5.1+). Output in ko / en / zh / ja / ru / th.

.NOTES
  Deliberately has no #requires line: the documented option form
  iex "& { $(irm <url>) } -Lang ko" wraps this file in a scriptblock, where #requires is not allowed.

.DESCRIPTION
  Windows PowerShell (paste and press Enter):
      irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex

  Command Prompt (CMD):
      powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex"

  Force an output language (default: follow the PC UI language, anything else -> en):
      iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -Lang ko"

  What it does
    1. Resolves the release downloads: KernelSU v3.3.1 (pinned), Shizuku (latest),
       Shark-en (pinned v2.6.1), PadFont (newest release, prereleases included),
       plus PadCTS with -InstallPadCTS.
    2. Finds adb; if it is missing, downloads Google's official Platform Tools for Windows
       (https://dl.google.com/android/repository/platform-tools-latest-windows.zip) into
       %LOCALAPPDATA%\PadTools\platform-tools.
    3. Waits for an authorized USB-debugging device and installs the APKs with `adb install -r`.
       Pass any ColorOS security warning or slide verification on the tablet screen.
       If Shizuku cannot be installed and Google Play exists on the tablet, the Shizuku Play
       page is opened on the tablet with
         am start -a android.intent.action.VIEW -d market://details?id=<package> -p com.android.vending
       With -UsePlayStore this is done instead of the GitHub download.
    4. Verifies the installed packages and prints a PASS / FAIL / SKIP / UNKNOWN summary table.
    5. Prints the three steps that must be tapped on the tablet itself.

  Safety
    PadFont only changes system fonts. This script never disables Breeno, never changes the
    default assistant and never edits safecenter_system_optimization (that is PadCTS's job).

  Options (pass them with: iex "& { $(irm <url>) } -Option")
    -Lang auto|ko|en|zh|ja|ru|th  output language (default: auto = PC UI language, else en)
    -InstallPadCTS  also install PadCTS (https://github.com/WaraGe/PadCTS)
    -SkipKernelSU   do not install KernelSU v3.3.1
    -SkipShizuku    do not install / open Shizuku
    -SkipShark      do not install Shark-en (v2.6.1)
    -IncludeShark   explicitly include Shark-en (already included by default)
    -UsePlayStore   open Shizuku's Google Play page on the tablet instead of installing its APK
    -DryRun         only show which release/asset would be installed; nothing is downloaded

  Packages: KernelSU (me.weishu.kernelsu), Shizuku (moe.shizuku.privileged.api),
  Shark-en (com.shark.kty), PadFont (dev.warage.padfont), PadCTS (dev.warage.padcts, optional).
  The script only writes into %TEMP% and %LOCALAPPDATA%\PadTools and talks to the tablet via adb.
#>

[CmdletBinding()]
param(
    [string]$Lang = 'auto',
    [switch]$InstallPadCTS,
    [switch]$SkipKernelSU,
    [switch]$SkipShizuku,
    [switch]$SkipShark,
    [switch]$IncludeShark,
    [switch]$UsePlayStore,
    [switch]$DryRun
)

& {
    $ErrorActionPreference = 'Stop'
    $ProgressPreference = 'SilentlyContinue'
    try {
        [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
    } catch {
        # PowerShell 7 / .NET Core already defaults to TLS 1.2.
    }

    $PlatformToolsUrl = 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip'
    $RepoUrl = 'https://github.com/WaraGe/PadFont'
    $PadCtsUrl = 'https://github.com/WaraGe/PadCTS'
    $PlayStoreUrlPrefix = 'https://play.google.com/store/apps/details?id='
    $TempDir = Join-Path $env:TEMP ('padfont-setup-' + [Guid]::NewGuid().ToString('N').Substring(0, 8))

    # ---- Output language: -Lang, else the PC UI language, unknown -> en ----
    function Resolve-Lang([string]$Requested) {
        $r = ([string]$Requested).Trim().ToLowerInvariant()
        if ($r -ne '' -and $r -ne 'auto') {
            if ($r -match '^zh') { return 'zh' }
            if ($r -match '^ko') { return 'ko' }
            if ($r -match '^en') { return 'en' }
            if ($r -match '^ja') { return 'ja' }
            if ($r -match '^ru') { return 'ru' }
            if ($r -match '^th') { return 'th' }
            return 'en'
        }
        $tag = ''
        try {
            $uic = Get-UICulture -ErrorAction Stop
            $tag = [string]$uic.TwoLetterISOLanguageName
        } catch {
        }
        if ($tag -eq '') { try { $tag = [string]$PSUICulture } catch { } }
        if ($tag -eq '') { try { $tag = [string]$PSCulture } catch { } }
        if ($tag -eq '') { try { $tag = [string][System.Globalization.CultureInfo]::CurrentUICulture.TwoLetterISOLanguageName } catch { } }
        $tag = $tag.ToLowerInvariant()
        if ($tag -match '^zh') { return 'zh' }
        if ($tag -match '^ko') { return 'ko' }
        if ($tag -match '^en') { return 'en' }
        if ($tag -match '^ja') { return 'ja' }
        if ($tag -match '^ru') { return 'ru' }
        if ($tag -match '^th') { return 'th' }
        return 'en'
    }

    $requestedLang = ([string]$Lang).Trim().ToLowerInvariant()
    $UiLang = Resolve-Lang $Lang

    # ---- Localized messages: ko / en / zh / ja / ru / th ----
    $TXT = @{
        ko = @{
            'banner_title' = "PadFont Windows 원클릭 설치"
            'banner_sub' = "연결된 태블릿에 KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont를 설치합니다."
            'banner_lang_auto' = "언어: {0} (PC 언어 자동 감지)"
            'banner_lang_forced' = "언어: {0} (-Lang)"
            'banner_lang_tip' = "다른 언어로 보려면 -Lang ko|en|zh|ja|ru|th 를 붙이세요."
            'head_resolve' = "1/4 다운로드할 릴리스 확인"
            'head_adb' = "2/4 ADB 준비"
            'head_install' = "3/4 다운로드 및 설치"
            'head_playstore' = "Google Play로 열기"
            'head_check' = "4/4 태블릿 설치 상태 확인"
            'head_summary' = "최종 점검표"
            'head_next' = "다음 단계: 태블릿에서 직접 할 3단계"
            'ok_resolved' = "{0} -> {1} ({2})"
            'bad_resolve' = "{0}: {1}"
            'note_manual' = "직접 받으려면: {0}"
            'bad_unresolved' = "일부 다운로드를 확인하지 못했습니다(위 메시지 참고). 네트워크를 확인한 뒤 다시 실행하세요."
            'dryrun_head' = "-DryRun 미리보기: 아무것도 다운로드·설치하지 않았습니다."
            'dryrun_file' = "file : {0}"
            'dryrun_url' = "url  : {0}"
            'dryrun_pkg' = "pkg  : {0}"
            'dryrun_skip' = "-DryRun에서는 adb와 기기 연결 확인을 건너뜁니다."
            'step_dl_pt' = "Google 공식 Platform Tools(adb) 다운로드: {0}"
            'ok_adb_installed' = "ADB 설치됨: {0}"
            'ok_adb_found' = "ADB 확인됨: {0}"
            'err_pt_noexe' = "압축을 풀었지만 adb.exe를 찾지 못했습니다: {0}"
            'step_wait_device' = "태블릿을 기다리는 중입니다. USB 디버깅을 켜고 USB 케이블로 연결하세요."
            'step_wait_tip' = "참고: `"adb devices`" 를 실행하면 기기 상태(device / unauthorized)를 볼 수 있어요."
            'note_unauthorized' = "아직 태블릿이 승인되지 않았어요. 태블릿에 뜬 [USB 디버깅 허용] 팝업을 눌러 주세요."
            'note_offline' = "기기가 offline 상태예요. USB 케이블을 다시 연결하거나 태블릿에서 USB 디버깅을 껐다 켜 보세요."
            'note_multiple' = "승인된 기기가 여러 대 연결되어 있어요 ({0}). 첫 번째 기기({1})에 설치합니다. 다른 기기에 설치하려면 하나만 연결하세요."
            'bad_nodevice' = "승인된 기기를 찾지 못했습니다."
            'bad_nodevice_hint' = "태블릿에서 USB 디버깅을 켜고 [USB 디버깅 허용] 팝업을 승인한 뒤 다시 실행하세요."
            'note_devopts' = "경로: 설정 > 휴대전화 정보 > 빌드 번호 7번 탭 > 개발자 옵션 > USB 디버깅 | 글로벌롬에서 Shizuku가 'Permission limited'로 실패하거나 ADB 권한 부여가 거부되면 개발자 옵션 → '권한 모니터링 사용 안 함'을 켜세요. ColorOS 16.0.7+ 글로벌롬은 이름이 'Disable system optimization'으로 바뀌고 숨겨져 있을 수 있으니, 시스템 언어를 English로 바꿔 설정 검색에서 찾아 켜고('Turn on anyway') 언어를 되돌리세요."
            'ok_device' = "기기 연결됨: {0}"
            'step_downloading' = "다운로드 중: {0} ({1})"
            'err_small' = "내려받은 파일이 너무 작습니다 ({0} 바이트)"
            'step_installing' = "설치 중: {0} ({1} MB)"
            'ok_installed' = "설치 완료: {0} {1}"
            'note_conflict' = "{0}: 서명이 다른 기존 앱(또는 더 높은 버전)이 이미 설치되어 있어요."
            'note_conflict_pkg' = "기존 앱을 한 번 삭제한 뒤 다시 실행하세요:  adb uninstall {0}"
            'note_conflict_nopkg' = "태블릿에서 기존 Shark-en 앱을 삭제한 뒤 다시 실행하세요."
            'bad_installfail' = "{0}: 설치 실패: {1}"
            'note_playstore_choice' = "-UsePlayStore: {0}는 APK 대신 태블릿의 Google Play 페이지를 엽니다."
            'step_playstore_open' = "태블릿에서 Google Play 열기: {0}"
            'ok_playstore_opened' = "태블릿에서 Google Play로 {0} 열었어요. 태블릿에서 설치 버튼을 누르세요."
            'note_playstore_noapp' = "태블릿에 Google Play(com.android.vending)가 없어서 {0}의 Play 스토어 페이지를 열 수 없어요."
            'note_playstore_failed' = "태블릿에서 Google Play를 열지 못했어요. 직접 열어 보세요: {0}"
            'note_playstore_fallback' = "{0} 설치에 실패해서 태블릿의 Google Play 페이지를 대신 열었어요."
            'note_playstore_manual' = "Google Play에서 설치: {0}"
            'table_allok' = "모든 점검을 통과했어요. 아래 3단계를 태블릿에서 이어서 하세요."
            'table_somefailed' = "확인이 필요한 항목이 있어요(위 FAIL / UNKNOWN 참고)."
            'item_adb' = "adb (PC 도구)"
            'item_device' = "태블릿 연결 (USB 디버깅)"
            'item_kernelsu' = "KernelSU v3.3.1"
            'item_shizuku' = "Shizuku"
            'item_shark' = "Shark-en v2.6.1"
            'item_padfont' = "PadFont"
            'item_padcts' = "PadCTS"
            'detail_installed' = "설치됨: {0} {1}"
            'detail_not_installed' = "태블릿에 설치되어 있지 않음"
            'detail_skipped_option' = "건너뜀 (-{0})"
            'detail_skipped_playstore' = "태블릿 Google Play에서 설치 중"
            'detail_unknown' = "태블릿의 패키지 목록을 읽지 못했어요"
            'detail_kernelsu_wrong' = "설치됨: {0} — v3.3.1이어야 해요"
            'detail_device_ok' = "{0} (승인됨)"
            'detail_device_none' = "승인된 기기 없음"
            'next_1' = "1. Shizuku를 열어 무선 디버깅(또는 PC ADB)으로 실행하고 authorized 상태로 만드세요. 글로벌롬에서 Shizuku가 'Permission limited'로 실패하거나 ADB 권한 부여가 거부되면 개발자 옵션 → '권한 모니터링 사용 안 함'을 켜세요. ColorOS 16.0.7+ 글로벌롬은 이름이 'Disable system optimization'으로 바뀌고 숨겨져 있을 수 있으니, 시스템 언어를 English로 바꿔 설정 검색에서 찾아 켜고('Turn on anyway') 언어를 되돌리세요."
            'next_2' = "2. Shark-en v2.6.1에서 Shizuku 연결(authorized) 확인 -> Root manager를 KernelSU로 -> [One-click root] -> 로그에 DONE이 뜨면 성공.`n   실패하면 같은 부팅에서 연타하지 말고, 재부팅 후 한 번만 다시 시도하세요."
            'next_3' = "3. KernelSU 매니저 [슈퍼유저]에서 PadFont 허용 -> PadFont에서 폰트 선택 > [폰트 적용] > [소프트 리부팅].`n   일반 재부팅은 임시 루팅과 폰트를 풀리게 하니 쓰지 마세요.`n   글로벌롬에서 Shizuku가 'Permission limited'로 실패하거나 ADB 권한 부여가 거부되면 개발자 옵션 → '권한 모니터링 사용 안 함'을 켜세요 (ColorOS 16.0.7+ 글로벌롬: 'Disable system optimization', 숨김 시 시스템 언어 English → 설정 검색 → 'Turn on anyway' → 언어 되돌리기)."
            'note_coloros_pass' = "설치 중 ColorOS 보안 경고나 슬라이드 인증이 태블릿 화면에 뜨면 그대로 통과해 주세요."
            'tip_kernelsu' = "팁: KernelSU는 v3.3.1을 유지하세요. v3.3.2 이상은 소프트 리부팅이 안 될 수 있어요."
            'tip_scope' = "PadFont는 시스템 폰트만 바꿔요. Breeno 비활성화, 기본 어시스턴트 변경, safecenter_system_optimization 수정은 절대 하지 않아요(그건 PadCTS의 역할이에요)."
            'tip_readme' = "README: {0}"
            'tip_release' = "PadFont 릴리스: {0}"
            'tip_padcts' = "PadCTS(짝꿍 앱): {0}"
            'tip_playstore' = "Google Play(Shizuku): {0}"
            'tip_playstore_in' = "빠른 설치: Google Play에서 Shizuku 설치 / 또는 -UsePlayStore 옵션"
            'err_no_release' = "APK가 있는 릴리스를 찾지 못했어요"
            'err_no_apk' = "릴리스 {0}에 .apk 파일이 없어요"
        }
        en = @{
            'banner_title' = "PadFont Windows one-click setup"
            'banner_sub' = "Installs KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont on the connected tablet."
            'banner_lang_auto' = "Language: {0} (auto-detected from the PC)"
            'banner_lang_forced' = "Language: {0} (-Lang)"
            'banner_lang_tip' = "Add -Lang ko|en|zh|ja|ru|th to force another language."
            'head_resolve' = "1/4 Resolving release downloads"
            'head_adb' = "2/4 Preparing ADB"
            'head_install' = "3/4 Downloading and installing"
            'head_playstore' = "Opening Google Play on the tablet"
            'head_check' = "4/4 Checking what is on the tablet"
            'head_summary' = "Setup summary"
            'head_next' = "Next: 3 steps to tap on the tablet"
            'ok_resolved' = "{0} -> {1} ({2})"
            'bad_resolve' = "{0}: {1}"
            'note_manual' = "Download it manually from: {0}"
            'bad_unresolved' = "Some downloads could not be resolved (see above). Check your network and run again."
            'dryrun_head' = "Dry run (-DryRun) - nothing was downloaded or installed."
            'dryrun_file' = "file : {0}"
            'dryrun_url' = "url  : {0}"
            'dryrun_pkg' = "pkg  : {0}"
            'dryrun_skip' = "adb and device checks are skipped in -DryRun."
            'step_dl_pt' = "Downloading Google Platform Tools (adb): {0}"
            'ok_adb_installed' = "ADB installed: {0}"
            'ok_adb_found' = "ADB found: {0}"
            'err_pt_noexe' = "adb.exe was not found after extracting {0}"
            'step_wait_device' = "Waiting for the tablet. Enable USB debugging and connect the USB cable."
            'step_wait_tip' = "Tip: `"adb devices`" shows the device state (device / unauthorized)."
            'note_unauthorized' = "The tablet is not authorized yet. Tap `"Allow USB debugging`" on the tablet popup."
            'note_offline' = "A device is offline. Reconnect the USB cable or toggle USB debugging on the tablet."
            'note_multiple' = "More than one authorized device is connected ({0}). Installing on the first one ({1}). Connect only the tablet you want to install on."
            'bad_nodevice' = "No authorized device was found."
            'bad_nodevice_hint' = "Turn on USB debugging on the tablet, allow the `"Allow USB debugging`" popup, then run this again."
            'note_devopts' = "Path: Settings > About device > tap Build number 7 times > Developer options > USB debugging | On the global ROM, if Shizuku fails with 'Permission limited' or the ADB permission grant is refused, turn on Developer options → 'Disable permission monitoring'. On ColorOS 16.0.7+ global ROM it may be renamed to 'Disable system optimization' and hidden: switch the system language to English, find it in Settings search, turn it on with 'Turn on anyway', then switch back."
            'ok_device' = "Device connected: {0}"
            'step_downloading' = "Downloading {0} ({1})"
            'err_small' = "the downloaded file is too small ({0} bytes)"
            'step_installing' = "Installing {0} ({1} MB)"
            'ok_installed' = "Installed {0} {1}"
            'note_conflict' = "{0}: an older app with a different signature (or a newer version) is already installed."
            'note_conflict_pkg' = "Remove the old app once, then run this command again:  adb uninstall {0}"
            'note_conflict_nopkg' = "Uninstall the old Shark-en app on the tablet, then run this command again."
            'bad_installfail' = "{0}: install failed: {1}"
            'note_playstore_choice' = "-UsePlayStore: {0} will be opened in Google Play on the tablet instead of installing the APK."
            'step_playstore_open' = "Opening Google Play on the tablet: {0}"
            'ok_playstore_opened' = "Opened Google Play for {0} on the tablet. Tap Install on the tablet."
            'note_playstore_noapp' = "Google Play (com.android.vending) is not installed on the tablet, so the Play page for {0} could not be opened."
            'note_playstore_failed' = "Could not open Google Play on the tablet. Open it manually: {0}"
            'note_playstore_fallback' = "Installing {0} from GitHub failed, so its Google Play page was opened on the tablet instead."
            'note_playstore_manual' = "Install from Google Play: {0}"
            'table_allok' = "All checks passed. Continue with the 3 steps on the tablet below."
            'table_somefailed' = "Some checks need attention (see FAIL / UNKNOWN above)."
            'item_adb' = "adb (PC tool)"
            'item_device' = "Tablet connection (USB debugging)"
            'item_kernelsu' = "KernelSU v3.3.1"
            'item_shizuku' = "Shizuku"
            'item_shark' = "Shark-en v2.6.1"
            'item_padfont' = "PadFont"
            'item_padcts' = "PadCTS"
            'detail_installed' = "installed: {0} {1}"
            'detail_not_installed' = "not installed on the tablet"
            'detail_skipped_option' = "skipped (-{0})"
            'detail_skipped_playstore' = "opened in Google Play on the tablet"
            'detail_unknown' = "could not read the package list from the tablet"
            'detail_kernelsu_wrong' = "installed: {0} - expected v3.3.1"
            'detail_device_ok' = "{0} (authorized)"
            'detail_device_none' = "no authorized device"
            'next_1' = "1. Open Shizuku and start it (wireless debugging or PC ADB) until it says authorized. On the global ROM, if Shizuku fails with 'Permission limited' or the ADB permission grant is refused, turn on Developer options → 'Disable permission monitoring'. On ColorOS 16.0.7+ global ROM it may be renamed to 'Disable system optimization' and hidden: switch the system language to English, find it in Settings search, turn it on with 'Turn on anyway', then switch back."
            'next_2' = "2. In Shark-en v2.6.1 confirm Shizuku (authorized) -> Root manager: KernelSU -> [One-click root] -> wait for DONE in the log.`n   If it fails, do not tap repeatedly in the same boot: reboot and try once more."
            'next_3' = "3. KernelSU Manager > [Superuser] > allow PadFont -> in PadFont pick a font > [Apply font] > [Soft reboot].`n   Never use a normal reboot: it clears temporary root and the font.`n   On the global ROM, if Shizuku fails with 'Permission limited' or the ADB permission grant is refused, turn on Developer options → 'Disable permission monitoring' (ColorOS 16.0.7+ global ROM: 'Disable system optimization'; if hidden, switch the system language to English, Settings search → 'Turn on anyway' → switch back)."
            'note_coloros_pass' = "If a ColorOS security warning or slide verification appears on the tablet screen during install, just pass it there."
            'tip_kernelsu' = "TIP: keep KernelSU at v3.3.1. v3.3.2 or newer can break soft reboot."
            'tip_scope' = "PadFont only changes system fonts. It never disables Breeno, changes the default assistant, or edits safecenter_system_optimization (that is PadCTS's job)."
            'tip_readme' = "README: {0}"
            'tip_release' = "PadFont releases: {0}"
            'tip_padcts' = "PadCTS (companion app): {0}"
            'tip_playstore' = "Google Play (Shizuku): {0}"
            'tip_playstore_in' = "Quick install: Shizuku on Google Play / or use the -UsePlayStore option"
            'err_no_release' = "no release with an APK asset was found"
            'err_no_apk' = "release {0} has no .apk asset"
        }
        zh = @{
            'banner_title' = "PadFont Windows 一键安装"
            'banner_sub' = "在已连接的平板上安装 KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont。"
            'banner_lang_auto' = "语言：{0}（自动检测电脑语言）"
            'banner_lang_forced' = "语言：{0}（-Lang）"
            'banner_lang_tip' = "加上 -Lang ko|en|zh|ja|ru|th 可强制使用其他语言。"
            'head_resolve' = "1/4 确认要下载的版本"
            'head_adb' = "2/4 准备 ADB"
            'head_install' = "3/4 下载并安装"
            'head_playstore' = "在平板上打开 Google Play"
            'head_check' = "4/4 检查平板上的安装状态"
            'head_summary' = "最终检查表"
            'head_next' = "下一步：需要在平板上亲自操作的 3 个步骤"
            'ok_resolved' = "{0} -> {1} ({2})"
            'bad_resolve' = "{0}: {1}"
            'note_manual' = "手动下载地址：{0}"
            'bad_unresolved' = "部分下载无法确认（见上方信息）。请检查网络后重新运行。"
            'dryrun_head' = "-DryRun 预演：没有下载或安装任何内容。"
            'dryrun_file' = "file : {0}"
            'dryrun_url' = "url  : {0}"
            'dryrun_pkg' = "pkg  : {0}"
            'dryrun_skip' = "-DryRun 会跳过 adb 和设备连接检查。"
            'step_dl_pt' = "正在下载 Google 官方 Platform Tools（adb）：{0}"
            'ok_adb_installed' = "ADB 已安装：{0}"
            'ok_adb_found' = "已找到 ADB：{0}"
            'err_pt_noexe' = "解压后没有找到 adb.exe：{0}"
            'step_wait_device' = "正在等待平板。请开启 USB 调试并用数据线连接电脑。"
            'step_wait_tip' = "提示：运行 `"adb devices`" 可以查看设备状态（device / unauthorized）。"
            'note_unauthorized' = "平板尚未授权。请在平板上点按弹出窗口中的「允许 USB 调试」。"
            'note_offline' = "设备处于 offline 状态。请重新连接 USB 数据线，或在平板上关闭再打开 USB 调试。"
            'note_multiple' = "连接了多台已授权的设备（{0}）。将安装到第一台设备（{1}）。如果要在其他设备上安装，请只连接那一台。"
            'bad_nodevice' = "没有找到已授权的设备。"
            'bad_nodevice_hint' = "请在平板上开启 USB 调试，允许「允许 USB 调试」弹窗后重新运行。"
            'note_devopts' = "路径：设置 > 关于设备 > 连续点按版本号 7 次 > 开发者选项 > USB 调试 | 国际版上 Shizuku 以 'Permission limited' 失败或 ADB 授权被拒绝时，请开启开发者选项 →「关闭权限监控」。ColorOS 16.0.7+ 国际版可能改名为 'Disable system optimization' 且被隐藏：将系统语言改为 English，在设置搜索中找到并点按 'Turn on anyway' 开启后再改回来。"
            'ok_device' = "设备已连接：{0}"
            'step_downloading' = "正在下载 {0}（{1}）"
            'err_small' = "下载的文件太小（{0} 字节）"
            'step_installing' = "正在安装 {0}（{1} MB）"
            'ok_installed' = "已安装 {0} {1}"
            'note_conflict' = "{0}：已安装签名不同的旧应用（或版本更高）。"
            'note_conflict_pkg' = "请先卸载一次旧应用，然后重新运行：  adb uninstall {0}"
            'note_conflict_nopkg' = "请在平板上卸载旧的 Shark-en 应用，然后重新运行。"
            'bad_installfail' = "{0}：安装失败：{1}"
            'note_playstore_choice' = "-UsePlayStore：{0} 不在电脑上安装 APK，改为在平板上打开 Google Play 页面。"
            'step_playstore_open' = "在平板上打开 Google Play：{0}"
            'ok_playstore_opened' = "已在平板上打开 {0} 的 Google Play 页面。请在平板上点按安装。"
            'note_playstore_noapp' = "平板上没有 Google Play（com.android.vending），无法打开 {0} 的 Play 页面。"
            'note_playstore_failed' = "无法在平板上打开 Google Play。请手动打开：{0}"
            'note_playstore_fallback' = "{0} 安装失败，改为在平板上打开了它的 Google Play 页面。"
            'note_playstore_manual' = "在 Google Play 安装：{0}"
            'table_allok' = "全部检查通过。请在平板上继续下面的 3 个步骤。"
            'table_somefailed' = "有需要处理的项目（见上方 FAIL / UNKNOWN）。"
            'item_adb' = "adb（电脑工具）"
            'item_device' = "平板连接（USB 调试）"
            'item_kernelsu' = "KernelSU v3.3.1"
            'item_shizuku' = "Shizuku"
            'item_shark' = "Shark-en v2.6.1"
            'item_padfont' = "PadFont"
            'item_padcts' = "PadCTS"
            'detail_installed' = "已安装：{0} {1}"
            'detail_not_installed' = "平板上未安装"
            'detail_skipped_option' = "已跳过（-{0}）"
            'detail_skipped_playstore' = "已在平板 Google Play 中打开"
            'detail_unknown' = "无法读取平板上的应用列表"
            'detail_kernelsu_wrong' = "已安装：{0} — 应为 v3.3.1"
            'detail_device_ok' = "{0}（已授权）"
            'detail_device_none' = "没有已授权的设备"
            'next_1' = "1. 打开 Shizuku，用无线调试（或电脑 ADB）启动，使其变为 authorized 状态。 国际版上 Shizuku 以 'Permission limited' 失败或 ADB 授权被拒绝时，请开启开发者选项 →「关闭权限监控」。ColorOS 16.0.7+ 国际版可能改名为 'Disable system optimization' 且被隐藏：将系统语言改为 English，在设置搜索中找到并点按 'Turn on anyway' 开启后再改回来。"
            'next_2' = "2. 在 Shark-en v2.6.1 中确认 Shizuku 已授权（authorized）-> Root manager 选 KernelSU -> [One-click root] -> 日志出现 DONE 即成功。`n   失败时不要在同一次开机中反复点击，重启后只再试一次。"
            'next_3' = "3. 在 KernelSU 管理器 [超级用户] 中允许 PadFont -> 在 PadFont 中选择字体 > [应用字体] > [软重启]。`n   请勿使用普通重启，它会清除临时 root 和字体。`n   国际版上 Shizuku 以 'Permission limited' 失败或 ADB 授权被拒绝时，请开启开发者选项 →「关闭权限监控」（ColorOS 16.0.7+ 国际版为 'Disable system optimization'，被隐藏时改系统语言为 English → 设置搜索 → 'Turn on anyway' → 改回语言）。"
            'note_coloros_pass' = "安装过程中平板屏幕出现 ColorOS 安全警告或滑动验证时，请在屏幕上直接通过。"
            'tip_kernelsu' = "提示：请保持 KernelSU v3.3.1。v3.3.2 以上可能导致软重启失效。"
            'tip_scope' = "PadFont 只更换系统字体，绝不会停用 Breeno、更改默认助手或修改 safecenter_system_optimization（那是 PadCTS 的工作）。"
            'tip_readme' = "README：{0}"
            'tip_release' = "PadFont 发布页：{0}"
            'tip_padcts' = "PadCTS（配套应用）：{0}"
            'tip_playstore' = "Google Play（Shizuku）：{0}"
            'tip_playstore_in' = "快速安装：在 Google Play 下载 Shizuku / 或使用 -UsePlayStore 选项"
            'err_no_release' = "找不到带 APK 的发布版本"
            'err_no_apk' = "版本 {0} 中没有 .apk 文件"
        }
        ja = @{
            'banner_title' = "PadFont Windows ワンクリックセットアップ"
            'banner_sub' = "接続されたタブレットに KernelSU v3.3.1・Shizuku・Shark-en v2.6.1・PadFont をインストールします。"
            'banner_lang_auto' = "言語: {0}（PC の言語から自動検出）"
            'banner_lang_forced' = "言語: {0}（-Lang）"
            'banner_lang_tip' = "別の言語にするには -Lang ko|en|zh|ja|ru|th を付けてください。"
            'head_resolve' = "1/4 ダウンロードするリリースを確認"
            'head_adb' = "2/4 ADB の準備"
            'head_install' = "3/4 ダウンロードとインストール"
            'head_playstore' = "タブレットで Google Play を開く"
            'head_check' = "4/4 タブレットのインストール状態を確認"
            'head_summary' = "最終チェック表"
            'head_next' = "次のステップ：タブレットで直接行う 3 ステップ"
            'ok_resolved' = "{0} -> {1} ({2})"
            'bad_resolve' = "{0}: {1}"
            'note_manual' = "手動で入手するには: {0}"
            'bad_unresolved' = "一部のダウンロード先を確認できませんでした（上のメッセージ参照）。ネットワークを確認して再実行してください。"
            'dryrun_head' = "-DryRun の予行演習：何もダウンロード・インストールしていません。"
            'dryrun_file' = "file : {0}"
            'dryrun_url' = "url  : {0}"
            'dryrun_pkg' = "pkg  : {0}"
            'dryrun_skip' = "-DryRun では adb と端末接続の確認をスキップします。"
            'step_dl_pt' = "Google 公式 Platform Tools（adb）をダウンロード中: {0}"
            'ok_adb_installed' = "ADB をインストールしました: {0}"
            'ok_adb_found' = "ADB を確認しました: {0}"
            'err_pt_noexe' = "展開後に adb.exe が見つかりませんでした: {0}"
            'step_wait_device' = "タブレットを待っています。USB デバッグをオンにして USB ケーブルで接続してください。"
            'step_wait_tip' = "ヒント: `"adb devices`" で端末の状態（device / unauthorized）を確認できます。"
            'note_unauthorized' = "タブレットがまだ許可されていません。タブレットに出る「USB デバッグを許可」ポップアップを押してください。"
            'note_offline' = "端末が offline 状態です。USB ケーブルを差し直すか、タブレットで USB デバッグを入れ直してください。"
            'note_multiple' = "許可された端末が複数接続されています（{0}）。最初の端末（{1}）にインストールします。別の端末にするには 1 台だけ接続してください。"
            'bad_nodevice' = "許可された端末が見つかりませんでした。"
            'bad_nodevice_hint' = "タブレットで USB デバッグをオンにし、「USB デバッグを許可」ポップアップを許可してから再実行してください。"
            'note_devopts' = "手順: 設定 > デバイス情報 > ビルド番号を 7 回タップ > 開発者オプション > USB デバッグ | グローバル ROM で Shizuku が 'Permission limited' で失敗したり ADB 権限の付与が拒否されたりする場合は、開発者向けオプション →「権限モニタリングを使用しない」をオンにしてください。ColorOS 16.0.7+ のグローバル ROM では 'Disable system optimization' に名前が変わり隠れている場合があります：システム言語を English にして設定検索で見つけ、'Turn on anyway' でオンにしてから言語を戻します。"
            'ok_device' = "端末に接続しました: {0}"
            'step_downloading' = "ダウンロード中: {0}（{1}）"
            'err_small' = "ダウンロードしたファイルが小さすぎます（{0} バイト）"
            'step_installing' = "インストール中: {0}（{1} MB）"
            'ok_installed' = "インストール完了: {0} {1}"
            'note_conflict' = "{0}: 署名の異なる旧アプリ（または新しいバージョン）がすでにインストールされています。"
            'note_conflict_pkg' = "旧アプリを一度削除してから、もう一度実行してください:  adb uninstall {0}"
            'note_conflict_nopkg' = "タブレットで古い Shark-en アプリを削除してから、もう一度実行してください。"
            'bad_installfail' = "{0}: インストール失敗: {1}"
            'note_playstore_choice' = "-UsePlayStore: {0} は APK をインストールせず、タブレットの Google Play ページを開きます。"
            'step_playstore_open' = "タブレットで Google Play を開いています: {0}"
            'ok_playstore_opened' = "タブレットで {0} の Google Play ページを開きました。タブレットで「インストール」を押してください。"
            'note_playstore_noapp' = "タブレットに Google Play（com.android.vending）がないため、{0} の Play ページを開けませんでした。"
            'note_playstore_failed' = "タブレットで Google Play を開けませんでした。手動で開いてください: {0}"
            'note_playstore_fallback' = "{0} のインストールに失敗したため、代わりにタブレットで Google Play ページを開きました。"
            'note_playstore_manual' = "Google Play からインストール: {0}"
            'table_allok' = "すべての確認に合格しました。下の 3 ステップをタブレットで続けてください。"
            'table_somefailed' = "確認が必要な項目があります（上の FAIL / UNKNOWN を参照）。"
            'item_adb' = "adb（PC ツール）"
            'item_device' = "タブレット接続（USB デバッグ）"
            'item_kernelsu' = "KernelSU v3.3.1"
            'item_shizuku' = "Shizuku"
            'item_shark' = "Shark-en v2.6.1"
            'item_padfont' = "PadFont"
            'item_padcts' = "PadCTS"
            'detail_installed' = "インストール済み: {0} {1}"
            'detail_not_installed' = "タブレットにインストールされていません"
            'detail_skipped_option' = "スキップ（-{0}）"
            'detail_skipped_playstore' = "タブレットの Google Play で開いています"
            'detail_unknown' = "タブレットのパッケージ一覧を読み取れませんでした"
            'detail_kernelsu_wrong' = "インストール済み: {0} — v3.3.1 が必要です"
            'detail_device_ok' = "{0}（authorized）"
            'detail_device_none' = "許可された端末なし"
            'next_1' = "1. Shizuku を開き、ワイヤレスデバッグ（または PC ADB）で起動して authorized にします。 グローバル ROM で Shizuku が 'Permission limited' で失敗したり ADB 権限の付与が拒否されたりする場合は、開発者向けオプション →「権限モニタリングを使用しない」をオンにしてください。ColorOS 16.0.7+ のグローバル ROM では 'Disable system optimization' に名前が変わり隠れている場合があります：システム言語を English にして設定検索で見つけ、'Turn on anyway' でオンにしてから言語を戻します。"
            'next_2' = "2. Shark-en v2.6.1 で Shizuku の接続（authorized）を確認 -> Root manager を KernelSU -> [One-click root] -> ログに DONE と出れば成功。`n   失敗したら同じ起動中に連打せず、再起動後に一度だけ再試行してください。"
            'next_3' = "3. KernelSU マネージャー [スーパーユーザー] で PadFont を許可 -> PadFont でフォントを選択 > [フォントを適用] > [ソフトリブート]。`n   通常の再起動は一時 root とフォントが解除されるので使わないでください。`n   グローバル ROM で Shizuku が 'Permission limited' で失敗したり ADB 権限の付与が拒否されたりする場合は、開発者向けオプション →「権限モニタリングを使用しない」をオンにしてください（ColorOS 16.0.7+ グローバル ROM：'Disable system optimization'、隠れている場合はシステム言語を English → 設定検索 → 'Turn on anyway' → 言語を戻す）。"
            'note_coloros_pass' = "インストール中にタブレット画面へ ColorOS のセキュリティ警告やスライド認証が出たら、画面でそのまま通してください。"
            'tip_kernelsu' = "ヒント: KernelSU は v3.3.1 を維持してください。v3.3.2 以上はソフトリブートが効かなくなることがあります。"
            'tip_scope' = "PadFont はシステムフォントだけを変更します。Breeno の無効化、デフォルト アシスタントの変更、safecenter_system_optimization の変更は一切行いません（それは PadCTS の役割です）。"
            'tip_readme' = "README: {0}"
            'tip_release' = "PadFont リリース: {0}"
            'tip_padcts' = "PadCTS（相棒アプリ）: {0}"
            'tip_playstore' = "Google Play（Shizuku）: {0}"
            'tip_playstore_in' = "かんたんインストール: Google Play で Shizuku を入手 / -UsePlayStore オプション"
            'err_no_release' = "APK を含むリリースが見つかりません"
            'err_no_apk' = "リリース {0} に .apk がありません"
        }
        ru = @{
            'banner_title' = "PadFont: установка в один клик для Windows"
            'banner_sub' = "Устанавливает на подключённый планшет KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont."
            'banner_lang_auto' = "Язык: {0} (определён по языку ПК)"
            'banner_lang_forced' = "Язык: {0} (-Lang)"
            'banner_lang_tip' = "Чтобы выбрать другой язык, добавьте -Lang ko|en|zh|ja|ru|th."
            'head_resolve' = "1/4 Поиск релизов для загрузки"
            'head_adb' = "2/4 Подготовка ADB"
            'head_install' = "3/4 Загрузка и установка"
            'head_playstore' = "Открываем Google Play на планшете"
            'head_check' = "4/4 Проверка установленного на планшете"
            'head_summary' = "Итоговая сводка"
            'head_next' = "Дальше: 3 шага, которые нужно сделать на планшете"
            'ok_resolved' = "{0} -> {1} ({2})"
            'bad_resolve' = "{0}: {1}"
            'note_manual' = "Скачать вручную: {0}"
            'bad_unresolved' = "Не удалось определить часть загрузок (см. сообщения выше). Проверьте сеть и запустите снова."
            'dryrun_head' = "Пробный запуск (-DryRun): ничего не скачано и не установлено."
            'dryrun_file' = "file : {0}"
            'dryrun_url' = "url  : {0}"
            'dryrun_pkg' = "pkg  : {0}"
            'dryrun_skip' = "В режиме -DryRun проверка adb и подключения устройства пропускается."
            'step_dl_pt' = "Загрузка официальных Platform Tools (adb) от Google: {0}"
            'ok_adb_installed' = "ADB установлен: {0}"
            'ok_adb_found' = "ADB найден: {0}"
            'err_pt_noexe' = "После распаковки adb.exe не найден: {0}"
            'step_wait_device' = "Ожидание планшета. Включите отладку по USB и подключите кабель."
            'step_wait_tip' = "Подсказка: `"adb devices`" показывает состояние устройства (device / unauthorized)."
            'note_unauthorized' = "Планшет ещё не авторизован. Нажмите «Разрешить отладку по USB» во всплывающем окне на планшете."
            'note_offline' = "Устройство в состоянии offline. Переподключите кабель USB или выключите и снова включите отладку по USB на планшете."
            'note_multiple' = "Подключено несколько авторизованных устройств ({0}). Установка выполняется на первое устройство ({1}). Оставьте подключённым только нужный планшет."
            'bad_nodevice' = "Авторизованное устройство не найдено."
            'bad_nodevice_hint' = "Включите на планшете отладку по USB, разрешите окно «Разрешить отладку по USB» и запустите снова."
            'note_devopts' = "Путь: Настройки > О устройстве > 7 раз нажмите «Номер сборки» > Для разработчиков > Отладка по USB | В глобальной прошивке, если Shizuku завершается с 'Permission limited' или выдача прав ADB отклонена, включите «Для разработчиков» → «Отключить мониторинг разрешений». В ColorOS 16.0.7+ это может называться 'Disable system optimization' и быть скрыто: переключите язык на English, найдите в поиске настроек, включите через 'Turn on anyway' и верните язык."
            'ok_device' = "Устройство подключено: {0}"
            'step_downloading' = "Загрузка {0} ({1})"
            'err_small' = "Скачанный файл слишком мал ({0} байт)"
            'step_installing' = "Установка {0} ({1} МБ)"
            'ok_installed' = "Установлено: {0} {1}"
            'note_conflict' = "{0}: уже установлено старое приложение с другой подписью (или более новая версия)."
            'note_conflict_pkg' = "Удалите старое приложение один раз и запустите снова:  adb uninstall {0}"
            'note_conflict_nopkg' = "Удалите старое приложение Shark-en на планшете и запустите снова."
            'bad_installfail' = "{0}: ошибка установки: {1}"
            'note_playstore_choice' = "-UsePlayStore: {0} — вместо установки APK на планшете открывается страница Google Play."
            'step_playstore_open' = "Открываем Google Play на планшете: {0}"
            'ok_playstore_opened' = "На планшете открыта страница Google Play для {0}. Нажмите «Установить» на планшете."
            'note_playstore_noapp' = "На планшете нет Google Play (com.android.vending), поэтому открыть страницу {0} в Play не удалось."
            'note_playstore_failed' = "Не удалось открыть Google Play на планшете. Откройте вручную: {0}"
            'note_playstore_fallback' = "Установить {0} с GitHub не удалось, поэтому на планшете открыта его страница в Google Play."
            'note_playstore_manual' = "Установить из Google Play: {0}"
            'table_allok' = "Все проверки пройдены. Продолжите с 3 шагов на планшете ниже."
            'table_somefailed' = "Некоторые проверки требуют внимания (см. FAIL / UNKNOWN выше)."
            'item_adb' = "adb (инструмент для ПК)"
            'item_device' = "Подключение планшета (отладка по USB)"
            'item_kernelsu' = "KernelSU v3.3.1"
            'item_shizuku' = "Shizuku"
            'item_shark' = "Shark-en v2.6.1"
            'item_padfont' = "PadFont"
            'item_padcts' = "PadCTS"
            'detail_installed' = "установлено: {0} {1}"
            'detail_not_installed' = "не установлено на планшете"
            'detail_skipped_option' = "пропущено (-{0})"
            'detail_skipped_playstore' = "открыто в Google Play на планшете"
            'detail_unknown' = "не удалось прочитать список пакетов на планшете"
            'detail_kernelsu_wrong' = "установлено: {0} — нужна версия v3.3.1"
            'detail_device_ok' = "{0} (авторизовано)"
            'detail_device_none' = "нет авторизованного устройства"
            'next_1' = "1. Откройте Shizuku и запустите его (отладка по Wi-Fi или ADB с ПК), пока не станет authorized. В глобальной прошивке, если Shizuku завершается с 'Permission limited' или выдача прав ADB отклонена, включите «Для разработчиков» → «Отключить мониторинг разрешений». В ColorOS 16.0.7+ это может называться 'Disable system optimization' и быть скрыто: переключите язык на English, найдите в поиске настроек, включите через 'Turn on anyway' и верните язык."
            'next_2' = "2. В Shark-en v2.6.1 проверьте Shizuku (authorized) -> Root manager: KernelSU -> [One-click root] -> ждите DONE в логе.`n   Если не вышло, не нажимайте подряд в той же загрузке — перезагрузите и попробуйте ещё раз один раз."
            'next_3' = "3. KernelSU Manager > [Суперпользователь] > разрешите PadFont -> в PadFont выберите шрифт > [Применить шрифт] > [Мягкая перезагрузка].`n   Не используйте обычную перезагрузку: она сбрасывает временный root и шрифт.`n   В глобальной прошивке, если Shizuku завершается с 'Permission limited' или выдача прав ADB отклонена, включите «Для разработчиков» → «Отключить мониторинг разрешений» (ColorOS 16.0.7+: 'Disable system optimization'; если скрыто — язык системы English → поиск настроек → 'Turn on anyway' → вернуть язык)."
            'note_coloros_pass' = "Если во время установки на экране планшета появится предупреждение безопасности ColorOS или проверка слайдером, просто пройдите её на экране."
            'tip_kernelsu' = "Совет: оставайтесь на KernelSU v3.3.1. Версия v3.3.2 и новее может сломать мягкую перезагрузку."
            'tip_scope' = "PadFont меняет только системные шрифты. Он никогда не отключает Breeno, не меняет помощника по умолчанию и не трогает safecenter_system_optimization (это задача PadCTS)."
            'tip_readme' = "README: {0}"
            'tip_release' = "Релизы PadFont: {0}"
            'tip_padcts' = "PadCTS (парное приложение): {0}"
            'tip_playstore' = "Google Play (Shizuku): {0}"
            'tip_playstore_in' = "Быстрая установка: Shizuku в Google Play / или опция -UsePlayStore"
            'err_no_release' = "релиз с APK-файлом не найден"
            'err_no_apk' = "в релизе {0} нет .apk"
        }
        th = @{
            'banner_title' = "PadFont ติดตั้งอัตโนมัติบน Windows"
            'banner_sub' = "ติดตั้ง KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont ลงแท็บเล็ตที่เชื่อมต่ออยู่"
            'banner_lang_auto' = "ภาษา: {0} (ตรวจสอบจากภาษาของคอมพิวเตอร์อัตโนมัติ)"
            'banner_lang_forced' = "ภาษา: {0} (-Lang)"
            'banner_lang_tip' = "เพิ่ม -Lang ko|en|zh|ja|ru|th เพื่อบังคับใช้ภาษาอื่น"
            'head_resolve' = "1/4 ตรวจสอบรุ่นที่จะดาวน์โหลด"
            'head_adb' = "2/4 เตรียม ADB"
            'head_install' = "3/4 ดาวน์โหลดและติดตั้ง"
            'head_playstore' = "เปิด Google Play บนแท็บเล็ต"
            'head_check' = "4/4 ตรวจสอบสิ่งที่ติดตั้งบนแท็บเล็ต"
            'head_summary' = "สรุปผลการตั้งค่า"
            'head_next' = "ขั้นต่อไป: 3 ขั้นตอนที่ต้องทำบนแท็บเล็ต"
            'ok_resolved' = "{0} -> {1} ({2})"
            'bad_resolve' = "{0}: {1}"
            'note_manual' = "ดาวน์โหลดเองได้ที่: {0}"
            'bad_unresolved' = "ตรวจสอบลิงก์ดาวน์โหลดบางรายการไม่ได้ (ดูข้อความด้านบน) ตรวจสอบเครือข่ายแล้วลองใหม่อีกครั้ง"
            'dryrun_head' = "โหมดทดลอง (-DryRun): ยังไม่ได้ดาวน์โหลดหรือติดตั้งอะไร"
            'dryrun_file' = "file : {0}"
            'dryrun_url' = "url  : {0}"
            'dryrun_pkg' = "pkg  : {0}"
            'dryrun_skip' = "โหมด -DryRun จะข้ามการตรวจสอบ adb และการเชื่อมต่อแท็บเล็ต"
            'step_dl_pt' = "กำลังดาวน์โหลด Platform Tools (adb) ทางการของ Google: {0}"
            'ok_adb_installed' = "ติดตั้ง ADB แล้ว: {0}"
            'ok_adb_found' = "พบ ADB: {0}"
            'err_pt_noexe' = "ไม่พบ adb.exe หลังจากแตกไฟล์ {0}"
            'step_wait_device' = "กำลังรอแท็บเล็ต เปิดการดีบัก USB แล้วเชื่อมต่อสาย USB"
            'step_wait_tip' = "เคล็ดลับ: `"adb devices`" แสดงสถานะอุปกรณ์ (device / unauthorized)"
            'note_unauthorized' = "แท็บเล็ตยังไม่ได้รับอนุญาต แตะปุ่ม `"Allow USB debugging`" ในป๊อปอัปบนแท็บเล็ต"
            'note_offline' = "อุปกรณ์อยู่ในสถานะ offline ให้เสียบสาย USB ใหม่ หรือปิด-เปิดการดีบัก USB บนแท็บเล็ต"
            'note_multiple' = "มีอุปกรณ์ที่อนุญาตเชื่อมต่อหลายเครื่อง ({0}) จะติดตั้งบนเครื่องแรก ({1}) หากต้องการติดตั้งบนเครื่องอื่น ให้เชื่อมต่อเพียงเครื่องเดียว"
            'bad_nodevice' = "ไม่พบอุปกรณ์ที่ได้รับอนุญาต"
            'bad_nodevice_hint' = "เปิดการดีบัก USB บนแท็บเล็ต อนุญาตป๊อปอัป `"Allow USB debugging`" แล้วรันอีกครั้ง"
            'note_devopts' = "เส้นทาง: การตั้งค่า > เกี่ยวกับอุปกรณ์ > แตะหมายเลขบิลด์ 7 ครั้ง > ตัวเลือกนักพัฒนา > การดีบัก USB | บนโกลบอลรอม หาก Shizuku ล้มเหลวด้วย 'Permission limited' หรือการให้สิทธิ์ ADB ถูกปฏิเสธ ให้เปิดตัวเลือกนักพัฒนา → 'ปิดการตรวจสอบสิทธิ์' (ColorOS 16.0.7+ โกลบอลรอมอาจเปลี่ยนชื่อเป็น 'Disable system optimization' และถูกซ่อน: เปลี่ยนภาษาระบบเป็น English ค้นหาในตั้งค่า เปิดด้วย 'Turn on anyway' แล้วเปลี่ยนกลับ)"
            'ok_device' = "เชื่อมต่ออุปกรณ์แล้ว: {0}"
            'step_downloading' = "กำลังดาวน์โหลด {0} ({1})"
            'err_small' = "ไฟล์ที่ดาวน์โหลดมาเล็กเกินไป ({0} ไบต์)"
            'step_installing' = "กำลังติดตั้ง {0} ({1} MB)"
            'ok_installed' = "ติดตั้งแล้ว: {0} {1}"
            'note_conflict' = "{0}: มีแอปเดิมที่ลายเซ็นต่างกัน (หรือเวอร์ชันใหม่กว่า) ติดตั้งอยู่แล้ว"
            'note_conflict_pkg' = "ถอนการติดตั้งแอปเดิมหนึ่งครั้ง แล้วรันคำสั่งนี้อีกครั้ง:  adb uninstall {0}"
            'note_conflict_nopkg' = "ถอนการติดตั้งแอป Shark-en เดิมบนแท็บเล็ต แล้วรันคำสั่งนี้อีกครั้ง"
            'bad_installfail' = "{0}: ติดตั้งล้มเหลว: {1}"
            'note_playstore_choice' = "-UsePlayStore: {0} จะเปิดหน้า Google Play บนแท็บเล็ตแทนการติดตั้ง APK"
            'step_playstore_open' = "กำลังเปิด Google Play บนแท็บเล็ต: {0}"
            'ok_playstore_opened' = "เปิดหน้า Google Play ของ {0} บนแท็บเล็ตแล้ว แตะติดตั้งบนแท็บเล็ต"
            'note_playstore_noapp' = "แท็บเล็ตไม่มี Google Play (com.android.vending) จึงเปิดหน้า Play ของ {0} ไม่ได้"
            'note_playstore_failed' = "เปิด Google Play บนแท็บเล็ตไม่ได้ เปิดเองได้ที่: {0}"
            'note_playstore_fallback' = "ติดตั้ง {0} จาก GitHub ไม่สำเร็จ จึงเปิดหน้า Google Play ของแอปนั้นบนแท็บเล็ตแทน"
            'note_playstore_manual' = "ติดตั้งจาก Google Play: {0}"
            'table_allok' = "ผ่านการตรวจสอบทั้งหมดแล้ว ทำ 3 ขั้นตอนด้านล่างต่อบนแท็บเล็ต"
            'table_somefailed' = "มีรายการที่ต้องตรวจสอบ (ดู FAIL / UNKNOWN ด้านบน)"
            'item_adb' = "adb (เครื่องมือบนคอมพิวเตอร์)"
            'item_device' = "การเชื่อมต่อแท็บเล็ต (การดีบัก USB)"
            'item_kernelsu' = "KernelSU v3.3.1"
            'item_shizuku' = "Shizuku"
            'item_shark' = "Shark-en v2.6.1"
            'item_padfont' = "PadFont"
            'item_padcts' = "PadCTS"
            'detail_installed' = "ติดตั้งแล้ว: {0} {1}"
            'detail_not_installed' = "ยังไม่ได้ติดตั้งบนแท็บเล็ต"
            'detail_skipped_option' = "ข้าม (-{0})"
            'detail_skipped_playstore' = "เปิดหน้า Google Play บนแท็บเล็ตแล้ว"
            'detail_unknown' = "อ่านรายการแพ็กเกจบนแท็บเล็ตไม่ได้"
            'detail_kernelsu_wrong' = "ติดตั้งแล้ว: {0} — ต้องเป็น v3.3.1"
            'detail_device_ok' = "{0} (อนุญาตแล้ว)"
            'detail_device_none' = "ไม่มีอุปกรณ์ที่อนุญาต"
            'next_1' = "1. เปิด Shizuku แล้วเริ่มทำงานผ่านการดีบักไร้สาย (หรือ ADB จากคอมพิวเตอร์) ให้ขึ้น authorized บนโกลบอลรอม หาก Shizuku ล้มเหลวด้วย 'Permission limited' หรือการให้สิทธิ์ ADB ถูกปฏิเสธ ให้เปิดตัวเลือกนักพัฒนา → 'ปิดการตรวจสอบสิทธิ์' (ColorOS 16.0.7+ โกลบอลรอมอาจเปลี่ยนชื่อเป็น 'Disable system optimization' และถูกซ่อน: เปลี่ยนภาษาระบบเป็น English ค้นหาในตั้งค่า เปิดด้วย 'Turn on anyway' แล้วเปลี่ยนกลับ)"
            'next_2' = "2. ใน Shark-en v2.6.1 ตรวจสอบ Shizuku (authorized) -> เลือก Root manager เป็น KernelSU -> [One-click root] -> รอล็อกขึ้น DONE`n   ถ้าล้มเหลว อย่ากดซ้ำในการบูตเดิม ให้รีบูตแล้วลองใหม่อีกครั้งเดียว"
            'next_3' = "3. KernelSU Manager -> [ซูเปอร์ยูสเซอร์] อนุญาต PadFont -> ใน PadFont เลือกฟอนต์ > [ใช้ฟอนต์] > [รีบูตแบบซอฟต์]`n   อย่าใช้การรีบูตปกติ เพราะรูทชั่วคราวและฟอนต์จะหลุด`n   บนโกลบอลรอม หาก Shizuku ล้มเหลวด้วย 'Permission limited' หรือการให้สิทธิ์ ADB ถูกปฏิเสธ ให้เปิดตัวเลือกนักพัฒนา → 'ปิดการตรวจสอบสิทธิ์' (ColorOS 16.0.7+ โกลบอลรอม: 'Disable system optimization' หากถูกซ่อน ให้เปลี่ยนภาษาระบบเป็น English → ค้นหาในตั้งค่า → 'Turn on anyway' → เปลี่ยนกลับ)"
            'note_coloros_pass' = "ระหว่างติดตั้ง หากหน้าจอแท็บเล็ตแสดงคำเตือนความปลอดภัยของ ColorOS หรือการยืนยันแบบเลื่อน ให้กดผ่านบนหน้าจอได้เลย"
            'tip_kernelsu' = "เคล็ดลับ: ใช้ KernelSU v3.3.1 ต่อไป เวอร์ชัน v3.3.2 ขึ้นไปอาจทำให้รีบูตแบบซอฟต์ไม่ทำงาน"
            'tip_scope' = "PadFont เปลี่ยนเฉพาะฟอนต์ระบบ ไม่ปิด Breeno ไม่เปลี่ยนผู้ช่วยเริ่มต้น และไม่แก้ safecenter_system_optimization (นั่นเป็นหน้าที่ของ PadCTS)"
            'tip_readme' = "README: {0}"
            'tip_release' = "รีลีสของ PadFont: {0}"
            'tip_padcts' = "PadCTS (แอปคู่หู): {0}"
            'tip_playstore' = "Google Play (Shizuku): {0}"
            'tip_playstore_in' = "ติดตั้งเร็ว ๆ: Shizuku บน Google Play / หรือใช้ตัวเลือก -UsePlayStore"
            'err_no_release' = "ไม่พบรุ่นที่มีไฟล์ APK"
            'err_no_apk' = "รุ่น {0} ไม่มีไฟล์ .apk"
        }
    }

    $T = $TXT[$UiLang]
    if ($null -eq $T) {
        $UiLang = 'en'
        $T = $TXT['en']
    }

    function T([string]$Key, [object[]]$FormatArgs) {
        $s = $T[$Key]
        if ($null -eq $s) { $s = $TXT['en'][$Key] }
        if ($null -eq $s) { return $Key }
        if ($null -ne $FormatArgs -and $FormatArgs.Count -gt 0) {
            try {
                return ($s -f $FormatArgs)
            } catch {
                return $s
            }
        }
        return $s
    }

    function Write-Head([string]$Text) {
        Write-Host ''
        Write-Host ('=== ' + $Text + ' ===') -ForegroundColor Cyan
    }
    function Write-Step([string]$Text) { Write-Host ('  -> ' + $Text) }
    function Write-Ok([string]$Text) { Write-Host ('  OK ' + $Text) -ForegroundColor Green }
    function Write-Note([string]$Text) { Write-Host ('  !  ' + $Text) -ForegroundColor Yellow }
    function Write-Bad([string]$Text) { Write-Host ('  X  ' + $Text) -ForegroundColor Red }

    function Invoke-AdbCapture([string]$Adb, [string[]]$AdbArgs) {
        # Windows PowerShell 5.1 wraps a native command's stderr in ErrorRecords when it is
        # redirected with 2>&1, and under $ErrorActionPreference = 'Stop' the first stderr line
        # ends the script (adb writes its daemon-start and install-failure messages to stderr).
        # Relax the preference for this call only and flatten the records back to plain text.
        $ErrorActionPreference = 'Continue'
        $raw = @(& $Adb @AdbArgs 2>&1)
        $code = $LASTEXITCODE
        $lines = @()
        foreach ($item in $raw) {
            if ($item -is [System.Management.Automation.ErrorRecord]) {
                $lines += [string]$item.Exception.Message
            } else {
                $lines += [string]$item
            }
        }
        return [PSCustomObject]@{ Code = $code; Lines = $lines; Text = (($lines -join "`n").Trim()) }
    }

    function Invoke-GitHubApi([string]$Path) {
        $uri = 'https://api.github.com' + $Path
        $headers = @{
            'User-Agent' = 'PadFont-Windows-Setup'
            'Accept'     = 'application/vnd.github+json'
        }
        # Invoke-RestMethod in Windows PowerShell 5.1 can keep JSON arrays wrapped as a single
        # Object[], which breaks Sort-Object and property lookups. Parse from raw text so callers
        # can enumerate releases reliably on both PS 5.1 and PS 7+.
        $resp = Invoke-WebRequest -Uri $uri -Headers $headers -UseBasicParsing -TimeoutSec 60
        $parsed = ConvertFrom-Json -InputObject ([string]$resp.Content)
        return $parsed
    }

    function Find-ApkAsset($Release) {
        # Exact .apk assets only, and never an *unsigned* build (the published APKs are signed).
        if ($null -eq $Release -or $null -eq $Release.assets) { return $null }
        foreach ($a in $Release.assets) {
            if ($null -eq $a) { continue }
            $n = [string]$a.name
            if ($n -match '\.apk$' -and $n -notmatch '(?i)unsigned') {
                return $a
            }
        }
        return $null
    }

    function Get-ReleaseForTarget($Target) {
        if ($Target.Tag -ne '') {
            return Invoke-GitHubApi ('/repos/' + $Target.Repo + '/releases/tags/' + $Target.Tag)
        }
        if ($Target.IncludePrerelease) {
            # /releases/latest skips prereleases, and PadFont/PadCTS only publish prereleases,
            # so look through the newest few releases and take the first one with an APK asset.
            $raw = Invoke-GitHubApi ('/repos/' + $Target.Repo + '/releases?per_page=10')
            $flat = @()
            foreach ($item in $raw) {
                if ($null -eq $item) { continue }
                if ($item -is [System.Array]) {
                    foreach ($sub in $item) { if ($null -ne $sub) { $flat += $sub } }
                } else {
                    $flat += $item
                }
            }
            $list = @($flat | Sort-Object -Property published_at -Descending)
            foreach ($rel in $list) {
                if ($rel.draft) { continue }
                $apk = Find-ApkAsset $rel
                if ($null -ne $apk) { return $rel }
            }
            return $null
        }
        return Invoke-GitHubApi ('/repos/' + $Target.Repo + '/releases/latest')
    }

    function Get-UserRootDir {
        if ($env:LOCALAPPDATA) { return $env:LOCALAPPDATA }
        if ($env:USERPROFILE) { return (Join-Path $env:USERPROFILE 'AppData\Local') }
        return $env:TEMP
    }

    function Find-Adb {
        $cmd = Get-Command adb.exe -ErrorAction SilentlyContinue
        if ($null -ne $cmd) { return $cmd.Source }
        $candidates = @(
            (Join-Path (Get-UserRootDir) 'PadTools\platform-tools\adb.exe'),
            'C:\platform-tools\adb.exe'
        )
        foreach ($c in $candidates) {
            if (Test-Path -LiteralPath $c) { return $c }
        }
        return $null
    }

    function Install-PlatformTools {
        $toolsDir = Join-Path (Get-UserRootDir) 'PadTools'
        $zipPath = Join-Path $TempDir 'platform-tools-latest-windows.zip'
        New-Item -ItemType Directory -Force -Path $toolsDir | Out-Null
        Write-Step (T 'step_dl_pt' @($PlatformToolsUrl))
        Invoke-WebRequest -Uri $PlatformToolsUrl -OutFile $zipPath -UseBasicParsing
        Expand-Archive -LiteralPath $zipPath -DestinationPath $toolsDir -Force
        $adb = Join-Path $toolsDir 'platform-tools\adb.exe'
        if (-not (Test-Path -LiteralPath $adb)) {
            throw (T 'err_pt_noexe' @($zipPath))
        }
        return $adb
    }

    function Wait-ForDevice([string]$Adb, [int]$TimeoutSeconds) {
        Write-Step (T 'step_wait_device')
        Write-Step (T 'step_wait_tip')
        $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
        $toldUnauthorized = $false
        $toldOffline = $false
        $toldMultiple = $false
        while ((Get-Date) -lt $deadline) {
            $lines = (Invoke-AdbCapture $Adb @('devices')).Lines
            $unauthorized = $false
            $offline = $false
            $authorized = @()
            foreach ($line in $lines) {
                $text = [string]$line
                if ($text -match '^(\S+)\s+device\b') { $authorized += $Matches[1] }
                elseif ($text -match '^(\S+)\s+unauthorized\b') { $unauthorized = $true }
                elseif ($text -match '^(\S+)\s+offline\b') { $offline = $true }
            }
            # Every adb call after this point targets the returned serial with -s, so picking
            # one authorized device is safe even when several are attached.
            if ($authorized.Count -gt 0) {
                if (($authorized.Count -gt 1) -and (-not $toldMultiple)) {
                    $toldMultiple = $true
                    Write-Note (T 'note_multiple' @(($authorized -join ', '), $authorized[0]))
                }
                return $authorized[0]
            }
            if ($unauthorized -and (-not $toldUnauthorized)) {
                $toldUnauthorized = $true
                Write-Note (T 'note_unauthorized')
            }
            if ($offline -and (-not $toldOffline)) {
                $toldOffline = $true
                Write-Note (T 'note_offline')
            }
            Start-Sleep -Seconds 3
        }
        return $null
    }

    function Get-PackageList([string]$Adb, [string]$Serial) {
        try {
            $out = (Invoke-AdbCapture $Adb @('-s', $Serial, 'shell', 'pm', 'list', 'packages')).Text
            $names = @()
            foreach ($line in ($out -split "\r?\n")) {
                $text = $line.Trim()
                if ($text -like 'package:*') { $names += $text.Substring(8) }
            }
            return $names
        } catch {
            return @()
        }
    }

    function Get-PackageVersionName([string]$Adb, [string]$Serial, [string]$Package) {
        try {
            $out = (Invoke-AdbCapture $Adb @('-s', $Serial, 'shell', 'dumpsys', 'package', $Package)).Text
            if ($out -match 'versionName=([^\s]+)') { return [string]$Matches[1] }
        } catch {
        }
        return ''
    }

    function Test-PlayStorePresent([string]$Adb, [string]$Serial) {
        try {
            $out = (Invoke-AdbCapture $Adb @('-s', $Serial, 'shell', 'pm', 'path', 'com.android.vending')).Text
            return ($out -match 'package:')
        } catch {
            return $false
        }
    }

    function Open-PlayStoreOnTablet([string]$Adb, [string]$Serial, [string]$Package) {
        try {
            # Pass the bare URI: adb itself single-quotes every argument for the device shell, so
            # embedding quotes (as older Windows-PowerShell-only scripts did) makes PowerShell
            # 7.3+ pass literal " characters through to `am` and the page no longer opens.
            $out = (Invoke-AdbCapture $Adb @('-s', $Serial, 'shell', 'am', 'start', '-a', 'android.intent.action.VIEW', '-d', ('market://details?id=' + $Package), '-p', 'com.android.vending')).Text
            if ($out -match 'Error') { return $false }
            if ($out -match 'Exception') { return $false }
            return $true
        } catch {
            return $false
        }
    }

    function Add-Row([string]$Name, [string]$Status, [string]$Detail) {
        [void]$rows.Add([pscustomobject]@{ Name = $Name; Status = $Status; Detail = $Detail })
    }

    $failed = 0
    $items = @()

    Write-Head (T 'banner_title')
    Write-Host ('  ' + (T 'banner_sub'))
    if ($requestedLang -ne '' -and $requestedLang -ne 'auto') {
        Write-Host ('  ' + (T 'banner_lang_forced' @($UiLang)))
    } else {
        Write-Host ('  ' + (T 'banner_lang_auto' @($UiLang)))
    }
    Write-Host ('  ' + (T 'banner_lang_tip'))

    try {
        # ---- Plan: one slot per app, skipped ones stay in the list for the summary table ----
        $items += [pscustomobject]@{
            Slot = 'KernelSU'; ItemKey = 'item_kernelsu'; Package = 'me.weishu.kernelsu'
            Repo = 'tiann/KernelSU'; Tag = 'v3.3.1'; IncludePrerelease = $false
            Manual = 'https://github.com/tiann/KernelSU/releases/tag/v3.3.1'
            SkipFlag = 'SkipKernelSU'; Skipped = [bool]$SkipKernelSU; PlayStoreApp = $false
            TagName = ''; AssetName = ''; Url = ''; Resolved = $false
            Installed = $false; InstallFailed = $false; PlayStoreOnly = $false; PlayStoreResult = ''
        }
        $items += [pscustomobject]@{
            Slot = 'Shizuku'; ItemKey = 'item_shizuku'; Package = 'moe.shizuku.privileged.api'
            Repo = 'RikkaApps/Shizuku'; Tag = ''; IncludePrerelease = $false
            Manual = 'https://github.com/RikkaApps/Shizuku/releases/latest'
            SkipFlag = 'SkipShizuku'; Skipped = [bool]$SkipShizuku; PlayStoreApp = $true
            TagName = ''; AssetName = ''; Url = ''; Resolved = $false
            Installed = $false; InstallFailed = $false
            PlayStoreOnly = [bool]($UsePlayStore -and (-not $SkipShizuku)); PlayStoreResult = ''
        }
        $items += [pscustomobject]@{
            Slot = 'Shark-en'; ItemKey = 'item_shark'; Package = 'com.shark.kty'
            Repo = 'kpgc10kai/Shark-en'; Tag = 'v2.6.1'; IncludePrerelease = $false
            Manual = 'https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1'
            SkipFlag = 'SkipShark'; Skipped = [bool]$SkipShark; PlayStoreApp = $false
            TagName = ''; AssetName = ''; Url = ''; Resolved = $false
            Installed = $false; InstallFailed = $false; PlayStoreOnly = $false; PlayStoreResult = ''
        }
        $items += [pscustomobject]@{
            Slot = 'PadFont'; ItemKey = 'item_padfont'; Package = 'dev.warage.padfont'
            Repo = 'WaraGe/PadFont'; Tag = ''; IncludePrerelease = $true
            Manual = 'https://github.com/WaraGe/PadFont/releases/latest'
            SkipFlag = ''; Skipped = $false; PlayStoreApp = $false
            TagName = ''; AssetName = ''; Url = ''; Resolved = $false
            Installed = $false; InstallFailed = $false; PlayStoreOnly = $false; PlayStoreResult = ''
        }
        if ($InstallPadCTS) {
            $items += [pscustomobject]@{
                Slot = 'PadCTS'; ItemKey = 'item_padcts'; Package = 'dev.warage.padcts'
                Repo = 'WaraGe/PadCTS'; Tag = ''; IncludePrerelease = $true
                Manual = 'https://github.com/WaraGe/PadCTS/releases/latest'
                SkipFlag = ''; Skipped = $false; PlayStoreApp = $false
                TagName = ''; AssetName = ''; Url = ''; Resolved = $false
                Installed = $false; InstallFailed = $false; PlayStoreOnly = $false; PlayStoreResult = ''
            }
        }

        Write-Head (T 'head_resolve')
        foreach ($it in $items) {
            if ($it.Skipped) { continue }
            if ($it.PlayStoreOnly) { continue }
            try {
                $rel = Get-ReleaseForTarget $it
                if ($null -eq $rel) { throw (T 'err_no_release') }
                $apk = Find-ApkAsset $rel
                if ($null -eq $apk) { throw (T 'err_no_apk' @([string]$rel.tag_name)) }
                $it.TagName = [string]$rel.tag_name
                $it.AssetName = [string]$apk.name
                $it.Url = [string]$apk.browser_download_url
                $it.Resolved = $true
                Write-Ok (T 'ok_resolved' @($it.Slot, $it.TagName, $it.AssetName))
            } catch {
                Write-Bad (T 'bad_resolve' @($it.Slot, $_.Exception.Message))
                Write-Note (T 'note_manual' @($it.Manual))
                $failed++
            }
        }
        foreach ($it in $items) {
            if ($it.PlayStoreOnly) { Write-Note (T 'note_playstore_choice' @($it.Slot)) }
        }

        if ($DryRun) {
            Write-Head (T 'dryrun_head')
            foreach ($it in $items) {
                if ($it.Skipped) { continue }
                if ($it.PlayStoreOnly) {
                    Write-Host ('  [' + $it.Slot + '] Google Play: ' + $PlayStoreUrlPrefix + $it.Package)
                    continue
                }
                Write-Host ('  [' + $it.Slot + '] ' + $it.TagName)
                Write-Host ('       ' + (T 'dryrun_file' @($it.AssetName)))
                Write-Host ('       ' + (T 'dryrun_url' @($it.Url)))
                Write-Host ('       ' + (T 'dryrun_pkg' @($it.Package)))
            }
            Write-Host ''
            Write-Host ('  ' + (T 'dryrun_skip'))
            return
        }

        if ($failed -gt 0) {
            Write-Bad (T 'bad_unresolved')
            return
        }

        Write-Head (T 'head_adb')
        New-Item -ItemType Directory -Force -Path $TempDir | Out-Null
        $adb = Find-Adb
        if ($null -eq $adb) {
            $adb = Install-PlatformTools
            Write-Ok (T 'ok_adb_installed' @($adb))
        } else {
            Write-Ok (T 'ok_adb_found' @($adb))
        }

        $serial = Wait-ForDevice -Adb $adb -TimeoutSeconds 120
        if ($null -eq $serial) {
            Write-Bad (T 'bad_nodevice')
            Write-Bad (T 'bad_nodevice_hint')
            Write-Note (T 'note_devopts')
        } else {
            Write-Ok (T 'ok_device' @($serial))
        }

        if ($null -ne $serial) {
            Write-Head (T 'head_install')
            Write-Note (T 'note_coloros_pass')
            foreach ($it in $items) {
                if ($it.Skipped -or $it.PlayStoreOnly -or (-not $it.Resolved)) { continue }
                $file = Join-Path $TempDir ($it.Slot + '-' + $it.AssetName)
                try {
                    Write-Step (T 'step_downloading' @($it.AssetName, $it.TagName))
                    Invoke-WebRequest -Uri $it.Url -OutFile $file -UseBasicParsing
                    $size = (Get-Item -LiteralPath $file).Length
                    if ($size -lt 50000) { throw (T 'err_small' @($size)) }
                    Write-Step (T 'step_installing' @($it.Slot, [math]::Round($size / 1MB, 1)))
                    $outText = (Invoke-AdbCapture $adb @('-s', $serial, 'install', '-r', $file)).Text
                    if ($outText -match 'Success') {
                        Write-Ok (T 'ok_installed' @($it.Slot, $it.TagName))
                        continue
                    }
                    if (($outText -match 'INSTALL_FAILED_UPDATE_INCOMPATIBLE') -or ($outText -match 'signatures do not match') -or ($outText -match 'INSTALL_FAILED_VERSION_DOWNGRADE')) {
                        Write-Note (T 'note_conflict' @($it.Slot))
                        if ($it.Package -ne '') {
                            Write-Note (T 'note_conflict_pkg' @($it.Package))
                        } else {
                            Write-Note (T 'note_conflict_nopkg')
                        }
                        $it.InstallFailed = $true
                        continue
                    }
                    Write-Bad (T 'bad_installfail' @($it.Slot, $outText.Trim()))
                    $it.InstallFailed = $true
                } catch {
                    Write-Bad (T 'bad_installfail' @($it.Slot, $_.Exception.Message))
                    $it.InstallFailed = $true
                }
            }

            # Google Play: chosen with -UsePlayStore, or as the fallback when the Shizuku APK fails.
            $needPlay = @($items | Where-Object { $_.PlayStoreApp -and (-not $_.Skipped) -and ($_.PlayStoreOnly -or $_.InstallFailed) })
            if ($needPlay.Count -gt 0) {
                Write-Head (T 'head_playstore')
                foreach ($it in $needPlay) {
                    if ($it.InstallFailed -and (-not $it.PlayStoreOnly)) {
                        Write-Note (T 'note_playstore_fallback' @($it.Slot))
                    }
                    Write-Step (T 'step_playstore_open' @($it.Slot))
                    if (-not (Test-PlayStorePresent $adb $serial)) {
                        Write-Note (T 'note_playstore_noapp' @($it.Slot))
                        Write-Note (T 'note_playstore_manual' @(($PlayStoreUrlPrefix + $it.Package)))
                        $it.PlayStoreResult = 'noapp'
                    } elseif (Open-PlayStoreOnTablet $adb $serial $it.Package) {
                        Write-Ok (T 'ok_playstore_opened' @($it.Slot))
                        $it.PlayStoreResult = 'opened'
                    } else {
                        Write-Note (T 'note_playstore_failed' @(($PlayStoreUrlPrefix + $it.Package)))
                        $it.PlayStoreResult = 'failed'
                    }
                }
            }
        }

        # ---- 4/4 checks + summary table (PASS / FAIL / SKIP / UNKNOWN) ----
        Write-Head (T 'head_check')
        $pkgNames = @()
        if ($null -ne $serial) {
            $pkgNames = @(Get-PackageList $adb $serial)
        }
        $pkgKnown = ($pkgNames.Count -gt 0)

        $rows = New-Object System.Collections.ArrayList
        Add-Row (T 'item_adb') 'PASS' $adb
        if ($null -eq $serial) {
            Add-Row (T 'item_device') 'FAIL' (T 'detail_device_none')
        } else {
            Add-Row (T 'item_device') 'PASS' (T 'detail_device_ok' @($serial))
        }

        foreach ($it in $items) {
            $name = (T $it.ItemKey)
            $ver = ''
            $installed = $false
            if ($pkgKnown -and ($pkgNames -contains $it.Package)) {
                $installed = $true
                $it.Installed = $true
                if ($null -ne $serial) {
                    $ver = Get-PackageVersionName $adb $serial $it.Package
                }
            }
            if ($installed) {
                if (($it.Slot -eq 'KernelSU') -and ($ver -ne '') -and ($ver -notmatch '(?<![0-9])3\.3\.1(?![0-9])')) {
                    Add-Row $name 'FAIL' (T 'detail_kernelsu_wrong' @($ver))
                } else {
                    Add-Row $name 'PASS' ((T 'detail_installed' @($it.Package, $ver)).Trim())
                }
                continue
            }
            if ($it.Skipped) {
                Add-Row $name 'SKIP' (T 'detail_skipped_option' @($it.SkipFlag))
                continue
            }
            if ($it.PlayStoreResult -eq 'opened') {
                Add-Row $name 'SKIP' (T 'detail_skipped_playstore')
                continue
            }
            if (-not $pkgKnown) {
                Add-Row $name 'UNKNOWN' (T 'detail_unknown')
                continue
            }
            Add-Row $name 'FAIL' (T 'detail_not_installed')
        }

        Write-Head (T 'head_summary')
        foreach ($row in $rows) {
            $line = '  [' + $row.Status + '] ' + $row.Name + ' - ' + $row.Detail
            switch ($row.Status) {
                'PASS' { Write-Host $line -ForegroundColor Green }
                'FAIL' { Write-Host $line -ForegroundColor Red }
                'SKIP' { Write-Host $line -ForegroundColor DarkGray }
                default { Write-Host $line -ForegroundColor Yellow }
            }
        }
        $nPass = @($rows | Where-Object { $_.Status -eq 'PASS' }).Count
        $nFail = @($rows | Where-Object { $_.Status -eq 'FAIL' }).Count
        $nSkip = @($rows | Where-Object { $_.Status -eq 'SKIP' }).Count
        $nUnk = @($rows | Where-Object { $_.Status -eq 'UNKNOWN' }).Count
        Write-Host ''
        Write-Host ('  PASS ' + $nPass + ' / FAIL ' + $nFail + ' / SKIP ' + $nSkip + ' / UNKNOWN ' + $nUnk) -ForegroundColor Cyan
        if ($nFail -eq 0 -and $nUnk -eq 0) {
            Write-Ok (T 'table_allok')
        } else {
            Write-Note (T 'table_somefailed')
        }

        Write-Head (T 'head_next')
        Write-Host ('  ' + (T 'next_1'))
        Write-Host ('  ' + (T 'next_2'))
        Write-Host ('  ' + (T 'next_3'))
        Write-Host ''
        Write-Host ('  ' + (T 'tip_kernelsu'))
        Write-Host ('  ' + (T 'tip_scope'))
        Write-Host ('  ' + (T 'tip_playstore_in'))
        Write-Host ('  ' + (T 'tip_playstore' @('https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api')))
        Write-Host ('  ' + (T 'tip_readme' @($RepoUrl + '#readme')))
        Write-Host ('  ' + (T 'tip_release' @($RepoUrl + '/releases/latest')))
        Write-Host ('  ' + (T 'tip_padcts' @($PadCtsUrl)))
    } finally {
        if (Test-Path -LiteralPath $TempDir) {
            Remove-Item -LiteralPath $TempDir -Recurse -Force -ErrorAction SilentlyContinue
        }
    }
}
