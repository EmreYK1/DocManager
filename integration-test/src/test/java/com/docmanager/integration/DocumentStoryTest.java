package com.docmanager.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;
import static org.awaitility.Awaitility.await;

/**
 * Die User-Story „Dokument hochladen und über den Inhalt wiederfinden“, gegen das mit Docker Compose gestartete
 * System. Alle Dienste sind echt. Anleitung: README, Abschnitt „Integrationstest ausführen“.
 */
class DocumentStoryTest {

    private static final String BASE_URL = System.getProperty("base-url", "http://localhost:8080");
    private static final Duration PROCESSING_TIME = Duration.ofMinutes(2);
    private static final Set<String> SUMMARY_FINISHED = Set.of("SUMMARY_DONE", "SUMMARY_FAILED");

    private static final RestClient HTTP = RestClient.create(BASE_URL);

    private String documentId;

    @BeforeAll
    static void systemIsRunning() {
        try {
            HTTP.get().uri("/documents").retrieve().toBodilessEntity();
        } catch (ResourceAccessException e) {
            fail("DocManager ist unter " + BASE_URL + " nicht erreichbar. Zuerst starten: "
                    + "docker compose up -d --build --wait");
        }
    }

    /** Räumt auch auf, wenn der Test vorher scheitert. */
    @AfterEach
    void deleteDocument() {
        if (documentId != null) {
            HTTP.delete().uri("/documents/{id}", documentId).retrieve().toBodilessEntity();
        }
    }

    @Test
    void uploadedDocumentIsRecognizedSummarizedAndFound() {
        documentId = upload();

        await("Texterkennung (ocr-worker)")
                .atMost(PROCESSING_TIME)
                .failFast("Texterkennung fehlgeschlagen", () -> status().equals("FAILED"))
                .until(() -> !status().equals("OCR_PENDING"));
        assertThat(document().get("ocrText").asText()).contains("Hello");

        await("Suchindex (indexing-worker)").atMost(PROCESSING_TIME).untilAsserted(() -> {
            assertThat(search("Hello")).contains(documentId);
            assertThat(search("Helo")).as("Suche mit Tippfehler").contains(documentId);
        });

        // Ob Gemini antwortet, hängt von API-Key und Tageslimit ab. Der Ablauf muss aber immer zu Ende gehen.
        await("Zusammenfassung (genai-worker)")
                .atMost(PROCESSING_TIME)
                .until(() -> SUMMARY_FINISHED.contains(status()));

        String deletedId = documentId;
        deleteDocument();
        documentId = null;
        await("Löschen aus dem Suchindex").atMost(PROCESSING_TIME).untilAsserted(() -> assertThat(search("Hello"))
                .doesNotContain(deletedId));
    }

    private static String upload() {
        var form = new LinkedMultiValueMap<String, Object>();
        form.add("file", new FileSystemResource("../docs/samples/HelloWorld.pdf"));
        ResponseEntity<JsonNode> response =
                HTTP.post().uri("/documents/upload").body(form).retrieve().toEntity(JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody().get("id").asText();
    }

    private JsonNode document() {
        return HTTP.get().uri("/documents/{id}", documentId).retrieve().body(JsonNode.class);
    }

    private String status() {
        return document().get("status").asText();
    }

    private static List<String> search(String text) {
        return HTTP.get()
                .uri("/documents/search?q={q}", text)
                .retrieve()
                .body(JsonNode.class)
                .findValuesAsText("id");
    }
}
