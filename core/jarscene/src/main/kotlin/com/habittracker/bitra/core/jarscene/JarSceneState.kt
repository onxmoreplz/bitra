package com.habittracker.bitra.core.jarscene

import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadColor

/**
 * 병 장면이 받는 유일한 입력 (ARCH-03). 화면(ViewModel)은 "지금 병에 몇 알, 구슬마다 어떤 색"만 알려주고,
 * 떨어지고 부딪히는 연출은 장면이 스스로 만든다 (MVI-05).
 */
data class JarSceneState(
    val beadCount: Int,
    /**
     * 병에 든 구슬마다의 색, 담은 순서 ([beadCount] 개). 개인 병은 색 구성(BeadStyle)으로,
     * 함께 채우는 병은 구슬 주인으로 정한다. 바뀌어도 장면을 새로 만들지 않고 그 구슬만 다시 칠한다.
     */
    val beadColors: List<BeadColor>,
    /** 병 하나에 들어가는 구슬 수. 30이면 작은 병, 아니면 기본 병(100). 습관마다 고정이다. */
    val beadCapacity: Int = 100,
    /** 다 찬 병에 원목 뚜껑을 얹는다 (봉인하는 동안). */
    val sealed: Boolean = false,
    /**
     * 병에 든 구슬의 저장된 정지 위치 (담은 순서, ARCH-05). 장면을 처음 만들 때만 쓴다.
     * 위치가 없는(null) 구슬은 그 자리에서 다시 떨어뜨려 쌓는다.
     */
    val restingPositions: List<BeadPosition?> = emptyList(),
    /** 구슬이 부딪힐 때 소리를 낼지 (설정 화면). */
    val soundsEnabled: Boolean = true,
    /** 구슬이 부딪힐 때 진동을 줄지 (설정 화면). */
    val hapticsEnabled: Boolean = true,
)
