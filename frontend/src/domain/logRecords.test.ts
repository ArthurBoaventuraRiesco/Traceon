import { describe, expect, it } from 'vitest'
import type { LogEntry } from '../api/logs'
import { filterRecords, pageRecords, formatTimestamp, PAGE_SIZE } from './logRecords'
const entries: LogEntry[] = [
  { timestamp: '2026-01-01T09:00:00', level: 'INFO', message: 'Started' },
  { timestamp: null, level: 'ERROR', message: 'Timeout connection' },
  { timestamp: null, level: 'WARN', message: 'Timeout retry' },
]
describe('log records', () => {
  it('combines severity and case-insensitive keyword, trimming whitespace', () => {
    expect(filterRecords(entries, 'ERROR', ' TIMEOUT ')).toEqual([entries[1]])
    expect(filterRecords(entries, 'ALL', 'timeout')).toEqual(entries.slice(1))
  })
  it('handles empty queries and no matches', () => {
    expect(filterRecords(entries, 'ALL', '')).toEqual(entries)
    expect(filterRecords(entries, 'DEBUG', '')).toEqual([])
  })
  it('paginates without dropping or duplicating records', () => {
    const many = Array.from({ length: PAGE_SIZE + 1 }, (_, i) => ({ ...entries[0], message: String(i) }))
    expect(pageRecords(many, 1).records).toHaveLength(PAGE_SIZE)
    expect(pageRecords(many, 2).records).toEqual([many[PAGE_SIZE]])
    expect(pageRecords(many, 100).currentPage).toBe(2)
    expect(pageRecords([], 4)).toEqual({ pageCount: 1, currentPage: 1, start: 0, records: [] })
  })
  it('preserves local datetime and handles missing timestamps', () => {
    expect(formatTimestamp(entries[0].timestamp)).toBe('2026-01-01 09:00:00')
    expect(formatTimestamp(null)).toBe('—')
  })
})
