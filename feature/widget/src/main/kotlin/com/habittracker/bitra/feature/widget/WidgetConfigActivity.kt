package com.habittracker.bitra.feature.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.lifecycleScope
import com.habittracker.bitra.core.designsystem.component.BitraAlertDialog
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.bitraCard
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.designsystem.theme.textDp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.habittracker.bitra.core.designsystem.theme.fixFontScale
import com.habittracker.bitra.core.jarscene.BeadColors
import com.habittracker.bitra.core.jarscene.JAR_BITMAP_ASPECT
import com.habittracker.bitra.core.jarscene.jarCardBitmap
import com.habittracker.bitra.core.model.Habit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 위젯을 놓을 때 보여줄 병을 고른다. 습관이 하나뿐이면(비로그인은 늘 하나) 묻지 않고 바로 정한다.
 * 이 창을 그냥 닫으면 시스템이 위젯을 놓지 않는다 (RESULT_CANCELED).
 */
class WidgetConfigActivity : ComponentActivity() {

    private val appWidgetId: Int by lazy {
        intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        fixFontScale()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED, resultIntent())
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        // 화면은 기기의 다크 모드가 아니라 앱의 시간대를 따른다. 밤의 아이콘은 [NightSystemBars] 가 바꾼다
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        lifecycleScope.launch {
            val habits = widgetEntryPoint().habitRepository().observeHabits().first()
            when {
                habits.isEmpty() -> showNoJarAlert()
                habits.size == 1 -> choose(habits.single().id)
                else -> showPicker(pickableJars(habits))
            }
        }
    }

    /**
     * 보여줄 병이 하나도 없다 (2026-12-10). 빈 선택 화면 대신 안내하고, [돌아가기] 를 누르면 앱 메인으로 보낸다.
     * 위젯은 놓지 않는다 (RESULT_CANCELED 그대로). 바깥을 누르거나 뒤로 가면 그냥 닫는다.
     */
    private fun showNoJarAlert() = showPage {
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

    private fun showPicker(jars: PickableJars) = showPage {
        HabitPicker(jars = jars, onPick = { id -> lifecycleScope.launch { choose(id) } })
    }

    private fun showPage(content: @Composable () -> Unit) {
        val night = widgetEntryPoint().isNight()
        setContent {
            HabitTrackerTheme(night = night) {
                NightSystemBars(night = night)
                content()
            }
        }
    }

    /** 병마다 지금 담긴 구슬을 읽어 위젯과 같은 병 그림을 만든다. 그림은 화면 밖 스레드에서 그린다. */
    private suspend fun pickableJars(habits: List<Habit>): PickableJars {
        val entryPoint = widgetEntryPoint()
        val states = habits.mapNotNull {
            entryPoint.observeWidget(it.id, lastDropId = null).first() as? WidgetUiState.Jar
        }
        return withContext(Dispatchers.Default) { PickableJars(states.map { pickableJar(applicationContext, it) }) }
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

/** 고르는 화면의 병 한 개: 위젯에 놓일 모습 그대로의 그림과 담긴 수. */
internal class PickableJar(
    val habitId: String,
    val title: String,
    val beadsInJar: Int,
    val capacity: Int,
    val image: ImageBitmap,
)

/** 고를 병 목록. 화면에 넘긴 뒤 바뀌지 않는다. */
@Immutable
internal class PickableJars(val items: List<PickableJar>)

internal fun pickableJar(context: Context, state: WidgetUiState.Jar) = PickableJar(
    habitId = state.habitId,
    title = state.title,
    beadsInJar = state.beadsInJar,
    capacity = state.capacity,
    image = jarCardBitmap(context, BeadColors(beadColors(state), state.eventBeads), state.capacity, PICKER_BITMAP_PX)
        .asImageBitmap(),
)

/** 병 고르기 (2026-12-15): 위젯에 놓일 병을 두 줄로 크게 보여 준다. */
@Composable
internal fun HabitPicker(jars: PickableJars, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.safeDrawingPadding().padding(horizontal = 24.dp)) {
            Text(
                text = stringResource(R.string.widget_pick_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 32.dp),
            )
            Text(
                text = stringResource(R.string.widget_pick_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(jars.items, key = { it.habitId }) { jar ->
                    JarCard(jar = jar, onClick = { onPick(jar.habitId) })
                }
            }
        }
    }
}

@Composable
private fun JarCard(jar: PickableJar, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .bitraCard()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Image(
            bitmap = jar.image,
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().aspectRatio(JAR_BITMAP_ASPECT),
        )
        Text(
            text = jar.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            text = buildAnnotatedString {
                append(jar.beadsInJar.toString())
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                    append(" / ${jar.capacity}")
                }
            },
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.textDp),
        )
    }
}

private const val PICKER_BITMAP_PX = 580
