import { afterEach, describe, expect, it, vi } from 'vitest'
import { analyzeLog, MAX_LOG_SIZE, validateLogFile } from './logs'

const file = new File(['2026-01-01 10:00:00 INFO Started'], 'sample.log')
const entry = { timestamp: '2026-01-01T10:00:00', level: 'INFO', message: 'Started' }
afterEach(() => vi.unstubAllGlobals())

describe('validateLogFile', () => {
  it('accepts log and case-insensitive txt at the exact limit', () => {
    expect(validateLogFile(file)).toBeNull()
    expect(validateLogFile(new File([new Uint8Array(MAX_LOG_SIZE)], 'sample.TXT'))).toBeNull()
  })
  it('rejects unsupported extensions', () => {
    expect(validateLogFile(new File(['abc'], 'sample.csv'))).toContain('.log')
  })
  it('rejects empty files', () => {
    expect(validateLogFile(new File([], 'empty.log'))).toContain('vazio')
  })
  it('rejects files over 1 MB', () => {
    expect(validateLogFile(new File([new Uint8Array(MAX_LOG_SIZE + 1)], 'big.log'))).toContain('1 MB')
  })
})

describe('analyzeLog', () => {
  it('posts multipart with the file field and returns parsed entries', async () => {
    const fetchMock = vi.fn(async (_url: string, options: RequestInit) => {
      expect(options.method).toBe('POST')
      expect((options.body as FormData).get('file')).toEqual(file)
      return Response.json([entry])
    })
    vi.stubGlobal('fetch', fetchMock)
    expect(await analyzeLog(file)).toEqual([entry])
    expect(fetchMock).toHaveBeenCalledWith('/api/logs/analyze', expect.any(Object))
  })
  it('accepts zero matching entries', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json([])))
    expect(await analyzeLog(file)).toEqual([])
  })
  it('does not send an invalid file', async () => {
    const fetchMock = vi.fn()
    vi.stubGlobal('fetch', fetchMock)
    await expect(analyzeLog(new File([], 'empty.log'))).rejects.toThrow('vazio')
    expect(fetchMock).not.toHaveBeenCalled()
  })
  it('surfaces backend validation errors', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json({ message: 'Invalid UTF-8' }, { status: 400 })))
    await expect(analyzeLog(file)).rejects.toThrow('Invalid UTF-8')
  })
  it('handles server errors without revealing internal details', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json({ message: 'internal' }, { status: 500 })))
    await expect(analyzeLog(file)).rejects.toThrow('HTTP 500')
  })
  it('handles network failure', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new Error('offline')))
    await expect(analyzeLog(file)).rejects.toThrow('conectar')
  })
  it('rejects malformed successful responses', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json([{ level: 'UNKNOWN' }])))
    await expect(analyzeLog(file)).rejects.toThrow('inesperada')
  })
})
