package com.docmanager.genai.messaging;

import com.docmanager.messaging.SummaryRequestMessage;
import com.docmanager.messaging.SummaryResultMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.support.converter.MessageConverter;

import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FailedSummaryRecovererTest {

    @Mock
    private MessageRecoverer deadLetter;

    @Mock
    private MessageConverter converter;

    @Mock
    private SummaryResultPublisher publisher;

    @InjectMocks
    private FailedSummaryRecoverer recoverer;

    @Test
    void sendsToDeadLetterAndPublishesFailureResult() {
        UUID id = UUID.randomUUID();
        MessageProperties properties = new MessageProperties();
        Message message = new Message(new byte[0], properties);
        RuntimeException cause = new RuntimeException("boom");
        when(converter.fromMessage(message)).thenReturn(new SummaryRequestMessage(id, "Text"));

        recoverer.recover(message, cause);

        verify(deadLetter).recover(message, cause);
        verify(publisher).publish(SummaryResultMessage.failed(id, "Verarbeitung gescheitert"));
    }

    @Test
    void skipsPublishingWhenPayloadIsNotSummaryRequest() {
        Message message = new Message(new byte[0], new MessageProperties());
        RuntimeException cause = new RuntimeException("boom");
        when(converter.fromMessage(message)).thenReturn("unexpected");

        recoverer.recover(message, cause);

        verify(deadLetter).recover(message, cause);
        verifyNoInteractions(publisher);
    }
}

