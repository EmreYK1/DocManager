import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { colors, shared } from '../theme.js';
import { flattenFolderTree } from '../utils/folderTree.js';

// Auswahl eines Ordners (entspricht dem Auswahlfeld FolderSelect im Web-UI).
// Auf dem Handy als Liste mit Einrückung, value '' bedeutet: kein Ordner.
export default function FolderPicker({ label, value, onChange, folders, emptyLabel, excludeIds }) {
  const options = [{ id: '', name: emptyLabel, depth: 0 }].concat(
    flattenFolderTree(folders, excludeIds).map(({ folder, depth }) => ({ id: folder.id, name: folder.name, depth })),
  );

  return (
    <View style={styles.field}>
      <Text style={shared.label}>{label}</Text>
      <ScrollView style={styles.box} nestedScrollEnabled>
        {options.map((option, index) => {
          const selected = option.id === value;
          return (
            <Pressable
              key={option.id || 'none'}
              accessibilityRole="radio"
              accessibilityState={{ selected }}
              onPress={() => onChange(option.id)}
              style={({ pressed }) => [
                styles.option,
                index > 0 && styles.divider,
                { paddingLeft: 12 + option.depth * 16 },
                selected && styles.selected,
                pressed && !selected && styles.pressed,
              ]}
            >
              <View style={[styles.radio, selected && styles.radioSelected]}>
                {selected && <View style={styles.radioDot} />}
              </View>
              <Text style={[styles.name, !option.id && styles.placeholder, selected && styles.nameSelected]}>
                {option.id ? `📁 ${option.name}` : option.name}
              </Text>
            </Pressable>
          );
        })}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  field: { marginBottom: 14 },
  box: { maxHeight: 200, borderWidth: 1, borderColor: colors.border, borderRadius: 8 },
  option: { flexDirection: 'row', alignItems: 'center', gap: 10, paddingVertical: 10, paddingRight: 12 },
  divider: { borderTopWidth: 1, borderColor: colors.border },
  selected: { backgroundColor: colors.primarySoft },
  pressed: { backgroundColor: colors.bg },
  radio: {
    width: 18,
    height: 18,
    borderRadius: 9,
    borderWidth: 2,
    borderColor: '#cdd3e2',
    alignItems: 'center',
    justifyContent: 'center',
  },
  radioSelected: { borderColor: colors.primary },
  radioDot: { width: 8, height: 8, borderRadius: 4, backgroundColor: colors.primary },
  name: { flexShrink: 1, fontSize: 15, color: colors.text },
  nameSelected: { color: colors.primaryDark, fontWeight: '600' },
  placeholder: { color: colors.muted },
});
