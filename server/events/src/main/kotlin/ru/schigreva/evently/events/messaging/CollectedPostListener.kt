package ru.schigreva.evently.events.messaging

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component
import ru.schigreva.evently.contracts.catalog.CollectedPost
import ru.schigreva.evently.contracts.catalog.toDraft
import ru.schigreva.evently.events.importing.EventImportService
import java.util.UUID

@Component
@ConditionalOnProperty(name = ["catalog.import.enabled"], havingValue = "true", matchIfMissing = true)
class CollectedPostListener(
    private val importer: EventImportService,
) {
    @KafkaListener(topics = ["\${catalog.import.topic:evently.collected-posts}"])
    fun consume(payload: ByteArray) {
        val post = CollectedPost.parseFrom(payload)
        importer.importPost(UUID.fromString(post.id), post.sourceUrl, post.eventsList.map { it.toDraft() })
    }
}
