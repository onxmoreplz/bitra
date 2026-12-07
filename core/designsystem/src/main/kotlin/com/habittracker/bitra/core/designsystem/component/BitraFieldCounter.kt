package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.motion.BitraMotion

/** 남은 글자가 이만큼 이하가 되면 글자 수를 보인다. */
private const val COUNTER_SHOWN_WITHIN = 5

/**
 * 입력칸 아래의 "현재/한도". 한도에 가까워지면 부드럽게 나타나, 글자가 말없이 잘리지 않게 한다.
 * 읽어 주는 소리는 한도에 닿았을 때만 있다 (타이핑마다 읽지 않게).
 */
@Composable
internal fun FieldCounter(
    length: Int,
    maxLength: Int,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = length >= maxLength - COUNTER_SHOWN_WITHIN,
        enter = fadeIn(tween(BitraMotion.STATE_MILLIS)) + expandVertically(tween(BitraMotion.STATE_MILLIS)),
        exit = fadeOut(tween(BitraMotion.STATE_MILLIS)) + shrinkVertically(tween(BitraMotion.STATE_MILLIS)),
        modifier = modifier,
    ) {
        Text(
            text = "$length/$maxLength",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 6.dp)
                .semantics { if (length >= maxLength) contentDescription = "$length/$maxLength" },
        )
    }
}
