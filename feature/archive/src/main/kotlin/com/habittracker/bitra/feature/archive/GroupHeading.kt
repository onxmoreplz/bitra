package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.textDp

/** 벽감 위에 적는 한 줄: 왼쪽에 이름, 오른쪽 끝에 작은 수. 비어 있으면 수를 적지 않는다. */
@Composable
internal fun GroupHeading(title: String, detail: String?, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = HEADING_GAP)
            .semantics(mergeDescendants = true) { heading() },
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = TitleText, lineHeight = TitleLine),
            modifier = Modifier.alignByBaseline(),
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = DetailText, lineHeight = DetailLine),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

private val HEADING_GAP = 12.dp
private val TitleText = 17.textDp
private val TitleLine = 24.textDp
private val DetailText = 12.5.textDp
private val DetailLine = 18.textDp
