# Physics rules (PHY)

### PHY-01 물리는 처음부터 3D(`Vec3`)로 계산한다
- Rule: 2.5D로 그리더라도 시뮬레이션은 x, y, z 3축으로 한다. 병 벽 충돌은 `sqrt(x² + z²) <= radiusAt(y) - beadRadius` (회전체 프로파일)로 판정하고, 벽을 넘으면 프로파일 기울기(dr/dy)를 반영한 벽면 법선 방향으로 밀어낸다 (2026-12-03, 물방울형 병의 좁아지는 어깨에서 수평으로만 밀면 구슬이 깊게 겹침).
- Why: 3D 렌더러 전환 시 엔진과 저장 데이터를 재사용하기 위해. 구슬=구, 병=회전체라 2D 수식에 축 하나를 더하는 비용밖에 들지 않는다.
- Verified by: 리뷰 + TEST-02
- Origin: 2026-11-29 2D→3D 확장성 논의

### PHY-02 고정 타임스텝으로 진행하고 엔진 내부에서 시계를 읽지 않는다
- Rule: `BeadWorld.step()` 은 `PhysicsConfig.timeStep`(기본 1/60초) 만큼만 진행한다. `System.nanoTime()` 등 실제 시간은 렌더 루프(UI)에서만 다루며, 렌더 루프가 경과 시간에 맞춰 `step()` 호출 횟수를 정한다.
- Why: 같은 입력에 같은 결과가 나와야 테스트할 수 있다. 프레임 드랍이 물리 결과를 바꾸지 않게 한다.
- Verified by: `BeadWorldTest.sameInputGivesSameResult` + 리뷰
- Origin: 2026-11-29 설계 논의

### PHY-03 충돌은 세기와 함께 이벤트로 내보낸다
- Rule: 구슬-구슬, 구슬-바닥, 구슬-병 벽 충돌 중 법선 방향 접근 속력이 `PhysicsConfig.impactSpeed` 를 넘는 것을 `ImpactEvent(beadIndex, speed, surface)` 로 기록하고, `BeadWorld.drainImpacts()` 로 꺼낸다.
- Why: 감성의 상당 부분은 햅틱과 소리에서 온다. 렌더러와 무관하게 같은 이벤트로 햅틱/사운드를 구동한다.
- Verified by: `ImpactEventTest`
- Origin: 2026-11-29 2D 프로토타입 리뷰

### PHY-04 무더기가 멈추면 시뮬레이션을 재운다
- Rule: 일정 시간(기본 0.5초) 동안 모든 구슬의 이동 거리가 임계값 이하이면 계산을 멈추고, 구슬을 넣거나 빼면 깨운다. 그래도 멈추지 않으면 마지막 입력 후 일정 시간(기본 8초)이 지나면 강제로 재운다. 정지 판단에 순간 속력을 쓰지 않는다.
- Why: 위치 보정 방식에서는 쉬고 있는 무더기도 초당 0.05~0.7mm씩 계속 밀려, 화면을 오래 켜두면 구슬이 움직인다. 순간 속력은 중력과 접촉 보정이 맞서며 수 cm/s가 남아 기준이 될 수 없다. 멈춰 있는 동안 계산하지 않으므로 배터리에도 유리하다.
- Verified by: `BeadWorldTest.pileFallsAsleepAfterTheLastBead`, `sleepingWorldDoesNotMove`, `addingABeadWakesTheWorld`
- Origin: 2026-11-30 물리 엔진 튜닝 중 발견 (20초가 지나도 정지 판정이 나지 않음)

### PHY-05 구슬은 어떤 기울기에서도 병 밖으로 나가지 않는다
- Rule: 기기 기울기는 `BeadWorld.tilt()` 로만 물리에 들어가고, 중력 방향은 수직에서 `PhysicsConfig.maxTiltDegrees`(기본 30도) 이내로 잘린다. 입구 높이에는 보이지 않는 뚜껑(`ContactSolver.solveLid`)이 있다. 기울기 센서 연결은 2026-12-02 제거했다(성능 대비 가치 낮음). 물리 쪽 기울기 API와 안전장치(뚜껑)는 남아 있다.
- Why: 기기를 뒤집거나 세게 흔들어도 구슬이 쏟아지면 "실물 유리병" 감각이 깨지고, 저장된 구슬 위치(ARCH-05)가 병 밖 좌표가 된다. 기울기 제한 하나에만 기대지 않고 뚜껑을 이중 안전장치로 둔다.
- Verified by: `TiltTest` (뒤집힘 제한, 거꾸로 흔들어도 입구 아래·바닥 위에 남음, 작은 기울기 무시)
- Origin: 2026-12-02 기울이기 기능 도입 시 사용자 요청 ("거꾸로 뒤집더라도 구슬이 떨어지는 건 안 되게")
