package com.example.habittracker.core.model

/**
 * 담은 구슬 수에서 유리병 진행 상태를 계산한다. 따로 저장하지 않고 항상 [BeadDrop]에서 파생한다.
 *
 * 100알이 차면 트레이 슬롯 하나가 채워지고 다음 병이 시작된다.
 * 단, 딱 100의 배수일 때는 사용자가 "새 병 시작하기"를 누르기 전까지 꽉 찬 병을 보여준다.
 */
data class JarProgress(val totalBeads: Int) {

    init {
        require(totalBeads >= 0) { "totalBeads must be non-negative: $totalBeads" }
    }

    /** 다 채운 병의 수 = 트레이에 채워진 슬롯 수. */
    val completedJars: Int get() = totalBeads / BEADS_PER_JAR

    /** 방금 한 병을 다 채웠는가. 이때 화면은 꽉 찬 병과 "새 병 시작하기"를 보여준다. */
    val isJarJustFilled: Boolean get() = totalBeads > 0 && totalBeads % BEADS_PER_JAR == 0

    /** 지금 화면의 병에 들어 있는 구슬 수. 방금 채운 경우 100. */
    val beadsInCurrentJar: Int
        get() = if (isJarJustFilled) BEADS_PER_JAR else totalBeads % BEADS_PER_JAR

    companion object {
        const val BEADS_PER_JAR = 100

        fun of(drops: List<BeadDrop>, habitId: String): JarProgress =
            JarProgress(drops.count { it.habitId == habitId && it.isActive })
    }
}
