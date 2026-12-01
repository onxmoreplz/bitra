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

### WF-03 툴체인 버전은 한 묶음으로만 올린다
- Rule: 아래 조합을 유지한다. 하나를 올릴 때는 묶음 전체의 호환성을 확인하고 같은 작업으로 올린다.
  - Kotlin 2.0.21 ↔ detekt 1.23.8 ↔ compose-rules 0.4.23 ↔ KSP 2.0.21-1.0.28
  - AGP 8.13.x ↔ Hilt 2.57.x (Hilt Gradle 플러그인 2.58+는 AGP 9 필요)
  - Filament 1.74.0 ↔ matc 1.74.0 (재질 .filamat 은 같은 버전 matc로 `scripts/compile-materials.sh` 로 다시 컴파일)
  - 3D 라이브러리: SceneView 4.x는 Kotlin 2.4/최신 Compose를 요구해 사용 불가 → Filament 직접 사용
  - Room 2.7.x: Kotlin 언어 2.0 대상이 명시된 마지막 라인. 2.8.x는 Kotlin 최소 버전이 명시되지 않아 올리기 전 빌드 확인 필요
- Why: detekt 1.23.x는 빌드 기준 Kotlin 버전에서 벗어나면 오탐·실패가 늘고, KSP는 Kotlin 버전 접두사가 일치해야 하며,
  Hilt 최신판은 AGP 9를 요구한다. 결과적으로 detekt 안정판을 쓰는 선택이 툴체인 전체를 2024~2025년 버전에 묶는다.
  이 트레이드오프를 풀려면 detekt 2.0(알파) + Kotlin/AGP 9 업그레이드를 한 번에 해야 한다.
- Verified by: 리뷰 (`gradle/libs.versions.toml` 의 WF-03 주석)
- Origin: 2026-11-29 도구 버전 확인, 2026-11-30 Hilt 도입 시 AGP 9 요구사항 발견, 2026-11-30 3D 스파이크에서 SceneView 비호환 확인, 2026-12-01 Room 버전 선택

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
