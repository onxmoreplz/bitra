package com.habittracker.bitra.feature.widget

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.habittracker.bitra.core.designsystem.component.jarThumbnailBitmap
import com.habittracker.bitra.core.domain.DropBlock
import com.habittracker.bitra.core.model.BeadStyle

/** 위젯 화면. 작은 크기(2×2)는 병·이름·숫자·둥근 담기 버튼, 중간 크기(4×2)는 시안 15번 그대로. */
@Composable
internal fun WidgetContent(state: WidgetUiState, openApp: Intent) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Surface)
            .cornerRadius(24.dp)
            .padding(CONTENT_PADDING)
            .clickable(actionStartActivity(openApp)),
    ) {
        when (state) {
            WidgetUiState.NoHabit -> NoHabit()
            is WidgetUiState.Jar ->
                if (LocalSize.current.width >= BitraWidget.MEDIUM.width) {
                    MediumJar(state, openApp)
                } else {
                    SmallJar(state, openApp)
                }
        }
    }
}

/** 채울 병이 없을 때(로그아웃·병 없음·고른 병이 지워짐): 빈 병과 안내 문구. 누르면 앱을 연다. */
@Composable
private fun NoHabit() {
    if (LocalSize.current.width >= BitraWidget.MEDIUM.width) {
        val jarWidth = (LocalSize.current.height - CONTENT_PADDING * 2) * JAR_ASPECT
        Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            EmptyJarImage(modifier = GlanceModifier.width(jarWidth).fillMaxHeight())
            Spacer(modifier = GlanceModifier.width(JAR_GAP))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(text = string(R.string.widget_empty_title), style = title(), maxLines = 1)
                Text(text = string(R.string.widget_empty_body), style = body(Sub), maxLines = 3)
            }
        }
    } else {
        Column(modifier = GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            EmptyJarImage(modifier = GlanceModifier.fillMaxWidth().defaultWeight())
            Text(text = string(R.string.widget_empty_body), style = small(Sub), maxLines = 2)
        }
    }
}

@Composable
private fun EmptyJarImage(modifier: GlanceModifier = GlanceModifier) {
    val bitmap = remember { jarThumbnailBitmap(0, EMPTY_JAR_CAPACITY, BeadStyle.WHITE, JAR_BITMAP_PX) }
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = string(R.string.widget_empty_jar_description),
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}

/** 병을 위에 크게, 아래 한 줄에 이름·숫자와 둥근 담기 버튼. */
@Composable
private fun SmallJar(state: WidgetUiState.Jar, openApp: Intent) {
    val titleWidth = LocalSize.current.width - CONTENT_PADDING * 2 - ROUND_BUTTON - 4.dp
    Column(modifier = GlanceModifier.fillMaxSize()) {
        JarImage(state, modifier = GlanceModifier.fillMaxWidth().defaultWeight())
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(text = ellipsized(state.title, titleWidth, TITLE_SIZE), style = title(), maxLines = 1)
                Text(text = countLine(state), style = small(Sub), maxLines = 1)
            }
            RoundDropButton(state, openApp)
        }
    }
}

/** 병을 위젯 높이만큼 크게 왼쪽에, 오른쪽에 이름·숫자·오늘·담기 버튼. 시안 15번. */
@Composable
private fun MediumJar(state: WidgetUiState.Jar, openApp: Intent) {
    val size = LocalSize.current
    // 병 그림 비율(60:78) 그대로 높이를 꽉 채운다
    val jarWidth = (size.height - CONTENT_PADDING * 2) * JAR_ASPECT
    val titleWidth = size.width - CONTENT_PADDING * 2 - jarWidth - JAR_GAP
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        JarImage(state, modifier = GlanceModifier.width(jarWidth).fillMaxHeight())
        Spacer(modifier = GlanceModifier.width(JAR_GAP))
        Column(modifier = GlanceModifier.defaultWeight().fillMaxSize()) {
            Text(text = ellipsized(state.title, titleWidth, TITLE_SIZE), style = title(), maxLines = 1)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = state.beadsInJar.toString(),
                    style = TextStyle(
                        color = ColorProvider(Ink),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Serif,
                    ),
                )
                Text(text = string(R.string.widget_count_total, state.capacity), style = body(Sub))
            }
            StatusLine(state)
            Spacer(modifier = GlanceModifier.defaultWeight())
            PillDropButton(state, openApp)
        }
    }
}

/** "오늘 2알" 또는 방금 담았으면 "구슬을 담았어요 · 되돌리기". */
@Composable
private fun StatusLine(state: WidgetUiState.Jar) {
    if (state.justAdded) {
        Row {
            Text(text = string(R.string.widget_added) + " · ", style = small(Added))
            Text(
                text = string(R.string.widget_undo),
                style = small(Added).copy(textDecoration = TextDecoration.Underline),
                modifier = GlanceModifier.clickable(
                    actionRunCallback<UndoBeadAction>(actionParametersOf(HabitIdParam to state.habitId)),
                ),
            )
        }
    } else {
        Text(text = todayLine(state), style = small(Sub), maxLines = 1)
    }
}

@Composable
private fun PillDropButton(state: WidgetUiState.Jar, openApp: Intent) {
    val label = when (state.block) {
        null -> string(R.string.widget_drop)
        DropBlock.DAILY_LIMIT -> string(R.string.widget_done_today)
        DropBlock.JAR_FULL -> string(R.string.widget_jar_full)
    }
    val description = dropDescription(state, label)
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(44.dp)
            .background(if (state.block == null) Primary else Muted)
            .cornerRadius(22.dp)
            .clickable(dropAction(state, openApp))
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.block == null) {
            Image(provider = ImageProvider(R.drawable.ic_widget_plus), contentDescription = null)
            Spacer(modifier = GlanceModifier.width(6.dp))
        }
        Text(text = label, style = body(Brown).copy(fontWeight = FontWeight.Medium), maxLines = 1)
    }
}

@Composable
private fun RoundDropButton(state: WidgetUiState.Jar, openApp: Intent) {
    val description = dropDescription(state, null)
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
    val bitmap = remember(state.beadsInJar, state.capacity, state.beadStyle, state.woodShare) {
        jarThumbnailBitmap(
            state.beadsInJar,
            state.capacity,
            state.beadStyle,
            JAR_BITMAP_PX,
            woodShare = state.woodShare,
        )
    }
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = string(R.string.widget_jar_description, state.beadsInJar, state.capacity),
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}

internal val Surface = Color(0xFFFFFFFF)
internal val Ink = Color(0xFF2B2926)
internal val Sub = Color(0xFF6F6D6A)
internal val Primary = Color(0xFFF0DDCC)
internal val Muted = Color(0xFFF3EFEA)
internal val Brown = Color(0xFF6E503D)
internal val Added = Color(0xFF3D6B47)

/** 병 그림의 비트맵 너비(px). 위젯 그림은 프로세스 밖으로 보내므로 가장 큰 위젯에 필요한 만큼만. */
private const val JAR_BITMAP_PX = 360
private const val EMPTY_JAR_CAPACITY = 100
private const val JAR_ASPECT = 60f / 78f
private const val TITLE_SIZE = 14f
private val CONTENT_PADDING = 12.dp
private val ROUND_BUTTON = 44.dp
private val JAR_GAP = 12.dp
