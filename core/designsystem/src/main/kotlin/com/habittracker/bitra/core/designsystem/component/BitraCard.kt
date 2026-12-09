package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CardShape = RoundedCornerShape(16.dp)
private val CardFill = Color(0xFFF4F0E8)
private val CardEdge = Color(0xFFE6DCCB)
private val CardShadow = Color(0x1F6E503D)

/** 입력 화면의 상자: 아이보리 종이색 판에 얇은 테두리와 옅은 그림자 (2026-12-10 시안). */
fun Modifier.bitraCard(): Modifier = this
    .shadow(2.dp, CardShape, ambientColor = CardShadow, spotColor = CardShadow)
    .background(CardFill, CardShape)
    .border(1.dp, CardEdge, CardShape)

/** 입력 화면의 바탕색. 벽과 같은 따뜻한 아이보리. */
val BitraScreenIvory = Color(0xFFF8F5EF)
