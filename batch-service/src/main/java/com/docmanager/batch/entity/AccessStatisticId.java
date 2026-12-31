package com.docmanager.batch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDate;
import java.util.UUID;

@Embeddable
public record AccessStatisticId(
        String source,
        @Column(name = "access_date") LocalDate accessDate,
        @Column(name = "document_id") UUID documentId) {}
