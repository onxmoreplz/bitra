package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.designsystem.theme.toTextDp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 담기 시작한 날을 적어 벽 왼쪽 위에 건 종이 (2026-12-28 사용자 요청, 상판에 세운 종이 → 천 조각 → 이것).
 * 청동 핀·아마실·실에 꿴 나무 구슬·종이·그림자는 그림 한 장이고 글자만 얹는다. 글자도 그림처럼 화면 폭에 맞춰 커지고 작아진다.
 */
@Composable
internal fun StartTag(startDate: LocalDate, metrics: NicheMetrics, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.habit_detail_since, spokenDate(startDate))
    Box(
        modifier = modifier
            .size(metrics.at(StartTagArt.WIDTH), metrics.at(StartTagArt.HEIGHT))
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Image(
            painter = painterResource(R.drawable.detail_tag),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        TagLine(stringResource(R.string.habit_detail_tag_since), LABEL_SIZE, LABEL_Y, LabelInk, metrics)
        Spacer(modifier = Modifier.fillMaxSize().drawBehind { drawRule(metrics) })
        TagLine(rememberDateFormat("y").format(startDate), LABEL_SIZE, YEAR_Y, LabelInk, metrics)
        TagLine(rememberDateFormat("MMMd").format(startDate), DATE_SIZE, DATE_Y, DateInk, metrics)
    }
}

/** 이름과 날짜 사이의 짧고 가는 선. */
private fun DrawScope.drawRule(metrics: NicheMetrics) {
    val half = metrics.at(RULE / 2).toPx()
    val y = metrics.at(RULE_Y).toPx()
    drawLine(RuleInk, Offset(center.x - half, y), Offset(center.x + half, y), metrics.at(RULE_WIDTH).toPx())
}

/** 종이 가운데에 적은 한 줄. [centerY] 는 그림 맨 위에서 글줄 가운데까지다 (그림 dp). */
@Composable
private fun TagLine(text: String, size: Float, centerY: Float, color: Color, metrics: NicheMetrics) {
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
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = fontSize,
                lineHeight = fontSize * LINE,
                fontWeight = FontWeight.Normal,
                letterSpacing = fontSize * SPACING,
            ),
            color = color,
            maxLines = 1,
        )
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

/** 종이 그림(`detail_tag.webp`)의 치수 (그림 dp). `scripts/main/render_niche.py` 의 `tag` 와 같아야 한다. */
internal object StartTagArt {
    const val WIDTH = 68f
    const val HEIGHT = 87f

    /** 그림 맨 위에서 핀까지. 가로는 그림 한가운데다. */
    const val NAIL_Y = 9f
}

// 작은 글자를 넓게 벌려 적는다 (2027-01-01 사용자 지적 "날짜가 너무 크고 감성이 없다")
private const val LABEL_SIZE = 6.5f
private const val DATE_SIZE = 7.5f
private const val SPACING = 0.04f
private const val LINE = 1.35f
private const val LABEL_Y = 45.5f
private const val RULE_Y = 52f
private const val YEAR_Y = 59f
private const val DATE_Y = 68f
private const val RULE = 9f
private const val RULE_WIDTH = 0.6f
private val LabelInk = Color(0xFF7A6856)
private val DateInk = Color(0xFF4A3F35)
private val RuleInk = Color(0xFFB9A78F)
