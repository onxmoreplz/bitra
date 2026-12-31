package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraRollingNumber
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.ButtonBottomGap
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.buttonWidth
import com.habittracker.bitra.core.designsystem.component.ink
import com.habittracker.bitra.core.designsystem.component.inkSoft
import com.habittracker.bitra.core.designsystem.theme.toTextDp

/**
 * 벽감 아래 벽에 적은 글 (2026-12-28 시안 2 "벽감"): 이름, 담은 수, 오늘의 한 줄, 기록 보기. 모두 가운데에 맞춘다.
 * 함께 채우는 병이면 숫자 아래에 두 사람의 몫이 들어간다.
 */
@Composable
internal fun JarCaption(
    state: HabitDetailState,
    metrics: NicheMetrics,
    light: RoomLight,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = CaptionSide, end = CaptionSide, top = metrics.at(TITLE_TOP)),
    ) {
        if (!state.isReady) return@Column
        Text(
            text = state.title,
            style = titleStyleFor(state.title.length),
            color = light.ink(StrongInk),
            textAlign = TextAlign.Center,
            maxLines = TITLE_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        BeadCount(
            state = state,
            metrics = metrics,
            light = light,
            modifier = Modifier.padding(top = metrics.at(COUNT_TOP)),
        )
        SharedCounts(state = state, onIntent = onIntent, modifier = Modifier.padding(top = 14.dp))
        Text(
            text = todayLine(state),
            style = MaterialTheme.typography.bodyMedium,
            color = light.inkSoft(SoftInk),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = metrics.at(if (state.shared == null) LINE_TOP else SHARED_LINE_TOP)),
        )
        CaptionLinks(state = state, light = light, onIntent = onIntent, modifier = Modifier.padding(top = 4.dp))
    }
}

/** 숫자 아래의 한 줄 "오늘 2알 남음 · 연속 12일". 끊긴 연속을 "0일"이라고 적지 않는다 (2026-12-24). */
@Composable
private fun todayLine(state: HabitDetailState): String {
    val left = state.seatColors.size
    val today = when {
        state.isJarFullPending -> stringResource(R.string.habit_detail_jar_full)
        state.isLocked -> stringResource(R.string.habit_detail_pace_only, state.dailyLimit)
        left > 0 -> pluralStringResource(R.plurals.habit_detail_left_today, left, left)
        else -> stringResource(R.string.habit_detail_done_today)
    }
    val streak = state.streakDays
    // 뚜껑을 닫으라는 말에는 다른 말을 붙이지 않는다
    if (streak == 0 || state.isJarFullPending) return today
    return today + SEPARATOR + pluralStringResource(R.plurals.habit_detail_streak, streak, streak)
}

/** "기록 보기", 그리고 완성한 병이 있으면 그 옆에 "완성한 병 5". 병은 보관함에 있고, 여기서는 메모를 읽는다. */
@Composable
private fun CaptionLinks(
    state: HabitDetailState,
    light: RoomLight,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        BitraTextButton(
            text = stringResource(R.string.habit_detail_open_board),
            onClick = { onIntent(HabitDetailIntent.OpenYearBoard) },
        )
        val jars = state.shelfJars
        if (jars > 0) {
            Box(
                modifier = Modifier
                    .size(width = 1.dp, height = 12.dp)
                    .background(light.inkSoft(SoftInk).copy(alpha = DIVIDER_ALPHA)),
            )
            BitraTextButton(
                text = stringResource(R.string.habit_detail_finished_jars, jars),
                // 가장 최근에 채운 병부터 연다
                onClick = { onIntent(HabitDetailShelfIntent.OpenShelfJar(jars - 1)) },
            )
        }
    }
}

/** 담은 수 "86 / 100". 글자 크기는 달라도 밑선은 한 줄이다 (2026-12-23). 구슬을 담을 때마다 위로 밀려 오르고 새 숫자가 올라온다 (되돌리면 반대로). */
@Composable
private fun BeadCount(
    state: HabitDetailState,
    metrics: NicheMetrics,
    light: RoomLight,
    modifier: Modifier = Modifier,
) {
    val countDescription = pluralStringResource(
        R.plurals.habit_detail_count_description,
        state.beadsInJar,
        state.beadsInJar,
        state.jarSize.beads,
    )
    // 벽감과 같은 비율로 커지고 작아진다. 글자 크기 설정은 따르지 않는다 (이미 가장 큰 글자다)
    val density = LocalDensity.current
    val count = metrics.at(COUNT_SIZE).toTextDp()
    val total = metrics.at(TOTAL_SIZE).toTextDp()
    val countStyle = MaterialTheme.typography.displayLarge.copy(fontSize = count, lineHeight = count)
    val totalStyle = MaterialTheme.typography.titleMedium.copy(fontSize = total, lineHeight = total * TOTAL_LINE)
    // 숫자가 굴러 바뀌는 동안에는 밑선이 흔들리므로, 정렬에 쓰지 않고 글자 모양에서 미리 잰다 (2026-12-15)
    val measurer = rememberTextMeasurer()
    val drop = remember(measurer, countStyle, totalStyle) {
        measurer.measure(DIGIT, countStyle).firstBaseline - measurer.measure(DIGIT, totalStyle).firstBaseline
    }
    Row(
        // "86/100" 대신 문장으로 읽고, 구슬을 담을 때마다 바뀐 수를 알린다
        modifier = modifier.clearAndSetSemantics {
            contentDescription = countDescription
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        BitraRollingNumber(value = state.beadsInJar, style = countStyle, color = light.ink(StrongInk))
        Text(
            text = stringResource(R.string.habit_detail_count_total, state.jarSize.beads),
            style = totalStyle,
            color = light.inkSoft(SoftInk),
            modifier = Modifier.padding(start = metrics.at(TOTAL_GAP), top = with(density) { drop.toDp() }),
        )
    }
}

/** 화면 맨 아래의 "구슬 담기". 위가 스크롤돼도 늘 보인다. [overContent] 면 뒤로 지나가는 글이 비치지 않게 벽 색을 깐다. */
@Composable
internal fun ActionBar(
    state: HabitDetailState,
    light: RoomLight,
    overContent: Boolean,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = when {
        state.isJarFullPending -> R.string.habit_detail_seal
        state.isLocked -> R.string.habit_detail_upgrade
        else -> R.string.habit_detail_drop
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (overContent) Modifier.drawBehind { drawWallFade(light) } else Modifier)
            .navigationBarsPadding()
            .padding(start = CaptionSide, end = CaptionSide, top = 14.dp, bottom = ButtonBottomGap),
    ) {
        if (state.isMissing) return@Column
        if (state.isLocked && !state.isJarFullPending) {
            Text(
                text = stringResource(R.string.habit_detail_locked),
                style = MaterialTheme.typography.bodySmall,
                color = light.inkSoft(SoftInk),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            )
        }
        BitraButton(
            text = stringResource(label),
            onClick = {
                onIntent(if (state.isJarFullPending) HabitDetailIntent.SealJar else HabitDetailIntent.DropBead)
            },
            enabled = state.isMainActionEnabled,
            modifier = Modifier.fillMaxWidth().buttonWidth(),
        )
    }
}

private fun DrawScope.drawWallFade(light: RoomLight) {
    val wall = light.shade(WallTone)
    drawRect(Brush.verticalGradient(0f to wall.copy(alpha = 0f), FADE_END to wall))
}

private const val SEPARATOR = " · "

/** 벽감에서 이름까지, 이름에서 숫자까지, 숫자에서 한 줄까지 (그림 dp). */
private const val TITLE_TOP = 32f
private const val COUNT_TOP = 10f
private const val LINE_TOP = 8f
private const val SHARED_LINE_TOP = 14f

/** 담은 수의 크기 (그림 dp). */
private const val COUNT_SIZE = 72f
private const val TOTAL_SIZE = 19f
private const val TOTAL_LINE = 1.4f
private const val TOTAL_GAP = 8f
private const val DIGIT = "0"
private const val DIVIDER_ALPHA = 0.4f

/** 버튼 윗부분에서 벽 색이 서서히 짙어지는 자리. */
private const val FADE_END = 0.22f
private val CaptionSide = 24.dp
private val WallTone = Color(0xFFF1F0EE)
private val StrongInk = Color(0xFF2B2926)
