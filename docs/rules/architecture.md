# Architecture rules (ARCH)

### ARCH-01 모듈 의존 방향은 feature → core 단방향이다
- Rule: `feature:*` 는 `core:*` 에만 의존한다. `feature:*` 끼리, `core:*` → `feature:*` 의존은 금지. 화면 간 이동은 `app` 의 내비게이션 그래프가 조립한다.
- Why: 기능끼리 서로를 알면 한 화면 수정이 다른 화면 빌드·동작에 번진다. 의존 방향을 컴파일러가 강제하는 것이 멀티모듈을 쓰는 실질적인 이유다.
- Verified by: convention plugin의 `enforceModuleDependencyRules()` — 위반 시 Gradle 설정 단계에서 빌드 실패. 판정 로직은 `ModuleDependencyRulesTest`(build-logic)로 검증
- Origin: 2026-11-29 설계 논의

### ARCH-02 `core:physics`, `core:model`, `core:domain` 은 Android/Compose에 의존하지 않는 순수 Kotlin 모듈이다
- Rule: 세 모듈은 `kotlin("jvm")` 모듈로 만들고 `android.*`, `androidx.*` 를 import 하지 않는다. 날짜·시각은 `java.time` 을 쓴다.
- Why: 렌더러를 2.5D Canvas → 3D(Filament)로 교체해도 물리 엔진과 저장된 데이터는 그대로 가져가기 위해서. JVM 단위 테스트로 물리 불변식을 빠르게 검증할 수 있다.
  모델·도메인 규칙(습관 제한, 동기화 병합)도 같은 이유로 Room·Firebase 같은 저장 수단과 분리해 JVM 테스트로 검증한다.
- Verified by: JVM 모듈이라 Android 클래스가 classpath에 없어 import 시 컴파일 실패 (구조적 강제)
- Origin: 2026-11-29 2D→3D 확장성 논의

### ARCH-03 렌더러는 `JarSceneState` 만 입력으로 받는다
- Rule: 병 장면 컴포저블(`JarScene`)은 `JarSceneState` 와 `Modifier`, 장면이 알리는 이벤트 콜백(`onPileSettle`, `onFirstFrame`) 외의 의존(ViewModel, Repository, 물리 엔진 내부 타입)을 받지 않는다. 장면 밖에서 병 자리에 맞춰야 할 때는 `JarSceneLayout`(병 바닥 높이, 병에 견준 구슬 크기) 만 쓴다.
- Why: 렌더러 교체(2.5D ↔ 3D)가 이 경계 하나만 바꾸는 작업이 되도록.
- Verified by: (예정) Konsist 아키텍처 테스트 / 그 전까지 리뷰
- Origin: 2026-11-29 렌더러 경계 설계

### ARCH-04 UseCase는 필요가 생길 때만 만든다
- Rule: Repository 호출을 감싸기만 하는 UseCase는 만들지 않는다. 두 개 이상의 ViewModel이 같은 로직을 쓰거나, 여러 Repository를 조합하는 로직이 생겼을 때 도입한다.
- Why: 형식적인 계층은 코드량만 늘리고 이유를 설명할 수 없다. "언제, 왜 도입했나"를 말할 수 있어야 한다.
- Verified by: 리뷰
- Origin: 2026-11-29 설계 논의

### ARCH-05 구슬 하나는 기록 한 건이며, 좌표는 3D(x, y, z)로 저장한다
- Rule: 구슬을 담을 때마다 기록 한 건(id, habitId, droppedAt, 정지 위치 x/y/z, updatedAt, deletedAt)을 저장한다. "오늘 담은 수"는 저장하지 않고 기록에서 계산한다. 되돌리기는 마지막 활성 기록에 `deletedAt` 을 찍는 것이다(물리 삭제하지 않는다). 정지한 구슬의 위치는 3차원 좌표로 영속화하고, 시드로 재시뮬레이션해 복원하지 않는다. id는 기기에서 만든 UUID다.
- Why: 2D로 저장하면 3D 전환 시 기존 사용자의 병을 복원할 수 없다. 부동소수점 연산은 기기·JIT에 따라 결과가 달라질 수 있어 재시뮬레이션은 같은 무더기를 보장하지 못한다.
  물리 삭제하면 다른 기기의 옛 사본과 병합할 때 지운 구슬이 되살아난다. 삭제 시각을 남겨야 "지웠다"는 사실이 동기화된다 (`SyncMerger`).
- Verified by: 리뷰 (스키마)
- Origin: 2026-11-29 2D→3D 확장성 논의, 2026-11-30 하루 횟수 제한 없음 결정, 2026-12-01 로그인 동기화 도입으로 소프트 삭제로 변경
- 구현 (2026-12-01): 무더기가 멈추면 장면이 위치를 알리고, 화면은 **아직 위치가 없는 구슬만** 저장한다. 이후 새 구슬 때문에 무더기가 밀려도 다시 저장하지 않는다(한 알마다 최대 100행 갱신·서버 쓰기를 피하려고). 그래서 다시 열면 오래된 구슬은 처음 멈춘 자리에 놓이고, 무더기 모양이 1mm 안팎으로 다를 수 있다.

### ARCH-06 지금 시각은 `TimeSource` 로만 읽는다 (서버 시각 기준)
- Rule: `Instant.now()`, `LocalDate.now()`, `System.currentTimeMillis()` 처럼 기기 시계를 직접 읽지 않는다. 날짜·시각이 필요하면 `TimeSource`(DI 의 `Clock` = `TrustedClock`)를 주입받는다. "오늘"을 계산해 두는 흐름은 `TimeSource.recheck` 나 `corrections` 로 시계가 바로잡힐 때 다시 계산한다. 알람은 기기 시각(`RTC`)이 아니라 부팅 후 경과 시간(`ELAPSED_REALTIME`, `elapsedAt`)으로 예약한다. 연출의 경과 시간(`uptimeMillis`, 프레임 시각)은 해당하지 않는다.
- Why: 기기 날짜를 앞뒤로 돌려 하루 한도를 넘기거나, 뒷날로 적힌 구슬이 병을 망가뜨리는 것을 막기 위해. 한 곳이라도 기기 시계를 읽으면 같은 기능 안에서 "오늘"이 둘이 된다.
- Verified by: `scripts/agent/quality-gate.sh` 의 rule guard (변경분 검사), `TrustedClockTest`, `FutureBeadRepairTest`
- Origin: 2026-12-24 100알 병을 닫은 뒤 옛 메모가 뜨는 제보에서, 뒷날로 적힌 구슬이 하루 한도를 풀어 둔 것을 발견 (사용자 결정: 모든 기능은 서버 시각)
