package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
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

/** 선반이 비어 있을 때 보이는 병의 잔상 농도 (2026-12-10 시안). */
private const val GHOST_ALPHA = 0.45f
private const val HINT_ALPHA = 0.75f

/**
 * 다 채워 봉인한 병이 놓이는 선반 (2026-12-03 A안). 개수 제한 없이 가로로 넘긴다.
 * 비어 있으면 병의 잔상과 "100알을 모으면 이곳에 보관됩니다" 글줄을 보인다 (2026-12-10 시안).
 */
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
    // 병마다 물리를 돌리지 않도록 미리 쌓아 둔 더미를 함께 쓴다
    val pile by produceState<SettledPile?>(initialValue = null, capacity) {
        value = settledPile(capacity, capacity)
    }
    Column(modifier = modifier.fillMaxWidth().semantics { contentDescription = label }) {
        if (jars == 0) {
            EmptyShelfHint(capacity = capacity, beadStyle = beadStyle, pile = pile)
        } else {
            ShelvedJars(jars = jars, capacity = capacity, beadStyle = beadStyle, pile = pile, onOpenJar = onOpenJar)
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

/** 병 하나가 서는 칸. 병 그림 상자는 칸보다 크므로 칸 위에 걸쳐 두고, 병이 칸 맨 위에서 시작하게 올린다. */
@Composable
private fun SealedJarSlot(
    capacity: Int,
    beadStyle: BeadStyle,
    pile: SettledPile?,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.width(JarWidth).height(SlotHeight)) {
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

/** 봉인한 병들을 가로로 놓는다. 메인 책장·안내 화면과 같은 사진 병이다. */
@Composable
private fun ShelvedJars(
    jars: Int,
    capacity: Int,
    beadStyle: BeadStyle,
    pile: SettledPile?,
    onOpenJar: (Int) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(JarGap)) {
        items(jars) { index ->
            SealedJarSlot(
                capacity = capacity,
                beadStyle = beadStyle,
                pile = pile,
                modifier = Modifier.clickable(role = Role.Button) { onOpenJar(index) },
            )
        }
    }
}

/** 첫 병이 놓일 자리에 옅은 병의 잔상, 그 옆(선반 가운데)에 안내 글줄. */
@Composable
private fun EmptyShelfHint(capacity: Int, beadStyle: BeadStyle, pile: SettledPile?) {
    Box(modifier = Modifier.fillMaxWidth().height(SlotHeight)) {
        SealedJarSlot(
            capacity = capacity,
            beadStyle = beadStyle,
            pile = pile,
            modifier = Modifier.align(Alignment.CenterStart).graphicsLayer { alpha = GHOST_ALPHA },
        )
        Text(
            text = stringResource(R.string.habit_detail_shelf_empty_hint, capacity),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = HINT_ALPHA),
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
