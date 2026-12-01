package com.example.habittracker.core.jarscene

import com.example.habittracker.core.model.BeadStyle

/**
 * 병 장면이 받는 유일한 입력 (ARCH-03). 화면(ViewModel)은 "지금 병에 몇 알, 어떤 색"만 알려주고,
 * 떨어지고 부딪히는 연출은 장면이 스스로 만든다 (MVI-05).
 */
data class JarSceneState(
    val beadCount: Int,
    val beadStyle: BeadStyle,
)
