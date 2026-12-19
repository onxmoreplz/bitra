package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * 칩 재질: 구슬을 담은 날은 미디엄 월넛(토프 브라운), 그 밖의 날은 단풍나무색,
 * 앞으로 올 날은 채도를 더 낮춘 단풍나무색. 못은 칩보다 한 단계 밝은 나무색이다.
 */
internal enum class ChipTone(
    val top: Color,
    val bottom: Color,
    val edge: Color,
    val side: Color,
    val grain: Color,
    val peg: Color,
) {
    Walnut(WalnutTop, WalnutBottom, WalnutEdge, WalnutSide, WalnutGrain, WalnutPeg),
    Future(FutureTop, FutureBottom, FutureEdge, FutureSide, FutureGrain, FuturePeg),
    Maple(MapleTop, MapleBottom, MapleEdge, MapleSide, MapleGrain, MaplePeg),
    ;

    /** 못의 그늘 쪽 색: 못 색을 살짝 어둡게 한 값 (생성자 인자를 7개 미만으로 두려고 계산한다). */
    val pegShade: Color get() = lerp(peg, Color.Black, PEG_SHADE_MIX)
}

private const val PEG_SHADE_MIX = 0.16f

private val WalnutTop = Color(0xFFA06F4D)
private val WalnutBottom = Color(0xFF7A4A30)
private val WalnutEdge = Color(0xFF5C3822)
private val WalnutSide = Color(0xFF472C1C)
private val WalnutGrain = Color(0xFF4B2D1B)
private val WalnutPeg = Color(0xFFD8BC92)

private val MapleTop = Color(0xFFF6EAD3)
private val MapleBottom = Color(0xFFEBD8B8)
private val MapleEdge = Color(0xFFD3BC96)
private val MapleSide = Color(0xFFB99E74)
private val MapleGrain = Color(0xFFB08F5E)
private val MaplePeg = Color(0xFFDCC49C)

private val FutureTop = Color(0xFFF1E8D7)
private val FutureBottom = Color(0xFFE6DAC3)
private val FutureEdge = Color(0xFFD9CCB2)
private val FutureSide = Color(0xFFCDBFA3)
private val FutureGrain = Color(0xFFCDBB98)
private val FuturePeg = Color(0xFFE2D1AF)
