package ru.schigreva.evently.collector.messaging

import org.springframework.beans.factory.annotation.Value
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component
import ru.schigreva.evently.collector.service.CollectedPostPublisher
import ru.schigreva.evently.contracts.catalog.CollectedPost
import ru.schigreva.evently.contracts.catalog.toDetails
import ru.schigreva.evently.events.domain.EventDraft
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class KafkaCollectedPostPublisher(
    private val kafka: KafkaTemplate<String, ByteArray>,
    @param:Value("\${collector.topic:evently.collected-posts}") private val topic: String,
) : CollectedPostPublisher {
    override fun publish(
        sourceUrl: String,
        drafts: List<EventDraft>,
    ) {
        val message =
            CollectedPost
                .newBuilder()
                .setId(UUID.randomUUID().toString())
                .setSourceUrl(sourceUrl)
                .addAllEvents(drafts.map { it.toDetails() })
                .build()

        kafka.send(topic, sourceUrl, message.toByteArray()).get(20, TimeUnit.SECONDS)
    }
}
