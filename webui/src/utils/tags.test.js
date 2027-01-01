import { describe, expect, it } from 'vitest'
import { filterByTag, parseTags, validateTags } from './tags.js'

describe('tags', () => {
  it('vereinheitlicht die Eingabe', () => {
    expect(parseTags(' Rechnung, 2026,, rechnung ')).toEqual(['2026', 'rechnung'])
    expect(parseTags('  ')).toEqual([])
  })

  it('prüft Länge und Anzahl', () => {
    expect(validateTags('')).toBeNull()
    expect(validateTags('x'.repeat(51))).toMatch(/höchstens 50 Zeichen/)
    expect(validateTags(Array.from({ length: 21 }, (_, i) => `t${i}`).join(','))).toMatch(/Höchstens 20/)
  })

  it('filtert nach Tag, ohne Tag bleibt alles', () => {
    const documents = [
      { id: '1', tags: ['a'] },
      { id: '2', tags: [] },
    ]
    expect(filterByTag(documents, 'a').map((doc) => doc.id)).toEqual(['1'])
    expect(filterByTag(documents, null)).toHaveLength(2)
  })
})
