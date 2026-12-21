# Testbericht DocManager – Stand Sprint 5

- **Datum:** 20.12.2026, ca. 23:49 bis 00:05 Uhr (Ortszeit; die Container-Logs zeigen UTC, also eine Stunde weniger)
- **Getesteter Commit:** `77237ee` (`git rev-parse --short HEAD`)
- **Grundlage:** `semester-project.pdf` (Sprints 1–5, Use Cases 1–4) und `README.md`
- **Werkzeuge:** Chrome mit Claude in Chrome (Oberfläche, RabbitMQ, MinIO, Elasticsearch, Mobile-App im Browser), `curl.exe`, `docker compose`, `psql`
- **Hinweis zum Arbeitsstand:** Im Arbeitsverzeichnis gibt es nicht committete Änderungen an `README.md`, `docker-compose.yml` und den vier `application.properties` (u. a. `attach: false` und ein anderer RabbitMQ-Healthcheck). Die Container liefen schon vor dem Test (seit ca. 24 Minuten). Es ist also nicht sicher, ob sie aus genau `77237ee` oder aus dem geänderten Arbeitsstand gebaut wurden.

## Übersicht

| Nr | Sprint | Testpunkt | Ergebnis | Beobachtung |
|----|--------|-----------|----------|-------------|
| 0 | – | Vorbereitung: 10 Container, Gemini-Key erkannt | ✅ | Alle 10 laufen, 5 davon `healthy`. Log: „Gemini ist konfiguriert, Modell: gemini-3.8-flash“ |
| 1 | 1 | REST-API `/documents`, `/folders` im Browser | ✅ | Beide liefern JSON (anfangs `[]`) |
| 2 | 1 | Daten in PostgreSQL | ✅ | Dokumente, Ordner und Kommentar standen nach den UI-Tests in der DB |
| 3 | 1 | Zusätzliche Entities (Ordner, Kommentare) | ✅ | Siehe 20 und 21, beide vollständig nutzbar |
| 4 | 2 | Dashboard über nginx | ✅ | http://localhost lädt, leerer Zustand mit Hinweis |
| 5 | 2 | Detailseite und F5 auf Detail-URL | ✅ | Direktes Neuladen von `/documents/<id>` funktioniert |
| 6 | 2 | Netzwerk und Konsole | ✅ | Alle API-Aufrufe über `/api/...`, alle 200, keine Konsolenfehler (kein Screenshot möglich, siehe Abschnitt) |
| 7 | 3 | RabbitMQ-Oberfläche, Queues | ✅ | 6 Queues inkl. Dead-Letter-Queue, alle `running` |
| 8 | 3 | Logeintrag im ocr-worker nach Upload | ✅ | „Texterkennung für Dokument …“ und „OCR abgeschlossen“ |
| 9 | 3 | Nicht-PDF per curl | ✅ | `400` mit `{"status":400,"message":"Nur PDF-Dateien sind erlaubt"}`, Dienst bleibt `healthy` |
| 10 | 4 | Upload HelloWorld.pdf über UI, Status ohne Neuladen | ✅ | „Text wird erkannt…“ wechselt nach ca. 5 s von selbst auf „Durchsuchbar“ |
| 11 | 4 | PDF liegt in MinIO | ⚠️ | Objekt ist da (630 B, 1 Objekt). Den Screenshot der Objektliste verdeckt ein Lizenzdialog, den ich ohne Rückfrage nicht bestätige |
| 12 | 4 | Suche „Hello“, „Helo“, Unsinnswort | ✅ | 1 Treffer, 1 Treffer, „Keine Treffer für xyzabc“ |
| 13 | 4 | Dokument im Elasticsearch-Index | ✅ | `_search?q=Hello` liefert das Dokument mit `content: "Hello World"` |
| 14 | 5 | Status „Zusammenfassung fertig“, Text und Zusammenfassung auf Detailseite | ⚠️ | Detailseite zeigt beides. Das Dashboard springt aber **nicht von selbst** auf „Zusammenfassung fertig“, erst nach F5 |
| 15 | 5 | Zusammenfassung in der DB | ✅ | `SUMMARY_DONE` und Text in `summary` |
| 16 | 5 | Logging genai-worker ohne API-Key | ✅ | Empfang, API-Aufruf und Versand geloggt. Der echte Key kommt in keinem Containerlog vor (0 Treffer) |
| 17 | 5 | Upload direkt an Port 8080 per curl | ✅ | `201`, Dokument bekommt `SUMMARY_DONE` |
| 18 | 5 | Smartphone-App | ✅ | Nachtest 21.12. auf einem iPhone mit Expo Go. Danach wurde die App auf den Umfang und die Optik des Web-UI erweitert (Upload, Suche, Ordner, Bearbeiten, Löschen, Kommentare). Laut Funktionstest auf dem iPhone funktioniert alles. Im Browser läuft die App nicht, das ist jetzt im README so beschrieben |
| 19 | UC3 | Dokument bearbeiten, bleibt nach F5 | ✅ | Umbenannt und Ordner zugewiesen, nach F5 unverändert |
| 20 | UC4 | Ordner anlegen, umbenennen, löschen | ✅ | Alle drei Schritte über die Oberfläche |
| 21 | UC4 | Kommentar anlegen, bearbeiten, löschen | ✅ | Alle drei Schritte, Löschen mit Bestätigungsdialog |
| 22 | 2/UC3 | Validierung in der Oberfläche | ✅ | Verständliche Meldung bei leerem Ordnernamen, leerem Dateinamen, leerem Kommentar und Nicht-PDF |
| 23 | UC3 | Dokument löschen mit Bestätigung | ✅ | Danach weder in der Liste noch in der Suche, auch der Index ist leer |
| 24 | – | Automatische Tests | ⚠️ | `npm test`: 60/60 bestanden. `mvn -q test` lokal nicht lauffähig (JDK 21 statt 25). Der CI-Lauf für `77237ee` ist grün |
| Zusatz | 5 | API-Fehler von Gemini (unbeabsichtigt ausgelöst) | ✅ | Gemini antwortete mit 503, 3 Versuche, dann sauber `SUMMARY_FAILED` und Hinweis in der Oberfläche |

**Gesamtbild:** Alle in diesem Test geprüften MUST-HAVE-Kriterien der Sprints 1 bis 5 sind erfüllt, seit dem Nachtest am 21.12. auch „smartphone app is available and working“ (iPhone, Expo Go, Punkt 18). Nicht geprüft wurde „No build error (`docker compose build`)“, weil die Container schon liefen. Offen sind außerdem ein kleiner UI-Fehler im Web (Punkt 14, das README beschreibt das Verhalten inzwischen richtig) und die lokale Maven-Umgebung. Die beiden falschen Aussagen in den READMEs sind korrigiert.

---

## Vorbereitung

**Schritte:** `docker compose ps`, `docker compose logs genai-worker` (Ausgabe gefiltert, der Key wird nie ausgegeben).

**Ergebnis:** Alle 10 Container laufen. `db`, `minio`, `rabbitmq`, `elasticsearch` und `document-service` sind `healthy`. Logzeile: `GeminiConfigurationCheck   Gemini ist konfiguriert, Modell: gemini-3.8-flash`. Ausgabe: [logs/00-docker-compose-ps.txt](logs/00-docker-compose-ps.txt)

**Screenshots:** Die Chrome-Erweiterung speichert Screenshots als JPG in einem Temp-Ordner. Ich habe sie mit .NET (`System.Drawing`) in PNG umgewandelt und hier abgelegt.

## Sprint 1 – REST, Datenbank, eigener Use Case

### 1. REST-API antwortet

- **Schritte:** http://localhost:8080/documents und http://localhost:8080/folders im Browser öffnen.
- **Erwartet:** JSON-Antwort.
- **Tatsächlich:** Beide liefern `[]` (frischer Stand), Status 200. Während der Tests lieferten dieselben Endpunkte über `/api` die angelegten Daten.
- **Screenshots:** ![documents](screenshots/01a-api-documents-leer.png) ![folders](screenshots/01b-api-folders-leer.png)

### 2. Daten in PostgreSQL

- **Schritte:** Nach den UI-Tests (vor dem Aufräumen) `psql` auf `documents`, `folders`, `comments`.
- **Erwartet:** Die in der Oberfläche angelegten Daten stehen in der DB.
- **Tatsächlich:**

```
         filename         |    status    | im_ordner |                                summary
--------------------------+--------------+-----------+------------------------------------------------------------------------
 HelloWorld.pdf           | SUMMARY_DONE | f         | Der Text enthält lediglich den englischen Ausdruck „Hello World“.
 HelloWorld-umbenannt.pdf | SUMMARY_DONE | t         | Der Text enthält ausschließlich den englischen Ausdruck „Hello World“.

         name
----------------------
 Testordner umbenannt

 author |          content
--------+----------------------------
 Tester | Bearbeiteter Testkommentar
```

- **Screenshot:** keiner (Kommandozeile). Die Ausgabe steht oben.

### 3. Zusätzliche Entities

- **Tatsächlich:** `Folder` (mit Elternordner) und `Comment` sind eigene Tabellen und über die Oberfläche voll nutzbar, siehe Punkte 20 und 21.

## Sprint 2 – Web-UI

### 4. Dashboard über nginx

- **Schritte:** http://localhost öffnen.
- **Erwartet:** Funktionierendes Frontend.
- **Tatsächlich:** Das Dashboard lädt und zeigt „Noch keine Dokumente.“, die Ordnerleiste und die Suche.
- **Screenshot:** ![Dashboard](screenshots/04-dashboard-leer.png)

### 5. Detailseite und Neuladen

- **Schritte:** Auf `HelloWorld.pdf` klicken, dann F5 auf `/documents/<id>`.
- **Erwartet:** Die Seite lädt nach F5 wieder (kein 404 von nginx).
- **Tatsächlich:** Die Detailseite lädt vor und nach F5 identisch. Im Netzwerk-Log liefert `GET http://localhost/documents/<id>` den Status 200 (SPA-Fallback).
- **Screenshots:** ![Detail](screenshots/05a-detailseite.png) ![Detail nach F5](screenshots/05b-detailseite-nach-F5.png)

### 6. Netzwerk und Konsole

- **Schritte:** Netzwerkaufzeichnung über Claude in Chrome, Detailseite neu laden, zurück zum Dashboard.
- **Erwartet:** Alle API-Aufrufe über `/api/...`, keine Fehler.
- **Tatsächlich:** Aufgezeichnet: `GET /api/documents/<id>`, `/api/documents/<id>/comments`, `/api/folders`, `/api/documents`, alle mit 200. Es gab keinen Aufruf an `:8080` und keine Konsolenfehler oder Exceptions.
- **Screenshot:** keiner. Ich kann die Chrome-DevTools nicht per Screenshot aufnehmen. Die Liste stammt aus der Netzwerkaufzeichnung der Erweiterung.

## Sprint 3 – RabbitMQ

### 7. RabbitMQ-Oberfläche

- **Schritte:** http://localhost:15672, Login `guest`/`guest`, Reiter „Queues and Streams“.
- **Tatsächlich:** 6 Queues, alle `running`: `docmanager.dead-letter`, `document.index`, `document.ocr.result`, `document.processing`, `document.summary`, `document.summary.result`.
- **Screenshot:** ![RabbitMQ](screenshots/07-rabbitmq-queues.png)

### 8. Logeintrag im ocr-worker

- **Tatsächlich:**

```
22:50:58 INFO  OcrListener                Texterkennung für Dokument 7dac3b1b-…: 630 Bytes
22:51:00 INFO  TesseractOcrService        OCR abgeschlossen: 1 Seite(n), 11 Zeichen
```

- **Nachweis:** [logs/08-ocr-worker.log](logs/08-ocr-worker.log) (kein Screenshot, Kommandozeile)

### 9. Nicht-PDF per curl

- **Schritte:** `curl.exe -i -F "file=@README.md" http://localhost:8080/documents/upload`, zusätzlich mit falschem `type=application/pdf`.
- **Erwartet:** Verständliche 400-Antwort, kein Absturz.
- **Tatsächlich:** In beiden Fällen `HTTP/1.1 400` mit `{"status":400,"message":"Nur PDF-Dateien sind erlaubt",…}`. Der Inhalt wird also geprüft, nicht nur der Content-Type. `document-service` blieb `healthy`. Eine leere Suche (`?q=`) liefert ebenfalls 400.
- **Screenshot:** keiner (Kommandozeile)

## Sprint 4 – MinIO, OCR, Elasticsearch

### 10. Upload über die Oberfläche

- **Schritte:** „PDF hochladen“, `docs/samples/HelloWorld.pdf` auswählen, „Hochladen“, nicht neu laden.
- **Erwartet:** Der Status wechselt von selbst auf „Durchsuchbar“.
- **Tatsächlich:** Direkt nach dem Upload kommt eine Erfolgsmeldung und der Status „Text wird erkannt…“ mit dem Hinweis „Die Liste aktualisiert sich automatisch“. Nach ca. 5 Sekunden steht ohne Neuladen „Durchsuchbar“ da.
- **Screenshots:** ![Dialog](screenshots/10a-upload-dialog.png) ![vorher](screenshots/10b-status-text-wird-erkannt.png) ![nachher](screenshots/10c-status-durchsuchbar.png)

### 11. MinIO

- **Schritte:** http://localhost:9090, Login `minioadmin`/`minioadmin`, Bucket `documents`.
- **Erwartet:** Die PDF liegt im Bucket.
- **Tatsächlich:** Nach dem Login erscheint ein Lizenzdialog (GNU AGPL v3), der sich mit Escape nicht schließen lässt. Bestätigen hieße, einen Lizenzhinweis anzuerkennen, und das habe ich ohne Rückfrage nicht getan. Hinter dem Dialog meldet die Seite laut Accessibility-Baum „630.0 B - 1 Object“. Im Container: `ls /data/documents` zeigt `7c1b4313-…-HelloWorld.pdf`, und der Log des Backends sagt „Datei erfolgreich in MinIO gespeichert: bucket=documents“.
- **Screenshot:** ![MinIO](screenshots/11-minio-lizenzdialog.png) (zeigt nur den Dialog, daher ⚠️)

### 12. Suche

- **Tatsächlich:** „Hello“ ergibt 1 Treffer, `HelloWorld.pdf`. „Helo“ ergibt 1 Treffer (unscharfe Suche funktioniert). „xyzabc“ ergibt „Keine Treffer für xyzabc“ mit Hinweis und „Suche zurücksetzen“.
- **Einschränkung:** „Hello“ steht auch im Dateinamen. Ob der Treffer aus dem Text oder dem Namen kommt, sieht man in der Oberfläche nicht. Punkt 13 zeigt, dass der OCR-Text im Index steht.
- **Screenshots:** ![Hello](screenshots/12a-suche-hello.png) ![Helo](screenshots/12b-suche-helo-unscharf.png) ![keine Treffer](screenshots/12c-suche-keine-treffer.png)

### 13. Elasticsearch

- **Schritte:** http://localhost:9200/documents/_search?q=Hello&pretty (Kibana nicht geöffnet, die Angabe lässt beides zu).
- **Tatsächlich:** `hits.total = 1`, `_source: { filename: "HelloWorld.pdf", content: "Hello World" }`.
- **Screenshot:** ![ES](screenshots/13-elasticsearch-index.png)

## Sprint 5 – GenAI

### 14. Status „Zusammenfassung fertig“ und Detailseite

- **Schritte:** Nach Punkt 10 ohne Neuladen weiter warten, dann F5, dann Detailseite öffnen.
- **Erwartet:** Der Status wechselt auf „Zusammenfassung fertig“. Die Detailseite zeigt „Hello World“ und die Zusammenfassung.
- **Tatsächlich:**
  - Laut Log war die Zusammenfassung um 22:51:28 UTC gespeichert, ca. 30 s nach dem Upload. Das Dashboard zeigte **danach immer noch „Durchsuchbar“**. Erst F5 zeigte „Zusammenfassung fertig“. Ursache: Das Dashboard lädt nur nach, solange ein Dokument `OCR_PENDING` ist (`webui/src/hooks/usePendingOcrRefresh.js:9`). Das Gleiche gilt für die Detailseite (`webui/src/pages/DocumentDetailPage.jsx:43`). Nach `OCR_DONE` hört das Nachladen also auf, obwohl die Zusammenfassung noch kommt. Das README verspricht in der Abnahme-Checkliste (`README.md:150`), dass der Status ohne Neuladen „kurz darauf“ auf „Zusammenfassung fertig“ wechselt.
  - Die Detailseite zeigt unter „Erkannter Text“ `Hello World` und unter „Zusammenfassung“ den Text „Der Text enthält ausschließlich den englischen Ausdruck „Hello World“.“
- **Screenshots:** ![ohne Reload](screenshots/14a-dashboard-ohne-reload-noch-durchsuchbar.png) ![nach Reload](screenshots/14b-dashboard-nach-reload-zusammenfassung-fertig.png) ![Zusammenfassung](screenshots/14c-detail-zusammenfassung.png)

### 15. Zusammenfassung in der DB

- **Tatsächlich:** Beide Testdokumente hatten `SUMMARY_DONE` und einen gespeicherten `summary`-Text, siehe die Ausgabe bei Punkt 2.

### 16. Logging genai-worker

- **Tatsächlich:**

```
SummaryListener            Zusammenfassungs-Anfrage empfangen: id=7dac3b1b-…, textLaenge=11
GeminiSummaryService       Starte Gemini-API-Aufruf: modell=gemini-3.8-flash, textLaenge=11
SummaryListener            Zusammenfassung erstellt: id=7dac3b1b-…, laenge=70
SummaryResultPublisher     Sende Zusammenfassungs-Ergebnis: id=7dac3b1b-…, success=true
```

  Ich habe die Logs aller Container nach dem tatsächlichen Wert von `GEMINI_API_KEY` durchsucht (ohne ihn auszugeben): **0 Treffer**. Auch keine Treffer für `AIza…` oder `key=`.
- **Nachweis:** [logs/16-genai-worker.log](logs/16-genai-worker.log)

### 17. Upload direkt an Port 8080

- **Schritte:** `curl.exe -i -F "file=@docs/samples/HelloWorld.pdf;type=application/pdf" http://localhost:8080/documents/upload`
- **Tatsächlich:** `HTTP/1.1 201` mit `status: OCR_PENDING`. OCR um 22:53:15, Zusammenfassung um 22:53:45 erstellt, Status danach `SUMMARY_DONE` (in der Oberfläche als „Zusammenfassung fertig“ sichtbar, Screenshot [23c](screenshots/23c-liste-nach-loeschen.png)).

### 18. Smartphone-App

- **Schritte:** `mobile-app/README.md` gelesen. Lokal (nicht global) `npm ci`, dann `npx expo start --web`.
- **Tatsächlich:**
  1. `expo start --web` bricht ab: „It looks like you're trying to use web support but don't have the required dependencies installed. Install react-dom@19.3.0, react-native-web@^0.21.4“. Diese Pakete fehlen in `mobile-app/package.json`, obwohl das README „Browser: `w` drücken“ als Weg nennt.
  2. Zum Testen habe ich sie nur mit `npm install --no-save` installiert (`package.json` und Lockfile unverändert). Die App startet und zeigt den Titel „DocManager“, danach aber „Der Server ist nicht erreichbar.“ Die Netzwerkaufzeichnung zeigt `GET http://localhost:8080/documents` mit `net::ERR_FAILED, CORS (MissingAllowOriginHeader)`. Das Backend sendet keine CORS-Header (kein CORS-Code in `document-service/src/main`), und auch nginx unter `/api` nicht. Die Aussage in `mobile-app/README.md:63`, die Standardadresse funktioniere „im Browser“, stimmt deshalb nicht.
  3. Die native App über Expo Go braucht kein CORS. Ohne Handy oder Emulator konnte ich das im ersten Durchgang nicht prüfen.
  4. Aufgeräumt: Den Expo-Server habe ich beendet und `mobile-app/node_modules` (von mir angelegt) wieder gelöscht.
- **Screenshot:** ![Mobile Web](screenshots/18-mobile-app-web-cors-fehler.png)

**Nachtest auf dem Smartphone (21.12.2026, ca. 00:30 Uhr):**

- **Gerät:** iPhone mit Expo Go, im selben WLAN wie der Rechner.
- **Schritte:**
  1. `mobile-app/.env.local` mit `EXPO_PUBLIC_API_URL=http://<IP-des-Rechners>/api` angelegt. Die Datei ist per `.gitignore` ausgeschlossen.
  2. `npm install`, dann `REACT_NATIVE_PACKAGER_HOSTNAME` auf die WLAN-IP gesetzt und `npx expo start -c` gestartet. Port 8081 war von einem fremden Container belegt, deshalb lief Expo auf 8082.
  3. QR-Code mit dem iPhone gescannt.
  4. `docs/samples/HelloWorld.pdf` per `curl` an `:8080` hochgeladen. Nach ca. 40 s stand der Status auf `SUMMARY_DONE`.
  5. In der App die Liste nach unten gezogen und das Dokument geöffnet.
- **Erwartet:** Die App lädt die Dokumente vom Server und zeigt Details und Zusammenfassung.
- **Tatsächlich:**
  - Ohne Dokumente zeigt die App „Noch keine Dokumente vorhanden.“ Die Verbindung zum Server steht also.
  - Nach Pull-to-Refresh erscheint `HelloWorld.pdf` mit „Zusammenfassung fertig · 21.12.2026, 00:31“.
  - Die Detailansicht zeigt Status, Upload-Zeit, Größe (630 B), Typ und die Zusammenfassung: „Der Text besteht lediglich aus dem englischen Gruß „Hello World“.“
- **Hürde:** Expo Go auf iOS verlangt, dass auf dem Rechner (`npx expo login`) und in der App dasselbe Expo-Konto angemeldet ist. Sonst kommt „You need to be signed in to Expo Go and Expo CLI to open your project“. Das steht nicht in `mobile-app/README.md`.
- **Optik:** Titel und Texte stoßen ohne seitlichen Abstand an den linken Bildschirmrand. Das ist kein Funktionsfehler und wurde beim Ausbau (siehe unten) behoben.
- **Screenshots:** ![leer](screenshots/18b-iphone-liste-leer.png) ![Liste](screenshots/18c-iphone-liste-helloworld.png) ![Detail](screenshots/18d-iphone-detail-zusammenfassung.png)

**Ausbau der App und zweiter Nachtest (21.12.2026, ca. 01:00 bis 01:45 Uhr):**

- **Anlass:** Die App konnte nur anzeigen. Die Angabe nennt keinen Funktionsumfang, aber „available and working“ sollte auch Bedienen umfassen. Deshalb wurde die App mit Claude Code auf den Umfang und die Optik des Web-UI erweitert.
- **Neu:**
  - PDF-Upload vom Handy (`expo-document-picker`), Suche (voll und unscharf), Ordnernavigation mit Unterordnern.
  - Ordner anlegen, umbenennen und löschen. Dokument umbenennen, einem Ordner zuweisen und löschen, jeweils mit Rückfrage.
  - Erkannter Text in der Detailansicht, Kommentare anlegen, bearbeiten und löschen.
  - Eingabeprüfung mit denselben Meldungen wie im Web.
  - Automatisches Nachladen, solange Texterkennung oder Zusammenfassung laufen. Damit wechselt der Status in der App auch ohne Neuladen auf „Zusammenfassung fertig“, anders als im Web (Punkt 14).
  - Farben, Kopfleiste, Karten, Status-Pillen und Dialoge wie im Web-UI.
- **Technische Prüfung:** `npx expo export --platform ios` bündelt ohne Fehler (Hermes-Bundle, ca. 1,8 MB). Am Backend wurde nichts geändert. Die App nutzt dieselben REST-Endpunkte wie das Web-UI.
- **Funktionstest:** Durchgeführt vom Nutzer auf dem iPhone mit Expo Go. Laut Rückmeldung funktionieren alle oben genannten Funktionen. Als Screenshot liegt nur die neue Übersicht vor, die übrigen Abläufe sind nicht einzeln mit Bildern belegt.
- **Screenshot:** ![Neue Übersicht](screenshots/18e-iphone-app-neu-uebersicht.png)

## Verwalten und Validierung (Use Cases 3 und 4)

### 19. Dokument bearbeiten

- **Schritte:** Detailseite, „Bearbeiten“, Dateiname `HelloWorld-umbenannt.pdf`, Ordner „Testordner umbenannt“, „Speichern“, F5.
- **Tatsächlich:** Nach F5 sind Name und Ordner übernommen. Der Index wurde mitgeändert (Eintrag nach dem Löschen weg, siehe 23).
- **Screenshots:** ![Dialog](screenshots/19a-dokument-bearbeiten-dialog.png) ![nach F5](screenshots/19b-dokument-nach-F5.png)

### 20. Ordner

- **Tatsächlich:** „+ Neuer Ordner“ legt „Testordner“ an. „Ordner bearbeiten“ benennt ihn in „Testordner umbenannt“ um. „Ordner löschen“ fragt in einem eigenen Dialog nach und löscht ihn.
- **Screenshots:** ![angelegt](screenshots/20a-ordner-angelegt.png) ![umbenannt](screenshots/20b-ordner-umbenannt.png) ![löschen](screenshots/20c-ordner-loeschen-bestaetigung.png) ![leer](screenshots/20d-aufgeraeumt-leer.png)

### 21. Kommentare

- **Tatsächlich:** Ein Kommentar von „Tester“ wurde angelegt, inline bearbeitet und nach der Rückfrage „Diesen Kommentar wirklich löschen?“ gelöscht.
- **Screenshots:** ![angelegt](screenshots/21a-kommentar-angelegt.png) ![bearbeitet](screenshots/21b-kommentar-bearbeitet.png) ![Rückfrage](screenshots/21c-kommentar-loeschen-bestaetigung.png) ![gelöscht](screenshots/21d-kommentar-geloescht.png)

### 22. Validierung

| Fall | Meldung | Screenshot |
|------|---------|------------|
| Leerer Ordnername | „Ordnername darf nicht leer sein.“, Button gesperrt | ![](screenshots/22a-validierung-leerer-ordnername.png) |
| Leerer Dateiname | „Dateiname darf nicht leer sein.“, Speichern gesperrt | ![](screenshots/22b-validierung-leerer-dateiname.png) |
| Leerer Kommentar (nur Leerzeichen) | „Kommentar darf nicht leer sein.“ | ![](screenshots/22c-validierung-leerer-kommentar.png) |
| Nicht-PDF (`README.md`) | „Datei muss eine PDF-Datei sein.“, Hochladen gesperrt | ![](screenshots/22d-validierung-nicht-pdf.png) |

### 23. Dokument löschen

- **Tatsächlich:** Ein eigener Dialog fragt: „Dokument „HelloWorld-umbenannt.pdf“ und alle Kommentare wirklich löschen?“. Danach ist das Dokument nicht mehr in der Liste, die Suche nach „umbenannt“ und später nach „Hello“ ergibt keine Treffer, und `GET /documents/_count` in Elasticsearch liefert `0`.
- **Screenshots:** ![Rückfrage](screenshots/23a-dokument-loeschen-bestaetigung.png) ![Suche leer](screenshots/23b-suche-nach-loeschen-leer.png) ![Liste](screenshots/23c-liste-nach-loeschen.png) ![Hello leer](screenshots/23d-suche-hello-nach-loeschen-leer.png)

## Automatische Tests

### 24. `npm test` und `mvn -q test`

- **webui, `npm test`:** 16 Testdateien, **60 Tests bestanden, 0 fehlgeschlagen** (Vitest 3.2.7).
- **`mvn -q test`:** lokal **nicht ausführbar**. Abbruch beim Kompilieren von `document-service`: `Fatal error compiling: Fehler: Releaseversion 25 nicht unterstützt`. Maven läuft hier mit JDK 21.0.9 (Eclipse Adoptium). Installiert sind JDK 17, 21, 22 und 24, aber kein JDK 25.
- **Ersatznachweis:** GitHub-Actions-Lauf `47203388099` für genau `77237ee`: Erfolg. Die Testzahlen pro Modul aus dem CI-Log:

| Modul | Tests | Fehlgeschlagen | Übersprungen |
|-------|------:|------:|------:|
| document-service | 50 | 0 | 0 |
| ocr-worker | 16 | 0 | 1 (`TesseractOcrServiceRealTest`, kein Tesseract auf dem Runner) |
| indexing-worker | 9 | 0 | 0 |
| genai-worker | 29 | 0 | 1 (`GeminiSummaryServiceRealTest`, kein API-Key) |
| **Summe** | **104** | **0** | **2** |

  Das ist nicht die lokale Ausführung, die verlangt war, deshalb ⚠️.

## Zusatzbeobachtung: Gemini-Ausfall

Beim Upload für Punkt 18 (23:00 UTC) antwortete Gemini mit `503 UNAVAILABLE` („This model is currently experiencing high demand“). Der genai-worker hat es dreimal versucht und dann `success=false` gesendet. Das Backend setzte `SUMMARY_FAILED`, und die Oberfläche zeigt „Zusammenfassung fehlgeschlagen“. Das Dokument blieb erhalten und durchsuchbar, der Fehler lag bei Google, nicht im Projekt. Das erfüllt Sprint-5-Punkt 6 („API failures are handled properly“).

## Offene Probleme

1. **Status „Zusammenfassung fertig“ erscheint nicht ohne Neuladen.** Das Nachladen läuft nur bei `OCR_PENDING`:
   - `webui/src/hooks/usePendingOcrRefresh.js:9`: `documents.filter((doc) => doc.status === DocumentStatus.OCR_PENDING)`
   - `webui/src/pages/DocumentDetailPage.jsx:43`: `active: document?.status === DocumentStatus.OCR_PENDING`
   - Widersprach `README.md:150`. **Stand 21.12.:** Das README beschreibt jetzt das tatsächliche Verhalten: Im Web erscheint „Zusammenfassung fertig“ nach dem Neuladen, die App aktualisiert sich von selbst. Der Code des Web-UI ist unverändert. Wer das Web-Verhalten ändern will, lädt auch bei `OCR_DONE` weiter nach, solange keine Zusammenfassung da ist.
2. **Mobile-App im Browser nicht lauffähig.**
   - `mobile-app/package.json` enthält kein `react-dom` und kein `react-native-web`. Expo meldet: „Install react-dom@19.3.0, react-native-web@^0.21.4“.
   - Selbst mit diesen Paketen blockiert der Browser die Aufrufe: `GET http://localhost:8080/documents → net::ERR_FAILED, CORS (MissingAllowOriginHeader)`. Es gibt keine CORS-Konfiguration im `document-service` und keine `Access-Control-*`-Header in `webui/nginx.conf`.
   - **Stand 21.12.:** `mobile-app/README.md` nennt den Browser nicht mehr als Weg und erklärt, warum er nicht geht. Ergänzt sind die Expo-Anmeldung für iOS und `REACT_NATIVE_PACKAGER_HOSTNAME`. Der fehlende Seitenabstand ist behoben. Auf dem Handy läuft die App (Punkt 18).
3. **`mvn test` braucht JDK 25**, das auf diesem Rechner fehlt (`Releaseversion 25 nicht unterstützt`). Das ist kein Projektfehler, aber Voraussetzung, damit Punkt 24 lokal nachprüfbar ist.
4. **Nicht committete Änderungen** an `docker-compose.yml`, `README.md`, vier `application.properties`, der ganzen `mobile-app` und diesem Testbericht. Sie müssen noch committet werden, sonst testet die Abnahme einen anderen Stand.
5. **Die Mobile-App hat keine automatischen Tests und läuft nicht in der CI.** Das Web-UI hat 60 Tests, die App keine. Ihre reinen Funktionen (`src/utils/`, `src/hooks/`) wären gut testbar, z. B. mit `jest-expo`.
6. **Expo-Pakete eine Patch-Version hinter dem Empfohlenen:** `npx expo install --check` meldet `expo` 58.1.0 statt ~58.1.4, `expo-status-bar` 58.0.5 statt ~58.0.6 und `react-native` 0.88.1 statt 0.88.2. Das war schon vor dem Ausbau so. Beheben lässt es sich mit `npx expo install --fix`.

## Nicht getestet

- **Smartphone-App auf Android:** Getestet wurde nur auf dem iPhone (Nachtest zu Punkt 18).
- **Einzelne Screenshots der erweiterten App:** Upload, Suche, Ordner, Bearbeiten, Kommentare und Validierung hat der Nutzer auf dem iPhone geprüft. Bildbelege gibt es dafür keine.
- **MinIO-Objektliste als Screenshot:** Ein Lizenzdialog verdeckt sie. Ich habe ihn ohne Rückfrage nicht bestätigt. Der Inhalt ist anders nachgewiesen (siehe 11).
- **Kibana:** Nicht geöffnet. Der Index wurde direkt über die Elasticsearch-API geprüft (Punkt 13). Die Angabe erlaubt beides.
- **Netzwerk-Tab und Konsole als Screenshot:** Die DevTools kann ich nicht aufnehmen. Geprüft wurde über die Netzwerk- und Konsolenaufzeichnung der Erweiterung (Punkt 6).
- **`mvn -q test` lokal:** wegen JDK, siehe Punkt 24. Als Ersatz dient der CI-Lauf.
- **`docker compose build` aus frischem Clone und `docker compose down -v`:** Nicht ausgeführt. `down -v` war ausdrücklich verboten, und die Container liefen bereits. Damit ist das MUST-HAVE-Kriterium „No build error“ aus Sprint 2 bis 5 in diesem Bericht nicht belegt.

## Hinweis zur Testdurchführung

Mitten im Test hat der erste Browser-Tab keine Maus- und Tastatureingaben der Erweiterung mehr angenommen. Ein Klick-Listener auf der Seite hat keinen einzigen Klick erhalten. In einem neuen Tab lief alles normal weiter. Das war ein Problem der Automatisierung, kein Fehler der App. Alle Ergebnisse oben stammen aus echten Klicks und Eingaben im funktionierenden Tab.

## Aufräumen

Alle Testdaten habe ich über die Oberfläche gelöscht: 3 Dokumente (2 per Upload über UI und curl, 1 für den Mobile-Test), 1 Ordner und 1 Kommentar. Danach habe ich geprüft: `documents`, `folders` und `comments` haben jeweils 0 Zeilen, der Elasticsearch-Count ist 0, und der MinIO-Bucket `documents` ist leer. Am Quellcode wurde nichts geändert. Kein Commit, kein Push, kein `down -v`.

Nachtest Smartphone (21.12.): Das Testdokument habe ich per `DELETE /documents/<id>` gelöscht, denselben Aufruf, den die Oberfläche nutzt. Danach war die Liste `[]`, der Elasticsearch-Count 0 und der MinIO-Bucket leer. `mobile-app/.env.local` bleibt für weitere Tests liegen. Sie ist per `.gitignore` ausgeschlossen. `mobile-app/node_modules` stammt aus `npm install` für den Test.

Hinweis: Die Aussage „Am Quellcode wurde nichts geändert“ gilt für den eigentlichen Testlauf. Nach dem Test wurden auf Wunsch die Mobile-App erweitert (siehe Punkt 18), `mobile-app/README.md` und `README.md` an den tatsächlichen Stand angepasst. Backend, Worker und Web-UI blieben unverändert.
