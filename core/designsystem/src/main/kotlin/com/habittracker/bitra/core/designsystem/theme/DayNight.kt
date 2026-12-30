package com.habittracker.bitra.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * 낮과 밤에 달라지는 색 한 쌍 (2026-12-28). 테마의 색([MaterialTheme])에 없는 색은 모두 이것으로 정해, 밤에 한쪽만 하얗게 남지 않게 한다.
 * 그리기 단계(`drawBehind`, `Canvas`)에서는 읽을 수 없으므로 [now] 를 밖에서 꺼내 넘긴다.
 */
@Immutable
class DayNight(private val day: Color, private val night: Color) {
    val now: Color
        @Composable @ReadOnlyComposable
        get() = if (MaterialTheme.colorScheme.isNight) night else day
}

/** 지금 밤 테마인지. */
val ColorScheme.isNight: Boolean get() = background == NightPaper

/** 밤에 여러 화면이 함께 쓰는 색. 낮의 색은 자리마다 다르지만 어두운 바탕에서는 이만큼 밝아야 읽힌다. */
object NightTones {
    /** 화면의 바탕. */
    val Paper = NightPaper
    val Ink = NightInk
    val Soft = NightInkQuiet

    /** 한 단계 흐린 글자: 작은 설명, 화살표. */
    val Quiet = Color(0xFFBDB5A9)

    /** 가장 흐린 글자: 빈 칸의 안내, 고르지 않은 말. */
    val Faint = Color(0xFFAFA79C)
    val Line = NightHairline

    /** 되돌릴 수 없는 일, 쉬는 날. */
    val Red = NightRed

    /** 고른 것에 찍는 흙 구슬. */
    val Clay = Color(0xFFEBAA8C)

    /** 바탕보다 한 단계 밝은 자리: 상자, 아이콘 접시, 띠. */
    val Dish = Color(0xFF625D57)
}
