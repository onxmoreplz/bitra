package com.habittracker.bitra.core.jarscene

import com.habittracker.bitra.core.physics.BeadWorld
import com.habittracker.bitra.core.physics.PhysicsConfig

/** 장면 안 병의 자리. 장면 밖에서 병에 맞춰 무언가를 놓을 때(선반, 봉인 연출의 도착점) 쓴다. */
object JarSceneLayout {
    /** 병 바닥이 놓이는 높이: 장면 높이 중 위에서부터의 비율. */
    const val FLOOR_FRACTION = 0.72f

    /** 병 그림이 차지하는 장면 높이의 비율. 병 위쪽 끝은 [FLOOR_FRACTION] - 이 값이다. */
    const val JAR_HEIGHT_FRACTION = 0.56f

    /** 병 그림 위아래의 빈 곳을 뺀, 눈에 보이는 병 높이 ÷ 장면 높이. */
    const val VISIBLE_JAR_FRACTION = JAR_HEIGHT_FRACTION * (IMG_SILL_Y - IMG_RIM_Y) / IMG_HEIGHT

    /**
     * 병을 나란히 놓을 때 [capacity] 알 병을 그리는 크기 (100알 병이 1). 메인 선반과 보관함이 쓴다.
     * 실제 병의 높이 비율 그대로라 어느 병에서나 구슬 크기가 똑같다 (2027-01-01 사용자 지적 "30알 병의 구슬이 너무 커 보인다").
     */
    fun jarScale(capacity: Int): Float = when {
        capacity <= BeadWorld.TINY_TUMBLER_CAPACITY -> TINY_SCALE
        capacity <= BeadWorld.SMALL_TUMBLER_CAPACITY -> SMALL_SCALE
        else -> 1f
    }

    /** 병 하나만 가까이 볼 때(상세 화면·병 한 개 화면·위젯)의 크기. 견줄 병이 없어 [jarScale] 보다 조금 크게 둔다. */
    fun closeUpScale(capacity: Int): Float = when {
        capacity <= BeadWorld.TINY_TUMBLER_CAPACITY -> TINY_CLOSE_UP
        capacity <= BeadWorld.SMALL_TUMBLER_CAPACITY -> SMALL_CLOSE_UP
        else -> 1f
    }

    /** [capacity] 알 병에서 구슬 지름 ÷ 보이는 병 높이. 병 밖에 같은 크기의 구슬을 놓을 때 쓴다. */
    fun beadToJarHeight(capacity: Int): Float {
        val world = BeadWorld.tumbler(PhysicsConfig(), capacity)
        val diameter = 2f * world.beadRadius * IMG_INNER_HALF_WIDTH / world.jar.widestRadius()
        return diameter / (IMG_SILL_Y - IMG_RIM_Y)
    }

    private const val TINY_SCALE = BeadWorld.TINY_TUMBLER_HEIGHT / BeadWorld.TUMBLER_HEIGHT
    private const val SMALL_SCALE = BeadWorld.SMALL_TUMBLER_HEIGHT / BeadWorld.TUMBLER_HEIGHT
    private const val TINY_CLOSE_UP = 0.65f
    private const val SMALL_CLOSE_UP = 0.783f
}
