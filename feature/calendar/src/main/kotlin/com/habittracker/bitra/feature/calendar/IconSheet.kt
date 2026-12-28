package com.habittracker.bitra.feature.calendar

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraSheet
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.alignTextButtonEnd
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.ScheduleKind
import kotlinx.coroutines.launch

/** 달력에 붙일 아이콘을 고르는 창 (2026-12-24, 일정 화면에서 따로 뺐다). 고르면 바로 내려가고, 일정 화면의 아이콘 자리에 놓인다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IconSheet(
    selected: ScheduleKind,
    unlocked: Boolean,
    onChoose: (ScheduleKind) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    BitraSheet(onDismissRequest = onDismiss, sheetState = sheet, modifier = modifier) {
        IconSheetContent(
            selected = selected,
            unlocked = unlocked,
            onChoose = { kind ->
                onChoose(kind)
                scope.launch {
                    sheet.hide()
                    onDismiss()
                }
            },
        )
    }
}

@Composable
internal fun IconSheetContent(
    selected: ScheduleKind,
    unlocked: Boolean,
    onChoose: (ScheduleKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.calendar_form_icon),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.textDp),
                modifier = Modifier.weight(1f),
            )
            when {
                selected.hasIcon -> BitraTextButton(
                    text = stringResource(R.string.calendar_form_icon_remove),
                    onClick = { onChoose(ScheduleKind.EVENT) },
                    modifier = Modifier.alignTextButtonEnd(),
                )
                !unlocked -> Text(
                    text = stringResource(R.string.calendar_form_icon_locked),
                    style = MaterialTheme.typography.bodySmall,
                    color = ClayInk.now,
                )
            }
        }
        IconGroups.forEach { group ->
            Text(
                text = stringResource(group.title),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.textDp),
                color = LabelInk.now,
                modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 4.dp),
            )
            IconGrid(group = group, selected = selected, onChoose = onChoose)
        }
    }
}

@Composable
private fun IconGrid(group: IconGroup, selected: ScheduleKind, onChoose: (ScheduleKind) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.selectableGroup()) {
        group.kinds.chunked(ICONS_PER_ROW).forEach { row ->
            Row {
                row.forEach { kind ->
                    IconPiece(kind, selected = kind == selected, onChoose, modifier = Modifier.weight(1f))
                }
                repeat(ICONS_PER_ROW - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/** 조각과 이름. 고른 것은 일정 화면의 아이콘 자리와 같은 옅은 바탕 위에 놓인다. */
@Composable
private fun IconPiece(
    kind: ScheduleKind,
    selected: Boolean,
    onChoose: (ScheduleKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val piece = CalendarPiece.of(kind) ?: return
    val lift by animateFloatAsState(if (selected) 1f else 0f, label = "iconLift")
    val dish = DishFill.now
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = { onChoose(kind) },
            )
            .padding(vertical = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(DISH).drawBehind {
                drawRoundRect(dish, cornerRadius = CornerRadius(TILE_CORNER.toPx()), alpha = lift)
            },
        ) {
            Image(
                painter = painterResource(piece.image),
                contentDescription = null,
                modifier = Modifier.size(PIECE).graphicsLayer {
                    val scale = 1f + lift * LIFTED
                    scaleX = scale
                    scaleY = scale
                },
            )
        }
        Text(
            text = stringResource(kind.label),
            style = MaterialTheme.typography.bodySmall,
            color = (if (selected) ClayInk else LabelInk).now,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/** 이름을 붙인 아이콘 묶음. */
@Immutable
internal class IconGroup(@StringRes val title: Int, vararg kinds: ScheduleKind) {
    val kinds: List<ScheduleKind> = kinds.toList()
}

/** 고르는 창에 놓는 차례. 처음 것은 고리를 거는 기념일이다. */
internal val IconGroups: List<IconGroup> = listOf(
    IconGroup(
        R.string.calendar_icons_anniversary,
        ScheduleKind.BIRTHDAY,
        ScheduleKind.WEDDING,
        ScheduleKind.DATE,
        ScheduleKind.BABY,
        ScheduleKind.DOG,
        ScheduleKind.CAT,
        ScheduleKind.SPECIAL,
    ),
    IconGroup(
        R.string.calendar_icons_together,
        ScheduleKind.LUNCH,
        ScheduleKind.DINNER,
        ScheduleKind.COFFEE,
        ScheduleKind.DRINK,
        ScheduleKind.MOVIE,
        ScheduleKind.GIFT,
        ScheduleKind.FLOWER,
        ScheduleKind.TRIP,
    ),
    IconGroup(
        R.string.calendar_icons_todo,
        ScheduleKind.HOSPITAL,
        ScheduleKind.HAIR,
        ScheduleKind.WORKOUT,
        ScheduleKind.STUDY,
        ScheduleKind.HOME,
        ScheduleKind.PAYDAY,
    ),
)

private const val ICONS_PER_ROW = 4
private const val LIFTED = 0.08f
private val DISH = 56.dp
private val PIECE = 42.dp
