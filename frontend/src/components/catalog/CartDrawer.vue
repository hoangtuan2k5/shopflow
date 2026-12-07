<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import {
  IconArrowRight,
  IconMinus,
  IconPackage,
  IconPlus,
  IconShoppingCart,
  IconTrash,
  IconX,
} from '@tabler/icons-vue'
import { useCartStore } from '@/stores/cart'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogTitle,
} from '@/components/ui/dialog'
import ProductImage from './ProductImage.vue'

defineProps<{
  open: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  checkout: []
}>()

const { t } = useI18n()
const cart = useCartStore()

const productVisuals = [
  'from-[#dce9ff] to-[#eef4ff] text-[#28558d]',
  'from-[#d7f4eb] to-[#ecfbf7] text-[#008169]',
  'from-[#eadcf8] to-[#f6effd] text-[#70499b]',
]

const currency = new Intl.NumberFormat('vi-VN', {
  style: 'currency',
  currency: 'VND',
})

function visualClass(productId: number) {
  return productVisuals[Math.abs(productId) % productVisuals.length]
}

const cartTotal = computed(() =>
  cart.lines.reduce((total, line) => total + line.product.price * line.quantity, 0),
)

function issueLabel(productId: number, sizeId: number | null) {
  const product = cart.products[productId]
  const name = product?.name ?? `#${productId}`
  if (sizeId === null) return name
  const size =
    product && 'sizes' in product && Array.isArray(product.sizes)
      ? product.sizes.find((candidate) => candidate.id === sizeId)
      : null
  return `${name} (${t('productDetail.sizeLabel', { label: size?.label ?? `#${sizeId}` })})`
}
</script>

<template>
  <Dialog :open="open" @update:open="(value) => emit('update:open', value)">
    <DialogContent
      class="left-auto right-0 top-0 grid h-dvh w-[min(100%,29rem)] translate-x-0 translate-y-0 grid-rows-[auto_1fr_auto] gap-0 rounded-none border-y-0 border-r-0 p-0"
    >
      <div class="flex items-start justify-between border-b border-border p-5 text-left">
        <div>
          <p class="text-xs font-black uppercase tracking-[0.16em] text-success">
            {{ t('catalog.cartPanel.kicker') }}
          </p>
          <DialogTitle class="mt-1 text-2xl text-primary">
            {{ t('catalog.cartPanel.title') }}
          </DialogTitle>
          <DialogDescription>
            {{ t('catalog.cartPanel.itemsSelected', cart.itemCount) }}
          </DialogDescription>
          <p v-if="cart.storageWarning" class="mt-2 text-sm text-destructive" role="alert">
            {{ t('cartPersistence.storageWarning') }}
          </p>
          <p v-if="cart.quantityWarning" class="mt-2 text-sm text-destructive" role="alert">
            {{ t('cartPersistence.quantityWarning') }}
          </p>
        </div>
        <DialogClose as-child>
          <Button
            class="size-10 shrink-0 p-0"
            variant="outline"
            :aria-label="t('catalog.cartPanel.close')"
          >
            <IconX :size="20" :stroke-width="1.8" aria-hidden="true" />
          </Button>
        </DialogClose>
      </div>

      <div v-if="cart.itemCount === 0" class="grid place-items-center p-8 text-center">
        <div>
          <IconShoppingCart
            class="mx-auto text-muted-foreground"
            :size="42"
            :stroke-width="1.5"
            aria-hidden="true"
          />
          <p class="mt-3 font-bold">{{ t('catalog.cartPanel.emptyTitle') }}</p>
          <p class="mt-1 text-sm text-muted-foreground">{{ t('catalog.cartPanel.emptyHint') }}</p>
        </div>
      </div>
      <div v-else class="overflow-y-auto px-5">
        <p v-if="cart.loading" class="py-4 text-sm" role="status">
          {{ t('cartPersistence.refreshing') }}
        </p>
        <div
          v-else-if="cart.issues.length"
          class="my-4 rounded-lg border border-destructive/30 p-3 text-sm"
          role="alert"
        >
          <p>{{ t('cartPersistence.unavailable') }}</p>
          <ul class="mt-2 grid gap-2">
            <li
              v-for="issue in cart.issues"
              :key="issue.key"
              class="flex items-center justify-between gap-2"
            >
              <span>{{ issueLabel(issue.productId, issue.sizeId) }}</span>
              <Button
                variant="outline"
                size="sm"
                @click="cart.remove(issue.productId, issue.sizeId)"
              >
                {{ t('cartPersistence.remove') }}
              </Button>
            </li>
          </ul>
          <Button class="mt-3" variant="outline" size="sm" @click="cart.refresh()">{{
            t('cartPersistence.retry')
          }}</Button>
        </div>
        <article
          v-for="line in cart.lines"
          :key="line.key"
          class="grid grid-cols-[4.5rem_1fr_auto] gap-3 border-b border-border py-5"
        >
          <div
            class="relative grid size-[4.5rem] place-items-center overflow-hidden rounded-lg bg-gradient-to-br"
            :class="visualClass(line.product.id)"
          >
            <ProductImage :src="line.product.imageUrl" :name="line.product.name">
              <IconPackage :size="30" :stroke-width="1.5" aria-hidden="true" />
            </ProductImage>
          </div>
          <div class="min-w-0">
            <p class="truncate font-bold">{{ line.product.name }}</p>
            <p v-if="line.sizeId !== null" class="mt-0.5 text-xs font-semibold text-muted-foreground">
              {{ t('productDetail.sizeLabel', { label: line.size?.label ?? `#${line.sizeId}` }) }}
            </p>
            <p class="mt-1 text-sm text-muted-foreground">
              {{ currency.format(line.product.price) }}
            </p>
            <div class="mt-3 inline-flex items-center rounded-md border border-border">
              <button
                class="grid size-8 place-items-center disabled:opacity-40"
                type="button"
                :disabled="line.quantity <= 1"
                :aria-label="t('catalog.cartPanel.decrease', { name: line.product.name })"
                @click="cart.update(line.product.id, line.quantity - 1, line.sizeId)"
              >
                <IconMinus :size="15" :stroke-width="2" aria-hidden="true" />
              </button>
              <span class="min-w-8 text-center text-sm font-bold">{{ line.quantity }}</span>
              <button
                class="grid size-8 place-items-center disabled:opacity-40"
                type="button"
                :disabled="line.size !== null && line.quantity >= line.size.availableQuantity"
                :aria-label="t('catalog.cartPanel.increase', { name: line.product.name })"
                @click="cart.update(line.product.id, line.quantity + 1, line.sizeId)"
              >
                <IconPlus :size="15" :stroke-width="2" aria-hidden="true" />
              </button>
            </div>
          </div>
          <button
            class="self-start rounded-md p-2 text-destructive hover:bg-destructive-muted"
            type="button"
            :aria-label="t('catalog.cartPanel.remove', { name: line.product.name })"
            @click="cart.remove(line.product.id, line.sizeId)"
          >
            <IconTrash :size="18" :stroke-width="1.8" aria-hidden="true" />
          </button>
        </article>
      </div>

      <footer class="border-t border-border bg-secondary/30 p-5">
        <div class="flex items-end justify-between gap-4">
          <span class="text-sm text-muted-foreground">{{ t('catalog.cartPanel.subtotal') }}</span>
          <strong class="whitespace-nowrap text-2xl font-black text-primary">
            {{ currency.format(cartTotal) }}
          </strong>
        </div>
        <Button
          class="mt-4 h-12 w-full bg-success font-black hover:bg-success/90"
          type="button"
          :disabled="cart.lines.length === 0 || cart.loading || cart.issues.length > 0"
          @click="emit('checkout')"
        >
          {{ t('catalog.cartPanel.checkout') }}
          <IconArrowRight :size="18" :stroke-width="1.8" aria-hidden="true" />
        </Button>
      </footer>
    </DialogContent>
  </Dialog>
</template>
