package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.JarThumbnail
import com.habittracker.bitra.core.designsystem.component.Plank
import com.habittracker.bitra.core.designsystem.component.PlankFace
import com.habittracker.bitra.core.model.BeadStyle

private val JarWidth = 34.dp
private val JarGap = 14.dp
private val SlotHeight = 50.dp
private val SlotLine = Color(0xFFDCBFA3)
private const val EMPTY_SLOTS = 3
private const val DASH = 8f
private const val GAP = 6f
private const val SLOT_CORNER = 18f

/** 다 채워 봉인한 병이 놓이는 선반 (2026-12-03 A안). 개수 제한 없이 가로로 넘긴다. */
@Composable
internal fun ShelfRow(
    jars: Int,
    capacity: Int,
    beadStyle: BeadStyle,
    modifier: Modifier = Modifier,
    onNextSlotPlace: (Offset) -> Unit = {},
    onOpenJar: (Int) -> Unit = {},
) {
    val density = LocalDensity.current
    val label = if (jars == 0) {
        stringResource(R.string.habit_detail_shelf_empty_label)
    } else {
        pluralStringResource(R.plurals.habit_detail_shelf_label, jars, jars)
    }
    Column(modifier = modifier.fillMaxWidth().semantics { contentDescription = label }) {
        // 시안: 선반 줄 위에 "선반 · 2병" 글줄
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        if (jars == 0) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(JarGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(EMPTY_SLOTS) { EmptySlot() }
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(JarGap)) {
                items(jars) { index ->
                    JarThumbnail(
                        beadsInJar = capacity,
                        capacity = capacity,
                        beadStyle = beadStyle,
                        sealed = true,
                        modifier = Modifier
                            .width(JarWidth)
                            .clickable(role = Role.Button) { onOpenJar(index) },
                    )
                }
            }
        }
        // 설명 글줄 없이 오크 사진 판자만 둔다 (2026-12-09). 판자 윗면이 병 바닥을 살짝 덮어 병이 판자 위에 서 보인다
        Plank(
            modifier = Modifier
                .offset(y = -PlankFace / 2)
                // 다음 병이 놓일 자리(판 위, 지금 병들 바로 오른쪽)를 화면 좌표로 알린다. 봉인 연출의 도착점이다
                .onGloballyPositioned { plank ->
                    with(density) {
                        val step = (JarWidth + JarGap).toPx()
                        val left = (jars * step).coerceAtMost(plank.size.width - JarWidth.toPx())
                        val slotCenter = left + JarWidth.toPx() / 2
                        onNextSlotPlace(plank.positionInRoot() + Offset(slotCenter, PlankFace.toPx() / 2))
                    }
                },
        )
    }
}

@Composable
private fun EmptySlot(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(JarWidth, SlotHeight)) {
        drawRoundRect(
            color = SlotLine,
            cornerRadius = CornerRadius(SLOT_CORNER),
            style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH, GAP))),
        )
    }
}
