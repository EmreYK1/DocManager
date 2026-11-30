import { StatusBar } from 'expo-status-bar';
import { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, Button, FlatList, SafeAreaView, StyleSheet, Text, View } from 'react-native';
import { getDocuments } from './src/api/documentApi.js';
import { errorMessage } from './src/api/errorMessages.js';

// Startbildschirm: lädt die Dokumente vom REST-Server (GET /documents).
export default function App() {
  const [documents, setDocuments] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setDocuments(await getDocuments());
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <SafeAreaView style={styles.container}>
      <Text style={styles.title}>DocManager</Text>
      {loading && <ActivityIndicator size="large" style={styles.center} />}
      {error && (
        <View style={styles.center}>
          <Text style={styles.error}>{error}</Text>
          <Button title="Erneut versuchen" onPress={load} />
        </View>
      )}
      {!loading && !error && documents && (
        <FlatList
          data={documents}
          keyExtractor={(doc) => doc.id}
          ListEmptyComponent={<Text style={styles.muted}>Noch keine Dokumente vorhanden.</Text>}
          renderItem={({ item }) => (
            <View style={styles.row}>
              <Text style={styles.filename}>{item.filename}</Text>
              <Text style={styles.muted}>{item.status}</Text>
            </View>
          )}
        />
      )}
      <StatusBar style="auto" />
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#fff', padding: 24 },
  title: { fontSize: 32, fontWeight: '700', marginTop: 24, marginBottom: 16 },
  center: { marginTop: 32, alignItems: 'center' },
  error: { color: '#b00020', textAlign: 'center', marginBottom: 12 },
  row: { paddingVertical: 12, borderBottomWidth: StyleSheet.hairlineWidth, borderColor: '#ccc' },
  filename: { fontSize: 16 },
  muted: { color: '#555' },
});
