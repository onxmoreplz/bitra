# Compose rules (CMP)

### CMP-01 compose-rules 정적 검사를 통과한다
- Rule: detekt `Compose` 룰셋(`config/detekt/detekt.yml`)의 활성 규칙을 위반하지 않는다. 예: 재사용 가능한 컴포저블의 `modifier: Modifier = Modifier` 파라미터, ViewModel을 하위 컴포저블로 전달 금지, 가변 타입 파라미터 금지.
- Why: Compose 특유의 실수(불필요한 리컴포지션, 재사용 불가 컴포저블)를 기계적으로 잡는다.
- Verified by: `./gradlew detekt` (compose-rules 0.4.23)
- Origin: 2026-11-29 품질 루프 설계

### CMP-02 화면은 Route / Screen 으로 나눈다
- Rule: `XxxRoute` 는 `hiltViewModel()` 과 상태 수집만 담당하고, `XxxScreen(state, onIntent, modifier)` 는 ViewModel을 모르는 stateless 컴포저블로 만든다. `XxxScreen` 에는 `@Preview` 를 둔다.
- Why: Preview·UI 테스트·`android studio render-compose-preview` 가 ViewModel 없이 동작한다.
- Verified by: detekt `ViewModelForwarding`, `ViewModelInjection` (부분) + 리뷰
- Origin: 2026-11-29 설계 논의

### CMP-03 프레임마다 바뀌는 값은 Draw 단계에서만 읽는다
- Rule: 물리 시뮬레이션 좌표처럼 매 프레임 바뀌는 값은 `Canvas`/`drawBehind` 람다 안에서만 읽는다. Composition·Layout 단계에서 읽지 않는다.
- Why: Composition 단계에서 읽으면 매 프레임 리컴포지션이 일어나 프레임 예산을 넘긴다.
- Verified by: 리뷰 (추후 Compose 컴파일러 리포트 / 매크로벤치마크 검토)
- Origin: 2026-11-29 2D 렌더링 프로토타입 논의

### CMP-04 글자 크기도 dp 로만 적는다 (sp 금지)
- Rule: 글자 크기·줄 높이·자간은 `17.textDp` 처럼 `textDp` 로 적고, 계산한 `Dp` 는 `toSp()` 대신 `toTextDp()` 로 옮긴다. `androidx.compose.ui.unit.sp` 는 `TextDp.kt` 밖에서 import 하지 않는다. 새 액티비티를 만들면 `attachBaseContext` 에서 `fixFontScale()` 을 부른다. 위젯 글자는 화면 밀도만 곱한다.
- Why: 이 앱의 화면은 그림과 글자의 자리를 맞춰 두어, 기기 글꼴 크기를 키우면 겹치거나 잘린다. 테마에서만 배율을 고정했더니 대화상자·바텀 시트는 따로 뜨는 창이라 기기 설정을 다시 읽어 글자가 커졌다. 대신 글씨를 키워 쓰는 사람은 이 앱에서 키울 수 없다 (사용자가 알고 정함).
- Verified by: detekt `ForbiddenImport`, `ThemeFontScaleTest`(화면), `FixFontScaleTest`(액티비티 위에 뜨는 창)
- Origin: 2026-12-07 글꼴 크기 고정, 2026-12-23 로그아웃·로그인·완성 병 메모·올리브 팝업에서 글자가 커지는 것을 사용자가 발견

### CMP-05 버튼은 designsystem 의 세 가지만 쓰고, 부르는 쪽에서 모양을 바꾸지 않는다
- Rule: 버튼은 `BitraButton`(주 버튼: 에스프레소색 알약·흰 글자, 한 화면이나 창에 하나) · `BitraSecondaryButton`(보조: 외곽선 알약, 주 버튼과 나란할 때나 홀로 쓸 때) · `BitraTextButton`(글자만, 주 버튼 아래의 다른 길도 이것) 뿐이고 예외는 없다. 화면 맨 아래의 버튼은 내비게이션 바에서 `ButtonBottomGap` 만큼 띄운다. 묻는 창은 `BitraConfirmDialog`, 알리는 창은 `BitraAlertDialog`, 스위치는 `BitraSwitch` 를 쓴다. 이 부품에 색·글꼴·높이 파라미터를 더하지 않는다. 폭도 부품이 정한다(폰에서는 꽉 차고 400dp 에서 멈춤, 나란한 두 버튼은 줄에 `buttonWidth()`): 부르는 쪽은 여백만 준다. 버튼처럼 눌리지만 부품을 쓸 수 없는 그림 속 글자("기록 보기")는 `BitraButtonText` 와 `BitraButtonInk` 를 쓴다. 위젯(Glance)은 부품을 쓸 수 없어 `BitraWalnut` 색만 맞춘다.
- 문구: 지우는 일은 "삭제"(글자 칸 비우기만 "지우기"), 미루는 일은 "나중에", 다시 하는 일은 "다시 시도", 그만두는 일은 "취소"로 적는다.
- Why: `BitraButton` 이 바탕색을 파라미터로 받자, 같은 "저장"이 화면마다 원목색·호두색으로 갈리고 다이어리에서는 글꼴까지 달랐다. 고를 수 있으면 언젠가 달라진다. 고를 수 없게 하는 편이 확인하는 것보다 싸다.
- Verified by: 색 파라미터가 없어 컴파일되지 않음(구조적 강제), detekt `ForbiddenImport`(Material 버튼·`AlertDialog`·`Switch`), `DesignSystemScreenshotTest.buttons`·`confirm`, `ButtonStyleTest`(글꼴 테마를 바꿔도 버튼 글꼴이 그대로인지, 넓은 화면에서 폭이 멈추는지)
- Origin: 2026-12-25 사용자 지적 "모든 화면에 버튼 색상, 버튼 텍스트가 통일이 안 되어 있어서 조잡해", 2026-12-31 "모든 화면 버튼이 통일이 안되어 있어. 세련된거로 통일시켜줘"

### CMP-06 색은 낮과 밤을 함께 정한다
- Rule: 화면·시트·창에서 색을 정할 때는 `MaterialTheme.colorScheme` 의 색이나 `DayNight(낮, 밤)` 의 `.now` 를 쓴다. 바탕에 `Color.White` 를 직접 칠하지 않는다. 방의 벽과 물건은 `RoomLight` 가, 등 아래의 종이는 `DaylightTheme` + `pageLit`/`paperLit` 이 맡는다. 색이 늘 같아야 하는 그림(구슬, 배지)은 예외다.
- Why: 앱 전체가 밤에 어두워진다. 색 하나를 낮으로만 정하면 밤에 그 자리만 하얗게 남거나 글자가 사라진다.
- Verified by: `*NightScreenshotTest`·`*NightPopupsScreenshotTest` 의 기준 이미지 (TEST-05). 새 화면이나 시트를 만들면 밤 캡처도 더한다
- Origin: 2026-12-28 밤 테마를 앱 전체로 넓힘 (사용자 요청)

### CMP-07 글은 designsystem 의 `Text` 로 쓰고, 안내 글은 문장마다 줄을 바꾼다
- Rule: Material 의 `Text` 대신 `core.designsystem.component.Text` 를 쓴다. 어절 안에서 줄이 끊기지 않고, 여러 줄이면 줄 길이가 고르다. 두 문장이 넘는 한국어 안내 글(시트·창·알림·설명)은 `values-ko` 에서 문장 끝에 `\n` 을 둔다. 한 줄에 들어가는 짧은 글(24자 이하), 읽어 주기만 하는 글(`*_description`), 상단바 알림, 약관 동의 글은 예외다. "Bitra Plus" 는 띄어쓰기를 `\u00A0` 으로 적어 갈라지지 않게 한다.
- Why: 기기의 어절 줄바꿈은 Android 15 부터 한국어에 듣는다. 그 아래에서는 "로그인 / 할", "연 / 결되면" 처럼 낱말 가운데가 끊겨 읽기 어렵고 조잡해 보인다.
- Verified by: detekt `ForbiddenImport`(Material `Text`), `KeepWordsTest`, 한국어 화면 캡처(`ko/`, Android 14 로 그린다)
- Origin: 2026-12-28 사용자 요청 "문장 줄바꿈 고려 좀 해줘. 이런 디테일 하나하나 중요해"

### CMP-08 문구는 지원하는 모든 언어에 함께 적는다
- Rule: `values/strings.xml`(영어)에 문구를 더하거나 뜻을 바꾸면 `values-ko`·`values-es`·`values-ja`·`values-zh`·`values-b+zh+Hant` 도 같은 작업에서 고친다. 스페인어 plurals 는 `one`·`many`·`other`, 한국어·일본어·중국어는 `other` 만 둔다. 낱말은 AGENTS.md 의 통일한 말을 따른다. 날짜·시각의 차례는 `rememberDateFormat` 에 맡기고 언어를 코드에서 가리지 않는다.
- Why: 한 언어만 빠지면 그 자리만 영어로 보인다. 문장을 이어 붙이거나 날짜 차례를 정해 두면 어순이 다른 언어에서 틀린다.
- Verified by: Android Lint `MissingTranslation`·`StringFormatMatches`, `*LanguagesScreenshotTest` 의 기준 이미지
- Origin: 2026-12-29 스페인어·일본어·중국어 추가 (사용자 요청)
