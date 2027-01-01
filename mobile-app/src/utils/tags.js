// Wie im Web-UI (webui/src/utils/tags.js): Tags werden als Text mit Kommas eingegeben, z. B. „rechnung, 2026“.
export const MAX_TAGS = 20
export const MAX_TAG_LENGTH = 50

// Kleinschreibung und Sortierung wie im Backend
export function parseTags(text) {
  const tags = text
    .split(',')
    .map((tag) => tag.trim().toLowerCase())
    .filter(Boolean)
  return [...new Set(tags)].sort()
}

export const formatTags = (tags) => (tags ?? []).join(', ')

export function validateTags(text) {
  const tags = parseTags(text)
  if (tags.length > MAX_TAGS) return `Höchstens ${MAX_TAGS} Tags sind erlaubt.`
  if (tags.some((tag) => tag.length > MAX_TAG_LENGTH)) {
    return `Ein Tag darf höchstens ${MAX_TAG_LENGTH} Zeichen lang sein.`
  }
  return null
}

export function filterByTag(documents, tag) {
  return tag ? documents.filter((doc) => (doc.tags ?? []).includes(tag)) : documents
}
