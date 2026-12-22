package com.habittracker.bitra.core.jarscene

/** 장면 안 병의 자리. 장면 밖에서 병에 맞춰 무언가를 놓을 때(선반, 봉인 연출의 도착점) 쓴다. */
object JarSceneLayout {
    /** 병 바닥이 놓이는 높이: 장면 높이 중 위에서부터의 비율. */
    const val FLOOR_FRACTION = 0.72f

    /** 병 그림이 차지하는 장면 높이의 비율. 병 위쪽 끝은 [FLOOR_FRACTION] - 이 값이다. */
    const val JAR_HEIGHT_FRACTION = 0.56f
}
