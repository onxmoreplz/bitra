# MVI rules (MVI)

### MVI-01 화면마다 State / Intent / SideEffect 계약을 둔다
- Rule: 화면 `Xxx` 는 `XxxState`(불변 `data class`), `XxxIntent`(`sealed interface`), `XxxSideEffect`(`sealed interface`, 필요할 때만)를 같은 패키지의 `XxxContract.kt` 에 정의한다.
- Why: 화면이 받을 수 있는 입력과 가질 수 있는 상태가 한 파일에서 드러난다.
- Verified by: (예정) Konsist / 그 전까지 리뷰
- Origin: 2026-11-29 설계 논의

### MVI-02 ViewModel은 단일 상태 스트림만 노출한다
- Rule: public 상태는 `val state: StateFlow<XxxState>` 하나. 일회성 이벤트는 `val sideEffect: Flow<XxxSideEffect>`. `MutableStateFlow` 등 변경 가능한 타입은 public으로 노출하지 않는다.
- Why: 여러 StateFlow가 따로 바뀌면 "로딩 중이면서 에러도 표시" 같은 모순 상태가 생길 수 있다.
- Verified by: (예정) Konsist / 그 전까지 리뷰
- Origin: 2026-11-29 설계 논의

### MVI-03 상태 변경은 `onIntent` → reduce 경로로만 일어난다
- Rule: UI는 `onIntent(intent)` 만 호출한다. 상태 전이는 순수 함수 `reduce(state, …): State` 로 작성해 ViewModel 없이 테스트할 수 있게 한다.
- Why: 상태 전이가 한 곳에 모여야 추적·테스트가 가능하다.
- Verified by: TEST-01 (Intent별 테스트) + 리뷰
- Origin: 2026-11-29 설계 논의

### MVI-04 Intent 이름은 사용자 행동으로 짓는다
- Rule: `CompleteToday`, `OpenHabit(id)` 처럼 사용자가 한 일을 표현한다. `SetLoading`, `UpdateList` 같은 구현 지시형 이름은 쓰지 않는다.
- Why: Intent가 구현 명령이 되면 MVI가 setter 모음으로 퇴화한다.
- Verified by: 리뷰
- Origin: 2026-11-29 설계 논의

### MVI-05 연출(애니메이션)은 State가 아니라 UI의 책임이다
- Rule: ViewModel은 "구슬이 하나 추가되었다"는 사실만 State에 반영한다. 낙하·충돌 연출과 그 진행 상태는 UI(렌더러)가 소유한다.
- Why: 프레임 단위 값이 State에 들어가면 매 프레임 상태가 방출되고, 렌더러 교체 시 ViewModel까지 바뀐다.
- Verified by: 리뷰
- Origin: 2026-11-29 설계 논의
