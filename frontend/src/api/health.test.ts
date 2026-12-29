import { afterEach, describe, expect, it, vi } from 'vitest'
import { checkHealth } from './health'

afterEach(() => vi.unstubAllGlobals())

describe('checkHealth', () => {
  it('accepts the expected successful response', async () => {
    const fetch = vi.fn().mockResolvedValue(new Response('Traceon API is running!'))
    vi.stubGlobal('fetch', fetch)
    await expect(checkHealth()).resolves.toBe(true)
    expect(fetch).toHaveBeenCalledWith('/api/health', expect.objectContaining({ cache: 'no-store' }))
  })
  it('rejects an HTTP error', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('Unavailable', { status: 503 })))
    await expect(checkHealth()).resolves.toBe(false)
  })
  it('rejects an unexpected successful response', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('<html>Not the API</html>')))
    await expect(checkHealth()).resolves.toBe(false)
  })
  it('propagates a connection failure', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))
    await expect(checkHealth()).rejects.toThrow('Failed to fetch')
  })
})
