# PadFont

**한국어** | [English](docs/README.en.md) | [简体中文](docs/README.zh-CN.md) | [繁體中文](docs/README.zh-TW.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

<img src="docs/icon.png" width="108" align="right" alt="PadFont 아이콘" style="border-radius:24px;">

OPPO Pad Mini (OPD2515 · ColorOS 17)에서 **임시 루팅(`su`)만으로 시스템 폰트를 바꾸는** 경량 안드로이드 앱입니다.

> **중국롬 OPD2515 전용 최종 안정화 릴리스(`v2.0.0`)** — 이 버전은 OPPO Pad Mini **OPD2515 중국롬(ColorOS 17 CN01) + 임시 루팅** 기준으로 만든 마지막 안정화 릴리스입니다. **글로벌롬(OPD2516 등)에서는 검증하지 않았습니다** — 글로벌롬은 `/system`·`/system_ext` 폰트 경로와 폰트 XML 구성이 다를 수 있어 마운트 결과를 먼저 확인해 주세요.

- **Xposed · Vector · Zygisk · Ember 훅 전부 없음** — Ember(`wolfdate25/ember`)에서 발생하던 `system_server`(`oplus.fg`) `DeadObjectException` 소프트 리부트 크래시의 원인이던 훅 계열 코드를 완전히 배제했습니다.
- **권한은 업데이트용 2개뿐** — `INTERNET` · `REQUEST_INSTALL_PACKAGES`만 요청하며, 둘 다 GitHub 정식 릴리스의 앱 내 업데이트 확인·다운로드·설치에만 씁니다. 루트는 오직 `su -c` 명령 실행에만 사용합니다. 훅은 0개입니다.
- **`/system` 파티션 무수정** — 글꼴 파일과 패치한 폰트 XML을 임시 `mount --bind`로 덮어쓰기만 합니다. **완전 재부팅하면 항상 순정 폰트로 자동 복귀**하므로 벽돌(bootloop) 위험이 없습니다.
- **글로벌롬 Shizuku 안내 추가 · 버전 `v2.0.1`(`versionCode 70`) (v2.0.1)** — ColorOS 16.0.7+ 글로벌롬에서 Shizuku가 `Permission limited`로 실패하거나 ADB 권한 부여가 거부될 때 개발자 옵션의 **권한 모니터링 사용 안 함**을 켜는 방법을 앱 가이드 3곳(`guide_step1_body` · `guide_step3_body` · `guide_pc_manual`)과 Windows 원클릭 스크립트(`note_devopts` · `next_1` · `next_3`)에 6개 언어로 넣었습니다. 글로벌롬은 이름이 **`Disable system optimization`**으로 바뀌고 숨겨져 있을 수 있어, 시스템 언어를 English로 바꿔 설정 검색에서 찾아 켜고(`Turn on anyway`) 언어를 되돌리는 순서를 함께 적었습니다. 6개 README에도 접기 안에 짧은 안내를 추가했습니다. 자세한 내용은 [v2.0.1 릴리스 노트](docs/releases/v2.0.1.md).
- **최종 안정화 메이저 릴리스 · 중국롬 OPD2515 전용 · 전체 버그 감사(font.sh 마지막 줄 유실 · 심볼릭 링크 소스 거부 · 부팅 훅 디렉터리 생성 · 레거시 다운로드 기록 시드 검증 · 미검증 APK 잔존 · 릴리스 노트 서로게이트) · 6개 언어·문서 정리 (v2.0.0)** — 버전을 `1.3.24`에서 **`2.0.0`(`versionCode 69`)** 으로 올린 마지막 안정화 릴리스입니다. 새 기능 없이 `font.sh`·`FontInspector`·`FontRepository`의 폰트 코어, 업데이트/다운로드/설치, 기록 10건·필터 칩·`[되돌리기]`, 저장 공간 정리, UI 규칙, 6개 언어를 전체 감사해 실제 버그 6건을 고쳤습니다. `mounts.list` 마지막 줄에 개행이 없으면 그 항목이 빠지던 `read` EOF 문제, `/data/adb/padfont/` 안 심볼릭 링크 소스가 bind-mount되던 경로 안전 문제, `/data/adb/post-fs-data.d`가 없으면 부팅 훅을 조용히 건너뛰던 문제를 고치고, 다운로드 기록 레거시 시드 검증(`DownloadHistory.legacyRecord`)·미검증 APK 잔존 정리·릴리스 노트 서로게이트 경계를 추가했습니다. **중국롬 OPD2515(ColorOS 17 CN01) 기준 릴리스이며 글로벌롬(OPD2516 등)에서는 검증하지 않았습니다.** 자세한 내용은 [v2.0.0 릴리스 노트](docs/releases/v2.0.0.md).
- **`[기록 요약]` 건수 줄 압축 · 차단된 대기 APK 업데이트 팝업 `[파일 지우기]` 바로가기 · 설치 상태 캐시 수명주기(`lastUpdateTime`) · 진단 보고서에 대기 APK 정보·호환성 안내·저장 공간 정리 한 줄 · 감사 수정 (v1.3.24)** — `[기록 요약]`의 건수 줄이 사유별 나열을 빼고 `성공 3 · 실패 2` / `성공 1 · 취소 1 · 실패 2`(`건수 · …`, `summaryCountsLine` · `update_summary_counts`)로 짧아지고, 차단된 대기 APK의 업데이트 팝업에 `[파일 지우기]` 바로가기가 붙어 카드와 같은 확인 창을 엽니다(`pendingBlockReasonText` · `pendingMetaFor`). 설치 상태 캐시는 `onResume` 한 번의 스탬프(`versionCode|lastUpdateTime`) 비교로 패키지가 바뀌면 스스로 비워지고(`installedStamp` · `installedStateStale` · `noteInstalledState` · `refreshInstalledState`), 진단 보고서에는 `대기 APK 정보 · versionCode … · minSdk …` · 사전 안내 · `저장 공간 정리 · …` 줄이 추가됩니다(15인자 `diagnostics`). 감사에서 카드 `[업데이트 설치]`가 검증된 대기 APK를 다시 내려받던 문제 · 다른 파일의 메타로 차단을 설명하던 문제 · `installCompatibility`의 매번 `PackageManager` 조회를 고쳤습니다. 자세한 내용은 [v1.3.24 릴리스 노트](docs/releases/v1.3.24.md).
- **저장 공간 정리 안내 · 대기 APK 메타 사전 안내·성공 상세 메타 줄·차단 시 `[설치할 수 없어요]` 비활성 + `[파일 지우기]` 안내 · `[기록 요약]` 바로가기 최근 실패 우선·교대 배분 · 감사 수정 (v1.3.23)** — `cache/updates`에 남은 오래된 `.idsig`/`.part` 잔존 용량을 십진 `KB`/`MB`로 보여 주고 `[오래된 파일 정리]`로 원탭 정리합니다(`UpdateStorage` · NOFOLLOW·디렉터리 안전). 대기 APK의 `minSdk`가 이 기기 API보다 높거나 `versionCode`가 설치본과 같으면 카드·업데이트 팝업·차단 다이얼로그가 미리 알리고(`pendingCompatNotice` · `InstallCheck.pendingBlock`), 차단이면 `[설치할 수 없어요]` 버튼을 비활성(0.45)으로 두고 `[파일 지우기]`를 안내합니다. 다운로드 성공 상세와 복사 본문에는 `대기 APK 정보 · versionCode … · minSdk …`(`pendingMetaLine` · `pendingMetaInfoLine` · 9인자 `detailMessage`)와 사전 안내가 붙습니다. `[기록 요약]` 바로가기는 남은 자리 1개면 더 최근 실패 쪽, 2개 이상이면 확인 → 다운로드 교대로 배분(`SummaryShortcut` · `summaryFilterShortcuts`)하고 요약 분류 줄(`summaryCategoryLine`)은 0건 분류를 숨깁니다. 감사에서 차단 다이얼로그가 엉뚱한 대기 파일 메타로 설명하던 문제 · `beginInstall`의 빈 차단 상태 줄 · 잔존 정리 함정을 고쳤습니다. 자세한 내용은 [v1.3.23 릴리스 노트](docs/releases/v1.3.23.md).
- **TLS 전용 분류 칩·건수 분리 · 선택한 실패 분류 우선 다음 행동(`categoryNextAction` · `update_next_other`) · 분류 칩 다시 탭 시 `전체` 해제 · `[되돌리기]` 확인 창 재생성 유지 · 감사 수정 (v1.3.22)** — 확인 기록 실패 분류에 `TLS` 칩(`FILTER_TLS`, 6키)이 더해지고 다운로드 기록 필터도 10키가 되어 TLS(보안 연결) 실패가 `그 밖의 실패`와 따로 칩·건수·바로가기(`확인 · TLS 1` / `다운로드 · TLS 1`)로 셉니다. 실패 분류 필터를 고르면 카드·업데이트 팝업의 `다음에 해볼 일`이 그 분류의 문장을 먼저 쓰고, 남은 `그 밖의 실패`에도 전용 `update_next_other`가 붙습니다. 이미 선택된 분류 칩을 다시 누르면 `전체`로 해제되고, `[되돌리기]` 확인 창은 화면 재생성 뒤에도(`undoDialogKind` · `canUndo`) 다시 뜨며 닫힘 훅(`dialogDismissHook`)이 기억을 지웁니다. `[기록 요약]` 바로가기가 각 기록 블록의 5건 접기도 펼치고, 감사에서 `categoryCountsLine` 모르는 결과 코드 창 · `filterShortcutLabel` 비분류 라벨 · 다운로드 undo 빈기록 판정을 고쳤습니다. 자세한 내용은 [v1.3.22 릴리스 노트](docs/releases/v1.3.22.md).
- **확인·다운로드 필터 pref 정리 · 확인 기록 10건 6건 이상 5건 접힘 + `[자세히 보기]` · 다운로드 실패 줄 `HTTP 503 (HTTP 5xx)` · TLS `보안 연결 실패` 통일 · `[기록 요약]` 분류 바로가기 버튼(최대 2개, 전체 ≤6버튼) · 감사 수정 (v1.3.21)** — 시작 시 `cleanUpdateFilterPrefs`가 확인(`update_history_filter`)·다운로드(`update_download_history_filter`) 필터의 앞뒤 공백 값을 1회 이전(`migrateStoredFilter`)하고 손상·비문자열·미지 값은 지웁니다. 확인 기록은 필터 결과가 6건 이상이면 최신 5건만 접어 `[자세히 보기]`/`[접기]`(`update_history_open`)로 최대 10건을 펼치고, HTTP 5xx 실패는 `HTTP 503 (HTTP 5xx)`처럼 상태 코드와 분류를 함께 적으며 TLS 실패는 줄 라벨·상세 제목 모두 `보안 연결 실패`입니다. `[기록 요약]`의 실패 분류 건수는 `확인 · HTTP 5xx 1` / `다운로드 · HTTP 5xx 1` 바로가기 버튼(최대 2개, 세로 버튼 열 6개 이하)으로 카드 필터를 켜고 기록 영역을 펼칩니다. 감사에서 `lastDownloadLine` 120자 선클립 분류 오류 · `isNewestFailure` SHA 앞부분 비교 누락 · 다운로드 필터 길이 상한 누락을 고쳤습니다. 자세한 내용은 [v1.3.21 릴리스 노트](docs/releases/v1.3.21.md).
- **확인 기록 실패 분류 필터 칩 · 지운 기록 1회 `[되돌리기]` · HTTP 5xx·TLS 전용 다음 행동 · 다운로드 10건 5건 접힘 · 세 다이얼로그 `GlassDialogBox` + `dialogBoxCapPx` (v1.3.20)** — 확인 기록 필터에 `HTTP 403` · `HTTP 5xx` · `시간 초과` · `오프라인` · `그 밖의 실패` 분류 칩(건수 배지, `effectiveFilter`, 0건 고아 칩 없음)이 붙고 `[진단 공유]` 머리말에 `확인 실패 분류: …`, `[기록 요약]`에 필터 상태·실패 분류 줄이 추가됩니다. `[기록 비우기]` 직후 `[되돌리기]` 확인 창이 지운 기록을 한 번만 복원하고, HTTP 5xx·TLS 실패에는 전용 다음 행동과 5xx 상세 제목(`다운로드 실패 상세 · HTTP 5xx`)이 붙습니다. 다운로드 기록 10건은 최신 5건만 접어 보여 주고 `[자세히 보기]`로 펼치며, 다운로드 상세·설치 차단·업데이트 팝업이 `[기록 요약]`과 같은 화면 85% 예산 + `dialogBoxCapPx` 바닥값 스크롤을 씁니다. 자세한 내용: [docs/releases/v1.3.20.md](docs/releases/v1.3.20.md)
- **설치 직전 호환성 검사 아카이브 1회 읽기 공유 · 기록 10건 · 확인 기록 필터 재시작 유지 · `[진단 공유]` 실패 분류별 건수·성공률 추세 · 빈 기록 고아 칩 방지 · `[기록 요약]` 스크롤 상한 (v1.3.19)** — `installCompatibility`가 `getPackageArchiveInfo`를 두 번 읽던 것을 `readPendingArchive` 1회 결과와 `InstallArchiveCache`로 공유합니다. 확인·다운로드 기록은 최신 10건(JSON 16,384자, 넘치면 오래된 것부터 버림)을 보관하고 기존 3·5건 기록은 그대로 읽습니다. 확인 기록 필터는 `update_history_filter` 키로 재시작 후에도 유지하고(구 `update_check_history_filter`는 1회 이전) `[기록 비우기]`가 `전체`로 되돌립니다. `[진단 공유]` 머리말 둘째 줄에 `다운로드 실패 분류: … · 성공률 추세 …`가 붙고, 0건 분류 칩은 그리지 않으며, `[기록 요약]`은 화면 높이 85% 안에서 본문이 스크롤합니다. 자세한 내용: [docs/releases/v1.3.19.md](docs/releases/v1.3.19.md)
- **HTTP 5xx·그 밖의 실패 필터 칩·`[기록 요약]` 성공률 추세 줄·지우기 바로가기·최근 4초 창 남은 시간·대기 APK 1회 읽기 + 메타 캐시 (v1.3.18)** — 다운로드 필터 칩을 `HTTP 5xx`·`그 밖의 실패`까지 9개로 넓혀 모든 실패가 정확히 한 분류에 속합니다. `[기록 요약]`에 확인·다운로드 성공률 추세 줄(`성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)`)과 기록이 있는 쪽만의 `[확인 기록 지우기]`/`[다운로드 기록 지우기]` 바로가기(건수 확인 창)가 붙고, 남은 시간은 최근 4초 평균 속도(`EtaWindow`)로 계산해 멈추면 늘어납니다. 대기 APK의 서명 지문·상태·매니페스트 메타는 `getPackageArchiveInfo` 1회 결과를 공유하고 경로·크기·수정 시각으로 캐시(`PendingMetaCache`)합니다. 자세한 변경점: [CHANGELOG.md](CHANGELOG.md) · [v1.3.18 릴리스 노트](docs/releases/v1.3.18.md)
- **실패 분류별 다운로드 필터 칩·최근 실패만 `[다시 다운로드]`·기록 화면 상태 백업·성공 상세 서명 키 줄·서명 캐시 (v1.3.17)** — 다운로드 기록의 필터 칩을 `HTTP 403`·`시간 초과`·`체크섬 불일치`·`체크섬 파일 손상`·`저장 공간 부족` 실패 분류로 넓히고(0건인 분류는 숨김, 사라진 분류 필터는 `전체`로 복귀), 선택한 필터만으로 통계·건수를 다시 계산합니다. `[다시 다운로드]`는 가장 최근 실패 기록에만 붙고, 화면 상태 백업 JSON에 `update_records_open`·`update_download_history_filter`가 들어갑니다(38키). 성공 상세에는 `대기 APK 서명 키 · 408e290b…fd239d · 일치` 줄이 붙고 서명 지문·상태를 경로·크기·수정 시각으로 캐시합니다. 자세한 변경점: [CHANGELOG.md](CHANGELOG.md) · [v1.3.17 릴리스 노트](docs/releases/v1.3.17.md)
- **평균 속도 남은 시간 · `.sha256` 자산 손상 원인 · 다운로드 건수·필터 칩 · 기록 압축 · `[파일 지우기]` 확인 창 · 통합 `[기록 요약]` (v1.3.16)** — `Content-Length`를 아는 다운로드가 1초를 넘기면 진행 줄에 `남은 시간 약 3초`를 붙이고(1초 미만·완료·chunked·1시간 초과 생략), 체크섬 파일 자체가 손상되면 `체크섬 파일 손상 · 원인: …`으로 따로 기록합니다. 다운로드 기록에 `성공 1 · 취소 1 · 실패 1 · …` 건수 줄과 `전체 N · 성공 N · 실패 N` 필터 칩을 두고, 확인·다운로드 기록이 둘 다 3건 이상이면 `확인 N건(성공률 P%) · 다운로드 N건(성공률 P%)` 한 줄과 `[기록 펼치기]`/`[기록 접기]`로 접습니다. `[파일 지우기]`는 파일명·십진 크기·SHA-256 앞 12자를 보여 주는 확인 창을 먼저 띄우고, `[기록 요약]` 다이얼로그에서 `[복사]`·`[공유]`를 제공합니다. 대기 APK 읽기는 전부 NOFOLLOW로 제한하고 SHA-256을 캐시합니다. 자세한 변경점은 [CHANGELOG.md](CHANGELOG.md) · [v1.3.16 릴리스 노트](docs/releases/v1.3.16.md).
- **대기 APK 상세·`[파일 지우기]` · `API 다이제스트 불일치`/`체크섬 불일치` 구분 · chunked 십진 크기 · 정수 리터럴 감사 (v1.3.15)** — 검증까지 끝난 대기 APK가 남아 있으면 다운로드 기록의 성공 줄도 탭해 `다운로드 성공 상세`(파일 이름 · 십진 크기 · SHA-256 앞부분)를 열고, 대기 카드와 상세 다이얼로그의 `[파일 지우기]`로 대기 파일을 지웁니다(심볼릭 링크는 링크만 삭제, 디렉터리는 보존 · 다운로드 중에는 거부). API 다이제스트와 `.sha256` 파일이 다르면 `API 다이제스트 불일치`(`API 다이제스트 … · 체크섬 …`), 받은 파일이 다르면 `체크섬 불일치`(`SHA 기대 … · 실제 …`)로 구분하고, `Content-Length` 없는 chunked 다운로드는 `0%` 대신 받은 크기(십진 `KB`/`MB`, 시작 `0 B`)를 보여 줍니다. `DownloadHistory.wholeElapsed`는 지수 표기(`1e3`)·소수·문자열을 거부하고 빈 시각 줄을 막습니다. 자세한 변경점은 [CHANGELOG.md](CHANGELOG.md) · [v1.3.15 릴리스 노트](docs/releases/v1.3.15.md).
- **다운로드 통계 한 줄 · 실패 상세 `[복사]`·길게 눌러 복사 · 긴 사유 `ScrollView` · `SHA 기대 … · 실제 …` 요약 · 잠금 감사 (v1.3.14)** — 다운로드 기록 제목 아래 최근 3건의 성공률과 평균 소요 `ms`를 한 줄(`최근 3건 중 성공 1건 (33%) · 평균 189 ms`)로 보여 주고 진단 보고서에도 싣습니다. 실패 상세 다이얼로그에 `[복사]` 버튼(토스트로 정직한 성공·빈값·실패 안내)을, 실패 줄에는 길게 눌러 복사(TalkBack `길게 눌러 상세를 복사합니다`)를 붙이고, 긴 사유(200자)는 높이 제한 `ScrollView`에서 스크롤해 360 dp·1.15×에서도 버튼이 화면 밖으로 밀리지 않습니다. 체크섬 실패에는 `SHA 기대 01234567… · 실제 fedcba98…` 앞부분 요약을 표시하고, 저장 공간 부족 실패의 제목은 결과 코드로 `저장 공간 부족`을 붙입니다. 감사 수정: `UPDATE_CANCEL_LOCK`(취소·시작·완료·전달), `UPDATE_DOWNLOAD_HISTORY_LOCK`(워커 기록 추가 vs `[기록 비우기]`), 워커 `finally` 참조 정리. 자세한 변경점은 [CHANGELOG.md](CHANGELOG.md) · [v1.3.14 릴리스 노트](docs/releases/v1.3.14.md).
- **다운로드 실패 상세 다이얼로그 · `[다시 다운로드]` · 소요 ms · TalkBack 진행 라이브 안내 (v1.3.13)** — 실패한 다운로드 기록 줄(48 dp · TalkBack)을 탭하면 토큰 마스킹된 전체 사유(최대 200자) · 시각 · 단조 시계(`System.nanoTime()`)로 잰 소요 `ms` · 다음 행동을 담은 `다운로드 실패 상세` 다이얼로그가 열리고, 다시 시도할 수 있는 실패(`sha` · 오프라인 · 시간 초과 · 5xx/408/429 · 일반)에는 `[다시 다운로드]` 바로가기(`[업데이트 설치]`와 같은 재확인 → 다운로드 경로)를 붙입니다. 진행 줄은 계속 polite 라이브 리전이되 낭독은 10% / 1 MB 버킷이 바뀔 때만(재시도 · 검증 · 취소는 즉시) 일어나고, 재시도할 때 진행 막대를 0%로 초기화하며 `다시 시도 1/2` 안내를 유지합니다. 감사 수정: 진행 줄 첫 구간 스로틀 누수 · 검증 문구 낭독 누락 · 이전 워커 `finally` 취소 요청 경합 · 다운로드 완료 시각 단일 `finishedAt`. 자세한 변경점은 [CHANGELOG.md](CHANGELOG.md) · [v1.3.13 릴리스 노트](docs/releases/v1.3.13.md).
- **아코디언 도움말 ⓘ 아이콘 · 헤더 전체 탭 · 가로 진행 막대 · 다운로드 기록 최근 3건 (v1.3.12)** — 섹션/아코디언 헤더의 맨 글자 `?`를 둥근 선형 `ⓘ` 아이콘(열면 `×` + 강조 원 배경)으로 바꾸고, 제목·빈 공간·`>`/`▾` 화살표를 포함한 헤더 행 전체(48 dp)를 탭해 섹션을 펼치고 접습니다. 업데이트 APK를 내려받는 동안 진행 줄 아래에 순수 단색 가로 진행 막대(`ProgressBar`)가 0~100%로 차며(총량을 모르면 흐르는 막대, 취소·완료·실패 시 숨김), 최근 다운로드 결과 3건(성공·취소·실패 · 시각 · 파일 · 사유)이 `DownloadHistory`로 기록되어 카드와 진단 보고서에 표시되고 `[기록 비우기]`로 지웁니다. 감사 수정: 늦은 취소 시 설치 화면 미오픈(`CANCEL_TOO_LATE`)·전달 중 취소 무시, 취소 중 재시도 문구 덮어쓰기 차단, `Bearer ******` 레거시 마스킹 정규화. 자세한 변경점은 [CHANGELOG.md](CHANGELOG.md) · [v1.3.12 릴리스 노트](docs/releases/v1.3.12.md).
- **다운로드 진행률(%) 표시 · 필터별 통계 한 줄 · 진단 보고서 확장(마지막 다운로드 결과·필터 통계·접힘 상태) · 감사 수정 (v1.3.11)** — 업데이트 APK 다운로드 중 진행 줄이 `내려받는 중 45% · 273 KB / 606 KB`처럼 `Content-Length` 기준 퍼센트와 십진 크기를 보여 주고(총량이 없으면 받은 바이트만), 재시도하면 `다시 시도 1/2 · 내려받는 중 …`으로 이어집니다. 카드·팝업·진단 보고서에 선택한 필터의 `성공률 67% · 평균 412 ms` 한 줄이 붙고, 진단 보고서에 마지막 다운로드 결과·필터 통계·접힘 상태가 추가됐습니다. 팝업 확인 기록은 3건 이상일 때 최신 1건으로 접히며 펼칠 수 있습니다. 감사 수정: 워커 시작 전 [다운로드 취소] 유실 경합, 재시도·검증 콜백의 재생성 전 화면 전달 경합, 취소 중 재렌더·늦은 진행 콜백의 퍼센트 복원, 기록 비우기 뒤 접힘 상태 잔존. 자세한 변경점은 [CHANGELOG.md](CHANGELOG.md) · [v1.3.11 릴리스 노트](docs/releases/v1.3.11.md).
- **화면 상태 백업/복원 JSON · 다운로드 3분 전체 예산 · 토큰 마스킹 · `시간 초과 (16초 예산)` 라벨 · [진단 공유] 템플릿 (v1.3.10)** — 설정 맨 아래 카드에서 아코디언 17개 섹션의 펼침·도움말 상태(`open.*`/`help.*`)와 팝업 확인 기록 접기·필터 선택을 JSON으로 복사하고 붙여넣어 복원합니다(`PrefsBackup`, `{"app":"PadFont","schema":1,"prefs":{…}}`, 알 수 없는 키·잘못된 타입은 폐기). 다운로드에는 `DOWNLOAD_TOTAL_MS`(3분) 전체 예산을 두어 재시도·리다이렉트 홉·본문 읽기가 모두 마감 안에서 멈추고, 실패 사유는 `maskTokens`로 GitHub 토큰·`Authorization` 헤더·URL 자격 증명·비밀 쿼리 파라미터를 가립니다. 시간 초과 사유는 `시간 초과 (16초 예산)`, [진단 공유]는 `PadFont v1.3.10 진단` 제목과 `필터 선택: … · 확인 요약: …` 머리말을 씁니다. 빈 기록 렌더가 복원한 필터를 지우던 버그와 4자 미만 헤더 자격 증명 누수를 수정했습니다. 자세한 변경점은 [CHANGELOG.md](CHANGELOG.md) · [v1.3.10 릴리스 노트](docs/releases/v1.3.10.md).
- **업데이트 확인 기록 5건 · 건수 배지 필터 칩(전체 5 · 성공 3 · 실패 2) · 최근 성공률 1줄 · 소요 시간(ms) · 다운로드 재시도 안내("다시 시도 1/2")와 [다운로드 취소] · 팝업 "확인 기록 자세히" + [진단 공유]·[기록 비우기] (v1.3.9)** — 최근 확인 기록을 5건으로 늘려 각 줄에 걸린 시간(ms)을 보여 주고, 카드에 전체/성공/실패 필터 칩(건수 포함)과 최근 5건 성공률 한 줄을 추가했습니다. 다운로드가 다시 시도할 때는 "다시 시도 1/2"를 표시하고 [다운로드 취소]가 작업 스레드를 인터럽트해 남은 `.part` 없이 바로 멈춥니다. 업데이트 팝업에는 접이식 "확인 기록 자세히" 아래 [진단 공유]·[기록 비우기] 확인 창이 들어갔고, HTTP 상태 단어 경계 분류·시계 뺄셈 오버플로 방지·`Error` 시 `.part` 정리·리다이렉트 연결 누수 방지 감사 수정을 포함했습니다. 자세한 변경점은 [CHANGELOG.md](CHANGELOG.md) · [v1.3.9 릴리스 노트](docs/releases/v1.3.9.md).
- **업데이트 확인 16초 시간 예산(`UpdateCheck.TOTAL_MS`) · 다운로드 3회 재시도(800/1,600 ms)·`.part` 정리 · 엄격 `.sha256` 줄 파서·API `digest` 검증(`reconcileSha`) · ENOSPC 즉시 중단 안내 · 업데이트 상태 TalkBack 낭독 (v1.3.8)** — 업데이트 확인 한 번(API 시도 + 웹 폴백)을 16초 안으로 묶어 홉마다 남은 예산만큼만 기다리고(`setConnectTimeout(0)` 무한 대기 차단), APK 다운로드는 일시적 오류에 최대 3회 재시도(800/1,600 ms)하며 `.part` 임시 파일을 안전하게 지웁니다. 저장공간이 부족하면(ENOSPC) 재시도 없이 바로 멈추고 전용 문구(`update_download_space`)를 보여 주며, `.sha256` 파일은 줄 형식만 엄격히 받아 다른 해시 2개·파일명 속 해시·65자리 hex를 거부하고 API `digest`와 불일치하면 설치를 막습니다. 자세한 변경점은 [CHANGELOG.md](CHANGELOG.md) · [v1.3.8 릴리스 노트](docs/releases/v1.3.8.md).
- **업데이트 팝업 확인 기록 3줄·`[진단 복사]` · 실패별 다음 행동 콜아웃 · 정규 태그(`canonicalReleaseTag`) · 아코디언 고아 pref 정리(`AccordionPrefs`) · `snapshotPrefs` (v1.3.7)** — 업데이트 팝업에도 최근 확인 기록(요약 1줄 + 3줄)·`[진단 복사]`(성공/실패 토스트 구분)를 넣고, 마지막 확인이 실패면 오프라인·HTTP 403·시간 초과에 한해 다음에 해볼 일을 경고 콜아웃으로 안내합니다. `AppUpdater.canonicalReleaseTag`로 `fallbackRelease`·`releaseDownloadPath`가 정규 소문자 `v<버전>` 태그만 쓰고, 실패 뒤 묵은 최신 버전 문구 대신 분류된 실패 사유(빈 값은 "알 수 없는 오류")를 표시합니다. `AccordionPrefs` 화이트리스트(17개 섹션)로 `open.*`/`help.*` 고아·손상 pref를 시작 시 지우고 모든 pref 읽기를 `snapshotPrefs`로 감쌌습니다. 자세한 변경점은 [CHANGELOG.md](CHANGELOG.md) · [v1.3.7 릴리스 노트](docs/releases/v1.3.7.md).
- **확인 기록 비우기·실패 사유 분류·업데이트 진단 복사/공유 (`UpdateHistory`) · 다른 버전 자산 폴백 제거 · JSON 깊이 제한 (v1.3.6)** — 최근 확인 기록 3줄에 건수 안내 확인 창을 거치는 `[기록 비우기]`(마지막 결과·대기 APK 유지), 실패 사유 분류(`HTTP 403` → 오프라인 → 시간 초과 → TLS → 형식 오류 → 차단, `HTTP 403 / timed out`은 `HTTP 403` 우선) 6개 언어, `[진단 복사]`(성공/실패 토스트 구분)·`[진단 공유]`(`ACTION_SEND`, 새 권한 0, 실패 시 클립보드 폴백). 감사 수정: `parseLatestRelease` 다른 버전 자산 폴백 제거, `sha512:` 다이제스트 오인, 깊은 JSON `StackOverflowError`(`MAX_DEPTH` 64), `UpdateHistory` 시각 상한 `MAX_AT_MS`(2100년, `1e300` 거부), `startCheck` 실패 경로 prefs 예외 시 확인 슬롯 잠금 방지.
- **업데이트 팝업 릴리스 페이지 2줄 버튼 · 업데이트 확인 기록 3줄(`UpdateHistory`) · 비교 입력 80 코드포인트 필터(`filterInsert`) · 릴리스 경로 자산 바인딩(`releaseDownloadPath`) · 타입 안전 pref(`getAll()` `instanceof`) (v1.3.5)** — 업데이트 팝업에도 카드와 같은 검증된 릴리스 페이지 버튼(`[릴리스 페이지 열기]` 단독 줄 + `[주소 복사]`·`[공유]` 둘째 줄)을 넣고, 최근 확인 결과 3건(성공/실패 · 시각 · 정제한 사유)을 설정 카드에 표시합니다. 내 문장 비교 입력 칸은 `InputFilter`로 80 코드포인트를 넘는 입력·붙여넣기를 잘라내고 서로게이트 쌍을 자르지 않으며 상한 안내(`compare_limit_note`)를 보여 줍니다. github.com 다운로드 경로는 `<tag>/PadFont-<ver>.apk[.sha256]` 두 세그먼트만, `api.github.com`은 이 저장소 `releases` 경로만 허용하고, 모든 pref 읽기는 `getAll()` `instanceof`로 타입 안전하게 바꿨습니다. 감사 수정: 원격 오류 문구 정제(`Diagnostics.clip`), 팝업 펼침 상태 버전 위생(`update_notes_version`/`update_sha_apk`), 입력 80자와 미리보기 불일치.
- **자산 크기 상한·클립보드 정직성·토글 위생 · 600 dp 1열 버튼·적용 확인 미리보기 · PickedCache/롤백/부팅 훅 원자 교체 · C.10 OTA 체크리스트 (v1.3.4)** — `AppUpdater.isValidAssetSize`/`cleanAssetSize`가 0·음수·`1e30`·상한 초과 자산 크기를 0(알 수 없음)으로 정리해 가짜 `TB` 크기를 막고, `copyToClipboard`가 boolean을 반환해 7개 복사/대체 경로가 성공·실패 토스트(`copy_failed_toast` 6개 언어)를 구분합니다. 새 버전·검증된 대기 SHA가 없을 때 `update_notes_open`/`update_sha_open` 펼침 상태를 정리하고, 600 dp에서 1.15× 글꼴에 줄바꿈되던 적용 범위 3버튼·복구 2버튼·가이드 링크 2열을 전체 폭 1열(`Views.buttonColumn`)로 바꿨습니다. 적용 확인 문장이 미리보기 글꼴 크기(12~40 sp)를 따르고 `ScrollView`로 감싸며, 홈 미리보기·비교 패널 TalkBack 낭독에 글꼴 크기를 포함합니다. 감사 수정: 최근 선택 폰트 캐시의 손상/불일치 파일 삭제와 선호값 타입 방어(`PickedCache`), 짝 없는 UTF-16 서로게이트 제거, `compare_desc`의 낡은 18sp 문구 정정, `font.sh` 부팅 훅 PID 임시 파일(`$POST_FS.new.$$`), 롤백의 제자리 `cp`를 `.tmp`→`mv` 원자 교체로, OPD2515 C.10 OTA 체크리스트 6개 언어 보완.
- **업데이트 팝업 접기/펼치기·서명 지문·대기 APK 메타데이터 · 카드 버튼 2줄 분리 · SHA-256 접이식 · 교차 감사 패치 (v1.3.3)** — 업데이트 팝업(`showUpdateDialog`)도 카드와 같은 릴리스 노트 접기/펼치기(`update_notes_open` 공유)와 설치된 앱·대기 APK 서명 키 지문, 대기 APK 메타데이터(`PendingMeta`: versionName·versionCode·minSdk·십진 크기)를 표시하고 내용을 `ScrollView`에 담았습니다. 업데이트 카드는 `[릴리스 페이지 열기]`를 단독 줄, `[주소 복사]`·`[공유]`(`copyReleasePage`/`shareReleasePage`, 실행 전 `isAllowedReleasePageUrl` 재확인)를 둘째 줄로 분리해 600 dp/360 dp에서 라벨이 잘리지 않게 하고, 대기 APK의 64-hex SHA-256은 `[SHA-256 전문 보기]`/`[접기]`(`update_sha_open`)로 펼칩니다. 교차 감사 패치: `AppUpdater.isSha256Hex`(64-hex만 인정 — 지문·대기 SHA 검증), `buildNotes`의 `#` 제거 단일 인덱스 스캔(200,000개 `#` 선형 처리), `LiquidGlassTabBarModel.boundaryHapticDue` 시계 역행 선검사(`nowMs < lastTickMs`), 설치 서명 지문 프로세스 캐시(성공한 값만), `fetchLatestTag` 첫 URL 정책 검사. 감사 수정: 펼친 `notesFull`이 줄마다 140자에서 잘리던 문제와 4,000자 상한 조기 종료, 팝업 스크롤 누락, `loadUpdateState`의 저장된 대기 APK 파일 이름 미검증(`safeApkName`).
- **`font.sh` 상태 파일 동시성(`status.tmp.$$`) · 청크 쓰기 실패 정리 · 업데이트 카드 릴리스 노트 접기/펼치기 + 서명 지문 요약 · 다운로드 호스트 정확 일치 (`AppUpdater`, `MainActivity`, `FontRepository`, `font.sh`) (v1.3.2)** — 부팅 훅과 앱이 동시에 `font.sh`를 실행해도 공유 `status.tmp`를 덮거나 rename하지 않도록 PID별 임시 파일(`status.tmp.$$`)로 상태를 쓰고, 실패 시 자기 PID 파일만 지웁니다. `writeFileChunked` 중간 청크 실패 시 부분 파일(`.new` 포함)을 즉시 삭제하며 `restoreScript`/`failAndRollback`이 남은 `status.tmp.*`도 정리합니다. 업데이트 카드는 새 버전의 릴리스 노트를 6줄 요약으로 접고 `[릴리스 노트 더 보기]`/`[접기]`로 펼치며(`update_notes_open` 상태 유지), 설치된 앱과 대기 APK의 서명 키 지문을 앞 8…뒤 6자(`408e290b…fd239d`)로 표시합니다. `AppUpdater` 다운로드 자산 호스트를 `objects.githubusercontent.com`·`release-assets.githubusercontent.com` 정확 일치로 축소하고 `DOWNLOAD_URL_MAX = 2048`로 실제 GitHub 302 서명 `Location`을 통과시켰습니다. `Lang.format` 단일 패스 점검(인자 재치환 차단)과 업데이트 확인 런타임 예외 시 실패 시각·`last_ok=false`·사유 기록을 추가했습니다.
- **숫자 칸 입력 초안 보존(Draft) · 교차 감사 패치(탭 바 이중 햅틱·업데이트 URL 경로/5홉 리다이렉트·`formatBytes`) · 감사 수정(`font.sh` 원자 쓰기 가드·첫 적용 반쪽 커밋·이모지 이름 절단·저장값 `-0`/`-000` 거부) (v1.3.1)** — 미리보기 글꼴 크기(12~40 sp)와 투명도 % 칸이 입력 중인 글자(빈 칸·범위 밖·`-0`)를 `GlassLevel.Draft`/`PreviewSize.Draft`로 보관해 onPause·재생성·언어/테마 전환·페이지 다시 그리기 뒤에도 입력 중 글자와 인라인 오류를 복원합니다(복원 시 적용 콜백 미호출). 드래그 시작 첫 MOVE의 이중 햅틱을 `wasDragging` 가드로 막고 45 ms 스로틀을 `boundaryHapticDue`로 옮겼으며, 업데이트 확인·다운로드·릴리스 페이지·태그 Location을 이 저장소 GitHub 경로로 한정하고 웹 대체 경로가 중간 리다이렉트를 최대 5홉 추적하며 512 KB 넘는 HTML에서도 태그를 읽습니다. 업데이트 카드/팝업에 십진 `APK 크기: 1.00 MB` 캡션을 추가했습니다.
- **미리보기 글꼴 크기(12~40 sp) · API 확인 요청 수동 5홉 리다이렉트 검증 · 감사 수정 (v1.3.0)** — 설정 탭의 **미리보기 글꼴 크기** 칸(12~40 sp, 기본 22 sp)으로 홈의 큰 미리보기와 내 문장 비교 두 패널의 글자 크기를 함께 바꿉니다. 투명도 칸과 같은 숫자 규칙(숫자 탭 → 키패드 직접 편집, `[−]`/`[+]` 1 sp 스텝, `[고르기]` 12~40 `NumberPicker` 휠, 슬라이더, 범위 밖 즉시 인라인 오류 + 토스트·적용 차단)을 그대로 씁니다. 업데이트 확인 API 요청도 플랫폼 자동 리다이렉트 대신 다운로드와 같은 수동 5홉 리다이렉트로 매 홉을 `isAllowedCheckUrl`(https `api.github.com` 이 저장소 경로만)로 검증합니다. 감사 수정: 탭 드래그가 같은 칸 안에서도 경계 햅틱을 울리던 문제(`crossedBoundary`), protocol-relative·다른 저장소 태그 `Location` 통과(`isAllowedTagLocation`), 저장 삭제 복원이 남기던 `/data/adb/padfont/prev` 스냅숏(최대 48 MB), 실패한 폰트 선택이 이전 미리보기를 지우던 문제, 시작 시 `picked-font.ttf.tmp` 정리, 표시 이름·메타 제어/양방향 문자 정제.
- **숫자 입력 통일 · 범위 초과 명시 오류 · 업데이트 카드 릴리스 페이지/설치 요약 · 최근 선택 폰트 미리보기 (v1.2.9)** — 하단 바/카드 투명도 칸의 숫자를 탭해 숫자 키패드로 직접 편집(`[−]`/`[+]` 1% 스텝, `[고르기]` 0~100 `NumberPicker` 휠 포함)하고, 13월·32일처럼 허용 범위를 벗어나거나 비숫자·빈 값이면 조용히 바꾸지 않고 **"잘못된 값입니다 (허용 범위: 0~100%)."** 인라인 오류(polite 라이브 리전) + 토스트로 알려 준 뒤 적용·저장을 막습니다. 업데이트 카드에 검증된 릴리스 페이지 열기와 설치 대기 중인 APK의 SHA-256(앞 12자)·서명 일치 요약을 표시합니다. 최근에 고른 폰트의 미리보기(`picked-font.ttf` 원자적 사본 + 표시 이름)는 앱을 다시 열어도 유지되고, `font.sh`는 `.new`에 쓴 뒤 한 번에 rename합니다(제자리 truncate 금지). 가이드 6개 언어에 OPD2515 17.0.2.300(CN01) OTA 후 임시 루팅·폰트 마운트 재확인 한 줄을 추가했습니다.
- **상태 유지 · 큰 글꼴 히어로 자동 축소 · 경계 틱 햅틱 · 보안/롤백 감사 (v1.2.8)** — `?` 도움말 열림 상태를 `help.<key>`에 저장하고 회전·다크모드 전환·항목 재확인·언어 변경·재생성 뒤에도 그대로 복원합니다. `ScrollAnchor` 섹션 앵커(`anchorIndex`/`anchorOffset`, `onSaveInstanceState`)로 보던 섹션이 화면 맨 위에 남습니다. 34 sp 히어로는 `HeroFit`으로 큰 글꼴(1.3~2.0×)에서 44.2 sp 상한·28 sp 하한으로 자동 축소되고, TalkBack 순서(제목 → `?` → 도움말 → 패널)와 장식 뷰 숨김을 명시했습니다. 크리스탈 유리 탭바는 유지하면서 드래그 경계 `CLOCK_TICK` 햅틱(45 ms)과 선택 알약 알파 하한(라이트 26 / 다크 51)을 조정했습니다. `AppUpdater` 다운로드 리다이렉트 호스트 검증(`isAllowedDownloadUrl`), `Diagnostics` FORMAT 규칙, `Guide.isWebUrl`, 폰트 롤백 스냅숏·온디바이스 확인을 수정했습니다.
- **전체 반투명 크리스탈 유리 탭바 · Nothing OS/애플 설정 전면 리디자인 (v1.2.7)** — 서리 블러 0 % · 불투명 반전 알약 0 %: 바깥 캡슐 라이트 흰빛 0.22~0.35 / 다크 0.08~0.14, 선택 알약 라이트 `rgba(0,0,0,0.09~0.14)` / 다크 `rgba(255,255,255,0.18~0.26)`, 1.5/1.25 dp 스펙큘러 림 + 상단 렌즈, 선택 글자 `#111111`/`#FFFFFF`, 1.07× 확대 · 스프링 스냅 · 햅틱. 홈은 34 sp 볼드 히어로 + 22 sp 큰 샘플 문장 미리보기 + 핵심 캡슐 CTA 1개(`폰트 고르기`/`폰트 적용`) + 1 dp 구분선 행 · 접이식 아코디언 · `?` 도움말로 정리했고(기능 100 % 보존), 설정·가이드도 구분선 아코디언으로 수납했습니다. 참고 스킬 5종 점검에서 공용 `RootRunner.failureDetail` 진단 문자열 정제 누락을 새 `Diagnostics`로 수정했습니다.
- **앱 내 업데이트** — 설정 탭에서 GitHub 정식 최신 릴리스를 확인(앱 실행 시 하루 1회 자동 + 수동 확인)하고, 새 버전 Liquid Glass 팝업에서 `[업데이트]`를 누르면 APK를 내려받아 **SHA-256 검증** 후 시스템 설치 화면으로 이어 줍니다.
- **가이드 탭 (`GUIDE · 사용 설명서`)** — 실기기 검증 완료 표시, 준비물 바로가기 버튼(공식 페이지를 브라우저로 엶), 6단계 따라 하기, PowerShell·CMD 명령어 복사 버튼, FAQ를 6개 언어로 제공합니다.
- **Windows 원클릭 설치 스크립트 (`tools/setup-windows.ps1`)** — ADB 자동 설치, KernelSU v3.3.1 · Shizuku · Shark-en · PadFont 자동 다운로드·설치, 실패 시 Google Play 열기, 마지막 `PASS / FAIL / SKIP / UNKNOWN` 점검표. 출력은 6개 언어(`ko`/`en`/`zh`/`ja`/`ru`/`th`).
- **앱 아이콘 5종** — 앰버(기본) · 코발트 · 세이지 · 티타늄 · 버건디. `ICON · 앱 아이콘` 카드에서 누르면 런처 아이콘과 앱 안 상단 헤더 로고가 함께 바뀝니다.
- **테마 자동(시스템)** — 다크(기본) · 라이트 외에 기기의 다크 모드 설정을 따라가는 자동이 있습니다.
- **네이티브 리퀴드 글래스 탭 바 · leem0gi 공식 9가지 · 문장 비교 → 적용 확인 (v1.2.6)** — 하단 탭 막대를 드래그 가능한 네이티브 캡슐 바(`LiquidGlassTabBar`)로 바꿨습니다(28/4/24dp 동심원, 잡기 1.05배, 스프링 스냅, 3단계 폴백, 그라데이션 0%). 동심원 모서리(카드 24/16→8dp, 대화상자 24/16→8dp)·그림자 2단계·강조색은 핵심 CTA 한 곳만·아이콘 1세트 통일, 여백은 8·16·24dp만·같은 묶음 8dp/묶음 사이 24dp·왼쪽 시작선 통일·터치 영역 48dp·인접 버튼 8dp 간격을 코드 토큰(`UiSpec`)과 테스트로 고정했습니다. 내 문장 비교를 **폰트 적용 확인 대화상자**에 연결해 문장·cmap 누락 요약·**누락 문자 분류 보기**(한글 음절/자모/라틴/숫자/통화·단위/화살표/문장부호/CJK/이모지/기타)를 보여 줍니다. 복구 상태에 부팅 훅 **헤더(`# PadFont: system font`)·실행 권한(chmod 755)** 검사와 **마지막 적용·복구 시각**(status 파일 mtime) 행을 추가했습니다. ColorOS 17 발굴(LiquidFont·FontMM): `OPSans-En` 영문 경로와 `font_fallback.xml`(DEPRECATED `fonts.xml` 대체) 감지 결과를 가이드에 표시하고, Play 스토어·Chrome·Gmail의 다운로드 가능 폰트(FontsProvider) 우회를 경고합니다.
- **내 문장 비교 · 복구 상태 · 엄격 파서 감사 (v1.2.5)** — 폰트 적용 전 한 줄 문장을 기본 글꼴과 선택한 폰트로 같은 크기(18sp) 비교합니다(받침·₩·℃·화살표·숫자·혼합 칩, cmap 누락 글자는 대체 글꼴 경고, 입력 미저장). 홈에 적용 전 백업·적용 후 복구 확인·부팅 훅 행 3개를 추가하고, 롤백 훅 보존(`FONT_KEEP_HOOK=1`)·AppUpdater 엄격 파서·안전한 자산 이름(`safeApkName`)을 수정했으며, 영문만 범위 한글 덮어쓰기 경고·접이식(아코디언) 설정·순수 `#FFFFFF`/`#000000` 배경을 반영했습니다.
- **자동 테마 전환 중 폰트 작업이 끊기던 문제 수정 (v1.2.4)** — `onConfigurationChanged`의 시스템 다크/라이트 전환 재생성이 `busy`(적용·복구·재적용·소프트 리부팅)·`checkingItem`(준비 항목 재확인) 중에도 실행돼 작업 화면이 파괴되고 결과가 버려지던 문제를, 작업 중에는 `pendingThemeRecreate`로 미루고 작업 종료 후 `render()`에서 한 번만 재생성하도록 고쳤습니다.
- **슬라이더 스크롤·오터치 수정 (v1.2.3)** — 투명도 슬라이더가 `ACTION_DOWN`에서 곧바로 터치를 가로채고 값을 바꾸던 것을 플랫폼 SeekBar와 같이 바꿨습니다: 가로 이동이 터치 슬롭을 넘을 때만 드래그 시작, 세로 스와이프는 페이지 스크롤에 양보, 드래그 없이 떼면 탭한 위치로 이동.
- **화이트·다크 순정 미니멀 배경 원복 (v1.2.2)** — v1.2.1의 색깔 그라데이션·광원 오브를 제거하고 라이트 모드는 오프화이트(`#F5F6F8`), 다크 모드는 딥 뉴트럴 다크(`#0E1014`) 단색 배경으로 되돌렸습니다. 하단 바 100% 투명 유리·분리 슬라이더·팝업 불투명 고정 등 v1.2.1 개선은 그대로 유지합니다.
- **100% 진짜 맑은 유리 · 하단 바/카드 투명도 분리 · 라이트 모드 대비 수정 (v1.2.1)** — 투명도 슬라이더를 하단 바(캡슐 바·선택 표시·도크 블러)와 카드(카드 표면) 두 개로 분리하고 업데이트 팝업·다이얼로그는 두 슬라이더에서 제외해 항상 또렷한 불투명 배경으로 고정합니다( 한쪽을 조절해도 다른 쪽은 그대로입니다(기본 하단 바 35%·카드 20%, 기존 v1.2 값은 하단 바로만 마이그레이션). 100%에서는 틴트·sheen·bounce·광택·도크 블러가 모두 사라져 뒤가 맑게 비치고 그림자는 유리 바깥에만 그립니다(`clipOutPath`). 앰비언트 그라데이션·광원 오브, 원형 손잡이 슬라이더(상단 우측 `XX%`), 라이트 모드 대비 강화(`op_text_muted`·`op_track`)를 추가했습니다.
- **실행 시 업데이트 팝업 ON/OFF · Liquid Glass 0~100% 슬라이더 (v1.2)** — 앱을 열 때마다 새 버전을 조용히 확인하고 있으면 바로 팝업으로 알려주며, 설정 → 앱 업데이트 카드의 "실행 시 업데이트 알림 팝업" 스위치로 끌 수 있습니다(끄면 자동 팝업 없이 수동 확인·일일 자동 확인만). 403·오프라인 같은 자동 확인 실패는 조용히 무시합니다. 3단계 투명도 버튼은 0~100% 슬라이더로 바뀌어 드래그 중 바로 반영·저장됩니다(0% 가장 진하고 불투명 ~ 100% 완전 투명, 기존 프리셋은 41%/23%/9%로 자동 변환). 유리 질감도 상단 sheen + 하단 bounce, 1dp 이하 내측 테두리, 5겹 그림자로 더 고급스럽게 다듬었습니다.
- **조용한 일일 자동 확인이 재생성 화면에서 busy 상태를 띄우던 문제 (v1.1.9)** — v1.1.8은 `startCheck()`가 `manual` 여부를 보기 전에 `updateChecking=true`와 설정 카드 재렌더를 먼저 실행해, 24시간이 지난 일일 자동 확인이 진행 중일 때 테마·언어 전환 등으로 화면이 재생성되면 새 설정 화면에 "업데이트를 확인하는 중…"이 나타나고 [지금 업데이트 확인]·[업데이트 설치] 버튼이 비활성화됐습니다. 이제 busy 상태는 수동 확인·확인 후 설치에만 적용되고(`AppUpdater.checkShowsBusy`), 조용한 자동 확인은 UI 상태를 건드리지 않고 단일 슬롯만 공유합니다(PadCTS `checkQuiet` 동등).
- **업데이트 확인 중 재생성 이어받기 (v1.1.8)** — 앱 내 [업데이트 확인]/[업데이트 설치] 확인이 진행 중일 때 테마·언어 전환 등으로 화면이 재생성되면, 예전에는 인스턴스 확인 워커가 종료되고 결과가 죽은 화면으로 가 busy 행·대화상자·"최신" 안내가 사라졌습니다. 이제 확인은 프로세스 공용 `UPDATE_CHECK`(`SingleFlight`)·`UPDATE_CHECK_WORKER`에서 실행되고 `adoptUpdateCheck()`가 busy 상태와 콜백을 이어받습니다. 조용한 일일 자동 확인은 이어받지 않습니다.
- **다운로드 중 화면 재생성 이어받기 · 좁은 창 버튼 정리 (v1.1.7)** — 앱 내 업데이트를 내려받는 중 시스템 다크 모드 전환 등으로 화면이 재생성돼도 프로세스 공용 다운로드 작업과 `SingleFlight`로 완료 콜백을 이어받아, 검증된 APK가 그대로 설치 화면으로 이어집니다. 좁은 창(360~480 dp)에서는 3열 Liquid Glass 투명도 버튼과 설치 차단 다이얼로그 버튼이 전체 폭 세로 배치로 바뀌어 러시아어·태국어 라벨이 두 줄로 접히지 않습니다.
- **좁은 창 6개 언어 레이아웃 · 설치 화면 직접 실행 (v1.1.6)** — 멀티윈도우/분할화면(360~480 dp)에서 5열 아이콘 라벨(태국어·일본어)·오른쪽 준비 상태 pill·글꼴 정보 칩 줄·가이드 링크 버튼이 잘리던 문제를 고쳤습니다: 560 dp 미만 아이콘 3열, 600 dp 미만 pill 아래 배치, 칩 `Views.chipFlow()` 줄바꿈, 가이드 링크 세로 배치. 설치 화면은 `resolveActivity()` 게이트 없이 `startActivity()`를 바로 실행하고 `ActivityNotFoundException`만 안내합니다.
- **6개 언어 지원** — 한국어 · English · 中文 · 日本語 · Русский · ไทย (기기 언어 자동 + 직접 선택).

버전: **v1.3.4** (정식 출시 · 자산 크기 상한 검증(`isValidAssetSize`/`cleanAssetSize`)·클립보드 복사 정직성(`copyToClipboard` boolean + `copy_failed_toast`)·`update_notes_open`/`update_sha_open` 선호값 위생·600 dp 1열 버튼(적용 범위·복구·가이드 링크)·적용 확인 미리보기 글꼴 크기+ScrollView·`PickedCache` 경계 정리·`font.sh` 부팅 훅 PID 임시 파일·롤백 `.tmp`→`mv` 원자 교체·C.10 OTA 체크리스트 ✔ v1.3.3의 업데이트 팝업 접기/펼치기·서명 지문·대기 APK 메타데이터(`PendingMeta`)·카드 버튼 2줄 분리(`[릴리스 페이지 열기]` / `[주소 복사]`·`[공유]`)·대기 APK SHA-256 접이식 토글 ✔ `isSha256Hex` 64-hex 검증·릴리스 노트 `#` 제거 선형화·`boundaryHapticDue` 시계 역행 오버플로 방지·설치 서명 지문 프로세스 캐시·`fetchLatestTag` 첫 홉 정책 검사·팝업 스크롤 ✔ 펼친 노트 140자 줄 절단 수정 · `font.sh` 상태 파일 동시성(`status.tmp.$$`)·청크 쓰기 실패 정리·업데이트 카드 릴리스 노트 접기/펼치기·서명 지문 요약·다운로드 호스트 정확 일치·실제 GitHub 302 Location 통과 · v1.3.1의 숫자 칸 입력 초안 보존·교차 감사 패치·`font.sh`/롤백 감사 수정 · 미리보기 글꼴 크기 12~40 sp · API 확인 요청 수동 5홉 리다이렉트 검증 · 보안/감사 수정 · 숫자 입력 통일·범위 초과 명시 오류·업데이트 카드 릴리스 페이지/설치 요약·최근 선택 폰트 미리보기 · 상태 유지 · 큰 글꼴 히어로 자동 축소 · 경계 틱 햅틱 · 보안/롤백 감사 · 전체 반투명 크리스탈 유리 탭 바 · Nothing OS/애플 설정 전면 리디자인 · Diagnostics 감사 · 네이티브 리퀴드 글래스 탭 바 · leem0gi 공식 9가지 · 문장 비교→적용 확인 · 훅 헤더·실행 권한·마지막 시각 · ColorOS 17 폰트 경로 안내 · 내 문장 비교 · 복구 상태 · 엄격 파서 감사 · 자동 테마 전환 작업 중 연기 · 슬라이더 스크롤·오터치 수정 · **v1.2.2** · 순정 미니멀 화이트/다크 배경 원복 · **v1.2.1** · 100% 맑은 유리 · 하단 바/카드 투명도 분리 · 라이트 모드 대비 수정 · **v1.2** · 실행 시 업데이트 팝업 ON/OFF · Liquid Glass 0~100% 슬라이더 · 고급 유리 질감 · v1.1.9 · **OPD2515 · ColorOS 17 실기기에서 폰트 적용 + 소프트 리부팅 검증 완료** · Liquid Glass UI · 앱 내 업데이트(403 폴백·서명 확인·키 회전 lineage·원자적 저장·다운로드 중 재생성 이어받기) · 인앱 아이콘 연동 · 자동 테마 · 적용 전 구간 부팅 훅 보존 · 권한 2개 · 좁은 창 6개 언어 레이아웃 · 설치 화면 직접 실행)

> **서명키 · 앱 내 업데이트 안내 (v1.1.1)** · `v1.1.1`은 `v0.1.0`~`v1.1`과 같은 원래 서명키(`408e290b…fd239d`)로 서명했습니다. `v1.0.0`·`v0.2.x`·`v1.1` 사용자는 바로 덮어쓰기 업데이트할 수 있습니다. 새 서명키로 올라갔던 `v1.0`(2026-12-25 01:05 KST)을 설치한 사용자는 순정 복구 → 소프트 리부팅으로 폰트를 되돌린 뒤 기존 PadFont 앱을 삭제하고 새 APK를 설치하세요(재설치 후 KernelSU 권한 재허용). 이제 앱 내 업데이트가 설치 전에 서명키 불일치를 감지해 같은 안내를 보여줍니다.

---

## 5분 요약

| 순서 | 할 일 | 어디서 |
|---|---|---|
| 1 | (선택) PC(Windows)에서 PowerShell·CMD **한 줄**로 KernelSU v3.3.1 · Shizuku · Shark-en · PadFont 자동 설치 | PC |
| 2 | Shizuku 실행(무선 디버깅/PC ADB) → Shark-en `Root manager: KernelSU` → **[One-click root]** → KernelSU `[슈퍼유저]`에서 PadFont 허용 · **글로벌롬에서 Shizuku가 `Permission limited`로 실패하면 개발자 옵션 → 권한 모니터링 사용 안 함** | 태블릿 (직접 눌러야 함) |
| 3 | PadFont에서 폰트 선택 → 적용 범위 선택 → **[폰트 적용]** → **[소프트 리부팅]** | 태블릿 |

> ⚠️ **일반 재부팅(전원 껐다 켜기)은 쓰지 마세요.** 임시 루팅이 풀리면서 폰트도 순정으로 돌아갑니다.
> 폰트 적용에는 반드시 **소프트 리부팅**(상단 아이콘 또는 실행 카드의 버튼)만 사용하세요.
> 다시 임시 루팅한 뒤 **[저장된 폰트 재적용]**을 누르면 저장해 둔 폰트로 되돌릴 수 있습니다.

> 🌐 **글로벌롬 Shizuku 안내 (v2.0.1)** — Shizuku가 `Permission limited`로 실패하거나 ADB 권한 부여가 거부되면: **개발자 옵션 → 권한 모니터링 사용 안 함**을 켜세요. **ColorOS 16.0.7+ 글로벌롬**은 이름이 **`Disable system optimization`**으로 바뀌고 숨겨져 있을 수 있으니, 시스템 언어를 **English**로 바꿔 설정 검색에서 찾아 켜고(`Turn on anyway`) 언어를 되돌리세요.

---

## ① PadFont vs Ember — 한눈에

| 항목 | PadFont | Ember (`wolfdate25/ember`) |
|---|---|---|
| 후킹 모듈 | **없음** (Zygisk Next · Vector 불필요) | Zygisk Next · Vector 필요 (디시 원문 가이드 기준) |
| root 사용 범위 | `su` 명령 실행만 | Vector 데몬 · 런처 훅 |
| Android 권한 | **2개** (`INTERNET` · `REQUEST_INSTALL_PACKAGES`, 앱 내 업데이트 전용) | — |
| 시스템 파티션 | 수정 안 함 (임시 `mount --bind`) | — |
| 완전 재부팅 시 | 임시 루팅·폰트가 풀림 → 순정 폰트로 자동 복귀 (설치한 앱·설정은 유지) | — |
| 다시 적용 | Shark-en → KernelSU → PadFont 순서 | — |
| 앱 안 설명서 | **가이드 탭** (실기기 검증 표시 · 준비물 버튼 · 6단계 · FAQ) | — |

PadFont는 **Zygisk Next · Vector · Ember 훅 없이 `su`(KernelSU)만으로 시스템 폰트를 바꿉니다.** 훨씬 가볍고 훅 관련 크래시가 없습니다. 단, 완전 재부팅하면 임시 루팅과 폰트 마운트가 풀리므로 다시 **Shark-en → KernelSU → PadFont** 순서로 적용하면 됩니다(설치한 앱과 설정은 유지).

### PadFont가 하지 않는 일 (안전 경계)

- **Breeno 비활성화 · 기본 디지털 어시스턴트 변경 · `safecenter_system_optimization` 수정은 절대 하지 않습니다.** 그건 [`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest)의 역할입니다.
- 시스템 폰트 외의 설정(패키지 활성/비활성, `settings put`, 접근성 등)을 건드리지 않습니다.

---

## ② 준비물 (공식 링크만)

| 준비물 | 용도 | 다운로드 |
|---|---|---|
| **Shizuku** | Shark-en 연결(무선 디버깅 / PC ADB)에 사용 | [Play 스토어](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) · [GitHub 최신](https://github.com/RikkaApps/Shizuku/releases/latest) |
| **KernelSU v3.3.1** (고정) | `su` 권한 관리. **v3.3.2 이상으로 업데이트 금지** | [v3.3.1 릴리스](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| **Shark-en v2.6.1 (고정)** | 임시 루팅 (`One-click root`) — **v2.6.1 고정** (v2.6.10은 일부 태블릿 설치 단계에서 멈춤) | [GitHub v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| **PadFont** (이 앱) | 시스템 폰트 변경 | [GitHub 최신 릴리스](https://github.com/WaraGe/PadFont/releases/latest) |
| **PadCTS** (선택 · 짝꿍 앱) | 서클 투 서치 · 제미나이 호출 | [GitHub 최신](https://github.com/WaraGe/PadCTS/releases/latest) |
| **Google Platform Tools (ADB)** | Windows에서 태블릿에 설치할 때 (스크립트가 자동 다운로드) | [공식 zip](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) |
| 참고: 디시 원문 가이드 | OPD2515 ColorOS 17.0.1.201 CN 임시 루팅 원문 | [dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) |

> **Zygisk Next · Vector · Ember는 필요 없습니다.** 임시 루팅(`Shark-en` + `KernelSU`)까지만 준비하면 됩니다.

---

## ③ PC(Windows) 원클릭 자동 설치

### Windows PowerShell (권장)

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex
```

### 명령 프롬프트 (CMD)

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex"
```

PowerShell(또는 CMD)을 열고 위 한 줄을 붙여넣은 뒤 Enter. 스크립트가 하는 일:

1. **릴리스 확인** — KernelSU **v3.3.1**(고정), Shizuku(최신), Shark-en **v2.6.1**(태그 고정), PadFont(최신 · 프리릴리스 포함), 옵션으로 PadCTS
2. **ADB 준비** — `adb`가 없으면 **Google 공식 Platform Tools** zip을 `%LOCALAPPDATA%\PadTools\platform-tools`에 자동 다운로드·압축 해제
3. **기기 확인 · 설치** — `adb devices`로 승인된 USB 디버깅 기기를 기다리고(`unauthorized`면 태블릿 허용 팝업 안내), `adb install -r`로 설치
4. **Google Play 자동 열기** — Shizuku 설치에 실패하면 태블릿에 Google Play(`com.android.vending`)가 있는 경우 `am start -a android.intent.action.VIEW -d market://details?id=moe.shizuku.privileged.api -p com.android.vending`으로 태블릿에 **Shizuku Play 페이지를 바로 열어 줍니다** (`-UsePlayStore`를 주면 처음부터 이 방법 사용)
5. **최종 점검표** — 설치된 패키지를 확인해 `PASS / FAIL / SKIP / UNKNOWN` 표로 한눈에 표시 (adb · 기기 연결 · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont · PadCTS) + `PASS n / FAIL n / SKIP n / UNKNOWN n` 요약
6. **다음 단계** — 태블릿에서 직접 눌러야 하는 3단계 안내

### 출력 언어 (`-Lang`)

스크립트의 모든 안내·경고·오류·점검표 항목과 상태는 **6개 언어(ko · en · zh · ja · ru · th)**로 출력됩니다. `-Lang`을 생략하면 PC UI 언어(`Get-UICulture`)를 자동 감지하고, 6개 외 언어는 English로 폴백합니다.

```powershell
# 한국어로 강제 (다른 언어: -Lang en | zh | ja | ru | th, 기본값: -Lang auto)
iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -Lang ko"
```

### 옵션

옵션은 `iex "& { $(irm <스크립트 주소>) } -옵션"` 형식으로 넘깁니다.
예: `iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -DryRun -Lang ko"`

| 옵션 | 설명 |
|---|---|
| `-Lang auto\|ko\|en\|zh\|ja\|ru\|th` | 출력 언어 (기본 `auto` = PC UI 언어 자동, 그 외는 `en`) |
| `-InstallPadCTS` | 짝꿍 앱 PadCTS도 함께 설치 |
| `-SkipKernelSU` / `-SkipShizuku` / `-SkipShark` | 해당 앱 설치 건너뜀 (점검표에 `SKIP`) |
| `-IncludeShark` | Shark-en 포함 명시 (기본 포함) |
| `-UsePlayStore` | Shizuku APK 대신 태블릿에서 Google Play 페이지를 바로 엶 |
| `-DryRun` | 다운로드·설치 없이 어떤 릴리스/파일을 설치할지만 미리보기 |

### 스크립트가 자동으로 못 하는 것 (태블릿에서 직접)

Android 보안 때문에 아래는 **태블릿에서 직접 눌러야 합니다**. 스크립트는 앱 설치까지만 자동화합니다.

1. USB 디버깅 허용 팝업 → **허용**
2. **Shizuku** 실행·활성화 (무선 디버깅 또는 PC ADB) → `authorized` — Shizuku가 `Permission limited`로 실패하거나 ADB 권한 부여가 거부되면 **개발자 옵션 → 권한 모니터링 사용 안 함**을 켭니다. ColorOS 16.0.7+ 글로벌롬은 `Disable system optimization`으로 바뀌어 숨겨져 있을 수 있으니 시스템 언어를 English로 바꿔 설정 검색에서 찾아 켜고(`Turn on anyway`) 언어를 되돌립니다.
3. **Shark-en**의 `Root manager: KernelSU` → **[One-click root]** → 로그에 `DONE` (실패 시 연타 금지, 재부팅 후 1회만 재시도)
4. KernelSU **[슈퍼유저]**에서 PadFont 허용 → PadFont에서 폰트 적용 → **[소프트 리부팅]**

### 서명 충돌 시

`INSTALL_FAILED_UPDATE_INCOMPATIBLE`이 나오면 서명이 다른(또는 더 높은 버전의) 같은 앱이 이미 설치된 것입니다. 한 번 지우고 다시 실행하세요.

> 새 서명키로 올라갔던 `v1.0`(2026-12-25 01:05 KST)을 설치했다면 그 앱은 원래 서명키의 새 버전과 서명이 달라 덮어쓸 수 없습니다. `v1.1.1` 앱 내 업데이트는 이 상태를 설치 전에 감지해 "업데이트를 설치할 수 없어요" 안내와 릴리스 페이지 열기 버튼을 보여줍니다. PadFont에서 **순정 복구 → 소프트 리부팅** 후 아래처럼 `dev.warage.padfont`만 지우고 `PadFont-1.1.1.apk`를 설치하세요(재설치 후 KernelSU 권한 재허용).

```powershell
adb uninstall me.weishu.kernelsu         # KernelSU
adb uninstall moe.shizuku.privileged.api # Shizuku
adb uninstall dev.warage.padfont         # PadFont
adb uninstall dev.warage.padcts          # PadCTS (설치한 경우)
```

---

## ④ 수동 설치 · 단계별 가이드 (초보자용)

같은 내용이 앱 안 **가이드** 탭에도 6개 언어로 들어 있습니다.

1. **개발자 옵션 · USB(또는 무선) 디버깅 켜기** — 설정 → 휴대전화 정보 → `빌드 번호` 7번 탭 → 개발자 옵션 → **USB 디버깅** 켬. PC에 케이블로 연결하거나 같은 Wi-Fi에서 무선 디버깅을 켭니다. (PC 원클릭 설치를 쓸 때 필요)
2. **Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1 설치** — 위 준비물 표의 링크에서 받거나 PC 원클릭 설치를 쓰세요. ColorOS 보안 경고(`출처를 알 수 없는 앱`)나 슬라이드 인증이 태블릿 화면에 뜨면 화면에서 통과해 주세요. KernelSU는 반드시 **v3.3.1**, Shark-en은 **v2.6.1** 고정입니다. 글로벌롬에서는 설치 뒤 Shizuku가 `Permission limited`로 실패하면 개발자 옵션의 **권한 모니터링 사용 안 함**(ColorOS 16.0.7+ 글로벌롬은 `Disable system optimization`)을 먼저 켭니다.
3. **Shizuku 실행 + Shark-en [One-click root]** — Shizuku를 무선 디버깅(또는 PC ADB)으로 실행해 `authorized` 상태로 만듭니다. **Shizuku가 `Permission limited`로 실패하거나 ADB 권한 부여가 거부되면 개발자 옵션 → 권한 모니터링 사용 안 함**을 켜세요. ColorOS 16.0.7+ 글로벌롬은 이름이 **`Disable system optimization`**으로 바뀌고 숨겨져 있을 수 있으니, 시스템 언어를 **English**로 바꿔 설정 검색에서 찾아 켜고(**`Turn on anyway`**) 언어를 되돌리세요. Shark-en에서 Shizuku 연결(`authorized`)을 확인한 뒤 `Root manager`를 **KernelSU**로 고르고 **[One-click root]** → 로그에 `DONE`이 뜨면 성공. 실패하면 같은 부팅에서 연타하지 말고 **재부팅 후 한 번만** 다시 시도하세요.
4. **KernelSU에서 PadFont 허용** — KernelSU 매니저 → **[슈퍼유저]** 탭에서 PadFont를 허용. PadFont로 돌아와 맨 위 **[다시 확인]** → `임시 루팅 (su) 연결됨` 확인.
5. **PadFont에서 폰트 고르고 적용** — `FONT` 카드에서 `.ttf`/`.otf` 선택 → 적용 범위(`한글 + 영문` / `한글만` / `영문만`) 선택 → **[폰트 적용]**.
6. **소프트 리부팅** — **[소프트 리부팅]** → 10~20초 뒤 시스템 전체에 적용. **일반 재부팅 금지!**

> 참고 원문: [오패미 임시 루팅 + 서클 투 서치 — dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) (OPD2515 · ColorOS 17.0.1.201 CN 기준. 원문은 Ember/CTS 기준이라 Zygisk Next·Vector·Ember 설치가 포함되어 있지만 **PadFont에는 필요 없습니다**.)

---

## ⑤ 주의사항 · 자주 묻는 질문

- **Q. KernelSU를 최신 버전으로 업데이트해도 되나요?** — 안 됩니다. v3.3.2 이상은 커널 LKM과 버전이 어긋나 소프트 리부팅이 안 될 수 있습니다. **v3.3.1 유지.**
- **Q. 실수로 완전 재부팅했어요.** — Shark-en으로 임시 루팅 → KernelSU에서 PadFont 허용 → **[저장된 폰트 재적용]** → **[소프트 리부팅]**. 설치한 앱과 설정은 그대로 남아 있습니다.
- **Q. 폰트가 이상하거나 적용이 안 돼요.** — **[순정 복구]** → **[소프트 리부팅]**으로 되돌립니다. 한글이 없는 폰트로 한글 범위를 적용하면 `□□□`로 보이므로 앱이 경고하고 적용 버튼을 잠급니다.
- **Q. Shark-en [One-click root]가 실패해요.** — 같은 부팅에서 연타하지 말고 재부팅 후 한 번만 다시 시도하세요. Shizuku 연결(`authorized`)을 다시 확인하세요.
- **Q. Google Play·Chrome·Gmail 안의 글자는 왜 그대로인가요?** — 이 앱들은 자체 다운로드 폰트(`FontsProvider`)를 써서 시스템 폰트를 거치지 않습니다(정상 동작).
- **Q. Ember가 이미 설치되어 있어도 되나요?** — 네. PadFont는 `/data/adb/padfont/`만 써서 Ember(`/data/adb/oppopilot/`)와 섞이지 않습니다. 다만 둘을 동시에 적용할 필요는 없습니다.
- **Q. PadFont가 Breeno나 기본 어시스턴트, safecenter 설정도 바꾸나요?** — **아니요.** PadFont는 시스템 폰트만 바꿉니다. Breeno 비활성화, 기본 어시스턴트 변경, `safecenter_system_optimization` 수정은 절대 하지 않습니다(그건 PadCTS의 역할).
- **Q. 준비물 버튼을 눌러도 앱 안에서 다운로드가 안 되나요?** — 준비물 버튼은 브라우저로 공식 페이지를 열기만 합니다(브라우저를 열 수 없으면 링크를 클립보드에 복사). `INTERNET` 권한은 **설정 탭의 앱 내 업데이트**(GitHub 정식 릴리스 확인·APK 다운로드)에만 사용하고, 받은 APK는 **SHA-256**이 일치할 때만 설치 화면으로 넘깁니다.

### OPD2515 17.0.2.300(CN01)(C.10) OTA 후 체크리스트

OTA(시스템 업데이트) 뒤에는 임시 루팅과 폰트 마운트가 초기화됩니다. 아래 순서로 확인하세요.

1. Shizuku를 시작하고 **Shark-en v2.6.1**에서 **Root manager: KernelSU** → **[One-click root]**로 임시 루팅을 다시 켭니다.
2. **KernelSU v3.3.1** → **슈퍼유저**에서 **PadFont**를 허용합니다.
3. PadFont 홈에서 **[다시 확인]**을 눌러 상태 카드의 임시 루팅·저장 폴더 쓰기·폰트/백업·복구 상태를 확인합니다.
4. 저장된 폰트가 있으면 **[저장된 폰트 재적용]** → **[소프트 리부팅]** 순서로 다시 적용합니다.

---

## ⑥ PadCTS (짝꿍 앱)

[`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest)는 같은 임시 루팅(`su`) 위에서 **서클 투 서치(CTS) · 제미나이 호출**을 담당하는 짝꿍 앱입니다. PadFont는 폰트만, PadCTS는 어시스턴트 호출만 합니다.

- 원클릭 설치에 함께 넣으려면: `iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -InstallPadCTS"`
- PadCTS는 Google 앱·기본 어시스턴트·Breeno 비활성화 등을 다루며, PadFont와는 저장 폴더(`/data/adb/padfont/` vs `/data/adb/padcts/`)가 완전히 분리되어 있습니다.

---

## ⑦ 권한 2개 · 보안 안내

- **Android 권한 정확히 2개** — `INTERNET`과 `REQUEST_INSTALL_PACKAGES`뿐입니다. 둘 다 **앱 내 업데이트 전용**입니다: `INTERNET`은 `api.github.com`의 `WaraGe/PadFont` 최신 정식 릴리스 확인과 `github.com` 릴리스 자산(`PadFont-*.apk` · `.sha256`) 다운로드에만 쓰고, `REQUEST_INSTALL_PACKAGES`는 사용자가 `[업데이트]`를 누른 뒤 시스템 설치 화면을 여는 데만 씁니다. 저장소·연락처·알림 권한은 없습니다.
- **SHA-256 검증** — 내려받은 APK는 릴리스 `.sha256` 자산(또는 GitHub API `digest`)과 비교해 일치할 때만 설치 화면으로 넘기며, 불일치하면 파일을 삭제하고 오류를 안내합니다.
- **훅 없음** — Xposed · Zygisk Next · Vector · 런처 훅 코드가 없습니다.
- **`/system` 무수정** — 임시 `mount --bind`만 사용. 완전 재부팅 시 항상 순정 복귀.
- **쓰기 범위** — `/data/adb/padfont/`와 `/data/adb/post-fs-data.d/padfont.sh`(선택)만 사용하고 다른 스크립트·설정은 건드리지 않습니다. 앱 내 업데이트는 앱의 `cache/updates/*.apk`에만 쓰고, 순수 Java `ContentProvider`(`UpdateFileProvider`, `exported=false`, 임시 읽기 권한만)로 그 파일만 설치 화면에 제공합니다.
- **부팅·알림 없음** — 상주 서비스나 알림을 쓰지 않고, 업데이트 확인은 앱을 열 때 하루 1회 백그라운드에서 조용히 시도합니다(실패해도 앱 오류 없이 넘어감).
- **PC 스크립트** — `%TEMP%`와 `%LOCALAPPDATA%\PadTools`에만 쓰고 `api.github.com` · `github.com` · `raw.githubusercontent.com` · `dl.google.com` · `play.google.com` 공식 https 호스트에만 접속합니다. Breeno · 어시스턴트 · `safecenter_system_optimization` · `settings put`은 절대 건드리지 않습니다.

---

## 사용법 (3단계)

1. **Shark-en v2.6.1**로 임시 루팅하고 **KernelSU v3.3.1**에서 PadFont의 `su` 요청을 허용합니다.
2. PadFont에서 폰트(`.ttf` / `.otf`)를 고르고 **적용 범위**(`한글 + 영문` / `한글만` / `영문만`)를 선택한 뒤 **[폰트 적용]**을 누릅니다.
3. **[소프트 리부팅]**을 누르면 10~20초 뒤 시스템 전체에 적용됩니다.

> ⚠️ **일반 재부팅(전원 껐다 켜기)은 쓰지 마세요.** 임시 루팅이 풀리면서 폰트도 순정으로 돌아갑니다.
> 폰트 적용에는 반드시 **소프트 리부팅**(상단 아이콘 또는 실행 카드의 버튼)만 사용하세요.
> 다시 임시 루팅한 뒤 **[저장된 폰트 재적용]**을 누르면 저장해 둔 폰트로 되돌릴 수 있습니다.

### 화면 구성 (Liquid Glass 3탭)

하단의 플로팅 **Liquid Glass 캡슐 네비게이션 바**로 세 화면을 오갑니다. 선택 인디케이터는 200ms 동안 미끄러지듯 이동하고, `ScrollView` 하단에는 캡슐 바 높이만큼 여백을 확보해 마지막 카드가 가려지지 않습니다.

| 화면 / 카드 | 내용 |
|---|---|
| 상단 바 | `PadFont` · **소프트 리부팅** 아이콘 · 다크/라이트 테마 토글 |
| 하단 캡슐 바 | **홈(적용)** · **설정** · **가이드** 3탭 + 슬라이딩 선택 인디케이터. 배경은 `LiquidGlassDrawable`(반투명 틴트 · 상단→하단 sheen · 1dp 그라데이션 스페큘러 테두리 · 외곽 그림자 · API 33+ RuntimeShader 광택, API 28~30 안전 폴백) |
| 홈(적용) · STATUS | **`N/M 준비됨` 요약 배지**(부족하면 `N/M · 조치 필요` + 이유) + **`다시 확인`** + 탭 가능한 4개 체크 항목: `임시 루팅 (su)` · `마운트 · 폴더 쓰기` · `적용 폰트 · 백업` · `SELinux`. 각 줄을 **누르면 그 항목만 즉시 재검사**(ripple + 스피너 + `확인 중…` → 결과 콜아웃) |
| 홈(적용) · FONT / SCOPE | `.ttf/.otf` 파일 선택(SAF), 파일명 + **`패밀리 · <폰트 패밀리 이름>`** + 형식(TTF/OTF)·가변/정적·용량·한글/영문 지원 칩, **실제 폰트로 그린 미리보기**, 적용 범위(한글 + 영문 / 한글만 / 영문만). 글리프가 없는 조합이면 경고를 띄우고 **폰트 적용 버튼을 잠급니다**(한글 없는 폰트로 `□□□` 방지) |
| 홈(적용) · APPLY | **`[폰트 적용]`** · **`[저장된 폰트 재적용]`** · **`[순정 복구]`** · 소프트 리부팅, 진행 표시, 결과/오류 콜아웃 |
| 설정 · 테마 | 다크(기본) / 라이트 |
| 설정 · Liquid Glass 투명도 | `맑게` / `보통`(기본) / `진하게` — 하단 캡슐 바·카드·업데이트 팝업의 유리 투명도 |
| 설정 · LANGUAGE | `자동 (기기 언어)` + `한국어` · `English` · `中文` · `日本語` · `Русский` · `ไทย`. 탭하면 `SharedPreferences("ui").lang`에 저장하고 즉시 `recreate()`로 전체 화면 전환(루트 작업 중에는 잠금) |
| 설정 · ICON | 5종 미리보기 썸네일(`앰버`·`코발트`·`세이지`·`티타늄`·`버건디`) 중 탭해서 런처 아이콘 선택(`<activity-alias>` 5개 중 선택한 1개만 활성화) |
| 설정 · UPDATE | 현재 버전, **자동 확인** 토글(앱을 열 때 하루 1회), **`[지금 업데이트 확인]`**, 마지막 확인 시각과 결과(최신 버전 / 새 버전 vX.Y.Z / 실패 이유). 새 버전을 찾으면 Liquid Glass 팝업에 현재→새 버전과 변경점 최대 6줄, `[나중에]` · `[업데이트]`를 표시합니다. `[업데이트]` → APK 다운로드 → **SHA-256 검증** → 필요 시 `알 수 없는 앱 설치` 설정 안내 → 허용되면 시스템 설치 화면 실행 |
| 가이드 (`GUIDE · 사용 설명서`) | **실기기 검증 완료 표시**(OPD2515 · ColorOS 17) · 한눈에 보기(Ember와의 차이) · 빠른 3단계 + 일반 재부팅 금지 경고 · **준비물 바로가기 버튼 8개** · 6단계 따라 하기 · **PC(Windows) PowerShell/CMD 한 줄 명령어 + 복사 버튼 2개 + `-Lang` 예시** · 접이식 FAQ 8개 + "알아두면 좋은 점" |

---

## 지원 언어 (6개)

- **한국어 (`ko`)** · **English (`en`)** · **中文 (`zh`)** · **日本語 (`ja`)** · **Русский (`ru`)** · **ไทย (`th`)**
- **자동 감지**: 저장된 선택값이 없거나 `자동 (기기 언어)`(`system`)이면 기기 로케일을 따릅니다.
  `zh-CN` · `zh-TW` · `zh-Hans` · `zh-Hant`는 모두 `zh`로 매칭되고, **위 6개 외의 언어(fr·de·es·vi·ar 등)는 항상 English(`en`)로 폴백**합니다.
- **직접 선택**: 설정 탭의 `LANGUAGE · 언어` 카드에서 `자동 (기기 언어)` 또는 6개 언어 중 하나를 탭하면 `SharedPreferences("ui").lang`에 저장되고 화면이 즉시 그 언어로 다시 그려집니다. 직접 고른 값은 기기 언어보다 우선합니다.
- 앱 안의 모든 UI 문자열(상태 체크리스트·콜아웃·요약 배지·미리보기 칩·다이얼로그·토스트·오류 메시지·아이콘 라벨·접근성 설명)이 `src/dev/warage/padfont/Lang.java`의 순수 Java 문자열 표 하나로 중앙화되어 있고, 6개 언어 모든 키 누락 0건·빈 문자열 0건을 JVM 테스트로 검증합니다.
- `README.md`(한국어)와 `docs/README.{en,zh,ja,ru,th}.md`가 서로 언어 전환 링크로 연결되어 있습니다.

---

## 동작 방식

```
/data/adb/padfont/                  ← PadFont 전용 스테이징 (Ember의 /data/adb/oppopilot/ 과 분리)
  font.sh                           ← apply | restore | status (앱 assets에서 배포)
  stage/                            ← 새 폰트·패치 XML을 먼저 준비하는 슬롯 (실패 시 폐기)
  custom.ttf                        ← 선택한 폰트 사본 (마지막 성공 설정)
  xml/fonts.xml · font_fallback.xml · fonts_base.xml · fonts_ule.xml  ← 패치한 ColorOS 폰트 XML
  mounts.list                       ← src|dst 목록 (재적용·부팅 훅용, 마지막 성공 설정)
  meta · status
/data/adb/post-fs-data.d/padfont.sh ← "# PadFont: system font" 헤더의 선택적 부팅 훅
```

적용 시 앱이 하는 일:

1. `su`로 이전 마운트를 해제(`font.sh restore`)하고 새 폰트를 `stage/custom.ttf`로 복사합니다.
   기존 `custom.ttf`·`xml/*`·`mounts.list`는 이 단계에서 건드리지 않습니다.
2. `/system/bin/nsenter -t 1 -m`(없으면 `PATH`의 `nsenter`)으로 **PID 1 전역 마운트 네임스페이스**의
   순정 폰트 XML 4개와 `/system/fonts/*.ttf` 존재 여부를 읽어 옵니다.
3. Java에서 XML을 패치하고(일본어·중국어·이모지·세리프 폴백은 그대로 보존) 존재하는 폰트 대상만
   `mounts.list`에 넣습니다. `<family lang="ko">`가 가리키는 파일명도 실제 존재하는 대상 중에서 고릅니다.
4. 패치한 XML을 **32KB 단위로 쪼갠 heredoc/printf 스크립트**로 `stage/xml/`에 기록합니다(200KB+ XML,
   커널 128KB 인자 한도 대응).
5. `FONT_LIST=mounts.list.stage`로 `font.sh apply`를 실행해 스테이징 파일을 먼저 마운트하고,
   `chmod 644` · `chown root:root` · `chcon u:object_r:system_file:s0` 후 `mount --bind`하고
   `cmp -s`로 읽기 검증합니다. 실패하면 즉시 롤백합니다.
6. 성공하면 `stage/` 파일을 정식 경로(`custom.ttf`, `xml/*`)로 rename하고 `mounts.list`·`meta`를
   교체합니다(같은 파일시스템 rename이라 활성 바인드 마운트는 그대로 유지).
7. **어느 단계에서든 실패하면** 기존 설정을 그대로 다시 마운트해 이전 폰트로 자동 롤백합니다.

### 대상 파일

| 범위 | 마운트 대상 |
|---|---|
| 한글 + 영문 / 영문만 | `/system/fonts/Roboto-Regular.ttf`, `RobotoStatic-Regular.ttf`, `SysSans-En-Regular.ttf` + 기기에 **실제로 있을 때만** `OPSans-En-Regular.ttf`, `SysFont-Regular.ttf` |
| 한글만 | `/system/fonts/OplusOSUI-XThin.ttf` (한글 패밀리만 교체, 영문은 순정 유지) |
| 공통 | `/system/etc/font_fallback.xml`, `/system/etc/fonts.xml`, `/system_ext/etc/fonts_base.xml`, `/system_ext/etc/fonts_ule.xml` (기기에 있는 것만) |

- `font.sh`는 **허용 목록에 있는 대상**만 마운트하고, 소스는 `/data/adb/padfont/` 안의 파일만 허용합니다(`..` 경로 차단). 마운트 여부 판정은 `grep -F` 고정 문자열입니다.
- 부팅 훅(`/data/adb/post-fs-data.d/padfont.sh`)은 `# PadFont: system font` 헤더가 있는 우리 파일만 교체/삭제하며, 다른 스크립트는 건드리지 않습니다.
- 패치 규칙(`patchFontXml`, 주석·속성 순서·자기 닫힘 태그 처리, `ko` 패밀리 교체, `sans-serif`/`roboto`/`sans-serif-condensed`의 `supportedAxes`·`<axis>` 정규화)은 Ember가 실기기에서 검증한 규칙을 바탕으로 심층 감사에서 안전성을 보강했습니다.
- **Google Play · Chrome · Gmail** 등은 자체 다운로드 폰트(`FontsProvider`)를 사용해 `/system/fonts`를 거치지 않으므로, 해당 앱 안의 글자는 원래 폰트가 유지될 수 있습니다(정상 동작).

---

## 빌드

Android SDK(platforms;android-35, build-tools;35.0.0)와 JDK 17만 있으면 됩니다. Gradle 의존성은 없습니다.

```bash
# 1) 테스트 (FontInspector 445 + AppUpdater 168 + UiModel 367 + Lang 2724 + Guide 718 + font.sh 드라이런 23 + CI 도우미 440 + PowerShell 정적 검사 187체크)
sh tests/run-tests.sh

# 2) APK 빌드 → padfont-unsigned.apk
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) (선택) 서명 — v3-only, 원래 서명키(padfont-release.jks, 408e290b…fd239d)
apksigner sign --ks padfont-release.jks --ks-key-alias padfont \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true --v4-signing-enabled false \
  --out PadFont-1.1.1.apk padfont-unsigned.apk

# (선택) 아이콘 5종 리소스 재생성 — 마스터 PNG 5장이 있는 폴더를 넘깁니다
python3 tools/make_icons.py /workspace/downloads
```

GitHub Actions(`.github/workflows/build.yml`)가 푸시마다 테스트 → 빌드 → 아티팩트 업로드를 수행합니다. (워크플로 사본을 `ci/build.yml`에도 두었습니다 — GitHub 연결 앱에 `workflows` 권한이 없을 때는 이 파일을 `.github/workflows/build.yml`로 한 번 옮겨 주세요.)
`test-and-build` 잡 뒤에는 **Android 에뮬레이터 UI 스모크 테스트** 잡(`emulator-ui-smoke`, API 35 `google_apis` x86_64, KVM)이 이어서 실행됩니다: 디버그 키로 서명한 APK를 설치해 `MainActivity`를 띄우고, 준비 상태 체크리스트(`N/M` 배지·`다시 확인`·4개 항목)와 항목 탭 재검사, 다크/라이트 테마 토글과 재실행 지속성, 태블릿 폭 레이아웃을 점검하며 스크린샷·UI 덤프·로그캣을 아티팩트(`padfont-emulator-ui`)로 올립니다. 크래시 판정은 패키지 한정(`grep -qF "$PKG"` / `Process: $PKG`)이라 무관한 시스템 `FATAL EXCEPTION`으로 실패하지 않습니다.
저장소 시크릿에 `PADFONT_KEYSTORE_BASE64`, `PADFONT_KEYSTORE_PASSWORD`, `PADFONT_KEY_ALIAS`, `PADFONT_KEY_PASSWORD`가 있으면 서명 APK까지 만들어 업로드합니다. **키스토어와 비밀번호는 절대 커밋하지 마세요.**

---

## 문제 해결

- **`su` 권한 필요** — Shark-en으로 임시 루팅 후 KernelSU 알림에서 PadFont를 허용하세요. 앱을 다시 열면 상태가 새로고침됩니다.
- **폰트가 적용되지 않음** — [폰트 적용] 후 반드시 [소프트 리부팅]을 해야 반영됩니다. 일반 재부팅은 순정으로 되돌립니다.
- **글자가 네모(□□□)로 보임** — 한글이 없는 폰트에 `한글 + 영문`/`한글만`을 선택한 경우입니다. 앱이 경고하며 버튼을 잠급니다. [순정 복구] → [소프트 리부팅]으로 즉시 되돌릴 수 있습니다.
- **앱이 이상해짐** — 완전 재부팅 한 번이면 항상 순정으로 돌아옵니다. `/system`은 수정되지 않습니다.
- **Ember 잔여물과 충돌 없음** — PadFont는 `/data/adb/padfont/`와 `/data/adb/post-fs-data.d/padfont.sh`만 사용합니다.

---

## 변경점 (v1.3.6)

- **확인 기록 비우기 (`[기록 비우기]`)** — 최근 확인 기록 3줄 아래 버튼. 개수를 다시 읽어 확인 창(`update_history_clear_title`/`update_history_clear_body`)을 띄우고, 확인하면 `update_check_history`만 지웁니다(마지막 결과·최신 버전 상태·대기 APK 유지). TalkBack 설명은 `update_history_clear_a11y`.
- **실패 사유 분류 (6개 언어)** — `UpdateHistory.failureReasonKey`/`reasonLabel`/`httpStatus`가 `HTTP 403` → 오프라인 → 시간 초과 → 기타 HTTP → TLS → 응답 형식 오류 → 요청 차단 순으로 분류하고 `UpdateHistory.line`이 카드 한 줄(`성공/실패 · MM-dd HH:mm — 라벨`)을 만듭니다. 확인 기록 줄은 짧은 `formatHistoryTime`을 씁니다.
- **진단 복사·공유** — `[진단 복사]`(성공/실패 토스트 구분, `toastCopied`)와 `[진단 공유]`(`ACTION_SEND` text/plain, 새 권한 없음, 실패 시 클립보드 폴백 + `UpdateHistory.shareFallbackMessage`)가 `UpdateHistory.diagnostics` 본문(앱 버전·마지막 확인·최신 버전·APK 크기·받아 둔 업데이트·설치 서명 키·확인 기록 3줄, 한 줄 200자·전체 2,000자 상한)을 내보냅니다.
- **교차 패치 (`PadGuard v0.3.0` · `PadCTS v1.3.7` · `PadRemote v0.1.25` · `PayCal v0.5.2`)** — `AppUpdater.parseLatestRelease`에서 다른 버전 자산 폴백 제거(`PadFont-<ver>.apk`/`.sha256`만), `UpdateHistory.MAX_AT_MS`(2100-01-01) 시각 상한 + `1e300` 거부·`cleanAt`, `recordCheckFailure` prefs 쓰기 `RuntimeException` 가드와 `UPDATE_CHECK.complete()`/`reset()` 슬롯 해제, 저장된 마지막 확인 시각·사유 정제.
- **감사 수정** — `sha512:` 다이제스트를 첫 64 hex로 SHA-256 오인, JSON 깊이 64 제한(`MAX_DEPTH`, 깊은 중첩 `StackOverflowError`), 손상된 `update_last_ms` 표시·자동 확인 게이트, `startCheck` 실패 경로 prefs 예외로 확인 슬롯 영구 잠금.
- 자산: `PadFont-1.3.6.apk` + `PadFont-1.3.6.apk.sha256` · versionName `1.3.6` · versionCode `50`.
- 상세 릴리스 노트: [docs/releases/v1.3.6.md](docs/releases/v1.3.6.md).

## 변경점 (v1.3.5)

- **업데이트 팝업 2줄 링크 버튼** — `showUpdateDialog`에 `[릴리스 페이지 열기]`(단독 전체 폭 줄) + `[주소 복사]`·`[공유]`(둘째 줄) 버튼. 모두 `AppUpdater.releasePageUrl(rel.htmlUrl)` 검증 링크를 쓰고 `copyReleasePage`/`shareReleasePage`가 실행 직전에 `isAllowedReleasePageUrl`을 다시 확인합니다.
- **업데이트 확인 기록 3줄 (`UpdateHistory`)** — 최근 3건(성공/실패 · 시각 · 120자 정제 사유)을 `update_check_history`에 저장하고 설정 카드에 표시합니다. 모든 확인 경로가 작업 스레드에서 기록합니다. `update_notes_version`/`update_sha_apk` 표지가 바뀌면 `update_notes_open`/`update_sha_open`을 정리합니다.
- **비교 입력 80 코드포인트 일치 (`CompareSample.filterInsert`)** — 입력 칸 `InputFilter`가 정제 후 80 코드포인트를 넘는 부분을 자르고 서로게이트 쌍을 자르지 않으며, `compare_limit_note` 안내를 표시합니다.
- **교차 패치 (`SmoothOS v0.4.5` · `PadRemote v0.1.24` · `PadCTS v1.3.6`)** — `AppUpdater.releaseDownloadPath`(정확한 `<tag>/PadFont-<ver>.apk[.sha256]` 2세그먼트) · `api.github.com` releases 경로 한정 · `safeStringPref`/`safeBoolPref`/`safeLongPref`(`getAll()` `instanceof`)로 전 pref 읽기 타입 안전화.
- 자산: `PadFont-1.3.5.apk` + `PadFont-1.3.5.apk.sha256` · versionName `1.3.5` · versionCode `49`.
- 상세 릴리스 노트: [docs/releases/v1.3.5.md](docs/releases/v1.3.5.md).

## 변경점 (v1.3.4)

- **자산 크기 상한 검증 + 클립보드 정직성 + 토글 선호값 위생 (`PadCTS v1.3.5` · `SmoothOS v0.4.4` · `PadRemote v0.1.23` · `NextStop v0.1.25` 교차 패치)** — `AppUpdater.isValidAssetSize`/`cleanAssetSize`(1 … 64 MB만 유효, 0·음수·`1e30`·상한 초과 → 0)를 `Asset`·`Release.apkSize`에 적용. `copyToClipboard` boolean 반환 + 7개 경로 성공/실패 토스트(`copy_failed_toast`). `update_notes_open`/`update_sha_open` 선호값을 새 버전·검증된 대기 SHA가 없을 때 카드·시작 로드·설치 정리·대기 초기화에서 제거. `#` 제거 선형 스캔·`boundaryHapticDue` 역행 시계 선검사 유지.
- **폰트 적용·미리보기 실용성 + 600 dp/360 dp·큰 글꼴 예산** — 적용 확인 문장이 `previewSp()`(12~40 sp)를 따르고 `ScrollView`에 담김. 적용 범위 3버튼·복구 2버튼·가이드 링크 2버튼을 전체 폭 1열(`Views.buttonColumn`)로. TalkBack 홈 미리보기·비교 패널 낭독에 `PreviewSize.label(sp)` 포함. `CompareSample.sanitizeInput`이 짝 없는 서로게이트를 버리고, `compare_desc` 6개 언어의 18sp 문구를 정정.
- **최근 선택 폰트 캐시 경계 (`PickedCache`)** — `cleanName`/`displayName`/`cacheUsable`(없음/0바이트/48 MB 초과/크기 불일치 거부, -1·0은 알 수 없음)와 `discardPickedCache`(손상 캐시 파일까지 삭제), 선호값 타입 손상 try/catch.
- **`font.sh` 원자 교체·롤백 + C.10 OTA 체크리스트** — `failAndRollback`이 `.tmp` 복사 후 `mv -f`로 원자 교체하고 `xml` 폴더를 먼저 지우지 않음. `install_boot_hook`이 `$POST_FS.new.$$` PID별 임시 파일 사용. `guide_ota_c10_note`를 ① 임시 루팅 재활성화 → ② KernelSU 권한 → ③ [저장된 폰트 재적용] → [소프트 리부팅] 체크리스트로 6개 언어 확장.
- 자산: `PadFont-1.3.4.apk` + `PadFont-1.3.4.apk.sha256` · versionName `1.3.4` · versionCode `48`.
- 상세 릴리스 노트: [docs/releases/v1.3.4.md](docs/releases/v1.3.4.md).

## 변경점 (v1.3.3)

- **업데이트 팝업 접기/펼치기 · 서명 지문 · 대기 APK 메타데이터** (`MainActivity`, `AppUpdater`, `Lang`) — 팝업이 카드와 같은 `notesCollapsible`/`notesFull`와 `update_notes_open` 상태를 쓰고 `[릴리스 노트 더 보기]`/`[접기]`로 다이얼로그를 다시 열어 펼칩니다. 설치된 앱(`update_signer_fingerprint`)·대기 APK(`update_pending_signer_fingerprint`) 서명 키 지문과 대기 APK 메타데이터(`PendingMeta`/`pendingMeta`, `PackageManager.getPackageArchiveInfo`로 versionName·versionCode·minSdk + 십진 크기, `update_pending_meta`)를 표시하고, 팝업 내용을 `ScrollView`에 담아 4,000자 펼침에서도 버튼이 화면 밖으로 밀리지 않게 했습니다.
- **업데이트 카드 버튼 2줄 분리 + 대기 APK SHA-256 접이식 토글** (`MainActivity`, `Lang`) — `[릴리스 페이지 열기]` 단독 줄 + `[주소 복사]`(`copyReleasePage`)·`[공유]`(`shareReleasePage`, `ACTION_SEND` chooser, 실패 시 클립보드) 둘째 줄, 실행 직전 `AppUpdater.isAllowedReleasePageUrl` 재확인. 대기 APK SHA-256은 `update_sha_ok_caption`에 짧게 보이고 `[SHA-256 전문 보기]`/`[SHA-256 접기]`(`update_sha_open`)로 64-hex 전문을 펼칩니다. 새 문자열 8개 × 6개 언어.
- **교차 감사 패치** — `AppUpdater.isSha256Hex(String)`(64-hex만) + `shortFingerprint`·대기 SHA 검증에 적용, `buildNotes` `#` 제거 선형화, `boundaryHapticDue` 시계 역행 오버플로 방지, `installedSignerFingerprint` 성공 지문 프로세스 캐시, `fetchLatestTag` 첫 URL 홉 정책 검사. `objects.githubusercontent.com`·`release-assets.githubusercontent.com` 정확 일치와 `DOWNLOAD_URL_MAX = 2048` 유지(실제 GitHub 302 `Location` 통과 라이브 재확인).
- **감사 수정** — 펼친 릴리스 노트(`notesFull`)가 요약용 140자 줄 상한에 걸려 긴 줄 내용을 잃던 문제(요약만 140자, 펼침은 총 4,000자 상한만 + 상한 초과 시 조기 종료), 팝업 `ScrollView` 누락, `loadUpdateState`의 저장된 대기 APK 이름 미검증(`safeApkName`).
- 자산: `PadFont-1.3.3.apk` + `PadFont-1.3.3.apk.sha256` · versionName `1.3.3` · versionCode `47`.
- 상세 릴리스 노트: [docs/releases/v1.3.3.md](docs/releases/v1.3.3.md).

## 변경점 (v1.3.2)

- **`font.sh` 상태 파일 동시성 (`status.tmp.$$`)** (`assets/padfont/font.sh`, `FontRepository`) — 부팅 훅과 앱이 동시에 `font.sh`를 실행하면 공유 `status.tmp`를 서로 덮어쓰거나 rename한 뒤 `set -e`로 실패할 수 있었습니다. 이제 PID별 임시 파일(`$STATUS.tmp.$$`)에 쓴 뒤 `mv -f`로 원자적 교체하고, 실패 시 자기 PID 파일만 지우며 상태 쓰기 실패로 본 작업을 중단하지 않습니다. `restoreScript`/`failAndRollback`은 남은 `status.tmp.*`도 정리합니다.
- **`writeFileChunked` 중간 청크 실패 정리** (`FontRepository`) — 다중 청크 쓰기의 2번째 이후 청크가 실패하면 첫 청크의 부분 파일(예: `meta.new`)이 남을 수 있던 문제를 고쳤습니다. 실패 시 대상 파일을 즉시 `rm -f`로 지우고, `SandboxRootRunner`로 heredoc/printf 청크 실패·성공 경로를 회귀 테스트합니다.
- **업데이트 카드 릴리스 노트 접기/펼치기 + 서명 지문 요약** (`AppUpdater`, `MainActivity`, `Lang`) — `notesCollapsible`/`notesFull`(요약 220자 경계, 펼침 상한 4,000자, 서로게이트 안전)과 `shortFingerprint`(앞 8…뒤 6 hex)를 추가했습니다. 카드는 요약 6줄과 `[릴리스 노트 더 보기]`/`[접기]` 버튼(`update_notes_more`/`update_notes_less` 6개 언어, `update_notes_open` 상태 유지)을 보여 주고, 설치된 앱·대기 APK 서명 지문(`update_signer_fingerprint`/`update_pending_signer_fingerprint`)을 표시합니다.
- **교차 감사 패치** — `isAllowedDownloadUrl`의 `*.githubusercontent.com` 와일드카드를 `objects.githubusercontent.com`·`release-assets.githubusercontent.com` 정확 일치로 축소, `DOWNLOAD_URL_MAX = 2048` 상수화(실제 GitHub 302 서명 `Location` 약 947자 통과), `Lang.format` 단일 패스 확인·회귀 테스트, 업데이트 확인 런타임 예외 시 `recordCheckFailure`로 실패 시각·`last_ok=false`·사유 기록.
- 자산: `PadFont-1.3.2.apk` + `PadFont-1.3.2.apk.sha256` · versionName `1.3.2` · versionCode `46`.
- 상세 릴리스 노트: [docs/releases/v1.3.2.md](docs/releases/v1.3.2.md).

## 변경점 (v1.3.1)

- **숫자 칸 입력 초안 보존 (`Draft`)** (`GlassLevel`, `PreviewSize`, `MainActivity`) — 미리보기 글꼴 크기(12~40 sp)·투명도 % 칸이 입력 중인 글자(빈 칸·범위 밖·`-0`)를 `GlassLevel.Draft`/`PreviewSize.Draft`로 보관해 onPause·재생성·언어/테마 전환·페이지 다시 그리기 뒤에도 입력 중 글자와 인라인 오류를 복원합니다(리스너 부착 전 `setText`라 적용 콜백 미호출, `rebuildingPage` 가드로 재빌드 포커스 이탈 무시). `draftText`는 공백 trim 후 4자 상한, 저장값 `-0`/`-000`/`+5`/`-5`는 숫자로 읽지 않고 기본값으로 돌립니다.
- **교차 감사 패치 (`LiquidGlassTabBar`, `AppUpdater`)** — 드래그 시작 첫 MOVE의 이중 경계 햅틱을 `wasDragging` 가드로 차단, 45 ms 스로틀 `boundaryHapticDue`, NaN·무한대 좌표 거부. `isAllowedCheckUrl`/`isAllowedDownloadUrl`/`isAllowedReleasePageUrl`/`isAllowedTagLocation`을 이 저장소 GitHub 경로·2048자·`hasUrlSafeChars`/`hasSafePath`/`isValidVersion`으로 강화. `fetchLatestTag` 중간 리다이렉트 최대 5홉 + `readHtmlTagScoped` 512 KB 상한 컷, `formatBytes` 십진 표기와 999,999 B → `1.00 MB` 경계 승격, 업데이트 카드/팝업 `APK 크기` 캡션(`update_apk_size` 6개 언어).
- **감사 수정** — `writeHereDoc` 실패 시 잘린 `.new`가 `font.sh`를 덮어쓰지 않도록 cat/chmod/mv 검사 + 실패 시 `.new` 삭제·`exit 12`; 첫 적용 부분 커밋이 남기던 `custom.ttf`·`xml` 누수 정리; `sanitizeDisplayName` 서로게이트 쌍(이모지) 절단 방지; 부팅 훅 `.new` 실패 정리.
- 자산: `PadFont-1.3.1.apk` + `PadFont-1.3.1.apk.sha256` · versionName `1.3.1` · versionCode `45`.
- 상세 릴리스 노트: [docs/releases/v1.3.1.md](docs/releases/v1.3.1.md).

## 변경점 (v1.3.0)

- **미리보기 글꼴 크기 (12~40 sp, 기본 22 sp)** (`PreviewSize`, `GlassLevel`, `MainActivity`, `Views`) — 설정 탭에 새 아코디언. 투명도 칸과 같은 공용 숫자 필드(`buildNumberFieldCard`)를 재사용해 숫자 탭 → 키패드 직접 편집, `[−]`/`[+]` 1 sp 스텝, `[고르기]` 12~40 `NumberPicker` 휠(내부 입력·`[확인]` 재검증), 슬라이더(12 sp~40 sp), 범위 밖(11·41·150)·비숫자·빈 값 즉시 인라인 오류 + 토스트·적용 차단. 유효한 값은 `preview_sp`에 저장되고 홈의 큰 미리보기(`Views.heroSample(..., sp)`)와 내 문장 비교 두 패널(`comparePanel(..., sp)`)에 함께 적용됩니다. `GlassLevel.validateRangedInput` / `rangedInputValue`로 0~100 %와 12~40 sp가 같은 규칙을 공유합니다.
- **API 확인 요청 수동 5홉 리다이렉트 (`AppUpdater`)** — `httpGetString`이 플랫폼 자동 리다이렉트를 쓰던 마지막 지점을 없애고 `httpGetFollowing`으로 통합했습니다. 매 홉(첫 URL 포함)을 `isAllowedCheckUrl`(https `api.github.com`의 `/repos/WaraGe/PadFont/...`만, userinfo·비표준 포트·`..` 경로·제어 문자 거부)로 검증하고 최대 5회 요청(4회 리다이렉트)까지 따라갑니다. `httpGetAllowedString`(다운로드 `.sha256`)도 같은 함수를 씁니다. 자동 리다이렉트용 `open()` 헬퍼는 삭제했습니다.
- **감사 수정** — ① `LiquidGlassTabBarModel.crossedBoundary`가 같은 탭 칸 안을 움직일 때도(예: 1.1 → 1.9) 경계를 지난 것으로 보고 `CLOCK_TICK` 햅틱을 울리던 버그 수정(이제 `floor`가 바뀔 때만). ② `isAllowedTagLocation`이 `//evil.example/...`(protocol-relative)나 다른 저장소의 `/Other/Repo/releases/tag/v1` 같은 루트 상대 Location을 통과시키던 문제를 이 저장소의 `/WaraGe/PadFont/releases/tag/` 경로만 허용하도록 수정. ③ `FontRepository.restoreScript(deleteSaved=true)`가 `/data/adb/padfont/prev`·`prev.tmp` 롤백 스냅숏(최대 48 MB)을 남기던 누수 제거. ④ `sanitizeDisplayName`이 ANSI·양방향·제어 문자를 `Diagnostics.clean`으로 정제. ⑤ 실패한 폰트 선택이 화면의 이전 미리보기 상태(`pickedFile`/`pickedName`/`pickedInfo`)를 지우던 문제 수정(디스크 캐시는 v1.2.9에서 보존됨). ⑥ 시작 시 남은 `picked-font.ttf.tmp` 삭제, ⑦ 문서 제공자 표시 이름과 저장된 표시 이름을 `Diagnostics.clip(…, 80)`으로 정제.
- **문자열 9키 × 6개 언어** — `num_range_sp`, `preview_size_title`, `preview_size_summary`, `preview_size_scope`, `preview_size_slider_desc`, `preview_size_hint`, `preview_size_caption`, `a11y_num_dec_sp`, `a11y_num_inc_sp`.
- 자산: `PadFont-1.3.0.apk` + `PadFont-1.3.0.apk.sha256` · versionName `1.3.0` · versionCode `44`.
- 상세 릴리스 노트: [docs/releases/v1.3.0.md](docs/releases/v1.3.0.md).

## 변경점 (v1.2.9)

- **숫자 입력 통일 (`GlassLevel`, `MainActivity`, `Views`)** — 하단 바·카드 투명도 % 칸: 숫자 자체를 탭해 숫자 키패드로 직접 편집(`EditText`, `FOCUS_BLOCK_DESCENDANTS` 없음), `[−]`/`[+]` 1% 스텝, `[고르기]` 0~100 `NumberPicker` 휠(휠 내부 텍스트와 `[확인]` 재검증). `GlassLevel.validateInput`이 범위 밖(101·150·1000)·비숫자(-1, 4.5, abc)·빈 값을 구분하고 조용히 클램프하지 않으며, 즉시 "잘못된 값입니다 (허용 범위: 0~100%)." 인라인 오류(polite 라이브 리전) + 토스트를 띄우고 적용·저장을 막습니다.
- **업데이트 카드 (`AppUpdater`, `MainActivity`)** — `parseLatestRelease`가 로드 시점에 `browser_download_url`을 `isAllowedDownloadUrl`로 미리 검증(허용되지 않는 자산은 버림)하고 `html_url`도 검증합니다. `fetchLatestTag`는 200 본문에서 이 저장소 `/releases/tag/<tag>` 경로만·유효 버전만 읽고(`tagFromLatestPageBody`), 리다이렉트 `Location`도 이 저장소의 https 릴리스 경로로 제한합니다(`isAllowedTagLocation`). 업데이트 카드에 검증된 릴리스 페이지 열기 버튼과 설치 대기 APK의 설치 요약(SHA-256 앞 12자 + 서명 일치/불일치/확인 불가)을 추가했습니다.
- **최근 선택 폰트 미리보기 유지** — 고른 폰트를 `picked-font.ttf.tmp`에 복사·검사한 뒤 rename으로 바꿔 실패한 선택이 이전 미리보기 캐시를 망가뜨리지 않게 했고, 표시 이름·크기를 저장해 앱을 다시 열면 히어로와 비교 미리보기에 그 폰트가 다시 보입니다.
- **FontMM 교훈: 제자리 truncate 금지** — `font.sh`는 `.new`에 쓴 뒤 `mv -f`로 교체합니다. `FontRepository.writeHereDoc`도 `.new` → `mv`로 원자적으로 씁니다. 소스 검증 테스트 추가.
- **교차 패치** — 탭 바 `isTapWithin`(바 밖·터치 슬롭 이상 뗀 탭 무시)·`ACTION_POINTER_UP` 취소·NaN 방어, 큰 글꼴 아코디언 제목 3줄·도움말 polite 라이브 리전/열림 낭독, 넓은 화면 상단 바 960 dp 클램프 정렬, 아이콘 라벨 큰 글꼴 2줄.
- 자산: `PadFont-1.2.9.apk` + `PadFont-1.2.9.apk.sha256` · versionName `1.2.9` · versionCode `43`.
- 상세 릴리스 노트: [docs/releases/v1.2.9.md](docs/releases/v1.2.9.md).

## 변경점 (v1.2.8)

- **상태 유지 (`Views`, `MainActivity`, `ScrollAnchor`)** — `?` 도움말 열림을 `help.<key>`에 저장·복원(× 아이콘·본문·설명·툴팁), 섹션 앵커 스크롤(`ScrollAnchor`, `anchorIndex`/`anchorOffset`, 클램프)로 회전·재확인·다크모드 전환에도 보던 섹션 유지. 탭 전환 시에만 맨 위로 이동.
- **큰 글꼴 히어로 자동 축소 + TalkBack (`HeroFit`, `Views`, `MainActivity`)** — 34 sp × 1.3 = 44.2 sp 상한, 28 sp 하한, fontScale별 SP 변환(2.0× → 14~22 sp). 아코디언 제목/펼치기 → `?` → 도움말 → 패널 순서 명시 + 패널 제목. 상태 점·힌트·스피너·헤더 로고는 TalkBack에서 숨김.
- **크리스탈 유리 유지 + 경계 틱 햅틱** — 선택 알약 알파 하한 라이트 26(0.102) / 다크 51(0.20), 드래그 중 탭 경계를 넘을 때 `CLOCK_TICK`(45 ms 간격).
- **참고 스킬 5종 심층 감사** — `AppUpdater` 수동 리다이렉트 5홉 + `isAllowedDownloadUrl`(https GitHub 릴리스 호스트만)·`httpGetAllowedString`·`isAllowedReleasePageUrl`, `Diagnostics` `Character.FORMAT` 규칙·U+2028/29·`clip/tail max ≤ 0 → ""`, `Guide.isWebUrl` https 전용 게이트, `summarizeNotes` 정제, `FontRepository` 커밋 전 `DIR/prev` 스냅숏 + 부분 커밋 실패 시 복원 + `failAndRollback` 온디바이스 저장 설정 확인(새 문자열 `repo_snapshot_failed` 6개 언어).
- 자산: `PadFont-1.2.8.apk` + `PadFont-1.2.8.apk.sha256` · versionName `1.2.8` · versionCode `42`.
- 상세 릴리스 노트: [docs/releases/v1.2.8.md](docs/releases/v1.2.8.md).

## 변경점 (v1.2.7)

- **전체 다 선명한 반투명 크리스탈 유리 탭바 (`UiTokens`)** — 서리 블러 0 % · 불투명 반전 알약 0 %: 바깥 캡슐 라이트 흰빛 0.22~0.35 / 다크 0.08~0.14 + 1 dp 헤어라인 + 1.5 dp 스펙큘러 림 + 상단 렌즈; 선택 알약 라이트 `rgba(0,0,0,0.09~0.14)` / 다크 `rgba(255,255,255,0.18~0.26)` + 1.25 dp 림 + 렌즈; 선택 글자 `#111111`/`#FFFFFF`, 1.07× 확대 · 감쇠 스프링 스냅 · 햅틱.
- **Nothing OS · 애플 설정 스타일 전면 리디자인** — 34 sp 볼드 히어로 + 22 sp 큰 샘플 문장 미리보기 + 핵심 캡슐 CTA 1개(`폰트 고르기`/`폰트 적용`) + 1 dp 구분선 행 · 접이식 아코디언 · `?` 도움말. 홈 4개 · 설정 6개 · 가이드 6개 아코디언, 기능 100 % 보존.
- **참고 스킬 5종 점검** — 공용 `RootRunner.failureDetail` 진단 문자열 정제 누락을 새 `Diagnostics`(`clean`/`clip`/`tail`)로 수정(font.sh stderr · lastStatus · savedName · 상태 오류 · 예외 메시지 포함), 삭제 헬퍼 정리, 접근성·폭 예산 테스트.
- 자산: `PadFont-1.2.7.apk` + `PadFont-1.2.7.apk.sha256` · versionName `1.2.7` · versionCode `41`.
- 상세 릴리스 노트: [docs/releases/v1.2.7.md](docs/releases/v1.2.7.md).

## 변경점 (v1.2.6)

- **네이티브 리퀴드 글래스 플로팅 탭 바 (`LiquidGlassTabBar` · `LiquidGlassTabBarModel`)** — 바깥 28dp − 패딩 4dp = 선택 알약 24dp 동심원, 드래그 선택, 잡는 순간 1.05배 확대, 탄성 스냅(스프링 220/16/0.8), API 31+ RenderEffect 블러 → 반투명 단색 → 100% 맑은 테두리 3단계 폴백(그라데이션 0%), 탭 위를 지나는 동안 아이콘 살짝 확대.
- **leem0gi 릴스 공식 9가지 (`UiSpec`)** — 동심원 모서리(카드 24/16→8dp), 그림자 1~2단계, 강조색은 핵심 CTA 한 곳만(`Views.selectedButton`), 아이콘 1세트 통일, 여백 8·16·24dp만, 같은 묶음 8dp/묶음 사이 24dp, 왼쪽 시작선 통일, 터치 영역 48×48dp, 인접 버튼 8dp 간격.
- **내 문장 비교 → 적용 확인 대화상자** — 문장·cmap 누락 요약·누락 문자 분류 보기(`GlyphClass`).
- **복구 상태 검증 심화** — 부팅 훅 헤더·실행 권한 확인, 마지막 적용·복구 시각 행.
- **ColorOS 17 발굴** — `OPSans-En` 영문 경로·`font_fallback.xml` 감지 표시, Play 스토어/Chrome/Gmail 다운로드 폰트 우회 경고.
- 자산: `PadFont-1.2.6.apk` + `PadFont-1.2.6.apk.sha256` · versionName `1.2.6` · versionCode `40`.
- 상세 릴리스 노트: [docs/releases/v1.2.6.md](docs/releases/v1.2.6.md).

## 변경점 (v1.2.5)

- **내 문장 비교(이슈 #1)** — 한 줄 문장을 기본 글꼴(현재 시스템)과 선택한 폰트로 같은 크기(18sp) 비교합니다. 받침·₩·℃·화살표·숫자·혼합 예시 칩, cmap에 없는 글자는 대체 글꼴 경고, 입력 문장 미저장.
- **복구 상태(이슈 #1 후속)** — 적용 전 백업·적용 후 복구 확인(실제 마운트 vs `font.sh` 기록)·재부팅 후 재적용(부팅 훅) 행 3개.
- **감사 수정** — 롤백 중 부팅 훅 보존, 엄격 JSON/SHA-256/태그 파서와 안전한 업데이트 자산 이름(`safeApkName`), 영문만 범위 한글 덮어쓰기 경고, 접이식 설정, 순수 `#FFFFFF`/`#000000` 배경.
- 자산: `PadFont-1.2.5.apk` + `PadFont-1.2.5.apk.sha256` · versionName `1.2.5` · versionCode `39`.
- 상세 릴리스 노트: [docs/releases/v1.2.5.md](docs/releases/v1.2.5.md).

## 변경점 (v1.2.4)

- **자동 테마 전환을 작업 중에는 연기** — '자동' 테마에서 기기 라이트/다크가 바뀌면 `onConfigurationChanged`가 `recreate()`를 불렀는데, `busy`(폰트 적용·순정 복구·재적용·소프트 리부팅)나 `checkingItem`(준비 항목 재확인) 중이면 작업 화면이 파괴돼 결과가 버려지고 새 화면에서 두 번째 적용이 겹칠 수 있었습니다. 이제 `pendingThemeRecreate`에 기록했다가 작업 종료 후 `render()`가 한 번만 재생성하며, 성공 후 소프트 리부팅 대화상자는 곧 파괴될 화면에 띄우지 않습니다.
- 자산: `PadFont-1.2.4.apk` + `PadFont-1.2.4.apk.sha256` · versionName `1.2.4` · versionCode `38`.
- 상세 릴리스 노트: [docs/releases/v1.2.4.md](docs/releases/v1.2.4.md).

## 변경점 (v1.2.3)

- **슬라이더 스크롤·오터치 수정** — `GlassSeekBar`가 `ACTION_DOWN`에서 `requestDisallowInterceptTouchEvent(true)`와 값 점프를 하던 것을 `GlassSliderGesture`(AbsSeekBar 동작)로 바꿨습니다. 터치 슬롭을 넘는 가로 이동만 드래그(`START_DRAG` → 드래그 요청 + 첫 값), 세로 우세 이동은 부모 ScrollView에 양보(`YIELD`), 드래그 없는 UP은 탭-시크(`TAP`), CANCEL은 드래그 종료.
- 자산: `PadFont-1.2.3.apk` + `PadFont-1.2.3.apk.sha256` · versionName `1.2.3` · versionCode `37`.
- 상세 릴리스 노트: [docs/releases/v1.2.3.md](docs/releases/v1.2.3.md).

## 변경점 (v1.2.2)

- **배경 원복**: `AmbientBackground`의 색깔 세로 그라데이션과 광원 오브 4개를 전부 제거하고 **라이트 `#F5F6F8` 오프화이트 / 다크 `#0E1014` 딥 뉴트럴 다크 단색**만 그립니다. `op_background`도 같은 색으로 맞춰 창·상태 표시줄·내비게이션 바가 이음매 없이 이어집니다.
- v1.2.1 유지: 하단 바 100% 투명 유리·도크 블러 자동 소멸, 카드/도크 2개 분리 슬라이더(기본 도크 35% · 카드 20%), 업데이트 팝업·다이얼로그 불투명 고정(`DIALOG_FIXED_PERCENT = 0`), 커스텀 `GlassSeekBar`, 라이트 모드 대비 보강.
- 상세 릴리스 노트: [docs/releases/v1.2.2.md](docs/releases/v1.2.2.md).

## 변경점 (v1.2.1)

- 투명도 슬라이더 분리: 설정의 **하단 바 투명도**(캡슐 바·선택 인디케이터·도크 블러만, `dock_glass_pct`, 기본 35%)와 **카드 투명도**(카드·업데이트 팝업만, `card_glass_pct`, 기본 20%). v1.2의 단일 값(`glass`)은 하단 바로만 마이그레이션됩니다.
- 100% = 진짜 맑은 투명 유리: 종류별 alpha 곡선(0% 255 → 100% 0), 100%에서 fill·sheen·bounce·gloss·도크 블러 꺼짐, 그림자는 `clipOutPath`로 유리 바깥에만. 업데이트 팝업은 최대 40%로 제한.
- `AmbientBackground`(라이트/다크 그라데이션 + 광원 오브 4개), 커스텀 `GlassSeekBar`(20dp 여백의 원형 손잡이 + 둥근 트랙 + 상단 우측 `XX%`), 라이트 모드 대비 강화(`op_text_muted` #566270, `op_track`).
- 상세 릴리스 노트: [docs/releases/v1.2.1.md](docs/releases/v1.2.1.md).

## 변경점 (v1.2)

- **실행 시 업데이트 팝업 + ON/OFF 토글** — 설정 → 앱 업데이트 카드의 "실행 시 업데이트 알림 팝업" 스위치(기본 ON)가 켜져 있으면 앱을 열 때마다 조용히 확인해 새 버전이 있으면 바로 팝업으로 안내합니다. 끄면 자동 팝업 없이 수동 [지금 업데이트 확인]과 일일 자동 확인만 동작합니다. 같은 버전 "나중에" 스누즈·재생성 시 무한 팝업 방지·`checkShowsBusy`/`SingleFlight` 규칙은 유지하고, 403·오프라인 자동 실패는 조용히 무시합니다.
- **Liquid Glass 0~100% 투명도 슬라이더** — 3단계 버튼을 SeekBar로 교체, 드래그 중 실시간 `%` 표시·즉시 반영·저장. 0%=불투명 ~ 100%=완전 투명, 기존 `clear`/`medium`/`dense`는 41%/23%/9%로 변환됩니다.
- **고급 유리 질감·UI 정돈** — 상단 sheen + 하단 bounce, 4스톱 틴트, 0.75dp 그라데이션 내측 테두리, 5겹 그림자 + contact shadow, 카드·타이포·버튼 여백 정돈, 도크 74dp·페이지 하단 여백 140dp.
- 상세 릴리스 노트: [docs/releases/v1.2.md](docs/releases/v1.2.md).

## 변경점 (v1.1.9)

- **조용한 일일 자동 확인이 재생성 화면에서 busy 상태를 띄우던 문제** (`MainActivity.startCheck`, `AppUpdater.checkShowsBusy`) — v1.1.8의 `startCheck()`는 `manual`/`installAfter`를 보기 전에 `updateChecking=true`·`updateMessage=""`·설정 카드 `render()`를 먼저 실행했습니다. 그래서 24시간이 지난 일일 자동 확인(`manual=false`, `installAfter=false`)이 진행 중일 때 테마·언어 전환 등으로 화면이 재생성되면, 새 설정 화면의 `maybeAutoCheckUpdate()`가 그 확인을 조용히 이어받으면서 "업데이트를 확인하는 중…"과 비활성화된 [지금 업데이트 확인]·[업데이트 설치] 버튼을 보여줬습니다(버튼 활성 조건 `running = updateChecking || updateDownloading`). 이제 busy 상태는 `AppUpdater.checkShowsBusy(manual, installAfter)`가 참일 때(수동 확인·확인 후 설치)에만 설정되고, 조용한 자동 확인은 단일 슬롯(`UPDATE_CHECK`)만 공유하며 UI 상태를 건드리지 않습니다(PadCTS `checkQuiet` 동등). `lastUpdateCheckMs`는 살아 있는 화면이 결과를 받은 뒤에만 기록되므로, 재생성 화면이 이어받지 못한 경우에도 다음 실행에서 24시간 확인이 그대로 다시 돕니다.
- 자산: `PadFont-1.1.9.apk` + `PadFont-1.1.9.apk.sha256` · versionName `1.1.9` · versionCode `33`.
- 상세 릴리스 노트: [docs/releases/v1.1.9.md](docs/releases/v1.1.9.md).

## 변경점 (v1.1.8)

- **업데이트 확인 중 화면 재생성 이어받기** — 확인(수동 [업데이트 확인]·확인 후 설치·일일 자동)을 프로세스 공용 `UPDATE_CHECK`(`SingleFlight`)와 `UPDATE_CHECK_WORKER`로 옮기고, `MainActivity.onCreate`의 `adoptUpdateCheck()`가 진행 중인 수동 확인·확인 후 설치의 busy 상태와 콜백을 이어받습니다. `checkForUpdate()`/`checkThenInstall()`은 `startCheck()`로 합쳤고, 확인 결과 처리·대화상자·`startUpdate()` 연결은 `checkDelivery()`가 그대로 수행합니다. 인스턴스 `updateWorker`는 제거했습니다.
- 자산: `PadFont-1.1.8.apk` + `PadFont-1.1.8.apk.sha256` · versionName `1.1.8` · versionCode `32`.
- 상세 릴리스 노트: [docs/releases/v1.1.8.md](docs/releases/v1.1.8.md).

## 변경점 (v1.1.7)

- **업데이트 다운로드 중 화면 재생성 이어받기** (`SingleFlight`, `MainActivity`) — 다운로드는 프로세스 공용 `UPDATE_DOWNLOAD_WORKER`에서 실행되고, `onCreate()`의 `adoptUpdateDownload()`가 진행 중인 작업의 완료 콜백을 이어받습니다. 백그라운드 작업이 끝난 뒤 메인 스레드 전달 직전(`DELIVERING`)까지 슬롯을 열어 두어 그 창에서 재생성돼도 검증된 APK가 `beginInstall()`로 이어집니다.
- **좁은 창 3열 투명도 버튼·차단 다이얼로그 정리** (`Views.actions`, `Views.buttonColumn`, `NarrowLayout.buttonTextBudgetDp`) — 360~480 dp에서 3열 가로 버튼의 글자 폭은 53~93 dp뿐이어서 러시아어 "✓ Прозрачный"(108 dp)이 두 줄로 접혔습니다. 600 dp 미만에서는 `Views.actions()` 세로 배치, 설치 차단 다이얼로그 버튼은 `Views.buttonColumn()`으로 항상 세로 배치합니다.
- 자산: `PadFont-1.1.7.apk` + `PadFont-1.1.7.apk.sha256` · versionName `1.1.7` · versionCode `31`.
- 상세 릴리스 노트: [docs/releases/v1.1.7.md](docs/releases/v1.1.7.md).

## 변경점 (v1.1.6)

- **좁은 창(360~480 dp) 6개 언어 레이아웃** (`NarrowLayout`) — 아이콘 5열은 360 dp에서 셀 ~58 dp로 태국어 "ไทเทเนียม"(≈ 96 dp)·일본어 "バーガンディ"(≈ 72 dp) 라벨이 잘려 560 dp 미만에서 3열(3+2, 빈 스페이서)로 바꿨습니다. 준비 상태 행은 600 dp 미만에서 pill을 라벨 아래로 내리고(라벨 최대 2줄) 러시아어 긴 pill에 라벨이 눌리지 않게 했으며, 글꼴 정보 칩은 `Views.chipFlow()`(줄바꿈 `FlowLayout`)로, 가이드 링크 버튼은 좁은 창에서 `Views.actions()` 세로 배치로 바꿨습니다.
- **설치 화면 직접 실행** (`MainActivity.launchInstaller`) — Android 11+ 패키지 가시성에 걸리는 `Intent.resolveActivity()` 게이트를 제거하고 파일을 다시 확인한 뒤 `startActivity()`를 바로 실행, `ActivityNotFoundException`은 `update_no_installer`로 안내합니다.
- **감사 정합 확인** — `UpdateFileProvider.getType()`은 검증된 파일에서만 APK MIME(없으면 null), `launchInstaller()`가 파일을 재확인해 일관됩니다. `RootRunner`는 stdout/stderr 동시 drain(교착 없음)·8~90초 타임아웃, `FontRepository` 타임아웃 적정. 업스트림 변동 없음.
- 자산: `PadFont-1.1.6.apk` + `PadFont-1.1.6.apk.sha256` · versionName `1.1.6` · versionCode `30`.
- 상세 릴리스 노트: [docs/releases/v1.1.6.md](docs/releases/v1.1.6.md).

## 변경점 (v1.1.5)

- **옛 업데이트 APK 정리** (`AppUpdater.pruneUpdateDownloads`) — 새 APK의 SHA-256 검증을 통과한 직후와 업데이트 설치가 확인된 `reconcileUpdateState()`에서 `cache/updates`의 옛 `PadFont-*.apk`·`*.part`를 지웁니다(설치 중인 검증 APK와 관련 없는 파일은 유지). 이전에는 업데이트마다 약 0.5 MB가 계속 쌓였습니다.
- **`downloadToFile()` 부분 파일·교체 안전** — `.part` 삭제를 모든 실패(RuntimeException/Error 포함)로 넓혔고, 기존 APK가 있으면 먼저 지우지 않고 rename으로 바로 덮어씁니다(실패 시 이전 검증 APK 보존).
- **`UpdateFileProvider.query()`** — null 대신 `_display_name`·`_size`를 돌려주는 정리된 `MatrixCursor`를 반환하고 `_data` 등 알 수 없는 열은 null 값으로 둡니다(`sanitizeProjection`).
- **6개 언어 조합 자동 검증** — placeholder 형식화 누수·`Lang.f` 호출부 인자 수·ThemeMode/IconChoice/Tabs/GlassLevel 라벨 해석·아이콘(5열 12sp)/탭(3열 11sp) 라벨 폭 예산을 6개 언어 전부 자동 검사.
- 상세 릴리스 노트: [docs/releases/v1.1.5.md](docs/releases/v1.1.5.md).

## 변경점 (v1.1.4)

- **적용 준비(prep) 단계에서 부팅 훅이 사라지던 문제** (versionCode 28 · versionName `1.1.4`) — `FontRepository.apply()` 1단계(prep)가 저장된 설정이 있을 때도 일반 `font.sh restore`를 실행해 `/data/adb/post-fs-data.d/padfont.sh` 부팅 훅을 적용 시작 시점에 지웠습니다. prep 이후 마지막 정식 `apply` 전까지 앱 프로세스가 죽으면 저장된 폰트가 언마운트된 채 훅도 없어 콜드 리부트 뒤 자동 적용이 되지 않았습니다(v1.1.2가 커밋 구간에 고친 것과 같은 문제가 앞 구간에 남아 있었음). 이제 저장된 설정(`custom.ttf` + `mounts.list`)이 있으면 `FONT_KEEP_HOOK=1`로 복구하고, 저장된 폰트가 없을 때만 훅을 지웁니다(`FontRepository.applyPrepScript`).
- **업데이트 다운로드 중 화면 재생성으로 상태가 꼬이던 문제** — 테마·언어·아이콘 전환이나 시스템 다크 모드 변경으로 액티비티가 재생성되면 이전 인스턴스의 `updateWorker`가 종료되고 UI 콜백도 버려지는데, “다운로드 중…” 문구만 저장돼 남아 `updateDownloading=false`인데도 진행 중처럼 보이고 다시 다운로드를 유도했습니다. `update_active`를 저장해 재생성 직후 한 번 중단된 문구를 지우고, 다운로드 중에는 `working()`이 테마·언어·아이콘 전환을 막습니다.
- **감사 결과 변경 없음** — `post-fs-data.d` 훅: KernelSU는 `post-fs-data` 단계(zygote 시작 전, 최대 10초 블로킹)에서 `post-fs-data.d`의 실행 가능(`chmod 755`) 스크립트를 KSU 도메인(`su`, allow-all)에서 실행하고 `setprop`만 금지합니다. 훅은 `setprop`을 쓰지 않고 zygote 이전에 마운트해야 폰트 XML이 반영되므로 `service.d`(late_start service, zygote 이후)로 옮기지 않습니다. `FontInspector`/`FontRepository`의 손상·압축(WOFF)·큰 폰트(48MB 상한)·특수 문자 파일명·저장 공간 부족 롤백 경로와 `InstallCheck`도 점검했으나 새 결함은 없었습니다.
- 상세 릴리스 노트: [docs/releases/v1.1.4.md](docs/releases/v1.1.4.md).

## 변경점 (v1.1.3)

- **서명 회전(lineage) 부분집합 비교** (versionCode 27 · versionName `1.1.3`) — 설치된 앱의 서명 지문이 APK 서명 이력(`getSigningCertificateHistory()`)에 포함되면 호환으로 봅니다(`InstallCheck.signersCoverInstalled`). 키가 회전된 APK를 “서명키가 달라 덮어쓸 수 없다”고 잘못 막지 않습니다. 무관한 키는 계속 차단합니다.
- 상세 릴리스 노트: [docs/releases/v1.1.3.md](docs/releases/v1.1.3.md).

## 변경점 (v1.1.2)

- **EBUSY 복구 구간의 부팅 훅 보존** (versionCode 26 · versionName `1.1.2`) — 커밋 순서 `font.sh restore` → `mv` → `font.sh apply`에서 `restore`가 `/data/adb/post-fs-data.d/padfont.sh` 부팅 훅까지 지워, `mv`·마지막 `apply` 사이에 프로세스가 죽거나 마지막 `apply`가 실패하면 콜드 리부트 뒤 저장된 폰트가 자동 적용되지 않았습니다. `commitUnmountScript()`가 `FONT_KEEP_HOOK=1`로 복구를 실행해 훅을 유지합니다(일반 [순정 복구]는 그대로 훅을 삭제).
- 상세 릴리스 노트: [docs/releases/v1.1.2.md](docs/releases/v1.1.2.md).

## 변경점 (v1.1.1)

- **정식 v1.1.1 출시** (versionCode 25 · versionName `1.1.1`) — 원래 서명키(`408e290b…fd239d`) 유지.
- **인앱 업데이트 수정**: ① 팝업에서 ‘나중에’를 누르면 같은 버전을 다시 설치할 방법이 없던 문제 수정(수동 확인은 항상 팝업을 다시 열고, 업데이트 카드에 **업데이트 설치** 기본 버튼 상시 표시) ② 새 서명키 `v1.0`(versionCode 23)이 깔린 기기에서 서명 불일치로 설치가 거부되던 문제 — 설치 전에 감지해 순정 복구→삭제→재설치 안내 다이얼로그 표시(다운그레이드·패키지 불일치도 같은 안내) ③ GitHub API 403(속도 제한) 시 `github.com/releases/latest` 리다이렉트로 최신 태그를 읽는 폴백 ④ `.sha256` 자산 해시와 API `digest` 상호 대조, `ClipData` URI 권한 전달, 설치 권한 설정 왕복 시 APK 기억(`update_pending_apk`).
- **앱 아이콘 연동**: 아이콘을 바꾸면 런처 아이콘과 앱 안 상단 헤더 로고가 함께 바뀝니다.
- **테마 자동(시스템)**: 자동(시스템) · 다크 · 라이트 3가지. 자동은 기기의 다크 모드 설정(`UI_MODE_NIGHT_MASK`)을 따르며, 시스템 전환 시 화면·Liquid Glass·하단 도크·상태바 아이콘 색·다이얼로그 테마가 함께 바뀝니다. 6개 언어 라벨·설명 추가.
- 상세 릴리스 노트: [docs/releases/v1.1.1.md](docs/releases/v1.1.1.md).

## 변경점 (v1.1)

- **정식 v1.1 출시** (versionCode 24 · versionName `1.1`) — **원래 서명키 복원**(`408e290b…fd239d`, v0.1.0 ~ v1.0.0과 동일). `v1.0.0`·`v0.2.x`에서 덮어쓰기 업데이트 가능. 새 서명키로 올라갔던 `v1.0`(2026-12-25 01:05 KST) 설치자는 순정 복구 → 소프트 리부팅 → 기존 앱 삭제 후 설치.
- **v1.0 개선사항 포함**: 다크 모드 상태 카드 하얀색 표시 수정(RuntimeShader `half4(a, a, a, a)` 프리멀티플라이드 알파, sheen·림·하이라이트 조정, 중성 검정 팔레트), 하단 도크 배경 블러(`GlassDock`, `RenderEffect` 12dp, API 31+) · 스크롤 자동 숨김(아래 14dp → 170ms 숨김, 위 6dp → 215ms 표시), 한국어 설명서 정리.
- 상세 릴리스 노트: [docs/releases/v1.1.md](docs/releases/v1.1.md).

## 변경점 (v1.0.0)

- **정식 v1.0.0 출시** (versionCode 22) — **OPD2515 · ColorOS 17 실기기에서 폰트 적용 + 소프트 리부팅 성공 확인**.
- **Liquid Glass UI + 3탭 정리**: 하단 플로팅 캡슐 네비게이션 바(홈/적용 · 설정 · 가이드), `LiquidGlassDrawable`(반투명 틴트 · sheen 하이라이트 · 1dp 스페큘러 테두리 · 외곽 그림자 · 200ms 슬라이딩 인디케이터 · API 33+ RuntimeShader 광택 + 안전 폴백), Glass 투명도 3단계.
- **앱 내 업데이트**: GitHub 최신 정식 릴리스 확인(8초 타임아웃 · 앱 실행 시 하루 1회 자동 + 설정 탭 수동 확인) → Liquid Glass 팝업(현재/새 버전 · 변경점 최대 6줄) → APK 다운로드 → **SHA-256 검증** → `Install unknown apps` 안내 → `UpdateFileProvider`(순수 Java `ContentProvider`, `cache/updates/*.apk`만 제공)로 설치 화면 실행.
- **권한**: `INTERNET` + `REQUEST_INSTALL_PACKAGES` 정확히 2개(둘 다 앱 내 업데이트 전용) · 훅 0개 · `/system` 무수정 원칙 유지.
- **문서 정리**: 6개 언어 README를 v1.0.0 기준으로 정돈하고 과거 변경점(v0.1.0 ~ v0.2.10)은 [CHANGELOG.md](CHANGELOG.md)로 분리했습니다. 상세 릴리스 노트는 [docs/releases/v1.0.0.md](docs/releases/v1.0.0.md).

---
## 라이선스

GPL-3.0-only. 자세한 제3자 고지는 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)를 참고하세요.
