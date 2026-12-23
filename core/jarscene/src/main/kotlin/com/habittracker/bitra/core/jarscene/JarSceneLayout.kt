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

    /** [capacity] 알 병에서 구슬 지름 ÷ 보이는 병 높이. 병 밖에 같은 크기의 구슬을 놓을 때 쓴다. */
    fun beadToJarHeight(capacity: Int): Float {
        val world = BeadWorld.tumbler(PhysicsConfig(), capacity)
        val diameter = 2f * world.beadRadius * IMG_INNER_HALF_WIDTH / world.jar.widestRadius()
        return diameter / (IMG_SILL_Y - IMG_RIM_Y)
    }
}
