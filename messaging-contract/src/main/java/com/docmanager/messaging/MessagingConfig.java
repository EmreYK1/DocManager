package com.docmanager.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RepublishMessageRecoverer;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.docmanager.messaging.MessagingTopology.*;

/**
 * Lädt Spring Boot in jedem Dienst automatisch. Jeder Dienst deklariert die gesamte Topologie. So geht keine
 * Nachricht verloren, nur weil ihr Empfänger noch nie gestartet war.
 */
@Slf4j
@AutoConfiguration
public class MessagingConfig {

    @Bean
    public Declarables topology() {
        TopicExchange exchange = new TopicExchange(EXCHANGE);
        List<Declarable> all = new ArrayList<>(List.of(exchange, new Queue(DEAD_LETTER_QUEUE)));
        Map.of(
                        OCR_REQUEST_QUEUE, OCR_REQUEST_KEY,
                        OCR_RESULT_QUEUE, OCR_RESULT_KEY,
                        INDEX_QUEUE, INDEX_KEY,
                        SUMMARY_REQUEST_QUEUE, SUMMARY_REQUEST_KEY,
                        SUMMARY_RESULT_QUEUE, SUMMARY_RESULT_KEY)
                .forEach((name, key) -> {
                    Queue queue = new Queue(name);
                    all.add(queue);
                    all.add(BindingBuilder.bind(queue).to(exchange).with(key));
                });
        return new Declarables(all);
    }

    /** Spring Boot nutzt den Converter für das RabbitTemplate und alle Listener. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    @ConditionalOnProperty("app.messaging.result-key")
    public ResultPublisher resultPublisher(
            RabbitTemplate rabbitTemplate, @Value("${app.messaging.result-key}") String resultKey) {
        return new ResultPublisher(rabbitTemplate, resultKey);
    }

    /**
     * Worker mit Ergebnis: Nach den Wiederholungen kommt der Auftrag in die Dead-Letter-Queue, und das Dokument
     * wird als fehlgeschlagen gemeldet, damit es nicht für immer wartet.
     */
    @Bean
    @ConditionalOnProperty("app.messaging.result-key")
    public MessageRecoverer reportingRecoverer(
            RabbitTemplate rabbitTemplate, MessageConverter converter, ResultPublisher publisher) {
        MessageRecoverer deadLetter = deadLetterRecoverer(rabbitTemplate);
        return (message, cause) -> {
            deadLetter.recover(message, cause);
            // Vom Auftrag wird nur die documentId gebraucht, die jeder Auftrag enthält
            message.getMessageProperties().setInferredArgumentType(ResultMessage.class);
            if (converter.fromMessage(message) instanceof ResultMessage request) {
                log.error("Auftrag endgültig gescheitert: id={}", request.documentId());
                publisher.publish(ResultMessage.failed(request.documentId(), "Verarbeitung gescheitert"));
            }
        };
    }

    /** Alle anderen Dienste: Die Nachricht kommt nur in die Dead-Letter-Queue. */
    @Bean
    @ConditionalOnMissingBean
    public MessageRecoverer deadLetterRecoverer(RabbitTemplate rabbitTemplate) {
        return new RepublishMessageRecoverer(rabbitTemplate, "", DEAD_LETTER_QUEUE);
    }
}
