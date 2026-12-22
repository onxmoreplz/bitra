package com.habittracker.bitra.feature.diary

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

/**
 * 종이에 인쇄된 줄 한 가닥 (2026-12-22 사진 시안의 줄 노트). 책등([spine])에서 바깥([reach] 의 부호가 방향)으로 가며,
 * 책등 쪽에서는 말려 들어가는 종이를 따라 아래로 휘고, 종이 끝에 닿기 조금 전에 멈춘다.
 * @param centimetres 책등에서 종이 끝까지의 실제 폭. 그림을 만든 `scripts/diary/render_diary_desk.py` 의 reach 와 같다.
 */
internal fun DrawScope.drawPageRule(y: Float, spine: Float, reach: Float, centimetres: Float) {
    val scale = abs(reach) / centimetres
    val level = leafRise(LEVEL_AT, centimetres)
    val path = Path()
    for (step in 0..RULE_STEPS) {
        // 휘는 곳(책등 쪽)에 점을 몰아 찍는다
        val t = (step.toFloat() / RULE_STEPS).pow(2) * RULE_END
        val sag = (level - leafRise(t, centimetres)) * BLOCK_CM * HEIGHT_ON_SCREEN * scale
        if (step == 0) path.moveTo(spine + reach * t, y + sag) else path.lineTo(spine + reach * t, y + sag)
    }
    drawPath(path, RuleInk, style = Stroke(width = RuleWidth.toPx()))
}

/** 책등에서 폭의 [t] 만큼 떨어진 곳의 종이 높이 (0~1). 렌더링 스크립트의 leaf_height 와 같은 식. */
private fun leafRise(t: Float, centimetres: Float): Float =
    (1f - exp(-(t * centimetres / CURL_CM).pow(CURL_POWER))) * (1f - OUTER_DROP * t.pow(OUTER_POWER))

/** 글줄 높이 가운데 줄이 놓이는 자리: 글자 바로 아래. */
internal const val RULE_IN_LINE = 0.86f

private val RuleInk = Color(0x7A5C5D66)
private val RuleWidth = 0.7.dp
private const val RULE_STEPS = 32
private const val RULE_END = 0.955f
private const val LEVEL_AT = 0.6f
private const val BLOCK_CM = 0.56f

/** 1cm 높아질 때 화면에서 올라가는 cm (60도로 내려다본다). */
private const val HEIGHT_ON_SCREEN = 0.5f
private const val CURL_CM = 0.62f
private const val CURL_POWER = 0.95f
private const val OUTER_DROP = 0.26f
private const val OUTER_POWER = 2.2f
