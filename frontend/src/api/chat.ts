import { z } from 'zod'
import { request } from './httpClient'
import { validateProductPrice } from './validateProductPrice'

export interface ChatMessage {
  role: 'user' | 'assistant'
  content: string
}
export interface ChatRequest {
  question: string
  history: ChatMessage[]
  shownProductIds?: number[]
}

const responseSchema = z.object({
  reply: z.string().trim().min(1).max(4000),
  products: z
    .array(
      z.object({
        id: z.number().int().positive(),
        name: z.string().min(1),
        price: z.number().int().nonnegative(),
        stockStatus: z.enum(['IN_STOCK', 'OUT_OF_STOCK']),
        imageUrl: z.string().nullable(),
      }),
    )
    .max(3),
})

/** Read JSON lines: `delta` lines carry reply text, the last line is the complete response. */
export async function sendChatMessage(
  data: ChatRequest,
  onDelta: (text: string) => void,
  conversationId?: string,
) {
  const headers: Record<string, string> = { Accept: 'application/x-ndjson, application/json' }
  if (conversationId) headers['X-Chat-Conversation-Id'] = conversationId
  const stream = await request<ReadableStream<Uint8Array>>({
    method: 'POST',
    url: '/chat/messages',
    data,
    timeout: 50_000,
    adapter: 'fetch',
    responseType: 'stream',
    headers,
  })
  const reader = stream.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  let response: unknown
  for (let done = false; !done; ) {
    const chunk = await reader.read()
    done = chunk.done
    buffer += decoder.decode(chunk.value, { stream: !done })
    const lines = buffer.split('\n')
    buffer = done ? '' : lines.pop()!
    for (const line of lines) {
      if (!line.trim()) continue
      const message = JSON.parse(line)
      if (typeof message.delta === 'string') onDelta(message.delta)
      else response = message
    }
  }
  const parsed = responseSchema.safeParse(response)
  if (!parsed.success) throw new TypeError('Invalid product assistant response')
  return { ...parsed.data, products: parsed.data.products.map(validateProductPrice) }
}
