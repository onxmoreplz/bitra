package com.habittracker.bitra.feature.archive

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.shelfSlotsPerRow
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.WallBackdrop
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.SettledPile
import com.habittracker.bitra.core.jarscene.cachedSettledPile
import com.habittracker.bitra.core.jarscene.settledPile
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun ArchiveRoute(
    onBack: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onOpenDiary: (year: Int) -> Unit,
    viewModel: ArchiveViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // 100알 병은 미리 쌓은 더미를 나눠 쓴다 (메인 화면 선반과 같다). 준비되기 전에는 병을 그리지 않는다
    val pile by produceState(initialValue = cachedSettledPile(SETTLED_CAPACITY)) {
        value = settledPile(SETTLED_CAPACITY)
    }
    val currentOnOpenHabit by rememberUpdatedState(onOpenHabit)
    val currentOnOpenDiary by rememberUpdatedState(onOpenDiary)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is ArchiveSideEffect.NavigateToHabit -> currentOnOpenHabit(effect.habitId)
                is ArchiveSideEffect.NavigateToDiary -> currentOnOpenDiary(effect.year)
            }
        }
    }
    ArchiveScreen(state = state, pile = pile, onIntent = viewModel::onIntent, onBack = onBack)
}

/** 보관함 (2026-12-17): 메인 화면과 같은 벽 선반에 지난해 다이어리와 봉인한 병이 3개씩 놓인다. 누르면 그해 다이어리나 그 습관을 연다. */
@Composable
internal fun ArchiveScreen(
    state: ArchiveState,
    pile: SettledPile?,
    onIntent: (ArchiveIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        WallBackdrop(modifier = Modifier.matchParentSize(), bright = true)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ),
        ) {
            ArchiveTopBar(onBack = onBack)
            when {
                state.isLoading -> Unit
                state.isEmpty -> EmptyArchive()
                else -> ShelfList(state = state, pile = pile, onIntent = onIntent)
            }
        }
    }
}

@Composable
private fun ArchiveTopBar(onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(TOP_BAR_HEIGHT).padding(horizontal = TOP_BAR_PADDING)) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.archive_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
            text = stringResource(R.string.archive_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun EmptyArchive() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(horizontal = EMPTY_PADDING),
    ) {
        Text(
            text = stringResource(R.string.archive_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.archive_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = EMPTY_GAP),
        )
    }
}

@Composable
private fun ShelfList(state: ArchiveState, pile: SettledPile?, onIntent: (ArchiveIntent) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormats = remember(locale) { RangeFormats.of(locale) }
    // 선반 한 줄의 병 수는 화면 폭에 따라 다르다(넓은 단말기는 5개). 줄을 화면에서 다시 나눈다 (2026-12-21)
    val slots = shelfSlotsPerRow()
    val shelves = remember(state.shelves, slots) {
        state.shelves.flatMap { it.jars }.chunked(slots).map { row ->
            ArchiveShelf(key = "row-${row.first().habitId}-${row.first().number}", jars = row)
        }
    }
    val diaryRows = remember(state.diaries, slots) { state.diaries.chunked(slots).map(::DiaryRow) }
    val bottomBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        contentPadding = PaddingValues(bottom = LIST_BOTTOM_PADDING + bottomBar),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 지난해 다이어리가 맨 위다. 한 해가 병 하나보다 큰 기록이고, 해마다 한 권이라 줄이 거의 늘지 않는다
        if (state.diaries.isNotEmpty()) {
            item(key = "diaries") {
                ShelfSummary(pluralStringResource(R.plurals.archive_diaries, state.diaries.size, state.diaries.size))
            }
            items(diaryRows, key = { row -> "diary-${row.diaries.first().year}" }) { row ->
                DiaryShelf(row = row, slots = slots, onOpen = { onIntent(ArchiveIntent.OpenDiary(it)) })
            }
        }
        if (state.jarCount > 0) {
            item(key = "jars") {
                ShelfSummary(
                    text = pluralStringResource(R.plurals.archive_summary, state.jarCount, state.jarCount),
                    modifier = Modifier.padding(top = if (state.diaries.isEmpty()) 0.dp else GROUP_GAP),
                )
            }
        }
        itemsIndexed(shelves, key = { _, shelf -> shelf.key }) { index, shelf ->
            ShelfWithCaptions(
                shelf = shelf,
                grain = diaryRows.size + index,
                slots = slots,
                pile = pile,
                zone = state.zone,
                dateFormats = dateFormats,
                onOpen = { habitId -> onIntent(ArchiveIntent.OpenJar(habitId)) },
            )
        }
    }
}

/** 선반 한 줄과, 그 아래 벽에 적은 병마다의 이름·기간. */
@Composable
private fun ShelfWithCaptions(
    shelf: ArchiveShelf,
    grain: Int,
    slots: Int,
    pile: SettledPile?,
    zone: ZoneId,
    dateFormats: RangeFormats,
    onOpen: (String) -> Unit,
) {
    val empty = slots - shelf.jars.size
    Column(modifier = Modifier.padding(bottom = SHELF_GAP)) {
        WallShelf(grain = grain) {
            shelf.jars.forEach { jar ->
                Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.weight(1f)) {
                    JarArt(jar = jar, pile = pile)
                }
            }
            repeat(empty) { Spacer(modifier = Modifier.weight(1f)) }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = CAPTION_SIDE, vertical = CAPTION_TOP)) {
            shelf.jars.forEach { jar ->
                JarCaption(
                    jar = jar,
                    range = rangeText(jar, zone, dateFormats.short),
                    spokenRange = rangeText(jar, zone, dateFormats.spoken),
                    onClick = { onOpen(jar.habitId) },
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(empty) { Spacer(modifier = Modifier.weight(1f)) }
        }
    }
}

/** 봉인한 병 그림. 선반 병과 같은 크기이고 코르크 마개를 닫았다. */
@Composable
private fun JarArt(jar: ArchivedJarUi, pile: SettledPile?) {
    val width = JAR_WIDTH * JarSceneLayout.jarScale(jar.capacity)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.width(width).height(jarVisible(width)),
    ) {
        // 100알 병은 미리 쌓아 둔 더미가 준비된 뒤에 그린다. 준비 전에 그리면 구슬이 하나씩 떨어지며 생긴다
        if (jar.capacity != SETTLED_CAPACITY || pile != null) {
            JarStill(
                beadCount = jar.capacity,
                beadStyle = jar.beadStyle,
                capacity = jar.capacity,
                sealed = true,
                pile = pile.takeIf { jar.capacity == SETTLED_CAPACITY },
                modifier = Modifier
                    .wrapContentSize(Alignment.TopCenter, unbounded = true)
                    .width(width)
                    .offset(y = -width * JAR_RISE),
            )
        }
    }
}

@Composable
private fun JarCaption(
    jar: ArchivedJarUi,
    range: String,
    spokenRange: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.archive_jar_description, jar.title, jar.number, spokenRange)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClickLabel = stringResource(R.string.archive_jar_open), role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = CAPTION_INNER),
    ) {
        Text(
            text = jar.title,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = range,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            // 글자 크기를 크게 쓰는 기기에서도 날짜가 잘리지 않게 줄 수를 막지 않는다
        )
    }
}

/** "10/2 ~ 1/9", 하루에 다 채웠으면 그날 하나만. */
@Composable
private fun rangeText(jar: ArchivedJarUi, zone: ZoneId, dateFormat: DateTimeFormatter): String {
    val first = dateFormat.format(jar.firstAt.atZone(zone))
    val last = dateFormat.format(jar.lastAt.atZone(zone))
    return if (first == last) first else stringResource(R.string.archive_range, first, last)
}

/** 화면에는 짧은 날짜("12/6"), 화면 읽기에는 풀어 쓴 날짜("12월 6일")를 쓴다 (2026-12-22, 긴 기간이 잘리던 것을 고침). */
private data class RangeFormats(val short: DateTimeFormatter, val spoken: DateTimeFormatter) {
    companion object {
        fun of(locale: Locale): RangeFormats {
            // 한국어 기본 짧은 형식은 "12. 6." 이라 "12/6" 으로 정한다. 다른 언어는 월·일 순서가 달라 기기 형식을 따른다
            val short = if (locale.language == Locale.KOREAN.language) KOREAN_SHORT else pattern(locale, SHORT_SKELETON)
            return RangeFormats(
                short = DateTimeFormatter.ofPattern(short, locale),
                spoken = DateTimeFormatter.ofPattern(pattern(locale, SPOKEN_SKELETON), locale),
            )
        }

        private fun pattern(locale: Locale, skeleton: String) = DateFormat.getBestDateTimePattern(locale, skeleton)
    }
}

private const val SETTLED_CAPACITY = 100
private const val KOREAN_SHORT = "M/d"
private const val SHORT_SKELETON = "Md"
private const val SPOKEN_SKELETON = "MMMd"
private val TOP_BAR_HEIGHT = 56.dp
private val TOP_BAR_PADDING = 12.dp
internal val SIDE_PADDING = 24.dp
internal val SUMMARY_GAP = 12.dp
internal val SHELF_GAP = 8.dp

/** 다이어리 선반과 그 아래 병 묶음 사이를 더 띄우는 거리. */
private val GROUP_GAP = 14.dp
private val LIST_BOTTOM_PADDING = 32.dp
internal val CAPTION_SIDE = 26.dp
internal val CAPTION_TOP = 6.dp
internal val CAPTION_INNER = 4.dp
private val EMPTY_PADDING = 40.dp
private val EMPTY_GAP = 8.dp

/** 메인 화면 선반 병과 같은 크기 (그림 가로 104dp, 가로:세로 = 220:300). */
private val JAR_WIDTH = 104.dp
private const val JAR_ASPECT = 300f / 220f
private const val JAR_RISE = JAR_ASPECT * (JarSceneLayout.FLOOR_FRACTION - JarSceneLayout.JAR_HEIGHT_FRACTION)
private val JAR_FOOT = 4.dp

private fun jarVisible(width: Dp): Dp = width * JAR_ASPECT * JarSceneLayout.JAR_HEIGHT_FRACTION + JAR_FOOT
