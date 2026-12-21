import { KeyboardAvoidingView, Modal, Platform, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { colors } from '../theme.js';
import Banner from './Banner.js';

// Dialog wie .modal im Web-UI: abgedunkelter Hintergrund, weiße Karte in der Mitte.
// Während `busy` lässt er sich nicht schließen.
export default function FormModal({ title, onClose, busy = false, error, children }) {
  const close = () => {
    if (!busy) onClose();
  };

  return (
    <Modal visible transparent animationType="fade" onRequestClose={close}>
      <KeyboardAvoidingView style={styles.backdrop} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
        <View style={styles.modal}>
          <View style={styles.header}>
            <Text style={styles.title}>{title}</Text>
            <Pressable
              accessibilityRole="button"
              accessibilityLabel="Dialog schließen"
              onPress={close}
              disabled={busy}
              hitSlop={10}
              style={({ pressed }) => [styles.close, pressed && styles.closePressed]}
            >
              <Text style={[styles.closeText, busy && styles.disabled]}>✕</Text>
            </Pressable>
          </View>
          <ScrollView keyboardShouldPersistTaps="handled" contentContainerStyle={styles.body}>
            <Banner message={error} />
            {children}
          </ScrollView>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

// Buttonzeile am Ende eines Formulars, rechtsbündig (wie .form-actions im Web-UI).
export function FormActions({ children }) {
  return <View style={styles.actions}>{children}</View>;
}

const styles = StyleSheet.create({
  backdrop: { flex: 1, backgroundColor: 'rgba(20,25,45,0.5)', justifyContent: 'center', padding: 16 },
  modal: {
    maxHeight: '90%',
    backgroundColor: colors.surface,
    borderRadius: 16,
    shadowColor: '#0a0f28',
    shadowOpacity: 0.35,
    shadowRadius: 30,
    shadowOffset: { width: 0, height: 20 },
    elevation: 12,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 22,
    paddingTop: 20,
    paddingBottom: 6,
  },
  title: { fontSize: 19, fontWeight: '700', color: colors.text },
  close: { paddingVertical: 4, paddingHorizontal: 8, borderRadius: 6 },
  closePressed: { backgroundColor: colors.bg },
  closeText: { fontSize: 17, color: colors.muted },
  disabled: { opacity: 0.4 },
  body: { paddingHorizontal: 22, paddingTop: 12, paddingBottom: 22 },
  actions: { flexDirection: 'row', justifyContent: 'flex-end', gap: 10, marginTop: 6 },
});
