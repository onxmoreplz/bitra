package com.habittracker.bitra.feature.joinjar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.buttonWidth
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.InvitePreview

/** 참여 화면 (시안 27). 내 구슬 색은 고르지 않고 알려준다 (초대한 사람과 다른 색). */
@Composable
internal fun InvitePreviewView(
    preview: InvitePreview,
    joining: Boolean,
    onIntent: (JoinJarIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        // 큰 글씨나 작은 화면에서는 위쪽 내용이 스크롤되고, 참여 버튼은 늘 아래에 보인다
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                text = stringResource(R.string.join_jar_invited_by, preview.inviterName.ifBlank { "?" }),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Title(preview.jarTitle)
            // 병 그림은 상세 화면과 같은 2D 유리병이다. 초대한 사람의 구슬 색만 담겨 있다
            val shown = preview.beadCount.coerceIn(0, JAR_CAPACITY)
            JarStill(
                beadCount = shown,
                beadStyle = if (preview.inviterColor == BeadColor.WOOD) BeadStyle.WOOD else BeadStyle.WHITE,
                capacity = JAR_CAPACITY,
                loading = {
                    BitraLoadingIndicator(contentDescription = stringResource(R.string.join_jar_loading))
                },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(150.dp),
            )
            Text(
                text = pluralStringResource(R.plurals.join_jar_beads_so_far, preview.beadCount, preview.beadCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            )
            ColorCard(preview = preview, modifier = Modifier.padding(top = 24.dp))
        }
        Text(
            text = stringResource(R.string.join_jar_privacy, preview.inviterName.ifBlank { "?" }),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
        )
        BitraButton(
            text = stringResource(if (joining) R.string.join_jar_joining else R.string.join_jar_join),
            onClick = { onIntent(JoinJarIntent.Join) },
            loading = joining,
            modifier = Modifier.fillMaxWidth(),
        )
        BitraTextButton(
            text = stringResource(R.string.join_jar_not_now),
            onClick = { onIntent(JoinJarIntent.NotNow) },
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp).buttonWidth(),
        )
    }
}

@Composable
private fun ColorCard(preview: InvitePreview, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(CardTint.now, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        BeadDot(color = preview.joinerColor, size = 28.dp)
        Column {
            Text(
                text = stringResource(
                    if (preview.joinerColor == BeadColor.WOOD) {
                        R.string.join_jar_your_wood
                    } else {
                        R.string.join_jar_your_white
                    },
                ),
                style = MaterialTheme.typography.titleSmall,
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                BeadDot(color = preview.inviterColor, size = 9.dp)
                Text(
                    text = stringResource(
                        if (preview.inviterColor == BeadColor.WOOD) {
                            R.string.join_jar_theirs_wood
                        } else {
                            R.string.join_jar_theirs_white
                        },
                        preview.inviterName.ifBlank { "?" },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}
