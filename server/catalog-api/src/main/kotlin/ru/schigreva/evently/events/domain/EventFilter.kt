package ru.schigreva.evently.events.domain

import java.math.BigDecimal
import java.time.LocalDate

data class EventFilter(
    val dateFrom: LocalDate? = null,
    val dateTo: LocalDate? = null,
    val maxPrice: BigDecimal? = null,
    val category: EventCategory? = null,
) {
    init {
        require(dateFrom == null || dateTo == null || dateTo >= dateFrom) {
            "Дата окончания периода не может быть раньше даты начала"
        }
        require(maxPrice == null || maxPrice >= BigDecimal.ZERO) { "Максимальная стоимость не может быть отрицательной" }
    }

    companion object {
        fun from(
            dateFrom: LocalDate?,
            dateTo: LocalDate?,
            maxPrice: BigDecimal?,
            category: String?,
        ): EventFilter = EventFilter(dateFrom, dateTo, maxPrice, parseCategory(category))

        private fun parseCategory(value: String?): EventCategory? {
            if (value == null) {
                return null
            }
            return EventCategory.entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) }
                ?: throw IllegalArgumentException("Неизвестная категория. Список категорий доступен в /api/categories")
        }
    }
}
