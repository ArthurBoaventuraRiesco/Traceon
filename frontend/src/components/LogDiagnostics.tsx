import { useMemo, useState } from 'react'
import type { LogEntry } from '../api/logs'
import { fetchErrorGroups } from '../api/diagnostics'
import type { ErrorGroup } from '../api/diagnostics'
import { summarizeLogs } from '../domain/logStatistics'
import { LOG_LEVELS, PAGE_SIZE } from '../domain/logRecords'

export function LogDiagnostics({ entries, file, onRecorded }: { entries: readonly LogEntry[]; file: File; onRecorded: () => void }) {
  const { counts, total, errorPercentage } = useMemo(() => summarizeLogs(entries), [entries])
  const [groups, setGroups] = useState<ErrorGroup[] | null>(null)
  const [visible, setVisible] = useState(PAGE_SIZE)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  async function loadGroups() {
    if (loading) return
    setLoading(true); setError(null)
    try { setGroups(await fetchErrorGroups(file)); setVisible(PAGE_SIZE); onRecorded() }
    catch (cause) { setError(cause instanceof Error ? cause.message : 'Falha ao agrupar erros.') }
    finally { setLoading(false) }
  }
  return <>
    <section className="panel records-panel" aria-labelledby="summary-title">
      <div className="panel-header"><div><h2 id="summary-title">Resumo da análise</h2><p>Todos os registros do arquivo, independentemente dos filtros.</p></div></div>
      <div className="summary-body">
        <div className="summary-top"><div><span>Total de registros</span><strong>{total}</strong></div><div><span>Taxa de erros</span><strong>{errorPercentage.toLocaleString('pt-BR')}%</strong></div></div>
        <div className="severity-grid">{LOG_LEVELS.map(level => <div className="severity-card" key={level}>
          <span className={'level-badge level-' + level.toLowerCase()}>{level}</span><strong>{counts[level]}</strong>
          <div className="severity-track" aria-hidden="true"><div className={'severity-bar level-' + level.toLowerCase()} style={{ width: (total ? counts[level] / total * 100 : 0) + '%' }} /></div>
          <span className="file-hint">{total ? (counts[level] / total * 100).toLocaleString('pt-BR', { maximumFractionDigits: 1 }) : 0}% do total</span>
        </div>)}</div>
      </div>
    </section>
    <section className="panel records-panel" aria-labelledby="groups-title">
      <div className="panel-header"><div><h2 id="groups-title">Agrupamento de erros</h2><p>Mensagens ERROR equivalentes, agrupadas pelo backend.</p></div></div>
      <div className="upload-body">
        {error && <p className="upload-error" role="alert">{error}</p>}
        <div role="status">{loading && <p>Identificando padrões...</p>}{groups && <p>{groups.length} grupos identificados.</p>}</div>
        {groups?.length === 0 && <p>Nenhum erro encontrado.</p>}
        {groups && groups.length > 0 && <div className="table-scroll"><table className="records-table"><thead><tr><th scope="col">Mensagem</th><th scope="col">Ocorrências</th></tr></thead><tbody>{groups.slice(0, visible).map(group => <tr key={group.message}><td className="record-message">{group.message}</td><td>{group.count}</td></tr>)}</tbody></table></div>}
        {groups && visible < groups.length && <button className="secondary-button" type="button" onClick={() => setVisible(value => value + PAGE_SIZE)}>Mostrar mais grupos</button>}
      </div>
      <div className="panel-footer"><button type="button" onClick={loadGroups} disabled={loading || groups !== null}>{loading ? 'Carregando...' : groups ? 'Agrupamento concluído' : 'Identificar erros semelhantes'}</button></div>
    </section>
  </>
}
