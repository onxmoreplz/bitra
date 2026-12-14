package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.graphics.Color

/** 칩 재질: 구슬을 담은 날은 호두색, 그 밖의 날은 단풍나무색. 못은 칩보다 한 단계 밝은 나무색이다. */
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

private val WalnutTop = Color(0xFF875E45)
private val WalnutBottom = Color(0xFF72492F)
private val WalnutEdge = Color(0xFF5A3822)
private val WalnutPeg = Color(0xFFC4A57E)
private val WalnutPegShade = Color(0xFFA98A62)
private val MapleTop = Color(0xFFF6EAD3)
private val MapleBottom = Color(0xFFEBD8B8)
private val MapleEdge = Color(0xFFD3BC96)
private val MaplePeg = Color(0xFFDCC49C)
private val MaplePegShade = Color(0xFFC3A87C)
private val WalnutSide = Color(0xFF47281A)
private val WalnutGrain = Color(0xFF3A1F12)
private val MapleSide = Color(0xFFB99E74)
private val MapleGrain = Color(0xFFB08F5E)
