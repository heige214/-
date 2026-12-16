import { ref } from 'vue'

const text = ref('')
const isError = ref(false)
let timer: ReturnType<typeof setTimeout> | undefined

export function toast(message: string, error = false) {
  text.value = message
  isError.value = error
  if (timer) clearTimeout(timer)
  timer = setTimeout(() => { text.value = '' }, 2400)
}

export function useToast() {
  return { text, isError, toast }
}
