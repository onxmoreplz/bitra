package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * 숫자 하나를 고르는 동그라미 (하루 최대 구슬, 2026-12-16 시안): 고른 것은 원목색 바탕·흰 글자·그림자, 나머지는 흰 바탕·옅은 테.
 * 새 병 화면과 병 수정 화면이 같이 쓴다.
 */
@Composable
internal fun BitraNumberCircle(
    value: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = if (selected) {
        Modifier.shadow(4.dp, CircleShape, ambientColor = CircleShadow, spotColor = CircleShadow)
            .background(CirclePicked, CircleShape)
    } else {
        Modifier.background(Color.White, CircleShape).border(1.dp, CircleEdge, CircleShape)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(CIRCLE_SIZE)
            .then(look)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
        )
    }
}

private val CIRCLE_SIZE = 44.dp
private val CirclePicked = Color(0xFFC2A383)
private val CircleEdge = Color(0xFFE5E2DE)
private val CircleShadow = Color(0x668F6147)
