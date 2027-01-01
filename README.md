# DocManager

[![CI](https://github.com/EmreYK1/DocManager/actions/workflows/ci.yml/badge.svg)](https://github.com/EmreYK1/DocManager/actions/workflows/ci.yml)

DocManager ist ein Dokumentenmanagement-System für PDFs. Es erkennt den Text hochgeladener Dokumente, macht ihn durchsuchbar und fasst ihn mit Google Gemini zusammen. Bedient wird es im Browser oder per Smartphone-App.

Semesterprojekt im Fach SWEN3.

![Übersicht der Dokumente in der Web-Oberfläche](docs/images/uebersicht.png)

## Funktionen

- **Hochladen:** PDFs bis 50 MB, auf Wunsch direkt in einen Ordner
- **Texterkennung:** automatisch nach dem Upload, auf Deutsch und Englisch
- **Suche:** in Inhalt und Dateinamen, auch mit Tippfehlern („Helo“ findet „Hello“)
- **Zusammenfassung:** automatisch mit Google Gemini
- **Verwalten:** Dokumente umbenennen, verschieben, herunterladen und löschen
- **Ordnen:** verschachtelte Ordner, Tags und Kommentare
- **Zugriffslogs:** tägliches Einlesen von XML-Dateien externer Systeme
- **Smartphone-App:** derselbe Umfang wie im Browser, mit Expo für iPhone und Android (getestet auf dem iPhone)

## Schnellstart

Voraussetzung ist [Docker Desktop](https://www.docker.com/products/docker-desktop/) mit mindestens 4 GB Arbeitsspeicher und etwa 6 GB freiem Speicherplatz.

```bash
git clone https://github.com/EmreYK1/DocManager.git
cd DocManager
cp .env.example .env      # für Zusammenfassungen GEMINI_API_KEY eintragen
docker compose up -d --build --wait
```

Der erste Start dauert einige Minuten. Danach ist die Oberfläche unter **http://localhost** erreichbar. Zum Ausprobieren liegt ein Beispiel unter `docs/samples/HelloWorld.pdf`.

Den API-Key für Gemini erstellt man in [Google AI Studio](https://aistudio.google.com/apikey). Ohne Key funktioniert alles außer den Zusammenfassungen. Die `.env` wird nicht eingecheckt.

```bash
docker compose ps                        # Zustand der Container
docker compose logs -f document-service  # Logs eines Dienstes
docker compose down                      # stoppen, die Daten bleiben erhalten
docker compose down -v                   # stoppen und alle Daten löschen
```

Startet etwas nicht, hilft der Abschnitt [Fehlersuche](docs/entwicklung.md#fehlersuche).

## Architektur

```mermaid
flowchart LR
    Nutzer([Browser / App]) --> webui[webui<br/>nginx + React]
    webui -->|/api| ds[document-service<br/>REST-API]
    ds --> db[(PostgreSQL)]
    ds --> minio[(MinIO)]
    ds -->|Suche| es[(Elasticsearch)]
    ds <--> mq{{RabbitMQ}}
    mq <--> ocr[ocr-worker]
    mq <--> genai[genai-worker]
    mq --> idx[indexing-worker]
    ocr --> minio
    genai --> gemini[Google Gemini]
    idx --> es
    logs[/XML-Zugriffslogs/] --> batch[batch-service]
    batch --> db
```

Das Backend nimmt Dokumente entgegen und verteilt die Arbeit über RabbitMQ an drei Worker. Ablauf, Datenmodell und die Gründe für die wichtigsten Entscheidungen stehen in [docs/architektur.md](docs/architektur.md).

| Dienst | Adresse | Zugang (nur Entwicklung) |
|---|---|---|
| Web-Oberfläche | http://localhost | – |
| REST-API | http://localhost:8080 oder http://localhost/api | – |
| RabbitMQ | http://localhost:15672 | `guest` / `guest` |
| MinIO | http://localhost:9090 | `minioadmin` / `minioadmin` |
| Kibana | http://localhost:5601 | – |
| PostgreSQL | `localhost:5432` | `docmanager` / `docmanager` |

**Technik:** Java 25, Spring Boot 3.5, React 18, React Native (Expo), PostgreSQL 17, RabbitMQ, MinIO, Elasticsearch 8, Tesseract, Ghostscript, Docker Compose, GitHub Actions

## Smartphone-App

Die App läuft über Expo Go, eine Installation aus dem Store ist nicht nötig. Handy und Rechner müssen im selben WLAN sein.

```bash
cd mobile-app
npm install
cp .env.example .env.local   # darin die IP-Adresse des Rechners eintragen
npx expo start -c
```

Die vollständige Anleitung steht in [mobile-app/README.md](mobile-app/README.md).

## Tests

```bash
mvn test                     # Backend, braucht JDK 25, Maven und Docker
cd webui && npm ci && npm test   # Web-Oberfläche, braucht Node 22
```

### Integrationstest ausführen

`DocumentStoryTest` prüft eine ganze User-Story gegen das laufende System: Er lädt `HelloWorld.pdf` hoch, wartet auf die Texterkennung, sucht nach „Hello“ und „Helo“, wartet auf das Ende der Zusammenfassung und löscht das Dokument wieder. Andere Dokumente bleiben unberührt.

Voraussetzungen sind Docker Desktop, JDK 25 und Maven.

1. System starten:

   ```bash
   docker compose up -d --build --wait
   ```

2. Test ausführen:

   ```bash
   mvn -Pe2e -pl integration-test test
   ```

Nach wenigen Minuten steht am Ende `Tests run: 1, Failures: 0, Errors: 0` und `BUILD SUCCESS`. Ein Gemini-Key ist nicht nötig: Der Test akzeptiert auch eine fehlgeschlagene Zusammenfassung, solange der Ablauf zu Ende geht.

Läuft das System auf einem anderen Rechner oder Port, hilft `-Dbase-url=http://<adresse>:<port>`. Meldet der Test ein Timeout, nennt er den betroffenen Dienst. Dessen Logs zeigt `docker compose logs <dienst>`.

## Dokumentation

| Dokument | Inhalt |
|---|---|
| [Architektur](docs/architektur.md) | Dienste, Ablauf, Datenmodell, Fehlerbehandlung, Entscheidungen |
| [REST-API](docs/api.md) | Endpunkte, Beispiele, Statuscodes |
| [Entwicklung](docs/entwicklung.md) | lokales Setup, Tests, Abdeckung, Umgebungsvariablen, Fehlersuche |
| [Zugriffslogs](docs/zugriffslogs.md) | XML-Format, Zeitplan, Lauf vorführen |
| [Abnahme](docs/abnahme.md) | Checkliste für einen frischen Stand |
| [Code-Review](docs/code-review.md) | Kriterien der Angabe und die Stellen im Code |
| [Testbericht Sprint 5](docs/testbericht-sprint5/TESTBERICHT.md) | manueller Test vom Dezember 2026 |

## Projektstruktur

```
DocManager/
├── document-service/     Backend mit REST-API
├── ocr-worker/           Texterkennung
├── indexing-worker/      Suchindex
├── genai-worker/         Zusammenfassungen
├── batch-service/        Einlesen der Zugriffslogs
├── messaging-contract/   gemeinsame Nachrichten und Queues
├── integration-test/     Integrationstest gegen das laufende System
├── webui/                Web-Oberfläche
├── mobile-app/           Smartphone-App
├── data/access-logs/     Ein- und Ausgangsordner der Zugriffslogs
└── docs/                 Dokumentation und Beispieldateien
```

## Bekannte Grenzen

- DocManager ist kein Produktivsystem: Es gibt keine Anmeldung und kein HTTPS, und die Zugangsdaten stehen in `docker-compose.yml`.
- Es werden nur PDFs angenommen.
- Die Suche im Text findet ganze Wörter, „ello“ findet „Hello“ also nicht. Im Dateinamen funktionieren auch Wortteile.

## Team

- Emre Can Yüksel (Projektleiter)
- Shez Abbas Soltani
- Abdullah Hakimi
