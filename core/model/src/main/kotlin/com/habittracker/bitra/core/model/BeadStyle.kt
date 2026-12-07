package com.habittracker.bitra.core.model

/** 한 습관(유리병)에 담기는 구슬의 색 구성. 습관을 만들 때 고르고 병 단위로 고정된다. */
enum class BeadStyle {
    WHITE,

    /** 원목색 구슬. 2026-12-03 검정 구슬을 대신했다 (바둑돌 인상이 강해서). */
    WOOD,

    /** 원목색부터 시작해 흰색과 번갈아 담긴다. */
    ALTERNATING,
    ;

    /** [index]번째(0부터) 구슬의 색. */
    fun colorAt(index: Int): BeadColor {
        require(index >= 0) { "index must be non-negative: $index" }
        return when (this) {
            WHITE -> BeadColor.WHITE
            WOOD -> BeadColor.WOOD
            ALTERNATING -> if (index % 2 == 0) BeadColor.WOOD else BeadColor.WHITE
        }
    }

    /** 병에 든 [count] 알의 색, 담은 순서. 장면이 구슬마다 색을 받으므로 개인 병은 이것으로 만든다. */
    fun colorsFor(count: Int): List<BeadColor> = List(count, ::colorAt)

    companion object {
        /**
         * 저장된 이름으로 되돌린다. 2026-12-03 이전에 저장된 "BLACK"은 [WOOD]로 읽는다.
         * DB 마이그레이션 대신 읽을 때 바꾸는 이유: 서버 동기화로 들어오는 옛 사본도 같은 길로 처리된다.
         */
        fun fromStored(name: String): BeadStyle = if (name == LEGACY_BLACK) WOOD else valueOf(name)

        private const val LEGACY_BLACK = "BLACK"
    }
}

/** 렌더러가 재질을 고를 때 쓰는 실제 구슬 색. 둘 다 무광이다. */
enum class BeadColor { WHITE, WOOD }
