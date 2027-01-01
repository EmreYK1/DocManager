import { Pressable, StyleSheet, Text, View } from 'react-native';
import { colors } from '../theme.js';

// Tags eines Dokuments. Mit `onPress` lassen sie sich antippen, z. B. zum Filtern.
export default function TagList({ tags, onPress }) {
  if (!tags?.length) return null;
  return (
    <View style={styles.tags}>
      {tags.map((tag) => (
        <Pressable
          key={tag}
          accessibilityRole={onPress ? 'button' : 'text'}
          disabled={!onPress}
          onPress={() => onPress(tag)}
          hitSlop={4}
          style={({ pressed }) => [styles.tag, pressed && styles.pressed]}
        >
          <Text style={styles.text}>#{tag}</Text>
        </Pressable>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  tags: { flexDirection: 'row', flexWrap: 'wrap', gap: 6 },
  tag: {
    paddingVertical: 2,
    paddingHorizontal: 9,
    borderRadius: 999,
    borderWidth: 1,
    borderColor: colors.border,
    backgroundColor: colors.bg,
  },
  pressed: { borderColor: colors.primary },
  text: { fontSize: 12, fontWeight: '600', color: colors.text },
});
