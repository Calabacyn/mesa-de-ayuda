import { useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api, type Priority, type SlaInfo, type TicketDetail, type TicketEvent, type TicketStatus } from '../api'
import { useAuth } from '../auth'
import { PriorityTag, SlaBadge, StatusPill } from '../components/Badges'
import { CATEGORY, PRIORITIES, PRIORITY, SLA, STATUS, formatDate } from '../labels'
import { useLoad } from '../useLoad'

/** Texto del botón según el estado de destino y desde dónde se parte. */
function transitionLabel(from: TicketStatus, to: TicketStatus, isAgent: boolean): string {
  if (!isAgent && from === 'RESOLVED') return to === 'CLOSED' ? 'Confirmar y cerrar' : 'Sigue sin funcionar'
  switch (to) {
    case 'IN_PROGRESS':
      return from === 'OPEN' ? 'Empezar' : 'Retomar'
    case 'WAITING_USER':
      return 'Esperar al usuario'
    case 'RESOLVED':
      return 'Marcar resuelto'
    case 'CLOSED':
      return 'Cerrar'
    default:
      return STATUS[to]
  }
}

function describeEvent(e: TicketEvent): string {
  switch (e.field) {
    case 'created':
      return 'abrió el ticket'
    case 'status':
      return `pasó el estado de ${STATUS[e.oldValue as TicketStatus]} a ${STATUS[e.newValue as TicketStatus]}`
    case 'priority':
      return `cambió la prioridad de ${PRIORITY[e.oldValue as Priority]} a ${PRIORITY[e.newValue as Priority]}`
    case 'assignee':
      return e.oldValue ? `reasignó de ${e.oldValue} a ${e.newValue}` : `asignó a ${e.newValue}`
    default:
      return `cambió ${e.field}`
  }
}

function SlaCard({ label, sla }: { label: string; sla: SlaInfo }) {
  return (
    <div className={`sla-card sla-${sla.status}`}>
      <span className="label">{label}</span>
      <SlaBadge sla={sla} />
      <span className="muted small">
        {SLA[sla.status] === 'Cumplido' ? 'Plazo: ' : 'Vence: '}
        {formatDate(sla.dueAt)}
      </span>
    </div>
  )
}

function Conversation({ detail, isAgent, onChange }: { detail: TicketDetail; isAgent: boolean; onChange: () => void }) {
  const [body, setBody] = useState('')
  const [internal, setInternal] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const closed = detail.ticket.status === 'CLOSED'

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await api.comment(detail.ticket.id, body, internal)
      setBody('')
      setInternal(false)
      onChange()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo enviar')
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="panel">
      <h2>Conversación</h2>
      <article className="message from-requester">
        <header>
          <strong>{detail.ticket.requester.name}</strong>
          <span className="muted small">{formatDate(detail.ticket.createdAt)}</span>
        </header>
        <p>{detail.description}</p>
      </article>
      {detail.comments.map((c) => (
        <article
          key={c.id}
          className={`message ${c.internal ? 'internal' : c.author.role === 'AGENT' ? 'from-agent' : 'from-requester'}`}
        >
          <header>
            <strong>{c.author.name}</strong>
            {c.internal && <span className="tag">Nota interna</span>}
            <span className="muted small">{formatDate(c.createdAt)}</span>
          </header>
          <p>{c.body}</p>
        </article>
      ))}

      {closed ? (
        <p className="muted">El ticket está cerrado y no admite más mensajes.</p>
      ) : (
        <form className="form reply" onSubmit={submit}>
          <label>
            {internal ? 'Nota interna (solo la ven los agentes)' : 'Responder'}
            <textarea value={body} onChange={(e) => setBody(e.target.value)} rows={3} maxLength={4000} required />
          </label>
          {error && (
            <p className="error" role="alert">
              {error}
            </p>
          )}
          <div className="actions">
            {isAgent && (
              <label className="check">
                <input type="checkbox" checked={internal} onChange={(e) => setInternal(e.target.checked)} />
                Nota interna
              </label>
            )}
            <button className="primary" disabled={busy || !body.trim()}>
              {busy ? 'Enviando…' : internal ? 'Guardar nota' : 'Enviar'}
            </button>
          </div>
        </form>
      )}
    </section>
  )
}

export default function TicketDetailPage() {
  const id = Number(useParams().id)
  const { user } = useAuth()
  const isAgent = user?.role === 'AGENT'
  const { data, error, loading, reload } = useLoad(() => api.ticket(id), [id])
  const { data: agents } = useLoad(() => (isAgent ? api.agents() : Promise.resolve([])), [isAgent])
  const [actionError, setActionError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function run(action: () => Promise<unknown>) {
    setBusy(true)
    setActionError(null)
    try {
      await action()
      await reload()
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'No se pudo completar la acción')
    } finally {
      setBusy(false)
    }
  }

  if (loading && !data) return <p className="muted">Cargando…</p>
  if (error || !data) return <p className="error">{error ?? 'Ticket no encontrado'}</p>

  const t = data.ticket
  const active = t.status === 'OPEN' || t.status === 'IN_PROGRESS' || t.status === 'WAITING_USER'

  return (
    <>
      <Link to={isAgent ? '/cola' : '/mis-tickets'} className="back">
        ← {isAgent ? 'Cola de tickets' : 'Mis tickets'}
      </Link>
      <div className="page-head">
        <div>
          <p className="muted small">
            Ticket #{t.id} · {CATEGORY[t.category]} · abierto por {t.requester.name} el {formatDate(t.createdAt)}
          </p>
          <h1>{t.title}</h1>
          <div className="badges">
            <StatusPill status={t.status} />
            <PriorityTag priority={t.priority} />
          </div>
        </div>
      </div>

      <div className="detail">
        <div className="detail-main">
          <div className="sla-cards">
            <SlaCard label="Primera respuesta" sla={t.firstResponseSla} />
            <SlaCard label="Resolución" sla={t.resolutionSla} />
          </div>
          <Conversation detail={data} isAgent={isAgent} onChange={() => void reload()} />
        </div>

        <aside className="detail-side">
          {data.allowedTransitions.length > 0 && (
            <section className="panel">
              <h2>Acciones</h2>
              <div className="stacked">
                {data.allowedTransitions.map((to) => (
                  <button
                    key={to}
                    className={to === 'RESOLVED' || (to === 'CLOSED' && !isAgent) ? 'primary' : 'secondary'}
                    disabled={busy}
                    onClick={() => void run(() => api.updateTicket(t.id, { status: to }))}
                  >
                    {transitionLabel(t.status, to, isAgent)}
                  </button>
                ))}
              </div>
            </section>
          )}
          {actionError && (
            <p className="error" role="alert">
              {actionError}
            </p>
          )}

          <section className="panel">
            <h2>Datos</h2>
            <dl>
              <dt>Asignado</dt>
              <dd>
                {isAgent && active ? (
                  <select
                    aria-label="Asignado"
                    value={t.assignee?.id ?? ''}
                    disabled={busy}
                    onChange={(e) => void run(() => api.assign(t.id, Number(e.target.value)))}
                  >
                    {!t.assignee && <option value="">Sin asignar</option>}
                    {agents?.map((a) => (
                      <option key={a.id} value={a.id}>
                        {a.name}
                      </option>
                    ))}
                  </select>
                ) : (
                  (t.assignee?.name ?? 'Sin asignar')
                )}
              </dd>
              <dt>Prioridad</dt>
              <dd>
                {isAgent && active ? (
                  <select
                    aria-label="Prioridad"
                    value={t.priority}
                    disabled={busy}
                    onChange={(e) => void run(() => api.updateTicket(t.id, { priority: e.target.value as Priority }))}
                  >
                    {PRIORITIES.map((p) => (
                      <option key={p} value={p}>
                        {PRIORITY[p]}
                      </option>
                    ))}
                  </select>
                ) : (
                  PRIORITY[t.priority]
                )}
              </dd>
              <dt>Solicitante</dt>
              <dd>{t.requester.name}</dd>
            </dl>
            {isAgent && active && !t.assignee && (
              <button className="secondary full" disabled={busy} onClick={() => void run(() => api.assign(t.id))}>
                Tomar ticket
              </button>
            )}
          </section>

          <section className="panel">
            <h2>Historial</h2>
            <ol className="timeline">
              {data.events.map((e) => (
                <li key={e.id}>
                  <span>
                    <strong>{e.actor.name}</strong> {describeEvent(e)}
                  </span>
                  <span className="muted small">{formatDate(e.createdAt)}</span>
                </li>
              ))}
            </ol>
          </section>
        </aside>
      </div>
    </>
  )
}
