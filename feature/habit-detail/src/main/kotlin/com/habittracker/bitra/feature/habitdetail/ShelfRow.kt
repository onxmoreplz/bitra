package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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
import com.habittracker.bitra.core.designsystem.component.Plank
import com.habittracker.bitra.core.designsystem.component.PlankFace
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.SettledPile
import com.habittracker.bitra.core.jarscene.settledPile
import com.habittracker.bitra.core.model.BeadStyle

private val JarWidth = 64.dp
private val JarGap = 6.dp
private const val STILL_ASPECT = 300f / 220f
private val JarHeight = JarWidth * STILL_ASPECT

// 병 그림 상자는 병보다 아래로 길다. 병 몸통이 차지하는 높이만 칸으로 잡고, 병 바닥이 칸 맨 아래에 오게 올린다
private val JarTopGap = JarHeight * (JarSceneLayout.FLOOR_FRACTION - JarSceneLayout.JAR_HEIGHT_FRACTION)
private val SlotHeight = JarHeight * JarSceneLayout.JAR_HEIGHT_FRACTION + 4.dp
private val SlotLine = Color(0xFFDCBFA3)
private const val EMPTY_SLOTS = 3
private const val DASH = 8f
private const val GAP = 6f
private const val SLOT_CORNER = 18f

/** 봉인한 병들을 가로로 놓는다. 메인 책장·안내 화면과 같은 사진 병이고, 병마다 물리를 돌리지 않도록 미리 쌓아 둔 더미를 함께 쓴다. */
@Composable
private fun ShelvedJars(jars: Int, capacity: Int, beadStyle: BeadStyle, onOpenJar: (Int) -> Unit) {
    val pile by produceState<SettledPile?>(initialValue = null, capacity) {
        value = settledPile(capacity, capacity)
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(JarGap)) {
        items(jars) { index ->
            Box(
                modifier = Modifier
                    .width(JarWidth)
                    .height(SlotHeight)
                    .clickable(role = Role.Button) { onOpenJar(index) },
            ) {
                pile?.let {
                    JarStill(
                        beadCount = capacity,
                        beadStyle = beadStyle,
                        capacity = capacity,
                        sealed = true,
                        pile = it,
                        modifier = Modifier
                            .wrapContentSize(Alignment.TopCenter, unbounded = true)
                            .width(JarWidth)
                            .offset(y = -JarTopGap),
                    )
                }
            }
        }
    }
}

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
            ShelvedJars(jars = jars, capacity = capacity, beadStyle = beadStyle, onOpenJar = onOpenJar)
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
