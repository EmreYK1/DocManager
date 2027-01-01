import { Pressable, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { colors } from '../theme.js';

// Kopfleiste wie .topbar im Web-UI. Ein Tipp auf den Namen führt zur Übersicht.
export default function TopBar({ onHome }) {
  const insets = useSafeAreaInsets();
  return (
    <View style={[styles.bar, { paddingTop: insets.top }]}>
      <Pressable accessibilityRole="link" accessibilityLabel="Zur Übersicht" onPress={onHome} style={styles.brand}>
        <Text style={styles.title}>DocManager</Text>
      </Pressable>
    </View>
  );
}

const styles = StyleSheet.create({
  bar: {
    paddingHorizontal: 16,
    backgroundColor: colors.primary,
  },
  brand: { height: 50, justifyContent: 'center', alignSelf: 'flex-start' },
  title: { color: '#fff', fontSize: 18, fontWeight: '700' },
});
