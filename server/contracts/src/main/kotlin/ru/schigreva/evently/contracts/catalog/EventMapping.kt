package ru.schigreva.evently.contracts.catalog

import ru.schigreva.evently.events.domain.Event
import ru.schigreva.evently.events.domain.EventCategory
import ru.schigreva.evently.events.domain.EventDraft
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

fun Event.toRecord(): EventRecord =
    EventRecord
        .newBuilder()
        .setId(id.toString())
        .setDetails(
            EventDetails.newBuilder().apply {
                title = this@toRecord.title
                description = this@toRecord.description
                this@toRecord.startDate?.let { startDate = it.toString() }
                this@toRecord.endDate?.let { endDate = it.toString() }
                this@toRecord.startTime?.let { startTime = it.toString() }
                this@toRecord.endTime?.let { endTime = it.toString() }
                this@toRecord.location?.let { location = it }
                this@toRecord.minPrice?.let { minPrice = it.toPlainString() }
                this@toRecord.priceDescription?.let { priceDescription = it }
                category = this@toRecord.category.name
                sourceUrl = this@toRecord.sourceUrl
            },
        ).addAllSourceUrls(sourceUrls)
        .build()

fun EventDraft.toDetails(): EventDetails =
    EventDetails
        .newBuilder()
        .apply {
            title = this@toDetails.title
            description = this@toDetails.description
            this@toDetails.startDate?.let { startDate = it.toString() }
            this@toDetails.endDate?.let { endDate = it.toString() }
            this@toDetails.startTime?.let { startTime = it.toString() }
            this@toDetails.endTime?.let { endTime = it.toString() }
            this@toDetails.location?.let { location = it }
            this@toDetails.minPrice?.let { minPrice = it.toPlainString() }
            this@toDetails.priceDescription?.let { priceDescription = it }
            category = this@toDetails.category.name
            sourceUrl = this@toDetails.sourceUrl
        }.build()

fun EventRecord.toEvent(): Event =
    with(details) {
        Event(
            UUID.fromString(id),
            title,
            description,
            startDate.takeIf { hasStartDate() }?.let(LocalDate::parse),
            endDate.takeIf { hasEndDate() }?.let(LocalDate::parse),
            startTime.takeIf { hasStartTime() }?.let(LocalTime::parse),
            endTime.takeIf { hasEndTime() }?.let(LocalTime::parse),
            location.takeIf { hasLocation() },
            minPrice.takeIf { hasMinPrice() }?.toBigDecimal(),
            priceDescription.takeIf { hasPriceDescription() },
            EventCategory.valueOf(category),
            sourceUrl,
            sourceUrlsList,
        )
    }

fun EventDetails.toDraft(): EventDraft =
    EventDraft(
        title,
        description,
        startDate.takeIf { hasStartDate() }?.let(LocalDate::parse),
        endDate.takeIf { hasEndDate() }?.let(LocalDate::parse),
        startTime.takeIf { hasStartTime() }?.let(LocalTime::parse),
        endTime.takeIf { hasEndTime() }?.let(LocalTime::parse),
        location.takeIf { hasLocation() },
        minPrice.takeIf { hasMinPrice() }?.toBigDecimal(),
        priceDescription.takeIf { hasPriceDescription() },
        EventCategory.valueOf(category),
        sourceUrl,
    )
