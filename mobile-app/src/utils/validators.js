// Eingabeprüfung mit denselben Meldungen wie im Web-UI (webui/src/validation/validators.js).

export const MAX_UPLOAD_BYTES = 50 * 1024 * 1024

export function requireText(value, fieldName) {
  if (typeof value !== 'string' || value.trim() === '') {
    return `${fieldName} darf nicht leer sein.`
  }
  return null
}

// file: Asset aus expo-document-picker ({ name, mimeType, size })
export function validatePdf(file, fieldName = 'Datei') {
  if (!file) {
    return `${fieldName} muss ausgewählt werden.`
  }
  const isPdf = file.mimeType === 'application/pdf' || /\.pdf$/i.test(file.name ?? '')
  if (!isPdf) {
    return `${fieldName} muss eine PDF-Datei sein.`
  }
  if (file.size === 0) {
    return `${fieldName} darf nicht leer sein.`
  }
  if (file.size != null && file.size > MAX_UPLOAD_BYTES) {
    return `${fieldName} ist zu groß (höchstens ${Math.round(MAX_UPLOAD_BYTES / 1024 / 1024)} MB).`
  }
  return null
}
