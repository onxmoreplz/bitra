package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 달력 칸 하나 (2026-12-22 시안): 위쪽에 나무 못, 그 아래에 날짜.
 * - 담은 날: 못에 가죽끈으로 건 흰 나무 조각 위의 숫자. 누르면 아래 시트가 그날로 바뀐다.
 * - 담지 않은 날(생성일 이전 포함): 빈 못과 판에 새긴 숫자만.
 * - 앞으로 올 날: 같은 자리에 연한 숫자.
 * 지금 보는 날은 조각 둘레의 나무가 은은하게 밝아진다. 칸 전체가 누르는 자리다.
 */
@Composable
internal fun DayTag(
    day: LocalDate,
    art: TagArt,
    beads: Int,
    isFuture: Boolean,
    selected: Boolean,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = beads > 0
    val glow = animateFloatAsState(if (selected && done) 1f else 0f, tween(GLOW_MILLIS), label = "dayGlow")
    // 연한 숫자에는 새김 빛을 넣지 않는다: 글자보다 빛이 밝아 뿌옇게 보인다
    val faint = isFuture && !done
    val description = dayDescription(day, beads)
    Box(
        modifier = modifier
            // 빛은 판 위에 번지는 것이라 옆 칸의 조각보다 아래에 깔린다
            .zIndex(if (selected) -1f else 0f)
            .drawBehind { if (done) drawTag(art, day, glow.value) else drawInCell(art.peg) }
            .then(if (done) Modifier.clickable(role = Role.Button) { onSelect(day) } else Modifier)
            .dayTagSemantics(description, selected, done),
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
                    shadow = if (done || faint) null else EngraveLight,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                ),
                fontWeight = FontWeight.Medium,
                color = if (faint) FutureInk else EngraveInk,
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

private fun Modifier.dayTagSemantics(label: String, selected: Boolean, done: Boolean): Modifier =
    clearAndSetSemantics {
        contentDescription = label
        this.selected = selected
        if (done) role = Role.Button
    }

/** 못·조각·그림자·후광 그림. 칸마다 따로 읽지 않고 달력이 한 벌을 나눠 준다. */
@Immutable
internal class TagArt(
    private val tags: List<ImageBitmap>,
    val shadow: ImageBitmap,
    val peg: ImageBitmap,
    val halo: ImageBitmap,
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
            halo = load(R.drawable.month_halo),
        )
    }
}

/** 걸린 조각. [glow] 가 1 에 가까울수록 그림자가 옅어지고 조각 둘레의 나무가 살짝 밝아진다. */
private fun DrawScope.drawTag(art: TagArt, day: LocalDate, glow: Float) {
    drawInCell(art.shadow, alpha = 1f - glow * SHADOW_LIT)
    if (glow > 0f) {
        val unit = size.width / CELL_WIDTH
        drawCentered(art.halo, Offset(center.x, TAG_CENTER * unit), Size(HALO_SIZE, HALO_SIZE) * unit, alpha = glow)
    }
    drawInCell(art.tag(day))
}

/** 칸 그림(60×78)은 칸(46 폭)보다 둘레가 넓고, 가운데가 칸 가운데와 같다. */
private fun DrawScope.drawInCell(image: ImageBitmap, alpha: Float = 1f) =
    drawCentered(image, center, Size(ART_WIDTH, ART_HEIGHT) * (size.width / CELL_WIDTH), alpha)

// 칸의 치수 (칸 폭 = 46): scripts/record/render_record_boards.py 와 같은 값
private const val CELL_WIDTH = 46f
private const val CELL_HEIGHT = 65.7f
private const val TAG_CENTER = 43.5f
private const val ART_WIDTH = 60f
private const val ART_HEIGHT = 78f
private const val HALO_SIZE = 96f

/** 고른 날의 빛이 그림자를 덜어내는 비율. */
private const val SHADOW_LIT = 0.5f

/** 칸의 폭 : 높이. */
internal const val DAY_CELL_ASPECT = CELL_WIDTH / CELL_HEIGHT
private const val NUMBER_BOX_ASPECT = CELL_WIDTH / ((CELL_HEIGHT - TAG_CENTER) * 2)
private const val GLOW_MILLIS = 320
private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val NUMBER_SIZE = 18.sp

/** 판과 조각에 새겨 태운 듯한 짙은 갈색. */
internal val EngraveInk = Color(0xFF4A2A1C)
private val FutureInk = EngraveInk.copy(alpha = 0.42f)
