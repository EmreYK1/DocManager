import * as DocumentPicker from 'expo-document-picker';
import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { uploadDocument } from '../api/documentApi.js';
import { createFolder } from '../api/folderApi.js';
import { useAction } from '../hooks/useAction.js';
import { useTextField } from '../hooks/useTextField.js';
import { colors, radius, shared } from '../theme.js';
import { formatSize } from '../utils/documentInfo.js';
import { validatePdf } from '../utils/validators.js';
import AppButton from './AppButton.js';
import Banner from './Banner.js';
import FolderPicker from './FolderPicker.js';
import FormModal, { FormActions } from './FormModal.js';
import TextField, { FieldError } from './TextField.js';

// PDF vom Handy auswählen und hochladen (entspricht DocumentUploadForm im Web-UI).
export default function UploadModal({ folders, initialFolderId = '', onClose, onUploaded, onFolderCreated }) {
  const [file, setFile] = useState(null);
  // Fehler erst zeigen, wenn eine Datei gewählt oder Hochladen versucht wurde.
  const [showError, setShowError] = useState(false);
  const [folderId, setFolderId] = useState(initialFolderId);
  const action = useAction();
  const error = validatePdf(file);

  const [addingFolder, setAddingFolder] = useState(false);
  const folderName = useTextField('Ordnername');
  const folderAction = useAction();
  const parent = folders.find((folder) => folder.id === folderId);
  const busy = action.busy || folderAction.busy;

  async function pickFile() {
    const result = await DocumentPicker.getDocumentAsync({
      type: ['application/pdf'],
      copyToCacheDirectory: true,
      multiple: false,
    });
    if (result.canceled || !result.assets?.length) return;
    setFile(result.assets[0]);
    setShowError(true);
  }

  function closeNewFolder() {
    folderName.reset();
    folderAction.clearError();
    setAddingFolder(false);
  }

  // Legt den Ordner an und wählt ihn aus. Liefert seine ID oder bei einem Fehler null.
  async function addFolder() {
    if (busy) return null;
    if (folderName.error) {
      folderName.touch();
      return null;
    }
    let created = null;
    const ok = await folderAction.run(async () => {
      created = await createFolder({ name: folderName.value.trim(), parentId: folderId || null });
    });
    if (!ok) return null;
    setFolderId(created.id);
    closeNewFolder();
    onFolderCreated();
    return created.id;
  }

  async function handleUpload() {
    if (busy) return;
    if (error) {
      setShowError(true);
      return;
    }
    let target = folderId;
    // Name eingetippt, aber nicht auf „Anlegen“ getippt: Der Ordner wird vor dem Hochladen angelegt.
    if (addingFolder && !folderName.error) {
      target = await addFolder();
      if (!target) return;
    }
    const ok = await action.run(() => uploadDocument(file, target || null));
    if (ok) onUploaded(file.name);
  }

  return (
    <FormModal title="PDF hochladen" onClose={onClose} busy={busy} error={action.error}>
      <Text style={[shared.hint, styles.hint]}>
        Wähle eine PDF-Datei (höchstens 50 MB). Nach dem Hochladen wird der Text automatisch erkannt. Danach findest du
        das Dokument auch über die Suche nach Wörtern aus dem Inhalt.
      </Text>
      <View style={styles.fileSection}>
        <AppButton title={file ? 'Andere Datei wählen' : 'PDF auswählen'} onPress={pickFile} disabled={busy} />
        {file && !error && (
          <Text style={styles.selected}>
            Ausgewählt: <Text style={styles.bold}>{file.name}</Text> ({formatSize(file.size)})
          </Text>
        )}
        <FieldError message={showError ? error : null} />
      </View>
      <FolderPicker
        label="Ordner (optional)"
        value={folderId}
        onChange={setFolderId}
        folders={folders}
        emptyLabel="– kein Ordner –"
      />
      {addingFolder ? (
        <View style={styles.newFolder}>
          <Banner message={folderAction.error} />
          <TextField
            label={parent ? `Neuer Ordner in „${parent.name}“` : 'Neuer Ordner'}
            field={folderName}
            autoFocus
            returnKeyType="done"
            onSubmitEditing={addFolder}
          />
          <FormActions>
            <AppButton small title="Abbrechen" onPress={closeNewFolder} disabled={busy} />
            <AppButton small title="Anlegen" variant="primary" onPress={addFolder} disabled={busy} />
          </FormActions>
        </View>
      ) : (
        <AppButton
          small
          title="+ Neuer Ordner"
          onPress={() => setAddingFolder(true)}
          disabled={busy}
          style={styles.addFolder}
        />
      )}
      <FormActions>
        <AppButton
          title={action.busy ? 'Wird hochgeladen…' : 'Hochladen'}
          variant="primary"
          onPress={handleUpload}
          disabled={busy}
        />
      </FormActions>
    </FormModal>
  );
}

const styles = StyleSheet.create({
  hint: { marginBottom: 12 },
  fileSection: { gap: 10, marginBottom: 16 },
  selected: { fontSize: 14, color: colors.text },
  addFolder: { alignSelf: 'flex-start', marginBottom: 14 },
  newFolder: {
    marginBottom: 14,
    padding: 14,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: radius,
    backgroundColor: colors.bg,
  },
  bold: { fontWeight: '700' },
});
