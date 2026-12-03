package ru.schigreva.evently.events.importing

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.schigreva.evently.events.domain.EventDraft
import ru.schigreva.evently.events.service.EventService
import java.util.UUID

interface ImportedMessageRepository {
    fun register(id: UUID): Boolean
}

@Service
class EventImportService(
    private val catalog: EventService,
    private val importedMessages: ImportedMessageRepository,
) {
    @Transactional
    fun importPost(
        messageId: UUID,
        sourceUrl: String,
        drafts: List<EventDraft>,
    ) {
        if (importedMessages.register(messageId)) {
            catalog.saveFromSource(sourceUrl, drafts)
        }
    }
}
