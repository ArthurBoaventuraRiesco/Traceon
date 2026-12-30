import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { analyzeLog } from '../api/logs'
import { fetchErrorGroups } from '../api/diagnostics'
import { exportReport } from '../api/reports'
import { fetchHistory } from '../api/history'
import { summarizeLogs } from '../domain/logStatistics'

const base = process.env.TRACEON_INTEGRATION_URL
const realFetch = globalThis.fetch.bind(globalThis)
const file = new File(['2026-12-01 08:00:00 INFO Started\n2026-12-01 08:01:00 ERROR Timeout\n2026-12-01 08:02:00 ERROR timeout\n'], 'traceon-integration.log', { type: 'text/plain' })

describe.runIf(Boolean(base))('live API through development proxy', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', (path: string, options?: RequestInit) => realFetch(new URL(path, base), options))
  })
  afterEach(() => vi.unstubAllGlobals())
  it('uploads, groups, compares statistics, exports and records history', async () => {
    const before = await fetchHistory()
    const entries = await analyzeLog(file)
    expect(entries).toHaveLength(3)
    expect(summarizeLogs(entries)).toEqual({ counts: { INFO: 1, WARN: 0, ERROR: 2, DEBUG: 0 }, total: 3, errorPercentage: 66.67 })
    expect(await fetchErrorGroups(file)).toEqual([{ message: 'Timeout', count: 2 }])
    const csv = await (await exportReport(file, 'ERROR', 'timeout')).text()
    expect(csv.toLowerCase().match(/timeout/g)).toHaveLength(2)
    expect(csv).not.toContain('Started')
    const knownIds = new Set(before.map(item => item.id))
    const history = (await fetchHistory()).filter(item => !knownIds.has(item.id))
    expect(history.map(item => item.operation)).toEqual(expect.arrayContaining(['RECORDS', 'ERROR_GROUPS', 'CSV_EXPORT']))
    expect(history.every(item => item.statistics.totalLogs === 3 && item.statistics.errorCount === 2)).toBe(true)
  }, 20000)
})
