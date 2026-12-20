import { expect, test } from '@playwright/test'
import { mockSession } from './session'

const sizedProduct = {
  id: 10,
  name: 'Classic Cotton Tee',
  price: 250000,
  stockStatus: 'IN_STOCK',
  imageUrl: null,
  description: 'Breathable everyday cotton tee.',
  sizes: [
    { id: 101, label: 'S', availableQuantity: 0 },
    { id: 102, label: 'M', availableQuantity: 3 },
    { id: 103, label: 'L', availableQuantity: 2 },
  ],
  relatedProducts: [
    {
      id: 20,
      name: 'Canvas Tote Bag',
      price: 150000,
      stockStatus: 'IN_STOCK',
      imageUrl: null,
    },
  ],
}

const unsizedProduct = {
  id: 20,
  name: 'Canvas Tote Bag',
  price: 150000,
  stockStatus: 'IN_STOCK',
  imageUrl: null,
  description: null,
}

test('Navigates from catalog to product detail, selects distinct sizes, navigates related products, and checks out with sizeId', async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 })
  await page.addInitScript(() => localStorage.setItem('shopflow.locale', 'en'))
  await mockSession(page, 'CUSTOMER')

  await page.route(/\/api\/products(?:\?.*)?$/, (route) =>
    route.fulfill({
      json: {
        items: [
          {
            id: sizedProduct.id,
            name: sizedProduct.name,
            price: sizedProduct.price,
            stockStatus: sizedProduct.stockStatus,
            imageUrl: sizedProduct.imageUrl,
          },
          {
            id: unsizedProduct.id,
            name: unsizedProduct.name,
            price: unsizedProduct.price,
            stockStatus: unsizedProduct.stockStatus,
            imageUrl: unsizedProduct.imageUrl,
          },
        ],
        nextCursor: null,
      },
    }),
  )
  await page.route('**/api/products/10', (route) => route.fulfill({ json: sizedProduct }))
  await page.route('**/api/products/20', (route) => route.fulfill({ json: unsizedProduct }))
  await page.route('**/api/auth/account', (route) =>
    route.fulfill({
      json: {
        displayName: 'Buyer',
        email: 'buyer@example.com',
        capabilities: { manageDelivery: false, changePassword: true, setPassword: false },
      },
    }),
  )

  await page.goto('/customer')
  await page.getByRole('link', { name: `Open product page for ${sizedProduct.name}`, exact: true }).click()
  await expect(page).toHaveURL(/\/customer\/products\/10$/)
  await expect(page.getByRole('heading', { name: sizedProduct.name, level: 1 })).toBeVisible()
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)

  const sizeS = page.getByRole('radio', { name: /S/ })
  const sizeM = page.getByRole('radio', { name: 'M', exact: true })
  const sizeL = page.getByRole('radio', { name: 'L', exact: true })

  await expect(sizeS).toBeDisabled()
  await expect(sizeM).toHaveAttribute('aria-checked', 'true')
  await expect(page.getByText('3 available')).toBeVisible()
  await sizeM.focus()
  await page.keyboard.press('ArrowRight')
  await expect(sizeL).toBeFocused()
  await expect(sizeL).toHaveAttribute('aria-checked', 'true')
  await page.keyboard.press('ArrowLeft')
  await expect(sizeM).toBeFocused()

  await page.getByRole('button', { name: 'Increase quantity', exact: true }).click()
  await page.getByRole('button', { name: 'Add to cart', exact: true }).click()
  await expect(page.getByRole('status')).toContainText('Added 2 to cart.')

  await sizeL.click()
  await expect(sizeL).toHaveAttribute('aria-checked', 'true')
  await expect(page.getByText('2 available')).toBeVisible()
  await page.getByRole('button', { name: 'Add to cart', exact: true }).click()

  // Navigate to related unsized product (omits sizes & relatedProducts, null description)
  await page.getByRole('link', { name: /Canvas Tote Bag/ }).click()
  await expect(page).toHaveURL(/\/customer\/products\/20$/)
  await expect(page.getByRole('heading', { name: unsizedProduct.name, level: 1 })).toBeVisible()
  await expect(page.getByText('No product description yet.')).toBeVisible()
  await expect(page.getByRole('radiogroup')).toHaveCount(0)
  await page.getByRole('button', { name: 'Add to cart', exact: true }).click()

  const savedCart = await page.evaluate(() => JSON.parse(localStorage.getItem('shopflow.cart.v1')!))
  expect(savedCart.version).toBe(1)
  expect(savedCart.items).toHaveLength(3)
  expect(savedCart.items).toEqual(
    expect.arrayContaining([
      { productId: 10, sizeId: 102, quantity: 2 },
      { productId: 10, sizeId: 103, quantity: 1 },
      { productId: 20, quantity: 1 },
    ]),
  )

  await page.getByRole('button', { name: 'Open cart', exact: true }).click()
  const cartDialog = page.getByRole('dialog')
  await expect(cartDialog.getByText('4 products selected')).toBeVisible()
  await expect(cartDialog.getByText('Size: M')).toBeVisible()
  await expect(cartDialog.getByText('Size: L')).toBeVisible()

  await cartDialog.getByRole('button', { name: 'Proceed to checkout' }).click()
  await expect(page).toHaveURL(/\/customer\?checkout=1$/)
  const checkoutDialog = page.getByRole('dialog', { name: 'Checkout', exact: true })
  await expect(checkoutDialog).toBeVisible()
  await expect(checkoutDialog.getByText('Size: M')).toBeVisible()
  await expect(checkoutDialog.getByText('Size: L')).toBeVisible()

  let submittedItems: unknown = null
  await page.route('**/api/orders', (route) => {
    const body = route.request().postDataJSON()
    submittedItems = body.items
    return route.fulfill({
      status: 201,
      json: {
        id: 55,
        orderRef: 'order-ref-55',
        status: 'PENDING_PAYMENT',
        deliveryStatus: 'NONE',
        paymentMethod: 'CARD',
        totalAmount: 900000,
        customer: body.customer,
        shippingAddress: body.shippingAddress,
        items: [],
        createdAt: '2026-12-07T00:00:00Z',
      },
    })
  })

  await page.getByLabel('Customer name').fill('Buyer')
  await page.getByLabel('Receiver name').fill('Receiver')
  await page.getByLabel('Receiver phone').fill('0900000000')
  await page.getByLabel('Address').fill('1 Test Street')
  await page.getByLabel('Province/City').fill('Test City')
  await page.getByRole('button', { name: 'Place order', exact: true }).click()

  await expect(page.getByRole('button', { name: 'Pay', exact: true })).toBeVisible()
  expect(submittedItems).toHaveLength(3)
  expect(submittedItems).toEqual(
    expect.arrayContaining([
      { productId: 10, quantity: 2, sizeId: 102 },
      { productId: 10, quantity: 1, sizeId: 103 },
      { productId: 20, quantity: 1 },
    ]),
  )
})

test('Handles out-of-stock sizes, invalid route IDs, and Vietnamese locale cleanly', async ({
  page,
}) => {
  await page.addInitScript(() => localStorage.setItem('shopflow.locale', 'vi'))
  await mockSession(page, null)
  await page.route('**/api/products/30', (route) =>
    route.fulfill({
      json: {
        id: 30,
        name: 'Áo khoác gió',
        price: 450000,
        stockStatus: 'IN_STOCK',
        imageUrl: null,
        description: 'Chống gió nhẹ.',
        sizes: [{ id: 301, label: 'XL', availableQuantity: 0 }],
      },
    }),
  )

  await page.goto('/customer/products/invalid-id')
  await expect(page.getByRole('alert')).toContainText('Không thể tải sản phẩm')
  await expect(
    page.getByRole('alert').getByRole('link', { name: 'Quay lại danh mục' }),
  ).toBeVisible()

  await page.goto('/customer/products/30')
  await expect(page.getByRole('heading', { name: 'Áo khoác gió', level: 1 })).toBeVisible()
  await expect(page.getByText('Tất cả kích cỡ hiện đã hết hàng.')).toBeVisible()
  await expect(page.getByRole('button', { name: 'Hết hàng', exact: true })).toBeDisabled()
})

test('Catalog card click and sized quick-add navigate to product detail without adding unsized item', async ({
  page,
}) => {
  await page.addInitScript(() => localStorage.setItem('shopflow.locale', 'en'))
  await mockSession(page, null)

  await page.route(/\/api\/products(?:\?.*)?$/, (route) =>
    route.fulfill({
      json: {
        items: [
          {
            id: sizedProduct.id,
            name: sizedProduct.name,
            price: sizedProduct.price,
            stockStatus: sizedProduct.stockStatus,
            imageUrl: sizedProduct.imageUrl,
          },
        ],
        nextCursor: null,
      },
    }),
  )
  await page.route('**/api/products/10', (route) => route.fulfill({ json: sizedProduct }))

  await page.goto('/customer')
  await page.getByRole('link', { name: `View details for ${sizedProduct.name}`, exact: true }).click()
  await expect(page).toHaveURL(/\/customer\/products\/10$/)

  await page.goto('/customer')
  await page
    .locator('article')
    .filter({ hasText: sizedProduct.name })
    .getByRole('button', { name: 'Add to cart', exact: true })
    .click()
  await expect(page).toHaveURL(/\/customer\/products\/10$/)
  expect(await page.evaluate(() => localStorage.getItem('shopflow.cart.v1'))).toBeNull()
})

for (const width of [390, 1440]) {
  test('Chat and scroll across catalog and detail at ' + width, async ({ page }) => {
    await page.setViewportSize({ width, height: 700 })
    await mockSession(page, null)
    await page.addInitScript(() => localStorage.setItem('shopflow.locale', 'en'))
    const items = Array.from({ length: 20 }, (_, i) => ({
      ...unsizedProduct,
      id: 100 + i,
      name: 'Item ' + i,
    }))
    await page.route(/\/api\/products(?:\?.*)?$/, (route) =>
      route.fulfill({ json: { items: [...items, sizedProduct], nextCursor: null } }),
    )
    await page.route('**/api/products/10', (route) => route.fulfill({ json: sizedProduct }))
    await page.route('**/api/products/20', (route) => route.fulfill({ json: unsizedProduct }))
    const requests: { history: { content: string }[] }[] = []
    await page.route('**/api/chat/messages', (route) => {
      requests.push(route.request().postDataJSON())
      return route.fulfill({ json: { reply: 'Tư vấn', products: [] } })
    })
    await page.goto('/customer')
    await page.getByTestId('chat-open').click()
    const turns = ['Dưới 4 triệu', 'Phòng ngủ', 'Phòng 20m²']
    for (const [index, question] of turns.entries()) {
      await page.locator('#chat-question').fill(question)
      await page.locator('#chat-question').press('Enter')
      await expect(page.getByTestId('chat-assistant')).toHaveCount(index + 1)
    }
    await page.keyboard.press('Escape')
    const link = page.getByRole('link', { name: 'Open product page for Classic Cotton Tee' })
    await link.scrollIntoViewIfNeeded()
    expect(await page.evaluate(() => scrollY)).toBeGreaterThan(0)
    await link.click()
    for (const item of [sizedProduct, unsizedProduct]) {
      if (item.id === 20) await page.getByRole('link', { name: /Canvas Tote Bag/ }).click()
      await expect(page.getByRole('heading', { level: 1, name: item.name })).toBeVisible()
      await expect.poll(() => page.evaluate(() => scrollY)).toBe(0)
      const chat = page.getByTestId('chat-open')
      if (width === 390 && item.id === 10) {
        const bar = page.locator('div.fixed.bottom-0').first()
        await expect(bar).toBeVisible()
        const inline = page.getByRole('button', { name: 'Add to cart', exact: true })
        const inlineBox = (await inline.boundingBox())!
        const box = (await chat.boundingBox())!
        expect(inlineBox.x + inlineBox.width).toBeLessThanOrEqual(box.x)
        expect(box.y + box.height).toBeLessThanOrEqual((await bar.boundingBox())!.y)
      }
      await chat.click()
      await expect(page.getByTestId('chat-user').first()).toContainText('Dưới 4 triệu')
      await page.locator('#chat-question').fill('Details?')
      await page.locator('#chat-question').press('Enter')
      await expect(page.getByTestId('chat-assistant')).toHaveCount(item.id === 10 ? 4 : 5)
      const history = requests.at(-1)!.history
      expect(history).toHaveLength(6)
      if (item.id === 10) {
        turns.forEach((turn, i) => expect(history[i * 2]!.content).toContain(turn))
      } else {
        expect(JSON.stringify(history)).not.toContain(sizedProduct.name)
      }
      expect(history[4]!.content).toContain(item.name)
      await page.keyboard.press('Escape')
    }
  })
}
