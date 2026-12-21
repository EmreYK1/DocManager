import { useState } from 'react';
import { updateDocument } from '../api/documentApi.js';
import { useAction } from '../hooks/useAction.js';
import { useTextField } from '../hooks/useTextField.js';
import AppButton from './AppButton.js';
import FolderPicker from './FolderPicker.js';
import FormModal, { FormActions } from './FormModal.js';
import TextField from './TextField.js';

// Dateiname und Ordner eines Dokuments ändern (entspricht DocumentEditForm im Web-UI).
export default function DocumentEditModal({ document, folders, onClose, onSaved }) {
  // Werte beim Öffnen merken: Lädt die Seite im Hintergrund neu, zählt nur, was hier geändert wurde.
  const [initial] = useState(() => ({ filename: document.filename, folderId: document.folderId ?? '' }));
  const filename = useTextField('Dateiname', initial.filename);
  const [folderId, setFolderId] = useState(initial.folderId);
  const action = useAction();

  async function handleSave() {
    if (filename.error) {
      filename.touch();
      return;
    }
    const changes = {};
    if (filename.value.trim() !== initial.filename) changes.filename = filename.value.trim();
    if (folderId !== initial.folderId) {
      if (folderId === '') changes.clearFolder = true;
      else changes.folderId = folderId;
    }
    if (Object.keys(changes).length === 0) {
      onClose();
      return;
    }
    const ok = await action.run(() => updateDocument(document.id, changes));
    if (ok) onSaved();
  }

  return (
    <FormModal title="Dokument bearbeiten" onClose={onClose} busy={action.busy} error={action.error}>
      <TextField label="Dateiname" field={filename} autoCapitalize="none" autoCorrect={false} />
      <FolderPicker label="Ordner" value={folderId} onChange={setFolderId} folders={folders} emptyLabel="– kein Ordner –" />
      <FormActions>
        <AppButton title="Abbrechen" onPress={onClose} disabled={action.busy} />
        <AppButton title="Speichern" variant="primary" onPress={handleSave} disabled={action.busy} />
      </FormActions>
    </FormModal>
  );
}
