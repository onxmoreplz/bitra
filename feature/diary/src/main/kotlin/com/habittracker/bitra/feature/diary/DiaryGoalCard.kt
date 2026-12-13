package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.model.DiaryGoals
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * 다이어리 위쪽의 목표 카드 (2026-12-14, 시안 B "책갈피 카드"): 평생 목표와 이 달의 목표 두 줄.
 * 줄을 누르면 고치는 창이 열린다. 비어 있으면 적어 보라는 흐린 안내만 보인다.
 */
@Composable
internal fun GoalCard(
    month: YearMonth,
    goals: DiaryGoals,
    onEdit: (GoalKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.getDefault()
    val monthName = remember(month, locale) { month.month.getDisplayName(TextStyle.FULL, locale) }
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(width = 1.dp, color = OakBorder),
        shadowElevation = CardElevation,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box {
            Column {
                GoalRow(
                    label = stringResource(R.string.diary_goal_lifetime),
                    text = goals.lifetime,
                    hint = stringResource(R.string.diary_goal_hint_lifetime),
                    onClick = { onEdit(GoalKind.Lifetime) },
                )
                HorizontalDivider(color = PaperLine, modifier = Modifier.padding(horizontal = RowPadding))
                GoalRow(
                    label = stringResource(R.string.diary_goal_month, monthName),
                    text = goals.monthGoal(month),
                    hint = stringResource(R.string.diary_goal_hint_month),
                    onClick = { onEdit(GoalKind.Monthly) },
                )
            }
            Ribbon(modifier = Modifier.align(Alignment.TopEnd).padding(end = RibbonEnd))
        }
    }
}

@Composable
private fun GoalRow(label: String, text: String, hint: String, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(RowGap),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = RowPadding, vertical = RowPadding),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = WalnutInk,
            modifier = Modifier
                .clip(CircleShape)
                .background(OakChip)
                .padding(horizontal = ChipPadding, vertical = 2.dp),
        )
        Text(
            text = text.ifEmpty { hint },
            style = MaterialTheme.typography.bodyLarge,
            color = if (text.isEmpty()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 카드 윗변에 걸린 책갈피 (2026-12-14 실사화): 직물 끈처럼 가운데가 밝고 가장자리가 어두운 면,
 * 가는 사선 짜임, 끝의 제비꼬리 홈, 카드 위에 드리운 옅은 그림자를 그린다.
 */
@Composable
private fun Ribbon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = RibbonWidth, height = RibbonHeight)) {
        val notch = size.height * NOTCH_RATIO
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(size.width / 2f, size.height - notch)
            lineTo(0f, size.height)
            close()
        }
        translate(left = SHADOW_SHIFT, top = SHADOW_SHIFT) { drawPath(path, RibbonShadow) }
        drawPath(
            path,
            Brush.horizontalGradient(listOf(RibbonEdge, RibbonLight, RibbonEdge), startX = 0f, endX = size.width),
        )
        clipPath(path) {
            var y = -size.width
            while (y < size.height) {
                drawLine(RibbonThread, Offset(0f, y + size.width), Offset(size.width, y), strokeWidth = 1f)
                y += TWILL_STEP
            }
            drawRect(Brush.verticalGradient(listOf(RibbonFold, Color.Transparent), endY = size.height * FOLD_RATIO))
        }
    }
}

@Composable
internal fun DiaryGoalDialog(state: DiaryListState, onIntent: (DiaryListIntent) -> Unit) {
    state.goalEdit?.let { edit ->
        GoalEditDialog(
            edit = edit,
            onTextChange = { onIntent(DiaryListIntent.ChangeGoalText(it)) },
            onSave = { onIntent(DiaryListIntent.SaveGoal) },
            onDismiss = { onIntent(DiaryListIntent.DismissGoalEdit) },
        )
    }
}

/** 목표 고치기 창: 한 줄 입력, 저장. 빈 글로 저장하면 목표를 지운다. */
@Composable
private fun GoalEditDialog(
    edit: GoalEdit,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val locale = Locale.getDefault()
    val monthName = remember(edit.month, locale) { edit.month.month.getDisplayName(TextStyle.FULL, locale) }
    val isLifetime = edit.kind == GoalKind.Lifetime
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(DialogCorner), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(DialogPadding), verticalArrangement = Arrangement.spacedBy(RowPadding)) {
                BitraTextField(
                    value = edit.text,
                    onValueChange = onTextChange,
                    label = if (isLifetime) {
                        stringResource(R.string.diary_goal_lifetime)
                    } else {
                        stringResource(R.string.diary_goal_month, monthName)
                    },
                    placeholder = stringResource(
                        if (isLifetime) R.string.diary_goal_hint_lifetime else R.string.diary_goal_hint_month,
                    ),
                    maxLength = DiaryGoals.MAX_LENGTH,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    BitraButton(text = stringResource(R.string.diary_goal_save), onClick = onSave)
                }
            }
        }
    }
}

private val CardShape = RoundedCornerShape(16.dp)
private val CardElevation = 2.dp
private val RowPadding = 16.dp
private val RowGap = 6.dp
private val ChipPadding = 10.dp
private val RibbonWidth = 22.dp
private val RibbonHeight = 34.dp
private val RibbonEnd = 20.dp
private val DialogCorner = 20.dp
private val DialogPadding = 20.dp
private const val NOTCH_RATIO = 0.25f
private val RibbonLight = Color(0xFF9E7556)
private val RibbonEdge = Color(0xFF6B4A33)
private val RibbonShadow = Color(0x33000000)
private val RibbonThread = Color(0x24FFFFFF)
private val RibbonFold = Color(0x40000000)
private const val SHADOW_SHIFT = 2f
private const val TWILL_STEP = 3f
private const val FOLD_RATIO = 0.18f
