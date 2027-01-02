import type { RouteRecordRaw } from 'vue-router'
import type { RoleKey } from '@/stores/appShell'

type RoleRoute = RouteRecordRaw & {
  meta: {
    role: RoleKey
    title: string
    description: string
  }
}

export const roleRoutes: RoleRoute[] = [
  {
    path: 'shop-owner/dashboard',
    name: 'shop-owner-dashboard',
    component: () => import('@/views/dashboard/DashboardView.vue'),
    meta: { role: 'shop-owner', title: 'Dashboard', description: 'Sales and inventory overview.' },
  },
  {
    path: 'shop-owner/chat-history',
    name: 'shop-owner-chat-history',
    component: () => import('@/views/chat/ChatHistoryView.vue'),
    meta: {
      role: 'shop-owner',
      title: 'Chat history',
      description: 'Review and export customer chatbot conversations.',
    },
  },
  {
    path: 'shop-owner/catalog-index',
    name: 'shop-owner-catalog-index',
    component: () => import('@/views/catalog/CatalogIndexView.vue'),
    meta: {
      role: 'shop-owner',
      title: 'Vector indexing',
      description: 'Schedule catalog vectorization and monitor indexing progress.',
    },
  },
  {
    path: 'shop-owner/products',
    name: 'shop-owner-products',
    component: () => import('@/views/catalog/ProductImagesView.vue'),
    meta: {
      role: 'shop-owner',
      title: 'Product images',
      description: 'Manage product images for the storefront.',
    },
  },
  {
    path: 'customer',
    name: 'customer',
    component: () => import('@/views/catalog/CatalogView.vue'),
    meta: {
      role: 'customer',
      title: 'Product catalog',
      description: 'Browse products currently available from ShopFlow.',
    },
  },
  {
    path: 'customer/products/:id',
    name: 'customer-product-detail',
    component: () => import('@/views/catalog/ProductDetailView.vue'),
    meta: {
      role: 'customer',
      title: 'Product details',
      description: 'Inspect product details, available sizes, and related items.',
    },
  },
  {
    path: 'warehouse',
    name: 'warehouse',
    component: () => import('@/views/inventory/InventoryView.vue'),
    meta: {
      role: 'warehouse',
      title: 'Warehouse',
      description: 'Prepare inventory, receiving and fulfillment workflows.',
    },
  },
  {
    path: 'warehouse/deliveries',
    name: 'warehouse-deliveries',
    component: () => import('@/views/delivery/DeliveryView.vue'),
    meta: {
      role: 'warehouse',
      title: 'Delivery management',
      description: 'Prepare and complete paid-order deliveries.',
    },
  },
  {
    path: 'warehouse/returns',
    name: 'warehouse-returns',
    component: () => import('@/views/returns/ReturnsView.vue'),
    meta: {
      role: 'warehouse',
      title: 'Return management',
      description: 'Process customer returns and restock approved items.',
    },
  },
  {
    path: 'shop-owner',
    name: 'shop-owner',
    component: () => import('@/views/delivery/DeliveryView.vue'),
    meta: {
      role: 'shop-owner',
      title: 'Delivery management',
      description: 'Review and advance paid-order deliveries.',
    },
  },
  {
    path: 'shop-owner/returns',
    name: 'shop-owner-returns',
    component: () => import('@/views/returns/ReturnsView.vue'),
    meta: {
      role: 'shop-owner',
      title: 'Return management',
      description: 'Review customer returns for delivered orders.',
    },
  },
]
