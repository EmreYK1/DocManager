import { useCallback, useState } from 'react'
import { errorMessage } from '../api/errorMessages.js'

// Führt eine Aktion (z. B. Speichern) aus und merkt sich Ladezustand und verständliche Fehlermeldung.
// run() liefert true bei Erfolg, sonst false.
export function useAction() {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)

  const run = useCallback(async (action) => {
    setBusy(true)
    setError(null)
    try {
      await action()
      return true
    } catch (err) {
      setError(errorMessage(err))
      return false
    } finally {
      setBusy(false)
    }
  }, [])

  return { busy, error, run, clearError: () => setError(null) }
}
