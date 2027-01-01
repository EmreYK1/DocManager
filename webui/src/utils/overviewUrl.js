// Adresse der Übersicht. Suche und Tag-Filter bleiben beim Ordnerwechsel erhalten.
export function overviewUrl({ folder, query, tag } = {}) {
  const params = new URLSearchParams()
  if (folder) params.set('folder', folder)
  if (query) params.set('q', query)
  if (tag) params.set('tag', tag)
  const search = params.toString()
  return search ? `/?${search}` : '/'
}
