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
