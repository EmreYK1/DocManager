package com.docmanager.genai.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

/** Läuft im Spring-Kontext, damit auch die Wiederholungen mit @Retryable geprüft werden. */
@RestClientTest(
        components = SummaryService.class,
        properties = {
            "app.gemini.api-key=geheimer-key",
            "app.gemini.model=test-model",
            "app.gemini.max-input-chars=20",
            "app.gemini.retry.max-attempts=3",
            "app.gemini.retry.delay-ms=1"
        })
@ImportAutoConfiguration(AopAutoConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class SummaryServiceTest {

    private static final String URL =
            "https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent";
    private static final String OK = """
            {"candidates": [{"finishReason": "STOP", "content": {"parts": [{"text": "ok"}]}}]}""";

    @Autowired
    private MockRestServiceServer server;

    @Autowired
    private SummaryService service;

    @BeforeEach
    void reset() {
        server.reset();
    }

    @Test
    void sendsPromptAndTextAndReturnsSummaryWithoutLoggingSecrets(CapturedOutput output) {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "geheimer-key"))
                .andExpect(jsonPath("$.systemInstruction.parts[0].text").value(SummaryService.PROMPT))
                .andExpect(jsonPath("$.systemInstruction.role").doesNotExist())
                .andExpect(jsonPath("$.contents[0].role").value("user"))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value("Beispieltext"))
                .andRespond(withSuccess("""
                        {"candidates": [{"finishReason": "STOP", "index": 0, "content": {"role": "model", "parts": [
                          {"text": "Überlegung", "thought": true},
                          {"text": " Eine kurze Zusammenfassung. ", "thoughtSignature": "abc"}
                        ]}}], "modelVersion": "test-model"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(service.summarize("Beispieltext")).isEqualTo("Eine kurze Zusammenfassung.");
        server.verify();
        assertThat(output)
                .contains("Starte Gemini-API-Aufruf: modell=test-model, textLaenge=12")
                .doesNotContain("geheimer-key")
                .doesNotContain("Beispieltext");
    }

    @ParameterizedTest
    @MethodSource("longTexts")
    @DisplayName("Kürzt an der Wortgrenze, sonst hart, aber ohne ein Emoji zu zerteilen")
    void truncatesLongText(String text, String sent) {
        server.expect(jsonPath("$.contents[0].parts[0].text").value(sent))
                .andRespond(withSuccess(OK, MediaType.APPLICATION_JSON));
        service.summarize(text);
        server.verify();
    }

    static List<Object[]> longTexts() {
        return List.of(
                new Object[] {"eins zwei drei vier fünf sechs", "eins zwei drei vier"},
                new Object[] {"a".repeat(19) + "😀" + "b".repeat(10), "a".repeat(19)});
    }

    @Test
    @DisplayName("Wiederholt bei 5xx, 429 und Timeout")
    void retriesTransientErrors() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        server.expect(requestTo(URL)).andRespond(withSuccess(OK, MediaType.APPLICATION_JSON));
        assertThat(service.summarize("Text")).isEqualTo("ok");
        server.verify();

        server.reset();
        server.expect(requestTo(URL)).andRespond(withException(new SocketTimeoutException("read timed out")));
        server.expect(requestTo(URL)).andRespond(withSuccess(OK, MediaType.APPLICATION_JSON));
        assertThat(service.summarize("Text")).isEqualTo("ok");
        server.verify();
    }

    @ParameterizedTest
    @CsvSource({"429, Gemini-Limit", "503, Status 503"})
    void givesUpAfterMaxAttempts(int status, String message) {
        server.expect(ExpectedCount.times(3), requestTo(URL)).andRespond(withStatus(HttpStatus.valueOf(status)));
        assertThatThrownBy(() -> service.summarize("Text"))
                .isInstanceOf(GenAiException.class)
                .hasMessageContaining(message);
        server.verify();
    }

    @Test
    void givesUpAfterMaxAttemptsOnTimeout() {
        server.expect(ExpectedCount.times(3), requestTo(URL))
                .andRespond(withException(new SocketTimeoutException("read timed out")));
        assertThatThrownBy(() -> service.summarize("Text"))
                .isInstanceOf(GenAiException.class)
                .hasMessageContaining("nicht erreichbar (Timeout)");
        server.verify();
    }

    @ParameterizedTest
    @CsvSource({"400, Status 400", "401, API-Key abgelehnt", "403, API-Key abgelehnt"})
    void doesNotRetryOtherClientErrors(int status, String message) {
        server.expect(ExpectedCount.once(), requestTo(URL)).andRespond(withStatus(HttpStatus.valueOf(status)));
        assertThatThrownBy(() -> service.summarize("Text"))
                .isInstanceOf(GenAiException.class)
                .hasMessageContaining(message);
        server.verify();
    }

    @ParameterizedTest
    @MethodSource("unusableAnswers")
    void unusableAnswersFailWithoutRetry(String json, String message) {
        server.expect(ExpectedCount.once(), requestTo(URL)).andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> service.summarize("Text"))
                .isInstanceOf(GenAiException.class)
                .hasMessageContaining(message);
    }

    static List<Object[]> unusableAnswers() {
        return List.of(
                new Object[] {"{\"promptFeedback\": {\"blockReason\": \"SAFETY\"}}", "SAFETY"},
                new Object[] {"{}", "unbekannt"},
                new Object[] {
                    "{\"candidates\": [{\"finishReason\": \"MAX_TOKENS\", \"content\": {\"parts\": [{\"text\": \"Halb\"}]}}]}",
                    "MAX_TOKENS"
                },
                new Object[] {"{\"candidates\": [{\"finishReason\": \"STOP\", \"content\": {}}]}", "leere Antwort"},
                new Object[] {"{\"candidates\": [{\"finishReason\": \"STOP\"}]}", "leere Antwort"});
    }

    @Test
    @DisplayName("Ohne Key startet der Dienst mit einer Fehlermeldung und ruft Gemini nicht auf")
    void missingKey_isReported(CapturedOutput output) {
        SummaryService withoutKey = new SummaryService(RestClient.builder(), "http://gemini.test", " ", "m", 20);
        withoutKey.checkConfiguration();
        service.checkConfiguration();

        assertThatThrownBy(() -> withoutKey.summarize("Text")).hasMessageContaining("GEMINI_API_KEY");
        assertThat(output)
                .contains("GEMINI_API_KEY ist nicht gesetzt")
                .contains("Gemini ist konfiguriert, Modell: test-model")
                .doesNotContain("geheimer-key");
    }
}
