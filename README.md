<div align="center">

# PadFont

**한국어** | [English](docs/README.en.md) | [简体中文](docs/README.zh-CN.md) | [繁體中文](docs/README.zh-TW.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

<img src="docs/icon.png" width="120" alt="PadFont 아이콘">

**OPPO Pad Mini(OPD2515 · ColorOS 17)의 시스템 글꼴을 TTF·OTF 파일로 바꾸는 앱**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadFont?label=release&color=B45309)](https://github.com/WaraGe/PadFont/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-B45309) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ 최신 버전 내려받기 (PadFont-2.0.2.apk)**](https://github.com/WaraGe/PadFont/releases/latest) · [변경 이력 (Releases)](https://github.com/WaraGe/PadFont/releases) · [상세 설치 가이드 (GUIDE-v1.0.md)](GUIDE-v1.0.md)

지금 버전은 **2.0.2** (versionCode 71) · 패키지 `dev.warage.padfont` · [상세 설치 가이드](GUIDE-v1.0.md)

</div>

---

<div align="center">

### 앱 아이콘 5종

앱 설정에서 고를 수 있는 런처 아이콘입니다(기본 **앰버** · 앱을 다시 설치하지 않고 바꿉니다).

<table>
  <tr>
    <td align="center"><img src="res/drawable-xxhdpi/ic_padfont_icon_amber.webp" width="88" alt="앰버 아이콘"><br><sub><b>앰버</b> (기본)</sub></td>
    <td align="center"><img src="res/drawable-xxhdpi/ic_padfont_icon_cobalt.webp" width="88" alt="코발트 아이콘"><br><sub><b>코발트</b></sub></td>
    <td align="center"><img src="res/drawable-xxhdpi/ic_padfont_icon_sage.webp" width="88" alt="세이지 아이콘"><br><sub><b>세이지</b></sub></td>
    <td align="center"><img src="res/drawable-xxhdpi/ic_padfont_icon_titanium.webp" width="88" alt="티타늄 아이콘"><br><sub><b>티타늄</b></sub></td>
    <td align="center"><img src="res/drawable-xxhdpi/ic_padfont_icon_burgundy.webp" width="88" alt="버건디 아이콘"><br><sub><b>버건디</b></sub></td>
  </tr>
</table>

</div>

---

## 주요 기능

| 기능 | 설명 |
|---|---|
| **폰트 변경** | 태블릿에 저장한 `.ttf`/`.otf`를 골라 예문으로 미리 본 뒤 시스템 글꼴로 적용합니다. 적용 범위는 **한글 + 영문 / 한글만 / 영문만** 중에 고르고, 한글이 빠진 폰트는 경고와 함께 적용을 막습니다. |
| **임시 루팅(`su`)만 사용** | Xposed·Zygisk·Vector·Ember 훅이 필요 없고 `/system` 파티션을 수정하지 않습니다. 글꼴 파일과 폰트 XML을 임시 `mount --bind`로 덮어쓰기만 합니다. |
| **안전한 복귀** | 잠금·해제에는 적용한 폰트가 유지되고, 앱 안의 **소프트 리부팅**으로 적용합니다. 전원을 완전히 껐다 켜면 임시 적용이 풀려 기본 글꼴로 돌아가고, **순정 복구 → 소프트 리부팅**으로 바로 되돌릴 수 있습니다. |
| **상태 확인과 재적용** | 임시 루팅·마운트 폴더 쓰기·적용 폰트/백업·SELinux 상태를 홈에서 확인하고, 완전 재부팅 뒤에는 **저장된 폰트 재적용**으로 다시 적용합니다. |
| **편의 기능** | 앱 아이콘 5종(앰버·코발트·세이지·티타늄·버건디), 테마(자동/라이트/다크), 리퀴드 글래스 UI, 6개 언어(한국어·English·中文·日本語·Русский·ไทย). |
| **앱 내 업데이트** | GitHub Releases에서 새 버전을 확인하고 SHA-256을 검증한 뒤 설치합니다. PC 설치 스크립트(`tools/setup-windows.ps1` · `tools/setup-unix.sh`)도 함께 제공합니다. |

## 지원 환경

| 항목 | 내용 |
|---|---|
| 기기 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01(중국롬) 기준 · 글로벌롬(OPD2516 등)은 미검증 |
| 안드로이드 | Android 9.0 이상 (minSdk 28) |
| 준비물 | 임시 루팅 — Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1** (자세한 링크는 아래 접기) |
| 권한 | 2개 (`INTERNET`, `REQUEST_INSTALL_PACKAGES`) |
| 글꼴 파일 | 단일 `.ttf`/`.otf` 최대 48 MB · `.ttc` 컬렉션 미지원 |

## 설치 및 사용법

1. [Releases](https://github.com/WaraGe/PadFont/releases/latest)에서 `PadFont-2.0.2.apk`를 받아 설치합니다. `.sha256`으로 무결성을 확인할 수 있습니다.
2. 임시 루팅을 준비합니다: Shizuku 시작 → Shark-en에서 **Root manager → KernelSU** 선택 후 **[One-click root]**(`DONE` 확인) → KernelSU **슈퍼유저**에서 PadFont 허용 → PadFont 홈에서 **다시 확인**. 이미 임시 루팅이 되어 있으면 이 단계를 건너뜁니다.
3. 홈의 **FONT**에서 `.ttf`/`.otf` 파일을 고르고 적용 범위를 선택한 뒤 **폰트 적용** → **소프트 리부팅**을 누릅니다(화면이 10~20초 꺼질 수 있음).
4. 다시 켜진 뒤 시스템 설정에서 글꼴을 확인합니다. 완전 재부팅 후에는 **저장된 폰트 재적용 → 소프트 리부팅**, 기본 글꼴로 돌아가려면 **순정 복구 → 소프트 리부팅**을 누릅니다.

<details>
<summary><b>준비물과 처음 설치 (단계별)</b></summary>

| 준비물 | 역할 | 링크 |
|---|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | 무선 디버깅 또는 PC의 ADB로 시작해 Shark-en 연결을 준비 | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 재부팅 전까지 임시 루팅을 활성화 (**v2.6.1 고정** — 2.6.10은 태블릿 설치 단계에서 멈춤) | [릴리스](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | PadFont에 슈퍼유저 권한 부여 (**v3.3.1 고정** — v3.3.2 이상은 커널 모듈과 맞지 않을 수 있음) | [릴리스](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |

1. **개발자 옵션 → USB(또는 무선) 디버깅**을 켭니다(설정 → 태블릿 정보 → 빌드 번호 7번 → 개발자 옵션).
2. Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1을 설치합니다. ColorOS 보안 경고나 밀어서 인증이 뜨면 태블릿 화면에서 통과합니다. **Zygisk Next · Vector · Ember는 필요 없습니다.**
3. Shizuku를 시작해 `authorized`를 확인하고, Shark-en에서 Root manager를 **KernelSU**로 고른 뒤 **[One-click root]** → 로그에 `DONE`이 나오면 성공입니다. 실패하면 같은 부팅에서 반복하지 말고 재부팅 후 한 번만 다시 시도합니다.
4. KernelSU → **슈퍼유저**에서 PadFont를 허용하고, PadFont 홈의 **다시 확인**에서 ‘임시 루팅 (su)’가 연결됐는지 봅니다. PadCTS와 함께 쓰면 **앱별로** 허용해야 합니다.

**글로벌롬 Shizuku 안내** — Shizuku가 'Permission limited'로 실패하거나 ADB 권한 부여가 거부되면 개발자 옵션 → '권한 모니터링 사용 안 함'을 켜세요. ColorOS 16.0.7+ 글로벌롬은 'Disable system optimization'으로 바뀌고 숨겨져 있을 수 있으니, 시스템 언어를 English로 바꿔 설정 검색에서 찾아 켜고('Turn on anyway') 언어를 되돌리세요.

PC에서 여러 앱을 한 번에 설치하려면 [GUIDE-v1.0.md](GUIDE-v1.0.md)의 Windows(Linux 포함) 설치 명령과 단계별 안내를 참고하세요.

</details>

<details>
<summary><b>자주 묻는 질문 · 주의사항</b></summary>

- **KernelSU를 최신 버전으로 올려도 되나요?** 아니요. v3.3.2 이상은 커널 LKM과 맞지 않아 소프트 리부팅이 깨질 수 있으니 **v3.3.1**을 유지하세요.
- **실수로 완전 재부팅했어요.** Shark-en으로 임시 루팅 → KernelSU에서 PadFont 허용 → **저장된 폰트 재적용 → 소프트 리부팅**을 누르면 됩니다. 설치한 앱과 설정은 그대로입니다.
- **글자가 네모(□□□)로 보이거나 적용이 이상해요.** **순정 복구 → 소프트 리부팅**으로 되돌립니다. 한글이 없는 폰트는 적용 전에 경고하고 버튼을 잠급니다.
- **Shark-en [One-click root]가 실패해요.** 같은 부팅에서 계속 누르지 말고 재부팅 후 한 번만 다시 시도하세요. Shizuku가 `authorized`인지 다시 확인합니다.
- **Chrome·Gmail·Google Play 안의 글자는 왜 그대로인가요?** 그 앱들은 자체 글꼴(`FontsProvider`)을 쓰기 때문에 시스템 글꼴 변경이 일부 화면에 반영되지 않습니다.
- **Ember와 같이 써도 되나요?** PadFont는 `/data/adb/padfont/`만 사용해 Ember(`/data/adb/oppopilot/`)와 겹치지 않습니다. 다른 폰트 변경 앱이 있다면 그 앱에서 먼저 순정 복구를 마친 뒤 PadFont를 적용하세요.
- **Breeno·기본 어시스턴트 설정을 바꾸나요?** 아니요. PadFont는 시스템 글꼴만 바꿉니다(PadCTS의 역할).
- **폰트 파일 제한** — 단일 `.ttf`/`.otf` 최대 48 MB, `.ttc` 컬렉션은 지원하지 않습니다.
- **업데이트 중 서명 불일치가 나오면** 순정 복구 후 소프트 리부팅을 먼저 하고, 앱을 삭제하면 앱 데이터가 사라지므로 재설치 후 KernelSU 권한을 다시 허용해야 합니다.

</details>

<details>
<summary><b>권한 및 보안</b></summary>

- 요청 권한은 **2개뿐**입니다 — `INTERNET`(GitHub 정식 릴리스의 앱 내 업데이트 확인·다운로드), `REQUEST_INSTALL_PACKAGES`(업데이트 설치 화면 열기). 저장소·연락처·위치 권한은 없습니다.
- 루트는 오직 `su -c` 명령 실행에만 사용하고 훅은 0개입니다. `/data/adb/padfont/`와 `/data/adb/post-fs-data.d/padfont.sh`만 쓰고, SELinux Enforcing에서도 동작합니다.
- 원본 시스템 파일은 바꾸지 않고 임시로 연결만 하므로, 전원을 완전히 끄고 켜면 항상 순정 글꼴로 돌아갑니다(벽돌 위험 없음).
- 업데이트는 SHA-256이 일치하는 APK만 설치 화면으로 넘기며, 준비 버튼은 공식 페이지만 브라우저로 엽니다.

</details>

<details>
<summary><b>문서 · 라이선스</b></summary>

- [상세 설치 가이드 (GUIDE-v1.0.md)](GUIDE-v1.0.md) · [함께 쓰는 소프트웨어 (THIRD_PARTY_NOTICES.md)](THIRD_PARTY_NOTICES.md)
- 라이선스: **GPL-3.0-only** ([LICENSE](LICENSE))
- 실기기 확인: OPD2515(ColorOS 17)에서 폰트 적용 + 소프트 리부팅을 확인했습니다. 앱 내 업데이트 흐름과 글로벌롬은 검증 전입니다.

</details>

## 변경 이력

전체 변경 이력은 **[GitHub Releases](https://github.com/WaraGe/PadFont/releases)** 에서 볼 수 있습니다. 버전별 상세 노트는 `docs/releases/`에 있습니다.

## 라이선스

**GPL-3.0-only** · [LICENSE](LICENSE) · 함께 쓰는 소프트웨어 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)

Android, OPPO, OPPO Pad Mini, ColorOS는 각 소유자의 상표이며 이 프로젝트는 해당 회사와 관계가 없습니다.
