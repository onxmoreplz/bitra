package com.habittracker.bitra.core.designsystem.component

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/**
 * 휴대폰 주인인지 시스템 잠금 화면(지문·얼굴·PIN·패턴)으로 확인하는 함수를 돌려준다. 앱은 비밀번호를 만들거나 보관하지 않는다.
 * 확인하면 [onUnlock], 휴대폰에 화면 잠금이 없어 물어볼 수 없으면 [onUnavailable]. 사용자가 그만두면 아무것도 부르지 않는다.
 */
@Composable
fun rememberDeviceUnlock(title: String, onUnlock: () -> Unit, onUnavailable: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val currentOnUnlock by rememberUpdatedState(onUnlock)
    val currentOnUnavailable by rememberUpdatedState(onUnavailable)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) currentOnUnlock()
    }
    return remember(context, title, launcher) {
        {
            val question = context.unlockQuestion(title)
            if (question == null) currentOnUnavailable() else launcher.launch(question)
        }
    }
}

/** 화면 잠금이 없으면 null. */
private fun Context.unlockQuestion(title: String): Intent? {
    val keyguard = getSystemService(KeyguardManager::class.java)
    // reason: 대신 쓰라는 BiometricPrompt 는 PIN 만 쓰는 사람을 버전마다 다르게 다룬다. 이 창은 Android 8 부터 한 가지로 동작한다
    @Suppress("DEPRECATION")
    return keyguard.createConfirmDeviceCredentialIntent(title, null)
}
