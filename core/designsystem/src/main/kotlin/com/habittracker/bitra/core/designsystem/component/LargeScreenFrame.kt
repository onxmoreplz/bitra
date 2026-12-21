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

/** 폰 폭 화면의 최대 폭(dp). 넓은 화면에서는 이 폭만큼만 쓰고 가운데에 둔다 (2026-12-14). */
const val MAX_CONTENT_WIDTH_DP = 480

/** 선반 화면(메인·보관함)이 넓은 화면에서 쓰는 최대 폭(dp). 병 5개가 한 줄에 들어간다 (2026-12-21). */
const val WIDE_SHELF_WIDTH_DP = 800

/** 이 폭(dp) 이상이면 선반 한 줄에 병을 5개 놓는다. 그보다 좁으면 3개다 (2026-12-21). */
const val WIDE_SHELF_BREAKPOINT_DP = 600

private const val NARROW_SHELF_SLOTS = 3
private const val WIDE_SHELF_SLOTS = 5

/** 선반 한 줄에 놓는 병 수: 일반 단말기는 3개, 넓은 단말기(폴드 펼침·태블릿)는 5개. */
@Composable
fun shelfSlotsPerRow(): Int =
    if (LocalConfiguration.current.screenWidthDp >= WIDE_SHELF_BREAKPOINT_DP) WIDE_SHELF_SLOTS else NARROW_SHELF_SLOTS

/**
 * 태블릿·폴드 펼침·가로처럼 넓은 화면에서 화면 하나를 [maxWidth](기본은 폰 폭 [MAX_CONTENT_WIDTH_DP])로 가운데에 둔다.
 * 양옆은 창 배경(흰색)이 보인다. 폰에서는 화면 폭이 더 좁아 아무 일도 하지 않는다.
 */
@Composable
fun LargeScreenFrame(
    modifier: Modifier = Modifier,
    maxWidth: Dp = MAX_CONTENT_WIDTH_DP.dp,
    content: @Composable (Modifier) -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth().fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
        content(Modifier.widthIn(max = maxWidth).fillMaxHeight())
    }
}
