package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.designsystem.component.rememberOliveStage

/** 올리브나무 둘레에 더하는 눌림 여유 (나무 그림 밖 가장자리까지 누르기 쉽게). */
internal val OliveTapMargin = 12.dp

/**
 * 올리브나무 그림 자리만 눌린다 (2026-12-17). 그림이 가로로 넓은 상자를 채우므로 빈 벽을 눌러 열리지 않게
 * [bounds] 로 나무가 선 자리만 정한다. 화면 읽기에는 누를 수 있는 단추로 알린다.
 */
internal fun Modifier.oliveTappable(
    key: Any,
    description: String,
    bounds: Density.(IntSize) -> Rect,
    onOpen: () -> Unit,
): Modifier = this
    .pointerInput(key) { detectTapGestures { if (bounds(size).contains(it)) onOpen() } }
    .semantics {
        contentDescription = description
        role = Role.Button
        onClick { onOpen(); true }
    }

@Composable
internal fun oliveDescription(stage: Int): String =
    stringResource(R.string.habit_list_olive_description, stage + 1, OliveStages.COUNT)

/** 올리브나무 성장 현황: 지금 단계와 다음 단계까지 남은 시간대 수, 자라는 규칙. */
@Composable
internal fun OliveStatusDialog(activeHours: Int, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val stage = OliveGrowth.stage(activeHours)
    val remaining = OliveGrowth.hoursToNext(activeHours)
    val next = if (remaining == null) {
        stringResource(R.string.habit_list_olive_full)
    } else {
        pluralStringResource(R.plurals.habit_list_olive_next, remaining, remaining)
    }
    val plant = rememberOliveStage(stage)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Image(
                    bitmap = plant,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(140.dp).fillMaxWidth(),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = OliveTrack,
                    modifier = Modifier.padding(top = 10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.habit_list_olive_stage, stage + 1, OliveStages.COUNT),
                        style = MaterialTheme.typography.labelMedium,
                        color = OliveInk,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 18.dp),
                ) {
                    val progressWidth = maxWidth * ((stage + 1f) / OliveStages.COUNT)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(OliveTrack),
                    )
                    Box(
                        modifier = Modifier
                            .width(progressWidth)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(OliveProgress),
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = progressWidth - 3.dp, y = (-1.5).dp)
                            .size(6.dp)
                            .background(OliveProgress, CircleShape),
                    )
                }
                Text(
                    text = next,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OliveInk,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                BitraButton(
                    text = stringResource(R.string.habit_list_olive_ok),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
                )
            }
        }
    }
}

/** 성장 시안의 구간 이름. [stage] 는 0부터다. */
private val STAGE_NAMES = listOf(
    0 to R.string.habit_list_olive_name_sapling,
    3 to R.string.habit_list_olive_name_branching,
    6 to R.string.habit_list_olive_name_young,
    9 to R.string.habit_list_olive_name_lush,
    12 to R.string.habit_list_olive_name_fruit,
    16 to R.string.habit_list_olive_name_mature,
    20 to R.string.habit_list_olive_name_complete,
)

internal fun oliveStageName(stage: Int): Int = STAGE_NAMES.last { stage >= it.first }.second

private val OliveInk = Color(0xFF302923)
private val OliveProgress = Color(0xFF98745C)
private val OliveTrack = Color(0xFFECE6DE)
