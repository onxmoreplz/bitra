package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.BeadColor

/**
 * 글줄 옆의 작은 구슬 (병 안에서 쓰는 구슬과 같은 사진). 함께 채우는 병에서 이름 옆에 붙여, 색만이 아니라
 * 이름으로도 누구 구슬인지 알게 한다. 상세 화면(몫·기록 보기·담기 안내)과 참여 화면이 같이 쓴다.
 */
@Composable
fun BeadDot(color: BeadColor, modifier: Modifier = Modifier, size: Dp = 10.dp) {
    val image = if (color == BeadColor.WOOD) R.drawable.bead_dot_wood else R.drawable.bead_dot_white
    Image(painter = painterResource(image), contentDescription = null, modifier = modifier.size(size))
}
