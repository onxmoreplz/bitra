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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.RoomInk
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.beadName
import com.habittracker.bitra.core.jarscene.dayName
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.EventBead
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
            RoomInk(light, daySoft = PlasterSoft) {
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

/** 장식장 앞에 선 화면: 다음에 올(또는 고른) 구슬의 이름과 받은 수, 그 아래 해를 새긴 장에 한 해의 구슬이 모두 있다. */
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
                        onEditBirthday = { onIntent(ArchiveIntent.AskBirthday) },
                        modifier = Modifier.padding(horizontal = SIDE_PADDING).padding(top = 14.dp, bottom = 6.dp),
                    )
                    Box {
                        BeadCabinetView(cabinet = cabinet, light = light, width = width, onIntent = onIntent)
                        CabinetCrown(
                            cabinet = cabinet,
                            scale = width / BeadCabinetArt.Page.picture.width.dp,
                            onShowYear = { onIntent(ArchiveIntent.ShowBeadYear(it)) },
                        )
                    }
                }
            }
        }
        if (cabinet.isAskingBirthday) BirthdaySheet(birthday = cabinet.birthday, onIntent = onIntent)
    }
}

/** 장 위의 글: 왼쪽에 다음에 올(또는 고른) 구슬, 오른쪽에 받은 수. 생일 구슬을 골랐으면 생일을 고칠 수 있다. */
@Composable
private fun CabinetCaption(cabinet: BeadCabinet, onEditBirthday: () -> Unit, modifier: Modifier = Modifier) {
    val shown = cabinet.shown
    Row(verticalAlignment = Alignment.Bottom, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            WallNote(text = shownStatus(cabinet))
            Text(
                text = stringResource(shown.day.bead.beadName),
                style = MaterialTheme.typography.titleLarge,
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
        if (cabinet.chosen == EventBead.BIRTHDAY) {
            BitraTextButton(text = stringResource(R.string.archive_birthday_edit), onClick = onEditBirthday)
        } else {
            WallNote(
                text = stringResource(R.string.archive_beads_progress, cabinet.earnedCount, cabinet.slots.size),
            )
        }
    }
}

/** 장 맨 위 이름판에 새긴 해 (2026-12-31 사용자 요청). 다른 해가 있으면 양 끝의 꺾쇠로 넘긴다. */
@Composable
private fun CabinetCrown(
    cabinet: BeadCabinet,
    scale: Float,
    onShowYear: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val crown = BeadCabinetArt.Page.crown
    val groove = EngravedEdge.now
    val drop = with(LocalDensity.current) { ENGRAVED_DROP.toPx() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .offset(crown.left.dp * scale, crown.top.dp * scale)
            .size(crown.width.dp * scale, crown.height.dp * scale),
    ) {
        Text(
            text = cabinet.year.toString(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = YearText,
                lineHeight = YearText,
                letterSpacing = YearSpacing,
                // 파인 글자의 아래쪽 모서리에 빛이 걸린다
                shadow = Shadow(color = groove, offset = Offset(0f, drop), blurRadius = 0f),
            ),
            color = Engraved.now,
            modifier = Modifier.semantics { heading() },
        )
        if (cabinet.hasEarlierYear) {
            BitraIconButton(
                icon = BitraIcon.Back,
                contentDescription = stringResource(R.string.archive_beads_earlier),
                onClick = { onShowYear(cabinet.year - 1) },
                tint = Engraved.now,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = CrownSide),
            )
        }
        if (cabinet.hasLaterYear) {
            BitraIconButton(
                icon = BitraIcon.Forward,
                contentDescription = stringResource(R.string.archive_beads_later),
                onClick = { onShowYear(cabinet.year + 1) },
                tint = Engraved.now,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = CrownSide),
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

/** 넓은 화면에서도 장이 이보다 커지지 않는다. */
private val WidestCabinet = 480.dp

private const val CLOSER_MILLIS = 420
private const val AFAR = 0.94f

private val CrownSide = 6.dp
private val YearText = 22.textDp
private val YearSpacing = 3.textDp
private val ENGRAVED_DROP = 1.dp

/** 새긴 글자 아래 모서리의 밝은 선. */
private val EngravedEdge = DayNight(day = Color(0x99FFF3DC), night = Color(0x66000000))
