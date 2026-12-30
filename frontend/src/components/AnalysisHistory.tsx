import { useEffect, useState } from 'react'
import { fetchHistory, HISTORY_OPERATIONS } from '../api/history'
import type { HistoryEntry } from '../api/history'
import { PAGE_SIZE } from '../domain/logRecords'

export function AnalysisHistory({ revision }: { revision: number }) {
  const [entries, setEntries] = useState<HistoryEntry[] | null>(null)
  const [refresh, setRefresh] = useState(0)
  const [visible, setVisible] = useState(PAGE_SIZE)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  useEffect(() => {
    const controller = new AbortController()
    setLoading(true); setError(null)
    fetchHistory(controller.signal).then(result => {
      if (!controller.signal.aborted) { setEntries(result); setVisible(PAGE_SIZE) }
    }, cause => {
      if (!controller.signal.aborted) { setError(cause instanceof Error ? cause.message : 'Falha ao consultar histórico.'); setEntries(null) }
    }).finally(() => { if (!controller.signal.aborted) setLoading(false) })
    return () => controller.abort()
  }, [revision, refresh])
  return <section className="panel records-panel" aria-labelledby="history-title">
    <div className="panel-header"><div><h2 id="history-title">Histórico de análises</h2><p>Operações registradas pelo backend. Somente metadados e estatísticas.</p></div><button type="button" className="secondary-button" disabled={loading} onClick={() => setRefresh(value => value + 1)}>Atualizar</button></div>
    {error && <p className="upload-error" role="alert">{error}</p>}
    <div className="upload-body" role="status" aria-live="polite">{loading ? 'Consultando histórico...' : entries ? entries.length + ' operações registradas.' : ''}</div>
    {!loading && entries?.length === 0 && <p className="records-empty">Nenhuma análise registrada.</p>}
    {entries && entries.length > 0 && <div className="table-scroll" tabIndex={0} role="region" aria-label="Histórico">
      <table className="records-table"><thead><tr><th scope="col">Data e horário</th><th scope="col">Operação</th><th scope="col">Total</th><th scope="col">Erros</th><th scope="col">Taxa</th></tr></thead>
        <tbody>{entries.slice(0, visible).map(entry => <tr key={entry.id}>
          <td className="record-time">{new Date(entry.analyzedAt).toLocaleString('pt-BR')}</td><td>{HISTORY_OPERATIONS[entry.operation]}</td><td>{entry.statistics.totalLogs}</td><td>{entry.statistics.errorCount}</td><td>{entry.statistics.errorPercentage.toLocaleString('pt-BR')}%</td>
        </tr>)}</tbody></table></div>}
    {entries && visible < entries.length && <div className="panel-footer"><button type="button" className="secondary-button" onClick={() => setVisible(value => value + PAGE_SIZE)}>Mostrar mais operações</button></div>}
  </section>
}
