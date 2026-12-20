<script setup lang="ts">
import { computed, ref, watchEffect } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import AppContent from '@/components/layout/AppContent.vue'
import AppHeader from '@/components/layout/AppHeader.vue'
import AppSidebar from '@/components/layout/AppSidebar.vue'
import { type RoleKey, useAppShellStore } from '@/stores/appShell'
import ProductAdvisoryChat from '@/components/catalog/ProductAdvisoryChat.vue'

const router = useRouter()
const storefront = ref<{ productName?: string; openProduct?: (id: number) => void }>()
function showProduct(id: number) {
  if (storefront.value?.openProduct) storefront.value.openProduct(id)
  else void router.push({ name: 'customer-product-detail', params: { id } })
}
const route = useRoute()
const appShell = useAppShellStore()

const currentRole = computed(() => route.meta.role as RoleKey | undefined)

watchEffect(() => {
  if (currentRole.value) {
    appShell.setActiveRole(currentRole.value)
  }
})
</script>

<template>
  <div v-if="currentRole === 'customer'" class="min-h-screen bg-background text-foreground">
    <RouterView v-slot="{ Component }">
      <component :is="Component" ref="storefront" />
    </RouterView>
    <ProductAdvisoryChat
      :on-detail="route.name === 'customer-product-detail'"
      :product-name="storefront?.productName"
      @product="showProduct"
    />
  </div>
  <div v-else class="min-h-screen bg-background text-foreground">
    <AppHeader />
    <div
      class="mx-auto grid min-h-[calc(100vh-4rem)] max-w-7xl grid-cols-1 lg:grid-cols-[16rem_1fr]"
    >
      <AppSidebar />
      <AppContent />
    </div>
  </div>
</template>
