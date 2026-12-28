package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.DiaryCover
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.paperLit
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate

/**
 * 펼친 폴드·태블릿의 다이어리 (2026-12-26 사용자 지적 "펼치면 빈 곳이 많고 공책이 작다"): 노트가 두 쪽으로 펼쳐져 화면을 채우고,
 * 책등이 접히는 자리에 온다. 왼쪽 쪽에는 달력과 이 달에 쓴 글, 오른쪽 쪽에는 고른 날의 글이 있다.
 * 폰의 탁상 달력은 폭이 정해진 물건이라 넓은 화면에서 작게 떠 보여 쓰지 않는다.
 */
@Composable
internal fun DiarySpread(
    state: DiaryListState,
    today: LocalDate,
    selected: LocalDate,
    light: RoomLight,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        OpenBook(
            cover = DiaryCover.of(state.bookYear ?: today.year),
            modifier = Modifier.weight(1f).padding(top = SpreadTop).paperLit(light) { Lamp(center, size.maxDimension) },
            left = { MonthPage(state = state, onIntent = onIntent) },
            right = {
                Column(
                    modifier = Modifier.fillMaxSize().clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = state.canOpenSelected,
                        onClick = { onIntent(DiaryListIntent.OpenSelected) },
                    ),
                ) {
                    PageDate(date = selected)
                    SelectedPreview(state = state, modifier = Modifier.weight(1f))
                }
            },
        )
        if (state.canOpenSelected) OpenButton(state = state, onIntent = onIntent)
    }
}

/** 두 쪽이 다 보이는 노트. 두 쪽의 글줄은 같은 높이의 줄 위에 놓이고, 왼쪽 쪽은 달력 아래부터 줄이 있다. */
@Composable
private fun OpenBook(
    cover: DiaryCover,
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val image = ImageBitmap.imageResource(R.drawable.diary_book_spread)
    val cloth = ImageBitmap.imageResource(R.drawable.diary_book_spread_cloth)
    val dye = remember(cover) { ColorFilter.tint(cover.cloth, BlendMode.Modulate) }
    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = modifier.fillMaxWidth()) {
        val width = minOf(maxWidth, SpreadMaxWidth)
        val unit = width / SpreadWidth
        Row(
            modifier = Modifier
                .width(width)
                .fillMaxHeight()
                .drawBehind {
                    drawPage(image, end = SPREAD_END)
                    drawPage(cloth, dye, end = SPREAD_END)
                    drawSpreadRules(unit)
                }
                .padding(top = PageTop * unit, bottom = PageBottom * unit),
        ) {
            // 종이 끝에서 안쪽으로, 책등에서 바깥으로 여백을 둔다
            val outer = (SpreadWidth / 2 - PageReach) * unit + PageOuter
            Box(modifier = Modifier.weight(1f).padding(start = outer, end = PageInner)) { left() }
            Box(modifier = Modifier.weight(1f).padding(start = PageInner, end = outer)) { right() }
        }
    }
}

private fun DrawScope.drawSpreadRules(unit: Float) {
    val line = PageText.lineHeight.toPx()
    val reach = PageReach.toPx() * unit
    val last = size.height - PageBottom.toPx() * unit
    val top = PageTop.toPx() * unit
    var index = 0
    while (top + line * (index + RULE_IN_LINE) < last) {
        val y = top + line * (index + RULE_IN_LINE)
        drawPageRule(y, center.x, reach, PAGE_CM)
        if (index >= CALENDAR_LINES) drawPageRule(y, center.x, -reach, PAGE_CM)
        index++
    }
}

/** 왼쪽 쪽: 이 달의 달력, 그 아래 줄에 이 달에 쓴 글. 줄에 들어가는 만큼만 보이고 나머지는 "모아보기"에 있다. */
@Composable
private fun MonthPage(state: DiaryListState, onIntent: (DiaryListIntent) -> Unit) {
    val month = state.month ?: return
    val line = with(LocalDensity.current) { PageText.lineHeight.toDp() }
    val written = remember(state.entries, month) { state.monthEntries }
    Column {
        MonthGrid(
            month = month,
            state = state,
            onIntent = onIntent,
            modifier = Modifier.height(line * CALENDAR_LINES),
            dayHeight = SpreadDayHeight,
        )
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val room = (maxHeight / (line * LINES_PER_ENTRY)).toInt()
            Column {
                if (written.isEmpty() && room > 0) {
                    Text(text = stringResource(R.string.diary_month_empty), style = PageText, color = PressSoft)
                }
                written.take(room).forEach { entry ->
                    EntryLine(
                        entry = entry,
                        line = line,
                        isSelected = entry.date == state.selected,
                        onClick = { onIntent(DiaryListIntent.SelectDate(entry.date)) },
                    )
                }
            }
        }
    }
}

/** 글 한 편: 첫 줄에 날짜, 둘째 줄에 글의 앞부분. 누르면 달력에서 그날을 고른 것과 같다. 고른 날에는 구슬이 놓인다. */
@Composable
private fun EntryLine(entry: DiaryEntry, line: Dp, isSelected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(line * LINES_PER_ENTRY)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { selected = isSelected },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(line)) {
            if (isSelected) BeadDot(BeadColor.WOOD, size = EntryBead, modifier = Modifier.padding(end = EntryBeadGap))
            Text(text = shortDate(entry.date), style = PageText.copy(fontSize = EntryDateSize), color = PressSoft)
        }
        Text(
            text = remember(entry.body) { entry.body.lineSequence().first(String::isNotBlank) },
            style = PageText,
            color = PressInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// 그림에서 잰 치수. `scripts/diary/render_diary_desk.py` 의 spread 가 출력하는 값과 같다. 책등은 가운데다.
private val SpreadWidth = 760.dp

/** 태블릿에서도 그림을 이보다 크게 늘이지 않는다. */
private val SpreadMaxWidth = 920.dp

/** 그대로 두는 위·아래 끝의 높이 = 그림 폭의 12% (90dp). */
private const val SPREAD_END = 0.12f

/** 뒤로 가기와 모아보기가 놓이는 높이. */
private val SpreadTop = 52.dp
private val PageOuter = 20.dp
private val PageInner = 34.dp

/** 왼쪽 쪽에서 달력이 차지하는 글줄 수. 여섯 주가 되는 달도 들어간다. */
private const val CALENDAR_LINES = 11
private const val LINES_PER_ENTRY = 2
private val SpreadDayHeight = 34.dp
private val EntryBead = 7.dp
private val EntryBeadGap = 6.dp
private val EntryDateSize = 12.textDp
