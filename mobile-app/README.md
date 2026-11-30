# DocManager Mobile

Smartphone-App zu DocManager, gebaut mit React Native und Expo. Sie zeigt die Dokumente des Servers als Liste (mit Pull-to-Refresh). Ein Tipp öffnet die Details mit Metadaten, Status und KI-Zusammenfassung.

## Warum Expo?

Das Team nutzt bereits React im Web-UI. Mit Expo läuft die App über die Expo-Go-App direkt auf dem Smartphone, ohne Store-Installation.

## KI-Tool und Vorgehen

- **Verwendetes KI-Tool:** Antigravity (Google DeepMind), ein KI-Coding-Agent.
- **Vorgehen:**
  1. Das Projekt wurde mit `npx create-expo-app@latest mobile-app --template blank` erzeugt.
  2. Das KI-Tool hat anhand der Aufgabenbeschreibungen die API-Schicht (`src/api/`), die Listenansicht und die Detailansicht (`src/screens/`) erstellt.
  3. Wir haben die App per Expo Go auf dem Smartphone bzw. im Emulator ausprobiert.

## Installation und Start

### Voraussetzungen

- [Node.js](https://nodejs.org) (getestet mit Version 24) und npm
- Der DocManager-Server läuft (siehe [README im Hauptverzeichnis](../README.md#starten)): `docker compose up -d --build`
- Für das Smartphone: die App **Expo Go** (Play Store bzw. App Store). Handy und Rechner müssen im selben WLAN sein.
- Alternativ ein Android-Emulator (Android Studio) oder der Browser.

### Schritt für Schritt

1. Im Ordner `mobile-app` die Abhängigkeiten installieren:
   ```bash
   cd mobile-app
   npm install
   ```
2. Die Server-Adresse einstellen (siehe nächster Abschnitt).
3. Die App starten:
   ```bash
   npx expo start
   ```
4. Im Terminal erscheint ein QR-Code:
   - **Smartphone:** QR-Code mit Expo Go scannen (Android) bzw. mit der Kamera-App (iOS).
   - **Android-Emulator:** `a` drücken.
   - **Browser:** `w` drücken.

Erwartet: Die App zeigt „DocManager" und die Liste der Dokumente. Ist noch keins hochgeladen, steht dort „Noch keine Dokumente vorhanden." Lade dann auf http://localhost ein PDF hoch (z. B. `docs/samples/HelloWorld.pdf`) und ziehe die Liste in der App nach unten, um sie zu aktualisieren.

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

3. `npx expo start` neu starten (am besten mit `npx expo start -c`), weil die Variable beim Start gelesen wird.

Ohne Einstellung gilt `http://localhost:8080`. Das funktioniert nur im Browser oder, wenn das Backend lokal ohne Docker läuft.

## Wenn etwas nicht klappt

- **Fehlermeldung „Der Server ist nicht erreichbar":** Prüfe die Adresse in `.env.local` und ob Handy und Rechner im selben WLAN sind. Öffne zum Test `http://<IP>/api/documents` im Browser des Handys. Dort muss JSON erscheinen.
- **Der Test im Handy-Browser geht auch nicht:** Die Windows-Firewall muss Port 80 für das private Netz erlauben. Manche WLANs (Uni, Hotspots) trennen Geräte voneinander, dann hilft der Hotspot des Handys oder ein Emulator.
- **Änderung an `.env.local` wirkt nicht:** `npx expo start -c` ausführen.
- **Liste ist leer:** Es sind noch keine Dokumente hochgeladen. Die Zusammenfassung erscheint erst, wenn der `genai-worker` mit einem Gemini-API-Key läuft. Bis dahin steht in der Detailansicht ein Hinweis.

## Aufbau

```
mobile-app/
├── App.js                     wechselt zwischen Liste und Details
└── src/
    ├── api/                   Basis-URL, HTTP-Client, Fehlermeldungen, Dokument-Aufrufe
    ├── screens/               Dokumentenliste und Detailansicht
    └── utils/                 Status-Texte, Datum und Größe formatieren
```
