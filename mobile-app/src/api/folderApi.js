import { request } from './httpClient.js'

const path = (id) => `/folders/${encodeURIComponent(id)}`

export const getFolders = () => request('/folders')

// folder: { name, parentId }
export const createFolder = (folder) => request('/folders', { method: 'POST', body: JSON.stringify(folder) })

export const updateFolder = (id, folder) => request(path(id), { method: 'PUT', body: JSON.stringify(folder) })

export const deleteFolder = (id) => request(path(id), { method: 'DELETE' })
