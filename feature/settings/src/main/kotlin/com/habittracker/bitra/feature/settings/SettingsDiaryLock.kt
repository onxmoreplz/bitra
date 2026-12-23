package com.habittracker.bitra.feature.settings

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.habittracker.bitra.core.designsystem.component.rememberDeviceUnlock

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
