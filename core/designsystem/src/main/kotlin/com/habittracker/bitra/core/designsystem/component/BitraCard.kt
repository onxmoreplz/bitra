package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CardShape = RoundedCornerShape(16.dp)
private val CardFill = Color(0xFFFFFFFF)
private val CardEdge = Color(0xFFE7E5E2)
private val CardShadow = Color(0x1F6E503D)

/** 입력 화면의 상자: 아이보리 종이색 판에 얇은 테두리와 옅은 그림자 (2026-12-10 시안). */
fun Modifier.bitraCard(): Modifier = this
    .shadow(2.dp, CardShape, ambientColor = CardShadow, spotColor = CardShadow)
    .background(CardFill, CardShape)
    .border(1.dp, CardEdge, CardShape)

/** 입력 화면의 바탕색. 흰색 (2026-12-14, 누런 아이보리를 없앰). */
val BitraScreenIvory = Color(0xFFFFFFFF)

/**
 * 짙은 호두색 (2026-12-16 새 병 화면 시안): 만들기 버튼·스위치·고른 라디오에 쓴다.
 * 주색(#E2D3BF) 규칙의 예외 — 시안대로.
 */
val BitraWalnut = Color(0xFF9C6E52)
