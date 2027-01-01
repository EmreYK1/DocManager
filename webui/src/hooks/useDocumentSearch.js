import { useCallback, useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { searchDocuments } from '../api/documentApi.ts'
import { useApiResource } from './useApiResource.js'

// `input` ist der Text im Feld, `query` der abgeschickte Suchbegriff. Er steht als `q` in der Adresse,
// damit die Suche beim Zurückgehen und Neuladen erhalten bleibt.
export function useDocumentSearch() {
  const [searchParams, setSearchParams] = useSearchParams()
  const query = (searchParams.get('q') ?? '').trim()
  const [input, setInput] = useState(query)
  useEffect(() => setInput(query), [query])

  // Das Ergebnis trägt den Suchbegriff mit, damit Treffer einer älteren Suche nie angezeigt werden.
  const load = useCallback(
    () => (query ? searchDocuments(query).then((hits) => ({ query, hits })) : Promise.resolve(null)),
    [query],
  )
  const { data, loading, error, reload } = useApiResource(load)

  const active = query !== ''
  const ready = active && data?.query === query

  function setQuery(next) {
    if (next === query) return
    setSearchParams((params) => {
      if (next) params.set('q', next)
      else params.delete('q')
      return params
    })
  }

  function submit() {
    const next = input.trim()
    if (next === query && next !== '') reload()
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
    loading: active && loading,
    error: active ? error : null,
    reload,
    submit,
    reset,
  }
}
