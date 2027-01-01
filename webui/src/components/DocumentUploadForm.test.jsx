import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import DocumentUploadForm from './DocumentUploadForm.jsx'

const folders = [{ id: 'f1', name: 'Rechnungen', parentId: null }]
const pdf = new File(['%PDF-1.4'], 'HelloWorld.pdf', { type: 'application/pdf' })
const txt = new File(['hallo'], 'notiz.txt', { type: 'text/plain' })

function chooseFile(file) {
  fireEvent.change(screen.getByLabelText('PDF-Datei'), { target: { files: [file] } })
}

describe('DocumentUploadForm', () => {
  afterEach(cleanup)

  it('ist gesperrt, solange hochgeladen wird', () => {
    const onSubmit = vi.fn()
    const { rerender } = render(<DocumentUploadForm onSubmit={onSubmit} />)

    chooseFile(pdf)
    rerender(<DocumentUploadForm onSubmit={onSubmit} busy />)

    const busyButton = screen.getByRole('button', { name: 'Wird hochgeladen…' })
    expect(busyButton.disabled).toBe(true)
    expect(screen.getByLabelText('PDF-Datei').disabled).toBe(true)
    fireEvent.submit(busyButton.closest('form'))
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('ruft onSubmit mit Datei und Ordner auf', () => {
    const onSubmit = vi.fn()
    render(<DocumentUploadForm folders={folders} onSubmit={onSubmit} />)

    chooseFile(pdf)
    fireEvent.change(screen.getByLabelText('Ordner (optional)'), { target: { value: 'f1' } })
    fireEvent.click(screen.getByRole('button', { name: 'Hochladen' }))

    expect(onSubmit).toHaveBeenCalledWith({ file: pdf, folderId: 'f1' })
  })

  it('deaktiviert den Button und zeigt eine Meldung bei einer .txt-Datei', () => {
    const onSubmit = vi.fn()
    render(<DocumentUploadForm onSubmit={onSubmit} />)

    chooseFile(txt)

    const button = screen.getByRole('button', { name: 'Hochladen' })
    expect(button.disabled).toBe(true)
    expect(screen.getByRole('alert').textContent).toBe('Datei muss eine PDF-Datei sein.')
    fireEvent.submit(button.closest('form'))
    expect(onSubmit).not.toHaveBeenCalled()
  })

  describe('neuer Ordner', () => {
    const pdf = new File(['%PDF-1.4'], 'a.pdf', { type: 'application/pdf' })
    const folders = [{ id: 'f1', name: 'Uni', parentId: null }]

    function openNewFolder(props) {
      render(<DocumentUploadForm folders={folders} {...props} />)
      fireEvent.change(screen.getByLabelText('PDF-Datei'), { target: { files: [pdf] } })
      fireEvent.click(screen.getByRole('button', { name: '+ Neuer Ordner' }))
    }

    it('legt ihn im gewählten Ordner an und lädt dann dorthin hoch', async () => {
      const onSubmit = vi.fn()
      const onCreateFolder = vi.fn().mockResolvedValue({ id: 'f2', name: 'SWEN3', parentId: 'f1' })
      openNewFolder({ onSubmit, onCreateFolder, initialFolderId: 'f1' })

      const name = screen.getByLabelText('Neuer Ordner in „Uni“')
      fireEvent.change(name, { target: { value: ' SWEN3 ' } })
      fireEvent.keyDown(name, { key: 'Enter' })
      await screen.findByRole('button', { name: '+ Neuer Ordner' })
      expect(onCreateFolder).toHaveBeenCalledWith({ name: 'SWEN3', parentId: 'f1' })
      expect(onSubmit).not.toHaveBeenCalled()

      fireEvent.click(screen.getByRole('button', { name: 'Hochladen' }))
      await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({ file: pdf, folderId: 'f2' }))
    })

    it('lädt nicht hoch, wenn das Anlegen scheitert', async () => {
      const onSubmit = vi.fn()
      openNewFolder({ onSubmit, onCreateFolder: vi.fn().mockRejectedValue(new Error('Serverfehler')) })

      fireEvent.change(screen.getByLabelText('Neuer Ordner'), { target: { value: 'SWEN3' } })
      fireEvent.click(screen.getByRole('button', { name: 'Hochladen' }))

      expect(await screen.findByRole('alert')).toBeTruthy()
      expect(onSubmit).not.toHaveBeenCalled()
    })
  })
})
