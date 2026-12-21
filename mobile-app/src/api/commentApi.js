import { request } from './httpClient.js'

const base = (documentId) => `/documents/${encodeURIComponent(documentId)}/comments`

export const getComments = (documentId) => request(base(documentId))

// comment: { author, content }
export const createComment = (documentId, comment) =>
  request(base(documentId), { method: 'POST', body: JSON.stringify(comment) })

export const updateComment = (documentId, id, content) =>
  request(`${base(documentId)}/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify({ content }) })

export const deleteComment = (documentId, id) =>
  request(`${base(documentId)}/${encodeURIComponent(id)}`, { method: 'DELETE' })
