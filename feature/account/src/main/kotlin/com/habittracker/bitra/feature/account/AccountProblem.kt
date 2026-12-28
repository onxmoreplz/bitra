package com.habittracker.bitra.feature.account

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.habittracker.bitra.core.designsystem.component.Text

/** 버튼 곁에서 왜 안 되는지 알린다. 나타나면 바로 읽어 준다 (화면만 보지 않는 사람도 알 수 있게). */
@Composable
internal fun AccountProblem(@StringRes text: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** 계정 삭제 버튼 위에 보일 까닭. 없으면 null. */
@StringRes
internal fun DeleteAccountState.problem(): Int? = when {
    offline -> R.string.account_delete_offline
    error == DeleteAccountError.WRONG_ACCOUNT -> R.string.account_delete_error_wrong_account
    error == DeleteAccountError.FAILED -> R.string.account_delete_error_failed
    else -> null
}
