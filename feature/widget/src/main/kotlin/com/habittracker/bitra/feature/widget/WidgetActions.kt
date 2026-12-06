package com.habittracker.bitra.feature.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import kotlinx.coroutines.flow.first

internal val HabitIdParam = ActionParameters.Key<String>("habitId")

/**
 * "구슬 담기". 누른 순간의 기록으로 규칙(하루 한도, 꽉 찬 병)을 다시 확인한 뒤 담는다.
 * 위젯 화면은 늦게 갱신될 수 있어서(예: 자정 직후), 화면에 보이던 상태를 믿지 않는다.
 */
class DropBeadAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val habitId = parameters[HabitIdParam] ?: return
        val entryPoint = context.widgetEntryPoint()
        val now = entryPoint.observeWidget(habitId, lastDropId = null).first()
        if (now is WidgetUiState.Jar && now.block == null) {
            val drop = entryPoint.beadRepository().drop(habitId)
            updateAppWidgetState(context, glanceId) { it[BitraWidget.LAST_DROP_ID] = drop.id }
        }
        BitraWidget().update(context, glanceId)
    }
}

/** 이 위젯에서 방금 담은 마지막 한 알을 되돌린다. */
class UndoBeadAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val habitId = parameters[HabitIdParam] ?: return
        context.widgetEntryPoint().beadRepository().undoLast(habitId)
        updateAppWidgetState(context, glanceId) { it.remove(BitraWidget.LAST_DROP_ID) }
        BitraWidget().update(context, glanceId)
    }
}
