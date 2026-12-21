package com.habittracker.bitra.core.designsystem.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.runtime.CompositionLocalProvider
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

private val DarkColors = darkColorScheme(
    primary = NightInk,
    onPrimary = NightPaper,
    secondary = Sage,
    onSecondary = NightInk,
    background = NightPaper,
    onBackground = NightInk,
    surface = NightPaper,
    onSurface = NightInk,
    surfaceVariant = NightPaperSunken,
    onSurfaceVariant = NightInkQuiet,
    surfaceContainer = NightPaperRaised,
    outline = NightHairline,
    outlineVariant = NightHairline,
)

/**
 * 앱 테마. 시안의 톤을 유지하려고 Material You 동적 색상은 쓰지 않는다.
 *
 * 다크 디자인이 정해지기 전까지 기본은 라이트로 고정한다. 3D 장면(흰 바닥)은 다크를 모르기 때문에,
 * 시스템을 따르면 시트만 검게 바뀌어 화면이 둘로 갈라져 보인다 (2026-12-01 실기기 확인).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HabitTrackerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    // 글씨 크기는 시스템 '글꼴 크기' 설정을 따르지 않는다 (2026-12-07 요청). sp 를 쓰는 모든 글씨를 dp 로 바꾸는 대신,
    // 글꼴 배율만 1 로 고정해 같은 효과를 한 곳에서 낸다. 화면 크기(디스플레이 크기) 설정은 그대로 따른다.
    // 주의: 글씨를 키워 쓰는 사람은 이 앱에서 키울 수 없다
    val density = LocalDensity.current
    val fixedDensity = remember(density.density) { Density(density = density.density, fontScale = FIXED_FONT_SCALE) }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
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
        ) {
            // 글꼴을 따로 정하지 않은 글자도 기기 기본 글꼴이 아니라 앱 글꼴(Pretendard)로 그린다 (2026-12-17).
            // 줄바꿈은 문단 방식(LineBreak.Paragraph)으로 줄 길이를 고르게 나눠, 마지막 줄에 한두 글자만 남거나
            // 어절 중간에서 갑자기 끊기는 것을 줄인다 (2026-12-21)
            ProvideTextStyle(TextStyle(fontFamily = Pretendard, lineBreak = LineBreak.Paragraph), content = content)
        }
    }
}

private const val FIXED_FONT_SCALE = 1f

/** 아무것도 그리지 않는 눌림 표시. */
private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node() {}

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = javaClass.hashCode()
}
