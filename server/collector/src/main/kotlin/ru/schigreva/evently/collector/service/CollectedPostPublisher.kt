package ru.schigreva.evently.collector.service

import ru.schigreva.evently.events.domain.EventDraft

interface CollectedPostPublisher {
    fun publish(
        sourceUrl: String,
        drafts: List<EventDraft>,
    )
}
