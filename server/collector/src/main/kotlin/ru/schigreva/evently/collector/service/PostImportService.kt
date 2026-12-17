package ru.schigreva.evently.collector.service

import org.springframework.stereotype.Service
import ru.schigreva.evently.collector.domain.SourcePost
import ru.schigreva.evently.collector.repository.ProcessedPostRepository
import ru.schigreva.evently.events.domain.EventDraft

@Service
class PostImportService(
    private val publisher: CollectedPostPublisher,
    private val processedPostRepository: ProcessedPostRepository,
) {
    fun send(
        post: SourcePost,
        drafts: List<EventDraft>,
        contentHash: String,
    ) {
        require(drafts.all { it.sourceUrl == post.sourceUrl }) { "События должны относиться к одному источнику" }
        require(drafts.map { it.title }.distinct().size == drafts.size) {
            "В одной публикации не должно быть событий с одинаковым названием"
        }
        publisher.publish(post.sourceUrl, drafts)
        processedPostRepository.save(post, contentHash)
    }
}
