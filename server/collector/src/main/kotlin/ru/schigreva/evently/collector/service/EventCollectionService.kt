package ru.schigreva.evently.collector.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.runInterruptible
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import ru.schigreva.evently.collector.domain.SourcePost
import ru.schigreva.evently.collector.exception.EventParserUnavailableException
import ru.schigreva.evently.collector.exception.EventParsingException
import ru.schigreva.evently.collector.repository.ProcessedPostRepository
import ru.schigreva.evently.events.domain.EventDraft
import java.security.MessageDigest
import java.util.HexFormat
import java.util.concurrent.atomic.AtomicBoolean

@Service
class EventCollectionService(
    private val postSource: PostSource,
    private val eventParser: EventParser,
    private val processedPostRepository: ProcessedPostRepository,
    private val postImportService: PostImportService,
    @param:Value("\${collector.parallelism:2}") private val parallelism: Int = 2,
) {
    private val logger = LoggerFactory.getLogger(EventCollectionService::class.java)
    private val running = AtomicBoolean(false)
    private val stopping = AtomicBoolean(false)

    init {
        require(parallelism in 1..10) { "Параллелизм сбора должен быть от 1 до 10" }
    }

    fun collect(
        limit: Int = 100,
        batchSize: Int = limit,
    ): List<EventDraft> {
        require(limit in 1..1000) { "Количество публикаций должно быть от 1 до 1000" }
        require(batchSize in 1..limit) { "Размер порции должен быть от 1 до количества публикаций" }
        if (stopping.get()) return emptyList()
        if (!running.compareAndSet(false, true)) {
            logger.info("Предыдущий сбор ещё выполняется")
            return emptyList()
        }
        try {
            return runBlocking {
                val pendingPosts =
                    runInterruptible(Dispatchers.IO) {
                        postSource
                            .getPosts(limit)
                            .asSequence()
                            .distinctBy { it.sourceUrl }
                            .map { it to contentHash(it) }
                            .filter { (post, hash) -> processedPostRepository.findHash(post.sourceUrl) != hash }
                            .take(batchSize)
                            .toList()
                    }
                val sent = mutableListOf<EventDraft>()
                for (posts in pendingPosts.chunked(parallelism)) {
                    if (stopping.get()) break
                    try {
                        val drafts =
                            coroutineScope {
                                posts.map { (post, hash) -> async { collectPost(post, hash) } }.awaitAll()
                            }
                        sent.addAll(drafts.flatten())
                    } catch (exception: EventParserUnavailableException) {
                        logger.warn("Сбор остановлен: {}", exception.message)
                        break
                    }
                }
                logger.info("Отправлено событий: {}", sent.size)
                sent
            }
        } finally {
            running.set(false)
        }
    }

    fun stopAfterCurrentBatch() {
        stopping.set(true)
    }

    private suspend fun collectPost(
        post: SourcePost,
        hash: String,
    ): List<EventDraft> =
        runInterruptible(Dispatchers.IO) {
            try {
                val drafts = eventParser.parse(post)
                postImportService.send(post, drafts, hash)
                logger.info("Из публикации {} отправлено {} событий", post.sourceUrl, drafts.size)
                drafts
            } catch (exception: EventParsingException) {
                logger.warn("Публикация {} пропущена: {}", post.sourceUrl, exception.message)
                emptyList()
            } catch (exception: IllegalArgumentException) {
                logger.warn("Некорректные события в публикации {}: {}", post.sourceUrl, exception.message)
                emptyList()
            }
        }

    private fun contentHash(post: SourcePost): String {
        val content = "${post.text}\n${post.publishedAt}".toByteArray(Charsets.UTF_8)
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content))
    }
}
