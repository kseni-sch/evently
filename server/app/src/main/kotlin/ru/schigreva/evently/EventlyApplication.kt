package ru.schigreva.evently

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

@SpringBootApplication(
    scanBasePackages = [
        "ru.schigreva.evently.api",
        "ru.schigreva.evently.catalog",
        "ru.schigreva.evently.config",
        "ru.schigreva.evently.favorites",
        "ru.schigreva.evently.recommendations",
        "ru.schigreva.evently.security",
        "ru.schigreva.evently.service",
        "ru.schigreva.evently.users",
    ],
)
@EntityScan("ru.schigreva.evently.users")
@EnableJpaRepositories("ru.schigreva.evently.users")
class EventlyApplication

fun main(args: Array<String>) {
    runApplication<EventlyApplication>(*args)
}
