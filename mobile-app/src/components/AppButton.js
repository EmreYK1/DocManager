import { Pressable, StyleSheet, Text } from 'react-native';
import { colors } from '../theme.js';

// Buttons wie im Web-UI (webui/src/styles/buttons.css):
// primary = .btn-primary, default = .btn, danger = .btn-danger-ghost.
export default function AppButton({ title, onPress, variant = 'default', disabled = false, small = false, style }) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ disabled }}
      disabled={disabled}
      onPress={onPress}
      style={({ pressed }) => [
        styles.button,
        small && styles.small,
        variant === 'primary' && styles.primary,
        pressed && (variant === 'primary' ? styles.primaryPressed : variant === 'danger' ? styles.dangerPressed : styles.pressed),
        disabled && styles.disabled,
        style,
      ]}
    >
      <Text
        style={[
          styles.text,
          small && styles.textSmall,
          variant === 'primary' && styles.textPrimary,
          variant === 'danger' && styles.textDanger,
        ]}
      >
        {title}
      </Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  button: {
    paddingVertical: 10,
    paddingHorizontal: 16,
    borderRadius: 8,
    borderWidth: 1,
    borderColor: colors.border,
    backgroundColor: colors.surface,
    alignItems: 'center',
    justifyContent: 'center',
  },
  small: { paddingVertical: 5, paddingHorizontal: 11 },
  primary: {
    backgroundColor: colors.primary,
    borderColor: colors.primary,
    shadowColor: colors.primary,
    shadowOpacity: 0.3,
    shadowRadius: 6,
    shadowOffset: { width: 0, height: 2 },
    elevation: 3,
  },
  pressed: { backgroundColor: colors.bg, borderColor: '#cdd3e2' },
  primaryPressed: { backgroundColor: colors.primaryDark, borderColor: colors.primaryDark },
  dangerPressed: { backgroundColor: colors.dangerSoft, borderColor: '#f5c2c2' },
  disabled: { opacity: 0.5 },
  text: { fontSize: 15, fontWeight: '600', color: colors.text },
  textSmall: { fontSize: 13 },
  textPrimary: { color: '#fff' },
  textDanger: { color: colors.danger },
});
