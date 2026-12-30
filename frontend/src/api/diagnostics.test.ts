import { afterEach, expect, it, vi } from 'vitest'
import { fetchErrorGroups } from './diagnostics'
const file = new File(['synthetic'], 'sample.log')
afterEach(() => vi.unstubAllGlobals())
it('requests real error group endpoint', async () => {
  const mock = vi.fn().mockResolvedValue(Response.json([{ message: 'Timeout', count: 2 }]))
  vi.stubGlobal('fetch', mock)
  expect(await fetchErrorGroups(file)).toEqual([{ message: 'Timeout', count: 2 }])
  expect(mock).toHaveBeenCalledWith('/api/logs/analyze/error-groups', expect.objectContaining({ method: 'POST', body: expect.any(FormData) }))
})
it('rejects malformed counts', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json([{ message: 'x', count: -1 }])))
  await expect(fetchErrorGroups(file)).rejects.toThrow('inválidos')
})
it('accepts an empty group list', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json([])))
  expect(await fetchErrorGroups(file)).toEqual([])
})
