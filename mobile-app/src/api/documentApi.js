import { API_BASE_URL } from './config.js'
import { request } from './httpClient.js'

const UPLOAD_TIMEOUT_MS = 60000

const path = (id) => `/documents/${encodeURIComponent(id)}`

export const getDocuments = () => request('/documents')

export const getDocument = (id) => request(path(id))

// Adresse des Original-PDFs. Das Backend schickt es als Download.
export const documentFileUrl = (id) => `${API_BASE_URL}${path(id)}/file`

// changes: { filename?, folderId?, clearFolder?, tags? } wie im Web-UI
export const updateDocument = (id, changes) =>
  request(path(id), { method: 'PATCH', body: JSON.stringify(changes) })

export const deleteDocument = (id) => request(path(id), { method: 'DELETE' })

export const searchDocuments = (query) => request(`/documents/search?q=${encodeURIComponent(query)}`)

// file: Ergebnis des Dokument-Pickers ({ uri, name }). React Native liest die Datei über `uri`.
export function uploadDocument(file, folderId) {
  const body = new FormData()
  body.append('file', { uri: file.uri, name: file.name, type: 'application/pdf' })
  if (folderId) body.append('folderId', folderId)
  return request('/documents/upload', { method: 'POST', body, timeoutMs: UPLOAD_TIMEOUT_MS })
}
