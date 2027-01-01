package com.docmanager.document.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.SortNatural;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;

@Entity
@Table(name = "documents")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Verhindert, dass sich gleichzeitige Änderungen gegenseitig überschreiben. */
    @Version
    private long version;

    @Setter
    @Column(nullable = false)
    private String filename;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentStatus status;

    @Column(name = "ocr_text", columnDefinition = "text")
    private String ocrText;

    @Column(name = "summary", columnDefinition = "text")
    private String summary;

    /** {@code null} bedeutet: in keinem Ordner. */
    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id")
    private Folder folder;

    @Column(name = "object_key")
    private String objectKey;

    // Listen zeigen die Tags an: SUBSELECT lädt sie für alle Dokumente mit einer einzigen Abfrage
    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "document_tags", joinColumns = @JoinColumn(name = "document_id"))
    @Column(name = "tag", nullable = false, length = 50)
    @SortNatural
    private SortedSet<String> tags = new TreeSet<>();

    // Kommentare werden mit dem Dokument gelöscht
    @OneToMany(mappedBy = "document", cascade = CascadeType.REMOVE)
    private List<Comment> comments = new ArrayList<>();

    public Document(String filename, String contentType, long sizeBytes, Folder folder, String objectKey) {
        this.filename = filename;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.folder = folder;
        this.objectKey = objectKey;
        this.uploadedAt = Instant.now();
        this.status = DocumentStatus.OCR_PENDING;
    }

    /**
     * Trägt das Ergebnis der Texterkennung ein.
     *
     * @return {@code false}, wenn kein Ergebnis mehr erwartet wird, z. B. weil dieselbe Nachricht
     *         zweimal ankommt. Das Dokument bleibt dann unverändert.
     */
    public boolean finishOcr(boolean success, String text) {
        if (status != DocumentStatus.OCR_PENDING) {
            return false;
        }
        ocrText = text;
        status = success ? DocumentStatus.OCR_DONE : DocumentStatus.FAILED;
        return true;
    }

    /** Wie {@link #finishOcr}, aber für die Zusammenfassung. Scheitert sie, bleibt der OCR-Text erhalten. */
    public boolean finishSummary(boolean success, String text) {
        if (status != DocumentStatus.OCR_DONE) {
            return false;
        }
        summary = text;
        status = success ? DocumentStatus.SUMMARY_DONE : DocumentStatus.SUMMARY_FAILED;
        return true;
    }

    /** Ersetzt alle Tags. Kleinschreibung, damit „Rechnung“ und „rechnung“ derselbe Tag sind. */
    public void replaceTags(Collection<String> newTags) {
        tags.clear();
        newTags.forEach(tag -> tags.add(normalizeTag(tag)));
    }

    /** So werden Tags gespeichert und gesucht. */
    public static String normalizeTag(String tag) {
        return tag.strip().toLowerCase(Locale.ROOT);
    }

    /** Durchsuchbar ist ein Dokument erst, wenn sein Text erkannt wurde. */
    public boolean isSearchable() {
        return ocrText != null;
    }
}
