package com.docmanager.document.repository;

import com.docmanager.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

    @Query("select d from Document d where :tag member of d.tags")
    List<Document> findByTag(String tag);
}
