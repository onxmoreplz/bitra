package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.PlankFace
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.drawNightHalo
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.jarscene.BeadColors
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.cachedSettledPile
import com.habittracker.bitra.core.jarscene.drawJarTag
import com.habittracker.bitra.core.jarscene.settledPile
import kotlin.math.roundToInt

/**
 * 선반 위의 병 하나. 위에서부터 이름 → 담은 수, 그 아래에 병.
 * 오늘 담은 병은 뒤의 벽에 따뜻한 불이 켜지고 제 색으로 또렷하게, 아직 안 담은 병은 불이 꺼진 듯 색을 덜어 보여
 * 하루 동안 책장이 점점 밝아지게 한다 (색만으로 구분하지 않도록 "오늘" 글줄을 함께 둔다).
 */
@Composable
internal fun ShelfJar(
    habit: HabitCardUi,
    art: ShelfJarArt,
    light: RoomLight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = habit.todayBeads > 0
    // 오늘 담았는지는 글줄 대신 병의 이름표·밝기로 보이므로, 화면 읽기에는 말로 알린다
    val todayState = if (done) {
        stringResource(R.string.habit_list_today_beads, habit.todayBeads)
    } else {
        stringResource(R.string.habit_list_today_none)
    }
    val withPartner = habit.shared?.partnerName?.let { stringResource(R.string.habit_list_shared_with, it) }
    // 이름표는 병이 다 나타난 뒤에 서서히 뜬다 (2026-12-15, 병이 로딩 중일 때 체크만 먼저 보이던 것을 고침)
    // 스크롤로 화면 밖에 나갔다 돌아와도 기억해, 로딩과 서서히 나타나는 연출을 되풀이하지 않는다 (2026-12-18)
    var jarShown by rememberSaveable(habit.id, habit.jarCapacity) { mutableStateOf(false) }
    val shownBefore = remember(habit.id, habit.jarCapacity) { jarShown }
    val tagAlpha by animateFloatAsState(
        targetValue = if (done && jarShown) 1f else 0f,
        animationSpec = tween(durationMillis = TAG_FADE_MILLIS),
        label = "jarTagAlpha",
    )
    // 벽 그림자도 병이 다 나타난 뒤에 뜬다 (병보다 먼저 허공에 보이지 않게)
    val shownAlpha by animateFloatAsState(
        targetValue = if (jarShown) 1f else 0f,
        animationSpec = tween(durationMillis = TAG_FADE_MILLIS),
        label = "jarShownAlpha",
    )
    // 코스터와 벽 그림자는 눌림 영역(둥글게 잘리는 Column) 밖, 병 칸 전체 상자에 그린다: 안에 그리면 가장자리가 잘렸다
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier.jarBackdrop(
            art = art,
            light = light,
            jarScale = JarSceneLayout.jarScale(habit.jarCapacity),
            shown = { shownAlpha },
            today = { tagAlpha },
        ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    onClickLabel = stringResource(R.string.habit_list_open),
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics { stateDescription = listOfNotNull(withPartner, todayState).joinToString() },
        ) {
            JarCaption(habit = habit, light = light)
            ShelfJarBody(
                habit = habit,
                lit = done,
                art = art,
                light = light,
                tagAlpha = { tagAlpha },
                shownBefore = shownBefore,
                onShow = { jarShown = true },
            )
        }
        // 함께 채우는 병의 몫은 판자 앞에 알약으로 얹는다 (2026-12-14 시안). 눌림 영역 밖이라 병을 둘러싼 clip 에 잘리지 않는다
        habit.shared?.let { SharedCountPill(it, modifier = Modifier.offset(y = SHARED_PILL_DROP)) }
    }
}

/** 병 그림과 구슬. 오늘 담은 병만 병목에 삼끈 나비 매듭과 종이 이름표를 건다 (2026-12-10, 2026-12-16 시안). */
@Composable
private fun ShelfJarBody(
    habit: HabitCardUi,
    lit: Boolean,
    art: ShelfJarArt,
    light: RoomLight,
    tagAlpha: () -> Float,
    shownBefore: Boolean,
    onShow: () -> Unit,
) {
    // 100알 병은 실제 구슬 수만큼 쌓은 더미를 쓴다. 100알 더미의 앞쪽 N알을 잘라 쓰면 상세 화면과 모양이 달랐다.
    // 같은 수의 더미는 캐시를 나눠 쓴다 (2026-12-22)
    val count = habit.beadsInCurrentJar
    val needsPile = habit.jarCapacity == SETTLED_CAPACITY && count > 0
    val pile by produceState(
        initialValue = cachedSettledPile(count).takeIf { needsPile },
        key1 = count,
        key2 = needsPile,
    ) { value = if (needsPile) settledPile(count) else null }
    val width = SHELF_JAR_WIDTH * JarSceneLayout.jarScale(habit.jarCapacity)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            // 병이 작아도 칸은 그대로 두어, 한 줄에 놓인 이름들의 높이가 나란하다
            .size(SHELF_JAR_WIDTH, shelfJarVisible(SHELF_JAR_WIDTH))
            .wrapContentSize(Alignment.BottomCenter)
            .size(width, shelfJarVisible(width))
            .litBy(light, near = true)
            .jarOnShelf(lit = lit, art = art, tagAlpha = tagAlpha),
    ) {
        // 100알 병은 미리 쌓아 둔 더미가 준비된 뒤에 그린다. 준비 전에 그리면 구슬이 하나씩 떨어지며 생긴다 (2026-12-10)
        if (!needsPile || pile != null) {
            JarStill(
                beadCount = habit.beadsInCurrentJar,
                beadStyle = habit.beadStyle,
                capacity = habit.jarCapacity,
                sealed = false,
                pile = pile,
                loading = { ShelfJarLoading() },
                onShow = onShow,
                skipIntro = shownBefore,
                beadColors = remember(habit.beadStyle, count, habit.eventBeads) {
                    BeadColors(habit.beadStyle.colorsFor(count), habit.eventBeads)
                },
                modifier = Modifier
                    .wrapContentSize(Alignment.TopCenter, unbounded = true)
                    .width(width)
                    .offset(y = -width * SHELF_JAR_RISE),
            )
        } else {
            ShelfJarLoading()
        }
    }
}

/** 병 그림과 구슬이 준비되는 동안 그 자리에 보이는 로딩 병. */
@Composable
private fun ShelfJarLoading(modifier: Modifier = Modifier) {
    BitraLoadingIndicator(
        contentDescription = stringResource(R.string.habit_list_loading),
        size = SHELF_LOADING_SIZE,
        modifier = modifier,
    )
}

/**
 * 병 칸 뒤에 까는 것 (2026-12-16 시안): 왼쪽 위 빛에 오른쪽 벽으로 지는 흐린 병 그림자와 병 밑의 황마 코스터.
 * 병 칸 상자의 아래가 병 상자의 아래와 같고(BottomCenter), 병 그림의 자리는 `JarCanvas` 의 투영과 같은 계산이다:
 * 병 그림 높이 1000px 이 [shelfJarVisible] − [FLOOR_GAP] 에 맞고, 그림의 밑면(980px)이 바닥선에,
 * 그림 x 320px 가 가운데에 온다.
 */
private fun Modifier.jarBackdrop(
    art: ShelfJarArt,
    light: RoomLight,
    jarScale: Float,
    shown: () -> Float,
    today: () -> Float,
): Modifier = drawBehind {
    val floor = size.height - FLOOR_GAP.toPx()
    drawNightHalo(floor, shelfJarVisible(SHELF_JAR_WIDTH * jarScale).toPx(), light.darkness * shown())
    drawTodayLight(floor, shelfJarVisible(SHELF_JAR_WIDTH * jarScale).toPx(), today() * (1f - light.darkness * NIGHT_EASE))
    val scale = (shelfJarVisible(SHELF_JAR_WIDTH * jarScale) - FLOOR_GAP).toPx() / GLASS_IMAGE_HEIGHT
    val glassLeft = size.width / 2f - GLASS_CENTER_X * scale
    val glassTop = floor - GLASS_SILL_Y * scale
    // 벽 그림자: 판자 윗면 뒤쪽 모서리 위까지만 (판자 위에 걸치지 않게). 오른쪽은 옆 칸으로 넘어간다
    clipRect(right = size.width * 2f, bottom = floor - PlankFace.toPx() * WALL_SHADOW_CLIP) {
        drawImage(
            image = art.wallShadow,
            dstOffset = IntOffset(
                (glassLeft + WALL_SHADOW_DX.toPx() * jarScale).roundToInt(),
                (glassTop - WALL_SHADOW_DY.toPx() * jarScale).roundToInt(),
            ),
            dstSize = IntSize((GLASS_IMAGE_WIDTH * scale).roundToInt(), (GLASS_IMAGE_HEIGHT * scale).roundToInt()),
            alpha = WALL_SHADOW_ALPHA * light.sun * shown(),
            filterQuality = FilterQuality.Medium,
        )
    }
    // 코스터: 그림 60dp × 14dp, 윗면 타원 가운데가 그림 위에서 5.5dp
    val coasterWidth = COASTER_WIDTH.toPx() * jarScale
    val coasterHeight = coasterWidth * art.coaster.height / art.coaster.width
    drawImage(
        image = art.coaster,
        dstOffset = IntOffset(
            ((size.width - coasterWidth) / 2f).roundToInt(),
            (floor - coasterHeight * COASTER_CENTER).roundToInt(),
        ),
        dstSize = IntSize(coasterWidth.roundToInt(), coasterHeight.roundToInt()),
        colorFilter = light.filter(near = true),
        filterQuality = FilterQuality.High,
    )
}

/**
 * 병이 코스터 위에 서 있는 느낌: 병 밑의 작은 접촉 그림자, 오늘 담은 병은 병목의 끈과 이름표.
 * 안 담은 병은 색을 덜어 둔다 (2027-01-01 사용자 요청, 이름표만으로는 구분이 덜 되던 것). 담으면 색이 돌아온다.
 */
private fun Modifier.jarOnShelf(
    lit: Boolean,
    art: ShelfJarArt,
    tagAlpha: () -> Float,
): Modifier = this
    .drawBehind {
        val floor = size.height - FLOOR_GAP.toPx()
        val height = JAR_SHADOW_HEIGHT.toPx()
        drawOval(
            color = ContactShadow,
            topLeft = Offset(size.width * SHADOW_INSET, floor - height * JAR_SHADOW_LIFT),
            size = Size(size.width * (1f - SHADOW_INSET - SHADOW_INSET), height),
        )
    }
    .drawWithContent {
        val asleep = if (lit) 1f - tagAlpha() else 1f
        if (asleep > 0f) drawAsleep(asleep) else drawContent()
        // 오늘 담은 병만 끈과 이름표를 건다. 안 담은 병은 끈도 없다 (2026-12-16 시안)
        drawJarTag(art.tag, tagAlpha())
    }

/** 오늘 담은 병 뒤의 벽에 켜진 불. 한낮의 밝은 벽에서도 보이게 호박빛이다. */
private fun DrawScope.drawTodayLight(floor: Float, height: Float, amount: Float) {
    if (amount == 0f) return
    val center = Offset(size.width / 2f, floor - height * LIGHT_RISE)
    val radius = height * LIGHT_REACH
    drawCircle(
        brush = Brush.radialGradient(
            0f to TodayLight.copy(alpha = LIGHT_ALPHA * amount),
            LIGHT_CORE to TodayLight.copy(alpha = LIGHT_ALPHA * LIGHT_SOFT * amount),
            1f to TodayLight.copy(alpha = 0f),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/** 불이 꺼진 병: [amount] 만큼 색과 또렷함을 던다. */
private fun ContentDrawScope.drawAsleep(amount: Float) {
    val layer = Paint().apply {
        alpha = 1f - ASLEEP_FADE * amount
        colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1f - ASLEEP_GREY * amount) })
    }
    // 병 그림은 칸보다 조금 넘쳐 그려진다
    val bounds = Rect(Offset.Zero, size).inflate(size.maxDimension)
    drawIntoCanvas { it.saveLayer(bounds, layer) }
    drawContent()
    drawIntoCanvas { it.restore() }
}

private const val SETTLED_CAPACITY = 100
private const val TAG_FADE_MILLIS = 300
private val SHELF_LOADING_SIZE = 30.dp

private val SHELF_JAR_WIDTH = 104.dp
private const val SHELF_JAR_ASPECT = 300f / 220f

/** 병 그림 상자를 칸 위로 걸치게 올리는 높이 (상자 폭의 배수). */
private const val SHELF_JAR_RISE =
    SHELF_JAR_ASPECT * (JarSceneLayout.FLOOR_FRACTION - JarSceneLayout.JAR_HEIGHT_FRACTION)

/** 병 그림 상자의 폭이 [width] 일 때 병이 서는 칸의 높이. */
private fun shelfJarVisible(width: Dp): Dp =
    width * SHELF_JAR_ASPECT * JarSceneLayout.JAR_HEIGHT_FRACTION + FLOOR_GAP

private val SHARED_PILL_DROP = 14.dp
private const val ASLEEP_FADE = 0.16f

/** 이보다 색을 빼면 나무 구슬과 흰 구슬이 똑같이 잿빛이 되어, 함께 채우는 병에서 누구 것인지 모른다. */
private const val ASLEEP_GREY = 0.35f

private val TodayLight = Color(0xFFFFB95E)
private const val LIGHT_ALPHA = 0.62f

/** 밤에는 어두운 벽에서 더 밝아 보여 그만큼 덜 켠다. */
private const val NIGHT_EASE = 0.35f
private const val LIGHT_CORE = 0.45f
private const val LIGHT_SOFT = 0.5f
private const val LIGHT_RISE = 0.48f
private const val LIGHT_REACH = 0.86f
private const val SHADOW_INSET = 0.34f
private val JAR_SHADOW_HEIGHT = 6.dp
private const val JAR_SHADOW_LIFT = 0.7f

/** 병 그림의 바닥선이 병 상자 아래에서 떨어진 거리 ([shelfJarVisible] 에 덧붙인다). */
private val FLOOR_GAP = 4.dp
private val ContactShadow = Color(0x2E000000)

/** 코스터 그림 폭(윗면 지름은 그 90%). 병 그림 밑동보다 한 둘레 넓다. */
private val COASTER_WIDTH = 57.dp
private const val COASTER_CENTER = 5.5f / 14f

// 병 그림(jar_glass.webp, 640×1000)의 기준점 — JarCanvas 와 같은 값
private const val GLASS_IMAGE_WIDTH = 640f
private const val GLASS_IMAGE_HEIGHT = 1000f
private const val GLASS_CENTER_X = 320f
private const val GLASS_SILL_Y = 980f
private val WALL_SHADOW_DX = 16.dp
private val WALL_SHADOW_DY = (-4).dp
private const val WALL_SHADOW_ALPHA = 0.14f
private const val WALL_SHADOW_CLIP = 0.55f
