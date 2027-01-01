import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import DocumentEditForm from './DocumentEditForm.jsx'

const document = { id: '1', filename: 'test.pdf', status: 'UPLOADED', folderId: 'f1' }
const folders = [
  { id: 'f1', name: 'Rechnungen', parentId: null },
  { id: 'f2', name: 'Verträge', parentId: null },
]

describe('DocumentEditForm', () => {
  afterEach(cleanup)

  it('übergibt nur die geänderten Felder an onSave', () => {
    const onSave = vi.fn()
    render(<DocumentEditForm document={document} folders={folders} onSave={onSave} />)

    fireEvent.change(screen.getByLabelText('Dateiname'), { target: { value: 'neu.pdf' } })
    fireEvent.change(screen.getByLabelText('Ordner'), { target: { value: '' } })
    fireEvent.click(screen.getByRole('button', { name: 'Speichern' }))

    expect(onSave).toHaveBeenCalledWith({ filename: 'neu.pdf', clearFolder: true })
  })

  it('übergibt geänderte Tags als Liste und lehnt zu lange ab', () => {
    const onSave = vi.fn()
    render(<DocumentEditForm document={{ ...document, tags: ['2026'] }} folders={folders} onSave={onSave} />)
    const field = screen.getByLabelText(/^Tags/)
    expect(field.value).toBe('2026')

    fireEvent.change(field, { target: { value: 'x'.repeat(51) } })
    expect(screen.getByRole('button', { name: 'Speichern' }).disabled).toBe(true)

    fireEvent.change(field, { target: { value: '2026, Rechnung' } })
    fireEvent.click(screen.getByRole('button', { name: 'Speichern' }))
    expect(onSave).toHaveBeenCalledWith({ tags: ['2026', 'rechnung'] })
  })
})
