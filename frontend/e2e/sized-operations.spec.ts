import { expect, test } from '@playwright/test'
import { mockSession } from './session'

test.beforeEach(async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem('shopflow.locale', 'en'))
  await mockSession(page, 'WAREHOUSE')
})

test('Inventory distinguishes size rows, passes sizeId on adjust and receive, and preserves unsized behavior', async ({
  page,
}) => {
  let inventory = [
    {
      productId: 10,
      sizeId: 101,
      sizeLabel: 'M',
      productName: 'Classic Cotton Tee',
      onHandStock: 8,
      reservedStock: 2,
      availableStock: 6,
      lowStockThreshold: 5,
      lowStock: false,
    },
    {
      productId: 10,
      sizeId: 102,
      sizeLabel: 'L',
      productName: 'Classic Cotton Tee',
      onHandStock: 4,
      reservedStock: 1,
      availableStock: 3,
      lowStockThreshold: 5,
      lowStock: true,
    },
    {
      productId: 20,
      sizeId: null,
      sizeLabel: null,
      productName: 'Canvas Tote Bag',
      onHandStock: 10,
      reservedStock: 0,
      availableStock: 10,
      lowStockThreshold: null,
      lowStock: false,
    },
  ]

  await page.route('**/api/inventory', (route) => route.fulfill({ json: inventory }))
  await page.route('**/api/inventory/10/adjustments', async (route) => {
    expect(route.request().postDataJSON()).toEqual({
      delta: -2,
      reason: 'Damaged',
      sizeId: 101,
    })
    const updated = {
      ...inventory[0]!,
      onHandStock: 6,
      availableStock: 4,
      lowStock: true,
    }
    inventory = [updated, inventory[1]!, inventory[2]!]
    await route.fulfill({ json: updated })
  })
  await page.route('**/api/receivings', async (route) => {
    expect(route.request().postDataJSON()).toEqual({
      productId: 10,
      sizeId: 102,
      quantity: 5,
      supplierName: null,
      note: null,
    })
    const updated = {
      ...inventory[1]!,
      onHandStock: 9,
      availableStock: 8,
      lowStock: false,
    }
    inventory = [inventory[0]!, updated, inventory[2]!]
    await route.fulfill({
      json: {
        id: 77,
        productId: 10,
        sizeId: 102,
        sizeLabel: 'L',
        productName: 'Classic Cotton Tee',
        quantity: 5,
        supplierName: null,
        note: null,
        createdAt: '2026-12-07T00:00:00Z',
        createdBy: null,
        onHandStock: 9,
        reservedStock: 1,
        availableStock: 8,
      },
    })
  })

  await page.goto('/warehouse')
  const rows = page.getByRole('list', { name: 'Inventory products' }).getByRole('listitem')
  await expect(rows).toHaveCount(3)
  await expect(rows.nth(0)).toContainText('Size M')
  await expect(rows.nth(1)).toContainText('Size L')
  await expect(rows.nth(2)).toContainText('Canvas Tote Bag')

  await rows.nth(0).getByRole('button', { name: 'Adjust' }).click()
  const adjustDialog = page.getByRole('dialog')
  await expect(adjustDialog).toContainText('Classic Cotton Tee (M)')
  await adjustDialog.getByLabel('Stock change').fill('-2')
  await adjustDialog.getByLabel('Reason').fill('Damaged')
  await adjustDialog.getByRole('button', { name: 'Save adjustment' }).click()
  await expect(page.getByRole('status')).toHaveText('Classic Cotton Tee (M) stock updated.')
  await expect(rows.nth(0)).toContainText('Low stock')
  await expect(rows.nth(1)).toContainText('4')

  await rows.nth(1).getByRole('button', { name: 'Receive stock' }).click()
  const receiveDialog = page.getByRole('dialog')
  await expect(receiveDialog).toContainText('Classic Cotton Tee (L)')
  await receiveDialog.getByLabel('Quantity').fill('5')
  await receiveDialog.getByRole('button', { name: 'Receive stock' }).click()
  await expect(page.getByRole('status')).toHaveText(
    'Received 5 units for Classic Cotton Tee (L).',
  )
  await expect(rows.nth(1)).toContainText('9')
  await expect(rows.nth(1)).not.toContainText('Low stock')
})

test('Delivery and returns display size labels alongside product names', async ({ page }) => {
  await page.route('**/api/deliveries', (route) =>
    route.fulfill({
      json: [
        {
          orderId: 501,
          orderStatus: 'PAID',
          deliveryStatus: 'PREPARING',
          receiverName: 'Linh',
          city: 'Hanoi',
          totalAmount: 500000,
          createdAt: '2026-12-07T00:00:00Z',
          items: [
            {
              productId: 10,
              sizeId: 101,
              sizeLabel: 'M',
              productName: 'Classic Cotton Tee',
              quantity: 1,
            },
            {
              productId: 10,
              sizeId: 102,
              sizeLabel: 'L',
              productName: 'Classic Cotton Tee',
              quantity: 2,
            },
          ],
          history: [],
        },
      ],
    }),
  )

  await page.goto('/warehouse/deliveries')
  await expect(page.getByText('Classic Cotton Tee (M)')).toBeVisible()
  await expect(page.getByText('Classic Cotton Tee (L)')).toBeVisible()

  await page.route('**/api/returns', (route) =>
    route.fulfill({
      json: [
        {
          id: 88,
          orderId: 501,
          status: 'APPROVED',
          reason: 'Too small',
          restockable: true,
          createdAt: '2026-12-07T00:00:00Z',
          updatedAt: '2026-12-07T00:00:00Z',
          items: [
            {
              orderItemId: 901,
              productId: 10,
              sizeId: 101,
              sizeLabel: 'M',
              productName: 'Classic Cotton Tee',
              quantity: 1,
            },
          ],
        },
      ],
    }),
  )
  await page.route('**/api/returns/orders', (route) =>
    route.fulfill({
      json: [
        {
          orderId: 501,
          receiverName: 'Linh',
          city: 'Hanoi',
          totalAmount: 500000,
          createdAt: '2026-12-07T00:00:00Z',
          items: [
            {
              orderItemId: 902,
              productId: 10,
              sizeId: 102,
              sizeLabel: 'L',
              productName: 'Classic Cotton Tee',
              quantity: 2,
              returnedQuantity: 0,
              returnableQuantity: 2,
            },
          ],
        },
      ],
    }),
  )

  await page.goto('/warehouse/returns')
  await expect(page.getByText('Classic Cotton Tee (M)')).toBeVisible()
  await page.getByRole('button', { name: 'Restock items' }).click()
  await expect(page.getByRole('dialog').getByText('Classic Cotton Tee (M)')).toBeVisible()
  await page.getByRole('dialog').getByRole('button', { name: 'Cancel' }).click()

  await page.getByRole('button', { name: 'New return' }).click()
  await page.getByLabel('Delivered order').selectOption('501')
  await expect(page.getByRole('dialog').getByText('Classic Cotton Tee (L)')).toBeVisible()
})
