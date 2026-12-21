import { StyleSheet, Text, View } from 'react-native';
import { shared } from '../theme.js';
import AppButton from './AppButton.js';

// Bearbeiten und Löschen des gewählten Ordners (wie FolderActions im Web-UI).
export default function FolderActions({ canDelete, onEdit, onDelete }) {
  return (
    <View style={styles.wrapper}>
      <View style={shared.toolbar}>
        <AppButton small title="Ordner bearbeiten" onPress={onEdit} />
        <AppButton small variant="danger" title="Ordner löschen" onPress={onDelete} disabled={!canDelete} />
      </View>
      {!canDelete && <Text style={[shared.hint, styles.hint]}>Nur leere Ordner ohne Unterordner können gelöscht werden.</Text>}
    </View>
  );
}

const styles = StyleSheet.create({
  wrapper: { marginBottom: 16 },
  hint: { marginTop: 8 },
});
