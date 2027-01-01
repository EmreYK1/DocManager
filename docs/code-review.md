# Code-Review: Kriterien und Fundstellen

Zu jedem Kriterium der Angabe eine Stelle im Code, die man zeigen kann, und der Kern der Erklärung.

| Kriterium | Wo | Worum es geht |
|---|---|---|
| Unit-Tests, Abdeckung über 70 % | `*/src/test`, Report mit `mvn verify` | Alle Module liegen über 85 %, Zahlen unter [Entwicklung](entwicklung.md#testabdeckung) |
| REST-Service | `document-service/.../controller` | Dünne Controller: Anfrage prüfen, Service aufrufen, Ergebnis in ein DTO umwandeln |
| Queuing | `messaging-contract/MessagingConfig`, `MessagePublisher` | Ein Exchange, eine Queue pro Aufgabe, Wiederholungen, Dead-Letter-Queue. Gesendet wird erst nach dem Commit |
| Business-Layer | `document-service/.../service`, Entity `Document` | Services steuern den Ablauf, Regeln zum Status stehen in der Entity (`finishOcr`, `finishSummary`) |
| Data-Access-Layer | `document-service/.../repository`, `batch-service/.../repository` | Spring Data JPA, das Schema verwaltet Flyway |
| Entities und Mapping | `entity`, `mapper/ApiMapper` | Entities verlassen den Service nie über die API, MapStruct erzeugt den Code für die DTOs |
| Validierung | `dto/*Request` (`@NotBlank`, `@Size`), `DocumentService.requirePdf`, `access-log.xsd` | Formale Regeln an den DTOs, fachliche im Service, XML-Dateien über das XSD |
| Exception-Handling | `exception/`, `GlobalExceptionHandler` | Eigene Exceptions pro Schicht. Nur der Handler kennt den passenden HTTP-Status |
| Logging | `common.properties`, `@Slf4j` in Services und Listenern | IDs und Status, aber nie Dokumenttext oder API-Key |
| Dependency Injection | überall `@RequiredArgsConstructor` | Nur Konstruktor-Injection, dadurch lassen sich alle Klassen ohne Spring testen |
| Service Agents | `StorageService` (MinIO), `SearchIndexService` (Elasticsearch), `SummaryService` (Gemini), `OcrService` (Tesseract) | Jedes fremde System steckt hinter genau einer Klasse |
| Use Cases | `DocumentStoryTest` | Upload, Texterkennung, Suche, Zusammenfassung und Löschen in einem Test |
| Eigener Use Case mit eigenen Entities | `Folder`, `Comment`, `Tag` | Ordner verwalten, Dokumente kommentieren und mit Tags versehen |
| Batch | `batch-service/AccessLogJob`, `AccessLogImporter` | Der Job kümmert sich um Dateien, der Importer um den Inhalt |

## Fragen, die jeder beantworten können sollte

**Was macht `@Retryable` im `SummaryService`?**
Spring ruft die Methode bei einem vorübergehenden Fehler erneut auf, mit wachsender Pause. Klappt es auch beim letzten Versuch nicht, läuft die Methode mit `@Recover`.

**Warum `@TransactionalEventListener`?**
Nachrichten gehen erst nach dem Commit raus. Sonst könnte ein Worker ein Dokument bearbeiten, das am Ende gar nicht gespeichert wird.

**Was passiert mit einer Nachricht, die immer wieder scheitert?**
Nach vier Versuchen landet sie in `docmanager.dead-letter`. Dort geht sie nicht verloren und blockiert die Queue nicht.

**Was passiert, wenn eine Nachricht doppelt ankommt?**
Nichts. `finishOcr` wirkt nur im Status `OCR_PENDING`, `finishSummary` nur in `OCR_DONE`.

**Wie kommt die RabbitMQ-Konfiguration in jeden Dienst?**
Über Auto-Configuration: Spring Boot liest die Datei `AutoConfiguration.imports` aus `messaging-contract` und lädt `MessagingConfig` von selbst.

**Warum `@Scheduled` und nicht Spring Batch?**
Eine Datei ist klein und passt in eine Transaktion. Spring Batch lohnt sich bei großen Datenmengen und bräuchte eigene Tabellen.

**Was passiert, wenn der Batch dieselbe Datei zweimal liest?**
Der Schlüssel aus System, Tag und Dokument ist derselbe. Der Eintrag wird überschrieben, nicht doppelt gezählt.

**Warum hat `access_statistics` keinen Fremdschlüssel auf `documents`?**
Die Dienste sollen unabhängig bleiben, und die Zahlen sollen gültig bleiben, wenn ein Dokument gelöscht wird.
