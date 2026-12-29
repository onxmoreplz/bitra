package com.habittracker.bitra.feature.archive

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.DotGap
import com.habittracker.bitra.core.designsystem.component.PickedDot
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.WIDE_SHELF_BREAKPOINT_DP
import com.habittracker.bitra.core.designsystem.component.drawNightHalo
import com.habittracker.bitra.core.designsystem.component.pickedInk
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.JAR_BITMAP_ASPECT
import com.habittracker.bitra.core.jarscene.JAR_BITMAP_FLOOR
import com.habittracker.bitra.core.jarscene.JAR_BITMAP_VISIBLE
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.SealedJar
import com.habittracker.bitra.core.jarscene.SealedJarImages
import java.time.ZoneId
import kotlin.math.roundToInt

/** 한 줄에 놓는 병의 수. 병이 많으면([ArchiveState.FEW_JARS] 초과) 작게 촘촘히 놓아 스크롤을 줄인다. */
internal fun jarColumns(jars: Int, screenWidth: Dp): Int {
    val many = jars > ArchiveState.FEW_JARS
    return when {
        screenWidth >= WIDE_SHELF_BREAKPOINT_DP.dp -> if (many) WIDE_MANY else WIDE_FEW
        many && screenWidth >= NarrowPhone -> PHONE_MANY
        else -> PHONE_FEW
    }
}

/** "모두 · 아침 스트레칭 · 독서": 고른 이름은 짙어지고 아래에 점이 찍힌다. 넘치면 옆으로 민다. */
@Composable
internal fun HabitChoices(state: ArchiveState, onChoose: (String?) -> Unit, modifier: Modifier = Modifier) {
    val shown = state.shownHabitId?.takeIf { id -> state.habits.any { it.id == id } }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = SIDE_PADDING - ChoiceSide),
    ) {
        HabitChoice(stringResource(R.string.archive_all), selected = shown == null, onClick = { onChoose(null) })
        state.habits.forEach { habit ->
            HabitChoice(habit.title, selected = habit.id == shown, onClick = { onChoose(habit.id) })
        }
    }
}

@Composable
private fun HabitChoice(text: String, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = ChoiceSide, vertical = ChoiceTop),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = pickedInk(selected),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = ChoiceWidest),
        )
        PickedDot(selected = selected, modifier = Modifier.padding(top = DotGap))
    }
}

/**
 * 나란히 선 병 한 줄 (2026-12-27, 선반도 돌도 없이 흰 바닥에 세운다). 그 해의 첫 줄이면 위에 해를 적는다.
 * 병은 [columns] 칸의 너비에 맞춰 크기가 정해지고, 모자란 칸은 비워 둔다.
 */
@Composable
internal fun JarRow(
    line: JarLine,
    columns: Int,
    jarHeight: Dp,
    images: StoneImages,
    light: RoomLight,
    zone: ZoneId,
    /** 한 습관만 보는 중이면 이름 대신 몇 번째 병인지 적는다. */
    numbered: Boolean,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(bottom = RowGap)) {
        line.year?.let { YearLabel(it) }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = GridSide)) {
            line.jars.forEach { jar ->
                // 습관을 골라 줄이 다시 짜일 때 앞서 그 자리에 있던 병 그림이 남지 않게 병마다 따로 기억한다
                key(jar.key) {
                    JarCell(
                        jar = jar,
                        name = if (numbered) stringResource(R.string.archive_jar_nth, jar.number) else jar.title,
                        period = rememberShortPeriod(jar, zone),
                        jarHeight = jarHeight,
                        images = images,
                        light = light,
                        onClick = { onOpen(jar.key) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            repeat(columns - line.jars.size) { Spacer(modifier = Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun YearLabel(year: Int) {
    Text(
        text = year.toString(),
        style = MaterialTheme.typography.headlineSmall.copy(fontSize = YearText, lineHeight = YearLine),
        modifier = Modifier.padding(start = SIDE_PADDING, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
private fun JarCell(
    jar: ArchivedJarUi,
    name: String,
    period: String,
    jarHeight: Dp,
    images: StoneImages,
    light: RoomLight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState())
    val notes = pluralStringResource(R.plurals.archive_jar_notes, jar.notes.size, jar.notes.size)
    val description = stringResource(R.string.archive_jar_description, jar.title, jar.number, period) + ", " + notes
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = stringResource(R.string.archive_jar_open),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) { contentDescription = description }
            .pressFeedback(feedback),
    ) {
        JarPicture(jar = jar, tallest = jarHeight, images = images, light = light)
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = NameText, lineHeight = NameLine),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = NameGap, start = NameSide, end = NameSide),
        )
        Text(
            text = period,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = PeriodText, lineHeight = PeriodLine),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/**
 * 병 그림 한 장과 바닥 그림자. 같은 모습의 병은 비트맵 하나를 나눠 써서 한 화면에 수십 개가 있어도 가볍다
 * ([SealedJarImages]). [tallest] 는 100알 병의 높이고 작은 병은 그만큼 낮게, 같은 바닥에 선다.
 */
@Composable
private fun JarPicture(jar: ArchivedJarUi, tallest: Dp, images: StoneImages, light: RoomLight) {
    val jarHeight = tallest * JarSceneLayout.jarScale(jar.capacity)
    val height = jarHeight / JAR_BITMAP_VISIBLE
    val width = height * JAR_BITMAP_ASPECT
    val widthPx = with(LocalDensity.current) { width.toPx().roundToInt() }
    val look = remember(jar.beadColors, jar.eventBeads, jar.beadStyle, jar.capacity, widthPx) {
        SealedJar(jar.beadColors ?: jar.beadStyle.colorsFor(jar.capacity), widthPx, jar.eventBeads)
    }
    val context = LocalContext.current
    val picture by produceState(initialValue = SealedJarImages.cached(look), look) {
        value = SealedJarImages.load(context, look)
    }
    // 이미 그려 둔 병은 바로 보이고, 처음 그리는 병만 서서히 나타난다
    val shown by animateFloatAsState(
        targetValue = if (picture == null) 0f else 1f,
        animationSpec = tween(BitraMotion.SCREEN_FADE_MILLIS),
        label = "jarPicture",
    )
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxWidth()
            .height(tallest + CorkRoom)
            .drawBehind { drawNightHalo(size.height, jarHeight.toPx() * JAR_GLOW, light.darkness * shown) }
            .floorShadow(images.floorShadow, jarHeight) { shown },
    ) {
        picture?.let {
            // 병 밑면이 칸의 아래 끝에 닿게 그림 아래의 빈 곳만큼 내린다
            Spacer(
                modifier = Modifier.offset(y = height * (1f - JAR_BITMAP_FLOOR)).size(width, height).drawBehind {
                    drawFitted(it, alpha = shown, filter = light.filter(near = true))
                },
            )
        }
    }
}

/** 칸이 병보다 낮으면 병을 눌러 넓히지 않고 비율 그대로 줄여 가운데에 그린다. */
private fun DrawScope.drawFitted(image: ImageBitmap, alpha: Float, filter: ColorFilter?) {
    val scale = minOf(size.width / image.width, size.height / image.height)
    val width = (image.width * scale).roundToInt()
    val height = (image.height * scale).roundToInt()
    drawImage(
        image = image,
        dstOffset = IntOffset(((size.width - width) / 2f).roundToInt(), ((size.height - height) / 2f).roundToInt()),
        dstSize = IntSize(width, height),
        alpha = alpha,
        colorFilter = filter,
    )
}

/** 병 뒤의 빛이 번지는 크기 (병 높이에 대한 비율). */
private const val JAR_GLOW = 0.95f

private const val PHONE_FEW = 3
private const val PHONE_MANY = 4
private const val WIDE_FEW = 5
private const val WIDE_MANY = 7
private val NarrowPhone = 350.dp

/** 병 줄의 양옆 여백. 칸 안에서 병이 가운데에 서므로 글의 여백([SIDE_PADDING])보다 좁다. */
internal val GridSide = 16.dp

/** 마개가 병 입구 위로 올라오는 자리. */
private val CorkRoom = 14.dp
private val RowGap = 22.dp

private val ChoiceSide = 11.dp
private val ChoiceTop = 10.dp
private val ChoiceWidest = 160.dp

private val YearText = 20.textDp
private val YearLine = 26.textDp
private val NameText = 13.textDp
private val NameLine = 18.textDp
private val NameGap = 10.dp
private val NameSide = 3.dp
private val PeriodText = 11.textDp
private val PeriodLine = 16.textDp
