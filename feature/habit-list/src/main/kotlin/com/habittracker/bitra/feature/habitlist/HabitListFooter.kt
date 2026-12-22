package com.habittracker.bitra.feature.habitlist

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut

/**
 * 선반 아래 끝맺음: 완성한 병이 있으면 바닥의 보관함, 그 아래 "새 습관 추가하기" 버튼.
 * (2026-12-17: 오늘의 습관 알약과 "다음 구슬 채우기"는 버튼과 겹쳐 잘 안 보여 머리줄 아래 글줄로 옮겼다.)
 */
@Composable
internal fun HabitListFooter(
    state: HabitListState,
    onIntent: (HabitListIntent) -> Unit,
    oliveStage: Int?,
    onOpenOlive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val jars = state.archiveJarStyles
    val hasCabinet = state.sealedJarCount > 0 && jars.isNotEmpty()
    // 보관함이 있으면 걸레받이가 보관함 다리 뒤를 지나고, 없으면 마지막 선반 아래 벽을 조금 두고 시작한다
    val cabinetWidth = if (oliveStage == null) CabinetWidth else CabinetBesideTreeWidth
    val cabinetFloorLine = if (hasCabinet) archiveFloorLine(cabinetWidth) else BARE_FLOOR_TOP
    // 큰 올리브나무가 옆에 서면 나무 키만큼 벽이 필요하다. 모자라는 만큼 보관함과 마루를 함께 내린다
    val floorTop = if (oliveStage == null) cabinetFloorLine else maxOf(cabinetFloorLine, oliveWallNeeded(oliveStage))
    val wallExtra = floorTop - cabinetFloorLine
    FloorScene(floorTop = floorTop, modifier = modifier) {
        // 러그 자리는 늘 같다: 마루가 시작하는 줄 아래 [RUG_BELOW_FLOOR] 에 놓이고, 보관함·나무 유무와 장 너비에 따라 움직이지 않는다 (2026-12-22)
        Box(modifier = Modifier.fillMaxWidth().height(floorTop + RUG_BELOW_FLOOR)) {
            if (oliveStage != null) OliveWallShadow(stage = oliveStage, floorTop = floorTop)
            if (hasCabinet) {
                ArchiveCabinet(
                    sealedJars = state.sealedJarCount,
                    firstJar = jars[0],
                    secondJar = jars.getOrNull(1),
                    onOpen = { onIntent(HabitListIntent.OpenArchive) },
                    width = cabinetWidth,
                    // 나무가 왼쪽에 서면 장은 오른쪽으로 비켜선다
                    modifier = Modifier
                        .wrapContentHeight(align = Alignment.Top, unbounded = true)
                        .padding(top = wallExtra, end = if (oliveStage == null) 0.dp else CABINET_END)
                        .align(if (oliveStage == null) Alignment.TopCenter else Alignment.TopEnd),
                )
            }
            // 선반에 못 올라갈 만큼 자란 올리브나무는 장 왼쪽 앞 마루에 선다 (장보다 뒤에 그려 앞에 보인다)
            if (oliveStage != null) {
                OliveFloor(
                    stage = oliveStage,
                    floorTop = floorTop,
                    onOpen = onOpenOlive,
                    modifier = Modifier.align(Alignment.TopStart),
                )
            }
        }
        FloorRug()
        BitraButton(
            text = stringResource(R.string.habit_list_create),
            onClick = { onIntent(HabitListIntent.CreateHabit) },
            containerColor = BitraWalnut,
            contentColor = Color.White,
            modifier = Modifier.padding(top = BUTTON_TOP).width(ADD_BUTTON_WIDTH),
        )
    }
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

private val ADD_BUTTON_WIDTH = 280.dp
private val BARE_FLOOR_TOP = 56.dp
private val RUG_BELOW_FLOOR = 40.dp
private val BUTTON_TOP = 20.dp
private val CABINET_END = 4.dp
