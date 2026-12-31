import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import DocumentEditForm from './DocumentEditForm.jsx'

const document = { id: '1', filename: 'test.pdf', status: 'UPLOADED', folderId: 'f1', tags: ['Rechnung'] }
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

  it('übergibt geänderte Tags als Liste, auch wenn alle entfernt wurden', () => {
    const onSave = vi.fn()
    render(<DocumentEditForm document={document} folders={folders} onSave={onSave} />)
    const input = screen.getByLabelText(/Tags/)
    expect(input.value).toBe('Rechnung')

    fireEvent.change(input, { target: { value: 'Rechnung, Steuer' } })
    fireEvent.click(screen.getByRole('button', { name: 'Speichern' }))
    expect(onSave).toHaveBeenLastCalledWith({ tags: ['Rechnung', 'Steuer'] })

    fireEvent.change(input, { target: { value: '' } })
    fireEvent.click(screen.getByRole('button', { name: 'Speichern' }))
    expect(onSave).toHaveBeenLastCalledWith({ tags: [] })
  })

  it('sperrt das Speichern bei einem zu langen Tag', () => {
    render(<DocumentEditForm document={document} folders={folders} onSave={vi.fn()} />)

    fireEvent.change(screen.getByLabelText(/Tags/), { target: { value: 'a'.repeat(51) } })
    expect(screen.getByRole('alert').textContent).toContain('höchstens 50 Zeichen')
    expect(screen.getByRole('button', { name: 'Speichern' }).disabled).toBe(true)
  })
})
