export const MAX_LOG_SIZE = 1024 * 1024

export type LogEntry = {
  timestamp: string | null
  level: 'DEBUG' | 'INFO' | 'WARN' | 'ERROR'
  message: string
}

export function validateLogFile(file: File): string | null {
  if (!/\.(log|txt)$/i.test(file.name)) return 'Selecione um arquivo .log ou .txt.'
  if (file.size === 0) return 'O arquivo está vazio.'
  if (file.size > MAX_LOG_SIZE) return 'O arquivo excede o limite de 1 MB.'
  return null
}

function isLogEntry(value: unknown): value is LogEntry {
  if (typeof value !== 'object' || value === null) return false
  const entry = value as Record<string, unknown>
  return (typeof entry.timestamp === 'string' || entry.timestamp === null)
    && typeof entry.level === 'string'
    && ['DEBUG', 'INFO', 'WARN', 'ERROR'].includes(entry.level)
    && typeof entry.message === 'string'
}

export async function postLog(file: File, path: string, fields: Record<string, string> = {}): Promise<Response> {
  const validation = validateLogFile(file)
  if (validation) throw new Error(validation)
  const body = new FormData()
  body.append('file', file)
  for (const [key, value] of Object.entries(fields)) body.append(key, value)
  let response: Response
  try {
    response = await fetch(path, {
      method: 'POST', body, signal: AbortSignal.timeout(30000),
    })
  } catch {
    throw new Error('Não foi possível conectar à API. Verifique a conexão e tente novamente.')
  }
  if (!response.ok) {
    const error: unknown = await response.json().catch(() => null)
    if (response.status < 500 && error && typeof error === 'object'
        && 'message' in error && typeof error.message === 'string') {
      throw new Error(error.message)
    }
    throw new Error('Não foi possível analisar o arquivo (HTTP ' + response.status + ').')
  }
  return response
}

export async function analyzeLog(file: File): Promise<LogEntry[]> {
  const response = await postLog(file, '/api/logs/analyze')
  const entries: unknown = await response.json().catch(() => null)
  if (!Array.isArray(entries) || !entries.every(isLogEntry)) {
    throw new Error('A API retornou uma resposta inesperada.')
  }
  return entries
}
