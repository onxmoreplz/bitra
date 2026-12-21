package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 폰 폭 화면의 최대 폭(dp). 넓은 화면에서는 이 폭만큼만 쓰고 가운데에 둔다 (2026-12-14). */
const val MAX_CONTENT_WIDTH_DP = 480

/**
 * 태블릿·폴드 펼침·가로처럼 넓은 화면에서 화면 하나를 폰 폭([MAX_CONTENT_WIDTH_DP])으로 가운데에 둔다.
 * 양옆은 창 배경(흰색)이 보인다. 폰에서는 화면 폭이 더 좁아 아무 일도 하지 않는다.
 */
@Composable
fun LargeScreenFrame(modifier: Modifier = Modifier, content: @Composable (Modifier) -> Unit) {
    Box(modifier = modifier.fillMaxWidth().fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
        content(Modifier.widthIn(max = MAX_CONTENT_WIDTH_DP.dp).fillMaxHeight())
    }
}
