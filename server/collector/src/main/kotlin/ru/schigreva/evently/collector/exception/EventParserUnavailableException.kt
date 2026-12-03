package ru.schigreva.evently.collector.exception

class EventParserUnavailableException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
