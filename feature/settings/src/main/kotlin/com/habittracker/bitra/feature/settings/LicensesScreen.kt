package com.habittracker.bitra.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

/**
 * 앱에 들어간 오픈소스와 그 라이선스. 누르면 라이선스 전문을 브라우저로 연다.
 * 의존성을 더하면 여기에도 더한다 (라이브러리 이름·라이선스 이름은 번역하지 않는 고유명사라 코드에 둔다).
 */
@Composable
internal fun LicensesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    ) {
        BitraScreenHeader(
            title = stringResource(R.string.settings_licenses),
            backDescription = stringResource(R.string.settings_back),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                // 내용이 내비게이션 바 뒤로 흘러 지나가고, 끝까지 내리면 바 위에 선다
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_licenses_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
            )
            OpenSourceComponents.forEachIndexed { index, component ->
                if (index > 0) Divider()
                ActionRow(
                    title = component.name,
                    detail = component.license.title,
                    onClick = { runCatching { uriHandler.openUri(component.license.url) } },
                    trailing = BitraIcon.External,
                )
            }
        }
    }
}

internal enum class License(val title: String, val url: String) {
    Apache2("Apache License 2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    Ofl11("SIL Open Font License 1.1", "https://openfontlicense.org"),
}

internal class OpenSourceComponent(val name: String, val license: License)

internal val OpenSourceComponents = listOf(
    OpenSourceComponent(
        "AndroidX (Compose, Glance, Lifecycle, Navigation, Room, Activity, Core, Credentials)",
        License.Apache2,
    ),
    OpenSourceComponent("Dagger Hilt", License.Apache2),
    OpenSourceComponent("Firebase Android SDK (Auth, Firestore)", License.Apache2),
    OpenSourceComponent("Kotlin, kotlinx.coroutines", License.Apache2),
    OpenSourceComponent("Material Components (Material 3)", License.Apache2),
    OpenSourceComponent("Fraunces", License.Ofl11),
    OpenSourceComponent("Gowun Dodum", License.Ofl11),
    OpenSourceComponent("MaruBuri", License.Ofl11),
    OpenSourceComponent("Noto Serif SC, Noto Serif TC", License.Ofl11),
    OpenSourceComponent("Pretendard, Pretendard JP", License.Ofl11),
    OpenSourceComponent("Shippori Mincho", License.Ofl11),
)

@Preview
@Composable
internal fun LicensesScreenPreview() {
    HabitTrackerTheme {
        LicensesScreen(onBack = {})
    }
}
