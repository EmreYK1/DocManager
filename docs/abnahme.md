# Abnahme-Checkliste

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
- [ ] Zugriffslogs einlesen, wie unter [Den Lauf sofort ausprobieren](zugriffslogs.md#den-lauf-sofort-ausprobieren) beschrieben. Die Datenbankabfrage zeigt drei Einträge. `access-log.xml` liegt danach in `data/access-logs/archive`, `access-log-invalid.xml` in `data/access-logs/error`, und das Log nennt den Grund.
- [ ] Den Integrationstest ausführen, wie unter [Integrationstest ausführen](../README.md#integrationstest-ausführen) beschrieben. Er endet mit `BUILD SUCCESS`.

## Dasselbe auf der Kommandozeile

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

Wenn etwas nicht klappt, hilft die [Fehlersuche](entwicklung.md#fehlersuche).
