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
          hitSlop={8}
          style={({ pressed }) => pressed && styles.pressed}
        >
          <Text style={styles.text}>#{tag}</Text>
        </Pressable>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  tags: { flexDirection: 'row', flexWrap: 'wrap', columnGap: 12, rowGap: 4, flexShrink: 1 },
  pressed: { opacity: 0.5 },
  text: { fontSize: 13, color: colors.muted },
});
