package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.SettledPile
import com.habittracker.bitra.core.jarscene.cachedSettledPile
import com.habittracker.bitra.core.jarscene.settledPile
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarSize
import com.habittracker.bitra.core.designsystem.component.BitraButtonInk
import com.habittracker.bitra.core.designsystem.component.toastSurface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp

/** 병 그림 상자(가로 220 : 세로 300)의 비율. */
private const val STILL_ASPECT = 300f / 220f

/** 병 상자 폭 ÷ 눈에 보이는 병 높이. */
private const val WIDTH_PER_HEIGHT = 1f / (STILL_ASPECT * JarSceneLayout.VISIBLE_JAR_FRACTION)

/** 병 바닥선이 [SealedJarSlot] 아래 끝에서 떨어진 높이. */
private val JarFoot = 4.dp

/** 병 하나가 차지하는 폭 (콘솔 그림 dp). */
private const val SLOT_WIDTH = 72f

/** 첫 병을 칸의 왼쪽 벽에서 띄우는 거리. */
private const val FIRST_SLOT = 12f
private const val MINI_JAR_WIDTH = 36f
private const val MINI_JAR_HEIGHT = 68f
private const val MINI_JAR_START = 24f
private const val MINI_JAR_SINK = 3f

/**
 * 다 채워 봉인한 병이 놓이는 콘솔의 열린 칸 (2026-12-23, 벽 선반을 바꿈). 개수 제한 없이 가로로 넘긴다.
 * 비어 있으면 작은 코르크 병과 "100알을 모으면 이곳에 보관됩니다" 쪽지를 보인다.
 */
@Composable
internal fun ShelfRow(
    jars: Int,
    jarSize: JarSize,
    beadStyle: BeadStyle,
    metrics: ConsoleMetrics,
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
    val slot = metrics.at(SLOT_WIDTH)
    Box(
        modifier = modifier
            .padding(horizontal = metrics.at(ConsoleArt.CUBBY_SIDE))
            .fillMaxWidth()
            .height(metrics.at(ConsoleArt.CUBBY_FLOOR))
            .semantics { contentDescription = label }
            // 다음 병이 놓일 자리(지금 병들 바로 오른쪽 바닥)를 화면 좌표로 알린다. 봉인 연출의 도착점이다
            .onGloballyPositioned { floor ->
                with(density) {
                    val step = slot.toPx()
                    val left = metrics.at(FIRST_SLOT).toPx() + jars * step
                    val center = left.coerceAtMost(floor.size.width - step) + step / 2
                    onNextSlotPlace(floor.positionInRoot() + Offset(center, floor.size.height.toFloat()))
                }
            },
    ) {
        if (jars == 0) {
            EmptyShelfHint(
                capacity = jarSize.beads,
                metrics = metrics,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        } else {
            ShelvedJars(
                jars = jars,
                jarSize = jarSize,
                beadStyle = beadStyle,
                metrics = metrics,
                onOpenJar = onOpenJar,
                modifier = Modifier.align(Alignment.BottomStart).offset(y = JarFoot),
            )
        }
    }
}

/**
 * 봉인한 병 하나가 서는 칸. [jarHeight] 는 눈에 보이는 병 높이다.
 * 병 그림 상자는 칸보다 크므로 칸 위에 걸쳐 두고, 병이 칸 맨 위에서 시작하게 올린다.
 */
@Composable
internal fun SealedJarSlot(
    capacity: Int,
    beadStyle: BeadStyle,
    pile: SettledPile?,
    modifier: Modifier = Modifier,
    jarHeight: Dp = DefaultJarHeight,
) {
    val box = jarHeight * WIDTH_PER_HEIGHT
    val boxHeight = box * STILL_ASPECT
    val slotHeight = boxHeight * JarSceneLayout.JAR_HEIGHT_FRACTION + JarFoot
    Box(modifier = modifier.width(box).height(slotHeight)) {
        pile?.let {
            JarStill(
                beadCount = capacity,
                beadStyle = beadStyle,
                capacity = capacity,
                sealed = true,
                pile = it,
                modifier = Modifier
                    .wrapContentSize(Alignment.TopCenter, unbounded = true)
                    .width(box)
                    .offset(y = -boxHeight * (JarSceneLayout.FLOOR_FRACTION - JarSceneLayout.JAR_HEIGHT_FRACTION)),
            )
        }
    }
}

/** 봉인한 병들을 가로로 놓는다. 메인 책장·안내 화면과 같은 사진 병이다. */
@Composable
private fun ShelvedJars(
    jars: Int,
    jarSize: JarSize,
    beadStyle: BeadStyle,
    metrics: ConsoleMetrics,
    onOpenJar: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val capacity = jarSize.beads
    // 병마다 물리를 돌리지 않도록 미리 쌓아 둔 더미를 함께 쓴다
    val pile by produceState(initialValue = cachedSettledPile(capacity, capacity), capacity) {
        value = settledPile(capacity, capacity)
    }
    LazyRow(modifier = modifier, contentPadding = PaddingValues(start = metrics.at(FIRST_SLOT))) {
        items(jars) { index ->
            SealedJarSlot(
                capacity = capacity,
                beadStyle = beadStyle,
                pile = pile,
                jarHeight = metrics.shelvedJarHeight(jarSize),
                // 칸 폭은 병 그림 상자보다 좁다. 상자 양옆의 빈 곳끼리만 겹친다
                modifier = Modifier
                    .width(metrics.at(SLOT_WIDTH))
                    .clickable(role = Role.Button) { onOpenJar(index) },
            )
        }
    }
}

/** 빈 칸: 다 채운 병의 본보기(코르크 병)와 그 옆에 세워 둔 쪽지. */
@Composable
private fun EmptyShelfHint(capacity: Int, metrics: ConsoleMetrics, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.fillMaxWidth().padding(start = metrics.at(MINI_JAR_START), end = 16.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.shelf_mini_jar),
            contentDescription = null,
            // 그림에 담긴 병 밑 그림자가 바닥에 얹히도록 조금 내린다
            modifier = Modifier
                .offset(y = metrics.at(MINI_JAR_SINK))
                .size(metrics.at(MINI_JAR_WIDTH), metrics.at(MINI_JAR_HEIGHT)),
        )
        Text(
            text = stringResource(R.string.habit_detail_shelf_empty_hint, capacity),
            style = MaterialTheme.typography.bodySmall,
            color = BitraButtonInk,
            modifier = Modifier
                .padding(start = 20.dp, bottom = 14.dp)
                .toastSurface(RoundedCornerShape(4.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
        )
    }
}

/** 메모 시트 머리의 병 크기. */
private val DefaultJarHeight = 46.dp
