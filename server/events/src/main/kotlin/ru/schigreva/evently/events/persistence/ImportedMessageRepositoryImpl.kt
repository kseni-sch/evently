package ru.schigreva.evently.events.persistence

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import ru.schigreva.evently.events.importing.ImportedMessageRepository
import java.util.UUID

@Repository
class ImportedMessageRepositoryImpl(
    private val jdbc: JdbcTemplate,
) : ImportedMessageRepository {
    override fun register(id: UUID): Boolean =
        jdbc.update("INSERT INTO evently.imported_messages (id) VALUES (?) ON CONFLICT DO NOTHING", id) == 1
}
