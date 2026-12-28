package com.habittracker.bitra.feature.archive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.NoThreadNotes
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.THREAD_COLUMN
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.ThreadNote
import com.habittracker.bitra.core.designsystem.component.ThreadRow
import com.habittracker.bitra.core.designsystem.component.drawNightHalo
import com.habittracker.bitra.core.designsystem.component.lampLit
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import java.time.ZoneId

/** 돌 위의 병을 누르면 보관함 위에 겹쳐 열리는 [JarPage]. [ArchiveState.openKey] 로 열고 닫는다. */
@Composable
internal fun JarPageOverlay(
    state: ArchiveState,
    images: StoneImages,
    light: RoomLight,
    onIntent: (ArchiveIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = state.openJar != null) { onIntent(ArchiveIntent.CloseJar) }
    AnimatedContent(
        targetState = state.openJar,
        contentKey = { it?.key },
        // 밀어 올리지 않는다. 벽은 그대로이고 병에 한 걸음 다가선 듯 천천히 커지며 나타난다
        transitionSpec = {
            val closer = tween<Float>(STEP_CLOSER_MILLIS, easing = BitraMotion.Emphasized)
            (fadeIn(tween(STEP_CLOSER_MILLIS)) + scaleIn(closer, initialScale = FROM_AFAR))
                .togetherWith(fadeOut(BitraMotion.screenFade()))
        },
        label = "jarPage",
        modifier = modifier.fillMaxSize(),
    ) { jar ->
        if (jar != null) {
            JarPage(
                jar = jar,
                images = images,
                light = light,
                zone = state.zone,
                onClose = { onIntent(ArchiveIntent.CloseJar) },
                onOpenHabit = { onIntent(ArchiveIntent.OpenHabit(jar.habitId)) },
                // 아래 보관함이 눌리지 않게 빈 곳의 누름을 받아 둔다
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            )
        }
    }
}

/**
 * 병 하나를 크게 보는 화면 (2026-12-27): 돌 위에 병이 서고, 돌에서 늘어진 실 한 가닥에 메모를 남긴 구슬이 담은 순서대로 꿰여 있다.
 * 읽기만 한다 (고치기는 기록 화면). 나중에 이 병의 메모로 만든 실물 상품을 주문하는 길이 메모 아래에 들어온다.
 */
@Composable
internal fun JarPage(
    jar: ArchivedJarUi,
    images: StoneImages,
    light: RoomLight,
    zone: ZoneId,
    onClose: () -> Unit,
    onOpenHabit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        PlasterWall(light = light, modifier = Modifier.matchParentSize())
        // 넓은 화면에서는 글이 한 줄로 길어지지 않게 가운데 기둥에 둔다
        val screen = maxWidth
        val side = ((screen - READING_WIDTH) / 2).coerceAtLeast(0.dp)
        val bottomBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
        ) {
            BitraScreenHeader(
                backDescription = stringResource(R.string.archive_back),
                onBack = onClose,
                actions = {
                    BitraTextButton(text = stringResource(R.string.archive_open_habit), onClick = onOpenHabit)
                },
            )
            Column(modifier = Modifier.weight(1f).mistyTop().verticalScroll(rememberScrollState())) {
                JarOnLedge(
                    jar = jar,
                    images = images,
                    light = light,
                    side = side,
                    screenWidth = screen,
                    period = rememberPeriod(jar, zone),
                )
                JarNotes(
                    jar = jar,
                    zone = zone,
                    thread = wallThread(light),
                    modifier = Modifier.padding(start = side, end = side + NOTE_END),
                )
                Spacer(modifier = Modifier.height(PAGE_BOTTOM + bottomBar))
            }
        }
    }
}

/** 화면을 가로지르는 돌 위의 병과, 그 오른쪽 벽에 적은 이름. 돌 그림자는 이 칸 아래로 넘쳐 실 뒤에 깔린다. */
@Composable
private fun JarOnLedge(
    jar: ArchivedJarUi,
    images: StoneImages,
    light: RoomLight,
    /** 글 기둥이 시작하는 x. */
    side: Dp,
    screenWidth: Dp,
    period: String,
) {
    val ledge = ImageBitmap.imageResource(R.drawable.archive_ledge)
    // 줄인 돌 그림보다 넓은 화면에서는 화면 폭까지 키운다
    val stone = maxOf(LEDGE_SCALE, screenWidth / LedgeWidth)
    val edge = JAR_TOP + LargeJarHeight * JAR_SCALE
    val centre = side + JAR_CENTRE
    Box(modifier = Modifier.fillMaxWidth().height(edge + LedgeThick * stone)) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                // 밤에는 병 뒤의 벽과 돌에 등 하나의 빛이 닿는다 (2026-12-28)
                .drawBehind {
                    translate(left = centre.toPx() - size.width / 2f) {
                        drawNightHalo(edge.toPx(), (LargeJarHeight * JAR_SCALE).toPx(), light.darkness)
                    }
                }
                .lampLit(light, bleed = LedgeShadow) { Lamp(Offset(centre.toPx(), edge.toPx()), LedgeLamp.toPx()) }
                .drawBehind {
                    val width = (LedgeWidth * stone).toPx()
                    drawArt(
                        image = ledge,
                        topLeft = Offset((size.width - width) / 2, (edge - LedgeAbove * stone).toPx()),
                        width = width,
                    )
                },
        )
        StandingJar(
            jar = jar,
            images = images,
            light = light,
            scale = JAR_SCALE,
            modifier = Modifier.offset(x = centre - ShadowCentre * JAR_SCALE, y = edge - ShadowEdge * JAR_SCALE),
        )
        JarTitle(
            jar = jar,
            period = period,
            modifier = Modifier
                .padding(start = centre + TITLE_GAP, end = SIDE_PADDING)
                .height(edge - TITLE_LIFT)
                .wrapContentHeight(Alignment.Bottom),
        )
    }
}

/** 이름과 몇 번째 병·알 수·기간. */
@Composable
private fun JarTitle(jar: ArchivedJarUi, period: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.semantics(mergeDescendants = true) { heading() }) {
        Text(
            text = jar.title,
            style = MaterialTheme.typography.headlineMedium,
            maxLines = TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        WallNote(
            text = stringResource(R.string.archive_jar_number, jar.number, jar.capacity),
            modifier = Modifier.padding(top = 6.dp),
        )
        WallNote(text = period)
    }
}

/** 돌에서 늘어진 실에 메모를 남긴 구슬이 담은 순서대로 꿰여 있다. */
@Composable
private fun JarNotes(jar: ArchivedJarUi, zone: ZoneId, thread: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        // 돌 그림자를 지나는 실. 첫 메모는 그림자가 끝난 아래에서 시작한다
        Canvas(modifier = Modifier.width(THREAD_COLUMN).height(THREAD_TOP)) {
            drawLine(thread, Offset(center.x, 0f), Offset(center.x, size.height), strokeWidth = 1.dp.toPx())
        }
        if (jar.notes.isEmpty()) {
            ThreadRow(bead = null, first = false, last = true, color = thread) { NoThreadNotes() }
        }
        jar.notes.forEachIndexed { row, note ->
            ThreadRow(bead = note.color, first = false, last = row == jar.notes.lastIndex, color = thread) {
                ThreadNote(drop = note.drop, ordinal = note.ordinal, zone = zone)
            }
        }
    }
}

/** 병 그림자를 렌더링한 크기([LargeJarHeight])에 대한 배율: 100알 병이 150dp 다. */
private const val JAR_SCALE = 0.765f
private const val STEP_CLOSER_MILLIS = 360
private const val FROM_AFAR = 0.96f

private val READING_WIDTH = 520.dp

/** 글 기둥의 시작에서 병 가운데까지. */
private val JAR_CENTRE = 92.dp

/** 머리줄에서 병 입구까지. 코르크 마개가 이 안으로 올라온다. */
private val JAR_TOP = 26.dp

// 돌 그림 (760×290dp): 앞 윗모서리는 위에서 60dp, 돌 두께 58dp
private val LedgeWidth = 760.dp
private val LedgeAbove = 60.dp
private val LedgeThick = 58.dp
private const val LEDGE_SCALE = 0.6f

/** 돌 위의 등이 닿는 거리. */
private val LedgeLamp = 260.dp

/** 돌 그림자가 돌 아래로 넘치는 길이. */
private val LedgeShadow = 120.dp

/** 병 가운데에서 이름까지, 돌 앞 모서리에서 글 아래 끝까지. 병 그림자를 비켜 적는다. */
private val TITLE_GAP = 84.dp
private val TITLE_LIFT = 22.dp
private const val TITLE_LINES = 3

private val THREAD_TOP = 86.dp
private val NOTE_END = 28.dp
private val PAGE_BOTTOM = 120.dp
