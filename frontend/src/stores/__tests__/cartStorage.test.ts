import assert from 'node:assert/strict'
import test from 'node:test'
import { cartLineKey, parseSavedCart, serializeCart } from '../cartStorage.ts'

test('parses and serializes v1 cart with unsized and distinct sized items', () => {
  const raw = JSON.stringify({
    version: 1,
    items: [
      { productId: 1, quantity: 2 },
      { productId: 2, sizeId: 10, quantity: 1 },
      { productId: 2, sizeId: 11, quantity: 3 },
    ],
  })

  const parsed = parseSavedCart(raw)
  assert.deepEqual(Object.keys(parsed), ['1', '2:10', '2:11'])
  assert.equal(parsed[cartLineKey(1)]?.sizeId, null)
  assert.equal(parsed[cartLineKey(2, 10)]?.quantity, 1)
  assert.equal(parsed[cartLineKey(2, 11)]?.quantity, 3)

  const roundTrip = JSON.parse(serializeCart(parsed))
  assert.deepEqual(roundTrip, {
    version: 1,
    items: [
      { productId: 1, quantity: 2 },
      { productId: 2, sizeId: 10, quantity: 1 },
      { productId: 2, sizeId: 11, quantity: 3 },
    ],
  })
  assert.equal('sizeId' in roundTrip.items[0], false)
})

test('rejects duplicate productId+sizeId or invalid sizeId values', () => {
  assert.throws(() =>
    parseSavedCart(
      JSON.stringify({
        version: 1,
        items: [
          { productId: 2, sizeId: 10, quantity: 1 },
          { productId: 2, sizeId: 10, quantity: 2 },
        ],
      }),
    ),
  )

  for (const badSizeId of [0, -1, 1.5, 'M', Number.MAX_SAFE_INTEGER + 1]) {
    assert.throws(() =>
      parseSavedCart(
        JSON.stringify({
          version: 1,
          items: [{ productId: 2, sizeId: badSizeId, quantity: 1 }],
        }),
      ),
    )
  }
})
