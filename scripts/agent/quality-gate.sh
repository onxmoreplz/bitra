#!/usr/bin/env bash
# Stop 훅: Claude가 작업을 끝내려 할 때 실행하는 전체 품질 게이트.
#   exit 2 → 종료 차단, stderr가 Claude에게 전달되어 수정 작업을 이어간다.
#   exit 0 → 종료 허용.
# 수동 실행: scripts/agent/quality-gate.sh --manual
set -uo pipefail
. "$(dirname "$0")/common.sh"

manual=false
[ "${1:-}" = "--manual" ] && manual=true
input=""
$manual || input="$(cat)"

root="$(repo_root)"
cd "$root" || exit 0

# 마지막으로 게이트를 통과한 상태와 같으면 건너뛴다 (질문에 답만 하고 끝낼 때 Gradle을 돌리지 않기 위해).
state_file="$(git rev-parse --git-dir)/agent-gate-passed"
current_state="$( { git rev-parse HEAD; git diff HEAD; git ls-files --others --exclude-standard | sort; } 2>/dev/null | git hash-object --stdin)"
if ! $manual && [ -f "$state_file" ] && [ "$(cat "$state_file")" = "$current_state" ]; then
  exit 0
fi

report="$(mktemp)"
failed=false

# 1) 규칙 가드 (WF-02)
guard="$(rule_guard)"
if [ -n "$guard" ]; then
  failed=true
  { echo "== Rule guard (WF-02) =="; echo "$guard"; echo; } >>"$report"
fi

# 2) Gradle 검사
ensure_java
gradle_log="$(mktemp)"
detekt_report="build/reports/detekt/detekt.txt"
rm -f "$detekt_report"
# --continue: 첫 실패에서 멈추지 않고 detekt / lint / test 결과를 한 번에 모은다.
if ! ./gradlew detekt lintDebug testDebugUnitTest :build-logic:convention:test --continue --quiet --console=plain >"$gradle_log" 2>&1; then
  failed=true
  {
    echo "== Gradle (detekt / lintDebug / testDebugUnitTest / build-logic test) =="
    # --quiet에서는 detekt의 위반 목록이 콘솔에 나오지 않으므로 리포트 파일을 직접 붙인다.
    if [ -s "$detekt_report" ]; then
      echo "-- detekt issues (rule - [target] at path:line:col) --"
      sed -e "s#$root/##g" -e 's/ - Signature=.*$//' "$detekt_report" | head -n 80
    fi
    echo "-- gradle errors --"
    grep -E '^(e: |w: |> )|FAILED|What went wrong' "$gradle_log" | head -n 40
    echo "-- (log tail) --"
    tail -n 20 "$gradle_log"
  } >>"$report"
fi

if ! $failed; then
  echo "$current_state" >"$state_file"
  $manual && echo "Quality gate passed."
  exit 0
fi

if $manual; then
  cat "$report"
  exit 1
fi

if json_is_true "$input" stop_hook_active; then
  # 이미 한 번 막혀서 수정 후 다시 종료를 시도한 상태 → 무한 루프 방지를 위해 종료는 허용하되 사람에게 경고한다.
  echo '{"systemMessage": "Quality gate is still failing after a retry. Run scripts/agent/quality-gate.sh --manual to see the remaining issues."}'
  exit 0
fi

{
  echo "Quality gate failed. 아래 문제를 고친 뒤 다시 작업을 마쳐라."
  echo "각 항목의 규칙 ID는 docs/rules/ 에 정의되어 있다. 검사를 약화해서 통과시키지 마라 (WF-02)."
  echo
  cat "$report"
} >&2
exit 2
