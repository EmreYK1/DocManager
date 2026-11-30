package com.docmanager.genai.config;

import com.docmanager.genai.messaging.FailedSummaryRecoverer;
import com.docmanager.genai.messaging.SummaryResultPublisher;
import com.docmanager.messaging.MessagingConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import(MessagingConfig.class)
public class RabbitMQConfig {

    @Bean
    public MessageRecoverer messageRecoverer(
            RabbitTemplate rabbitTemplate, MessageConverter converter, SummaryResultPublisher publisher) {
        return new FailedSummaryRecoverer(MessagingConfig.deadLetterRecoverer(rabbitTemplate), converter, publisher);
    }
}
