import { useState } from 'react';
import { createFolder, updateFolder } from '../api/folderApi.js';
import { useAction } from '../hooks/useAction.js';
import { useTextField } from '../hooks/useTextField.js';
import { folderAndDescendantIds } from '../utils/folderTree.js';
import AppButton from './AppButton.js';
import FolderPicker from './FolderPicker.js';
import FormModal, { FormActions } from './FormModal.js';
import TextField from './TextField.js';

// Ordner anlegen (folder = null) oder bearbeiten (entspricht FolderForm im Web-UI).
export default function FolderFormModal({ folder = null, folders, initialParentId = '', onClose, onSaved }) {
  const editing = Boolean(folder);
  const name = useTextField('Ordnername', folder?.name ?? '');
  const [parentId, setParentId] = useState(editing ? (folder.parentId ?? '') : initialParentId);
  const action = useAction();
  // Ein Ordner darf nicht in sich selbst oder einen eigenen Unterordner verschoben werden.
  const excludeIds = editing ? folderAndDescendantIds(folders, folder.id) : undefined;

  async function handleSubmit() {
    if (name.error) {
      name.touch();
      return;
    }
    const input = { name: name.value.trim(), parentId: parentId || null };
    const ok = await action.run(() => (editing ? updateFolder(folder.id, input) : createFolder(input)));
    if (ok) onSaved();
  }

  return (
    <FormModal
      title={editing ? 'Ordner bearbeiten' : 'Neuer Ordner'}
      onClose={onClose}
      busy={action.busy}
      error={action.error}
    >
      <TextField label="Name" field={name} autoFocus returnKeyType="done" onSubmitEditing={handleSubmit} />
      <FolderPicker
        label="Elternordner"
        value={parentId}
        onChange={setParentId}
        folders={folders}
        excludeIds={excludeIds}
        emptyLabel="– kein Elternordner –"
      />
      <FormActions>
        <AppButton
          title={editing ? 'Speichern' : 'Ordner anlegen'}
          variant="primary"
          onPress={handleSubmit}
          disabled={action.busy}
        />
      </FormActions>
    </FormModal>
  );
}
