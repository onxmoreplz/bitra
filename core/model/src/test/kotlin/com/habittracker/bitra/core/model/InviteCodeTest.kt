package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.random.Random

class InviteCodeTest {

    @Test
    fun generatedCodesNeverUseLookAlikeCharacters() {
        val random = Random(7)
        repeat(500) {
            val code = InviteCode.generate(random)
            assertTrue(code, InviteCode.isValid(code))
            assertTrue(code.none { it in "01IO" })
        }
    }

    @Test
    fun typedCodesAreTidiedButWrongCharactersStayInvalid() {
        assertEquals("4KQ7PZ", InviteCode.normalize(" 4kq-7pz "))
        assertFalse("O 는 쓰지 않는 글자", InviteCode.isValid(InviteCode.normalize("4KQ7PO")))
        assertFalse(InviteCode.isValid("4KQ7P"))
    }

    @Test
    fun codeIsReadFromAnInviteLink() {
        assertEquals("4KQ7PZ", InviteCode.fromLink(AppLinks.invite("4KQ7PZ")))
        assertEquals("4KQ7PZ", InviteCode.fromLink("https://bitra-e7025.web.app/j/4kq7pz/?utm=kakao"))
        assertNull(InviteCode.fromLink("https://bitra-e7025.web.app/privacy"))
    }

    @Test
    fun theJoinerTakesTheOtherColour() {
        val preview = InvitePreview("4KQ7PZ", "j", "Run", "Mina", BeadColor.WHITE, 41, Instant.EPOCH)
        assertEquals(BeadColor.WOOD, preview.joinerColor)
    }
}
