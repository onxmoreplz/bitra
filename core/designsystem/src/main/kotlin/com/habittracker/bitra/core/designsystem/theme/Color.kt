package com.habittracker.bitra.core.designsystem.theme

import androidx.compose.ui.graphics.Color

// 흰 배경 + 중립 잉크 (2026-12-03: 누런 톤 금지, 순백). 의미가 아니라 역할 이름으로 둔다.
internal val Paper = Color(0xFFFFFFFF)
internal val PaperRaised = Color(0xFFFFFFFF)
internal val PaperSunken = Color(0xFFF4F3F1)
internal val Ink = Color(0xFF2B2926)
internal val InkQuiet = Color(0xFF6F6D6A) // 흰 바탕 대비 4.9:1 (예전 #8A8379 는 3.65:1)
internal val Hairline = Color(0xFFE7E5E2)
internal val Sage = Color(0xFF46563A)

// 주색: 밝은 너도밤나무 #E2D3BF 와 그 위 글자색 (2026-12-03 확정)
internal val Wood = Color(0xFFE2D3BF)
internal val WoodGrain = Color(0xFF4A3828)

// 밤 (2026-12-28): 메인의 밤 벽과 같은 밝기의 따뜻한 회색. 검게 하지 않는다 (사용자 요청 "너무 어둡게 말고").
// 흐린 글자까지 바탕 대비 4.5:1 을 넘는 가장 밝은 바탕이다. 창과 시트는 한 단계 밝다
internal val NightPaper = Color(0xFF4B4845)
internal val NightPaperRaised = Color(0xFF56524E)
internal val NightPaperSunken = Color(0xFF403D3A)
internal val NightInk = Color(0xFFF4ECDE)
internal val NightInkQuiet = Color(0xFFCFC8BC)
internal val NightHairline = Color(0xFF6B6661)
internal val NightRed = Color(0xFFF6B0A2)
