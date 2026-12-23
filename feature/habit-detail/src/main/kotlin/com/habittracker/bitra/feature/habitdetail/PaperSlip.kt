package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.GowunDodum

internal val PaperInk = Color(0xFF2E2A25)
private val SproutGreen = Color(0xFF6F9A5C)

/**
 * 종이 조각 한 장 (2026-12-09 시안, 2026-12-22 종이를 [NotePaper] 로 바꿈). 날짜·시각은 왼쪽 위에 작게,
 * 메모는 가운데에, 몇 번째 구슬인지는 오른쪽 아래에 둔다. 장마다 살짝 기울인다.
 * 배경 천·소품은 그리지 않고 종이만 그린다.
 */
@Composable
internal fun PaperSlip(
    date: String,
    note: String,
    ordinal: Int,
    tilt: Float,
    modifier: Modifier = Modifier,
) {
    NotePaper(modifier = modifier.rotate(tilt).fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = SLIP_PADDING_X, vertical = SLIP_PADDING_Y)) {
            Text(
                text = date,
                style = MaterialTheme.typography.labelSmall,
                color = PaperInk.copy(alpha = DATE_INK_ALPHA),
            )
            Text(
                text = note,
                style = MaterialTheme.typography.titleMedium,
                // 사용자가 적은 글은 다이어리와 같은 글꼴로 보인다
                fontFamily = GowunDodum,
                fontWeight = FontWeight.Normal,
                color = PaperInk,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = NOTE_PADDING_Y),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(SPROUT_GAP, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.habit_detail_slip_footer, ordinal),
                    style = MaterialTheme.typography.labelSmall,
                    color = PaperInk.copy(alpha = FOOTER_INK_ALPHA),
                )
                Canvas(modifier = Modifier.size(SPROUT_SIZE)) { drawSprout() }
            }
        }
    }
}

/** 오른쪽 아래의 작은 새싹: 줄기 하나에 잎 두 장. */
private fun DrawScope.drawSprout() {
    val cx = size.width / 2
    val joint = size.height * SPROUT_JOINT
    drawLine(
        color = SproutGreen,
        start = Offset(cx, size.height),
        end = Offset(cx, joint),
        strokeWidth = size.width * SPROUT_STEM,
        cap = StrokeCap.Round,
    )
    listOf(-1f, 1f).forEach { side ->
        val leaf = Path().apply {
            moveTo(cx, joint)
            quadraticTo(
                cx + side * size.width * LEAF_BELLY,
                joint + size.height * LEAF_SAG,
                cx + side * size.width * LEAF_REACH,
                size.height * LEAF_TIP,
            )
            quadraticTo(cx + side * size.width * LEAF_BACK, size.height * LEAF_TIP, cx, joint)
            close()
        }
        drawPath(leaf, SproutGreen)
    }
}

private const val DATE_INK_ALPHA = 0.8f
private const val FOOTER_INK_ALPHA = 0.7f
private const val SPROUT_JOINT = 0.55f
private const val SPROUT_STEM = 0.12f
private const val LEAF_BELLY = 0.5f
private const val LEAF_SAG = 0.1f
private const val LEAF_REACH = 0.46f
private const val LEAF_TIP = 0.12f
private const val LEAF_BACK = 0.04f
private val SLIP_PADDING_X: Dp = 24.dp
private val SLIP_PADDING_Y: Dp = 18.dp
private val NOTE_PADDING_Y: Dp = 22.dp
private val SPROUT_GAP: Dp = 6.dp
private val SPROUT_SIZE: Dp = 14.dp
