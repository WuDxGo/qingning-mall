import { reactive } from 'vue'

export type ToastType = 'info' | 'success' | 'error'

export interface ToastItem {
  id: number
  text: string
  type: ToastType
}

const state = reactive({ toasts: [] as ToastItem[] })
let seq = 0

export function useToasts() {
  return state
}

export function toast(text: string, type: ToastType = 'info') {
  const id = ++seq
  state.toasts.push({ id, text, type })
  window.setTimeout(() => dismissToast(id), 2800)
}

export function dismissToast(id: number) {
  const index = state.toasts.findIndex(item => item.id === id)
  if (index >= 0) state.toasts.splice(index, 1)
}

export function toastSuccess(text: string) {
  toast(text, 'success')
}

export function toastError(text: string) {
  toast(text, 'error')
}
