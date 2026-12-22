package com.habittracker.bitra.feature.calendar

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import com.habittracker.bitra.core.designsystem.component.drawCentered
import com.habittracker.bitra.core.designsystem.component.drawPickedArea
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 달력 칸 하나: 위쪽에 나무 못, 그 아래에 날짜.
 * - 일정이 있는 날: 못에 가죽끈으로 건 흰 나무 조각 위의 숫자.
 * - 일정이 없는 날: 빈 못과 판에 새긴 숫자만.
 * 오늘은 숫자 둘레에 새긴 가는 고리, 고른 날은 칸 뒤에 옅은 그림자색 바탕. 지난 날도 앞으로 올 날도 모두 누를 수 있다.
 */
@Composable
internal fun DayTag(
    day: LocalDate,
    art: TagArt,
    schedules: Int,
    isToday: Boolean,
    selected: Boolean,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hung = schedules > 0
    val description = dayDescription(day, schedules, isToday)
    Box(
        modifier = modifier
            // 바탕은 판 위에 깔리는 것이라 옆 칸의 조각 그림자보다 아래에 둔다
            .zIndex(if (selected) -1f else 0f)
            .drawBehind {
                if (selected) drawPickedArea(PICKED_CORNER.toPx())
                if (hung) drawInCell(art.shadow)
                drawInCell(if (hung) art.tag(day) else art.peg)
                if (isToday) drawTodayRing()
            }
            .clickable(role = Role.Button) { onSelect(day) }
            .semantics {
                contentDescription = description
                this.selected = selected
            },
    ) {
        // 아래에 붙인 이 상자의 가운데가 조각의 가운데다
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().aspectRatio(NUMBER_BOX_ASPECT),
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = NUMBER_SIZE,
                    shadow = if (hung) null else EngraveLight,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                ),
                fontWeight = FontWeight.Medium,
                color = EngraveInk,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

/** 첫 주에서 1일보다 앞선 빈 칸: 못만 박혀 있다. */
@Composable
internal fun EmptyPeg(art: TagArt, modifier: Modifier = Modifier) {
    Spacer(modifier = modifier.drawBehind { drawInCell(art.peg) })
}

@Composable
private fun dayDescription(day: LocalDate, schedules: Int, isToday: Boolean): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    val count = if (schedules == 0) {
        stringResource(R.string.calendar_day_empty)
    } else {
        pluralStringResource(R.plurals.calendar_day_schedules, schedules, schedules)
    }
    val date = formatter.format(day)
    return if (isToday) "${stringResource(R.string.calendar_today)}, $date, $count" else "$date, $count"
}

/** 못·조각·그림자 그림. 칸마다 따로 읽지 않고 달력이 한 벌을 나눠 준다. */
@Immutable
internal class TagArt(
    private val tags: List<ImageBitmap>,
    val shadow: ImageBitmap,
    val peg: ImageBitmap,
) {
    /** 날짜마다 나뭇결과 매듭이 조금씩 다른 조각을 번갈아 쓴다. */
    fun tag(day: LocalDate): ImageBitmap = tags[day.dayOfMonth % tags.size]
}

@Composable
internal fun rememberTagArt(): TagArt {
    val resources = LocalContext.current.resources
    return remember(resources) {
        fun load(id: Int) = ImageBitmap.imageResource(resources, id)
        TagArt(
            tags = listOf(R.drawable.month_tag_1, R.drawable.month_tag_2, R.drawable.month_tag_3).map(::load),
            shadow = load(R.drawable.month_tag_shadow),
            peg = load(R.drawable.month_peg),
        )
    }
}

/** 칸 그림(60×78)은 칸(46 폭)보다 둘레가 넓고, 가운데가 칸 가운데와 같다. */
private fun DrawScope.drawInCell(image: ImageBitmap) =
    drawCentered(image, center, Size(ART_WIDTH, ART_HEIGHT) * (size.width / CELL_WIDTH))

/** 오늘: 숫자를 두른 가는 고리. 조각이 걸려 있으면 조각 안쪽에 그려진다. */
private fun DrawScope.drawTodayRing() {
    val unit = size.width / CELL_WIDTH
    drawCircle(
        color = TodayInk,
        radius = TODAY_RADIUS * unit,
        center = Offset(center.x, TAG_CENTER * unit),
        style = Stroke(TODAY_STROKE * unit),
    )
}

// 칸의 치수 (칸 폭 = 46): scripts/record/render_record_boards.py 와 같은 값
private const val CELL_WIDTH = 46f
private const val CELL_HEIGHT = 65.7f
private const val TAG_CENTER = 43.5f
private const val TODAY_RADIUS = 14.5f
private const val TODAY_STROKE = 1.3f
private const val ART_WIDTH = 60f
private const val ART_HEIGHT = 78f
private val PICKED_CORNER = 10.dp

/** 칸의 폭 : 높이. */
internal const val DAY_CELL_ASPECT = CELL_WIDTH / CELL_HEIGHT
private const val NUMBER_BOX_ASPECT = CELL_WIDTH / ((CELL_HEIGHT - TAG_CENTER) * 2)
private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val NUMBER_SIZE = 18.sp

/** 판과 조각에 새겨 태운 듯한 짙은 갈색. */
internal val EngraveInk = Color(0xFF4A2A1C)
private val TodayInk = EngraveInk.copy(alpha = 0.6f)
