package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.ReminderSettings
import java.time.DayOfWeek
import java.time.LocalTime

/*
 * 새 병 화면과 병 수정 화면이 같이 쓰는 틀과 항목 (2026-12-22). 같은 정보는 두 화면에서 같은 모양·문구·순서로 보인다.
 * 한쪽만 고치지 않도록 두 화면에 함께 있는 항목은 모두 여기에 둔다.
 */

/** 항목 사이 간격. */
private val JarFormGap = 32.dp

/**
 * 머리줄(뒤로·제목) + 스크롤하는 항목들 + 아래 고정 버튼.
 * 버튼은 스크롤 밖에 있어 키보드가 올라와도 바로 위에 보인다.
 */
@Composable
fun JarFormScaffold(
    title: String,
    backDescription: String,
    onBack: () -> Unit,
    submitText: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    submitEnabled: Boolean = true,
    loading: Boolean = false,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier.fillMaxSize(), color = BitraScreenIvory) {
        // 엣지투엣지: 상태 바·내비게이션 바·키보드만큼 안쪽으로 들인다 (safeDrawing에 IME 포함)
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            BitraScreenHeader(
                backDescription = backDescription,
                onBack = onBack,
                title = title,
                modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 8.dp),
            )
            JarFormLine()
            Column(
                verticalArrangement = Arrangement.spacedBy(JarFormGap),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp)
                    .padding(top = 24.dp, bottom = 16.dp),
                content = content,
            )
            JarFormLine()
            BitraButton(
                text = submitText,
                onClick = onSubmit,
                // 처리 중에는 버튼을 흐리게 하지 않고 스피너를 또렷이 보인다 (눌리지는 않음)
                enabled = submitEnabled || loading,
                loading = loading,
                containerColor = BitraWalnut,
                contentColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp),
            )
        }
    }
}

/** 항목 위의 작은 회색 이름. */
@Composable
fun JarFormLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** 입력 화면의 가는 선. */
@Composable
fun JarFormLine(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(1.dp).background(LineColor))
}

/** 습관 이름. [missing] 이면 칸 아래에 이름을 적어 달라고 알린다. */
@Composable
fun JarNameField(
    title: String,
    onTitleChange: (String) -> Unit,
    maxLength: Int,
    modifier: Modifier = Modifier,
    missing: Boolean = false,
) {
    Column(modifier = modifier) {
        JarFormLabel(stringResource(R.string.jar_form_name))
        BitraTextField(
            value = title,
            onValueChange = onTitleChange,
            label = null,
            placeholder = stringResource(R.string.jar_form_name_placeholder),
            imeAction = ImeAction.Done,
            maxLength = maxLength,
        )
        AnimatedVisibility(visible = missing) {
            Text(
                text = stringResource(R.string.jar_form_name_required),
                style = MaterialTheme.typography.labelMedium,
                color = MissingInk,
                modifier = Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** 하루 최대 구슬. 아직 고르지 않았으면 [selected] 가 null 이다. 함께 채우는 병([perPerson])은 한도를 사람마다 따로 센다. */
@Composable
fun DailyLimitPicker(
    selected: Int?,
    perPerson: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        JarFormLabel(
            stringResource(
                if (perPerson) R.string.jar_form_daily_limit_per_person else R.string.jar_form_daily_limit,
            ),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 12.dp).selectableGroup(),
        ) {
            DailyLimits.OPTIONS.forEach { limit ->
                BitraNumberCircle(value = limit, selected = selected == limit, onClick = { onSelect(limit) })
            }
        }
    }
}

/** 알림: 가는 선 아래에 두어 병에 대한 항목들과 나눈다. */
@Composable
fun JarReminderSection(
    settings: ReminderSettings,
    onEnabledChange: (Boolean) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
    onDayToggle: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        JarFormLine()
        ReminderWheelEditor(
            settings = settings,
            onEnabledChange = onEnabledChange,
            onTimeChange = onTimeChange,
            onDayToggle = onDayToggle,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private val LineColor = Color(0xFFEDEBE8)
private val MissingInk = Color(0xFFB5483B)
