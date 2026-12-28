package com.habittracker.bitra.feature.joinjar

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.Text

/** 초대가 안 될 때의 카드 (시안 28): 무엇이 일어났고, 다음에 무엇을 하면 되는지. */
@Composable
internal fun ProblemCard(kind: JoinProblem, onIntent: (JoinJarIntent) -> Unit, modifier: Modifier = Modifier) {
    val copy = problemCopy(kind)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .border(1.dp, CardLine.now, RoundedCornerShape(16.dp))
            .padding(20.dp)
            // 화면이 바뀌어 카드가 나타나면 무슨 일인지 바로 읽어 준다
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .background(CardTint.now, CircleShape)
                // "?" "✓" 같은 기호는 장식이다. 제목이 같은 뜻을 말하므로 읽지 않는다
                .clearAndSetSemantics {},
        ) {
            // "48h" 처럼 세 글자인 표시도 원 안에 들어가게 한 단계 작은 글자로
            Text(text = copy.mark, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        }
        Text(
            text = stringResource(copy.title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            text = stringResource(copy.body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
        BitraButton(
            text = stringResource(copy.action),
            onClick = { onIntent(JoinJarIntent.ResolveProblem) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
        )
    }
}

/** 문제 카드의 표시: 짧은 기호, 무엇이 일어났는지, 왜/어떻게, 다음 행동. */
internal data class ProblemCopy(
    val mark: String,
    @StringRes val title: Int,
    @StringRes val body: Int,
    @StringRes val action: Int,
)

internal fun problemCopy(kind: JoinProblem): ProblemCopy = when (kind) {
    JoinProblem.NOT_FOUND -> ProblemCopy(
        "?",
        R.string.join_jar_not_found_title,
        R.string.join_jar_not_found_body,
        R.string.join_jar_enter_another,
    )
    JoinProblem.EXPIRED -> ProblemCopy(
        "48h",
        R.string.join_jar_expired_title,
        R.string.join_jar_expired_body,
        R.string.join_jar_enter_another,
    )
    JoinProblem.USED -> ProblemCopy(
        "✓",
        R.string.join_jar_used_title,
        R.string.join_jar_used_body,
        R.string.join_jar_enter_another,
    )
    JoinProblem.FULL -> ProblemCopy(
        "2",
        R.string.join_jar_full_title,
        R.string.join_jar_full_body,
        R.string.join_jar_ok,
    )
    JoinProblem.LIMIT -> ProblemCopy(
        "1",
        R.string.join_jar_limit_title,
        R.string.join_jar_limit_body,
        R.string.join_jar_ok,
    )
    JoinProblem.ALREADY_MINE -> ProblemCopy(
        "↺",
        R.string.join_jar_mine_title,
        R.string.join_jar_mine_body,
        R.string.join_jar_open_jar,
    )
    JoinProblem.OFFLINE -> ProblemCopy(
        "…",
        R.string.join_jar_offline_title,
        R.string.join_jar_offline_body,
        R.string.join_jar_try_again,
    )
}
