import { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, Button, ScrollView, StyleSheet, Text, View } from 'react-native';
import { getDocument } from '../api/documentApi.js';
import { errorMessage } from '../api/errorMessages.js';
import { formatDate, formatSize, statusLabel, summaryHint } from '../utils/documentInfo.js';

// Metadaten, Status und KI-Zusammenfassung eines Dokuments (GET /documents/{id}).
export default function DocumentDetailScreen({ id, onBack }) {
  const [document, setDocument] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setDocument(await getDocument(id));
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    load();
  }, [load]);

  const hasSummary = Boolean(document?.summary && document.summary.trim());

  return (
    <View style={styles.flex}>
      <Button title="← Zurück zur Liste" onPress={onBack} />
      {loading && <ActivityIndicator size="large" style={styles.center} />}
      {error && (
        <View style={styles.center}>
          <Text style={styles.error}>{error}</Text>
          <Button title="Erneut versuchen" onPress={load} />
        </View>
      )}
      {document && (
        <ScrollView>
          <Text style={styles.title}>{document.filename}</Text>
          <Text style={styles.meta}>Status: {statusLabel(document.status)}</Text>
          <Text style={styles.meta}>Hochgeladen: {formatDate(document.uploadedAt)}</Text>
          <Text style={styles.meta}>Größe: {formatSize(document.sizeBytes)}</Text>
          <Text style={styles.meta}>Typ: {document.contentType}</Text>

          <Text style={styles.section}>Zusammenfassung</Text>
          <View style={styles.card}>
            <Text style={hasSummary ? styles.summary : styles.muted}>
              {hasSummary ? document.summary : summaryHint(document.status)}
            </Text>
          </View>
        </ScrollView>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  center: { marginTop: 32, alignItems: 'center' },
  error: { color: '#b00020', textAlign: 'center', marginBottom: 12 },
  title: { fontSize: 22, fontWeight: '700', marginTop: 12, marginBottom: 8 },
  meta: { fontSize: 15, color: '#333', marginBottom: 2 },
  section: { fontSize: 18, fontWeight: '600', marginTop: 20, marginBottom: 8 },
  card: { padding: 14, borderRadius: 8, backgroundColor: '#f5f5f5' },
  summary: { fontSize: 16, lineHeight: 22 },
  muted: { color: '#555' },
});

