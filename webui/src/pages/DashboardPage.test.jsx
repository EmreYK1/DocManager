import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import DashboardPage from './DashboardPage.jsx'
import { deleteDocument, getDocuments, searchDocuments, uploadDocument } from '../api/documentApi.ts'
import { getFolders } from '../api/folderApi.ts'

vi.mock('../api/documentApi.ts', () => ({
  getDocuments: vi.fn(),
  searchDocuments: vi.fn(),
  uploadDocument: vi.fn(),
  deleteDocument: vi.fn(),
}))
vi.mock('../api/folderApi.ts', () => ({
  getFolders: vi.fn(),
  createFolder: vi.fn(),
  updateFolder: vi.fn(),
  deleteFolder: vi.fn(),
}))

const hello = {
  id: '1',
  filename: 'HelloWorld.pdf',
  status: 'OCR_DONE',
  folderId: null,
  sizeBytes: 593,
  uploadedAt: '2026-11-19T20:00:00Z',
}
const invoice = { ...hello, id: '2', filename: 'Rechnung.pdf' }
const inFolder = { ...hello, id: '3', filename: 'Hello-Vertrag.pdf', folderId: 'f1' }

function renderPage(url = '/') {
  return render(
    <MemoryRouter initialEntries={[url]}>
      <DashboardPage />
    </MemoryRouter>,
  )
}

function search(text) {
  fireEvent.change(screen.getByLabelText('Dokumente durchsuchen'), { target: { value: text } })
  fireEvent.click(screen.getByRole('button', { name: 'Suchen' }))
}

describe('DashboardPage Volltextsuche', () => {
  beforeEach(() => {
    getDocuments.mockResolvedValue([hello, invoice, inFolder])
    getFolders.mockResolvedValue([{ id: 'f1', name: 'Verträge', parentId: null }])
    searchDocuments.mockResolvedValue([hello])
  })

  afterEach(() => {
    cleanup()
    vi.clearAllMocks()
  })

  it('sucht erst beim Absenden, nicht bei jedem Tastendruck', async () => {
    renderPage()
    await screen.findByText('Rechnung.pdf')

    fireEvent.change(screen.getByLabelText('Dokumente durchsuchen'), { target: { value: 'Hel' } })
    fireEvent.change(screen.getByLabelText('Dokumente durchsuchen'), { target: { value: 'Hello' } })
    expect(searchDocuments).not.toHaveBeenCalled()

    fireEvent.submit(screen.getByRole('search'))
    await waitFor(() => expect(searchDocuments).toHaveBeenCalledTimes(1))
    expect(searchDocuments).toHaveBeenCalledWith('Hello')
  })

  it('zeigt „Keine Treffer für xyzabc“ ohne Ergebnis', async () => {
    searchDocuments.mockResolvedValue([])
    renderPage()
    await screen.findByText('Rechnung.pdf')

    search('xyzabc')

    expect(await screen.findByText('Keine Treffer für xyzabc')).toBeTruthy()
  })

  it('„Suche zurücksetzen“ zeigt wieder alle Dokumente', async () => {
    renderPage()
    await screen.findByText('Rechnung.pdf')
    search('Hello')
    await screen.findByText('HelloWorld.pdf')

    fireEvent.click(screen.getByRole('button', { name: 'Suche zurücksetzen' }))

    expect(await screen.findByText('Rechnung.pdf')).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Suche zurücksetzen' })).toBeNull()
    expect(screen.getByLabelText('Dokumente durchsuchen').value).toBe('')
  })

  it('wendet den Ordnerfilter auf die Treffer an', async () => {
    searchDocuments.mockResolvedValue([hello, inFolder])
    renderPage('/?folder=f1')
    await screen.findByText('Hello-Vertrag.pdf')

    search('Hello')

    await waitFor(() => expect(searchDocuments).toHaveBeenCalled())
    await screen.findByText('Hello-Vertrag.pdf')
    expect(screen.queryByText('HelloWorld.pdf')).toBeNull()
  })

  it('zeigt einen Fehler, wenn die Suche fehlschlägt', async () => {
    searchDocuments.mockRejectedValue(new Error('Suche derzeit nicht verfügbar'))
    renderPage()
    await screen.findByText('Rechnung.pdf')

    search('Hello')

    expect(await screen.findByRole('alert')).toBeTruthy()
    expect(screen.queryByText(/Keine Treffer/)).toBeNull()
  })

  it('zeigt bei einer wiederholten Suche nach einem Fehler „Suche läuft…“', async () => {
    searchDocuments.mockRejectedValueOnce(new Error('Suche derzeit nicht verfügbar'))
    renderPage()
    await screen.findByText('Rechnung.pdf')
    search('Hello')
    await screen.findByRole('alert')

    let finish
    searchDocuments.mockImplementationOnce(() => new Promise((resolve) => (finish = resolve)))
    fireEvent.click(screen.getByRole('button', { name: 'Suchen' }))

    expect(await screen.findByText('Suche läuft…')).toBeTruthy()
    await act(async () => finish([hello]))
    expect(await screen.findByText('HelloWorld.pdf')).toBeTruthy()
  })
})

describe('DashboardPage PDF-Upload', () => {
  beforeEach(() => {
    getDocuments.mockResolvedValue([invoice])
    getFolders.mockResolvedValue([])
    uploadDocument.mockResolvedValue(hello)
  })

  afterEach(() => {
    cleanup()
    vi.clearAllMocks()
  })

  it('lädt HelloWorld.pdf hoch und lädt die Tabelle neu', async () => {
    renderPage()
    await screen.findByText('Rechnung.pdf')

    fireEvent.click(screen.getByRole('button', { name: 'PDF hochladen' }))
    const file = new File(['%PDF-1.4'], 'HelloWorld.pdf', { type: 'application/pdf' })
    fireEvent.change(screen.getByLabelText('PDF-Datei'), { target: { files: [file] } })
    getDocuments.mockResolvedValue([invoice, hello])
    fireEvent.click(screen.getByRole('button', { name: 'Hochladen' }))

    expect(await screen.findByText('HelloWorld.pdf')).toBeTruthy()
    expect(uploadDocument).toHaveBeenCalledWith(file, null)
    await waitFor(() => expect(screen.queryByLabelText('PDF-Datei')).toBeNull())
    expect(screen.getByRole('status').textContent).toMatch(/„HelloWorld.pdf“ wurde hochgeladen/)
  })
})

describe('DashboardPage Neuladen während der Verarbeitung', () => {
  const pending = { ...hello, status: 'OCR_PENDING' }
  const recognized = { ...hello, status: 'OCR_DONE' }
  const done = { ...hello, status: 'SUMMARY_DONE' }

  beforeEach(() => {
    vi.useFakeTimers()
    getFolders.mockResolvedValue([])
  })

  afterEach(() => {
    cleanup()
    vi.useRealTimers()
    vi.clearAllMocks()
  })

  const advance = (ms) =>
    act(async () => {
      await vi.advanceTimersByTimeAsync(ms)
    })

  it('lädt alle 3 Sekunden neu, bis die Zusammenfassung fertig ist, und hört danach auf', async () => {
    getDocuments.mockResolvedValue([pending])
    renderPage()
    await advance(0)
    expect(getDocuments).toHaveBeenCalledTimes(1)

    await advance(2900)
    expect(getDocuments).toHaveBeenCalledTimes(1)
    await advance(100)
    expect(getDocuments).toHaveBeenCalledTimes(2)
    await advance(3000)
    expect(getDocuments).toHaveBeenCalledTimes(3)

    // Text erkannt: die Zusammenfassung fehlt noch, also wird weiter geladen
    getDocuments.mockResolvedValue([recognized])
    await advance(3000)
    expect(getDocuments).toHaveBeenCalledTimes(4)
    expect(screen.getByText('Durchsuchbar')).toBeTruthy()

    // Zusammenfassung fertig: danach kommen keine Requests mehr
    getDocuments.mockResolvedValue([done])
    await advance(3000)
    expect(getDocuments).toHaveBeenCalledTimes(5)
    expect(screen.getByText('Zusammenfassung fertig')).toBeTruthy()

    await advance(15000)
    expect(getDocuments).toHaveBeenCalledTimes(5)
  })

  it('hört auch auf, wenn die Zusammenfassung fehlschlägt', async () => {
    getDocuments.mockResolvedValue([recognized])
    renderPage()
    await advance(0)

    getDocuments.mockResolvedValue([{ ...hello, status: 'SUMMARY_FAILED' }])
    await advance(3000)
    expect(getDocuments).toHaveBeenCalledTimes(2)
    await advance(15000)
    expect(getDocuments).toHaveBeenCalledTimes(2)
  })

  it('bricht einen langsamen Request nicht ab, sondern wartet ihn ab', async () => {
    getDocuments.mockResolvedValue([pending])
    renderPage()
    await advance(0)

    // Zweiter Abruf dauert 5 s, länger als das Intervall
    let finishSlow
    getDocuments.mockImplementationOnce(() => new Promise((resolve) => (finishSlow = resolve)))
    await advance(3000)
    expect(getDocuments).toHaveBeenCalledTimes(2)

    await advance(5000)
    expect(getDocuments).toHaveBeenCalledTimes(2)

    getDocuments.mockResolvedValue([done])
    await act(async () => finishSlow([done]))
    expect(screen.getByText('HelloWorld.pdf')).toBeTruthy()
    await advance(15000)
    expect(getDocuments).toHaveBeenCalledTimes(2)
  })

  it('hört nach spätestens 5 Minuten auf, auch wenn die OCR nie fertig wird', async () => {
    getDocuments.mockResolvedValue([pending])
    renderPage()
    await advance(0)

    // In 3-s-Schritten, damit React zwischen den Abrufen rendern kann
    for (let elapsed = 0; elapsed < 5 * 60 * 1000; elapsed += 3000) {
      await advance(3000)
    }
    const callsAfterLimit = getDocuments.mock.calls.length
    expect(callsAfterLimit).toBeGreaterThan(90)

    for (let i = 0; i < 20; i++) {
      await advance(3000)
    }
    expect(getDocuments).toHaveBeenCalledTimes(callsAfterLimit)
  })

  it('pausiert im Hintergrund-Tab und macht danach weiter', async () => {
    getDocuments.mockResolvedValue([pending])
    renderPage()
    await advance(0)

    const visibility = vi.spyOn(document, 'visibilityState', 'get').mockReturnValue('hidden')
    await act(async () => document.dispatchEvent(new Event('visibilitychange')))
    await advance(15000)
    expect(getDocuments).toHaveBeenCalledTimes(1)

    visibility.mockReturnValue('visible')
    await act(async () => document.dispatchEvent(new Event('visibilitychange')))
    await advance(3000)
    expect(getDocuments).toHaveBeenCalledTimes(2)
    visibility.mockRestore()
  })

  it('verlängert den Abstand bei Fehlern und zeigt den Fehler dauerhaft', async () => {
    getDocuments.mockResolvedValue([pending])
    renderPage()
    await advance(0)

    getDocuments.mockRejectedValue(new Error('Netzwerkfehler'))
    await advance(3000)
    expect(getDocuments).toHaveBeenCalledTimes(2)
    expect(screen.getByRole('alert')).toBeTruthy()

    // Nach einem Fehler: 6 s statt 3 s
    await advance(3000)
    expect(getDocuments).toHaveBeenCalledTimes(2)
    expect(screen.getByRole('alert')).toBeTruthy()
    await advance(3000)
    expect(getDocuments).toHaveBeenCalledTimes(3)
    expect(screen.getByRole('alert')).toBeTruthy()
  })

  it('lädt bei aktiver Suche auch die Treffer neu', async () => {
    getDocuments.mockResolvedValue([pending])
    searchDocuments.mockResolvedValue([pending])
    renderPage()
    await advance(0)

    fireEvent.change(screen.getByLabelText('Dokumente durchsuchen'), { target: { value: 'Hello' } })
    fireEvent.submit(screen.getByRole('search'))
    await advance(0)
    expect(searchDocuments).toHaveBeenCalledTimes(1)

    searchDocuments.mockResolvedValue([recognized])
    getDocuments.mockResolvedValue([recognized])
    await advance(3000)
    expect(searchDocuments).toHaveBeenCalledTimes(2)
    expect(screen.getByText('Durchsuchbar')).toBeTruthy()
  })

  it('beobachtet auch ein neues Dokument, wenn ein altes dauerhaft hängt', async () => {
    const stuck = { ...hello, id: 'stuck', filename: 'Haengt.pdf', status: 'OCR_PENDING' }
    const fresh = { ...hello, id: 'fresh', filename: 'Neu.pdf', status: 'OCR_PENDING' }
    getDocuments.mockResolvedValue([stuck])
    renderPage()
    await advance(0)

    // Das alte Dokument hängt länger als das 5-Minuten-Budget
    for (let elapsed = 0; elapsed < 5 * 60 * 1000 + 6000; elapsed += 3000) {
      await advance(3000)
    }
    expect(screen.getByText(/Das dauert ungewöhnlich lange/)).toBeTruthy()
    const callsWhenGivenUp = getDocuments.mock.calls.length
    await advance(15000)
    expect(getDocuments).toHaveBeenCalledTimes(callsWhenGivenUp)

    // Ein neues Dokument wird hochgeladen: Das Beobachten beginnt von vorn
    getDocuments.mockResolvedValue([stuck, fresh])
    uploadDocument.mockResolvedValue(fresh)
    fireEvent.click(screen.getByRole('button', { name: 'PDF hochladen' }))
    const file = new File(['%PDF-1.4'], 'Neu.pdf', { type: 'application/pdf' })
    fireEvent.change(screen.getByLabelText('PDF-Datei'), { target: { files: [file] } })
    fireEvent.click(screen.getByRole('button', { name: 'Hochladen' }))
    await advance(0)

    expect(screen.queryByText(/Das dauert ungewöhnlich lange/)).toBeNull()
    expect(screen.getByText(/Die Liste aktualisiert sich automatisch/)).toBeTruthy()
    getDocuments.mockResolvedValue([stuck, { ...fresh, status: 'OCR_DONE' }])
    const callsBefore = getDocuments.mock.calls.length
    await advance(3000)
    expect(getDocuments.mock.calls.length).toBeGreaterThan(callsBefore)
    expect(screen.getByText('Durchsuchbar')).toBeTruthy()
  })

  it('zeigt Treffer weiter an, während sie im Hintergrund neu geladen werden', async () => {
    getDocuments.mockResolvedValue([pending])
    searchDocuments.mockResolvedValue([pending])
    renderPage()
    await advance(0)
    fireEvent.change(screen.getByLabelText('Dokumente durchsuchen'), { target: { value: 'Hello' } })
    fireEvent.submit(screen.getByRole('search'))
    await advance(0)

    let finishReload
    searchDocuments.mockImplementationOnce(() => new Promise((resolve) => (finishReload = resolve)))
    await advance(3000)

    expect(screen.queryByText('Suche läuft…')).toBeNull()
    expect(screen.getByText('HelloWorld.pdf')).toBeTruthy()
    await act(async () => finishReload([pending]))
  })
})

describe('DashboardPage Tags', () => {
  const tax = { ...hello, id: '4', filename: 'Steuer.pdf', tags: ['Steuer'] }
  const taxInFolder = { ...inFolder, tags: ['Rechnung', 'Steuer'] }

  beforeEach(() => {
    getDocuments.mockResolvedValue([hello, tax, taxInFolder])
    getFolders.mockResolvedValue([{ id: 'f1', name: 'Verträge', parentId: null }])
    searchDocuments.mockResolvedValue([hello, taxInFolder])
  })

  afterEach(() => {
    cleanup()
    vi.clearAllMocks()
  })

  it('filtert über die Auswahl und zeigt danach wieder alles', async () => {
    renderPage()
    const select = await screen.findByLabelText('Nach Tag filtern')

    fireEvent.change(select, { target: { value: 'Steuer' } })
    await waitFor(() => expect(screen.queryByText('HelloWorld.pdf')).toBeNull())
    expect(screen.getByText('Steuer.pdf')).toBeTruthy()
    expect(screen.getByText('2 Dokumente')).toBeTruthy()

    fireEvent.change(select, { target: { value: '' } })
    expect(await screen.findByText('HelloWorld.pdf')).toBeTruthy()
  })

  it('filtert per Klick auf einen Tag in der Tabelle', async () => {
    renderPage()
    fireEvent.click(await screen.findByRole('link', { name: 'Rechnung' }))

    await waitFor(() => expect(screen.queryByText('Steuer.pdf')).toBeNull())
    expect(screen.getByText('Hello-Vertrag.pdf')).toBeTruthy()
  })

  it('gilt zusammen mit Ordner und Suche', async () => {
    renderPage('/?folder=f1&tag=Steuer')
    await screen.findByText('Hello-Vertrag.pdf')
    expect(screen.queryByText('Steuer.pdf')).toBeNull()

    search('Hello')
    expect(await screen.findByText('1 Treffer für „Hello“')).toBeTruthy()
    expect(screen.queryByText('HelloWorld.pdf')).toBeNull()
  })

  it('erklärt eine leere Liste mit dem gewählten Tag', async () => {
    renderPage('/?tag=Unbekannt')
    expect(await screen.findByText('Hier gibt es keine Dokumente mit dem Tag „Unbekannt“.')).toBeTruthy()
  })
})

describe('DashboardPage Dokument löschen', () => {
  beforeEach(() => {
    getDocuments.mockResolvedValue([hello, invoice])
    getFolders.mockResolvedValue([])
    searchDocuments.mockResolvedValue([hello])
    deleteDocument.mockResolvedValue(null)
  })

  afterEach(() => {
    cleanup()
    vi.clearAllMocks()
  })

  it('löscht nach Bestätigung und lädt die Liste neu', async () => {
    renderPage()
    await screen.findByText('Rechnung.pdf')

    fireEvent.click(screen.getByRole('button', { name: 'Rechnung.pdf löschen' }))
    const dialog = screen.getByRole('dialog', { name: 'Dokument löschen' })
    expect(dialog.textContent).toContain('Rechnung.pdf')

    getDocuments.mockResolvedValue([hello])
    fireEvent.click(screen.getByRole('button', { name: 'Löschen' }))

    await waitFor(() => expect(deleteDocument).toHaveBeenCalledWith('2'))
    await waitFor(() => expect(screen.queryByText('Rechnung.pdf')).toBeNull())
    expect(screen.queryByRole('dialog')).toBeNull()
  })

  it('zeigt einen Fehler im Dialog, wenn das Löschen fehlschlägt', async () => {
    deleteDocument.mockRejectedValue(new Error('Serverfehler'))
    renderPage()
    await screen.findByText('Rechnung.pdf')

    fireEvent.click(screen.getByRole('button', { name: 'Rechnung.pdf löschen' }))
    fireEvent.click(screen.getByRole('button', { name: 'Löschen' }))

    await waitFor(() => expect(deleteDocument).toHaveBeenCalled())
    expect(await screen.findByRole('dialog', { name: 'Dokument löschen' })).toBeTruthy()
    expect(screen.getByText('Rechnung.pdf')).toBeTruthy()
  })
})
