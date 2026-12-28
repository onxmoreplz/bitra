package com.habittracker.bitra.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R

/**
 * 해마다 다른 다이어리 표지 (2026-12-25 사용자 요청): 천 색, 눌러 찍은 해, 여밈이 다르다.
 * 메인 화면 선반에는 올해 것이, 보관함에는 글이 있는 지난해 것이 놓인다. 그림은 `scripts/main/render_props.py` 의 `diary` 가 만든다.
 * 표에 없는 해는 숫자 없는 표지다.
 */
enum class DiaryCover(@DrawableRes internal val art: Int, private val year: Int? = null) {
    Walnut(R.drawable.diary_2026, year = 2026),
    Terracotta(R.drawable.diary_2027, year = 2027),
    Olive(R.drawable.diary_2028, year = 2028),
    Ink(R.drawable.diary_2029, year = 2029),
    Flax(R.drawable.diary_2030, year = 2030),
    Burgundy(R.drawable.diary_2031, year = 2031),
    Teal(R.drawable.diary_2032, year = 2032),
    Mustard(R.drawable.diary_2033, year = 2033),
    Charcoal(R.drawable.diary_2034, year = 2034),
    Rose(R.drawable.diary_2035, year = 2035),
    Sage(R.drawable.diary_2036, year = 2036),
    Plain(R.drawable.diary_plain),
    ;

    companion object {
        fun of(year: Int): DiaryCover = entries.firstOrNull { it.year == year } ?: Plain
    }
}

/** 책등이 정면을 보는 다이어리 한 권. 그림 아래쪽에 그림자가 있어 선반에 놓을 때는 [DiaryBookSink] 만큼 내린다. */
@Composable
fun DiaryBook(year: Int, contentDescription: String?, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(DiaryCover.of(year).art),
        contentDescription = contentDescription,
        // 좁은 폰(320dp)에서는 선반 칸보다 조금 넓다: 줄이지 않고 가운데에 맞춘다
        modifier = modifier.requiredWidth(DiaryBookWidth),
    )
}

/** 다이어리 그림 폭 (둘레 그림자 포함). */
private val DiaryBookWidth = 100.dp

/** 책 앞 모서리가 판자 앞 모서리보다 3dp 안쪽에 놓이게 내리는 길이. */
val DiaryBookSink = 9.5.dp
