import { API_BASE_URL } from './config.js'

const TIMEOUT_MS = 10000

// Einheitlicher Fehler für alle API-Aufrufe. status 0 bedeutet: Server nicht erreichbar.
export class ApiError extends Error {
  constructor(status, message) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

export async function request(path, options = {}) {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), TIMEOUT_MS)
  let response
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers: { Accept: 'application/json', ...options.headers },
      signal: controller.signal,
    })
  } catch {
    throw new ApiError(0, 'Netzwerkfehler')
  } finally {
    clearTimeout(timer)
  }

  if (!response.ok) {
    throw new ApiError(response.status, response.statusText)
  }

  // Leer ist der Body z. B. bei 204
  const text = await response.text()
  return text ? JSON.parse(text) : null
}

