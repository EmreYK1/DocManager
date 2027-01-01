# Architektur

Einen Überblick als Diagramm zeigt das [README](../README.md#architektur). Diese Seite beschreibt die Dienste, den Weg eines Dokuments, das Datenmodell und die wichtigsten Entscheidungen.

## Dienste

Docker Compose startet 11 Container.

| Container | Aufgabe |
|---|---|
| `webui` | liefert die Oberfläche über nginx aus und leitet `/api` an das Backend weiter |
| `document-service` | Backend mit REST-API, steuert den gesamten Ablauf und speichert alle Ergebnisse |
| `ocr-worker` | liest den Text mit Ghostscript und Tesseract aus dem PDF |
| `indexing-worker` | schreibt Dateiname und Text in den Suchindex |
| `genai-worker` | erstellt Zusammenfassungen mit Google Gemini |
| `batch-service` | liest täglich die [Zugriffslogs](zugriffslogs.md) externer Systeme ein |
| `db` | PostgreSQL für Dokumente, Ordner, Tags, Kommentare und Zugriffszahlen |
| `minio` | Dateispeicher für die PDFs |
| `rabbitmq` | Nachrichten zwischen Backend und Workern |
| `elasticsearch` | Volltextsuche |
| `kibana` | Einblick in den Suchindex, nur zur Kontrolle |

Die Daten liegen in Docker-Volumes und bleiben bei `docker compose down` erhalten.

Das Backend ist nach Schichten getrennt: `controller` (REST), `service` (Logik), `repository` (Datenbank), `entity`, `dto`, `mapper` (MapStruct), `messaging` (RabbitMQ) und `exception`. Was alle Dienste für RabbitMQ und Logging brauchen, steht einmal in `messaging-contract`.

## Weg eines Dokuments

```mermaid
sequenceDiagram
    actor N as Nutzer
    participant B as document-service
    participant O as ocr-worker
    participant I as indexing-worker
    participant G as genai-worker

    N->>B: PDF hochladen
    B->>B: PDF in MinIO, Dokument in PostgreSQL speichern
    B-->>N: 201, Status OCR_PENDING
    B-)O: document.processing
    O->>O: PDF aus MinIO holen, Text erkennen
    O-)B: document.ocr.result
    B->>B: Text speichern, Status OCR_DONE
    B-)I: document.index
    B-)G: document.summary
    I->>I: in Elasticsearch eintragen
    G->>G: Gemini aufrufen
    G-)B: document.summary.result
    B->>B: Zusammenfassung speichern, Status SUMMARY_DONE
```

Die Namen an den offenen Pfeilen sind die RabbitMQ-Queues. Festgelegt sind sie in `MessagingTopology` im Modul `messaging-contract`.

1. **Upload:** Das Backend prüft den Content-Type und ob die Datei mit `%PDF-` beginnt. Den Auftrag an den `ocr-worker` schickt es erst, wenn das Dokument gespeichert ist.
2. **Texterkennung:** Ghostscript wandelt das PDF in Bilder um, Tesseract liest den Text jeder Seite.
3. **Index:** Auch beim Umbenennen und Löschen bekommt der `indexing-worker` einen Auftrag. Nur er schreibt in den Index.
4. **Suche:** Das Backend fragt Elasticsearch nach passenden Dokumenten und lädt sie dann aus der Datenbank.
5. **Anzeige:** Solange Texterkennung oder Zusammenfassung laufen, lädt die Oberfläche alle 3 Sekunden neu, höchstens 5 Minuten lang.

## Status eines Dokuments

```mermaid
stateDiagram-v2
    [*] --> OCR_PENDING: hochgeladen
    OCR_PENDING --> OCR_DONE: Text erkannt
    OCR_PENDING --> FAILED: PDF nicht lesbar
    OCR_DONE --> SUMMARY_DONE: Zusammenfassung erstellt
    OCR_DONE --> SUMMARY_FAILED: Zusammenfassung gescheitert
```

| Status | Anzeige in der Oberfläche |
|---|---|
| `OCR_PENDING` | Text wird erkannt… |
| `OCR_DONE` | Durchsuchbar |
| `SUMMARY_DONE` | Zusammenfassung fertig |
| `SUMMARY_FAILED` | Zusammenfassung fehlgeschlagen, das Dokument bleibt durchsuchbar |
| `FAILED` | Texterkennung fehlgeschlagen |

Im Datenmodell gibt es außerdem `UPLOADED`. Der Wert wird derzeit nicht gesetzt.

## Datenmodell

```mermaid
erDiagram
    FOLDERS |o--o{ FOLDERS : "enthält"
    FOLDERS |o--o{ DOCUMENTS : "enthält"
    DOCUMENTS ||--o{ COMMENTS : "hat"
    DOCUMENTS ||--o{ DOCUMENT_TAGS : "hat"
    TAGS ||--o{ DOCUMENT_TAGS : "gehört zu"
    FOLDERS {
        uuid id PK
        varchar name
        uuid parent_id FK
    }
    DOCUMENTS {
        uuid id PK
        varchar filename
        varchar status
        text ocr_text
        text summary
        uuid folder_id FK
        varchar object_key
        bigint version
    }
    COMMENTS {
        uuid id PK
        varchar author
        varchar content
        uuid document_id FK
    }
    TAGS {
        uuid id PK
        varchar name UK
    }
    DOCUMENT_TAGS {
        uuid document_id PK, FK
        uuid tag_id PK, FK
    }
    ACCESS_STATISTICS {
        varchar source PK
        date access_date PK
        uuid document_id PK
        integer access_count
    }
```

Das Schema verwaltet Flyway, Änderungen kommen immer als neues Skript dazu. Die Tabelle `access_statistics` gehört dem `batch-service` und liegt in einem eigenen Schema `access_log`.

## Wenn etwas ausfällt

- **Nachricht scheitert:** Sie wird insgesamt viermal versucht, mit 1, 3 und 9 Sekunden Abstand. Danach landet sie in der Queue `docmanager.dead-letter` und kann in der RabbitMQ-Verwaltung erneut gesendet werden. Ein gescheiterter OCR-Auftrag setzt das Dokument auf `FAILED`.
- **Gemini antwortet nicht:** Der `genai-worker` versucht es dreimal. Danach wird der Status `SUMMARY_FAILED`, Text und Suche funktionieren weiter.
- **Nachricht kommt doppelt an:** Das schadet nicht, siehe unten.
- **Elasticsearch fehlt:** Die Suche meldet `503`, alles andere läuft weiter.

## Entscheidungen

### Das Backend stößt die Zusammenfassung an

Ursprünglich sollte der `genai-worker` gleichzeitig mit dem Backend auf das OCR-Ergebnis warten. Dann hätte die Zusammenfassung vor dem erkannten Text ankommen können. Jetzt schickt das Backend den Auftrag erst, wenn `OCR_DONE` gespeichert ist.

### Ergebnisse wirken nur im passenden Status

Ein OCR-Ergebnis zählt nur bei `OCR_PENDING`, eine Zusammenfassung nur bei `OCR_DONE`. Doppelte oder verspätete Nachrichten ändern deshalb nichts. Ändern zwei Vorgänge dasselbe Dokument gleichzeitig, verhindert die Versionsspalte, dass einer den anderen überschreibt.

### Nachrichten erst nach dem Commit

Aufträge gehen erst raus, wenn die Datenbank-Transaktion abgeschlossen ist. Sonst könnte ein Worker ein Dokument bearbeiten, das am Ende gar nicht gespeichert wurde.

### `@Scheduled` statt Spring Batch

Ein Zugriffslog ist klein und passt in eine Transaktion. Spring Batch lohnt sich bei großen Datenmengen und bräuchte eigene Tabellen.

### Zugriffszahlen ohne Fremdschlüssel

`access_statistics` verweist nicht auf `documents`. So bleiben die Dienste unabhängig und die Zahlen gültig, wenn ein Dokument gelöscht wird.
