package ru.schigreva.evently.events.grpc

import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import ru.schigreva.evently.contracts.catalog.CatalogGrpc
import ru.schigreva.evently.contracts.catalog.CategoryRecords
import ru.schigreva.evently.contracts.catalog.EventPageRecord
import ru.schigreva.evently.contracts.catalog.EventRecord
import ru.schigreva.evently.contracts.catalog.EventRecords
import ru.schigreva.evently.contracts.catalog.FindEventsRequest
import ru.schigreva.evently.contracts.catalog.GetEventRequest
import ru.schigreva.evently.contracts.catalog.ListCategoriesRequest
import ru.schigreva.evently.contracts.catalog.ListEventsRequest
import ru.schigreva.evently.contracts.catalog.toRecord
import ru.schigreva.evently.events.domain.EventFilter
import ru.schigreva.evently.events.exception.EventNotFoundException
import ru.schigreva.evently.events.service.EventCatalog
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

@Component
class CatalogEndpoint(
    private val catalog: EventCatalog,
) : CatalogGrpc.CatalogImplBase() {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun getEvent(
        request: GetEventRequest,
        response: StreamObserver<EventRecord>,
    ) {
        respond(response) { catalog.getById(UUID.fromString(request.id)).toRecord() }
    }

    override fun findEvents(
        request: FindEventsRequest,
        response: StreamObserver<EventRecords>,
    ) {
        respond(response) {
            require(request.idsCount <= 100) { "Можно запросить не более 100 событий" }
            val items = catalog.findByIds(request.idsList.map(UUID::fromString))
            EventRecords.newBuilder().addAllItems(items.map { it.toRecord() }).build()
        }
    }

    override fun listEvents(
        request: ListEventsRequest,
        response: StreamObserver<EventPageRecord>,
    ) {
        respond(response) {
            val filter =
                EventFilter.from(
                    request.dateFrom.takeIf { request.hasDateFrom() }?.let(LocalDate::parse),
                    request.dateTo.takeIf { request.hasDateTo() }?.let(LocalDate::parse),
                    request.maxPrice.takeIf { request.hasMaxPrice() }?.toBigDecimal(),
                    request.category.takeIf { request.hasCategory() },
                )
            val page = catalog.findAll(filter, request.page, request.size)
            EventPageRecord
                .newBuilder()
                .addAllItems(page.items.map { it.toRecord() })
                .setTotal(page.total)
                .setPage(page.page)
                .setSize(page.size)
                .build()
        }
    }

    override fun listCategories(
        request: ListCategoriesRequest,
        response: StreamObserver<CategoryRecords>,
    ) {
        respond(response) {
            CategoryRecords.newBuilder().addAllCategories(catalog.getCategories().map { it.name }).build()
        }
    }

    private fun <T> respond(
        response: StreamObserver<T>,
        getResult: () -> T,
    ) {
        val result =
            try {
                getResult()
            } catch (exception: EventNotFoundException) {
                response.onError(Status.NOT_FOUND.withDescription(exception.message).asRuntimeException())
                return
            } catch (exception: IllegalArgumentException) {
                response.onError(Status.INVALID_ARGUMENT.withDescription(exception.message).asRuntimeException())
                return
            } catch (_: DateTimeParseException) {
                response.onError(Status.INVALID_ARGUMENT.withDescription("Некорректная дата").asRuntimeException())
                return
            } catch (exception: Exception) {
                logger.error("Ошибка запроса к каталогу", exception)
                response.onError(Status.INTERNAL.asRuntimeException())
                return
            }
        response.onNext(result)
        response.onCompleted()
    }
}
