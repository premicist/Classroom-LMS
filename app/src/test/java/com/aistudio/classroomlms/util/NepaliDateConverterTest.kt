package com.aistudio.classroomlms.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.util.Calendar

class NepaliDateConverterTest {

    @Test
    fun `anchor date 2013-04-14 converts to 2070 Baisakh 1`() {
        val cal = Calendar.getInstance().apply {
            set(2013, Calendar.APRIL, 14, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val bs = NepaliDateConverter.adToBs(cal)
        assertNotNull(bs)
        assertEquals(2070, bs!!.year)
        assertEquals(1, bs.month)
        assertEquals(1, bs.day)
        assertEquals("१ बैशाख २०७०", bs.formatDevanagari(includeWeekday = false))
    }

    @Test
    fun `toDevanagariDigits converts ascii digits accurately`() {
        assertEquals("२०८३ मंसिर १०", "२०८३ मंसिर " + NepaliDateConverter.toDevanagariDigits("10"))
        assertEquals("०१२३४५६७८९", NepaliDateConverter.toDevanagariDigits("0123456789"))
    }

    @Test
    fun `getTimeBasedGreeting matches hour ranges`() {
        assertEquals("Good Morning", NepaliDateConverter.getTimeBasedGreeting(8))
        assertEquals("Good Afternoon", NepaliDateConverter.getTimeBasedGreeting(14))
        assertEquals("Good Evening", NepaliDateConverter.getTimeBasedGreeting(19))
    }

    @Test
    fun `bsToAd and buildBsMonthGrid round-trip accurately`() {
        val adAnchor = NepaliDateConverter.bsToAd(2070, 1, 1)
        assertNotNull(adAnchor)
        assertEquals(2013, adAnchor!!.get(Calendar.YEAR))
        assertEquals(Calendar.APRIL, adAnchor.get(Calendar.MONTH))
        assertEquals(14, adAnchor.get(Calendar.DAY_OF_MONTH))

        val grid = NepaliDateConverter.buildBsMonthGrid(2083, 8) // Mangsir 2083
        assertEquals(29, grid.size)
        assertEquals(1, grid.first().bsDay)
        assertEquals(29, grid.last().bsDay)
    }
}
