# CLAUDE.md

이 저장소의 정본은 AGENTS.md 이다. 아래 import로 전체 규칙을 읽는다.

@AGENTS.md

## Claude Code 전용 운영 지침

### 검증 루프
- `.claude/settings.json` 에 두 개의 훅이 있다.
  - **PostToolUse** (`scripts/agent/check-file.sh`): Kotlin 파일을 편집한 직후 빠른 검사. 위반이 있으면 피드백으로 돌아온다.
  - **Stop** (`scripts/agent/quality-gate.sh`): 작업을 끝내려 할 때 detekt / lint / 단위 테스트 + 규칙 가드(WF-02)를 실행한다. 실패하면 종료가 차단되고 오류가 전달된다.
- 게이트가 막으면 출력에 나온 **규칙 ID**를 `docs/rules/` 에서 찾아 의도를 확인한 뒤 코드를 고친다. 검사를 약화해서 통과시키지 않는다 (WF-02).
- 게이트가 같은 이유로 두 번 연속 막히면 혼자 계속 시도하지 말고 사람에게 상황을 보고한다.

### 커밋
- 사람이 커밋을 요청한 경우에만 커밋한다. 형식은 WF-01을 따른다.
- `--no-verify` 등 훅 우회 옵션을 쓰지 않는다.
