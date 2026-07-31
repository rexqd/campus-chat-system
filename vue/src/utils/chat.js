import { API_BASE_URL, WS_BASE_URL } from './config'

export function plainText(content) {
  return (content || '')
    .toString()
    .replace(/<[^>]*>/g, '')
    .replace(/&nbsp;/gi, ' ')
    .replace(/&lt;/gi, '<')
    .replace(/&gt;/gi, '>')
    .replace(/&amp;/gi, '&')
}

export function normalizeStoredFileUrl(value) {
  const raw = (value || '').toString().trim()
  if (raw.includes('/files/') && !raw.includes('/files/public/')) {
    return `${API_BASE_URL}/files/public/${raw.substring(raw.lastIndexOf('/files/') + 7)}`
  }
  return raw
}

export function downloadBlob(blob, fileName) {
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  link.style.display = 'none'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}

export async function createAuthenticatedWebSocket(request, endpoint) {
  const response = await request.post('/ws/ticket')
  if (!response || response.code !== '0' || !response.data) {
    throw new Error((response && response.msg) || '无法获取聊天连接票据')
  }
  return new WebSocket(`${WS_BASE_URL}/${endpoint}/${encodeURIComponent(response.data)}`)
}
