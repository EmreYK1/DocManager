import { useCallback, useState } from 'react'
import { searchDocuments } from '../api/documentApi.js'
import { useResource } from './useResource.js'

// Suche wie im Web-UI (webui/src/hooks/useDocumentSearch.js):
// `input` ist der Text im Feld, `query` der abgeschickte Suchbegriff.
export function useDocumentSearch() {
  const [input, setInput] = useState('')
  const [query, setQuery] = useState('')

  // Das Ergebnis trägt den Suchbegriff mit, damit Treffer einer älteren Suche nie angezeigt werden.
  const load = useCallback(
    () => (query ? searchDocuments(query).then((hits) => ({ query, hits })) : Promise.resolve(null)),
    [query],
  )
  const { data, error, reload } = useResource(load)

  const active = query !== ''
  const ready = active && data?.query === query

  function submit() {
    const next = input.trim()
    if (next === query && next !== '') reload({ mode: 'silent' })
    setQuery(next)
  }

  function reset() {
    setInput('')
    setQuery('')
  }

  return {
    input,
    setInput,
    query,
    active,
    ready,
    hits: ready ? data.hits : [],
    error: active ? error : null,
    reload,
    submit,
    reset,
  }
}
