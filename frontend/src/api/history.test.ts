import { afterEach, expect, it, vi } from 'vitest'
import { fetchHistory } from './history'
const entry = { id: 'id-1', analyzedAt: '2026-01-01T09:00:00Z', operation: 'RECORDS', statistics: { totalLogs: 2, infoCount: 1, warnCount: 0, errorCount: 1, debugCount: 0, errorPercentage: 50 } }
afterEach(() => vi.unstubAllGlobals())
it('fetches real history endpoint without caching', async () => {
  const mock = vi.fn().mockResolvedValue(Response.json([entry]))
  vi.stubGlobal('fetch', mock)
  expect(await fetchHistory()).toEqual([entry])
  expect(mock).toHaveBeenCalledWith('/api/logs/history', expect.objectContaining({ cache: 'no-store' }))
})
it('accepts empty history', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json([])))
  expect(await fetchHistory()).toEqual([])
})
it('rejects invalid operation or counts', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json([{ ...entry, operation: 'INVALID' }])))
  await expect(fetchHistory()).rejects.toThrow('inválido')
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json([{ ...entry, statistics: { ...entry.statistics, errorCount: -1 } }])))
  await expect(fetchHistory()).rejects.toThrow('inválido')
})
it('handles HTTP failure', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('', { status: 503 })))
  await expect(fetchHistory()).rejects.toThrow('HTTP 503')
})
