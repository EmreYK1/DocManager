// Basis-URL des REST-Servers. Wird über EXPO_PUBLIC_API_URL gesetzt (siehe .env.example).
// Auf dem Handy ist localhost nicht der Rechner, hier muss die IP des Rechners stehen.
const DEFAULT_API_URL = 'http://localhost:8080'

export const API_BASE_URL = (process.env.EXPO_PUBLIC_API_URL || DEFAULT_API_URL).replace(/\/+$/, '')

