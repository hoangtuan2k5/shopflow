import { expect, test } from '@playwright/test'
import { mockSession } from './session'

test('does not add more than the remaining stock when the same size is added twice', async ({
  page,
}) => {
  await page.addInitScript(() => localStorage.setItem('shopflow.locale', 'en'))
  await mockSession(page, 'CUSTOMER')
  await page.route(/\/api\/products(?:\?.*)?$/, (route) =>
    route.fulfill({ json: { items: [], nextCursor: null } }),
  )
  await page.route('**/api/products/10', (route) =>
    route.fulfill({
      json: {
        id: 10,
        name: 'Shirt',
        price: 100000,
        stockStatus: 'IN_STOCK',
        imageUrl: null,
        description: null,
        sizes: [{ id: 102, label: 'M', availableQuantity: 3 }],
        relatedProducts: [],
      },
    }),
  )
  await page.goto('/customer/products/10')
  await page.getByRole('button', { name: 'Increase quantity', exact: true }).click()
  await page.getByRole('button', { name: 'Add to cart', exact: true }).click()
  await expect(page.getByRole('button', { name: 'Add to cart', exact: true })).toBeDisabled()
  const saved = await page.evaluate(() => JSON.parse(localStorage.getItem('shopflow.cart.v1')!))
  expect(saved.items).toEqual([{ productId: 10, sizeId: 102, quantity: 2 }])
  await expect(page.getByText('1 available')).toBeVisible()
  await page.getByRole('button', { name: 'Decrease quantity', exact: true }).click()
  await page.getByRole('button', { name: 'Add to cart', exact: true }).click()
  const updated = await page.evaluate(() => JSON.parse(localStorage.getItem('shopflow.cart.v1')!))
  expect(updated.items).toEqual([{ productId: 10, sizeId: 102, quantity: 3 }])
  await page.getByRole('button', { name: 'Open cart', exact: true }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'Proceed to checkout' }).click()
  const checkout = page.getByRole('dialog', { name: 'Checkout', exact: true })
  await expect(checkout.getByRole('button', { name: 'Increase quantity of Shirt' })).toBeDisabled()
})

test('a saved size that no longer exists cannot be checked out', async ({ page }) => {
  await page.addInitScript(() => {
    localStorage.setItem('shopflow.locale', 'en')
    localStorage.setItem(
      'shopflow.cart.v1',
      JSON.stringify({ version: 1, items: [{ productId: 10, sizeId: 102, quantity: 1 }] }),
    )
  })
  await mockSession(page, 'CUSTOMER')
  const product = {
    id: 10,
    name: 'Shirt',
    price: 100000,
    stockStatus: 'IN_STOCK',
    imageUrl: null,
    description: null,
    sizes: [],
    relatedProducts: [],
  }
  await page.route(/\/api\/products(?:\?.*)?$/, (route) =>
    route.fulfill({ json: { items: [product], nextCursor: null } }),
  )
  await page.route('**/api/products/10', (route) => route.fulfill({ json: product }))
  await page.goto('/customer')
  await page.getByRole('button', { name: 'Open cart', exact: true }).click()
  const cart = page.getByRole('dialog', { name: 'Cart', exact: true })
  await expect(cart.getByRole('alert')).toContainText('Some items could not be loaded')
  await expect(cart.getByRole('button', { name: 'Proceed to checkout' })).toBeDisabled()
})

test('mobile sticky action adds the selected size while reading product details', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 })
  await page.addInitScript(() => localStorage.setItem('shopflow.locale', 'en'))
  await mockSession(page, 'CUSTOMER')
  await page.route('**/api/products/10', (route) =>
    route.fulfill({
      json: {
        id: 10,
        name: 'Shirt',
        price: 100000,
        stockStatus: 'IN_STOCK',
        imageUrl: null,
        description: 'Details '.repeat(300),
        sizes: [{ id: 102, label: 'M', availableQuantity: 3 }],
        relatedProducts: [],
      },
    }),
  )
  await page.goto('/customer/products/10')
  await page.getByRole('heading', { name: 'Product description' }).scrollIntoViewIfNeeded()
  await page.evaluate(() => window.scrollTo(0, document.body.scrollHeight))
  await page.getByRole('button', { name: 'Add Shirt to cart', exact: true }).click()
  const saved = await page.evaluate(() => JSON.parse(localStorage.getItem('shopflow.cart.v1')!))
  expect(saved.items).toEqual([{ productId: 10, sizeId: 102, quantity: 1 }])
})
