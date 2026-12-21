import { ActivityIndicator, StyleSheet, Text, View } from 'react-native';
import { colors } from '../theme.js';
import { statusInfo } from '../utils/documentInfo.js';

// Farben wie .badge-info/-ok/-warn/-danger im Web-UI (webui/src/styles/badge.css).
const TONES = {
  info: { backgroundColor: colors.infoSoft, color: colors.info },
  ok: { backgroundColor: colors.okSoft, color: colors.ok },
  warn: { backgroundColor: colors.warnSoft, color: colors.warn },
  danger: { backgroundColor: colors.dangerSoft, color: colors.danger },
};

// Status eines Dokuments als farbige Pille (entspricht StatusBadge im Web-UI).
export default function StatusBadge({ status }) {
  const info = statusInfo(status);
  const { backgroundColor, color } = TONES[info.tone] ?? TONES.info;
  return (
    <View style={[styles.badge, { backgroundColor }]}>
      {status === 'OCR_PENDING' && <ActivityIndicator size="small" color={color} style={styles.spinner} />}
      <Text style={[styles.text, { color }]}>{info.label}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  badge: {
    flexDirection: 'row',
    alignItems: 'center',
    alignSelf: 'flex-start',
    gap: 5,
    paddingVertical: 3,
    paddingHorizontal: 10,
    borderRadius: 999,
  },
  spinner: { transform: [{ scale: 0.7 }], marginVertical: -4 },
  text: { fontSize: 12, fontWeight: '600', letterSpacing: 0.2 },
});
