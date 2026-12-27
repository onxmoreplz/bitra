package com.habittracker.bitra.feature.archive

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.BeadColors
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.cachedSettledPile
import com.habittracker.bitra.core.jarscene.settledPile

/**
 * 벽에서 나온 돌 위에 선 병 하나와 그 옆 빈 벽에 적은 이름·기간·메모 수 (2026-12-27, 메인 화면과 같던 선반을 바꿈).
 * 병마다 [side] 를 번갈아, 한 줄에 하나씩 크게 본다. 어디를 눌러도 그 병을 연다.
 */
@Composable
internal fun JarOnStone(
    jar: ArchivedJarUi,
    side: StoneSide,
    images: StoneImages,
    period: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState())
    val notes = pluralStringResource(R.plurals.archive_jar_notes, jar.notes.size, jar.notes.size)
    val description = stringResource(R.string.archive_jar_description, jar.title, jar.number, period) + ", " + notes
    OnStone(
        side = side,
        images = images,
        modifier = modifier
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = stringResource(R.string.archive_jar_open),
                role = Role.Button,
                onClick = onOpen,
            )
            .semantics(mergeDescendants = true) { contentDescription = description },
        standing = { StandingJar(jar = jar, images = images) },
    ) {
        Column(modifier = Modifier.pressFeedback(feedback)) {
            Text(text = jar.title, style = NameStyle, maxLines = NAME_LINES, overflow = TextOverflow.Ellipsis)
            WallNote(text = period, modifier = Modifier.padding(top = PeriodGap))
            if (jar.notes.isNotEmpty()) WallNote(text = notes)
        }
    }
}

/**
 * 돌 하나가 놓인 칸의 틀. [standing] 은 돌 위에 서는 것으로, 병 그림자 그림의 틀([ShadowWidth]×[ShadowHeight])에 맞춰 놓인다.
 * [caption] 은 돌이 없는 쪽 벽에, 돌 윗면 가까이에 맞춰 적는다.
 */
@Composable
internal fun OnStone(
    side: StoneSide,
    images: StoneImages,
    standing: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    above: Dp = JarRoom,
    caption: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth().height(above + BelowEdge)) {
        val length = (maxWidth * STONE_SHARE).coerceIn(ShortestStone, LongestStone)
        val right = side == StoneSide.Right
        val free = if (right) maxWidth - length else length
        val centre = if (right) free + length * STANDS_AT else length * STANDS_AT
        val wall = maxWidth - length - WallSide - StoneGap
        Box(modifier = Modifier.fillMaxSize().stone(images, side, free = free, edge = above))
        Box(
            contentAlignment = Alignment.BottomStart,
            modifier = Modifier
                .offset(x = if (right) WallSide else free + StoneGap, y = above - CaptionLift - CaptionHeight)
                .size(wall, CaptionHeight),
        ) {
            caption()
        }
        Box(modifier = Modifier.offset(x = centre - ShadowCentre, y = above - ShadowEdge)) { standing() }
    }
}

/** 돌 위의 병과 그 그림자. [scale] 은 병을 크게 보는 화면에서 병과 그림자를 함께 키우는 배율이다. */
@Composable
internal fun StandingJar(jar: ArchivedJarUi, images: StoneImages, modifier: Modifier = Modifier, scale: Float = 1f) {
    val capacity = jar.capacity
    // 병마다 물리를 돌리지 않게 미리 쌓아 둔 더미를 나눠 쓴다. 준비되기 전에는 병을 그리지 않는다
    val pile by produceState(initialValue = cachedSettledPile(capacity, capacity), capacity) {
        value = settledPile(capacity, capacity)
    }
    // 그림자는 병이 다 나타난 뒤에 따라 나온다. 한 번 나타난 병은 스크롤로 돌아와도 바로 보인다
    var shown by rememberSaveable(jar.key) { mutableStateOf(false) }
    val appeared = remember(jar.key) { shown }
    val shade by animateFloatAsState(if (shown) 1f else 0f, tween(SHADE_MILLIS), label = "shade")
    val shadow = images.shadow(capacity)
    val jarHeight = LargeJarHeight * JarSceneLayout.jarScale(capacity) * scale
    val width = jarHeight / (JAR_ASPECT * JarSceneLayout.VISIBLE_JAR_FRACTION)
    val sill = width * JAR_ASPECT * JarSceneLayout.FLOOR_FRACTION
    Box(modifier = modifier.size(ShadowWidth * scale, ShadowHeight * scale)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArt(image = shadow, topLeft = Offset.Zero, width = size.width, alpha = shade)
        }
        pile?.let {
            JarStill(
                beadCount = capacity,
                beadStyle = jar.beadStyle,
                capacity = capacity,
                sealed = true,
                pile = it,
                skipIntro = appeared,
                footShadow = false,
                beadColors = remember(jar.beadColors) { jar.beadColors?.let(::BeadColors) },
                onShow = { shown = true },
                // 병 그림의 상자는 이 틀보다 크다. 병 가운데와 밑면을 그림자의 기준점에 맞춘다
                modifier = Modifier
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .offset(
                        x = ShadowCentre * scale - width / 2,
                        y = (ShadowEdge - footLift(capacity)) * scale - sill,
                    )
                    .width(width),
            )
        }
    }
}

/** 벽 위에 적는 작은 글. */
@Composable
internal fun WallNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = SmallText, lineHeight = SmallLine),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** 병 이름의 글꼴. */
private val NameStyle: TextStyle
    @Composable get() = MaterialTheme.typography.titleLarge.copy(fontSize = NameText, lineHeight = NameLine)

/** 병 하나가 차지하는 높이. 돌 그림자는 이보다 아래로 넘쳐 다음 병 뒤에 깔린다. */
internal val JarRoom = 236.dp
private val BelowEdge = 56.dp

private const val STONE_SHARE = 0.53f
private val ShortestStone = 170.dp
private val LongestStone = 330.dp

/** 병 가운데는 돌이 보이는 길이의 이 자리에 온다. 오른쪽에는 그림자가 질 곳을 남긴다. */
private const val STANDS_AT = 0.46f

private val WallSide = 24.dp
private val StoneGap = 20.dp
private val CaptionLift = 11.dp
private val CaptionHeight = 150.dp
private const val NAME_LINES = 3
private val NameText = 21.textDp
private val NameLine = 28.textDp
private val SmallText = 13.textDp
private val SmallLine = 19.textDp
private val PeriodGap = 8.dp

/** 병 그림 상자(가로 220 : 세로 300)의 비율. */
private const val JAR_ASPECT = 300f / 220f
private const val SHADE_MILLIS = 300
