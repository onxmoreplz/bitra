package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.graphics.Color

/** 칩 재질: 구슬을 담은 날은 미디엄 월넛(토프 브라운), 그 밖의 날은 단풍나무색, 앞으로 올 날은 채도를 더 낮춘 단풍나무색. 못은 칩보다 한 단계 밝은 나무색이다. */
internal enum class ChipTone(
    val top: Color,
    val bottom: Color,
    val edge: Color,
    val side: Color,
    val grain: Color,
    val peg: Color,
    val pegShade: Color,
) {
    Walnut(
        top = WalnutTop,
        bottom = WalnutBottom,
        edge = WalnutEdge,
        side = WalnutSide,
        grain = WalnutGrain,
        peg = WalnutPeg,
        pegShade = WalnutPegShade,
    ),
    Future(
        top = FutureTop,
        bottom = FutureBottom,
        edge = FutureEdge,
        side = FutureSide,
        grain = FutureGrain,
        peg = FuturePeg,
        pegShade = FuturePegShade,
    ),
    Maple(
        top = MapleTop,
        bottom = MapleBottom,
        edge = MapleEdge,
        side = MapleSide,
        grain = MapleGrain,
        peg = MaplePeg,
        pegShade = MaplePegShade,
    ),
}

private val WalnutTop = Color(0xFF9C7659)
private val WalnutBottom = Color(0xFF86624A)
private val WalnutEdge = Color(0xFF6A4B37)
private val WalnutPeg = Color(0xFFCDB08A)
private val WalnutPegShade = Color(0xFFAC8C67)
private val MapleTop = Color(0xFFF6EAD3)
private val MapleBottom = Color(0xFFEBD8B8)
private val MapleEdge = Color(0xFFD3BC96)
private val MaplePeg = Color(0xFFDCC49C)
private val MaplePegShade = Color(0xFFC3A87C)
private val WalnutSide = Color(0xFF5A402F)
private val WalnutGrain = Color(0xFF5B3F2C)
private val MapleSide = Color(0xFFB99E74)
private val MapleGrain = Color(0xFFB08F5E)
private val FutureTop = Color(0xFFF1E8D7)
private val FutureBottom = Color(0xFFE6DAC3)
private val FutureEdge = Color(0xFFD9CCB2)
private val FutureSide = Color(0xFFCDBFA3)
private val FutureGrain = Color(0xFFCDBB98)
private val FuturePeg = Color(0xFFE2D1AF)
private val FuturePegShade = Color(0xFFCDBA94)
