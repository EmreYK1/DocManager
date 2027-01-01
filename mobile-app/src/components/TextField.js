import { useState } from 'react';
import { StyleSheet, Text, TextInput, View } from 'react-native';
import { colors, radius, shared } from '../theme.js';

export function FieldError({ message }) {
  if (!message) return null;
  return (
    <Text accessibilityRole="alert" style={styles.error}>
      {message}
    </Text>
  );
}

// Eingabefeld wie im Web-UI (webui/src/styles/forms.css), mit Fokusrahmen in der Primärfarbe.
export function Input({ style, invalid = false, multiline = false, ...props }) {
  const [focused, setFocused] = useState(false);
  return (
    <TextInput
      placeholderTextColor={colors.muted}
      multiline={multiline}
      onFocus={() => setFocused(true)}
      onBlur={() => setFocused(false)}
      style={[
        styles.input,
        multiline && styles.multiline,
        focused && styles.focused,
        invalid && styles.invalid,
        style,
      ]}
      {...props}
    />
  );
}

// Beschriftetes Eingabefeld mit Fehlermeldung. `field` kommt aus useTextField.
export default function TextField({ label, field, multiline = false, ...inputProps }) {
  return (
    <View style={styles.field}>
      <Text style={shared.label}>{label}</Text>
      <Input
        value={field.value}
        onChangeText={field.onChangeText}
        multiline={multiline}
        invalid={Boolean(field.visibleError)}
        accessibilityLabel={label}
        {...inputProps}
      />
      <FieldError message={field.visibleError} />
    </View>
  );
}

const styles = StyleSheet.create({
  field: { marginBottom: 14 },
  input: {
    borderWidth: 1,
    borderColor: colors.borderStrong,
    borderRadius: radius,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 16,
    color: colors.text,
    backgroundColor: colors.surface,
  },
  multiline: { minHeight: 90, textAlignVertical: 'top' },
  focused: { borderColor: colors.primary },
  invalid: { borderColor: colors.danger },
  error: { color: colors.danger, fontSize: 13, marginTop: 5 },
});
