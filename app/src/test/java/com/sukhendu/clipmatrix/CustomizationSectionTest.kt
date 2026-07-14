package com.sukhendu.clipmatrix

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomizationSectionTest {
    @Test
    fun allIncludesEverySectionWhileSpecificSectionsStayFocused() {
        CustomizationSection.entries.forEach {
            assertTrue(CustomizationSection.ALL.includes(it))
        }
        assertTrue(CustomizationSection.CLOCK.includes(CustomizationSection.CLOCK))
        assertFalse(CustomizationSection.CLOCK.includes(CustomizationSection.CHARGING))
    }
}
