package com.habittracker.bitra.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.DiaryHalf

/**
 * 다이어리 표지 (2026-12-25 사용자 요청): 해마다 천 색과 여밈이 다르고, 반기마다 한 권이라(2026-12-31) 한 해의 두 권은 짝을 이룬다.
 * 상반기는 [first], 하반기는 [second] 로 해 옆에 I · II 가 찍혀 있다. 메인 화면 선반에는 지금 쓰는 권이, 보관함에는 글이 있는
 * 지난 권이 놓인다. 그림은 `scripts/main/render_props.py` 의 `diary` 가 만든다. 표에 없는 해는 숫자 없는 표지다.
 */
enum class DiaryCover(
    @DrawableRes private val first: Int,
    @DrawableRes private val second: Int,
    private val year: Int? = null,
) {
    Walnut(R.drawable.diary_2026_1, R.drawable.diary_2026_2, year = 2026),
    Terracotta(R.drawable.diary_2027_1, R.drawable.diary_2027_2, year = 2027),
    Olive(R.drawable.diary_2028_1, R.drawable.diary_2028_2, year = 2028),
    Ink(R.drawable.diary_2029_1, R.drawable.diary_2029_2, year = 2029),
    Flax(R.drawable.diary_2030_1, R.drawable.diary_2030_2, year = 2030),
    Burgundy(R.drawable.diary_2031_1, R.drawable.diary_2031_2, year = 2031),
    Teal(R.drawable.diary_2032_1, R.drawable.diary_2032_2, year = 2032),
    Mustard(R.drawable.diary_2033_1, R.drawable.diary_2033_2, year = 2033),
    Charcoal(R.drawable.diary_2034_1, R.drawable.diary_2034_2, year = 2034),
    Rose(R.drawable.diary_2035_1, R.drawable.diary_2035_2, year = 2035),
    Sage(R.drawable.diary_2036_1, R.drawable.diary_2036_2, year = 2036),
    Plain(R.drawable.diary_plain, R.drawable.diary_plain),
    ;

    @DrawableRes
    internal fun art(half: DiaryHalf): Int = if (half.isFirst) first else second

    companion object {
        fun of(year: Int): DiaryCover = entries.firstOrNull { it.year == year } ?: Plain
    }
}

/** 세워 꽂은 권마다의 책등 그림. 표지([DiaryCover])와 같은 책을 세워 찍은 것이다 (78×188dp, 책등은 왼쪽에서 14dp, 바닥은 위에서 172dp). */
@DrawableRes
fun diarySpineArt(half: DiaryHalf): Int {
    val (first, second) = when (DiaryCover.of(half.year)) {
        DiaryCover.Walnut -> R.drawable.diary_spine_2026_1 to R.drawable.diary_spine_2026_2
        DiaryCover.Terracotta -> R.drawable.diary_spine_2027_1 to R.drawable.diary_spine_2027_2
        DiaryCover.Olive -> R.drawable.diary_spine_2028_1 to R.drawable.diary_spine_2028_2
        DiaryCover.Ink -> R.drawable.diary_spine_2029_1 to R.drawable.diary_spine_2029_2
        DiaryCover.Flax -> R.drawable.diary_spine_2030_1 to R.drawable.diary_spine_2030_2
        DiaryCover.Burgundy -> R.drawable.diary_spine_2031_1 to R.drawable.diary_spine_2031_2
        DiaryCover.Teal -> R.drawable.diary_spine_2032_1 to R.drawable.diary_spine_2032_2
        DiaryCover.Mustard -> R.drawable.diary_spine_2033_1 to R.drawable.diary_spine_2033_2
        DiaryCover.Charcoal -> R.drawable.diary_spine_2034_1 to R.drawable.diary_spine_2034_2
        DiaryCover.Rose -> R.drawable.diary_spine_2035_1 to R.drawable.diary_spine_2035_2
        DiaryCover.Sage -> R.drawable.diary_spine_2036_1 to R.drawable.diary_spine_2036_2
        DiaryCover.Plain -> R.drawable.diary_spine_plain to R.drawable.diary_spine_plain
    }
    return if (half.isFirst) first else second
}

/** 권의 이름: "2026년 하반기". */
@Composable
fun diaryHalfName(half: DiaryHalf): String =
    stringResource(if (half.isFirst) R.string.diary_half_first else R.string.diary_half_second, half.year)

/** 책등이 정면을 보는 다이어리 한 권. 그림 아래쪽에 그림자가 있어 선반에 놓을 때는 [DiaryBookSink] 만큼 내린다. */
@Composable
fun DiaryBook(half: DiaryHalf, contentDescription: String?, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(DiaryCover.of(half.year).art(half)),
        contentDescription = contentDescription,
        // 좁은 폰(320dp)에서는 선반 칸보다 조금 넓다: 줄이지 않고 가운데에 맞춘다
        modifier = modifier.requiredWidth(DiaryBookWidth),
    )
}

/** 다이어리 그림 폭 (둘레 그림자 포함). */
private val DiaryBookWidth = 100.dp

/** 책 앞 모서리가 판자 앞 모서리보다 3dp 안쪽에 놓이게 내리는 길이. */
val DiaryBookSink = 9.5.dp
