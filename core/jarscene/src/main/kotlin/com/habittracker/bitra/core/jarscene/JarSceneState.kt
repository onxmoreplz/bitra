package com.habittracker.bitra.core.jarscene

import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.EventBead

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
    /** 기념일 구슬의 자리(담은 순서, 0부터)와 모양. 그 구슬은 색 대신 그날의 모양으로 그린다. */
    val eventBeads: Map<Int, EventBead> = emptyMap(),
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
    /**
     * 가장 나중에 담은 구슬에서 병 오른쪽으로 뻗는 지시선 옆 글줄 (예: "35번째 구슬"). null 이면 그리지 않는다.
     * 더미가 멈춘 뒤에만 보인다 (2026-12-18). [highlightLatest] 면 이 화면에서 방금 담은 구슬이 있을 때만 보이고,
     * 화면을 막 열었을 때는 비워 둔다 (2026-12-28).
     */
    val calloutLabel: String? = null,
    /**
     * 지시선 글줄을 병 바닥에서 띄우는 최소 높이 (보이는 병 높이에 대한 비율). 구슬이 적어 점이 이보다 낮으면
     * 선이 비스듬히 올라갔다가 옆으로 꺾인다. 병 옆 상판에 물건이 놓일 때 글줄이 겹치지 않게 한다 (2026-12-23).
     */
    val calloutClearance: Float = 0f,
    /** 이 화면에서 방금 담은 구슬을 은은한 빛으로 도드라지게 한다. 되돌리거나 새로 담으면 그 구슬로 옮겨 간다. */
    val highlightLatest: Boolean = false,
    /** 병 밑의 옅은 그늘을 장면이 그릴지. 장면 밖에서 빛에 맞춘 병 그림자를 따로 깔면 끈다 (2026-12-27). */
    val footShadow: Boolean = true,
    /** 구슬을 물리 크기의 몇 배로 그릴지. 멀리 보이는 작은 병은 조금 작게 그린다 ([STILL_BEAD_SCALE]). */
    val beadScale: Float = 1f,
)
