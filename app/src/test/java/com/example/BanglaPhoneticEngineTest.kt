package com.example

import com.example.ime.engine.BanglaPhoneticEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BanglaPhoneticEngineTest {

    @Test
    fun `transliterates common phonetic bangla words`() {
        assertEquals("আমি", BanglaPhoneticEngine.transliterate("ami"))
        assertEquals("বাংলা", BanglaPhoneticEngine.transliterate("bangla"))
        assertEquals("দেশ", BanglaPhoneticEngine.transliterate("desh"))
        assertEquals("আমার", BanglaPhoneticEngine.transliterate("amar"))
        assertEquals("সোনার", BanglaPhoneticEngine.transliterate("sOnar"))
    }

    @Test
    fun `handles conjuncts and digits`() {
        assertEquals("ক্ত", BanglaPhoneticEngine.transliterate("kto"))
        assertEquals("১২৩", BanglaPhoneticEngine.transliterate("123"))
        assertEquals("।", BanglaPhoneticEngine.transliterate("."))
    }

    @Test
    fun `provides candidates including original latin word`() {
        val candidates = BanglaPhoneticEngine.getCandidates("ami")
        assertTrue(candidates.contains("আমি"))
        assertTrue(candidates.contains("ami"))
    }
}
