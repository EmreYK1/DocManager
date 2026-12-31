package com.docmanager.document.repository;

import com.docmanager.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    List<Document> findByTagsNameIgnoreCase(String tagName);
}
