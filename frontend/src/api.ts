export interface Equipment {
  id: number
  name: string
  sku: string
  description: string | null
  dailyRate: number | null
  currency: string
  category: { id: number, name: string }
}

export interface Profile { id: number, email: string, role: 'CUSTOMER' | 'ADMIN' }

export class ServiceError extends Error {
  readonly status: number

  constructor(status: number) {
    super(({
      400: 'Please check the email and password.',
      401: 'The email or password was incorrect.',
      403: 'Your session changed. Please try again.',
      404: 'This item is no longer listed. Refresh the catalog.',
      409: 'This email is already registered. Please sign in.',
    } as Record<number, string>)[status] || 'Elker is unavailable. Check that the local app is running and try again.')
    this.status = status
  }
}

async function request(path: string, init?: RequestInit) {
  const response = await fetch('/api/' + path, { cache: 'no-store', signal: AbortSignal.timeout(10000), ...init })
  if (!response.ok) throw new ServiceError(response.status)
  return response
}

export async function listEquipment(category?: number): Promise<Equipment[]> {
  const response = await request('equipment' + (category == null ? '' : '?categoryId=' + category))
  return response.json()
}

export async function getEquipment(id: number): Promise<Equipment> {
  const response = await request('equipment/' + id)
  return response.json()
}

export async function profile(asGuest = false): Promise<Profile | null> {
  try {
    const response = await request('me', { credentials: asGuest ? 'omit' : 'same-origin' })
    return await response.json()
  } catch (error) {
    if (error instanceof ServiceError && error.status === 401) return null
    throw error
  }
}

export async function account(action: 'register' | 'login' | 'logout', credentials?: {email: string, password: string}) {
  const token = await (await request('auth/csrf')).json()
  await request('auth/' + action, {
    method: 'POST',
    headers: { [token.headerName]: token.token, 'Content-Type': 'application/json' },
    body: credentials && JSON.stringify(credentials),
  })
}

export function price(item: Equipment) {
  if (item.dailyRate === null) return 'Ask for a price'
  return new Intl.NumberFormat('en-IE', {
    style: 'currency', currency: item.currency, minimumFractionDigits: 0, maximumFractionDigits: 2,
  }).format(item.dailyRate) + ' / day'
}

export function message(error: unknown) {
  return error instanceof ServiceError ? error.message : 'Could not reach Elker. Please try again.'
}
