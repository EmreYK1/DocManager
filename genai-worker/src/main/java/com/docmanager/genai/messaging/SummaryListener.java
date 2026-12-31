package com.docmanager.genai.messaging;

import com.docmanager.genai.service.GenAiException;
import com.docmanager.genai.service.SummaryService;
import com.docmanager.messaging.MessagingTopology;
import com.docmanager.messaging.ResultMessage;
import com.docmanager.messaging.ResultPublisher;
import com.docmanager.messaging.SummaryRequestMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Ein Fehler der Gemini-API ist ein Ergebnis und wird als solches gemeldet. Alle anderen Fehler, etwa ein
 * nicht erreichbares RabbitMQ, werden weitergeworfen und wiederholt.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SummaryListener {

    private final SummaryService summaryService;
    private final ResultPublisher publisher;

    @RabbitListener(queues = MessagingTopology.SUMMARY_REQUEST_QUEUE)
    public void handleSummaryRequest(SummaryRequestMessage message) {
        int textLength = message.text() == null ? 0 : message.text().length();
        log.info("Zusammenfassungs-Anfrage empfangen: id={}, textLaenge={}", message.documentId(), textLength);
        publisher.publish(summarize(message));
    }

    private ResultMessage summarize(SummaryRequestMessage message) {
        if (message.text() == null || message.text().isBlank()) {
            log.warn("Kein Text für die Zusammenfassung: id={}", message.documentId());
            return ResultMessage.failed(message.documentId(), "Kein Text zum Zusammenfassen vorhanden");
        }
        try {
            String summary = summaryService.summarize(message.text());
            log.info("Zusammenfassung erstellt: id={}, laenge={}", message.documentId(), summary.length());
            return ResultMessage.succeeded(message.documentId(), summary);
        } catch (GenAiException e) {
            log.error("Zusammenfassung fehlgeschlagen für Dokument-ID: {}", message.documentId(), e);
            return ResultMessage.failed(message.documentId(), "Zusammenfassung fehlgeschlagen: " + e.getMessage());
        }
    }
}
