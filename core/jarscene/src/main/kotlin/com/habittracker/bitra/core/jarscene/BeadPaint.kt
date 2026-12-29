package com.habittracker.bitra.core.jarscene

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.EventBead

/**
 * 장면의 구슬마다 색 (병에 담긴 순서). 화면이 [colors] 를 바꾸면 렌더러가 다음 프레임에 그 구슬의 재질만 바꿔 끼운다.
 *
 * 전에는 병 하나에 색 구성(BeadStyle) 하나를 받아 장면을 만들 때 색을 고정했다. 함께 채우는 병에서는
 * 구슬 주인이 색을 정하고, 상대 구슬이 나중에 도착하면 색이 들어설 자리가 바뀔 수 있어 장면을 다시 만들지 않고 칠한다.
 */
internal class BeadPaint(colors: List<BeadColor> = emptyList(), events: Map<Int, EventBead> = emptyMap()) {

    var colors: List<BeadColor> = colors
        set(value) {
            if (field == value) return
            field = value
            version++
        }

    /** 기념일 구슬의 자리와 모양. 여기 있는 구슬은 색 대신 그 그림으로 그린다. */
    var events: Map<Int, EventBead> = events
        set(value) {
            if (field == value) return
            field = value
            version++
        }

    /** 색이나 기념일 구슬이 바뀔 때마다 오른다. 그리기 단계에서 읽으면 색이 바뀔 때 다시 그려진다. */
    var version: Int by mutableIntStateOf(0)
        private set

    /** 목록보다 뒤의 구슬(아직 화면 상태가 따라오지 않은 구슬)은 마지막 색을 따른다. */
    fun colorAt(index: Int): BeadColor = colors.getOrElse(index) { colors.lastOrNull() ?: BeadColor.WHITE }
}
