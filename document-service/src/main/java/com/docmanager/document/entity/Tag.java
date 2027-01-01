package com.docmanager.document.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Locale;
import java.util.UUID;

/** Schlagwort, das mehrere Dokumente gemeinsam haben können, unabhängig von Ordnern. */
@Entity
@Table(name = "tags")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Tag implements Comparable<Tag> {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    public Tag(String name) {
        this.name = normalize(name);
    }

    /** Kleinschreibung, damit „Rechnung“ und „rechnung“ derselbe Tag sind. */
    public static String normalize(String name) {
        return name.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public int compareTo(Tag other) {
        return name.compareTo(other.name);
    }
}
