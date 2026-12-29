import { test } from 'node:test'
import assert from 'node:assert/strict'
import { existsSync } from 'node:fs'
import { categories, products, searchCatalog } from './src/catalog.ts'

test('every preview item has a unique ID and a local photo', () => {
  assert.equal(new Set(products.map(item => item.id)).size, products.length)
  for (const item of products) {
    assert.ok(existsSync(`public/images/${item.id}.jpg`), item.name)
  }
})

test('search combines the selected category with a trimmed, case-insensitive query', () => {
  assert.deepEqual(searchCatalog('  sM58 ', 'Microphones', 'featured').map(item => item.name),
    ['Shure SM58 S', 'Shure BLX24/SM58'])
  assert.deepEqual(searchCatalog('SM58', 'Lighting', 'featured'), [])
})

test('changing the sort order keeps the original featured order available', () => {
  const featured = products.slice()
  for (const category of categories) {
    const low = searchCatalog('', category, 'low')
    const high = searchCatalog('', category, 'high')
    assert.ok(low.length > 0)
    assert.deepEqual(low.map(item => item.rate), high.map(item => item.rate).reverse())
    assert.ok(low.every((item, i) => !i || low[i - 1].rate <= item.rate))
  }
  assert.deepEqual(searchCatalog('', 'All equipment', 'featured'), featured)
})
