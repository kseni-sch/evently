package ru.schigreva.evently.favorites.service

import org.springframework.stereotype.Service
import ru.schigreva.evently.events.domain.EventPage
import ru.schigreva.evently.events.service.EventCatalog
import ru.schigreva.evently.favorites.repository.FavoriteRepository
import java.util.UUID

@Service
class FavoriteServiceImpl(
    private val favoriteRepository: FavoriteRepository,
    private val eventService: EventCatalog,
) : FavoriteService {
    override fun add(
        userId: UUID,
        eventId: UUID,
    ) {
        eventService.getById(eventId)
        favoriteRepository.add(userId, eventId)
    }

    override fun remove(
        userId: UUID,
        eventId: UUID,
    ) {
        favoriteRepository.remove(userId, eventId)
    }

    override fun findAll(
        userId: UUID,
        page: Int,
        size: Int,
    ): EventPage {
        require(page >= 0) { "Номер страницы не может быть отрицательным" }
        require(size in 1..100) { "Размер страницы должен быть от 1 до 100" }
        require(page.toLong() * size <= Int.MAX_VALUE) { "Номер страницы слишком большой" }
        val ids = favoriteRepository.findEventIds(userId)
        val events = ids.chunked(100).flatMap(eventService::findByIds).associateBy { it.id }
        favoriteRepository.removeMissing(userId, ids.filterNot(events::containsKey))
        val offset = page * size
        val items =
            ids
                .asSequence()
                .mapNotNull(events::get)
                .drop(offset)
                .take(size)
                .toList()
        return EventPage(items, events.size.toLong(), page, size)
    }
}
