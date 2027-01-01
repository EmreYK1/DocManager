import { ActivityIndicator, StyleSheet, Text, View } from 'react-native';
import { colors } from '../theme.js';
import { statusInfo } from '../utils/documentInfo.js';

// Status eines Dokuments als einfacher Text (wie .badge im Web-UI).
// Farbe nur, wenn etwas läuft oder schiefging.
const COLORS = { warn: colors.warn, danger: colors.danger };

export default function StatusBadge({ status }) {
  const info = statusInfo(status);
  const color = COLORS[info.tone] ?? colors.text;
  return (
    <View style={styles.badge}>
      {status === 'OCR_PENDING' && <ActivityIndicator size="small" color={color} style={styles.spinner} />}
      <Text style={[styles.text, { color }]}>{info.label}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  badge: { flexDirection: 'row', alignItems: 'center', alignSelf: 'flex-start', gap: 7 },
  spinner: { transform: [{ scale: 0.6 }], margin: -5 },
  text: { fontSize: 14 },
});
