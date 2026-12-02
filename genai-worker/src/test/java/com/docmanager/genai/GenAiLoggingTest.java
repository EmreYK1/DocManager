package com.docmanager.genai;

import com.docmanager.genai.messaging.SummaryListener;
import com.docmanager.genai.messaging.SummaryResultPublisher;
import com.docmanager.genai.service.impl.GeminiSummaryService;
import com.docmanager.messaging.SummaryRequestMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(OutputCaptureExtension.class)
class GenAiLoggingTest {

    @Test
    void logsAllPipelineStepsWithoutExposingApiKeyOrOcrText(CapturedOutput output) {
        String secretApiKey = "super-secret-api-key";
        String secretOcrText = "Vertraulicher OCR-Text im Dokument";
        UUID docId = UUID.randomUUID();

        RestClient.Builder builder = RestClient.builder().baseUrl("http://gemini.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://gemini.test/v1beta/models/test-model:generateContent"))
                .andRespond(withSuccess("""
                        {"candidates": [{"finishReason": "STOP", "content": {"parts": [{"text": "Kurze Antwort"}]}}]}""", MediaType.APPLICATION_JSON));

        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RabbitOperations operations = mock(RabbitOperations.class);
        when(rabbitTemplate.invoke(any())).thenAnswer(invocation -> {
            RabbitOperations.OperationsCallback<?> callback = invocation.getArgument(0);
            return callback.doInRabbit(operations);
        });

        GeminiSummaryService service = new GeminiSummaryService(builder.build(), secretApiKey, "test-model", 1000);
        SummaryResultPublisher publisher = new SummaryResultPublisher(rabbitTemplate);
        SummaryListener listener = new SummaryListener(service, publisher);

        listener.handleSummaryRequest(new SummaryRequestMessage(docId, secretOcrText));

        assertThat(output)
                .contains("Zusammenfassungs-Anfrage empfangen: id=" + docId + ", textLaenge=" + secretOcrText.length())
                .contains("Starte Gemini-API-Aufruf: modell=test-model, textLaenge=" + secretOcrText.length())
                .contains("Zusammenfassung erstellt: id=" + docId + ", laenge=13")
                .contains("Sende Zusammenfassungs-Ergebnis: id=" + docId + ", success=true")
                .doesNotContain(secretApiKey)
                .doesNotContain(secretOcrText);
    }
}
