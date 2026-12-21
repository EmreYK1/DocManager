import * as DocumentPicker from 'expo-document-picker';
import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { uploadDocument } from '../api/documentApi.js';
import { useAction } from '../hooks/useAction.js';
import { colors, shared } from '../theme.js';
import { formatSize } from '../utils/documentInfo.js';
import { validatePdf } from '../utils/validators.js';
import AppButton from './AppButton.js';
import FolderPicker from './FolderPicker.js';
import FormModal, { FormActions } from './FormModal.js';
import { FieldError } from './TextField.js';

// PDF vom Handy auswählen und hochladen (entspricht DocumentUploadForm im Web-UI).
export default function UploadModal({ folders, initialFolderId = '', onClose, onUploaded }) {
  const [file, setFile] = useState(null);
  // Fehler erst zeigen, wenn eine Datei gewählt oder Hochladen versucht wurde.
  const [showError, setShowError] = useState(false);
  const [folderId, setFolderId] = useState(initialFolderId);
  const action = useAction();
  const error = validatePdf(file);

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

  async function handleUpload() {
    if (action.busy) return;
    if (error) {
      setShowError(true);
      return;
    }
    const ok = await action.run(() => uploadDocument(file, folderId || null));
    if (ok) onUploaded(file.name);
  }

  return (
    <FormModal title="PDF hochladen" onClose={onClose} busy={action.busy} error={action.error}>
      <Text style={shared.hint}>
        Wähle eine PDF-Datei (höchstens 50 MB). Nach dem Hochladen wird der Text automatisch erkannt. Danach findest du
        das Dokument auch über die Suche nach Wörtern aus dem Inhalt.
      </Text>
      <View style={styles.fileSection}>
        <AppButton title={file ? 'Andere Datei wählen' : 'PDF auswählen'} onPress={pickFile} disabled={action.busy} />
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
      <FormActions>
        <AppButton
          title={action.busy ? 'Wird hochgeladen…' : 'Hochladen'}
          variant="primary"
          onPress={handleUpload}
          disabled={action.busy}
        />
      </FormActions>
    </FormModal>
  );
}

const styles = StyleSheet.create({
  fileSection: { marginBottom: 16 },
  selected: { marginTop: 10, fontSize: 14, color: colors.text },
  bold: { fontWeight: '700' },
});
