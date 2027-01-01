import { useState } from 'react';
import { updateDocument } from '../api/documentApi.js';
import { useAction } from '../hooks/useAction.js';
import { useTextField } from '../hooks/useTextField.js';
import { formatTags, parseTags, validateTags } from '../utils/tags.js';
import AppButton from './AppButton.js';
import FolderPicker from './FolderPicker.js';
import FormModal, { FormActions } from './FormModal.js';
import TextField from './TextField.js';

// Dateiname, Ordner und Tags eines Dokuments ändern (entspricht DocumentEditForm im Web-UI).
export default function DocumentEditModal({ document, folders, onClose, onSaved }) {
  // Werte beim Öffnen merken: Lädt die Seite im Hintergrund neu, zählt nur, was hier geändert wurde.
  const [initial] = useState(() => ({
    filename: document.filename,
    folderId: document.folderId ?? '',
    tags: formatTags(document.tags),
  }));
  const filename = useTextField('Dateiname', initial.filename);
  const tags = useTextField('Tags', initial.tags, validateTags);
  const [folderId, setFolderId] = useState(initial.folderId);
  const action = useAction();

  async function handleSave() {
    if (filename.error || tags.error) {
      filename.touch();
      tags.touch();
      return;
    }
    const changes = {};
    if (filename.value.trim() !== initial.filename) changes.filename = filename.value.trim();
    if (folderId !== initial.folderId) {
      if (folderId === '') changes.clearFolder = true;
      else changes.folderId = folderId;
    }
    const newTags = parseTags(tags.value);
    if (formatTags(newTags) !== initial.tags) changes.tags = newTags;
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
      <TextField label="Tags (mit Komma getrennt)" field={tags} autoCapitalize="none" autoCorrect={false} />
      <FormActions>
        <AppButton title="Abbrechen" onPress={onClose} disabled={action.busy} />
        <AppButton title="Speichern" variant="primary" onPress={handleSave} disabled={action.busy} />
      </FormActions>
    </FormModal>
  );
}
