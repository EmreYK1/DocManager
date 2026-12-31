package com.docmanager.indexing.messaging;

import com.docmanager.indexing.index.IndexedDocument;
import com.docmanager.indexing.index.SearchIndex;
import com.docmanager.messaging.IndexMessage;
import com.docmanager.messaging.MessagingTopology;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Fehler werden nicht abgefangen: Sie lösen die Wiederholung aus. Beide Aktionen sind idempotent. */
@Slf4j
@Component
@RequiredArgsConstructor
public class IndexingListener {

    private final SearchIndex searchIndex;

    @RabbitListener(queues = MessagingTopology.INDEX_QUEUE)
    public void handle(IndexMessage message) {
        String id = message.documentId().toString();
        if (message.deleted()) {
            searchIndex.deleteById(id);
            log.info("Index-Eintrag gelöscht: id={}", id);
        } else {
            searchIndex.save(new IndexedDocument(id, message.filename(), message.content()));
            log.info("Dokument indexiert: id={}, filename={}", id, message.filename());
        }
    }
}
