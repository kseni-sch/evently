package ru.schigreva.evently.api

import io.swagger.v3.oas.annotations.security.SecurityRequirements
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import ru.schigreva.evently.events.domain.Event
import ru.schigreva.evently.events.domain.EventFilter
import ru.schigreva.evently.events.domain.EventPage
import ru.schigreva.evently.events.service.EventCatalog
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

@RestController
@SecurityRequirements
@RequestMapping("/api/events")
class EventController(
    private val eventService: EventCatalog,
) {
    @GetMapping
    fun getEvents(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) dateFrom: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) dateTo: LocalDate?,
        @RequestParam(required = false) maxPrice: BigDecimal?,
        @RequestParam(required = false) category: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): EventPage {
        val filter = EventFilter.from(dateFrom, dateTo, maxPrice, category)
        return eventService.findAll(filter, page, size)
    }

    @GetMapping("/{id}")
    fun getEvent(
        @PathVariable id: UUID,
    ): Event = eventService.getById(id)
}
