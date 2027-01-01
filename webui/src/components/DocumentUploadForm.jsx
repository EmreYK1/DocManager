import { useState } from 'react'
import ErrorBanner from './ErrorBanner.jsx'
import FolderSelect from './FolderSelect.jsx'
import TextField from './TextField.jsx'
import { useTextField } from '../hooks/useTextField.js'
import { formatSize } from '../utils/formatSize.js'
import { maxFileSize, requirePdf } from '../validation/validators.js'

// `onCreateFolder` legt einen Ordner an und liefert ihn zurück.
export default function DocumentUploadForm({
  folders = [],
  onSubmit,
  onCreateFolder,
  initialFolderId = '',
  busy = false,
}) {
  const [file, setFile] = useState(null)
  const [folderId, setFolderId] = useState(initialFolderId)
  const [addingFolder, setAddingFolder] = useState(false)
  const [savingFolder, setSavingFolder] = useState(false)
  const [folderError, setFolderError] = useState(null)
  const folderName = useTextField('Ordnername')
  const parent = folders.find((folder) => folder.id === folderId)
  const locked = busy || savingFolder
  const error = requirePdf(file, 'Datei') ?? maxFileSize(file, 'Die Datei')
  // Fehler erst zeigen, wenn eine Datei gewählt wurde (ein frisches Formular ist nicht sofort rot).
  const visibleError = file ? error : null

  function closeNewFolder() {
    folderName.reset()
    setFolderError(null)
    setAddingFolder(false)
  }

  // Legt den Ordner an und wählt ihn aus. Liefert seine ID oder bei einem Fehler null.
  async function addFolder() {
    if (folderName.error || locked) return null
    setSavingFolder(true)
    setFolderError(null)
    try {
      const folder = await onCreateFolder({ name: folderName.value.trim(), parentId: folderId || null })
      setFolderId(folder.id)
      closeNewFolder()
      return folder.id
    } catch (err) {
      setFolderError(err)
      return null
    } finally {
      setSavingFolder(false)
    }
  }

  // Enter im Namensfeld soll den Ordner anlegen und nicht schon hochladen.
  function handleFolderKeyDown(event) {
    if (event.key !== 'Enter' || event.target.tagName !== 'INPUT') return
    event.preventDefault()
    addFolder()
  }

  async function handleSubmit(event) {
    event.preventDefault()
    if (error || locked) return
    let target = folderId
    // Name eingetippt, aber nicht auf „Anlegen“ geklickt: Der Ordner wird vor dem Hochladen angelegt.
    if (addingFolder && !folderName.error) {
      target = await addFolder()
      if (!target) return
    }
    onSubmit({ file, folderId: target || null })
  }

  return (
    <form onSubmit={handleSubmit} className="form" aria-busy={busy}>
      <p className="form-hint">
        Wähle eine PDF-Datei (höchstens 50 MB). Nach dem Hochladen wird der Text automatisch erkannt. Danach findest du
        das Dokument auch über die Suche nach Wörtern aus dem Inhalt.
      </p>
      <label className="field">
        PDF-Datei
        <input
          type="file"
          accept="application/pdf,.pdf"
          disabled={busy}
          onChange={(event) => setFile(event.target.files[0] ?? null)}
        />
      </label>
      {file && !error && (
        <p className="form-hint">
          Ausgewählt: <strong>{file.name}</strong> ({formatSize(file.size)})
        </p>
      )}
      {visibleError && (
        <p role="alert" className="field-error">
          {visibleError}
        </p>
      )}
      <FolderSelect
        label="Ordner (optional)"
        value={folderId}
        onChange={setFolderId}
        folders={folders}
        emptyLabel="– kein Ordner –"
      />
      {onCreateFolder && !addingFolder && (
        <button
          type="button"
          className="btn btn-small btn-inline"
          disabled={busy}
          onClick={() => setAddingFolder(true)}
        >
          + Neuer Ordner
        </button>
      )}
      {addingFolder && (
        <div className="form form-nested" onKeyDown={handleFolderKeyDown}>
          <ErrorBanner error={folderError} />
          <TextField
            label={parent ? `Neuer Ordner in „${parent.name}“` : 'Neuer Ordner'}
            field={folderName}
            autoFocus
          />
          <div className="form-actions">
            <button type="button" className="btn btn-small" disabled={locked} onClick={closeNewFolder}>
              Abbrechen
            </button>
            <button
              type="button"
              className="btn btn-small btn-primary"
              disabled={Boolean(folderName.error) || locked}
              onClick={addFolder}
            >
              Anlegen
            </button>
          </div>
        </div>
      )}
      <div className="form-actions">
        <button type="submit" className="btn btn-primary" disabled={Boolean(error) || locked}>
          {busy ? 'Wird hochgeladen…' : 'Hochladen'}
        </button>
      </div>
    </form>
  )
}
