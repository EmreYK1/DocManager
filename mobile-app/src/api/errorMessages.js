const MESSAGES_BY_STATUS = {
  0: 'Der Server ist nicht erreichbar. Prüfe die Verbindung und die eingestellte Server-Adresse.',
  400: 'Die Eingabe ist ungültig.',
  404: 'Das wurde nicht gefunden. Vielleicht wurde es inzwischen gelöscht.',
  500: 'Der Server hat einen Fehler gemeldet. Bitte versuche es später noch einmal.',
  503: 'Der Server ist gerade nicht verfügbar. Bitte versuche es in einem Moment noch einmal.',
}

const DEFAULT_MESSAGE = 'Da ist etwas schiefgelaufen. Bitte versuche es später noch einmal.'

export function errorMessage(error) {
  return MESSAGES_BY_STATUS[error?.status] ?? DEFAULT_MESSAGE
}

