# DocManager Mobile

Smartphone-App zu DocManager, gebaut mit React Native und Expo.

## Warum Expo?

Das Team nutzt bereits React im Web-UI. Mit Expo läuft die App über die Expo-Go-App direkt auf dem Smartphone, ohne Store-Installation.

## KI-Tool und Vorgehen

- **Verwendetes KI-Tool:** Antigravity (Google DeepMind), ein KI-Coding-Agent.
- **Vorgehen:**
  1. Das Projekt wurde mit `npx create-expo-app@latest mobile-app --template blank` erzeugt.
  2. Das KI-Tool hat den Startbildschirm in `App.js` erstellt (Titel und Untertitel).
  3. Die App wird per Expo Go auf dem Smartphone oder im Emulator gestartet.

## Starten

Voraussetzung: Node.js. Auf dem Smartphone die App **Expo Go** installieren.

```
cd mobile-app
npm install
npm start
```

- **Smartphone:** QR-Code im Terminal mit Expo Go scannen (Handy und PC im selben WLAN).
- **Android-Emulator:** `a` im Terminal drücken (Android Studio nötig).
- **Browser:** `w` im Terminal drücken.

Erwartet: Die App zeigt den Startbildschirm „DocManager" und die Dokumentenliste.

## Server-Adresse einstellen

Die App ruft `GET /documents` am REST-Server auf (document-service, Port 8080). Die Basis-URL kommt aus `EXPO_PUBLIC_API_URL`, ohne Codeänderung:

```
copy .env.example .env.local
```

Dann in `.env.local` die Adresse eintragen und `npm start` neu starten:

- **Smartphone (Server per `docker compose up`):** IP des Rechners im WLAN, z. B. `http://192.168.1.20/api` (nicht `localhost`).
- **Android-Emulator:** `http://10.0.2.2/api`.
- **document-service lokal ohne Docker gestartet:** `http://<IP>:8080` statt `.../api`.

Ohne Einstellung gilt `http://localhost:8080`. Ist der Server nicht erreichbar, zeigt die App eine Fehlermeldung mit „Erneut versuchen".

Der Code der API-Schicht liegt in `src/api/`.

