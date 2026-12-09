package com.habittracker.bitra.core.jarscene

import androidx.compose.runtime.Immutable
import com.habittracker.bitra.core.model.BeadPosition

/**
 * 쌓여 멈춘 구슬 위치 묶음 (담은 순서). 컴포저블 파라미터로 안정적으로 넘기려고 목록을 감쌌다.
 * [settledPile] 로 미리 계산하고, [JarStill] 에 넘기거나 [JarSceneState.restingPositions] 에 쓴다.
 */
@Immutable
class SettledPile(val positions: List<BeadPosition>)
