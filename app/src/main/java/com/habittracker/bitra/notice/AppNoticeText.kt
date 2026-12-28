package com.habittracker.bitra.notice

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.habittracker.bitra.R
import com.habittracker.bitra.core.data.notice.AppNotice

/** 알림에 적을 글. */
@Composable
internal fun AppNotice.text(): String = when (this) {
    is AppNotice.SignedIn ->
        name?.let { stringResource(R.string.notice_signed_in_name, it) } ?: stringResource(R.string.notice_signed_in)
    AppNotice.SignedOut -> stringResource(R.string.notice_signed_out)
    AppNotice.SignedOutKeeping -> stringResource(R.string.notice_signed_out_keeping)
    AppNotice.SessionEnded -> stringResource(R.string.notice_session_ended)
    is AppNotice.JarDeleted -> stringResource(R.string.notice_jar_deleted, title)
    AppNotice.JarSealed -> stringResource(R.string.notice_jar_sealed)
    is AppNotice.LeftJar -> stringResource(if (ownJar) R.string.notice_left_jar_own else R.string.notice_left_jar)
}
