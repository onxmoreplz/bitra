package com.habittracker.bitra.core.model

/**
 * 계정 이름에서 뒤에 붙은 아이디를 뗀다: "함도영(dosquets)" → "함도영" (2026-12-24 사용자 요청).
 * 구글 계정의 별명은 이름 뒤 괄호로 붙어 온다. 괄호 앞에 아무것도 없으면 온 그대로 쓴다.
 */
fun nameWithoutId(displayName: String): String {
    val whole = displayName.trim()
    val end = whole.indexOfFirst { it in ID_BRACKETS }
    return if (end > 0) whole.substring(0, end).trim() else whole
}

private const val ID_BRACKETS = "(（[<"
