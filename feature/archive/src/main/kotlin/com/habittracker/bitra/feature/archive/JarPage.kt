package com.habittracker.bitra.feature.archive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.NoThreadNotes
import com.habittracker.bitra.core.designsystem.component.THREAD_COLUMN
import com.habittracker.bitra.core.designsystem.component.ThreadNote
import com.habittracker.bitra.core.designsystem.component.ThreadRow
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import java.time.ZoneId

/** 돌 위의 병을 누르면 보관함 위에 겹쳐 열리는 [JarPage]. [ArchiveState.openKey] 로 열고 닫는다. */
@Composable
internal fun JarPageOverlay(
    state: ArchiveState,
    images: StoneImages,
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
    zone: ZoneId,
    onClose: () -> Unit,
    onOpenHabit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        PlasterWall(modifier = Modifier.matchParentSize())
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
            Box(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    JarOnLedge(
                        jar = jar,
                        images = images,
                        centre = side + minOf(screen, READING_WIDTH) * JAR_AT,
                        screenWidth = screen,
                    )
                    Column(modifier = Modifier.padding(start = side, end = side + NOTE_END)) {
                        JarTitle(jar = jar, period = rememberPeriod(jar, zone, withYear = true))
                        JarNotes(jar = jar, zone = zone)
                    }
                    Spacer(modifier = Modifier.height(PAGE_BOTTOM + bottomBar))
                }
                UnderHeader()
            }
        }
    }
}

/** 화면을 가로지르는 돌 위의 병. [centre] 는 병 가운데의 x 다. 그림자는 이 칸 아래로 넘쳐 글 뒤에 깔린다. */
@Composable
private fun JarOnLedge(
    jar: ArchivedJarUi,
    images: StoneImages,
    centre: Dp,
    screenWidth: Dp,
) {
    val ledge = ImageBitmap.imageResource(R.drawable.archive_ledge)
    // 돌 그림보다 넓은 화면에서는 돌을 통째로 키운다
    val grow = (screenWidth / LedgeWidth).coerceAtLeast(1f)
    val edge = JAR_TOP + LargeJarHeight * CLOSER
    Box(
        modifier = Modifier.fillMaxWidth().height(edge + LedgeThick * grow).drawBehind {
            val width = LedgeWidth.toPx() * grow
            drawArt(
                image = ledge,
                topLeft = Offset((size.width - width) / 2, (edge - LedgeAbove * grow).toPx()),
                width = width,
            )
        },
    ) {
        StandingJar(
            jar = jar,
            images = images,
            scale = CLOSER,
            modifier = Modifier.offset(x = centre - ShadowCentre * CLOSER, y = edge - ShadowEdge * CLOSER),
        )
    }
}

/** 이름과 몇 번째 병·알 수·기간. 돌에서 늘어진 실이 글 왼쪽을 지나간다. */
@Composable
private fun JarTitle(jar: ArchivedJarUi, period: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val x = THREAD_COLUMN.toPx() / 2
                drawLine(WallThread, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
            }
            .padding(start = THREAD_COLUMN, top = TITLE_TOP, bottom = TITLE_BOTTOM)
            .semantics(mergeDescendants = true) { heading() },
    ) {
        Text(
            text = jar.title,
            style = MaterialTheme.typography.headlineLarge,
        )
        WallNote(
            text = stringResource(R.string.archive_jar_number, jar.number, jar.capacity),
            modifier = Modifier.padding(top = 8.dp),
        )
        WallNote(text = period)
    }
}

@Composable
private fun JarNotes(jar: ArchivedJarUi, zone: ZoneId) {
    Column {
        if (jar.notes.isEmpty()) {
            ThreadRow(bead = null, first = false, last = true, color = WallThread) { NoThreadNotes() }
        }
        jar.notes.forEachIndexed { row, note ->
            ThreadRow(bead = note.color, first = false, last = row == jar.notes.lastIndex, color = WallThread) {
                ThreadNote(drop = note.drop, ordinal = note.ordinal, zone = zone)
            }
        }
    }
}

/** 목록보다 이만큼 가까이에서 본다. */
private const val CLOSER = 1.375f
private const val STEP_CLOSER_MILLIS = 420
private const val FROM_AFAR = 0.94f

private val READING_WIDTH = 520.dp

/** 병 가운데가 오는 자리: 글 기둥 폭에 대한 비율. */
private const val JAR_AT = 0.42f

/** 머리줄에서 병 입구까지. 코르크 마개가 이 안으로 올라온다. */
private val JAR_TOP = 28.dp

// 돌 그림 (760×290dp): 앞 윗모서리는 위에서 60dp, 돌 두께 58dp
private val LedgeWidth = 760.dp
private val LedgeAbove = 60.dp
private val LedgeThick = 58.dp

/** 이름은 돌 그림자가 끝난 아래에서 시작한다. */
private val TITLE_TOP = 88.dp
private val TITLE_BOTTOM = 52.dp
private val NOTE_END = 28.dp
private val PAGE_BOTTOM = 120.dp
