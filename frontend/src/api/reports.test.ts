import { afterEach, expect, it, vi } from 'vitest'
import { exportReport } from './reports'
const file = new File(['synthetic'], 'sample.log')
afterEach(() => vi.unstubAllGlobals())
it('sends matching filters and returns a CSV blob', async () => {
  const mock = vi.fn(async (_url: string, options: RequestInit) => {
    const form = options.body as FormData
    expect(form.get('file')).toEqual(file)
    expect(form.get('level')).toBe('ERROR')
    expect(form.get('keyword')).toBe('timeout')
    return new Response('timestamp,level,message\r\n', { headers: { 'content-type': 'text/csv; charset=utf-8' } })
  })
  vi.stubGlobal('fetch', mock)
  expect(await (await exportReport(file, 'ERROR', ' timeout ')).text()).toContain('timestamp,level,message')
  expect(mock).toHaveBeenCalledWith('/api/logs/analyze/export/csv', expect.any(Object))
})
it('omits empty and all-level filters', async () => {
  vi.stubGlobal('fetch', vi.fn(async (_url: string, options: RequestInit) => {
    const form = options.body as FormData
    expect(form.has('level')).toBe(false)
    expect(form.has('keyword')).toBe(false)
    return new Response('timestamp,level,message', { headers: { 'content-type': 'text/csv' } })
  }))
  await exportReport(file, 'ALL', ' ')
})
it('rejects unexpected non-CSV responses', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json({ unexpected: true })))
  await expect(exportReport(file, 'ALL', '')).rejects.toThrow('CSV')
})
