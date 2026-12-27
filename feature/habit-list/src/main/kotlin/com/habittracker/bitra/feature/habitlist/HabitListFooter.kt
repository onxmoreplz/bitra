package com.habittracker.bitra.feature.habitlist

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.ButtonCorner
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.WallShelfInset
import com.habittracker.bitra.core.designsystem.component.buttonWidth
import com.habittracker.bitra.core.designsystem.component.isWideShelf
import com.habittracker.bitra.core.designsystem.component.litBy

/**
 * 선반 아래 끝맺음: 바닥의 보관함과 올리브나무, 그 아래 "새 습관 추가하기" 버튼. 보관함은 비어 있어도 늘 있다 (2026-12-26 사용자 요청).
 * (2026-12-17: 오늘의 습관 알약과 "다음 구슬 채우기"는 버튼과 겹쳐 잘 안 보여 머리줄 아래 글줄로 옮겼다.)
 */
@Composable
internal fun HabitListFooter(
    state: HabitListState,
    light: RoomLight,
    onIntent: (HabitListIntent) -> Unit,
    oliveStage: Int,
    onOpenOlive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val jars = state.archiveJarStyles
    val wide = isWideShelf()
    val cabinetWidth = if (wide) WideCabinetWidth else CabinetWidth
    // 걸레받이가 보관함 다리 뒤를 지난다
    val cabinetFloorLine = archiveFloorLine(cabinetWidth)
    // 왼쪽에 선 올리브나무의 키만큼 벽이 필요하다. 모자라는 만큼 보관함과 마루를 함께 내린다
    val floorTop = maxOf(cabinetFloorLine, oliveWallNeeded(oliveStage))
    val wallExtra = floorTop - cabinetFloorLine
    FloorScene(floorTop = floorTop, light = light, modifier = modifier) {
        // 러그 자리는 늘 같다: 마루가 시작하는 줄 아래 [RUG_BELOW_FLOOR] 에 놓이고, 보관함·나무 크기에 따라 움직이지 않는다 (2026-12-22)
        Box(modifier = Modifier.fillMaxWidth().height(floorTop + RUG_BELOW_FLOOR)) {
            OliveWallShadow(
                stage = oliveStage,
                floorTop = floorTop,
                modifier = Modifier.padding(start = if (wide) WIDE_TREE_START else 0.dp),
            )
            ArchiveCabinet(
                light = light,
                sealedJars = state.sealedJarCount,
                diaries = state.shelvedDiaries,
                firstJar = jars.getOrNull(0),
                secondJar = jars.getOrNull(1),
                onOpen = { onIntent(HabitListIntent.OpenArchive) },
                // 왼쪽은 나무 자리라 장은 오른쪽에 선다
                modifier = Modifier
                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
                    .padding(top = wallExtra, end = if (wide) WIDE_CABINET_END else CABINET_END)
                    .align(Alignment.TopEnd),
                width = cabinetWidth,
            )
            // 올리브나무는 늘 장 왼쪽 앞 마루에 선다 (장보다 뒤에 그려 앞에 보인다)
            OliveFloor(
                stage = oliveStage,
                floorTop = floorTop,
                light = light,
                onOpen = onOpenOlive,
                modifier = Modifier.align(Alignment.TopStart).padding(start = if (wide) WIDE_TREE_START else 0.dp),
            )
        }
        FloorRug(wide = wide, modifier = Modifier.litBy(light))
        BitraButton(
            text = stringResource(R.string.habit_list_create),
            onClick = { onIntent(HabitListIntent.CreateHabit) },
            modifier = Modifier
                .padding(top = BUTTON_TOP)
                .padding(horizontal = WallShelfInset)
                .buttonWidth()
                .nightEdge(light),
        )
    }
}

/** 밤에는 짙은 버튼이 어두운 마루에 묻히지 않게 가는 밝은 테를 두른다 (2026-12-27). 버튼의 모양은 그대로다 (CMP-05). */
private fun Modifier.nightEdge(light: RoomLight): Modifier = drawWithContent {
    drawContent()
    if (light.darkness == 0f) return@drawWithContent
    val line = NightEdgeWidth.toPx()
    drawRoundRect(
        color = NightEdge.copy(alpha = NIGHT_EDGE_ALPHA * light.darkness),
        cornerRadius = CornerRadius(ButtonCorner.toPx()),
        style = Stroke(line),
    )
}

/**
 * 습관이 적어 목록이 화면보다 짧을 때, 푸터(마루)가 화면 맨 아래(내비게이션 바 뒤)까지 닿게 하는 푸터의 최소 높이.
 * 마루 아래가 흰 벽으로 비어 보이던 것을 막는다 (2026-12-21, 키가 큰 화면에서 확인).
 * 목록이 화면보다 길면 푸터 아래 끝이 이미 화면 끝이거나 그 밖이라 값이 푸터 높이 이하가 되어 아무 일도 하지 않는다.
 */
@Composable
internal fun rememberFooterMinHeight(listState: LazyListState): Dp {
    val density = LocalDensity.current
    val minHeightPx by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val footer = info.visibleItemsInfo.lastOrNull { it.key == "footer" }
            if (footer == null) 0 else (info.viewportEndOffset - footer.offset).coerceAtLeast(0)
        }
    }
    return with(density) { minHeightPx.toDp() }
}

private val RUG_BELOW_FLOOR = 40.dp
private val BUTTON_TOP = 20.dp
private val NightEdge = Color(0xFFF4ECDE)
private const val NIGHT_EDGE_ALPHA = 0.55f
private val NightEdgeWidth = 1.dp
private val CABINET_END = 4.dp

/** 펼친 화면에서 장과 나무를 선반 양 끝 안쪽으로 들이는 거리. */
private val WIDE_CABINET_END = 28.dp
private val WIDE_TREE_START = 34.dp
