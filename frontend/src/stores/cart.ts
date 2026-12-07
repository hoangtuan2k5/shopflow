import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { getProductById, type ProductDetail, type ProductListItem, type ProductSize } from '@/api'
import {
  CART_STORAGE_KEY,
  cartLineKey,
  parseSavedCart,
  serializeCart,
  validId,
  validQuantity,
  type CartEntry,
} from './cartStorage'

export interface CartLine {
  key: string
  productId: number
  sizeId: number | null
  size: ProductSize | null
  product: ProductListItem | ProductDetail
  quantity: number
}

export const useCartStore = defineStore('cart', () => {
  const entries = ref<Record<string, CartEntry>>({})
  const products = ref<Record<number, ProductListItem | ProductDetail>>({})
  const storageWarning = ref(false)
  const quantityWarning = ref(false)
  const loading = ref(false)
  const ready = ref(false)
  const failed = ref<Record<number, boolean>>({})
  let refreshing: Promise<void> | null = null

  try {
    entries.value = parseSavedCart(localStorage.getItem(CART_STORAGE_KEY))
  } catch {
    storageWarning.value = true
  }

  watch(
    entries,
    (value) => {
      try {
        const raw = serializeCart(value)
        localStorage.setItem(CART_STORAGE_KEY, raw)
        storageWarning.value = false
      } catch {
        storageWarning.value = true
        // Remove an older snapshot so a reload cannot silently resurrect a different cart.
        try {
          localStorage.removeItem(CART_STORAGE_KEY)
        } catch {
          /* Storage may be entirely unavailable. */
        }
      }
    },
    { deep: true, flush: 'sync' },
  )

  const itemCount = computed(() =>
    Object.values(entries.value).reduce((sum, entry) => sum + entry.quantity, 0),
  )

  const lines = computed<CartLine[]>(() =>
    Object.values(entries.value).flatMap((entry) => {
      const product = products.value[entry.productId]
      if (!product) return []
      const sizes = 'sizes' in product && Array.isArray(product.sizes) ? product.sizes : undefined
      const size =
        entry.sizeId !== null && sizes
          ? (sizes.find((candidate) => candidate.id === entry.sizeId) ?? null)
          : null
      return [
        {
          key: entry.key,
          productId: entry.productId,
          sizeId: entry.sizeId,
          size,
          product,
          quantity: entry.quantity,
        },
      ]
    }),
  )

  const issues = computed(() =>
    Object.values(entries.value).filter((entry) => {
      const product = products.value[entry.productId]
      if (failed.value[entry.productId] || !product || product.stockStatus === 'OUT_OF_STOCK') {
        return true
      }
      const sizes = 'sizes' in product && Array.isArray(product.sizes) ? product.sizes : []
      if (entry.sizeId !== null) {
        const size = sizes.find((candidate) => candidate.id === entry.sizeId)
        if (!size || size.availableQuantity < entry.quantity) return true
      }
      if (entry.sizeId === null && sizes.length > 0) return true
      return false
    }),
  )

  function hasProductEntries(target: Record<string, CartEntry>, productId: number) {
    return Object.values(target).some((entry) => entry.productId === productId)
  }

  async function refresh() {
    if (refreshing) return refreshing
    loading.value = true
    const uniqueIds = Array.from(
      new Set(Object.values(entries.value).map((entry) => entry.productId)),
    )
    refreshing = Promise.all(
      uniqueIds.map(async (id) => {
        try {
          const product = await getProductById(id)
          if (product.id !== id || !['IN_STOCK', 'OUT_OF_STOCK'].includes(product.stockStatus)) {
            throw new Error('Invalid product')
          }
          if (hasProductEntries(entries.value, id)) {
            products.value[id] = product
            delete failed.value[id]
          }
        } catch {
          if (hasProductEntries(entries.value, id)) failed.value[id] = true
        }
      }),
    )
      .then(() => {})
      .finally(() => {
        loading.value = false
        ready.value = true
        refreshing = null
      })
    return refreshing
  }

  function add(
    product: ProductListItem | ProductDetail,
    options: { sizeId?: number | null; quantity?: number } = {},
  ) {
    const sizeId = options.sizeId ?? null
    const quantityToAdd = options.quantity ?? 1
    if (!validId(product.id) || product.stockStatus === 'OUT_OF_STOCK') return
    if (sizeId !== null && !validId(sizeId)) return
    if (!validQuantity(quantityToAdd)) {
      quantityWarning.value = true
      return
    }
    const sizes = 'sizes' in product && Array.isArray(product.sizes) ? product.sizes : []
    if (sizeId !== null) {
      const size = sizes.find((candidate) => candidate.id === sizeId)
      const previous = entries.value[cartLineKey(product.id, sizeId)]?.quantity ?? 0
      if (!size || size.availableQuantity < previous + quantityToAdd) return
    }
    if (sizeId === null && sizes.length > 0) return

    const key = cartLineKey(product.id, sizeId)
    const next = (entries.value[key]?.quantity ?? 0) + quantityToAdd
    if (!validQuantity(next)) {
      quantityWarning.value = true
      return
    }
    products.value[product.id] = product
    delete failed.value[product.id]
    entries.value = {
      ...entries.value,
      [key]: { key, productId: product.id, sizeId, quantity: next },
    }
    quantityWarning.value = false
  }

  function update(productId: number, quantity: number, sizeId: number | null = null) {
    if (quantity === 0) {
      remove(productId, sizeId)
      return
    }
    const key = cartLineKey(productId, sizeId)
    if (!validId(productId) || !entries.value[key] || !validQuantity(quantity)) {
      quantityWarning.value = true
      return
    }
    const product = products.value[productId]
    if (sizeId !== null && product && 'sizes' in product && Array.isArray(product.sizes)) {
      const size = product.sizes.find((candidate) => candidate.id === sizeId)
      if (!size || quantity > size.availableQuantity) return
    }
    entries.value = {
      ...entries.value,
      [key]: { ...entries.value[key], quantity },
    }
    quantityWarning.value = false
  }

  function remove(productId: number, sizeId: number | null = null) {
    const key = cartLineKey(productId, sizeId)
    const next = { ...entries.value }
    delete next[key]
    if (!hasProductEntries(next, productId)) {
      delete products.value[productId]
      delete failed.value[productId]
    }
    entries.value = next
  }

  function clear() {
    entries.value = {}
    products.value = {}
    failed.value = {}
    quantityWarning.value = false
  }

  return {
    entries,
    products,
    lines,
    storageWarning,
    quantityWarning,
    loading,
    ready,
    itemCount,
    issues,
    add,
    update,
    remove,
    clear,
    refresh,
  }
})
