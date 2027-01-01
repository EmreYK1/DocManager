# Entwicklung

## Lokal ohne Docker-Stack starten

Man kann Backend und Oberfläche auch ohne den ganzen Docker-Stack starten. Dafür braucht man JDK 25, Maven und Node 22. Die Dienste, die man dabei braucht, lassen sich trotzdem über Docker starten:

```bash
docker compose up -d db rabbitmq minio elasticsearch
```

Backend bauen und starten:

```bash
mvn package
java -jar document-service/target/document-service-*.jar
```

Oberfläche mit dem Dev-Server auf http://localhost:5173. Aufrufe an `/api` gehen dabei an das Backend auf Port 8080:

```bash
cd webui
npm install
npm run dev
```

Falls auf deinem Rechner schon ein eigenes PostgreSQL auf Port 5432 läuft, verbindet sich alles, was lokal außerhalb von Docker startet (zum Beispiel das Backend per `java -jar`), mit diesem und nicht mit dem Container. Dann hilft es, das lokale PostgreSQL zu stoppen oder die Variable `DB_URL` anzupassen.

## Tests und Prüfungen

```bash
mvn test                       # Backend, alle Module (braucht Docker)
mvn verify                     # zusätzlich JaCoCo-Reports erzeugen
mvn spotless:apply             # Java-Code formatieren

cd webui
npm test                       # Oberfläche
npm run lint                   # ESLint und Prettier ("npm run format" formatiert)
npm run typecheck              # TypeScript im Ordner api
```

Die meisten Backend-Tests sind Unit-Tests. `DocumentFlowIntegrationTest` prüft den Weg eines Dokuments durch das echte Backend. PostgreSQL, RabbitMQ und MinIO startet er selbst als Container (Testcontainers), dafür muss nur Docker laufen.

Der Test `SummaryServiceRealTest` im `genai-worker` ruft die echte Gemini-API auf. Er läuft nur, wenn `GEMINI_API_KEY` im Terminal gesetzt ist, sonst wird er übersprungen. Die anderen Tests simulieren die API.

Der Test `recognizesHelloInHelloWorldPdf` in `OcrServiceTest` (`ocr-worker`) liest das echte `HelloWorld.pdf`. Er läuft nur, wenn Tesseract und Ghostscript installiert sind, sonst wird er übersprungen. Die Tests der Oberfläche benutzen Vitest und Testing Library und mocken die API.

Wie man den großen Integrationstest startet, steht im [README](../README.md#integrationstest-ausführen). Der Unterschied zu `DocumentFlowIntegrationTest`: Dieser läuft bei jedem `mvn test` mit, startet nur das Backend und spielt die Worker selbst nach. `DocumentStoryTest` prüft die Container, wie sie wirklich ausgeliefert werden.

## Testabdeckung

Die Abdeckung misst JaCoCo. Nach `mvn verify` liegt der Report pro Modul unter `<modul>/target/site/jacoco/index.html`. Gemessen wird die Abdeckung der Instruktionen (Stand 01.01.2027):

| Modul | Abdeckung |
|---|---|
| `document-service` | 92,4 % |
| `batch-service` | 97,2 % |
| `genai-worker` | 98,1 % |
| `indexing-worker` | 91,5 % |
| `ocr-worker` | 94,0 % |
| `messaging-contract` | 87,1 % |

Das Ziel des Code-Reviews sind über 70 %. Welche Stelle im Code zu welchem Kriterium passt, steht in [code-review.md](code-review.md).

## Umgebungsvariablen

In Docker setzt `docker-compose.yml` alle nötigen Werte. Läuft ein Dienst ohne Docker, gelten die Standardwerte, und die zeigen auf `localhost`. Die Zugangsdaten sind reine Entwicklungswerte.

Das Backend (`document-service`) kennt diese Variablen:

- `DB_URL`, `DB_USER`, `DB_PASSWORD`: die Datenbank (Standard `jdbc:postgresql://localhost:5432/docmanager`, `docmanager`, `docmanager`)
- `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASS`: RabbitMQ (Standard `localhost`, `5672`, `guest`, `guest`)
- `MINIO_URL`, `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY`, `MINIO_BUCKET`: MinIO (Standard `http://localhost:9000`, `minioadmin`, `minioadmin`, `documents`)
- `ELASTICSEARCH_URL`, `ELASTICSEARCH_INDEX`: Elasticsearch (Standard `http://localhost:9200` und `documents`)

Der `ocr-worker` nutzt dieselben Variablen für RabbitMQ und MinIO. Dazu kommen:

- `OCR_LANGUAGE`: die Sprachen für Tesseract (Standard `deu+eng`)
- `OCR_TIMEOUT_SECONDS`: wie lange ein einzelner Aufruf von Ghostscript oder Tesseract höchstens dauern darf (Standard `120`)
- `OCR_GS_COMMAND` und `OCR_TESSERACT_COMMAND`: Name der Programme (Standard `gs` und `tesseract`, unter Windows heißt Ghostscript `gswin64c`)

Der `indexing-worker` braucht die Variablen für RabbitMQ sowie `ELASTICSEARCH_URL` und `ELASTICSEARCH_INDEX`.

Der `genai-worker` braucht die Variablen für RabbitMQ. Dazu nutzt er `GEMINI_API_KEY` (nötig für Gemini) und `GEMINI_MODEL` (Standard `gemini-3.8-flash`), `GEMINI_TIMEOUT` (Standard `60s`), `GEMINI_MAX_INPUT_CHARS` (Standard `100000`, längerer Text wird gekürzt), `GEMINI_RETRY_MAX_ATTEMPTS` (Standard `3`) und `GEMINI_RETRY_DELAY_MS` (Standard `2000`, verdoppelt sich bei jeder Wiederholung). Ohne Docker liest er die `.env` nicht, dann müssen die Variablen im Terminal gesetzt sein.

Der `batch-service` braucht die Variablen für die Datenbank. Dazu kommen:

- `BATCH_CRON`: der Zeitplan mit sechs Feldern, von der Sekunde bis zum Wochentag (Standard `0 0 1 * * *`, also täglich um 01:00 Uhr)
- `BATCH_ZONE`: die Zeitzone für den Zeitplan (Standard `Europe/Vienna`)
- `BATCH_FILE_PATTERN`: welche Dateinamen eingelesen werden (Standard `*.xml`)
- `BATCH_INPUT_DIR`, `BATCH_ARCHIVE_DIR`, `BATCH_ERROR_DIR`: die Ordner (Standard `input`, `archive` und `error` unter `data/access-logs`)

Das Datenbankschema verwaltet Flyway (`document-service/src/main/resources/db/migration`). Der `batch-service` hat ein eigenes Schema `access_log` mit eigenen Migrationen. Änderungen kommen als neues Skript dazu. Eine ältere Datenbank ohne Flyway wird beim Start automatisch übernommen.

Achtung: `docker compose config` zeigt den Gemini-Key im Klartext an. Die Ausgabe also nicht weitergeben.

## Logs lesen

`docker compose up` zeigt nur die Logs unserer eigenen Dienste (`document-service`, `batch-service` und die drei Worker). Datenbank, MinIO, RabbitMQ, Elasticsearch, Kibana und die Weboberfläche schreiben sehr viel und sind deshalb ausgeblendet. Ihre Logs sieht man trotzdem mit `docker compose logs <dienst>`, z. B. `docker compose logs elasticsearch`.

Jede Zeile hat die Form `Uhrzeit Level Klasse Nachricht`, z. B.:

```
22:10:40 INFO  StorageService             MinIO-Bucket 'documents' angelegt
```

Bei Fehlern werden nur die obersten Zeilen des Stacktraces ausgegeben. Die wichtigste Information steht meistens in der Zeile mit `ERROR` und in der letzten Zeile mit `Caused by:`.

```bash
docker compose logs -f document-service ocr-worker indexing-worker genai-worker  # den Weg eines Dokuments verfolgen
docker compose logs --since 5m genai-worker                                       # nur die letzten 5 Minuten
```

## Fehlersuche

- `elasticsearch` ist `exited (137)` oder startet immer wieder neu: Docker hat zu wenig Arbeitsspeicher, es braucht mindestens 4 GB. Einstellen lässt er sich in Docker Desktop unter Settings, Resources, oder unter Windows mit WSL 2 in der Datei `.wslconfig` mit dem Eintrag `memory=4GB`.
- Die Oberfläche zeigt "502 Bad Gateway": Das Backend startet noch. Eine Minute warten und neu laden.
- Der Status bleibt auf "Text wird erkannt...": Mit `docker compose logs ocr-worker` nachsehen, ob der Worker läuft und `rabbitmq` gesund ist.
- Es kommt keine Zusammenfassung: `docker compose logs genai-worker` zeigt, ob der Gemini-Key erkannt wurde und was Gemini antwortet. Nach einer Änderung an der `.env` den Dienst mit `docker compose up -d genai-worker` neu starten.
- Die Suche meldet, dass sie nicht verfügbar ist: Dann ist Elasticsearch nicht gesund.
- Ein Port ist schon belegt: Das Programm beenden, das ihn benutzt.
