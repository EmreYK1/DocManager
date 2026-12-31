package com.docmanager.document.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.elasticsearch.DataElasticsearchTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Stellt sicher, dass der Elasticsearch-Client beim Start keine Verbindung braucht
 * (CI hat kein Elasticsearch) und Verbindungsfehler als HTTP 503 ankommen.
 */
@DataElasticsearchTest(properties = "spring.elasticsearch.uris=http://localhost:1")
@Import(SearchIndexService.class)
class SearchIndexServiceTest {

    @Autowired
    private SearchIndexService service;

    @Test
    @DisplayName(
            "buildQuery: Fuzzy-Suche plus Teilstring-Suche im Dateinamen, damit 'helloworld' HelloWorld.pdf findet")
    void buildQuery_combinesFuzzyAndFilenameWildcard() {
        assertThat(SearchIndexService.buildQuery("helloworld").toString())
                .contains("multi_match", "\"fuzziness\":\"AUTO\"")
                .contains("wildcard", "*helloworld*", "\"case_insensitive\":true");
    }

    @Test
    @DisplayName("buildQuery: jedes Wort bekommt eigene Teilstring-Suche, Sonderzeichen werden maskiert")
    void buildQuery_perTermWildcards_andEscaping() {
        assertThat(SearchIndexService.buildQuery("hello wor*ld a").toString())
                .contains("*hello*", "*wor\\\\*ld*")
                .doesNotContain("\"*a*\"");
    }

    @Test
    @DisplayName("search() bei nicht erreichbarem Elasticsearch → 503")
    void search_unreachable_is503() {
        assertThatThrownBy(() -> service.search("Hello"))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode())
                        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }
}
