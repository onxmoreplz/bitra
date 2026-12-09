package com.habittracker.bitra.feature.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import android.content.Intent
import com.habittracker.bitra.core.domain.DropBlock

/** 꽉 찬 병은 봉인하러 앱을 연다. 그 밖에는 담기를 시도한다 (하루 한도는 누른 순간 다시 확인한다). */
internal fun dropAction(state: WidgetUiState.Jar, openApp: Intent): Action =
    if (state.block == DropBlock.JAR_FULL) {
        actionStartActivity(openApp)
    } else {
        actionRunCallback<DropBeadAction>(actionParametersOf(HabitIdParam to state.habitId))
    }

@Composable
internal fun dropDescription(state: WidgetUiState.Jar, label: String?): String =
    label?.takeIf { state.block != null } ?: string(R.string.widget_drop_in, state.title)

@Composable
internal fun countLine(state: WidgetUiState.Jar): String = when {
    state.justAdded -> string(R.string.widget_added)
    state.block == DropBlock.DAILY_LIMIT -> string(R.string.widget_done_today)
    state.block == DropBlock.JAR_FULL -> string(R.string.widget_jar_full)
    else -> "${state.beadsInJar} / ${state.capacity}"
}

@Composable
internal fun todayLine(state: WidgetUiState.Jar): String =
    string(R.string.widget_today_of_limit, state.todayBeads, state.dailyLimit)

@Composable
internal fun string(id: Int): String = LocalContext.current.getString(id)

@Composable
internal fun string(id: Int, arg: Any): String = LocalContext.current.getString(id, arg)

@Composable
internal fun string(id: Int, first: Any, second: Any): String = LocalContext.current.getString(id, first, second)

internal fun title() = TextStyle(
    color = ColorProvider(Ink),
    fontSize = 15.sp,
    fontWeight = FontWeight.Medium,
    fontFamily = FontFamily.Serif,
)

internal fun body(color: Color) = TextStyle(color = ColorProvider(color), fontSize = 14.sp)

internal fun small(color: Color) = TextStyle(color = ColorProvider(color), fontSize = 12.sp)
