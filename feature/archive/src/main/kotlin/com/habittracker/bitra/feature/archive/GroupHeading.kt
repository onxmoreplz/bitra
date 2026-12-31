package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.textDp

/** 묶음의 제목: 마루부리 이름과 그 아래 작은 수. 벽 왼쪽에 바로 적는다. */
@Composable
internal fun GroupHeading(title: String, detail: String?, start: Dp, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(start = start).semantics(mergeDescendants = true) { heading() },
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = DetailText, lineHeight = DetailLine),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

private val DetailText = 12.textDp
private val DetailLine = 17.textDp
