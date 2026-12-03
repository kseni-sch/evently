package ru.schigreva.evently.events.exception

class CatalogUnavailableException(
    cause: Throwable,
) : RuntimeException("Каталог событий временно недоступен", cause)
