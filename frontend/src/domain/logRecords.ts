import type { LogEntry } from '../api/logs'

export const LOG_LEVELS = ['DEBUG', 'INFO', 'WARN', 'ERROR'] as const
export type LevelFilter = LogEntry['level'] | 'ALL'
export const PAGE_SIZE = 25

export function filterRecords(entries: readonly LogEntry[], level: LevelFilter, keyword: string) {
  const query = keyword.trim().toLowerCase()
  return entries.filter(entry => (level === 'ALL' || entry.level === level)
    && (!query || entry.message.toLowerCase().includes(query)))
}

export function pageRecords(entries: readonly LogEntry[], page: number) {
  const pageCount = Math.max(1, Math.ceil(entries.length / PAGE_SIZE))
  const currentPage = Math.min(Math.max(1, page), pageCount)
  const start = (currentPage - 1) * PAGE_SIZE
  return { pageCount, currentPage, start, records: entries.slice(start, start + PAGE_SIZE) }
}

export function formatTimestamp(timestamp: string | null) {
  if (!timestamp) return '—'
  // LocalDateTime from Java is zone-less; do not convert to the browser timezone.
  return timestamp.replace('T', ' ')
}
