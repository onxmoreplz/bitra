package com.habittracker.bitra.feature.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.lifecycleScope
import com.habittracker.bitra.core.designsystem.component.BitraAlertDialog
import com.habittracker.bitra.core.designsystem.component.JarThumbnail
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.Habit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 위젯을 놓을 때 보여줄 병을 고른다. 습관이 하나뿐이면(비로그인은 늘 하나) 묻지 않고 바로 정한다.
 * 이 창을 그냥 닫으면 시스템이 위젯을 놓지 않는다 (RESULT_CANCELED).
 */
class WidgetConfigActivity : ComponentActivity() {

    private val appWidgetId: Int by lazy {
        intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED, resultIntent())
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        enableEdgeToEdge()
        lifecycleScope.launch {
            val habits = widgetEntryPoint().habitRepository().observeHabits().first()
            when {
                habits.isEmpty() -> showNoJarAlert()
                habits.size == 1 -> choose(habits.single().id)
                else -> showPicker(habits)
            }
        }
    }

    /**
     * 보여줄 병이 하나도 없다 (2026-12-10). 빈 선택 화면 대신 안내하고, [돌아가기] 를 누르면 앱 메인으로 보낸다.
     * 위젯은 놓지 않는다 (RESULT_CANCELED 그대로). 바깥을 누르거나 뒤로 가면 그냥 닫는다.
     */
    private fun showNoJarAlert() = setContent {
        HabitTrackerTheme {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                BitraAlertDialog(
                    title = stringResource(R.string.widget_empty_title),
                    message = stringResource(R.string.widget_pick_empty),
                    confirmText = stringResource(R.string.widget_back),
                    onConfirm = {
                        startActivity(openAppIntent(this@WidgetConfigActivity, habitId = null))
                        finish()
                    },
                    onDismiss = { finish() },
                )
            }
        }
    }

    private fun showPicker(habits: List<Habit>) = setContent {
        HabitTrackerTheme {
            HabitPicker(habits = PickableHabits(habits), onPick = { id -> lifecycleScope.launch { choose(id) } })
        }
    }

    private suspend fun choose(habitId: String) {
        val glanceId = GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId)
        updateAppWidgetState(this, glanceId) { prefs ->
            prefs[BitraWidget.HABIT_ID] = habitId
            prefs.remove(BitraWidget.LAST_DROP_ID)
        }
        BitraWidget().update(this, glanceId)
        setResult(RESULT_OK, resultIntent())
        finish()
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}

/** 고를 습관 목록. 화면에 넘긴 뒤 바뀌지 않는다. */
@Immutable
private class PickableHabits(val items: List<Habit>)

@Composable
private fun HabitPicker(habits: PickableHabits, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Text(text = stringResource(R.string.widget_pick_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(
                    if (habits.items.isEmpty()) R.string.widget_pick_empty else R.string.widget_pick_body,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            )
            LazyColumn {
                items(habits.items, key = { it.id }) { habit ->
                    HabitRow(habit = habit, onClick = { onPick(habit.id) })
                }
            }
        }
    }
}

@Composable
private fun HabitRow(habit: Habit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        // 고르는 화면이라 구슬 양은 보여주지 않고 병 모양만 둔다
        JarThumbnail(
            beadsInJar = 0,
            capacity = habit.jarSize.beads,
            beadStyle = habit.beadStyle,
            modifier = Modifier.width(32.dp),
        )
        Text(
            text = habit.title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}
