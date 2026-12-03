package ru.schigreva.evently.favorites.persistence

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import ru.schigreva.evently.favorites.repository.FavoriteRepository
import java.util.UUID

@Repository
class FavoriteRepositoryImpl(
    private val jdbc: JdbcTemplate,
) : FavoriteRepository {
    override fun add(
        userId: UUID,
        eventId: UUID,
    ) {
        jdbc.update(
            "INSERT INTO evently.favorites (user_id, event_id) VALUES (?, ?) ON CONFLICT DO NOTHING",
            userId,
            eventId,
        )
    }

    override fun remove(
        userId: UUID,
        eventId: UUID,
    ) {
        jdbc.update("DELETE FROM evently.favorites WHERE user_id = ? AND event_id = ?", userId, eventId)
    }

    override fun findEventIds(userId: UUID): List<UUID> =
        jdbc.query(
            """
            SELECT event_id FROM evently.favorites WHERE user_id = ?
            ORDER BY saved_at DESC, event_id
            """.trimIndent(),
            { row, _ -> row.getObject("event_id", UUID::class.java) },
            userId,
        )

    override fun removeMissing(
        userId: UUID,
        eventIds: List<UUID>,
    ) {
        if (eventIds.isEmpty()) return
        jdbc.batchUpdate(
            "DELETE FROM evently.favorites WHERE user_id = ? AND event_id = ?",
            eventIds.map { arrayOf<Any>(userId, it) },
        )
    }
}
