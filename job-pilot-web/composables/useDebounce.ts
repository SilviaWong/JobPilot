import { onScopeDispose } from 'vue'

/**
 * 自动在组件/作用域销毁时清理定时器的防抖 Composable
 */
export function useDebounceFn<T extends (...args: any[]) => any>(fn: T, delayMs = 300) {
  let timer: ReturnType<typeof setTimeout> | null = null

  const cancel = () => {
    if (timer) {
      clearTimeout(timer)
      timer = null
    }
  }

  const debounced = (...args: Parameters<T>) => {
    cancel()
    timer = setTimeout(() => {
      timer = null
      fn(...args)
    }, delayMs)
  }

  onScopeDispose(cancel)

  return { debounced, cancel }
}
