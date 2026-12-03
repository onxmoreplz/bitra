package com.habittracker.bitra.core.jarscene

import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadStyle

/**
 * 병 장면이 받는 유일한 입력 (ARCH-03). 화면(ViewModel)은 "지금 병에 몇 알, 어떤 색"만 알려주고,
 * 떨어지고 부딪히는 연출은 장면이 스스로 만든다 (MVI-05).
 */
data class JarSceneState(
    val beadCount: Int,
    val beadStyle: BeadStyle,
    /** 병 하나에 들어가는 구슬 수. 30이면 작은 병, 아니면 기본 병(100). 습관마다 고정이다. */
    val beadCapacity: Int = 100,
    /** 완성한 병 수. 트레이는 없앴고(2026-12-02) 이 수를 어떻게 보여줄지는 미정이다 (AGENTS.md). */
    val completedJars: Int = 0,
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
