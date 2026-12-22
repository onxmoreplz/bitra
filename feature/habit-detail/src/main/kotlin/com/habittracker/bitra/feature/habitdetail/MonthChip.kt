package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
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
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 달력 칸 하나: 날짜 칩 (2026-12-14 시안, 2026-12-22 실사 렌더링). 담은 날은 나무 못에 걸린 호두나무 원판에 밝은 숫자
 * (누르면 그날 카드), 지나간 담지 않은 날(생성일 이전 포함)은 점선 고리를 새긴 얇은 단풍나무 원판이다.
 * **아직 오지 않은 날은 칩을 걸지 않고 흐린 숫자만 쓴다.** 오늘 표시는 없다(2026-12-15).
 * 지금 보는 날은 판을 얕게 깎아 낸 자리에 놓인다(연 보기와 같은 표현). 칸 전체가 누르는 자리이고 칩은 그 안에서 조금 작게 그린다.
 */
@Composable
internal fun DayChip(
    day: LocalDate,
    chips: ChipArt,
    beads: Int,
    isFuture: Boolean,
    selected: Boolean,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = beads > 0
    val chipless = isFuture && !done
    // 생성일 이전 날짜도 담지 않은 날과 같은 칩이다 (2026-12-19).
    val chip = if (done) chips.done(day) else chips.missed(day)
    val ink = when {
        done -> WalnutInk
        chipless -> FadedInk
        else -> MapleInk
    }
    val relief = if (done) PaintedShade else EngraveLight
    val description = dayDescription(day, beads)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(if (selected) Modifier.drawBehind { drawRecess(chips.recess) } else Modifier)
            .then(if (done) Modifier.clickable(role = Role.Button) { onSelect(day) } else Modifier)
            .dayChipSemantics(description, selected, done),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth(CHIP_SHARE)
                .aspectRatio(1f)
                .then(if (chipless) Modifier else Modifier.drawBehind { drawCentered(chip, center, size * CHIP_ART) }),
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = NUMBER_SIZE,
                    shadow = relief,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                ),
                fontWeight = FontWeight.Medium,
                color = ink,
            )
        }
    }
}

@Composable
private fun dayDescription(day: LocalDate, beads: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    val count = if (beads == 0) {
        stringResource(R.string.habit_detail_day_empty)
    } else {
        pluralStringResource(R.plurals.habit_detail_day_beads, beads, beads)
    }
    return "${formatter.format(day)}, $count"
}

private fun Modifier.dayChipSemantics(label: String, selected: Boolean, done: Boolean): Modifier =
    clearAndSetSemantics {
        contentDescription = label
        this.selected = selected
        if (done) role = Role.Button
    }

private const val CHIP_SHARE = 0.80f

/** 칩 그림(63dp)에서 원판은 42dp 다: 나머지는 그림자 자리. */
private const val CHIP_ART = 1.5f
private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val NUMBER_SIZE = 18.sp
private val WalnutInk = Color(0xFFF1E4CB)
private val MapleInk = Color(0xFF3A2E25)
private val FadedInk = Color(0xFF8F7650)

/** 호두나무 위에 칠한 밝은 숫자: 물감 가장자리의 옅은 그늘. */
private val PaintedShade = Shadow(Color(0x73200E05), Offset(0f, 1.5f), blurRadius = 2f)

/** 칩 그림들. 날짜마다 나뭇결이 다르게 번갈아 쓴다. 칸마다 따로 읽지 않고 달력이 한 벌을 나눠 준다. */
@Immutable
internal class ChipArt(
    private val walnut: List<ImageBitmap>,
    private val maple: List<ImageBitmap>,
    val recess: ImageBitmap,
) {
    fun done(day: LocalDate): ImageBitmap = walnut[day.dayOfMonth % walnut.size]
    fun missed(day: LocalDate): ImageBitmap = maple[day.dayOfMonth % maple.size]
}

@Composable
internal fun rememberChipArt(): ChipArt {
    val resources = LocalContext.current.resources
    return remember(resources) {
        fun load(id: Int) = ImageBitmap.imageResource(resources, id)
        ChipArt(
            walnut = listOf(R.drawable.chip_walnut_1, R.drawable.chip_walnut_2, R.drawable.chip_walnut_3).map(::load),
            maple = listOf(R.drawable.chip_maple_1, R.drawable.chip_maple_2).map(::load),
            recess = load(R.drawable.month_recess),
        )
    }
}

/** 판을 얕게 깎아 낸 자리. 그림(53×70)에는 칸(47×64) 둘레에 턱의 빛이 지는 여백이 있다. */
private fun DrawScope.drawRecess(recess: ImageBitmap) =
    drawCentered(recess, center, Size(size.width * RECESS_WIDTH, size.height * RECESS_HEIGHT))

private const val RECESS_WIDTH = 53f / 47f
private const val RECESS_HEIGHT = 70f / 64f
