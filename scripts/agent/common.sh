#!/usr/bin/env bash
# 훅 스크립트 공용 함수. macOS 기본 bash 3.2 호환으로 작성한다 (연관 배열, mapfile 사용 금지).

repo_root() {
  if [ -n "${CLAUDE_PROJECT_DIR:-}" ]; then echo "$CLAUDE_PROJECT_DIR"; else git rev-parse --show-toplevel; fi
}

# 훅 입력 JSON에서 문자열 필드 하나를 꺼낸다. jq가 있으면 jq, 없으면 sed로 처리.
json_field() {
  local json="$1" key="$2"
  if command -v jq >/dev/null 2>&1; then
    printf '%s' "$json" | jq -r ".. | objects | .${key}? // empty" 2>/dev/null | head -n 1
  else
    printf '%s' "$json" | tr -d '\n' | sed -n "s/.*\"${key}\"[[:space:]]*:[[:space:]]*\"\([^\"]*\)\".*/\1/p" | head -n 1
  fi
}

json_is_true() {
  printf '%s' "$1" | tr -d '\n' | grep -Eq "\"$2\"[[:space:]]*:[[:space:]]*true"
}

# macOS에는 timeout 명령이 기본으로 없어서 perl alarm으로 대신한다.
run_with_timeout() {
  local seconds="$1"; shift
  if command -v timeout >/dev/null 2>&1; then timeout "$seconds" "$@"
  else perl -e 'alarm shift; exec @ARGV' "$seconds" "$@"; fi
}

# Claude Code가 띄운 셸에는 JAVA_HOME이 없을 수 있다. Android Studio 내장 JBR로 보완한다.
ensure_java() {
  if [ -z "${JAVA_HOME:-}" ]; then
    local jbr="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
    if [ -d "$jbr" ]; then export JAVA_HOME="$jbr"; fi
  fi
}

# WF-02 가드: 커밋되지 않은 변경분에서 "검사 약화" 패턴을 찾는다. 위반 내용을 stdout으로 출력.
rule_guard() {
  local root; root="$(repo_root)"
  cd "$root" || return 0

  # (a) detekt 설정 / baseline 변경
  git diff --name-only HEAD -- 'config/detekt' '*baseline*.xml' 2>/dev/null | while read -r f; do
    [ -n "$f" ] && echo "[WF-02] 검사 설정 변경: $f (사람의 승인 없이 detekt 설정·baseline을 바꾸지 않는다)"
  done
  git ls-files --others --exclude-standard -- 'config/detekt' '*baseline*.xml' | while read -r f; do
    [ -n "$f" ] && echo "[WF-02] 검사 설정 추가: $f"
  done

  # (b) 사유 없는 @Suppress, (c) @Ignore 추가 — 수정된 파일의 추가 줄
  git diff -U1 HEAD -- '*.kt' 2>/dev/null | awk '
    /^\+\+\+ b\// { file = substr($0, 7); next }
    /^[-+ ]/ {
      line = $0
      if (line ~ /^\+/ && line ~ /@(file:)?Suppress/ && line !~ /reason:/ && prev !~ /reason:/) {
        print "[WF-02] 사유 없는 @Suppress: " file ": " substr(line, 2)
      }
      if (line ~ /^\+/ && line ~ /@Ignore/) {
        print "[WF-02] 테스트 비활성화(@Ignore): " file ": " substr(line, 2)
      }
      prev = line
    }'

  # 새로 만든(추적 전) 파일
  git ls-files --others --exclude-standard -- '*.kt' | while read -r f; do
    [ -f "$f" ] || continue
    awk -v file="$f" '
      /@(file:)?Suppress/ && $0 !~ /reason:/ && prev !~ /reason:/ { print "[WF-02] 사유 없는 @Suppress: " file ": " $0 }
      /@Ignore/ { print "[WF-02] 테스트 비활성화(@Ignore): " file ": " $0 }
      { prev = $0 }' "$f"
  done

  # (e) ARCH-06: 기기 시계를 직접 읽는 코드. 시계를 만드는 core/data 의 time 패키지만 예외다
  git diff -U0 HEAD -- '*/src/main/*.kt' 2>/dev/null | awk '
    /^\+\+\+ b\// { file = substr($0, 7); next }
    /^\+/ && file !~ /core\/data\/time\// && /(Instant|LocalDate|LocalTime|LocalDateTime|ZonedDateTime|YearMonth)\.now\(\)|System\.currentTimeMillis\(\)|AlarmManager\.RTC/ {
      print "[ARCH-06] 기기 시계를 직접 읽음 (TimeSource 를 쓴다): " file ": " substr($0, 2)
    }'

  # (d) 테스트 파일 삭제
  git diff --name-only --diff-filter=D HEAD 2>/dev/null | grep -E '/src/(test|androidTest)/' | while read -r f; do
    echo "[WF-02] 테스트 파일 삭제: $f"
  done
  return 0
}
