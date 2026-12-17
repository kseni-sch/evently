package ru.schigreva.evently.collector.source.groq.models

data class ParsedEventsResponse(
    val events: List<ParsedEvent>,
)
