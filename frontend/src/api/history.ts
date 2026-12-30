export type HistoryStatistics = {
  totalLogs: number; infoCount: number; warnCount: number; errorCount: number; debugCount: number; errorPercentage: number
}
export const HISTORY_OPERATIONS = { RECORDS: 'Análise de registros', ERROR_GROUPS: 'Agrupamento de erros', STATISTICS: 'Estatísticas', CSV_EXPORT: 'Exportação CSV' } as const
export type HistoryEntry = { id: string; analyzedAt: string; operation: keyof typeof HISTORY_OPERATIONS; statistics: HistoryStatistics }

function isHistoryEntry(value: unknown): value is HistoryEntry {
  if (!value || typeof value !== 'object') return false
  const item = value as Record<string, unknown>
  if (typeof item.id !== 'string' || typeof item.analyzedAt !== 'string' || !Number.isFinite(Date.parse(item.analyzedAt))
    || typeof item.operation !== 'string' || !Object.hasOwn(HISTORY_OPERATIONS, item.operation)
    || !item.statistics || typeof item.statistics !== 'object') return false
  const stats = item.statistics as Record<string, unknown>
  return ['totalLogs', 'infoCount', 'warnCount', 'errorCount', 'debugCount'].every(key => typeof stats[key] === 'number' && Number.isSafeInteger(stats[key]) && (stats[key] as number) >= 0)
    && typeof stats.errorPercentage === 'number' && Number.isFinite(stats.errorPercentage) && stats.errorPercentage >= 0 && stats.errorPercentage <= 100
}

export async function fetchHistory(signal?: AbortSignal): Promise<HistoryEntry[]> {
  const timeout = AbortSignal.timeout(10000)
  const response = await fetch('/api/logs/history', { cache: 'no-store', signal: signal ? AbortSignal.any([signal, timeout]) : timeout }).catch(() => {
    throw new Error('Não foi possível conectar à API para consultar o histórico.')
  })
  if (!response.ok) throw new Error('Não foi possível consultar o histórico (HTTP ' + response.status + ').')
  const entries: unknown = await response.json().catch(() => null)
  if (!Array.isArray(entries) || !entries.every(isHistoryEntry)) throw new Error('A API retornou um histórico inválido.')
  return entries
}
