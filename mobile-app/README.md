# DocManager Mobile

Smartphone-App zu DocManager, gebaut mit React Native und Expo. Sie kann dasselbe wie die Web-Oberfläche und sieht auch so aus:

- **Dokumente:** Liste mit Status, Ordner, Größe und Datum. Pull-to-Refresh, und solange Texterkennung oder Zusammenfassung laufen, aktualisiert sich die Liste von selbst.
- **Hochladen:** PDF vom Handy auswählen (Dateien-App, iCloud, Downloads) und optional einem Ordner zuweisen.
- **Suche:** Volltext- und unscharfe Suche über Elasticsearch, z. B. findet „Helo“ auch „Hello“.
- **Details:** Metadaten, erkannter Text (OCR) und KI-Zusammenfassung.
- **Verwalten:** Dokument umbenennen, einem Ordner zuweisen und löschen (mit Rückfrage).
- **Tags:** vergeben, entfernen und antippen, um die Liste zu filtern.
- **Herunterladen:** Die App öffnet das Original-PDF im Browser des Handys, der es speichert (Android: „Downloads“, iPhone: App „Dateien“).
- **Ordner:** anlegen (auch als Unterordner), umbenennen, verschieben und löschen. Ordner filtern die Liste.
- **Kommentare:** zu einem Dokument anlegen, bearbeiten und löschen.
- **Eingabeprüfung:** dieselben Meldungen wie im Web, z. B. „Ordnername darf nicht leer sein.“ oder „Datei muss eine PDF-Datei sein.“

## Warum Expo?

Das Team nutzt bereits React im Web-UI. Mit Expo läuft die App über die Expo-Go-App direkt auf dem Smartphone, ohne Store-Installation.

## KI-Tools und Vorgehen

1. **Erste Version mit Antigravity (Google DeepMind):** Das Projekt wurde mit `npx create-expo-app@latest mobile-app --template blank` erzeugt. Das KI-Tool hat daraus eine Nur-lesen-App gebaut: API-Schicht, Liste und Detailansicht mit Zusammenfassung.
2. **Ausbau mit Claude Code (Anthropic):** Die App wurde auf den Funktionsumfang und die Optik der Web-Oberfläche erweitert. Dazu kamen Hochladen, Suche, Ordner, Bearbeiten, Löschen, Kommentare, Eingabeprüfung, automatisches Aktualisieren und dieselben Farben und Bausteine wie im Web-UI. Texte, Prüfregeln und Ordner-Logik wurden aus `webui/src` übernommen, damit sich beide Oberflächen gleich verhalten.
3. **Test:** Wir haben die App per Expo Go auf einem iPhone ausprobiert.

## Installation und Start

### Voraussetzungen

- [Node.js](https://nodejs.org) (getestet mit Version 24) und npm
- Der DocManager-Server läuft (siehe [README im Hauptverzeichnis](../README.md#schnellstart)): `docker compose up -d --build`
- Auf dem Smartphone die App **Expo Go** (Play Store bzw. App Store). Handy und Rechner müssen im selben WLAN sein.
- **iPhone:** ein kostenloses Expo-Konto ([expo.dev/signup](https://expo.dev/signup)). Expo Go öffnet ein Projekt auf iOS nur, wenn am Rechner und in der App dasselbe Konto angemeldet ist.
- Alternativ ein Android-Emulator (Android Studio).

### Schritt für Schritt

1. Im Ordner `mobile-app` die Abhängigkeiten installieren:
   ```bash
   cd mobile-app
   npm install
   ```
2. Die Server-Adresse einstellen (siehe nächster Abschnitt).
3. Nur für das iPhone: am Rechner anmelden und in Expo Go mit demselben Konto einloggen.
   ```bash
   npx expo login
   ```
4. Die App starten. Hat der Rechner mehrere Netzwerkadapter (z. B. WSL, VPN, Tailscale), vorher die WLAN-IP festlegen, sonst zeigt der QR-Code womöglich auf eine falsche Adresse:
   ```powershell
   # Windows PowerShell
   $env:REACT_NATIVE_PACKAGER_HOSTNAME = "192.168.1.20"
   npx expo start -c
   ```
   ```bash
   # macOS/Linux
   REACT_NATIVE_PACKAGER_HOSTNAME=192.168.1.20 npx expo start -c
   ```
   Ist Port 8081 belegt, fragt Expo nach einem anderen Port. Mit `Y` bestätigen.
5. Im Terminal erscheint ein QR-Code:
   - **iPhone:** mit der Kamera-App scannen.
   - **Android:** in Expo Go „Scan QR code“ wählen.
   - **Android-Emulator:** `a` drücken.

Erwartet: Oben steht die dunkelblaue Leiste „DocManager“, darunter die Ordner und „Alle Dokumente“. Ist noch nichts hochgeladen, steht dort „Noch keine Dokumente.“ Mit „PDF hochladen“ lädst du direkt vom Handy ein PDF hoch, z. B. `docs/samples/HelloWorld.pdf`. Der Status wechselt dann von selbst von „Text wird erkannt…“ über „Durchsuchbar“ zu „Zusammenfassung fertig“.

## Server-Adresse einstellen

Die Basis-URL kommt aus der Variable `EXPO_PUBLIC_API_URL`, ohne Codeänderung. Auf dem Handy ist `localhost` nicht der Rechner, deshalb muss dort die IP des Rechners stehen.

1. Vorlage kopieren (Windows: `copy`, macOS/Linux: `cp`):
   ```bash
   copy .env.example .env.local
   ```
2. In `.env.local` die Adresse eintragen. Die IP des Rechners findest du unter Windows mit `ipconfig` (IPv4-Adresse des WLAN-Adapters), unter macOS/Linux mit `ifconfig` bzw. `ip a`.

   | Situation | Wert |
   |-----------|------|
   | Smartphone, Server per Docker | `http://<IP-des-Rechners>/api`, z. B. `http://192.168.1.20/api` |
   | Android-Emulator, Server per Docker | `http://10.0.2.2/api` |
   | Backend lokal ohne Docker (`java -jar`) | `http://<IP-des-Rechners>:8080` |

3. `npx expo start -c` neu starten, weil die Variable beim Start gelesen wird.

Ohne Einstellung gilt `http://localhost:8080`. Das funktioniert nur, wenn das Backend lokal ohne Docker auf demselben Gerät läuft. Im Browser (`expo start --web`) läuft die App nicht: Dafür fehlen die Web-Pakete, und das Backend erlaubt keine Aufrufe von fremden Adressen (CORS).

## Wenn etwas nicht klappt

- **„You need to be signed in to Expo Go and Expo CLI“ (iPhone):** `npx expo login` am Rechner ausführen und in Expo Go mit demselben Konto anmelden.
- **QR-Code lädt ewig:** `REACT_NATIVE_PACKAGER_HOSTNAME` auf die WLAN-IP setzen (siehe oben). Fragt Windows beim Start, ob Node.js ins Netzwerk darf, für private Netzwerke zulassen.
- **Fehlermeldung „Der Server ist nicht erreichbar“:** Prüfe die Adresse in `.env.local` und ob Handy und Rechner im selben WLAN sind. Öffne zum Test `http://<IP>/api/documents` im Browser des Handys. Dort muss JSON erscheinen.
- **Auch der Test im Handy-Browser geht nicht:** Die Windows-Firewall muss Port 80 für das private Netz erlauben. Manche WLANs (Uni, Hotspots) trennen Geräte voneinander. Dann hilft der Hotspot des Handys oder ein Emulator.
- **Änderung an `.env.local` wirkt nicht:** `npx expo start -c` ausführen.
- **Chrome warnt beim Herunterladen:** Der Server läuft im lokalen Netz ohne HTTPS. Auf „Behalten“ tippen.
- **Keine Zusammenfassung:** Sie erscheint erst, wenn der `genai-worker` mit einem Gemini-API-Key läuft. Bis dahin steht in der Detailansicht ein Hinweis.

## Aufbau

```
mobile-app/
├── App.js                     Kopfleiste, wechselt zwischen Übersicht und Details
└── src/
    ├── api/                   Basis-URL, HTTP-Client, Fehlermeldungen, Aufrufe für Dokumente, Ordner, Kommentare
    ├── components/            Bausteine wie im Web-UI: Buttons, Eingabefelder, Banner, Dialoge,
    │                          Ordnernavigation, Suchleiste, Dokumentzeile, Kommentare, Upload
    ├── hooks/                 Laden (useResource), automatisches Aktualisieren, Suche, Formularfelder, Aktionen
    ├── screens/               Übersicht und Detailansicht
    ├── utils/                 Status-Texte, Ordnerbaum, Eingabeprüfung, Bestätigungsdialoge
    └── theme.js               Farben und gemeinsame Styles (aus webui/src/styles/base.css)
```

## Lizenzhinweis

Das Grundgerüst stammt aus der Expo-Vorlage `blank`. Deren MIT-Lizenz liegt in [LICENSE-expo-template](LICENSE-expo-template).
