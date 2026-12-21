import { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { colors, shared } from '../theme.js';
import { NO_FOLDER, flattenFolderTree } from '../utils/folderTree.js';

function NavItem({ icon, label, active, depth = 0, onPress }) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ selected: active }}
      onPress={onPress}
      style={({ pressed }) => [
        styles.item,
        { paddingLeft: 12 + depth * 16 },
        active && styles.active,
        pressed && !active && styles.pressed,
      ]}
    >
      <Text style={styles.icon}>{icon}</Text>
      <Text numberOfLines={1} style={[styles.label, active && styles.labelActive]}>
        {label}
      </Text>
    </Pressable>
  );
}

// Ordnernavigation wie die Seitenleiste des Web-UI in der schmalen Ansicht (webui FolderTree + layout.css).
// value: null = alle, NO_FOLDER = ohne Ordner, sonst die Ordner-ID.
export default function FolderNav({ folders, value, onChange }) {
  const items = useMemo(() => flattenFolderTree(folders), [folders]);

  return (
    <View style={styles.nav}>
      <NavItem icon="🗂️" label="Alle Dokumente" active={!value} onPress={() => onChange(null)} />
      <NavItem icon="📄" label="Ohne Ordner" active={value === NO_FOLDER} onPress={() => onChange(NO_FOLDER)} />
      <Text style={[shared.overline, styles.title]}>Ordner</Text>
      {items.length === 0 ? (
        <Text style={[shared.hint, styles.empty]}>Noch keine Ordner.</Text>
      ) : (
        items.map(({ folder, depth }) => (
          <NavItem
            key={folder.id}
            icon={folder.children.length > 0 ? '📂' : '📁'}
            label={folder.name}
            depth={depth}
            active={value === folder.id}
            onPress={() => onChange(folder.id)}
          />
        ))
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  nav: {
    backgroundColor: colors.surface,
    borderBottomWidth: 1,
    borderColor: colors.border,
    paddingVertical: 14,
    paddingHorizontal: 12,
  },
  item: { flexDirection: 'row', alignItems: 'center', gap: 9, paddingVertical: 9, paddingRight: 12, borderRadius: 8 },
  active: { backgroundColor: colors.primarySoft },
  pressed: { backgroundColor: colors.bg },
  icon: { fontSize: 15 },
  label: { flexShrink: 1, fontSize: 15, color: colors.text },
  labelActive: { color: colors.primaryDark, fontWeight: '600' },
  title: { marginTop: 18, marginBottom: 6, marginHorizontal: 12 },
  empty: { marginHorizontal: 12 },
});
