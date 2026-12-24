package com.habittracker.bitra.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback

/**
 * 바텀 시트의 한 줄: 작은 실물 그림과 마루부리 글자 (상세·달력의 ⋯ 메뉴가 같이 쓴다, 2026-12-23).
 * 여럿 중 하나를 고르는 줄이면 [chosen] 을 넘긴다. 고른 줄 끝에는 달력의 일정 표시와 같은 붉은 흙 구슬이 놓인다.
 */
@Composable
fun BitraSheetRow(
    @DrawableRes picture: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ink: Color = MaterialTheme.colorScheme.onBackground,
    chosen: Boolean? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState())
    val role = if (chosen == null) Role.Button else Role.RadioButton
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .pressFeedback(feedback)
            .clickable(interactionSource = interaction, indication = null, role = role, onClick = onClick)
            .then(if (chosen == null) Modifier else Modifier.semantics { selected = chosen }),
    ) {
        Image(painter = painterResource(picture), contentDescription = null, modifier = Modifier.size(52.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = ink,
            modifier = Modifier.weight(1f),
        )
        if (chosen == true) {
            Image(
                painter = painterResource(R.drawable.day_bud),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
