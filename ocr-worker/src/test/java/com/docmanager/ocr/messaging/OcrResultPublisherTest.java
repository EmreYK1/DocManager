package com.docmanager.ocr.messaging;

import com.docmanager.messaging.MessagingTopology;
import com.docmanager.messaging.OcrResultMessage;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OcrResultPublisherTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final RabbitOperations operations = mock(RabbitOperations.class);
    private final OcrResultPublisher publisher = new OcrResultPublisher(rabbitTemplate);

    private void runCallbackOn(RabbitOperations ops) {
        when(rabbitTemplate.invoke(any())).thenAnswer(invocation -> {
            RabbitOperations.OperationsCallback<?> callback = invocation.getArgument(0);
            return callback.doInRabbit(ops);
        });
    }

    @Test
    void sendsResultAndWaitsForConfirm() {
        OcrResultMessage result = OcrResultMessage.failed(UUID.randomUUID(), "Fehler");
        runCallbackOn(operations);

        publisher.publish(result);

        verify(operations).convertAndSend(MessagingTopology.EXCHANGE, MessagingTopology.OCR_RESULT_KEY, result);
        verify(operations).waitForConfirmsOrDie(anyLong());
    }

    @Test
    void failsWhenBrokerDoesNotConfirm() {
        runCallbackOn(operations);
        doThrow(new IllegalStateException("kein Confirm")).when(operations).waitForConfirmsOrDie(anyLong());

        assertThatThrownBy(() -> publisher.publish(OcrResultMessage.failed(UUID.randomUUID(), "Fehler")))
                .isInstanceOf(IllegalStateException.class);
    }
}
