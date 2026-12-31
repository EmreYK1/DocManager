package com.docmanager.indexing.index;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface SearchIndex extends ElasticsearchRepository<IndexedDocument, String> {}
