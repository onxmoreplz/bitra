package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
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
 * 다이어리 위쪽의 목표 카드 (2026-12-14, 시안 B "책갈피 카드"): 이 달의 목표 한 줄 (평생 목표는 2026-12-14 에 뺐다).
 * 줄을 누르면 고치는 창이 열린다. 비어 있으면 적어 보라는 흐린 안내만 보인다.
 */
@Composable
internal fun GoalCard(
    month: YearMonth,
    goals: DiaryGoals,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = goals.monthGoal(month)
    Surface(
        shape = CardShape,
        color = PaperCream,
        border = BorderStroke(width = 1.dp, color = PaperEdge),
        shadowElevation = CardElevation,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box {
            Text(
                text = text.ifEmpty { stringResource(R.string.diary_goal_hint_month) },
                style = MaterialTheme.typography.bodyLarge,
                color = if (text.isEmpty()) HintInk else MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onEdit)
                    .padding(start = RowPadding, end = TextEnd, top = CardPadding, bottom = CardPadding),
            )
            Ribbon(modifier = Modifier.align(Alignment.TopEnd).padding(end = RibbonEnd))
        }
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
            // 양옆 가장자리를 따라 가는 박음질 (2026-12-15 시안)
            val dashes = PathEffect.dashPathEffect(floatArrayOf(STITCH_DASH, STITCH_GAP))
            val inset = size.width * STITCH_INSET
            for (x in listOf(inset, size.width - inset)) {
                drawLine(RibbonStitch, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f, pathEffect = dashes)
            }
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
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(DialogCorner), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(DialogPadding), verticalArrangement = Arrangement.spacedBy(RowPadding)) {
                BitraTextField(
                    value = edit.text,
                    onValueChange = onTextChange,
                    label = stringResource(R.string.diary_goal_month, monthName),
                    placeholder = stringResource(R.string.diary_goal_hint_month),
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

private val CardShape = RoundedCornerShape(18.dp)
private val CardElevation = 3.dp
private val RowPadding = 16.dp
private val CardPadding = 20.dp
private val TextEnd = 64.dp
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
private val PaperCream = Color(0xFFFCF6ED)
private val PaperEdge = Color(0xFFF2EBDD)
private val HintInk = Color(0xFF6B5F55)
private val RibbonStitch = Color(0x66FFF1DC)
private const val STITCH_DASH = 3f
private const val STITCH_GAP = 3f
private const val STITCH_INSET = 0.14f
private const val SHADOW_SHIFT = 2f
private const val TWILL_STEP = 3f
private const val FOLD_RATIO = 0.18f
