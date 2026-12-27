package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraButtonInk
import com.habittracker.bitra.core.designsystem.component.BitraButtonText
import com.habittracker.bitra.core.designsystem.component.BitraRollingNumber
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.buttonWidth
import com.habittracker.bitra.core.designsystem.component.ink
import com.habittracker.bitra.core.designsystem.component.inkSoft
import com.habittracker.bitra.core.designsystem.component.lampLit
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.component.nightEdge
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.component.restAtNight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.designsystem.theme.toTextDp
import java.time.LocalDate

/**
 * 콘솔의 앞면 (2026-12-23 시안 A "콘솔", 흰 시트를 바꿈): 서랍에 이름과 기록 보기, 그 아래 열린 칸에 완성한 병.
 * 상판까지 한 그림이라 위쪽에 상판 자리를 비워 둔다. 그 위의 병·접시는 [DetailStage] 가 놓는다.
 */
@Composable
internal fun HabitSheet(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
    light: RoomLight = rememberCloseUpLight(null),
    onShelfSlotPlace: (Offset) -> Unit = {},
) {
    BoxWithConstraints(modifier = modifier) {
        val metrics = ConsoleMetrics(maxWidth)
        val console = ImageBitmap.imageResource(metrics.kind.console)
        // 그림만 빛을 받게 글과 따로 둔다
        Box(
            modifier = Modifier
                .matchParentSize()
                .restAtNight(light)
                .lampLit(light) { jarLamp(metrics, state.jarSize, tableTop = 0f) }
                .consoleFront(console, metrics.kind),
        )
        Box(modifier = Modifier.matchParentSize().cubbyLight(light, console, metrics.kind))
        Column(modifier = Modifier.padding(top = metrics.at(ConsoleArt.DRAWER_TOP))) {
            val ready = !state.isLoading && !state.isMissing
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = metrics.at(ConsoleArt.DRAWER_HEIGHT))) {
                if (ready) Drawer(state = state, metrics = metrics, light = light, onIntent = onIntent)
            }
            Box(modifier = Modifier.fillMaxWidth().height(metrics.at(ConsoleArt.CUBBY_HEIGHT))) {
                if (ready) {
                    ShelfRow(
                        jars = state.shelfJars,
                        jarSize = state.jarSize,
                        beadStyle = state.beadStyle,
                        metrics = metrics,
                        light = light,
                        onNextSlotPlace = onShelfSlotPlace,
                        onOpenJar = { onIntent(HabitDetailShelfIntent.OpenShelfJar(it)) },
                    )
                }
            }
        }
    }
}

/** 서랍 앞판: 왼쪽에 이름과 하루 알 수·연속 일수, 오른쪽 황동 손잡이에 "기록 보기". */
@Composable
private fun Drawer(
    state: HabitDetailState,
    metrics: ConsoleMetrics,
    light: RoomLight,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val side = metrics.at(DRAWER_SIDE)
    Box(modifier = modifier.fillMaxWidth()) {
        val top = metrics.at(DRAWER_TEXT_TOP)
        Column(modifier = Modifier.padding(start = side, end = side, top = top, bottom = 14.dp)) {
            Column(modifier = Modifier.padding(end = metrics.at(HANDLE_WIDTH - DRAWER_SIDE))) {
                Text(
                    text = state.title,
                    style = titleStyleFor(state.title.length),
                    maxLines = TITLE_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        state.isJarFullPending -> stringResource(R.string.habit_detail_jar_full)
                        // 끊긴 연속을 "0일"이라고 적지 않는다: 이어질 때만 말한다 (2026-12-24)
                        state.streakDays == 0 -> stringResource(R.string.habit_detail_pace_only, state.dailyLimit)
                        else -> stringResource(R.string.habit_detail_pace, state.dailyLimit, state.streakDays)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = light.inkSoft(PaceInk),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            SharedCounts(state = state, onIntent = onIntent, modifier = Modifier.padding(top = 14.dp))
        }
        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier = Modifier
                .align(Alignment.TopEnd)
                // 글줄뿐 아니라 그림 속 손잡이까지 눌린다
                .size(width = metrics.at(HANDLE_WIDTH), height = metrics.at(ConsoleArt.KNOB_Y * 2f))
                .clickable(role = Role.Button) { onIntent(HabitDetailIntent.OpenYearBoard) }
                .padding(end = metrics.at(HANDLE_TEXT_END)),
        ) {
            Text(
                text = stringResource(R.string.habit_detail_open_board),
                style = BitraButtonText,
                color = light.ink(BitraButtonInk),
                maxLines = 1,
            )
        }
    }
}

/** 벽에 적힌 "86 / 100". 글자 크기는 달라도 밑선은 한 줄이다 (2026-12-23). 구슬을 담을 때마다 위로 밀려 오르고 새 숫자가 올라온다 (되돌리면 반대로). */
@Composable
internal fun BeadCount(
    state: HabitDetailState,
    metrics: ConsoleMetrics,
    light: RoomLight,
    modifier: Modifier = Modifier,
) {
    val countDescription = pluralStringResource(
        R.plurals.habit_detail_count_description,
        state.beadsInJar,
        state.beadsInJar,
        state.jarSize.beads,
    )
    val base = MaterialTheme.typography.headlineMedium
    // 벽 그림의 일부처럼 병과 같은 비율로 커지고 작아진다. 글자 크기 설정은 따르지 않는다 (이미 가장 큰 글자다)
    val density = LocalDensity.current
    val count = metrics.at(COUNT_SIZE).toTextDp()
    val total = metrics.at(TOTAL_SIZE).toTextDp()
    val countStyle = base.copy(fontSize = count, lineHeight = count)
    val totalStyle = base.copy(fontSize = total, lineHeight = total * TOTAL_LINE)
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
        BitraRollingNumber(
            value = state.beadsInJar,
            style = countStyle,
            color = light.ink(CountInk),
        )
        Text(
            text = stringResource(R.string.habit_detail_count_total, state.jarSize.beads),
            style = totalStyle,
            color = light.inkSoft(TotalInk),
            modifier = Modifier.padding(start = metrics.at(TOTAL_GAP), top = with(density) { drop.toDp() }),
        )
    }
}

/** 콘솔 맨 아래 판과 "구슬 담기" 버튼. 위가 스크롤돼도 늘 보인다. */
@Composable
internal fun ConsolePlinth(
    state: HabitDetailState,
    light: RoomLight,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = when {
        state.isJarFullPending -> R.string.habit_detail_seal
        state.isLocked -> R.string.habit_detail_upgrade
        else -> R.string.habit_detail_drop
    }
    // 병부터 아래를 통째로 올린 만큼 맨 아래 판이 길어진다 (2026-12-23). 낮은 화면은 올릴 벽이 없어 그대로 둔다
    val lift = if (LocalConfiguration.current.screenHeightDp >= LIFT_MIN_HEIGHT_DP) StageLift else 0.dp
    BoxWithConstraints(modifier = modifier) {
        val kind = ConsoleMetrics(maxWidth).kind
        val console = ImageBitmap.imageResource(kind.console)
        Box(modifier = Modifier.matchParentSize().litBy(light).consolePlinth(console, kind))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = PlinthSide, end = PlinthSide, top = 18.dp, bottom = 16.dp + lift),
        ) {
            if (state.isMissing) return@Column
            if (state.isLocked && !state.isJarFullPending) {
                Text(
                    text = stringResource(R.string.habit_detail_locked),
                    style = MaterialTheme.typography.bodySmall,
                    color = light.inkSoft(PaceInk),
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
                modifier = Modifier.fillMaxWidth().buttonWidth().nightEdge(light),
            )
        }
    }
}

@Preview(heightDp = 400)
@Composable
internal fun HabitSheetEmptyShelfPreview() {
    HabitTrackerTheme {
        HabitSheet(
            state = HabitDetailState(
                isLoading = false,
                title = "Morning stretch",
                subtitle = "Ten minutes to wake up",
                startDate = LocalDate.of(2026, 12, 2),
                today = LocalDate.of(2026, 12, 10),
                totalBeads = 53,
                todayBeads = 2,
            ),
            onIntent = {},
        )
    }
}

@Preview(heightDp = 400)
@Composable
internal fun HabitSheetPreview() {
    HabitTrackerTheme {
        HabitSheet(
            state = HabitDetailState(
                isLoading = false,
                title = "Read 10 pages",
                startDate = LocalDate.of(2026, 12, 2),
                today = LocalDate.of(2026, 12, 3),
                totalBeads = 186,
                todayBeads = 12,
            ),
            onIntent = {},
        )
    }
}

/** 담은 수가 한 자리·두 자리·세 자리일 때, 이름이 짧거나 아주 길 때 헤더 정렬이 깨지지 않는지 본다 (2026-12-15). */
@Preview(heightDp = 400)
@Composable
internal fun HabitSheetOneDigitPreview() = HeaderCase(title = "운동", totalBeads = 1)

@Preview(heightDp = 400)
@Composable
internal fun HabitSheetTwoDigitsPreview() = HeaderCase(title = "운동해", totalBeads = 86)

@Preview(heightDp = 400)
@Composable
internal fun HabitSheetThreeDigitsLongTitlePreview() =
    HeaderCase(title = "아침에 일어나자마자 가볍게 스트레칭하고 물 한 잔 마시기", totalBeads = 100)

@Composable
private fun HeaderCase(title: String, totalBeads: Int) {
    HabitTrackerTheme {
        HabitSheet(
            state = HabitDetailState(
                isLoading = false,
                title = title,
                startDate = LocalDate.parse("2026-12-02"),
                today = LocalDate.parse("2026-12-15"),
                totalBeads = totalBeads,
                todayBeads = 1,
            ),
            onIntent = {},
        )
    }
}

/** 콘솔 그림(폭 412dp) 안의 자리: 서랍 글의 옆·위 여백, 손잡이 쪽 누르는 자리의 폭, 그 글줄의 오른쪽 여백. */
private const val DRAWER_SIDE = 40f
private const val DRAWER_TEXT_TOP = 29f
private const val HANDLE_WIDTH = 168f
private const val HANDLE_TEXT_END = 88f

/** 벽에 적힌 숫자의 크기 (그림 dp). */
internal const val COUNT_SIZE = 80f
internal const val TOTAL_SIZE = 18f
private const val TOTAL_LINE = 1.4f
private const val TOTAL_GAP = 7f
private const val DIGIT = "0"
private val PlinthSide = 32.dp
private val StageLift = 20.dp
private const val LIFT_MIN_HEIGHT_DP = 700
private val PaceInk = Color(0xFF6A6058)
private val CountInk = Color(0xFF2B2926)
private val TotalInk = Color(0xFF6B5A49)
