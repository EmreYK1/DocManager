import { Pressable, StyleSheet, Text, View } from 'react-native';
import { colors } from '../theme.js';

// Farben wie .banner-error/-success/-info im Web-UI (webui/src/styles/banner.css).
const TONES = {
  danger: { backgroundColor: colors.dangerSoft, borderColor: '#f5c2c2', color: '#991b1b' },
  ok: { backgroundColor: colors.okSoft, borderColor: '#b7e4c7', color: '#14532d' },
  info: { backgroundColor: colors.infoSoft, borderColor: '#c7d7fb', color: '#1e3a8a' },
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
    borderRadius: 8,
    borderWidth: 1,
    marginBottom: 14,
  },
  text: { flex: 1, fontSize: 14, lineHeight: 20 },
  close: { fontSize: 16 },
});
