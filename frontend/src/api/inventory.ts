import { request } from './httpClient'

export interface InventoryItem {
  productId: number
  sizeId?: number | null
  sizeLabel?: string | null
  productName: string
  onHandStock: number
  reservedStock: number
  availableStock: number
  lowStockThreshold: number | null
  lowStock: boolean
}

export interface StockAdjustmentRequest {
  delta: number
  reason: string
  sizeId?: number | null
}

export interface LowStockThresholdRequest {
  lowStockThreshold: number | null
}

export interface InventoryErrorDetails {
  message: string
  status: number
  fieldErrors: Record<string, string>
}

export function getInventory() {
  return request<InventoryItem[]>({
    method: 'GET',
    url: '/inventory',
  })
}

export function adjustStock(productId: number, adjustment: StockAdjustmentRequest) {
  const { sizeId, ...rest } = adjustment
  return request<InventoryItem>({
    method: 'POST',
    url: `/inventory/${productId}/adjustments`,
    data: sizeId != null ? { ...rest, sizeId } : rest,
  })
}

export function updateLowStockThreshold(productId: number, threshold: LowStockThresholdRequest) {
  return request<InventoryItem>({
    method: 'PUT',
    url: `/inventory/${productId}/threshold`,
    data: threshold,
  })
}
