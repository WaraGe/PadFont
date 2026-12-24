# PadFont

한국어 | [English](docs/README.en.md) | [中文](docs/README.zh.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

<img src="docs/icon.png" width="108" align="right" alt="PadFont 아이콘" style="border-radius:24px;">

OPPO Pad Mini (OPD2515 · ColorOS 17)에서 **임시 루팅(`su`)만으로 시스템 폰트를 바꾸는** 경량 안드로이드 앱입니다.

- **Xposed · Vector · Zygisk · 런처 훅 전부 없음** — Ember(`wolfdate25/ember`)에서 발생하던 `system_server`(`oplus.fg`) `DeadObjectException` 소프트 리부트 크래시의 원인이던 훅 계열 코드를 완전히 배제했습니다.
- **권한 0개** — `INTERNET`조차 요청하지 않습니다. 루트는 오직 `su -c` 명령 실행에만 사용합니다.
- **`/system` 파티션 무수정** — 글꼴 파일과 패치한 폰트 XML을 임시 `mount --bind`로 덮어쓰기만 합니다. **완전 재부팅하면 항상 순정 폰트로 자동 복귀**하므로 벽돌(bootloop) 위험이 없습니다.
- UI/UX는 Ember의 디자인 시스템(시맨틱 팔레트, **다크 기본 + 라이트 토글**, 둥근 카드, 상태 필(pill), 콜아웃, 읽기 좋은 타입 스케일)을 그대로 계승했습니다.
- 앱 아이콘: **5종 커스텀 아이콘 선택 가능** — 앰버(기본, 옵시디언 슬레이트 + 빛나는 앰버 `A` × 만년필 촉) · 코발트 · 세이지 · 티타늄 · 버건디. 앱 안 `ICON · 앱 아이콘` 카드에서 누르면 `<activity-alias>` 전환으로 런처 아이콘이 즉시 바뀝니다. 어댑티브 아이콘 · 모노크롬(테마 아이콘) 지원, WebP 인코딩으로 5종 전체가 기존 PNG 1종보다 용량이 작습니다.
- **6개 언어 지원** — 한국어 · English · 中文 · 日本語 · Русский · ไทย. 기기 언어를 따르는 자동 모드(지원하지 않는 언어는 항상 English)와 `LANGUAGE · 언어` 카드에서 직접 고르기 모두 지원합니다. [English](docs/README.en.md) · [中文](docs/README.zh.md) · [日本語](docs/README.ja.md) · [Русский](docs/README.ru.md) · [ไทย](docs/README.th.md)

버전: **v0.2.3** (실기기 검증 전 프리릴리스 · 6개 언어 지원 + 스크롤 복원 적용 시점 수정 패치)

---

## 사용법 (3단계)

1. **Shark-en v2.6.1**로 임시 루팅하고 **KernelSU v3.3.1**에서 PadFont의 `su` 요청을 허용합니다.
2. PadFont에서 폰트(`.ttf` / `.otf`)를 고르고 **적용 범위**(`한글 + 영문` / `한글만` / `영문만`)를 선택한 뒤 **[폰트 적용]**을 누릅니다.
3. **[소프트 리부팅]**을 누르면 10~20초 뒤 시스템 전체에 적용됩니다.

> ⚠️ **일반 재부팅(전원 껐다 켜기)은 쓰지 마세요.** 임시 루팅이 풀리면서 폰트도 순정으로 돌아갑니다.
> 폰트 적용에는 반드시 **소프트 리부팅**(상단 아이콘 또는 실행 카드의 버튼)만 사용하세요.
> 다시 임시 루팅한 뒤 **[저장된 폰트 재적용]**을 누르면 저장해 둔 폰트로 되돌릴 수 있습니다.

### 화면 구성

| 카드 | 내용 |
|---|---|
| Header | `PadFont` · 소프트 리부팅 아이콘 · 다크/라이트 테마 토글 · **`다시 확인`**(전체 상태 재확인) |
| LANGUAGE · 언어 | `자동 (기기 언어)` + `한국어` · `English` · `中文` · `日本語` · `Русский` · `ไทย` 6개 언어를 각자 자기 언어명으로 표시. 탭하면 `SharedPreferences("ui").lang`에 저장하고 즉시 `recreate()`로 전체 화면 전환(루트 작업 중에는 잠금) |
| STATUS · 지금 상태 | **`N/M 준비됨` 요약 배지**(부족하면 `N/M · 조치 필요` + 이유) + 탭 가능한 4개 체크 항목: `임시 루팅 (su)` · `마운트 · 폴더 쓰기` · `적용 폰트 · 백업` · `SELinux`. 각 줄은 상태 점·짧은 보조 문구·상태 필이고, **누르면 그 항목만 즉시 재검사**(ripple + 스피너 + `확인 중…` → 결과 콜아웃과 다음 행동 안내) |
| FONT · 폰트 선택 | `.ttf/.otf` 파일 선택(SAF), 파일명 제목 + **`패밀리 · <폰트 패밀리 이름>`**(name 테이블) + 형식(TTF/OTF)·가변/정적·용량·한글/영문 지원 칩, **실제 폰트로 그린 미리보기** (다람쥐 헌 쳇바퀴에 타고파 / 가나다라마바사 / The quick brown fox 0123456789) |
| SCOPE · 적용 범위 | 한글 + 영문 / 한글만 / 영문만 선택. 글리프가 없는 조합이면 경고를 띄우고 **폰트 적용 버튼을 잠급니다**(한글 없는 폰트로 `□□□` 방지) |
| APPLY · 실행 | 폰트 적용 · 순정 복구 · 소프트 리부팅 · 저장된 폰트 재적용, 진행 표시, 결과/오류 콜아웃 |
| ICON · 앱 아이콘 | 5종 미리보기 썸네일(`앰버`·`코발트`·`세이지`·`티타늄`·`버건디`) 중 탭해서 런처 아이콘 선택. 선택 항목은 primary 테두리 + 체크 배지, `<activity-alias>` 5개 중 선택한 1개만 활성화(SharedPreferences 저장, 일부 런처는 반영까지 몇 초) |
| GUIDE | Shark-en 임시 루팅 3단계, 일반 재부팅 금지 경고, 접이식 "알아두면 좋은 점" |

---

## 지원 언어 (6개)

- **한국어 (`ko`)** · **English (`en`)** · **中文 (`zh`)** · **日本語 (`ja`)** · **Русский (`ru`)** · **ไทย (`th`)**
- **자동 감지**: 저장된 선택값이 없거나 `자동 (기기 언어)`(`system`)이면 기기 로케일을 따릅니다.
  `zh-CN` · `zh-TW` · `zh-Hans` · `zh-Hant`는 모두 `zh`로 매칭되고, **위 6개 외의 언어(fr·de·es·vi·ar 등)는 항상 English(`en`)로 폴백**합니다.
- **직접 선택**: 앱 첫 카드인 `LANGUAGE · 언어` 카드에서 `자동 (기기 언어)` 또는 6개 언어 중 하나를 탭하면 `SharedPreferences("ui").lang`에 저장되고 화면이 즉시 그 언어로 다시 그려집니다. 직접 고른 값은 기기 언어보다 우선합니다.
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
# 1) 테스트 (JVM 396 + Lang 1989체크 + font.sh 드라이런 23체크 + CI 도우미 193체크)
sh tests/run-tests.sh

# 2) APK 빌드 → padfont-unsigned.apk
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) (선택) 서명
apksigner sign --ks padfont-release.jks --ks-key-alias padfont \
  --out PadFont-0.2.3.apk padfont-unsigned.apk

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

## 라이선스

GPL-3.0-only. 자세한 제3자 고지는 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)를 참고하세요.
