import { LogDiagnostics } from './components/LogDiagnostics'
import { LogRecords } from './components/LogRecords'
import { useState } from 'react'
import type { FormEvent } from 'react'
import { analyzeLog, validateLogFile } from './api/logs'
import type { LogEntry } from './api/logs'

export function LogUpload({ onRecorded }: { onRecorded: () => void }) {
  const [file, setFile] = useState<File | null>(null)
  const [entries, setEntries] = useState<LogEntry[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)

  function selectFile(selected: File | null) {
    setFile(selected)
    setEntries(null)
    setError(selected ? validateLogFile(selected) : null)
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!file || loading || validateLogFile(file)) return
    setLoading(true)
    setError(null)
    setEntries(null)
    try {
      setEntries(await analyzeLog(file))
      onRecorded()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Falha na análise do arquivo.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <>
    <section className="panel upload-panel" aria-labelledby="upload-title">
      <div className="panel-header"><div><h2 id="upload-title">Nova análise</h2><p>Importe um arquivo de log para iniciar o diagnóstico.</p></div></div>
      <form onSubmit={submit}>
        <div className="upload-body">
          <label className="file-label" htmlFor="log-file">Arquivo de log</label>
          <input id="log-file" type="file" accept=".log,.txt" disabled={loading}
            aria-describedby="file-hint" onChange={event => selectFile(event.target.files?.[0] ?? null)} />
          <p id="file-hint" className="file-hint">.log ou .txt · UTF-8 · Até 1 MB</p>
          {error && <p className="upload-error" role="alert">{error}</p>}
          <div role="status" aria-live="polite">
            {loading && <p className="file-hint">Analisando arquivo...</p>}
            {entries !== null && <p className="upload-success">Análise concluída. {entries.length} {entries.length === 1 ? 'registro identificado' : 'registros identificados'}.</p>}
          </div>
        </div>
        <div className="panel-footer"><button type="submit" disabled={!file || loading || !!validateLogFile(file)}>{loading ? 'Analisando...' : 'Analisar arquivo'}</button></div>
      </form>
    </section>
    {entries !== null && file && <>
      <LogDiagnostics entries={entries} file={file} onRecorded={onRecorded} />
      <LogRecords entries={entries} file={file} onRecorded={onRecorded} />
    </>}
    </>
  )
}
