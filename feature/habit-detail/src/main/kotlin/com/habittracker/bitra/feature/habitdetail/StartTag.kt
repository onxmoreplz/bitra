package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.habittracker.bitra.core.designsystem.theme.toTextDp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 담기 시작한 날을 적어 벽 왼쪽 위에 끈으로 건 손으로 뜬 종이 (2026-12-28 사용자 요청, 상판에 세운 종이 → 천 조각 → 이것).
 * 종이·끈·못·그림자는 그림 한 장이고 글자만 얹는다. 글자도 그림처럼 화면 폭에 맞춰 커지고 작아지며, 못을 축으로 함께 살짝 기운다.
 */
@Composable
internal fun StartTag(startDate: LocalDate, metrics: ConsoleMetrics, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.habit_detail_since, spokenDate(startDate))
    Box(
        modifier = modifier
            .size(metrics.at(StartTagArt.WIDTH), metrics.at(StartTagArt.HEIGHT))
            .graphicsLayer {
                rotationZ = TILT
                transformOrigin = StartTagArt.Nail
            }
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Image(
            painter = painterResource(R.drawable.detail_tag),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        TagLine(stringResource(R.string.habit_detail_tag_since), LABEL_SIZE, LABEL_Y, metrics)
        TagLine(shortDate(startDate), DATE_SIZE, DATE_Y, metrics)
    }
}

/** 종이 가운데에 적은 한 줄. [centerY] 는 그림 맨 위에서 글줄 가운데까지다 (그림 dp). */
@Composable
private fun TagLine(text: String, size: Float, centerY: Float, metrics: ConsoleMetrics) {
    val fontSize = metrics.at(size).toTextDp()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .offset(y = metrics.at(centerY - size))
            .height(metrics.at(size * 2)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = fontSize, lineHeight = fontSize * LINE),
            color = TagInk,
            maxLines = 1,
        )
    }
}

/** 숫자와 점만 남긴 날짜 (2026-12-28 사용자 요청 "최대한 심플하게"): "26.10.20". 해·달·날의 차례는 기기 언어를 따른다. */
@Composable
private fun shortDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, date) {
        val order = DateFormat.getBestDateTimePattern(locale, "yMd").filter { it in "yMd" }.toSet()
        date.format(DateTimeFormatter.ofPattern(order.joinToString(".") { if (it == 'y') "yy" else "$it" }, locale))
    }
}

/** 화면을 읽어 주는 기능이 말하는 날짜. 기기 언어의 차례로 다 적는다. */
@Composable
private fun spokenDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, date) {
        date.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMMd"), locale))
    }
}

/** 종이 그림(`detail_tag.webp`)의 치수 (그림 dp). `scripts/main/render_console.py` 의 `tag` 와 같아야 한다. */
internal object StartTagArt {
    const val WIDTH = 60f
    const val HEIGHT = 74f

    /** 그림 맨 위에서 못까지. */
    const val NAIL_Y = 11f

    /** 그림 안의 못 자리. 가로는 한가운데다. */
    val Nail = TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = NAIL_Y / HEIGHT)
}

/** 손으로 건 것처럼 아주 조금 기운다 (도). 끈에 매달린 것이라 못이 축이다. */
private const val TILT = 1.5f

private const val LABEL_SIZE = 6f
private const val DATE_SIZE = 7f
private const val LINE = 1.35f
private const val LABEL_Y = 41.5f
private const val DATE_Y = 51f
private val TagInk = Color(0xFF3C342D)
