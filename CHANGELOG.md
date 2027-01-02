# PadFont 변경 이력 (CHANGELOG)

PadFont의 버전별 전체 변경점입니다. 최신 릴리스 요약과 다운로드는 [README.md](README.md) · [GitHub Releases](https://github.com/WaraGe/PadFont/releases)를 참고하세요.

## v2.0.2 (2027-01-03) — GuardWire / LiquidDroid 크리스탈 유리 독 교체 · 140ms 차분한 임계 감쇠 모션 · 콤팩트 320dp 중앙 독 + 너비 설정 · #18129 insets 가드 · LiquidDroid Apache-2.0 표기 (정식)

- **하단 유리 탭바 전면 교체 (GuardWire / LiquidDroid 크리스탈 유리)**: GuardWire v0.0.2의 `AgslLens` · `CrystalGlass` · `CrystalGlassDrawable` · `Spring` · `TabBarMath` · `LiquidGlassTabBar` 6개 파일을 `dev.warage.padfont` 패키지로 이식했습니다. API 33+ 하드웨어 캔버스에서는 LiquidDroid(`NiladriHazra/LiquidDroid`, Apache-2.0)의 `Optics.kt` `LENS_SOURCE` · `lens.wgsl` AGSL 렌즈(RuntimeShader)가 굴절 립·스페큘러·포커스 링·글로우를 그리고, API 28–32·소프트웨어 캔버스·셰이더 오류에서는 순수 Canvas 크리스탈(반투명 채움 + 알파 그라데이션 스페큘러 림 + 상단 렌즈 시인 + 하단 반사 조각)로 자동 폴백합니다. `RuntimeShader` 생성·uniform·draw·Canvas 폴백·단색 폴백까지 모두 `try/catch (Throwable)`로 가드해 크래시가 없습니다.
- **팅팅거리지 않는 140ms 모션**: 기존 오버슈트 스프링을 임계 감쇠 `TabBarMath.snapValue`(140ms)로 바꾸고, 누름 리프트는 120ms `Spring.value`로 1.07× 알약 확대 + AGSL 터치 하이라이트를 구동합니다. v1.2.6~v1.3.1 터치 가드(45ms 경계 햅틱, NaN/무한 거부, 다중 터치 취소, `isTapWithin`, `wasDragging`)는 유지했습니다.
- **모노크롬 크리스탈 + 콤팩트 320dp 중앙 독**: 유리 바탕색은 `#F2F2F2`/`#101010`(캡슐) · `#D8D8D8`/`#2E2E2E`(알약) 모노크롬만 사용합니다. 독은 320dp 기본의 콤팩트 중앙 플로팅 캡슐로 바뀌고, 설정 → 하단 바 투명도 아코디언 안의 **하단 바 너비** 숫자 칸(240~720dp, 10dp 스텝, 화면 − 32dp 자동 제한, 잘못된 입력은 오류 안내·저장 차단, 초안 유지)으로 즉시 조절됩니다. 투명도 슬라이더(기본 35%)는 크리스탈 레이어 불투명도(0% 255 → 35% E0/D8·E6/E8 → 100% 기본의 48%)로 연결됩니다.
- **#18129 크래시 가드**: `MainActivity.styleSystemBars()`는 `setContentView(frame)` 이후에만 동작하고, DecorView가 미부착이면 `decor.post(this::applySystemBarsNow)`로 미루며 window/decor/insets controller null 확인 + `try/catch (RuntimeException)` 가드를 둡니다.
- **출처 표기**: `THIRD_PARTY_NOTICES.md`에 LiquidDroid(Apache-2.0) · GuardWire 크리스탈 글래스 이식 절을 추가하고 루트에 `NOTICE`를 추가했습니다.
- **버전**: `v2.0.2` (`versionName="2.0.2"`, `versionCode="71"`) · User-Agent `PadFont/2.0.2` · 서명 원래 키 `408e290b…fd239d` v3-only · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지 · 새 외부 의존성 0개 · 문자열 769키(+6: 하단 바 너비 6키, 6개 언어).
- **APK**: `PadFont-2.0.2.apk` — 675,966 bytes · 675.97 KB · 0.68 MB · SHA-256 `63208c34860eebc8dc4548da6cda01d158bbf0f9796d1b28c62c9f8d597b3846`.
- **테스트**: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,563 · Guide 733 · AppUpdater+manifest 1,288 · UI model 2,455(v2.0.2 `v202CrystalGlass` +150) · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 29 · font.sh 40 · CI 도우미 2,134(`[40] v2.0.2` +129) = **13,262체크**.
- **릴리스 노트**: [docs/releases/v2.0.2.md](docs/releases/v2.0.2.md) — GitHub `Latest` 릴리스(id `507804930`) · 실제 302 `Location` 943자 · 정책 경유 1회 다운로드 675,966 B / 317 ms / SHA 일치 · `checkLatest("2.0.1")` 872 ms `updateAvailable=true` 실측을 기록했습니다.

## v2.0.1 (2027-01-02) — 글로벌롬 Shizuku 안내 추가 (`Permission limited` → 개발자 옵션 권한 모니터링 사용 안 함 · ColorOS 16.0.7+ 글로벌롬 `Disable system optimization` 숨김 → English 설정 검색 `Turn on anyway`) · 6개 언어 가이드·PS1·문서 (정식)

- **글로벌롬 Shizuku 안내**: Shizuku가 `Permission limited`로 실패하거나 ADB 권한 부여가 거부되면 **개발자 옵션 → 권한 모니터링 사용 안 함**을 켜도록 안내합니다. **ColorOS 16.0.7+ 글로벌롬**은 항목 이름이 **`Disable system optimization`**으로 바뀌고 숨겨져 있을 수 있어, 시스템 언어를 **English**로 바꿔 설정 검색에서 찾아 켜고(**`Turn on anyway`**) 언어를 되돌리는 순서까지 적었습니다.
- **앱 가이드 (`Lang.java`)**: `guide_step1_body` · `guide_step3_body` · `guide_pc_manual` — `ko`/`en`/`zh`/`ja`/`ru`/`th` 6개 언어 모두.
- **Windows 원클릭 스크립트 (`tools/setup-windows.ps1`)**: `note_devopts` · `next_1` · `next_3` — 6개 언어 모두.
- **문서**: `GUIDE-v1.0.md`(5분 요약·수동 단계·④ 수동 설치 단계)와 7개 README(`README.md` + `docs/README.{en,zh-CN,zh-TW,ja,ru,th}.md`)의 접기 안내. README는 간결한 6개 언어 구조를 유지하고 버전·다운로드 링크만 `v2.0.1`로 갱신했습니다.
- **버전**: `v2.0.1` (`versionName="2.0.1"`, `versionCode="70"`) · User-Agent `PadFont/2.0.0`→`PadFont/2.0.1` · 서명 원래 키 `408e290b…fd239d` v3-only · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지 · 새 외부 의존성 0개.
- **APK**: `PadFont-2.0.1.apk` — 663,678 bytes · 663.68 KB · 0.66 MB · SHA-256 `8906182a2892fc6c46a2f9bf86fecbabb61c96cfc556bd93d8ee460d03b67616`.
- **테스트**: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,521(v2.0.1 +1) · Guide 733 · AppUpdater+manifest 1,288 · UI model 2,305 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 29 · font.sh 40 · CI 도우미 2,005(`[39] v2.0.1` +54) = **12,941체크**.
- **릴리스 노트**: [docs/releases/v2.0.1.md](docs/releases/v2.0.1.md) · GitHub `Latest` 릴리스와 라이브 302 검증 실측은 업로드 뒤 이 노트와 릴리스 노트에 기록합니다.

## v2.0.0 (2026-12-31) — 최종 안정화 메이저 릴리스 · 중국롬 OPD2515 전용 · 전체 버그 감사(font.sh 마지막 줄 유실 · 심볼릭 링크 소스 · 부팅 훅 디렉터리 · 다운로드 기록 레거시 시드 · 미검증 APK 잔존 · 릴리스 노트 서로게이트) · 문서 정리 (정식)

- **릴리스 성격**: OPPO Pad Mini(**OPD2515 · ColorOS 17 중국롬 CN01**)에서 **임시 루팅(`su`)으로만 동작하는 전용 시스템 폰트 앱**의 **최종 안정화 메이저 릴리스**입니다. 성욱님이 글로벌롬 설치에 성공하시고 "cts, font 같은 것 버전 이제 그만 올리고 지금까지 만든 것 다듬어서 앞버전 올려 릴리즈, 버그 있는지 마지막으로 꼼꼼히 확인"이라고 지시하셔서, 새 기능을 늘리는 대신 지금까지 만든 모든 코드·로직·UI·6개 언어·문서를 다시 감사해 고치고 버전을 `1.3.24` → **`2.0.0`** 으로 올렸습니다. **중국롬 OPD2515 기준 릴리스**이며 글로벌롬(OPD2516 등)에서는 검증하지 않았습니다.
- **① `font.sh` 마지막 줄 유실 (`read` EOF 처리)**: `mounts.list`의 마지막 줄에 개행이 없으면 POSIX `read`가 0이 아닌 값으로 돌아가 `while` 본문을 건너뛰어 그 항목이 조용히 빠졌습니다(예: 4번째 XML `fonts_ule.xml`이나 한글만 범위의 폰트 1개). `while IFS='|' read -r src dst || [ -n "$src" ]`로 마지막 부분 줄도 적용합니다.
- **② `font.sh` 심볼릭 링크 소스 거부 (경로 안전성)**: `is_allowed_source`는 문자열 접두사만 검사해 `/data/adb/padfont/` 안의 심볼릭 링크가 `-f`(링크 추적)를 통과했고, 링크 대상이 `chown`/`chcon`된 뒤 시스템 폰트/XML 위에 bind-mount될 수 있었습니다. `apply`가 마운트 전 `[ -L "$src" ]`를 확인해 `Symlink source: …`와 상태 `error: symlink source …`로 거부합니다.
- **③ `font.sh` 부팅 훅 디렉터리 생성**: `/data/adb/post-fs-data.d`가 아직 없는 기기(새 KernelSU 등)에서 `apply`가 마운트만 해 두고 부팅 훅을 조용히 건너뛰어 **콜드 리부팅 후 폰트가 되돌아갔습니다**. 실기기(비 dry) 모드에서 `mkdir -p "$BOOT_DIR"`로 표준 디렉터리를 먼저 만들고, dry 실행은 디렉터리를 만들지 않습니다.
- **④ 다운로드 기록 레거시 시드 검증 (`DownloadHistory.legacyRecord` · `MainActivity.downloadHistory`)**: v1.3.11의 단일 키(`update_last_dl_result` · `update_last_dl_at`)에서 첫 기록을 만들 때 알 수 없는 결과 코드나 범위 밖 시각(연도 3000 초과 등)도 `Record`가 그대로 받아, 카드에 `다운로드 기록 (최근 0건)` 블록과 `[기록 비우기]`(건수 1)가 뜨고 `[되돌리기]` 스냅샷은 비는 어긋남이 있었습니다. 알려진 결과 코드(대소문자·공백 정규화)와 `1..MAX_TIME_MS` 시각일 때만 시드하는 순수 헬퍼 `legacyRecord`로 통일합니다.
- **⑤ 다운로드 `.part` → 정식 이름 교체 뒤 실패 시 미검증 APK 잔존 (`MainActivity.startUpdate`)**: 다운로드가 성공해 `PadFont-<버전>.apk`로 rename된 뒤 SHA-256 검증에서 `Error`(예: OOM)가 나면 `catch (Throwable)`가 `ok=false`만 남기고 파일을 지우지 않아 검증되지 않은 APK가 정식 이름으로 남았습니다. `wroteApk`/`verified`로 이번 시도의 미검증 출력만 지우고(체크섬 불일치는 기존대로 삭제), 교체되지 않은 이전의 검증된 APK는 건드리지 않습니다.
- **⑥ 릴리스 노트 8,000자 경계 서로게이트 분리 (`MainActivity.boundedNotes`)**: `substring(0, 8000)`이 이모지 등 보충 문자를 반으로 잘라 prefs XML에 깨진 반쪽이 저장될 수 있어 `Diagnostics.clip`·`buildNotes`와 같은 규칙으로 경계 앞 하이 서로게이트를 내립니다.
- **⑦ 그 밖의 전체 재점검**: `FontInspector`(cmap format 4/12 · fvar · name · XML 패치·검증), `FontRepository`(원자 교체·부분 커밋 방지·롤백 시 `DIR/prev` 스냅샷 복원과 부팅 훅 보존·원자 `.tmp`→`mv`·청크 쓰기 32KB 상한·SELinux/readback), `AppUpdater`(16초 확인 예산·3분 다운로드 예산·3회 재시도·엄격 `.sha256`/digest·NOFOLLOW 정규 파일만 해시/캐시·URL 정책), `UpdateHistory`·`DownloadHistory`(10건 창·필터 칩 6/10키·집계 일치·`[되돌리기]` 1회·`canUndo`), `UpdateStorage`(512개 상한·최근 `.part` 보호·NOFOLLOW·디렉터리 안전), `InstallCheck`(서명 지문 집합·minSdk·같은 versionCode·설치 상태 스탬프 수명주기), `PrefsBackup`(38키 화이트리스트), `Diagnostics`(ANSI/제어/서로게이트), `NarrowLayout`(360 dp 예산·다이얼로그 85% 예산)을 다시 읽어 회귀를 확인했고, 기존 `ⓘ`/`×` 원형 아이콘·아코디언 헤더 48 dp 전체 탭·순수 `#FFFFFF`/`#000000` 배경·숫자 직접 편집과 범위 차단·십진 `KB`/`MB` 표기를 유지했습니다.
- **⑧ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` + `CHANGELOG.md` + `docs/releases/v2.0.0.md`. 6개 언어 문자열 763개 키는 누락·빈 값·플레이스홀더·미번역·중복을 다시 검사했고(변경 없음), 중국롬 OPD2515 전용 최종 안정화 릴리스 안내와 글로벌롬 미검증 범위를 한국어 README·GUIDE·릴리스 노트와 각 언어 README에 적었습니다.
- 버전: `v2.0.0` (`versionName="2.0.0"`, `versionCode="69"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.24`→`PadFont/2.0.0` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지 · 새 외부 의존성 0개.
- APK: `PadFont-2.0.0.apk` — 크기·SHA-256은 릴리스 노트에 기록.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,520 · Guide 733 · AppUpdater+manifest 1,288(v2.0.0 +13) · UI model 2,305(v2.0.0 +13) · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 29 · font.sh 40(+8) · CI 도우미 1,951(v2.0.0 +37) = **12,886체크** (v1.3.24 12,815 → +71).
- 릴리스 노트: [docs/releases/v2.0.0.md](docs/releases/v2.0.0.md) · GitHub `Latest` 릴리스와 라이브 302 검증 실측은 릴리스 업로드 뒤 문서에 기록합니다.

## v1.3.24 (2026-12-30) — `[기록 요약]` 건수 줄 압축(`summaryCountsLine` · `update_summary_counts`) · 차단된 대기 APK 업데이트 팝업 `[파일 지우기]` 바로가기(확인 창 연결 · `pendingBlockReasonText` · `pendingMetaFor`) · 설치 상태 캐시 수명주기(`lastUpdateTime` 기반 무효화 · `installedStamp` · `installedStateStale` · `noteInstalledState` · `refreshInstalledState`) · 진단 보고서에 대기 APK 정보·호환성 안내·저장 공간 정리 한 줄(15인자 `diagnostics`) · 감사 수정 (정식)

- **① `[기록 요약]` 건수 줄 압축 (`UpdateHistory.summaryCountsLine` · `DownloadHistory.summaryCountsLine` · `update_summary_counts`) — `PadGuard v0.3.16` · `PadRemote v0.1.43` 패리티**: 확인 기록은 `성공 3 · 실패 2`, 다운로드 기록은 `성공 1 · 취소 1 · 실패 2`만 적고 사유 라벨(`… ×1`)의 나열을 뺍니다(최신 10건 창, null · 모르는 결과 코드 제외). `UpdateHistory.summaryDialogBody`가 통계·추세·필터 상태 줄 아래에 `건수 · …` 줄(`update_summary_counts`, 6개 언어)을 넣고, 카드의 `summaryLine` · `countsLine`, `[진단 공유]` 머리말, 진단 보고서의 사유별 나열은 그대로입니다.
- **② 차단된 대기 APK 업데이트 팝업 `[파일 지우기]` 바로가기 (`MainActivity.pendingBlockReasonText` · `pendingMetaFor` · `showUpdateDialog`) — `SmoothOS v0.6.5` · `PadRemote v0.1.43` 패리티**: 차단된 대기 APK가 있으면 팝업 차단 콜아웃 아래에 `[파일 지우기]`(`update_dl_delete_btn` · TalkBack `update_dl_delete_a11y`) 버튼이 붙고, 누르면 팝업을 닫고 카드와 같은 확인 창(이름 · 십진 크기 · SHA-256 앞 12자) `confirmDeletePendingApk()`를 거쳐 확인을 눌렀을 때만 지웁니다. 차단 사유 문장은 카드 · 팝업 · 설치 차단 다이얼로그 · `beginInstall` 상태 줄이 `pendingBlockReasonText` 하나를 공유하고, 메타는 그 APK 자신의 것만(`pendingMetaFor`) 씁니다.
- **③ 설치 상태 캐시 수명주기 (`InstallCheck.installedStamp` · `installedStateStale`, `MainActivity.noteInstalledState` · `refreshInstalledState`) — `SmoothOS v0.6.5` · `PadRemote v0.1.43` 패리티**: 스탬프 `"versionCode|lastUpdateTime"`(모르는 값 0, 둘 다 모르면 `""`)가 바뀌면 설치 서명 지문 · 서명 지문 집합 · versionCode 캐시와 대기 APK SHA/서명/메타/설치 캐시를 한 잠금 안에서 비웁니다. `onResume`이 한 번 읽어 갱신하며 콜드 캐시 · 읽기 실패(`""`)는 아무것도 버리지 않습니다. 바뀌면 대기 APK 필드를 비우고 `refreshPendingSummary()`로 다시 채웁니다 — 카드 갱신은 여전히 `PackageManager`를 부르지 않습니다.
- **④ 진단 보고서 확장 (`UpdateHistory.diagnostics` 15인자 · `MainActivity.buildUpdateDiagnostics`) — `PadGuard v0.3.15` · `NextStop v0.1.42` 후보 3 패리티**: `받아 둔 업데이트` 줄 아래에 `대기 APK 정보 · versionCode 68 · minSdk 28`(`DownloadHistory.pendingMetaInfoLine`) · 사전 안내(`pendingCompatNotice`) · 저장 공간 정리 줄(`UpdateStorage.spaceLine`)을 한 줄씩 넣습니다. 빈 값은 생략하고 13인자 보고서는 그대로이며, 내장 줄바꿈은 한 줄로 정리하고 보고서 상한(2,000자)을 지킵니다.
- **⑤ 심층 감사 수정**: ⑴ 카드 `[업데이트 설치]`가 검증된 대기 APK가 있어도 같은 릴리스를 다시 내려받던 문제 → 알려진 릴리스의 대기 파일(`pendingMatchesKnownRelease`)이고 차단이 아니면 `beginInstall(pendingInstall)`로 바로 설치(PadGuard v0.3.16 패리티) · ⑵ `pendingInstallBlockState` · 차단 사유가 다른 파일의 `pendingApkMeta`를 빌려 쓰던 문제 → `pendingMetaFor(apk)`로 그 APK 자신의 것만, 새 대기 파일 저장 시 SHA · 서명 · 메타 필드를 비움(`beginInstall`) · ⑶ `installCompatibility`가 설치본 서명 · versionCode를 `PackageManager`에서 매번 읽던 문제 → `installedSignerFingerprints()` · `installedVersionCode()` 캐시 사용, 대기 APK 읽기도 캐시 한쪽만 맞을 때 같은 1회 읽기로 둘 다 채움 · ⑷ `summaryCountsLine`의 10건 창 · 모르는 결과 코드 제외를 회귀 테스트로 고정. 원형 `ⓘ`/`×`, 아코디언 헤더 48 dp, 순수 `#FFFFFF`/`#000000` 배경, 십진 `KB`/`MB`, 숫자 직접 편집 유지.
- **⑥ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.24, `CHANGELOG.md`, `docs/releases/v1.3.24.md`, 신규 문자열 1개(`update_summary_counts`) × 6개 언어.
- 버전: `v1.3.24` (`versionName="1.3.24"`, `versionCode="68"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.23`→`PadFont/1.3.24` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.24.apk` · 663,678 bytes = 663.68 KB = 0.66 MB · SHA-256 `218ee2094bc9e4f40b8acf9631797589d5a98816bf81a6a6e20d8d2fd60a76ba`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,520 · Guide 733 · AppUpdater+manifest 1,275 · UI model 2,292 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 29 · font.sh 32 · CI 도우미 1,914 = **12,815체크** (v1.3.23 12,711 → +104).
- 릴리스 노트: [docs/releases/v1.3.24.md](docs/releases/v1.3.24.md) · GitHub `Latest` 릴리스와 라이브 302 검증 실측은 릴리스 업로드 뒤 문서에 기록합니다.

## v1.3.23 (2026-12-30) — 저장 공간 정리 안내(`UpdateStorage` · 십진 `KB`/`MB` · 원탭 정리 · NOFOLLOW·디렉터리 안전) · 대기 APK 메타 사전 안내·성공 상세 메타 줄·차단 시 `[설치할 수 없어요]` 비활성 + `[파일 지우기]` 안내(`pendingCompatNotice` · `pendingMetaLine` · `pendingMetaInfoLine` · `InstallCheck.pendingBlock`) · `[기록 요약]` 바로가기 최근 실패 우선·교대 배분(`SummaryShortcut` · `summaryFilterShortcuts`) + `summaryCategoryLine` 0건 숨김 · 감사 수정 (정식)

- **① 저장 공간 정리 안내 (`UpdateStorage` · `MainActivity.cleanStaleUpdateFiles` · `AppUpdater.STALE_PART_AGE_MS` · `regularFileSizeNoFollow`) — `NextStop v0.1.42` · `PadGuard v0.3.15` · `SmoothOS v0.6.4` 패리티**: `cache/updates`의 오래된 `.idsig`·`.part` 잔존(`PadFont-*.apk.idsig` · `PadFont-*.apk.part`)을 찾아 양(십진 `KB`/`MB`)을 알려 주고 원탭으로 정리합니다. `scan(File, pendingFileName, nowMs)` · `totalBytes` · `clean` · `spaceLine` · `cleanButtonA11y` · `cleanToast` · `Leftover` · `CleanResult` · `MAX_SCAN_FILES = 512`. 대기 중인 APK의 동반 파일(`<pending>.idsig` · `<pending>.part`)과 최근(6시간 미만) `.part`는 보호하고, 안전한 APK 이름이 아닌 대기 이름은 아무것도 보호하지 않습니다. 디렉터리가 링크·비디렉터리면 아무것도 하지 않고, 심볼릭 링크는 링크 자체만 0바이트로 세어 링크만 삭제하며, 실제 디렉터리·특수 파일은 세지도 지우지도 않습니다. 카드에는 `저장 공간 정리 · 받아 둔 업데이트 파일 692.05 KB · 오래된 .idsig/.part 3건 1.50 KB` 한 줄(둘 다 없으면 숨김)과 잔존이 있을 때만 `[오래된 파일 정리]` 버튼(48 dp · TalkBack `오래된 .idsig·.part 파일 N건 (SIZE) 정리`, 확인·내려받기 중 비활성)이 붙습니다. 새 문자열 `update_storage_*` 10개×6개 언어.
- **② 대기 APK 메타 사전 안내·성공 상세 메타 줄·차단 시 `[설치할 수 없어요]` 비활성 + `[파일 지우기]` 안내 (`UpdateHistory.pendingCompatNotice`, `DownloadHistory.pendingMetaLine`·`pendingMetaInfoLine`·`pendingCompatNotice`·9인자 `detailMessage`, `InstallCheck.MIN_SDK`·`SAME_VERSION`·`pendingBlock`·`isBlocked`, `MainActivity.installedVersionCode`·`pendingInstallBlockState`·`showInstallBlockedDialog(reason, apk)`·`beginInstall`) — `SmoothOS v0.6.4` · `PadCTS v1.3.25` · `NextStop v0.1.42` 패리티**: APK의 `minSdk`가 이 기기 API보다 높거나 `versionCode`가 설치본과 같으면 카드 캡션·업데이트 팝업·차단 다이얼로그가 미리 알리고, 설치 검사 사유(서명·다운그레이드·패키지) → minSdk → 같은 versionCode 순서로 한 번에 판정합니다(모르는 값 0은 차단하지 않음, minSdk 우선, 999·9,999,999,999로 다듬음). 차단이면 카드·팝업의 기본 CTA를 비활성 `[설치할 수 없어요]`(`update_install_blocked_btn`, 0.45 alpha)로 바꾸고 경고 콜아웃에 사유와 `update_pending_delete_hint`(`[파일 지우기]로 지우고 공식 릴리스를 다시 확인해 주세요.`)를 붙입니다. 성공 상세·복사 본문은 9인자 `detailMessage`로 `대기 APK 정보 · versionCode 67 · minSdk 28`(`update_pending_meta_line`)과 사전 안내를 서명 키 줄 아래에 보여 줍니다. `installedVersionCode()`는 프로세스 수명 캐시(양수만), `pendingInstallBlockState`는 캐시만으로 계산해 렌더 경로에서 아카이브를 다시 읽지 않습니다. 새 문자열 `update_pending_*` 4개·`update_install_blocked_btn`×6개 언어.
- **③ `[기록 요약]` 바로가기 최근 실패 우선·교대 배분 + `summaryCategoryLine` 0건 숨김 (`UpdateHistory.SummaryShortcut`·`summaryFilterShortcuts`, `MainActivity.showUpdateSummaryDialog`, `update_summary_shortcut_a11y`) — `PadGuard v0.3.15` · `NextStop v0.1.42` 패리티**: 남은 자리가 1개이고 양쪽 모두 실패 분류가 있으면 가장 최근 실패가 더 새로운 쪽이 먼저(같은 시각이면 확인 우선), 2개 이상이면 확인 → 다운로드 → 확인 … 교대 배분합니다(최대 2개 · 전체 6버튼 이하). 바로가기 버튼은 각 블록의 5건 접기(`update_history_open`/`update_dl_history_open`)를 펼치고 TalkBack `필터 적용: {1}` 설명을 붙입니다. 확인·다운로드 요약 분류 줄이 1건 이상인 분류만 적고 0건 분류를 적지 않는 것을 회귀 테스트(무작위 600회 대조 포함)로 고정했습니다.
- **④ 심층 감사 수정**: ⑴ `showInstallBlockedDialog`가 설치 대상 APK가 아니라 이전 `pendingInstall`/`pendingApkMeta`로 설명해 minSdk·같은 versionCode 안내가 빈 제목으로 떨어지던 문제 → 설치 대상 `apk`를 받아 `pendingInstall == apk`면 `pendingApkMeta`, 아니면 `pendingMetaCache`의 그 파일 메타로 설명 · ⑵ `beginInstall`의 차단 상태 줄이 minSdk·같은 versionCode 차단에서 비어 있던 문제(`InstallCheck.statusKey` 빈 값) → 사전 안내 문장(없으면 `update_blocked_title`)으로 채움 · ⑶ 저장 공간 정리가 `AppUpdater.deletePendingUpdateFile`을 쓰면 `safeApkName`이 `.idsig`/`.part` 이름을 거부해 지우지 않고 성공(true)으로 보고하는 함정 → `UpdateStorage`가 링크/일반 파일(NOFOLLOW)만 직접 unlink하고 디렉터리·특수 파일은 실패로 셈 · ⑷ 차단 판정을 렌더 경로에서 새 아카이브 읽기 없이(`pendingInstallBlockState` · `readPendingArchive` 미호출) 계산하도록 고정. 원형 `ⓘ`/`×`, 아코디언 헤더 48 dp, 순수 `#FFFFFF`/`#000000` 배경, 십진 `KB`/`MB`, 숫자 직접 편집 유지.
- **⑤ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.23, `CHANGELOG.md`, `docs/releases/v1.3.23.md`, 신규 문자열 16개 × 6개 언어.
- 버전: `v1.3.23` (`versionName="1.3.23"`, `versionCode="67"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.22`→`PadFont/1.3.23` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.23.apk` · 659,582 bytes = 659.58 KB = 0.66 MB · SHA-256 `8dd9a0e27f0a25a861fa915762ff9983906feb32673f6a52da62bfad2015fe92`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,513 · Guide 733 · AppUpdater+manifest 1,255 · UI model 2,273 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 29 · font.sh 32 · CI 도우미 1,856 = **12,711체크** (v1.3.22 12,260 → +451).
- 릴리스 노트: [docs/releases/v1.3.23.md](docs/releases/v1.3.23.md) · GitHub `Latest` 릴리스와 라이브 302 검증 실측은 릴리스 업로드 뒤 문서에 기록합니다.

## v1.3.22 (2026-12-30) — TLS 전용 분류 칩·건수 분리(`FILTER_TLS` · `update_dl_class_tls`) · 확인 기록 다음 행동에 선택한 실패 분류 우선 적용(`categoryNextAction` · `update_next_other`) · 분류 칩 다시 탭 시 `전체` 해제(`toggleSelection`) · `[되돌리기]` 확인 창 재생성 유지(`undoDialogKind` · `canUndo` · `dialogDismissHook`) · 감사 수정 (정식)

- **① TLS 전용 분류 칩·건수 분리 (`UpdateHistory.FILTER_TLS` · `DownloadHistory.FILTER_TLS = "tls"`, `categoryLabel` · `failureCategory` · `failureClassOf` · `filterLabel`, `update_dl_class_tls`) — `PayCal v0.6.9` 패리티**: 확인 기록 실패 분류가 6키(`403 · 5xx · timeout · offline · tls · other`), 다운로드 기록이 10키(`all · ok · http403 · http5xx · timeout · checksum · shaasset · space · tls · other`)가 되어 TLS(`update_reason_tls`) 실패가 `그 밖의 실패`와 따로 `TLS` 칩·건수·바로가기(`확인 · TLS 1` / `다운로드 · TLS 1`)로 셉니다(시간 초과·HTTP가 먼저, `sha` 결과·공간 부족이 먼저). 짧은 칩 라벨 `TLS`(6개 언어 `update_dl_class_tls`), `isValidFilter` · `migrateStoredFilter` · `normalizeFilter` · `PrefsBackup` 백업/복원이 `tls`를 받습니다.
- **② 확인 기록 다음 행동에 선택한 실패 분류 우선 적용 + `그 밖의 실패` 전용 다음 행동 (`UpdateHistory.categoryNextActionKey` · `categoryNextAction`, `update_next_other`, `nextAction` · `nextActionKey`) — `PadGuard v0.3.14` · `PayCal v0.6.9` · `PadRemote v0.1.41` 패리티**: 분류 필터 6키마다 다음 행동 한 문장을 두고(`categoryNextAction`), 카드·업데이트 팝업 callout은 분류 필터가 선택돼 있으면 그 문장을 먼저 씁니다. 남은 비어 있지 않은 실패(응답 형식·차단·403 아닌 HTTP 4xx·미분류)와 사유가 빈 실패 기록에 `update_next_other`를 돌려줍니다(빈 문자열만 빈 값). 새 문자열 `update_next_other` 6개 언어.
- **③ 분류 칩 다시 탭 시 `전체`로 해제 (`UpdateHistory.toggleSelection` · `DownloadHistory.toggleSelection`, `MainActivity` 카드 칩 클릭) — `SmoothOS v0.6.3` · `PadRemote v0.1.41` 패리티**: 이미 선택된 실패 분류 칩을 다시 누르면 `전체`로 돌아가고 다른 칩은 그대로 선택합니다(전체·성공·실패 기본 칩은 예전 그대로).
- **④ `[되돌리기]` 확인 창 화면 재생성 유지 (`MainActivity.undoDialogKind` · `dialogDismissHook` · `attachDialogDismissHook` · `restoreUndoDialogAfterRecreate` · `undoableCheckHistoryCount` · `undoableDownloadHistoryCount`, `UpdateHistory.canUndo` · `DownloadHistory.canUndo`) — `PadGuard v0.3.14` · `PadCTS v1.3.24` · `PayCal v0.6.9` 패리티**: `undoDialogKind`("check"/"download"/"")를 `onSaveInstanceState`의 `undoDialog`로 저장하고 `onCreate`에서 `check`·`download`만 복원해 `render()`·`refreshStatus()` 뒤 `restoreUndoDialogAfterRecreate()`가 각 기록 잠금 안의 `canUndo`(보관분 있음·건수>0·비어 있음)를 확인해 창을 다시 띄웁니다. 일회용 `dialogDismissHook`이 어떤 닫힘에서도 기억을 지웁니다.
- **⑤ 심층 감사 수정**: `DownloadHistory.categoryCountsLine`이 모르는 결과 코드를 최신 10건 창에 넣어 세어 `failureCount`·칩과 어긋나던 문제(창 전에 건너뛰도록 수정) · `filterShortcutLabel`이 분류 키가 아닌 필터에도 라벨을 만들던 문제(비분류는 빈 문자열) · `[기록 요약]` 바로가기가 각 블록의 5건 접기(`update_history_open`/`update_dl_history_open`)를 펼치지 않던 문제 · `undoClearDownloadHistory`만 `trim().isEmpty()`로 빈 기록을 판정하던 문제(`DownloadHistory.parse(...).isEmpty()`로 통일). 원형 `ⓘ`/`×`, 아코디언 헤더 48 dp, 순수 `#FFFFFF`/`#000000` 배경, 십진 `KB`/`MB`, 숫자 직접 편집 유지.
- **⑥ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.22, `CHANGELOG.md`, `docs/releases/v1.3.22.md`, 신규 문자열 2개 × 6개 언어(`update_next_other` · `update_dl_class_tls`).
- 버전: `v1.3.22` (`versionName="1.3.22"`, `versionCode="66"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.21`→`PadFont/1.3.22` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.22.apk` · 655,486 bytes = 655.49 KB = 0.66 MB · SHA-256 `4a7c1f92b0025ed5073a7fcf1b8de6b37f446c1a6f4ebc17c28e4099c087eaac`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,401 · Guide 733 · AppUpdater+manifest 1,124 · UI model 2,151 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 29 · font.sh 32 · CI 도우미 1,770 = **12,260체크** (v1.3.21 12,147 → +113).
- 릴리스 노트: [docs/releases/v1.3.22.md](docs/releases/v1.3.22.md) · GitHub `Latest` 릴리스와 라이브 302 검증 실측은 릴리스 업로드 뒤 문서에 기록합니다.

## v1.3.21 (2026-12-30) — 확인·다운로드 필터 pref 정리 강화(`migrateStoredFilter` · `cleanUpdateFilterPrefs`) · 확인 기록 10건 카드 6건 이상 기본 5건 접힘 + `[자세히 보기]` · 다운로드 실패 줄 `HTTP 503 (HTTP 5xx)` 라벨 병기 · TLS `보안 연결 실패` 통일 · `[기록 요약]` 분류 바로가기 버튼(최대 2개, 전체 ≤6버튼) · 감사 수정 (정식)

- **① 필터 pref 정리 강화 (`UpdateHistory.migrateStoredFilter(Object)`, `DownloadHistory.PREF_FILTER`·`MAX_FILTER_CHARS`·`isValidFilter`·`sanitizeStoredFilter`·`migrateStoredFilter`, `MainActivity.cleanUpdateFilterPrefs`) — `PadCTS v1.3.23`·`PayCal v0.6.8` 패리티**: 시작 시 1회 `migrateStoredFilter`가 정확한 유효 키는 그대로 두고, 앞뒤 공백이 붙은 유효 키(`" 5xx "` · `" http5xx "`)는 정확한 키로 한 번만 이전하며, 문자열이 아니거나 미지·길이 초과(17자↑) 값은 빈 문자열을 돌려줘 호출자가 pref를 지웁니다. `DownloadHistory`에도 같은 헬퍼(9개 키 정확 일치, 은퇴한 `fail` 거부, `normalizeFilter` 16자 상한)를 두고, `cleanCheckFilterPref`를 넓힌 `cleanUpdateFilterPrefs`가 onCreate에서 확인 필터(`update_history_filter`)·다운로드 필터(`update_download_history_filter`)·v1.3.9~v1.3.18 레거시 키(`update_check_history_filter`)를 한 번에 정리합니다. 카드·`[기록 요약]`은 다운로드 필터를 `sanitizeStoredFilter` → `effectiveFilter`로 읽습니다.
- **② 확인 기록 10건 카드 6건 이상 기본 5건 접힘 + `[자세히 보기]` (`UpdateHistory.COLLAPSED_VISIBLE_RECORDS = 5`·`MIN_COLLAPSE_RECORDS = 6`, `collapsible`, `visibleRecords`, `toggleLabel`, `toggleA11y`, `update_history_open`) — `SmoothOS v0.6.2`·`PayCal v0.6.8` 패리티**: 필터 적용 후 확인 기록이 6건 이상이면 업데이트 카드(와 팝업)가 최신 5건만 접어 보여 주고 `[자세히 보기]`/`[접기]`로 최대 10건을 펼칩니다(5건 이하는 전부 표시, v1.3.11의 3건 이상→최신 1건 접힘을 바꿈). 펼침 상태는 `update_history_open`에 기억하고 접을 수 없게 되거나 `[기록 비우기]`에서 지웁니다. TalkBack `확인 기록 10건 자세히 보기`/`접기`, 진단 `collapseStateLine` `접힘 · 5건 표시`/`펼침 · 10건 표시`/`전체 표시 · 5건`. `update_history_more`/`less`를 `자세히 보기`/`접기` 6개 언어로 맞췄습니다.
- **③ 다운로드 실패 줄 `HTTP 503 (HTTP 5xx)` 라벨 병기 · TLS `보안 연결 실패` 통일 (`UpdateHistory.reasonLabel`, `DownloadHistory.line`·`detailTitle`·`newestFailureLabel`·`countsLine`) — `SmoothOS v0.6.2`·`PadRemote v0.1.40` 패리티**: HTTP 5xx(500~599)는 상태 코드와 분류를 함께(`HTTP 503 (HTTP 5xx)` · `HTTP 500 / timed out` → `HTTP 500 (HTTP 5xx)`), 404·429·`myhttp 500`은 그대로입니다. 확인·다운로드 줄·`lastDownloadLine`·`countsLine`·`summaryLine` 사유 건수·`newestFailureLabel`이 같은 이름을 쓰고, TLS는 줄 라벨과 상세 제목 모두 `보안 연결 실패`(`다운로드 실패 상세 · 보안 연결 실패`)입니다. HTTP 5xx 상세 제목은 분류 이름 `다운로드 실패 상세 · HTTP 5xx` 유지. 최근 실패만 `[다시 다운로드]`(`retryable`·`isNewestFailure`) 게이트를 점검·보강했습니다.
- **④ `[기록 요약]` 분류 건수 → 카드 필터 바로가기 버튼 (`UpdateHistory`·`DownloadHistory.visibleFailureClasses`·`filterShortcutLabel`, `MainActivity.SUMMARY_MAX_FILTER_SHORTCUTS = 2`·`SUMMARY_MAX_BUTTONS = 6`) — `SmoothOS v0.6.2`·`PayCal v0.6.8`·`PadRemote v0.1.40` 패리티**: 1건 이상 있는 확인 실패 분류 → 다운로드 실패 분류 순으로 `확인 · HTTP 5xx 1` / `다운로드 · HTTP 5xx 1` 바로가기를 붙이고(최대 2개, 기본 버튼 + 바로가기 ≤ 6버튼), 누르면 그 칩을 켜고 기록 영역을 펼쳐(`update_records_open=true`) 다시 그립니다. 새 문자열 `update_filter_shortcut_check` · `update_filter_shortcut_dl` 6개 언어.
- **⑤ 심층 감사 수정**: `UpdateHistory.lastDownloadLine`이 `reasonLabel(sanitizeError(detail))`로 200자 상세를 120자로 자른 뒤 분류해 120자 뒤의 HTTP 상태·TLS 문구를 못 잡던 문제 → `reasonLabel(detail)`(classifyText 400자)로 수정 · `DownloadHistory.isNewestFailure`가 `shaExpected`/`shaActual`을 비교하지 않아 시각·사유가 같은 다른 체크섬 실패를 최신 실패로 오인하던 문제 수정 · `DownloadHistory.normalizeFilter` 16자 상한 추가 · 다운로드 필터 읽기 `sanitizeStoredFilter` → `effectiveFilter` 통일 · 확인·다운로드 필터 pref 정리 `cleanUpdateFilterPrefs` 통합. 원형 `ⓘ`/`×`, 아코디언 헤더 48 dp, 순수 `#FFFFFF`/`#000000` 배경, 십진 `KB`/`MB`, 숫자 직접 편집 유지.
- **⑥ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.21, `CHANGELOG.md`, `docs/releases/v1.3.21.md`, 신규 문자열 2개 × 6개 언어(`update_filter_shortcut_check`·`update_filter_shortcut_dl`), 토글 문구 2개(`update_history_more`·`update_history_less`) 6개 언어 갱신.
- 버전: `v1.3.21` (`versionName="1.3.21"`, `versionCode="65"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.20`→`PadFont/1.3.21` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.21.apk` · 651,390 bytes = 651.39 KB = 0.65 MB · SHA-256 `bdfa6ace6e05edc1a1eeb7202873b54ce0fa689543e32dcf6dfe4ad675e47bb7`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,387 · Guide 733 · AppUpdater+manifest 1,097 · UI model 2,136 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 29 · font.sh 32 · CI 도우미 1,713 = **12,147체크** (v1.3.20 12,046 → +101).
- 릴리스 노트: [docs/releases/v1.3.21.md](docs/releases/v1.3.21.md) · GitHub `Latest` 릴리스와 라이브 302 검증 실측은 릴리스 업로드 뒤 문서에 기록합니다.

## v1.3.20 (2026-12-30) — 확인 기록 실패 분류 필터 칩(HTTP 403·HTTP 5xx·시간 초과·오프라인·그 밖의 실패) · 지운 기록 1회 `[되돌리기]` · HTTP 5xx·TLS 전용 다음 행동·재시도 · 다운로드 10건 카드 5건 접힘 + `[자세히 보기]` · 다운로드 상세·설치 차단·업데이트 팝업 `GlassDialogBox` + `dialogBoxCapPx` 바닥값 예산 · 400자 분류 감사 수정 (정식)

- **① 확인 기록 실패 분류 필터 칩 (`UpdateHistory.FILTER_HTTP_403`·`FILTER_HTTP_5XX`·`FILTER_TIMEOUT`·`FILTER_OFFLINE`·`FILTER_OTHER`, `failureCategory`, `visibleCategoryFilters`, `effectiveFilter`, `categoryCountsLine`, `summaryCategoryLine`, `diagShareCheckLine`, `MainActivity`) — `PayCal v0.6.6`·`PadCTS v1.3.22`·`PadRemote v0.1.39` 패리티**: 확인 기록 필터를 `전체 · 성공 · 실패` 3칩에서 `HTTP 403` · `HTTP 5xx` · `시간 초과` · `오프라인` · `그 밖의 실패` 5개 실패 분류 칩으로 넓혔습니다(`403`·`5xx`·`timeout`·`offline`·`other` 키, `MAX_FILTER_CHARS` 16). `failureCategory`가 모든 실패를 정확히 한 분류에 넣고(HTTP 403 → 403, HTTP 500~599 → 5xx, 시간 초과 → timeout, 오프라인 → offline, TLS·응답 형식·차단·`myhttp 500`·다른 4xx·빈 사유 → other), `isHttp5xx`는 단어 경계 `HTTP 5xx`만 인정합니다. `effectiveFilter`는 `전체/성공/실패`는 유지하고 사라진 실패 분류만 `전체`로 되돌리며(빈 기록에서는 복원 분류 보존), `visibleCategoryFilters`는 1건 이상인 분류만 그려 0건 고아 칩이 없습니다. `categoryCountsLine`(0건 포함, 실패 없으면 `실패 없음`) · `diagShareCheckLine`(`확인 실패 분류: …`) · `summaryCategoryLine`(1건 이상 분류만) · 4인자 `summaryDialogBody(checks, downloads, checkFilter, downloadFilter)`(각 `필터 선택: …` 상태 줄 + 실패 분류 줄, 2인자는 필터 줄 없음). 5인자 `diagShareBody` 머리말은 3줄(첫 줄 · 확인 실패 분류 · 다운로드 실패 분류)이 됩니다. `count()`는 `filter().size()`로 통일.
- **② 지운 기록 1회 되돌리기 (`MainActivity.clearCheckHistory`·`undoClearCheckHistory`·`clearDownloadHistory`·`undoClearDownloadHistory`·`showCheckHistoryUndoDialog`·`showDownloadHistoryUndoDialog`, `UpdateHistory.clearUndoTitle`/`clearUndoBody`/`undoDoneToast`/`undoNoneToast`, `DownloadHistory.clearUndoTitle`/`clearUndoBody`) — `PayCal v0.6.6`·`PadCTS v1.3.22` 패리티**: `[기록 비우기]` 직후 `확인 기록을 지웠습니다` / `다운로드 기록을 지웠습니다` 확인 창이 뜨고 `[되돌리기]`로 지운 기록을 원문 그대로 한 번만 복원합니다. 스냅샷(원문 JSON + 건수)은 기존 `CHECK_HISTORY_LOCK` · `UPDATE_DOWNLOAD_HISTORY_LOCK` 안에서 보관·소비하고, 그사이 새 기록이 있으면 덮어쓰지 않고 `되돌릴 기록이 없어요.`만 안내합니다. v1.3.13 레거시 단일 키만 남은 다운로드 기록도 구조화 JSON으로 스냅샷에 담아 복원하며, `[기록 비우기]`는 `update_dl_history_open`도 지웁니다.
- **③ HTTP 5xx · 오프라인/TLS 전용 다음 행동·재시도 (`UpdateHistory.nextActionKey`, `DownloadHistory.nextAction`·`detailTitle`·`retryable`)**: 확인 실패 다음 행동에 `update_next_5xx` · `update_next_tls`, 다운로드 실패 다음 행동에 `update_dl_next_5xx` · `update_dl_next_tls`가 붙습니다(오프라인·403·시간 초과 문구는 그대로). 다운로드 실패 상세 제목은 HTTP 5xx를 코드 하나 대신 클래스 이름 `다운로드 실패 상세 · HTTP 5xx`로 씁니다. `retryable`은 5xx·TLS·오프라인·시간 초과·체크섬 실패를 허용하고 최신 5xx 실패 상세에 `[다시 다운로드]`가 붙습니다.
- **④ 다운로드 10건 카드 5건 기본 접힘 + `[자세히 보기]` (`DownloadHistory.COLLAPSED_VISIBLE_RECORDS = 5`, `MIN_COLLAPSE_RECORDS = 6`, `collapsible`, `visibleRecords`, `toggleLabel`, `toggleA11y`, `MainActivity.P_UPDATE_DL_HISTORY_OPEN`) — `PadCTS v1.3.22` 패리티**: 필터 적용 후 일치 기록이 6건 이상이면 최신 5건만 그리고 `[자세히 보기]`/`[접기]`로 최대 10건을 펼칩니다(`update_dl_history_open`, 5건 이하는 전부 표시, 접을 수 없게 되면 pref 제거). TalkBack `다운로드 기록 N건 자세히 보기`/`접기`.
- **⑤ 다운로드 상세 · 설치 차단 · 업데이트 팝업 `GlassDialogBox` · `CappedScrollView` + `dialogBoxCapPx` 바닥값 예산 통합 (`NarrowLayout.dialogBoxCapPx`, `MainActivity.GlassDialogBox`·`showDownloadHistoryDetail`·`showInstallBlockedDialog`·`showUpdateDialog`) — `v1.3.19` 후보 2 · `PadRemote v0.1.39`·`PadCTS v1.3.21` 패리티**: `dialogBoxCapPx(measureCapPx, chromePx, scrollMaxPx)` = max(예산, 고정 크롬 + 스크롤 최대)로, 고정 영역 + 72 dp 스크롤 바닥값이 85% 예산을 넘는 짧은 화면에서는 상자를 그만큼 늘려 하단 버튼을 지킵니다. `GlassDialogBox.onMeasure`는 스크롤 최대치를 한 번 계산해 `scroll.setMaxHeight(scrollMax)`로 넘기고 `dialogBoxCapPx`로 상자 상한을 넓힙니다. 다운로드 상세(본문 선택 복사 유지) · 설치 차단(본문 선택 복사) · 업데이트 팝업(릴리스 노트·대기 APK·확인 기록은 스크롤, `[나중에]`/`[업데이트]` 행은 하단 고정)이 같은 예산을 씁니다.
- **⑥ 심층 감사 수정**: `UpdateHistory.failureReasonKey`·`httpStatus`가 표시용 120자 클립만 검사해 200자 다운로드 사유의 120자 뒤 HTTP 상태를 잘못 분류하던 문제 → 분류 전용 `classifyText`(`MAX_CLASSIFY_CHARS = 400`)로 수정 · `clearDownloadHistory` 레거시 단일 키 스냅샷을 `DownloadHistory.append`로 구조화 JSON화 · 되돌리기 스냅샷 1회 소비·새 기록 시 덮어쓰기 금지(기존 잠금 안) · `count()` ↔ `filter()` 규칙 통일 · `PrefsBackup.isValidFilter`가 `UpdateHistory.isValidFilter`를 써서 새 분류 5키 백업·복원(38키 유지, 옛 `fail` 거부). 원형 `ⓘ`/`×`, 아코디언 헤더 48 dp, 순수 `#FFFFFF`/`#000000` 배경, 십진 `KB`/`MB`, 숫자 직접 편집 유지.
- **⑦ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.20, `CHANGELOG.md`, `docs/releases/v1.3.20.md`, 신규 문자열 18개 × 6개 언어(`update_diag_check_classes`·`update_summary_check_classes`·`update_summary_dl_classes`·`update_hist_filter_empty_cat`·`update_undo_btn`·`update_check_undo_title`·`update_check_undo_body`·`update_dl_undo_title`·`update_dl_undo_body`·`update_undo_done`·`update_undo_none`·`update_dl_history_toggle_a11y`·`update_dl_history_more`·`update_dl_history_less`·`update_next_5xx`·`update_next_tls`·`update_dl_next_5xx`·`update_dl_next_tls`).
- 버전: `v1.3.20` (`versionName="1.3.20"`, `versionCode="64"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.19`→`PadFont/1.3.20` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.20.apk` · 651,390 bytes = 651.39 KB = 0.65 MB · SHA-256 `c4352ec3c27da2c14c956c51088d9422de13e780b0ae43629117ac817ff298b7`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,373 · Guide 733 · AppUpdater+manifest 1,070 · UI model 2,127 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 29 · font.sh 32 · CI 도우미 1,662 = **12,046체크** (v1.3.19 11,801 → +245).
- 릴리스 노트: [docs/releases/v1.3.20.md](docs/releases/v1.3.20.md) · GitHub `Latest` 릴리스와 라이브 302 검증 실측은 릴리스 업로드 뒤 문서에 기록합니다.

## v1.3.19 (2026-12-30) — 설치 직전 호환성 검사 아카이브 1회 읽기 공유 · 기록 10건(16,384자·drop-oldest) · 확인 기록 필터 재시작 유지(`update_history_filter`) · `[진단 공유]` 머리말 실패 분류별 건수·성공률 추세 · 빈 기록 고아 칩 방지 · `[기록 요약]` 스크롤 상한 감사 수정 (정식)

- **① 설치 직전 호환성 검사 아카이브 1회 읽기 통합 (`AppUpdater.InstallArchive`, `AppUpdater.InstallArchiveCache`, `MainActivity.readPendingArchive`·`installCompatibility`·`refreshPendingSummary`) — `v1.3.18` 후보 2**: `PackageManager.getPackageArchiveInfo`는 앱 전체에서 `readPendingArchive`의 1곳(API 33+ / 이하 2분기)뿐이며, 같은 1회 결과에서 패키지명·서명 이력 지문(`signerFingerprints`)·버전 코드까지 `InstallArchive`로 뽑습니다. `installCompatibility`는 `InstallArchiveCache`(경로·크기·수정 시각 키, `SignerCache.cacheKey` 공유, `hits`/`misses`, 링크·디렉터리·0바이트 거부·불일치 즉시 삭제)를 먼저 보고 미스일 때만 `readPendingArchive` 1회로 채워 설치 직전에 아카이브를 두 번 읽지 않습니다. `refreshPendingSummary`가 서명·메타·설치 캐시 3개를 함께 채우고 대기 파일 없음 · `[파일 지우기]` · 새 다운로드에서 함께 비웁니다.
- **② 기록 한도 10건 (`UpdateHistory`·`DownloadHistory`) — `PadCTS v1.3.21`·`SmoothOS v0.6.0`·`PadGuard v0.3.12`·`PayCal v0.6.5` 패리티**: 확인 기록 `MAX_RECORDS` 5→**10**, 다운로드 기록 3→**10**, `MAX_RAW_CHARS` 4,096→**16,384**. `append`는 직렬화 결과가 상한을 넘으면 오래된 기록을 하나씩 버리는 **drop-oldest 가드**(`serialize` 헬퍼)를 두어 다음 읽기가 전체를 손상으로 거부하지 않게 합니다. 기존 3건·5건 기록은 그대로 읽고(`parse`), 11건 이상의 목록을 넘겨도 `filter`/`count`/`summaryLine`/`filterStateLine`/`toggleA11y`/`statsLine`/`countsLine`/`trendLine`/`categoryCountsLine`/`recordsSummary`가 **최신 10건 창**에서만 셉니다.
- **③ 확인 기록 필터 재시작 유지 (`UpdateHistory.PREF_FILTER`·`MAX_FILTER_CHARS`·`isValidFilter`·`sanitizeStoredFilter`·`effectiveFilter`, `MainActivity.cleanCheckFilterPref`·`CHECK_HISTORY_LOCK`) — `PadCTS v1.3.20`·`PadGuard v0.3.12` 패리티**: 확인 기록 필터를 이웃 앱과 같은 `update_history_filter` 키(ui prefs, 16자 상한, `all`/`success`/`failure`만)로 저장합니다. 시작 시 `cleanCheckFilterPref`가 손상·미지 값을 지우고 v1.3.9~v1.3.18의 `update_check_history_filter`를 새 키로 **1회 이전**한 뒤 옛 키를 제거합니다. `[기록 비우기]`는 필터를 `전체`로 되돌리고, 확인 기록 append와 clear를 `CHECK_HISTORY_LOCK`으로 직렬화해 진행 중 확인이 지운 목록을 되살리지 못하게 했습니다. `PrefsBackup.FILTER_KEY`도 새 키를 쓰고, 구 백업의 옛 키는 복원 시 새 키로 매핑합니다(새 키가 함께 있으면 새 키 우선, 내보내기에는 옛 키 없음).
- **④ `[진단 공유]` 머리말 실패 분류별 건수·성공률 추세 줄 (`DownloadHistory.categoryCountsLine`, `UpdateHistory.diagShareDownloadLine`, 5인자 `diagShareBody`) — `PadCTS v1.3.21`·`PadGuard v0.3.12`·`PayCal v0.6.5` 패리티**: 공유 본문 머리말 둘째 줄에 `다운로드 실패 분류: HTTP 403 1 · HTTP 5xx 0 · 시간 초과 1 · 체크섬 불일치 0 · 체크섬 파일 손상 0 · 저장 공간 부족 0 · 그 밖의 실패 0 · 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)`이 붙습니다(실패가 없으면 `실패 없음`, 1건이면 추세 생략, 다운로드 기록 없음·null이면 기존 4인자 본문 그대로). `shareUpdateDiagnostics`가 저장된 다운로드 기록을 넘겨 줍니다. 새 문자열 `update_dl_no_failures`·`update_diag_dl_classes`(6개 언어).
- **⑤ 빈 기록 복원 필터 고아 칩 방지 (`DownloadHistory.visibleFilters`) — `PayCal v0.6.6` 패리티**: 칩은 `전체`·`성공`과 0건보다 많이 있는 실패 분류만 그립니다. 기록이 사라진 필터는 `effectiveFilter`가 `전체`로 되돌리고, 빈 기록에서 복원된 실패 분류 필터(보존됨)는 0건 고아 칩으로 그려지지 않습니다. 첫 일치 기록이 들어오면 그 칩이 건수 배지와 함께 나타납니다.
- **⑥ `[기록 요약]` 다이얼로그 본문 스크롤 상한 (`NarrowLayout.dialogMaxHeightPx`·`dialogScrollMaxPx`·`dialogVisibleScrollPx`, `MainActivity.GlassDialogBox`·`CappedScrollView`) — `PadCTS v1.3.21`·`SmoothOS v0.6.0` 패리티**: `[기록 요약]` 상자가 화면 높이의 **85%**(`DIALOG_MAX_HEIGHT_PERCENT = 85`)를 넘지 않고, 스크롤 자식 밖의 고정 영역(패딩·제목·최대 5개 세로 버튼)을 먼저 측정해 남은 예산(최소 72 dp, `DIALOG_MIN_SCROLL_DP`)을 본문 `CappedScrollView`에 넘깁니다. 짧은 화면·큰 글꼴에서도 `[복사]`·`[확인 기록 지우기]`·`[다운로드 기록 지우기]`·`[공유]`·`[닫기]`가 잘리지 않습니다(본문 선택 복사 유지).
- **⑦ 심층 감사 수정**: 확인 기록 필터 `update_history_filter` 이전·정리(`cleanCheckFilterPref`) · `recordCheckHistory`↔`clearCheckHistory` 경합 `CHECK_HISTORY_LOCK` · `UpdateHistory.wholeNumber`가 지수·소수 리터럴(`1.7e12`)을 받던 문제를 정수 리터럴만 허용하도록 수정 · `DownloadHistory.validCount`/`countsLine`/`statsLine`·`UpdateHistory.recordsSummary`가 알 수 없는 결과 코드(`""`)를 세던 문제 수정 · 다운로드 기록 `[기록 비우기]`가 필터를 `전체`로 저장(고아 필터 방지) · `buildUpdateDiagnostics`/`shareUpdateDiagnostics`/업데이트 팝업이 저장 필터를 `sanitizeStoredFilter`+`effectiveFilter`로 읽도록 정리 · `[진단 공유]`가 필터·기록을 한 번 읽어 쓰도록 정리. 원형 `ⓘ`/`×`, 아코디언 헤더 48 dp, 순수 `#FFFFFF`/`#000000` 배경, 십진 `KB`/`MB`, 숫자 직접 편집 유지.
- **⑧ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.19, `CHANGELOG.md`, `docs/releases/v1.3.19.md`, 신규 문자열 2개 × 6개 언어(`update_dl_no_failures`·`update_diag_dl_classes`).
- 버전: `v1.3.19` (`versionName="1.3.19"`, `versionCode="63"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.18`→`PadFont/1.3.19` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.19.apk` · 647,294 bytes = 647.29 KB = 0.65 MB · SHA-256 `0118412a1298138996b9d97206ce9235d80921384a1ff833485a92af50f540f6`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,247 · Guide 733 · AppUpdater+manifest 1,047 · UI model 2,116 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 28 · font.sh 32 · CI 도우미 1,578 = **11,801체크** (v1.3.18 11,661 → +140).
- 릴리스 노트: [docs/releases/v1.3.19.md](docs/releases/v1.3.19.md) · GitHub `Latest` 릴리스 id `503447416`, 라이브 검증: 실제 302 `Location` 949자·다운로드 647,294 B·469 ms·재시도 0회·SHA 일치(`0118412a…50f540f6`)·TalkBack 버킷 11단계(0~10)·진행 줄 `50% · 328 KB / 647 KB`·중간 표본 2초 경과 `남은 시간 약 4초`·12회 append → 10건(869/565자)·구 5/3건 호환·`categoryCountsLine`/`diagShareDownloadLine`/5인자 `diagShareBody` 머리말 2줄(둘째 줄 133자)·빈 기록 `visibleFilters` `[all, ok]`·백업 `update_history_filter`·구 키 매핑·`InstallArchiveCache` hits=2 misses=1·`dialogMaxHeightPx(2400)=2040`·12인자 진단 626자.

## v1.3.18 (2026-12-30) — HTTP 5xx/그 밖의 실패 필터 · `[기록 요약]` 성공률 추세 줄·기록 지우기 바로가기 · 최근 4초 창 남은 시간(EtaWindow) · 대기 APK 아카이브 1회 읽기 + 메타 캐시 감사 수정 (정식)

- **① HTTP 5xx · 그 밖의 실패 필터 (`DownloadHistory`, `MainActivity`, `Lang`) — `PadCTS v1.3.20` 패리티**: 필터 칩을 9키(`all`·`ok`·`http403`·`http5xx`·`timeout`·`checksum`·`shaasset`·`space`·`other`)로 넓혔습니다. `failureClassOf`가 `update_reason_http` 상태 코드 500~599를 `http5xx`(HTTP 503 + 시간 초과 문구가 섞여도 HTTP 우선)로, 분류 밖의 모든 실패(오프라인·TLS·403이 아닌 4xx·차단·알 수 없는 오류)를 `other`(그 밖의 실패)로 보내 이제 모든 실패가 정확히 한 칩에 속합니다. 새 라벨 `update_dl_class_http_5xx`·`update_dl_class_other`(6개 언어), `visibleFilters`/`filteredTitle`/`emptyFilterText`/`effectiveFilter`/`PrefsBackup.isValidDownloadFilter`가 새 분류를 그대로 다룹니다.
- **② `[기록 요약]` 성공률 추세 줄 (`DownloadHistory.trendLine`, `UpdateHistory.checkTrendLine`) — `PadCTS v1.3.20` · `PayCal v0.6.4` 패리티**: 최신 1건과 이전 기록들의 성공률을 비교해 `성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)` / `확인 성공률 추세 · 이전 4건 50% → 최신 1건 100% (상승)`을 각 통계 줄 바로 아래에 넣습니다(상승·하락·유지 6개 언어, 2건 미만·잘못된 기록은 생략).
- **③ `[기록 요약]` 확인·다운로드 기록 지우기 바로가기 (`MainActivity`) — `PadCTS v1.3.20` 패리티**: 기록이 있는 쪽만 `[확인 기록 지우기]`(`update_summary_clear_checks`) · `[다운로드 기록 지우기]`(`update_summary_clear_downloads`)를 더하고, 바로 지우지 않고 기존 건수 확인 창(`confirmClearCheckHistory` · `confirmClearDownloadHistory`)으로 이어집니다. 버튼 순서 `[복사] · [확인 기록 지우기] · [다운로드 기록 지우기] · [공유] · [닫기]` 세로 한 열.
- **④ 최근 구간(4초) 평균 남은 시간 스무딩 (`UpdateProgress.EtaWindow`, `MainActivity`) — `PadGuard v0.3.11` 패리티**: `ETA_WINDOW_MS = 4_000L` · 최대 32표본 창이 최근 속도로 남은 시간을 계산하고 `etaSeconds(total, nowElapsedMs)`가 새 표본 없는 멈춤 시간을 반영합니다(완전 멈춤 · 1시간 초과 · 완료 · 미상 총량은 생략). `progressBody(done, total, window, nowElapsedMs)`가 `· 남은 시간 약 N초`를 붙이고, 새 다운로드·재시도·진행 재시작에서 창과 시도 시계를 비웁니다.
- **⑤ 대기 APK 아카이브 1회 읽기 + 메타 캐시 (`AppUpdater.PendingMeta`, `AppUpdater.PendingMetaCache`, `MainActivity.readPendingArchive`) — `v1.3.17` 후보 3**: `signerStateFor` · `archiveSignerFingerprint` · `pendingMeta`가 `getPackageArchiveInfo` 1회(`GET_SIGNING_CERTIFICATES`) 결과를 공유하고, 메타도 경로·크기·수정 시각으로 캐시합니다(`PendingMetaCache`, hits/misses, 링크·특수 파일 · null 거부 · 어긋나면 삭제). 새 다운로드 · `[파일 지우기]` · 대기 파일 없음에서 digest/signer 캐시와 함께 비웁니다.
- **⑥ 실패 상세 4버튼 · 본문 선택 복사 유지 (`SmoothOS v0.5.9` 패리티)**: 재시도 가능한 최신 실패 + 대기 파일이면 `[복사]` · `[닫기]` · `[다시 다운로드]` · `[파일 지우기]`가 세로 한 열에 쌓이고 본문은 `setTextIsSelectable(true)` 그대로입니다.
- **⑦ 심층 감사 수정**: 대기 APK 새 파일마다 `getPackageArchiveInfo` 최대 3회 + `pendingMeta` 매 렌더 재파싱 → 1회 읽기 + `PendingMetaCache`로 대체, 분류 밖 실패가 어느 칩에도 없던 문제 → `HTTP 5xx`·`그 밖의 실패` 추가로 모든 실패 1:1 분류, 시도 시작 평균의 왜곡·재시도 중 ETA 숨김 → 최근 4초 창·시도별 시계·멈춤 반영, `PendingMetaCache.matches` 어긋난 파일에서 이전 메타 노출 차단, `PrefsBackup` 9키 필터(`http5xx`·`other` 허용, `fail` 거부 유지). 원형 `ⓘ`/`×`, 아코디언 헤더 48 dp, 순수 `#FFFFFF`/`#000000` 배경, 십진 `KB`/`MB`, 숫자 직접 편집 유지.
- **⑧ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.18, `CHANGELOG.md`, `docs/releases/v1.3.18.md`, 신규 문자열 9개 × 6개 언어(`update_dl_class_http_5xx`·`update_dl_class_other`·`update_trend_up`·`update_trend_down`·`update_trend_same`·`update_dl_trend`·`update_check_trend`·`update_summary_clear_checks`·`update_summary_clear_downloads`).
- 버전: `v1.3.18` (`versionName="1.3.18"`, `versionCode="62"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.17`→`PadFont/1.3.18` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.18.apk` · 643,198 bytes = 643.20 KB = 0.64 MB · SHA-256 `92302222cc1f74c5d46f8c237a9f60c6515047922d1a659a3bd2540c5abea7c0`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,233 · Guide 733 · AppUpdater+manifest 1,009 · UI model 2,106 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 26 · font.sh 32 · CI 도우미 1,502 = 11,661체크 (v1.3.17 11,488 → +173).
- 릴리스 노트: [docs/releases/v1.3.18.md](docs/releases/v1.3.18.md) · GitHub `Latest` 릴리스 id `503397424`, 라이브 검증: 실제 302 `Location` 951자·다운로드 643,198 B·153 ms·재시도 0회·SHA 일치(`92302222…5abea7c0`)·TalkBack 버킷 11단계(0~10)·진행 줄 `50% · 328 KB / 643 KB`·중간 표본 2초 경과 `남은 시간 약 4초`·`failureClassOf` HTTP 5xx/그 밖의 실패 포함 9분류·칩 `전체 3 | 성공 1 | HTTP 403 0 | HTTP 5xx 1 | 시간 초과 0 | 체크섬 불일치 0 | 체크섬 파일 손상 0 | 저장 공간 부족 0 | 그 밖의 실패 1`·`trendLine` 상승·하락·유지·`checkTrendLine` 이전 4건 50% → 최신 100%·`SignerCache` hits=2 misses=1·`PendingMetaCache` hits=2 misses=1·백업 38키(`http5xx`·`other` 허용, `fail` 거부)·12인자 진단 668자.

## v1.3.17 (2026-12-30) — 다운로드 실패 분류별 필터 칩·건수 배지 · 최근 실패만 `[다시 다운로드]` · 기록 화면 상태 백업 · 성공 상세 서명 키 줄 · 서명 지문/상태 캐시 감사 수정 (정식)

- **① 다운로드 실패 분류별 필터 칩·건수 배지 (`DownloadHistory`, `MainActivity`) — `PadCTS v1.3.19` · `PayCal v0.6.3` 패리티**: 전체/성공/실패 3칩을 일곱 키(`all`·`ok`·`http403`·`timeout`·`checksum`·`shaasset`·`space`)로 넓혔습니다. `failureClassOf`가 저장 공간 부족 · 체크섬 파일 손상(`sha-asset:*`) · 체크섬 불일치(파일 SHA-256 불일치·`digest-disagree`·토큰 없는 `sha`) · HTTP 403 · 시간 초과를 가르고, `visibleFilters`는 전체·성공과 0건 이상인 분류만 칩으로 그리며 선택된 칩은 0건이어도 유지합니다. `effectiveFilter`는 최근 3건에서 사라진 분류 필터를 전체로 되돌리고(기록이 없으면 복원된 필터 보호), `filteredTitle`/`emptyFilterText`가 제목(`다운로드 기록 · HTTP 403 1건 / 전체 3건`)과 빈 안내(`• HTTP 403 기록이 없습니다`)를 맡습니다. `statsLine`·`countsLine`은 선택한 필터의 기록만으로 다시 계산합니다.
- **② 최근 실패에만 `[다시 다운로드]` (`DownloadHistory`, `MainActivity`) — `PadCTS v1.3.19` 패리티**: `newestFailure`/`isNewestFailure`를 두어 가장 최근 실패 기록에만 재시도 바로가기를 붙이고, 지난 실패는 `[복사]`·`[닫기]`·`[파일 지우기]`만 제공합니다.
- **③ 기록 화면 상태 백업 (`PrefsBackup`) — `v1.3.16` 후보 2**: 화이트리스트에 `update_records_open`(boolean)과 `update_download_history_filter`(일곱 키만 정확히 허용하는 `isValidDownloadFilter`)를 더해 36개 boolean + 2개 필터 = 38키가 되었습니다. 새 기기에서도 기록 펼침 상태와 다운로드 필터가 복원됩니다.
- **④ 성공 상세 서명 키 줄 (`DownloadHistory`) — `PadCTS v1.3.19` · `PayCal v0.6.3` 패리티**: `signerLine(지문, 상태)`이 `대기 APK 서명 키 · 408e290b…fd239d · 일치`(일치·불일치·확인 불가)를 만들고, 7인자 `detailMessage`가 대기 파일 요약 뒤에 붙입니다. 성공 상세와 카드 길게 눌러 복사가 같은 본문을 쓰며 지문이 없거나 다른 대기 파일이면 5인자와 같습니다. `AppUpdater.isShortFingerprint`가 8…6 hex 모양만 허용합니다.
- **⑤ 대기 APK 서명 지문·상태 캐시 (`AppUpdater.SignerCache`, `MainActivity`)**: 경로·크기·수정 시각 키로 지문·일치 상태를 기억해 카드 재그리기·권한 화면 복귀·성공 상세에서 아카이브를 다시 읽지 않습니다(새 다운로드·`[파일 지우기]`·대기 파일 없음에서 비움, 링크·특수 파일 거부, 어긋나면 저장한 값을 지움). `installedSignerFingerprints`가 설치 앱 지문을 프로세스당 한 번만 읽습니다.
- **⑥ 심층 감사 수정**: 은퇴한 v1.3.16 `fail` 필터 값을 카드에서 `전체`로 다시 쓰고 `PrefsBackup`이 거부, 기록 0건일 때 복원된 분류 필터 보호, `성공` 칩 선택 유지(0건이면 빈 안내), `SignerCache.matches` 거짓일 때 이전 지문·상태 삭제, 러시아어 칩 라벨을 카드 한 줄(280 dp)에 들어오게 줄임(`Несовпадение суммы`·`Файл суммы повреждён`). 원형 `ⓘ`/`×`, 아코디언 헤더 48 dp, 순수 `#FFFFFF`/`#000000` 배경, 십진 `KB`/`MB`, 숫자 직접 편집 유지.
- **⑦ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.17, `CHANGELOG.md`, `docs/releases/v1.3.17.md`, 신규 문자열 6개 × 6개 언어(`update_dl_class_http_403`·`update_dl_class_timeout`·`update_dl_class_checksum`·`update_dl_class_sha_asset`·`update_dl_class_space`·`update_dl_signer_line`).
- 버전: `v1.3.17` (`versionName="1.3.17"`, `versionCode="61"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.16`→`PadFont/1.3.17` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.17.apk` · 639,102 bytes = 639.10 KB = 0.64 MB · SHA-256 `2c835b40139bc9adf675e3218b67650041cd6b835f790e0b92e00d0f2386c511`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,170 · Guide 733 · AppUpdater+manifest 976 · UI model 2,083 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 25 · font.sh 32 · CI 도우미 1,449 = 11,488체크 (v1.3.16 11,348 → +140).
- 릴리스 노트: [docs/releases/v1.3.17.md](docs/releases/v1.3.17.md) · GitHub `Latest` 릴리스 id `503346095`, 라이브 검증: 실제 302 `Location` 951자·다운로드 639,102 B·154 ms·재시도 0회·SHA 일치(`2c835b40…2386c511`)·TalkBack 버킷 11단계(0~10)·진행 줄 `51% · 328 KB / 639 KB`·`failureClassOf` 분류·칩 `전체 3 | 성공 1 | HTTP 403 1 | 시간 초과 1 | 체크섬 불일치 0 | 체크섬 파일 손상 0 | 저장 공간 부족 0`·`visibleFilters(all)=[all, ok, http403, timeout]`·`effectiveFilter` http403→http403·space→all·fail→all·ok→ok·성공 상세 7인자 192자 + `대기 APK 서명 키 · 408e290b…fd239d · 일치`·`SignerCache` hits=2 misses=1·백업 38키·12인자 진단 668자.

## v1.3.16 (2026-12-30) — 평균 속도 남은 시간 · `.sha256` 자산 손상 원인 · 다운로드 건수·필터 칩 · 기록 압축 · `[파일 지우기]` 확인 창 · 통합 `[기록 요약]` · NOFOLLOW/SHA 캐시 감사 수정 (정식)

- **① 평균 속도 기반 남은 시간 (`UpdateProgress`, `MainActivity`) — `PayCal v0.6.2` · `PadCTS v1.3.18` 패리티**: `UpdateProgress.etaSeconds(done,total,elapsedMs)`가 평균 속도로 남은 초를 올림 계산해 1초 미만·0바이트·완료·total 미상·1시간 초과는 생략하고, `progressBody`가 `45% · 626 KB / 1.39 MB · 남은 시간 약 3초`(6개 언어 `update_download_eta`)를 붙입니다. `downloadStartedNanos`가 전송·재시도 시작마다 단조 시계를 다시 잡고 재시도 중에는 남은 시간을 숨깁니다.
- **② `.sha256` 자산 자체 손상 원인 세분화 (`AppUpdater`, `DownloadHistory`, `UpdateHistory`, `MainActivity`) — `SmoothOS v0.5.7` · `PadCTS v1.3.18` 패리티**: `parseSha256Asset`/`ShaAsset`이 `len65`·`name`·`two`·`empty`·`format` 원인을 돌려주고, API 다이제스트가 없는데 체크섬 파일이 손상됐으면 `update_sha_asset_failed` + `sha-asset:<원인>` 기록·`체크섬 파일 손상` 라벨·원인 줄(`체크섬 파일 손상 · 원인: 65자 해시`)·다음 행동(`update_dl_next_sha_asset`)을 둡니다 — `체크섬 불일치`·`API 다이제스트 불일치`와 분리.
- **③ 다운로드 건수 한 줄 + 전체/성공/실패 필터 칩 (`DownloadHistory`, `MainActivity`) — `PadCTS v1.3.18` · `PayCal v0.6.3` 패리티**: `countsLine`이 `성공 1 · 취소 1 · 실패 1 · 체크섬 파일 손상 ×1`을 보여 주고 12인자 진단 보고서에 `다운로드 건수:` 줄을 추가합니다. 다운로드 기록에 `전체 N · 성공 N · 실패 N` 필터 칩(`update_download_history_filter`, `[기록 비우기]`가 함께 리셋)과 필터 제목·빈 안내를 둡니다.
- **④ 기록 3건 이상 압축 + 통합 `[기록 요약]` (`UpdateHistory`, `MainActivity`) — `PadGuard v0.3.9` · `PadCTS v1.3.18` · `PayCal v0.6.3` 패리티**: 확인·다운로드 기록이 둘 다 3건 이상이면 `확인 5건(성공률 60%) · 다운로드 3건(성공률 33%)` 한 줄과 `[기록 펼치기]`/`[기록 접기]`(`update_records_open`)로 접고, `[진단 복사]`/`[진단 공유]`는 압축 밖에 유지합니다. `[기록 요약]` 다이얼로그(`summaryDialogBody`)가 최근 성공률·평균 ms·최신 확인/다운로드 실패를 모아 `[복사]`·`[공유]`·`[닫기]`를 제공합니다.
- **⑤ `[파일 지우기]` 확인 창 + 실패 상세 정리 + 본문 선택 복사 (`MainActivity`)**: `confirmDeletePendingApk`가 파일명·십진 크기·SHA-256 앞 12자 요약으로 한 번 더 확인하고 다운로드 중에는 거부합니다. 실패 상세에도 대기 파일이 있으면 `[파일 지우기]`가 붙고 다운로드 상세·기록 요약 본문은 선택 복사됩니다.
- **⑥ 교차 패치·심층 감사 (`PadCTS v1.3.18` · `SmoothOS v0.5.7` · `PayCal v0.6.3`)**: 대기 APK 모든 읽기 경로를 NOFOLLOW 일반 파일로 제한(`isPendingRegularFile`·`sha256Hex(File)` NOFOLLOW 스트림), `AppUpdater.DigestCache`로 대기 APK SHA-256 캐시(새 다운로드·삭제·부재 시 비움), `UPDATE_DOWNLOAD.begin`과 `[파일 지우기]`를 `UPDATE_DOWNLOAD_LOCK`으로 직렬화, 빈 시각 TalkBack 문구 차단 유지, 원형 `ⓘ`/`×`·아코디언 헤더 48 dp·순수 `#FFFFFF`/`#000000` 배경 유지.
- **⑦ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.16, `CHANGELOG.md`, `docs/releases/v1.3.16.md`, 신규 문자열 34개 × 6개 언어(`update_download_eta`·`update_reason_sha_asset`·`update_sha_asset_failed`·`update_dl_detail_sha_asset`·`update_dl_sha_asset_len65/two/name/format/empty`·`update_dl_next_sha_asset`·`update_dl_counts`·`update_diag_dl_counts`·`update_records_summary/more/less/toggle_a11y`·`update_dl_delete_title/body/confirm`·`update_dl_filter_title/empty`·`update_summary_title/share_subject/btn/btn_a11y/check_line/check_empty/check_fail/dl_line/dl_empty/dl_fail/none/copied_toast/share_chooser`).
- 버전: `v1.3.16` (`versionName="1.3.16"`, `versionCode="60"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.15`→`PadFont/1.3.16` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.16.apk` · 639,102 bytes = 639.10 KB = 0.64 MB · SHA-256 `3c99f80a4cfc4c89f38379b8d714ac625d4d7a32563c5735a27f7fc121251e64`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 5,128 · Guide 733 · AppUpdater+manifest 952 · UI model 2,062 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 20 · font.sh 32 · CI 도우미 1,401 = 11,348체크 (v1.3.15 10,976 → +372).
- 릴리스 노트: [docs/releases/v1.3.16.md](docs/releases/v1.3.16.md) · GitHub `Latest` 릴리스 id `503308475`, 라이브 검증: 실제 302 `Location` 947자·다운로드 639,102 B·147 ms·재시도 0회·SHA 일치(`3c99f80a…`)·TalkBack 버킷 11단계(0~10)·진행 줄 `51% · 328 KB / 639 KB`·2초 표본 `45% · 626 KB / 1.39 MB · 남은 시간 약 3초`·체크섬 파일 손상 원인 `len65`/`name`/`two`/`empty`/`format`·상세 146자·건수 `성공 1 · 취소 1 · 실패 1 · 체크섬 파일 손상 ×1`·칩 `전체 3 · 성공 1 · 실패 2`·압축 `확인 5건(성공률 60%) · 다운로드 3건(성공률 33%)`·요약 본문 119자·삭제 확인 104자·12인자 진단 606자.

## v1.3.15 (2026-12-30) — 대기 APK 상세·`[파일 지우기]` · API 다이제스트/체크섬 불일치 구분 · chunked 십진 크기 · 정수 리터럴 감사 수정 (정식)

- **① 대기 APK 상세 + `[파일 지우기]` (`DownloadHistory`, `MainActivity`, `AppUpdater`, `Lang`) — `PayCal v0.6.1` · `PadCTS v1.3.17` 패리티**: 다운로드 기록에서 검증까지 끝난 대기 APK가 남아 있으면 성공 기록(`ok`)도 48 dp 상세 줄이 되어 탭하면 `다운로드 성공 상세`(시각 · 소요 `ms` · 결과 · 파일 · `SHA-256 검증까지 끝난 업데이트 파일이에요.` + `받아 둔 업데이트 파일 · 이름 · 십진 크기 · SHA-256 앞부분`, `DownloadHistory.pendingSummary`·`detailMessage(rec, time, pendingName, pendingSize, pendingSha)`)를 열고 `[복사]` · `[닫기]` · `[파일 지우기]` 세로 스택을 둡니다. 실패 기록 상세에도 같은 대기 파일 블록이 붙습니다. 대기 카드에도 `[파일 지우기]` 버튼을 추가했습니다. `deletePendingApkNow()`는 다운로드 중이면 `update_dl_delete_busy_toast`로 거부하고, `AppUpdater.deletePendingUpdateFile`로 대기 파일만 지운 뒤(심볼릭 링크는 링크만 삭제, 디렉터리·특수 파일은 보존 `false`) `update_pending_apk`·SHA 토글 pref를 지우고 오래된 `PadFont-*` 잔여물을 정리하며 정직한 토스트(`update_dl_deleted_toast`/`update_dl_delete_failed_toast`)와 재렌더를 합니다. `detailOpenable`·`rowA11y`·`detailTitle`(ok → `다운로드 성공 상세`).
- **② `API 다이제스트 불일치` vs `체크섬 불일치` 구분 + chunked 십진 크기 (`UpdateHistory`, `DownloadHistory`, `MainActivity`, `Lang`) — `SmoothOS v0.5.6` · `PadCTS v1.3.17` 패리티**: API `digest`와 `.sha256` asset이 다르면 다운로드를 시작하지 않고 결과 `sha` · 사유 `digest-disagree` · 두 공개값 prefixes를 저장해 제목/줄 `API 다이제스트 불일치`, 본문 `API 다이제스트 … · 체크섬 …`(`shaApiSummaryLine`, `update_dl_detail_sha_api`), 상태 문구 `update_digest_failed`로 보여 줍니다. 받은 파일의 SHA-256이 다르면 사유 `SHA-256 mismatch`로 `체크섬 불일치`(`SHA 기대 … · 실제 …`)입니다. `Content-Length` 없는 chunked 다운로드는 `0%` 대신 `update_download_progress` + `UpdateProgress.size`(십진 `KB`/`MB`, 시작 `0 B`, `다시 시도 1/2 · …`)로 표시하고 TalkBack 버킷은 10% / 1 MB 단위로만 갱신합니다.
- **③ 교차 패치·심층 감사 수정 (`PadGuard v0.3.8` · `PadCTS v1.3.17`)**: `DownloadHistory.wholeElapsed`가 JSON 정수 리터럴(`Long`/`Integer`/`Short`/`Byte`)만 받아 지수 표기(`1e3`) · 소수(`1.9`) · 문자열을 거부하도록 JSON 파서가 정수 리터럴을 `Long`으로 보존합니다. 빈/공백 시각은 줄을 만들지 않고(`line`) 빈 시각의 TalkBack 힌트도 내지 않습니다(`detailA11y`·`detailRowA11y`·`rowA11y`). 빈 시간 기록은 카드에서 건너뜁니다. `loadUpdateState`는 심볼릭 링크를 대기 APK로 복원하지 않으며, `pendingApkSizeBytes`·`deletePendingApk`·`pendingApkSizeBytes` 모두 링크를 따르지 않습니다. `op_ic_info.xml` 원형 `ⓘ`/`×`, 아코디언 헤더 행 전체 48 dp 터치는 그대로 유지합니다.
- **④ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.15, `CHANGELOG.md`, `docs/releases/v1.3.15.md`, 신규 문자열 14개 × 6개 언어(`update_dl_detail_title_ok`·`update_dl_pending_file`·`update_dl_detail_file_label`·`update_dl_detail_ok_body`·`update_dl_open_pending_a11y`·`update_dl_delete_btn`·`update_dl_delete_a11y`·`update_dl_delete_busy_toast`·`update_dl_deleted_toast`·`update_dl_delete_failed_toast`·`update_reason_checksum_mismatch`·`update_reason_digest_mismatch`·`update_digest_failed`·`update_dl_detail_sha_api`).
- 버전: `v1.3.15` (`versionName="1.3.15"`, `versionCode="59"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.14`→`PadFont/1.3.15` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.15.apk` · 626,814 bytes = 626.81 KB = 0.63 MB · SHA-256 `3cc2ed182c8624c55007ca4cc243b9cb50a5aaf2f06866feef5e5aa6f42cedeb`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 4,890 · Guide 733 · AppUpdater+manifest 924 · UI model 2,033 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 20 · font.sh 32 · CI 도우미 1,324 = 10,976체크 (v1.3.14 10,757 → +219).
- 릴리스 노트: [docs/releases/v1.3.15.md](docs/releases/v1.3.15.md) · GitHub `Latest` 릴리스 id `502594450`, 라이브 검증: 실제 302 `Location` 949자·다운로드 626,814 B·596 ms·재시도 0회·SHA 일치(`3cc2ed18…`)·TalkBack 버킷 11단계(0~10)·성공 상세 157자·API 다이제스트 불일치 본문 140자·체크섬 불일치 본문 131자·chunked 표시 `0 B`/`1.41 MB`·`wholeElapsed` `0,0,275`·12인자 진단 575자.

## v1.3.14 (2026-12-29) — 다운로드 통계 한 줄 · 실패 상세 `[복사]`·길게 눌러 복사 · 긴 사유 ScrollView · SHA 앞부분 요약 · 잠금 감사 수정 (정식)

- **① 다운로드 통계 한 줄 + 진단 보고서 (`DownloadHistory.statsLine`, `UpdateHistory`, `MainActivity`, `Lang`) — `PadCTS v1.3.16` 패리티**: 다운로드 기록 제목 아래에 최근 3건의 성공률과 평균 소요 `ms`를 한 줄(`최근 3건 중 성공 1건 (33%) · 평균 189 ms`, `update_dl_stats`)로 보여 주고, `[진단 복사]`/`[진단 공유]` 보고서에는 `다운로드 통계: …` 줄(`update_diag_dl_stats`)을 다운로드 기록 블록 다음에 싣습니다. 평균은 소요 `ms`가 있는 기록만으로 계산(`%,d` 천 단위·반올림), 없으면 비율만(`update_dl_stats_rate`). 빈 값이면 기존 10인자 보고서와 동일(12인자 오버로드).
- **② 실패 상세 `[복사]` · 실패 줄 길게 눌러 복사 · 긴 사유 `ScrollView` (`MainActivity`, `Views`, `DownloadHistory`, `Lang`) — `PadCTS v1.3.16` · `SmoothOS v0.5.4` 패리티**: 모든 실패 상세 다이얼로그가 `[복사]` · `[닫기]` · `[다시 다운로드]` 세로 스택으로 바뀌고 `[복사]`는 마스킹된 본문 전체를 복사한 뒤 닫으며 정직한 토스트(성공 · 빈값 `update_dl_copy_empty` · `copy_failed_toast`)를 보여 줍니다. 실패 줄은 `Views.detailRow` 5인자(48 dp 그대로)로 길게 누르면 같은 본문을 복사하고 TalkBack은 `detailRowA11y`(탭 안내 + `길게 눌러 상세를 복사합니다`)를 읽습니다. 상세 본문은 `Views.cappedScroll`(`min(420 dp, 화면 높이 × 0.5)` `AT_MOST`, 화면 높이 없으면 일반 측정) 안에서 스크롤합니다.
- **③ 체크섬 실패의 SHA 앞부분 요약 (`DownloadHistory.cleanSha·shaPrefix·shaSummaryLine`, `MainActivity`) — `SmoothOS v0.5.5` 패리티**: SHA-256 불일치 때만 받은 파일의 다이제스트를 한 번 더 읽어 16 hex씩 저장(`shaWant`/`shaGot`)하고 상세 본문에 `SHA 기대 408e290b… · 실제 fedcba98…`(8 hex + `…`, `update_dl_detail_sha`) 한 줄을 넣습니다. 전체 64 hex는 본문에 나오지 않고, 성공·취소 기록은 SHA 요약을 보관하지 않습니다.
- **④ 교차 패치·심층 감사 수정 (`PadCTS v1.3.16` · `SmoothOS v0.5.5` · `NextStop v0.1.34`)**: `UPDATE_CANCEL_LOCK`으로 새 다운로드 시작(`begin`+플래그 초기화) · 워커 시작(`UPDATE_DOWNLOAD_THREAD = self`+조기 취소) · `UPDATE_DOWNLOAD.complete()` · `cancelUpdateDownload()` · `onDownloaded` 취소 캡처/초기화를 직렬화(취소 중 상태 고착·취소 유실 방지), 워커 `finally`는 자기 스레드 참조만 정리, `UPDATE_DOWNLOAD_HISTORY_LOCK`으로 워커 기록 추가와 `[기록 비우기]`를 직렬화. `space` 실패 제목은 결과 코드로 `저장 공간 부족`을 붙이고(`detailTitle`), 실패 코드가 아닌 기록은 SHA 요약을 버리며, `cappedScroll`은 cap 0일 때 일반 측정으로 폴백합니다.
- **⑤ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.14, `CHANGELOG.md`, `docs/releases/v1.3.14.md`, 신규 문자열 9개 × 6개 언어(`update_dl_stats`·`update_dl_stats_rate`·`update_diag_dl_stats`·`update_dl_detail_copy_btn`·`update_dl_longpress_a11y`·`update_dl_detail_copied_toast`·`update_dl_copy_empty`·`update_dl_reason_space`·`update_dl_detail_sha`).
- 버전: `v1.3.14` (`versionName="1.3.14"`, `versionCode="58"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.13`→`PadFont/1.3.14` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.14.apk` · 622,718 bytes = 622.72 KB = 0.62 MB · SHA-256 `f143b8e059ef43bdb9cf801b7c32b3b5068018a01bc7f50ff6aa5c964d831146`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 4,792 · Guide 733 · AppUpdater+manifest 883 · UI model 2,004 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 20 · font.sh 32 · CI 도우미 1,273 = 10,757체크 (v1.3.13 10,596 → +161).
- 릴리스 노트: [docs/releases/v1.3.14.md](docs/releases/v1.3.14.md) · GitHub `Latest` 릴리스 id `502539616`, 라이브 검증: 실제 302 `Location` 947자·다운로드 622,718 B·334 ms·재시도 0회·SHA 일치(`f143b8e0…`)·TalkBack 버킷 11단계(0~10)·통계 줄 `최근 3건 중 성공 1건 (33%) · 평균 449 ms`·SHA 요약 `SHA 기대 f143b8e0… · 실제 c3d7f12d…`(본문 151자)·12인자 진단 보고서 575자.

## v1.3.13 (2026-12-29) — 다운로드 실패 상세 다이얼로그 · `[다시 다운로드]` · 소요 ms · TalkBack 진행 라이브 안내 · 감사 수정 (정식)

- **① 다운로드 실패 기록 상세 다이얼로그 + `[다시 다운로드]` + 소요 ms (`DownloadHistory`, `UpdateProgress`, `MainActivity`, `Views`, `Lang`) — `PadCTS v1.3.15` · `SmoothOS v0.5.4` 패리티**: 실패 다운로드 기록 줄(`space`/`sha`/`failed`)을 48 dp · TalkBack 줄로 만들어 탭하면 `다운로드 실패 상세`(분류되면 `· HTTP 503`) 다이얼로그에 토큰 마스킹된 전체 사유(최대 200자) · 시각 · 소요 `ms` · 다음 행동을 보여 줍니다. 재시도 가능한 실패(`sha`·오프라인·시간 초과·5xx/408/429·일반)이면서 새 버전이 알려져 있으면 `[다시 다운로드]` 바로가기(`checkThenInstall()` 공유)를 붙이고, 공간 부족·4xx·차단·형식 오류는 `[닫기]`만 둡니다. 다운로드 코어 주변을 단조 시계 `System.nanoTime()`으로 재어 `UpdateProgress.elapsedMs`(서브 ms 1 ms 올림 · `MAX_ELAPSED_MS` 600,000 ms 상한 · 랩어라운드 안전)로 계산하고 기록 JSON `"ms"`와 줄(`성공 · 12-29 21:40 · 275 ms · PadFont-1.3.13.apk`) · 진단 보고서에 넣습니다(v1.3.12 기록은 ms 없이 그대로 표시).
- **② 진행 줄 TalkBack 라이브 안내 스로틀 + 재시도 0% 초기화 (`UpdateProgress.announceBucket`, `MainActivity`) — `PadCTS v1.3.15` 패리티**: `ACCESSIBILITY_LIVE_REGION_POLITE` 진행 줄의 `contentDescription`을 10%(총량 알 때 0..10) / 1 MB(모를 때 0..64) 버킷이 바뀔 때만 갱신해 64 KB·1%마다의 낭독을 내려받기당 ~11회 이하로 줄이고, 초기 글자로 `contentDescription`을 고정합니다. `noteDownloadRetry`가 스냅샷을 `(0, -1)`으로 0% 초기화해 막대가 실패한 시도의 %를 버리고 새 시도의 0%부터 다시 차며, `onRetry`·`onVerifying`·취소는 `updateAnnounceBucket = -1`로 강제 낭독해 `다시 시도 1/2` 안내가 항상 들립니다.
- **③ 심층 감사 수정**: 진행 줄 첫 구간 TalkBack 스로틀 누수(`stateView.setContentDescription(stateView.getText())` 고정), 검증 문구 낭독 누락(`onVerifying` 강제 낭독), 이전 워커 `finally`가 새 다운로드의 조기 취소 요청을 지우던 경합(`UPDATE_DOWNLOAD_THREAD == self` 가드 안으로), 다운로드 완료 시각 두 번 읽기(단일 `finishedAt`).
- **④ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.13, `CHANGELOG.md`, `docs/releases/v1.3.13.md`, 신규 문자열 17개 × 6개 언어(`update_detail_*` 8개 · `update_dl_*` 9개).
- 버전: `v1.3.13` (`versionName="1.3.13"`, `versionCode="57"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.12`→`PadFont/1.3.13` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.13.apk` · 618,622 bytes = 618.62 KB = 0.62 MB · SHA-256 `356460893593908b2726b81ba24664b813a588209b3ee23085c9003e5495b34a`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 4,729 · Guide 733 · AppUpdater+manifest 854 · UI model 1,981 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 20 · font.sh 32 · CI 도우미 1,227 = 10,596체크 (v1.3.12 10,352 → +244).
- 릴리스 노트: [docs/releases/v1.3.13.md](docs/releases/v1.3.13.md) · GitHub `Latest` 릴리스 id `502493608`, 라이브 검증: 실제 302 `Location` 949자·다운로드 618,622 B·132 ms·재시도 0회·SHA 일치·TalkBack 버킷 11단계(0~10)·재시도 0% 초기화·상세 다이얼로그 본문 129자·`ms` 포함 진단 보고서 534자.

## v1.3.12 (2026-12-29) — 아코디언 ⓘ 아이콘 · 헤더 전체 탭 · 가로 진행 막대 · 다운로드 기록 최근 3건 · 감사 수정 (정식)

- **① 사용자 UI 지시 — 아코디언 도움말 `?` → 둥근 선형 `ⓘ` 아이콘 (`Views`, `res/drawable/op_ic_info.xml`, `op_ic_close.xml`)**: 섹션/아코디언 헤더의 맨 글자 `"?"` 텍스트 버튼을 24 dp 선형 원형 `ⓘ` 벡터 아이콘(`ImageButton`, 48 dp 터치 영역, `op_text_secondary` 색, 0% 그라데이션)으로 교체했습니다. 도움말이 열려 있으면 어두운 `×`(`op_ic_close`) + `op_primary` 색 + 선택 강조 원(`op_primary_container`)으로 바뀌어 열림/닫힘이 분명합니다. TalkBack `contentDescription`·툴팁(`a11y_help_show`/`a11y_help_hide`)과 도움말 본문 polite live region은 그대로 유지합니다.
- **② 사용자 UI 버그 수정 — 헤더 행 전체(화살표 포함) 탭으로 펼치기/접기 (`Views.sectionAccordion`)**: 클릭 리스너를 제목 컨테이너(`tap`)에서 48 dp 헤더 행(`header`)으로 옮겨 제목·빈 공간·`>`/`▾` 셰브론과 그 주변/하단 어디를 눌러도 섹션이 펼쳐지고 접힙니다. 셰브론은 `setClickable(false)`/`setFocusable(false)` 장식으로 내렸고, `ⓘ` 도움말 버튼만 자기 클릭으로 도움말을 토글합니다. 제목 자식은 header의 `contentDescription`(제목 + 펼쳐짐/접힘)이 이미 읽으므로 TalkBack 중복 낭독에서 제외했습니다.
- **③ 가로 진행 막대 (`UpdateProgress.barState`, `Views.ProgressBarTrack`, `MainActivity`) — `PadCTS v1.3.14` 패리티**: 진행 줄 아래에 순수 단색 8 dp 둥근 가로 막대(`op_track` 위 `op_primary` 채움, 0% 그라데이션·블러 없음)를 두어 0~100%로 채웁니다. `Content-Length`가 없으면 총량 미정으로 흐르는(indeterminate) 막대, 취소·완료·실패 시 `GONE`으로 숨기며 TalkBack에서는 장식으로 제외(`IMPORTANT_FOR_ACCESSIBILITY_NO`)합니다. 진행 콜백마다 페이지 재렌더 없이 막대만 갱신합니다.
- **④ 다운로드 기록 최근 3건 (`DownloadHistory`, `MainActivity`, `UpdateHistory`, `Lang`)**: 다운로드가 끝날 때마다 결과 코드(`ok`/`canceled`/`space`/`sha`/`failed`)·시각·파일명·정제 사유를 구조화 JSON(`update_download_history`, 최대 3건, 손상 값은 무시)으로 쌓고, UPDATE 카드에 `다운로드 기록 (최근 3건)` 줄과 별도 `[기록 비우기]`(건수 확인 창, 대기 APK·확인 기록은 유지)를 붙였습니다. `UpdateHistory.diagnostics(..., List<String> downloadLines)` 11인자 오버로드가 진단 보고서에 같은 기록 블록을 넣으며, v1.3.11 단일 키(`update_last_download_*`)는 다음 다운로드 전까지 첫 기록으로 이어집니다.
- **⑤ 심층 감사 수정**:
  - **늦은 취소 시 설치 화면 미오픈(`CANCEL_TOO_LATE`)**: 작업이 이미 검증을 마치고 결과 전달만 남은 순간에 `[다운로드 취소]`를 누르면 `updateDownloadCanceling`을 보고 `UpdateProgress.cancelOutcome`이 `CANCEL_TOO_LATE`로 판정해 설치 화면을 열지 않고 `update_download_cancel_late` 안내를 보여 줍니다. `UPDATE_DOWNLOAD.isDelivering()`인 전달 대기 중에는 취소를 무시하고 상태만 다시 그립니다.
  - **취소 중 재시도/진행/검증 콜백 덮어쓰기 차단**: `onRetry`·`onDownloadProgress`·`onVerifying`이 `updateDownloadCanceling`이면 즉시 반환해 취소 문구를 되살리지 않습니다.
  - **레거시 `Authorization: Bearer ******` 마스킹 정규화**: `AUTH_HEADER`·`BEARER` 규칙이 `ghp_***` 꼬리와 별표 런(`\*{3,}`)을 한 값으로 소비해 이전 버전이 남긴 6개 별표도 `Bearer ***`가 되도록 고쳤습니다(멱등).
  - **시작 직후 즉시 표시 확인**: `startUpdate`는 `UPDATE_DOWNLOAD.begin`(동기 in-flight 표시) 뒤에 `render()`하므로 `[다운로드 취소]` 버튼과 진행 막대가 시작 즉시 보입니다.
- **⑥ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.12, `CHANGELOG.md`, `docs/releases/v1.3.12.md`, 신규 문자열 6개 × 6개 언어(`update_dl_history_title`·`_clear_a11y`·`_clear_title`·`_clear_body`·`_cleared_toast`·`update_download_cancel_late`).
- 버전: `v1.3.12` (`versionName="1.3.12"`, `versionCode="56"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.11`→`PadFont/1.3.12` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.12.apk` · 614,526 bytes = 614.53 KB = 0.61 MB · SHA-256 `07e1ae92688c7ff5071f2c6291aece1505bf2abb634f9dfc3347db9f07287ef9`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 4,610 · Guide 733 · AppUpdater+manifest 815 · UI model 1,950 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 20 · font.sh 32 · CI 도우미 1,172 = 10,352체크 (v1.3.11 10,208 → +144).
- 릴리스 노트: [docs/releases/v1.3.12.md](docs/releases/v1.3.12.md) · GitHub `Latest` 릴리스 id `502452982`, 라이브 검증: 실제 302 `Location` 945자·다운로드 614,526 B·305 ms·재시도 0회·SHA 일치·`barState` 53/-1/-2/100·`DownloadHistory` 3건 블록.

## v1.3.11 (2026-12-29) — 다운로드 진행률(%) 표시 · 필터별 통계 한 줄 · 진단 보고서 확장(마지막 다운로드 결과·필터 통계·접힘 상태) · 감사 수정 (정식)

- **① 다운로드 진행률(%) 표시 (`UpdateProgress` · `AppUpdater` · `MainActivity` · `Lang`)**: `PadCTS v1.3.13` 패리티. 새 `UpdateProgress`(`isDeterminate`·`percent`·`size`·`format`)가 `Content-Length`와 `.part`에 쓴 바이트로 퍼센트를 계산(0..100 클램프·큰 값 오버플로 방지)하고 십진 `KB`/`MB`/`GB`/`TB`만 씁니다. 진행 줄은 **`내려받는 중 45% · 273 KB / 606 KB`** 형태(6개 언어 `update_download_progress`). `Content-Length`가 없으면 퍼센트를 지어내지 않고 `내려받는 중 273 KB`(받은 바이트만, 진행 총량 `-1`). `AppUpdater.ProgressListener`(첫 `(0, total)` 뒤 **64 KB 이상 + 정수 퍼센트 변화**, 마지막 바이트는 항상 게시; 스트림 끝에서 마지막 바이트 한 번 더; 리스너 예외 삼킴), 재시도 시 `(0, -1)` 초기화, `다시 시도 1/2 · 내려받는 중 …`(`update_download_retry_prefix`), 취소 중에는 `다운로드를 취소하는 중…` 우선. `MainActivity`는 페이지를 다시 그리지 않고 상태 줄 `TextView`만 바꿉니다(`updateStateView`·`applyUpdateStateText`).
- **② 확인 기록 필터별 통계 + 진단 보고서 확장 (`UpdateHistory` · `MainActivity` · `Lang`)**: 선택한 필터 기준 **`성공률 67% · 평균 412 ms`**(`filterStatsLine`, 소요 시간이 없으면 `성공률 67%`만) 한 줄을 카드·팝업·진단 보고서에 추가. 진단 보고서는 10인자 `diagnostics(..., filterStatsLine, collapseLine, lastDownloadLine)`로 **`마지막 다운로드 결과`**(작업 스레드가 prefs에 저장한 시각·결과 코드 `ok`/`canceled`/`space`/`sha`/`failed`·파일명·정제 사유 → `lastDownloadLine`), **`필터 통계`**, **`접힘 상태`**(`collapseStateLine`: `접힘 · 1건 표시` / `펼침 · 5건 표시` / `전체 표시 · 2건`)를 포함합니다. 7인자 호출은 빈 값으로 기존과 같은 보고서를 냅니다.
- **③ 업데이트 팝업 기록 접힘 패리티**: 보이는(필터 적용) 기록이 3건 이상이면 최신 1건으로 접히고 `확인 기록 자세히`/`확인 기록 접기` 토글(48 dp, TalkBack `update_history_toggle_a11y`)로 펼칩니다. 1~2건은 토글 없이 전체를 보여 줍니다. 팝업도 선택 필터의 통계 줄과 빈 필터 문구(`emptyFilterText`)를 카드와 같이 표시합니다.
- **④ 심층 감사 수정**:
  - **워커 시작 전 [다운로드 취소] 유실 경합**: 워커가 아직 `UPDATE_DOWNLOAD_THREAD`를 잡기 전에 취소하면 `t == null`로 인터럽트가 빠져 취소 문구만 뜨고 다운로드는 끝까지 진행됐습니다 → `updateDownloadCancelRequested` 플래그를 두어 워커 시작 시 자신을 인터럽트합니다.
  - **재시도·검증 콜백의 재생성 전 화면 전달 경합**: 워커 스레드에서 `UPDATE_DOWNLOAD.peek()`를 미리 잡아 두어 그 사이 화면이 재생성되면 옛(파괴된) 콜백으로 전달돼 새 화면이 안내를 놓쳤습니다 → 메인 스레드 Runnable 안에서 `peek()`하도록 고쳤습니다(진행 콜백 포함).
  - **취소 중 재렌더·늦은 진행 콜백이 퍼센트를 되살리는 경로**: `updateDownloadCanceling`을 두어 `downloadProgressText()`가 취소 문구를 우선 반환하고, 최종 결과 콜백(`onDownloaded`)까지 취소 상태를 유지합니다.
  - **진행 스냅샷 경합 제거**: 바이트·총량·재시도 번호를 불변 `DownloadProgress` 객체 하나로 통째 교체합니다.
  - **재생성 시 진행/재시도 상태 유실**: `adoptUpdateDownload`가 `downloadProgressText()`로 살아 있는 진행·재시도 줄을 복원합니다.
  - **[기록 비우기] 뒤 접힘 상태 잔존**: `clearCheckHistory`가 `update_history_open`도 지워 다음 기록이 접힌 상태로 시작합니다.
  - **`Authorization` 헤더 안의 GitHub 토큰 이중 마스킹**: `ghp_…` → `ghp_***` 뒤 헤더 규칙이 남은 `***`를 그대로 두어 `Bearer ******`가 되던 것을 헤더 값 하나로 소비해 항상 `Bearer ***`가 되도록 고쳤습니다(테스트 3종).
- **⑤ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.11, 신규 문자열 15개 × 6개 언어.
- 버전: `v1.3.11` (`versionName="1.3.11"`, `versionCode="55"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.10`→`PadFont/1.3.11` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.11.apk` · 610,356 bytes = 610.36 KB = 0.61 MB · SHA-256 `f53071455b72095d07a65525d0e56c82bc2176b1ed863a459eededf58824a6a9`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 4,568 · Guide 733 · AppUpdater+manifest 789 · UI model 1,926 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 20 · font.sh 32 · CI 도우미 1,120 = 10,208체크 (v1.3.10 9,950 → +258).
- 릴리스 노트: [docs/releases/v1.3.11.md](docs/releases/v1.3.11.md)

## v1.3.10 (2026-12-29) — 화면(아코디언) 상태 백업/복원 JSON · 다운로드 3분 예산 · 토큰 마스킹 · 시간 초과 예산 라벨 · [진단 공유] 템플릿 · 감사 수정 (정식)

- **① 화면 상태 백업/복원 (`PrefsBackup`)**: `AccordionPrefs.KEYS` 17개 섹션의 `open.*`/`help.*`(34개) + `update_history_open` + `update_check_history_filter` = 36키를 엄격한 JSON(`{"app":"PadFont","schema":1,"prefs":{…}}`, 정렬·공백 없음, 8,192자 상한)으로 복사·복원합니다. 설정 맨 아래 크리스탈 유리 카드(아코디언 추가 없음)의 `[백업 복사]`는 올바른 타입의 화이트리스트 값만 내보내고(`lang`·테마·업데이트 pref 제외), `[백업 복원]`은 붙여넣기 창에서 `PrefsBackup.parse`로 검증한 뒤에만 화이트리스트 키를 한 번의 prefs 커밋으로 적용합니다(스냅샷에 없는 화이트리스트 키는 지우고, 알 수 없는 키·잘못된 타입·잘못된 필터 값은 버리며 개수를 토스트로 표시).
- **② 교차 패치 (`PadRemote v0.1.29` · `SmoothOS v0.5.1` · `PadCTS v1.3.12`)**:
  - **다운로드 전체 시간 예산 3분**: `AppUpdater.DOWNLOAD_TOTAL_MS = 180_000` · `downloadDeadline(startNanos)`(`Long.MAX_VALUE` 포화) · 10인자 `downloadWithRetries(..., deadlineNanos)`가 시도 전·재시도 대기 전(`remainingMs <= pause`면 대기 생략)·대기 뒤 마감 확인. `downloadAttempt`는 홉마다 `UpdateCheck.hopTimeout`으로 제한 시간을 남은 예산 안으로 줄이고(0이면 연결 전 `download timeout`), 본문 루프는 청크마다 마감을 확인해 `download timeout`으로 중단합니다.
  - **토큰 마스킹(`UpdateHistory.maskTokens`, 멱등)**: GitHub 토큰·`Authorization`/`Proxy-Authorization`/`X-Api-Key`/`X-Auth-Token` 헤더 값·맨몸 `Bearer`·URL `user:pass@`·비밀 쿼리 파라미터(`token`·`sig`·`X-Amz-Signature`·`key`·`api_key`·`password` 등)를 가립니다. `sanitizeError`가 정제 뒤 마스킹하고 120자로 자릅니다.
  - **시간 초과 예산 라벨**: `update_reason_timeout_budget` = `시간 초과 (16초 예산)`(6개 언어), `reasonLabel`·카드 줄·요약·진단에 적용.
  - **`[진단 공유]` 템플릿**: `EXTRA_SUBJECT` = `PadFont v1.3.10 진단`(`diagShareSubject`), 본문 머리말 = `PadFont v1.3.10 업데이트 진단 · 필터 선택: … · 확인 요약: …`(`diagShareBody`·`filterStateLine`·`update_diag_summary`), 공유 앱 없이 클립보드로 대체 시 `공유 앱이 없어 복사했습니다`(`share_no_app_copied`)·실패 시 `share_unavailable_failed`. 빈 보고서로는 공유하지 않음.
- **③ 심층 감사 수정**:
  - **빈 기록 렌더가 복원한 필터 pref를 삭제**: `buildUpdateCard`의 자동 `remove(P_UPDATE_HISTORY_FILTER)`를 제거해 백업에서 복원한 필터가 첫 확인 때까지 유지됩니다(명시적 `[기록 비우기]`만 필터를 지움).
  - **짧은 헤더 자격 증명 누수**: `AUTH_HEADER`의 토큰 최소 길이 `{4,}` → `{1,}`(예: `X-Api-Key: ab`도 마스킹).
  - **다운로드 재시도 전체 상한 없음**: 3분 마감을 코어·홉·본문 모두에 적용.
  - **`sanitizeError`가 자격 증명을 그대로 저장·표시**: 마스킹 후 자르기.
  - **공유 제목·머리말 부재**: 제목 `PadFont v1.3.10 진단` + 머리말(필터 선택·확인 요약)로 통일.
  - **빈 보고서 공유**: `diagShareBody`가 빈 문자열을 돌려 공유를 열지 않음.
- **④ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.10, 신규 문자열 20개 × 6개 언어.
- 버전: `v1.3.10` (`versionName="1.3.10"`, `versionCode="54"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.9`→`PadFont/1.3.10` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.10.apk` · 606,260 bytes = 606.26 KB = 0.61 MB · SHA-256 `60f70b8e93335f6dced527c5db2cbbc28935262954963bed9cf53ff914b6b6d8`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 4,463 · Guide 733 · AppUpdater+manifest 737 · UI model 1,902 · SliderTouchTest 49 · CompareSample 405 · PrefsBackup 20 · font.sh 32 · CI 도우미 1,043 — 합계 9,950체크 (v1.3.9 9,668 → +282).
- 릴리스 노트: [docs/releases/v1.3.10.md](docs/releases/v1.3.10.md)

## v1.3.9 (2026-12-29) — 확인 기록 5건 · 건수 배지 필터 칩 · 최근 성공률 · 소요 시간(ms) · 다운로드 재시도 안내와 취소 · 팝업 확인 기록 자세히 + [진단 공유]·[기록 비우기] (정식)

- **① 다운로드 재시도 진행 안내 + `[다운로드 취소]`**: 새 `AppUpdater.RetryListener.onRetry(retry, totalRetries)`(및 `downloadToFile(url, dst, listener)` 공개 오버로드)가 재시도 대기 전에 `1/2` → `2/2`로 불려 카드 상태 줄이 6개 언어로 `다시 시도 1/2 — 연결이 끊겨 다시 내려받는 중…`(`update_download_retry`)을 표시합니다. 다운로드 중 나타나는 `[다운로드 취소]`(`update_download_cancel_btn`)는 `UPDATE_DOWNLOAD_THREAD`를 `Thread.interrupt()`해 재시도 대기(`Thread.sleep`)를 즉시 깨우고 `.part`를 지운 채 `"interrupted"`로 끝냅니다(다음 연결 시도 없음, 취소 문구 `update_download_canceled`, 워커 `finally`에서 `Thread.interrupted()`로 플래그 정리).
- **② 업데이트 팝업 정리**: 확인 기록을 접이식 **"확인 기록 자세히"**(`update_history_more`/`update_history_less`, prefs `update_history_open`) 아래로 넣고, 팝업에도 카드와 같은 **[진단 공유]**·**[기록 비우기]**(개수 확인 창, 비운 뒤 팝업 자동 다시 열기)를 전체 너비 열에 추가했습니다.
- **③ 교차 패치 (`NextStop v0.1.30` · `PadCTS v1.3.10` · `SmoothOS v0.5.0`)**: `UpdateHistory.MAX_RECORDS` 3→5, `Record.elapsedMs`·`cleanElapsed`(1..60,000 ms)·`elapsedText`·JSON `"ms"`(확인 소요 시간을 카드 줄 `성공 · 12-29 17:40 · 1,234 ms`와 진단 보고서에 표시), 전체/성공/실패 필터 칩(`FILTERS`·`normalizeFilter`·`filterLabel`·`filter`·`emptyFilterText`·`count`·`chipLabel` → `전체 5 · 성공 3 · 실패 2`, `Views.filterChip` 48 dp·리플·TalkBack 선택 상태, prefs `update_check_history_filter`), 최근 성공률 1줄(`rateLine` → `최근 5건 중 성공 3건 (60%)`), `UpdateCheck.NO_DEADLINE`·나노초 정확 `expired`·오버플로 안전 `remainingMs`·새 `hopTimeout(configured, deadlineNanos, nowNanos)`(몫·나머지 올림).
- **④ 심층 감사 수정**:
  - **`httpStatus` 단어 경계**: `myhttp 500`·`http_403`을 상태 코드로 읽지 않도록 단어 시작만 인정(HTTP 우선 분류·호스트-only 오프라인 `anyHost` 가드 유지).
  - **`expired` 1 ns 경계**: `remainingMs` 0 내림값 대신 `nowNanos >= deadlineNanos` 비교만 해 나노초 정확·오버플로 없음.
  - **`downloadWithRetries` `Error` 처리**: `Throwable`을 잡아 `.part`를 지우고 `Error`는 다시 던집니다(재시도 없음). 리다이렉트 모든 비반환 경로에서 `if (!handedOff) c.disconnect();`로 연결 누수 방지.
  - **실패 확인의 소요 시간**: `startCheck`가 워커 시작에서 `checkStartNanos`를 잡아 성공·실패 모두 `cleanElapsed`로 기록.
  - **`[다음 행동]` 폴백**: 마지막 확인 실패인데 기록 쓰기가 빗나가 최신 기록이 이전 성공이면 `lastUpdateError`로 다음 행동을 채웁니다(카드·팝업).
  - **필터/기록 정리**: `clearCheckHistory`가 `update_check_history_filter`도 제거, 기록이 비면 카드 렌더에서 필터 pref 제거, 팝업 비우기 뒤 자동 다시 열기.
- **⑤ 문서·다국어**: README 6개 언어 + `GUIDE-v1.0.md` v1.3.9, 신규 문자열 12개 × 6개 언어.
- 버전: `v1.3.9` (`versionName="1.3.9"`, `versionCode="53"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.8`→`PadFont/1.3.9` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.9.apk` · 598,068 bytes = 598.07 KB = 0.60 MB · SHA-256 `89f6442986cd62cd8e045530c6ed4a63bab206c958e7613fcfb8c1b77aa6668c`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 4,323 · Guide 733 · AppUpdater+manifest 685 · UI model 1,890 · SliderTouchTest 49 · CompareSample 405 · font.sh 32 · CI 도우미 985 — 합계 9,668체크 (v1.3.8 9,438 → +230).
- 릴리스 노트: [docs/releases/v1.3.9.md](docs/releases/v1.3.9.md)

## v1.3.8 (2026-12-29) — 업데이트 확인 16초 시간 예산 · 다운로드 3회 재시도·`.part` 정리 · 엄격 `.sha256`/`digest`/`reconcileSha` · 감사 수정 (정식)

- **① 업데이트 다운로드 재시도(최대 3회, 800/1,600 ms) + `.part` 정리**: `AppUpdater.downloadToFile`을 순수 Java 다운로드 코어 `downloadWithRetries`/`downloadAttempt`/`DownloadResult`에 연결했습니다. 일시적 오류(네트워크·5xx·408/429·짧은 본문)는 800 ms → 1,600 ms 간격으로 최대 3회 다시 시도하고, 시도마다 `.part`를 새로 시작해 실패 시 지우며 성공 시 한 번의 rename으로 덮어씁니다. **ENOSPC(저장공간 부족)는 재시도 없이 첫 시도에서 즉시 중단**하고 `update_download_space` 문구를 보여 줍니다. 4xx·정책 거부(`disallowed download url`)·64 MB 초과·로컬 파일시스템 오류는 재시도하지 않습니다. 선언된 `Content-Length`가 64 MB를 넘으면 읽기 전에 거부하고, 본문이 선언 길이보다 짧으면 `short read`로 실패 처리합니다.
- **② 교차 패치 (`SmoothOS v0.4.8` · `PayCal v0.5.4`) — 확인 16초 시간 예산**: 새 순수 Java **`UpdateCheck`** (`TOTAL_MS = 16000`, `deadline`, `remainingMs`, `expired`, `hopTimeoutMs`)를 추가하고 `checkLatestFromUrls`가 API 시도와 웹 폴백을 합쳐 하나의 마감 시각을 넘깁니다. `httpGetFollowing`·`fetchLatestTag`는 홉마다 `min(설정값, 남은 예산)`으로 connect/read 제한 시간을 줄이고, 예산이 없으면 연결을 열기 전에 `timeout`으로 멈춥니다. 본문 읽기(`readUtf8`, `readHtmlTagScoped`)도 읽기 사이에 마감을 확인하며, `openNoRedirect`가 0 제한 시간(=무한 대기인 `setConnectTimeout(0)`)을 거부합니다.
- **③ 엄격 `.sha256` 줄 파서·API `digest`·`reconcileSha`**: `parseSha256File`을 줄 단위로 엄격하게 바꿔 `<64 hex>  <파일>`(또는 `*파일`·탭·단독 hex)만 받고 **다른 해시 2개·파일명에 박힌 해시·65자리 hex·`sha256:` 접두사·앞에 다른 글자가 붙은 해시**를 거부합니다(같은 해시가 두 줄이면 허용). `sha256Digest`는 `sha256:<64 hex>`(대소문자 무관)와 단독 64 hex만 받아 소문자로 정규화하고 `sha512:`·`md5:`·`sha256:garbage<hex>`·65 hex를 거부합니다. `reconcileSha(apiDigest, shaFileText)`가 두 출처가 모두 있으면 일치할 때만, 불일치하면 null을 돌려주고 `MainActivity.startUpdate`가 이를 사용합니다.
- **④ 심층 감사 수정**: 
  - **`loadUpdateState` 중단된 다운로드 문구**: 저장된 진행 문구를 현재 언어의 `update_downloading`/`update_verifying`과 비교하던 방식은 프로세스가 다운로드 중 죽은 뒤 다른 언어로 다시 열면 영원히 "다운로드 중…"이 남았습니다 → `P_UPDATE_ACTIVE`가 참이면 문구를 무조건 비웁니다(살아 남은 다운로드는 `adoptUpdateDownload()`가 다시 설정).
  - **작업 거부 시 슬롯 잠금**: `UPDATE_CHECK_WORKER.execute`/`UPDATE_DOWNLOAD_WORKER.execute`가 `RuntimeException`을 던지면 `SingleFlight` 슬롯과 `updateChecking`/`updateDownloading`이 영구히 잠겼습니다 → `try/catch`에서 슬롯을 `reset()`하고 상태를 정리해 실패를 표시합니다.
  - **업데이트 상태 TalkBack**: 상태 줄 `stateView`에 `ACCESSIBILITY_LIVE_REGION_POLITE`를 달고, 확인·다운로드 완료 후 `announceUpdateStatus()`가 결과 문구를 낭독합니다.
  - **API digest 엄격화**: `parseLatestRelease`가 `sha256Digest`를 쓰도록 바꿔 `sha256:garbage<64 hex>` 같은 값을 받지 않습니다.
- **⑤ 교차 패치 (`PadCTS v1.3.9` · `PadGuard v0.3.2`)**: 새 문자열 `update_download_space`(6개 언어) · `UpdateCheck.java`를 `tests/run-tests.sh`에 추가.
- 버전: `v1.3.8` (`versionName="1.3.8"`, `versionCode="52"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.7`→`PadFont/1.3.8` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.8.apk` · 593,972 bytes = 593.97 KB = 0.59 MB · SHA-256 `c7342681aba8a3e70cfabace2c36042fffced85a4976f5152b339939bec3ef84`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 4,239 · Guide 733 · AppUpdater+manifest 636 · UI model 1,863 · SliderTouchTest 49 · CompareSample 405 · font.sh 32 · CI 도우미 915 — 합계 9,438체크 (v1.3.7 9,342 → +96).
- 릴리스 노트: [docs/releases/v1.3.8.md](docs/releases/v1.3.8.md)

## v1.3.7 (2026-12-29) — 업데이트 팝업 확인 기록·`[진단 복사]`·다음 행동 콜아웃 · 정규 태그 공유 · 아코디언 고아 pref 정리 · `snapshotPrefs` (정식)

- **① 업데이트 팝업 확인 기록·진단**: `showUpdateDialog`에도 설정 카드와 같은 최근 확인 기록 3줄(요약 1줄 `UpdateHistory.summaryLine` + `UpdateHistory.line` 3줄)과 `[진단 복사]`(`update_diag_copy_btn`, 성공/실패 토스트 구분, 전체 폭 열)를 넣었습니다. `UpdateHistory.nextActionKey`/`nextAction`은 **오프라인 → `update_next_offline`**, **HTTP 403 → `update_next_http_403`**, **시간 초과 → `update_next_timeout`** 세 가지에만 다음 행동 한 줄을 주고, 카드·팝업 모두 기록 아래 경고 콜아웃(`update_next_title`)으로 보여 줍니다.
- **② 아코디언 `open.*`/`help.*` 고아 pref 정리**: 새 순수 Java `AccordionPrefs`(17개 섹션 화이트리스트·`isKnownPref`·`staleKeys`·`bool`)를 추가하고 `MainActivity.cleanOrphanAccordionPrefs()`가 시작 시 화이트리스트 밖 `open.*`/`help.*`와 Boolean이 아닌 손상 키만 제거합니다(`lang`·테마·업데이트 pref는 보존). `Views.sectionAccordion`은 `prefSnapshot` + `AccordionPrefs.bool`로 타입 안전하게 읽습니다.
- **③ 교차 패치 (`PadCTS v1.3.8` · `SmoothOS v0.4.7` · `PayCal v0.5.3`)**: `AppUpdater.canonicalReleaseTag`로 `fallbackRelease`·`releaseDownloadPath`가 정규 소문자 `v<버전>` 태그만 수용(`1.3.7`·`V1.3.7`·`vv1.3.7` 거부) · `UpdateHistory.MAX_AT_MS`(2100년) 유지 + `1e309`·거대 정수 거부 테스트 · 마지막 확인 실패 뒤 묵은 latest로 "최신 버전입니다" 오표시 방지(`lastUpdateOk` 분기 + `cleanUpdateError`, 빈 값 → `update_error_unknown`) · 실제 GitHub 302 `Location`(943자) 통과 유지.
- **④ 감사 수정**: 비정규 태그가 확인은 성공하고 다운로드에서만 막히던 `fallbackRelease` 문제, `updateStatusText`의 묵은 최신 버전 문구, `checkDelivery` 실패 상태 줄의 미분류 원문·빈 문자열, `safe*Pref`/`Lang.Store.read`의 무가드 `getAll()`(`snapshotPrefs`로 대체), `Views.sectionAccordion`의 무가드 이중 `getAll()`, 아코디언 고아/손상 pref 잔존.
- 버전: `v1.3.7` (`versionName="1.3.7"`, `versionCode="51"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.6`→`PadFont/1.3.7` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.7.apk` · 602,361 bytes = 602.36 KB = 0.60 MB · SHA-256 `a092268d359322228f5a5ea4134369153e8f2b606d323fbbe1f27010059ec709`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 4,232 · Guide 733 · AppUpdater+manifest 586 · UI model 1,859 · SliderTouchTest 49 · CompareSample 405 · font.sh 32 · CI 도우미 880 — 합계 9,342체크(v1.3.6 9,187 → +155).
- 릴리스 노트: [docs/releases/v1.3.7.md](docs/releases/v1.3.7.md)

## v1.3.6 (2026-12-29) — 확인 기록 비우기·실패 사유 분류·진단 복사/공유 · 자산 폴백 제거·시각 상한·JSON 깊이 제한 (정식)

- **① 확인 기록 마무리**: 카드의 최근 확인 기록 3줄 아래에 `[기록 비우기]`(건수 안내 확인 창 → `update_check_history`만 제거, 마지막 결과·대기 APK 유지, TalkBack `update_history_clear_a11y`), `[진단 복사]`(성공/실패 토스트 구분), `[진단 공유]`(`ACTION_SEND`, 새 권한 0, 실패 시 클립보드 폴백)를 추가했습니다. `UpdateHistory.line`이 `성공/실패 · MM-dd HH:mm — 분류 라벨` 한 줄을 만들고, `UpdateHistory.failureReasonKey`/`reasonLabel`/`httpStatus`가 `HTTP 403` → 오프라인 → 시간 초과 → 기타 HTTP → TLS → 응답 형식 오류 → 요청 차단 순으로 6개 언어 분류합니다(`HTTP 403 / timed out`은 `HTTP 403` 우선).
- **② 교차 패치 (`PadGuard v0.3.0` · `PadCTS v1.3.7` · `PadRemote v0.1.25` · `PayCal v0.5.2`)**: `parseLatestRelease` 다른 버전 자산 폴백 제거(자기 버전 `PadFont-<ver>.apk`/`.sha256`만) · `UpdateHistory.MAX_AT_MS`(2100년) 시각 상한·`1e300` 거부·`cleanAt` · `recordCheckFailure` prefs `RuntimeException` 가드 + `UPDATE_CHECK.complete()`/`reset()` 슬롯 해제 · 저장된 마지막 확인 시각·사유 정제.
- **③ 감사 수정**: `sha512:` 다이제스트를 SHA-256으로 오인하던 문제(알고리즘 검사), JSON 중첩 `MAX_DEPTH` 64 제한(`StackOverflowError` 방지), 손상된 `update_last_ms` 상한, `startCheck` 실패 경로 prefs 예외로 인한 확인 슬롯 영구 잠금.
- 버전: `v1.3.6` (`versionName="1.3.6"`, `versionCode="50"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.5`→`PadFont/1.3.6` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.6.apk` · 585,780 bytes = 585.78 KB = 0.59 MB · SHA-256 `5d3a431727f25f3f5152abc39652517156ff6d98fe421782d9f99313d79318ae`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 4,190 · Guide 733 · AppUpdater+manifest 533 · UI model 1,839 · SliderTouchTest 49 · CompareSample 405 · font.sh 32 · CI 도우미 840 — 합계 9,187체크(v1.3.5 8,655 → +532).
- 릴리스 노트: [docs/releases/v1.3.6.md](docs/releases/v1.3.6.md)

## v1.3.5 (2026-12-29) — 팝업 링크 2줄 버튼 · 확인 기록 3줄(`UpdateHistory`) · 비교 입력 80자 필터 · 릴리스 경로 자산 바인딩 · 타입 안전 pref (정식)

- **① 업데이트 팝업 2줄 링크 버튼**: `showUpdateDialog`에도 카드와 같은 `[릴리스 페이지 열기]`(단독 전체 폭 줄) + `[주소 복사]`·`[공유]`(둘째 줄) 버튼을 넣었습니다. 모두 `AppUpdater.releasePageUrl(rel.htmlUrl)` 검증 링크를 쓰고 `copyReleasePage`/`shareReleasePage`가 실행 직전에 `isAllowedReleasePageUrl`을 다시 확인합니다.
- **② 업데이트 확인 기록 3줄 + 접기 상태 위생**: 새 순수 Java `UpdateHistory`(최근 3건, 실패 사유 120자 정제, 저장 4096자 상한, 손상 값 무시)를 `update_check_history`에 쌓고 카드에 `• 성공/실패 · 시각 — 사유` 3줄로 표시합니다. 모든 확인 경로(수동·실행·자동·확인 후 설치·런타임 예외)가 작업 스레드에서 기록합니다. `update_notes_version`/`update_sha_apk` 표지가 바뀌면 `update_notes_open`/`update_sha_open`을 함께 정리합니다.
- **③ `CompareSample` 80 코드포인트 일치**: `filterInsert` 기반 `InputFilter`+`compare_limit_note` 캡션. 입력/붙여넣기를 정제하고 80 코드포인트를 넘는 부분은 잘라내며 서로게이트 쌍을 자르지 않습니다.
- **④ 교차 패치 (`SmoothOS v0.4.5` · `PadRemote v0.1.24` · `PadCTS v1.3.6`)**: `AppUpdater.releaseDownloadPath`로 github.com 릴리스 자산을 `<tag>`/`PadFont-<ver>.apk[.sha256]` 2세그먼트로 바인딩하고 `api.github.com` 다운로드를 이 저장소 `releases` 경로로 한정. `safeStringPref`/`safeBoolPref`/`safeLongPref`(`getAll()` `instanceof`)로 모든 pref 읽기를 타입 안전하게 정리(아이콘·언어·아코디언·투명도 포함).
- **⑤ 감사 수정**: 원격 오류 문자열 무정제 노출(`Diagnostics.clip(res.error, 220)`), 팝업에서 이전 릴리스 펼침 상태 누수(`syncNotesVersion`/`syncShaApk`)와 카드 펼침 필드 재읽기, 80자 초과 입력과 미리보기 불일치, 릴리스 자산 경로 미바인딩, 손상 pref 타입 예외, 확인 기록 사유 무정제.
- 버전: `v1.3.5` (`versionName="1.3.5"`, `versionCode="49"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.4`→`PadFont/1.3.5` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- APK: `PadFont-1.3.5.apk` · 581,684 bytes = 581.68 KB = 0.58 MB · SHA-256 `f730d3407b17bb5385cbe90173a13e0dbe048e9fb80d67d89e1a10a1b1640171`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 3,959 · Guide 733 · AppUpdater+manifest 322 · UI model 1,796 · SliderTouchTest 49 · CompareSample 405 · font.sh 32 · CI 도우미 793 — 합계 8,655체크(v1.3.4 8,559 → +96).
- 릴리스 노트: [docs/releases/v1.3.5.md](docs/releases/v1.3.5.md)

## v1.3.4 (2026-12-29) — 자산 크기 상한·클립보드 정직성·토글 위생 · 600 dp 1열 버튼·적용 확인 미리보기 · PickedCache/롤백/부팅 훅 원자 교체 · C.10 OTA 체크리스트 (정식)

- **① 교차 패치 (`PadCTS v1.3.5` · `SmoothOS v0.4.4` · `PadRemote v0.1.23` · `NextStop v0.1.25`)**:
  - `AppUpdater.isValidAssetSize`/`cleanAssetSize`: 자산 `size`는 1 … `MAX_APK_BYTES`(64 MB)만 유효. 0·음수·`1e30`(long 포화)·상한 초과는 0(알 수 없음)으로 정리하고 `Asset` 생성자·`Release.apkSize`에 모두 적용해 `formatBytes`가 가짜 `TB` 크기를 받지 않습니다.
  - `MainActivity.copyToClipboard` → `boolean` 반환: `null`/빈 문자열 사전 거부, `ClipboardManager` null · `ClipData` null · `RuntimeException` → `false`. 7개 호출처(릴리스 주소 복사·공유 대체·가이드 링크 2경로·PowerShell/CMD 복사·브라우저 대체)가 성공/실패 토스트(`copy_failed_toast` 6개 언어)를 구분합니다.
  - `update_notes_open`/`update_sha_open` 선호값 위생: 새 버전이 없거나 검증된 대기 APK SHA-256(64-hex)이 없을 때 카드·시작 로드·설치 정리·대기 초기화에서 저장된 펼침 상태를 삭제합니다.
  - `buildNotes` `#` 제거 선형 스캔과 `LiquidGlassTabBarModel.boundaryHapticDue` 역행 시계 선검사 유지·회귀 테스트 고정.
- **② 폰트 적용·미리보기 실용성 + 600 dp/360 dp·큰 글꼴 예산**:
  - 적용 확인(`confirmApply`) 문장이 고정 18 sp(`CompareSample.COMPARE_SP` 삭제) 대신 설정의 미리보기 글꼴 크기(12~40 sp)를 쓰고, 내용을 `ScrollView`에 담아 40 sp/1.15×에서도 `[취소]`/`[적용]`이 밀리지 않습니다.
  - 적용 범위 3버튼·복구 2버튼·가이드 링크 2버튼을 600 dp에서도 전체 폭 1열(`Views.buttonColumn`)로 바꿔 1.15× 6개 언어 라벨(최대 407 dp)의 줄바꿈을 없앴습니다.
  - TalkBack: 홈 큰 미리보기와 비교 패널 두 개의 `contentDescription`에 미리보기 글꼴 크기(`PreviewSize.label(sp)`)를 포함.
  - `CompareSample.sanitizeInput`이 짝 없는 UTF-16 서로게이트 반쪽을 버림(완성 쌍은 보존). `compare_desc` 6개 언어의 “18sp” 안내를 “미리보기 글꼴 크기(12~40 sp)”로 정정.
- **③ 최근 선택 폰트 캐시 경계 (`PickedCache`)**:
  - 새 순수 Java `PickedCache`: `cleanName`(제어/양방향 제거 + 80자 서로게이트 안전)·`displayName`·`cacheUsable`(없음/0바이트/48 MB 초과/크기 불일치 거부, 저장 크기 -1·0은 알 수 없음으로 허용).
  - `restorePickedCache`는 손상·불일치 캐시를 prefs만 지우지 않고 `picked-font.ttf` 파일까지 삭제(`discardPickedCache`). 선호값 타입 손상도 try/catch로 방어.
- **④ `font.sh` 원자 교체·롤백 보완 + C.10 OTA 체크리스트**:
  - `FontRepository.failAndRollback`: 롤백의 `cp -f prev/...` 제자리 덮어쓰기를 `.tmp` 복사 후 `mv -f` 원자 교체로 바꾸고, `xml` 폴더를 먼저 지우던 빈틈을 없앴습니다. 이전에 없던 XML은 교체 후 삭제, `.tmp` 잔여물은 복원·정리 스크립트에서 제거.
  - `assets/padfont/font.sh install_boot_hook`: 공유 `$POST_FS.new` → PID별 `$POST_FS.new.$$` + `mv -f` 교체.
  - `guide_ota_c10_note` 6개 언어를 ① 임시 루팅 재활성화 → ② KernelSU 권한 → ③ [저장된 폰트 재적용] → [소프트 리부팅] 체크리스트로 확장하고 `GUIDE-v1.0.md`에 같은 절 추가.
- **⑤ 감사에서 찾은 실제 버그 (파일 / 원인 / 영향 / 테스트)**:
  - `MainActivity.copyToClipboard`: null/빈 문자열도 성공으로 보고해 “복사했어요” 토스트가 거짓이 되던 문제 → boolean 반환 + 7경로 성공/실패 토스트. 테스트: 소스 검증.
  - `AppUpdater.Asset`/`Release.apkSize`: 원격 `size`(-1·`1e30`·상한 초과)를 그대로 `formatBytes`에 넘겨 가짜 TB 크기가 나올 수 있던 문제 → `isValidAssetSize`/`cleanAssetSize`. 테스트: 파싱 7종 + Asset 5종 + 소스 검증.
  - `MainActivity.buildUpdateCard`/`loadUpdateState`: 설치 뒤 남은 `update_notes_open`/`update_sha_open`이 다음 릴리스·설치를 펼친 상태로 여는 문제 → 선호값 위생. 테스트: 소스 검증 2건.
  - `buildScopePanel`/`buildRecoveryPanel`/`buildGuidePage`: 600 dp 가로 행(124/208 dp 칸)이 1.15× 라벨을 못 담아 줄바꿈되던 문제 → 전체 폭 1열. 테스트: 360/600 dp 폭 예산 + 소스 검증.
  - `confirmApply`: 고정 18 sp + 스크롤 없음 → `previewSp()` + `ScrollView`. 테스트: 소스 검증.
  - `restorePickedCache`: 손상 캐시 파일 잔여(최대 48 MB) + 선호값 타입 예외 가능 → `PickedCache` + `discardPickedCache` + try/catch. 테스트: 단위 12종 + 소스 검증.
  - `CompareSample.sanitizeInput`: 짝 없는 서로게이트 유지 → 쌍 단위 검사. 테스트: 4종.
  - `FontRepository.failAndRollback`: 롤백 제자리 `cp -f` + `xml` 폴더 선삭제 → `.tmp`→`mv` 원자 교체. 테스트: 샌드박스 롤백 스크립트/잔여물 + `sh -n`.
  - `font.sh install_boot_hook`: 공유 `$POST_FS.new` 경합 → `$POST_FS.new.$$`. 테스트: 병렬 8회 훅 설치 + 잔여 temp 0.
  - `Lang.compare_desc`: 낡은 “18sp” 안내 → 미리보기 글꼴 크기(12~40 sp)로 정정.
- 버전: `v1.3.4` (`versionName="1.3.4"`, `versionCode="48"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.3`→`PadFont/1.3.4` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 566 · Lang 3,931 · Guide 733 · AppUpdater+manifest 305 · UI model 1,796 · SliderTouchTest 49 · CompareSample 394 · font.sh 32 · CI 도우미 753 — 합계 8,559체크(v1.3.3 8,464 → +95).
- 릴리스 노트: [docs/releases/v1.3.4.md](docs/releases/v1.3.4.md)

## v1.3.3 (2026-12-29) — 업데이트 팝업 접기/지문/대기 APK 메타 · 카드 2줄 버튼·SHA-256 접이식 · 교차 감사 패치 (정식)

- **① 업데이트 팝업에도 접기/펼치기 · 서명 지문 요약 · 대기 APK 메타데이터**:
  - `MainActivity.showUpdateDialog`: 카드와 같은 `AppUpdater.notesCollapsible`/`notesFull`와 `update_notes_open` 상태를 공유합니다. `[릴리스 노트 더 보기]`/`[접기]`(`update_notes_more`/`update_notes_less`) 버튼을 누르면 다이얼로그를 다시 열어 펼친 노트를 보여 주고, 짧은 노트에는 버튼이 없습니다.
  - 설치된 앱의 서명 키 지문(`installedSignerFingerprint`, `update_signer_fingerprint`)과 대기 APK 지문(`update_pending_signer_fingerprint`)을 팝업에도 표시합니다.
  - `PendingMeta`/`pendingMeta(File)`: 워커 스레드(`refreshPendingSummary`)에서 `PackageManager.getPackageArchiveInfo`로 대기 APK의 versionName·versionCode·minSdk를 읽고 파일 크기(십진 KB/MB)와 함께 `update_pending_meta` 캡션으로 카드·팝업에 표시합니다(파싱 실패 필드는 `?`).
  - 대기 APK의 64-hex SHA-256은 카드·팝업 모두 `update_sha_ok_caption`에 짧게 보이고 `[SHA-256 전문 보기]`/`[SHA-256 접기]`(`update_sha_more`/`update_sha_less`, 상태 `update_sha_open`)로 펼칩니다.
  - 팝업 내용을 `ScrollView`에 담아 4,000자 펼침 노트가 `[나중에]`/`[업데이트]` 버튼을 화면 밖으로 밀지 않게 했습니다.
- **② 업데이트 카드 버튼 2줄 분리 + 대기 APK SHA-256 접이식 토글 (`PadCTS v1.3.4` · `PayCal v0.4.8` · `PadRemote v0.1.22` 교차 패치)**:
  - `[릴리스 페이지 열기]`는 단독 `Views.actions` 줄, `[주소 복사]`(`copyReleasePage`)·`[공유]`(`shareReleasePage`, `ACTION_SEND` chooser, 실패 시 클립보드 + `update_url_copied_toast`)는 둘째 줄. 셋을 한 줄에 넣어 600 dp에서 글자 폭이 ~130 dp로 줄어 1.15× 글꼴에서 잘리던 문제를 없앴습니다. 복사·공유 모두 실행 직전 `AppUpdater.isAllowedReleasePageUrl`을 다시 확인합니다.
  - 새 문자열 8개 × 6개 언어: `update_copy_url_btn`, `update_share_btn`, `update_url_copied_toast`, `update_share_chooser`, `update_sha_more`, `update_sha_less`, `update_sha_ok_caption`, `update_pending_meta`.
- **③ 교차 패치 (`SmoothOS v0.4.3` · `PadCTS v1.3.4`)**:
  - `AppUpdater.isSha256Hex(String)`: 정확히 64자 hex만 SHA-256으로 인정. `shortFingerprint`가 이 헬퍼를 쓰고, `refreshPendingSummary`의 대기 SHA(`fSha`)와 카드·팝업 표시가 이 검증을 통과한 값만 사용합니다.
  - `AppUpdater.buildNotes` `#` 제거 선형화: `while (line.startsWith("#")) line = line.substring(1).trim();` → 단일 인덱스 스캔(기존 의미 유지). 200,000개 `#` 제목 줄이 선형 시간에 처리됩니다.
  - `LiquidGlassTabBarModel.boundaryHapticDue`: 빼기 전에 `nowMs < lastTickMs` 선검사 — `Long.MIN_VALUE` 같은 역행 시각에서 `nowMs - lastTickMs` 오버플로로 햅틱이 울리던 경로를 막았습니다.
  - `MainActivity.installedSignerFingerprint`: 성공한 비어 있지 않은 지문만 `installedSignerFpCache`에 프로세스 수명 동안 캐시(실패·빈 읽기는 캐시하지 않음).
  - `objects.githubusercontent.com`·`release-assets.githubusercontent.com` 정확 일치, `DOWNLOAD_URL_MAX = 2048`, 실제 GitHub 302 `Location` 통과를 유지·라이브 재확인.
- **④ 감사에서 찾은 실제 버그 (파일 / 원인 / 영향 / 테스트)**:
  - `AppUpdater.buildNotes`: 펼친 릴리스 노트(`notesFull`)도 요약용 140자 줄 상한을 그대로 써서 긴 불릿 줄의 뒷내용이 `…`로 사라지던 문제 → 줄 상한을 `maxChars > 0 ? maxChars : 140`으로 분리(요약만 140자)하고 총 상한 초과 시 루프 조기 종료. 테스트: 500자 한 줄이 `notesFull`에서 온전히 보이고 6줄 요약은 140자에서 줄어듦, 5,000줄 본문이 4,000자 상한에서 빠르게 종료.
  - `AppUpdater.buildNotes`: `#` 제거 O(n²) → 선형 인덱스 스캔. 테스트: 200,000개 `#` + 뒤 텍스트 2초 내 처리·보존.
  - `MainActivity.showUpdateDialog`: 커스텀 다이얼로그에 ScrollView가 없어 펼친 노트가 버튼을 밀어냄 → `ScrollView`로 감싸 `setView(dialogScroll)`. 테스트: 소스 검증.
  - `MainActivity.loadUpdateState`: 저장된 `update_pending_apk` 이름을 검증하지 않아 `../` 경로가 cache/updates 밖 파일을 가리킬 수 있던 문제 → `AppUpdater.safeApkName(pendingName)` 통과 시에만 복원. 테스트: 소스 검증.
  - `AppUpdater.fetchLatestTag`: 수동 5홉 리다이렉트에서 첫 URL만 `hopAllowed` 검증 없이 연결하던 문제(`httpGetFollowing`은 첫 URL도 검사) → 루프 첫머리에서 첫 URL도 정책 검사. 테스트: `u -> false` 정책으로 첫 요청 거부 확인.
  - `MainActivity.refreshPendingSummary`: 해시 실패·손상 값을 검증 없이 대기 SHA로 받아들이던 문제 → `isSha256Hex` 통과한 소문자 64-hex만 저장·표시. 테스트: 헬퍼·소스 검증.
- 버전: `v1.3.3` (`versionName="1.3.3"`, `versionCode="47"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.2`→`PadFont/1.3.3` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 564 · Lang 3,924 · Guide 733 · AppUpdater+manifest 301 · UI model 1,779 · SliderTouchTest 49 · CompareSample 368 · font.sh 28 · CI 도우미 718 — 합계 8,464체크(v1.3.2 8,340 → +124).
- 릴리스 노트: [docs/releases/v1.3.3.md](docs/releases/v1.3.3.md)

## v1.3.2 (2026-12-29) — `font.sh` 상태 동시성·청크 실패 정리 · 업데이트 노트 접기/펼치기·서명 지문 · 302 검증·감사 (정식)

- **① `font.sh` `set_status` 동시성 + `writeFileChunked` 중간 청크 실패 정리**:
  - `assets/padfont/font.sh`: 공유 `status.tmp` 대신 PID별 `$STATUS.tmp.$$`에 쓰고 `mv -f`로 원자적 교체합니다. 부팅 훅과 앱이 동시에 `font.sh`를 실행해도 서로의 임시 파일을 덮어쓰거나 rename하지 않으며, 쓰기/rename 실패 시 자기 PID 파일만 지우고 `return 0`으로 본 작업(unmount/apply)을 중단하지 않습니다. `FontRepository.restoreScript(deleteSaved=true)`와 `failAndRollback` 무저장 분기가 `status.tmp`와 함께 `status.tmp.*`도 정리합니다. 테스트: `font-sh-test.sh [19]` 8개 병렬 `apply` 후 `active 1`·잔여 `status.tmp.*` 0개 확인.
  - `FontRepository.writeFileChunked`: 다중 청크(heredoc/printf) 중 하나라도 실패하면 즉시 `rm -f <대상>`으로 첫 청크의 부분 파일(`*.new`·staged XML 포함)을 지우고 실패 사유를 반환합니다(`stage/`·`*.new`만 대상이라 저장된 정식 파일은 지우지 않음). 테스트: `SandboxRootRunner.failChunkWriteAfterFirst`로 heredoc 2청크(`meta.new`)·printf 2청크(`long.xml.new`) 실패 후 대상 부재, 성공 경로 정확한 바이트 일치 대조.
- **② 업데이트 카드 릴리스 노트 접기/펼치기 + 서명 지문 요약**:
  - `AppUpdater.notesCollapsible(body)`/`notesFull(body)`: 정제·요약한 펼침 텍스트가 `NOTES_SUMMARY_CHARS`(220자)를 넘으면 접기/펼치기 버튼을 표시하고, `notesFull`은 `NOTES_FULL_MAX_CHARS`(4,000자) 상한으로 서로게이트 쌍을 보존하며 자릅니다. 짧은 노트는 버튼 없음. `summarizeNotes`(6줄 요약)와 줄 정제 로직을 `buildNotes`로 공유합니다.
  - `MainActivity`: 카드가 `update_notes`(8,000자 상한 `boundedNotes`)에서 요약 6줄을 보여 주고, 접을 수 있으면 `[릴리스 노트 더 보기]`/`[접기]`(`update_notes_more`/`update_notes_less` 6개 언어)로 `notesFull`을 펼칩니다. 펼침 상태는 `update_notes_open`에 저장되어 렌더·재생성·언어 전환 뒤에도 유지됩니다. `AppUpdater.shortFingerprint(sha256)`(앞 8…뒤 6 hex, 64-hex만)로 설치된 앱(`installedSignerFingerprint`)과 대기 APK(`archiveSignerFingerprint`)의 서명 키 지문을 `update_signer_fingerprint`/`update_pending_signer_fingerprint` 캡션으로 표시합니다.
- **③ 교차 패치 (`PadCTS v1.3.3` · `PadGuard v0.2.8` · `SmoothOS v0.4.2`)**:
  - `AppUpdater.isAllowedDownloadUrl`: `*.githubusercontent.com` 와일드카드를 제거하고 `objects.githubusercontent.com`·`release-assets.githubusercontent.com` 정확 일치만 허용합니다(raw/user-images/gist/서브도메인 거부). URL 상한을 `DOWNLOAD_URL_MAX = 2048` 상수로 통일하고 실제 GitHub release-asset 302 `Location`(서명 쿼리 약 947자)이 통과·전체 다운로드·SHA-256 일치함을 라이브 확인했습니다.
  - `Lang.format`: `String.format(Locale.ROOT, pattern, args)`이 패턴만 스캔해 치환된 인자(`%2$s`/`%1$s`/`%s`/`{2}`)를 다시 치환하지 않음을 단일 패스 회귀 테스트로 고정했습니다.
  - `MainActivity.startCheck`: `catch (Throwable t)`가 `recordCheckFailure(err)`로 실패 시각(`update_last_ms`)·`last_ok=false`(`update_last_ok`)·사유(`update_last_error`, 300자 정제)를 prefs에 즉시 기록하고, 정상 결과도 `lastUpdateOk`/`lastUpdateError`로 `saveUpdateState`/`loadUpdateState`에 유지합니다.
- **④ 감사에서 찾은 실제 버그 (파일 / 원인 / 영향 / 테스트)**:
  - `font.sh set_status`: 공유 `status.tmp` 경합으로 동시 실행 시 다른 실행의 상태를 덮어쓰거나 두 번째 `mv`가 `set -e`로 조기 종료될 수 있던 문제 → PID별 `status.tmp.$$`. 테스트: 병렬 8회 `apply` + 소스 검증.
  - `FontRepository.writeFileChunked`: 중간 청크 실패 시 첫 청크 부분 파일이 남던 문제 → 실패 시 부분 대상 `rm -f`. 테스트: heredoc/printf 청크 실패 샌드박스.
  - `AppUpdater.isAllowedDownloadUrl`: `*.githubusercontent.com` 와일드카드가 릴리스 자산과 무관한 호스트를 허용하던 문제 → 정확 일치 2개 호스트. 테스트: 거부/허용/947자 `Location`/2049자 거부.
  - `MainActivity.startCheck`: 런타임 예외 시 실패 시각·`last_ok`·사유 미기록으로 재시도 상태가 진행되지 않던 문제 → `recordCheckFailure`. 테스트: 소스/배선 검증.
  - `FontRepository.restoreScript`/`failAndRollback`: `status.tmp.*` 잔여 파일 → 정리 목록에 추가.
- 버전: `v1.3.2` (`versionName="1.3.2"`, `versionCode="46"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.1`→`PadFont/1.3.2` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 564 · Lang 3,868 · Guide 733 · AppUpdater+manifest 294 · UI model 1,756 · SliderTouchTest 49 · CompareSample 368 · font.sh 28 · CI 도우미 680 — 합계 8,340체크(v1.3.1 8,237 → +103).
- 릴리스 노트: [docs/releases/v1.3.2.md](docs/releases/v1.3.2.md)

## v1.3.1 (2026-12-29) — 숫자 칸 입력 초안 보존 · 교차 감사 패치(이중 햅틱·리다이렉트·URL 경로) · `font.sh`/롤백 정리 감사 (정식)

- **① 숫자 칸 입력 초안 보존 (`Draft`) + `-0`/`-000` 저장값 거부 (`GlassLevel`, `PreviewSize`, `MainActivity`)**:
  - v1.3.0 후보 ①: 미리보기 글꼴 크기(12~40 sp)와 투명도 % 칸이 입력 중인 글자(빈 칸·범위 밖 `150`·`-0` 등)를 초안(`GlassLevel.Draft` / `PreviewSize.Draft`)으로 보관해 **onPause·화면 재생성·언어/테마 전환·페이지 다시 그리기(`render`) 뒤에도 입력 중 글자와 인라인 오류를 복원**합니다. 복원 시 `setText`가 리스너 부착 전에 실행되어 **적용/저장 콜백(`spec.apply`)을 호출하지 않습니다**. 유효한 값은 즉시 적용·초안 삭제, `[−]`/`[+]` 경계(`applied` 그대로)나 `[고르기]` 선택도 초안을 비우고 텍스트를 정규화합니다.
  - `render()`/`renderPageContent()`가 페이지를 다시 그리는 동안 `rebuildingPage`를 세워, 뷰 분리로 생기는 포커스 이탈이 초안을 지우거나 토스트를 띄우지 않게 했습니다(`if (rebuildingPage || !v.isAttachedToWindow()) return;`, PadCTS v1.3.1 교차 패치).
  - `GlassLevel.draftText`는 **공백을 먼저 trim한 뒤 4자 상한**을 적용하고(제어/포맷 문자 제거), `GlassLevel.parseStrict`는 부호 있는 저장값(`-0`, `-000`, `+5`, `-5`)을 더 이상 0/5 %로 읽지 않고 기본값으로 떨어뜨립니다(`Integer.parseInt`가 `-7`을 0으로 클램프하던 버그). `PreviewSize.spFromStored`도 부호 있는 저장값을 22 sp로 돌립니다.
- **② 교차 감사 패치 (`LiquidGlassTabBar`, `AppUpdater`)**:
  - `LiquidGlassTabBar`: 드래그를 시작하는 첫 MOVE가 경계 햅틱을 한 번 더 울리던 **이중 햅틱을 `wasDragging` 가드로 차단**하고, 45 ms 스로틀을 `LiquidGlassTabBarModel.boundaryHapticDue(lastTickMs, now)`로 옮겼습니다(시계가 뒤로 가도 두 번 울리지 않음). ACTION_DOWN/MOVE의 NaN·무한대 좌표 거부(`finiteDown`), `count == 0` 가드, ∞ 위치 방어(`clampPosition`·`nearestIndex`·`indexAtX`·`isTapWithin`·`crossedBoundary`·`emphasisScale`)를 추가했습니다. 바 밖에서 뗀 탭·다중 손가락(`ACTION_POINTER_UP`)·`ACTION_CANCEL` 취소는 v1.2.9 동작을 유지합니다.
  - `AppUpdater.isAllowedCheckUrl`: 이 저장소의 https `api.github.com/repos/WaraGe/PadFont[/...]`와 `github.com/WaraGe/PadFont[/...]` 경로만 허용(다른 저장소·정확/하위 경로 외 거부), 2048자 상한, 공용 `hasUrlSafeChars`(공백·제어·포맷 문자 거부).
  - `AppUpdater.isAllowedDownloadUrl`: 이 저장소의 `github.com/WaraGe/PadFont/releases/download/...`·`api.github.com/repos/WaraGe/PadFont...` 경로만 + `hasSafePath`(`.`/`..`·`%`·역슬래시 거부) + 2048자 상한. 서명된 `githubusercontent.com` 자산 URL의 쿼리는 유지합니다.
  - `AppUpdater.isAllowedReleasePageUrl`: 2048자 상한·`hasUrlSafeChars`·`hasSafePath` 추가(`.../releases/../../Other/Repo` 같은 점 구간 거부).
  - `AppUpdater.isAllowedTagLocation`: 2048자 상한·`hasUrlSafeChars`·태그 부분 `isValidVersion` 검사(`/releases/tag/latest-draft` 같은 비버전 경로 거부).
  - `AppUpdater.fetchLatestTag`: 웹 대체 경로(`/releases/latest`)가 **최대 5홉 리다이렉트를 수동으로 따라가며** 중간 홉을 정책(`isAllowedCheckUrl`)으로 검사합니다(이 저장소 태그 경로는 즉시 태그 반환). 200 응답은 `readHtmlTagScoped`로 **512 KB 상한까지 읽고 상한에서 잘린 태그 후보는 버립니다**(`tagFromLatestPageBody(body, truncatedAtEnd)` — 이전에는 512 KB를 넘는 GitHub HTML이 `response too large`로 실패).
  - `AppUpdater.formatBytes`: 십진 `KB/MB/GB/TB` 전용, **999,999 B가 `1000.00 KB`가 아니라 `1.00 MB`로 승격**되도록 반올림 경계 수정. 업데이트 카드(대기 APK 실제 크기·알려진 릴리스 크기)와 업데이트 팝업에 `APK 크기: 1.00 MB` 캡션(`update_apk_size` 6개 언어)을 추가했고, [릴리스 페이지 열기] 버튼·대기 APK 설치 요약(`shortSha`·서명 상태)은 유지합니다.
- **③ 감사에서 찾은 실제 버그 (파일 / 원인 / 영향 / 테스트)**:
  - `FontRepository.writeHereDoc`: `cat > font.sh.new` 실패 뒤에도 `chmod`·`mv -f`가 그대로 실행돼 **잘린/빈 font.sh.new가 작동 중인 font.sh를 덮어쓸 수 있던 버그**. 이제 cat/chmod/mv 각각을 검사해 실패 시 `.new`를 지우고 `exit 12`로 중단합니다(이전 스크립트 보존). 테스트: 생성 스크립트 가드 문자열 + 실패한 heredoc 실행(shell) 테스트.
  - `FontRepository.failAndRollback`의 무저장(`else`) 분기: 첫 적용 커밋이 폰트 이동 뒤 XML/리스트 이동에서 실패하면 `[ -s custom.ttf ] && [ -f mounts.list ]`가 거짓이라 **방금 옮긴 custom.ttf(최대 48 MB)와 xml/*.xml이 롤백 뒤에도 `/data/adb/padfont`에 남던 누수**. 이제 완성된 저장 쌍이 없으면 반쪽 커밋 파일(xml·custom.ttf·mounts.list·meta·.new·stage)을 모두 지우고 복원합니다. 테스트: 첫 적용 `failCommitAfterFontMove` 샌드박스.
  - `FontRepository.sanitizeDisplayName`: 80자 자르기가 **서로게이트 쌍(이모지)을 반으로 잘라** 깨진 UTF-16을 meta에 쓸 수 있던 문제 → 상위 서로게이트면 한 칸 앞에서 자릅니다. 테스트: 79자 + 😀 이름.
  - `assets/padfont/font.sh` `install_boot_hook`: 부팅 훅 `.new` 쓰기/`chmod`/`mv` 실패 시 실패를 무시하고 `.new`를 남기던 것을 실패 시 `.new` 삭제 + 기존 훅 유지로 고쳤습니다.
- 버전: `v1.3.1` (`versionName="1.3.1"`, `versionCode="45"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.1` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 556 · Lang 3,837 · Guide 733 · AppUpdater+manifest 278 · UI model 1,749 · SliderTouchTest 49 · CompareSample 368 · font.sh 23 · CI 도우미 644 — 합계 8,237체크(v1.3.0 8,148 → +89).
- 릴리스 노트: [docs/releases/v1.3.1.md](docs/releases/v1.3.1.md)

## v1.3.0 (2026-12-29) — 미리보기 글꼴 크기(12~40 sp) · API 확인 요청 수동 5홉 리다이렉트 검증 · 감사 수정 (정식)

- **① 미리보기 글꼴 크기 (12~40 sp, 기본 22 sp)** (`PreviewSize`, `GlassLevel`, `MainActivity`, `Views`):
  - 설정 탭에 **미리보기 글꼴 크기** 아코디언(`settings.preview_size`)을 추가했습니다. v1.2.9 투명도 칸의 숫자 필드를 공용 `buildNumberFieldCard`로 뽑아 그대로 재사용합니다: 값 배지(숫자 탭 → 숫자 키패드 직접 편집, 4자 제한, `FOCUS_BLOCK_DESCENDANTS` 없음) + `sp` 단위, `GlassSeekBar`(12~40 sp 구간), 끝 캡션 `12 sp`/`40 sp`, `[−]`/`[고르기]`/`[+]` 스텝퍼(1 sp), 12~40 `NumberPicker` 휠 다이얼로그(휠 내부 입력·`[확인]` 재검증).
  - 범위 밖(11·41·150·1000)·비숫자(`12.5`, `-5`, `abc`)·빈 값은 즉시 **"잘못된 값입니다 (허용 범위: 12~40 sp)."** 인라인 오류(polite 라이브 리전) + 토스트로 안내하고 적용·저장을 막습니다. `GlassLevel.validateRangedInput` / `rangedInputValue`가 0~100 %와 12~40 sp의 공용 규칙이 되었고 `PreviewSize.validateInput` / `inputValue` / `step` / `label` / `spFromStored` / `fromStore` / `save`가 그 위에 동작합니다(`preview_sp` 저장, 잘못된 저장값은 22 sp).
  - 홈의 큰 미리보기(`Views.heroSample(page, sentence, tf, previewSp())`, 28 sp 초과 시 4줄 허용)와 **내 문장 비교**의 두 패널(`comparePanel(..., compareSizeSp)`)이 같은 크기를 씁니다. `PreviewSize.label(22)` = `"22 sp"`.
- **② API 확인 요청 수동 5홉 리다이렉트 검증** (`AppUpdater`):
  - 마지막 플랫폼 자동 리다이렉트 지점이던 `httpGetString`을 `httpGetFollowing(url, …, allowed, deniedMessage)`으로 통합했습니다. 첫 URL과 모든 리다이렉트 홉을 `isAllowedCheckUrl`(https `api.github.com`의 `/repos/WaraGe/PadFont/...` 경로만 — userinfo·비표준 포트·`..`/`.` 경로 구간·제어/포맷 문자·공백 거부)로 검증하고, 최대 `MAX_REDIRECT_HOPS`(5회 요청 = 4회 리다이렉트)까지 상대 `Location`을 해석해 따라갑니다. 초과 시 "too many redirects". `httpGetAllowedString`(`.sha256`)도 같은 함수를 씁니다.
  - `checkLatestFromUrls`에 테스트용 허용 정책 오버로드를 추가하고(프로덕션 3-인자 API는 `AppUpdater::isAllowedCheckUrl`), 자동 리다이렉트 `open()` 헬퍼·`setInstanceFollowRedirects(true)`를 삭제했습니다. `fetchLatestTag`는 `openNoRedirect`를 직접 씁니다.
- **③ 감사 수정 (실제 버그)**:
  - `LiquidGlassTabBarModel.crossedBoundary`: 같은 탭 칸 안을 움직일 때(예: 1.1 → 1.9)도 경계 인덱스를 반환해 드래그 내내 `CLOCK_TICK` 햅틱이 울리던 버그. 이제 `floor`가 바뀔 때만 처리를 반환합니다.
  - `AppUpdater.isAllowedTagLocation`: `/`로 시작하면 무조건 허용해 `//evil.example/WaraGe/PadFont/releases/tag/v9.9.9`(protocol-relative)와 `/Other/Repo/releases/tag/v9.9.9` 같은 다른 경로가 통과하고 그 태그 문자열이 최신 버전으로 채택되던 문제. 이 저장소의 `/<REPO>/releases/tag/` 경로 + 안전한 문자·구간만 허용합니다.
  - `FontRepository.restoreScript(deleteSaved=true)`: 실패/중단된 커밋이 남긴 `/data/adb/padfont/prev`·`prev.tmp` 스냅숏(구 폰트 사본 최대 48 MB)을 지우지 않던 누수. `rm -rf` 목록에 추가.
  - `FontRepository.sanitizeDisplayName`: 문서 제공자 표시 이름의 `
=`만 바꾸던 것을 `Diagnostics.clean`으로 ANSI·양방향·라인 구분자·제어 문자까지 정제(빈 결과는 `custom.ttf`).
  - `MainActivity.onActivityResult`: 실패한 폰트 선택이 디스크 캐시는 지키면서도 화면의 `pickedFile`/`pickedName`/`pickedInfo`를 모두 null로 지워 이전 미리보기가 사라지던 문제. 이제 `pickedError`만 설정하고 이전 미리보기를 유지합니다.
  - `MainActivity.restorePickedCache`: 프로세스가 복사 도중 종료돼 남은 `picked-font.ttf.tmp`(최대 48 MB)를 시작 시 삭제. 저장된/선택된 표시 이름을 `Diagnostics.clip(…, 80)`으로 정제.
- **④ 문자열 9키 × 6개 언어** — `num_range_sp`, `preview_size_title`, `preview_size_summary`, `preview_size_scope`, `preview_size_slider_desc`, `preview_size_hint`, `preview_size_caption`, `a11y_num_dec_sp`, `a11y_num_inc_sp`.
- 버전: `v1.3.0` (`versionName="1.3.0"`, `versionCode="44"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.3.0` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 548 · Lang 3,830 · Guide 733 · AppUpdater+manifest 264 · UI model 1,735 · SliderTouchTest 49 · CompareSample 368 · font.sh 23 · CI 도우미 598 — 합계 8,148체크(v1.2.9 7,996 → +152).
- 릴리스 노트: [docs/releases/v1.3.0.md](docs/releases/v1.3.0.md)

## v1.2.9 (2026-12-29) — 숫자 입력 통일(키패드·±1·휠) · 범위 초과 명시 오류 · 업데이트 카드 릴리스 페이지/설치 요약 · 최근 선택 폰트 미리보기 · 탭 바 교차 패치 (정식)

- **① 숫자 입력 통일 — 키패드 직접 편집 + 1% 스텝 + 0~100 휠 + 명시적 범위 오류** (`GlassLevel`, `MainActivity`, `Views`):
  - 하단 바·카드 투명도 % 칸의 값 배지를 편집 가능한 숫자 필드(`EditText`, `TYPE_CLASS_NUMBER`, `IME_ACTION_DONE`, `FOCUS_BLOCK_DESCENDANTS` 없음)로 바꿔 **숫자를 탭하면 키패드로 직접 입력**할 수 있습니다. 옆에 `%` 단위, 아래에 `GlassSeekBar`(0~100%)와 `0% · 불투명` / `100% · 완전 투명` 끝 캡션을 유지했습니다.
  - 스텝퍼 행 `[−]` / `[고르기]` / `[+]`: `[−]`/`[+]`는 `GlassLevel.step(current, ±1)`로 1%씩 움직이고 0~100 밖으로 넘치지 않습니다(0에서 −, 100에서 +는 그대로). `[고르기]`는 0~100 `NumberPicker` 다이얼로그를 열며, 휠의 숫자를 탭해 키패드로 직접 입력할 수도 있습니다.
  - **범위 초과·비숫자·빈 값은 조용히 클램프하지 않습니다**: `GlassLevel.validateInput`이 `INPUT_OK / INPUT_EMPTY / INPUT_NOT_NUMBER / INPUT_OUT_OF_RANGE`를 구분하고(101·150·1000·99999999999999999999는 OUT_OF_RANGE, -1·+5·4.5·abc는 NOT_NUMBER, 빈 값·`%`만은 EMPTY), 잘못된 값이면 **"잘못된 값입니다 (허용 범위: 0~100%)."** 를 인라인 오류(`ACCESSIBILITY_LIVE_REGION_POLITE`, danger 색)로 즉시 표시하고 완료·포커스 이탈·`[확인]`에는 토스트도 띄우며 적용·저장을 막습니다.
  - `NumberPicker` 내부 `EditText`(`Views.numberPickerInput`)의 실시간 입력과 `[확인]` 버튼을 모두 같은 규칙으로 재검증합니다. 유효한 값만 `applyPercent`로 슬라이더·저장(`dock_glass_pct`/`card_glass_pct`)·실시간 미리보기에 반영됩니다.
  - 날짜·시간 입력 칸과 애니 속도·미리보기 글꼴 크기 칸은 PadFont에 없습니다(전수 점검표는 릴리스 노트 참조). 비교 문장 입력은 텍스트 입력으로 그대로 둡니다.
- **② 업데이트 카드 — 검증된 릴리스 페이지 + 대기 APK 설치 요약** (`AppUpdater`, `MainActivity`):
  - `parseLatestRelease`가 로드 시점에 모든 자산의 `browser_download_url`을 `isAllowedDownloadUrl`(https GitHub 릴리스 호스트만)로 미리 검증해 통과하지 못한 자산은 버립니다. `html_url`도 `Guide.isWebUrl` + `isAllowedReleasePageUrl`을 통과할 때만 유지합니다.
  - `fetchLatestTag`는 리다이렉트 `Location`을 이 저장소의 https `/releases/tag/` 경로로 제한(`isAllowedTagLocation`)하고, 200 본문 경로는 이 저장소의 `/releases/tag/<tag>` 링크에서만(닫는 따옴표 등 태그가 아닌 문자에서 끊어) 유효한 버전 태그를 읽습니다(`tagFromLatestPageBody` — 기존 구현은 HTML의 닫는 `"`가 태그에 붙어 200 경로가 항상 실패하던 실제 버그).
  - 업데이트 카드에 `AppUpdater.releasePageUrl(lastUpdatePageUrl)`로 검증한 [릴리스 페이지 열기] 버튼을 추가했고(`update_page`에 저장), 설치 대기 중인 APK(`pendingInstall`)의 이름·SHA-256 앞 12자(`shortSha`)·서명 비교(`signerStateFor` → `SIGNER_MATCH/MISMATCH/UNKNOWN`)를 요약 캡션으로 보여 줍니다.
- **③ 최근 선택 폰트 미리보기 유지 + 원자적 사본** (`MainActivity`):
  - 고른 폰트를 `picked-font.ttf.tmp`에 복사·검사한 뒤에만 `picked-font.ttf`로 rename하여, 실패·부분 복사가 이전 미리보기 캐시를 잘라내지 않게 했습니다(기존에는 실패한 선택이 캐시를 덮어써 망가뜨렸습니다).
  - 표시 이름·크기를 `picked_name` / `picked_size`에 저장하고 `restorePickedCache()`가 새 프로세스에서도 그 사본을 다시 검사해 히어로·비교 미리보기를 복원합니다(원본 URI 권한 없이 동작, 크기 불일치·손상 시 저장 이름 삭제).
- **④ 제자리 truncate 금지 (FontMM 교훈) + 소스 검증** (`FontRepository`, `assets/padfont/font.sh`, 테스트):
  - `FontRepository.writeHereDoc`이 `font.sh.new`에 쓴 뒤 `chmod 700` + `mv -f`로 원자적으로 교체합니다(콜드 부팅 훅이 `font.sh`를 실행하는 중에 반만 쓰인 스크립트를 볼 수 있던 경합 제거). `restoreScript`·`stagingCleanupScript`가 `font.sh.new`도 정리합니다.
  - `FontInspectorTest`가 `font.sh`의 모든 리다이렉트가 `.tmp`/`.new`/`/dev/null`만 향하는지, `truncate`가 없는지, `FontRepository`가 `custom.ttf`·`mounts.list`·`meta`·`xml/*`를 제자리에서 쓰지 않는지 검증합니다.
- **⑤ GUIDE 6개 언어 — OPD2515 17.0.2.300(CN01)(C.10) OTA 재확인** (`Guide`, `Lang`): "• OPD2515 17.0.2.300(CN01)(C.10) OTA 뒤에는 임시 루팅(Shark-en·KernelSU)과 PadFont 폰트 마운트 상태를 한 번 다시 확인하세요."를 6개 언어로 "더 알아두면 좋은 점"에 추가했습니다.
- **⑥ 교차 패치( PadCTS v1.2.9 · PayCal v0.4.4 · PadCTS v1.2.8)**:
  - `LiquidGlassTabBarModel`: `isTapWithin`(탭이 바 안에서·터치 슬롭 이내에 끝나야 함), `scaleRectInside`(1.07배 알약을 캡슐 안으로 클립), `clampPosition`/`nearestIndex`/`indexAtX`/`snapIndex`/`emphasisScale`의 NaN 방어.
  - `LiquidGlassTabBar`: `isTapWithin`으로 바 밖·세로 스크롤 후 뗀 손가락에서의 탭 선택 방지(기존엔 손을 뗀 x 위치의 탭이 선택될 수 있던 실제 버그), `ACTION_POINTER_UP`에서 잡기/드래그 취소·스냅 복귀, NaN 이동 무시. 1.07× 확대가 최소 폭에서도 4 dp 동심원 패딩 안에 머무는지 테스트로 고정.
  - `Views.sectionAccordion`: 제목 최대 3줄(큰 글꼴), `?` 도움말 본문 polite 라이브 리전 + 열 때 `announceForAccessibility`.
  - `Views.clamped` + `topBar()`: 넓은/가로 화면에서 상단 바를 페이지와 같은 960 dp 폭으로 잘라 중앙 정렬(로고가 왼쪽 시작선에 맞음). 아이콘 라벨은 큰 글꼴에서 2줄.
  - `LiquidGlassDrawable.setAlpha`: PadFont는 이미 `alpha/255` 배수(색 알파 위에 곱) 구조임을 테스트로 재확인.
- 버전: `v1.2.9` (`versionName="1.2.9"`, `versionCode="43"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.2.9` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 545 · Lang 3,766 · Guide 733 · AppUpdater+manifest 250 · UI model 1,716 · SliderTouchTest 49 · CompareSample 368 · font.sh 23 · CI 도우미 546 — 합계 7,996체크(v1.2.8 7,667 → +329).
- 릴리스 노트: [docs/releases/v1.2.9.md](docs/releases/v1.2.9.md)

## v1.2.8 (2026-12-29) — 상태 유지 · 큰 글꼴 히어로 · 경계 틱 햅틱 · 보안/롤백 변형 감사 (정식)

- **① 상태 유지** (`Views`, `MainActivity`, `ScrollAnchor`):
  - **`?` 도움말 열림 상태 저장**: 아코디언의 `?` 도움말이 회전·다크모드 전환·준비 항목 재확인·언어 변경·프로세스 재생성마다 닫혔습니다. 이제 `help.<key>`에 저장하고 다시 그릴 때 `×` 아이콘·본문 표시·`a11y_help_hide` 설명/툴팁까지 복원합니다. 아코디언(`open.<key>`)은 그대로입니다.
  - **섹션 앵커 스크롤 복원(`ScrollAnchor`, 순수 Java)**: 픽셀 오프셋 대신 화면 맨 위에 보이는 섹션(자식 인덱스) + 그 안의 오프셋을 저장·복원해 회전·재확인으로 높이가 바뀌어도 같은 섹션이 상단에 고정됩니다(스크롤 범위로 클램프). `onSaveInstanceState`에 `anchorIndex`/`anchorOffset` 저장, `onCreate`에서 복원. 탭 전환 시에만 맨 위로 이동하며 앵커를 비웁니다.
- **② 큰 글꼴 히어로 자동 축소 + TalkBack 순서·장식 정리** (`HeroFit`, `Views`, `MainActivity`):
  - **`HeroFit`(순수 Java)**: 34 sp 히어로가 시스템 글꼴 1.3×~2.0×·좁은 창에서 2줄을 넘지 않도록 자동 축소합니다. 상한은 34 × 1.3 = **44.2 sp**, 하한은 **28 sp**(작은 글꼴 설정 0.8× 등에서는 그보다 커지지 않음). 2.0× → 14~22 sp, 1.5× → 19~29 sp, 1.0× → 28~34 sp.
  - **TalkBack 순서 명시**: 아코디언 헤더에 ID + `setAccessibilityTraversalAfter`로 제목/펼치기 → `?` → 도움말 → 패널 순서를 고정하고 패널에 `setAccessibilityPaneTitle(title)`을 지정했습니다.
  - **장식 뷰 숨김**: 상태 점·새로고침 힌트·확인 중 스피너·홈 CTA 스피너·헤더 로고에 `IMPORTANT_FOR_ACCESSIBILITY_NO`.
- **③ 크리스탈 유리 유지 + 경계 틱 햅틱·알약 대비** (`UiTokens`, `LiquidGlassTabBar`, `LiquidGlassTabBarModel`):
  - 선택 알약 알파 하한을 라이트 23 → **26(0.102)**, 다크 46 → **51(0.20)**으로 올렸습니다(디자인 범위 0.09–0.14 / 0.18–0.26 내, 전 구간 단조 감소, 선택 아이콘 대비 7:1 이상).
  - 드래그 중 알약이 탭 슬롯 경계를 넘을 때마다 가벼운 `CLOCK_TICK` 햅틱(`LiquidGlassTabBarModel.crossedBoundary`, 45 ms 간격 제한 `BOUNDARY_HAPTIC_MIN_MS`).
- **④ 참고 스킬 5종 심층 감사 — 실제 결함 수정**:
  - **`AppUpdater` 다운로드 리다이렉트 호스트 검증**: 자동 리다이렉트를 믿던 `downloadToFile(String, File)`을 수동 5홉 추적 + `isAllowedDownloadUrl`(https + GitHub 릴리스 호스트만, `user@host`·비표준 포트·타 스킴 거부)로 바꿨습니다. `.sha256` 자산은 검증 경로 `httpGetAllowedString`으로 옮기고, 설치 차단 대화상자의 릴리스 페이지 버튼은 `isAllowedReleasePageUrl`(이 저장소의 https 릴리스 페이지만) 통과 시에만 엽니다.
  - **`Diagnostics` FORMAT 단일 규칙**: 보이지 않는 문자를 `Character.FORMAT`(Cf) 단일 규칙으로 제거(U+2060 word joiner, U+061C, U+180E, bidi isolate 등 포함), U+2028/U+2029는 공백으로, `clip`/`tail`은 `max ≤ 0`이면 빈 문자열을 반환합니다.
  - **`Guide.isWebUrl` https 전용 게이트**: `openGuideLink`·`openUrl`은 `https://`·호스트 있음·공백/제어/format 문자 없음·표준 포트(443)만 허용합니다(안내 링크 8개 전부 통과).
  - **업데이트 팝업 릴리스 노트 정제**: `summarizeNotes`가 줄마다 `Diagnostics.clean`으로 제어/format 문자를 걸러내고 서로게이트 페어를 깨지 않고 자릅니다.
  - **폰트 롤백 안전성 2건 (`FontRepository`)**: ① 커밋 이동 직전 정식 설정(`custom.ttf`·`mounts.list`·`meta`·`xml/*`)을 `DIR/prev`로 스냅숏(prev.tmp → rename)해 두고, `commitMoveScript`가 중간에 실패하면(새 폰트는 이동, XML 이동 실패 등) 스냅숏을 되돌려 옛 설정을 다시 마운트합니다(성공 시 스냅숏 삭제). ② `failAndRollback`이 Java의 `hadSaved` 대신 기기에서 직접 저장 설정 존재를 확인해, prep이 `@@had`를 찍기 전에 실패해도 부팅 훅(`FONT_KEEP_HOOK=1`)과 저장 폰트를 보존합니다. 새 문자열 `repo_snapshot_failed` 6개 언어.
- **⑤ 해외 ColorOS 17 동향**: LiquidFont 5슬롯·`OPSans-En`·`font_fallback.xml`·FontsProvider 우회, FontMM v26.12.0-beta.1(일본어·한국어 독립 슬롯, 매핑 중 파일 제자리 truncate 금지 → 임시 파일 rename 교체), font-settings v3.0.0·LiteFont·OFont(LSPosed 즉시 적용), OPD2515 `17.0.2.300(CN01)` C.10 — PadFont는 훅 0·`su`만 원칙 유지.
- 버전: `v1.2.8` (`versionName="1.2.8"`, `versionCode="42"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.2.8` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 536 · Lang 3,631 · Guide 718 · AppUpdater+manifest 231 · UI model 1,619 · SliderTouchTest 49 · CompareSample 368 · font.sh 23 · CI 도우미 492 — 합계 7,667체크(v1.2.7 7,606 → +61).
- 릴리스 노트: [docs/releases/v1.2.8.md](docs/releases/v1.2.8.md)

## v1.2.7 (2026-12-29) — 전체 반투명 크리스탈 유리 탭바 · Nothing OS/애플 설정 전면 리디자인 · Diagnostics 감사 (정식)

- **① 전체 다 선명한 반투명 크리스탈 유리 탭바** (`UiTokens.java` 신규 · `LiquidGlassDrawable` · `LiquidGlassTabBar` · `GlassDock`):
  - **서리 블러 0%**: `GlassDock`의 API 31+ `RenderEffect` 12 dp 블러와 `RenderNode` 스냅샷을 완전히 제거했습니다(스크롤 자동 숨김만 유지). 도크 뒤 페이지가 선명하게 그대로 보입니다.
  - **불투명 반전 알약 0%** — 바깥 캡슐과 선택 알약을 PayCal v0.4.2 · PadCTS v1.2.6과 같은 공식으로 반투명 크리스탈 유리로 통일했습니다: 바깥 캡슐 라이트 흰빛 `0.22~0.35`(alpha 56~89) / 다크 흰빛 `0.08~0.14`(20~36) + 1 dp 헤어라인 + `1.5 dp` 스펙큘러 림 + 상단 렌즈; 선택 알약 라이트 `rgba(0,0,0,0.09~0.14)` / 다크 `rgba(255,255,255,0.18~0.26)` + `1.25 dp` 림 + 렌즈. 투명도 슬라이더 0~100%에서 `UiTokens.crystalCapsuleAlpha`·`crystalPillAlpha` 범위 안에서 단조 감소합니다.
  - **선택 아이콘·글자** 라이트 `#111111` / 다크 `#FFFFFF`(비선택 muted), `1.07×` 확대(1.06~1.08 렌즈 범위) + 감쇠 스프링 스냅(220/16/0.8) + 햅틱(`CLOCK_TICK`·`CONTEXT_CLICK`) + 드래그 droplet pill + 통과 탭 물결 flex. 하드웨어 가속이 없으면 `UiTokens.crystalTier`가 그라데이션 없는 폴백으로 내려갑니다.
  - **카드/패널·다이얼로그**: `#F5F6F8`(라이트)/`#141414`(다크) 단색 + `#E8EAED`/`#262626` 1 dp 헤어라인. 다이얼로그는 항상 불투명. `LinearGradient`는 `buildCapsuleHighlights()` 2개 생성 + 2개 `setShader(null)`뿐(테스트로 기계 검증).
- **② Nothing OS · 애플 설정 스타일 전면 리디자인** (`MainActivity` · `Views` · `Readiness`):
  - **걷어 낸 것**: 중첩 카드 박스(`Views.card`·`overline`·`cardHeader`·`disclosure`·`tonalTextButton` 삭제), 영문 오버라인(`STATUS`·`FONT`·`SCOPE`·`APPLY`·`GUIDE`·`THEME`·`LANGUAGE`·`ICON`·`UPDATE` 등 0개), 장황한 설명문.
  - **HOME**: 순수 `#FFFFFF`/`#000000` 배경 위 **34 sp 볼드 히어로**(선택 폰트 이름 / 폰트 적용 중 / 백업 없음 / 다시 적용 필요 / 순정 폰트 / 임시 루팅 필요 / 확인 중, `-0.02em`, 2줄, `LIVE_REGION_POLITE`) + 1~2줄 요약 + **22 sp 큰 샘플 문장 미리보기**(선택 폰트로 실제 렌더, 내 문장 비교 입력을 따라감) + **핵심 캡슐 CTA 1개**(`폰트 고르기` / `폰트 적용`, 56 dp · radius 28).
  - **접이식 수납**: HOME 4개(상태 자세히 보기 · 내 문장 비교 · 적용 범위 · 복구 · 다시 적용), SETTINGS 6개(테마 · 하단 바 투명도 · 카드 투명도 · 언어 · 앱 아이콘 · 업데이트), GUIDE 6개(한눈에 보기 · 준비물 바로가기 · 단계별 따라 하기 · PC 한 번에 설치 · FAQ · 알아두면 좋은 점)를 1 dp 구분선 행 + 아코디언 + `?` 도움말(48×48 dp, `?`↔`×`, `a11y_help_show/hide` + tooltip)로 정리했습니다. 기능 100% 보존.
  - **좁은 창 아이콘 라벨**: 패널 안쪽 여백 24 dp로 360 dp 3열 칸이 93 dp가 되며 넘치던 태국어 라벨을 `NarrowLayout.iconLabelSp`(3열 11 sp / 5열 12 sp)로 수정했습니다.
- **③ 참고 스킬 5종 점검·적용** (`reference-skills/README.md`):
  - **security-audit-skill**: PadCTS v1.2.6에서 고친 `RootRunner.failureDetail()` 진단 문자열 정제 누락이 PadFont의 같은 공용 헬퍼에도 남아 있던 것을 새 순수 Java `Diagnostics`(`clean`·`clip`·`tail`, CSI/OSC/two-char escape 고정점 제거, C0/C1·bidi·zero-width 제거, 서로게이트 페어 보존)로 수정했습니다. 적용 범위: `RootRunner.failureDetail`(launchError·su stderr), `FontRepository.restoreFailureMessage`(font.sh stderr), 상태 파일의 `lastStatus`·`savedName`·`savedSummary`, `Readiness` 오류 상세, MainActivity 상태 오류·예외 메시지.
  - **ponytail**: 삭제 헬퍼 호출처 정리, 공용 헬퍼(`Views.hero`·`heroSample`·`ctaButton`·`rowDivider`·`sectionAccordion`) 통합, 비자명 로직 회귀 테스트 고정.
  - **impeccable**: 장식 구분선 `IMPORTANT_FOR_ACCESSIBILITY_NO`, 히어로 `LIVE_REGION_POLITE`, `?` 48 dp·설명·툴팁, 22 sp 샘플 3줄 제한, 6개 언어 폭 예산 테스트.
  - **taste-skill**: 첫 화면이 상태·폰트·샘플·CTA 중심, 설명문은 `?` 도움말로 이동.
  - **ECC**: 기준선 7,446체크 확인 → 구현 → v1.2.7 회귀 테스트 → 전체 스위트 재실행 → 문서·v1.2.8 후보 기록.
  - 용량 표기는 `KB`/`MB`/`GB`만 사용(이진 단위 접두 표기 0건).
- **④ 6개 언어·문서**: 신규 15키 + 크리스탈 공식에 맞춘 하단 바 문구 3개를 6개 언어로 갱신, README 6개 언어·`GUIDE-v1.0.md`·`docs/releases/v1.2.7.md` 갱신.
- 버전: `v1.2.7` (`versionName="1.2.7"`, `versionCode="41"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.2.7` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 522 · Lang 3,624 · Guide 718 · AppUpdater+manifest 221 · UI model 1,591 · SliderTouchTest 49 · CompareSample 368 · font.sh 23 · CI 도우미 490 — 합계 7,606체크(v1.2.6 7,446 → +160).
- 릴리스 노트: [docs/releases/v1.2.7.md](docs/releases/v1.2.7.md)

## v1.2.6 (2026-12-28) — 네이티브 리퀴드 글래스 탭 바 · leem0gi 공식 9가지 · 문장 비교→적용 확인 · ColorOS 17 (정식)

- **① 네이티브 리퀴드 글래스 플로팅 탭 바** (신규 `LiquidGlassTabBar.java`, 순수 Android Java · 외부 의존성 0, 모델 `LiquidGlassTabBarModel.java`):
  - `Kashifstar151/rn-liquid-glass-bottom-tabs` 원리 적용: 플로팅 캡슐 **바깥 28dp − 패딩 4dp = 내부 선택 알약 24dp**(동심원 공식), 높이 72dp → 알약 64dp.
  - **드래그해서 탭 이동**: 누르면 잡고(`GRAB_SCALE 1.05`, 1.04~1.06 창) 손가락을 따라 알약이 움직이며 지나가는 탭 아이콘이 살짝 확대(`emphasisScale`), 손을 떼면 가장 가까운 탭으로 **탄성 스냅**(스프링 stiffness 220 · damping 16 · mass 0.8, 2ms semi-implicit Euler). 탭(짧게 누르기)은 해당 탭 선택.
  - **3단계 폴백(그라데이션 0%)**: API 31+ `RenderEffect` 블러(도크 배경, `GlassDock` 마스크가 28dp 모서리·4dp 안쪽을 그대로 따름) → 반투명 단색 틴트(API 28–30) → 100% 맑은 테두리. `LiquidGlassDrawable`에서 LinearGradient·sheen·bounce·RuntimeShader 광택을 모두 제거해 **순수 단색 틴트 + 1dp 단색 테두리 + 2단계 그림자**만 남겼습니다.
  - 스크롤 하단 패딩 120dp(5×24)로 막대가 마지막 카드를 가리지 않습니다. 접근성: 막대·탭 `contentDescription`, 셀 클릭/포커스 유지.
- **② `@leem0gi` 릴스 1탄 4대 공식** (`UiSpec`):
  - **동심원 모서리**: `inner = outer − padding` — 카드 24dp/패딩 16dp → 안쪽 8dp, 대화상자 24/16 → 8, 탭 바 28/4 → 24.
  - **그림자/엘리베이션 1~2단계**: `ELEVATION_CARD 1`(접촉 그림자 1겹), `ELEVATION_FLOATING 2`(접촉+확산 2겹), 인디케이터 0(그림자 없음). 기존 5겹 루프 제거.
  - **강조색은 핵심 CTA 한 곳만**: 홈의 [폰트 적용], 설정의 [업데이트 설치](새 버전이 있을 때), 대화상자의 긍정 버튼만 `primaryButton`(채운 강조색)이고, 범위·테마·언어의 선택 상태는 `Views.selectedButton`(표면_high + 2dp 강조 테두리 + 강조 글자 + ✓)으로 바꿨습니다.
  - **아이콘 1세트 선 굵기 통일**: `op_ic_*` 24dp Material 채움 벡터 세트 하나만 사용하고(모든 아이콘 24dp viewport·단일 path·흰색 fill·stroke 없음), 역할별 크기를 토큰으로 고정(`ICON_TAB 24` · `ICON_INLINE 20` · `ICON_HINT 16` · `ICON_BUTTON 24`).
- **③ `@leem0gi` 릴스 2탄 여백 5대 공식** (`UiSpec` + `Views` 전면 적용):
  - **여백은 8·16·24dp만** (`UiSpec.ONE/TWO/THREE`, `isSpacing`, `snapSpacing`) — `Views`에서 2/3/4/5/6/10/12/14/18/22dp 리터럴 제거.
  - **같은 묶음 8dp · 묶음 사이 24dp** (`GROUP_GAP 8`, `SECTION_GAP 24`) — 카드 간 24dp, 항목 간 8dp.
  - **왼쪽 시작선 하나로 통일** — 헤더 로고 좌우 패딩을 페이지 좌우 패딩(16/24dp)과 같게, 상태 행 좌측 패딩 0.
  - **버튼 터치 영역 최소 48×48dp** — 버튼 48dp, 아이콘 버튼 48dp, 액션 칩 48dp, 아코디언 행 48dp, 입력 필드 48dp.
  - **인접 버튼 사이 최소 8dp 간격** (`BUTTON_GAP 8`, 가로 오른쪽 마진·세로 아래 마진 8dp).
- **문장 비교 → 적용 확인 연결** (`confirmApply`, `GlyphClass`):
  - 폰트 적용 확인 대화상자에 **내 문장**(선택 폰트로 미리 그린 문장), **cmap 커버리지 요약**(모두 포함 / 누락 N종류 + 글자 목록 / 문자표를 못 읽음), **「누락 문자 분류 보기」** 버튼과 분류 목록(한글 음절 · 한글 자모 · 영문/라틴 · 숫자 · 통화·단위 기호 · 화살표 · 문장부호 · CJK · 이모지 · 기타)을 표시합니다.
  - `GlyphClass`(순수 Java): 코드 포인트 분류·그룹핑(표시 순서 고정, 중복 제거, 통화/단위·화살표를 일반 문장부호보다 먼저 분류).
- **복구 상태 검증 심화** (`FontRepository`, `Readiness`):
  - 부팅 훅(`/data/adb/post-fs-data.d/padfont.sh`)의 **PadFont 헤더(`# PadFont: system font`)** 와 **실행 권한(`-x`, chmod 755)** 을 추가 검사 — 헤더가 없거나 실행 권한이 없으면 OK가 아니라 **「훅 점검 필요」** 경고와 복구 안내를 보여 줍니다.
  - `/data/adb/padfont/status` 파일 mtime(`stat -c %Y`)으로 **마지막 적용·복구 시각**을 읽어 4번째 복구 행으로 표시(적용 N개 마운트 / 순정 복구 / 오류 / 기록 없음 / 시각을 못 읽음).
  - 전체 상태 읽기와 글꼴 재확인 프로브가 `applyStatusBlocks()` 파서를 공유하고, `@@statustime`·`@@latin`·`@@xml` 블록을 추가했습니다(알려진 대상 경로만 채택해 에코된 잡음을 무시).
- **ColorOS 17 발굴(`LiquidFont` · `FontMM` 참고)**:
  - **`OPSans-En` 영문 경로**: 기기에 존재하는 라틴 글꼴 경로(Roboto · SysSans-En · OPSans-En · SysFont)를 감지해 가이드 「ColorOS 17 폰트 경로 점검」에 표시합니다.
  - **`/system/etc/font_fallback.xml`**: ColorOS 17은 `fonts.xml`을 DEPRECATED로 표시하고 `font_fallback.xml`을 먼저 읽습니다 — PadFont는 이미 기기에 있는 4개 XML(`font_fallback.xml` 포함)을 모두 패치하며, 감지된 XML 목록을 가이드에 보여 줍니다.
  - **Play 스토어·Chrome·Gmail 다운로드 가능 폰트 우회 주의**: Google Play 서비스의 `FontsProvider`가 `system/fonts`를 우회하므로 이 앱들 안 영문·숫자는 바뀌지 않을 수 있고, PadFont는 GMS 끄기·FontsProvider 비활성화를 하지 않는다는 경고를 가이드에 추가했습니다. 출처는 `docs/releases/v1.2.6.md`.
- **품질·감사**: `GlassDock`의 스크롤 리스너가 매 스크롤마다 `AccessibilityManager`를 조회하고 `DecelerateInterpolator`를 새로 만들던 것을 1회 생성으로 바꿨고, API 28–30(배경 뷰 없음)에서 `getChildAt(0)`이 막대 자체를 가리키던 문제를 백드롭 필드 참조로 정리했습니다. 배경은 순수 `#FFFFFF`/`#000000` 단색 유지, 설정 아코디언 유지.
- 버전: `v1.2.6` (`versionName="1.2.6"`, `versionCode="40"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.2.6` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 522 · Lang 3,518 · Guide 718 · AppUpdater+manifest 221 · UI model 1,554 · SliderTouchTest 49 · CompareSample 368 · font.sh 23 · CI 도우미 473 — 합계 7,446체크(v1.2.5 7,034 → +412).
- 릴리스 노트: [docs/releases/v1.2.6.md](docs/releases/v1.2.6.md)

## v1.2.5 (2026-12-28) — 이슈 #1 내 문장 비교 · 복구 상태 · 엄격 파서 감사 (정식)

- **이슈 #1 「폰트 적용 전 내 문장 비교 및 적용 후 복구 확인」 반영** (`CompareSample`, `FontInspector.Coverage`, `MainActivity.buildCompareBlock`):
  - **내 문장 비교(우선)**: 폰트를 고르면 FONT 카드가 「내 문장 비교」로 바뀝니다. 한 줄(최대 80 코드 포인트)을 입력하면 **기본 글꼴(현재 시스템)**과 **선택한 폰트**를 같은 크기(18sp) 두 패널에 같은 문장으로 그립니다(넓은 화면 좌우 나란히, 360dp는 세로 스택). 예시 칩은 `받침`·`기호 ₩ ℃`·`화살표 ← →`·`숫자 0-9`·`혼합 문자`·`기본 예시`이고, 비어 있으면 기본 문장 `밝은 한글 ₩9,800 23℃ ← → Aa`(받침·₩·℃·화살표·숫자·혼합)를 씁니다.
  - **대체 글꼴 정직 안내**: 선택한 폰트의 Unicode `cmap`(format 4/12)을 코드 포인트별로 읽어, 문장 중 폰트에 없는 글자를 **경고 콜아웃으로 나열**하고 “시스템 대체 글꼴로 그려지므로 이 모양을 선택한 폰트의 글자로 단정하지 마세요”라고 안내합니다. 문자표를 못 읽거나 파일을 못 읽으면 그 사실을 그대로 표시합니다.
  - **저장 안 함**: 입력 문장은 `compareSentence`(화면 메모리)에만 두고 SharedPreferences·파일·`onSaveInstanceState`에 쓰지 않습니다.
  - **복구 상태(후속)**: 홈 STATUS 카드 아래에 **적용 전 백업**·**적용 후 복구 확인**·**재부팅 후 재적용(부팅 훅)** 읽기 전용 행 3개를 추가했습니다. 같은 `Status` 스냅샷에서 파생되고, 실제 활성 마운트 수와 마지막 `font.sh` 기록(`active N` / `off` / `error:` )을 대조하며, `@@hook`(`/data/adb/post-fs-data.d/padfont.sh`) 유무를 새로 검사합니다. 루팅이 없으면 “확인 불가”로 둡니다.
- **심층 감사 수정**:
  - **롤백 중 부팅 훅 소실** (`FontRepository.failAndRollback`): 저장 설정이 있을 때 롤백 시작의 `font.sh restore`가 `FONT_KEEP_HOOK` 없이 훅을 먼저 지워, 되돌림 적용까지 실패하면 저장 폰트가 언마운트된 채 훅도 사라졌습니다. 이제 `FONT_KEEP_HOOK=1`로 롤백합니다(샌드박스 회귀 테스트).
  - **`AppUpdater` 엄격 파서**: 문자열 안 이스케이프 안 된 제어 문자, 선행 0·`1.`·`1e`·`+1`·범위 초과 숫자, 잘못된 필드 타입을 거부합니다. 숫자 버전 형식이 아닌 태그를 API 경로와 403 폴백 모두에서 거부하고, `parseSha256File`은 홀로 있는 64자 hex 토큰만 받습니다(65자 이상 실행의 앞 64자를 받던 문제). 업데이트 자산 이름은 `safeApkName`(`PadFont-*.apk`, 영숫자·`.`·`_`·`-`, `..` 금지)만 받아 API 자산 이름이 `cache/updates` 밖 경로가 되는 것을 막습니다.
  - **영문만 범위 경고**: `scope == latin`이고 고른 폰트에 한글 글리프가 있으면, ColorOS 17이 `sans-serif` 계열을 먼저 읽어 한글도 바뀔 수 있음을 경고합니다(자체 발굴: `LiquidFont` README 근거).
  - **접이식(아코디언) 설정**: 테마·유리(도크/카드)·언어·아이콘·업데이트 6개 설정 카드를 `Views.disclosure`(기본 접힘, `open.settings.<key>` 저장)로 바꿔 360dp에서도 설정이 한 화면에 들어옵니다.
  - **순수 `#FFFFFF`/`#000000` 단색 배경**: `op_background`·`AmbientBackground`를 라이트 `#FFFFFFFF` / 다크 `#FF000000`으로 맞췄습니다(그라데이션·오브 없음).
  - 감사 결과 변경 없음: 그 밖의 백업/복원 경계, 임시 루팅/비루팅 분기, 360dp 줄바꿈 규칙, 6개 언어 누락 0건(새 키 48개×6개 언어), 진단 로그 비밀값 마스킹은 해당 기능·비밀 값 경로가 없음.
- 버전: `v1.2.5` (`versionName="1.2.5"`, `versionCode="39"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.2.5` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 499 · Lang 3,203 · Guide 718 · AppUpdater+manifest 221 · UI model 1,489 · SliderTouchTest 49 · CompareSample 368 · font.sh 23 · CI 도우미 464 — 합계 7,034체크.
- 릴리스 노트: [docs/releases/v1.2.5.md](docs/releases/v1.2.5.md)

## v1.2.4 (2026-12-26) — 자동 테마 전환 중 폰트 작업 끊김 수정 (정식)

- **자동 테마의 시스템 라이트/다크 전환이 작업 중 `recreate()`를 불러 폰트 작업을 끊던 문제** (`MainActivity.onConfigurationChanged`, `pendingThemeRecreate`):
  - '자동' 테마에서 기기 라이트/다크가 바뀌면 `onConfigurationChanged`가 무조건 `recreate()`를 불렀습니다. 폰트 적용·순정 복구·재적용·소프트 리부팅(`busy`) 중이거나 준비 항목 재확인(`checkingItem`) 중이면 작업을 소유한 화면이 파괴되어, ① 새 화면이 `busy=false`·버튼 활성 상태로 시작해 두 번째 적용이 같은 `stage/`·`mounts.list.new`에 겹칠 수 있고 ② 끝난 작업의 알림·소프트 리부팅 안내 대화상자가 파괴된 화면으로 가 버려졌습니다.
  - 이제 작업 중 전환이 오면 `pendingThemeRecreate = true`만 기록하고, 작업이 끝난 뒤 첫 `render()`(또는 적용·복구·재적용 완료 처리)가 `applyDeferredThemeRecreate()`로 한 번만 재생성합니다. 재생성이 걸린 완료 처리에서는 곧 파괴될 화면에 소프트 리부팅 대화상자를 띄우지 않고, 재생성된 화면이 저장된 알림(`notice`)과 상단 소프트 리부팅 버튼을 보여줍니다. 전환이 원래대로 돌아오면 대기 플래그를 지웁니다. 유휴 상태 전환과 업데이트 확인·다운로드 중 재생성(이어받기)은 그대로입니다.
- 버전: `v1.2.4` (`versionName="1.2.4"`, `versionCode="38"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.2.4` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 460 · Lang 2,867 · Guide 718 · AppUpdater+manifest 209 · UI model 1,451 → **1,468**(+17) · SliderTouchTest 49 · font.sh 23 · CI 도우미 464 — 합계 **6,258체크**.
- 릴리스 노트: [docs/releases/v1.2.4.md](docs/releases/v1.2.4.md)

## v1.2.3 (2026-12-26) — 슬라이더 스크롤·오터치 수정 (정식)

- **슬라이더를 스칠 때 값이 바뀌고 그 위에서 세로 스크롤이 막히던 문제** (`GlassSeekBar`, 신규 `GlassSliderGesture`):
  - v1.2/v1.2.1의 `GlassSeekBar.onTouchEvent()`는 `ACTION_DOWN`에서 곧바로 `requestDisallowInterceptTouchEvent(true)`를 부르고 손가락 x 위치로 값을 점프시켰습니다. 두 슬라이더는 설정 탭 `ScrollView` 안의 전체 폭(48 dp 높이) 행이라 ① 슬라이더 위에서 시작한 세로 스와이프가 페이지를 스크롤하지 못했고 ② 살짝 스쳐도 투명도가 바뀌어 바로 저장됐습니다.
  - 플랫폼 `AbsSeekBar`(PadCTS가 쓰는 SeekBar)와 같은 순수 Java 상태 기계 `GlassSliderGesture`를 추가했습니다. `ACTION_DOWN`은 누른 점만 기억(값 변경·드래그 요청 없음), 가로 이동이 터치 슬롭(`ViewConfiguration.getScaledTouchSlop()`)을 넘으면 그때 `requestDisallowInterceptTouchEvent(true)` + `onStartTrackingTouch` + 첫 값 반영, 세로 우세 이동은 `YIELD`로 부모 스크롤에 양보, 드래그 없이 손을 떼면 `TAP` 지점으로 이동(탭-시크), `ACTION_CANCEL`이면 드래그 종료.
  - 접근성 스크롤/단계 이동, `XX%` 표시, `dock_glass_pct`/`card_glass_pct` 저장, 도크 블러 연동은 그대로입니다.
- 버전: `v1.2.3` (`versionName="1.2.3"`, `versionCode="37"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.2.3` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 460 · Lang 2,867 · Guide 718 · AppUpdater+manifest 209 · UI model 1,451 · SliderTouchTest 49 · font.sh 23 · CI 도우미 464 — 합계 **6,241체크**.
- 릴리스 노트: [docs/releases/v1.2.3.md](docs/releases/v1.2.3.md)

## v1.2.2 (2026-12-25) — 화이트·다크 순정 미니멀 배경 원복 (정식)

- **배경을 순정 미니멀 화이트/다크 단색으로 원복** (`AmbientBackground`, `res/values/colors.xml`, `res/values-night/colors.xml`):
  - v1.2.1의 화려한 앰비언트 배경(세로 그라데이션 + 광원 오브 4개: 라이트 하늘·라벤더·살구·민트 / 다크 딥 블루·바이올렛·틸)을 전부 제거하고 **단색 뉴트럴 배경만** 그리게 정리했습니다(`onDraw()` 할당 0).
  - 라이트 모드 `#F5F6F8` 오프화이트 단색, 다크 모드 `#0E1014` 깊은 뉴트럴 다크 단색 — 색깔 오브·그라데이션 없음.
  - `op_background`를 라이트 `#FFFFFF` → `#F5F6F8`, 다크 `#000000` → `#0E1014`로 맞춰 창·상태 표시줄·내비게이션 바·페이지 배경이 이음매 없이 같은 색으로 이어집니다.
- **v1.2.1의 개선은 전부 유지**: 하단 바 100% 투명 유리 + 도크 블러 자동 소멸, 카드/도크 2개 분리 슬라이더(`dock_glass_pct` / `card_glass_pct`, 기본 35% / 20%), 업데이트 팝업·다이얼로그 불투명 고정(`DIALOG_FIXED_PERCENT = 0`), 커스텀 `GlassSeekBar`(원형 손잡이·좌우 20dp 여백·상단 우측 `XX%`), 라이트 모드 대비 보강(`op_text_muted` `#566270`, `op_track`).
- **테스트**: UI 모델/WCAG 대비 검사를 새 단색 화이트/다크 배경 기준으로 갱신 — `AmbientBackground`가 그라데이션·오브 없는 단색 뉴트럴 배경임, `op_background`가 `#F5F6F8`/`#0E1014` 무채색임, 새 배경 위 본문·보조 텍스트 대비 4.5:1(본문 7:1) 이상.
- 버전: `v1.2.2` (`versionName="1.2.2"`, `versionCode="36"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.2.2` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 460 · Lang 2,867 · Guide 718 · AppUpdater+manifest 209 · UI model 1,450 · font.sh 23 · CI 도우미 464 — 합계 **6,191체크**.
- 릴리스 노트: [docs/releases/v1.2.2.md](docs/releases/v1.2.2.md)

## v1.2.1 (2026-12-25) — 100% 진짜 맑은 유리 · 하단 바/카드 투명도 슬라이더 분리 · 라이트 모드 대비 긴급 수정 (정식)

- **하단 바/카드 투명도 슬라이더 완전 분리** (`GlassLevel`, `MainActivity`, `LiquidGlassDrawable`):
  - v1.2의 단일 슬라이더가 하단 캡슐 도크와 카드를 함께 움직여, 하단 바를 조절하면 카드까지 날아가던 문제를 고쳤습니다. 이제 설정에 **하단 바 투명도**(`dock_glass_pct`, 캡슐 바 + 선택 인디케이터 + 도크 블러만)와 **카드 투명도**(`card_glass_pct`, 카드 표면만) 두 카드가 있고, **업데이트 팝업·다이얼로그는 두 슬라이더에서 완전히 제외**해 항상 또렷한 불투명 유리 배경(고정 `DIALOG_FIXED_PERCENT = 0`)으로 표시합니다.
  - 기본값: 하단 바 **35%**, 카드 **20%**(가독성 좋고 또렷한 값). 드래그 중에는 해당 범위의 유리 표면만 즉시 바뀝니다(`applyDockPercentLive` / `applyCardPercentLive`).
  - **안전 마이그레이션**: v1.2 `glass` 값과 v1.1 프리셋(`clear`/`medium`/`dense`)은 하단 바 값으로만 옮기고 카드는 기본 20%로 시작합니다(`GlassLevel.migrate`, 앱 시작 1회, 기존 v1.2.1 값은 덮어쓰지 않음).
- **100% = 진짜 맑게 투명한 유리** (`LiquidGlassDrawable`, `GlassDock`, `GlassLevel`):
  - v1.2 `alphaFor()`의 종류별 덧셈 오프셋(100%에서도 카드 28 · 인디케이터 36 · 팝업 40 잔여 회색 틴트)을 없애고 `255 × (1−p/100)^gamma` 곡선으로 모든 종류가 **0% → 255(불투명), 100% → 0(완전 투명)** 이 되게 했습니다(alpha < 10은 0으로 내림). 100%에서는 fill을 그리지 않고 sheen·bounce·RuntimeShader gloss도 투명도에 비례해 사라집니다.
  - 외곽 그림자는 **`Canvas.clipOutPath(outerPath)`로 유리 바깥에만** 그려 유리 내부를 회색으로 물들이지 않습니다(경로는 `onBoundsChange`에서 미리 할당, `draw()` 할당 0).
  - 100%에서는 얇은 스페큘러 테두리(0.75dp + 라이트 테마용 아래 가장자리 명암)와 은은한 바깥 그림자만 남습니다.
  - 도크 뒤 블러(`GlassDock.Backdrop`)는 하단 바 투명도를 따라 줄어들고 **100%에서는 블러/백킹 레이어를 아예 그리지 않습니다**. 업데이트 팝업·설치 차단 다이얼로그는 두 슬라이더에서 제외한 고정 불투명 유리(`GlassLevel.DIALOG_FIXED_PERCENT = 0`)로 그려, 투명도 조절 중에도 팝업이 투명해지지 않고 항상 또렷하게 읽힙니다.
- **앰비언트 배경** (`AmbientBackground`): 라이트/다크 단색 평면 대신 은은한 세로 그라데이션 + 광원 오브 4개(라이트 하늘·라벤더·살구·민트 / 다크 딥 블루·바이올렛·틸)를 깔고 페이지 `ScrollView`를 투명으로 바꿔 100% 투명 유리 뒤로 배경·카드가 맑게 비치게 했습니다(`onDraw()` 할당 0).
- **커스텀 슬라이더** (`GlassSeekBar`): 둥근 트랙 + 원형 손잡이(링·가운데 점·소프트 그림자)를 직접 그립니다. 좌우 20dp 여백으로 0%/100% 끝·360dp 좁은 창·가로 모드에서도 잘리지 않습니다(높이 48dp, 드래그 중 부모 스크롤 가로채기 방지, 접근성 `SeekBar` 지원). 각 카드 상단 왼쪽 범위 라벨 + **오른쪽 `XX%`**(20sp, 최소 64dp)와 트랙 아래 `0% · 불투명` / `100% · 완전 투명` 라벨을 배치했습니다.
- **라이트 모드 대비·가시성 전수 점검**: 라이트 `op_text_muted`를 `#66727F` → `#566270`으로 강화하고, 라이트에서 흰 카드 위 흰색이라 안 보이던 슬라이더 트랙(`op_surface_high`)을 `op_track`(라이트 `#B3BFCD` / 다크 `#3C4450`)으로 교체했습니다. 6개 언어에 새 라벨·설명·접근성 문자열을 추가했고, 텍스트/버튼/아이콘 틴트가 모두 테마 색상 리소스를 쓰는지 확인했으며 WCAG 대비 검사를 테스트에 넣었습니다.
- 버전: `v1.2.1` (`versionName="1.2.1"`, `versionCode="35"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.2.1` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 460 · Lang 2,867 · Guide 718 · AppUpdater+manifest 209 · UI model 1,445 · font.sh 23 · CI 도우미 463 — 합계 **6,185체크**.
- 릴리스 노트: [docs/releases/v1.2.1.md](docs/releases/v1.2.1.md)

## v1.2 (2026-12-25) — 실행 시 업데이트 팝업 ON/OFF · Liquid Glass 0~100% 투명도 슬라이더 · 고급 유리 질감 (정식)

- **앱 실행 시 업데이트 팝업 + ON/OFF 토글** (`MainActivity`, `AppUpdater.shouldCheckOnLaunch` / `shouldShowUpdateDialog` / `silentCheckFailure`):
  - 설정 → 앱 업데이트 카드에 **"실행 시 업데이트 알림 팝업"** 스위치를 추가했습니다(기본 ON). ON이면 앱을 열 때(`onCreate` → `maybeAutoCheckUpdate`)마다 조용히 최신 릴리스를 확인하고, 새 버전이 있으면 하루 1회 간격을 기다리지 않고 바로 Liquid Glass 팝업으로 안내합니다. OFF면 자동 팝업 없이 기존 일일 자동 확인 설정(`update_auto`)에 따라 하루 1회만 조용히 확인하고, 수동 [지금 업데이트 확인] 버튼은 항상 동작합니다.
  - 403 rate-limit·오프라인 등 **자동 확인 실패는 조용히 무시**합니다(오류 문구·마지막 확인 시각을 덮어쓰지 않고 다음 실행에서 재시도). 수동 확인·확인 후 설치는 기존처럼 오류를 표시합니다.
  - 같은 버전 "나중에" 스누즈(`promptedVersion`)와 새 버전 재안내, 화면 재생성 시 무한 팝업 방지(저장된 `promptedVersion` 가드 + 자동 확인은 busy 상태·이어받기 대상에서 제외)는 그대로 유지했습니다. 9차의 `checkShowsBusy(manual, installAfter)`와 `UPDATE_CHECK`/`UPDATE_DOWNLOAD` `SingleFlight` 회귀 없음.
- **Liquid Glass 투명도 0~100% 슬라이더** (`GlassLevel`, `MainActivity`, `LiquidGlassDrawable`):
  - 3단계 프리셋 버튼을 **0~100% SeekBar 슬라이더**로 교체했습니다. 현재 `%` 숫자를 실시간 표시하고, 드래그하는 동안 화면에 보이는 모든 유리 표면(하단 캡슐 바·선택 인디케이터·카드)이 즉시 바뀌며 값이 저장됩니다.
  - 값 의미: **0% = 가장 진하고 불투명(틴트 alpha 255), 100% = 완전히 투명(alpha 0)**, 기본값 23%(기존 "보통" alpha 196과 동일). 기존 저장값은 화면이 그대로 유지되도록 매핑했습니다: `clear`(150) → 41%, `medium`(196) → 23%, `dense`(232) → 9% — 되돌리면 정확히 150/196/232가 됩니다.
  - 슬라이더는 `working()`(폰트 작업·항목 확인·업데이트 다운로드) 중 잠깁니다.
- **고급 Liquid Glass 질감·UI/UX 개편** (`LiquidGlassDrawable`, `Views`, `MainActivity`):
  - 다층 스페큘러: 상단 sheen 하이라이트 + 하단 bounce 하이라이트, 4스톱 유리 틴트, API 33+ RuntimeShader 광택(상단 sheen + 하단 bounce)과 안전 폴백.
  - 1dp 이하(0.75dp, 최소 1px) 그라데이션 **내측 테두리(inner rim)**를 유리 가장자리 안쪽에 그려 더 또렷하고 정교하게 만들었습니다.
  - 5겹 소프트 외곽 그림자 + 유리 가장자리에 붙는 contact shadow로 깊이감을 살렸습니다.
  - 카드·타이포 위계·버튼 간격/패딩을 정돈하고(카드 상하 여백, 제목/본문 행간, 버튼 50dp 높이·5dp 간격, callout/divider/disclosure 여백), 하단 플로팅 도크를 74dp·아래 여백 16dp로, 페이지 하단 여백을 140dp로 늘려 도크와 맨 아래 푸터가 닿지 않게 했습니다. 좁은 창(360~480dp) 폭 예산과 6개 언어 레이아웃 규칙은 그대로 유지합니다.
- 버전: `v1.2` (`versionName="1.2"`, `versionCode="34"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.2` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 460 · Lang 2,783 · Guide 718 · AppUpdater+manifest 209 · UI model 587 · font.sh 23 · CI 도우미 454 — 합계 **5,234체크**.
- 릴리스 노트: [docs/releases/v1.2.md](docs/releases/v1.2.md)

## v1.1.9 (2026-12-25) — 조용한 일일 자동 확인이 재생성 화면에서 busy 상태를 띄우던 문제 (정식)

- **조용한 일일 자동 확인이 재생성 화면에서 busy 상태·비활성 버튼을 보여주던 문제** (`MainActivity.startCheck`, `AppUpdater.checkShowsBusy`): v1.1.8의 `startCheck()`는 `manual`/`installAfter`를 보기 전에 `updateChecking=true`·`updateMessage=""`·설정 카드 `render()`를 먼저 실행했습니다. 그래서 24시간이 지나 실행된 일일 자동 확인(`manual=false`, `installAfter=false`)이 진행 중일 때 테마·언어 전환 등으로 화면이 재생성되면, 새 설정 화면의 `maybeAutoCheckUpdate()` → `startCheck(false, false)`가 그 확인을 조용히 이어받으면서 "업데이트를 확인하는 중…"과 비활성화된 [지금 업데이트 확인]·[업데이트 설치] 버튼(`running = updateChecking || updateDownloading`)을 보여줬습니다. v1.1.8 릴리스 노트의 "조용한 일일 자동 확인은 busy 행을 띄우지 않는다"와 어긋나는 동작이었습니다. 이제 busy 상태는 `AppUpdater.checkShowsBusy(manual, installAfter)`가 참일 때(수동 확인·확인 후 설치)에만 설정되고, 조용한 자동 확인은 프로세스 공용 `UPDATE_CHECK` 단일 슬롯만 공유하며 UI 상태를 건드리지 않습니다(PadCTS `checkQuiet` 동등). 24시간 간격(`maybeAutoCheckUpdate`)·`lastUpdateCheckMs` 기록 시점(살아 있는 화면이 결과를 받은 뒤에만 기록, `isDestroyed() || isFinishing()` 가드 뒤)은 그대로라 재생성 화면이 이어받지 못한 경우에도 다음 실행에서 24시간 확인이 정상적으로 다시 돕니다.
- 버전: `v1.1.9` (`versionName="1.1.9"`, `versionCode="33"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.1.9` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 460 · Lang 2,748 · Guide 718 · AppUpdater+manifest **200**(+4) · UI model **421**(+7) · font.sh 23 · CI 도우미 440 — 합계 **5,010체크**.
- 릴리스 노트: [docs/releases/v1.1.9.md](docs/releases/v1.1.9.md)

## v1.1.8 (2026-12-25) — 업데이트 확인 중 화면 재생성 이어받기 (`UPDATE_CHECK` `SingleFlight`) (정식)

- **업데이트 확인 중 화면이 재생성되면 busy 행·대화상자·결과를 잃던 문제** (`UPDATE_CHECK`, `MainActivity`): 수동 [업데이트 확인]·[업데이트 설치]의 확인(`checkForUpdate`/`checkThenInstall`)은 화면 인스턴스의 `updateWorker`에서 돌고 `postUi()`로 결과를 보냈습니다. 확인 중 테마·언어 전환 등으로 `recreate()`되면 `onDestroy()`가 `updateWorker`를 `shutdownNow()`하고 결과는 파괴된 화면의 `postUi()`에서 버려져, 새 화면은 `updateChecking=false`로 시작해 busy 행·가드·업데이트 대화상자·"최신" 안내/오류가 모두 사라졌습니다(v1.1.7에서 다운로드만 고친 것과의 동등성 누락). 이제 확인도 프로세스 공용 `UPDATE_CHECK`(`SingleFlight<CheckDelivery>`)와 `UPDATE_CHECK_WORKER`, `UPDATE_CHECK_MAIN` 핸들러에서 실행됩니다: 백그라운드 작업이 `checkLatest`를 끝내면 `complete()`로 슬롯을 열어 둔 채 메인 스레드에서 `take()`로 현재 콜백에 결과를 전달하고, 그 전에 재생성된 화면은 `onCreate`의 `adoptUpdateCheck()`로 busy 상태(`updateChecking=true`)를 복원하고 콜백을 넘겨받습니다. `checkManual`/`checkInstallAfter`를 슬롯과 함께 기억해 재생성 화면도 수동 확인(대화상자)과 확인 후 설치(`startUpdate` 연결)를 그대로 계속합니다. 조용한 일일 자동 확인(`manual=false`, `installAfter=false`)은 busy 행이 없는 기존 동작을 지키기 위해 이어받지 않습니다(PadCTS `checkQuiet` 동등). 확인 작업은 `catch (Throwable)`로 실패 `Result`를 만들어 `updateChecking`이 고착되지 않습니다.
- `checkForUpdate()`/`checkThenInstall()`은 `startCheck(manual, installAfter)`로 합쳤고, 결과 처리·`pendingRelease`/`lastUpdateTag` 저장·`showUpdateDialog`·`startUpdate` 연결은 `checkDelivery()`가 이관했습니다. 인스턴스 `updateWorker` 필드는 제거하고 `onDestroy()`는 `worker.shutdown()`만 합니다. `onInstallUpdateClick()`·`pendingRelease` 보관·24시간 자동 확인 간격은 그대로입니다.
- **감사 결과 변경 없음**: `AppUpdater.checkLatest`는 이미 모든 예외를 `Result.failure`로 바꿉니다(이중 안전장치만 추가). `checkThenInstall`은 확인 중복 시 `startUpdate`의 `updateChecking || updateDownloading` 가드로 한 번만 진행됩니다. 업스트림 `wolfdate25/ember` `55d6e7e`(1.4.5)의 릴리스 노트 파싱 StackOverflowError 수정은 정규식 재귀 제거로, PadFont `parseJson`(반복 스캐너)·`summarizeNotes`(문자열 split)는 해당 없음. `872446136-source/LiquidFont` `7911c31` 변동 없음.
- 버전: `v1.1.8` (`versionName="1.1.8"`, `versionCode="32"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.1.8` · 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 460 · Lang 2,748 · Guide 718 · AppUpdater+manifest 196 · UI model **414**(+15) · font.sh 23 · CI 도우미 440 — 합계 **4,999체크**.
- 릴리스 노트: [docs/releases/v1.1.8.md](docs/releases/v1.1.8.md)

## v1.1.7 (2026-12-25) — 업데이트 다운로드 중 화면 재생성 이어받기 · 좁은 창 3열 유리 버튼/다이얼로그 정리 (정식)

- **업데이트 다운로드 중 화면이 재생성되면 완료 APK를 잃던 문제** (`SingleFlight`, `MainActivity`): 앱 내 업데이트 다운로드는 화면 인스턴스의 `updateWorker`에서 돌았고 `onDestroy()`가 `shutdownNow()`로 끊었으며 결과는 `postUi()`로 죽은 화면에만 전달했습니다. 자동 테마에서 시스템 다크 모드가 바뀌거나(`onConfigurationChanged → recreate()`), 시스템이 화면을 재생성하면 검증까지 끝난 APK가 `cache/updates`에 남은 채 설치 화면이 뜨지 않고 "다운로드 중…" 표시만 사라졌습니다(PadCTS `UpdateCenter.adoptDownload`와의 동등성 누락). 이제 다운로드·검증은 프로세스 공용 `UPDATE_DOWNLOAD_WORKER`와 `SingleFlight<UpdateDelivery>`에서 실행되고, `onCreate()`의 `adoptUpdateDownload()`가 진행 중인 작업의 완료 콜백을 이어받습니다. `SingleFlight`는 백그라운드 작업이 끝난 뒤 메인 스레드 전달 직전(`DELIVERING`)까지 슬롯을 열어 두어, 그 창에서 재생성된 화면도 결과(완료 APK → `beginInstall`, 검증 실패 토스트, 실패 문구)를 받습니다. `onDestroy()`는 검증 확인용 `updateWorker`만 정리하고 공용 다운로드 작업은 살려 둡니다.
- **좁은 창(360~480 dp)에서 3열 Liquid Glass 투명도 버튼이 두 줄로 접히던 문제** (`Views.actions`, `NarrowLayout.buttonTextBudgetDp`): 3열 가로 버튼은 360 dp에서 버튼마다 글자 폭이 ~53 dp(480 dp에서 ~93 dp)뿐인데, 선택 표시가 붙은 러시아어 "✓ Прозрачный"은 ~108 dp가 필요해 두 줄로 접혔습니다(중국어·태국어 "กลาง" 60 dp도 360 dp에서 넘침). `NarrowLayout.buttonTextBudgetDp()`·`buttonRowFits()`로 예산을 계산했고 523 dp부터 3열이 들어맞으며, 투명도 행은 `Views.actions()`로 바꿔 600 dp 미만에서 세 버튼이 전체 폭으로 세로 배치됩니다. 설치 차단 다이얼로그의 두 버튼 행도 러시아어 "Открыть страницу релиза"(~206 dp)가 520 dp 다이얼로그의 반폭 셀(~194 dp)에 들어가지 않아 `Views.buttonColumn()`으로 항상 세로 배치합니다.
- **경계 검증 결과 유지**: `NarrowLayout` 경계 — 아이콘 3⇄5열 560 dp(560 dp 5열 셀 98.4 dp ≥ 태국어 "ไทเทเนียม" 96 dp), 준비 상태 pill 600 dp, 버튼 가로/세로 600 dp. 하단 탭 3열 라벨은 360 dp 셀 106 dp 안에 들어가며(가장 긴 러시아어 "Руководство" 75 dp) 기존 단일 줄 표시를 유지합니다. 언어 2열 선택(360 dp 예산 102 dp ≥ "✓ Русский" 80 dp), 테마 자동 전체 폭 버튼(248 dp ≥ "✓ Авто (система)" 126 dp), 업데이트 팝업 버튼도 예산 안에 들어가 변경 없음.
- **감사 결과 변경 없음**: `InstallCheck`(서명 lineage 부분집합 판정·다운그레이드·다른 패키지), `AppUpdater`(`.sha256`/API digest 교차 검증·원자적 저장·`pruneUpdateDownloads`·`sanitizeProjection`), `FontRepository`/`RootRunner`(동시 drain·타임아웃)에 새 결함 없음. 업스트림 `872446136-source/LiquidFont` `7911c31`·`wolfdate25/ember` `55d6e7e` 변동 없음.
- 버전: `v1.1.7` (`versionName="1.1.7"`, `versionCode="31"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.1.7` · 권한 2개 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 460 · Lang 2,748(+6) · Guide 718 · AppUpdater+manifest 196 · UI model 399(+22) · font.sh 23 · CI 도우미 440 — 합계 **4,984체크**.
- 릴리스 노트: [docs/releases/v1.1.7.md](docs/releases/v1.1.7.md)

## v1.1.6 (2026-12-25) — 좁은 창(360~480dp) 6개 언어 레이아웃 · 설치 화면 직접 실행 · 설치 인텐트 흐름 정합 (정식)

- **좁은 창(멀티윈도우/분할화면 360~480 dp)에서 6개 언어 라벨이 잘리던 문제** (`NarrowLayout`, `Views`, `MainActivity`):
  - 아이콘 5열은 360 dp에서 셀 ~58 dp로, 가장 넓은 12 sp 아이콘 라벨(태국어 "ไทเทเนียม" ≈ 96 dp, 일본어 "バーガンディ" ≈ 72 dp)보다 좁아 단일 줄 라벨이 잘렸습니다. `NarrowLayout.iconColumns()`가 560 dp 미만에서 3열(3+2, 빈 스페이서로 같은 셀 폭 유지)을 쓰고, 라벨에는 `ellipsize=END` 안전장치를 더했습니다.
  - 준비 상태 행은 오른쪽 pill(러시아어 "Нужно применить снова" ≈ 186 dp)이 360 dp에서 라벨 폭을 33 dp로 압박했습니다. 600 dp 미만에서는 pill을 라벨 아래로 내리고 라벨을 최대 2줄로 감쌉니다.
  - 글꼴 정보 칩 줄(형식·축·크기, 한글·라틴)은 러시아어/태국어에서 360~411 dp 카드보다 넓어 오른쪽 칩이 잘렸습니다. `Views.chipFlow()`(줄바꿈 `FlowLayout`)로 바꿔 폭이 모자라면 다음 줄로 흐르게 했습니다.
  - 가이드 준비물 링크 버튼은 좁은 창에서 `Views.actions()`로 세로 배치되어 긴 6개 언어 라벨이 전체 카드 폭을 씁니다.
- **설치 화면을 `resolveActivity()`로 막던 게이트 제거** (`MainActivity.launchInstaller`): Android 11+(targetSdk 35)에서 `Intent.resolveActivity()`는 패키지 가시성 필터를 받아, 시스템 설치 프로그램이 보이지 않으면 `startActivity()`가 실제로 열 수 있어도 `null`을 돌려줄 수 있습니다(Android 공식 문서 권장: 인텐트를 직접 실행하고 `ActivityNotFoundException` 처리). `launchInstaller()`는 파일 존재를 다시 확인한 뒤 `ACTION_VIEW`를 바로 실행하고 `ActivityNotFoundException`은 `update_no_installer`, 그 밖의 RuntimeException은 `update_install_open_failed`로 안내합니다.
- **감사 결과 정합 확인**: `UpdateFileProvider.getType()`은 검증된 파일이 있을 때만 APK MIME을 돌려주고(파일이 없으면 null), `launchInstaller()`가 시작 전에 파일을 재확인하므로 흐름이 일관됩니다. `RootRunner`는 stdout/stderr를 별도 스레드로 동시에 drain하고(파이프 교착 없음) 모든 su 명령에 8~90초 타임아웃·강제 종료·2초 대기를 둡니다. `FontRepository`의 prep 90초·apply/commit 60초·청크 쓰기 30초도 충분하며 새 결함 없음. 업스트림 `872446136-source/LiquidFont`(`7911c31`)·`wolfdate25/ember`(`55d6e7e` 1.4.5, 영구 루팅 전용이라 해당 없음) 변동 없음.
- 버전: `v1.1.6` (`versionName="1.1.6"`, `versionCode="30"`) · 서명: 원래 키 `408e290b…fd239d` v3-only · UA `PadFont/1.1.6`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — FontInspector+FontRepository 460 · Lang 2,742(+13) · Guide 718 · AppUpdater+manifest 196 · UI model 377(+5) · font.sh 23 · CI 도우미 440 — 합계 **4,956체크**.
- 릴리스 노트: [docs/releases/v1.1.6.md](docs/releases/v1.1.6.md)

## v1.1.5 (2026-12-25) — 옛 업데이트 APK 정리 · `.part` 안전 정리 · UpdateFileProvider query (정식)

- **`cache/updates` 옛 버전 APK 누적 정리** (`AppUpdater.pruneUpdateDownloads`): 새 APK가 SHA-256 검증을 통과한 직후(다음 `beginInstall` 전)와 업데이트 설치가 확인된 `reconcileUpdateState()`에서 옛 `PadFont-*.apk`와 `*.part`를 지웁니다(설치 중인 검증 APK는 유지, 관련 없는 파일은 보존). PadCTS v1.1.4 `storeVerifiedApk`와 같은 정리 규칙이며, 이전에는 업데이트마다 약 0.5 MB가 계속 쌓였습니다.
- **`AppUpdater.downloadToFile()` 부분 파일·원자적 교체**: `.part` 삭제를 `catch (Throwable)`로 넓혀 IOException이 아닌 RuntimeException/Error(예: OOM)에서도 부분 파일이 남지 않게 했고, 기존 목적지가 있으면 먼저 지우지 않고 `rename`으로 바로 덮어씁니다(rename이 거부될 때만 지우고 재시도). 실패해도 이전에 검증한 APK가 그대로 남습니다. 테스트 이음새 `downloadToFile(HttpURLConnection, File)` 추가.
- **`UpdateFileProvider.query()` 구현**: null 커서 대신 `OpenableColumns.DISPLAY_NAME`·`SIZE`를 담은 `MatrixCursor`를 돌려주고, `resolveApk()`(한 경로 세그먼트·`safeApkName`·canonical 부모 확인·`isFile`)를 `query`·`getType`·`openFile`이 공유합니다. `AppUpdater.sanitizeProjection()`이 null·빈 열 이름을 걸러내고(AndroidX FileProvider처럼 null 이름 열을 만들지 않음) `_data` 등 알 수 없는 열은 null 값으로 둡니다. `getType`은 검증된 APK일 때만 MIME을 반환합니다.
- **6개 언어 조합 자동 검증** (`LangTest`): 모든 placeholder 문자열을 6개 언어에서 실제 형식화해 `%1$s` 등이 남지 않는지(인자 타입별 더미 값), 모든 `Lang.f/format` 호출부의 인자 수가 6개 언어 패턴과 맞는지(소스 스캔, 누락 시 `Lang.format`이 원문 패턴을 그대로 노출하던 회귀 방지), ThemeMode·IconChoice·GlassLevel·Tabs 라벨이 6개 언어에서 해석되고 아이콘(5열 12sp)·탭(3열 11sp) 단일 줄 라벨이 600dp 폭에서 잘리지 않는지 자동 검사.
- **버전**: `versionName="1.1.5"` · `versionCode="29"` · `User-Agent` `PadFont/1.1.5` · 패키지 `dev.warage.padfont` · minSdk 28 · targetSdk 35 · 권한 `INTERNET` + `REQUEST_INSTALL_PACKAGES` 정확히 2개 유지 · 원래 서명키 `408e290b…fd239d` v3-only.
- **테스트**: FontInspector+FontRepository 460 · Lang 2,729(+5) · Guide 718 · AppUpdater+manifest 196(+20) · UI model 372 · font.sh 23 · CI 도우미 440 — 합계 **4,938체크** 통과.
- 릴리스 노트: [docs/releases/v1.1.5.md](docs/releases/v1.1.5.md)

## v1.1.4 (2026-12-25) — 적용 준비 단계 부팅 훅 보존 · 다운로드 상태 정리 (정식)

- **prep 단계에서 부팅 훅이 지워지던 문제** (`FontRepository.applyPrepScript`): 저장된 설정(`custom.ttf` + `mounts.list`)이 있는데도 prep의 `font.sh restore`가 `FONT_KEEP_HOOK` 없이 실행되어 `/data/adb/post-fs-data.d/padfont.sh`를 적용 시작 시점에 지웠습니다. prep 이후 마지막 `apply` 전에 프로세스가 죽으면 저장 폰트가 언마운트된 채 훅도 사라져 콜드 리부트 자동 적용이 안 됐습니다(v1.1.2 커밋 구간 수정의 앞 구간). 이제 저장된 설정이 있을 때만 `FONT_KEEP_HOOK=1`로 복구하고, 없을 때는 기존처럼 훅을 지웁니다. 샌드박스에서 prep 직후 “프로세스 사망”을 재현해 훅·저장 파일이 남는 것을 확인.
- **다운로드 중 화면 재생성 상태 꼬임** (`MainActivity`): `update_active` 환경설정으로 다운로드 중 여부를 저장해, 테마·언어·아이콘 전환이나 시스템 다크 모드로 액티비티가 재생성되면 남은 “다운로드 중…”/“검증 중…” 문구를 한 번 지우고, 다운로드 중에는 `working()`이 전환을 막습니다.
- **감사 결과 변경 없음**: KernelSU v3.3.1 `post-fs-data.d`(zygote 이전·블로킹, 실행 권한 755 필요, KSU `su` 도메인 allow-all, `setprop` 금지 — 훅은 `setprop` 미사용) vs `service.d`(late_start service, zygote 이후라 폰트 XML 반영에 부적합), `font.sh`·`FontInspector`·`InstallCheck`·`AppUpdater.downloadToFile`(실패 시 `.part` 삭제·SHA 불일치 시 apk 삭제) 경로.
- **버전**: `versionName="1.1.4"` · `versionCode="28"` · `User-Agent` `PadFont/1.1.4` · 패키지 `dev.warage.padfont` · minSdk 28 · targetSdk 35 · 권한 `INTERNET` + `REQUEST_INSTALL_PACKAGES` 정확히 2개 유지 · 원래 서명키 `408e290b…fd239d` v3-only.
- **테스트**: FontInspector+FontRepository 460(+8) · Lang 2,724 · Guide 718 · AppUpdater+manifest 176 · UI model 372(+5) · font.sh 23 · CI 도우미 440 — 합계 **4,913체크** 통과.
- 릴리스 노트: [docs/releases/v1.1.4.md](docs/releases/v1.1.4.md)

## v1.1.3 (2026-12-25) — 서명 회전(lineage) 부분집합 비교 (정식) — 서명 회전(lineage) 부분집합 비교 (정식)

- **키 회전 APK를 서명키 불일치로 막던 문제** (`InstallCheck.signersCoverInstalled`, `InstallCheck.check`): 설치는 설치된 앱과 APK의 서명 지문 집합이 완전히 같을 때만 통과했습니다. Android APK Signature Scheme v3 키 회전 APK의 서명 이력(`getSigningCertificateHistory()`)은 새 키와 함께 이전에 설치 앱에 서명한 키를 담으므로, 설치 앱의 지문이 APK 이력에 포함(부분집합)되면 Android는 lineage로 업데이트를 허용합니다. 이제 `signersCoverInstalled()`가 부분집합을 호환으로 판정하고, `check()`는 동등(`sameSigners`) 또는 부분집합일 때만 통과시킵니다. 서로 무관한 키(재서명된 v1.0 사례)는 계속 `SIGNER_MISMATCH`입니다. PadCTS v1.1.3의 `AppUpdater.signerSetCoveredBy()`와 동일 규칙입니다.
- **테스트**: `InstallCheck.signersCoverInstalled`(부분집합·대소문자/공백 무시·동일 집합·무관한 키·누락 키·빈 값)와 `check()` 회전/비회전 사례 8체크 추가(AppUpdater 176체크). 전체 4,900체크 통과.
- **감사 결과 변경 없음**: `font.sh` `FONT_KEEP_HOOK=1` 경로·`install_boot_hook`/`remove_boot_hook`·`is_allowed_target`/`is_allowed_source`·`toybox` 호환(`tr`/`cut`/`cmp`/`chcon`/`mount`)·`post-fs-data.d` 훅 `chmod 755`·SELinux `chcon u:object_r:system_file:s0` 흐름, `ThemeMode`·`IconChoice` 양앱 동등성, 업스트림(`wolfdate25/ember` 1.4.3~1.4.5는 영구 루팅용 cold-boot 가드로 해당 없음; `LiquidFont`·`OPD2515_CST` 신규 커밋 없음).
- **버전**: `versionName="1.1.3"` · `versionCode="27"` · `User-Agent` `PadFont/1.1.3` · 패키지 `dev.warage.padfont` · minSdk 28 · targetSdk 35 · 권한 `INTERNET` + `REQUEST_INSTALL_PACKAGES` 정확히 2개 유지 · 원래 서명키 `408e290b…fd239d` v3-only.
- 릴리스 노트: [docs/releases/v1.1.3.md](docs/releases/v1.1.3.md)

## v1.1.2 (2026-12-25) — EBUSY 복구 구간의 부팅 훅 보존 (정식)

- **커밋 구간에서 부팅 훅이 사라지던 문제** (`assets/padfont/font.sh`, `FontRepository.commitUnmountScript`): v0.2.10의 EBUSY 수정은 `font.sh restore` → `mv` → `font.sh apply` 순서로 바꿨는데, 그 `restore`가 `/data/adb/post-fs-data.d/padfont.sh` 부팅 훅까지 지웠습니다. 그래서 `restore` 뒤 `mv`·마지막 `apply` 사이에 앱 프로세스가 죽거나 마지막 `apply`가 실패하면(`repo_final_apply_failed`) 정식 파일은 남아도 부팅 훅이 없어, 콜드 리부트 뒤 저장된 폰트가 자동으로 다시 적용되지 않았습니다. `font.sh restore`가 `FONT_KEEP_HOOK=1`일 때는 훅을 남기게 하고, 커밋용 `commitUnmountScript()`가 `FONT_KEEP_HOOK=1`로 실행합니다. 일반 [순정 복구]의 `restore`는 기존처럼 훅을 지웁니다.
- **테스트**: 샌드박스 실동작 테스트로 마지막 정식 `apply`를 실패시켰을 때 부팅 훅이 남아 있고 `font.sh apply`를 가리키는지, 그리고 일반 `restore`는 여전히 훅을 지우는지 확인(FontInspector 452체크). 전체 4,892체크 통과.
- **버전**: `versionName="1.1.2"` · `versionCode="26"` · `User-Agent` `PadFont/1.1.2` · 패키지 `dev.warage.padfont` · minSdk 28 · targetSdk 35 · 권한 `INTERNET` + `REQUEST_INSTALL_PACKAGES` 정확히 2개 유지 · 원래 서명키 `408e290b…fd239d` v3-only.
- 릴리스 노트: [docs/releases/v1.1.2.md](docs/releases/v1.1.2.md)

## v1.1.1 (2026-12-25) — 인앱 업데이트 수정 · 인앱 아이콘 연동 · 자동 테마 (정식)

- **인앱 업데이트 원인 조사·수정** (`AppUpdater`, `MainActivity`, `InstallCheck`):
  - **‘나중에’ 영구 차단 버그**: 팝업을 한 번 띄우면 버전을 `update_prompted`에 저장해 같은 버전은 다시 팝업을 띄우지 않았는데, 업데이트 카드에는 [업데이트] 버튼이 없어 ‘나중에’를 누르면 같은 버전을 영영 설치할 수 없었습니다. 수동 ‘지금 업데이트 확인’은 항상 팝업을 다시 열고, 새 버전을 알게 되면 업데이트 카드에 **`vX.Y.Z 업데이트 설치`** 기본 버튼을 상시 표시합니다(`onInstallUpdateClick` · `checkThenInstall` · `reconcileUpdateState`).
  - **서명키 불일치 무안내**: 새 서명키(`1fe61230…18ae81`)의 `v1.0`(versionCode 23)이 깔린 기기에서 `v1.1`을 받으면 SHA-256 검증까지 통과하지만 안드로이드 설치 프로그램이 서명 불일치로 거부하고 “앱이 설치되지 않음”만 보여줬습니다. 설치 전에 `getPackageArchiveInfo(..., GET_SIGNING_CERTIFICATES)`로 서명 인증서·패키지명·versionCode를 비교해(`InstallCheck`) 서명 불일치·다운그레이드·패키지 불일치를 감지하고, 순정 복구 → 소프트 리부팅 → 삭제 → 새 APK 설치 안내 다이얼로그와 릴리스 페이지 열기 버튼을 띄웁니다.
  - **GitHub API 403(속도 제한) 폴백**: 비인증 API는 IP당 시간 60회 제한이 있어 공용 IP에서 403이 나면 확인 자체가 실패했습니다. 이제 `https://github.com/WaraGe/PadFont/releases/latest`의 302 `Location`에서 태그를 읽어 `PadFont-<버전>.apk` URL을 구성하는 폴백(`fetchLatestTag` · `tagFromReleaseLocation` · `fallbackRelease`)을 사용하고, 두 오류를 함께 표시합니다.
  - **흐름 보강**: `.sha256` 자산 해시와 API `digest` 상호 대조, `Intent.setClipData`로 URI 읽기 권한 전달, 설치 화면 처리 앱 없음 안내, `알 수 없는 앱 설치` 설정 왕복 시 APK 이름 저장(`update_pending_apk`) 후 이어서 설치, 확인 실패 시에도 알려진 새 버전 상태 유지. `User-Agent` `PadFont/1.1.1`.
- **아이콘 변경 시 인앱 아이콘도 함께 변경**: 상단 헤더 로고가 고정 벡터 대신 선택한 아이콘(`ic_padfont_icon_<id>`, 둥근 8dp)으로 바뀝니다. `IconChoice.inAppDrawableName` · `MainActivity.inAppIconRes` 매핑(알 수 없는 ID → 앰버), `selectIcon()` 후 즉시 `render()`, 재실행·테마/언어 변경 후에도 유지.
- **테마 자동(시스템) 추가**: 자동(시스템) · 다크 · 라이트 3지선다(`ThemeMode`: `auto`/`light`/`dark`, 저장값 없으면 기존처럼 다크). 자동은 `Configuration.uiMode & UI_MODE_NIGHT_MASK`를 따르며 강제 override 없이 시스템 night 리소스를 사용하고, `onConfigurationChanged`에서 밝기 변화를 감지해 `recreate()`로 화면·Liquid Glass·하단 도크·상태바 아이콘 색·다이얼로그 테마를 함께 적용합니다. 6개 언어 라벨·설명(`theme_auto`, `theme_auto_hint`, `theme_summary`, `icon_summary`) 및 새 업데이트 안내 문구 12개 키 추가.
- **버전**: `versionName="1.1.1"` · `versionCode="25"` · 패키지 `dev.warage.padfont` · minSdk 28 · targetSdk 35 · 권한 `INTERNET` + `REQUEST_INSTALL_PACKAGES` 정확히 2개 유지.
- **산출물**: `PadFont-1.1.1.apk` 495,668 bytes · SHA-256 `1f44217317f6f0e285615eb1dffbda7983eb420d68a2872ea9e809cacab3e46b` · v3-only 서명(인증서 SHA-256 `408e290bda558fecf8bf5031134cba5d64ac4d55b7aa29ee6cae21c908fd239d`) · 테스트 4,885체크 전체 통과 · 릴리스 노트 [docs/releases/v1.1.1.md](docs/releases/v1.1.1.md)
- 알려진 미검증: OPD2515 실기기에서 `v1.1` → `v1.1.1` 앱 내 업데이트 실제 설치·서명 불일치 안내 다이얼로그·자동 테마 전환·인앱 로고 변경의 실물 확인(코드 경로와 JVM·정적 테스트만 검증), 에뮬레이터 UI 스모크(`/dev/kvm` 없음)

## v1.1 (2026-12-25) — v1.0 개선사항 포함 + 원래 서명키 복원 (정식)

- **서명키 복원**: 2026-12-25 01:05 KST에 다른 서명키(`1fe61230…18ae81`)로 올라갔던 `v1.0`을 내리고, `v0.1.0` ~ `v1.0.0`과 같은 원래 서명키(`padfont-release.jks`, 인증서 SHA-256 `408e290bda558fecf8bf5031134cba5d64ac4d55b7aa29ee6cae21c908fd239d`)로 다시 서명한 **`v1.1`** 정식 릴리스. APK Signature Scheme v3-only, `zipalign -c 4` 통과.
  - `v1.0.0` · `v0.2.x` 사용자는 `v1.1`로 덮어쓰기 업데이트 가능.
  - 새 서명키로 올라갔던 `v1.0`(2026-12-25 01:05 KST) 설치자는 순정 복구 → 소프트 리부팅 → 기존 앱 삭제 후 `v1.1` 설치(설치 후 KernelSU 권한 재허용).
- **버전**: `versionName="1.1"` (끝 `.0` 생략 규칙) · `versionCode="24"` · 패키지 `dev.warage.padfont` · minSdk 28 · targetSdk 35 · 권한 `INTERNET` + `REQUEST_INSTALL_PACKAGES` 정확히 2개. `AppUpdater` `User-Agent`는 `PadFont/1.1`.
- **v1.0 개선사항 포함**:
  - **다크 모드 상태 카드 하얀색 표시 수정** — `LiquidGlassDrawable` RuntimeShader 반환값을 `half4(1.0, 1.0, 1.0, a)` → `half4(a, a, a, a)`(프리멀티플라이드 알파)로 고치고, 상단 sheen·하단 림·하이라이트 그라데이션을 조정했으며, 다크 팔레트를 중성 검정 계열(`#000000` / `#101010` / `#1C1C1C` / `#303030`)로 정리.
  - **하단 도크 배경 블러 · 스크롤 자동 숨김** — `GlassDock.java`가 도크 뒤 화면 스트립을 `RenderEffect.createBlurEffect`(12dp, API 31+)로 흐려 비추고, 아래 스크롤 14dp 누적 시 170ms 동안 숨김 · 위 스크롤 6dp 누적 시 215ms 동안 표시(맨 위 항상 표시, 터치 탐색 접근성 사용 시 자동 숨김 안 함).
  - **한국어 설명서 정리** — 긴 한국어 안내를 `GUIDE-v1.0.md`로 분리하고 README 첫 화면을 5분 요약·적용·복구·FAQ 중심으로 간결하게 재작성.
- **산출물**: `PadFont-1.1.apk` 487,476 bytes · SHA-256 `0df6fbadb2b204e1e6a0f1795d98e603d919b28c7c11ed22eb83694adf3a57e7` · 테스트 4,529체크 전체 통과 · 릴리스 노트 [docs/releases/v1.1.md](docs/releases/v1.1.md)
- 알려진 미검증: OPD2515 실기기에서 v1.1 설치·덮어쓰기 업데이트·다크 모드 카드·도크 블러/자동 숨김 실물 확인, 앱 내 업데이트 실제 다운로드·설치 흐름

## v1.0.0 (2026-12-24) — 정식 출시

- **Liquid Glass UI**: 하단 플로팅 캡슐 3탭 네비게이션(홈/적용 · 설정 · 가이드), `LiquidGlassDrawable`(반투명 틴트 · sheen 하이라이트 · 1dp 스페큘러 테두리 · 외곽 그림자 · 200ms 슬라이딩 인디케이터 · API 33+ RuntimeShader 광택 + 안전 폴백), Glass 투명도 3단계.
- **앱 내 업데이트**: `AppUpdater`가 GitHub 최신 릴리스(`api.github.com/repos/WaraGe/PadFont/releases/latest`, 8초 타임아웃, `User-Agent: PadFont/1.0.0`)를 확인하고, 새 버전 팝업(Liquid Glass) → `PadFont-*.apk` 다운로드 → **SHA-256 검증** → 필요 시 `알 수 없는 앱 설치` 안내 → `UpdateFileProvider`(순수 Java `ContentProvider`, `cache/updates/*.apk`만 제공)로 설치 화면 실행. 자동 확인은 하루 1회, 설정 탭에서 수동 확인·마지막 확인 상태 표시.
- **권한**: `INTERNET` + `REQUEST_INSTALL_PACKAGES` 정확히 2개(둘 다 앱 내 업데이트 전용). 훅 0개.
- **실기기 검증 완료**: OPD2515 · ColorOS 17에서 폰트 적용 + 소프트 리부팅 성공 확인.
- 정식 릴리스 노트: [docs/releases/v1.0.0.md](docs/releases/v1.0.0.md)

---

아래는 v0.1.0 ~ v0.2.10 프리릴리스 기간의 전체 변경점입니다.

## 변경점 (v0.2.10)

- **적용 직후 `EBUSY` 오류로 저장 파일 정리가 실패하던 치명 버그 수정 — `FontRepository.apply()`**: 임시 목록(`mounts.list.stage`)으로 `font.sh apply`를 실행하면 `stage/custom.ttf`·`stage/xml/*`가 `/system`에 **bind-mount된 상태**가 되는데, 그 직후 정식 경로로 `mv`를 실행해 커널이 `mv: bad '/data/adb/padfont/stage/custom.ttf': Device or resource busy`(EBUSY)로 거부했습니다. 이제 ① `font.sh restore`로 stage 마운트를 먼저 해제하고 ② `stage/`의 폰트·XML을 정식 경로(`custom.ttf`, `xml/*`)로 원자적 `mv`(쓰지 않는 이전 XML은 `rm -f`, `mounts.list.new`/`meta.new` 교체, `chmod 644`, `stage/` 정리)한 뒤 ③ `FONT_LIST` 없이 정식 `mounts.list`로 `font.sh apply`를 실행해 `/data/adb/padfont/custom.ttf`와 `/data/adb/padfont/xml/*`가 깔끔하게 bind-mount되도록 바꿨습니다. 해제(`restore`)가 실패하면 기존 `failAndRollback`으로 이전 폰트 설정을 복구하고, 마지막 정식 `apply`가 실패하면 파일은 정식 위치에 남아 있으므로 안내 메시지와 함께 [저장된 폰트 재적용]/부팅 훅으로 다시 시도할 수 있습니다.
- **테스트**: JVM 396 → **445체크** — `commitUnmountScript` → `commitMoveScript` → `canonicalApplyScript` 순서와 스크립트 검증, 그리고 임시 `/data/adb` 트리에서 실제 셸 스크립트를 돌리며 활성 bind-mount 원본에 대한 `mv`를 커널처럼 EBUSY로 거부하는 샌드박스 테스트(성공·restore 실패 롤백·저장 폰트 위 재적용) 추가. CI 도우미 323 → **324체크**(순서 회귀 검사).
- 알려진 미검증: OPD2515 실기기에서 v0.2.10 적용 확인 전(v1.0.0 보류 유지)

## 변경점 (v0.2.9)

- **Shark-en을 디시 원문 가이드 확인 버전 `v2.6.1`로 고정 — `tools/setup-windows.ps1`**: 기존에는 `/releases/latest`로 최신 정식 릴리스를 받았는데, 최신 `Shark-en_2.6.10.apk`(41.1 MB)는 일부 태블릿의 설치 단계에서 멈춥니다. GitHub `/releases/tags/v2.6.1` → `Shark-en_2.6.1.apk`(23,371,733 bytes)를 받도록 태그를 고정하고 직접 받기용 링크도 `.../releases/tag/v2.6.1`로 바꿨습니다.
- **6개 언어 라벨·안내에 `Shark-en v2.6.1` 명시**: `banner_sub`·`item_shark`(요약표)·`next_2` 문구와 `Guide.java`의 준비물 버튼 링크, `Lang.java`의 `guide_link_shark` 라벨을 v2.6.1로 통일했습니다.
- **`adb install` 직전 ColorOS 안내 1줄 추가(6개 언어)**: `ColorOS 보안 경고나 슬라이드 인증이 태블릿 화면에 뜨면 그대로 통과해 주세요.` 문구(`note_coloros_pass`)를 설치 단계 시작에 출력합니다. README 6개 언어에도 같은 안내를 명시했습니다.
- 테스트: `tests/ps1-static-check.py` 177 → **187체크**(v2.6.1 태그 고정·`/releases/tags/v2.6.1` 시뮬레이션·`Shark-en_2.6.1.apk`·23,371,733 bytes·6개 언어 라벨/ColorOS 안내·`/releases/latest` 잔존 금지), Guide 718·CI 도우미 323체크 통과.
- 알려진 미검증: Windows PowerShell 5.1/7.3+ 실제 실행(이 환경에 실행 가능한 `pwsh` 없음 → 정적 검증만), OPD2515 실기기 검증 전(v1.0.0 보류 유지)

## 변경점 (v0.2.8)

- **Windows PowerShell 5.1에서 중국어 안내의 둥근 따옴표(`“ ”`)가 문자열을 닫아 파싱 오류가 나던 문제 수정 — `tools/setup-windows.ps1` zh 메시지**: PowerShell은 유니코드 둥근 따옴표 `“`(U+201C)·`”`(U+201D)를 문자열 구분자(`"`)로 취급합니다. `zh` 블록의 `note_unauthorized`·`bad_nodevice_hint`가 큰따옴표 문자열 안에 `“允许 USB 调试”`처럼 `“ ”`를 쓰고 있어 그 자리에서 문자열이 닫히고 `ParserError`(예기치 않은 토큰 `允许`)로 원클릭 명령어가 실행되지 않았습니다. → 중국어·일본어 안내와 같은 `「…」`로 바꿨습니다.
- 테스트: `tests/ps1-static-check.py` 176 → **177체크**(유니코드 따옴표 `U+2018`~`U+201F`·`U+FF02`·`U+FF07` 0개 검사 추가 — 재발 방지), Lang 2,304·Guide 717·CI 도우미 323체크 통과.
- 알려진 미검증: Windows PowerShell 5.1/7.3+ 실제 실행(이 환경에 실행 가능한 `pwsh` 없음 → 정적 검증만), OPD2515 실기기 검증 전(v1.0.0 보류 유지)

## 변경점 (v0.2.7)

- **PowerShell 7.3+에서 Shizuku 실패 시 Google Play 페이지가 열리지 않던 문제 수정 — `tools/setup-windows.ps1`의 `Open-PlayStoreOnTablet`**: 이 스크립트는 `-d` 인자에 따옴표를 직접 넣어(`'"market://details?id=' + $Package + '"'`) 넘기고 있었습니다. Windows PowerShell 5.1에서는 PowerShell이 만든 명령줄을 Windows 런타임이 따옴표를 벗겨 주어 우연히 동작했지만, **PowerShell 7.3+의 새 네이티브 인자 전달(기본 `Windows` 모드)**은 인자 안의 `"`를 그대로 보존합니다. 그러면 `adb shell`이 자기 몫으로 다시 단일 따옴표로 감싸 태블릿의 `am start -d`에는 따옴표가 들어간 URI(`"market://details?id=…"`)가 전달되어 Play 페이지를 열지 못하고 "Could not open Google Play"로 끝났습니다. → PadCTS 스크립트와 같이 **따옴표 없는 URI**를 넘기도록 수정(모든 adb 버전이 `adb shell` 인자를 기기 셸용으로 알아서 인용합니다). PowerShell 5.1·7.3+ 모두에서 동작합니다.
- 테스트: `tests/ps1-static-check.py` 175 → **176체크**(Play Store 호출이 따옴표 없는 `market://` URI를 넘기는지 검사), Lang 2,304·Guide 717·CI 도우미 323체크 통과.
- 알려진 미검증: Windows PowerShell 5.1/7.3+ 실제 실행(이 환경에 실행 가능한 `pwsh` 없음 → 정적 검증만), OPD2515 실기기 검증 전(v1.0.0 보류 유지)

## 변경점 (v0.2.6)

- **원클릭 한 줄이 PowerShell에서 파싱되지 않던 문제 수정 — `tools/setup-windows.ps1` UTF-8 BOM 제거**: GitHub raw의 `.ps1`에 붙어 있던 UTF-8 BOM(`EF BB BF`)을 `irm https://raw.githubusercontent.com/... | iex`로 받으면 `Invoke-RestMethod`가 문자열 맨 앞에 `U+FEFF`를 그대로 남기고, `Invoke-Expression`이 스크립트를 파싱하지 못합니다(`Unexpected token` / `Unexpected attribute 'CmdletBinding'`). raw.githubusercontent.com은 `text/plain; charset=utf-8`로 응답하므로 BOM 없이도 한국어·中文·日本語·Русский·ไทย가 그대로 디코딩됩니다. 파일은 이제 **UTF-8(BOM 없음)**입니다.
- **CMD 복사 버튼 안내 문구 분리(6개 언어)**: CMD 명령어를 복사했는데 "PowerShell 창에 붙여넣고"라고 안내하던 토스트를 `guide_pc_copied_cmd`(명령 프롬프트(CMD) 창에 붙여넣고 Enter)로 분리했습니다.
- **기기 상태 안내 보강**: `adb devices`에 `offline` 기기가 보이면 한 번 안내(`note_offline`)하고, 승인된 기기가 여러 대면 목록과 함께 첫 번째 기기에 설치한다는 안내(`note_multiple`)를 출력합니다(이후 모든 adb 명령은 `-s <serial>`로 대상 고정). `Find-ApkAsset`은 이름이 정확히 `.apk`로 끝나는 자산만 고르고 `unsigned` 빌드는 제외하며, KernelSU 버전 확인은 `3.3.10`을 `3.3.1`로 오판하지 않도록 버전 경계(`(?<![0-9])3\.3\.1(?![0-9])`)를 확인합니다.
- 테스트: `tests/ps1-static-check.py` 155 → **175체크**(BOM 없음·`offline`/멀티 기기 안내·`unsigned` 제외·버전 경계 + 실제 api.github.com 응답 스냅샷으로 릴리스 선택 시뮬레이션), Lang 2,304·Guide 717·CI 도우미 323체크.
- 알려진 미검증: Windows PowerShell 5.1 실제 실행(이 환경에 실행 가능한 `pwsh` 없음 → 정적 검증만), OPD2515 실기기 검증 전(v1.0.0 보류 유지)

## 변경점 (v0.2.5)

- **Windows PowerShell 5.1에서 설치 스크립트가 중간에 멈추던 문제 수정** — `tools/setup-windows.ps1`은 `$ErrorActionPreference = 'Stop'` 상태에서 `adb ... 2>&1`로 stderr를 리다이렉트했는데, **Windows PowerShell 5.1은 네이티브 명령의 stderr를 ErrorRecord로 바꾸면서 첫 줄에서 스크립트를 종료**시킵니다(`adb`는 데몬 시작·설치 실패 메시지를 stderr로 출력). 새 `Invoke-AdbCapture` 헬퍼가 adb 호출 주변에서만 `$ErrorActionPreference`를 `'Continue'`로 낮추고 ErrorRecord를 원문 텍스트로 펼쳐, `adb devices` 대기·패키지 목록·버전 확인·Google Play 열기·`adb install -r`이 PowerShell 5.1에서도 끝까지 진행됩니다. (PowerShell 7은 영향 없음)
- **릴리스 목록 정렬 보강** — PadFont/PadCTS 저장소의 프리릴리스 목록을 `/releases?per_page=10`으로 받아 `published_at` 내림차순으로 정렬해 최신 릴리스를 고릅니다(GitHub 목록 순서가 시간순을 보장하지 않음). Shizuku·Shark-en은 기존처럼 `/releases/latest`(정식 릴리스)를 씁니다.
- 테스트: `tests/ps1-static-check.py` 150 → **155체크**(`Invoke-AdbCapture`·로컬 `Continue`·`ErrorRecord`·목록 정렬 검사 추가), CI 도우미 320 → **322체크**, JVM/Guide/Lang/`font.sh` 그대로.
- 알려진 미검증: Windows PowerShell 5.1 실제 실행은 여전히 필요(`pwsh` 없음), OPD2515 실기기 검증 전(v1.0.0 보류 유지)

## 변경점 (v0.2.4)

- **앱 안 상세 설명서 · Windows 원클릭 설치** 빌드: `dev.warage.padfont` v0.2.4 (versionCode 15), minSdk 28, targetSdk 35, 권한 0개
- **`GUIDE · 사용 설명서` 카드 (6개 언어)** — `Guide.java`(순수 Java)에 검증한 링크·명령어·단계 키를 모으고 `MainActivity.buildGuideCard()`가 렌더링: 한눈에 보기(Ember와의 차이) · 기존 빠른 3단계 + 경고 · **준비물 바로가기 버튼 8개**(Shizuku Play/GitHub, KernelSU v3.3.1, Shark-en 최신, PadCTS 최신, PadFont 최신, 디시 원문, GitHub README → `Intent.ACTION_VIEW` + `CATEGORY_BROWSABLE`, 브라우저를 열 수 없으면 URL을 클립보드에 복사) · **6단계 초보자 가이드** · **PC(Windows) PowerShell 한 줄(`irm ... | iex`) + CMD 한 줄(`powershell -NoProfile -Command "irm ... | iex"`)** 각각 `Views.output` 박스와 복사 버튼(`ClipboardManager` → `ClipData.newPlainText`) · `-Lang` 예시(현재 앱 언어 코드 사용) · 접이식 FAQ 8개(Breeno·어시스턴트·`safecenter_system_optimization`은 절대 건드리지 않는다는 안내 포함) + 기존 "알아두면 좋은 점"
- **`tools/setup-windows.ps1` (PowerShell 5.1+, UTF-8 BOM)** — 6개 언어(`ko`/`en`/`zh`/`ja`/`ru`/`th`) 출력. `-Lang`(기본 `auto`: `Get-UICulture` 자동 감지, 6개 외 언어는 `en`) · `-InstallPadCTS` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-IncludeShark` · `-UsePlayStore` · `-DryRun`. `adb` 없으면 Google 공식 Platform Tools zip을 `%LOCALAPPDATA%\PadTools`에 자동 설치, `adb devices` 승인 대기(`unauthorized` 안내), GitHub REST로 KernelSU v3.3.1(고정 태그) · Shizuku · Shark-en(최신 정식) · PadFont/PadCTS(`/releases?per_page=5`, 프리릴리스 포함) APK 자동 설치, **Shizuku 설치 실패 시 태블릿 Google Play(`com.android.vending`)가 있으면 `am start -a android.intent.action.VIEW -d market://details?id=… -p com.android.vending`으로 Play 페이지를 바로 열고**, 마지막에 **`PASS / FAIL / SKIP / UNKNOWN` 점검표**(adb · 기기 연결 · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont · PadCTS)와 요약 카운트·태블릿 3단계 안내. `INSTALL_FAILED_UPDATE_INCOMPATIBLE` 해결 명령 안내. Breeno·기본 어시스턴트·`safecenter_system_optimization`·`settings put`은 절대 건드리지 않음
- **README 6개 언어 전면 개편** — `README.md` · `docs/README.{en,zh,ja,ru,th}.md`에 5분 요약 · Ember 비교 · 공식 링크 표 · PowerShell/CMD 원클릭 설치 + 옵션 + `-Lang` + Google Play 동작 + 서명 충돌 해결 · 수동 6단계 · FAQ · PadCTS · 권한 0개·보안 안내
- **테스트**: JVM 396 + Lang 1,989 → **2,297체크** + **Guide 709체크** + `font.sh` 23체크 + CI 도우미 193 → **320체크**(Guide·PowerShell 정적 검증 `tests/ps1-static-check.py` 150체크 포함)
- 알려진 미검증: OPD2515 실기기 검증 전(v1.0.0 보류 유지), Windows PowerShell 5.1/7 실제 실행(이 환경에 `pwsh` 없음 → 토큰화·문법·구성 정적 검증만), Google Play 페이지 열기·Play 스토어 설치 흐름, 앱 안 버튼의 브라우저 열기·클립보드 복사

## 변경점 (v0.2.3)

- **스크롤 복원 적용 시점 수정** 패치 빌드: `dev.warage.padfont` v0.2.3 (versionCode 14), minSdk 28, targetSdk 35, 권한 0개
- **레이아웃 전 `post()`의 `scrollTo()`가 0으로 clamp되어 스크롤 복원이 무효였던 문제**: `ScrollView.scrollTo()`는 레이아웃된 높이(`getHeight()`·자식 높이) 안으로 값을 잘라 냄. 이미 attach된 화면에서 `render()`가 다시 돌 때(상태 새로고침 결과 도착·항목 재검사 등) `View.post()`는 다음 vsync traversal(measure/layout)보다 먼저 실행되고 새 `ScrollView`는 높이 0이라 `scrollTo(0, oldY)`가 `0`으로 clamp → 화면이 맨 위로 돌아갔음 → `oldY > 0`이면 새 `ScrollView`에 한 번짜리 `View.OnLayoutChangeListener`를 붙여 **첫 레이아웃 직후** `target.scrollTo(0, oldY)` 실행 후 리스너 제거(`onCreate()`/`recreate()` 경로도 첫 traversal 레이아웃 뒤 실행), 새 `render()`가 뷰를 교체했으면 `target != scroll` 가드로 무시
- 테스트: JVM 396 + Lang 1989체크, `font.sh` 23체크 그대로, CI 도우미 191 → **193체크**(매니페스트 0.2.3/14, `docs/releases/v0.2.3.md`, `addOnLayoutChangeListener`·`removeOnLayoutChangeListener`·`View.post(` 제거 검사)
- 알려진 미검증: OPD2515 실기기에서 `recreate()` 뒤·상태 새로고침 재렌더 뒤 스크롤 유지 확인(짧아진 화면 최대치 보정 포함), 6개 언어 표시·전환·폰트 적용·OTF(CFF) 렌더링은 v0.2와 같은 미검증 항목

## 변경점 (v0.2.2)

- **스크롤 복원 수정** 패치 빌드: `dev.warage.padfont` v0.2.2 (versionCode 13), minSdk 28, targetSdk 35, 권한 0개
- **v0.2.1의 스크롤 위치 복원이 실제로는 동작하지 않던 문제**: `onCreate()`가 첫 `render()` 직후 `refreshStatus()`로 **두 번째 `render()`를 동기 실행**하는데, 아직 레이아웃 전(높이 0)인 첫 `ScrollView`의 `getScrollY()`(`0`)를 읽어 `pendingScrollY`를 `0`으로 덮어썼고 첫 `ScrollView`의 `post(scrollTo)`는 attach 전에 뷰가 교체되며 버려졌음 → `currentScrollY()`를 추가해 **레이아웃된(`getHeight() > 0`) `ScrollView`가 있을 때만** 그 오프셋을 쓰고 그 전에는 `pendingScrollY`를 유지, `render()`는 `pendingScrollY = oldY`로 값을 보존
- **뒤늦게 실행되는 오래된 `post` 가드**: `render()`가 `post` 안에서 필드 `scroll` 대신 그때 만든 `ScrollView`를 지역 변수로 잡고, 새 `render()`가 뷰를 교체했으면(`target != scroll`) 아무것도 하지 않음
- 테스트: JVM 396 + Lang 1989체크, `font.sh` 23체크 그대로, CI 도우미 189 → **191체크**(매니페스트 0.2.2/13, `docs/releases/v0.2.2.md`, `currentScrollY()`·`pendingScrollY = oldY`·`target == scroll` 검사)
- 알려진 미검증: OPD2515 실기기에서 `recreate()` 뒤(두 번째 `render()`를 거친 뒤) 스크롤 복원 확인, 6개 언어 표시·전환·폰트 적용·OTF(CFF) 렌더링은 v0.2와 같은 미검증 항목

## 변경점 (v0.2.1)

- **스크롤 위치 유지** 패치 빌드: `dev.warage.padfont` v0.2.1 (versionCode 12), minSdk 28, targetSdk 35, 권한 0개
- **언어 전환·테마 전환(`recreate()`) 때 스크롤이 맨 위로 돌아가던 문제**: `render()`이 새 `ScrollView`를 만들 때마다 오프셋을 `0`에서 시작해, 아래쪽 카드를 보다가 `LANGUAGE · 언어` 카드나 상단 테마 버튼을 누르면 화면이 헤더로 튀었음 → `onSaveInstanceState()`의 `scrollY` · `restoreState()`의 `pendingScrollY`로 오프셋을 옮겨 새 화면 첫 `render()`이 그 위치로 스크롤(이후 `render()`는 기존처럼 현재 오프셋을 이어받고, 범위를 넘으면 `scrollTo()`가 최대치로 맞춤)
- 테스트: JVM 396 + Lang 1989체크, `font.sh` 23체크 그대로, CI 도우미 187 → **189체크**(매니페스트 0.2.1/12, `docs/releases/v0.2.1.md`, `scrollY` 저장·복원·`render()` 초기 오프셋 검사)
- 알려진 미검증: OPD2515 실기기에서 `recreate()` 뒤 스크롤 복원이 자연스러운지, 6개 언어 표시·전환·폰트 적용·OTF(CFF) 렌더링은 v0.2와 같은 미검증 항목

## 변경점 (v0.2)

- **6개 언어 지원** 빌드: `dev.warage.padfont` v0.2 (versionCode 11), minSdk 28, targetSdk 35, 권한 0개
- **순수 Java `Lang.java` 중앙 문자열 표**: `ko` · `en` · `zh` · `ja` · `ru` · `th` 6개 언어 × 263키(총 1,578개 문자열). 누락 키 0 · 빈 문자열 0 · 언어별 플레이스홀더 불일치 0을 JVM 테스트로 검증
- **자동 감지 규칙**: 저장값이 없거나 `system`(자동)이면 기기 로케일이 6개 중 하나일 때 그 언어, **그 외 모든 언어(fr·de·es·vi·ar·null·빈값 등)는 반드시 `en`(English)로 폴백**. 직접 고른 값(`SharedPreferences("ui").lang`)은 기기 언어보다 항상 우선
- **`LANGUAGE · 언어` 카드**: `자동 (기기 언어)` + `한국어` / `English` / `中文` / `日本語` / `Русский` / `ไทย`(각자 자기 언어명). 탭하면 저장 + 즉시 `recreate()`로 반영, 루트 작업·항목 검사 중에는 잠금. 기기 언어가 바뀌면 `onConfigurationChanged()`에서 자동 모드만 다시 반영
- **모든 사용자 문자열 번역**: `MainActivity`(헤더·카드·칩·콜아웃·다이얼로그·토스트·오류·가이드), `Readiness`(4개 항목명·보조 문구·요약 배지·결과 콜아웃), `IconChoice`(아이콘 라벨 5종), `FontInspector`(미리보기 칩·적용 범위·호환성/파싱 오류·요약), `FontRepository`/`RootRunner`(적용·복구·재적용·리부팅 결과 및 오류), `Views`(접근성 설명)
- **미리보기 샘플 문구도 언어별로**: 한국어(다람쥐 헌 쳇바퀴에 타고파 / 가나다라마바사…), English, 中文, 日本語, Русский, ไทย 각각의 문자 샘플 + 공통 라틴 샘플
- **GitHub 다국어 문서**: `README.md` 상단 언어 전환 바 + `docs/README.en.md` · `docs/README.zh.md` · `docs/README.ja.md` · `docs/README.ru.md` · `docs/README.th.md`
- **CI 스모크 로케일 대응**: `ci/emulator-smoke.sh`가 기기 로케일을 읽어 한국어/영어 기대 문구를 자동 선택(영어 에뮬레이터 기본 로케일에서도 통과), 영어 샘플 `tests/emulator-ui-sample-en.xml` 추가
- 테스트: JVM 396 + **Lang 1989체크**, `font.sh` 23체크, CI 도우미 111 → **187체크**
- 알려진 미검증: OPD2515 실기기에서의 6개 언어 표시·전환(특히 태국어/러시아어 폰트 폭과 줄바꿈), 중국어 간체/번체 표기 품질, 에뮬레이터 스모크 로컬 실행 불가(KVM 없음)

## 변경점 (v0.1.9)

- **앱 아이콘 5종 선택** 빌드: `dev.warage.padfont` v0.1.9 (versionCode 10), minSdk 28, targetSdk 35, 권한 0개
- **5종 커스텀 아이콘 세트**: `amber`(기본) · `cobalt` · `sage` · `titanium` · `burgundy` — 변형마다 `mipmap-{mdpi..xxxhdpi}` legacy/round/foreground/monochrome + `mipmap-anydpi-v26` 어댑티브 XML + `drawable-xxhdpi` 미리보기. 마스터 PNG를 `tools/make_icons.py`로 리사이즈해 **WebP(q90, 알파)** 로 인코딩(5종 합계 ~296KB → APK 547,755 → **401,224 bytes**)
- **`<activity-alias>` 5개로 런처 아이콘 전환**: `MainActivity`에서 `MAIN`/`LAUNCHER` 필터 제거(중복 아이콘 방지), `.LauncherAmber`만 기본 `enabled=true`이고 나머지 4개는 `false`. 앱이 `setComponentEnabledSetting(..., DONT_KILL_APP)`로 선택 별칭만 켜고 나머지 4개를 꺼서 즉시 전환(`ui` SharedPreferences `icon` 저장, 실행 시 실제 활성 별칭을 PackageManager에서 다시 읽어 동기화)
- **`ICON · 앱 아이콘` 카드**: 5개 48dp 미리보기 썸네일 + 한글 라벨, 선택 항목 2dp primary 테두리·체크 배지·primary 라벨, `working()` 중 잠금, "일부 런처는 아이콘 반영까지 몇 초 걸릴 수 있어요." 안내, 실패 시 오류 콜아웃
- **순수 Java `IconChoice.java`**: 5종 정의·유효성·정규화(알 수 없는 id는 앰버 폴백)·enable 1개/disable 4개 컴포넌트 목록·`needsSwitch` 계산
- 테스트: JVM 331 → **396체크**, `font.sh` 23체크, CI 도우미 53 → **111체크**(매니페스트 별칭 구조 정확히 1개 enabled·중복 필터 없음, 아이콘 리소스·용량, `MainActivity` 배선)
- 알려진 미검증: OPD2515 실기기 아이콘 전환·테마 아이콘 렌더링(정식 `v1.0.0` 보류 사유), v0.1.8 업그레이드 직후 런처 바로가기 갱신, 에뮬레이터 스모크 로컬 실행 불가(KVM 없음)

## 변경점 (v0.1.8)

- 준비 상태 체크리스트·항목별 탭 재검사·미리보기 정리 빌드: `dev.warage.padfont` v0.1.8 (versionCode 9), minSdk 28, targetSdk 35, 권한 0개
- **STATUS 체크리스트 + `N/M 준비됨` 요약 배지**: 카드 상단에 통과 개수 배지(부족하면 `N/M · 조치 필요` + 이유)를 두고, `임시 루팅 (su)`·`마운트 · 폴더 쓰기`·`적용 폰트 · 백업`·`SELinux` 4개 항목을 상태 점·보조 문구·상태 필로 표시(`Readiness.java`, `Views.checkRow`, `Views.levelPill`)
- **항목을 누르면 즉시 그 항목만 재검사**: ripple + 스피너 + `확인 중…` → `FontRepository.check(item, base)`의 집중 프로브(`id -u`, nsenter + `/data/adb` 실제 쓰기 프로브(`.padfont_probe` touch/rm), 마운트·백업·meta 재읽기, `getenforce`는 루트 없이 `sh`) → 결과 콜아웃과 다음 행동 안내(Shark-en·KernelSU 허용, 폴더 권한, 재적용 등). 상단 `[다시 확인]`은 텍스트 필 버튼으로 유지
- **중복 실행 가드**: `working()` = `busy || checkingItem != null` — 검사·적용 중 항목 탭·전체 새로고침·폰트 선택·적용/복구/재적용/소프트 리부팅·테마 전환이 잠기고, 복귀 시 조용한 상태 새로고침도 검사 중에는 건너뜀. 프로브 결과는 `Status.copy()` 새 스냅샷으로 반영
- **미리보기 카드**: `FontInspector`가 `name` 테이블(nameID 1)을 읽어 `familyName` 제공(Windows 영어 → Unicode → 기타 Windows → Mac Roman, 제어 문자 정리·64자 제한), 파일명 제목 + `패밀리 · <이름>` + 형식/가변·정적/용량/한글·영문 칩 + 실제 폰트 미리보기. 테마 전환·재생성 시 패밀리 이름도 복원
- **UI 문구 정리**: 헤더 요약·폰트 선택 안내·빈 상태 문구를 짧게 정리(다크 기본 + 라이트 토글, 20dp 카드, Ember 팔레트 유지)
- **CI 스모크 크래시 판정 패키지 한정**: `grep -qE "FATAL EXCEPTION|$PKG"` → 크래시 버퍼 `grep -qF "$PKG"`, 메인 로그캣 `grep -qF "Process: $PKG"`로 좁혀 무관한 시스템 FATAL 오탐 제거. `emulator-ui-check.py`에 `center-text` 추가, 스모크가 체크리스트 텍스트 확인 후 `임시 루팅 (su)` 줄을 탭해 재검사 확인
- 테스트: JVM 233 → **331체크**, `font.sh` 23체크, CI 도우미 30 → **53체크** 통과
- 알려진 미검증: OPD2515 실기기 적용·소프트 리부팅·항목별 프로브/체크리스트 UI(정식 `v1.0.0` 보류 사유), 에뮬레이터 스모크 로컬 실행 불가(KVM 없음)

## 변경점 (v0.1.7)

- 구성 변경 생명주기 수정 빌드: `dev.warage.padfont` v0.1.7 (versionCode 8), minSdk 28, targetSdk 35
- **글꼴 크기·화면 배율·언어 변경으로 액티비티가 재생성되면 진행 중인 적용이 끊기고 두 번째 적용과 겹칠 수 있던 문제**: `configChanges`에 `fontScale|density|locale|layoutDirection`이 없어, 백그라운드에서 이 설정들을 바꾸면 액티비티가 파괴(`worker.shutdown()`, 실행 중인 `su` 스크립트는 계속 돌고 결과는 버려짐)되고 다시 열면 `busy=false`로 시작해 같은 `stage/`에 두 번째 적용을 겹쳐 실행할 수 있었음 → 네 항목을 `configChanges`에 추가해 재생성 없이 `onConfigurationChanged()`→`render()`로 다시 그림(작업·`busy`·결과 유지)
- 테스트: JVM 233체크, `font.sh` 23체크, CI 도우미 29 → **30체크**(`configChanges` 검사, 매니페스트 0.1.7/8)
- 알려진 미검증: OPD2515 실기기 적용·소프트 리부팅(정식 `v1.0.0` 보류 사유)

## 변경점 (v0.1.6)

- 복귀 시 상태 자동 새로고침 빌드: `dev.warage.padfont` v0.1.6 (versionCode 7), minSdk 28, targetSdk 35
- **Shark-en·KernelSU에서 돌아와도 "권한 필요" 상태가 남아 있던 문제**: 상태는 처음 화면을 열을 때와 새로고침 아이콘을 누를 때만 읽어서, GUIDE 1단계대로 Shark-en으로 임시 루팅하고 KernelSU에서 `su`를 허용한 뒤 PadFont로 돌아와도 상태 카드와 버튼이 이전 상태 그대로였음 → `onResume()`에서 첫 실행을 제외하고 `busy`·`statusLoading`이 아니면 `refreshStatusQuiet()`로 상태를 다시 읽음(파일 선택을 취소하고 돌아올 때도 갱신, 파일을 고른 경우에는 `onActivityResult`가 이미 `busy=true`로 복사·검사 작업을 시작하므로 충돌 없음)
- **소프트 리부팅 실패 시 이전 완료 콜아웃이 남던 문제**: `runSoftReboot()`만 `notice`/`problem`을 비우지 않았음 → 다른 작업과 같게 시작 시 초기화
- 테스트: JVM 233체크, `font.sh` 23체크, CI 도우미 27 → **29체크**(`onResume` 재확인, 소프트 리부팅 콜아웃 초기화, 매니페스트 0.1.6/7)
- 알려진 미검증: OPD2515 실기기 적용·소프트 리부팅(정식 `v1.0.0` 보류 사유)

## 변경점 (v0.1.5)

- 하단 버전 표기 동적화 빌드: `dev.warage.padfont` v0.1.5 (versionCode 6), minSdk 28, targetSdk 35
- **하단 버전 캡션이 손으로 적은 리터럴이던 문제**: `"PadFont v0.1.4 · GPL-3.0-only · …"`처럼 버전이 소스에 하드코딩되어 다음 범프에서 실제 `versionName`과 어긋날 수 있었음 → `MainActivity.versionLabel()`이 설치된 패키지의 `versionName`을 읽어(API 33+ `PackageInfoFlags.of(0)`, 그 아래 `getPackageInfo(pkg, 0)`) 캡션을 조립
- 테스트: JVM 233체크, `font.sh` 23체크, CI 도우미 25 → **27체크**(하단 표기 패키지 버전 사용·리터럴 금지, 캡션 조립, 매니페스트 0.1.5/6)
- 알려진 미검증: OPD2515 실기기 적용·소프트 리부팅(정식 `v1.0.0` 보류 사유)

## 변경점 (v0.1.4)

- 오류 상태 유지·뒤로가기 가드 빌드: `dev.warage.padfont` v0.1.4 (versionCode 5), minSdk 28, targetSdk 35
- **파일 선택 오류가 테마 전환·재생성에서 사라지던 문제**: `onSaveInstanceState()`/`restoreState()`가 `pickedName`·`pickedInfo` 등은 저장하면서 `pickedError`를 빠뜨려, 잘못된 폰트를 고른 뒤 테마를 바꾸면 오류 콜아웃이 "아직 선택한 폰트가 없어요."로 바뀌었음 → `pickedError`도 저장·복원
- **루트 작업 중 [뒤로가기]로 나간 뒤 다시 적용하면 작업이 겹치던 문제**: `onDestroy()`는 작업 스레드를 `shutdown()`만 하고 진행 중인 `su` 스크립트는 계속 돌아, 다시 연 화면에서 두 번째 적용이 같은 `stage/`·`mounts.list.new`에 동시에 쓸 수 있었음 → `busy` 동안 [뒤로가기]를 막고 안내 토스트 표시(Home은 그대로 동작)
- 테스트: JVM 233체크, `font.sh` 23체크, CI 도우미 22 → **25체크**
- 알려진 미검증: OPD2515 실기기 적용·소프트 리부팅(정식 `v1.0.0` 보류 사유)

## 변경점 (v0.1.3)

- 적용 실패 정리·CI 수정 빌드: `dev.warage.padfont` v0.1.3 (versionCode 4), minSdk 28, targetSdk 35
- **준비 단계의 `font.sh restore` 실패 시 `stage/` 사본이 남던 문제**: `stagingCleanupScript()`로 `stage/`·`mounts.list.stage`·`mounts.list.new`·`meta.new`만 삭제(저장된 설정·남은 마운트는 유지)
- **CI 에뮬레이터 스모크 거짓 실패**: `pipefail` 아래에서 큰 `adb dumpsys`/`logcat` 출력을 `grep -q`로 파이프하던 것을 파일 저장 후 grep으로 변경(`activities-final.txt`, `crash-final.txt`)
- 테스트: JVM 227 → **233체크**, `font.sh` 23체크, CI 도우미 19 → **22체크**
- 알려진 미검증: OPD2515 실기기 적용·소프트 리부팅(정식 `v1.0.0` 보류 사유)

## 변경점 (v0.1.2)

- 순정 복구·오류 문구 정리 빌드: `dev.warage.padfont` v0.1.2 (versionCode 3), minSdk 28, targetSdk 35
- **[순정 복구]가 중단된 적용의 준비 파일을 남기던 문제**: `stage/`, `mounts.list.stage`, `mounts.list.new`, `meta.new`, `status.tmp`까지 함께 삭제하도록 `restoreScript` 정리(`font.sh restore` 뒤 삭제, 실패 시 exit 14)
- **오류 문구 정확성**: 이전 마운트 해제 실패 시 XML 덤프(stdout)가 메시지에 섞이던 것을 `font.sh` stderr만 보여 주도록 수정(`restoreFailureMessage`), 상태 복원 중 예외 메시지가 null이면 오류가 사라지던 것을 폴백 처리
- 테스트: JVM 208 → **227체크**, `font.sh` 23체크, CI 도우미 19체크
- 알려진 미검증: OPD2515 실기기 적용·소프트 리부팅(정식 `v1.0.0` 보류 사유)

## 변경점 (v0.1.1)

- 심층 감사·수정 빌드: `dev.warage.padfont` v0.1.1 (versionCode 2), minSdk 28, targetSdk 35
- **적용 실패 시 자동 롤백**: `stage/` 슬롯에 새 폰트·패치 XML을 준비·마운트·검증한 뒤에만 정식 파일을 교체. 실패하면 이전 폰트 설정을 다시 마운트
- **200KB+ XML 대응**: 파일 쓰기를 32KB 단위 heredoc/`printf` 스크립트로 분할(커널 128KB 인자 한도 회피)
- **기기 존재 대상 기반 선택**: 존재하는 폰트 대상만 마운트하고 `<family lang="ko">` 참조 파일명도 실제 존재하는 대상 중에서 선택
- `font.sh`: `grep -F` 고정 문자열 마운트 판정, nsenter 경로 폴백, `chown`/`chcon` 실패 롤백 + SELinux Permissive/Enforcing 구분, 부팅 훅은 남의 파일을 덮지/지우지 않음, 훅 설치 실패는 적용을 중단하지 않음
- `FontInspector`: 주석 속 태그 무시, 속성 순서 무관 family 매칭, 자기 닫힘 태그 안전 처리, `supportedAxes` 공백/순서/중복/알 수 없는 토큰 정규화, 정적 폰트 시 모든 `<axis>` 자식 제거, 잘린 SFNT/fvar 오프셋 안전 처리
- `MainActivity`: 종료된 Activity에 결과 다이얼로그를 띄우던 `BadTokenException` 위험 제거(`isDestroyed()/isFinishing()` 가드), 테마 전환·재생성 시 폰트 메타데이터 즉시 복원
- 테스트: JVM 208체크 + `font.sh` 23체크 + CI 도우미 19체크
- CI: `ci/build.yml`에 Android 에뮬레이터 UI 스모크 테스트 잡(`emulator-ui-smoke`, API 35 x86_64) 추가 — `ci/emulator-smoke.sh` + `ci/emulator-ui-check.py`, 스크린샷·UI 덤프·로그캣 아티팩트
- 알려진 미검증: OPD2515 실기기 적용·소프트 리부팅(정식 `v1.0.0` 보류 사유), 에뮬레이터 잡의 실제 실행(로컬 환경에 KVM/에뮬레이터 없음)

## 변경점 (v0.1.0)

- 첫 공개 빌드: `dev.warage.padfont` v0.1.0 (versionCode 1), minSdk 28, targetSdk 35
- 커스텀 앱 아이콘(옵시디언 + 앰버 `A` 니브) — 어댑티브/모노크롬 아이콘, mipmap 5종 해상도, 상단바 로고 통일
- 순수 Java 코어: SFNT/TTF·OTF 검증, `.ttc`·48MB 초과 거부, `fvar`(wght/ital) 감지, `cmap` format 4·12 한글/영문 커버리지, ColorOS XML 패처
- `font.sh`: `apply | restore | status`, PID 1 네임스페이스 재진입, 허용 목록·경로 검증, chcon/바인드/읽기 검증/롤백, 부팅 훅
- Ember 스타일 UI: 다크 기본 + 라이트 토글, 상태 카드(필), 폰트 선택 + 실제 폰트 미리보기, 적용 범위 선택과 호환성 경고, 실행 카드, 안내 카드
- 테스트: JVM 98개 체크 + `sh -n`/`FONT_DRY=1` 16개 체크, GitHub Actions CI
- GPL-3.0-only, `wolfdate25/ember` 크레딧 포함
