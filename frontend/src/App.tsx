import { AnalysisHistory } from './components/AnalysisHistory'
import { LogUpload } from './LogUpload'
import { useEffect, useState } from 'react'
import { checkHealth } from './api/health'

type Status = 'checking' | 'online' | 'offline'
const labels: Record<Status, string> = {
  checking: 'Verificando conexão',
  online: 'API disponível',
  offline: 'API indisponível',
}
const descriptions: Record<Status, string> = {
  checking: 'Aguardando uma resposta do backend.',
  online: 'O backend respondeu corretamente. A conexão está funcionando.',
  offline: 'Não foi possível confirmar a disponibilidade da API. Verifique se o backend está em execução e tente novamente.',
}

export default function App() {
  const [historyRevision, setHistoryRevision] = useState(0)
  function onRecorded() { setHistoryRevision(value => value + 1) }
  const [status, setStatus] = useState<Status>('checking')
  const [attempt, setAttempt] = useState(0)
  const [checkedAt, setCheckedAt] = useState<Date | null>(null)

  useEffect(() => {
    const controller = new AbortController()
    const finish = (available: boolean) => {
      if (controller.signal.aborted) return
      setStatus(available ? 'online' : 'offline')
      setCheckedAt(new Date())
    }
    checkHealth(controller.signal).then(finish, () => finish(false))
    return () => controller.abort()
  }, [attempt])

  function refresh() {
    setStatus('checking')
    setAttempt(value => value + 1)
  }

  return (
    <div className="workspace">
      <header className="topbar">
        <div className="brand"><span className="brand-mark" aria-hidden="true"><i /><i /><i /></span><span>traceon<span className="brand-dot">.</span></span></div>
        <span className="topbar-label">Análise de logs</span>
      </header>
      <main>
        <section className="intro" aria-labelledby="welcome">
          <p className="eyebrow">Visão geral</p>
          <h1 id="welcome">Transformando logs<br className="desktop-break" /> em respostas<span className="accent">.</span></h1>
          <p>Verifique a conexão com o backend antes de iniciar uma análise.</p>
        </section>
        <section className="panel" aria-labelledby="connection">
          <div className="panel-header"><div><h2 id="connection">Conexão com a API</h2><p>Disponibilidade do serviço de análise</p></div><span className="protocol">REST / HTTP</span></div>
          <div className="status-area" role="status" aria-live="polite">
            <div className={'status-line ' + status}><span className="status-dot" aria-hidden="true" /><strong>{labels[status]}</strong></div>
            <p>{descriptions[status]}</p>
          </div>
          <dl className="details"><div><dt>Endpoint</dt><dd><span className="method">GET</span><code>/api/health</code></dd></div><div><dt>Última verificação</dt><dd>{checkedAt ? <time dateTime={checkedAt.toISOString()}>{checkedAt.toLocaleTimeString('pt-BR')}</time> : '—'}</dd></div></dl>
          <div className="panel-footer"><button type="button" onClick={refresh} disabled={status === 'checking'}>{status === 'checking' ? 'Verificando…' : 'Verificar novamente'}</button></div>
        </section>
        {status === 'offline' && <aside className="help"><h2>Como iniciar o backend</h2><pre><code>cd backend{'\n'}./mvnw spring-boot:run</code></pre></aside>}
        <LogUpload onRecorded={onRecorded} />
        <AnalysisHistory revision={historyRevision} />
      </main>
    </div>
  )
}
