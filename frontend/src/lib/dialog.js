// Our own confirm / alert boxes (glass panel), instead of the browser's grey window.confirm().
// Shown by <AppDialog /> in App.vue. Usage: if (await confirmDialog({ title, message })) { ... }
import { reactive } from 'vue'

export const dialog = reactive({
  open: false,
  title: '',
  message: '',
  confirmLabel: 'OK',
  cancelLabel: null,
  danger: false,
  resolve: null
})

function show(options) {
  return new Promise((resolve) => {
    Object.assign(dialog, { confirmLabel: 'OK', cancelLabel: null, danger: false, message: '' }, options, { open: true, resolve })
  })
}

export const confirmDialog = ({ title, message = '', confirmLabel = 'Confirm', danger = false }) =>
  show({ title, message, confirmLabel, cancelLabel: 'Cancel', danger })

export const alertDialog = ({ title, message = '' }) => show({ title, message })

export function closeDialog(result) {
  const resolve = dialog.resolve
  dialog.open = false
  dialog.resolve = null
  resolve?.(result)
}
