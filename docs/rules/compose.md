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
