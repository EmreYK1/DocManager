import { ActivityIndicator, StyleSheet, Text, View } from 'react-native';
import { colors, shared } from '../theme.js';

// Leer-Zustand wie .empty im Web-UI: zentriert, Titel und Hinweis.
function Message({ title, hint }) {
  return (
    <View style={styles.empty}>
      <Text style={styles.title}>{title}</Text>
      {hint && <Text style={[shared.hint, styles.hint]}>{hint}</Text>}
    </View>
  );
}

// Was die Dokumentenkarte zeigt, wenn keine Dokumente in der Liste stehen (Texte wie im Web-UI).
export default function DocumentListEmpty({ search, loading, hasAnyDocument, tag }) {
  if (search.active) {
    if (!search.ready) return search.error ? null : <Message title="Suche läuft…" />;
    return (
      <Message
        title={`Keine Treffer für ${search.query}`}
        hint="Prüfe die Schreibweise oder versuche ein anderes Wort. Neue Dokumente sind erst durchsuchbar, wenn ihr Text erkannt wurde."
      />
    );
  }
  if (loading) return <ActivityIndicator size="large" color={colors.primary} style={shared.loader} />;
  if (hasAnyDocument === null) return null;
  if (hasAnyDocument && tag) return <Message title={`Hier gibt es kein Dokument mit dem Tag „${tag}“.`} />;
  if (hasAnyDocument) return <Message title="In diesem Ordner liegen noch keine Dokumente." />;
  return <Message title="Noch keine Dokumente." hint="Lade dein erstes PDF über „PDF hochladen“ hoch, um loszulegen." />;
}

const styles = StyleSheet.create({
  empty: { paddingVertical: 36, paddingHorizontal: 16, alignItems: 'center' },
  title: { fontSize: 15, fontWeight: '600', color: colors.text, textAlign: 'center' },
  hint: { marginTop: 6, textAlign: 'center', maxWidth: 320 },
});
