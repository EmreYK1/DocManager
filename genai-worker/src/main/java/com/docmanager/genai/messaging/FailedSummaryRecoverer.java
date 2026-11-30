package com.docmanager.genai.messaging;

import com.docmanager.messaging.SummaryRequestMessage;
import com.docmanager.messaging.SummaryResultMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.support.converter.MessageConverter;

/**
 * Greift, wenn alle Listener-Wiederholungen gescheitert sind: Der Auftrag kommt in die Dead-Letter-Queue, und das
 * Dokument wird als fehlgeschlagen gemeldet, damit es nicht für immer auf die Zusammenfassung wartet.
 */
public class FailedSummaryRecoverer implements MessageRecoverer {

    private static final Logger log = LoggerFactory.getLogger(FailedSummaryRecoverer.class);

    private final MessageRecoverer deadLetter;
    private final MessageConverter converter;
    private final SummaryResultPublisher publisher;

    public FailedSummaryRecoverer(
            MessageRecoverer deadLetter, MessageConverter converter, SummaryResultPublisher publisher) {
        this.deadLetter = deadLetter;
        this.converter = converter;
        this.publisher = publisher;
    }

    @Override
    public void recover(Message message, Throwable cause) {
        deadLetter.recover(message, cause);
        message.getMessageProperties().setInferredArgumentType(SummaryRequestMessage.class);
        if (converter.fromMessage(message) instanceof SummaryRequestMessage request) {
            log.error("Zusammenfassung endgültig gescheitert: id={}", request.documentId());
            publisher.publish(SummaryResultMessage.failed(request.documentId(), "Verarbeitung gescheitert"));
        }
    }
}
