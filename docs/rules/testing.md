# Testing rules (TEST)

### TEST-01 Intent마다 상태 전이 테스트가 있다
- Rule: 각 `XxxIntent` 에 대해 reduce/ViewModel 단위 테스트를 최소 하나 작성한다.
- Why: MVI의 장점(상태 전이를 순수 함수로 검증)을 실제로 쓰기 위해.
- Verified by: (예정) 커버리지 리포트 / 그 전까지 리뷰
- Origin: 2026-11-29 설계 논의

### TEST-02 물리 엔진은 불변식으로 테스트한다
- Rule: 최소한 "구슬이 병 밖으로 나가지 않는다", "N 스텝 안에 정지한다", "구슬끼리 반지름 합보다 깊게 겹치지 않는다(허용 오차 내)"를 테스트한다.
- Why: 물리 결과는 정확한 좌표를 맞히기 어렵다. 깨지면 안 되는 성질을 검증하는 것이 현실적이다.
- Verified by: `BeadWorldTest` (`./gradlew :core:physics:testDebugUnitTest`, 품질 게이트에 포함)
- Origin: 2026-11-29 설계 논의

### TEST-03 ViewModel은 `@Before` 에서 만든다
- Rule: `MainDispatcherRule` 을 쓰는 테스트는 ViewModel을 필드 초기화가 아니라 `@Before` 에서 생성한다.
- Why: JUnit은 테스트 객체를 만든 뒤에 `@Rule` 을 적용한다. 필드 초기화로 만들면 Main 디스패처가 바뀌기 전에 `init` 의 `viewModelScope` 코루틴이 시작되어 "Module with the Main dispatcher had failed to initialize"로 실패한다.
- Verified by: 해당 실수가 있으면 `testDebugUnitTest` 가 실패한다 (품질 게이트)
- Origin: 2026-12-01 HabitListViewModelTest 3건 실패

### TEST-04 DB 버전을 올리면 마이그레이션이 옛 기록을 지키는지 테스트로 확인한다
- Rule: Room `version` 을 올릴 때는 `Migrations.kt` 의 `ALL_MIGRATIONS` 에 마이그레이션을 더하고, KSP가 만든 새 스키마 파일(`core/database/schemas/`)을 함께 커밋한다. `fallbackToDestructiveMigration` 은 쓰지 않는다.
- Why: 구슬 기록은 사용자가 몇 달씩 쌓은 것이고, 비로그인 사용자는 서버 백업도 없다. 마이그레이션 실수 하나가 기록 전체를 지운다.
- Verified by: `MigrationTest` (Robolectric) — 커밋된 스키마로 1번부터 각 버전 DB를 만들어 현재 버전으로 열고, Room의 스키마 검증과 기록 보존을 확인한다. 마이그레이션이 한 칸이라도 빠지면 `migrationsCoverEveryStepUpToTheNewestSchema` 가 실패한다
- Origin: 2026-12-03 출시 전 데이터 안전장치 점검

### TEST-05 화면은 캡처 테스트로 기준 이미지와 비교한다
- Rule: Screen 의 `@Preview` 는 `internal` 로 두고, 모듈의 `*ScreenshotTest` 가 그 프리뷰를 그려 `src/test/screenshots/` 의 기준 이미지와 비교한다. 화면을 일부러 바꿨으면 커밋 메시지에 `[record screenshots]` 를 넣어 푸시한다 — CI(Linux)가 기준을 다시 찍어 같은 브랜치에 커밋한다 (`screenshots-record.yml`). 새 화면을 만들면 캡처 테스트도 더한다.
- Why: 컴파일·단위 테스트가 통과해도 화면이 어긋날 수 있고(WF-05), 에이전트는 화면을 직접 볼 수 없다. 기준 이미지의 차이로 바뀐 화면을 사람과 에이전트가 같이 확인한다.
- Verified by: CI `verifyRoborazziDebug` (Roborazzi + Robolectric Native Graphics, SDK 34, Pixel 7 크기). 기준 이미지는 CI(Linux)에서 찍는다 — 다른 OS에서 찍으면 글꼴 렌더링 차이로 어긋날 수 있다
- 한계: 상세 화면 위쪽(물리 더미)은 캡처하지 않고 `JarSceneScreenshotTest` 가 병만 따로 찍는다. 시계를 멈춘 한 순간만 찍으므로 움직임은 확인하지 못한다
- Origin: 2026-12-03 출시 준비, 화면 검증 수단 부재
