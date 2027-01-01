import { StatusBar } from 'expo-status-bar';
import { useEffect, useState } from 'react';
import { BackHandler, StyleSheet, View } from 'react-native';
import { SafeAreaProvider, SafeAreaView } from 'react-native-safe-area-context';
import TopBar from './src/components/TopBar.js';
import DocumentDetailScreen from './src/screens/DocumentDetailScreen.js';
import DocumentListScreen from './src/screens/DocumentListScreen.js';
import { colors } from './src/theme.js';

// Einfache Navigation ohne Zusatzpaket: Übersicht oder Details eines Dokuments.
// Die Übersicht bleibt im Hintergrund erhalten, damit Suche und Ordnerauswahl beim Zurückkehren noch da sind.
export default function App() {
  const [selectedId, setSelectedId] = useState(null);

  // Android-Zurück-Taste führt von den Details zurück zur Übersicht.
  useEffect(() => {
    if (!selectedId) return undefined;
    const subscription = BackHandler.addEventListener('hardwareBackPress', () => {
      setSelectedId(null);
      return true;
    });
    return () => subscription.remove();
  }, [selectedId]);

  const backToList = () => setSelectedId(null);

  return (
    <SafeAreaProvider>
      <StatusBar style="light" />
      <TopBar onHome={backToList} />
      {/* Oben übernimmt die Kopfleiste den Abstand zur Statusleiste, hier nur noch unten und seitlich. */}
      <SafeAreaView edges={['bottom', 'left', 'right']} style={styles.page}>
        <View style={[styles.page, selectedId && styles.hidden]}>
          <DocumentListScreen visible={!selectedId} onOpen={setSelectedId} />
        </View>
        {selectedId && <DocumentDetailScreen id={selectedId} onBack={backToList} onDeleted={backToList} />}
      </SafeAreaView>
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  page: { flex: 1, backgroundColor: colors.surface },
  hidden: { display: 'none' },
});
