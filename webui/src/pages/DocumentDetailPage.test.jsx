import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { act, cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import App from '../App.jsx'
import { getDocument } from '../api/documentApi.ts'
import { getComments } from '../api/commentApi.ts'
import { ApiError } from '../api/httpClient.ts'

vi.mock('../api/documentApi.ts', async (importOriginal) => ({ ...(await importOriginal()), getDocument: vi.fn() }))
vi.mock('../api/commentApi.ts', () => ({ getComments: vi.fn() }))
vi.mock('../api/folderApi.ts', () => ({ getFolders: vi.fn().mockResolvedValue([]) }))

const textDone = {
  id: '1',
  filename: 'HelloWorld.pdf',
  contentType: 'application/pdf',
  status: 'OCR_DONE',
  folderId: null,
  sizeBytes: 593,
  uploadedAt: '2026-11-19T20:00:00Z',
  ocrText: 'Hello World',
  summary: null,
}

const renderAt = (entry) =>
  render(
    <MemoryRouter initialEntries={[entry]}>
      <App />
    </MemoryRouter>,
  )

const advance = (ms) =>
  act(async () => {
    await vi.advanceTimersByTimeAsync(ms)
  })

describe('DocumentDetailPage', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    getComments.mockResolvedValue([])
  })

  afterEach(() => {
    cleanup()
    vi.useRealTimers()
    vi.clearAllMocks()
  })

  it('zeigt die Zusammenfassung ohne Neuladen und fragt danach nicht weiter', async () => {
    getDocument.mockResolvedValue(textDone)
    renderAt('/documents/1')
    await advance(0)

    getDocument.mockResolvedValue({ ...textDone, status: 'SUMMARY_DONE', summary: 'Kurzfassung' })
    await advance(3000)
    expect(screen.getByText('Kurzfassung')).toBeTruthy()

    await advance(15000)
    expect(getDocument).toHaveBeenCalledTimes(2)
  })

  it('bietet das Original-PDF an und führt zur vorigen Ansicht zurück', async () => {
    getDocument.mockResolvedValue({ ...textDone, status: 'SUMMARY_FAILED' })
    renderAt({ pathname: '/documents/1', state: { overview: '/?folder=f1&q=Hello' } })
    await advance(0)

    expect(screen.getByRole('link', { name: 'PDF herunterladen' }).getAttribute('href')).toBe('/api/documents/1/file')
    expect(screen.getByRole('link', { name: /Zurück/ }).getAttribute('href')).toBe('/?folder=f1&q=Hello')
  })

  it('zeigt bei einem gelöschten Dokument nur eine Fehlermeldung und keine Kommentare', async () => {
    getDocument.mockRejectedValue(new ApiError(404, 'weg'))
    getComments.mockRejectedValue(new ApiError(404, 'weg'))
    renderAt('/documents/1')
    await advance(0)

    expect(screen.getAllByRole('alert')).toHaveLength(1)
    expect(screen.queryByText('Kommentare')).toBeNull()
  })

  it('zeigt bei einer unbekannten Adresse einen Hinweis', () => {
    renderAt('/gibtsnicht')

    expect(screen.getByRole('heading', { name: 'Seite nicht gefunden' })).toBeTruthy()
  })
})
