import { postLog } from './logs'
import type { LevelFilter } from '../domain/logRecords'

export async function exportReport(file: File, level: LevelFilter, keyword: string): Promise<Blob> {
  const fields: Record<string, string> = {}
  if (level !== 'ALL') fields.level = level
  if (keyword.trim()) fields.keyword = keyword.trim()
  const response = await postLog(file, '/api/logs/analyze/export/csv', fields)
  if (!response.headers.get('content-type')?.toLowerCase().startsWith('text/csv')) {
    throw new Error('O servidor não retornou um relatório CSV.')
  }
  return response.blob()
}

export function downloadReport(blob: Blob) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = 'traceon-report.csv'
  document.body.append(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 1000)
}
