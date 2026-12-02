package com.docmanager.genai.messaging;

import com.docmanager.messaging.MessagingTopology;
import com.docmanager.messaging.SummaryResultMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SummaryResultPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private RabbitOperations operations;

    @InjectMocks
    private SummaryResultPublisher publisher;

    @Test
    void publishesAndWaitsForBrokerConfirm() {
        SummaryResultMessage result = SummaryResultMessage.succeeded(UUID.randomUUID(), "Kurzfassung");
        when(rabbitTemplate.invoke(any())).thenAnswer(invocation -> {
            RabbitOperations.OperationsCallback<?> callback = invocation.getArgument(0);
            return callback.doInRabbit(operations);
        });

        publisher.publish(result);

        verify(operations).convertAndSend(MessagingTopology.EXCHANGE, MessagingTopology.SUMMARY_RESULT_KEY, result);
        verify(operations).waitForConfirmsOrDie(5000);
    }

    @Test
    void propagatesAmqpExceptionWhenConfirmFails() {
        SummaryResultMessage result = SummaryResultMessage.failed(UUID.randomUUID(), "Fehler");
        when(rabbitTemplate.invoke(any())).thenAnswer(invocation -> {
            RabbitOperations.OperationsCallback<?> callback = invocation.getArgument(0);
            return callback.doInRabbit(operations);
        });
        doThrow(new AmqpException("nack")).when(operations).waitForConfirmsOrDie(5000);

        assertThatThrownBy(() -> publisher.publish(result)).isInstanceOf(AmqpException.class);
    }
}

