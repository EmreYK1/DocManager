export const MAX_TAG_LENGTH = 50

// Zerlegt die Eingabe „Rechnung, Steuer“ in einzelne Tags, ohne leere und doppelte Einträge.
export function parseTags(input) {
  const byKey = new Map()
  for (const tag of input.split(',').map((part) => part.trim())) {
    const key = tag.toLowerCase()
    if (tag && !byKey.has(key)) byKey.set(key, tag)
  }
  return [...byKey.values()]
}

export const formatTags = (tags) => tags.join(', ')

export function tagsError(input) {
  return parseTags(input).some((tag) => tag.length > MAX_TAG_LENGTH)
    ? `Ein Tag darf höchstens ${MAX_TAG_LENGTH} Zeichen haben.`
    : null
}

// Alle vorkommenden Tags, alphabetisch und ohne Doppelte.
export function collectTags(documents) {
  return [...new Set(documents.flatMap((doc) => doc.tags ?? []))].sort((a, b) => a.localeCompare(b, 'de'))
}
