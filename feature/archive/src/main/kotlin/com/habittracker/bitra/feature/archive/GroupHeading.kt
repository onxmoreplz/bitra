package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.textDp

/** 묶음의 제목: 마루부리 이름과 그 옆의 작은 수 라벨 (2027-01-01 사용자 요청, 아래 줄에 적던 것을 옮김). 자리가 모자라면 라벨이 아래로 내려간다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GroupHeading(title: String, detail: String?, start: Dp, modifier: Modifier = Modifier) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(LabelGap),
        modifier = modifier.padding(start = start).semantics(mergeDescendants = true) { heading() },
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = LabelText, lineHeight = LabelLine),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .background(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = LABEL_TINT),
                        shape = RoundedCornerShape(LabelCorner),
                    )
                    .padding(horizontal = LabelSide, vertical = 2.dp),
            )
        }
    }
}

private val LabelText = 10.textDp
private val LabelLine = 13.textDp
private val LabelGap = 7.dp
private val LabelSide = 6.dp
private val LabelCorner = 5.dp
private const val LABEL_TINT = 0.13f
