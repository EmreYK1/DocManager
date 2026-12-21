import { useCallback, useEffect, useRef, useState } from 'react'

// Lädt Daten über `loader` und merkt sich Ergebnis, Fehler und Ladezustand.
// reload({ mode }):
//   'load'    zeigt den großen Ladeindikator (erster Aufruf)
//   'refresh' zeigt den Pull-to-Refresh-Indikator
//   'silent'  lädt im Hintergrund (automatisches Nachladen), nie zwei gleichzeitig
// Antworten älterer Aufrufe werden verworfen, damit nie veraltete Daten erscheinen.
export function useResource(loader) {
  const [state, setState] = useState({ data: null, error: null, loading: true, refreshing: false })
  const requestId = useRef(0)
  const inFlight = useRef(false)

  const reload = useCallback(
    async ({ mode = 'load' } = {}) => {
      if (mode === 'silent' && inFlight.current) return
      const id = ++requestId.current
      inFlight.current = true
      if (mode === 'load') setState((s) => ({ ...s, loading: true }))
      if (mode === 'refresh') setState((s) => ({ ...s, refreshing: true }))
      try {
        const data = await loader()
        if (id === requestId.current) setState({ data, error: null, loading: false, refreshing: false })
      } catch (error) {
        if (id === requestId.current) setState((s) => ({ ...s, error, loading: false, refreshing: false }))
      } finally {
        if (id === requestId.current) inFlight.current = false
      }
    },
    [loader],
  )

  useEffect(() => {
    reload()
  }, [reload])

  return { ...state, reload }
}
