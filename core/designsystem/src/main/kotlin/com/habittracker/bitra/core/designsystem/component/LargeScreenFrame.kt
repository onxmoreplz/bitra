package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 폰 폭 화면의 최대 폭(dp). 옆으로 눕힌 폰은 화면을 이 폭만큼만 쓰고 가운데에 둔다. 대화상자·시트도 이 폭까지만 넓어진다 (2026-12-14). */
const val MAX_CONTENT_WIDTH_DP = 480

/** 선반 화면(메인·보관함)이 옆으로 눕힌 폰에서 쓰는 최대 폭(dp). 병 5개가 한 줄에 들어간다 (2026-12-21). */
const val WIDE_SHELF_WIDTH_DP = 800

/** 이 폭(dp) 이상이면 선반 한 줄에 병을 5개 놓는다. 그보다 좁으면 3개다 (2026-12-21). */
const val WIDE_SHELF_BREAKPOINT_DP = 600

/** 이 폭(dp) 이상이면 그림과 목록을 위아래 대신 좌우로 나란히 놓는다 (2026-12-23, 달력·기록 화면). */
const val TWO_PANE_WIDTH_DP = 600

/** 짧은 쪽도 이만큼(dp) 되면 펼친 폴드·태블릿이다. 옆으로 눕힌 폰(짧은 쪽 약 400dp)은 여기 들지 않는다. */
private const val UNFOLDED_MIN_SIDE_DP = 520

private const val NARROW_SHELF_SLOTS = 3
private const val WIDE_SHELF_SLOTS = 5

/** 선반이 넓게 펼쳐지는 화면인지 (폴드 펼침·태블릿·옆으로 눕힌 폰). */
@Composable
fun isWideShelf(): Boolean = LocalConfiguration.current.screenWidthDp >= WIDE_SHELF_BREAKPOINT_DP

/** 선반 한 줄에 놓는 병 수: 일반 단말기는 3개, 넓은 단말기(폴드 펼침·태블릿)는 5개. */
@Composable
fun shelfSlotsPerRow(): Int = if (isWideShelf()) WIDE_SHELF_SLOTS else NARROW_SHELF_SLOTS

/** 펼친 폴드나 태블릿처럼 가로세로가 모두 넓은 창인지. 분할 화면이면 나눠 받은 창 크기로 따진다. */
@Composable
fun isUnfolded(): Boolean {
    val window = LocalConfiguration.current
    return minOf(window.screenWidthDp, window.screenHeightDp) >= UNFOLDED_MIN_SIDE_DP
}

/**
 * 화면 하나의 틀. 펼친 폴드·태블릿에서는 모든 화면이 창을 끝까지 채운다 (2026-12-23 사용자 요청).
 * 옆으로 눕힌 폰에서는 [maxWidth] 로 가운데에 두고 양옆에 창 배경(흰색)이 보인다. 세워 든 폰은 더 좁아 아무 일도 하지 않는다.
 */
@Composable
fun LargeScreenFrame(
    modifier: Modifier = Modifier,
    maxWidth: Dp = MAX_CONTENT_WIDTH_DP.dp,
    content: @Composable (Modifier) -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth().fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
        content(Modifier.widthIn(max = if (isUnfolded()) Dp.Unspecified else maxWidth).fillMaxHeight())
    }
}
