package com.habittracker.bitra.core.model

/**
 * 담은 구슬 수에서 유리병 진행 상태를 계산한다. 따로 저장하지 않고 항상 [BeadDrop]에서 파생한다.
 *
 * [beadsPerJar]알(기본 100)이 차면 트레이 슬롯 하나가 채워지고 다음 병이 시작된다.
 * 단, 딱 [beadsPerJar]의 배수일 때는 사용자가 "새 병 시작하기"를 누르기 전까지 꽉 찬 병을 보여준다.
 */
data class JarProgress(val totalBeads: Int, val beadsPerJar: Int = BEADS_PER_JAR) {

    init {
        require(totalBeads >= 0) { "totalBeads must be non-negative: $totalBeads" }
        require(beadsPerJar > 0) { "beadsPerJar must be positive: $beadsPerJar" }
    }

    /** 다 채운 병의 수 = 트레이에 채워진 슬롯 수. */
    val completedJars: Int get() = totalBeads / beadsPerJar

    /** 방금 한 병을 다 채웠는가. 이때 화면은 꽉 찬 병과 "새 병 시작하기"를 보여준다. */
    val isJarJustFilled: Boolean get() = totalBeads > 0 && totalBeads % beadsPerJar == 0

    /** 지금 화면의 병에 들어 있는 구슬 수. 방금 채운 경우 [beadsPerJar]. */
    val beadsInCurrentJar: Int
        get() = if (isJarJustFilled) beadsPerJar else totalBeads % beadsPerJar

    /** 꽉 찬 병을 이미 봉인했는가. [Habit.sealedAtBeads] 와 비교한다. */
    fun isSealed(sealedAtBeads: Int?): Boolean = isJarJustFilled && sealedAtBeads == totalBeads

    /** 봉인까지 반영한 지금 병의 구슬 수: 방금 찬 병을 봉인했으면 새 빈 병이라 0이다. */
    fun beadsInJar(sealedAtBeads: Int?): Int = if (isSealed(sealedAtBeads)) 0 else beadsInCurrentJar

    companion object {
        const val BEADS_PER_JAR = 100

        fun of(drops: List<BeadDrop>, habitId: String): JarProgress =
            JarProgress(drops.count { it.habitId == habitId && it.isActive })
    }
}
