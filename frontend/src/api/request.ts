import type { Result } from '@/types'

const USE_MOCK = true
const BASE_URL = '/api/v1'

export async function request<T>(path: string): Promise<Result<T>> {
  void path
  if (USE_MOCK) {
    const { getDashboardMock } = await import('@/mock')
    return getDashboardMock('chain-tea') as unknown as Result<T>
  }
  const res = await fetch(`${BASE_URL}${path}`)
  return (await res.json()) as Result<T>
}
