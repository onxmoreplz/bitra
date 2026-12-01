package com.example.habittracker.core.model

/** 한 습관(유리병)에 담기는 구슬의 색 구성. 습관을 만들 때 고르고 병 단위로 고정된다. */
enum class BeadStyle {
    WHITE,
    BLACK,

    /** 검정부터 시작해 흰색과 번갈아 담긴다. */
    ALTERNATING,
    ;

    /** [index]번째(0부터) 구슬의 색. */
    fun colorAt(index: Int): BeadColor {
        require(index >= 0) { "index must be non-negative: $index" }
        return when (this) {
            WHITE -> BeadColor.WHITE
            BLACK -> BeadColor.BLACK
            ALTERNATING -> if (index % 2 == 0) BeadColor.BLACK else BeadColor.WHITE
        }
    }
}

/** 렌더러가 재질을 고를 때 쓰는 실제 구슬 색. 둘 다 무광이다. */
enum class BeadColor { WHITE, BLACK }
