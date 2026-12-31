import { useEffect, useRef } from 'react'
import { isProcessing } from '../constants/documentStatus.js'
import { OCR_POLL_INTERVAL_MS, useOcrPolling } from './useOcrPolling.js'

const SEARCH_INDEX_DELAY_MS = OCR_POLL_INTERVAL_MS

// Lädt neu, solange bei einem der Dokumente Texterkennung oder Zusammenfassung läuft, damit der Status ohne F5 wechselt.
export function usePendingOcrRefresh({ documents, search, busy, failed, reload }) {
  const pendingKeys = documents.filter((doc) => isProcessing(doc.status)).map((doc) => `${doc.id}:${doc.status}`)
  const hasPending = pendingKeys.length > 0
  const polling = useOcrPolling({
    active: hasPending,
    busy,
    failed,
    reload,
    // Wartet ein anderes Dokument oder ein neuer Schritt, beginnt das Zeitbudget neu.
    resetKey: [...new Set(pendingKeys)].sort().join(','),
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
