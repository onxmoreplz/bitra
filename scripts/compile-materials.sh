#!/usr/bin/env bash
# Filament 재질(.mat)을 모바일용 .filamat 으로 컴파일한다.
#
# 재질 버전은 엔진 버전과 정확히 일치해야 한다 (WF-03). gradle/libs.versions.toml 의 filament 버전과
# 같은 버전의 matc 를 써야 하며, 다르면 런타임에 재질 로딩이 실패한다.
#   matc 받기: https://github.com/google/filament/releases 에서 같은 버전의 릴리스 → bin/matc
# 사용법: MATC=/path/to/matc scripts/compile-materials.sh
set -euo pipefail
MATC="${MATC:-matc}"
root="$(cd "$(dirname "$0")/.." && pwd)"
src="$root/core/jarscene/materials"
out="$root/core/jarscene/src/main/assets/materials"
mkdir -p "$out"
for mat in "$src"/*.mat; do
  name="$(basename "$mat" .mat)"
  "$MATC" -p mobile -a opengl -a vulkan -o "$out/$name.filamat" "$mat"
  echo "compiled $name.filamat"
done
