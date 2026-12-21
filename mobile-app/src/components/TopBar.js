import { LinearGradient } from 'expo-linear-gradient';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Svg, { Path } from 'react-native-svg';
import { colors } from '../theme.js';

// Dokument-Symbol wie im Logo des Web-UI (webui/src/layout/Layout.jsx).
function DocumentIcon() {
  return (
    <Svg width={20} height={20} viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth={2} strokeLinecap="round" strokeLinejoin="round">
      <Path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z" />
      <Path d="M14 3v5h5M9 13h6M9 17h6" />
    </Svg>
  );
}

// Kopfleiste mit Farbverlauf und Logo wie .topbar im Web-UI. Ein Tipp auf das Logo führt zur Übersicht.
export default function TopBar({ onHome }) {
  const insets = useSafeAreaInsets();
  return (
    <LinearGradient
      colors={[colors.headerFrom, colors.headerTo]}
      start={{ x: 0, y: 0 }}
      end={{ x: 1, y: 0 }}
      style={[styles.bar, { paddingTop: insets.top }]}
    >
      <Pressable accessibilityRole="link" accessibilityLabel="Zur Übersicht" onPress={onHome} style={styles.brand}>
        <View style={styles.mark}>
          <DocumentIcon />
        </View>
        <Text style={styles.title}>DocManager</Text>
      </Pressable>
    </LinearGradient>
  );
}

const styles = StyleSheet.create({
  bar: {
    paddingHorizontal: 20,
    shadowColor: colors.primaryDark,
    shadowOpacity: 0.3,
    shadowRadius: 10,
    shadowOffset: { width: 0, height: 2 },
    elevation: 4,
  },
  brand: { flexDirection: 'row', alignItems: 'center', gap: 10, height: 60, alignSelf: 'flex-start' },
  mark: {
    width: 34,
    height: 34,
    borderRadius: 9,
    backgroundColor: 'rgba(255,255,255,0.18)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  title: { color: '#fff', fontSize: 19, fontWeight: '700', letterSpacing: -0.2 },
});
