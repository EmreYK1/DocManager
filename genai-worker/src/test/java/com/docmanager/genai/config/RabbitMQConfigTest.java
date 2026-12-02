package com.docmanager.genai.config;

import com.docmanager.genai.messaging.FailedSummaryRecoverer;
import com.docmanager.genai.messaging.SummaryResultPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.support.converter.MessageConverter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RabbitMQConfigTest {

    @Test
    void createsFailedSummaryRecovererBean() {
        MessageRecoverer recoverer = new RabbitMQConfig()
                .messageRecoverer(
                        mock(RabbitTemplate.class), mock(MessageConverter.class), mock(SummaryResultPublisher.class));

        assertThat(recoverer).isInstanceOf(FailedSummaryRecoverer.class);
    }
}

