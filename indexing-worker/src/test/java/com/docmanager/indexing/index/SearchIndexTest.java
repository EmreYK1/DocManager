package com.docmanager.indexing.index;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.elasticsearch.DataElasticsearchTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Prüft den Index gegen einen kleinen lokalen HTTP-Server, der ein Elasticsearch ohne Index simuliert. */
@DataElasticsearchTest
class SearchIndexTest {

    private static final List<String> REQUESTS = new CopyOnWriteArrayList<>();
    private static final HttpServer SERVER = startServer();
    private static volatile boolean broken;

    @Autowired
    private SearchIndex index;

    @DynamicPropertySource
    static void url(DynamicPropertyRegistry registry) {
        registry.add(
                "spring.elasticsearch.uris",
                () -> "http://127.0.0.1:" + SERVER.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        SERVER.stop(0);
    }

    @BeforeEach
    void repair() {
        broken = false;
    }

    @Test
    void createsMissingIndexOnStart() {
        assertThat(REQUESTS).contains("HEAD /documents ").anySatisfy(r -> assertThat(r)
                .startsWith("PUT /documents ")
                .contains("\"filename\":{\"type\":\"text\"}", "\"content\":{\"type\":\"text\"}"));
    }

    @Test
    void savesAndDeletesDocuments() {
        index.save(new IndexedDocument("42", "a.pdf", "Hello"));
        index.deleteById("42");

        // Nur Dateiname und Inhalt, keine zusätzlichen Felder von Spring Data
        assertThat(REQUESTS)
                .contains("PUT /documents/_doc/42 {\"filename\":\"a.pdf\",\"content\":\"Hello\"}")
                .contains("DELETE /documents/_doc/42 ");
    }

    @Test
    void errorsAreThrownForRetry() {
        broken = true;
        assertThatThrownBy(() -> index.save(new IndexedDocument("1", "a.pdf", "Hello")))
                .isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> index.deleteById("1")).isInstanceOf(RuntimeException.class);
    }

    private static HttpServer startServer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                String method = exchange.getRequestMethod();
                String path = exchange.getRequestURI().getPath();
                String request = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                REQUESTS.add(method + " " + path + " " + request);
                int code = broken ? 500 : method.equals("HEAD") ? 404 : 200;
                String shards = "\"_shards\":{\"total\":1,\"successful\":1,\"failed\":0}";
                String body = broken
                        ? "{\"error\":{\"type\":\"boom\",\"reason\":\"kaputt\"},\"status\":500}"
                        : path.contains("/_doc/")
                                ? "{\"_index\":\"documents\",\"_id\":\"42\",\"_version\":1,\"result\":\""
                                        + (method.equals("DELETE") ? "deleted" : "created") + "\"," + shards
                                        + ",\"_seq_no\":0,\"_primary_term\":1}"
                                : path.endsWith("/_refresh")
                                        ? "{" + shards + "}"
                                        : "{\"acknowledged\":true,\"shards_acknowledged\":true,\"index\":\"documents\"}";
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("X-Elastic-Product", "Elasticsearch");
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                boolean head = method.equals("HEAD");
                exchange.sendResponseHeaders(code, head ? -1 : bytes.length);
                if (!head) {
                    exchange.getResponseBody().write(bytes);
                }
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
