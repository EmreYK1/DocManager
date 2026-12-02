package com.docmanager.indexing.service.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import com.docmanager.indexing.exception.IndexingException;
import com.sun.net.httpserver.HttpServer;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Prüft den Index gegen einen kleinen lokalen HTTP-Server, der Elasticsearch simuliert. */
class ElasticsearchSearchIndexTest {

    private static final String SHARDS = "\"_shards\":{\"total\":1,\"successful\":1,\"failed\":0}";

    private HttpServer server;
    private RestClient restClient;
    private ElasticsearchSearchIndex index;
    private final List<String> requests = new ArrayList<>();
    private volatile int status = 200;
    private volatile boolean indexExists;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            requests.add(method + " " + path);
            String body;
            int code = status;
            if (code >= 400) {
                body = "{\"error\":{\"type\":\"boom\",\"reason\":\"kaputt\"},\"status\":" + code + "}";
            } else if ("HEAD".equals(method)) {
                code = indexExists ? 200 : 404;
                body = "";
            } else if ("DELETE".equals(method)) {
                body = "{\"_index\":\"documents\",\"_id\":\"x\",\"_version\":2,\"result\":\"deleted\"," + SHARDS
                        + ",\"_seq_no\":1,\"_primary_term\":1}";
            } else if (path.startsWith("/documents/_doc")) {
                code = 201;
                body = "{\"_index\":\"documents\",\"_id\":\"x\",\"_version\":1,\"result\":\"created\"," + SHARDS
                        + ",\"_seq_no\":0,\"_primary_term\":1}";
            } else {
                body = "{\"acknowledged\":true,\"shards_acknowledged\":true,\"index\":\"documents\"}";
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("X-Elastic-Product", "Elasticsearch");
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(code, "HEAD".equals(method) ? -1 : bytes.length);
            if (!"HEAD".equals(method)) {
                exchange.getResponseBody().write(bytes);
            }
            exchange.close();
        });
        server.start();
        restClient = RestClient.builder(
                        new HttpHost("127.0.0.1", server.getAddress().getPort()))
                .build();
        ElasticsearchClient client =
                new ElasticsearchClient(new RestClientTransport(restClient, new JacksonJsonpMapper()));
        index = new ElasticsearchSearchIndex(client, "documents");
    }

    @AfterEach
    void tearDown() throws IOException {
        restClient.close();
        server.stop(0);
    }

    @Test
    void indexesDocument() {
        UUID id = UUID.randomUUID();

        index.index(id, "a.pdf", "Hello");

        assertThat(requests).hasSize(1);
        assertThat(requests.getFirst()).contains("/documents/_doc/" + id);
    }

    @Test
    void indexFailureBecomesIndexingException() {
        status = 500;

        assertThatThrownBy(() -> index.index(UUID.randomUUID(), "a.pdf", "Hello"))
                .isInstanceOf(IndexingException.class);
    }

    @Test
    void deletesDocument() {
        UUID id = UUID.randomUUID();

        index.delete(id);

        assertThat(requests).containsExactly("DELETE /documents/_doc/" + id);
    }

    @Test
    void deleteFailureBecomesIndexingException() {
        status = 500;

        assertThatThrownBy(() -> index.delete(UUID.randomUUID())).isInstanceOf(IndexingException.class);
    }

    @Test
    void createsIndexOnStartWhenMissing() throws Exception {
        indexExists = false;

        index.run(null);

        assertThat(requests).containsExactly("HEAD /documents", "PUT /documents");
    }

    @Test
    void keepsExistingIndexOnStart() throws Exception {
        indexExists = true;

        index.run(null);

        assertThat(requests).containsExactly("HEAD /documents");
    }

    @Test
    void documentBodyKeepsValues() {
        var doc = new ElasticsearchSearchIndex.DocumentDocument("a.pdf", "Hello");

        assertThat(doc.filename()).isEqualTo("a.pdf");
        assertThat(doc.content()).isEqualTo("Hello");
    }
}
