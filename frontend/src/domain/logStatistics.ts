import type { LogEntry } from '../api/logs'

export function summarizeLogs(entries: readonly LogEntry[]) {
  const counts = { INFO: 0, WARN: 0, ERROR: 0, DEBUG: 0 }
  for (const entry of entries) counts[entry.level]++
  const total = entries.length
  const errorPercentage = total === 0 ? 0 : Math.round(10000 * counts.ERROR / total) / 100
  return { counts, total, errorPercentage }
}
