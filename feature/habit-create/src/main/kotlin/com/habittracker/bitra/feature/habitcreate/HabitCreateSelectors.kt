package com.habittracker.bitra.feature.habitcreate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.bitraCard
import com.habittracker.bitra.core.model.JarSize

/** 항목 위의 작은 회색 이름 ("병 크기", "하루 최대 구슬", "습관"). */
@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
internal fun JarSizeSelector(
    selected: JarSize,
    onSelect: (JarSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(bottom = 28.dp)) {
        SectionLabel(stringResource(R.string.habit_create_jar_size))
        // 세 줄을 한 상자에 묶고 줄 사이에 가는 선을 둔다 (2026-12-10 시안)
        Column(modifier = Modifier.padding(top = 12.dp).bitraCard().selectableGroup()) {
            JarSize.entries.forEachIndexed { index, size ->
                if (index > 0) Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(RowLine))
                JarSizeRow(
                    label = stringResource(
                        when (size) {
                            JarSize.TINY -> R.string.habit_create_jar_tiny
                            JarSize.SMALL -> R.string.habit_create_jar_small
                            JarSize.LARGE -> R.string.habit_create_jar_large
                        },
                        size.beads,
                    ),
                    selected = selected == size,
                    onClick = { onSelect(size) },
                )
            }
        }
    }
}

/** 병 크기 한 줄 (2026-12-16 시안): 고른 줄은 호두색 점·고리와 굵은 글자. */
@Composable
private fun JarSizeRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(RADIO_SIZE)
                .border(1.5.dp, if (selected) BitraWalnut else RadioIdle, CircleShape),
        ) {
            if (selected) Box(modifier = Modifier.size(RADIO_DOT).background(BitraWalnut, CircleShape))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}

@Composable
internal fun DailyLimitSelector(
    selected: Int?,
    perPerson: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(bottom = 28.dp)) {
        // 함께 채우는 병은 한도를 사람마다 따로 센다
        SectionLabel(
            stringResource(
                if (perPerson) R.string.habit_create_daily_limit_per_person else R.string.habit_create_daily_limit,
            ),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .padding(top = 12.dp)
                .selectableGroup(),
        ) {
            HabitCreateState.DAILY_LIMIT_OPTIONS.forEach { limit ->
                LimitCircle(value = limit, selected = selected == limit, onClick = { onSelect(limit) })
            }
        }
    }
}

/** 하루 최대 구슬 동그라미 (2026-12-16 시안): 고른 것은 원목색 바탕·흰 글자·그림자, 나머지는 흰 바탕·옅은 테. */
@Composable
private fun LimitCircle(
    value: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val base = modifier.size(LIMIT_SIZE)
    val look = if (selected) {
        Modifier.shadow(4.dp, CircleShape, ambientColor = LimitShadow, spotColor = LimitShadow)
            .background(LimitPicked, CircleShape)
    } else {
        Modifier.background(Color.White, CircleShape).border(1.dp, LimitEdge, CircleShape)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = base
            .then(look)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
        )
    }
}

private val RADIO_SIZE = 20.dp
private val RADIO_DOT = 10.dp
private val LIMIT_SIZE = 44.dp
private val RowLine = Color(0xFFF0EEEB)
private val RadioIdle = Color(0xFF8B8A86)
private val LimitPicked = Color(0xFFC2A383)
private val LimitEdge = Color(0xFFE5E2DE)
private val LimitShadow = Color(0x668F6147)
