package com.aistudio.classroomlms.data.repository

import com.aistudio.classroomlms.data.entity.AcademicEventCategory
import com.aistudio.classroomlms.data.entity.AcademicEventEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

data class AcademicCalendarFile(
    val formatVersion: Int = 1,
    val academicYearLabel: String = "",
    val events: List<AcademicEventDto> = emptyList()
)

data class AcademicEventDto(
    val title: String,
    val category: String = AcademicEventCategory.HOLIDAY.name,
    val startDate: String,
    val endDate: String = startDate,
    val notes: String = "",
    val academicYearLabel: String = ""
)

object AcademicCalendarJsonCodec {

    private val isoDateRegex = Regex("\\d{4}-\\d{2}-\\d{2}")

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(AcademicCalendarFile::class.java).indent("  ")

    fun encode(events: List<AcademicEventEntity>, academicYearLabel: String = ""): String {
        val label = academicYearLabel.ifBlank {
            events.firstNotNullOfOrNull { it.academicYearLabel.takeIf { s -> s.isNotBlank() } }.orEmpty()
        }
        val payload = AcademicCalendarFile(
            formatVersion = 1,
            academicYearLabel = label,
            events = events.map { ev ->
                AcademicEventDto(
                    title = ev.title,
                    category = ev.category.name,
                    startDate = ev.startDate,
                    endDate = ev.endDate,
                    notes = ev.notes,
                    academicYearLabel = ev.academicYearLabel.ifBlank { label }
                )
            }
        )
        return adapter.toJson(payload)
    }

    fun decode(json: String): Result<List<AcademicEventEntity>> = runCatching {
        val parsed = adapter.fromJson(json)
            ?: throw IllegalArgumentException("Calendar file is empty or invalid JSON.")
        val defaultYear = parsed.academicYearLabel.trim()
        val entities = parsed.events.mapIndexed { index, dto ->
            val title = dto.title.trim()
            require(title.isNotEmpty()) { "Event #${index + 1} is missing a title." }
            val start = dto.startDate.trim()
            val end = dto.endDate.trim().ifBlank { start }
            require(isoDateRegex.matches(start)) { "Invalid startDate '$start' for '$title' (expected YYYY-MM-DD)." }
            require(isoDateRegex.matches(end)) { "Invalid endDate '$end' for '$title' (expected YYYY-MM-DD)." }
            require(start <= end) { "startDate is after endDate for '$title'." }
            val category = runCatching {
                AcademicEventCategory.valueOf(dto.category.trim().uppercase())
            }.getOrDefault(AcademicEventCategory.SCHOOL_EVENT)

            AcademicEventEntity(
                title = title,
                category = category,
                startDate = start,
                endDate = end,
                notes = dto.notes.trim(),
                academicYearLabel = dto.academicYearLabel.trim().ifBlank { defaultYear }
            )
        }
        entities
    }
}
