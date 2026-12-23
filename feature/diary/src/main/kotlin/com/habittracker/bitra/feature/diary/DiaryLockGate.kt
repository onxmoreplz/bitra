package com.habittracker.bitra.feature.diary

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP
import com.habittracker.bitra.core.designsystem.component.rememberDeviceUnlock

/**
 * 다이어리의 모든 화면을 감싸는 문. 잠금을 켰으면 풀기 전에는 [content] 를 그리지 않고, 앱을 벗어나면 다시 잠근다.
 * 잠금이 켜져 있는 동안에는 최근 앱 화면에도 글이 비치지 않는다.
 */
@Composable
internal fun DiaryLockGate(
    onBack: () -> Unit,
    viewModel: DiaryLockViewModel = hiltViewModel(),
    content: @Composable () -> Unit,
) {
    // 화면이 멈춘 동안에도 값을 받아야, 앱으로 돌아온 첫 순간에 글이 비치지 않는다 (collectAsStateWithLifecycle 은 멈춘다)
    val state by viewModel.state.collectAsState()
    if (state.isEnabled) GuardWindow(onHide = { viewModel.onIntent(DiaryLockIntent.HideApp) })
    when {
        !state.isReady -> Surface(color = Color.White, modifier = Modifier.fillMaxSize()) {}
        state.isLocked -> AskToUnlock(onUnlock = { viewModel.onIntent(DiaryLockIntent.Unlock) }, onBack = onBack)
        else -> content()
    }
}

/** 처음 보이면 바로 확인 창을 띄운다. 그만뒀으면 버튼으로 다시 띄운다. */
@Composable
private fun AskToUnlock(onUnlock: () -> Unit, onBack: () -> Unit) {
    var asked by rememberSaveable { mutableStateOf(false) }
    val ask by rememberUpdatedState(
        rememberDeviceUnlock(
            title = stringResource(R.string.diary_locked_title),
            onUnlock = onUnlock,
            // 휴대폰의 화면 잠금을 없앤 사람이 자기 글을 못 보게 되지는 않게 한다
            onUnavailable = onUnlock,
        ),
    )
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        // 다이어리를 나가며 잠길 때는 사라지는 화면이라 묻지 않는다
        lifecycle.withResumed {
            if (!asked) {
                asked = true
                ask()
            }
        }
    }
    DiaryLockedScreen(onUnlock = { ask() }, onBack = onBack)
}

@Composable
internal fun DiaryLockedScreen(onUnlock: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    DiaryTypography {
        Surface(color = Color.White, contentColor = PressInk, modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.safeDrawingPadding()) {
                BitraIconButton(
                    icon = BitraIcon.Back,
                    contentDescription = stringResource(R.string.diary_back),
                    onClick = onBack,
                    modifier = Modifier.padding(4.dp),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                ) {
                    Text(
                        text = stringResource(R.string.diary_locked_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    BitraButton(
                        text = stringResource(R.string.diary_unlock),
                        onClick = onUnlock,
                        containerColor = BitraWalnut,
                        contentColor = Color.White,
                        modifier = Modifier
                            .padding(top = 24.dp)
                            .widthIn(max = MAX_CONTENT_WIDTH_DP.dp)
                            .fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** 앱이 가려지면 [onHide] 를 부르고, 보이는 동안 최근 앱 화면에 내용이 남지 않게 한다. */
@Composable
private fun GuardWindow(onHide: () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() } ?: return
    val currentOnHide by rememberUpdatedState(onHide)
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            // 화면을 돌리는 것은 벗어난 것이 아니다
            if (event == Lifecycle.Event.ON_STOP && !activity.isChangingConfigurations) currentOnHide()
        }
        val lifecycle = (activity as? LifecycleOwner)?.lifecycle
        lifecycle?.addObserver(observer)
        GuardedScreens.count += 1
        activity.hideInRecents(true)
        onDispose {
            lifecycle?.removeObserver(observer)
            GuardedScreens.count -= 1
            activity.hideInRecents(GuardedScreens.count > 0)
        }
    }
}

/** 화면을 넘기는 동안에는 새 화면이 먼저 생기고 옛 화면이 나중에 사라진다. 다 사라졌을 때만 가리기를 푼다. */
private object GuardedScreens {
    var count = 0
}

/** Android 13 부터는 최근 앱 화면만 가린다. 그 전에는 화면 캡처까지 함께 막는 방법뿐이다. */
private fun Activity.hideInRecents(hide: Boolean) {
    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> setRecentsScreenshotEnabled(!hide)
        hide -> window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else -> window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}

private fun Context.findActivity(): Activity? =
    generateSequence(this) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()
