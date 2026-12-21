import { API_BASE_URL } from './config.js'

const DEFAULT_TIMEOUT_MS = 10000

// Einheitlicher Fehler für alle API-Aufrufe. status 0 bedeutet: Server nicht erreichbar.
// `message` ist bei Backend-Fehlern die Meldung aus dem Antwort-Body (z. B. „Nur PDF-Dateien sind erlaubt“).
export class ApiError extends Error {
  constructor(status, message, fields = null) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fields = fields
  }
}

async function readError(response) {
  try {
    const body = await response.json()
    return new ApiError(response.status, body?.message ?? response.statusText, body?.fields ?? null)
  } catch {
    return new ApiError(response.status, response.statusText)
  }
}

// `timeoutMs` ist optional, z. B. länger für Uploads.
export async function request(path, { timeoutMs = DEFAULT_TIMEOUT_MS, headers, body, ...options } = {}) {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), timeoutMs)
  // Bei FormData setzt fetch den Content-Type selbst (inkl. Trennmarke zwischen den Teilen).
  const jsonBody = body != null && !(body instanceof FormData)
  let response
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      body,
      headers: {
        Accept: 'application/json',
        ...(jsonBody ? { 'Content-Type': 'application/json' } : {}),
        ...headers,
      },
      signal: controller.signal,
    })
  } catch {
    throw new ApiError(0, 'Netzwerkfehler')
  } finally {
    clearTimeout(timer)
  }

  if (!response.ok) {
    throw await readError(response)
  }

  // Leer ist der Body z. B. bei 204
  const text = await response.text()
  return text ? JSON.parse(text) : null
}
