package com.habittracker.bitra.feature.settings

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.NotificationPermissionGate
import com.habittracker.bitra.core.designsystem.component.TimeWheel
import com.habittracker.bitra.core.designsystem.component.needsNotificationPermission
import com.habittracker.bitra.core.designsystem.component.rememberDeviceUnlock
import com.habittracker.bitra.core.designsystem.motion.BitraMotion

/** 다이어리 구역: 저녁 일기 알림(켜면 시각 휠이 펼쳐진다)과 잠금. */
@Composable
internal fun DiaryPreferences(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SwitchRow(
            title = R.string.settings_diary_reminder,
            detail = R.string.settings_diary_reminder_detail,
            checked = state.diaryReminder.enabled,
            onCheckedChange = { onIntent(SettingsIntent.TurnDiaryReminder(it)) },
        )
        AnimatedVisibility(
            visible = state.diaryReminder.enabled,
            enter = fadeIn(tween(BitraMotion.STATE_MILLIS)) + expandVertically(tween(BitraMotion.STATE_MILLIS)),
            exit = fadeOut(tween(BitraMotion.STATE_MILLIS)) + shrinkVertically(tween(BitraMotion.STATE_MILLIS)),
        ) {
            TimeWheel(
                time = state.diaryReminder.time,
                onTimeChange = { onIntent(SettingsIntent.ChangeDiaryReminderTime(it)) },
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
        }
        Divider()
        SwitchRow(
            title = R.string.settings_diary_lock,
            detail = R.string.settings_diary_lock_detail,
            checked = state.diaryLockEnabled,
            onCheckedChange = { onIntent(SettingsIntent.ToggleDiaryLock) },
        )
    }
}

/** 일기 알림을 켤 때 알림 권한이 없으면 안내와 권한 창을 거친 뒤에만 켠다. 나머지 행동은 그대로 넘긴다. */
@Composable
internal fun AskingNotifications(
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (onIntent: (SettingsIntent) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    var asking by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        content { intent ->
            val turnsOn = intent is SettingsIntent.TurnDiaryReminder && intent.on
            if (turnsOn && context.needsNotificationPermission()) asking = true else onIntent(intent)
        }
        NotificationPermissionGate(
            asking = asking,
            onResult = { granted ->
                asking = false
                if (granted) onIntent(SettingsIntent.TurnDiaryReminder(true))
            },
        )
    }
}

/**
 * 다이어리 잠금을 바꾸기 전에 휴대폰 주인인지 확인하는 함수. 확인하면 지금([enabled])의 반대로 바꾼다.
 * 휴대폰에 화면 잠금이 없으면 켤 수 없다고 알리고, 이미 켜 둔 잠금은 확인할 방법이 없으므로 그냥 끈다.
 */
@Composable
internal fun rememberOwnerCheck(enabled: Boolean, onIntent: (SettingsIntent) -> Unit): () -> Unit {
    val context = LocalContext.current
    return rememberDeviceUnlock(
        title = stringResource(R.string.settings_diary_lock),
        onUnlock = { onIntent(SettingsIntent.TurnDiaryLock(!enabled)) },
        onUnavailable = {
            if (enabled) {
                onIntent(SettingsIntent.TurnDiaryLock(false))
            } else {
                Toast.makeText(context, R.string.settings_diary_lock_unavailable, Toast.LENGTH_LONG).show()
            }
        },
    )
}
