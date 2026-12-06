package com.habittracker.bitra.core.designsystem.component

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.habittracker.bitra.core.designsystem.R

/** Android 13 이상에서 알림 권한을 아직 받지 않았다. */
fun Context.needsNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

/**
 * 알림을 처음 켤 때 한 번: 우리 안내 창 → Android 권한 창 (시안 18번 아래쪽).
 * [asking] 이 true 인 동안 안내 창을 띄우고, 끝나면 [onResult] 로 허락 여부를 알린다.
 * 거절하면 설정에서 켤 수 있다고 짧게 알려 준다 (한 번 더 거절하면 Android 가 창을 다시 띄우지 않는다).
 */
@Composable
fun NotificationPermissionGate(
    asking: Boolean,
    onResult: (granted: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            Toast.makeText(context, R.string.reminder_permission_denied, Toast.LENGTH_LONG).show()
        }
        currentOnResult(granted)
    }
    if (!asking) return
    AlertDialog(
        onDismissRequest = { currentOnResult(false) },
        modifier = modifier,
        title = { Text(stringResource(R.string.reminder_permission_title)) },
        text = { Text(stringResource(R.string.reminder_permission_body)) },
        confirmButton = {
            TextButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        currentOnResult(true)
                    }
                },
            ) { Text(stringResource(R.string.reminder_permission_continue)) }
        },
        dismissButton = {
            TextButton(onClick = { currentOnResult(false) }) {
                Text(stringResource(R.string.reminder_permission_not_now))
            }
        },
    )
}
