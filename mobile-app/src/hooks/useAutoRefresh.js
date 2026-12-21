import { useEffect, useRef, useState } from 'react'
import { AppState } from 'react-native'

export const AUTO_REFRESH_INTERVAL_MS = 3000
export const AUTO_REFRESH_MAX_DURATION_MS = 5 * 60 * 1000

// Ruft `reload` regelmäßig auf, solange `active` gilt (z. B. ein Dokument wartet auf Texterkennung
// oder Zusammenfassung). Pausiert, solange die App im Hintergrund ist, und gibt nach
// maxDurationMs auf. Ändert sich `resetKey` (welche Dokumente warten), startet das Zeitbudget neu.
// Rückgabe: `gaveUp` ist true, wenn das Zeitbudget aufgebraucht ist.
export function useAutoRefresh({
  active,
  reload,
  resetKey = '',
  intervalMs = AUTO_REFRESH_INTERVAL_MS,
  maxDurationMs = AUTO_REFRESH_MAX_DURATION_MS,
}) {
  const [appActive, setAppActive] = useState(AppState.currentState === 'active')
  const [gaveUp, setGaveUp] = useState(false)
  const startedAt = useRef(null)
  const lastKey = useRef(resetKey)

  useEffect(() => {
    const subscription = AppState.addEventListener('change', (state) => setAppActive(state === 'active'))
    return () => subscription.remove()
  }, [])

  useEffect(() => {
    if (!active) {
      startedAt.current = null
      setGaveUp(false)
      return undefined
    }
    if (startedAt.current === null || lastKey.current !== resetKey) {
      startedAt.current = Date.now()
      lastKey.current = resetKey
      setGaveUp(false)
    }
    if (!appActive) return undefined

    const timer = setInterval(() => {
      if (Date.now() - startedAt.current >= maxDurationMs) {
        clearInterval(timer)
        setGaveUp(true)
        return
      }
      reload()
    }, intervalMs)
    return () => clearInterval(timer)
  }, [active, appActive, reload, resetKey, intervalMs, maxDurationMs])

  return { gaveUp }
}
