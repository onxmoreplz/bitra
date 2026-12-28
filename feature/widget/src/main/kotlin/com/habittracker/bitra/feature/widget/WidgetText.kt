package com.habittracker.bitra.feature.widget

import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import android.content.Intent
import com.habittracker.bitra.core.domain.DropBlock

/** 꽉 찬 병은 봉인하러, 구독이 끝나 잠긴 병은 안내를 보러 앱을 연다. 그 밖에는 담기를 시도한다 (하루 한도는 누른 순간 다시 확인한다). */
internal fun dropAction(state: WidgetUiState.Jar, openApp: Intent): Action =
    if (state.block == DropBlock.JAR_FULL || state.block == DropBlock.LOCKED) {
        actionStartActivity(openApp)
    } else {
        actionRunCallback<DropBeadAction>(actionParametersOf(HabitIdParam to state.habitId))
    }

@Composable
internal fun dropDescription(state: WidgetUiState.Jar): String = string(R.string.widget_drop_in, state.title)

/** 담은 수 대신 보일 안내. 없으면 null 이고 담은 수를 적는다. */
@Composable
internal fun noticeLine(state: WidgetUiState.Jar): String? = when {
    state.justAdded -> string(R.string.widget_added)
    state.block == DropBlock.DAILY_LIMIT -> string(R.string.widget_done_today)
    state.block == DropBlock.JAR_FULL -> string(R.string.widget_jar_full)
    state.block == DropBlock.LOCKED -> string(R.string.widget_locked)
    else -> null
}

/** "34 / 100": 앱처럼 담은 수는 또렷하게, 병 크기는 흐리게. */
internal fun countText(state: WidgetUiState.Jar, soft: Color): CharSequence {
    val count = state.beadsInJar.toString()
    return SpannableString("$count / ${state.capacity}").apply {
        setSpan(ForegroundColorSpan(soft.toArgb()), count.length, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

@Composable
internal fun string(id: Int): String = LocalContext.current.getString(id)

@Composable
internal fun string(id: Int, arg: Any): String = LocalContext.current.getString(id, arg)

@Composable
internal fun string(id: Int, first: Any, second: Any): String = LocalContext.current.getString(id, first, second)
