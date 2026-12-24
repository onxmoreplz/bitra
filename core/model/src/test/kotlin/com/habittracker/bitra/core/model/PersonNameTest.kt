package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PersonNameTest {

    @Test
    fun theIdBehindTheNameIsDropped() {
        assertEquals("함도영", nameWithoutId("함도영(dosquets)"))
        assertEquals("Ada Lovelace", nameWithoutId(" Ada Lovelace (ada) "))
        assertEquals("민아", nameWithoutId("민아（mina）"))
    }

    @Test
    fun aNameWithoutAnIdStaysAsItIs() {
        assertEquals("Ada", nameWithoutId("Ada"))
        assertEquals("", nameWithoutId("  "))
        assertEquals("(mina)", nameWithoutId("(mina)"))
    }
}
