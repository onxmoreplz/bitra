package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 시안의 선 아이콘들. 글자 기호(‹ › ↗) 대신 같은 굵기의 선으로 그린다.
 * 좌표는 시안 SVG 그대로이고 [BitraIcon.viewBox] 기준이다.
 */
enum class BitraIcon(internal val viewBox: Float, internal val strokeWidth: Float, internal val defaultSize: Dp) {
    /** 뒤로 (20×20). */
    Back(viewBox = 20f, strokeWidth = 2f, defaultSize = 20.dp),

    /** 앞으로 (20×20). 해 넘기기 등. */
    Forward(viewBox = 20f, strokeWidth = 2f, defaultSize = 20.dp),

    /** 줄 끝의 작은 꺾쇠 (16×16). 다른 화면으로 간다. */
    Chevron(viewBox = 16f, strokeWidth = 1.6f, defaultSize = 16.dp),

    /** 바깥 링크 (16×16). 브라우저로 연다. */
    External(viewBox = 16f, strokeWidth = 1.5f, defaultSize = 16.dp),

    /** 사람 (20×20). 로그인 줄. */
    Person(viewBox = 20f, strokeWidth = 1.6f, defaultSize = 20.dp),

    /** 설정: 가는 두 줄과 손잡이 (20×20). */
    Settings(viewBox = 20f, strokeWidth = 1.3f, defaultSize = 24.dp),

    /** 더하기 (20×20). */
    Plus(viewBox = 20f, strokeWidth = 1.6f, defaultSize = 20.dp),

    /** 연필 (20×20). 고치기. */
    Edit(viewBox = 20f, strokeWidth = 1.5f, defaultSize = 18.dp),

    /** 휴지통 (20×20). 지우기. */
    Trash(viewBox = 20f, strokeWidth = 1.5f, defaultSize = 18.dp),

    /** 편지 봉투 (20×20). 초대 코드로 참여. */
    Mail(viewBox = 20f, strokeWidth = 1.3f, defaultSize = 24.dp),

    /** 닫기 X (20×20). 창 오른쪽 위. */
    Close(viewBox = 20f, strokeWidth = 1.6f, defaultSize = 18.dp),
}

@Composable
fun BitraIconImage(
    icon: BitraIcon,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    size: Dp = icon.defaultSize,
) {
    Canvas(modifier = modifier.size(size)) {
        val unit = this.size.width / icon.viewBox
        val stroke = Stroke(width = icon.strokeWidth * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawIcon(icon, unit, tint, stroke)
    }
}

private fun DrawScope.drawIcon(icon: BitraIcon, unit: Float, tint: Color, stroke: Stroke) {
    when (icon) {
        BitraIcon.Settings -> drawSettings(unit, tint, stroke)
        BitraIcon.Person -> drawPerson(unit, tint, stroke)
        else -> iconLines(icon).forEach { drawPolyline(unit, tint, stroke, it) }
    }
}

/** 꺾은선만으로 그리는 아이콘의 선들. 원이 섞인 아이콘(설정·사람)은 따로 그린다. */
private fun iconLines(icon: BitraIcon): List<List<Offset>> = when (icon) {
    BitraIcon.Back -> listOf(BackLine)
    BitraIcon.Forward -> listOf(ForwardLine)
    BitraIcon.Chevron -> listOf(ChevronLine)
    BitraIcon.External -> ExternalLines
    BitraIcon.Edit -> EditLines
    BitraIcon.Trash -> TrashLines
    BitraIcon.Plus -> PlusLines
    BitraIcon.Mail -> MailLines
    BitraIcon.Close -> CloseLines
    BitraIcon.Settings, BitraIcon.Person -> emptyList()
}

/** 설정: 톱니바퀴 (2026-12-10 시안, 슬라이더 모양을 바꿈). */
private fun DrawScope.drawSettings(unit: Float, tint: Color, stroke: Stroke) {
    drawPolyline(unit, tint, stroke, GearOutline)
    drawCircle(tint, radius = GEAR_HUB * unit, center = Offset(GEAR_CENTER, GEAR_CENTER) * unit, style = stroke)
}

private fun DrawScope.drawPerson(unit: Float, tint: Color, stroke: Stroke) {
    drawCircle(tint, radius = PERSON_HEAD * unit, center = PersonHead * unit, style = stroke)
    val body = Path().apply {
        moveTo(PersonBody[0].x * unit, PersonBody[0].y * unit)
        for (i in 1 until PersonBody.size step CUBIC_POINTS) {
            cubicTo(
                PersonBody[i].x * unit, PersonBody[i].y * unit,
                PersonBody[i + 1].x * unit, PersonBody[i + 1].y * unit,
                PersonBody[i + 2].x * unit, PersonBody[i + 2].y * unit,
            )
        }
    }
    drawPath(body, tint, style = stroke)
}

private fun DrawScope.drawPolyline(unit: Float, color: Color, stroke: Stroke, points: List<Offset>) {
    val path = Path()
    points.forEachIndexed { index, point ->
        if (index == 0) path.moveTo(point.x * unit, point.y * unit) else path.lineTo(point.x * unit, point.y * unit)
    }
    drawPath(path, color, style = stroke)
}

// 시안 SVG 좌표 (viewBox 단위)
private val BackLine = listOf(Offset(12.5f, 4f), Offset(6.5f, 10f), Offset(12.5f, 16f))
private val ForwardLine = listOf(Offset(7.5f, 4f), Offset(13.5f, 10f), Offset(7.5f, 16f))
private val ChevronLine = listOf(Offset(6f, 3.5f), Offset(10.5f, 8f), Offset(6f, 12.5f))
private val ExternalLines = listOf(
    listOf(Offset(6f, 3.5f), Offset(12.5f, 3.5f), Offset(12.5f, 10f)),
    listOf(Offset(12.5f, 3.5f), Offset(4f, 12f)),
)
private const val GEAR_TEETH = 8
private const val GEAR_CENTER = 10f
private const val GEAR_ROOT = 6.4f
private const val GEAR_TIP = 8.6f
private const val GEAR_ROOT_SPAN = 0.30f
private const val GEAR_TIP_SPAN = 0.18f
private const val GEAR_HUB = 2.7f

/** 톱니 여덟 개의 바깥선: 이 뿌리 → 이 끝 → 다음 끝 → 다음 뿌리를 돌며 이어, 처음 점으로 닫는다. */
private val GearOutline: List<Offset> = run {
    val step = (2 * PI / GEAR_TEETH).toFloat()
    val points = List(GEAR_TEETH) { tooth ->
        listOf(
            -GEAR_ROOT_SPAN to GEAR_ROOT,
            -GEAR_TIP_SPAN to GEAR_TIP,
            GEAR_TIP_SPAN to GEAR_TIP,
            GEAR_ROOT_SPAN to GEAR_ROOT,
        ).map { (span, radius) ->
            val angle = (tooth + span) * step
            Offset(GEAR_CENTER + radius * cos(angle), GEAR_CENTER + radius * sin(angle))
        }
    }.flatten()
    points + points.first()
}
private val PlusLines = listOf(
    listOf(Offset(10f, 4f), Offset(10f, 16f)),
    listOf(Offset(4f, 10f), Offset(16f, 10f)),
)
private val EditLines = listOf(
    listOf(
        Offset(4f, 16f), Offset(4.8f, 12.6f), Offset(13.2f, 4.2f),
        Offset(15.8f, 6.8f), Offset(7.4f, 15.2f), Offset(4f, 16f),
    ),
    listOf(Offset(11.6f, 5.8f), Offset(14.2f, 8.4f)),
)
private val TrashLines = listOf(
    listOf(Offset(4f, 6f), Offset(16f, 6f)),
    listOf(Offset(8f, 6f), Offset(8f, 4f), Offset(12f, 4f), Offset(12f, 6f)),
    listOf(Offset(5.5f, 6f), Offset(6.3f, 16f), Offset(13.7f, 16f), Offset(14.5f, 6f)),
    listOf(Offset(8.6f, 9f), Offset(8.8f, 13f)),
    listOf(Offset(11.4f, 9f), Offset(11.2f, 13f)),
)
/** 편지 봉투 (2026-12-12, 손으로 그린 듯한 가는 선): 모서리를 살짝 둥글리고 선 끝이 조금씩 어긋난다. */
private val MailLines = listOf(
    listOf(
        Offset(3.9f, 4.7f), Offset(16.2f, 4.9f), Offset(17.1f, 5.7f), Offset(16.9f, 14.2f), Offset(16.1f, 15.1f),
        Offset(3.8f, 14.9f), Offset(2.9f, 14.1f), Offset(3.1f, 5.7f), Offset(3.9f, 4.7f),
    ),
    listOf(Offset(3.3f, 5.7f), Offset(7.2f, 8.9f), Offset(10f, 10.9f), Offset(12.9f, 8.8f), Offset(16.7f, 5.6f)),
)
private val PersonHead = Offset(10f, 7f)

/** 시작점 하나 + 3차 곡선 두 개 (제어점 2 + 끝점 1씩). */
private val PersonBody = listOf(
    Offset(4f, 16.5f),
    Offset(5.2f, 13.5f), Offset(7.4f, 12.2f), Offset(10f, 12.2f),
    Offset(12.6f, 12.2f), Offset(14.8f, 13.5f), Offset(16f, 16.5f),
)
private const val CUBIC_POINTS = 3

private val CloseLines = listOf(
    listOf(Offset(5f, 5f), Offset(15f, 15f)),
    listOf(Offset(15f, 5f), Offset(5f, 15f)),
)

/** 44dp 누름 자리에 선 아이콘 하나 (뒤로, 해 넘기기). [contentAlignment] 로 화면 가장자리에 붙인다. */
@Composable
fun BitraIconButton(
    icon: BitraIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentAlignment: Alignment = Alignment.Center,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        contentAlignment = contentAlignment,
        modifier = modifier
            .size(TOUCH_SIZE)
            .alpha(if (!enabled) DISABLED_ICON_ALPHA else if (pressed) PRESSED_ICON_ALPHA else 1f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
    ) {
        BitraIconImage(icon = icon)
    }
}

private const val PERSON_HEAD = 3.2f
private const val DISABLED_ICON_ALPHA = 0.3f
private const val PRESSED_ICON_ALPHA = 0.6f
private val TOUCH_SIZE = 44.dp
