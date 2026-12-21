const MESSAGES_BY_STATUS = {
  0: 'Der Server ist nicht erreichbar. Prüfe die Verbindung und die eingestellte Server-Adresse.',
  400: 'Die Eingabe ist ungültig. Bitte prüfe deine Angaben.',
  404: 'Das wurde nicht gefunden. Vielleicht wurde es inzwischen gelöscht.',
  409: 'Das geht gerade nicht, weil es noch verwendet oder gleichzeitig geändert wird.',
  413: 'Die Datei ist zu groß. Erlaubt sind höchstens 50 MB.',
  500: 'Der Server hat einen Fehler gemeldet. Bitte versuche es später noch einmal.',
  503: 'Der Dienst ist gerade nicht verfügbar. Bitte versuche es in einem Moment noch einmal.',
}

const DEFAULT_MESSAGE = 'Da ist etwas schiefgelaufen. Bitte versuche es später noch einmal.'

// Konkrete deutsche Meldungen des Backends, die bei 400 direkt angezeigt werden dürfen (wie im Web-UI).
const SERVER_MESSAGES_400 = new Set([
  'Nur PDF-Dateien sind erlaubt',
  'Die Datei darf nicht leer sein',
  'Der Suchbegriff darf nicht leer sein',
])

export function errorMessage(error) {
  if (error?.status === 400 && error.message && SERVER_MESSAGES_400.has(error.message)) {
    return error.message
  }
  return MESSAGES_BY_STATUS[error?.status] ?? DEFAULT_MESSAGE
}
