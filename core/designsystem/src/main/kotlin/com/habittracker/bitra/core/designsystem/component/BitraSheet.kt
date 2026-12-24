package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 앱의 모든 바텀 시트가 쓰는 틀 (2026-12-22): 흰 바탕, 크게 둥근 위 모서리, 가는 나무색 손잡이, 갈색이 도는 뒤 가림막.
 * 넓은 화면에서는 폰 폭까지만 쓴다. 안쪽 좌우 여백은 [content] 가 정한다 (보통 24dp).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BitraSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        sheetMaxWidth = MAX_CONTENT_WIDTH_DP.dp,
        shape = SheetShape,
        containerColor = Color.White,
        scrimColor = SheetScrim,
        dragHandle = { BitraSheetHandle() },
        content = content,
    )
}

/** 시트 위쪽의 가는 손잡이. */
@Composable
fun BitraSheetHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = 12.dp, bottom = 20.dp)
            .size(width = 36.dp, height = 4.dp)
            .background(HandleColor, CircleShape),
    )
}

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** 시트 뒤 가림막. */
internal val SheetScrim = Color(0x662D2926)
private val HandleColor = Color(0xFFE0DAD2)
