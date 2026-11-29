# Workflow rules (WF)

### WF-01 작게 커밋하고, 메시지는 `<type>: <한국어 요약>` 형식을 따른다
- Rule: 한 커밋에는 하나의 관심사만 담는다. type은 `feat` `fix` `refactor` `build` `chore` `docs` `test` 중 하나. 본문에는 무엇을 왜 바꿨는지 bullet로 적는다. 브랜치는 `develop` 에서 `feat/*`, `chore/*` 등으로 따서 작업한다.
- Why: 커밋 단위로 리뷰·되돌리기가 가능해야 한다. 커밋 이력이 곧 설계 결정의 기록이 된다.
- Verified by: 리뷰
- Origin: 2026-11-29 사용자 요청

### WF-02 게이트를 통과시키려고 검사를 약화하지 않는다
- Rule: 사람의 명시적 승인 없이 다음을 하지 않는다 — `config/detekt/` 설정 완화, detekt baseline 추가·갱신, 사유 없는 `@Suppress`, 테스트 삭제·`@Ignore`.
  `@Suppress` 가 꼭 필요하면 같은 줄이나 바로 윗줄에 `// reason: ...` 을 남긴다.
- Why: AI 에이전트는 실패를 없애는 가장 짧은 경로로 검사 자체를 끄는 경향이 있다. 그러면 루프가 있어도 품질은 보장되지 않는다.
- Verified by: `scripts/agent/quality-gate.sh` 의 rule guard (변경분 검사)
- Origin: 2026-11-29 품질 루프 설계

### WF-03 Kotlin 버전은 detekt 호환 버전에 고정한다
- Rule: Kotlin 2.0.21 ↔ detekt 1.23.8 ↔ compose-rules 0.4.23 조합을 유지한다. Kotlin을 올릴 때는 detekt/compose-rules 업그레이드를 같은 작업으로 묶는다.
- Why: detekt 1.23.x는 빌드 기준 Kotlin 버전에서 벗어나면 오탐이 많아지거나 실패한다. 버전을 따로 올리면 게이트 신뢰도가 무너진다.
- Verified by: 리뷰 (`gradle/libs.versions.toml`)
- Origin: 2026-11-29 도구 버전 확인

### WF-04 같은 실수가 두 번 나오면 규칙과 검증 수단을 추가한다
- Rule: 에이전트가 같은 종류의 실수를 반복하면, 해당 `docs/rules/*.md` 에 규칙을 추가하고 가능한 한 기계 검증 수단을 함께 만든다. `Origin` 에 계기를 적는다.
- Why: 처음부터 모든 규칙을 예측할 수 없다. 실패에서 태어난 규칙이 가장 잘 지켜진다.
- Verified by: 리뷰
- Origin: 2026-11-29 품질 루프 설계

### WF-05 UI 변경은 렌더링 결과로 확인한다
- Rule: 화면을 바꾼 뒤에는 Android CLI가 사용 가능하면 `android studio render-compose-preview` 로 프리뷰 이미지를 확인한다. 불가능하면 사람에게 확인을 요청한다.
- Why: 컴파일이 되어도 화면이 의도대로 보이는지는 알 수 없다.
- Verified by: 리뷰
- Origin: 2026-11-29 품질 루프 설계
