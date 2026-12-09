package com.habittracker.bitra.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.JarThumbnail
import com.habittracker.bitra.core.designsystem.theme.Fraunces
import com.habittracker.bitra.core.jarscene.JarScene
import com.habittracker.bitra.core.jarscene.JarSceneState
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import kotlinx.coroutines.delay

private const val CAPACITY = 100
private const val START_COUNT = 97
private const val FIRST_PAGE_STILL_BEADS = 12
private const val FIRST_PAGE_MAX_BEADS = 14
private const val FIRST_PAGE_DROP_MILLIS = 1_300L
private const val FIRST_PAGE_HOLD_MILLIS = 2_200L
private const val SECOND_PAGE_DROP_MILLIS = 1_200L
private const val SECOND_PAGE_SEAL_MILLIS = 1_000L
private const val SECOND_PAGE_HOLD_MILLIS = 2_600L
private const val SHELF_JARS = 2
private val ShelfJarWidth = 40.dp
private val ShelfHeight = 76.dp
private val ShelfGap = 24.dp
private val SecondSceneHeight = 340.dp

/** 병 안 구슬 색: 나무색과 흰색을 번갈아. 상세 화면과 같은 장면을 쓴다. */
private fun alternating(count: Int): List<BeadColor> =
    List(count) { if (it % 2 == 0) BeadColor.WOOD else BeadColor.WHITE }

/**
 * 1장: 빈 병에 구슬이 한 알씩 떨어져 쌓인다. 애니메이션을 끈 사람에게는 쌓인 병 한 장을 보여 준다.
 * 구슬이 떨어지고 부딪히는 연출은 장면(`JarScene`)이 만들고, 여기서는 수만 알려 준다 (MVI-05).
 */
@Composable
internal fun BeadDropScene(animationsOff: Boolean, modifier: Modifier = Modifier) {
    var count by remember { mutableIntStateOf(if (animationsOff) FIRST_PAGE_STILL_BEADS else 0) }
    if (!animationsOff) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(FIRST_PAGE_DROP_MILLIS)
                if (count >= FIRST_PAGE_MAX_BEADS) {
                    delay(FIRST_PAGE_HOLD_MILLIS)
                    count = 0
                } else {
                    count += 1
                }
            }
        }
    }
    JarScene(
        state = quietState(count),
        modifier = modifier.fillMaxSize(),
    )
}

/**
 * 2장: 97알 병에 세 알이 더 담기고, 100알이 되면 뚜껑을 닫아 선반에 놓인다.
 * 애니메이션을 끈 사람에게는 선반에 세 병이 놓인 끝 장면 한 장을 보여 준다.
 */
@Composable
internal fun JarToShelfScene(animationsOff: Boolean, modifier: Modifier = Modifier) {
    var count by remember { mutableIntStateOf(if (animationsOff) CAPACITY else START_COUNT) }
    var sealed by remember { mutableStateOf(animationsOff) }
    var onShelf by remember { mutableStateOf(animationsOff) }
    if (!animationsOff) {
        LaunchedEffect(Unit) {
            while (true) {
                repeat(CAPACITY - START_COUNT) {
                    delay(SECOND_PAGE_DROP_MILLIS)
                    count += 1
                }
                delay(SECOND_PAGE_SEAL_MILLIS)
                sealed = true
                delay(SECOND_PAGE_SEAL_MILLIS)
                onShelf = true
                delay(SECOND_PAGE_HOLD_MILLIS)
                onShelf = false
                sealed = false
                count = START_COUNT
            }
        }
    }
    Column(verticalArrangement = Arrangement.Center, modifier = modifier.fillMaxSize()) {
        // 병 그림 아래 빈칸이 크지 않게 장면 높이를 정해 두고, 남는 공간은 위아래로 나눈다
        JarScene(
            state = quietState(count, sealed = sealed),
            modifier = Modifier.fillMaxWidth().height(SecondSceneHeight),
        )
        JarCount(count = count)
        ShelfRow(onShelf = onShelf, modifier = Modifier.padding(top = 12.dp, bottom = 24.dp))
    }
}

/** 병 아래의 "97/100 → 100/100". */
@Composable
private fun JarCount(count: Int, modifier: Modifier = Modifier) {
    Text(
        text = buildAnnotatedString {
            append(count.toString())
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append("/$CAPACITY") }
        },
        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = Fraunces),
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

/** 선반: 이미 가득 채운 병 둘이 놓여 있고, 방금 닫은 병이 셋째로 놓인다. */
@Composable
private fun ShelfRow(onShelf: Boolean, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(ShelfGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.fillMaxWidth().height(ShelfHeight),
    ) {
        repeat(SHELF_JARS + 1) { index ->
            val shown = index < SHELF_JARS || onShelf
            JarThumbnail(
                beadsInJar = CAPACITY,
                capacity = CAPACITY,
                beadStyle = BeadStyle.ALTERNATING,
                sealed = true,
                modifier = Modifier.width(ShelfJarWidth).alpha(if (shown) 1f else 0f),
            )
        }
    }
}

/** 안내 화면의 병은 소리·진동 없이 조용히 쌓인다. */
private fun quietState(count: Int, sealed: Boolean = false) = JarSceneState(
    beadCount = count,
    beadColors = alternating(CAPACITY),
    beadCapacity = CAPACITY,
    sealed = sealed,
    soundsEnabled = false,
    hapticsEnabled = false,
)
