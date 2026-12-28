package com.habittracker.bitra.feature.widget

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.unit.ColorProvider
import com.habittracker.bitra.core.domain.DropBlock

/** 담은 직후 잠깐 + 버튼 자리에 놓이는 되돌리기 버튼. */
@Composable
internal fun RoundUndoButton(state: WidgetUiState.Jar, look: WidgetLook) = RoundButton(
    description = string(R.string.widget_undo),
    face = ButtonFace(R.drawable.ic_widget_undo, filled = false),
    look = look,
    onClick = actionRunCallback<UndoBeadAction>(actionParametersOf(HabitIdParam to state.habitId)),
)

/** 담을 수 있으면 +, 오늘 다 담았으면 체크, 봉인하거나 구독하러 앱을 열어야 하면 꺾쇠. 담을 때만 채운 버튼이다. */
@Composable
internal fun RoundDropButton(state: WidgetUiState.Jar, openApp: Intent, look: WidgetLook) = RoundButton(
    description = noticeLine(state) ?: dropDescription(state),
    face = when (state.block) {
        null -> ButtonFace(R.drawable.ic_widget_plus, filled = true)
        DropBlock.DAILY_LIMIT -> ButtonFace(R.drawable.ic_widget_check, filled = false)
        DropBlock.JAR_FULL, DropBlock.LOCKED -> ButtonFace(R.drawable.ic_widget_open, filled = false)
    },
    look = look,
    onClick = dropAction(state, openApp),
)

private class ButtonFace(@DrawableRes val icon: Int, val filled: Boolean)

@Composable
private fun RoundButton(description: String, face: ButtonFace, look: WidgetLook, onClick: Action) {
    Box(
        modifier = GlanceModifier
            .size(ROUND_BUTTON)
            .background(ImageProvider(if (face.filled) look.button else look.plainButton))
            .cornerRadius(22.dp)
            .clickable(onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(face.icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(ColorProvider(if (face.filled) Color.White else look.ink)),
        )
    }
}

internal val ROUND_BUTTON = 44.dp
