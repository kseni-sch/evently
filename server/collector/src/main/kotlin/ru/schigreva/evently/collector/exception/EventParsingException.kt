package ru.schigreva.evently.collector.exception

class EventParsingException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
