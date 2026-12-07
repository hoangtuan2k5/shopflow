export const CART_STORAGE_KEY = 'shopflow.cart.v1'
export const CART_MAX_BYTES = 64 * 1024
export const CART_MAX_QUANTITY = 2_147_483_647

export interface CartEntry {
  key: string
  productId: number
  sizeId: number | null
  quantity: number
}

export function cartLineKey(productId: number, sizeId: number | null = null): string {
  return sizeId === null ? String(productId) : `${productId}:${sizeId}`
}

export function validId(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value > 0
}

export function validQuantity(value: unknown): value is number {
  return typeof value === 'number' && Number.isInteger(value) && value > 0 && value <= CART_MAX_QUANTITY
}

export function parseSavedCart(raw: string | null): Record<string, CartEntry> {
  if (raw === null) return {}
  if (new TextEncoder().encode(raw).length > CART_MAX_BYTES) {
    throw new Error('Oversized cart')
  }
  const saved: unknown = JSON.parse(raw)
  if (
    !saved ||
    typeof saved !== 'object' ||
    !('version' in saved) ||
    saved.version !== 1 ||
    !('items' in saved) ||
    !Array.isArray(saved.items)
  ) {
    throw new Error('Invalid cart')
  }

  const restored: Record<string, CartEntry> = {}
  for (const item of saved.items) {
    if (!item || typeof item !== 'object') {
      throw new Error('Invalid cart item')
    }
    const candidate = item as { productId?: unknown; sizeId?: unknown; quantity?: unknown }
    const hasSize = candidate.sizeId !== undefined && candidate.sizeId !== null
    if (
      !validId(candidate.productId) ||
      !validQuantity(candidate.quantity) ||
      (hasSize && !validId(candidate.sizeId))
    ) {
      throw new Error('Invalid cart item')
    }
    const sizeId = hasSize ? (candidate.sizeId as number) : null
    const key = cartLineKey(candidate.productId, sizeId)
    if (key in restored) {
      throw new Error('Invalid cart item')
    }
    restored[key] = {
      key,
      productId: candidate.productId,
      sizeId,
      quantity: candidate.quantity,
    }
  }
  return restored
}

export function serializeCart(entries: Record<string, CartEntry>): string {
  const raw = JSON.stringify({
    version: 1,
    items: Object.values(entries).map((entry) => ({
      productId: entry.productId,
      ...(entry.sizeId !== null ? { sizeId: entry.sizeId } : {}),
      quantity: entry.quantity,
    })),
  })
  if (new TextEncoder().encode(raw).length > CART_MAX_BYTES) {
    throw new Error('Oversized cart')
  }
  return raw
}
