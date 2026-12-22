package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.model.ReminderSettings
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * 새 병 화면의 알림 설정 (2026-12-16 시안): 켜면 가는 선 아래 "알림 시간" 과 돌려서 고르는 시각 휠이 펼쳐진다.
 * 시각 창을 따로 띄우지 않는다. 새 병 화면과 병 수정 화면이 같이 쓴다.
 * 요일 고르기는 시안에 없지만 기능이라 휠 아래에 남겼다.
 */
@Composable
fun ReminderWheelEditor(
    settings: ReminderSettings,
    onEnabledChange: (Boolean) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
    onDayToggle: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(value = settings.enabled, role = Role.Switch, onValueChange = onEnabledChange),
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.reminder_title),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                )
                Text(
                    text = stringResource(R.string.reminder_detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            BitraSwitch(checked = settings.enabled, onCheckedChange = null, checkedColor = BitraWalnut)
        }
        AnimatedVisibility(
            visible = settings.enabled,
            enter = fadeIn(tween(BitraMotion.STATE_MILLIS)) + expandVertically(tween(BitraMotion.STATE_MILLIS)),
            exit = fadeOut(tween(BitraMotion.STATE_MILLIS)) + shrinkVertically(tween(BitraMotion.STATE_MILLIS)),
        ) {
            WheelSchedule(settings = settings, onTimeChange = onTimeChange, onDayToggle = onDayToggle)
        }
    }
}

@Composable
private fun WheelSchedule(
    settings: ReminderSettings,
    onTimeChange: (LocalTime) -> Unit,
    onDayToggle: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Box(modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(1.dp).background(WheelDivider))
        Text(
            text = stringResource(R.string.reminder_time_heading),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(top = 18.dp),
        )
        TimeWheel(time = settings.time, onTimeChange = onTimeChange, modifier = Modifier.padding(top = 14.dp))
        Text(
            text = stringResource(R.string.reminder_days),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            weekInLocaleOrder().forEach { day ->
                DayCircle(
                    day = day,
                    selected = day in settings.days,
                    onToggle = { onDayToggle(day) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** 요일 하나. 칸이 좁아지면 함께 작아지며 늘 동그랗다. 누르는 높이는 48dp, 여러 개를 고를 수 있어 체크 상자로 읽힌다. */
@Composable
private fun DayCircle(
    day: DayOfWeek,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.getDefault()
    val fullName = day.getDisplayName(TextStyle.FULL, locale)
    val look = if (selected) {
        Modifier.background(WoodFill, CircleShape)
    } else {
        Modifier.border(1.dp, WoodLine, CircleShape)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(DAY_TOUCH)
            .toggleable(
                value = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            )
            // 한 글자 대신 요일 이름을 읽는다
            .clearAndSetSemantics { contentDescription = fullName },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.widthIn(max = DAY_SIZE).fillMaxWidth().aspectRatio(1f).then(look),
        ) {
            Text(
                text = day.getDisplayName(TextStyle.NARROW, locale),
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) OnWood else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
            )
        }
    }
}

/** 지역의 한 주 시작 요일부터 (한국·미국 일요일, 유럽 월요일). */
internal fun weekInLocaleOrder(): List<DayOfWeek> {
    val first = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    return (0L until DAYS_IN_WEEK).map { first.plus(it) }
}

private const val DAYS_IN_WEEK = 7L
private val DAY_SIZE = 40.dp
private val DAY_TOUCH = 48.dp
private val WheelDivider = Color(0xFFF0EEEB)
