import assert from 'node:assert/strict'
import test from 'node:test'
import type { InventoryItem, SupplierReceivingResponse } from '../../../api/index.ts'
import {
  applyAdjustmentToInventory,
  applyReceivingToInventory,
  applyThresholdToInventory,
  formatInventoryItemName,
  inventoryRowKey,
  isSameInventoryRow,
} from '../inventoryRows.ts'

const teeM: InventoryItem = {
  productId: 10,
  sizeId: 101,
  sizeLabel: 'M',
  productName: 'Classic Cotton Tee',
  onHandStock: 8,
  reservedStock: 2,
  availableStock: 6,
  lowStockThreshold: 5,
  lowStock: false,
}

const teeL: InventoryItem = {
  productId: 10,
  sizeId: 102,
  sizeLabel: 'L',
  productName: 'Classic Cotton Tee',
  onHandStock: 4,
  reservedStock: 1,
  availableStock: 3,
  lowStockThreshold: 5,
  lowStock: true,
}

const toteUnsized: InventoryItem = {
  productId: 20,
  sizeId: null,
  sizeLabel: null,
  productName: 'Canvas Tote Bag',
  onHandStock: 10,
  reservedStock: 0,
  availableStock: 10,
  lowStockThreshold: null,
  lowStock: false,
}

test('inventoryRowKey and isSameInventoryRow distinguish size variants and unsized products', () => {
  assert.notEqual(inventoryRowKey(teeM), inventoryRowKey(teeL))
  assert.equal(inventoryRowKey(toteUnsized), '20:unsized')
  assert.equal(isSameInventoryRow(teeM, { productId: 10, sizeId: 101 }), true)
  assert.equal(isSameInventoryRow(teeM, teeL), false)
  assert.equal(isSameInventoryRow(toteUnsized, { productId: 20 }), true)
})

test('formatInventoryItemName appends sizeLabel only when present', () => {
  assert.equal(formatInventoryItemName(teeM), 'Classic Cotton Tee (M)')
  assert.equal(formatInventoryItemName(toteUnsized), 'Canvas Tote Bag')
  assert.equal(formatInventoryItemName(null), '')
})

test('applyAdjustmentToInventory updates only the matching product and size row', () => {
  const updatedM: InventoryItem = { ...teeM, onHandStock: 3, availableStock: 1, lowStock: true }
  const next = applyAdjustmentToInventory([teeM, teeL, toteUnsized], updatedM)

  assert.deepEqual(next, [updatedM, teeL, toteUnsized])
})

test('applyReceivingToInventory updates stock and lowStock only for the matching size row', () => {
  const received: SupplierReceivingResponse = {
    id: 99,
    productId: 10,
    sizeId: 102,
    sizeLabel: 'L',
    productName: 'Classic Cotton Tee',
    quantity: 10,
    supplierName: null,
    note: null,
    createdAt: '2026-12-07T00:00:00Z',
    createdBy: null,
    onHandStock: 14,
    reservedStock: 1,
    availableStock: 13,
  }

  const next = applyReceivingToInventory([teeM, teeL, toteUnsized], received)

  assert.equal(next?.[0], teeM)
  assert.deepEqual(next?.[1], {
    ...teeL,
    onHandStock: 14,
    reservedStock: 1,
    availableStock: 13,
    lowStock: false,
  })
  assert.equal(next?.[2], toteUnsized)
})

test('applyThresholdToInventory updates threshold and recomputes lowStock across all sizes of the product', () => {
  const thresholdResponse: InventoryItem = {
    ...teeM,
    lowStockThreshold: 4,
    lowStock: false,
  }

  const next = applyThresholdToInventory([teeM, teeL, toteUnsized], thresholdResponse)

  assert.deepEqual(next?.[0], { ...teeM, lowStockThreshold: 4, lowStock: false })
  assert.deepEqual(next?.[1], { ...teeL, lowStockThreshold: 4, lowStock: true })
  assert.equal(next?.[2], toteUnsized)
})
