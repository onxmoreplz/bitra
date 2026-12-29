package com.habittracker.bitra.core.testing

import org.junit.rules.ExternalResource
import org.robolectric.RuntimeEnvironment
import java.util.Locale

/**
 * 화면을 [language] 언어팩으로 그린다 (`es`, `ja`, `zh-rCN`, `zh-rTW`). 화면을 만드는 규칙(compose)보다 먼저 돌아야 한다:
 * `RuleChain.outerRule(LanguageRule(language)).around(compose)`.
 */
class LanguageRule(private val language: String) : ExternalResource() {

    private val original = Locale.getDefault()

    override fun before() {
        RuntimeEnvironment.setQualifiers("+$language")
        // 날짜 이름은 기기 기본 언어를 따르는 곳이 있어 함께 바꾼다
        Locale.setDefault(Locale.forLanguageTag(language.replace("-r", "-")))
    }

    override fun after() = Locale.setDefault(original)

    companion object {
        /** 한국어·영어 말고 앱이 지원하는 언어. 언어팩을 더하면 여기에도 더한다. */
        val Translated: List<Array<Any>> = listOf("es", "ja", "zh-rCN", "zh-rTW").map { arrayOf<Any>(it) }
    }
}
