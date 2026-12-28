package com.habittracker.bitra.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 한글 화면 캡처 테스트 (TEST-05). 영어 정본과 같은 화면을 한국어 언어팩으로 그린다.
 * 화면 캡처 테스트 (TEST-05). 프리뷰를 그대로 그려 `src/test/screenshots/` 의 기준 이미지와 비교한다.
 * 애니메이션이 있는 화면도 같은 그림이 나오도록 시계를 멈추고 정해진 만큼만 흘린다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class SettingsKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun settings() = capture("settings") { SettingsScreenPreview() }

    @Test
    fun settingsSignedIn() = capture("settings_signed_in") { SettingsSignedInPreview() }

    @Test
    fun settingsOffline() = capture("settings_offline") { SettingsOfflinePreview() }

    @Test
    fun signOutOffline() = capture("sign_out_offline") { SignOutOfflinePreview() }

    @Test
    fun settingsMember() = capture("settings_member") { SettingsMemberPreview() }

    @Test
    fun settingsSigningOut() = capture("settings_signing_out") { SettingsSigningOutPreview() }

    @Test
    fun licenses() = capture("licenses") { LicensesScreenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun settingsMemberFoldOpen() = capture("settings_member_foldopen") { SettingsMemberPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        /** 펼친 폴드: 모든 화면이 창을 끝까지 채운다 (2026-12-23). */
        const val FOLD_OPEN = "ko-w673dp-h841dp-xhdpi"
        const val SETTLE_MILLIS = 700L
    }
}
