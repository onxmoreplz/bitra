package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones

private val CardShape = RoundedCornerShape(16.dp)
private val CardFill = DayNight(Color(0xFFFFFFFF), NightTones.Dish)
private val CardEdge = DayNight(Color(0xFFE7E5E2), Color(0xFF78726B))
private val CardShadow = Color(0x1F6E503D)

/** 입력 화면의 상자: 아이보리 종이색 판에 얇은 테두리와 옅은 그림자 (2026-12-10 시안). */
@Composable
fun Modifier.bitraCard(): Modifier = this
    .shadow(2.dp, CardShape, ambientColor = CardShadow, spotColor = CardShadow)
    .background(CardFill.now, CardShape)
    .border(1.dp, CardEdge.now, CardShape)

/**
 * 짙은 호두색: 주 버튼, 켠 스위치, 커서. 다이어리 가죽 표지와 같은 깊은 갈색이다
 * (2026-12-27, 붉은 기가 돌던 #9C6E52 를 바꿈: 밝은 오크 마루 위에서도 또렷하고 흰 글자 대비가 9.8:1).
 */
val BitraWalnut = Color(0xFF5A3D2B)

/** 고른 날·커서·지금 자리처럼 호두색으로 짚어 주는 것. 밤에는 호두색이 묻혀 밝은 원목색으로 바뀐다. */
val BitraAccent = DayNight(day = BitraWalnut, night = WoodFill)

/** [BitraAccent] 로 채운 자리 위의 글자. */
val BitraOnAccent = DayNight(day = Color.White, night = OnWood)
