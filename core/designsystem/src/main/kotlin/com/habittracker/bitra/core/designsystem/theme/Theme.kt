package com.habittracker.bitra.core.designsystem.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

private val LightColors = lightColorScheme(
    primary = Wood,
    onPrimary = WoodGrain,
    secondary = Sage,
    onSecondary = Paper,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperSunken,
    onSurfaceVariant = InkQuiet,
    surfaceContainer = PaperRaised,
    // 지정하지 않으면 Material 기본(보랏빛 회색)이 대화상자·시트에 쓰인다. 모두 흰색으로
    surfaceContainerLowest = PaperRaised,
    surfaceContainerLow = PaperRaised,
    surfaceContainerHigh = PaperRaised,
    surfaceContainerHighest = PaperRaised,
    surfaceBright = Paper,
    surfaceTint = Paper,
    outline = Hairline,
    outlineVariant = Hairline,
)

private val NightColors = darkColorScheme(
    primary = Wood,
    onPrimary = WoodGrain,
    secondary = Sage,
    onSecondary = NightInk,
    background = NightPaper,
    onBackground = NightInk,
    surface = NightPaperRaised,
    onSurface = NightInk,
    surfaceVariant = NightPaperSunken,
    onSurfaceVariant = NightInkQuiet,
    surfaceContainer = NightPaperRaised,
    surfaceContainerLowest = NightPaperRaised,
    surfaceContainerLow = NightPaperRaised,
    surfaceContainerHigh = NightPaperRaised,
    surfaceContainerHighest = NightPaperRaised,
    surfaceBright = NightPaperRaised,
    surfaceTint = NightPaperRaised,
    outline = NightHairline,
    outlineVariant = NightHairline,
    error = NightRed,
)

/**
 * 앱 테마. 시안의 톤을 유지하려고 Material You 동적 색상은 쓰지 않는다.
 *
 * [night] 이면 모든 화면·시트·창이 어두워진다 (2026-12-28 사용자 요청). 기기의 다크 모드가 아니라 메인과 같은 시간대를 따르므로
 * 앱은 늘 값을 준다. 기본값은 미리 보기와 캡처 테스트에서만 쓰인다: 기기를 다크 모드로 두면 밤 화면을 그린다.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HabitTrackerTheme(
    night: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // 글씨 크기는 시스템 '글꼴 크기' 설정을 따르지 않는다 (2026-12-07 요청). 글자 크기는 dp 로 적고([textDp]) 글꼴 배율을 1 로 고정한다.
    // 따로 뜨는 창(대화상자·시트)은 액티비티의 [fixFontScale] 이 맡는다. 화면 크기(디스플레이 크기) 설정은 그대로 따른다.
    // 주의: 글씨를 키워 쓰는 사람은 이 앱에서 키울 수 없다
    val density = LocalDensity.current
    val fixedDensity = remember(density.density) { Density(density = density.density, fontScale = FIXED_FONT_SCALE) }
    MaterialTheme(
        colorScheme = if (night) NightColors else LightColors,
        typography = Typography,
    ) {
        // 누를 때 물결(ripple)을 쓰지 않는다 (2026-12-03). 눌림은 각 컴포넌트가 살짝 옅어지는 것으로만 보여준다.
        // foundation 의 clickable 은 LocalIndication 을, Material 3 컴포넌트는 LocalRippleConfiguration 을 본다
        CompositionLocalProvider(
            LocalDensity provides fixedDensity,
            LocalIndication provides NoIndication,
            LocalRippleConfiguration provides null,
            // 끝까지 스크롤한 뒤 늘어나거나 번지는 효과(overscroll)를 모든 화면에서 끈다 (2026-12-19)
            LocalOverscrollConfiguration provides null,
            // 색을 정하지 않은 글자도 밤에는 밝다
            LocalContentColor provides if (night) NightInk else LocalContentColor.current,
        ) {
            // 글꼴을 따로 정하지 않은 글자도 기기 기본 글꼴이 아니라 앱 글꼴(Pretendard)로 그린다 (2026-12-17).
            // 줄바꿈은 [BitraLineBreak]: 스타일을 따로 준 글은 [Typography] 가 맡는다
            ProvideTextStyle(TextStyle(fontFamily = Pretendard, lineBreak = BitraLineBreak), content = content)
        }
    }
}

/**
 * 밤에도 낮의 색으로 두는 자리: 등 아래에서 읽고 쓰는 종이(일기·모아보기·기록·목표), 흰 벽에서 시작하는 첫 안내.
 * 여기서 띄우는 창과 시트도 밝아지므로 창은 이 밖에 둔다.
 */
@Composable
fun DaylightTheme(content: @Composable () -> Unit) {
    val textStyle = LocalTextStyle.current
    MaterialTheme(colorScheme = LightColors) {
        // MaterialTheme 이 되돌려 놓는 앱의 글꼴과 눌림 표시를 그대로 잇는다
        CompositionLocalProvider(
            LocalTextStyle provides textStyle,
            LocalIndication provides NoIndication,
            LocalContentColor provides Color.Black,
            content = content,
        )
    }
}

/** 아무것도 그리지 않는 눌림 표시. */
private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node() {}

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = javaClass.hashCode()
}
