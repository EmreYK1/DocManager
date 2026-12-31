package com.docmanager.batch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Wie oft ein Dokument an einem Tag über ein externes System aufgerufen wurde. */
@Entity
@Table(name = "access_statistics")
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccessStatistic {

    /** Der fachliche Schlüssel sorgt dafür, dass erneutes Speichern überschreibt statt doppelt zu zählen. */
    @EmbeddedId
    private AccessStatisticId id;

    @Column(name = "access_count", nullable = false)
    private int accessCount;
}
