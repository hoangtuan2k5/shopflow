<script setup lang="ts">
import { computed, onUnmounted, ref, watch, type Component } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { useI18n } from 'vue-i18n'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  IconAlertCircle,
  IconArrowLeft,
  IconCheck,
  IconChevronLeft,
  IconChevronRight,
  IconCircleCheck,
  IconCircleX,
  IconMinus,
  IconPackage,
  IconPlus,
  IconRefresh,
  IconShoppingCart,
  IconUserCircle,
  IconX,
  IconZoomIn,
} from '@tabler/icons-vue'
import { getProductById, type StockStatus } from '@/api'
import { CART_MAX_QUANTITY } from '@/stores/cartStorage'
import { useCartStore } from '@/stores/cart'
import { useSessionStore } from '@/stores/session'
import { Button, buttonVariants } from '@/components/ui/button'
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import AccountMenu from '@/components/account/AccountMenu.vue'
import LanguageSwitcher from '@/components/LanguageSwitcher.vue'
import CartDrawer from '@/components/catalog/CartDrawer.vue'
import ProductImage from '@/components/catalog/ProductImage.vue'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const session = useSessionStore()
const cart = useCartStore()
void cart.refresh()

const cartOpen = ref(false)
const imagePreviewOpen = ref(false)
const activeImageIndex = ref(0)
const selectedSizeId = ref<number | null>(null)
const quantity = ref(1)
const addedCount = ref<number | null>(null)
const inlineCtaSentinel = ref<HTMLElement | null>(null)
const isInlineCtaVisible = ref(true)
let ctaObserver: IntersectionObserver | undefined

watch(
  inlineCtaSentinel,
  (element) => {
    ctaObserver?.disconnect()
    if (!element || typeof IntersectionObserver === 'undefined') {
      isInlineCtaVisible.value = true
      return
    }
    ctaObserver = new IntersectionObserver(
      (entries) => {
        isInlineCtaVisible.value = entries.some((entry) => entry.isIntersecting)
      },
      { threshold: 0.1 },
    )
    ctaObserver.observe(element)
  },
  { flush: 'post' },
)

onUnmounted(() => {
  ctaObserver?.disconnect()
})

const productId = computed(() => {
  const raw = Array.isArray(route.params.id) ? route.params.id[0] : route.params.id
  const parsed = Number(raw)
  return Number.isSafeInteger(parsed) && parsed > 0 ? parsed : null
})

const productQuery = useQuery({
  queryKey: computed(() => ['products', 'detail', productId.value]),
  queryFn: () => getProductById(productId.value!),
  enabled: computed(() => productId.value !== null),
  retry: 1,
})

const product = computed(() => productQuery.data.value ?? null)
defineExpose({ productName: computed(() => product.value?.name) })
const galleryImages = computed(() => {
  const detail = product.value
  if (!detail) return [] as string[]
  if (Array.isArray(detail.imageUrls) && detail.imageUrls.length > 0) {
    return detail.imageUrls
  }
  return detail.imageUrl ? [detail.imageUrl] : []
})
const activeImageUrl = computed(() => galleryImages.value[activeImageIndex.value] ?? null)

watch(
  () => product.value?.id,
  () => {
    activeImageIndex.value = 0
  },
)

function stepImage(delta: number) {
  const total = galleryImages.value.length
  if (total <= 1) return
  activeImageIndex.value = (activeImageIndex.value + delta + total) % total
}
const sizes = computed(() => (Array.isArray(product.value?.sizes) ? product.value.sizes : []))
const hasSizes = computed(() => sizes.value.length > 0)
const relatedProducts = computed(() =>
  Array.isArray(product.value?.relatedProducts) ? product.value.relatedProducts : [],
)
const selectedSize = computed(
  () => sizes.value.find((size) => size.id === selectedSizeId.value) ?? null,
)
const remainingSizeStock = computed(() => {
  if (!product.value || !selectedSize.value) return 0
  const inCart = Object.values(cart.entries).find(
    (entry) => entry.productId === product.value?.id && entry.sizeId === selectedSize.value?.id,
  )?.quantity ?? 0
  return Math.max(0, selectedSize.value.availableQuantity - inCart)
})
const isOutOfStock = computed(() => {
  if (!product.value || product.value.stockStatus === 'OUT_OF_STOCK') return true
  if (hasSizes.value) return !sizes.value.some((size) => size.availableQuantity > 0)
  return false
})
const maxQuantity = computed(() => {
  if (hasSizes.value) {
    return Math.max(1, selectedSize.value?.availableQuantity ?? 1)
  }
  return CART_MAX_QUANTITY
})
const canAddToCart = computed(() => {
  if (!product.value || isOutOfStock.value) return false
  if (hasSizes.value) {
    return selectedSize.value !== null && quantity.value <= remainingSizeStock.value
  }
  return true
})

function moveSizeSelection(event: KeyboardEvent) {
  if (!['ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown'].includes(event.key)) return
  const available = sizes.value.filter((size) => size.availableQuantity > 0)
  if (!available.length) return
  event.preventDefault()
  const current = available.findIndex((size) => size.id === selectedSizeId.value)
  const direction = event.key === 'ArrowLeft' || event.key === 'ArrowUp' ? -1 : 1
  const next = available[(current + direction + available.length) % available.length]!
  selectedSizeId.value = next.id
  const group = (event.currentTarget as HTMLElement).parentElement
  const buttons = group?.querySelectorAll<HTMLButtonElement>('button[role="radio"]:not(:disabled)')
  buttons?.[available.indexOf(next)]?.focus()
}

watch(
  productId,
  () => {
    quantity.value = 1
    addedCount.value = null
    selectedSizeId.value = null
    imagePreviewOpen.value = false
    if (typeof window !== 'undefined') {
      window.scrollTo({ top: 0, behavior: 'instant' })
    }
  },
  { immediate: true },
)

watch(
  product,
  (next) => {
    quantity.value = 1
    addedCount.value = null
    if (!next || !Array.isArray(next.sizes) || next.sizes.length === 0) {
      selectedSizeId.value = null
      return
    }
    const firstAvailable = next.sizes.find((size) => size.availableQuantity > 0)
    selectedSizeId.value = firstAvailable ? firstAvailable.id : null
  },
  { immediate: true },
)

watch(selectedSize, () => {
  addedCount.value = null
  quantity.value = 1
})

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
  'bg-[#eef3fb] text-[#28558d]',
  'bg-[#e8f6f1] text-[#007a5c]',
  'bg-[#f2edf9] text-[#5e3d89]',
]

const currency = new Intl.NumberFormat('vi-VN', {
  style: 'currency',
  currency: 'VND',
})

const cartTotal = computed(() =>
  cart.lines.reduce((total, line) => total + line.product.price * line.quantity, 0),
)

function visualClass(id: number) {
  return productVisuals[Math.abs(id) % productVisuals.length]
}

function decreaseQuantity() {
  addedCount.value = null
  if (quantity.value > 1) {
    quantity.value -= 1
  }
}

function increaseQuantity() {
  addedCount.value = null
  if (quantity.value < maxQuantity.value) {
    quantity.value += 1
  }
}

function addToCart() {
  if (!canAddToCart.value || !product.value) return
  cart.add(product.value, {
    sizeId: hasSizes.value ? selectedSizeId.value : null,
    quantity: quantity.value,
  })
  addedCount.value = quantity.value
}

function openCheckout() {
  if (cart.lines.length === 0 || cart.loading || cart.issues.length > 0) return
  cartOpen.value = false
  if (!session.isAuthenticated) {
    void router.push({ name: 'login', query: { redirect: '/customer?checkout=1' } })
    return
  }
  void router.push({ name: 'customer', query: { checkout: '1' } })
}
</script>

<template>
  <div class="min-h-screen bg-background text-foreground">
    <header class="sticky top-0 z-30 border-b border-border bg-card">
      <div class="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-3 py-3 sm:px-6">
        <RouterLink
          to="/customer"
          class="shrink-0 rounded-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2"
          :aria-label="t('productDetail.backToCatalog')"
        >
          <img
            class="h-8 w-auto object-contain object-left lg:h-9"
            src="/brand/shopflow-wordmark.png"
            alt="ShopFlow"
          />
        </RouterLink>
        <div class="flex items-center gap-2">
          <LanguageSwitcher class="w-[5.25rem] sm:w-auto" />
          <AccountMenu v-if="session.isAuthenticated" />
          <RouterLink
            v-else
            to="/login"
            :aria-label="t('auth.signIn')"
            :class="buttonVariants({ variant: 'outline', class: 'h-10 px-3 lg:h-11' })"
          >
            <IconUserCircle :size="20" :stroke-width="1.8" aria-hidden="true" />
            <span class="hidden sm:inline">{{ t('auth.signIn') }}</span>
          </RouterLink>
          <Button
            class="h-10 gap-2 border-border px-3 font-bold text-primary lg:h-11"
            variant="outline"
            type="button"
            :aria-label="t('catalog.openCart')"
            @click="cartOpen = true"
          >
            <IconShoppingCart :size="20" :stroke-width="1.8" aria-hidden="true" />
            <span class="hidden sm:inline">{{ t('catalog.cart') }}</span>
            <span
              class="grid size-6 place-items-center rounded-full bg-success text-xs font-bold tabular-nums text-white"
              aria-live="polite"
            >
              {{ cart.itemCount }}
            </span>
          </Button>
        </div>
      </div>
    </header>

    <main class="mx-auto grid max-w-7xl gap-6 px-3 pb-28 pt-4 sm:px-6 sm:pb-12 sm:pt-6">
      <nav aria-label="Breadcrumb" class="flex min-w-0 items-center gap-1.5 text-sm">
        <RouterLink
          to="/customer"
          class="inline-flex shrink-0 items-center gap-1.5 rounded-sm font-semibold text-primary hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2"
        >
          <IconArrowLeft :size="16" :stroke-width="1.8" aria-hidden="true" />
          {{ t('productDetail.backToCatalog') }}
        </RouterLink>
        <template v-if="product">
          <IconChevronRight :size="16" :stroke-width="1.8" class="shrink-0 text-muted-foreground" aria-hidden="true" />
          <span class="truncate text-muted-foreground" aria-current="page">{{ product.name }}</span>
        </template>
      </nav>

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

      <div
        v-if="productId === null || productQuery.isError.value"
        class="flex flex-col items-start gap-4 rounded-lg border border-destructive/30 bg-card p-6 shadow-[0_1px_2px_rgb(24_33_63/0.08)]"
        role="alert"
      >
        <div class="flex items-start gap-3">
          <IconAlertCircle
            class="mt-0.5 shrink-0 text-destructive"
            :size="24"
            :stroke-width="1.8"
            aria-hidden="true"
          />
          <div>
            <h1 class="text-lg font-bold text-foreground">{{ t('productDetail.errorTitle') }}</h1>
            <p class="mt-1 text-sm text-muted-foreground">
              {{ t('productDetail.errorHint') }}
            </p>
          </div>
        </div>
        <div class="flex flex-wrap gap-3">
          <Button
            v-if="productId !== null"
            type="button"
            variant="outline"
            @click="productQuery.refetch()"
          >
            <IconRefresh :size="18" :stroke-width="1.8" aria-hidden="true" />
            {{ t('common.tryAgain') }}
          </Button>
          <RouterLink to="/customer" :class="buttonVariants({ variant: 'default' })">
            {{ t('productDetail.backToCatalog') }}
          </RouterLink>
        </div>
      </div>

      <div
        v-else-if="productQuery.isPending.value"
        class="grid grid-cols-1 gap-6 rounded-lg border border-border bg-card p-4 shadow-[0_1px_2px_rgb(24_33_63/0.08)] sm:p-6 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)] lg:gap-10 lg:p-8"
        role="status"
        :aria-label="t('productDetail.loading')"
      >
        <div class="aspect-square animate-pulse rounded-lg bg-muted" />
        <div class="grid content-start gap-4">
          <div class="h-7 w-3/4 animate-pulse rounded bg-muted" />
          <div class="h-5 w-24 animate-pulse rounded bg-muted" />
          <div class="h-16 w-full animate-pulse rounded-lg bg-muted" />
          <div class="h-10 w-48 animate-pulse rounded bg-muted" />
          <div class="h-10 w-36 animate-pulse rounded bg-muted" />
          <div class="h-12 w-56 animate-pulse rounded-md bg-muted" />
        </div>
      </div>

      <template v-else-if="product">
        <section
          class="grid grid-cols-1 gap-6 rounded-lg border border-border bg-card p-4 shadow-[0_1px_2px_rgb(24_33_63/0.08)] sm:p-6 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)] lg:gap-10 lg:p-8"
          :aria-labelledby="`product-title-${product.id}`"
        >
          <div class="grid gap-3 lg:sticky lg:top-24 lg:self-start">
            <div
              class="relative grid aspect-[4/3] place-items-center overflow-hidden rounded-lg border border-border sm:aspect-square"
              :class="activeImageUrl ? 'bg-card' : visualClass(product.id)"
            >
              <ProductImage :src="activeImageUrl" :name="product.name" eager>
                <IconPackage
                  class="relative"
                  :size="88"
                  :stroke-width="1.5"
                  aria-hidden="true"
                />
              </ProductImage>
              <template v-if="galleryImages.length > 1">
                <button
                  type="button"
                  class="absolute left-3 top-1/2 grid size-9 -translate-y-1/2 place-items-center rounded-full border border-border bg-card/90 text-foreground shadow-sm transition hover:bg-card focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary"
                  :aria-label="t('productDetail.previousImage')"
                  @click="stepImage(-1)"
                >
                  <IconChevronLeft :size="18" :stroke-width="2" aria-hidden="true" />
                </button>
                <button
                  type="button"
                  class="absolute right-3 top-1/2 grid size-9 -translate-y-1/2 place-items-center rounded-full border border-border bg-card/90 text-foreground shadow-sm transition hover:bg-card focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary"
                  :aria-label="t('productDetail.nextImage')"
                  @click="stepImage(1)"
                >
                  <IconChevronRight :size="18" :stroke-width="2" aria-hidden="true" />
                </button>
                <span
                  class="absolute bottom-3 left-3 rounded-md bg-foreground/75 px-2.5 py-1 text-xs font-semibold tabular-nums text-background"
                >
                  {{ activeImageIndex + 1 }} / {{ galleryImages.length }}
                </span>
              </template>
              <button
                v-if="activeImageUrl"
                type="button"
                class="absolute bottom-3 right-3 grid size-10 place-items-center rounded-md border border-border bg-card/90 text-foreground shadow-[0_1px_2px_rgb(24_33_63/0.08)] transition hover:bg-card focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2"
                :aria-label="t('productDetail.zoomImage')"
                @click="imagePreviewOpen = true"
              >
                <IconZoomIn :size="20" :stroke-width="1.8" aria-hidden="true" />
              </button>
            </div>
            <div
              v-if="galleryImages.length > 1"
              class="flex gap-2 overflow-x-auto pb-1"
            >
              <button
                v-for="(url, index) in galleryImages"
                :key="url"
                type="button"
                :aria-label="t('productDetail.selectImage', { index: index + 1 })"
                :aria-current="activeImageIndex === index ? 'true' : undefined"
                :class="[
                  'relative size-16 shrink-0 overflow-hidden rounded-md border bg-card transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary sm:size-20',
                  activeImageIndex === index
                    ? 'border-primary ring-2 ring-primary/30'
                    : 'border-border opacity-75 hover:opacity-100',
                ]"
                @click="activeImageIndex = index"
              >
                <ProductImage :src="url" :name="`${product.name} ${index + 1}`" />
              </button>
            </div>
          </div>

          <div class="flex min-w-0 flex-col gap-5">
            <div class="grid gap-3">
              <div class="flex flex-wrap items-start justify-between gap-3">
                <h1
                  :id="`product-title-${product.id}`"
                  class="text-xl font-bold leading-snug text-foreground sm:text-2xl"
                >
                  {{ product.name }}
                </h1>
                <span
                  :class="[
                    'inline-flex shrink-0 items-center gap-1.5 rounded-[4px] px-2.5 py-1 text-xs font-bold',
                    isOutOfStock
                      ? stockStatus.OUT_OF_STOCK.classes
                      : stockStatus[product.stockStatus].classes,
                  ]"
                >
                  <component
                    :is="
                      isOutOfStock ? stockStatus.OUT_OF_STOCK.icon : stockStatus[product.stockStatus].icon
                    "
                    :size="16"
                    :stroke-width="1.8"
                    aria-hidden="true"
                  />
                  {{
                    isOutOfStock
                      ? stockStatus.OUT_OF_STOCK.label
                      : stockStatus[product.stockStatus].label
                  }}
                </span>
              </div>

              <div class="flex flex-wrap items-baseline justify-between gap-2 rounded-lg border border-border bg-background px-4 py-3">
                <p class="text-2xl font-bold tabular-nums text-primary sm:text-3xl">
                  {{ currency.format(product.price) }}
                </p>
                <p
                  v-if="hasSizes && selectedSize"
                  class="text-xs font-semibold tabular-nums text-muted-foreground"
                >
                  {{ t('productDetail.availableCount', { count: remainingSizeStock }) }}
                </p>
              </div>
            </div>

            <fieldset v-if="hasSizes" class="grid gap-2">
              <legend class="text-sm font-semibold text-muted-foreground">
                {{ t('productDetail.sizeHeading') }}
              </legend>
              <div class="grid gap-2">
                <div role="radiogroup" :aria-label="t('productDetail.sizeHeading')" class="flex flex-wrap gap-2">
                  <button
                    v-for="size in sizes"
                    :key="size.id"
                    type="button"
                    role="radio"
                    :aria-checked="selectedSizeId === size.id"
                    :tabindex="selectedSizeId === size.id ? 0 : -1"
                    :disabled="size.availableQuantity <= 0 || product.stockStatus === 'OUT_OF_STOCK'"
                    :class="[
                      'min-h-10 min-w-12 rounded-md border px-4 py-2 text-sm font-semibold transition duration-150 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2',
                      selectedSizeId === size.id
                        ? 'border-primary bg-primary text-primary-foreground'
                        : 'border-border bg-card text-foreground hover:border-primary/50 hover:bg-secondary/60',
                      (size.availableQuantity <= 0 || product.stockStatus === 'OUT_OF_STOCK') &&
                        'cursor-not-allowed bg-muted/60 text-muted-foreground opacity-55 line-through',
                    ]"
                    @click="selectedSizeId = size.id"
                    @keydown="moveSizeSelection"
                  >
                    <span>{{ size.label }}</span>
                    <span v-if="size.availableQuantity <= 0" class="sr-only">
                      ({{ t('productDetail.sizeOutOfStock') }})
                    </span>
                  </button>
                </div>
                <p v-if="isOutOfStock" class="text-xs font-semibold text-destructive">
                  {{ t('productDetail.allSizesOutOfStock') }}
                </p>
                <p v-else-if="!selectedSize" class="text-xs font-medium text-muted-foreground">
                  {{ t('productDetail.sizeRequired') }}
                </p>
              </div>
            </fieldset>

            <div class="grid gap-2 sm:grid-cols-[7.5rem_1fr] sm:items-center sm:gap-4">
              <span id="detail-quantity-label" class="text-sm font-semibold text-muted-foreground">
                {{ t('productDetail.quantityHeading') }}
              </span>
              <div class="flex flex-wrap items-center gap-3">
                <div class="inline-flex w-fit items-center rounded-md border border-border bg-card">
                  <button
                    class="grid size-10 place-items-center rounded-l-md text-foreground transition duration-150 hover:bg-secondary focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-40"
                    type="button"
                    :disabled="quantity <= 1"
                    :aria-label="t('productDetail.decreaseQuantity')"
                    @click="decreaseQuantity"
                  >
                    <IconMinus :size="16" :stroke-width="1.8" aria-hidden="true" />
                  </button>
                  <span
                    aria-labelledby="detail-quantity-label"
                    class="min-w-12 border-x border-border px-2 text-center text-base font-semibold tabular-nums"
                  >
                    {{ quantity }}
                  </span>
                  <button
                    class="grid size-10 place-items-center rounded-r-md text-foreground transition duration-150 hover:bg-secondary focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-40"
                    type="button"
                    :disabled="!canAddToCart || quantity >= maxQuantity"
                    :aria-label="t('productDetail.increaseQuantity')"
                    @click="increaseQuantity"
                  >
                    <IconPlus :size="16" :stroke-width="1.8" aria-hidden="true" />
                  </button>
                </div>
                <p
                  v-if="hasSizes && selectedSize && remainingSizeStock === 0 && !isOutOfStock"
                  class="text-xs font-medium text-muted-foreground"
                >
                  {{ t('productDetail.maxInCart') }}
                </p>
              </div>
            </div>

            <div ref="inlineCtaSentinel" class="grid gap-3 border-t border-border pt-5 max-sm:pr-12">
              <div class="flex flex-wrap items-center gap-3">
                <Button
                  class="h-11 w-full px-6 text-base font-bold sm:w-auto sm:min-w-56"
                  type="button"
                  :disabled="!canAddToCart"
                  @click="addToCart"
                >
                  <IconShoppingCart :size="20" :stroke-width="1.8" aria-hidden="true" />
                  {{ isOutOfStock ? t('catalog.stock.OUT_OF_STOCK') : t('catalog.addToCart') }}
                </Button>
                <Button
                  v-if="cart.itemCount > 0"
                  class="h-11 w-full sm:w-auto"
                  type="button"
                  variant="outline"
                  @click="cartOpen = true"
                >
                  {{ t('productDetail.viewCart') }}
                </Button>
              </div>

              <div
                v-if="addedCount !== null"
                role="status"
                class="flex flex-wrap items-center justify-between gap-2 rounded-md border border-success/30 bg-success-muted px-4 py-2.5 text-sm font-semibold text-success"
              >
                <span class="flex items-center gap-1.5">
                  <IconCheck :size="16" :stroke-width="2" aria-hidden="true" />
                  {{ t('productDetail.addedToCart', { count: addedCount }) }}
                </span>
                <button
                  type="button"
                  class="rounded-sm font-bold underline hover:no-underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2"
                  @click="cartOpen = true"
                >
                  {{ t('productDetail.viewCart') }}
                </button>
              </div>
            </div>
          </div>
        </section>

        <section
          class="grid gap-3 rounded-lg border border-border bg-card p-4 shadow-[0_1px_2px_rgb(24_33_63/0.08)] sm:p-6"
          aria-labelledby="product-description-heading"
        >
          <h2 id="product-description-heading" class="text-lg font-semibold text-foreground">
            {{ t('productDetail.descriptionHeading') }}
          </h2>
          <p class="max-w-[68ch] whitespace-pre-line text-sm leading-relaxed text-muted-foreground sm:text-base">
            {{ product.description || t('catalog.productDialog.noDescription') }}
          </p>
        </section>

        <section
          v-if="relatedProducts.length > 0"
          class="grid gap-4 pt-2"
          aria-labelledby="related-products-heading"
        >
          <h2 id="related-products-heading" class="text-xl font-semibold text-primary">
            {{ t('productDetail.relatedTitle') }}
          </h2>
          <div class="grid grid-cols-2 gap-3 sm:gap-4 lg:grid-cols-4">
            <RouterLink
              v-for="related in relatedProducts"
              :key="related.id"
              :to="{ name: 'customer-product-detail', params: { id: related.id } }"
              class="group flex min-w-0 flex-col overflow-hidden rounded-lg border border-border bg-card shadow-[0_1px_2px_rgb(24_33_63/0.08)] transition duration-150 hover:border-primary/40 hover:shadow-[0_8px_24px_rgb(24_33_63/0.12)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2"
            >
              <div
                class="relative grid aspect-square place-items-center overflow-hidden border-b border-border"
                :class="related.imageUrl ? 'bg-card' : visualClass(related.id)"
              >
                <ProductImage :src="related.imageUrl" :name="related.name">
                  <IconPackage
                    class="relative"
                    :size="56"
                    :stroke-width="1.5"
                    aria-hidden="true"
                  />
                </ProductImage>
                <span
                  :class="[
                    'absolute left-2 top-2 flex items-center gap-1 rounded-[4px] px-2 py-1 text-xs font-bold sm:left-3 sm:top-3',
                    stockStatus[related.stockStatus].classes,
                  ]"
                >
                  <component
                    :is="stockStatus[related.stockStatus].icon"
                    :size="14"
                    :stroke-width="1.8"
                    aria-hidden="true"
                  />
                  {{ stockStatus[related.stockStatus].label }}
                </span>
              </div>
              <div class="flex flex-1 flex-col p-3 sm:p-4">
                <p class="line-clamp-2 min-h-10 text-sm font-semibold leading-snug text-foreground group-hover:text-primary sm:text-base">
                  {{ related.name }}
                </p>
                <p class="mt-2 text-base font-bold tabular-nums text-primary sm:text-lg">
                  {{ currency.format(related.price) }}
                </p>
              </div>
            </RouterLink>
          </div>
        </section>
      </template>
    </main>

    <div
      v-if="product && (!isInlineCtaVisible || cart.itemCount > 0)"
      class="fixed inset-x-0 bottom-0 z-20 border-t border-border bg-card/95 px-3 py-2.5 shadow-[0_-4px_16px_rgb(24_33_63/0.08)] backdrop-blur-sm sm:hidden"
    >
      <div v-if="!isInlineCtaVisible" class="flex items-center gap-2">
        <Button
          variant="outline"
          type="button"
          class="relative h-11 shrink-0 gap-1.5 px-3 font-bold text-primary"
          :aria-label="t('catalog.openCart')"
          @click="cartOpen = true"
        >
          <IconShoppingCart :size="20" :stroke-width="1.8" aria-hidden="true" />
          <span
            v-if="cart.itemCount > 0"
            class="grid size-5 place-items-center rounded-full bg-success text-xs font-bold tabular-nums text-white"
          >
            {{ cart.itemCount }}
          </span>
        </Button>
        <Button
          class="h-11 flex-1 font-bold"
          type="button"
          :disabled="!canAddToCart"
          :aria-label="
            isOutOfStock
              ? `${product.name} — ${t('catalog.stock.OUT_OF_STOCK')}`
              : t('productDetail.stickyAddToCart', { name: product.name })
          "
          @click="addToCart"
        >
          <IconShoppingCart :size="18" :stroke-width="1.8" aria-hidden="true" />
          {{ isOutOfStock ? t('catalog.stock.OUT_OF_STOCK') : t('catalog.addToCart') }}
        </Button>
      </div>
      <Button
        v-else-if="cart.itemCount > 0"
        class="h-11 w-full justify-between px-4 font-bold"
        type="button"
        @click="cartOpen = true"
      >
        <span>{{ t('catalog.viewCartBar', cart.itemCount) }}</span>
        <span class="tabular-nums">{{ currency.format(cartTotal) }}</span>
      </Button>
    </div>

    <Dialog v-if="activeImageUrl" v-model:open="imagePreviewOpen">
      <DialogContent :aria-describedby="undefined" class="max-w-2xl p-4 sm:p-6">
        <DialogHeader class="flex flex-row items-center justify-between gap-3">
          <DialogTitle class="truncate text-base font-semibold text-foreground">
            {{ product?.name }}
          </DialogTitle>
          <DialogClose as-child>
            <Button
              variant="outline"
              type="button"
              class="size-10 shrink-0 p-0"
              :aria-label="t('productDetail.closePreview')"
            >
              <IconX :size="18" :stroke-width="1.8" aria-hidden="true" />
            </Button>
          </DialogClose>
        </DialogHeader>
        <div class="relative aspect-square w-full overflow-hidden rounded-lg border border-border bg-card">
          <ProductImage :src="activeImageUrl" :name="product?.name ?? ''" eager />
          <template v-if="galleryImages.length > 1">
            <button
              type="button"
              class="absolute left-3 top-1/2 grid size-10 -translate-y-1/2 place-items-center rounded-full border border-border bg-card/90 text-foreground shadow-sm transition hover:bg-card focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary"
              :aria-label="t('productDetail.previousImage')"
              @click="stepImage(-1)"
            >
              <IconChevronLeft :size="20" :stroke-width="2" aria-hidden="true" />
            </button>
            <button
              type="button"
              class="absolute right-3 top-1/2 grid size-10 -translate-y-1/2 place-items-center rounded-full border border-border bg-card/90 text-foreground shadow-sm transition hover:bg-card focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary"
              :aria-label="t('productDetail.nextImage')"
              @click="stepImage(1)"
            >
              <IconChevronRight :size="20" :stroke-width="2" aria-hidden="true" />
            </button>
            <span
              class="absolute bottom-3 left-1/2 -translate-x-1/2 rounded-md bg-foreground/75 px-3 py-1 text-xs font-semibold tabular-nums text-background"
            >
              {{ activeImageIndex + 1 }} / {{ galleryImages.length }}
            </span>
          </template>
        </div>
      </DialogContent>
    </Dialog>

    <CartDrawer v-model:open="cartOpen" @checkout="openCheckout" />
  </div>
</template>
