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
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.DotGap
import com.habittracker.bitra.core.designsystem.component.PickedDot
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.WIDE_SHELF_BREAKPOINT_DP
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
            .padding(horizontal = SIDE_PADDING - ChoiceSide)
            .padding(bottom = ChoicesBottom),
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

/** 벽감 병의 크기: 벽감의 폭([width])을 나눈 칸의 수, 100알 병의 높이, 벽감이 열린 높이. */
@Immutable
internal class JarShelfPlan(val columns: Int, width: Dp) {
    private val cell: Dp = width / columns
    val jarHeight: Dp = (cell * JAR_TO_CELL).coerceAtMost(TallestJar)
    val opening: Dp = jarHeight + CorkRoom + HeadRoom

    /** 칸이 좁으면 "11/16 – 12/20" 이 한 줄에 들어가게 줄인다. */
    val periodText: TextUnit = if (cell < RoomyCell) SmallPeriodText else PeriodText
}

/** 병이 선 벽감 하나와 그 아래 벽에 적은 이름들. 그 해의 첫 줄이면 위에 해를 적는다. */
@Composable
internal fun JarRow(
    line: JarLine,
    plan: JarShelfPlan,
    look: JarShelfLook,
    zone: ZoneId,
    /** 한 습관만 보는 중이면 이름 대신 몇 번째 병인지 적는다. */
    numbered: Boolean,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(bottom = RowGap)) {
        line.year?.let {
            Text(
                text = it.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = YearText, lineHeight = YearLine),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = YearGap).semantics { heading() },
            )
        }
        Box {
            Spacer(modifier = Modifier.fillMaxWidth().height(plan.opening).alcove(look.alcove, look.light))
            Row {
                line.jars.forEach { jar ->
                    // 습관을 골라 줄이 다시 짜일 때 앞서 그 자리에 있던 병 그림이 남지 않게 병마다 따로 기억한다
                    key(jar.key) {
                        JarCell(
                            jar = jar,
                            name = if (numbered) stringResource(R.string.archive_jar_nth, jar.number) else jar.title,
                            period = rememberShortPeriod(jar, zone),
                            plan = plan,
                            look = look,
                            onClick = { onOpen(jar.key) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                val empty = plan.columns - line.jars.size
                if (empty > 0) Spacer(modifier = Modifier.weight(empty.toFloat()))
            }
        }
    }
}

/** 병의 벽감 하나를 그리는 데 드는 그림과 빛. */
@Immutable
internal class JarShelfLook(val alcove: AlcovePictures, val floorShadow: ImageBitmap, val light: RoomLight)

@Composable
private fun JarCell(
    jar: ArchivedJarUi,
    name: String,
    period: String,
    plan: JarShelfPlan,
    look: JarShelfLook,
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
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier.height(plan.opening).padding(bottom = JarLift),
        ) {
            JarPicture(jar = jar, tallest = plan.jarHeight, floorShadow = look.floorShadow, light = look.light)
        }
        JarName(name, period, plan.periodText, Modifier.padding(top = StoneFace + NameGap))
    }
}

/** 벽감 아래 벽에 적은 습관 이름과 병을 채운 기간. */
@Composable
private fun JarName(name: String, period: String, periodText: TextUnit, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = NameText, lineHeight = NameLine),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 3.dp),
        )
        Text(
            text = period,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = periodText, lineHeight = PeriodLine),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(top = 1.dp),
        )
    }
}

/**
 * 병 그림 한 장과 바닥 그림자. 같은 모습의 병은 비트맵 하나를 나눠 써서 한 화면에 수십 개가 있어도 가볍다
 * ([SealedJarImages]). [tallest] 는 100알 병의 높이고 작은 병은 그만큼 낮게, 같은 바닥에 선다.
 */
@Composable
private fun JarPicture(jar: ArchivedJarUi, tallest: Dp, floorShadow: ImageBitmap, light: RoomLight) {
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
            .floorShadow(floorShadow, jarHeight) { shown * (1f - NIGHT_FADE * light.darkness) },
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

private const val PHONE_FEW = 3
private const val PHONE_MANY = 4
private const val WIDE_FEW = 5
private const val WIDE_MANY = 7
private val NarrowPhone = 350.dp

/** 병 높이 ÷ 칸 너비. 넓은 칸에서는 [TallestJar] 에서 멈춘다. */
private const val JAR_TO_CELL = 1f
private val TallestJar = 120.dp

/** 마개가 병 입구 위로 올라오는 자리. */
private val CorkRoom = 14.dp
private val HeadRoom = 32.dp

private val ChoiceSide = 11.dp
private val ChoicesBottom = 14.dp
private val ChoiceTop = 10.dp
private val ChoiceWidest = 160.dp

/** 병은 돌의 앞 모서리보다 이만큼 안쪽에 선다. */
private val JarLift = 3.dp

private val RowGap = 28.dp
private val YearGap = 10.dp
private val YearText = 14.textDp
private val YearLine = 20.textDp
private val NameGap = 9.dp
private val NameText = 13.textDp
private val NameLine = 18.textDp
private val PeriodText = 11.textDp
private val SmallPeriodText = 10.textDp
private val RoomyCell = 92.dp
private val PeriodLine = 15.textDp
