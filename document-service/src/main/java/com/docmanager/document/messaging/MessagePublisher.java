package com.docmanager.document.messaging;

import com.docmanager.messaging.MessagingTopology;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sendet Nachrichten an RabbitMQ, und zwar erst nach dem Commit. So fragt kein Empfänger ein Dokument ab, das
 * noch nicht gespeichert ist.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessagePublisher {

    private final RabbitTemplate rabbitTemplate;

    public record OutgoingMessage(String routingKey, Object payload) {}

    // Die Änderung in der Datenbank ist schon gespeichert, ein Sendefehler wird deshalb nur geloggt
    @TransactionalEventListener(fallbackExecution = true)
    public void send(OutgoingMessage message) {
        try {
            rabbitTemplate.convertAndSend(MessagingTopology.EXCHANGE, message.routingKey(), message.payload());
        } catch (AmqpException e) {
            log.error("Nachricht konnte nicht gesendet werden: {}", message, e);
        }
    }
}
