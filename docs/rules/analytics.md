# Analytics rules (ANALYTICS)

### ANALYTICS-01 이용 통계 사건은 닫힌 타입이고 사용자가 쓴 글을 담지 않는다
- Rule: 이용 통계로 보내는 것은 `AnalyticsEvent`(core:domain)의 하위 타입뿐이다. 매개변수 값은 `Long` 이거나 앱이 정해 둔 말(`AnalyticsCode` 를 구현한 enum: 화면 이름·결제 시트를 연 곳·요금제·결제 결과)뿐이라 사용자가 쓴 글(습관 이름·한 줄 다짐·메모·일기·이름·이메일·uid)을 실을 수 없다. `String` 을 받는 매개변수를 사건에 더하지 않는다. 사건을 더하거나 바꾸면 **같은 작업에서** 처리방침(`site/public/privacy.html` 1항 표와 영문 목록)과 `docs/release.md` 의 Play 데이터 보안 표를 맞춘다. 로그인 계정과 잇는 `setUserId`·`setUserProperty` 는 쓰지 않는다. 사건은 저장소·ViewModel 에서 `AnalyticsTracker.log` 로만 보내고, 컴포저블에서 부르지 않는다.
- Why: 이용 통계는 비로그인 사용자까지 보낸다. 기록은 기기에만 둔다는 앱의 약속(비로그인은 개인정보를 받지 않는다)을 지키려면, 통계가 습관·일기 내용이나 계정으로 새어 나갈 길이 구조상 없어야 한다. 규칙이 "조심한다"에 기대면 사건 하나를 더할 때마다 다시 판단해야 한다.
- Verified by: `AnalyticsEventTest` (사건·매개변수 이름이 Firebase 형식이고 겹치지 않음). 매개변수가 `Long` 이나 `AnalyticsCode` 라는 점은 타입으로 강제된다. `setUserId` 호출이 없다는 것은 리뷰
- Origin: 2026-12-15 이용 통계 도입 (비로그인 포함, 사용자 결정). 2027-01-01 화면 방문·결제 단계를 보려고 정해 둔 말을 허용 (사용자 요청)

### ANALYTICS-02 끄면 아무것도 나가지 않는다
- Rule: 설정 › 개인정보 › 이용 통계를 끄면 `AnalyticsTracker.log` 는 아무것도 보내지 않고, SDK 의 수집 스위치(`setAnalyticsCollectionEnabled`)도 함께 끈다. 기본은 켬이다. 켜짐 여부는 이 기기에만 저장하고 로그아웃·계정 삭제와 무관하다 (소리·진동 설정과 같다).
- Why: 처리방침이 "끄면 이후 전송되지 않는다"고 약속한다. 사건만 막고 SDK 가 자동으로 재는 값(첫 실행·세션)을 남기면 약속이 틀린다.
- Verified by: `OfflineFirstHabitRepositoryTest.nothingIsSentWhileAnalyticsIsOff`, `SettingsViewModelTest` (스위치가 `AnalyticsTracker` 에 닿음). SDK 스위치는 실기기 DebugView 로 확인 (`docs/release-checklist.md`)
- Origin: 2026-12-15 이용 통계 도입

### ANALYTICS-03 크래시 보고서는 이용 통계와 같은 스위치로 켜고 끄며, 식별값·사용자 정의 키를 넣지 않는다
- Rule: Crashlytics 는 매니페스트에서 자동 수집을 끄고(`firebase_crashlytics_collection_enabled=false`), `FirebaseAnalyticsTracker` 가 이용 통계 스위치 값을 `setCrashlyticsCollectionEnabled` 로 건다. `setUserId`·`setCustomKey`·`log`·`recordException` 으로 습관 이름·메모·일기·이름·이메일·uid 를 싣지 않는다. 예외 메시지에도 사용자가 쓴 글을 넣지 않는다.
- Why: 처리방침이 "끄면 이후 전송되지 않는다"고 약속한다. 크래시 보고서에는 스택 트레이스와 기기 정보가 담기므로, 스위치와 따로 켜 두면 약속이 틀린다. 예외 메시지는 스택과 함께 올라가므로 사용자 글이 섞이면 이용 통계의 "내용은 보내지 않는다"가 깨진다.
- Verified by: 매니페스트 기본값은 리뷰. 스위치가 SDK 에 닿는 것은 실기기에서 확인한다 (`docs/release-checklist.md`)
- Origin: 2026-12-21 크래시 로그 수집 도입 (사용자 요청)
