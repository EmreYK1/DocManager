import { Pressable, StyleSheet, Text, View } from 'react-native';
import { colors, radius } from '../theme.js';

// Farben wie .banner-error/-success/-info im Web-UI (webui/src/styles/banner.css).
const TONES = {
  danger: { backgroundColor: colors.dangerSoft, color: '#7d1a14' },
  ok: { backgroundColor: colors.okSoft, color: colors.text },
  info: { backgroundColor: colors.bg, color: colors.text },
};

// Hinweis- oder Fehlerbalken. Ohne message wird nichts angezeigt.
export default function Banner({ message, tone = 'danger', onClose }) {
  if (!message) return null;
  const { color, ...box } = TONES[tone] ?? TONES.info;
  return (
    <View accessibilityRole={tone === 'danger' ? 'alert' : undefined} style={[styles.banner, box]}>
      <Text style={[styles.text, { color }]}>{message}</Text>
      {onClose && (
        <Pressable accessibilityRole="button" accessibilityLabel="Hinweis schließen" onPress={onClose} hitSlop={10}>
          <Text style={[styles.close, { color }]}>✕</Text>
        </Pressable>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  banner: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 12,
    paddingVertical: 12,
    paddingHorizontal: 14,
    borderRadius: radius,
    marginBottom: 14,
  },
  text: { flex: 1, fontSize: 14, lineHeight: 20 },
  close: { fontSize: 16 },
});
