package com.habittracker.bitra.core.model

private const val TINY_JAR_BEADS = 14
private const val SMALL_JAR_BEADS = 30
private const val LARGE_JAR_BEADS = 100

/**
 * 습관을 만들 때 고르는 병 크기. 병이 클수록 한 병을 채우는 데 구슬이 더 든다.
 * 구슬 크기는 같고 병만 작아져서, 어느 쪽이든 가득 차면 병의 85% 높이쯤 된다.
 * 작은 병부터 큰 병 순서로 두며(수정 창에서 키울 때 이 순서를 쓴다), 14알 병은 2026-12-09 에 더했다.
 */
enum class JarSize(val beads: Int) {
    TINY(TINY_JAR_BEADS),
    SMALL(SMALL_JAR_BEADS),
    LARGE(LARGE_JAR_BEADS),
    ;

    companion object {
        /** 저장된 구슬 수에서 크기를 복원한다. 모르는 값은 기본 병(LARGE). */
        fun fromBeads(beads: Int): JarSize = entries.firstOrNull { it.beads == beads } ?: LARGE
    }
}
