package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import java.time.LocalDate

/*
 * 벽감 아래 글의 프리뷰. 담은 수가 한 자리·두 자리·세 자리일 때, 이름이 짧거나 아주 길 때
 * 숫자와 "/ 100" 의 밑선이 어긋나지 않는지 본다 (2026-12-15).
 */

@Preview(heightDp = 300)
@Composable
internal fun JarCaptionPreview() = CaptionCase(title = "Read 10 pages", totalBeads = 186)

/** 완성한 병이 없으면 "기록 보기" 하나만 남는다. */
@Preview(heightDp = 300)
@Composable
internal fun JarCaptionFirstJarPreview() = CaptionCase(title = "Morning stretch", totalBeads = 53)

@Preview(heightDp = 300)
@Composable
internal fun JarCaptionOneDigitPreview() = CaptionCase(title = "운동", totalBeads = 1)

@Preview(heightDp = 300)
@Composable
internal fun JarCaptionTwoDigitsPreview() = CaptionCase(title = "운동해", totalBeads = 86)

@Preview(heightDp = 300)
@Composable
internal fun JarCaptionThreeDigitsLongTitlePreview() =
    CaptionCase(title = "아침에 일어나자마자 가볍게 스트레칭하고 물 한 잔 마시기", totalBeads = 100)

@Composable
private fun CaptionCase(title: String, totalBeads: Int) {
    HabitTrackerTheme {
        BoxWithConstraints {
            JarCaption(
                state = HabitDetailState(
                    isLoading = false,
                    title = title,
                    startDate = LocalDate.parse("2026-12-02"),
                    today = LocalDate.parse("2026-12-15"),
                    totalBeads = totalBeads,
                    todayBeads = 1,
                    dailyLimit = 3,
                ),
                metrics = NicheMetrics(maxWidth),
                light = rememberCloseUpLight(null),
                onIntent = {},
            )
        }
    }
}
