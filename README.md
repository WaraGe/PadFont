# PadFont

한국어 | [English](docs/README.en.md) | [中文](docs/README.zh.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

<img src="docs/icon.png" width="108" align="right" alt="PadFont 아이콘" style="border-radius:24px;">

OPPO Pad Mini (OPD2515 · ColorOS 17)에서 **임시 루팅(`su`)만으로 시스템 폰트를 바꾸는** 경량 안드로이드 앱입니다.

- **Xposed · Vector · Zygisk · Ember 훅 전부 없음** — Ember(`wolfdate25/ember`)에서 발생하던 `system_server`(`oplus.fg`) `DeadObjectException` 소프트 리부트 크래시의 원인이던 훅 계열 코드를 완전히 배제했습니다.
- **권한 0개** — `INTERNET`조차 요청하지 않습니다. 루트는 오직 `su -c` 명령 실행에만 사용합니다.
- **`/system` 파티션 무수정** — 글꼴 파일과 패치한 폰트 XML을 임시 `mount --bind`로 덮어쓰기만 합니다. **완전 재부팅하면 항상 순정 폰트로 자동 복귀**하므로 벽돌(bootloop) 위험이 없습니다.
- **앱 안 상세 설명서 (`GUIDE · 사용 설명서`)** — 준비물 바로가기 버튼(공식 페이지를 브라우저로 엶), 6단계 따라 하기, PowerShell·CMD 명령어 복사 버튼, FAQ를 6개 언어로 제공합니다.
- **Windows 원클릭 설치 스크립트 (`tools/setup-windows.ps1`)** — ADB 자동 설치, KernelSU v3.3.1 · Shizuku · Shark-en · PadFont 자동 다운로드·설치, 실패 시 Google Play 열기, 마지막 `PASS / FAIL / SKIP / UNKNOWN` 점검표. 출력은 6개 언어(`ko`/`en`/`zh`/`ja`/`ru`/`th`).
- **앱 아이콘 5종** — 앰버(기본) · 코발트 · 세이지 · 티타늄 · 버건디. `ICON · 앱 아이콘` 카드에서 누르면 즉시 바뀝니다.
- **6개 언어 지원** — 한국어 · English · 中文 · 日本語 · Русский · ไทย (기기 언어 자동 + 직접 선택).

버전: **v0.2.10** (실기기 검증 전 프리릴리스 · EBUSY 수정: 적용 커밋 순서를 마운트 해제 → 정식 경로 이동 → 정식 마운트 적용으로 변경)

---

## 5분 요약

| 순서 | 할 일 | 어디서 |
|---|---|---|
| 1 | (선택) PC(Windows)에서 PowerShell·CMD **한 줄**로 KernelSU v3.3.1 · Shizuku · Shark-en · PadFont 자동 설치 | PC |
| 2 | Shizuku 실행(무선 디버깅/PC ADB) → Shark-en `Root manager: KernelSU` → **[One-click root]** → KernelSU `[슈퍼유저]`에서 PadFont 허용 | 태블릿 (직접 눌러야 함) |
| 3 | PadFont에서 폰트 선택 → 적용 범위 선택 → **[폰트 적용]** → **[소프트 리부팅]** | 태블릿 |

> ⚠️ **일반 재부팅(전원 껐다 켜기)은 쓰지 마세요.** 임시 루팅이 풀리면서 폰트도 순정으로 돌아갑니다.
> 폰트 적용에는 반드시 **소프트 리부팅**(상단 아이콘 또는 실행 카드의 버튼)만 사용하세요.
> 다시 임시 루팅한 뒤 **[저장된 폰트 재적용]**을 누르면 저장해 둔 폰트로 되돌릴 수 있습니다.

---

## ① PadFont vs Ember — 한눈에

| 항목 | PadFont | Ember (`wolfdate25/ember`) |
|---|---|---|
| 후킹 모듈 | **없음** (Zygisk Next · Vector 불필요) | Zygisk Next · Vector 필요 (디시 원문 가이드 기준) |
| root 사용 범위 | `su` 명령 실행만 | Vector 데몬 · 런처 훅 |
| Android 권한 | **0개** (`INTERNET`도 없음) | — |
| 시스템 파티션 | 수정 안 함 (임시 `mount --bind`) | — |
| 완전 재부팅 시 | 임시 루팅·폰트가 풀림 → 순정 폰트로 자동 복귀 (설치한 앱·설정은 유지) | — |
| 다시 적용 | Shark-en → KernelSU → PadFont 순서 | — |
| 앱 안 설명서 | `GUIDE · 사용 설명서` (준비물 버튼 · 6단계 · FAQ) | — |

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
2. **Shizuku** 실행·활성화 (무선 디버깅 또는 PC ADB) → `authorized`
3. **Shark-en**의 `Root manager: KernelSU` → **[One-click root]** → 로그에 `DONE` (실패 시 연타 금지, 재부팅 후 1회만 재시도)
4. KernelSU **[슈퍼유저]**에서 PadFont 허용 → PadFont에서 폰트 적용 → **[소프트 리부팅]**

### 서명 충돌 시

`INSTALL_FAILED_UPDATE_INCOMPATIBLE`이 나오면 서명이 다른(또는 더 높은 버전의) 같은 앱이 이미 설치된 것입니다. 한 번 지우고 다시 실행하세요.

```powershell
adb uninstall me.weishu.kernelsu         # KernelSU
adb uninstall moe.shizuku.privileged.api # Shizuku
adb uninstall dev.warage.padfont         # PadFont
adb uninstall dev.warage.padcts          # PadCTS (설치한 경우)
```

---

## ④ 수동 설치 · 단계별 가이드 (초보자용)

같은 내용이 앱 안 **`GUIDE · 사용 설명서`** 카드에도 6개 언어로 들어 있습니다.

1. **개발자 옵션 · USB(또는 무선) 디버깅 켜기** — 설정 → 휴대전화 정보 → `빌드 번호` 7번 탭 → 개발자 옵션 → **USB 디버깅** 켬. PC에 케이블로 연결하거나 같은 Wi-Fi에서 무선 디버깅을 켭니다. (PC 원클릭 설치를 쓸 때 필요)
2. **Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1 설치** — 위 준비물 표의 링크에서 받거나 PC 원클릭 설치를 쓰세요. ColorOS 보안 경고(`출처를 알 수 없는 앱`)나 슬라이드 인증이 태블릿 화면에 뜨면 화면에서 통과해 주세요. KernelSU는 반드시 **v3.3.1**, Shark-en은 **v2.6.1** 고정입니다.
3. **Shizuku 실행 + Shark-en [One-click root]** — Shizuku를 무선 디버깅(또는 PC ADB)으로 실행해 `authorized` 상태로 만듭니다. Shark-en에서 Shizuku 연결(`authorized`)을 확인한 뒤 `Root manager`를 **KernelSU**로 고르고 **[One-click root]** → 로그에 `DONE`이 뜨면 성공. 실패하면 같은 부팅에서 연타하지 말고 **재부팅 후 한 번만** 다시 시도하세요.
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
- **Q. 버튼을 눌러도 앱 안에서 다운로드가 안 되나요?** — 네. PadFont는 권한이 **0개**(`INTERNET`도 없음)라서 버튼은 브라우저로 공식 페이지를 열기만 합니다. 브라우저를 열 수 없으면 링크를 클립보드에 복사합니다.

---

## ⑥ PadCTS (짝꿍 앱)

[`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest)는 같은 임시 루팅(`su`) 위에서 **서클 투 서치(CTS) · 제미나이 호출**을 담당하는 짝꿍 앱입니다. PadFont는 폰트만, PadCTS는 어시스턴트 호출만 합니다.

- 원클릭 설치에 함께 넣으려면: `iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -InstallPadCTS"`
- PadCTS는 Google 앱·기본 어시스턴트·Breeno 비활성화 등을 다루며, PadFont와는 저장 폴더(`/data/adb/padfont/` vs `/data/adb/padcts/`)가 완전히 분리되어 있습니다.

---

## ⑦ 권한 0개 · 보안 안내

- **Android 권한 0개** — 매니페스트에 `<uses-permission>`이 하나도 없습니다. `INTERNET`도 없어서 앱이 직접 파일을 내려받지 않고, 가이드 버튼은 `Intent.ACTION_VIEW`로 브라우저만 엽니다.
- **훅 없음** — Xposed · Zygisk Next · Vector · 런처 훅 코드가 없습니다.
- **`/system` 무수정** — 임시 `mount --bind`만 사용. 완전 재부팅 시 항상 순정 복귀.
- **쓰기 범위** — `/data/adb/padfont/`와 `/data/adb/post-fs-data.d/padfont.sh`(선택)만 사용하고 다른 스크립트·설정은 건드리지 않습니다.
- **PC 스크립트** — `%TEMP%`와 `%LOCALAPPDATA%\PadTools`에만 쓰고 `api.github.com` · `github.com` · `raw.githubusercontent.com` · `dl.google.com` · `play.google.com` 공식 https 호스트에만 접속합니다. Breeno · 어시스턴트 · `safecenter_system_optimization` · `settings put`은 절대 건드리지 않습니다.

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
| GUIDE · 사용 설명서 | 한눈에 보기(Ember와의 차이) · 빠른 3단계 + 일반 재부팅 금지 경고 · **준비물 바로가기 버튼 8개**(Shizuku Play/GitHub · KernelSU v3.3.1 · Shark-en · PadCTS · PadFont · 디시 원문 · GitHub README, 누르면 브라우저로 열림) · 6단계 따라 하기 · **PC(Windows) PowerShell/CMD 한 줄 명령어 + 복사 버튼 2개 + `-Lang` 예시** · 접이식 FAQ 8개 + "알아두면 좋은 점" |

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
# 1) 테스트 (JVM 396 + Lang 2304체크 + Guide 718체크 + font.sh 드라이런 23체크 + CI 도우미 323체크 + PowerShell 정적 검사 187체크)
sh tests/run-tests.sh

# 2) APK 빌드 → padfont-unsigned.apk
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) (선택) 서명
apksigner sign --ks padfont-release.jks --ks-key-alias padfont \
  --out PadFont-0.2.10.apk padfont-unsigned.apk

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

## 라이선스

GPL-3.0-only. 자세한 제3자 고지는 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)를 참고하세요.
