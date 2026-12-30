import { postLog } from './logs'

export type ErrorGroup = { message: string; count: number }
function isErrorGroup(value: unknown): value is ErrorGroup {
  if (!value || typeof value !== 'object') return false
  const group = value as Record<string, unknown>
  return typeof group.message === 'string' && typeof group.count === 'number'
    && Number.isSafeInteger(group.count) && group.count > 0
}

export async function fetchErrorGroups(file: File): Promise<ErrorGroup[]> {
  const response = await postLog(file, '/api/logs/analyze/error-groups')
  const groups: unknown = await response.json().catch(() => null)
  if (!Array.isArray(groups) || !groups.every(isErrorGroup)) {
    throw new Error('A API retornou grupos de erros inválidos.')
  }
  return groups
}
