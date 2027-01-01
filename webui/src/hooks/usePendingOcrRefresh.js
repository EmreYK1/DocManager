import { useEffect, useRef } from 'react'
import { DocumentStatus, isInProgress } from '../constants/documentStatus.js'
import { OCR_POLL_INTERVAL_MS, useOcrPolling } from './useOcrPolling.js'

const SEARCH_INDEX_DELAY_MS = OCR_POLL_INTERVAL_MS

// Lädt neu, solange bei einem der Dokumente Texterkennung oder Zusammenfassung läuft, damit der Status ohne F5 wechselt.
export function usePendingOcrRefresh({ documents, search, busy, failed, reload }) {
  const hasPending = documents.some((doc) => doc.status === DocumentStatus.OCR_PENDING)
  const inProgress = documents.filter((doc) => isInProgress(doc.status)).map((doc) => `${doc.id}:${doc.status}`)
  const polling = useOcrPolling({
    active: inProgress.length > 0,
    busy,
    failed,
    reload,
    // Wartet ein anderes Dokument oder ein anderer Schritt als vorher, beginnt das Zeitbudget neu.
    resetKey: [...new Set(inProgress)].sort().join(','),
  })

  // Der Suchindex wird erst kurz nach der Texterkennung befüllt: Treffer danach einmal nachladen.
  const wasPending = useRef(false)
  const { active: searching, reload: reloadSearch } = search
  useEffect(() => {
    const finished = wasPending.current && !hasPending
    wasPending.current = hasPending
    if (!finished || !searching) return undefined
    const timer = setTimeout(reloadSearch, SEARCH_INDEX_DELAY_MS)
    return () => clearTimeout(timer)
  }, [hasPending, searching, reloadSearch])

  return polling
}
