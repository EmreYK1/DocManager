import { request } from './httpClient.js'

export const getDocuments = () => request('/documents')

