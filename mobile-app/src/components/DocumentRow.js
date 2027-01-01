import { Pressable, StyleSheet, Text, View } from 'react-native';
import { colors, shared } from '../theme.js';
import { formatDate, formatSize } from '../utils/documentInfo.js';
import AppButton from './AppButton.js';
import StatusBadge from './StatusBadge.js';
import TagList from './TagList.js';

// Ein Dokument in der Übersicht. Zeigt dieselben Angaben wie eine Zeile von DocumentTable im Web-UI,
// auf dem Handy untereinander statt in Spalten.
export default function DocumentRow({ document, folderName, isLast, onOpen, onDelete, onTagPress }) {
  return (
    <Pressable
      onPress={() => onOpen(document.id)}
      style={({ pressed }) => [styles.row, !isLast && styles.divider, pressed && styles.pressed]}
    >
      <View style={styles.main}>
        <Text style={styles.filename}>{document.filename}</Text>
        <StatusBadge status={document.status} />
        <Text style={shared.hint}>
          {folderName ? `${folderName} · ` : ''}
          {formatSize(document.sizeBytes)} · {formatDate(document.uploadedAt)}
        </Text>
        <TagList tags={document.tags} onPress={onTagPress} />
      </View>
      <AppButton small variant="danger" title="Löschen" onPress={() => onDelete(document)} style={styles.delete} />
    </Pressable>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', alignItems: 'flex-start', gap: 12, paddingVertical: 14, paddingHorizontal: 14 },
  divider: { borderBottomWidth: 1, borderColor: colors.border },
  pressed: { backgroundColor: colors.bg },
  main: { flex: 1, gap: 4 },
  filename: { fontSize: 16, fontWeight: '600', color: colors.primary },
  // In jeder Zeile steht ein Löschen-Button, deshalb hier ohne Rahmen
  delete: { borderColor: 'transparent', backgroundColor: 'transparent', paddingHorizontal: 4 },
});
