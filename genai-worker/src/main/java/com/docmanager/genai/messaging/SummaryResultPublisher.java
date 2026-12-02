package com.docmanager.genai.messaging;

import com.docmanager.messaging.MessagingTopology;
import com.docmanager.messaging.SummaryResultMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class SummaryResultPublisher {

    private static final Logger log = LoggerFactory.getLogger(SummaryResultPublisher.class);
    private static final long CONFIRM_TIMEOUT_MS = 5000;

    private final RabbitTemplate rabbitTemplate;

    public SummaryResultPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /** Wirft, wenn RabbitMQ den Empfang nicht bestätigt. Dann wird der Auftrag wiederholt. */
    public void publish(SummaryResultMessage result) {
        log.info("Sende Zusammenfassungs-Ergebnis: id={}, success={}", result.documentId(), result.success());
        try {
            rabbitTemplate.invoke(operations -> {
                operations.convertAndSend(MessagingTopology.EXCHANGE, MessagingTopology.SUMMARY_RESULT_KEY, result);
                operations.waitForConfirmsOrDie(CONFIRM_TIMEOUT_MS);
                return null;
            });
        } catch (RuntimeException e) {
            log.error("Senden des Zusammenfassungs-Ergebnisses fehlgeschlagen: id={}", result.documentId(), e);
            throw e;
        }
    }
}
