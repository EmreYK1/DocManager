// Verständliche Texte zu den Status-Werten des Backends (wie in der Web-Oberfläche).
export const STATUS_INFO = {
  UPLOADED: {
    label: 'Hochgeladen',
    tone: 'info',
    description: 'Das Dokument ist gespeichert. Die Texterkennung hat noch nicht begonnen.',
  },
  OCR_PENDING: {
    label: 'Text wird erkannt…',
    tone: 'warn',
    description: 'Der Text wird gerade aus dem PDF gelesen. Das dauert meist nur wenige Sekunden, die Ansicht aktualisiert sich von selbst.',
  },
  OCR_DONE: {
    label: 'Durchsuchbar',
    tone: 'ok',
    description: 'Der Text wurde erkannt. Du findest das Dokument jetzt über die Suche.',
  },
  SUMMARY_DONE: {
    label: 'Zusammenfassung fertig',
    tone: 'ok',
    description: 'Der Text wurde erkannt und eine Zusammenfassung erstellt.',
  },
  SUMMARY_FAILED: {
    label: 'Zusammenfassung fehlgeschlagen',
    tone: 'warn',
    description: 'Die Zusammenfassung konnte nicht erstellt werden. Das Dokument bleibt durchsuchbar.',
  },
  FAILED: {
    label: 'Texterkennung fehlgeschlagen',
    tone: 'danger',
    description: 'Der Text konnte nicht gelesen werden, z. B. weil das PDF beschädigt ist. Das Dokument ist gespeichert, aber nicht über die Suche auffindbar.',
  },
}

// Status, bei denen sich noch etwas tut: Die App lädt dann regelmäßig nach.
// OCR_DONE gehört dazu, weil danach meist noch die Zusammenfassung kommt.
export const IN_PROGRESS_STATUSES = new Set(['UPLOADED', 'OCR_PENDING', 'OCR_DONE'])

export function statusInfo(status) {
  return STATUS_INFO[status] ?? { label: status ?? 'Unbekannt', tone: 'info', description: '' }
}

export function fileTypeLabel(contentType) {
  return contentType === 'application/pdf' ? 'PDF' : contentType || '–'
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

// Hinweis, solange kein erkannter Text vorliegt.
export function recognizedTextHint(status) {
  if (status === 'OCR_PENDING') return 'Der Text wird gerade erkannt. Er erscheint hier, sobald die Erkennung fertig ist.'
  if (status === 'UPLOADED') return 'Für dieses Dokument wurde noch kein Text erkannt.'
  if (status === 'FAILED') return 'Der Text konnte nicht erkannt werden.'
  return 'In diesem Dokument wurde kein Text gefunden, z. B. weil es nur Bilder enthält.'
}
