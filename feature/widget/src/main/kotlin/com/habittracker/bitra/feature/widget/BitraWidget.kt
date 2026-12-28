package com.habittracker.bitra.feature.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.currentState
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.habittracker.bitra.core.jarscene.preparePile
import com.habittracker.bitra.core.model.AppIntents
import kotlinx.coroutines.flow.first

/**
 * 홈 화면의 병 위젯 (2026-12-06 A안: 위젯에서 바로 담는다).
 *
 * - 위젯마다 보여줄 습관 하나를 고른다 ([WidgetConfigActivity]). 위젯 상태(Preferences)에 습관 id 를 둔다.
 * - 3D 장면은 위젯에 그릴 수 없어 병은 정지 그림이다. 담은 구슬은 정지 위치가 없는 채로 저장되고,
 *   다음에 앱에서 그 병을 열 때 떨어져 자리를 잡는다 (ARCH-05: 위치가 없는 구슬만 나중에 저장한다).
 */
class BitraWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = context.widgetEntryPoint()
        scheduleWidgetTurn(context)
        val saved = getAppWidgetState<Preferences>(context, id)
        // 첫 화면이 "불러오는 중" 으로 비지 않게 지금 값을 먼저 읽어 둔다
        val initial = entryPoint.observeWidget(saved[HABIT_ID], saved[LAST_DROP_ID]).first()
        // 병 그림의 구슬 더미를 미리 쌓아 둔다 (처음 한 번만 오래 걸리고, 그림은 그 뒤 바로 그려진다)
        preparePile((initial as? WidgetUiState.Jar)?.capacity ?: EMPTY_JAR_CAPACITY)
        provideContent {
            val prefs = currentState<Preferences>()
            val habitId = prefs[HABIT_ID]
            val lastDropId = prefs[LAST_DROP_ID]
            val flow = remember(habitId, lastDropId) { entryPoint.observeWidget(habitId, lastDropId) }
            val state by flow.collectAsState(initial = initial)
            val night by remember { entryPoint.nights() }.collectAsState(initial = entryPoint.isNight())
            // 고른 병이 지워졌으면(빈 위젯) 없는 병이 아니라 메인으로 연다
            WidgetContent(
                state = state,
                openApp = openAppIntent(context, (state as? WidgetUiState.Jar)?.habitId),
                look = WidgetLook.of(night),
            )
        }
    }

    companion object {
        /** 병이 없는 위젯이 보여주는 빈 병의 크기 (기본 병). */
        internal const val EMPTY_JAR_CAPACITY = 100

        /** 이 위젯이 보여주는 습관. */
        internal val HABIT_ID = stringPreferencesKey("habit_id")

        /** 이 위젯에서 마지막으로 담은 구슬. 아직 그 구슬이 마지막이면 되돌리기를 보여준다. */
        internal val LAST_DROP_ID = stringPreferencesKey("last_drop_id")
    }
}

class BitraWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BitraWidget()

    /** 마지막 위젯을 치웠다. */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelWidgetTurn(context)
    }
}

/** 앱을 열고, 습관이 있으면 그 병 화면으로 간다. 이미 열려 있으면 새로 만들지 않고 그 화면으로 보낸다. */
internal fun openAppIntent(context: Context, habitId: String?): Intent {
    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()
    return launch.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (habitId != null) putExtra(AppIntents.EXTRA_OPEN_HABIT_ID, habitId)
    }
}
