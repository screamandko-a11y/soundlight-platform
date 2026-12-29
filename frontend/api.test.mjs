import assert from 'node:assert/strict'
import { test } from 'node:test'
import { account, getEquipment, listEquipment, price, profile } from './src/api.ts'

test('filter and details request their own live data', async t => {
  const requests = []
  t.mock.method(globalThis, 'fetch', async path => {
    requests.push(path)
    return Response.json([])
  })
  await listEquipment()
  await listEquipment(3)
  await getEquipment(17)
  assert.deepEqual(requests, ['/api/equipment', '/api/equipment?categoryId=3', '/api/equipment/17'])
})

test('a guest check leaves out the customer cookie and distinguishes a server error', async t => {
  let status = 401
  t.mock.method(globalThis, 'fetch', async (path, init) => {
    assert.equal(path, '/api/me')
    assert.equal(init.credentials, 'omit')
    return new Response(null, { status })
  })
  assert.equal(await profile(true), null)
  status = 503
  await assert.rejects(() => profile(true), { status: 503 })
})

test('every account change gets a new token and logout sends no password', async t => {
  let version = 0
  const posts = []
  t.mock.method(globalThis, 'fetch', async (path, init) => {
    if (path === '/api/auth/csrf') return Response.json({ headerName: 'X-Test', token: String(++version) })
    assert.equal(init.method, 'POST')
    posts.push([path, init.headers['X-Test'], init.body])
    return new Response(null, { status: 204 })
  })
  const data = { email: 'demo@example.test', password: 'example-only' }
  await account('register', data)
  await account('login', data)
  await account('logout')
  assert.deepEqual(posts, [
    ['/api/auth/register', '1', JSON.stringify(data)],
    ['/api/auth/login', '2', JSON.stringify(data)],
    ['/api/auth/logout', '3', undefined],
  ])
})

test('missing price is distinct from a free item', () => {
  assert.equal(price({ dailyRate: null, currency: 'EUR' }), 'Ask for a price')
  assert.equal(price({ dailyRate: 0, currency: 'EUR' }), '€0 / day')
  assert.equal(price({ dailyRate: 49.25, currency: 'EUR' }), '€49.25 / day')
})
