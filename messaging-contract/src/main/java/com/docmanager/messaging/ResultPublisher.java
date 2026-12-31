package com.docmanager.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

/** Sendet das Ergebnis eines Workers an den document-service. */
@Slf4j
@RequiredArgsConstructor
public class ResultPublisher {

    private static final long CONFIRM_TIMEOUT_MS = 5000;

    private final RabbitTemplate rabbitTemplate;
    private final String routingKey;

    /** Wirft, wenn RabbitMQ den Empfang nicht bestätigt. Dann wird der Auftrag wiederholt. */
    public void publish(ResultMessage result) {
        log.info("Sende Ergebnis: key={}, id={}, success={}", routingKey, result.documentId(), result.success());
        rabbitTemplate.invoke(operations -> {
            operations.convertAndSend(MessagingTopology.EXCHANGE, routingKey, result);
            operations.waitForConfirmsOrDie(CONFIRM_TIMEOUT_MS);
            return null;
        });
    }
}
