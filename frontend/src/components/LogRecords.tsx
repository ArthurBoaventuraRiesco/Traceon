import { useMemo, useState } from 'react'
import type { LogEntry } from '../api/logs'
import { filterRecords, formatTimestamp, LOG_LEVELS, pageRecords } from '../domain/logRecords'
import type { LevelFilter } from '../domain/logRecords'

export function LogRecords({ entries }: { entries: readonly LogEntry[] }) {
  const [level, setLevel] = useState<LevelFilter>('ALL')
  const [keyword, setKeyword] = useState('')
  const [page, setPage] = useState(1)
  const filtered = useMemo(() => filterRecords(entries, level, keyword), [entries, level, keyword])
  const { pageCount, currentPage, start, records } = pageRecords(filtered, page)
  const reset = () => { setLevel('ALL'); setKeyword(''); setPage(1) }

  return (
    <section className="panel records-panel" aria-labelledby="records-title">
      <div className="panel-header"><div><h2 id="records-title">Registros</h2><p aria-live="polite">{filtered.length} de {entries.length} registros</p></div></div>
      <div className="record-filters">
        <label>Severidade<select value={level} onChange={event => { setLevel(event.target.value as LevelFilter); setPage(1) }}>
          <option value="ALL">Todos os níveis</option>
          {LOG_LEVELS.map(value => <option key={value}>{value}</option>)}
        </select></label>
        <label>Buscar mensagem<input type="search" value={keyword} placeholder="Ex.: timeout" onChange={event => { setKeyword(event.target.value); setPage(1) }} /></label>
        <button type="button" className="secondary-button" onClick={reset}>Limpar filtros</button>
      </div>
      {records.length === 0 ? <p className="records-empty">{entries.length === 0 ? 'Nenhum registro identificado neste arquivo.' : 'Nenhum registro corresponde aos filtros.'}</p> :
        <div className="table-scroll" tabIndex={0} role="region" aria-label="Tabela de registros">
          <table className="records-table">
            <thead><tr><th scope="col">Data e horário</th><th scope="col">Nível</th><th scope="col">Mensagem</th></tr></thead>
            <tbody>{records.map((entry, index) => <tr key={start + index}>
              <td className="record-time">{formatTimestamp(entry.timestamp)}</td>
              <td><span className={'level-badge level-' + entry.level.toLowerCase()}>{entry.level}</span></td>
              <td className="record-message">{entry.message}</td>
            </tr>)}</tbody>
          </table>
        </div>}
      <div className="panel-footer pagination">
        <span aria-live="polite">{filtered.length ? start + 1 : 0}–{start + records.length} de {filtered.length} · Página {currentPage} de {pageCount}</span>
        <div><button className="secondary-button" type="button" disabled={currentPage === 1} onClick={() => setPage(currentPage - 1)}>Anterior</button>
        <button className="secondary-button" type="button" disabled={currentPage === pageCount} onClick={() => setPage(currentPage + 1)}>Próxima</button></div>
      </div>
    </section>
  )
}
