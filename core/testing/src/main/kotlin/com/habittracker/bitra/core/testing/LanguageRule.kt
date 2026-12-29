package com.habittracker.bitra.core.testing

import org.junit.rules.ExternalResource
import org.robolectric.RuntimeEnvironment
import java.lang.reflect.Modifier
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
        forgetFonts()
    }

    override fun after() {
        Locale.setDefault(original)
        forgetFonts()
    }

    /**
     * Compose 는 읽은 글꼴을 프로세스 전체에서 기억한다. 비우지 않으면 앞 테스트의 언어 글꼴로 그려진다.
     * 공개된 길이 없어, 새로 만든 빈 저장소의 속을 옮겨 담는다. 앱에서는 새로 시작해서 푼다 (`FontLanguage`).
     */
    private fun forgetFonts() {
        val caches = Class.forName("androidx.compose.ui.text.font.FontFamilyResolverKt").declaredFields
            .filter { it.type.simpleName.endsWith("Cache") }
        check(caches.isNotEmpty()) { "Compose 의 글꼴 저장소를 찾지 못했다. 버전이 바뀌었으면 이곳을 고친다" }
        caches.forEach { holder ->
            holder.isAccessible = true
            val cache = holder.get(null)
            val empty = holder.type.getDeclaredConstructor().apply { isAccessible = true }.newInstance()
            holder.type.declaredFields.filterNot { Modifier.isStatic(it.modifiers) }.forEach { field ->
                field.isAccessible = true
                field.set(cache, field.get(empty))
            }
        }
    }

    companion object {
        /** 한국어·영어 말고 앱이 지원하는 언어. 언어팩을 더하면 여기에도 더한다. */
        val Translated: List<Array<Any>> = listOf("es", "ja", "zh-rCN", "zh-rTW").map { arrayOf<Any>(it) }
    }
}
