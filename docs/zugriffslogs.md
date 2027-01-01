# Zugriffslogs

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

`source` ist der Name des Systems, `documentId` die ID des Dokuments in DocManager (in Kleinbuchstaben) und `count` die Anzahl der Zugriffe, mindestens 1. Jedes Dokument darf pro Datei nur einmal vorkommen. Verbindlich ist [access-log.xsd](../batch-service/src/main/resources/xsd/access-log.xsd), Beispiele sind [access-log.xml](samples/access-log.xml) und [access-log-invalid.xml](samples/access-log-invalid.xml).

Schickt ein System dieselben Daten noch einmal, wird nichts doppelt gezählt: Pro System, Tag und Dokument gibt es genau einen Eintrag, und der neueste Wert gilt.

Damit keine halbfertige Datei eingelesen wird, sollten Systeme sie zuerst unter einem anderen Namen schreiben (z. B. `log.xml.tmp`) und erst am Ende in `log.xml` umbenennen.

Zeitplan, Ordner und Dateimuster lassen sich über [Umgebungsvariablen](entwicklung.md#umgebungsvariablen) ändern.

## Den Lauf sofort ausprobieren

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
