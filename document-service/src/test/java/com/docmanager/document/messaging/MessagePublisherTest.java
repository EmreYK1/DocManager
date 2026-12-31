package com.docmanager.document.messaging;

import com.docmanager.document.messaging.MessagePublisher.OutgoingMessage;
import com.docmanager.messaging.MessagingTopology;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

@SpringJUnitConfig
class MessagePublisherTest {

    private static final OutgoingMessage MESSAGE = new OutgoingMessage(MessagingTopology.INDEX_KEY, "nachricht");

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private void verifySent() {
        verify(rabbitTemplate)
                .convertAndSend(MessagingTopology.EXCHANGE, MessagingTopology.INDEX_KEY, (Object) "nachricht");
    }

    @Test
    @DisplayName("Ohne Transaktion wird sofort gesendet")
    void withoutTransaction_sendsImmediately() {
        events.publishEvent(MESSAGE);
        verifySent();
    }

    @Test
    @DisplayName("In einer Transaktion wird erst nach dem Commit gesendet")
    void withinTransaction_sendsAfterCommit() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            events.publishEvent(MESSAGE);
            verifyNoInteractions(rabbitTemplate);
        });
        verifySent();
    }

    @Test
    @DisplayName("Nach einem Rollback wird nichts gesendet")
    void rollback_sendsNothing() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            events.publishEvent(MESSAGE);
            status.setRollbackOnly();
        });
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    @DisplayName("Ein Sendefehler wird geloggt und nicht weitergeworfen")
    void sendFailure_isOnlyLogged() {
        doThrow(new AmqpException("RabbitMQ weg"))
                .when(rabbitTemplate)
                .convertAndSend(MessagingTopology.EXCHANGE, MessagingTopology.INDEX_KEY, (Object) "nachricht");
        assertThatCode(() -> events.publishEvent(MESSAGE)).doesNotThrowAnyException();
    }

    @Configuration
    @EnableTransactionManagement
    @Import(MessagePublisher.class)
    static class Config {
        /** Transaktionen ohne Datenbank, nur für die Reihenfolge von Commit und Senden. */
        @Bean
        PlatformTransactionManager transactionManager() {
            return new AbstractPlatformTransactionManager() {
                @Override
                protected Object doGetTransaction() {
                    return new Object();
                }

                @Override
                protected void doBegin(Object transaction, TransactionDefinition definition) {}

                @Override
                protected void doCommit(DefaultTransactionStatus status) {}

                @Override
                protected void doRollback(DefaultTransactionStatus status) {}
            };
        }
    }
}
