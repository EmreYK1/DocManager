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

Erwartet: Die App zeigt den Startbildschirm „DocManager".

