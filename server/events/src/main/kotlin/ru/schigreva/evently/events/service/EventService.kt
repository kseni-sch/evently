package ru.schigreva.evently.events.service

import ru.schigreva.evently.events.domain.Event
import ru.schigreva.evently.events.domain.EventDraft

interface EventService : EventCatalog {
    fun saveFromSource(
        sourceUrl: String,
        events: List<EventDraft>,
    ): List<Event>
}
