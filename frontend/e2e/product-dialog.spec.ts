import { expect, test } from '@playwright/test'
import { mockSession } from './session'

const name = '5 Tấm Màng lọc thô chắn bụi cho máy lọc không khí Sharp FZ-PF51F1 / FZ-PF80K1'
const description =
  'Lớp lọc thô giúp giữ bụi lớn trước khi không khí đi vào bộ lọc của máy. '.repeat(20) +
  'Đối chiếu kích thước trước khi chọn mua.'
const product = { id: 7, name, price: 100000, stockStatus: 'IN_STOCK', imageUrl: null }

for (const viewport of [
  { width: 1533, height: 696 },
  { width: 1366, height: 650 },
  { width: 390, height: 700 },
  { width: 360, height: 640 },
]) {
  test(`Long product details stay usable at ${viewport.width}x${viewport.height}`, async ({ page }) => {
    await page.setViewportSize(viewport)
    await page.addInitScript(() => localStorage.setItem('shopflow.locale', 'en'))
    await mockSession(page, null)
    await page.route(/\/api\/products(?:\?.*)?$/, (route) =>
      route.fulfill({ json: { items: [product], nextCursor: null } }),
    )
    await page.route('**/api/products/7', (route) =>
      route.fulfill({ json: { ...product, description } }),
    )
    await page.goto('/customer')
    await page.getByRole('link', { name: `View details for ${name}`, exact: true }).click()
    await expect(page).toHaveURL(/\/customer\/products\/7$/)
    await expect(page.getByRole('heading', { name, level: 1 })).toBeVisible()
    await expect(page.getByText(description, { exact: true })).toBeVisible()
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
    const add = page.getByRole('button', { name: 'Add to cart', exact: true })
    await add.scrollIntoViewIfNeeded()
    await expect(add).toBeInViewport({ ratio: 1 })
    await add.click()
    await page.getByRole('button', { name: 'Open cart', exact: true }).click()
    await expect(page.getByRole('dialog').getByText(name, { exact: true })).toBeVisible()
  })
}

test('Failed product details show a usable return to catalog', async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 640 })
  await page.addInitScript(() => localStorage.setItem('shopflow.locale', 'en'))
  await mockSession(page, null)
  await page.route('**/api/products/7', (route) =>
    route.fulfill({ status: 500, json: { message: 'Product unavailable' } }),
  )
  await page.goto('/customer/products/7')
  await expect(page.getByRole('alert')).toBeVisible()
  await expect(page.getByRole('link', { name: 'Back to catalog' }).first()).toBeVisible()
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
})
