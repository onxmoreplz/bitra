package com.habittracker.bitra.feature.widget

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.jarscene.jarStillBitmap
import com.habittracker.bitra.core.model.BeadColor
import kotlin.math.floor

/**
 * 위젯 화면. 2×2 하나만 제공한다 (2026-12-15, 4×2 를 없앴다). 런처 칸은 정사각형이 아닐 수 있어
 * 짧은 변에 맞춘 정사각형 바탕을 가운데에 그린다.
 */
@Composable
internal fun WidgetContent(state: WidgetUiState, openApp: Intent) {
    val side = widgetSide()
    Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = GlanceModifier
                .size(side)
                .background(Surface)
                .cornerRadius(24.dp)
                .padding(CONTENT_PADDING)
                .clickable(actionStartActivity(openApp)),
        ) {
            when (state) {
                WidgetUiState.NoHabit -> NoHabit()
                is WidgetUiState.Jar -> SquareJar(state, openApp)
            }
        }
    }
}

@Composable
private fun widgetSide(): Dp = min(LocalSize.current.width, LocalSize.current.height)

/** 채울 병이 없을 때(로그아웃·병 없음·고른 병이 지워짐): 빈 병과 안내 문구. 누르면 앱을 연다. */
@Composable
private fun NoHabit() {
    Column(modifier = GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        EmptyJarImage(modifier = GlanceModifier.fillMaxWidth().defaultWeight())
        WidgetLabel(
            text = string(R.string.widget_empty_body),
            style = smallStyle(Sub),
            maxWidth = widgetSide() - CONTENT_PADDING * 2,
            maxLines = 2,
            centered = true,
        )
    }
}

@Composable
private fun EmptyJarImage(modifier: GlanceModifier = GlanceModifier) {
    val context = LocalContext.current
    val bitmap = remember { jarStillBitmap(context, 0, emptyList(), EMPTY_JAR_CAPACITY, JAR_BITMAP_PX) }
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = string(R.string.widget_empty_jar_description),
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}

/** 병을 위에 크게, 아래 한 줄에 이름·숫자와 둥근 버튼. */
@Composable
private fun SquareJar(state: WidgetUiState.Jar, openApp: Intent) {
    val titleWidth = widgetSide() - CONTENT_PADDING * 2 - ROUND_BUTTON - 4.dp
    Column(modifier = GlanceModifier.fillMaxSize()) {
        JarImage(state, modifier = GlanceModifier.fillMaxWidth().defaultWeight())
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                WidgetLabel(state.title, titleStyle(), titleWidth)
                WidgetLabel(countLine(state), smallStyle(Sub), titleWidth)
            }
            if (state.justAdded) RoundUndoButton(state) else RoundDropButton(state, openApp)
        }
    }
}

/** 담은 직후 잠깐 + 버튼 자리에 놓이는 되돌리기 버튼. */
@Composable
private fun RoundUndoButton(state: WidgetUiState.Jar) {
    val description = string(R.string.widget_undo)
    Box(
        modifier = GlanceModifier
            .size(ROUND_BUTTON)
            .background(Muted)
            .cornerRadius(22.dp)
            .clickable(actionRunCallback<UndoBeadAction>(actionParametersOf(HabitIdParam to state.habitId)))
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Image(provider = ImageProvider(R.drawable.ic_widget_undo), contentDescription = null)
    }
}

@Composable
private fun RoundDropButton(state: WidgetUiState.Jar, openApp: Intent) {
    val description = dropDescription(state)
    Box(
        modifier = GlanceModifier
            .size(ROUND_BUTTON)
            .background(if (state.block == null) Primary else Muted)
            .cornerRadius(22.dp)
            .clickable(dropAction(state, openApp))
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Image(provider = ImageProvider(R.drawable.ic_widget_plus), contentDescription = null)
    }
}

/** 병 그림은 넉넉한 해상도로 한 번 그리고, 놓인 칸에 맞춰 비율대로 줄인다 (위젯 크기를 사용자가 바꿀 수 있다). */
@Composable
private fun JarImage(state: WidgetUiState.Jar, modifier: GlanceModifier = GlanceModifier) {
    val context = LocalContext.current
    val bitmap = remember(state.beadsInJar, state.capacity, state.beadStyle, state.woodShare) {
        jarStillBitmap(context, state.beadsInJar, beadColors(state), state.capacity, JAR_BITMAP_PX)
    }
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = string(R.string.widget_jar_description, state.beadsInJar, state.capacity),
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}

/**
 * 병 속 구슬 색 (담은 순서). 개인 병은 색 구성대로, 함께 채우는 병은 원목색 비율만큼을 골고루 섞는다
 * (위젯은 구슬 주인을 모르고 비율만 안다).
 */
internal fun beadColors(state: WidgetUiState.Jar): List<BeadColor> {
    val share = state.woodShare ?: return state.beadStyle.colorsFor(state.beadsInJar)
    return List(state.beadsInJar) { i ->
        if (floor((i + 1) * share) > floor(i * share)) BeadColor.WOOD else BeadColor.WHITE
    }
}

// 시안의 색 (2026-12-10): 흰 바탕, 먹색 글자. 담기 버튼은 앱의 주 버튼과 같은 호두색이다 (2026-12-25)
internal val Surface = Color(0xFFFFFFFF)
internal val Ink = Color(0xFF2D2926)
internal val Sub = Color(0xFF6F6D6A)
internal val Primary = BitraWalnut
internal val Muted = Color(0xFFEFECE6)

/** 병 그림의 비트맵 너비(px). 위젯 그림은 프로세스 밖으로 보내므로 가장 큰 위젯에 필요한 만큼만. */
private const val JAR_BITMAP_PX = 320
private const val EMPTY_JAR_CAPACITY = BitraWidget.EMPTY_JAR_CAPACITY
private val CONTENT_PADDING = 12.dp
private val ROUND_BUTTON = 44.dp
