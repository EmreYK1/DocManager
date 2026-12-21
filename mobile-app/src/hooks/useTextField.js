import { useState } from 'react'
import { requireText } from '../utils/validators.js'

// Zustand eines Textfelds: Wert, Prüfergebnis und ob der Fehler schon angezeigt werden soll
// (erst nach der ersten Eingabe oder einem Absendeversuch, damit ein frisches Formular nicht sofort rot ist).
export function useTextField(fieldName, initialValue = '', validate = requireText) {
  const [value, setValue] = useState(initialValue)
  const [touched, setTouched] = useState(false)
  const error = validate(value, fieldName)

  return {
    value,
    error,
    visibleError: touched ? error : null,
    onChangeText: (next) => {
      setValue(next)
      setTouched(true)
    },
    touch: () => setTouched(true),
    reset: () => {
      setValue(initialValue)
      setTouched(false)
    },
  }
}
