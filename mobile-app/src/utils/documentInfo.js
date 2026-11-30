// Verständliche Texte zu den Status-Werten des Backends (wie in der Web-Oberfläche).
const STATUS_LABELS = {
  UPLOADED: 'Hochgeladen',
  OCR_PENDING: 'Text wird erkannt…',
  OCR_DONE: 'Durchsuchbar',
  SUMMARY_DONE: 'Zusammenfassung fertig',
  SUMMARY_FAILED: 'Zusammenfassung fehlgeschlagen',
  FAILED: 'Texterkennung fehlgeschlagen',
}

export function statusLabel(status) {
  return STATUS_LABELS[status] ?? status ?? 'Unbekannt'
}

export function formatDate(iso) {
  if (!iso) return '–'
  return new Date(iso).toLocaleString('de-DE', { dateStyle: 'medium', timeStyle: 'short' })
}

export function formatSize(bytes) {
  if (bytes == null) return '–'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

// Hinweis, solange keine Zusammenfassung vorliegt.
export function summaryHint(status) {
  if (status === 'SUMMARY_FAILED') {
    return 'Die Zusammenfassung konnte nicht erstellt werden. Das Dokument bleibt trotzdem durchsuchbar.'
  }
  return 'Noch keine Zusammenfassung vorhanden. Sie erscheint hier, sobald sie erstellt wurde.'
}

