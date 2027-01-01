# DocManager

[![GitHub](https://img.shields.io/badge/GitHub-EmreYK1%2FDocManager-181717?logo=github)](https://github.com/EmreYK1/DocManager)

DocManager ist eine Webanwendung, mit der man PDF-Dokumente hochladen, in Ordnern ablegen und kommentieren kann. Nach dem Upload liest ein Hintergrunddienst den Text aus dem PDF. Danach findet man das Dokument über Wörter aus dem Inhalt oder dem Dateinamen.

Das Projekt ist im Rahmen unseres Studiums entstanden. Das Backend ist in Java mit Spring Boot geschrieben, die Oberfläche in React. Alles läuft in Docker.

## Was die Anwendung kann

- PDFs hochladen (höchstens 50 MB), auf Wunsch direkt in einen Ordner
- Text aus den PDFs automatisch erkennen lassen (Deutsch und Englisch)
- Dokumente über den Inhalt und den Dateinamen suchen. Kleine Tippfehler sind kein Problem: "Helo" findet "Hello", und "helloworld" findet `HelloWorld.pdf`
- Ordner anlegen, umbenennen, verschieben und löschen (ein Ordner muss dafür leer sein)
- Dokumente umbenennen, verschieben und löschen
- Dokumente mit Tags versehen und die Übersicht per Klick auf einen Tag filtern
- Das Original-PDF auf der Detailseite herunterladen
- Den erkannten Text auf der Detailseite lesen
- Kommentare zu einem Dokument schreiben, ändern und löschen
- Die Zusammenfassung eines Dokuments auf der Detailseite lesen
- Jede Nacht die Zugriffslogs externer Systeme einlesen, siehe [Zugriffslogs einlesen](#zugriffslogs-einlesen)
- Alles auch in der Smartphone-App: hochladen, suchen, Zusammenfassungen lesen, Ordner und Kommentare verwalten, siehe [Smartphone-App](#smartphone-app)

## Starten

Du brauchst Docker Desktop. Wichtig: Docker Desktop braucht mindestens 4 GB Arbeitsspeicher. Mit weniger wird Elasticsearch vom System beendet, und es kommt keine verständliche Fehlermeldung. Wenn `docker compose ps` später `elasticsearch` als `exited (137)` anzeigt, liegt es fast sicher daran. Den Speicher stellt man in Docker Desktop unter Settings, Resources ein. Unter Windows mit WSL 2 geht es auch über die Datei `.wslconfig` mit dem Eintrag `memory=4GB`. Außerdem solltest du etwa 6 GB Platz für die Images haben.

```bash
git clone https://github.com/EmreYK1/DocManager.git
cd DocManager
docker compose up -d --build
```

Für Google Gemini braucht man zusätzlich einen API-Key, siehe [Gemini-API-Key einrichten](#gemini-api-key-einrichten). Alle anderen Funktionen laufen auch ohne Key.

Das `-d` sorgt dafür, dass alles im Hintergrund läuft. Ohne `-d` schreiben alle Container gleichzeitig ins Terminal, und das sind schnell ein paar tausend Zeilen. Beim ersten Mal dauert es einige Minuten, weil die Images gebaut und geladen werden.

Mit `docker compose ps` siehst du, ob alles läuft. Es müssen 11 Container laufen. Das Backend braucht nach dem Start etwa eine Minute, bis es bereit ist. Die Weboberfläche startet erst danach. Wenn du sie zu früh aufrufst, siehst du kurz "502 Bad Gateway".

Wenn alles läuft, öffnest du http://localhost.

Ein paar Befehle, die man oft braucht:

```bash
docker compose ps                        # läuft alles?
docker compose logs -f document-service  # Logs eines Dienstes ansehen
docker compose down                      # alles stoppen, die Daten bleiben
docker compose down -v                   # alles stoppen und alle Daten löschen
docker compose up -d --build webui       # nur die Oberfläche neu bauen
```

### Logs lesen

`docker compose up` zeigt nur die Logs unserer eigenen Dienste (`document-service`, `batch-service` und die drei Worker). Datenbank, MinIO, RabbitMQ, Elasticsearch, Kibana und die Weboberfläche schreiben sehr viel und sind deshalb ausgeblendet. Ihre Logs sieht man trotzdem mit `docker compose logs <dienst>`, z. B. `docker compose logs elasticsearch`.

Jede Zeile hat die Form `Uhrzeit Level Klasse Nachricht`, z. B.:

```
22:10:40 INFO  ElasticsearchSearchIndex   Elasticsearch-Index 'documents' angelegt
```

Bei Fehlern werden nur die obersten Zeilen des Stacktraces ausgegeben. Die wichtigste Information steht meistens in der Zeile mit `ERROR` und in der letzten Zeile mit `Caused by:`.

```bash
docker compose logs -f document-service ocr-worker indexing-worker genai-worker  # den Weg eines Dokuments verfolgen
docker compose logs --since 5m genai-worker                                       # nur die letzten 5 Minuten
```

### Gemini-API-Key einrichten

Der `genai-worker` braucht einen API-Key für Google Gemini.

1. Unter https://aistudio.google.com/apikey mit einem Google-Konto anmelden und einen API-Key erstellen.
2. Im Projektordner die Vorlage kopieren: `cp .env.example .env`
3. In der `.env` den Key hinter `GEMINI_API_KEY=` eintragen. Mit `GEMINI_MODEL` kann man ein anderes Modell wählen (Standard `gemini-3.8-flash`).
4. `docker compose up -d --build genai-worker` ausführen. Mit `docker compose logs genai-worker` sieht man, ob die Konfiguration erkannt wurde.

Die `.env` steht in der `.gitignore`. Den Key nie in `.env.example`, in `docker-compose.yml` oder in den Code schreiben. Ohne Key läuft der Worker weiter und schreibt eine Fehlermeldung ins Log. Gleichnamige Umgebungsvariablen im Terminal haben Vorrang vor der `.env`. Achtung: `docker compose config` zeigt den Key im Klartext an, also die Ausgabe nicht weitergeben.

### Erste Schritte

Auf http://localhost kannst du mit "PDF hochladen" ein PDF auswählen. Ein Beispiel liegt unter `docs/samples/HelloWorld.pdf`. Nach dem Upload steht das Dokument in der Tabelle mit dem Status "Text wird erkannt...". Nach ein paar Sekunden wechselt der Status von selbst auf "Durchsuchbar". Dann kannst du im Suchfeld nach einem Wort aus dem PDF suchen, zum Beispiel nach "Hello". Ein Klick auf den Dateinamen öffnet die Detailseite mit dem erkannten Text und den Kommentaren.

## Smartphone-App

Zu DocManager gibt es eine Smartphone-App (React Native mit Expo). Sie kann dasselbe wie die Web-Oberfläche und sieht auch so aus: PDFs vom Handy hochladen, suchen, Details mit erkanntem Text und KI-Zusammenfassung ansehen, Dokumente bearbeiten und löschen sowie Ordner und Kommentare verwalten. Sie läuft über die App **Expo Go**, eine Installation aus dem Store ist nicht nötig. Erzeugt wurde sie mit KI-Coding-Tools (Antigravity, ausgebaut mit Claude Code), siehe [mobile-app/README.md](mobile-app/README.md#ki-tools-und-vorgehen).

Voraussetzungen: Node.js, der laufende Server (`docker compose up -d --build`, siehe oben) und Expo Go auf dem Handy. Handy und Rechner müssen im selben WLAN sein. Auf dem iPhone braucht man zusätzlich ein kostenloses Expo-Konto, das am Rechner (`npx expo login`) und in Expo Go angemeldet ist.

```bash
cd mobile-app
npm install
copy .env.example .env.local   # unter macOS/Linux: cp
# In .env.local die IP des Rechners eintragen, z. B. EXPO_PUBLIC_API_URL=http://192.168.1.20/api
npx expo start -c
```

Dann den QR-Code im Terminal scannen (iPhone: Kamera-App, Android: Expo Go). Auf dem Handy ist `localhost` nicht der Rechner, deshalb muss in `.env.local` die IP des Rechners stehen (unter Windows mit `ipconfig` herausfinden). Mit dem Android-Emulator nimmt man `http://10.0.2.2/api`. Hat der Rechner mehrere Netzwerkadapter (WSL, VPN), vorher `REACT_NATIVE_PACKAGER_HOSTNAME` auf die WLAN-IP setzen. Alle Details und Hilfe bei Problemen stehen in [mobile-app/README.md](mobile-app/README.md).

## Aus welchen Teilen die Anwendung besteht

Beim Start werden 11 Container gestartet:

- `webui` (Port 80): die Oberfläche. Sie wird von nginx ausgeliefert und leitet alle Aufrufe an `/api` an das Backend weiter.
- `document-service`: das Backend mit der REST-API. Es ist direkt unter `http://localhost:8080` erreichbar (ohne `/api`) und weiterhin über die Oberfläche unter `http://localhost/api`. Das Präfix `/api` entfernt nur nginx.
- `ocr-worker`: liest den Text aus den PDFs (mit Ghostscript und Tesseract).
- `indexing-worker`: trägt den erkannten Text in den Suchindex ein.
- `genai-worker`: erstellt Zusammenfassungen mit Google Gemini. Er bearbeitet Aufträge aus RabbitMQ und schickt das Ergebnis oder eine Fehlermeldung zurück.
- `batch-service`: liest täglich die Zugriffslogs externer Systeme ein und speichert sie in PostgreSQL.
- `db` (Port 5432): PostgreSQL für Dokumente, Ordner, Kommentare und den erkannten Text. Benutzer und Passwort sind beide `docmanager`.
- `minio` (Ports 9000 und 9090): speichert die PDF-Dateien. Die Konsole ist unter http://localhost:9090 erreichbar, Benutzer und Passwort sind `minioadmin`.
- `rabbitmq` (Ports 5672 und 15672): die Nachrichten-Queue zwischen Backend und Workern. Die Verwaltungsseite ist unter http://localhost:15672 erreichbar, Benutzer und Passwort sind `guest`.
- `elasticsearch` (Port 9200): die Suchmaschine.
- `kibana` (Port 5601): eine Oberfläche, mit der man in den Suchindex schauen kann. Die Anwendung braucht sie nicht, wir nutzen sie nur zum Kontrollieren.

Die Daten liegen in Docker-Volumes und bleiben bei `docker compose down` erhalten. Erst `docker compose down -v` löscht sie.

Falls auf deinem Rechner schon ein eigenes PostgreSQL auf Port 5432 läuft, verbindet sich alles, was lokal außerhalb von Docker startet (zum Beispiel das Backend per `java -jar`), mit diesem und nicht mit dem Container. Das haben wir selbst erlebt. Dann hilft es, das lokale PostgreSQL zu stoppen oder die Variable `DB_URL` anzupassen.

## Was nach einem Upload passiert

1. Die Oberfläche schickt das PDF an `POST /api/documents/upload`. Das Backend prüft den Content-Type und ob die Datei mit `%PDF-` beginnt, legt die Datei in MinIO ab und speichert das Dokument mit dem Status `OCR_PENDING`. Sobald das Dokument gespeichert ist, schickt es den OCR-Auftrag an RabbitMQ.
2. Der `ocr-worker` holt das PDF aus MinIO und wandelt es mit Ghostscript in Bilder um. Tesseract liest den Text von jeder Seite. Das Ergebnis, oder bei einem unlesbaren PDF eine Fehlermeldung, schickt er zurück.
3. Das Backend speichert den Text und setzt den Status auf `OCR_DONE` oder `FAILED`. Danach beauftragt es den `indexing-worker`, Dateiname und Text in Elasticsearch zu schreiben. Auch beim Umbenennen und Löschen bekommt der `indexing-worker` einen Auftrag. Nur er schreibt in den Index, und alle Aufträge laufen durch dieselbe Queue.
4. War die Texterkennung erfolgreich, beauftragt das Backend außerdem den `genai-worker`, den Text zusammenzufassen. Kommt eine Zusammenfassung zurück, speichert es sie und setzt den Status auf `SUMMARY_DONE`. Meldet der Worker einen Fehler, wird der Status `SUMMARY_FAILED`. Der erkannte Text bleibt dabei erhalten, und das Dokument ist weiterhin über die Suche auffindbar.
5. Bei einer Suche fragt das Backend Elasticsearch nach den passenden Dokumenten und holt sie dann aus der Datenbank.
6. Solange ein Dokument auf `OCR_PENDING` steht, lädt die Oberfläche die Liste alle 3 Sekunden neu (höchstens 5 Minuten lang). So sieht man den neuen Status, ohne die Seite neu zu laden.

### Reihenfolge von Texterkennung und Zusammenfassung

Ursprünglich sollte der `genai-worker` gleichzeitig mit dem Backend auf das OCR-Ergebnis warten. Dann hätte die Zusammenfassung vor dem OCR-Ergebnis beim Backend ankommen können. Wir haben uns deshalb dafür entschieden, dass das Backend die Zusammenfassung selbst anstößt:

- Der Auftrag an den `genai-worker` wird erst gesendet, nachdem `OCR_DONE` in der Datenbank gespeichert ist. Das Summary-Ergebnis kann also nie vor dem OCR-Ergebnis verarbeitet werden.
- Ein OCR-Ergebnis wirkt nur im Status `OCR_PENDING`, ein Summary-Ergebnis nur im Status `OCR_DONE`. Eine doppelte oder verspätete Nachricht kann deshalb keinen späteren Status zurücksetzen.
- Ändern zwei Vorgänge dasselbe Dokument gleichzeitig, verhindert die Versionsspalte (`@Version`), dass einer den anderen unbemerkt überschreibt.

### Wenn etwas ausfällt

- Schlägt die Verarbeitung einer Nachricht fehl, wird sie viermal versucht (mit 1, 3 und 9 Sekunden Abstand). Danach landet sie in der Queue `docmanager.dead-letter`. Dort kann man sie in der RabbitMQ-Verwaltung ansehen und erneut senden. Ein gescheiterter OCR-Auftrag setzt das Dokument außerdem auf `FAILED`.
- Kommt eine Nachricht doppelt an, schadet das nicht.

In der Oberfläche zeigen wir statt der Statuswerte aus der API einen verständlichen Text an: `OCR_PENDING` heißt dort "Text wird erkannt...", `OCR_DONE` heißt "Durchsuchbar" und `FAILED` heißt "Texterkennung fehlgeschlagen". `SUMMARY_DONE` heißt "Zusammenfassung fertig". `SUMMARY_FAILED` heißt "Zusammenfassung fehlgeschlagen". Den Wert `UPLOADED` gibt es im Datenmodell auch, er wird aber im Moment nicht automatisch gesetzt.

## Zugriffslogs einlesen

Externe Systeme können melden, wie oft unsere Dokumente dort aufgerufen wurden. Sie legen dafür XML-Dateien in den Ordner `data/access-logs/input`. Der `batch-service` liest sie jede Nacht um 01:00 Uhr ein:

- Passt eine Datei zum Format, werden die Zahlen gespeichert, und die Datei wandert nach `data/access-logs/archive`.
- Ist eine Datei fehlerhaft, wird nichts aus ihr gespeichert. Sie wandert nach `data/access-logs/error`, der Grund steht im Log. Die anderen Dateien werden trotzdem eingelesen.
- Ist die Datenbank nicht erreichbar, bleibt die Datei liegen und kommt beim nächsten Lauf wieder dran.

Eine Datei enthält die Zugriffe eines Systems an einem Tag:

```xml
<accessLog source="intranet" date="2026-12-30">
    <access documentId="3f2b8c1e-5d47-4a90-9c36-0b7e21f4a8d5" count="12"/>
</accessLog>
```

`source` ist der Name des Systems, `documentId` die ID des Dokuments in DocManager (in Kleinbuchstaben) und `count` die Anzahl der Zugriffe, mindestens 1. Jedes Dokument darf pro Datei nur einmal vorkommen. Verbindlich ist [access-log.xsd](batch-service/src/main/resources/xsd/access-log.xsd), Beispiele sind [access-log.xml](docs/samples/access-log.xml) und [access-log-invalid.xml](docs/samples/access-log-invalid.xml).

Schickt ein System dieselben Daten noch einmal, wird nichts doppelt gezählt: Pro System, Tag und Dokument gibt es genau einen Eintrag, und der neueste Wert gilt.

Damit keine halbfertige Datei eingelesen wird, sollten Systeme sie zuerst unter einem anderen Namen schreiben (z. B. `log.xml.tmp`) und erst am Ende in `log.xml` umbenennen.

### Den Lauf sofort ausprobieren

Zum Vorführen stellt man den Zeitplan auf alle 30 Sekunden. Dazu in der `.env` eintragen:

```
BATCH_CRON=*/30 * * * * *
```

Danach:

```bash
docker compose up -d batch-service
cp docs/samples/access-log.xml docs/samples/access-log-invalid.xml data/access-logs/input/
docker compose logs -f batch-service
docker compose exec db psql -U docmanager -d docmanager -c "select * from access_log.access_statistics order by access_date, source, document_id;"
```

Die Abfrage zeigt drei Einträge mit den Werten 12, 27 und 3. Anschließend die Zeile wieder aus der `.env` löschen und `docker compose up -d batch-service` noch einmal ausführen.

Unter Linux muss der Ordner `data/access-logs` für den Container beschreibbar sein: `chmod -R a+rwX data/access-logs`. Unter Windows und macOS ist nichts zu tun.

## Abnahme-Checkliste

Mit dieser Liste kann man auf einem frischen Stand prüfen, ob alles funktioniert. Du brauchst dafür einen frischen Clone und Docker Desktop mit mindestens 4 GB Speicher. Die Ports 80, 8080, 5432, 5672, 5601, 9000, 9090, 9200 und 15672 müssen frei sein. Achtung: Schritt 1 löscht alle DocManager-Daten in Docker auf diesem Rechner.

- [ ] `docker compose down -v` ausführen. Bei einem frischen Clone gibt es nichts zu löschen, das ist in Ordnung.
- [ ] `docker compose build` ausführen. Der Build muss ohne Fehler durchlaufen. Beim ersten Mal dauert das ein paar Minuten.
- [ ] `docker compose up -d` ausführen. Es werden 11 Container erstellt.
- [ ] Ein bis zwei Minuten warten und dann `docker compose ps` ausführen. `db`, `minio`, `rabbitmq`, `elasticsearch` und `document-service` müssen `healthy` sein. `ocr-worker`, `indexing-worker`, `genai-worker`, `batch-service`, `webui` und `kibana` müssen laufen (`Up`).
- [ ] http://localhost öffnen. Die Übersicht ist leer und zeigt "Noch keine Dokumente."
- [ ] Auf "PDF hochladen" klicken, `docs/samples/HelloWorld.pdf` auswählen und auf "Hochladen" klicken. Der Dialog schließt sich, und `HelloWorld.pdf` steht mit dem Status "Text wird erkannt..." in der Tabelle.
- [ ] Die Seite nicht neu laden und ein paar Sekunden warten. Der Status wechselt von selbst auf "Durchsuchbar" (in der API `OCR_DONE`). Mit gesetztem `GEMINI_API_KEY` ist etwa 30 Sekunden später auch die Zusammenfassung fertig. Web-Oberfläche und Smartphone-App zeigen dann von selbst "Zusammenfassung fertig" (`SUMMARY_DONE`).
- [ ] Im Suchfeld "Hello" eingeben und Enter drücken. `HelloWorld.pdf` wird gefunden.
- [ ] "Helo" suchen. `HelloWorld.pdf` wird trotz Tippfehler gefunden.
- [ ] "xyzabc" suchen. Es erscheint "Keine Treffer für xyzabc". Mit "Suche zurücksetzen" sind wieder alle Dokumente zu sehen.
- [ ] Auf `HelloWorld.pdf` klicken. Die Detailseite zeigt unter "Erkannter Text" den Text "Hello World" sowie im Bereich für die Zusammenfassung die von Gemini erzeugte Zusammenfassung. "PDF herunterladen" speichert das Original.
- [ ] Das Dokument löschen und danach noch einmal nach "Hello" suchen. Es gibt keinen Treffer mehr.
- [ ] Direkter Upload am REST-Port (ohne `/api`): `curl -F "file=@docs/samples/HelloWorld.pdf;type=application/pdf" http://localhost:8080/documents/upload` liefert den Status 201, und das Dokument bekommt eine Zusammenfassung. Der Zugang über `http://localhost/api/` funktioniert weiterhin.
- [ ] Summary in der Datenbank prüfen: `docker compose exec db psql -U docmanager -d docmanager -c "select filename, status, summary from documents;"` zeigt `SUMMARY_DONE` und den gespeicherten Zusammenfassungstext. Mit `docker compose logs genai-worker` sind Empfang, API-Aufruf und Versand ohne `GEMINI_API_KEY` sichtbar.
- [ ] Zugriffslogs einlesen, wie unter [Den Lauf sofort ausprobieren](#den-lauf-sofort-ausprobieren) beschrieben. Die Datenbankabfrage zeigt drei Einträge. `access-log.xml` liegt danach in `data/access-logs/archive`, `access-log-invalid.xml` in `data/access-logs/error`, und das Log nennt den Grund.
- [ ] Den Integrationstest ausführen, wie unter [Integrationstest ausführen](#integrationstest-ausführen) beschrieben. Er endet mit `BUILD SUCCESS`.

Wer lieber die Kommandozeile benutzt, kann das Gleiche mit `curl` prüfen. In der Windows-PowerShell ist `curl` ein Alias für `Invoke-WebRequest` und kennt `-F` nicht. Dort `curl.exe` statt `curl` schreiben. Die `<id>` muss durch die echte ID aus der Upload-Antwort ersetzt werden.

```bash
# Hochladen, die Antwort enthält die id des Dokuments
curl -F "file=@docs/samples/HelloWorld.pdf;type=application/pdf" http://localhost/api/documents/upload

# Dasselbe direkt am REST-Port, ohne /api (Status 201)
curl -i -F "file=@docs/samples/HelloWorld.pdf;type=application/pdf" http://localhost:8080/documents/upload

# Status ansehen, bis dort "OCR_DONE" steht (die id einsetzen)
curl http://localhost/api/documents/<id>

# Suchen, "Helo" geht auch
curl "http://localhost/api/documents/search?q=Hello"

# Eine leere Suche liefert den Status 400
curl -o /dev/null -w "%{http_code}\n" "http://localhost/api/documents/search?q="

# Löschen, danach ist die Suche nach Hello leer
curl -X DELETE http://localhost/api/documents/<id>
curl "http://localhost/api/documents/search?q=Hello"
```

Wenn etwas nicht klappt:

- `elasticsearch` ist `exited (137)` oder startet immer wieder neu: Docker hat zu wenig Arbeitsspeicher, siehe oben.
- Die Oberfläche zeigt "502 Bad Gateway": Das Backend startet noch. Eine Minute warten und neu laden.
- Der Status bleibt auf "Text wird erkannt...": Mit `docker compose logs ocr-worker` nachsehen, ob der Worker läuft und `rabbitmq` gesund ist.
- Die Suche meldet, dass sie nicht verfügbar ist: Dann ist Elasticsearch nicht gesund.
- Ein Port ist schon belegt: Das Programm beenden, das ihn benutzt.

## REST-API

Alle Pfade sind über die Oberfläche unter `/api` erreichbar, zum Beispiel `http://localhost/api/documents`. Das Präfix `/api` entfernt nginx, das Backend selbst kennt nur `/documents`. Anlegen liefert überall `201`, Löschen `204` ohne Inhalt. Fehler haben die Form `{"status": 404, "message": "..."}`. Eine unbekannte ID ergibt `404` (auch ein Kommentar, der zu einem anderen Dokument gehört), eine ungültige Eingabe `400`, ein Ordner, der noch benutzt wird, oder eine gleichzeitige Änderung `409`, und wenn die Suche nicht erreichbar ist, kommt `503`.

### Dokumente

| Methode | Pfad | Beschreibung |
|---------|------|--------------|
| POST | `/documents/upload` | PDF hochladen, startet die Texterkennung |
| GET | `/documents/search?q=...` | Volltextsuche |
| GET | `/documents` | alle Dokumente |
| GET | `/documents?tag=...` | nur Dokumente mit diesem Tag (Groß- und Kleinschreibung egal) |
| GET | `/documents/{id}` | ein Dokument, mit erkanntem Text |
| GET | `/documents/{id}/file` | das Original-PDF als Download |
| PATCH | `/documents/{id}` | Dokument teilweise ändern |
| DELETE | `/documents/{id}` | Dokument löschen (mit Kommentaren, Datei und Index-Eintrag) |

Beim Upload schickt man ein Formular (`multipart/form-data`) mit dem Feld `file` und optional mit `folderId`. Die Antwort ist `201` mit dem neuen Dokument. Ist die Datei kein PDF oder leer, kommt `400`.

```bash
curl -F "file=@docs/samples/HelloWorld.pdf;type=application/pdf" -F "folderId=<uuid>" http://localhost/api/documents/upload
```

Bei der Suche ist der Parameter `q` Pflicht. Fehlt er oder ist er leer, kommt `400`. Es werden höchstens 100 Treffer geliefert, die besten zuerst. Ein neues Dokument kann erst gefunden werden, wenn sein Status `OCR_DONE` ist.

`GET /documents` und die Suche liefern kürzere Einträge als `GET /documents/{id}`: Dort fehlen `ocrText` und `summary`. Das haben wir so gemacht, weil die Oberfläche die Liste während der Texterkennung alle paar Sekunden neu lädt und der Text vieler Dokumente zusammen ziemlich groß werden kann.

```json
{
  "id": "uuid",
  "filename": "HelloWorld.pdf",
  "contentType": "application/pdf",
  "sizeBytes": 593,
  "uploadedAt": "2026-11-19T20:25:00Z",
  "status": "OCR_DONE",
  "folderId": null,
  "tags": [],
  "objectKey": "...-HelloWorld.pdf",
  "ocrText": "Hello World"
}
```

Beim Ändern mit `PATCH` sind alle Felder optional. Ein leerer `filename` ergibt `400`. Mit `clearFolder: true` nimmt man ein Dokument aus seinem Ordner heraus. Den Status kann man nicht setzen, er ergibt sich aus der Texterkennung. `tags` ersetzt alle Tags, eine leere Liste entfernt sie. Erlaubt sind höchstens 20 Tags mit je 50 Zeichen. Sie werden klein geschrieben gespeichert, damit "Rechnung" und "rechnung" derselbe Tag sind.

```json
{
  "filename": "neu.pdf",
  "folderId": "uuid-des-ordners",
  "clearFolder": false,
  "tags": ["rechnung", "2026"]
}
```

### Ordner

| Methode | Pfad | Beschreibung |
|---------|------|--------------|
| POST | `/folders` | Ordner anlegen |
| GET | `/folders` | alle Ordner |
| GET | `/folders/{id}` | ein Ordner |
| GET | `/folders/{id}/children` | die Unterordner |
| PUT | `/folders/{id}` | umbenennen oder verschieben |
| DELETE | `/folders/{id}` | löschen (nur wenn er leer ist, sonst `409`) |

Anlegen und Ändern benutzen denselben Body. Ein Ordner kann nicht in sich selbst oder in einen seiner Unterordner verschoben werden (`400`). Ohne `parentId` entsteht ein Ordner auf der obersten Ebene. Der `name` ist Pflicht und darf höchstens 255 Zeichen lang sein.

```json
{
  "name": "Projektdokumente",
  "parentId": "uuid-des-elternordners"
}
```

### Kommentare

| Methode | Pfad | Beschreibung |
|---------|------|--------------|
| POST | `/documents/{documentId}/comments` | Kommentar anlegen |
| GET | `/documents/{documentId}/comments` | alle Kommentare eines Dokuments |
| GET | `/documents/{documentId}/comments/{id}` | ein Kommentar |
| PUT | `/documents/{documentId}/comments/{id}` | Inhalt ändern |
| DELETE | `/documents/{documentId}/comments/{id}` | Kommentar löschen |

`author` (höchstens 100 Zeichen) und `content` (höchstens 2000 Zeichen) sind Pflicht. Beim Ändern wird nur `content` verwendet.

```json
{
  "author": "Max",
  "content": "Sieht gut aus"
}
```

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

Die Namen von Exchange, Queues und Routing-Keys stehen an einer Stelle: `MessagingTopology` im Modul `messaging-contract`.

Das Datenbankschema verwaltet Flyway (`document-service/src/main/resources/db/migration`). Der `batch-service` hat ein eigenes Schema `access_log` mit eigenen Migrationen. Änderungen kommen als neues Skript dazu. Eine ältere Datenbank ohne Flyway wird beim Start automatisch übernommen.

## Entwickeln und Testen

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

Tests und Prüfungen:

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

### Integrationstest ausführen

`DocumentStoryTest` prüft eine ganze User-Story gegen das echte, laufende System: Er lädt `docs/samples/HelloWorld.pdf` hoch, wartet auf die Texterkennung, findet das Dokument mit "Hello" und mit dem Tippfehler "Helo", wartet auf das Ende der Zusammenfassung und löscht das Dokument wieder. Andere Dokumente fasst er nicht an.

Du brauchst Docker Desktop, JDK 25 und Maven.

1. Das System starten. Mit `--wait` kommt der Befehl erst zurück, wenn alles bereit ist:

   ```bash
   docker compose up -d --build --wait
   ```

2. Den Test starten:

   ```bash
   mvn -Pe2e -pl integration-test test
   ```

Nach höchstens ein paar Minuten steht am Ende `Tests run: 1, Failures: 0, Errors: 0` und `BUILD SUCCESS`.

Ein Gemini-API-Key ist nicht nötig. Ob Gemini antwortet, hängt vom Key und vom Tageslimit ab, deshalb ist auch `SUMMARY_FAILED` in Ordnung. Der Test prüft nur, dass der Ablauf zu Ende geht und das Dokument auffindbar bleibt.

Wenn etwas nicht klappt:

- "DocManager ist unter ... nicht erreichbar": Das System läuft noch nicht, siehe Schritt 1. Läuft es auf einem anderen Rechner oder Port, hilft `-Dbase-url=http://<adresse>:<port>`.
- `Texterkennung (ocr-worker)` oder `Suchindex (indexing-worker)` läuft in ein Timeout: Der genannte Dienst arbeitet nicht. Mit `docker compose ps` und `docker compose logs <dienst>` nachsehen.
- Port 8080 ist belegt: Das andere Programm beenden, sonst startet der `document-service` nicht.
- `elasticsearch` ist `exited (137)`: Docker hat zu wenig Arbeitsspeicher, siehe [Starten](#starten).

Der Unterschied zu `DocumentFlowIntegrationTest`: Dieser läuft bei jedem `mvn test` mit, startet nur das Backend und spielt die Worker selbst nach. `DocumentStoryTest` prüft die Container, wie sie wirklich ausgeliefert werden.

### Testabdeckung

Die Abdeckung misst JaCoCo. Nach `mvn verify` liegt der Report pro Modul unter `<modul>/target/site/jacoco/index.html`. Gemessen wird die Abdeckung der Instruktionen (Stand 31.12.2026):

| Modul | Abdeckung |
|---|---|
| `document-service` | 91,5 % |
| `batch-service` | 97,2 % |
| `genai-worker` | 98,1 % |
| `indexing-worker` | 91,5 % |
| `ocr-worker` | 94,0 % |
| `messaging-contract` | 87,1 % |

Das Ziel des Code-Reviews sind über 70 %. Welche Stelle im Code zu welchem Kriterium passt, steht in [docs/code-review.md](docs/code-review.md).

## Technik

- Oberfläche: React 18, Vite, React Router, TypeScript für die API-Schicht
- Backend: Java 25, Spring Boot 3.5, Spring Data JPA, Spring Data Elasticsearch, Spring AMQP, Spring Retry, Lombok, MapStruct
- Datenbank: PostgreSQL 17, Schema mit Flyway
- Dateien: MinIO, angesprochen über Spring Cloud AWS (S3-Schnittstelle)
- Nachrichten: RabbitMQ
- Batch: Spring Scheduling, XML mit JAXB (Spring OXM), geprüft gegen ein XSD
- Texterkennung: Ghostscript und Tesseract
- Suche: Elasticsearch 8, dazu Kibana zum Nachschauen
- Webserver: nginx
- Tests: JUnit 5, Mockito, Testcontainers, Vitest, Testing Library
- Codestil: Spotless, ESLint, Prettier
- Betrieb: Docker und Docker Compose, CI mit GitHub Actions

## Projektstruktur

```
DocManager/
├── messaging-contract/   Nachrichten und Queues, die sich alle Dienste teilen
├── document-service/     Backend (Spring Boot, REST-API, Upload, Suche)
├── ocr-worker/           liest den Text aus den PDFs
├── indexing-worker/      schreibt den Text in Elasticsearch
├── genai-worker/         erstellt Zusammenfassungen mit Google Gemini
├── batch-service/        liest täglich Zugriffslogs (XML) in PostgreSQL ein
├── integration-test/     testet eine ganze User-Story gegen das laufende System
├── data/access-logs/     Eingangsordner, Archiv und Fehlerordner für den batch-service
├── webui/                Oberfläche (React) mit nginx
├── mobile-app/           Smartphone-App (React Native mit Expo)
├── docs/samples/         Beispiel-PDF und Beispiel-XML für Tests und Abnahme
├── docs/code-review.md   Kriterien des Code-Reviews und wo man sie im Code findet
├── docs/testbericht-sprint5/  Testbericht zu Sprint 1–5 mit Screenshots und Logauszügen
├── docker-compose.yml    startet alle 11 Container
├── .github/workflows/    CI (Stil, Typen und Tests)
└── pom.xml               Maven-Projekt für die sechs Java-Module
```

Im Backend ist der Code nach Aufgaben getrennt: `controller` (REST), `service` (Logik), `repository`, `entity`, `dto`, `mapper` (von MapStruct erzeugt), `messaging` (RabbitMQ) und `exception`. Wiederkehrende Aufgaben übernehmen Frameworks: Wiederholungen `@Retryable`, den Suchindex Spring Data, den Dateispeicher Spring Cloud AWS. Was alle Dienste für RabbitMQ und Logging brauchen, steht einmal in `messaging-contract` und wird von Spring Boot automatisch geladen. In der Oberfläche liegen die Seiten in `pages`, die wiederverwendbaren Teile in `components`, die Aufrufe an das Backend in `api` und die Prüfungen für Eingaben in `validation`.

## Was noch fehlt

- Es gibt keine Benutzerverwaltung. Der Autor eines Kommentars ist einfach ein Text, den man eintippt.
- Die Suche im Text arbeitet mit ganzen Wörtern. "ello" findet also nicht "Hello". Im Dateinamen funktioniert das schon.
- Es werden nur PDFs angenommen.
- Das Ganze ist kein Produktivsystem. Die Zugangsdaten stehen im Klartext in `docker-compose.yml`, und es gibt weder HTTPS noch eine Anmeldung.

## Team

- Emre Can Yüksel (Projektleiter)
- Shez Abbas Soltani
- Abdullah Hakimi
