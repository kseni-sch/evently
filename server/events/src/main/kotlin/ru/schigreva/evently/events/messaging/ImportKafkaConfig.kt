package ru.schigreva.evently.events.messaging

import com.google.protobuf.InvalidProtocolBufferException
import org.apache.kafka.clients.admin.NewTopic
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer
import org.springframework.kafka.listener.DefaultErrorHandler
import org.springframework.util.backoff.FixedBackOff
import java.time.format.DateTimeParseException

@Configuration
@ConditionalOnProperty(name = ["catalog.import.enabled"], havingValue = "true", matchIfMissing = true)
class ImportKafkaConfig(
    @param:Value("\${catalog.import.topic:evently.collected-posts}") private val topic: String,
) {
    @Bean
    fun collectedPostsTopic(): NewTopic =
        TopicBuilder
            .name(topic)
            .partitions(1)
            .replicas(1)
            .build()

    @Bean
    fun failedPostsTopic(): NewTopic =
        TopicBuilder
            .name("$topic.DLT")
            .partitions(1)
            .replicas(1)
            .build()

    @Bean
    fun importErrorHandler(template: KafkaTemplate<Any, Any>): DefaultErrorHandler {
        val recoverer = DeadLetterPublishingRecoverer(template).apply { setFailIfSendResultIsError(true) }
        return DefaultErrorHandler(recoverer, FixedBackOff(1000, 3)).apply {
            addNotRetryableExceptions(
                InvalidProtocolBufferException::class.java,
                IllegalArgumentException::class.java,
                DateTimeParseException::class.java,
            )
        }
    }
}
