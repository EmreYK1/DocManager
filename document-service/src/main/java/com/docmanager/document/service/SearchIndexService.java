package com.docmanager.document.service;

import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.annotation.Id;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/** Lesender Zugriff auf den Suchindex. Geschrieben wird er nur vom indexing-worker. */
@Service
@RequiredArgsConstructor
public class SearchIndexService {

    private static final int MAX_HITS = 100;
    private static final int MIN_WILDCARD_TERM_LENGTH = 2;

    private final ElasticsearchOperations elasticsearch;

    @Value("${app.elasticsearch.index}")
    private final String indexName;

    /** Vom Treffer wird nur die ID gebraucht, die Daten kommen aus der Datenbank. */
    record IndexEntry(@Id String id) {}

    /** @return Dokument-IDs der Treffer, nach Relevanz sortiert */
    public List<UUID> search(String text) {
        NativeQuery query = NativeQuery.builder()
                .withQuery(buildQuery(text))
                .withPageable(PageRequest.of(0, MAX_HITS))
                .build();
        try {
            return elasticsearch.search(query, IndexEntry.class, IndexCoordinates.of(indexName)).stream()
                    .map(hit -> UUID.fromString(hit.getId()))
                    .toList();
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Suche derzeit nicht verfügbar", e);
        }
    }

    /**
     * Fuzzy-Suche auf Inhalt und Dateiname (findet auch Tippfehler) plus Teilstring-Suche im
     * Dateinamen. Letztere ist nötig, weil Elasticsearch „HelloWorld.pdf“ als EIN Wort
     * („helloworld.pdf“) indexiert und „helloworld“ sonst zu weit davon entfernt wäre.
     */
    static Query buildQuery(String text) {
        BoolQuery.Builder bool = new BoolQuery.Builder()
                .minimumShouldMatch("1")
                .should(s -> s.multiMatch(
                        m -> m.query(text).fields("content", "filename").fuzziness("AUTO")));
        for (String term : text.trim().split("\\s+")) {
            if (term.length() >= MIN_WILDCARD_TERM_LENGTH) {
                String pattern = "*" + term.replaceAll("[\\\\*?]", "\\\\$0") + "*";
                bool.should(
                        s -> s.wildcard(w -> w.field("filename").value(pattern).caseInsensitive(true)));
            }
        }
        return bool.build()._toQuery();
    }
}
