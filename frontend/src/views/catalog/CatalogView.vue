<script setup lang="ts">
import { computed, nextTick, onUnmounted, ref, watch, type Component } from 'vue'
import { useMutation, useQuery, useQueryClient } from '@tanstack/vue-query'
import { useI18n } from 'vue-i18n'
import {
  IconAlertCircle,
  IconCheck,
  IconCircleCheck,
  IconCircleX,
  IconInbox,
  IconPackage,
  IconRefresh,
  IconSearch,
  IconShoppingCart,
  IconUserCircle,
  IconX,
} from '@tabler/icons-vue'
import {
  ApiClientError,
  createPayment,
  createOrder,
  getProductById,
  type CreateOrderRequest,
  type OrderErrorDetails,
  type PaymentErrorDetails,
  type SimulatedPaymentResult,
  type StockStatus,
} from '@/api'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useCartStore } from '@/stores/cart'
import type { ProductDetail, ProductListItem } from '@/api/catalog'
import { useProductPages } from '@/composables/useProductPages'
import { Button, buttonVariants } from '@/components/ui/button'
import CartDrawer from '@/components/catalog/CartDrawer.vue'
import ProductImage from '@/components/catalog/ProductImage.vue'
import { getAccountProfile, getDeliveryProfile } from '@/api/account'
import CheckoutForm from '@/components/forms/CheckoutForm.vue'
import LanguageSwitcher from '@/components/LanguageSwitcher.vue'
import AccountMenu from '@/components/account/AccountMenu.vue'
import { useSessionStore } from '@/stores/session'
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'

const { t } = useI18n()
const session = useSessionStore()
const queryClient = useQueryClient()
const cart = useCartStore()
const route = useRoute()
const router = useRouter()
void cart.refresh()

const selectedProductId = ref<number | null>(null)
const searchQuery = ref('')
const normalizedSearch = ref('')
const minPriceInput = ref('')
const maxPriceInput = ref('')
const appliedMinPrice = ref<number | null>(null)
const appliedMaxPrice = ref<number | null>(null)

function parsePriceInput(raw: string): number | null {
  const digits = raw.replace(/[^\d]/g, '')
  if (!digits) return null
  const value = Number(digits)
  return Number.isSafeInteger(value) && value >= 0 ? value : null
}

const priceRangeError = computed(() => {
  const min = parsePriceInput(minPriceInput.value)
  const max = parsePriceInput(maxPriceInput.value)
  return min !== null && max !== null && min > max
})

const hasActiveFilters = computed(
  () =>
    searchQuery.value.trim().length > 0 ||
    minPriceInput.value.trim().length > 0 ||
    maxPriceInput.value.trim().length > 0,
)

const pricePresets = computed(() => [
  { id: 'all', label: t('catalog.priceFilter.presets.all'), min: null, max: null },
  { id: 'under1m', label: t('catalog.priceFilter.presets.under1m'), min: null, max: 1000000 },
  { id: 'from1to3m', label: t('catalog.priceFilter.presets.from1to3m'), min: 1000000, max: 3000000 },
  { id: 'from3to6m', label: t('catalog.priceFilter.presets.from3to6m'), min: 3000000, max: 6000000 },
  { id: 'above6m', label: t('catalog.priceFilter.presets.above6m'), min: 6000000, max: null },
])

function isPresetActive(min: number | null, max: number | null) {
  return appliedMinPrice.value === min && appliedMaxPrice.value === max
}

function applyPricePreset(min: number | null, max: number | null) {
  clearTimeout(priceTimer)
  minPriceInput.value = min === null ? '' : String(min)
  maxPriceInput.value = max === null ? '' : String(max)
  appliedMinPrice.value = min
  appliedMaxPrice.value = max
}

function clearAllFilters() {
  clearTimeout(searchTimer)
  clearTimeout(priceTimer)
  queryClient.removeQueries({ queryKey: ['products', 'pages', '', null, null], exact: true })
  searchQuery.value = ''
  normalizedSearch.value = ''
  minPriceInput.value = ''
  maxPriceInput.value = ''
  appliedMinPrice.value = null
  appliedMaxPrice.value = null
}

let searchTimer: ReturnType<typeof setTimeout> | undefined
let priceTimer: ReturnType<typeof setTimeout> | undefined
watch(searchQuery, (query) => {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    const next = query.trim().toLocaleLowerCase('vi')
    if (next !== normalizedSearch.value) {
      queryClient.removeQueries({
        queryKey: ['products', 'pages', next, appliedMinPrice.value, appliedMaxPrice.value],
        exact: true,
      })
      normalizedSearch.value = next
    }
  }, 300)
})
watch([minPriceInput, maxPriceInput], () => {
  clearTimeout(priceTimer)
  priceTimer = setTimeout(() => {
    const min = parsePriceInput(minPriceInput.value)
    const max = parsePriceInput(maxPriceInput.value)
    if (min !== null && max !== null && min > max) return
    appliedMinPrice.value = min
    appliedMaxPrice.value = max
  }, 300)
})
const cartOpen = ref(false)
const checkoutOpen = ref(false)
const accountProfile = useQuery({
  queryKey: computed(() => ['account', session.user?.userId]),
  queryFn: getAccountProfile,
  enabled: computed(() => checkoutOpen.value && session.isAuthenticated),
  retry: false,
})
const deliveryProfile = useQuery({
  queryKey: computed(() => ['account-delivery', session.user?.userId]),
  queryFn: getDeliveryProfile,
  enabled: computed(
    () =>
      checkoutOpen.value &&
      session.isAuthenticated &&
      !!accountProfile.data.value?.capabilities.manageDelivery,
  ),
  retry: false,
})

const productsQuery = useProductPages(
  computed(() => ({
    q: normalizedSearch.value,
    minPrice: appliedMinPrice.value,
    maxPrice: appliedMaxPrice.value,
  })),
)
const loadMoreAnchor = ref<HTMLElement | null>(null)
let observer: IntersectionObserver | undefined
function loadMore() {
  if (productsQuery.hasNextPage.value && !productsQuery.isFetching.value) {
    void productsQuery.fetchNextPage({ cancelRefetch: false })
  }
}
watch(
  loadMoreAnchor,
  (element) => {
    observer?.disconnect()
    if (!element) return
    observer = new IntersectionObserver(
      (entries) => {
        if (
          entries.some((entry) => entry.isIntersecting) &&
          !productsQuery.isFetchNextPageError.value
        ) {
          loadMore()
        }
      },
      { rootMargin: '200px' },
    )
    observer.observe(element)
  },
  { flush: 'post' },
)
onUnmounted(() => {
  clearTimeout(searchTimer)
  clearTimeout(priceTimer)
  observer?.disconnect()
})

const productQuery = useQuery({
  queryKey: computed(() => ['products', 'detail', selectedProductId.value]),
  queryFn: () => getProductById(selectedProductId.value!),
  enabled: computed(() => selectedProductId.value !== null),
  retry: 1,
})

const products = computed(() => productsQuery.data.value?.pages.flatMap((page) => page.items) ?? [])
const loadedInStockCount = computed(
  () => products.value.filter((product) => product.stockStatus === 'IN_STOCK').length,
)

const stockStatus = computed(
  () =>
    ({
      IN_STOCK: {
        label: t('catalog.stock.IN_STOCK'),
        classes: 'bg-success-muted text-success',
        icon: IconCircleCheck,
      },
      OUT_OF_STOCK: {
        label: t('catalog.stock.OUT_OF_STOCK'),
        classes: 'bg-destructive-muted text-destructive',
        icon: IconCircleX,
      },
    }) satisfies Record<StockStatus, { label: string; classes: string; icon: Component }>,
)

const productVisuals = [
  'from-[#dce9ff] to-[#eef4ff] text-[#28558d]',
  'from-[#d7f4eb] to-[#ecfbf7] text-[#008169]',
  'from-[#eadcf8] to-[#f6effd] text-[#70499b]',
]

const currency = new Intl.NumberFormat('vi-VN', {
  style: 'currency',
  currency: 'VND',
})

const checkoutLines = computed(() =>
  cart.lines.map((line) => ({
    key: line.key,
    sizeId: line.sizeId,
    sizeLabel: line.size?.label ?? null,
    availableQuantity: line.size?.availableQuantity ?? null,
    product: line.product,
    quantity: line.quantity,
  })),
)
const selectedItemCount = computed(() => cart.itemCount)
const cartTotal = computed(() =>
  checkoutLines.value.reduce((total, line) => total + line.product.price * line.quantity, 0),
)

const orderMutation = useMutation({ mutationFn: createOrder })
const paymentMutation = useMutation({
  mutationFn: ({ orderRef, result }: { orderRef: string; result: SimulatedPaymentResult }) =>
    createPayment(orderRef, {
      result,
      ...(result === 'SUCCESS'
        ? {}
        : {
            failureReason:
              result === 'EXPIRED' ? 'Expired by simulation' : 'Declined by simulation',
          }),
    }),
})
const orderError = computed<OrderErrorDetails | null>(() => {
  const error = orderMutation.error.value
  if (!error) return null
  if (error instanceof ApiClientError && isOrderErrorDetails(error.details)) return error.details
  return { message: t('catalog.orderFallbackError') }
})
const createdOrder = computed(() => orderMutation.data.value ?? null)
const paymentResult = computed(() => paymentMutation.data.value ?? null)
const paymentError = computed<PaymentErrorDetails | null>(() => {
  const error = paymentMutation.error.value
  if (!error) return null
  if (error instanceof ApiClientError && isPaymentErrorDetails(error.details)) return error.details
  return { message: t('catalog.paymentFallbackError') }
})

function isOrderErrorDetails(value: unknown): value is OrderErrorDetails {
  return typeof value === 'object' && value !== null && 'message' in value
}

function isPaymentErrorDetails(value: unknown): value is PaymentErrorDetails {
  return typeof value === 'object' && value !== null && 'message' in value
}

function visualClass(productId: number) {
  return productVisuals[Math.abs(productId) % productVisuals.length]
}

const quickAddingProductId = ref<number | null>(null)

async function addToCart(product: ProductListItem | ProductDetail) {
  if ('sizes' in product && Array.isArray(product.sizes)) {
    if (product.sizes.length > 0) {
      closeProduct()
      await router.push({ name: 'customer-product-detail', params: { id: product.id } })
      return
    }
    cart.add(product)
    closeProduct()
    return
  }

  if (quickAddingProductId.value === product.id) return
  quickAddingProductId.value = product.id
  try {
    const detail = await queryClient.fetchQuery({
      queryKey: ['products', 'detail', product.id],
      queryFn: () => getProductById(product.id),
    })
    if (Array.isArray(detail.sizes) && detail.sizes.length > 0) {
      await router.push({ name: 'customer-product-detail', params: { id: product.id } })
      return
    }
    cart.add(detail)
    closeProduct()
  } catch {
    await router.push({ name: 'customer-product-detail', params: { id: product.id } })
  } finally {
    if (quickAddingProductId.value === product.id) {
      quickAddingProductId.value = null
    }
  }
}

function updateQuantity(productId: number, quantity: number, sizeId: number | null = null) {
  cart.update(productId, quantity, sizeId)
}

function removeFromCart(productId: number, sizeId: number | null = null) {
  cart.remove(productId, sizeId)
}

function goToCheckoutLogin() {
  cartOpen.value = false
  void router.push({ name: 'login', query: { redirect: '/customer?checkout=1' } })
}

function openCheckout() {
  if (checkoutLines.value.length === 0 || cart.loading || cart.issues.length > 0) return
  if (!session.isAuthenticated) {
    goToCheckoutLogin()
    return
  }
  cartOpen.value = false
  void nextTick(() => {
    checkoutOpen.value = true
    if (route.query.checkout !== '1') {
      void router.replace({ path: route.path, query: { ...route.query, checkout: '1' } })
    }
  })
}

function setCheckoutOpen(open: boolean) {
  checkoutOpen.value = open
  if (!open && route.query.checkout === '1') {
    const query = { ...route.query }
    delete query.checkout
    void router.replace({ path: route.path, query })
  }
}

type CheckoutFormValues = {
  fullName: string
  email: string
  customerPhone: string
  receiverName: string
  receiverPhone: string
  addressLine: string
  district: string
  city: string
}

function submitOrder(values: CheckoutFormValues) {
  if (cart.loading || cart.issues.length > 0 || checkoutLines.value.length === 0) return
  if (!session.isAuthenticated) {
    goToCheckoutLogin()
    return
  }
  const body: CreateOrderRequest = {
    customer: {
      fullName: values.fullName,
      email: values.email || null,
      phone: values.customerPhone || null,
    },
    shippingAddress: {
      receiverName: values.receiverName,
      phone: values.receiverPhone,
      addressLine: values.addressLine,
      district: values.district || null,
      city: values.city,
    },
    paymentMethod: 'CARD',
    items: checkoutLines.value.map((line) => ({
      productId: line.product.id,
      quantity: line.quantity,
      ...(line.sizeId !== null ? { sizeId: line.sizeId } : {}),
    })),
  }
  orderMutation.reset()
  paymentMutation.reset()
  orderMutation.mutate(body)
}

function simulatePayment(result: SimulatedPaymentResult) {
  if (!createdOrder.value) return
  if (!session.isAuthenticated) {
    goToCheckoutLogin()
    return
  }
  paymentMutation.reset()
  paymentMutation.mutate({ orderRef: createdOrder.value.orderRef, result })
}

function startOver() {
  cart.clear()
  orderMutation.reset()
  paymentMutation.reset()
  setCheckoutOpen(false)
}

const checkoutIdentity = ref(0)
watch(
  () => session.user?.userId,
  () => {
    checkoutIdentity.value += 1
    checkoutOpen.value = false
    orderMutation.reset()
    paymentMutation.reset()
  },
)

watch(
  () => [cart.ready, cart.loading, route.query.checkout] as const,
  ([ready, loading, intent]) => {
    if (!ready || loading || intent !== '1' || cart.itemCount === 0) return
    if (cart.issues.length > 0) cartOpen.value = true
    else openCheckout()
  },
  { immediate: true },
)

defineExpose({
  openProduct(id: number) {
    selectedProductId.value = id
  },
})

function closeProduct() {
  selectedProductId.value = null
}
</script>

<template>
  <div class="min-h-screen bg-[#f5f6f8] text-foreground">
    <header class="sticky top-0 z-30 border-b border-primary/10 bg-card/95 backdrop-blur-xl">
      <div
        class="mx-auto grid max-w-7xl grid-cols-[minmax(5rem,1fr)_5.25rem_auto] items-center gap-3 px-3 py-3 sm:px-6 lg:grid-cols-[10rem_minmax(16rem,1fr)_auto] lg:gap-7"
      >
        <img
          class="h-8 w-auto object-contain object-left lg:col-start-1 lg:row-start-1 lg:h-9"
          src="/brand/shopflow-wordmark.png"
          alt="ShopFlow"
        />
        <label class="relative col-span-2 row-start-2 max-sm:ml-14 lg:col-span-1 lg:col-start-2 lg:row-start-1">
          <span class="sr-only">{{ t('catalog.searchLabel') }}</span>
          <input
            v-model="searchQuery"
            type="search"
            maxlength="255"
            autocomplete="off"
            class="h-11 w-full rounded-lg border-2 border-primary bg-card px-4 pr-12 text-sm outline-none placeholder:text-muted-foreground focus-visible:ring-2 focus-visible:ring-brand focus-visible:ring-offset-2 lg:h-12"
            :placeholder="t('catalog.searchPlaceholder')"
          />
          <span
            class="pointer-events-none absolute right-1 top-1 grid size-9 place-items-center rounded-md bg-primary text-white lg:size-10"
          >
            <IconSearch :size="19" :stroke-width="1.9" aria-hidden="true" />
          </span>
        </label>
        <div class="contents lg:col-start-3 lg:row-start-1 lg:flex lg:items-center lg:gap-2">
          <LanguageSwitcher
            class="col-start-2 row-start-1 w-[5.25rem] justify-self-end lg:w-auto"
          />
          <AccountMenu v-if="session.isAuthenticated" class="col-start-3 row-start-2" />
          <RouterLink
            v-else
            to="/login"
            :aria-label="t('auth.signIn')"
            :class="
              buttonVariants({
                variant: 'outline',
                class: 'col-start-3 row-start-2 h-11 px-3 lg:h-12',
              })
            "
          >
            <IconUserCircle :size="20" :stroke-width="1.8" aria-hidden="true" />
            <span class="hidden sm:inline">{{ t('auth.signIn') }}</span>
          </RouterLink>
          <Button
            class="col-start-3 row-start-1 h-11 justify-self-end gap-2 border-border px-3 font-bold text-primary lg:h-12"
            variant="outline"
            type="button"
            :aria-label="t('catalog.openCart')"
            @click="cartOpen = true"
          >
            <IconShoppingCart :size="20" :stroke-width="1.8" aria-hidden="true" />
            <span class="hidden sm:inline">{{ t('catalog.cart') }}</span>
            <span
              class="grid size-6 place-items-center rounded-full bg-success text-xs font-bold text-white"
              aria-live="polite"
            >
              {{ selectedItemCount }}
            </span>
          </Button>
        </div>
      </div>
    </header>

    <main class="mx-auto grid max-w-7xl gap-5 px-2.5 pb-24 pt-3 sm:px-6 sm:pt-6">
      <p
        v-if="cart.storageWarning"
        class="rounded-lg border border-border bg-card p-4 text-sm"
        role="alert"
      >
        {{ t('cartPersistence.storageWarning') }}
      </p>
      <p
        v-if="cart.quantityWarning"
        class="rounded-lg border border-destructive/40 bg-card p-4 text-sm"
        role="alert"
      >
        {{ t('cartPersistence.quantityWarning') }}
      </p>
      <section id="products" class="scroll-mt-36 pt-3">
        <header class="mb-4 flex items-end justify-between gap-4">
          <div>
            <p class="text-xs font-black uppercase tracking-[0.16em] text-success">
              {{ t('catalog.section.kicker') }}
            </p>
            <h1 class="mt-1 text-2xl font-black tracking-tight text-primary sm:text-3xl">
              {{ t('catalog.section.title') }}
            </h1>
            <p v-if="productsQuery.data.value" class="mt-2 text-sm text-muted-foreground">
              {{ t('catalog.loadedCount', products.length) }} ·
              {{ t('catalog.loadedInStockCount', loadedInStockCount) }}
            </p>
          </div>
          <Button
            v-if="hasActiveFilters"
            variant="outline"
            size="sm"
            type="button"
            @click="clearAllFilters"
          >
            <IconX :size="16" :stroke-width="1.8" aria-hidden="true" />
            {{ t('catalog.clearFilters') }}
          </Button>
        </header>

        <div
          class="mb-5 grid gap-3 rounded-xl border border-border bg-card p-3.5 shadow-[0_1px_2px_rgb(24_33_63/0.06)] sm:p-4"
          role="region"
          :aria-label="t('catalog.priceFilter.label')"
        >
          <div class="flex flex-wrap items-center gap-2">
            <span class="mr-1 text-xs font-bold uppercase tracking-wide text-muted-foreground">
              {{ t('catalog.priceFilter.label') }}:
            </span>
            <button
              v-for="preset in pricePresets"
              :key="preset.id"
              type="button"
              :aria-pressed="isPresetActive(preset.min, preset.max)"
              :class="[
                'rounded-full border px-3 py-1 text-xs font-semibold transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-1',
                isPresetActive(preset.min, preset.max)
                  ? 'border-primary bg-primary text-primary-foreground'
                  : 'border-border bg-background text-foreground hover:border-primary/50 hover:bg-secondary/60',
              ]"
              @click="applyPricePreset(preset.min, preset.max)"
            >
              {{ preset.label }}
            </button>
          </div>
          <div class="flex flex-wrap items-center gap-2.5">
            <label class="flex items-center gap-1.5 text-xs font-medium text-muted-foreground">
              <span>{{ t('catalog.priceFilter.minLabel') }}</span>
              <input
                v-model="minPriceInput"
                type="text"
                inputmode="numeric"
                :placeholder="t('catalog.priceFilter.minPlaceholder')"
                :aria-label="t('catalog.priceFilter.minLabel')"
                class="h-9 w-40 rounded-md border border-border bg-background px-2.5 text-sm text-foreground tabular-nums placeholder:text-muted-foreground/70 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary sm:w-44"
              />
            </label>
            <span class="text-sm text-muted-foreground" aria-hidden="true">–</span>
            <label class="flex items-center gap-1.5 text-xs font-medium text-muted-foreground">
              <span>{{ t('catalog.priceFilter.maxLabel') }}</span>
              <input
                v-model="maxPriceInput"
                type="text"
                inputmode="numeric"
                :placeholder="t('catalog.priceFilter.maxPlaceholder')"
                :aria-label="t('catalog.priceFilter.maxLabel')"
                class="h-9 w-40 rounded-md border border-border bg-background px-2.5 text-sm text-foreground tabular-nums placeholder:text-muted-foreground/70 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary sm:w-44"
              />
            </label>
            <p v-if="priceRangeError" role="alert" class="text-xs font-semibold text-destructive">
              {{ t('catalog.priceFilter.invalidRange') }}
            </p>
          </div>
        </div>

        <div
          v-if="productsQuery.isPending.value"
          class="grid grid-cols-2 gap-2 sm:gap-4 lg:grid-cols-3 xl:grid-cols-4"
          :aria-label="t('catalog.loadingLabel')"
        >
          <div
            v-for="index in 4"
            :key="index"
            class="overflow-hidden rounded-xl border border-border bg-card"
            aria-hidden="true"
          >
            <div class="aspect-square animate-pulse bg-muted sm:aspect-[4/3]" />
            <div class="grid gap-3 p-4">
              <div class="h-4 w-3/4 animate-pulse rounded bg-muted" />
              <div class="h-7 w-1/2 animate-pulse rounded bg-muted" />
              <div class="h-10 animate-pulse rounded bg-muted" />
            </div>
          </div>
        </div>

        <div
          v-else-if="productsQuery.isError.value && !productsQuery.data.value"
          class="flex items-start gap-4 border-l-4 border-destructive bg-destructive-muted p-5"
          role="alert"
        >
          <IconAlertCircle
            class="mt-0.5 shrink-0 text-destructive"
            :size="24"
            :stroke-width="1.8"
            aria-hidden="true"
          />
          <div>
            <p class="font-semibold">{{ t('catalog.loadErrorTitle') }}</p>
            <p class="mt-1 text-sm text-muted-foreground">
              {{ t('catalog.loadErrorHint') }}
            </p>
            <Button class="mt-4" variant="outline" @click="productsQuery.refetch()">
              <IconRefresh :size="18" :stroke-width="1.8" aria-hidden="true" />
              {{ t('common.tryAgain') }}
            </Button>
          </div>
        </div>

        <div
          v-else-if="products.length === 0 && !normalizedSearch && appliedMinPrice === null && appliedMaxPrice === null"
          class="grid justify-items-center gap-3 rounded-xl border border-dashed border-border bg-card py-16 text-center"
        >
          <div class="grid size-12 place-items-center rounded-lg bg-secondary text-primary">
            <IconInbox :size="26" :stroke-width="1.6" aria-hidden="true" />
          </div>
          <div>
            <p class="font-semibold">{{ t('catalog.emptyTitle') }}</p>
            <p class="mt-1 text-sm text-muted-foreground">
              {{ t('catalog.emptyHint') }}
            </p>
          </div>
        </div>

        <div
          v-else-if="products.length === 0"
          class="grid justify-items-center gap-3 rounded-xl border border-dashed border-border bg-card py-16 text-center"
        >
          <IconSearch :size="30" :stroke-width="1.6" aria-hidden="true" />
          <div>
            <p class="font-semibold">{{ t('catalog.noResultsTitle') }}</p>
            <p class="mt-1 text-sm text-muted-foreground">{{ t('catalog.noResultsHint') }}</p>
          </div>
          <Button variant="outline" type="button" @click="clearAllFilters">
            {{ t('catalog.clearFilters') }}
          </Button>
        </div>

        <div v-else class="grid grid-cols-2 gap-2 sm:gap-4 lg:grid-cols-3 xl:grid-cols-4">
          <article
            v-for="product in products"
            :key="product.id"
            class="group flex min-w-0 flex-col overflow-hidden rounded-xl border border-border bg-card shadow-[0_5px_16px_rgba(20,37,83,0.05)] transition duration-200 hover:-translate-y-1 hover:border-brand/50 hover:shadow-[0_16px_32px_rgba(20,37,83,0.12)]"
          >
            <RouterLink
              :to="{ name: 'customer-product-detail', params: { id: product.id } }"
              class="relative grid aspect-square place-items-center overflow-hidden bg-gradient-to-br sm:aspect-[4/3]"
              :class="visualClass(product.id)"
              :aria-label="t('catalog.viewDetails', { name: product.name })"
            >
              <ProductImage :src="product.imageUrl" :name="product.name">
                <span class="absolute -right-8 -top-10 size-36 rounded-full bg-white/45" />
                <span class="absolute -bottom-10 -left-8 size-28 rounded-full bg-white/45" />
                <IconPackage
                  class="relative drop-shadow-xl transition-transform duration-200 group-hover:scale-105"
                  :size="64"
                  :stroke-width="1.5"
                  aria-hidden="true"
                />
              </ProductImage>
              <span
                :class="[
                  'absolute left-2 top-2 flex items-center gap-1 rounded-md px-2 py-1 text-[9px] font-black uppercase sm:left-3 sm:top-3 sm:text-[11px]',
                  stockStatus[product.stockStatus].classes,
                ]"
              >
                <component
                  :is="stockStatus[product.stockStatus].icon"
                  :size="13"
                  :stroke-width="2"
                  aria-hidden="true"
                />
                {{ stockStatus[product.stockStatus].label }}
              </span>
            </RouterLink>
            <div class="flex flex-1 flex-col p-3 sm:p-4">
              <RouterLink
                :to="{ name: 'customer-product-detail', params: { id: product.id } }"
                class="line-clamp-2 min-h-10 text-left text-sm font-bold leading-snug hover:text-primary sm:text-base"
              >
                {{ product.name }}
              </RouterLink>
              <div class="mt-2 flex items-baseline justify-between gap-2">
                <p class="text-lg font-black tracking-tight text-primary sm:text-2xl">
                  {{ currency.format(product.price) }}
                </p>
                <RouterLink
                  :to="{ name: 'customer-product-detail', params: { id: product.id } }"
                  :aria-label="t('catalog.viewDetailsPage', { name: product.name })"
                  class="shrink-0 text-xs font-semibold text-primary hover:underline"
                >
                  {{ t('catalog.detailsLink') }}
                </RouterLink>
              </div>
              <Button
                class="mt-3 w-full px-2 text-xs font-black sm:text-sm"
                type="button"
                :disabled="
                  product.stockStatus === 'OUT_OF_STOCK' || quickAddingProductId === product.id
                "
                @click="addToCart(product)"
              >
                <IconShoppingCart :size="17" :stroke-width="1.8" aria-hidden="true" />
                {{
                  product.stockStatus === 'OUT_OF_STOCK'
                    ? t('catalog.stock.OUT_OF_STOCK')
                    : t('catalog.addToCart')
                }}
              </Button>
            </div>
          </article>
        </div>
        <div
          v-if="products.length"
          ref="loadMoreAnchor"
          class="mt-6 grid justify-items-center gap-3"
        >
          <p v-if="productsQuery.isFetchNextPageError.value" role="alert">
            {{ t('catalog.loadMoreError') }}
          </p>
          <Button
            v-if="productsQuery.hasNextPage.value"
            type="button"
            variant="outline"
            :aria-disabled="productsQuery.isFetching.value"
            @click="loadMore"
          >
            {{
              productsQuery.isFetchingNextPage.value
                ? t('catalog.loadingMore')
                : productsQuery.isFetchNextPageError.value
                  ? t('common.tryAgain')
                  : t('catalog.loadMore')
            }}
          </Button>
          <p v-else role="status">{{ t('catalog.endOfProducts') }}</p>
        </div>
      </section>
    </main>

    <Button
      v-if="selectedItemCount > 0"
      class="fixed inset-x-3 bottom-3 z-20 h-14 justify-between rounded-xl px-4 font-black shadow-[0_16px_40px_rgba(20,37,83,0.34)] sm:hidden"
      type="button"
      @click="cartOpen = true"
    >
      <span>{{ t('catalog.viewCartBar', selectedItemCount) }}</span>
      <span>{{ currency.format(cartTotal) }}</span>
    </Button>

    <Dialog :open="selectedProductId !== null" @update:open="(open) => !open && closeProduct()">
      <DialogContent
        class="flex max-h-[calc(100dvh-2rem)] flex-col gap-0 overflow-hidden p-0 sm:max-h-[calc(100dvh-3rem)]"
      >
        <DialogClose as-child>
          <Button
            class="absolute right-4 top-4 z-10 size-10 bg-card/90 p-0"
            variant="outline"
            :aria-label="t('catalog.productDialog.close')"
          >
            <IconX :size="20" :stroke-width="1.8" aria-hidden="true" />
          </Button>
        </DialogClose>

        <div v-if="productQuery.isPending.value" class="grid min-h-72 place-items-center p-6">
          <DialogHeader class="sr-only">
            <DialogTitle>{{ t('catalog.productDialog.title') }}</DialogTitle>
            <DialogDescription>{{ t('catalog.productDialog.loading') }}</DialogDescription>
          </DialogHeader>
          <IconPackage class="animate-pulse text-primary" :size="40" aria-hidden="true" />
        </div>

        <div v-else-if="productQuery.isError.value" class="p-6 pr-16" role="alert">
          <DialogHeader>
            <DialogTitle>{{ t('catalog.productDialog.errorTitle') }}</DialogTitle>
            <DialogDescription>{{ t('catalog.productDialog.errorHint') }}</DialogDescription>
          </DialogHeader>
        </div>

        <template v-else-if="productQuery.data.value">
          <div
            role="region"
            :aria-label="productQuery.data.value.name"
            tabindex="0"
            class="min-h-0 overflow-y-auto overscroll-contain"
          >
            <div
              class="relative grid aspect-[16/8] place-items-center overflow-hidden bg-gradient-to-br"
              :class="visualClass(productQuery.data.value.id)"
            >
              <ProductImage
                :src="productQuery.data.value.imageUrl"
                :name="productQuery.data.value.name"
              >
                <IconPackage :size="76" :stroke-width="1.4" aria-hidden="true" />
              </ProductImage>
            </div>
            <DialogHeader class="p-6">
              <span
                :class="[
                  'mr-auto flex items-center gap-1 rounded-md px-2 py-1 text-xs font-bold',
                  stockStatus[productQuery.data.value.stockStatus].classes,
                ]"
              >
                <IconCheck :size="14" aria-hidden="true" />
                {{ stockStatus[productQuery.data.value.stockStatus].label }}
              </span>
              <DialogTitle class="pt-2 text-xl leading-snug">
                {{ productQuery.data.value.name }}
              </DialogTitle>
              <DialogDescription class="leading-relaxed">
                {{
                  productQuery.data.value.description || t('catalog.productDialog.noDescription')
                }}
              </DialogDescription>
            </DialogHeader>
          </div>
          <div class="grid shrink-0 gap-3 border-t border-border p-6">
            <p class="text-2xl font-black text-primary">
              {{ currency.format(productQuery.data.value.price) }}
            </p>
            <div class="flex flex-wrap gap-2">
              <Button
                class="flex-1"
                type="button"
                :disabled="productQuery.data.value.stockStatus === 'OUT_OF_STOCK'"
                @click="addToCart(productQuery.data.value)"
              >
                <IconShoppingCart :size="18" :stroke-width="1.8" aria-hidden="true" />
                {{
                  productQuery.data.value.stockStatus === 'OUT_OF_STOCK'
                    ? t('catalog.stock.OUT_OF_STOCK')
                    : t('catalog.addToCart')
                }}
              </Button>
              <RouterLink
                :to="{ name: 'customer-product-detail', params: { id: productQuery.data.value.id } }"
                :class="buttonVariants({ variant: 'outline' })"
                @click="closeProduct()"
              >
                {{ t('catalog.productDialog.viewFullDetails') }}
              </RouterLink>
            </div>
          </div>
        </template>
      </DialogContent>
    </Dialog>

    <CartDrawer v-model:open="cartOpen" @checkout="openCheckout" />

    <Dialog :open="checkoutOpen" @update:open="setCheckoutOpen">
      <DialogContent
        class="max-h-[calc(100dvh-1rem)] w-[min(calc(100%-1rem),68rem)] max-w-none overflow-y-auto p-0 sm:max-h-[calc(100dvh-2rem)]"
      >
        <DialogHeader class="sr-only">
          <DialogTitle>{{ t('catalog.checkoutDialog.title') }}</DialogTitle>
          <DialogDescription>{{ t('catalog.checkoutDialog.description') }}</DialogDescription>
        </DialogHeader>
        <DialogClose as-child>
          <Button
            class="absolute right-3 top-3 z-20 size-10 bg-card/90 p-0"
            variant="outline"
            :aria-label="t('catalog.checkoutDialog.close')"
          >
            <IconX :size="20" :stroke-width="1.8" aria-hidden="true" />
          </Button>
        </DialogClose>
        <CheckoutForm
          :key="checkoutIdentity"
          :lines="checkoutLines"
          :prefill="
            accountProfile.data.value?.capabilities.manageDelivery
              ? deliveryProfile.data.value?.delivery
              : null
          "
          :prefill-error="accountProfile.isError.value || deliveryProfile.isError.value"
          :submitting="orderMutation.isPending.value"
          :error="orderError"
          :success-order="createdOrder"
          :payment-submitting="paymentMutation.isPending.value"
          :payment-error="paymentError"
          :payment-result="paymentResult"
          @submit="submitOrder"
          @pay="simulatePayment"
          @update-quantity="updateQuantity"
          @remove="removeFromCart"
          @start-over="startOver"
        />
      </DialogContent>
    </Dialog>
  </div>
</template>
