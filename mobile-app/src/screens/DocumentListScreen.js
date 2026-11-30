import { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, Button, FlatList, Pressable, StyleSheet, Text, View } from 'react-native';
import { getDocuments } from '../api/documentApi.js';
import { errorMessage } from '../api/errorMessages.js';
import { formatDate, statusLabel } from '../utils/documentInfo.js';

// Liste aller Dokumente mit Pull-to-Refresh. Ein Tipp öffnet die Details.
export default function DocumentListScreen({ onOpen }) {
  const [documents, setDocuments] = useState(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState(null);

  const load = useCallback(async (isRefresh = false) => {
    isRefresh ? setRefreshing(true) : setLoading(true);
    setError(null);
    try {
      setDocuments(await getDocuments());
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) {
    return <ActivityIndicator size="large" style={styles.center} />;
  }

  if (error && !documents) {
    return (
      <View style={styles.center}>
        <Text style={styles.error}>{error}</Text>
        <Button title="Erneut versuchen" onPress={() => load()} />
      </View>
    );
  }

  return (
    <View style={styles.flex}>
      {error && <Text style={styles.error}>{error}</Text>}
      <FlatList
        data={documents ?? []}
        keyExtractor={(doc) => doc.id}
        refreshing={refreshing}
        onRefresh={() => load(true)}
        ListEmptyComponent={<Text style={styles.muted}>Noch keine Dokumente vorhanden.</Text>}
        renderItem={({ item }) => (
          <Pressable style={({ pressed }) => [styles.row, pressed && styles.pressed]} onPress={() => onOpen(item.id)}>
            <Text style={styles.filename}>{item.filename}</Text>
            <Text style={styles.muted}>
              {statusLabel(item.status)} · {formatDate(item.uploadedAt)}
            </Text>
          </Pressable>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  center: { marginTop: 32, alignItems: 'center' },
  error: { color: '#b00020', textAlign: 'center', marginBottom: 12 },
  row: { paddingVertical: 14, borderBottomWidth: StyleSheet.hairlineWidth, borderColor: '#ccc' },
  pressed: { backgroundColor: '#f0f0f0' },
  filename: { fontSize: 16, marginBottom: 2 },
  muted: { color: '#555' },
});

