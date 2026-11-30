import { afterEach, describe, expect, it } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import SummaryBox from './SummaryBox.jsx'

describe('SummaryBox', () => {
  afterEach(cleanup)

  it('zeigt die Zusammenfassung, wenn sie vorhanden ist', () => {
    render(<SummaryBox status="SUMMARY_DONE" summary="Ein kurzer Überblick." />)

    expect(screen.getByText('Ein kurzer Überblick.')).toBeTruthy()
  })

  it('zeigt ohne Zusammenfassung einen Hinweis', () => {
    render(<SummaryBox status="OCR_DONE" summary={null} />)

    expect(screen.getByText(/Noch keine Zusammenfassung vorhanden/)).toBeTruthy()
  })

  it('zeigt bei SUMMARY_FAILED einen passenden Hinweis', () => {
    render(<SummaryBox status="SUMMARY_FAILED" summary={null} />)

    expect(screen.getByText(/Zusammenfassung konnte nicht erstellt werden/)).toBeTruthy()
    expect(screen.queryByText(/Noch keine Zusammenfassung/)).toBeNull()
    expect(screen.queryByText('SUMMARY_FAILED')).toBeNull()
  })
})

