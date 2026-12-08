package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.JarThumbnail
import com.habittracker.bitra.core.model.BeadStyle

private val JarWidth = 34.dp
private val JarGap = 14.dp
private val SlotHeight = 50.dp
private val PlankHeight = 8.dp
private val PlantWidth = 40.dp
private val PlantSink = 2.dp
private val ShelfWood = Color(0xFFD9B88F)
private val ShelfWoodLight = Color(0xFFEBD3B0)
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
) {
    val density = LocalDensity.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = if (jars == 0) {
                stringResource(R.string.habit_detail_shelf_empty_label)
            } else {
                pluralStringResource(R.plurals.habit_detail_shelf_label, jars, jars)
            }.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        if (jars == 0) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(JarGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(EMPTY_SLOTS) { EmptySlot() }
                Text(
                    text = stringResource(R.string.habit_detail_shelf_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(JarGap)) {
                items(jars) {
                    JarThumbnail(
                        beadsInJar = capacity,
                        capacity = capacity,
                        beadStyle = beadStyle,
                        sealed = true,
                        modifier = Modifier.width(JarWidth),
                    )
                }
            }
        }
        ShelfPlant(modifier = Modifier.align(Alignment.End))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(PlankHeight)
                .background(
                    Brush.verticalGradient(listOf(ShelfWoodLight, ShelfWood)),
                    MaterialTheme.shapes.extraSmall,
                )
                // 다음 병이 놓일 자리(판 위, 지금 병들 바로 오른쪽)를 화면 좌표로 알린다. 봉인 연출의 도착점이다
                .onGloballyPositioned { plank ->
                    with(density) {
                        val step = (JarWidth + JarGap).toPx()
                        val left = (jars * step).coerceAtMost(plank.size.width - JarWidth.toPx())
                        onNextSlotPlace(plank.positionInRoot() + Offset(left + JarWidth.toPx() / 2, 0f))
                    }
                },
        ) {}
    }
}

/** 판 위의 올리브 화분은 장식이다 (시안). 판 오른쪽 끝에 앉는다. */
@Composable
private fun ShelfPlant(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.olive_plant),
        contentDescription = null,
        modifier = modifier.width(PlantWidth).padding(end = 6.dp).offset(y = PlantSink),
    )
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
