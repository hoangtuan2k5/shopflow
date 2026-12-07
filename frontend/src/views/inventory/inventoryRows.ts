import type { InventoryItem, SupplierReceivingResponse } from '@/api'

export interface InventoryRowIdentity {
  productId: number
  sizeId?: number | null
}

/** Builds a unique list key for an inventory row, distinguishing size variants. */
export function inventoryRowKey(item: InventoryRowIdentity): string {
  return `${item.productId}:${item.sizeId ?? 'unsized'}`
}

/** Checks whether two inventory payloads refer to the same product and size row. */
export function isSameInventoryRow(a: InventoryRowIdentity, b: InventoryRowIdentity): boolean {
  return a.productId === b.productId && (a.sizeId ?? null) === (b.sizeId ?? null)
}

/** Formats a product name with its optional size label for dialogs and status messages. */
export function formatInventoryItemName(
  item: { productName: string; sizeLabel?: string | null } | null | undefined,
): string {
  if (!item) return ''
  return item.sizeLabel ? `${item.productName} (${item.sizeLabel})` : item.productName
}

/** Updates only the matching (productId, sizeId) row after a stock adjustment. */
export function applyAdjustmentToInventory(
  items: InventoryItem[] | undefined,
  updated: InventoryItem,
): InventoryItem[] | undefined {
  return items?.map((item) => (isSameInventoryRow(item, updated) ? updated : item))
}

/** Updates only the matching (productId, sizeId) row after a supplier receiving. */
export function applyReceivingToInventory(
  items: InventoryItem[] | undefined,
  received: SupplierReceivingResponse,
): InventoryItem[] | undefined {
  return items?.map((item) =>
    isSameInventoryRow(item, received)
      ? {
          ...item,
          onHandStock: received.onHandStock,
          reservedStock: received.reservedStock,
          availableStock: received.availableStock,
          lowStock:
            item.lowStockThreshold !== null && received.availableStock <= item.lowStockThreshold,
        }
      : item,
  )
}

/** Applies a product-level low-stock threshold update across all size rows of that product. */
export function applyThresholdToInventory(
  items: InventoryItem[] | undefined,
  updated: InventoryItem,
): InventoryItem[] | undefined {
  return items?.map((item) =>
    item.productId === updated.productId
      ? {
          ...item,
          lowStockThreshold: updated.lowStockThreshold,
          lowStock:
            updated.lowStockThreshold !== null &&
            item.availableStock <= updated.lowStockThreshold,
        }
      : item,
  )
}
