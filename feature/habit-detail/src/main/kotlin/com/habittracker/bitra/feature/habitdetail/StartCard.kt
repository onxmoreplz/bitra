package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.DpSize
import com.habittracker.bitra.core.designsystem.theme.toTextDp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 담기 시작한 날을 적어 병 왼쪽에 세운 종이 (2026-12-27 사용자 요청, 벽에 적던 것을 바꿈). 서랍 손잡이와 같은 황동 받침에 꽂혀 있다.
 * 종이와 그림자는 그림 한 장이고 글자만 얹는다. 그림의 일부라 글자도 화면 폭에 맞춰 커지고 작아진다.
 */
@Composable
internal fun StartCard(
    startDate: LocalDate,
    today: LocalDate?,
    metrics: ConsoleMetrics,
    modifier: Modifier = Modifier,
) {
    val sameYear = today == null || startDate.year == today.year
    val label = if (sameYear) {
        stringResource(R.string.habit_detail_card_since)
    } else {
        stringResource(R.string.habit_detail_card_since_year, localDate(startDate, "y"))
    }
    val description = stringResource(
        R.string.habit_detail_since,
        localDate(startDate, if (sameYear) "MMMMd" else "yMMMMd"),
    )
    Box(modifier = modifier.clearAndSetSemantics { contentDescription = description }) {
        Image(
            painter = painterResource(R.drawable.detail_card),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = metrics.at(StartCardArt.PAPER_TOP))
                .size(metrics.at(StartCardArt.PAPER_WIDTH), metrics.at(StartCardArt.PAPER_HEIGHT)),
        ) {
            CardLine(text = label, size = LABEL_SIZE, color = LabelInk, metrics = metrics)
            // 종이가 좁아 달 이름은 늘 줄여 적는다 (영어 "Oct 27")
            CardLine(text = localDate(startDate, "MMMd"), size = DATE_SIZE, color = DateInk, metrics = metrics)
        }
    }
}

@Composable
private fun CardLine(text: String, size: Float, color: Color, metrics: ConsoleMetrics) {
    val fontSize = metrics.at(size).toTextDp()
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = fontSize, lineHeight = fontSize * LINE),
        color = color,
        maxLines = 1,
    )
}

/** 기기 언어의 차례로 적은 날짜. */
@Composable
private fun localDate(date: LocalDate, skeleton: String): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale, skeleton) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    }
    return format.format(date)
}

/** 종이 그림(`detail_card.webp`, 260×96dp)의 치수. `scripts/main/render_console.py` 의 `card` 와 같아야 한다. */
internal object StartCardArt {
    /** 병 바닥줄에서 그림 아래 끝까지. */
    const val BELOW_FLOOR = 19f

    /** 그림에서 글자를 적을 수 있는 종이 자리 (황동 받침 위까지). 가로는 그림 한가운데다. */
    const val PAPER_TOP = 15f
    const val PAPER_WIDTH = 68f
    const val PAPER_HEIGHT = 46f

    private const val WIDTH = 260f
    private const val HEIGHT = 96f

    fun size(metrics: ConsoleMetrics) = DpSize(metrics.at(WIDTH), metrics.at(HEIGHT))
}

private const val LABEL_SIZE = 10f
private const val DATE_SIZE = 12f
private const val LINE = 1.35f
private val LabelInk = Color(0xFF84705C)
private val DateInk = Color(0xFF3C342D)
