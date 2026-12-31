package com.habittracker.bitra.feature.archive

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import com.habittracker.bitra.core.designsystem.component.drawNightHalo
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.component.pickedInk
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.JAR_BITMAP_ASPECT
import com.habittracker.bitra.core.jarscene.JAR_BITMAP_FLOOR
import com.habittracker.bitra.core.jarscene.JAR_BITMAP_VISIBLE
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.SealedJar
import com.habittracker.bitra.core.jarscene.SealedJarImages
import java.time.ZoneId
import kotlin.math.roundToInt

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
 * 책장의 한 층 (2026-12-31). 병만 세우고 이름과 기간은 병을 눌러 연 화면에서 본다. 첫 층([underRoof])은 둥근 지붕 아래라
 * 병이 가운데에 모인다. 채운 해가 바뀌는 병 앞에는 선반에 해를 새기고, 마지막 층에 빈 칸이 남으면 오른쪽 끝에 구슬 그릇을 둔다.
 */
@Composable
internal fun JarRow(
    line: JarLine,
    index: Int,
    plan: ArchPlan,
    look: JarShelfLook,
    zone: ZoneId,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val underRoof = index == 0
    val art = if (underRoof) {
        Modifier.height(plan.roofHeight).archRoof(look.arch.roof, plan, look.light)
    } else {
        Modifier.height(plan.bayHeight).archBay(look.arch.bay(index - 1), plan, look.light)
    }
    Row(
        horizontalArrangement = if (underRoof) Arrangement.Center else Arrangement.Start,
        modifier = modifier.fillMaxWidth().then(art).padding(horizontal = plan.inside),
    ) {
        line.jars.forEach { (jar, year) ->
            // 습관을 골라 줄이 다시 짜일 때 앞서 그 자리에 있던 병 그림이 남지 않게 병마다 따로 기억한다
            key(jar.key) {
                JarCell(
                    jar = jar,
                    year = year,
                    period = rememberShortPeriod(jar, zone),
                    look = look.copy(floorShadow = look.floorShadow.takeUnless { underRoof }),
                    plan = plan,
                    onClick = { onOpen(jar.key) },
                )
            }
        }
        if (!underRoof && line.jars.size < plan.columns) {
            Spacer(modifier = Modifier.weight(1f))
            Bowl(look = look, plan = plan, modifier = Modifier.width(plan.cell).fillMaxHeight())
        }
    }
}

/** 병이 하나도 없을 때 지붕 아래에 적는 글. */
@Composable
internal fun EmptyRoof(plan: ArchPlan, look: JarShelfLook, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(plan.roofHeight)
            .archRoof(look.arch.roof, plan, look.light)
            .padding(horizontal = plan.inside),
    ) {
        Text(
            text = stringResource(R.string.archive_empty_hint),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = EmptyText,
                lineHeight = EmptyLine,
                shadow = Shadow(color = OnOakShade, blurRadius = EMPTY_BLUR),
            ),
            color = OnOak,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = EmptyDrop),
        )
    }
}

/** 책장 한 층을 그리는 데 드는 그림과 빛. [floorShadow] 는 선반 윗면이 보이지 않는 지붕 아래에서는 없다. */
@Immutable
internal data class JarShelfLook(val arch: ArchImages, val floorShadow: ImageBitmap?, val light: RoomLight)

/** 병이 없는 칸에 두는 구슬 그릇. 누르는 것이 아니다. */
@Composable
private fun Bowl(look: JarShelfLook, plan: ArchPlan, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.litBy(look.light, near = true).drawBehind {
            val scale = plan.jarHeight / BowlJar
            val foot = size.height - (plan.shelf + JarLift).toPx()
            drawArt(
                image = look.arch.bowl,
                topLeft = Offset(center.x - (BowlCentre * scale).toPx(), foot - (BowlFoot * scale).toPx()),
                width = (BowlWidth * scale).toPx(),
            )
        },
    )
}

@Composable
private fun JarCell(
    jar: ArchivedJarUi,
    year: Int?,
    period: String,
    look: JarShelfLook,
    plan: ArchPlan,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState())
    val notes = pluralStringResource(R.plurals.archive_jar_notes, jar.notes.size, jar.notes.size)
    val description = stringResource(R.string.archive_jar_description, jar.title, jar.number, period) + ", " + notes
    Column(
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(plan.cell)
            .fillMaxHeight()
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
        JarPicture(jar = jar, tallest = plan.jarHeight, floorShadow = look.floorShadow, light = look.light)
        // 병은 선반 앞 모서리보다 조금 안쪽에 선다. 지붕 아래는 눈높이가 낮아 앞 모서리에 바로 닿아 보인다
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier.height(plan.shelf + if (look.floorShadow == null) 0.dp else JarLift),
        ) {
            if (year != null) EngravedYear(year = year, shelf = plan.shelf)
        }
    }
}

/** 선반 앞면에 새긴 작은 해. */
@Composable
private fun EngravedYear(year: Int, shelf: Dp) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.height(shelf)) {
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = YearText, lineHeight = YearText),
            color = Engraved.now,
            maxLines = 1,
        )
    }
}

/**
 * 병 그림 한 장과 바닥 그림자. 같은 모습의 병은 비트맵 하나를 나눠 써서 한 화면에 수십 개가 있어도 가볍다
 * ([SealedJarImages]). [tallest] 는 100알 병의 높이고 작은 병은 그만큼 낮게, 같은 바닥에 선다.
 */
@Composable
private fun JarPicture(jar: ArchivedJarUi, tallest: Dp, floorShadow: ImageBitmap?, light: RoomLight) {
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
            .height(tallest * (1f + CORK_ROOM))
            .drawBehind { drawNightHalo(size.height, jarHeight.toPx() * JAR_GLOW, light.darkness * shown) }
            .then(if (floorShadow == null) Modifier else Modifier.floorShadow(floorShadow, jarHeight) { shown }),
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

/** 마개가 병 입구 위로 올라오는 자리 (병 높이에 대한 비율). */
private const val CORK_ROOM = 0.12f

/** 병 밑면은 선반 앞 모서리보다 이만큼 안쪽(위)에 있다. */
private val JarLift = 3.dp

private val ChoiceSide = 11.dp
private val ChoiceTop = 10.dp
private val ChoiceWidest = 160.dp

private val YearText = 8.textDp
private val EmptyText = 14.textDp
private val EmptyLine = 21.textDp
private val EmptyDrop = 26.dp

/** 나무에 새긴 글자. 밤에는 앞면이 어두워져 밝은 글자다. */
internal val Engraved = DayNight(day = Color(0xFF432B1B), night = NightTones.Soft)

/** 나뭇결 위에 적는 글은 밝은 글자에 옅은 그늘을 둘러, 볕이 든 곳과 그늘진 곳 어디서나 읽힌다. */
private val OnOak = Color(0xFFFFF6E6)
private val OnOakShade = Color(0xB32B1A0E)
private const val EMPTY_BLUR = 9f

// 그릇 그림 (114×76dp): 그릇의 밑은 왼쪽에서 52dp, 위에서 66dp. 병 높이에 맞춰 함께 줄인다
private val BowlWidth = 114.dp
private val BowlCentre = 52.dp
private val BowlFoot = 66.dp
private val BowlJar = 112.dp
