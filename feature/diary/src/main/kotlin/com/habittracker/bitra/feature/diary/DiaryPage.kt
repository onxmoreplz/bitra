package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.RoomInk
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.isNight
import com.habittracker.bitra.core.designsystem.theme.textDp

/**
 * 다이어리의 모든 화면이 놓이는 흰 벽 (2027-01-01 사용자 선택, 미색 종이를 바꿈). 줄과 상자를 두지 않는다.
 * 땅거미에는 조금 가라앉고 밤에는 다른 화면과 같은 어두운 바탕에 밝은 글자다. 바탕은 키보드가 올라와도 움직이지 않는다.
 */
@Composable
internal fun DiaryWall(light: RoomLight, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val night = MaterialTheme.colorScheme.background
    RoomInk(light) {
        CompositionLocalProvider(LocalContentColor provides PressInk) {
            DiaryTypography {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .drawBehind { drawRect(lerp(light.shade(Color.White), night, light.darkness)) },
                ) { content() }
            }
        }
    }
}

/** 밤에는 바탕이 어두우므로 상태 바 아이콘도 밝게 한다. */
@Composable
internal fun DiarySystemBars() = NightSystemBars(night = MaterialTheme.colorScheme.isNight)

/** 달력과 글, 글과 글 사이에 하나씩만 두는 가는 선. */
@Composable
internal fun PaperLine(modifier: Modifier = Modifier) {
    HorizontalDivider(thickness = LineWidth, color = MaterialTheme.colorScheme.outline, modifier = modifier)
}

/** 글이 놓이는 폭. */
internal fun Modifier.pageSides(): Modifier = padding(horizontal = PageSide)

internal val PageSide = 28.dp

/** 직접 쓴 글: 고운돋움. 어떤 음절을 적어도 다른 글꼴이 섞이지 않는다 (마루부리에는 없는 음절이 많다). */
internal val PageText = TextStyle(
    fontFamily = GowunDodum,
    fontSize = 17.textDp,
    lineHeight = 31.textDp,
    lineBreak = LineBreak.Simple,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** 여러 글을 훑어보는 곳(모아보기, 펼친 화면의 왼쪽)의 글. */
internal val PageSmallText = PageText.copy(fontSize = 15.textDp, lineHeight = 26.textDp)

internal val PressInk: Color
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onBackground

internal val PressSoft: Color
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

/** 누를 수 없는 날. 읽을 수는 있어야 한다. */
internal val PressFaint = DayNight(day = Color(0xFFB4ACA3), night = NightTones.Faint.copy(alpha = NIGHT_FAINT))
private const val NIGHT_FAINT = 0.72f
private val LineWidth = 0.8.dp
