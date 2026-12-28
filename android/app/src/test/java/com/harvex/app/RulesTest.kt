package com.harvex.app

import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    @Test fun arabicDigits() = assertEquals("1250.5", latinDigits("١٢٥٠٫٥"))
    @Test fun percent() {
        assertEquals(15.0, parsePercent("١٥")!!, 0.0)
        assertEquals(0.0, parsePercent("")!!, 0.0)
        assertNull(parsePercent("101"))
        assertNull(parsePercent("abc"))
    }
    @Test fun uniqueCodes() =
        assertEquals(DEFAULT_ACCOUNTS.size, DEFAULT_ACCOUNTS.map { it.first }.toSet().size)
}
