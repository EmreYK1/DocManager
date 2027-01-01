# REST-API

Alle Pfade sind über die Oberfläche unter `/api` erreichbar, zum Beispiel `http://localhost/api/documents`. Das Präfix `/api` entfernt nginx, das Backend selbst kennt nur `/documents`. Anlegen liefert überall `201`, Löschen `204` ohne Inhalt. Fehler haben die Form `{"status": 404, "message": "..."}`. Eine unbekannte ID ergibt `404` (auch ein Kommentar, der zu einem anderen Dokument gehört), eine ungültige Eingabe `400`, ein Ordner, der noch benutzt wird, oder eine gleichzeitige Änderung `409`, und wenn die Suche nicht erreichbar ist, kommt `503`.

## Dokumente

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

## Ordner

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

## Kommentare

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
