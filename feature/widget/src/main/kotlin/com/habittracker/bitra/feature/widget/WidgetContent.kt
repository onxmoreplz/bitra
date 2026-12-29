package com.habittracker.bitra.feature.widget

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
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
import com.habittracker.bitra.core.jarscene.BeadColors
import com.habittracker.bitra.core.jarscene.jarCardBitmap
import com.habittracker.bitra.core.model.BeadColor
import kotlin.math.floor

/**
 * 위젯 화면. 2×2 하나만 제공한다 (2026-12-15, 4×2 를 없앴다). 런처 칸은 정사각형이 아닐 수 있어
 * 짧은 변에 맞춘 정사각형 바탕을 가운데에 그린다.
 */
@Composable
internal fun WidgetContent(state: WidgetUiState, openApp: Intent, look: WidgetLook) {
    val side = widgetSide()
    Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = GlanceModifier
                .size(side)
                .background(look.surface)
                .cornerRadius(24.dp)
                .clickable(actionStartActivity(openApp)),
        ) {
            if (look.night) NightHalo()
            Box(modifier = GlanceModifier.fillMaxSize().padding(CONTENT_PADDING)) {
                when (state) {
                    WidgetUiState.NoHabit -> NoHabit(look)
                    is WidgetUiState.Jar -> SquareJar(state, openApp, look)
                }
            }
        }
    }
}

/** 밤에는 메인 선반처럼 병 뒤에 은은한 빛을 둔다. */
@Composable
private fun NightHalo() {
    val halo = remember { haloBitmap() }
    Image(
        provider = ImageProvider(halo),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = GlanceModifier.fillMaxSize(),
    )
}

@Composable
private fun widgetSide(): Dp = min(LocalSize.current.width, LocalSize.current.height)

/** 채울 병이 없을 때(로그아웃·병 없음·고른 병이 지워짐): 빈 병과 안내 문구. 누르면 앱을 연다. */
@Composable
private fun NoHabit(look: WidgetLook) {
    Column(modifier = GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        EmptyJarImage(modifier = GlanceModifier.fillMaxWidth().defaultWeight())
        WidgetLabel(
            text = string(R.string.widget_empty_body),
            style = smallStyle(look.soft),
            maxWidth = widgetSide() - CONTENT_PADDING * 2,
            maxLines = 2,
            centered = true,
        )
    }
}

@Composable
private fun EmptyJarImage(modifier: GlanceModifier = GlanceModifier) {
    val context = LocalContext.current
    val bitmap = remember { jarCardBitmap(context, BeadColors(emptyList()), EMPTY_JAR_CAPACITY, JAR_BITMAP_PX) }
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = string(R.string.widget_empty_jar_description),
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}

/** 병을 위에 크게, 아래 한 줄에 이름·숫자와 둥근 버튼. */
@Composable
private fun SquareJar(state: WidgetUiState.Jar, openApp: Intent, look: WidgetLook) {
    val titleWidth = widgetSide() - CONTENT_PADDING * 2 - ROUND_BUTTON - 4.dp
    Column(modifier = GlanceModifier.fillMaxSize()) {
        JarImage(state, modifier = GlanceModifier.fillMaxWidth().defaultWeight())
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                WidgetLabel(state.title, titleStyle(look.ink), titleWidth)
                val notice = noticeLine(state)
                if (notice != null) {
                    WidgetLabel(notice, smallStyle(look.soft), titleWidth)
                } else {
                    WidgetLabel(countText(state, look.soft), countStyle(look.ink), titleWidth)
                }
            }
            if (state.justAdded) RoundUndoButton(state, look) else RoundDropButton(state, openApp, look)
        }
    }
}

/** 병 그림은 넉넉한 해상도로 한 번 그리고, 놓인 칸에 맞춰 비율대로 줄인다. 오늘 담은 병은 메인 선반처럼 이름표를 건다. */
@Composable
private fun JarImage(state: WidgetUiState.Jar, modifier: GlanceModifier = GlanceModifier) {
    val context = LocalContext.current
    val tagged = state.todayBeads > 0
    val beads = BeadColors(beadColors(state), state.eventBeads)
    val bitmap = remember(beads, state.capacity, tagged) {
        jarCardBitmap(context, beads, state.capacity, JAR_BITMAP_PX, tagged)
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

/** 병 그림의 비트맵 높이(px). 위젯 그림은 프로세스 밖으로 보내므로 가장 큰 위젯에 필요한 만큼만. */
private const val JAR_BITMAP_PX = 420
private const val EMPTY_JAR_CAPACITY = BitraWidget.EMPTY_JAR_CAPACITY
private val CONTENT_PADDING = 12.dp
