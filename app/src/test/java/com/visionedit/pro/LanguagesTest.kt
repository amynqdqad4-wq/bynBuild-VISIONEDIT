package com.visionedit.pro

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguagesTest {
    @Test fun togglesArabicAndEnglish() {
        assertEquals("en", Languages.next("ar"))
        assertEquals("ar", Languages.next("en"))
    }
}
