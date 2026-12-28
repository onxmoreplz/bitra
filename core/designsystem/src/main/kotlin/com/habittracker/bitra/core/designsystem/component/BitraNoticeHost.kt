package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

/**
 * 어느 화면에 있든 위에서 내려왔다 사라지는 알림 자리 (2026-12-27). [notices] 를 온 차례대로 하나씩 보인다.
 * 시스템 토스트 대신 앱의 토스트 바탕([BitraNotice])을 쓴다.
 * 아래에 두면 메인의 "새 습관 만들기" 버튼 위에 겹쳐 버튼 글자처럼 보여서 머리줄 아래 빈 벽으로 옮겼다 (2026-12-28).
 */
@Composable
fun <T : Any> BitraNoticeHost(
    notices: Flow<T>,
    modifier: Modifier = Modifier,
    text: @Composable (T) -> String,
) {
    var notice by remember { mutableStateOf<T?>(null) }
    var visible by remember { mutableStateOf(false) }
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(notices, accessibility) {
        notices.collect {
            notice = it
            visible = true
            // 화면을 읽어 주는 기능이나 "조치 시간" 설정을 쓰면 그만큼 더 오래 둔다
            delay(accessibility?.calculateRecommendedTimeoutMillis(SHOWN_MILLIS, containsText = true) ?: SHOWN_MILLIS)
            visible = false
            delay(BitraMotion.SHEET_MILLIS.toLong())
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(BitraMotion.sheet()) { -it } + fadeIn(BitraMotion.sheet()),
        exit = slideOutVertically(BitraMotion.sheet()) { -it } + fadeOut(BitraMotion.sheet()),
        modifier = modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(top = BelowHeader),
    ) {
        notice?.let {
            BitraNotice(
                message = text(it),
                modifier = Modifier.widthIn(max = NoticeMaxWidth).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** 두 줄을 읽기에 넉넉한 시간. */
private const val SHOWN_MILLIS = 3_500L

/** 머리줄(날짜·제목)을 가리지 않게 그 아래에 뜬다. */
private val BelowHeader = 92.dp
private val NoticeMaxWidth = 480.dp
