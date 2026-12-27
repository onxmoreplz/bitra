package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.habittracker.bitra.core.designsystem.motion.BitraMotion

/**
 * 대화상자 목적지([FullScreenDialogProperties])에 놓는 시트: 로그인, 결제. 가림막과 움직임이 [BitraSheet] 와 같다.
 * 가림막이 상태 바·내비게이션 바 뒤까지 덮고, 바깥을 누르면 닫힌다. 시트의 바탕과 여백은 [content] 가 정한다.
 */
@Composable
fun BitraDialogSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    BitraDialogSystemBars()
    BitraWindowBarIcons()
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismissRequest,
            ),
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = BitraMotion.sheet()),
            exit = fadeOut(animationSpec = BitraMotion.sheet()),
        ) {
            Box(modifier = Modifier.fillMaxSize().background(SheetScrim.now))
        }
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(animationSpec = BitraMotion.sheet()) { it },
            exit = slideOutVertically(animationSpec = BitraMotion.sheet()) { it },
            // 내용이 길면 시트가 상태 바 밑까지 올라가지 못하게 하고, 넘치는 만큼은 시트 안에서 스크롤한다
            modifier = Modifier.align(Alignment.BottomCenter).statusBarsPadding(),
        ) {
            content()
        }
    }
}
