package com.habittracker.bitra.feature.habitcreate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraSwitch
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import androidx.compose.ui.text.font.FontWeight
import com.habittracker.bitra.core.designsystem.component.bitraCard

/**
 * "Fill together" 켜기 (시안 25). 카드 전체를 눌러 켜고 끈다.
 * 로그인하지 않았으면 켜지지 않고 로그인 시트가 열린다 (ViewModel).
 */
@Composable
internal fun FillTogetherCard(
    on: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 28.dp)
            .bitraCard()
            .toggleable(value = on, role = Role.Switch, onValueChange = onToggle)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.habit_create_fill_together),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = stringResource(R.string.habit_create_fill_together_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        BitraSwitch(checked = on, onCheckedChange = null, checkedColor = BitraWalnut)
    }
}
