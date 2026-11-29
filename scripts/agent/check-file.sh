#!/usr/bin/env bash
# PostToolUse 훅: 파일 편집 직후 빠른 검사 (Gradle 없이 수 초 이내).
# exit 2 → stderr가 Claude에게 전달된다. 그 외 → 통과.
set -uo pipefail
. "$(dirname "$0")/common.sh"

input="$(cat)"
file="$(json_field "$input" file_path)"
[ -z "$file" ] && exit 0
root="$(repo_root)"
cd "$root" || exit 0
rel="${file#"$root"/}"

problems=""

case "$rel" in
  config/detekt/*|*baseline*.xml)
    problems="[WF-02] 검사 설정 파일을 수정했다: $rel — 사람의 명시적 승인 없이 설정을 완화하지 않는다. 승인받지 않았다면 변경을 되돌려라." ;;
esac

case "$rel" in
  *.kt)
    guard="$(rule_guard | grep -F "$rel" || true)"
    [ -n "$guard" ] && problems="$problems
$guard"

    # Android CLI + Android Studio가 연결되어 있으면 IDE 인스펙션으로 검사 (WF-05 보조)
    if command -v android >/dev/null 2>&1 && run_with_timeout 5 android studio check >/dev/null 2>&1; then
      out="$(run_with_timeout 30 android studio analyze-file "$file" 2>&1)"
      status=$?
      if [ $status -ne 0 ] || printf '%s' "$out" | grep -qE '^[[:space:]]*(ERROR|Error:)'; then
        problems="$problems
[android studio analyze-file] $rel
$out"
      fi
    fi ;;
esac

if [ -n "$(printf '%s' "$problems" | tr -d '[:space:]')" ]; then
  printf '%s\n' "$problems" | sed '/^$/d' >&2
  echo "위 항목의 규칙 ID를 docs/rules/ 에서 확인하고 수정하라." >&2
  exit 2
fi
exit 0
