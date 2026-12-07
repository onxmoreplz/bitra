package com.habittracker.bitra.core.model

import java.time.Duration
import java.time.Instant
import kotlin.random.Random

/**
 * 함께 채우는 병의 초대 코드 (2026-12-07). 링크(`/j/{코드}`)에 실리고, 앱에서 직접 넣을 수도 있다.
 *
 * - 6자. 32가지 글자라 약 10억 가지다. 48시간·한 번만 쓰이므로 맞혀서 들어오기는 어렵다.
 * - 헷갈리는 글자(0과 O, 1과 I)는 아예 쓰지 않는다. 메신저로 받아 손으로 옮겨 적어도 틀리지 않게.
 */
object InviteCode {
    const val LENGTH = 6
    const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val VALID_FOR: Duration = Duration.ofHours(48)

    fun generate(random: Random = Random.Default): String =
        String(CharArray(LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] })

    /** 입력을 코드 모양으로: 대문자로 바꾸고 공백·하이픈은 버린다. 다른 글자는 남겨 [isValid] 가 거르게 한다. */
    fun normalize(input: String): String =
        input.uppercase().filterNot { it.isWhitespace() || it == '-' }.take(LENGTH)

    fun isValid(code: String): Boolean = code.length == LENGTH && code.all { it in ALPHABET }

    /** 초대 링크에서 코드를 꺼낸다 (`https://…/j/4KQ7PZ`). 다른 주소면 null. */
    fun fromLink(link: String): String? =
        link.substringAfter("/j/", missingDelimiterValue = "")
            .substringBefore('?').substringBefore('#').trimEnd('/')
            .let(::normalize)
            .takeIf(::isValid)
}

/**
 * 참여하기 전에 보여줄 초대 내용. 참여하기 전에는 병 문서를 읽을 수 없어서(멤버만 읽는다)
 * 초대를 만들 때 이름·구슬 수를 함께 적어 둔다. 그래서 [beadCount] 는 초대를 만든 때의 값이다.
 */
data class InvitePreview(
    val code: String,
    val jarId: String,
    val jarTitle: String,
    val inviterName: String,
    val inviterColor: BeadColor,
    val beadCount: Int,
    val expiresAt: Instant,
) {
    /** 참여하는 사람의 색: 초대한 사람과 다른 색 (두 사람까지라 남은 색 하나). */
    val joinerColor: BeadColor get() = BeadColor.entries.first { it != inviterColor }
}
