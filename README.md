# PadFont

<img src="docs/icon.png" width="108" align="right" alt="PadFont 아이콘" style="border-radius:24px;">

OPPO Pad Mini (OPD2515 · ColorOS 17)에서 **임시 루팅(`su`)만으로 시스템 폰트를 바꾸는** 경량 안드로이드 앱입니다.

- **Xposed · Vector · Zygisk · 런처 훅 전부 없음** — Ember(`wolfdate25/ember`)에서 발생하던 `system_server`(`oplus.fg`) `DeadObjectException` 소프트 리부트 크래시의 원인이던 훅 계열 코드를 완전히 배제했습니다.
- **권한 0개** — `INTERNET`조차 요청하지 않습니다. 루트는 오직 `su -c` 명령 실행에만 사용합니다.
- **`/system` 파티션 무수정** — 글꼴 파일과 패치한 폰트 XML을 임시 `mount --bind`로 덮어쓰기만 합니다. **완전 재부팅하면 항상 순정 폰트로 자동 복귀**하므로 벽돌(bootloop) 위험이 없습니다.
- UI/UX는 Ember의 디자인 시스템(시맨틱 팔레트, **다크 기본 + 라이트 토글**, 둥근 카드, 상태 필(pill), 콜아웃, 읽기 좋은 타입 스케일)을 그대로 계승했습니다.
- 앱 아이콘: 옵시디언 슬레이트 타일 위에 빛나는 앰버 `A` × 만년필 촉(Ember 로고와 같은 다크+앰버 계열). 어댑티브 아이콘 · 모노크롬(테마 아이콘) 지원.

버전: **v0.1.0** (실기기 검증 전 첫 공개 빌드)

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
| Header | `PadFont` · 소프트 리부팅 아이콘 · 다크/라이트 테마 토글 · 상태 새로고침 |
| STATUS · 지금 상태 | `임시 루팅 (su)` 필(연결됨 / 권한 필요), `현재 폰트` 필(순정 / 적용 중 · N개 마운트), `저장된 폰트` 필 + 마지막 적용 폰트명·범위·요약 |
| FONT · 폰트 선택 | `.ttf/.otf` 파일 선택(SAF), 형식·가변/정적·한글/영문 지원·용량 칩, **실제 폰트로 그린 미리보기** (다람쥐 헌 쳇바퀴에 타고파 / 가나다라마바사 / The quick brown fox 0123456789) |
| SCOPE · 적용 범위 | 한글 + 영문 / 한글만 / 영문만 선택. 글리프가 없는 조합이면 경고를 띄우고 **폰트 적용 버튼을 잠급니다**(한글 없는 폰트로 `□□□` 방지) |
| APPLY · 실행 | 폰트 적용 · 순정 복구 · 소프트 리부팅 · 저장된 폰트 재적용, 진행 표시, 결과/오류 콜아웃 |
| GUIDE | Shark-en 임시 루팅 3단계, 일반 재부팅 금지 경고, 접이식 "알아두면 좋은 점" |

---

## 동작 방식

```
/data/adb/padfont/                  ← PadFont 전용 스테이징 (Ember의 /data/adb/oppopilot/ 과 분리)
  font.sh                           ← apply | restore | status (앱 assets에서 배포)
  custom.ttf                        ← 선택한 폰트 사본
  xml/fonts.xml · font_fallback.xml · fonts_base.xml · fonts_ule.xml  ← 패치한 ColorOS 폰트 XML
  mounts.list                       ← src|dst 목록
  meta · status
/data/adb/post-fs-data.d/padfont.sh ← "# PadFont: system font" 헤더의 선택적 부팅 훅
```

적용 시 앱이 하는 일:

1. `su`로 이전 마운트를 해제(`font.sh restore`)하고 폰트 사본을 스테이징합니다.
2. `/system/bin/nsenter -t 1 -m`로 **PID 1 전역 마운트 네임스페이스**의 순정 폰트 XML 4개를 읽어 옵니다.
3. Java에서 XML을 패치하고(일본어·중국어·이모지·세리프 폴백은 그대로 보존) `mounts.list`에 대상 목록을 기록합니다.
4. `font.sh apply`가 각 파일을 `chmod 644` · `chown root:root` · `chcon u:object_r:system_file:s0` 후 `mount --bind`하고 `cmp -s`로 읽기 검증합니다. 실패하면 즉시 롤백합니다.

### 대상 파일

| 범위 | 마운트 대상 |
|---|---|
| 한글 + 영문 / 영문만 | `/system/fonts/Roboto-Regular.ttf`, `RobotoStatic-Regular.ttf`, `SysSans-En-Regular.ttf` + 기기에 **실제로 있을 때만** `OPSans-En-Regular.ttf`, `SysFont-Regular.ttf` |
| 한글만 | `/system/fonts/OplusOSUI-XThin.ttf` (한글 패밀리만 교체, 영문은 순정 유지) |
| 공통 | `/system/etc/font_fallback.xml`, `/system/etc/fonts.xml`, `/system_ext/etc/fonts_base.xml`, `/system_ext/etc/fonts_ule.xml` (기기에 있는 것만) |

- `font.sh`는 **허용 목록에 있는 대상**만 마운트하고, 소스는 `/data/adb/padfont/` 안의 파일만 허용합니다(`..` 경로 차단).
- 패치 규칙(`patchFontXml`, `ko` 패밀리 교체, `sans-serif`/`roboto`/`sans-serif-condensed`의 `supportedAxes` 조정)은 Ember가 실기기에서 검증한 규칙을 그대로 유지했습니다.
- **Google Play · Chrome · Gmail** 등은 자체 다운로드 폰트(`FontsProvider`)를 사용해 `/system/fonts`를 거치지 않으므로, 해당 앱 안의 글자는 원래 폰트가 유지될 수 있습니다(정상 동작).

---

## 빌드

Android SDK(platforms;android-35, build-tools;35.0.0)와 JDK 17만 있으면 됩니다. Gradle 의존성은 없습니다.

```bash
# 1) 테스트 (JVM 단위 테스트 + font.sh 드라이런)
sh tests/run-tests.sh

# 2) APK 빌드 → padfont-unsigned.apk
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) (선택) 서명
apksigner sign --ks padfont-release.jks --ks-key-alias padfont \
  --out PadFont-0.1.0.apk padfont-unsigned.apk
```

GitHub Actions(`.github/workflows/build.yml`)가 푸시마다 테스트 → 빌드 → 아티팩트 업로드를 수행합니다. (워크플로 사본을 `ci/build.yml`에도 두었습니다 — GitHub 연결 앱에 `workflows` 권한이 없을 때는 이 파일을 `.github/workflows/build.yml`로 한 번 옮겨 주세요.)
저장소 시크릿에 `PADFONT_KEYSTORE_BASE64`, `PADFONT_KEYSTORE_PASSWORD`, `PADFONT_KEY_ALIAS`, `PADFONT_KEY_PASSWORD`가 있으면 서명 APK까지 만들어 업로드합니다. **키스토어와 비밀번호는 절대 커밋하지 마세요.**

---

## 문제 해결

- **`su` 권한 필요** — Shark-en으로 임시 루팅 후 KernelSU 알림에서 PadFont를 허용하세요. 앱을 다시 열면 상태가 새로고침됩니다.
- **폰트가 적용되지 않음** — [폰트 적용] 후 반드시 [소프트 리부팅]을 해야 반영됩니다. 일반 재부팅은 순정으로 되돌립니다.
- **글자가 네모(□□□)로 보임** — 한글이 없는 폰트에 `한글 + 영문`/`한글만`을 선택한 경우입니다. 앱이 경고하며 버튼을 잠급니다. [순정 복구] → [소프트 리부팅]으로 즉시 되돌릴 수 있습니다.
- **앱이 이상해짐** — 완전 재부팅 한 번이면 항상 순정으로 돌아옵니다. `/system`은 수정되지 않습니다.
- **Ember 잔여물과 충돌 없음** — PadFont는 `/data/adb/padfont/`와 `/data/adb/post-fs-data.d/padfont.sh`만 사용합니다.

---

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
