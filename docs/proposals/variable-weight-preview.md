# 가변 폰트의 굵기를 적용 전에 비교하기

우선순위 중간 · 구현 난이도 중간 · [조사 기준 1303eed](https://github.com/WaraGe/PadFont/commit/1303eed7e6839689de97a79b52fe6a0e2cde635f)

같은 폰트 파일 안의 여러 굵기를 사용자 문장으로 비교해서 작은 크기에서 한글 획이 잘 보이는지 확인한다. 미리보기 창에서만 동작한다.

## 현재 동작과 근거

- [FontInspector.java L534–555](https://github.com/WaraGe/PadFont/blob/1303eed7e6839689de97a79b52fe6a0e2cde635f/src/dev/warage/padfont/FontInspector.java#L534-L555) fvar 테이블의 축 크기·개수와 태그를 읽는다. 현재 반환값은 wght와 ital의 존재 여부 두 가지다.
- [MainActivity.java L5258–5264](https://github.com/WaraGe/PadFont/blob/1303eed7e6839689de97a79b52fe6a0e2cde635f/src/dev/warage/padfont/MainActivity.java#L5258-L5264) 기본 글꼴과 선택한 글꼴을 비교하는 패널이 있다.
- [MainActivity.java L5335–5359](https://github.com/WaraGe/PadFont/blob/1303eed7e6839689de97a79b52fe6a0e2cde635f/src/dev/warage/padfont/MainActivity.java#L5335-L5359) comparePanel이 본문 TextView에 크기와 Typeface를 지정한다.
- [MainActivity.java L5432–5435](https://github.com/WaraGe/PadFont/blob/1303eed7e6839689de97a79b52fe6a0e2cde635f/src/dev/warage/padfont/MainActivity.java#L5432-L5435) 현재 축 정보는 종류를 설명하는 문구로 표시된다.

## 비교 자료에서 가져올 점

Adobe Illustrator는 선택한 가변 글꼴이 지원하는 축을 슬라이더로 조정한다. PadFont에서는 굵기 하나만 제공하고, 사용자가 원래 글꼴과 비교할 수 있도록 기본 패널은 고정한다.

## 구현 제안

1. 기존 축 존재 여부는 유지한다. fvar 버전·헤더·축 배열 전체 범위와 각 레코드 크기를 먼저 검사한다. wght 레코드에서 부호 있는 16.16 고정소수점 최소값·기본값·최대값을 읽는다. 숨김 플래그, 중복 태그, 잘린 레코드, 고정 범위는 조절 대상에서 제외한다.
2. API 26 이상에서 선택한 본문에만 값을 적용한다. 전체 범위를 100~900으로 가정하지 않는다. 기본값 복원과 현재 값을 읽어 주는 조절기를 두고 새 파일에서는 값을 초기화한다.
3. 플랫폼이 요청을 거절하면 원래 Typeface로 복원하고 조절기를 비활성화한다. 파일, 시스템 글꼴, 설치·적용 경로에는 쓰지 않는다.

아래는 검토용 예시다. 실제 적용 전 최신 브랜치의 호출부와 타입을 다시 확인한다.

```java
// wght 태그 직후. 축 레코드 경계 검사가 끝난 상태
float min = raf.readInt() / 65536f;
float initial = raf.readInt() / 65536f;
float max = raf.readInt() / 65536f;
int flags = raf.readUnsignedShort();
if ((flags & 1) == 0 && min <= initial && initial <= max && min < max
        && Build.VERSION.SDK_INT >= 26) {
    float value = Math.max(min, Math.min(max, requestedWeight));
    boolean applied = preview.setFontVariationSettings("'wght' " + Float.toString(value));
    // false이면 기본 미리보기로 복원
}
```

## 추가 검증 · 같은 크기의 다른 글꼴을 선택한 다음 화면을 회전할 때

[선택 파일 저장](https://github.com/WaraGe/PadFont/blob/1303eed7e6839689de97a79b52fe6a0e2cde635f/src/dev/warage/padfont/MainActivity.java#L554-L569)은 경로와 축 존재 여부를 보관한다. [재생성 분기](https://github.com/WaraGe/PadFont/blob/1303eed7e6839689de97a79b52fe6a0e2cde635f/src/dev/warage/padfont/MainActivity.java#L618-L645)에서 저장한 메타데이터가 있으면 Info를 즉시 되살리고 [restoreCoverage](https://github.com/WaraGe/PadFont/blob/1303eed7e6839689de97a79b52fe6a0e2cde635f/src/dev/warage/padfont/MainActivity.java#L5761-L5774)로 문자 지원 범위만 다시 읽는다. [파일 교체 경로](https://github.com/WaraGe/PadFont/blob/1303eed7e6839689de97a79b52fe6a0e2cde635f/src/dev/warage/padfont/MainActivity.java#L5587-L5636)는 선택할 때마다 같은 캐시 파일 이름을 쓴다. 슬라이더를 추가할 때 파일 경로와 크기만 비교하면 이전 글꼴의 굵기 값이 남을 수 있다.

저장소의 parseFvar를 JVM에 분리해 길이가 같은 합성 테이블 세 개를 읽었다. 전체 글꼴 파일을 사용하지 않았고 시스템 글꼴에도 접근하지 않았다.

| 길이 | wght 최소 / 기본 / 최대 | 숨김 | 기존 반환값 | 새 미리보기 기대 |
|---|---|---|---|---|
| 36바이트 | 100 / 400 / 900 | 아니요 | true, false | 기본 400 |
| 36바이트 | 300 / 550 / 700 | 아니요 | true, false | 기본 550 |
| 36바이트 | 300 / 550 / 700 | 예 | true, false | 조절기 숨김 |

기존 반환값은 지원 축의 종류를 알려 주는 용도로 정확하다. 조절 범위와 숨김 상태를 복원할 근거로는 부족하다.

1. 선택이 성공할 때마다 별도의 선택 번호를 발급한다. 실패한 선택은 이전 번호와 유효한 미리보기를 유지한다. 다른 글꼴 선택 후 늦게 끝난 축 조회는 폐기한다.
2. [화면 상태 저장](https://developer.android.com/topic/libraries/architecture/saving-states)에는 작은 숫자만 둔다. 재생성 후 캐시에서 축을 다시 읽고 같은 선택임을 확인하기 전에는 값을 적용하지 않는다. 앱 재실행으로 선택 동일성을 확인할 수 없으면 파일의 기본값으로 시작한다.
3. 첫 파일을 850으로 조정 → 둘째 파일 선택 → 화면 회전 시 550으로 시작해야 한다. 셋째 파일로 바꾸면 TalkBack 탐색에서도 조절기가 사라져야 한다. 이 시나리오는 향후 기능의 검증 기준이며 현재 앱의 화면 오류를 확인한 것은 아니다. 별도 폰트 재배포나 신규 의존성은 필요 없다.

## 다음 구현에서 확인할 조건

- [ ] 기본값이 400이 아닌 가변 폰트에서 최소·기본·최대가 다르게 보이고 기본 패널은 그대로다.
- [ ] 정적 글꼴, ital 전용, 숨김 축, 잘린 fvar, 순서가 잘못된 범위는 기존 화면으로 표시한다.
- [ ] 사용자 문장·글자 크기를 유지하며 화면 회전, 파일 교체, TalkBack 증감 및 기본값 복원을 확인한다.

## 참고 자료

- [Illustrator 가변 글꼴 조절](https://helpx.adobe.com/ae_en/illustrator/desktop/design-with-text/fonts-and-scripts/find-apply-and-adjust-variable-fonts.html)
- [OpenType fvar 축 레코드](https://learn.microsoft.com/typography/opentype/spec/fvar)
- [Android TextView 글꼴 변형 설정](https://developer.android.com/reference/android/widget/TextView)

이 PR에는 조사 문서 한 개만 포함한다. 예시는 직접 작성했으며 외부 소스나 바이너리를 가져오지 않았다. 제품에 적용하거나 배포하지 않았다.
