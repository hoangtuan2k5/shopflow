import { httpClient, request } from './httpClient'

export interface ChatConversationSummary {
  id: string
  userId: number | null
  username: string | null
  displayName: string | null
  messageCount: number
  lastQuestion: string
  lastReplyPreview: string
  hasError: boolean
  createdAt: string
  updatedAt: string
}

export interface ChatConversationPage {
  items: ChatConversationSummary[]
  total: number
  limit: number
  offset: number
}

export interface ChatHistoryMessage {
  id: number
  role: 'user' | 'assistant'
  content: string
  replySource: 'USER' | 'RULE' | 'AI' | 'NO_MATCH' | 'ERROR'
  productIds: number[]
  status: 'COMPLETED' | 'FAILED'
  errorCode: string | null
  createdAt: string
}

export interface ChatConversationDetail {
  id: string
  userId: number | null
  username: string | null
  displayName: string | null
  createdAt: string
  updatedAt: string
  messages: ChatHistoryMessage[]
}

export type ChatExportFormat = 'md' | 'csv' | 'json'

export function getChatConversations(params: {
  q?: string
  limit?: number
  offset?: number
  signal?: AbortSignal
}) {
  return request<ChatConversationPage>({
    method: 'GET',
    url: '/chat-history',
    params: {
      q: params.q ?? '',
      limit: params.limit ?? 30,
      offset: params.offset ?? 0,
    },
    signal: params.signal,
  })
}

export function getChatConversationDetail(conversationId: string, signal?: AbortSignal) {
  return request<ChatConversationDetail>({
    method: 'GET',
    url: `/chat-history/${encodeURIComponent(conversationId)}`,
    signal,
  })
}

export async function downloadChatHistoryExport(format: ChatExportFormat, conversationId?: string) {
  const response = await httpClient.request<Blob>({
    method: 'GET',
    url: '/chat-history/export',
    params: {
      format,
      ...(conversationId ? { conversationId } : {}),
    },
    responseType: 'blob',
  })
  const disposition = String(response.headers['content-disposition'] ?? '')
  const match = disposition.match(/filename="?([^";]+)"?/i)
  const filename = match?.[1] ?? `shopflow-chat-history.${format}`
  const url = URL.createObjectURL(response.data)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = filename
  document.body.appendChild(anchor)
  anchor.click()
  anchor.remove()
  URL.revokeObjectURL(url)
}
