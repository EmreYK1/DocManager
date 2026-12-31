import { describe, expect, it } from 'vitest'
import { collectTags, parseTags, tagsError } from './tags.js'

describe('tags', () => {
  it('trennt an Kommas und lässt leere und doppelte Tags weg', () => {
    expect(parseTags(' Rechnung, Steuer 2026 ,, rechnung ')).toEqual(['Rechnung', 'Steuer 2026'])
    expect(parseTags('')).toEqual([])
  })

  it('meldet zu lange Tags', () => {
    expect(tagsError('Rechnung, Steuer')).toBeNull()
    expect(tagsError(`Rechnung, ${'a'.repeat(51)}`)).toContain('höchstens 50 Zeichen')
  })

  it('sammelt alle Tags alphabetisch', () => {
    expect(collectTags([{ tags: ['Steuer', 'Rechnung'] }, { tags: ['Steuer'] }, {}])).toEqual(['Rechnung', 'Steuer'])
  })
})
