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
