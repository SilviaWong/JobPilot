import { ElMessage } from 'element-plus'

/**
 * 统一的剪贴板复制 Composable，替代散落在多个组件中的重复实现
 */
export function useClipboard() {
  const copy = async (text?: string | null, successMessage = '已复制到剪贴板') => {
    if (!text) return false
    try {
      await navigator.clipboard.writeText(text)
      ElMessage.success(successMessage)
      return true
    } catch (err) {
      console.error('Clipboard copy failed:', err)
      ElMessage.error('复制失败，请手动复制')
      return false
    }
  }

  return { copy }
}
