import { describe, expect, it } from 'vitest'
import { overviewUrl } from './overviewUrl.js'

describe('overviewUrl', () => {
  it('enthält nur gesetzte Werte und kodiert den Suchbegriff', () => {
    expect(overviewUrl()).toBe('/')
    expect(overviewUrl({ folder: 'f1', query: '' })).toBe('/?folder=f1')
    expect(overviewUrl({ folder: 'f1', query: 'a & b' })).toBe('/?folder=f1&q=a+%26+b')
    expect(overviewUrl({ tag: '2026' })).toBe('/?tag=2026')
  })
})
