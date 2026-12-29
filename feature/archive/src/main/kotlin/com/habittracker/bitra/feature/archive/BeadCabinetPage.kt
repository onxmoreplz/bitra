package com.habittracker.bitra.feature.archive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.RoomInk
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.jarscene.beadName
import com.habittracker.bitra.core.jarscene.dayName
import com.habittracker.bitra.core.model.DayPart
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 바로 여는 장식장. 뒤로 가면 보관함이 아니라 온 곳으로 돌아간다. */
@Composable
internal fun BeadCabinetRoute(
    onBack: () -> Unit,
    dayPart: DayPart?,
    modifier: Modifier = Modifier,
    viewModel: ArchiveViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val light = rememberCloseUpLight(dayPart)
    Box(modifier = modifier.fillMaxSize()) {
        PlasterWall(light = light, modifier = Modifier.matchParentSize())
        state.cabinet?.let { cabinet ->
            RoomInk(light) {
                BeadCabinetPage(
                    cabinet = cabinet,
                    light = light,
                    onIntent = { if (it == ArchiveIntent.CloseBeadCabinet) onBack() else viewModel.onIntent(it) },
                )
            }
        }
    }
    NightSystemBars(night = dayPart == DayPart.NIGHT)
}

/** 보관함 목록에 걸린 작은 장식장과 그 옆의 이름. 누르면 가까이 다가간다. */
@Composable
internal fun BeadCabinetCorner(
    cabinet: BeadCabinet,
    light: RoomLight,
    screenWidth: Dp,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.archive_beads_open)
    val width = (screenWidth * CORNER_SHARE).coerceIn(NarrowCorner, WideCorner)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = label,
                role = Role.Button,
                onClick = onOpen,
            )
            .padding(start = CornerStart),
    ) {
        BeadCabinetView(cabinet = cabinet, light = light, width = width)
        Column(modifier = Modifier.weight(1f)) {
            GroupHeading(
                title = stringResource(R.string.archive_beads),
                detail = stringResource(
                    R.string.archive_beads_count, cabinet.year, cabinet.earnedCount, cabinet.slots.size,
                ),
            )
            val shown = cabinet.shown
            Column(modifier = Modifier.padding(start = SIDE_PADDING, top = 20.dp, end = 12.dp)) {
                WallNote(text = shownStatus(cabinet))
                Text(
                    text = stringResource(shown.day.bead.beadName),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** 장식장을 누르면 보관함 위에 겹쳐 열리는 [BeadCabinetPage]. */
@Composable
internal fun BeadCabinetOverlay(
    cabinet: BeadCabinet?,
    light: RoomLight,
    onIntent: (ArchiveIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOpen = cabinet?.isOpen == true
    BackHandler(enabled = isOpen) { onIntent(ArchiveIntent.CloseBeadCabinet) }
    AnimatedVisibility(
        visible = isOpen,
        // 병을 볼 때처럼 장식장에 한 걸음 다가선 듯 천천히 커진다
        enter = fadeIn(tween(CLOSER_MILLIS)) +
            scaleIn(tween(CLOSER_MILLIS, easing = BitraMotion.Emphasized), initialScale = AFAR),
        exit = fadeOut(BitraMotion.screenFade()),
        modifier = modifier.fillMaxSize(),
    ) {
        if (cabinet != null) {
            BeadCabinetPage(
                cabinet = cabinet,
                light = light,
                onIntent = onIntent,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            )
        }
    }
}

/** 장식장 앞에 선 화면: 해와 받은 수, 다음에 올(또는 고른) 구슬의 이름, 그 아래 한 해의 구슬이 모두 든 장. */
@Composable
internal fun BeadCabinetPage(
    cabinet: BeadCabinet,
    light: RoomLight,
    onIntent: (ArchiveIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        PlasterWall(light = light, modifier = Modifier.matchParentSize())
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            ),
        ) {
            BitraScreenHeader(
                backDescription = stringResource(R.string.archive_back),
                onBack = { onIntent(ArchiveIntent.CloseBeadCabinet) },
                title = stringResource(R.string.archive_beads),
            )
            BoxWithConstraints(modifier = Modifier.weight(1f).clipToBounds().mistyTop()) {
                val width = min(maxWidth, WidestCabinet)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom).asPaddingValues()),
                ) {
                    CabinetCaption(
                        cabinet = cabinet,
                        onShowYear = { onIntent(ArchiveIntent.ShowBeadYear(it)) },
                        modifier = Modifier.padding(horizontal = SIDE_PADDING).padding(top = 14.dp, bottom = 6.dp),
                    )
                    BeadCabinetView(
                        cabinet = cabinet,
                        light = light,
                        width = width,
                        onChoose = { onIntent(ArchiveIntent.ChooseBead(it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CabinetCaption(cabinet: BeadCabinet, onShowYear: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shown = cabinet.shown
    Row(verticalAlignment = Alignment.Bottom, modifier = modifier.fillMaxWidth()) {
        Column {
            Text(
                text = stringResource(
                    R.string.archive_beads_progress, cabinet.earnedCount, cabinet.slots.size,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            YearTurner(cabinet = cabinet, onShowYear = onShowYear)
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
            WallNote(text = shownStatus(cabinet))
            Text(
                text = stringResource(shown.day.bead.beadName),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.End,
                modifier = Modifier.padding(top = 2.dp),
            )
            WallNote(
                text = stringResource(
                    R.string.archive_beads_on,
                    rememberDateFormat(DAY_SKELETON).format(shown.day.date),
                    stringResource(shown.day.bead.dayName),
                ),
            )
        }
    }
}

/** 큰 해와, 다른 해가 있을 때만 그 옆의 꺾쇠. */
@Composable
private fun YearTurner(cabinet: BeadCabinet, onShowYear: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = cabinet.year.toString(), style = MaterialTheme.typography.displaySmall)
        if (cabinet.hasEarlierYear || cabinet.hasLaterYear) {
            BitraIconButton(
                icon = BitraIcon.Back,
                contentDescription = stringResource(R.string.archive_beads_earlier),
                onClick = { onShowYear(cabinet.year - 1) },
                enabled = cabinet.hasEarlierYear,
            )
            BitraIconButton(
                icon = BitraIcon.Forward,
                contentDescription = stringResource(R.string.archive_beads_later),
                onClick = { onShowYear(cabinet.year + 1) },
                enabled = cabinet.hasLaterYear,
            )
        }
    }
}

/** 이름 위의 작은 글: 고르지 않았으면 "다음 구슬 · 3일 남았어요". */
@Composable
private fun shownStatus(cabinet: BeadCabinet): String {
    val shown = cabinet.shown
    val status = slotStatus(shown, cabinet.today)
    val isNext = cabinet.chosen == null && shown.day.date > cabinet.today
    return if (isNext) stringResource(R.string.archive_beads_next) + " · " + status else status
}

@Composable
internal fun slotStatus(slot: BeadSlot, today: LocalDate): String {
    val left = ChronoUnit.DAYS.between(today, slot.day.date).toInt()
    return when {
        slot.isEarned -> stringResource(R.string.archive_beads_earned)
        left == 0 -> stringResource(R.string.archive_beads_today)
        left < 0 -> stringResource(R.string.archive_beads_missed)
        else -> pluralStringResource(R.plurals.archive_beads_days_left, left, left)
    }
}

/** 목록에 걸린 작은 장의 너비. */
private const val CORNER_SHARE = 0.52f
private val NarrowCorner = 160.dp
private val WideCorner = 250.dp
private val CornerStart = 4.dp

/** 넓은 화면에서도 장이 이보다 커지지 않는다. */
private val WidestCabinet = 480.dp

private const val CLOSER_MILLIS = 420
private const val AFAR = 0.94f
