package com.example.habittracker.core.jarscene

import com.example.habittracker.core.model.BeadPosition
import com.example.habittracker.core.model.BeadStyle

/**
 * 병 장면이 받는 유일한 입력 (ARCH-03). 화면(ViewModel)은 "지금 병에 몇 알, 어떤 색"만 알려주고,
 * 떨어지고 부딪히는 연출은 장면이 스스로 만든다 (MVI-05).
 */
data class JarSceneState(
    val beadCount: Int,
    val beadStyle: BeadStyle,
    /**
     * 병에 든 구슬의 저장된 정지 위치 (담은 순서, ARCH-05). 장면을 처음 만들 때만 쓴다.
     * 위치가 없는(null) 구슬은 그 자리에서 다시 떨어뜨려 쌓는다.
     */
    val restingPositions: List<BeadPosition?> = emptyList(),
)
