import { StyleSheet } from 'react-native';

// Farben wie im Web-UI (webui/src/styles/base.css, :root).
// Weiß und Dunkelblau: Blau trägt die Kopfzeile, die Buttons, die Links und die Auswahl.
export const colors = {
  surface: '#ffffff',
  bg: '#f3f5f7',
  border: '#d5dbe3',
  borderStrong: '#9aa5b4',
  text: '#0b0c0c',
  muted: '#576273',
  primary: '#003a69',
  primaryDark: '#00284a',
  ok: '#22693f',
  okSoft: '#edf6f0',
  warn: '#8a4b08',
  danger: '#b3261e',
  dangerSoft: '#fbeceb',
};

export const radius = 4;

// Styles, die mehrere Bildschirme gleich verwenden (Namen wie die CSS-Klassen im Web-UI).
export const shared = StyleSheet.create({
  flex: { flex: 1 },
  // Weiße Fläche für Liste und Dokumentdetails (wie .panel im Web-UI)
  panel: { backgroundColor: colors.surface, borderWidth: 1, borderColor: colors.border, borderRadius: radius },
  h1: { fontSize: 23, fontWeight: '700', color: colors.text },
  sectionTitle: {
    fontSize: 17,
    fontWeight: '600',
    marginTop: 24,
    marginBottom: 10,
    paddingTop: 18,
    borderTopWidth: 1,
    borderColor: colors.border,
    color: colors.text,
  },
  subsectionTitle: { fontSize: 15, fontWeight: '600', marginTop: 20, marginBottom: 10, color: colors.text },
  label: { fontSize: 13, fontWeight: '600', marginBottom: 6, color: colors.text },
  text: { color: colors.text, fontSize: 15 },
  muted: { color: colors.muted, fontSize: 15, lineHeight: 22 },
  small: { fontSize: 13 },
  hint: { color: colors.muted, fontSize: 13, lineHeight: 19 },
  link: { color: colors.primary, fontSize: 15 },
  toolbar: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
  loader: { marginVertical: 32 },
});
