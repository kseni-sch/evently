package ru.schigreva.evently.catalog

import io.grpc.ManagedChannel
import io.grpc.Status
import io.grpc.StatusRuntimeException
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import ru.schigreva.evently.contracts.catalog.CatalogGrpc
import ru.schigreva.evently.contracts.catalog.FindEventsRequest
import ru.schigreva.evently.contracts.catalog.GetEventRequest
import ru.schigreva.evently.contracts.catalog.ListCategoriesRequest
import ru.schigreva.evently.contracts.catalog.ListEventsRequest
import ru.schigreva.evently.contracts.catalog.toEvent
import ru.schigreva.evently.events.domain.Event
import ru.schigreva.evently.events.domain.EventCategory
import ru.schigreva.evently.events.domain.EventFilter
import ru.schigreva.evently.events.domain.EventPage
import ru.schigreva.evently.events.exception.CatalogUnavailableException
import ru.schigreva.evently.events.exception.EventNotFoundException
import ru.schigreva.evently.events.service.EventCatalog
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class GrpcEventCatalog(
    channel: ManagedChannel,
    @param:Value("\${catalog.timeout:2000}") private val timeoutMs: Long,
) : EventCatalog {
    private val client = CatalogGrpc.newBlockingStub(channel)

    override fun getById(id: UUID): Event = request(id) { getEvent(GetEventRequest.newBuilder().setId(id.toString()).build()).toEvent() }

    override fun findByIds(ids: List<UUID>): List<Event> {
        if (ids.isEmpty()) return emptyList()
        return request {
            findEvents(FindEventsRequest.newBuilder().addAllIds(ids.map(UUID::toString)).build()).itemsList.map { it.toEvent() }
        }
    }

    override fun findAll(
        filter: EventFilter,
        page: Int,
        size: Int,
    ): EventPage =
        request {
            val query =
                ListEventsRequest
                    .newBuilder()
                    .setPage(page)
                    .setSize(size)
                    .apply {
                        filter.dateFrom?.let { dateFrom = it.toString() }
                        filter.dateTo?.let { dateTo = it.toString() }
                        filter.maxPrice?.let { maxPrice = it.toPlainString() }
                        filter.category?.let { category = it.name }
                    }.build()
            val result = listEvents(query)
            EventPage(result.itemsList.map { it.toEvent() }, result.total, result.page, result.size)
        }

    override fun getCategories(): List<EventCategory> =
        request {
            listCategories(ListCategoriesRequest.getDefaultInstance()).categoriesList.map(EventCategory::valueOf)
        }

    private fun <T> request(
        eventId: UUID? = null,
        call: CatalogGrpc.CatalogBlockingStub.() -> T,
    ): T =
        try {
            client.withDeadlineAfter(timeoutMs, TimeUnit.MILLISECONDS).call()
        } catch (exception: StatusRuntimeException) {
            when {
                exception.status.code == Status.Code.INVALID_ARGUMENT -> throw IllegalArgumentException(
                    exception.status.description,
                    exception,
                )
                exception.status.code == Status.Code.NOT_FOUND && eventId != null -> throw EventNotFoundException(eventId)
                else -> throw CatalogUnavailableException(exception)
            }
        }
}
