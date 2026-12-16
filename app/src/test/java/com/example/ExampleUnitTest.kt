package com.example

import com.subrat.odiasahityayuga.utils.AcademicUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun odiaDigits_convertCorrectly() {
        assertEquals("୩୦", AcademicUtils.toOdiaDigits(30))
        assertEquals("୧୮୪୮", AcademicUtils.toOdiaDigits(1848))
        assertEquals("୨୦୨୬", AcademicUtils.toOdiaDigits(2026))
    }

    @Test
    fun normalizeSearchQuery_trimsAndCleansZeroWidthChars() {
        assertEquals("ରାଧାନାଥ", AcademicUtils.normalizeSearchQuery("  ରାଧାନାଥ\u200C\u200D  "))
        assertEquals("Radhanath", AcademicUtils.normalizeSearchQuery("  Radhanath "))
    }
}
