package ru.schigreva.evently.events

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import java.time.Clock
import java.time.ZoneId

@SpringBootApplication
class EventsApplication {
    @Bean
    fun catalogClock(): Clock = Clock.system(ZoneId.of("Europe/Moscow"))
}

fun main(args: Array<String>) {
    runApplication<EventsApplication>(*args) {
        setDefaultProperties(mapOf("spring.config.name" to "events"))
    }
}
