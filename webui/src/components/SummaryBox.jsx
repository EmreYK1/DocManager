import { DocumentStatus } from '../constants/documentStatus.js'

// Zeigt die automatisch erzeugte Zusammenfassung eines Dokuments.
export default function SummaryBox({ status, summary }) {
  if (summary && summary.trim()) {
    return <p className="summary-text">{summary}</p>
  }
  const message =
    status === DocumentStatus.SUMMARY_FAILED
      ? 'Die Zusammenfassung konnte nicht erstellt werden. Das Dokument bleibt trotzdem durchsuchbar.'
      : 'Noch keine Zusammenfassung vorhanden. Sie erscheint hier, sobald sie erstellt wurde.'
  return <p className="muted">{message}</p>
}

