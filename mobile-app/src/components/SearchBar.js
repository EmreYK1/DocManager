import { StyleSheet, Text, View } from 'react-native';
import { colors, shared } from '../theme.js';
import AppButton from './AppButton.js';
import { Input } from './TextField.js';

// Kopfzeile der Dokumentenkarte mit Suche und Anzahl (wie .card-toolbar im Web-UI).
// `search` kommt aus useDocumentSearch.
export default function SearchBar({ search, countLabel }) {
  return (
    <View style={styles.toolbar}>
      <View style={styles.row}>
        <Input
          style={shared.flex}
          value={search.input}
          onChangeText={search.setInput}
          onSubmitEditing={search.submit}
          placeholder="Nach Wörtern im Text oder Dateinamen suchen…"
          accessibilityLabel="Dokumente durchsuchen"
          returnKeyType="search"
          autoCapitalize="none"
          autoCorrect={false}
          clearButtonMode="while-editing"
        />
        <AppButton title="Suchen" onPress={search.submit} />
      </View>
      <View style={styles.meta}>
        {search.active ? <AppButton small title="Suche zurücksetzen" onPress={search.reset} /> : <View />}
        {countLabel ? <Text style={[shared.hint, styles.count]}>{countLabel}</Text> : null}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  toolbar: { padding: 14, borderBottomWidth: 1, borderColor: colors.border },
  row: { flexDirection: 'row', gap: 8 },
  meta: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginTop: 10 },
  count: { textAlign: 'right' },
});
