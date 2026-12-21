import { Alert } from 'react-native';
import { errorMessage } from '../api/errorMessages.js';

// Nativer Bestätigungsdialog (entspricht ConfirmDialog im Web-UI).
function confirmAction({ title, message, onConfirm }) {
  Alert.alert(title, message, [
    { text: 'Abbrechen', style: 'cancel' },
    { text: 'Löschen', style: 'destructive', onPress: onConfirm },
  ]);
}

// Fragt nach und führt die Aktion aus. Schlägt sie fehl, erscheint eine verständliche Meldung.
export function confirmAndRun({ title, message, action, onDone }) {
  confirmAction({
    title,
    message,
    onConfirm: async () => {
      try {
        await action();
        onDone?.();
      } catch (err) {
        Alert.alert('Fehler', errorMessage(err));
      }
    },
  });
}
