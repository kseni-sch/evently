package ru.schigreva.evently

import org.springframework.boot.WebApplicationType
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.grpc.server.lifecycle.GrpcServerLifecycle
import org.springframework.jdbc.core.JdbcTemplate
import org.testcontainers.postgresql.PostgreSQLContainer
import ru.schigreva.evently.events.EventsApplication

class TestCatalog(
    postgres: PostgreSQLContainer,
    configuration: List<Class<*>> = emptyList(),
    kafkaBootstrapServers: String? = null,
) : AutoCloseable {
    val context =
        SpringApplicationBuilder(EventsApplication::class.java, *configuration.toTypedArray())
            .web(WebApplicationType.NONE)
            .run(
                "--spring.config.location=classpath:events.yml",
                "--spring.grpc.server.port=0",
                "--spring.datasource.url=${postgres.jdbcUrl}",
                "--spring.datasource.username=${postgres.username}",
                "--spring.datasource.password=${postgres.password}",
                "--catalog.import.enabled=${kafkaBootstrapServers != null}",
                "--spring.kafka.bootstrap-servers=${kafkaBootstrapServers ?: "localhost:9092"}",
            )

    val target = "localhost:${context.getBean(GrpcServerLifecycle::class.java).port}"

    fun clear() {
        context
            .getBean(JdbcTemplate::class.java)
            .execute("TRUNCATE evently.event_publications, evently.events, evently.event_sources, evently.imported_messages")
    }

    override fun close() {
        context.close()
    }
}
