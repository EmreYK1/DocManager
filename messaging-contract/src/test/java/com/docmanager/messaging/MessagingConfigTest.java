package com.docmanager.messaging;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class MessagingConfigTest {

    private static final String RESULT_KEY = "app.messaging.result-key=" + MessagingTopology.OCR_RESULT_KEY;

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final RabbitOperations operations = mock(RabbitOperations.class);
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(MessagingConfig.class))
            .withBean(RabbitTemplate.class, () -> rabbitTemplate);
    private final UUID id = UUID.randomUUID();

    private void runCallbacks() {
        when(rabbitTemplate.invoke(any())).thenAnswer(inv -> inv.<RabbitOperations.OperationsCallback<?>>getArgument(0)
                .doInRabbit(operations));
    }

    @Test
    @DisplayName("Jeder Dienst deklariert alle Queues, jede Queue außer der Dead-Letter-Queue ist gebunden")
    void declaresWholeTopology() {
        context.run(ctx -> {
            Declarables topology = ctx.getBean(Declarables.class);
            assertThat(topology.getDeclarablesByType(Queue.class))
                    .extracting(Queue::getName)
                    .containsExactlyInAnyOrder(
                            MessagingTopology.OCR_REQUEST_QUEUE,
                            MessagingTopology.OCR_RESULT_QUEUE,
                            MessagingTopology.INDEX_QUEUE,
                            MessagingTopology.SUMMARY_REQUEST_QUEUE,
                            MessagingTopology.SUMMARY_RESULT_QUEUE,
                            MessagingTopology.DEAD_LETTER_QUEUE);
            assertThat(topology.getDeclarablesByType(Binding.class))
                    .extracting(b -> b.getRoutingKey() + " -> " + b.getDestination())
                    .containsExactlyInAnyOrder(
                            "document.process -> document.processing",
                            "document.ocr.done -> document.ocr.result",
                            "document.index -> document.index",
                            "document.summarize -> document.summary",
                            "document.summary.done -> document.summary.result");
        });
    }

    @Test
    @DisplayName("Ein Ergebnis wird gesendet und auf die Bestätigung gewartet")
    void publisher_waitsForConfirm() {
        runCallbacks();
        ResultMessage result = ResultMessage.succeeded(id, "Text");
        new ResultPublisher(rabbitTemplate, MessagingTopology.OCR_RESULT_KEY).publish(result);

        verify(operations).convertAndSend(MessagingTopology.EXCHANGE, MessagingTopology.OCR_RESULT_KEY, result);
        verify(operations).waitForConfirmsOrDie(5000);
    }

    @Test
    void publisher_failsWithoutConfirm() {
        runCallbacks();
        doThrow(new AmqpException("nack")).when(operations).waitForConfirmsOrDie(anyLong());
        ResultPublisher publisher = new ResultPublisher(rabbitTemplate, "key");
        ResultMessage result = ResultMessage.failed(id, "Fehler");

        assertThatThrownBy(() -> publisher.publish(result)).isInstanceOf(AmqpException.class);
    }

    @Test
    @DisplayName("Worker: Nach allen Wiederholungen Dead-Letter-Queue und Dokument als fehlgeschlagen melden")
    void recoverer_deadLettersAndReportsFailure() {
        runCallbacks();
        for (Object request : new Object[] {new OcrRequestMessage(id, "key"), new SummaryRequestMessage(id, "Text")}) {
            clearInvocations(rabbitTemplate, operations);
            context.withPropertyValues(RESULT_KEY).run(ctx -> {
                Message message = ctx.getBean(MessageConverter.class).toMessage(request, new MessageProperties());
                ctx.getBean(MessageRecoverer.class).recover(message, new IllegalStateException("weg"));

                verify(rabbitTemplate).send(eq(""), eq(MessagingTopology.DEAD_LETTER_QUEUE), eq(message));
                verify(operations)
                        .convertAndSend(
                                MessagingTopology.EXCHANGE,
                                MessagingTopology.OCR_RESULT_KEY,
                                ResultMessage.failed(id, "Verarbeitung gescheitert"));
            });
        }
    }

    @Test
    @DisplayName("Dienste ohne Ergebnis: nur Dead-Letter-Queue")
    void recoverer_withoutResultKey_onlyDeadLetters() {
        context.run(ctx -> {
            Message message = new Message(new byte[0], new MessageProperties());
            ctx.getBean(MessageRecoverer.class).recover(message, new IllegalStateException("weg"));

            assertThat(ctx).doesNotHaveBean(ResultPublisher.class);
            verify(rabbitTemplate).send(eq(""), eq(MessagingTopology.DEAD_LETTER_QUEUE), eq(message));
            verify(rabbitTemplate, never()).invoke(any());
        });
    }
}
