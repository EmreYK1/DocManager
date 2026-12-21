import { StyleSheet } from 'react-native';

// Farben wie im Web-UI (webui/src/styles/base.css, :root).
export const colors = {
  bg: '#f4f6fb',
  surface: '#ffffff',
  border: '#e3e7f0',
  text: '#1c2333',
  muted: '#6b7489',
  primary: '#4f46e5',
  primaryDark: '#4338ca',
  primarySoft: '#eef0ff',
  danger: '#dc2626',
  dangerSoft: '#fef0f0',
  ok: '#16a34a',
  okSoft: '#e8f8ee',
  warn: '#b45309',
  warnSoft: '#fff4e0',
  info: '#2563eb',
  infoSoft: '#e8f0ff',
  headerFrom: '#4338ca',
  headerTo: '#6d5dfc',
};

export const radius = 12;

// Weicher Schatten wie --shadow im Web-UI.
export const shadow = {
  shadowColor: '#141e3c',
  shadowOpacity: 0.08,
  shadowRadius: 8,
  shadowOffset: { width: 0, height: 3 },
  elevation: 2,
};

// Styles, die mehrere Bildschirme gleich verwenden (Namen wie die CSS-Klassen im Web-UI).
export const shared = StyleSheet.create({
  flex: { flex: 1 },
  card: {
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: radius,
    ...shadow,
  },
  cardPadded: { paddingVertical: 18, paddingHorizontal: 20 },
  h1: { fontSize: 24, fontWeight: '700', letterSpacing: -0.2, color: colors.text },
  sectionTitle: { fontSize: 18, fontWeight: '700', marginTop: 28, marginBottom: 10, color: colors.text },
  subsectionTitle: { fontSize: 16, fontWeight: '700', marginTop: 20, marginBottom: 10, color: colors.text },
  label: { fontSize: 13, fontWeight: '600', marginBottom: 6, color: colors.text },
  overline: { fontSize: 11, fontWeight: '700', textTransform: 'uppercase', letterSpacing: 0.8, color: colors.muted },
  text: { color: colors.text, fontSize: 15 },
  muted: { color: colors.muted, fontSize: 15, lineHeight: 22 },
  small: { fontSize: 13 },
  hint: { color: colors.muted, fontSize: 13, lineHeight: 19 },
  link: { color: colors.primary, fontSize: 15 },
  toolbar: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
  loader: { marginVertical: 32 },
});
