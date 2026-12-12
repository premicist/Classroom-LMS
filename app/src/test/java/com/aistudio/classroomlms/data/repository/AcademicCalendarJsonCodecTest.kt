package com.aistudio.classroomlms.data.repository

import com.aistudio.classroomlms.data.entity.AcademicEventCategory
import com.aistudio.classroomlms.data.entity.AcademicEventEntity
import com.aistudio.classroomlms.util.NepaliDateConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AcademicCalendarJsonCodecTest {

    @Test
    fun `encode and decode round-trips events cleanly`() {
        val original = listOf(
            AcademicEventEntity(
                title = "New Year",
                category = AcademicEventCategory.HOLIDAY,
                startDate = "2026-04-14",
                endDate = "2026-04-14",
                notes = "Baisakh 1",
                academicYearLabel = "2083 BS"
            ),
            AcademicEventEntity(
                title = "Annual Exam",
                category = AcademicEventCategory.EXAM_WINDOW,
                startDate = "2027-03-29",
                endDate = "2027-04-05",
                notes = "Chaitra 15-22",
                academicYearLabel = "2083 BS"
            )
        )
        val json = AcademicCalendarJsonCodec.encode(original, "2083 BS")
        val decoded = AcademicCalendarJsonCodec.decode(json).getOrThrow()
        assertEquals(2, decoded.size)
        assertEquals("New Year", decoded[0].title)
        assertEquals(AcademicEventCategory.EXAM_WINDOW, decoded[1].category)
        assertEquals("2083 BS", decoded[1].academicYearLabel)
    }

    @Test
    fun `bundled academic_calendar_2083 json parses cleanly with valid BS dates`() {
        val file = listOf(
            File("../academic_calendar_2083.json"),
            File("academic_calendar_2083.json")
        ).firstOrNull { it.exists() }
        assertNotNull("academic_calendar_2083.json not found", file)

        val events = AcademicCalendarJsonCodec.decode(file!!.readText()).getOrThrow()
        assertTrue("Expected at least 50 events", events.size >= 50)

        val keys = events.map { Triple(it.title, it.startDate, it.endDate) }
        assertEquals("Duplicate events in JSON", keys.size, keys.toSet().size)

        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val startCal = Calendar.getInstance().apply { time = fmt.parse("2026-04-14")!! }
        val startBs = NepaliDateConverter.adToBs(startCal)!!
        assertEquals(2083, startBs.year)
        assertEquals(1, startBs.month)
        assertEquals(1, startBs.day)
    }

    @Test
    fun `decode fails on invalid date format`() {
        val badJson = """
            { "formatVersion": 1, "events": [{ "title": "Bad", "startDate": "14-04-2026" }] }
        """.trimIndent()
        assertTrue(AcademicCalendarJsonCodec.decode(badJson).isFailure)
    }
}
