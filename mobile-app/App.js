import { StatusBar } from 'expo-status-bar';
import { useState } from 'react';
import { SafeAreaView, StyleSheet, Text } from 'react-native';
import DocumentDetailScreen from './src/screens/DocumentDetailScreen.js';
import DocumentListScreen from './src/screens/DocumentListScreen.js';

// Einfache Navigation ohne Zusatzpaket: entweder Liste oder Details eines Dokuments.
export default function App() {
  const [selectedId, setSelectedId] = useState(null);

  return (
    <SafeAreaView style={styles.container}>
      <Text style={styles.title}>DocManager</Text>
      {selectedId ? (
        <DocumentDetailScreen id={selectedId} onBack={() => setSelectedId(null)} />
      ) : (
        <DocumentListScreen onOpen={setSelectedId} />
      )}
      <StatusBar style="auto" />
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#fff', padding: 24 },
  title: { fontSize: 32, fontWeight: '700', marginTop: 24, marginBottom: 16 },
});
