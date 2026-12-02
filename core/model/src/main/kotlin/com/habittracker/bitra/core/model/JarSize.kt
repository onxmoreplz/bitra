package com.habittracker.bitra.core.model

private const val SMALL_JAR_BEADS = 30
private const val LARGE_JAR_BEADS = 100

/**
 * 습관을 만들 때 고르는 병 크기. 병이 클수록 한 병을 채우는 데 구슬이 더 든다.
 * 구슬 크기는 같고 병만 작아져서, 어느 쪽이든 가득 차면 병의 85% 높이쯤 된다.
 */
enum class JarSize(val beads: Int) {
    SMALL(SMALL_JAR_BEADS),
    LARGE(LARGE_JAR_BEADS),
    ;

    companion object {
        /** 저장된 구슬 수에서 크기를 복원한다. 모르는 값은 기본 병(LARGE). */
        fun fromBeads(beads: Int): JarSize = entries.firstOrNull { it.beads == beads } ?: LARGE
    }
}
